package edu.institution.ims.googledrive;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudentDriveFolderRepository extends JpaRepository<StudentDriveFolder, Long> {
    Optional<StudentDriveFolder> findByAcademicSessionIdAndRootFolderIdAndInternshipId(
            Long academicSessionId, String rootFolderId, Long internshipId);

    Optional<StudentDriveFolder> findFirstByAcademicSessionIdAndRootFolderIdAndStudentUserId(
            Long academicSessionId, String rootFolderId, Long studentUserId);
}
