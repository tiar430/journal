package com.tiar.journal.templates

// Filters templates by category and by the words you type.
// Every word must appear in the title, the description or a tag. Case does not matter.
fun List<Template>.search(query: String, category: TemplateCategory?): List<Template> {
    val words = query.lowercase().split(" ").filter { it.isNotBlank() }
    return filter { template ->
        val inCategory = category == null || template.category == category
        val text = (listOf(template.title, template.description) + template.tags).joinToString(" ").lowercase()
        inCategory && words.all { it in text }
    }
}
