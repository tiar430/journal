package com.tiar.journal.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Every color the app may use. Screens read these names, never raw hex values.
@Immutable
data class JournalColors(
    val paper: Color,       // page background
    val paperRaised: Color, // cards that sit on the page
    val ink: Color,         // main text
    val inkSoft: Color,     // secondary text
    val rule: Color,        // ruled lines and dividers
    val brass: Color,       // accent for ornaments and highlights, never body text
    val onBrass: Color,     // icons and text placed on a brass fill
    val rose: Color,        // optional accent, notebook margin line
    val sage: Color,        // optional accent, habits and calm states
    val shadow: Color,      // warm tinted shadow
    val grainAlpha: Float,  // strength of the paper grain overlay
)

val LightJournalColors = JournalColors(
    paper = Color(0xFFF7F2E8),
    paperRaised = Color(0xFFFCF9F3),
    ink = Color(0xFF2B2926),
    inkSoft = Color(0xFF6E685F),
    rule = Color(0xFFE6DFD0),
    brass = Color(0xFFB08D57),
    onBrass = Color(0xFF2B2926),
    rose = Color(0xFFC9A3A0),
    sage = Color(0xFF9DAA94),
    shadow = Color(0x403B2F1E),
    grainAlpha = 0.06f,
)

val DarkJournalColors = JournalColors(
    paper = Color(0xFF1C1B19),
    paperRaised = Color(0xFF252320),
    ink = Color(0xFFEDE6D8),
    inkSoft = Color(0xFFA39C8F),
    rule = Color(0xFF36322C),
    brass = Color(0xFFCFAE76),
    onBrass = Color(0xFF1C1B19),
    rose = Color(0xFFB88E8B),
    sage = Color(0xFF8E9B86),
    shadow = Color(0x99000000),
    grainAlpha = 0.08f,
)
