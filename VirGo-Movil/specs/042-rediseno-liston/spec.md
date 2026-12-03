# Spec — 042 Rediseño «Listón»

| Campo | Valor |
|---|---|
| Módulo | `042-rediseno-liston` |
| Versión | 0.2.0 |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «Apruebo, empieza B1»); enmienda 0.2.0 aprobada el 2026-12-02 («dale candela y que quede igualito») |
| Fecha | 2026-12-02 |
| Constitución | v1.2.0 |
| Rol | Todos |
| Fuente | Dirección elegida por `ccabrera-dev8` (2026-12-02): ícono «Listón V», colores vivos, íconos actuales, animaciones y splash nuevo |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La app funciona, pero su identidad visual es plana: el ícono es una «V» sola, los íconos son los de Material por defecto y casi no hay movimiento. El rediseño `037` (noche con dorado, Phosphor, barra flotante) se **descartó** el 2026-12-01; este spec parte de cero con otra dirección.

Objetivo: que VirGo se sienta como una app de fiesta, viva y actual, sin perder legibilidad ni accesibilidad. Todo sale del nuevo ícono «Listón V»: dos trazos (lila y rosa) que forman la V y un destello amarillo.

## 2. Historias

| ID | Historia |
|---|---|
| HT-01 | Como **usuario**, quiero reconocer la app en mi celular por un ícono propio y moderno. |
| HT-02 | Como **usuario**, quiero que abrir la app se sienta como el inicio de una fiesta. |
| HT-03 | Como **cliente**, quiero que el catálogo y el detalle de un salón sean llamativos y fáciles de recorrer. |
| HT-04 | Como **usuario**, quiero que la app me confirme con claridad cuando algo salió bien (cotización enviada, fecha apartada). |
| HT-05 | Como **usuario con movimiento reducido**, quiero que las animaciones no me molesten. |

## 3. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | **Ícono «Listón V»:** adaptive icon (fondo índigo eléctrico, trazos lila `#8F7BFF` y rosa `#FF3D6E`, destello amarillo `#FFC531`), versión redonda y versión monocromática (íconos temáticos de Android 13+). |
| RF-02 | **Splash animado:** con la API `SplashScreen`, el trazo lila se dibuja, luego el rosa y aparece el destello girando (≤ 1 000 ms en total). Al terminar, la app entra con un desvanecimiento; en la primera apertura del día cae un confeti breve (≤ 800 ms). |
| RF-03 | **Paleta viva** en el tema de Material 3: índigo eléctrico `#3B2FE0` (principal), rosa fiesta `#FF3D6E` (acciones de fiesta: Cotizar, Reservar, favoritos), amarillo sol `#FFC531` (destellos, «Nuevo»), turquesa `#00B8A9` (éxito), lila vivo `#8F7BFF` (apoyo). Sin tonos pastel como color principal. |
| RF-04 | **Modo oscuro** con los mismos colores sobre índigo profundo (`#120D3D` aprox.), no negro con dorado. |
| RF-05 | **Íconos** Material Symbols Rounded: delineados en reposo y rellenos al estar seleccionados (barra inferior, favoritos). |
| RF-06 | **Tipografía:** Plus Jakarta Sans en títulos y botones; el cuerpo conserva una fuente legible del sistema o la misma familia. |
| RF-07 | **Inicio:** encabezado de color sólido con curva inferior, saludo, buscador y chips de categoría cada uno de un color. |
| RF-08 | **Tarjetas de salón:** esquinas de 20 dp, foto grande, corazón en círculo rosa, etiqueta «Nuevo» amarilla y botón «Cotizar» rosa. |
| RF-09 | **Barra inferior** de Material 3 con indicador en píldora índigo sólida que se desliza al cambiar de pestaña. |
| RF-10 | **Transición compartida** de la foto del salón del catálogo al detalle. |
| RF-11 | **Listas** que entran escalonadas y esqueleto con brillo mientras cargan. |
| RF-12 | **Favorito:** el corazón rebota y suelta chispitas al marcarlo. |
| RF-13 | **Botones** que se encogen un poco al presionarlos. |
| RF-14 | **Éxito:** al enviar una cotización o apartar fecha, una palomita turquesa se dibuja y sale confeti; textos como «¡Fecha apartada!». |
| RF-15 | **Movimiento reducido:** si el sistema lo pide (escala de animaciones en 0 o «quitar animaciones»), no hay confeti, rebotes ni escalonado; solo cambios directos. |
| RF-16 | Se aplica a **todas** las pantallas: visitante, cliente, propietario y proveedor, sin cambiar flujos, textos de negocio ni datos. |

## 4. Requerimientos no funcionales

| ID | Requerimiento |
|---|---|
| RNF-01 | **Accesibilidad:** contraste WCAG AA (4.5:1 texto normal, 3:1 texto grande e íconos). Sobre amarillo el texto va en café oscuro (`#3D2A00`); sobre índigo, rosa y turquesa, en blanco, verificando cada par. Las pruebas de contraste existentes siguen en verde. |
| RNF-02 | **Rendimiento:** animaciones a 60 fps en un equipo de gama media; el splash no retrasa el arranque más allá de lo que ya tarda en cargar la sesión. |
| RNF-03 | **Tamaño:** el APK no crece más de 1 MB (fuente con solo los pesos usados; íconos importados uno por uno, no la librería completa). |
| RNF-04 | **Compatibilidad:** `minSdk 26`. En Android 8–11 el splash usa el ícono fijo (la API de compatibilidad no anima allí). |
| RNF-05 | **Costo:** $0. Fuente con licencia OFL e íconos con licencia Apache 2.0. |
| RNF-06 | **Sin cambios de lógica:** ningún ViewModel, repositorio ni contrato de red cambia por este spec. |

## 5. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** el celular, **cuando** se instala la app, **entonces** se ve el ícono «Listón V» en lanzador redondo y cuadrado, y en monocromo con íconos temáticos. |
| CA-02 | **Dado** Android 12+, **cuando** se abre la app, **entonces** el splash dibuja los dos trazos y el destello en ≤ 1 s. |
| CA-03 | **Dado** cualquier pantalla, **cuando** se revisa el contraste de cada par texto/fondo nuevo, **entonces** cumple AA. |
| CA-04 | **Dado** «quitar animaciones» activo, **cuando** se recorren splash, favorito y éxito, **entonces** no hay confeti ni rebotes. |
| CA-05 | **Dado** el catálogo, **cuando** se abre un salón, **entonces** la foto pasa al detalle con transición compartida. |
| CA-06 | **Dado** una cotización enviada o una fecha apartada, **cuando** el servidor confirma, **entonces** se ve la palomita turquesa con confeti. |
| CA-07 | **Dado** el pipeline, **cuando** corre ktlint, detekt, lint, pruebas y Pitest, **entonces** todo pasa y el APK crece ≤ 1 MB. |
| CA-08 | **Dado** las capturas de cada bloque, **cuando** `ccabrera-dev8` las revisa, **entonces** da su aceptación visual explícita (nadie más puede darla). |

## 6. Seguridad y privacidad

| Amenaza | Control |
|---|---|
| Dependencias nuevas | Solo fuente (archivo) e íconos (vectores) dentro del repo; sin SDK ni red. Dependency review en el PR. |
| Datos en pantallas de éxito | Solo los datos que la pantalla ya mostraba (salón y fecha). |

## 7. Fuera de alcance

- Cambiar flujos, textos de negocio, navegación o datos.
- Ilustraciones o fotos nuevas de salones.
- Sonidos o vibraciones.
- Cualquier elemento del rediseño `037` descartado (paleta noche/dorado, Phosphor, barra flotante, mosaico).

## 8. Supuestos, dependencias y preguntas abiertas

**Supuestos**

- El #54 (MVP) se fusiona antes de empezar el código, o este trabajo se hace sobre su rama.

**Preguntas abiertas**

| # | Pregunta | Responsable |
|---|---|---|
| P-01 | ¿El confeti del splash sale en cada apertura o solo la primera del día? Se toma la propuesta (primera del día) mientras no se diga otra cosa. | `ccabrera-dev8` |
| P-02 | ¿Confirmamos el número `042` con Karasu (renumera un spec local)? | Karasu |

## 9. Enmienda 0.2.0 — diseño visual aprobado (2026-12-02)

Tras revisar B1–B3 en el emulador, ccabrera-dev8 rechazó el resultado y aprobó la
página de ejemplos «Propuestas VirGo» (versión 6) como referencia visual. Esta
enmienda reemplaza lo que contradiga a las secciones 3–7.

| # | Requerimiento |
|---|---|
| RF-20 | Tipografía **Poppins** en toda la app (sustituye a RF-06: Plus Jakarta Sans y DM Sans). |
| RF-21 | Botones en píldora con **degradado índigo → violeta**, sombra de color y rebote al presionar; el secundario es blanco con borde. «Reservar» usa el mismo morado (sustituye el rosa de RF-03). |
| RF-22 | **Íconos propios animados a color** en la barra inferior y en las píldoras de datos (sustituye «íconos actuales»). Respetan movimiento reducido (RF-15). |
| RF-23 | **Degradados solo en fondos** (encabezados y foto del detalle); las tarjetas son blancas. Paleta contenida: el morado manda, amarillo y rosa solo como detalle. |
| RF-24 | **Bienvenida** para visitantes nuevos: foto de fondo con degradado, logo, frase, «Crear cuenta», «Inicia sesión» y «Solo quiero ver salones». |
| RF-25 | **Recorrido rápido** de 3 pasos que solo aparece la primera vez y se puede saltar. |
| RF-26 | **Inicio del visitante curado**: encabezado con buscador, «Mejor calificado» (salón con más calificación) y accesos con foto; después la lista. Sin etiqueta «Beta». |
| RF-27 | **Login solo con correo y contraseña**: se retiran los botones de Google y Apple, que no tienen backend. |
| RF-28 | Sin textos que prometan algo que la app no garantiza (conteos, «favorito de…», «ideal para…»). |

El buscador y los accesos filtran solo con los datos que ya entrega `GET /api/v1/venues`
(nombre, zona, categorías); no se añaden endpoints. Las fotos de ejemplo de Unsplash
solo viven en los datos de prueba locales, nunca en el APK.
