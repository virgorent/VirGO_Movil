# Plan — 057 Eliminar y pausar un salón

| Campo | Valor |
|---|---|
| Módulo | `057-eliminar-pausar-salon` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «Apruebo 055»; se renumeró a 057 porque `055` es el spec de push) |
| Fecha | 2026-12-08 |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |
| Constitución | v1.2.0 |

## 1. Resumen técnico

- **Red:** en `OwnerVenuesApi`, `@DELETE("api/v1/venues/{id}")` y `@POST("api/v1/venues/{id}/unpublish")`. El de publicar ya existe.
- **Dominio:** `OwnerVenuesRepository.delete(id)` y `unpublish(id)` con implementación por defecto `Failure(NotFound)`, igual que `updateStatus` de `053`. Se agregan `DeleteVenueUseCase` y `UnpublishVenueUseCase`.
- **Errores:** 409 → `AppError.Conflict(title)`, con el `title` del Problem Details como hace `AccountRepositoryImpl`. 404 → `NotFound`. 501 o ruta inexistente → `UNAVAILABLE` («llega pronto»).
- **UI:** sección «Estado del salón» al final de `VenueWizardReview` para salones ya guardados, con `VenueStateDialog` de confirmación. Al eliminar se vuelve a «Mis salones» con un `VenueWizardOutcome.Deleted(name)`.
- **Cliente:** el detalle del salón con 404 muestra «Este salón ya no está disponible.».

## 2. Contexto técnico

| Aspecto | Decisión |
|---|---|
| Lenguaje / framework | Kotlin, Compose Material3, Hilt, Retrofit con kotlinx.serialization |
| Persistencia | Ninguna local; el estado viene de `GET /venues/mine` |
| Seguridad | Token del dueño; la app nunca manda `ownerId` |
| CI/CD | `movil-ci` (ktlint, detekt, lint y pruebas) |

## 3. Constitution Check

| Principio | Cumple |
|---|---|
| Spec aprobado antes de código | Pendiente de aprobación de ccabrera-dev8 |
| Contrato del backend real | Depende de `030` y del endpoint de pausa (P-01); hasta entonces RF-08 |
| Sin datos inventados | La app no simula el borrado: solo refleja la respuesta del backend |
| Accesibilidad | RNF-03 |

## 4. Archivos

| Archivo | Cambio |
|---|---|
| `core/network/.../OwnerVenuesApi.kt` | `delete` y `unpublish` |
| `core/domain/.../OwnerVenues.kt` | métodos del repositorio y casos de uso |
| `core/data/.../OwnerVenuesRepositoryImpl.kt` | llamadas y mapeo de errores |
| `app/.../ownervenues/VenueWizardViewModel.kt` | `askStateChange`, `applyStateChange` y estado del diálogo |
| `app/.../ownervenues/VenueWizardReview.kt` | sección «Estado del salón» |
| `app/.../ownervenues/VenueStateDialog.kt` (nuevo) | diálogos de pausar y eliminar |
| `app/.../ownervenues/OwnerVenuesScreen.kt` | aviso «Eliminamos…» y estado «Pausado» (P-02) |
| `app/.../venuedetail/` | 404 → «Este salón ya no está disponible.» |
| `res/values/venue_state_strings.xml` (nuevo) | textos |

## 5. Riesgos

| Riesgo | Mitigación |
|---|---|
| El backend cambia el contrato de pausa | No se programa la parte de pausa hasta cerrar P-01 |
| Eliminar por accidente | Diálogo explícito con botón rojo (RF-04) |
| `GET /venues/mine` sigue devolviendo salones eliminados | La app filtra `status == "deleted"` por si acaso |
