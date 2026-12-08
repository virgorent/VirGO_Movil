# Verificación — 057 Eliminar y pausar un salón

| Campo | Valor |
|---|---|
| Módulo | `057-eliminar-pausar-salon` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

## 1. Criterios de aceptación

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 pausar | `VenueStateViewModelTest.pauseAsksFirstAndThenReturnsToDraft`; aviso en «Mis salones» (`OwnerVenuesScreenTest`) | 🟡 falta emulador |
| CA-02 volver a publicar | Reutiliza «Publicar» del asistente cuando el salón no está publicado | 🟡 falta emulador |
| CA-03 eliminar | `deleteRemovesTheVenue`, `deleteSucceedsOnNoContent`, `mineHidesDeletedVenues` | 🟡 falta emulador |
| CA-04 409 con reservaciones próximas | `activeBookingsKeepTheServerReason`, `deleteConflictKeepsTheServerReason`, `refusalShowsTheServerReasonOrTheDefault` | 🟡 falta emulador |
| CA-05 cancelar el diálogo | `backClosesTheDialogWithoutCallingTheServer`, `deleteAsksBeforeConfirming` | ✅ |
| CA-06 sin endpoint | `notFoundWhileStillListedMeansTheServerLacksTheEndpoint`; 501 → endpoint ausente en `deleteMapsOtherStatusCodes` | ✅ |
| CA-07 historial del cliente | Depende del backend (`030` conserva el nombre en las reservaciones) | ⏳ backend |

## 2. Calidad

- [x] ktlint, detekt y lint en verde (2026-12-08).
- [x] Pruebas unitarias y de pantalla en verde (2026-12-08).
- [ ] Aceptación visual de ccabrera-dev8.

## 3. Desviaciones

- RF-06: no hay botón «Ir al calendario»; el texto del aviso dice que se cancelen desde el calendario. Se agrega cuando haya navegación directa desde «Editar salón».
- RF-09: resuelto con `publishedAt` (P-02); «Pausado» en «Mis salones» (`pausedVenueShowsItsOwnBadge`, `draftThatWasPublishedIsPaused`).
- Contrato confirmado por Rafa el 2026-12-08 (T5702); su implementación del backend aún no está publicada.

## 4. Memoria

- [x] Entrada en `memoria.md` (2026-12-08).
