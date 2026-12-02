package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface IndustryMentorFeedbackRepository extends JpaRepository<IndustryMentorFeedback, Long> {
    long countByIndustryMentorIdAndStudentId(Long industryMentorUserId, Long studentUserId);
    List<IndustryMentorFeedback> findAllByIndustryMentorIdOrderByCreatedAtDesc(Long industryMentorUserId);
    List<IndustryMentorFeedback> findAllByIndustryMentorIdAndStudentIdOrderByCreatedAtDesc(Long industryMentorUserId, Long studentUserId);
    List<IndustryMentorFeedback> findAllByStudentIdInOrderByCreatedAtDesc(Collection<Long> studentUserIds);
    List<IndustryMentorFeedback> findAllByAcademicSessionIdOrderByCreatedAtDesc(Long academicSessionId);
    List<IndustryMentorFeedback> findAllByOrderByCreatedAtDesc();
}
