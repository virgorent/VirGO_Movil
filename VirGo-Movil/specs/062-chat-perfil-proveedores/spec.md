# Spec — 062 Chat y perfil de proveedores

| Campo | Valor |
|---|---|
| Módulo | `062-chat-perfil-proveedores` |
| Estado | Aprobado por ccabrera-dev8 en chat (2026-12-09) |
| Versión | 0.1.0 |
| Fecha | 2026-12-09 |
| Constitución | v1.2.0 |
| Rol | Cliente y proveedor |
| Fuente | Prueba E2E con 0.3.2 en producción (2026-12-09) |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

En la prueba con la versión de Play, «Enviar mensaje» en el detalle de un proveedor solo abría «Mensajes» vacío; el proveedor veía «Nuevo mensaje» y textos de cliente en su bandeja; el formulario de cotizar decía «Mensaje para el salón»; la foto de portada salía repetida en la galería («1 de 2»); no había forma de pausar el perfil; «Detalle de solicitud» aparecía suelto en Perfil y la agenda proponía una fecha pasada.

Objetivo: que el flujo cliente ↔ proveedor funcione completo y sin textos de salón.

## 2. Requerimientos funcionales

| ID | Requerimiento |
|---|---|
| RF-01 | «Enviar mensaje» en el detalle del proveedor abre «Mensajes» con ese proveedor elegido y manda el primer mensaje con `target.type=provider`. |
| RF-02 | El proveedor es anfitrión: su bandeja no tiene «Nuevo mensaje», dice «Aquí verás los mensajes de los clientes que te escriban.» y los mensajes ajenos se leen como «Cliente:». El cliente ve «Proveedor:» en chats con proveedores. |
| RF-03 | Cotizar a un proveedor dice «Mensaje para el proveedor (opcional)». |
| RF-04 | Un perfil publicado ofrece «Pausar perfil» (`status=draft`); pausado se vuelve a publicar con «Publicar». |
| RF-05 | La galería del detalle no repite la portada. |
| RF-06 | «Detalle de solicitud» (proveedor) y «Detalle del proveedor» y «Comparar proveedores» (cliente) no aparecen sueltos en Perfil; son alias de su lista. |
| RF-07 | Una tarea nueva en la agenda propone hoy si el lunes de la semana ya pasó. |

## 3. Fuera de alcance

Favoritos de proveedores (el backend los acepta; requiere navegación nueva desde Favoritos). Queda para una versión posterior.

## 4. Criterios de aceptación

| ID | Criterio |
|---|---|
| CA-01 | **Dado** un cliente en el detalle de un proveedor, **cuando** toca «Enviar mensaje» y escribe, **entonces** se crea la conversación con `provider` y se abre. |
| CA-02 | **Dado** un proveedor con sesión, **cuando** abre Mensajes, **entonces** no ve «Nuevo mensaje» y no puede iniciar chats. |
| CA-03 | **Dado** un perfil publicado, **cuando** toca «Pausar perfil», **entonces** queda en borrador con el aviso «Pausado…». |
