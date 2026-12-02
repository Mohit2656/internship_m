package edu.institution.ims.industrymentor;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "industry_mentor_feedback_acknowledgements", uniqueConstraints =
        @UniqueConstraint(name = "uk_im_feedback_ack_user", columnNames = {"feedback_id", "acknowledged_by_user_id"}))
public class IndustryMentorFeedbackAcknowledgement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "feedback_id", nullable = false)
    private Long feedbackId;

    @Column(name = "acknowledged_by_user_id", nullable = false)
    private Long acknowledgedByUserId;

    @Column(name = "acknowledged_at", nullable = false)
    private Instant acknowledgedAt;

    protected IndustryMentorFeedbackAcknowledgement() {}

    public IndustryMentorFeedbackAcknowledgement(Long feedbackId, Long acknowledgedByUserId, Instant acknowledgedAt) {
        this.feedbackId = feedbackId;
        this.acknowledgedByUserId = acknowledgedByUserId;
        this.acknowledgedAt = acknowledgedAt;
    }

    public Long getId() { return id; }
    public Long getFeedbackId() { return feedbackId; }
    public Long getAcknowledgedByUserId() { return acknowledgedByUserId; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
}
