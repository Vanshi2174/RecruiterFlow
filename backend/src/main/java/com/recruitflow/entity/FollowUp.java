package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "follow_ups", uniqueConstraints = {
        @UniqueConstraint(name = "uk_followup_email_seq", columnNames = {"email_history_id", "sequence_number"})
}, indexes = {
        @Index(name = "idx_followup_status", columnList = "status"),
        @Index(name = "idx_followup_due", columnList = "scheduled_due_at")
})
public class FollowUp extends BaseTimestampEntity {

    public enum Status {
        PENDING_APPROVAL,
        APPROVED,
        SENT,
        FAILED,
        SKIPPED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "email_history_id", nullable = false)
    private EmailHistory emailHistory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private Recruiter recruiter;

    @Column(name = "sequence_number", nullable = false)
    private int sequenceNumber = 1;

    @Column(nullable = false, length = 500)
    private String subject;

    @Column(name = "in_reply_to_header", length = 255)
    private String inReplyToHeader;

    @Column(name = "references_header", length = 1000)
    private String referencesHeader;

    @Column(name = "ai_value_proposition", columnDefinition = "TEXT")
    private String aiValueProposition;

    @Column(name = "body_text", nullable = false, columnDefinition = "TEXT")
    private String bodyText;

    @Column(name = "attachment_path", length = 600)
    private String attachmentPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status = Status.PENDING_APPROVAL;

    @Column(name = "scheduled_due_at")
    private Instant scheduledDueAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "smtp_message_id", length = 255)
    private String smtpMessageId;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public EmailHistory getEmailHistory() { return emailHistory; }
    public void setEmailHistory(EmailHistory emailHistory) { this.emailHistory = emailHistory; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate candidate) { this.candidate = candidate; }
    public Recruiter getRecruiter() { return recruiter; }
    public void setRecruiter(Recruiter recruiter) { this.recruiter = recruiter; }
    public int getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(int sequenceNumber) { this.sequenceNumber = sequenceNumber; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getInReplyToHeader() { return inReplyToHeader; }
    public void setInReplyToHeader(String inReplyToHeader) { this.inReplyToHeader = inReplyToHeader; }
    public String getReferencesHeader() { return referencesHeader; }
    public void setReferencesHeader(String referencesHeader) { this.referencesHeader = referencesHeader; }
    public String getAiValueProposition() { return aiValueProposition; }
    public void setAiValueProposition(String aiValueProposition) { this.aiValueProposition = aiValueProposition; }
    public String getBodyText() { return bodyText; }
    public void setBodyText(String bodyText) { this.bodyText = bodyText; }
    public String getAttachmentPath() { return attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getScheduledDueAt() { return scheduledDueAt; }
    public void setScheduledDueAt(Instant scheduledDueAt) { this.scheduledDueAt = scheduledDueAt; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
    public String getSmtpMessageId() { return smtpMessageId; }
    public void setSmtpMessageId(String smtpMessageId) { this.smtpMessageId = smtpMessageId; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
