package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.Resume;
import com.recruitflow.service.ResumeCustomizationService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeController {

    private final ResumeCustomizationService customizationService;

    public ResumeController(ResumeCustomizationService customizationService) {
        this.customizationService = customizationService;
    }

    @GetMapping
    public List<ApiDtos.ResumeResponse> listAll(@RequestParam(required = false) Long candidateId) {
        return customizationService.listAll(candidateId);
    }

    @PostMapping("/customize")
    public ApiDtos.ResumeResponse customize(@RequestBody ApiDtos.ResumeCustomizeRequest request) {
        return customizationService.customizeResume(request);
    }

    @PostMapping("/{id}/approve")
    public ApiDtos.ResumeResponse approve(@PathVariable Long id) {
        return customizationService.updateApproval(id, Resume.ApprovalStatus.APPROVED);
    }

    @PostMapping("/{id}/reject")
    public ApiDtos.ResumeResponse reject(@PathVariable Long id) {
        return customizationService.updateApproval(id, Resume.ApprovalStatus.REJECTED);
    }

    @GetMapping("/{id}/download/{format}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable String format) {
        Path filePath = customizationService.resolveDownloadPath(id, format);
        MediaType mediaType = "docx".equalsIgnoreCase(format)
                ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                : MediaType.APPLICATION_PDF;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filePath.getFileName() + "\"")
                .body(new FileSystemResource(filePath));
    }
}
