package com.tiar.journal.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tiar.journal.JournalApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Runs when a reminder alarm goes off, and when you tap Done on the notification.
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.data?.lastPathSegment ?: return
        val calendar = (context.applicationContext as JournalApp).container.calendar
        // goAsync keeps the receiver alive while the database answers, up to about 10 seconds.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_FIRE -> {
                        val item = calendar.reminderItem(itemId)
                        if (item != null) ReminderNotifications.show(context, item)
                    }
                    ACTION_DONE -> {
                        calendar.setDone(itemId, true)
                        ReminderNotifications.cancel(context, itemId)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.tiar.journal.REMINDER_FIRE"
        const val ACTION_DONE = "com.tiar.journal.REMINDER_DONE"
    }
}
