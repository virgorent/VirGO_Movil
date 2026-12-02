# Fuentes empaquetadas

La aplicación incluye Plus Jakarta Sans (títulos y botones, spec `042`) y DM Sans
(cuerpo y controles) sin
descargas en tiempo de ejecución. Los archivos variables originales no se
modificaron; sus pesos se seleccionan mediante el eje `wght`.

## Origen y trazabilidad

- Repositorio: [google/fonts](https://github.com/google/fonts).
- Revisión fijada: `0f3edfe222bdb0b49ce0c631d677a83542ad6d5a`.
- Fecha de incorporación: 2026-11-20 (DM Sans). Plus Jakarta Sans se tomó de
  `main` el 2026-12-01 (revisión `38f49ace70adb7c6cfa5953562eba3fd59a01cb7`) y
  sustituyó a Manrope.
- Licencia: SIL Open Font License 1.1; copia y avisos en
  `core/designsystem/src/main/assets/licenses/fonts-ofl.txt`, incluidos en el APK.

| Recurso local | Ruta original en la revisión | SHA-256 |
|---|---|---|
| `res/font/plus_jakarta_sans_variable.ttf` | `ofl/plusjakartasans/PlusJakartaSans[wght].ttf` | `89b3fb38aa0d275d7a731d0d817a4f1622b316b4d7fbdedcf02ee9099ff68bc8` |
| `res/font/dm_sans_variable.ttf` | `ofl/dmsans/DMSans[opsz,wght].ttf` | `8cd08d97e89c24d0aa92edd2f0f4c8ee6195eee9b7c9f154865a58b02f0c1c0d` |

Los recursos locales pertenecen a `core/designsystem/src/main/`.
Los archivos `METADATA.pb` y `OFL.txt` de cada familia en la revisión indicada
identifican origen y licencia. No se copió `node_modules`, fotografías ni código
del prototipo; sus derechos se revisan por separado.
