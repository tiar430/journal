package com.tiar.journal.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalJournalColors = staticCompositionLocalOf { LightJournalColors }
val LocalJournalTypography = staticCompositionLocalOf { DefaultJournalTypography }

// Read tokens anywhere with JournalTheme.colors and JournalTheme.type
object JournalTheme {
    val colors: JournalColors
        @Composable @ReadOnlyComposable
        get() = LocalJournalColors.current

    val type: JournalTypography
        @Composable @ReadOnlyComposable
        get() = LocalJournalTypography.current
}

@Composable
fun JournalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkJournalColors else LightJournalColors
    CompositionLocalProvider(
        LocalJournalColors provides colors,
        LocalJournalTypography provides DefaultJournalTypography,
        content = content,
    )
}
