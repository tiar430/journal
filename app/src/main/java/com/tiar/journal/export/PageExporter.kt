package com.tiar.journal.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.tiar.journal.designsystem.LightJournalColors
import com.tiar.journal.designsystem.drawPageTint
import com.tiar.journal.photos.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.sqrt

enum class ExportFormat(val extension: String, val mime: String) {
    Pdf("pdf", "application/pdf"),
    Png("png", "image/png"),
}

// Turns a page into a PDF or PNG file in the app's cache, ready to share.
class PageExporter(private val context: Context, photos: PhotoStore) {
    private val renderer = PageRenderer(context, photos)
    private val folder = File(context.cacheDir, "exports")

    // widthDp is the page width in the editor, so lines wrap at the same words.
    suspend fun export(page: PrintPage, format: ExportFormat, widthDp: Float, fontScale: Float): File =
        withContext(Dispatchers.Default) {
            folder.mkdirs()
            // Only the newest export is kept. Older ones were shared already.
            folder.listFiles()?.forEach { it.delete() }
            val file = File(folder, "${fileName(page.title)}.${format.extension}")
            when (format) {
                ExportFormat.Pdf -> writePdf(page, widthDp, fontScale, file)
                ExportFormat.Png -> writePng(page, widthDp, fontScale, file)
            }
            file
        }

    // A4 sheets drawn at 1654 pixels across, which is 200 dots per inch on paper.
    private fun writePdf(page: PrintPage, widthDp: Float, fontScale: Float, file: File) {
        val layout = renderer.layout(page, widthDp, Density(PDF_PIXELS / widthDp, fontScale))
        val sheetHeight = layout.width * ImagePdf.A4_HEIGHT / ImagePdf.A4_WIDTH
        val pdf = ImagePdf()
        val paper = LightJournalColors.paper
        for (sheet in layout.sheets(sheetHeight)) {
            val image = ImageBitmap(layout.width, sheetHeight)
            val used = sheet.endInclusive - sheet.start
            CanvasDrawScope().draw(layout.density, LayoutDirection.Ltr, Canvas(image), layout.size) {
                translate(top = -sheet.start) { drawPage(layout) }
                // Below the cut, plain paper. The next sheet starts with what was cut off.
                drawRect(paper, topLeft = Offset(0f, used), size = Size(size.width, sheetHeight - used))
                clipRect(top = used, bottom = sheetHeight.toFloat()) {
                    drawPageTint(page.background, LightJournalColors)
                }
            }
            val jpeg = ByteArrayOutputStream()
            image.asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, jpeg)
            pdf.addSheet(jpeg.toByteArray(), layout.width, sheetHeight)
        }
        file.outputStream().use { pdf.writeTo(it) }
    }

    // 3 pixels per dp, like a sharp phone screen. A very long page gets fewer, to stay under 24 million pixels.
    private fun writePng(page: PrintPage, widthDp: Float, fontScale: Float, file: File) {
        var layout = renderer.layout(page, widthDp, Density(PNG_DENSITY, fontScale))
        val pixels = layout.width.toFloat() * layout.height
        if (pixels > MAX_PIXELS) {
            layout = renderer.layout(page, widthDp, Density(PNG_DENSITY * sqrt(MAX_PIXELS / pixels), fontScale))
        }
        val image = ImageBitmap(layout.width, layout.height)
        CanvasDrawScope().draw(layout.density, LayoutDirection.Ltr, Canvas(image), layout.size) {
            drawPage(layout)
        }
        file.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // The Android share sheet with the file attached. The other app may read only this file.
    fun shareIntent(file: File, format: ExportFormat): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(format.mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, file.name)
    }

    // The page title without the characters Android does not allow in a file name.
    private fun fileName(title: String): String =
        title.replace(Regex("""[\\/:*?"<>|\n]"""), " ").trim().take(MAX_NAME).ifBlank { "Journal page" }

    private companion object {
        const val PDF_PIXELS = 1654f
        const val JPEG_QUALITY = 90
        const val PNG_DENSITY = 3f
        const val MAX_PIXELS = 24_000_000f
        const val MAX_NAME = 60
    }
}
