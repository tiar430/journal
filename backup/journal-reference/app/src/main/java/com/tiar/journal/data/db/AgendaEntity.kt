package com.tiar.journal.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// A task or an event on one calendar day.
@Serializable
@Entity(tableName = "agenda_item", indices = [Index("date")])
data class AgendaEntity(
    @PrimaryKey val id: String,
    // Task or Event
    val kind: String,
    val title: String,
    // The day as text, for example 2026-12-01. Text sorts and compares in date order.
    val date: String,
    // Minutes after midnight, so 9:30 is 570. Null means all day.
    val startMinute: Int? = null,
    val done: Boolean = false,
    // When the reminder fires, in milliseconds since 1970. Null means no reminder.
    val remindAt: Long? = null,
    // The page this item came from. Unused until a later phase links checklist items.
    val pageId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val dirty: Boolean = true,
)

// How many items of one kind fall on one day. Used for the dots in the month grid.
data class DayCount(val date: String, val kind: String, val count: Int)
