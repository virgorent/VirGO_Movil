# Verificación — 058 Mantener la sesión abierta

| Campo | Valor |
|---|---|
| Módulo | `058-renovar-sesion` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

## 1. Criterios de aceptación

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 renovación con la app abierta | `SessionRenewalTest.renewalAheadOfExpiryMovesTheDeadline`; temporizador en `SessionViewModel` | 🟡 falta emulador |
| CA-02 sesión al abrir al día siguiente | `openingTheAppTheNextDayRenewsBeforeShowingTheSession` | 🟡 falta emulador |
| CA-03 refresh rechazado o vencido | `rejectedRefreshEndsTheSessionWithTheExpiredNotice`, `SessionCodecTest.renewableAfterAccessExpiresOnlyWhileRefreshIsValid` | ✅ |
| CA-04 sin internet | `withoutNetworkTheSessionIsKept`, `openingWithoutNetworkKeepsTheSessionUntilItCanRenew` | ✅ |
| CA-05 una sola renovación concurrente | `concurrentRenewalsCallTheServerOnlyOnce`, `alreadyRenewedTokenIsReusedWithoutCallingTheServer` | ✅ |
| CA-06 logout invalida el refresh token | Backend (`POST /auth/logout` borra la sesión) | ⏳ backend |
| CA-07 backend sin `/auth/refresh` | `backendWithoutTheEndpointBehavesAsBefore`; 404/501 en `SessionRefreshRepositoryImplTest` | ✅ |

## 2. Calidad

- [x] ktlint, detekt y lint en verde (2026-12-08).
- [x] Pruebas unitarias en verde (2026-12-08).
- [ ] Prueba en emulador (T5808).

## 3. Notas de implementación

- La renovación va en un cliente HTTP propio (`createRefreshApi`): si usara el mismo, varias peticiones esperando la renovación podían ocupar todos los cupos de OkHttp para el servidor y trabarla.
- El `Authenticator` no renueva `POST /auth/logout` ni `/auth/refresh`, y solo reintenta una vez.
- Rafa revoca toda la sesión si llega un refresh token ya usado: por eso importa que la app haga una sola renovación a la vez (CA-05) y guarde el token nuevo antes de soltar el `Mutex`.
- RF-06 «al volver a primer plano»: el reintento lo hace la siguiente petición con 401; no hay un disparador aparte al volver a primer plano.

## 4. Memoria

- [x] Entrada en `memoria.md` (2026-12-08).
