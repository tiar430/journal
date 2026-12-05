package com.tiar.journal.templates

import android.content.res.AssetManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Loads the bundled templates from assets once, then serves them from memory.
class TemplateCatalog(private val assets: AssetManager) {
    private val lock = Mutex()
    private var cache: List<Template>? = null

    suspend fun all(): List<Template> = lock.withLock {
        cache ?: withContext(Dispatchers.IO) { read() }.also { cache = it }
    }

    private fun read(): List<Template> {
        // One folder per category. The unit test catches files in any other folder.
        val sources = TemplateCategory.entries.map { it.folder }.flatMap { folder ->
            assets.list("$ROOT/$folder").orEmpty()
                .filter { it.endsWith(".json") }
                .map { name ->
                    val text = assets.open("$ROOT/$folder/$name").bufferedReader().use { it.readText() }
                    TemplateLibrary.Source(folder, name, text)
                }
        }
        val result = TemplateLibrary.load(sources)
        result.problems.forEach { Log.w("Templates", it) }
        return result.templates
    }

    private companion object {
        const val ROOT = "templates"
    }
}
