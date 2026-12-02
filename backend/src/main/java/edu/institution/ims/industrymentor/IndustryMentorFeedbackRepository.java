package edu.institution.ims.industrymentor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

public interface IndustryMentorFeedbackRepository extends JpaRepository<IndustryMentorFeedback, Long> {
    long countByIndustryMentorIdAndStudentId(Long industryMentorUserId, Long studentUserId);
    @Query("select f.student.id, count(f) from IndustryMentorFeedback f where f.industryMentor.id = :mentorId and f.student.id in :studentIds group by f.student.id")
    List<Object[]> countGroupedByMentorAndStudentIds(@Param("mentorId") Long mentorId, @Param("studentIds") Collection<Long> studentIds);
    @EntityGraph(attributePaths = {"industryMentor", "student", "student.studentProfile", "student.studentAccount"})
    List<IndustryMentorFeedback> findAllByIndustryMentorIdOrderByCreatedAtDesc(Long industryMentorUserId);
    @EntityGraph(attributePaths = {"industryMentor", "student", "student.studentProfile", "student.studentAccount"})
    List<IndustryMentorFeedback> findAllByIndustryMentorIdAndStudentIdOrderByCreatedAtDesc(Long industryMentorUserId, Long studentUserId);
    @EntityGraph(attributePaths = {"industryMentor", "student", "student.studentProfile", "student.studentAccount"})
    List<IndustryMentorFeedback> findAllByStudentIdInOrderByCreatedAtDesc(Collection<Long> studentUserIds);
    @EntityGraph(attributePaths = {"industryMentor", "student", "student.studentProfile", "student.studentAccount"})
    List<IndustryMentorFeedback> findAllByAcademicSessionIdOrderByCreatedAtDesc(Long academicSessionId);
    @EntityGraph(attributePaths = {"industryMentor", "student", "student.studentProfile", "student.studentAccount"})
    Page<IndustryMentorFeedback> findAllByAcademicSessionIdOrderByCreatedAtDesc(Long academicSessionId, Pageable pageable);
    @EntityGraph(attributePaths = {"industryMentor", "student", "student.studentProfile", "student.studentAccount"})
    List<IndustryMentorFeedback> findAllByOrderByCreatedAtDesc();
}
