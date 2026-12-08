# Check — 055 Notificaciones push

| Campo | Valor |
|---|---|
| Módulo | `055-notificaciones-push` |
| Estado del spec | Aprobado por Karasu (2026-12-07) |

| CA | Evidencia | Estado |
|---|---|---|
| CA-01 Registro con sesión | `SessionViewModelTest.activeSessionRegistersThePushDevice` | ✅ |
| CA-02 Retiro antes del logout | `SessionViewModelTest.logoutRetiresThePushDeviceBeforeRevokingTheSession` | ✅ |
| CA-03 Pantalla del rol | `PushLinksTest.eachRoleOpensItsOwnScreen` | ✅ |
| CA-04 Sin Firebase compila | `assembleDebug` sin `virgo.firebase.*` | ✅ |
| CA-05 Push real | Teléfono con backend `105` | ⏳ |
