# Tareas — 044 Tiempo real

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Versión | 0.1.0 |
| Estado | En revisión. Aprobación documental preliminar posible; ninguna tarea de implementación autorizada. T4402 exige después inventario real aprobado y dependencias acreditadas |
| Fecha | 2026-12-02 |
| Spec / Plan / Check | [spec.md](spec.md) · [plan.md](plan.md) · [check.md](check.md) |
| Constitución | Global v1.0.0; móvil v1.1.1 vigente |

Estados: ⏳ Pendiente · 🔄 En curso · ✅ Hecha con evidencia · ⛔ Bloqueada.
Cada tarea es una unidad estimada de 30–120 minutos; si el inventario exige más pantallas, desglosar y volver a aprobar antes del código.

## F0 · Aprobaciones e inventario

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4401 | F0 | Resolver P-01–P-03, incorporar matriz de rutas/ViewModels/contratos reales sin cambiar código | Entrega MVP en develop, cierre de 000 y contratos probados | arquitecto-movil + persona | Matriz completa sin archivos prohibidos; evidencia del cierre y URL/JSON probado | ⛔ Faltan pantallas y evidencia de dependencias |
| T4402 | F0 | Obtener aprobación explícita de spec, plan, matriz y tareas | T4401 | Cesar / Karasu | Mensaje o revisión humana enlazados | ⏳ |

## F1 · Infraestructura reutilizable

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4403 | F1 | Implementar RefreshTrigger y polling cancelable, vinculación DI y pruebas de reloj | T4402 | dev-android | Primer tick a 10 s, siguientes 20/30; fake sustituible; sin ciclos Gradle | ⏳ |
| T4404 | F1 | Implementar coordinador por ViewModel con exclusión e identidad | T4403 | dev-android | Carga inicial/retorno/gesto/tick concurrentes: máximo 1; sin cola, bloqueo liberado tras fallo/cancelación | ⏳ |
| T4405 | F1 | Implementar adaptador lifecycle del destino activo y pruebas | T4404 | dev-android | Retorno único, cero ticks ocultos; reinicio limpio; no jobs desacoplados ni duplicados por recomposición | ⏳ |
| T4406 | F1 | Implementar contenedor PullToRefreshBox y alternativa accesible | T4402 | ui-designsystem | Tests lista llena/vacía/error; indicador termina; textos en recursos | ⏳ |

## F2 · Integración por familia

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4407 | F2 | Integrar mensajes/chat y sus pruebas de ViewModel | T4405, T4406, pantalla real | dev-android | CA-01–CA-06 y CA-08 con tiempo virtual en ViewModel real | ⛔ No existe en base |
| T4408 | F2 | Integrar cotizaciones y sus pruebas de ViewModel | T4405, T4406, pantalla real | dev-android | Igual a T4407; no repetir envío/aceptación/rechazo | ⛔ No existe en base |
| T4409 | F2 | Integrar reservas y sus pruebas de ViewModel | T4405, T4406, pantalla real | dev-android | Igual a T4407; preservar filtros y selección | ⛔ No existe en base |
| T4410 | F2 | Integrar avisos/notificaciones y sus pruebas de ViewModel | T4405, T4406, pantalla real | dev-android | Igual a T4407; no alterar controlador de catálogo | ⛔ No existe pantalla independiente en base |
| T4411 | F2 | Integrar retorno y gesto en restantes listas/lecturas de la matriz aprobada | T4405, T4406 | dev-android | Matriz con pruebas por entrada; sin sondeo fuera de cuatro familias | ⛔ Inventario pendiente |

## F3 · Verificación y entrega

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4412 | F3 | Verificar integración lifecycle/red y seguridad de sesión | T4407–T4411 | qa-movil | Robolectric + MockWebServer; logout, cuenta y cambio de recurso en misma cuenta; resultados tardíos no alteran datos ni indicador nuevos; totales en check | ⏳ |
| T4413 | F3 | Medir mutación aplicable o justificar módulos no compatibles | T4412 | qa-movil | Pitest de JVM modificado; resultados reales o limitación explícita | ⏳ |
| T4414 | F3 | Ejecutar gates completos y auditar diff excluido | T4413 | qa-movil | `./gradlew ktlintCheck detekt lintDebug testDebugUnitTest` todos verdes; CA-09 | ⏳ |
| T4415 | F3 | Registrar evidencia, decisiones y compatibilidad contractual en memoria | T4414 | arquitecto-movil | check actualizado; sin cambio de contrato, sin datos sensibles | ⏳ |
| T4416 | F3 | Crear commits feat(044) citando T44xx y abrir PR hacia develop, avisar a responsables | T4415 | dev-android | PR con base develop y checks; no aprobar ni fusionar | ⏳ |
| T4417 | F3 | Documentar entrega manual y humo pendientes, sin ejecutarlos | T4416 | qa-movil | Release fuera de alcance; humo requiere permiso específico; módulo no marcado Cerrado | ⏳ |

## Matriz de trazabilidad

| Requerimiento / Criterio | Tareas |
|---|---|
| HU-01, RF-01, CA-01 | T4405, T4407–T4412 |
| HU-02, RF-02, RNF-02, CA-02 | T4403, T4407–T4410 |
| RF-03, CA-03 | T4405, T4407–T4412 |
| HU-03, RF-04, RNF-03, CA-05 | T4406–T4412 |
| RF-05, CA-04 | T4404, T4407–T4412 |
| RF-06, CA-06 | T4404, T4407–T4412 |
| HT-01, RF-07, RNF-06, CA-07 | T4403–T4405 |
| RF-08, RNF-01, CA-08 | T4404, T4407–T4412 |
| RNF-04 | T4403, T4405, T4412 |
| RNF-05, CA-09 | T4401, T4414–T4417 |
| CA-10 | T4401, T4407–T4412 |
