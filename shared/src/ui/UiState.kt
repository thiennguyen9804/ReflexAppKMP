package org.example.reflexarchkmp.ui

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

// ---------------------------------------------------------------------------
// NoteSummaryUi — a single note as displayed in the Notes List screen
// ---------------------------------------------------------------------------

data class NoteSummaryUi(
    val id: String,
    val title: String,
    val preview: String,
    val updatedAt: Long,
) {
    companion object {
        fun from(json: JsonObject): NoteSummaryUi = NoteSummaryUi(
            id = json["id"]?.jsonPrimitive?.content ?: "",
            title = json["title"]?.jsonPrimitive?.content ?: "",
            preview = json["preview"]?.jsonPrimitive?.content ?: "",
            updatedAt = json["updatedAt"]?.jsonPrimitive?.longOrNull ?: 0L,
        )
    }
}

// ---------------------------------------------------------------------------
// NotesListUiState — full state for the Notes List screen
// ---------------------------------------------------------------------------

data class NotesListUiState(
    val notes: List<NoteSummaryUi> = emptyList(),
    val isEmpty: Boolean = true,
    val errorMessage: String? = null,
) {
    companion object {
        fun from(json: JsonObject): NotesListUiState {
            val notes = json["notes"]?.jsonArray
                ?.map { NoteSummaryUi.from(it.jsonObject) }
                ?: emptyList()
            val isEmpty = json["isEmpty"]?.jsonPrimitive?.booleanOrNull ?: true
            val errorElement = json["errorMessage"]
            val errorMessage = if (errorElement == null || errorElement is JsonNull) {
                null
            } else {
                errorElement.jsonPrimitive.content
            }
            return NotesListUiState(
                notes = notes,
                isEmpty = isEmpty,
                errorMessage = errorMessage,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// NoteDetailUiState — full state for the Note Detail / Editor screen
// ---------------------------------------------------------------------------

data class NoteDetailUiState(
    val noteId: String? = null,
    val title: String = "",
    val body: String = "",
    val hasUnsavedChanges: Boolean = false,
    val isNewNote: Boolean = true,
    val errorMessage: String? = null,
) {
    companion object {
        fun from(json: JsonObject): NoteDetailUiState {
            val noteIdElement = json["noteId"]
            val noteId = if (noteIdElement == null || noteIdElement is JsonNull) {
                null
            } else {
                noteIdElement.jsonPrimitive.content
            }
            val errorElement = json["errorMessage"]
            val errorMessage = if (errorElement == null || errorElement is JsonNull) {
                null
            } else {
                errorElement.jsonPrimitive.content
            }
            return NoteDetailUiState(
                noteId = noteId,
                title = json["title"]?.jsonPrimitive?.content ?: "",
                body = json["body"]?.jsonPrimitive?.content ?: "",
                hasUnsavedChanges = json["hasUnsavedChanges"]?.jsonPrimitive?.booleanOrNull ?: false,
                isNewNote = json["isNewNote"]?.jsonPrimitive?.booleanOrNull ?: true,
                errorMessage = errorMessage,
            )
        }
    }
}
