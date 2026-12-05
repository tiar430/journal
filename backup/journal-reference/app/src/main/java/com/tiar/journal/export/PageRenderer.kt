package com.tiar.journal.export

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.tiar.journal.data.repo.Block
import com.tiar.journal.data.repo.BlockType
import com.tiar.journal.data.repo.Sticker
import com.tiar.journal.designsystem.DefaultJournalTypography
import com.tiar.journal.designsystem.LightJournalColors
import com.tiar.journal.designsystem.PageBackground
import com.tiar.journal.designsystem.Space
import com.tiar.journal.designsystem.drawBrassOrnament
import com.tiar.journal.designsystem.drawPagePattern
import com.tiar.journal.designsystem.drawPageTint
import com.tiar.journal.editor.drawCheckCircle
import com.tiar.journal.editor.styledText
import com.tiar.journal.photos.PhotoStore
import com.tiar.journal.stickers.drawSticker
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

// Everything an export needs from the editor, copied at the moment you tap Share.
data class PrintPage(
    val title: String,
    val background: PageBackground,
    val blocks: List<Block>,
    val stickers: List<Sticker>,
)

// A page measured at one width and density, in pixels.
// breaks are the gaps between blocks, where a PDF may start a new sheet.
class PageLayout(
    val width: Int,
    val height: Int,
    val density: Density,
    val page: PrintPage,
    val steps: List<DrawScope.() -> Unit>,
    val breaks: List<Float>,
)

// Lays a page out the way the editor does, then draws it with plain drawing calls.
// The same drawing fills a PNG bitmap and a PDF page.
class PageRenderer(context: Context, private val photos: PhotoStore) {
    private val fonts = createFontFamilyResolver(context)
    // Exports are always on light paper, the way they print.
    private val colors = LightJournalColors
    private val type = DefaultJournalTypography

    fun layout(page: PrintPage, widthDp: Float, density: Density): PageLayout {
        // The phone language, so line breaks follow its rules.
        val locales = LocaleList(Locale.getDefault().toLanguageTag())
        val measurer = TextMeasurer(fonts, locales, density, LayoutDirection.Ltr)
        fun px(value: Float) = value * density.density
        val width = px(widthDp)
        val side = px(Space.xl.value)
        val column = width - side * 2
        val steps = mutableListOf<DrawScope.() -> Unit>()
        val breaks = mutableListOf<Float>()

        var y = px(Space.md.value)
        val title = measurer.measure(
            page.title,
            type.display.copy(color = colors.ink),
            constraints = Constraints(maxWidth = column.toInt()),
        )
        val titleTop = y
        steps += { drawText(title, topLeft = Offset(side, titleTop)) }
        y += title.size.height + px(Space.lg.value)
        breaks += y

        for (block in page.blocks) {
            when (block.type) {
                BlockType.Divider -> {
                    // 2 paddings of 12 dp around a 12 dp ornament, then 4 dp, as in the editor.
                    val top = y + px(Space.md.value * 2)
                    val left = side + (column - px(72f)) / 2
                    steps += { inset(left, top, size.width - left - px(72f), size.height - top - px(12f)) { drawBrassOrnament(colors.brass) } }
                    y += px(Space.md.value * 4 + 12f + Space.xs.value)
                }
                BlockType.Photo -> {
                    y += px(Space.sm.value)
                    val image = loadPhoto(block.text, column.toInt())
                    if (image != null) {
                        val height = column * image.height / image.width
                        val top = y
                        val frame = Path().apply {
                            addRoundRect(RoundRect(Rect(side, top, side + column, top + height), CornerRadius(px(Space.md.value))))
                        }
                        steps += {
                            clipPath(frame) {
                                drawImage(
                                    image,
                                    dstOffset = IntOffset(side.roundToInt(), top.roundToInt()),
                                    dstSize = IntSize(column.roundToInt(), height.roundToInt()),
                                )
                            }
                        }
                        y += height
                    }
                    y += px(Space.sm.value)
                }
                else -> y = textBlock(block, measurer, steps, y, side, column, ::px)
            }
            breaks += y
        }
        y += px(Space.xl.value)

        // A sticker can sit below the last block. The page grows to keep it whole.
        val stickerBottom = page.stickers.maxOfOrNull { (it.y + it.size / 2) * width } ?: 0f
        val height = max(y, stickerBottom)
        return PageLayout(width.roundToInt(), ceil(height).toInt(), density, page, steps, breaks)
    }

    // Heading, text, checklist item or bullet. Returns where the next block starts.
    private fun textBlock(
        block: Block,
        measurer: TextMeasurer,
        steps: MutableList<DrawScope.() -> Unit>,
        start: Float,
        side: Float,
        column: Float,
        px: (Float) -> Float,
    ): Float {
        val top = start + px(if (block.type == BlockType.Heading) Space.lg.value else Space.xs.value)
        val lead = when (block.type) {
            BlockType.Check -> px(22f + Space.md.value)
            BlockType.Bullet -> px(5f + Space.md.value)
            else -> 0f
        }
        val base = if (block.type == BlockType.Heading) type.headline else type.body
        val style = if (block.type == BlockType.Check && block.checked) {
            base.copy(color = colors.inkSoft, textDecoration = TextDecoration.LineThrough)
        } else {
            base.copy(color = colors.ink)
        }
        // The editor keeps 32 dp on the right for the grip, so lines wrap at the same words.
        val text = measurer.measure(
            styledText(block.text, block.marks),
            style,
            constraints = Constraints(maxWidth = (column - lead - px(32f)).toInt()),
        )
        steps += {
            when (block.type) {
                BlockType.Check -> {
                    val circleTop = top + px(1f)
                    val fill = if (block.checked) colors.sage else Color.Transparent
                    inset(side, circleTop, size.width - side - px(22f), size.height - circleTop - px(22f)) {
                        drawCheckCircle(block.checked, fill, colors)
                    }
                }
                BlockType.Bullet -> drawCircle(colors.brass, radius = px(2.5f), center = Offset(side + px(2.5f), top + px(12.5f)))
                else -> Unit
            }
            drawText(text, topLeft = Offset(side + lead, top))
        }
        val rowHeight = if (block.type == BlockType.Check) max(text.size.height.toFloat(), px(23f)) else text.size.height.toFloat()
        return top + rowHeight + px(Space.xs.value)
    }

    // Reads a photo at about the width it is drawn, not at its full 2048 px.
    private fun loadPhoto(path: String, width: Int): ImageBitmap? {
        val file = photos.file(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= width) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
    }
}

// Paper, pattern, writing and photos, then the stickers on top.
fun DrawScope.drawPage(layout: PageLayout) {
    val colors = LightJournalColors
    val page = layout.page
    drawRect(colors.paper)
    drawPageTint(page.background, colors)
    drawPagePattern(page.background, colors, gap = 28.dp.toPx(), stroke = 1.dp.toPx())
    layout.steps.forEach { it() }
    for (sticker in page.stickers) {
        val side = size.width * sticker.size
        val left = size.width * sticker.x - side / 2
        val top = size.width * sticker.y - side / 2
        inset(left, top, size.width - left - side, size.height - top - side) {
            rotate(sticker.rotation) { drawSticker(sticker.kind) }
        }
    }
}

// The size a layout fills, for the drawing scope that receives it.
val PageLayout.size: Size get() = Size(width.toFloat(), height.toFloat())

// Splits the page into sheets of sheetHeight. A sheet ends at the last gap between blocks
// in its lower half, so a line of text is not cut in two. With no gap there, it ends at the sheet edge.
fun PageLayout.sheets(sheetHeight: Int): List<ClosedFloatingPointRange<Float>> {
    val sheets = mutableListOf<ClosedFloatingPointRange<Float>>()
    var start = 0f
    while (start < height) {
        val limit = start + sheetHeight
        if (limit >= height) {
            sheets += start..height.toFloat()
            break
        }
        val end = breaks.lastOrNull { it > start + sheetHeight / 2 && it <= limit } ?: limit
        sheets += start..end
        start = end
    }
    return sheets
}
