import { describe, it, before, after } from "node:test";
import assert from "node:assert/strict";
import { ReflexBridge } from "./reflex-cli.ts";

// Enforce zero-network guard during behavioral tests
globalThis.fetch = () => {
  throw new Error("Network access is forbidden during Reflex grey-box behavioral tests.");
};

const BRIDGE_CMD = process.platform === "win32" ? "cmd.exe" : "./kotlin";
const BRIDGE_ARGS =
  process.platform === "win32"
    ? ["/c", "kotlin.bat", "run", "-m", "jvm-bridge"]
    : ["run", "-m", "jvm-bridge"];

describe("Note-Taking App (2-Screen) Grey-Box Integration Test", () => {
  let bridge: ReflexBridge;
  let testsStart = 0;

  before(async () => {
    const launchStart = performance.now();
    bridge = new ReflexBridge(BRIDGE_CMD, BRIDGE_ARGS);
    await bridge.ls(); // Wait for CLI/JVM startup before timing tests
    const launchMs = (performance.now() - launchStart).toFixed(1);
    console.log(`[Timing] CLI launch & ready: ${launchMs}ms`);
    testsStart = performance.now();
  });

  after(() => {
    const testsMs = (performance.now() - testsStart).toFixed(1);
    console.log(`[Timing] Total test execution: ${testsMs}ms`);
    bridge.close();
  });

  it("US1: launches on empty NotesList", async () => {
    const node = await bridge.ls();
    assert.equal(node.name, "NotesList");
    assert.equal(node.state.isEmpty, true);
    assert.deepEqual(node.state.notes, []);
  });

  it("US2: creates, edits, saves a note, and returns to NotesList", async () => {
    let node = await bridge.do("CreateNote");
    assert.equal(node.name, "NoteDetail");
    assert.equal(node.state.isNewNote, true);

    node = await bridge.do("UpdateTitle", { title: "Groceries" });
    assert.equal(node.state.title, "Groceries");
    assert.equal(node.state.hasUnsavedChanges, true);

    node = await bridge.do("UpdateBody", { body: "Milk, Eggs, Bread" });
    assert.equal(node.state.body, "Milk, Eggs, Bread");

    node = await bridge.do("Save");
    assert.equal(node.name, "NotesList");
    assert.equal(node.state.isEmpty, false);
    const notes = node.state.notes as Array<Record<string, unknown>>;
    assert.equal(notes.length, 1);
    assert.equal(notes[0].title, "Groceries");
    assert.equal(notes[0].preview, "Milk, Eggs, Bread");
  });

  it("Edge Case: blocks saving completely empty note, and defaults empty title to 'Untitled' when body is non-empty", async () => {
    await bridge.do("CreateNote");

    // Attempt to save completely empty note
    let node = await bridge.do("Save");
    assert.equal(node.name, "NoteDetail");
    assert.ok(node.state.errorMessage, "Expected validation error for empty note");

    // Add body only and save -> defaults title to "Untitled"
    await bridge.do("UpdateBody", { body: "Quick thought" });
    node = await bridge.do("Save");
    assert.equal(node.name, "NotesList");
    const notes = node.state.notes as Array<Record<string, unknown>>;
    assert.equal(notes.length, 2);
    assert.equal(notes[0].title, "Untitled");
  });

  it("US2: goBack discards unsaved changes", async () => {
    await bridge.do("CreateNote");
    await bridge.do("UpdateTitle", { title: "Draft" });
    const node = await bridge.do("goBack");
    assert.equal(node.name, "NotesList");
    assert.equal(node.state.isEmpty, false);
    const notes = node.state.notes as Array<Record<string, unknown>>;
    assert.equal(notes.length, 2);
  });

  it("US3 & US1: deletes notes from NoteDetail and from NotesList", async () => {
    let list = await bridge.ls();
    let notes = list.state.notes as Array<Record<string, unknown>>;
    const untitledId = notes[0].id as string;

    // Open newest note ("Untitled") and delete from NoteDetail
    const detail = await bridge.do("OpenNote", { noteId: untitledId });
    assert.equal(detail.name, "NoteDetail");
    assert.equal(detail.state.title, "Untitled");

    list = await bridge.do("Delete");
    assert.equal(list.name, "NotesList");
    notes = list.state.notes as Array<Record<string, unknown>>;
    assert.equal(notes.length, 1);
    assert.equal(notes[0].title, "Groceries");

    // Delete remaining note ("Groceries") from NotesList
    const groceriesId = notes[0].id as string;
    list = await bridge.do("DeleteNote", { noteId: groceriesId });
    assert.equal(list.state.isEmpty, true);
    assert.deepEqual(list.state.notes, []);
  });
});
