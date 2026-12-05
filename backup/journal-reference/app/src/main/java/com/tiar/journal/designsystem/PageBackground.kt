package com.tiar.journal.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PageBackground { Plain, Ruled, Dots, Grid, Sage, Rose }

// The pattern on a page: lines, dots or a grid. It scrolls with the writing.
fun Modifier.pagePattern(
    background: PageBackground,
    colors: JournalColors,
    step: Dp = 28.dp,
): Modifier = drawBehind { drawPagePattern(background, colors, step.toPx(), 1.dp.toPx()) }

// A soft wash of color over the whole page. It stays still while you scroll.
fun Modifier.pageTint(background: PageBackground, colors: JournalColors): Modifier =
    drawBehind { drawPageTint(background, colors) }

// The pattern itself, gap pixels apart. The editor and the export both draw it with this.
fun DrawScope.drawPagePattern(background: PageBackground, colors: JournalColors, gap: Float, stroke: Float) {
    when (background) {
        PageBackground.Ruled -> {
            var y = gap
            while (y < size.height) {
                drawLine(colors.rule, Offset(0f, y), Offset(size.width, y), stroke)
                y += gap
            }
        }
        PageBackground.Dots -> {
            var y = gap
            while (y < size.height) {
                var x = gap / 2
                while (x < size.width) {
                    drawCircle(colors.inkSoft.copy(alpha = 0.25f), radius = stroke * 1.2f, center = Offset(x, y))
                    x += gap
                }
                y += gap
            }
        }
        PageBackground.Grid -> {
            val line = colors.rule.copy(alpha = 0.8f)
            var y = gap
            while (y < size.height) {
                drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
                y += gap
            }
            var x = gap / 2
            while (x < size.width) {
                drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                x += gap
            }
        }
        else -> Unit
    }
}

fun DrawScope.drawPageTint(background: PageBackground, colors: JournalColors) {
    when (background) {
        PageBackground.Sage -> drawRect(colors.sage.copy(alpha = 0.10f))
        PageBackground.Rose -> drawRect(colors.rose.copy(alpha = 0.12f))
        else -> Unit
    }
}
