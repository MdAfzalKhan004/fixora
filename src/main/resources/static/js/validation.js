/**
 * Fixora – Reusable Accessible Form Validation Utilities
 */
(function (global) {
  "use strict";

  const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
  const PHONE_REGEX = /^[+0-9\s()-]{7,20}$/;

  function getErrorContainer(input) {
    const group = input.closest(".form-group");
    return group ? group.querySelector(".form-error") : null;
  }

  function setFieldError(input, message) {
    if (!input) return;
    const errorEl = getErrorContainer(input);
    if (message) {
      input.classList.add("is-invalid");
      input.setAttribute("aria-invalid", "true");
      if (errorEl) errorEl.textContent = message;
    } else {
      input.classList.remove("is-invalid");
      input.removeAttribute("aria-invalid");
      if (errorEl) errorEl.textContent = "";
    }
  }

  function clearFormErrors(form) {
    if (!form) return;
    form.querySelectorAll(".is-invalid").forEach((el) => {
      el.classList.remove("is-invalid");
      el.removeAttribute("aria-invalid");
    });
    form.querySelectorAll(".form-error").forEach((el) => {
      el.textContent = "";
    });
  }

  function validateEmail(value) {
    return EMAIL_REGEX.test(String(value || "").trim());
  }

  function validatePhone(value) {
    return PHONE_REGEX.test(String(value || "").trim());
  }

  function validateCoordinate(value, min, max) {
    if (String(value || "").trim() === "") return true; // Optional unless marked required
    const num = Number(value);
    return Number.isFinite(num) && num >= min && num <= max;
  }

  function evaluatePasswordStrength(password) {
    const val = String(password || "");
    let score = 0;
    if (val.length >= 8) score += 1;
    if (/[A-Z]/.test(val)) score += 1;
    if (/[0-9]/.test(val)) score += 1;
    if (/[^A-Za-z0-9]/.test(val)) score += 1;

    if (!val) return { score: 0, label: "Enter at least 8 characters", color: "#E2E8F0", width: "0%" };
    if (score <= 1) return { score: 1, label: "Weak – add numbers and uppercase letters", color: "#D85B55", width: "25%" };
    if (score === 2) return { score: 2, label: "Fair – add a symbol or longer phrase", color: "#D99A28", width: "55%" };
    if (score === 3) return { score: 3, label: "Good password strength", color: "#34B6A4", width: "80%" };
    return { score: 4, label: "Strong password", color: "#21865B", width: "100%" };
  }

  function bindCharCounter(input, counterEl, maxLen) {
    if (!input || !counterEl) return;
    const update = () => {
      const len = input.value.length;
      counterEl.textContent = `${len} / ${maxLen}`;
      counterEl.style.color = len > maxLen ? "#D85B55" : "";
    };
    input.addEventListener("input", update);
    update();
  }

  function validateFieldRules(input, rules) {
    const val = input.type === "checkbox" ? input.checked : String(input.value || "").trim();

    for (const rule of rules) {
      if (rule.type === "required") {
        if ((input.type === "checkbox" && !val) || (input.type !== "checkbox" && val === "")) {
          setFieldError(input, rule.message || "This field is required.");
          return false;
        }
      }
      if (rule.type === "email" && val && !validateEmail(val)) {
        setFieldError(input, rule.message || "Enter a valid email address.");
        return false;
      }
      if (rule.type === "phone" && val && !validatePhone(val)) {
        setFieldError(input, rule.message || "Enter a valid phone number (8–18 digits).");
        return false;
      }
      if (rule.type === "minLength" && val && val.length < rule.value) {
        setFieldError(input, rule.message || `Must be at least ${rule.value} characters.`);
        return false;
      }
      if (rule.type === "maxLength" && val && val.length > rule.value) {
        setFieldError(input, rule.message || `Must not exceed ${rule.value} characters.`);
        return false;
      }
      if (rule.type === "match") {
        const target = typeof rule.target === "function" ? rule.target() : rule.target;
        if (target && val !== String(target.value || "").trim()) {
          setFieldError(input, rule.message || "Values do not match.");
          return false;
        }
      }
      if (rule.type === "coordinate" && val) {
        if (!validateCoordinate(val, rule.min, rule.max)) {
          setFieldError(input, rule.message || `Value must be between ${rule.min} and ${rule.max}.`);
          return false;
        }
      }
    }

    setFieldError(input, "");
    return true;
  }

  function validateFormSchema(form, schema) {
    let valid = true;
    let firstInvalid = null;

    schema.forEach(({ selector, rules }) => {
      const input = form.querySelector(selector);
      if (!input) return;
      const ok = validateFieldRules(input, rules);
      if (!ok) {
        valid = false;
        if (!firstInvalid) firstInvalid = input;
      }
    });

    if (firstInvalid) {
      firstInvalid.focus();
    }
    return valid;
  }

  global.FixoraValidation = {
    setFieldError,
    clearFormErrors,
    validateEmail,
    validatePhone,
    validateCoordinate,
    evaluatePasswordStrength,
    bindCharCounter,
    validateFieldRules,
    validateFormSchema
  };
})(window);
