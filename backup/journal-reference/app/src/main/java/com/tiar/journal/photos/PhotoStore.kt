package com.tiar.journal.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

// Keeps a copy of every photo you add, inside the app's private folder.
class PhotoStore(context: Context) {
    private val resolver = context.contentResolver
    private val root = context.filesDir

    // The file behind a saved path such as photos/1f3a.jpg.
    fun file(path: String) = File(root, path)

    // Reads the picked photo, shrinks it to 2048 px on its long side and saves it as a JPEG.
    // Returns the saved path, or null when Android cannot read the file as a picture.
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val source = ImageDecoder.createSource(resolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val long = max(info.size.width, info.size.height)
                if (long > MAX_SIDE) {
                    val scale = MAX_SIDE.toFloat() / long
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt(),
                        (info.size.height * scale).roundToInt(),
                    )
                }
                // A software bitmap sits in normal memory, so compress can write it to a file.
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            val path = "photos/${UUID.randomUUID()}.jpg"
            val target = file(path)
            target.parentFile?.mkdirs()
            target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
            bitmap.recycle()
            path
        } catch (e: IOException) {
            null
        }
    }

    private companion object {
        const val MAX_SIDE = 2048
        const val QUALITY = 85
    }
}
