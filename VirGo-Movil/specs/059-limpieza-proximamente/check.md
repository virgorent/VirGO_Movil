# Verificación — 059 Quitar los «próximamente» y actualizar con cada aviso

| Campo | Valor |
|---|---|
| Módulo | `059-limpieza-proximamente` |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

## 1. Criterios de aceptación

| Criterio | Evidencia | Estado |
|---|---|---|
| CA-01 sin texto del plano en Montajes | — | ⏳ |
| CA-02 404 al cargar muestra error con «Reintentar» | — | ⏳ |
| CA-03 salón eliminado: «ya no está disponible» | — | ⏳ |
| CA-04 404 al guardar conserva lo escrito | — | ⏳ |
| CA-05 aviso desconocido abre Avisos | — | ⏳ |
| CA-06 el contador del Inicio sube al llegar el aviso | — | ⏳ |
| CA-07 release sin «pronto» ni textos de pago ficticio | — | ⏳ |

## 2. Calidad

- [ ] ktlint, detekt y lint en verde.
- [ ] Pruebas unitarias en verde.
- [ ] Prueba en emulador (T5910).

## 3. Notas de implementación

—

## 4. Memoria

- [ ] Entrada en `memoria.md`.
