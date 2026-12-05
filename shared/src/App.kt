package org.example.reflexarchkmp

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.example.reflexarchkmp.ui.NoteDetailScreen
import org.example.reflexarchkmp.ui.NotesListScreen

@Composable
fun App(
    onRegisterBackHandler: ((() -> Unit)?) -> Unit = {},
    appViewModel: NoteAppViewModel = viewModel { NoteAppViewModel() },
) {
    val isDetail = appViewModel.isDetail

    LaunchedEffect(isDetail) {
        onRegisterBackHandler(if (isDetail) { { appViewModel.dispatch("goBack") } } else null)
    }

    MaterialTheme {
        if (isDetail) {
            NoteDetailScreen(
                state = appViewModel.detailState,
                onUpdateTitle = { title ->
                    appViewModel.dispatch("UpdateTitle", buildJsonObject { put("title", title) })
                },
                onUpdateBody = { body ->
                    appViewModel.dispatch("UpdateBody", buildJsonObject { put("body", body) })
                },
                onSave = { appViewModel.dispatch("Save") },
                onDelete = { appViewModel.dispatch("Delete") },
                onBack = { appViewModel.dispatch("goBack") },
            )
        } else {
            NotesListScreen(
                state = appViewModel.listState,
                onCreateNote = { appViewModel.dispatch("CreateNote") },
                onOpenNote = { id ->
                    appViewModel.dispatch("OpenNote", buildJsonObject { put("noteId", id) })
                },
                onDeleteNote = { id ->
                    appViewModel.dispatch("DeleteNote", buildJsonObject { put("noteId", id) })
                },
            )
        }
    }
}
