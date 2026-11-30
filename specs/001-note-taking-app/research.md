# Research: KMP Amper + Reflex Architecture

## Decisions

### 1. Build System & Module Layout (Amper)
- **Decision**: Use the existing JetBrains Amper setup (`project.yaml`, `module.yaml`) to define `:core` (`product: lib`, `platforms: [jvm, android, iosArm64, iosSimulatorArm64, iosX64]`) and `:jvm-bridge` (`product: jvm/app`, depending on `../core`).
- **Rationale**: Matches the repository's existing Amper configuration (`androidApp`, `shared`) without introducing a conflicting Gradle setup.

### 2. JSON Introspection & NDJSON Serialization
- **Decision**: Use `kotlinx.serialization.json` (`JsonObject`, `JsonPrimitive`, `buildJsonObject`) in `:core` for `IntrospectionNode` (`name`, `state`, `actions`) and `BridgeResponse` (`status`, `focusedNode`, `error`).
- **Rationale**: Pure Kotlin Multiplatform library with zero JVM/Android-only reflection dependencies, ensuring `:core` compiles cleanly across all KMP targets.

### 3. TypeScript Test Runner
- **Decision**: Implement `tests/reflex-cli.ts` and `tests/note-app.test.ts` runnable via `bun test` or `npx tsx` / `node --test`, spawning the `:jvm-bridge` process via `child_process.spawn`.
- **Rationale**: Aligns with the `reflex-architecture` skill's reference `ReflexBridge` implementation and provides sub-5-second grey-box execution.
