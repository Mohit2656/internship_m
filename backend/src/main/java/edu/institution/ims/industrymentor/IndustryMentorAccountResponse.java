package edu.institution.ims.industrymentor;

import java.time.Instant;

public record IndustryMentorAccountResponse(
        Long id,
        Long userId,
        String name,
        String email,
        String companyName,
        String designation,
        String phone,
        boolean active,
        boolean mustChangePassword,
        Long academicSessionId,
        long assignedStudentCount,
        Instant createdAt
) {}
