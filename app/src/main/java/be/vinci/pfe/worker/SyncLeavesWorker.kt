package be.vinci.pfe.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import be.vinci.pfe.PfeApplication
import be.vinci.pfe.R

class SyncLeavesWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            Log.d("SyncWorker", "Démarrage de la synchronisation des congés...")

            // 1. Récupérer le Repository via l'Application
            // (C'est ici que le cast vers PfeApplication est nécessaire)
            val application = applicationContext as PfeApplication
            val repository = application.appContainer.leaveRepository

            // 2. Lancer la méthode de synchro qu'on a créée dans le Repository
            repository.syncPendingLeaves()

            Log.d("SyncWorker", "Synchronisation terminée avec succès.")
            Result.success()

        } catch (e: Exception) {
            Log.e("SyncWorker", "Erreur synchro. Tentative #${runAttemptCount + 1}", e)
            showSyncErrorNotification(e)
            // 3. En cas d'erreur (réseau...), on demande à Android de réessayer plus tard
            // On peut limiter le nombre d'essais si on veut
            if (runAttemptCount < 5) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
    private fun showSyncErrorNotification(e: Exception) {
        val channelId = "leaves_sync_error"
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Création du channel pour Android 8+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Erreurs de synchronisation",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.logo) // remplace par ton icône
            .setContentTitle("Erreur de synchronisation des congés")
            .setContentText(e.message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)
    }

}