package com.tiar.journal.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tiar.journal.JournalApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Android forgets every alarm when the phone restarts or the app is updated.
// This puts the reminders back, and moves them when the clock or time zone changes.
class RescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val calendar = (context.applicationContext as JournalApp).container.calendar
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                calendar.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
