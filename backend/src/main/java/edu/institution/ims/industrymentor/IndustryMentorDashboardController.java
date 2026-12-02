package edu.institution.ims.industrymentor;

import edu.institution.ims.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/industry-mentor")
@PreAuthorize("hasRole('INDUSTRY_MENTOR')")
public class IndustryMentorDashboardController {
    private final IndustryMentorAccountService service;
    private final IndustryMentorTaskFeedbackService taskFeedback;
    private final IndustryMentorDirectMessageService directMessages;

    public IndustryMentorDashboardController(
            IndustryMentorAccountService service,
            IndustryMentorTaskFeedbackService taskFeedback,
            IndustryMentorDirectMessageService directMessages) {
        this.service = service;
        this.taskFeedback = taskFeedback;
        this.directMessages = directMessages;
    }

    @GetMapping("/dashboard")
    public IndustryMentorAccountResponse dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return service.own(principal);
    }

    @GetMapping("/students")
    public List<IndustryMentorTaskFeedbackService.IndustryMentorStudentRow> students(
            @AuthenticationPrincipal UserPrincipal principal) {
        return taskFeedback.listAssignedStudents(principal);
    }

    @GetMapping("/tasks")
    public List<IndustryMentorTaskFeedbackService.TaskResponse> listTasks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long studentUserId) {
        return taskFeedback.listTasksForIndustryMentor(principal, studentUserId);
    }

    @PostMapping("/students/{studentUserId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public IndustryMentorTaskFeedbackService.TaskResponse assignTask(
            @PathVariable Long studentUserId,
            @Valid @RequestBody IndustryMentorTaskFeedbackService.CreateTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return taskFeedback.assignTask(studentUserId, request, principal);
    }

    @PutMapping("/tasks/{taskId}")
    public IndustryMentorTaskFeedbackService.TaskResponse editTask(
            @PathVariable Long taskId,
            @Valid @RequestBody IndustryMentorTaskFeedbackService.CreateTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return taskFeedback.editTask(taskId, request, principal);
    }

    @PatchMapping("/tasks/{taskId}")
    public IndustryMentorTaskFeedbackService.TaskResponse updateTaskProgress(
            @PathVariable Long taskId,
            @Valid @RequestBody IndustryMentorTaskFeedbackService.UpdateTaskProgressRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return taskFeedback.updateTaskProgress(taskId, request, principal);
    }

    @GetMapping("/feedback")
    public List<IndustryMentorTaskFeedbackService.FeedbackResponse> listFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long studentUserId) {
        return taskFeedback.listFeedbackForIndustryMentor(principal, studentUserId);
    }

    @PostMapping("/students/{studentUserId}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public IndustryMentorTaskFeedbackService.FeedbackResponse submitFeedback(
            @PathVariable Long studentUserId,
            @Valid @RequestBody IndustryMentorTaskFeedbackService.CreateFeedbackRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return taskFeedback.submitFeedback(studentUserId, request, principal);
    }

    @GetMapping("/direct-messages")
    public List<IndustryMentorDirectMessageService.DirectMessageResponse> listDirectMessages(
            @AuthenticationPrincipal UserPrincipal principal) {
        return directMessages.listForIndustryMentor(principal);
    }

    @PostMapping("/direct-messages")
    @ResponseStatus(HttpStatus.CREATED)
    public IndustryMentorDirectMessageService.DirectMessageResponse sendDirectMessage(
            @Valid @RequestBody IndustryMentorDirectMessageService.DirectMessageRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return directMessages.sendFromIndustryMentor(principal, request);
    }

    @PostMapping("/direct-messages/{messageId}/acknowledge")
    public IndustryMentorDirectMessageService.DirectMessageResponse acknowledgeDirectMessage(
            @PathVariable Long messageId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return directMessages.acknowledgeForIndustryMentor(messageId, principal);
    }

    @PostMapping("/direct-messages/mark-read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markDirectMessagesRead(@AuthenticationPrincipal UserPrincipal principal) {
        directMessages.markReadForIndustryMentor(principal);
    }
}
