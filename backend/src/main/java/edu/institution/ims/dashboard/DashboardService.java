package edu.institution.ims.dashboard;

import edu.institution.ims.dashboard.dto.*;
import edu.institution.ims.internship.*;
import edu.institution.ims.user.Role;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import static edu.institution.ims.dashboard.dto.DashboardSummaryResponse.*;

@Service
public class DashboardService {
    private static final List<WorkflowStatus> DOCUMENTS_PENDING = List.of(WorkflowStatus.INTERNSHIP_SECURED, WorkflowStatus.DOCUMENTS_PENDING);
    private static final List<WorkflowStatus> DOCUMENTS_COMPLETE = List.of(WorkflowStatus.DOCUMENTS_COMPLETE, WorkflowStatus.DIARY_ISSUED, WorkflowStatus.INTERNSHIP_DETAILS_COMPLETE);
    private static final List<WorkflowStatus> DIARY_ISSUED = List.of(WorkflowStatus.DIARY_ISSUED, WorkflowStatus.INTERNSHIP_DETAILS_COMPLETE);
    private final DashboardAnalyticsRepository analytics;
    private final JdbcTemplate jdbc;

    public DashboardService(DashboardAnalyticsRepository analytics, JdbcTemplate jdbc) {
        this.analytics = analytics;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() { return summary(null); }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary(Long sessionId) {
        DashboardCountsProjection counts = analytics.counts(Role.STUDENT, DOCUMENTS_PENDING, DOCUMENTS_COMPLETE, DIARY_ISSUED,
                WorkflowStatus.INTERNSHIP_DETAILS_COMPLETE, WorkflowStatus.DOCUMENTS_COMPLETE, WorkflowStatus.DIARY_ISSUED, sessionId);
        return new DashboardSummaryResponse(
                new StudentOverview(zero(counts.getTotal()), zero(counts.getProfileComplete()), zero(counts.getProfileIncomplete())),
                new InternshipProgress(zero(counts.getInternshipSecured()), zero(counts.getInternshipNotSecured()), zero(counts.getDocumentsPending()),
                        zero(counts.getDocumentsComplete()), zero(counts.getDiaryIssued()), zero(counts.getDetailsComplete())),
                enumBreakdown(analytics.sourceCounts(Role.STUDENT, sessionId), InternshipSource.values()),
                enumBreakdown(analytics.companyTypeCounts(Role.STUDENT, sessionId), CompanyType.values()),
                enumBreakdown(analytics.modeCounts(Role.STUDENT, sessionId), InternshipMode.values()),
                stipend(sessionId), fullTimeEmployment(sessionId), topCompanies(sessionId),
                new Attention(zero(counts.getProfileIncomplete()), zero(counts.getInternshipNotSecured()), zero(counts.getDocumentsPending()),
                        zero(counts.getDiaryPending()), zero(counts.getDetailsPending())));
    }

    @Transactional(readOnly = true)
    public CompensationStatsResponse compensationStats(Long sessionId) {
        String statsSql = """
            SELECT 
                COALESCE(SUM(CASE WHEN id.stipend_per_month > 0 THEN id.stipend_per_month ELSE 0 END), 0) AS total_stipend,
                COALESCE(MAX(CASE WHEN id.stipend_per_month > 0 THEN id.stipend_per_month ELSE NULL END), 0) AS highest_stipend,
                COALESCE(MIN(CASE WHEN id.stipend_per_month > 0 THEN id.stipend_per_month ELSE NULL END), 0) AS lowest_stipend,
                COUNT(DISTINCT CASE WHEN (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) THEN u.id ELSE NULL END) AS ppo_students_count,
                COALESCE(SUM(CASE WHEN id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE 0 END), 0) AS total_ppo_package,
                COALESCE(MAX(CASE WHEN id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS highest_ppo_package,
                COALESCE(MIN(CASE WHEN id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS lowest_ppo_package,
                COALESCE(AVG(CASE WHEN id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS avg_ppo_package,
                COUNT(DISTINCT CASE WHEN id.stipend_per_month > 0 THEN u.id ELSE NULL END) AS stipend_students_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
        """;

        String totalStudentsSql = """
            SELECT COUNT(u.id) FROM users u 
            WHERE u.role = 'STUDENT' AND u.active = true 
              AND (? IS NULL OR u.academic_session_id = ?)
        """;

        Long totalStudentsInSession = jdbc.queryForObject(totalStudentsSql, Long.class, sessionId, sessionId);
        if (totalStudentsInSession == null) totalStudentsInSession = 0L;

        Map<String, Object> row = jdbc.queryForMap(statsSql, sessionId, sessionId);

        BigDecimal totalStipend = toBigDecimal(row.get("total_stipend"));
        BigDecimal highestStipend = toBigDecimal(row.get("highest_stipend"));
        BigDecimal lowestStipend = toBigDecimal(row.get("lowest_stipend"));
        long ppoStudentsCount = row.get("ppo_students_count") != null ? ((Number) row.get("ppo_students_count")).longValue() : 0L;
        BigDecimal totalPpoPackage = toBigDecimal(row.get("total_ppo_package"));
        BigDecimal highestPpoPackage = toBigDecimal(row.get("highest_ppo_package"));
        BigDecimal lowestPpoPackage = toBigDecimal(row.get("lowest_ppo_package"));
        BigDecimal averagePpoPackage = toBigDecimal(row.get("avg_ppo_package"));
        long stipendStudentsCount = row.get("stipend_students_count") != null ? ((Number) row.get("stipend_students_count")).longValue() : 0L;

        Map<String, List<CompensationStatsResponse.ChartSlice>> distributions = buildChartDistributions(sessionId, totalStipend, totalPpoPackage, averagePpoPackage);

        return new CompensationStatsResponse(
                totalStipend,
                highestStipend,
                lowestStipend,
                ppoStudentsCount,
                totalPpoPackage,
                highestPpoPackage,
                lowestPpoPackage,
                averagePpoPackage,
                stipendStudentsCount,
                totalStudentsInSession,
                distributions
        );
    }

    @Transactional(readOnly = true)
    public List<CompensationStudentResponse> compensationStudents(Long sessionId, String metric) {
        String baseSql = """
            SELECT 
                u.id AS student_id,
                COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                COALESCE(sp.uid, sp.roll_number, '—') AS uid,
                COALESCE(id.company_name, '—') AS company_name,
                io.internship_number,
                COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                COALESCE(id.stipend_per_month, 0) AS stipend_amount,
                CASE 
                    WHEN id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0) THEN 'OFFERED'
                    WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                    ELSE 'PENDING'
                END AS ppo_status,
                id.ppo_package AS offered_package
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
            LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
        """;

        String whereAndOrder = switch (metric != null ? metric.toUpperCase() : "TOTAL_STIPEND") {
            case "TOTAL_STIPEND" -> " AND id.stipend_per_month > 0 ORDER BY id.stipend_per_month DESC, u.id ASC";
            case "HIGHEST_STIPEND" -> " ORDER BY id.stipend_per_month DESC NULLS LAST, u.id ASC";
            case "LOWEST_STIPEND" -> " AND id.stipend_per_month > 0 ORDER BY id.stipend_per_month ASC, u.id ASC";
            case "PPO_STUDENTS" -> " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC";
            case "TOTAL_PPO_PACKAGE" -> " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC";
            case "HIGHEST_PPO_PACKAGE" -> " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC";
            case "LOWEST_PPO_PACKAGE" -> " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) AND id.ppo_package > 0 ORDER BY id.ppo_package ASC, id.company_name ASC";
            case "AVERAGE_PPO_PACKAGE" -> " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC";
            default -> " ORDER BY u.id ASC";
        };

        return jdbc.query(baseSql + whereAndOrder, (rs, rowNum) -> new CompensationStudentResponse(
                rs.getLong("student_id"),
                rs.getString("student_name"),
                rs.getString("uid"),
                rs.getString("company_name"),
                rs.getInt("internship_number"),
                rs.getString("faculty_mentor"),
                rs.getBigDecimal("stipend_amount"),
                rs.getString("ppo_status"),
                rs.getBigDecimal("offered_package")
        ), sessionId, sessionId);
    }

    @Transactional(readOnly = true)
    public List<OverviewRecordResponse> overviewRecords(Long sessionId, String category) {
        String cleanCategory = category != null ? category.trim().toUpperCase() : "TOTAL";

        boolean isStudentLevelOnly = cleanCategory.equals("TOTAL")
                || cleanCategory.equals("STUDENTS_TOTAL")
                || cleanCategory.equals("PROFILE_COMPLETE")
                || cleanCategory.equals("PROFILE_INCOMPLETE")
                || cleanCategory.equals("NOT_SECURED")
                || cleanCategory.equals("INTERNSHIP_NOT_SECURED")
                || cleanCategory.equals("ATTENTION_PROFILE_INCOMPLETE")
                || cleanCategory.equals("ATTENTION_NOT_SECURED")
                || cleanCategory.equals("LIFECYCLE_PROFILE_COMPLETE");

        String sql;
        List<Object> params = new ArrayList<>();
        params.add(sessionId);
        params.add(sessionId);

        if (isStudentLevelOnly) {
            String filterCondition = switch (cleanCategory) {
                case "PROFILE_COMPLETE", "LIFECYCLE_PROFILE_COMPLETE" -> " AND sp.id IS NOT NULL";
                case "PROFILE_INCOMPLETE", "ATTENTION_PROFILE_INCOMPLETE" -> " AND sp.id IS NULL";
                case "NOT_SECURED", "INTERNSHIP_NOT_SECURED", "ATTENTION_NOT_SECURED" ->
                    " AND NOT EXISTS (SELECT 1 FROM internship_onboarding io2 WHERE io2.student_user_id = u.id AND io2.workflow_status <> 'NOT_SECURED')";
                default -> "";
            };

            sql = """
                SELECT 
                    u.id AS student_id,
                    COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                    COALESCE(sp.uid, sp.roll_number, '—') AS uid,
                    COALESCE(sp.branch, '—') AS branch,
                    sp.semester,
                    u.email,
                    COALESCE(id.company_name, '—') AS company_name,
                    io.internship_number,
                    COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                    COALESCE(io.workflow_status, 'NOT_SECURED') AS workflow_status,
                    io.source AS internship_source,
                    id.company_type,
                    id.internship_mode,
                    COALESCE(id.stipend_per_month, 0) AS stipend_amount,
                    id.full_time_employment_offered,
                    CASE 
                        WHEN id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0) THEN 'OFFERED'
                        WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                        ELSE 'PENDING'
                    END AS ppo_status,
                    id.ppo_package AS offered_package,
                    CASE 
                        WHEN sp.id IS NULL THEN 'Profile Incomplete'
                        WHEN io.id IS NULL OR io.workflow_status = 'NOT_SECURED' THEN 'Internship Not Secured'
                        ELSE 'On Track'
                    END AS issue_or_attention
                FROM users u
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                LEFT JOIN internship_onboarding io ON io.student_user_id = u.id AND io.internship_number = 1
                LEFT JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
                LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
                LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
            """ + filterCondition + " ORDER BY u.id ASC";
        } else {
            String filterCondition;
            String orderBy = " ORDER BY u.id ASC, io.internship_number ASC";

            if (cleanCategory.startsWith("COMPANY_") && !cleanCategory.equals("COMPANY_IT") && !cleanCategory.equals("COMPANY_MANUFACTURING") && !cleanCategory.equals("COMPANY_CORE") && !cleanCategory.equals("COMPANY_OTHER")) {
                String comp = cleanCategory.substring("COMPANY_".length()).trim();
                filterCondition = " AND LOWER(TRIM(id.company_name)) = LOWER(?)";
                params.add(comp);
            } else {
                switch (cleanCategory) {
                    case "SECURED", "LIFECYCLE_INTERNSHIP_SECURED" -> filterCondition = " AND io.id IS NOT NULL";
                    case "DOCUMENTS_PENDING", "ATTENTION_DOCUMENTS_PENDING" -> filterCondition = " AND io.workflow_status IN ('INTERNSHIP_SECURED', 'DOCUMENTS_PENDING')";
                    case "DOCUMENTS_COMPLETE", "LIFECYCLE_DOCUMENTS_COMPLETE" -> filterCondition = " AND io.workflow_status IN ('DOCUMENTS_COMPLETE', 'DIARY_ISSUED', 'INTERNSHIP_DETAILS_COMPLETE')";
                    case "DIARY_ISSUED", "LIFECYCLE_DIARY_ISSUED" -> filterCondition = " AND io.workflow_status IN ('DIARY_ISSUED', 'INTERNSHIP_DETAILS_COMPLETE')";
                    case "REGISTRATION_COMPLETE", "DETAILS_COMPLETE", "LIFECYCLE_REGISTRATION_COMPLETE" -> filterCondition = " AND io.workflow_status = 'INTERNSHIP_DETAILS_COMPLETE'";
                    case "ATTENTION_DIARY_PENDING", "DIARY_PENDING" -> filterCondition = " AND io.workflow_status = 'DOCUMENTS_COMPLETE'";
                    case "ATTENTION_DETAILS_PENDING", "INTERNSHIP_DETAILS_PENDING" -> filterCondition = " AND io.workflow_status = 'DIARY_ISSUED' AND id.id IS NULL";
                    case "SOURCE_DEPARTMENT" -> filterCondition = " AND io.source = 'DEPARTMENT'";
                    case "SOURCE_CDC" -> filterCondition = " AND io.source = 'CDC'";
                    case "SOURCE_SELF" -> filterCondition = " AND io.source = 'SELF'";
                    case "COMPANY_IT" -> filterCondition = " AND id.company_type = 'IT'";
                    case "COMPANY_MANUFACTURING" -> filterCondition = " AND id.company_type = 'MANUFACTURING'";
                    case "COMPANY_CORE" -> filterCondition = " AND id.company_type = 'CORE'";
                    case "COMPANY_OTHER" -> filterCondition = " AND id.company_type = 'OTHER'";
                    case "MODE_OFFICE_REPORTING" -> filterCondition = " AND id.internship_mode = 'OFFICE_REPORTING'";
                    case "MODE_HYBRID" -> filterCondition = " AND id.internship_mode = 'HYBRID'";
                    case "MODE_ONLINE" -> filterCondition = " AND id.internship_mode = 'ONLINE'";
                    case "MODE_COLLEGE_REPORTING" -> filterCondition = " AND id.internship_mode = 'COLLEGE_REPORTING'";
                    case "PAID" -> {
                        filterCondition = " AND id.stipend_per_month > 0";
                        orderBy = " ORDER BY id.stipend_per_month DESC, u.id ASC";
                    }
                    case "UNPAID" -> {
                        filterCondition = " AND id.stipend_per_month = 0";
                        orderBy = " ORDER BY u.id ASC, io.internship_number ASC";
                    }
                    case "FTE_YES" -> {
                        filterCondition = " AND id.full_time_employment_offered = true";
                        orderBy = " ORDER BY id.ppo_package DESC NULLS LAST, u.id ASC";
                    }
                    case "FTE_NO" -> {
                        filterCondition = " AND id.full_time_employment_offered = false";
                        orderBy = " ORDER BY u.id ASC, io.internship_number ASC";
                    }
                    case "TOTAL_STIPEND", "TOTALSTIPEND" -> {
                        filterCondition = " AND id.stipend_per_month > 0";
                        orderBy = " ORDER BY id.stipend_per_month DESC, u.id ASC";
                    }
                    case "HIGHEST_STIPEND", "HIGHESTSTIPEND" -> {
                        filterCondition = "";
                        orderBy = " ORDER BY id.stipend_per_month DESC NULLS LAST, u.id ASC";
                    }
                    case "LOWEST_STIPEND", "LOWESTSTIPEND" -> {
                        filterCondition = " AND id.stipend_per_month > 0";
                        orderBy = " ORDER BY id.stipend_per_month ASC, u.id ASC";
                    }
                    case "PPO_STUDENTS", "PPOSTUDENTS", "TOTAL_PPO_PACKAGE", "TOTALPPOPACKAGE", "HIGHEST_PPO_PACKAGE", "HIGHESTPPOPACKAGE", "AVERAGE_PPO_PACKAGE", "AVERAGEPPOPACKAGE" -> {
                        filterCondition = " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0))";
                        orderBy = " ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC";
                    }
                    case "LOWEST_PPO_PACKAGE", "LOWESTPPOPACKAGE" -> {
                        filterCondition = " AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0)) AND id.ppo_package > 0";
                        orderBy = " ORDER BY id.ppo_package ASC, id.company_name ASC";
                    }
                    default -> filterCondition = "";
                }
            }

            sql = """
                SELECT 
                    u.id AS student_id,
                    COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                    COALESCE(sp.uid, sp.roll_number, '—') AS uid,
                    COALESCE(sp.branch, '—') AS branch,
                    sp.semester,
                    u.email,
                    COALESCE(id.company_name, '—') AS company_name,
                    io.internship_number,
                    COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                    io.workflow_status,
                    io.source AS internship_source,
                    id.company_type,
                    id.internship_mode,
                    COALESCE(id.stipend_per_month, 0) AS stipend_amount,
                    id.full_time_employment_offered,
                    CASE 
                        WHEN id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0) THEN 'OFFERED'
                        WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                        ELSE 'PENDING'
                    END AS ppo_status,
                    id.ppo_package AS offered_package,
                    CASE 
                        WHEN io.workflow_status IN ('INTERNSHIP_SECURED', 'DOCUMENTS_PENDING') THEN 'Documents Pending'
                        WHEN io.workflow_status = 'DOCUMENTS_COMPLETE' THEN 'Diary Pending'
                        WHEN io.workflow_status = 'DIARY_ISSUED' AND id.id IS NULL THEN 'Internship Details Pending'
                        ELSE 'In Progress'
                    END AS issue_or_attention
                FROM users u
                JOIN internship_onboarding io ON io.student_user_id = u.id
                LEFT JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
                LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
            """ + filterCondition + orderBy;
        }

        return jdbc.query(sql, (rs, rowNum) -> new OverviewRecordResponse(
                rs.getLong("student_id"),
                rs.getString("student_name"),
                rs.getString("uid"),
                rs.getString("branch"),
                rs.getObject("semester") != null ? rs.getInt("semester") : null,
                rs.getString("email"),
                rs.getString("company_name"),
                rs.getObject("internship_number") != null ? rs.getInt("internship_number") : null,
                rs.getString("faculty_mentor"),
                rs.getString("workflow_status"),
                rs.getString("internship_source"),
                rs.getString("company_type"),
                rs.getString("internship_mode"),
                rs.getBigDecimal("stipend_amount"),
                rs.getObject("full_time_employment_offered") != null ? rs.getBoolean("full_time_employment_offered") : null,
                rs.getString("ppo_status"),
                rs.getBigDecimal("offered_package"),
                rs.getString("issue_or_attention")
        ), params.toArray());
    }

    @Transactional(readOnly = true)
    public Map<String, List<CompensationStatsResponse.ChartSlice>> overviewCharts(Long sessionId) {
        // First get compensation chart distributions
        CompensationStatsResponse compStats = compensationStats(sessionId);
        Map<String, List<CompensationStatsResponse.ChartSlice>> map = new LinkedHashMap<>(compStats.chartDistributions());

        String[] colors = {"#3b82f6", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#06b6d4", "#64748b"};

        // 1. Total Students: Profile Complete vs Incomplete
        String profileStatusSql = """
            SELECT 
                CASE WHEN sp.id IS NOT NULL THEN 'Profile Complete' ELSE 'Profile Incomplete' END AS status,
                COUNT(u.id) AS cnt
            FROM users u
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY 1
        """;
        List<Map<String, Object>> profileRows = jdbc.queryForList(profileStatusSql, sessionId, sessionId);
        long totalStudents = profileRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double totalStudentsDenom = totalStudents > 0 ? (double) totalStudents : 1.0;
        List<CompensationStatsResponse.ChartSlice> studentOverviewSlices = new ArrayList<>();
        int cIdx = 0;
        for (Map<String, Object> r : profileRows) {
            String label = (String) r.get("status");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / totalStudentsDenom) * 100.0;
            studentOverviewSlices.add(new CompensationStatsResponse.ChartSlice(
                    "profile-status-" + cIdx,
                    label,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    label.contains("Complete") ? "#10b981" : "#f59e0b",
                    cnt + " student(s)",
                    cnt + " student(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("TOTAL", studentOverviewSlices);
        map.put("PROFILE_COMPLETE", studentOverviewSlices);
        map.put("PROFILE_INCOMPLETE", studentOverviewSlices);

        // 2. Internship Progress: Secured vs Not Secured
        String securedStatusSql = """
            SELECT 
                CASE WHEN EXISTS (SELECT 1 FROM internship_onboarding io WHERE io.student_user_id = u.id AND io.workflow_status <> 'NOT_SECURED')
                     THEN 'Internship Secured' ELSE 'Not Secured' END AS status,
                COUNT(u.id) AS cnt
            FROM users u
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY 1
        """;
        List<Map<String, Object>> securedRows = jdbc.queryForList(securedStatusSql, sessionId, sessionId);
        List<CompensationStatsResponse.ChartSlice> securedSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : securedRows) {
            String label = (String) r.get("status");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / totalStudentsDenom) * 100.0;
            securedSlices.add(new CompensationStatsResponse.ChartSlice(
                    "secured-status-" + cIdx,
                    label,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    label.contains("Secured") ? "#3b82f6" : "#f59e0b",
                    cnt + " student(s)",
                    cnt + " student(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("SECURED", securedSlices);
        map.put("NOT_SECURED", securedSlices);

        // 3. Workflow Progress Breakdown (Documents Pending, Complete, Diary Issued, Registration Complete)
        String workflowSql = """
            SELECT 
                io.workflow_status AS status,
                COUNT(io.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY io.workflow_status
            ORDER BY cnt DESC
        """;
        List<Map<String, Object>> wfRows = jdbc.queryForList(workflowSql, sessionId, sessionId);
        long totalWf = wfRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double totalWfDenom = totalWf > 0 ? (double) totalWf : 1.0;
        List<CompensationStatsResponse.ChartSlice> wfSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : wfRows) {
            String rawStatus = (String) r.get("status");
            String label = rawStatus != null ? rawStatus.replace("_", " ") : "Unknown";
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / totalWfDenom) * 100.0;
            wfSlices.add(new CompensationStatsResponse.ChartSlice(
                    "wf-status-" + cIdx,
                    label,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    colors[cIdx % colors.length],
                    cnt + " internship(s)",
                    cnt + " internship(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("DOCUMENTS_PENDING", wfSlices);
        map.put("DOCUMENTS_COMPLETE", wfSlices);
        map.put("DIARY_ISSUED", wfSlices);
        map.put("REGISTRATION_COMPLETE", wfSlices);
        map.put("LIFECYCLE_PROGRESS", wfSlices);

        // 4. Sources: DEPARTMENT, CDC, SELF
        String sourceSql = """
            SELECT 
                COALESCE(io.source, 'UNSPECIFIED') AS src,
                COUNT(io.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY io.source
            ORDER BY cnt DESC
        """;
        List<Map<String, Object>> srcRows = jdbc.queryForList(sourceSql, sessionId, sessionId);
        long totalSrc = srcRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double srcDenom = totalSrc > 0 ? (double) totalSrc : 1.0;
        List<CompensationStatsResponse.ChartSlice> srcSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : srcRows) {
            String src = (String) r.get("src");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / srcDenom) * 100.0;
            srcSlices.add(new CompensationStatsResponse.ChartSlice(
                    "src-" + cIdx,
                    src,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    colors[cIdx % colors.length],
                    cnt + " internship(s)",
                    cnt + " internship(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("INTERNSHIP_SOURCE", srcSlices);
        map.put("SOURCE_DEPARTMENT", srcSlices);
        map.put("SOURCE_CDC", srcSlices);
        map.put("SOURCE_SELF", srcSlices);

        // 5. Company Types: IT, MANUFACTURING, CORE, OTHER
        String ctypeSql = """
            SELECT 
                COALESCE(id.company_type, 'UNSPECIFIED') AS ctype,
                COUNT(id.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY id.company_type
            ORDER BY cnt DESC
        """;
        List<Map<String, Object>> ctypeRows = jdbc.queryForList(ctypeSql, sessionId, sessionId);
        long totalCtype = ctypeRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double ctypeDenom = totalCtype > 0 ? (double) totalCtype : 1.0;
        List<CompensationStatsResponse.ChartSlice> ctypeSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : ctypeRows) {
            String ct = (String) r.get("ctype");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / ctypeDenom) * 100.0;
            ctypeSlices.add(new CompensationStatsResponse.ChartSlice(
                    "ctype-" + cIdx,
                    ct,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    colors[cIdx % colors.length],
                    cnt + " company(ies)",
                    cnt + " company(ies) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("COMPANY_TYPE", ctypeSlices);
        map.put("COMPANY_IT", ctypeSlices);
        map.put("COMPANY_MANUFACTURING", ctypeSlices);
        map.put("COMPANY_CORE", ctypeSlices);
        map.put("COMPANY_OTHER", ctypeSlices);

        // 6. Internship Modes: OFFICE_REPORTING, HYBRID, ONLINE, COLLEGE_REPORTING
        String modeSql = """
            SELECT 
                COALESCE(id.internship_mode, 'UNSPECIFIED') AS mode,
                COUNT(id.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY id.internship_mode
            ORDER BY cnt DESC
        """;
        List<Map<String, Object>> modeRows = jdbc.queryForList(modeSql, sessionId, sessionId);
        long totalMode = modeRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double modeDenom = totalMode > 0 ? (double) totalMode : 1.0;
        List<CompensationStatsResponse.ChartSlice> modeSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : modeRows) {
            String m = (String) r.get("mode");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / modeDenom) * 100.0;
            modeSlices.add(new CompensationStatsResponse.ChartSlice(
                    "mode-" + cIdx,
                    m.replace("_", " "),
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    colors[cIdx % colors.length],
                    cnt + " internship(s)",
                    cnt + " internship(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("INTERNSHIP_MODE", modeSlices);
        map.put("MODE_OFFICE_REPORTING", modeSlices);
        map.put("MODE_HYBRID", modeSlices);
        map.put("MODE_ONLINE", modeSlices);
        map.put("MODE_COLLEGE_REPORTING", modeSlices);

        // 7. Outcomes: Paid vs Unpaid
        String paidUnpaidSql = """
            SELECT 
                CASE WHEN id.stipend_per_month > 0 THEN 'Paid Internships'
                     WHEN id.stipend_per_month = 0 THEN 'Unpaid Internships'
                     ELSE 'Stipend Not Specified' END AS status,
                COUNT(id.id) AS cnt,
                COALESCE(SUM(id.stipend_per_month), 0) AS total_val
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY 1
        """;
        List<Map<String, Object>> paidRows = jdbc.queryForList(paidUnpaidSql, sessionId, sessionId);
        long totalPaidInter = paidRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double paidDenom = totalPaidInter > 0 ? (double) totalPaidInter : 1.0;
        List<CompensationStatsResponse.ChartSlice> outcomePaidSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : paidRows) {
            String label = (String) r.get("status");
            long cnt = ((Number) r.get("cnt")).longValue();
            BigDecimal sum = toBigDecimal(r.get("total_val"));
            double pct = (cnt / paidDenom) * 100.0;
            outcomePaidSlices.add(new CompensationStatsResponse.ChartSlice(
                    "outcome-stipend-" + cIdx,
                    label,
                    sum,
                    cnt,
                    round(pct, 1),
                    label.contains("Paid") && !label.contains("Unpaid") ? "#10b981" : "#f59e0b",
                    cnt + " record(s)",
                    cnt + " record(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("PAID", outcomePaidSlices);
        map.put("UNPAID", outcomePaidSlices);

        // 8. Outcomes: Full-Time Opportunity (Yes vs No vs In Progress)
        String fteSql = """
            SELECT 
                CASE WHEN id.full_time_employment_offered = true THEN 'FTE Offered (Yes)'
                     WHEN id.full_time_employment_offered = false THEN 'FTE Not Offered (No)'
                     ELSE 'FTE Pending / Unrecorded' END AS status,
                COUNT(id.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY 1
        """;
        List<Map<String, Object>> fteRows = jdbc.queryForList(fteSql, sessionId, sessionId);
        long totalFte = fteRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double fteDenom = totalFte > 0 ? (double) totalFte : 1.0;
        List<CompensationStatsResponse.ChartSlice> fteSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : fteRows) {
            String label = (String) r.get("status");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / fteDenom) * 100.0;
            fteSlices.add(new CompensationStatsResponse.ChartSlice(
                    "fte-" + cIdx,
                    label,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    label.contains("Yes") ? "#10b981" : label.contains("No") ? "#64748b" : "#f59e0b",
                    cnt + " offer(s)",
                    cnt + " offer(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("FTE_YES", fteSlices);
        map.put("FTE_NO", fteSlices);

        // 9. Attention Items: Profile Incomplete, Not Secured, Docs Pending, Diary Pending, Details Pending
        String attentionSql = """
            SELECT 
                'Profile Incomplete' AS issue, COUNT(u.id) AS cnt
            FROM users u LEFT JOIN student_profiles sp ON sp.user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true AND (? IS NULL OR u.academic_session_id = ?) AND sp.id IS NULL
            UNION ALL
            SELECT 
                'Internship Not Secured', COUNT(u.id)
            FROM users u
            WHERE u.role = 'STUDENT' AND u.active = true AND (? IS NULL OR u.academic_session_id = ?)
              AND NOT EXISTS (SELECT 1 FROM internship_onboarding io WHERE io.student_user_id = u.id AND io.workflow_status <> 'NOT_SECURED')
            UNION ALL
            SELECT 
                'Documents Pending', COUNT(io.id)
            FROM users u JOIN internship_onboarding io ON io.student_user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true AND (? IS NULL OR u.academic_session_id = ?)
              AND io.workflow_status IN ('INTERNSHIP_SECURED', 'DOCUMENTS_PENDING')
            UNION ALL
            SELECT 
                'Diary Pending', COUNT(io.id)
            FROM users u JOIN internship_onboarding io ON io.student_user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true AND (? IS NULL OR u.academic_session_id = ?)
              AND io.workflow_status = 'DOCUMENTS_COMPLETE'
            UNION ALL
            SELECT 
                'Details Pending', COUNT(io.id)
            FROM users u JOIN internship_onboarding io ON io.student_user_id = u.id
            LEFT JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
            WHERE u.role = 'STUDENT' AND u.active = true AND (? IS NULL OR u.academic_session_id = ?)
              AND io.workflow_status = 'DIARY_ISSUED' AND id.id IS NULL
        """;
        List<Map<String, Object>> attRows = jdbc.queryForList(attentionSql, sessionId, sessionId, sessionId, sessionId, sessionId, sessionId, sessionId, sessionId, sessionId, sessionId);
        long totalAtt = attRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double attDenom = totalAtt > 0 ? (double) totalAtt : 1.0;
        List<CompensationStatsResponse.ChartSlice> attSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : attRows) {
            String issue = (String) r.get("issue");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / attDenom) * 100.0;
            attSlices.add(new CompensationStatsResponse.ChartSlice(
                    "att-" + cIdx,
                    issue,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    colors[cIdx % colors.length],
                    cnt + " item(s)",
                    cnt + " student(s) requiring attention (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("ATTENTION", attSlices);
        map.put("ATTENTION_PROFILE_INCOMPLETE", attSlices);
        map.put("ATTENTION_NOT_SECURED", attSlices);
        map.put("ATTENTION_DOCUMENTS_PENDING", attSlices);
        map.put("ATTENTION_DIARY_PENDING", attSlices);
        map.put("ATTENTION_DETAILS_PENDING", attSlices);

        // 10. Top Companies: Top companies by student count
        String topCompSql = """
            SELECT 
                COALESCE(TRIM(id.company_name), 'Unknown') AS company,
                COUNT(id.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id AND id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.company_name IS NOT NULL AND TRIM(id.company_name) <> ''
            GROUP BY 1
            ORDER BY cnt DESC
            LIMIT 6
        """;
        List<Map<String, Object>> topRows = jdbc.queryForList(topCompSql, sessionId, sessionId);
        long totalTop = topRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double topDenom = totalTop > 0 ? (double) totalTop : 1.0;
        List<CompensationStatsResponse.ChartSlice> topCompSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : topRows) {
            String comp = (String) r.get("company");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / topDenom) * 100.0;
            topCompSlices.add(new CompensationStatsResponse.ChartSlice(
                    "topcomp-" + cIdx,
                    comp,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    colors[cIdx % colors.length],
                    cnt + " student(s)",
                    comp + ": " + cnt + " student(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("TOP_COMPANIES", topCompSlices);

        return map;
    }

    private Map<String, List<CompensationStatsResponse.ChartSlice>> buildChartDistributions(
            Long sessionId, BigDecimal totalStipend, BigDecimal totalPpoPackage, BigDecimal avgPpoPackage) {
        Map<String, List<CompensationStatsResponse.ChartSlice>> map = new LinkedHashMap<>();

        // 1. Total Stipend: Distribution by stipend tier
        String stipendTierSql = """
            SELECT 
                CASE 
                    WHEN id.stipend_per_month < 10000 THEN '< ₹10k'
                    WHEN id.stipend_per_month BETWEEN 10000 AND 25000 THEN '₹10k - ₹25k'
                    WHEN id.stipend_per_month BETWEEN 25001 AND 50000 THEN '₹25k - ₹50k'
                    WHEN id.stipend_per_month BETWEEN 50001 AND 100000 THEN '₹50k - ₹1L'
                    ELSE '> ₹1L'
                END AS tier,
                SUM(id.stipend_per_month) AS tier_sum,
                COUNT(id.id) AS tier_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
              AND id.stipend_per_month > 0
            GROUP BY 1
            ORDER BY tier_sum DESC
        """;
        List<CompensationStatsResponse.ChartSlice> totalStipendSlices = new ArrayList<>();
        double totalStipendDouble = totalStipend != null && totalStipend.doubleValue() > 0 ? totalStipend.doubleValue() : 1.0;
        String[] colors = {"#3b82f6", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#06b6d4"};
        int colorIdx = 0;
        List<Map<String, Object>> stipendTiers = jdbc.queryForList(stipendTierSql, sessionId, sessionId);
        for (Map<String, Object> tierRow : stipendTiers) {
            String label = (String) tierRow.get("tier");
            BigDecimal sum = toBigDecimal(tierRow.get("tier_sum"));
            long count = ((Number) tierRow.get("tier_count")).longValue();
            double pct = (sum.doubleValue() / totalStipendDouble) * 100.0;
            totalStipendSlices.add(new CompensationStatsResponse.ChartSlice(
                    "stipend-tier-" + colorIdx,
                    label,
                    sum,
                    count,
                    round(pct, 1),
                    colors[colorIdx % colors.length],
                    "₹" + formatIndianNumber(sum),
                    count + " student(s) · ₹" + formatIndianNumber(sum) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("totalStipend", totalStipendSlices);

        // 2. Highest Stipend: Paying internships across upper vs mid vs base bands
        String payingBandsSql = """
            SELECT 
                CASE 
                    WHEN id.stipend_per_month > 100000 THEN 'Elite Tier (> ₹1L/mo)'
                    WHEN id.stipend_per_month >= 50000 THEN 'High Tier (₹50k - ₹1L/mo)'
                    WHEN id.stipend_per_month >= 10000 THEN 'Mid Tier (₹10k - ₹50k/mo)'
                    ELSE 'Base Tier (< ₹10k/mo)'
                END AS band,
                MAX(id.stipend_per_month) AS max_stipend,
                COUNT(id.id) AS band_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
              AND id.stipend_per_month > 0
            GROUP BY 1
            ORDER BY max_stipend DESC
        """;
        List<CompensationStatsResponse.ChartSlice> highestStipendSlices = new ArrayList<>();
        List<Map<String, Object>> bands = jdbc.queryForList(payingBandsSql, sessionId, sessionId);
        long totalPaying = bands.stream().mapToLong(b -> ((Number) b.get("band_count")).longValue()).sum();
        double denom = totalPaying > 0 ? (double) totalPaying : 1.0;
        colorIdx = 0;
        for (Map<String, Object> bandRow : bands) {
            String label = (String) bandRow.get("band");
            BigDecimal max = toBigDecimal(bandRow.get("max_stipend"));
            long count = ((Number) bandRow.get("band_count")).longValue();
            double pct = (count / denom) * 100.0;
            highestStipendSlices.add(new CompensationStatsResponse.ChartSlice(
                    "highest-stipend-" + colorIdx,
                    label,
                    max,
                    count,
                    round(pct, 1),
                    colors[colorIdx % colors.length],
                    "Max ₹" + formatIndianNumber(max),
                    count + " student(s) · Peak: ₹" + formatIndianNumber(max) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("highestStipend", highestStipendSlices);

        // 3. Lowest Stipend: Paying internships distribution excluding unpaid
        map.put("lowestStipend", highestStipendSlices);

        // 4. Students with PPO: Distribution by hiring company
        String ppoCompanySql = """
            SELECT 
                COALESCE(TRIM(id.company_name), 'Unknown') AS company,
                COUNT(DISTINCT u.id) AS student_count,
                COALESCE(AVG(id.ppo_package), 0) AS avg_pkg
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
              AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0))
            GROUP BY 1
            ORDER BY student_count DESC, avg_pkg DESC
        """;
        List<CompensationStatsResponse.ChartSlice> ppoCompanySlices = new ArrayList<>();
        List<Map<String, Object>> ppoCompanies = jdbc.queryForList(ppoCompanySql, sessionId, sessionId);
        long totalPpoStudents = ppoCompanies.stream().mapToLong(c -> ((Number) c.get("student_count")).longValue()).sum();
        double ppoDenom = totalPpoStudents > 0 ? (double) totalPpoStudents : 1.0;
        colorIdx = 0;
        for (Map<String, Object> cRow : ppoCompanies) {
            String company = (String) cRow.get("company");
            long count = ((Number) cRow.get("student_count")).longValue();
            BigDecimal avgPkg = toBigDecimal(cRow.get("avg_pkg"));
            double pct = (count / ppoDenom) * 100.0;
            ppoCompanySlices.add(new CompensationStatsResponse.ChartSlice(
                    "ppo-comp-" + colorIdx,
                    company,
                    avgPkg,
                    count,
                    round(pct, 1),
                    colors[colorIdx % colors.length],
                    count + " offer(s)",
                    count + " student(s) · Avg: ₹" + formatIndianNumber(avgPkg) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("ppoStudents", ppoCompanySlices);

        // 5. Total PPO Package: Distribution of cumulative package value by company
        String ppoValueCompanySql = """
            SELECT 
                COALESCE(TRIM(id.company_name), 'Unknown') AS company,
                SUM(COALESCE(id.ppo_package, 0)) AS total_pkg,
                COUNT(id.id) AS offer_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
              AND (id.full_time_employment_offered = true OR (id.ppo_package IS NOT NULL AND id.ppo_package > 0))
            GROUP BY 1
            ORDER BY total_pkg DESC
        """;
        List<CompensationStatsResponse.ChartSlice> totalPpoSlices = new ArrayList<>();
        List<Map<String, Object>> ppoValueCompanies = jdbc.queryForList(ppoValueCompanySql, sessionId, sessionId);
        double totalPpoDouble = totalPpoPackage != null && totalPpoPackage.doubleValue() > 0 ? totalPpoPackage.doubleValue() : 1.0;
        colorIdx = 0;
        for (Map<String, Object> cRow : ppoValueCompanies) {
            String company = (String) cRow.get("company");
            BigDecimal sumPkg = toBigDecimal(cRow.get("total_pkg"));
            long count = ((Number) cRow.get("offer_count")).longValue();
            double pct = (sumPkg.doubleValue() / totalPpoDouble) * 100.0;
            totalPpoSlices.add(new CompensationStatsResponse.ChartSlice(
                    "ppo-val-" + colorIdx,
                    company,
                    sumPkg,
                    count,
                    round(pct, 1),
                    colors[colorIdx % colors.length],
                    "₹" + formatIndianNumber(sumPkg),
                    company + ": ₹" + formatIndianNumber(sumPkg) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("totalPpoPackage", totalPpoSlices);

        // 6. Highest PPO Package: Tier breakdown
        String pkgTierSql = """
            SELECT 
                CASE 
                    WHEN id.ppo_package >= 2000000 THEN 'Tier 1 (≥ ₹20 LPA)'
                    WHEN id.ppo_package >= 1500000 THEN 'Tier 2 (₹15 - ₹20 LPA)'
                    WHEN id.ppo_package >= 1000000 THEN 'Tier 3 (₹10 - ₹15 LPA)'
                    ELSE 'Tier 4 (< ₹10 LPA)'
                END AS tier,
                COUNT(id.id) AS tier_count,
                MAX(id.ppo_package) AS max_pkg
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND id.deleted_at IS NULL
              AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
              AND id.ppo_package IS NOT NULL AND id.ppo_package > 0
            GROUP BY 1
            ORDER BY max_pkg DESC
        """;
        List<CompensationStatsResponse.ChartSlice> highestPpoSlices = new ArrayList<>();
        List<Map<String, Object>> pkgTiers = jdbc.queryForList(pkgTierSql, sessionId, sessionId);
        long totalPpoOffers = pkgTiers.stream().mapToLong(t -> ((Number) t.get("tier_count")).longValue()).sum();
        double ppoOffersDenom = totalPpoOffers > 0 ? (double) totalPpoOffers : 1.0;
        colorIdx = 0;
        for (Map<String, Object> tRow : pkgTiers) {
            String tier = (String) tRow.get("tier");
            long count = ((Number) tRow.get("tier_count")).longValue();
            BigDecimal maxPkg = toBigDecimal(tRow.get("max_pkg"));
            double pct = (count / ppoOffersDenom) * 100.0;
            highestPpoSlices.add(new CompensationStatsResponse.ChartSlice(
                    "high-ppo-" + colorIdx,
                    tier,
                    maxPkg,
                    count,
                    round(pct, 1),
                    colors[colorIdx % colors.length],
                    "Peak ₹" + formatIndianNumber(maxPkg),
                    count + " offer(s) · Peak: ₹" + formatIndianNumber(maxPkg) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("highestPpoPackage", highestPpoSlices);

        // 7. Lowest PPO Package: Same tiers or entry brackets
        map.put("lowestPpoPackage", highestPpoSlices);

        // 8. Average PPO Package: Above vs Below Average
        List<CompensationStatsResponse.ChartSlice> avgPpoSlices = new ArrayList<>();
        if (avgPpoPackage != null && avgPpoPackage.compareTo(BigDecimal.ZERO) > 0) {
            String aboveBelowSql = """
                SELECT 
                    CASE WHEN id.ppo_package >= ? THEN 'Above or Equal to Average' ELSE 'Below Average' END AS comparison,
                    COUNT(id.id) AS comp_count,
                    AVG(id.ppo_package) AS comp_avg
                FROM users u
                JOIN internship_onboarding io ON io.student_user_id = u.id
                JOIN internship_details id ON id.onboarding_id = io.id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
                  AND id.deleted_at IS NULL
                  AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')
                  AND id.ppo_package IS NOT NULL AND id.ppo_package > 0
                GROUP BY 1
                ORDER BY comp_avg DESC
            """;
            List<Map<String, Object>> compList = jdbc.queryForList(aboveBelowSql, avgPpoPackage, sessionId, sessionId);
            long totalCompOffers = compList.stream().mapToLong(c -> ((Number) c.get("comp_count")).longValue()).sum();
            double compDenom = totalCompOffers > 0 ? (double) totalCompOffers : 1.0;
            colorIdx = 0;
            for (Map<String, Object> cRow : compList) {
                String comp = (String) cRow.get("comparison");
                long count = ((Number) cRow.get("comp_count")).longValue();
                BigDecimal compAvg = toBigDecimal(cRow.get("comp_avg"));
                double pct = (count / compDenom) * 100.0;
                avgPpoSlices.add(new CompensationStatsResponse.ChartSlice(
                        "avg-comp-" + colorIdx,
                        comp,
                        compAvg,
                        count,
                        round(pct, 1),
                        colorIdx == 0 ? "#10b981" : "#f59e0b",
                        "Avg ₹" + formatIndianNumber(compAvg),
                        count + " offer(s) · Avg: ₹" + formatIndianNumber(compAvg) + " (" + round(pct, 1) + "%)"
                ));
                colorIdx++;
            }
        }
        map.put("averagePpoPackage", avgPpoSlices);

        return map;
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number num) return BigDecimal.valueOf(num.doubleValue());
        try { return new BigDecimal(value.toString()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private static double round(double value, int places) {
        if (places < 0) return value;
        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    private static String formatIndianNumber(BigDecimal number) {
        if (number == null) return "0";
        long val = number.longValue();
        if (val >= 10000000) {
            return String.format(Locale.US, "%.2f Cr", val / 10000000.0);
        } else if (val >= 100000) {
            return String.format(Locale.US, "%.2f L", val / 100000.0);
        } else if (val >= 1000) {
            return String.format(Locale.US, "%.1f k", val / 1000.0);
        }
        return String.valueOf(val);
    }

    private Stipend stipend(Long sessionId) {
        StipendProjection projection = analytics.stipend(Role.STUDENT, sessionId);
        if (projection == null) {
            return new Stipend(0L, 0L, null);
        }
        return new Stipend(zero(projection.getPaid()), zero(projection.getUnpaid()), projection.getAveragePaidMonthlyStipend());
    }
    private FullTimeEmployment fullTimeEmployment(Long sessionId) {
        Map<Boolean, Long> values = new HashMap<>();
        List<BooleanCountProjection> rows = analytics.fullTimeEmploymentCounts(Role.STUDENT, sessionId);
        if (rows != null) {
            rows.forEach(row -> {
                if (row != null && row.getValue() != null) {
                    values.put(row.getValue(), zero(row.getCount()));
                }
            });
        }
        return new FullTimeEmployment(values.getOrDefault(true, 0L), values.getOrDefault(false, 0L));
    }
    private List<TopCompany> topCompanies(Long sessionId) {
        List<TopCompanyProjection> rows = analytics.topCompanies(Role.STUDENT, Pageable.unpaged(), sessionId);
        if (rows == null) return List.of();
        return rows.stream()
                .filter(row -> row != null && row.getCompanyName() != null && !row.getCompanyName().isBlank())
                .map(row -> new TopCompany(row.getCompanyName(), zero(row.getStudentCount()))).toList();
    }
    private static List<Breakdown> enumBreakdown(List<EnumCountProjection> rows, Enum<?>[] options) {
        Map<String, Long> values = new HashMap<>();
        if (rows != null) {
            rows.forEach(row -> {
                if (row != null && row.getValue() != null) {
                    values.put(row.getValue().name(), zero(row.getCount()));
                }
            });
        }
        return Arrays.stream(options).map(option -> new Breakdown(option.name(), label(option), values.getOrDefault(option.name(), 0L))).toList();
    }
    private static String label(Enum<?> value) {
        if (value instanceof InternshipSource source) return source.getLabel();
        if (value instanceof CompanyType type) return type.getLabel();
        if (value instanceof InternshipMode mode) return mode.getLabel();
        return value.name();
    }
    private static long zero(Long value) { return value == null ? 0L : value; }
}

