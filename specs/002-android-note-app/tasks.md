# Tasks: Android Note App UI Shell

**Input**: Design documents from `specs/002-android-note-app/`
**Prerequisites**: `plan.md`, `spec.md`

## Phase 1: Module Wiring

- [ ] T001 Add `../core` dependency to `shared/module.yaml`

## Phase 2: Compose UI Screens (`shared/src/ui/`)

- [ ] T002 Create `shared/src/ui/NotesListScreen.kt` rendering `NotesListState` (empty state, note list with title/preview, delete button, and FAB for `CreateNote`)
- [ ] T003 Create `shared/src/ui/NoteDetailScreen.kt` rendering `NoteDetailState` (title/body `OutlinedTextField`s, validation `errorMessage` banner, Save button, Delete button for existing notes, and top-bar Back button)

## Phase 3: Root App & System Back Handling

- [ ] T004 Update `shared/src/App.kt` to host `AppNavigator(InMemoryNoteRepository())`, recompose on dispatched actions, and switch between `NotesListScreen` and `NoteDetailScreen`
- [ ] T005 Wire Android system `BackHandler` in `androidApp/src/MainActivity.kt` (or `NoteDetailScreen`) when `NoteDetail` is active so system Back dispatches `goBack` to `:core`

## Phase 4: Verification

- [ ] T006 Build `androidApp` with `.\kotlin.bat build -m androidApp` and verify zero compilation errors
- [ ] T007 Run `node --experimental-strip-types --test tests/note-app.test.ts` to confirm headless `:core` behavioral tests remain 100% passing
