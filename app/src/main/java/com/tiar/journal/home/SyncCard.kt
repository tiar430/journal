package com.tiar.journal.home

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tiar.journal.JournalApp
import com.tiar.journal.data.sync.Account
import com.tiar.journal.data.sync.SyncStatus
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.RuledCard
import com.tiar.journal.designsystem.Space
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Reads the account and the sync status, and hands the buttons their work.
@Composable
fun SyncSection() {
    val app = LocalContext.current.applicationContext as JournalApp
    val account = app.container.account
    val sync = app.container.sync
    val user by account.user.collectAsStateWithLifecycle()
    val status by sync.status.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }

    SyncCard(
        user = user,
        status = status,
        message = message,
        onSignIn = {
            if (activity != null) {
                scope.launch {
                    message = account.signIn(activity)
                    if (account.user.value != null) {
                        sync.startPeriodic()
                        sync.requestSync()
                    }
                }
            }
        },
        onSyncNow = sync::requestSync,
        onSignOut = {
            scope.launch {
                sync.stop()
                account.signOut()
                message = null
            }
        },
    )
}

// The card itself. It only draws what it is given, so a test can show every state.
@Composable
fun SyncCard(
    user: Account.User?,
    status: SyncStatus,
    message: String?,
    onSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type

    RuledCard(Modifier.fillMaxWidth()) {
        BasicText("SYNC", style = type.label.copy(color = colors.inkSoft))
        Spacer(Modifier.height(Space.md))
        if (user == null) {
            BasicText("Keep both phones in step", style = type.headline.copy(color = colors.ink))
            Spacer(Modifier.height(Space.sm))
            BasicText(
                "Sign in with Google to copy your notebooks, pages, stickers, tasks and events to your other phone. Photos stay on the phone that added them.",
                style = type.body.copy(color = colors.inkSoft),
            )
            Spacer(Modifier.height(Space.xl))
            PillButton("Sign in with Google", onClick = onSignIn, modifier = Modifier.fillMaxWidth())
        } else {
            BasicText(
                user.email ?: "Signed in",
                style = type.headline.copy(color = colors.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Space.sm))
            BasicText(
                statusLine(status),
                style = type.body.copy(color = if (status is SyncStatus.Failed) colors.ink else colors.inkSoft),
            )
            Spacer(Modifier.height(Space.xl))
            PillButton(
                "Sync now",
                onClick = onSyncNow,
                enabled = status != SyncStatus.Running,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Space.md))
            PillButton("Sign out", onClick = onSignOut, filled = false, modifier = Modifier.fillMaxWidth())
        }
        message?.let {
            Spacer(Modifier.height(Space.md))
            BasicText(it, style = type.caption.copy(color = colors.ink))
        }
    }
}

private fun statusLine(status: SyncStatus): String = when (status) {
    SyncStatus.Idle -> "Not synced on this phone yet."
    SyncStatus.Running -> "Syncing now."
    is SyncStatus.Done -> "Synced ${whenText(status.at)}."
    is SyncStatus.Failed -> "The last sync failed. ${status.message} It tries again soon."
}

// "at 14:32" today, "on 3 Dec at 14:32" on another day, in the phone's own time format.
private fun whenText(millis: Long): String {
    val time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val clock = time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    return if (time.toLocalDate() == LocalDate.now()) "at $clock" else "on ${time.format(DateTimeFormatter.ofPattern("d MMM"))} at $clock"
}
