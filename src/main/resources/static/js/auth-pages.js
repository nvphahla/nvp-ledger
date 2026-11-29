// Handles form validation and feedback without retaining credentials in browser storage.
document.addEventListener("DOMContentLoaded", () => { // wait for the html to be ready first
  const feedback = document.getElementById("auth-feedback"); // the message box at the top of the form
  const form = document.querySelector("[data-auth-form]"); // works for both login and register, data-auth-form says which

  // shows a message in the feedback box, kind is "error" by default or "success", the css can style off data-kind
  function showFeedback(message, kind = "error") {
    if (!feedback) return; // some pages might not have the box
    feedback.textContent = message;
    feedback.dataset.kind = kind;
    feedback.hidden = false;
  }

  function clearFeedback() {
    if (!feedback) return;
    feedback.textContent = "";
    feedback.hidden = true;
    delete feedback.dataset.kind; // removes the data-kind attribute completely
  }

  // wipes every field error and the red invalid state before a new check
  function clearFieldErrors(activeForm) {
    activeForm.querySelectorAll(".field-error").forEach((error) => {
      error.textContent = "";
      error.hidden = true;
    });
    activeForm.querySelectorAll("[aria-invalid='true']").forEach((field) => {
      field.removeAttribute("aria-invalid");
    });
  }

  // fieldErrors looks like { email: "message", password: "message" }
  function showFieldErrors(activeForm, fieldErrors = {}) {
    Object.entries(fieldErrors).forEach(([name, message]) => {
      const field = activeForm.elements.namedItem(name); // finds the input by its name attribute
      const error = document.getElementById(`${name}-error`); // each input has an error span with id like email-error
      if (!field || !error) return; // skip if the server sent a field we don't have on screen
      field.setAttribute("aria-invalid", "true"); // tells screen readers and lets the css turn the border red
      error.textContent = message;
      error.hidden = false;
    });
  }

  // checks the form in the browser before anything goes to the server, kind is "login" or "register"
  function localValidation(activeForm, kind) {
    const email = activeForm.elements.email;
    const password = activeForm.elements.password;
    const errors = {};

    if (!email.validity.valid) errors.email = "Enter a valid email address."; // the browser's own email check from type="email"
    if (!password.value.trim()) errors.password = "Enter your password."; // trim so a password of just spaces counts as empty
    // 72 is the max because BCrypt ignores anything past 72 bytes
    else if (password.value.length < 8 || password.value.length > 72
        || (kind === "register" && new TextEncoder().encode(password.value).length > 72)) { // emojis and accents take more than 1 byte each so length alone isn't enough
      errors.password = kind === "register"
        ? "Password must contain 8 to 72 characters and no more than 72 UTF-8 bytes."
        : "Password must contain between 8 and 72 characters.";
    }

    // extra checks only on the register form
    if (kind === "register") {
      const fullName = activeForm.elements.fullName;
      const confirmation = activeForm.elements.confirmPassword;
      if (!fullName.value.trim()) errors.fullName = "Enter your full name.";
      else if (fullName.value.trim().length > 100) errors.fullName = "Full name cannot exceed 100 characters."; // matches VARCHAR(100) in the database
      if (email.value.length > 150) errors.email = "Email cannot exceed 150 characters."; // matches VARCHAR(150)
      if (confirmation.value !== password.value) errors.confirmPassword = "The passwords do not match.";
    }

    return errors; // empty object means everything passed
  }

  if (form) { // everything below only runs on pages that actually have the form
    const kind = form.dataset.authForm; // "login" or "register"
    const submit = form.querySelector("[type='submit']");
    const defaultLabel = submit.textContent.trim(); // saved so we can put the label back after loading

    // as soon as the user types, clear the old messages
    form.addEventListener("input", () => {
      clearFeedback();
      const field = document.activeElement; // the input they're typing in
      if (field?.name) { // ?. in case nothing useful is focused
        const error = document.getElementById(`${field.name}-error`);
        if (error) {
          // only clears the error for this one field, the others stay until fixed
          error.textContent = "";
          error.hidden = true;
          field.removeAttribute("aria-invalid");
        }
      }
    });

    // A post-registration return message is informational; registration never creates a session.
    // other pages redirect here with a query param like ?registered=1 so we can show a message
    const query = new URLSearchParams(window.location.search);
    if (kind === "login" && query.get("registered") === "1") {
      showFeedback("Your account is ready. Sign in to continue.", "success");
    } else if (kind === "login" && query.get("loggedOut") === "1") {
      showFeedback("You have signed out safely.", "success"); // this is the one the admin page sends
    } else if (kind === "login" && query.get("passwordChanged") === "1") {
      showFeedback("Your password has changed. Sign in with your new password.", "success");
    } else if (kind === "login" && query.get("sessionExpired") === "1") {
      showFeedback("Your session has expired. Sign in again to continue."); // no kind so it shows as an error
    }

    form.addEventListener("submit", async (event) => {
      event.preventDefault(); // stops the normal page reload so we can use fetch instead
      clearFeedback();
      clearFieldErrors(form);

      const fieldErrors = localValidation(form, kind);
      if (Object.keys(fieldErrors).length) { // any keys means something failed
        showFieldErrors(form, fieldErrors);
        form.querySelector("[aria-invalid='true']")?.focus(); // jump to the first bad field
        return; // stop here, nothing gets sent
      }

      // lock the form while the request is running
      submit.disabled = true; // stops double submits
      submit.textContent = kind === "login" ? "Signing in…" : "Creating account…";
      form.setAttribute("aria-busy", "true"); // lets screen readers know it's working

      try {
        if (kind === "login") {
          await window.NvpAuthApi.login(form.elements.email.value.trim(), form.elements.password.value); // password isn't trimmed on purpose, spaces could be part of it
          window.location.assign("/app.html"); // success, go to the dashboard
          return; // finally below still runs after this return
        }

        // register path
        const details = {
          fullName: form.elements.fullName.value.trim(),
          email: form.elements.email.value.trim(),
          password: form.elements.password.value
        };
        await window.NvpAuthApi.register(details);
        window.location.assign("/login.html?registered=1"); // sends them to login rather than signing them in automatically
      } catch (error) {
        showFieldErrors(form, error.details?.fieldErrors || {}); // field level errors from the backend, like email already registered
        showFeedback(error.message || "Something went wrong. Please try again."); // plus the general message
      } finally {
        // runs on success and failure, puts the form back to normal
        submit.disabled = false;
        submit.textContent = defaultLabel;
        form.removeAttribute("aria-busy");
      }
    });
  }

  // sign out button, only exists on some pages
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
        showFeedback(error.message || "Sign out failed. Please try again."); // show the error and let them try again
        logout.disabled = false;
        logout.textContent = "Sign out";
      }
    });
  }
});
