# Verificación — 063

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 | `Version034Test.threadOffersReportAndBlockForTheOtherPerson` | ✅ |
| CA-02 | `reportNeedsAReasonAndBlockNeedsAPerson`, `failedReportSaysSo` | ✅ |
| CA-03 | `aBlockedSendShowsWhy` | ✅ |
| CA-04 | `editingTheProfileValidatesAndSaves` | ✅ |
| CA-05 | `changingThePasswordEndsTheSession`, `wrongCurrentPasswordAndLockoutAreShown`, `blockedPeopleCanBeUnblocked` | ✅ |
| Pipeline | `ktlintCheck detekt lint testDebugUnitTest` | Ver PR |
| Aceptación visual | ccabrera-dev8 | Pendiente |
