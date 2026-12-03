package com.tiar.journal.export

import java.io.ByteArrayOutputStream
import java.io.OutputStream

// A small PDF writer. Every sheet is one JPEG picture that fills an A4 page.
class ImagePdf {
    private class Sheet(val jpeg: ByteArray, val width: Int, val height: Int)
    private val sheets = mutableListOf<Sheet>()

    fun addSheet(jpeg: ByteArray, width: Int, height: Int) {
        sheets += Sheet(jpeg, width, height)
    }

    // A PDF is numbered objects, then a table of where each one starts, then a trailer.
    fun writeTo(out: OutputStream) {
        val buffer = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()
        fun text(value: String) = buffer.write(value.toByteArray(Charsets.ISO_8859_1))
        fun begin(number: Int) {
            offsets += buffer.size()
            text("$number 0 obj\n")
        }

        text("%PDF-1.4\n")
        begin(1)
        text("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        // Each sheet takes 3 objects: the page, its picture and the drawing command.
        val kids = sheets.indices.joinToString(" ") { "${3 + it * 3} 0 R" }
        begin(2)
        text("<< /Type /Pages /Kids [$kids] /Count ${sheets.size} >>\nendobj\n")
        sheets.forEachIndexed { index, sheet ->
            val page = 3 + index * 3
            begin(page)
            text("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $A4_WIDTH $A4_HEIGHT] ")
            text("/Resources << /XObject << /Im ${page + 1} 0 R >> >> /Contents ${page + 2} 0 R >>\nendobj\n")
            begin(page + 1)
            text("<< /Type /XObject /Subtype /Image /Width ${sheet.width} /Height ${sheet.height} ")
            text("/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${sheet.jpeg.size} >>\nstream\n")
            buffer.write(sheet.jpeg)
            text("\nendstream\nendobj\n")
            // Stretch the picture over the whole page, then draw it.
            val draw = "q $A4_WIDTH 0 0 $A4_HEIGHT 0 0 cm /Im Do Q"
            begin(page + 2)
            text("<< /Length ${draw.length} >>\nstream\n$draw\nendstream\nendobj\n")
        }

        // Every line of the table is exactly 20 bytes, so readers can jump straight to an object.
        val table = buffer.size()
        text("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { text(it.toString().padStart(10, '0') + " 00000 n \n") }
        text("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$table\n%%EOF\n")
        buffer.writeTo(out)
    }

    companion object {
        // A4 in points, 1/72 of an inch.
        const val A4_WIDTH = 595
        const val A4_HEIGHT = 842
    }
}
