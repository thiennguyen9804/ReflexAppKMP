# Quickstart: Local Note Persistence

## Prerequisites

- The repository-pinned Kotlin toolchain available through `./kotlin`.
- Node.js available for the existing grey-box test suite.
- An Android device or emulator for the manual app-restart check.

## 1. Run focused persistence and Core tests

```bash
./kotlin test -m persistence
./kotlin test -m core
```

**Expected:** Repository CRUD, ordering, ID continuity, repeated repository
recreation, malformed-data handling, and Core storage-error behavior pass using
isolated test storage.

## 2. Run existing headless behavioral journeys

```bash
node tests/note-app.test.ts
```

**Expected:** All 5 existing journeys pass (`pass 5`, `fail 0`) with the
zero-network guard active. The bridge remains backed by
`InMemoryNoteRepository`.

## 3. Build the Android app

```bash
./kotlin build -m androidApp
```

**Expected:** Build completes successfully with the persistence adapter
registered in the Android app.

## 4. Verify persistence on a device or emulator

1. Launch the app and create a note with a title and body.
2. Close and reopen the app; verify the note and its list ordering remain.
3. Edit and save the note, close and reopen again, and verify the updated
   content is shown.
4. Delete the note, reopen the app, and verify it remains absent.
5. Repeat while offline; note operations must not require network access.

**Expected:** Saved changes survive app restarts, deletion is retained, and
normal operations complete within the 2-second success target.

## Failure checks

Run the persistence tests for malformed stored data and write failures.
Expected behavior is a surfaced storage error, no empty-list success fallback,
no partial note mutation, and retained editor content when a save fails. The
adapter's injected file-system test double should force write/replace failures
deterministically rather than relying on host file permissions.
