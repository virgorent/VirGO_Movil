# Notas de la versión 0.3.5 (8)

| Campo | Valor |
|---|---|
| Versión | `0.3.5`, `versionCode` 8 |
| Anterior | `0.3.4` (7), subida por Karasu a la prueba cerrada |
| Incluye | Todo lo de la 0.3.4 más `065` (reseñas del salón en el detalle) |
| Requiere backend | Nada nuevo: `GET /api/v1/venues/{venueId}/reviews` ya está en producción |
| Pista | La misma de la 0.3.4 (prueba cerrada) |
| Responsable en Play Console | Karasu (dueña de la cuenta). Los agentes no firman ni suben |

Si la 0.3.4 todavía no se subió a Play, se salta y se sube directo esta: el `versionCode` 8 es mayor y trae todo lo anterior.

## Orden

1. App: aprobar este PR, `develop` → `release` → `main`.
2. Correr `movil-release` con la versión `0.3.5`: firma el AAB y crea el release `v0.3.5`.
3. Karasu baja el AAB del release `v0.3.5`, lo sube a la prueba cerrada y pega las notas.

## Texto para «Notas de la versión» (es-419, máximo 500 caracteres)

```text
Novedades de VirGo:
• Lee las reseñas de cada salón antes de reservar: estrellas, comentarios y la respuesta del dueño.
• En los proveedores también ves cómo respondieron a sus reseñas.
```

## Play Console: qué cambia respecto a 0.3.4

| Punto | Qué hacer |
|---|---|
| **Seguridad de los datos** | Nada: las reseñas ya estaban declaradas como contenido generado por usuarios y la app no recopila datos nuevos |
| **Contenido generado por usuarios (UGC)** | Nada: cada reseña del salón trae «Denunciar», la misma acción que ya tenían las reseñas de proveedores desde la 0.3.4 |
| **Permisos** | Sin permisos nuevos |
| Todo lo de la 0.3.4 | Ver [notas-0.3.4.md](notas-0.3.4.md) |
