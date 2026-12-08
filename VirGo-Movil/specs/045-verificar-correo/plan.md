# Plan — 045 Verificar correo

| Campo | Valor |
|---|---|
| Módulo | `045-verificar-correo` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `EmailVerificationRepository` (`verify`, `requestCode`). |
| `core/network` | `AuthApi.verifyEmail` y `requestEmailVerification`; `EmailVerifyRequestDto`. |
| `core/data` | `EmailVerificationRepositoryImpl`; `501` cuenta como endpoint ausente. |
| `app` | `VerifyEmailViewModel`, `VerifyEmailScreen`, `VerifyEmailRoute(email, fromProfile)`; `LocalVerifyEmail` en el perfil. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Reenviar usa `{email}` como `password/forgot` | Mismo patrón que el backend ya usa; el contrato se pide en el mensaje al equipo. |
| D-02 | La verificación es opcional | El backend no exige cuenta verificada para iniciar sesión. |
