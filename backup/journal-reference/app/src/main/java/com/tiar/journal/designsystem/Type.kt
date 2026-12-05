package com.tiar.journal.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tiar.journal.R

// Fraunces is a variable serif. One file holds every weight and optical size.
private fun fraunces(weight: Int, opticalSize: Float) = Font(
    resId = R.font.fraunces,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontWeight(weight),
        FontStyle.Normal,
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("SOFT", 100f),
        FontVariation.Setting("WONK", 0f),
    ),
)

// DM Sans is a variable sans for body text and labels.
private fun dmSans(weight: Int) = Font(
    resId = R.font.dm_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontWeight(weight),
        FontStyle.Normal,
        FontVariation.Setting("opsz", 14f),
    ),
)

val SerifDisplay = FontFamily(fraunces(300, 72f), fraunces(500, 72f))
val SerifText = FontFamily(fraunces(400, 24f), fraunces(600, 24f))
val Sans = FontFamily(dmSans(400), dmSans(500), dmSans(600))

@Immutable
data class JournalTypography(
    val display: TextStyle,  // hero date
    val headline: TextStyle, // page and card titles
    val title: TextStyle,    // section titles inside a page
    val body: TextStyle,     // writing and descriptions
    val label: TextStyle,    // eyebrows and buttons
    val caption: TextStyle,  // small metadata
)

val DefaultJournalTypography = JournalTypography(
    display = TextStyle(
        fontFamily = SerifDisplay,
        fontWeight = FontWeight(300),
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.5).sp,
    ),
    headline = TextStyle(
        fontFamily = SerifDisplay,
        fontWeight = FontWeight(500),
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    title = TextStyle(
        fontFamily = SerifText,
        fontWeight = FontWeight(400),
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    body = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight(400),
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    label = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight(500),
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
    ),
    caption = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight(400),
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)
