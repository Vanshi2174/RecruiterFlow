package com.recruitflow.integration.gemini;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recruitflow.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class GeminiClientService {

    private static final Logger log = LoggerFactory.getLogger(GeminiClientService.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GeminiClientService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public record ResumeTailoringResult(
            String rewrittenSummary,
            List<String> rewrittenParagraphs,
            List<String> rewrittenSkills,
            String providerUsed,
            String modelUsed,
            String notes
    ) {}

    public boolean isConfigured(String overrideApiKey) {
        String key = resolveApiKey(overrideApiKey);
        return key != null && !key.isBlank() && !key.contains("YourGeminiApiKeyHere");
    }

    public ResumeTailoringResult tailorResume(
            String overrideApiKey,
            String overrideModel,
            String candidateName,
            String primaryRole,
            List<String> candidateActualSkills,
            String originalSummary,
            List<String> originalExperience,
            List<String> originalSkills,
            String jobRole,
            String jobDescription,
            List<String> matchedKeywords
    ) {
        String apiKey = resolveApiKey(overrideApiKey);
        String model = (overrideModel != null && !overrideModel.isBlank())
                ? overrideModel
                : appProperties.getGemini().getModel();

        if (!isConfigured(apiKey)) {
            return deterministicFallback(
                    candidateName, primaryRole, candidateActualSkills,
                    originalSummary, originalExperience, originalSkills,
                    jobRole, matchedKeywords
            );
        }

        try {
            String prompt = buildResumePrompt(
                    candidateName, primaryRole, candidateActualSkills,
                    originalSummary, originalExperience, originalSkills,
                    jobRole, jobDescription, matchedKeywords
            );
            String jsonText = callGeminiJson(apiKey, model, prompt);
            JsonNode root = objectMapper.readTree(jsonText);

            String summary = root.path("rewritten_summary").asText(originalSummary);
            List<String> paragraphs = new ArrayList<>();
            if (root.has("rewritten_paragraphs") && root.get("rewritten_paragraphs").isArray()) {
                for (JsonNode n : root.get("rewritten_paragraphs")) {
                    paragraphs.add(n.asText());
                }
            } else {
                paragraphs.addAll(originalExperience);
            }
            List<String> skills = new ArrayList<>();
            if (root.has("rewritten_skills") && root.get("rewritten_skills").isArray()) {
                for (JsonNode n : root.get("rewritten_skills")) {
                    skills.add(n.asText());
                }
            } else {
                skills.addAll(originalSkills);
            }

            return new ResumeTailoringResult(
                    summary,
                    paragraphs,
                    skills,
                    "GEMINI",
                    model,
                    "Customized via Google Gemini API preserving factual accuracy and original history."
            );
        } catch (Exception e) {
            log.warn("Gemini API call failed ({}); falling back to deterministic keyword alignment.", e.getMessage());
            ResumeTailoringResult fallback = deterministicFallback(
                    candidateName, primaryRole, candidateActualSkills,
                    originalSummary, originalExperience, originalSkills,
                    jobRole, matchedKeywords
            );
            return new ResumeTailoringResult(
                    fallback.rewrittenSummary(),
                    fallback.rewrittenParagraphs(),
                    fallback.rewrittenSkills(),
                    "LOCAL_FALLBACK",
                    "rule-based-alignment",
                    "Gemini unavailable (" + e.getMessage() + "); applied factual keyword alignment locally."
            );
        }
    }

    public String generateEmailHook(
            String overrideApiKey,
            String overrideModel,
            String candidateName,
            String experience,
            List<String> topThreeSkills,
            String jobRole,
            String jobDescription
    ) {
        String skillsPhrase = topThreeSkills.isEmpty()
                ? "enterprise backend architecture and cloud delivery"
                : String.join(", ", topThreeSkills);
        String defaultHook = String.format(
                "With %s of experience in %s, my hands-on background with %s aligns directly with your %s requirement.",
                experience != null && !experience.isBlank() ? experience : "proven",
                jobRole,
                skillsPhrase,
                jobRole
        );

        String apiKey = resolveApiKey(overrideApiKey);
        String model = (overrideModel != null && !overrideModel.isBlank())
                ? overrideModel
                : appProperties.getGemini().getModel();
        if (!isConfigured(apiKey)) {
            return defaultHook;
        }

        try {
            String prompt = """
                Write a concise 1-to-2 sentence outreach hook for a recruiter email.
                Candidate: %s (%s experience)
                Top verified matching skills from candidate's actual profile: %s
                Target Role: %s
                Job Description excerpt: %s
                Rules:
                - Mention the top matching skills naturally.
                - Do NOT invent any companies, metrics, or skills not provided.
                - Return JSON with exactly one field: {"hook": "..."}
                """.formatted(candidateName, experience, skillsPhrase, jobRole,
                    jobDescription != null ? jobDescription.substring(0, Math.min(jobDescription.length(), 1200)) : "");
            String jsonText = callGeminiJson(apiKey, model, prompt);
            JsonNode root = objectMapper.readTree(jsonText);
            String hook = root.path("hook").asText("").trim();
            return hook.isEmpty() ? defaultHook : hook;
        } catch (Exception e) {
            log.warn("Gemini email hook generation failed: {}", e.getMessage());
            return defaultHook;
        }
    }

    public String generateFollowUpValueProposition(
            String overrideApiKey,
            String overrideModel,
            String candidateName,
            List<String> topSkills,
            String jobRole,
            String jobDescription
    ) {
        String skillsPhrase = topSkills.isEmpty() ? "enterprise engineering" : String.join(", ", topSkills);
        String fallback = String.format(
                "%s brings production-proven expertise in %s and is immediately available to interview for the %s engagement.",
                candidateName, skillsPhrase, jobRole
        );

        String apiKey = resolveApiKey(overrideApiKey);
        String model = (overrideModel != null && !overrideModel.isBlank())
                ? overrideModel
                : appProperties.getGemini().getModel();
        if (!isConfigured(apiKey)) {
            return fallback;
        }

        try {
            String prompt = """
                Generate a concise 1-to-2 sentence follow-up value proposition linking the candidate's verified skills to the job description.
                Candidate: %s
                Verified Skills: %s
                Role: %s
                Job Description excerpt: %s
                Return JSON: {"value_proposition": "..."}
                """.formatted(candidateName, skillsPhrase, jobRole,
                    jobDescription != null ? jobDescription.substring(0, Math.min(jobDescription.length(), 900)) : "");
            String jsonText = callGeminiJson(apiKey, model, prompt);
            JsonNode root = objectMapper.readTree(jsonText);
            String vp = root.path("value_proposition").asText("").trim();
            return vp.isEmpty() ? fallback : vp;
        } catch (Exception e) {
            log.warn("Gemini follow-up value prop generation failed: {}", e.getMessage());
            return fallback;
        }
    }

    private String callGeminiJson(String apiKey, String model, String prompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;
        Map<String, Object> payload = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.3,
                        "responseMimeType", "application/json"
                )
        );
        String body = objectMapper.writeValueAsString(payload);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Gemini HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode respNode = objectMapper.readTree(response.body());
        return respNode.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("{}");
    }

    private String buildResumePrompt(
            String candidateName,
            String primaryRole,
            List<String> actualSkills,
            String originalSummary,
            List<String> originalExperience,
            List<String> originalSkills,
            String jobRole,
            String jobDescription,
            List<String> matchedKeywords
    ) {
        return """
            You are an expert technical resume editor.
            Tailor the candidate's existing resume for the target job description while STRICTLY preserving factual accuracy.

            CRITICAL RULES:
            1. NEVER invent companies, employers, degrees, certifications, job titles, or projects.
            2. ONLY emphasize technologies that appear in the candidate's actual skills/experience AND align with the JD.
            3. Keep the same number of experience paragraphs (%d) so document styling remains intact.
            4. Return valid JSON ONLY with keys:
               - "rewritten_summary": string
               - "rewritten_paragraphs": string[]
               - "rewritten_skills": string[]

            Candidate: %s | Primary Role: %s
            Candidate Verified Skills: %s
            Target Job Role: %s
            Matched JD Keywords: %s
            Target Job Description:
            %s

            Original Summary:
            %s

            Original Experience Paragraphs:
            %s

            Original Skills Lines:
            %s
            """.formatted(
                originalExperience.size(),
                candidateName,
                primaryRole,
                String.join(", ", actualSkills),
                jobRole,
                String.join(", ", matchedKeywords),
                jobDescription,
                originalSummary,
                originalExperience.toString(),
                originalSkills.toString()
        );
    }

    private ResumeTailoringResult deterministicFallback(
            String candidateName,
            String primaryRole,
            List<String> candidateActualSkills,
            String originalSummary,
            List<String> originalExperience,
            List<String> originalSkills,
            String jobRole,
            List<String> matchedKeywords
    ) {
        List<String> focusSkills = matchedKeywords.isEmpty()
                ? candidateActualSkills.stream().limit(5).toList()
                : matchedKeywords;

        String focusText = focusSkills.isEmpty() ? primaryRole : String.join(", ", focusSkills);
        String baseSummary = (originalSummary == null || originalSummary.isBlank())
                ? candidateName + " is an experienced " + primaryRole + " specializing in " + focusText + "."
                : originalSummary;

        String tailoredSummary = baseSummary.contains(focusText)
                ? baseSummary
                : baseSummary + " Focused alignment for " + jobRole + " utilizing verified expertise in " + focusText + ".";

        List<String> tailoredExperience = new ArrayList<>(originalExperience);
        if (!tailoredExperience.isEmpty() && !focusSkills.isEmpty()) {
            String first = tailoredExperience.get(0);
            if (!first.toLowerCase().contains(focusSkills.get(0).toLowerCase())) {
                tailoredExperience.set(0, first + " (Applied skills: " + String.join(", ", focusSkills) + ")");
            }
        }

        List<String> tailoredSkills = new ArrayList<>(originalSkills);
        if (tailoredSkills.isEmpty() && !candidateActualSkills.isEmpty()) {
            tailoredSkills.add("Core Technologies: " + String.join(", ", candidateActualSkills));
        }

        return new ResumeTailoringResult(
                tailoredSummary,
                tailoredExperience,
                tailoredSkills,
                "LOCAL_FALLBACK",
                "factual-keyword-aligner",
                "Gemini API key not configured; tailored using verified candidate skills matching the job description."
        );
    }

    private String resolveApiKey(String overrideApiKey) {
        if (overrideApiKey != null && !overrideApiKey.isBlank()) {
            return overrideApiKey.trim();
        }
        return appProperties.getGemini().getApiKey();
    }
}
