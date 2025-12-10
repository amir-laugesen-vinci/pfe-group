package be.vinci.pfe.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import be.vinci.pfe.PfeApplication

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

            // 3. En cas d'erreur (réseau...), on demande à Android de réessayer plus tard
            // On peut limiter le nombre d'essais si on veut
            if (runAttemptCount < 5) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}