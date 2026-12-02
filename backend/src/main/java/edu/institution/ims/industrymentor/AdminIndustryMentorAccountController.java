package edu.institution.ims.industrymentor;

import edu.institution.ims.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/industry-mentor-accounts")
@PreAuthorize("hasRole('ADMIN')")
public class AdminIndustryMentorAccountController {
    private final IndustryMentorAccountService service;

    public AdminIndustryMentorAccountController(IndustryMentorAccountService service) {
        this.service = service;
    }

    @GetMapping
    public List<IndustryMentorAccountResponse> list(
            @RequestParam(required = false) Long academicSessionId,
            @RequestParam(required = false) Long sessionId) {
        Long target = academicSessionId != null ? academicSessionId : sessionId;
        return service.list(target);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IndustryMentorAccountResponse create(@Valid @RequestBody IndustryMentorAccountRequest request) {
        return service.create(request);
    }

    @DeleteMapping("/{userId}")
    public IndustryMentorAccountResponse deactivate(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.deactivate(userId, principal);
    }
}
