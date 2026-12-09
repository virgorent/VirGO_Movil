package mx.virgo.app.ui.beta

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.app.workspace.DemoDestinations
import mx.virgo.app.workspace.DemoRole
import mx.virgo.app.workspace.destinationIcon
import mx.virgo.app.workspace.isConnectedRoute
import mx.virgo.app.workspace.isRouteAlias
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.designsystem.theme.pageBackground

@StringRes
internal fun betaTitle(
    role: DemoRole,
    route: String,
): Int =
    when (route) {
        "payment" -> R.string.beta_payment
        "receipt" -> R.string.beta_receipt
        "booking" -> R.string.beta_booking
        "profile" -> R.string.beta_account
        else -> DemoDestinations.title(role, route)
    }

@Composable
internal fun BetaSectionsMenu(
    role: DemoRole,
    onNavigate: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(pageBackground())
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionsCard(role, listedRoutes(role), onNavigate)
    }
}

/**
 * 042: en Perfil, las secciones del rol que no están en la barra de abajo (antes, el botón «Secciones»).
 */
@Composable
internal fun ProfileSections(
    role: DemoRole,
    onNavigate: (String) -> Unit,
) {
    val routes = listedRoutes(role).filter { it !in role.tabs }
    if (routes.isEmpty()) return
    VirGoSection(kicker = stringResource(R.string.profile_more_sections)) {
        SectionsCard(role, routes, onNavigate)
    }
}

@Composable
private fun SectionsCard(
    role: DemoRole,
    routes: List<String>,
    onNavigate: (String) -> Unit,
) {
    VirGoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            routes.forEachIndexed { index, route ->
                VirGoRow(
                    title = stringResource(betaTitle(role, route)),
                    icon = destinationIcon(route),
                    tone = VirGoTone.VIOLET,
                    standalone = false,
                    onClick = { onNavigate(route) },
                )
                if (index < routes.lastIndex) VirGoRowDivider()
            }
        }
    }
}

/** Pantallas que solo se abren desde otra (un chat abre desde Mensajes), no desde la lista. */
private val HIDDEN_ROUTES = setOf("chat")

/**
 * `059`: solo se listan pantallas conectadas, sin pasos internos (alias); no hay secciones «Próximamente».
 */
internal fun listedRoutes(role: DemoRole): List<String> =
    DemoDestinations
        .forRole(role)
        .map { it.route }
        .filter { it !in HIDDEN_ROUTES && !isRouteAlias(role, it) && isConnectedRoute(role, it) }
