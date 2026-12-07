# Spec — 047 Ayuda y contacto

| Campo | Valor |
|---|---|
| Módulo | `047-ayuda` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Versión | 0.1.0 |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Cliente, propietario y proveedor |
| Fuente | Backend `096` (`POST /contact {name, email, message}`); pendiente en producción |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

«Ayuda» abría «Próximamente». Objetivo: responder las dudas comunes sin servidor y dejar escribir al equipo.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | «Ayuda» muestra preguntas frecuentes que se abren y cierran al tocarlas; el texto vive en la app. |
| RF-02 | El formulario «Escríbenos» pide nombre, correo y mensaje; nombre y correo se llenan con la cuenta si la persona no escribió otros. |
| RF-03 | El mensaje va de 10 a 1000 caracteres con contador; el botón se activa solo con datos válidos. |
| RF-04 | «Enviar mensaje» llama `POST /contact`; al terminar confirma y limpia el mensaje. |
| RF-05 | Sin endpoint avisa que el formulario aún no está disponible sin perder lo escrito; `429` pide esperar; sin red pide revisar la conexión. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | Las respuestas frecuentes describen solo lo que la app ya hace. |
| RNF-02 | Los avisos de resultado se anuncian a TalkBack (`liveRegion`). |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | No pisa lo escrito |
| CA-02 | Validación |
| CA-03 | Envío |
| CA-04 | Sin endpoint y límite |
| CA-05 | Revisión visual |

## 5. Fuera de alcance

- Chat en vivo con soporte.
- Historial de mensajes enviados.
