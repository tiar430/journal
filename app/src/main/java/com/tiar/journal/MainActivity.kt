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
    	(application as JournalApp).container.lock.onReturn(SystemClock.elapsedRealtime())
    }

    override fun onStop() {
    	super.onStop()
    	(application as JournalApp).container.lock.onLeave(SystemClock.elapsedRealtime())
    }
}
