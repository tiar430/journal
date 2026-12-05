package com.tiar.journal.data.sync

import android.content.Context
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import com.tiar.journal.data.db.JournalDatabase
import com.tiar.journal.data.repo.CalendarRepository
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import java.util.concurrent.TimeUnit

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Running : SyncStatus
    data class Done(val at: Long) : SyncStatus
    data class Failed(val message: String) : SyncStatus
}

// Starts syncs and reports how the last one went. WorkManager runs them, also while the app is closed.
class SyncManager(
    private val context: Context,
    database: JournalDatabase,
    private val account: Account,
    private val calendar: CalendarRepository,
) {
    private val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val engine = SyncEngine(database, prefs)
    private val running = Mutex()
    private val work by lazy { WorkManager.getInstance(context) }

    // Room already keeps every row on the phone, so Firestore needs no copy of its own.
    private val firestore by lazy {
        Firebase.firestore.apply { firestoreSettings = firestoreSettings { setLocalCacheSettings(memoryCacheSettings {}) } }
    }

    private val state = MutableStateFlow(lastDone())
    val status: StateFlow<SyncStatus> get() = state

    // One sync, now. SyncWorker calls this. True when it worked or there is no account.
    suspend fun syncNow(): Boolean = running.withLock {
        val user = account.user.value ?: return true
        state.value = SyncStatus.Running
        try {
            val result = engine.sync(FirestoreBackend(firestore, user.id), user.id)
            // A task from your other phone brings its reminder along.
            for (id in result.agendaIds) calendar.refreshReminder(id)
            val now = System.currentTimeMillis()
            prefs.edit { putLong(KEY_DONE, now) }
            state.value = SyncStatus.Done(now)
            true
        } catch (e: TimeoutCancellationException) {
            fail("No answer from Firebase. Check the connection.")
        } catch (e: FirebaseException) {
            fail(e.message ?: "Firebase refused the sync.")
        } catch (e: SerializationException) {
            fail("A row from the server could not be read.")
        }
    }

    // Asks WorkManager for a sync as soon as the phone is online.
    fun requestSync() {
        if (account.user.value == null) return
        val request = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(ONLINE).build()
        work.enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP, request)
    }

    // Every 15 minutes while signed in, the shortest gap Android allows.
    fun startPeriodic() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).setConstraints(ONLINE).build()
        work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun stop() {
        work.cancelUniqueWork(NOW)
        work.cancelUniqueWork(PERIODIC)
        state.value = SyncStatus.Idle
    }

    private fun fail(message: String): Boolean {
        state.value = SyncStatus.Failed(message)
        return false
    }

    private fun lastDone(): SyncStatus =
        prefs.getLong(KEY_DONE, 0).let { if (it > 0) SyncStatus.Done(it) else SyncStatus.Idle }

    private companion object {
        const val NOW = "sync-now"
        const val PERIODIC = "sync-periodic"
        const val KEY_DONE = "lastDone"
        val ONLINE = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    }
}
