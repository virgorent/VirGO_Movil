# Plan — 055 Notificaciones push

| Campo | Valor |
|---|---|
| Módulo | `055-notificaciones-push` |
| Estado | Aprobado por Karasu (2026-12-07) |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Diseño

| Capa | Pieza |
|---|---|
| `core/domain` | `DevicesRepository` |
| `core/network` | `DevicesApi` (`POST /devices`, `DELETE /devices/{id}`) |
| `core/data` | `DevicesRepositoryImpl` + `DevicesModule` |
| `core/datastore` | `PushDeviceStore`: `deviceId` y token cifrados con Tink (misma llave del Keystore que la sesión) |
| `app/push` | `FirebaseSetup` (inicio manual con `FirebaseOptions`), `PushTokenSource`, `PushDeviceRegistrar`, `VirGoMessagingService`, `PushNotifications`, `PushLinks`, `NotificationPermissionRequest` |
| `app/session` | `SessionViewModel` registra con sesión, retira antes del logout y olvida al terminar la sesión |
| `app/workspace` | `pushRoute` reutiliza `noticeRoute` |

## 2. Decisiones

| Decisión | Motivo |
|---|---|
| Inicio manual de Firebase en lugar del plugin `google-services` | El build de depuración usa `mx.virgo.app.debug`; el plugin falla si el JSON no trae ese paquete. Además, sin el JSON el build sigue funcionando |
| Registrar en cada inicio de sesión | El backend es idempotente y reasigna el token si cambió de cuenta |
| Cuerpo genérico | Sin datos personales en la pantalla de bloqueo (`105` §5) |
