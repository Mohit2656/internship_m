package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IndustryMentorStudentAssignmentRepository extends JpaRepository<IndustryMentorStudentAssignment, Long> {
    long countByIndustryMentorIdAndActiveTrue(Long industryMentorUserId);
    Optional<IndustryMentorStudentAssignment> findByStudentIdAndActiveTrue(Long studentUserId);
    List<IndustryMentorStudentAssignment> findAllByActiveTrue();
    @EntityGraph(attributePaths = {"student", "student.studentProfile", "student.studentAccount"})
    List<IndustryMentorStudentAssignment> findAllByIndustryMentorIdAndActiveTrueOrderByStudentEmailAsc(Long industryMentorUserId);
}
