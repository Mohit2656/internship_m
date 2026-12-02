package edu.institution.ims.dashboard;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class DashboardTableExportService {
    private static final int MAX_EXPORT_ROWS = 50_000;

    public ResponseEntity<Resource> exportTable(TableExportRequest request) throws IOException {
        if (request.rows() != null && request.rows().size() > MAX_EXPORT_ROWS) {
            throw new IllegalArgumentException("Export row limit exceeded (" + MAX_EXPORT_ROWS + " max)");
        }
        String format = request.format() != null ? request.format().toUpperCase() : "XLSX";
        String baseFilename = (request.filename() != null && !request.filename().isBlank())
                ? request.filename()
                : "IMS_Export_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"));
        String safeBaseFilename = baseFilename.replaceAll("[^a-zA-Z0-9._-]", "_");

        if ("CSV".equals(format)) {
            byte[] csvBytes = generateCsv(request);
            String filename = safeBaseFilename.endsWith(".csv") ? safeBaseFilename : safeBaseFilename + ".csv";
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                    .body(new ByteArrayResource(csvBytes));
        }

        // Default: Real binary OOXML XLSX
        byte[] xlsxBytes = generateXlsx(request);
        String filename = safeBaseFilename.endsWith(".xlsx") ? safeBaseFilename : safeBaseFilename + ".xlsx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(new ByteArrayResource(xlsxBytes));
    }

    private byte[] generateXlsx(TableExportRequest request) throws IOException {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
            workbook.setCompressTempFiles(true);
            Sheet sheet = workbook.createSheet("Overview Records");

            // Setup Print options
            sheet.getPrintSetup().setLandscape(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.getPrintSetup().setFitHeight((short) 0);

            // Font & Styles
            Font titleFont = workbook.createFont();
            titleFont.setFontName("Calibri");
            titleFont.setFontHeightInPoints((short) 15);
            titleFont.setBold(true);
            titleFont.setColor(IndexedColors.DARK_BLUE.getIndex());

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.LEFT);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            Font subFont = workbook.createFont();
            subFont.setFontName("Calibri");
            subFont.setFontHeightInPoints((short) 10);
            subFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            subFont.setItalic(true);

            CellStyle subStyle = workbook.createCellStyle();
            subStyle.setFont(subFont);
            subStyle.setAlignment(HorizontalAlignment.LEFT);
            subStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            Font headerFont = workbook.createFont();
            headerFont.setFontName("Calibri");
            headerFont.setFontHeightInPoints((short) 11);
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.LEFT);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.MEDIUM);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setBottomBorderColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setWrapText(true);

            Font dataFont = workbook.createFont();
            dataFont.setFontName("Calibri");
            dataFont.setFontHeightInPoints((short) 10);

            CellStyle evenStyle = workbook.createCellStyle();
            evenStyle.setFont(dataFont);
            evenStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            evenStyle.setBorderBottom(BorderStyle.THIN);
            evenStyle.setBorderTop(BorderStyle.THIN);
            evenStyle.setBorderLeft(BorderStyle.THIN);
            evenStyle.setBorderRight(BorderStyle.THIN);
            evenStyle.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            evenStyle.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            evenStyle.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            evenStyle.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            evenStyle.setWrapText(true);

            CellStyle oddStyle = workbook.createCellStyle();
            oddStyle.setFont(dataFont);
            oddStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            oddStyle.setBorderBottom(BorderStyle.THIN);
            oddStyle.setBorderTop(BorderStyle.THIN);
            oddStyle.setBorderLeft(BorderStyle.THIN);
            oddStyle.setBorderRight(BorderStyle.THIN);
            oddStyle.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            oddStyle.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            oddStyle.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            oddStyle.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            oddStyle.setWrapText(true);

            int rowIndex = 0;

            // Row 0: Title
            Row titleRow = sheet.createRow(rowIndex++);
            titleRow.setHeightInPoints(24);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(request.title() != null ? request.title() : "IMS Overview Records");
            titleCell.setCellStyle(titleStyle);

            // Row 1: Session & Subtitle
            Row subRow = sheet.createRow(rowIndex++);
            subRow.setHeightInPoints(18);
            Cell subCell = subRow.createCell(0);
            StringBuilder subText = new StringBuilder();
            if (request.sessionName() != null && !request.sessionName().isBlank()) {
                subText.append("Academic Session: ").append(request.sessionName());
            }
            if (request.subtitle() != null && !request.subtitle().isBlank()) {
                if (subText.length() > 0) subText.append(" • ");
                subText.append(request.subtitle());
            }
            subCell.setCellValue(subText.toString());
            subCell.setCellStyle(subStyle);

            // Row 2: Generated On
            Row genRow = sheet.createRow(rowIndex++);
            genRow.setHeightInPoints(16);
            Cell genCell = genRow.createCell(0);
            genCell.setCellValue("Exported on: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            genCell.setCellStyle(subStyle);

            // Row 3: Blank separator
            Row blankRow = sheet.createRow(rowIndex++);
            blankRow.setHeightInPoints(8);

            // Row 4: Header
            int headerRowIndex = rowIndex;
            Row headerRow = sheet.createRow(rowIndex++);
            headerRow.setHeightInPoints(28);

            List<String> headers = request.headers() != null ? request.headers() : List.of();
            for (int col = 0; col < headers.size(); col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(headers.get(col));
                cell.setCellStyle(headerStyle);
            }

            // Data Rows
            List<List<String>> rows = request.rows() != null ? request.rows() : List.of();
            for (int r = 0; r < rows.size(); r++) {
                Row dataRow = sheet.createRow(rowIndex++);
                List<String> rowData = rows.get(r);
                CellStyle style = (r % 2 == 0) ? evenStyle : oddStyle;
                int maxLinesInRow = 1;
                for (int col = 0; col < headers.size(); col++) {
                    Cell cell = dataRow.createCell(col);
                    String val = col < rowData.size() ? rowData.get(col) : "";
                    if (val == null) val = "";
                    cell.setCellValue(val);
                    cell.setCellStyle(style);

                    int lineBreaks = val.split("\n", -1).length;
                    if (lineBreaks > maxLinesInRow) {
                        maxLinesInRow = lineBreaks;
                    }
                }
                dataRow.setHeightInPoints(Math.max(22, maxLinesInRow * 18));
            }

            // Freeze pane below headers
            sheet.createFreezePane(0, headerRowIndex + 1);

            // Adjust column widths safely
            for (int col = 0; col < headers.size(); col++) {
                int maxLen = headers.get(col).length();
                for (List<String> row : rows) {
                    if (col < row.size() && row.get(col) != null) {
                        for (String part : row.get(col).split("\n")) {
                            maxLen = Math.max(maxLen, Math.min(part.length(), 60));
                        }
                    }
                }
                int width = Math.min(50, Math.max(14, maxLen + 4));
                sheet.setColumnWidth(col, width * 256);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            workbook.dispose();
            return out.toByteArray();
        }
    }

    private byte[] generateCsv(TableExportRequest request) {
        StringBuilder sb = new StringBuilder();
        // UTF-8 BOM
        sb.append('\ufeff');

        // Title & metadata
        if (request.title() != null) {
            sb.append(escapeCsv(request.title())).append("\r\n");
        }
        if (request.sessionName() != null) {
            sb.append(escapeCsv("Academic Session: " + request.sessionName())).append("\r\n");
        }
        if (request.subtitle() != null) {
            sb.append(escapeCsv(request.subtitle())).append("\r\n");
        }
        sb.append(escapeCsv("Exported On: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))).append("\r\n\r\n");

        // Headers
        List<String> headers = request.headers() != null ? request.headers() : List.of();
        for (int i = 0; i < headers.size(); i++) {
            sb.append(escapeCsv(headers.get(i)));
            if (i < headers.size() - 1) sb.append(",");
        }
        sb.append("\r\n");

        // Rows
        List<List<String>> rows = request.rows() != null ? request.rows() : List.of();
        for (List<String> row : rows) {
            for (int i = 0; i < headers.size(); i++) {
                String val = i < row.size() ? row.get(i) : "";
                sb.append(escapeCsv(val != null ? val : ""));
                if (i < headers.size() - 1) sb.append(",");
            }
            sb.append("\r\n");
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escapeCsv(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n") || val.contains("\r")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}
