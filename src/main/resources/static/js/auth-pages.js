// Handles form validation and feedback without retaining credentials in browser storage.
document.addEventListener("DOMContentLoaded", () => {
  const feedback = document.getElementById("auth-feedback");
  const form = document.querySelector("[data-auth-form]");

  function showFeedback(message, kind = "error") {
    if (!feedback) return;
    feedback.textContent = message;
    feedback.dataset.kind = kind;
    feedback.hidden = false;
  }

  function clearFeedback() {
    if (!feedback) return;
    feedback.textContent = "";
    feedback.hidden = true;
    delete feedback.dataset.kind;
  }

  function clearFieldErrors(activeForm) {
    activeForm.querySelectorAll(".field-error").forEach((error) => {
      error.textContent = "";
      error.hidden = true;
    });
    activeForm.querySelectorAll("[aria-invalid='true']").forEach((field) => {
      field.removeAttribute("aria-invalid");
    });
  }

  function showFieldErrors(activeForm, fieldErrors = {}) {
    Object.entries(fieldErrors).forEach(([name, message]) => {
      const field = activeForm.elements.namedItem(name);
      const error = document.getElementById(`${name}-error`);
      if (!field || !error) return;
      field.setAttribute("aria-invalid", "true");
      error.textContent = message;
      error.hidden = false;
    });
  }

  function localValidation(activeForm, kind) {
    const email = activeForm.elements.email;
    const password = activeForm.elements.password;
    const errors = {};

    if (!email.validity.valid) errors.email = "Enter a valid email address.";
    if (!password.value.trim()) errors.password = "Enter your password.";
    else if (password.value.length < 8 || password.value.length > 72) {
      errors.password = "Password must contain between 8 and 72 characters.";
    }

    if (kind === "register") {
      const fullName = activeForm.elements.fullName;
      const confirmation = activeForm.elements.confirmPassword;
      if (!fullName.value.trim()) errors.fullName = "Enter your full name.";
      else if (fullName.value.trim().length > 100) errors.fullName = "Full name cannot exceed 100 characters.";
      if (email.value.length > 150) errors.email = "Email cannot exceed 150 characters.";
      if (confirmation.value !== password.value) errors.confirmPassword = "The passwords do not match.";
    }

    return errors;
  }

  if (form) {
    const kind = form.dataset.authForm;
    const submit = form.querySelector("[type='submit']");
    const defaultLabel = submit.textContent.trim();

    form.addEventListener("input", () => {
      clearFeedback();
      const field = document.activeElement;
      if (field?.name) {
        const error = document.getElementById(`${field.name}-error`);
        if (error) {
          error.textContent = "";
          error.hidden = true;
          field.removeAttribute("aria-invalid");
        }
      }
    });

    // A post-registration return message is informational; registration never creates a session.
    const query = new URLSearchParams(window.location.search);
    if (kind === "login" && query.get("registered") === "1") {
      showFeedback("Your account is ready. Sign in to continue.", "success");
    } else if (kind === "login" && query.get("loggedOut") === "1") {
      showFeedback("You have signed out safely.", "success");
    }

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      clearFeedback();
      clearFieldErrors(form);

      const fieldErrors = localValidation(form, kind);
      if (Object.keys(fieldErrors).length) {
        showFieldErrors(form, fieldErrors);
        form.querySelector("[aria-invalid='true']")?.focus();
        return;
      }

      submit.disabled = true;
      submit.textContent = kind === "login" ? "Signing in…" : "Creating account…";
      form.setAttribute("aria-busy", "true");

      try {
        if (kind === "login") {
          await window.NvpAuthApi.login(form.elements.email.value.trim(), form.elements.password.value);
          window.location.assign("/app.html");
          return;
        }

        const details = {
          fullName: form.elements.fullName.value.trim(),
          email: form.elements.email.value.trim(),
          password: form.elements.password.value
        };
        await window.NvpAuthApi.register(details);
        window.location.assign("/login.html?registered=1");
      } catch (error) {
        showFieldErrors(form, error.details?.fieldErrors || {});
        showFeedback(error.message || "Something went wrong. Please try again.");
      } finally {
        submit.disabled = false;
        submit.textContent = defaultLabel;
        form.removeAttribute("aria-busy");
      }
    });
  }

  const logout = document.querySelector("[data-logout]");
  if (logout) {
    logout.addEventListener("click", async () => {
      clearFeedback();
      logout.disabled = true;
      logout.textContent = "Signing out…";
      try {
        await window.NvpAuthApi.logout();
        window.location.assign("/login.html?loggedOut=1");
      } catch (error) {
        showFeedback(error.message || "Sign out failed. Please try again.");
        logout.disabled = false;
        logout.textContent = "Sign out";
      }
    });
  }
});
