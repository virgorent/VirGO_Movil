# Plan — 040 Certificate pinning de la API

| Campo | Valor |
|---|---|
| Módulo | `040-certificate-pinning` |
| Estado | Aprobado por Karasu (2026-11-29, «Apruebo 040») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Decisiones

| ID | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| 040/ADR-01 | `pin-set` en `network_security_config.xml` | `CertificatePinner` de OkHttp | Aplica a toda la app sin código; Android lo valida al arrancar y el lint lo revisa |
| 040/ADR-02 | Fijar **raíces** de Amazon | Certificado del servidor o el intermedio `Amazon RSA 2048 S21` | AWS rota el certificado del servidor y el intermedio sin aviso; las raíces viven hasta 2037–2040 |
| 040/ADR-03 | Dominio `execute-api.us-east-1.amazonaws.com` con subdominios | Solo `rcof55a3c9…` | Si la API se vuelve a crear con otro id, los pins siguen aplicando |
| 040/ADR-04 | Vencimiento `2027-12-31` | Sin vencimiento | Si Amazon cambia de raíz y nadie renueva, la app no queda inutilizable: al vencer vuelve a solo HTTPS |

## 2. Pins (calculados el 2026-11-29)

| Autoridad | SPKI SHA-256 | Vence |
|---|---|---|
| Amazon Root CA 1 (en uso) | `++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=` | 2038-01-17 |
| Amazon Root CA 2 | `f0KW/FtqTjs108NpYj42SrGvOB2PpxIVM8nWxjPqJGE=` | 2040-05-26 |
| Amazon Root CA 3 | `NqvDJlas/GRcYbcWE8S/IceH9cq77kg0jVhZeAPXq8k=` | 2040-05-26 |
| Amazon Root CA 4 | `9+ze1cZgR9KO1kZrVDxA4HQ6voHRCSVNz4RdTCx4U8U=` | 2040-05-26 |
| Starfield Services Root G2 | `KwccWaCgrnaw6tsrrSO61FgLacNgG2MMLq8GE6+oP5I=` | 2037-12-31 |

Origen: cadena real de la API y certificados oficiales de <https://www.amazontrust.com/repository/>.

## 3. Cómo renovar (antes de 2027-11-01, cuando falle la prueba)

```bash
H=<id>.execute-api.us-east-1.amazonaws.com
echo | openssl s_client -connect $H:443 -servername $H -showcerts
# Por cada certificado de la cadena y cada raíz de amazontrust.com:
openssl x509 -in cert.pem -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | openssl base64
```

Actualizar los dos XML, mover `expiration` un año y correr `CertificatePinningConfigTest`.

## 4. Archivos

| Archivo | Cambio |
|---|---|
| `app/src/main/res/xml/network_security_config.xml` | `domain-config` con `pin-set` |
| `app/src/debug/res/xml/network_security_config.xml` | Lo mismo, más HTTP solo para `10.0.2.2` |
| `app/src/test/kotlin/mx/virgo/app/security/CertificatePinningConfigTest.kt` | CA-01 a CA-03 |
