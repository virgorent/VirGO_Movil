# Spec — 054 Asistente de IA: conversación limpia

| Campo | Valor |
|---|---|
| Módulo | `054-asistente-ia-conversacion` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-06, «La A ya», propuesta A de `apk-prueba/propuestas-ia/index.html`) |
| Versión | 0.1.0 |
| Fecha | 2026-12-06 |
| Constitución | v1.2.0 |
| Rol | Cliente |
| Fuente | Pantalla existente de `013`; mismo endpoint de IA. Sin cambios de backend. |
| Reemplaza | El diseño visual del asistente de `013` y el chat de `053` RF-05/RF-06 (se conservan su caja fija y su auto-scroll). |
| Plan | [plan.md](plan.md) · Tareas: [task.md](task.md) · Verificación: [check.md](check.md) |

## 1. Contexto y objetivo

ccabrera-dev8 (2026-12-06): «no me gusta la pantalla de la ia». De tres propuestas en HTML eligió la **A · Conversación limpia**: parece formulario, no tiene identidad, las respuestas son burbujas grises con «Generado por IA» repetido y la caja de texto es un campo de formulario.

Objetivo: que el asistente se vea como un chat de IA moderno con el estilo Airbnb de la app.

## 2. Requerimientos funcionales

- **RF-01 Primera vez.** Sin mensajes, la pantalla muestra un ícono de brillo en un cuadro con degradado índigo-lila, el título «¿En qué te ayudo?», el texto «Pregúntame lo que necesites para organizar tu evento.» y las 4 sugerencias como tarjetas en cuadrícula de 2 columnas, cada una con ícono. Tocar una la envía.
- **RF-02 Mensajes del usuario.** Burbuja índigo alineada a la derecha, esquina inferior derecha menos redondeada.
- **RF-03 Respuestas de la IA.** Sin burbuja, a todo lo ancho, con un avatar circular de brillo a la izquierda. Se respetan negritas (`**texto**`) y listas (`- ` o `* ` o `1. `) que mande la IA.
- **RF-04 Copiar.** Debajo de cada respuesta, un botón «Copiar respuesta» que la copia al portapapeles.
- **RF-05 Duda.** Si la respuesta viene marcada como dudosa, debajo sale «No estoy seguro; confírmalo con el salón o en Ayuda.» en texto pequeño.
- **RF-06 Escribiendo.** Mientras responde, el avatar con tres puntos animados (sin animación si el sistema pide reducir movimiento).
- **RF-07 Caja de texto.** Campo redondo de fondo gris claro con botón circular de enviar (índigo si se puede enviar, gris si no), fija abajo; debajo, una sola vez, «La IA puede equivocarse. Confírmalo con el salón.». Se quita la etiqueta «Generado por IA» de cada respuesta.
- **RF-08 Errores.** Los errores actuales (no disponible, límite diario, sin conexión con «Reintentar») se muestran igual, al final de la conversación.

## 3. Requerimientos no funcionales

- **RNF-01** TalkBack: cada respuesta se lee como «Asistente: …» y se anuncia al llegar; el avatar es decorativo; los botones miden 48 dp; todo cabe a 320 dp con letra al 200 %.
- **RNF-02** Se conservan caja fija abajo y auto-scroll de `053`.

## 4. Criterios de aceptación

- **CA-01** Sin mensajes se ven el título y las 4 tarjetas; tocar una envía la pregunta.
- **CA-02** Una respuesta con `**negritas**` y lista se muestra con formato y sin los asteriscos.
- **CA-03** «Copiar respuesta» copia el texto.
- **CA-04** La caja y el aviso único de IA están siempre visibles.
- **CA-05** Suite en verde y aceptación visual de ccabrera-dev8.
