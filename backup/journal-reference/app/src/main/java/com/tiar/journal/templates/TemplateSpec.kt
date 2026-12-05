package com.tiar.journal.templates

import com.tiar.journal.designsystem.PageBackground
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// One JSON file in assets/templates/<folder>/<id>.json, exactly as written.
// A field left out is taken from the template named in extends.
@Serializable
data class TemplateFile(
    val id: String,
    val extends: String? = null,
    val title: String? = null,
    val description: String? = null,
    val tags: List<String>? = null,
    val background: String? = null,
    val pageTitle: String? = null,
    val prompts: List<String>? = null,
    val blocks: List<BlockSpec>? = null,
)

// One block in a template. The "type" key in the JSON picks the class.
@Serializable
sealed interface BlockSpec {
    @Serializable
    @SerialName("heading")
    data class Heading(val text: String) : BlockSpec

    @Serializable
    @SerialName("text")
    data class Text(val text: String = "") : BlockSpec

    @Serializable
    @SerialName("check")
    data class Check(val text: String = "") : BlockSpec

    @Serializable
    @SerialName("bullet")
    data class Bullet(val text: String = "") : BlockSpec

    @Serializable
    @SerialName("divider")
    data object Divider : BlockSpec
}

// The words inside a block, or null for a divider.
val BlockSpec.text: String?
    get() = when (this) {
        is BlockSpec.Heading -> text
        is BlockSpec.Text -> text
        is BlockSpec.Check -> text
        is BlockSpec.Bullet -> text
        BlockSpec.Divider -> null
    }

// Each folder under assets/templates is one category.
enum class TemplateCategory(val folder: String, val label: String, val short: String) {
    Planning("planning", "Planning and to-do", "Planning"),
    SelfCare("self-care", "Self-care and reflection", "Self-care"),
    QuickNotes("quick-notes", "Quick notes", "Notes"),
}

// A template after extends is applied. Every field has a value.
data class Template(
    val id: String,
    val category: TemplateCategory,
    val title: String,
    val description: String,
    val tags: List<String>,
    val background: PageBackground,
    val pageTitle: String,
    val prompts: List<String>,
    val blocks: List<BlockSpec>,
)
