package org.strawberryfoundations.reply.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import org.strawberryfoundations.reply.core.SettingsDataStore
import java.util.concurrent.TimeUnit

/**
 * Persistent WorkManager offline sync queue worker.
 * Retries pending Phone <-> Wear OS snapshots with exponential backoff whenever
 * the companion device was unreachable at the time of a workout or edit.
 */
class AutoSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = runCatching {
            SettingsDataStore(applicationContext).settingsFlow.first()
        }.getOrNull() ?: return Result.retry()

        if (!settings.autoSyncEnabled || !settings.hasPendingSync) {
            return Result.success()
        }

        val synced = AutoSyncManager.syncNow(
            context = applicationContext,
            enqueueWorkerOnFailure = false
        )

        return when {
            synced -> Result.success()
            runAttemptCount < MAX_RETRY_ATTEMPTS -> {
                Log.d(TAG, "Companion unreachable, scheduling retry #${runAttemptCount + 1}")
                Result.retry()
            }
            else -> {
                Log.w(TAG, "Max retry attempts reached; pending sync flag kept for next reconnect/resume")
                Result.failure()
            }
        }
    }

    companion object {
        private const val TAG = "AutoSyncWorker"
        const val UNIQUE_WORK_NAME = "reply_auto_sync_queue"
        private const val MAX_RETRY_ATTEMPTS = 8

        fun enqueue(context: Context, initialDelaySeconds: Long = 30L) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<AutoSyncWorker>()
                    .setInitialDelay(initialDelaySeconds, TimeUnit.SECONDS)
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        30L,
                        TimeUnit.SECONDS
                    )
                    .build()

                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(
                        UNIQUE_WORK_NAME,
                        ExistingWorkPolicy.REPLACE,
                        request
                    )
            }.onFailure {
                Log.w(TAG, "Failed to enqueue AutoSyncWorker", it)
            }
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .cancelUniqueWork(UNIQUE_WORK_NAME)
            }.onFailure {
                Log.w(TAG, "Failed to cancel AutoSyncWorker", it)
            }
        }
    }
}
