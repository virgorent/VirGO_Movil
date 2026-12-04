# Spec — 045 Verificar correo

| Campo | Valor |
|---|---|
| Módulo | `045-verificar-correo` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Versión | 0.1.0 |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Cliente, propietario y proveedor |
| Fuente | Backend `POST /api/v1/auth/email/verify` (existe); `POST /api/v1/auth/email/verify/request` (pendiente) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

El registro del backend manda un código de 6 dígitos que vence en 15 minutos, pero la app nunca lo pedía: las cuentas se quedaban sin verificar. Objetivo: pedir el código al terminar el registro y poder verificar después desde el perfil.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al registrarse, la app abre «Verifica tu correo» con el correo de la cuenta y un campo de 6 dígitos. |
| RF-02 | «Verificar» llama `POST /auth/email/verify {email, code}`; `204` marca la cuenta verificada y lleva al login. |
| RF-03 | Un `400` muestra «Código incorrecto o vencido» sin borrar lo escrito. |
| RF-04 | «Reenviar código» llama `POST /auth/email/verify/request {email}`; si el backend responde `404` o `501`, avisa que reenviar aún no está disponible. |
| RF-05 | «Hacerlo después» lleva al login; la verificación no bloquea el uso de la app. |
| RF-06 | En el perfil, si la cuenta no está verificada, la fila «Verificación» abre la misma pantalla y al terminar regresa al perfil. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | El código no se guarda en disco ni en registros. |
| RNF-02 | El campo acepta solo dígitos y máximo 6. |
| RNF-03 | Textos en español y áreas táctiles de 48 dp. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Código correcto marca verificado |
| CA-02 | Código incorrecto avisa |
| CA-03 | Reenviar sin endpoint avisa |
| CA-04 | Solo 6 dígitos |
| CA-05 | Perfil abre la verificación |

## 5. Fuera de alcance

- Verificar por SMS.
- Bloquear funciones a cuentas sin verificar (lo decide el backend).
