# Tareas — 040 Certificate pinning de la API

| Campo | Valor |
|---|---|
| Módulo | `040-certificate-pinning` |
| Estado | Aprobado por Karasu (2026-11-29, «Apruebo 040») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Verificación | Estado |
|---|---|---|---|
| T4001 | Calcular pins de la cadena real y de las raíces de Amazon | `openssl` (plan §2) | ✅ |
| T4002 | `pin-set` en los XML de producción y desarrollo | `CertificatePinningConfigTest` | ✅ |
| T4003 | Prueba de configuración con ventana de renovación de 60 días | 5/5 en verde | ✅ |
| T4004 | Lint, ktlint y detekt | Salida de Gradle | ✅ |
| T4005 | Prueba en celular: el catálogo carga desde la API (CA-05) | logcat sin errores TLS | ⏳ |
| T4006 | Registrar aprobación en `memoria.md` | Entrada del 2026-11-29 | ✅ |
