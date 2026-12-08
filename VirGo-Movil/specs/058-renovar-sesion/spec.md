# Spec — 058 Mantener la sesión abierta (renovar con refresh token)

| Campo | Valor |
|---|---|
| Módulo | `058-renovar-sesion` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «Apruebo 058») |
| Fecha | 2026-12-08 |
| Constitución | v1.2.0 |
| Rol | Cliente, propietario y proveedor |
| Fuente | Backend `013-post-auth-refresh` (borrador; el login ya entrega `refreshToken` con 30 días de vigencia) |
| Reemplaza | `030-cuenta-sesion` RF-12 y CA-09 («la sesión expira a los 15 minutos; no se usa el refresh token») |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Hoy la sesión dura **15 minutos contados desde el inicio de sesión**, se use o no la app. Al vencer, la app borra la sesión y pide iniciar sesión otra vez, aunque la persona esté a medio formulario. Si cierra la app y vuelve después de 15 minutos, también tiene que entrar de nuevo. Se decidió así en `030` porque el backend no tenía cómo renovar la sesión.

El login del backend ya entrega un `refreshToken` válido por 30 días, pero la app no lo guarda. Este spec mantiene la sesión abierta renovando el token de acceso en silencio, sin alargar su vigencia de 15 minutos.

## 2. Historias

| ID | Historia |
|---|---|
| HT-01 | Como **persona usuaria**, quiero **seguir usando la app sin que me saque cada 15 minutos**, para no perder lo que estoy escribiendo. |
| HT-02 | Como **persona usuaria**, quiero **abrir la app al día siguiente y seguir con mi sesión**, sin volver a escribir mi contraseña. |
| HT-03 | Como **persona usuaria**, quiero que **al cerrar sesión o borrar mi cuenta la sesión deje de servir** también en el servidor. |

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al iniciar sesión, la app guarda el `refreshToken` y su `refreshTokenExpiresAt` junto con la sesión, cifrados con la misma llave del Keystore (`TokenStore`). |
| RF-02 | **Renovación anticipada:** con la app abierta, un minuto antes de que venza el token de acceso, la app llama a `POST /api/v1/auth/refresh` y guarda la respuesta en una sola escritura (token de acceso, refresh token nuevo y vigencias). La persona no ve nada. |
| RF-03 | **Al abrir la app:** si el token de acceso ya venció pero el refresh token sigue vigente, la app renueva antes de mostrar la sesión. Mientras tanto muestra la pantalla de carga, no la de inicio de sesión. |
| RF-04 | **Respuesta 401 de cualquier endpoint:** la app intenta renovar **una sola vez** y repite la petición original. Si la renovación también da 401, la sesión se cierra con el aviso de sesión vencida de `030`. |
| RF-05 | **Una renovación a la vez:** si varias peticiones necesitan renovar al mismo tiempo, solo se hace una llamada a `/auth/refresh` y las demás esperan su resultado. Así no se usa dos veces un refresh token que el servidor rota. |
| RF-06 | **Sin conexión:** si la renovación falla por red o tiempo de espera, la sesión **no** se cierra. La app conserva el refresh token, las pantallas muestran su error de red de siempre y se vuelve a intentar en la siguiente petición o al volver a primer plano. |
| RF-07 | **Fin de la sesión:** la sesión solo se cierra si el refresh token venció, si el servidor lo rechaza (401), al cerrar sesión o al borrar la cuenta. Al cerrar sesión, la app llama a `POST /auth/logout` como hoy y el servidor invalida el refresh token. |
| RF-08 | Las sesiones guardadas antes de esta versión (sin refresh token) siguen funcionando hasta que venza su token de acceso. Después se pide iniciar sesión una vez y desde ahí ya se renuevan. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Seguridad:** el token de acceso sigue durando máximo 15 minutos (`MAX_ACCESS_LIFETIME_MILLIS`). El refresh token se guarda solo cifrado, nunca se escribe en logs ni en errores, y solo se envía a `/auth/refresh`, con el mismo pinning de certificados de `040`. |
| RNF-02 | **Rotación:** cada renovación reemplaza el refresh token guardado; el anterior se descarta aunque falle el guardado del nuevo, para no reutilizarlo. |
| RNF-03 | **Rendimiento:** la renovación no bloquea la interfaz; la petición que la provoca tarda como máximo una llamada extra. |
| RNF-04 | **Costo:** sin servicios nuevos. |
| RNF-05 | **Trazabilidad:** pruebas para renovación anticipada, al abrir, por 401, concurrente, sin red, con refresh vencido y con sesiones antiguas. |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** una sesión iniciada hace 14 minutos, **cuando** la persona sigue usando la app, **entonces** la sesión se renueva sola y no aparece el aviso de sesión vencida. |
| CA-02 | **Dado** que la persona cerró la app ayer, **cuando** la abre hoy, **entonces** entra directo a su espacio sin escribir la contraseña. |
| CA-03 | **Dado** un refresh token rechazado o vencido, **cuando** la app intenta renovar, **entonces** la sesión se cierra con el aviso de sesión vencida. |
| CA-04 | **Dado** que no hay internet, **cuando** vence el token de acceso, **entonces** la sesión no se cierra y al volver la red la app renueva y sigue. |
| CA-05 | **Dado** tres peticiones que reciben 401 a la vez, **cuando** la app renueva, **entonces** solo hay una llamada a `/auth/refresh` y las tres se repiten con el token nuevo. |
| CA-06 | **Dado** que la persona cerró sesión, **cuando** alguien usa el refresh token anterior, **entonces** el servidor responde 401. |
| CA-07 | **Dado** un backend sin `/auth/refresh` (404), **cuando** vence el token de acceso, **entonces** la app se comporta como hoy: cierra la sesión con el aviso, sin tronar. |

## 6. Seguridad y privacidad

| Amenaza | Control |
|---|---|
| Robo del refresh token del teléfono | Cifrado con AES-GCM y llave del Android Keystore; se borra al cerrar sesión. El backend lo rota en cada uso. |
| Reutilización de un refresh token robado | Rotación en cada uso; el backend puede revocar la sesión completa si llega un token ya usado (§8, P-02). |
| Token de acceso robado | Sigue durando 15 minutos como máximo. |
| Fuga en logs | El refresh token nunca se registra; `StoredSession.toString()` sigue redactado. |
| Datos personales | Sin datos nuevos: el refresh token ya lo entregaba el login. El aviso de privacidad no cambia. |

## 7. Fuera de alcance

- Desbloqueo con huella o rostro.
- Ver y cerrar sesiones en otros dispositivos.
- Cambiar la vigencia de 30 días del refresh token (la define el backend).

## 8. Supuestos, dependencias y preguntas abiertas

**Contrato propuesto al backend (Rafa), spec `013-post-auth-refresh`:**

| Acción | Endpoint | Respuesta |
|---|---|---|
| Renovar | `POST /api/v1/auth/refresh` con `{ "refreshToken": "…" }`, sin `Authorization` | **200** con el mismo cuerpo que el login: `accessToken`, `tokenType`, `expiresIn`, `refreshToken` (nuevo), `refreshTokenExpiresAt`, `user`. **401** Problem Details si está vencido, revocado o no existe. **400** si falta o es demasiado largo. |
| Cerrar sesión | `POST /api/v1/auth/logout` (ya existe) | Borra la sesión del servidor; el refresh token deja de servir. |
| Borrar cuenta | `DELETE /api/v1/users/me` (ya existe) | Borra todas las sesiones de la cuenta. |

| # | Pregunta | Responsable | Respuesta (Rafa, 2026-12-08) |
|---|---|---|---|
| P-01 | ¿Te sirve el contrato de arriba, con la misma respuesta que el login? | Rafa | Sí, tal cual; devuelve lo mismo que el login. |
| P-02 | ¿El refresh token se rota en cada uso? Si llega uno ya usado, ¿se revoca toda la sesión (detección de reutilización)? | Rafa | Sí a las dos: rota en cada uso y un token reutilizado revoca toda la sesión. Logout y borrar cuenta también invalidan los refresh tokens. |
| P-03 | ¿Hay límite de frecuencia en `/auth/refresh`? Si responde 429, la app lo trata como error de red y reintenta después. | Rafa | Usa el límite global y responde 429 con `Retry-After`. La app lo trata como sin red: conserva la sesión y reintenta con la siguiente petición. |
| P-04 | ¿Cada renovación vuelve a contar los 30 días del refresh token (vigencia deslizante)? Así la sesión no se cierra mientras la persona use la app al menos una vez al mes. Si no, se pide la contraseña cada 30 días desde el login. | Rafa | Sí: cada renovación válida desliza la vigencia otros 30 días. |
