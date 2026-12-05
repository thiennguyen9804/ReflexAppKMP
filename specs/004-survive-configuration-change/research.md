# Research: Survive Configuration Change

**Feature:** 004-survive-configuration-change
**Date:** 2026-12-04

---

## Decision 1: How should state survive Android configuration changes?

**Decision:** Introduce a `NoteAppViewModel : androidx.lifecycle.ViewModel` in the `shared` module, obtained in `App()` via `androidx.lifecycle.viewmodel.compose.viewModel { NoteAppViewModel() }`.

**Rationale:**
- `shared/module.yaml` already declares `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0` and `lifecycle-runtime-compose:2.11.0`.
- `MainActivity` extends `ComponentActivity`, which provides a `ViewModelStoreOwner` that Android retains across all configuration changes (screen rotation, dark/light theme toggle, font scale, locale, multi-window resize).
- Scoping `InMemoryNoteRepository` and `AppNavigator` inside `NoteAppViewModel` preserves:
  1. All saved notes in `InMemoryNoteRepository`.
  2. Current navigation state (`activeDetail != null` vs `NotesList`).
  3. All unsaved editor draft fields (`title`, `body`, `hasUnsavedChanges`, `isNewNote`, `noteId`, `errorMessage`).
- Keeps `:core` 100% pure KMP with zero Android/Lifecycle imports (Constitution Principle I).

**Alternatives considered:**
- `android:configChanges` in `AndroidManifest.xml` — rejected; suppresses Activity recreation instead of properly surviving it, and breaks resource/theme/locale reloads.
- `rememberSaveable` with JSON serialization — rejected; requires custom `Saver` boilerplate for `InMemoryNoteRepository` + `AppNavigator` + `NoteDetailViewModel` internal state, and is unnecessary when `ViewModel` retention is idiomatic and already in `libs.versions.toml`.
- Process-singleton `object` — rejected; leaks state across Activity finish/back-exit, whereas `ViewModelStoreOwner` clears cleanly when the Activity is actually finished.

---

## Decision 2: Where does `NoteAppViewModel` live?

**Decision:** `shared/src/NoteAppViewModel.kt` (package `org.example.reflexarchkmp`).

**Rationale:**
- `shared` already targets `[ android ]` and includes `lifecycle-viewmodel-compose:2.11.0`.
- `:core` stays untouched and headless.
- `App.kt` becomes even simpler: it observes `viewModel`'s state and forwards actions to `viewModel.dispatch(action, payload)`.

**Alternatives considered:**
- Placing `ViewModel` in `:core` — rejected; violates Constitution Principle I (no Android/Jetpack Lifecycle dependencies in `:core`).
- Placing `ViewModel` in `androidApp` — rejected; `App()` lives in `shared` and `shared` already owns the `lifecycle-viewmodel-compose` dependency.

---

## Decision 3: How does system `BackHandler` survive rotation?

**Decision:** Keep `LaunchedEffect(isDetail)` in `App.kt` calling `onRegisterBackHandler(if (isDetail) { { viewModel.dispatch("goBack") } } else null)`.

**Rationale:**
- When `MainActivity` is recreated on rotation, its local `backAction` state resets to `null`.
- On first composition of the recreated `App()`, `isDetail` is read from the surviving `NoteAppViewModel`, so `LaunchedEffect(isDetail)` immediately executes and re-registers `{ viewModel.dispatch("goBack") }` when `isDetail == true`.

---

## Technical Context Summary

| Item | Resolved Value |
|------|---------------|
| State holder class | `NoteAppViewModel : ViewModel()` in `shared/src/NoteAppViewModel.kt` |
| Lifecycle dependency | Already present in `shared/module.yaml` (`lifecycle-viewmodel-compose:2.11.0`) |
| `:core` changes | **None** |
| `androidApp` changes | **None** (optional/none; `ComponentActivity` already provides `ViewModelStoreOwner`) |
| Test impact | Zero — `tests/note-app.test.ts` continues to run against `:core` + `:jvm-bridge` |
