package mx.virgo.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import mx.virgo.app.R

@Serializable
data object GuestHomeRoute

/** 042 RF-24: bienvenida del visitante nuevo. */
@Serializable
data object WelcomeRoute

/** 042 RF-25: recorrido de tres pasos. */
@Serializable
data object TourRoute

@Serializable
data class RegisterRoute(
    val venueId: Int? = null,
)

/** 006: detalle público de un salón publicado. */
@Serializable
data class VenueDetailRoute(
    val venueId: String,
)

/** 045: verificación del correo justo después del registro. */
@Serializable
data class VerifyEmailRoute(
    val email: String,
    /** `true` si se abrió desde el perfil: al terminar regresa en vez de ir al login. */
    val fromProfile: Boolean = false,
)

@Serializable
data object LoginRoute

@Serializable
data object RecoverRoute

@Serializable
data object HomeRoute

data class TopLevelDestination(
    val icon: ImageVector,
    val labelRes: Int,
)

val topLevelDestinations =
    listOf(
        TopLevelDestination(
            icon = Icons.Rounded.Home,
            labelRes = R.string.home_tab,
        ),
    )
