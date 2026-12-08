# Verificación — 058 Mantener la sesión abierta

| Campo | Valor |
|---|---|
| Módulo | `058-renovar-sesion` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

## 1. Criterios de aceptación

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 renovación con la app abierta | — | ⏳ |
| CA-02 sesión al abrir al día siguiente | — | ⏳ |
| CA-03 refresh rechazado o vencido | — | ⏳ |
| CA-04 sin internet | — | ⏳ |
| CA-05 una sola renovación concurrente | — | ⏳ |
| CA-06 logout invalida el refresh token | — | ⏳ |
| CA-07 backend sin `/auth/refresh` | — | ⏳ |

## 2. Calidad

- [ ] ktlint, detekt y lint en verde.
- [ ] Pruebas unitarias en verde.
- [ ] Prueba en emulador (T5808).

## 3. Memoria

- [ ] Entrada en `memoria.md` al cerrar.
