# Notas de la versión 0.3.3 (6)

| Campo | Valor |
|---|---|
| Versión | `0.3.3`, `versionCode` 6 |
| Anterior | `0.3.2` (5), release `v0.3.2` en GitHub; `0.3.1` (4) en Play |
| Incluye | Todo lo de la 0.3.2 (#74 push, #75 pausar y eliminar salón, #76 sesión abierta, #79 revisión de fotos con ML Kit) más el #88 (`059`: sin «próximamente» y recarga con cada aviso) |
| Pista | La misma de la 0.3.1 (prueba cerrada) |
| Responsable en Play Console | Karasu (dueña de la cuenta). Los agentes no firman ni suben |

Si la 0.3.2 todavía no se subió a Play, se puede saltar y subir directo esta: el `versionCode` 6 es mayor y trae todo lo anterior.

## Pasos (solo Karasu)

1. Revisar y fusionar el #88 en `develop` (con `movil-ci` en verde).
2. `develop` → `release` y `release` → `main`, como en la 0.3.2. El workflow `movil-release` firma el AAB con los secretos `VIRGO_FIREBASE_*` y `SIGNING_*`, que ya existen.
3. Bajar el AAB del release `v0.3.3` y subirlo a la pista de prueba cerrada.
4. Pegar las notas de abajo.
5. Actualizar *Seguridad de los datos* (tabla del final).

## Texto para «Notas de la versión» (es-419, máximo 500 caracteres)

```text
Novedades de VirGo:
• Notificaciones: entérate al momento de cotizaciones, reservaciones y mensajes.
• Tus pantallas se actualizan solas al llegar un aviso.
• Dueños: pausa o elimina un salón cuando quieras.
• Revisamos tus fotos en el teléfono antes de subirlas.
• Tu sesión se mantiene abierta sin volver a escribir tu contraseña.
• Mensajes de error más claros y sin secciones a medias.
```

## Seguridad de los datos: qué cambia respecto a 0.3.1

| Punto | Qué hacer |
|---|---|
| **Notificaciones push** | La app registra en el backend el token de Firebase Cloud Messaging del teléfono. Declarar en *Datos recopilados → Identificadores de dispositivo u otros → ID del dispositivo*, finalidad «Funcionalidad de la app», obligatorio para recibir avisos, no se comparte. La app lo da de baja al cerrar sesión |
| **Revisión de fotos (ML Kit)** | Corre en el teléfono; no envía la foto a Google. No cambia la declaración |
| **Sesión abierta (refresh token)** | Se guarda cifrado en el teléfono. No cambia la declaración |
| **Pausar o eliminar salón** | Sin datos nuevos |
| **Permiso de notificaciones** | Android 13+ lo pide en la app. No requiere formulario aparte |
