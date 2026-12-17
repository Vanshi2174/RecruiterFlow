package com.recruitflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "candidates", uniqueConstraints = {
        @UniqueConstraint(name = "uk_candidates_key", columnNames = "candidate_key"),
        @UniqueConstraint(name = "uk_candidates_email", columnNames = "email")
})
public class Candidate extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "candidate_key", nullable = false, length = 80)
    private String candidateKey;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(name = "linkedin_url", length = 500)
    private String linkedinUrl;

    @Column(length = 150)
    private String location;

    @Column(length = 60)
    private String relocation;

    @Column(name = "work_auth", length = 80)
    private String workAuth;

    @Column(length = 80)
    private String availability;

    @Column(length = 80)
    private String experience;

    @Column(name = "primary_role", nullable = false, length = 150)
    private String primaryRole;

    @Column(name = "target_roles_json", columnDefinition = "TEXT")
    private String targetRolesJson = "[]";

    @Column(name = "exclusion_keywords_json", columnDefinition = "TEXT")
    private String exclusionKeywordsJson = "[]";

    @Column(name = "technical_skills_json", columnDefinition = "TEXT")
    private String technicalSkillsJson = "[]";

    @Column(name = "customizer_strategy", nullable = false, length = 80)
    private String customizerStrategy = "DEFAULT";

    @Column(name = "team_lead_email", length = 180)
    private String teamLeadEmail;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCandidateKey() { return candidateKey; }
    public void setCandidateKey(String candidateKey) { this.candidateKey = candidateKey; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getRelocation() { return relocation; }
    public void setRelocation(String relocation) { this.relocation = relocation; }
    public String getWorkAuth() { return workAuth; }
    public void setWorkAuth(String workAuth) { this.workAuth = workAuth; }
    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }
    public String getPrimaryRole() { return primaryRole; }
    public void setPrimaryRole(String primaryRole) { this.primaryRole = primaryRole; }
    public String getTargetRolesJson() { return targetRolesJson; }
    public void setTargetRolesJson(String targetRolesJson) { this.targetRolesJson = targetRolesJson; }
    public String getExclusionKeywordsJson() { return exclusionKeywordsJson; }
    public void setExclusionKeywordsJson(String exclusionKeywordsJson) { this.exclusionKeywordsJson = exclusionKeywordsJson; }
    public String getTechnicalSkillsJson() { return technicalSkillsJson; }
    public void setTechnicalSkillsJson(String technicalSkillsJson) { this.technicalSkillsJson = technicalSkillsJson; }
    public String getCustomizerStrategy() { return customizerStrategy; }
    public void setCustomizerStrategy(String customizerStrategy) { this.customizerStrategy = customizerStrategy; }
    public String getTeamLeadEmail() { return teamLeadEmail; }
    public void setTeamLeadEmail(String teamLeadEmail) { this.teamLeadEmail = teamLeadEmail; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
