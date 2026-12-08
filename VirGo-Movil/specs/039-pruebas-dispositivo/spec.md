# Spec — 039 Pruebas automatizadas en dispositivo físico

| Campo | Valor |
|---|---|
| Módulo | `039-pruebas-dispositivo` |
| Versión | 0.1.0 |
| Estado | Aprobado por Karasu (2026-11-29) |
| Fecha | 2026-11-29 |
| Constitución | v1.2.0 |
| Rol | Visitante y Cliente |
| Fuente | Prompts de evaluación v2 del profesor, sección 3 «Pruebas de automatización para apps móviles» |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

En la evaluación final, el profesor conecta un **dispositivo físico** y ejecuta la
suite de pruebas automatizadas desde PowerShell o la terminal del IDE. Hasta hoy
la app solo tiene pruebas en la JVM (Robolectric) y **ninguna prueba
instrumentada** (`androidTest`).

Este módulo agrega una suite instrumentada que corre la app real en el
celular: navegación del visitante, validaciones de acceso, sesión del cliente
contra la API real y controles de seguridad del paquete instalado.

## 2. Alcance

| Grupo | Qué prueba | Necesita API o cuenta |
|---|---|---|
| Visitante | La app abre en el inicio de visitante; desde ahí se llega a Iniciar sesión y a Crear cuenta, y se regresa | No |
| Acceso | Iniciar sesión vacío muestra errores; un correo inválido se rechaza; Recuperar contraseña no envía sin correo | No |
| Seguridad | Solo se pide el permiso `INTERNET`; `allowBackup` está apagado; el tráfico sin cifrar está bloqueado; ningún archivo de la app guarda un JWT en texto plano | No (la revisión del JWT sí, con cuenta) |
| Sesión del cliente | Iniciar sesión con la API real, abrir las pestañas principales, comprobar que la sesión **persiste** al recrear la app y cerrar sesión con `POST /auth/logout` | Sí: cuenta de pruebas |

Fuera de alcance: pruebas que escriben datos en la API (reservas, cotizaciones)
y pruebas en CI con emulador.

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | La suite corre con `.\gradlew :app:connectedDebugAndroidTest` en el dispositivo conectado. |
| RF-02 | Un script de PowerShell (`scripts/pruebas-dispositivo.ps1`) verifica que haya un dispositivo, ejecuta la suite y muestra dónde quedó el reporte. |
| RF-03 | Cada prueba arranca con los datos de la app borrados (Android Test Orchestrator con `clearPackageData`), para que el orden no afecte el resultado. |
| RF-04 | Las pruebas de sesión leen la cuenta de pruebas de argumentos de instrumentación (`virgoEmail`, `virgoPassword`). Si no se dan, se **omiten** con aviso y no fallan. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Seguridad:** ninguna credencial se escribe en el repositorio, en archivos ni en reportes. El script las toma de variables de entorno (`VIRGO_E2E_EMAIL`, `VIRGO_E2E_PASSWORD`) y se usa una cuenta de pruebas, nunca una personal. |
| RNF-02 | **Sin cambios en la app:** solo se agregan pruebas, configuración de Gradle y el script; no cambia código de `src/main`. |
| RNF-03 | **Calidad:** ktlint y detekt también revisan `src/androidTest`. |
| RNF-04 | **Tiempo:** la suite completa tarda menos de 5 minutos en un celular de gama media. |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Con el celular conectado y sin cuenta, el script ejecuta la suite y las pruebas de Visitante, Acceso y Seguridad pasan; las de sesión aparecen como omitidas. |
| CA-02 | Con la cuenta de pruebas en las variables de entorno, también pasan las pruebas de sesión. |
| CA-03 | El reporte HTML queda en `app/build/reports/androidTests/connected/`. |
| CA-04 | `ktlintCheck` y `detekt` en verde. |
