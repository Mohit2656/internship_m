package edu.institution.ims.dashboard.dto;

import java.math.BigDecimal;

public record CompensationStudentResponse(
        Long studentId,
        String studentName,
        String uid,
        String companyName,
        int internshipNumber,
        String facultyMentor,
        BigDecimal stipendAmount,
        String ppoStatus,
        BigDecimal offeredPackage
) {}
