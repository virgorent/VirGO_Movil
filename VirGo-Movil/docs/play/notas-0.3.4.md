# Notas de la versión 0.3.4 (7)

| Campo | Valor |
|---|---|
| Versión | `0.3.4`, `versionCode` 7 |
| Anterior | `0.3.3` (6), en revisión (#92); `0.3.1` (4) en Play |
| Incluye | Todo lo de la 0.3.3 más `062` (chat y perfil de proveedores) `063` (denunciar, bloquear, editar perfil y cambiar contraseña) y `064` (borrar evento y servicio de agenda; editar y borrar reseña) |
| Requiere backend | PR del backend `113` desplegado con `api-deploy` (rutas `/reports`, `/blocks`, `PATCH /users/me`, `/auth/password/change`) , #116 (cotizar a proveedores) y #123 (borrar evento y servicio; editar y borrar reseña) |
| Pista | La misma de la 0.3.1 (prueba cerrada) |
| Responsable en Play Console | Karasu (dueña de la cuenta). Los agentes no firman ni suben |

Si la 0.3.3 todavía no se subió a Play, se salta y se sube directo esta: el `versionCode` 7 es mayor y trae todo lo anterior.

## Orden

1. Backend: aprobar #116, el PR `113` (#117) y #123, `develop` → `release` → `main`, correr `api-deploy`.
2. App: aprobar este PR, el #92 (develop → release) y release → main; `movil-release` firma el AAB.
3. Karasu baja el AAB del release `v0.3.4`, lo sube a la prueba cerrada y pega las notas.
4. Actualizar *Seguridad de los datos* y el cuestionario de *Contenido generado por usuarios* (tabla del final).

## Texto para «Notas de la versión» (es-419, máximo 500 caracteres)

```text
Novedades de VirGo:
• Escríbele directo a un proveedor y pídele cotización.
• Proveedores: pausa tu perfil cuando no estés disponible.
• Denuncia mensajes, reseñas, salones o proveedores y bloquea a quien te moleste.
• Edita tu nombre y teléfono, y cambia tu contraseña desde Perfil.
• Borra eventos y servicios de tu agenda, y edita o borra tus reseñas.
• Notificaciones al momento y pantallas que se actualizan solas.
• Mejoras de diseño y mensajes más claros.
```

## Play Console: qué cambia respecto a 0.3.3

| Punto | Qué hacer |
|---|---|
| **Contenido generado por usuarios (UGC)** | Declarar que la app tiene chat, reseñas y fichas creadas por usuarios, **con denuncia dentro de la app** (botón «Denunciar» en chat, reseñas y detalles) y **bloqueo de usuarios** (botón «Bloquear» en el chat; lista en Perfil → Personas bloqueadas) |
| **Denuncias** | Se guardan en el servidor para revisión del equipo. Declarar en *Seguridad de los datos → Mensajes de la app u otro contenido generado por el usuario* que se recopila cuando la persona denuncia, finalidad «Seguridad y cumplimiento», no se comparte |
| **Editar perfil / contraseña** | Mismos datos que ya se declararon (nombre, teléfono). No cambia la declaración |
| Todo lo de la 0.3.3 | Ver [notas-0.3.3.md](notas-0.3.3.md) |
