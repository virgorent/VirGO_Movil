# Check — 064

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 | `DeleteAndEditTest.deletingAnEventRemovesItAndMarksTheFormAsDeleted` y `aFailedEventDeleteKeepsTheEventAndShowsTheError` | ✅ |
| CA-02 | `DeleteAndEditTest.aManualGigCanBeDeleted` y `aGigFromAQuoteCannotBeDeleted` | ✅ |
| CA-03 | `DeleteAndEditTest.theOwnReviewCanBeEditedAndThenDeleted` y `withoutAnOwnReviewPublishingCreatesOne` | ✅ |
| E2E (2026-12-09) | Emulador Pixel_10_Pro + backend #123 en memoria. «Borrar evento» con confirmación regresa a la lista vacía (`GET /events` = `[]`). En la agenda, el servicio con `quoteId` muestra el aviso sin botón; el manual se borra y la API solo conserva «XV Sofía» | ✅ |
| Pipeline | `ktlintCheck detekt lint testDebugUnitTest` en verde | ✅ |
