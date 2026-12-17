package com.recruitflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "resumes", indexes = {
        @Index(name = "idx_resumes_candidate", columnList = "candidate_id"),
        @Index(name = "idx_resumes_approval_status", columnList = "approval_status")
})
public class Resume extends BaseTimestampEntity {

    public enum ApprovalStatus {
        ORIGINAL,
        DRAFT,
        APPROVED,
        REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @Column(name = "version_label", nullable = false, length = 150)
    private String versionLabel;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "file_type", nullable = false, length = 16)
    private String fileType;

    @Column(name = "storage_path", nullable = false, length = 600)
    private String storagePath;

    @Column(name = "extracted_summary", columnDefinition = "TEXT")
    private String extractedSummary;

    @Column(name = "extracted_experience_json", columnDefinition = "TEXT")
    private String extractedExperienceJson;

    @Column(name = "extracted_skills_json", columnDefinition = "TEXT")
    private String extractedSkillsJson;

    @Column(name = "is_default", nullable = false)
    private boolean defaultResume = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customized_from_resume_id")
    private Resume customizedFromResume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_post_id")
    private JobPost jobPost;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 32)
    private ApprovalStatus approvalStatus = ApprovalStatus.ORIGINAL;

    @Column(name = "customized_docx_path", length = 600)
    private String customizedDocxPath;

    @Column(name = "customized_pdf_path", length = 600)
    private String customizedPdfPath;

    @Column(name = "ai_provider_used", length = 64)
    private String aiProviderUsed;

    @Column(name = "ai_model_used", length = 120)
    private String aiModelUsed;

    @Column(name = "customization_notes", columnDefinition = "TEXT")
    private String customizationNotes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate candidate) { this.candidate = candidate; }
    public String getVersionLabel() { return versionLabel; }
    public void setVersionLabel(String versionLabel) { this.versionLabel = versionLabel; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
    public String getExtractedSummary() { return extractedSummary; }
    public void setExtractedSummary(String extractedSummary) { this.extractedSummary = extractedSummary; }
    public String getExtractedExperienceJson() { return extractedExperienceJson; }
    public void setExtractedExperienceJson(String extractedExperienceJson) { this.extractedExperienceJson = extractedExperienceJson; }
    public String getExtractedSkillsJson() { return extractedSkillsJson; }
    public void setExtractedSkillsJson(String extractedSkillsJson) { this.extractedSkillsJson = extractedSkillsJson; }
    public boolean isDefaultResume() { return defaultResume; }
    public void setDefaultResume(boolean defaultResume) { this.defaultResume = defaultResume; }
    public Resume getCustomizedFromResume() { return customizedFromResume; }
    public void setCustomizedFromResume(Resume customizedFromResume) { this.customizedFromResume = customizedFromResume; }
    public JobPost getJobPost() { return jobPost; }
    public void setJobPost(JobPost jobPost) { this.jobPost = jobPost; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public String getCustomizedDocxPath() { return customizedDocxPath; }
    public void setCustomizedDocxPath(String customizedDocxPath) { this.customizedDocxPath = customizedDocxPath; }
    public String getCustomizedPdfPath() { return customizedPdfPath; }
    public void setCustomizedPdfPath(String customizedPdfPath) { this.customizedPdfPath = customizedPdfPath; }
    public String getAiProviderUsed() { return aiProviderUsed; }
    public void setAiProviderUsed(String aiProviderUsed) { this.aiProviderUsed = aiProviderUsed; }
    public String getAiModelUsed() { return aiModelUsed; }
    public void setAiModelUsed(String aiModelUsed) { this.aiModelUsed = aiModelUsed; }
    public String getCustomizationNotes() { return customizationNotes; }
    public void setCustomizationNotes(String customizationNotes) { this.customizationNotes = customizationNotes; }
}
