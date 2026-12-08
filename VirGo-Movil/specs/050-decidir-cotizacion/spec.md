# Spec — 050 Aceptar o rechazar cotización

| Campo | Valor |
|---|---|
| Módulo | `050-decidir-cotizacion` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Versión | 0.1.0 |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Cliente |
| Fuente | `POST /api/v1/quotes/{id}/accept` y `/reject` (existen en el backend) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

El backend ya permite al cliente aceptar o rechazar una cotización respondida, pero la app no lo usaba: las cotizaciones se quedaban en «Respondida».

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | En el detalle de una cotización «Respondida» aparecen «Aceptar cotización» y «Rechazar cotización». |
| RF-02 | Rechazar pide confirmación; aceptar no. |
| RF-03 | Al decidir, el estado cambia en el detalle y en la lista sin recargar. |
| RF-04 | Una cotización aceptada sigue permitiendo «Reservar»; una rechazada no. |
| RF-05 | Si falla (`409`, red), la cotización queda igual y se avisa. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | El aviso de error se anuncia a TalkBack. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Aceptar actualiza detalle y lista |
| CA-02 | Fallo conserva el estado |
| CA-03 | Solo respondidas |
| CA-04 | Rutas del backend |
| CA-05 | Revisión visual |

## 5. Fuera de alcance

- Contraoferta del cliente.
