package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface IndustryMentorTaskRepository extends JpaRepository<IndustryMentorTask, Long> {
    long countByIndustryMentorIdAndStudentId(Long industryMentorUserId, Long studentUserId);
    @Query("select t.student.id, count(t) from IndustryMentorTask t where t.industryMentor.id = :mentorId and t.student.id in :studentIds group by t.student.id")
    List<Object[]> countGroupedByMentorAndStudentIds(@Param("mentorId") Long mentorId, @Param("studentIds") Collection<Long> studentIds);
    List<IndustryMentorTask> findAllByIndustryMentorIdOrderByCreatedAtDesc(Long industryMentorUserId);
    List<IndustryMentorTask> findAllByIndustryMentorIdAndStudentIdOrderByCreatedAtDesc(Long industryMentorUserId, Long studentUserId);
    List<IndustryMentorTask> findAllByStudentIdInOrderByCreatedAtDesc(Collection<Long> studentUserIds);
    List<IndustryMentorTask> findAllByAcademicSessionIdOrderByCreatedAtDesc(Long academicSessionId);
    List<IndustryMentorTask> findAllByOrderByCreatedAtDesc();
    List<IndustryMentorTask> findAllByStatusNotAndDueDateBefore(String status, LocalDate date);
}
