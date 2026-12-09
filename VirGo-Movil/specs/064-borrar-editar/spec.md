# Spec — 064 Borrar evento y servicio de agenda; editar y borrar reseña

| Campo | Valor |
|---|---|
| Módulo | `064-borrar-editar` |
| Estado | Aprobado por ccabrera-dev8 en chat (2026-12-09, «Sí, los cuatro») |
| Versión | 0.1.0 |
| Fecha | 2026-12-09 |
| Constitución | v1.2.0 |
| Rol | Cliente (evento y reseña), proveedor (agenda) |
| Backend | `042`, `047`, `076` y `077` (VirGO_Backend #123) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Cuatro datos propios se podían crear y editar, pero no borrar (evento, servicio de agenda) o no se podían editar ni borrar (reseña). Este spec completa esas acciones. Costo cero: usa solo el backend existente.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al editar un evento, «Borrar evento» pide confirmación y lo borra junto con sus invitados y pendientes. Vuelve a la lista actualizada. Un 404 cuenta como ya borrado. |
| RF-02 | Al editar un servicio de la agenda, «Borrar servicio» pide confirmación y lo quita. Un servicio que viene de una cotización aceptada no muestra el botón y explica por qué. Si el servidor responde 409, se avisa sin cerrar el formulario. |
| RF-03 | En «Calificar el salón» del comprobante, si la persona ya calificó ese salón, ve «Tu reseña» con «Editar reseña» y «Borrar reseña». Editar reutiliza el formulario («Guardar cambios»). Borrar pide confirmación y después permite volver a calificar. |
| RF-04 | Cada borrado usa una sola confirmación («Borrar» en rojo, «Cancelar»). Un 401 cierra la sesión como en el resto de la app. |

## 3. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** un evento propio, **cuando** se confirma «Borrar evento», **entonces** desaparece de «Mi evento». |
| CA-02 | **Dado** un servicio capturado a mano, **cuando** se confirma «Borrar servicio», **entonces** desaparece de la semana. Un servicio con `quoteId` no ofrece borrar. |
| CA-03 | **Dado** una reseña propia, **cuando** se edita, **entonces** el salón muestra el texto y las estrellas nuevas. **Cuando** se borra, **entonces** el salón ya no la muestra y se puede calificar otra vez. |

## 4. Fuera de alcance

- Borrar mensajes, denuncias o respuestas de reseña: se conservan para moderación.
- Borrar o cancelar cotizaciones y reservas: tienen sus propios flujos de estado.
