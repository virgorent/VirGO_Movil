# Check — 040 Certificate pinning de la API

| Campo | Valor |
|---|---|
| Módulo | `040-certificate-pinning` |
| Estado | Aprobado por Karasu (2026-11-29, «Apruebo 040») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

| Control | Evidencia | Estado |
|---|---|---|
| Spec aprobado | `memoria.md`, 2026-11-29 | ✅ |
| CA-01 XML de producción | `CertificatePinningConfigTest` (dominio, pins, SHA-256, sin HTTP) | ✅ |
| CA-02 XML de desarrollo | `debugBuildPinsTheSameKeysAndOnlyAllowsTheEmulatorOverHttp` | ✅ |
| CA-03 Ventana de renovación | `pinsExpireLaterThanTheRenewalWindow` | ✅ |
| CA-04 Cadena real | 2026-11-29: `*.execute-api…` → Amazon RSA 2048 S21 → Amazon Root CA 1 (`++MBgDH5…`), igual a la descargada de amazontrust.com | ✅ |
| CA-05 Celular | Pendiente: el celular se desconectó antes de la prueba | ⏳ |
| CA-06 Lint de Android | `lintDebug` sin hallazgos en `network_security_config.xml` | ✅ |
