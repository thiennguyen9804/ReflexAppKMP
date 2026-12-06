package org.example.reflexarchkmp.core.vm

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.example.reflexarchkmp.core.model.Note
import org.example.reflexarchkmp.core.navigation.AppNavigator
import org.example.reflexarchkmp.core.repository.Clock
import org.example.reflexarchkmp.core.repository.InMemoryNoteRepository
import org.example.reflexarchkmp.core.repository.NoteRepository
import org.example.reflexarchkmp.core.repository.NoteStorageException

class NoteStorageFailureTest {
    @Test
    fun `list load and open errors stay visible on the list`() {
        val repository = FailingNoteRepository()
        repository.fail("getAll")
        val navigator = AppNavigator(repository)

        assertEquals("NotesList", navigator.introspect().name)
        assertEquals("getAll failed", navigator.introspect().state.errorMessage())

        repository.clearFailures()
        val note = repository.seed("Saved", "Body")
        repository.fail("getById")
        navigator.dispatch("OpenNote", buildJsonObject { put("noteId", note.id) })

        assertEquals("NotesList", navigator.introspect().name)
        assertEquals("getById failed", navigator.introspect().state.errorMessage())
    }

    @Test
    fun `failed save keeps the editor draft and does not navigate back`() {
        val repository = FailingNoteRepository()
        val navigator = AppNavigator(repository)
        navigator.dispatch("CreateNote", null)
        navigator.dispatch("UpdateTitle", buildJsonObject { put("title", " Draft title ") })
        navigator.dispatch("UpdateBody", buildJsonObject { put("body", "\nDraft body  ") })
        repository.fail("create")

        navigator.dispatch("Save", null)

        val node = navigator.introspect()
        assertEquals("NoteDetail", node.name)
        assertEquals(" Draft title ", node.state["title"]?.jsonPrimitive?.content)
        assertEquals("\nDraft body  ", node.state["body"]?.jsonPrimitive?.content)
        assertEquals("create failed", node.state.errorMessage())
    }

    @Test
    fun `failed delete keeps the note open and does not remove it`() {
        val repository = FailingNoteRepository()
        val note = repository.seed("Saved", "Body")
        val navigator = AppNavigator(repository)
        navigator.dispatch("OpenNote", buildJsonObject { put("noteId", note.id) })
        repository.fail("delete")

        navigator.dispatch("Delete", null)

        val node = navigator.introspect()
        assertEquals("NoteDetail", node.name)
        assertEquals(note.title, node.state["title"]?.jsonPrimitive?.content)
        assertEquals("delete failed", node.state.errorMessage())
        assertEquals(note, repository.delegate.getById(note.id))
    }

    private fun kotlinx.serialization.json.JsonObject.errorMessage(): String {
        val element = getValue("errorMessage")
        return assertIs<kotlinx.serialization.json.JsonPrimitive>(element).content
    }

    private class FailingNoteRepository : NoteRepository {
        val delegate = InMemoryNoteRepository(FixedClock())
        private val failingOperations = mutableSetOf<String>()

        fun fail(operation: String) {
            failingOperations += operation
        }

        fun clearFailures() {
            failingOperations.clear()
        }

        fun seed(title: String, body: String) = delegate.create(title, body)

        private fun check(operation: String) {
            if (operation in failingOperations) {
                throw NoteStorageException("$operation failed")
            }
        }

        override fun getAll(): List<Note> {
            check("getAll")
            return delegate.getAll()
        }

        override fun getById(id: String): Note? {
            check("getById")
            return delegate.getById(id)
        }

        override fun save(note: Note): Note {
            check("save")
            return delegate.save(note)
        }

        override fun create(title: String, body: String): Note {
            check("create")
            return delegate.create(title, body)
        }

        override fun delete(id: String): Boolean {
            check("delete")
            return delegate.delete(id)
        }
    }

    private class FixedClock : Clock {
        private var currentTime = 1_700_000_000_000L

        override fun now(): Long = ++currentTime
    }
}
