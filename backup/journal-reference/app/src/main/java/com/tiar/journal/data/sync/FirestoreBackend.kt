package com.tiar.journal.data.sync

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

// Your rows in Firestore, at users/{your id}/{table}/{row id}.
// Each document holds the row as JSON, its updatedAt, and the server time it was stored.
class FirestoreBackend(private val firestore: FirebaseFirestore, uid: String) : SyncBackend {
    private val user = firestore.collection("users").document(uid)

    override suspend fun push(rows: List<RemoteRow>) {
        // A batch is saved whole or not at all, and holds at most 500 writes.
        for (chunk in rows.chunked(BATCH_SIZE)) {
            val batch = firestore.batch()
            for (row in chunk) {
                val fields = mapOf(
                    "data" to row.json,
                    "updatedAt" to row.updatedAt,
                    "syncedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(user.collection(row.table).document(row.id), fields)
            }
            // Offline, Firestore waits for the network forever. The timeout turns that into an error.
            withTimeout(TIMEOUT_MS) { batch.commit().await() }
        }
    }

    override suspend fun pull(table: String, after: Long): List<RemoteRow> {
        val query = user.collection(table).whereGreaterThan("syncedAt", timestamp(after))
        val snapshot = withTimeout(TIMEOUT_MS) { query.get(Source.SERVER).await() }
        return snapshot.documents.mapNotNull { doc ->
            val data = doc.getString("data") ?: return@mapNotNull null
            val synced = doc.getTimestamp("syncedAt") ?: return@mapNotNull null
            RemoteRow(table, doc.id, data, doc.getLong("updatedAt") ?: 0, micros(synced))
        }
    }

    // Server times have microsecond steps. Keeping all of them means no row is fetched twice.
    private fun micros(time: Timestamp) = time.seconds * 1_000_000 + time.nanoseconds / 1_000

    private fun timestamp(micros: Long) = Timestamp(micros / 1_000_000, (micros % 1_000_000 * 1_000).toInt())

    private companion object {
        const val BATCH_SIZE = 400
        const val TIMEOUT_MS = 30_000L
    }
}
