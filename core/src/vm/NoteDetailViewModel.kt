package org.example.reflexarchkmp.core.vm

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.example.reflexarchkmp.core.introspection.Introspectable
import org.example.reflexarchkmp.core.introspection.IntrospectionAction
import org.example.reflexarchkmp.core.introspection.IntrospectionNodeData
import org.example.reflexarchkmp.core.repository.NoteRepository
import org.example.reflexarchkmp.core.repository.NoteStorageException

data class NoteDetailState(
    val noteId: String? = null,
    val title: String = "",
    val body: String = "",
    val hasUnsavedChanges: Boolean = false,
    val isNewNote: Boolean = true,
    val errorMessage: String? = null,
)

sealed interface NoteDetailAction {
    data class UpdateTitle(val title: String) : NoteDetailAction
    data class UpdateBody(val body: String) : NoteDetailAction
    data object Save : NoteDetailAction
    data object Delete : NoteDetailAction
}

sealed interface NoteDetailMessage {
    data class TitleChanged(val title: String) : NoteDetailMessage
    data class BodyChanged(val body: String) : NoteDetailMessage
    data class ValidationError(val message: String) : NoteDetailMessage
    data class StorageError(val message: String) : NoteDetailMessage
}

class NoteDetailViewModel(
    private val repository: NoteRepository,
    noteId: String? = null,
    private val onNavigateBack: () -> Unit,
) : Introspectable {

    var state: NoteDetailState
        private set

    init {
        val existing = noteId?.let { repository.getById(it) }
        state = if (existing != null) {
            NoteDetailState(
                noteId = existing.id,
                title = existing.title,
                body = existing.body,
                hasUnsavedChanges = false,
                isNewNote = false,
                errorMessage = null,
            )
        } else {
            NoteDetailState(
                noteId = null,
                title = "",
                body = "",
                hasUnsavedChanges = false,
                isNewNote = true,
                errorMessage = null,
            )
        }
    }

    fun send(action: NoteDetailAction) {
        when (action) {
            is NoteDetailAction.UpdateTitle -> {
                state = update(state, NoteDetailMessage.TitleChanged(action.title))
            }
            is NoteDetailAction.UpdateBody -> {
                state = update(state, NoteDetailMessage.BodyChanged(action.body))
            }
            NoteDetailAction.Save -> {
                val trimmedTitle = state.title.trim()
                val trimmedBody = state.body.trim()
                if (trimmedTitle.isEmpty() && trimmedBody.isEmpty()) {
                    state = update(state, NoteDetailMessage.ValidationError("Cannot save an empty note."))
                    return
                }
                val finalTitle = trimmedTitle.ifEmpty { "Untitled" }
                try {
                    val currentId = state.noteId
                    if (currentId == null) {
                        repository.create(title = finalTitle, body = state.body)
                    } else {
                        val existing = repository.getById(currentId)
                        if (existing != null) {
                            repository.save(existing.copy(title = finalTitle, body = state.body))
                        } else {
                            repository.create(title = finalTitle, body = state.body)
                        }
                    }
                    onNavigateBack()
                } catch (exception: NoteStorageException) {
                    showStorageError(exception)
                }
            }
            NoteDetailAction.Delete -> {
                val currentId = state.noteId
                if (currentId == null) {
                    onNavigateBack()
                    return
                }
                try {
                    if (repository.delete(currentId)) {
                        onNavigateBack()
                    } else {
                        state = update(state, NoteDetailMessage.ValidationError("Note not found: $currentId"))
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
            NoteDetailMessage.StorageError(exception.message ?: "Unable to access saved notes."),
        )
    }

    private fun update(current: NoteDetailState, message: NoteDetailMessage): NoteDetailState =
        when (message) {
            is NoteDetailMessage.TitleChanged -> current.copy(
                title = message.title,
                hasUnsavedChanges = true,
                errorMessage = null,
            )
            is NoteDetailMessage.BodyChanged -> current.copy(
                body = message.body,
                hasUnsavedChanges = true,
                errorMessage = null,
            )
            is NoteDetailMessage.ValidationError -> current.copy(
                errorMessage = message.message,
            )
            is NoteDetailMessage.StorageError -> current.copy(
                errorMessage = message.message,
            )
        }

    override fun introspect(): IntrospectionNodeData = IntrospectionNodeData(
        name = "NoteDetail",
        state = buildJsonObject {
            if (state.noteId == null) put("noteId", JsonNull) else put("noteId", JsonPrimitive(state.noteId))
            put("title", state.title)
            put("body", state.body)
            put("hasUnsavedChanges", state.hasUnsavedChanges)
            put("isNewNote", state.isNewNote)
            if (state.errorMessage == null) put("errorMessage", JsonNull) else put("errorMessage", JsonPrimitive(state.errorMessage))
        },
        actions = listOf(
            IntrospectionAction("UpdateTitle", mapOf("title" to "string")),
            IntrospectionAction("UpdateBody", mapOf("body" to "string")),
            IntrospectionAction("Save"),
            IntrospectionAction("Delete"),
        ),
    )

    override fun dispatch(action: String, payload: JsonObject?): Boolean = when (action) {
        "UpdateTitle" -> {
            val title = payload?.get("title")?.jsonPrimitive?.content ?: return false
            send(NoteDetailAction.UpdateTitle(title))
            true
        }
        "UpdateBody" -> {
            val body = payload?.get("body")?.jsonPrimitive?.content ?: return false
            send(NoteDetailAction.UpdateBody(body))
            true
        }
        "Save" -> {
            send(NoteDetailAction.Save)
            true
        }
        "Delete" -> {
            send(NoteDetailAction.Delete)
            true
        }
        else -> false
    }
}
