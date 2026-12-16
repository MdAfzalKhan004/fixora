/**
 * Fixora – Centralized REST API, CSRF & Session Integration Layer
 *
 * All authenticated requests use HTTP-only session cookies (`credentials: "include"`).
 * State-changing requests automatically attach the Spring Security CSRF token
 * obtained from GET /api/v1/auth/csrf.
 */
(function (global) {
  "use strict";

  const DEFAULT_CONFIG = {
    baseUrl: "/api/v1",
    timeoutMs: 20000
  };

  const MUTATING_METHODS = new Set(["POST", "PUT", "PATCH", "DELETE"]);

  let csrfCache = null;
  let csrfInFlight = null;

  class ApiError extends Error {
    constructor(message, status, details) {
      super(message);
      this.name = "ApiError";
      this.status = status || 0;
      this.details = details || null;
      this.fieldErrors = (details && details.fieldErrors) || null;
    }
  }

  function buildUrl(path, query) {
    const cleanBase = DEFAULT_CONFIG.baseUrl.replace(/\/+$/, "");
    const cleanPath = path.startsWith("/") ? path : "/" + path;
    const url = new URL(cleanBase + cleanPath, window.location.origin);

    if (query && typeof query === "object") {
      Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== "") {
          url.searchParams.set(key, String(value));
        }
      });
    }
    return url.toString();
  }

  function clearCsrfToken() {
    csrfCache = null;
  }

  async function getCsrfToken(forceRefresh = false) {
    if (csrfCache && !forceRefresh) {
      return csrfCache;
    }
    if (csrfInFlight && !forceRefresh) {
      return csrfInFlight;
    }

    csrfInFlight = (async () => {
      const response = await fetch(buildUrl("/auth/csrf"), {
        method: "GET",
        headers: { Accept: "application/json" },
        credentials: "include"
      });
      if (!response.ok) {
        throw new ApiError("Unable to initialize security token.", response.status);
      }
      const data = await response.json();
      if (!data || !data.token) {
        throw new ApiError("Invalid security token response from server.", 500);
      }
      csrfCache = {
        token: data.token,
        headerName: data.headerName || "X-CSRF-TOKEN",
        parameterName: data.parameterName || "_csrf"
      };
      return csrfCache;
    })();

    try {
      return await csrfInFlight;
    } finally {
      csrfInFlight = null;
    }
  }

  async function request(method, path, options = {}) {
    const upperMethod = String(method || "GET").toUpperCase();
    const needsCsrf = MUTATING_METHODS.has(upperMethod) && !options.skipCsrf;

    let csrf = null;
    if (needsCsrf) {
      csrf = await getCsrfToken(Boolean(options.forceCsrfRefresh));
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), options.timeoutMs || DEFAULT_CONFIG.timeoutMs);

    const headers = new Headers(options.headers || {});
    if (!options.isMultipart && options.body !== undefined && !headers.has("Content-Type")) {
      headers.set("Content-Type", "application/json");
    }
    headers.set("Accept", "application/json");
    if (csrf) {
      headers.set(csrf.headerName, csrf.token);
    }

    const fetchOptions = {
      method: upperMethod,
      headers,
      credentials: "include",
      signal: controller.signal
    };

    if (options.body !== undefined) {
      fetchOptions.body = options.isMultipart ? options.body : JSON.stringify(options.body);
    }

    try {
      const response = await fetch(buildUrl(path, options.query), fetchOptions);
      const contentType = response.headers.get("content-type") || "";
      const payload = contentType.includes("application/json")
        ? await response.json().catch(() => null)
        : await response.text().catch(() => null);

      if (!response.ok) {
        // Retry once with a fresh CSRF token if a mutating request failed with 403
        if (response.status === 403 && needsCsrf && !options._csrfRetried) {
          clearCsrfToken();
          return request(upperMethod, path, {
            ...options,
            forceCsrfRefresh: true,
            _csrfRetried: true
          });
        }

        if (response.status === 401) {
          clearCsrfToken();
        }

        const message =
          (payload && typeof payload === "object" && (payload.message || payload.error)) ||
          (typeof payload === "string" && payload.trim()) ||
          `Request failed with status ${response.status}`;
        throw new ApiError(message, response.status, typeof payload === "object" ? payload : null);
      }

      return payload;
    } catch (err) {
      if (err instanceof ApiError) throw err;
      if (err.name === "AbortError") {
        throw new ApiError("The server took too long to respond. Please try again.", 408);
      }
      throw new ApiError("Unable to connect to the Fixora server. Please verify the application is running.", 0, {
        originalError: err.message
      });
    } finally {
      clearTimeout(timer);
    }
  }

  const FixoraApi = {
    config: DEFAULT_CONFIG,
    ApiError,
    clearCsrfToken,
    getCsrfToken,

    get(path, query, options = {}) {
      return request("GET", path, { ...options, query });
    },

    post(path, body, options = {}) {
      return request("POST", path, { ...options, body });
    },

    patch(path, body, options = {}) {
      return request("PATCH", path, { ...options, body });
    },

    put(path, body, options = {}) {
      return request("PUT", path, { ...options, body });
    },

    del(path, options = {}) {
      return request("DELETE", path, options);
    },

    uploadMultipart(path, formData, method = "POST", options = {}) {
      return request(method, path, { ...options, body: formData, isMultipart: true });
    },

    auth: {
      csrf: () => getCsrfToken(true),
      register: (payload) => FixoraApi.post("/auth/register", payload),
      login: async (payload) => {
        const user = await FixoraApi.post("/auth/login", payload);
        clearCsrfToken();
        await getCsrfToken(true).catch(() => null);
        return user;
      },
      logout: async () => {
        try {
          return await FixoraApi.post("/auth/logout", {});
        } finally {
          clearCsrfToken();
        }
      },
      me: () => FixoraApi.get("/auth/me"),
      changePassword: (payload) => FixoraApi.post("/auth/change-password", payload)
    },

    public: {
      getStats: () => FixoraApi.get("/public/stats"),
      getCategories: () => FixoraApi.get("/public/categories"),
      getIssues: (params) => FixoraApi.get("/public/issues", params),
      getIssueById: (id) => FixoraApi.get(`/public/issues/${encodeURIComponent(id)}`)
    },

    citizen: {
      getDashboard: () => FixoraApi.get("/citizen/dashboard"),
      getComplaints: (params) => FixoraApi.get("/citizen/complaints", params),
      getComplaintById: (id) => FixoraApi.get(`/citizen/complaints/${encodeURIComponent(id)}`),
      createComplaint: (formData) => FixoraApi.uploadMultipart("/citizen/complaints", formData),
      reopenComplaint: (id, payload) =>
        FixoraApi.post(`/citizen/complaints/${encodeURIComponent(id)}/reopen`, payload),
      closeComplaint: (id, payload) =>
        FixoraApi.post(`/citizen/complaints/${encodeURIComponent(id)}/close`, payload || {}),
      submitFeedback: (id, payload) =>
        FixoraApi.post(`/citizen/complaints/${encodeURIComponent(id)}/feedback`, payload),
      getProfile: () => FixoraApi.get("/citizen/profile"),
      updateProfile: (payload) => FixoraApi.patch("/citizen/profile", payload)
    },

    admin: {
      getDashboard: () => FixoraApi.get("/admin/dashboard"),
      getComplaints: (params) => FixoraApi.get("/admin/complaints", params),
      getComplaintById: (id) => FixoraApi.get(`/admin/complaints/${encodeURIComponent(id)}`),
      updateComplaintStatus: (id, payload) =>
        FixoraApi.patch(`/admin/complaints/${encodeURIComponent(id)}/status`, payload),
      assignComplaint: (id, payload) =>
        FixoraApi.post(`/admin/complaints/${encodeURIComponent(id)}/assign`, payload),
      getOfficers: () => FixoraApi.get("/admin/officers"),
      createOfficer: (payload) => FixoraApi.post("/admin/officers", payload),
      updateOfficer: (id, payload) => FixoraApi.patch(`/admin/officers/${encodeURIComponent(id)}`, payload),
      getDepartments: () => FixoraApi.get("/admin/departments"),
      createDepartment: (payload) => FixoraApi.post("/admin/departments", payload),
      updateDepartment: (id, payload) =>
        FixoraApi.patch(`/admin/departments/${encodeURIComponent(id)}`, payload),
      getCategories: () => FixoraApi.get("/admin/categories"),
      createCategory: (payload) => FixoraApi.post("/admin/categories", payload),
      updateCategory: (id, payload) =>
        FixoraApi.patch(`/admin/categories/${encodeURIComponent(id)}`, payload),
      getAnalytics: () => FixoraApi.get("/admin/analytics")
    },

    officer: {
      getDashboard: () => FixoraApi.get("/officer/dashboard"),
      getComplaints: (params) => FixoraApi.get("/officer/complaints", params),
      getComplaintById: (id) => FixoraApi.get(`/officer/complaints/${encodeURIComponent(id)}`),
      updateComplaintStatus: (id, payload) =>
        FixoraApi.patch(`/officer/complaints/${encodeURIComponent(id)}/status`, payload),
      addProgressUpdate: (id, payload) => {
        const path = `/officer/complaints/${encodeURIComponent(id)}/updates`;
        if (payload instanceof FormData) {
          return FixoraApi.uploadMultipart(path, payload);
        }
        return FixoraApi.post(path, payload);
      },
      getProfile: () => FixoraApi.get("/officer/profile"),
      updateProfile: (payload) => FixoraApi.patch("/officer/profile", payload)
    },

    notifications: {
      list: (params) => FixoraApi.get("/notifications", params),
      markRead: (id) => FixoraApi.patch(`/notifications/${encodeURIComponent(id)}/read`, {}),
      markAllRead: () => FixoraApi.patch("/notifications/read-all", {})
    },

    ai: {
      analyze: (payload) => FixoraApi.post("/ai/analyze", payload)
    }
  };

  global.FixoraApi = FixoraApi;
})(window);
