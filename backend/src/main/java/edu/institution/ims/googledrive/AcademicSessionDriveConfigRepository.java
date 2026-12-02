package edu.institution.ims.googledrive;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AcademicSessionDriveConfigRepository extends JpaRepository<AcademicSessionDriveConfig, Long> {
    List<AcademicSessionDriveConfig> findAllByAcademicSessionIdOrderByPrimaryDescIdAsc(Long academicSessionId);
    Optional<AcademicSessionDriveConfig> findFirstByAcademicSessionIdOrderByPrimaryDescIdAsc(Long academicSessionId);
    Optional<AcademicSessionDriveConfig> findFirstByAcademicSessionIdAndPrimaryTrue(Long academicSessionId);
    Optional<AcademicSessionDriveConfig> findByAcademicSessionIdAndRootFolderId(Long academicSessionId, String rootFolderId);
    Optional<AcademicSessionDriveConfig> findByRootFolderId(String rootFolderId);
    boolean existsByRootFolderId(String rootFolderId);
    boolean existsByRootFolderIdAndIdNot(String rootFolderId, Long id);
    boolean existsByRootFolderIdAndAcademicSessionIdNot(String rootFolderId, Long academicSessionId);
    List<AcademicSessionDriveConfig> findAllByOrderByAcademicSessionIdAscIdAsc();
}
