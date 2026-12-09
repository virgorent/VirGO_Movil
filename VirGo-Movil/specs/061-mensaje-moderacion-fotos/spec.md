# Spec — 061 Mostrar el mensaje del servidor al rechazar una foto

| Campo | Valor |
|---|---|
| Módulo | `061-mensaje-moderacion-fotos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «lo quiero en 15 min», camino rápido) a pedido de Karasu |
| Versión | 0.1.0 |
| Fecha | 2026-12-08 |
| Constitución | v1.2.0 |
| Rol | Propietario y proveedor |
| Fuente | Backend PR #112 (spec `907`, moderación de fotos con Amazon Rekognition en `POST /uploads/confirm`) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

El backend revisa cada foto con Amazon Rekognition al confirmarla. Si la rechaza, hoy la app muestra «Elige una imagen JPG o PNG de hasta 5 MB.» o «Algo falló en el servidor», que confunde. La app debe mostrar el texto que manda el servidor.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | 400 (`ValidationProblem`) al subir una foto: se muestra `errors.file[0]`. Si no viene, el texto genérico de siempre. |
| RF-02 | 503 (`ProblemDetails`) al subir una foto: se muestra `title`; la persona puede volver a elegir la foto para reintentar. |
| RF-03 | Aplica en las fotos del salón (asistente) y en la galería del proveedor, las dos pantallas que suben fotos. |

## 3. Decisiones

| # | Tema | Decisión |
|---|---|---|
| D-01 | `AppError.Server` | Gana el campo opcional `title` (Problem Details) para todos los 5xx; nadie más lo usa todavía. |
| D-02 | `060` (modelo en el teléfono) | En pausa: la moderación del servidor cubre desnudos, violencia y armas y no se puede brincar. |
| D-03 | Perfil y gigs | El perfil del proveedor y sus gigs no suben fotos propias; su galería es la de RF-03. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** un 400 con `errors.file`, **cuando** falla la subida, **entonces** se ve ese texto. |
| CA-02 | **Dado** un 503 con `title`, **cuando** falla la subida, **entonces** se ve ese texto y se puede elegir la foto otra vez. |
| CA-03 | **Dado** un 400 sin `errors.file`, **entonces** se ve el texto genérico. |
