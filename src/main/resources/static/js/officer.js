/**
 * Fixora – Department Officer Portal Integration
 *
 * Scoped strictly to complaints assigned to the signed-in officer.
 * Enforces backend status transition rules (ASSIGNED -> IN_PROGRESS -> RESOLVED)
 * and attachment limits (JPG, JPEG, PNG, WEBP; max 5 MB; max 5 files per complaint).
 */
(function (global) {
  "use strict";

  const Api = global.FixoraApi;
  const UI = global.FixoraUI;
  const Validate = global.FixoraValidation;

  const ALLOWED_IMAGE_EXTS = new Set(["jpg", "jpeg", "png", "webp"]);
  const ALLOWED_IMAGE_MIMES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
  const MAX_FILES_PER_COMPLAINT = 5;
  const MAX_FILE_BYTES = 5 * 1024 * 1024;

  async function initOfficerDashboard() {
    const tbody = document.getElementById("officer-recent-tbody");
    try {
      const dashboard = await Api.officer.getDashboard();

      const setKpi = (key, val) => {
        const el = document.querySelector(`[data-kpi="${key}"]`);
        if (el) el.textContent = String(val ?? 0);
      };
      setKpi("totalAssigned", dashboard.totalAssigned);
      setKpi("pendingAcceptance", dashboard.pendingAcceptanceCount);
      setKpi("inProgress", dashboard.inProgressCount);
      setKpi("resolved", dashboard.resolvedCount);

      UI.updateSidebarNotificationBadges(dashboard.unreadNotifications);

      if (tbody) {
        const items = dashboard.recentAssignedComplaints || [];
        if (!items.length) {
          tbody.innerHTML = `<tr><td colspan="7"><div class="state-box" style="margin:0.5rem 0;"><h3>No assigned complaints yet</h3><p>When an administrator assigns a complaint to you, it will appear here.</p></div></td></tr>`;
          return;
        }
        tbody.innerHTML = items
          .map(
            (i) => `
            <tr>
              <td><span class="issue-code">${UI.escapeHtml(i.complaintNumber)}</span></td>
              <td><strong>${UI.escapeHtml(i.title)}</strong></td>
              <td>${UI.escapeHtml(i.categoryName)}</td>
              <td>${UI.renderPriorityBadge(i.priority)}</td>
              <td>${UI.escapeHtml(UI.formatDate(i.submittedAt))}</td>
              <td>${UI.renderStatusBadge(i.status)}</td>
              <td><a href="complaint-details.html?id=${encodeURIComponent(i.id)}" class="btn btn-primary btn-sm">Open Task</a></td>
            </tr>
          `
          )
          .join("");
      }
    } catch (err) {
      const content = document.querySelector(".dashboard-content");
      if (content) content.insertAdjacentHTML("afterbegin", UI.renderAlert("danger", err.message || "Failed to load officer dashboard."));
    }
  }

  async function initOfficerAssignedPage() {
    const tbody = document.getElementById("officer-assigned-tbody");
    if (!tbody) return;

    const searchInput = document.getElementById("officer-search");
    const prioSelect = document.getElementById("officer-filter-priority");
    const statusSelect = document.getElementById("officer-filter-status");
    const sortSelect = document.getElementById("officer-sort");
    const paginationEl = document.getElementById("officer-pagination");

    let page = 1;
    const pageSize = 10;
    let searchTimer = null;

    async function render() {
      tbody.innerHTML = `<tr><td colspan="7"><div class="state-box" style="margin:0.5rem 0;border:none;"><div class="spinner"></div><p>Loading assigned complaints...</p></div></td></tr>`;
      try {
        const res = await Api.officer.getComplaints({
          search: (searchInput?.value || "").trim(),
          priority: prioSelect?.value || "",
          status: statusSelect?.value || "",
          sort: sortSelect?.value || "newest",
          page: page - 1,
          size: pageSize
        });

        const items = res.items || [];
        if (!items.length) {
          tbody.innerHTML = `<tr><td colspan="7"><div class="state-box" style="margin:0.5rem 0;"><h3>No assigned complaints match your filters</h3><p>Adjust search or filter selections.</p></div></td></tr>`;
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
              <td>${UI.renderPriorityBadge(i.priority)}</td>
              <td>${UI.escapeHtml(UI.formatDate(i.submittedAt))}</td>
              <td>${UI.renderStatusBadge(i.status)}</td>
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
        tbody.innerHTML = `<tr><td colspan="7">${UI.renderAlert("danger", err.message || "Unable to load assigned complaints.")}</td></tr>`;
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

    [prioSelect, statusSelect, sortSelect].forEach((el) => {
      if (!el) return;
      el.addEventListener("change", () => {
        page = 1;
        render();
      });
    });

    render();
  }

  async function initOfficerComplaintDetails() {
    const root = document.getElementById("officer-detail-root");
    if (!root) return;

    const params = new URLSearchParams(window.location.search);
    const id = params.get("id");
    if (!id) {
      root.innerHTML = `<div class="state-box"><h3>No complaint selected</h3><p>Choose an assigned complaint from your queue to view details.</p><a href="assigned-complaints.html" class="btn btn-primary" style="margin-top:0.75rem;">Go to Assigned Complaints</a></div>`;
      return;
    }

    async function loadDetails() {
      root.innerHTML = `<div class="state-box"><div class="spinner"></div><p>Loading assigned complaint details...</p></div>`;
      try {
        const issue = await Api.officer.getComplaintById(id);

        const coords =
          issue.latitude !== null && issue.longitude !== null && issue.latitude !== undefined && issue.longitude !== undefined
            ? `${issue.latitude}, ${issue.longitude}`
            : "Not provided";

        const currentAssignment = (issue.assignmentHistory || []).find((a) => a.current) || (issue.assignmentHistory || [])[0];
        const assignmentRemarks =
          (currentAssignment && currentAssignment.assignmentRemarks) || "No administrative assignment remarks provided.";

        const nextStatusOption =
          issue.status === "ASSIGNED"
            ? { value: "IN_PROGRESS", label: "Accept & Mark In Progress" }
            : issue.status === "IN_PROGRESS"
            ? { value: "RESOLVED", label: "Mark Work as Resolved" }
            : null;

        const canPostUpdate = issue.status === "ASSIGNED" || issue.status === "IN_PROGRESS";
        const existingAttachmentsCount = (issue.attachments || []).length;
        const remainingImageSlots = Math.max(0, MAX_FILES_PER_COMPLAINT - existingAttachmentsCount);

        root.innerHTML = `
          <div class="detail-split">
            <div class="card">
              <div class="card-header">
                <div>
                  <span class="issue-code">${UI.escapeHtml(issue.complaintNumber)}</span>
                  <h2 class="card-title" style="font-size:1.25rem;margin-top:0.2rem;">${UI.escapeHtml(issue.title)}</h2>
                </div>
                <div style="display:flex;gap:0.45rem;flex-wrap:wrap;">
                  ${UI.renderPriorityBadge(issue.priority)}
                  ${UI.renderStatusBadge(issue.status)}
                </div>
              </div>
              <div class="card-body">
                ${UI.renderAiMetadataBox(issue)}

                <h3 style="font-size:0.98rem;">Complaint Description</h3>
                <p>${UI.escapeHtml(issue.description)}</p>

                <div class="detail-meta-grid" style="margin:1.2rem 0;">
                  <div class="meta-item"><span class="meta-item-label">Category &amp; Department</span><span class="meta-item-value">${UI.escapeHtml(issue.categoryName)} &middot; ${UI.escapeHtml(issue.departmentName || "—")}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Submitted Date</span><span class="meta-item-value">${UI.escapeHtml(UI.formatDateTime(issue.submittedAt))}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Citizen Reporter</span><span class="meta-item-value">${UI.escapeHtml(issue.citizenName)}${issue.citizenPhone ? ` (${UI.escapeHtml(issue.citizenPhone)})` : ""}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Area &amp; GPS</span><span class="meta-item-value">${UI.escapeHtml(issue.area)} &middot; ${UI.escapeHtml(coords)}</span></div>
                  <div class="meta-item" style="grid-column:1 / -1;"><span class="meta-item-label">Address &amp; Landmark</span><span class="meta-item-value">${UI.escapeHtml(issue.locationAddress)}${issue.landmark ? ` (${UI.escapeHtml(issue.landmark)})` : ""}</span></div>
                </div>

                <h3 style="font-size:0.98rem;margin-bottom:0.5rem;">Assignment Instructions</h3>
                <div class="alert alert-info" style="margin-bottom:1.25rem;">
                  <div>${UI.escapeHtml(assignmentRemarks)}</div>
                </div>

                <h3 style="font-size:0.98rem;margin-bottom:0.6rem;">Attachments &amp; Field Evidence (${existingAttachmentsCount} / ${MAX_FILES_PER_COMPLAINT})</h3>
                <div style="margin-bottom:1.5rem;">
                  ${UI.renderAttachmentsGrid(issue.attachments, "No images attached to this complaint yet.")}
                </div>

                <h3 style="font-size:0.98rem;margin-bottom:0.85rem;">Status History</h3>
                ${UI.renderTimeline(issue.statusHistory)}
              </div>
            </div>

            <div style="display:grid;gap:1.25rem;">
              <div class="card">
                <div class="card-header">
                  <h3 class="card-title">Status Transition</h3>
                </div>
                <div class="card-body">
                  <div class="alert alert-warning">
                    <div><strong>Officer Scope:</strong> Assigned complaints follow <code>ASSIGNED &rarr; IN_PROGRESS &rarr; RESOLVED</code>.</div>
                  </div>
                  <div id="officer-status-feedback"></div>
                  ${
                    nextStatusOption
                      ? `<form id="officer-status-form" class="form-grid" novalidate>
                          <div class="form-group">
                            <label class="form-label" for="officer-status-select">Next Status <span class="required-star">*</span></label>
                            <select id="officer-status-select" class="form-select" required>
                              <option value="${nextStatusOption.value}">${nextStatusOption.label}</option>
                            </select>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="officer-status-remarks">Status Remarks <span class="required-star">*</span></label>
                            <textarea id="officer-status-remarks" class="form-textarea" maxlength="500" placeholder="Describe inspection or completion details (at least 5 characters)..." required></textarea>
                            <span class="form-error"></span>
                          </div>
                          <button type="submit" id="officer-status-submit" class="btn btn-primary btn-block">Update Status to ${UI.escapeHtml(nextStatusOption.value === "IN_PROGRESS" ? "In Progress" : "Resolved")}</button>
                        </form>`
                      : `<div class="alert alert-info" style="margin-bottom:0;">
                          <div>Status transitions are complete for current status <strong>${UI.escapeHtml(issue.status)}</strong>.</div>
                        </div>`
                  }
                </div>
              </div>

              <div class="card">
                <div class="card-header">
                  <h3 class="card-title">Field Progress Update &amp; Evidence</h3>
                </div>
                <div class="card-body">
                  <div id="officer-progress-feedback"></div>
                  ${
                    canPostUpdate
                      ? `<form id="officer-progress-form" class="form-grid" novalidate>
                          <div class="form-group">
                            <label class="form-label" for="officer-update-type">Evidence Category</label>
                            <select id="officer-update-type" class="form-select">
                              <option value="OFFICER_UPDATE">Field Progress Update</option>
                              <option value="RESOLUTION_PROOF">Resolution Proof</option>
                            </select>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="officer-update-remarks">Progress Remarks <span class="required-star">*</span></label>
                            <textarea id="officer-update-remarks" class="form-textarea" maxlength="500" placeholder="Log field inspection notes or work progress (5–500 chars)..." required></textarea>
                            <span class="form-error"></span>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="officer-update-images">Attach Photos (${remainingImageSlots} slot${remainingImageSlots === 1 ? "" : "s"} remaining)</label>
                            ${
                              remainingImageSlots > 0
                                ? `<div id="officer-dropzone" class="upload-dropzone" tabindex="0" role="button" aria-label="Click or drag field photos to upload" style="padding:1.25rem 1rem;">
                                    <p style="margin-bottom:0.2rem;font-weight:600;color:var(--color-navy);">Click or drag images here</p>
                                    <span class="form-hint">JPG, JPEG, PNG, WebP &middot; max 5 MB each</span>
                                  </div>
                                  <input type="file" id="officer-update-images" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" multiple class="sr-only">
                                  <div id="officer-image-previews" class="upload-preview-grid"></div>`
                                : `<p class="form-hint" style="margin:0;">Maximum of ${MAX_FILES_PER_COMPLAINT} attachments reached for this complaint. You can still submit text progress updates.</p>`
                            }
                          </div>
                          <button type="submit" id="officer-progress-submit" class="btn btn-outline btn-block">Post Progress Update</button>
                        </form>`
                      : `<div class="alert alert-info" style="margin-bottom:0;">
                          <div>Progress updates can only be posted while a complaint is <strong>Assigned</strong> or <strong>In Progress</strong>.</div>
                        </div>`
                  }
                </div>
              </div>
            </div>
          </div>
        `;

        // Bind Status Transition Form
        const statusForm = document.getElementById("officer-status-form");
        if (statusForm) {
          statusForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            Validate.clearFormErrors(statusForm);
            const fb = document.getElementById("officer-status-feedback");
            if (fb) fb.innerHTML = "";

            const valid = Validate.validateFormSchema(statusForm, [
              { selector: "#officer-status-remarks", rules: [{ type: "required", message: "Please provide progress or resolution remarks." }, { type: "minLength", value: 5, message: "Remarks must be at least 5 characters." }, { type: "maxLength", value: 500 }] }
            ]);
            if (!valid) return;

            const btn = document.getElementById("officer-status-submit");
            const targetStatus = document.getElementById("officer-status-select").value;
            btn.disabled = true;
            btn.textContent = "Updating...";

            try {
              await Api.officer.updateComplaintStatus(issue.id, {
                status: targetStatus,
                remarks: document.getElementById("officer-status-remarks").value.trim()
              });
              UI.showToast(`Complaint ${issue.complaintNumber} updated to ${targetStatus}.`, "success");
              await loadDetails();
            } catch (err) {
              btn.disabled = false;
              btn.textContent = `Update Status to ${targetStatus === "IN_PROGRESS" ? "In Progress" : "Resolved"}`;
              UI.applyApiError(err, {
                form: statusForm,
                feedbackEl: fb,
                fieldMap: { remarks: "#officer-status-remarks", status: "#officer-status-select" }
              });
            }
          });
        }

        // Bind Progress Update & Image Upload Form
        const progressForm = document.getElementById("officer-progress-form");
        if (progressForm) {
          const fileInput = document.getElementById("officer-update-images");
          const dropzone = document.getElementById("officer-dropzone");
          const previewGrid = document.getElementById("officer-image-previews");
          let selectedFiles = [];

          function renderPreviews() {
            if (!previewGrid) return;
            previewGrid.innerHTML = "";
            selectedFiles.forEach((fileObj, idx) => {
              const item = document.createElement("div");
              item.className = "upload-preview-item";
              item.innerHTML = `
                <img src="${fileObj.url}" alt="Preview ${idx + 1}: ${UI.escapeHtml(fileObj.file.name)}">
                <button type="button" class="upload-remove-btn" aria-label="Remove image ${UI.escapeHtml(fileObj.file.name)}">&times;</button>
              `;
              item.querySelector(".upload-remove-btn").addEventListener("click", () => {
                URL.revokeObjectURL(fileObj.url);
                selectedFiles.splice(idx, 1);
                renderPreviews();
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
                UI.showToast(`Skipped "${file.name}": exceeds 5 MB limit.`, "warning");
                continue;
              }
              if (selectedFiles.length >= remainingImageSlots) {
                UI.showToast(`Only ${remainingImageSlots} more image(s) can be added to this complaint.`, "warning");
                break;
              }
              selectedFiles.push({ file, url: URL.createObjectURL(file) });
            }
            renderPreviews();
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

          progressForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            Validate.clearFormErrors(progressForm);
            const fb = document.getElementById("officer-progress-feedback");
            if (fb) fb.innerHTML = "";

            const valid = Validate.validateFormSchema(progressForm, [
              { selector: "#officer-update-remarks", rules: [{ type: "required", message: "Progress remarks are required." }, { type: "minLength", value: 5, message: "Remarks must be at least 5 characters." }, { type: "maxLength", value: 500 }] }
            ]);
            if (!valid) return;

            const remarks = document.getElementById("officer-update-remarks").value.trim();
            const attachmentType = document.getElementById("officer-update-type").value;
            const btn = document.getElementById("officer-progress-submit");
            btn.disabled = true;
            btn.textContent = selectedFiles.length ? "Uploading Update..." : "Posting Update...";

            try {
              if (selectedFiles.length > 0) {
                const formData = new FormData();
                formData.append("remarks", remarks);
                formData.append("attachmentType", attachmentType);
                selectedFiles.forEach((f) => formData.append("images", f.file));
                await Api.officer.addProgressUpdate(issue.id, formData);
              } else {
                await Api.officer.addProgressUpdate(issue.id, { remarks, attachmentType });
              }

              selectedFiles.forEach((f) => URL.revokeObjectURL(f.url));
              selectedFiles = [];
              UI.showToast("Progress update posted successfully.", "success");
              await loadDetails();
            } catch (err) {
              btn.disabled = false;
              btn.textContent = "Post Progress Update";
              UI.applyApiError(err, {
                form: progressForm,
                feedbackEl: fb,
                fieldMap: { remarks: "#officer-update-remarks" }
              });
            }
          });
        }
      } catch (err) {
        root.innerHTML = `
          <div class="state-box">
            <h3>${err.status === 403 ? "Access Restricted" : err.status === 404 ? "Complaint Not Found" : "Unable to Load Complaint"}</h3>
            <p>${UI.escapeHtml(err.message || "Error loading assigned complaint details.")}</p>
            <a href="assigned-complaints.html" class="btn btn-outline" style="margin-top:0.75rem;">Back to Assigned Queue</a>
          </div>
        `;
      }
    }

    loadDetails();
  }

  async function initOfficerProfilePage() {
    const form = document.getElementById("officer-profile-form");
    if (!form) return;

    const feedback = document.getElementById("officer-profile-feedback");
    const nameInput = document.getElementById("officer-profile-name");
    const deptInput = document.getElementById("officer-profile-dept");
    const emailInput = document.getElementById("officer-profile-email");
    const phoneInput = document.getElementById("officer-profile-phone");
    const submitBtn = document.getElementById("officer-profile-submit");

    try {
      const profile = await Api.officer.getProfile();
      nameInput.value = profile.fullName || "";
      deptInput.value = profile.departmentName || "Unassigned";
      emailInput.value = profile.email || "";
      phoneInput.value = profile.phone || "";
    } catch (err) {
      if (feedback) feedback.innerHTML = UI.renderAlert("danger", err.message || "Failed to load officer profile.");
    }

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#officer-profile-name", rules: [{ type: "required" }, { type: "minLength", value: 3 }, { type: "maxLength", value: 120 }] },
        { selector: "#officer-profile-phone", rules: [{ type: "phone", message: "Enter a valid phone number (7–20 characters)." }] }
      ]);
      if (!valid) return;

      submitBtn.disabled = true;
      submitBtn.textContent = "Saving...";
      try {
        const updated = await Api.officer.updateProfile({
          fullName: nameInput.value.trim(),
          phone: phoneInput.value.trim()
        });
        document.querySelectorAll(".user-name").forEach((el) => (el.textContent = updated.fullName));
        document.querySelectorAll(".user-avatar").forEach((el) => (el.textContent = UI.getInitials(updated.fullName)));
        if (feedback) feedback.innerHTML = UI.renderAlert("success", "Officer profile updated successfully.");
        UI.showToast("Officer profile updated successfully.", "success");
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: { fullName: "#officer-profile-name", phone: "#officer-profile-phone" }
        });
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = "Save Profile Changes";
      }
    });

    UI.initChangePasswordForm("officer-password-form", "officer-password-feedback");
  }

  document.addEventListener("DOMContentLoaded", async () => {
    UI.initDashboardShell("../auth/login.html");
    const user = await UI.requireAuthSession("OFFICER", "../auth/login.html");
    if (!user) return;

    const page = document.body.getAttribute("data-page");
    if (page === "officer-dashboard") initOfficerDashboard();
    if (page === "officer-assigned") initOfficerAssignedPage();
    if (page === "officer-details") initOfficerComplaintDetails();
    if (page === "officer-notifications") {
      UI.initNotificationsPage({
        listId: "officer-notifications-list",
        markAllBtnId: "officer-mark-all-read",
        paginationId: "officer-notifications-pagination"
      });
    }
    if (page === "officer-profile") initOfficerProfilePage();
  });
})(window);
