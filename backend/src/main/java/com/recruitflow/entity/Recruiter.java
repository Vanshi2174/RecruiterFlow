package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "recruiters", uniqueConstraints = {
        @UniqueConstraint(name = "uk_recruiters_email", columnNames = "email")
}, indexes = {
        @Index(name = "idx_recruiters_outreach_status", columnList = "outreach_status"),
        @Index(name = "idx_recruiters_verified_status", columnList = "email_verified_status")
})
public class Recruiter extends BaseTimestampEntity {

    public enum EmailVerificationStatus {
        VALID,
        UNVERIFIED,
        INVALID
    }

    public enum OutreachStatus {
        PENDING,
        SENT,
        FAILED,
        MISMATCHED_ROLE,
        REPLIED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(name = "company_name", length = 180)
    private String companyName;

    @Column(name = "job_role", length = 180)
    private String jobRole;

    @Column(name = "job_description", columnDefinition = "TEXT")
    private String jobDescription;

    @Column(name = "linkedin_profile_url", length = 500)
    private String linkedinProfileUrl;

    @Column(name = "last_post_url", length = 700)
    private String lastPostUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_verified_status", nullable = false, length = 32)
    private EmailVerificationStatus emailVerifiedStatus = EmailVerificationStatus.UNVERIFIED;

    @Enumerated(EnumType.STRING)
    @Column(name = "outreach_status", nullable = false, length = 32)
    private OutreachStatus outreachStatus = OutreachStatus.PENDING;

    @Column(name = "discovered_at", nullable = false)
    private Instant discoveredAt = Instant.now();

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "is_demo_data", nullable = false)
    private boolean demoData = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getJobRole() { return jobRole; }
    public void setJobRole(String jobRole) { this.jobRole = jobRole; }
    public String getJobDescription() { return jobDescription; }
    public void setJobDescription(String jobDescription) { this.jobDescription = jobDescription; }
    public String getLinkedinProfileUrl() { return linkedinProfileUrl; }
    public void setLinkedinProfileUrl(String linkedinProfileUrl) { this.linkedinProfileUrl = linkedinProfileUrl; }
    public String getLastPostUrl() { return lastPostUrl; }
    public void setLastPostUrl(String lastPostUrl) { this.lastPostUrl = lastPostUrl; }
    public EmailVerificationStatus getEmailVerifiedStatus() { return emailVerifiedStatus; }
    public void setEmailVerifiedStatus(EmailVerificationStatus emailVerifiedStatus) { this.emailVerifiedStatus = emailVerifiedStatus; }
    public OutreachStatus getOutreachStatus() { return outreachStatus; }
    public void setOutreachStatus(OutreachStatus outreachStatus) { this.outreachStatus = outreachStatus; }
    public Instant getDiscoveredAt() { return discoveredAt; }
    public void setDiscoveredAt(Instant discoveredAt) { this.discoveredAt = discoveredAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isDemoData() { return demoData; }
    public void setDemoData(boolean demoData) { this.demoData = demoData; }
}
