package com.tiar.journal.navigation

import androidx.navigation3.runtime.NavKey
import com.tiar.journal.designsystem.IconKind
import kotlinx.serialization.Serializable

// Each screen gets a key. Serializable lets Android save the back stack
// when the app is in the background or the Fold opens and closes.
@Serializable data object TodayRoute : NavKey
@Serializable data object CalendarRoute : NavKey
@Serializable data object NotebooksRoute : NavKey
@Serializable data object TemplatesRoute : NavKey

// Screens that need an id carry it inside the key.
@Serializable data class NotebookRoute(val notebookId: String) : NavKey
@Serializable data class PageRoute(val pageId: String) : NavKey
@Serializable data class TemplatePickerRoute(val notebookId: String) : NavKey
@Serializable data class TemplatePreviewRoute(val templateId: String) : NavKey

// The 4 places the navigation bar can take you. slot is the position in the bar,
// slot 2 is the quick action button in the middle.
enum class TopLevel(val route: NavKey, val label: String, val icon: IconKind, val slot: Int) {
    Today(TodayRoute, "Today", IconKind.Today, 0),
    Calendar(CalendarRoute, "Calendar", IconKind.Calendar, 1),
    Notebooks(NotebooksRoute, "Notebooks", IconKind.Notebook, 3),
    Templates(TemplatesRoute, "Templates", IconKind.Templates, 4),
}
