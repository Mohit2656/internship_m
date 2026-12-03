package edu.institution.ims.monthlyprogress;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/monthly-progress")
public class AdminMonthlyProgressController {
    private final MonthlyProgressService service;

    public AdminMonthlyProgressController(MonthlyProgressService service) {
        this.service = service;
    }

    @GetMapping
    public List<MonthlyProgressReportResponse> reports(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.adminReports(target, page, size);
    }

    @GetMapping("/{reportId}")
    public MonthlyProgressReportResponse report(@PathVariable Long reportId) {
        return service.adminReport(reportId);
    }

    @GetMapping("/{reportId}/photo")
    public ResponseEntity<?> photo(@PathVariable Long reportId,
            @RequestParam(defaultValue = "false") boolean download) {
        return MonthlyProgressDownloads.response(service.adminPhoto(reportId), !download);
    }

    @GetMapping("/{reportId}/pdf")
    public ResponseEntity<?> pdf(@PathVariable Long reportId) {
        return MonthlyProgressDownloads.response(service.adminPdf(reportId), false);
    }

    @GetMapping("/{reportId}/attachment")
    public ResponseEntity<?> attachment(@PathVariable Long reportId,
            @RequestParam(defaultValue = "false") boolean download) {
        return MonthlyProgressDownloads.response(service.adminAttachment(reportId), !download);
    }
}
