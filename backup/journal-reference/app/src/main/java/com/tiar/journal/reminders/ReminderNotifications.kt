package com.tiar.journal.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tiar.journal.MainActivity
import com.tiar.journal.R
import com.tiar.journal.data.db.AgendaEntity
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

object ReminderNotifications {
    const val CHANNEL = "reminders"

    // Android needs the channel before the first notification. Creating it again does nothing.
    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Tasks and events you asked to be reminded of"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, item: AgendaEntity) {
        val manager = NotificationManagerCompat.from(context)
        // Off when you said no to notifications. Then there is nothing to show.
        if (!manager.areNotificationsEnabled()) return

        val time = item.startMinute?.let {
            LocalTime.of(it / 60, it % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        }
        val text = when {
            item.kind == "Event" && time != null -> "Event at $time"
            item.kind == "Event" -> "Event today"
            time != null -> "Task at $time"
            else -> "Task for today"
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(item.title)
            .setContentText(text)
            .setCategory(if (item.kind == "Event") NotificationCompat.CATEGORY_EVENT else NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
        if (item.kind == "Task") {
            val done = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, ReminderReceiver::class.java)
                    .setAction(ReminderReceiver.ACTION_DONE)
                    .setData(Uri.parse("journal://reminder/${item.id}")),
                PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Done", done)
        }
        manager.notify(item.id.hashCode(), builder.build())
    }

    fun cancel(context: Context, itemId: String) {
        NotificationManagerCompat.from(context).cancel(itemId.hashCode())
    }
}
