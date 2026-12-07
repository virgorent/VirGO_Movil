# Tareas — 039 Pruebas automatizadas en dispositivo físico

| Campo | Valor |
|---|---|
| Módulo | `039-pruebas-dispositivo` |
| Estado | Aprobado por Karasu (2026-11-29) |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

**Estados:** ⏳ Pendiente · 🔄 En curso · ✅ Hecha

| ID | Tarea | Verificación | Estado |
|---|---|---|---|
| T3900 | Registrar la aprobación en `memoria.md` | Entrada del 2026-11-29 | ✅ |
| T3901 | Configurar runner, Orchestrator y dependencias de `androidTest` | `assembleDebugAndroidTest` compila | ✅ |
| T3902 | Pruebas de Visitante y Acceso | Pasan en el celular | ✅ |
| T3903 | Pruebas de Seguridad | Pasan en el celular | ✅ |
| T3904 | Pruebas de Sesión del cliente (con cuenta) | Pasan con cuenta; se omiten sin ella | 🔄 (se omiten bien; falta corrida con cuenta) |
| T3905 | Script `pruebas-dispositivo.ps1` | Ejecuta la suite y muestra el reporte | ✅ |
| T3906 | ktlint y detekt sobre `androidTest` | Salida de Gradle | ✅ |
| T3907 | Corrida completa en el celular de Karasu | Reporte HTML | 🔄 (sin cuenta: 11 ✅, 3 omitidas) |
