---
name: reflex-architecture
description: " Implement and test a framework-agnostic Reflex architecture (headless core, Elm-style ViewModels, JSON introspection tree, and grey-box behavior tests) driven by a single write-once TypeScript CLI across multiple frameworks or platforms."
compatibility: "Requires TypeScript/Node or Bun to run the shared CLI and a target runtime capable of exposing a JSON introspection contract over stdio or a socket."
metadata:
  author: reflex-skill
  architecture: reflex
  cli-language: typescript
  scope: framework-agnostic
---

# Reflex Architecture (Headless, Agent-First App Development)

## 1. Architecture Summary

**Reflex** is a framework-agnostic, MVVM/Elm-inspired software architecture designed specifically to optimize the feedback loop for AI coding agents. Instead of forcing agents to rely on slow emulators, UI rendering, or fragile pixel/accessibility-tree scraping to verify their work, Reflex decouples the application's entire state, navigation, and business logic into a **headless Core** that exposes a standardized JSON contract.

### Core Philosophy: "Share the Test, Not the Code"
* **Native/Framework Freedom:** Applications are built using their target framework's idiomatic tools (e.g., Swift, Kotlin, React, Flutter) without heavy cross-platform UI abstractions.
* **Single Source of Truth via Tests:** Parity across platforms or frameworks is enforced by a single, platform-agnostic behavioral test suite and CLI that interacts directly with the application's state layer.
* **Grey-Box Testing:** Tests do not inspect internal private variables (white-box) nor rendered pixels (black-box). They interact strictly with the exact surface the UI binds to: **State** (read) and **Actions** (write).

### The Four Pillars of Reflex
1. **Headless Core Module:** All business logic, navigation stacks, persistence, and network clients live in a pure logic module with **zero UI framework imports**. Platform/framework capabilities (storage, hardware, network) are injected via interfaces/protocols at initialization.
2. **Strict Elm-Style ViewModels:** Every screen is backed by a ViewModel enforcing unidirectional data flow:
   * `State`: Immutable data representing everything the user can see.
   * `Action`: Public enum/union of intents dispatched by the UI or CLI via `send(action)`.
   * `Message`: Internal events (e.g., async service results) merged with `Action`.
   * `update(state, message)`: A pure reducer function—the *single* place where state mutates.
3. **Introspection Layer (JSON Contract):** Each ViewModel and Navigator is wrapped in an Introspection Node forming a tree (App Root $\rightarrow$ Navigator $\rightarrow$ Active Screen). The active leaf node exposes `{ name, state, actions }`. Container nodes (e.g., Navigators) can lend global actions (like `goBack` or `selectTab`) down to the focused leaf.
4. **Universal TypeScript CLI:** A zero-fluff, plaintext/JSON CLI written once in TypeScript. It communicates with *any* headless app process (via `stdin`/`stdout` NDJSON) or live debug build (via TCP/WebSocket) using two primary primitives: `ls` (inspect current screen) and `do` (dispatch action).

---

## 2. Agent Execution Instructions

When asked to architect, scaffold, refactor, or test an application using Reflex principles, follow these rules strictly:

### Rule 1: Enforce Module Boundaries
* **Core Layer:** Must compile and run in a headless runtime (e.g., Node/Bun, JVM, macOS CLI) without UI libraries (`UIKit`, `SwiftUI`, `android.*`, `ReactDOM`, `Flutter Widgets`).
* **UI Layer:** Must remain completely "dumb." Views only observe `ViewModel.state` and invoke `ViewModel.send(action)`. No business logic or conditional state mutation in views.
* **Dependency Inversion:** Pass all external side-effects (API clients, local storage, system clocks, feature flags) into the Core root via constructor injection using interfaces.

### Rule 2: Standardize the ViewModel Shape
Every screen's ViewModel—regardless of language—must implement this exact lifecycle:
```text
[UI / CLI] --(Action)--> send(action) --> [Internal Queue]
                                                 |
[External Service] --(Result as Message)---------+
                                                 v
                                       update(state, message)
                                                 |
[UI / CLI] <--(JSON / Binding)--------- [New Immutable State]
```

### Rule 3: Implement the Introspection Contract
Create an Introspection wrapper/extension for every Navigator and ViewModel.
* **Completeness:** If a user can see it, it must be serialized in `state`. If a user can trigger it, it must be listed in `actions`.
* **No Logic in Nodes:** Never put `if/else` guards inside an Introspection Node to hide or disable actions. Always expose all screen actions; let the ViewModel's `update` reducer decide if an action is a no-op or produces an error state.
* **Tree Resolution:** Always resolve commands to the **deepest focused child node** in the navigation tree. Propagate container actions (e.g., `goBack`) downward from ancestor navigators.

### Rule 4: Zero-Network Deterministic Testing
* Never mock internal ViewModels or Reducers. Instantiate the real Core tree.
* Swap real network/platform services at the constructor edge with deterministic **Fixtures**.
* Enforce a strict network guard during behavioral tests: any outbound HTTP/socket request to the outside world must immediately fail the test.

---

## 3. Universal TypeScript CLI & Protocol Specification

To support multiple frameworks and languages with a single tool, implement the Agent CLI once in TypeScript (targeting Node.js or Bun).

### Transport Protocol (NDJSON)
Any target framework (Swift, Kotlin, Rust, Python, JS/TS) implements a lightweight adapter that reads newline-delimited JSON from `stdin` (or a local debug socket) and writes responses to `stdout`.

**Request Schema (CLI $\rightarrow$ App):**
```json
{ "cmd": "ls" }
{ "cmd": "do", "action": "SetQuantity", "payload": { "quantity": 5 } }
```

**Response Schema (App $\rightarrow$ CLI):**
```json
{
  "status": "ok",
  "focusedNode": {
    "name": "InventoryDetail",
    "state": {
      "productName": "Mechanical Keyboard",
      "quantity": 5,
      "isSaving": false,
      "errorMessage": null
    },
    "actions": [
      { "name": "Increment", "schema": null },
      { "name": "Decrement", "schema": null },
      { "name": "SetQuantity", "schema": { "quantity": "number" } },
      { "name": "Save", "schema": null },
      { "name": "goBack", "schema": null }
    ]
  }
}
```

### Reference TypeScript CLI Implementation (`reflex-cli.ts`)
Use this single-file TypeScript CLI to drive any compliant headless app process across any framework:

```typescript
#!/usr/bin/env bun
import { spawn, ChildProcess } from "child_process";
import * as readline from "readline";

interface IntrospectionAction {
  name: string;
  schema: Record<string, string> | null;
}

interface IntrospectionNode {
  name: string;
  state: Record<string, unknown>;
  actions: IntrospectionAction[];
}

interface BridgeResponse {
  status: "ok" | "error";
  focusedNode?: IntrospectionNode;
  error?: string;
}

class ReflexBridge {
  private proc: ChildProcess;
  private rl: readline.Interface;
  private pending: Array<(res: BridgeResponse) => void> = [];

  constructor(command: string, args: string[]) {
    this.proc = spawn(command, args, { stdio: ["pipe", "pipe", "inherit"] });
    if (!this.proc.stdout || !this.proc.stdin) {
      throw new Error("Failed to attach stdio to headless app process.");
    }

    this.rl = readline.createInterface({ input: this.proc.stdout });
    this.rl.on("line", (line) => {
      const resolver = this.pending.shift();
      if (resolver) {
        try {
          resolver(JSON.parse(line));
        } catch (e) {
          resolver({ status: "error", error: `Invalid JSON from app: ${line}` });
        }
      }
    });
  }

  async send(request: Record<string, unknown>): Promise<BridgeResponse> {
    return new Promise((resolve) => {
      this.pending.push(resolve);
      this.proc.stdin!.write(JSON.stringify(request) + "\n");
    });
  }

  close() {
    this.rl.close();
    this.proc.kill();
  }
}

// --- CLI Entrypoint ---
// Usage:
//   bun reflex-cli.ts "<app-launch-cmd>" ls
//   bun reflex-cli.ts "<app-launch-cmd>" do <ActionName> ['{"key":"val"}']
async function main() {
  const [, , appCmd, subCmd, actionName, rawPayload] = process.argv;

  if (!appCmd || !subCmd) {
    console.error("Usage: reflex <app-cmd> <ls|do> [action] [json-payload]");
    process.exit(1);
  }

  const [bin, ...args] = appCmd.split(" ");
  const bridge = new ReflexBridge(bin, args);

  try {
    if (subCmd === "ls") {
      const res = await bridge.send({ cmd: "ls" });
      console.log(JSON.stringify(res, null, 2));
    } else if (subCmd === "do") {
      if (!actionName) throw new Error("Missing action name for 'do'");
      const payload = rawPayload ? JSON.parse(rawPayload) : undefined;
      const res = await bridge.send({ cmd: "do", action: actionName, payload });
      console.log(JSON.stringify(res, null, 2));
      if (res.status === "error") process.exitCode = 1;
    } else {
      throw new Error(`Unknown command: ${subCmd}`);
    }
  } finally {
    bridge.close();
  }
}

main().catch((err) => {
  console.error(JSON.stringify({ status: "error", error: err.message }));
  process.exit(1);
});
```

---

## 4. Multi-Framework Adapter Checklist

When integrating a new language or framework into this TypeScript CLI ecosystem, implement the following 4 steps in the target language:

1. **Define `IntrospectionNode` Interface:**
   * `name: String`
   * `state: Map<String, Any>` (serializable to JSON)
   * `actions: Map<String, (Payload?) -> Void>`
   * `child: IntrospectionNode?`
2. **Implement Tree Traversal:**
   * Write a `resolveFocusedNode(root: IntrospectionNode)` helper that traverses `.child` until `child == null`, collecting inherited container actions along the way.
3. **Create the `stdin`/`stdout` Loop:**
   * Add a CLI entrypoint in the target language that instantiates the `AppRoot` with mock/fixture services, loops over `stdin` lines, parses `{ cmd, action, payload }`, executes against the focused node, and prints the resulting node JSON to `stdout`.
4. **Write Shared Journey Tests in TypeScript:**
   * Write behavioral tests in TS/Bun that spawn the target framework's binary via `ReflexBridge`, assert `focusedNode.name`, dispatch actions with `do`, and assert state transitions without touching UI tooling.