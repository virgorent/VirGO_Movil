# Plan — 066

| Capa | Cambio |
|---|---|
| Red | `LoginResponseDto` admite `mfaRequired` (por defecto `false`), `mfaToken` y `expiresInSeconds`, con los tokens opcionales. `AuthApi` agrega `mfaVerify` y `mfaResend`. `UsersApi` agrega `mfaEnable`, `mfaConfirm` y `mfaDisable`. `UserProfileDto` agrega `mfaEnabled: Boolean?`. |
| Dominio | `LoginOutcome` sellado: `Authenticated(AuthSession)` o `MfaChallenge(token, expiresIn)`. `LoginUseCase` devuelve `LoginOutcome`. Casos nuevos: `VerifyMfaUseCase`, `ResendMfaUseCase` y `MfaSettingsUseCase` (enable, confirm, disable). Errores: `MfaCodeInvalid`, `MfaTooManyAttempts`, `MfaChallengeExpired` y `RetryAfter(seconds)`. |
| Datos | `AuthRepositoryImpl` y el repositorio de cuenta mapean los nuevos códigos HTTP (400, 401, 429 con `Retry-After`) a esos errores. La sesión solo se guarda con `Authenticated`. |
| ViewModel | `LoginViewModel` pasa a un estado `MfaStep` con el reto en memoria; `MfaViewModel` (o el mismo `LoginViewModel`) maneja código, reintentos y la cuenta regresiva de reenvío. `AccountProfileViewModel` expone `mfaEnabled`. |
| UI | Pantalla «Verifica que eres tú» (campo de 6 dígitos con teclado numérico y autocompletado de código único, «Reenviar código» con cuenta regresiva). En Perfil: fila «Verificación en dos pasos» con diálogos para activar (código) y desactivar (contraseña), con los componentes del rediseño. |
| Pruebas | Unitarias de casos de uso y ViewModels (éxito, código incorrecto, 429, 401, reenvío y compatibilidad sin `mfaRequired`). Integración de la capa de datos con MockWebServer para los 5 endpoints nuevos y el login con y sin MFA. Pantalla con Robolectric (código, error, cuenta regresiva y Perfil). Seguridad: el reto no llega al almacén de sesión. |
