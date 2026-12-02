# AGENTS.md — virGO_APP

> Rector: `constitution.md` manda ante conflicto.
> Este archivo dice **cómo** trabajar. La constitución dice **qué** no se negocia.

## 1. Forma de trabajo

- **Metodología**: Spec-Driven Development (SDD).
- **Fase actual**: gobernanza global cerrada (`nv-00`, `nv-01` y `nv-02` cumplidos; pendiente operativo: aplicar el ruleset de `main`). `VirGo-API` está en fase de especificación; `VirGo-Movil` tiene su spec `000` aprobado e **implementado en curso** (38/40 tareas; T010–T013 cerradas y T014/T036 pendientes); los specs de pantallas `001`–`004` están implementados con PRs #17–#20 aprobados, pendientes de fusión (consulta 2026-11-21).
- **Principio**: `spec → plan → task → check`. No ejecutar tareas sin aprobación explícita.
- **DevSecOps**: ningún cambio se fusiona sin escaneo de secretos, revisión de dependencias y, cuando el proyecto ya tenga su workflow, análisis estático en verde.
- **Todo debe alinearse** a `constitution.md`.

## 2. Estructura obligatoria

| Componente | Ruta | Propósito |
|---|---|---|
| Constitución | `constitution.md` | Fuente de verdad global |
| Manual operativo | `AGENTS.md` | Cómo trabajar |
| Memoria global | `Memoria.md` | Bitácora de decisiones |
| Specs globales | `specs/nv-00/`, `specs/nv-01/`, `specs/nv-02/` | Fases de gobernanza (spec, plan, task, check) |
| Plantillas | `.specify/templates/` | Plantillas reutilizables por proyecto |
| Memoria reutilizable | `.specify/memory/` | Plantilla de bitácora; no duplica `Memoria.md` |
| Agentes globales | `.opencode/agents/` | Sub-agentes SDD |
| Skills globales | `.opencode/skills/` | Guías por fase/habilidad |
| CI/CD compartido | `.github/` | Workflows, Dependabot, ruleset y plantilla de PR |
| Documentación de apoyo | `docs/` | Notas y diagramas (README) |
| Scripts de apoyo | `scripts/` | Automatizaciones locales (README) |
| Móvil | `VirGo-Movil/` | Gobernanza y specs `NNN-…` propios |

## 3. Fases

Este repositorio es el **frontend**. El backend vive en [`virgorent/VirGO_Backend`](https://github.com/virgorent/VirGO_Backend). Los agentes pueden trabajar también en el backend y en los demás repositorios de VirGo, con rama propia y por PR, sin fusionar ni desplegar (ver «Coordinación con el Backend» en `VirGo-Movil/AGENTS.md`).


| Fase | Objetivo | Estado |
|---|---|---|
| **nv-00** | Constitución SDD y reglas globales | Cumplido (2026-11-04) |
| **nv-01** | Arquitectura base SDD | Cumplido (2026-11-04) |
| **nv-02** | Gobernanza global de proyectos | Cumplido con pendiente operativo (aplicar ruleset) |
| **VirGo-Movil** | App Android (specs `000`–`004`) | Implementación (`000` 38/40, T014 y T036 pendientes; `001-inicio-visitante` 5/5; `002-registro` 5/5; `003-iniciar-sesion` 4/4; `004-recuperar-contrasena` 4/5) |

## 4. Convenciones

- **Idioma**: documentación en español; código e identificadores en inglés; README raíz y de proyecto en inglés (los README internos de carpetas van en español).
- **Archivos**: Markdown bien formateado.
- **Specs globales**: `nv-XX` con `spec.md`, `plan.md`, `task.md` y `check.md`.
- **Specs de proyecto**: `NNN-…` con los mismos cuatro archivos; un spec es atómico.
- **Plantillas**: todo spec nuevo parte de `.specify/templates/`.
- **Alineación**: todos los archivos deben ser coherentes con `constitution.md`.
- **Sin duplicidad**: la bitácora canónica es `Memoria.md` (global) o `memoria.md` (proyecto).
- **Sin funcionalidad**: no crear código de negocio sin spec aprobado.

**Ramas (desde 2026-12-02):** flujo obligatorio `develop → release → main`.
- `develop` (predeterminada): integración diaria. Las ramas de trabajo (`feat/NNN-modulo`, `docs/…`, `fix/…`) entran por PR con una aprobación y CI en verde.
- `release`: candidata a liberar y QA. Solo acepta PRs desde `develop`; las correcciones de QA se hacen en `develop` y se vuelven a promover.
- `main`: producción. Solo acepta PRs desde `release`; desde aquí sale el release firmado (`movil-release.yml`) y GitHub Pages publica `docs/` (landing y políticas que usa Play Console).
- Rulesets en `.github/rulesets/{develop,release,main}-protection.json`: PR obligatorio, una aprobación, checks requeridos, sin force push ni borrado. `release` y `main` exigen además `branch-flow` (valida el origen del PR) y solo merge commit.

## 5. Sub-agentes

Usar los sub-agentes de `.opencode/agents/` para mantener la metodología SDD. Cada proyecto define además los suyos.

## 6. Skills

Skills en `.opencode/skills/` guían el trabajo por fase. Cada proyecto define además las suyas.

## 7. DevSecOps (gates obligatorios)

- **Secretos**: Gitleaks en cada PR y push a `main`; sin secretos en código, logs, errores ni historial.
- **Dependencias**: Dependabot semanal y `dependency-review` en PRs que cambien manifiestos; requiere Dependency graph habilitado. No fusionar con vulnerabilidades altas.
- **SAST y pruebas**: los workflows de cada proyecto (`api-*.yml`, `movil-*.yml`) ejecutan CodeQL/linters y pruebas; hasta que existan, el ruleset solo exige `gitleaks` y `dependency review`. Antes del primer PR de código se añaden esos checks al ruleset.
- **Mínimo privilegio**: workflows con `permissions` acotados; nube por OIDC, sin llaves de larga duración.
- **Rama protegida**: PR obligatorio, una revisión, checks requeridos, sin force push ni borrado.
- **Release**: artefactos firmados y verificables; credenciales solo en GitHub Secrets.
- **Plantilla de PR**: `.github/pull_request_template.md` incluye la checklist de seguridad.

## 8. Verificación

- [x] `constitution.md` versionada y vigente
- [x] `AGENTS.md` coherente con `constitution.md`
- [x] `Memoria.md` actualizado
- [x] `.opencode/agents/` con sub-agentes
- [x] `.opencode/skills/` con skills
- [x] `specs/nv-00/` con spec, plan, task y check
- [x] `specs/nv-01/` con spec, plan, task y check
- [x] `specs/nv-02/` con spec, plan, task y check (pendiente operativo: aplicar ruleset)
- [x] `.specify/templates/` con plantillas
- [x] `.specify/memory/` con plantilla de bitácora
- [x] `.github/` con baseline DevSecOps
- [ ] Constituciones de proyecto v1.1.0 aprobadas
- [ ] Specs `000` de cada proyecto aprobados
