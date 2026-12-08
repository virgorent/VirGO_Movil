# Plan — 058 Mantener la sesión abierta

| Campo | Valor |
|---|---|
| Módulo | `058-renovar-sesion` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-08, «Apruebo 058») |
| Fecha | 2026-12-08 |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |
| Constitución | v1.2.0 |

## 1. Resumen técnico

- **Almacenamiento:** `StoredSession` agrega `refreshToken` y `refreshExpiresAtMillis` (opcionales). `SessionCodec` sube a una versión 2 que los incluye; la versión 1 se sigue leyendo sin refresh token (RF-08). Se guarda con una sola escritura cifrada, como hoy.
- **Red:** `AuthApi.refresh(body)` → `LoginResponseDto`, sin el interceptor de `Authorization`.
- **Datos:** `AuthRepository.refresh(refreshToken)` mapea 200, 401 → `Unauthorized`, red y tiempo → `Network`/`Timeout`, 404/501 → endpoint ausente.
- **Sesión:** `SessionRepository.renew()` con un `Mutex` propio para que solo haya una renovación a la vez (RF-05). El temporizador de `SessionViewModel` ya no llama a `expire()` al vencer, sino a `renew()` un minuto antes (RF-02); si no hay refresh token o el servidor lo rechaza, cierra como hoy.
- **Al abrir:** `refresh()` acepta una sesión con el token de acceso vencido si el refresh token sigue vigente y renueva antes de publicarla (RF-03).
- **401:** un `okhttp3.Authenticator` en `core/network` pide la renovación una vez por petición y la repite con el token nuevo (RF-04). Si la renovación falla con 401, deja pasar el 401 y la pantalla cierra la sesión como hoy (`endsSession`).

## 2. Contexto técnico

| Aspecto | Decisión |
|---|---|
| Lenguaje / framework | Kotlin, Hilt, Retrofit, OkHttp, DataStore con Tink |
| Persistencia | `TokenStore` cifrado; sin archivos nuevos |
| Seguridad | Access token ≤ 15 min; refresh token cifrado, rotado y nunca en logs |
| CI/CD | `movil-ci` (ktlint, detekt, lint y pruebas) |

## 3. Constitution Check

| Principio | Cumple |
|---|---|
| Seguridad por defecto | Sí: no se alarga el token de acceso; el refresh token se cifra y se rota. |
| Mínimo privilegio | Sí: sin permisos nuevos. |
| Costo cero | Sí. |
| Contrato primero | Sí: contrato propuesto en spec §8, se confirma con Rafa antes de programar. |

## 4. Riesgos

| Riesgo | Mitigación |
|---|---|
| Dos renovaciones a la vez invalidan la sesión por la rotación | `Mutex` único y el `Authenticator` comprueba si otro hilo ya renovó antes de llamar. |
| Bucle de 401 | El `Authenticator` reintenta una sola vez por petición (`priorResponse`). |
| Cerrar la sesión sin red | Errores de red no cierran la sesión (RF-06). |
| Backend sin el endpoint al publicar la app | 404 en `/auth/refresh` se comporta como hoy (CA-07). |
