# Spec — 046 Avisos

| Campo | Valor |
|---|---|
| Módulo | `046-avisos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Versión | 0.1.0 |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Cliente, propietario y proveedor |
| Fuente | Backend `090`–`092` (`GET /notices`, `PATCH /notices/{id}/read`, `POST /notices/read-all`); pendientes en producción |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La campana de Explorar ya contaba avisos sin leer, pero «Avisos» abría «Próximamente». Objetivo: una bandeja de avisos para los tres roles que lleve a la pantalla de cada aviso.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | «Avisos» lista los avisos del más reciente al más antiguo con título, texto, fecha local e ícono por `kind` (booking, payment, cancellation, quote, message, reminder). |
| RF-02 | Los avisos sin leer llevan un punto y la descripción «Sin leer». |
| RF-03 | Abrir un aviso lo marca leído (`PATCH /notices/{id}/read`) y, si trae `link`, abre la pantalla del rol: cotizaciones, reservaciones, mensajes, evento, pagos o reseñas. |
| RF-04 | «Marcar todo como leído» llama `POST /notices/read-all` y solo aparece si hay avisos sin leer. |
| RF-05 | Sin endpoint (`404`/`501`) se muestra «Los avisos llegan pronto»; otro error ofrece reintentar. |
| RF-06 | La app acepta `kind` (`090`) o `type` (versión anterior). |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | Solo se siguen enlaces relativos que empiezan con `/`; una URL completa se ignora. |
| RNF-02 | Marcar leído es optimista: si el servidor falla, el aviso ya se abrió y se vuelve a sincronizar al recargar. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Orden y conteo |
| CA-02 | Abrir marca leído una sola vez |
| CA-03 | Marcar todo |
| CA-04 | Enlaces por rol |
| CA-05 | Sin endpoint y error |
| CA-06 | Enlace externo ignorado |
| CA-07 | Revisión visual |

## 5. Fuera de alcance

- Notificaciones push (FCM); las ve Rafa en otro spec.
- Borrar avisos.
