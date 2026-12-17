package com.recruitflow.service;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.Candidate;
import com.recruitflow.entity.JobPost;
import com.recruitflow.entity.Recruiter;
import com.recruitflow.entity.SearchHistory;
import com.recruitflow.exception.ResourceNotFoundException;
import com.recruitflow.integration.linkedin.LinkedInScraperService;
import com.recruitflow.repository.JobPostRepository;
import com.recruitflow.repository.RecruiterRepository;
import com.recruitflow.repository.SearchHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Service
public class JobDiscoveryService {

    private final JobPostRepository jobPostRepo;
    private final RecruiterRepository recruiterRepo;
    private final SearchHistoryRepository searchHistoryRepo;
    private final CandidateService candidateService;
    private final SettingsService settingsService;
    private final StrictFilterService strictFilterService;
    private final LinkedInScraperService scraperService;
    private final JsonHelper jsonHelper;

    public JobDiscoveryService(
            JobPostRepository jobPostRepo,
            RecruiterRepository recruiterRepo,
            SearchHistoryRepository searchHistoryRepo,
            CandidateService candidateService,
            SettingsService settingsService,
            StrictFilterService strictFilterService,
            LinkedInScraperService scraperService,
            JsonHelper jsonHelper
    ) {
        this.jobPostRepo = jobPostRepo;
        this.recruiterRepo = recruiterRepo;
        this.searchHistoryRepo = searchHistoryRepo;
        this.candidateService = candidateService;
        this.settingsService = settingsService;
        this.strictFilterService = strictFilterService;
        this.scraperService = scraperService;
        this.jsonHelper = jsonHelper;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.JobPostResponse> searchJobs(
            JobPost.Status status,
            Long candidateId,
            Instant fromDate,
            Instant toDate,
            String query
    ) {
        return jobPostRepo.searchJobs(status, candidateId, fromDate, toDate, query).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.SearchHistoryDto> getRecentSearches() {
        return searchHistoryRepo.findTop20ByOrderByStartedAtDesc().stream()
                .map(this::toSearchHistoryDto)
                .toList();
    }

    @Transactional
    public ApiDtos.SearchHistoryDto runDiscovery(ApiDtos.JobDiscoveryRequest req) {
        Candidate candidate = req.candidateId() != null ? candidateService.findEntity(req.candidateId()) : null;
        List<String> keywords = (req.keywords() != null && !req.keywords().isEmpty())
                ? req.keywords()
                : resolveDefaultKeywords(candidate);

        SearchHistory history = new SearchHistory();
        history.setCandidate(candidate);
        history.setKeywordsJson(jsonHelper.toJson(keywords));
        history.setStartedAt(Instant.now());
        history.setStatus("RUNNING");
        history = searchHistoryRepo.save(history);

        LinkedInScraperService.DiscoveryExecutionResult execution =
                scraperService.collectPosts(keywords, req.preferDemoFallback());

        int total = 0;
        int relevant = 0;
        int rejected = 0;
        int recruitersAddedOrUpdated = 0;

        for (LinkedInScraperService.CollectedPost post : execution.posts()) {
            total++;
            String hash = sha256((post.postUrl() != null ? post.postUrl() : "") + "|" + post.jobDescription());
            if (jobPostRepo.existsByExternalPostHash(hash)) {
                continue;
            }

            String email = post.recruiterEmail();
            if (email == null || email.isBlank()) {
                email = scraperService.extractEmailFromText(post.jobDescription());
            }

            StrictFilterService.FilterDecision decision =
                    strictFilterService.evaluatePost(post.jobRole(), post.jobDescription(), candidate);

            JobPost jp = new JobPost();
            jp.setCandidate(candidate);
            jp.setExternalPostHash(hash);
            jp.setPostUrl(post.postUrl());
            jp.setRecruiterName(post.recruiterName());
            jp.setRecruiterLinkedinUrl(post.recruiterLinkedinUrl());
            jp.setRecruiterEmail(email);
            jp.setCompanyName(post.companyName());
            jp.setJobRole(post.jobRole());
            jp.setSearchKeyword(post.searchKeyword());
            jp.setJobDescription(post.jobDescription());
            jp.setLocationDetected(decision.detectedLocation());
            jp.setStatus(decision.status());
            jp.setRejectionReason(decision.rejectionReason());
            jp.setDemoData(post.demoData());
            jp.setDiscoveredAt(post.discoveredAt() != null ? post.discoveredAt() : Instant.now());
            jobPostRepo.save(jp);

            if (decision.status() == JobPost.Status.RELEVANT) {
                relevant++;
            } else if (decision.status() == JobPost.Status.REJECTED) {
                rejected++;
            }

            if (email != null && !email.isBlank() && decision.status() != JobPost.Status.REJECTED) {
                upsertRecruiter(jp, email, post.demoData());
                recruitersAddedOrUpdated++;
            }
        }

        history.setTotalFound(total);
        history.setRelevantCount(relevant);
        history.setRejectedCount(rejected);
        history.setRecruitersExtracted(recruitersAddedOrUpdated);
        history.setSourceMode(execution.sourceMode());
        history.setStatus("COMPLETED");
        history.setCompletedAt(Instant.now());
        if (execution.notes() != null) {
            history.setErrorMessage(execution.notes());
        }
        return toSearchHistoryDto(searchHistoryRepo.save(history));
    }

    @Transactional
    public ApiDtos.JobPostResponse updateStatus(Long id, ApiDtos.JobStatusUpdateRequest req) {
        JobPost jp = jobPostRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job post not found: " + id));
        if (req.status() != null) {
            jp.setStatus(req.status());
        }
        if (req.rejectionReason() != null) {
            jp.setRejectionReason(req.rejectionReason());
        } else if (req.status() == JobPost.Status.RELEVANT) {
            jp.setRejectionReason(null);
        }
        JobPost saved = jobPostRepo.save(jp);
        if (saved.getStatus() == JobPost.Status.RELEVANT
                && saved.getRecruiterEmail() != null
                && !saved.getRecruiterEmail().isBlank()) {
            upsertRecruiter(saved, saved.getRecruiterEmail(), saved.isDemoData());
        }
        return toResponse(saved);
    }

    private void upsertRecruiter(JobPost jp, String email, boolean demoData) {
        String normalized = email.trim().toLowerCase();
        Recruiter r = recruiterRepo.findByEmailIgnoreCase(normalized).orElseGet(Recruiter::new);
        boolean isNew = r.getId() == null;
        if (isNew) {
            r.setEmail(normalized);
            r.setOutreachStatus(Recruiter.OutreachStatus.PENDING);
            r.setDiscoveredAt(jp.getDiscoveredAt());
        }
        r.setName(jp.getRecruiterName() != null && !jp.getRecruiterName().isBlank() ? jp.getRecruiterName() : normalized);
        if (jp.getCompanyName() != null) r.setCompanyName(jp.getCompanyName());
        if (jp.getJobRole() != null) r.setJobRole(jp.getJobRole());
        if (jp.getJobDescription() != null) r.setJobDescription(jp.getJobDescription());
        if (jp.getRecruiterLinkedinUrl() != null) r.setLinkedinProfileUrl(jp.getRecruiterLinkedinUrl());
        if (jp.getPostUrl() != null) r.setLastPostUrl(jp.getPostUrl());
        r.setDemoData(demoData);
        r.setEmailVerifiedStatus(strictFilterService.isValidEmailSyntax(normalized)
                ? Recruiter.EmailVerificationStatus.VALID
                : Recruiter.EmailVerificationStatus.INVALID);
        recruiterRepo.save(r);
    }

    private List<String> resolveDefaultKeywords(Candidate candidate) {
        if (candidate != null) {
            List<String> roles = new ArrayList<>();
            roles.add(candidate.getPrimaryRole());
            roles.addAll(jsonHelper.fromJsonList(candidate.getTargetRolesJson()));
            return roles.stream().distinct().toList();
        }
        return settingsService.getCsvList(SettingsService.KEY_DEFAULT_SEARCH_KEYWORDS);
    }

    public ApiDtos.JobPostResponse toResponse(JobPost j) {
        return new ApiDtos.JobPostResponse(
                j.getId(),
                j.getCandidate() != null ? j.getCandidate().getId() : null,
                j.getCandidate() != null ? j.getCandidate().getName() : null,
                j.getPostUrl(),
                j.getRecruiterName(),
                j.getRecruiterLinkedinUrl(),
                j.getRecruiterEmail(),
                j.getCompanyName(),
                j.getJobRole(),
                j.getSearchKeyword(),
                j.getJobDescription(),
                j.getLocationDetected(),
                j.getStatus(),
                j.getRejectionReason(),
                j.isDemoData(),
                j.getDiscoveredAt()
        );
    }

    public ApiDtos.SearchHistoryDto toSearchHistoryDto(SearchHistory s) {
        return new ApiDtos.SearchHistoryDto(
                s.getId(),
                s.getCandidate() != null ? s.getCandidate().getId() : null,
                s.getCandidate() != null ? s.getCandidate().getName() : null,
                jsonHelper.fromJsonList(s.getKeywordsJson()),
                s.getLocationFilter(),
                s.getTimeWindow(),
                s.getTotalFound(),
                s.getRelevantCount(),
                s.getRejectedCount(),
                s.getRecruitersExtracted(),
                s.getSourceMode(),
                s.getStatus(),
                s.getStartedAt(),
                s.getCompletedAt()
        );
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }
}
