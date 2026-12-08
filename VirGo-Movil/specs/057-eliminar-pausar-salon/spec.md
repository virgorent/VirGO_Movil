# Spec — 057 Eliminar y pausar un salón

| Campo | Valor |
|---|---|
| Módulo | `057-eliminar-pausar-salon` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «Apruebo 055»; se renumeró a 057 porque `055` es el spec de push) |
| Fecha | 2026-12-08 |
| Constitución | v1.2.0 |
| Rol | Propietario de salón |
| Fuente | Backend `030-delete-venues-id` (baja lógica, decidida 2026-12-08) y un endpoint nuevo para pausar (ver §8) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Hoy un salón publicado no se puede quitar del catálogo: ni la app ni el backend tienen cómo hacerlo. La única salida es borrar la cuenta del dueño. Pasó con los salones de prueba en producción, que vería el revisor de Google.

El dueño necesita dos cosas distintas:

- **Pausar:** dejar de recibir solicitudes un tiempo («cerramos por remodelación») y volver a publicar después sin perder nada.
- **Eliminar:** quitar el salón para siempre.

Política del backend, acordada por el equipo el 2026-12-08: **baja lógica**. El salón eliminado sale del catálogo, pero se conservan sus reservas y reseñas pasadas. Si tiene reservas activas a futuro, el backend responde **409** y no borra nada.

## 2. Historias

| ID | Historia |
|---|---|
| HT-01 | Como **propietario**, quiero **pausar mi salón** para **dejar de recibir solicitudes un tiempo** sin perder fotos, precios ni reseñas. |
| HT-02 | Como **propietario**, quiero **volver a publicar un salón pausado** para **recibir solicitudes otra vez**. |
| HT-03 | Como **propietario**, quiero **eliminar un salón** que ya no rento para **que no aparezca más** en VirGo. |
| HT-04 | Como **cliente**, quiero **seguir viendo mi reservación** aunque el salón se haya eliminado, para **tener mi comprobante**. |

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al editar un salón **publicado**, al final del resumen aparece la sección **«Estado del salón»** con dos acciones: «Pausar salón» y «Eliminar salón». |
| RF-02 | **Pausar** pide confirmación: «¿Pausar «{nombre}»? Dejará de aparecer en el catálogo y no recibirás solicitudes nuevas. Tus reservaciones actuales siguen igual. Puedes volver a publicarlo cuando quieras.» Con «Sí, pausar» se llama al endpoint de pausa (§8) y el salón pasa a «Pausado». |
| RF-03 | Un salón **pausado** (`draft` que ya estuvo publicado) muestra «Volver a publicar», que usa el `POST /venues/{id}/publish` que ya existe, y «Eliminar salón». |
| RF-04 | **Eliminar** pide confirmación con un texto que dice que **no se puede deshacer**: «¿Eliminar «{nombre}»? Se quitará de VirGo para siempre. Las reservaciones y reseñas pasadas se conservan para tus clientes. Esto no se puede deshacer.» El botón de confirmar es rojo y dice «Sí, eliminar». |
| RF-05 | Al eliminar con éxito (`DELETE /venues/{id}` → 204), la app vuelve a «Mis salones», muestra «Eliminamos «{nombre}».» y el salón ya no está en la lista. |
| RF-06 | Si el backend responde **409** (reservas activas a futuro), la app muestra el `title` del Problem Details si viene. Si no, muestra «No puedes eliminar este salón porque tiene reservaciones próximas. Cancélalas desde tu calendario o espera a que pasen.» con un botón «Ir al calendario». |
| RF-07 | **404** al pausar o eliminar: «Este salón ya no existe. Actualizamos tu lista.» y se recarga «Mis salones». |
| RF-08 | Mientras el endpoint no exista en producción (404 de ruta o 501), los botones responden «Esta función llega pronto.» y no truenan. Es la misma regla de contrato que `053` RF-11. |
| RF-09 | En «Mis salones», el estado «Borrador» de un salón que ya estuvo publicado se muestra como **«Pausado»**. Si el backend no da cómo distinguirlos, se queda «Borrador» (§8, P-02). |
| RF-10 | El cliente con una reservación de un salón eliminado la sigue viendo en «Mis reservaciones» con el nombre del salón. Si abre el salón desde ahí y responde 404, ve «Este salón ya no está disponible.» en lugar de un error genérico. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Seguridad:** solo el dueño del salón ve las acciones; el backend valida la propiedad (403/404). La app nunca manda el `ownerId`. |
| RNF-02 | **Rendimiento:** confirmar y recargar la lista en menos de 2 s con buena conexión; botón en estado «Guardando…» mientras tanto y sin doble envío. |
| RNF-03 | **Accesibilidad:** diálogos con título y descripción leídos por TalkBack. El botón destructivo no depende solo del color: su texto dice «eliminar». Áreas táctiles de 48 dp o más. |
| RNF-04 | **Costo:** sin servicios nuevos. |
| RNF-05 | **Trazabilidad:** pruebas de ViewModel, repositorio y pantalla para cada respuesta (204, 409, 404 y ruta inexistente). |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** un salón publicado, **cuando** el dueño lo pausa y confirma, **entonces** sale del catálogo, en «Mis salones» se ve «Pausado» y aparece «Volver a publicar». |
| CA-02 | **Dado** un salón pausado, **cuando** el dueño toca «Volver a publicar», **entonces** vuelve al catálogo como «Publicado». |
| CA-03 | **Dado** un salón sin reservas activas, **cuando** el dueño lo elimina y confirma, **entonces** desaparece de «Mis salones» y del catálogo, y se ve «Eliminamos «{nombre}».». |
| CA-04 | **Dado** un salón con una reserva confirmada a futuro, **cuando** el dueño intenta eliminarlo, **entonces** ve el aviso de reservaciones próximas con «Ir al calendario» y el salón sigue igual. |
| CA-05 | **Dado** el diálogo de eliminar abierto, **cuando** el dueño toca «Volver», **entonces** no pasa nada y no se llama al backend. |
| CA-06 | **Dado** un backend sin el endpoint, **cuando** el dueño toca pausar o eliminar, **entonces** ve «Esta función llega pronto.» y la app no se cierra. |
| CA-07 | **Dado** un cliente con una reservación pasada de un salón eliminado, **cuando** abre «Mis reservaciones», **entonces** la ve con el nombre del salón. |

## 6. Seguridad y privacidad

| Amenaza | Control |
|---|---|
| Borrar el salón de otro | El backend valida la propiedad con el token; la app solo manda el `id`. |
| Borrado por accidente | Diálogo con texto explícito, botón rojo con la palabra «eliminar» y «Volver» como acción por defecto. |
| Pérdida de historial del cliente | Baja lógica en el backend: reservas y reseñas se conservan. |
| Datos personales | No se muestran datos de clientes en los avisos; el 409 solo dice que hay reservaciones próximas. |

## 7. Fuera de alcance

- Recuperar un salón eliminado desde la app (solo soporte, en la base de datos).
- Borrar fotos de S3 al eliminar un salón: se conservan para el historial. Se borran cuando se borra la cuenta (backend #99).
- Cancelar en bloque las reservas del salón desde este flujo: el dueño las cancela una por una desde su calendario (`053`).
- Pausar por fechas («pausar hasta el 15 de enero»).

## 8. Supuestos, dependencias y preguntas abiertas

**Contrato propuesto al backend (Rafa).** Se confirma antes de programar:

| Acción | Endpoint | Respuesta |
|---|---|---|
| Eliminar | `DELETE /api/v1/venues/{id}` (spec backend `030`) | **204**; **409** con Problem Details si hay reservas `pending_payment` o `confirmed` de hoy en adelante (hora de México); **404** si no existe o no es suyo |
| Pausar | `POST /api/v1/venues/{id}/unpublish` (nuevo) | **200** con `{ id, status: "draft" }`; **404** igual que arriba |
| Volver a publicar | `POST /api/v1/venues/{id}/publish` (ya existe) | 200 con `{ id, status: "published" }` |

**Reglas del backend que la app da por hechas:** al eliminar, el salón pasa a `deleted` y no vuelve en `GET /venues`, `GET /venues/mine` ni en favoritos. Sus fechas bloqueadas a futuro se borran, las cotizaciones abiertas pasan a `expired` y se invalida la caché del catálogo.

| # | Pregunta | Responsable | Respuesta (Rafa, 2026-12-08) |
|---|---|---|---|
| P-01 | ¿El endpoint de pausa es `POST /venues/{id}/unpublish` o un `PATCH` de `status`? | Rafa | `POST /api/v1/venues/{id}/unpublish` → 200 `{id, status:"draft"}`. `DELETE /api/v1/venues/{id}` → 204; 409 Problem Details con reservas activas; 404 si no existe o no es del dueño. |
| P-02 | Para mostrar «Pausado» en lugar de «Borrador», ¿`GET /venues/mine` puede incluir `publishedAt` (o un `status: "paused"`)? Si no, se queda «Borrador». | Rafa | `publishedAt`: `draft` con `publishedAt` es pausado; `null` es borrador que nunca se publicó. Pausar lo conserva y volver a publicar lo actualiza. |
| P-03 | Al pausar, ¿las cotizaciones abiertas siguen vivas? Propuesta: sí, solo se dejan de recibir nuevas. | Equipo | Sí, siguen activas. Al eliminar, reservas y reseñas pasadas se conservan con el nombre del salón y la baja lógica mantiene el documento y las fotos. |
