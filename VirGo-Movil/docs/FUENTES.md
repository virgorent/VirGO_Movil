# Fuentes empaquetadas

La aplicación usa **Poppins** en toda la interfaz (títulos, botones y cuerpo),
según el diseño del spec `042` aprobado por ccabrera-dev8 el 2026-12-02. Se
empaqueta sin descargas en tiempo de ejecución. Sustituye a Plus Jakarta Sans y
DM Sans, que se retiraron del APK.

## Origen y trazabilidad

- Repositorio: [google/fonts](https://github.com/google/fonts).
- Revisión fijada: `659809eda7ec80537c26fcc286990c183a71dab0` (rama `main`, 2026-12-02).
- Licencia: SIL Open Font License 1.1; copia y avisos en
  `core/designsystem/src/main/assets/licenses/fonts-ofl.txt`, incluidos en el APK.
- Los archivos se copiaron sin modificar; solo se renombraron al formato de
  recursos de Android.

| Recurso local | Ruta original en la revisión | SHA-256 |
|---|---|---|
| `res/font/poppins_regular.ttf` | `ofl/poppins/Poppins-Regular.ttf` | `7e65201e9b79159e2300267cc885e16c8dcef2424cdfa09a29bfb0980a94a7ba` |
| `res/font/poppins_medium.ttf` | `ofl/poppins/Poppins-Medium.ttf` | `90373e7d838d32468438fc3e152dca0bdb12edcab99ea639f158790b1ba1fd05` |
| `res/font/poppins_semibold.ttf` | `ofl/poppins/Poppins-SemiBold.ttf` | `d3bf1bdaf0550e83da9ac0b1d1d9fe6db086835a83aa28578e609a394b9a0286` |
| `res/font/poppins_bold.ttf` | `ofl/poppins/Poppins-Bold.ttf` | `983676516167748b74de6f4771fb384c664fd913acb8b471122ecacf5da5ea6c` |
| `res/font/poppins_extrabold.ttf` | `ofl/poppins/Poppins-ExtraBold.ttf` | `f2ab17c1a63a0ecc12c2461848fc8a469395e3cd2d641803e889c643d9f958e1` |

Los recursos locales pertenecen a `core/designsystem/src/main/`.
El archivo `OFL.txt` de la familia en la revisión indicada identifica origen y
licencia. No se copió `node_modules`, fotografías ni código del prototipo.
