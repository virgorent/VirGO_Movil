# Tareas — 059 Quitar los «próximamente» y actualizar con cada aviso

| Campo | Valor |
|---|---|
| Módulo | `059-limpieza-proximamente` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Verificación: [check.md](check.md) |

| ID | Tarea | Trazabilidad | Depende de | Estado |
|---|---|---|---|---|
| T5901 | 🧑 Aprobar el spec | — | — | ✅ 2026-12-08 |
| T5902 | Quitar el texto del plano de Montajes | RF-01, CA-01 | T5901 | ✅ 2026-12-08 |
| T5903 | 404 al cargar → error con «Reintentar» en favoritos, mensajes, avisos, reseñas, proveedores y pantallas del proveedor; borrar `ComingSoon` | RF-02, CA-02 | T5901 | ✅ 2026-12-08 |
| T5904 | Estado `GONE` para salón y proveedor que ya no existen (ficha, reseñas, perfil público) | RF-03, CA-03 | T5901 | ✅ 2026-12-08 |
| T5905 | 404 al guardar → error de guardado en finanzas, perfil y agenda del proveedor, fotos, contacto y pausar o eliminar salón | RF-04, CA-04 | T5901 | ✅ 2026-12-08 |
| T5906 | Borrar `BetaSectionScreen`, `BetaUnavailableScreen`, la etiqueta del catálogo y `WorkspaceScreen.SECTION`; ruta desconocida → Avisos | RF-05, CA-05 | T5901 | ✅ 2026-12-08 |
| T5907 | Mover `demo_client_strings.xml` a debug y borrar cadenas sin uso | RF-06, CA-07 | T5902–T5906 | ✅ 2026-12-08 |
| T5908 | `PushEvents` y recarga de Inicio, Solicitudes, Cotizaciones, Reservaciones, Mensajes y Avisos al llegar un aviso y al volver a primer plano | RF-07, RF-08, CA-06 | T5901 | ✅ 2026-12-08 |
| T5909 | Pruebas: 404 por pantalla, ruta desconocida, recarga con aviso y prueba de textos sin «pronto» | RNF-02, RNF-05 | T5902–T5908 | ✅ 2026-12-08 |
| T5910 | Prueba en emulador contra producción: Montajes, aviso con Inicio abierto y salón eliminado | CA-01, CA-03, CA-06 | T5909 | ⏳ |
