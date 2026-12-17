package com.recruitflow.controller;

import com.recruitflow.integration.gmail.GmailSmtpService;
import com.recruitflow.service.SettingsService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/gmail")
public class GmailController {

    private final GmailSmtpService gmailSmtpService;
    private final SettingsService settingsService;

    public GmailController(GmailSmtpService gmailSmtpService, SettingsService settingsService) {
        this.gmailSmtpService = gmailSmtpService;
        this.settingsService = settingsService;
    }

    public record GmailStatusResponse(
            boolean configured,
            String email,
            String smtpHost,
            String imapHost,
            String defaultMode,
            int dailyLimit,
            int delaySeconds
    ) {}

    @GetMapping("/status")
    public GmailStatusResponse status() {
        String email = settingsService.getRawValue(SettingsService.KEY_GMAIL_EMAIL, "");
        String pwd = settingsService.getRawValue(SettingsService.KEY_GMAIL_APP_PASSWORD, "");
        return new GmailStatusResponse(
                gmailSmtpService.isConfigured(email, pwd),
                email,
                "smtp.gmail.com (587 STARTTLS / 465 SSL)",
                "imap.gmail.com (993 IMAPS)",
                settingsService.getRawValue(SettingsService.KEY_OUTREACH_DEFAULT_MODE, "TEST"),
                settingsService.getIntValue(SettingsService.KEY_OUTREACH_DAILY_LIMIT, 30),
                settingsService.getIntValue(SettingsService.KEY_OUTREACH_DELAY_SECONDS, 3)
        );
    }

    @PostMapping("/config")
    public GmailStatusResponse saveConfig(@RequestBody Map<String, String> payload) {
        settingsService.updateSettings(payload);
        return status();
    }

    @PostMapping("/test")
    public GmailSmtpService.SendResult testConnection() {
        String email = settingsService.getRawValue(SettingsService.KEY_GMAIL_EMAIL, "");
        String pwd = settingsService.getRawValue(SettingsService.KEY_GMAIL_APP_PASSWORD, "");
        GmailSmtpService.SendResult result = gmailSmtpService.testConnection(email, pwd);
        if (result.success()) {
            settingsService.markVerified(SettingsService.KEY_GMAIL_EMAIL);
        }
        return result;
    }
}
