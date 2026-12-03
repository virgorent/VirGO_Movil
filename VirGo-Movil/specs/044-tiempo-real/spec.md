# Spec — 044 Tiempo real

| Campo | Valor |
|---|---|
| Módulo | `044-tiempo-real` |
| Versión | 0.1.0 |
| Estado | En revisión; sin implementación autorizada |
| Fecha | 2026-12-02 |
| Constitución | Global v1.0.0; móvil v1.1.1 vigente (v1.2.0 propuesta) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Los cambios hechos por otras personas deben aparecer sin abandonar y reabrir manualmente una pantalla. Esta capacidad transversal actualiza las lecturas existentes; no crea chat, reservas, cotizaciones ni avisos nuevos, ni promete entrega instantánea.

## 2. Historias

| ID | Historia |
|---|---|
| HU-01 | Como usuario de cualquier rol, quiero ver datos actualizados al volver a la app para no actuar sobre información antigua. |
| HU-02 | Como usuario, quiero ver mensajes, cotizaciones, reservas y avisos recientes mientras los consulto para seguir los cambios de otras personas. |
| HU-03 | Como usuario, quiero actualizar una lista mediante un gesto o una acción accesible para comprobar los últimos datos. |
| HT-01 | Como mantenedor, quiero sustituir el origen de los avisos de actualización sin rehacer las pantallas. |

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | Al entrar o volver a una pantalla visible con lecturas de servidor, solicitar una actualización conservando su cuenta, rol, identificador y filtros activos. Las exclusiones de §7 prevalecen. |
| RF-02 | En chat/mensajes, cotizaciones, reservas y notificaciones/avisos, solicitar una actualización cada 10 segundos de visibilidad continuada, además de la actualización inicial. |
| RF-03 | Detener la actualización periódica al ocultar la pantalla, navegar fuera o enviar la app a segundo plano; al volver, actualizar una vez y reiniciar el intervalo, sin recuperar ticks atrasados. |
| RF-04 | Todas las listas de servidor incluidas permiten deslizar para actualizar y una alternativa accesible. Funciona también sobre listas vacías y con error. |
| RF-05 | Una misma lectura lógica no tiene solicitudes simultáneas. Los disparos de entrada, retorno, temporizador y gesto se unifican; los recibidos durante una lectura se descartan, sin cola de refrescos. |
| RF-06 | Conservar datos visibles y selecciones durante el refresco y los fallos; mostrar fin de carga y error recuperable. Un fallo no desactiva los siguientes refrescos. |
| RF-07 | Poder sustituir la fuente periódica por una fuente de eventos futura sin cambiar el contrato de actualización de las pantallas. No implementar esa fuente futura aquí. |
| RF-08 | Al cerrar sesión, cambiar de cuenta o cambiar la identidad consultada, cancelar el trabajo anterior y evitar que una respuesta tardía sobrescriba el estado nuevo. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | Seguridad: reutilizar autorización y errores existentes, sin nuevos permisos, secretos ni registros de datos personales. Solo lecturas; no repetir mutaciones. |
| RNF-02 | Cadencia: en tiempo virtual sin peticiones lentas, no hay tick periódico antes de 10 s y se produce uno en 10, 20 y 30 s. Cero nuevos ticks con la pantalla oculta. No se garantiza latencia de red ni tiempo real estricto. |
| RNF-03 | Compatibilidad: Android 26+, tema y textos del sistema de diseño, indicadores accesibles y actualización manual alternativa al gesto. |
| RNF-04 | Costo: sin nuevos servicios, trabajos persistentes ni sondeo global. Medir peticiones por pantalla; hasta seis ticks por minuto visible, más entradas y gestos no solapados. |
| RNF-05 | Trazabilidad: evidencia por criterio y pantalla, sin declarar integración de pantallas que no existan en la base. |
| RNF-06 | La lógica de actualización es reutilizable y testeable con reloj virtual; las pantallas solo conectan estado, visibilidad y eventos. |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Dada una pantalla incluida, cuando entra o vuelve a primer plano, entonces inicia una sola lectura inmediata si no hay otra de la misma clave en curso; si existe, la reutiliza sin encolar otra, incluso si coinciden creación y retorno. |
| CA-02 | Dada cada familia periódica visible y una red rápida, cuando pasan 9,999 s no aparece otro pedido; al llegar a 10, 20 y 30 s aparece uno por intervalo. |
| CA-03 | Dada una pantalla periódica, cuando se oculta y avanza el tiempo 60 s, entonces no inicia consultas; al volver hace una inmediata y el siguiente tick llega 10 s después. |
| CA-04 | Dada una consulta suspendida más de 20 s, cuando coinciden gestos, retorno y ticks, entonces la concurrencia máxima es uno y no queda una cola al terminar. |
| CA-05 | Dada una lista normal, vacía o con error, cuando se usa el gesto o la acción accesible, entonces se actualiza y su indicador finaliza en éxito, error o cancelación. |
| CA-06 | Dados datos cargados, cuando falla un refresco, entonces siguen visibles y puede completarse el siguiente; no se borran filtros, selección ni borradores. |
| CA-07 | Dado un emisor de eventos falso en lugar del periódico, cuando emite una señal, entonces se actualiza por el mismo contrato sin cambiar la pantalla. |
| CA-08 | Dada una lectura en curso, cuando se cierra sesión, cambia de cuenta o cambia el recurso consultado dentro de la misma cuenta, entonces se cancela el trabajo anterior y su respuesta tardía no modifica datos ni indicador de carga de la nueva identidad/clave. |
| CA-09 | Dado el diff del módulo, cuando se revisa, entonces no modifica archivos excluidos, contratos remotos, workflows, secretos ni configuración de release. |
| CA-10 | Dada la matriz de pantallas aprobada, cuando se verifica la entrega, entonces todas las entradas incluidas tienen evidencia de retorno y, si son listas, actualización manual; las cuatro familias tienen pruebas periódicas por ViewModel real. |

## 6. Seguridad y privacidad

| Amenaza | Control |
|---|---|
| Fuga de datos de otra cuenta | Cancelación por identidad y descarte de resultados obsoletos. |
| Exceso de peticiones | Un único recolector por pantalla visible, intervalo de 10 s y exclusión de solicitudes en curso. |
| Sesión expirada | Reutilizar manejo de sesión, detener trabajo protegido al quedar sin sesión; no reintentar autenticación mediante sondeo. |
| Fuga de secretos | Sin tokens, correos, mensajes ni cuerpos en logs o evidencia. |

No hay campos de entrada nuevos ni cambios a sus límites.

## 7. Fuera de alcance

- WebSockets, SSE, servicios persistentes, push/FCM (spec 105), cambios del backend o nuevos endpoints.
- Crear pantallas de negocio faltantes, rediseñar, paginar o alterar sus mutaciones.
- Catálogo y búsqueda de salones, incluidos `BetaCatalogScreen`, `VenuesApi`, `VenueDtos` y sus controladores: no adaptar su carga ni su gesto en este módulo sin coordinación posterior.
- IA (`ui/studio`, `ui/assistant`, `AiDtos`, `ContractCall.kt`).
- `app/build.gradle.kts`, workflows, ruleset, secretos, despliegues y Play.
- Ejecutar backend o emulador sin permiso. Fusionar o aprobar PRs.

## 8. Supuestos, dependencias y preguntas abiertas

**Supuestos**

- «Todas las listas» significa listas con datos remotos, salvo exclusiones; no pantallas estáticas ni formularios.
- La pantalla del destino de navegación, no toda la Activity, determina la visibilidad.
- El sondeo es provisional y no garantiza recepción de cambios entre intervalos.

**Dependencias**

- Base solicitada: `origin/develop` = `5544faf`, verificada el 2026-12-02. No contiene los ViewModels de chat, cotizaciones, reservas y avisos del MVP; el workspace actual es local y no debe convertirse en una API ficticia.
- Art. II.2: la gobernanza de esta base aún registra `000` sin cierre. Se puede especificar; implementar requiere evidencia del cierre de `000`, entrega de URL y JSON probado de los endpoints consumidos y aprobación del módulo. Una aprobación ordinaria de `044` no dispensa ese artículo.
- Entrega de pantallas y contratos reales en `develop` por sus responsables; no traer otras ramas por cuenta propia.

**Preguntas abiertas**

| # | Pregunta | Responsable |
|---|---|---|
| P-01 | ¿Cuándo se integran las pantallas del MVP en `develop` y se entrega evidencia del cierre de `000` y de los contratos probados? Hasta entonces la implementación queda bloqueada. | Karasu / Cesar |
| P-02 | ¿Se aprueba excluir catálogo/búsqueda e IA también del retorno y gesto genéricos, para respetar el NO TOCAR? | Cesar |
| P-03 | ¿Se aprueba la matriz final de pantallas tras recibir el MVP, sin ampliar este alcance? | Cesar / arquitecto-movil |
