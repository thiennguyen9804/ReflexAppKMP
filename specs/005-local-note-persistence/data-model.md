# Data Model: Local Note Persistence

## Persisted Entities

### Note

| Field | Type | Meaning and rules |
|-------|------|------------------|
| `id` | String | Stable unique note identity. Generated IDs use the existing `note-N` convention and are not reused after deletion. |
| `title` | String | User-visible note title. |
| `body` | String | User-visible note body; preserve its original whitespace and content. |
| `updatedAt` | Long | Epoch-millisecond timestamp updated when a note is created or saved. |

### Saved Note Document

The local document contains:

- `notes`: the complete set of saved notes.
- `nextId`: the next sequential ID number to allocate.

The storage adapter validates the document before exposing it. `nextId` must
be positive and greater than any generated ID already in the collection.
Malformed data is a storage error, not an empty collection.

## Repository Semantics

- A missing document represents a first launch with no saved notes and
  `nextId = 1`.
- `getAll` returns notes ordered by `updatedAt` descending.
- `getById` returns the matching note or `null`.
- `create` allocates `note-{nextId}`, records the current clock value, and
  advances `nextId`.
- `save` replaces the note with the same ID or appends it if absent, assigns
  the current clock value, and maintains a `nextId` that will not reuse an
  existing generated ID.
- `delete` removes the matching note and returns whether it existed.
- A successful mutation becomes visible only after the new complete document
  has replaced the previous one.
- A storage failure leaves the prior in-memory snapshot unchanged. Editor
  fields remain available for retry.

## State and Failure Transitions

| Operation | Success | Storage failure |
|-----------|---------|-----------------|
| Initial/list read | Show saved notes or a genuine empty state | Show a storage error; do not present unreadable data as an empty collection |
| Create/save | Persist content and update time, then return to the list | Keep editor open with title/body intact and show an error |
| Delete from list/editor | Persist removal before reporting success | Keep the note available and show an error |

## Relationships

- `Saved Note Document` contains zero or more `Note` records.
- `nextId` is collection-level allocation state; it is retained even when the
  highest-numbered note is deleted.
