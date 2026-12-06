package org.example.reflexarchkmp.persistence

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import okio.FileSystem
import okio.Path
import org.example.reflexarchkmp.core.model.Note
import org.example.reflexarchkmp.core.repository.Clock

class JsonFileNoteRepositoryTest {
    @Test
    fun `missing store starts empty`() = withRepository { directory, fileSystem, clock ->
        val repository = JsonFileNoteRepository(directory, fileSystem, clock)

        assertTrue(repository.getAll().isEmpty())
        assertEquals(null, repository.getById("note-1"))
    }

    @Test
    fun `create save delete and recreate retain complete notes`() = withRepository { directory, fileSystem, clock ->
        val repository = JsonFileNoteRepository(directory, fileSystem, clock)
        val originalBody = "  preserve whitespace\nand content  "
        val first = repository.create("First", originalBody)
        val second = repository.create("Second", "Second body")

        assertEquals("note-1", first.id)
        assertEquals(originalBody, first.body)
        assertEquals(listOf(second.id, first.id), repository.getAll().map(Note::id))

        val saved = repository.save(first.copy(title = "Updated", body = "\nUpdated body  "))
        assertEquals("Updated", saved.title)
        assertEquals("\nUpdated body  ", saved.body)
        assertTrue(saved.updatedAt > first.updatedAt)
        assertEquals(saved, repository.getById(first.id))
        assertEquals(listOf(first.id, second.id), repository.getAll().map(Note::id))

        assertTrue(repository.delete(second.id))
        assertFalse(repository.delete(second.id))

        val reopened = JsonFileNoteRepository(directory, fileSystem, clock)
        assertEquals(listOf(saved), reopened.getAll())
        assertEquals(saved, reopened.getById(first.id))
    }

    private fun withRepository(
        block: (Path, FileSystem, Clock) -> Unit,
    ) {
        val fileSystem = FileSystem.SYSTEM
        val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "note-persistence-${Random.nextLong()}"
        fileSystem.createDirectories(directory)
        try {
            block(directory, fileSystem, TestClock())
        } finally {
            fileSystem.deleteRecursively(directory, mustExist = false)
        }
    }

    private class TestClock : Clock {
        private var currentTime = 1_700_000_000_000L

        override fun now(): Long = ++currentTime
    }
}
