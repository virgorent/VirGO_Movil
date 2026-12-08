package mx.virgo.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import mx.virgo.app.push.FirebaseSetup
import mx.virgo.app.push.PushNotifications
import timber.log.Timber

@HiltAndroidApp
class VirGoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        // 055: el canal existe aunque no haya Firebase; el push solo se activa si la compilación lo trae.
        PushNotifications.createChannel(this)
        FirebaseSetup.initialize(this)
    }
}
