package org.example.reflexarchkmp

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.example.reflexarchkmp.core.repository.InMemoryNoteRepository
import org.example.reflexarchkmp.core.repository.NoteRepository
import org.example.reflexarchkmp.ui.NoteDetailScreen
import org.example.reflexarchkmp.ui.NotesListScreen

@Composable
fun App(
    onRegisterBackHandler: ((() -> Unit)?) -> Unit = {},
    appViewModel: NoteAppViewModel? = null,
    repository: NoteRepository? = null,
) {
    val model = appViewModel ?: viewModel {
        NoteAppViewModel(repository ?: InMemoryNoteRepository())
    }
    val isDetail = model.isDetail

    LaunchedEffect(isDetail) {
        onRegisterBackHandler(if (isDetail) { { model.dispatch("goBack") } } else null)
    }

    MaterialTheme {
        if (isDetail) {
            NoteDetailScreen(
                state = model.detailState,
                onUpdateTitle = { title ->
                    model.dispatch("UpdateTitle", buildJsonObject { put("title", title) })
                },
                onUpdateBody = { body ->
                    model.dispatch("UpdateBody", buildJsonObject { put("body", body) })
                },
                onSave = { model.dispatch("Save") },
                onDelete = { model.dispatch("Delete") },
                onBack = { model.dispatch("goBack") },
            )
        } else {
            NotesListScreen(
                state = model.listState,
                onCreateNote = { model.dispatch("CreateNote") },
                onOpenNote = { id ->
                    model.dispatch("OpenNote", buildJsonObject { put("noteId", id) })
                },
                onDeleteNote = { id ->
                    model.dispatch("DeleteNote", buildJsonObject { put("noteId", id) })
                },
            )
        }
    }
}
