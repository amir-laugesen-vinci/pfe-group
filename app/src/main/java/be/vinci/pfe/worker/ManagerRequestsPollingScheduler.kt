package be.vinci.pfe.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ManagerRequestsPollingScheduler {

    private const val UNIQUE_NAME = "manager_new_requests_polling"

    fun scheduleNext(context: Context, delaySeconds: Long = 10L) {
        val request = OneTimeWorkRequestBuilder<ManagerNewRequestsWorker>()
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
