package com.tiar.journal.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AgendaDao {

    // All-day items first, then by time, then in the order you added them.
    @Query(
        """
        SELECT * FROM agenda_item
        WHERE date = :date AND deletedAt IS NULL
        ORDER BY startMinute IS NOT NULL, startMinute, createdAt
        """
    )
    fun observeDay(date: String): Flow<List<AgendaEntity>>

    @Query(
        """
        SELECT date, kind, COUNT(*) AS count FROM agenda_item
        WHERE deletedAt IS NULL AND date BETWEEN :from AND :to
        GROUP BY date, kind
        """
    )
    fun observeCounts(from: String, to: String): Flow<List<DayCount>>

    @Query("SELECT * FROM agenda_item WHERE id = :id")
    suspend fun get(id: String): AgendaEntity?

    // Items with a reminder from a day on, for rescheduling after a restart.
    @Query("SELECT * FROM agenda_item WHERE remindAt IS NOT NULL AND done = 0 AND deletedAt IS NULL AND date >= :fromDate")
    suspend fun withReminders(fromDate: String): List<AgendaEntity>

    @Query("UPDATE agenda_item SET remindAt = :at, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun setReminder(id: String, at: Long?, now: Long)

    @Insert
    suspend fun insert(item: AgendaEntity)

    @Query("UPDATE agenda_item SET done = :done, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean, now: Long)

    @Query("UPDATE agenda_item SET deletedAt = :now, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun delete(id: String, now: Long)
}
