# Spec — 056 Revisión de fotos con Machine Learning en el teléfono

| Campo | Valor |
|---|---|
| Módulo | `056-ml-fotos` |
| Estado | Pedido por Karasu (2026-12-08, «me está faltando la parte de machine learning»); pendiente de su visto bueno del PR |
| Versión | 0.1.0 |
| Fecha | 2026-12-08 |
| Constitución | v1.2.0 |
| Rol | Propietario y proveedor |
| Fuente | Flujo de fotos `048`/`049` (`ImageUploader`, `VenueWizard`, `ProviderGallery`) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La auditoría pregunta «¿Qué funciones de Machine Learning se ocupan en la app?» y «¿Se valida la carga de imágenes para evitar subir contenido inapropiado?». Hasta ahora el servidor solo revisaba que la foto fuera JPG/PNG real de hasta 5 MB. Este spec agrega una revisión **en el teléfono** con Google ML Kit Image Labeling (modelo base incluido en la app): sin red, sin costo y sin enviar la foto a ningún servicio.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al elegir una foto para un salón o para la galería del proveedor, la app la etiqueta en el teléfono **antes** de subirla. |
| RF-02 | Si ninguna etiqueta con confianza ≥ 0.6 pertenece a la lista de etiquetas de salones y eventos, muestra «Esta foto no parece de un salón o evento. ¿Subirla de todos modos?» con **Subir** y **Elegir otra**. No bloquea: la persona decide. |
| RF-03 | Si el etiquetado no está disponible o falla, la foto se sube como antes, sin preguntar. |
| RF-04 | La lista de etiquetas relacionadas solo usa nombres que existen en el modelo base (lista oficial: developers.google.com/ml-kit/vision/image-labeling/label-map). |

## 3. Decisiones y límites (dichos tal cual)

| # | Tema | Decisión |
|---|---|---|
| D-01 | **Bloqueo de contenido inapropiado** | **No se implementa.** El modelo base no tiene etiquetas de contenido explícito, armas ni similares (no existen «Nudity», «Underwear», «Weapon»…). Las únicas cercanas son «Swimwear», «Alcohol» y «Wine», que son normales en fotos de eventos (albercas, barras), así que bloquearlas daría falsos positivos. **ML Kit no detecta contenido explícito de forma confiable**: para eso haría falta un servicio de moderación (por ejemplo, Amazon Rekognition o Google Cloud Vision SafeSearch), que tiene costo y envía la foto a un tercero. |
| D-02 | **Sugerir categorías del salón** a partir de las etiquetas | **No se implementa.** El tipo de salón se elige en el primer paso del asistente y las fotos después; además el catálogo no tiene «Alberca». Mostrarlo obligaría a regresar de paso. |
| D-03 | Umbral | 0.6 para contar una etiqueta como relacionada; el modelo devuelve etiquetas desde 0.5. |
| D-04 | Tamaño | El modelo base agrega unos 5–6 MB al APK. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | La foto no sale del teléfono para esta revisión; no se guardan las etiquetas. |
| RNF-02 | La revisión se hace con la imagen reducida a ~1024 px, en segundo plano. |
| RNF-03 | Aviso de privacidad actualizado (sección de seguridad). |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** una foto de un salón (etiqueta «Room» ≥ 0.6), **entonces** se sube sin preguntar. |
| CA-02 | **Dado** una foto sin etiquetas de salón o evento (por ejemplo, un auto o una mascota), **entonces** aparece el aviso con «Subir» y «Elegir otra». |
| CA-03 | **Dado** que el etiquetado falla, **entonces** la foto se sube como antes. |
| CA-04 | Prueba en teléfono con una foto de salón y otra de un objeto ajeno. |
