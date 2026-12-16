# Fixora – Project Architecture & Technical Documentation

## 1. System Architecture

Fixora is a monolithic full-stack web application served from a single Spring Boot origin (`http://localhost:8080` by default). Serving static HTML/CSS/JS assets directly from `src/main/resources/static/` on the same origin as `/api/v1/**` avoids cross-origin cookie/CORS issues and keeps HTTP-only session cookies and CSRF tokens tightly bound to the session.

```text
Browser (HTML5 + CSS3 + Vanilla JS)
   │  credentials: "include" + X-CSRF-TOKEN
   ▼
Spring Boot 4.2.0 (Tomcat)
   ├── Static Resource Handler (/index.html, /auth/**, /citizen/**, /admin/**, /officer/**, /css/**, /js/**)
   ├── Spring Security Filter Chain (FIXORA_SESSION + HttpSessionCsrfTokenRepository)
   └── REST Controllers (/api/v1/**)
         ├── Service Layer (Business Logic, Transition Rules, Notifications, AI Triage)
         ├── File Storage Service (External directory ./uploads/complaints)
         └── Spring Data JPA + Flyway
               └── MySQL 8 (fixora_db)
```

---

## 2. Frontend Structure (`src/main/resources/static/`)

### Centralized JavaScript Modules (`js/`)
- **`js/api.js` (`FixoraApi`)**:
  - Wraps `fetch` with `credentials: "include"`, 20-second request timeout (`AbortController`), JSON & multipart `FormData` handling (without manually setting multipart `Content-Type`), structured `ApiError` parsing (`status`, `message`, `fieldErrors`), and automatic CSRF management (`GET /api/v1/auth/csrf` -> `X-CSRF-TOKEN` header, automatic token refresh on login/logout and one-time retry on 403 CSRF mismatch).
  - Exposes typed endpoint groups: `auth`, `public`, `citizen`, `admin`, `officer`, `notifications`, and `ai`.
- **`js/main.js` (`FixoraUI`)**:
  - Session & role guard (`requireAuthSession(expectedRole, loginUrl)`): calls `GET /api/v1/auth/me` before portal initialization, redirects `401` to `auth/login.html`, blocks mismatched roles with an `Access Restricted (403)` panel, populates user avatar/name/role and unread notification counts, and enforces `mustChangePassword` via a non-dismissible modal (`openMandatoryPasswordModal`).
  - Shared UI helpers: HTML escaping (`escapeHtml`), status/priority badges, status timeline renderer, attachment gallery/download renderer, AI metadata box, toast notifications, confirm modal, pagination, shared notifications page controller (`initNotificationsPage`), and profile password-change handler (`initChangePasswordForm`).
  - Public page controllers: `initPublicNav` / `syncPublicHeaderAuth`, `initHomePage`, `initExploreIssuesPage`, `initPublicIssueDetailsPage`, `initContactPage`.
- **`js/validation.js` (`FixoraValidation`)**:
  - Accessible client-side validation matching backend bean validation constraints (email, phone `^[+0-9\s()-]{7,20}$`, coordinates, character counters, password strength meter).
- **`js/auth.js`**:
  - Connects `auth/login.html` (`POST /api/v1/auth/login` -> `GET /api/v1/auth/me` -> mandatory password change if required -> role redirect) and `auth/register.html` (`POST /api/v1/auth/register`).
- **`js/citizen.js`**:
  - Connects `citizen/dashboard.html`, `citizen/report-issue.html` (including `POST /api/v1/ai/analyze` and multipart image upload), `citizen/my-complaints.html`, `citizen/complaint-details.html` (attachments, timeline, close, 7-day reopen, feedback), `citizen/notifications.html`, and `citizen/profile.html`.
- **`js/admin.js`**:
  - Connects `admin/dashboard.html`, `admin/complaints.html`, `admin/complaint-details.html` (enforcing `SUBMITTED/REOPENED -> UNDER_REVIEW` before assignment and filtering active officers by selected department), `admin/officers.html`, `admin/departments.html`, `admin/categories.html`, `admin/analytics.html`, `admin/notifications.html`, and `admin/profile.html`.
- **`js/officer.js`**:
  - Connects `officer/dashboard.html`, `officer/assigned-complaints.html`, `officer/complaint-details.html` (`ASSIGNED -> IN_PROGRESS -> RESOLVED` transitions and JSON/multipart field progress updates with `OFFICER_UPDATE` / `RESOLUTION_PROOF` images), `officer/notifications.html`, and `officer/profile.html`.

---

## 3. Backend Structure (`src/main/java/com/fixora/fixora/`)

- **Config (`config/`)**: `AppProperties` (typed config binding for `fixora.*`), `SecurityConfig` (session & CSRF filter chain, route authorization, BCrypt), `AdminBootstrapRunner` (env-driven initial Admin creation).
- **Controllers (`controller/`)**: `AuthController`, `PublicController`, `CitizenController`, `AdminController`, `OfficerController`, `NotificationController`, `AiController`, `AttachmentController`.
- **Services (`service/`, `service/impl/`)**: Business logic, specification-based filtering/pagination, status history recording (`ComplaintSupport`), and transaction boundaries.
- **Validation (`validation/`)**: `ComplaintTransitionValidator` (role & state transition matrix + 7-day reopen window) and `FileUploadValidator` (extension, MIME, 5 MB/file, 5 files/complaint, magic bytes).
- **Security & Exceptions (`security/`, `exception/`)**: `CustomUserDetails`, `CustomUserDetailsService`, `RestAuthenticationEntryPoint` (401 JSON), `RestAccessDeniedHandler` (403 JSON), `GlobalExceptionHandler` (consistent `ApiErrorResponse` without stack traces).

---

## 4. Database Overview (`db/migration/`)

Managed exclusively by Flyway with `spring.jpa.hibernate.ddl-auto=validate`:

1. `departments`: Municipal departments (`id`, `department_name`, `description`, `is_active`, `created_at`).
2. `users`: Citizens, Officers, and Admins (`id`, `full_name`, `email`, `phone`, `password_hash`, `role`, `department_id`, `is_active`, `must_change_password`, timestamps).
3. `issue_categories`: Categories mapped to default departments (`id`, `category_name`, `description`, `default_department_id`, `is_active`, `created_at`).
4. `complaints`: Core civic complaint records with `complaint_number` (`FX-YYYY-XXXXXX`), location/coordinates, `is_public`, priority, status, and AI triage metadata.
5. `complaint_attachments`: File metadata (`stored_file_name`, `file_path`, `content_type`, `file_size`, `attachment_type`, `uploaded_by`).
6. `complaint_assignments`: Full assignment audit trail with `is_current` flag.
7. `complaint_status_history`: Chronological status transitions and officer progress updates.
8. `notifications`: Per-user alerts with `is_read` flag.
9. `feedback`: Citizen rating (1–5) and optional comments, constrained to one feedback per complaint (`uk_feedback_complaint`).

---

## 5. Authentication, Security & Role-Based Access

1. **Session & CSRF Flow**:
   - Client calls `GET /api/v1/auth/csrf` -> receives `{ token, headerName: "X-CSRF-TOKEN", parameterName: "_csrf" }`.
   - Client submits `POST /api/v1/auth/login` with `credentials: "include"` and `X-CSRF-TOKEN`.
   - Spring Security authenticates via `BCryptPasswordEncoder`, rotates session ID (`migrateSession()`), and issues HTTP-only `FIXORA_SESSION` cookie (`SameSite=Lax`).
   - Frontend immediately refreshes CSRF token and calls `GET /api/v1/auth/me` to verify identity, `role`, and `mustChangePassword`.
2. **Mandatory Password Change**:
   - Accounts with `mustChangePassword = true` cannot bypass the password-change modal via login or direct URL navigation (`requireAuthSession` enforces `POST /api/v1/auth/change-password` before loading any portal).
3. **Role & Object-Level Authorization**:
   - `/api/v1/citizen/**` -> `ROLE_CITIZEN` (ownership verified per complaint).
   - `/api/v1/admin/**` -> `ROLE_ADMIN`.
   - `/api/v1/officer/**` -> `ROLE_OFFICER` (assignment ownership verified per complaint).
   - `/api/v1/notifications/**`, `/api/v1/ai/**` -> authenticated users (notifications scoped to current user).
   - `/api/v1/attachments/{id}` -> public if complaint `isPublic = true`; otherwise restricted to owning Citizen, assigned Officer, or Admin (`401` for guests, `403` for unauthorized users).

---

## 6. Complaint Lifecycle

```text
SUBMITTED ──(Admin)──▶ UNDER_REVIEW ──(Admin Assign)──▶ ASSIGNED ──(Officer)──▶ IN_PROGRESS ──(Officer)──▶ RESOLVED
    │                       │                                                                               │     │
    └────(Admin Reject)─────┴──────────────────────────▶ REJECTED                                (Citizen)  │     │ (Citizen <= 7 days)
                                                                                                   Close    ▼     ▼ Reopen
                                                                                                         CLOSED   REOPENED ──(Admin)──▶ UNDER_REVIEW
```

- `CLOSED` and `REJECTED` are terminal states.
- Rejection requires non-blank remarks.
- Admin assignment/reassignment requires the complaint to be in `UNDER_REVIEW`, `ASSIGNED`, or `IN_PROGRESS`, and the officer must be active and belong to the target department.

---

## 7. AI Triage & File Storage

- **AI Triage (`AiCategorizationServiceImpl`)**:
  - Invoked via `POST /api/v1/ai/analyze` and automatically during `createComplaint`.
  - When `GEMINI_API_KEY` is configured, calls Gemini (`x-goog-api-key` header) with backend-only credentials and validates returned category and priority against active database categories.
  - When `GEMINI_API_KEY` is absent or an API call fails, falls back seamlessly to deterministic keyword heuristics (`analysisSource: "RULE_BASED"`, `confidence: null`).
- **File Storage (`FileStorageServiceImpl` & `FileUploadValidator`)**:
  - Validates `JPG`, `JPEG`, `PNG`, `WEBP` by extension, MIME type, and file header magic bytes.
  - Enforces max 5 files per complaint and max 5 MB per file.
  - Stores files outside static resources (`./uploads/complaints/<complaintId>/<uuid>.<ext>`) with path-traversal checks.

---

## 8. Notification Workflow

`NotificationServiceImpl` generates persistent in-app notifications on:
- Complaint submission (Citizen confirmation + Admin alert)
- Admin status changes / rejections (Citizen + assigned Officer if rejected)
- Assignment / reassignment (new Officer, previous Officer on reassignment, Citizen)
- Officer progress updates (`IN_PROGRESS`, field updates, `RESOLVED` -> Citizen + Admins)
- Citizen reopen / close actions (Admins + assigned Officer)

Users retrieve paginated alerts (`GET /api/v1/notifications`) and mark individual or all alerts read (`PATCH /api/v1/notifications/{id}/read`, `PATCH /api/v1/notifications/read-all`).
