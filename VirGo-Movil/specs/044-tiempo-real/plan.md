# Plan — 044 Tiempo real

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Versión | 0.1.0 |
| Estado | Aprobado el 2026-12-02; implementación autorizada, avisos diferidos a 041/105 |
| Fecha | 2026-12-02 |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |
| Constitución | Global v1.0.0; móvil v1.1.1 vigente (v1.2.0 propuesta) |

## 1. Resumen técnico

- `RefreshTrigger` expone un `Flow` frío de señales. `PollingRefreshTrigger` espera 10 s antes del primer tick; no carga datos ni conoce Android. Ambos viven en `app/refresh`, sin crear módulos ni dependencias.
- Un coordinador por ViewModel arbitra carga inicial, `ON_RESUME`, gesto y ticks con una sola exclusión mutua no bloqueante.
- Un adaptador Compose reutilizable conecta `Lifecycle ON_RESUME` y `repeatOnLifecycle(STARTED)` al ciclo de vida de la entrada de navegación activa.
- El ViewModel recibe los eventos, decide la lectura y publica el estado; la UI no invoca repositorios.
- Un componente de `:core:designsystem` envuelve `PullToRefreshBox` de Material 3 y ofrece alternativa accesible.
- Revisión aprobada por Cesar el 2026-12-02: sin botón visible de actualización; customAction de semantics. Estado de petición en curso separado del indicador exclusivamente manual; retorno y polling silenciosos.
- Autorización final de Cesar el 2026-12-02: implementar el resto de 044 y diferir avisos a 041/105 sin crear destinos ni contratos.

## 2. Contexto técnico

| Aspecto | Decisión |
|---|---|
| Lenguaje / framework | Kotlin, Compose Material 3, MVVM/UDF, Hilt y Flow existentes |
| Persistencia | Ninguna nueva; repositorios actuales siguen siendo fuente de verdad |
| Seguridad | Sesión y autorización existentes; cancelación por identidad |
| Pruebas | JUnit, coroutines-test con tiempo virtual, Robolectric/Compose y MockWebServer existentes |
| CI/CD | Comandos existentes; PR a `feat/mvp-tres-roles`, sin modificar CI/CD |
| Restricción de dependencias | No editar `app/build.gradle.kts`; verificar disponibilidad de lifecycle y Material 3 antes del código. Si falta una dependencia, pedir coordinación, no eludir la restricción |

## 3. Constitution Check

| Art. | Tema | Resultado | Cómo se cumple |
|---|---|---|---|
| I | SDD / atomicidad | ✅ | Una capacidad transversal: actualización de lecturas existentes; cuatro documentos y aprobación pendiente |
| II | Base y dependencias | ⚠️ | Cesar autoriza explícitamente el 2026-12-02 ejecutar 044 con 000 en 38/40; no declara su cierre. Base MVP 45b73a1; falta pantalla remota de avisos |
| III | Arquitectura | ✅ | Dominio sin Android; coordinación por ViewModel, repositorios existentes, DI y estado inmutable |
| IV | Contrato | ✅ | Solo reutilización de lecturas; inventario contractual pendiente, sin nuevos DTO/endpoints |
| V | Seguridad | ✅ | Sin secretos, permisos nuevos ni escrituras automáticas; cancelación por identidad |
| VI | Calidad | ✅ | Pruebas por ViewModel y ciclo de vida; ningún resultado aún ejecutado |
| VII | Interfaz | ✅ | Componente reutilizable, textos en recursos y accesibilidad; no rediseño ni pantallas nuevas |
| VIII | Entrega | ✅ | Gates existentes y PR sin merge; release expresamente fuera del encargo |
| IX | Observabilidad | ✅ | Red existente conserva correlación; no registrar cuerpos ni añadir logs sensibles |
| X | Memoria | ✅ | Bitácora y evidencia; commits `feat(044): ...` incluyen ID T44xx en descripción |
| XI | Agentes | ✅ | Roles definidos; no implementar tareas sin aprobación, sin operaciones prohibidas |
| XII | Idioma | ✅ | Documentación española, identificadores ingleses |

La excepción expresa del responsable queda registrada en memoria; no modifica la constitución ni cierra `000`, ni se extiende a otros módulos. Los contratos se toman de repositorios y pruebas existentes del MVP, según instrucción de Cesar. P-04 resuelta: avisos fuera hasta su pantalla en 041/105; implementación del resto autorizada.
Figma no se consulta porque no se especifica una pantalla nueva ni un rediseño; se conserva la UI existente y se aplica su componente de actualización.

## 4. Estructura

Rutas propuestas, sujetas a validar contra la integración del MVP:

```text
VirGo-Movil/
  app/.../refresh/RefreshTrigger.kt
  app/.../refresh/RefreshController.kt
  app/.../refresh/RefreshLifecycleEffect.kt
  core/designsystem/.../components/VirGoRefreshContainer.kt
  app/.../ui/<pantallas existentes incluidas>/<ViewModel y enlace mínimo de UI>
  app/src/test/.../refresh/ y pruebas de cada ViewModel incluido
  specs/044-tiempo-real/{spec,plan,task,check}.md
```

No se crea módulo Gradle nuevo: interfaz, polling y coordinador quedan en `app/refresh`, evitando ciclos y cambios de dependencias. Cada ViewModel conserva sus dependencias Hilt y construye su coordinador con su propio scope y sesión; el constructor del coordinador recibe un `RefreshTrigger` sustituible (polling por defecto). Un futuro cambio de fuente se resuelve en este componente, no en las pantallas.

## 5. Decisiones técnicas (ADR)

| ADR | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| 044-01 | Flow frío cancelable de ticks, 10 s fijos, primer tick diferido | Timer global, WorkManager, bucle permanente | Ciclo de vida y pruebas deterministas; cero trabajo oculto |
| 044-02 | Coordinador por ViewModel y clave de consulta; descartar señales mientras hay petición | Encolar con Mutex bloqueante; cancelar/reiniciar cada tick | Evitar ráfagas y duplicaciones; no matar lecturas lentas por cada señal |
| 044-03 | Reutilizar un adaptador de ciclo de vida | Lifecycle repetido en cada pantalla | Pantallas mínimas y una sola semántica testeable |
| 044-04 | Trigger sustituible, independiente de repositorios y pantallas | Consumir push directamente en Compose | Migración futura a 105 sin tocar pantallas |
| 044-05 | Inventario cerrado tras recibir MVP | Crear pantallas/API ficticias o importar ramas ajenas | Respetar base y NO TOCAR |

## 6. Diseño

### 6.1 Inventario y contrato

Inventario verificado en `origin/feat/mvp-tres-roles` (`45b73a1`). Rutas y estado conectado: `app/.../demo/RoleWorkspace.kt`, mapas `CONNECTED_SCREENS`. Todas las rutas son internas del workspace, no endpoints.
Prefijo de pantallas/ViewModels: `app/src/main/kotlin/mx/virgo/app/ui/`. Contratos: interfaces de `core/domain`, adaptadores de `core/data` y API/DTO de `core/network`, con sus pruebas existentes. No se modifica su contrato remoto.

| Rutas / pantalla | Archivos / ViewModels | Lecturas existentes | Actualización prevista |
|---|---|---|---|
| messages/chat, cliente/propietario/proveedor | messages/MessagesScreen.kt, MessagesViewModel | ConversationsRepository.list/messages; GetQuotesUseCase para selector de nuevo mensaje | Retorno + 10 s + gesto en bandeja y conversación; preservar compositor |
| quotes, lista/detalle cliente | quotes/QuotesScreen.kt, QuotesViewModel | GetQuotesUseCase, GetQuoteUseCase | Retorno + 10 s + gesto; detalle conserva ID |
| ownerRequests, lista/detalle propietario | ownerrequests/OwnerRequestsScreen.kt, OwnerRequestsViewModel | GetQuotesUseCase, GetQuoteUseCase | Retorno + 10 s + gesto; no borrar formulario de respuesta |
| providerRequests/providerRequest | providers/ProviderInsightsScreens.kt, ProviderInsightsViewModel | ProvidersRepository y QuotesRepository | Retorno + 10 s + gesto de solicitudes; otras vistas del mismo VM no son periódicas |
| bookings, lista/comprobante cliente | bookings/BookingsScreen.kt, BookingsViewModel | GetBookingsUseCase, GetBookingUseCase, FindBookingByFolioUseCase | Retorno + 10 s + gesto; no disparar automáticamente búsqueda por folio |
| ownerCalendar, reservas/días propietario | ownercalendar/OwnerCalendarScreen.kt, OwnerCalendarViewModel | GetMyVenuesUseCase, GetBookingsUseCase, GetVenueDaysUseCase | Retorno + 10 s + gesto; preservar mes/salón/día/formulario |
| notifications | No figura en CONNECTED_SCREENS; sección Próximamente. DemoNotifications es demo; ExploreViewModel cuenta avisos dentro del catálogo excluido | NoticesRepository, GetNoticesUseCase, NoticesApi y pruebas existen | **Fuera: diferido a 041/105 por decisión de Cesar** |
| event y subrutas de planificación | events/EventsScreen.kt, EventsViewModel, EventFormViewModel | EventsRepository | Retorno + gesto de listas; conservar evento y edición |
| invitados / pendientes del evento | events/GuestsViewModel y TasksViewModel, contenidos del evento | EventPlanningRepository | Retorno + gesto; conservar ID de evento y borradores |
| budget/payments | finance/BudgetScreens.kt y PaymentsScreen.kt, BudgetViewModel y PaymentsViewModel | EventFinanceRepository | Retorno + gesto en listas; excluir sugerencias IA |
| favorites | favorites/FavoritesScreen.kt, FavoritesViewModel | FavoritesRepository | Retorno + gesto; no modificar catálogo ni FavoriteHeart embebido en él |
| profile, todos los roles | account/AccountProfileScreen.kt, AccountProfileViewModel | GetProfileUseCase | Retorno; preservar formulario/estado de guardado |
| providers y detalle, cliente | providers/ClientProvidersScreen.kt, ProviderCatalogViewModels.kt | ProvidersRepository | Retorno + gesto de lista; no confundir catálogo de proveedores con salones excluidos |
| providerHome/providerAgenda | providers/ProviderAgendaScreen.kt, ProviderAgendaViewModels.kt | ProvidersRepository; QuotesRepository en inicio | Retorno + gesto de agenda; sin convertir agenda manual en reservas remotas |
| providerProfile/providerZones | providers/ProviderProfileScreen.kt, ProviderProfileViewModel | ProvidersRepository | Retorno preservando borrador |
| providerReviews/providerStats | providers/ProviderInsightsScreens.kt, ProviderInsightsViewModel | ProvidersRepository y QuotesRepository | Retorno + gesto de reseñas; sin polling de estas vistas |
| ownerHome | ownerhome/OwnerHomeScreen.kt, OwnerHomeViewModel | GetMyVenuesUseCase, GetQuotesUseCase, GetBookingsUseCase | Retorno; resumen no periódico |
| ownerVenues y gestión | ownervenues/OwnerVenuesScreen.kt, OwnerVenuesViewModel | GetMyVenuesUseCase | Retorno + gesto; conservar edición; no catálogo público/búsqueda |
| ownerPricing/ownerSetups | ownertools/VenueToolsScreens.kt, VenueToolsViewModel | OwnerToolsRepository | Retorno + gesto de listas; conservar salón y borradores |
| ownerPayments/ownerStats | ownertools/InsightsScreens.kt, OwnerInsightsViewModel | GetMyVenuesUseCase, GetQuotesUseCase, GetBookingsUseCase | Retorno; gesto cuando lista; conservar filtro temporal |
| ownerReviews | ownertools/ReviewsScreens.kt, OwnerReviewsViewModel | GetMyVenuesUseCase, ReviewsRepository | Retorno + gesto; conservar salón |
| Detalle de salón y formularios de cotización/reserva | venuedetail/VenueDetailViewModel, quotes/QuoteRequestViewModel, bookings/BookingConfirmViewModel | GetVenueDetailUseCase | Retorno solo de datos auxiliares, sin sobrescribir formulario ni repetir mutaciones; no tocar ClientExplore ni catálogo |
| Formularios de alta y reseña | VenueWizardViewModel, ReviewFormViewModel | Mutaciones y borradores, no listas remotas autónomas | Sin repetir mutaciones ni borrar borradores; refrescar sus listas propietarias |
| Catálogo/búsqueda de salones e IA | beta/BetaCatalog*, explore/*, guest/*, studio/*, assistant/*, AiDtos, ContractCall.kt | Excluidos | Ningún cambio, confirmado por Cesar |
| Login/registro/recuperación, workspace local y secciones Próximamente | Flujos existentes de sesión y demo | No son listas remotas | Sin sondeo ni reenvío de mutaciones |

Todas las lecturas protegidas conservan sesión/cuenta/rol del repositorio existente. La autorización no convierte resultados de pruebas MockWebServer en evidencia de producción.
Si un repositorio devuelve caché vencida sin revalidación, acordar la corrección mínima fuera de archivos prohibidos antes de implementarla.

### 6.2 Ciclo de vida y concurrencia

1. La entrada de navegación activa provee su `LifecycleOwner`; no usar únicamente el de la Activity. La salida de composición cancela el efecto. Una entrada oculta que permaneciera STARTED se filtra además por ser el destino activo.
2. `ON_RESUME` envía una solicitud inmediata al ViewModel; si ya hay una lectura de la misma clave en curso, la reutiliza sin encolar otra. Si el efecto se instala cuando ya está RESUMED, entrega una sola solicitud inicial; evita duplicarla con la carga de `init`. Se centraliza la carga inicial, no se añaden dos rutas independientes.
3. `repeatOnLifecycle(STARTED)` inicia una única colección suspendida del trigger en el ViewModel, como hija del bloque cancelable, no un `launch` desacoplado en `viewModelScope`.
4. Al pausar, suspender también el trigger periódico hasta RESUMED; STARTED delimita el recolector pero no basta por sí solo para evitar polling tras `ON_PAUSE`. Al volver, `ON_RESUME` actualiza y el período empieza de cero. Al detener, eliminar la entrada o salir de composición, cancelar recolector y lecturas de refresco.
5. `RefreshController` admite la lectura síncronamente bajo un lock antes de arrancar su Job; descarta disparos ocupados sin cola. Un ticket de contexto conserva clave, generación e identidad; `ensureCurrent()` valida ese ticket después de cada lectura suspendida y antes de publicar. Incluye primera carga, retorno, gesto y ticks. No usar `collectLatest` para cancelar trabajo cada 10 s.
6. Cada tick usa el mismo contrato de petición del ViewModel; una lectura pendiente hace que ese tick se descarte. No hay ticks de compensación al volver.
7. Cancelación se propaga (`CancellationException` no se convierte en error); tras cancelación/fallo se limpia `isRefreshing`. Error conserva contenido y permite nuevo intento.
8. Al cambiar sesión o clave (incluido otro recurso dentro de la misma cuenta), cancelar lectura anterior, incrementar generación y descartar resultados tardíos; la generación impide contaminación aun con un fake no cooperativo. También proteger la limpieza del indicador en `finally`: una operación antigua no puede apagar el indicador de la nueva.

La exclusión es por lectura lógica y ViewModel propietario. Evitar múltiples propietarios de una misma pantalla por recomposición; las peticiones distintas de una pantalla pueden formar una única operación de carga. No bloquear globalmente toda la app.

### 6.3 UI y seguridad

- `VirGoRefreshContainer` usa `PullToRefreshBox(isRefreshing, onRefresh)` y delega todo al ViewModel. Permite scroll/gesto con contenido vacío o error y customAction accesible con texto en recursos, sin TextButton ni rótulo visible añadido.
- Las lecturas son silenciosas por defecto. El contenedor y callbacks Reintentar marcan explícitamente la solicitud como manual mediante el coordinador; el lifecycle conserva el callback silencioso. La exclusión de red no depende del indicador visual; una lectura automática suspendida no publica `isRefreshing=true` ni reinicia `loading`.
- Datos previos, filtros y borradores permanecen; usar `isRefreshing` separado del estado de primera carga cuando proceda.
- La UI solo conecta el efecto reutilizable y el contenedor; no crea temporizadores ni llamadas Retrofit.
- Hilt conserva los repositorios y sesión existentes. `RefreshController` acepta `RefreshTrigger` por constructor y un fake emite señales en pruebas. El futuro push decide cuándo invalidar, pero no altera las pantallas ni elimina la actualización manual.
- Sin logs con mensajes, nombres, correos o tokens; red, sesión expirada y correlación ya existentes.

## 7. DevSecOps y CI/CD

| Gate | Herramienta | Cuándo |
|---|---|---|
| Estático y pruebas solicitados | `./gradlew ktlintCheck detekt lintDebug testDebugUnitTest` | Tras implementación y antes de PR |
| Compatibilidad Windows | `.\gradlew.bat ktlintCheck detekt lintDebug testDebugUnitTest` | Equivalente local desde `VirGo-Movil/` |
| Mutación | `./gradlew pitest` | Si aplica a clases JVM añadidas cubiertas por su configuración; documentar módulos y resultados |
| Secretos/dependencias/SAST | Gitleaks, dependency review, CodeQL existentes | PR; sin editar workflows |
| PR | `feat/044-tiempo-real → feat/mvp-tres-roles` | Tras aprobación, implementación y gates verdes; sin aprobar ni fusionar |
| Release / Play | No ejecutar | Fuera del encargo; no declarar módulo publicado/cerrado |

No borrar `local.properties`; si falta SDK en el worktree, usar variables de entorno del SDK sin copiar secretos. No iniciar backend/emulador. Costo: sin infraestructura nueva; carga de lecturas limitada a pantallas activas.

## 8. Estrategia de pruebas

| Nivel | Dónde | Qué cubre |
|---|---|---|
| Unitarias | Trigger, coordinador y cada ViewModel real incluido | `runTest`, scheduler compartido; `advanceTimeBy` + `runCurrent`; ticks 10/20/30 s; parada/reentrada; exclusión con `CompletableDeferred`; fallos/cancelación; cambio de cuenta; fake alternativo |
| Integración | Robolectric LifecycleRegistry y repositorios con MockWebServer | STARTED/RESUMED/PAUSED/STOPPED/DESTROYED, navegación y cancelación, número de peticiones HTTP, sin producción |
| UI | Compose Testing/Robolectric | Gesto y alternativa accesible; lista llena/vacía/error; indicador; recomposición no duplica recolectores |
| Seguridad | Fakes y pruebas de sesión | Sin lecturas protegidas tras logout, sin datos tardíos de A en B; no añadir logging sensible |
| Mutación | JVM con Pitest | No se modifican los módulos JVM puros cubiertos por Pitest. La nueva lógica reside en app (Android), fuera del target configurado; no atribuirle mutación verde |
| Humo | Manual sobre APK publicado | Pendiente de autorización específica para emulador/dispositivo y release; no ejecutar en esta fase |

## 9. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| `000` pendiente | Excepción explícita de Cesar del 2026-12-02, registrada sin declarar cierre |
| Avisos sin pantalla remota en MVP | P-04 resuelta: fuera de 044; se realizará con 041/105 |
| Excluir catálogo contradice «todas» | P-02 explícita; prioridad a NO TOCAR |
| Pantalla en back stack sigue STARTED | Usar entrada activa + RESUMED y pruebas de navegación |
| Timeout mayor que intervalo | Descartar ticks en curso, no encolar ni cancelar cada tick |
| Sondeo no refleja cambios por caché | Auditar política de repositorios antes de afirmar actualización efectiva |
| Dependencia faltante exige Gradle prohibido | Bloquear y pedir coordinación, no editar `app/build.gradle.kts` |
| Campos escritos se pierden | Actualizar solo lecturas y conservar borradores/selección; tests |

## 10. Fases

| Fase | Contenido | Tareas |
|---|---|---|
| F0 | Aprobaciones e inventario | T4401–T4402 |
| F1 | Infraestructura reutilizable | T4403–T4406 |
| F2 | Integraciones por familia | T4407–T4411 |
| F3 | Verificación y entrega | T4412–T4417 |
