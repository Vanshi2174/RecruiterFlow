package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.service.AnalyticsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public ApiDtos.AnalyticsResponse getAnalytics(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate
    ) {
        return analyticsService.computeAnalytics(candidateId, fromDate, toDate);
    }

    @GetMapping(value = "/report.html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> downloadHtmlReport(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate
    ) {
        String html = analyticsService.renderHtmlReport(candidateId, fromDate, toDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"recruitflow_analytics_report.html\"")
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }
}
