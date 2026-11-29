const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs"), path = require("node:path"), ts = require("typescript");

function loadProfileCompletion() {
  const source = fs.readFileSync(path.join(__dirname, "../lib/profile-completion.ts"), "utf8");
  const module = { exports: {} };
  new Function("require", "module", "exports", ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020 }
  }).outputText)(name => require(name), module, module.exports);
  return module.exports;
}

const { calculateProfileCompletion } = loadProfileCompletion();

test("profile completion is 0% when student profile and professional profile are empty", () => {
  const result = calculateProfileCompletion({
    profile: null,
    professionalProfile: null,
  });
  assert.equal(result.percentage, 0);
  assert.equal(result.remainingPercentage, 100);
  assert.equal(result.isComplete, false);
  assert.ok(result.nextAction);
  assert.equal(result.nextAction.href, "/student/settings?tab=profile&edit=true&panel=personal");
});

test("does not penalize student for internship details when not yet applicable (NOT_SECURED / pre-diary)", () => {
  const completePersonal = {
    studentName: "Aarav Mehta",
    branch: "COMPUTER_ENGINEERING_A",
    personalEmail: "student@example.com",
    phoneNumber: "9876543210",
    bloodGroup: "O+",
    rollNumber: "42",
    instituteEmail: "aarav@college.edu",
    academicYear: "2026-2027",
    semester: 6,
    permanentAddress: "123 Main St",
    guardianName: "Parent",
    guardianContact: "9876543211",
    emergencyContact: "9876543212",
    internshipCoordinatorName: "Prof. One",
    internshipCoordinatorContact: "9876543213",
    cdcCoordinatorName: "Prof. Two",
    cdcCoordinatorContact: "9876543214",
    maskedAadhaar: "XXXX XXXX 1234",
  };
  const completeProfessional = {
    headline: "Full Stack Developer",
    careerInterests: "Cloud and Web Engineering",
    resume: { id: 1, originalFilename: "resume.pdf" },
    skillsUpdatedAt: "2026-11-01T10:00:00Z",
  };

  for (const workflowStatus of ["NOT_SECURED", "DOCUMENTS_PENDING", "PRE_COMMENCEMENT"]) {
    const result = calculateProfileCompletion({
      profile: completePersonal,
      professionalProfile: completeProfessional,
      skillsCount: 3,
      onboarding: { workflowStatus },
      details: null,
    });

    assert.equal(result.percentage, 100);
    assert.equal(result.remainingPercentage, 0);
    assert.equal(result.isComplete, true);
    assert.equal(result.nextAction, null);
    const internshipSection = result.sections.find(s => s.id === "internship");
    assert.equal(internshipSection.applicable, false);
  }

  const diaryIssuedResult = calculateProfileCompletion({
    profile: completePersonal,
    professionalProfile: completeProfessional,
    skillsCount: 3,
    onboarding: { workflowStatus: "DIARY_ISSUED" },
    details: null,
  });
  assert.equal(diaryIssuedResult.percentage, 70);
  assert.equal(diaryIssuedResult.isComplete, false);
  assert.equal(diaryIssuedResult.sections.find(s => s.id === "internship").applicable, true);
});

test("calculates accurate percentage and lists missing fields when partially complete", () => {
  const partialPersonal = {
    personalEmail: "student@example.com",
    phoneNumber: "9876543210",
    bloodGroup: "O+",
    // missing rollNumber, academicYear, semester, address, etc.
  };

  const result = calculateProfileCompletion({
    profile: partialPersonal,
    professionalProfile: null,
    onboarding: { workflowStatus: "NOT_SECURED" },
  });

  assert.ok(result.percentage > 0 && result.percentage < 100);
  assert.equal(result.remainingPercentage, 100 - result.percentage);
  assert.equal(result.isComplete, false);
  const personalSection = result.sections.find(s => s.id === "personal");
  assert.ok(personalSection.missingFields.includes("UID / Roll Number"));
  assert.ok(personalSection.missingFields.includes("Emergency Contact"));
});
