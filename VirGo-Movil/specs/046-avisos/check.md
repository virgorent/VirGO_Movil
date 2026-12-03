# Verificación — 046 Avisos

| Campo | Valor |
|---|---|
| Módulo | `046-avisos` |
| Estado | Aprobado por ccabrera-dev8 (2026-12-02, «tu termina, todo lo de la app») |
| Spec | [spec.md](spec.md) · Plan: [plan.md](plan.md) · Tareas: [task.md](task.md) |

| Criterio | Evidencia | Resultado |
|---|---|---|
| CA-01 | `NoticesTest.newestFirstAndUnreadCount` | ✅ |
| CA-02 | `openingMarksReadOnce`, `NoticesRepositoryImplTest.markReadPatchesNotice` | ✅ |
| CA-03 | `markAllReadCallsServerOnce`, `markAllReadPosts` | ✅ |
| CA-04 | `linksOpenTheRoleScreen` | ✅ |
| CA-05 | `missingEndpointIsUnavailable`, `networkErrorIsFailed` | ✅ |
| CA-06 | `kindAndRelativeLinkAreMapped` | ✅ |
| CA-07 | Emulador | ⏳ |

## Gates

- [x] ktlint, detekt, lint y pruebas unitarias en verde.
- [ ] Gitleaks en verde.
- [x] Aceptación visual de ccabrera-dev8 (2026-12-03, «Aceptado we») en su teléfono con el APK de #65 (`c934440`) contra producción.
