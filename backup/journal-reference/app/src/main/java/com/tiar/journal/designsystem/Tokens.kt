package com.tiar.journal.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

// Spacing on a 4 dp grid. Use these instead of typing numbers in screens.
object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

object Radius {
    val card = 24.dp
    val chip = 12.dp
}

// Motion: slow ease out for entrances, soft spring for touch feedback.
object Motion {
    val CalmEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> gentle(delayMillis: Int = 0): TweenSpec<T> =
        tween(durationMillis = 700, delayMillis = delayMillis, easing = CalmEasing)

    fun <T> press(): SpringSpec<T> =
        spring(dampingRatio = 0.55f, stiffness = 500f)
}
