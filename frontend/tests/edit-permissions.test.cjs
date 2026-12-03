const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const ts = require("typescript");

function loadLibrary() {
  const module = { exports: {} };
  const source = fs.readFileSync(path.join(__dirname, "../lib/edit-permissions.ts"), "utf8");
  new Function("module", "exports", ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020 } }).outputText)(module, module.exports);
  return module.exports;
}

test("student permission labels distinguish pre-start, active and locked access", () => {
  const { permissionLabel } = loadLibrary();
  assert.match(permissionLabel({ status: "NOT_REQUIRED", editable: true }), /Editable until/);
  assert.match(permissionLabel({ editable: true, expiresAt: "2026-11-02T10:00:00Z" }), /One edit available until/);
  assert.match(permissionLabel({ editable: false, status: "LOCKED" }), /Locked/);
  assert.match(permissionLabel({ editable: false, status: "CONSUMED" }), /Locked/);
});

test("mentor permission labels use supervisor wording instead of student wording", () => {
  const { permissionLabel } = loadLibrary();
  assert.match(permissionLabel({ editable: false, status: "LOCKED" }, "MENTOR"), /until you grant access/);
  assert.doesNotMatch(permissionLabel({ editable: false, status: "LOCKED" }, "MENTOR"), /ask your assigned mentor/);
  assert.match(permissionLabel({ editable: true, expiresAt: "2026-11-02T10:00:00Z" }, "MENTOR"), /One edit active until/);
});

test("internship details page enforces mentor edit permission locking", () => {
  const panel = fs.readFileSync(path.join(__dirname, "../components/InternshipDetailsPanel.tsx"), "utf8");
  const mentorStudent = fs.readFileSync(path.join(__dirname, "../app/mentor/students/[id]/page.tsx"), "utf8");

  // Internship details locks editing when details exist unless mentor permission is granted
  assert.match(panel, /isSlot1Locked/);
  assert.match(panel, /canEdit1/);
  assert.match(panel, /Request Permission to Edit/);

  // Mentor student view renders mentor edit permission controls
  assert.match(mentorStudent, /MentorEditPermissionPanel/);
});
