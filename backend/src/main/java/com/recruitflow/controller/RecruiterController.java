package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.Recruiter;
import com.recruitflow.service.RecruiterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recruiters")
public class RecruiterController {

    private final RecruiterService recruiterService;

    public RecruiterController(RecruiterService recruiterService) {
        this.recruiterService = recruiterService;
    }

    @GetMapping
    public List<ApiDtos.RecruiterResponse> list(
            @RequestParam(required = false) Recruiter.OutreachStatus outreachStatus,
            @RequestParam(required = false) Recruiter.EmailVerificationStatus verifiedStatus,
            @RequestParam(required = false) String query,
            @RequestParam(required = false, defaultValue = "discovered_desc") String sortBy
    ) {
        return recruiterService.search(outreachStatus, verifiedStatus, query, sortBy);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.RecruiterResponse create(@Valid @RequestBody ApiDtos.RecruiterUpdateRequest request) {
        return recruiterService.create(request);
    }

    @PutMapping("/{id}")
    public ApiDtos.RecruiterResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ApiDtos.RecruiterUpdateRequest request
    ) {
        return recruiterService.update(id, request);
    }

    @PostMapping("/{id}/verify")
    public ApiDtos.RecruiterResponse verifyEmail(@PathVariable Long id) {
        return recruiterService.verifyEmail(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        recruiterService.delete(id);
    }
}
