# Tasks: Note-Taking App (2-Screen)

**Input**: Design documents from `specs/001-note-taking-app/`
**Prerequisites**: `plan.md`, `spec.md`, `data-model.md`, `contracts/introspection-ndjson.md`

## Phase 1: Setup (Amper Modules)

- [ ] T001 Register `core` and `jvm-bridge` modules in `project.yaml`
- [ ] T002 Create `core/module.yaml` as a KMP library (`jvm`, `android`, `iosArm64`, `iosSimulatorArm64`, `iosX64`) with `kotlinx-serialization-json` and zero UI imports
- [ ] T003 Create `jvm-bridge/module.yaml` as a `jvm/app` depending on `../core` and `kotlinx-serialization-json`

---

## Phase 2: Foundational Core (`:core`)

- [ ] T004 Create `Note` data class (`id`, `title`, `body`, `updatedAt`) in `core/src/model/Note.kt`
- [ ] T005 Create `Clock` and `NoteRepository` interfaces in `core/src/repository/NoteRepository.kt`
- [ ] T006 Implement `InMemoryNoteRepository` (starting with 0 notes, deterministic ID generator) and `FakeClock` in `core/src/repository/InMemoryNoteRepository.kt`
- [ ] T007 Implement `IntrospectionNode`, `IntrospectionAction`, and `BridgeResponse` serialization models in `core/src/introspection/IntrospectionNode.kt`

---

## Phase 3: User Story 1 - Notes List (`NotesListViewModel`)

- [ ] T008 Implement `NotesListViewModel` (`NotesListState`, `NotesListAction`, `NotesListMessage`, pure `update`) in `core/src/vm/NotesListViewModel.kt`
- [ ] T009 Implement `IntrospectionNode` mapping for `NotesListViewModel` exposing `CreateNote`, `OpenNote`, `DeleteNote`

---

## Phase 4: User Story 2 & 3 - Note Detail/Editor (`NoteDetailViewModel` & `AppNavigator`)

- [ ] T010 Implement `NoteDetailViewModel` (`NoteDetailState`, `NoteDetailAction`, `NoteDetailMessage`, pure `update`) in `core/src/vm/NoteDetailViewModel.kt`, including:
  - `UpdateTitle`, `UpdateBody`
  - `Save`: block with validation error if both `title` and `body` are blank; default `title` to `"Untitled"` if `title` is blank and `body` is non-blank; persist and navigate back
  - `Delete`: remove existing note and navigate back
- [ ] T011 Implement `AppNavigator` in `core/src/navigation/AppNavigator.kt` managing the 2-screen stack (`NotesList` ↔ `NoteDetail`), resolving `ls`/`do` to the deepest focused child, and propagating `goBack` downward

---

## Phase 5: Headless JVM Bridge (`:jvm-bridge`)

- [ ] T012 Implement `jvm-bridge/src/Main.kt` reading NDJSON (`ls`, `do`) from `stdin` and writing `BridgeResponse` JSON lines to `stdout` against `AppNavigator` + `InMemoryNoteRepository`

---

## Phase 6: TypeScript CLI & Grey-Box Behavioral Tests (`tests/`)

- [ ] T013 Create `tests/reflex-cli.ts` implementing `ReflexBridge` (`ls`, `do`, `close`) over `stdin`/`stdout` NDJSON
- [ ] T014 Create `tests/note-app.test.ts` verifying US1 (empty list, create, delete), US2 (edit, save, default `"Untitled"`, empty-note validation error, `goBack` discards unsaved changes), and US3 (delete from editor) with a zero-network guard
- [ ] T015 Build `:jvm-bridge` and run `tests/note-app.test.ts` to verify all grey-box behavioral tests pass headlessly
