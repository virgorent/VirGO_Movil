# Verificación — 051 Dirección real, distancia y «Cómo llegar»

| Campo | Valor |
|---|---|
| Módulo | `051-direccion-y-distancia` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-04, «apruebo 051 we dale») |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

| Criterio | Evidencia | Resultado |
|---|---|---|
| CA-01 | `OwnerVenuesScreenTest`, `VenueWizardScreen` (fotos en «Revisar») | ✅ |
| CA-02 | `VenueWizardPlaceTest` | ✅ |
| CA-03 | `VenueWizardPlaceTest` (zona y sin coincidencia) | ✅ |
| CA-04 | `VenueWizardPlaceTest` (Geocoder no disponible) | ✅ |
| CA-05 | `GeoTest`, `BetaCatalogDistanceTest`, emulador: «a ~1 km» y «a ~13 km» | ✅ |
| CA-06 | `BetaCatalogDistanceTest`, emulador | ✅ |
| CA-07 | `BetaCatalogDistanceTest`, emulador con «Juriquilla, Qro.» | ✅ |
| CA-08 | `GeoTest`, emulador: Google Maps abre con las coordenadas | ✅ |
| CA-09 | Revisión de código: el punto de partida no sale del teléfono | ✅ |
| CA-10 | Teléfono de ccabrera-dev8 | ⏳ |

## Gates

- [ ] ktlint, detekt, lint y pruebas unitarias en verde.
- [ ] Gitleaks en verde.
- [ ] Aceptación visual de ccabrera-dev8.
