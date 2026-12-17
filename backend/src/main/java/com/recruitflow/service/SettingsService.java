package com.recruitflow.service;

import com.recruitflow.config.AppProperties;
import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.IntegrationSetting;
import com.recruitflow.repository.IntegrationSettingRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class SettingsService {

    public static final String KEY_NON_USA_INDICATORS = "filtering.non_usa_indicators";
    public static final String KEY_BENCH_EXCLUSIONS = "filtering.bench_exclusions";
    public static final String KEY_DOMAIN_MISMATCH_TERMS = "filtering.domain_mismatch_terms";
    public static final String KEY_DEFAULT_SEARCH_KEYWORDS = "discovery.default_keywords";
    public static final String KEY_JD_KEYWORDS = "outreach.jd_keywords";
    public static final String KEY_OUTREACH_DAILY_LIMIT = "outreach.daily_limit";
    public static final String KEY_OUTREACH_DELAY_SECONDS = "outreach.delay_seconds";
    public static final String KEY_OUTREACH_DEFAULT_MODE = "outreach.default_mode";
    public static final String KEY_OUTREACH_ADMIN_BCC = "outreach.admin_bcc";
    public static final String KEY_OUTREACH_DEFAULT_CC = "outreach.default_cc";
    public static final String KEY_FOLLOWUP_INTERVAL_DAYS = "followup.interval_days";
    public static final String KEY_GEMINI_API_KEY = "gemini.api_key";
    public static final String KEY_GEMINI_MODEL = "gemini.model";
    public static final String KEY_GMAIL_EMAIL = "gmail.email";
    public static final String KEY_GMAIL_APP_PASSWORD = "gmail.app_password";

    private static final List<String> DEFAULT_JD_KEYWORDS = List.of(
            "Java", "Java 17", "Java 21", "Spring Boot", "Spring Cloud", "Spring Data JPA", "Hibernate",
            "Microservices", "REST API", "GraphQL", "Kafka", "RabbitMQ", "PostgreSQL", "MySQL", "Oracle",
            "MongoDB", "Redis", "Docker", "Kubernetes", "AWS", "Azure", "GCP", "EKS", "ECS", "Lambda",
            "React", "React 19", "TypeScript", "JavaScript", "Next.js", "Tailwind CSS", "Redux", "HTML5",
            "CSS3", "Node.js", "Python", "CI/CD", "Jenkins", "GitHub Actions", "Terraform", "Maven",
            "Gradle", "JUnit", "Mockito", "OAuth2", "JWT", "SQL", "NoSQL", "Elasticsearch", "Splunk",
            "Prometheus", "Grafana", "Linux", "Agile", "Scrum", "Distributed Systems", "Event-Driven",
            "CloudFront", "S3", "RDS", "DynamoDB"
    );

    private final IntegrationSettingRepository settingRepo;
    private final AppProperties appProperties;

    public SettingsService(IntegrationSettingRepository settingRepo, AppProperties appProperties) {
        this.settingRepo = settingRepo;
        this.appProperties = appProperties;
    }

    @PostConstruct
    @Transactional
    public void ensureDefaults() {
        initIfAbsent(KEY_DEFAULT_SEARCH_KEYWORDS, IntegrationSetting.Category.FILTERING,
                "Java Developer,C2C,Bench,Sales,W2,Full-Time,Hotlist", false);
        initIfAbsent(KEY_NON_USA_INDICATORS, IntegrationSetting.Category.FILTERING,
                "india,pune,noida,bengaluru,bangalore,hyderabad,chennai,mumbai,gurgaon,delhi,canada,toronto,vancouver,ontario,uk,london,remote india,offshore", false);
        initIfAbsent(KEY_BENCH_EXCLUSIONS, IntegrationSetting.Category.FILTERING,
                "on my bench,available on bench,candidate available,marketing my consultant,available consultants,hotlist,bench sales,benchsales,looking for c2c projects for my consultant", false);
        initIfAbsent(KEY_DOMAIN_MISMATCH_TERMS, IntegrationSetting.Category.FILTERING,
                "qa automation,sdet,selenium,cypress,manual testing,devops engineer,site reliability,salesforce developer,salesforce admin,workday,sap abap,servicenow", false);
        initIfAbsent(KEY_JD_KEYWORDS, IntegrationSetting.Category.OUTREACH,
                String.join(",", DEFAULT_JD_KEYWORDS), false);
        initIfAbsent(KEY_OUTREACH_DAILY_LIMIT, IntegrationSetting.Category.OUTREACH,
                String.valueOf(appProperties.getOutreach().getDailyLimit()), false);
        initIfAbsent(KEY_OUTREACH_DELAY_SECONDS, IntegrationSetting.Category.OUTREACH,
                String.valueOf(appProperties.getOutreach().getDelaySeconds()), false);
        initIfAbsent(KEY_OUTREACH_DEFAULT_MODE, IntegrationSetting.Category.OUTREACH,
                appProperties.getOutreach().getDefaultMode(), false);
        initIfAbsent(KEY_OUTREACH_ADMIN_BCC, IntegrationSetting.Category.OUTREACH,
                appProperties.getGmail().getAdminBcc(), false);
        initIfAbsent(KEY_OUTREACH_DEFAULT_CC, IntegrationSetting.Category.OUTREACH,
                appProperties.getGmail().getDefaultCc(), false);
        initIfAbsent(KEY_FOLLOWUP_INTERVAL_DAYS, IntegrationSetting.Category.OUTREACH,
                String.valueOf(appProperties.getOutreach().getDefaultFollowupDays()), false);
        initIfAbsent(KEY_GEMINI_MODEL, IntegrationSetting.Category.GEMINI,
                appProperties.getGemini().getModel(), false);
        initIfAbsent(KEY_GEMINI_API_KEY, IntegrationSetting.Category.GEMINI,
                appProperties.getGemini().getApiKey(), true);
        initIfAbsent(KEY_GMAIL_EMAIL, IntegrationSetting.Category.GMAIL,
                appProperties.getGmail().getEmail(), false);
        initIfAbsent(KEY_GMAIL_APP_PASSWORD, IntegrationSetting.Category.GMAIL,
                appProperties.getGmail().getAppPassword(), true);
    }

    private void initIfAbsent(String key, IntegrationSetting.Category cat, String val, boolean secret) {
        if (settingRepo.findBySettingKey(key).isEmpty()) {
            IntegrationSetting s = new IntegrationSetting();
            s.setSettingKey(key);
            s.setCategory(cat);
            s.setSettingValue(val == null ? "" : val);
            s.setSecret(secret);
            s.setStatus(val != null && !val.isBlank() ? "CONFIGURED" : "UNSET");
            settingRepo.save(s);
        }
    }

    public List<ApiDtos.IntegrationSettingDto> getAllMasked() {
        return settingRepo.findAllByOrderByCategoryAscSettingKeyAsc().stream()
                .map(s -> new ApiDtos.IntegrationSettingDto(
                        s.getSettingKey(),
                        s.getCategory(),
                        s.isSecret() ? maskSecret(s.getSettingValue()) : s.getSettingValue(),
                        s.isSecret(),
                        s.getStatus(),
                        s.getLastVerifiedAt()
                ))
                .toList();
    }

    @Transactional
    public List<ApiDtos.IntegrationSettingDto> updateSettings(Map<String, String> updates) {
        for (Map.Entry<String, String> entry : updates.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (value != null && value.startsWith("****")) {
                continue; // preserve existing secret if masked placeholder returned untouched
            }
            IntegrationSetting setting = settingRepo.findBySettingKey(key)
                    .orElseGet(() -> {
                        IntegrationSetting created = new IntegrationSetting();
                        created.setSettingKey(key);
                        created.setCategory(inferCategory(key));
                        return created;
                    });
            setting.setSettingValue(value == null ? "" : value.trim());
            setting.setStatus(setting.getSettingValue().isBlank() ? "UNSET" : "CONFIGURED");
            settingRepo.save(setting);
        }
        return getAllMasked();
    }

    @Transactional
    public void markVerified(String key) {
        settingRepo.findBySettingKey(key).ifPresent(s -> {
            s.setStatus("VERIFIED");
            s.setLastVerifiedAt(Instant.now());
            settingRepo.save(s);
        });
    }

    public String getRawValue(String key, String defaultVal) {
        return settingRepo.findBySettingKey(key)
                .map(IntegrationSetting::getSettingValue)
                .filter(v -> v != null && !v.isBlank())
                .orElse(defaultVal);
    }

    public int getIntValue(String key, int defaultVal) {
        try {
            return Integer.parseInt(getRawValue(key, String.valueOf(defaultVal)));
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    public List<String> getCsvList(String key) {
        String raw = getRawValue(key, "");
        if (raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private IntegrationSetting.Category inferCategory(String key) {
        if (key.startsWith("gemini.")) return IntegrationSetting.Category.GEMINI;
        if (key.startsWith("gmail.")) return IntegrationSetting.Category.GMAIL;
        if (key.startsWith("linkedin.")) return IntegrationSetting.Category.LINKEDIN;
        if (key.startsWith("filtering.")) return IntegrationSetting.Category.FILTERING;
        if (key.startsWith("outreach.") || key.startsWith("followup.")) return IntegrationSetting.Category.OUTREACH;
        return IntegrationSetting.Category.GENERAL;
    }

    private String maskSecret(String value) {
        if (value == null || value.isBlank()) return "";
        if (value.length() <= 4) return "****";
        return "****" + value.substring(value.length() - 4);
    }
}
