# Feature Specification: Local Note Persistence

**Feature Branch**: Not created

**Created**: 2026-12-06

**Status**: Draft

**Input**: User description: "I want the app to have persistency mechanism as same as @/home/hayashing/code_repo/reflex_arch/ReflexArchMAUI"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Keep Notes Across App Restarts (Priority: P1)

As a note-taking user, I want saved notes to remain available after I close and reopen the app so that I can rely on the app as a lasting place for my notes.

**Why this priority**: Notes that disappear when the app closes do not provide dependable note-taking.

**Independent Test**: Save, edit, and delete notes while offline; close and reopen the app after each operation and verify the saved state is retained.

**Acceptance Scenarios**:

1. **Given** a user has saved one or more notes, **When** they close and reopen the app, **Then** the same notes appear with their saved titles, bodies, and most-recently-updated-first ordering.
2. **Given** a user edits and saves a note, **When** they reopen the app, **Then** the updated content and update time are shown and the earlier content is not restored.
3. **Given** a user deletes a note, **When** they reopen the app, **Then** the deleted note remains absent.
4. **Given** the device has no internet connection, **When** the user creates, reads, updates, or deletes notes, **Then** those actions work without network access.
5. **Given** the app is interrupted while saving a note, **When** the user reopens it, **Then** the note is either unchanged from its last successful save or fully updated, never partially saved.

### User Story 2 - Continue Using Notes Without Data Loss (Priority: P1)

As a note-taking user, I want each saved note to keep its identity and content over time so that editing, deleting, and adding notes never causes another note to be replaced or duplicated.

**Why this priority**: Stable notes and identifiers protect users from losing or confusing their saved work.

**Independent Test**: Create several notes, delete the newest one, create another, and reopen the app repeatedly; verify that each remaining note appears exactly once with its original identity and content.

**Acceptance Scenarios**:

1. **Given** multiple notes have been saved, **When** the app is reopened repeatedly, **Then** every note appears exactly once with its original identity, title, body, and update time.
2. **Given** notes have been deleted and new notes are created, **When** the app is reopened, **Then** new notes remain distinct and no existing note is overwritten.

### User Story 3 - Know When a Note Was Not Saved (Priority: P2)

As a note-taking user, I want clear feedback when saved notes cannot be read or changed so that I do not mistake a failed save for a successful one or lose my draft while retrying.

**Why this priority**: Clear failure behavior helps users protect their work when on-device storage is unavailable or damaged.

**Independent Test**: Simulate an unavailable or unreadable local store and verify that the app reports the problem, preserves the editor content after a failed save, and does not present unreadable notes as an empty collection.

**Acceptance Scenarios**:

1. **Given** a note cannot be saved, **When** the user tries to save it, **Then** the app reports the failure, keeps the user's editor content available, and does not indicate that the save succeeded.
2. **Given** saved notes cannot be read, **When** the app opens, **Then** it reports that the notes are unavailable and does not replace them with an empty collection.
3. **Given** a note cannot be deleted, **When** the user tries to delete it, **Then** the app reports the failure and does not indicate that the note was removed.

### Edge Cases

- The device is offline while notes are created, edited, viewed, or deleted.
- The app closes or is interrupted while a change is being saved; reopening must show either the prior saved version or the complete new version, not a partial note.
- Local storage is full or temporarily unavailable during a save or delete.
- Saved data is unreadable; the app must not silently show an empty list or overwrite the saved data.
- The newest note is deleted before another note is created; the new note must not reuse an identity that could make it appear to be the deleted note.
- The app is reopened repeatedly; notes must not be duplicated.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The app MUST retain saved notes on the user's device after the app is closed and reopened.
- **FR-002**: The app MUST show the saved notes and their details when reopened, with notes ordered by most recently updated.
- **FR-003**: Creating or updating a note MUST retain its title, body, and update time before the app reports the change as saved.
- **FR-004**: Deleting a note MUST retain its removal after the app is reopened before the app reports the deletion as successful.
- **FR-005**: Each saved note MUST retain a stable, unique identity across app restarts; creating notes after deletions MUST NOT cause an existing note to be overwritten.
- **FR-006**: Users MUST be able to create, read, update, and delete notes without an internet connection.
- **FR-007**: A failed save or deletion MUST be reported as a failure and MUST NOT be presented as successful.
- **FR-008**: After a failed save, the user's unsaved title and body MUST remain available in the editor for retry.
- **FR-009**: If saved notes cannot be read, the app MUST report the problem and MUST NOT silently present the store as empty or replace the unreadable data.
- **FR-010**: Note content MUST remain on the device and MUST NOT be sent to a remote service as part of this feature.
- **FR-011**: An interrupted save MUST leave the previously saved note or the complete updated note available after reopening; it MUST NOT expose a partial note.

### Key Entities

- **Note**: A saved item with a stable identity, title, body, and last-updated time.
- **Saved note collection**: The user's notes retained on the device and available across app launches.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of successfully saved notes retain their identity, title, body, and update time through at least 10 consecutive app close-and-reopen cycles.
- **SC-002**: Users can complete note creation, viewing, editing, and deletion with network access disabled, and those changes remain correct after reopening.
- **SC-003**: 100% of simulated save, delete, or read failures produce clear user-visible feedback; failed saves retain the editor's title and body for retry.
- **SC-004**: Under normal device operation, a successful save or deletion is reflected in the app within 2 seconds.
- **SC-005**: Reopening the app repeatedly results in zero duplicate notes and zero deleted notes reappearing.

## Assumptions

- The app remains a single-user, on-device note-taking app; cloud synchronization, accounts, and sharing are out of scope.
- The current KMP app does not have an earlier durable note store that requires import. Data created by a separate app installation is not imported.
- Existing note behavior, including validation, previews, and most-recently-updated-first ordering, remains unchanged except where needed to report storage failures accurately.
- A failed operation is communicated in a way users can understand, while keeping recoverable note content available.

## Out of Scope

- Importing notes from a separate MAUI app installation.
- Cloud synchronization, account-based sharing, or remote note storage.
- Rich-text formatting or note attachments.
