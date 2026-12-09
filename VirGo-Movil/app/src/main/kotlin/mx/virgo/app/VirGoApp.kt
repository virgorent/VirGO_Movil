package mx.virgo.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import mx.virgo.app.dev.DevMenu
import mx.virgo.app.navigation.VirGoNavHost
import mx.virgo.app.push.NotificationPermissionRequest
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionViewModel
import mx.virgo.app.ui.safety.LocalSafetyActions
import mx.virgo.app.ui.safety.ReportBlockActions
import mx.virgo.core.designsystem.components.LocalVirGoTopBar
import mx.virgo.core.designsystem.components.VirGoTopBarState
import mx.virgo.core.designsystem.components.clearFocusOnTap
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.designsystem.theme.pageBackground

val LocalSnackbarHost = staticCompositionLocalOf { SnackbarHostState() }
val LocalDevMenu = staticCompositionLocalOf<@Composable () -> Unit> { {} }

@Composable
fun VirGoApp() {
    VirGoTheme {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val sessionViewModel: SessionViewModel = hiltViewModel()
        val sessionState by sessionViewModel.state.collectAsState()
        val sessionError = stringResource(R.string.session_error)
        LaunchedEffect(sessionState.error, sessionState.loading) {
            if (!sessionState.loading && sessionState.error) {
                snackbarHostState.showSnackbar(sessionError)
            }
        }
        val endMessage = sessionState.endReason?.let { stringResource(it.messageRes()) }
        val noticeScope = rememberCoroutineScope()
        LaunchedEffect(sessionState.endReason) {
            if (endMessage != null) {
                // Se consume antes de mostrarse para que no reaparezca al rotar. El aviso corre en
                // otro scope: consumir cambia la clave y cancelaría este efecto.
                sessionViewModel.consumeEndReason()
                noticeScope.launch { snackbarHostState.showSnackbar(endMessage) }
            }
        }
        NotificationPermissionRequest(signedIn = sessionState.session != null)
        val topBar = remember { VirGoTopBarState() }
        StatusBarIcons(lightIcons = topBar.lightIcons)
        CompositionLocalProvider(
            LocalVirGoTopBar provides topBar,
            LocalSnackbarHost provides snackbarHostState,
            LocalDevMenu provides { DevMenu(navController = navController) },
            LocalSafetyActions provides { subject -> ReportBlockActions(subject) },
        ) {
            Scaffold(
                containerColor = topBar.bottomColor ?: MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets =
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
            ) { innerPadding ->
                Column(Modifier.keyboardAware(innerPadding)) {
                    StatusStrip(topBar)
                    if (sessionState.loading) {
                        SessionLoading(Modifier.fillMaxSize())
                    } else {
                        VirGoNavHost(
                            navController = navController,
                            modifier = Modifier.weight(1f),
                            session = sessionState.session,
                            onSessionRefresh = sessionViewModel::refresh,
                            onLogout = sessionViewModel::logout,
                        )
                    }
                }
            }
        }
    }
}

/**
 * `053` RF-01 y RF-04: el contenido se encoge sobre el teclado (menos la barra de navegación, ya aplicada),
 * así el campo enfocado sube solo; las pantallas que ya usan `imePadding` no lo duplican. Tocar fuera
 * de un campo cierra el teclado.
 */
private fun Modifier.keyboardAware(padding: PaddingValues): Modifier =
    fillMaxSize()
        .padding(padding)
        .consumeWindowInsets(padding)
        .imePadding()
        .clearFocusOnTap()

@Composable
private fun SessionLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text(stringResource(R.string.session_loading), style = MaterialTheme.typography.bodyLarge)
    }
}

private fun SessionEndReason.messageRes(): Int =
    when (this) {
        SessionEndReason.EXPIRED, SessionEndReason.REVOKED -> R.string.session_end_expired
        SessionEndReason.ROLE_MISMATCH -> R.string.session_end_role
        SessionEndReason.ACCOUNT_UNAVAILABLE -> R.string.session_end_unavailable
        SessionEndReason.LOGOUT_UNCONFIRMED -> R.string.session_end_unconfirmed
        SessionEndReason.ACCOUNT_DELETED -> R.string.session_end_deleted
        SessionEndReason.PASSWORD_CHANGED -> R.string.session_end_password_changed
        SessionEndReason.DELETE_EXPIRED -> R.string.session_end_delete_expired
    }

/** 042 RF-23: la franja de estado sigue al encabezado (degradado) o al fondo de la página. */
@Composable
private fun StatusStrip(topBar: VirGoTopBarState) {
    if (topBar.fullBleed) return
    val brush = topBar.brush
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(pageBackground())),
    )
}

/** Íconos blancos en la barra de estado mientras una pantalla muestra el encabezado morado. */
@Composable
private fun StatusBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    val dark = isSystemInDarkTheme()
    LaunchedEffect(lightIcons, dark) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !lightIcons && !dark
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
