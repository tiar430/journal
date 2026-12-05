package com.tiar.journal.templates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.Locale

// Checks every template file in the app. A broken file fails ./gradlew testDebugUnitTest.
class TemplateFilesTest {

    // Tests run inside the app folder, so this path points at the real assets.
    private val root = File("src/main/assets/templates")

    private fun sources(): List<TemplateLibrary.Source> =
        root.listFiles().orEmpty().filter { it.isDirectory }.flatMap { folder ->
            folder.listFiles().orEmpty().filter { it.extension == "json" }.map { file ->
                TemplateLibrary.Source(folder.name, file.name, file.readText())
            }
        }

    @Test
    fun everyTemplateIsValid() {
        val sources = sources()
        val result = TemplateLibrary.load(sources)
        assertEquals("Problems:\n" + result.problems.joinToString("\n"), emptyList<String>(), result.problems)
        assertEquals(sources.size, result.templates.size)
        assertEquals(210, result.templates.size)
    }

    @Test
    fun everyCategoryHasTemplates() {
        val templates = TemplateLibrary.load(sources()).templates
        for (category in TemplateCategory.entries) {
            val count = templates.count { it.category == category }
            println("${category.folder}: $count")
            assertTrue("${category.folder} has $count", count >= 50)
        }
        // Every folder on disk is a category, so no file is skipped on the phone.
        val folders = root.listFiles().orEmpty().filter { it.isDirectory }.map { it.name }.toSet()
        assertEquals(TemplateCategory.entries.map { it.folder }.toSet(), folders)
    }

    @Test
    fun extendsTakesTheParentsBlocks() {
        val templates = TemplateLibrary.load(sources()).templates
        val gratitude = templates.first { it.id == "gratitude" }
        val base = templates.first { it.id == "guided-base" }
        assertEquals(base.blocks, gratitude.blocks)
        assertEquals("Three things I am grateful for", gratitude.prompts.first())
    }

    @Test
    fun extendsWorksAcrossTwoLevels() {
        val templates = TemplateLibrary.load(sources()).templates
        val week = templates.first { it.id == "gratitude-week" }
        // Its own pageTitle, the prompts of gratitude, the blocks of guided-base.
        assertEquals("Gratitude, week {{week}}", week.pageTitle)
        assertEquals(templates.first { it.id == "gratitude" }.prompts, week.prompts)
        assertEquals(templates.first { it.id == "guided-base" }.blocks, week.blocks)
    }

    @Test
    fun searchMatchesEveryWord() {
        val templates = TemplateLibrary.load(sources()).templates
        assertEquals(210, templates.search("", null).size)
        assertTrue(templates.search("WEEKLY", null).all { "weekly" in it.tags || "Week" in it.title })
        assertEquals(listOf("weekly-review"), templates.search("weekly review", null).map { it.id })
        assertTrue(templates.search("", TemplateCategory.SelfCare).all { it.category == TemplateCategory.SelfCare })
        assertEquals(emptyList<Template>(), templates.search("xylophone", null))
    }

    @Test
    fun placeholdersFill() {
        val monday = LocalDate.of(2026, 11, 30)
        val prompts = listOf("First", "Second")
        fun fill(text: String) = Placeholders.fill(text, monday, prompts, Locale.ENGLISH)
        assertEquals("Monday, 30 November", fill("{{date}}"))
        assertEquals("Morning, 30 Nov", fill("Morning, {{date:d MMM}}"))
        assertEquals("Week 49", fill("Week {{week}}"))
        assertEquals("Sunday, 6 Dec", fill("{{weekday:7}}"))
        assertEquals("Wed 2", fill("{{weekday:3:EEE d}}"))
        assertEquals("Second", fill("{{prompt:2}}"))
    }

    @Test
    fun brokenFilesAreReported() {
        val broken = listOf(
            TemplateLibrary.Source("planning", "a.json", """{ "id": "a", "titel": "Typo", "blocks": [] }"""),
            TemplateLibrary.Source("planning", "b.json", """{ "id": "b", "title": "B", "blocks": [ { "type": "table" } ] }"""),
            TemplateLibrary.Source("planning", "c.json", """{ "id": "c", "extends": "missing" }"""),
            TemplateLibrary.Source("planning", "d.json", """{ "id": "d", "title": "D", "blocks": [ { "type": "heading", "text": "{{weekday:8}}" } ] }"""),
            TemplateLibrary.Source("planning", "e.json", """{ "id": "wrong", "title": "E", "blocks": [ { "type": "text" } ] }"""),
            TemplateLibrary.Source("planning", "f.json", """{ "id": "f", "title": "F", "background": "Lined", "blocks": [ { "type": "text" } ] }"""),
        )
        val problems = TemplateLibrary.load(broken).problems
        problems.forEach(::println)
        assertEquals(6, problems.size)
        assertTrue(problems.any { "titel" in it })
        assertTrue(problems.any { "table" in it })
        assertTrue(problems.any { "missing" in it })
        assertTrue(problems.any { "1 to 7" in it })
        assertTrue(problems.any { "file name" in it })
        assertTrue(problems.any { "Lined" in it })
    }
}
