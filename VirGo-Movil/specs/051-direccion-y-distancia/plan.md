# Plan — 051 Dirección real, distancia y «Cómo llegar»

| Campo | Valor |
|---|---|
| Módulo | `051-direccion-y-distancia` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-04, «apruebo 051 we dale») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/domain` | `AddressSuggestion`, `AddressLookup` (interfaz), `Distance` (Haversine y redondeo), `OriginRepository` (punto de partida local). |
| `core/data` | `AndroidAddressLookup` sobre `android.location.Geocoder` (API 33+ con callback; anterior en `Dispatchers.IO`); `OriginRepositoryImpl` con DataStore. |
| `app` | `AddressPicker` (campo + sugerencias), `PinMap` (MapLibre con pin fijo), cambios en el asistente del salón, distancia en tarjetas y detalle, orden «Más cerca», «Calcular desde…» y «Cómo llegar». |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| D-01 | Geocoder del sistema | Gratis, sin llave, ya viene en el teléfono. Places pide llave y cobro. |
| D-02 | Pin fijo y mapa móvil | Más fácil con el dedo que arrastrar un marcador. |
| D-03 | Distancia en el teléfono | No manda la ubicación del cliente al servidor; el aviso de privacidad se mantiene. |
| D-04 | Redondeo a 0.5 km | La ubicación aproximada tiene 1–3 km de error; no se promete precisión falsa. |
| D-05 | Enlace `https://www.google.com/maps/dir/?api=1&destination=lat,lng` | Abre la app o el navegador, sin llave ni permisos. |
| D-06 | Fotos al crear = navegar al salón creado | Reutiliza `VenueMediaSection` de `048`, que necesita el id. |
