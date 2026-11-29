// shared script for the logged in pages, it runs on every one of them and picks what to start from data-management-page
// uses the session cookie, the csrf helper and the rest api, all through window.NvpAuthApi from auth-api.js
document.addEventListener("DOMContentLoaded", () => {

  // ---- shared elements and state ----
  const page = document.body.dataset.managementPage; // transactions, categories, budgets or settings
  const sidebar = document.getElementById("app-sidebar");
  const adminNav = document.getElementById("admin-nav");
  const main = document.getElementById("management-main");
  const mobileHeader = document.querySelector(".mobile-app-header");
  const menuButton = document.getElementById("sidebar-toggle");
  const scrim = document.getElementById("app-scrim"); // dark overlay behind the open mobile menu
  const feedback = document.getElementById("page-feedback");
  const name = document.getElementById("account-name");
  const email = document.getElementById("account-email");
  const avatar = document.getElementById("account-avatar");
  const signout = document.querySelector("[data-signout]");
  const mobileViewport = window.matchMedia("(max-width: 767px)"); // same breakpoint as the css

  // Reveal the admin link only after the backend confirms this session's role
  window.NvpAuthApi.canAccessAdmin().then((allowed) => {
    if (adminNav) adminNav.hidden = !allowed;
  }).catch(() => { if (adminNav) adminNav.hidden = true; });
  const money = new Intl.NumberFormat("en-ZA", {
    style: "currency",
    currency: "ZAR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
  let preferredDateFormat = "DD MMM YYYY"; // replaced by the saved preference once it loads
  let categories = []; // shared by the transactions, categories and budgets screens
  let focusAfterDialog = null; // the button that opened a dialog, so focus goes back to it on close

  // ---- small helpers ----

  // true only for a whole number above zero, accepts a number or a numeric string
  function isValidCategoryId(value) {
    const id = typeof value === "number"
      ? value
      : typeof value === "string" && value.trim() !== "" ? Number(value) : NaN;
    return Number.isInteger(id) && id > 0;
  }

  // page level message at the top, empty text hides it
  function showFeedback(message, kind = "success") {
    feedback.textContent = message || "";
    feedback.dataset.kind = kind;
    feedback.hidden = !message;
  }

  // every api call goes through here, the helper adds the csrf header and throws on errors
  async function requestJson(url, options = {}) {
    return window.NvpAuthApi.request(url, options);
  }

  // ---- sidebar menu (mobile) ----

  // opens or closes the menu, inert stops tabbing into whatever is hidden behind it
  function setMenuOpen(open, restoreFocus = false) {
    sidebar.dataset.open = String(open);
    const hidden = mobileViewport.matches && !open;
    sidebar.inert = hidden;
    sidebar.setAttribute("aria-hidden", String(hidden));
    mobileHeader.inert = mobileViewport.matches && open;
    main.inert = mobileViewport.matches && open;
    menuButton.setAttribute("aria-expanded", String(open));
    menuButton.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
    scrim.hidden = !open || !mobileViewport.matches;
    if (open && mobileViewport.matches) sidebar.querySelector("a[href]")?.focus();
    if (!open && restoreFocus && mobileViewport.matches) menuButton.focus();
  }

  // desktop shows the sidebar all the time, mobile starts with it closed
  function syncMenu() {
    setMenuOpen(!mobileViewport.matches);
    if (!mobileViewport.matches) {
      menuButton.setAttribute("aria-expanded", "false");
      mobileHeader.inert = false;
      main.inert = false;
      scrim.hidden = true;
    }
  }

  menuButton.addEventListener("click", () => setMenuOpen(menuButton.getAttribute("aria-expanded") !== "true"));
  scrim.addEventListener("click", () => setMenuOpen(false, true));
  sidebar.addEventListener("click", (event) => {
    if (event.target.closest("a[href]") && mobileViewport.matches) setMenuOpen(false); // close after picking a page
  });
  mobileViewport.addEventListener("change", syncMenu);
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && mobileViewport.matches && menuButton.getAttribute("aria-expanded") === "true") {
      setMenuOpen(false, true);
    }
  });
  syncMenu();

  // ---- dialogs ----

  // every dialog gets the same behaviour, busy dialogs can't be closed while a save is running
  document.querySelectorAll("dialog.management-dialog").forEach((dialog) => {
    dialog.addEventListener("click", (event) => {
      if (event.target === dialog && dialog.dataset.busy !== "true") dialog.close(); // click on the backdrop
    });
    dialog.addEventListener("cancel", (event) => {
      if (dialog.dataset.busy === "true") event.preventDefault(); // blocks Escape while saving
    });
    dialog.addEventListener("close", () => {
      document.body.classList.remove("transaction-modal-open");
      if (focusAfterDialog instanceof HTMLElement) focusAfterDialog.focus();
    });
    dialog.querySelectorAll("[data-close-dialog]").forEach((button) => button.addEventListener("click", () => {
      if (dialog.dataset.busy !== "true") dialog.close();
    }));
  });

  // disables every control while a request runs and puts each one back how it was afterwards
  function setDialogBusy(dialog, busy) {
    const controls = dialog.querySelectorAll("button, input, select, textarea");
    if (busy) {
      dialog.dataset.busy = "true";
      dialog.querySelector("form")?.setAttribute("aria-busy", "true");
      controls.forEach((control) => {
        control.dataset.disabledBeforeBusy = String(control.disabled); // remembers the old state
        control.disabled = true;
      });
      return;
    }
    controls.forEach((control) => {
      if (control.dataset.disabledBeforeBusy === "true" || control.dataset.disabledBeforeBusy === "false") {
        control.disabled = control.dataset.disabledBeforeBusy === "true";
        delete control.dataset.disabledBeforeBusy;
      }
    });
    delete dialog.dataset.busy;
    dialog.querySelector("form")?.removeAttribute("aria-busy");
  }

  function openDialog(dialog, trigger) {
    focusAfterDialog = trigger || document.activeElement;
    dialog.showModal();
    document.body.classList.add("transaction-modal-open");
    dialog.querySelector("input:not([type=hidden]), select")?.focus();
  }

  // ---- account details in the sidebar ----

  // fills the name, email and first letter, ignores a response that is missing either
  function setAccount(currentUser) {
    if (!currentUser?.fullName || !currentUser?.email) return;
    name.textContent = currentUser.fullName;
    email.textContent = currentUser.email;
    avatar.textContent = currentUser.fullName.trim().charAt(0).toLocaleUpperCase() || "•";
  }

  // the dashboard is the existing authenticated source for a user's display identity
  requestJson("/api/dashboard").then((response) => setAccount(response?.currentUser)).catch(() => {
    if (!feedback.hidden) return; // a page message is already showing, leave it alone
    name.textContent = "Account unavailable";
    email.textContent = "";
  });

  // every page except settings needs the saved date format (settings loads it itself)
  if (page !== "settings") {
    requestJson("/api/users/me/preferences").then((preferences) => {
      if (["DD MMM YYYY", "DD/MM/YYYY", "YYYY-MM-DD"].includes(preferences?.dateFormat)) {
        preferredDateFormat = preferences.dateFormat;
      }
    }).catch(() => { /* no preference response keeps the default date display */ });
  }

  signout.addEventListener("click", async () => {
    const label = signout.querySelector("span");
    signout.disabled = true;
    label.textContent = "Signing out…";
    try {
      await window.NvpAuthApi.logout();
      window.location.assign("/login.html?loggedOut=1");
    } catch (error) {
      showFeedback(error.message || "Sign out failed. Please try again.", "error");
      signout.disabled = false;
      label.textContent = "Sign out";
    }
  });

  // ---- shared data and formatting ----

  // loads the user's categories and keeps only well formed ones
  async function loadCategories() {
    const result = await requestJson("/api/categories");
    if (!Array.isArray(result)) throw new Error("Category information could not be read.");
    categories = result.filter((category) => isValidCategoryId(category?.id)
      && typeof category.categoryName === "string"
      && ["INCOME", "EXPENSE"].includes(category.categoryType));
    return categories;
  }

  // turns the api's yyyy-mm-dd into whichever format the user chose, UTC so the day never shifts
  function formatDate(value) {
    if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return "Date unavailable";
    const date = new Date(`${value}T00:00:00Z`);
    if (Number.isNaN(date.valueOf())) return "Date unavailable";
    if (preferredDateFormat === "DD/MM/YYYY") {
      return `${String(date.getUTCDate()).padStart(2, "0")}/${String(date.getUTCMonth() + 1).padStart(2, "0")}/${date.getUTCFullYear()}`;
    }
    if (preferredDateFormat === "YYYY-MM-DD") return value;
    return new Intl.DateTimeFormat("en-ZA", {
      day: "numeric",
      month: "short",
      year: "numeric",
      timeZone: "UTC"
    }).format(date);
  }

  // today as yyyy-mm-dd in the user's own timezone (toISOString would give the UTC day)
  function localToday() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
  }

  function localMonth() {
    return localToday().slice(0, 7); // yyyy-mm, what a month input uses
  }

  // "2026-11" becomes "November 2026"
  function monthLabel(value) {
    const [year, month] = value.split("-").map(Number);
    return new Intl.DateTimeFormat("en-ZA", { month: "long", year: "numeric", timeZone: "UTC" })
      .format(new Date(Date.UTC(year, month - 1, 1)));
  }

  // ---- form errors ----

  // shows or clears one field's message, the message box is found through data-error-for
  function setFormError(form, field, message) {
    const target = form.querySelector(`[data-error-for="${field}"]`);
    const control = form.elements.namedItem(field);
    if (target) target.textContent = message || "";
    if (control && "setAttribute" in control) {
      if (message) {
        control.setAttribute("aria-invalid", "true");
        if (target?.id) control.setAttribute("aria-describedby", target.id); // screen readers read the error with the field
      } else {
        control.removeAttribute("aria-invalid");
        if (target?.id && control.getAttribute("aria-describedby") === target.id) {
          control.removeAttribute("aria-describedby");
        }
      }
    }
  }

  function clearFormErrors(form) {
    form.querySelectorAll("[data-error-for]").forEach((node) => { node.textContent = ""; });
    form.querySelectorAll("[aria-invalid='true']").forEach((node) => node.removeAttribute("aria-invalid"));
    form.querySelectorAll("[aria-describedby]").forEach((control) => {
      const describedBy = control.getAttribute("aria-describedby");
      const linkedError = [...form.querySelectorAll("[data-error-for]")].find((node) => node.id === describedBy);
      if (linkedError) control.removeAttribute("aria-describedby");
    });
    const message = form.querySelector(".dialog-feedback");
    if (message) { message.textContent = ""; message.hidden = true; }
  }

  // typing in or changing any field clears the form message and that field's own error
  function bindFormFeedback(form) {
    const clearFieldFeedback = (event) => {
      showFormFeedback(form, "");
      if (event.target instanceof HTMLElement && event.target.name) {
        setFormError(form, event.target.name, "");
      }
    };
    form.addEventListener("input", clearFieldFeedback);
    form.addEventListener("change", clearFieldFeedback);
  }

  // the message at the bottom of a dialog form
  function showFormFeedback(form, message) {
    const target = form.querySelector(".dialog-feedback");
    if (target) { target.textContent = message || ""; target.hidden = !message; }
  }

  // puts the server's fieldErrors (from the 400 response) next to the matching fields
  function showServerFieldErrors(form, errors = {}) {
    Object.entries(errors).forEach(([field, message]) => {
      if (form.querySelector(`[data-error-for="${field}"]`)) setFormError(form, field, message);
    });
  }

  // reads a month input (yyyy-mm) into { year, month }, throws if it isn't a real month
  function attachPeriodRange(periodInput) {
    const [year, month] = periodInput.value.split("-").map(Number);
    if (!Number.isInteger(year) || !Number.isInteger(month) || month < 1 || month > 12) {
      throw new Error("Choose a valid month and year.");
    }
    return { year, month };
  }

  // ---- start the screen for this page ----
  if (page === "transactions") initializeTransactions();
  if (page === "categories") initializeCategories();
  if (page === "budgets") initializeBudgets();
  if (page === "settings") initializeSettings();

  // ===================== settings page =====================
  async function initializeSettings() {
    const profileForm = document.getElementById("profile-settings-form");
    const passwordForm = document.getElementById("password-settings-form");
    const notificationForm = document.getElementById("notification-settings-form");
    const displayForm = document.getElementById("display-settings-form");
    const profileFeedback = document.getElementById("profile-feedback");
    const passwordFeedback = document.getElementById("password-feedback");
    const notificationsFeedback = document.getElementById("notifications-feedback");
    const displayFeedback = document.getElementById("display-feedback");
    const submitButtons = [profileForm, passwordForm, notificationForm, displayForm]
      .map((form) => form.querySelector("button[type='submit']")); // 0 profile, 1 password, 2 notifications, 3 display
    const retrySettings = document.getElementById("settings-retry");
    const passwordVisibilityButtons = [...passwordForm.querySelectorAll("[data-password-toggle]")];

    // Each eye button controls only its own field and never reads or stores the password value
    function setPasswordVisibility(button, input, visible) {
      input.type = visible ? "text" : "password";
      button.setAttribute("aria-pressed", String(visible));
      button.setAttribute("aria-label", `${visible ? "Hide" : "Show"} ${button.dataset.passwordLabel}`);
      button.querySelector("[data-eye-visible]").hidden = visible;
      button.querySelector("[data-eye-hidden]").hidden = !visible;
    }

    passwordVisibilityButtons.forEach((button) => {
      const input = document.getElementById(button.dataset.passwordToggle);
      button.addEventListener("click", () => setPasswordVisibility(button, input, input.type === "password"));
    });

    // Successful form reset also returns every password field to its hidden state
    passwordForm.addEventListener("reset", () => {
      passwordVisibilityButtons.forEach((button) => {
        const input = document.getElementById(button.dataset.passwordToggle);
        setPasswordVisibility(button, input, false);
      });
    });

    submitButtons.forEach((button) => { button.disabled = true; }); // stay off until the settings have loaded
    retrySettings.addEventListener("click", () => window.location.reload());
    let loadedPreferences = { budgetAlertsEnabled: true, transactionAlertsEnabled: true, dateFormat: "DD MMM YYYY" };

    // message under one of the four forms
    function feedbackFor(target, message, kind = "success") {
      target.textContent = message || "";
      target.dataset.kind = kind;
      target.hidden = !message;
    }

    // shared save routine, disables the button, runs the request and reports back { ok, result }
    async function submit(form, button, feedbackTarget, operation, successMessage) {
      if (button.disabled) return;
      feedbackFor(feedbackTarget, "");
      button.disabled = true;
      const original = button.textContent;
      button.textContent = "Saving…";
      try {
        const result = await operation();
        feedbackFor(feedbackTarget, successMessage);
        return { ok: true, result };
      } catch (error) {
        feedbackFor(feedbackTarget, error.message || "Your changes could not be saved.", "error");
        return { ok: false, result: null };
      } finally {
        button.disabled = false;
        button.textContent = original;
      }
    }

    // both preference forms send the whole object, so each one only overrides its own fields
    function preferencesPayload(overrides = {}) {
      return { ...loadedPreferences, ...overrides };
    }

    // load the profile and the preferences together, give up on the page if either fails
    try {
      const [profile, preferences] = await Promise.all([
        requestJson("/api/users/me"),
        requestJson("/api/users/me/preferences")
      ]);
      document.getElementById("profile-full-name").value = profile.fullName || "";
      document.getElementById("profile-email").value = profile.email || "";
      loadedPreferences = {
        budgetAlertsEnabled: preferences.budgetAlertsEnabled === true,
        transactionAlertsEnabled: preferences.transactionAlertsEnabled === true,
        dateFormat: ["DD MMM YYYY", "DD/MM/YYYY", "YYYY-MM-DD"].includes(preferences.dateFormat)
          ? preferences.dateFormat : "DD MMM YYYY"
      };
      document.getElementById("budget-alerts").checked = loadedPreferences.budgetAlertsEnabled;
      document.getElementById("transaction-alerts").checked = loadedPreferences.transactionAlertsEnabled;
      document.getElementById("date-format").value = loadedPreferences.dateFormat;
      preferredDateFormat = loadedPreferences.dateFormat;
      if (preferences.currencyCode !== "ZAR") showFeedback("Currency is currently fixed to South African Rand.", "error");
      submitButtons.forEach((button) => { button.disabled = false; });
      retrySettings.hidden = true;
    } catch (error) {
      showFeedback(error.message || "Account settings could not be loaded. Reload to try again.", "error");
      retrySettings.hidden = false;
      return; // the forms below never get their handlers
    }

    // account details, only the name can change
    profileForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const fullName = document.getElementById("profile-full-name").value.trim();
      if (!fullName || fullName.length > 100) { // same limit as the column
        document.getElementById("profile-full-name").setAttribute("aria-invalid", "true");
        feedbackFor(profileFeedback, "Enter a name containing 1 to 100 characters.", "error");
        document.getElementById("profile-full-name").focus();
        return;
      }
      document.getElementById("profile-full-name").removeAttribute("aria-invalid");
      submit(profileForm, submitButtons[0], profileFeedback,
        () => requestJson("/api/users/me", {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ fullName })
        }),
        "Account details saved.").then(({ ok, result }) => {
          if (ok && result && typeof result.fullName === "string") setAccount(result); // refreshes the sidebar name
        });
    });

    // password change, the confirm field is only checked here and never sent
    passwordForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const currentPassword = passwordForm.elements.currentPassword.value;
      const newPassword = passwordForm.elements.newPassword.value;
      const confirmPassword = passwordForm.elements.confirmPassword.value;
      if (newPassword.length < 8 || newPassword.length > 72
          || new TextEncoder().encode(newPassword).length > 72) {
        feedbackFor(passwordFeedback, "New password must contain 8 to 72 characters and no more than 72 UTF-8 bytes.", "error");
        return;
      }
      if (newPassword !== confirmPassword) {
        feedbackFor(passwordFeedback, "The new password entries do not match.", "error");
        passwordForm.elements.confirmPassword.focus();
        return;
      }
      submit(passwordForm, submitButtons[1], passwordFeedback,
        () => requestJson("/api/users/me/password", {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ currentPassword, newPassword })
        }),
        "Password updated. Please sign in again with your new password.").then(({ ok }) => {
          if (ok) {
            passwordForm.reset(); // clear the password fields before leaving the page
            window.location.replace("/login.html?passwordChanged=1");
          }
        });
    });

    // notification toggles
    notificationForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const overrides = {
        budgetAlertsEnabled: document.getElementById("budget-alerts").checked,
        transactionAlertsEnabled: document.getElementById("transaction-alerts").checked
      };
      submit(notificationForm, submitButtons[2], notificationsFeedback,
        async () => {
          loadedPreferences = await requestJson("/api/users/me/preferences", {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(preferencesPayload(overrides))
          });
        },
        "Notification preferences saved.");
    });

    // date format
    displayForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const overrides = { dateFormat: document.getElementById("date-format").value };
      submit(displayForm, submitButtons[3], displayFeedback,
        async () => {
          loadedPreferences = await requestJson("/api/users/me/preferences", {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(preferencesPayload(overrides))
          });
          preferredDateFormat = loadedPreferences.dateFormat; // dates on the other pages follow it too
        },
        "Display preferences saved.");
    });
  }

  // ===================== transactions page =====================
  function initializeTransactions() {
    const status = document.getElementById("transactions-status");
    const errorBox = document.getElementById("transactions-error");
    const errorMessage = document.getElementById("transactions-error-message");
    const tableShell = document.getElementById("transactions-table-shell");
    const tableBody = document.getElementById("transactions-table-body");
    const empty = document.getElementById("transactions-empty");
    const listToolbar = document.getElementById("transaction-list-toolbar");
    const sortSelect = document.getElementById("transaction-sort");
    const transactionCount = document.getElementById("transaction-count");
    const pagination = document.getElementById("transaction-pagination");
    const pageLabel = document.getElementById("transaction-page-label");
    const previousPage = document.getElementById("transactions-previous");
    const nextPage = document.getElementById("transactions-next");
    const filterForm = document.getElementById("transaction-filters");
    const categoryFilter = document.getElementById("filter-category");
    const dialog = document.getElementById("transaction-dialog");
    const form = document.getElementById("transaction-form");
    const type = document.getElementById("transaction-type");
    const category = document.getElementById("transaction-category");
    const amount = document.getElementById("transaction-amount");
    const date = document.getElementById("transaction-date");
    const note = document.getElementById("transaction-note");
    const save = document.getElementById("save-transaction");
    const categoryRetry = document.getElementById("retry-transaction-categories");
    let editingId = null; // null means the dialog is adding, a number means editing that transaction
    let categoryLoadError = null;
    let categoryListLoaded = false;
    let categoryLoadPromise = null; // set while a load is running, stops two loads at once
    let transactionRecords = []; // everything the api returned, sorting and paging happen in the browser
    let transactionPage = 0;
    let transactionLoadSequence = 0; // lets a slow older response be ignored
    const transactionPageSize = 25;

    // fills a category dropdown, ALL shows everything, otherwise only the chosen type
    function populateCategories(select, categoryType, selectedId = "") {
      const firstLabel = categoryType === "ALL" ? "All categories" : "Choose a category";
      select.replaceChildren(new Option(firstLabel, ""));
      categories.filter((item) => isValidCategoryId(item.id)
        && (categoryType === "ALL" || item.categoryType === categoryType))
        .forEach((item) => select.add(new Option(item.categoryName, String(item.id))));
      select.value = selectedId ? String(selectedId) : "";
      select.disabled = categoryType !== "ALL" && !categories.some((item) => item.categoryType === categoryType);
    }

    // the backend rejects an expense in an income category, so the list follows the type dropdown
    function updateTransactionCategories(selectedId = "") {
      populateCategories(category, type.value, selectedId);
      if (category.disabled) {
        const error = form.querySelector('[data-error-for="categoryId"]');
        error.textContent = `No ${type.value.toLowerCase()} categories are available. Create a matching category before saving.`;
      }
    }

    // reads the filter form into search parameters and checks the ranges before asking the server
    function readFilters() {
      const params = new URLSearchParams();
      const values = new FormData(filterForm);
      for (const key of ["startDate", "endDate", "categoryId", "minAmount", "maxAmount"]) {
        const value = String(values.get(key) || "").trim();
        if (value) params.set(key, value); // empty filters are left out
      }
      if (values.get("startDate") && values.get("endDate") && values.get("startDate") > values.get("endDate")) {
        throw new Error("The start date must be on or before the end date.");
      }
      const minimum = values.get("minAmount");
      const maximum = values.get("maxAmount");
      if (minimum && Number(minimum) < 0 || maximum && Number(maximum) < 0) {
        throw new Error("Amounts cannot be negative.");
      }
      if (minimum && maximum && Number(minimum) > Number(maximum)) {
        throw new Error("The minimum amount cannot exceed the maximum amount.");
      }
      return params;
    }

    // sorted copy of the list, the id is the tie breaker so equal rows keep a stable order
    function sortedTransactions() {
      const items = transactionRecords.slice();
      const selectedSort = sortSelect.value;
      const idTieBreak = (left, right) => Number(right.id) - Number(left.id);
      items.sort((left, right) => {
        if (selectedSort === "date-asc") {
          return String(left.transactionDate).localeCompare(String(right.transactionDate)) || -idTieBreak(left, right);
        }
        if (selectedSort === "amount-desc") return Number(right.amount) - Number(left.amount) || idTieBreak(left, right);
        if (selectedSort === "amount-asc") return Number(left.amount) - Number(right.amount) || idTieBreak(left, right);
        if (selectedSort === "category-asc") {
          return String(left.categoryName || "").localeCompare(String(right.categoryName || ""), "en-ZA") || idTieBreak(left, right);
        }
        return String(right.transactionDate).localeCompare(String(left.transactionDate)) || idTieBreak(left, right); // newest first
      });
      return items;
    }

    // draws the current page of rows, built with textContent so nothing from the api is run as html
    function renderTransactionPage() {
      const result = sortedTransactions();
      const pageCount = Math.max(1, Math.ceil(result.length / transactionPageSize));
      transactionPage = Math.min(transactionPage, pageCount - 1);
      tableBody.replaceChildren();
      status.hidden = true;
      errorBox.hidden = true;
      empty.hidden = result.length !== 0;
      tableShell.hidden = result.length === 0;
      listToolbar.hidden = result.length === 0;
      pagination.hidden = result.length <= transactionPageSize;
      if (result.length) {
        const firstIndex = transactionPage * transactionPageSize;
        const lastIndex = Math.min(firstIndex + transactionPageSize, result.length);
        transactionCount.textContent = `Showing ${firstIndex + 1}–${lastIndex} of ${result.length}`;
        pageLabel.textContent = `Page ${transactionPage + 1} of ${pageCount}`;
        previousPage.disabled = transactionPage === 0;
        nextPage.disabled = transactionPage >= pageCount - 1;
      }
      for (const transaction of result.slice(transactionPage * transactionPageSize, (transactionPage + 1) * transactionPageSize)) {
        const row = document.createElement("tr");
        const typeValue = transaction.type === "INCOME" ? "INCOME" : "EXPENSE";
        const sign = typeValue === "INCOME" ? "+" : "−";
        const amountValue = Number(transaction.amount);
        // label, text, extra class, the label feeds data-label for the stacked mobile layout
        const cells = [
          ["Category", transaction.categoryName || "Category unavailable", ""],
          ["Type", typeValue, "type-cell"],
          ["Date", formatDate(transaction.transactionDate), ""],
          ["Note", typeof transaction.note === "string" && transaction.note.trim() ? transaction.note.trim() : "—", "note-cell"],
          [
            "Amount",
            Number.isFinite(amountValue) ? `${sign}${money.format(amountValue)}` : "Amount unavailable",
            `number-cell ${typeValue === "INCOME" ? "amount-income" : "amount-expense"}`
          ]
        ];
        cells.forEach(([label, text, extraClass]) => {
          const cell = document.createElement("td");
          cell.dataset.label = label;
          if (extraClass) cell.className = extraClass;
          if (label === "Type") {
            const tag = document.createElement("span");
            tag.className = `type-label ${typeValue.toLowerCase()}`;
            tag.textContent = typeValue;
            cell.append(tag);
          } else {
            cell.textContent = text;
          }
          row.append(cell);
        });

        // edit and delete buttons for this row
        const actionCell = document.createElement("td");
        actionCell.dataset.label = "Actions";
        actionCell.className = "actions-cell";
        const actions = document.createElement("div");
        actions.className = "row-actions";
        const edit = document.createElement("button");
        edit.type = "button";
        edit.className = "management-button secondary";
        edit.textContent = "Edit";
        edit.setAttribute("aria-label", `Edit ${transaction.categoryName || "transaction"} on ${formatDate(transaction.transactionDate)}`);
        edit.addEventListener("click", () => openTransactionForm(transaction, edit));
        const remove = document.createElement("button");
        remove.type = "button";
        remove.className = "management-button danger";
        remove.textContent = "Delete";
        remove.setAttribute("aria-label", `Delete ${transaction.categoryName || "transaction"} on ${formatDate(transaction.transactionDate)}`);
        remove.addEventListener("click", () => deleteTransaction(transaction, remove));
        actions.append(edit, remove);
        actionCell.append(actions);
        row.append(actionCell);
        tableBody.append(row);
      }
    }

    function renderTransactions(result) {
      if (!Array.isArray(result)) throw new Error("Transaction records could not be read.");
      transactionRecords = result;
      transactionPage = 0;
      renderTransactionPage();
    }

    // no filters uses the plain list, any filter uses the filter endpoint
    async function loadTransactions() {
      const sequence = ++transactionLoadSequence;
      status.textContent = "Loading transactions…";
      status.hidden = false;
      tableShell.hidden = true;
      empty.hidden = true;
      errorBox.hidden = true;
      listToolbar.hidden = true;
      pagination.hidden = true;
      try {
        const params = readFilters();
        const endpoint = params.size ? `/api/transactions/filter?${params}` : "/api/transactions";
        const result = await requestJson(endpoint);
        if (sequence !== transactionLoadSequence) return; // a newer request has started, drop this one
        renderTransactions(result);
      } catch (error) {
        if (sequence !== transactionLoadSequence) return;
        status.hidden = true;
        tableShell.hidden = true;
        empty.hidden = true;
        errorMessage.textContent = error.message || "Transactions could not be loaded.";
        errorBox.hidden = false;
      }
    }

    // loads the categories once and fills both dropdowns, a second caller waits for the first load
    async function ensureCategories() {
      if (categoryListLoaded) {
        populateCategories(categoryFilter, "ALL");
        updateTransactionCategories(category.value);
        return true;
      }
      if (!categoryLoadPromise) {
        categoryLoadError = null;
        categories = [];
        category.disabled = true;
        save.disabled = true; // can't save until the categories are in
        categoryRetry.hidden = true;
        category.replaceChildren(new Option("Loading categories…", ""));
        showFormFeedback(form, "Loading your categories…");
        categoryLoadPromise = loadCategories().then(() => {
          categoryListLoaded = true;
          populateCategories(categoryFilter, "ALL");
          updateTransactionCategories(category.value);
          save.disabled = false;
          categoryLoadError = null;
          categoryRetry.hidden = true;
          showFormFeedback(form, "");
          return true;
        }).catch((error) => {
          categoryLoadError = error;
          categories = [];
          populateCategories(categoryFilter, "ALL");
          category.replaceChildren(new Option("Categories unavailable", ""));
          category.disabled = true;
          save.disabled = true;
          categoryRetry.hidden = false;
          showFormFeedback(form, "Categories could not be loaded. Check your connection, then retry.");
          return false;
        }).finally(() => { categoryLoadPromise = null; });
      }
      return categoryLoadPromise;
    }

    // opens the dialog empty for adding, or filled in when a transaction is passed for editing
    async function openTransactionForm(transaction = null, trigger = document.getElementById("open-record-form")) {
      clearFormErrors(form);
      editingId = transaction?.id ?? null;
      document.getElementById("transaction-dialog-title").textContent = editingId ? "Edit transaction" : "Add transaction";
      type.value = transaction?.type || "EXPENSE";
      amount.value = transaction?.amount ?? "";
      date.value = transaction?.transactionDate || localToday();
      note.value = transaction?.note || "";
      populateCategories(category, type.value, transaction?.categoryId || "");
      openDialog(dialog, trigger);
      if (!categoryListLoaded || categoryLoadError) {
        const loaded = await ensureCategories();
        if (loaded && transaction?.categoryId) updateTransactionCategories(transaction.categoryId); // reselect after the load
      }
    }

    // browser side checks, the server checks again, this just saves a round trip
    function validateTransaction() {
      clearFormErrors(form);
      let valid = true;
      if (!["INCOME", "EXPENSE"].includes(type.value)) {
        setFormError(form, "type", "Choose income or expense.");
        valid = false;
      }
      const amountValue = Number(amount.value);
      if (!amount.value || !Number.isFinite(amountValue) || amountValue <= 0 || !amount.validity.valid) {
        setFormError(form, "amount", "Enter an amount greater than zero with no more than two decimal places.");
        valid = false;
      }
      if (!category.value || category.disabled) {
        setFormError(form, "categoryId", "Choose a category that matches the transaction type.");
        valid = false;
      }
      if (!date.value || !date.validity.valid) {
        setFormError(form, "transactionDate", "Choose a valid transaction date.");
        valid = false;
      }
      if (note.value.length > 255) {
        setFormError(form, "note", "Keep the note to 255 characters or fewer.");
        valid = false;
      }
      form.querySelector('[aria-invalid="true"]')?.focus(); // jumps to the first problem
      return valid;
    }

    // POST for a new transaction, PUT when editing
    async function submitTransaction(event) {
      event.preventDefault();
      if (save.disabled) return;
      if (!validateTransaction()) return;
      const buttonLabel = editingId ? "Save changes" : "Save transaction";
      save.disabled = true;
      save.textContent = editingId ? "Saving…" : "Saving…";
      showFormFeedback(form, "");
      const payload = {
        categoryId: Number(category.value),
        amount: Number(amount.value),
        transactionDate: date.value,
        type: type.value,
        note: note.value.trim() || null // blank note goes as null
      };
      const endpoint = editingId ? `/api/transactions/${encodeURIComponent(editingId)}` : "/api/transactions";
      setDialogBusy(dialog, true);
      try {
        await requestJson(endpoint, {
          method: editingId ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload)
        });
        dialog.close();
        showFeedback(editingId ? "Transaction updated." : "Transaction added.");
        await loadTransactions();
      } catch (error) {
        showServerFieldErrors(form, error.details?.fieldErrors || {});
        showFormFeedback(form, error.message || "The transaction could not be saved.");
      } finally {
        setDialogBusy(dialog, false);
        save.disabled = false;
        save.textContent = buttonLabel;
      }
    }

    async function deleteTransaction(transaction, button) {
      const categoryName = transaction.categoryName || "this transaction";
      if (!window.confirm(`Delete ${categoryName} dated ${formatDate(transaction.transactionDate)}? This cannot be undone.`)) return;
      button.disabled = true;
      try {
        await requestJson(`/api/transactions/${encodeURIComponent(transaction.id)}`, { method: "DELETE" });
        showFeedback("Transaction deleted.");
        await loadTransactions();
      } catch (error) {
        showFeedback(error.message || "The transaction could not be deleted.", "error");
        button.disabled = false;
      }
    }

    // wiring
    filterForm.addEventListener("submit", (event) => {
      event.preventDefault();
      showFeedback("");
      loadTransactions();
    });
    document.getElementById("clear-filters").addEventListener("click", () => {
      filterForm.reset();
      showFeedback("");
      loadTransactions();
    });
    sortSelect.addEventListener("change", () => { transactionPage = 0; renderTransactionPage(); });
    previousPage.addEventListener("click", () => { transactionPage = Math.max(0, transactionPage - 1); renderTransactionPage(); });
    nextPage.addEventListener("click", () => { transactionPage += 1; renderTransactionPage(); });
    document.getElementById("retry-transactions").addEventListener("click", loadTransactions);
    document.getElementById("open-record-form").addEventListener("click", (event) => openTransactionForm(null, event.currentTarget));
    document.getElementById("empty-add-transaction").addEventListener("click", (event) => openTransactionForm(null, event.currentTarget));
    type.addEventListener("change", () => {
      setFormError(form, "categoryId", "");
      updateTransactionCategories(); // new type means a new category list
    });
    categoryRetry.addEventListener("click", async () => {
      if (categoryLoadPromise) return;
      categoryRetry.disabled = true;
      categoryRetry.textContent = "Retrying…";
      await ensureCategories();
      categoryRetry.disabled = false;
      categoryRetry.textContent = "Retry category loading";
    });
    bindFormFeedback(form);
    form.addEventListener("submit", submitTransaction);
    ensureCategories().catch(() => {}); // starts the category load straight away, errors are shown by ensureCategories
    loadTransactions();
  }

  // ===================== categories page =====================
  function initializeCategories() {
    const status = document.getElementById("categories-status");
    const errorBox = document.getElementById("categories-error");
    const errorText = document.getElementById("categories-error-message");
    const groups = document.getElementById("category-groups");
    const incomeList = document.getElementById("income-category-list");
    const expenseList = document.getElementById("expense-category-list");
    const dialog = document.getElementById("category-dialog");
    const form = document.getElementById("category-form");
    const categoryName = document.getElementById("category-name");
    const categoryType = document.getElementById("category-type");
    const save = document.getElementById("save-category");
    let editingId = null; // null means adding, a number means editing that category

    // two lists, income and expense, each with its own empty message
    function renderCategories() {
      incomeList.replaceChildren();
      expenseList.replaceChildren();
      document.getElementById("income-category-empty").hidden = categories.some((item) => item.categoryType === "INCOME");
      document.getElementById("expense-category-empty").hidden = categories.some((item) => item.categoryType === "EXPENSE");
      for (const item of categories) {
        const article = document.createElement("article");
        article.className = "category-item";
        const details = document.createElement("div");
        const heading = document.createElement("h3");
        heading.textContent = item.categoryName;
        const kind = document.createElement("p");
        kind.className = "category-kind";
        kind.textContent = item.categoryType === "INCOME" ? "Income category" : "Expense category";
        details.append(heading, kind);
        const actions = document.createElement("div");
        actions.className = "row-actions";
        const edit = document.createElement("button");
        edit.type = "button";
        edit.className = "management-button secondary";
        edit.textContent = "Edit";
        edit.setAttribute("aria-label", `Edit ${item.categoryName}`);
        edit.addEventListener("click", () => openCategoryForm(item, edit));
        const remove = document.createElement("button");
        remove.type = "button";
        remove.className = "management-button danger";
        remove.textContent = "Delete";
        remove.setAttribute("aria-label", `Delete ${item.categoryName}`);
        remove.addEventListener("click", () => deleteCategory(item, remove));
        actions.append(edit, remove);
        article.append(details, actions);
        (item.categoryType === "INCOME" ? incomeList : expenseList).append(article);
      }
    }

    async function loadCategoryList() {
      status.textContent = "Loading categories…";
      status.hidden = false;
      errorBox.hidden = true;
      groups.hidden = true;
      try {
        await loadCategories();
        renderCategories();
        status.hidden = true;
        groups.hidden = false;
      } catch (error) {
        status.hidden = true;
        errorText.textContent = error.message || "Categories could not be loaded.";
        errorBox.hidden = false;
      }
    }

    function openCategoryForm(item = null, trigger = document.getElementById("open-record-form")) {
      clearFormErrors(form);
      editingId = item?.id ?? null;
      document.getElementById("category-dialog-title").textContent = editingId ? "Edit category" : "Add category";
      categoryName.value = item?.categoryName || "";
      categoryType.value = item?.categoryType || "EXPENSE";
      openDialog(dialog, trigger);
    }

    // POST for a new category, PUT when editing
    async function saveCategory(event) {
      event.preventDefault();
      if (save.disabled) return;
      clearFormErrors(form);
      const cleanName = categoryName.value.trim();
      if (!cleanName) setFormError(form, "categoryName", "Enter a category name.");
      else if (cleanName.length > 100) setFormError(form, "categoryName", "Category name cannot exceed 100 characters.");
      if (!["INCOME", "EXPENSE"].includes(categoryType.value)) setFormError(form, "categoryType", "Choose income or expense.");
      if (form.querySelector('[aria-invalid="true"]')) {
        form.querySelector('[aria-invalid="true"]').focus();
        return;
      }
      save.disabled = true;
      save.textContent = "Saving…";
      setDialogBusy(dialog, true);
      try {
        await requestJson(editingId ? `/api/categories/${encodeURIComponent(editingId)}` : "/api/categories", {
          method: editingId ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ categoryName: cleanName, categoryType: categoryType.value })
        });
        dialog.close();
        showFeedback(editingId ? "Category updated." : "Category created.");
        await loadCategoryList();
      } catch (error) {
        showServerFieldErrors(form, error.details?.fieldErrors || {});
        showFormFeedback(form, error.message || (error.status === 409 // 409 is the duplicate name or in use case
          ? "The category could not be saved because it already exists or is in use."
          : "The category could not be saved."));
      } finally {
        setDialogBusy(dialog, false);
        save.disabled = false;
        save.textContent = "Save category";
      }
    }

    async function deleteCategory(item, button) {
      if (!window.confirm(`Delete the ${item.categoryName} category? Categories in use cannot be deleted.`)) return;
      button.disabled = true;
      try {
        await requestJson(`/api/categories/${encodeURIComponent(item.id)}`, { method: "DELETE" });
        showFeedback("Category deleted.");
        await loadCategoryList();
      } catch (error) {
        showFeedback(error.message || (error.status === 409
          ? "This category is in use by transactions or budgets, so it cannot be deleted."
          : "The category could not be deleted."), "error");
        button.disabled = false;
      }
    }

    document.getElementById("open-record-form").addEventListener("click", (event) => openCategoryForm(null, event.currentTarget));
    document.getElementById("retry-categories").addEventListener("click", loadCategoryList);
    bindFormFeedback(form);
    form.addEventListener("submit", saveCategory);
    loadCategoryList();
  }

  // ===================== budgets page =====================
  function initializeBudgets() {
    const period = document.getElementById("budget-period"); // month picker at the top of the page
    const periodCaption = document.getElementById("budget-period-caption");
    const status = document.getElementById("budgets-status");
    const errorBox = document.getElementById("budgets-error");
    const errorText = document.getElementById("budgets-error-message");
    const grid = document.getElementById("budget-management-grid");
    const empty = document.getElementById("budgets-empty");
    const dialog = document.getElementById("budget-dialog");
    const form = document.getElementById("budget-form");
    const categorySelect = document.getElementById("budget-category");
    const limit = document.getElementById("budget-limit");
    const formPeriod = document.getElementById("budget-form-period"); // month picker inside the dialog
    const save = document.getElementById("save-budget");
    let budgets = [];
    let editingId = null; // null means adding, a number means editing that budget
    let requestSequence = 0; // lets a slow older response be ignored
    period.value = localMonth(); // starts on the current month

    // budgets only work on expense categories, so only those go in the dropdown
    function populateExpenseCategories(selectedId = "") {
      const expenses = categories.filter((item) => isValidCategoryId(item.id) && item.categoryType === "EXPENSE");
      categorySelect.replaceChildren(new Option("Choose an expense category", ""));
      expenses.forEach((item) => categorySelect.add(new Option(item.categoryName, String(item.id))));
      categorySelect.value = selectedId ? String(selectedId) : "";
      categorySelect.disabled = expenses.length === 0;
      if (expenses.length === 0) categorySelect.options[0].textContent = "Create an expense category first";
    }

    // one card per budget, the numbers and alertStatus all come from the backend
    function renderBudgets() {
      grid.replaceChildren();
      empty.hidden = budgets.length !== 0;
      grid.hidden = budgets.length === 0;
      for (const budget of budgets) {
        const statusValue = String(budget.alertStatus || "NORMAL").toUpperCase();
        const state = statusValue.toLowerCase();
        const spent = Number(budget.amountSpent);
        const limitValue = Number(budget.monthlyLimit);
        const remaining = Number(budget.remainingAmount);
        const percentage = Number(budget.percentageUsed);
        const card = document.createElement("article");
        card.className = `management-budget-card ${["normal", "warning", "exceeded"].includes(state) ? state : "normal"}`;

        // title and the two buttons
        const top = document.createElement("div");
        top.className = "management-budget-top";
        const title = document.createElement("h3");
        title.textContent = budget.categoryName || "Category unavailable";
        const actions = document.createElement("div");
        actions.className = "management-budget-actions";
        const edit = document.createElement("button");
        edit.type = "button";
        edit.className = "management-button secondary";
        edit.textContent = "Edit";
        edit.setAttribute("aria-label", `Edit ${budget.categoryName || "budget"} budget`);
        edit.addEventListener("click", () => openBudgetForm(budget, edit));
        const remove = document.createElement("button");
        remove.type = "button";
        remove.className = "management-button danger";
        remove.textContent = "Delete";
        remove.setAttribute("aria-label", `Delete ${budget.categoryName || "budget"} budget`);
        remove.addEventListener("click", () => deleteBudget(budget, remove));
        actions.append(edit, remove);
        top.append(title, actions);
        card.append(top);

        // spent against the limit
        const summary = document.createElement("div");
        summary.className = "management-budget-meta";
        const spentText = document.createElement("span");
        spentText.textContent = `Spent ${money.format(Number.isFinite(spent) ? spent : 0)}`;
        const limitText = document.createElement("strong");
        limitText.textContent = `of ${money.format(Number.isFinite(limitValue) ? limitValue : 0)}`;
        summary.append(spentText, limitText);
        card.append(summary);

        // progress bar, the width is clamped between 0 and 100 even when the budget is exceeded
        const track = document.createElement("div");
        track.className = "management-budget-progress";
        track.setAttribute("role", "progressbar");
        track.setAttribute("aria-label", `${budget.categoryName || "Budget"}: ${Number.isFinite(percentage) ? percentage : 0}% used`);
        track.setAttribute("aria-valuemin", "0");
        track.setAttribute("aria-valuemax", "100");
        track.setAttribute("aria-valuenow", String(Math.min(100, Math.max(0, Number.isFinite(percentage) ? percentage : 0))));
        const fill = document.createElement("span");
        fill.style.width = `${Math.min(100, Math.max(0, Number.isFinite(percentage) ? percentage : 0))}%`;
        track.append(fill);
        card.append(track);

        // what is left, goes red through the over-budget class when it is negative
        const details = document.createElement("div");
        details.className = "management-budget-meta";
        const remainingText = document.createElement("span");
        remainingText.textContent = "Remaining";
        const amountRemaining = document.createElement("strong");
        amountRemaining.classList.toggle("over-budget", Number.isFinite(remaining) && remaining < 0);
        amountRemaining.textContent = money.format(Number.isFinite(remaining) ? remaining : 0);
        details.append(remainingText, amountRemaining);
        card.append(details);

        // NORMAL, WARNING (80 percent) or EXCEEDED (100 percent)
        const badge = document.createElement("span");
        badge.className = `management-budget-status ${["warning", "exceeded"].includes(state) ? state : ""}`;
        badge.textContent = ["NORMAL", "WARNING", "EXCEEDED"].includes(statusValue) ? statusValue : "NORMAL";
        card.append(badge);
        if (Number.isFinite(remaining) && remaining < 0) {
          const overage = document.createElement("p");
          overage.className = "management-overage";
          overage.textContent = `Over budget by ${money.format(Math.abs(remaining))}`;
          card.append(overage);
        }
        const percentageText = document.createElement("p");
        percentageText.className = "management-budget-meta";
        percentageText.textContent = `Budget used: ${Number.isFinite(percentage)
          ? percentage.toLocaleString("en-ZA", { minimumFractionDigits: 2, maximumFractionDigits: 2 })
          : "0.00"}%`;
        card.append(percentageText);
        grid.append(card);
      }
    }

    // loads the categories (once) and this month's budgets together
    async function loadBudgetData() {
      const sequence = ++requestSequence;
      status.textContent = "Loading monthly budgets…";
      status.hidden = false;
      errorBox.hidden = true;
      grid.hidden = true;
      empty.hidden = true;
      try {
        const selected = attachPeriodRange(period);
        periodCaption.textContent = `Limits and spending for ${monthLabel(period.value)}.`;
        const [categoryResult, budgetResult] = await Promise.all([
          categories.length ? Promise.resolve(categories) : loadCategories(),
          requestJson(`/api/budgets/period?month=${selected.month}&year=${selected.year}`)
        ]);
        if (sequence !== requestSequence) return; // a newer request has started, drop this one
        categories = categoryResult;
        budgets = Array.isArray(budgetResult) ? budgetResult : [];
        populateExpenseCategories();
        renderBudgets();
        status.hidden = true;
      } catch (error) {
        if (sequence !== requestSequence) return;
        status.hidden = true;
        errorText.textContent = error.message || "Budgets could not be loaded.";
        errorBox.hidden = false;
      }
    }

    function openBudgetForm(budget = null, trigger = document.getElementById("open-record-form")) {
      clearFormErrors(form);
      editingId = budget?.id ?? null;
      document.getElementById("budget-dialog-title").textContent = editingId ? "Edit budget" : "Add budget";
      limit.value = budget?.monthlyLimit ?? "";
      formPeriod.value = budget ? `${budget.budgetYear}-${String(budget.budgetMonth).padStart(2, "0")}` : period.value;
      populateExpenseCategories(budget?.categoryId || "");
      openDialog(dialog, trigger);
      if (categorySelect.disabled) showFormFeedback(form, "Create an expense category before setting a budget.");
    }

    // POST for a new budget, PUT when editing
    async function saveBudget(event) {
      event.preventDefault();
      if (save.disabled) return;
      clearFormErrors(form);
      let selectedPeriod;
      try {
        selectedPeriod = attachPeriodRange(formPeriod);
      } catch (error) {
        setFormError(form, "budgetPeriod", error.message);
      }
      const limitValue = Number(limit.value);
      if (!limit.value || !Number.isFinite(limitValue) || limitValue <= 0 || !limit.validity.valid) {
        setFormError(form, "monthlyLimit", "Enter a positive monthly limit with no more than two decimal places.");
      }
      if (!categorySelect.value || categorySelect.disabled) setFormError(form, "categoryId", "Choose an expense category.");
      if (form.querySelector('[aria-invalid="true"]')) {
        form.querySelector('[aria-invalid="true"]').focus();
        return;
      }
      save.disabled = true;
      save.textContent = "Saving…";
      setDialogBusy(dialog, true);
      const payload = {
        categoryId: Number(categorySelect.value),
        monthlyLimit: limitValue,
        budgetMonth: selectedPeriod.month,
        budgetYear: selectedPeriod.year
      };
      try {
        await requestJson(editingId ? `/api/budgets/${encodeURIComponent(editingId)}` : "/api/budgets", {
          method: editingId ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload)
        });
        dialog.close();
        period.value = formPeriod.value; // jumps the page to the month that was just saved
        showFeedback(editingId ? "Budget updated." : "Budget created.");
        await loadBudgetData();
      } catch (error) {
        showServerFieldErrors(form, error.details?.fieldErrors || {});
        showFormFeedback(form, error.message || "The budget could not be saved.");
      } finally {
        setDialogBusy(dialog, false);
        save.disabled = false;
        save.textContent = "Save budget";
      }
    }

    async function deleteBudget(budget, button) {
      const label = monthLabel(`${budget.budgetYear}-${String(budget.budgetMonth).padStart(2, "0")}`);
      if (!window.confirm(`Delete the ${budget.categoryName || "category"} budget for ${label}?`)) return;
      button.disabled = true;
      try {
        await requestJson(`/api/budgets/${encodeURIComponent(budget.id)}`, { method: "DELETE" });
        showFeedback("Budget deleted.");
        await loadBudgetData();
      } catch (error) {
        showFeedback(error.message || "The budget could not be deleted.", "error");
        button.disabled = false;
      }
    }

    // wiring
    period.addEventListener("change", loadBudgetData);
    document.getElementById("open-record-form").addEventListener("click", (event) => openBudgetForm(null, event.currentTarget));
    document.getElementById("empty-add-budget").addEventListener("click", (event) => openBudgetForm(null, event.currentTarget));
    document.getElementById("retry-budgets").addEventListener("click", loadBudgetData);
    bindFormFeedback(form);
    form.addEventListener("submit", saveBudget);
    loadBudgetData();
  }
});
