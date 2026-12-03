# Verificación — 043 Salones cercanos con mapa

| Campo | Valor |
|---|---|
| Módulo | `043-salones-cercanos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «dale con todo») |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

| Criterio | Evidencia | Resultado |
|---|---|---|
| CA-01 | `BetaCatalogViewModelTest.grantedLocationSearchesNearbyWithDefaultRadius` y `VenueRepositoryImplTest` | ✅ |
| CA-02 | `deniedPermissionKeepsNormalListWithoutError` | ✅ |
| CA-03 | `nearbySearchSendsRoundedLocationWithFiltersAndMapsDistance` | ✅ |
| CA-04 | `nearbyFailureFallsBackToNormalList` y `nearbyValidationErrorIsAFailure` | ✅ |
| CA-05 | `VenueRepositoryImplTest` (longitud primero) | ✅ |
| CA-06 | `NearbySectionTest.onlyVenuesWithCoordinatesBecomePins` | ✅ |
| CA-07 | Captura en emulador | ⏳ |

## Gates

- [x] ktlint, detekt, lint y pruebas unitarias en verde.
- [ ] `dependency-review` sin vulnerabilidades altas (MapLibre).
- [ ] Gitleaks en verde.
- [ ] Aceptación visual de ccabrera-dev8.
