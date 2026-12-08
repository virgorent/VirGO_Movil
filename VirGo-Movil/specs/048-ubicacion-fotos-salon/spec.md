# Spec — 048 Ubicación y fotos del salón

| Campo | Valor |
|---|---|
| Módulo | `048-ubicacion-fotos-salon` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Versión | 0.1.0 |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Propietario |
| Fuente | `PATCH /api/v1/venues/{id}` con `location` y `photos` (existe); `POST /api/v1/uploads` (contrato §8, pendiente) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Los salones de producción no tienen ubicación ni fotos: el mapa de `043` queda vacío y las tarjetas sin imagen. El propietario no tenía forma de agregarlas desde la app. Objetivo: que el propietario ubique su salón con el GPS y suba, ordene y quite fotos al editarlo.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | En el paso «Revisar» del asistente, cuando el salón ya está guardado, aparecen «Ubicación en el mapa» y «Fotos». |
| RF-02 | «Usar mi ubicación actual» pide el permiso aproximado y manda `PATCH {location:{type:"Point",coordinates:[lng,lat]}}`; sin ubicación lo explica y no cambia nada. |
| RF-03 | «Agregar foto» abre el selector de fotos del sistema (sin permiso de almacenamiento), sube la imagen con `POST /uploads` (`purpose=venue_photo`) y guarda la lista completa con `PATCH {photos:[{url,order}]}`. |
| RF-04 | Solo se aceptan JPG o PNG de hasta 5 MB y como máximo 10 fotos; se revisa antes de subir. |
| RF-05 | Cada foto se puede quitar o volver portada (la primera de la lista). |
| RF-06 | Si `/uploads` no existe (`404`/`501`) se avisa que subir fotos aún no está disponible. |
| RF-07 | Si el servidor no devuelve `location` en la respuesta, la pantalla conserva el punto enviado. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | Las coordenadas del propietario solo se envían al guardar el salón; no se guardan en el teléfono. |
| RNF-02 | La imagen se lee con un límite de 5 MB + 1 byte para no cargar archivos grandes completos. |
| RNF-03 | Botones de foto con descripción numerada para TalkBack. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Ubicación con la longitud primero y `type` |
| CA-02 | Sin ubicación |
| CA-03 | Subir y agregar |
| CA-04 | Sin `/uploads` |
| CA-05 | Validación local |
| CA-06 | Portada y quitar |
| CA-07 | Revisión en teléfono |

## 5. Fuera de alcance

- Elegir el punto moviendo un marcador en el mapa.
- Recortar o comprimir fotos en el teléfono.
- Plano del salón (`floorPlanUrl`).
