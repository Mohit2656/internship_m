package edu.institution.ims.industrymentor;

import edu.institution.ims.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "industry_mentor_feedback")
public class IndustryMentorFeedback {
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

    @Column(name = "internship_number", nullable = false)
    private short internshipNumber = 1;

    @Column
    private Short rating;

    @Column(name = "feedback_text", nullable = false, length = 2000)
    private String feedbackText;

    @Column(length = 1000)
    private String strengths;

    @Column(name = "areas_for_improvement", length = 1000)
    private String areasForImprovement;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IndustryMentorFeedback() {}

    public IndustryMentorFeedback(
            User industryMentor,
            User student,
            Long academicSessionId,
            Short rating,
            String feedbackText,
            String strengths,
            String areasForImprovement) {
        this(industryMentor, student, academicSessionId, (short) 1, rating, feedbackText, strengths, areasForImprovement);
    }

    public IndustryMentorFeedback(
            User industryMentor,
            User student,
            Long academicSessionId,
            short internshipNumber,
            Short rating,
            String feedbackText,
            String strengths,
            String areasForImprovement) {
        this.industryMentor = industryMentor;
        this.student = student;
        this.academicSessionId = academicSessionId;
        this.internshipNumber = internshipNumber > 0 ? internshipNumber : 1;
        this.rating = rating;
        this.feedbackText = feedbackText;
        this.strengths = strengths;
        this.areasForImprovement = areasForImprovement;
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

    public Long getId() { return id; }
    public User getIndustryMentor() { return industryMentor; }
    public User getStudent() { return student; }
    public Long getAcademicSessionId() { return academicSessionId; }
    public short getInternshipNumber() { return internshipNumber; }
    public Short getRating() { return rating; }
    public String getFeedbackText() { return feedbackText; }
    public String getStrengths() { return strengths; }
    public String getAreasForImprovement() { return areasForImprovement; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
