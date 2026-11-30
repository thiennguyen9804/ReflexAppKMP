package org.example.reflexarchkmp.core.repository

import org.example.reflexarchkmp.core.model.Note

class FakeClock(private var currentTime: Long = 1_700_000_000_000L) : Clock {
    override fun now(): Long {
        currentTime += 1_000L
        return currentTime
    }
}

class InMemoryNoteRepository(
    private val clock: Clock = FakeClock(),
    initialNotes: List<Note> = emptyList(),
) : NoteRepository {
    private val notes = linkedMapOf<String, Note>()
    private var nextId = 1

    init {
        initialNotes.forEach { note ->
            notes[note.id] = note
        }
    }

    override fun getAll(): List<Note> =
        notes.values.sortedByDescending { it.updatedAt }

    override fun getById(id: String): Note? = notes[id]

    override fun create(title: String, body: String): Note {
        val id = "note-${nextId++}"
        val note = Note(
            id = id,
            title = title,
            body = body,
            updatedAt = clock.now(),
        )
        notes[id] = note
        return note
    }

    override fun save(note: Note): Note {
        val updated = note.copy(updatedAt = clock.now())
        notes[updated.id] = updated
        return updated
    }

    override fun delete(id: String): Boolean = notes.remove(id) != null
}
