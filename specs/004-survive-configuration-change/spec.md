# Feature Specification: Survive Configuration Change

**Feature Directory:** `specs/004-survive-configuration-change`
**Created:** 2026-12-04
**Status:** Draft

---

## Overview

Users interacting with the note-taking app on mobile devices frequently trigger configuration changes such as rotating the screen between portrait and landscape, toggling system dark/light mode, changing font scale, or resizing split-screen windows. Today, any configuration change resets the application state completely: saved notes vanish, open editors close, and typed drafts are lost. This feature ensures that all application state—saved notes, active screen, and in-progress edits—survives configuration changes seamlessly.

---

## Problem Statement

When a user rotates their device or changes a system display setting while using the app, the current screen is recreated from scratch. Any notes created during the session disappear, and if the user was composing or editing a note, they are unexpectedly kicked back to an empty Notes List with their unsaved text lost. Users expect their workspace to remain intact across configuration changes.

---

## User Scenarios & Testing

### US1 — Saved notes persist across configuration changes

**Actor:** Note-taking user on the Notes List screen
**Flow:**
1. User creates and saves one or more notes.
2. User triggers a configuration change (e.g., rotates the device from portrait to landscape, or toggles dark theme).
3. The Notes List screen re-renders in the new configuration.
4. All previously saved notes remain visible in the same order with their titles and previews intact.

**Acceptance criteria:**
- Zero saved notes are lost or duplicated after one or multiple consecutive configuration changes.
- Empty-state vs. populated-list display matches the state prior to the configuration change.

---

### US2 — Active screen and unsaved editor draft survive configuration changes

**Actor:** Note-taking user on the Note Detail / Editor screen
**Flow:**
1. User opens the Note Detail / Editor screen (either creating a new note or editing an existing note).
2. User types a title and/or body text without saving yet.
3. User triggers a configuration change (e.g., screen rotation).
4. The app remains on the Note Detail / Editor screen (not reset to Notes List).
5. The user's unsaved title, body text, new-vs-edit mode, and any visible validation error remain intact.
6. System back navigation still returns the user to the Notes List screen (discarding unsaved changes if they press back).

**Acceptance criteria:**
- Screen identity (new note vs. editing existing note) is preserved across configuration changes.
- Unsaved title and body edits are preserved character-for-character.
- Pressing Save after a configuration change saves the note and returns to the Notes List with all notes intact.
- Pressing system Back after a configuration change returns to the Notes List without crashing or exiting the app prematurely.

---

### US3 — Multiple rapid configuration changes & headless core parity

**Actor:** User rotating repeatedly / automated behavioral test suite
**Flow:**
1. User performs multiple configuration changes across both screens (e.g., rotate on Notes List, open Note Detail, type text, rotate again, save, rotate back).
2. Application behavior (saving, validation, deleting, back navigation) remains identical to pre-change behavior.
3. All existing headless behavioral tests continue to pass without modification.

**Acceptance criteria:**
- Repeated configuration changes never reset state or break navigation.
- Existing headless behavioral tests pass with zero regressions.

---

## Functional Requirements

### FR1 — Preserve application state across configuration changes

The application MUST retain its active navigation state, note collection, and in-progress editor state across any host configuration change (orientation change, theme/appearance change, font-scale change, locale change, or window resize) while the app process is active.

### FR2 — Preserve editor draft and validation state

While on the Note Detail / Editor screen, any unsaved `title`, `body`, `hasUnsavedChanges`, `isNewNote`, `noteId`, and `errorMessage` MUST remain intact after a configuration change.

### FR3 — Preserve navigation and back-button behavior

After a configuration change occurs on the Note Detail / Editor screen, both the on-screen Back button and the device's system Back gesture/button MUST continue to navigate back to the Notes List screen.

### FR4 — Single shared state owner across host recreations

Recreating the host screen/window during a configuration change MUST reconnect to the surviving application state owner rather than instantiating a fresh, empty state store.

### FR5 — Headless core & behavioral test compatibility

All core business logic MUST remain decoupled from platform UI frameworks, and all existing headless behavioral tests MUST continue to pass unchanged.

---

## Key Entities

- **Session Note Store**: Holds the in-memory collection of notes created/edited/deleted during the active app session.
- **Navigation & Screen State**: Tracks whether the user is viewing the Notes List or Note Detail / Editor, and holds the active screen's state (including unsaved draft fields and validation errors).

---

## Success Criteria

1. **100% state retention:** All saved notes and active screen fields (title, body, validation error, screen route) remain identical before and after a configuration change.
2. **Zero unexpected navigation resets:** Rotating or resizing while editing a note keeps the user on the editor 100% of the time.
3. **Working back navigation post-rotation:** System Back returns from editor to list after configuration changes 100% of the time.
4. **Green build & tests:** The mobile application compiles cleanly and 100% of existing headless behavioral tests pass without modification.

---

## Assumptions

- Configuration changes occur while the application process remains alive in memory.
- Long-term disk persistence across full app termination / device reboot is a separate concern and is not required by this feature.
- Only the existing two screens (Notes List and Note Detail / Editor) are in scope.

---

## Out of Scope

- Persistent database / disk storage across cold app restarts or OS process death.
- Cloud sync or multi-device state restoration.
- Adding new note fields, search, or new screens.
