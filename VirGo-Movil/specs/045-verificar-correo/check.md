# Verificación — 045 Verificar correo

| Campo | Valor |
|---|---|
| Módulo | `045-verificar-correo` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

| Criterio | Evidencia | Resultado |
|---|---|---|
| CA-01 | `VerifyEmailViewModelTest.rightCodeMarksVerified`, `EmailVerificationRepositoryImplTest.verifySendsEmailAndCode` | ✅ |
| CA-02 | `wrongCodeShowsWrongCode`, `wrongCodeIsValidation` | ✅ |
| CA-03 | `resendWithoutBackendEndpointSaysUnavailable`, `missingResendEndpointIsNotFound` | ✅ |
| CA-04 | `codeKeepsOnlySixDigits`, `shortCodeCannotVerify` | ✅ |
| CA-05 | Revisión en emulador | ⏳ |

## Gates

- [x] ktlint, detekt, lint y pruebas unitarias en verde.
- [ ] Gitleaks en verde.
- [x] Aceptación visual de ccabrera-dev8 (2026-12-03, «Aceptado we») en su teléfono con el APK de #65 (`c934440`) contra producción.
