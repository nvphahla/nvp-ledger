// Small same-origin client for the existing session and CSRF authentication contract.
(() => {
  // Keep the current raw CSRF token in memory only
  let csrfToken = null;

  // Read the CSRF cookie so its raw value can be sent in the configured header
  function readCookie(name) {
    const prefix = `${name}=`;
    const entry = document.cookie
      .split(";")
      .map((cookie) => cookie.trim())
      .find((cookie) => cookie.startsWith(prefix));

    if (!entry) return null;
    return decodeURIComponent(entry.slice(prefix.length));
  }

  // Read JSON, text, or empty responses and turn unsuccessful ones into useful errors
  async function parseResponse(response, { redirectOnSessionExpiry = false } = {}) {
    const contentType = response.headers.get("content-type") || "";
    const body = response.status === 204
      ? null
      : contentType.includes("application/json")
        ? await response.json().catch(() => null)
        : await response.text().catch(() => "");

    const redirectedLoginUrl = response.redirected
      ? new URL(response.url, window.location.href)
      : null;
    const redirectedToLogin = redirectedLoginUrl?.origin === window.location.origin
      && redirectedLoginUrl.pathname.endsWith("/login.html");

    // Only protected requests redirect on an expired session; login 401 means bad credentials
    if (redirectOnSessionExpiry && (response.status === 401 || redirectedToLogin)) {
      const error = new Error("Your session has expired. Please sign in again.");
      error.status = 401;
      error.code = "SESSION_EXPIRED";
      error.details = body;
      if (redirectedToLogin) {
        // Preserve the server's reason so the login page can explain why the session ended
        if (!redirectedLoginUrl.searchParams.has("passwordChanged")
            && !redirectedLoginUrl.searchParams.has("sessionExpired")) {
          redirectedLoginUrl.searchParams.set("sessionExpired", "1");
        }
        window.location.replace(`${redirectedLoginUrl.pathname}${redirectedLoginUrl.search}`);
      } else {
        window.location.replace("/login.html?sessionExpired=1");
      }
      throw error;
    }

    if (!response.ok) {
      const isCsrf = csrfFailure(response, body);
      const fallback = isCsrf
        ? "The security token was rejected. Reload the page and try again."
        : response.status === 403
          ? "You do not have permission to complete this request."
          : `The request could not be completed (${response.status}).`;

      const error = new Error((typeof body === "object" && body?.message)
        || (typeof body === "string" && body.trim() && !contentType.includes("text/html") ? body : "")
        || fallback);

      error.status = response.status;
      error.code = isCsrf ? "CSRF_REJECTED" : response.status === 403 ? "FORBIDDEN" : "HTTP_ERROR";
      error.details = body;
      throw error;
    }

    return body;
  }

  // Login 401 responses mean invalid credentials; only protected requests expire the session.
  function readResponse(response) {
    return parseResponse(response);
  }

  // Fetch a fresh CSRF token before sending a state-changing request
  async function refreshCsrf() {
    const response = await fetch("/api/auth/csrf", {
      method: "GET",
      credentials: "same-origin",
      cache: "no-store",
      headers: { Accept: "application/json" }
    });
    const body = await readResponse(response);

    // In SPA mode, the JSON token may be BREACH-masked. The cookie contains the raw value
    // expected in the configured header; the JSON response supplies that header name.
    const rawToken = readCookie("XSRF-TOKEN");
    if (!rawToken || !body?.headerName) {
      throw new Error("The security token could not be read. Please reload and try again.");
    }

    csrfToken = { token: rawToken, headerName: body.headerName };
    return csrfToken;
  }

  // Add the CSRF header and session cookie to authentication POST requests
  async function postWithCsrf(url, options) {
    const token = csrfToken || await refreshCsrf();
    const headers = new Headers(options.headers || {});
    headers.set(token.headerName, token.token);

    return fetch(url, {
      ...options,
      method: "POST",
      credentials: "same-origin",
      headers
    }).then(readResponse);
  }

  // Treat a 403 as a CSRF error only when the response identifies a token problem
  function csrfFailure(response, body) {
    if (response.status !== 403) return false;

    const description = [
      body?.code,
      body?.error,
      body?.message,
      typeof body === "string" ? body : ""
    ].filter(Boolean).join(" ");

    // Spring's current security setup does not label CSRF failures in JSON. Classify one only
    // when the server explicitly identifies the token/CSRF problem; otherwise 403 means forbidden.
    return /csrf|xsrf|invalid\s+(?:csrf\s+)?token|(?:csrf\s+)?token\s+(?:is\s+)?(?:invalid|missing|required)/i.test(description);
  }

  // General authenticated API helper for same-origin application requests
  async function request(url, options = {}) {
    const method = (options.method || "GET").toUpperCase();
    const headers = new Headers(options.headers || {});

    if (!headers.has("Accept")) {
      headers.set("Accept", "application/json");
    }

    // Refresh CSRF for writes; safe GET and HEAD requests do not need the token header
    if (method !== "GET" && method !== "HEAD") {
      const token = await refreshCsrf();
      headers.set(token.headerName, token.token);
    }

    const response = await fetch(url, {
      ...options,
      method,
      credentials: "same-origin",
      cache: "no-store",
      headers
    });

    return parseResponse(response, { redirectOnSessionExpiry: true });
  }

  // A lightweight role check for showing admin-only navigation without fetching account data
  async function canAccessAdmin() {
    try {
      await request("/api/admin/users", { method: "HEAD" });
      return true;
    } catch (error) {
      if (error.status === 403) return false;
      throw error;
    }
  }

  // Registration sends the existing registration fields as JSON
  async function register(details) {
    return postWithCsrf("/api/auth/register", {
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json"
      },
      body: JSON.stringify(details)
    });
  }

  // Login uses the form-urlencoded format expected by Spring Security
  async function login(email, password) {
    const form = new URLSearchParams({ email, password });
    const result = await postWithCsrf("/api/auth/login", {
      headers: {
        "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
        Accept: "application/json"
      },
      body: form.toString()
    });

    // Spring Security rotates the CSRF token after authentication; refresh it for later writes.
    // Logout also fetches a fresh token, so a transient refresh failure should not undo a valid login.
    try {
      await refreshCsrf();
    } catch (error) {
      csrfToken = null;
    }

    return result;
  }

  // End the session with CSRF protection, then get a fresh anonymous token if available
  async function logout() {
    const result = await postWithCsrf("/api/auth/logout", {
      headers: { Accept: "application/json" }
    });

    // Logout clears the old token too; request a fresh anonymous token before returning.
    try {
      await refreshCsrf();
    } catch (error) {
      csrfToken = null;
    }

    return result;
  }

  // Expose only the helpers used by the frontend
  window.NvpAuthApi = Object.freeze({
    refreshCsrf,
    request,
    canAccessAdmin,
    register,
    login,
    logout
  });
})();
