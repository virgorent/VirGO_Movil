# Notas de la versión 0.3.1 (4)

| Campo | Valor |
|---|---|
| Versión | `0.3.1`, `versionCode` 4 |
| Anterior en Play | `0.3.0` (3); Karasu revisa su estado en Play Console |
| Incluye | #71 (rediseño 042 y specs 052–054) y #72 (versión y textos de error) |
| Pista | La misma de la 0.3.0 (prueba cerrada) |
| Responsable en Play Console | Karasu (dueña de la cuenta). Los agentes no firman ni suben |

## Antes de subir

1. **#72 fusionado** en `develop` y `movil-ci` en verde.
2. ✅ Backend en producción con el #98 (reseñas y `PATCH /bookings/{id}/status`) y el #99 (fotos de S3 al borrar la cuenta). Desplegado por Esaú; verificado el 2026-12-08: reseñas responden 200 y el PATCH pide sesión.
3. ✅ #72 fusionado (2026-12-08).
4. **Salones de prueba fuera de producción.** Hoy salen en el catálogo «Uttt», «Salón chingon y mamalon», «salon cerca» y «Salon Bonito». El revisor de Google los ve.
5. Cuenta `revisor.play@virgo.mx` vigente en *Detalles de acceso*.
6. AAB firmado (sección 5 de `PUBLICAR-PLAY.md`): `versionCode` 4 ya está en `app/build.gradle.kts`.

## Texto para «Notas de la versión» (es-419, máximo 500 caracteres)

```text
Novedades de VirGo:
• Nuevo diseño: más claro, con fotos grandes de cada salón.
• Asistente con IA renovado: respuestas con formato y fáciles de leer.
• El teclado ya no tapa lo que escribes.
• Dueños: confirma el anticipo o cancela una reservación desde tu calendario.
• Clientes: sigue paso a paso cómo va tu reservación.
• Reseñas de salones.
• Cualquier cuenta puede eliminarse desde Perfil.
```

## Ficha de la tienda

### Descripción breve (80 caracteres máximo)

```text
Encuentra, cotiza y reserva el salón para tu fiesta en Querétaro.
```

(65 caracteres.)

### Descripción completa

```text
VirGo te ayuda a encontrar el lugar ideal para tu fiesta en Querétaro: bodas, XV años, cumpleaños, bautizos y eventos de empresa.

PARA QUIEN ORGANIZA UNA FIESTA
• Explora salones y jardines con fotos, capacidad, zona y servicios.
• Busca salones cerca de ti o calcula la distancia desde cualquier punto.
• Pide una cotización o reserva tu fecha desde el celular.
• Sigue paso a paso tu reservación: solicitud, anticipo, confirmación y fecha apartada.
• Guarda tus favoritos y organiza tu evento: invitados y pendientes.
• Pregúntale al asistente con IA por ideas para tu evento.
• Escríbele directo al salón o al proveedor.

PARA DUEÑOS DE SALÓN
• Publica tu salón con fotos, ubicación, precio y servicios.
• Responde cotizaciones y mensajes.
• Administra tu calendario: aparta fechas, confirma anticipos y cancela reservaciones.
• Recibe reseñas de tus clientes y respóndelas.

PARA PROVEEDORES
• Publica tu perfil, tu galería y tus paquetes: catering, música, fotografía, decoración y mobiliario.

TU CUENTA, TUS DATOS
Puedes eliminar tu cuenta cuando quieras desde Perfil. VirGo solo pide tu ubicación aproximada y solo cuando la usas.
```

### Capturas

En `VirGo-Movil/apk-prueba/play-0.3.1/` (fuera del repo), 1280 × 2856, con la barra de estado limpia:

| Archivo | Pantalla |
|---|---|
| `01-bienvenida.png` | Bienvenida |
| `02-paso1.png` | Introducción 1 de 3 |
| `03-paso2.png` | Introducción 2 de 3 |
| `04-paso3.png` | Introducción 3 de 3 |
| `05-explorar.png` | Catálogo con «Salon El Frenillo» |
| `06-detalle.png` | Detalle de «Salon El Frenillo» |

Faltan pantallas con sesión iniciada (reservar, asistente, Mi Evento, calendario del dueño). Antes de capturar el detalle otra vez, conviene corregir en El Frenillo el «Mínimo 15 horas» y alargar su descripción.

## Seguridad de los datos: qué cambia respecto a 0.3.0

La tabla de la sección 8.2 de `PUBLICAR-PLAY.md` sigue vigente. Revisar estos puntos:

| Punto | Qué hacer |
|---|---|
| **Reseñas** | Ya son reales (#98 del backend). Entran en «Otro contenido generado por el usuario», que ya está marcado |
| **Asistente con IA (Gemini)** | La API gratuita de Gemini puede conservar el texto y usarlo para mejorar sus productos, así que para Play cuenta como **compartir**. **Decidido por Karasu (2026-12-08):** se declara en *Datos compartidos → Actividad en apps → Otro contenido generado por el usuario*, destinatario Google, finalidad «Funcionalidad de la app», uso opcional. Coincide con la sección 4 del aviso de privacidad. Lo marca Karasu en Play Console |
| **Eliminación de cuenta** | Abierta a todos los roles desde 0.3.1 (antes solo clientes). La URL de `eliminar-cuenta/` no cambia |
| **Fotos al borrar la cuenta** | Se borran del almacenamiento (#99 del backend, en producción) |
