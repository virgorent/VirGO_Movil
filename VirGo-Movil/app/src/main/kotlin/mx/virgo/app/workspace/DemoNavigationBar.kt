package mx.virgo.app.workspace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoAnimatedIcon
import mx.virgo.core.designsystem.components.VirGoIconKind

@Composable
internal fun DemoBottomNavigation(
    role: DemoRole,
    route: String,
    onNavigate: (String) -> Unit,
    onIndex: (() -> Unit)?,
    systemInsets: Boolean = true,
    indexLabel: Int = R.string.demo_all_screens,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        val padding = if (systemInsets) Modifier.navigationBarsPadding() else Modifier
        Column(Modifier.fillMaxWidth().then(padding)) {
            if (LocalDensity.current.fontScale >= ADAPTIVE_NAV_SCALE) {
                DemoAdaptiveTabs(role, route, onNavigate)
            } else {
                NavigationBar(
                    windowInsets = WindowInsets(0),
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    role.tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab,
                            onClick = { onNavigate(tab) },
                            icon = { TabIcon(tab, selected = route == tab) },
                            label = { Text(stringResource(DemoDestinations.title(role, tab))) },
                            colors = prototypeNavColors(),
                        )
                    }
                }
            }
            if (onIndex != null) {
                TextButton(
                    onClick = onIndex,
                    modifier = Modifier.fillMaxWidth().heightIn(min = DemoMetrics.touchTarget),
                ) {
                    Text(stringResource(indexLabel))
                }
            }
        }
    }
}

@Composable
private fun DemoAdaptiveTabs(
    role: DemoRole,
    route: String,
    onNavigate: (String) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(
                    rememberScrollState(),
                ).padding(horizontal = DemoMetrics.rowSpacing),
        horizontalArrangement = Arrangement.spacedBy(DemoMetrics.compactSpacing),
    ) {
        role.tabs.forEach { tab ->
            FilterChip(
                selected = route == tab,
                onClick = { onNavigate(tab) },
                label = { Text(stringResource(DemoDestinations.title(role, tab))) },
                modifier = Modifier.heightIn(min = DemoMetrics.touchTarget),
            )
        }
    }
}

private fun demoTabIcon(route: String): ImageVector = destinationIcon(route)

/** 042 RF-22: ícono animado y a color en la pestaña activa; gris y quieto en las demás. */
@Composable
private fun TabIcon(
    tab: String,
    selected: Boolean,
) {
    val kind = animatedTabKind(tab)
    if (kind == null) {
        Icon(if (selected) selectedDestinationIcon(tab) else demoTabIcon(tab), contentDescription = null)
    } else {
        VirGoAnimatedIcon(
            kind = kind,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            animated = selected,
            colored = selected,
        )
    }
}

private fun animatedTabKind(tab: String): VirGoIconKind? =
    when (tab) {
        "explore" -> VirGoIconKind.EXPLORE
        "favorites" -> VirGoIconKind.HEART
        "studio" -> VirGoIconKind.SPARKLE
        "event", "ownerCalendar", "providerAgenda" -> VirGoIconKind.CALENDAR
        "profile", "providerProfile" -> VirGoIconKind.USER
        "ownerRequests", "providerRequests" -> VirGoIconKind.BELL
        "ownerHome", "providerHome" -> VirGoIconKind.PIN
        else -> null
    }

/** 042: ítem activo en índigo, sin píldora; inactivos en gris medio. */
@Composable
private fun prototypeNavColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

private const val ADAPTIVE_NAV_SCALE = 1.3f
