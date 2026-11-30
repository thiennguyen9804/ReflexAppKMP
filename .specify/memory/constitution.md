<!--
Sync Impact Report:
- Version change: N/A → 1.0.0 (Initial ratification)
- Modified principles: None (initial creation)
- Added sections:
  - Core Principles (I. KMP Module Split & Headless Core, II. Strict Elm-Style ViewModels, III. Introspection Contract & Tree Resolution, IV. Headless JVM Bridge, V. Grey-Box Behavioral Testing & Definition of Done)
  - Scope & Application Boundaries
  - Governance
- Removed sections: None
- Follow-up TODOs: None
-->

# ReflexAppKMP Project Constitution

**Version:** 1.0.0
**Ratification Date:** 2026-11-29
**Last Amended Date:** 2026-11-29

## Core Principles

### I. KMP Module Split & Headless Core

All business logic, navigation stacks, ViewModels, and Introspection Nodes MUST reside in the `:core` Kotlin Multiplatform module (`src`). The `:core` module MUST contain zero UI framework imports (including `Compose`, `UIKit`, `SwiftUI`, and `android.*`).

- `:core` MUST compile and execute headlessly on the JVM (`jvmMain`) without requiring Android emulators, iOS simulators, or graphical display servers.
- External side effects (such as persistence, system clocks, and platform services) MUST be abstracted behind interfaces and injected into the `:core` root via constructor dependency inversion.
- Platform UI layers (Android/Compose, iOS/SwiftUI) MUST remain thin, declarative shells that only observe `ViewModel.state` and dispatch `ViewModel.send(action)`.

**Rationale:** Decoupling `:core` from UI frameworks enables fast, deterministic headless execution on the JVM and guarantees identical business logic across all target platforms.

### II. Strict Elm-Style ViewModels

Every screen in the application—specifically **Notes List** and **Note Detail/Editor**—MUST be backed by a ViewModel enforcing unidirectional data flow:

- `State`: Immutable data representing everything the user can observe on the screen.
- `Action`: Public sealed hierarchy/enum of user or CLI intents dispatched via `send(action)`.
- `Message`: Internal events (e.g., async repository results) merged with `Action`.
- `update(state, message)`: A pure reducer function that serves as the single place where state transitions occur.

**Rationale:** Pure reducers and immutable state eliminate race conditions, make state transitions predictable, and allow grey-box tests to assert exact state snapshots.

### III. Introspection Contract & Tree Resolution

Every Navigator and ViewModel MUST be wrapped in an Introspection Node forming a tree (`App Root` → `Navigator` → `Active Screen`).

- **Completeness:** Everything a user can see MUST be serialized in `state`, and every user-triggerable intent MUST be listed in `actions`.
- **No Logic in Nodes:** Introspection Nodes MUST NOT contain conditional guards (`if`/`else`) to hide or disable actions; all screen actions MUST be exposed, leaving the ViewModel's `update` reducer to handle no-ops or error states.
- **Tree Resolution:** Commands MUST resolve to the deepest focused child node in the navigation tree, with container actions (such as `goBack`) propagated downward from ancestor navigators.

**Rationale:** A uniform JSON introspection contract decouples behavioral verification from UI rendering and enables the shared TypeScript CLI to drive any screen identically.

### IV. Headless JVM Bridge

The project MUST expose a lightweight JVM CLI runner entrypoint that connects `:core` (wired with deterministic in-memory fixtures) to the shared TypeScript `reflex-cli` over `stdin`/`stdout` newline-delimited JSON (NDJSON).

- The bridge MUST support the `ls` command (inspecting the focused node's `name`, `state`, and `actions`) and the `do` command (dispatching an `action` with optional `payload`).
- The bridge MUST run as a standard headless JVM process with zero UI or network dependencies.

**Rationale:** An NDJSON stdio bridge provides a fast, zero-fluff transport between the TypeScript test runner and the Kotlin Multiplatform core.

### V. Grey-Box Behavioral Testing & Definition of Done

Every user journey across **Notes List** and **Note Detail/Editor** MUST be verified by grey-box behavioral tests written once in TypeScript against the headless KMP core.

- Tests MUST interact strictly through the Introspection Contract (`ls` to read `state`, `do` to dispatch `actions`)—never by inspecting private internals or rendering UI pixels.
- Tests MUST instantiate the real `:core` tree with deterministic in-memory fixtures; mocking internal ViewModels or reducers is prohibited.
- Behavioral tests MUST enforce a strict zero-network guard: any outbound HTTP or socket request MUST fail the test immediately.
- A feature or user journey is not considered complete until its TypeScript grey-box behavioral tests pass against the headless JVM bridge.

**Rationale:** "Share the Test, Not the Code" ensures behavioral parity and rapid agent feedback loops without slow emulators or fragile UI-scraping tests.

## Scope & Application Boundaries

- **Target Application:** Kotlin Multiplatform (KMP) Note-Taking application.
- **Screens:** Two primary screens—**Notes List** and **Note Detail/Editor**—managed by a headless Navigator in `:core`.
- **Verification Surface:** All core journeys (creating, viewing, editing, deleting, and navigating between notes) are verified headlessly via `reflex-cli` and TypeScript behavioral tests.

## Governance

- **Amendments:** Any change to these principles requires updating `.specify/memory/constitution.md`, incrementing the version according to semantic versioning, and recording a Sync Impact Report.
- **Versioning Policy:**
  - `MAJOR`: Backward-incompatible governance or principle removals/redefinitions.
  - `MINOR`: New principle/section added or materially expanded guidance.
  - `PATCH`: Clarifications, wording improvements, or non-semantic refinements.
- **Compliance Review:** All specifications, implementation plans, task lists, and pull requests MUST be checked against these principles before acceptance.
