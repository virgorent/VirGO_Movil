# Spec — 055 Notificaciones push

| Campo | Valor |
|---|---|
| Módulo | `055-notificaciones-push` |
| Estado | Aprobado por Karasu (2026-12-07, «sí, programa las notificaciones push») |
| Versión | 0.1.0 |
| Fecha | 2026-12-07 |
| Constitución | v1.2.0 |
| Rol | Cliente, propietario y proveedor |
| Fuente | Backend `105-push-fcm`: `POST /api/v1/devices`, `DELETE /api/v1/devices/{deviceId}` |
| Reemplaza | `041` (borrador, PR #56) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Los avisos solo se veían al abrir la app. Este spec agrega notificaciones *push* con Firebase Cloud Messaging (FCM) para cotizaciones, reservas y mensajes, sin sustituir la bandeja de avisos.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Con sesión, la app obtiene el token FCM y lo registra con `POST /devices` (`token`, `platform: android`, `appVersion` ≤ 20). Guarda el `deviceId` cifrado. |
| RF-02 | Si FCM entrega un token nuevo y hay sesión, se vuelve a registrar. |
| RF-03 | Al cerrar sesión, primero se llama `DELETE /devices/{deviceId}` (máximo 5 s) y luego el logout. El token nunca va en la URL. |
| RF-04 | Si la sesión termina sin logout (vencida, revocada o cuenta borrada), el dispositivo solo se olvida en el teléfono. |
| RF-05 | En Android 13+ se pide `POST_NOTIFICATIONS` una sola vez, después de iniciar sesión. Si se niega, la app funciona igual. |
| RF-06 | Canal «Avisos de VirGo» (`virgo_avisos`). La notificación muestra un título genérico y el texto «Tienes una novedad. Toca para verla.»: sin datos personales en la pantalla de bloqueo. |
| RF-07 | Al tocarla, la app abre la pantalla del rol según `data.type` (`quote`, `booking`, `message`) y `data.id`, con el mismo mapa que los avisos (`noticeRoute`). Otro tipo, o uno sin pantalla para el rol, abre «Avisos». Un `id` con caracteres no permitidos se descarta. |
| RF-08 | Sin los datos de Firebase en la compilación, la app compila y funciona sin push. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | `google-services.json` y las llaves nunca van al repositorio: los cuatro datos públicos del proyecto se leen de `local.properties` (`virgo.firebase.appId`, `apiKey`, `projectId`, `senderId`) o de variables `VIRGO_FIREBASE_*` en CI. |
| RNF-02 | El servicio de FCM no se exporta a otras apps; el `PendingIntent` es inmutable. |
| RNF-03 | Sin Firebase Analytics. |
| RNF-04 | Aviso de privacidad y página de borrar cuenta actualizados. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** una sesión activa, **cuando** la app abre, **entonces** registra el dispositivo (`SessionViewModelTest`). |
| CA-02 | **Dado** un cierre de sesión, **entonces** se retira el dispositivo antes del logout remoto. |
| CA-03 | **Dado** un push de cotización tocado por un propietario, **entonces** abre «Solicitudes». |
| CA-04 | **Dado** una compilación sin datos de Firebase, **entonces** compila y no hay push. |
| CA-05 | **Dado** el teléfono con la app cerrada, **cuando** el cliente recibe respuesta a su cotización, **entonces** llega la notificación. (Prueba manual con el backend `105` desplegado.) |

## 5. Fuera de alcance

- iOS, preferencias por tipo de aviso, campañas y temas.
