package org.example.reflexarchkmp.persistence

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import okio.FileSystem
import okio.Path
import org.example.reflexarchkmp.core.repository.Clock
import org.example.reflexarchkmp.core.repository.NoteStorageException

class NoteIdContinuityTest {
    @Test
    fun `next id is retained after deleting highest id and reopening repeatedly`() {
        val fileSystem = FileSystem.SYSTEM
        val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "note-id-continuity-${Random.nextLong()}"
        fileSystem.createDirectories(directory)
        try {
            val clock = TestClock()
            var repository = JsonFileNoteRepository(directory, fileSystem, clock)
            val first = repository.create("First", "First body")
            val second = repository.create("Second", "Second body")
            val highest = repository.create("Highest", "Highest body")

            assertEquals("note-3", highest.id)
            assertTrue(repository.delete(highest.id))

            repeat(10) {
                repository = JsonFileNoteRepository(directory, fileSystem, clock)
                assertEquals(listOf(second.id, first.id), repository.getAll().map { it.id })
                assertFalse(repository.delete(highest.id))
            }

            val replacement = repository.create("Replacement", "Replacement body")
            assertEquals("note-4", replacement.id)

            val reopened = JsonFileNoteRepository(directory, fileSystem, clock)
            assertEquals(
                listOf("note-4", "note-2", "note-1"),
                reopened.getAll().map { it.id },
            )
        } finally {
            fileSystem.deleteRecursively(directory, mustExist = false)
        }
    }

    @Test
    fun `persisted next id must exceed every generated note id`() {
        val fileSystem = FileSystem.SYSTEM
        val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "note-id-validation-${Random.nextLong()}"
        fileSystem.createDirectories(directory)
        try {
            fileSystem.write(directory / "notes.json") {
                writeUtf8(
                    """{"nextId":2,"notes":[{"id":"note-2","title":"Note","body":"Body","updatedAt":1}]}""",
                )
            }

            val repository = JsonFileNoteRepository(directory, fileSystem, TestClock())
            assertFailsWith<NoteStorageException> { repository.getAll() }
        } finally {
            fileSystem.deleteRecursively(directory, mustExist = false)
        }
    }

    private class TestClock : Clock {
        private var currentTime = 1_700_000_000_000L

        override fun now(): Long = ++currentTime
    }
}
