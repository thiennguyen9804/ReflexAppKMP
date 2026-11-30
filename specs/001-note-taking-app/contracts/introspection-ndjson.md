# Contract: Introspection NDJSON Protocol

All communication between `reflex-cli.ts` and `:jvm-bridge` uses newline-delimited JSON (NDJSON) over `stdin` / `stdout`.

## Requests

- Inspect current focused screen:
  ```json
  { "cmd": "ls" }
  ```
- Dispatch an action to the focused screen (or ancestor navigator):
  ```json
  { "cmd": "do", "action": "CreateNote" }
  { "cmd": "do", "action": "UpdateTitle", "payload": { "title": "Shopping List" } }
  ```

## Responses

### `NotesList` Focused Node
```json
{
  "status": "ok",
  "focusedNode": {
    "name": "NotesList",
    "state": {
      "notes": [],
      "isEmpty": true,
      "errorMessage": null
    },
    "actions": [
      { "name": "CreateNote", "schema": null },
      { "name": "OpenNote", "schema": { "noteId": "string" } },
      { "name": "DeleteNote", "schema": { "noteId": "string" } }
    ]
  }
}
```

### `NoteDetail` Focused Node
```json
{
  "status": "ok",
  "focusedNode": {
    "name": "NoteDetail",
    "state": {
      "noteId": null,
      "title": "",
      "body": "",
      "hasUnsavedChanges": false,
      "isNewNote": true,
      "errorMessage": null
    },
    "actions": [
      { "name": "UpdateTitle", "schema": { "title": "string" } },
      { "name": "UpdateBody", "schema": { "body": "string" } },
      { "name": "Save", "schema": null },
      { "name": "Delete", "schema": null },
      { "name": "goBack", "schema": null }
    ]
  }
}
```
