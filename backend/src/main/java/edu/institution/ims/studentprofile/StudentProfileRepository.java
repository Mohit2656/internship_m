package edu.institution.ims.studentprofile;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long>, JpaSpecificationExecutor<StudentProfile> {
    Optional<StudentProfile> findByUserId(Long userId);
    List<StudentProfile> findAllByUserIdIn(Collection<Long> userIds);
    @Query("select p from StudentProfile p join fetch p.user u where u.role = edu.institution.ims.user.Role.STUDENT and u.active = true")
    List<StudentProfile> findAllActiveStudentCandidates();
    @Query("select p from StudentProfile p join fetch p.user u where u.role = edu.institution.ims.user.Role.STUDENT and u.active = true and ((:sessionId is null and u.academicSessionId is null) or (:sessionId is not null and u.academicSessionId = :sessionId))")
    List<StudentProfile> findAllActiveStudentCandidatesBySession(@Param("sessionId") Long sessionId);
    boolean existsByUserId(Long userId);
    boolean existsByUidIgnoreCase(String uid);
    boolean existsByInstituteEmailIgnoreCase(String email);
    boolean existsByBranchAndAcademicYearAndRollNumberIgnoreCase(Branch branch, String academicYear, String rollNumber);
    boolean existsByUidIgnoreCaseAndIdNot(String uid, Long id);
    boolean existsByInstituteEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByBranchAndAcademicYearAndRollNumberIgnoreCaseAndIdNot(Branch branch, String academicYear, String rollNumber, Long id);
}
