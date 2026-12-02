package edu.institution.ims.industrymentor;

import edu.institution.ims.academicsession.AcademicSessionService;
import edu.institution.ims.notification.NotificationService;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.user.Role;
import edu.institution.ims.user.User;
import edu.institution.ims.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
public class IndustryMentorDirectMessageService {

    public record DirectMessageRequest(
            @NotBlank(message = "Message is required") @Size(max = 2000) String messageText
    ) {}

    public record DirectMessageResponse(
            Long id,
            Long industryMentorUserId,
            String industryMentorName,
            Long senderUserId,
            String senderName,
            String senderRole,
            String messageText,
            Instant createdAt,
            boolean acknowledged,
            Instant acknowledgedAt,
            String acknowledgedByName,
            boolean read,
            Instant readAt
    ) {}

    private final IndustryMentorDirectMessageRepository messages;
    private final IndustryMentorProfileRepository profiles;
    private final UserRepository users;

    @Autowired(required = false)
    private NotificationService notifications;

    @Autowired(required = false)
    private AcademicSessionService sessions;

    public IndustryMentorDirectMessageService(
            IndustryMentorDirectMessageRepository messages,
            IndustryMentorProfileRepository profiles,
            UserRepository users) {
        this.messages = messages;
        this.profiles = profiles;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<DirectMessageResponse> listForIndustryMentor(UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        return toResponses(messages.findAllByIndustryMentorUserIdOrderByCreatedAtAscIdAsc(principal.id()));
    }

    @Transactional
    public DirectMessageResponse sendFromIndustryMentor(UserPrincipal principal, DirectMessageRequest req) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        IndustryMentorDirectMessage saved = messages.saveAndFlush(new IndustryMentorDirectMessage(
                principal.id(),
                principal.id(),
                Role.INDUSTRY_MENTOR.name(),
                req.messageText().trim(),
                Instant.now()
        ));
        DirectMessageResponse response = toResponses(List.of(saved)).get(0);
        if (notifications != null) {
            notifications.notifyAdmins(
                    "im-dm:" + saved.getId(),
                    "INDUSTRY_DIRECT_MESSAGE",
                    "New direct message from Industry Mentor",
                    response.senderName() + ": " + saved.getMessageText(),
                    "/admin/feedback?tab=direct-messages&mentorId=" + principal.id(),
                    saved.getCreatedAt()
            );
        }
        return response;
    }

    @Transactional
    public DirectMessageResponse acknowledgeForIndustryMentor(Long messageId, UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        IndustryMentorDirectMessage msg = messages.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        if (!msg.getIndustryMentorUserId().equals(principal.id())) {
            throw new AccessDeniedException("Cannot acknowledge another mentor's message");
        }
        if (!Role.ADMIN.name().equals(msg.getSenderRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can only acknowledge received messages");
        }
        msg.acknowledge(principal.id(), Instant.now());
        return toResponses(List.of(messages.saveAndFlush(msg))).get(0);
    }

    @Transactional
    public void markReadForIndustryMentor(UserPrincipal principal) {
        requireRole(principal, Role.INDUSTRY_MENTOR);
        List<IndustryMentorDirectMessage> unread = messages
                .findAllByIndustryMentorUserIdAndSenderRoleAndReadAtIsNull(principal.id(), Role.ADMIN.name());
        if (!unread.isEmpty()) {
            Instant now = Instant.now();
            unread.forEach(m -> m.markRead(now));
            messages.saveAll(unread);
        }
    }

    @Transactional(readOnly = true)
    public List<DirectMessageResponse> listForAdmin(
            Long industryMentorUserId,
            Long sessionId,
            UserPrincipal principal) {
        requireRole(principal, Role.ADMIN);
        Long targetSession = sessionId != null ? sessionId : (sessions != null ? sessions.activeId() : null);
        List<IndustryMentorDirectMessage> rows = industryMentorUserId != null
                ? messages.findAllByIndustryMentorUserIdOrderByCreatedAtAscIdAsc(industryMentorUserId)
                : messages.findAllByOrderByCreatedAtAscIdAsc();
        if (targetSession != null && !rows.isEmpty()) {
            Set<Long> mentorIds = new HashSet<>();
            rows.forEach(r -> mentorIds.add(r.getIndustryMentorUserId()));
            Map<Long, Long> mentorSessions = new HashMap<>();
            for (User u : users.findAllById(mentorIds)) {
                mentorSessions.put(u.getId(), u.getAcademicSessionId());
            }
            rows = rows.stream()
                    .filter(r -> Objects.equals(targetSession, mentorSessions.get(r.getIndustryMentorUserId())))
                    .toList();
        }
        return toResponses(rows);
    }

    @Transactional
    public DirectMessageResponse sendFromAdmin(
            Long industryMentorUserId,
            UserPrincipal principal,
            DirectMessageRequest req) {
        requireRole(principal, Role.ADMIN);
        User mentor = users.findById(industryMentorUserId)
                .filter(u -> u.getRole() == Role.INDUSTRY_MENTOR)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Industry Mentor not found"));
        IndustryMentorDirectMessage saved = messages.saveAndFlush(new IndustryMentorDirectMessage(
                mentor.getId(),
                principal.id(),
                Role.ADMIN.name(),
                req.messageText().trim(),
                Instant.now()
        ));
        if (notifications != null) {
            notifications.notifyIndustryMentor(
                    mentor.getId(),
                    mentor.getAcademicSessionId(),
                    "im-dm:" + saved.getId(),
                    "INDUSTRY_DIRECT_MESSAGE",
                    "New message from III Cell Incharge",
                    saved.getMessageText(),
                    "/industry-mentor/feedback?tab=direct-messages",
                    saved.getCreatedAt()
            );
        }
        return toResponses(List.of(saved)).get(0);
    }

    @Transactional
    public DirectMessageResponse acknowledgeForAdmin(Long messageId, UserPrincipal principal) {
        requireRole(principal, Role.ADMIN);
        IndustryMentorDirectMessage msg = messages.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        if (!Role.INDUSTRY_MENTOR.name().equals(msg.getSenderRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can only acknowledge received messages");
        }
        msg.acknowledge(principal.id(), Instant.now());
        return toResponses(List.of(messages.saveAndFlush(msg))).get(0);
    }

    @Transactional
    public void markReadForAdmin(Long industryMentorUserId, UserPrincipal principal) {
        requireRole(principal, Role.ADMIN);
        List<IndustryMentorDirectMessage> unread = messages
                .findAllByIndustryMentorUserIdAndSenderRoleAndReadAtIsNull(
                        industryMentorUserId, Role.INDUSTRY_MENTOR.name());
        if (!unread.isEmpty()) {
            Instant now = Instant.now();
            unread.forEach(m -> m.markRead(now));
            messages.saveAll(unread);
        }
    }

    private List<DirectMessageResponse> toResponses(List<IndustryMentorDirectMessage> rows) {
        if (rows.isEmpty()) return List.of();
        Map<Long, IndustryMentorProfile> profileMap = new HashMap<>();
        for (IndustryMentorProfile p : profiles.findAll()) {
            profileMap.put(p.getUser().getId(), p);
        }
        Set<Long> userIds = new HashSet<>();
        for (IndustryMentorDirectMessage m : rows) {
            userIds.add(m.getIndustryMentorUserId());
            userIds.add(m.getSenderUserId());
            if (m.getAcknowledgedByUserId() != null) {
                userIds.add(m.getAcknowledgedByUserId());
            }
        }
        Map<Long, User> userMap = new HashMap<>();
        for (User u : users.findAllById(userIds)) {
            userMap.put(u.getId(), u);
        }
        return rows.stream().map(m -> {
            IndustryMentorProfile imp = profileMap.get(m.getIndustryMentorUserId());
            User imUser = userMap.get(m.getIndustryMentorUserId());
            String imName = imp != null && imp.getName() != null && !imp.getName().isBlank()
                    ? imp.getName().trim()
                    : (imUser != null ? imUser.getEmail() : "Industry Mentor");

            String senderName = resolveUserLabel(m.getSenderUserId(), m.getSenderRole(), profileMap, userMap);
            String ackedByName = m.getAcknowledgedByUserId() != null
                    ? resolveUserLabel(
                            m.getAcknowledgedByUserId(),
                            userMap.get(m.getAcknowledgedByUserId()) != null
                                    ? userMap.get(m.getAcknowledgedByUserId()).getRole().name()
                                    : null,
                            profileMap,
                            userMap)
                    : null;
            return new DirectMessageResponse(
                    m.getId(),
                    m.getIndustryMentorUserId(),
                    imName,
                    m.getSenderUserId(),
                    senderName,
                    m.getSenderRole(),
                    m.getMessageText(),
                    m.getCreatedAt(),
                    m.getAcknowledgedAt() != null,
                    m.getAcknowledgedAt(),
                    ackedByName,
                    m.getReadAt() != null,
                    m.getReadAt()
            );
        }).toList();
    }

    private static String resolveUserLabel(
            Long userId,
            String roleName,
            Map<Long, IndustryMentorProfile> profileMap,
            Map<Long, User> userMap) {
        if (Role.ADMIN.name().equals(roleName)) {
            return "III Cell Incharge";
        }
        IndustryMentorProfile imp = profileMap.get(userId);
        if (imp != null && imp.getName() != null && !imp.getName().isBlank()) {
            return imp.getName().trim();
        }
        User u = userMap.get(userId);
        return u != null ? u.getEmail() : "Industry Mentor";
    }

    private static void requireRole(UserPrincipal principal, Role role) {
        if (principal == null || !principal.active() || !role.name().equals(principal.role())) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
