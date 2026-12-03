# Plan — 048 Ubicación y fotos del salón

| Campo | Valor |
|---|---|
| Módulo | `048-ubicacion-fotos-salon` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `GeoPoint`, `ImageUpload`, `VenueMediaRepository`; `OwnerVenue.location`. |
| `core/network` | `OwnerVenuesApi.updateMedia`, `PatchVenueMediaRequestDto`, `VenueLocationRequestDto`, `UploadsApi` y `uploadImage` (multipart). |
| `core/data` | `VenueMediaRepositoryImpl`; `OwnerVenueDto.location` → `GeoPoint`. |
| `app` | `VenueMediaViewModel`, `VenueMediaSection` en el paso «Revisar» mediante `LocalVenueMedia`. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Ubicación con el GPS del teléfono | Sin mapa interactivo es lo más simple y preciso si el propietario está en el salón. |
| D-02 | `type` sin valor por omisión | El serializador omite los valores por omisión y el backend exige `Point`. |
| D-03 | Multipart en `core/network` | `core/data` no depende de OkHttp. |
