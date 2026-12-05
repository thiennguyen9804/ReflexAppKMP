# State Retention Contract

**Feature:** 004-survive-configuration-change
**Scope:** Host UI wiring (`shared/src/NoteAppViewModel.kt` + `shared/src/App.kt`)

---

## Contract

1. **Retention across configuration changes:**
   - Obtaining `NoteAppViewModel` via `androidx.lifecycle.viewmodel.compose.viewModel { NoteAppViewModel() }` inside `App()` MUST return the existing instance across Activity recreations caused by configuration changes.
2. **Unchanged `:core` contract:**
   - `AppNavigator`, `NotesListViewModel`, `NoteDetailViewModel`, and `InMemoryNoteRepository` MUST NOT be modified.
3. **Back handler re-registration:**
   - Whenever `App()` composes with `isDetail == true` (including immediately after a configuration change), `onRegisterBackHandler` MUST be invoked with a non-null callback that dispatches `"goBack"`.
   - Whenever `isDetail == false`, `onRegisterBackHandler` MUST be invoked with `null`.
4. **Clean release on Activity finish:**
   - When the user finishes the Activity (e.g., presses system Back on `NotesList`), `ViewModelStore` is cleared normally.
