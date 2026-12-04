# Spec — 049 Galería del proveedor y secciones completas

| Campo | Valor |
|---|---|
| Módulo | `049-galeria-y-secciones` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Versión | 0.1.0 |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Proveedor (galería); los tres roles (secciones) |
| Fuente | `PATCH /api/v1/providers/me {gallery:[{url,order}]}` (backend `034`–`042`, pendiente); `POST /api/v1/uploads` (contrato §8, pendiente) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

«Galería» del proveedor y varias rutas del prototipo abrían «Próximamente». Muchas eran pasos que ya viven dentro de otra pantalla (detalle del salón, pago, recibo, invitación). Objetivo: galería real para el proveedor y que ninguna sección lleve a una pantalla vacía.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | «Galería» carga la galería del perfil del proveedor (`GET /providers/me`), sube fotos con `POST /uploads` (`purpose=provider_photo`) y guarda la lista con `PATCH /providers/me {gallery}`. |
| RF-02 | Cada foto se puede quitar o volver portada; máximo 10 JPG o PNG de hasta 5 MB. |
| RF-03 | Sin perfil, pide crearlo y lleva a «Mi perfil»; sin endpoint de proveedores, avisa que llega pronto. |
| RF-04 | Los pasos internos abren su pantalla real: salón, recomendados y reseñas del salón → Explorar; nueva cotización y cotización → Cotizaciones; reservar, pago, recibo, gestionar y reseña → Reservaciones; cronograma y recordatorios → Pendientes; compartir e invitación → Invitados; editor de salón → Mis salones; solicitud → Solicitudes. |
| RF-05 | «Más secciones» del perfil ya no lista pasos internos ni pantallas sin conectar; no se muestra «Próximamente». |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | La selección de fotos usa el selector del sistema, sin permiso de almacenamiento. |
| RNF-02 | Un solo componente de fotos (`PhotoGallery`) para salones y proveedores. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Carga y guardado de galería |
| CA-02 | Sin perfil o sin endpoint |
| CA-03 | Sin «Próximamente» |
| CA-04 | Revisión visual |

## 5. Fuera de alcance

- Aliados del propietario (`ownerAllies`): no hay contrato en el backend; queda oculto.
