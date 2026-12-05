# Quickstart: Survive Configuration Change

**Feature:** 004-survive-configuration-change
**Date:** 2026-12-04

---

## Step 1: Build the Android app

```powershell
.\kotlin.bat build -m androidApp
```

**Expected:** `Build successful` with exit code 0.

---

## Step 2: Verify `:core` is unchanged & grey-box tests pass

```powershell
git diff --stat core/
.\kotlin.bat build -m jvm-bridge
node tests/note-app.test.ts
```

**Expected:**
- `git diff --stat core/` produces no output.
- All 5 tests in `tests/note-app.test.ts` pass (`pass 5`, `fail 0`).

---

## Step 3: Manual verification on Android Emulator / Device (optional)

1. Install and launch `androidApp`.
2. Tap `+`, enter Title `"Rotation Test"` and Body `"Keep me"`, tap **Save**.
3. Rotate device to landscape → `"Rotation Test"` remains in `NotesList`.
4. Tap `+`, type `"Unsaved Draft"` without saving, then rotate back to portrait.
   - Verify app stays on `NoteDetail` with `"Unsaved Draft"` still in the Title field.
5. Press system **Back** → verifies app returns to `NotesList` (does not exit app), discarding the unsaved draft.
