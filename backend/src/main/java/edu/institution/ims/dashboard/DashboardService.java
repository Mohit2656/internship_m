package edu.institution.ims.dashboard;

import edu.institution.ims.dashboard.dto.*;
import edu.institution.ims.internship.*;
import edu.institution.ims.user.Role;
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
    private static final String PROFILE_COMPLETE_SQL = """
            (sp.id IS NOT NULL
              AND NULLIF(TRIM(sp.student_name), '') IS NOT NULL
              AND sp.branch IS NOT NULL
              AND NULLIF(TRIM(sp.uid), '') IS NOT NULL
              AND NULLIF(TRIM(sp.permanent_address), '') IS NOT NULL
              AND NULLIF(TRIM(sp.personal_email), '') IS NOT NULL
              AND NULLIF(TRIM(sp.institute_email), '') IS NOT NULL
              AND NULLIF(TRIM(sp.phone_number), '') IS NOT NULL
              AND NULLIF(TRIM(sp.guardian_name), '') IS NOT NULL
              AND NULLIF(TRIM(sp.guardian_contact), '') IS NOT NULL
              AND NULLIF(TRIM(sp.emergency_contact), '') IS NOT NULL
              AND NULLIF(TRIM(sp.blood_group), '') IS NOT NULL
              AND NULLIF(TRIM(sp.aadhaar_last_four), '') IS NOT NULL
              AND NULLIF(TRIM(sp.internship_coordinator_name), '') IS NOT NULL
              AND NULLIF(TRIM(sp.internship_coordinator_contact), '') IS NOT NULL
              AND NULLIF(TRIM(sp.cdc_coordinator_name), '') IS NOT NULL
              AND NULLIF(TRIM(sp.cdc_coordinator_contact), '') IS NOT NULL
              AND NULLIF(TRIM(sp.academic_year), '') IS NOT NULL
              AND sp.semester IS NOT NULL)
            """;

    private static final String ACTIVE_ONBOARDING_DETAILS_COND =
            "io.workflow_status <> 'NOT_SECURED' AND (id.id IS NULL OR (id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')))";

    private static final String ACTIVE_DETAILS_ONLY_COND =
            "id.deleted_at IS NULL AND (id.lifecycle_status IS NULL OR id.lifecycle_status <> 'TERMINATED_EARLY')";

    private static final String SECURED_EXISTS_SQL = """
            EXISTS (
                SELECT 1
                FROM internship_onboarding io_s
                LEFT JOIN internship_details id_s ON id_s.onboarding_id = io_s.id
                WHERE io_s.student_user_id = u.id
                  AND io_s.workflow_status <> 'NOT_SECURED'
                  AND (id_s.id IS NULL OR (id_s.deleted_at IS NULL AND (id_s.lifecycle_status IS NULL OR id_s.lifecycle_status <> 'TERMINATED_EARLY')))
            )
            """;

    private final DashboardAnalyticsRepository analytics;
    private final JdbcTemplate jdbc;

    public DashboardService(DashboardAnalyticsRepository analytics, JdbcTemplate jdbc) {
        this.analytics = analytics;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() {
        return summary(null);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary(Long sessionId) {
        String studentCountsSql = """
            SELECT
                COUNT(u.id) AS total_students,
                COALESCE(SUM(CASE WHEN %s THEN 1 ELSE 0 END), 0) AS profile_complete,
                COALESCE(SUM(CASE WHEN NOT %s THEN 1 ELSE 0 END), 0) AS profile_incomplete,
                COALESCE(SUM(CASE WHEN %s THEN 1 ELSE 0 END), 0) AS internship_secured,
                COALESCE(SUM(CASE WHEN NOT %s THEN 1 ELSE 0 END), 0) AS internship_not_secured
            FROM users u
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            """.formatted(PROFILE_COMPLETE_SQL, PROFILE_COMPLETE_SQL, SECURED_EXISTS_SQL, SECURED_EXISTS_SQL);

        Map<String, Object> studentCounts = jdbc.queryForMap(studentCountsSql, sessionId, sessionId);

        String diaryIssuedSql = """
            SELECT COUNT(io.id)
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            LEFT JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND (io.diary_issued = true OR io.workflow_status IN ('DIARY_ISSUED', 'INTERNSHIP_DETAILS_COMPLETE'))
            """.formatted(ACTIVE_ONBOARDING_DETAILS_COND);

        Long diaryIssuedCount = jdbc.queryForObject(diaryIssuedSql, Long.class, sessionId, sessionId);

        long totalStudents = toLong(studentCounts.get("total_students"));
        long profileComplete = toLong(studentCounts.get("profile_complete"));
        long profileIncomplete = toLong(studentCounts.get("profile_incomplete"));
        long internshipSecured = toLong(studentCounts.get("internship_secured"));
        long internshipNotSecured = toLong(studentCounts.get("internship_not_secured"));
        long diaryIssued = diaryIssuedCount != null ? diaryIssuedCount : 0L;

        return new DashboardSummaryResponse(
                new StudentOverview(totalStudents, profileComplete, profileIncomplete),
                new InternshipProgress(internshipSecured, internshipNotSecured, diaryIssued),
                enumBreakdown(analytics.sourceCounts(Role.STUDENT, sessionId), InternshipSource.values()),
                enumBreakdown(analytics.companyTypeCounts(Role.STUDENT, sessionId), CompanyType.values()),
                enumBreakdown(analytics.modeCounts(Role.STUDENT, sessionId), InternshipMode.values()),
                stipend(sessionId),
                fullTimeEmployment(sessionId),
                topCompanies(sessionId)
        );
    }

    @Transactional(readOnly = true)
    public CompensationStatsResponse compensationStats(Long sessionId) {
        String statsSql = """
            SELECT
                COALESCE(SUM(CASE WHEN id.stipend_per_month > 0 THEN id.stipend_per_month ELSE 0 END), 0) AS total_stipend,
                COALESCE(MAX(id.stipend_per_month), 0) AS highest_stipend,
                COALESCE(MIN(CASE WHEN id.stipend_per_month > 0 THEN id.stipend_per_month ELSE NULL END), 0) AS lowest_stipend,
                COUNT(DISTINCT CASE WHEN id.full_time_employment_offered = true THEN u.id ELSE NULL END) AS ppo_students_count,
                COUNT(CASE WHEN id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN 1 ELSE NULL END) AS ppo_offers_count,
                COALESCE(SUM(CASE WHEN id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE 0 END), 0) AS total_ppo_package,
                COALESCE(MAX(CASE WHEN id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS highest_ppo_package,
                COALESCE(MIN(CASE WHEN id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS lowest_ppo_package,
                COALESCE(AVG(CASE WHEN id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS avg_ppo_package,
                COUNT(DISTINCT CASE WHEN id.stipend_per_month > 0 THEN u.id ELSE NULL END) AS stipend_students_count,
                COUNT(CASE WHEN id.stipend_per_month > 0 THEN 1 ELSE NULL END) AS paid_internships_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
        """.formatted(ACTIVE_DETAILS_ONLY_COND);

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
        long ppoStudentsCount = toLong(row.get("ppo_students_count"));
        long ppoOffersCount = toLong(row.get("ppo_offers_count"));
        BigDecimal totalPpoPackage = toBigDecimal(row.get("total_ppo_package"));
        BigDecimal highestPpoPackage = toBigDecimal(row.get("highest_ppo_package"));
        BigDecimal lowestPpoPackage = toBigDecimal(row.get("lowest_ppo_package"));
        BigDecimal averagePpoPackage = toBigDecimal(row.get("avg_ppo_package")).setScale(2, RoundingMode.HALF_UP);
        if (ppoOffersCount == 0) {
            averagePpoPackage = BigDecimal.ZERO;
        }
        long stipendStudentsCount = toLong(row.get("stipend_students_count"));
        long paidInternshipsCount = toLong(row.get("paid_internships_count"));

        Map<String, List<CompensationStatsResponse.ChartSlice>> distributions =
                buildChartDistributions(sessionId, totalStipend, totalPpoPackage, averagePpoPackage);

        return new CompensationStatsResponse(
                totalStipend,
                highestStipend,
                lowestStipend,
                ppoStudentsCount,
                ppoOffersCount,
                totalPpoPackage,
                highestPpoPackage,
                lowestPpoPackage,
                averagePpoPackage,
                stipendStudentsCount,
                paidInternshipsCount,
                totalStudentsInSession,
                distributions
        );
    }

    @Transactional(readOnly = true)
    public List<CompensationStudentResponse> compensationStudents(Long sessionId, String metric) {
        String cleanMetric = metric != null ? metric.trim().toUpperCase(Locale.ROOT) : "TOTAL_STIPEND";
        boolean uniquePpoStudents = "PPO_STUDENTS".equals(cleanMetric) || "PPOSTUDENTS".equals(cleanMetric);

        String joinClause = uniquePpoStudents
                ? """
                  JOIN internship_onboarding io ON io.id = (
                      SELECT io2.id
                      FROM internship_details id2
                      JOIN internship_onboarding io2 ON io2.id = id2.onboarding_id
                      WHERE io2.student_user_id = u.id
                        AND id2.deleted_at IS NULL
                        AND (id2.lifecycle_status IS NULL OR id2.lifecycle_status <> 'TERMINATED_EARLY')
                        AND id2.full_time_employment_offered = true
                      ORDER BY id2.ppo_package DESC NULLS LAST, io2.internship_number ASC
                      LIMIT 1
                  )
                  JOIN internship_details id ON id.onboarding_id = io.id
                  """
                : """
                  JOIN internship_onboarding io ON io.student_user_id = u.id
                  JOIN internship_details id ON id.onboarding_id = io.id
                  """;

        String baseSql = """
            SELECT
                u.id AS student_id,
                COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                COALESCE(sp.uid, sp.roll_number, '—') AS uid,
                COALESCE(id.company_name, '—') AS company_name,
                io.internship_number,
                COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                id.stipend_per_month AS stipend_amount,
                CASE
                    WHEN id.full_time_employment_offered = true THEN 'OFFERED'
                    WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                    ELSE 'PENDING'
                END AS ppo_status,
                id.ppo_package AS offered_package
            FROM users u
            %s
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
            LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
        """.formatted(joinClause, ACTIVE_DETAILS_ONLY_COND);

        String whereAndOrder = switch (cleanMetric) {
            case "TOTAL_STIPEND", "TOTALSTIPEND" -> " AND id.stipend_per_month IS NOT NULL AND id.stipend_per_month > 0 ORDER BY id.stipend_per_month DESC, u.id ASC, io.internship_number ASC";
            case "HIGHEST_STIPEND", "HIGHESTSTIPEND" -> " AND id.stipend_per_month IS NOT NULL ORDER BY id.stipend_per_month DESC, u.id ASC, io.internship_number ASC";
            case "LOWEST_STIPEND", "LOWESTSTIPEND" -> " AND id.stipend_per_month IS NOT NULL AND id.stipend_per_month > 0 ORDER BY id.stipend_per_month ASC, u.id ASC, io.internship_number ASC";
            case "PPO_STUDENTS", "PPOSTUDENTS" -> " ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC, u.id ASC";
            case "TOTAL_PPO_PACKAGE", "TOTALPPOPACKAGE", "HIGHEST_PPO_PACKAGE", "HIGHESTPPOPACKAGE", "AVERAGE_PPO_PACKAGE", "AVERAGEPPOPACKAGE" ->
                    " AND id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 ORDER BY id.ppo_package DESC, id.company_name ASC, u.id ASC";
            case "LOWEST_PPO_PACKAGE", "LOWESTPPOPACKAGE" ->
                    " AND id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0 ORDER BY id.ppo_package ASC, id.company_name ASC, u.id ASC";
            default -> " ORDER BY u.id ASC, io.internship_number ASC";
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
        String cleanCategory = category != null ? category.trim().toUpperCase(Locale.ROOT) : "TOTAL";
        List<Object> params = new ArrayList<>();
        params.add(sessionId);
        params.add(sessionId);

        boolean isStudentLevel = cleanCategory.equals("TOTAL")
                || cleanCategory.equals("STUDENTS_TOTAL")
                || cleanCategory.equals("PROFILE_COMPLETE")
                || cleanCategory.equals("PROFILE_INCOMPLETE")
                || cleanCategory.equals("SECURED")
                || cleanCategory.equals("NOT_SECURED")
                || cleanCategory.equals("INTERNSHIP_NOT_SECURED");

        boolean isUniquePpoStudents = cleanCategory.equals("PPO_STUDENTS") || cleanCategory.equals("PPOSTUDENTS");
        boolean isUniqueCompanyStudents = cleanCategory.startsWith("COMPANY_")
                && !cleanCategory.equals("COMPANY_IT")
                && !cleanCategory.equals("COMPANY_MANUFACTURING")
                && !cleanCategory.equals("COMPANY_CORE")
                && !cleanCategory.equals("COMPANY_OTHER");

        String sql;
        if (isStudentLevel) {
            String filterCondition = switch (cleanCategory) {
                case "PROFILE_COMPLETE" -> " AND " + PROFILE_COMPLETE_SQL;
                case "PROFILE_INCOMPLETE" -> " AND NOT " + PROFILE_COMPLETE_SQL;
                case "SECURED" -> " AND " + SECURED_EXISTS_SQL;
                case "NOT_SECURED", "INTERNSHIP_NOT_SECURED" -> " AND NOT " + SECURED_EXISTS_SQL;
                default -> "";
            };

            sql = """
                SELECT
                    u.id AS student_id,
                    COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                    COALESCE(NULLIF(TRIM(sp.uid), ''), NULLIF(TRIM(sp.roll_number), ''), '—') AS uid,
                    COALESCE(NULLIF(TRIM(sp.branch), ''), '—') AS branch,
                    sp.semester,
                    u.email,
                    COALESCE(NULLIF(TRIM(id.company_name), ''), '—') AS company_name,
                    io.internship_number,
                    COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                    COALESCE(io.workflow_status, 'NOT_SECURED') AS workflow_status,
                    io.source AS internship_source,
                    id.company_type,
                    id.internship_mode,
                    id.stipend_per_month AS stipend_amount,
                    id.full_time_employment_offered,
                    CASE
                        WHEN id.full_time_employment_offered = true THEN 'OFFERED'
                        WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                        ELSE 'PENDING'
                    END AS ppo_status,
                    id.ppo_package AS offered_package,
                    CASE
                        WHEN NOT %s THEN 'Profile Incomplete'
                        WHEN NOT %s THEN 'Internship Not Secured'
                        ELSE 'On Track'
                    END AS issue_or_attention
                FROM users u
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                LEFT JOIN internship_onboarding io ON io.id = (
                    SELECT io_pick.id
                    FROM internship_onboarding io_pick
                    LEFT JOIN internship_details id_pick ON id_pick.onboarding_id = io_pick.id
                    WHERE io_pick.student_user_id = u.id
                      AND io_pick.workflow_status <> 'NOT_SECURED'
                      AND (id_pick.id IS NULL OR (id_pick.deleted_at IS NULL AND (id_pick.lifecycle_status IS NULL OR id_pick.lifecycle_status <> 'TERMINATED_EARLY')))
                    ORDER BY io_pick.internship_number ASC
                    LIMIT 1
                )
                LEFT JOIN internship_details id ON id.onboarding_id = io.id AND %s
                LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
                LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
            """.formatted(PROFILE_COMPLETE_SQL, SECURED_EXISTS_SQL, ACTIVE_DETAILS_ONLY_COND)
                    + filterCondition + " ORDER BY u.id ASC";
        } else if (isUniquePpoStudents) {
            sql = """
                SELECT
                    u.id AS student_id,
                    COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                    COALESCE(NULLIF(TRIM(sp.uid), ''), NULLIF(TRIM(sp.roll_number), ''), '—') AS uid,
                    COALESCE(NULLIF(TRIM(sp.branch), ''), '—') AS branch,
                    sp.semester,
                    u.email,
                    COALESCE(NULLIF(TRIM(id.company_name), ''), '—') AS company_name,
                    io.internship_number,
                    COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                    io.workflow_status,
                    io.source AS internship_source,
                    id.company_type,
                    id.internship_mode,
                    id.stipend_per_month AS stipend_amount,
                    id.full_time_employment_offered,
                    'OFFERED' AS ppo_status,
                    id.ppo_package AS offered_package,
                    'On Track' AS issue_or_attention
                FROM users u
                JOIN internship_onboarding io ON io.id = (
                    SELECT io2.id
                    FROM internship_details id2
                    JOIN internship_onboarding io2 ON io2.id = id2.onboarding_id
                    WHERE io2.student_user_id = u.id
                      AND id2.deleted_at IS NULL
                      AND (id2.lifecycle_status IS NULL OR id2.lifecycle_status <> 'TERMINATED_EARLY')
                      AND id2.full_time_employment_offered = true
                    ORDER BY id2.ppo_package DESC NULLS LAST, io2.internship_number ASC
                    LIMIT 1
                )
                JOIN internship_details id ON id.onboarding_id = io.id
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
                LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
                ORDER BY id.ppo_package DESC NULLS LAST, id.company_name ASC, u.id ASC
            """;
        } else if (isUniqueCompanyStudents) {
            String rawCompany = category != null ? category.trim().substring("COMPANY_".length()).trim() : "";
            params.add(rawCompany);
            sql = """
                SELECT
                    u.id AS student_id,
                    COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                    COALESCE(NULLIF(TRIM(sp.uid), ''), NULLIF(TRIM(sp.roll_number), ''), '—') AS uid,
                    COALESCE(NULLIF(TRIM(sp.branch), ''), '—') AS branch,
                    sp.semester,
                    u.email,
                    COALESCE(NULLIF(TRIM(id.company_name), ''), '—') AS company_name,
                    io.internship_number,
                    COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                    io.workflow_status,
                    io.source AS internship_source,
                    id.company_type,
                    id.internship_mode,
                    id.stipend_per_month AS stipend_amount,
                    id.full_time_employment_offered,
                    CASE
                        WHEN id.full_time_employment_offered = true THEN 'OFFERED'
                        WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                        ELSE 'PENDING'
                    END AS ppo_status,
                    id.ppo_package AS offered_package,
                    'On Track' AS issue_or_attention
                FROM users u
                JOIN internship_onboarding io ON io.id = (
                    SELECT io2.id
                    FROM internship_details id2
                    JOIN internship_onboarding io2 ON io2.id = id2.onboarding_id
                    WHERE io2.student_user_id = u.id
                      AND id2.deleted_at IS NULL
                      AND (id2.lifecycle_status IS NULL OR id2.lifecycle_status <> 'TERMINATED_EARLY')
                      AND LOWER(TRIM(id2.company_name)) = LOWER(?)
                    ORDER BY io2.internship_number ASC
                    LIMIT 1
                )
                JOIN internship_details id ON id.onboarding_id = io.id
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
                LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
                ORDER BY u.id ASC
            """;
            // Reorder params so the scalar subquery's ? comes before outer ? IS NULL OR u.academic_session_id = ?
            params.clear();
            params.add(rawCompany);
            params.add(sessionId);
            params.add(sessionId);
        } else {
            String filterCondition;
            String orderBy = " ORDER BY u.id ASC, io.internship_number ASC";

            switch (cleanCategory) {
                case "DIARY_ISSUED" -> filterCondition = " AND (io.diary_issued = true OR io.workflow_status IN ('DIARY_ISSUED', 'INTERNSHIP_DETAILS_COMPLETE'))";
                case "SOURCE_DEPARTMENT", "DEPARTMENT" -> filterCondition = " AND io.source = 'DEPARTMENT'";
                case "SOURCE_CDC", "CDC" -> filterCondition = " AND io.source = 'CDC'";
                case "SOURCE_SELF", "SELF" -> filterCondition = " AND io.source = 'SELF'";
                case "COMPANY_IT", "IT" -> filterCondition = " AND id.id IS NOT NULL AND id.company_type = 'IT'";
                case "COMPANY_MANUFACTURING", "MANUFACTURING" -> filterCondition = " AND id.id IS NOT NULL AND id.company_type = 'MANUFACTURING'";
                case "COMPANY_CORE", "CORE" -> filterCondition = " AND id.id IS NOT NULL AND id.company_type = 'CORE'";
                case "COMPANY_OTHER", "OTHER" -> filterCondition = " AND id.id IS NOT NULL AND id.company_type = 'OTHER'";
                case "MODE_OFFICE_REPORTING", "OFFICE_REPORTING" -> filterCondition = " AND id.id IS NOT NULL AND id.internship_mode = 'OFFICE_REPORTING'";
                case "MODE_HYBRID", "HYBRID" -> filterCondition = " AND id.id IS NOT NULL AND id.internship_mode = 'HYBRID'";
                case "MODE_ONLINE", "ONLINE" -> filterCondition = " AND id.id IS NOT NULL AND id.internship_mode = 'ONLINE'";
                case "MODE_COLLEGE_REPORTING", "COLLEGE_REPORTING" -> filterCondition = " AND id.id IS NOT NULL AND id.internship_mode = 'COLLEGE_REPORTING'";
                case "TOTAL_INTERNSHIPS" -> filterCondition = "";
                case "PAID" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.stipend_per_month > 0";
                    orderBy = " ORDER BY id.stipend_per_month DESC, u.id ASC, io.internship_number ASC";
                }
                case "UNPAID" -> filterCondition = " AND id.id IS NOT NULL AND id.stipend_per_month = 0";
                case "FTE_YES" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.full_time_employment_offered = true";
                    orderBy = " ORDER BY id.ppo_package DESC NULLS LAST, u.id ASC, io.internship_number ASC";
                }
                case "FTE_NO" -> filterCondition = " AND id.id IS NOT NULL AND id.full_time_employment_offered = false";
                case "TOTAL_STIPEND", "TOTALSTIPEND" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.stipend_per_month IS NOT NULL AND id.stipend_per_month > 0";
                    orderBy = " ORDER BY id.stipend_per_month DESC, u.id ASC, io.internship_number ASC";
                }
                case "HIGHEST_STIPEND", "HIGHESTSTIPEND" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.stipend_per_month IS NOT NULL";
                    orderBy = " ORDER BY id.stipend_per_month DESC, u.id ASC, io.internship_number ASC";
                }
                case "LOWEST_STIPEND", "LOWESTSTIPEND" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.stipend_per_month IS NOT NULL AND id.stipend_per_month > 0";
                    orderBy = " ORDER BY id.stipend_per_month ASC, u.id ASC, io.internship_number ASC";
                }
                case "TOTAL_PPO_PACKAGE", "TOTALPPOPACKAGE", "HIGHEST_PPO_PACKAGE", "HIGHESTPPOPACKAGE", "AVERAGE_PPO_PACKAGE", "AVERAGEPPOPACKAGE" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0";
                    orderBy = " ORDER BY id.ppo_package DESC, id.company_name ASC, u.id ASC";
                }
                case "LOWEST_PPO_PACKAGE", "LOWESTPPOPACKAGE" -> {
                    filterCondition = " AND id.id IS NOT NULL AND id.full_time_employment_offered = true AND id.ppo_package IS NOT NULL AND id.ppo_package > 0";
                    orderBy = " ORDER BY id.ppo_package ASC, id.company_name ASC, u.id ASC";
                }
                default -> filterCondition = "";
            }

            sql = """
                SELECT
                    u.id AS student_id,
                    COALESCE(NULLIF(TRIM(sp.student_name), ''), u.email, 'Student #' || u.id) AS student_name,
                    COALESCE(NULLIF(TRIM(sp.uid), ''), NULLIF(TRIM(sp.roll_number), ''), '—') AS uid,
                    COALESCE(NULLIF(TRIM(sp.branch), ''), '—') AS branch,
                    sp.semester,
                    u.email,
                    COALESCE(NULLIF(TRIM(id.company_name), ''), '—') AS company_name,
                    io.internship_number,
                    COALESCE(mp.name, NULLIF(TRIM(sp.faculty_mentor_name), ''), 'Not assigned') AS faculty_mentor,
                    io.workflow_status,
                    io.source AS internship_source,
                    id.company_type,
                    id.internship_mode,
                    id.stipend_per_month AS stipend_amount,
                    id.full_time_employment_offered,
                    CASE
                        WHEN id.full_time_employment_offered = true THEN 'OFFERED'
                        WHEN id.full_time_employment_offered = false THEN 'NOT_OFFERED'
                        ELSE 'PENDING'
                    END AS ppo_status,
                    id.ppo_package AS offered_package,
                    CASE
                        WHEN NOT %s THEN 'Profile Incomplete'
                        WHEN id.id IS NULL THEN 'Internship Details Pending'
                        ELSE 'On Track'
                    END AS issue_or_attention
                FROM users u
                JOIN internship_onboarding io ON io.student_user_id = u.id
                LEFT JOIN internship_details id ON id.onboarding_id = io.id
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                LEFT JOIN mentor_student_assignments msa ON msa.student_user_id = u.id AND msa.active = true
                LEFT JOIN mentor_profiles mp ON mp.user_id = msa.mentor_user_id
                WHERE u.role = 'STUDENT' AND u.active = true
                  AND (? IS NULL OR u.academic_session_id = ?)
                  AND %s
            """.formatted(PROFILE_COMPLETE_SQL, ACTIVE_ONBOARDING_DETAILS_COND)
                    + filterCondition + orderBy;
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
        CompensationStatsResponse compStats = compensationStats(sessionId);
        Map<String, List<CompensationStatsResponse.ChartSlice>> map = new LinkedHashMap<>(compStats.chartDistributions());

        String[] colors = {"#3b82f6", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#06b6d4", "#64748b", "#0ea5e9", "#84cc16", "#f97316"};

        // 1. Total Students: Profile Complete vs Incomplete
        String profileStatusSql = """
            SELECT
                CASE WHEN %s THEN 'Profile Complete' ELSE 'Profile Incomplete' END AS status,
                COUNT(u.id) AS cnt
            FROM users u
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY 1
        """.formatted(PROFILE_COMPLETE_SQL);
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

        // 2. Internship Secured vs Not Secured (unique students)
        String securedStatusSql = """
            SELECT
                CASE WHEN %s THEN 'Internship Secured' ELSE 'Not Secured' END AS status,
                COUNT(u.id) AS cnt
            FROM users u
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
            GROUP BY 1
        """.formatted(SECURED_EXISTS_SQL);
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

        // 3. Diary Issued vs Not Issued (individual internships)
        String diarySql = """
            SELECT
                CASE WHEN (io.diary_issued = true OR io.workflow_status IN ('DIARY_ISSUED', 'INTERNSHIP_DETAILS_COMPLETE'))
                     THEN 'Diary Issued' ELSE 'Diary Pending' END AS status,
                COUNT(io.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            LEFT JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
            GROUP BY 1
        """.formatted(ACTIVE_ONBOARDING_DETAILS_COND);
        List<Map<String, Object>> diaryRows = jdbc.queryForList(diarySql, sessionId, sessionId);
        long totalDiaryBase = diaryRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double diaryDenom = totalDiaryBase > 0 ? (double) totalDiaryBase : 1.0;
        List<CompensationStatsResponse.ChartSlice> diarySlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : diaryRows) {
            String label = (String) r.get("status");
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / diaryDenom) * 100.0;
            diarySlices.add(new CompensationStatsResponse.ChartSlice(
                    "diary-" + cIdx,
                    label,
                    BigDecimal.valueOf(cnt),
                    cnt,
                    round(pct, 1),
                    label.equals("Diary Issued") ? "#10b981" : "#f59e0b",
                    cnt + " internship(s)",
                    cnt + " internship(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("DIARY_ISSUED", diarySlices);

        // 4. Sources: DEPARTMENT, CDC, SELF (individual internship records)
        String sourceSql = """
            SELECT
                io.source AS src,
                COUNT(io.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            LEFT JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND io.source IS NOT NULL
            GROUP BY io.source
            ORDER BY cnt DESC
        """.formatted(ACTIVE_ONBOARDING_DETAILS_COND);
        List<Map<String, Object>> srcRows = jdbc.queryForList(sourceSql, sessionId, sessionId);
        long totalSrc = srcRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double srcDenom = totalSrc > 0 ? (double) totalSrc : 1.0;
        List<CompensationStatsResponse.ChartSlice> srcSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : srcRows) {
            String rawSrc = (String) r.get("src");
            String label = enumLabel(InternshipSource.class, rawSrc);
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / srcDenom) * 100.0;
            srcSlices.add(new CompensationStatsResponse.ChartSlice(
                    "src-" + cIdx,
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
        map.put("INTERNSHIP_SOURCE", srcSlices);
        map.put("SOURCE_DEPARTMENT", srcSlices);
        map.put("SOURCE_CDC", srcSlices);
        map.put("SOURCE_SELF", srcSlices);
        map.put("DEPARTMENT", srcSlices);
        map.put("CDC", srcSlices);
        map.put("SELF", srcSlices);

        // 5. Company Types: IT, MANUFACTURING, CORE, OTHER (individual internship records)
        String ctypeSql = """
            SELECT
                id.company_type AS ctype,
                COUNT(id.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.company_type IS NOT NULL
            GROUP BY id.company_type
            ORDER BY cnt DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<Map<String, Object>> ctypeRows = jdbc.queryForList(ctypeSql, sessionId, sessionId);
        long totalCtype = ctypeRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double ctypeDenom = totalCtype > 0 ? (double) totalCtype : 1.0;
        List<CompensationStatsResponse.ChartSlice> ctypeSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : ctypeRows) {
            String rawCt = (String) r.get("ctype");
            String label = enumLabel(CompanyType.class, rawCt);
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / ctypeDenom) * 100.0;
            ctypeSlices.add(new CompensationStatsResponse.ChartSlice(
                    "ctype-" + cIdx,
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
        map.put("COMPANY_TYPE", ctypeSlices);
        map.put("COMPANY_IT", ctypeSlices);
        map.put("COMPANY_MANUFACTURING", ctypeSlices);
        map.put("COMPANY_CORE", ctypeSlices);
        map.put("COMPANY_OTHER", ctypeSlices);
        map.put("IT", ctypeSlices);
        map.put("MANUFACTURING", ctypeSlices);
        map.put("CORE", ctypeSlices);
        map.put("OTHER", ctypeSlices);

        // 6. Internship Modes: OFFICE_REPORTING, HYBRID, ONLINE, COLLEGE_REPORTING (individual internship records)
        String modeSql = """
            SELECT
                id.internship_mode AS mode,
                COUNT(id.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.internship_mode IS NOT NULL
            GROUP BY id.internship_mode
            ORDER BY cnt DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<Map<String, Object>> modeRows = jdbc.queryForList(modeSql, sessionId, sessionId);
        long totalMode = modeRows.stream().mapToLong(r -> ((Number) r.get("cnt")).longValue()).sum();
        double modeDenom = totalMode > 0 ? (double) totalMode : 1.0;
        List<CompensationStatsResponse.ChartSlice> modeSlices = new ArrayList<>();
        cIdx = 0;
        for (Map<String, Object> r : modeRows) {
            String rawM = (String) r.get("mode");
            String label = enumLabel(InternshipMode.class, rawM);
            long cnt = ((Number) r.get("cnt")).longValue();
            double pct = (cnt / modeDenom) * 100.0;
            modeSlices.add(new CompensationStatsResponse.ChartSlice(
                    "mode-" + cIdx,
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
        map.put("INTERNSHIP_MODE", modeSlices);
        map.put("MODE_OFFICE_REPORTING", modeSlices);
        map.put("MODE_HYBRID", modeSlices);
        map.put("MODE_ONLINE", modeSlices);
        map.put("MODE_COLLEGE_REPORTING", modeSlices);
        map.put("OFFICE_REPORTING", modeSlices);
        map.put("HYBRID", modeSlices);
        map.put("ONLINE", modeSlices);
        map.put("COLLEGE_REPORTING", modeSlices);

        // 7. Outcomes: Paid vs Unpaid vs Not Specified (individual secured internship records)
        String paidUnpaidSql = """
            SELECT
                CASE WHEN id.id IS NOT NULL AND id.stipend_per_month > 0 THEN 'Paid Internships'
                     WHEN id.id IS NOT NULL AND id.stipend_per_month = 0 THEN 'Unpaid Internships'
                     ELSE 'Stipend Not Specified' END AS status,
                COUNT(io.id) AS cnt,
                COALESCE(SUM(id.stipend_per_month), 0) AS total_val
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            LEFT JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
            GROUP BY 1
        """.formatted(ACTIVE_ONBOARDING_DETAILS_COND);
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
            String color = label.equals("Paid Internships") ? "#10b981" : label.equals("Unpaid Internships") ? "#64748b" : "#f59e0b";
            outcomePaidSlices.add(new CompensationStatsResponse.ChartSlice(
                    "outcome-stipend-" + cIdx,
                    label,
                    sum,
                    cnt,
                    round(pct, 1),
                    color,
                    cnt + " internship(s)",
                    cnt + " internship(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("TOTAL_INTERNSHIPS", outcomePaidSlices);
        map.put("PAID", outcomePaidSlices);
        map.put("UNPAID", outcomePaidSlices);

        // 8. Outcomes: Full-Time Opportunity (Yes vs No vs Not Specified, individual internship records)
        String fteSql = """
            SELECT
                CASE WHEN id.id IS NOT NULL AND id.full_time_employment_offered = true THEN 'FTE Offered (Yes)'
                     WHEN id.id IS NOT NULL AND id.full_time_employment_offered = false THEN 'FTE Not Offered (No)'
                     ELSE 'FTE Not Specified' END AS status,
                COUNT(io.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            LEFT JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
            GROUP BY 1
        """.formatted(ACTIVE_ONBOARDING_DETAILS_COND);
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
                    cnt + " internship(s)",
                    cnt + " internship(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("FTE_YES", fteSlices);
        map.put("FTE_NO", fteSlices);

        // 9. Companies by Student Count: ALL companies, case-insensitive, counting UNIQUE students (no LIMIT)
        String topCompSql = """
            SELECT
                MIN(TRIM(id.company_name)) AS company,
                COUNT(DISTINCT u.id) AS cnt
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.company_name IS NOT NULL AND TRIM(id.company_name) <> ''
            GROUP BY UPPER(TRIM(id.company_name))
            ORDER BY cnt DESC, MIN(TRIM(id.company_name)) ASC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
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
                    comp + ": " + cnt + " unique student(s) (" + round(pct, 1) + "%)"
            ));
            cIdx++;
        }
        map.put("TOP_COMPANIES", topCompSlices);

        return map;
    }

    private Map<String, List<CompensationStatsResponse.ChartSlice>> buildChartDistributions(
            Long sessionId, BigDecimal totalStipend, BigDecimal totalPpoPackage, BigDecimal avgPpoPackage) {
        Map<String, List<CompensationStatsResponse.ChartSlice>> map = new LinkedHashMap<>();
        String[] colors = {"#3b82f6", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#06b6d4"};

        // 1. Total Stipend: Distribution by monthly stipend tier across individual paid internships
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
              AND %s
              AND id.stipend_per_month IS NOT NULL AND id.stipend_per_month > 0
            GROUP BY 1
            ORDER BY tier_sum DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<CompensationStatsResponse.ChartSlice> totalStipendSlices = new ArrayList<>();
        double totalStipendDouble = totalStipend != null && totalStipend.doubleValue() > 0 ? totalStipend.doubleValue() : 1.0;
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
                    count + " internship(s) · ₹" + formatIndianNumber(sum) + "/mo (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("totalStipend", totalStipendSlices);

        // 2 & 3. Highest & Lowest Stipend bands across paid internships
        String payingBandsSql = """
            SELECT
                CASE
                    WHEN id.stipend_per_month > 100000 THEN 'Elite Tier (> ₹1L/mo)'
                    WHEN id.stipend_per_month >= 50000 THEN 'High Tier (₹50k - ₹1L/mo)'
                    WHEN id.stipend_per_month >= 10000 THEN 'Mid Tier (₹10k - ₹50k/mo)'
                    ELSE 'Base Tier (< ₹10k/mo)'
                END AS band,
                MAX(id.stipend_per_month) AS max_stipend,
                MIN(id.stipend_per_month) AS min_stipend,
                COUNT(id.id) AS band_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.stipend_per_month IS NOT NULL AND id.stipend_per_month > 0
            GROUP BY 1
            ORDER BY max_stipend DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<CompensationStatsResponse.ChartSlice> highestStipendSlices = new ArrayList<>();
        List<CompensationStatsResponse.ChartSlice> lowestStipendSlices = new ArrayList<>();
        List<Map<String, Object>> bands = jdbc.queryForList(payingBandsSql, sessionId, sessionId);
        long totalPaying = bands.stream().mapToLong(b -> ((Number) b.get("band_count")).longValue()).sum();
        double denom = totalPaying > 0 ? (double) totalPaying : 1.0;
        colorIdx = 0;
        for (Map<String, Object> bandRow : bands) {
            String label = (String) bandRow.get("band");
            BigDecimal max = toBigDecimal(bandRow.get("max_stipend"));
            BigDecimal min = toBigDecimal(bandRow.get("min_stipend"));
            long count = ((Number) bandRow.get("band_count")).longValue();
            double pct = (count / denom) * 100.0;
            String color = colors[colorIdx % colors.length];
            highestStipendSlices.add(new CompensationStatsResponse.ChartSlice(
                    "highest-stipend-" + colorIdx,
                    label,
                    max,
                    count,
                    round(pct, 1),
                    color,
                    "Peak ₹" + formatIndianNumber(max) + "/mo",
                    count + " internship(s) · Peak: ₹" + formatIndianNumber(max) + "/mo (" + round(pct, 1) + "%)"
            ));
            lowestStipendSlices.add(new CompensationStatsResponse.ChartSlice(
                    "lowest-stipend-" + colorIdx,
                    label,
                    min,
                    count,
                    round(pct, 1),
                    color,
                    "Min ₹" + formatIndianNumber(min) + "/mo",
                    count + " internship(s) · Min: ₹" + formatIndianNumber(min) + "/mo (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("highestStipend", highestStipendSlices);
        map.put("lowestStipend", lowestStipendSlices);

        // 4. Students with PPO: Unique students by company (case-insensitive)
        String ppoCompanySql = """
            SELECT
                MIN(TRIM(id.company_name)) AS company,
                COUNT(DISTINCT u.id) AS student_count,
                COALESCE(AVG(CASE WHEN id.ppo_package IS NOT NULL AND id.ppo_package > 0 THEN id.ppo_package ELSE NULL END), 0) AS avg_pkg
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.full_time_employment_offered = true
            GROUP BY UPPER(TRIM(COALESCE(id.company_name, 'Unknown')))
            ORDER BY student_count DESC, avg_pkg DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<CompensationStatsResponse.ChartSlice> ppoCompanySlices = new ArrayList<>();
        List<Map<String, Object>> ppoCompanies = jdbc.queryForList(ppoCompanySql, sessionId, sessionId);
        long totalPpoStudents = ppoCompanies.stream().mapToLong(c -> ((Number) c.get("student_count")).longValue()).sum();
        double ppoDenom = totalPpoStudents > 0 ? (double) totalPpoStudents : 1.0;
        colorIdx = 0;
        for (Map<String, Object> cRow : ppoCompanies) {
            String company = (String) cRow.get("company");
            if (company == null || company.isBlank()) company = "Unknown";
            long count = ((Number) cRow.get("student_count")).longValue();
            BigDecimal avgPkg = toBigDecimal(cRow.get("avg_pkg"));
            double pct = (count / ppoDenom) * 100.0;
            ppoCompanySlices.add(new CompensationStatsResponse.ChartSlice(
                    "ppo-comp-" + colorIdx,
                    company,
                    BigDecimal.valueOf(count),
                    count,
                    round(pct, 1),
                    colors[colorIdx % colors.length],
                    count + " student(s)",
                    count + " unique student(s)" + (avgPkg.compareTo(BigDecimal.ZERO) > 0 ? " · Avg: ₹" + formatIndianNumber(avgPkg) : "") + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("ppoStudents", ppoCompanySlices);

        // 5. Total PPO Package: Cumulative confirmed PPO package value by company
        String ppoValueCompanySql = """
            SELECT
                MIN(TRIM(id.company_name)) AS company,
                SUM(id.ppo_package) AS total_pkg,
                COUNT(id.id) AS offer_count
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.full_time_employment_offered = true
              AND id.ppo_package IS NOT NULL AND id.ppo_package > 0
            GROUP BY UPPER(TRIM(COALESCE(id.company_name, 'Unknown')))
            ORDER BY total_pkg DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<CompensationStatsResponse.ChartSlice> totalPpoSlices = new ArrayList<>();
        List<Map<String, Object>> ppoValueCompanies = jdbc.queryForList(ppoValueCompanySql, sessionId, sessionId);
        double totalPpoDouble = totalPpoPackage != null && totalPpoPackage.doubleValue() > 0 ? totalPpoPackage.doubleValue() : 1.0;
        colorIdx = 0;
        for (Map<String, Object> cRow : ppoValueCompanies) {
            String company = (String) cRow.get("company");
            if (company == null || company.isBlank()) company = "Unknown";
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
                    company + ": " + count + " offer(s) · ₹" + formatIndianNumber(sumPkg) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("totalPpoPackage", totalPpoSlices);

        // 6 & 7. Highest & Lowest PPO Package tier breakdown
        String pkgTierSql = """
            SELECT
                CASE
                    WHEN id.ppo_package >= 2000000 THEN 'Tier 1 (≥ ₹20 LPA)'
                    WHEN id.ppo_package >= 1500000 THEN 'Tier 2 (₹15 - ₹20 LPA)'
                    WHEN id.ppo_package >= 1000000 THEN 'Tier 3 (₹10 - ₹15 LPA)'
                    ELSE 'Tier 4 (< ₹10 LPA)'
                END AS tier,
                COUNT(id.id) AS tier_count,
                MAX(id.ppo_package) AS max_pkg,
                MIN(id.ppo_package) AS min_pkg
            FROM users u
            JOIN internship_onboarding io ON io.student_user_id = u.id
            JOIN internship_details id ON id.onboarding_id = io.id
            WHERE u.role = 'STUDENT' AND u.active = true
              AND (? IS NULL OR u.academic_session_id = ?)
              AND %s
              AND id.full_time_employment_offered = true
              AND id.ppo_package IS NOT NULL AND id.ppo_package > 0
            GROUP BY 1
            ORDER BY max_pkg DESC
        """.formatted(ACTIVE_DETAILS_ONLY_COND);
        List<CompensationStatsResponse.ChartSlice> highestPpoSlices = new ArrayList<>();
        List<CompensationStatsResponse.ChartSlice> lowestPpoSlices = new ArrayList<>();
        List<Map<String, Object>> pkgTiers = jdbc.queryForList(pkgTierSql, sessionId, sessionId);
        long totalPpoOffers = pkgTiers.stream().mapToLong(t -> ((Number) t.get("tier_count")).longValue()).sum();
        double ppoOffersDenom = totalPpoOffers > 0 ? (double) totalPpoOffers : 1.0;
        colorIdx = 0;
        for (Map<String, Object> tRow : pkgTiers) {
            String tier = (String) tRow.get("tier");
            long count = ((Number) tRow.get("tier_count")).longValue();
            BigDecimal maxPkg = toBigDecimal(tRow.get("max_pkg"));
            BigDecimal minPkg = toBigDecimal(tRow.get("min_pkg"));
            double pct = (count / ppoOffersDenom) * 100.0;
            String color = colors[colorIdx % colors.length];
            highestPpoSlices.add(new CompensationStatsResponse.ChartSlice(
                    "high-ppo-" + colorIdx,
                    tier,
                    maxPkg,
                    count,
                    round(pct, 1),
                    color,
                    "Peak ₹" + formatIndianNumber(maxPkg),
                    count + " offer(s) · Peak: ₹" + formatIndianNumber(maxPkg) + " (" + round(pct, 1) + "%)"
            ));
            lowestPpoSlices.add(new CompensationStatsResponse.ChartSlice(
                    "low-ppo-" + colorIdx,
                    tier,
                    minPkg,
                    count,
                    round(pct, 1),
                    color,
                    "Min ₹" + formatIndianNumber(minPkg),
                    count + " offer(s) · Min: ₹" + formatIndianNumber(minPkg) + " (" + round(pct, 1) + "%)"
            ));
            colorIdx++;
        }
        map.put("highestPpoPackage", highestPpoSlices);
        map.put("lowestPpoPackage", lowestPpoSlices);

        // 8. Average PPO Package: Above vs Below Average across individual valid PPO offers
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
                  AND %s
                  AND id.full_time_employment_offered = true
                  AND id.ppo_package IS NOT NULL AND id.ppo_package > 0
                GROUP BY 1
                ORDER BY comp_avg DESC
            """.formatted(ACTIVE_DETAILS_ONLY_COND);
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
                        comp.startsWith("Above") ? "#10b981" : "#f59e0b",
                        "Avg ₹" + formatIndianNumber(compAvg),
                        count + " offer(s) · Avg: ₹" + formatIndianNumber(compAvg) + " (" + round(pct, 1) + "%)"
                ));
                colorIdx++;
            }
        }
        map.put("averagePpoPackage", avgPpoSlices);

        return map;
    }

    private Stipend stipend(Long sessionId) {
        StipendProjection projection = analytics.stipend(Role.STUDENT, sessionId);
        if (projection == null) {
            return new Stipend(0L, 0L, 0L, null);
        }
        return new Stipend(zero(projection.getTotal()), zero(projection.getPaid()), zero(projection.getUnpaid()), projection.getAveragePaidMonthlyStipend());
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
                .map(row -> new TopCompany(row.getCompanyName(), zero(row.getStudentCount())))
                .toList();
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

    private static <E extends Enum<E>> String enumLabel(Class<E> enumType, String raw) {
        if (raw == null || raw.isBlank()) return "Not Specified";
        try {
            return label(Enum.valueOf(enumType, raw));
        } catch (IllegalArgumentException e) {
            return raw.replace("_", " ");
        }
    }

    private static long zero(Long value) {
        return value == null ? 0L : value;
    }

    private static long toLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number num) return BigDecimal.valueOf(num.doubleValue());
        try {
            return new BigDecimal(value.toString());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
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
}
