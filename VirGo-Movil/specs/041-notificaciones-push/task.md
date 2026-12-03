# Tareas — 041 Notificaciones push (móvil)

| Campo | Valor |
|---|---|
| Módulo | `041-notificaciones-push` |
| Estado | Borrador (no ejecutar hasta aprobar el spec) |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Depende de | Verificación | Estado |
|---|---|---|---|---|
| T4101 | Dependencias y plugin condicional; compila sin `google-services.json` | Aprobación | CI verde sin el archivo | ⬜ |
| T4102 | `DevicesApi` y `DevicesRepository` | Contrato `105` aprobado | MockWebServer | ⬜ |
| T4103 | `PushTokenSource` (FCM y fake) | T4101 | Unitarias | ⬜ |
| T4104 | Registro y retiro en `SessionRepository` | T4102, T4103 | Unitarias (CA-01 a CA-03) | ⬜ |
| T4105 | Permiso en Android 13+ | T4101 | Prueba de UI (CA-04) | ⬜ |
| T4106 | Servicio FCM, canal y deep link | T4103 | Unitarias (CA-05, CA-06) | ⬜ |
| T4107 | Paso del secreto en `movil-ci.yml` y `movil-release.yml` | T4101 | CI con y sin secreto (CA-07) | ⬜ |
| T4108 | Prueba en celular con backend `105` desplegado | T4104–T4107, backend | CA-08 | ⬜ |
| T4109 | Registrar en `memoria.md` | Todo | Entrada | ⬜ |
