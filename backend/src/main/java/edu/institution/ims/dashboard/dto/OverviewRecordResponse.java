package edu.institution.ims.dashboard.dto;

import java.math.BigDecimal;

public record OverviewRecordResponse(
        Long studentId,
        String studentName,
        String uid,
        String branch,
        Integer semester,
        String email,
        String companyName,
        Integer internshipNumber,
        String facultyMentor,
        String workflowStatus,
        String internshipSource,
        String companyType,
        String internshipMode,
        BigDecimal stipendAmount,
        Boolean fullTimeEmploymentOffered,
        String ppoStatus,
        BigDecimal offeredPackage,
        String issueOrAttention
) {}
