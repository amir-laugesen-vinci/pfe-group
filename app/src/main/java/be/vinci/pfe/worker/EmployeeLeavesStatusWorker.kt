package be.vinci.pfe.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import be.vinci.pfe.PfeApplication
import be.vinci.pfe.model.LeaveChange
import be.vinci.pfe.utils.NotificationHelper

class EmployeeLeavesStatusWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as PfeApplication
            val container = app.appContainer
            val leaveRepository = container.leaveRepository
            val profileRepository = container.profileRepository

            Log.d("ApplicationTest", "Polling Employee")

            // 1) Qui est l'employé courant ?
            val currentEmployee = profileRepository.getCurrentEmployee()
            if (currentEmployee == null) {
                Log.d("ApplicationTest", "Aucun employé courant, rien à faire")
                return Result.success()
            }

            // 2) Synchro + détection des changements de statut
            val changes: List<LeaveChange> =
                leaveRepository.syncLeavesAndDetectStatusChanges(currentEmployee.id)

            Log.d("ApplicationTest", "Nb de changements détectés: ${changes.size}")

            // 3) Pour chaque changement intéressant, on envoie une notif
            changes
                .filter { it.isStatusChange }
                .forEach { change ->
                    Log.d(
                        "ApplicationTest",
                        "Changement pour leaveId=${change.leaveId}, newState=${change.newState}, type=${change.typeName}"
                    )

                    val title = "Leave Request Status Update"
                    val message = when (change.newState) {
                        "validate", "validate1" ->
                            "Your leave request '${change.typeName}' has been approved."
                        "refuse" ->
                            "Your leave request '${change.typeName}' has been rejected."
                        "cancel" ->
                            "Your leave request '${change.typeName}' has been cancelled."
                        else ->
                            "Your leave request '${change.typeName}' has changed status (${change.newState})."
                    }

                    NotificationHelper.showNotification(
                        context = applicationContext,
                        title = title,
                        message = message,
                        leaveId = change.leaveId  // clé pour ouvrir la page détail
                    )
                }

            // 4) Replanifier le prochain polling
            EmployeeLeavesPollingScheduler.scheduleNext(applicationContext, delaySeconds = 10L)

            Result.success()
        } catch (e: Exception) {
            Log.e("ApplicationTest", "Erreur durant le polling des congés", e)
            Result.retry()
        }
    }
}
