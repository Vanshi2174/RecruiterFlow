package com.recruitflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EndToEndWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullPipelineApisWorkEndToEnd() throws Exception {
        // 1. Dashboard loads directly without auth
        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analytics.totalJobsDiscovered").isNumber())
                .andExpect(jsonPath("$.recentJobs").isArray());

        // 2. Candidates list includes seeded candidates with resumes
        String candidatesJson = mockMvc.perform(get("/api/v1/candidates"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode candidates = objectMapper.readTree(candidatesJson);
        assertThat(candidates.size()).isGreaterThanOrEqualTo(2);
        long candidateId = candidates.get(0).get("id").asLong();

        // 3. Discovery run returns summary and populates jobs
        mockMvc.perform(post("/api/v1/jobs/discover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId": %d, "keywords": ["Java Developer", "C2C"], "preferDemoFallback": true}
                                """.formatted(candidateId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 4. Resume customization produces draft DOCX + PDF and can be approved & downloaded
        String jobsJson = mockMvc.perform(get("/api/v1/jobs?status=RELEVANT"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode jobs = objectMapper.readTree(jobsJson);
        assertThat(jobs.size()).isGreaterThan(0);
        long jobId = jobs.get(0).get("id").asLong();

        String customizedJson = mockMvc.perform(post("/api/v1/resumes/customize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId": %d, "jobPostId": %d}
                                """.formatted(candidateId, jobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("DRAFT"))
                .andExpect(jsonPath("$.hasPdfOutput").value(true))
                .andReturn().getResponse().getContentAsString();
        long tailoredResumeId = objectMapper.readTree(customizedJson).get("id").asLong();

        mockMvc.perform(post("/api/v1/resumes/" + tailoredResumeId + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        mockMvc.perform(get("/api/v1/resumes/" + tailoredResumeId + "/download/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 5. All read endpoints return 200 OK cleanly
        mockMvc.perform(get("/api/v1/recruiters")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/resumes")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/outreach/history")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/followups")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/followups/due")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/replies")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/settings")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/analytics")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/linkedin/status")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/gmail/status")).andExpect(status().isOk());

        // 6. Analytics HTML report downloads cleanly
        mockMvc.perform(get("/api/v1/analytics/report.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("RecruitFlow AI")));
    }
}
