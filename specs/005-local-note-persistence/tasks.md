# Tasks: Local Note Persistence

**Input**: Design documents from `specs/005-local-note-persistence/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, and `contracts/local-note-storage.md`

**Tests**: Focused Kotlin persistence and Core failure tests are included because the plan and acceptance scenarios require restart, corruption, and failure verification. The existing TypeScript bridge journeys remain in-memory and unchanged.

**Organization**: Tasks are grouped by the three user stories in `spec.md`; each story has an independent verification criterion.

## Phase 1: Setup

**Purpose**: Register the storage adapter and its multiplatform file-system dependency.

- [X] T001 [P] Add the compatible Okio KMP version to `libs.versions.toml`, create `persistence/module.yaml` targeting Android and JVM with dependencies on `../core`, Okio, and `kotlinx-serialization-json`, and register the module in `project.yaml`.

## Phase 2: Foundational

**Purpose**: Define the platform-independent storage failure type required by the adapter and Core.

- [X] T002 [P] Add `NoteStorageException` in `core/src/repository/NoteStorageException.kt`; keep the public error contract independent of Okio and JSON exception types.

**Checkpoint**: The persistence module and Core error boundary are ready before story implementation.

## Phase 3: User Story 1 — Keep Notes Across App Restarts (Priority: P1) 🎯 MVP

**Goal**: Persist note creation, updates, and deletions locally so the same collection is available after reopening the app.

**Independent Test**: Using an isolated directory, create, read, update, and delete notes; recreate the repository and verify saved content, update times, and newest-first ordering.

### Tests for User Story 1

> Write the tests first and verify they fail against the missing/incomplete adapter.

- [X] T003 [US1] Add tests in `persistence/test/JsonFileNoteRepositoryTest.kt` for a missing store, CRUD, newest-first ordering, and repository recreation; assert note bodies “preserve its original whitespace and content” and update times follow “Epoch-millisecond timestamp updated when a note is created or saved.”

### Implementation for User Story 1

- [X] T004 [US1] Implement `JsonFileNoteRepository` in `persistence/src/JsonFileNoteRepository.kt`; store notes and `nextId` in `notes.json`, preserve note fields and body content, sort reads newest first, and replace the completed document atomically before updating the in-memory snapshot.
- [X] T005 [P] [US1] Inject the production repository into `shared/src/NoteAppViewModel.kt` and `shared/src/App.kt`; add the direct persistence/Core dependencies in `androidApp/module.yaml` and construct the repository from Android `Context.filesDir` plus a system clock in `androidApp/src/MainActivity.kt`. Keep previews and the JVM bridge on the in-memory repository.

**Checkpoint**: A user can create, edit, save, view, and delete notes with those changes surviving repository recreation; the Android app uses local storage.

## Phase 4: User Story 2 — Continue Using Notes Without Data Loss (Priority: P1)

**Goal**: Keep IDs stable and unique across deletions and repeated app launches.

**Independent Test**: Create multiple notes, delete the highest-numbered note, create another, and recreate the repository at least 10 times; verify no existing note is overwritten or duplicated.

### Tests for User Story 2

- [X] T006 [P] [US2] Add ID-continuity and repeated-reopen tests in `persistence/test/NoteIdContinuityTest.kt`; enforce the data-model rule: “Generated IDs use the existing `note-N` convention and are not reused after deletion.”

### Implementation for User Story 2

- [X] T007 [US2] Validate the persisted ID counter in `persistence/src/JsonFileNoteRepository.kt`; enforce “`nextId` must be positive and greater than any generated ID already in the collection,” and never decrease the counter on save or delete.

**Checkpoint**: Deleting the newest note and creating another cannot cause an ID collision, including after app restarts.

## Phase 5: User Story 3 — Know When a Note Was Not Saved (Priority: P2)

**Goal**: Surface storage read/write failures without losing editor content or presenting failure as an empty or successful result.

**Independent Test**: Inject read and write failures and malformed data; verify the user-visible error state, retained draft, no false navigation, and no empty-list fallback.

### Tests for User Story 3

- [X] T008 [P] [US3] Add malformed-document and injected I/O failure tests in `persistence/test/JsonFileNoteRepositoryFailureTest.kt`; verify failures do not replace the prior document or mutate the in-memory snapshot.
- [X] T009 [P] [US3] Add Core ViewModel failure tests in `core/test/vm/NoteStorageFailureTest.kt`; use the real navigator/ViewModels with a failing repository fixture to verify list-read, open-note, save, and delete errors appear in introspected state.

### Implementation for User Story 3

- [X] T010 [P] [US3] Translate expected Okio I/O and JSON decoding failures into `NoteStorageException` in `persistence/src/JsonFileNoteRepository.kt`; do not turn unreadable data into an empty collection or report a failed write as successful.
- [X] T011 [P] [US3] Handle `NoteStorageException` in `core/src/vm/NotesListViewModel.kt` and `core/src/vm/NoteDetailViewModel.kt`; keep the editor and draft intact on save/delete errors, remain on the list if opening a note fails, and make `shared/src/ui/NotesListScreen.kt` show a load error instead of the ordinary empty-state message.

**Checkpoint**: Read, save, and delete failures are visible; failed mutations do not navigate away or claim success.

## Phase 6: Polish & Cross-Cutting Validation

**Purpose**: Verify the integrated feature and existing behavior.

- [X] T012 Run the persistence and Core tests, `node tests/note-app.test.ts`, and `./kotlin build -m androidApp` following `specs/005-local-note-persistence/quickstart.md`; resolve regressions in the affected module source and test files.
- [X] T013 Verify offline create, edit, close/reopen, and delete on an Android device or emulator using `specs/005-local-note-persistence/quickstart.md`; confirm normal save/delete operations meet the 2-second target.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001; required before adapter work.
- **Foundational (Phase 2)**: T002; required before adapter error translation and Core error handling.
- **User Stories (Phases 3–5)**: Begin after setup and foundation. US2 extends the repository introduced in US1; US3 relies on the adapter and Android integration from US1.
- **Polish (Phase 6)**: T012 and T013 run after the desired stories are complete; device verification follows the build.

### User Story Dependencies

- **US1 (P1)**: Starts after T001 and T002. It delivers the first usable persistent CRUD increment.
- **US2 (P1)**: Requires the US1 repository from T004; T006 and T005 can proceed in parallel, then T007 hardens ID continuity.
- **US3 (P2)**: Requires the repository and app wiring from US1 plus the ID validation in T007. Its two test tasks can proceed in parallel; the adapter and Core/UI error implementations can then proceed in parallel.

### Task Dependency Graph

```text
T001 ─┬─> T003 ─> T004 ─┬─> T005 ─────────────────┐
      │                 └─> T006 ─> T007 ─┬─> T008 ─> T010 ─┐
T002 ─┘                                    └─> T009 ─> T011 ─┴─> T012 ─> T013
```

T005 and T006 may run in parallel after T004. T008 and T009 are independent
failure-test tasks; after they pass, T010 and T011 touch separate modules and
may run in parallel.

## Parallel Opportunities

- **Setup/foundation**: T001 and T002 touch separate files and can run in parallel.
- **US1**: Keep T003 test-first, then implement T004; production wiring T005 follows the adapter.
- **US2**: T005 and T006 can run in parallel after T004; T007 follows the ID-continuity tests.
- **US3**: T008 and T009 can run in parallel. After both test sets are written and fail as expected, T010 and T011 can run in parallel.
- **Polish**: T012 and T013 are sequential because manual device checks follow the successful build.

### Parallel Example: User Story 1

```text
T003: Write and run the repository CRUD/recreation tests first.
T004: Implement the adapter after T003 confirms the missing behavior.
T005: Integrate production storage after T004 provides the repository.
```

### Parallel Example: User Story 2

```text
After T004:
Task: T005 — wire the Android app to the repository.
Task: T006 — add ID-continuity and repeated-reopen tests.
Then run T007 after T006.
```

### Parallel Example: User Story 3

```text
After T007:
Task: T008 — adapter corruption and I/O failure tests.
Task: T009 — Core ViewModel error-state tests.
After both tests are ready:
Task: T010 — adapter error translation.
Task: T011 — Core and UI error handling.
```

## Implementation Strategy

### MVP First

1. Complete T001–T002.
2. Complete US1 (T003–T005) and verify repository recreation and Android wiring.
3. US1 is the smallest demonstrable persistence increment. Since US2 is also
   P1, include T006–T007 before treating the feature as release-ready.

### Incremental Delivery

1. Deliver durable CRUD and app integration (US1).
2. Add ID continuity and repeated-reopen guarantees (US2).
3. Add visible storage failure handling (US3).
4. Run all validation in T012 and T013; preserve the existing bridge fixture and journeys throughout.
