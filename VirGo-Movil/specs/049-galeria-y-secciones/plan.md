# Plan — 049 Galería del proveedor y secciones completas

| Campo | Valor |
|---|---|
| Módulo | `049-galeria-y-secciones` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `ProvidersRepository.setGallery`; `VenueMediaRepository.upload(image, purpose)`. |
| `core/network` | `ProviderRequestDto.gallery`. |
| `core/data` | `ProvidersRepositoryImpl.setGallery`. |
| `app` | `ProviderGalleryViewModel`, `ProviderGallery`; `ui/media/PhotoGallery` y `rememberImagePicker`; `ROUTE_ALIASES`, `resolveRoute` y `listedRoutes`. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Alias en lugar de pantallas nuevas | Esas rutas son pasos de flujos que ya existen; duplicarlas confundiría. |
| D-02 | Ocultar lo no conectado | El usuario pidió no mostrar demos ni pantallas vacías. |
