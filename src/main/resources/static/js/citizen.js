/**
 * Fixora – Citizen Portal Integration
 */
(function (global) {
  "use strict";

  const Api = global.FixoraApi;
  const UI = global.FixoraUI;
  const Validate = global.FixoraValidation;

  const ALLOWED_IMAGE_EXTS = new Set(["jpg", "jpeg", "png", "webp"]);
  const ALLOWED_IMAGE_MIMES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
  const MAX_FILES = 5;
  const MAX_FILE_BYTES = 5 * 1024 * 1024;

  async function initCitizenDashboard(user) {
    const welcomeEl = document.getElementById("citizen-welcome-heading");
    if (welcomeEl && user && user.fullName) {
      const firstName = user.fullName.trim().split(/\s+/)[0];
      welcomeEl.textContent = `Welcome back, ${firstName}`;
    }

    const recentBody = document.getElementById("citizen-recent-tbody");
    const notifList = document.getElementById("citizen-dashboard-notifications");
    const statusOverview = document.getElementById("citizen-status-overview");

    try {
      const [dashboard, notifRes] = await Promise.all([
        Api.citizen.getDashboard(),
        Api.notifications.list({ page: 0, size: 4 }).catch(() => ({ items: [], unreadCount: 0 }))
      ]);

      const setKpi = (key, val) => {
        const el = document.querySelector(`[data-kpi="${key}"]`);
        if (el) el.textContent = String(val ?? 0);
      };
      setKpi("total", dashboard.totalComplaints);
      setKpi("open", dashboard.openComplaints);
      setKpi("resolved", dashboard.resolvedComplaints);
      setKpi("closed", dashboard.closedComplaints);
      setKpi("unread", dashboard.unreadNotifications);

      UI.updateSidebarNotificationBadges(dashboard.unreadNotifications);

      const recent = dashboard.recentComplaints || [];
      if (recentBody) {
        if (!recent.length) {
          recentBody.innerHTML = `<tr><td colspan="6"><div class="state-box" style="margin:0.5rem 0;"><h3>No complaints submitted yet</h3><p>Submit your first neighborhood issue to track its resolution here.</p><a href="report-issue.html" class="btn btn-primary btn-sm" style="margin-top:0.5rem;">Report an Issue</a></div></td></tr>`;
        } else {
          recentBody.innerHTML = recent
            .map(
              (c) => `
              <tr>
                <td><span class="issue-code">${UI.escapeHtml(c.complaintNumber)}</span></td>
                <td><strong>${UI.escapeHtml(c.title)}</strong></td>
                <td>${UI.escapeHtml(c.categoryName)}</td>
                <td>${UI.renderStatusBadge(c.status)}</td>
                <td>${UI.escapeHtml(UI.formatDate(c.submittedAt))}</td>
                <td><a href="complaint-details.html?id=${encodeURIComponent(c.id)}" class="btn btn-outline btn-sm">View</a></td>
              </tr>
            `
            )
            .join("");
        }
      }

      if (statusOverview) {
        const total = Math.max(1, Number(dashboard.totalComplaints || 0));
        const otherTerminal = Math.max(
          0,
          Number(dashboard.totalComplaints || 0) -
            Number(dashboard.openComplaints || 0) -
            Number(dashboard.resolvedComplaints || 0) -
            Number(dashboard.closedComplaints || 0)
        );
        const rows = [
          { label: "Open / Active", count: dashboard.openComplaints || 0, cls: "accent" },
          { label: "Resolved (Awaiting Confirmation)", count: dashboard.resolvedComplaints || 0, cls: "success" },
          { label: "Closed", count: dashboard.closedComplaints || 0, cls: "navy" },
          { label: "Rejected", count: otherTerminal, cls: "danger" }
        ];
        statusOverview.innerHTML = rows
          .map(
            (row) => `
            <div class="bar-chart-row">
              <div class="bar-chart-header">
                <span>${row.label}</span>
                <span>${row.count}</span>
              </div>
              <div class="bar-track">
                <div class="bar-fill ${row.cls}" style="width:${Math.round((row.count / total) * 100)}%"></div>
              </div>
            </div>
          `
          )
          .join("");
      }

      if (notifList) {
        const items = notifRes.items || [];
        if (!items.length) {
          notifList.innerHTML = `<div class="state-box" style="border:none;"><p style="margin:0;">No notifications yet. You will be notified when your complaints are reviewed or updated.</p></div>`;
        } else {
          notifList.innerHTML = items
            .map(
              (n) => `
              <div class="notification-item ${n.read ? "" : "unread"}">
                <div class="notification-item-main">
                  <span class="notification-unread-dot" aria-hidden="true"></span>
                  <div>
                    <div class="notification-title">${UI.escapeHtml(n.title)}</div>
                    <p class="notification-msg">${UI.escapeHtml(n.message)}</p>
                    <span class="notification-time">${UI.escapeHtml(UI.formatDateTime(n.createdAt))}</span>
                  </div>
                </div>
              </div>
            `
            )
            .join("");
        }
      }
    } catch (err) {
      const content = document.querySelector(".dashboard-content");
      if (content) content.insertAdjacentHTML("afterbegin", UI.renderAlert("danger", err.message || "Failed to load dashboard."));
    }
  }

  async function initReportIssuePage() {
    const form = document.getElementById("report-issue-form");
    if (!form) return;

    const categorySelect = document.getElementById("issue-category");
    const prioritySelect = document.getElementById("issue-priority");
    const titleInput = document.getElementById("issue-title");
    const descInput = document.getElementById("issue-description");
    const feedback = document.getElementById("report-form-feedback");
    const submitBtn = document.getElementById("submit-complaint-btn");

    // Populate active categories from backend
    try {
      const categories = await Api.public.getCategories();
      if (Array.isArray(categories)) {
        categories.forEach((cat) => {
          const opt = document.createElement("option");
          opt.value = String(cat.id);
          opt.textContent = cat.categoryName;
          categorySelect.appendChild(opt);
        });
      }
    } catch (err) {
      if (feedback) {
        feedback.innerHTML = UI.renderAlert("danger", err.message || "Unable to load issue categories.");
      }
    }

    Validate.bindCharCounter(titleInput, document.getElementById("issue-title-counter"), 150);
    Validate.bindCharCounter(descInput, document.getElementById("issue-desc-counter"), 4000);

    // Geolocation helper
    const geoBtn = document.getElementById("use-current-coords-btn");
    if (geoBtn) {
      geoBtn.addEventListener("click", () => {
        if (!navigator.geolocation) {
          UI.showToast("Geolocation is not supported by your browser. Enter coordinates manually if needed.", "warning");
          return;
        }
        geoBtn.disabled = true;
        geoBtn.textContent = "Locating...";
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            document.getElementById("issue-lat").value = pos.coords.latitude.toFixed(6);
            document.getElementById("issue-lng").value = pos.coords.longitude.toFixed(6);
            geoBtn.disabled = false;
            geoBtn.textContent = "Detect My Current Location";
            UI.showToast("Current coordinates populated.", "success");
          },
          () => {
            geoBtn.disabled = false;
            geoBtn.textContent = "Detect My Current Location";
            UI.showToast("Could not retrieve GPS coordinates. You may enter them manually.", "warning");
          },
          { timeout: 8000 }
        );
      });
    }

    // AI / Rule-Based Triage Assistant
    const analyzeBtn = document.getElementById("analyze-ai-btn");
    const applyAiBtn = document.getElementById("apply-ai-btn");
    const aiSourceBadge = document.getElementById("ai-source-badge");
    const aiCatEl = document.getElementById("ai-suggested-category");
    const aiPrioEl = document.getElementById("ai-suggested-priority");
    const aiConfEl = document.getElementById("ai-confidence");
    const aiExplEl = document.getElementById("ai-explanation");
    let lastAiResult = null;

    function resetAiBox() {
      lastAiResult = null;
      if (aiSourceBadge) aiSourceBadge.textContent = "Ready";
      if (aiCatEl) aiCatEl.textContent = "—";
      if (aiPrioEl) aiPrioEl.textContent = "—";
      if (aiConfEl) aiConfEl.textContent = "—";
      if (aiExplEl) {
        aiExplEl.textContent =
          "Enter a title and description, then click Analyze to get a category and priority suggestion.";
      }
      if (applyAiBtn) applyAiBtn.disabled = true;
    }

    if (analyzeBtn) {
      analyzeBtn.addEventListener("click", async () => {
        const title = (titleInput?.value || "").trim();
        const description = (descInput?.value || "").trim();

        if (title.length < 5 || description.length < 10) {
          UI.showToast("Enter a title (5+ chars) and description (10+ chars) before analyzing.", "warning");
          return;
        }

        analyzeBtn.disabled = true;
        analyzeBtn.textContent = "Analyzing...";
        try {
          const res = await Api.ai.analyze({ title, description });
          lastAiResult = res;
          if (aiSourceBadge) {
            aiSourceBadge.textContent = res.analysisSource === "GEMINI" ? "Gemini AI" : "Rule-Based Fallback";
          }
          if (aiCatEl) aiCatEl.textContent = res.suggestedCategoryName || "—";
          if (aiPrioEl) {
            aiPrioEl.innerHTML = res.suggestedPriority ? UI.renderPriorityBadge(res.suggestedPriority) : "—";
          }
          if (aiConfEl) {
            const conf =
              res.confidence !== null && res.confidence !== undefined
                ? `${Math.round(Number(res.confidence) * 100)}%`
                : "Rule heuristic";
            aiConfEl.textContent = `${conf} (${res.analysisSource || "RULE_BASED"})`;
          }
          if (aiExplEl) aiExplEl.textContent = res.explanation || "";
          if (applyAiBtn) applyAiBtn.disabled = false;
        } catch (err) {
          UI.applyApiError(err);
        } finally {
          analyzeBtn.disabled = false;
          analyzeBtn.textContent = "Analyze Description";
        }
      });
    }

    if (applyAiBtn) {
      applyAiBtn.addEventListener("click", () => {
        if (!lastAiResult) return;
        if (lastAiResult.suggestedCategoryId && categorySelect) {
          categorySelect.value = String(lastAiResult.suggestedCategoryId);
        }
        if (lastAiResult.suggestedPriority && prioritySelect) {
          prioritySelect.value = lastAiResult.suggestedPriority;
        }
        UI.showToast("Suggested category and priority applied.", "success");
      });
    }

    // Image Upload Preview, Validation & Removal (Max 5 images, 5 MB each; JPG/JPEG/PNG/WEBP)
    const fileInput = document.getElementById("issue-images");
    const dropzone = document.getElementById("issue-dropzone");
    const previewGrid = document.getElementById("issue-image-previews");
    let selectedFiles = [];

    function renderImagePreviews() {
      if (!previewGrid) return;
      if (!selectedFiles.length) {
        previewGrid.innerHTML = "";
        return;
      }
      previewGrid.innerHTML = "";
      selectedFiles.forEach((fileObj, index) => {
        const item = document.createElement("div");
        item.className = "upload-preview-item";
        item.innerHTML = `
          <img src="${fileObj.url}" alt="Uploaded preview ${index + 1}: ${UI.escapeHtml(fileObj.file.name)}">
          <button type="button" class="upload-remove-btn" aria-label="Remove image ${UI.escapeHtml(fileObj.file.name)}">&times;</button>
        `;
        item.querySelector(".upload-remove-btn").addEventListener("click", () => {
          URL.revokeObjectURL(fileObj.url);
          selectedFiles.splice(index, 1);
          renderImagePreviews();
        });
        previewGrid.appendChild(item);
      });
    }

    function addFiles(fileList) {
      const incoming = Array.from(fileList || []);
      for (const file of incoming) {
        const ext = (file.name.split(".").pop() || "").toLowerCase();
        if (!ALLOWED_IMAGE_EXTS.has(ext) || !ALLOWED_IMAGE_MIMES.has(file.type.toLowerCase())) {
          UI.showToast(`Skipped "${file.name}": only JPG, JPEG, PNG, and WEBP images are supported.`, "warning");
          continue;
        }
        if (file.size > MAX_FILE_BYTES) {
          UI.showToast(`Skipped "${file.name}": file exceeds 5 MB limit.`, "warning");
          continue;
        }
        if (selectedFiles.length >= MAX_FILES) {
          UI.showToast(`Maximum of ${MAX_FILES} images allowed per complaint.`, "warning");
          break;
        }
        selectedFiles.push({ file, url: URL.createObjectURL(file) });
      }
      renderImagePreviews();
    }

    if (dropzone && fileInput) {
      dropzone.addEventListener("click", () => fileInput.click());
      dropzone.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          fileInput.click();
        }
      });
      dropzone.addEventListener("dragover", (e) => {
        e.preventDefault();
        dropzone.classList.add("dragover");
      });
      dropzone.addEventListener("dragleave", () => dropzone.classList.remove("dragover"));
      dropzone.addEventListener("drop", (e) => {
        e.preventDefault();
        dropzone.classList.remove("dragover");
        addFiles(e.dataTransfer.files);
      });
      fileInput.addEventListener("change", () => {
        addFiles(fileInput.files);
        fileInput.value = "";
      });
    }

    form.addEventListener("reset", () => {
      selectedFiles.forEach((f) => URL.revokeObjectURL(f.url));
      selectedFiles = [];
      renderImagePreviews();
      Validate.clearFormErrors(form);
      resetAiBox();
      setTimeout(() => {
        const titleCounter = document.getElementById("issue-title-counter");
        const descCounter = document.getElementById("issue-desc-counter");
        if (titleCounter) titleCounter.textContent = "0 / 150";
        if (descCounter) descCounter.textContent = "0 / 4000";
      }, 0);
    });

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#issue-title", rules: [{ type: "required", message: "Complaint title is required." }, { type: "minLength", value: 6 }, { type: "maxLength", value: 150 }] },
        { selector: "#issue-category", rules: [{ type: "required", message: "Select an issue category." }] },
        { selector: "#issue-description", rules: [{ type: "required", message: "Please provide a detailed description." }, { type: "minLength", value: 20 }, { type: "maxLength", value: 4000 }] },
        { selector: "#issue-address", rules: [{ type: "required", message: "Location address is required." }, { type: "minLength", value: 5 }, { type: "maxLength", value: 255 }] },
        { selector: "#issue-area", rules: [{ type: "required", message: "Area or ward name is required." }, { type: "minLength", value: 2 }, { type: "maxLength", value: 120 }] },
        { selector: "#issue-landmark", rules: [{ type: "maxLength", value: 160 }] },
        { selector: "#issue-lat", rules: [{ type: "coordinate", min: -90, max: 90, message: "Latitude must be between -90 and 90." }] },
        { selector: "#issue-lng", rules: [{ type: "coordinate", min: -180, max: 180, message: "Longitude must be between -180 and 180." }] }
      ]);

      if (!valid) {
        if (feedback) feedback.innerHTML = UI.renderAlert("danger", "Please review the highlighted fields before submitting.");
        return;
      }

      const formData = new FormData();
      formData.append("title", titleInput.value.trim());
      formData.append("description", descInput.value.trim());
      formData.append("categoryId", categorySelect.value);
      if (prioritySelect && prioritySelect.value) {
        formData.append("priority", prioritySelect.value);
      }
      formData.append("locationAddress", document.getElementById("issue-address").value.trim());
      formData.append("area", document.getElementById("issue-area").value.trim());

      const landmark = document.getElementById("issue-landmark").value.trim();
      const lat = document.getElementById("issue-lat").value.trim();
      const lng = document.getElementById("issue-lng").value.trim();
      if (landmark) formData.append("landmark", landmark);
      if (lat) formData.append("latitude", lat);
      if (lng) formData.append("longitude", lng);

      const isPublic = document.getElementById("issue-is-public")?.checked ?? true;
      formData.append("isPublic", String(isPublic));

      selectedFiles.forEach((f) => {
        formData.append("images", f.file);
      });

      if (submitBtn) {
        submitBtn.disabled = true;
        submitBtn.textContent = selectedFiles.length ? "Uploading & Submitting..." : "Submitting Complaint...";
      }

      try {
        const created = await Api.citizen.createComplaint(formData);
        if (feedback) {
          feedback.innerHTML = `
            <div class="alert alert-success" role="status">
              <div>
                <strong>Complaint Submitted: ${UI.escapeHtml(created.complaintNumber)}</strong>
                <div>Assigned Priority: <strong>${UI.escapeHtml(created.priority)}</strong> &middot; Triage Source: <strong>${UI.escapeHtml(created.aiAnalysisSource || "RULE_BASED")}</strong></div>
                <div style="margin-top:0.5rem;">
                  <a href="complaint-details.html?id=${encodeURIComponent(created.id)}" class="btn btn-primary btn-sm">Track Complaint Details</a>
                </div>
              </div>
            </div>
          `;
        }
        UI.showToast(`Complaint ${created.complaintNumber} submitted successfully!`, "success");
        form.reset();
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: {
            title: "#issue-title",
            categoryId: "#issue-category",
            priority: "#issue-priority",
            description: "#issue-description",
            locationAddress: "#issue-address",
            area: "#issue-area",
            landmark: "#issue-landmark",
            latitude: "#issue-lat",
            longitude: "#issue-lng"
          }
        });
      } finally {
        if (submitBtn) {
          submitBtn.disabled = false;
          submitBtn.textContent = "Submit Complaint";
        }
      }
    });
  }

  async function initMyComplaintsPage() {
    const tbody = document.getElementById("citizen-complaints-tbody");
    if (!tbody) return;

    const searchInput = document.getElementById("citizen-search");
    const catSelect = document.getElementById("citizen-filter-category");
    const prioSelect = document.getElementById("citizen-filter-priority");
    const statusSelect = document.getElementById("citizen-filter-status");
    const sortSelect = document.getElementById("citizen-sort");
    const paginationEl = document.getElementById("citizen-pagination");

    try {
      const categories = await Api.public.getCategories();
      if (catSelect && Array.isArray(categories)) {
        categories.forEach((c) => {
          const opt = document.createElement("option");
          opt.value = String(c.id);
          opt.textContent = c.categoryName;
          catSelect.appendChild(opt);
        });
      }
    } catch (_) {
      // Categories filter remains All Categories
    }

    let page = 1;
    const pageSize = 10;
    let searchTimer = null;

    async function render() {
      tbody.innerHTML = `<tr><td colspan="8"><div class="state-box" style="margin:0.5rem 0;border:none;"><div class="spinner"></div><p>Loading your complaints...</p></div></td></tr>`;
      try {
        const res = await Api.citizen.getComplaints({
          search: (searchInput?.value || "").trim(),
          categoryId: catSelect?.value || "",
          priority: prioSelect?.value || "",
          status: statusSelect?.value || "",
          sort: sortSelect?.value || "newest",
          page: page - 1,
          size: pageSize
        });

        const items = res.items || [];
        if (!items.length) {
          tbody.innerHTML = `<tr><td colspan="8"><div class="state-box" style="margin:0.5rem 0;"><h3>No complaints match your filters</h3><p>Submit a new report or clear your search/filter criteria.</p></div></td></tr>`;
          UI.renderPagination(paginationEl, { page: 1, pageSize, totalItems: 0, onPageChange: () => {} });
          return;
        }

        tbody.innerHTML = items
          .map(
            (i) => `
            <tr>
              <td><span class="issue-code">${UI.escapeHtml(i.complaintNumber)}</span></td>
              <td><strong>${UI.escapeHtml(i.title)}</strong></td>
              <td>${UI.escapeHtml(i.categoryName)}</td>
              <td>${UI.escapeHtml(i.departmentName || "Pending")}</td>
              <td>${UI.renderPriorityBadge(i.priority)}</td>
              <td>${UI.renderStatusBadge(i.status)}</td>
              <td>${UI.escapeHtml(UI.formatDate(i.submittedAt))}</td>
              <td><a href="complaint-details.html?id=${encodeURIComponent(i.id)}" class="btn btn-outline btn-sm">View Details</a></td>
            </tr>
          `
          )
          .join("");

        UI.renderPagination(paginationEl, {
          page,
          pageSize,
          totalItems: res.totalElements || items.length,
          onPageChange: (next) => {
            page = next;
            render();
          }
        });
      } catch (err) {
        tbody.innerHTML = `<tr><td colspan="8">${UI.renderAlert("danger", err.message || "Unable to load complaints.")}</td></tr>`;
      }
    }

    if (searchInput) {
      searchInput.addEventListener("input", () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => {
          page = 1;
          render();
        }, 260);
      });
    }

    [catSelect, prioSelect, statusSelect, sortSelect].forEach((el) => {
      if (!el) return;
      el.addEventListener("change", () => {
        page = 1;
        render();
      });
    });

    render();
  }

  async function initCitizenDetailsPage() {
    const root = document.getElementById("citizen-detail-root");
    if (!root) return;

    const params = new URLSearchParams(window.location.search);
    const id = params.get("id");
    if (!id) {
      root.innerHTML = `<div class="state-box"><h3>No complaint selected</h3><p>Select a complaint from My Complaints to view its details.</p><a href="my-complaints.html" class="btn btn-primary" style="margin-top:0.75rem;">Go to My Complaints</a></div>`;
      return;
    }

    async function loadDetails() {
      root.innerHTML = `<div class="state-box"><div class="spinner"></div><p>Loading complaint details...</p></div>`;
      try {
        const issue = await Api.citizen.getComplaintById(id);
        const coords =
          issue.latitude !== null && issue.longitude !== null && issue.latitude !== undefined && issue.longitude !== undefined
            ? `${issue.latitude}, ${issue.longitude}`
            : "Not provided";
        const isResolved = issue.status === "RESOLVED";
        const canFeedback = (issue.status === "RESOLVED" || issue.status === "CLOSED") && !issue.feedback;

        let feedbackSectionHtml = "";
        if (issue.feedback) {
          feedbackSectionHtml = `
            <div style="padding-top:1rem;border-top:1px solid var(--color-border);">
              <h3 style="font-size:0.98rem;margin-bottom:0.65rem;">Your Submitted Resolution Feedback</h3>
              <div class="alert alert-success" style="margin-bottom:0;">
                <div>
                  <strong>Rating: ${UI.escapeHtml(issue.feedback.rating)} / 5</strong>
                  ${issue.feedback.comments ? `<p style="margin:0.35rem 0 0;">${UI.escapeHtml(issue.feedback.comments)}</p>` : ""}
                  <div class="form-hint" style="margin-top:0.3rem;">Submitted on ${UI.escapeHtml(UI.formatDateTime(issue.feedback.createdAt))}</div>
                </div>
              </div>
            </div>
          `;
        } else if (canFeedback) {
          feedbackSectionHtml = `
            <form id="citizen-feedback-form" class="form-grid" style="padding-top:1rem;border-top:1px solid var(--color-border);" novalidate>
              <h3 style="font-size:0.98rem;margin:0;">Citizen Resolution Feedback</h3>
              <div id="citizen-feedback-alert"></div>
              <div class="form-group">
                <label class="form-label" for="feedback-rating">Satisfaction Rating <span class="required-star">*</span></label>
                <select id="feedback-rating" class="form-select" required>
                  <option value="">Select rating...</option>
                  <option value="5">5 – Excellent &amp; Prompt</option>
                  <option value="4">4 – Good</option>
                  <option value="3">3 – Satisfactory</option>
                  <option value="2">2 – Needs Improvement</option>
                  <option value="1">1 – Unresolved / Poor</option>
                </select>
                <span class="form-error"></span>
              </div>
              <div class="form-group">
                <label class="form-label" for="feedback-comment">Comments (Optional)</label>
                <textarea id="feedback-comment" class="form-textarea" maxlength="1000" placeholder="Share feedback on work quality..."></textarea>
                <span class="form-error"></span>
              </div>
              <div>
                <button type="submit" id="submit-feedback-btn" class="btn btn-primary">Submit Feedback</button>
              </div>
            </form>
          `;
        } else {
          feedbackSectionHtml = `
            <div style="padding-top:1rem;border-top:1px solid var(--color-border);">
              <div class="alert alert-info" style="margin-bottom:0;">
                <div>Resolution feedback becomes available once the complaint is marked <strong>Resolved</strong> or <strong>Closed</strong>.</div>
              </div>
            </div>
          `;
        }

        let resolutionActionsHtml = "";
        if (isResolved) {
          resolutionActionsHtml = `
            <div style="margin-top:1.25rem;padding:1rem;background:var(--color-surface-subtle);border:1px solid var(--color-border);border-radius:var(--radius-md);display:grid;gap:0.85rem;">
              <h3 style="font-size:0.96rem;margin:0;">Confirm Resolution or Reopen</h3>
              <p class="form-hint" style="margin:0;">
                ${
                  issue.reopenEligible
                    ? "Confirm the repair to close this complaint, or reopen it within 7 days of resolution if the problem persists."
                    : "The 7-day reopen window has elapsed. You can confirm resolution to close this complaint."
                }
              </p>
              <div id="citizen-action-alert"></div>
              <div style="display:flex;flex-wrap:wrap;gap:0.65rem;">
                <button type="button" id="close-issue-btn" class="btn btn-primary btn-sm">Confirm &amp; Close Complaint</button>
                ${
                  issue.reopenEligible
                    ? `<button type="button" id="toggle-reopen-box-btn" class="btn btn-outline btn-sm">Reopen Complaint</button>`
                    : ""
                }
              </div>
              ${
                issue.reopenEligible
                  ? `<form id="citizen-reopen-form" class="form-grid" style="display:none;padding-top:0.5rem;border-top:1px solid var(--color-border);" novalidate>
                      <div class="form-group">
                        <label class="form-label" for="reopen-remarks">Reason for Reopening <span class="required-star">*</span></label>
                        <textarea id="reopen-remarks" class="form-textarea" maxlength="500" placeholder="Explain why the issue needs further attention (at least 5 characters)..." required></textarea>
                        <span class="form-error"></span>
                      </div>
                      <div style="display:flex;gap:0.5rem;">
                        <button type="submit" id="submit-reopen-btn" class="btn btn-danger btn-sm">Submit Reopen Request</button>
                        <button type="button" id="cancel-reopen-btn" class="btn btn-outline btn-sm">Cancel</button>
                      </div>
                    </form>`
                  : ""
              }
            </div>
          `;
        }

        root.innerHTML = `
          <div class="detail-split">
            <div class="card">
              <div class="card-header">
                <div>
                  <span class="issue-code">${UI.escapeHtml(issue.complaintNumber)}</span>
                  <h2 class="card-title" style="font-size:1.28rem;margin-top:0.2rem;">${UI.escapeHtml(issue.title)}</h2>
                </div>
                <div style="display:flex;gap:0.45rem;flex-wrap:wrap;">
                  ${UI.renderPriorityBadge(issue.priority)}
                  ${UI.renderStatusBadge(issue.status)}
                </div>
              </div>
              <div class="card-body">
                ${UI.renderAiMetadataBox(issue)}

                <h3 style="font-size:0.98rem;">Description</h3>
                <p>${UI.escapeHtml(issue.description)}</p>

                <div class="detail-meta-grid" style="margin:1.25rem 0;">
                  <div class="meta-item"><span class="meta-item-label">Category</span><span class="meta-item-value">${UI.escapeHtml(issue.categoryName)}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Assigned Department</span><span class="meta-item-value">${UI.escapeHtml(issue.departmentName || "Pending Assignment")}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Assigned Officer</span><span class="meta-item-value">${UI.escapeHtml(issue.assignedOfficerName || "Not Assigned Yet")}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Visibility &amp; Submitted</span><span class="meta-item-value">${issue.isPublic ? "Public" : "Private"} &middot; ${UI.escapeHtml(UI.formatDateTime(issue.submittedAt))}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Address &amp; Landmark</span><span class="meta-item-value">${UI.escapeHtml(issue.locationAddress)}${issue.landmark ? ` (${UI.escapeHtml(issue.landmark)})` : ""}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Area &amp; Coordinates</span><span class="meta-item-value">${UI.escapeHtml(issue.area)} &middot; ${UI.escapeHtml(coords)}</span></div>
                </div>

                <h3 style="font-size:0.98rem;margin-bottom:0.65rem;">Attachments &amp; Field Evidence</h3>
                <div style="margin-bottom:1.5rem;">
                  ${UI.renderAttachmentsGrid(issue.attachments, "No images attached to this complaint.")}
                </div>

                ${resolutionActionsHtml}
                <div style="margin-top:1.25rem;">${feedbackSectionHtml}</div>
              </div>
            </div>

            <div class="card">
              <div class="card-header">
                <h3 class="card-title">Status History Timeline</h3>
              </div>
              <div class="card-body">
                ${UI.renderTimeline(issue.statusHistory)}
              </div>
            </div>
          </div>
        `;

        const fbForm = document.getElementById("citizen-feedback-form");
        if (fbForm) {
          fbForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            Validate.clearFormErrors(fbForm);
            const fbAlert = document.getElementById("citizen-feedback-alert");
            if (fbAlert) fbAlert.innerHTML = "";

            const valid = Validate.validateFormSchema(fbForm, [
              { selector: "#feedback-rating", rules: [{ type: "required", message: "Please select a satisfaction rating." }] },
              { selector: "#feedback-comment", rules: [{ type: "maxLength", value: 1000 }] }
            ]);
            if (!valid) return;

            const btn = document.getElementById("submit-feedback-btn");
            btn.disabled = true;
            btn.textContent = "Submitting...";
            try {
              await Api.citizen.submitFeedback(issue.id, {
                rating: Number(document.getElementById("feedback-rating").value),
                comments: document.getElementById("feedback-comment").value.trim() || null
              });
              UI.showToast("Thank you! Your feedback has been recorded.", "success");
              await loadDetails();
            } catch (err) {
              btn.disabled = false;
              btn.textContent = "Submit Feedback";
              UI.applyApiError(err, { form: fbForm, feedbackEl: fbAlert });
            }
          });
        }

        const closeBtn = document.getElementById("close-issue-btn");
        if (closeBtn) {
          closeBtn.addEventListener("click", () => {
            UI.openConfirmDialog({
              title: `Confirm & Close ${issue.complaintNumber}?`,
              message: "Closing confirms the issue has been resolved satisfactorily. Closed complaints cannot be reopened.",
              confirmLabel: "Confirm & Close",
              confirmVariant: "btn-primary",
              onConfirm: async () => {
                try {
                  await Api.citizen.closeComplaint(issue.id, { remarks: "Resolution confirmed and closed by citizen." });
                  UI.showToast(`Complaint ${issue.complaintNumber} closed.`, "success");
                  await loadDetails();
                } catch (err) {
                  UI.applyApiError(err, { feedbackEl: document.getElementById("citizen-action-alert") });
                }
              }
            });
          });
        }

        const toggleReopenBtn = document.getElementById("toggle-reopen-box-btn");
        const reopenForm = document.getElementById("citizen-reopen-form");
        const cancelReopenBtn = document.getElementById("cancel-reopen-btn");
        if (toggleReopenBtn && reopenForm) {
          toggleReopenBtn.addEventListener("click", () => {
            reopenForm.style.display = reopenForm.style.display === "none" ? "grid" : "none";
          });
        }
        if (cancelReopenBtn && reopenForm) {
          cancelReopenBtn.addEventListener("click", () => {
            reopenForm.style.display = "none";
          });
        }
        if (reopenForm) {
          reopenForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            Validate.clearFormErrors(reopenForm);
            const actionAlert = document.getElementById("citizen-action-alert");
            if (actionAlert) actionAlert.innerHTML = "";

            const valid = Validate.validateFormSchema(reopenForm, [
              { selector: "#reopen-remarks", rules: [{ type: "required", message: "Please explain why you are reopening this complaint." }, { type: "minLength", value: 5 }, { type: "maxLength", value: 500 }] }
            ]);
            if (!valid) return;

            const btn = document.getElementById("submit-reopen-btn");
            btn.disabled = true;
            btn.textContent = "Reopening...";
            try {
              await Api.citizen.reopenComplaint(issue.id, {
                remarks: document.getElementById("reopen-remarks").value.trim()
              });
              UI.showToast(`Complaint ${issue.complaintNumber} reopened for review.`, "success");
              await loadDetails();
            } catch (err) {
              btn.disabled = false;
              btn.textContent = "Submit Reopen Request";
              UI.applyApiError(err, {
                form: reopenForm,
                feedbackEl: actionAlert,
                fieldMap: { remarks: "#reopen-remarks" }
              });
            }
          });
        }
      } catch (err) {
        root.innerHTML = `
          <div class="state-box">
            <h3>${err.status === 403 ? "Access Denied" : err.status === 404 ? "Complaint Not Found" : "Error Loading Complaint"}</h3>
            <p>${UI.escapeHtml(err.message || "Unable to load this complaint.")}</p>
            <a href="my-complaints.html" class="btn btn-outline" style="margin-top:0.75rem;">Back to My Complaints</a>
          </div>
        `;
      }
    }

    loadDetails();
  }

  async function initCitizenProfilePage() {
    const form = document.getElementById("citizen-profile-form");
    if (!form) return;

    const feedback = document.getElementById("citizen-profile-feedback");
    const nameInput = document.getElementById("profile-name");
    const emailInput = document.getElementById("profile-email");
    const phoneInput = document.getElementById("profile-phone");
    const roleInput = document.getElementById("profile-role");
    const submitBtn = document.getElementById("citizen-profile-submit");

    try {
      const profile = await Api.citizen.getProfile();
      nameInput.value = profile.fullName || "";
      emailInput.value = profile.email || "";
      phoneInput.value = profile.phone || "";
      if (roleInput) {
        roleInput.value = `Citizen (Joined ${UI.formatDate(profile.createdAt)})`;
      }
    } catch (err) {
      if (feedback) feedback.innerHTML = UI.renderAlert("danger", err.message || "Failed to load profile.");
    }

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#profile-name", rules: [{ type: "required" }, { type: "minLength", value: 3 }, { type: "maxLength", value: 120 }] },
        { selector: "#profile-phone", rules: [{ type: "required", message: "Phone number is required." }, { type: "phone", message: "Enter a valid phone number (7–20 characters)." }] }
      ]);
      if (!valid) return;

      if (submitBtn) {
        submitBtn.disabled = true;
        submitBtn.textContent = "Saving...";
      }

      try {
        const updated = await Api.citizen.updateProfile({
          fullName: nameInput.value.trim(),
          phone: phoneInput.value.trim()
        });
        document.querySelectorAll(".user-name").forEach((el) => (el.textContent = updated.fullName));
        document.querySelectorAll(".user-avatar").forEach((el) => (el.textContent = UI.getInitials(updated.fullName)));
        if (feedback) feedback.innerHTML = UI.renderAlert("success", "Profile updated successfully.");
        UI.showToast("Profile updated successfully.", "success");
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: { fullName: "#profile-name", phone: "#profile-phone" }
        });
      } finally {
        if (submitBtn) {
          submitBtn.disabled = false;
          submitBtn.textContent = "Save Profile Changes";
        }
      }
    });

    UI.initChangePasswordForm("citizen-password-form", "citizen-password-feedback");
  }

  document.addEventListener("DOMContentLoaded", async () => {
    UI.initDashboardShell("../auth/login.html");
    const user = await UI.requireAuthSession("CITIZEN", "../auth/login.html");
    if (!user) return;

    const page = document.body.getAttribute("data-page");
    if (page === "citizen-dashboard") initCitizenDashboard(user);
    if (page === "citizen-report") initReportIssuePage();
    if (page === "citizen-complaints") initMyComplaintsPage();
    if (page === "citizen-details") initCitizenDetailsPage();
    if (page === "citizen-notifications") {
      UI.initNotificationsPage({
        listId: "citizen-notifications-list",
        markAllBtnId: "mark-all-read-btn",
        paginationId: "citizen-notifications-pagination"
      });
    }
    if (page === "citizen-profile") initCitizenProfilePage();
  });
})(window);
