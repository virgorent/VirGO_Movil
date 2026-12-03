# Plan — 044 Tiempo real

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Versión | 0.1.0 |
| Estado | En revisión; requiere aprobación antes del código |
| Fecha | 2026-12-02 |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |
| Constitución | Global v1.0.0; móvil v1.1.1 vigente (v1.2.0 propuesta) |

## 1. Resumen técnico

- `RefreshTrigger` expone un `Flow` frío de señales. `PollingRefreshTrigger` espera 10 s antes del primer tick; no carga datos ni conoce Android.
- Un coordinador por ViewModel arbitra carga inicial, `ON_RESUME`, gesto y ticks con una sola exclusión mutua no bloqueante.
- Un adaptador Compose reutilizable conecta `Lifecycle ON_RESUME` y `repeatOnLifecycle(STARTED)` al ciclo de vida de la entrada de navegación activa.
- El ViewModel recibe los eventos, decide la lectura y publica el estado; la UI no invoca repositorios.
- Un componente de `:core:designsystem` envuelve `PullToRefreshBox` de Material 3 y ofrece alternativa accesible.
- No implementar antes de aprobación y dependencias de la base; no inventar destinos ni contratos faltantes.

## 2. Contexto técnico

| Aspecto | Decisión |
|---|---|
| Lenguaje / framework | Kotlin, Compose Material 3, MVVM/UDF, Hilt y Flow existentes |
| Persistencia | Ninguna nueva; repositorios actuales siguen siendo fuente de verdad |
| Seguridad | Sesión y autorización existentes; cancelación por identidad |
| Pruebas | JUnit, coroutines-test con tiempo virtual, Robolectric/Compose y MockWebServer existentes |
| CI/CD | Comandos existentes; PR a `develop`, sin modificar CI/CD |
| Restricción de dependencias | No editar `app/build.gradle.kts`; verificar disponibilidad de lifecycle y Material 3 antes del código. Si falta una dependencia, pedir coordinación, no eludir la restricción |

## 3. Constitution Check

| Art. | Tema | Resultado | Cómo se cumple |
|---|---|---|---|
| I | SDD / atomicidad | ✅ | Una capacidad transversal: actualización de lecturas existentes; cuatro documentos y aprobación pendiente |
| II | Base y dependencias | ⚠️ | `000` figura sin cerrar y faltan pantallas en `develop`; bloquea implementación, no redacción |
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

La advertencia de II no se interpreta como dispensa: acreditar el cierre de `000` y la entrega de URL y JSON probado antes de ejecutar tareas de código. La aprobación documental preliminar no habilita F1: T4402 sigue pendiente hasta aprobar también el inventario real y verificar estas dependencias.
Figma no se consulta porque no se especifica una pantalla nueva ni un rediseño; se conserva la UI existente y se aplica su componente de actualización.

## 4. Estructura

Rutas propuestas, sujetas a validar contra la integración del MVP:

```text
VirGo-Movil/
  core/domain/.../refresh/RefreshTrigger.kt
  core/common/.../refresh/PollingRefreshTrigger.kt
  app/.../refresh/RefreshCoordinator.kt
  app/.../refresh/RefreshLifecycleEffect.kt
  app/.../di/RefreshModule.kt
  core/designsystem/.../components/VirGoRefreshContainer.kt
  app/.../ui/<pantallas existentes incluidas>/<ViewModel y enlace mínimo de UI>
  app/src/test/.../refresh/ y pruebas de cada ViewModel incluido
  specs/044-tiempo-real/{spec,plan,task,check}.md
```

No crear un módulo Gradle nuevo. Confirmar grafo antes de elegir ubicación de la implementación: la interfaz no debe inducir `common → domain` si ya existe `domain → common`; vincular ambos desde `app` o ubicar implementación en `app/refresh` para evitar ciclos.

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

| Familia | Estado en base `5544faf` | Política propuesta |
|---|---|---|
| Chat/mensajes | No hay ViewModel remoto de esta familia | Retorno + periódico + gesto; bloqueado hasta integración |
| Cotizaciones | No hay ViewModel remoto de esta familia | Retorno + periódico + gesto; bloqueado hasta integración |
| Reservas | No hay ViewModel remoto de esta familia | Retorno + periódico + gesto; bloqueado hasta integración |
| Notificaciones/avisos | `ExploreViewModel` lee `GetNoticesUseCase` como parte del catálogo; no hay pantalla independiente de avisos | No tocar ese controlador de catálogo; integrar la pantalla remota cuando exista |
| Otras lecturas de servidor incluidas del MVP | Inventario pendiente de integración | Retorno y gesto si son listas; no periódico |
| Catálogo/búsqueda e IA | Excluidos aunque consuman servidor | Ningún cambio |
| Login, registro, recuperación y workspace local | Presentes | Sin sondeo ni reenvío de mutaciones; no convertir datos locales en remotos |

T4401 debe completar rutas, ViewModels, repositorios, métodos GET, sesión y listas por rol con evidencia del código integrado. No se presupone URL, JSON ni soporte de invalidación de caché. Si un repositorio devuelve caché vencida sin revalidación, acordar la corrección mínima fuera de archivos prohibidos antes de implementarla.

### 6.2 Ciclo de vida y concurrencia

1. La entrada de navegación activa provee su `LifecycleOwner`; no usar únicamente el de la Activity. La salida de composición cancela el efecto. Una entrada oculta que permaneciera STARTED se filtra además por ser el destino activo.
2. `ON_RESUME` envía una solicitud inmediata al ViewModel; si ya hay una lectura de la misma clave en curso, la reutiliza sin encolar otra. Si el efecto se instala cuando ya está RESUMED, entrega una sola solicitud inicial; evita duplicarla con la carga de `init`. Se centraliza la carga inicial, no se añaden dos rutas independientes.
3. `repeatOnLifecycle(STARTED)` inicia una única colección suspendida del trigger en el ViewModel, como hija del bloque cancelable, no un `launch` desacoplado en `viewModelScope`.
4. Al pausar, suspender también el trigger periódico hasta RESUMED; STARTED delimita el recolector pero no basta por sí solo para evitar polling tras `ON_PAUSE`. Al volver, `ON_RESUME` actualiza y el período empieza de cero. Al detener, eliminar la entrada o salir de composición, cancelar recolector y lecturas de refresco.
5. `RefreshCoordinator` usa `Mutex.tryLock` antes de lanzar la lectura, liberación en `finally` y clave/generación de identidad. Incluye primera carga, retorno, gesto y ticks. No mantener una cola ni usar `collectLatest` para cancelar trabajo cada 10 s.
6. Cada tick usa el mismo contrato de petición del ViewModel; una lectura pendiente hace que ese tick se descarte. No hay ticks de compensación al volver.
7. Cancelación se propaga (`CancellationException` no se convierte en error); tras cancelación/fallo se limpia `isRefreshing`. Error conserva contenido y permite nuevo intento.
8. Al cambiar sesión o clave (incluido otro recurso dentro de la misma cuenta), cancelar lectura anterior, incrementar generación y descartar resultados tardíos; la generación impide contaminación aun con un fake no cooperativo. También proteger la limpieza del indicador en `finally`: una operación antigua no puede apagar el indicador de la nueva.

La exclusión es por lectura lógica y ViewModel propietario. Evitar múltiples propietarios de una misma pantalla por recomposición; las peticiones distintas de una pantalla pueden formar una única operación de carga. No bloquear globalmente toda la app.

### 6.3 UI y seguridad

- `VirGoRefreshContainer` usa `PullToRefreshBox(isRefreshing, onRefresh)` y delega todo al ViewModel. Permite scroll/gesto con contenido vacío o error y acción accesible de actualizar con texto en recursos.
- Datos previos, filtros y borradores permanecen; usar `isRefreshing` separado del estado de primera carga cuando proceda.
- La UI solo conecta el efecto reutilizable y el contenedor; no crea temporizadores ni llamadas Retrofit.
- Hilt vincula `RefreshTrigger`; un fake emite señales en pruebas. El futuro push decide cuándo invalidar, pero no altera las pantallas ni elimina la actualización manual.
- Sin logs con mensajes, nombres, correos o tokens; red, sesión expirada y correlación ya existentes.

## 7. DevSecOps y CI/CD

| Gate | Herramienta | Cuándo |
|---|---|---|
| Estático y pruebas solicitados | `./gradlew ktlintCheck detekt lintDebug testDebugUnitTest` | Tras implementación y antes de PR |
| Compatibilidad Windows | `.\gradlew.bat ktlintCheck detekt lintDebug testDebugUnitTest` | Equivalente local desde `VirGo-Movil/` |
| Mutación | `./gradlew pitest` | Si aplica a clases JVM añadidas cubiertas por su configuración; documentar módulos y resultados |
| Secretos/dependencias/SAST | Gitleaks, dependency review, CodeQL existentes | PR; sin editar workflows |
| PR | `feat/044-tiempo-real → develop` | Tras aprobación, implementación y gates verdes; sin aprobar ni fusionar |
| Release / Play | No ejecutar | Fuera del encargo; no declarar módulo publicado/cerrado |

No borrar `local.properties`; si falta SDK en el worktree, usar variables de entorno del SDK sin copiar secretos. No iniciar backend/emulador. Costo: sin infraestructura nueva; carga de lecturas limitada a pantallas activas.

## 8. Estrategia de pruebas

| Nivel | Dónde | Qué cubre |
|---|---|---|
| Unitarias | Trigger, coordinador y cada ViewModel real incluido | `runTest`, scheduler compartido; `advanceTimeBy` + `runCurrent`; ticks 10/20/30 s; parada/reentrada; exclusión con `CompletableDeferred`; fallos/cancelación; cambio de cuenta; fake alternativo |
| Integración | Robolectric LifecycleRegistry y repositorios con MockWebServer | STARTED/RESUMED/PAUSED/STOPPED/DESTROYED, navegación y cancelación, número de peticiones HTTP, sin producción |
| UI | Compose Testing/Robolectric | Gesto y alternativa accesible; lista llena/vacía/error; indicador; recomposición no duplica recolectores |
| Seguridad | Fakes y pruebas de sesión | Sin lecturas protegidas tras logout, sin datos tardíos de A en B; no añadir logging sensible |
| Mutación | JVM con Pitest | Medir cobertura aplicable; justificar lo no compatible, no declarar aprobado sin ejecutar |
| Humo | Manual sobre APK publicado | Pendiente de autorización específica para emulador/dispositivo y release; no ejecutar en esta fase |

## 9. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| Base sin pantallas y `000` pendiente | P-01 bloquea código; no importar MVP ni cerrar base por inferencia |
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
