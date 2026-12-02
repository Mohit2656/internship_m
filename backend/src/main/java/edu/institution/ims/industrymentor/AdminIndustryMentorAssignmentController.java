package edu.institution.ims.industrymentor;

import edu.institution.ims.mentor.AssignStudentsRequest;
import edu.institution.ims.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/industry-mentors")
@PreAuthorize("hasRole('ADMIN')")
public class AdminIndustryMentorAssignmentController {
    private final IndustryMentorAssignmentService service;

    public AdminIndustryMentorAssignmentController(IndustryMentorAssignmentService service) {
        this.service = service;
    }

    @GetMapping("/{mentorUserId}/students")
    public IndustryMentorAssignmentWorkspaceResponse workspace(
            @PathVariable Long mentorUserId,
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long academicSessionId) {
        Long target = sessionId != null ? sessionId : academicSessionId;
        return service.workspace(mentorUserId, target);
    }

    @PostMapping("/{mentorUserId}/students")
    public IndustryMentorAssignmentWorkspaceResponse assign(
            @PathVariable Long mentorUserId,
            @Valid @RequestBody AssignStudentsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.assign(mentorUserId, request, principal);
    }

    @DeleteMapping("/{mentorUserId}/students/{studentUserId}")
    public IndustryMentorAssignmentWorkspaceResponse remove(
            @PathVariable Long mentorUserId,
            @PathVariable Long studentUserId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.remove(mentorUserId, studentUserId, principal);
    }
}
