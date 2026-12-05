package com.tiar.journal.designsystem

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private const val GRAIN_SIZE = 256

// Builds a 256 x 256 tile of random light and dark specks, each 2 x 2 pixels.
private fun grainBitmap(seed: Int): ImageBitmap {
    val random = Random(seed)
    val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE)
    for (y in 0 until GRAIN_SIZE step 2) {
        for (x in 0 until GRAIN_SIZE step 2) {
            val alpha = random.nextInt(256)
            val shade = if (random.nextBoolean()) 0xFFFFFF else 0x000000
            val pixel = (alpha shl 24) or shade
            pixels[y * GRAIN_SIZE + x] = pixel
            pixels[y * GRAIN_SIZE + x + 1] = pixel
            pixels[(y + 1) * GRAIN_SIZE + x] = pixel
            pixels[(y + 1) * GRAIN_SIZE + x + 1] = pixel
        }
    }
    return Bitmap
        .createBitmap(pixels, GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}

// The tile is created once and repeated across the whole screen.
@Composable
fun rememberGrainBrush(): ShaderBrush = remember {
    ShaderBrush(ImageShader(grainBitmap(seed = 27), TileMode.Repeated, TileMode.Repeated))
}

// Full screen paper: base color plus grain.
@Composable
fun PaperSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JournalTheme.colors
    val grain = rememberGrainBrush()
    Box(
        modifier = modifier
            .background(colors.paper)
            .drawBehind { drawRect(brush = grain, alpha = colors.grainAlpha) },
        content = content,
    )
}

// A raised notebook card with ruled lines and a margin line.
@Composable
fun RuledCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = JournalTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    Column(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = colors.shadow,
                spotColor = colors.shadow,
            )
            .clip(shape)
            .background(colors.paperRaised)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val step = 28.dp.toPx()
                var y = step * 2
                while (y < size.height) {
                    drawLine(colors.rule, Offset(0f, y), Offset(size.width, y), stroke)
                    y += step
                }
                val margin = 24.dp.toPx()
                drawLine(colors.rose.copy(alpha = 0.55f), Offset(margin, 0f), Offset(margin, size.height), stroke)
            }
            .padding(start = 40.dp, end = Space.xl, top = Space.xl, bottom = Space.xl),
        content = content,
    )
}
