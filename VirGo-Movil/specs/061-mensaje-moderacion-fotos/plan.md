# Plan — 061 Mostrar el mensaje del servidor al rechazar una foto

| Campo | Valor |
|---|---|
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

1. `AppError.Server(traceId, title)` y el mapeo de Problem Details lo llena.
2. `uploadMessage(error)` en `ui/media`: 400 → `fields["file"][0]`; 5xx → `title`.
3. `VenueWizardUiState.photoMessage` y `ProviderGalleryUiState.message` guardan el texto; la pantalla lo prefiere sobre el genérico.
4. Pruebas: `UploadMessageTest` y `ProviderGalleryViewModelTest.moderatedPhotoShowsTheServerMessage`.
