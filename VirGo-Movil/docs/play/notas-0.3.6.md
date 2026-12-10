# Notas de la versión 0.3.6 (9)

| Campo | Valor |
|---|---|
| Versión | `0.3.6`, `versionCode` 9 |
| Anterior | `0.3.5` (8) |
| Incluye | Todo lo de la 0.3.5 más `066` (verificación en dos pasos por correo) y la detección de root (PR de Karasu, cuando se fusione) |
| Requiere backend | `113` (MFA) desplegado: `/auth/mfa/*` y `/users/me/mfa/*`. Sin él la app funciona igual que la 0.3.5 y no ofrece la opción |
| Pista | La misma de la 0.3.5 (prueba cerrada) |
| Responsable en Play Console | Karasu (dueña de la cuenta). Los agentes no firman ni suben |

## Orden

1. Backend: esquema en producción (Esaú) y `API Deploy` desde `main` sin `ENABLE_WAF`.
2. App: aprobar este PR, `develop` → `release` → `main`.
3. Correr `movil-release` con la versión `0.3.6`: firma el AAB y crea el release `v0.3.6`.
4. Karasu baja el AAB del release `v0.3.6`, lo sube a la prueba cerrada y pega las notas.

## Texto para «Notas de la versión» (es-419, máximo 500 caracteres)

```text
Novedades de VirGo:
• Protege tu cuenta con la verificación en dos pasos: actívala en Perfil → Seguridad y al entrar te pediremos un código que llega a tu correo.
```

## Play Console: qué cambia respecto a 0.3.5

| Punto | Qué hacer |
|---|---|
| **Seguridad de los datos** | Nada nuevo: el correo ya estaba declarado. El código de verificación no se guarda en el teléfono |
| **Permisos** | Sin permisos nuevos |
| Todo lo de la 0.3.5 | Ver [notas-0.3.5.md](notas-0.3.5.md) |
