package be.vinci.pfe.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import be.vinci.pfe.PfeApplication
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.utils.NotificationHelper

class ManagerNewRequestsWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val prefs by lazy {
        applicationContext.getSharedPreferences("manager_notif_prefs", Context.MODE_PRIVATE)
    }

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as PfeApplication
            val container = app.appContainer
            val profileRepository = container.profileRepository
            val leaveRepository = container.leaveRepository

            if (!profileRepository.getIsManager()) {
                Log.d("ManagerNewReqWorker", "Utilisateur non manager, rien à faire")
                return Result.success()
            }

            val managerEmployee = profileRepository.getCurrentEmployee()
            if (managerEmployee == null) {
                Log.d("ManagerNewReqWorker", "Aucun employé courant pour le manager")
                return Result.success()
            }

            val subordinates = profileRepository.getMySubordinates()
            if (subordinates.isEmpty()) {
                Log.d("ManagerNewReqWorker", "Aucun subordonné")
                return Result.success()
            }

            val newRequests = mutableListOf<LeaveDto>()
            subordinates.forEach { sub ->
                val leaves = leaveRepository.getLeavesByEmployee(sub.employeeId)
                val pending = leaves.filter { it.state == "confirm" }
                newRequests += pending
            }

            val alreadyNotifiedIds = prefs.getStringSet("notified_leave_ids", emptySet()) ?: emptySet()
            val freshRequests = newRequests.filter { it.id.toString() !in alreadyNotifiedIds }

            if (freshRequests.isEmpty()) {
                Log.d("ManagerNewReqWorker", "Pas de nouvelles demandes à notifier")
                return Result.success()
            }

            freshRequests.forEach { leave ->
                val employeeName = leave.employeeName ?: "Un employé"
                val typeName = leave.typeName ?: "un congé"
                val title = "Nouvelle demande de congé"
                val message = "$employeeName a demandé $typeName."

                NotificationHelper.showNotification(
                    context = applicationContext,
                    title = title,
                    message = message
                )
            }

            val updatedIds = alreadyNotifiedIds.toMutableSet()
            freshRequests.forEach { updatedIds += it.id.toString() }

            prefs.edit()
                .putStringSet("notified_leave_ids", updatedIds)
                .apply()

            ManagerRequestsPollingScheduler.scheduleNext(applicationContext, delaySeconds = 10L)

            Result.success()
        } catch (e: Exception) {
            Log.e("ManagerNewReqWorker", "Erreur durant le polling manager", e)
            Result.retry()
        }
    }
}
