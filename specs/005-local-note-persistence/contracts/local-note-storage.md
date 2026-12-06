# Local Note Storage Contract

## Boundary

The persistence adapter implements the Core-owned `NoteRepository` interface.
The Core depends only on the interface and `NoteStorageException`; it does not
depend on Android, Okio, or JSON implementation types. The Android app supplies
the app-specific internal storage directory and a system clock.

## Repository Behavior

- `getAll` returns all saved notes ordered by `updatedAt` descending.
- `getById` returns a saved note or `null` when the ID is absent.
- `create` assigns a unique sequential ID, timestamps the note, and retains
  both the note and next ID before returning.
- `save` updates the timestamp and retains the complete updated note before
  returning.
- `delete` retains removal before returning `true`; it returns `false` for an
  absent ID.
- Successful writes are durable before the repository reports success.
- Repository state changes only after the full new document has replaced the
  prior document.

## Failure Semantics

- Expected file access, write, and JSON decoding failures are surfaced as
  `NoteStorageException`.
- A missing document initializes an empty collection; an unreadable or
  malformed existing document MUST NOT be treated as empty.
- A failed write does not update the in-memory collection or report success.
- A failed save keeps the user's editor title and body available for retry.
- A failed delete does not navigate away or indicate that the note was removed.
- Unexpected failures are not swallowed or converted into storage success.

## Verification

Persistence tests use isolated local directories and cover CRUD, update order,
ID continuity after deletion, repository recreation, repeated reopen cycles,
malformed data, and write failures. Shared user journeys continue to use the
in-memory fixture through the existing NDJSON bridge.
