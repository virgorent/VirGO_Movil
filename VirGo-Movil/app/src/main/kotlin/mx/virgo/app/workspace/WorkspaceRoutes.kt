package mx.virgo.app.workspace

/** Primer tramo del `link` de un aviso (`/quotes/…`) → pantalla del rol; `null` si no hay una. */
private val NOTICE_LINKS: Map<DemoRole, Map<String, String>> =
    mapOf(
        DemoRole.CLIENT to
            mapOf(
                "quotes" to "quotes",
                "bookings" to "bookings",
                "conversations" to "messages",
                "events" to "event",
                "payments" to "payments",
            ),
        DemoRole.OWNER to
            mapOf(
                "quotes" to "ownerRequests",
                "bookings" to "ownerCalendar",
                "conversations" to "messages",
                "reviews" to "ownerReviews",
                "payments" to "ownerPayments",
            ),
        DemoRole.PROVIDER to
            mapOf(
                "quotes" to "providerRequests",
                "bookings" to "providerAgenda",
                "conversations" to "messages",
                "reviews" to "providerReviews",
            ),
    )

/** `055`: pantalla que abre un push; «Avisos» si el rol no tiene una para ese tipo. */
internal fun pushRoute(
    role: DemoRole,
    link: String,
): String = noticeRoute(role, link) ?: NOTICES_ROUTE

internal const val NOTICES_ROUTE = "notifications"

internal fun noticeRoute(
    role: DemoRole,
    link: String,
): String? {
    val section = link.removePrefix("/").substringBefore('/').substringBefore('?')
    return NOTICE_LINKS[role]?.get(section)?.takeIf { DemoDestinations.allows(role, it) }
}

/**
 * Pasos que viven dentro de otra pantalla conectada: navegar a ellos abre esa pantalla (nunca «Próximamente»)
 * y no se listan en «Más secciones».
 */
private val ROUTE_ALIASES: Map<DemoRole, Map<String, String>> =
    mapOf(
        DemoRole.CLIENT to
            mapOf(
                "venue" to "explore",
                "recommended" to "explore",
                "venueReviews" to "explore",
                "quoteNew" to "quotes",
                "quote" to "quotes",
                "booking" to "bookings",
                "payment" to "bookings",
                "receipt" to "bookings",
                "manageBooking" to "bookings",
                "review" to "bookings",
                "timeline" to "tasks",
                "reminders" to "tasks",
                "share" to "guests",
                "invitation" to "guests",
                // `062` RF-06: el detalle y la comparación se abren desde «Proveedores», no como secciones.
                "provider" to "providers",
                "compare" to "providers",
            ),
        DemoRole.OWNER to mapOf("venueEditor" to "ownerVenues", "ownerRequest" to "ownerRequests"),
        DemoRole.PROVIDER to mapOf("providerRequest" to "providerRequests"),
    )

internal fun resolveRoute(
    role: DemoRole,
    route: String,
): String = ROUTE_ALIASES[role]?.get(route) ?: route

internal fun isRouteAlias(
    role: DemoRole,
    route: String,
): Boolean = ROUTE_ALIASES[role]?.containsKey(route) == true
