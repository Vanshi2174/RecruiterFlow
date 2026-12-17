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
import java.util.ArrayList;
import java.util.List;

@Service
public class FollowUpService {

    private final FollowUpRepository followUpRepo;
    private final EmailHistoryRepository emailHistoryRepo;
    private final SettingsService settingsService;
    private final StrictFilterService strictFilterService;
    private final GeminiClientService geminiClient;
    private final GmailSmtpService gmailSmtp;
    private final JsonHelper jsonHelper;

    public FollowUpService(
            FollowUpRepository followUpRepo,
            EmailHistoryRepository emailHistoryRepo,
            SettingsService settingsService,
            StrictFilterService strictFilterService,
            GeminiClientService geminiClient,
            GmailSmtpService gmailSmtp,
            JsonHelper jsonHelper
    ) {
        this.followUpRepo = followUpRepo;
        this.emailHistoryRepo = emailHistoryRepo;
        this.settingsService = settingsService;
        this.strictFilterService = strictFilterService;
        this.geminiClient = geminiClient;
        this.gmailSmtp = gmailSmtp;
        this.jsonHelper = jsonHelper;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.FollowUpResponse> listAll() {
        return followUpRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.EmailHistoryResponse> findDueCandidates(Integer overrideIntervalDays, OutreachService outreachService) {
        int days = overrideIntervalDays != null
                ? overrideIntervalDays
                : settingsService.getIntValue(SettingsService.KEY_FOLLOWUP_INTERVAL_DAYS, 7);
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);
        return emailHistoryRepo.findEligibleForFollowUp(cutoff).stream()
                .map(outreachService::toResponse)
                .toList();
    }

    @Transactional
    public ApiDtos.FollowUpResponse prepareFollowUp(ApiDtos.FollowUpPrepareRequest req) {
        EmailHistory original = emailHistoryRepo.findById(req.emailHistoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Original email history not found: " + req.emailHistoryId()));

        if (original.isReplied()) {
            throw new IllegalArgumentException("Cannot follow up: recruiter has already replied.");
        }
        int nextSeq = original.getFollowupCount() + 1;
        if (followUpRepo.existsByEmailHistoryIdAndSequenceNumber(original.getId(), nextSeq)) {
            throw new DuplicateResourceException("Follow-up #" + nextSeq + " is already prepared for email #" + original.getId());
        }

        Candidate candidate = original.getCandidate();
        Recruiter recruiter = original.getRecruiter();
        List<String> skills = jsonHelper.fromJsonList(candidate.getTechnicalSkillsJson());
        String jd = original.getJobPost() != null ? original.getJobPost().getJobDescription() : original.getRoleApplied();
        List<String> topThree = strictFilterService.selectTopThreeCandidateSkills(jd, skills);

        String apiKey = settingsService.getRawValue(SettingsService.KEY_GEMINI_API_KEY, "");
        String model = settingsService.getRawValue(SettingsService.KEY_GEMINI_MODEL, "gemini-2.0-flash");
        String valueProp = geminiClient.generateFollowUpValueProposition(
                apiKey, model, candidate.getName(), topThree, original.getRoleApplied(), jd
        );

        String threadedSubject = original.getSubject().startsWith("Re:")
                ? original.getSubject()
                : "Re: " + original.getSubject();
        String msgId = original.getSmtpMessageId() != null ? original.getSmtpMessageId() : "";
        String firstName = recruiter.getName() != null ? recruiter.getName().split("\\s+")[0] : "Hiring Team";

        String body = """
                Hi %s,

                Following up on my earlier note regarding the %s opening.

                %s

                I have re-attached my resume for quick reference. Please let me know if there is an update or if we can schedule a brief call.

                Best regards,
                %s
                %s
                """.formatted(
                firstName,
                original.getRoleApplied(),
                valueProp,
                candidate.getName(),
                candidate.getEmail()
        );

        FollowUp fu = new FollowUp();
        fu.setEmailHistory(original);
        fu.setCandidate(candidate);
        fu.setRecruiter(recruiter);
        fu.setSequenceNumber(nextSeq);
        fu.setSubject(threadedSubject);
        fu.setInReplyToHeader(msgId);
        fu.setReferencesHeader(msgId);
        fu.setAiValueProposition(valueProp);
        fu.setBodyText(body);
        fu.setAttachmentPath(original.getAttachmentPath());
        fu.setStatus(FollowUp.Status.PENDING_APPROVAL);
        fu.setScheduledDueAt(Instant.now());

        return toResponse(followUpRepo.save(fu));
    }

    @Transactional
    public List<ApiDtos.FollowUpResponse> approveAndSend(ApiDtos.FollowUpSendRequest req) {
        if (req.approved() == null || !req.approved()) {
            throw new IllegalArgumentException("Manual operator approval is required before dispatching follow-ups.");
        }
        String gmailEmail = settingsService.getRawValue(SettingsService.KEY_GMAIL_EMAIL, "");
        String gmailPassword = settingsService.getRawValue(SettingsService.KEY_GMAIL_APP_PASSWORD, "");
        boolean liveMode = "LIVE".equalsIgnoreCase(req.mode());

        List<ApiDtos.FollowUpResponse> results = new ArrayList<>();
        for (Long id : req.followUpIds()) {
            FollowUp fu = followUpRepo.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Follow-up not found: " + id));
            if (fu.getStatus() == FollowUp.Status.SENT) {
                results.add(toResponse(fu));
                continue;
            }
            EmailHistory orig = fu.getEmailHistory();
            if (orig.isReplied()) {
                fu.setStatus(FollowUp.Status.SKIPPED);
                fu.setErrorMessage("Skipped automatically because recruiter replied.");
                results.add(toResponse(followUpRepo.save(fu)));
                continue;
            }

            Path attachment = fu.getAttachmentPath() != null ? Paths.get(fu.getAttachmentPath()) : null;
            GmailSmtpService.SendResult sendResult = gmailSmtp.sendEmail(
                    gmailEmail,
                    gmailPassword,
                    orig.getRecruiterEmail(),
                    orig.getCcEmails(),
                    orig.getBccEmails(),
                    fu.getSubject(),
                    fu.getBodyText(),
                    attachment,
                    orig.getAttachmentFilename(),
                    fu.getInReplyToHeader(),
                    fu.getReferencesHeader(),
                    liveMode
            );

            if (sendResult.success()) {
                Instant now = Instant.now();
                fu.setStatus(FollowUp.Status.SENT);
                fu.setSentAt(now);
                fu.setSmtpMessageId(sendResult.messageId());
                fu.setErrorMessage(null);

                orig.setFollowupCount(orig.getFollowupCount() + 1);
                orig.setLastFollowupAt(now);
                emailHistoryRepo.save(orig);
            } else {
                fu.setStatus(FollowUp.Status.FAILED);
                fu.setErrorMessage(sendResult.errorMessage());
            }

            results.add(toResponse(followUpRepo.save(fu)));
        }
        return results;
    }

    public ApiDtos.FollowUpResponse toResponse(FollowUp f) {
        return new ApiDtos.FollowUpResponse(
                f.getId(),
                f.getEmailHistory().getId(),
                f.getCandidate().getId(),
                f.getCandidate().getName(),
                f.getRecruiter().getId(),
                f.getRecruiter().getName(),
                f.getRecruiter().getEmail(),
                f.getSequenceNumber(),
                f.getSubject(),
                f.getInReplyToHeader(),
                f.getReferencesHeader(),
                f.getAiValueProposition(),
                f.getBodyText(),
                f.getStatus(),
                f.getScheduledDueAt(),
                f.getSentAt(),
                f.getSmtpMessageId(),
                f.getErrorMessage(),
                f.getCreatedAt()
        );
    }
}
