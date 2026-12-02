package edu.institution.ims.googledrive;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "student_drive_folders")
public class StudentDriveFolder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_session_id", nullable = false)
    private Long academicSessionId;

    @Column(name = "root_folder_id", nullable = false, length = 128)
    private String rootFolderId;

    @Column(name = "student_user_id", nullable = false)
    private Long studentUserId;

    @Column(name = "student_uid", nullable = false, length = 50)
    private String studentUid;

    @Column(name = "student_folder_id", nullable = false, length = 128)
    private String studentFolderId;

    @Column(name = "internship_id", nullable = false)
    private Long internshipId;

    @Column(name = "internship_number", nullable = false)
    private short internshipNumber;

    @Column(name = "internship_folder_id", nullable = false, length = 128)
    private String internshipFolderId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public StudentDriveFolder() {}

    public Long getId() { return id; }
    public Long getAcademicSessionId() { return academicSessionId; }
    public void setAcademicSessionId(Long academicSessionId) { this.academicSessionId = academicSessionId; }
    public String getRootFolderId() { return rootFolderId; }
    public void setRootFolderId(String rootFolderId) { this.rootFolderId = rootFolderId; }
    public Long getStudentUserId() { return studentUserId; }
    public void setStudentUserId(Long studentUserId) { this.studentUserId = studentUserId; }
    public String getStudentUid() { return studentUid; }
    public void setStudentUid(String studentUid) { this.studentUid = studentUid; }
    public String getStudentFolderId() { return studentFolderId; }
    public void setStudentFolderId(String studentFolderId) { this.studentFolderId = studentFolderId; }
    public Long getInternshipId() { return internshipId; }
    public void setInternshipId(Long internshipId) { this.internshipId = internshipId; }
    public short getInternshipNumber() { return internshipNumber; }
    public void setInternshipNumber(short internshipNumber) { this.internshipNumber = internshipNumber; }
    public String getInternshipFolderId() { return internshipFolderId; }
    public void setInternshipFolderId(String internshipFolderId) { this.internshipFolderId = internshipFolderId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
