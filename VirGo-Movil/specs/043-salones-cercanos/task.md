# Tareas — 043 Salones cercanos con mapa

| Campo | Valor |
|---|---|
| Módulo | `043-salones-cercanos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «dale con todo») |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Verificación | Estado |
|---|---|---|---|
| T4301 | `lat`, `lng`, `radiusKm` en `VenuesApi` y `distanceKm` en `VenueDto` | `VenueRepositoryImplTest` (CA-01, CA-03, CA-05) | ✅ |
| T4302 | `NearbyQuery`, redondeo y `Venue.distanceKm` en el dominio | Pruebas del dominio | ✅ |
| T4303 | `LocationProvider` y permiso aproximado bajo demanda | Prueba del ViewModel con proveedor falso (CA-02) | 🔄 Proveedor y permiso en el manifiesto; falta el botón en la pantalla |
| T4304 | «Cerca de mí», radio y caída a la lista normal en `BetaCatalogViewModel` | `BetaCatalogViewModelTest` (CA-01–CA-04) | ✅ |
| T4305 | Distancia en la tarjeta del salón | Prueba de UI | ⏳ |
| T4306 | Mapa MapLibre con marcadores y atribución | Prueba de conversión (CA-06) y emulador (CA-07) | ⏳ |
| T4307 | ktlint, detekt, lint y pruebas unitarias | Salida de Gradle | 🔄 Verde para la capa de datos; se repite con la UI |
| T4308 | Medir el tamaño del APK de release | RNF-05 | ⏳ |
| T4309 | Registrar aprobación en `memoria.md` | Entrada con fecha | ✅ |
