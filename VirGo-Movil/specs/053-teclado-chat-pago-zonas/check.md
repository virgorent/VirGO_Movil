# Verificación — 053

| Criterio | Cómo se verifica | Estado |
|---|---|---|
| CA-01 Teclado no tapa campos | Cambio global en `VirGoApp`; teléfono de ccabrera-dev8 (2026-12-07) | ✅ |
| CA-02 Chat con caja fija y auto-scroll | `AiScreensTest` (20 mensajes: se ve el último y la caja) | ✅ |
| CA-03 Confirmación de pago | `OwnerCalendarViewModelTest`, `BookingsRepositoryImplTest`; real cuando exista el endpoint | ✅ (sin backend) |
| CA-04 Sin zona para el dueño | `OwnerVenuesScreenTest` | ✅ |
| CA-06 Aviso de borrar cuenta por rol | `AccountProfileScreenTest` | ✅ |
| CA-05 Suite en verde | ktlint, detekt, lint y pruebas (2026-12-06) | ✅ |
| Aceptación visual | ccabrera-dev8 en su teléfono (2026-12-07, «ya lo probé») | ✅ |
