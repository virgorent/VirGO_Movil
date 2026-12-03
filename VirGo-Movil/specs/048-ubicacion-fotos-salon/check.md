# Verificación — 048 Ubicación y fotos del salón

| Campo | Valor |
|---|---|
| Módulo | `048-ubicacion-fotos-salon` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

| Criterio | Evidencia | Resultado |
|---|---|---|
| CA-01 | `VenueMediaRepositoryImplTest.locationGoesLongitudeFirstAndIsReadBack`, `VenueMediaViewModelTest.locationIsSavedEvenIfServerDoesNotEchoIt` | ✅ |
| CA-02 | `noLocationExplainsAndSavesNothing` | ✅ |
| CA-03 | `uploadIsMultipartWithPurpose`, `uploadedPhotoIsAppended` | ✅ |
| CA-04 | `missingUploadEndpointSaysUnavailable`, `missingUploadEndpointIsNotFound` | ✅ |
| CA-05 | `wrongTypeOrTooBigIsRejectedLocally`, `maxPhotosBlocksAdding` | ✅ |
| CA-06 | `coverMovesPhotoFirstAndRemoveDrops`, `photosAreSentWithOrder` | ✅ |
| CA-07 | Emulador o teléfono | ⏳ |

## Gates

- [x] ktlint, detekt, lint y pruebas unitarias en verde.
- [ ] Gitleaks en verde.
- [x] Aceptación visual de ccabrera-dev8 (2026-12-03, «Aceptado we») en su teléfono con el APK de #65 (`c934440`) contra producción.
