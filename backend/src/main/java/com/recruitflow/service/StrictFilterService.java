package com.recruitflow.service;

import com.recruitflow.entity.Candidate;
import com.recruitflow.entity.JobPost;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implements strict job filtering rules from PDF Section 5.1 & Requirements Section 5:
 * - Non-US location exclusion (India, Canada, etc.) & US positive verification
 * - Bench-marketer & hotlist exclusion
 * - Engineering domain mismatch detection (QA, DevOps, Salesforce, etc.)
 * - JD keyword extraction & top-3 skill matching
 */
@Service
public class StrictFilterService {

    private static final Pattern US_GEO_LOCATION = Pattern.compile(
            "\\b(Dallas|Austin|Houston|Charlotte|Atlanta|Chicago|Seattle|New York|Boston|San Jose|San Francisco|Phoenix|Denver|Raleigh|"
                    + "USA|United States|U\\.S\\.|TX|CA|NY|NC|NJ|IL|GA|FL|WA|VA|MA|PA|OH|MI|AZ|CO)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern US_WORK_TERM = Pattern.compile(
            "\\b(US Citizens|GC|H1B|W2|C2C)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern EMAIL_VALIDATOR = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

    private final SettingsService settingsService;
    private final JsonHelper jsonHelper;

    public StrictFilterService(SettingsService settingsService, JsonHelper jsonHelper) {
        this.settingsService = settingsService;
        this.jsonHelper = jsonHelper;
    }

    public record FilterDecision(
            JobPost.Status status,
            String rejectionReason,
            String detectedLocation
    ) {}

    public FilterDecision evaluatePost(String jobRole, String jobDescription, Candidate candidate) {
        String combined = ((jobRole != null ? jobRole : "") + "\n" + (jobDescription != null ? jobDescription : ""))
                .toLowerCase(Locale.ROOT);

        // 1. Non-US exclusion check
        for (String indicator : settingsService.getCsvList(SettingsService.KEY_NON_USA_INDICATORS)) {
            if (containsWordOrPhrase(combined, indicator.toLowerCase(Locale.ROOT))) {
                return new FilterDecision(
                        JobPost.Status.REJECTED,
                        "Excluded non-US location indicator matched: \"" + indicator + "\"",
                        indicator
                );
            }
        }

        // 2. Bench marketing & hotlist exclusion
        List<String> benchPhrases = new ArrayList<>(settingsService.getCsvList(SettingsService.KEY_BENCH_EXCLUSIONS));
        if (candidate != null) {
            benchPhrases.addAll(jsonHelper.fromJsonList(candidate.getExclusionKeywordsJson()));
        }
        for (String phrase : benchPhrases) {
            String normalized = phrase.toLowerCase(Locale.ROOT).trim();
            if (!normalized.isEmpty() && !"fulltime".equals(normalized) && combined.contains(normalized)) {
                return new FilterDecision(
                        JobPost.Status.REJECTED,
                        "Excluded bench-marketing / hotlist phrase matched: \"" + phrase + "\"",
                        detectUsLocation(jobDescription)
                );
            }
        }

        // 3. Domain mismatch check against candidate's target roles
        List<String> targetRoles = new ArrayList<>();
        if (candidate != null) {
            targetRoles.add(candidate.getPrimaryRole().toLowerCase(Locale.ROOT));
            for (String r : jsonHelper.fromJsonList(candidate.getTargetRolesJson())) {
                targetRoles.add(r.toLowerCase(Locale.ROOT));
            }
        }

        String roleLower = jobRole != null ? jobRole.toLowerCase(Locale.ROOT) : "";
        for (String mismatchTerm : settingsService.getCsvList(SettingsService.KEY_DOMAIN_MISMATCH_TERMS)) {
            String termLower = mismatchTerm.toLowerCase(Locale.ROOT);
            boolean candidateWantsTerm = targetRoles.stream().anyMatch(tr -> tr.contains(termLower) || termLower.contains(tr));
            if (!candidateWantsTerm && (containsWordOrPhrase(roleLower, termLower) || containsWordOrPhrase(combined, termLower))) {
                return new FilterDecision(
                        JobPost.Status.REJECTED,
                        "Domain mismatch for candidate target role: \"" + mismatchTerm + "\"",
                        detectUsLocation(jobDescription)
                );
            }
        }

        // 4. US location verification
        String usLocation = detectUsLocation(jobRole + " " + jobDescription);
        if ("Unspecified".equals(usLocation)) {
            return new FilterDecision(
                    JobPost.Status.PENDING_REVIEW,
                    "No explicit US city/state indicator detected; flagged for manual review.",
                    usLocation
            );
        }

        return new FilterDecision(JobPost.Status.RELEVANT, null, usLocation);
    }

    public String detectUsLocation(String text) {
        if (text == null || text.isBlank()) return "Unspecified";
        Matcher geo = US_GEO_LOCATION.matcher(text);
        if (geo.find()) {
            return geo.group(1);
        }
        Matcher term = US_WORK_TERM.matcher(text);
        if (term.find()) {
            return term.group(1);
        }
        return "Unspecified";
    }

    public boolean isValidEmailSyntax(String email) {
        return email != null && EMAIL_VALIDATOR.matcher(email.trim()).matches()
                && !email.endsWith(".example");
    }

    public List<String> extractMatchedJdKeywords(String jobDescription, List<String> candidateActualSkills) {
        if (jobDescription == null || jobDescription.isBlank()) {
            return List.of();
        }
        String jdLower = jobDescription.toLowerCase(Locale.ROOT);
        Set<String> matched = new LinkedHashSet<>();

        // Prioritize candidate's actual verified skills first so we never claim unverified skills
        if (candidateActualSkills != null) {
            for (String skill : candidateActualSkills) {
                if (skill != null && !skill.isBlank() && containsWordOrPhrase(jdLower, skill.toLowerCase(Locale.ROOT))) {
                    matched.add(skill.trim());
                }
            }
        }

        for (String kw : settingsService.getCsvList(SettingsService.KEY_JD_KEYWORDS)) {
            if (containsWordOrPhrase(jdLower, kw.toLowerCase(Locale.ROOT))) {
                matched.add(kw);
            }
        }
        return new ArrayList<>(matched);
    }

    public List<String> selectTopThreeCandidateSkills(String jobDescription, List<String> candidateActualSkills) {
        if (candidateActualSkills == null || candidateActualSkills.isEmpty()) {
            return List.of();
        }
        String jdLower = jobDescription == null ? "" : jobDescription.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String skill : candidateActualSkills) {
            if (containsWordOrPhrase(jdLower, skill.toLowerCase(Locale.ROOT))) {
                matches.add(skill);
                if (matches.size() == 3) {
                    return matches;
                }
            }
        }
        for (String fallback : candidateActualSkills) {
            if (!matches.contains(fallback)) {
                matches.add(fallback);
                if (matches.size() == 3) break;
            }
        }
        return matches;
    }

    private boolean containsWordOrPhrase(String text, String phrase) {
        if (phrase == null || phrase.isBlank()) return false;
        String escaped = Pattern.quote(phrase.trim());
        return Pattern.compile("(?i)(^|[^a-z0-9])" + escaped + "([^a-z0-9]|$)").matcher(text).find();
    }
}
