# Spec — 053 Teclado, chat de IA, confirmación de pago y zonas

| Campo | Valor |
|---|---|
| Módulo | `053-teclado-chat-pago-zonas` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-06, «Apruebo 053») |
| Versión | 0.1.0 |
| Fecha | 2026-12-06 |
| Constitución | v1.2.0 |
| Rol | Todos (teclado), cliente (IA y pago), propietario (pago y zonas) |
| Fuente | App existente. RF-07 necesita un endpoint nuevo en el backend (ver §4). |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Prueba de ccabrera-dev8 en su teléfono (2026-12-06) con el APK `0.3.0-052`:

1. **Teclado:** al escribir, el campo queda tapado por el teclado y hay que bajar a mano para ver lo que se escribe.
2. **Asistente de IA:** cuando responde, la respuesta queda abajo y hay que bajar hasta el final para leerla.
3. **Pago:** no se ve dónde se confirma que el pago se hizo.
4. **Zonas:** no se entiende para qué sirven.
5. **Borrar cuenta:** el aviso no le dice al dueño o al proveedor que se borran sus salones o su perfil (el backend sí los borra).

Causas encontradas en el código:

- El espacio de trabajo (`RoleWorkspace`) usa `Scaffold(contentWindowInsets = WindowInsets(0))` y no aplica `imePadding()`. El contenido no se encoge cuando sale el teclado, así que el campo enfocado queda debajo del teclado. Solo login, registro, recuperar, verificar, explorar y el alta de salón tienen `imePadding`.
- El asistente usa `VirGoPageBody`, una columna con scroll que pone el campo de texto al final de la conversación. No baja sola cuando llega un mensaje.
- Una reservación nace como «Pendiente de pago» y **nada la cambia a «Confirmada»**. El backend solo tiene `POST /bookings` y tres `GET`. El dueño ve el estado en su calendario, pero no puede marcar que recibió el anticipo, y el cliente no tiene cómo enterarse.
- La zona es obligatoria en el backend (8 valores) y la usan el filtro «Zona» del catálogo y la tarjeta del salón. Para el dueño es un dato técnico: con el mapa de `052` ya sabemos dónde está el salón.

Objetivo: que escribir y chatear se sienta como en cualquier app (lo escrito siempre visible), que el pago tenga un paso claro y confirmable, y que el dueño no tenga que pensar en zonas.

## 2. Requerimientos funcionales

### Teclado (todas las pantallas)

- **RF-01** Al enfocar un campo de texto, el contenido se recorre solo para dejar el campo y su error visibles arriba del teclado, en todas las pantallas del espacio de trabajo y en los diálogos de pantalla completa.
- **RF-02** Con el teclado abierto se oculta la barra de pestañas de abajo, para dejar más espacio, y vuelve al cerrarlo.
- **RF-03** En formularios, la tecla de acción del teclado pasa al siguiente campo («Siguiente») y en el último ejecuta la acción principal o cierra el teclado («Listo»).
- **RF-04** Tocar fuera de un campo (en un área vacía) cierra el teclado.

### Asistente de IA

- **RF-05** El asistente se ve como un chat: la conversación ocupa la pantalla con scroll y la caja de texto queda **fija abajo**, siempre visible, pegada al teclado cuando está abierto.
- **RF-06** Al enviar un mensaje y al llegar la respuesta, la conversación baja sola al último mensaje. Si la respuesta es larga, se muestra desde su inicio. El indicador «Pensando…» también queda visible.

### Confirmación de pago

- **RF-07** En el detalle de una reservación «Pendiente de pago» (calendario del dueño), el dueño tiene el botón **«Ya recibí el anticipo»**. Pide confirmación («¿Confirmas que recibiste el anticipo de $X de [cliente]? La fecha quedará apartada.») y cambia la reservación a «Confirmada».
- **RF-08** El dueño también puede **«Cancelar reservación»** desde ese detalle, con confirmación.
- **RF-09** En el comprobante del cliente, el estado se muestra como pasos: ① Solicitud enviada → ② Paga el anticipo al salón → ③ El salón confirma tu pago → ✓ Fecha apartada. El paso actual se resalta y se explica qué sigue.
- **RF-10** El cliente puede actualizar el estado deslizando hacia abajo en «Mis reservaciones» y en el comprobante (ya existía, con actualización periódica). Cuando el dueño confirma, ve «Confirmada».
- **RF-11** Mientras el backend no tenga el endpoint, el botón del dueño responde «Esta función llega pronto» y no truena (regla de contrato de `mensaje-equipo-backend.md`). *Ajuste 2026-12-07 (endpoint real en el PR #98 del backend, spec `076`): 404 dice «No encontramos esa reservación…» y 409 «Esa fecha ya está ocupada o la reservación ya cambió…».*

### Zonas

- **RF-12** El dueño **ya no ve la zona** en el alta ni en la edición. Se calcula sola con el pin del mapa (zona más cercana de las 8) y se manda al backend como hoy.
- **RF-13** Para el cliente, la zona se presenta como lo que es: la parte de la ciudad. El catálogo dice «Explora por zona de Querétaro» y el buscador «Zona de Querétaro o nombre del salón»; la tarjeta ya muestra la zona junto a la distancia (`051`).

### Borrar cuenta

- **RF-14** El aviso de «¿Borrar tu cuenta?» cambia según el rol. Al **dueño** le dice que se borrarán sus salones, sus fotos, su calendario y sus reseñas, y que dejarán de aparecer en el catálogo. Al **proveedor** le dice lo mismo de su perfil y sus servicios. Al **cliente** se le queda el texto actual. En todos se mantiene que no se puede deshacer y que no se puede borrar con reservaciones activas.

> **Hallazgo (2026-12-06):** la app solo ofrece «Borrar mi cuenta» a clientes (`021` P-01). Un dueño o proveedor hoy no puede borrar su cuenta desde la app, aunque el backend sí lo soporta. Google Play exige que toda cuenta creada en la app se pueda borrar desde ella. Abrirlo a todos los roles es **RF-15**, aprobado por ccabrera-dev8 (2026-12-06, «Sí, ábrelo»).

- **RF-15** «Borrar mi cuenta» se ofrece a clientes, dueños y proveedores, con el aviso de RF-14. Las reglas del backend no cambian (409 con reservaciones activas).

## 3. Requerimientos no funcionales

- **RNF-01** Accesibilidad: TalkBack anuncia la respuesta nueva del asistente (ya existe `liveRegion`), los botones nuevos miden al menos 48 dp, y todo cabe a 320 dp con letra al 200 %.
- **RNF-02** Sin regresiones: las pruebas existentes de alta de salón, catálogo, reservaciones y asistente siguen en verde.
- **RNF-03** El cambio de estado de la reservación usa el estado que regresa el backend; la app no lo simula.

## 4. Dependencia de backend (para Gafas / Esaú)

Endpoint nuevo, solo para el dueño del salón de la reservación:

```
PATCH /api/v1/bookings/{id}/status
Body: { "status": "confirmed" | "cancelled" }
200 → la reservación completa con su nuevo estado
400 transición inválida (solo pending_payment → confirmed|cancelled y confirmed → cancelled)
403 si no es el dueño del salón · 404 si no existe
```

Borrar cuenta (Esaú): `MongoAccountEraser` borra los salones y el perfil del proveedor en Mongo, pero no sus fotos en S3; quedan archivos huérfanos. Hay que borrarlas (o programar su limpieza) al eliminar la cuenta.

Además, `GET /bookings` del dueño (o lo que hoy usa el calendario) debe regresar `status`, `total` y `deposit`.

## 5. Criterios de aceptación

- **CA-01** En registro, reservar, cotizar, mensajes, presupuesto, pagos, perfil y alta de salón, al tocar un campo se ve lo que se escribe sin bajar a mano.
- **CA-02** En el asistente, la caja de texto siempre está visible y la respuesta aparece sin bajar a mano.
- **CA-03** El dueño confirma el anticipo y el cliente ve «Confirmada» al actualizar (cuando exista el endpoint). Sin endpoint, se ve «llega pronto».
- **CA-04** El dueño no ve la palabra «zona» en el alta ni en la edición de su salón.
- **CA-06** El aviso de borrar cuenta menciona los salones para el dueño y el perfil para el proveedor.
- **CA-05** Pruebas, ktlint, detekt y lint en verde.

## 6. Fuera de alcance

- Cobrar en la app (VirGo sigue sin cobrar; el pago es por fuera).
- Comprobante de pago subido por el cliente (posible spec futuro).
- Notificaciones push cuando cambia el estado.
