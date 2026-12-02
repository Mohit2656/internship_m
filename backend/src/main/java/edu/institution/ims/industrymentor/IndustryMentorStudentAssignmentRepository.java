package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IndustryMentorStudentAssignmentRepository extends JpaRepository<IndustryMentorStudentAssignment, Long> {
    long countByIndustryMentorIdAndActiveTrue(Long industryMentorUserId);
    Optional<IndustryMentorStudentAssignment> findByStudentIdAndActiveTrue(Long studentUserId);
    List<IndustryMentorStudentAssignment> findAllByActiveTrue();
    List<IndustryMentorStudentAssignment> findAllByIndustryMentorIdAndActiveTrueOrderByStudentEmailAsc(Long industryMentorUserId);
}
