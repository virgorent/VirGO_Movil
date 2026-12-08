# Verificación — 055 Eliminar y pausar un salón

| Campo | Valor |
|---|---|
| Módulo | `055-eliminar-pausar-salon` |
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
- RF-09: el salón pausado se sigue viendo como «Borrador» hasta que Rafa responda P-02 (cómo distinguirlo).
- Contrato propuesto (§8) sin confirmar (T5502): si el backend cambia rutas o códigos, se ajusta el repositorio.

## 4. Memoria

- [x] Entrada en `memoria.md` (2026-12-08).
