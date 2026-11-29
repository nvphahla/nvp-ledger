// overview page script, loads the dashboard (summary cards, chart, budgets, recent transactions) and runs the add transaction modal
// a successful save reloads the dashboard, and it can load again when the period or chart view changes
document.addEventListener("DOMContentLoaded", () => {

  // ---- elements ----
  const sidebar = document.getElementById("app-sidebar");
  const adminNav = document.getElementById("admin-nav");
  const mobileHeader = document.querySelector(".mobile-app-header");
  const mainContent = document.getElementById("app-main");
  const menuButton = document.getElementById("sidebar-toggle");
  const scrim = document.getElementById("app-scrim"); // dark overlay behind the open mobile menu
  const accountName = document.getElementById("account-name");
  const accountEmail = document.getElementById("account-email");
  const avatar = document.getElementById("account-avatar");
  const welcomeName = document.getElementById("welcome-name");
  const periodControl = document.getElementById("period-control");
  const periodToggle = document.getElementById("period-select"); // opens the month and year popover
  const periodLabel = document.getElementById("period-label");
  const periodPopover = document.getElementById("period-popover");
  const periodYearLabel = document.getElementById("period-picker-year");
  const previousYearButton = document.getElementById("period-previous-year");
  const nextYearButton = document.getElementById("period-next-year");
  const periodMonthButtons = [...document.querySelectorAll("[data-period-month]")];
  const summaryPeriod = document.getElementById("summary-period");
  const summaryStatus = document.getElementById("summary-status");
  const summaryGrid = document.getElementById("summary-grid");
  const emptySummary = document.getElementById("empty-summary");

  // chart
  const chartPeriod = document.getElementById("chart-period");
  const chartStatus = document.getElementById("chart-status");
  const chartError = document.getElementById("chart-error");
  const chartErrorMessage = document.getElementById("chart-error-message");
  const chartRetry = document.getElementById("chart-retry");
  const chartPlot = document.getElementById("chart-plot");
  const chartEmpty = document.getElementById("chart-empty");
  const chartGridLines = document.getElementById("chart-grid-lines");
  const chartAxisLabels = document.getElementById("chart-axis-labels");
  const chartSeries = document.getElementById("chart-series");
  const chartButtons = [...document.querySelectorAll("[data-chart-view]")]; // weekly, monthly, yearly

  // budgets and recent transactions
  const budgetsPeriod = document.getElementById("budgets-period");
  const budgetsStatus = document.getElementById("budgets-status");
  const budgetsGrid = document.getElementById("budgets-grid");
  const budgetsEmpty = document.getElementById("budgets-empty");
  const transactionsStatus = document.getElementById("transactions-status");
  const transactionsList = document.getElementById("transactions-list");
  const transactionsEmpty = document.getElementById("transactions-empty");

  // add transaction modal
  const transactionModal = document.getElementById("transaction-modal");
  const transactionDialog = transactionModal.querySelector("[role='dialog']"); // the box inside the backdrop
  const openTransactionButton = document.getElementById("open-transaction-modal");
  const closeTransactionButton = document.getElementById("close-transaction-modal");
  const cancelTransactionButton = document.getElementById("cancel-transaction");
  const transactionForm = document.getElementById("transaction-form");
  const transactionType = document.getElementById("transaction-type");
  const transactionAmount = document.getElementById("transaction-amount");
  const transactionCategory = document.getElementById("transaction-category");
  const transactionDate = document.getElementById("transaction-date");
  const transactionNote = document.getElementById("transaction-note");
  const categoryStatus = document.getElementById("category-status");
  const categoryRetry = document.getElementById("category-retry");
  const formError = document.getElementById("transaction-form-error");
  const submitTransactionButton = document.getElementById("submit-transaction");
  const transactionSuccess = document.getElementById("transaction-success");

  // the four summary numbers
  const metricElements = {
    incomeTotal: document.getElementById("income-total"),
    expenseTotal: document.getElementById("expense-total"),
    netCashFlow: document.getElementById("net-cash-flow"),
    budgetRemainingTotal: document.getElementById("budget-remaining")
  };
  const feedback = document.getElementById("app-feedback");
  const retryButton = document.getElementById("identity-retry");
  const signoutButton = document.querySelector("[data-signout]");
  const mobileViewport = window.matchMedia("(max-width: 767px)"); // same breakpoint as the css

  // Reveal the admin link only after the backend confirms this session's role
  window.NvpAuthApi.canAccessAdmin().then((allowed) => {
    if (adminNav) adminNav.hidden = !allowed;
  }).catch(() => { if (adminNav) adminNav.hidden = true; });

  // ---- state ----
  const pendingDashboardRequests = new Map(); // query string to running request, so identical requests share one call
  let selectedPeriodData = null; // { month, year } of the dashboard that is on screen
  let pickerYear = new Date().getFullYear();
  let selectedChartView = "MONTHLY";
  let preferredDateFormat = "DD MMM YYYY"; // replaced by the saved preference once it loads
  let chartRequestSequence = 0; // these sequence counters let a slow older response be ignored
  let dashboardLoadSequence = 0;
  let categories = [];
  let categoriesLoaded = false;
  let categoriesRequest = null; // the category load that is running right now
  let isSubmittingTransaction = false;
  let modalReturnFocus = null; // what had focus before the modal opened
  const svgNamespace = "http://www.w3.org/2000/svg"; // needed to create svg elements from js

  // true only for a whole number above zero, accepts a number or a numeric string
  function isValidCategoryId(value) {
    const id = typeof value === "number"
      ? value
      : typeof value === "string" && value.trim() !== "" ? Number(value) : NaN;
    return Number.isInteger(id) && id > 0;
  }

  // ---- sidebar menu (mobile) ----

  // inert stops keyboard and screen reader access to whatever is hidden
  function closeMenu({ restoreFocus = false } = {}) {
    sidebar.dataset.open = "false";
    sidebar.inert = mobileViewport.matches;
    sidebar.setAttribute("aria-hidden", String(mobileViewport.matches));
    mobileHeader.inert = false;
    mainContent.inert = false;
    menuButton.setAttribute("aria-expanded", "false");
    menuButton.setAttribute("aria-label", "Open navigation");
    scrim.hidden = true;
    if (restoreFocus && mobileViewport.matches) menuButton.focus();
  }

  function openMenu() {
    sidebar.inert = false;
    sidebar.setAttribute("aria-hidden", "false");
    sidebar.dataset.open = "true";
    mobileHeader.inert = true; // the page behind the menu can't be reached
    mainContent.inert = true;
    menuButton.setAttribute("aria-expanded", "true");
    menuButton.setAttribute("aria-label", "Close navigation");
    scrim.hidden = false;
    sidebar.querySelector("a[href]")?.focus();
  }

  // desktop shows the sidebar all the time, mobile starts with it closed
  function syncNavigation() {
    if (mobileViewport.matches) {
      closeMenu();
    } else {
      sidebar.dataset.open = "true";
      sidebar.inert = false;
      sidebar.setAttribute("aria-hidden", "false");
      mobileHeader.inert = false;
      mainContent.inert = false;
      menuButton.setAttribute("aria-expanded", "false");
      scrim.hidden = true;
    }
  }

  menuButton.addEventListener("click", () => {
    if (menuButton.getAttribute("aria-expanded") === "true") closeMenu({ restoreFocus: true });
    else openMenu();
  });
  scrim.addEventListener("click", () => closeMenu({ restoreFocus: true }));
  sidebar.addEventListener("click", (event) => {
    if (event.target.closest("a[href]") && mobileViewport.matches) closeMenu(); // close after picking a page
  });

  // the modal gets the keys first, then the menu
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !transactionModal.hidden) {
      event.preventDefault();
      closeTransactionModal();
    } else if (event.key === "Tab" && !transactionModal.hidden) {
      trapModalFocus(event);
    } else if (event.key === "Escape" && menuButton.getAttribute("aria-expanded") === "true") {
      closeMenu({ restoreFocus: true });
    } else if (event.key === "Escape" && !periodPopover.hidden) {
      event.preventDefault();
      closePeriodPicker({ restoreFocus: true });
    }
  });
  mobileViewport.addEventListener("change", syncNavigation);
  syncNavigation();

  // message bar at the top of the page, empty text hides it
  function setFeedback(message) {
    feedback.textContent = message;
    feedback.hidden = !message;
  }

  // ---- add transaction modal: field errors ----

  // the keys match the field names the api uses in its fieldErrors
  const transactionErrorTargets = {
    type: document.getElementById("transaction-type-error"),
    amount: document.getElementById("transaction-amount-error"),
    categoryId: document.getElementById("transaction-category-error"),
    transactionDate: document.getElementById("transaction-date-error"),
    note: document.getElementById("transaction-note-error")
  };

  const transactionFields = {
    type: transactionType,
    amount: transactionAmount,
    categoryId: transactionCategory,
    transactionDate,
    note: transactionNote
  };

  // shows or clears one field's message and flags the input as invalid
  function setTransactionFieldError(field, message) {
    const target = transactionErrorTargets[field];
    const input = transactionFields[field];
    if (!target || !input) return;
    target.textContent = message || "";
    input.setAttribute("aria-invalid", message ? "true" : "false");
  }

  function clearTransactionErrors() {
    Object.keys(transactionErrorTargets).forEach((field) => setTransactionFieldError(field, ""));
    formError.textContent = "";
    formError.hidden = true;
  }

  // message at the bottom of the modal
  function showTransactionFormError(message) {
    formError.textContent = message;
    formError.hidden = !message;
  }

  // today in the user's own timezone as yyyy-mm-dd
  function setTodayAsDefault() {
    const now = new Date();
    transactionDate.value = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
  }

  // ---- add transaction modal: categories ----

  // the category list follows the type dropdown, the backend rejects an expense in an income category
  function updateCategoryOptions() {
    const previousCategory = transactionCategory.value;
    const matching = categories.filter((category) => isValidCategoryId(category.id)
      && category.categoryType === transactionType.value);
    transactionCategory.replaceChildren(new Option("Choose a category", ""));
    matching.forEach((category) => transactionCategory.add(new Option(category.categoryName, String(category.id))));
    const selectionStillValid = matching.some((category) => String(category.id) === previousCategory);
    transactionCategory.value = selectionStillValid ? previousCategory : "";
    transactionCategory.disabled = !categoriesLoaded || matching.length === 0 || isSubmittingTransaction;
    submitTransactionButton.disabled = isSubmittingTransaction || !categoriesLoaded || matching.length === 0; // can't save without a matching category

    if (!categoriesLoaded) {
      categoryStatus.textContent = "Loading categories…";
      categoryStatus.hidden = false;
    } else if (matching.length === 0) {
      categoryStatus.textContent = `No ${transactionType.value.toLowerCase()} categories are available. A suitable category is required before you can save this transaction.`;
      categoryStatus.hidden = false;
      setTransactionFieldError("categoryId", "Create or select a matching category before continuing.");
    } else {
      categoryStatus.textContent = `Choose one of your ${transactionType.value.toLowerCase()} categories.`;
      categoryStatus.hidden = false;
      if (!selectionStillValid) setTransactionFieldError("categoryId", "");
    }
  }

  // loads the categories once, a second caller shares the running request, refresh forces a new load
  async function loadCategories({ refresh = false } = {}) {
    if (categoriesRequest) return categoriesRequest;
    if (categoriesLoaded && !refresh) return categories;
    categoriesLoaded = false;
    // never let old options enable a save while a refresh is running or has failed
    categories = [];
    categoryRetry.hidden = true;
    categoryStatus.textContent = "Loading categories…";
    categoryStatus.hidden = false;
    updateCategoryOptions();
    categoriesRequest = (async () => {
      try {
        const result = await window.NvpAuthApi.request("/api/categories");
        if (!Array.isArray(result)) throw new Error("Category information could not be read.");
        categories = result.filter((category) => isValidCategoryId(category?.id)
          && typeof category.categoryName === "string"
          && ["INCOME", "EXPENSE"].includes(category.categoryType)); // keeps only well formed ones
        categoriesLoaded = true;
        updateCategoryOptions();
      } catch (error) {
        categoriesLoaded = false;
        transactionCategory.disabled = true;
        submitTransactionButton.disabled = true;
        categoryStatus.textContent = error.message || "Categories could not be loaded. Please retry.";
        categoryStatus.hidden = false;
        categoryRetry.hidden = false;
        throw error;
      } finally {
        categoriesRequest = null;
      }
    })();
    return categoriesRequest;
  }

  // ---- add transaction modal: open, close, focus ----

  // everything behind the modal can't be tabbed into or read while it is open
  function setModalBackgroundInert(inert) {
    mainContent.inert = inert;
    sidebar.inert = inert || mobileViewport.matches;
    sidebar.setAttribute("aria-hidden", String(inert || mobileViewport.matches));
    mobileHeader.inert = inert;
  }

  function openTransactionModal() {
    if (!transactionModal.hidden) return;
    modalReturnFocus = document.activeElement;
    transactionSuccess.hidden = true;
    clearTransactionErrors();
    transactionForm.reset();
    transactionType.value = "EXPENSE";
    setTodayAsDefault();
    isSubmittingTransaction = false;
    closeTransactionButton.disabled = false;
    cancelTransactionButton.disabled = false;
    submitTransactionButton.textContent = "Save transaction";
    updateCategoryOptions();
    transactionModal.hidden = false;
    document.body.classList.add("transaction-modal-open");
    setModalBackgroundInert(true);
    transactionType.focus();
    loadCategories().catch(() => { /* the category status line has a retry button */ });
  }

  // can't be closed while a save is running
  function closeTransactionModal() {
    if (transactionModal.hidden || isSubmittingTransaction) return;
    transactionModal.hidden = true;
    document.body.classList.remove("transaction-modal-open");
    setModalBackgroundInert(false);
    if (modalReturnFocus instanceof HTMLElement) modalReturnFocus.focus();
  }

  // keeps Tab and Shift+Tab inside the modal, wraps from the last control to the first and back
  function trapModalFocus(event) {
    const focusable = [...transactionDialog.querySelectorAll(
      "button:not(:disabled):not([hidden]), input:not(:disabled), select:not(:disabled)"
    )].filter((element) => !element.hidden && element.getClientRects().length > 0);
    if (focusable.length === 0) {
      event.preventDefault();
      transactionDialog.focus();
      return;
    }
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    if (event.shiftKey && (document.activeElement === first || document.activeElement === transactionDialog)) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first.focus();
    }
  }

  // ---- add transaction modal: validate and save ----

  // browser side checks, the server checks again, this just saves a round trip
  function validateTransactionForm() {
    clearTransactionErrors();
    let firstInvalid = null;
    const invalid = (field, message) => {
      setTransactionFieldError(field, message);
      firstInvalid ||= transactionFields[field]; // remembers the first bad field so it can take focus
    };
    if (!["EXPENSE", "INCOME"].includes(transactionType.value)) invalid("type", "Choose income or expense.");
    if (!transactionAmount.value) invalid("amount", "Enter an amount.");
    else if (!transactionAmount.validity.valid || !Number.isFinite(transactionAmount.valueAsNumber)) {
      invalid("amount", "Enter an amount greater than zero with no more than two decimal places.");
    }
    if (!transactionCategory.value || transactionCategory.disabled) invalid("categoryId", "Choose a category for this transaction type.");
    if (!transactionDate.value || !transactionDate.validity.valid) invalid("transactionDate", "Choose a transaction date.");
    if (transactionNote.value.length > 255) invalid("note", "Keep the note to 255 characters or fewer."); // same as the column
    if (firstInvalid) {
      firstInvalid.focus();
      return false;
    }
    return true;
  }

  // puts the server's fieldErrors (from a 400) next to the matching fields
  function displayServerFieldErrors(fieldErrors = {}) {
    const supported = Object.keys(transactionErrorTargets);
    for (const field of supported) {
      if (fieldErrors[field]) setTransactionFieldError(field, fieldErrors[field]);
    }
  }

  async function submitTransaction(event) {
    event.preventDefault();
    if (isSubmittingTransaction || !validateTransactionForm()) return;

    // lock the whole form while the request runs
    isSubmittingTransaction = true;
    transactionForm.setAttribute("aria-busy", "true");
    submitTransactionButton.disabled = true;
    submitTransactionButton.textContent = "Saving…";
    closeTransactionButton.disabled = true;
    cancelTransactionButton.disabled = true;
    transactionType.disabled = true;
    transactionAmount.disabled = true;
    transactionCategory.disabled = true;
    transactionDate.disabled = true;
    transactionNote.disabled = true;
    showTransactionFormError("");

    try {
      await window.NvpAuthApi.request("/api/transactions", {
        method: "POST",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          categoryId: Number(transactionCategory.value),
          amount: Number(transactionAmount.value),
          transactionDate: transactionDate.value,
          type: transactionType.value,
          note: transactionNote.value.trim() || null // blank note goes as null
        })
      });

      // the request resolved so the transaction exists, unlock the form, close it and refresh the dashboard
      isSubmittingTransaction = false;
      transactionForm.removeAttribute("aria-busy");
      submitTransactionButton.disabled = false;
      closeTransactionButton.disabled = false;
      cancelTransactionButton.disabled = false;
      transactionType.disabled = false;
      transactionAmount.disabled = false;
      transactionDate.disabled = false;
      transactionNote.disabled = false;
      transactionForm.reset();
      setTodayAsDefault();
      closeTransactionModal();
      transactionSuccess.textContent = "Transaction added. Your overview is refreshing.";
      transactionSuccess.hidden = false;
      window.dispatchEvent(new CustomEvent("nvp:notification-refresh")); // tells the notification bell to reload
      const refreshed = await loadDashboard({ preserveChartView: true, forceRefresh: true });
      transactionSuccess.textContent = refreshed
        ? "Transaction added and your overview is up to date."
        : "Transaction added, but the overview could not refresh. Please retry the overview.";
      return;
    } catch (error) {
      if (error.status === 400 && error.details?.fieldErrors) displayServerFieldErrors(error.details.fieldErrors);
      if (error.status === 404) setTransactionFieldError("categoryId", "That category is no longer available. Reload categories and try again.");
      showTransactionFormError(error.message || (error.status === 404
          ? "The selected category could not be found."
          : "The transaction could not be saved. Please review your details and try again."));
    } finally {
      // only runs the unlock on a failure, the success path already did it above
      if (isSubmittingTransaction) {
        isSubmittingTransaction = false;
        transactionForm.removeAttribute("aria-busy");
        submitTransactionButton.disabled = false;
        submitTransactionButton.textContent = "Save transaction";
        closeTransactionButton.disabled = false;
        cancelTransactionButton.disabled = false;
        transactionType.disabled = false;
        transactionAmount.disabled = false;
        transactionDate.disabled = false;
        transactionNote.disabled = false;
        updateCategoryOptions();
      }
    }
  }

  // ---- formatting and chart drawing helpers ----

  const zarFormatter = new Intl.NumberFormat("en-ZA", {
    style: "currency",
    currency: "ZAR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  // (11, 2026) becomes "November 2026", UTC so the month never shifts
  function formatPeriod(month, year) {
    return new Intl.DateTimeFormat("en-ZA", { month: "long", year: "numeric", timeZone: "UTC" })
      .format(new Date(Date.UTC(year, month - 1, 1)));
  }

  // Keep the trigger and month states in sync with the dashboard period
  function renderPeriodPicker() {
    const now = new Date();
    const currentMonth = now.getMonth() + 1;
    const currentYear = now.getFullYear();
    const displayedPeriod = selectedPeriodData || { month: currentMonth, year: currentYear };
    periodLabel.textContent = formatPeriod(displayedPeriod.month, displayedPeriod.year);
    periodToggle.setAttribute("aria-label", `Choose financial summary month, ${periodLabel.textContent}`);
    periodYearLabel.textContent = String(pickerYear);
    previousYearButton.disabled = periodToggle.disabled || pickerYear <= 1;
    nextYearButton.disabled = periodToggle.disabled || pickerYear >= 9999;

    periodMonthButtons.forEach((button) => {
      const month = Number(button.dataset.periodMonth);
      const selected = selectedPeriodData?.year === pickerYear && selectedPeriodData.month === month;
      const current = currentYear === pickerYear && currentMonth === month;
      button.classList.toggle("is-selected", selected);
      button.classList.toggle("is-current", current);
      button.setAttribute("aria-pressed", String(selected));
      if (current) button.setAttribute("aria-current", "date");
      else button.removeAttribute("aria-current");
      button.disabled = periodToggle.disabled;
    });
  }

  function closePeriodPicker({ restoreFocus = false } = {}) {
    periodPopover.hidden = true;
    periodToggle.setAttribute("aria-expanded", "false");
    if (restoreFocus) periodToggle.focus();
  }

  function openPeriodPicker() {
    if (periodToggle.disabled) return;
    pickerYear = selectedPeriodData?.year ?? new Date().getFullYear();
    renderPeriodPicker();
    periodPopover.hidden = false;
    periodToggle.setAttribute("aria-expanded", "true");
    const selectedButton = periodMonthButtons.find((button) => button.getAttribute("aria-pressed") === "true");
    (selectedButton || periodMonthButtons[0]).focus();
  }

  // Reuse the dashboard request path so the summary and dependent sections stay aligned
  async function choosePeriod(month, year) {
    closePeriodPicker({ restoreFocus: true });
    if (selectedPeriodData?.month === month && selectedPeriodData?.year === year) return;

    const previousPeriod = selectedPeriodData;
    const loaded = await loadDashboard({
      preserveChartView: true,
      targetPeriod: { month, year }
    });
    if (!loaded && selectedPeriodData === previousPeriod) renderPeriodPicker();
  }

  // creates an svg element with its attributes, optional text content
  function svgElement(name, attributes = {}, content = null) {
    const element = document.createElementNS(svgNamespace, name);
    for (const [key, value] of Object.entries(attributes)) element.setAttribute(key, String(value));
    if (content !== null) element.textContent = content;
    return element;
  }

  // a chart number must be a real number, anything else fails the whole chart instead of drawing nonsense
  function readChartValue(value) {
    if (value === null || value === undefined || !Number.isFinite(Number(value))) {
      throw new Error("The chart data could not be read. Please try again.");
    }
    return Number(value);
  }

  // label for a chart point, yearly buckets are months, the others are days
  function chartDateLabel(period, view, compact = false) {
    if (view === "YEARLY") {
      const date = new Date(`${period}-01T00:00:00Z`);
      return new Intl.DateTimeFormat("en-ZA", { month: compact ? "short" : "long", year: compact ? undefined : "numeric", timeZone: "UTC" }).format(date);
    }
    const date = new Date(`${period}T00:00:00Z`);
    return new Intl.DateTimeFormat("en-ZA", compact
      ? { weekday: "short", timeZone: "UTC" }
      : { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" }).format(date);
  }

  // rounds the top of the y axis up to 1, 2, 5 or 10 times a power of ten, so the guide lines get tidy numbers
  function niceUpperBound(maximum) {
    if (maximum <= 0) return 1;
    const power = 10 ** Math.floor(Math.log10(maximum));
    const fraction = maximum / power;
    const niceFraction = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 5 ? 5 : 10;
    return niceFraction * power;
  }

  // draws the income and expense lines, the buckets come from the api already totalled
  function renderChart(chart) {
    if (!chart || chart.view !== selectedChartView || !Array.isArray(chart.buckets) || chart.buckets.length === 0) {
      throw new Error("The selected chart period could not be read. Please try again.");
    }
    const values = chart.buckets.map((bucket) => ({
      period: bucket.period,
      income: readChartValue(bucket.incomeTotal),
      expenses: readChartValue(bucket.expenseTotal)
    }));
    const maximum = niceUpperBound(Math.max(0, ...values.flatMap((bucket) => [bucket.income, bucket.expenses])));

    // plot area inside the svg viewbox
    const left = 66;
    const right = 944;
    const top = 22;
    const bottom = 302;
    const width = right - left;
    const height = bottom - top;
    const xAt = (index) => values.length === 1 ? left + width / 2 : left + index * width / (values.length - 1);
    const yAt = (amount) => bottom - (amount / maximum) * height; // svg y grows downwards, so the maths is flipped
    chartGridLines.replaceChildren();
    chartAxisLabels.replaceChildren();
    chartSeries.replaceChildren();

    // five light horizontal guides with the amounts on the left
    for (let index = 0; index <= 4; index += 1) {
      const amount = maximum * (4 - index) / 4;
      const y = top + height * index / 4;
      chartGridLines.append(svgElement("line", { x1: left, y1: y, x2: right, y2: y, class: "chart-grid-line" }));
      chartAxisLabels.append(svgElement("text", { x: left - 12, y: y + 4, class: "chart-axis-label chart-y-label" },
        new Intl.NumberFormat("en-ZA", { notation: maximum >= 10000 ? "compact" : "standard", maximumFractionDigits: 1 }).format(amount)));
    }

    // a month has up to 31 days, so only some of them get a label
    const labelStride = selectedChartView === "MONTHLY" ? Math.max(1, Math.ceil(values.length / 7)) : 1;

    values.forEach((bucket, index) => {
      const lastIndex = index === values.length - 1;
      if (index % labelStride === 0 || lastIndex) {
        const label = selectedChartView === "WEEKLY"
          ? chartDateLabel(bucket.period, selectedChartView, true)
          : selectedChartView === "YEARLY"
            ? new Intl.DateTimeFormat("en-ZA", { month: "short", timeZone: "UTC" }).format(new Date(`${bucket.period}-01T00:00:00Z`))
            : new Intl.DateTimeFormat("en-ZA", { day: "numeric", timeZone: "UTC" }).format(new Date(`${bucket.period}T00:00:00Z`));
        chartAxisLabels.append(svgElement("text", { x: xAt(index), y: bottom + 26, class: "chart-axis-label chart-x-label" }, label));
      }
    });

    const series = [
      { key: "income", name: "Income", colorClass: "income", totalKey: "income" },
      { key: "expenses", name: "Expenses", colorClass: "expense", totalKey: "expenses" }
    ];

    // soft fade under each line
    const defs = svgElement("defs", { class: "chart-svg-defs" });
    const incomeGradient = svgElement("linearGradient", { id: "income-area-fill", x1: "0", x2: "0", y1: "0", y2: "1" });
    incomeGradient.append(svgElement("stop", { offset: "0%", "stop-color": "#4c78bd", "stop-opacity": ".13" }));
    incomeGradient.append(svgElement("stop", { offset: "100%", "stop-color": "#4c78bd", "stop-opacity": "0" }));
    const expenseGradient = svgElement("linearGradient", { id: "expense-area-fill", x1: "0", x2: "0", y1: "0", y2: "1" });
    expenseGradient.append(svgElement("stop", { offset: "0%", "stop-color": "#9c91c5", "stop-opacity": ".14" }));
    expenseGradient.append(svgElement("stop", { offset: "100%", "stop-color": "#9c91c5", "stop-opacity": "0" }));
    defs.append(incomeGradient, expenseGradient);
    chartSeries.append(defs);

    // one area, one line and a point per bucket for each series
    for (const item of series) {
      const points = values.map((bucket, index) => ({ x: xAt(index), y: yAt(bucket[item.key]), bucket }));
      const linePath = points.map((point, index) => `${index === 0 ? "M" : "L"}${point.x},${point.y}`).join(" ");
      const areaPath = `${linePath} L${right},${bottom} L${left},${bottom} Z`; // closes the shape along the bottom
      chartSeries.append(svgElement("path", { d: areaPath, class: `chart-${item.colorClass}-area` }));
      chartSeries.append(svgElement("path", { d: linePath, class: `chart-${item.colorClass}-line` }));
      for (const point of points) {
        const amount = point.bucket[item.key];
        const periodLabel = chartDateLabel(point.bucket.period, selectedChartView);
        const tooltip = `${periodLabel} · ${item.name}: ${zarFormatter.format(amount)}`;
        // each point is focusable and has a label, so the chart works with a keyboard and a screen reader
        const marker = svgElement("circle", {
          cx: point.x,
          cy: point.y,
          r: amount === 0 ? 2.6 : 4,
          class: `chart-point chart-${item.colorClass}-point`,
          tabindex: "0",
          role: "img",
          "aria-label": tooltip
        });
        marker.append(svgElement("title", {}, tooltip)); // the hover tooltip
        chartSeries.append(marker);
      }
    }

    // captions above the chart and the hidden description for screen readers
    const periodDescription = selectedChartView === "WEEKLY"
      ? `${chartDateLabel(chart.startDate, "WEEKLY")} to ${chartDateLabel(chart.endDate, "WEEKLY")}`
      : selectedChartView === "YEARLY"
        ? String(selectedPeriodData.year)
        : formatPeriod(selectedPeriodData.month, selectedPeriodData.year);
    chartPeriod.textContent = selectedChartView === "YEARLY"
      ? `Monthly activity across ${periodDescription}.`
      : selectedChartView === "WEEKLY"
        ? `Daily activity, ${periodDescription}. Summary cards remain on ${formatPeriod(selectedPeriodData.month, selectedPeriodData.year)}.`
        : `Daily activity across ${periodDescription}.`;
    document.getElementById("chart-svg-title").textContent = `${selectedChartView.toLowerCase()} income and expenses`;
    document.getElementById("chart-svg-description").textContent = `${values.length} API-provided periods from ${chart.startDate} to ${chart.endDate}. Income is cobalt blue and expenses are lavender. Each plotted point has a keyboard-accessible label with its date and amount.`;
    chartStatus.hidden = true;
    chartError.hidden = true;
    chartPlot.hidden = false;
    chartEmpty.hidden = values.some((bucket) => bucket.income !== 0 || bucket.expenses !== 0); // empty message only when everything is zero
  }

  function setChartLoading() {
    chartStatus.textContent = "Loading chart data…";
    chartStatus.hidden = false;
    chartError.hidden = true;
    chartPlot.hidden = true;
    chartEmpty.hidden = true;
  }

  function setChartError(message) {
    chartStatus.hidden = true;
    chartPlot.hidden = true;
    chartEmpty.hidden = true;
    chartErrorMessage.textContent = message || "The chart could not be loaded. Please try again.";
    chartError.hidden = false;
  }

  // ---- budget cards ----

  // a budget number must be a real number, otherwise the card would show a wrong figure
  function budgetAmount(value, label) {
    if (value === null || value === undefined || !Number.isFinite(Number(value))) {
      throw new Error(`Budget ${label.toLowerCase()} data could not be read.`);
    }
    return Number(value);
  }

  // one label and amount pair inside a budget card
  function budgetDetail(label, value, className = "") {
    const detail = document.createElement("div");
    detail.className = "budget-detail";
    const caption = document.createElement("span");
    caption.className = "budget-detail-label";
    caption.textContent = label;
    const amount = document.createElement("strong");
    amount.className = `budget-detail-value ${className}`.trim();
    amount.textContent = zarFormatter.format(value);
    detail.append(caption, amount);
    return detail;
  }

  // every number and the alert status come from the backend, this only draws them
  function renderBudgets(budgets) {
    if (!Array.isArray(budgets)) throw new Error("Budget information could not be read. Please try again.");
    budgetsGrid.replaceChildren();
    budgetsPeriod.textContent = `${formatPeriod(selectedPeriodData.month, selectedPeriodData.year)} · Limits and category spending`;
    budgetsStatus.hidden = true;
    budgetsGrid.hidden = budgets.length === 0;
    budgetsEmpty.hidden = budgets.length !== 0;

    for (const budget of budgets) {
      const categoryName = typeof budget.categoryName === "string" ? budget.categoryName.trim() : "";
      const status = String(budget.alertStatus || "").toUpperCase();
      if (!categoryName || !["NORMAL", "WARNING", "EXCEEDED"].includes(status)) {
        throw new Error("A budget entry could not be displayed. Please try again.");
      }
      const limit = budgetAmount(budget.monthlyLimit, "limit");
      const spent = budgetAmount(budget.amountSpent, "spent amount");
      const remaining = budgetAmount(budget.remainingAmount, "remaining amount");
      const percentage = budgetAmount(budget.percentageUsed, "percentage");
      const safeProgress = Math.min(100, Math.max(0, percentage)); // the bar stops at 100 even when over budget

      const card = document.createElement("article");
      card.className = `budget-card status-${status.toLowerCase()}`;

      // category name and status badge
      const top = document.createElement("div");
      top.className = "budget-card-top";
      const heading = document.createElement("h3");
      heading.className = "budget-category";
      heading.textContent = categoryName;
      const badge = document.createElement("span");
      badge.className = `budget-status status-${status.toLowerCase()}`;
      badge.textContent = status;
      top.append(heading, badge);

      // percentage used and the progress bar
      const progressHead = document.createElement("div");
      progressHead.className = "budget-progress-heading";
      const progressLabel = document.createElement("span");
      progressLabel.textContent = "Budget used";
      const percentageLabel = document.createElement("strong");
      percentageLabel.textContent = `${percentage.toLocaleString("en-ZA", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}%`;
      progressHead.append(progressLabel, percentageLabel);
      const track = document.createElement("div");
      track.className = "budget-progress-track";
      track.setAttribute("role", "progressbar");
      track.setAttribute("aria-label", `${categoryName} budget used`);
      track.setAttribute("aria-valuemin", "0");
      track.setAttribute("aria-valuemax", "100");
      track.setAttribute("aria-valuenow", String(safeProgress));
      track.setAttribute("aria-valuetext", `${percentage.toLocaleString("en-ZA", { maximumFractionDigits: 2 })}% used; ${zarFormatter.format(spent)} spent of ${zarFormatter.format(limit)}.`);
      const fill = document.createElement("span");
      fill.className = "budget-progress-fill";
      fill.style.width = `${safeProgress}%`;
      track.append(fill);

      // limit, spent and remaining
      const details = document.createElement("div");
      details.className = "budget-details";
      details.append(
        budgetDetail("Monthly limit", limit),
        budgetDetail("Spent", spent),
        budgetDetail("Remaining", remaining, remaining < 0 ? "is-negative" : "")
      );
      card.append(top, progressHead, track, details);
      if (remaining < 0) {
        const overage = document.createElement("p");
        overage.className = "budget-overage";
        overage.textContent = `Over budget by ${zarFormatter.format(Math.abs(remaining))}`;
        card.append(overage);
      }
      budgetsGrid.append(card);
    }
  }

  // ---- recent transactions ----

  // formats a date the way the user chose in settings, the backend always sends yyyy-mm-dd
  function transactionDateLabel(value) {
    if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return "Date unavailable";
    const date = new Date(`${value}T00:00:00Z`);
    if (Number.isNaN(date.getTime())) return "Date unavailable";
    if (preferredDateFormat === "DD/MM/YYYY") return `${String(date.getUTCDate()).padStart(2, "0")}/${String(date.getUTCMonth() + 1).padStart(2, "0")}/${date.getUTCFullYear()}`;
    if (preferredDateFormat === "YYYY-MM-DD") return value;
    return new Intl.DateTimeFormat("en-ZA", {
      day: "numeric", month: "short", year: "numeric", timeZone: "UTC"
    }).format(date);
  }

  // shows up to three rows, the backend already limits it but slice keeps it safe
  function renderTransactions(transactions) {
    if (!Array.isArray(transactions)) throw new Error("Recent transaction data could not be read.");
    transactionsList.replaceChildren();
    const recent = transactions.slice(0, 3);
    transactionsStatus.hidden = true;
    transactionsList.hidden = recent.length === 0;
    transactionsEmpty.hidden = recent.length !== 0;

    recent.forEach((transaction) => {
      const type = String(transaction.type || "").toUpperCase();
      if (!["INCOME", "EXPENSE"].includes(type)) {
        throw new Error("A recent transaction could not be displayed. Please try again.");
      }
      if (transaction.amount === null || transaction.amount === undefined || !Number.isFinite(Number(transaction.amount))) {
        throw new Error("A recent transaction amount could not be read.");
      }
      const amount = Math.abs(Number(transaction.amount));
      const categoryName = typeof transaction.categoryName === "string" && transaction.categoryName.trim()
        ? transaction.categoryName.trim()
        : "Category unavailable";
      const item = document.createElement("li");
      item.className = `transaction-row transaction-${type.toLowerCase()}`;

      // category, note and date on the left
      const copy = document.createElement("div");
      copy.className = "transaction-copy";
      const category = document.createElement("h3");
      category.className = "transaction-category";
      category.textContent = categoryName;
      copy.append(category);
      if (typeof transaction.note === "string" && transaction.note.trim()) {
        const note = document.createElement("p");
        note.className = "transaction-note";
        note.textContent = transaction.note.trim();
        copy.append(note);
      }
      const date = document.createElement("time");
      date.className = "transaction-date";
      if (typeof transaction.transactionDate === "string" && /^\d{4}-\d{2}-\d{2}$/.test(transaction.transactionDate)) {
        date.dateTime = transaction.transactionDate;
      }
      date.textContent = transactionDateLabel(transaction.transactionDate);
      copy.append(date);

      // type tag and signed amount on the right
      const typeLabel = document.createElement("span");
      typeLabel.className = `transaction-type type-${type.toLowerCase()}`;
      typeLabel.textContent = type;
      const amountLabel = document.createElement("strong");
      amountLabel.className = `transaction-amount amount-${type.toLowerCase()}`;
      const sign = type === "INCOME" ? "+" : "−";
      amountLabel.textContent = `${sign}${zarFormatter.format(amount)}`;
      amountLabel.setAttribute("aria-label", `${type === "INCOME" ? "Income" : "Expense"}: ${zarFormatter.format(amount)}`);

      item.append(copy, typeLabel, amountLabel);
      transactionsList.append(item);
    });
  }

  // ---- dashboard requests and chart view ----

  // the week the weekly chart shows, today when the selected month is this month, otherwise the 1st
  function weekDateForSelectedMonth(period = selectedPeriodData) {
    const today = new Date();
    if (today.getFullYear() === period.year && today.getMonth() + 1 === period.month) {
      return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
    }
    return `${period.year}-${String(period.month).padStart(2, "0")}-01`;
  }

  // one place that calls /api/dashboard, an identical request already running is shared unless force is set
  function requestDashboard(query, { force = false } = {}) {
    const key = query.toString();
    if (!force && pendingDashboardRequests.has(key)) return pendingDashboardRequests.get(key);
    let request;
    request = window.NvpAuthApi.request(`/api/dashboard${key ? `?${key}` : ""}`).finally(() => {
      if (pendingDashboardRequests.get(key) === request) pendingDashboardRequests.delete(key);
    });
    pendingDashboardRequests.set(key, request);
    return request;
  }

  // switches the chart between monthly, weekly and yearly, only the chart is reloaded, the cards stay
  async function selectChartView(view) {
    if (!selectedPeriodData || !["MONTHLY", "WEEKLY", "YEARLY"].includes(view)) return;
    if (view === selectedChartView && !chartError.hidden) {
      // retry the failed view rather than issuing a new request for the active one
    } else if (view === selectedChartView && !chartPlot.hidden) {
      return; // already showing this view
    }
    selectedChartView = view;
    chartButtons.forEach((button) => {
      const active = button.dataset.chartView === view;
      button.classList.toggle("is-active", active);
      button.setAttribute("aria-pressed", String(active));
    });
    const sequence = ++chartRequestSequence;
    setChartLoading();
    const query = new URLSearchParams({
      month: String(selectedPeriodData.month),
      year: String(selectedPeriodData.year),
      chartView: view
    });
    if (view === "WEEKLY") query.set("weekOf", weekDateForSelectedMonth());
    try {
      const dashboard = await requestDashboard(query);
      if (sequence !== chartRequestSequence) return; // a newer click has started, drop this one
      renderChart(dashboard.chart);
    } catch (error) {
      if (sequence !== chartRequestSequence) return;
      setChartError(error.message);
    }
  }

  function showLoading() {
    summaryStatus.textContent = "Loading your financial overview…";
    summaryStatus.hidden = false;
    summaryGrid.hidden = true;
    emptySummary.hidden = true;
  }

  // fills one summary card, signed ones go green or red depending on the sign
  function setMetric(element, value, tone) {
    const amount = Number(value);
    element.textContent = zarFormatter.format(amount);
    element.classList.remove("is-positive", "is-negative");
    if (tone === "signed") element.classList.add(amount < 0 ? "is-negative" : "is-positive");
  }

  // checks the response is complete before drawing anything, a half valid summary is never shown
  function renderDashboard(dashboard) {
    const period = dashboard?.selectedMonth;
    const summary = dashboard?.summary;
    const month = Number(period?.month);
    const year = Number(period?.year);
    const values = summary && [
      summary.incomeTotal,
      summary.expenseTotal,
      summary.netCashFlow,
      summary.budgetRemainingTotal
    ];
    if (!Number.isInteger(month) || month < 1 || month > 12 || !Number.isInteger(year) || year < 1
        || !values || values.some((value) => value === null || value === undefined || !Number.isFinite(Number(value)))) {
      throw new Error("The financial overview could not be read. Please try again.");
    }

    const periodText = formatPeriod(month, year);
    renderPeriodPicker();
    summaryPeriod.textContent = `${periodText} at a glance.`;
    setMetric(metricElements.incomeTotal, summary.incomeTotal, "positive");
    setMetric(metricElements.expenseTotal, summary.expenseTotal, "neutral");
    setMetric(metricElements.netCashFlow, summary.netCashFlow, "signed");
    setMetric(metricElements.budgetRemainingTotal, summary.budgetRemainingTotal, "signed");

    summaryStatus.hidden = true;
    summaryGrid.hidden = false;
    emptySummary.hidden = !(Number(summary.incomeTotal) === 0 && Number(summary.expenseTotal) === 0); // empty message only for a month with no activity
  }

  // loads everything on the page in one dashboard call, returns true when it worked
  // preserveChartView keeps the chart on the view the user picked, forceRefresh skips the shared request
  async function loadDashboard({ preserveChartView = false, forceRefresh = false, targetPeriod = null } = {}) {
    const sequence = ++dashboardLoadSequence;
    setFeedback("");
    showLoading();
    setChartLoading();
    chartRequestSequence += 1; // cancels any chart request still running
    chartButtons.forEach((button) => { button.disabled = true; });
    periodToggle.disabled = true;
    renderPeriodPicker();
    retryButton.hidden = true;
    retryButton.disabled = true;
    try {
      const query = new URLSearchParams();
      const requestedPeriod = targetPeriod || (preserveChartView ? selectedPeriodData : null);
      if (requestedPeriod) {
        query.set("month", String(requestedPeriod.month));
        query.set("year", String(requestedPeriod.year));
        query.set("chartView", selectedChartView);
        if (selectedChartView === "WEEKLY") query.set("weekOf", weekDateForSelectedMonth(requestedPeriod));
      }
      const dashboard = await requestDashboard(query, { force: forceRefresh });
      if (sequence !== dashboardLoadSequence) return false; // a newer load has started, drop this one
      const user = dashboard?.currentUser;
      if (!user?.fullName || !user?.email) {
        throw new Error("Your account details could not be read. Please try again.");
      }

      // account details in the sidebar and the welcome heading
      accountName.textContent = user.fullName;
      accountEmail.textContent = user.email;
      welcomeName.textContent = user.fullName;
      avatar.textContent = user.fullName.trim().charAt(0).toLocaleUpperCase() || "•";
      document.title = `Overview — ${user.fullName} | NVP LEDGER`;
      selectedPeriodData = {
        month: Number(dashboard.selectedMonth.month),
        year: Number(dashboard.selectedMonth.year)
      };
      pickerYear = selectedPeriodData.year;
      renderPeriodPicker();
      renderDashboard(dashboard);
      renderBudgets(dashboard.budgets);
      selectedChartView = preserveChartView && ["MONTHLY", "WEEKLY", "YEARLY"].includes(selectedChartView)
        ? selectedChartView
        : "MONTHLY";
      chartButtons.forEach((button) => { button.disabled = false; });
      chartButtons.forEach((button) => {
        const active = button.dataset.chartView === selectedChartView;
        button.classList.toggle("is-active", active);
        button.setAttribute("aria-pressed", String(active));
      });
      try {
        renderChart(dashboard.chart);
      } catch (chartLoadError) {
        setChartError(chartLoadError.message); // a bad chart shouldn't hide the rest of the page
      }
      renderTransactions(dashboard.recentTransactions);
      setFeedback("");
      return true;
    } catch (error) {
      if (sequence !== dashboardLoadSequence) return false;
      summaryStatus.hidden = true;
      summaryGrid.hidden = true;
      chartButtons.forEach((button) => { button.disabled = true; });
      setChartError(error.message);
      budgetsStatus.textContent = "Budget details are unavailable until the overview loads.";
      budgetsStatus.hidden = false;
      budgetsGrid.hidden = true;
      budgetsEmpty.hidden = true;
      transactionsStatus.textContent = "Recent transactions are unavailable until the overview loads.";
      transactionsStatus.hidden = false;
      transactionsList.hidden = true;
      transactionsEmpty.hidden = true;
      setFeedback(error.message || "We could not load your account. Check your connection and try again.");
      retryButton.hidden = false;
      return false;
    } finally {
      if (sequence === dashboardLoadSequence) {
        retryButton.disabled = false;
        periodToggle.disabled = false;
        renderPeriodPicker();
      }
    }
  }

  // ---- wiring ----

  // Month and year controls keep their selected state when a dashboard request fails
  periodToggle.addEventListener("click", () => {
    if (periodPopover.hidden) openPeriodPicker();
    else closePeriodPicker();
  });
  previousYearButton.addEventListener("click", () => {
    if (pickerYear > 1) { pickerYear -= 1; renderPeriodPicker(); }
  });
  nextYearButton.addEventListener("click", () => {
    if (pickerYear < 9999) { pickerYear += 1; renderPeriodPicker(); }
  });
  periodMonthButtons.forEach((button) => {
    button.addEventListener("click", () => choosePeriod(Number(button.dataset.periodMonth), pickerYear));
  });
  document.addEventListener("click", (event) => {
    if (!periodPopover.hidden && !periodControl.contains(event.target)) closePeriodPicker();
  });
  periodControl.addEventListener("focusout", () => {
    window.requestAnimationFrame(() => {
      if (!periodPopover.hidden && !periodControl.contains(document.activeElement)) closePeriodPicker();
    });
  });
  retryButton.addEventListener("click", () => loadDashboard({
    preserveChartView: Boolean(selectedPeriodData),
    targetPeriod: selectedPeriodData
  }));
  chartButtons.forEach((button) => {
    button.addEventListener("click", () => selectChartView(button.dataset.chartView));
  });
  chartRetry.addEventListener("click", () => selectChartView(selectedChartView));
  openTransactionButton.addEventListener("click", openTransactionModal);
  closeTransactionButton.addEventListener("click", closeTransactionModal);
  cancelTransactionButton.addEventListener("click", closeTransactionModal);
  transactionModal.addEventListener("click", (event) => {
    if (event.target === transactionModal) closeTransactionModal(); // click on the backdrop
  });
  transactionType.addEventListener("change", () => {
    setTransactionFieldError("categoryId", "");
    updateCategoryOptions(); // new type means a new category list
  });
  categoryRetry.addEventListener("click", () => loadCategories({ refresh: true }).catch(() => { /* the status line shows the error */ }));
  transactionForm.addEventListener("submit", submitTransaction);

  signoutButton.addEventListener("click", async () => {
    setFeedback("");
    signoutButton.disabled = true;
    signoutButton.querySelector("span").textContent = "Signing out…";
    try {
      // the helper fetches a fresh csrf token before it posts the logout
      await window.NvpAuthApi.logout();
      window.location.assign("/login.html?loggedOut=1");
    } catch (error) {
      if (mobileViewport.matches && menuButton.getAttribute("aria-expanded") === "true") {
        closeMenu({ restoreFocus: true });
      }
      setFeedback(error.message || "Sign out failed. Please try again.");
      retryButton.hidden = true;
      signoutButton.disabled = false;
      signoutButton.querySelector("span").textContent = "Sign out";
    }
  });

  // the saved date format, runs alongside the dashboard load
  window.NvpAuthApi.request("/api/users/me/preferences").then((preferences) => {
    if (["DD MMM YYYY", "DD/MM/YYYY", "YYYY-MM-DD"].includes(preferences?.dateFormat)) {
      preferredDateFormat = preferences.dateFormat;
      if (selectedPeriodData?.recentTransactions) renderTransactions(selectedPeriodData.recentTransactions);
    }
  }).catch(() => { /* keeps the standard date display when preferences are unavailable */ });

  loadDashboard(); // first load when the page opens
});
