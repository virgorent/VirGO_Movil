# Spec — 051 Dirección real, distancia y «Cómo llegar»

| Campo | Valor |
|---|---|
| Módulo | `051-direccion-y-distancia` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-04, «apruebo 051 we dale») |
| Versión | 0.1.0 |
| Fecha | 2026-12-04 |
| Constitución | v1.2.0 |
| Rol | Propietario y cliente |
| Fuente | `POST/PATCH /api/v1/venues` con `address`, `zone` y `location` (existen); catálogo con `location` (existe). Sin cambios de backend. |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

Hoy la dirección del salón es texto libre, la zona sale de una lista fija y el punto del mapa solo se obtiene con el GPS si el propietario está en el salón (`048`). Al crear un salón, el asistente muestra «Las fotos se podrán agregar pronto» aunque las fotos ya existen (`048` solo las muestra al editar). El cliente solo ve distancias dentro de «Cerca de mí» (`043`).

Objetivo: que el propietario ponga una dirección real con su punto en el mapa, que el cliente vea a qué distancia está cada salón y que, sin dar su ubicación, pueda calcular desde otra dirección o abrir la ruta en Google Maps.

## 2. Requerimientos funcionales

### Propietario

| ID | Requerimiento |
|---|---|
| RF-01 | Al guardar un salón nuevo, el asistente pasa directo a «Ubicación y fotos» del salón recién creado. Se quita el aviso «Las fotos se podrán agregar pronto». |
| RF-02 | Al escribir la dirección (mínimo 5 caracteres, 600 ms sin teclear) la app muestra hasta 5 sugerencias del Geocoder del sistema, limitadas a México. |
| RF-03 | Al elegir una sugerencia se abre un mapa centrado en ella con un pin fijo al centro; el propietario mueve el mapa para afinar y toca «Confirmar ubicación». |
| RF-04 | Al confirmar se guarda `location` (`[lng, lat]`) y, si el Geocoder devuelve colonia o municipio que coincida con una zona del catálogo, se preselecciona la zona; si no coincide, el propietario la elige. |
| RF-05 | «Usar mi ubicación actual» (`048`) se conserva como atajo y abre el mismo mapa en ese punto. |
| RF-06 | Si el teléfono no tiene Geocoder o no hay red, se explica y el propietario puede ubicar el punto moviendo el mapa a mano. |

### Cliente

| ID | Requerimiento |
|---|---|
| RF-07 | Con ubicación del cliente, cada tarjeta del catálogo y el detalle del salón muestran «a ~N km» redondeado a 0.5 km (menos de 1 km: «a menos de 1 km»). Salones sin `location` no muestran distancia. |
| RF-08 | El catálogo permite ordenar por «Más cerca» cuando hay punto de partida. |
| RF-09 | «Calcular desde…» deja escribir una colonia o dirección; el punto se obtiene con el Geocoder y se usa como punto de partida. Se guarda solo en el teléfono y se puede borrar. |
| RF-10 | El detalle del salón tiene «Cómo llegar», que abre Google Maps (app o navegador) con la ruta a `location`; si el salón no tiene punto, usa su dirección escrita. No pide permisos a la app. |
| RF-11 | Sin ubicación ni punto de partida, la app funciona igual y no muestra distancias. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | 051 no envía al backend la ubicación del cliente ni su punto de partida: la distancia se calcula en el teléfono (Haversine). «Cerca de mí» (`043`) sigue mandando el punto aproximado para filtrar, sin cambios. |
| RNF-02 | Sin llaves de API ni servicios de pago: Geocoder de Android, mapas de OpenFreeMap (ya usados en `043`) y enlace público de Google Maps. |
| RNF-03 | Solo permiso de ubicación aproximada (`ACCESS_COARSE_LOCATION`), igual que `043`. |
| RNF-04 | Las búsquedas al Geocoder se hacen fuera del hilo principal y se cancelan al seguir escribiendo. |
| RNF-05 | Mapa, pin y botones con descripción para TalkBack; la dirección confirmada se anuncia. |
| RNF-06 | Diseño `042`. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Crear un salón lleva a «Ubicación y fotos» y no aparece el aviso de «pronto». |
| CA-02 | Escribir una dirección muestra sugerencias; elegir una y confirmar guarda `[lng, lat]`. |
| CA-03 | Zona preseleccionada cuando coincide; sin coincidencia queda para elegir. |
| CA-04 | Sin Geocoder o sin red: aviso y mapa manual. |
| CA-05 | Distancia calculada y redondeada; sin punto no se muestra. |
| CA-06 | Orden «Más cerca». |
| CA-07 | «Calcular desde…» guarda el punto solo en el teléfono y se puede borrar. |
| CA-08 | «Cómo llegar» arma el enlace con coordenadas o, sin ellas, con la dirección. |
| CA-09 | Lo nuevo de 051 no agrega peticiones con la ubicación del cliente. |
| CA-10 | Revisión en el teléfono de ccabrera-dev8. |

## 5. Fuera de alcance

- Autocompletado de Google Places o cualquier servicio con llave.
- Rutas, tiempos o tráfico dentro de la app (los da Google Maps).
- Filtrar en el backend por distancia.
- Cambiar el catálogo de zonas.
