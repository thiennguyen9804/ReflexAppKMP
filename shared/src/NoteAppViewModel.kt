package org.example.reflexarchkmp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.serialization.json.JsonObject
import org.example.reflexarchkmp.core.introspection.IntrospectionNodeData
import org.example.reflexarchkmp.core.navigation.AppNavigator
import org.example.reflexarchkmp.core.repository.InMemoryNoteRepository
import org.example.reflexarchkmp.ui.NoteDetailUiState
import org.example.reflexarchkmp.ui.NotesListUiState

/**
 * Activity-scoped ViewModel that retains the headless [InMemoryNoteRepository]
 * and [AppNavigator] across Android configuration changes.
 */
class NoteAppViewModel : ViewModel() {
    private val repository = InMemoryNoteRepository()
    private val navigator = AppNavigator(repository)

    private var version by mutableIntStateOf(0)

    val focusedNode: IntrospectionNodeData
        get() {
            // Read Snapshot state so Compose recomposes observers after dispatch().
            version
            return navigator.introspect()
        }

    val isDetail: Boolean
        get() = focusedNode.name == "NoteDetail"

    val listState: NotesListUiState
        get() = NotesListUiState.from(focusedNode.state)

    val detailState: NoteDetailUiState
        get() = NoteDetailUiState.from(focusedNode.state)

    fun dispatch(action: String, payload: JsonObject? = null): Boolean {
        val handled = navigator.dispatch(action, payload)
        if (handled) {
            version++
        }
        return handled
    }
}
