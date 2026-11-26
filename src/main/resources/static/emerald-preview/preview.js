// The preview uses live dashboard data; it does not create sample account values
document.addEventListener("DOMContentLoaded", () => {
  const $ = (selector) => document.querySelector(selector);

  // Keep the page elements in one place so the rendering functions stay readable
  const elements = {
    menu: $("#ep-menu-toggle"),
    sidebar: $("#ep-sidebar"),
    scrim: $("#ep-scrim"),
    userName: $("#ep-user-name"),
    userEmail: $("#ep-user-email"),
    welcomeName: $("#ep-welcome-name"),
    avatar: $("#ep-avatar"),
    period: $("#ep-period-label"),
    pageMessage: $("#ep-page-message"),
    pageError: $("#ep-page-error"),
    pageErrorText: $("#ep-page-error-text"),
    retry: $("#ep-retry"),
    summary: $("#ep-summary"),
    income: $("#ep-income-total"),
    expenses: $("#ep-expense-total"),
    net: $("#ep-net-cash-flow"),
    budgetRemaining: $("#ep-budget-remaining"),
    chartButtons: [...document.querySelectorAll("[data-ep-chart-view]")],
    chartStatus: $("#ep-chart-status"),
    chartError: $("#ep-chart-error"),
    chartErrorText: $("#ep-chart-error-text"),
    chartRetry: $("#ep-chart-retry"),
    chartEmpty: $("#ep-chart-empty"),
    chartWrap: $("#ep-chart-wrap"),
    chart: $("#ep-chart"),
    chartDesc: $("#ep-chart-svg-desc"),
    grid: $("#ep-chart-grid"),
    labels: $("#ep-chart-labels"),
    lines: $("#ep-chart-lines"),
    budgets: $("#ep-budget-list"),
    budgetStatus: $("#ep-budget-status"),
    budgetEmpty: $("#ep-budget-empty"),
    budgetPeriod: $("#ep-budget-period"),
    transactions: $("#ep-transactions"),
    transactionStatus: $("#ep-transactions-status"),
    transactionEmpty: $("#ep-transactions-empty"),
    signout: $("#ep-signout")
  };

  // Use South African Rand formatting anywhere a financial amount is displayed
  const currency = new Intl.NumberFormat("en-ZA", {
    style: "currency",
    currency: "ZAR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  // Share matching in-flight dashboard requests and track chart changes
  const requestCache = new Map();
  let selectedMonthYear = null;
  let currentView = "MONTHLY";
  let viewSequence = 0;
  let lastTrigger = null;

  // Validate numbers from the API before using them in calculations or display
  function toNumber(value, label) {
    const number = Number(value);
    if (value === null || value === undefined || !Number.isFinite(number)) {
      throw new Error(`${label} data could not be read.`);
    }
    return number;
  }

  function formatMoney(value) {
    return currency.format(toNumber(value, "Financial"));
  }

  // Format a month using UTC so the displayed month does not shift by timezone
  function formatPeriod(month, year) {
    return new Intl.DateTimeFormat("en-ZA", {
      month: "long",
      year: "numeric",
      timeZone: "UTC"
    }).format(new Date(Date.UTC(year, month - 1, 1)));
  }

  function goToLogin() {
    window.location.assign("/login.html?expired=1");
  }

  // Fetch dashboard data with the current session cookie
  async function getDashboard(params = new URLSearchParams()) {
    const query = params.toString();
    const key = query || "default";

    // Reuse an identical request while it is still in progress
    if (requestCache.has(key)) return requestCache.get(key);

    const url = `/api/dashboard${query ? `?${query}` : ""}`;
    const pending = fetch(url, {
      method: "GET",
      credentials: "same-origin",
      cache: "no-store",
      headers: { Accept: "application/json" }
    }).then(async (response) => {
      // A login redirect or rejected session sends the user back to sign in
      if ((response.status === 401 || response.status === 403)
          || (response.redirected && new URL(response.url).pathname.endsWith("login.html"))) {
        goToLogin();
        throw new Error("Your session has expired. Please sign in again.");
      }

      if (!response.ok) {
        throw new Error(`Dashboard request failed (${response.status}).`);
      }

      // A non-JSON response usually means the request reached a login page
      if (!(response.headers.get("content-type") || "").includes("application/json")) {
        goToLogin();
        throw new Error("Please sign in to view your dashboard.");
      }

      return response.json();
    }).finally(() => {
      // Remove the request after it finishes so later refreshes get fresh data
      if (requestCache.get(key) === pending) requestCache.delete(key);
    });

    requestCache.set(key, pending);
    return pending;
  }

  // Show one page-level error and explain which sections depend on the dashboard response
  function showPageError(message) {
    elements.pageMessage.hidden = true;
    elements.pageErrorText.textContent =
      message || "The dashboard could not be loaded. Check your connection and retry.";
    elements.pageError.hidden = false;
    elements.summary.hidden = true;
    elements.budgetStatus.textContent =
      "Budget details are unavailable until the overview loads.";
    elements.transactionStatus.textContent =
      "Recent transactions are unavailable until the overview loads.";
  }

  // Populate the summary from API values; keep the selected month for chart requests
  function renderSummary(data) {
    const period = data?.selectedMonth;
    const summary = data?.summary;
    const month = Number(period?.month);
    const year = Number(period?.year);

    if (!Number.isInteger(month) || month < 1 || month > 12
        || !Number.isInteger(year) || year < 1) {
      throw new Error("The selected month could not be read.");
    }

    selectedMonthYear = { month, year };
    elements.period.textContent = formatPeriod(month, year);
    elements.budgetPeriod.textContent =
      `${formatPeriod(month, year)} · Spending against monthly limits`;
    elements.income.textContent = formatMoney(summary?.incomeTotal);
    elements.expenses.textContent = formatMoney(summary?.expenseTotal);

    // Colour net cash flow and budget remaining by whether each amount is negative
    const net = toNumber(summary?.netCashFlow, "Net cash flow");
    const remaining = toNumber(summary?.budgetRemainingTotal, "Budget remaining");

    elements.net.textContent = formatMoney(net);
    elements.net.classList.toggle("ep-negative", net < 0);
    elements.net.classList.toggle("ep-positive", net >= 0);

    elements.budgetRemaining.textContent = formatMoney(remaining);
    elements.budgetRemaining.classList.toggle("ep-negative", remaining < 0);
    elements.budgetRemaining.classList.toggle("ep-positive", remaining >= 0);
  }

  // Use the authenticated user's actual name and email from the API response
  function renderIdentity(user) {
    if (!user || typeof user.fullName !== "string" || typeof user.email !== "string") {
      throw new Error("Account details could not be read.");
    }

    const name = user.fullName.trim();
    elements.userName.textContent = name || "Account";
    elements.userEmail.textContent = user.email;
    elements.welcomeName.textContent = name || "there";
    elements.avatar.textContent = name
      ? Array.from(name)[0].toLocaleUpperCase()
      : "•";
  }

  // Build budget cards using API amounts and alert statuses
  function renderBudgets(budgets) {
    if (!Array.isArray(budgets)) {
      throw new Error("Budget information could not be read.");
    }

    elements.budgets.replaceChildren();
    elements.budgetStatus.hidden = true;
    elements.budgets.hidden = budgets.length === 0;
    elements.budgetEmpty.hidden = budgets.length !== 0;

    budgets.forEach((budget) => {
      const name = typeof budget.categoryName === "string"
        ? budget.categoryName.trim()
        : "";
      const status = String(budget.alertStatus || "").toUpperCase();

      if (!name || !["NORMAL", "WARNING", "EXCEEDED"].includes(status)) {
        throw new Error("A budget entry could not be displayed.");
      }

      const limit = toNumber(budget.monthlyLimit, "Budget limit");
      const spent = toNumber(budget.amountSpent, "Budget spending");
      const remaining = toNumber(budget.remainingAmount, "Budget remaining");
      const percentage = toNumber(budget.percentageUsed, "Budget percentage");
      const tone = status.toLowerCase();

      // Create each card with DOM methods so API text is treated as text, not markup
      const item = document.createElement("article");
      item.className = "ep-budget-item";

      const top = document.createElement("div");
      top.className = "ep-budget-top";

      const heading = document.createElement("h3");
      heading.textContent = name;

      const badge = document.createElement("span");
      badge.className = `ep-budget-status ${tone}`;
      badge.textContent = status;
      top.append(heading, badge);

      // Keep the actual API percentage visible, even when it exceeds the limit
      const progressHead = document.createElement("div");
      progressHead.className = "ep-budget-progress-head";

      const usedLabel = document.createElement("span");
      usedLabel.textContent = "Budget used";

      const percentLabel = document.createElement("strong");
      percentLabel.textContent =
        `${percentage.toLocaleString("en-ZA", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}%`;
      progressHead.append(usedLabel, percentLabel);

      // Cap only the drawn progress bar; the label above keeps the actual percentage
      const track = document.createElement("div");
      track.className = "ep-budget-track";
      track.setAttribute("role", "progressbar");
      track.setAttribute("aria-label", `${name} budget used`);
      track.setAttribute("aria-valuemin", "0");
      track.setAttribute("aria-valuemax", "100");
      track.setAttribute(
        "aria-valuenow",
        String(Math.min(100, Math.max(0, percentage)))
      );
      track.setAttribute(
        "aria-valuetext",
        `${percentage.toFixed(2)} percent used, ${formatMoney(spent)} spent of ${formatMoney(limit)}.`
      );

      const fill = document.createElement("span");
      fill.className = `ep-budget-fill ${tone}`;
      fill.style.width = `${Math.min(100, Math.max(0, percentage))}%`;
      track.append(fill);

      // Show both spending and the remaining amount, including negative balances
      const amounts = document.createElement("div");
      amounts.className = "ep-budget-values";

      const spentText = document.createElement("span");
      spentText.append("Spent ");

      const spentStrong = document.createElement("strong");
      spentStrong.textContent = formatMoney(spent);
      spentText.append(spentStrong);

      const remainingText = document.createElement("span");
      remainingText.append("Remaining ");

      const remainingStrong = document.createElement("strong");
      remainingStrong.textContent = formatMoney(remaining);
      if (remaining < 0) remainingStrong.style.color = "var(--ep-red)";
      remainingText.append(remainingStrong);

      amounts.append(spentText, remainingText);
      item.append(top, progressHead, track, amounts);

      // Make overspending explicit instead of relying on colour alone
      if (remaining < 0) {
        const over = document.createElement("p");
        over.className = "ep-budget-over";
        over.textContent = `Over budget by ${formatMoney(Math.abs(remaining))}`;
        item.append(over);
      }

      elements.budgets.append(item);
    });
  }

  // Parse date-only values at UTC midnight to avoid local timezone shifts
  function formatTransactionDate(value) {
    if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return "Date unavailable";
    }

    const date = new Date(`${value}T00:00:00Z`);
    return Number.isNaN(date.getTime())
      ? "Date unavailable"
      : new Intl.DateTimeFormat("en-ZA", {
          day: "numeric",
          month: "short",
          year: "numeric",
          timeZone: "UTC"
        }).format(date);
  }

  // Render only the three most recent transactions returned by the API
  function renderTransactions(transactions) {
    if (!Array.isArray(transactions)) {
      throw new Error("Recent transaction information could not be read.");
    }

    const recent = transactions.slice(0, 3);
    elements.transactions.replaceChildren();
    elements.transactionStatus.hidden = true;
    elements.transactions.hidden = recent.length === 0;
    elements.transactionEmpty.hidden = recent.length !== 0;

    recent.forEach((transaction) => {
      const type = String(transaction.type || "").toUpperCase();
      if (!["INCOME", "EXPENSE"].includes(type)) {
        throw new Error("A recent transaction could not be displayed.");
      }

      // Format amounts as positive values, then show transaction direction separately
      const amount = Math.abs(toNumber(transaction.amount, "Transaction amount"));
      const row = document.createElement("article");
      row.className = "ep-transaction-row";

      const copy = document.createElement("div");
      copy.className = "ep-transaction-copy";

      const category = document.createElement("strong");
      category.textContent =
        typeof transaction.categoryName === "string" && transaction.categoryName.trim()
          ? transaction.categoryName.trim()
          : "Category unavailable";

      const date = document.createElement("span");
      date.textContent = formatTransactionDate(transaction.transactionDate);
      copy.append(category, date);

      // Notes are optional; leave the row clean when the API has no note
      if (typeof transaction.note === "string" && transaction.note.trim()) {
        const note = document.createElement("span");
        note.textContent = transaction.note.trim();
        copy.append(note);
      }

      const typeLabel = document.createElement("span");
      typeLabel.className = "ep-transaction-type";
      typeLabel.textContent = type;

      const value = document.createElement("strong");
      value.className = `ep-transaction-amount ${type.toLowerCase()}`;
      value.textContent = `${type === "INCOME" ? "+" : "−"}${formatMoney(amount)}`;

      row.append(copy, typeLabel, value);
      elements.transactions.append(row);
    });
  }

  // Create SVG nodes safely for the chart instead of injecting HTML strings
  function svgElement(name, attributes = {}) {
    const node = document.createElementNS("http://www.w3.org/2000/svg", name);
    Object.entries(attributes).forEach(([key, value]) => {
      node.setAttribute(key, String(value));
    });
    return node;
  }

  // Shorten large axis values so chart labels fit comfortably
  function compactMoney(value) {
    const abs = Math.abs(value);
    if (abs >= 1000000) {
      return `R${(value / 1000000).toLocaleString("en-ZA", { maximumFractionDigits: 1 })}m`;
    }
    if (abs >= 1000) {
      return `R${(value / 1000).toLocaleString("en-ZA", { maximumFractionDigits: 1 })}k`;
    }
    return `R${Math.round(value)}`;
  }

  // Choose readable labels based on whether the chart is weekly, monthly or yearly
  function bucketLabel(bucket, index, count, view) {
    const period = String(bucket.period || "");

    if (view === "WEEKLY") {
      const date = new Date(`${period}T00:00:00Z`);
      return Number.isNaN(date.getTime())
        ? period
        : new Intl.DateTimeFormat("en-ZA", {
            weekday: "short",
            timeZone: "UTC"
          }).format(date);
    }

    if (view === "YEARLY") {
      const date = new Date(
        `${period.length === 7 ? `${period}-01` : period}T00:00:00Z`
      );
      return Number.isNaN(date.getTime())
        ? period
        : new Intl.DateTimeFormat("en-ZA", {
            month: "short",
            timeZone: "UTC"
          }).format(date);
    }

    const date = new Date(`${period}T00:00:00Z`);
    if (Number.isNaN(date.getTime())) return period;

    // Keep daily labels sparse enough to remain legible at narrow widths.
    return index === 0 || index === count - 1 || index % Math.ceil(count / 8) === 0
      ? String(date.getUTCDate())
      : "";
  }

  // Draw the chart from API buckets, including periods whose values are zero
  function renderChart(chart) {
    if (!chart || !Array.isArray(chart.buckets)) {
      throw new Error("Chart information could not be read.");
    }

    const buckets = chart.buckets.map((bucket) => ({
      period: String(bucket.period || ""),
      income: toNumber(bucket.incomeTotal, "Chart income"),
      expenses: toNumber(bucket.expenseTotal, "Chart expenses")
    }));

    if (!buckets.length) {
      elements.chartWrap.hidden = true;
      elements.chartEmpty.hidden = false;
      elements.chartDesc.textContent = "No chart buckets are available for this period.";
      elements.chartStatus.hidden = true;
      return;
    }

    // These dimensions define the SVG plot area and its margins
    const width = 860;
    const height = 330;
    const left = 58;
    const right = 17;
    const top = 16;
    const bottom = 42;
    const plotWidth = width - left - right;
    const plotHeight = height - top - bottom;
    const peak = Math.max(1, ...buckets.flatMap((bucket) => [bucket.income, bucket.expenses]));
    const ceiling = peak * 1.12;

    // Convert each bucket's index and amount into its position inside the SVG
    const pointX = (index) =>
      left + (buckets.length === 1 ? plotWidth / 2 : index * plotWidth / (buckets.length - 1));
    const pointY = (value) => top + plotHeight * (1 - value / ceiling);

    // Clear the previous view before drawing the new data
    elements.grid.replaceChildren();
    elements.labels.replaceChildren();
    elements.lines.replaceChildren();

    // Add horizontal grid lines and matching amount labels
    for (let tick = 0; tick <= 4; tick += 1) {
      const y = top + plotHeight * tick / 4;
      const line = svgElement("line", {
        x1: left,
        y1: y,
        x2: width - right,
        y2: y,
        class: "ep-chart-gridline"
      });
      const label = svgElement("text", {
        x: left - 10,
        y: y + 3.5,
        "text-anchor": "end",
        class: "ep-chart-axis-label"
      });
      label.textContent = compactMoney(ceiling * (1 - tick / 4));
      elements.grid.append(line);
      elements.labels.append(label);
    }

    // Avoid overlapping date labels when the chart has many buckets
    const labelEvery = Math.max(
      1,
      Math.ceil(buckets.length / (chart.view === "MONTHLY" ? 8 : chart.view === "YEARLY" ? 12 : 7))
    );

    buckets.forEach((bucket, index) => {
      if (index % labelEvery !== 0 && index !== buckets.length - 1) return;

      const label = svgElement("text", {
        x: pointX(index),
        y: height - 13,
        "text-anchor": "middle",
        class: "ep-chart-axis-label"
      });
      label.textContent = bucketLabel(
        bucket,
        index,
        buckets.length,
        String(chart.view || currentView).toUpperCase()
      );
      elements.labels.append(label);
    });

    // Draw income and expenses as separate lines with accessible point tooltips
    [
      { key: "income", className: "income" },
      { key: "expenses", className: "expense" }
    ].forEach((series) => {
      const pathData = buckets
        .map((bucket, index) =>
          `${index === 0 ? "M" : "L"}${pointX(index)},${pointY(bucket[series.key])}`)
        .join(" ");

      elements.lines.append(
        svgElement("path", {
          d: pathData,
          class: `ep-chart-series-${series.className}`
        })
      );

      buckets.forEach((bucket, index) => {
        const circle = svgElement("circle", {
          cx: pointX(index),
          cy: pointY(bucket[series.key]),
          r: 3.4,
          class: `ep-chart-point-${series.className}`
        });
        const title = svgElement("title");
        title.textContent =
          `${bucket.period} · ${series.key === "income" ? "Income" : "Expenses"}: ${formatMoney(bucket[series.key])}`;
        circle.append(title);
        elements.lines.append(circle);
      });
    });

    // Update the chart description and show the empty state if all values are zero
    const viewName = String(chart.view || currentView).toLowerCase();
    elements.chartDesc.textContent =
      `${viewName} income and expense totals. ${buckets.length} periods are shown, including periods with zero values.`;
    elements.chartWrap.hidden = false;
    elements.chartEmpty.hidden =
      !(buckets.every((bucket) => bucket.income === 0 && bucket.expenses === 0));
    elements.chartStatus.hidden = true;
  }

  // Hide old chart content and disable controls while a new view loads
  function setViewLoading() {
    elements.chartStatus.textContent = "Loading chart…";
    elements.chartStatus.hidden = false;
    elements.chartError.hidden = true;
    elements.chartWrap.hidden = true;
    elements.chartEmpty.hidden = true;
    elements.chartButtons.forEach((button) => {
      button.disabled = true;
    });
  }

  // Show chart-specific errors while leaving the rest of the dashboard available
  function showChartError(message) {
    elements.chartStatus.hidden = true;
    elements.chartWrap.hidden = true;
    elements.chartEmpty.hidden = true;
    elements.chartErrorText.textContent = message || "The chart could not be loaded.";
    elements.chartError.hidden = false;
    elements.chartButtons.forEach((button) => {
      button.disabled = false;
    });
  }

  // Request the selected chart view using the same month as the financial summary
  async function changeView(view) {
    if (!selectedMonthYear || !["MONTHLY", "WEEKLY", "YEARLY"].includes(view)) return;
    if (view === currentView && !elements.chartError.hidden && !elements.chartWrap.hidden) return;

    currentView = view;
    const sequence = ++viewSequence;

    // Keep the active button and its screen-reader state in sync
    elements.chartButtons.forEach((button) => {
      const active = button.dataset.epChartView === view;
      button.classList.toggle("is-active", active);
      button.setAttribute("aria-pressed", String(active));
    });

    setViewLoading();

    const params = new URLSearchParams({
      month: String(selectedMonthYear.month),
      year: String(selectedMonthYear.year),
      chartView: view
    });

    // The API needs a date within the week; use today if it falls in the selected month
    if (view === "WEEKLY") {
      const now = new Date();
      const day = now.getFullYear() === selectedMonthYear.year
        && now.getMonth() + 1 === selectedMonthYear.month
        ? now
        : new Date(selectedMonthYear.year, selectedMonthYear.month - 1, 1);

      params.set(
        "weekOf",
        `${day.getFullYear()}-${String(day.getMonth() + 1).padStart(2, "0")}-${String(day.getDate()).padStart(2, "0")}`
      );
    }

    try {
      const result = await getDashboard(params);

      // Ignore an older response if the user has already chosen another chart view
      if (sequence !== viewSequence) return;

      renderChart(result.chart);
      elements.chartButtons.forEach((button) => {
        button.disabled = false;
      });
    } catch (error) {
      if (sequence === viewSequence) showChartError(error.message);
    }
  }

  // Load identity and all dashboard sections from one initial API response
  async function loadDashboard() {
    elements.pageError.hidden = true;
    elements.pageMessage.textContent = "Loading your financial overview…";
    elements.pageMessage.hidden = false;
    elements.retry.disabled = true;

    try {
      // The initial request uses the server's current month and year defaults
      const data = await getDashboard();

      renderIdentity(data.currentUser);
      renderSummary(data);
      renderBudgets(data.budgets);
      renderTransactions(data.recentTransactions);

      // Start on the monthly chart view returned with the dashboard response
      currentView = "MONTHLY";
      elements.chartButtons.forEach((button) => {
        button.disabled = false;
        button.classList.toggle("is-active", button.dataset.epChartView === currentView);
        button.setAttribute(
          "aria-pressed",
          String(button.dataset.epChartView === currentView)
        );
      });

      renderChart(data.chart);
      elements.summary.hidden = false;
      elements.pageMessage.hidden = true;
    } catch (error) {
      showPageError(error.message);
    } finally {
      elements.retry.disabled = false;
    }
  }

  // Open the mobile sidebar and move keyboard focus into its navigation
  function openMenu() {
    lastTrigger = elements.menu;
    elements.sidebar.dataset.open = "true";
    elements.menu.setAttribute("aria-expanded", "true");
    elements.menu.setAttribute("aria-label", "Close navigation");
    elements.scrim.hidden = false;

    const firstLink = elements.sidebar.querySelector("a, button:not(:disabled)");
    firstLink?.focus();
  }

  // Close the mobile sidebar and optionally return focus to its toggle
  function closeMenu(restoreFocus = false) {
    elements.sidebar.dataset.open = "false";
    elements.menu.setAttribute("aria-expanded", "false");
    elements.menu.setAttribute("aria-label", "Open navigation");
    elements.scrim.hidden = true;

    if (restoreFocus) (lastTrigger || elements.menu).focus();
  }

  // Wire the page controls to their actions
  elements.menu.addEventListener("click", () =>
    elements.menu.getAttribute("aria-expanded") === "true" ? closeMenu() : openMenu()
  );
  elements.scrim.addEventListener("click", () => closeMenu(true));
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && elements.menu.getAttribute("aria-expanded") === "true") {
      closeMenu(true);
    }
  });
  elements.sidebar.querySelectorAll("a").forEach((link) =>
    link.addEventListener("click", () => closeMenu())
  );
  elements.chartButtons.forEach((button) =>
    button.addEventListener("click", () => changeView(button.dataset.epChartView))
  );
  elements.chartRetry.addEventListener("click", () => changeView(currentView));
  elements.retry.addEventListener("click", loadDashboard);

  // Use the existing authenticated logout helper and keep the button locked during the request
  elements.signout.addEventListener("click", async () => {
    elements.signout.disabled = true;

    try {
      if (!window.NvpAuthApi || typeof window.NvpAuthApi.logout !== "function") {
        throw new Error("Sign out is temporarily unavailable. Please reload and try again.");
      }

      await window.NvpAuthApi.logout();
      window.location.assign("/login.html?loggedOut=1");
    } catch (error) {
      elements.signout.disabled = false;
      window.alert(error.message || "Sign out failed. Please try again.");
    }
  });

  // Start loading once the page elements and event handlers are ready
  loadDashboard();
});