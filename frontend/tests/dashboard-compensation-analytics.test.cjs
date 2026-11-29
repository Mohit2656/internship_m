const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

test("Dashboard Overview Page includes all 8 Compensation & PPO statistical cards with pie chart triggers", () => {
  const file = path.resolve(__dirname, "../app/admin/dashboard/page.tsx");
  const content = fs.readFileSync(file, "utf8");

  // Check 8 card keys and labels
  const requiredCards = [
    { label: "Total Stipend", key: "TOTAL_STIPEND" },
    { label: "Highest Stipend", key: "HIGHEST_STIPEND" },
    { label: "Lowest Stipend", key: "LOWEST_STIPEND" },
    { label: "Students with PPO Offers", key: "PPO_STUDENTS" },
    { label: "Total PPO Package", key: "TOTAL_PPO_PACKAGE" },
    { label: "Highest PPO Package", key: "HIGHEST_PPO_PACKAGE" },
    { label: "Lowest PPO Package", key: "LOWEST_PPO_PACKAGE" },
    { label: "Average PPO Package", key: "AVERAGE_PPO_PACKAGE" },
  ];

  for (const card of requiredCards) {
    assert.ok(content.includes(card.label), `Card label "${card.label}" must be present in Dashboard`);
    assert.ok(content.includes(card.key), `Metric key "${card.key}" must be present in Dashboard`);
  }

  // Verify CompensationMetricCard has a separate pie chart button with e.stopPropagation()
  assert.ok(content.includes("aria-label={`View ${label} pie chart`}"), "Pie chart trigger must have proper accessible label");
  assert.ok(content.includes("e.stopPropagation()"), "Clicking pie chart button must stop event propagation");
  assert.ok(content.includes("onChartClick()"), "Clicking pie chart button must call onChartClick");
});

test("CompensationPieChartModal renders interactive SVG pie chart with legends, percentages, tooltips and formatting", () => {
  const file = path.resolve(__dirname, "../components/CompensationPieChartModal.tsx");
  const content = fs.readFileSync(file, "utf8");

  assert.ok(content.includes("<svg"), "Must render SVG pie chart");
  assert.ok(content.includes("slice.percentage"), "Must display slice percentages");
  assert.ok(content.includes("hoveredSlice"), "Must support interactive slice hover states");
  assert.ok(content.includes("tooltipText"), "Must provide interactive tooltips");
  assert.ok(content.includes("slice.color"), "Must render color swatches in legends");
  assert.ok(content.includes("onClose"), "Must provide close handling");
});

test("CompensationStudentTable displays all required student fields", () => {
  const file = path.resolve(__dirname, "../components/CompensationStudentTable.tsx");
  const content = fs.readFileSync(file, "utf8");

  // Required columns: student name, UID, company name, internship number, faculty mentor, stipend amount, PPO status, offered package
  assert.ok(content.includes("Student Name"), "Table must include Student Name column");
  assert.ok(content.includes("UID"), "Table must include UID column");
  assert.ok(content.includes("Company"), "Table must include Company column");
  assert.ok(content.includes("Internship"), "Table must include Internship number column");
  assert.ok(content.includes("Faculty Mentor"), "Table must include Faculty Mentor column");
  assert.ok(content.includes("Stipend Amount"), "Table must include Stipend Amount column");
  assert.ok(content.includes("PPO Status"), "Table must include PPO Status column");
  assert.ok(content.includes("Offered Package"), "Table must include Offered Package column");

  // Currency formatting
  assert.ok(content.includes("formatINR"), "Must format monetary values in INR");
  assert.ok(content.includes("formatCompactINR"), "Must format compact packages");
  assert.ok(content.includes("Hide table"), "Must have option to hide table");
});

test("Backend DashboardController & Service expose compensation-stats and compensation-students endpoints", () => {
  const controllerFile = path.resolve(__dirname, "../../backend/src/main/java/edu/institution/ims/dashboard/DashboardController.java");
  const controllerContent = fs.readFileSync(controllerFile, "utf8");

  assert.ok(controllerContent.includes("@GetMapping(\"/compensation-stats\")"), "Must expose /compensation-stats endpoint");
  assert.ok(controllerContent.includes("@GetMapping(\"/compensation-students\")"), "Must expose /compensation-students endpoint");

  const serviceFile = path.resolve(__dirname, "../../backend/src/main/java/edu/institution/ims/dashboard/DashboardService.java");
  const serviceContent = fs.readFileSync(serviceFile, "utf8");

  assert.ok(serviceContent.includes("compensationStats"), "Service must implement compensationStats");
  assert.ok(serviceContent.includes("compensationStudents"), "Service must implement compensationStudents");
  assert.ok(serviceContent.includes("id.stipend_per_month > 0"), "Lowest stipend calculation must exclude unpaid internships");
});
