/**
 * Overview Analytics Export Utility
 * Provides table exports (Excel .xlsx, CSV .csv, PDF .pdf)
 * and pie chart exports (PNG .png, PDF .pdf).
 */

export interface ExportColumn<T = any> {
  header: string;
  accessor: (item: T, index: number) => string | number | null | undefined;
  width?: number; // Approximate character width for column layout
}

export interface TableExportOptions<T = any> {
  filename: string;
  title: string;
  sessionName?: string;
  subtitle?: string;
  columns: ExportColumn<T>[];
  data: T[];
  totalRecordsLabel?: string;
}

export interface ChartExportSlice {
  label: string;
  value: number;
  percentage: number;
  formattedValue?: string;
  color: string;
}

export interface ChartExportOptions {
  filename: string;
  title: string;
  sessionName?: string;
  subtitle?: string;
  slices: ChartExportSlice[];
  svgElement?: SVGSVGElement | null;
  totalLabel?: string;
  totalFormatted?: string;
}

/**
 * Initiates browser download of a given Blob with the target filename.
 */
export function downloadBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = filename;
  document.body.appendChild(anchor);
  anchor.click();
  setTimeout(() => {
    document.body.removeChild(anchor);
    URL.revokeObjectURL(url);
  }, 300);
}

/**
 * Formats a value safely for CSV (escapes quotes, wraps in quotes if needed).
 */
function escapeCsv(val: any): string {
  if (val === null || val === undefined) return "";
  const str = String(val);
  if (str.includes(",") || str.includes('"') || str.includes("\n") || str.includes("\r")) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

/**
 * Exports tabular records to RFC 4180 CSV with UTF-8 BOM.
 */
export function exportTableToCsv<T>(opts: TableExportOptions<T>): void {
  const lines: string[] = [];

  // Header metadata
  lines.push(escapeCsv(opts.title));
  if (opts.sessionName) lines.push(escapeCsv(`Academic Session: ${opts.sessionName}`));
  if (opts.subtitle) lines.push(escapeCsv(opts.subtitle));
  lines.push(escapeCsv(`Exported On: ${new Date().toLocaleString()}`));
  lines.push(""); // Empty separator line

  // Column Headers
  lines.push(opts.columns.map((c) => escapeCsv(c.header)).join(","));

  // Rows
  opts.data.forEach((item, index) => {
    const row = opts.columns.map((c) => escapeCsv(c.accessor(item, index)));
    lines.push(row.join(","));
  });

  const csvContent = "\uFEFF" + lines.join("\r\n");
  const blob = new Blob([csvContent], { type: "text/csv;charset=utf-8;" });
  downloadBlob(blob, opts.filename.endsWith(".csv") ? opts.filename : `${opts.filename}.csv`);
}

/**
 * Escapes characters for XML / SpreadsheetML.
 */
function escapeXml(unsafe: any): string {
  if (unsafe === null || unsafe === undefined) return "";
  return String(unsafe)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

/**
 * Exports tabular records to Microsoft Excel XML Spreadsheet format (.xlsx / .xml compatible).
 * Excel natively renders bold title banners, headers, column widths, and cells.
 */
export function exportTableToExcel<T>(opts: TableExportOptions<T>): void {
  const xmlRows: string[] = [];

  // Title Row
  xmlRows.push(`
    <Row ss:Height="28">
      <Cell ss:MergeAcross="${Math.max(0, opts.columns.length - 1)}" ss:StyleID="TitleStyle">
        <Data ss:Type="String">${escapeXml(opts.title)}</Data>
      </Cell>
    </Row>
  `);

  // Subtitle / Session Row
  const subInfo = [
    opts.sessionName ? `Session: ${opts.sessionName}` : "",
    opts.subtitle ? opts.subtitle : "",
    opts.totalRecordsLabel ? opts.totalRecordsLabel : `Total Records: ${opts.data.length}`,
    `Exported: ${new Date().toLocaleString()}`,
  ]
    .filter(Boolean)
    .join(" | ");

  xmlRows.push(`
    <Row ss:Height="20">
      <Cell ss:MergeAcross="${Math.max(0, opts.columns.length - 1)}" ss:StyleID="SubTitleStyle">
        <Data ss:Type="String">${escapeXml(subInfo)}</Data>
      </Cell>
    </Row>
  `);

  xmlRows.push('<Row ss:Height="12"></Row>'); // Spacer

  // Header Row
  const headerCells = opts.columns
    .map(
      (c) => `
    <Cell ss:StyleID="HeaderStyle">
      <Data ss:Type="String">${escapeXml(c.header)}</Data>
    </Cell>`
    )
    .join("");
  xmlRows.push(`<Row ss:Height="24">${headerCells}</Row>`);

  // Data Rows
  opts.data.forEach((item, index) => {
    const isEven = index % 2 === 0;
    const styleId = isEven ? "DataStyleEven" : "DataStyleOdd";
    const cells = opts.columns
      .map((c) => {
        const val = c.accessor(item, index);
        const isNum = typeof val === "number" && !isNaN(val);
        const type = isNum ? "Number" : "String";
        const cleanVal = val === null || val === undefined ? "—" : val;
        return `
      <Cell ss:StyleID="${styleId}">
        <Data ss:Type="${type}">${escapeXml(cleanVal)}</Data>
      </Cell>`;
      })
      .join("");
    xmlRows.push(`<Row ss:Height="20">${cells}</Row>`);
  });

  // Calculate approximate column widths
  const columnDefs = opts.columns
    .map((c) => {
      const width = c.width ? c.width * 7.5 : Math.max(120, c.header.length * 9);
      return `<Column ss:Width="${width}" ss:AutoFitWidth="1"/>`;
    })
    .join("\n");

  const spreadsheetXml = `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:o="urn:schemas-microsoft-com:office:office"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:html="http://www.w3.org/TR/REC-html40">
 <DocumentProperties xmlns="urn:schemas-microsoft-com:office:office">
  <Title>${escapeXml(opts.title)}</Title>
  <Subject>Internship Management System Overview Report</Subject>
  <Created>${new Date().toISOString()}</Created>
 </DocumentProperties>
 <Styles>
  <Style ss:ID="Default" ss:Name="Normal">
   <Alignment ss:Vertical="Center"/>
   <Borders/>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Color="#1E293B"/>
   <Interior/>
   <NumberFormat/>
   <Protection/>
  </Style>
  <Style ss:ID="TitleStyle">
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="16" ss:Color="#0F172A" ss:Bold="1"/>
   <Interior ss:Color="#E2E8F0" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="SubTitleStyle">
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="10" ss:Color="#475569" ss:Italic="1"/>
   <Interior ss:Color="#F1F5F9" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="HeaderStyle">
   <Alignment ss:Horizontal="Left" ss:Vertical="Center" ss:WrapText="1"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2" ss:Color="#94A3B8"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/>
   </Borders>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="11" ss:Color="#FFFFFF" ss:Bold="1"/>
   <Interior ss:Color="#1E40AF" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="DataStyleEven">
   <Alignment ss:Vertical="Center" ss:WrapText="1"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E2E8F0"/>
   </Borders>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="10" ss:Color="#1E293B"/>
   <Interior ss:Color="#FFFFFF" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="DataStyleOdd">
   <Alignment ss:Vertical="Center" ss:WrapText="1"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E2E8F0"/>
   </Borders>
   <Font ss:FontName="Calibri" x:Family="Swiss" ss:Size="10" ss:Color="#1E293B"/>
   <Interior ss:Color="#F8FAFC" ss:Pattern="Solid"/>
  </Style>
 </Styles>
 <Worksheet ss:Name="Overview Records">
  <Table ss:DefaultColumnWidth="90" ss:DefaultRowHeight="20">
   ${columnDefs}
   ${xmlRows.join("\n")}
  </Table>
  <WorksheetOptions xmlns="urn:schemas-microsoft-com:office:excel">
   <Selected/>
   <FreezePanes/>
   <FrozenNoSplit/>
   <SplitPane>
    <Pane ss:Number="3">
     <RangeSelection ss:Pane="3"/>
    </Pane>
   </SplitPane>
   <ProtectObjects>False</ProtectObjects>
   <ProtectScenarios>False</ProtectScenarios>
  </WorksheetOptions>
 </Worksheet>
</Workbook>`;

  const blob = new Blob([spreadsheetXml], {
    type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=utf-8",
  });
  const filename = opts.filename.endsWith(".xlsx") ? opts.filename : `${opts.filename}.xlsx`;
  downloadBlob(blob, filename);
}

/**
 * Exports table to a clean, publication-ready printable PDF document via browser printing.
 * Includes official institutional letterhead, meta information, cleanly formatted table, and automatic page break rules.
 */
export function exportTableToPdf<T>(opts: TableExportOptions<T>): void {
  const printWindow = window.open("", "_blank");
  if (!printWindow) {
    alert("Popup blocked. Please allow popups to export the PDF.");
    return;
  }

  const rowsHtml = opts.data
    .map((item, index) => {
      const cells = opts.columns
        .map((c) => {
          const val = c.accessor(item, index);
          return `<td style="padding: 7px 10px; border-bottom: 1px solid #e2e8f0; font-size: 11px; color: #1e293b;">${
            val === null || val === undefined ? "—" : escapeXml(val)
          }</td>`;
        })
        .join("");
      const bg = index % 2 === 0 ? "#ffffff" : "#f8fafc";
      return `<tr style="background-color: ${bg};">${cells}</tr>`;
    })
    .join("");

  const headersHtml = opts.columns
    .map(
      (c) =>
        `<th style="padding: 9px 10px; background-color: #1e40af; color: #ffffff; font-size: 11px; font-weight: 600; text-align: left; text-transform: uppercase; letter-spacing: 0.05em; border: 1px solid #1e40af;">${escapeXml(
          c.header
        )}</th>`
    )
    .join("");

  const html = `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <title>${escapeXml(opts.title)} - Report</title>
  <style>
    @page { size: landscape; margin: 12mm 15mm; }
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif; margin: 0; padding: 20px; color: #0f172a; }
    .header { text-align: center; border-bottom: 2px solid #1e40af; padding-bottom: 12px; margin-bottom: 16px; }
    .institution { font-size: 11px; font-weight: 700; letter-spacing: 0.15em; text-transform: uppercase; color: #1e40af; margin-bottom: 4px; }
    .department { font-size: 13px; font-weight: 600; color: #334155; margin-bottom: 6px; }
    .title { font-size: 18px; font-weight: 700; color: #0f172a; margin-bottom: 6px; }
    .meta { font-size: 11px; color: #64748b; display: flex; justify-content: space-between; margin-top: 8px; }
    table { width: 100%; border-collapse: collapse; margin-top: 12px; page-break-inside: auto; }
    tr { page-break-inside: avoid; page-break-after: auto; }
    thead { display: table-header-group; }
    .footer { margin-top: 20px; font-size: 10px; color: #94a3b8; text-align: center; border-top: 1px solid #e2e8f0; padding-top: 10px; }
    @media print {
      body { padding: 0; }
      .no-print { display: none; }
    }
  </style>
</head>
<body>
  <div class="no-print" style="margin-bottom: 15px; text-align: right;">
    <button onclick="window.print()" style="background: #1e40af; color: white; border: none; padding: 8px 16px; border-radius: 6px; font-weight: 600; cursor: pointer;">Print / Save as PDF</button>
  </div>
  <div class="header">
    <div class="institution">Industry–Institute Interaction Cell (IIIC)</div>
    <div class="department">Department of Computer Science & Engineering</div>
    <div class="title">${escapeXml(opts.title)}</div>
    <div class="meta">
      <span><strong>Academic Session:</strong> ${escapeXml(opts.sessionName || "Active Session")}</span>
      <span>${escapeXml(opts.totalRecordsLabel || `Total Records: ${opts.data.length}`)}</span>
      <span><strong>Generated:</strong> ${new Date().toLocaleString()}</span>
    </div>
  </div>

  <table>
    <thead>
      <tr>${headersHtml}</tr>
    </thead>
    <tbody>
      ${rowsHtml}
    </tbody>
  </table>

  <div class="footer">
    Internship Management System • Confidential Institutional Overview Report • Page 1 of 1
  </div>

  <script>
    window.onload = function() {
      setTimeout(function() {
        window.print();
      }, 400);
    };
  </script>
</body>
</html>`;

  printWindow.document.open();
  printWindow.document.write(html);
  printWindow.document.close();
}

/**
 * Exports an SVG chart element to a high-resolution PNG image with title banner and legends.
 */
export async function exportChartToPng(opts: ChartExportOptions): Promise<void> {
  const canvas = document.createElement("canvas");
  const ctx = canvas.getContext("2d");
  if (!ctx) return;

  const width = 1000;
  const height = 750;
  const scale = 2; // Retina 2x scale for sharp output

  canvas.width = width * scale;
  canvas.height = height * scale;
  ctx.scale(scale, scale);

  // Background
  ctx.fillStyle = "#ffffff";
  ctx.fillRect(0, 0, width, height);

  // Title Banner
  ctx.fillStyle = "#1e40af";
  ctx.font = "bold 20px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
  ctx.textAlign = "center";
  ctx.fillText(opts.title, width / 2, 45);

  ctx.fillStyle = "#64748b";
  ctx.font = "12px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
  const sub = [
    opts.sessionName ? `Session: ${opts.sessionName}` : "",
    opts.totalFormatted ? `Total: ${opts.totalFormatted}` : "",
    `Exported: ${new Date().toLocaleDateString()}`,
  ]
    .filter(Boolean)
    .join(" • ");
  ctx.fillText(sub, width / 2, 68);

  // Render SVG onto Canvas if provided
  let chartDrawn = false;
  if (opts.svgElement) {
    try {
      const svgClone = opts.svgElement.cloneNode(true) as SVGSVGElement;
      svgClone.setAttribute("width", "360");
      svgClone.setAttribute("height", "360");
      const xml = new XMLSerializer().serializeToString(svgClone);
      const svgBase64 = "data:image/svg+xml;base64," + btoa(unescape(encodeURIComponent(xml)));

      await new Promise<void>((resolve, reject) => {
        const img = new Image();
        img.onload = () => {
          ctx.drawImage(img, 70, 110, 360, 360);
          chartDrawn = true;
          resolve();
        };
        img.onerror = () => {
          resolve(); // fallback
        };
        img.src = svgBase64;
      });
    } catch {
      chartDrawn = false;
    }
  }

  // Draw Legend & Summary Table on the right
  const legendX = chartDrawn ? 470 : 80;
  const legendWidth = chartDrawn ? 460 : 840;

  ctx.fillStyle = "#0f172a";
  ctx.font = "bold 14px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
  ctx.textAlign = "left";
  ctx.fillText("Distribution Breakdown", legendX, 130);

  // Table header
  ctx.fillStyle = "#f1f5f9";
  ctx.fillRect(legendX, 145, legendWidth, 28);
  ctx.fillStyle = "#475569";
  ctx.font = "bold 11px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
  ctx.fillText("CATEGORY", legendX + 30, 163);
  ctx.fillText("VALUE / COUNT", legendX + legendWidth - 160, 163);
  ctx.fillText("PERCENTAGE", legendX + legendWidth - 65, 163);

  // Table rows
  let rowY = 190;
  opts.slices.forEach((slice, idx) => {
    // Color dot
    ctx.fillStyle = slice.color;
    ctx.beginPath();
    ctx.arc(legendX + 16, rowY - 4, 6, 0, Math.PI * 2);
    ctx.fill();

    // Category label
    ctx.fillStyle = "#1e293b";
    ctx.font = "12px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
    ctx.textAlign = "left";
    ctx.fillText(slice.label, legendX + 30, rowY);

    // Value / Count
    ctx.textAlign = "right";
    ctx.fillText(slice.formattedValue || slice.value.toLocaleString(), legendX + legendWidth - 75, rowY);

    // Percentage
    ctx.font = "bold 12px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
    ctx.fillText(`${slice.percentage.toFixed(1)}%`, legendX + legendWidth - 10, rowY);

    // Row separator
    ctx.fillStyle = "#f1f5f9";
    ctx.fillRect(legendX, rowY + 8, legendWidth, 1);

    rowY += 32;
  });

  // Footer branding
  ctx.fillStyle = "#94a3b8";
  ctx.font = "10px -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
  ctx.textAlign = "center";
  ctx.fillText("Industry–Institute Interaction Cell • Internship Management System", width / 2, height - 25);

  canvas.toBlob((blob) => {
    if (blob) {
      downloadBlob(blob, opts.filename.endsWith(".png") ? opts.filename : `${opts.filename}.png`);
    }
  }, "image/png");
}

/**
 * Exports chart and distribution summary to a publication-ready printable PDF report.
 */
export function exportChartToPdf(opts: ChartExportOptions): void {
  const printWindow = window.open("", "_blank");
  if (!printWindow) {
    alert("Popup blocked. Please allow popups to export the PDF.");
    return;
  }

  const svgHtml = opts.svgElement ? new XMLSerializer().serializeToString(opts.svgElement) : "";

  const rowsHtml = opts.slices
    .map(
      (slice, idx) => `
    <tr style="background: ${idx % 2 === 0 ? "#ffffff" : "#f8fafc"};">
      <td style="padding: 10px; border-bottom: 1px solid #e2e8f0; font-size: 12px;">
        <span style="display: inline-block; width: 12px; height: 12px; border-radius: 50%; background-color: ${
          slice.color
        }; margin-right: 8px; vertical-align: middle;"></span>
        <strong style="color: #1e293b;">${escapeXml(slice.label)}</strong>
      </td>
      <td style="padding: 10px; border-bottom: 1px solid #e2e8f0; font-size: 12px; text-align: right; font-weight: 600; color: #0f172a;">
        ${escapeXml(slice.formattedValue || slice.value.toLocaleString())}
      </td>
      <td style="padding: 10px; border-bottom: 1px solid #e2e8f0; font-size: 12px; text-align: right; font-weight: 700; color: #1e40af;">
        ${slice.percentage.toFixed(1)}%
      </td>
    </tr>
  `
    )
    .join("");

  const html = `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <title>${escapeXml(opts.title)} - Chart Distribution Report</title>
  <style>
    @page { size: portrait; margin: 15mm; }
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Arial, sans-serif; margin: 0; padding: 25px; color: #0f172a; }
    .header { text-align: center; border-bottom: 2px solid #1e40af; padding-bottom: 14px; margin-bottom: 20px; }
    .institution { font-size: 11px; font-weight: 700; letter-spacing: 0.15em; text-transform: uppercase; color: #1e40af; }
    .department { font-size: 13px; font-weight: 600; color: #334155; margin-top: 2px; }
    .title { font-size: 20px; font-weight: 700; color: #0f172a; margin-top: 8px; }
    .meta { font-size: 11px; color: #64748b; margin-top: 10px; display: flex; justify-content: space-between; }
    .content-grid { display: flex; gap: 30px; align-items: center; margin-top: 25px; }
    .chart-container { flex: 1; text-align: center; max-width: 320px; }
    .chart-container svg { width: 100%; height: auto; max-width: 300px; max-height: 300px; }
    .table-container { flex: 1.5; }
    table { width: 100%; border-collapse: collapse; }
    th { padding: 9px 10px; background-color: #1e40af; color: #ffffff; font-size: 11px; font-weight: 600; text-align: left; text-transform: uppercase; }
    .footer { margin-top: 40px; font-size: 10px; color: #94a3b8; text-align: center; border-top: 1px solid #e2e8f0; padding-top: 12px; }
    @media print {
      body { padding: 0; }
      .no-print { display: none; }
    }
  </style>
</head>
<body>
  <div class="no-print" style="margin-bottom: 15px; text-align: right;">
    <button onclick="window.print()" style="background: #1e40af; color: white; border: none; padding: 8px 16px; border-radius: 6px; font-weight: 600; cursor: pointer;">Print / Save as PDF</button>
  </div>
  <div class="header">
    <div class="institution">Industry–Institute Interaction Cell (IIIC)</div>
    <div class="department">Department of Computer Science & Engineering</div>
    <div class="title">${escapeXml(opts.title)}</div>
    <div class="meta">
      <span><strong>Academic Session:</strong> ${escapeXml(opts.sessionName || "Active Session")}</span>
      <span>${escapeXml(opts.totalFormatted ? `Total: ${opts.totalFormatted}` : "")}</span>
      <span><strong>Generated:</strong> ${new Date().toLocaleString()}</span>
    </div>
  </div>

  <div class="content-grid">
    ${svgHtml ? `<div class="chart-container">${svgHtml}</div>` : ""}
    <div class="table-container">
      <table>
        <thead>
          <tr>
            <th>Distribution Category</th>
            <th style="text-align: right;">Value / Count</th>
            <th style="text-align: right;">Percentage</th>
          </tr>
        </thead>
        <tbody>
          ${rowsHtml}
        </tbody>
      </table>
    </div>
  </div>

  <div class="footer">
    Internship Management System • Confidential Institutional Overview Analytics • Generated on ${new Date().toLocaleDateString()}
  </div>

  <script>
    window.onload = function() {
      setTimeout(function() {
        window.print();
      }, 400);
    };
  </script>
</body>
</html>`;

  printWindow.document.open();
  printWindow.document.write(html);
  printWindow.document.close();
}
