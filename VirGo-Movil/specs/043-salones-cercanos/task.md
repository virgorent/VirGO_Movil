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
| T4303 | `LocationProvider` y permiso aproximado bajo demanda | Prueba del ViewModel con proveedor falso (CA-02) | ✅ Permiso pedido solo al tocar «Cerca de mí» |
| T4304 | «Cerca de mí», radio y caída a la lista normal en `BetaCatalogViewModel` | `BetaCatalogViewModelTest` (CA-01–CA-04) | ✅ |
| T4305 | Distancia en la tarjeta del salón | Prueba de UI | ✅ `NearbySectionTest` |
| T4306 | Mapa MapLibre con marcadores y atribución | Prueba de conversión (CA-06) y emulador (CA-07) | 🔄 MapLibre 13.8.0 con OpenFreeMap; `mapPins` probado (CA-06); falta revisar en emulador (CA-07) |
| T4307 | ktlint, detekt, lint y pruebas unitarias | Salida de Gradle | ✅ ktlint, detekt, lint, `testDebugUnitTest` (418) y `:core:domain:test` |
| T4308 | Medir el tamaño del APK de release | RNF-05 | ⚠️ Play (AAB por ABI): +4.6 MB de descarga y +13 MB instalado en arm64, cumple. APK universal de prueba: +~50 MB (4 ABIs sin comprimir), no cumple; no hay keystore local para medir el release firmado |
| T4309 | Registrar aprobación en `memoria.md` | Entrada con fecha | ✅ |
