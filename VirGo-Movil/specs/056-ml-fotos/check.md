# Check — 056 Revisión de fotos con Machine Learning en el teléfono

| Campo | Valor |
|---|---|
| Módulo | `056-ml-fotos` |
| Estado del spec | Pedido por Karasu (2026-12-08, «me está faltando la parte de machine learning»); pendiente de su visto bueno del PR |

| CA | Evidencia | Estado |
|---|---|---|
| CA-01 Foto de salón se sube | `PhotoContentPolicyTest.venueLabelAboveThresholdIsAllowed` | ✅ |
| CA-02 Foto ajena pregunta | `PhotoContentPolicyTest.unrelatedPhotoShowsItsTopThreeLabels` | ✅ |
| CA-03 Sin etiquetado se sube | `PhotoContentPolicyTest.unavailableLabelerNeverBlocksTheUpload` | ✅ |
| CA-04 Teléfono | Captura | ⏳ |
| Bloqueo de contenido explícito | No disponible en el modelo base (D-01) | ➖ |
