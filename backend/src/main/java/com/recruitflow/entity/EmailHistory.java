package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "email_history", uniqueConstraints = {
        @UniqueConstraint(name = "uk_email_candidate_recruiter", columnNames = {"candidate_id", "recruiter_email"})
}, indexes = {
        @Index(name = "idx_email_status", columnList = "status"),
        @Index(name = "idx_email_replied", columnList = "replied"),
        @Index(name = "idx_email_sent_at", columnList = "sent_at")
})
public class EmailHistory extends BaseTimestampEntity {

    public enum Status {
        PENDING_APPROVAL,
        SENT,
        FAILED
    }

    public enum SendMode {
        TEST,
        LIVE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private Recruiter recruiter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_post_id")
    private JobPost jobPost;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
    private Resume resume;

    @Column(name = "recruiter_name", length = 150)
    private String recruiterName;

    @Column(name = "recruiter_email", nullable = false, length = 180)
    private String recruiterEmail;

    @Column(name = "role_applied", length = 180)
    private String roleApplied;

    @Column(name = "post_url", length = 700)
    private String postUrl;

    @Column(nullable = false, length = 500)
    private String subject;

    @Column(name = "body_text", nullable = false, columnDefinition = "TEXT")
    private String bodyText;

    @Column(name = "body_html", columnDefinition = "TEXT")
    private String bodyHtml;

    @Column(name = "matched_keywords_json", columnDefinition = "TEXT")
    private String matchedKeywordsJson = "[]";

    @Column(name = "ai_hook", columnDefinition = "TEXT")
    private String aiHook;

    @Column(name = "cc_emails", length = 500)
    private String ccEmails;

    @Column(name = "bcc_emails", length = 500)
    private String bccEmails;

    @Column(name = "attachment_filename", length = 255)
    private String attachmentFilename;

    @Column(name = "attachment_path", length = 600)
    private String attachmentPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "send_mode", nullable = false, length = 16)
    private SendMode sendMode = SendMode.TEST;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status = Status.PENDING_APPROVAL;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "smtp_message_id", length = 255)
    private String smtpMessageId;

    @Column(name = "followup_count", nullable = false)
    private int followupCount = 0;

    @Column(name = "last_followup_at")
    private Instant lastFollowupAt;

    @Column(nullable = false)
    private boolean replied = false;

    @Column(name = "replied_at")
    private Instant repliedAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate candidate) { this.candidate = candidate; }
    public Recruiter getRecruiter() { return recruiter; }
    public void setRecruiter(Recruiter recruiter) { this.recruiter = recruiter; }
    public JobPost getJobPost() { return jobPost; }
    public void setJobPost(JobPost jobPost) { this.jobPost = jobPost; }
    public Resume getResume() { return resume; }
    public void setResume(Resume resume) { this.resume = resume; }
    public String getRecruiterName() { return recruiterName; }
    public void setRecruiterName(String recruiterName) { this.recruiterName = recruiterName; }
    public String getRecruiterEmail() { return recruiterEmail; }
    public void setRecruiterEmail(String recruiterEmail) { this.recruiterEmail = recruiterEmail; }
    public String getRoleApplied() { return roleApplied; }
    public void setRoleApplied(String roleApplied) { this.roleApplied = roleApplied; }
    public String getPostUrl() { return postUrl; }
    public void setPostUrl(String postUrl) { this.postUrl = postUrl; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getBodyText() { return bodyText; }
    public void setBodyText(String bodyText) { this.bodyText = bodyText; }
    public String getBodyHtml() { return bodyHtml; }
    public void setBodyHtml(String bodyHtml) { this.bodyHtml = bodyHtml; }
    public String getMatchedKeywordsJson() { return matchedKeywordsJson; }
    public void setMatchedKeywordsJson(String matchedKeywordsJson) { this.matchedKeywordsJson = matchedKeywordsJson; }
    public String getAiHook() { return aiHook; }
    public void setAiHook(String aiHook) { this.aiHook = aiHook; }
    public String getCcEmails() { return ccEmails; }
    public void setCcEmails(String ccEmails) { this.ccEmails = ccEmails; }
    public String getBccEmails() { return bccEmails; }
    public void setBccEmails(String bccEmails) { this.bccEmails = bccEmails; }
    public String getAttachmentFilename() { return attachmentFilename; }
    public void setAttachmentFilename(String attachmentFilename) { this.attachmentFilename = attachmentFilename; }
    public String getAttachmentPath() { return attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }
    public SendMode getSendMode() { return sendMode; }
    public void setSendMode(SendMode sendMode) { this.sendMode = sendMode; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getSmtpMessageId() { return smtpMessageId; }
    public void setSmtpMessageId(String smtpMessageId) { this.smtpMessageId = smtpMessageId; }
    public int getFollowupCount() { return followupCount; }
    public void setFollowupCount(int followupCount) { this.followupCount = followupCount; }
    public Instant getLastFollowupAt() { return lastFollowupAt; }
    public void setLastFollowupAt(Instant lastFollowupAt) { this.lastFollowupAt = lastFollowupAt; }
    public boolean isReplied() { return replied; }
    public void setReplied(boolean replied) { this.replied = replied; }
    public Instant getRepliedAt() { return repliedAt; }
    public void setRepliedAt(Instant repliedAt) { this.repliedAt = repliedAt; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
}
