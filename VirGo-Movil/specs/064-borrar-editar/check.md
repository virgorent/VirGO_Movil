# Check — 064

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 | `DeleteAndEditTest.deletingAnEventRemovesItAndMarksTheFormAsDeleted` y `aFailedEventDeleteKeepsTheEventAndShowsTheError` | ✅ |
| CA-02 | `DeleteAndEditTest.aManualGigCanBeDeleted` y `aGigFromAQuoteCannotBeDeleted` | ✅ |
| CA-03 | `DeleteAndEditTest.theOwnReviewCanBeEditedAndThenDeleted` y `withoutAnOwnReviewPublishingCreatesOne` | ✅ |
| Pipeline | `ktlintCheck detekt lint testDebugUnitTest` en verde | ✅ |
