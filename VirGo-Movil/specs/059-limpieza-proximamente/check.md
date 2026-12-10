# Verificación — 059 Quitar los «próximamente» y actualizar con cada aviso

| Campo | Valor |
|---|---|
| Módulo | `059-limpieza-proximamente` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

## 1. Criterios de aceptación

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 sin texto del plano en Montajes | Texto y cadena `tools_floor_plan_soon` borrados de `VenueToolsScreens.kt` | ✅ |
| CA-02 404 al cargar muestra error con «Reintentar» | `FavoritesTest`, `MessagesTest`, `NoticesTest`, `ProvidersTest`, `ProviderGalleryViewModelTest` (404 → `FAILED`) | ✅ |
| CA-03 salón eliminado: «ya no está disponible» | Ficha (`venue_detail_not_found`, ya existía), reseña (`ReviewOutcome.GONE`), perfil público (`Load.GONE` → `ProviderGone`) | ✅ |
| CA-04 404 al guardar conserva lo escrito | `HelpViewModelTest` (conserva el mensaje), `FinanceTest`, `OwnerToolsTest`, `ProviderGalleryViewModelTest`, `VenueStateViewModelTest` | ✅ |
| CA-05 aviso desconocido abre Avisos | `UnknownRouteTest` | ✅ |
| CA-06 el contador del Inicio sube al llegar el aviso | `OwnerHomeRefreshViewModelTest.pushEventRefreshesTheHome`; falta el emulador (T5910) | ⏳ emulador |
| CA-07 release sin «pronto» ni textos de pago ficticio | `NoComingSoonStringsTest`; `:app:compileReleaseKotlin` sin los textos demo | ✅ |

## 2. Calidad

- [ ] ktlint, detekt y lint en verde.
- [ ] Pruebas unitarias en verde.
- [ ] Prueba en emulador (T5910).

## 3. Notas de implementación

- `Load.UNAVAILABLE` pasó a `Load.GONE`: las listas del proveedor lo muestran como error con «Reintentar» y la ficha pública como «Este proveedor ya no está disponible».
- `VenueStateViewModel` ya no consulta «Mis salones» para distinguir el 404: siempre es `GONE` y la lista se recarga.
- Además de `demo_client_strings.xml`, pasaron a `src/debug` `demo_owner_strings.xml`, `demo_provider_strings.xml` y `demo_sheet_strings.xml`; el código principal no usaba ninguno.
- Se borraron los botones de Google y Apple (`SocialAuthRow`), que ninguna pantalla usaba, y los avisos «llegarán en una próxima versión» de Explore.
- `PushEvents` (singleton) se emite en `onMessageReceived` y en `MainActivity.onRestart`; Avisos ya no muestra la pantalla de carga si tenía datos.

## 4. Memoria

- [x] Entrada en `memoria.md`.
