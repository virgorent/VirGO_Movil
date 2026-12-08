# Spec — 052 Alta y edición de salón tipo Airbnb

| Campo | Valor |
|---|---|
| Módulo | `052-alta-salon-tipo-airbnb` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-04, «Apruebo 052») |
| Versión | 0.1.0 |
| Fecha | 2026-12-04 |
| Constitución | v1.2.0 |
| Rol | Propietario |
| Fuente | `POST/PATCH /api/v1/venues`, `POST /api/v1/uploads` y `/uploads/confirm` (existen). Sin cambios de backend. |
| Reemplaza | El asistente de 3 pasos de `022` y la parte de propietario de `051` (RF-01 a RF-06). |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Revisión de ccabrera-dev8 (2026-12-04) sobre el APK `0.3.0` con `051`:

1. Las zonas son una lista de chips fija que no se entiende («¿a qué se refiere?»).
2. Escribir la dirección es pesado; quiere escoger el lugar en un mapa.
3. Las fotos solo aparecen en el último paso, después de guardar, y en la práctica no logra agregarlas.
4. Al editar un salón los botones dicen lo mismo que al crearlo («Siguiente», «Publicar»); deberían decir «Actualizar» o «Guardar cambios».
5. El flujo «no está chido»: hay que hacerlo como Airbnb.

La zona es obligatoria en el backend y solo acepta 8 valores: Juriquilla, Centro, El Refugio, Santa Fe, Antea, Jurica, Corregidora y El Marqués. Las fotos se suben sin necesitar el salón (`POST /uploads` devuelve la URL) y se ligan con `PATCH` cuando el salón existe.

Objetivo: un alta de una pregunta por pantalla, con barra de progreso, mapa primero, fotos desde el principio y una edición por secciones con «Guardar cambios».

## 2. Requerimientos funcionales

### Alta (pantallas en orden)

| ID | Pantalla | Requerimiento |
|---|---|---|
| RF-01 | Flujo | Una pregunta por pantalla, barra de progreso arriba, «Atrás» (texto) a la izquierda y botón principal «Siguiente» a la derecha en una barra fija abajo. «Guardar y salir» arriba a la derecha aparece en cuanto el salón ya está guardado (el backend exige capacidad y precio para crearlo). |
| RF-02 | 1. Tipo de lugar | «¿Qué tipo de lugar es?»: tarjetas grandes con ícono (Salón, Jardín, Terraza, Hacienda, Rooftop, Salón de eventos). Se puede elegir más de una. |
| RF-03 | 2. Ubicación | «¿Dónde está tu salón?»: mapa a pantalla completa con pin fijo al centro, buscador flotante arriba («Busca la dirección») con sugerencias y botón «Usar mi ubicación». Al soltar el mapa se obtiene la dirección del punto (geocodificación inversa). |
| RF-04 | 3. Confirma la dirección | La dirección completa (calle, número, colonia y municipio) precargada del punto y editable en un solo campo, porque el backend guarda una sola línea. La **zona** se asigna sola a la más cercana de las 8 y se muestra como «Zona en VirGo: Juriquilla · Cambiar» con una explicación («Así te encuentran los clientes al filtrar»). |
| RF-05 | 4. Fotos | «Agrega fotos de tu salón»: desde el principio, sin guardar antes. Mínimo 1 recomendada, máximo `ImageUpload.MAX_PHOTOS`; la primera es la portada y se puede cambiar. Las fotos se suben al elegirlas y se ligan al salón al guardarlo. |
| RF-06 | 5. Lo básico | Capacidad y horas mínimas con contadores «− N +». |
| RF-07 | 6. Lo que ofrece | Amenidades como cuadrícula de tarjetas con ícono que se marcan; servicios como texto opcional. |
| RF-08 | 7. Nombre y descripción | Nombre, nombre corto y descripción con contador de caracteres. |
| RF-09 | 8. Precio | Precio grande editable y «por hora» / «por día». |
| RF-10 | 9. Revisa y publica | Vista previa como la tarjeta del catálogo (portada, nombre, zona, capacidad, precio) y «Publicar» / «Guardar borrador». |

### Edición

| ID | Requerimiento |
|---|---|
| RF-11 | Al editar se abre «Editar salón» con la lista de secciones (Fotos, Ubicación, Tipo, Lo básico, Lo que ofrece, Nombre y descripción, Precio), cada una con su valor actual. |
| RF-12 | Cada sección abre su pantalla con el botón **«Guardar cambios»**; al guardar regresa a la lista con aviso «Cambios guardados». No aparecen «Siguiente», «Publicar» ni «Paso N de M». |
| RF-13 | Si el salón es borrador, la lista muestra «Publicar»; si ya está publicado, no. |

### Errores

| ID | Requerimiento |
|---|---|
| RF-14 | Sin red o con error del servidor se avisa en la pantalla actual sin perder lo capturado; las fotos que fallaron muestran «Reintentar». |
| RF-15 | Sin Geocoder la ubicación se pone solo con el mapa y la dirección se escribe a mano. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | Diseño `042` (Poppins, colores vivos, tarjetas redondeadas). Aceptación visual exclusiva de ccabrera-dev8. |
| RNF-02 | Accesible: títulos como encabezado, tarjetas seleccionables con estado anunciado, contadores con descripción. |
| RNF-03 | Lo capturado sobrevive a rotación y a salir del asistente por la ruta de borrador. |
| RNF-04 | Sin llaves de mapas: Geocoder del sistema y MapLibre con OpenFreeMap (`051`). |

## 4. Fuera de alcance

- Zonas libres o nuevas zonas: requieren cambio en el backend (lista fija en `VenuesController`). Se deja como propuesta para el equipo.
- Disponibilidad y calendario (`024`).

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | El alta recorre las 9 pantallas con barra de progreso y botones fijos abajo. |
| CA-02 | Mover el mapa actualiza la dirección; elegir una sugerencia mueve el mapa. |
| CA-03 | La zona se asigna sola a la más cercana y se puede cambiar. |
| CA-04 | Se agregan fotos en la pantalla 4 sin haber guardado; al publicar quedan ligadas al salón. |
| CA-05 | Al editar aparecen secciones y «Guardar cambios»; nunca «Siguiente» ni «Publicar» en un salón publicado. |
| CA-06 | Errores de red no borran lo capturado. |
| CA-07 | Revisión visual en el teléfono de ccabrera-dev8. |
