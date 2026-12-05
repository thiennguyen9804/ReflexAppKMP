# Tasks: Survive Configuration Change

**Feature:** 004-survive-configuration-change
**Spec:** [spec.md](spec.md)
**Plan:** [plan.md](plan.md)
**Generated:** 2026-12-04

---

## Implementation Strategy

**MVP scope:** T001–T006 (self-contained, sequential implementation and verification).

**Delivery order:**
1. Create `NoteAppViewModel` in `shared/src/NoteAppViewModel.kt` to retain `InMemoryNoteRepository` and `AppNavigator` across configuration changes.
2. Wire `NoteAppViewModel` into `shared/src/App.kt` via `viewModel { NoteAppViewModel() }` and verify `BackHandler` re-registration.
3. Build `androidApp`, verify `:core` is untouched, and run grey-box behavioral tests.

---

## Phase 1: Setup & Verification

- [X] T001 Verify `shared/module.yaml` includes `lifecycle-viewmodel-compose` and review `shared/src/App.kt` and `androidApp/src/MainActivity.kt`

---

## Phase 2: Retain Application State Across Configuration Changes (US1, US2)

- [X] T002 [US1] [US2] Create `shared/src/NoteAppViewModel.kt` subclassing `androidx.lifecycle.ViewModel`:
  - Own `private val repository = InMemoryNoteRepository()` and `private val navigator = AppNavigator(repository)`
  - Track `private var version by mutableIntStateOf(0)` so Compose recomposes when state changes
  - Expose `val focusedNode: IntrospectionNodeData` (reading `version` and returning `navigator.introspect()`), `val isDetail: Boolean`, `val listState: NotesListUiState`, `val detailState: NoteDetailUiState`, and `fun dispatch(action: String, payload: JsonObject? = null): Boolean`

- [X] T003 [US1] [US2] Update `shared/src/App.kt` to obtain `appViewModel: NoteAppViewModel = viewModel { NoteAppViewModel() }` (using `androidx.lifecycle.viewmodel.compose.viewModel`):
  - Remove local `remember { AppNavigator(InMemoryNoteRepository()) }` and `var version by remember { mutableIntStateOf(0) }`
  - Read `appViewModel.isDetail`, `appViewModel.listState`, and `appViewModel.detailState`
  - Dispatch screen actions and `goBack` via `appViewModel.dispatch(...)`
  - Keep `LaunchedEffect(isDetail)` calling `onRegisterBackHandler(if (isDetail) { { appViewModel.dispatch("goBack") } } else null)` so system back re-registers after Activity recreation

---

## Phase 3: Build & Verify (US3)

- [X] T004 [US3] Build `androidApp` by running `.\kotlin.bat build -m androidApp` from the project root (outside sandbox); confirm exit code 0 and `Build successful`

- [X] T005 [P] [US3] Verify `:core` has zero modifications by running `git diff --stat core/` and confirming empty output

- [X] T006 [US3] Run grey-box behavioral tests by executing `.\kotlin.bat build -m jvm-bridge` and `node tests/note-app.test.ts`; confirm all 5 tests pass (`pass 5`, `fail 0`)

---

## Dependency Graph

```
T001 (verify deps & wiring)
  └── T002 (NoteAppViewModel.kt)
        └── T003 (App.kt wiring)
              ├── T004 (androidApp build)
              ├── T005 [P] (core diff check)
              └── T006 (jvm-bridge + grey-box tests)
```

---

## Independent Test Criteria Per User Story

| Story | Verification Criterion |
|-------|------------------------|
| US1 | `NoteAppViewModel` owns `InMemoryNoteRepository` inside `ViewModelStoreOwner`, retaining saved notes across Activity recreation |
| US2 | `NoteAppViewModel` owns `AppNavigator` (active screen + `NoteDetailViewModel` draft/error state) and `App.kt` re-registers `BackHandler` on recomposition |
| US3 | `.\kotlin.bat build -m androidApp` exits 0, `git diff --stat core/` is empty, and `node tests/note-app.test.ts` passes 5/5 |
