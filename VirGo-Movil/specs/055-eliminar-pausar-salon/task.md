# Tareas — 055 Eliminar y pausar un salón

| Campo | Valor |
|---|---|
| Módulo | `055-eliminar-pausar-salon` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Trazabilidad | Depende de | Estado |
|---|---|---|---|---|
| T5501 | 🧑 Aprobar el spec | — | — | ✅ 2026-12-08 |
| T5502 | 🧑 Confirmar el contrato con Rafa (P-01, P-02, P-03) | §8 | — | ⏳ |
| T5503 | Red y dominio: `delete`, `unpublish` y casos de uso; mapeo de 204, 409, 404 y 501 | RF-05 a RF-08 | T5501 | ✅ 2026-12-08 |
| T5504 | ViewModel: pedir y aplicar cambio de estado, sin doble envío | RF-02, RF-04, RNF-02 | T5503 | ✅ 2026-12-08 |
| T5505 | UI: sección «Estado del salón», diálogos y aviso en «Mis salones» | RF-01 a RF-05, RF-09, RNF-03 | T5504 | 🟡 2026-12-08 (sin «Ir al calendario» ni «Pausado»; ver check §3) |
| T5506 | Cliente: detalle de salón eliminado | RF-10 | T5503 | ✅ 2026-12-08 (ya cubierto por `venue_detail_not_found`) |
| T5507 | Pruebas de repositorio, ViewModel y pantalla | RNF-05 | T5505, T5506 | ✅ 2026-12-08 |
| T5508 | Prueba en emulador contra el backend con `030` | CA-01 a CA-07 | T5507, backend | ⏳ |
