# Research: Local Note Persistence

## Decisions

### App-private internal storage

- **Decision**: Store `notes.json` under Android's app-specific internal
  persistent-files directory. The Android composition root supplies the
  directory to the repository; the adapter does not obtain a global context.
- **Rationale**: Android documents `Context.filesDir` as the location for
  persistent app-specific files. Other apps cannot access internal storage,
  no storage permission is required, and Android 10+ encrypts internal
  storage. This matches the MAUI app's use of its app-data directory.
- **Alternatives considered**: Cache storage is not durable and may be removed
  by the system. Shared/external storage is unnecessary for private notes and
  can expose data to other apps. Cloud storage is outside the feature scope.
- **Source**: [Android app-specific storage](https://developer.android.com/training/data-storage/app-specific).

### JSON snapshot with atomic replacement

- **Decision**: Store the complete note collection and next generated ID in a
  JSON document. Write each update to a temporary file in the same directory,
  then replace the active document using an atomic move before reporting
  success.
- **Rationale**: The active MAUI implementation uses a JSON snapshot with
  `NextId` and `Notes`, orders notes by update time, and writes via a temporary
  file followed by replacement. The KMP app currently has only an in-memory
  repository, so it has no legacy disk document to import. A whole-document
  snapshot is a small fit for the existing synchronous repository and keeps
  the save contract simple.
- **Alternatives considered**: SQLite is a reasonable choice for larger or
  relational datasets, but is unnecessary for this single-user collection and
  is not the active MAUI implementation. Directly overwriting the data file
  was rejected because interruption could leave a partial document.
- **Sources**: [MAUI JSON repository](../../../ReflexArchMAUI/ReflexArchMAUI.Persistence/JsonFileNoteRepository.cs) (local reference);
  [MAUI repository restart test](../../../ReflexArchMAUI/tests/ReflexArchMAUI.Persistence.Tests/JsonFileNoteRepositoryTests.cs) (local reference).

### Multiplatform file-system adapter

- **Decision**: Use Okio's multiplatform `FileSystem` in a new
  `:persistence` module targeting Android and JVM. Inject the file-system
  instance into the repository, defaulting to the system file system in the
  app and using an isolated system temporary directory in tests.
- **Rationale**: The Okio `FileSystem` API is multiplatform and explicitly
  recommends dependency injection for improved testability. It reports file
  failures as `IOException`s rather than silent return values. Its
  `atomicMove` API documents whole-file replacement and the limits imposed by
  the underlying file system. Its blocking API matches the existing
  synchronous `NoteRepository` boundary and the small on-device note
  collection. Android app-private internal storage is the target, rather than
  removable FAT/NTFS storage.
- **Alternatives considered**: Using `java.io.File` directly in shared Kotlin
  source would constrain the adapter to JVM/Android-specific source sets or
  require duplicated platform implementations. An Android-only `AtomicFile`
  adapter would make headless JVM repository tests and future target reuse
  less direct.
- **Sources**: [Okio `FileSystem` API](https://raw.githubusercontent.com/square/okio/master/okio/src/commonMain/kotlin/okio/FileSystem.kt);
  [Okio `Path` API](https://raw.githubusercontent.com/square/okio/master/okio/src/commonMain/kotlin/okio/Path.kt).

### Typed storage errors at the Core boundary

- **Decision**: Add a Core-defined `NoteStorageException`. The adapter wraps
  expected file and JSON decoding failures in this type; Core ViewModels
  catch only this type and expose a user-visible error in screen state.
- **Rationale**: The app must distinguish an unreadable store from a genuinely
  empty note list and must not navigate away after a failed save or deletion.
  The exception keeps Core independent of Okio and JSON parser exception
  types. Unexpected programming errors remain visible rather than being
  silently converted to storage errors.
- **Alternatives considered**: Returning empty data after a read failure or
  retaining a success-shaped in-memory mutation was rejected because it can
  hide or lose user data. Catching all exceptions was rejected because it
  masks defects unrelated to storage.

### Keep the headless bridge deterministic

- **Decision**: Leave `:jvm-bridge` and `tests/note-app.test.ts` on
  `InMemoryNoteRepository`; verify durable storage in focused persistence
  tests using isolated paths.
- **Rationale**: The constitution requires deterministic, headless grey-box
  journeys and a zero-network guard. File durability is a separate adapter
  concern and can be verified by recreating the real repository against the
  same temporary directory.
- **Alternatives considered**: Wiring the production file repository into the
  shared bridge would couple the behavioral suite to filesystem state and
  make tests less deterministic.

## Scope Notes

- The separate MAUI app's private directory is not available to the KMP app;
  no cross-installation import is planned.
- Android removes app-specific files when the app is uninstalled. This
  feature covers app restarts, not reinstall or device-reset recovery.
- No custom encryption or remote synchronization is added.
