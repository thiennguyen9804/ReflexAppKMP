# Feature Specification: Android Note App UI Shell

**Feature Directory**: `specs/002-android-note-app`
**Created**: 2026-11-29
**Status**: Draft
**Input**: "create the android note app"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Launch and Browse Notes List on Android (Priority: P1)

As an Android user, I want to launch the Note App and see the Notes List screen rendered from the shared `:core` state so that I can view my notes, see an empty state when no notes exist, create a new note, or delete an existing note.

**Why this priority**: The Notes List is the entry screen of the Android application and connects the Android UI shell to the headless `:core` navigator and ViewModel.

**Independent Test**: Can be verified by building the Android app (`androidApp`) and observing that the Notes List UI renders `NotesListState` (empty state or list of note titles/previews) and dispatches `CreateNote`, `OpenNote`, and `DeleteNote` actions to `:core`.

**Acceptance Scenarios**:

1. **Given** the Android app launches, **When** `NotesList` is the active screen in `:core`, **Then** the Android UI displays the Notes List screen with a "New Note" action and either an empty-state message or the list of notes ordered by most recently updated.
2. **Given** the user taps the "New Note" button, **When** the `CreateNote` action is dispatched to `:core`, **Then** the Android UI transitions to the Note Detail/Editor screen.
3. **Given** at least one note is displayed in the list, **When** the user taps a note item, **Then** `OpenNote(noteId)` is dispatched and the Android UI transitions to the Note Detail/Editor screen for that note.
4. **Given** at least one note is displayed in the list, **When** the user taps the delete action on a note row, **Then** `DeleteNote(noteId)` is dispatched and the row is removed from the rendered list.

---

### User Story 2 - Create and Edit Notes on Android (Priority: P1)

As an Android user, I want to type a note's title and body on the Note Detail/Editor screen and tap Save or Back so that my changes are persisted or discarded by `:core` and reflected immediately in the UI.

**Why this priority**: Creating and editing notes is the core user workflow of the Android application.

**Independent Test**: Can be verified by opening Note Detail/Editor, typing into the title and body fields, triggering Save (or Back), and observing the updated Notes List or validation error message.

**Acceptance Scenarios**:

1. **Given** the Note Detail/Editor screen is active, **When** the user types in the title or body text fields, **Then** `UpdateTitle` / `UpdateBody` actions are dispatched to `:core` and the fields reflect the current `NoteDetailState`.
2. **Given** the user taps Save with non-empty content, **When** `Save` is dispatched to `:core`, **Then** the note is saved and the Android UI returns to the Notes List showing the saved note.
3. **Given** the user taps Save when both title and body are empty, **When** `:core` sets `errorMessage` in `NoteDetailState`, **Then** the Android UI displays the validation error message on the editor screen without navigating away.
4. **Given** the user taps the top-bar Back button or the Android system Back gesture/button while on Note Detail/Editor, **When** `goBack` is dispatched to `:core`, **Then** unsaved edits are discarded and the Android UI returns to the Notes List.

---

### User Story 3 - Delete Note from Android Editor (Priority: P2)

As an Android user, I want to delete an existing note directly from the Note Detail/Editor screen so that I can remove it without returning to the list first.

**Why this priority**: Secondary convenience flow matching the `:core` feature specification.

**Independent Test**: Can be verified by opening an existing note on Android, tapping the Delete action in the editor, and confirming the app returns to the Notes List without that note.

**Acceptance Scenarios**:

1. **Given** the user is editing an existing note (`isNewNote == false`), **When** the user taps Delete in the editor, **Then** `Delete` is dispatched to `:core` and the Android UI returns to the Notes List with the note removed.

---

### Edge Cases

- **Configuration Changes / Recomposition**: State is owned by `:core` (`AppNavigator`), so UI recompositions or screen rotations must continue observing the current `:core` state without losing in-progress edits.
- **System Back Button on Notes List**: Pressing the Android system Back button while on the root Notes List screen should allow normal Android activity finish/exit behavior rather than trapping the user.
- **Fast Typing**: Rapid text input in title/body fields must keep the cursor and displayed text synchronized with `NoteDetailState` without dropping characters.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The Android application (`androidApp` / `shared`) MUST render the two screens (**Notes List** and **Note Detail/Editor**) strictly as thin, declarative UI shells observing `:core` state.
- **FR-002**: Android UI views MUST contain zero business logic, validation rules, or direct repository mutations; all user interactions MUST be forwarded to `:core` actions (`CreateNote`, `OpenNote`, `DeleteNote`, `UpdateTitle`, `UpdateBody`, `Save`, `Delete`, `goBack`).
- **FR-003**: The Android app MUST support Android system Back navigation on the **Note Detail/Editor** screen by dispatching `goBack` to `:core`.
- **FR-004**: Validation errors surfaced in `state.errorMessage` MUST be visibly displayed in the Android UI.
- **FR-005**: The Android app MUST compile cleanly for the Android target using the existing Amper build configuration (`androidApp` + `shared` + `core`).

### Key Entities

- Uses the existing `Note`, `NotesListState`, `NoteDetailState`, and `AppNavigator` from `:core` without duplicating domain models.

## Assumptions

- **In-Memory / Local Storage**: The Android app instantiates `AppNavigator` with `InMemoryNoteRepository` (or a thin Android-injected repository) at application/activity scope; persistent SQLite/Room storage is out of scope unless specified later.
- **Material 3 UI**: Standard Material 3 components are used for the Android UI shell (`Scaffold`, `TopAppBar`, `FloatingActionButton`, `OutlinedTextField`, `LazyColumn`).
- **Headless Behavioral Verification**: Core business logic remains verified by the existing TypeScript grey-box behavioral tests against `:jvm-bridge`; Android UI changes are verified via Android compilation (`kotlin.bat build -m androidApp`) and reactive state binding.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: `androidApp` compiles cleanly with zero errors via the Amper build system.
- **SC-002**: 100% of business logic, navigation state, and validation rules remain inside `:core` with zero UI imports added to `:core`.
- **SC-003**: All existing headless TypeScript grey-box behavioral tests continue to pass 100% after Android app integration.
