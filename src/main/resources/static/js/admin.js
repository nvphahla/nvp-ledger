// Loads the admin-only account directory and keeps its filters in the browser
document.addEventListener("DOMContentLoaded", () => { // wait for the html to be ready before grabbing elements

  // grabbing all the elements once up here so we don't keep searching the page
  const sidebar = document.getElementById("app-sidebar");
  const mobileHeader = document.querySelector(".mobile-app-header");
  const main = document.getElementById("admin-main");
  const menuButton = document.getElementById("sidebar-toggle"); // the hamburger
  const scrim = document.getElementById("app-scrim"); // dark overlay behind the mobile menu
  const signout = document.getElementById("admin-signout");
  const accountName = document.getElementById("account-name");
  const accountEmail = document.getElementById("account-email");
  const avatar = document.getElementById("account-avatar");
  const status = document.getElementById("admin-status"); // loading text
  const errorBox = document.getElementById("admin-error");
  const retry = document.getElementById("admin-retry");
  const search = document.getElementById("account-search");
  const roleFilter = document.getElementById("role-filter");
  const rows = document.getElementById("account-rows"); // the tbody
  const tableWrap = document.getElementById("admin-table-wrap");
  const empty = document.getElementById("admin-empty"); // no accounts at all
  const noResults = document.getElementById("admin-no-results"); // search matched nothing
  const resultCount = document.getElementById("admin-result-count");
  const pagination = document.getElementById("admin-pagination");
  const pageLabel = document.getElementById("admin-page-label");
  const previousPage = document.getElementById("admin-previous");
  const nextPage = document.getElementById("admin-next");
  const totalCount = document.getElementById("total-accounts");
  const adminCount = document.getElementById("admin-accounts");
  const userCount = document.getElementById("user-accounts");

  const mobileViewport = window.matchMedia("(max-width: 767px)"); // same breakpoint as the css
  const dateFormatter = new Intl.DateTimeFormat("en-ZA", { day: "numeric", month: "short", year: "numeric" }); // south african style dates
  const pageSize = 25; // accounts per page

  // state that changes while the page is being used
  let currentPage = 0; // the backend counts pages from 0
  let totalPages = 0;
  let totalFiltered = 0; // accounts matching the current search and filter
  let totalAccounts = 0; // all accounts, ignoring filters
  let loadSequence = 0; // counts requests so old responses can be ignored
  let searchTimer; // holds the debounce timer for the search box

  // opens or closes the mobile menu, restoreFocus puts focus back on the hamburger after closing
  function setMenuOpen(open, restoreFocus = false) {
    const closedOnMobile = mobileViewport.matches && !open;
    sidebar.dataset.open = String(open); // the css reads this to slide the menu in and out
    sidebar.inert = closedOnMobile; // inert stops tabbing and clicking into a hidden menu
    sidebar.setAttribute("aria-hidden", String(closedOnMobile));
    mobileHeader.inert = mobileViewport.matches && open; // lock the page behind the menu while it's open
    main.inert = mobileViewport.matches && open;
    menuButton.setAttribute("aria-expanded", String(open));
    menuButton.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
    scrim.hidden = !open || !mobileViewport.matches; // overlay only shows on mobile when open
    if (open && mobileViewport.matches) sidebar.querySelector("a[href]")?.focus(); // move focus to the first link, ?. avoids an error if there isn't one
    if (!open && restoreFocus && mobileViewport.matches) menuButton.focus();
  }

  // runs on load and whenever the screen crosses the breakpoint
  function syncMenu() {
    setMenuOpen(!mobileViewport.matches); // open on desktop, closed on mobile
    if (!mobileViewport.matches) {
      // on desktop nothing should be locked or covered
      mobileHeader.inert = false;
      main.inert = false;
      scrim.hidden = true;
    }
  }

  // toggles based on the current aria-expanded value
  menuButton.addEventListener("click", () => setMenuOpen(menuButton.getAttribute("aria-expanded") !== "true"));
  scrim.addEventListener("click", () => setMenuOpen(false, true)); // tapping the dark area closes it
  sidebar.addEventListener("click", (event) => {
    // closest finds the link even if you click the icon inside it
    if (event.target.closest("a[href]") && mobileViewport.matches) setMenuOpen(false);
  });
  mobileViewport.addEventListener("change", syncMenu); // rotating the phone or resizing the window
  document.addEventListener("keydown", (event) => {
    // escape closes the menu, only when it's actually open on mobile
    if (event.key === "Escape" && mobileViewport.matches && menuButton.getAttribute("aria-expanded") === "true") {
      setMenuOpen(false, true);
    }
  });
  syncMenu(); // set the right starting state

  // hides everything and shows the error box with the retry button
  function displayError(message) {
    status.hidden = true;
    tableWrap.hidden = true;
    empty.hidden = true;
    noResults.hidden = true;
    pagination.hidden = true;
    errorBox.textContent = message; // textContent not innerHTML so nothing can inject html
    errorBox.hidden = false;
    retry.hidden = false;
  }

  function formatDate(value) {
    if (typeof value !== "string") return "Date unavailable"; // guard against null or a missing field
    const date = new Date(value);
    return Number.isNaN(date.valueOf()) ? "Date unavailable" : dateFormatter.format(date); // invalid dates give NaN
  }

  // builds one table row per account
  function renderAccounts(accounts) {
    rows.replaceChildren(); // clears the old rows first
    accounts.forEach((account) => {
      const row = document.createElement("tr");
      // label and value pairs, the label becomes data-label for the mobile card layout in the css
      const values = [
        ["User ID", account.id],
        ["Full name", account.fullName],
        ["Email", account.email],
        ["Role", account.role],
        ["Registration date", formatDate(account.createdAt)]
      ];
      values.forEach(([label, value]) => {
        const cell = document.createElement("td");
        cell.dataset.label = label;
        if (label === "Role") {
          // role gets a badge instead of plain text
          const badge = document.createElement("span");
          const normalizedRole = typeof value === "string" ? value.toUpperCase() : "UNKNOWN";
          badge.className = `admin-role-badge${normalizedRole === "ADMIN" ? " role-admin" : ""}`; // role-admin only added for admins
          badge.textContent = normalizedRole;
          cell.append(badge);
        } else {
          cell.textContent = value === null || value === undefined ? "—" : String(value); // dash for missing values
        }
        row.append(cell);
      });
      rows.append(row);
    });

    // deciding which message or table to show
    tableWrap.hidden = accounts.length === 0;
    noResults.hidden = totalFiltered !== 0 || totalAccounts === 0; // only when accounts exist but nothing matched
    empty.hidden = totalAccounts !== 0; // only when there are no accounts at all
    resultCount.hidden = totalFiltered === 0;
    const first = totalFiltered === 0 ? 0 : currentPage * pageSize + 1; // +1 because pages start at 0 but people count from 1
    const last = Math.min((currentPage + 1) * pageSize, totalFiltered); // min stops the last page overshooting the total
    resultCount.textContent = `Showing ${first}–${last} of ${totalFiltered} matching accounts`;
    pagination.hidden = totalPages <= 1; // no point showing buttons for a single page
    pageLabel.textContent = `Page ${currentPage + 1} of ${totalPages}`;
    previousPage.disabled = currentPage === 0;
    nextPage.disabled = currentPage >= totalPages - 1;
  }

  // checks the server response has the shape we expect before using it
  function isValidPageResponse(result) {
    return result && Array.isArray(result.accounts)
      && Number.isInteger(result.page) && Number.isInteger(result.size)
      && Number.isInteger(result.totalPages) && Number.isInteger(result.totalElements)
      && Number.isInteger(result.totalAccounts) && Number.isInteger(result.adminAccounts)
      && Number.isInteger(result.userAccounts)
      // every account needs a positive id, text name and email, and a valid role
      && result.accounts.every((item) => item && Number.isInteger(Number(item.id)) && Number(item.id) > 0
        && typeof item.fullName === "string" && typeof item.email === "string"
        && ["USER", "ADMIN"].includes(item.role));
  }

  // fetches a page of accounts, resetPage sends us back to page 1 when the search or filter changes
  async function loadAccounts({ resetPage = false } = {}) {
    if (resetPage) currentPage = 0;
    const sequence = ++loadSequence; // this request's number, used below to spot stale responses
    const params = new URLSearchParams({ page: String(currentPage), size: String(pageSize) });
    const searchTerm = search.value.trim();
    if (searchTerm) params.set("search", searchTerm); // only add the param if something was typed
    if (roleFilter.value !== "ALL") params.set("role", roleFilter.value);

    // reset the screen to a loading state
    status.textContent = "Loading registered accounts…";
    status.hidden = false;
    errorBox.hidden = true;
    retry.hidden = true;
    tableWrap.hidden = true;
    empty.hidden = true;
    noResults.hidden = true;
    pagination.hidden = true;
    resultCount.hidden = true;
    retry.disabled = true;

    try {
      // both requests run at the same time so it loads faster
      const [profile, result] = await Promise.all([
        window.NvpAuthApi.request("/api/users/me").catch(() => null), // if the profile call fails we just get null, the page still works
        window.NvpAuthApi.request(`/api/admin/users?${params}`) // this one is allowed to fail and hit the catch below
      ]);
      // a newer request has started since this one, so throw this response away
      if (sequence !== loadSequence) return;
      if (!isValidPageResponse(result)) throw new Error("The account list response could not be read.");

      // fill in the sidebar account box
      if (profile?.fullName && profile?.email) {
        accountName.textContent = profile.fullName;
        accountEmail.textContent = profile.email;
        avatar.textContent = profile.fullName.trim().charAt(0).toLocaleUpperCase() || "•"; // first letter of the name
      }

      // store what the server told us, the server is the source of truth for paging
      currentPage = result.page;
      totalPages = result.totalPages;
      totalFiltered = result.totalElements;
      totalAccounts = result.totalAccounts;
      totalCount.textContent = String(result.totalAccounts);
      adminCount.textContent = String(result.adminAccounts);
      userCount.textContent = String(result.userAccounts);
      search.disabled = false; // turn the filters on now that we have data
      roleFilter.disabled = false;
      status.hidden = true;
      renderAccounts(result.accounts);
    } catch (error) {
      if (sequence !== loadSequence) return; // ignore errors from stale requests too
      // 403 means logged in but not an admin
      displayError(error.status === 403
        ? "Your account does not have permission to view admin management."
        : error.message || "Registered accounts could not be loaded.");
    } finally {
      // finally runs whether it worked or failed
      if (sequence === loadSequence) retry.disabled = false;
    }
  }

  // debounce, waits 250ms after the last keystroke so we don't fire a request on every letter
  search.addEventListener("input", () => {
    window.clearTimeout(searchTimer); // cancel the previous timer
    searchTimer = window.setTimeout(() => loadAccounts({ resetPage: true }), 250);
  });
  roleFilter.addEventListener("change", () => loadAccounts({ resetPage: true }));
  previousPage.addEventListener("click", () => {
    if (currentPage > 0) { // can't go below the first page
      currentPage -= 1;
      loadAccounts();
    }
  });
  nextPage.addEventListener("click", () => {
    if (currentPage + 1 < totalPages) { // can't go past the last page
      currentPage += 1;
      loadAccounts();
    }
  });
  retry.addEventListener("click", () => loadAccounts());

  signout.addEventListener("click", async () => {
    signout.disabled = true; // stops double clicks
    signout.querySelector("span").textContent = "Signing out…";
    try {
      await window.NvpAuthApi.logout();
      window.location.assign("/login.html?loggedOut=1"); // the query param lets the login page show a signed out message
    } catch (error) {
      // put the button back so they can try again
      displayError(error.message || "Sign out failed. Please try again.");
      signout.disabled = false;
      signout.querySelector("span").textContent = "Sign out";
    }
  });

  loadAccounts(); // first load when the page opens
});