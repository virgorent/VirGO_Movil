# Spec — 041 Notificaciones push (móvil)

| Campo | Valor |
|---|---|
| Módulo | `041-notificaciones-push` |
| Versión | 0.1.0 |
| Estado | Borrador |
| Fecha | 2026-12-01 |
| Constitución | v1.2.0 |
| Rol | Cliente y propietario |
| Contrato backend | [`VirGo-API/specs/105-push-fcm`](https://github.com/virgorent/VirGO_Backend/pull/66) (borrador, PR #66) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La bandeja de avisos solo se ve con la app abierta. El backend `105` enviará notificaciones push con Firebase Cloud Messaging (FCM) cuando respondan una cotización, llegue una solicitud nueva o se cree una reserva. La app debe obtener el token FCM, registrarlo con la cuenta en sesión, retirarlo al cerrar sesión, pedir el permiso en Android 13+ y abrir la pantalla correcta al tocar la notificación.

El proyecto Firebase `virgo-b5c36` ya existe (Karasu, 2026-11-30) y el secreto `GOOGLE_SERVICES_JSON` (base64) ya está en el repositorio.

## 2. Historias

| ID | Historia |
|---|---|
| HT-01 | Como **cliente**, quiero que me avise el teléfono cuando el propietario responda mi cotización, para no tener que revisar la app. |
| HT-02 | Como **propietario**, quiero un aviso cuando llegue una solicitud de cotización a mi salón, para responder pronto. |
| HT-03 | Como **cliente o propietario**, quiero un aviso cuando se cree una reserva. |
| HT-04 | Como **usuario**, quiero dejar de recibir avisos de una cuenta al cerrar su sesión en este teléfono. |

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al iniciar sesión y al restaurar una sesión vigente, la app obtiene el token FCM y llama a `POST /api/v1/devices` con `{ token, platform: "android", appVersion }`. Guarda el `deviceId` que responde el servidor. |
| RF-02 | Si FCM entrega un token nuevo (`onNewToken`) con sesión abierta, la app lo vuelve a registrar. Sin sesión no se registra nada. |
| RF-03 | Al cerrar sesión, la app llama a `DELETE /api/v1/devices/{deviceId}` **antes** de borrar los tokens de sesión y luego borra el `deviceId` local. Si la llamada falla, el cierre de sesión sigue igual. |
| RF-04 | Cuando la sesión termina sin acción del usuario (expiró, 401), se borra el `deviceId` local y el token FCM (`deleteToken`), para no seguir recibiendo avisos de esa cuenta. |
| RF-05 | En Android 13+ (API 33), la app pide `POST_NOTIFICATIONS` una sola vez después del primer inicio de sesión, con una explicación previa. Si se niega, la app funciona igual y no vuelve a preguntar sola. |
| RF-06 | Al tocar una notificación con datos `{ type: "quote", id }`, la app abre el detalle de esa cotización según el rol (cliente: su cotización; propietario: la solicitud). Con `{ type: "booking", id }` abre la reserva. Sin sesión, abre el inicio de sesión y después la pantalla pedida. |
| RF-07 | Con la app en primer plano, el aviso se muestra como notificación del sistema en el canal «Avisos de VirGo»; no se interrumpe la pantalla actual. |
| RF-08 | Un `type` desconocido o un `id` mal formado abre el inicio normal, sin errores. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Seguridad:** el token FCM y el `deviceId` nunca se escriben en logs ni en URLs (salvo el `deviceId` opaco del `DELETE`). `google-services.json` nunca entra al repositorio ni al chat. |
| RNF-02 | **Privacidad:** la notificación usa el título y cuerpo genéricos que manda el backend; la app no agrega datos personales en la pantalla de bloqueo. |
| RNF-03 | **Compilación sin Firebase:** la app compila y pasa las pruebas sin `google-services.json` (PRs de Dependabot y forks no reciben secretos). Sin el archivo, el push queda apagado. |
| RNF-04 | **Compatibilidad:** `minSdk 26`; el permiso solo se pide en API 33+. |
| RNF-05 | **Costo:** $0 (FCM es gratuito; no se agrega Firebase Analytics ni otros SDK de Firebase). |
| RNF-06 | **Arquitectura:** el dominio no conoce Firebase; FCM vive detrás de una interfaz en `core/data` o `app`. |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** un inicio de sesión correcto, **cuando** FCM da un token, **entonces** se llama a `POST /devices` una vez con ese token y se guarda el `deviceId`. |
| CA-02 | **Dado** un token nuevo de FCM sin sesión, **cuando** llega, **entonces** no se llama al backend. |
| CA-03 | **Dado** un usuario que cierra sesión, **cuando** confirma, **entonces** se llama a `DELETE /devices/{deviceId}` antes de borrar la sesión y, aunque falle, la sesión se cierra. |
| CA-04 | **Dado** Android 13+, **cuando** termina el primer inicio de sesión, **entonces** se explica y se pide el permiso; negarlo no cambia el resto de la app. |
| CA-05 | **Dado** una notificación `{type: "quote", id}`, **cuando** se toca, **entonces** abre el detalle correcto para el rol en sesión. |
| CA-06 | **Dado** datos desconocidos o mal formados, **cuando** se toca la notificación, **entonces** abre el inicio sin errores. |
| CA-07 | **Dado** el CI sin `GOOGLE_SERVICES_JSON`, **cuando** compila, **entonces** pasa. |
| CA-08 | **Dado** un celular real con la app de prueba, **cuando** el propietario responde una cotización, **entonces** llega el aviso y abre la cotización. |

## 6. Seguridad y privacidad

| Amenaza | Control |
|---|---|
| Fuga de `google-services.json` | Solo en local y como secreto `GOOGLE_SERVICES_JSON`; ignorado en `.gitignore`; Gitleaks en CI. |
| Avisos a la cuenta equivocada | `DELETE /devices` al cerrar sesión y `deleteToken` al expirar; el backend reasigna el token si otra cuenta lo registra (105 RF-04). |
| Datos en pantalla de bloqueo | Cuerpo genérico del backend; la app no lo enriquece. |
| Deep link malicioso | Solo se aceptan `type` conocidos e `id` con formato válido; todo lo demás abre el inicio. La pantalla destino sigue pidiendo los datos con la sesión del usuario. |

## 7. Fuera de alcance

- Preferencias por tipo de aviso.
- Firebase Analytics, Crashlytics u otros SDK de Firebase.
- iOS.
- Cambios a la bandeja de avisos existente.

## 8. Supuestos, dependencias y preguntas abiertas

**Dependencias**

- Backend `105`: `POST /devices` y `DELETE /devices/{deviceId}` desplegados (Rafa).
- `google-services.json` del proyecto `virgo-b5c36`, entregado por canal privado.

**Preguntas abiertas**

| # | Pregunta | Responsable |
|---|---|---|
| P-01 | Firebase tiene registrado `mx.virgo.app.debug`, pero hoy el build de debug usa `mx.virgo.app` (sin `applicationIdSuffix`). ¿Agregamos el sufijo `.debug` (debug y Play se pueden instalar juntos) o usamos solo `mx.virgo.app`? | Karasu |
| P-02 | ¿El push de `booking.created` abre la reserva del cliente y, para el propietario, su calendario o la solicitud? | Karasu |
| P-03 | Este spec usa el número `041`; confirmar que no choca con el spec local que se va a renumerar. | Karasu |
