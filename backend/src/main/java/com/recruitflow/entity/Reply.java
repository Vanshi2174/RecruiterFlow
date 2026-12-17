package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "replies", uniqueConstraints = {
        @UniqueConstraint(name = "uk_reply_imap_msg_id", columnNames = "imap_message_id")
}, indexes = {
        @Index(name = "idx_replies_sender", columnList = "sender_email"),
        @Index(name = "idx_replies_received_at", columnList = "received_at")
})
public class Reply extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "email_history_id", nullable = false)
    private EmailHistory emailHistory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private Recruiter recruiter;

    @Column(name = "sender_email", nullable = false, length = 180)
    private String senderEmail;

    @Column(name = "sender_name", length = 150)
    private String senderName;

    @Column(length = 500)
    private String subject;

    @Column(length = 1000)
    private String snippet;

    @Column(name = "body_preview", columnDefinition = "TEXT")
    private String bodyPreview;

    @Column(name = "imap_message_id", nullable = false, length = 255)
    private String imapMessageId;

    @Column(name = "in_reply_to", length = 255)
    private String inReplyTo;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public EmailHistory getEmailHistory() { return emailHistory; }
    public void setEmailHistory(EmailHistory emailHistory) { this.emailHistory = emailHistory; }
    public Recruiter getRecruiter() { return recruiter; }
    public void setRecruiter(Recruiter recruiter) { this.recruiter = recruiter; }
    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getSnippet() { return snippet; }
    public void setSnippet(String snippet) { this.snippet = snippet; }
    public String getBodyPreview() { return bodyPreview; }
    public void setBodyPreview(String bodyPreview) { this.bodyPreview = bodyPreview; }
    public String getImapMessageId() { return imapMessageId; }
    public void setImapMessageId(String imapMessageId) { this.imapMessageId = imapMessageId; }
    public String getInReplyTo() { return inReplyTo; }
    public void setInReplyTo(String inReplyTo) { this.inReplyTo = inReplyTo; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
    public Instant getSyncedAt() { return syncedAt; }
    public void setSyncedAt(Instant syncedAt) { this.syncedAt = syncedAt; }
}
