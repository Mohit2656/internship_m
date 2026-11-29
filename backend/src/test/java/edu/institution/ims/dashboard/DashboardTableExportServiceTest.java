package edu.institution.ims.dashboard;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardTableExportServiceTest {

    private final DashboardTableExportService service = new DashboardTableExportService();

    @Test
    void testExportTableAsXlsx() throws IOException {
        TableExportRequest request = new TableExportRequest(
                "Paid Internships",
                "2026-2027",
                "6 Records • 6 Unique Students",
                "IMS_Paid_Internships_2026-11-29",
                "XLSX",
                List.of("Student Name", "UID", "Company", "Stipend"),
                List.of(
                        List.of("John Doe", "23001001", "Acme Corp", "₹25,000"),
                        List.of("Jane Smith", "23001002", "Tech Inc", "₹30,000")
                )
        );

        ResponseEntity<Resource> response = service.exportTable(request);
        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                response.getHeaders().getContentType().toString());

        ByteArrayResource resource = (ByteArrayResource) response.getBody();
        assertNotNull(resource);
        byte[] bytes = resource.getByteArray();
        assertTrue(bytes.length > 0);

        // Verify it is a valid OOXML workbook by opening with POI XSSFWorkbook
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheet("Overview Records");
            assertNotNull(sheet);
            assertEquals("Paid Internships", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Student Name", sheet.getRow(4).getCell(0).getStringCellValue());
            assertEquals("John Doe", sheet.getRow(5).getCell(0).getStringCellValue());
        }
    }

    @Test
    void testExportTableAsCsv() throws IOException {
        TableExportRequest request = new TableExportRequest(
                "Paid Internships",
                "2026-2027",
                "6 Records",
                "IMS_Paid_Internships",
                "CSV",
                List.of("Student Name", "Company"),
                List.of(List.of("John Doe", "Acme Corp"))
        );

        ResponseEntity<Resource> response = service.exportTable(request);
        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getHeaders().getContentType().toString().contains("text/csv"));

        ByteArrayResource resource = (ByteArrayResource) response.getBody();
        String csv = new String(resource.getByteArray(), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\ufeff"));
        assertTrue(csv.contains("Student Name,Company"));
        assertTrue(csv.contains("John Doe,Acme Corp"));
    }
}
