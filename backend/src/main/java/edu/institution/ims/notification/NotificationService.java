package edu.institution.ims.notification;

import edu.institution.ims.monthlyprogress.MonthlyProgressReport;
import edu.institution.ims.attendance.InternshipLocation;
import edu.institution.ims.opportunity.Opportunity;
import edu.institution.ims.opportunity.OpportunityStatus;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.User;
import edu.institution.ims.user.Role;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.server.ResponseStatusException;
import java.sql.Timestamp;
import java.time.*;
import java.util.List;

@Service
public class NotificationService {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private edu.institution.ims.academicsession.AcademicSessionService sessions;
    public NotificationService(JdbcTemplate jdbc, Clock clock) { this.jdbc=jdbc; this.clock=clock; }

    /** ADMIN is the existing institution-wide IIIC authority; no department scope exists. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyCoordinators(Long studentId, String key, String type, String title, String event, Instant at) {
        notifyCoordinators(studentId,key,type,title,event,"/admin/students/"+studentId+"#resume-analysis",at);
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyCoordinators(Long studentId, String key, String type, String title, String event, String actionUrl, Instant at) {
        String name=jdbc.queryForList("select coalesce(p.student_name,sa.student_name,u.email) from users u "
                + "left join student_profiles p on p.user_id=u.id left join student_accounts sa on sa.user_id=u.id where u.id=?",
                String.class,studentId).stream().findFirst().orElse("Student");
        List<Long> studentSessionList = jdbc.queryForList("select academic_session_id from users where id=?", Long.class, studentId);
        Long studentSession = (studentSessionList != null && !studentSessionList.isEmpty()) ? studentSessionList.get(0) : null;
        for(Long coordinator:jdbc.queryForList("select id from users where role='ADMIN' and active=true order by id",Long.class))
            create(coordinator,key,type,title,"Student "+name+event,null,null,actionUrl,at,studentSession);
    }
    public record Notification(Long id, String type, String title, String message, String rejectionReason,
            String mentorName, String actionUrl, Instant createdAt, Instant readAt) {}
    public record Inbox(List<Notification> content, int page, long totalElements, int totalPages, long unreadCount) {}
    public record Count(long unreadCount) {}

    /** Workplace verification is complete when the assigned mentor approves it. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void workplaceApprovedByMentor(InternshipLocation location, User reviewer) {
        if (reviewer.getRole() != Role.MENTOR) throw new IllegalArgumentException("Reviewer must be a mentor");
        int slot = location.getInternship() != null && location.getInternship().getOnboarding() != null
                ? location.getInternship().getOnboarding().getInternshipNumber() : 1;
        String message = "Your faculty mentor has approved your Internship " + slot + " workplace at "
                + location.getInternship().getCompanyName() + " (revision " + location.getRevision() + "). "
                + "The coordinates are verified for attendance and are now locked against student editing.";
        create(location.getInternship().getOnboarding().getStudent().getId(),
                "internship-approved:" + location.getId() + ":" + location.getRevision() + ":"
                        + reviewer.getRole() + ":" + reviewer.getId(),
                "INTERNSHIP_MENTOR_APPROVED", "Workplace approved by faculty mentor", message, null, null,
                "/student/internship/details" + (slot == 2 ? "?tab=2" : ""), location.getMentorReviewedAt());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void workplaceRejected(InternshipLocation location, User reviewer, String reason) {
        if (reviewer.getRole()!=Role.MENTOR) throw new IllegalArgumentException("Reviewer must be a mentor");
        int slot = location.getInternship() != null && location.getInternship().getOnboarding() != null
                ? location.getInternship().getOnboarding().getInternshipNumber() : 1;
        create(location.getInternship().getOnboarding().getStudent().getId(),
                "workplace-rejected:"+location.getId()+":"+location.getRevision()+":"+reviewer.getRole()+":"+reviewer.getId(),
                "WORKPLACE_REJECTED","Workplace requires correction",
                "Your faculty mentor rejected the Internship " + slot + " workplace at "
                        +location.getInternship().getCompanyName()+". Review the feedback and correct your workplace details; fresh approvals are required.",
                reason,null,"/student/internship/details" + (slot == 2 ? "?tab=2" : ""),location.getMentorReviewedAt());
    }

    @Transactional
    public void opportunityPublished(Opportunity opportunity) {
        // Match the existing student feed's visibility: published, nonexpired opportunities.
        if (opportunity.getStatus() != OpportunityStatus.PUBLISHED || opportunity.getPublishedAt() == null
                || (opportunity.getApplicationDeadline() != null && opportunity.getApplicationDeadline().isBefore(edu.institution.ims.internship.InternshipLifecycle.today(clock)))) return;
        String description = opportunity.getDescription();
        String summary = description == null ? "" : description.strip().replaceAll("\\s+", " ");
        if (summary.length() > 240) summary = summary.substring(0, 237).stripTrailing() + "...";
        String message = opportunity.getCompanyName() + (summary.isBlank() ? " has posted a new opportunity." : ": " + summary);
        // Use the same persistent inbox and unique event key as existing notifications.
        // The caller's publication transaction commits or rolls back all recipient rows together.
        for (Long studentId : jdbc.queryForList("select id from users where role='STUDENT' and active=true order by id", Long.class)) {
            create(studentId, "opportunity-published:" + opportunity.getId(), "OPPORTUNITY_PUBLISHED",
                    opportunity.getTitle(), message, null, null,
                    "/student/opportunities/" + opportunity.getId(), opportunity.getPublishedAt());
        }
    }

    @Transactional
    public void reportRejected(MonthlyProgressReport report, User reviewer) {
        String mentor = jdbc.queryForList("select name from mentor_profiles where user_id=?", String.class, reviewer.getId())
                .stream().findFirst().orElse(reviewer.getEmail());
        create(report.getStudentInternship().getOnboarding().getStudent().getId(),
                "report-rejected:"+report.getId()+":"+report.getRevision(), "REPORT_REJECTED",
                "Monthly Progress Report - Month "+report.getReportMonthNumber()+" rejected",
                "Your faculty mentor rejected this report. Please correct the items in the rejection reason and resubmit.",
                report.getRejectionReason(), mentor, "/student/progress-reports?tab=monthly&internshipId="
                        +report.getStudentInternship().getId()+"#report-"+report.getId(), report.getReviewedAt());
    }

    @Transactional
    public void create(Long studentId, String key, String type, String title, String message,
            String reason, String mentor, String url, Instant at) {
        create(studentId, key, type, title, message, reason, mentor, url, at, null);
    }

    @Transactional
    public void create(Long studentId, String key, String type, String title, String message,
            String reason, String mentor, String url, Instant at, Long sessionId) {
        Long session = sessionId;
        if (session == null) {
            session = jdbc.queryForList("select academic_session_id from users where id=?", Long.class, studentId)
                    .stream().filter(java.util.Objects::nonNull).findFirst().orElse(null);
        }
        if (session == null && sessions != null) {
            session = sessions.activeId();
        }
        jdbc.update("insert into student_notifications(student_user_id,event_key,notification_type,title,message,"
                + "rejection_reason,mentor_name,action_url,created_at,academic_session_id) values (?,?,?,?,?,?,?,?,?,?) on conflict do nothing",
                studentId,key,type,title,message,reason,mentor,url,Timestamp.from(at),session);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void notifyAdmins(String key, String type, String title, String message, String actionUrl, Instant at) {
        for (Long adminId : jdbc.queryForList("select id from users where role='ADMIN' and active=true order by id", Long.class)) {
            create(adminId, key, type, title, message, null, null, actionUrl, at, null);
        }
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void notifyIndustryMentor(
            Long industryMentorUserId,
            Long academicSessionId,
            String key,
            String type,
            String title,
            String message,
            String actionUrl,
            Instant at) {
        create(industryMentorUserId, key, type, title, message, null, null, actionUrl, at, academicSessionId);
    }

    @Transactional(readOnly=true)
    public Inbox list(UserPrincipal principal, int page) {
        return list(principal, page, null);
    }

    @Transactional(readOnly=true)
    public Inbox list(UserPrincipal principal, int page, Long sessionId) {
        Long owner=student(principal); int safePage=Math.max(0,Math.min(page,1000000)); int size=30;
        boolean isAdmin = "ADMIN".equals(principal.role());
        Long targetSession = sessionId != null ? sessionId : (isAdmin && sessions != null ? sessions.activeId() : null);

        String countSql = "select count(*) from student_notifications where student_user_id=? and read_at is null"
                + (targetSession != null ? " and academic_session_id = ?" : "");
        long total = targetSession != null
                ? jdbc.queryForObject(countSql, Long.class, owner, targetSession)
                : jdbc.queryForObject(countSql, Long.class, owner);

        String selectSql = "select * from student_notifications where student_user_id=? and read_at is null"
                + (targetSession != null ? " and academic_session_id = ?" : "")
                + " order by created_at desc,id desc limit ? offset ?";
        List<Notification> rows = targetSession != null
                ? jdbc.query(selectSql, (rs,n) -> new Notification(rs.getLong("id"),rs.getString("notification_type"),rs.getString("title"),rs.getString("message"),
                        rs.getString("rejection_reason"),rs.getString("mentor_name"),rs.getString("action_url"),
                        rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("read_at")==null?null:rs.getTimestamp("read_at").toInstant()), owner, targetSession, size, safePage*size)
                : jdbc.query(selectSql, (rs,n) -> new Notification(rs.getLong("id"),rs.getString("notification_type"),rs.getString("title"),rs.getString("message"),
                        rs.getString("rejection_reason"),rs.getString("mentor_name"),rs.getString("action_url"),
                        rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("read_at")==null?null:rs.getTimestamp("read_at").toInstant()), owner, size, safePage*size);

        return new Inbox(rows, safePage, total, (int)((total+size-1)/size), unread(principal, targetSession).unreadCount());
    }

    @Transactional(readOnly=true)
    public Count unread(UserPrincipal principal) {
        return unread(principal, null);
    }

    @Transactional(readOnly=true)
    public Count unread(UserPrincipal principal, Long sessionId) {
        boolean isAdmin = "ADMIN".equals(principal.role());
        Long targetSession = sessionId != null ? sessionId : (isAdmin && sessions != null ? sessions.activeId() : null);
        String sql = "select count(*) from student_notifications where student_user_id=? and read_at is null"
                + (targetSession != null ? " and academic_session_id = ?" : "");
        long count = targetSession != null
                ? jdbc.queryForObject(sql, Long.class, student(principal), targetSession)
                : jdbc.queryForObject(sql, Long.class, student(principal));
        return new Count(count);
    }
    @Transactional
    public Count markRead(UserPrincipal principal, Long id) {
        Long owner=student(principal);
        int changed=jdbc.update("update student_notifications set read_at=coalesce(read_at,?) where id=? and student_user_id=?",Timestamp.from(clock.instant()),id,owner);
        if(changed==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Notification not found");
        return unread(principal);
    }
    @Transactional
    public Count markAllRead(UserPrincipal principal) {
        jdbc.update("update student_notifications set read_at=? where student_user_id=? and read_at is null",Timestamp.from(clock.instant()),student(principal));
        return unread(principal);
    }
    private Long student(UserPrincipal principal) {
        // Controller paths enforce the caller's role; every query is still bound to its authenticated owner.
        if(principal==null || !principal.active() || !("STUDENT".equals(principal.role()) || "ADMIN".equals(principal.role()) || "INDUSTRY_MENTOR".equals(principal.role())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Notification access required");
        return principal.id();
    }
}
