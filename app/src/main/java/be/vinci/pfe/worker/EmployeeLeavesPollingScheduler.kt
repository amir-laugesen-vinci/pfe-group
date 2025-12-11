package be.vinci.pfe.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object EmployeeLeavesPollingScheduler {

    private const val UNIQUE_NAME = "employee_leaves_polling"

    fun scheduleNext(context: Context, delaySeconds: Long = 10L) {
        val request = OneTimeWorkRequestBuilder<EmployeeLeavesStatusWorker>()
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                UNIQUE_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
    }
}
