package edu.institution.ims.industrymentor;

import edu.institution.ims.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/industry-updates")
@PreAuthorize("hasRole('ADMIN')")
public class AdminIndustryUpdatesController {
    private final IndustryMentorTaskFeedbackService service;
    private final IndustryMentorDirectMessageService directMessages;

    public AdminIndustryUpdatesController(
            IndustryMentorTaskFeedbackService service,
            IndustryMentorDirectMessageService directMessages) {
        this.service = service;
        this.directMessages = directMessages;
    }

    @GetMapping("/tasks")
    public List<IndustryMentorTaskFeedbackService.TaskResponse> tasks(
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long studentUserId) {
        Long target = academicSessionId != null ? academicSessionId : sessionId;
        return service.listTasksForAdmin(target, studentUserId);
    }

    @GetMapping("/feedback")
    public List<IndustryMentorTaskFeedbackService.FeedbackResponse> feedback(
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long studentUserId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long target = academicSessionId != null ? academicSessionId : sessionId;
        return service.listFeedbackForAdmin(target, studentUserId, principal != null ? principal.id() : null, page, size);
    }

    @PostMapping("/feedback/{feedbackId}/acknowledge")
    public IndustryMentorTaskFeedbackService.FeedbackResponse acknowledge(
            @PathVariable Long feedbackId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.acknowledgeFeedback(feedbackId, principal);
    }

    @PostMapping("/feedback/{feedbackId}/reply")
    public IndustryMentorTaskFeedbackService.FeedbackResponse reply(
            @PathVariable Long feedbackId,
            @Valid @RequestBody IndustryMentorTaskFeedbackService.ReplyFeedbackRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.replyToFeedback(feedbackId, request, principal);
    }

    @GetMapping("/direct-messages")
    public List<IndustryMentorDirectMessageService.DirectMessageResponse> directMessages(
            @RequestParam(required = false) Long industryMentorUserId,
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false) Long sessionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long target = academicSessionId != null ? academicSessionId : sessionId;
        return directMessages.listForAdmin(industryMentorUserId, target, principal);
    }

    @PostMapping("/direct-messages/{industryMentorUserId}")
    @ResponseStatus(HttpStatus.CREATED)
    public IndustryMentorDirectMessageService.DirectMessageResponse sendDirectMessage(
            @PathVariable Long industryMentorUserId,
            @Valid @RequestBody IndustryMentorDirectMessageService.DirectMessageRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return directMessages.sendFromAdmin(industryMentorUserId, principal, request);
    }

    @PostMapping("/direct-messages/{messageId}/acknowledge")
    public IndustryMentorDirectMessageService.DirectMessageResponse acknowledgeDirectMessage(
            @PathVariable Long messageId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return directMessages.acknowledgeForAdmin(messageId, principal);
    }

    @PostMapping("/direct-messages/{industryMentorUserId}/mark-read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markDirectMessagesRead(
            @PathVariable Long industryMentorUserId,
            @AuthenticationPrincipal UserPrincipal principal) {
        directMessages.markReadForAdmin(industryMentorUserId, principal);
    }
}
