package com.tiar.journal.stickers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.StickerKind
import com.tiar.journal.designsystem.Space
import kotlin.math.cos
import kotlin.math.sin

// Printed colours. A sticker keeps them in dark mode, like a real sticker on dark paper.
private val Edge = Color(0xFFFFFCF5)
private val Shade = Color(0x33000000)
private val Rose = Color(0xFFCB8A8A)
private val Brass = Color(0xFFC39A5B)
private val Gold = Color(0xFFE2B65A)
private val Butter = Color(0xFFF3D98E)
private val Sage = Color(0xFF8FA285)
private val Moss = Color(0xFF66785E)

// One sticker, drawn to fill the space it gets. Shapes sit on a 24 by 24 grid like the icons.
@Composable
fun StickerArt(kind: StickerKind, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawSticker(kind) }
}

// The drawing itself. The page export calls it too, with the size of each sticker.
fun DrawScope.drawSticker(kind: StickerKind) {
    val unit = size.minDimension / 24f
    fun u(value: Float) = value * unit

    // A soft shadow, then the white edge of a die-cut sticker, then the colour on top.
    fun cutOut(shape: Path, fill: Color) {
        val edge = Stroke(width = u(3f), join = StrokeJoin.Round)
        translate(top = u(0.6f)) { drawPath(shape, Shade, style = edge) }
        drawPath(shape, Edge, style = edge)
        drawPath(shape, fill)
    }

    // Points alternate between the outer and the inner radius, starting at the top.
    fun burst(points: Int, outer: Float, inner: Float) = Path().apply {
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = Math.toRadians(-90.0 + i * 180.0 / points)
            val x = u(12f + radius * cos(angle).toFloat())
            val y = u(12f + radius * sin(angle).toFloat())
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    fun circle(x: Float, y: Float, radius: Float) = Path().apply {
        addOval(Rect(Offset(u(x), u(y)), u(radius)))
    }

    when (kind) {
        StickerKind.Heart -> cutOut(
            Path().apply {
                moveTo(u(12f), u(20.5f))
                cubicTo(u(5f), u(15.5f), u(2.5f), u(11.5f), u(4.5f), u(7.8f))
                cubicTo(u(6.3f), u(4.6f), u(10.2f), u(4.8f), u(12f), u(7.6f))
                cubicTo(u(13.8f), u(4.8f), u(17.7f), u(4.6f), u(19.5f), u(7.8f))
                cubicTo(u(21.5f), u(11.5f), u(19f), u(15.5f), u(12f), u(20.5f))
                close()
            },
            Rose,
        )
        StickerKind.Star -> cutOut(burst(5, 9f, 3.9f), Brass)
        StickerKind.Sun -> {
            cutOut(burst(12, 9.5f, 7.2f), Gold)
            drawCircle(Butter, radius = u(5f), center = Offset(u(12f), u(12f)))
        }
        StickerKind.Flower -> {
            val petals = Path()
            for (i in 0 until 5) {
                val angle = Math.toRadians(-90.0 + i * 72.0)
                petals.addOval(Rect(Offset(u(12f + 4.6f * cos(angle).toFloat()), u(12f + 4.6f * sin(angle).toFloat())), u(4f)))
            }
            cutOut(petals, Rose)
            drawCircle(Gold, radius = u(3f), center = Offset(u(12f), u(12f)))
        }
        StickerKind.Leaf -> {
            cutOut(
                Path().apply {
                    moveTo(u(4.5f), u(19.5f))
                    cubicTo(u(4.5f), u(10f), u(10f), u(4.5f), u(19.5f), u(4.5f))
                    cubicTo(u(19.5f), u(14f), u(14f), u(19.5f), u(4.5f), u(19.5f))
                    close()
                },
                Sage,
            )
            drawLine(Moss, Offset(u(6.5f), u(17.5f)), Offset(u(15f), u(9f)), u(1.2f), StrokeCap.Round)
        }
        StickerKind.Moon -> {
            // A big circle minus a smaller one leaves a crescent.
            val moon = Path().apply { op(circle(11f, 12.5f, 8.5f), circle(16f, 8.5f, 7f), PathOperation.Difference) }
            cutOut(moon, Brass)
        }
        StickerKind.Sparkle -> cutOut(
            Path().apply {
                moveTo(u(12f), u(2.5f))
                cubicTo(u(12.8f), u(8.8f), u(15.2f), u(11.2f), u(21.5f), u(12f))
                cubicTo(u(15.2f), u(12.8f), u(12.8f), u(15.2f), u(12f), u(21.5f))
                cubicTo(u(11.2f), u(15.2f), u(8.8f), u(12.8f), u(2.5f), u(12f))
                cubicTo(u(8.8f), u(11.2f), u(11.2f), u(8.8f), u(12f), u(2.5f))
                close()
            },
            Gold,
        )
        StickerKind.Check -> {
            cutOut(circle(12f, 12f, 9f), Sage)
            val tick = Path().apply {
                moveTo(u(7.8f), u(12.4f))
                lineTo(u(10.8f), u(15.4f))
                lineTo(u(16.4f), u(9.2f))
            }
            drawPath(tick, Edge, style = Stroke(width = u(2.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

// All stickers in one row. Tap one to put it on the page.
@Composable
fun StickerTray(onPick: (StickerKind) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Space.md)
            .padding(bottom = Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        StickerKind.entries.forEach { kind ->
            StickerArt(
                kind = kind,
                modifier = Modifier
                    .size(40.dp)
                    .clickable(interactionSource = null, indication = null) { onPick(kind) }
                    .padding(Space.xs)
                    .semantics { contentDescription = "${kind.name} sticker" },
            )
        }
    }
}
