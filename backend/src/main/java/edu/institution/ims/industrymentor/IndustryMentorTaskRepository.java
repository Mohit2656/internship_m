package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface IndustryMentorTaskRepository extends JpaRepository<IndustryMentorTask, Long> {
    long countByIndustryMentorIdAndStudentId(Long industryMentorUserId, Long studentUserId);
    List<IndustryMentorTask> findAllByIndustryMentorIdOrderByCreatedAtDesc(Long industryMentorUserId);
    List<IndustryMentorTask> findAllByIndustryMentorIdAndStudentIdOrderByCreatedAtDesc(Long industryMentorUserId, Long studentUserId);
    List<IndustryMentorTask> findAllByStudentIdInOrderByCreatedAtDesc(Collection<Long> studentUserIds);
    List<IndustryMentorTask> findAllByAcademicSessionIdOrderByCreatedAtDesc(Long academicSessionId);
    List<IndustryMentorTask> findAllByOrderByCreatedAtDesc();
    List<IndustryMentorTask> findAllByStatusNotAndDueDateBefore(String status, LocalDate date);
}
