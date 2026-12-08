package mx.virgo.app.push

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

/**
 * `055`: en Android 13+ pide el permiso de notificaciones una sola vez, después de iniciar sesión.
 * Si se niega, la app funciona igual y los avisos siguen dentro de la app.
 */
@Composable
fun NotificationPermissionRequest(signedIn: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(signedIn) {
        if (!signedIn || PushNotifications.canNotify(context) || alreadyAsked(context)) return@LaunchedEffect
        markAsked(context)
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

private const val PREFERENCES = "virgo_push"
private const val ASKED_KEY = "notification_permission_asked"

private fun alreadyAsked(context: Context): Boolean =
    context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getBoolean(ASKED_KEY, false)

private fun markAsked(context: Context) {
    context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit { putBoolean(ASKED_KEY, true) }
}
