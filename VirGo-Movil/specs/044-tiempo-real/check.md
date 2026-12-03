# Check — 044 Tiempo real

Cada estado debe acompañarse de evidencia. No cerrar el módulo con implementación, pruebas o entrega pendientes.

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Estado del spec | En revisión |
| Revisó | Pendiente |
| Fecha de cierre | — |

## 1. Especificación y gobernanza

| Control | Evidencia | Estado |
|---|---|---|
| Spec, plan y tareas aprobados | Pendiente; aprobación documental preliminar no completa T4402 ni habilita código sin inventario aprobado, cierre de 000 y contratos probados | ⏳ |
| Atomicidad | Una capacidad transversal de actualización de lecturas, no nuevas pantallas | ✅ |
| Plantillas | Estructura de `.specify/templates/{spec,plan,task,check}.md` | ✅ |
| Constitución | Tabla del plan; Art. II bloquea implementación hasta resolver base | ⏳ |
| Worktree propio | `feat/044-tiempo-real` desde `origin/develop`, base `5544faf`; carpeta `virgo-044-tiempo-real` | ✅ |
| Matriz y preguntas | P-01–P-03 y matriz del plan pendientes de completar/aprobar | ⏳ |
| MCP | Sin nuevo MCP; no nueva pantalla/rediseño; sin requerir escritura en Figma | ➖ |
| Campos y longitudes | No hay campos nuevos; límites existentes sin cambios | ➖ |
| RF/CA trazados | Matriz de task.md | ✅ |

## 2. Criterios de aceptación

| CA | Evidencia requerida | Estado |
|---|---|---|
| CA-01 | Tests por ViewModel y lifecycle: carga inicial/retorno único; reutilizar lectura vigente de la misma clave sin encolar | ⏳ |
| CA-02 | Tiempo virtual 9,999/10/20/30 s en cuatro familias | ⏳ |
| CA-03 | Pausa/salida, 60 s oculto, retorno y reinicio a 10 s | ⏳ |
| CA-04 | Fake suspendido + disparos simultáneos, máximo 1 petición y cero cola | ⏳ |
| CA-05 | Compose gesto/acción accesible en lista normal/vacía/error | ⏳ |
| CA-06 | Fallo conserva datos y siguiente tick tiene éxito | ⏳ |
| CA-07 | Fake de RefreshTrigger sustituye polling sin cambiar UI | ⏳ |
| CA-08 | Logout, cambio de cuenta y cambio de recurso dentro de la misma cuenta: respuesta tardía no altera datos ni indicador nuevos | ⏳ |
| CA-09 | Diff sin catálogo/búsqueda, IA, app/build.gradle.kts ni infraestructura | ⏳ |
| CA-10 | Matriz final con rutas y pruebas de cada ViewModel/lista | ⏳ |

## 3. Pruebas

| Tipo | Evidencia | Estado |
|---|---|---|
| Unitarias | Trigger, coordinador y ViewModels: ejecución/totales pendientes | ⏳ |
| Integración | LifecycleRegistry/Robolectric, MockWebServer sin backend real | ⏳ |
| UI | Gesto, semántica accesible, indicador, recomposición y navegación | ⏳ |
| Seguridad | Cancelación sesión/identidad, sin datos sensibles en logs | ⏳ |
| Mutación | Medir Pitest en JVM modificado o justificar módulos no compatibles | ⏳ |
| Validación de longitudes | Sin campos nuevos ni cambios de límites | ➖ |
| Humo | No autorizado ejecutar emulador/backend; pendiente de permiso y APK publicado | ⏳ |

## 4. DevSecOps

| Control | Evidencia | Estado |
|---|---|---|
| Gates locales | `./gradlew ktlintCheck detekt lintDebug testDebugUnitTest`: no ejecutados; fase documental | ⏳ |
| Gitleaks | Enlace a check del PR pendiente | ⏳ |
| Dependency review | Enlace a check del PR pendiente; sin cambios de dependencias previstos | ⏳ |
| CodeQL / análisis | Enlaces a checks pendientes | ⏳ |
| Workflows y permisos | No se modificarán; verificar diff final | ⏳ |
| Sin credenciales en logs/artefactos | Revisar diff y evidencia final | ⏳ |

## 5. PR e integración continua

- [ ] PR del módulo hacia **develop**, enlace pendiente.
- [ ] Checks requeridos en verde y revisión humana; agente no aprueba ni fusiona.
- [ ] Aviso a Karasu y Cesar con evidencia y bloqueos restantes.

## 6. Release

No se ejecuta release ni subida a Play en este encargo. No se afirma publicación o cierre.
La verificación de humo queda pendiente hasta autorización específica; versión, commit y artefacto publicado todavía no existen para este módulo.

## 7. Memoria y aprendizaje

- [ ] Entrada final con resultados reales y decisiones aprobadas.
- [ ] Mejoras propuestas: sincronizar estado de gobernanza y matriz de pantallas de develop antes de asignar integraciones transversales.
