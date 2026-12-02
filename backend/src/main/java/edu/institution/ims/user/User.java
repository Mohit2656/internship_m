package edu.institution.ims.user;

import jakarta.persistence.*;
import edu.institution.ims.studentprofile.StudentProfile;
import edu.institution.ims.internship.InternshipOnboarding;
import java.time.Instant;
import java.util.Locale;
import java.util.List;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"), indexes = {
        @Index(name = "idx_users_role", columnList = "role"), @Index(name = "idx_users_active", columnList = "active")
})
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 254) private String email;
    @Column(name = "password_hash", nullable = false, length = 60) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Role role;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "must_change_password", nullable = false) private boolean mustChangePassword;
    @Column(name = "token_version", nullable = false) private long tokenVersion;
    @Column(name = "academic_session_id") private Long academicSessionId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY) private StudentProfile studentProfile;
    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY) private StudentAccount studentAccount;
    @OneToMany(mappedBy = "student", fetch = FetchType.LAZY) @OrderBy("internshipNumber asc")
    private List<InternshipOnboarding> internshipOnboardings = new java.util.ArrayList<>();

    protected User() {}
    public User(String email, String passwordHash, Role role, boolean active) {
        this.email = email.trim().toLowerCase(Locale.ROOT); this.passwordHash = passwordHash; this.role = role; this.active = active;
    }
    @PrePersist void createTimestamps() { var now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void updateTimestamp() { updatedAt = Instant.now(); }
    public Long getId() { return id; }
    public Long getAcademicSessionId() { return academicSessionId; }
    public void assignAcademicSession(Long id) {
        if ((role != Role.STUDENT && role != Role.MENTOR && role != Role.INDUSTRY_MENTOR) || academicSessionId != null || id == null) {
            throw new IllegalStateException("Only an unassigned student or mentor can receive an academic session");
        }
        academicSessionId = id;
    }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public void deactivate() {
        if (active) { this.active = false; this.tokenVersion++; }
    }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void requirePasswordChange() { this.mustChangePassword = true; }
    public long getTokenVersion() { return tokenVersion; }
    public void resetPassword(String passwordHash) { this.passwordHash = passwordHash; this.mustChangePassword = true; this.tokenVersion++; }
    public void recreateMentorAccount(String passwordHash) {
        if (role != Role.MENTOR || active) throw new IllegalStateException("Only inactive mentor accounts may be created again");
        resetPassword(passwordHash);
        this.active = true;
    }
    public void recreateIndustryMentorAccount(String passwordHash, boolean requireChange) {
        if (role != Role.INDUSTRY_MENTOR || active) throw new IllegalStateException("Only inactive industry mentor accounts may be created again");
        this.passwordHash = passwordHash;
        this.mustChangePassword = requireChange;
        this.tokenVersion++;
        this.active = true;
    }
    public void changePassword(String passwordHash) { this.passwordHash = passwordHash; this.mustChangePassword = false; this.tokenVersion++; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public StudentAccount getStudentAccount() { return studentAccount; }
    public InternshipOnboarding getInternshipOnboarding() { return internshipOnboardings.stream().filter(o -> o.getInternshipNumber()==1).findFirst().orElse(null); }
}
