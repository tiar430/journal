package com.tiar.journal.data.sync

// One row on its way between the phone and the server.
// json is the whole Room row. syncedAt is the server time it was stored, in microseconds.
data class RemoteRow(
    val table: String,
    val id: String,
    val json: String,
    val updatedAt: Long,
    val syncedAt: Long = 0,
)

// Where rows go and come from: Firestore in the app, a list in memory in the tests.
interface SyncBackend {
    suspend fun push(rows: List<RemoteRow>)

    // Every row of one table stored after the given server time.
    suspend fun pull(table: String, after: Long): List<RemoteRow>
}
