package org.example.reflexarchkmp.core.vm

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.example.reflexarchkmp.core.introspection.Introspectable
import org.example.reflexarchkmp.core.introspection.IntrospectionAction
import org.example.reflexarchkmp.core.introspection.IntrospectionNodeData
import org.example.reflexarchkmp.core.model.Note
import org.example.reflexarchkmp.core.repository.NoteRepository
import org.example.reflexarchkmp.core.repository.NoteStorageException

data class NoteSummary(
    val id: String,
    val title: String,
    val preview: String,
    val updatedAt: Long,
)

data class NotesListState(
    val notes: List<NoteSummary> = emptyList(),
    val isEmpty: Boolean = true,
    val errorMessage: String? = null,
)

sealed interface NotesListAction {
    data object CreateNote : NotesListAction
    data class OpenNote(val noteId: String) : NotesListAction
    data class DeleteNote(val noteId: String) : NotesListAction
}

sealed interface NotesListMessage {
    data class ActionMessage(val action: NotesListAction) : NotesListMessage
    data class NotesLoaded(val notes: List<Note>) : NotesListMessage
    data class Error(val message: String) : NotesListMessage
}

class NotesListViewModel(
    private val repository: NoteRepository,
    private val onNavigateToCreate: () -> Unit,
    private val onNavigateToEdit: (String) -> Unit,
) : Introspectable {

    var state: NotesListState = NotesListState()
        private set

    init {
        refresh()
    }

    fun refresh() {
        try {
            val loaded = repository.getAll()
            state = update(state, NotesListMessage.NotesLoaded(loaded))
        } catch (exception: NoteStorageException) {
            showStorageError(exception)
        }
    }

    fun send(action: NotesListAction) {
        when (action) {
            NotesListAction.CreateNote -> onNavigateToCreate()
            is NotesListAction.OpenNote -> {
                try {
                    if (repository.getById(action.noteId) != null) {
                        onNavigateToEdit(action.noteId)
                    } else {
                        state = update(state, NotesListMessage.Error("Note not found: ${action.noteId}"))
                    }
                } catch (exception: NoteStorageException) {
                    showStorageError(exception)
                }
            }
            is NotesListAction.DeleteNote -> {
                try {
                    val deleted = repository.delete(action.noteId)
                    if (deleted) {
                        state = update(state, NotesListMessage.NotesLoaded(repository.getAll()))
                    } else {
                        state = update(state, NotesListMessage.Error("Note not found: ${action.noteId}"))
                    }
                } catch (exception: NoteStorageException) {
                    showStorageError(exception)
                }
            }
        }
    }

    private fun showStorageError(exception: NoteStorageException) {
        state = update(
            state,
            NotesListMessage.Error(exception.message ?: "Unable to access saved notes."),
        )
    }

    private fun update(current: NotesListState, message: NotesListMessage): NotesListState =
        when (message) {
            is NotesListMessage.NotesLoaded -> {
                val summaries = message.notes.map { note ->
                    NoteSummary(
                        id = note.id,
                        title = note.title,
                        preview = note.body.take(80),
                        updatedAt = note.updatedAt,
                    )
                }
                current.copy(
                    notes = summaries,
                    isEmpty = summaries.isEmpty(),
                    errorMessage = null,
                )
            }
            is NotesListMessage.Error -> current.copy(errorMessage = message.message)
            is NotesListMessage.ActionMessage -> current
        }

    override fun introspect(): IntrospectionNodeData = IntrospectionNodeData(
        name = "NotesList",
        state = buildJsonObject {
            put("notes", buildJsonArray {
                state.notes.forEach { note ->
                    add(buildJsonObject {
                        put("id", note.id)
                        put("title", note.title)
                        put("preview", note.preview)
                        put("updatedAt", note.updatedAt)
                    })
                }
            })
            put("isEmpty", state.isEmpty)
            if (state.errorMessage == null) {
                put("errorMessage", JsonNull)
            } else {
                put("errorMessage", JsonPrimitive(state.errorMessage))
            }
        },
        actions = listOf(
            IntrospectionAction("CreateNote"),
            IntrospectionAction("OpenNote", mapOf("noteId" to "string")),
            IntrospectionAction("DeleteNote", mapOf("noteId" to "string")),
        ),
    )

    override fun dispatch(action: String, payload: JsonObject?): Boolean = when (action) {
        "CreateNote" -> {
            send(NotesListAction.CreateNote)
            true
        }
        "OpenNote" -> {
            val noteId = payload?.get("noteId")?.jsonPrimitive?.content ?: return false
            send(NotesListAction.OpenNote(noteId))
            true
        }
        "DeleteNote" -> {
            val noteId = payload?.get("noteId")?.jsonPrimitive?.content ?: return false
            send(NotesListAction.DeleteNote(noteId))
            true
        }
        else -> false
    }
}
