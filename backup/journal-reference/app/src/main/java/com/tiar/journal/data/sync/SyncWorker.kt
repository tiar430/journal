package com.tiar.journal.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tiar.journal.JournalApp

// The job WorkManager runs. A failed sync tries again later, up to 3 times.
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val sync = (applicationContext as JournalApp).container.sync
        return when {
            sync.syncNow() -> Result.success()
            runAttemptCount < MAX_TRIES -> Result.retry()
            else -> Result.failure()
        }
    }

    private companion object {
        const val MAX_TRIES = 3
    }
}
