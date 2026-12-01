# AGENTS.md — VirGo Móvil (Android)

Guía base para los agentes de IA y las personas que trabajan en este proyecto (carpeta `VirGo-Movil/` del repositorio [`virgorent/VirGO_Movil`](https://github.com/virgorent/VirGO_Movil)). Sigue lo que dice [`constitution.md`](constitution.md); si algo aquí lo contradice, gana la constitución.

## Contexto del proyecto

- **Qué es:** la app Android de VirGo para organizar eventos y conectar con salones y proveedores.
- **Stack:** Kotlin, Jetpack Compose (Material 3), MVVM/UDF, Hilt, Retrofit + OkHttp + kotlinx.serialization, DataStore, Gradle con *version catalog* y GitHub Actions.
- **Backend:** `VirGo-API` (.NET 10 en AWS). Su contrato está en el Art. IV.
- **Diseño de referencia:** la maqueta funcional de VirGo y el archivo de Figma «Pantallas VirGo».
- **Estado actual:** `000-arquitectura-base` aprobado el 2026-11-05 y en curso (38/40 tareas hechas; T010–T013 cerradas el 2026-11-20 con pruebas y previews, T014 y T036 pendientes); el proyecto Gradle y el código de la app (`app/`, `core/`) ya existen. La reparación de tareas aprobadas de base no habilita nuevos módulos antes del cierre de `000`. Los specs de pantallas `001`–`004` están aprobados (aprobación retroactiva el 2026-11-12) e **implementados con PRs aprobados pendientes de fusión** (`001` #18 5/5, `002` #17 5/5, `003` #20 4/4, `004` #19 4/5; consulta 2026-11-21): `001-inicio-visitante` completo (catálogo conectado a `GET /api/v1/venues`), `002-registro` completo (5/5, con el registro conectado a la API de producción: 201 y 409 humados), `003-iniciar-sesion` completo (humo contra producción) y `004-recuperar-contrasena` 4/5 (T405 bloqueada por el backend); los demás (`005-…`) se crean uno por pantalla o flujo, al vuelo, cuando el backend entregue la URL y el JSON de sus endpoints.

## Estructura del proyecto

La estructura objetivo la define el plan de la arquitectura base:

```text
VirGo-Movil/
├── README.md                  # Portada en inglés (Art. XII.1)
├── .gitignore                 # Exclusiones DevSecOps (Art. V.8)
├── .editorconfig              # Estilo de código y ktlint (T003)
├── constitution.md
├── AGENTS.md
├── memoria.md
├── opencode.json              # Servidores MCP permitidos
├── .opencode/
│   ├── agents/
│   └── skills/
├── specs/000-arquitectura-base/{spec.md, plan.md, task.md, check.md}
├── build.gradle.kts           # Plugins raíz (T005)
├── settings.gradle.kts        # Repositorios y nombre del proyecto (T005)
├── gradle.properties          # JVM, AndroidX y caché (T005)
├── gradlew / gradlew.bat      # Wrapper de Gradle 9.8.2 (T005)
├── gradle/
│   ├── libs.versions.toml     # Versiones centralizadas (T005)
│   └── wrapper/               # Jar y propiedades del wrapper (T005)
├── app/                       # Aplicación, navegación y tema raíz
├── core/                      # designsystem, network, data, datastore, common, testing
└── (sin .github aquí)         # GitHub solo lee `.github/` de la raíz del repositorio
```

En la raíz del repositorio están `.github/` (`movil-ci.yml`, `movil-codeql.yml`, `movil-release.yml`, `security.yml`, `dependabot.yml`, `rulesets/main-protection.json` y la plantilla de PR) y la gobernanza global. Todos los comandos de abajo se ejecutan dentro de `VirGo-Movil/`.

## Comandos

Ya funciona el esqueleto de Gradle:

```bash
./gradlew help                        # Verifica el wrapper y la configuración raíz (T005)
```

Estos comandos ya están en verde (pipeline completo de `task.md`):

```powershell
./gradlew ktlintCheck detekt lint     # Análisis estático
./gradlew testDebugUnitTest           # Unitarias, integración (MockWebServer), UI y seguridad (Robolectric)
./gradlew pitest                      # Pruebas de mutación en :core:domain y :core:common
./gradlew assembleDebug               # APK de desarrollo
./gradlew assembleRelease             # APK de release (requiere keystore)
```

Orden del pipeline de CI: `ktlint → detekt → lint → pruebas → pitest → assembleDebug`, en paralelo con `Gitleaks`, `dependency review` y `CodeQL`. El release es **manual** con *Run workflow* en `movil-release.yml`.

## Flujo de trabajo SDD (obligatorio)

1. **Spec:** `arquitecto-movil` lo redacta y una persona lo aprueba.
2. **Plan:** `arquitecto-movil` lo redacta con el «Constitution Check» y una persona lo aprueba.
3. **Tareas:** se generan en `task.md` con un ID con el número del módulo (`T001` en `000`, `T101` en `001`…), dependencias, el responsable y la verificación.
4. **Check:** se crea `check.md` con la evidencia que hará falta para cada CA, cada tipo de prueba, el PR, el release y la memoria.
5. **Implementación:** una tarea a la vez, en orden, en la rama `feat/NNN-modulo`. Si el CI falla, se corrige en la misma rama y sobre el mismo spec.
6. **Release:** una persona lo lanza con *Run workflow*; la prueba de humo del APK debe pasar.
7. **Cierre y aprendizaje:** `qa-movil` completa el `check.md`, el spec pasa a *Publicado*/*Cerrado* y se registra en `memoria.md` lo aprendido y las mejoras para la constitución, este archivo, las skills y los subagentes.

Un spec es **atómico**: una pantalla o un flujo corto (Art. I.5). Antes de especificar una pantalla, léela con el MCP `figma`.

Usa la skill [`sdd-flujo`](.opencode/skills/sdd-flujo/SKILL.md).

## Subagentes

Están definidos en `.opencode/agents/`.

| Subagente | Archivo | Responsabilidad | No puede |
|---|---|---|---|
| `arquitecto-movil` | [arquitecto-movil.md](.opencode/agents/arquitecto-movil.md) | Specs y planes, módulos de Gradle, capas, contrato con la API y alineación con la constitución | Escribir código de producción |
| `dev-android` | [dev-android.md](.opencode/agents/dev-android.md) | Implementar las tareas en Kotlin y Compose siguiendo el plan | Cambiar el spec o el plan sin aprobación |
| `ui-designsystem` | [ui-designsystem.md](.opencode/agents/ui-designsystem.md) | Tema, tokens y componentes del sistema de diseño fieles a la maqueta y accesibles | Crear pantallas del negocio en el módulo base |
| `qa-movil` | [qa-movil.md](.opencode/agents/qa-movil.md) | Pruebas unitarias y de UI, y verificación de criterios con evidencia | Marcar tareas como hechas sin evidencia |
| `seguridad-ci` | [seguridad-ci.md](.opencode/agents/seguridad-ci.md) | Seguridad de la app (red, tokens, R8, secretos) y workflows de CI/CD | Publicar releases sin confirmación |

**Reglas comunes a todos los subagentes:**

- Lee `constitution.md`, el spec, el plan y el `task.md` antes de actuar.
- Trabaja solo en las tareas que te asigna el `task.md`.
- Antes de cambiar un archivo, revisa su contenido actual.
- No publiques releases, no cambies secretos y no hagas `push --force` sin confirmación humana.
- Al terminar, deja evidencia y registra en `memoria.md` con [`registrar-memoria`](.opencode/skills/registrar-memoria/SKILL.md).

## Skills

### Internas, en `.opencode/skills/`

| Skill | Cuándo se usa |
|---|---|
| [`sdd-flujo`](.opencode/skills/sdd-flujo/SKILL.md) | Crear o revisar `spec.md`, `plan.md` y `task.md` |
| [`registrar-memoria`](.opencode/skills/registrar-memoria/SKILL.md) | Agregar una entrada a `memoria.md` |
| [`verificar-constitucion`](.opencode/skills/verificar-constitucion/SKILL.md) | Revisar la alineación con la constitución |
| [`compilar-publicar-apk`](.opencode/skills/compilar-publicar-apk/SKILL.md) | Compilar, firmar y publicar el APK y el AAB en GitHub Releases y subir el AAB a Google Play |

### Externas: lista filtrada

Solo se usan las skills externas de esta lista (Art. XI). Cualquier otra se evalúa y se agrega aquí antes de usarse.

| Skill externa | Estado | Motivo |
|---|---|---|
| `figma:figma-design-to-code` y `figma:figma-use` (solo lectura) | ✅ Permitida | Tomar medidas, tokens y estructura de «Pantallas VirGo» para el sistema de diseño (Art. VII) |
| `code-review` / `security-review` | ✅ Permitida | Revisión de PRs (Art. V y VI) |
| `simplify` | ✅ Permitida | Limpieza de código ya funcional |
| `figma:figma-swiftui` | ⛔ No aplica | La app es Android, no iOS |
| `figma:figma-generate-*` (escritura en Figma) | ⛔ No aplica | El móvil consume el diseño, no lo produce |
| Skills de nube o despliegue de servidores | ⛔ No aplica | La infraestructura vive en `VirGo-API` |

## Servidores MCP

Se configuran en [`opencode.json`](opencode.json) y se instalan **antes** de codificar la pantalla que los necesita (Art. XI.6). Los tokens se leen de variables de entorno; nunca se escriben en el archivo.

| MCP | Estado | Para qué | Credencial | Quién lo usa |
|---|---|---|---|---|
| `figma` (servidor remoto oficial) | ➖ No aplica por ahora (T037): responde `HTTP 405` | Leer el *canvas* de «Pantallas VirGo»: medidas, tokens y estructura de cada pantalla al especificarla. Mientras tanto la fuente es la maqueta funcional + `Checklist VirGo.md` con revisión por captura, y el sistema de diseño vive en `:core:designsystem` | Inicio de sesión de Figma (OAuth) | `arquitecto-movil`, `ui-designsystem`, `dev-android` |
| `github` (servidor remoto oficial) | ➖ No aplica (T037): se sustituye por `gh` CLI | Leer PRs, checks y ejecuciones del release (mismo alcance con `gh pr list`, `gh pr checks`, `gh run list`) | `GITHUB_MCP_PAT`: token de grano fino solo de este repositorio | Todos |
| Canva MCP | 🔍 En evaluación | Solo si el equipo diseña material en Canva; la maqueta oficial está en Figma | — | — |
| MCP de emulador o dispositivo (`mobile-mcp`) | 🔍 En evaluación | Automatizar la prueba de humo del APK en el emulador | — | `qa-movil` |
| Escritura en Figma (`use_figma`, `generate_figma_design`) | ⛔ No aplica | El móvil consume el diseño, no lo produce | — | — |

Un MCP nuevo se evalúa (necesidad real, mantenedor, permisos que pide) y se agrega a esta tabla antes de usarse.

## Convenciones

- **Código** en inglés y **textos y documentación** en español (Art. XII).
- **Paquete base:** `mx.virgo.app`; los módulos usan `mx.virgo.core.<nombre>`.
- **Commits:** `tipo(TNNN): descripción`. **Ramas:** se trabaja en `feat/NNN-modulo` o `fix/…` desde `main` y se integra por PR (1 revisión y checks en verde).
- **Estado de pantalla:** `data class XxxUiState` inmutable; un solo `StateFlow` por ViewModel.
- **Errores:** los Problem Details de la API se convierten en `AppError` y se muestran con textos de `strings.xml`.

## Coordinación con el Backend

- `API_BASE_URL` de *release* = la URL HTTPS que publica el workflow de despliegue de `VirGo-API` (tarea T210 del backend).
- Cada pantalla que consume un endpoint usa el **JSON probado** que entrega el backend (sección «Contrato» del `plan.md` del endpoint). Por ejemplo, login y logout: `VirGo-API/specs/003-auth-login` y `004-auth-logout`.
- Cualquier cambio de contrato se registra en `memoria.md` de **ambos** proyectos.
- **Trabajo en otros repositorios (autorizado por Karasu (líder) y ccabrera-dev8 el 2026-11-26):** los agentes pueden leer, modificar y probar el código de [`virgorent/VirGO_Backend`](https://github.com/virgorent/VirGO_Backend) y de los demás repositorios de VirGo cuando eso desbloquee la app. Siempre en una **rama propia**, con la suite completa de pruebas de ese repositorio en verde y por **PR** hacia la rama de quien lo mantiene, explicando el motivo y la evidencia.
- **Sigue prohibido en otros repositorios:** aprobar o fusionar PRs ajenos, desplegar, cambiar secretos, tocar workflows o el ruleset de `main`, y hacer push a ramas de otras personas. Cada PR abierto se avisa a Karasu (líder) y ccabrera-dev8 y se registra en `memoria.md`.
