# Data Model: Survive Configuration Change

**Feature:** 004-survive-configuration-change
**Module:** `shared` (`shared/src/NoteAppViewModel.kt`)
**Date:** 2026-12-04

---

## State Ownership Model

Previously, `App()` created `AppNavigator(InMemoryNoteRepository())` inside `remember { ... }`, tying its lifetime to the Compose composition (which is destroyed on Activity recreation).

With this feature, ownership moves to `NoteAppViewModel`, whose lifetime is tied to `ComponentActivity`'s `ViewModelStore`:

```
ComponentActivity (ViewModelStoreOwner)
  └── survives configuration changes
        └── NoteAppViewModel : ViewModel()
              ├── repository: InMemoryNoteRepository
              ├── navigator: AppNavigator(repository)
              └── version: Int (Compose mutableIntStateOf)
                    └── triggers recomposition on dispatch()
```

---

## Exposed State in `NoteAppViewModel`

| Property / Method | Type | Description |
|-------------------|------|-------------|
| `focusedNode` | `IntrospectionNodeData` | Current `navigator.introspect()` snapshot (re-evaluated when `version` increments) |
| `isDetail` | `Boolean` | `focusedNode.name == "NoteDetail"` |
| `listState` | `NotesListUiState` | Typed UI state mapped from `focusedNode.state` |
| `detailState` | `NoteDetailUiState` | Typed UI state mapped from `focusedNode.state` |
| `dispatch(action, payload)` | `Boolean` | Delegates to `navigator.dispatch(action, payload)` and increments `version` if handled |

---

## Lifecycle Across Configuration Change

1. **Before rotation (`NoteDetail` active, unsaved draft `"Draft"`):**
   - `NoteAppViewModel.navigator` holds `activeDetail` with `title = "Draft"`, `hasUnsavedChanges = true`.
2. **Configuration change occurs:**
   - `MainActivity` is destroyed and recreated by Android.
   - `ViewModelStore` is retained by Android; `NoteAppViewModel` instance is **not** recreated.
3. **After rotation:**
   - `App()` calls `viewModel { NoteAppViewModel() }` and receives the **same** `NoteAppViewModel` instance.
   - `isDetail` is still `true`, `detailState.title` is still `"Draft"`, `LaunchedEffect(isDetail)` re-registers `BackHandler`.
   - `NotesList` notes inside `repository` remain intact.
