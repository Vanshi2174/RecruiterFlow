package com.recruitflow.service;

import com.recruitflow.config.AppProperties;
import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.Candidate;
import com.recruitflow.entity.Resume;
import com.recruitflow.exception.DuplicateResourceException;
import com.recruitflow.exception.ResourceNotFoundException;
import com.recruitflow.integration.document.DocxResumeProcessor;
import com.recruitflow.integration.document.PdfResumeProcessor;
import com.recruitflow.repository.CandidateRepository;
import com.recruitflow.repository.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepo;
    private final ResumeRepository resumeRepo;
    private final DocxResumeProcessor docxProcessor;
    private final PdfResumeProcessor pdfProcessor;
    private final AppProperties appProperties;
    private final JsonHelper jsonHelper;

    public CandidateService(
            CandidateRepository candidateRepo,
            ResumeRepository resumeRepo,
            DocxResumeProcessor docxProcessor,
            PdfResumeProcessor pdfProcessor,
            AppProperties appProperties,
            JsonHelper jsonHelper
    ) {
        this.candidateRepo = candidateRepo;
        this.resumeRepo = resumeRepo;
        this.docxProcessor = docxProcessor;
        this.pdfProcessor = pdfProcessor;
        this.appProperties = appProperties;
        this.jsonHelper = jsonHelper;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.CandidateResponse> listAll() {
        return candidateRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApiDtos.CandidateResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public Candidate findEntity(Long id) {
        return candidateRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found: " + id));
    }

    @Transactional
    public ApiDtos.CandidateResponse create(ApiDtos.CandidateRequest req) {
        if (candidateRepo.findByEmailIgnoreCase(req.email()).isPresent()) {
            throw new DuplicateResourceException("Candidate email already exists: " + req.email());
        }
        String key = (req.candidateKey() != null && !req.candidateKey().isBlank())
                ? req.candidateKey().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_")
                : req.name().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_") + "_" + UUID.randomUUID().toString().substring(0, 4);

        Candidate c = new Candidate();
        c.setCandidateKey(key);
        applyRequest(c, req);
        return toResponse(candidateRepo.save(c));
    }

    @Transactional
    public ApiDtos.CandidateResponse update(Long id, ApiDtos.CandidateRequest req) {
        Candidate c = findEntity(id);
        candidateRepo.findByEmailIgnoreCase(req.email()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Another candidate already uses email: " + req.email());
            }
        });
        applyRequest(c, req);
        return toResponse(candidateRepo.save(c));
    }

    @Transactional
    public void delete(Long id) {
        Candidate c = findEntity(id);
        candidateRepo.delete(c);
    }

    @Transactional
    public ApiDtos.ResumeResponse uploadResume(Long candidateId, MultipartFile file, String versionLabel, boolean setDefault) throws IOException {
        Candidate candidate = findEntity(candidateId);
        String origName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.docx";
        String lower = origName.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".docx") && !lower.endsWith(".pdf")) {
            throw new IllegalArgumentException("Only DOCX and PDF resume files are supported.");
        }
        String fileType = lower.endsWith(".pdf") ? "PDF" : "DOCX";

        Path candidateDir = Paths.get(appProperties.getStorage().getRoot(), "resumes", candidate.getCandidateKey());
        Files.createDirectories(candidateDir);
        String safeFile = System.currentTimeMillis() + "_" + origName.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path storedPath = candidateDir.resolve(safeFile);
        file.transferTo(storedPath);

        DocxResumeProcessor.ExtractedResumeStructure structure;
        if ("DOCX".equals(fileType)) {
            structure = docxProcessor.extractStructure(storedPath);
        } else {
            List<String> pdfLines = pdfProcessor.extractLines(storedPath);
            structure = docxProcessor.classifyParagraphs(pdfLines);
        }

        if (setDefault) {
            for (Resume existing : resumeRepo.findByCandidateIdOrderByCreatedAtDesc(candidateId)) {
                existing.setDefaultResume(false);
                resumeRepo.save(existing);
            }
        }

        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setVersionLabel(versionLabel != null && !versionLabel.isBlank() ? versionLabel.trim() : "Uploaded " + fileType);
        resume.setOriginalFilename(origName);
        resume.setFileType(fileType);
        resume.setStoragePath(storedPath.toAbsolutePath().toString());
        resume.setExtractedSummary(structure.summary());
        resume.setExtractedExperienceJson(jsonHelper.toJson(structure.experienceParagraphs()));
        resume.setExtractedSkillsJson(jsonHelper.toJson(structure.skillsLines()));
        resume.setDefaultResume(setDefault || resumeRepo.findByCandidateIdOrderByCreatedAtDesc(candidateId).isEmpty());
        resume.setApprovalStatus(Resume.ApprovalStatus.ORIGINAL);

        return toResumeResponse(resumeRepo.save(resume));
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.ResumeResponse> listResumes(Long candidateId) {
        return resumeRepo.findByCandidateIdOrderByCreatedAtDesc(candidateId).stream()
                .map(this::toResumeResponse)
                .toList();
    }

    private void applyRequest(Candidate c, ApiDtos.CandidateRequest req) {
        c.setName(req.name().trim());
        c.setEmail(req.email().trim().toLowerCase(Locale.ROOT));
        c.setPhone(req.phone());
        c.setLinkedinUrl(req.linkedinUrl());
        c.setLocation(req.location());
        c.setRelocation(req.relocation() != null ? req.relocation() : "Yes");
        c.setWorkAuth(req.workAuth());
        c.setAvailability(req.availability() != null ? req.availability() : "Immediate");
        c.setExperience(req.experience());
        c.setPrimaryRole(req.primaryRole().trim());
        c.setTargetRolesJson(jsonHelper.toJson(req.targetRoles() != null ? req.targetRoles() : List.of(req.primaryRole())));
        c.setExclusionKeywordsJson(jsonHelper.toJson(req.exclusionKeywords() != null ? req.exclusionKeywords() : List.of("hotlist", "fulltime", "available consultants")));
        c.setTechnicalSkillsJson(jsonHelper.toJson(req.technicalSkills() != null ? req.technicalSkills() : List.of()));
        c.setCustomizerStrategy(req.customizerStrategy() != null && !req.customizerStrategy().isBlank() ? req.customizerStrategy() : "DEFAULT");
        c.setTeamLeadEmail(req.teamLeadEmail());
        if (req.active() != null) {
            c.setActive(req.active());
        }
    }

    public ApiDtos.CandidateResponse toResponse(Candidate c) {
        List<ApiDtos.ResumeResponse> resumes = resumeRepo.findByCandidateIdOrderByCreatedAtDesc(c.getId()).stream()
                .map(this::toResumeResponse)
                .toList();
        return new ApiDtos.CandidateResponse(
                c.getId(),
                c.getCandidateKey(),
                c.getName(),
                c.getEmail(),
                c.getPhone(),
                c.getLinkedinUrl(),
                c.getLocation(),
                c.getRelocation(),
                c.getWorkAuth(),
                c.getAvailability(),
                c.getExperience(),
                c.getPrimaryRole(),
                jsonHelper.fromJsonList(c.getTargetRolesJson()),
                jsonHelper.fromJsonList(c.getExclusionKeywordsJson()),
                jsonHelper.fromJsonList(c.getTechnicalSkillsJson()),
                c.getCustomizerStrategy(),
                c.getTeamLeadEmail(),
                c.isActive(),
                resumes,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    public ApiDtos.ResumeResponse toResumeResponse(Resume r) {
        return new ApiDtos.ResumeResponse(
                r.getId(),
                r.getCandidate().getId(),
                r.getCandidate().getName(),
                r.getVersionLabel(),
                r.getOriginalFilename(),
                r.getFileType(),
                r.isDefaultResume(),
                r.getCustomizedFromResume() != null ? r.getCustomizedFromResume().getId() : null,
                r.getJobPost() != null ? r.getJobPost().getId() : null,
                r.getJobPost() != null ? r.getJobPost().getJobRole() : null,
                r.getApprovalStatus(),
                r.getExtractedSummary(),
                jsonHelper.fromJsonList(r.getExtractedExperienceJson()),
                jsonHelper.fromJsonList(r.getExtractedSkillsJson()),
                r.getCustomizedDocxPath() != null && Files.exists(Paths.get(r.getCustomizedDocxPath())),
                (r.getCustomizedPdfPath() != null && Files.exists(Paths.get(r.getCustomizedPdfPath())))
                        || ("PDF".equalsIgnoreCase(r.getFileType()) && Files.exists(Paths.get(r.getStoragePath()))),
                r.getAiProviderUsed(),
                r.getAiModelUsed(),
                r.getCustomizationNotes(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}
