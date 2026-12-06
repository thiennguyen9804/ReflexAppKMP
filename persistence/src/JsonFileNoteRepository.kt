package org.example.reflexarchkmp.persistence

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.buffer
import org.example.reflexarchkmp.core.model.Note
import org.example.reflexarchkmp.core.repository.Clock
import org.example.reflexarchkmp.core.repository.NoteRepository
import org.example.reflexarchkmp.core.repository.NoteStorageException

class JsonFileNoteRepository(
    private val directory: Path,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    private val clock: Clock,
) : NoteRepository {
    private val file = directory / "notes.json"
    private val temporaryFile = directory / "notes.json.tmp"

    private var document: PersistedDocument? = null

    override fun getAll(): List<Note> =
        currentDocument().notes.sortedByDescending(Note::updatedAt)

    override fun getById(id: String): Note? =
        currentDocument().notes.firstOrNull { it.id == id }

    override fun create(title: String, body: String): Note {
        val current = currentDocument()
        if (current.nextId == Long.MAX_VALUE) {
            throw NoteStorageException("The note ID counter has reached its limit.")
        }

        val note = Note(
            id = "note-${current.nextId}",
            title = title,
            body = body,
            updatedAt = clock.now(),
        )
        persist(
            current.copy(
                notes = current.notes + note,
                nextId = current.nextId + 1,
            ),
        )
        return note
    }

    override fun save(note: Note): Note {
        val current = currentDocument()
        val updated = note.copy(updatedAt = clock.now())
        val generatedId = generatedIdNumber(updated.id)
        if (generatedId == Long.MAX_VALUE) {
            throw NoteStorageException("The note ID cannot be represented by the persisted counter.")
        }
        val nextId = maxOf(current.nextId, (generatedId ?: 0L) + 1L)
        val notes = current.notes.filterNot { it.id == updated.id } + updated
        persist(current.copy(notes = notes, nextId = nextId))
        return updated
    }

    override fun delete(id: String): Boolean {
        val current = currentDocument()
        if (current.notes.none { it.id == id }) return false

        persist(current.copy(notes = current.notes.filterNot { it.id == id }))
        return true
    }

    private fun currentDocument(): PersistedDocument {
        document?.let { return it }
        val loaded = readDocument()
        document = loaded
        return loaded
    }

    private fun readDocument(): PersistedDocument {
        try {
            if (!fileSystem.exists(file)) {
                return PersistedDocument(notes = emptyList(), nextId = 1L)
            }

            val root = Json.parseToJsonElement(fileSystem.read(file) { readUtf8() }) as? JsonObject
                ?: invalidDocument("The saved notes document must be a JSON object.")
            val notesElement = root["notes"] as? JsonArray
                ?: invalidDocument("The saved notes document is missing its notes array.")
            val nextId = (root["nextId"] as? JsonPrimitive)?.longOrNull
                ?: invalidDocument("The saved notes document has an invalid nextId.")
            if (nextId <= 0L) {
                invalidDocument("The saved notes document has an invalid nextId.")
            }

            val notes = notesElement.map(::decodeNote)
            if (notes.map(Note::id).toSet().size != notes.size) {
                invalidDocument("The saved notes document contains duplicate IDs.")
            }
            val greatestId = notes.mapNotNull { generatedIdNumber(it.id) }.maxOrNull() ?: 0L
            if (nextId <= greatestId) {
                invalidDocument("The saved nextId must exceed every generated note ID.")
            }
            return PersistedDocument(notes = notes, nextId = nextId)
        } catch (exception: IOException) {
            throw NoteStorageException("Unable to read saved notes.", exception)
        } catch (exception: SerializationException) {
            throw NoteStorageException("The saved notes document is not valid JSON.", exception)
        }
    }

    private fun decodeNote(element: JsonElement): Note {
        val note = element as? JsonObject
            ?: invalidDocument("A saved note must be a JSON object.")
        return Note(
            id = note.string("id"),
            title = note.string("title"),
            body = note.string("body"),
            updatedAt = note.long("updatedAt"),
        )
    }

    private fun JsonObject.string(name: String): String {
        val value = this[name] as? JsonPrimitive
        if (value == null || !value.isString) {
            invalidDocument("A saved note has an invalid $name.")
        }
        return value.content
    }

    private fun JsonObject.long(name: String): Long {
        val value = (this[name] as? JsonPrimitive)?.longOrNull
            ?: invalidDocument("A saved note has an invalid $name.")
        return value
    }

    private fun generatedIdNumber(id: String): Long? {
        if (!id.startsWith("note-")) return null
        val suffix = id.removePrefix("note-")
        if (suffix.isEmpty() || suffix.any { !it.isDigit() }) return null
        return suffix.toLongOrNull()
            ?: invalidDocument("A generated note ID is outside the supported range.")
    }

    private fun persist(updated: PersistedDocument) {
        try {
            fileSystem.createDirectories(directory)
            val json = encodeDocument(updated)
            fileSystem.sink(temporaryFile).buffer().use { sink ->
                sink.writeUtf8(json)
            }
            fileSystem.atomicMove(temporaryFile, file)
            document = updated
        } catch (exception: IOException) {
            throw NoteStorageException("Unable to save notes.", exception)
        } catch (exception: SerializationException) {
            throw NoteStorageException("Unable to encode saved notes.", exception)
        }
    }

    private fun encodeDocument(document: PersistedDocument): String =
        buildJsonObject {
            put("nextId", document.nextId)
            put(
                "notes",
                buildJsonArray {
                    document.notes.forEach { note ->
                        add(
                            buildJsonObject {
                                put("id", note.id)
                                put("title", note.title)
                                put("body", note.body)
                                put("updatedAt", note.updatedAt)
                            },
                        )
                    }
                },
            )
        }.toString()

    private fun invalidDocument(message: String): Nothing =
        throw NoteStorageException(message)

    private data class PersistedDocument(
        val notes: List<Note>,
        val nextId: Long,
    )
}
