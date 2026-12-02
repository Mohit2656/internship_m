package edu.institution.ims.industrymentor;

import edu.institution.ims.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mentor/industry-updates")
@PreAuthorize("hasRole('MENTOR')")
public class MentorIndustryUpdatesController {
    private final IndustryMentorTaskFeedbackService service;

    public MentorIndustryUpdatesController(IndustryMentorTaskFeedbackService service) {
        this.service = service;
    }

    @GetMapping("/tasks")
    public List<IndustryMentorTaskFeedbackService.TaskResponse> tasks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long studentUserId) {
        return service.listTasksForFacultyMentor(principal, studentUserId);
    }

    @GetMapping("/feedback")
    public List<IndustryMentorTaskFeedbackService.FeedbackResponse> feedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long studentUserId) {
        return service.listFeedbackForFacultyMentor(principal, studentUserId);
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
}
