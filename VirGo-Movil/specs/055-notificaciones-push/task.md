# Tareas — 055 Notificaciones push

| Campo | Valor |
|---|---|
| Módulo | `055-notificaciones-push` |
| Estado | Aprobado por Karasu (2026-12-07) |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Verificación | Estado |
|---|---|---|---|
| T5501 | Dominio, red, repositorio y almacenamiento cifrado | `DevicesRepositoryImplTest`, `PushDeviceStoreTest` | ✅ |
| T5502 | Registro, retiro y olvido del dispositivo con la sesión | `PushDeviceRegistrarTest`, `SessionViewModelTest` | ✅ |
| T5503 | Servicio FCM, canal, notificación y permiso | Compilación + revisión en teléfono | ✅ / ⏳ teléfono |
| T5504 | Abrir la pantalla del rol al tocar | `PushLinksTest` | ✅ |
| T5505 | Aviso de privacidad, borrar cuenta y prueba en dispositivo (`POST_NOTIFICATIONS` permitido) | `SecurityDeviceTest` | ✅ |
| T5506 | Prueba real con el backend `105` desplegado y los datos de Firebase en la compilación | CA-05 | ⏳ |
