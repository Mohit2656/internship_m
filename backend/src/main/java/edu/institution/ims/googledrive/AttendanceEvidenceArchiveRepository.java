package edu.institution.ims.googledrive;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AttendanceEvidenceArchiveRepository extends JpaRepository<AttendanceEvidenceArchive, Long> {
    List<AttendanceEvidenceArchive> findAllByAttendanceIdOrderByIdAsc(Long attendanceId);
    Optional<AttendanceEvidenceArchive> findByAttendanceIdAndEvidenceKind(Long attendanceId, EvidenceKind evidenceKind);

    @Query("""
            select a from AttendanceEvidenceArchive a
            where a.readyForUpload = true
              and (
                (a.uploadStatus = edu.institution.ims.googledrive.ArchiveUploadStatus.PENDING and (a.nextRetryAt is null or a.nextRetryAt <= :now))
                or (a.uploadStatus = edu.institution.ims.googledrive.ArchiveUploadStatus.FAILED and a.retryCount < :maxRetries and (a.nextRetryAt is null or a.nextRetryAt <= :now))
                or (a.uploadStatus = edu.institution.ims.googledrive.ArchiveUploadStatus.UPLOADING and a.updatedAt <= :staleBefore)
              )
            order by a.createdAt asc
            """)
    List<AttendanceEvidenceArchive> findDueForUpload(@Param("now") Instant now, @Param("staleBefore") Instant staleBefore, @Param("maxRetries") int maxRetries);

    long countByAcademicSessionId(Long academicSessionId);
    long countByAcademicSessionIdAndUploadStatus(Long academicSessionId, ArchiveUploadStatus status);
    boolean existsByDriveConfigId(Long driveConfigId);
    List<AttendanceEvidenceArchive> findAllByAcademicSessionIdAndReadyForUploadTrueAndUploadStatusIn(Long academicSessionId, List<ArchiveUploadStatus> statuses);

    @Query("select max(a.uploadedAt) from AttendanceEvidenceArchive a where a.academicSessionId = :sessionId and a.uploadStatus = edu.institution.ims.googledrive.ArchiveUploadStatus.UPLOADED")
    Instant findLastUploadedAt(@Param("sessionId") Long sessionId);

    List<AttendanceEvidenceArchive> findTop50ByAcademicSessionIdAndUploadStatusOrderByUpdatedAtDesc(Long academicSessionId, ArchiveUploadStatus status);
}
