package com.tiar.journal.editor

import androidx.compose.foundation.text.input.ExpandPolicy
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

// The 4 kinds of inline formatting. Each has a one letter code for storage.
enum class Mark(val code: String, val style: SpanStyle) {
    Bold("B", SpanStyle(fontWeight = FontWeight.Bold)),
    Italic("I", SpanStyle(fontStyle = FontStyle.Italic)),
    Underline("U", SpanStyle(textDecoration = TextDecoration.Underline)),
    Highlight("H", SpanStyle(background = Color(0x59D9B26F))),
}

// Writes the formatting of a field as short codes, for example B:0:5,I:3:9
fun TextFieldState.marksToString(): String =
    textStyles.getSpanStyles(TextRange(0, text.length))
        .mapNotNull { range ->
            val mark = Mark.entries.firstOrNull { it.style == range.item } ?: return@mapNotNull null
            "${mark.code}:${range.start}:${range.end}"
        }
        .sorted()
        .joinToString(",")

// Reads stored codes into marks with their ranges. Broken, unknown or too long parts are skipped.
fun parseMarks(codes: String, length: Int): List<Pair<Mark, TextRange>> =
    codes.split(",").mapNotNull { part ->
        val bits = part.split(":")
        val mark = Mark.entries.firstOrNull { it.code == bits.getOrNull(0) } ?: return@mapNotNull null
        val start = bits.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        val end = bits.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
        if (start < end && end <= length) mark to TextRange(start, end) else null
    }

// Reads stored codes back into the field.
fun TextFieldState.applyMarks(codes: String) {
    if (codes.isBlank()) return
    edit {
        for ((mark, range) in parseMarks(codes, length)) {
            addStyle(mark.style, range, ExpandPolicy.AtEnd)
        }
    }
    undoState.clearHistory()
}

// The same text with its marks as styled text, for drawing outside the editor.
fun styledText(text: String, codes: String): AnnotatedString = buildAnnotatedString {
    append(text)
    for ((mark, range) in parseMarks(codes, text.length)) {
        addStyle(mark.style, range.start, range.end)
    }
}

// Is the mark on at the cursor, or over the whole selection?
fun TextFieldState.hasMark(mark: Mark): Boolean {
    val selection = selection
    return textStyles.getSpanStyles(TextRange(0, text.length)).any { range ->
        range.item == mark.style &&
            if (selection.collapsed) {
                range.start < selection.start && range.end >= selection.start
            } else {
                range.start <= selection.min && range.end >= selection.max
            }
    }
}

// Turns the mark on or off for the selection. With no selection, it acts on the word at the cursor.
fun TextFieldState.toggleMark(mark: Mark) {
    edit {
        val chosen = if (selection.collapsed) wordAround(asCharSequence(), selection.start) else selection
        if (chosen == null) return@edit
        val start = chosen.min
        val end = chosen.max
        val touching = getSpanStyles(TextRange(0, length)).filter { tracked ->
            val range = tracked.textRange
            tracked.spanStyle == mark.style && range.min <= end && range.max >= start
        }
        val covered = touching.any { tracked ->
            val range = tracked.textRange
            range.min <= start && range.max >= end
        }
        if (covered) {
            // Remove the mark inside the selection and keep it on both sides.
            for (tracked in touching) {
                val range = tracked.textRange
                removeStyle(tracked)
                if (range.min < start) addStyle(mark.style, TextRange(range.min, start), ExpandPolicy.AtEnd)
                if (range.max > end) addStyle(mark.style, TextRange(end, range.max), ExpandPolicy.AtEnd)
            }
        } else {
            // Join the selection with any touching ranges into one range.
            var from = start
            var to = end
            for (tracked in touching) {
                val range = tracked.textRange
                from = minOf(from, range.min)
                to = maxOf(to, range.max)
                removeStyle(tracked)
            }
            addStyle(mark.style, TextRange(from, to), ExpandPolicy.AtEnd)
        }
    }
}

private fun wordAround(text: CharSequence, index: Int): TextRange? {
    var start = index
    var end = index
    while (start > 0 && text[start - 1].isLetterOrDigit()) start--
    while (end < text.length && text[end].isLetterOrDigit()) end++
    return if (start < end) TextRange(start, end) else null
}
