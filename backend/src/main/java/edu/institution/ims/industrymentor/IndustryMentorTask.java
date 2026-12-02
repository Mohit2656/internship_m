package edu.institution.ims.industrymentor;

import edu.institution.ims.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "industry_mentor_tasks")
public class IndustryMentorTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "industry_mentor_user_id", nullable = false)
    private User industryMentor;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_user_id", nullable = false)
    private User student;

    @Column(name = "academic_session_id")
    private Long academicSessionId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    @Column(nullable = false, length = 20)
    private String status = "ASSIGNED";

    @Column(name = "progress_notes", length = 1000)
    private String progressNotes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IndustryMentorTask() {}

    public IndustryMentorTask(
            User industryMentor,
            User student,
            Long academicSessionId,
            String title,
            String description,
            LocalDate dueDate,
            String priority) {
        this.industryMentor = industryMentor;
        this.student = student;
        this.academicSessionId = academicSessionId;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
        this.status = "ASSIGNED";
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateProgress(String status, String progressNotes) {
        this.status = status;
        this.progressNotes = progressNotes;
    }

    public void updateDetails(String title, String description, LocalDate dueDate, String priority) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
    }

    public Long getId() { return id; }
    public User getIndustryMentor() { return industryMentor; }
    public User getStudent() { return student; }
    public Long getAcademicSessionId() { return academicSessionId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getDueDate() { return dueDate; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getProgressNotes() { return progressNotes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
