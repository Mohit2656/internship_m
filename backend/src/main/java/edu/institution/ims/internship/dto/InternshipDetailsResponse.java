package edu.institution.ims.internship.dto;

import java.math.BigDecimal;
import java.time.*;

public record InternshipDetailsResponse(Long id, Long onboardingId, int internshipNumber, String companyName, String companyType,
        String companyTypeLabel, String otherCompanyType, String companyAddress, String companyPhone,
        String industrySupervisorName, String industrySupervisorDesignation, String industrySupervisorContact,
        Integer durationMonths, LocalDate startDate, LocalDate endDate, Integer totalWeeks, String internshipMode,
        String internshipModeLabel, BigDecimal stipendPerMonth, Boolean fullTimeEmploymentOffered, BigDecimal ppoPackage,
        Instant createdAt, Instant updatedAt, RegisteredWorkplaceRequest workplace,
        Integer workingDaysPerWeek, java.util.List<String> workingDays,
        String lifecycleStatus, Instant terminatedAt, String terminationReason,
        Instant deletedAt, String deletionReason) {
    public InternshipDetailsResponse(Long id, Long onboardingId, int internshipNumber, String companyName, String companyType,
            String companyTypeLabel, String otherCompanyType, String companyAddress, String companyPhone,
            String industrySupervisorName, String industrySupervisorDesignation, String industrySupervisorContact,
            Integer durationMonths, LocalDate startDate, LocalDate endDate, Integer totalWeeks, String internshipMode,
            String internshipModeLabel, BigDecimal stipendPerMonth, Boolean fullTimeEmploymentOffered,
            Instant createdAt, Instant updatedAt, RegisteredWorkplaceRequest workplace) {
        this(id, onboardingId, internshipNumber, companyName, companyType, companyTypeLabel, otherCompanyType, companyAddress, companyPhone,
                industrySupervisorName, industrySupervisorDesignation, industrySupervisorContact, durationMonths, startDate, endDate, totalWeeks,
                internshipMode, modeLabel(internshipMode), stipendPerMonth, fullTimeEmploymentOffered, null, createdAt, updatedAt, workplace, 5,
                java.util.List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"),
                "ACTIVE", null, null, null, null);
    }
    private static String modeLabel(String mode) {
        if (mode == null) return null;
        try { return edu.institution.ims.internship.InternshipMode.valueOf(mode).getLabel(); } catch (Exception e) { return mode; }
    }
    public InternshipDetailsResponse(Long id, Long onboardingId, int internshipNumber, String companyName, String companyType,
            String companyTypeLabel, String otherCompanyType, String companyAddress, String companyPhone,
            String industrySupervisorName, String industrySupervisorDesignation, String industrySupervisorContact,
            Integer durationMonths, LocalDate startDate, LocalDate endDate, Integer totalWeeks, String internshipMode,
            String internshipModeLabel, BigDecimal stipendPerMonth, Boolean fullTimeEmploymentOffered,
            Instant createdAt, Instant updatedAt, RegisteredWorkplaceRequest workplace,
            Integer workingDaysPerWeek, java.util.List<String> workingDays) {
        this(id, onboardingId, internshipNumber, companyName, companyType, companyTypeLabel, otherCompanyType, companyAddress, companyPhone,
                industrySupervisorName, industrySupervisorDesignation, industrySupervisorContact, durationMonths, startDate, endDate, totalWeeks,
                internshipMode, internshipModeLabel, stipendPerMonth, fullTimeEmploymentOffered, null, createdAt, updatedAt, workplace,
                workingDaysPerWeek, workingDays, "ACTIVE", null, null, null, null);
    }

}
