# Check — 044 Tiempo real

Cada estado debe acompañarse de evidencia. No cerrar el módulo con implementación, pruebas o entrega pendientes.

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Estado del spec | Aprobado; implementación autorizada, avisos fuera hasta 041/105 |
| Revisó | Pendiente |
| Fecha de cierre | — |

## 1. Especificación y gobernanza

| Control | Evidencia | Estado |
|---|---|---|
| Documentos y exclusiones aprobados | Mensaje de Cesar del 2026-12-02 en esta sesión: «Apruebo los documentos del 044. Catálogo, búsqueda e IA quedan excluidos» | ✅ |
| Autorización de implementación | Mensaje de Cesar del 2026-12-02: «Difiere avisos… Autorizo implementar». Excepción expresa de 000 registrada en memoria | ✅ |
| Atomicidad | Una capacidad transversal de actualización de lecturas, no nuevas pantallas | ✅ |
| Plantillas | Estructura de `.specify/templates/{spec,plan,task,check}.md` | ✅ |
| Constitución | Tabla del plan; excepción expresa del responsable registrada el 2026-12-02, sin cierre de 000 ni enmienda inferida | ✅ |
| Worktree propio | `feat/044-tiempo-real` rebasada sobre `origin/feat/mvp-tres-roles`, base `45b73a1`; carpeta `virgo-044-tiempo-real`. Solo se trasladaron documentos propios | ✅ |
| Matriz y preguntas | Inventario en plan §6.1; P-01–P-04 resueltas por Cesar; avisos se difiere a 041/105 | ✅ |
| MCP | Sin nuevo MCP; no nueva pantalla/rediseño; sin requerir escritura en Figma | ➖ |
| Campos y longitudes | No hay campos nuevos; límites existentes sin cambios | ➖ |
| RF/CA trazados | Matriz de task.md | ✅ |

## 2. Criterios de aceptación

| CA | Evidencia requerida | Estado |
|---|---|---|
| CA-01 | RefreshControllerTest, RefreshLifecycleEffectTest, pruebas por familia; [E-02/E-03](../../docs/evidencia/044-tiempo-real.md) | ✅ |
| CA-02 | PeriodicFamiliesRefreshTest y RefreshControllerTest; tiempo virtual 9,999/10/20/30 s | ✅ |
| CA-03 | Ambas suites anteriores y RefreshLifecycleEffectTest; parada y reentrada | ✅ |
| CA-04 | RefreshControllerTest y lecturas suspendidas de PeriodicFamiliesRefreshTest | ✅ |
| CA-05 | VirGoRefreshContainerTest (3 casos); wrappers de listas del inventario | ✅ |
| CA-06 | Pruebas de refresco de familias y ampliaciones UI de datos+error, E-03 | ✅ |
| CA-07 | RefreshControllerTest.fakeTriggerUsesSameContractAndNonPeriodicDoesNotCollect | ✅ |
| CA-08 | RefreshControllerTest + pruebas de detalles obsoletos por familia, E-02/E-03 | ✅ |
| CA-09 | Diff revisado contra rama MVP y git diff --check, E-04 | ✅ |
| CA-10 | Inventario plan §6.1 y suites por familia, E-02/E-03; avisos expresamente diferido | ✅ |
| CA-11 | `RefreshControllerTest.periodicSuspendedReadNeverEmitsManualIndicator` y `returningSuspendedReadNeverEmitsManualIndicator`; helper de familias comprueba `isRequestInFlight=true` con `isRefreshing=false`; E-05 | ✅ |
| CA-12 | `VirGoRefreshContainerTest` sin nodos «Actualizar/Actualizando» visibles y con customAction vigente en reposo o actualización; E-05 | ✅ |

## 3. Pruebas

| Tipo | Evidencia | Estado |
|---|---|---|
| Unitarias | Gates locales verdes tras la revisión: 97 suites Android, 649 descubiertas, 648 ejecutadas, 0 fallos/errores, 1 omitida preexistente de 035; E-05 | ✅ |
| Integración | LifecycleRegistry/Robolectric y regresiones de repositorios MockWebServer en testDebugUnitTest; sin backend real | ✅ |
| UI | VirGoRefreshContainerTest, RefreshLifecycleEffectTest y ampliaciones de UI por familia; E-02/E-03 | ✅ |
| Seguridad | Cancelación sesión/identidad y resultados obsoletos en RefreshControllerTest; revisión E-04 | ✅ |
| Mutación | Solo app/designsystem modificados, sin módulos JVM puros del target Pitest; no se ejecutó ni se atribuye cobertura de mutación a app | ➖ |
| Validación de longitudes | Sin campos nuevos ni cambios de límites | ➖ |
| Humo | No autorizado ejecutar emulador/backend; pendiente de permiso y APK publicado | ⏳ |

## 4. DevSecOps

| Control | Evidencia | Estado |
|---|---|---|
| Gates locales | Equivalente Windows con gradlew.bat: BUILD SUCCESSFUL, 2m1s tras la revisión; E-05 | ✅ |
| Gitleaks | Enlace a check del PR pendiente | ⏳ |
| Dependency review | Enlace a check del PR pendiente; sin cambios de dependencias previstos | ⏳ |
| CodeQL / análisis | Enlaces a checks pendientes | ⏳ |
| Workflows y permisos | Sin cambios en diff final | ✅ |
| Sin credenciales en logs/artefactos | Revisión de diff y evidencia sin datos de sesión; Gitleaks remoto aún pendiente | ✅ |

## 5. PR e integración continua

- [x] [PR #61](https://github.com/virgorent/VirGO_Movil/pull/61) hacia **feat/mvp-tres-roles**, abierto sin fusión.
- [ ] Checks requeridos en verde y revisión humana; agente no aprueba ni fusiona.
- [x] PR menciona a Karasu y comunica evidencia, alcance diferido y pendientes; resultado comunicado a Cesar en esta sesión.
- [x] Revisión del PR #61 incorporada (T4428–T4430): sin botón visible de actualización, refrescos automáticos silenciosos e indicador solo manual; rama actualizada sin fusionar ni aprobar.

## 6. Release

No se ejecuta release ni subida a Play en este encargo. No se afirma publicación o cierre.
La verificación de humo queda pendiente hasta autorización específica; versión, commit y artefacto publicado todavía no existen para este módulo.

## 7. Memoria y aprendizaje

- [x] Entrada de implementación con resultados reales y decisiones aprobadas; no equivale a cierre publicado.
- [x] Mejoras propuestas: sincronizar estado de gobernanza y distinguir contratos simulados de pantallas realmente conectadas antes de asignar integraciones transversales.
- [x] Aprendizaje de la revisión: un único indicador no puede representar a la vez «petición en curso» y «la persona pidió actualizar»; separar ambas señales evita que el sondeo parezca una acción manual.
