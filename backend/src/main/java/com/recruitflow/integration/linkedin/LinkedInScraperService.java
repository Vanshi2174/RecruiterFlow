package com.recruitflow.integration.linkedin;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LinkedIn Post & Recruiter Discovery Engine using Playwright Java.
 * Preserves the exact search query construction, US geoUrn=103644278, 24h filter,
 * date sorting, post expansion, URL cleanup, and email regex/mailto extraction from PDF Section 5.1.
 */
@Service
public class LinkedInScraperService {

    private static final Logger log = LoggerFactory.getLogger(LinkedInScraperService.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");

    private final LinkedInSessionService sessionService;

    public LinkedInScraperService(LinkedInSessionService sessionService) {
        this.sessionService = sessionService;
    }

    public record CollectedPost(
            String postUrl,
            String recruiterName,
            String recruiterLinkedinUrl,
            String recruiterEmail,
            String companyName,
            String jobRole,
            String searchKeyword,
            String jobDescription,
            boolean demoData,
            Instant discoveredAt
    ) {}

    public record DiscoveryExecutionResult(
            List<CollectedPost> posts,
            String sourceMode,
            String notes
    ) {}

    public String buildSearchQuery(String roleOrKeyword) {
        return "\"" + roleOrKeyword + "\" + C2C -hotlist -fulltime -\"available consultants\" -Bench";
    }

    public String buildLinkedInSearchUrl(String roleOrKeyword) {
        String query = URLEncoder.encode(buildSearchQuery(roleOrKeyword), StandardCharsets.UTF_8);
        return "https://www.linkedin.com/search/results/content/?keywords=" + query
                + "&datePosted=%22past-24h%22&sortBy=%22date_posted%22&geoUrn=%5B%22103644278%22%5D";
    }

    public DiscoveryExecutionResult collectPosts(List<String> keywords, boolean preferDemoFallback) {
        LinkedInSessionService.SessionStatus status = sessionService.getStatus();
        if (!status.connected()) {
            return new DiscoveryExecutionResult(
                    buildRealisticDemoPosts(keywords),
                    "DEMO_SIMULATION",
                    "LinkedIn session not connected. Returning clearly labeled demo discovery posts matching US 24h C2C rules."
            );
        }

        List<CollectedPost> collected = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
            BrowserContext context = browser.newContext(
                    new Browser.NewContextOptions().setStorageStatePath(sessionService.getSessionFilePath())
            );
            Page page = context.newPage();

            for (String keyword : keywords) {
                String searchUrl = buildLinkedInSearchUrl(keyword);
                page.navigate(searchUrl);
                page.waitForTimeout(2500);

                // Scroll up to 6 times and expand "See more" buttons as specified in PDF Section 5.1
                for (int scroll = 0; scroll < 6; scroll++) {
                    page.mouse().wheel(0, 1400);
                    page.waitForTimeout(900);
                    Locator seeMoreButtons = page.locator("button:has-text('See more'), span:has-text('See more')");
                    int count = Math.min(seeMoreButtons.count(), 8);
                    for (int i = 0; i < count; i++) {
                        try {
                            seeMoreButtons.nth(i).click(new Locator.ClickOptions().setTimeout(800));
                        } catch (Exception ignored) {
                        }
                    }
                }

                Locator cards = page.locator("div.feed-shared-update-v2, li.reusable-search__result-container");
                int cardCount = Math.min(cards.count(), 25);
                for (int i = 0; i < cardCount; i++) {
                    Locator card = cards.nth(i);
                    String text = safeInnerText(card);
                    if (text.isBlank()) continue;

                    String recruiterEmail = extractEmail(card, text);
                    String profileUrl = extractProfileUrl(card);
                    String recruiterName = extractRecruiterName(card, profileUrl);
                    String postUrl = extractCleanPostUrl(card, searchUrl, i);

                    collected.add(new CollectedPost(
                            postUrl,
                            recruiterName,
                            profileUrl,
                            recruiterEmail,
                            inferCompany(text),
                            keyword,
                            keyword,
                            text,
                            false,
                            Instant.now()
                    ));
                }
            }
            browser.close();
            sessionService.markSynced();

            if (collected.isEmpty() && preferDemoFallback) {
                return new DiscoveryExecutionResult(
                        buildRealisticDemoPosts(keywords),
                        "DEMO_SIMULATION",
                        "Live LinkedIn search returned 0 extractable posts (session may need refresh); showing demo records."
                );
            }
            return new DiscoveryExecutionResult(collected, "LINKEDIN_PLAYWRIGHT", "Collected via authorized Playwright session.");
        } catch (Exception e) {
            log.warn("LinkedIn Playwright scrape failed: {}", e.getMessage());
            return new DiscoveryExecutionResult(
                    buildRealisticDemoPosts(keywords),
                    "DEMO_SIMULATION",
                    "Playwright scrape encountered an error (" + e.getMessage() + "); showing clearly tagged demo data."
            );
        }
    }

    public String extractEmailFromText(String text) {
        if (text == null || text.isBlank()) return null;
        Matcher m = EMAIL_PATTERN.matcher(text);
        if (m.find()) {
            return m.group().toLowerCase();
        }
        return null;
    }

    private String extractEmail(Locator card, String text) {
        try {
            Locator mailto = card.locator("a[href^='mailto:']").first();
            if (mailto.count() > 0) {
                String href = mailto.getAttribute("href");
                if (href != null && href.startsWith("mailto:")) {
                    return href.substring(7).split("\\?")[0].trim().toLowerCase();
                }
            }
        } catch (Exception ignored) {
        }
        return extractEmailFromText(text);
    }

    private String extractProfileUrl(Locator card) {
        try {
            Locator link = card.locator("a[href*='/in/']").first();
            if (link.count() > 0) {
                String href = link.getAttribute("href");
                if (href != null) {
                    return href.split("\\?")[0];
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String extractRecruiterName(Locator card, String profileUrl) {
        try {
            Locator actor = card.locator("span.update-components-actor__name, span.entity-result__title-text").first();
            if (actor.count() > 0) {
                String name = actor.innerText().trim().split("\\n")[0].trim();
                if (!name.isBlank()) return name;
            }
        } catch (Exception ignored) {
        }
        if (profileUrl != null && profileUrl.contains("/in/")) {
            String slug = profileUrl.substring(profileUrl.indexOf("/in/") + 4).replace("/", "").replace("-", " ");
            if (!slug.isBlank()) return slug;
        }
        return "LinkedIn Recruiter";
    }

    private String extractCleanPostUrl(Locator card, String fallbackUrl, int idx) {
        try {
            Locator urnLink = card.locator("a[href*='/feed/update/'], a[href*='/posts/']").first();
            if (urnLink.count() > 0) {
                String href = urnLink.getAttribute("href");
                if (href != null && !href.isBlank()) {
                    return href.split("\\?")[0];
                }
            }
        } catch (Exception ignored) {
        }
        return fallbackUrl + "#card-" + idx;
    }

    private String safeInnerText(Locator card) {
        try {
            return card.innerText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private String inferCompany(String text) {
        Matcher m = Pattern.compile("(?i)(?:client|company|at|with)\\s+([A-Z][A-Za-z0-9&\\s]{2,28})").matcher(text);
        if (m.find()) {
            return m.group(1).trim();
        }
        return "US Staffing Partner";
    }

    /**
     * Generates realistic US-based C2C + filtered spam sample posts clearly tagged demoData=true
     * so strict filtering, email extraction, AI resume tailoring, and outreach can be demonstrated end-to-end.
     */
    private List<CollectedPost> buildRealisticDemoPosts(List<String> keywords) {
        Set<String> kwSet = new LinkedHashSet<>(keywords);
        String primaryKw = kwSet.stream().findFirst().orElse("Java Developer");
        Instant now = Instant.now();

        return List.of(
                new CollectedPost(
                        "https://www.linkedin.com/feed/update/urn:li:activity:728910001001",
                        "Rachel Henderson",
                        "https://www.linkedin.com/in/rachel-henderson-talent",
                        "rachel.henderson@apexcloudstaffing.com",
                        "Apex Cloud Staffing",
                        "Senior Java Spring Boot Developer (C2C)",
                        primaryKw,
                        "Urgent C2C requirement in Dallas, TX (Hybrid)! Hiring a Senior Java Developer with Java 17, Spring Boot, Microservices, Kafka, PostgreSQL, Docker, and AWS EKS. 12+ months contract. Send resumes to rachel.henderson@apexcloudstaffing.com.",
                        true,
                        now.minusSeconds(1800)
                ),
                new CollectedPost(
                        "https://www.linkedin.com/feed/update/urn:li:activity:728910001002",
                        "Marcus Vance",
                        "https://www.linkedin.com/in/marcus-vance-recruiting",
                        "mvance@northstartechus.com",
                        "NorthStar Tech US",
                        "Full Stack Java & React Engineer (C2C / W2)",
                        primaryKw,
                        "Direct Client Role - Charlotte, NC (Onsite/Hybrid). Looking for Java Backend & React/TypeScript Developer with Spring Data JPA, Hibernate, MySQL, REST APIs, Kubernetes, and Redis. Email mvance@northstartechus.com with rate and visa.",
                        true,
                        now.minusSeconds(3200)
                ),
                new CollectedPost(
                        "https://www.linkedin.com/feed/update/urn:li:activity:728910001003",
                        "Elena Morales",
                        "https://www.linkedin.com/in/elena-morales-it",
                        "elena@meridianforces.com",
                        "Meridian Forces",
                        "React 19 Frontend Architect (C2C)",
                        "React Developer",
                        "Hiring in Austin, TX (US Citizens / GC / H1B C2C). Need Frontend Engineer strong in React, TypeScript, Tailwind CSS, GraphQL, Next.js, and AWS CloudFront. Reach out at elena@meridianforces.com.",
                        true,
                        now.minusSeconds(4900)
                ),
                new CollectedPost(
                        "https://www.linkedin.com/feed/update/urn:li:activity:728910001004",
                        "Vikram BenchSales",
                        "https://www.linkedin.com/in/vikram-bench",
                        "vikram@benchhotlist.example",
                        "BenchSales Corp",
                        "Hotlist - Available Consultants on My Bench",
                        "Bench",
                        "Hi Connections, please find my updated hotlist! I have Java Developer, QA Automation, and Salesforce consultants available on my bench immediately for C2C roles.",
                        true,
                        now.minusSeconds(6100)
                ),
                new CollectedPost(
                        "https://www.linkedin.com/feed/update/urn:li:activity:728910001005",
                        "Priya Nair",
                        "https://www.linkedin.com/in/priya-nair-hr",
                        "priya.nair@globalhire.in",
                        "GlobalHire India",
                        "Java Developer - Pune / Bengaluru",
                        "Java Developer",
                        "Hiring Java Spring Boot Developers for our Pune, India and Noida offshore delivery center. Immediate joiners preferred.",
                        true,
                        now.minusSeconds(7500)
                ),
                new CollectedPost(
                        "https://www.linkedin.com/feed/update/urn:li:activity:728910001006",
                        "Derek Cho",
                        "https://www.linkedin.com/in/derek-cho-qa",
                        "derek@qualitygridus.com",
                        "QualityGrid US",
                        "Senior QA Automation SDET (Selenium / Cypress)",
                        "QA Automation",
                        "Looking for a Senior QA Engineer / SDET in Chicago, IL for Selenium, Playwright QA testing, and TestNG automation. Send resumes to derek@qualitygridus.com.",
                        true,
                        now.minusSeconds(8800)
                )
        );
    }
}
