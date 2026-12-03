# Spec — 043 Salones cercanos con mapa

| Campo | Valor |
|---|---|
| Módulo | `043-salones-cercanos` |
| Versión | 0.1.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «dale con todo») |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Visitante y cliente |
| Fuente | Contrato del backend `111-salones-cercanos` (PR virgorent/VirGO_Backend#73) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

El catálogo muestra los salones sin importar dónde está la persona. El backend ya acepta la ubicación (`lat`, `lng`, `radiusKm`), ordena del más cercano al más lejano y devuelve `distanceKm` y `location` de cada salón.

Objetivo: que la persona vea los salones cercanos en un mapa y en la lista, con la distancia, sin volver obligatorio el permiso de ubicación.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | La app pide solo la ubicación aproximada (`ACCESS_COARSE_LOCATION`) y solo cuando la persona toca «Cerca de mí»; nunca al abrir la app. |
| RF-02 | Con permiso, el catálogo llama `GET /api/v1/venues?lat=…&lng=…&radiusKm=…` y muestra los salones del más cercano al más lejano con su distancia («a 2.4 km»). |
| RF-03 | El radio por defecto es 10 km; la persona puede elegir 5, 10, 25 o 50 km. |
| RF-04 | La búsqueda cercana se combina con los filtros de zona y categoría que ya existen. |
| RF-05 | Un mapa de MapLibre con mosaicos de OpenFreeMap muestra un marcador por salón con `location` y un punto para la persona; tocar un marcador abre la tarjeta del salón y de ahí su detalle. |
| RF-06 | Si la persona niega el permiso, no hay ubicación disponible o falla la petición cercana, la app muestra la lista normal sin distancia y un aviso breve; nunca bloquea el catálogo. |
| RF-07 | Los salones sin `location` aparecen en la lista pero no en el mapa. |
| RF-08 | Un `400` del backend con errores por campo se trata como fallo de búsqueda cercana (RF-06), no como error del catálogo. |

## 3. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Privacidad:** la ubicación no se guarda en disco ni en registros; las coordenadas se redondean a 2 decimales (~1 km) antes de enviarse. |
| RNF-02 | **Costo:** $0. MapLibre (BSD-2) y OpenFreeMap no piden clave ni cuenta. Se muestra la atribución de OpenStreetMap que exige la licencia ODbL. |
| RNF-03 | **Seguridad de red:** los mosaicos van por HTTPS; no se relaja `network_security_config.xml` ni el pinning de la API (`040`). |
| RNF-04 | **Accesibilidad:** el mapa es complementario; todo lo del mapa está también en la lista, con descripción en los marcadores y áreas táctiles de 48 dp. |
| RNF-05 | **Tamaño:** el APK crece menos de 8 MB; se revisa con el APK de release. |

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** el permiso concedido, **cuando** la persona toca «Cerca de mí», **entonces** la petición lleva `lat`, `lng` (2 decimales) y `radiusKm=10`, y la lista sale ordenada con distancia. |
| CA-02 | **Dado** el permiso negado, **cuando** toca «Cerca de mí», **entonces** ve la lista normal sin distancia y el aviso, sin pantalla de error. |
| CA-03 | **Dado** un radio de 25 km y la categoría «Jardín», **cuando** busca, **entonces** la petición lleva ambos filtros. |
| CA-04 | **Dado** un `400` o un error de red en la búsqueda cercana, **cuando** responde, **entonces** cae a la lista normal (RF-06). |
| CA-05 | **Dado** un salón con `location` `[-100.38, 20.58]`, **cuando** se convierte, **entonces** la latitud es 20.58 y la longitud −100.38. |
| CA-06 | **Dado** salones con y sin `location`, **cuando** se pinta el mapa, **entonces** solo los que tienen coordenadas llevan marcador. |
| CA-07 | **Dado** el teléfono, **cuando** abre el mapa, **entonces** se ven los mosaicos, la atribución y los marcadores (prueba manual en emulador). |

## 5. Fuera de alcance

- Ubicación precisa (GPS fino), seguimiento en segundo plano y rutas.
- Mapa en la pantalla del propietario o del proveedor.
- Elegir la ubicación del salón en un mapa al registrarlo.

## 6. Preguntas abiertas

| ID | Pregunta | Para |
|---|---|---|
| PA-01 | ¿Puede venir `location` en `null` para salones sin coordenadas? La app lo tolera (RF-07). | Backend |
| PA-02 | ¿`distanceKm` viene redondeado o lo redondea la app a 1 decimal? | Backend |
