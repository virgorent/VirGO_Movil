# Plan — 042 Rediseño «Listón»

| Campo | Valor |
|---|---|
| Módulo | `042-rediseno-liston` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «Apruebo, empieza B1») |
| Spec | [spec.md](spec.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Decisiones

| ID | Decisión | Alternativas descartadas | Motivo |
|---|---|---|---|
| 042/ADR-01 | Ícono y splash como `VectorDrawable` / `AnimatedVectorDrawable` (`trimPathEnd` para dibujar los trazos) | Lottie | Sin dependencia nueva; la API `SplashScreen` acepta AVD nativo |
| 042/ADR-02 | Material Symbols Rounded importados como vectores, solo los que se usan | `material-icons-extended` completo; Phosphor | Estilo actual de Google, peso mínimo; Phosphor era del `037` descartado |
| 042/ADR-03 | Plus Jakarta Sans empaquetada en `res/font` (pesos 500 y 700) | Fuentes descargables de Google Play Services | Funciona sin red ni Play Services y se ve igual siempre |
| 042/ADR-04 | Colores como tokens en `core/designsystem` (`VirGoColors`) y `ColorScheme` de Material 3 | Colores sueltos por pantalla | Un solo lugar para claro y oscuro y para las pruebas de contraste |
| 042/ADR-05 | Confeti propio en `Canvas` de Compose (≤ 40 partículas, ≤ 800 ms) | Librería de confeti | Sin dependencia; se apaga con movimiento reducido |
| 042/ADR-06 | Transición compartida con `SharedTransitionLayout` de Compose | Animación manual | API oficial de Compose para la foto catálogo → detalle |
| 042/ADR-07 | `LocalReducedMotion` leído de `Settings.Global.ANIMATOR_DURATION_SCALE` | Ignorarlo | RF-15 y accesibilidad |

## 2. Bloques (cada uno con capturas para aceptación visual)

| Bloque | Contenido | Pantallas |
|---|---|---|
| B1 | Ícono, splash y tokens de color/tipografía | Lanzador, splash |
| B2 | Componentes: botones, chips, tarjetas, barra inferior, esqueleto, confeti, palomita | Catálogo de componentes en pruebas de captura |
| B3 | Visitante y cliente: inicio, catálogo, detalle con transición, favoritos | 001, 005, 006, 021 |
| B4 | Cotizar, reservar y éxito; Mi Evento | 007–010, 014–018 |
| B5 | Propietario y proveedor | 022–029 |
| B6 | Modo oscuro, movimiento reducido y barrido de contraste | Todas |

## 3. Archivos principales

| Archivo | Cambio |
|---|---|
| `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` | Listón V |
| `app/src/main/res/drawable/avd_virgo_splash.xml` | Splash animado |
| `app/src/main/res/values/themes.xml` | Fondo y duración del splash |
| `core/designsystem/.../theme/Color.kt`, `Theme.kt`, `Type.kt` | Paleta viva, modo oscuro, Plus Jakarta Sans |
| `core/designsystem/.../icons/VirGoIcons.kt` | Vectores Material Symbols Rounded |
| `core/designsystem/.../motion/` | Confeti, palomita, rebote, escala al presionar, movimiento reducido |
| Pantallas de `app/.../ui/**` | Solo apariencia (RNF-06) |

## 4. Pruebas

- Contraste: prueba unitaria que recorre cada par texto/fondo de los tokens (RNF-01).
- Movimiento reducido: pruebas de Compose que verifican que confeti y rebote no se dibujan.
- Capturas (Roborazzi o Paparazzi si ya está en el proyecto; si no, capturas manuales del emulador con permiso del usuario) para la aceptación visual por bloque.
- Tamaño del APK antes y después (CA-07).
