// Plain browser-side JavaScript.
// Docs:
// https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide
// https://developer.mozilla.org/en-US/docs/Web/API/EventTarget/addEventListener
// https://developer.mozilla.org/en-US/docs/Web/API/Fetch_API
// https://developer.mozilla.org/en-US/docs/Web/API/FormData

const fileForm = document.getElementById("file-form");
const statusLabel = document.getElementById("status");
const resultBox = document.getElementById("result");
const itinerarySummary = document.getElementById("itinerary-summary");
const itineraryEmpty = document.getElementById("itinerary-empty");
const itineraryContainer = document.getElementById("itinerary");
const extractButton = document.getElementById("extract-button");
const extractSpinner = document.getElementById("extract-spinner");
const extractButtonLabel = document.getElementById("extract-button-label");
const fileInput = document.getElementById("mail-file");
const recommendationStatusLabel = document.getElementById("recommendation-status");
const recommendationEmpty = document.getElementById("recommendation-empty");
const recommendationDaysInput = document.getElementById("recommendation-days");
const recommendationButtons = document.getElementById("recommendation-buttons");
const recommendationContent = document.getElementById("recommendation-content");
const recommendationResultBox = document.getElementById("recommendation-result");
const logoutButton = document.getElementById("logout-button");
const EXTRACTION_ENDPOINT = "/api/extractions/eml";
const RECOMMENDATION_ENDPOINT = "/api/recommendations";
const LOGOUT_ENDPOINT = "/logout";

const csrfState = {
  headerName: document.querySelector('meta[name="_csrf_header"]')?.content || "X-XSRF-TOKEN",
  token: null
};

function readCookie(name) {
  const cookies = document.cookie ? document.cookie.split("; ") : [];
  const cookie = cookies.find((item) => item.startsWith(`${name}=`));
  return cookie ? decodeURIComponent(cookie.substring(name.length + 1)) : null;
}

async function parsePayload(response) {
  const contentType = response.headers.get("content-type") || "";
  if (contentType.includes("application/json") || contentType.includes("application/problem+json")) {
    return response.json();
  }

  const text = await response.text();
  return text ? { message: text } : {};
}

function ensureCsrfToken() {
  csrfState.token = readCookie("XSRF-TOKEN");
  if (!csrfState.token) {
    throw new Error("Unable to initialize security token.");
  }
  return csrfState.token;
}

function setStatus(message) {
  statusLabel.textContent = message;
}

function renderJson(payload) {
  resultBox.textContent = JSON.stringify(payload, null, 2);
}

function renderRecommendationJson(payload) {
  recommendationResultBox.textContent = JSON.stringify(payload, null, 2);
}

function setLoading(isLoading) {
  extractButton.disabled = isLoading;
  extractSpinner.classList.toggle("d-none", !isLoading);
  extractButtonLabel.textContent = isLoading ? "Extracting..." : "Extract";
}

async function handleResponse(response) {
  const payload = await parsePayload(response);
if (!response.ok) {
    if (response.status === 401) {
      window.location.assign("/login");
    }
    throw new Error(payload.detail || payload.message || "Extraction failed.");
  }
  return payload;
}

function recommendationDays() {
  const parsedDays = Number.parseInt(recommendationDaysInput.value, 10);
  if (Number.isNaN(parsedDays)) {
    return 3;
  }
  return Math.min(Math.max(parsedDays, 1), 7);
}

function setRecommendationStatus(message) {
  recommendationStatusLabel.textContent = message;
}

function recommendationDestinations(payload) {
  const segments = Array.isArray(payload?.enrichment?.segments) ? payload.enrichment.segments : [];
  const destinationsByKey = new Map();

  segments.forEach((segment) => {
    const airport = segment?.arrivalAirport;
    const city = airport?.city;
    const country = airport?.countryName;
    const countryCode = airport?.countryCode;
    if (!city || !country) {
      return;
    }
    const key = `${city}|${country}`;
    if (!destinationsByKey.has(key)) {
      destinationsByKey.set(key, { city, country, countryCode });
    }
  });

  return [...destinationsByKey.values()];
}

async function fetchRecommendation(city, country, days, forceRefresh = false) {
  const cacheKey = window.recommendationsUi.key(city, country, days);
  const cached = window.recommendationsUi.state.cache.get(cacheKey);
  if (!forceRefresh && cached?.payload) {
    return cached.payload;
  }
  const csrfToken = ensureCsrfToken();
  const response = await fetch(RECOMMENDATION_ENDPOINT, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      [csrfState.headerName]: csrfToken
    },
    body: JSON.stringify({
      city,
      country,
      days
    })
  });
  const payload = await handleResponse(response);
  window.recommendationsUi.state.cache.set(cacheKey, {
    payload,
    daySelections: Array.isArray(payload?.itinerary) ? payload.itinerary.map(() => 0) : [],
    selectedDayIndex: 0
  });
  return payload;
}

function markSelectedRecommendationButton(selectedCity, selectedCountry) {
  recommendationButtons.querySelectorAll("button").forEach((button) => {
    const isSelected = button.dataset.city === selectedCity && button.dataset.country === selectedCountry;
    button.classList.toggle("btn-primary", isSelected);
    button.classList.toggle("btn-outline-primary", !isSelected);
  });
}

async function loadRecommendation(city, country, button, forceRefresh = false) {
  const days = recommendationDays();
  const originalLabel = button?.innerHTML;
  recommendationButtons.querySelectorAll("button").forEach((item) => {
    item.disabled = true;
  });
  if (button) {
    button.innerHTML = '<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>Loading...';
  }
  setRecommendationStatus(`Loading ${days}-day recommendations for ${city}...`);
  try {
    const payload = await fetchRecommendation(city, country, days, forceRefresh);
    const cacheKey = window.recommendationsUi.key(city, country, days);
    window.recommendationsUi.state.selectedKey = cacheKey;
    renderRecommendationJson(payload);
    window.recommendationsUi.render(payload, {
      content: recommendationContent
    });
    markSelectedRecommendationButton(city, country);
    setRecommendationStatus(`${days}-day recommendations loaded for ${city}`);
  } catch (error) {
    recommendationContent.innerHTML = "";
    renderRecommendationJson({ error: error.message });
    setRecommendationStatus("Recommendation error");
  } finally {
    recommendationButtons.querySelectorAll("button").forEach((item) => {
      item.disabled = false;
    });
    if (button && originalLabel != null) {
      button.innerHTML = originalLabel;
    }
  }
}

function renderRecommendationButtons(payload) {
  const destinations = recommendationDestinations(payload);
  recommendationButtons.innerHTML = "";

  if (!destinations.length) {
    recommendationEmpty.classList.remove("d-none");
    recommendationContent.innerHTML = "";
    setRecommendationStatus("No destination cities found");
    return;
  }

  recommendationEmpty.classList.add("d-none");
  setRecommendationStatus("Choose a destination city");
  recommendationButtons.innerHTML = destinations.map((destination, index) => `
    <button
      type="button"
      class="btn btn-outline-primary"
      data-city="${escapeAttribute(destination.city)}"
      data-country="${escapeAttribute(destination.country)}"
      data-country-code="${escapeAttribute(destination.countryCode || "")}"
      id="recommendation-button-${index}">
      ${destination.countryCode ? `${escapeHtml(countryFlagEmoji(destination.countryCode))} ` : ""}
      ${escapeHtml(destination.city)}
    </button>
  `).join("");

  const buttons = [...recommendationButtons.querySelectorAll("button")];
  buttons.forEach((button) => {
    button.addEventListener("click", async () => {
      const city = button.dataset.city;
      const country = button.dataset.country;
      await loadRecommendation(city, country, button, true);
    });
  });

  const firstDestination = destinations[0];
  const firstButton = buttons[0];
  if (firstDestination && firstButton) {
    void loadRecommendation(firstDestination.city, firstDestination.country, firstButton);
  }
}

function resetRecommendationSection() {
  window.recommendationsUi.state.cache.clear();
  window.recommendationsUi.state.selectedKey = null;
  recommendationButtons.innerHTML = "";
  recommendationContent.innerHTML = "";
  recommendationEmpty.classList.remove("d-none");
  recommendationDaysInput.value = "3";
  recommendationResultBox.textContent = "No recommendation has been requested yet.";
  setRecommendationStatus("Waiting for itinerary");
}

fileForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (!fileInput.files.length) {
    renderJson({ error: "Select an .eml file before running extraction." });
    resetRecommendationSection();
    renderItinerary(null, {
      summary: itinerarySummary,
      emptyState: itineraryEmpty,
      container: itineraryContainer
    });
    setStatus("File required");
    return;
  }
  const formData = new FormData();
  formData.append("file", fileInput.files[0]);
  setStatus("Processing file...");
  setLoading(true);
  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(EXTRACTION_ENDPOINT, {
      method: "POST",
      headers: {
        [csrfState.headerName]: csrfToken
      },
      body: formData
    });
    const payload = await handleResponse(response);
    renderJson(payload);
    renderItinerary(payload, {
      summary: itinerarySummary,
      emptyState: itineraryEmpty,
      container: itineraryContainer
    });
    renderRecommendationButtons(payload);
    setStatus("Extraction completed");
  } catch (error) {
    renderJson({ error: error.message });
    resetRecommendationSection();
    renderItinerary(null, {
      summary: itinerarySummary,
      emptyState: itineraryEmpty,
      container: itineraryContainer
    });
    setStatus("Error");
  } finally {
    setLoading(false);
  }
});

if (logoutButton) {
  logoutButton.addEventListener("click", async () => {
    logoutButton.disabled = true;
    try {
      const csrfToken = ensureCsrfToken();
      const response = await fetch(LOGOUT_ENDPOINT, {
        method: "POST",
        headers: {
          [csrfState.headerName]: csrfToken
        }
      });
      if (!response.ok) {
        throw new Error("Logout failed.");
      }
      window.location.assign("/");
    } catch (error) {
      logoutButton.disabled = false;
      setStatus(error.message || "Logout failed");
    }
  });
}

try {
  ensureCsrfToken();
} catch (error) {
  setStatus(error.message || "Security token unavailable");
}
