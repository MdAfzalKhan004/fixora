# Fixora – REST API Documentation (Phase 2)

Base URL: `/api/v1`

---

## General Conventions

### Authentication & Sessions
Fixora uses **HTTP-only session cookies** (`FIXORA_SESSION`) managed by Spring Security.
- Include `credentials: "include"` in browser `fetch` calls.
- Public endpoints (`/api/v1/public/**`, `/api/v1/auth/csrf`, `/api/v1/auth/register`, `/api/v1/auth/login`) do not require a session.

### CSRF Protection
State-changing requests (`POST`, `PATCH`, `PUT`, `DELETE`) require a valid CSRF token:
1. Call `GET /api/v1/auth/csrf`.
2. Send the returned `token` in the header specified by `headerName` (`X-CSRF-TOKEN`).

### Standard Error Response
All errors return a consistent JSON structure without stack traces or internal SQL details:

```json
{
  "timestamp": "2026-12-14T15:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for one or more fields.",
  "path": "/api/v1/auth/register",
  "fieldErrors": {
    "email": "Please enter a valid email address."
  }
}
```

---

## 1. Authentication APIs (`/api/v1/auth`)

### `GET /api/v1/auth/csrf`
- **Auth**: Public
- **Response (`200 OK`)**:
```json
{
  "token": "e8d7f6a2-...",
  "headerName": "X-CSRF-TOKEN",
  "parameterName": "_csrf"
}
```

### `POST /api/v1/auth/register`
Registers a new `CITIZEN` user (cannot create `ADMIN` or `OFFICER`).
- **Auth**: Public (+ CSRF token)
- **Request**:
```json
{
  "fullName": "Ananya Sharma",
  "email": "ananya@example.com",
  "phone": "+91 9876543210",
  "password": "StrongPassword123!"
}
```
- **Response (`201 Created`)**:
```json
{
  "id": 2,
  "fullName": "Ananya Sharma",
  "email": "ananya@example.com",
  "phone": "+91 9876543210",
  "role": "CITIZEN",
  "departmentId": null,
  "departmentName": null,
  "active": true,
  "mustChangePassword": false,
  "createdAt": "2026-12-14T15:05:00"
}
```
- **Errors**: `400 Bad Request` (validation), `409 Conflict` (duplicate email).

### `POST /api/v1/auth/login`
- **Auth**: Public (+ CSRF token)
- **Request**:
```json
{
  "email": "ananya@example.com",
  "password": "StrongPassword123!"
}
```
- **Response (`200 OK`)**: Same `UserResponse` object as above + sets `FIXORA_SESSION` cookie.
- **Errors**: `401 Unauthorized` (invalid credentials or deactivated account).

### `POST /api/v1/auth/logout`
- **Auth**: Authenticated (+ CSRF token)
- **Response (`200 OK`)**:
```json
{
  "success": true,
  "message": "Logged out successfully."
}
```

### `GET /api/v1/auth/me`
- **Auth**: Authenticated
- **Response (`200 OK`)**: `UserResponse` of the currently signed-in user.

### `POST /api/v1/auth/change-password`
- **Auth**: Authenticated (+ CSRF token)
- **Request**:
```json
{
  "currentPassword": "OldPassword123!",
  "newPassword": "NewStrongPassword456!"
}
```
- **Response (`200 OK`)**: `{ "success": true, "message": "Password updated successfully." }`

---

## 2. Public APIs (`/api/v1/public`)

All public APIs never return private citizen email, phone, or personal names.

### `GET /api/v1/public/stats`
- **Response (`200 OK`)**:
```json
{
  "totalPublicIssues": 14,
  "resolvedOrClosedCount": 9,
  "activeInProgressCount": 5,
  "activeDepartments": 5,
  "activeCategories": 6,
  "averageFeedbackRating": 4.5
}
```

### `GET /api/v1/public/categories`
- **Response (`200 OK`)**: Array of active `CategoryResponse` objects.

### `GET /api/v1/public/issues`
- **Query Params**: `search`, `categoryId`, `priority` (`LOW|MEDIUM|HIGH|URGENT`), `status`, `page` (default `0`), `size` (default `10`, max `50`), `sort` (`newest|oldest`)
- **Response (`200 OK`)**: `PagedResponse<PublicIssueSummaryResponse>` containing only `isPublic = true` complaints.

### `GET /api/v1/public/issues/{id}`
- **Response (`200 OK`)**: `PublicIssueDetailResponse` (returns `404` if complaint does not exist or is private).

---

## 3. Citizen APIs (`/api/v1/citizen`)
Requires role: `CITIZEN`.

### `GET /api/v1/citizen/dashboard`
Returns complaint counts, unread notification count, and 5 most recent complaints for the signed-in citizen.

### `POST /api/v1/citizen/complaints` (`multipart/form-data`)
Creates a new complaint with optional image attachments (max 5 images, 5 MB each; JPG, JPEG, PNG, WEBP).

- **Form Fields**:
  - `title` (string, required, 6–150 chars)
  - `description` (string, required, 20–4000 chars)
  - `categoryId` (number, required)
  - `priority` (enum `LOW|MEDIUM|HIGH|URGENT`, optional — defaults to AI suggestion or `MEDIUM`)
  - `locationAddress` (string, required, 5–255 chars)
  - `area` (string, required, 2–120 chars)
  - `landmark` (string, optional, max 160 chars)
  - `latitude` (decimal -90..90, optional)
  - `longitude` (decimal -180..180, optional)
  - `isPublic` (boolean, optional, default `true`)
  - `images` (file[], optional, repeated `images` parts)
- **Response (`201 Created`)**: Full `ComplaintDetailResponse` including generated `complaintNumber` (e.g. `FX-2026-000001`), `status: "SUBMITTED"`, AI suggestion metadata, attachments, and initial status history.

### `GET /api/v1/citizen/complaints`
- **Query Params**: `search`, `categoryId`, `priority`, `status`, `page`, `size`, `sort`
- **Response (`200 OK`)**: `PagedResponse<ComplaintSummaryResponse>` scoped strictly to the signed-in citizen.

### `GET /api/v1/citizen/complaints/{id}`
- **Errors**: `403 Forbidden` if complaint belongs to another citizen.

### `POST /api/v1/citizen/complaints/{id}/reopen`
Reopens a `RESOLVED` complaint within **7 days** of `resolvedAt`.
- **Request**: `{ "remarks": "Issue recurred after heavy rain." }`
- **Response (`200 OK`)**: Updated `ComplaintDetailResponse` with status `REOPENED`.

### `POST /api/v1/citizen/complaints/{id}/close`
Confirms resolution of a `RESOLVED` complaint and transitions it to terminal `CLOSED`.
- **Request (optional body)**: `{ "remarks": "Work verified on site, thank you." }`

### `POST /api/v1/citizen/complaints/{id}/feedback`
Submits citizen satisfaction feedback (`rating`: 1–5, `comments`: optional) for a `RESOLVED` or `CLOSED` complaint (one feedback per complaint).
- **Response (`201 Created`)**: `FeedbackResponse`

### `GET /api/v1/citizen/profile` & `PATCH /api/v1/citizen/profile`
- **PATCH Request**: `{ "fullName": "Ananya R. Sharma", "phone": "+91 9876500000" }`

---

## 4. Admin APIs (`/api/v1/admin`)
Requires role: `ADMIN`.

### `GET /api/v1/admin/dashboard`
Returns status counts, active officers/departments counts, priority breakdown, and recent complaints.

### `GET /api/v1/admin/complaints`
- **Query Params**: `search`, `categoryId`, `departmentId`, `officerId`, `priority`, `status`, `page`, `size`, `sort`

### `GET /api/v1/admin/complaints/{id}`
Returns full `ComplaintDetailResponse` including citizen contact details, assignment history, status history, attachments, and feedback.

### `PATCH /api/v1/admin/complaints/{id}/status`
Transitions complaint status according to lifecycle rules (e.g., `SUBMITTED -> UNDER_REVIEW`, `REOPENED -> UNDER_REVIEW`, `RESOLVED -> CLOSED`, or `-> REJECTED`).
- **Request**:
```json
{
  "status": "UNDER_REVIEW",
  "remarks": "Verified location and severity.",
  "categoryId": 1,
  "priority": "HIGH"
}
```
> `remarks` is mandatory when `status` is `REJECTED`.

### `POST /api/v1/admin/complaints/{id}/assign`
Assigns (`UNDER_REVIEW -> ASSIGNED`) or reassigns (`ASSIGNED|IN_PROGRESS -> ASSIGNED`) a complaint to an active officer belonging to the target department.
- **Request**:
```json
{
  "departmentId": 1,
  "officerId": 4,
  "assignmentRemarks": "Dispatch field crew for urgent repair.",
  "priority": "URGENT",
  "categoryId": 1
}
```
- **Errors**: `400 Bad Request` if officer is inactive or belongs to a different department; `400 Bad Request` if complaint is not `UNDER_REVIEW`, `ASSIGNED`, or `IN_PROGRESS`.

### Officers, Departments, Categories & Analytics
- `GET /api/v1/admin/officers`
- `POST /api/v1/admin/officers` (`{ "fullName", "email", "phone", "password", "departmentId", "mustChangePassword" }`)
- `PATCH /api/v1/admin/officers/{id}` (`{ "fullName", "phone", "departmentId", "active" }`)
- `GET /api/v1/admin/departments`, `POST /api/v1/admin/departments`, `PATCH /api/v1/admin/departments/{id}`
- `GET /api/v1/admin/categories`, `POST /api/v1/admin/categories`, `PATCH /api/v1/admin/categories/{id}`
- `GET /api/v1/admin/analytics`

---

## 5. Officer APIs (`/api/v1/officer`)
Requires role: `OFFICER`. All complaint endpoints enforce assignment ownership (`403 Forbidden` if not assigned to the signed-in officer).

- `GET /api/v1/officer/dashboard`
- `GET /api/v1/officer/complaints` (query: `search`, `priority`, `status`, `page`, `size`, `sort`)
- `GET /api/v1/officer/complaints/{id}`
- `PATCH /api/v1/officer/complaints/{id}/status` (`{ "status": "IN_PROGRESS" | "RESOLVED", "remarks": "..." }`)
- `POST /api/v1/officer/complaints/{id}/updates` (supports both `application/json` `{ "remarks": "..." }` and `multipart/form-data` with `remarks`, `attachmentType`, and `images`)
- `GET /api/v1/officer/profile`, `PATCH /api/v1/officer/profile`

---

## 6. Notifications APIs (`/api/v1/notifications`)
Requires authentication. Scoped strictly to the signed-in user.

- `GET /api/v1/notifications?page=0&size=20`
- `PATCH /api/v1/notifications/{id}/read`
- `PATCH /api/v1/notifications/read-all`

---

## 7. AI Categorization API (`/api/v1/ai/analyze`)
Requires authentication (`CITIZEN`, `OFFICER`, or `ADMIN`).

- **Request**:
```json
{
  "title": "Exposed live electrical box near school gate",
  "description": "Sparking junction box with open door on Elm Street near primary school."
}
```
- **Response (`200 OK`)**:
```json
{
  "suggestedCategoryId": 3,
  "suggestedCategoryName": "Electricity Problems",
  "suggestedPriority": "URGENT",
  "confidence": 0.94,
  "explanation": "Exposed sparking electrical equipment near a school poses an immediate safety hazard.",
  "analysisSource": "GEMINI"
}
```
> When `GEMINI_API_KEY` is not configured or Gemini is unavailable, `analysisSource` is `"RULE_BASED"` and `confidence` is `null`.

---

## 8. Attachment Retrieval (`/api/v1/attachments/{id}`)
- **Auth**: Public if complaint `isPublic = true`; otherwise restricted to owning `CITIZEN`, assigned `OFFICER`, or `ADMIN` (`401` if anonymous, `403` if unauthorized user).
- **Response (`200 OK`)**: Raw image stream with stored MIME content-type (`image/jpeg`, `image/png`, `image/webp`).
