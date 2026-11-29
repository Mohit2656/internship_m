package edu.institution.ims.dashboard;

import edu.institution.ims.dashboard.dto.DashboardSummaryResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class DashboardController {
    private final DashboardService service;
    private final edu.institution.ims.academicsession.AcademicSessionService sessions;
    private final DashboardTableExportService tableExportService;

    public DashboardController(DashboardService service,
                               edu.institution.ims.academicsession.AcademicSessionService sessions,
                               DashboardTableExportService tableExportService) {
        this.service = service;
        this.sessions = sessions;
        this.tableExportService = tableExportService;
    }
    @GetMapping("/summary")
    public DashboardSummaryResponse summary(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.summary(sessions.selectedId(target));
    }

    @GetMapping("/compensation-stats")
    public edu.institution.ims.dashboard.dto.CompensationStatsResponse compensationStats(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.compensationStats(sessions.selectedId(target));
    }

    @GetMapping("/compensation-students")
    public java.util.List<edu.institution.ims.dashboard.dto.CompensationStudentResponse> compensationStudents(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false, defaultValue = "TOTAL_STIPEND") String metric) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.compensationStudents(sessions.selectedId(target), metric);
    }

    @GetMapping("/overview-records")
    public java.util.List<edu.institution.ims.dashboard.dto.OverviewRecordResponse> overviewRecords(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false, defaultValue = "TOTAL") String category) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.overviewRecords(sessions.selectedId(target), category);
    }

    @GetMapping("/overview-charts")
    public java.util.Map<String, java.util.List<edu.institution.ims.dashboard.dto.CompensationStatsResponse.ChartSlice>> overviewCharts(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.overviewCharts(sessions.selectedId(target));
    }

    @PostMapping("/export-table")
    public ResponseEntity<Resource> exportTable(@RequestBody TableExportRequest request) throws IOException {
        return tableExportService.exportTable(request);
    }
}
