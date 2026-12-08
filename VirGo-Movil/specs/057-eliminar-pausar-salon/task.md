# Tareas — 057 Eliminar y pausar un salón

| Campo | Valor |
|---|---|
| Módulo | `057-eliminar-pausar-salon` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Trazabilidad | Depende de | Estado |
|---|---|---|---|---|
| T5701 | 🧑 Aprobar el spec | — | — | ✅ 2026-12-08 |
| T5702 | 🧑 Confirmar el contrato con Rafa (P-01, P-02, P-03) | §8 | — | ✅ 2026-12-08 (contrato tal cual; `publishedAt` para «Pausado») |
| T5703 | Red y dominio: `delete`, `unpublish` y casos de uso; mapeo de 204, 409, 404 y 501 | RF-05 a RF-08 | T5701 | ✅ 2026-12-08 |
| T5704 | ViewModel: pedir y aplicar cambio de estado, sin doble envío | RF-02, RF-04, RNF-02 | T5703 | ✅ 2026-12-08 |
| T5705 | UI: sección «Estado del salón», diálogos y aviso en «Mis salones» | RF-01 a RF-05, RF-09, RNF-03 | T5704 | 🟡 2026-12-08 (sin «Ir al calendario»; ver check §3) |
| T5706 | Cliente: detalle de salón eliminado | RF-10 | T5703 | ✅ 2026-12-08 (ya cubierto por `venue_detail_not_found`) |
| T5707 | Pruebas de repositorio, ViewModel y pantalla | RNF-05 | T5705, T5706 | ✅ 2026-12-08 |
| T5708 | Prueba en emulador contra el backend con `030` | CA-01 a CA-07 | T5707, backend | ⏳ |
