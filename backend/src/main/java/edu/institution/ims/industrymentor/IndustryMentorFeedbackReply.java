package edu.institution.ims.industrymentor;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "industry_mentor_feedback_replies")
public class IndustryMentorFeedbackReply {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "feedback_id", nullable = false)
    private Long feedbackId;

    @Column(name = "replied_by_user_id", nullable = false)
    private Long repliedByUserId;

    @Column(name = "replied_by_role", nullable = false, length = 30)
    private String repliedByRole;

    @Column(name = "reply_text", nullable = false, length = 2000)
    private String replyText;

    @Column(name = "replied_at", nullable = false)
    private Instant repliedAt;

    protected IndustryMentorFeedbackReply() {}

    public IndustryMentorFeedbackReply(
            Long feedbackId,
            Long repliedByUserId,
            String repliedByRole,
            String replyText,
            Instant repliedAt) {
        this.feedbackId = feedbackId;
        this.repliedByUserId = repliedByUserId;
        this.repliedByRole = repliedByRole;
        this.replyText = replyText;
        this.repliedAt = repliedAt;
    }

    public Long getId() { return id; }
    public Long getFeedbackId() { return feedbackId; }
    public Long getRepliedByUserId() { return repliedByUserId; }
    public String getRepliedByRole() { return repliedByRole; }
    public String getReplyText() { return replyText; }
    public Instant getRepliedAt() { return repliedAt; }
}
