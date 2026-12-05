package com.tiar.journal.templates

import com.tiar.journal.designsystem.PageBackground
import kotlinx.serialization.json.Json

// Reads template files, applies extends and reports every problem.
// It uses no Android code, so the unit test runs it on the VPS without a phone.
object TemplateLibrary {

    // One file: its folder, its file name and its text.
    class Source(val folder: String, val fileName: String, val text: String)

    class Result(val templates: List<Template>, val problems: List<String>)

    // The default Json refuses keys it does not know, so a typo such as "titel" is an error.
    private val json = Json

    fun load(sources: List<Source>): Result {
        val problems = mutableListOf<String>()
        val files = linkedMapOf<String, Pair<Source, TemplateFile>>()
        for (source in sources) {
            val where = "${source.folder}/${source.fileName}"
            val file = try {
                json.decodeFromString<TemplateFile>(source.text)
            } catch (e: IllegalArgumentException) {
                problems += "$where: ${e.message?.lineSequence()?.first()}"
                continue
            }
            if (file.id + ".json" != source.fileName) problems += "$where: id ${file.id} does not match the file name"
            if (file.id in files) problems += "$where: id ${file.id} is used twice"
            files[file.id] = source to file
        }
        val templates = files.values.mapNotNull { (source, file) -> resolve(source, file, files, problems) }
        return Result(
            templates.sortedWith(compareBy({ it.category.ordinal }, { it.title })),
            problems,
        )
    }

    private fun resolve(
        source: Source,
        file: TemplateFile,
        files: Map<String, Pair<Source, TemplateFile>>,
        problems: MutableList<String>,
    ): Template? {
        val where = "${source.folder}/${source.fileName}"
        val category = TemplateCategory.entries.firstOrNull { it.folder == source.folder }
        if (category == null) {
            problems += "$where: unknown folder ${source.folder}"
            return null
        }

        // The extends chain: this file first, then its parent, then the parent's parent.
        val chain = mutableListOf(file)
        var next = file.extends
        while (next != null) {
            val parent = files[next]?.second
            if (parent == null) {
                problems += "$where: extends $next, which does not exist"
                return null
            }
            if (chain.any { it.id == parent.id }) {
                problems += "$where: extends goes in a circle"
                return null
            }
            chain += parent
            next = parent.extends
        }

        // The first file in the chain that sets a field wins.
        fun <T> pick(field: (TemplateFile) -> T?): T? = chain.firstNotNullOfOrNull(field)

        val title = pick { it.title }
        val blocks = pick { it.blocks }.orEmpty()
        val backgroundName = pick { it.background } ?: PageBackground.Plain.name
        val background = PageBackground.entries.firstOrNull { it.name == backgroundName }
        when {
            title.isNullOrBlank() -> problems += "$where: no title"
            blocks.isEmpty() -> problems += "$where: no blocks"
            background == null -> problems += "$where: unknown background $backgroundName"
        }
        if (title.isNullOrBlank() || blocks.isEmpty() || background == null) return null

        val template = Template(
            id = file.id,
            category = category,
            title = title,
            description = pick { it.description }.orEmpty(),
            tags = pick { it.tags }.orEmpty(),
            background = background,
            pageTitle = pick { it.pageTitle }.orEmpty(),
            prompts = pick { it.prompts }.orEmpty(),
            blocks = blocks,
        )
        // A template with a broken placeholder is left out, so fill() never meets one.
        val placeholderProblems = Placeholders.check(template)
        problems += placeholderProblems.map { "$where: $it" }
        return if (placeholderProblems.isEmpty()) template else null
    }
}
