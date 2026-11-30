import { describe, it, beforeEach, afterEach } from "node:test";
import assert from "node:assert/strict";
import * as path from "node:path";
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

describe("Note-Taking App (2-Screen) Grey-Box Behavioral Tests", () => {
  let bridge: ReflexBridge;

  beforeEach(() => {
    bridge = new ReflexBridge(BRIDGE_CMD, BRIDGE_ARGS);
  });

  afterEach(() => {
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

  it("Edge Case: defaults empty title to 'Untitled' when body is non-empty, and blocks saving completely empty note", async () => {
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
    assert.equal(notes.length, 1);
    assert.equal(notes[0].title, "Untitled");
  });

  it("US2: goBack discards unsaved changes", async () => {
    await bridge.do("CreateNote");
    await bridge.do("UpdateTitle", { title: "Draft" });
    const node = await bridge.do("goBack");
    assert.equal(node.name, "NotesList");
    assert.equal(node.state.isEmpty, true);
  });

  it("US3 & US1: deletes a note from NoteDetail and from NotesList", async () => {
    // Create note 1
    await bridge.do("CreateNote");
    await bridge.do("UpdateTitle", { title: "Note 1" });
    let list = await bridge.do("Save");
    const note1Id = (list.state.notes as Array<Record<string, unknown>>)[0].id as string;

    // Open note 1 and delete from NoteDetail
    let detail = await bridge.do("OpenNote", { noteId: note1Id });
    assert.equal(detail.name, "NoteDetail");
    assert.equal(detail.state.title, "Note 1");

    list = await bridge.do("Delete");
    assert.equal(list.name, "NotesList");
    assert.equal(list.state.isEmpty, true);

    // Create note 2 and delete from NotesList
    await bridge.do("CreateNote");
    await bridge.do("UpdateTitle", { title: "Note 2" });
    list = await bridge.do("Save");
    const note2Id = (list.state.notes as Array<Record<string, unknown>>)[0].id as string;

    list = await bridge.do("DeleteNote", { noteId: note2Id });
    assert.equal(list.state.isEmpty, true);
  });
});
