package com.recruitflow.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "integration_settings", uniqueConstraints = {
        @UniqueConstraint(name = "uk_integration_setting_key", columnNames = "setting_key")
}, indexes = {
        @Index(name = "idx_integration_category", columnList = "category")
})
public class IntegrationSetting extends BaseTimestampEntity {

    public enum Category {
        LINKEDIN,
        GMAIL,
        GEMINI,
        OUTREACH,
        FILTERING,
        GENERAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "setting_key", nullable = false, length = 120)
    private String settingKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Category category = Category.GENERAL;

    @Column(name = "setting_value", columnDefinition = "TEXT")
    private String settingValue;

    @Column(name = "is_secret", nullable = false)
    private boolean secret = false;

    @Column(nullable = false, length = 40)
    private String status = "CONFIGURED";

    @Column(name = "last_verified_at")
    private Instant lastVerifiedAt;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSettingKey() { return settingKey; }
    public void setSettingKey(String settingKey) { this.settingKey = settingKey; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getSettingValue() { return settingValue; }
    public void setSettingValue(String settingValue) { this.settingValue = settingValue; }
    public boolean isSecret() { return secret; }
    public void setSecret(boolean secret) { this.secret = secret; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(Instant lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }
    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }
}
