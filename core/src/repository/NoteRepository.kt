package org.example.reflexarchkmp.core.repository

import org.example.reflexarchkmp.core.model.Note

interface Clock {
    fun now(): Long
}

interface NoteRepository {
    fun getAll(): List<Note>
    fun getById(id: String): Note?
    fun save(note: Note): Note
    fun create(title: String, body: String): Note
    fun delete(id: String): Boolean
}
