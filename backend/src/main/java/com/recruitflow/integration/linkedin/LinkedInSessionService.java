package com.recruitflow.integration.linkedin;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.recruitflow.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Permitted LinkedIn interactive session manager.
 * Opens a headful Chromium window so the operator authenticates manually (handling any 2FA/CAPTCHA directly).
 * Saves session cookies to session.json; NEVER stores LinkedIn passwords or automates security bypasses.
 */
@Service
public class LinkedInSessionService {

    private static final Logger log = LoggerFactory.getLogger(LinkedInSessionService.class);

    private final AppProperties appProperties;
    private final AtomicBoolean interactiveLoginInProgress = new AtomicBoolean(false);
    private volatile Instant lastSyncAt;
    private volatile String lastStatusMessage = "Not connected. Launch interactive setup to authorize.";

    public LinkedInSessionService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public record SessionStatus(
            boolean connected,
            boolean loginInProgress,
            String sessionPath,
            Instant lastConnectedAt,
            Instant lastSyncAt,
            String message
    ) {}

    public SessionStatus getStatus() {
        Path path = getSessionFilePath();
        boolean exists = Files.exists(path) && isNonEmptySession(path);
        Instant lastConn = null;
        if (exists) {
            try {
                lastConn = Files.getLastModifiedTime(path).toInstant();
            } catch (IOException ignored) {
            }
        }
        String msg = exists
                ? "Authorized Playwright session active."
                : lastStatusMessage;
        return new SessionStatus(
                exists,
                interactiveLoginInProgress.get(),
                path.toAbsolutePath().toString(),
                lastConn,
                lastSyncAt,
                msg
        );
    }

    /**
     * Launches a visible Playwright Chromium browser to https://www.linkedin.com/login
     * and waits for the operator to complete manual login & any 2FA/CAPTCHA prompts.
     */
    public SessionStatus startInteractiveSetup() {
        if (!interactiveLoginInProgress.compareAndSet(false, true)) {
            return getStatus();
        }
        lastStatusMessage = "Interactive browser launched. Please sign in manually in Chromium...";

        CompletableFuture.runAsync(() -> {
            try (Playwright playwright = Playwright.create()) {
                Browser browser = playwright.chromium().launch(
                        new BrowserType.LaunchOptions().setHeadless(false)
                );
                BrowserContext context = browser.newContext();
                Page page = context.newPage();
                page.navigate("https://www.linkedin.com/login");

                // Wait up to 3 minutes for the operator to reach the authenticated LinkedIn feed/global nav.
                page.waitForSelector("nav.global-nav, #global-nav, input.search-global-typeahead__input",
                        new Page.WaitForSelectorOptions().setTimeout(180_000));

                Path sessionPath = getSessionFilePath();
                Files.createDirectories(sessionPath.getParent());
                context.storageState(new BrowserContext.StorageStateOptions().setPath(sessionPath));
                lastSyncAt = Instant.now();
                lastStatusMessage = "LinkedIn session saved securely.";
                log.info("LinkedIn interactive session established at {}", sessionPath.toAbsolutePath());
                browser.close();
            } catch (Exception e) {
                lastStatusMessage = "Interactive login did not complete: " + e.getMessage();
                log.warn("LinkedIn interactive setup closed/failed: {}", e.getMessage());
            } finally {
                interactiveLoginInProgress.set(false);
            }
        });

        return getStatus();
    }

    public SessionStatus disconnect() {
        Path path = getSessionFilePath();
        try {
            Files.deleteIfExists(path);
            lastStatusMessage = "LinkedIn session disconnected and local session state removed.";
        } catch (IOException e) {
            lastStatusMessage = "Failed to remove session file: " + e.getMessage();
        }
        return getStatus();
    }

    public void markSynced() {
        this.lastSyncAt = Instant.now();
    }

    public Path getSessionFilePath() {
        return Paths.get(appProperties.getLinkedin().getSessionPath());
    }

    private boolean isNonEmptySession(Path path) {
        try {
            return Files.size(path) > 20;
        } catch (IOException e) {
            return false;
        }
    }
}
