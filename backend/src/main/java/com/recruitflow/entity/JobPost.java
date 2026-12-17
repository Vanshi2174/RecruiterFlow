package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "job_posts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_job_posts_hash", columnNames = "external_post_hash")
}, indexes = {
        @Index(name = "idx_job_posts_status", columnList = "status"),
        @Index(name = "idx_job_posts_recruiter_email", columnList = "recruiter_email"),
        @Index(name = "idx_job_posts_discovered_at", columnList = "discovered_at")
})
public class JobPost extends BaseTimestampEntity {

    public enum Status {
        RELEVANT,
        REJECTED,
        PENDING_REVIEW,
        PROCESSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;

    @Column(name = "external_post_hash", nullable = false, length = 64)
    private String externalPostHash;

    @Column(name = "post_url", length = 700)
    private String postUrl;

    @Column(name = "recruiter_name", length = 150)
    private String recruiterName;

    @Column(name = "recruiter_linkedin_url", length = 500)
    private String recruiterLinkedinUrl;

    @Column(name = "recruiter_email", length = 180)
    private String recruiterEmail;

    @Column(name = "company_name", length = 180)
    private String companyName;

    @Column(name = "job_role", nullable = false, length = 180)
    private String jobRole;

    @Column(name = "search_keyword", length = 180)
    private String searchKeyword;

    @Column(name = "job_description", nullable = false, columnDefinition = "TEXT")
    private String jobDescription;

    @Column(name = "location_detected", length = 150)
    private String locationDetected;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status = Status.PENDING_REVIEW;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "is_demo_data", nullable = false)
    private boolean demoData = false;

    @Column(name = "discovered_at", nullable = false)
    private Instant discoveredAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate candidate) { this.candidate = candidate; }
    public String getExternalPostHash() { return externalPostHash; }
    public void setExternalPostHash(String externalPostHash) { this.externalPostHash = externalPostHash; }
    public String getPostUrl() { return postUrl; }
    public void setPostUrl(String postUrl) { this.postUrl = postUrl; }
    public String getRecruiterName() { return recruiterName; }
    public void setRecruiterName(String recruiterName) { this.recruiterName = recruiterName; }
    public String getRecruiterLinkedinUrl() { return recruiterLinkedinUrl; }
    public void setRecruiterLinkedinUrl(String recruiterLinkedinUrl) { this.recruiterLinkedinUrl = recruiterLinkedinUrl; }
    public String getRecruiterEmail() { return recruiterEmail; }
    public void setRecruiterEmail(String recruiterEmail) { this.recruiterEmail = recruiterEmail; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getJobRole() { return jobRole; }
    public void setJobRole(String jobRole) { this.jobRole = jobRole; }
    public String getSearchKeyword() { return searchKeyword; }
    public void setSearchKeyword(String searchKeyword) { this.searchKeyword = searchKeyword; }
    public String getJobDescription() { return jobDescription; }
    public void setJobDescription(String jobDescription) { this.jobDescription = jobDescription; }
    public String getLocationDetected() { return locationDetected; }
    public void setLocationDetected(String locationDetected) { this.locationDetected = locationDetected; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public boolean isDemoData() { return demoData; }
    public void setDemoData(boolean demoData) { this.demoData = demoData; }
    public Instant getDiscoveredAt() { return discoveredAt; }
    public void setDiscoveredAt(Instant discoveredAt) { this.discoveredAt = discoveredAt; }
}
