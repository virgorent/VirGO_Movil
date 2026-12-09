# Verificación — 061 Mostrar el mensaje del servidor al rechazar una foto

| Campo | Valor |
|---|---|
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 400 con `errors.file` | `UploadMessageTest.badRequestUsesTheFirstFileError`, `ProviderGalleryViewModelTest.moderatedPhotoShowsTheServerMessage` | ✅ |
| CA-02 503 con `title` | `UploadMessageTest.serviceUnavailableUsesTheTitle` | ✅ |
| CA-03 400 sin texto | `UploadMessageTest.withoutAServerTextTheScreenKeepsItsOwn` | ✅ |
| Emulador con el #112 desplegado | — | ⏳ |
