# Fixora – Smart Issue Reporting Platform

Fixora is a full-stack civic issue reporting and municipal complaint management web application built with **HTML5**, **CSS3**, **Vanilla JavaScript**, **Java 21**, **Spring Boot 4.2.0**, **Spring Security**, **Spring Data JPA**, **Flyway**, **MySQL 8**, and **Google Gemini AI** triage with a deterministic **rule-based fallback**.

---

## 1. Project Overview

Fixora connects public visitors, registered citizens, department officers, and municipal administrators in a unified, role-secured platform:

- **Public Visitors**: View live platform metrics, active issue categories, and publicly shared civic complaints (with citizen personal contact details strictly hidden).
- **Citizens**: Self-register accounts, submit complaints with photo attachments and GPS/location details, use AI/rule-based triage suggestions, track status timelines, reopen eligible resolved complaints (within 7 days), confirm resolution/close complaints, submit satisfaction feedback, and manage in-app notifications.
- **Department Officers**: Sign in (with mandatory temporary password change enforcement when `mustChangePassword` is enabled), view only complaints assigned to them, post field progress updates with optional images (`OFFICER_UPDATE` / `RESOLUTION_PROOF`), and transition assigned complaints through `IN_PROGRESS` and `RESOLVED`.
- **Administrators**: Monitor system KPIs and analytics, review incoming/reopened complaints, override categories/priorities, transition complaint statuses (`SUBMITTED -> UNDER_REVIEW`, `REOPENED -> UNDER_REVIEW`, `RESOLVED -> CLOSED`, or `-> REJECTED`), assign/reassign complaints to active officers within target departments, and manage officers, departments, and issue categories.

---

## 2. Technology Stack

- **Frontend**: HTML5, CSS3, Vanilla JavaScript (`src/main/resources/static/`) — zero frontend framework dependencies
- **Backend**: Java 21 (verified building/running on JDK 21+ / Java 25), Spring Boot 4.2.0, Spring Web MVC, Spring Security, Spring Data JPA (Hibernate), Bean Validation
- **Database & Migrations**: MySQL 8, MySQL Connector/J, Flyway (`flyway-mysql`)
- **AI Triage**: Google Gemini API (`generateContent`) on backend with automatic rule-based keyword fallback
- **Security**: HTTP-only session cookies (`FIXORA_SESSION`), BCrypt password hashing, session-backed CSRF protection (`X-CSRF-TOKEN`), role-based authorization (`ADMIN`, `CITIZEN`, `OFFICER`), and object-level ownership enforcement
- **Build & Test**: Maven Wrapper (`mvnw` / `mvnw.cmd`), JUnit 5, Mockito, Spring Security Test, MockMvc, H2 (MySQL mode for automated test suite)

---

## 3. Project Structure

```text
fixora/
├── .env.example
├── pom.xml
├── README.md
├── docs/
│   ├── API_DOCUMENTATION.md
│   ├── PHASE2_PROGRESS.md
│   ├── PROJECT_DOCUMENTATION.md
│   ├── TESTING_REPORT.md
│   └── USER_GUIDE.md
└── src/
    ├── main/
    │   ├── java/com/fixora/fixora/
    │   │   ├── FixoraApplication.java
    │   │   ├── config/          # AppProperties, SecurityConfig, AdminBootstrapRunner
    │   │   ├── controller/      # REST API controllers (/api/v1/...)
    │   │   ├── dto/
    │   │   │   ├── request/     # Validated request payloads
    │   │   │   └── response/    # API response records
    │   │   ├── entity/          # JPA entities mapped to Flyway tables
    │   │   ├── enums/           # UserRole, ComplaintStatus, ComplaintPriority, etc.
    │   │   ├── exception/       # GlobalExceptionHandler & domain exceptions
    │   │   ├── repository/      # Spring Data JPA repositories
    │   │   ├── security/        # CustomUserDetails, EntryPoint, AccessDeniedHandler
    │   │   ├── service/         # Service interfaces
    │   │   │   └── impl/        # Service implementations & ComplaintSupport
    │   │   ├── util/            # ComplaintNumberGenerator, DtoMapper, ComplaintSpecifications
    │   │   └── validation/      # ComplaintTransitionValidator, FileUploadValidator
    │   └── resources/
    │       ├── application.properties
    │       ├── db/migration/
    │       │   ├── V1__init_schema.sql
    │       │   └── V2__seed_departments_and_categories.sql
    │       └── static/
    │           ├── index.html, about.html, how-it-works.html, explore-issues.html, issue-details.html, contact.html
    │           ├── auth/        # login.html, register.html
    │           ├── citizen/     # dashboard.html, report-issue.html, my-complaints.html, complaint-details.html, notifications.html, profile.html
    │           ├── admin/       # dashboard.html, complaints.html, complaint-details.html, officers.html, departments.html, categories.html, analytics.html, notifications.html, profile.html
    │           ├── officer/     # dashboard.html, assigned-complaints.html, complaint-details.html, notifications.html, profile.html
    │           ├── css/         # style.css, components.css, dashboards.css, auth.css, responsive.css
    │           ├── js/          # api.js, main.js, validation.js, auth.js, citizen.js, admin.js, officer.js
    │           └── assets/      # SVG brand & category illustrations
    └── test/
        ├── java/com/fixora/fixora/
        └── resources/application-test.properties
```

---

## 4. Prerequisites

- **Java JDK 21** or newer (verified with Java 25)
- **MySQL 8.x** running locally (default port `3306`)
- **Maven Wrapper** (`.\mvnw.cmd` on Windows, `./mvnw` on Linux/macOS) — no global Maven install required

---

## 5. Database Configuration (MySQL 8 & Flyway)

1. Start MySQL 8 and create the database and user (if not already present):

```sql
CREATE DATABASE IF NOT EXISTS fixora_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'fixora_user'@'localhost' IDENTIFIED BY 'your_strong_password';
GRANT ALL PRIVILEGES ON fixora_db.* TO 'fixora_user'@'localhost';
FLUSH PRIVILEGES;
```

2. Flyway runs automatically on startup (`spring.flyway.enabled=true`) and owns all DDL:
   - `V1__init_schema.sql`: Creates `departments`, `users`, `issue_categories`, `complaints`, `complaint_attachments`, `complaint_assignments`, `complaint_status_history`, `notifications`, and `feedback`.
   - `V2__seed_departments_and_categories.sql`: Seeds 5 departments and 6 issue categories.
   - Hibernate uses `spring.jpa.hibernate.ddl-auto=validate` (no destructive schema auto-generation).

---

## 6. Environment Variables

Refer to `.env.example`. Set variables in your shell or run configuration (never commit real passwords or API keys):

| Variable | Description | Default / Example |
|---|---|---|
| `SERVER_PORT` | HTTP server port | `8080` |
| `DB_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/fixora_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | MySQL username | `fixora_user` |
| `DB_PASSWORD` | MySQL password | *(required for live MySQL)* |
| `FIXORA_UPLOAD_DIR` | External image storage path | `./uploads/complaints` |
| `FIXORA_COOKIE_SECURE` | Set `true` behind HTTPS | `false` |
| `FIXORA_ADMIN_NAME` | Optional initial Admin name | *(empty)* |
| `FIXORA_ADMIN_EMAIL` | Optional initial Admin email | *(empty)* |
| `FIXORA_ADMIN_PASSWORD` | Optional initial Admin password | *(empty)* |
| `GEMINI_API_KEY` | Optional Gemini API key (backend only) | *(empty — uses rule-based fallback)* |
| `GEMINI_MODEL` | Gemini model ID | `gemini-2.5-flash` |

---

## 7. Application Startup Instructions

### Build & Run Against Live MySQL (Windows PowerShell)

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/fixora_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="fixora_user"
$env:DB_PASSWORD="your_mysql_password"
# Optional: only needed when bootstrapping a new initial Admin account
# $env:FIXORA_ADMIN_NAME="Portal Admin"
# $env:FIXORA_ADMIN_EMAIL="admin@fixora.local"
# $env:FIXORA_ADMIN_PASSWORD="StrongAdminPassword123!"
# Optional: enable Gemini AI categorization
# $env:GEMINI_API_KEY="your-gemini-api-key"

.\mvnw.cmd clean package
java -jar target\fixora-0.0.1-SNAPSHOT.jar
```

Then open `http://localhost:8080/` in your browser.

---

## 8. Running Tests

Run Maven verification (unit tests + WebMVC security/validation tests + H2 end-to-end integration test):

```powershell
.\mvnw.cmd clean verify
```

To also run `FixoraApplicationTests` against live MySQL:

```powershell
$env:FIXORA_RUN_DB_TESTS="true"
$env:DB_PASSWORD="your_mysql_password"
.\mvnw.cmd clean verify
```

---

## 9. Additional Documentation

- [docs/PROJECT_DOCUMENTATION.md](docs/PROJECT_DOCUMENTATION.md) — Architecture, frontend/backend structure, security, complaint lifecycle, AI, storage, and notifications
- [docs/USER_GUIDE.md](docs/USER_GUIDE.md) — Step-by-step guide for Visitors, Citizens, Administrators, and Officers
- [docs/TESTING_REPORT.md](docs/TESTING_REPORT.md) — Automated and browser test verification results
- [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md) — Complete REST API reference
