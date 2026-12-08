package mx.virgo.app.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import mx.virgo.app.MainActivity
import mx.virgo.app.R

/** `055`: canal «Avisos de VirGo» y notificación sin datos personales en la pantalla de bloqueo. */
object PushNotifications {
    const val CHANNEL_ID = "virgo_avisos"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.push_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.push_channel_description) }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** El título del servidor es genérico (`105` §5); el cuerpo visible también lo es. */
    fun show(
        context: Context,
        title: String?,
        type: String?,
        id: String?,
    ) {
        if (!canNotify(context)) return
        val intent =
            Intent(context, MainActivity::class.java).apply {
                flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(PushLinks.EXTRA_TYPE, type)
                putExtra(PushLinks.EXTRA_ID, id)
            }
        val pending =
            PendingIntent.getActivity(
                context,
                (type + id).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_virgo)
                .setContentTitle(title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.push_default_title))
                .setContentText(context.getString(R.string.push_default_body))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
        try {
            NotificationManagerCompat.from(context).notify((type + id).hashCode(), notification)
        } catch (ignored: SecurityException) {
            // El permiso se retiró entre la revisión y el aviso: no se muestra.
        }
    }
}
