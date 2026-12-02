package edu.institution.ims.industrymentor;

import edu.institution.ims.mentor.AssignmentStudentResponse;
import java.util.List;

public record IndustryMentorAssignmentWorkspaceResponse(
        IndustryMentorAccountResponse mentor,
        List<AssignmentStudentResponse> assignedStudents,
        List<AssignmentStudentResponse> availableStudents,
        long totalStudents,
        long assignedStudentsCount,
        long unassignedStudentsCount
) {}
