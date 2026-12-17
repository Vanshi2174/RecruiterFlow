package com.recruitflow.integration.gmail;

import com.recruitflow.config.AppProperties;
import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;

/**
 * Gmail SMTP dispatch engine.
 * Connects to smtp.gmail.com:587 (STARTTLS) with fallback to smtp.gmail.com:465 (SSL).
 * Supports threading headers (In-Reply-To, References), sanitized timestamped PDF attachments,
 * CC/BCC routing, and Test vs Live modes.
 */
@Service
public class GmailSmtpService {

    private static final Logger log = LoggerFactory.getLogger(GmailSmtpService.class);

    private final AppProperties appProperties;

    public GmailSmtpService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public record SendResult(
            boolean success,
            String messageId,
            String transportUsed,
            String errorMessage
    ) {}

    public boolean isConfigured(String overrideEmail, String overridePassword) {
        String email = resolveEmail(overrideEmail);
        String pwd = resolvePassword(overridePassword);
        return email != null && !email.isBlank()
                && !email.contains("your_gmail_address")
                && pwd != null && !pwd.isBlank()
                && !pwd.contains("abcd efgh");
    }

    public SendResult testConnection(String overrideEmail, String overridePassword) {
        String email = resolveEmail(overrideEmail);
        String pwd = resolvePassword(overridePassword);
        if (!isConfigured(email, pwd)) {
            return new SendResult(false, null, "NONE", "Gmail email or App Password not configured.");
        }
        try {
            Session session = buildSession(email, pwd, 587, true);
            try (Transport transport = session.getTransport("smtp")) {
                transport.connect("smtp.gmail.com", 587, email, pwd);
                return new SendResult(true, null, "SMTP:587/STARTTLS", null);
            }
        } catch (Exception startTlsEx) {
            try {
                Session sslSession = buildSession(email, pwd, 465, false);
                try (Transport transport = sslSession.getTransport("smtp")) {
                    transport.connect("smtp.gmail.com", 465, email, pwd);
                    return new SendResult(true, null, "SMTP:465/SSL", null);
                }
            } catch (Exception sslEx) {
                return new SendResult(false, null, "NONE",
                        "587 STARTTLS failed (" + startTlsEx.getMessage() + "); 465 SSL failed (" + sslEx.getMessage() + ")");
            }
        }
    }

    public SendResult sendEmail(
            String overrideEmail,
            String overridePassword,
            String toEmail,
            String ccEmails,
            String bccEmails,
            String subject,
            String bodyText,
            Path attachmentPath,
            String attachmentFilename,
            String inReplyToMessageId,
            String referencesHeader,
            boolean liveMode
    ) {
        if (!liveMode) {
            String simulatedId = "<test-" + UUID.randomUUID() + "@recruitflow.local>";
            log.info("[TEST MODE] Simulated email to={} subject='{}' attachment='{}'",
                    toEmail, subject, attachmentFilename);
            return new SendResult(true, simulatedId, "TEST_SIMULATION", null);
        }

        String senderEmail = resolveEmail(overrideEmail);
        String appPassword = resolvePassword(overridePassword);
        if (!isConfigured(senderEmail, appPassword)) {
            return new SendResult(false, null, "NONE",
                    "Cannot send in LIVE mode: configure Gmail Email & App Password first.");
        }

        try {
            return dispatchWithSession(
                    senderEmail, appPassword, 587, true, "SMTP:587/STARTTLS",
                    toEmail, ccEmails, bccEmails, subject, bodyText,
                    attachmentPath, attachmentFilename, inReplyToMessageId, referencesHeader
            );
        } catch (Exception startTlsEx) {
            log.warn("SMTP 587 STARTTLS failed ({}); falling back to 465 SSL", startTlsEx.getMessage());
            try {
                return dispatchWithSession(
                        senderEmail, appPassword, 465, false, "SMTP:465/SSL",
                        toEmail, ccEmails, bccEmails, subject, bodyText,
                        attachmentPath, attachmentFilename, inReplyToMessageId, referencesHeader
                );
            } catch (Exception sslEx) {
                return new SendResult(false, null, "SMTP_FAILED", sslEx.getMessage());
            }
        }
    }

    private SendResult dispatchWithSession(
            String senderEmail,
            String appPassword,
            int port,
            boolean startTls,
            String transportLabel,
            String toEmail,
            String ccEmails,
            String bccEmails,
            String subject,
            String bodyText,
            Path attachmentPath,
            String attachmentFilename,
            String inReplyToMessageId,
            String referencesHeader
    ) throws Exception {
        Session session = buildSession(senderEmail, appPassword, port, startTls);
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(senderEmail));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));

        if (ccEmails != null && !ccEmails.isBlank()) {
            message.setRecipients(Message.RecipientType.CC, InternetAddress.parse(ccEmails));
        }
        if (bccEmails != null && !bccEmails.isBlank()) {
            message.setRecipients(Message.RecipientType.BCC, InternetAddress.parse(bccEmails));
        }
        message.setSubject(subject, "UTF-8");

        if (inReplyToMessageId != null && !inReplyToMessageId.isBlank()) {
            message.setHeader("In-Reply-To", inReplyToMessageId);
        }
        if (referencesHeader != null && !referencesHeader.isBlank()) {
            message.setHeader("References", referencesHeader);
        }

        MimeMultipart multipart = new MimeMultipart();
        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText(bodyText, "UTF-8");
        multipart.addBodyPart(textPart);

        if (attachmentPath != null && Files.exists(attachmentPath)) {
            MimeBodyPart attachPart = new MimeBodyPart();
            File file = attachmentPath.toFile();
            attachPart.setDataHandler(new DataHandler(new FileDataSource(file)));
            String safeName = sanitizeAttachmentName(
                    attachmentFilename != null ? attachmentFilename : file.getName()
            );
            attachPart.setFileName(safeName);
            multipart.addBodyPart(attachPart);
        }

        message.setContent(multipart);
        message.saveChanges();

        String generatedMessageId = message.getMessageID();
        Transport.send(message);
        return new SendResult(true, generatedMessageId, transportLabel, null);
    }

    private Session buildSession(String email, String password, int port, boolean startTls) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", String.valueOf(port));
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "15000");
        if (startTls) {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
        } else {
            props.put("mail.smtp.ssl.enable", "true");
        }

        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(email, password);
            }
        });
    }

    public String sanitizeAttachmentName(String rawName) {
        String ascii = rawName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return ascii.isBlank() ? "Candidate_Resume.pdf" : ascii;
    }

    private String resolveEmail(String overrideEmail) {
        return (overrideEmail != null && !overrideEmail.isBlank())
                ? overrideEmail.trim()
                : appProperties.getGmail().getEmail();
    }

    private String resolvePassword(String overridePassword) {
        return (overridePassword != null && !overridePassword.isBlank())
                ? overridePassword.trim()
                : appProperties.getGmail().getAppPassword();
    }
}
