# Tareas — 044 Tiempo real

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Versión | 0.1.0 |
| Estado | Aprobado por Cesar el 2026-12-02. Implementación autorizada; avisos diferidos a 041/105 |
| Fecha | 2026-12-02 |
| Spec / Plan / Check | [spec.md](spec.md) · [plan.md](plan.md) · [check.md](check.md) |
| Constitución | Global v1.0.0; móvil v1.1.1 vigente |

Estados: ⏳ Pendiente · 🔄 En curso · ✅ Hecha con evidencia · ⛔ Bloqueada.
Cada tarea es una unidad estimada de 30–120 minutos; si el inventario exige más pantallas, desglosar y volver a aprobar antes del código.

Evidencia de implementación y gates (2026-12-02): [E-01–E-05](../../docs/evidencia/044-tiempo-real.md). Los ✅ de código/pruebas remiten a ese informe y sus suites; no implican CI remoto, revisión, humo ni publicación.

## F0 · Aprobaciones e inventario

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4401 | F0 | Inventariar rutas/ViewModels/repositorios en la base MVP y registrar P-01–P-04 | Base 45b73a1 y autorización de Cesar | arquitecto-movil + persona | Matriz en plan §6.1; avisos sin pantalla confirmado por revisión solo lectura | ✅ Inventario documental completado |
| T4402 | F0 | Resolver P-04 y confirmar alcance final antes del código | T4401 | Cesar / Karasu | Mensaje del 2026-12-02: «Difiere avisos e implementa el resto del 044… Autorizo implementar» | ✅ |

## F1 · Infraestructura reutilizable

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4403 | F1 | Implementar RefreshTrigger y polling cancelable con fuente sustituible y pruebas de reloj | T4402 | dev-android | RefreshControllerTest, E-02 | ✅ |
| T4404 | F1 | Implementar coordinador por ViewModel con exclusión e identidad | T4403 | dev-android | RefreshControllerTest y MutationRefreshRaceTest, E-02 | ✅ |
| T4405 | F1 | Implementar adaptador lifecycle del destino activo y pruebas | T4404 | dev-android | RefreshLifecycleEffectTest + cancelación inicial, E-02 | ✅ |
| T4406 | F1 | Implementar contenedor PullToRefreshBox y alternativa accesible | T4402 | ui-designsystem | VirGoRefreshContainerTest, 3 casos, E-02 | ✅ |

## F2 · Integración por familia

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4407 | F2 | Integrar mensajes/chat y sus pruebas de ViewModel | T4405, T4406 | dev-android | PeriodicFamiliesRefreshTest, MutationRefreshRaceTest y MessagesTest, E-02/E-03 | ✅ |
| T4408 | F2 | Integrar cotizaciones y sus pruebas de ViewModel | T4405, T4406 | dev-android | PeriodicFamiliesRefreshTest, MutationRefreshRaceTest y pruebas UI de cotizaciones, E-02/E-03 | ✅ |
| T4409 | F2 | Integrar reservas y sus pruebas de ViewModel | T4405, T4406 | dev-android | PeriodicFamiliesRefreshTest y pruebas UI de reservas/calendario, E-02/E-03 | ✅ |
| T4410 | F2 | Avisos/notificaciones: diferidos a 041/105 | Decisión P-04 | dev-android | No tocar pantalla inexistente ni lector de catálogo; fuera del alcance autorizado | ➖ Diferido expresamente |
| T4411 | F2 | Verificar cobertura de integración de todas las listas/lecturas incluidas | T4418–T4427 | qa-movil | Inventario plan §6.1, integración y pruebas E-03 | ✅ |

Desglose de integración por familia (cada fila es una unidad independiente; preparación en paralelo sobre contrato común de F1, validación al completar sus dependencias):

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4418 | F2 | Retorno y gesto de eventos, invitados y pendientes | T4405, T4406 | dev-android | EventRefreshTest, E-03 | ✅ |
| T4419 | F2 | Retorno y gesto de finanzas no IA | T4405, T4406 | dev-android | FinanceRefreshTest, diff sin cambios de sugerencias IA, E-03/E-04 | ✅ |
| T4420 | F2 | Retorno de cuenta y gesto de favoritos | T4405, T4406 | dev-android | AccountProfileViewModelTest y FavoritesTest, E-03 | ✅ |
| T4421 | F2 | Retorno y gesto del catálogo/detalle de proveedores | T4405, T4406 | dev-android | ProviderRefreshViewModelTest, E-03 | ✅ |
| T4422 | F2 | Retorno y gesto de agenda, inicio y perfil de proveedor | T4405, T4406 | dev-android | ProviderRefreshViewModelTest, E-03 | ✅ |
| T4423 | F2 | Sondeo de solicitudes de proveedor y retorno de reseñas/estadísticas | T4405, T4406 | dev-android | OwnerRequests único sondeo; helper perfil no periódico, E-03 | ✅ |
| T4424 | F2 | Retorno de inicio propietario y gesto de salones propios | T4405, T4406 | dev-android | OwnerHomeRefreshViewModelTest y OwnerVenuesViewModelTest, E-03 | ✅ |
| T4425 | F2 | Retorno y gesto de herramientas, reseñas e informes de propietario | T4405, T4406 | dev-android | OwnerToolsTest y regresión existente, E-03 | ✅ |
| T4426 | F2 | Retorno del detalle de salón sin cambiar catálogo | T4405 | dev-android | VenueDetailViewModelTest, E-03 | ✅ |
| T4427 | F2 | Retorno de auxiliares en formularios de cotización/reserva | T4405 | dev-android | QuoteRequestViewModelTest y BookingConfirmViewModelTest, E-03 | ✅ |

## F3 · Verificación y entrega

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4412 | F3 | Verificar integración lifecycle/red y seguridad de sesión | T4407–T4411 | qa-movil | Gates completos verdes; E-01–E-04 y totales en check | ✅ |
| T4413 | F3 | Medir mutación aplicable o justificar módulos no compatibles | T4412 | qa-movil | App fuera del target JVM de Pitest; sin módulos puros modificados, justificado en E-04 | ✅ Justificación, no ejecución |
| T4414 | F3 | Ejecutar gates completos y auditar diff excluido | T4413 | qa-movil | `./gradlew ktlintCheck detekt lintDebug testDebugUnitTest`: BUILD SUCCESSFUL 2m41s; E-01/E-04 | ✅ |
| T4415 | F3 | Registrar evidencia, decisiones y compatibilidad contractual en memoria | T4414 | arquitecto-movil | check e informe E-01–E-04 actualizados; entrada en memoria | ✅ |
| T4416 | F3 | Crear commits feat(044) citando T44xx y abrir PR hacia feat/mvp-tres-roles, avisar a responsables | T4415 | dev-android | PR #61 abierto, base correcta y aviso en cuerpo; commit funcional c6f9e28; CI remoto/revisión pendientes | ✅ |
| T4417 | F3 | Documentar entrega manual y humo pendientes, sin ejecutarlos | T4416 | qa-movil | Check §6 e informe de evidencia: sin release ni humo; módulo no marcado Cerrado | ✅ |

## Matriz de trazabilidad

### Revisión del PR #61 autorizada por Cesar

| ID | Fase | Tarea | Depende de | Responsable (rol) | Verificación | Estado |
|---|---|---|---|---|---|---|
| T4428 | Revisión | Quitar botón visible, conservar customAction y adaptar pruebas UI | Revisión explícita del PR #61 | ui-designsystem | CA-12 y gesto con estados lleno/vacío/error; VirGoRefreshContainerTest 3/3 | ✅ |
| T4429 | Revisión | Separar solicitud en curso de indicador manual; retorno/polling silenciosos y Reintentar explícito | T4428 | dev-android | CA-11; trigger periódico con lectura suspendida no emite `isRefreshing=true`; Reintentar marcado manual en pantallas incluidas | ✅ |
| T4430 | Revisión | Reejecutar cuatro gates y actualizar evidencia, memoria y PR sin fusionar | T4429 | qa-movil | Gates verdes 2m1s; 97 suites, 649 descubiertas, 648 ejecutadas, 0 fallos/errores; PR actualizado sin fusión | ✅ |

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
| RF-01, RF-04, RF-06, RF-08, CA-01, CA-05, CA-06, CA-08, CA-10 | T4418–T4427 |
| RF-04, CA-12 | T4428, T4430 |
| RF-09, CA-11 | T4429, T4430 |
