package be.vinci.pfe.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import be.vinci.pfe.PfeApplication
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.enums.Role
import be.vinci.pfe.utils.NotificationHelper

class ManagerNewRequestsWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val prefs by lazy {
        applicationContext.getSharedPreferences("manager_notif_prefs", Context.MODE_PRIVATE)
    }

    override suspend fun doWork(): Result {
        Log.d("ApplicationTest", "---- Worker START ----")

        return try {
            val app = applicationContext as PfeApplication

            val container = app.appContainer

            val profileRepository = container.profileRepository
            val leaveRepository = container.leaveRepository

            Log.d("ApplicationTest", "CHECK: isManager = ${profileRepository.getIsManager()}")

            if (profileRepository.getRoleInDb() == Role.EMPLOYEE) {
                Log.d("ApplicationTest", "EMPLOYEE = no subordinates → STOP")
                return Result.success()
            }

            Log.d("ApplicationTest", "Manager detected")

            // EMPLOYÉ COURANT
            Log.d("ApplicationTest", "Fetching current employee...")
            val managerEmployee = profileRepository.getCurrentEmployee()
            Log.d("ApplicationTest", "Current employee = $managerEmployee")

            if (managerEmployee == null) {
                Log.d("ApplicationTest", "ERROR: managerEmployee NULL")
                return Result.success()
            }

            // SUBORDONNES
            Log.d("ApplicationTest", "Fetching subordinates...")
            val subordinates = profileRepository.getMySubordinates()
            Log.d("ApplicationTest", "Subordinates count = ${subordinates.size}")

            if (subordinates.isEmpty()) {
                Log.d("ApplicationTest", "No subordinates → STOP")
                return Result.success()
            }

            // RECUPERER LES LEAVES POUR CHAQUE SUBORDONNÉ
            Log.d("ApplicationTest", "Fetching leaves for subordinates...")

            val newRequests = mutableListOf<LeaveDto>()
            subordinates.forEach { sub ->
                Log.d("ApplicationTest", "Fetching leaves for employeeId=${sub.employeeId}")
                val leaves = leaveRepository.getLeavesByEmployee(sub.employeeId)

                Log.d("ApplicationTest", "Leaves fetched = ${leaves.size}")
                Log.d("ApplicationTest", "Leaves states = ${leaves.map { it.state }}")

                val pending = leaves.filter { it.state == "confirm" }

                Log.d("ApplicationTest", "Pending (confirm) = ${pending.size}")

                newRequests += pending
            }

            Log.d("ApplicationTest", "Total newRequests = ${newRequests.size}")

            // VERIFICATION déjà notifiés
            val alreadyNotifiedIds =
                prefs.getStringSet("notified_leave_ids", emptySet()) ?: emptySet()
            Log.d("ApplicationTest", "Already notified IDs = $alreadyNotifiedIds")

            val freshRequests = newRequests.filter { it.id.toString() !in alreadyNotifiedIds }
            Log.d("ApplicationTest", "Fresh requests = ${freshRequests.size}")

            if (freshRequests.isEmpty()) {
                Log.d("ApplicationTest", "No NEW requests. Scheduling next polling.")
                ManagerRequestsPollingScheduler.scheduleNext(applicationContext, 10L)
                return Result.success()
            }

            // ENVOI NOTIFS
            Log.d("ApplicationTest", "SENDING NOTIFICATIONS...")
            freshRequests.forEach { leave ->
                Log.d(
                    "ApplicationTest",
                    "NOTIFY → id=${leave.id}, employee=${leave.employeeName}, type=${leave.typeName}, state=${leave.state}"
                )

                val employeeName = leave.employeeName ?: "Un employé"
                val typeName = leave.typeName ?: "un congé"

                NotificationHelper.showNotification(
                    context = applicationContext,
                    title = "Nouvelle demande de congé",
                    message = "$employeeName a demandé $typeName.",
                    leaveId = leave.id              // 👈 ICI : clé pour la page détail
                )
            }

            // MAJ PREFS
            Log.d("ApplicationTest", "Updating notified IDs...")
            val updatedIds = alreadyNotifiedIds.toMutableSet()
            freshRequests.forEach { updatedIds += it.id.toString() }

            prefs.edit().putStringSet("notified_leave_ids", updatedIds).apply()
            Log.d("ApplicationTest", "Updated IDs = $updatedIds")

            // REPLANIFICATION
            Log.d("ApplicationTest", "Scheduling next polling (OK case)")
            ManagerRequestsPollingScheduler.scheduleNext(applicationContext, 10L)

            Log.d("ApplicationTest", "---- Worker END SUCCESS ----")
            Result.success()

        } catch (e: Exception) {
            Log.e("ApplicationTest", "EXCEPTION in Worker", e)
            Log.e("ApplicationTest", "Cause = ${e.message}")

            Log.d("ApplicationTest", "Retry scheduled due to crash")

            return Result.retry()
        }
    }
}
