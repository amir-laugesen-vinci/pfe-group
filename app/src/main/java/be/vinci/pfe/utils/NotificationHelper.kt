package be.vinci.pfe.utils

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
import be.vinci.pfe.MainActivity
import be.vinci.pfe.R

object NotificationHelper {

    private const val CHANNEL_ID_LEAVES = "leaves_updates_channel"
    private const val CHANNEL_NAME_LEAVES = "Mises à jour des congés"
    private const val CHANNEL_DESC_LEAVES =
        "Notifications lors des nouvelles demandes de congé et des changements de statut"

    const val EXTRA_LEAVE_ID = "extra_leave_id"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_LEAVES,
                CHANNEL_NAME_LEAVES,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC_LEAVES
            }

            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        message: String,
        leaveId: Int? = null,
        notificationId: Int = System.currentTimeMillis().toInt()
    ) {

        // Vérifier la permission Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) return
        }

        // Intent vers MainActivity avec éventuellement l'id du congé
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            if (leaveId != null) {
                putExtra(EXTRA_LEAVE_ID, leaveId)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            leaveId ?: 0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_LEAVES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pendingIntent)   // ouvre l’app au clic
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
}
