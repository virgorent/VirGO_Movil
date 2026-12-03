package mx.virgo.app.workspace

/** Historial «a|b|c» del espacio de trabajo; no repite la misma pantalla seguida y guarda las últimas 50. */
internal fun pushDemoRoute(
    history: String,
    target: String,
): String {
    if (history.substringAfterLast("|") == target) return history
    return (history.split("|") + target).takeLast(DEMO_HISTORY_LIMIT).joinToString("|")
}

private const val DEMO_HISTORY_LIMIT = 50
