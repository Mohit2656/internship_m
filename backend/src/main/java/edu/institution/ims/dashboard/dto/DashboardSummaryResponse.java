package edu.institution.ims.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        StudentOverview students,
        InternshipProgress internshipProgress,
        List<Breakdown> sources,
        List<Breakdown> companyTypes,
        List<Breakdown> internshipModes,
        Stipend stipend,
        FullTimeEmployment fullTimeEmployment,
        List<TopCompany> topCompanies
) {
    public record StudentOverview(long total, long profileComplete, long profileIncomplete) {}
    public record InternshipProgress(long secured, long notSecured, long diaryIssued) {}
    public record Breakdown(String value, String label, long count) {}
    public record Stipend(long total, long paid, long unpaid, BigDecimal averagePaidMonthlyStipend) {}
    public record FullTimeEmployment(long yes, long no) {}
    public record TopCompany(String companyName, long students) {}
}
