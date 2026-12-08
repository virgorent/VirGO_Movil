# Plan — 047 Ayuda y contacto

| Campo | Valor |
|---|---|
| Módulo | `047-ayuda` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `ContactRepository`, `ContactMessage` con validación. |
| `core/network` | `ContactApi` y `ContactRequestDto`. |
| `core/data` | `ContactRepositoryImpl`; `Response.unit()` compartido en `ContractCall.kt`. |
| `app` | `HelpViewModel`, `HelpCenter`; ruta compartida `help`. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Preguntas frecuentes locales | No requieren backend y funcionan sin red. |
| D-02 | Límite de 1000 | El backend rechaza 1500 (`096` CA-02). |
