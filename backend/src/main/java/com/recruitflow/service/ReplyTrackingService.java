package com.recruitflow.service;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.EmailHistory;
import com.recruitflow.entity.Recruiter;
import com.recruitflow.entity.Reply;
import com.recruitflow.exception.ResourceNotFoundException;
import com.recruitflow.integration.gmail.GmailImapService;
import com.recruitflow.repository.EmailHistoryRepository;
import com.recruitflow.repository.RecruiterRepository;
import com.recruitflow.repository.ReplyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class ReplyTrackingService {

    private final ReplyRepository replyRepo;
    private final EmailHistoryRepository emailHistoryRepo;
    private final RecruiterRepository recruiterRepo;
    private final SettingsService settingsService;
    private final GmailImapService imapService;

    public ReplyTrackingService(
            ReplyRepository replyRepo,
            EmailHistoryRepository emailHistoryRepo,
            RecruiterRepository recruiterRepo,
            SettingsService settingsService,
            GmailImapService imapService
    ) {
        this.replyRepo = replyRepo;
        this.emailHistoryRepo = emailHistoryRepo;
        this.recruiterRepo = recruiterRepo;
        this.settingsService = settingsService;
        this.imapService = imapService;
    }

    public record SyncSummary(
            boolean imapConnected,
            int scannedMessages,
            int newRepliesMatched,
            String message,
            List<ApiDtos.ReplyResponse> replies
    ) {}

    @Transactional(readOnly = true)
    public List<ApiDtos.ReplyResponse> listAll() {
        return replyRepo.findAllByOrderByReceivedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SyncSummary syncFromGmailImap() {
        Instant oldestUnreplied = emailHistoryRepo.findOldestUnrepliedSentAt()
                .orElse(Instant.now().minus(30, ChronoUnit.DAYS));

        String email = settingsService.getRawValue(SettingsService.KEY_GMAIL_EMAIL, "");
        String password = settingsService.getRawValue(SettingsService.KEY_GMAIL_APP_PASSWORD, "");

        GmailImapService.ImapSyncOutcome outcome = imapService.fetchInboxSince(email, password, oldestUnreplied);
        if (!outcome.connected()) {
            return new SyncSummary(false, 0, 0, outcome.statusMessage(), listAll());
        }

        int matched = 0;
        for (GmailImapService.IncomingEmailRecord incoming : outcome.fetchedMessages()) {
            if (replyRepo.existsByImapMessageId(incoming.imapMessageId())) {
                continue;
            }
            List<EmailHistory> matchingOutreach = emailHistoryRepo.findByRecruiterEmailIgnoreCase(incoming.senderEmail());
            for (EmailHistory eh : matchingOutreach) {
                if (eh.getStatus() != EmailHistory.Status.SENT) continue;

                Reply r = new Reply();
                r.setEmailHistory(eh);
                r.setRecruiter(eh.getRecruiter());
                r.setSenderEmail(incoming.senderEmail());
                r.setSenderName(incoming.senderName());
                r.setSubject(incoming.subject());
                r.setSnippet(incoming.snippet());
                r.setBodyPreview(incoming.snippet());
                r.setImapMessageId(incoming.imapMessageId());
                r.setInReplyTo(incoming.inReplyTo());
                r.setReceivedAt(incoming.receivedAt());
                r.setSyncedAt(Instant.now());
                replyRepo.save(r);

                eh.setReplied(true);
                eh.setRepliedAt(incoming.receivedAt());
                emailHistoryRepo.save(eh);

                Recruiter recruiter = eh.getRecruiter();
                recruiter.setOutreachStatus(Recruiter.OutreachStatus.REPLIED);
                recruiterRepo.save(recruiter);
                matched++;
                break;
            }
        }

        return new SyncSummary(
                true,
                outcome.fetchedMessages().size(),
                matched,
                outcome.statusMessage() + " | Matched " + matched + " new recruiter replies.",
                listAll()
        );
    }

    /**
     * Records a simulated/manual reply when testing without live Gmail IMAP access.
     */
    @Transactional
    public ApiDtos.ReplyResponse recordManualReply(Long emailHistoryId, String subject, String bodyPreview) {
        EmailHistory eh = emailHistoryRepo.findById(emailHistoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Outreach record not found: " + emailHistoryId));

        Instant now = Instant.now();
        Reply r = new Reply();
        r.setEmailHistory(eh);
        r.setRecruiter(eh.getRecruiter());
        r.setSenderEmail(eh.getRecruiterEmail());
        r.setSenderName(eh.getRecruiterName());
        r.setSubject(subject != null && !subject.isBlank() ? subject : "Re: " + eh.getSubject());
        r.setSnippet(bodyPreview != null && bodyPreview.length() > 140 ? bodyPreview.substring(0, 140) + "..." : bodyPreview);
        r.setBodyPreview(bodyPreview);
        r.setImapMessageId("<manual-" + UUID.randomUUID() + "@recruitflow.local>");
        r.setInReplyTo(eh.getSmtpMessageId());
        r.setReceivedAt(now);
        r.setSyncedAt(now);
        Reply saved = replyRepo.save(r);

        eh.setReplied(true);
        eh.setRepliedAt(now);
        emailHistoryRepo.save(eh);

        Recruiter rec = eh.getRecruiter();
        rec.setOutreachStatus(Recruiter.OutreachStatus.REPLIED);
        recruiterRepo.save(rec);

        return toResponse(saved);
    }

    public ApiDtos.ReplyResponse toResponse(Reply r) {
        return new ApiDtos.ReplyResponse(
                r.getId(),
                r.getEmailHistory().getId(),
                r.getEmailHistory().getCandidate().getId(),
                r.getEmailHistory().getCandidate().getName(),
                r.getRecruiter().getId(),
                r.getRecruiter().getName(),
                r.getSenderEmail(),
                r.getSenderName(),
                r.getEmailHistory().getSubject(),
                r.getSubject(),
                r.getSnippet(),
                r.getBodyPreview(),
                r.getImapMessageId(),
                r.getInReplyTo(),
                r.getReceivedAt(),
                r.getSyncedAt()
        );
    }
}
