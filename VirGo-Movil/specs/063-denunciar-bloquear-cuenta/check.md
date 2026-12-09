# Verificación — 063

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 | `Version034Test.threadOffersReportAndBlockForTheOtherPerson` | ✅ |
| CA-02 | `reportNeedsAReasonAndBlockNeedsAPerson`, `failedReportSaysSo` | ✅ |
| CA-03 | `aBlockedSendShowsWhy` | ✅ |
| CA-04 | `editingTheProfileValidatesAndSaves` | ✅ |
| CA-05 | `changingThePasswordEndsTheSession`, `wrongCurrentPasswordAndLockoutAreShown`, `blockedPeopleCanBeUnblocked` | ✅ |
| E2E (2026-12-09) | Emulador + backend `113` local: denunciar en chat («Gracias…»), bloquear → envío con «No puedes enviar mensajes…», desbloquear en Perfil, editar nombre (se ve arriba y en la bandeja del proveedor), contraseña incorrecta con error, contraseña correcta cierra la sesión (anterior 401, nueva 200) | ✅ |
| Pipeline | `ktlintCheck detekt lint testDebugUnitTest` | Ver PR |
| Aceptación visual | ccabrera-dev8 | Pendiente |
