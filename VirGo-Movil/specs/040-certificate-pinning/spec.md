# Spec — 040 Certificate pinning de la API

| Campo | Valor |
|---|---|
| Módulo | `040-certificate-pinning` |
| Versión | 0.1.0 |
| Estado | Aprobado por Karasu (2026-11-29, «Apruebo 040») |
| Fecha | 2026-11-29 |
| Constitución | v1.2.0 |
| Rol | Todos |
| Fuente | Auditoría con los prompts de evaluación v2 del profesor (OWASP Mobile Top 10: M5 *Insecure Communication*) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La app solo permite HTTPS, pero confía en cualquier certificado que acepte el sistema. Si alguien instala una autoridad propia en el teléfono (proxy corporativo, malware, una red Wi-Fi maliciosa con un certificado aceptado), puede leer y cambiar el tráfico con la API, incluidos los tokens de sesión.

Objetivo: que la app solo hable con la API si el certificado de la API viene de las autoridades raíz de Amazon, sin depender del certificado concreto del servidor, que AWS rota.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | La API (`*.execute-api.us-east-1.amazonaws.com`) se fija por llave pública SHA-256 (SPKI) de las raíces de Amazon. |
| RF-02 | Se fija la raíz que usa hoy API Gateway (Amazon Root CA 1) y al menos un respaldo (Root CA 2, 3 y 4 y Starfield Services Root G2). |
| RF-03 | Si la cadena del servidor no contiene ninguna llave fijada, la conexión falla y la app muestra su error de red normal. |
| RF-04 | Los pins tienen fecha de vencimiento; al vencer, la app sigue funcionando solo con HTTPS. |
| RF-05 | El build de desarrollo fija las mismas llaves; solo permite HTTP hacia la API local del emulador (`10.0.2.2`). |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Sin código nuevo:** se usa la configuración de seguridad de red de Android (`network_security_config.xml`), que aplica a OkHttp y a cualquier otro cliente de la app. |
| RNF-02 | **Mantenimiento:** una prueba falla en el CI 60 días antes de que venzan los pins, para renovarlos con tiempo. |
| RNF-03 | **Costo:** $0. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** el XML de producción, **cuando** se revisa, **entonces** la API tiene `pin-set` con Root CA 1 y respaldos SHA-256, sin HTTP. |
| CA-02 | **Dado** el XML de desarrollo, **cuando** se revisa, **entonces** fija las mismas llaves y solo `10.0.2.2` admite HTTP. |
| CA-03 | **Dado** la fecha de hoy, **cuando** faltan 60 días o menos para el vencimiento, **entonces** la prueba falla. |
| CA-04 | **Dado** la cadena real de la API, **cuando** se calcula su SPKI, **entonces** contiene una llave fijada. |
| CA-05 | **Dado** la app instalada en un celular, **cuando** abre el catálogo, **entonces** carga los salones desde la API sin errores de TLS. |
| CA-06 | **Dado** el lint de Android, **cuando** revisa la configuración, **entonces** no reporta pins sin respaldo ni por vencer. |
