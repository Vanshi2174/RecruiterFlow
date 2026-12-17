# RecruitFlow AI — Recruitment & Outreach Automation System

Full-stack implementation of the 11-page *Recruitment and Outreach Automation System* technical blueprint using **Java 25 LTS / Spring Boot 3**, **MySQL 8**, **React 19 + TypeScript + Tailwind CSS**, **Google Gemini API**, **Playwright**, **Apache POI**, **Apache PDFBox**, and **Gmail SMTP/IMAP**.

## Architecture & Modules
- **Backend (`backend/`)**: Layered Spring Boot 3 application (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`, `integration`)
- **Frontend (`frontend/`)**: React 19 + TypeScript + Tailwind CSS + Lucide Icons with 13 pages (no app login/signup; opens directly on the Main Dashboard)
- **Database (`docs/schema.sql`)**: Normalized MySQL 8 schema across `candidates`, `job_posts`, `recruiters`, `resumes`, `email_history`, `follow_ups`, `replies`, `integration_settings`, and `search_history`

## Running Locally

### 1. Database (MySQL 8.0)
Start MySQL locally (or run `docker compose up -d`), then execute `docs/schema.sql` or let Hibernate auto-create tables:
```bash
# Default MySQL profile
DB_URL=jdbc:mysql://localhost:3306/recruitflow?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
```
For standalone evaluation without a running MySQL daemon, run the backend with `--spring.profiles.active=dev` (uses H2 in `MODE=MySQL`).

### 2. Backend (Spring Boot)
Install a JDK 25 and set `JAVA_HOME` to its installation directory before starting the application with `start.ps1`.
```bash
cd backend
mvn test
mvn spring-boot:run
```
Optional Playwright browser install (for live interactive LinkedIn session setup):
```bash
mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install chromium"
```

### 3. Frontend (React 19 + Vite)
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.
