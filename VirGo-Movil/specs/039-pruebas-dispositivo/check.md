# Check — 039 Pruebas automatizadas en dispositivo físico

| Campo | Valor |
|---|---|
| Módulo | `039-pruebas-dispositivo` |
| Estado | Aprobado por Karasu (2026-11-29) |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

| Control | Evidencia | Estado |
|---|---|---|
| Spec aprobado | `memoria.md`, 2026-11-29 | ✅ |
| CA-01 Suite sin cuenta en el celular | CPH2743, Android 16, 2026-11-29: 14 pruebas, 11 correctas, 0 fallidas, 3 omitidas, 85 s | ✅ |
| CA-02 Sesión del cliente con cuenta de pruebas | Reporte | ⏳ |
| CA-03 Reporte HTML generado | `app/build/reports/androidTests/connected/debug/index.html` | ✅ |
| CA-04 ktlint y detekt | `ktlintCheck`, `detekt` y `assembleDebugAndroidTest` en verde (2026-11-29) | ✅ |
| RNF-01 Sin credenciales en el repositorio | `git grep` y Gitleaks | ⏳ |
