package com.recruitflow.service;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.*;
import com.recruitflow.exception.DuplicateResourceException;
import com.recruitflow.exception.ResourceNotFoundException;
import com.recruitflow.integration.gemini.GeminiClientService;
import com.recruitflow.integration.gmail.GmailSmtpService;
import com.recruitflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class OutreachService {

    private final EmailHistoryRepository emailHistoryRepo;
    private final JobPostRepository jobPostRepo;
    private final RecruiterRepository recruiterRepo;
    private final ResumeRepository resumeRepo;
    private final CandidateService candidateService;
    private final SettingsService settingsService;
    private final StrictFilterService strictFilterService;
    private final GeminiClientService geminiClient;
    private final GmailSmtpService gmailSmtp;
    private final JsonHelper jsonHelper;

    public OutreachService(
            EmailHistoryRepository emailHistoryRepo,
            JobPostRepository jobPostRepo,
            RecruiterRepository recruiterRepo,
            ResumeRepository resumeRepo,
            CandidateService candidateService,
            SettingsService settingsService,
            StrictFilterService strictFilterService,
            GeminiClientService geminiClient,
            GmailSmtpService gmailSmtp,
            JsonHelper jsonHelper
    ) {
        this.emailHistoryRepo = emailHistoryRepo;
        this.jobPostRepo = jobPostRepo;
        this.recruiterRepo = recruiterRepo;
        this.resumeRepo = resumeRepo;
        this.candidateService = candidateService;
        this.settingsService = settingsService;
        this.strictFilterService = strictFilterService;
        this.geminiClient = geminiClient;
        this.gmailSmtp = gmailSmtp;
        this.jsonHelper = jsonHelper;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.EmailHistoryResponse> listHistory(Long candidateId, EmailHistory.Status status) {
        return emailHistoryRepo.filterHistory(candidateId, status, null, null).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ApiDtos.EmailHistoryResponse prepareDraft(ApiDtos.OutreachPrepareRequest req) {
        Candidate candidate = candidateService.findEntity(req.candidateId());
        JobPost jobPost = jobPostRepo.findById(req.jobPostId())
                .orElseThrow(() -> new ResourceNotFoundException("Job post not found: " + req.jobPostId()));

        String recruiterEmail = jobPost.getRecruiterEmail();
        if (recruiterEmail == null || recruiterEmail.isBlank()) {
            throw new IllegalArgumentException("Selected job post does not have a valid recruiter email address.");
        }
        String normalizedEmail = recruiterEmail.trim().toLowerCase(Locale.ROOT);

        if (emailHistoryRepo.existsByCandidateIdAndRecruiterEmailIgnoreCase(candidate.getId(), normalizedEmail)) {
            throw new DuplicateResourceException("Outreach already queued or sent for candidate "
                    + candidate.getName() + " to recruiter " + normalizedEmail);
        }

        Recruiter recruiter = recruiterRepo.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> {
                    Recruiter created = new Recruiter();
                    created.setName(jobPost.getRecruiterName() != null ? jobPost.getRecruiterName() : normalizedEmail);
                    created.setEmail(normalizedEmail);
                    created.setCompanyName(jobPost.getCompanyName());
                    created.setJobRole(jobPost.getJobRole());
                    created.setJobDescription(jobPost.getJobDescription());
                    created.setLinkedinProfileUrl(jobPost.getRecruiterLinkedinUrl());
                    created.setLastPostUrl(jobPost.getPostUrl());
                    created.setEmailVerifiedStatus(strictFilterService.isValidEmailSyntax(normalizedEmail)
                            ? Recruiter.EmailVerificationStatus.VALID
                            : Recruiter.EmailVerificationStatus.INVALID);
                    created.setDemoData(jobPost.isDemoData());
                    return recruiterRepo.save(created);
                });

        Resume resume = resolveAttachmentResume(candidate.getId(), req.resumeId(), jobPost.getId());
        List<String> actualSkills = jsonHelper.fromJsonList(candidate.getTechnicalSkillsJson());
        List<String> topThree = strictFilterService.selectTopThreeCandidateSkills(jobPost.getJobDescription(), actualSkills);

        String apiKey = settingsService.getRawValue(SettingsService.KEY_GEMINI_API_KEY, "");
        String model = settingsService.getRawValue(SettingsService.KEY_GEMINI_MODEL, "gemini-2.0-flash");
        String aiHook = geminiClient.generateEmailHook(
                apiKey, model, candidate.getName(), candidate.getExperience(),
                topThree, jobPost.getJobRole(), jobPost.getJobDescription()
        );

        String subject = String.format("Application for %s | %s (%s)",
                jobPost.getJobRole(),
                candidate.getName(),
                candidate.getWorkAuth() != null ? candidate.getWorkAuth() : "Available");

        String body = buildEmailBody(candidate, recruiter, jobPost, aiHook, topThree);
        String cc = buildCcList(candidate, req.ccEmails());
        String bcc = (req.bccEmails() != null && !req.bccEmails().isBlank())
                ? req.bccEmails().trim()
                : settingsService.getRawValue(SettingsService.KEY_OUTREACH_ADMIN_BCC, "");

        String attachmentFilename = gmailSmtp.sanitizeAttachmentName(
                candidate.getName().replaceAll("\\s+", "_") + "_Resume_" + Instant.now().getEpochSecond() + ".pdf"
        );
        String attachmentPath = resolveResumeFilePath(resume);

        EmailHistory.SendMode sendMode = "LIVE".equalsIgnoreCase(req.mode())
                ? EmailHistory.SendMode.LIVE
                : EmailHistory.SendMode.TEST;

        EmailHistory eh = new EmailHistory();
        eh.setCandidate(candidate);
        eh.setRecruiter(recruiter);
        eh.setJobPost(jobPost);
        eh.setResume(resume);
        eh.setRecruiterName(recruiter.getName());
        eh.setRecruiterEmail(normalizedEmail);
        eh.setRoleApplied(jobPost.getJobRole());
        eh.setPostUrl(jobPost.getPostUrl());
        eh.setSubject(subject);
        eh.setBodyText(body);
        eh.setMatchedKeywordsJson(jsonHelper.toJson(topThree));
        eh.setAiHook(aiHook);
        eh.setCcEmails(cc);
        eh.setBccEmails(bcc);
        eh.setAttachmentFilename(attachmentFilename);
        eh.setAttachmentPath(attachmentPath);
        eh.setSendMode(sendMode);
        eh.setStatus(EmailHistory.Status.PENDING_APPROVAL);

        return toResponse(emailHistoryRepo.save(eh));
    }

    @Transactional
    public List<ApiDtos.EmailHistoryResponse> approveAndSend(ApiDtos.OutreachSendRequest req) {
        if (req.approved() == null || !req.approved()) {
            throw new IllegalArgumentException("Manual operator approval is required before dispatching outreach emails.");
        }
        int dailyLimit = settingsService.getIntValue(SettingsService.KEY_OUTREACH_DAILY_LIMIT, 30);
        int delaySec = settingsService.getIntValue(SettingsService.KEY_OUTREACH_DELAY_SECONDS, 3);
        long sentToday = emailHistoryRepo.countSentSince(Instant.now().minus(24, ChronoUnit.HOURS));

        String gmailEmail = settingsService.getRawValue(SettingsService.KEY_GMAIL_EMAIL, "");
        String gmailPassword = settingsService.getRawValue(SettingsService.KEY_GMAIL_APP_PASSWORD, "");
        boolean liveMode = "LIVE".equalsIgnoreCase(req.mode());

        List<ApiDtos.EmailHistoryResponse> results = new ArrayList<>();
        for (int i = 0; i < req.emailHistoryIds().size(); i++) {
            Long id = req.emailHistoryIds().get(i);
            EmailHistory eh = emailHistoryRepo.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Outreach record not found: " + id));

            if (eh.getStatus() == EmailHistory.Status.SENT) {
                results.add(toResponse(eh));
                continue;
            }
            if (sentToday >= dailyLimit) {
                eh.setStatus(EmailHistory.Status.FAILED);
                eh.setErrorMessage("Daily outreach limit reached (" + dailyLimit + " emails/24h).");
                results.add(toResponse(emailHistoryRepo.save(eh)));
                continue;
            }

            if (liveMode && i > 0 && delaySec > 0) {
                try {
                    Thread.sleep(Math.min(delaySec, 10) * 1000L);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }

            Path attachment = eh.getAttachmentPath() != null ? Paths.get(eh.getAttachmentPath()) : null;
            GmailSmtpService.SendResult sendResult = gmailSmtp.sendEmail(
                    gmailEmail,
                    gmailPassword,
                    eh.getRecruiterEmail(),
                    eh.getCcEmails(),
                    eh.getBccEmails(),
                    eh.getSubject(),
                    eh.getBodyText(),
                    attachment,
                    eh.getAttachmentFilename(),
                    null,
                    null,
                    liveMode
            );

            eh.setSendMode(liveMode ? EmailHistory.SendMode.LIVE : EmailHistory.SendMode.TEST);
            if (sendResult.success()) {
                eh.setStatus(EmailHistory.Status.SENT);
                eh.setSmtpMessageId(sendResult.messageId());
                eh.setSentAt(Instant.now());
                eh.setErrorMessage(null);
                sentToday++;

                Recruiter r = eh.getRecruiter();
                r.setOutreachStatus(Recruiter.OutreachStatus.SENT);
                recruiterRepo.save(r);

                if (eh.getJobPost() != null) {
                    JobPost jp = eh.getJobPost();
                    jp.setStatus(JobPost.Status.PROCESSED);
                    jobPostRepo.save(jp);
                }
            } else {
                eh.setStatus(EmailHistory.Status.FAILED);
                eh.setErrorMessage(sendResult.errorMessage());
                Recruiter r = eh.getRecruiter();
                r.setOutreachStatus(Recruiter.OutreachStatus.FAILED);
                recruiterRepo.save(r);
            }

            results.add(toResponse(emailHistoryRepo.save(eh)));
        }
        return results;
    }

    private Resume resolveAttachmentResume(Long candidateId, Long resumeId, Long jobPostId) {
        if (resumeId != null) {
            return resumeRepo.findById(resumeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + resumeId));
        }
        List<Resume> candidateResumes = resumeRepo.findByCandidateIdOrderByCreatedAtDesc(candidateId);
        return candidateResumes.stream()
                .filter(r -> r.getJobPost() != null && r.getJobPost().getId().equals(jobPostId)
                        && r.getApprovalStatus() == Resume.ApprovalStatus.APPROVED)
                .findFirst()
                .or(() -> candidateResumes.stream()
                        .filter(r -> r.getApprovalStatus() == Resume.ApprovalStatus.APPROVED)
                        .findFirst())
                .or(() -> candidateResumes.stream().filter(Resume::isDefaultResume).findFirst())
                .or(() -> candidateResumes.stream().findFirst())
                .orElse(null);
    }

    private String resolveResumeFilePath(Resume resume) {
        if (resume == null) return null;
        if (resume.getCustomizedPdfPath() != null) return resume.getCustomizedPdfPath();
        return resume.getStoragePath();
    }

    private String buildCcList(Candidate candidate, String explicitCc) {
        Set<String> ccs = new LinkedHashSet<>();
        if (explicitCc != null && !explicitCc.isBlank()) {
            Arrays.stream(explicitCc.split(",")).map(String::trim).filter(s -> !s.isEmpty()).forEach(ccs::add);
        }
        if (candidate.getEmail() != null && !candidate.getEmail().isBlank()) {
            ccs.add(candidate.getEmail().trim());
        }
        if (candidate.getTeamLeadEmail() != null && !candidate.getTeamLeadEmail().isBlank()) {
            ccs.add(candidate.getTeamLeadEmail().trim());
        }
        String defaultCc = settingsService.getRawValue(SettingsService.KEY_OUTREACH_DEFAULT_CC, "");
        if (!defaultCc.isBlank()) {
            Arrays.stream(defaultCc.split(",")).map(String::trim).filter(s -> !s.isEmpty()).forEach(ccs::add);
        }
        return String.join(", ", ccs);
    }

    private String buildEmailBody(
            Candidate c,
            Recruiter r,
            JobPost jp,
            String aiHook,
            List<String> topThree
    ) {
        String greeting = r.getName() != null && !r.getName().isBlank() ? r.getName().split("\\s+")[0] : "Hiring Team";
        return """
                Hi %s,

                I hope you are doing well. I came across your recent LinkedIn post regarding the %s opportunity%s and wanted to share my profile for consideration.

                %s

                Key Snapshot:
                - Candidate: %s
                - Experience: %s
                - Core Stack: %s
                - Location & Relocation: %s (Relocation: %s)
                - Work Authorization: %s | Availability: %s
                - LinkedIn: %s

                I have attached my tailored resume for your review. Please let me know a convenient time to connect and discuss next steps.

                Best regards,
                %s
                %s | %s
                """.formatted(
                greeting,
                jp.getJobRole(),
                jp.getCompanyName() != null && !jp.getCompanyName().isBlank() ? " at " + jp.getCompanyName() : "",
                aiHook,
                c.getName(),
                c.getExperience() != null ? c.getExperience() : "Senior Level",
                topThree.isEmpty() ? c.getPrimaryRole() : String.join(", ", topThree),
                c.getLocation() != null ? c.getLocation() : "United States",
                c.getRelocation() != null ? c.getRelocation() : "Open",
                c.getWorkAuth() != null ? c.getWorkAuth() : "Authorized",
                c.getAvailability() != null ? c.getAvailability() : "Immediate",
                c.getLinkedinUrl() != null ? c.getLinkedinUrl() : "Available on request",
                c.getName(),
                c.getPhone() != null ? c.getPhone() : "",
                c.getEmail()
        );
    }

    public ApiDtos.EmailHistoryResponse toResponse(EmailHistory e) {
        return new ApiDtos.EmailHistoryResponse(
                e.getId(),
                e.getCandidate().getId(),
                e.getCandidate().getName(),
                e.getRecruiter().getId(),
                e.getRecruiterName(),
                e.getRecruiterEmail(),
                e.getJobPost() != null ? e.getJobPost().getId() : null,
                e.getResume() != null ? e.getResume().getId() : null,
                e.getRoleApplied(),
                e.getPostUrl(),
                e.getSubject(),
                e.getBodyText(),
                jsonHelper.fromJsonList(e.getMatchedKeywordsJson()),
                e.getAiHook(),
                e.getCcEmails(),
                e.getBccEmails(),
                e.getAttachmentFilename(),
                e.getSendMode(),
                e.getStatus(),
                e.getErrorMessage(),
                e.getSmtpMessageId(),
                e.getFollowupCount(),
                e.getLastFollowupAt(),
                e.isReplied(),
                e.getRepliedAt(),
                e.getSentAt(),
                e.getCreatedAt()
        );
    }
}
