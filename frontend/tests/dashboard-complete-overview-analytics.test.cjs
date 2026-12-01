const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

test("Overview Page: Every statistical card has detailed table and pie chart integration", () => {
  const file = path.resolve(__dirname, "../app/admin/dashboard/page.tsx");
  const content = fs.readFileSync(file, "utf8");

  // Verify all active sections exist in exact sequence
  const sections = [
    'Section title="Student overview"',
    'Section title="Internship progress"',
    'Section title="Internship source"',
    'Section title="Company type"',
    'Section title="Internship mode"',
    'Section title="Internship outcomes"',
  ];

  for (const s of sections) {
    assert.ok(content.includes(s), `Missing section: ${s}`);
  }
  assert.ok(!content.includes('Section title="Students requiring attention"'), "Students requiring attention must be removed");
  assert.ok(!content.includes('Section title="Lifecycle progress"'), "Lifecycle progress must be removed");
  assert.ok(content.includes("Total internships"), "Internship outcomes must include Total internships card");
  assert.ok(content.includes('Companies by student count'), 'Missing section: Companies by student count');

  // Verify OverviewDetailedTable is integrated across the dashboard
  assert.ok(content.includes("OverviewDetailedTable"), "Must render OverviewDetailedTable component");
  assert.ok(content.includes("OverviewPieChartModal"), "Must render OverviewPieChartModal component");
  assert.ok(content.includes("overview-charts"), "Must fetch overview-charts endpoint");

  // Verify pie chart triggers on summary cards and rows
  assert.ok(content.includes("onChartClick"), "Cards must have onChartClick handler");
  assert.ok(content.includes("aria-label={`View ${label} pie chart`}"), "Cards must have accessible pie chart button");
});

test("OverviewDetailedTable: Supports all required columns and 3 download formats (Excel, CSV, PDF)", () => {
  const file = path.resolve(__dirname, "../components/OverviewDetailedTable.tsx");
  const content = fs.readFileSync(file, "utf8");

  // Check required columns
  const requiredColumns = [
    "Student Name",
    "UID",
    "Branch",
    "Company Name",
    "Internship #",
    "Faculty Mentor",
    "Workflow Status",
    "Mode / Type",
    "Monthly Stipend",
    "PPO Status",
    "Offered Package",
    "Status / Attention",
  ];

  for (const col of requiredColumns) {
    assert.ok(content.includes(col), `Table must include column "${col}"`);
  }

  // Check export format support
  assert.ok(content.includes("exportTableToExcel"), "Must support Excel (.xlsx) export");
  assert.ok(content.includes("exportTableToCsv"), "Must support CSV (.csv) export");
  assert.ok(content.includes("exportTableToPdf"), "Must support PDF (.pdf) export");
  assert.ok(content.includes("Excel (.xlsx)"), "Must present Excel option in download menu");
  assert.ok(content.includes("CSV (.csv)"), "Must present CSV option in download menu");
  assert.ok(content.includes("Printable PDF (.pdf)"), "Must present PDF option in download menu");

  // Reconciled unique student count
  assert.ok(content.includes("uniqueStudentCount"), "Must calculate and display unique student count");
  assert.ok(content.includes("Close table"), "Must provide button to close detailed table");
});

test("OverviewPieChartModal: Supports interactive SVG and both download formats (PNG, PDF)", () => {
  const file = path.resolve(__dirname, "../components/CompensationPieChartModal.tsx");
  const content = fs.readFileSync(file, "utf8");

  assert.ok(content.includes("<svg"), "Must render SVG pie chart");
  assert.ok(content.includes("exportChartToPng"), "Must support PNG export");
  assert.ok(content.includes("exportChartToPdf"), "Must support PDF export");
  assert.ok(content.includes("PNG (.png)"), "Must present PNG button");
  assert.ok(content.includes("PDF (.pdf)"), "Must present PDF button");
  assert.ok(content.includes("sessionName"), "Must include academic session metadata");
});

test("Export Utility: Provides Excel, CSV, PDF, and PNG exporters", () => {
  const file = path.resolve(__dirname, "../lib/overview-export.ts");
  const content = fs.readFileSync(file, "utf8");

  assert.ok(content.includes("exportTableToCsv"), "Must export exportTableToCsv");
  assert.ok(content.includes("exportTableToExcel"), "Must export exportTableToExcel");
  assert.ok(content.includes("exportTableToPdf"), "Must export exportTableToPdf");
  assert.ok(content.includes("exportChartToPng"), "Must export exportChartToPng");
  assert.ok(content.includes("exportChartToPdf"), "Must export exportChartToPdf");
  assert.ok(content.includes("downloadBlob"), "Must handle browser blob downloading");
});

test("Backend: DashboardService exposes overviewRecords and overviewCharts for active session", () => {
  const serviceFile = path.resolve(__dirname, "../../backend/src/main/java/edu/institution/ims/dashboard/DashboardService.java");
  const controllerFile = path.resolve(__dirname, "../../backend/src/main/java/edu/institution/ims/dashboard/DashboardController.java");

  const service = fs.readFileSync(serviceFile, "utf8");
  const controller = fs.readFileSync(controllerFile, "utf8");

  assert.ok(controller.includes('overview-records'), "Controller must expose overview-records");
  assert.ok(controller.includes('overview-charts'), "Controller must expose overview-charts");

  assert.ok(service.includes("overviewRecords(Long sessionId, String category)"), "Service must implement overviewRecords with session isolation");
  assert.ok(service.includes("overviewCharts(Long sessionId)"), "Service must implement overviewCharts with session isolation");
});
