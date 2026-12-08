# Plan — 050 Aceptar o rechazar cotización

| Campo | Valor |
|---|---|
| Módulo | `050-decidir-cotizacion` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `QuotesRepository.decide`; `Quote.canDecide`; `canBook` incluye «Aceptada». |
| `core/network` | `QuotesApi.accept` y `reject`. |
| `core/data` | `QuotesRepositoryImpl.decide`. |
| `app` | `QuotesViewModel.decide`, `QuoteDecision`. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Aceptada sigue reservable | El backend no exige estado para reservar; aceptar es una señal, no un bloqueo. Cambia `008` RF-11. |
