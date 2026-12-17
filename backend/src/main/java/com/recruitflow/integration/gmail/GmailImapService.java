package com.recruitflow.integration.gmail;

import com.recruitflow.config.AppProperties;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.SentDateTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

/**
 * Gmail IMAP reply detector.
 * Connects read-only to imap.gmail.com:993 via IMAPS, uses oldest unreplied outreach date
 * as search boundary, fetches headers in batches of 100, and returns matched incoming replies.
 */
@Service
public class GmailImapService {

    private static final Logger log = LoggerFactory.getLogger(GmailImapService.class);

    private final AppProperties appProperties;

    public GmailImapService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public record IncomingEmailRecord(
            String senderEmail,
            String senderName,
            String subject,
            String snippet,
            String imapMessageId,
            String inReplyTo,
            Instant receivedAt
    ) {}

    public record ImapSyncOutcome(
            boolean connected,
            List<IncomingEmailRecord> fetchedMessages,
            String statusMessage
    ) {}

    public ImapSyncOutcome fetchInboxSince(String overrideEmail, String overridePassword, Instant sinceDate) {
        String email = (overrideEmail != null && !overrideEmail.isBlank())
                ? overrideEmail.trim()
                : appProperties.getGmail().getEmail();
        String pwd = (overridePassword != null && !overridePassword.isBlank())
                ? overridePassword.trim()
                : appProperties.getGmail().getAppPassword();

        if (email == null || email.isBlank() || email.contains("your_gmail_address")
                || pwd == null || pwd.isBlank() || pwd.contains("abcd efgh")) {
            return new ImapSyncOutcome(false, List.of(),
                    "Gmail IMAP credentials not configured. Connect Gmail App Password to sync live inbox.");
        }

        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", "imap.gmail.com");
        props.put("mail.imaps.port", "993");
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.connectiontimeout", "10000");
        props.put("mail.imaps.timeout", "15000");

        List<IncomingEmailRecord> results = new ArrayList<>();
        try {
            Session session = Session.getInstance(props);
            try (Store store = session.getStore("imaps")) {
                store.connect("imap.gmail.com", email, pwd);
                try (Folder inbox = store.getFolder("INBOX")) {
                    inbox.open(Folder.READ_ONLY);

                    Date boundary = Date.from(sinceDate != null ? sinceDate : Instant.now().minusSeconds(30L * 86400));
                    Message[] messages = inbox.search(new SentDateTerm(ComparisonTerm.GE, boundary));

                    FetchProfile fp = new FetchProfile();
                    fp.add(FetchProfile.Item.ENVELOPE);
                    fp.add("Message-ID");
                    fp.add("In-Reply-To");

                    for (int start = 0; start < messages.length; start += 100) {
                        int end = Math.min(messages.length, start + 100);
                        Message[] batch = Arrays.copyOfRange(messages, start, end);
                        inbox.fetch(batch, fp);

                        for (Message msg : batch) {
                            Address[] from = msg.getFrom();
                            if (from == null || from.length == 0) continue;
                            InternetAddress ia = (from[0] instanceof InternetAddress addr)
                                    ? addr
                                    : new InternetAddress(from[0].toString());
                            String senderEmail = ia.getAddress() != null ? ia.getAddress().toLowerCase() : "";
                            if (senderEmail.isBlank() || senderEmail.equalsIgnoreCase(email)) {
                                continue;
                            }
                            String[] msgIdHdr = msg.getHeader("Message-ID");
                            String msgId = (msgIdHdr != null && msgIdHdr.length > 0)
                                    ? msgIdHdr[0]
                                    : "imap-" + msg.getMessageNumber() + "-" + senderEmail;
                            String[] inReplyHdr = msg.getHeader("In-Reply-To");
                            String inReplyTo = (inReplyHdr != null && inReplyHdr.length > 0) ? inReplyHdr[0] : null;
                            Date received = msg.getReceivedDate() != null ? msg.getReceivedDate() : msg.getSentDate();

                            results.add(new IncomingEmailRecord(
                                    senderEmail,
                                    ia.getPersonal() != null ? ia.getPersonal() : senderEmail,
                                    msg.getSubject() != null ? msg.getSubject() : "(No Subject)",
                                    "Synced via Gmail IMAPS read-only header scan.",
                                    msgId,
                                    inReplyTo,
                                    received != null ? received.toInstant() : Instant.now()
                            ));
                        }
                    }
                    return new ImapSyncOutcome(true, results,
                            "Scanned " + results.size() + " inbox messages since " + boundary);
                }
            }
        } catch (Exception e) {
            log.warn("Gmail IMAP sync failed: {}", e.getMessage());
            return new ImapSyncOutcome(false, List.of(), "IMAP sync error: " + e.getMessage());
        }
    }
}
