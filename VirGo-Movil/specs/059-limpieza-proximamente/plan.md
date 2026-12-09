# Plan — 059 Quitar los «próximamente» y actualizar con cada aviso

| Campo | Valor |
|---|---|
| Módulo | `059-limpieza-proximamente` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «Apruebo 059») |
| Fecha | 2026-12-08 |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |
| Constitución | v1.2.0 |

## 1. Resumen técnico

- **404 al cargar (RF-02):** los estados `UNAVAILABLE` / `Load.UNAVAILABLE` de favoritos, mensajes, avisos, reseñas, proveedores y las pantallas del proveedor se eliminan. `loadFor()` de `ProviderCatalogViewModels` y los `ViewModel` que hoy comparan con `AppError.NotFound` pasan a tratar el 404 como `FAILED`. Se borra el composable `ComingSoon`.
- **Recurso que ya no existe (RF-03):** la ficha del salón, sus reseñas y el perfil público del proveedor agregan un estado `GONE` para 404, con texto propio y botón de volver.
- **404 al guardar (RF-04):** `SaveNotice.UNAVAILABLE`, `GigNotice.UNAVAILABLE`, `ProfileNotice.UNAVAILABLE`, `GalleryProblem.UPLOAD_UNAVAILABLE`, el aviso de subida de fotos del asistente del salón y el de ayuda pasan al error de guardado de cada pantalla. En `VenueStateViewModel` el 404 se trata como `GONE` (recarga «Mis salones»).
- **Código muerto (RF-05):** se borran `BetaSectionScreen`, `BetaUnavailableScreen`, `LegacyAccountSummary` si ya no se usa, la rama `onOpen == null` del catálogo y `WorkspaceScreen.SECTION`. `workspaceScreen()` manda una ruta desconocida a `NOTICES`. `BetaSectionsMenu` y `listedRoutes` se quedan si el menú «Secciones» sigue en uso.
- **Recursos (RF-01, RF-06):** se borran `tools_floor_plan_soon`, `beta_soon`, `beta_pending` y las cadenas `*_unavailable` que queden sin uso. `demo_client_strings.xml` se mueve a `app/src/debug/res/values/`.
- **Aviso → recarga (RF-07, RF-08):** `PushEvents` (`@Singleton`, `MutableSharedFlow<String>` con el `type` del aviso, sin repetir valores en caché). `VirGoMessagingService.onMessageReceived` emite además de mostrar la notificación. Los `ViewModel` de Inicio (dueño, proveedor), Solicitudes (dueño, proveedor), Cotizaciones y Reservaciones del cliente, Mensajes y Avisos lo escuchan y llaman a su `refresh()` (el `RefreshController` ya evita recargas encimadas). Al volver a primer plano, el Inicio del rol recarga si hubo avisos mientras estaba en segundo plano.
- **Prueba de textos (RNF-02):** prueba unitaria que lee `app/src/main/res/values*/*.xml` y falla si alguna cadena contiene «pronto», «próximamente» o «llegará».

## 2. Contexto técnico

| Aspecto | Decisión |
|---|---|
| Lenguaje / framework | Kotlin, Compose, Hilt, Firebase Messaging |
| Persistencia | Ninguna nueva |
| Seguridad | El aviso solo dispara la recarga; no se guarda su contenido |
| CI/CD | `movil-ci` (ktlint, detekt, lint y pruebas) |

## 3. Constitution Check

| Principio | Cumple |
|---|---|
| Seguridad por defecto | Sí: sin datos ni permisos nuevos. |
| Mínimo privilegio | Sí. |
| Costo cero | Sí. |
| Contrato primero | Sí: no cambia el contrato; solo cómo se interpreta un 404 que el backend ya devuelve. |

## 4. Riesgos

| Riesgo | Mitigación |
|---|---|
| Una ruta se cae en un despliegue y la persona ve un error en vez de un aviso suave | Es el comportamiento correcto: el error con «Reintentar» ayuda a detectarlo. |
| Quitar código que alguna prueba o pantalla todavía usa | Se borra solo lo que no tiene referencias; la suite completa y lint lo confirman. |
| Recargas de más si llegan muchos avisos | `RefreshController` no encima recargas (RNF-03). |
