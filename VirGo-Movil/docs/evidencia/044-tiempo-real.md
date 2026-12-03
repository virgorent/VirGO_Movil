# Evidencia — 044 Tiempo real

Fecha: 2026-12-02. Rama: `feat/044-tiempo-real`. Base y destino: `feat/mvp-tres-roles` (`45b73a1`).

Implementación: commit `c6f9e28`. Entrega: [PR #61](https://github.com/virgorent/VirGO_Movil/pull/61), abierto sin aprobar ni fusionar. La documentación posterior no cambia el código verificado.

## E-01 · Gates locales

Desde `VirGo-Movil/`, Windows, launcher JDK 17 y daemon JDK 21 configurado por el repositorio; SDK mediante `ANDROID_HOME`, sin borrar ni crear `local.properties`:

```powershell
.\gradlew.bat ktlintCheck detekt lintDebug testDebugUnitTest --continue --console=plain
```

Resultado final: **BUILD SUCCESSFUL**, 2 min 41 s, 340 tareas (26 ejecutadas y 314 al día).
Se ejecutaron los cuatro gates sin filtros ni exclusiones de validación.
El formato previo se aplicó con un init script temporal fuera del repositorio; no altera la configuración de los gates ni se incorpora al PR.

Informes reproducibles, no versionados:

- `app/build/reports/detekt/`
- `app/build/reports/ktlint/`
- `app/build/reports/lint-results-debug.html`
- `app/build/reports/tests/testDebugUnitTest/`
- `core/*/build/reports/tests/testDebugUnitTest/`

XML de `app/build/test-results/testDebugUnitTest/` y `core/*/build/test-results/testDebugUnitTest/`: **97 suites, 644 pruebas descubiertas, 643 ejecutadas, 0 fallos, 0 errores, 1 omitida**.
La omitida es `mx.virgo.app.ui.beta.Beta035CaptureTest` (capturas preexistentes de 035), no una prueba nueva de 044.
Estos totales corresponden a las tareas Android solicitadas, no se atribuyen a tareas JVM o mutación no ejecutadas.

## E-02 · Pruebas de infraestructura y periodicidad

Rutas relativas a `app/src/test/kotlin/mx/virgo/app/`:

| Suite | Casos | Evidencia |
|---|---:|---|
| `refresh/RefreshControllerTest.kt` | 10 | Reloj virtual 10/20/30 s, parada/reentrada, primera observación tras cancelación inicial, exclusión sin cola, fake trigger, clave/cuenta/rol y protección de indicador |
| `refresh/RefreshLifecycleEffectTest.kt` | 1 | Lifecycle real simulado con Compose/Robolectric, pausa/reentrada, callback vigente y salida de composición |
| `ui/messages/PeriodicFamiliesRefreshTest.kt` | 10 | ViewModels reales de mensajes, cotizaciones, reservas, solicitudes y calendario; ticks y lecturas suspendidas |
| `ui/messages/MutationRefreshRaceTest.kt` | 4 | Lecturas anteriores a envío/respuesta no revierten mutaciones; conservar hilo vigente, borrador y continuidad de sondeo |

`core/designsystem/src/test/.../VirGoRefreshContainerTest.kt`: **3 casos** de gesto/acción accesible, estados vacíos/error e indicador.
La UI real conserva su scroll; no se añade un scroll anidado al contenedor.

## E-03 · Familias no periódicas y regresión de UI

- `ui/events/EventRefreshTest.kt`: 7 casos.
- `ui/finance/FinanceRefreshTest.kt`: 4 casos.
- `ui/providers/ProviderRefreshViewModelTest.kt`: 8 casos.
- `ui/ownerhome/OwnerHomeRefreshViewModelTest.kt`: 1 caso.
- Ampliaciones en `AccountProfileViewModelTest`, `FavoritesTest`, `OwnerToolsTest`, `OwnerVenuesViewModelTest`, `VenueDetailViewModelTest`, `QuoteRequestViewModelTest` y `BookingConfirmViewModelTest`: retorno/manual, conservación de estado y no repetición de mutaciones.
- Ampliaciones de UI en `MessagesTest`, `QuotesScreensTest`, `BookingsScreensTest`, `OwnerRequestsScreenTest` y `OwnerScreensTest`: datos existentes siguen visibles con error, incluidos hilo, detalle, comprobante y borradores.
- Inventario de rutas y repositorios: [plan §6.1](../../specs/044-tiempo-real/plan.md#61-inventario-y-contrato).
- La pantalla de solicitudes de proveedor reutiliza el sondeo de `OwnerRequests`; su helper de paquetes solo carga perfil al retorno, sin una segunda lectura de cotizaciones.

## E-04 · Revisión de alcance y seguridad

- Diff revisado contra `origin/feat/mvp-tres-roles`; sin cambios en catálogo/búsqueda de salones, IA, `app/build.gradle.kts`, workflows, reglas ni secretos.
- Sin modificaciones de API/DTO/repositorios; los contratos existentes y pruebas simuladas del MVP se reutilizan sin atribuirles disponibilidad de producción.
- `RefreshControllerTest` verifica cancelación por logout/cuenta/rol y rechazo de resultados obsoletos, incluidos cambios de recurso en una misma cuenta.
- `git diff --check`: sin errores.
- Revisión independiente de solo lectura: corregidos el retorno tras carga inicial cancelada y las dos carreras entre lecturas y mutaciones; segunda revisión sin nuevos hallazgos concretos en ese alcance.

## Límites y pendientes

- Avisos/notificaciones queda expresamente fuera hasta su pantalla en 041/105.
- No se ejecutaron backend, emulador, humo de producción ni publicación.
- No se modifican módulos JVM puros cubiertos por Pitest. La infraestructura nueva reside en `app`, fuera de su target configurado; no se afirma mutación verde.
- CI remoto, revisión humana y prueba manual de humo pendientes. No se declara release ni cierre del módulo.
