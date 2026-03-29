window.httpUi = (() => {
  const csrfState = {
    headerName: document.querySelector('meta[name="_csrf_header"]')?.content || "X-XSRF-TOKEN",
    token: null
  };

  function readCookie(name) {
    const cookies = document.cookie ? document.cookie.split("; ") : [];
    const cookie = cookies.find((item) => item.startsWith(`${name}=`));
    return cookie ? decodeURIComponent(cookie.substring(name.length + 1)) : null;
  }

  function ensureCsrfToken() {
    csrfState.token = readCookie("XSRF-TOKEN");
    if (!csrfState.token) {
      throw new Error("Unable to initialize security token.");
    }
    return csrfState.token;
  }

  async function parsePayload(response) {
    const contentType = response.headers.get("content-type") || "";
    if (contentType.includes("application/json") || contentType.includes("application/problem+json")) {
      return response.json();
    }

    const text = await response.text();
    return text ? { message: text } : {};
  }

  async function handleResponse(response, defaultMessage = "Request failed.") {
    const payload = await parsePayload(response);
    if (!response.ok) {
      if (response.status === 401) {
        window.location.assign("/login");
      }
      throw new Error(payload.detail || payload.message || defaultMessage);
    }
    return payload;
  }

  return {
    csrfState,
    readCookie,
    ensureCsrfToken,
    parsePayload,
    handleResponse
  };
})();
