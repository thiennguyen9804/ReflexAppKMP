# Research: Typed Screen State

**Feature:** 003-typed-screen-state
**Date:** 2026-11-30

---

## Decision 1: Where do typed UI state classes live?

**Decision:** `shared/src/ui/UiState.kt`

**Rationale:** The `shared` module is the Compose UI layer. It already imports from `core` transitively, and both `NotesListScreen.kt` and `NoteDetailScreen.kt` are in `shared/src/ui/`. Placing `UiState.kt` in the same package keeps the types co-located with the screens that use them and avoids creating a new module.

**Alternatives considered:**
- `:core` module — rejected; violates constitution principle I (no UI-related types in `:core`; `NotesListUiState` is a UI concern, not a core domain entity).
- Separate `ui-model` module — rejected; overkill for two data classes with no logic.

---

## Decision 2: Who owns the JsonObject → typed state mapping?

**Decision:** Mapping lives in `UiState.kt` as `companion object` factory functions (`NotesListUiState.from(json: JsonObject)` and `NoteDetailUiState.from(json: JsonObject)`), called from `App.kt`.

**Rationale:**
- Keeps `App.kt` clean (one call site per screen, no inline JSON parsing).
- Groups field-name constants and parsing logic with the data class definition.
- Easily unit-tested if needed: pass a `JsonObject`, assert a data class.

**Alternatives considered:**
- Inline mapping in `App.kt` — rejected; mixes wiring concerns with parsing logic.
- Extension functions in a separate `Mappers.kt` — acceptable but adds a file with no benefit for two classes.

---

## Decision 3: Field name constants vs. raw string literals

**Decision:** Use raw string literals inside the `from()` factory functions only, documented once per function. No separate constants file.

**Rationale:** The JSON keys are directly derived from the `:core` ViewModel state serialisation (e.g., `"title"`, `"noteId"`, `"isEmpty"`). The contract is already documented in `IntrospectionNode.kt`. Adding constants would duplicate the existing documentation without adding safety (the mapping is already the only place these strings appear in the UI layer).

**Alternatives considered:**
- `object JsonKeys` constants object — rejected; unnecessary indirection for 10 total fields.

---

## Decision 4: `isEmpty` derived vs. stored

**Decision:** Keep `isEmpty` as a stored field on `NotesListUiState`, mapping it directly from the JSON `"isEmpty"` key (which `:core`'s `NotesListViewModel` already computes).

**Rationale:** The UI layer should not recompute business logic (even trivial list-empty checks). It reads the `:core`'s authoritative value.

**Alternatives considered:**
- Derived property `val isEmpty get() = notes.isEmpty()` — rejected; would contradict `:core`'s explicit calculation and re-introduce logic in the UI layer.

---

## Decision 5: `updatedAt` type in `NoteSummaryUi`

**Decision:** `Long` (epoch milliseconds), matching `:core`'s `Note.updatedAt: Long`.

**Rationale:** No date formatting is in scope (per spec Out of Scope section). Using `Long` avoids adding a date-time library dependency to `shared`.

**Alternatives considered:**
- `Instant` / `kotlinx-datetime` — rejected; out of scope and adds a dependency.
- `String` — rejected; lossy and forces formatting in the mapping layer.

---

## Technical Context Summary

| Item | Resolved Value |
|------|---------------|
| New file location | `shared/src/ui/UiState.kt` |
| Mapping pattern | `companion object { fun from(json: JsonObject): T }` |
| `isEmpty` source | Direct from JSON (not derived) |
| `updatedAt` type | `Long` |
| `:core` changes | None |
| New module dependencies | None |
| Test impact | Zero — grey-box tests interact with `:core` only |
