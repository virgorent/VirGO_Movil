# Spec — 066 Verificación en dos pasos (MFA) en la app

| Campo | Valor |
|---|---|
| Módulo | `066-mfa-app` |
| Estado | Aprobado por ccabrera-dev8 en chat (2026-12-10, «Sí, apruébalo») |
| Versión | 0.1.0 |
| Fecha | 2026-12-10 |
| Constitución | v1.2.0 |
| Rol | Cualquier cuenta con sesión (cliente, dueño y proveedor) |
| Backend | Spec `113-auth-mfa-correo` del backend ([VirGO_Backend#126](https://github.com/virgorent/VirGO_Backend/pull/126)), todavía sin fusionar ni desplegar |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

La auditoría de seguridad del 2026-12-10 dio a la app 10/12 = 83.3 %; uno de los dos controles faltantes es **MFA** (OWASP A07 / Mobile M3). La meta del equipo es **90 %** en backend y móvil. El backend ya tiene la verificación en dos pasos por correo en el #126: es **opcional** (cada persona la activa) y manda un código de 6 dígitos que vence en 10 minutos.

Este spec agrega a la app:

1. El paso del código al iniciar sesión cuando la cuenta tiene MFA activo.
2. Activar y desactivar MFA desde Perfil.

Con esto la app sube a 11/12 = **91.7 %**. Costo cero: el correo sale por SES, que ya está en producción.

## 2. Requerimientos funcionales

### Inicio de sesión

| ID | Requerimiento |
|---|---|
| RF-01 | Si `POST /auth/login` responde `mfaRequired: true`, la app **no** guarda sesión y abre la pantalla «Verifica que eres tú», con el correo de la cuenta parcialmente oculto (por ejemplo `ce•••@gmail.com`) y un campo de 6 dígitos. |
| RF-02 | Al escribir los 6 dígitos, la app llama a `POST /auth/mfa/verify` con el `mfaToken` y el código. Con `200` guarda la sesión igual que un login normal y entra a la app. |
| RF-03 | Con `400` (código incorrecto) muestra «El código no es válido.» y deja intentar de nuevo. |
| RF-04 | Con `429` (cinco fallos) o `401` (reto vencido o desconocido), muestra el mensaje y regresa al login con el correo ya escrito. |
| RF-05 | «Reenviar código» llama a `POST /auth/mfa/resend`. Se deshabilita 60 s después de cada envío (cuenta regresiva visible). Con `429` usa `Retry-After` para la cuenta regresiva. |
| RF-06 | Si la respuesta del login no trae `mfaRequired` (backend sin el #126 desplegado), la app lo toma como `false` y el login funciona igual que hoy. |
| RF-07 | El `mfaToken` y el código solo viven en memoria: no se guardan en disco ni en logs, y se borran al salir de la pantalla. |

### Perfil

| ID | Requerimiento |
|---|---|
| RF-08 | En Perfil → Seguridad aparece «Verificación en dos pasos» con su estado (Activada o Desactivada), tomado de `mfaEnabled` en `GET /users/me`. |
| RF-09 | Si `GET /users/me` no trae `mfaEnabled` (backend sin el #126), la opción no se muestra. |
| RF-10 | **Activar:** `POST /users/me/mfa/enable` manda un código al correo; la app pide los 6 dígitos y llama a `POST /users/me/mfa/confirm`. Con `204` muestra «Verificación en dos pasos activada». Los errores `400` y `429` se muestran como en RF-03 y RF-04. |
| RF-11 | **Desactivar:** pide la contraseña actual y llama a `POST /users/me/mfa/disable`. Con `204` muestra «Verificación en dos pasos desactivada»; con `400` muestra «La contraseña no es correcta.». |
| RF-12 | Los textos explican que el código llega al correo de la cuenta y que se pedirá en cada inicio de sesión. |

### Accesibilidad

| ID | Requerimiento |
|---|---|
| RF-13 | El campo del código usa teclado numérico, admite pegar el código y autocompletado de código único (`autofill` de un solo uso), y tiene etiqueta para TalkBack. |

## 3. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | Una cuenta sin MFA inicia sesión igual que hoy. |
| CA-02 | Una cuenta con MFA ve la pantalla del código; con el código correcto entra, con uno incorrecto ve el error y puede reintentar. |
| CA-03 | Al quinto fallo o con el reto vencido, la app regresa al login con el aviso correspondiente. |
| CA-04 | «Reenviar código» respeta los 60 s y el `Retry-After`. |
| CA-05 | Desde Perfil se activa MFA con el código del correo y se desactiva con la contraseña. |
| CA-06 | Con el backend actual (sin el #126), el login y Perfil se ven y funcionan igual que en la 0.3.5. |
| CA-07 | El `mfaToken` y el código no aparecen en almacenamiento ni en logs (prueba unitaria sobre el almacén de sesión). |

## 4. Fuera de alcance

- MFA con app autenticadora (TOTP), SMS, llaves de seguridad o códigos de respaldo.
- Hacer MFA obligatorio para algún rol.
- Recordar el dispositivo para no pedir el código.
- Cambios en el backend: el contrato es el del #126 tal como está.

## 5. Dependencias y orden de salida

1. La app puede fusionarse **antes** que el backend gracias a RF-06 y RF-09: sin el #126 desplegado no cambia nada.
2. Para que cuente en la auditoría y llegue a usuarios: fusionar y desplegar el #126 (Karasu y Esaú) y publicar la app en la **0.3.6**.
3. La prueba de punta a punta (CA-02 a CA-05 contra el backend real) se hace cuando el #126 esté desplegado o con el backend local, con permiso de ccabrera-dev8.
