package com.tiar.journal.lock

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tiar.journal.JournalApp
import com.tiar.journal.data.repo.Notebook
import com.tiar.journal.designsystem.IconKind
import com.tiar.journal.designsystem.JournalIcon
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PillButton
import com.tiar.journal.designsystem.Space
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

// A notebook screen, behind the lock of that notebook.
@Composable
fun NotebookGate(notebookId: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val notebooks = (LocalContext.current.applicationContext as JournalApp).container.notebooks
    LockGate(remember(notebookId) { notebooks.observeNotebook(notebookId) }, onBack, content)
}

// A page, behind the lock of the notebook it belongs to.
@Composable
fun PageGate(pageId: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val notebooks = (LocalContext.current.applicationContext as JournalApp).container.notebooks
    LockGate(remember(pageId) { notebooks.observeNotebookOfPage(pageId) }, onBack, content)
}

// Shows the content when the notebook has no lock or you unlocked it, and the locked cover otherwise.
@Composable
private fun LockGate(notebook: Flow<Notebook?>, onBack: () -> Unit, content: @Composable () -> Unit) {
    val lock = (LocalContext.current.applicationContext as JournalApp).container.lock
    val book by notebook.collectAsStateWithLifecycle(initialValue = null)
    // Blank paper for the moment the notebook is still loading.
    val current = book ?: return
    if (current.locked) SecureWindow()
    if (!current.locked || lock.isOpen(current.id)) content() else LockedCover(current, lock, onBack)
}

@Composable
private fun LockedCover(notebook: Notebook, lock: NotebookLock, onBack: () -> Unit) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun tryUnlock() {
        if (activity == null) return
        message = when {
            !lock.available() -> "Set a screen lock in Android Settings to open this notebook."
            lock.confirm(activity, notebook.id, "Unlock ${notebook.title}") -> null
            else -> "Still locked. Tap Unlock to try again."
        }
    }

    // The prompt opens by itself when you arrive.
    LaunchedEffect(notebook.id) { tryUnlock() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Space.xl, vertical = Space.sm),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(interactionSource = null, indication = null, onClick = onBack)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.CenterStart,
        ) {
            JournalIcon(IconKind.Back, colors.ink, size = 22.dp)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            JournalIcon(IconKind.Lock, colors.brass, size = 40.dp)
            Spacer(Modifier.height(Space.lg))
            BasicText(notebook.title, style = type.headline.copy(color = colors.ink, textAlign = TextAlign.Center))
            Spacer(Modifier.height(Space.xs))
            BasicText("This notebook is locked", style = type.body.copy(color = colors.inkSoft))
            Spacer(Modifier.height(Space.xl))
            PillButton("Unlock", onClick = { scope.launch { tryUnlock() } })
            message?.let {
                Spacer(Modifier.height(Space.md))
                BasicText(it, style = type.caption.copy(color = colors.inkSoft, textAlign = TextAlign.Center))
            }
        }
    }
}

// How many screens asked for a hidden window. Two overlap for a moment while one slides in.
private var secureScreens = 0

// Keeps the window out of screenshots, screen recording and the recent apps view.
@Composable
private fun SecureWindow() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        secureScreens++
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            secureScreens--
            if (secureScreens == 0) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
