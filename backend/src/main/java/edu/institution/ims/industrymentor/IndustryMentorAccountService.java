package edu.institution.ims.industrymentor;

import edu.institution.ims.academicsession.AcademicSessionService;
import edu.institution.ims.mentor.MentorAccountConflictException;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.User;
import edu.institution.ims.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class IndustryMentorAccountService {
    private final UserRepository users;
    private final IndustryMentorProfileRepository profiles;
    private final IndustryMentorStudentAssignmentRepository assignments;
    private final PasswordEncoder encoder;

    @Autowired(required = false)
    private AcademicSessionService sessions;

    public IndustryMentorAccountService(
            UserRepository users,
            IndustryMentorProfileRepository profiles,
            IndustryMentorStudentAssignmentRepository assignments,
            PasswordEncoder encoder) {
        this.users = users;
        this.profiles = profiles;
        this.assignments = assignments;
        this.encoder = encoder;
    }

    @Transactional
    public IndustryMentorAccountResponse create(IndustryMentorAccountRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must contain at most 72 UTF-8 bytes");
        }
        String email = request.email();
        Optional<User> existing = users.findByEmailForPasswordUpdate(email);
        if (existing.isPresent()) {
            return recreate(request, existing.get());
        }
        try {
            User user = new User(email, encoder.encode(request.password()), Role.INDUSTRY_MENTOR, true);
            if (sessions != null && sessions.activeId() != null) {
                user.assignAcademicSession(sessions.activeId());
            }
            user = users.saveAndFlush(user);
            String displayName = request.name() != null ? request.name() : defaultNameFromEmail(email);
            IndustryMentorProfile profile = profiles.saveAndFlush(new IndustryMentorProfile(
                    user, displayName, request.companyName(), request.designation(), request.phone()));
            return toResponse(profile);
        } catch (DataIntegrityViolationException e) {
            throw new MentorAccountConflictException("DUPLICATE_EMAIL", "An account with this email already exists");
        }
    }

    private IndustryMentorAccountResponse recreate(IndustryMentorAccountRequest request, User user) {
        if (user.getRole() != Role.INDUSTRY_MENTOR || user.isActive()) {
            throw new MentorAccountConflictException("DUPLICATE_EMAIL", "An account with this email already exists");
        }
        IndustryMentorProfile profile = profiles.findByUserId(user.getId())
                .orElseThrow(() -> new MentorAccountConflictException(
                        "INDUSTRY_MENTOR_IDENTITY_CONFLICT", "The retained industry mentor profile could not be verified"));
        user.recreateIndustryMentorAccount(encoder.encode(request.password()), false);
        if (user.getAcademicSessionId() == null && sessions != null && sessions.activeId() != null) {
            user.assignAcademicSession(sessions.activeId());
        }
        String displayName = request.name() != null ? request.name() : profile.getName();
        profile.updateDetails(displayName, request.companyName(), request.designation(), request.phone());
        users.saveAndFlush(user);
        profiles.saveAndFlush(profile);
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public List<IndustryMentorAccountResponse> list(Long sessionId) {
        Long targetSession = sessionId != null ? sessionId : (sessions != null ? sessions.activeId() : null);
        return profiles.findAllByOrderByIdDesc().stream()
                .filter(p -> p.getUser().isActive() && p.getUser().getRole() == Role.INDUSTRY_MENTOR)
                .filter(p -> targetSession == null || Objects.equals(p.getUser().getAcademicSessionId(), targetSession))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public IndustryMentorAccountResponse deactivate(Long userId, UserPrincipal principal) {
        if (principal == null || !principal.isEnabled() || !Role.ADMIN.name().equals(principal.role())) {
            throw new AccessDeniedException("Only an active IIIC Coordinator may deactivate industry mentor accounts");
        }
        User target = users.findByIdForPasswordUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Industry mentor account was not found"));
        if (target.getRole() != Role.INDUSTRY_MENTOR) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Industry mentor account was not found");
        }
        target.deactivate();
        users.saveAndFlush(target);
        IndustryMentorProfile profile = profiles.findByUserId(target.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Industry mentor profile was not found"));
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public IndustryMentorAccountResponse own(UserPrincipal principal) {
        if (principal == null || !principal.isEnabled() || !Role.INDUSTRY_MENTOR.name().equals(principal.role())) {
            throw new AccessDeniedException("Industry mentor access required");
        }
        IndustryMentorProfile profile = profiles.findByUserId(principal.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Industry mentor profile was not found"));
        User user = profile.getUser();
        if (!user.isActive() || user.getTokenVersion() != principal.tokenVersion()) {
            throw new AccessDeniedException("Industry mentor account is inactive or session expired");
        }
        return toResponse(profile);
    }

    IndustryMentorAccountResponse toResponse(IndustryMentorProfile profile) {
        User u = profile.getUser();
        long assignedCount = assignments.countByIndustryMentorIdAndActiveTrue(u.getId());
        return new IndustryMentorAccountResponse(
                profile.getId(),
                u.getId(),
                profile.getName(),
                u.getEmail(),
                profile.getCompanyName(),
                profile.getDesignation(),
                profile.getPhone(),
                u.isActive(),
                u.isMustChangePassword(),
                u.getAcademicSessionId(),
                assignedCount,
                u.getCreatedAt()
        );
    }

    private static String defaultNameFromEmail(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }
}
