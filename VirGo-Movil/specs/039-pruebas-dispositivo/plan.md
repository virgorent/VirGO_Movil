# Plan — 039 Pruebas automatizadas en dispositivo físico

| Campo | Valor |
|---|---|
| Módulo | `039-pruebas-dispositivo` |
| Estado | Aprobado por Karasu (2026-11-29) |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Decisiones

| ID | Decisión | Motivo |
|---|---|---|
| 039/ADR-01 | **Compose UI Test + AndroidJUnitRunner** sobre la `MainActivity` real (caja negra) | Ya se usa Compose UI Test en las pruebas de Robolectric; los selectores por texto de `strings.xml` se reutilizan |
| 039/ADR-02 | **Android Test Orchestrator** con `clearPackageData=true` | Cada prueba arranca sin sesión guardada; un fallo no contamina a la siguiente |
| 039/ADR-03 | Las pruebas de sesión usan la **API configurada en `local.properties`** y una cuenta de pruebas por argumentos de instrumentación | Prueba el flujo real de punta a punta sin guardar credenciales |
| 039/ADR-04 | Sin Hilt de pruebas ni dobles | La suite valida la app tal como se instala; las pruebas con dobles ya existen en Robolectric |

## 2. Archivos

| Archivo | Cambio |
|---|---|
| `gradle/libs.versions.toml` | `androidx-test-runner` y `androidx-test-orchestrator` |
| `app/build.gradle.kts` | `testInstrumentationRunner`, Orchestrator, dependencias `androidTest*` y `src/androidTest/kotlin` en detekt |
| `app/src/androidTest/kotlin/mx/virgo/app/device/DeviceTestSupport.kt` | Textos, espera con tiempo límite y lectura de la cuenta de pruebas |
| `…/VisitorFlowDeviceTest.kt` | Grupo Visitante |
| `…/AccessValidationDeviceTest.kt` | Grupo Acceso |
| `…/SecurityDeviceTest.kt` | Grupo Seguridad |
| `…/ClientSessionDeviceTest.kt` | Grupo Sesión del cliente |
| `scripts/pruebas-dispositivo.ps1` | Ejecución desde PowerShell |

## 3. Comando de evaluación

```powershell
cd VirGo-Movil
.\scripts\pruebas-dispositivo.ps1
```

Con la cuenta de pruebas:

```powershell
$env:VIRGO_E2E_EMAIL = "<correo de la cuenta de pruebas>"
$env:VIRGO_E2E_PASSWORD = "<contraseña>"
.\scripts\pruebas-dispositivo.ps1
```

## 4. Riesgos

| Riesgo | Mitigación |
|---|---|
| La API de producción está caída o lenta | Las pruebas sin cuenta no dependen de la API; las de sesión esperan hasta 20 s |
| El celular tiene animaciones lentas | Esperas por condición (`waitUntil`), nunca `sleep` |
| La pantalla de bloqueo interrumpe | El script avisa que el celular debe estar desbloqueado |
