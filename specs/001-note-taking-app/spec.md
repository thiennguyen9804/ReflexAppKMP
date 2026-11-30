# Feature Specification: Note-Taking App (2-Screen)

**Feature Directory**: `specs/001-note-taking-app`
**Created**: 2026-11-29
**Status**: Draft
**Input**: "I want a note taking app with 2 screens, one for note list and the other for note editing."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - View and Manage Notes List (Priority: P1)

As a user, I want to view a list of my notes on the first screen so that I can see what notes exist, create a new note, or select an existing note to edit.

**Why this priority**: The Notes List is the entry screen of the application and the primary hub for browsing, creating, and deleting notes.

**Independent Test**: Can be fully tested headlessly by inspecting the initial Notes List state, creating a new note, or deleting a note, and verifying the updated list state.

**Acceptance Scenarios**:

1. **Given** the app launches with existing notes in storage, **When** the Notes List screen is active, **Then** all notes are displayed with their title and a preview/timestamp, ordered by most recently updated.
2. **Given** the app launches with no notes, **When** the Notes List screen is active, **Then** an empty-state indicator is shown alongside an action to create a new note.
3. **Given** the user is on the Notes List screen, **When** the user triggers the "Create Note" action, **Then** the app navigates to the Note Detail/Editor screen with a blank new note ready for editing.
4. **Given** the user is on the Notes List screen with at least one note, **When** the user triggers the "Delete Note" action for a specific note, **Then** that note is removed from the list and persisted storage.

---

### User Story 2 - Create and Edit a Note (Priority: P1)

As a user, I want to open a note in the Note Detail/Editor screen so that I can write or modify its title and body content and save my changes.

**Why this priority**: Creating and editing note content is the core value proposition of a note-taking app.

**Independent Test**: Can be fully tested headlessly by navigating to the Note Detail/Editor screen, updating the title and body, saving, and verifying the persisted note in the Notes List.

**Acceptance Scenarios**:

1. **Given** the user selects an existing note from the Notes List, **When** the Note Detail/Editor screen opens, **Then** the note's current title and body are loaded into the editor state.
2. **Given** the user is on the Note Detail/Editor screen, **When** the user updates the title or body, **Then** the editor state reflects the updated text and marks the note as having unsaved changes.
3. **Given** the user has edited a note on the Note Detail/Editor screen, **When** the user triggers the "Save" action, **Then** the note is persisted with an updated timestamp and the app immediately navigates back to the Notes List.
4. **Given** the user is on the Note Detail/Editor screen, **When** the user triggers the "Go Back" action without saving, **Then** unsaved edits are discarded and the app returns to the Notes List showing the original note state.

---

### User Story 3 - Delete a Note from Editor (Priority: P2)

As a user, I want to delete the currently open note from the Note Detail/Editor screen so that I can remove unwanted notes without returning to the list first.

**Why this priority**: Secondary convenience flow that complements list-level deletion.

**Independent Test**: Can be tested headlessly by opening an existing note in the editor, triggering delete, and verifying navigation back to the Notes List without that note.

**Acceptance Scenarios**:

1. **Given** the user is editing an existing note on the Note Detail/Editor screen, **When** the user triggers the "Delete" action, **Then** the note is removed from storage and the app navigates back to the Notes List.

---

### Edge Cases

- **Empty Title on Save**: If a user saves a note with an empty title and non-empty body, the app defaults the title to `"Untitled"`.
- **Empty Note on Save**: If both title and body are empty when saving, the app blocks saving and surfaces a validation error message in the editor state.
- **Deleting Non-Existent Note**: Dispatching a delete action for an unknown note ID must be handled gracefully as a no-op or error state without crashing.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The application MUST consist of two primary screens: **Notes List** and **Note Detail/Editor**, managed by a headless Navigator.
- **FR-002**: The **Notes List** screen MUST display all stored notes (including `id`, `title`, `body` preview, and `updatedAt` timestamp) and support creating a new note, opening an existing note, and deleting a note.
- **FR-003**: The **Note Detail/Editor** screen MUST support editing a note's `title` and `body`, saving changes, deleting an existing note, and navigating back to the Notes List.
- **FR-004**: Saving a note MUST persist the changes to the injected note repository and update the note's `updatedAt` timestamp.
- **FR-005**: Navigating back from **Note Detail/Editor** without saving MUST discard unsaved in-memory edits.
- **FR-006**: In accordance with the Project Constitution, all business logic, navigation, ViewModels, and Introspection Nodes MUST reside in `:core` with zero UI imports, and MUST be verifiable headlessly via the JVM NDJSON bridge (`ls` and `do`) and TypeScript grey-box behavioral tests.

### Key Entities

- **Note**: Represents a single user note.
  - `id`: Unique identifier (String)
  - `title`: Note title (String)
  - `body`: Note content (String)
  - `updatedAt`: Last modification timestamp (Long / ISO-8601 String)

## Assumptions

- **Local In-Memory / Interface-Backed Storage**: Persistence is abstracted behind a repository interface in `:core`, with an in-memory fixture implementation for headless JVM testing and behavioral verification.
- **Single-User Offline App**: No authentication, cloud sync, or multi-user collaboration is required for this 2-screen app.
- **Plaintext Notes**: Note body is plaintext; rich-text formatting or attachments are out of scope.

## Clarifications

### Session 2026-11-29

- **Q: How should Save behave when the note title or body is empty?** → Default empty title to `"Untitled"` if body is non-empty; block saving (with validation error) if both title and body are empty.
- **Q: What should happen after the user triggers Save on Note Detail/Editor?** → Navigate back to Notes List immediately after saving.
- **Q: What initial state should the in-memory fixture repository have on app launch?** → Start with an empty list of notes (0 notes).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Users can complete the full note lifecycle (create, edit, save, view in list, and delete) across the 2 screens with 100% of journeys verified by automated TypeScript grey-box behavioral tests against the headless JVM core.
- **SC-002**: Headless behavioral test suite executes in under 5 seconds without launching any Android emulator or iOS simulator.
- **SC-003**: Zero UI framework imports exist in `:core`, and `:core` compiles cleanly on `jvmMain`.
