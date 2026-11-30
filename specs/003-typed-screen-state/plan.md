# Implementation Plan: Typed Screen State

**Feature:** 003-typed-screen-state
**Spec:** [spec.md](spec.md)
**Date:** 2026-11-30
**Status:** Ready for tasks

---

## Constitution Check

| Principle | Status | Notes |
|-----------|--------|-------|
| I. KMP Module Split — `:core` has zero UI imports | ✅ Pass | No `:core` changes in this feature |
| I. UI layers are thin declarative shells | ✅ Pass | Screens observe typed state, no logic |
| II. Elm-Style ViewModels unchanged | ✅ Pass | ViewModels in `:core` are untouched |
| III. Introspection Contract unchanged | ✅ Pass | `JsonObject` state from `:core` is preserved |
| IV. Headless JVM Bridge unchanged | ✅ Pass | Bridge code is not affected |
| V. Grey-box tests continue to pass | ✅ Pass | Tests interact with `:core` only |

**Gate result: PASS** — no constitution violations.

---

## Technical Context

| Item | Decision |
|------|----------|
| New file | `shared/src/ui/UiState.kt` |
| Mapping pattern | `companion object { fun from(json: JsonObject): T }` |
| Mapping call site | `App.kt` only |
| `isEmpty` source | Direct from JSON (not re-derived) |
| `updatedAt` type | `Long` (epoch ms) |
| `:core` changes | **None** |
| New module dependencies | **None** |
| Test changes | **None** |

See [research.md](research.md) for full rationale.

---

## Implementation Phases

### Phase 0 — Research ✅ (complete)

Decisions resolved: file location, mapping pattern, field types, `isEmpty` source. See [research.md](research.md).

---

### Phase 1 — Typed UI State Classes

**File:** `shared/src/ui/UiState.kt`

Create three data classes with `companion object { fun from(json: JsonObject) }` factory functions:

1. `NoteSummaryUi(id, title, preview, updatedAt: Long)`
2. `NotesListUiState(notes, isEmpty, errorMessage)` + `from()` factory
3. `NoteDetailUiState(noteId, title, body, hasUnsavedChanges, isNewNote, errorMessage)` + `from()` factory

The `from()` functions must handle:
- `JsonNull` for `noteId` and `errorMessage` → Kotlin `null`
- Missing keys → safe defaults (empty string, false, true per field)
- `jsonArray` → `List<NoteSummaryUi>` via inner `NoteSummaryUi.from()`

See [contracts/ui-state-mapping.md](contracts/ui-state-mapping.md) for exact field mappings.

---

### Phase 2 — Update `NotesListScreen`

**File:** `shared/src/ui/NotesListScreen.kt`

- Change `state: JsonObject` parameter to `state: NotesListUiState`
- Replace all `state["key"]?.jsonPrimitive?....` calls with `state.field` property access
- Remove all `kotlinx.serialization.json.*` imports
- Update `@Preview` to construct `NotesListUiState(...)` directly

---

### Phase 3 — Update `NoteDetailScreen`

**File:** `shared/src/ui/NoteDetailScreen.kt`

- Change `state: JsonObject` parameter to `state: NoteDetailUiState`
- Replace all `state["key"]?.jsonPrimitive?....` and `JsonNull` checks with `state.field`
- Remove all `kotlinx.serialization.json.*` imports
- Update `@Preview` to construct `NoteDetailUiState(...)` directly

---

### Phase 4 — Update `App.kt` wiring

**File:** `shared/src/App.kt`

- After `val focused = remember(version) { navigator.introspect() }`
- Add: `val listState = remember(version) { NotesListUiState.from(focused.state) }`
- Add: `val detailState = remember(version) { NoteDetailUiState.from(focused.state) }`
- Pass `listState` to `NotesListScreen(state = listState, ...)`
- Pass `detailState` to `NoteDetailScreen(state = detailState, ...)`
- Keep `focused.name == "NoteDetail"` check for screen routing (unchanged)
- Remove `JsonObject`/`buildJsonObject` import if no longer needed directly

---

### Phase 5 — Build & Verify

1. Run `.\kotlin.bat build -m androidApp` → must exit code 0
2. Run grep to assert zero JSON imports in screen files
3. Run `node tests/note-app.test.ts` → all 5 tests must pass
4. Confirm `:core` diff is empty

See [quickstart.md](quickstart.md) for exact commands.

---

## Artifact Index

| Artifact | Path |
|----------|------|
| Specification | [spec.md](spec.md) |
| Research | [research.md](research.md) |
| Data Model | [data-model.md](data-model.md) |
| Mapping Contract | [contracts/ui-state-mapping.md](contracts/ui-state-mapping.md) |
| Quickstart | [quickstart.md](quickstart.md) |
| Quality Checklist | [checklists/requirements.md](checklists/requirements.md) |

---

## Files Changed

| File | Change |
|------|--------|
| `shared/src/ui/UiState.kt` | **New** — typed state data classes + mappers |
| `shared/src/ui/NotesListScreen.kt` | **Modified** — typed state parameter, remove JSON |
| `shared/src/ui/NoteDetailScreen.kt` | **Modified** — typed state parameter, remove JSON |
| `shared/src/App.kt` | **Modified** — call `from()` mappers, pass typed state |

**Zero files changed in `:core`.**
