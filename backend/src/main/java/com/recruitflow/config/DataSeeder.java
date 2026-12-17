package com.recruitflow.config;

import com.recruitflow.entity.*;
import com.recruitflow.integration.document.DocxResumeProcessor;
import com.recruitflow.integration.document.PdfResumeProcessor;
import com.recruitflow.repository.*;
import com.recruitflow.service.JsonHelper;
import com.recruitflow.service.SettingsService;
import com.recruitflow.service.StrictFilterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Seeds realistic demo candidates, real DOCX/PDF sample resume templates on disk,
 * and clearly flagged demoData=true jobs/recruiters when the database is empty.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CandidateRepository candidateRepo;
    private final ResumeRepository resumeRepo;
    private final JobPostRepository jobPostRepo;
    private final RecruiterRepository recruiterRepo;
    private final EmailHistoryRepository emailHistoryRepo;
    private final SearchHistoryRepository searchHistoryRepo;
    private final SettingsService settingsService;
    private final StrictFilterService strictFilterService;
    private final DocxResumeProcessor docxProcessor;
    private final PdfResumeProcessor pdfProcessor;
    private final AppProperties appProperties;
    private final JsonHelper jsonHelper;

    public DataSeeder(
            CandidateRepository candidateRepo,
            ResumeRepository resumeRepo,
            JobPostRepository jobPostRepo,
            RecruiterRepository recruiterRepo,
            EmailHistoryRepository emailHistoryRepo,
            SearchHistoryRepository searchHistoryRepo,
            SettingsService settingsService,
            StrictFilterService strictFilterService,
            DocxResumeProcessor docxProcessor,
            PdfResumeProcessor pdfProcessor,
            AppProperties appProperties,
            JsonHelper jsonHelper
    ) {
        this.candidateRepo = candidateRepo;
        this.resumeRepo = resumeRepo;
        this.jobPostRepo = jobPostRepo;
        this.recruiterRepo = recruiterRepo;
        this.emailHistoryRepo = emailHistoryRepo;
        this.searchHistoryRepo = searchHistoryRepo;
        this.settingsService = settingsService;
        this.strictFilterService = strictFilterService;
        this.docxProcessor = docxProcessor;
        this.pdfProcessor = pdfProcessor;
        this.appProperties = appProperties;
        this.jsonHelper = jsonHelper;
    }

    @Override
    @Transactional
    public void run(String... args) {
        settingsService.ensureDefaults();
        if (candidateRepo.count() > 0) {
            return;
        }

        try {
            Candidate arjun = createCandidate(
                    "arjun_mehta",
                    "Arjun Mehta",
                    "arjun.mehta.dev@example.com",
                    "+1 (469) 555-0148",
                    "https://www.linkedin.com/in/arjun-mehta-java",
                    "Dallas, TX",
                    "Yes (Open across US)",
                    "H1B (C2C Ready)",
                    "Immediate",
                    "8+ Years",
                    "Senior Java Developer",
                    List.of("Java Developer", "Spring Boot Developer", "Backend Java Engineer"),
                    List.of("hotlist", "fulltime", "available consultants", "on my bench"),
                    List.of("Java 17", "Spring Boot", "Microservices", "Kafka", "PostgreSQL", "MySQL", "Docker", "Kubernetes", "AWS", "REST API"),
                    "lead.delivery@example.com"
            );

            Candidate maya = createCandidate(
                    "maya_lin",
                    "Maya Lin",
                    "maya.lin.ui@example.com",
                    "+1 (512) 555-0192",
                    "https://www.linkedin.com/in/maya-lin-frontend",
                    "Austin, TX",
                    "Remote / TX",
                    "US Citizen",
                    "2 Weeks",
                    "6+ Years",
                    "React Frontend Engineer",
                    List.of("React Developer", "Frontend Engineer", "TypeScript UI Architect"),
                    List.of("hotlist", "fulltime", "available consultants"),
                    List.of("React", "TypeScript", "Tailwind CSS", "Next.js", "GraphQL", "JavaScript", "AWS", "CI/CD"),
                    "lead.delivery@example.com"
            );

            Resume arjunResume = createSampleResume(
                    arjun,
                    "Master Java C2C v2.1",
                    "Arjun_Mehta_Java_Resume.docx",
                    "Senior Java & Spring Boot Architect with 8+ years designing high-throughput microservices, event-driven Kafka pipelines, and cloud-native REST APIs on AWS.",
                    List.of(
                            "FinCore Payments | Senior Java Engineer (2022 - Present): Architected Spring Boot 3 microservices processing 12k TPS over Kafka and PostgreSQL deployed on AWS EKS.",
                            "Meridian Logistics | Java Backend Developer (2019 - 2022): Built Hibernate/Spring Data JPA order tracking services with Redis caching and Docker/Kubernetes CI/CD."
                    ),
                    List.of("Languages & Frameworks: Java 17, Spring Boot, Spring Data JPA, Hibernate, REST APIs", "Cloud & Data: AWS, Kafka, PostgreSQL, MySQL, Redis, Docker, Kubernetes")
            );

            createSampleResume(
                    maya,
                    "React 19 Enterprise v1.4",
                    "Maya_Lin_React_Resume.docx",
                    "Senior Frontend Architect with 6+ years building accessible, high-performance React & TypeScript SaaS applications with Tailwind CSS and GraphQL.",
                    List.of(
                            "Veridian SaaS | Lead Frontend Engineer (2021 - Present): Led React + TypeScript design system migration reducing bundle size by 34% and integrating GraphQL APIs.",
                            "Pulse Health | UI Developer (2019 - 2021): Built responsive clinical scheduling portals with React, Tailwind CSS, and AWS CloudFront."
                    ),
                    List.of("Frontend: React, TypeScript, Next.js, Tailwind CSS, GraphQL", "Platform: AWS, CI/CD, GitHub Actions, Jest")
            );

            Instant now = Instant.now();

            JobPost job1 = seedJob(
                    arjun,
                    "https://www.linkedin.com/feed/update/urn:li:activity:728910001001",
                    "Rachel Henderson",
                    "https://www.linkedin.com/in/rachel-henderson-talent",
                    "rachel.henderson@apexcloudstaffing.com",
                    "Apex Cloud Staffing",
                    "Senior Java Spring Boot Developer (C2C)",
                    "Java Developer",
                    "Urgent C2C requirement in Dallas, TX (Hybrid)! Hiring a Senior Java Developer with Java 17, Spring Boot, Microservices, Kafka, PostgreSQL, Docker, and AWS EKS. 12+ months contract. Send resumes to rachel.henderson@apexcloudstaffing.com.",
                    now.minus(2, ChronoUnit.HOURS)
            );

            JobPost job2 = seedJob(
                    arjun,
                    "https://www.linkedin.com/feed/update/urn:li:activity:728910001002",
                    "Marcus Vance",
                    "https://www.linkedin.com/in/marcus-vance-recruiting",
                    "mvance@northstartechus.com",
                    "NorthStar Tech US",
                    "Java Backend & Cloud Engineer (C2C)",
                    "C2C",
                    "Direct Client Role - Charlotte, NC (Hybrid). Looking for Java Backend Engineer with Spring Data JPA, Hibernate, MySQL, REST APIs, Kubernetes, and AWS. Email mvance@northstartechus.com with rate and visa.",
                    now.minus(8, ChronoUnit.DAYS)
            );

            seedJob(
                    maya,
                    "https://www.linkedin.com/feed/update/urn:li:activity:728910001003",
                    "Elena Morales",
                    "https://www.linkedin.com/in/elena-morales-it",
                    "elena@meridianforces.com",
                    "Meridian Forces",
                    "React 19 Frontend Architect (C2C)",
                    "React Developer",
                    "Hiring in Austin, TX (US Citizens / GC / H1B C2C). Need Frontend Engineer strong in React, TypeScript, Tailwind CSS, GraphQL, Next.js, and AWS. Reach out at elena@meridianforces.com.",
                    now.minus(4, ChronoUnit.HOURS)
            );

            // Seeded rejected spam examples so Strict Filtering is immediately visible
            seedJob(
                    arjun,
                    "https://www.linkedin.com/feed/update/urn:li:activity:728910001004",
                    "Vikram BenchSales",
                    "https://www.linkedin.com/in/vikram-bench",
                    null,
                    "BenchSales Corp",
                    "Hotlist - Available Consultants on My Bench",
                    "Bench",
                    "Hi Connections, please find my updated hotlist! I have Java Developer and QA consultants available on my bench immediately for C2C roles.",
                    now.minus(5, ChronoUnit.HOURS)
            );

            seedJob(
                    arjun,
                    "https://www.linkedin.com/feed/update/urn:li:activity:728910001005",
                    "Priya Nair",
                    "https://www.linkedin.com/in/priya-nair-hr",
                    null,
                    "GlobalHire India",
                    "Java Developer - Pune / Noida",
                    "Java Developer",
                    "Hiring Java Spring Boot Developers for our Pune, India and Noida offshore delivery center. Immediate joiners preferred.",
                    now.minus(6, ChronoUnit.HOURS)
            );

            // Seed one sent outreach older than 7 days so Follow-Up queue has a ready demo item
            Recruiter marcus = recruiterRepo.findByEmailIgnoreCase("mvance@northstartechus.com").orElseThrow();
            marcus.setOutreachStatus(Recruiter.OutreachStatus.SENT);
            recruiterRepo.save(marcus);

            EmailHistory oldSent = new EmailHistory();
            oldSent.setCandidate(arjun);
            oldSent.setRecruiter(marcus);
            oldSent.setJobPost(job2);
            oldSent.setResume(arjunResume);
            oldSent.setRecruiterName(marcus.getName());
            oldSent.setRecruiterEmail(marcus.getEmail());
            oldSent.setRoleApplied(job2.getJobRole());
            oldSent.setPostUrl(job2.getPostUrl());
            oldSent.setSubject("Application for Java Backend & Cloud Engineer (C2C) | Arjun Mehta (H1B)");
            oldSent.setBodyText("Hi Marcus,\n\nSharing Arjun Mehta's tailored profile for your Charlotte, NC Java Backend & Cloud C2C opening...");
            oldSent.setMatchedKeywordsJson(jsonHelper.toJson(List.of("Spring Boot", "MySQL", "Kubernetes")));
            oldSent.setAiHook("My hands-on experience with Spring Data JPA, MySQL, and Kubernetes maps directly to your Charlotte engagement.");
            oldSent.setCcEmails("arjun.mehta.dev@example.com, lead.delivery@example.com");
            oldSent.setAttachmentFilename("Arjun_Mehta_Resume_Demo.pdf");
            oldSent.setAttachmentPath(arjunResume.getCustomizedPdfPath());
            oldSent.setSendMode(EmailHistory.SendMode.TEST);
            oldSent.setStatus(EmailHistory.Status.SENT);
            oldSent.setSmtpMessageId("<demo-seed-msg-001@recruitflow.local>");
            oldSent.setSentAt(now.minus(8, ChronoUnit.DAYS));
            emailHistoryRepo.save(oldSent);

            // Seed one pending outreach draft for Rachel
            Recruiter rachel = recruiterRepo.findByEmailIgnoreCase("rachel.henderson@apexcloudstaffing.com").orElseThrow();
            EmailHistory pendingDraft = new EmailHistory();
            pendingDraft.setCandidate(arjun);
            pendingDraft.setRecruiter(rachel);
            pendingDraft.setJobPost(job1);
            pendingDraft.setResume(arjunResume);
            pendingDraft.setRecruiterName(rachel.getName());
            pendingDraft.setRecruiterEmail(rachel.getEmail());
            pendingDraft.setRoleApplied(job1.getJobRole());
            pendingDraft.setPostUrl(job1.getPostUrl());
            pendingDraft.setSubject("Application for Senior Java Spring Boot Developer (C2C) | Arjun Mehta (H1B)");
            pendingDraft.setBodyText("Hi Rachel,\n\nWith 8+ years of experience in Java 17, Spring Boot, and Kafka, my background aligns directly with your Dallas C2C role.\n\nBest regards,\nArjun Mehta");
            pendingDraft.setMatchedKeywordsJson(jsonHelper.toJson(List.of("Java 17", "Spring Boot", "Kafka")));
            pendingDraft.setAiHook("With 8+ years of experience in Java 17, Spring Boot, and Kafka, my hands-on background aligns directly with your Dallas C2C opening.");
            pendingDraft.setCcEmails("arjun.mehta.dev@example.com, lead.delivery@example.com");
            pendingDraft.setAttachmentFilename("Arjun_Mehta_Resume_Pending.pdf");
            pendingDraft.setAttachmentPath(arjunResume.getCustomizedPdfPath());
            pendingDraft.setSendMode(EmailHistory.SendMode.TEST);
            pendingDraft.setStatus(EmailHistory.Status.PENDING_APPROVAL);
            emailHistoryRepo.save(pendingDraft);

            SearchHistory sh = new SearchHistory();
            sh.setCandidate(arjun);
            sh.setKeywordsJson(jsonHelper.toJson(List.of("Java Developer", "C2C", "Bench")));
            sh.setTotalFound(5);
            sh.setRelevantCount(3);
            sh.setRejectedCount(2);
            sh.setRecruitersExtracted(3);
            sh.setSourceMode("DEMO_SIMULATION");
            sh.setStatus("COMPLETED");
            sh.setStartedAt(now.minus(2, ChronoUnit.HOURS));
            sh.setCompletedAt(now.minus(2, ChronoUnit.HOURS).plusSeconds(12));
            sh.setErrorMessage("Initial seeded demo dataset (clearly marked DEMO_SIMULATION).");
            searchHistoryRepo.save(sh);

            log.info("Seeded initial candidates, sample DOCX/PDF resumes, and demo discovery data.");
        } catch (Exception e) {
            log.warn("Non-fatal error during initial data seeding: {}", e.getMessage());
        }
    }

    private Candidate createCandidate(
            String key, String name, String email, String phone, String linkedin,
            String location, String relocation, String workAuth, String availability,
            String experience, String primaryRole, List<String> targetRoles,
            List<String> exclusions, List<String> skills, String teamLeadEmail
    ) {
        Candidate c = new Candidate();
        c.setCandidateKey(key);
        c.setName(name);
        c.setEmail(email);
        c.setPhone(phone);
        c.setLinkedinUrl(linkedin);
        c.setLocation(location);
        c.setRelocation(relocation);
        c.setWorkAuth(workAuth);
        c.setAvailability(availability);
        c.setExperience(experience);
        c.setPrimaryRole(primaryRole);
        c.setTargetRolesJson(jsonHelper.toJson(targetRoles));
        c.setExclusionKeywordsJson(jsonHelper.toJson(exclusions));
        c.setTechnicalSkillsJson(jsonHelper.toJson(skills));
        c.setTeamLeadEmail(teamLeadEmail);
        return candidateRepo.save(c);
    }

    private Resume createSampleResume(
            Candidate candidate,
            String label,
            String filename,
            String summary,
            List<String> experience,
            List<String> skills
    ) throws Exception {
        Path dir = Paths.get(appProperties.getStorage().getRoot(), "resumes", candidate.getCandidateKey());
        Files.createDirectories(dir);
        Path docxPath = dir.resolve(filename);
        Path pdfPath = dir.resolve(filename.replace(".docx", ".pdf"));

        String contact = candidate.getEmail() + " | " + candidate.getPhone() + " | " + candidate.getLocation() + " | " + candidate.getWorkAuth();
        docxProcessor.createStructuredDocx(docxPath, candidate.getName(), contact, summary, experience, skills);
        pdfProcessor.renderDocxToPdf(docxPath, pdfPath);

        Resume r = new Resume();
        r.setCandidate(candidate);
        r.setVersionLabel(label);
        r.setOriginalFilename(filename);
        r.setFileType("DOCX");
        r.setStoragePath(docxPath.toAbsolutePath().toString());
        r.setCustomizedDocxPath(docxPath.toAbsolutePath().toString());
        r.setCustomizedPdfPath(pdfPath.toAbsolutePath().toString());
        r.setExtractedSummary(summary);
        r.setExtractedExperienceJson(jsonHelper.toJson(experience));
        r.setExtractedSkillsJson(jsonHelper.toJson(skills));
        r.setDefaultResume(true);
        r.setApprovalStatus(Resume.ApprovalStatus.ORIGINAL);
        return resumeRepo.save(r);
    }

    private JobPost seedJob(
            Candidate candidate, String postUrl, String recName, String recLinkedin,
            String recEmail, String company, String role, String keyword,
            String description, Instant discoveredAt
    ) {
        StrictFilterService.FilterDecision decision = strictFilterService.evaluatePost(role, description, candidate);
        JobPost jp = new JobPost();
        jp.setCandidate(candidate);
        jp.setExternalPostHash(Integer.toHexString((postUrl + description).hashCode()));
        jp.setPostUrl(postUrl);
        jp.setRecruiterName(recName);
        jp.setRecruiterLinkedinUrl(recLinkedin);
        jp.setRecruiterEmail(recEmail);
        jp.setCompanyName(company);
        jp.setJobRole(role);
        jp.setSearchKeyword(keyword);
        jp.setJobDescription(description);
        jp.setLocationDetected(decision.detectedLocation());
        jp.setStatus(decision.status());
        jp.setRejectionReason(decision.rejectionReason());
        jp.setDemoData(true);
        jp.setDiscoveredAt(discoveredAt);
        JobPost saved = jobPostRepo.save(jp);

        if (recEmail != null && decision.status() != JobPost.Status.REJECTED) {
            Recruiter r = new Recruiter();
            r.setName(recName);
            r.setEmail(recEmail);
            r.setCompanyName(company);
            r.setJobRole(role);
            r.setJobDescription(description);
            r.setLinkedinProfileUrl(recLinkedin);
            r.setLastPostUrl(postUrl);
            r.setEmailVerifiedStatus(Recruiter.EmailVerificationStatus.VALID);
            r.setOutreachStatus(Recruiter.OutreachStatus.PENDING);
            r.setDiscoveredAt(discoveredAt);
            r.setDemoData(true);
            recruiterRepo.save(r);
        }
        return saved;
    }
}
