-- ============================================================================
-- RecruitFlow AI - Recruitment & Outreach Automation System
-- Normalized MySQL 8.0 Database Schema
-- Preserves all entities, deduplication rules, threading, and auditability
-- ============================================================================

CREATE DATABASE IF NOT EXISTS recruitflow
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE recruitflow;

-- 1. Candidates
CREATE TABLE IF NOT EXISTS candidates (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_key           VARCHAR(80)  NOT NULL,
    name                    VARCHAR(150) NOT NULL,
    email                   VARCHAR(180) NOT NULL,
    phone                   VARCHAR(40),
    linkedin_url            VARCHAR(500),
    location                VARCHAR(150),
    relocation              VARCHAR(60),
    work_auth               VARCHAR(80),
    availability            VARCHAR(80),
    experience              VARCHAR(80),
    primary_role            VARCHAR(150) NOT NULL,
    target_roles_json       JSON,
    exclusion_keywords_json JSON,
    technical_skills_json   JSON,
    customizer_strategy     VARCHAR(80)  NOT NULL DEFAULT 'DEFAULT',
    team_lead_email         VARCHAR(180),
    active                  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_candidates_key   UNIQUE (candidate_key),
    CONSTRAINT uk_candidates_email UNIQUE (email),
    INDEX idx_candidates_active (active),
    INDEX idx_candidates_primary_role (primary_role)
) ENGINE=InnoDB;

-- 2. Job Posts (discovered via LinkedIn or imported/demo)
CREATE TABLE IF NOT EXISTS job_posts (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id            BIGINT       NULL,
    external_post_hash      VARCHAR(64)  NOT NULL,
    post_url                VARCHAR(700),
    recruiter_name          VARCHAR(150),
    recruiter_linkedin_url  VARCHAR(500),
    recruiter_email         VARCHAR(180),
    company_name            VARCHAR(180),
    job_role                VARCHAR(180) NOT NULL,
    search_keyword          VARCHAR(180),
    job_description         LONGTEXT     NOT NULL,
    location_detected       VARCHAR(150),
    status                  VARCHAR(32)  NOT NULL DEFAULT 'PENDING_REVIEW', -- RELEVANT, REJECTED, PENDING_REVIEW, PROCESSED
    rejection_reason        VARCHAR(500),
    is_demo_data            BOOLEAN      NOT NULL DEFAULT FALSE,
    discovered_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_job_posts_candidate FOREIGN KEY (candidate_id) REFERENCES candidates(id) ON DELETE SET NULL,
    CONSTRAINT uk_job_posts_hash UNIQUE (external_post_hash),
    INDEX idx_job_posts_status (status),
    INDEX idx_job_posts_recruiter_email (recruiter_email),
    INDEX idx_job_posts_discovered_at (discovered_at),
    INDEX idx_job_posts_candidate (candidate_id)
) ENGINE=InnoDB;

-- 3. Recruiters (deduplicated contact directory)
CREATE TABLE IF NOT EXISTS recruiters (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                    VARCHAR(150) NOT NULL,
    email                   VARCHAR(180) NOT NULL,
    company_name            VARCHAR(180),
    job_role                VARCHAR(180),
    job_description         LONGTEXT,
    linkedin_profile_url    VARCHAR(500),
    last_post_url           VARCHAR(700),
    email_verified_status   VARCHAR(32)  NOT NULL DEFAULT 'UNVERIFIED', -- VALID, UNVERIFIED, INVALID
    outreach_status         VARCHAR(32)  NOT NULL DEFAULT 'PENDING',    -- PENDING, SENT, FAILED, MISMATCHED_ROLE, REPLIED
    discovered_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notes                   TEXT,
    is_demo_data            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_recruiters_email UNIQUE (email),
    INDEX idx_recruiters_outreach_status (outreach_status),
    INDEX idx_recruiters_verified_status (email_verified_status),
    INDEX idx_recruiters_discovered_at (discovered_at)
) ENGINE=InnoDB;

-- 4. Resumes (both original uploaded templates & AI-customized outputs)
CREATE TABLE IF NOT EXISTS resumes (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id                BIGINT       NOT NULL,
    version_label               VARCHAR(150) NOT NULL,
    original_filename           VARCHAR(255) NOT NULL,
    file_type                   VARCHAR(16)  NOT NULL, -- DOCX, PDF
    storage_path                VARCHAR(600) NOT NULL,
    extracted_summary           LONGTEXT,
    extracted_experience_json   LONGTEXT,
    extracted_skills_json       LONGTEXT,
    is_default                  BOOLEAN      NOT NULL DEFAULT FALSE,
    customized_from_resume_id   BIGINT       NULL,
    job_post_id                 BIGINT       NULL,
    approval_status             VARCHAR(32)  NOT NULL DEFAULT 'ORIGINAL', -- ORIGINAL, DRAFT, APPROVED, REJECTED
    customized_docx_path        VARCHAR(600),
    customized_pdf_path         VARCHAR(600),
    ai_provider_used            VARCHAR(64),
    ai_model_used               VARCHAR(120),
    customization_notes         TEXT,
    created_at                  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_resumes_candidate   FOREIGN KEY (candidate_id) REFERENCES candidates(id) ON DELETE CASCADE,
    CONSTRAINT fk_resumes_parent      FOREIGN KEY (customized_from_resume_id) REFERENCES resumes(id) ON DELETE SET NULL,
    CONSTRAINT fk_resumes_job_post    FOREIGN KEY (job_post_id) REFERENCES job_posts(id) ON DELETE SET NULL,
    INDEX idx_resumes_candidate (candidate_id),
    INDEX idx_resumes_approval_status (approval_status),
    INDEX idx_resumes_job_post (job_post_id)
) ENGINE=InnoDB;

-- 5. Email History (candidate-specific outreach deduplication + SMTP threading)
CREATE TABLE IF NOT EXISTS email_history (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id            BIGINT       NOT NULL,
    recruiter_id            BIGINT       NOT NULL,
    job_post_id             BIGINT       NULL,
    resume_id               BIGINT       NULL,
    recruiter_name          VARCHAR(150),
    recruiter_email         VARCHAR(180) NOT NULL,
    role_applied            VARCHAR(180),
    post_url                VARCHAR(700),
    subject                 VARCHAR(500) NOT NULL,
    body_text               LONGTEXT     NOT NULL,
    body_html               LONGTEXT,
    matched_keywords_json   JSON,
    ai_hook                 TEXT,
    cc_emails               VARCHAR(500),
    bcc_emails              VARCHAR(500),
    attachment_filename     VARCHAR(255),
    attachment_path         VARCHAR(600),
    send_mode               VARCHAR(16)  NOT NULL DEFAULT 'TEST', -- TEST, LIVE
    status                  VARCHAR(32)  NOT NULL DEFAULT 'PENDING_APPROVAL', -- PENDING_APPROVAL, SENT, FAILED
    error_message           TEXT,
    smtp_message_id         VARCHAR(255),
    followup_count          INT          NOT NULL DEFAULT 0,
    last_followup_at        TIMESTAMP    NULL,
    replied                 BOOLEAN      NOT NULL DEFAULT FALSE,
    replied_at              TIMESTAMP    NULL,
    sent_at                 TIMESTAMP    NULL,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_email_candidate FOREIGN KEY (candidate_id) REFERENCES candidates(id) ON DELETE CASCADE,
    CONSTRAINT fk_email_recruiter FOREIGN KEY (recruiter_id) REFERENCES recruiters(id) ON DELETE CASCADE,
    CONSTRAINT fk_email_job_post  FOREIGN KEY (job_post_id)  REFERENCES job_posts(id) ON DELETE SET NULL,
    CONSTRAINT fk_email_resume    FOREIGN KEY (resume_id)    REFERENCES resumes(id) ON DELETE SET NULL,
    CONSTRAINT uk_email_candidate_recruiter UNIQUE (candidate_id, recruiter_email),
    INDEX idx_email_status (status),
    INDEX idx_email_replied (replied),
    INDEX idx_email_sent_at (sent_at),
    INDEX idx_email_recruiter_email (recruiter_email)
) ENGINE=InnoDB;

-- 6. Follow-Ups (threaded follow-up queue & history)
CREATE TABLE IF NOT EXISTS follow_ups (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    email_history_id        BIGINT       NOT NULL,
    candidate_id            BIGINT       NOT NULL,
    recruiter_id            BIGINT       NOT NULL,
    sequence_number         INT          NOT NULL DEFAULT 1,
    subject                 VARCHAR(500) NOT NULL,
    in_reply_to_header      VARCHAR(255),
    references_header       VARCHAR(1000),
    ai_value_proposition    TEXT,
    body_text               LONGTEXT     NOT NULL,
    attachment_path         VARCHAR(600),
    status                  VARCHAR(32)  NOT NULL DEFAULT 'PENDING_APPROVAL', -- PENDING_APPROVAL, APPROVED, SENT, FAILED, SKIPPED
    scheduled_due_at        TIMESTAMP    NULL,
    sent_at                 TIMESTAMP    NULL,
    smtp_message_id         VARCHAR(255),
    error_message           TEXT,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_followup_email     FOREIGN KEY (email_history_id) REFERENCES email_history(id) ON DELETE CASCADE,
    CONSTRAINT fk_followup_candidate FOREIGN KEY (candidate_id)     REFERENCES candidates(id) ON DELETE CASCADE,
    CONSTRAINT fk_followup_recruiter FOREIGN KEY (recruiter_id)     REFERENCES recruiters(id) ON DELETE CASCADE,
    CONSTRAINT uk_followup_email_seq UNIQUE (email_history_id, sequence_number),
    INDEX idx_followup_status (status),
    INDEX idx_followup_due (scheduled_due_at)
) ENGINE=InnoDB;

-- 7. Replies (IMAP synchronized recruiter replies)
CREATE TABLE IF NOT EXISTS replies (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    email_history_id        BIGINT       NOT NULL,
    recruiter_id            BIGINT       NOT NULL,
    sender_email            VARCHAR(180) NOT NULL,
    sender_name             VARCHAR(150),
    subject                 VARCHAR(500),
    snippet                 VARCHAR(1000),
    body_preview            LONGTEXT,
    imap_message_id         VARCHAR(255) NOT NULL,
    in_reply_to             VARCHAR(255),
    received_at             TIMESTAMP    NOT NULL,
    synced_at               TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_reply_email_history FOREIGN KEY (email_history_id) REFERENCES email_history(id) ON DELETE CASCADE,
    CONSTRAINT fk_reply_recruiter     FOREIGN KEY (recruiter_id)     REFERENCES recruiters(id) ON DELETE CASCADE,
    CONSTRAINT uk_reply_imap_msg_id   UNIQUE (imap_message_id),
    INDEX idx_replies_sender (sender_email),
    INDEX idx_replies_received_at (received_at)
) ENGINE=InnoDB;

-- 8. Integration Settings (LinkedIn, Gmail, Gemini, Filtering, Limits)
CREATE TABLE IF NOT EXISTS integration_settings (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key             VARCHAR(120) NOT NULL,
    category                VARCHAR(40)  NOT NULL, -- LINKEDIN, GMAIL, GEMINI, OUTREACH, FILTERING, GENERAL
    setting_value           LONGTEXT,
    is_secret               BOOLEAN      NOT NULL DEFAULT FALSE,
    status                  VARCHAR(40)  NOT NULL DEFAULT 'CONFIGURED',
    last_verified_at        TIMESTAMP    NULL,
    metadata_json           JSON,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_integration_setting_key UNIQUE (setting_key),
    INDEX idx_integration_category (category)
) ENGINE=InnoDB;

-- 9. Search History (LinkedIn discovery runs & telemetry)
CREATE TABLE IF NOT EXISTS search_history (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id            BIGINT       NULL,
    keywords_json           JSON         NOT NULL,
    location_filter         VARCHAR(150) NOT NULL DEFAULT 'United States (geoUrn=103644278)',
    time_window             VARCHAR(40)  NOT NULL DEFAULT 'LAST_24_HOURS',
    total_found             INT          NOT NULL DEFAULT 0,
    relevant_count          INT          NOT NULL DEFAULT 0,
    rejected_count          INT          NOT NULL DEFAULT 0,
    recruiters_extracted    INT          NOT NULL DEFAULT 0,
    source_mode             VARCHAR(40)  NOT NULL DEFAULT 'DEMO_SIMULATION', -- LINKEDIN_PLAYWRIGHT, DEMO_SIMULATION
    status                  VARCHAR(32)  NOT NULL DEFAULT 'COMPLETED',
    started_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at            TIMESTAMP    NULL,
    error_message           TEXT,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_search_candidate FOREIGN KEY (candidate_id) REFERENCES candidates(id) ON DELETE SET NULL,
    INDEX idx_search_candidate (candidate_id),
    INDEX idx_search_started_at (started_at)
) ENGINE=InnoDB;
