package org.example.reflexarchkmp.persistence

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import org.example.reflexarchkmp.core.repository.Clock
import org.example.reflexarchkmp.core.repository.NoteStorageException

class JsonFileNoteRepositoryFailureTest {
    @Test
    fun `malformed document is reported as a storage error`() = withDirectory { directory, fileSystem ->
        fileSystem.write(directory / "notes.json") {
            writeUtf8("""{"notes":[{"id":""")
        }

        val repository = JsonFileNoteRepository(directory, fileSystem, TestClock())
        assertFailsWith<NoteStorageException> { repository.getAll() }
    }

    @Test
    fun `failed atomic replacement preserves disk and memory snapshots`() = withDirectory { directory, fileSystem ->
        val clock = TestClock()
        val repository = JsonFileNoteRepository(directory, fileSystem, clock)
        val original = repository.create("Saved", "Prior contents")
        val originalDocument = fileSystem.read(directory / "notes.json") { readUtf8() }
        val failingFileSystem = object : ForwardingFileSystem(fileSystem) {
            override fun atomicMove(source: Path, target: Path) {
                throw IOException("simulated replacement failure")
            }
        }
        val failingRepository = JsonFileNoteRepository(directory, failingFileSystem, clock)

        assertEquals(listOf(original), failingRepository.getAll())
        assertFailsWith<NoteStorageException> {
            failingRepository.create("Unsaved", "Must not appear")
        }
        assertEquals(originalDocument, fileSystem.read(directory / "notes.json") { readUtf8() })
        assertEquals(listOf(original), failingRepository.getAll())

        val reopened = JsonFileNoteRepository(directory, fileSystem, clock)
        assertEquals(listOf(original), reopened.getAll())
    }

    private fun withDirectory(block: (Path, FileSystem) -> Unit) {
        val fileSystem = FileSystem.SYSTEM
        val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "note-storage-failure-${Random.nextLong()}"
        fileSystem.createDirectories(directory)
        try {
            block(directory, fileSystem)
        } finally {
            fileSystem.deleteRecursively(directory, mustExist = false)
        }
    }

    private class TestClock : Clock {
        private var currentTime = 1_700_000_000_000L

        override fun now(): Long = ++currentTime
    }
}
