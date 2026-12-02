package edu.institution.ims.industrymentor;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "industry_mentor_direct_messages")
public class IndustryMentorDirectMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "industry_mentor_user_id", nullable = false)
    private Long industryMentorUserId;

    @Column(name = "sender_user_id", nullable = false)
    private Long senderUserId;

    @Column(name = "sender_role", nullable = false, length = 32)
    private String senderRole;

    @Column(name = "message_text", nullable = false, length = 2000)
    private String messageText;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "acknowledged_by_user_id")
    private Long acknowledgedByUserId;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected IndustryMentorDirectMessage() {}

    public IndustryMentorDirectMessage(
            Long industryMentorUserId,
            Long senderUserId,
            String senderRole,
            String messageText,
            Instant createdAt) {
        this.industryMentorUserId = industryMentorUserId;
        this.senderUserId = senderUserId;
        this.senderRole = senderRole;
        this.messageText = messageText;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getIndustryMentorUserId() { return industryMentorUserId; }
    public Long getSenderUserId() { return senderUserId; }
    public String getSenderRole() { return senderRole; }
    public String getMessageText() { return messageText; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getAcknowledgedByUserId() { return acknowledgedByUserId; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
    public Instant getReadAt() { return readAt; }

    public void markRead(Instant at) {
        if (this.readAt == null) {
            this.readAt = at;
        }
    }

    public void acknowledge(Long userId, Instant at) {
        if (this.acknowledgedAt == null) {
            this.acknowledgedByUserId = userId;
            this.acknowledgedAt = at;
        }
        markRead(at);
    }
}
