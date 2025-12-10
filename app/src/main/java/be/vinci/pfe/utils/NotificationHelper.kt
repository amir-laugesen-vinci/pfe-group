package be.vinci.pfe.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import be.vinci.pfe.R

object NotificationHelper {

    private const val CHANNEL_ID_LEAVES = "leaves_updates_channel"
    private const val CHANNEL_NAME_LEAVES = "Mises à jour des congés"
    private const val CHANNEL_DESC_LEAVES =
        "Notifications lors des nouvelles demandes de congé et des changements de statut"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel( // creation du channel
                CHANNEL_ID_LEAVES,
                CHANNEL_NAME_LEAVES,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC_LEAVES
            }

            val manager = //chercher le service qui permet de gerer les canaux
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel) //associer les 2 val et donc creer le channel
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = System.currentTimeMillis().toInt()
    ) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID_LEAVES)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // tu pourras mettre une icône plus jolie plus tard
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        with(NotificationManagerCompat.from(context)) {
            notify(notificationId, builder.build())
        }
    }
}