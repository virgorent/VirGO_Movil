# Spec — 063 Denunciar, bloquear, editar perfil y cambiar contraseña

| Campo | Valor |
|---|---|
| Módulo | `063-denunciar-bloquear-cuenta` |
| Estado | Aprobado por ccabrera-dev8 en chat (2026-12-09) |
| Versión | 0.1.0 |
| Fecha | 2026-12-09 |
| Constitución | v1.2.0 |
| Rol | Todos con sesión |
| Backend | `113-denuncias-bloqueos-perfil-contrasena` (VirGO_Backend #117) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Google Play exige que una app con contenido de usuarios permita denunciarlo y bloquear personas. Tampoco existía editar el perfil ni cambiar la contraseña con sesión. Costo cero: usa solo el backend existente.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | «Denunciar» en el chat (a la otra persona), en cada reseña, en el detalle del salón (con sesión) y en el del proveedor. Pide motivo (spam, inapropiado, acoso, fraude, otro) y detalle opcional (≤ 500). |
| RF-02 | Tras denunciar se muestra «Gracias. Revisaremos tu denuncia.»; si falla, un error con reintento. |
| RF-03 | «Bloquear» en el chat, con confirmación. Si el envío responde `403`, el chat dice «No puedes enviar mensajes a esta persona.». |
| RF-04 | Perfil → «Personas bloqueadas» lista y permite desbloquear. |
| RF-05 | Perfil → «Editar perfil» cambia nombre (1–100) y teléfono (1–16) y recarga el perfil. |
| RF-06 | Perfil → «Cambiar contraseña» pide la actual y la nueva (8–128, distinta). Al cambiarla se cierra la sesión con «Cambiaste tu contraseña. Entra de nuevo con la nueva.». Muestra «contraseña incorrecta» y el bloqueo de 15 min (`429`). |

## 3. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** un chat con `otherUserId`, **entonces** se ofrecen «Denunciar» y «Bloquear» para esa persona. |
| CA-02 | **Dado** una denuncia sin motivo, **entonces** no se envía; con motivo, se envía y se agradece. |
| CA-03 | **Dado** un envío con `403`, **entonces** se explica el bloqueo. |
| CA-04 | **Dado** un nombre vacío, **entonces** no se guarda; uno válido se guarda y recarga. |
| CA-05 | **Dado** un cambio de contraseña correcto, **entonces** la sesión termina con `PASSWORD_CHANGED`. |
