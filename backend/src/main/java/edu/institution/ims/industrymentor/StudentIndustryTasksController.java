package edu.institution.ims.industrymentor;

import edu.institution.ims.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/assigned-tasks")
@PreAuthorize("hasRole('STUDENT')")
public class StudentIndustryTasksController {
    private final IndustryMentorTaskFeedbackService service;

    public StudentIndustryTasksController(IndustryMentorTaskFeedbackService service) {
        this.service = service;
    }

    @GetMapping
    public List<IndustryMentorTaskFeedbackService.TaskResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return service.listTasksForStudent(principal);
    }
}
