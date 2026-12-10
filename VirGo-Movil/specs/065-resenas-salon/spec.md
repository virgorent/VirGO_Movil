# Spec — 065 Reseñas del salón en el detalle

| Campo | Valor |
|---|---|
| Módulo | `065-resenas-salon` |
| Estado | Aprobado por ccabrera-dev8 en chat (2026-12-10, «haz la pantalla de reseñas del salón») |
| Versión | 0.1.0 |
| Fecha | 2026-12-10 |
| Constitución | v1.2.0 |
| Rol | Visitante y cliente (también cualquier rol que abra el detalle) |
| Backend | `GET /api/v1/venues/{venueId}/reviews` (ya existe, anónimo) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La auditoría funcional del 2026-12-10 (31/32) encontró que el detalle del salón solo muestra el promedio y el número de reseñas; nadie puede leer las reseñas antes de cotizar o reservar. El endpoint ya existe y la app ya tiene la sección de reseñas de proveedores (`ReviewsSection`). Este spec la reutiliza en el detalle del salón. Costo cero: no hay backend nuevo.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al cargar el detalle, la app pide la primera página de `GET /venues/{venueId}/reviews` y muestra la sección «Reseñas» debajo de la información del salón. |
| RF-02 | Cada reseña muestra el nombre del autor, las estrellas y el texto completo. Si el dueño respondió, se muestra su respuesta debajo. |
| RF-03 | Sin reseñas se muestra «Aún no hay reseñas.». |
| RF-04 | Si las reseñas no cargan, el detalle del salón se sigue mostrando y la sección dice que no se pudieron cargar; no bloquea cotizar ni reservar. |
| RF-05 | Las reseñas se vuelven a pedir con cada actualización del detalle (`RefreshController`). |
| RF-06 | Las reseñas de proveedores comparten la sección: ahí la respuesta se muestra como «Respuesta del proveedor». |

## 3. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Con reseñas, la sección muestra autor, estrellas, texto y la respuesta del dueño. |
| CA-02 | Sin reseñas, se ve «Aún no hay reseñas.». |
| CA-03 | Si falla la carga de reseñas, el salón se ve y la sección avisa del error. |

## 4. Fuera de alcance

Paginación más allá de la primera página, ordenar o filtrar reseñas, y denunciar reseñas desde el detalle del salón.
