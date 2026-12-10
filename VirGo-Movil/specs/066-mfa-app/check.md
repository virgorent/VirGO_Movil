# Check — 066

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 | `MfaRepositoryTest.loginWithoutMfaFieldStillAuthenticates` y las 8 pruebas previas de `LoginViewModelTest` | ✅ |
| CA-02 | `LoginMfaTest.sixDigitsVerifyAndSaveTheSession`, `wrongCodeStaysOnTheStepAndAllowsRetry`; `MfaRepositoryTest.verifySendsTokenAndCodeAndReturnsTheSession`; `MfaScreensTest` | ✅ (simulado) |
| CA-03 | `LoginMfaTest.tooManyAttemptsReturnsToTheFormKeepingTheEmail`, `expiredChallengeReturnsToTheForm`; `MfaRepositoryTest.verifyMapsWrongCodeExpiredChallengeAndTooManyAttempts` | ✅ (simulado) |
| CA-04 | `LoginMfaTest.resendWaitsSixtySecondsAndThenRestartsTheCountdown`, `rateLimitedResendWaitsAgain`; `MfaRepositoryTest.resendAcceptsAndRateLimits` | ✅ (simulado) |
| CA-05 | `MfaSettingsViewModelTest` (6 pruebas); `MfaRepositoryTest.settingsEnableConfirmAndDisableUseTheSession`, `settingsMapWrongCodeWrongPasswordAndLimits`; `MfaScreensTest` | ✅ (simulado) |
| CA-06 | `MfaRepositoryTest.loginWithoutMfaFieldStillAuthenticates` y `profileCarriesMfaEnabledOnlyWhenTheBackendSendsIt`: sin el #126 el login es igual y Perfil no muestra la opción | ✅ |
| CA-07 | `LoginMfaTest.challengeOpensTheCodeStepWithoutSavingASession`, `stateNeverPrintsTheChallengeOrTheCode`; `MfaSettingsViewModelTest.stateNeverPrintsTheCodeOrThePassword`; `MfaRepositoryTest.loginWithMfaReturnsTheChallengeAndNoSession` | ✅ |
| Pipeline (2026-12-10) | `ktlintCheck detekt lint testDebugUnitTest :core:domain:test :core:common:test`: 1030 pruebas, 0 fallas (31 nuevas de MFA) | ✅ |
| Punta a punta con el backend del #126 | 2026-12-10, emulador Pixel_10_Pro contra el backend de `main` en local (InMemory): activar (`enable` 202, `confirm` 204), login con reto, código incorrecto (400, «El código no es válido.»), código correcto (200, entra al catálogo) y desactivar con contraseña (204) | ✅ |
| Aceptación visual | ccabrera-dev8 en chat (2026-12-10, «Sí, lo acepto») | ✅ |
