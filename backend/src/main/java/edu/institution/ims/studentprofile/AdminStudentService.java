package edu.institution.ims.studentprofile;

import edu.institution.ims.common.PagedResponse;
import edu.institution.ims.dashboard.AttentionCategory;
import edu.institution.ims.studentprofile.dto.*;
import edu.institution.ims.internship.*;
import edu.institution.ims.user.*;
import edu.institution.ims.studentprofile.security.AadhaarEncryptionService;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStudentService {
    private final UserRepository users; private final StudentProfileRepository profiles; private final InternshipOnboardingService onboardingService; private final InternshipDetailsService detailsService; private final AadhaarEncryptionService encryption; private final StudentProfileService profileService;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private edu.institution.ims.academicsession.AcademicSessionService sessions;
    public AdminStudentService(UserRepository users, StudentProfileRepository profiles, InternshipOnboardingService onboardingService, InternshipDetailsService detailsService, AadhaarEncryptionService encryption, org.springframework.jdbc.core.JdbcTemplate jdbc, StudentProfileService profileService) {
        this.users = users; this.profiles = profiles; this.onboardingService = onboardingService; this.detailsService = detailsService; this.encryption = encryption;
        this.jdbc=jdbc;
        this.profileService=profileService;
    }

    @Transactional(readOnly = true) public PagedResponse<AdminStudentSummaryResponse> list(String search, Branch branch, String academicYear, Integer semester,
            WorkflowStatus internshipStatus, InternshipSource internshipSource, ProfileStatus profileStatus, CompanyType companyType,
            InternshipMode internshipMode, Boolean paid, Boolean fullTimeEmploymentOffered, AttentionCategory attention, int page, int size) {
        return list(search,branch,academicYear,semester,internshipStatus,internshipSource,profileStatus,companyType,internshipMode,paid,fullTimeEmploymentOffered,attention,page,size,null,null,null);
    }
    @Transactional(readOnly = true) public PagedResponse<AdminStudentSummaryResponse> list(String search, Branch branch, String academicYear, Integer semester,
            WorkflowStatus internshipStatus, InternshipSource internshipSource, ProfileStatus profileStatus, CompanyType companyType,
            InternshipMode internshipMode, Boolean paid, Boolean fullTimeEmploymentOffered, AttentionCategory attention, int page, int size, Long academicSessionId) {
        return list(search,branch,academicYear,semester,internshipStatus,internshipSource,profileStatus,companyType,internshipMode,paid,fullTimeEmploymentOffered,attention,page,size,academicSessionId,null,null);
    }
    @Transactional(readOnly = true) public PagedResponse<AdminStudentSummaryResponse> list(String search, Branch branch, String academicYear, Integer semester,
            WorkflowStatus internshipStatus, InternshipSource internshipSource, ProfileStatus profileStatus, CompanyType companyType,
            InternshipMode internshipMode, Boolean paid, Boolean fullTimeEmploymentOffered, AttentionCategory attention, int page, int size,
            Long academicSessionId, Boolean internshipSecured, String companyName) {
        int safePage = Math.max(page, 0); int safeSize = Math.min(Math.max(size, 1), 100);
        Specification<User> spec = (root, query, cb) -> {
            var profile = root.<User, StudentProfile>join("studentProfile", JoinType.LEFT);
            var account = root.<User, StudentAccount>join("studentAccount", JoinType.LEFT);
            var onboarding = root.<User, InternshipOnboarding>join("internshipOnboardings", JoinType.LEFT);
            var details = onboarding.<InternshipOnboarding, InternshipDetails>join("internshipDetails", JoinType.LEFT);
            var predicate = cb.and(cb.equal(root.get("role"), Role.STUDENT),cb.isTrue(root.get("active")),cb.or(cb.isNull(onboarding.get("id")),cb.equal(onboarding.get("internshipNumber"),1)));
            Long effectiveSession = academicSessionId != null ? academicSessionId : (sessions != null ? sessions.activeId() : null);
            if (effectiveSession != null) predicate=cb.and(predicate,cb.equal(root.get("academicSessionId"),effectiveSession));
            if (search != null && !search.isBlank()) {
                String value = "%" + search.trim().toLowerCase() + "%";
                predicate = cb.and(predicate, cb.or(cb.like(cb.lower(profile.get("studentName")), value), cb.like(cb.lower(profile.get("uid")), value),
                        cb.like(cb.lower(account.get("studentName")), value), cb.like(cb.lower(account.get("uid")), value), cb.like(cb.lower(root.get("email")), value), cb.like(cb.lower(profile.get("rollNumber")), value), cb.like(cb.lower(profile.get("instituteEmail")), value)));
            }
            if (branch != null) predicate = cb.and(predicate, cb.equal(profile.get("branch"), branch));
            if (academicYear != null && !academicYear.isBlank()) predicate = cb.and(predicate, cb.equal(profile.get("academicYear"), academicYear.trim()));
            if (semester != null) predicate = cb.and(predicate, cb.equal(profile.get("semester"), semester));
            if (profileStatus == ProfileStatus.COMPLETE) predicate = cb.and(predicate, cb.isNotNull(profile.get("id")));
            if (profileStatus == ProfileStatus.INCOMPLETE) predicate = cb.and(predicate, cb.isNull(profile.get("id")));
            if (internshipSecured != null) {
                predicate = cb.and(predicate, internshipSecured ? cb.isNotNull(onboarding.get("id")) : cb.isNull(onboarding.get("id")));
            } else if (internshipStatus == WorkflowStatus.NOT_SECURED) {
                predicate = cb.and(predicate, cb.isNull(onboarding.get("id")));
            } else if (internshipStatus == WorkflowStatus.INTERNSHIP_SECURED) {
                predicate = cb.and(predicate, cb.isNotNull(onboarding.get("id")));
            } else if (internshipStatus != null) {
                predicate = cb.and(predicate, cb.equal(onboarding.get("workflowStatus"), internshipStatus));
            }
            if (companyName != null && !companyName.isBlank()) {
                predicate = cb.and(predicate, cb.equal(cb.lower(cb.trim(details.get("companyName"))), companyName.trim().toLowerCase()));
            }
            if (internshipSource != null) predicate = cb.and(predicate, cb.equal(onboarding.get("source"), internshipSource));
            if (companyType != null) predicate = cb.and(predicate, cb.equal(details.get("companyType"), companyType));
            if (internshipMode != null) predicate = cb.and(predicate, cb.equal(details.get("internshipMode"), internshipMode));
            if (paid != null) predicate = cb.and(predicate, paid ? cb.greaterThan(details.get("stipendPerMonth"), java.math.BigDecimal.ZERO)
                    : cb.equal(details.get("stipendPerMonth"), java.math.BigDecimal.ZERO));
            if (fullTimeEmploymentOffered != null) predicate = cb.and(predicate, cb.equal(details.get("fullTimeEmploymentOffered"), fullTimeEmploymentOffered));
            if (attention != null) predicate = cb.and(predicate, attentionPredicate(attention, cb, profile, onboarding, details));
            query.distinct(true); return predicate;
        };
        var result=users.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by("email").ascending()));
        java.util.List<Long> pageUserIds = result.getContent().stream().map(User::getId).toList();
        java.util.Map<Long, java.time.Instant[]> activity=new java.util.HashMap<>();
        java.util.Map<Long, edu.institution.ims.internship.dto.OnboardingResponse> onboardingsByStudent = java.util.Map.of();
        if(!pageUserIds.isEmpty()) {
            onboardingsByStudent = onboardingService.responsesByStudentId(pageUserIds);
            new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(jdbc).query(
                "select u.id,r.uploaded_at,d.updated_at as internship_at,l.updated_at as workplace_at from users u "
                + "left join student_professional_profiles p on p.student_user_id=u.id "
                + "left join student_resumes r on r.professional_profile_id=p.id and r.is_active=true "
                + "left join internship_onboarding o on o.student_user_id=u.id and o.internship_number=1 left join internship_details d on d.onboarding_id=o.id "
                + "left join internship_locations l on l.internship_id=d.id where u.id in (:ids)",
                java.util.Map.of("ids", pageUserIds),
                (org.springframework.jdbc.core.RowCallbackHandler) row -> {
                    java.time.Instant[] times=new java.time.Instant[3];
                    for(int i=0;i<3;i++) { var stamp=row.getTimestamp(i+2); times[i]=stamp==null?null:stamp.toInstant(); }
                    activity.put(row.getLong("id"),times);
                });
        }
        final var onboardingMap = onboardingsByStudent;
        return PagedResponse.from(result.map(user -> summary(user, activity.getOrDefault(user.getId(), new java.time.Instant[3]), onboardingMap.get(user.getId()))));
    }
    private static jakarta.persistence.criteria.Predicate attentionPredicate(AttentionCategory attention, jakarta.persistence.criteria.CriteriaBuilder cb,
            jakarta.persistence.criteria.Join<User, StudentProfile> profile, jakarta.persistence.criteria.Join<User, InternshipOnboarding> onboarding,
            jakarta.persistence.criteria.Join<InternshipOnboarding, InternshipDetails> details) {
        return switch (attention) {
            case PROFILE_INCOMPLETE -> cb.isNull(profile.get("id"));
            case INTERNSHIP_NOT_SECURED -> cb.isNull(onboarding.get("id"));
            case DOCUMENTS_PENDING -> onboarding.get("workflowStatus").in(WorkflowStatus.INTERNSHIP_SECURED, WorkflowStatus.DOCUMENTS_PENDING);
            case DIARY_PENDING -> cb.equal(onboarding.get("workflowStatus"), WorkflowStatus.DOCUMENTS_COMPLETE);
            case INTERNSHIP_DETAILS_PENDING -> cb.and(cb.equal(onboarding.get("workflowStatus"), WorkflowStatus.DIARY_ISSUED), cb.isNull(details.get("id")));
        };
    }
    @Transactional(readOnly = true) public AdminStudentDetailResponse detail(Long userId) {
        User user = users.findById(userId).filter(u -> u.getRole() == Role.STUDENT).orElseThrow(ProfileNotFoundException::new);
        StudentProfile profile = profiles.findByUserId(userId).orElse(null);
        String aadhaar = null;
        if (profile != null && profile.getAadhaarEncrypted() != null) {
            try {
                aadhaar = encryption.decrypt(profile.getAadhaarEncrypted());
            } catch (Exception e) {
                aadhaar = profile.getAadhaarLastFour() != null ? "••••••••" + profile.getAadhaarLastFour() : null;
            }
        }
        return new AdminStudentDetailResponse(user.getId(), user.getEmail(), StudentProfileService.isComplete(profile) ? ProfileStatus.COMPLETE : ProfileStatus.INCOMPLETE,
                profile == null ? null : profileService.responseWithMentor(profile), aadhaar,
                onboardingService.getForStudent(userId), detailsService.findForStudentOrNull(userId));
    }
    private AdminStudentSummaryResponse summary(User user, java.time.Instant[] activity, edu.institution.ims.internship.dto.OnboardingResponse preloadedOnboarding) {
        StudentProfile p = user.getStudentProfile();
        var internship = preloadedOnboarding != null ? preloadedOnboarding : InternshipOnboardingService.notSecuredResponse();
        StudentAccount account = user.getStudentAccount();
        return new AdminStudentSummaryResponse(user.getId(), user.getEmail(), p == null ? account == null ? null : account.getStudentName() : p.getStudentName(), p == null ? account == null ? null : account.getUid() : p.getUid(),
                p == null ? null : p.getRollNumber(),
                p == null || p.getBranch() == null ? null : p.getBranch().name(),
                p == null || p.getBranch() == null ? null : p.getBranch().getLabel(),
                p == null ? null : p.getInstituteEmail(), p == null ? null : p.getPhoneNumber(), p == null ? null : p.getAcademicYear(),
                p != null && p.getSemester() != null ? p.getSemester() : (account == null ? null : account.getSemester()),
                StudentProfileService.isComplete(p) ? ProfileStatus.COMPLETE : ProfileStatus.INCOMPLETE,
                internship.workflowStatus(), internship.source(), internship.sourceLabel(), internship.documentsCompleted(),
                internship.documentsRequired(), internship.diaryIssued(),
                p == null ? null : p.getUpdatedAt() == null ? p.getCreatedAt() : p.getUpdatedAt(), internship.lastStudentUpdatedAt(),activity[0],activity[1],activity[2]);
    }
}
