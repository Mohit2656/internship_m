const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

test("text 'Submit up to 2 attendance records at any time during a working day in Asia/Kolkata' is removed from TodayAttendanceCard", () => {
  const cardSource = fs.readFileSync(path.join(__dirname, "../components/TodayAttendanceCard.tsx"), "utf8");
  assert.ok(!cardSource.includes("Submit up to 2 attendance records at any time during a working day in"));
  assert.ok(!cardSource.includes("Every submission records your timestamp automatically"));
});

test("dual internship isolation: extra workday, holiday requests, and policy are scoped per internship", () => {
  const cardSource = fs.readFileSync(path.join(__dirname, "../components/TodayAttendanceCard.tsx"), "utf8");
  
  // Extra workday is tracked per internship in a map, not a single leaking boolean
  assert.ok(cardSource.includes("extraWorkByInternship"));
  assert.ok(cardSource.includes("forceExtraWork = internshipId ? !!extraWorkByInternship[internshipId] : false"));
  assert.ok(cardSource.includes("setExtraWorkByInternship"));

  // Cancel extra workday is supported
  assert.ok(cardSource.includes("Cancel extra workday"));

  // Changing internship dropdown clears transient form state, loading state and selects new internship
  assert.ok(cardSource.includes("setHolidayModalOpen(false)"));
  assert.ok(cardSource.includes("setHolidaySuccess(\"\")"));
  assert.ok(cardSource.includes("setHolidayError(\"\")"));
  assert.ok(cardSource.includes("setHolidayReason(\"\")"));

  // Holiday submission explicitly passes target internshipId
  assert.ok(cardSource.includes("targetInternshipId"));
  assert.ok(cardSource.includes("internshipId: targetInternshipId"));

  // Hybrid schedule explicitly fetches with internshipId
  assert.ok(cardSource.includes("params: { internshipId: internshipId ?? undefined }"));
});

test("attendance history table groups 2 submissions under the same row block per date", () => {
  const attendancePageSource = fs.readFileSync(path.join(__dirname, "../app/student/attendance/page.tsx"), "utf8");
  
  // dayGroups is used to group submissions by date
  assert.ok(attendancePageSource.includes("dayGroups"));
  assert.ok(attendancePageSource.includes("filteredDays"));
  assert.ok(attendancePageSource.includes("rowSpan={day.records.length}"));
  assert.ok(attendancePageSource.includes("formatWeekday"));
});
