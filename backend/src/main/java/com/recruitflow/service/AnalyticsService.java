package com.recruitflow.service;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.*;
import com.recruitflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AnalyticsService {

    private final JobPostRepository jobPostRepo;
    private final RecruiterRepository recruiterRepo;
    private final EmailHistoryRepository emailHistoryRepo;
    private final FollowUpRepository followUpRepo;
    private final ReplyRepository replyRepo;
    private final CandidateRepository candidateRepo;
    private final SettingsService settingsService;

    public AnalyticsService(
            JobPostRepository jobPostRepo,
            RecruiterRepository recruiterRepo,
            EmailHistoryRepository emailHistoryRepo,
            FollowUpRepository followUpRepo,
            ReplyRepository replyRepo,
            CandidateRepository candidateRepo,
            SettingsService settingsService
    ) {
        this.jobPostRepo = jobPostRepo;
        this.recruiterRepo = recruiterRepo;
        this.emailHistoryRepo = emailHistoryRepo;
        this.followUpRepo = followUpRepo;
        this.replyRepo = replyRepo;
        this.candidateRepo = candidateRepo;
        this.settingsService = settingsService;
    }

    @Transactional(readOnly = true)
    public ApiDtos.AnalyticsResponse computeAnalytics(Long candidateId, Instant fromDate, Instant toDate) {
        List<JobPost> jobs = jobPostRepo.searchJobs(null, candidateId, fromDate, toDate, null);
        List<EmailHistory> emails = emailHistoryRepo.filterHistory(candidateId, null, fromDate, toDate);
        List<Recruiter> recruiters = recruiterRepo.findAll();

        long totalJobs = jobs.size();
        long relevant = jobs.stream().filter(j -> j.getStatus() == JobPost.Status.RELEVANT).count();
        long rejected = jobs.stream().filter(j -> j.getStatus() == JobPost.Status.REJECTED).count();
        long pendingReview = jobs.stream().filter(j -> j.getStatus() == JobPost.Status.PENDING_REVIEW).count();
        long processed = jobs.stream().filter(j -> j.getStatus() == JobPost.Status.PROCESSED).count();
        long demoJobs = jobs.stream().filter(JobPost::isDemoData).count();
        long liveJobs = totalJobs - demoJobs;

        long recruitersCollected = recruiters.size();
        long validEmails = recruiters.stream()
                .filter(r -> r.getEmailVerifiedStatus() == Recruiter.EmailVerificationStatus.VALID)
                .count();

        long emailsSent = emails.stream().filter(e -> e.getStatus() == EmailHistory.Status.SENT).count();
        long failedEmails = emails.stream().filter(e -> e.getStatus() == EmailHistory.Status.FAILED).count();
        long pendingOutreach = emails.stream().filter(e -> e.getStatus() == EmailHistory.Status.PENDING_APPROVAL).count();
        long repliesReceived = emails.stream().filter(EmailHistory::isReplied).count();

        int intervalDays = settingsService.getIntValue(SettingsService.KEY_FOLLOWUP_INTERVAL_DAYS, 7);
        Instant cutoff = Instant.now().minus(intervalDays, ChronoUnit.DAYS);
        long followUpsDue = emailHistoryRepo.findEligibleForFollowUp(cutoff).stream()
                .filter(e -> candidateId == null || e.getCandidate().getId().equals(candidateId))
                .count();
        long followUpsSent = followUpRepo.findAll().stream()
                .filter(f -> f.getStatus() == FollowUp.Status.SENT)
                .filter(f -> candidateId == null || f.getCandidate().getId().equals(candidateId))
                .count();

        double replyRate = emailsSent == 0 ? 0.0 : Math.round((repliesReceived * 1000.0) / emailsSent) / 10.0;

        Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        jobsByStatus.put("RELEVANT", relevant);
        jobsByStatus.put("PROCESSED", processed);
        jobsByStatus.put("PENDING_REVIEW", pendingReview);
        jobsByStatus.put("REJECTED", rejected);

        Map<String, Long> outreachByStatus = new LinkedHashMap<>();
        outreachByStatus.put("SENT", emailsSent);
        outreachByStatus.put("PENDING_APPROVAL", pendingOutreach);
        outreachByStatus.put("FAILED", failedEmails);
        outreachByStatus.put("REPLIED", repliesReceived);

        List<ApiDtos.CandidateStats> breakdown = candidateRepo.findAllByOrderByCreatedAtDesc().stream()
                .filter(c -> candidateId == null || c.getId().equals(candidateId))
                .map(c -> {
                    long cSent = emails.stream()
                            .filter(e -> e.getCandidate().getId().equals(c.getId()) && e.getStatus() == EmailHistory.Status.SENT)
                            .count();
                    long cRep = emails.stream()
                            .filter(e -> e.getCandidate().getId().equals(c.getId()) && e.isReplied())
                            .count();
                    long cFu = followUpRepo.findAll().stream()
                            .filter(f -> f.getCandidate().getId().equals(c.getId()) && f.getStatus() == FollowUp.Status.SENT)
                            .count();
                    return new ApiDtos.CandidateStats(c.getId(), c.getName(), c.getPrimaryRole(), cSent, cRep, cFu);
                })
                .toList();

        return new ApiDtos.AnalyticsResponse(
                totalJobs, relevant, rejected, pendingReview, processed,
                recruitersCollected, validEmails, emailsSent, failedEmails, pendingOutreach,
                followUpsDue, followUpsSent, repliesReceived, replyRate,
                demoJobs, liveJobs, jobsByStatus, outreachByStatus, breakdown
        );
    }

    @Transactional(readOnly = true)
    public String renderHtmlReport(Long candidateId, Instant fromDate, Instant toDate) {
        ApiDtos.AnalyticsResponse stats = computeAnalytics(candidateId, fromDate, toDate);
        String generatedAt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
                .withZone(ZoneOffset.UTC)
                .format(Instant.now());

        StringBuilder candidateRows = new StringBuilder();
        for (ApiDtos.CandidateStats cs : stats.candidateBreakdown()) {
            candidateRows.append("""
                    <tr>
                      <td><strong>%s</strong></td>
                      <td>%s</td>
                      <td>%d</td>
                      <td>%d</td>
                      <td>%d</td>
                    </tr>
                    """.formatted(escape(cs.candidateName()), escape(cs.primaryRole()),
                    cs.emailsSent(), cs.followUpsSent(), cs.repliesReceived()));
        }

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>RecruitFlow AI — Analytics Report</title>
                  <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #F7F9FC; color: #0F172A; margin: 0; padding: 40px 24px; }
                    .container { max-width: 980px; margin: 0 auto; }
                    .header { margin-bottom: 32px; }
                    .eyebrow { font-size: 11px; letter-spacing: 0.12em; text-transform: uppercase; color: #5B86F7; font-weight: 600; }
                    h1 { font-family: Georgia, 'Times New Roman', serif; font-size: 36px; font-weight: 500; margin: 8px 0; color: #0F172A; }
                    .sub { color: #475569; font-size: 14px; }
                    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 16px; margin-bottom: 28px; }
                    .card { background: #FFFFFF; border: 1px solid #E2E8F0; border-radius: 16px; padding: 20px; box-shadow: 0 8px 24px -10px rgba(15,23,42,0.06); }
                    .label { font-size: 12px; color: #64748B; margin-bottom: 8px; }
                    .value { font-size: 28px; font-weight: 600; color: #0F172A; }
                    .panel { background: #FFFFFF; border: 1px solid #E2E8F0; border-radius: 18px; padding: 24px; margin-bottom: 24px; }
                    h2 { font-family: Georgia, serif; font-size: 22px; font-weight: 500; margin-top: 0; }
                    table { width: 100%%; border-collapse: collapse; }
                    th, td { text-align: left; padding: 12px 10px; border-bottom: 1px solid #E2E8F0; font-size: 14px; }
                    th { color: #64748B; font-weight: 600; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div class="eyebrow">RecruitFlow AI · Executive Pipeline Report</div>
                      <h1>Recruitment &amp; Outreach Performance</h1>
                      <div class="sub">Generated %s · Live Jobs: %d · Demo Sample Jobs: %d</div>
                    </div>
                    <div class="grid">
                      <div class="card"><div class="label">Total Jobs Discovered</div><div class="value">%d</div></div>
                      <div class="card"><div class="label">Relevant / Processed</div><div class="value">%d</div></div>
                      <div class="card"><div class="label">Rejected by Filter</div><div class="value">%d</div></div>
                      <div class="card"><div class="label">Recruiters (Valid Email)</div><div class="value">%d (%d)</div></div>
                      <div class="card"><div class="label">Emails Sent</div><div class="value">%d</div></div>
                      <div class="card"><div class="label">Follow-Ups Due / Sent</div><div class="value">%d / %d</div></div>
                      <div class="card"><div class="label">Replies Received</div><div class="value">%d</div></div>
                      <div class="card"><div class="label">Reply Rate</div><div class="value">%.1f%%</div></div>
                    </div>
                    <div class="panel">
                      <h2>Candidate Outreach Breakdown</h2>
                      <table>
                        <thead><tr><th>Candidate</th><th>Primary Role</th><th>Emails Sent</th><th>Follow-Ups Sent</th><th>Replies</th></tr></thead>
                        <tbody>%s</tbody>
                      </table>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(
                generatedAt, stats.liveJobsCount(), stats.demoJobsCount(),
                stats.totalJobsDiscovered(), stats.relevantJobs() + stats.processedJobs(),
                stats.rejectedJobs(), stats.recruitersCollected(), stats.validEmails(),
                stats.emailsSent(), stats.followUpsDue(), stats.followUpsSent(),
                stats.repliesReceived(), stats.replyRatePercent(),
                candidateRows.toString()
        );
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
