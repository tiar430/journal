package com.tiar.journal.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IconKind { Today, Calendar, Notebook, Templates, Plus, Page, Task, BrainDump, Back, Bullet, Divider, Trash, Paper, Grip, Search, Bell, Photo, Sticker, Share, Lock, Unlock }

// Thin line icons drawn on a 24 x 24 grid, so they scale to any size.
@Composable
fun JournalIcon(
    kind: IconKind,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Canvas(modifier.size(size)) {
        val unit = this.size.minDimension / 24f
        fun u(value: Float) = value * unit
        val width = 1.5.dp.toPx()
        val outline = Stroke(width = width, cap = StrokeCap.Round)

        when (kind) {
            IconKind.Today -> {
                drawCircle(tint, radius = u(4.5f), center = center, style = outline)
                for (i in 0 until 8) {
                    val angle = i * PI.toFloat() / 4f
                    val start = Offset(center.x + u(7.5f) * cos(angle), center.y + u(7.5f) * sin(angle))
                    val end = Offset(center.x + u(9.5f) * cos(angle), center.y + u(9.5f) * sin(angle))
                    drawLine(tint, start, end, width, StrokeCap.Round)
                }
            }
            IconKind.Calendar -> {
                drawRoundRect(tint, Offset(u(3.5f), u(5f)), Size(u(17f), u(15.5f)), CornerRadius(u(2.5f)), style = outline)
                drawLine(tint, Offset(u(3.5f), u(10f)), Offset(u(20.5f), u(10f)), width)
                drawLine(tint, Offset(u(8f), u(3f)), Offset(u(8f), u(7f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(16f), u(3f)), Offset(u(16f), u(7f)), width, StrokeCap.Round)
            }
            IconKind.Notebook -> {
                drawRoundRect(tint, Offset(u(5f), u(3.5f)), Size(u(14f), u(17f)), CornerRadius(u(2f)), style = outline)
                drawLine(tint, Offset(u(8.5f), u(3.5f)), Offset(u(8.5f), u(20.5f)), width)
                drawLine(tint, Offset(u(11.5f), u(8f)), Offset(u(16f), u(8f)), width, StrokeCap.Round)
            }
            IconKind.Templates -> {
                for (row in 0..1) {
                    for (col in 0..1) {
                        val topLeft = Offset(u(4f + col * 9f), u(4f + row * 9f))
                        drawRoundRect(tint, topLeft, Size(u(7f), u(7f)), CornerRadius(u(1.8f)), style = outline)
                    }
                }
            }
            IconKind.Plus -> {
                drawLine(tint, Offset(u(12f), u(5f)), Offset(u(12f), u(19f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(5f), u(12f)), Offset(u(19f), u(12f)), width, StrokeCap.Round)
            }
            IconKind.Page -> {
                drawRoundRect(tint, Offset(u(5.5f), u(3.5f)), Size(u(13f), u(17f)), CornerRadius(u(2f)), style = outline)
                drawLine(tint, Offset(u(9f), u(9f)), Offset(u(15f), u(9f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(9f), u(12.5f)), Offset(u(15f), u(12.5f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(9f), u(16f)), Offset(u(12.5f), u(16f)), width, StrokeCap.Round)
            }
            IconKind.Task -> {
                drawCircle(tint, radius = u(8f), center = center, style = outline)
                drawLine(tint, Offset(u(8.5f), u(12.2f)), Offset(u(11f), u(14.7f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(11f), u(14.7f)), Offset(u(15.8f), u(9.6f)), width, StrokeCap.Round)
            }
            IconKind.BrainDump -> {
                drawLine(tint, Offset(u(4f), u(7f)), Offset(u(20f), u(7f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(4f), u(12f)), Offset(u(16f), u(12f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(4f), u(17f)), Offset(u(11f), u(17f)), width, StrokeCap.Round)
                drawCircle(tint, radius = u(1.2f), center = Offset(u(18.5f), u(17f)))
            }
            IconKind.Back -> {
                drawLine(tint, Offset(u(15f), u(5f)), Offset(u(8f), u(12f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(8f), u(12f)), Offset(u(15f), u(19f)), width, StrokeCap.Round)
            }
            IconKind.Bullet -> {
                for (y in listOf(7f, 12f, 17f)) {
                    drawCircle(tint, radius = u(1.3f), center = Offset(u(5.5f), u(y)))
                    drawLine(tint, Offset(u(9.5f), u(y)), Offset(u(20f), u(y)), width, StrokeCap.Round)
                }
            }
            IconKind.Divider -> {
                drawLine(tint, Offset(u(3f), u(12f)), Offset(u(8.5f), u(12f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(15.5f), u(12f)), Offset(u(21f), u(12f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(12f), u(9f)), Offset(u(15f), u(12f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(15f), u(12f)), Offset(u(12f), u(15f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(12f), u(15f)), Offset(u(9f), u(12f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(9f), u(12f)), Offset(u(12f), u(9f)), width, StrokeCap.Round)
            }
            IconKind.Trash -> {
                drawLine(tint, Offset(u(4.5f), u(6.5f)), Offset(u(19.5f), u(6.5f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(9.5f), u(6.5f)), Offset(u(10.5f), u(4f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(10.5f), u(4f)), Offset(u(13.5f), u(4f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(13.5f), u(4f)), Offset(u(14.5f), u(6.5f)), width, StrokeCap.Round)
                drawRoundRect(tint, Offset(u(6.5f), u(6.5f)), Size(u(11f), u(13.5f)), CornerRadius(u(1.5f)), style = outline)
                drawLine(tint, Offset(u(10.5f), u(10f)), Offset(u(10.5f), u(16.5f)), width, StrokeCap.Round)
                drawLine(tint, Offset(u(13.5f), u(10f)), Offset(u(13.5f), u(16.5f)), width, StrokeCap.Round)
            }
            IconKind.Paper -> {
                drawRoundRect(tint, Offset(u(5f), u(3.5f)), Size(u(14f), u(17f)), CornerRadius(u(2f)), style = outline)
                for (y in listOf(8.5f, 12f, 15.5f)) {
                    drawLine(tint, Offset(u(8f), u(y)), Offset(u(16f), u(y)), width, StrokeCap.Round)
                }
            }
            IconKind.Grip -> {
                for (x in listOf(9f, 15f)) {
                    for (y in listOf(6f, 12f, 18f)) {
                        drawCircle(tint, radius = u(1.5f), center = Offset(u(x), u(y)))
                    }
                }
            }
            IconKind.Bell -> {
                val bell = Path().apply {
                    moveTo(u(6f), u(17f))
                    lineTo(u(6f), u(11f))
                    cubicTo(u(6f), u(7.5f), u(8.7f), u(5f), u(12f), u(5f))
                    cubicTo(u(15.3f), u(5f), u(18f), u(7.5f), u(18f), u(11f))
                    lineTo(u(18f), u(17f))
                }
                drawPath(bell, tint, style = outline)
                drawLine(tint, Offset(u(4.5f), u(17f)), Offset(u(19.5f), u(17f)), width, StrokeCap.Round)
                drawCircle(tint, radius = u(1.6f), center = Offset(u(12f), u(20f)))
            }
            IconKind.Photo -> {
                drawRoundRect(tint, Offset(u(3.5f), u(5f)), Size(u(17f), u(14f)), CornerRadius(u(2.5f)), style = outline)
                drawCircle(tint, radius = u(1.6f), center = Offset(u(15.5f), u(9.5f)), style = outline)
                val hills = Path().apply {
                    moveTo(u(3.5f), u(16.5f))
                    lineTo(u(8.5f), u(11.5f))
                    lineTo(u(13f), u(16f))
                    lineTo(u(15.5f), u(13.5f))
                    lineTo(u(20.5f), u(17.5f))
                }
                drawPath(hills, tint, style = outline)
            }
            IconKind.Sticker -> {
                // A square sticker with its bottom right corner peeling up.
                val sheet = Path().apply {
                    moveTo(u(4.5f), u(6.5f))
                    quadraticTo(u(4.5f), u(4.5f), u(6.5f), u(4.5f))
                    lineTo(u(17.5f), u(4.5f))
                    quadraticTo(u(19.5f), u(4.5f), u(19.5f), u(6.5f))
                    lineTo(u(19.5f), u(13.5f))
                    lineTo(u(13.5f), u(19.5f))
                    lineTo(u(6.5f), u(19.5f))
                    quadraticTo(u(4.5f), u(19.5f), u(4.5f), u(17.5f))
                    close()
                }
                drawPath(sheet, tint, style = outline)
                val peel = Path().apply {
                    moveTo(u(19.5f), u(13.5f))
                    lineTo(u(15.5f), u(13.5f))
                    quadraticTo(u(13.5f), u(13.5f), u(13.5f), u(15.5f))
                    lineTo(u(13.5f), u(19.5f))
                }
                drawPath(peel, tint, style = outline)
            }
            IconKind.Share -> {
                // An open tray with an arrow rising out of it.
                val tray = Path().apply {
                    moveTo(u(8f), u(10.5f))
                    lineTo(u(6.5f), u(10.5f))
                    quadraticTo(u(5f), u(10.5f), u(5f), u(12f))
                    lineTo(u(5f), u(18.5f))
                    quadraticTo(u(5f), u(20f), u(6.5f), u(20f))
                    lineTo(u(17.5f), u(20f))
                    quadraticTo(u(19f), u(20f), u(19f), u(18.5f))
                    lineTo(u(19f), u(12f))
                    quadraticTo(u(19f), u(10.5f), u(17.5f), u(10.5f))
                    lineTo(u(16f), u(10.5f))
                }
                drawPath(tray, tint, style = outline)
                drawLine(tint, Offset(u(12f), u(14.5f)), Offset(u(12f), u(3.5f)), width, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(u(8.5f), u(7f))
                    lineTo(u(12f), u(3.5f))
                    lineTo(u(15.5f), u(7f))
                }
                drawPath(head, tint, style = outline)
            }
            IconKind.Lock, IconKind.Unlock -> {
                // A padlock. Unlock leaves the right side of the shackle out of the body.
                drawRoundRect(tint, Offset(u(5f), u(10.5f)), Size(u(14f), u(10f)), CornerRadius(u(2f)), style = outline)
                val shackle = Path().apply {
                    moveTo(u(8f), u(10.5f))
                    lineTo(u(8f), u(7.5f))
                    arcTo(Rect(u(8f), u(3.5f), u(16f), u(11.5f)), 180f, 180f, false)
                    if (kind == IconKind.Lock) lineTo(u(16f), u(10.5f))
                }
                drawPath(shackle, tint, style = outline)
                drawCircle(tint, radius = u(1.3f), center = Offset(u(12f), u(15.5f)))
            }
            IconKind.Search -> {
                drawCircle(tint, radius = u(6.5f), center = Offset(u(10.5f), u(10.5f)), style = outline)
                drawLine(tint, Offset(u(15.5f), u(15.5f)), Offset(u(20f), u(20f)), width, StrokeCap.Round)
            }
        }
    }
}
