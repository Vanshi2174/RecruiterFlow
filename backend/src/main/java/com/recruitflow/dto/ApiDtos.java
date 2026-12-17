package com.recruitflow.dto;

import com.recruitflow.entity.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ApiDtos {

    private ApiDtos() {}

    public record CandidateRequest(
            String candidateKey,
            @NotBlank String name,
            @NotBlank @Email String email,
            String phone,
            String linkedinUrl,
            String location,
            String relocation,
            String workAuth,
            String availability,
            String experience,
            @NotBlank String primaryRole,
            List<String> targetRoles,
            List<String> exclusionKeywords,
            List<String> technicalSkills,
            String customizerStrategy,
            String teamLeadEmail,
            Boolean active
    ) {}

    public record CandidateResponse(
            Long id,
            String candidateKey,
            String name,
            String email,
            String phone,
            String linkedinUrl,
            String location,
            String relocation,
            String workAuth,
            String availability,
            String experience,
            String primaryRole,
            List<String> targetRoles,
            List<String> exclusionKeywords,
            List<String> technicalSkills,
            String customizerStrategy,
            String teamLeadEmail,
            boolean active,
            List<ResumeResponse> resumes,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ResumeResponse(
            Long id,
            Long candidateId,
            String candidateName,
            String versionLabel,
            String originalFilename,
            String fileType,
            boolean defaultResume,
            Long customizedFromResumeId,
            Long jobPostId,
            String jobRole,
            Resume.ApprovalStatus approvalStatus,
            String extractedSummary,
            List<String> extractedExperience,
            List<String> extractedSkills,
            boolean hasDocxOutput,
            boolean hasPdfOutput,
            String aiProviderUsed,
            String aiModelUsed,
            String customizationNotes,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ResumeCustomizeRequest(
            Long candidateId,
            Long baseResumeId,
            Long jobPostId,
            String customJobRole,
            String customJobDescription
    ) {}

    public record JobDiscoveryRequest(
            Long candidateId,
            List<String> keywords,
            boolean preferDemoFallback
    ) {}

    public record JobPostResponse(
            Long id,
            Long candidateId,
            String candidateName,
            String postUrl,
            String recruiterName,
            String recruiterLinkedinUrl,
            String recruiterEmail,
            String companyName,
            String jobRole,
            String searchKeyword,
            String jobDescription,
            String locationDetected,
            JobPost.Status status,
            String rejectionReason,
            boolean demoData,
            Instant discoveredAt
    ) {}

    public record JobStatusUpdateRequest(
            JobPost.Status status,
            String rejectionReason
    ) {}

    public record RecruiterUpdateRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            String companyName,
            String jobRole,
            String jobDescription,
            String linkedinProfileUrl,
            String lastPostUrl,
            Recruiter.EmailVerificationStatus emailVerifiedStatus,
            Recruiter.OutreachStatus outreachStatus,
            String notes
    ) {}

    public record RecruiterResponse(
            Long id,
            String name,
            String email,
            String companyName,
            String jobRole,
            String jobDescription,
            String linkedinProfileUrl,
            String lastPostUrl,
            Recruiter.EmailVerificationStatus emailVerifiedStatus,
            Recruiter.OutreachStatus outreachStatus,
            Instant discoveredAt,
            String notes,
            boolean demoData
    ) {}

    public record OutreachPrepareRequest(
            Long candidateId,
            Long jobPostId,
            Long resumeId,
            String mode,
            String ccEmails,
            String bccEmails
    ) {}

    public record OutreachSendRequest(
            List<Long> emailHistoryIds,
            String mode,
            Boolean approved
    ) {}

    public record EmailHistoryResponse(
            Long id,
            Long candidateId,
            String candidateName,
            Long recruiterId,
            String recruiterName,
            String recruiterEmail,
            Long jobPostId,
            Long resumeId,
            String roleApplied,
            String postUrl,
            String subject,
            String bodyText,
            List<String> matchedKeywords,
            String aiHook,
            String ccEmails,
            String bccEmails,
            String attachmentFilename,
            EmailHistory.SendMode sendMode,
            EmailHistory.Status status,
            String errorMessage,
            String smtpMessageId,
            int followupCount,
            Instant lastFollowupAt,
            boolean replied,
            Instant repliedAt,
            Instant sentAt,
            Instant createdAt
    ) {}

    public record FollowUpPrepareRequest(
            Long emailHistoryId,
            Integer intervalDays
    ) {}

    public record FollowUpSendRequest(
            List<Long> followUpIds,
            String mode,
            Boolean approved
    ) {}

    public record FollowUpResponse(
            Long id,
            Long emailHistoryId,
            Long candidateId,
            String candidateName,
            Long recruiterId,
            String recruiterName,
            String recruiterEmail,
            int sequenceNumber,
            String subject,
            String inReplyToHeader,
            String referencesHeader,
            String aiValueProposition,
            String bodyText,
            FollowUp.Status status,
            Instant scheduledDueAt,
            Instant sentAt,
            String smtpMessageId,
            String errorMessage,
            Instant createdAt
    ) {}

    public record ReplyResponse(
            Long id,
            Long emailHistoryId,
            Long candidateId,
            String candidateName,
            Long recruiterId,
            String recruiterName,
            String senderEmail,
            String senderName,
            String originalSubject,
            String replySubject,
            String snippet,
            String bodyPreview,
            String imapMessageId,
            String inReplyTo,
            Instant receivedAt,
            Instant syncedAt
    ) {}

    public record AnalyticsResponse(
            long totalJobsDiscovered,
            long relevantJobs,
            long rejectedJobs,
            long pendingReviewJobs,
            long processedJobs,
            long recruitersCollected,
            long validEmails,
            long emailsSent,
            long failedEmails,
            long pendingOutreach,
            long followUpsDue,
            long followUpsSent,
            long repliesReceived,
            double replyRatePercent,
            long demoJobsCount,
            long liveJobsCount,
            Map<String, Long> jobsByStatus,
            Map<String, Long> outreachByStatus,
            List<CandidateStats> candidateBreakdown
    ) {}

    public record CandidateStats(
            Long candidateId,
            String candidateName,
            String primaryRole,
            long emailsSent,
            long repliesReceived,
            long followUpsSent
    ) {}

    public record SettingUpdateRequest(
            Map<String, String> settings
    ) {}

    public record IntegrationSettingDto(
            String key,
            IntegrationSetting.Category category,
            String value,
            boolean secret,
            String status,
            Instant lastVerifiedAt
    ) {}

    public record DashboardResponse(
            AnalyticsResponse analytics,
            boolean linkedinConnected,
            boolean gmailConfigured,
            boolean geminiConfigured,
            List<SearchHistoryDto> recentSearches,
            List<JobPostResponse> recentJobs,
            List<EmailHistoryResponse> recentOutreach
    ) {}

    public record SearchHistoryDto(
            Long id,
            Long candidateId,
            String candidateName,
            List<String> keywords,
            String locationFilter,
            String timeWindow,
            int totalFound,
            int relevantCount,
            int rejectedCount,
            int recruitersExtracted,
            String sourceMode,
            String status,
            Instant startedAt,
            Instant completedAt
    ) {}
}
