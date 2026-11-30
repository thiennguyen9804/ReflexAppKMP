
Create the project constitution for a Kotlin Multiplatform (KMP) Note-Taking app with 2 screens: **Notes List** and **Note Detail/Editor**.

This project must strictly follow the **Reflex Architecture** defined in our `reflex-architecture` skill. Enforce these project-specific boundaries and gates:

1. **KMP Module Split:** Put all business logic, navigation, ViewModels, and Introspection Nodes in `:core` (`src`) with zero UI imports (`Compose`, `UIKit`, `SwiftUI`, `android.*`). `:core` must compile and run headlessly on the JVM (`jvmMain`).
2. **Headless JVM Bridge:** Expose a lightweight JVM CLI runner entrypoint that connects `:core` (with in-memory fixtures) to our shared TypeScript `reflex-cli` over `stdin`/`stdout` NDJSON (`ls` and `do`).
3. **Definition of Done:** Every user journey must be verified by grey-box behavioral tests written once in TypeScript against the headless KMP core—no emulators or simulators required.
