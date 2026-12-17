package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.service.CandidateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/candidates")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @GetMapping
    public List<ApiDtos.CandidateResponse> listAll() {
        return candidateService.listAll();
    }

    @GetMapping("/{id}")
    public ApiDtos.CandidateResponse getById(@PathVariable Long id) {
        return candidateService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.CandidateResponse create(@Valid @RequestBody ApiDtos.CandidateRequest request) {
        return candidateService.create(request);
    }

    @PutMapping("/{id}")
    public ApiDtos.CandidateResponse update(@PathVariable Long id, @Valid @RequestBody ApiDtos.CandidateRequest request) {
        return candidateService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        candidateService.delete(id);
    }

    @GetMapping("/{id}/resumes")
    public List<ApiDtos.ResumeResponse> listResumes(@PathVariable Long id) {
        return candidateService.listResumes(id);
    }

    @PostMapping("/{id}/resumes")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.ResumeResponse uploadResume(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "versionLabel", required = false) String versionLabel,
            @RequestParam(value = "setDefault", defaultValue = "false") boolean setDefault
    ) throws IOException {
        return candidateService.uploadResume(id, file, versionLabel, setDefault);
    }
}
