/**
 * Fixora – Authentication Pages (Login, Citizen Registration & Mandatory Password Change)
 */
(function (global) {
  "use strict";

  const Api = global.FixoraApi;
  const Validate = global.FixoraValidation;
  const UI = global.FixoraUI;

  function initPasswordToggles() {
    document.querySelectorAll("[data-toggle-password]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const targetId = btn.getAttribute("data-toggle-password");
        const input = document.getElementById(targetId);
        if (!input) return;
        const isPassword = input.type === "password";
        input.type = isPassword ? "text" : "password";
        btn.setAttribute("aria-label", isPassword ? "Hide password" : "Show password");
        btn.setAttribute("aria-pressed", String(isPassword));
      });
    });
  }

  async function redirectIfAlreadyAuthenticated() {
    try {
      let user = await Api.auth.me();
      if (!user || !user.role) return;
      if (user.mustChangePassword) {
        user = await UI.openMandatoryPasswordModal(user, "login.html");
      }
      window.location.replace(UI.getDashboardUrl(user.role, "../"));
    } catch (_) {
      // Anonymous visitor – remain on login/register page
    }
  }

  function initLoginPage() {
    const form = document.getElementById("login-form");
    if (!form || !Validate) return;

    const feedback = document.getElementById("login-feedback");
    const forgotTrigger = document.getElementById("forgot-password-link");
    const submitBtn = document.getElementById("login-submit-btn") || form.querySelector("button[type='submit']");

    const params = new URLSearchParams(window.location.search);
    if (feedback) {
      if (params.get("registered") === "1") {
        feedback.innerHTML = UI.renderAlert("success", "Citizen account created successfully. Please sign in with your credentials.");
      } else if (params.get("reason") === "auth_required") {
        feedback.innerHTML = UI.renderAlert("info", "Please sign in to access your Fixora portal.");
      } else if (params.get("reason") === "session_expired") {
        feedback.innerHTML = UI.renderAlert("warning", "Your session expired. Please sign in again.");
      }
    }

    redirectIfAlreadyAuthenticated();

    if (forgotTrigger) {
      forgotTrigger.addEventListener("click", (e) => {
        e.preventDefault();
        UI.openConfirmDialog({
          title: "Password Assistance",
          message:
            "Please contact your Municipal Portal Administrator if your Citizen or Officer account requires a password reset.",
          confirmLabel: "Understood",
          confirmVariant: "btn-primary"
        });
      });
    }

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#login-email", rules: [{ type: "required", message: "Email address is required." }, { type: "email" }] },
        { selector: "#login-password", rules: [{ type: "required", message: "Password is required." }] }
      ]);

      if (!valid) {
        if (feedback) {
          feedback.innerHTML = UI.renderAlert("danger", "Please enter a valid email address and password.");
        }
        return;
      }

      const email = form.querySelector("#login-email").value.trim();
      const password = form.querySelector("#login-password").value;

      if (submitBtn) {
        submitBtn.disabled = true;
        submitBtn.textContent = "Signing In...";
      }

      try {
        await Api.auth.login({ email, password });
        let user = await Api.auth.me();

        if (user.mustChangePassword) {
          user = await UI.openMandatoryPasswordModal(user, "login.html");
        }

        UI.showToast(`Signed in as ${user.fullName}.`, "success");
        window.location.replace(UI.getDashboardUrl(user.role, "../"));
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: {
            email: "#login-email",
            password: "#login-password"
          }
        });
      } finally {
        if (submitBtn) {
          submitBtn.disabled = false;
          submitBtn.textContent = "Sign In";
        }
      }
    });
  }

  function initRegisterPage() {
    const form = document.getElementById("register-form");
    if (!form || !Validate) return;

    const feedback = document.getElementById("register-feedback");
    const passwordInput = document.getElementById("reg-password");
    const confirmInput = document.getElementById("reg-confirm-password");
    const meterFill = document.getElementById("password-meter-fill");
    const meterText = document.getElementById("password-meter-text");
    const submitBtn = form.querySelector("button[type='submit']");

    if (passwordInput && meterFill && meterText) {
      passwordInput.addEventListener("input", () => {
        const result = Validate.evaluatePasswordStrength(passwordInput.value);
        meterFill.style.width = result.width;
        meterFill.style.backgroundColor = result.color;
        meterText.textContent = result.label;
      });
    }

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      Validate.clearFormErrors(form);
      if (feedback) feedback.innerHTML = "";

      const valid = Validate.validateFormSchema(form, [
        { selector: "#reg-name", rules: [{ type: "required", message: "Full name is required." }, { type: "minLength", value: 3 }, { type: "maxLength", value: 120 }] },
        { selector: "#reg-email", rules: [{ type: "required", message: "Email address is required." }, { type: "email" }] },
        { selector: "#reg-phone", rules: [{ type: "required", message: "Phone number is required." }, { type: "phone", message: "Enter a valid phone number (7–20 characters)." }] },
        { selector: "#reg-password", rules: [{ type: "required", message: "Password is required." }, { type: "minLength", value: 8, message: "Use at least 8 characters." }, { type: "maxLength", value: 100 }] },
        { selector: "#reg-confirm-password", rules: [{ type: "required", message: "Please confirm your password." }, { type: "match", target: () => passwordInput, message: "Passwords do not match." }] },
        { selector: "#reg-terms", rules: [{ type: "required", message: "You must accept the Citizen Terms & Privacy Policy." }] }
      ]);

      if (!valid) {
        if (feedback) {
          feedback.innerHTML = UI.renderAlert("danger", "Please fix the highlighted errors in the registration form.");
        }
        return;
      }

      if (submitBtn) {
        submitBtn.disabled = true;
        submitBtn.textContent = "Creating Account...";
      }

      try {
        await Api.auth.register({
          fullName: form.querySelector("#reg-name").value.trim(),
          email: form.querySelector("#reg-email").value.trim(),
          phone: form.querySelector("#reg-phone").value.trim(),
          password: passwordInput.value
        });

        if (feedback) {
          feedback.innerHTML = `
            <div class="alert alert-success" role="status">
              <div>
                <strong>Citizen Account Created!</strong> Redirecting you to the login page...
                <a href="login.html?registered=1" style="font-weight:700;text-decoration:underline;margin-left:0.35rem;">Sign In Now</a>
              </div>
            </div>
          `;
        }
        UI.showToast("Citizen account registered successfully!", "success");
        form.reset();
        if (meterFill && meterText) {
          meterFill.style.width = "0%";
          meterText.textContent = "Enter at least 8 characters";
        }
        setTimeout(() => {
          window.location.href = "login.html?registered=1";
        }, 1200);
      } catch (err) {
        UI.applyApiError(err, {
          form,
          feedbackEl: feedback,
          fieldMap: {
            fullName: "#reg-name",
            email: "#reg-email",
            phone: "#reg-phone",
            password: "#reg-password"
          }
        });
      } finally {
        if (submitBtn) {
          submitBtn.disabled = false;
          submitBtn.textContent = "Create Citizen Account";
        }
      }
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    initPasswordToggles();
    const page = document.body.getAttribute("data-page");
    if (page === "login") initLoginPage();
    if (page === "register") initRegisterPage();
  });
})(window);
