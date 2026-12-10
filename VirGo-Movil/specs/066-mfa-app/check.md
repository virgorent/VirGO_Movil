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
| Punta a punta con el backend del #126 | Pendiente: el #126 no está fusionado ni desplegado | ⏳ |
| Aceptación visual | Pendiente de ccabrera-dev8 | ⏳ |
