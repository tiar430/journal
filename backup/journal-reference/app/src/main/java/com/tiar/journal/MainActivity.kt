package com.tiar.journal

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.navigation.AppShell

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            JournalTheme {
                AppShell()
            }
        }
    }

    // The lock counts how long the app was away. elapsedRealtime keeps counting while the phone sleeps.
    override fun onStart() {
        super.onStart()
        val container = (application as JournalApp).container
        container.lock.onReturn(SystemClock.elapsedRealtime())
        // Fetch what your other phone wrote while this one was away.
        container.sync.requestSync()
    }

    override fun onStop() {
        super.onStop()
        val container = (application as JournalApp).container
        container.lock.onLeave(SystemClock.elapsedRealtime())
        // Send what you wrote before the app leaves the screen.
        container.sync.requestSync()
    }
}
