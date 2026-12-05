package com.tiar.journal

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.tiar.journal.data.db.JournalDatabase
import com.tiar.journal.data.repo.CalendarRepository
import com.tiar.journal.data.repo.NotebookRepository
import com.tiar.journal.data.repo.PageRepository
import com.tiar.journal.data.repo.StickerRepository
import com.tiar.journal.data.sync.Account
import com.tiar.journal.data.sync.SyncManager
import com.tiar.journal.export.PageExporter
import com.tiar.journal.lock.NotebookLock
import com.tiar.journal.photos.PhotoStore
import com.tiar.journal.reminders.ReminderNotifications
import com.tiar.journal.reminders.ReminderScheduler
import com.tiar.journal.templates.TemplateCatalog

// Builds the database and repositories once, for the whole app.
class AppContainer(context: Context) {
    private val database = JournalDatabase.build(context)
    val notebooks = NotebookRepository(database.notebookDao())
    val pages = PageRepository(database.pageDao())
    val templates = TemplateCatalog(context.assets)
    val photos = PhotoStore(context)
    val stickers = StickerRepository(database.stickerDao())
    val exporter = PageExporter(context, photos)
    val lock = NotebookLock(context)
    val reminders = ReminderScheduler(context)
    val calendar = CalendarRepository(database.agendaDao(), database.pageDao(), reminders)
    val account = Account(context)
    val sync = SyncManager(context, database, account, calendar)
}

// Android creates this class before any screen. The manifest points to it.
class JournalApp : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Firebase normally starts itself before this line, so this returns that same app.
        // It also starts Firebase in the screen tests on the VPS, which skip that automatic start.
        FirebaseApp.initializeApp(this)
        ReminderNotifications.createChannel(this)
    }
}
