# Plan — 041 Notificaciones push (móvil)

| Campo | Valor |
|---|---|
| Módulo | `041-notificaciones-push` |
| Estado | Borrador |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Decisiones

| ID | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| 041/ADR-01 | Solo `firebase-messaging` (BoM) | Firebase completo, Analytics | Menos permisos, sin telemetría y $0 |
| 041/ADR-02 | El plugin `com.google.gms.google-services` se aplica solo si existe `app/google-services.json` | Aplicarlo siempre | Los PRs de Dependabot y forks no tienen el secreto; sin el archivo el push queda apagado y todo compila (RNF-03) |
| 041/ADR-03 | Interfaz `PushTokenSource` (obtener y borrar token) con implementación FCM y fake en pruebas | Llamar a Firebase desde los ViewModels | Dominio sin Android (constitución, Art. II) y pruebas en JVM |
| 041/ADR-04 | `DevicesRepository` en `core/data` con Retrofit, igual que los demás repositorios | Llamar al backend desde el servicio FCM | Mismo manejo de errores y sesión |
| 041/ADR-05 | Registrar en `SessionRepository.establish` y `refresh`; retirar en `logout` antes de borrar tokens | Registrar desde la pantalla de login | Cubre login, restauración y cambio de cuenta en un solo lugar |
| 041/ADR-06 | `deviceId` guardado en el `TokenStore` cifrado | `SharedPreferences` simple | Ya cifrado y se borra junto con la sesión |
| 041/ADR-07 | Deep link por `Intent` extras `{type, id}` validados contra una lista cerrada | URL `virgo://` pública | Ninguna otra app puede abrir rutas internas |

## 2. Archivos

| Archivo | Cambio |
|---|---|
| `gradle/libs.versions.toml` | Firebase BoM, `firebase-messaging`, plugin `google-services` |
| `app/build.gradle.kts` | Plugin condicional (ADR-02); `applicationIdSuffix` según P-01 |
| `core/network/.../DevicesApi.kt` | `POST /api/v1/devices`, `DELETE /api/v1/devices/{deviceId}` |
| `core/data/.../DevicesRepositoryImpl.kt` | Registrar y retirar; nunca registra el token en logs |
| `app/.../push/VirGoMessagingService.kt` | `onNewToken` y `onMessageReceived` (canal «Avisos de VirGo») |
| `app/.../push/PushDeepLink.kt` | Validar `{type, id}` y elegir ruta por rol |
| `app/.../session/SessionRepository.kt` | Llamar al registro y al retiro (ADR-05) |
| `app/.../ui/permission/NotificationPermission.kt` | Explicación y petición en API 33+ (RF-05) |
| `app/src/main/AndroidManifest.xml` | `POST_NOTIFICATIONS`, servicio FCM, canal por defecto |
| `.github/workflows/movil-ci.yml` | Paso que escribe `google-services.json` desde `GOOGLE_SERVICES_JSON` solo si no está vacío |

Paso del workflow (antes de compilar):

```yaml
- name: Write google-services.json
  env:
    GOOGLE_SERVICES_JSON: ${{ secrets.GOOGLE_SERVICES_JSON }}
  run: |
    if [ -n "$GOOGLE_SERVICES_JSON" ]; then
      echo "$GOOGLE_SERVICES_JSON" | base64 -d > VirGo-Movil/app/google-services.json
    fi
```

El `if` va dentro del script porque GitHub no deja usar `secrets` en el `if:` de un paso.

`movil-release.yml` necesita el mismo paso para que el AAB de Play tenga push.

## 3. Pruebas

- Unitarias: registro tras `establish`/`refresh`, sin registro sin sesión, retiro antes de borrar sesión, retiro que falla no bloquea, validación del deep link.
- MockWebServer: cuerpo del `POST` sin campos extra, `DELETE` con el `deviceId`, ningún token en la URL.
- Compilación sin `google-services.json` en el CI de un PR de Dependabot.
- Celular real (CA-08) con backend `105` desplegado.
