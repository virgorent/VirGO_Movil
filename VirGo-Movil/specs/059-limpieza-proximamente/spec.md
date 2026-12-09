# Spec — 059 Quitar los «próximamente» y actualizar con cada aviso

| Campo | Valor |
|---|---|
| Módulo | `059-limpieza-proximamente` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «Apruebo 059») |
| Fecha | 2026-12-08 |
| Constitución | v1.2.0 |
| Rol | Cliente, propietario y proveedor |
| Fuente | Revisión de `develop` del 2026-12-08: las 70 rutas que usa la app ya existen en producción y el push se probó de punta a punta |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Mientras el backend se construía, la app mostraba «llegará pronto» cuando un servicio respondía 404, porque entonces un 404 casi siempre significaba «esa ruta todavía no existe». Hoy las 70 rutas que usa la app ya están en producción (revisado el 2026-12-08), así que un 404 significa «eso ya no existe» (por ejemplo, un salón que su dueño eliminó con `057`). Mostrar «llegará pronto» en ese caso engaña a la persona.

Además quedan textos y pantallas de «Próximamente» que nadie puede abrir, un texto fijo que promete subir el plano del salón y los textos del simulador de pago de la versión debug guardados en los recursos de release.

En la prueba de push del 2026-12-08 llegó la notificación «Nueva solicitud de cotización», pero el Inicio del dueño siguió diciendo «0 solicitudes por responder» hasta recargar.

Objetivo: que ninguna pantalla de la app publicada prometa algo «para pronto» y que lo que ve la persona se actualice cuando llega un aviso.

## 2. Historias

| ID | Historia |
|---|---|
| HT-01 | Como **persona usuaria**, quiero que **la app no me prometa funciones «para pronto»**, para confiar en lo que veo. |
| HT-02 | Como **persona usuaria**, quiero **un mensaje claro y un botón para reintentar** cuando algo no carga, para saber qué hacer. |
| HT-03 | Como **cliente**, quiero que **si un salón ya no existe me lo diga**, en lugar de «llegará pronto». |
| HT-04 | Como **dueño o proveedor**, quiero que **al llegar un aviso mi Inicio y mis solicitudes ya muestren lo nuevo**, sin tener que recargar. |

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | **Plano del salón:** se quita el texto fijo «Subir el plano llegará pronto.» de los montajes del dueño (`VenueToolsScreens`). Los campos de banquete, auditorio y cóctel no cambian. |
| RF-02 | **Listas y pantallas que cargan datos** (favoritos, mensajes, avisos, reseñas del salón, proveedores, perfil, agenda, reseñas y estadísticas del proveedor): un 404 ya no muestra «llegará pronto». Se muestra el error de carga de esa pantalla con **Reintentar**, igual que con cualquier otra falla del servidor. |
| RF-03 | **Un salón o proveedor que ya no existe:** si al abrir su ficha, sus reseñas o su perfil público el servidor responde 404, la app dice «Este salón ya no está disponible» o «Este proveedor ya no está disponible», con un botón para volver. |
| RF-04 | **Guardar** (presupuesto y pagos del evento, perfil y agenda del proveedor, fotos del salón y del proveedor, formulario de contacto, pausar y eliminar salón): un 404 ya no muestra «llegará pronto» ni «todavía no está disponible en el servidor». Se muestra el error de guardado de esa pantalla y los datos escritos se conservan. Pausar o eliminar un salón que ya no existe recarga la lista de «Mis salones». |
| RF-05 | **Pantallas sin salida:** se quitan la pantalla genérica «Próximamente» (`BetaSectionScreen` y `BetaUnavailableScreen`) y la etiqueta «Próximamente» de las tarjetas del catálogo que no se pueden abrir. Hoy ningún botón lleva a ellas. Una ruta desconocida, por ejemplo la de un aviso de un tipo nuevo, abre «Avisos», como ya hace el push. |
| RF-06 | **Textos del simulador de pago:** los textos de las pantallas de demostración que solo existen en la versión debug (`demo_client_strings.xml`) pasan a los recursos de debug. La versión de Play no los incluye. |
| RF-07 | **Actualizar con cada aviso:** cuando llega una notificación push con la app abierta, las pantallas visibles de Inicio, Solicitudes, Reservaciones, Cotizaciones, Mensajes y Avisos del rol de la sesión vuelven a cargar sus datos, sin mostrar la pantalla de carga si ya tenían datos. |
| RF-08 | **Al volver a la app:** al regresar a primer plano después de recibir avisos, el Inicio del rol vuelve a cargar sus datos. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Sin backend nuevo:** no se agregan rutas ni campos; solo cambia cómo la app interpreta un 404 y cuándo recarga. |
| RNF-02 | **Textos:** ninguna cadena de `app/src/main/res` contiene «pronto», «próximamente» ni «llegará». Se agrega una prueba que lo revisa. |
| RNF-03 | **Rendimiento:** una ráfaga de avisos provoca como máximo una recarga por pantalla a la vez (las recargas en curso no se duplican). |
| RNF-04 | **Privacidad:** el aviso solo dispara la recarga; no se guarda su contenido. |
| RNF-05 | **Trazabilidad:** pruebas para cada pantalla de RF-02 a RF-04 con 404, para RF-05 (ruta desconocida) y para RF-07 (recarga con aviso). |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** el dueño en Montajes, **cuando** abre la pantalla, **entonces** no aparece ningún texto sobre subir el plano. |
| CA-02 | **Dado** que Favoritos (o cualquier pantalla de RF-02) responde 404, **cuando** se abre, **entonces** se ve el error de carga con «Reintentar» y no «llegará pronto». |
| CA-03 | **Dado** un salón eliminado por su dueño, **cuando** un cliente abre sus reseñas desde una ficha abierta antes, **entonces** ve «Este salón ya no está disponible». |
| CA-04 | **Dado** que guardar el perfil del proveedor responde 404, **cuando** toca Guardar, **entonces** ve el error de guardado y lo escrito sigue en el formulario. |
| CA-05 | **Dado** un aviso con un tipo que la app no conoce, **cuando** la persona lo toca, **entonces** se abre «Avisos». |
| CA-06 | **Dado** el dueño en su Inicio con «0 solicitudes por responder», **cuando** llega «Nueva solicitud de cotización», **entonces** el contador pasa a 1 sin recargar a mano. |
| CA-07 | **Dado** el APK de release, **cuando** se revisan sus textos, **entonces** no hay «llegará pronto», «Próximamente» ni textos del simulador de pago. |

## 6. Seguridad y privacidad

| Amenaza | Control |
|---|---|
| Fuga del contenido del aviso | Solo se usa el tipo del aviso para decidir qué recargar; no se guarda ni se registra. |
| Recargas en exceso por avisos repetidos | Cada pantalla ignora un aviso si ya está recargando (RNF-03). |
| Textos de pago ficticio en la app publicada | Pasan a recursos de debug (RF-06). |

## 7. Fuera de alcance

- Subir el plano del salón (necesita un campo nuevo en el backend; spec aparte si se decide hacerlo).
- Cambiar los nombres internos `Demo*` del código: la persona no los ve.
- Nuevas pantallas o funciones.

## 8. Supuestos, dependencias y preguntas abiertas

- Las 70 rutas de la app responden en producción con 200, 400 o 401 (revisión del 2026-12-08); las únicas con 404 son búsquedas por un id que no existe.
- La notificación trae `type` e `id` en sus datos (`055`); con eso basta para saber qué recargar.
- Sin preguntas al backend.
