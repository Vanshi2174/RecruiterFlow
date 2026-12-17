package com.recruitflow.service;

import com.recruitflow.config.AppProperties;
import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.Candidate;
import com.recruitflow.entity.JobPost;
import com.recruitflow.entity.Resume;
import com.recruitflow.exception.ResourceNotFoundException;
import com.recruitflow.integration.document.DocumentLockService;
import com.recruitflow.integration.document.DocxResumeProcessor;
import com.recruitflow.integration.document.PdfResumeProcessor;
import com.recruitflow.integration.gemini.GeminiClientService;
import com.recruitflow.repository.JobPostRepository;
import com.recruitflow.repository.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Service
public class ResumeCustomizationService {

    private final ResumeRepository resumeRepo;
    private final JobPostRepository jobPostRepo;
    private final CandidateService candidateService;
    private final SettingsService settingsService;
    private final StrictFilterService strictFilterService;
    private final DocumentLockService lockService;
    private final DocxResumeProcessor docxProcessor;
    private final PdfResumeProcessor pdfProcessor;
    private final GeminiClientService geminiClient;
    private final AppProperties appProperties;
    private final JsonHelper jsonHelper;

    public ResumeCustomizationService(
            ResumeRepository resumeRepo,
            JobPostRepository jobPostRepo,
            CandidateService candidateService,
            SettingsService settingsService,
            StrictFilterService strictFilterService,
            DocumentLockService lockService,
            DocxResumeProcessor docxProcessor,
            PdfResumeProcessor pdfProcessor,
            GeminiClientService geminiClient,
            AppProperties appProperties,
            JsonHelper jsonHelper
    ) {
        this.resumeRepo = resumeRepo;
        this.jobPostRepo = jobPostRepo;
        this.candidateService = candidateService;
        this.settingsService = settingsService;
        this.strictFilterService = strictFilterService;
        this.lockService = lockService;
        this.docxProcessor = docxProcessor;
        this.pdfProcessor = pdfProcessor;
        this.geminiClient = geminiClient;
        this.appProperties = appProperties;
        this.jsonHelper = jsonHelper;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.ResumeResponse> listAll(Long candidateId) {
        List<Resume> list = candidateId != null
                ? resumeRepo.findByCandidateIdOrderByCreatedAtDesc(candidateId)
                : resumeRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(candidateService::toResumeResponse).toList();
    }

    @Transactional
    public ApiDtos.ResumeResponse customizeResume(ApiDtos.ResumeCustomizeRequest req) {
        Candidate candidate = candidateService.findEntity(req.candidateId());
        Resume baseResume = resolveBaseResume(candidate.getId(), req.baseResumeId());
        JobPost jobPost = req.jobPostId() != null
                ? jobPostRepo.findById(req.jobPostId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job post not found: " + req.jobPostId()))
                : null;

        String targetRole = (req.customJobRole() != null && !req.customJobRole().isBlank())
                ? req.customJobRole().trim()
                : (jobPost != null ? jobPost.getJobRole() : candidate.getPrimaryRole());

        String targetJd = (req.customJobDescription() != null && !req.customJobDescription().isBlank())
                ? req.customJobDescription().trim()
                : (jobPost != null ? jobPost.getJobDescription() : "Looking for " + targetRole + " with strong enterprise delivery.");

        List<String> actualSkills = jsonHelper.fromJsonList(candidate.getTechnicalSkillsJson());
        List<String> matchedKeywords = strictFilterService.extractMatchedJdKeywords(targetJd, actualSkills);

        return lockService.executeLocked(() -> {
            Path sourcePath = Paths.get(baseResume.getStoragePath());
            DocxResumeProcessor.ExtractedResumeStructure extracted;
            Path sourceDocxForRewrite = sourcePath;

            Path scratchDir = Paths.get(appProperties.getStorage().getRoot(), "customized", candidate.getCandidateKey());
            Files.createDirectories(scratchDir);
            long epoch = System.currentTimeMillis();

            if ("PDF".equalsIgnoreCase(baseResume.getFileType())) {
                List<String> pdfLines = pdfProcessor.extractLines(sourcePath);
                extracted = docxProcessor.classifyParagraphs(pdfLines);
                sourceDocxForRewrite = scratchDir.resolve("converted_source_" + epoch + ".docx");
                docxProcessor.createStructuredDocx(
                        sourceDocxForRewrite,
                        candidate.getName(),
                        buildContactLine(candidate),
                        extracted.summary(),
                        extracted.experienceParagraphs(),
                        extracted.skillsLines()
                );
            } else {
                extracted = docxProcessor.extractStructure(sourcePath);
            }

            String apiKey = settingsService.getRawValue(SettingsService.KEY_GEMINI_API_KEY, "");
            String model = settingsService.getRawValue(SettingsService.KEY_GEMINI_MODEL, "gemini-2.0-flash");

            GeminiClientService.ResumeTailoringResult aiResult = geminiClient.tailorResume(
                    apiKey,
                    model,
                    candidate.getName(),
                    candidate.getPrimaryRole(),
                    actualSkills,
                    extracted.summary(),
                    extracted.experienceParagraphs(),
                    extracted.skillsLines(),
                    targetRole,
                    targetJd,
                    matchedKeywords
            );

            Path outDocx = scratchDir.resolve(candidate.getCandidateKey() + "_tailored_" + epoch + ".docx");
            Path outPdf = scratchDir.resolve(candidate.getCandidateKey() + "_tailored_" + epoch + ".pdf");

            docxProcessor.rewritePreservingStyles(
                    sourceDocxForRewrite,
                    outDocx,
                    aiResult.rewrittenSummary(),
                    aiResult.rewrittenParagraphs(),
                    aiResult.rewrittenSkills()
            );
            pdfProcessor.renderDocxToPdf(outDocx, outPdf);

            Resume customized = new Resume();
            customized.setCandidate(candidate);
            customized.setVersionLabel("Tailored: " + truncate(targetRole, 45));
            customized.setOriginalFilename(outPdf.getFileName().toString());
            customized.setFileType("DOCX");
            customized.setStoragePath(outDocx.toAbsolutePath().toString());
            customized.setCustomizedFromResume(baseResume);
            customized.setJobPost(jobPost);
            customized.setApprovalStatus(Resume.ApprovalStatus.DRAFT);
            customized.setExtractedSummary(aiResult.rewrittenSummary());
            customized.setExtractedExperienceJson(jsonHelper.toJson(aiResult.rewrittenParagraphs()));
            customized.setExtractedSkillsJson(jsonHelper.toJson(aiResult.rewrittenSkills()));
            customized.setCustomizedDocxPath(outDocx.toAbsolutePath().toString());
            customized.setCustomizedPdfPath(outPdf.toAbsolutePath().toString());
            customized.setAiProviderUsed(aiResult.providerUsed());
            customized.setAiModelUsed(aiResult.modelUsed());
            customized.setCustomizationNotes(aiResult.notes());

            return candidateService.toResumeResponse(resumeRepo.save(customized));
        });
    }

    @Transactional
    public ApiDtos.ResumeResponse updateApproval(Long resumeId, Resume.ApprovalStatus status) {
        Resume r = resumeRepo.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + resumeId));
        r.setApprovalStatus(status);
        return candidateService.toResumeResponse(resumeRepo.save(r));
    }

    public Path resolveDownloadPath(Long resumeId, String format) {
        Resume r = resumeRepo.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + resumeId));
        String fmt = format == null ? "pdf" : format.toLowerCase();
        if ("docx".equals(fmt)) {
            String pathStr = r.getCustomizedDocxPath() != null ? r.getCustomizedDocxPath() : r.getStoragePath();
            Path p = Paths.get(pathStr);
            if (!Files.exists(p)) {
                throw new ResourceNotFoundException("DOCX file unavailable for resume " + resumeId);
            }
            return p;
        }
        String pdfStr = r.getCustomizedPdfPath() != null ? r.getCustomizedPdfPath() : r.getStoragePath();
        Path p = Paths.get(pdfStr);
        if (!Files.exists(p)) {
            throw new ResourceNotFoundException("PDF file unavailable for resume " + resumeId);
        }
        return p;
    }

    private Resume resolveBaseResume(Long candidateId, Long baseResumeId) {
        if (baseResumeId != null) {
            return resumeRepo.findById(baseResumeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Base resume not found: " + baseResumeId));
        }
        return resumeRepo.findByCandidateIdOrderByCreatedAtDesc(candidateId).stream()
                .filter(r -> r.getApprovalStatus() == Resume.ApprovalStatus.ORIGINAL || r.isDefaultResume())
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No base resume uploaded for candidate: " + candidateId));
    }

    private String buildContactLine(Candidate c) {
        return String.join(" | ",
                c.getEmail() != null ? c.getEmail() : "",
                c.getPhone() != null ? c.getPhone() : "",
                c.getLocation() != null ? c.getLocation() : "",
                c.getWorkAuth() != null ? c.getWorkAuth() : ""
        ).replaceAll("(\\|\\s*)+$", "");
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
