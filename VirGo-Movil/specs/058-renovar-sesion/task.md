# Tareas — 058 Mantener la sesión abierta

| Campo | Valor |
|---|---|
| Módulo | `058-renovar-sesion` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Trazabilidad | Depende de | Estado |
|---|---|---|---|---|
| T5801 | 🧑 Aprobar el spec | — | — | ✅ 2026-12-08 |
| T5802 | 🧑 Confirmar el contrato con Rafa (P-01 a P-04) y backend `013` | §8 | — | 🟡 2026-12-08 contrato confirmado; backend en rama local de Rafa (`feat/058-auth-refresh`), sin PR |
| T5803 | Guardar refresh token: `StoredSession`, `SessionCodec` v2 y lectura de v1 | RF-01, RF-08 | T5801 | ✅ 2026-12-08 |
| T5804 | Red y datos: `AuthApi.refresh` y `AuthRepository.refresh` | RF-04, CA-07 | T5801 | ✅ 2026-12-08 (`RefreshApi` con cliente propio y `SessionRefreshRepository`, no `AuthRepository`) |
| T5805 | `SessionRepository.renew()` con una sola renovación a la vez, al abrir y anticipada | RF-02, RF-03, RF-05, RF-06, RF-07 | T5803, T5804 | ✅ 2026-12-08 |
| T5806 | `Authenticator` de OkHttp para 401 con un solo reintento | RF-04 | T5805 | ✅ 2026-12-08 |
| T5807 | Pruebas de codec, repositorio, sesión y `Authenticator` | RNF-05 | T5806 | ✅ 2026-12-08 |
| T5808 | Prueba en emulador contra el backend con `013` | CA-01 a CA-07 | T5807, backend | ⏳ |
