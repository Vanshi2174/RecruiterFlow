package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.integration.gemini.GeminiClientService;
import com.recruitflow.integration.gmail.GmailSmtpService;
import com.recruitflow.integration.linkedin.LinkedInSessionService;
import com.recruitflow.repository.EmailHistoryRepository;
import com.recruitflow.repository.JobPostRepository;
import com.recruitflow.service.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final AnalyticsService analyticsService;
    private final LinkedInSessionService linkedInSessionService;
    private final GmailSmtpService gmailSmtpService;
    private final GeminiClientService geminiClientService;
    private final SettingsService settingsService;
    private final JobDiscoveryService jobDiscoveryService;
    private final OutreachService outreachService;

    public DashboardController(
            AnalyticsService analyticsService,
            LinkedInSessionService linkedInSessionService,
            GmailSmtpService gmailSmtpService,
            GeminiClientService geminiClientService,
            SettingsService settingsService,
            JobDiscoveryService jobDiscoveryService,
            OutreachService outreachService
    ) {
        this.analyticsService = analyticsService;
        this.linkedInSessionService = linkedInSessionService;
        this.gmailSmtpService = gmailSmtpService;
        this.geminiClientService = geminiClientService;
        this.settingsService = settingsService;
        this.jobDiscoveryService = jobDiscoveryService;
        this.outreachService = outreachService;
    }

    @GetMapping
    public ApiDtos.DashboardResponse getDashboard() {
        String gmailEmail = settingsService.getRawValue(SettingsService.KEY_GMAIL_EMAIL, "");
        String gmailPwd = settingsService.getRawValue(SettingsService.KEY_GMAIL_APP_PASSWORD, "");
        String geminiKey = settingsService.getRawValue(SettingsService.KEY_GEMINI_API_KEY, "");

        return new ApiDtos.DashboardResponse(
                analyticsService.computeAnalytics(null, null, null),
                linkedInSessionService.getStatus().connected(),
                gmailSmtpService.isConfigured(gmailEmail, gmailPwd),
                geminiClientService.isConfigured(geminiKey),
                jobDiscoveryService.getRecentSearches(),
                jobDiscoveryService.searchJobs(null, null, null, null, null).stream().limit(8).toList(),
                outreachService.listHistory(null, null).stream().limit(8).toList()
        );
    }
}
