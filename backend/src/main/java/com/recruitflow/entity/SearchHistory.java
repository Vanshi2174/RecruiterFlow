package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "search_history", indexes = {
        @Index(name = "idx_search_candidate", columnList = "candidate_id"),
        @Index(name = "idx_search_started_at", columnList = "started_at")
})
public class SearchHistory extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;

    @Column(name = "keywords_json", nullable = false, columnDefinition = "TEXT")
    private String keywordsJson;

    @Column(name = "location_filter", nullable = false, length = 150)
    private String locationFilter = "United States (geoUrn=103644278)";

    @Column(name = "time_window", nullable = false, length = 40)
    private String timeWindow = "LAST_24_HOURS";

    @Column(name = "total_found", nullable = false)
    private int totalFound = 0;

    @Column(name = "relevant_count", nullable = false)
    private int relevantCount = 0;

    @Column(name = "rejected_count", nullable = false)
    private int rejectedCount = 0;

    @Column(name = "recruiters_extracted", nullable = false)
    private int recruitersExtracted = 0;

    @Column(name = "source_mode", nullable = false, length = 40)
    private String sourceMode = "DEMO_SIMULATION";

    @Column(nullable = false, length = 32)
    private String status = "COMPLETED";

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate candidate) { this.candidate = candidate; }
    public String getKeywordsJson() { return keywordsJson; }
    public void setKeywordsJson(String keywordsJson) { this.keywordsJson = keywordsJson; }
    public String getLocationFilter() { return locationFilter; }
    public void setLocationFilter(String locationFilter) { this.locationFilter = locationFilter; }
    public String getTimeWindow() { return timeWindow; }
    public void setTimeWindow(String timeWindow) { this.timeWindow = timeWindow; }
    public int getTotalFound() { return totalFound; }
    public void setTotalFound(int totalFound) { this.totalFound = totalFound; }
    public int getRelevantCount() { return relevantCount; }
    public void setRelevantCount(int relevantCount) { this.relevantCount = relevantCount; }
    public int getRejectedCount() { return rejectedCount; }
    public void setRejectedCount(int rejectedCount) { this.rejectedCount = rejectedCount; }
    public int getRecruitersExtracted() { return recruitersExtracted; }
    public void setRecruitersExtracted(int recruitersExtracted) { this.recruitersExtracted = recruitersExtracted; }
    public String getSourceMode() { return sourceMode; }
    public void setSourceMode(String sourceMode) { this.sourceMode = sourceMode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
