package mx.virgo.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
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
        // 042 RF-07: la barra de estado va sobre la franja índigo, con íconos claros.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        setContent {
            VirGoApp()
        }
    }
}

private const val SPLASH_EXIT_MILLIS = 220L
