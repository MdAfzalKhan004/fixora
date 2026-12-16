/**
 * Fixora – Admin Portal Integration
 */
(function (global) {
  "use strict";

  const Api = global.FixoraApi;
  const UI = global.FixoraUI;
  const Validate = global.FixoraValidation;

  const ADMIN_STATUS_TRANSITIONS = {
    SUBMITTED: ["UNDER_REVIEW", "REJECTED"],
    REOPENED: ["UNDER_REVIEW", "REJECTED"],
    UNDER_REVIEW: ["REJECTED"],
    ASSIGNED: ["REJECTED"],
    IN_PROGRESS: ["REJECTED"],
    RESOLVED: ["CLOSED"],
    CLOSED: [],
    REJECTED: []
  };

  function renderDistributionBars(container, mapData, totalRef, { classResolver } = {}) {
    if (!container) return;
    const entries = Object.entries(mapData || {});
    if (!entries.length) {
      container.innerHTML = `<p class="form-hint">No distribution data recorded yet.</p>`;
      return;
    }
    const maxTotal = Math.max(1, Number(totalRef || entries.reduce((acc, [, v]) => acc + Number(v || 0), 0)));
    container.innerHTML = entries
      .map(([label, count]) => {
        const val = Number(count || 0);
        const pct = Math.round((val / maxTotal) * 100);
        const cls = classResolver ? classResolver(label) : "";
        return `
          <div class="bar-chart-row">
            <div class="bar-chart-header"><span>${UI.escapeHtml(label)}</span><span>${val}</span></div>
            <div class="bar-track"><div class="bar-fill ${cls}" style="width:${pct}%"></div></div>
          </div>
        `;
      })
      .join("");
  }

  function renderPriorityBars(container, breakdown) {
    if (!container) return;
    const items = [
      { key: "URGENT", label: "Urgent", cls: "danger" },
      { key: "HIGH", label: "High", cls: "warning" },
      { key: "MEDIUM", label: "Medium", cls: "accent" },
      { key: "LOW", label: "Low", cls: "navy" }
    ];
    const total = Math.max(
      1,
      items.reduce((sum, item) => sum + Number((breakdown && breakdown[item.key]) || 0), 0)
    );
    container.innerHTML = items
      .map((item) => {
        const count = Number((breakdown && breakdown[item.key]) || 0);
        return `
          <div class="bar-chart-row">
            <div class="bar-chart-header"><span>${item.label}</span><span>${count}</span></div>
            <div class="bar-track"><div class="bar-fill ${item.cls}" style="width:${Math.round((count / total) * 100)}%"></div></div>
          </div>
        `;
      })
      .join("");
  }

  async function initAdminDashboard() {
    try {
      const [dashboard, analytics, departments, officers] = await Promise.all([
        Api.admin.getDashboard(),
        Api.admin.getAnalytics(),
        Api.admin.getDepartments(),
        Api.admin.getOfficers()
      ]);

      const setKpi = (key, val) => {
        const el = document.querySelector(`[data-kpi="${key}"]`);
        if (el) el.textContent = String(val ?? 0);
      };

      const activeWorkflow =
        Number(dashboard.assignedCount || 0) +
        Number(dashboard.inProgressCount || 0) +
        Number(dashboard.reopenedCount || 0);
      const resolvedClosed = Number(dashboard.resolvedCount || 0) + Number(dashboard.closedCount || 0);

      setKpi("total", dashboard.totalComplaints);
      setKpi("pending", dashboard.pendingReviewCount);
      setKpi("active", activeWorkflow);
      setKpi("resolved", resolvedClosed);
      setKpi("rejected", dashboard.rejectedCount);

      const activeSub = document.querySelector(`[data-kpi-sub="active"]`);
      if (activeSub) {
        activeSub.textContent = `Assigned: ${dashboard.assignedCount} · Active: ${dashboard.inProgressCount} · Reopened: ${dashboard.reopenedCount}`;
      }
      const resolvedSub = document.querySelector(`[data-kpi-sub="resolved"]`);
      if (resolvedSub) {
        resolvedSub.textContent = `Resolved: ${dashboard.resolvedCount} · Closed: ${dashboard.closedCount}`;
      }

      renderDistributionBars(
        document.getElementById("admin-category-bars"),
        analytics.categoryDistribution,
        dashboard.totalComplaints
      );
      renderPriorityBars(document.getElementById("admin-priority-bars"), dashboard.priorityBreakdown);

      const recentBody = document.getElementById("admin-recent-tbody");
      if (recentBody) {
        const recent = dashboard.recentComplaints || [];
        if (!recent.length) {
          recentBody.innerHTML = `<tr><td colspan="7"><div class="state-box" style="margin:0.5rem 0;"><h3>No complaints submitted yet</h3></div></td></tr>`;
        } else {
          recentBody.innerHTML = recent
            .map(
              (i) => `
              <tr>
                <td><span class="issue-code">${UI.escapeHtml(i.complaintNumber)}</span></td>
                <td><strong>${UI.escapeHtml(i.title)}</strong></td>
                <td>${UI.escapeHtml(i.citizenName)}</td>
                <td>${UI.escapeHtml(i.departmentName || "Unassigned")}</td>
                <td>${UI.renderPriorityBadge(i.priority)}</td>
                <td>${UI.renderStatusBadge(i.status)}</td>
                <td><a href="complaint-details.html?id=${encodeURIComponent(i.id)}" class="btn btn-outline btn-sm">Manage</a></td>
              </tr>
            `
            )
            .join("");
        }
      }

      const deptBody = document.getElementById("admin-dept-perf-tbody");
      if (deptBody) {
        const officerCounts = new Map();
        (officers || []).forEach((o) => {
          if (o.active && o.departmentId) {
            officerCounts.set(o.departmentId, (officerCounts.get(o.departmentId) || 0) + 1);
          }
        });
        const deptDist = analytics.departmentDistribution || {};
        deptBody.innerHTML = (departments || [])
          .map(
            (d) => `
            <tr>
              <td><strong>${UI.escapeHtml(d.departmentName)}</strong></td>
              <td>${officerCounts.get(d.id) || 0}</td>
              <td>${deptDist[d.departmentName] || 0}</td>
              <td>${d.active ? `<span class="badge status-resolved">Active</span>` : `<span class="badge status-closed">Inactive</span>`}</td>
            </tr>
          `
          )
          .join("");
      }

      const opsSummary = document.getElementById("admin-ops-summary");
      if (opsSummary) {
        opsSummary.innerHTML = `
          <div class="meta-item"><span class="meta-item-label">Active Departments</span><span class="meta-item-value">${dashboard.activeDepartmentsCount ?? 0}</span></div>
          <div class="meta-item"><span class="meta-item-label">Active Officers</span><span class="meta-item-value">${dashboard.activeOfficersCount ?? 0}</span></div>
          <div class="meta-item"><span class="meta-item-label">Resolution Rate</span><span class="meta-item-value">${analytics.resolutionRatePercent ?? 0}%</span></div>
          <div class="meta-item"><span class="meta-item-label">Avg. Citizen Rating</span><span class="meta-item-value">${
            analytics.averageFeedbackRating !== null && analytics.averageFeedbackRating !== undefined
              ? `${analytics.averageFeedbackRating} / 5`
              : "No ratings yet"
          }</span></div>
        `;
      }
    } catch (err) {
      const content = document.querySelector(".dashboard-content");
      if (content) content.insertAdjacentHTML("afterbegin", UI.renderAlert("danger", err.message || "Failed to load admin dashboard."));
    }
  }

  async function initAdminComplaintsPage() {
    const tbody = document.getElementById("admin-complaints-tbody");
    if (!tbody) return;

    const searchInput = document.getElementById("admin-search");
    const catSelect = document.getElementById("admin-filter-category");
    const deptSelect = document.getElementById("admin-filter-dept");
    const officerSelect = document.getElementById("admin-filter-officer");
    const prioSelect = document.getElementById("admin-filter-priority");
    const statusSelect = document.getElementById("admin-filter-status");
    const sortSelect = document.getElementById("admin-sort");
    const paginationEl = document.getElementById("admin-pagination");

    try {
      const [categories, departments, officers] = await Promise.all([
        Api.admin.getCategories(),
        Api.admin.getDepartments(),
        Api.admin.getOfficers()
      ]);
      if (catSelect && Array.isArray(categories)) {
        categories.forEach((c) => {
          const opt = document.createElement("option");
          opt.value = String(c.id);
          opt.textContent = c.categoryName;
          catSelect.appendChild(opt);
        });
      }
      if (deptSelect && Array.isArray(departments)) {
        departments.forEach((d) => {
          const opt = document.createElement("option");
          opt.value = String(d.id);
          opt.textContent = d.departmentName;
          deptSelect.appendChild(opt);
        });
      }
      if (officerSelect && Array.isArray(officers)) {
        officers.forEach((o) => {
          const opt = document.createElement("option");
          opt.value = String(o.id);
          opt.textContent = o.fullName;
          officerSelect.appendChild(opt);
        });
      }
    } catch (_) {
      // Filters keep default "All" options
    }

    let page = 1;
    const pageSize = 10;
    let searchTimer = null;

    async function render() {
      tbody.innerHTML = `<tr><td colspan="10"><div class="state-box" style="margin:0.5rem 0;border:none;"><div class="spinner"></div><p>Loading complaints...</p></div></td></tr>`;
      try {
        const res = await Api.admin.getComplaints({
          search: (searchInput?.value || "").trim(),
          categoryId: catSelect?.value || "",
          departmentId: deptSelect?.value || "",
          officerId: officerSelect?.value || "",
          priority: prioSelect?.value || "",
          status: statusSelect?.value || "",
          sort: sortSelect?.value || "newest",
          page: page - 1,
          size: pageSize
        });

        const items = res.items || [];
        if (!items.length) {
          tbody.innerHTML = `<tr><td colspan="10"><div class="state-box" style="margin:0.5rem 0;"><h3>No complaints found</h3><p>Adjust your filters to see matching records.</p></div></td></tr>`;
          UI.renderPagination(paginationEl, { page: 1, pageSize, totalItems: 0, onPageChange: () => {} });
          return;
        }

        tbody.innerHTML = items
          .map(
            (i) => `
            <tr>
              <td><span class="issue-code">${UI.escapeHtml(i.complaintNumber)}</span></td>
              <td><strong>${UI.escapeHtml(i.title)}</strong></td>
              <td>${UI.escapeHtml(i.citizenName)}</td>
              <td>${UI.escapeHtml(i.categoryName)}</td>
              <td>${UI.escapeHtml(i.departmentName || "Unassigned")}</td>
              <td>${UI.escapeHtml(i.assignedOfficerName || "Unassigned")}</td>
              <td>${UI.renderPriorityBadge(i.priority)}</td>
              <td>${UI.renderStatusBadge(i.status)}</td>
              <td>${UI.escapeHtml(UI.formatDate(i.submittedAt))}</td>
              <td><a href="complaint-details.html?id=${encodeURIComponent(i.id)}" class="btn btn-primary btn-sm">Manage</a></td>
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
        tbody.innerHTML = `<tr><td colspan="10">${UI.renderAlert("danger", err.message || "Failed to load complaints.")}</td></tr>`;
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

    [catSelect, deptSelect, officerSelect, prioSelect, statusSelect, sortSelect].forEach((el) => {
      if (!el) return;
      el.addEventListener("change", () => {
        page = 1;
        render();
      });
    });

    render();
  }

  async function initAdminComplaintDetails() {
    const root = document.getElementById("admin-detail-root");
    if (!root) return;

    const params = new URLSearchParams(window.location.search);
    const id = params.get("id");
    if (!id) {
      root.innerHTML = `<div class="state-box"><h3>No complaint selected</h3><a href="complaints.html" class="btn btn-primary" style="margin-top:0.75rem;">View All Complaints</a></div>`;
      return;
    }

    async function loadDetails() {
      root.innerHTML = `<div class="state-box"><div class="spinner"></div><p>Loading complaint details...</p></div>`;
      try {
        const [issue, categories, departments, officers] = await Promise.all([
          Api.admin.getComplaintById(id),
          Api.admin.getCategories(),
          Api.admin.getDepartments(),
          Api.admin.getOfficers()
        ]);

        const activeCategories = (categories || []).filter((c) => c.active);
        const activeDepartments = (departments || []).filter((d) => d.active);
        const activeOfficers = (officers || []).filter((o) => o.active);

        const allowedNextStatuses = ADMIN_STATUS_TRANSITIONS[issue.status] || [];
        const canAssign = ["UNDER_REVIEW", "ASSIGNED", "IN_PROGRESS"].includes(issue.status);
        const isTerminal = issue.status === "CLOSED" || issue.status === "REJECTED";

        const currentCat = activeCategories.find((c) => c.id === issue.categoryId);
        const defaultDeptId = issue.departmentId || (currentCat && currentCat.defaultDepartmentId) || "";

        const categoryOpts = activeCategories
          .map(
            (c) => `<option value="${c.id}" ${c.id === issue.categoryId ? "selected" : ""}>${UI.escapeHtml(c.categoryName)}</option>`
          )
          .join("");

        const deptOpts = activeDepartments
          .map(
            (d) => `<option value="${d.id}" ${d.id === defaultDeptId ? "selected" : ""}>${UI.escapeHtml(d.departmentName)}</option>`
          )
          .join("");

        const statusOpts = allowedNextStatuses
          .map((s) => `<option value="${s}">${UI.escapeHtml((UI.STATUS_META[s] && UI.STATUS_META[s].label) || s)}</option>`)
          .join("");

        const coords =
          issue.latitude !== null && issue.longitude !== null && issue.latitude !== undefined && issue.longitude !== undefined
            ? `${issue.latitude}, ${issue.longitude}`
            : "Not provided";

        const assignmentHistoryHtml =
          issue.assignmentHistory && issue.assignmentHistory.length
            ? `<div style="margin-bottom:1.5rem;">
                <h3 style="font-size:0.98rem;margin-bottom:0.65rem;">Assignment History</h3>
                <div class="table-responsive">
                  <table class="data-table">
                    <thead><tr><th>Department</th><th>Officer</th><th>Assigned By</th><th>Date</th><th>Current</th></tr></thead>
                    <tbody>
                      ${issue.assignmentHistory
                        .map(
                          (a) => `<tr>
                            <td>${UI.escapeHtml(a.departmentName)}</td>
                            <td>${UI.escapeHtml(a.officerName)}</td>
                            <td>${UI.escapeHtml(a.assignedByName)}</td>
                            <td>${UI.escapeHtml(UI.formatDateTime(a.assignedAt))}</td>
                            <td>${a.current ? `<span class="badge status-assigned">Current</span>` : `<span class="badge status-closed">Past</span>`}</td>
                          </tr>`
                        )
                        .join("")}
                    </tbody>
                  </table>
                </div>
              </div>`
            : "";

        const feedbackHtml = issue.feedback
          ? `<div style="margin-top:1.25rem;">
              <h3 style="font-size:0.98rem;margin-bottom:0.5rem;">Citizen Satisfaction Feedback</h3>
              <div class="alert alert-success" style="margin-bottom:0;">
                <div>
                  <strong>Rating: ${UI.escapeHtml(issue.feedback.rating)} / 5</strong>
                  ${issue.feedback.comments ? `<p style="margin:0.3rem 0 0;">${UI.escapeHtml(issue.feedback.comments)}</p>` : ""}
                </div>
              </div>
            </div>`
          : "";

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

                <h3 style="font-size:0.98rem;">Citizen Report Description</h3>
                <p>${UI.escapeHtml(issue.description)}</p>

                <div class="detail-meta-grid" style="margin:1.15rem 0;">
                  <div class="meta-item"><span class="meta-item-label">Reported By</span><span class="meta-item-value">${UI.escapeHtml(issue.citizenName)} (${UI.escapeHtml(issue.citizenEmail || "")})</span></div>
                  <div class="meta-item"><span class="meta-item-label">Citizen Phone</span><span class="meta-item-value">${UI.escapeHtml(issue.citizenPhone || "Not provided")}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Category &amp; Visibility</span><span class="meta-item-value">${UI.escapeHtml(issue.categoryName)} &middot; ${issue.isPublic ? "Public" : "Private"}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Submitted Date</span><span class="meta-item-value">${UI.escapeHtml(UI.formatDateTime(issue.submittedAt))}</span></div>
                  <div class="meta-item"><span class="meta-item-label">Location</span><span class="meta-item-value">${UI.escapeHtml(issue.locationAddress)} (${UI.escapeHtml(issue.area)})</span></div>
                  <div class="meta-item"><span class="meta-item-label">Landmark &amp; GPS</span><span class="meta-item-value">${UI.escapeHtml(issue.landmark || "—")} &middot; ${UI.escapeHtml(coords)}</span></div>
                </div>

                <h3 style="font-size:0.98rem;margin-bottom:0.6rem;">Complaint Attachments</h3>
                <div style="margin-bottom:1.5rem;">
                  ${UI.renderAttachmentsGrid(issue.attachments, "No images attached to this complaint.")}
                </div>

                ${assignmentHistoryHtml}

                <h3 style="font-size:0.98rem;margin-bottom:0.85rem;">Status History</h3>
                ${UI.renderTimeline(issue.statusHistory)}
                ${feedbackHtml}
              </div>
            </div>

            <div style="display:grid;gap:1.25rem;">
              <div class="card">
                <div class="card-header">
                  <h3 class="card-title">Status Review &amp; Triage</h3>
                </div>
                <div class="card-body">
                  <div id="admin-status-feedback"></div>
                  ${
                    isTerminal
                      ? `<div class="alert alert-info" style="margin-bottom:0;"><div>This complaint is in terminal status <strong>${UI.escapeHtml(issue.status)}</strong> and can no longer be modified.</div></div>`
                      : `<form id="admin-status-form" class="form-grid" novalidate>
                          <div class="form-group">
                            <label class="form-label" for="admin-status-select">Transition Status <span class="required-star">*</span></label>
                            <select id="admin-status-select" class="form-select" required>
                              ${statusOpts}
                            </select>
                            <span class="form-error"></span>
                          </div>
                          <div class="form-row-2">
                            <div class="form-group">
                              <label class="form-label" for="admin-status-cat">Category</label>
                              <select id="admin-status-cat" class="form-select">${categoryOpts}</select>
                            </div>
                            <div class="form-group">
                              <label class="form-label" for="admin-status-prio">Priority</label>
                              <select id="admin-status-prio" class="form-select">
                                <option value="LOW" ${issue.priority === "LOW" ? "selected" : ""}>Low</option>
                                <option value="MEDIUM" ${issue.priority === "MEDIUM" ? "selected" : ""}>Medium</option>
                                <option value="HIGH" ${issue.priority === "HIGH" ? "selected" : ""}>High</option>
                                <option value="URGENT" ${issue.priority === "URGENT" ? "selected" : ""}>Urgent</option>
                              </select>
                            </div>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="admin-status-remarks">Remarks <span id="reject-required-hint" class="form-hint">(Required if Rejecting)</span></label>
                            <textarea id="admin-status-remarks" class="form-textarea" maxlength="500" placeholder="Enter review or rejection remarks..."></textarea>
                            <span class="form-error"></span>
                          </div>
                          <button type="submit" id="admin-status-submit" class="btn btn-primary btn-block">Update Status</button>
                        </form>`
                  }
                </div>
              </div>

              <div class="card">
                <div class="card-header">
                  <h3 class="card-title">${issue.status === "ASSIGNED" || issue.status === "IN_PROGRESS" ? "Reassign Department &amp; Officer" : "Assign Department &amp; Officer"}</h3>
                </div>
                <div class="card-body">
                  <div id="admin-assign-feedback"></div>
                  ${
                    !canAssign
                      ? `<div class="alert alert-warning" style="margin-bottom:0;"><div>${
                          issue.status === "SUBMITTED" || issue.status === "REOPENED"
                            ? "Move this complaint to <strong>Under Review</strong> first before assigning it to a department and officer."
                            : `Assignment is not available while complaint status is <strong>${UI.escapeHtml(issue.status)}</strong>.`
                        }</div></div>`
                      : `<form id="admin-assign-form" class="form-grid" novalidate>
                          <div class="form-row-2">
                            <div class="form-group">
                              <label class="form-label" for="admin-assign-cat">Category</label>
                              <select id="admin-assign-cat" class="form-select">${categoryOpts}</select>
                            </div>
                            <div class="form-group">
                              <label class="form-label" for="admin-assign-prio">Priority</label>
                              <select id="admin-assign-prio" class="form-select">
                                <option value="LOW" ${issue.priority === "LOW" ? "selected" : ""}>Low</option>
                                <option value="MEDIUM" ${issue.priority === "MEDIUM" ? "selected" : ""}>Medium</option>
                                <option value="HIGH" ${issue.priority === "HIGH" ? "selected" : ""}>High</option>
                                <option value="URGENT" ${issue.priority === "URGENT" ? "selected" : ""}>Urgent</option>
                              </select>
                            </div>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="admin-dept-select">Department <span class="required-star">*</span></label>
                            <select id="admin-dept-select" class="form-select" required>
                              <option value="">Select department...</option>
                              ${deptOpts}
                            </select>
                            <span class="form-error"></span>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="admin-officer-select">Active Officer in Department <span class="required-star">*</span></label>
                            <select id="admin-officer-select" class="form-select" required>
                              <option value="">Select officer...</option>
                            </select>
                            <span class="form-error"></span>
                          </div>
                          <div class="form-group">
                            <label class="form-label" for="admin-assign-remarks">Assignment Instructions</label>
                            <textarea id="admin-assign-remarks" class="form-textarea" maxlength="500" placeholder="Add field instructions for the assigned officer..."></textarea>
                            <span class="form-error"></span>
                          </div>
                          <button type="submit" id="admin-assign-submit" class="btn btn-primary btn-block">Assign Officer</button>
                        </form>`
                  }
                </div>
              </div>
            </div>
          </div>
        `;

        // Bind Status Update Form
        const statusForm = document.getElementById("admin-status-form");
        if (statusForm) {
          statusForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            Validate.clearFormErrors(statusForm);
            const fb = document.getElementById("admin-status-feedback");
            if (fb) fb.innerHTML = "";

            const targetStatus = document.getElementById("admin-status-select").value;
            const remarks = document.getElementById("admin-status-remarks").value.trim();

            if (targetStatus === "REJECTED" && !remarks) {
              Validate.setFieldError(document.getElementById("admin-status-remarks"), "Rejection remarks are required when rejecting a complaint.");
              return;
            }

            const btn = document.getElementById("admin-status-submit");
            btn.disabled = true;
            btn.textContent = "Updating...";

            try {
              await Api.admin.updateComplaintStatus(issue.id, {
                status: targetStatus,
                remarks: remarks || null,
                categoryId: Number(document.getElementById("admin-status-cat").value),
                priority: document.getElementById("admin-status-prio").value
              });
              UI.showToast(`Complaint ${issue.complaintNumber} updated to ${targetStatus}.`, "success");
              await loadDetails();
            } catch (err) {
              btn.disabled = false;
              btn.textContent = "Update Status";
              UI.applyApiError(err, { form: statusForm, feedbackEl: fb });
            }
          });
        }

        // Bind Assignment Form with department-filtered active officers
        const assignForm = document.getElementById("admin-assign-form");
        if (assignForm) {
          const deptSel = document.getElementById("admin-dept-select");
          const officerSel = document.getElementById("admin-officer-select");

          const populateOfficersForDept = (selectedDeptId) => {
            const deptNum = Number(selectedDeptId);
            const matching = activeOfficers.filter((o) => Number(o.departmentId) === deptNum);
            officerSel.innerHTML = `<option value="">${matching.length ? "Select officer..." : "No active officers in this department"}</option>`;
            matching.forEach((o) => {
              const opt = document.createElement("option");
              opt.value = String(o.id);
              opt.textContent = `${o.fullName} (${o.email})`;
              if (issue.assignedOfficerId && Number(issue.assignedOfficerId) === o.id) {
                opt.selected = true;
              }
              officerSel.appendChild(opt);
            });
          };

          populateOfficersForDept(deptSel.value);
          deptSel.addEventListener("change", () => populateOfficersForDept(deptSel.value));

          assignForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            Validate.clearFormErrors(assignForm);
            const fb = document.getElementById("admin-assign-feedback");
            if (fb) fb.innerHTML = "";

            const valid = Validate.validateFormSchema(assignForm, [
              { selector: "#admin-dept-select", rules: [{ type: "required", message: "Select a department." }] },
              { selector: "#admin-officer-select", rules: [{ type: "required", message: "Select an active officer in the chosen department." }] },
              { selector: "#admin-assign-remarks", rules: [{ type: "maxLength", value: 500 }] }
            ]);
            if (!valid) return;

            const btn = document.getElementById("admin-assign-submit");
            btn.disabled = true;
            btn.textContent = "Assigning...";
            try {
              await Api.admin.assignComplaint(issue.id, {
                departmentId: Number(deptSel.value),
                officerId: Number(officerSel.value),
                assignmentRemarks: document.getElementById("admin-assign-remarks").value.trim() || null,
                categoryId: Number(document.getElementById("admin-assign-cat").value),
                priority: document.getElementById("admin-assign-prio").value
              });
              UI.showToast(`Complaint ${issue.complaintNumber} assigned successfully.`, "success");
              await loadDetails();
            } catch (err) {
              btn.disabled = false;
              btn.textContent = "Assign Officer";
              UI.applyApiError(err, { form: assignForm, feedbackEl: fb });
            }
          });
        }
      } catch (err) {
        root.innerHTML = `
          <div class="state-box">
            <h3>Unable to load complaint</h3>
            <p>${UI.escapeHtml(err.message || "Error fetching complaint details.")}</p>
            <a href="complaints.html" class="btn btn-outline" style="margin-top:0.75rem;">Back to All Complaints</a>
          </div>
        `;
      }
    }

    loadDetails();
  }

  async function initAdminOfficersPage() {
    const tbody = document.getElementById("admin-officers-tbody");
    const modal = document.getElementById("officer-modal");
    const form = document.getElementById("officer-form");
    const deptSelect = document.getElementById("officer-dept");
    if (!tbody || !modal || !form) return;

    const feedback = document.getElementById("officer-form-feedback");
    const pwGroup = document.getElementById("officer-password-group");
    const mustChangeGroup = document.getElementById("officer-must-change-group");
    const emailInput = document.getElementById("officer-email");
    const submitBtn = document.getElementById("officer-submit-btn");

    let officers = [];
    let departments = [];

    async function loadAll() {
      tbody.innerHTML = `<tr><td colspan="6"><div class="state-box" style="border:none;"><div class="spinner"></div><p>Loading officers...</p></div></td></tr>`;
      try {
        const [offList, deptList] = await Promise.all([
          Api.admin.getOfficers(),
          Api.admin.getDepartments()
        ]);
        officers = offList || [];
        departments = (deptList || []).filter((d) => d.active);

        deptSelect.innerHTML = `<option value="">Select department...</option>`;
        departments.forEach((d) => {
          const opt = document.createElement("option");
          opt.value = String(d.id);
          opt.textContent = d.departmentName;
          deptSelect.appendChild(opt);
        });

        render();
      } catch (err) {
        tbody.innerHTML = `<tr><td colspan="6">${UI.renderAlert("danger", err.message || "Failed to load officers.")}</td></tr>`;
      }
    }

    function render() {
      if (!officers.length) {
        tbody.innerHTML = `<tr><td colspan="6"><div class="state-box"><h3>No officers provisioned yet</h3><p>Use "+ Add Officer" to create an officer account.</p></div></td></tr>`;
        return;
      }

      tbody.innerHTML = officers
        .map(
          (o) => `
          <tr>
            <td><span class="issue-code">#${UI.escapeHtml(o.id)}</span></td>
            <td><strong>${UI.escapeHtml(o.fullName)}</strong>${o.mustChangePassword ? ` <span class="badge status-under_review" title="Must change password on next login">Temp PW</span>` : ""}</td>
            <td>${UI.escapeHtml(o.email)}</td>
            <td>${UI.escapeHtml(o.departmentName || "—")}</td>
            <td>${o.active ? `<span class="badge status-resolved">Active</span>` : `<span class="badge status-closed">Inactive</span>`}</td>
            <td>
              <div style="display:flex;gap:0.4rem;flex-wrap:wrap;">
                <button type="button" class="btn btn-outline btn-sm" data-edit-officer="${o.id}">Edit</button>
                <button type="button" class="btn ${o.active ? "btn-danger" : "btn-mint"} btn-sm" data-toggle-officer="${o.id}">${o.active ? "Deactivate" : "Activate"}</button>
              </div>
            </td>
          </tr>
        `
        )
        .join("");

      tbody.querySelectorAll("[data-edit-officer]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const id = Number(btn.getAttribute("data-edit-officer"));
          const item = officers.find((o) => o.id === id);
          if (!item) return;

          Validate.clearFormErrors(form);
          if (feedback) feedback.innerHTML = "";
          document.getElementById("officer-modal-title").textContent = `Edit Officer (#${item.id})`;
          document.getElementById("officer-edit-id").value = String(item.id);
          document.getElementById("officer-name").value = item.fullName || "";
          emailInput.value = item.email || "";
          emailInput.disabled = true;
          document.getElementById("officer-phone").value = item.phone || "";
          deptSelect.value = item.departmentId ? String(item.departmentId) : "";
          if (pwGroup) pwGroup.style.display = "none";
          if (mustChangeGroup) mustChangeGroup.style.display = "none";
          modal.classList.add("open");
        });
      });

      tbody.querySelectorAll("[data-toggle-officer]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const id = Number(btn.getAttribute("data-toggle-officer"));
          const item = officers.find((o) => o.id === id);
          if (!item) return;
          UI.openConfirmDialog({
            title: `${item.active ? "Deactivate" : "Activate"} Officer Account`,
            message: `Are you sure you want to ${item.active ? "deactivate" : "activate"} ${item.fullName}?`,
            confirmLabel: item.active ? "Deactivate" : "Activate",
            confirmVariant: item.active ? "btn-danger" : "btn-primary",
            onConfirm: async () => {
              try {
                await Api.admin.updateOfficer(item.id, { active: !item.active });
                UI.showToast(`Officer ${item.fullName} ${item.active ? "deactivated" : "activated"}.`, "success");
                await loadAll();
              } catch (err) {
                UI.applyApiError(err);
              }
            }
          });
        });
      });
    }

    document.getElementById("open-add-officer-btn").addEventListener("click", () => {
      form.reset();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";
      document.getElementById("officer-edit-id").value = "";
      document.getElementById("officer-modal-title").textContent = "Add Department Officer";
      emailInput.disabled = false;
      if (pwGroup) pwGroup.style.display = "flex";
      if (mustChangeGroup) mustChangeGroup.style.display = "flex";
      document.getElementById("officer-must-change").checked = true;
      modal.classList.add("open");
    });

    modal.querySelectorAll("[data-close-modal]").forEach((btn) =>
      btn.addEventListener("click", () => modal.classList.remove("open"))
    );

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const editId = document.getElementById("officer-edit-id").value;
      const rules = [
        { selector: "#officer-name", rules: [{ type: "required" }, { type: "minLength", value: 3 }, { type: "maxLength", value: 120 }] },
        { selector: "#officer-phone", rules: [{ type: "phone", message: "Enter a valid phone number (7–20 characters)." }] },
        { selector: "#officer-dept", rules: [{ type: "required", message: "Select a department." }] }
      ];
      if (!editId) {
        rules.push(
          { selector: "#officer-email", rules: [{ type: "required" }, { type: "email" }] },
          { selector: "#officer-password", rules: [{ type: "required", message: "Temporary password is required." }, { type: "minLength", value: 8, message: "Password must be at least 8 characters." }] }
        );
      }

      if (!Validate.validateFormSchema(form, rules)) return;

      submitBtn.disabled = true;
      submitBtn.textContent = "Saving...";

      try {
        if (editId) {
          await Api.admin.updateOfficer(editId, {
            fullName: document.getElementById("officer-name").value.trim(),
            phone: document.getElementById("officer-phone").value.trim(),
            departmentId: Number(deptSelect.value)
          });
          UI.showToast("Officer updated successfully.", "success");
        } else {
          await Api.admin.createOfficer({
            fullName: document.getElementById("officer-name").value.trim(),
            email: emailInput.value.trim(),
            phone: document.getElementById("officer-phone").value.trim() || null,
            password: document.getElementById("officer-password").value,
            departmentId: Number(deptSelect.value),
            mustChangePassword: document.getElementById("officer-must-change").checked
          });
          UI.showToast("Officer account created successfully.", "success");
        }
        modal.classList.remove("open");
        await loadAll();
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: {
            fullName: "#officer-name",
            email: "#officer-email",
            phone: "#officer-phone",
            password: "#officer-password",
            departmentId: "#officer-dept"
          }
        });
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = "Save Officer";
      }
    });

    loadAll();
  }

  async function initAdminDepartmentsPage() {
    const tbody = document.getElementById("admin-departments-tbody");
    const modal = document.getElementById("dept-modal");
    const form = document.getElementById("dept-form");
    if (!tbody || !modal || !form) return;

    const feedback = document.getElementById("dept-form-feedback");
    const activeGroup = document.getElementById("dept-active-group");
    const activeCheckbox = document.getElementById("dept-active");
    const submitBtn = document.getElementById("dept-submit-btn");
    let departments = [];

    async function loadAll() {
      tbody.innerHTML = `<tr><td colspan="6"><div class="state-box" style="border:none;"><div class="spinner"></div><p>Loading departments...</p></div></td></tr>`;
      try {
        const [deptList, officerList] = await Promise.all([
          Api.admin.getDepartments(),
          Api.admin.getOfficers()
        ]);
        departments = deptList || [];
        const officers = officerList || [];

        if (!departments.length) {
          tbody.innerHTML = `<tr><td colspan="6"><div class="state-box"><h3>No departments configured</h3></div></td></tr>`;
          return;
        }

        tbody.innerHTML = departments
          .map((d) => {
            const assigned =
              officers
                .filter((o) => o.departmentId === d.id)
                .map((o) => `${o.fullName}${o.active ? "" : " (Inactive)"}`)
                .join(", ") || "None";
            return `
              <tr>
                <td><span class="issue-code">#${UI.escapeHtml(d.id)}</span></td>
                <td><strong>${UI.escapeHtml(d.departmentName)}</strong></td>
                <td>${UI.escapeHtml(d.description || "—")}</td>
                <td>${UI.escapeHtml(assigned)}</td>
                <td>${d.active ? `<span class="badge status-resolved">Active</span>` : `<span class="badge status-closed">Inactive</span>`}</td>
                <td><button type="button" class="btn btn-outline btn-sm" data-edit-dept="${d.id}">Edit</button></td>
              </tr>
            `;
          })
          .join("");

        tbody.querySelectorAll("[data-edit-dept]").forEach((btn) => {
          btn.addEventListener("click", () => {
            const id = Number(btn.getAttribute("data-edit-dept"));
            const d = departments.find((x) => x.id === id);
            if (!d) return;
            Validate.clearFormErrors(form);
            if (feedback) feedback.innerHTML = "";
            document.getElementById("dept-modal-title").textContent = `Edit Department (#${d.id})`;
            document.getElementById("dept-edit-id").value = String(d.id);
            document.getElementById("dept-name").value = d.departmentName || "";
            document.getElementById("dept-desc").value = d.description || "";
            if (activeGroup) activeGroup.style.display = "flex";
            if (activeCheckbox) activeCheckbox.checked = Boolean(d.active);
            modal.classList.add("open");
          });
        });
      } catch (err) {
        tbody.innerHTML = `<tr><td colspan="6">${UI.renderAlert("danger", err.message || "Failed to load departments.")}</td></tr>`;
      }
    }

    document.getElementById("open-add-dept-btn").addEventListener("click", () => {
      form.reset();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";
      document.getElementById("dept-edit-id").value = "";
      document.getElementById("dept-modal-title").textContent = "Add Department";
      if (activeGroup) activeGroup.style.display = "none";
      modal.classList.add("open");
    });

    modal.querySelectorAll("[data-close-modal]").forEach((btn) =>
      btn.addEventListener("click", () => modal.classList.remove("open"))
    );

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#dept-name", rules: [{ type: "required" }, { type: "minLength", value: 2 }, { type: "maxLength", value: 120 }] },
        { selector: "#dept-desc", rules: [{ type: "maxLength", value: 500 }] }
      ]);
      if (!valid) return;

      const editId = document.getElementById("dept-edit-id").value;
      submitBtn.disabled = true;
      submitBtn.textContent = "Saving...";

      try {
        const payload = {
          departmentName: document.getElementById("dept-name").value.trim(),
          description: document.getElementById("dept-desc").value.trim()
        };
        if (editId) {
          payload.active = activeCheckbox ? activeCheckbox.checked : true;
          await Api.admin.updateDepartment(editId, payload);
          UI.showToast("Department updated successfully.", "success");
        } else {
          await Api.admin.createDepartment(payload);
          UI.showToast("Department created successfully.", "success");
        }
        modal.classList.remove("open");
        await loadAll();
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: { departmentName: "#dept-name", description: "#dept-desc" }
        });
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = "Save Department";
      }
    });

    loadAll();
  }

  async function initAdminCategoriesPage() {
    const tbody = document.getElementById("admin-categories-tbody");
    const modal = document.getElementById("cat-modal");
    const form = document.getElementById("cat-form");
    const deptSelect = document.getElementById("cat-dept");
    if (!tbody || !modal || !form) return;

    const feedback = document.getElementById("cat-form-feedback");
    const activeGroup = document.getElementById("cat-active-group");
    const activeCheckbox = document.getElementById("cat-active");
    const submitBtn = document.getElementById("cat-submit-btn");
    let categories = [];

    async function loadAll() {
      tbody.innerHTML = `<tr><td colspan="6"><div class="state-box" style="border:none;"><div class="spinner"></div><p>Loading categories...</p></div></td></tr>`;
      try {
        const [catList, deptList] = await Promise.all([
          Api.admin.getCategories(),
          Api.admin.getDepartments()
        ]);
        categories = catList || [];
        const activeDepts = (deptList || []).filter((d) => d.active);

        deptSelect.innerHTML = `<option value="">Select department...</option>`;
        activeDepts.forEach((d) => {
          const opt = document.createElement("option");
          opt.value = String(d.id);
          opt.textContent = d.departmentName;
          deptSelect.appendChild(opt);
        });

        if (!categories.length) {
          tbody.innerHTML = `<tr><td colspan="6"><div class="state-box"><h3>No categories found</h3></div></td></tr>`;
          return;
        }

        tbody.innerHTML = categories
          .map(
            (c) => `
            <tr>
              <td><span class="issue-code">#${UI.escapeHtml(c.id)}</span></td>
              <td><strong>${UI.escapeHtml(c.categoryName)}</strong></td>
              <td>${UI.escapeHtml(c.description || "—")}</td>
              <td><span class="badge badge-teal">${UI.escapeHtml(c.defaultDepartmentName || "—")}</span></td>
              <td>${c.active ? `<span class="badge status-resolved">Active</span>` : `<span class="badge status-closed">Inactive</span>`}</td>
              <td><button type="button" class="btn btn-outline btn-sm" data-edit-cat="${c.id}">Edit</button></td>
            </tr>
          `
          )
          .join("");

        tbody.querySelectorAll("[data-edit-cat]").forEach((btn) => {
          btn.addEventListener("click", () => {
            const id = Number(btn.getAttribute("data-edit-cat"));
            const c = categories.find((x) => x.id === id);
            if (!c) return;
            Validate.clearFormErrors(form);
            if (feedback) feedback.innerHTML = "";
            document.getElementById("cat-modal-title").textContent = `Edit Category (#${c.id})`;
            document.getElementById("cat-edit-id").value = String(c.id);
            document.getElementById("cat-name").value = c.categoryName || "";
            document.getElementById("cat-desc").value = c.description || "";
            deptSelect.value = c.defaultDepartmentId ? String(c.defaultDepartmentId) : "";
            if (activeGroup) activeGroup.style.display = "flex";
            if (activeCheckbox) activeCheckbox.checked = Boolean(c.active);
            modal.classList.add("open");
          });
        });
      } catch (err) {
        tbody.innerHTML = `<tr><td colspan="6">${UI.renderAlert("danger", err.message || "Failed to load categories.")}</td></tr>`;
      }
    }

    document.getElementById("open-add-cat-btn").addEventListener("click", () => {
      form.reset();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";
      document.getElementById("cat-edit-id").value = "";
      document.getElementById("cat-modal-title").textContent = "Add Issue Category";
      if (activeGroup) activeGroup.style.display = "none";
      modal.classList.add("open");
    });

    modal.querySelectorAll("[data-close-modal]").forEach((btn) =>
      btn.addEventListener("click", () => modal.classList.remove("open"))
    );

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#cat-name", rules: [{ type: "required" }, { type: "minLength", value: 2 }, { type: "maxLength", value: 120 }] },
        { selector: "#cat-dept", rules: [{ type: "required", message: "Select a default department." }] },
        { selector: "#cat-desc", rules: [{ type: "maxLength", value: 500 }] }
      ]);
      if (!valid) return;

      const editId = document.getElementById("cat-edit-id").value;
      submitBtn.disabled = true;
      submitBtn.textContent = "Saving...";

      try {
        const payload = {
          categoryName: document.getElementById("cat-name").value.trim(),
          description: document.getElementById("cat-desc").value.trim(),
          defaultDepartmentId: Number(deptSelect.value)
        };
        if (editId) {
          payload.active = activeCheckbox ? activeCheckbox.checked : true;
          await Api.admin.updateCategory(editId, payload);
          UI.showToast("Category updated successfully.", "success");
        } else {
          await Api.admin.createCategory(payload);
          UI.showToast("Category created successfully.", "success");
        }
        modal.classList.remove("open");
        await loadAll();
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: {
            categoryName: "#cat-name",
            description: "#cat-desc",
            defaultDepartmentId: "#cat-dept"
          }
        });
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = "Save Category";
      }
    });

    loadAll();
  }

  async function initAdminAnalyticsPage() {
    try {
      const analytics = await Api.admin.getAnalytics();

      const setMetric = (key, val) => {
        const el = document.querySelector(`[data-analytics="${key}"]`);
        if (el) el.textContent = val;
      };
      setMetric("total", String(analytics.totalComplaints ?? 0));
      setMetric("resolved", String(analytics.resolvedOrClosedCount ?? 0));
      setMetric("rate", `${analytics.resolutionRatePercent ?? 0}%`);
      setMetric(
        "rating",
        analytics.averageFeedbackRating !== null && analytics.averageFeedbackRating !== undefined
          ? `${analytics.averageFeedbackRating} / 5`
          : "No ratings"
      );

      renderDistributionBars(
        document.getElementById("analytics-status-bars"),
        analytics.statusDistribution,
        analytics.totalComplaints,
        {
          classResolver: (status) => {
            if (status === "RESOLVED" || status === "CLOSED") return "success";
            if (status === "REJECTED") return "danger";
            if (status === "REOPENED" || status === "UNDER_REVIEW") return "warning";
            return "accent";
          }
        }
      );

      renderDistributionBars(
        document.getElementById("analytics-dept-bars"),
        analytics.departmentDistribution,
        analytics.totalComplaints,
        { classResolver: () => "success" }
      );

      renderDistributionBars(
        document.getElementById("analytics-category-bars"),
        analytics.categoryDistribution,
        analytics.totalComplaints
      );

      renderPriorityBars(
        document.getElementById("analytics-priority-bars"),
        analytics.priorityDistribution
      );
    } catch (err) {
      const content = document.querySelector(".dashboard-content");
      if (content) content.insertAdjacentHTML("afterbegin", UI.renderAlert("danger", err.message || "Failed to load analytics."));
    }
  }

  function initAdminProfilePage(user) {
    if (user) {
      const setVal = (id, val) => {
        const el = document.getElementById(id);
        if (el) el.textContent = val;
      };
      setVal("admin-profile-name", user.fullName || "—");
      setVal("admin-profile-role", UI.ROLE_LABELS[user.role] || user.role);
      setVal("admin-profile-email", user.email || "—");
      setVal("admin-profile-status", user.active ? "Active (Session & CSRF Protected)" : "Inactive");
    }
    UI.initChangePasswordForm("admin-password-form", "admin-password-feedback");
  }

  document.addEventListener("DOMContentLoaded", async () => {
    UI.initDashboardShell("../auth/login.html");
    const user = await UI.requireAuthSession("ADMIN", "../auth/login.html");
    if (!user) return;

    const page = document.body.getAttribute("data-page");
    if (page === "admin-dashboard") initAdminDashboard();
    if (page === "admin-complaints") initAdminComplaintsPage();
    if (page === "admin-details") initAdminComplaintDetails();
    if (page === "admin-officers") initAdminOfficersPage();
    if (page === "admin-departments") initAdminDepartmentsPage();
    if (page === "admin-categories") initAdminCategoriesPage();
    if (page === "admin-analytics") initAdminAnalyticsPage();
    if (page === "admin-notifications") {
      UI.initNotificationsPage({
        listId: "admin-notifications-list",
        markAllBtnId: "admin-mark-all-read",
        paginationId: "admin-notifications-pagination"
      });
    }
    if (page === "admin-profile") initAdminProfilePage(user);
  });
})(window);
