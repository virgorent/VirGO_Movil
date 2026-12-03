# Plan — 043 Salones cercanos con mapa

| Campo | Valor |
|---|---|
| Módulo | `043-salones-cercanos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «dale con todo») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Capas

| Capa | Cambio |
|---|---|
| `core/network` | `VenuesApi.venues` suma `lat`, `lng` y `radiusKm` opcionales; `VenueDto` suma `distanceKm: Double?`. |
| `core/domain` | `Venue.distanceKm`; `NearbyQuery(lat, lng, radiusKm)` opcional en `GetVenuesUseCase`; redondeo a 2 decimales en el dominio. |
| `core/data` | `VenueRepositoryImpl` pasa la consulta y mapea `distanceKm`; `location` ya se lee con la longitud primero. |
| `app` | `LocationProvider` (interfaz) con implementación sobre `LocationManager` del sistema, sin Google Play Services; permiso con `rememberLauncherForActivityResult`; `BetaCatalogViewModel` con estado «cerca de mí»; mapa en `ui/beta/NearbyMap.kt`. |

## 2. Decisiones

| ID | Decisión | Por qué |
|---|---|---|
| ADR-01 | `LocationManager` del sistema en vez de Fused Location | No depende de Google Play Services; la ubicación aproximada basta. |
| ADR-02 | MapLibre Native Android dentro de `AndroidView` | Gratis, sin clave; el SDK de Compose de MapLibre aún no es estable. |
| ADR-03 | Estilo `https://tiles.openfreemap.org/styles/liberty` | Sin clave ni límite de uso para este volumen. |
| ADR-04 | La interfaz `LocationProvider` se falsea en pruebas | Las pruebas del ViewModel no necesitan GPS. |
| ADR-05 | Cualquier fallo de la búsqueda cercana regresa a la lista normal | El catálogo nunca se bloquea por la ubicación (RF-06). |

## 3. Dependencias nuevas

| Dependencia | Licencia | Revisión |
|---|---|---|
| `org.maplibre.gl:android-sdk` | BSD-2 | `dependency-review` del PR; versión estable más reciente al implementar. |

## 4. Riesgos

| Riesgo | Mitigación |
|---|---|
| El APK crece | Medirlo (RNF-05); quitar ABIs que no usamos si hace falta. |
| El mapa no se puede probar en Robolectric | El mapa recibe datos ya preparados; las pruebas cubren el ViewModel y la conversión; el mapa se revisa en emulador (CA-07). |
| Conflicto con el rediseño `042` en `BetaCatalogScreen` | Se implementa después de fusionar `042` o se rebasa sobre él. |
