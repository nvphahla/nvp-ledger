// notification inbox for the overview page, a bell button that opens a panel with the latest account activity
// quietly does nothing on pages that don't have the bell
document.addEventListener("DOMContentLoaded", () => {
  const toggle = document.getElementById("notification-toggle"); // the bell
  const panel = document.getElementById("notification-panel");
  if (!toggle || !panel) return; // no bell on this page, nothing to set up

  const closeButton = document.getElementById("notification-close");
  const count = document.getElementById("notification-count"); // the unread badge on the bell
  const list = document.getElementById("notification-list");
  const status = document.getElementById("notification-status");
  const errorBox = document.getElementById("notification-error");
  const errorText = document.getElementById("notification-error-text");
  const empty = document.getElementById("notification-empty");
  const markAllButton = document.getElementById("notification-mark-all");
  const summary = document.getElementById("notification-summary");
  const dateFormatter = new Intl.DateTimeFormat("en-ZA", { dateStyle: "medium", timeStyle: "short" });
  let focusReturn = null; // whatever had focus before the panel opened, so focus can go back to it
  let requestSequence = 0; // lets a slow older response be ignored
  let pendingLoad = null; // the load that is running right now, stops two loads at once
  let loaded = false; // true once the list has been shown, so reopening doesn't always refetch

  // unread badge on the bell, hidden at zero and capped at 99+
  function setCount(value) {
    const safeCount = Number.isFinite(Number(value)) ? Math.max(0, Number(value)) : 0;
    count.textContent = safeCount > 99 ? "99+" : String(safeCount);
    count.hidden = safeCount === 0;
    toggle.setAttribute("aria-label", safeCount ? `Notifications, ${safeCount} unread` : "Notifications");
  }

  function formatDate(value) {
    const date = new Date(value);
    return Number.isNaN(date.valueOf()) ? "Date unavailable" : dateFormatter.format(date);
  }

  // draws the whole inbox, built with textContent so nothing from the api is run as html
  function render(data) {
    const notifications = Array.isArray(data?.notifications) ? data.notifications : [];
    setCount(data?.unreadCount);
    summary.textContent = data?.unreadCount ? `${data.unreadCount} unread` : "Your latest account activity.";
    list.replaceChildren();
    errorBox.hidden = true;
    status.hidden = true;
    list.hidden = notifications.length === 0;
    empty.hidden = notifications.length !== 0;
    markAllButton.disabled = Number(data?.unreadCount) <= 0; // nothing to mark when there are none unread

    for (const item of notifications) {
      if (!item || !Number.isInteger(Number(item.id)) || Number(item.id) <= 0) continue; // skips malformed items
      const row = document.createElement("li");
      row.className = `notification-item${item.read ? " is-read" : " is-unread"}`;

      // title and time
      const heading = document.createElement("div");
      heading.className = "notification-item-heading";
      const title = document.createElement("h3");
      title.textContent = item.title || "Account activity";
      const timestamp = document.createElement("time");
      timestamp.dateTime = typeof item.createdAt === "string" ? item.createdAt : "";
      timestamp.textContent = formatDate(item.createdAt);
      heading.append(title, timestamp);

      const message = document.createElement("p");
      message.textContent = item.message || "There is an update in your account.";
      row.append(heading, message);

      // only unread items get the button
      if (!item.read) {
        const markRead = document.createElement("button");
        markRead.type = "button";
        markRead.className = "notification-mark-read";
        markRead.textContent = "Mark as read";
        markRead.setAttribute("aria-label", `Mark ${item.title || "notification"} as read`);
        markRead.addEventListener("click", () => updateOne(item.id, markRead));
        row.append(markRead);
      }
      list.append(row);
    }
    loaded = true;
  }

  // fetches the inbox, retry forces a fresh fetch even when it has loaded before
  async function load({ retry = false } = {}) {
    if (pendingLoad) return pendingLoad; // already loading, share that request
    if (loaded && !retry) return;
    const sequence = ++requestSequence;
    status.textContent = "Loading notifications…";
    status.hidden = false;
    errorBox.hidden = true;
    pendingLoad = window.NvpAuthApi.request("/api/notifications")
      .then((data) => { if (sequence === requestSequence) render(data); }) // only the newest response is drawn
      .catch((error) => {
        if (sequence !== requestSequence) return;
        status.hidden = true;
        errorText.textContent = error.message || "Notifications could not be loaded.";
        errorBox.hidden = false;
      })
      .finally(() => { pendingLoad = null; });
    return pendingLoad;
  }

  // marks one notification as read, then reloads so the badge and list stay in step with the server
  async function updateOne(id, button) {
    button.disabled = true;
    try {
      await window.NvpAuthApi.request(`/api/notifications/${encodeURIComponent(id)}/read`, { method: "PATCH" }); // needs the csrf header, the helper adds it
      loaded = false;
      await load({ retry: true });
    } catch (error) {
      button.disabled = false;
      errorText.textContent = error.message || "This notification could not be updated.";
      errorBox.hidden = false;
    }
  }

  async function markAllRead() {
    markAllButton.disabled = true;
    try {
      await window.NvpAuthApi.request("/api/notifications/read-all", { method: "PATCH" });
      loaded = false;
      await load({ retry: true });
    } catch (error) {
      markAllButton.disabled = false;
      errorText.textContent = error.message || "Notifications could not be updated.";
      errorBox.hidden = false;
    }
  }

  // ---- open and close the panel ----

  function open() {
    focusReturn = document.activeElement;
    panel.hidden = false;
    toggle.setAttribute("aria-expanded", "true");
    closeButton.focus();
    load({ retry: true }); // always fresh when the panel opens
  }

  function close(restoreFocus = true) {
    panel.hidden = true;
    toggle.setAttribute("aria-expanded", "false");
    if (restoreFocus && focusReturn instanceof HTMLElement) focusReturn.focus();
  }

  // ---- wiring ----
  toggle.addEventListener("click", () => panel.hidden ? open() : close(false));
  closeButton.addEventListener("click", () => close());
  document.getElementById("notification-retry").addEventListener("click", () => load({ retry: true }));
  markAllButton.addEventListener("click", markAllRead);

  // other scripts fire this event after something that creates a notification, e.g. a transaction was saved
  window.addEventListener("nvp:notification-refresh", () => {
    loaded = false;
    load({ retry: true });
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !panel.hidden) {
      event.preventDefault();
      close();
    }
  });

  // a click anywhere outside the panel and the bell closes it, without moving focus
  document.addEventListener("click", (event) => {
    if (!panel.hidden && !panel.contains(event.target) && !toggle.contains(event.target)) close(false);
  });

  load(); // gets the unread count for the badge as soon as the page opens
});
