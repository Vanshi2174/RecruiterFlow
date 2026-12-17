package com.recruitflow.service;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.Recruiter;
import com.recruitflow.exception.DuplicateResourceException;
import com.recruitflow.exception.ResourceNotFoundException;
import com.recruitflow.repository.RecruiterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class RecruiterService {

    private final RecruiterRepository recruiterRepo;
    private final StrictFilterService strictFilterService;

    public RecruiterService(RecruiterRepository recruiterRepo, StrictFilterService strictFilterService) {
        this.recruiterRepo = recruiterRepo;
        this.strictFilterService = strictFilterService;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.RecruiterResponse> search(
            Recruiter.OutreachStatus outreachStatus,
            Recruiter.EmailVerificationStatus verifiedStatus,
            String query,
            String sortBy
    ) {
        List<Recruiter> list = recruiterRepo.searchRecruiters(outreachStatus, verifiedStatus, query);
        Comparator<Recruiter> comparator = switch (sortBy != null ? sortBy : "discovered_desc") {
            case "name_asc" -> Comparator.comparing(Recruiter::getName, String.CASE_INSENSITIVE_ORDER);
            case "company_asc" -> Comparator.comparing(r -> r.getCompanyName() != null ? r.getCompanyName() : "", String.CASE_INSENSITIVE_ORDER);
            case "discovered_asc" -> Comparator.comparing(Recruiter::getDiscoveredAt);
            default -> Comparator.comparing(Recruiter::getDiscoveredAt).reversed();
        };
        return list.stream().sorted(comparator).map(this::toResponse).toList();
    }

    @Transactional
    public ApiDtos.RecruiterResponse create(ApiDtos.RecruiterUpdateRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        if (recruiterRepo.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Duplicate recruiter email detected: " + normalizedEmail);
        }
        Recruiter r = new Recruiter();
        r.setDiscoveredAt(Instant.now());
        applyUpdate(r, req);
        r.setDemoData(false);
        return toResponse(recruiterRepo.save(r));
    }

    @Transactional
    public ApiDtos.RecruiterResponse update(Long id, ApiDtos.RecruiterUpdateRequest req) {
        Recruiter r = recruiterRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter not found: " + id));
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        recruiterRepo.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Another recruiter already has email: " + normalizedEmail);
            }
        });
        applyUpdate(r, req);
        return toResponse(recruiterRepo.save(r));
    }

    @Transactional
    public ApiDtos.RecruiterResponse verifyEmail(Long id) {
        Recruiter r = recruiterRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter not found: " + id));
        r.setEmailVerifiedStatus(strictFilterService.isValidEmailSyntax(r.getEmail())
                ? Recruiter.EmailVerificationStatus.VALID
                : Recruiter.EmailVerificationStatus.INVALID);
        return toResponse(recruiterRepo.save(r));
    }

    @Transactional
    public void delete(Long id) {
        Recruiter r = recruiterRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter not found: " + id));
        recruiterRepo.delete(r);
    }

    private void applyUpdate(Recruiter r, ApiDtos.RecruiterUpdateRequest req) {
        r.setName(req.name().trim());
        r.setEmail(req.email().trim().toLowerCase(Locale.ROOT));
        r.setCompanyName(req.companyName());
        r.setJobRole(req.jobRole());
        r.setJobDescription(req.jobDescription());
        r.setLinkedinProfileUrl(req.linkedinProfileUrl());
        r.setLastPostUrl(req.lastPostUrl());
        if (req.emailVerifiedStatus() != null) {
            r.setEmailVerifiedStatus(req.emailVerifiedStatus());
        } else {
            r.setEmailVerifiedStatus(strictFilterService.isValidEmailSyntax(r.getEmail())
                    ? Recruiter.EmailVerificationStatus.VALID
                    : Recruiter.EmailVerificationStatus.INVALID);
        }
        if (req.outreachStatus() != null) {
            r.setOutreachStatus(req.outreachStatus());
        }
        r.setNotes(req.notes());
    }

    public ApiDtos.RecruiterResponse toResponse(Recruiter r) {
        return new ApiDtos.RecruiterResponse(
                r.getId(),
                r.getName(),
                r.getEmail(),
                r.getCompanyName(),
                r.getJobRole(),
                r.getJobDescription(),
                r.getLinkedinProfileUrl(),
                r.getLastPostUrl(),
                r.getEmailVerifiedStatus(),
                r.getOutreachStatus(),
                r.getDiscoveredAt(),
                r.getNotes(),
                r.isDemoData()
        );
    }
}
