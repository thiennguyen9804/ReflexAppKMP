package org.example.reflexarchkmp

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.example.reflexarchkmp.core.navigation.AppNavigator
import org.example.reflexarchkmp.core.repository.InMemoryNoteRepository
import org.example.reflexarchkmp.ui.NoteDetailScreen
import org.example.reflexarchkmp.ui.NoteDetailUiState
import org.example.reflexarchkmp.ui.NotesListScreen
import org.example.reflexarchkmp.ui.NotesListUiState

@Composable
fun App(
    onRegisterBackHandler: ((() -> Unit)?) -> Unit = {},
) {
    val navigator = remember { AppNavigator(InMemoryNoteRepository()) }
    var version by remember { mutableIntStateOf(0) }

    val focused = remember(version) { navigator.introspect() }
    val isDetail = focused.name == "NoteDetail"

    // Map JsonObject state to typed UI state — mapping lives here, never inside screens
    val listState = remember(version) { NotesListUiState.from(focused.state) }
    val detailState = remember(version) { NoteDetailUiState.from(focused.state) }

    fun dispatch(action: String, payload: JsonObject? = null) {
        if (navigator.dispatch(action, payload)) {
            version++
        }
    }

    LaunchedEffect(isDetail) {
        onRegisterBackHandler(if (isDetail) { { dispatch("goBack") } } else null)
    }

    MaterialTheme {
        if (isDetail) {
            NoteDetailScreen(
                state = detailState,
                onUpdateTitle = { title ->
                    dispatch("UpdateTitle", buildJsonObject { put("title", title) })
                },
                onUpdateBody = { body ->
                    dispatch("UpdateBody", buildJsonObject { put("body", body) })
                },
                onSave = { dispatch("Save") },
                onDelete = { dispatch("Delete") },
                onBack = { dispatch("goBack") },
            )
        } else {
            NotesListScreen(
                state = listState,
                onCreateNote = { dispatch("CreateNote") },
                onOpenNote = { id ->
                    dispatch("OpenNote", buildJsonObject { put("noteId", id) })
                },
                onDeleteNote = { id ->
                    dispatch("DeleteNote", buildJsonObject { put("noteId", id) })
                },
            )
        }
    }
}
