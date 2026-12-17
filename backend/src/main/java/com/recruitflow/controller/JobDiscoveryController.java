package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.JobPost;
import com.recruitflow.service.JobDiscoveryService;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobDiscoveryController {

    private final JobDiscoveryService jobDiscoveryService;

    public JobDiscoveryController(JobDiscoveryService jobDiscoveryService) {
        this.jobDiscoveryService = jobDiscoveryService;
    }

    @GetMapping
    public List<ApiDtos.JobPostResponse> list(
            @RequestParam(required = false) JobPost.Status status,
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(required = false) String query
    ) {
        return jobDiscoveryService.searchJobs(status, candidateId, fromDate, toDate, query);
    }

    @PostMapping("/discover")
    public ApiDtos.SearchHistoryDto discover(@RequestBody ApiDtos.JobDiscoveryRequest request) {
        return jobDiscoveryService.runDiscovery(request);
    }

    @GetMapping("/searches")
    public List<ApiDtos.SearchHistoryDto> recentSearches() {
        return jobDiscoveryService.getRecentSearches();
    }

    @PatchMapping("/{id}/status")
    public ApiDtos.JobPostResponse updateStatus(
            @PathVariable Long id,
            @RequestBody ApiDtos.JobStatusUpdateRequest request
    ) {
        return jobDiscoveryService.updateStatus(id, request);
    }
}
