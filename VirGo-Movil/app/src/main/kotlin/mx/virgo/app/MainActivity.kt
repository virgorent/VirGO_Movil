package mx.virgo.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint
import mx.virgo.app.push.PushEvents
import mx.virgo.app.push.PushLinks
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var pushEvents: PushEvents

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setOnExitAnimationListener { splash ->
            // 042 RF-02: el splash se desvanece hacia la app; con «quitar animaciones» el sistema lo vuelve inmediato.
            splash.view
                .animate()
                .alpha(0f)
                .setDuration(SPLASH_EXIT_MILLIS)
                .withEndAction { splash.remove() }
                .start()
        }
        super.onCreate(savedInstanceState)
        // 055: abierta desde una notificación (solo la primera vez, no al rotar).
        if (savedInstanceState == null) offerPushLink(intent)
        // 042 RF-07: la barra de estado va sobre la franja índigo, con íconos claros.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        setContent {
            VirGoApp()
        }
    }

    /** `059` RF-08: al volver a primer plano (avisos que llegaron en segundo plano) las pantallas recargan. */
    override fun onRestart() {
        super.onRestart()
        pushEvents.emit()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        offerPushLink(intent)
    }

    private fun offerPushLink(intent: Intent?) {
        intent ?: return
        PushLinks.offer(intent.getStringExtra(PushLinks.EXTRA_TYPE), intent.getStringExtra(PushLinks.EXTRA_ID))
    }
}

private const val SPLASH_EXIT_MILLIS = 220L
