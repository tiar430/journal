package com.tiar.journal.photos

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.tiar.journal.JournalApp

// Shows a saved photo. Coil reads the file off the main thread and keeps recent photos in memory.
@Composable
fun PhotoImage(
	path: String,
	modifier: Modifier = Modifier,
	contentScale: ContentScale = ContentScale.FillWidth,
) {
	val app = LocalContext.current.applicationContext as JournalApp
	AsyncImage(
		model = app.container.photos.file(path),
		contentDescription = "Photo",
		modifier = modifier,
		contentScale = contentScale,
	)
}
