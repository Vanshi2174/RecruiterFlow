# RecruitFlow AI — System Architecture & Blueprint

## 1. Overview
RecruitFlow AI re-architects the 11-page *Recruitment and Outreach Automation System* blueprint from a single-user Python CLI + flat CSV pipeline into an enterprise-ready **Spring Boot 3 (Java 17+) + MySQL 8 + React 19 (TypeScript + Tailwind CSS)** web application—preserving every domain workflow, filtering rule, AI resume-tailoring algorithm, MIME email threading standard, and compliance safeguard.

## 2. High-Level Architecture

```
+-----------------------------------------------------------------------+
|                React 19 + TypeScript + Tailwind Frontend              |
|  13 Pages: Overview | Dashboard | LinkedIn | Gmail | Jobs | Recruiters|
|  Candidates | Resumes | Outreach | Follow-Ups | Replies | Analytics   |
|  Settings                                                             |
+----------------------------------+------------------------------------+
                                   | REST / JSON (CORS, /api/v1/*)
+----------------------------------v------------------------------------+
|                 Spring Boot 3 Backend (Java 25 LTS)                   |
|  +-----------------+  +--------------------+  +--------------------+  |
|  | Controllers     |  | Services           |  | Integration Layer  |  |
|  | - Dashboard     |  | - CandidateService |  | - LinkedInSession  |  |
|  | - LinkedIn      |  | - JobDiscovery     |  | - LinkedInScraper  |  |
|  | - Gmail         |  | - StrictFilter     |  | - GeminiClient     |  |
|  | - Jobs/Recruit. |  | - ResumeCustomizer |  | - Docx/PdfProcess  |  |
|  | - Resumes       |  | - OutreachService  |  | - GmailSmtpService |  |
|  | - Outreach      |  | - FollowUpService  |  | - GmailImapService |  |
|  | - FollowUps     |  | - ReplyTracking    |  | - DocumentLock     |  |
|  | - Analytics     |  | - AnalyticsService |  +--------------------+  |
|  +--------+--------+  +---------+----------+                          |
|           |                     |                                     |
|  +--------v---------------------v----------------------------------+  |
|  |               Spring Data JPA / Hibernate Repositories          |  |
|  +----------------------------------+------------------------------+  |
+-------------------------------------|---------------------------------+
                                      | JDBC
                       +--------------v---------------+
                       |        MySQL 8.0 Database    |
                       | 9 Normalized Tables + Indexes|
                       +------------------------------+
```

## 3. Preserved Workflows from the 11-Page PDF
1. **No App Login/Signup**: Application opens directly on the Main Dashboard (`/`), keeping external LinkedIn & Gmail authorizations isolated in dedicated setup modules.
2. **Permitted LinkedIn Session Workflow**: Interactive Playwright Chromium login saves authorized cookies/storage state (`session.json`) without storing LinkedIn passwords or bypassing CAPTCHA/2FA.
3. **US 24h C2C Job Discovery & Strict Filtering**:
   - Query construction: `"<Role> + C2C -hotlist -fulltime -\"available consultants\" -Bench"`
   - Geo-targeted US (`geoUrn=103644278`), last 24 hours, sorted by date.
   - Strict exclusion of non-US locations (`India`, `Pune`, `Noida`, `Canada`, etc.), bench-marketing phrases (`on my bench`, `candidate available`, `marketing my consultant`), and domain mismatches (`QA`, `DevOps`, `Salesforce` when mismatched against candidate's target roles).
   - Email regex + `mailto:` extraction & validation.
4. **Multi-Candidate Profiles & Deduplication**:
   - Each candidate tracks contact details, location, relocation, work auth, availability, experience, target roles, exclusion keywords, technical skills, and multiple resume versions.
   - Candidate-specific outreach deduplication via `(candidate_id, recruiter_email)` unique constraint.
5. **AI Resume Customization (Gemini + Apache POI + Apache PDFBox)**:
   - Parses DOCX (or extracts PDF via PDFBox -> structured DOCX) for Professional Summary, Project Experience, and Technical Skills.
   - Prompts Gemini API (`GEMINI_API_KEY`) for strict JSON output (`rewritten_summary`, `rewritten_paragraphs`, `rewritten_skills`) without fabricating experience.
   - Performs run-by-run XML rewrite via Apache POI preserving fonts, sizes, bold/italic, colors, tables, and alignment, and generates a clean styled PDF via Apache PDFBox under a thread-safe `DocumentLockService`.
   - Side-by-side preview, comparison, approval, and DOCX/PDF download before sending.
6. **Gmail SMTP Outreach & Anti-Throttling**:
   - Scans JD against 60+ `JD_KEYWORDS`, selects top 3 matching candidate skills, builds contextual AI hook.
   - Connects via `smtp.gmail.com:587` (STARTTLS) with SSL `465` fallback.
   - Timestamped sanitized attachment (`CandidateName_Resume_<epoch>.pdf`), CC candidate/team lead, BCC admin, Test/Live mode, configurable daily cap & send delay, manual approval before dispatch.
7. **Threaded Follow-Ups**:
   - Scans sent, unreplied outreach older than `X` days (default 7) with `followup_count == 0`.
   - Preserves thread via `In-Reply-To` and `References` headers and `Re: <original_subject>`, generates concise AI value proposition, reattaches resume, and requires manual approval.
8. **Gmail IMAP Reply Sync**:
   - Connects read-only to `imap.gmail.com:993` (IMAPS), computes search boundary from oldest unreplied email (`SINCE DD-Mon-YYYY`), batch-fetches headers, matches sender addresses, sets `replied = true`, and stores deduplicated `Reply` records.
9. **Analytics & Exportable HTML Report**:
   - Live metrics + date/candidate filters + downloadable styled HTML report.

## 4. Folder Structure
- `docs/`: Architecture docs and `schema.sql`
- `backend/`: Spring Boot Maven project (`config`, `controller`, `dto`, `entity`, `exception`, `integration`, `repository`, `service`, `test`)
- `frontend/`: React 19 + Vite + TypeScript + Tailwind CSS (`api`, `components`, `pages`, `types`)

## 5. REST API Surface (`/api/v1`)
- `GET /api/v1/dashboard` — Dashboard overview metrics, pipeline status, recent activity
- `GET/POST/PUT/DELETE /api/v1/candidates` — Candidate CRUD + `/resumes` upload/list
- `GET/POST /api/v1/linkedin/status|connect|disconnect` — LinkedIn session management
- `POST /api/v1/jobs/discover` & `GET/PATCH /api/v1/jobs` — Discovery runs, filtering, review status updates
- `GET/POST/PUT/DELETE /api/v1/recruiters` — Recruiter directory, search/filter/sort, manual edit, email verify
- `POST /api/v1/resumes/customize` & `GET/POST /api/v1/resumes/{id}/approve|reject|download/{format}` — AI customization, comparison, approval, DOCX/PDF download
- `GET/POST /api/v1/outreach/queue|preview|approve-send|history` — Outreach queue, approval, dispatch, history
- `GET/POST /api/v1/followups/due|prepare|approve-send` — Threaded follow-ups
- `GET/POST /api/v1/replies/sync|conversations` — Gmail IMAP sync & threaded conversation view
- `GET /api/v1/analytics` & `GET /api/v1/analytics/report.html` — Filtered analytics + downloadable HTML report
- `GET/PUT /api/v1/settings` & `POST /api/v1/gmail/test` — Integration settings & Gmail SMTP/IMAP verification
