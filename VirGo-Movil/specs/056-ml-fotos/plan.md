# Plan — 056 Revisión de fotos con Machine Learning en el teléfono

| Campo | Valor |
|---|---|
| Módulo | `056-ml-fotos` |
| Estado | Pedido por Karasu (2026-12-08, «me está faltando la parte de machine learning»); pendiente de su visto bueno del PR |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

| Capa | Pieza |
|---|---|
| `core/domain` | `ImageContentChecker` (interfaz), `ImageLabel`, `PhotoCheck`, `PhotoContentPolicy` (umbral y lista de etiquetas), `CheckPhotoUseCase` |
| `app/ml` | `MlKitImageContentChecker` (ML Kit `image-labeling` 17.0.9, modelo base incluido) y `MlModule` |
| `app/ui/media` | `rememberCheckedImagePicker`: etiqueta, decide y muestra el aviso; lo usan `VenueWizardScreen` y `ProviderGallery` |

La lógica de decisión vive en el dominio y se prueba sin Android; el adaptador de ML Kit es delgado.
