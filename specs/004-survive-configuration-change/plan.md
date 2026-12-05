# Implementation Plan: Survive Configuration Change

**Feature:** 004-survive-configuration-change
**Spec:** [spec.md](spec.md)
**Date:** 2026-12-04
**Status:** Ready for tasks

---

## Constitution Check

| Principle | Status | Notes |
|-----------|--------|-------|
| I. KMP Module Split — `:core` has zero UI imports | ✅ Pass | No `:core` changes; `NoteAppViewModel` lives in `shared` |
| I. UI layers are thin declarative shells | ✅ Pass | `App.kt` and screens remain declarative; no business logic added |
| II. Elm-Style ViewModels unchanged | ✅ Pass | `:core` ViewModels & reducers untouched |
| III. Introspection Contract unchanged | ✅ Pass | `AppNavigator.introspect()` & `dispatch()` unchanged |
| IV. Headless JVM Bridge unchanged | ✅ Pass | Bridge code unaffected |
| V. Grey-box tests continue to pass | ✅ Pass | `tests/note-app.test.ts` continues to run against `:core` |

**Gate result: PASS** — no constitution violations.

---

## Technical Context

| Item | Decision |
|------|----------|
| State holder | `NoteAppViewModel : androidx.lifecycle.ViewModel` in `shared/src/NoteAppViewModel.kt` |
| Dependency | `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0` (already in `shared/module.yaml`) |
| Host `ViewModelStoreOwner` | `MainActivity : ComponentActivity()` (already in `androidApp`) |
| `:core` changes | **None** |
| New dependencies | **None** |

See [research.md](research.md) for rationale and alternatives considered.

---

## Implementation Phases

### Phase 1 — Create `NoteAppViewModel` in `shared`

**File:** `shared/src/NoteAppViewModel.kt`

- Subclass `androidx.lifecycle.ViewModel()`.
- Own `private val repository = InMemoryNoteRepository()` and `private val navigator = AppNavigator(repository)`.
- Track `private var version by mutableIntStateOf(0)` to trigger Compose recomposition whenever `navigator.dispatch(...)` returns `true`.
- Expose:
  - `val focusedNode: IntrospectionNodeData` (reads `version` and returns `navigator.introspect()`)
  - `val isDetail: Boolean` (`focusedNode.name == "NoteDetail"`)
  - `val listState: NotesListUiState` (`NotesListUiState.from(focusedNode.state)`)
  - `val detailState: NoteDetailUiState` (`NoteDetailUiState.from(focusedNode.state)`)
  - `fun dispatch(action: String, payload: JsonObject? = null): Boolean`

---

### Phase 2 — Wire `NoteAppViewModel` into `App.kt`

**File:** `shared/src/App.kt`

- Add default parameter `appViewModel: NoteAppViewModel = viewModel { NoteAppViewModel() }` to `App(...)` using `androidx.lifecycle.viewmodel.compose.viewModel`.
- Remove local `remember { AppNavigator(InMemoryNoteRepository()) }` and `var version by remember { mutableIntStateOf(0) }`.
- Read `isDetail`, `listState`, `detailState`, and call `appViewModel.dispatch(...)`.
- Keep `LaunchedEffect(isDetail)` calling `onRegisterBackHandler(if (isDetail) { { appViewModel.dispatch("goBack") } } else null)` so system back is re-registered immediately after Activity recreation.

---

### Phase 3 — Build & Verify

1. Build `androidApp` (`.\kotlin.bat build -m androidApp`) → exit code 0.
2. Verify `:core` has zero changes (`git diff --stat core/`).
3. Run `.\kotlin.bat build -m jvm-bridge` and `node tests/note-app.test.ts` → all 5 tests pass.

---

## Artifact Index

| Artifact | Path |
|----------|------|
| Specification | [spec.md](spec.md) |
| Research | [research.md](research.md) |
| Data Model | [data-model.md](data-model.md) |
| State Retention Contract | [contracts/state-retention-contract.md](contracts/state-retention-contract.md) |
| Quickstart | [quickstart.md](quickstart.md) |
| Quality Checklist | [checklists/requirements.md](checklists/requirements.md) |

---

## Files Changed

| File | Change |
|------|--------|
| `shared/src/NoteAppViewModel.kt` | **New** — `ViewModel` retaining `InMemoryNoteRepository` + `AppNavigator` across config changes |
| `shared/src/App.kt` | **Modified** — obtains `NoteAppViewModel` via `viewModel { NoteAppViewModel() }` |

**Zero files changed in `:core`.**
