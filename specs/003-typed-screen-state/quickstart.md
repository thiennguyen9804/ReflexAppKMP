# Quickstart: Typed Screen State

**Feature:** 003-typed-screen-state
**Date:** 2026-11-30

---

## Goal

Verify that:
1. `NotesListScreen` and `NoteDetailScreen` accept typed state data classes instead of `JsonObject`
2. The `androidApp` still builds successfully
3. All five grey-box behavioral tests still pass

---

## Prerequisites

| Requirement | Check |
|------------|-------|
| Kotlin toolchain cached | `%LOCALAPPDATA%\JetBrains\Kotlin\cli\kotlin-cli-0.14.0` exists |
| Node.js ≥ 18 | `node --version` |
| TypeScript available | `npx tsx --version` or `node tests/note-app.test.ts` runs |
| Project root | `c:\Users\thienhnnguyen\Downloads\code\reflex_repo\ReflexAppKMP` |

---

## Step 1: Verify no JSON parsing in screens

After implementation, run a grep to confirm zero JSON imports in the two screen files:

```powershell
# From project root — expect no output (zero matches)
Select-String -Path "shared\src\ui\NotesListScreen.kt","shared\src\ui\NoteDetailScreen.kt" `
              -Pattern "jsonPrimitive|jsonArray|jsonObject|booleanOrNull|JsonObject"
```

**Expected:** No output. Any match = implementation incomplete.

---

## Step 2: Build the Android app

```powershell
# From project root (outside sandbox, to allow toolchain access)
.\kotlin.bat build -m androidApp
```

**Expected output:**
```
Build successful
```

**Failure:** Any compile error means a typed state field was misspelled or the mapping was not wired into `App.kt`.

---

## Step 3: Run grey-box behavioral tests

```powershell
# Build core + bridge first
.\kotlin.bat build -m jvm-bridge

# Run TypeScript tests
node tests/note-app.test.ts
```

**Expected output:**
```
✓ creates a note
✓ edits a note
✓ deletes a note
✓ navigates back from detail
✓ blocks saving an empty note
```

All 5 tests must pass. Any failure means `:core` was accidentally modified.

---

## Step 4: Verify `:core` unchanged

```powershell
# Confirm zero modifications in core (requires git)
git diff --stat core/
```

**Expected:** No output (zero diff lines in `core/`).

---

## Step 5: Confirm preview compiles (optional)

If Android Studio is available, open `shared/src/ui/NotesListScreen.kt` and verify the `@Preview` composable renders without errors in the preview pane. It should construct `NotesListUiState(...)` directly with no JSON.

---

## Mapping Reference

See [`contracts/ui-state-mapping.md`](contracts/ui-state-mapping.md) for the full field-by-field JSON → typed state mapping contract.

## Data Model Reference

See [`data-model.md`](data-model.md) for entity definitions and relationships.
