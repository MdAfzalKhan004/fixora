# Fixora – User Guide

Welcome to **Fixora**, the Smart Civic Issue Reporting Platform. This guide explains how Visitors, Citizens, Administrators, and Department Officers use the application.

---

## 1. Public Visitors (No Login Required)

1. **Homepage (`index.html`)**: View live public issue counts, active municipal departments, issue categories, and recently reported public issues.
2. **Explore Public Issues (`explore-issues.html`)**: Search by complaint number, title, or area, and filter by category, priority, status, or sort order.
3. **Public Issue Details (`issue-details.html`)**: Click **View Issue Details** on any public issue to read its description, location, public attachments, and anonymized status timeline. Citizen names, emails, and phone numbers are never shown publicly.
4. **Informational Pages**: Visit **About Us** (`about.html`), **How It Works** (`how-it-works.html`), and **Contact** (`contact.html`).

---

## 2. Citizens

### Registration & Login
1. Click **Register** (`auth/register.html`) and fill in your Full Name, Email Address, Phone Number, and Password (8+ characters), accept the terms, and submit.
2. Sign in on **Login** (`auth/login.html`). You will be redirected to `citizen/dashboard.html`.

### Submitting a Complaint (`citizen/report-issue.html`)
1. Enter a concise **Complaint Title** (6–150 chars), select an **Issue Category**, and write a **Detailed Description** (20–4000 chars).
2. *(Optional)* Click **Analyze Description** in the **Smart Triage Assistant** panel to receive a suggested category and priority from Gemini AI or the rule-based triage engine, then click **Apply Suggestion** if desired.
3. Enter the **Location Address**, **Area / Ward**, optional **Landmark**, and optional **Latitude / Longitude** (or click **Detect My Current Location**).
4. Choose whether the complaint is **Public** (visible on Explore Issues while keeping your contact details private).
5. *(Optional)* Drag and drop or browse up to **5 images** (`JPG`, `JPEG`, `PNG`, `WEBP`, max 5 MB each).
6. Click **Submit Complaint**. Fixora generates a tracking number (e.g., `FX-2026-000001`).

### Tracking, Closing, Reopening & Feedback (`citizen/my-complaints.html`, `citizen/complaint-details.html`)
- Filter and search all your submitted complaints in **My Complaints**.
- Open **View Details** to inspect uploaded images, assigned department/officer, and the chronological status timeline.
- When status reaches **Resolved**:
  - Click **Confirm & Close Complaint** if the work is satisfactory (`CLOSED` is final).
  - Click **Reopen Complaint** within **7 days** of resolution (providing a reason) if the issue persists (`REOPENED`).
  - Submit a **1–5 star rating** and optional comments under **Citizen Resolution Feedback**.

### Notifications & Profile
- View unread alerts in **Notifications** (`citizen/notifications.html`) and click **Mark as Read** or **Mark All as Read**.
- Update your name/phone or change your password in **Profile** (`citizen/profile.html`).

---

## 3. Administrators

1. Sign in via `auth/login.html` with your administrator account to access `admin/dashboard.html`.
2. **Review & Triage (`admin/complaints.html` -> `Manage`)**:
   - Inspect citizen details, location, attachments, and AI triage metadata.
   - Transition incoming `SUBMITTED` or `REOPENED` complaints to **Under Review** (or **Reject** with mandatory remarks).
   - Once **Under Review** (or **Assigned** / **In Progress** for reassignment), select a target **Department** and an active **Officer** in that department, optionally adjust category/priority, add assignment instructions, and click **Assign Officer**.
   - Close `RESOLVED` complaints if needed.
3. **Manage Officers (`admin/officers.html`)**: Create officer accounts (with temporary password and optional "Require password change on first login"), edit details/department, or activate/deactivate accounts.
4. **Manage Departments & Categories (`admin/departments.html`, `admin/categories.html`)**: Add, edit, or activate/deactivate departments and issue categories with default department routing.
5. **Analytics & Notifications (`admin/analytics.html`, `admin/notifications.html`)**: Monitor resolution rate, average citizen rating, and status/department/category/priority distributions.

---

## 4. Department Officers

1. Sign in via `auth/login.html`.
2. **Mandatory Password Change**: If your account has `mustChangePassword` enabled (e.g., first login with a temporary password), a non-dismissible **Password Change Required** dialog will appear. Update your password before accessing the Officer portal.
3. **Work on Assigned Complaints (`officer/dashboard.html`, `officer/assigned-complaints.html`)**:
   - View complaints assigned specifically to you.
   - Open a complaint (`officer/complaint-details.html`) to view location, citizen details, assignment instructions, and uploaded photos.
   - Transition status from **Assigned** to **In Progress** (with remarks, minimum 5 characters).
   - Post **Field Progress Updates** with optional photos (`Field Progress Update` or `Resolution Proof`, respecting the 5-image limit per complaint).
   - Once work is complete, transition status from **In Progress** to **Resolved** (with resolution remarks).
4. **Notifications & Profile (`officer/notifications.html`, `officer/profile.html`)**: Mark assignment/reopen alerts as read, update duty contact details, or change your password.
