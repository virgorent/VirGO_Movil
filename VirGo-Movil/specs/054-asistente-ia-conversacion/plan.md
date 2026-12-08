# Plan — 054

| Spec | [spec.md](spec.md) |
|---|---|

1. Reescribir `AssistantScreen.kt`: `EmptyState`, `UserBubble`, `AiMessage` (avatar + texto con formato + copiar + duda), `TypingDots`, `Composer`.
2. `ChatMarkdown.kt`: convierte negritas y listas en `AnnotatedString` (puro, con pruebas unitarias).
3. Textos nuevos en `ai_strings.xml`; las sugerencias siguen en `assistant_suggestions` con un ícono por posición.
4. Pruebas: `ChatMarkdownTest`, `AiScreensTest` (vacío, formato, copiar, accesibilidad) y capturas Robolectric para la aceptación visual.
