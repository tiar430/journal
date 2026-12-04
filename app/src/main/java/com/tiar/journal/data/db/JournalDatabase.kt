package com.tiar.journal.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// The SQLite file journal.db and the tables inside it.
@Database(
    entities = [
    	AgendaEntity::class,
    	BlockEntity:: class,
    	NotebookEntity::class,
    	PageEntity::class,
    	StickerEntity::class,
    ],
    version = 7,
    exportSchema = true,
    autoMigrations = [
    	AutoMigration(from = 1, to = 2),
    	AutoMigration(from = 2, to = 3),
    	AutoMigration(from = 3, to = 4),
    	AutoMigration(from = 4, to = 5),
    	AutoMigration(from = 5, to = 6),
    	AutoMigration(from = 6, to = 7),
    ],
)
abstract class JournalDatabase : RoomDatabase() {

    abstract fun notebookDao(): NotebookDao
    abstract fun pageDao(): PageDao
    abstract fun agendaDao(): AgendaDao
    abstract fun stickerDao(): StickerDao
    abstract fun syncDao(): SyncDao

    companion object {
        fun build(context: Context): JournalDatabase =
            Room.databaseBuilder(context, JournalDatabase::class.java, "journal.db").build()
    }
}
