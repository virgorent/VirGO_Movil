# Plan — 046 Avisos

| Campo | Valor |
|---|---|
| Módulo | `046-avisos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `Notice.link`; `NoticesRepository.markRead` y `markAllRead`. |
| `core/network` | `NoticesApi.markRead` (`PATCH`) y `markAllRead` (`POST`); `NoticeDto.kind` y `link`. |
| `core/data` | `NoticesRepositoryImpl` con `contractCall`. |
| `app` | `NoticesViewModel`, `NoticesInbox`; ruta compartida `notifications`; `noticeRoute` traduce el enlace. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Una sola pantalla para los tres roles | El contrato es igual; solo cambia a dónde lleva el enlace. |
| D-02 | Enlaces relativos | Evita abrir sitios externos desde un aviso. |
