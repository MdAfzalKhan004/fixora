/**
 * Fixora – Shared UI Utilities, Session/Auth Guard, Badges, Modals, Notifications & Public Pages
 */
(function (global) {
  "use strict";

  const Api = global.FixoraApi;
  const Validate = global.FixoraValidation;

  const STATUS_META = {
    SUBMITTED: { label: "Submitted", className: "status-submitted" },
    UNDER_REVIEW: { label: "Under Review", className: "status-under_review" },
    ASSIGNED: { label: "Assigned", className: "status-assigned" },
    IN_PROGRESS: { label: "In Progress", className: "status-in_progress" },
    RESOLVED: { label: "Resolved", className: "status-resolved" },
    CLOSED: { label: "Closed", className: "status-closed" },
    REOPENED: { label: "Reopened", className: "status-reopened" },
    REJECTED: { label: "Rejected", className: "status-rejected" }
  };

  const PRIORITY_META = {
    LOW: { label: "Low", className: "priority-low" },
    MEDIUM: { label: "Medium", className: "priority-medium" },
    HIGH: { label: "High", className: "priority-high" },
    URGENT: { label: "Urgent", className: "priority-urgent" }
  };

  const ROLE_LABELS = {
    CITIZEN: "Citizen",
    ADMIN: "Administrator",
    OFFICER: "Department Officer"
  };

  const ATTACHMENT_TYPE_LABELS = {
    CITIZEN_EVIDENCE: "Citizen Evidence",
    OFFICER_UPDATE: "Officer Progress",
    RESOLUTION_PROOF: "Resolution Proof"
  };

  /* ------------------------------------------------------------------------
     HTML Escaping & Formatting
     ------------------------------------------------------------------------ */
  function escapeHtml(value) {
    return String(value ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function formatDateTime(isoString) {
    if (!isoString) return "—";
    const normalized = /Z$|[+-]\d{2}:\d{2}$/.test(isoString) ? isoString : `${isoString}Z`;
    const date = new Date(normalized);
    if (Number.isNaN(date.getTime())) return String(isoString);
    return date.toLocaleString(undefined, {
      year: "numeric",
      month: "short",
      day: "numeric",
      hour: "2-digit",
      minute: "2-digit"
    });
  }

  function formatDate(isoString) {
    if (!isoString) return "—";
    const normalized = /Z$|[+-]\d{2}:\d{2}$/.test(isoString) ? isoString : `${isoString}Z`;
    const date = new Date(normalized);
    if (Number.isNaN(date.getTime())) return String(isoString);
    return date.toLocaleDateString(undefined, {
      year: "numeric",
      month: "short",
      day: "numeric"
    });
  }

  function formatFileSize(bytes) {
    const num = Number(bytes || 0);
    if (num < 1024) return `${num} B`;
    if (num < 1024 * 1024) return `${(num / 1024).toFixed(1)} KB`;
    return `${(num / (1024 * 1024)).toFixed(2)} MB`;
  }

  function getInitials(name) {
    const parts = String(name || "").trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return "FX";
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }

  function getDashboardUrl(role, basePrefix = "../") {
    switch (role) {
      case "ADMIN":
        return `${basePrefix}admin/dashboard.html`;
      case "OFFICER":
        return `${basePrefix}officer/dashboard.html`;
      case "CITIZEN":
      default:
        return `${basePrefix}citizen/dashboard.html`;
    }
  }

  function getCategoryIllustration(categoryName) {
    const name = String(categoryName || "").toLowerCase();
    if (name.includes("water") || name.includes("drain")) return "assets/images/sample-water.svg";
    if (name.includes("light") || name.includes("electric")) return "assets/images/sample-streetlight.svg";
    if (name.includes("waste") || name.includes("sanitation")) return "assets/images/sample-waste.svg";
    return "assets/images/sample-road.svg";
  }

  function getCategoryIconSvg(categoryName) {
    const name = String(categoryName || "").toLowerCase();
    if (name.includes("water")) {
      return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2.69l5.66 5.66a8 8 0 1 1-11.31 0z"/></svg>`;
    }
    if (name.includes("electric")) {
      return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>`;
    }
    if (name.includes("waste") || name.includes("sanitation")) {
      return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/><path d="M10 11v6M14 11v6"/></svg>`;
    }
    if (name.includes("light")) {
      return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 18h6M10 22h4M12 2a7 7 0 0 0-4 12.7c.6.5 1 1.3 1 2.1h6c0-.8.4-1.6 1-2.1A7 7 0 0 0 12 2z"/></svg>`;
    }
    if (name.includes("drain")) {
      return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 15h18M3 19h18M7 11c1.5-2 3.5-2 5 0s3.5 2 5 0M7 7c1.5-2 3.5-2 5 0s3.5 2 5 0"/></svg>`;
    }
    return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 19L8 5M16 5l4 14M12 6v3M12 12v3M12 18v1"/></svg>`;
  }

  /* ------------------------------------------------------------------------
     Badges, Timelines & Attachments
     ------------------------------------------------------------------------ */
  function renderStatusBadge(statusCode) {
    const meta = STATUS_META[statusCode] || {
      label: statusCode || "Unknown",
      className: "status-submitted"
    };
    return `<span class="badge ${meta.className}"><span class="badge-dot" aria-hidden="true"></span>${escapeHtml(meta.label)}</span>`;
  }

  function renderPriorityBadge(priorityCode) {
    const meta = PRIORITY_META[priorityCode] || {
      label: priorityCode || "Medium",
      className: "priority-medium"
    };
    return `<span class="badge ${meta.className}">${escapeHtml(meta.label)}</span>`;
  }

  function renderTimeline(timelineItems) {
    if (!timelineItems || !timelineItems.length) {
      return `<p class="form-hint">No status updates recorded yet.</p>`;
    }
    return `<div class="timeline">
      ${timelineItems
        .map((item, idx) => {
          const isLatest = idx === timelineItems.length - 1;
          const status = item.newStatus || item.status;
          const dateLabel = item.createdAt ? formatDateTime(item.createdAt) : item.date || "";
          const actor = item.changedByName
            ? `<div class="form-hint" style="margin-top:0.2rem;">By ${escapeHtml(item.changedByName)}${
                item.changedByRole ? ` (${escapeHtml(ROLE_LABELS[item.changedByRole] || item.changedByRole)})` : ""
              }</div>`
            : "";
          const note = item.remarks || item.note || "";
          return `<div class="timeline-item ${isLatest ? "is-latest" : ""}">
            <span class="timeline-marker" aria-hidden="true"></span>
            <div class="timeline-header">
              ${renderStatusBadge(status)}
              <span class="timeline-date">${escapeHtml(dateLabel)}</span>
            </div>
            <p class="timeline-note">${escapeHtml(note)}</p>
            ${actor}
          </div>`;
        })
        .join("")}
    </div>`;
  }

  function renderAttachmentsGrid(attachments, emptyMessage = "No image attachments uploaded.") {
    if (!attachments || !attachments.length) {
      return `<div class="alert alert-info" style="margin-bottom:0;">
        <div>${escapeHtml(emptyMessage)}</div>
      </div>`;
    }
    return `<div class="evidence-grid">
      ${attachments
        .map((att) => {
          const url = att.downloadUrl || `/api/v1/attachments/${encodeURIComponent(att.id)}`;
          const typeLabel = ATTACHMENT_TYPE_LABELS[att.attachmentType] || "Attachment";
          return `<div class="evidence-card">
            <a href="${escapeHtml(url)}" target="_blank" rel="noopener noreferrer" title="Open full image">
              <img src="${escapeHtml(url)}" alt="${escapeHtml(att.fileName || "Attachment image")}" loading="lazy">
            </a>
            <div style="padding:0.55rem 0.65rem;background:#FFFFFF;border-top:1px solid var(--color-border);display:grid;gap:0.25rem;">
              <div style="font-size:0.74rem;font-weight:700;color:var(--color-indigo-dark);">${escapeHtml(typeLabel)}</div>
              <div style="font-size:0.76rem;color:var(--color-text-secondary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;" title="${escapeHtml(att.fileName)}">${escapeHtml(att.fileName)}</div>
              <div style="display:flex;align-items:center;justify-content:space-between;gap:0.4rem;font-size:0.74rem;color:var(--color-text-secondary);">
                <span>${escapeHtml(formatFileSize(att.fileSize))}</span>
                <a href="${escapeHtml(url)}" download="${escapeHtml(att.fileName)}" style="font-weight:600;">Download</a>
              </div>
            </div>
          </div>`;
        })
        .join("")}
    </div>`;
  }

  function renderAiMetadataBox(complaint) {
    if (!complaint || (!complaint.aiAnalysisSource && !complaint.aiSuggestedCategoryName && !complaint.aiSuggestedPriority)) {
      return "";
    }
    const sourceLabel =
      complaint.aiAnalysisSource === "GEMINI" ? "Gemini AI" : "Rule-Based Triage";
    const confidenceText =
      complaint.aiConfidence !== null && complaint.aiConfidence !== undefined
        ? `${Math.round(Number(complaint.aiConfidence) * 100)}%`
        : "Heuristic match";

    return `
      <div class="ai-suggestion-box" style="margin-bottom:1.25rem;">
        <div class="ai-suggestion-header">
          <span class="ai-suggestion-title">Automated Triage Analysis</span>
          <span class="badge badge-teal">${escapeHtml(sourceLabel)}</span>
        </div>
        <div class="detail-meta-grid" style="margin-bottom:0.55rem;">
          <div class="meta-item">
            <span class="meta-item-label">Suggested Category</span>
            <span class="meta-item-value">${escapeHtml(complaint.aiSuggestedCategoryName || "—")}</span>
          </div>
          <div class="meta-item">
            <span class="meta-item-label">Suggested Priority &amp; Confidence</span>
            <span class="meta-item-value">${escapeHtml(complaint.aiSuggestedPriority || "—")} (${escapeHtml(confidenceText)})</span>
          </div>
        </div>
        ${complaint.aiExplanation ? `<p class="form-hint" style="margin:0;">${escapeHtml(complaint.aiExplanation)}</p>` : ""}
      </div>
    `;
  }

  /* ------------------------------------------------------------------------
     Alerts, Error Rendering, Toast Notifications & Confirm Dialogs
     ------------------------------------------------------------------------ */
  function renderAlert(type, message) {
    const cls =
      type === "success"
        ? "alert-success"
        : type === "warning"
        ? "alert-warning"
        : type === "danger"
        ? "alert-danger"
        : "alert-info";
    return `<div class="alert ${cls}" role="${type === "danger" ? "alert" : "status"}">
      <div>${escapeHtml(message)}</div>
    </div>`;
  }

  function applyApiError(err, { form = null, feedbackEl = null, fieldMap = {} } = {}) {
    if (form && Validate && err && err.fieldErrors && typeof err.fieldErrors === "object") {
      Object.entries(err.fieldErrors).forEach(([backendField, msg]) => {
        const selector = fieldMap[backendField];
        if (selector) {
          const input = form.querySelector(selector);
          if (input) Validate.setFieldError(input, msg);
        }
      });
    }

    let msg = (err && err.message) || "An unexpected error occurred.";
    if (err && err.status === 401) {
      msg = err.message || "Your session has expired. Please sign in again.";
    } else if (err && err.status === 403) {
      msg = err.message || "You do not have permission to perform this action.";
    }

    if (feedbackEl) {
      feedbackEl.innerHTML = renderAlert("danger", msg);
    }
    showToast(msg, "danger");
    return msg;
  }

  function ensureToastContainer() {
    let container = document.getElementById("fixora-toast-container");
    if (!container) {
      container = document.createElement("div");
      container.id = "fixora-toast-container";
      container.className = "toast-container";
      container.setAttribute("aria-live", "polite");
      document.body.appendChild(container);
    }
    return container;
  }

  function showToast(message, variant = "info", durationMs = 4200) {
    const container = ensureToastContainer();
    const toast = document.createElement("div");
    toast.className = `toast toast-${variant}`;
    toast.setAttribute("role", "status");
    toast.innerHTML = `
      <span>${escapeHtml(message)}</span>
      <button type="button" class="toast-close" aria-label="Dismiss notification">&times;</button>
    `;
    toast.querySelector(".toast-close").addEventListener("click", () => toast.remove());
    container.appendChild(toast);

    if (durationMs > 0) {
      setTimeout(() => {
        if (toast.parentNode) toast.remove();
      }, durationMs);
    }
  }

  function openConfirmDialog({ title, message, confirmLabel = "Confirm", confirmVariant = "btn-primary", onConfirm }) {
    let modal = document.getElementById("fixora-confirm-modal");
    if (!modal) {
      modal = document.createElement("div");
      modal.id = "fixora-confirm-modal";
      modal.className = "modal-backdrop";
      modal.setAttribute("role", "dialog");
      modal.setAttribute("aria-modal", "true");
      modal.innerHTML = `
        <div class="modal-dialog">
          <div class="modal-header">
            <h3 class="card-title" id="confirm-modal-title"></h3>
            <button type="button" class="btn btn-ghost btn-sm" data-close-modal aria-label="Close dialog">&times;</button>
          </div>
          <div class="modal-body">
            <p id="confirm-modal-message" style="margin-bottom:0;"></p>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-outline" data-close-modal>Cancel</button>
            <button type="button" class="btn" id="confirm-modal-action"></button>
          </div>
        </div>
      `;
      document.body.appendChild(modal);
      modal.addEventListener("click", (e) => {
        if (e.target === modal || e.target.hasAttribute("data-close-modal")) {
          modal.classList.remove("open");
        }
      });
    }

    modal.querySelector("#confirm-modal-title").textContent = title;
    modal.querySelector("#confirm-modal-message").textContent = message;
    const actionBtn = modal.querySelector("#confirm-modal-action");
    actionBtn.textContent = confirmLabel;
    actionBtn.className = `btn ${confirmVariant}`;

    const cloned = actionBtn.cloneNode(true);
    actionBtn.parentNode.replaceChild(cloned, actionBtn);
    cloned.addEventListener("click", async () => {
      modal.classList.remove("open");
      if (typeof onConfirm === "function") await onConfirm();
    });

    modal.classList.add("open");
  }

  /* ------------------------------------------------------------------------
     Pagination Helper (1-based UI page)
     ------------------------------------------------------------------------ */
  function renderPagination(container, { page, pageSize, totalItems, onPageChange }) {
    if (!container) return;
    const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));
    const current = Math.min(Math.max(1, page), totalPages);
    const startIdx = totalItems === 0 ? 0 : (current - 1) * pageSize + 1;
    const endIdx = Math.min(totalItems, current * pageSize);

    let buttons = `<button type="button" class="page-btn" data-page="${current - 1}" ${current <= 1 ? "disabled" : ""} aria-label="Previous page">&lsaquo;</button>`;
    for (let p = 1; p <= totalPages; p += 1) {
      buttons += `<button type="button" class="page-btn ${p === current ? "active" : ""}" data-page="${p}" aria-label="Page ${p}">${p}</button>`;
    }
    buttons += `<button type="button" class="page-btn" data-page="${current + 1}" ${current >= totalPages ? "disabled" : ""} aria-label="Next page">&rsaquo;</button>`;

    container.innerHTML = `
      <span class="pagination-info">Showing ${startIdx}–${endIdx} of ${totalItems}</span>
      <div class="pagination-controls">${buttons}</div>
    `;

    container.querySelectorAll(".page-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        const nextPage = Number(btn.getAttribute("data-page"));
        if (!Number.isNaN(nextPage) && nextPage >= 1 && nextPage <= totalPages && nextPage !== current) {
          onPageChange(nextPage);
        }
      });
    });
  }

  /* ------------------------------------------------------------------------
     Mandatory Password Change Modal & Auth Session Guard
     ------------------------------------------------------------------------ */
  function openMandatoryPasswordModal(user, loginUrl = "../auth/login.html") {
    return new Promise((resolve) => {
      let modal = document.getElementById("fixora-force-password-modal");
      if (!modal) {
        modal = document.createElement("div");
        modal.id = "fixora-force-password-modal";
        modal.className = "modal-backdrop open";
        modal.setAttribute("role", "dialog");
        modal.setAttribute("aria-modal", "true");
        modal.setAttribute("aria-labelledby", "force-pw-title");
        modal.innerHTML = `
          <div class="modal-dialog" style="max-width:480px;">
            <div class="modal-header">
              <h3 class="card-title" id="force-pw-title">Password Change Required</h3>
              <span class="badge status-under_review">Security Action</span>
            </div>
            <form id="force-pw-form" novalidate>
              <div class="modal-body form-grid">
                <div class="alert alert-warning" style="margin-bottom:0;">
                  <div>
                    For account security, you must update your temporary password before continuing to the
                    <strong>${escapeHtml(ROLE_LABELS[user.role] || user.role)} Portal</strong>.
                  </div>
                </div>
                <div id="force-pw-feedback"></div>
                <div class="form-group">
                  <label class="form-label" for="force-current-pw">Current / Temporary Password <span class="required-star">*</span></label>
                  <input type="password" id="force-current-pw" class="form-control" autocomplete="current-password" required>
                  <span class="form-error"></span>
                </div>
                <div class="form-group">
                  <label class="form-label" for="force-new-pw">New Password <span class="required-star">*</span></label>
                  <input type="password" id="force-new-pw" class="form-control" autocomplete="new-password" placeholder="At least 8 characters" required>
                  <span class="form-error"></span>
                </div>
                <div class="form-group">
                  <label class="form-label" for="force-confirm-pw">Confirm New Password <span class="required-star">*</span></label>
                  <input type="password" id="force-confirm-pw" class="form-control" autocomplete="new-password" required>
                  <span class="form-error"></span>
                </div>
              </div>
              <div class="modal-footer" style="justify-content:space-between;">
                <button type="button" id="force-pw-logout" class="btn btn-outline">Sign Out</button>
                <button type="submit" id="force-pw-submit" class="btn btn-primary">Update Password &amp; Continue</button>
              </div>
            </form>
          </div>
        `;
        document.body.appendChild(modal);
      } else {
        modal.classList.add("open");
      }

      const form = modal.querySelector("#force-pw-form");
      const feedback = modal.querySelector("#force-pw-feedback");
      const submitBtn = modal.querySelector("#force-pw-submit");
      const logoutBtn = modal.querySelector("#force-pw-logout");

      logoutBtn.onclick = async () => {
        try {
          await Api.auth.logout();
        } catch (_) {
          // Ignore logout network error on cleanup
        }
        window.location.href = loginUrl;
      };

      form.onsubmit = async (e) => {
        e.preventDefault();
        Validate.clearFormErrors(form);
        feedback.innerHTML = "";

        const valid = Validate.validateFormSchema(form, [
          { selector: "#force-current-pw", rules: [{ type: "required", message: "Current password is required." }] },
          { selector: "#force-new-pw", rules: [{ type: "required", message: "New password is required." }, { type: "minLength", value: 8, message: "Use at least 8 characters." }] },
          {
            selector: "#force-confirm-pw",
            rules: [
              { type: "required", message: "Please confirm your new password." },
              { type: "match", target: () => form.querySelector("#force-new-pw"), message: "Passwords do not match." }
            ]
          }
        ]);
        if (!valid) return;

        submitBtn.disabled = true;
        submitBtn.textContent = "Updating...";

        try {
          await Api.auth.changePassword({
            currentPassword: form.querySelector("#force-current-pw").value,
            newPassword: form.querySelector("#force-new-pw").value
          });
          const refreshedUser = await Api.auth.me();
          modal.remove();
          showToast("Password updated successfully.", "success");
          resolve(refreshedUser);
        } catch (err) {
          applyApiError(err, {
            form,
            feedbackEl: feedback,
            fieldMap: {
              currentPassword: "#force-current-pw",
              newPassword: "#force-new-pw"
            }
          });
        } finally {
          submitBtn.disabled = false;
          submitBtn.textContent = "Update Password & Continue";
        }
      };
    });
  }

  function updateSidebarNotificationBadges(unreadCount) {
    const count = Number(unreadCount || 0);
    document.querySelectorAll(".sidebar-nav a[href*='notifications']").forEach((link) => {
      let badge = link.querySelector(".sidebar-badge");
      if (count > 0) {
        if (!badge) {
          badge = document.createElement("span");
          badge.className = "sidebar-badge";
          link.appendChild(badge);
        }
        badge.textContent = count > 99 ? "99+" : String(count);
      } else if (badge) {
        badge.remove();
      }
    });

    document.querySelectorAll(".topbar-icon-btn .notif-dot").forEach((dot) => {
      dot.style.display = count > 0 ? "block" : "none";
    });
  }

  function populateShellUserInfo(user) {
    document.querySelectorAll(".user-name").forEach((el) => {
      el.textContent = user.fullName;
    });
    document.querySelectorAll(".user-role").forEach((el) => {
      el.textContent = ROLE_LABELS[user.role] || user.role;
    });
    document.querySelectorAll(".user-avatar").forEach((el) => {
      el.textContent = getInitials(user.fullName);
    });

    const topbarRight = document.querySelector(".topbar-right");
    if (topbarRight && !topbarRight.querySelector(".user-pill")) {
      const pill = document.createElement("div");
      pill.className = "user-pill";
      pill.innerHTML = `
        <span class="user-avatar">${escapeHtml(getInitials(user.fullName))}</span>
        <div class="user-meta">
          <span class="user-name">${escapeHtml(user.fullName)}</span>
          <span class="user-role">${escapeHtml(ROLE_LABELS[user.role] || user.role)}</span>
        </div>
      `;
      topbarRight.appendChild(pill);
    }

    // Remove Phase 1 preview badges from authenticated portals
    document.querySelectorAll(".topbar-right .badge-preview").forEach((el) => el.remove());
  }

  async function requireAuthSession(expectedRole, loginUrl = "../auth/login.html") {
    const contentEl = document.querySelector(".dashboard-content");
    if (contentEl) {
      contentEl.dataset.authReady = "false";
      contentEl.style.opacity = "0.25";
    }

    try {
      let user = await Api.auth.me();

      if (expectedRole && user.role !== expectedRole) {
        populateShellUserInfo(user);
        if (contentEl) {
          contentEl.style.opacity = "1";
          contentEl.innerHTML = `
            <div class="state-box" style="max-width:560px;margin:2rem auto;">
              <div class="state-icon">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
              </div>
              <h2>Access Restricted (403)</h2>
              <p>You are signed in as <strong>${escapeHtml(user.fullName)}</strong> (${escapeHtml(ROLE_LABELS[user.role] || user.role)}), which does not have permission to view this portal.</p>
              <div style="display:flex;gap:0.75rem;justify-content:center;flex-wrap:wrap;margin-top:1rem;">
                <a href="${escapeHtml(getDashboardUrl(user.role, "../"))}" class="btn btn-primary">Go to My Dashboard</a>
                <button type="button" id="denied-logout-btn" class="btn btn-outline">Sign Out</button>
              </div>
            </div>
          `;
          const logoutBtn = document.getElementById("denied-logout-btn");
          if (logoutBtn) {
            logoutBtn.addEventListener("click", async () => {
              await Api.auth.logout().catch(() => null);
              window.location.href = loginUrl;
            });
          }
        }
        return null;
      }

      if (user.mustChangePassword) {
        user = await openMandatoryPasswordModal(user, loginUrl);
      }

      populateShellUserInfo(user);

      // Fetch unread count cleanly without blocking initial UI
      Api.notifications
        .list({ page: 0, size: 1 })
        .then((notifRes) => {
          if (notifRes && typeof notifRes.unreadCount === "number") {
            updateSidebarNotificationBadges(notifRes.unreadCount);
          }
        })
        .catch(() => null);

      if (contentEl) {
        contentEl.dataset.authReady = "true";
        contentEl.style.opacity = "1";
      }
      return user;
    } catch (err) {
      if (err && err.status === 401) {
        const reason = "auth_required";
        window.location.replace(`${loginUrl}?reason=${reason}`);
        return null;
      }
      if (contentEl) {
        contentEl.style.opacity = "1";
        contentEl.innerHTML = renderAlert(
          "danger",
          (err && err.message) || "Unable to verify your session. Please try refreshing or signing in again."
        );
      }
      return null;
    }
  }

  /* ------------------------------------------------------------------------
     Shared Profile Change-Password Helper & Notifications Module
     ------------------------------------------------------------------------ */
  function initChangePasswordForm(formId, feedbackId) {
    const form = document.getElementById(formId);
    if (!form || !Validate) return;
    const feedback = document.getElementById(feedbackId);

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const currentEl = form.querySelector("[data-pw-current]");
      const newEl = form.querySelector("[data-pw-new]");
      const confirmEl = form.querySelector("[data-pw-confirm]");

      const valid = Validate.validateFormSchema(form, [
        { selector: "[data-pw-current]", rules: [{ type: "required", message: "Current password is required." }] },
        { selector: "[data-pw-new]", rules: [{ type: "required", message: "New password is required." }, { type: "minLength", value: 8, message: "Use at least 8 characters." }] },
        {
          selector: "[data-pw-confirm]",
          rules: [
            { type: "required", message: "Confirm your new password." },
            { type: "match", target: () => newEl, message: "Passwords do not match." }
          ]
        }
      ]);
      if (!valid) return;

      const submitBtn = form.querySelector("button[type='submit']");
      if (submitBtn) {
        submitBtn.disabled = true;
        submitBtn.textContent = "Updating...";
      }

      try {
        const res = await Api.auth.changePassword({
          currentPassword: currentEl.value,
          newPassword: newEl.value
        });
        form.reset();
        if (feedback) feedback.innerHTML = renderAlert("success", res.message || "Password updated successfully.");
        showToast("Password updated successfully.", "success");
      } catch (err) {
        applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: {
            currentPassword: "[data-pw-current]",
            newPassword: "[data-pw-new]"
          }
        });
      } finally {
        if (submitBtn) {
          submitBtn.disabled = false;
          submitBtn.textContent = "Update Password";
        }
      }
    });
  }

  function initNotificationsPage({ listId, markAllBtnId, paginationId }) {
    const listEl = document.getElementById(listId);
    const markAllBtn = document.getElementById(markAllBtnId);
    const paginationEl = paginationId ? document.getElementById(paginationId) : null;
    if (!listEl) return;

    let currentPage = 1;
    const pageSize = 20;

    async function load() {
      listEl.innerHTML = `<div class="state-box" style="border:none;"><div class="spinner"></div><p>Loading notifications...</p></div>`;
      try {
        const res = await Api.notifications.list({ page: currentPage - 1, size: pageSize });
        const items = res.items || [];
        updateSidebarNotificationBadges(res.unreadCount || 0);

        if (markAllBtn) {
          markAllBtn.disabled = (res.unreadCount || 0) === 0;
        }

        if (!items.length) {
          listEl.innerHTML = `
            <div class="state-box" style="border:none;">
              <h3>No notifications yet</h3>
              <p>Updates about complaint assignments, progress, and resolutions will appear here.</p>
            </div>
          `;
          if (paginationEl) {
            renderPagination(paginationEl, { page: 1, pageSize, totalItems: 0, onPageChange: () => {} });
          }
          return;
        }

        listEl.innerHTML = items
          .map(
            (n) => `
            <div class="notification-item ${n.read ? "" : "unread"}">
              <div class="notification-item-main">
                <span class="notification-unread-dot" aria-hidden="true"></span>
                <div>
                  <div class="notification-title">${escapeHtml(n.title)}</div>
                  <p class="notification-msg">${escapeHtml(n.message)}</p>
                  <span class="notification-time">${escapeHtml(formatDateTime(n.createdAt))}</span>
                </div>
              </div>
              ${
                !n.read
                  ? `<button type="button" class="btn btn-outline btn-sm" data-mark-id="${escapeHtml(n.id)}">Mark as Read</button>`
                  : `<span class="badge status-closed">Read</span>`
              }
            </div>
          `
          )
          .join("");

        listEl.querySelectorAll("[data-mark-id]").forEach((btn) => {
          btn.addEventListener("click", async () => {
            const targetId = btn.getAttribute("data-mark-id");
            btn.disabled = true;
            try {
              await Api.notifications.markRead(targetId);
              showToast("Notification marked as read.", "success");
              await load();
            } catch (err) {
              btn.disabled = false;
              applyApiError(err);
            }
          });
        });

        if (paginationEl) {
          renderPagination(paginationEl, {
            page: currentPage,
            pageSize,
            totalItems: res.totalElements || items.length,
            onPageChange: (next) => {
              currentPage = next;
              load();
            }
          });
        }
      } catch (err) {
        listEl.innerHTML = `<div style="padding:1.25rem;">${renderAlert("danger", err.message || "Failed to load notifications.")}</div>`;
      }
    }

    if (markAllBtn) {
      markAllBtn.addEventListener("click", async () => {
        markAllBtn.disabled = true;
        try {
          const res = await Api.notifications.markAllRead();
          showToast((res && res.message) || "All notifications marked as read.", "success");
          await load();
        } catch (err) {
          markAllBtn.disabled = false;
          applyApiError(err);
        }
      });
    }

    load();
  }

  /* ------------------------------------------------------------------------
     Shared Public Navbar & Dashboard Sidebar Shell
     ------------------------------------------------------------------------ */
  function initPublicNav() {
    const toggleBtn = document.querySelector("[data-nav-toggle]");
    const drawer = document.querySelector("[data-mobile-drawer]");
    if (toggleBtn && drawer) {
      toggleBtn.addEventListener("click", () => {
        const isOpen = drawer.classList.toggle("open");
        toggleBtn.setAttribute("aria-expanded", String(isOpen));
        document.body.style.overflow = isOpen ? "hidden" : "";
      });

      drawer.querySelectorAll("a").forEach((link) => {
        link.addEventListener("click", () => {
          drawer.classList.remove("open");
          toggleBtn.setAttribute("aria-expanded", "false");
          document.body.style.overflow = "";
        });
      });
    }

    const page = document.body.getAttribute("data-page");
    if (page !== "login" && page !== "register") {
      syncPublicHeaderAuth();
    }
  }

  async function syncPublicHeaderAuth() {
    try {
      const user = await Api.auth.me();
      if (!user || !user.role) return;
      const dashHref = getDashboardUrl(user.role, "");

      document.querySelectorAll(".site-header .nav-actions").forEach((actionsEl) => {
        const isDrawer = Boolean(actionsEl.closest(".mobile-drawer"));
        const sizeCls = isDrawer ? "btn-block" : "btn-sm";
        actionsEl.innerHTML = `
          <a href="${escapeHtml(dashHref)}" class="btn btn-primary ${sizeCls}">My Dashboard</a>
          <button type="button" class="btn btn-outline ${sizeCls}" data-public-logout>Logout</button>
        `;
      });

      document.querySelectorAll("[data-public-logout]").forEach((btn) => {
        btn.addEventListener("click", async () => {
          await Api.auth.logout().catch(() => null);
          window.location.reload();
        });
      });

      // Update hero "Report an Issue" CTA if citizen is already signed in
      const heroReportBtn = document.querySelector(".hero-actions a[href='auth/login.html']");
      if (heroReportBtn) {
        heroReportBtn.href = user.role === "CITIZEN" ? "citizen/report-issue.html" : dashHref;
      }
    } catch (_) {
      // Anonymous guest: keep Login / Register buttons as-is
    }
  }

  function initDashboardShell(logoutRedirectUrl = "../auth/login.html") {
    const sidebar = document.querySelector(".dashboard-sidebar");
    const overlay = document.querySelector(".sidebar-overlay");
    const openBtn = document.querySelector("[data-sidebar-open]");
    const closeBtn = document.querySelector("[data-sidebar-close]");

    const setOpen = (open) => {
      if (!sidebar || !overlay) return;
      sidebar.classList.toggle("open", open);
      overlay.classList.toggle("open", open);
    };

    if (openBtn) openBtn.addEventListener("click", () => setOpen(true));
    if (closeBtn) closeBtn.addEventListener("click", () => setOpen(false));
    if (overlay) overlay.addEventListener("click", () => setOpen(false));

    document.querySelectorAll("[data-logout-trigger]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.preventDefault();
        openConfirmDialog({
          title: "Confirm Logout",
          message: "End your current authenticated Fixora session and return to the login page?",
          confirmLabel: "Log Out",
          confirmVariant: "btn-danger",
          onConfirm: async () => {
            try {
              await Api.auth.logout();
            } catch (_) {
              // Ensure redirect even if session already expired
            }
            window.location.href = logoutRedirectUrl;
          }
        });
      });
    });
  }

  /* ------------------------------------------------------------------------
     Public Pages Logic (Home, Explore Issues, Issue Details, Contact)
     ------------------------------------------------------------------------ */
  function renderPublicIssueCard(issue, detailBaseHref) {
    const code = issue.complaintNumber || issue.id;
    const desc = issue.descriptionPreview || issue.description || "";
    const cat = issue.categoryName || issue.category || "Civic Issue";
    const dateLabel = issue.submittedAt ? formatDate(issue.submittedAt) : issue.submittedDate || "";
    const illustration = getCategoryIllustration(cat);

    return `
      <article class="issue-card">
        <div class="issue-card-media">
          <img src="${escapeHtml(illustration)}" alt="${escapeHtml(cat)} illustration for ${escapeHtml(issue.title)}" loading="lazy">
        </div>
        <div class="issue-card-body">
          <div class="issue-card-meta-top">
            <span class="issue-code">${escapeHtml(code)}</span>
            <div style="display:flex;gap:0.35rem;flex-wrap:wrap;">
              ${issue.priority ? renderPriorityBadge(issue.priority) : ""}
              ${renderStatusBadge(issue.status)}
            </div>
          </div>
          <h3 class="issue-card-title">${escapeHtml(issue.title)}</h3>
          <p class="issue-card-desc">${escapeHtml(desc)}</p>
          <div class="issue-card-details">
            <div class="issue-detail-row">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>
              <span>${escapeHtml(issue.area)}</span>
            </div>
            <div class="issue-detail-row">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 7h16M4 12h16M4 17h10"/></svg>
              <span>${escapeHtml(cat)} &middot; ${escapeHtml(dateLabel)}</span>
            </div>
          </div>
          <div style="margin-top:0.85rem;">
            <a href="${detailBaseHref}?id=${encodeURIComponent(issue.id)}" class="btn btn-outline btn-sm btn-block">View Issue Details</a>
          </div>
        </div>
      </article>
    `;
  }

  async function initHomePage() {
    const statTotal = document.querySelector("[data-stat='total']");
    const statResolved = document.querySelector("[data-stat='resolved']");
    const statInProgress = document.querySelector("[data-stat='inProgress']");
    const statDepts = document.querySelector("[data-stat='departments']");
    const categoriesGrid = document.querySelector(".categories-grid");
    const recentContainer = document.getElementById("home-recent-issues");

    // 1. Load live platform statistics
    try {
      const stats = await Api.public.getStats();
      if (statTotal) statTotal.textContent = String(stats.totalPublicIssues ?? 0);
      if (statResolved) statResolved.textContent = String(stats.resolvedOrClosedCount ?? 0);
      if (statInProgress) statInProgress.textContent = String(stats.activeInProgressCount ?? 0);
      if (statDepts) statDepts.textContent = String(stats.activeDepartments ?? 0);
    } catch (_) {
      [statTotal, statResolved, statInProgress, statDepts].forEach((el) => {
        if (el) el.textContent = "0";
      });
    }

    // 2. Load active categories
    if (categoriesGrid) {
      try {
        const categories = await Api.public.getCategories();
        if (Array.isArray(categories) && categories.length > 0) {
          categoriesGrid.innerHTML = categories
            .map(
              (cat) => `
              <a href="explore-issues.html?categoryId=${encodeURIComponent(cat.id)}" class="category-card">
                <span class="category-icon">${getCategoryIconSvg(cat.categoryName)}</span>
                <h3>${escapeHtml(cat.categoryName)}</h3>
                <p>${escapeHtml(cat.description || `Report issues routed to ${cat.defaultDepartmentName || "the responsible department"}.`)}</p>
              </a>
            `
            )
            .join("");
        }
      } catch (_) {
        // Keep static fallback markup if category fetch fails
      }
    }

    // 3. Load 3 most recent public issues
    if (recentContainer) {
      recentContainer.innerHTML = `<div class="state-box" style="grid-column:1 / -1;"><div class="spinner"></div><p>Loading recent public issues...</p></div>`;
      try {
        const pageData = await Api.public.getIssues({ page: 0, size: 3, sort: "newest" });
        const items = (pageData && pageData.items) || [];
        if (!items.length) {
          recentContainer.innerHTML = `
            <div class="state-box" style="grid-column:1 / -1;">
              <h3>No public issues reported yet</h3>
              <p>Be the first citizen to submit a public neighborhood issue.</p>
            </div>
          `;
        } else {
          recentContainer.innerHTML = items.map((issue) => renderPublicIssueCard(issue, "issue-details.html")).join("");
        }
      } catch (err) {
        recentContainer.innerHTML = `<div style="grid-column:1 / -1;">${renderAlert("danger", err.message || "Unable to load recent public issues.")}</div>`;
      }
    }
  }

  async function initExploreIssuesPage() {
    const grid = document.getElementById("explore-issues-grid");
    if (!grid) return;

    const searchInput = document.getElementById("explore-search");
    const categorySelect = document.getElementById("explore-category");
    const prioritySelect = document.getElementById("explore-priority");
    const statusSelect = document.getElementById("explore-status");
    const sortSelect = document.getElementById("explore-sort");
    const resetBtn = document.getElementById("explore-reset");
    const paginationEl = document.getElementById("explore-pagination");
    const countEl = document.getElementById("explore-result-count");

    let categories = [];
    try {
      categories = await Api.public.getCategories();
      if (categorySelect && Array.isArray(categories)) {
        categories.forEach((cat) => {
          const opt = document.createElement("option");
          opt.value = String(cat.id);
          opt.textContent = cat.categoryName;
          categorySelect.appendChild(opt);
        });
      }
    } catch (_) {
      // Categories filter remains "All Categories"
    }

    const params = new URLSearchParams(window.location.search);
    if (categorySelect) {
      const catIdParam = params.get("categoryId");
      const catNameParam = params.get("category");
      if (catIdParam) {
        categorySelect.value = catIdParam;
      } else if (catNameParam && Array.isArray(categories)) {
        const matched = categories.find(
          (c) => c.categoryName.toLowerCase() === catNameParam.trim().toLowerCase()
        );
        if (matched) categorySelect.value = String(matched.id);
      }
    }

    let currentPage = 1;
    const pageSize = 6;
    let searchTimer = null;

    async function loadIssues() {
      grid.innerHTML = `<div class="state-box" style="grid-column:1 / -1;"><div class="spinner"></div><p>Loading public issues...</p></div>`;
      try {
        const res = await Api.public.getIssues({
          search: (searchInput?.value || "").trim(),
          categoryId: categorySelect?.value || "",
          priority: prioritySelect?.value || "",
          status: statusSelect?.value || "",
          sort: sortSelect?.value || "newest",
          page: currentPage - 1,
          size: pageSize
        });

        const items = res.items || [];
        const total = res.totalElements || 0;

        if (countEl) {
          countEl.textContent = `${total} public issue${total === 1 ? "" : "s"} found`;
        }

        if (!items.length) {
          grid.innerHTML = `
            <div class="state-box" style="grid-column:1 / -1;">
              <div class="state-icon">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/></svg>
              </div>
              <h3>No matching public issues</h3>
              <p>Try adjusting your search keywords or clearing one of the filters.</p>
            </div>
          `;
          renderPagination(paginationEl, { page: 1, pageSize, totalItems: 0, onPageChange: () => {} });
          return;
        }

        grid.innerHTML = items.map((i) => renderPublicIssueCard(i, "issue-details.html")).join("");
        renderPagination(paginationEl, {
          page: currentPage,
          pageSize,
          totalItems: total,
          onPageChange: (next) => {
            currentPage = next;
            loadIssues();
          }
        });
      } catch (err) {
        if (countEl) countEl.textContent = "Unable to load issues";
        grid.innerHTML = `<div style="grid-column:1 / -1;">${renderAlert("danger", err.message || "Failed to load public issues.")}</div>`;
      }
    }

    if (searchInput) {
      searchInput.addEventListener("input", () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => {
          currentPage = 1;
          loadIssues();
        }, 260);
      });
    }

    [categorySelect, prioritySelect, statusSelect, sortSelect].forEach((el) => {
      if (!el) return;
      el.addEventListener("change", () => {
        currentPage = 1;
        loadIssues();
      });
    });

    if (resetBtn) {
      resetBtn.addEventListener("click", () => {
        if (searchInput) searchInput.value = "";
        if (categorySelect) categorySelect.value = "";
        if (prioritySelect) prioritySelect.value = "";
        if (statusSelect) statusSelect.value = "";
        if (sortSelect) sortSelect.value = "newest";
        currentPage = 1;
        loadIssues();
      });
    }

    loadIssues();
  }

  async function initPublicIssueDetailsPage() {
    const container = document.getElementById("public-issue-detail-root");
    if (!container) return;

    const params = new URLSearchParams(window.location.search);
    const id = params.get("id");
    if (!id) {
      container.innerHTML = `<div class="state-box"><h3>No issue selected</h3><p>Choose an issue from the public directory to inspect its details.</p><a href="explore-issues.html" class="btn btn-primary" style="margin-top:0.75rem;">Browse Public Issues</a></div>`;
      return;
    }

    try {
      const issue = await Api.public.getIssueById(id);
      const coords =
        issue.latitude !== null && issue.longitude !== null && issue.latitude !== undefined && issue.longitude !== undefined
          ? `${issue.latitude}, ${issue.longitude}`
          : "Not provided";

      container.innerHTML = `
        <div class="detail-split">
          <div class="card">
            <div class="card-header">
              <div>
                <span class="issue-code">${escapeHtml(issue.complaintNumber)}</span>
                <h2 class="card-title" style="font-size:1.3rem;margin-top:0.2rem;">${escapeHtml(issue.title)}</h2>
              </div>
              <div style="display:flex;gap:0.45rem;flex-wrap:wrap;">
                ${renderPriorityBadge(issue.priority)}
                ${renderStatusBadge(issue.status)}
              </div>
            </div>
            <div class="card-body">
              <div class="alert alert-info">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/></svg>
                <div>
                  <strong>Public Privacy Notice:</strong> Citizen personal details and private contact numbers are strictly hidden on public issue pages.
                </div>
              </div>

              <h3 style="font-size:1rem;margin-bottom:0.5rem;">Issue Description</h3>
              <p>${escapeHtml(issue.description)}</p>

              <div class="detail-meta-grid" style="margin:1.25rem 0;">
                <div class="meta-item">
                  <span class="meta-item-label">Category</span>
                  <span class="meta-item-value">${escapeHtml(issue.categoryName)}</span>
                </div>
                <div class="meta-item">
                  <span class="meta-item-label">Assigned Department</span>
                  <span class="meta-item-value">${escapeHtml(issue.departmentName || "Pending Assignment")}</span>
                </div>
                <div class="meta-item">
                  <span class="meta-item-label">Area / Ward</span>
                  <span class="meta-item-value">${escapeHtml(issue.area)}</span>
                </div>
                <div class="meta-item">
                  <span class="meta-item-label">Location &amp; Landmark</span>
                  <span class="meta-item-value">${escapeHtml(issue.locationAddress)}${issue.landmark ? ` (${escapeHtml(issue.landmark)})` : ""}</span>
                </div>
                <div class="meta-item">
                  <span class="meta-item-label">GPS Coordinates</span>
                  <span class="meta-item-value">${escapeHtml(coords)}</span>
                </div>
                <div class="meta-item">
                  <span class="meta-item-label">Submission Date</span>
                  <span class="meta-item-value">${escapeHtml(formatDateTime(issue.submittedAt))}</span>
                </div>
              </div>

              <h3 style="font-size:1rem;margin-bottom:0.65rem;">Public Attachments</h3>
              ${renderAttachmentsGrid(issue.attachments, "No public image attachments uploaded for this complaint.")}
            </div>
          </div>

          <div class="card">
            <div class="card-header">
              <h3 class="card-title">Status Timeline</h3>
              <span class="badge badge-teal">Live Record</span>
            </div>
            <div class="card-body">
              ${renderTimeline(issue.statusHistory)}
              <div style="margin-top:1.5rem;padding-top:1rem;border-top:1px solid var(--color-border);">
                <p class="form-hint" style="margin-bottom:0.75rem;">Notice a similar issue in your neighborhood?</p>
                <a href="auth/login.html" class="btn btn-primary btn-block">Sign In to Report an Issue</a>
              </div>
            </div>
          </div>
        </div>
      `;
    } catch (err) {
      container.innerHTML = `
        <div class="state-box">
          <h3>${err.status === 404 ? "Public issue not found" : "Unable to load issue"}</h3>
          <p>${escapeHtml(err.message || "This record is unavailable or not marked for public viewing.")}</p>
          <a href="explore-issues.html" class="btn btn-outline" style="margin-top:0.75rem;">Back to Explore Issues</a>
        </div>
      `;
    }
  }

  function initContactPage() {
    const form = document.getElementById("contact-form");
    if (!form || !Validate) return;

    const feedback = document.getElementById("contact-form-feedback");
    const msgInput = form.querySelector("#contact-message");
    const counter = document.getElementById("contact-message-counter");
    if (msgInput && counter) Validate.bindCharCounter(msgInput, counter, 1000);

    form.addEventListener("submit", (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);

      const isValid = Validate.validateFormSchema(form, [
        { selector: "#contact-name", rules: [{ type: "required", message: "Please enter your full name." }, { type: "minLength", value: 2 }] },
        { selector: "#contact-email", rules: [{ type: "required", message: "Please enter your email address." }, { type: "email" }] },
        { selector: "#contact-subject", rules: [{ type: "required", message: "Please enter a subject." }, { type: "minLength", value: 4 }] },
        { selector: "#contact-message", rules: [{ type: "required", message: "Please write your message." }, { type: "minLength", value: 15 }, { type: "maxLength", value: 1000 }] }
      ]);

      if (!isValid) return;

      const name = form.querySelector("#contact-name").value.trim();
      const email = form.querySelector("#contact-email").value.trim();
      const subject = form.querySelector("#contact-subject").value.trim();
      const message = msgInput.value.trim();
      const mailtoHref = `mailto:support@fixora.local?subject=${encodeURIComponent("[Fixora Support] " + subject)}&body=${encodeURIComponent(`From: ${name} (${email})\n\n${message}`)}`;

      if (feedback) {
        feedback.innerHTML = `
          <div class="alert alert-info" role="status">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/></svg>
            <div>
              <strong>Inquiry Ready:</strong> Fixora does not store anonymous contact tickets in the database.
              <a href="${escapeHtml(mailtoHref)}" style="font-weight:700;text-decoration:underline;">Open your email client</a> to send this message directly, or <a href="auth/login.html" style="font-weight:700;text-decoration:underline;">sign in as a Citizen</a> to file a tracked civic complaint.
            </div>
          </div>
        `;
      }
      showToast("Inquiry prepared. Use the email link or sign in to submit a tracked complaint.", "info");
    });
  }

  /* ------------------------------------------------------------------------
     Bootstrap on DOMContentLoaded
     ------------------------------------------------------------------------ */
  document.addEventListener("DOMContentLoaded", () => {
    initPublicNav();

    const page = document.body.getAttribute("data-page");
    if (page === "home") initHomePage();
    if (page === "explore-issues") initExploreIssuesPage();
    if (page === "issue-details") initPublicIssueDetailsPage();
    if (page === "contact") initContactPage();
  });

  global.FixoraUI = {
    STATUS_META,
    PRIORITY_META,
    ROLE_LABELS,
    escapeHtml,
    formatDateTime,
    formatDate,
    formatFileSize,
    getInitials,
    getDashboardUrl,
    renderStatusBadge,
    renderPriorityBadge,
    renderTimeline,
    renderAttachmentsGrid,
    renderAiMetadataBox,
    renderAlert,
    applyApiError,
    showToast,
    openConfirmDialog,
    renderPagination,
    initDashboardShell,
    requireAuthSession,
    openMandatoryPasswordModal,
    updateSidebarNotificationBadges,
    initChangePasswordForm,
    initNotificationsPage
  };
})(window);
