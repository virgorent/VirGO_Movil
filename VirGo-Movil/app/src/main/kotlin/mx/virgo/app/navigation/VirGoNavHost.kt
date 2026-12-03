package mx.virgo.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import mx.virgo.app.demo.DemoRole
import mx.virgo.app.demo.RoleWorkspace
import mx.virgo.app.session.ActiveSession
import mx.virgo.app.session.SessionRole
import mx.virgo.app.ui.beta.BetaCatalogScreen
import mx.virgo.app.ui.login.LoginScreen
import mx.virgo.app.ui.recover.RecoverScreen
import mx.virgo.app.ui.register.RegisterScreen
import mx.virgo.app.ui.venuedetail.VenueDetailActions
import mx.virgo.app.ui.venuedetail.VenueDetailScreen
import mx.virgo.app.ui.welcome.OnboardingPrefs
import mx.virgo.app.ui.welcome.TourScreen
import mx.virgo.app.ui.welcome.WelcomeScreen

@Suppress("LongMethod")
@Composable
fun VirGoNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    session: ActiveSession? = null,
    onSessionRefresh: () -> Unit = {},
    onLogout: () -> Unit = {},
) {
    val context = LocalContext.current
    val onboarded = remember { OnboardingPrefs.seen(context) }
    LaunchedEffect(session) {
        if (session != null) OnboardingPrefs.markSeen(context)
        val currentRoute = navController.currentDestination?.route
        when {
            session != null && currentRoute != HomeRoute::class.qualifiedName -> navController.navigateToHome()
            session == null && currentRoute == HomeRoute::class.qualifiedName ->
                navController.navigate(GuestHomeRoute) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
        }
    }
    NavHost(
        navController = navController,
        startDestination =
            when {
                session != null -> HomeRoute
                onboarded -> GuestHomeRoute
                else -> WelcomeRoute
            },
        modifier = modifier,
    ) {
        firstTimeDestinations(navController) { OnboardingPrefs.markSeen(context) }
        guestHomeDestination(
            onLoginClick = { navController.navigate(LoginRoute) },
            onRegisterClick = { navController.navigate(RegisterRoute()) },
            onOpenVenue = { navController.navigate(VenueDetailRoute(it)) },
        )
        venueDetailDestination(
            onBack = { navController.popBackStack() },
            // 006 RF-08: el detalle queda en la pila; desde registro se vuelve a él.
            onSignIn = { navController.navigate(RegisterRoute()) },
        )
        loginDestination(
            onLoginSuccess = onSessionRefresh,
            onForgotPasswordClick = { navController.navigate(RecoverRoute) },
            onRegisterClick = { navController.navigate(RegisterRoute()) },
            onBackClick = { navController.popBackStack() },
        )
        registerDestination(
            onRegisterSuccess = {
                navController.navigate(LoginRoute) {
                    popUpTo<RegisterRoute> { inclusive = true }
                    launchSingleTop = true
                }
            },
            onLoginClick = {
                navController.navigate(LoginRoute) {
                    popUpTo<RegisterRoute> { inclusive = true }
                    launchSingleTop = true
                }
            },
            onBackClick = { navController.popBackStack() },
        )
        recoverDestination(
            onBackClick = { navController.popBackStack() },
        )
        homeDestination(session, onLogout)
        developmentDestinations(navController)
    }
}

private fun NavHostController.navigateToHome() {
    navigate(
        route = HomeRoute,
        builder = {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        },
    )
}

/** 042 RF-24/RF-25: bienvenida y recorrido; al terminar el recorrido se marca como visto. */
private fun NavGraphBuilder.firstTimeDestinations(
    navController: NavHostController,
    onSeen: () -> Unit,
) {
    composable<WelcomeRoute> {
        WelcomeScreen(
            onRegister = { navController.navigate(RegisterRoute()) },
            onLogin = { navController.navigate(LoginRoute) },
            onBrowse = { navController.navigate(TourRoute) },
        )
    }
    composable<TourRoute> {
        TourScreen(onDone = {
            onSeen()
            navController.navigate(GuestHomeRoute) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        })
    }
}

private fun NavGraphBuilder.guestHomeDestination(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onOpenVenue: (String) -> Unit,
) {
    composable<GuestHomeRoute> {
        BetaCatalogScreen(onLogin = onLoginClick, onRegister = onRegisterClick, onOpenVenue = onOpenVenue)
    }
}

private fun NavGraphBuilder.venueDetailDestination(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
) {
    composable<VenueDetailRoute> { entry ->
        VenueDetailScreen(
            venueId = entry.toRoute<VenueDetailRoute>().venueId,
            actions = VenueDetailActions(onBack = onBack, onSignIn = onSignIn),
        )
    }
}

private fun NavGraphBuilder.loginDestination(
    onLoginSuccess: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    composable<LoginRoute> {
        LoginScreen(
            onLoginClick = { _, _ -> onLoginSuccess() },
            onForgotPasswordClick = onForgotPasswordClick,
            onRegisterClick = onRegisterClick,
            onBackClick = onBackClick,
        )
    }
}

private fun NavGraphBuilder.registerDestination(
    onRegisterSuccess: () -> Unit,
    onLoginClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    composable<RegisterRoute> { entry ->
        RegisterScreen(
            venueId = entry.toRoute<RegisterRoute>().venueId,
            onRegisterSuccess = onRegisterSuccess,
            onLoginClick = onLoginClick,
            onBackClick = onBackClick,
        )
    }
}

private fun NavGraphBuilder.recoverDestination(onBackClick: () -> Unit) {
    composable<RecoverRoute> {
        // 004 T405: recuperación conectada a `password/forgot` y `password/reset`; al terminar vuelve al login.
        RecoverScreen(onDone = onBackClick, onBackClick = onBackClick)
    }
}

private fun NavGraphBuilder.homeDestination(
    session: ActiveSession?,
    onLogout: () -> Unit,
) {
    composable<HomeRoute> {
        if (session != null) {
            RoleWorkspace(
                role = session.role.toWorkspaceRole(),
                accountKey = session.accountId,
                onLogout = onLogout,
                accountName = session.name,
                accountEmail = session.email,
            )
        }
    }
}

private fun SessionRole.toWorkspaceRole(): DemoRole =
    when (this) {
        SessionRole.CLIENT -> DemoRole.CLIENT
        SessionRole.OWNER -> DemoRole.OWNER
        SessionRole.PROVIDER -> DemoRole.PROVIDER
    }
