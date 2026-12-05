package com.tiar.journal.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Notebook covers are physical objects, so they keep the same color in light and dark mode.
@Immutable
data class CoverColors(val fill: Color, val title: Color)

object CoverPalette {
    val Ink = CoverColors(fill = Color(0xFF2E2B28), title = Color(0xFFEDE6D8))
    val Sage = CoverColors(fill = Color(0xFF5F6B57), title = Color(0xFFF7F2E8))
    val Rose = CoverColors(fill = Color(0xFF8E5E59), title = Color(0xFFF7F2E8))
    val Brass = CoverColors(fill = Color(0xFFB8955C), title = Color(0xFF2B2926))
    val Linen = CoverColors(fill = Color(0xFFE9E1D2), title = Color(0xFF2B2926))

    // Darkens the spine and the elastic band on any cover color.
    val shade = Color(0x33000000)
}
