const tripPage = document.getElementById("trip-page");
const tripId = tripPage?.dataset.tripId;
const statusLabel = document.getElementById("status");
const resultBox = document.getElementById("result");
const itinerarySummary = document.getElementById("itinerary-summary");
const itineraryEmpty = document.getElementById("itinerary-empty");
const itineraryContainer = document.getElementById("itinerary");
const segmentsHeadingIcon = document.getElementById("segments-heading-icon");
const segmentsHeadingLabel = document.getElementById("segments-heading-label");
const recommendationsSection = document.getElementById("recommendations-section");
const recommendationStatusLabel = document.getElementById("recommendation-status");
const recommendationEmpty = document.getElementById("recommendation-empty");
const recommendationDaysControl = document.getElementById("recommendation-days");
const recommendationButtons = document.getElementById("recommendation-buttons");
const recommendationContent = document.getElementById("recommendation-content");
const recommendationResultBox = document.getElementById("recommendation-result");
const generateRecommendationButton = document.getElementById("generate-recommendation-button");
const generateRecommendationSpinner = document.getElementById("generate-recommendation-spinner");
const generateRecommendationLabel = document.getElementById("generate-recommendation-label");
const saveRecommendationButton = document.getElementById("save-recommendation-button");
const saveRecommendationSpinner = document.getElementById("save-recommendation-spinner");
const saveRecommendationLabel = document.getElementById("save-recommendation-label");
const tripNameHeading = document.getElementById("trip-name-heading");
const renameTripForm = document.getElementById("rename-trip-form");
const renameTripInput = document.getElementById("rename-trip-input");
const renameTripAlert = document.getElementById("rename-trip-alert");
const renameTripSubmit = document.getElementById("rename-trip-submit");
const renameTripSpinner = document.getElementById("rename-trip-spinner");
const renameTripLabel = document.getElementById("rename-trip-label");
const renameTripModalElement = document.getElementById("rename-trip-modal");
const renameTripModal = renameTripModalElement ? bootstrap.Modal.getOrCreateInstance(renameTripModalElement) : null;
const deleteTripAlert = document.getElementById("delete-trip-alert");
const deleteTripSubmit = document.getElementById("delete-trip-submit");
const deleteTripSpinner = document.getElementById("delete-trip-spinner");
const deleteTripLabel = document.getElementById("delete-trip-label");
const deleteTripModalElement = document.getElementById("delete-trip-modal");
const deleteTripModal = deleteTripModalElement ? bootstrap.Modal.getOrCreateInstance(deleteTripModalElement) : null;

const { csrfState, ensureCsrfToken, handleResponse } = window.httpUi;

const tripState = {
  detail: null,
  selectedDestination: null,
  currentRecommendation: null,
  currentRecommendationKey: null,
  savedRecommendationsByDestination: new Map(),
  canSaveCurrentRecommendation: false,
  selectedDays: 3
};

function setStatus(message) {
  statusLabel.textContent = message;
}

function setRenameTripAlert(message) {
  if (!renameTripAlert) {
    return;
  }
  if (!message) {
    renameTripAlert.textContent = "";
    renameTripAlert.classList.add("d-none");
    return;
  }
  renameTripAlert.textContent = message;
  renameTripAlert.classList.remove("d-none");
}

function setRecommendationStatus(message) {
  recommendationStatusLabel.textContent = message;
}

function setDeleteTripAlert(message) {
  if (!deleteTripAlert) {
    return;
  }
  if (!message) {
    deleteTripAlert.textContent = "";
    deleteTripAlert.classList.add("d-none");
    return;
  }
  deleteTripAlert.textContent = message;
  deleteTripAlert.classList.remove("d-none");
}

function renderJson(payload) {
  resultBox.textContent = JSON.stringify(payload, null, 2);
}

function renderRecommendationJson(payload) {
  recommendationResultBox.textContent = JSON.stringify(payload, null, 2);
}

function recommendationDays() {
  return tripState.selectedDays;
}

function renderRecommendationDaysSelection() {
  recommendationDaysControl?.querySelectorAll("[data-days]").forEach((button) => {
    const days = Number(button.dataset.days);
    const item = button.closest(".page-item");
    const isSelected = days === tripState.selectedDays;
    if (item) {
      item.classList.toggle("active", isSelected);
      item.setAttribute("aria-current", isSelected ? "page" : "false");
    }
  });
}

function setRecommendationInputsDisabled(isDisabled) {
  recommendationDaysControl?.querySelectorAll("[data-days]").forEach((button) => {
    button.disabled = isDisabled;
  });
  recommendationButtons.querySelectorAll("button").forEach((button) => {
    button.disabled = isDisabled;
  });
}

function destinationKey(city, country) {
  return `${city}|${country}`;
}

function recommendationFallbackAirport(city, country) {
  const segments = Array.isArray(tripState.detail?.extraction?.enrichment?.segments)
    ? tripState.detail.extraction.enrichment.segments
    : [];

  return segments
    .map((segment) => segment?.arrivalAirport)
    .find((airport) => airport
      && airport.city === city
      && airport.countryName === country
      && airport.latitude != null
      && airport.longitude != null) || null;
}

function recommendationFallbackStation(city, country) {
  const segments = Array.isArray(tripState.detail?.extraction?.trainEnrichment?.segments)
    ? tripState.detail.extraction.trainEnrichment.segments
    : [];

  return segments
    .find((segment) => segment
      && segment.destinationCity === city
      && segment.destinationCountryName === country
      && segment.destinationLatitude != null
      && segment.destinationLongitude != null) || null;
}

function recommendationFallbackPoint(city, country) {
  if (isTrainTrip()) {
    const station = recommendationFallbackStation(city, country);
    return station ? {
      name: station.destinationStation,
      latitude: station.destinationLatitude,
      longitude: station.destinationLongitude,
      icon: "train",
      label: station.destinationStation,
      tooltip: [station.destinationStation, station.destinationCity, station.destinationCountryName].filter(Boolean).join(" · ")
    } : null;
  }

  const airport = recommendationFallbackAirport(city, country);
  return airport ? {
    code: airport.code,
    name: airport.name,
    latitude: airport.latitude,
    longitude: airport.longitude,
    icon: "airport",
    label: airport.code,
    tooltip: [airport.code, airport.name].filter(Boolean).join(" · ")
  } : null;
}

function isTrainTrip(detail = tripState.detail) {
  return detail?.tripType === "train" || detail?.extraction?.tripType === "train";
}

function recommendationCacheKey(payload) {
  return window.recommendationsUi.key(payload.city, payload.country, payload.days);
}

function recommendationDestinations(payload) {
  const segments = isTrainTrip()
    ? (Array.isArray(payload?.trainEnrichment?.segments) ? payload.trainEnrichment.segments : [])
    : (Array.isArray(payload?.enrichment?.segments) ? payload.enrichment.segments : []);
  const destinationsByKey = new Map();

  segments.forEach((segment) => {
    const city = isTrainTrip() ? segment?.destinationCity : segment?.arrivalAirport?.city;
    const country = isTrainTrip() ? segment?.destinationCountryName : segment?.arrivalAirport?.countryName;
    const countryCode = isTrainTrip() ? segment?.destinationCountryCode : segment?.arrivalAirport?.countryCode;
    if (!city || !country) {
      return;
    }

    const key = destinationKey(city, country);
    if (!destinationsByKey.has(key)) {
      destinationsByKey.set(key, { city, country, countryCode });
    }
  });

  return [...destinationsByKey.values()];
}

function setGenerateLoading(isLoading) {
  setRecommendationInputsDisabled(isLoading);
  generateRecommendationButton.disabled = isLoading || !tripState.selectedDestination;
  generateRecommendationSpinner.classList.toggle("d-none", !isLoading);
  generateRecommendationLabel.textContent = isLoading ? "Generating..." : "Generate";
  saveRecommendationButton.disabled = isLoading || !tripState.currentRecommendation;
}

function setSaveLoading(isLoading) {
  saveRecommendationButton.disabled = isLoading || !tripState.currentRecommendation || !tripState.canSaveCurrentRecommendation;
  saveRecommendationSpinner.classList.toggle("d-none", !isLoading);
  saveRecommendationLabel.textContent = isLoading ? "Saving..." : "Save";
}

function setRenameTripLoading(isLoading) {
  if (!renameTripSubmit) {
    return;
  }
  renameTripSubmit.disabled = isLoading;
  renameTripSpinner.classList.toggle("d-none", !isLoading);
  renameTripLabel.textContent = isLoading ? "Saving..." : "Save";
}

function setDeleteTripLoading(isLoading) {
  if (!deleteTripSubmit) {
    return;
  }
  deleteTripSubmit.disabled = isLoading;
  deleteTripSpinner.classList.toggle("d-none", !isLoading);
  deleteTripLabel.textContent = isLoading ? "Deleting..." : "Delete";
}

function resetRecommendationView(message) {
  tripState.currentRecommendation = null;
  tripState.currentRecommendationKey = null;
  tripState.canSaveCurrentRecommendation = false;
  recommendationContent.innerHTML = "";
  recommendationResultBox.textContent = "No recommendation has been loaded yet.";
  recommendationEmpty.textContent = message;
  recommendationEmpty.classList.remove("d-none");
  window.recommendationsUi.state.selectedKey = null;
  saveRecommendationButton.disabled = true;
}

function primeRecommendationCache(payload, options = {}) {
  const cacheKey = recommendationCacheKey(payload);
  const existing = window.recommendationsUi.state.cache.get(cacheKey);
  const defaultSelections = Array.isArray(payload?.itinerary) ? payload.itinerary.map(() => 0) : [];
  const hasAllCoordinates = window.recommendationsUi.hasAllCoordinates(payload);
  window.recommendationsUi.state.cache.set(cacheKey, {
    payload,
    daySelections: existing?.daySelections || defaultSelections,
    selectedDayIndex: existing?.selectedDayIndex || 0,
    geocodingStatus: hasAllCoordinates ? "done" : "idle",
    isSaved: options.isSaved ?? existing?.isSaved ?? false,
    persistingCoordinates: false,
    geocodingRequestId: existing?.geocodingRequestId || 0
  });
  return cacheKey;
}

function updateCachedRecommendation(cacheKey, payload, options = {}) {
  const stateEntry = window.recommendationsUi.state.cache.get(cacheKey);
  if (!stateEntry) {
    return;
  }
  stateEntry.payload = payload;
  if (typeof options.isSaved === "boolean") {
    stateEntry.isSaved = options.isSaved;
  }
  if (typeof options.geocodingStatus === "string") {
    stateEntry.geocodingStatus = options.geocodingStatus;
  }
}

function renderSelectedRecommendationFromCache() {
  const cacheKey = window.recommendationsUi.state.selectedKey;
  if (!cacheKey) {
    return;
  }
  const stateEntry = window.recommendationsUi.state.cache.get(cacheKey);
  if (!stateEntry) {
    return;
  }
  tripState.currentRecommendation = stateEntry.payload;
  tripState.currentRecommendationKey = cacheKey;
  renderRecommendationJson(stateEntry.payload);
  try {
    window.recommendationsUi.render(stateEntry.payload, {
      content: recommendationContent,
      fallbackPoint: recommendationFallbackPoint(stateEntry.payload.city, stateEntry.payload.country)
    });
  } catch (error) {
    console.error(error);
    recommendationContent.innerHTML = "";
    recommendationEmpty.textContent = "Recommendation loaded, but the map could not be rendered.";
    recommendationEmpty.classList.remove("d-none");
  }
}

async function persistSavedRecommendationCoordinates(cacheKey, payload) {
  const stateEntry = window.recommendationsUi.state.cache.get(cacheKey);
  if (!stateEntry || stateEntry.persistingCoordinates) {
    return;
  }

  stateEntry.persistingCoordinates = true;
  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(`/api/trips/${encodeURIComponent(tripId)}/recommendations`, {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
        [csrfState.headerName]: csrfToken
      },
      body: JSON.stringify(payload)
    });
    const savedPayload = await handleResponse(response, "Recommendation coordinate save failed.");
    tripState.savedRecommendationsByDestination.set(
      destinationKey(savedPayload.city, savedPayload.country),
      savedPayload
    );
    updateCachedRecommendation(cacheKey, savedPayload, {
      isSaved: true,
      geocodingStatus: "done"
    });
    if (tripState.currentRecommendationKey === cacheKey) {
      renderSelectedRecommendationFromCache();
    }
  } catch (error) {
    console.error(error);
  } finally {
    const latestEntry = window.recommendationsUi.state.cache.get(cacheKey);
    if (latestEntry) {
      latestEntry.persistingCoordinates = false;
    }
  }
}

async function geocodeRecommendationInBackground(cacheKey) {
  const stateEntry = window.recommendationsUi.state.cache.get(cacheKey);
  if (!stateEntry || stateEntry.geocodingStatus === "pending") {
    return;
  }
  if (window.recommendationsUi.hasAllCoordinates(stateEntry.payload)) {
    stateEntry.geocodingStatus = "done";
    return;
  }

  const requestId = (stateEntry.geocodingRequestId || 0) + 1;
  stateEntry.geocodingRequestId = requestId;
  stateEntry.geocodingStatus = "pending";
  if (tripState.currentRecommendationKey === cacheKey) {
    renderSelectedRecommendationFromCache();
  }

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch("/api/recommendations/geocode", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        [csrfState.headerName]: csrfToken
      },
      body: JSON.stringify(stateEntry.payload)
    });
    const geocodedPayload = await handleResponse(response, "Recommendation geocoding failed.");
    const latestEntry = window.recommendationsUi.state.cache.get(cacheKey);
    if (!latestEntry || latestEntry.geocodingRequestId !== requestId) {
      return;
    }
    updateCachedRecommendation(cacheKey, geocodedPayload, {
      geocodingStatus: "done"
    });

    if (tripState.savedRecommendationsByDestination.has(destinationKey(geocodedPayload.city, geocodedPayload.country))) {
      tripState.savedRecommendationsByDestination.set(
        destinationKey(geocodedPayload.city, geocodedPayload.country),
        geocodedPayload
      );
    }

    if (tripState.currentRecommendationKey === cacheKey) {
      renderSelectedRecommendationFromCache();
    }

    if (latestEntry.isSaved) {
      void persistSavedRecommendationCoordinates(cacheKey, geocodedPayload);
    }
  } catch (error) {
    const latestEntry = window.recommendationsUi.state.cache.get(cacheKey);
    if (latestEntry && latestEntry.geocodingRequestId === requestId) {
      latestEntry.geocodingStatus = "done";
    }
    if (tripState.currentRecommendationKey === cacheKey) {
      renderSelectedRecommendationFromCache();
    }
    console.error(error);
  }
}

function showRecommendation(payload, options = {}) {
  tripState.currentRecommendation = payload;
  tripState.canSaveCurrentRecommendation = options.allowSave === true;
  const cacheKey = primeRecommendationCache(payload, options);
  tripState.currentRecommendationKey = cacheKey;
  window.recommendationsUi.state.selectedKey = cacheKey;
  recommendationEmpty.classList.add("d-none");
  renderRecommendationJson(payload);
  try {
    window.recommendationsUi.render(payload, {
      content: recommendationContent,
      fallbackPoint: recommendationFallbackPoint(payload.city, payload.country)
    });
  } catch (error) {
    console.error(error);
    recommendationContent.innerHTML = "";
    recommendationEmpty.textContent = "Recommendation loaded, but the map could not be rendered.";
    recommendationEmpty.classList.remove("d-none");
  }
  saveRecommendationButton.disabled = false;
  window.setTimeout(() => {
    void geocodeRecommendationInBackground(cacheKey);
  }, 0);

  if (options.statusMessage) {
    setRecommendationStatus(options.statusMessage);
  }
}

function markSelectedRecommendationButton(selectedCity, selectedCountry) {
  recommendationButtons.querySelectorAll("button").forEach((button) => {
    const isSelected = button.dataset.city === selectedCity && button.dataset.country === selectedCountry;
    const item = button.closest(".page-item");
    if (item) {
      item.classList.toggle("active", isSelected);
      item.setAttribute("aria-current", isSelected ? "page" : "false");
    }
  });
}

function selectDestination(city, country) {
  tripState.selectedDestination = { city, country };
  markSelectedRecommendationButton(city, country);
  generateRecommendationButton.disabled = false;

  const savedRecommendation = tripState.savedRecommendationsByDestination.get(destinationKey(city, country));
  if (savedRecommendation) {
    tripState.selectedDays = savedRecommendation.days;
    renderRecommendationDaysSelection();
    showRecommendation(savedRecommendation, { allowSave: false, isSaved: true });
    setRecommendationStatus("");
    return;
  }

  resetRecommendationView("No saved itinerary yet");
  setRecommendationStatus("");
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

  recommendationButtons.innerHTML = destinations.map((destination, index) => `
    <li class="page-item" id="recommendation-button-${index}">
      <button
        type="button"
        class="page-link"
        data-city="${escapeAttribute(destination.city)}"
        data-country="${escapeAttribute(destination.country)}">
        ${destination.countryCode ? `${escapeHtml(countryFlagEmoji(destination.countryCode))} ` : ""}
        ${escapeHtml(destination.city)}
      </button>
    </li>
  `).join("");

  recommendationButtons.querySelectorAll("button").forEach((button) => {
    button.addEventListener("click", () => {
      selectDestination(button.dataset.city, button.dataset.country);
    });
  });

  const firstDestination = destinations[0];
  if (firstDestination) {
    selectDestination(firstDestination.city, firstDestination.country);
  }
}

function loadSavedRecommendations(savedRecommendations) {
  tripState.savedRecommendationsByDestination.clear();
  window.recommendationsUi.state.cache.clear();
  window.recommendationsUi.state.selectedKey = null;

  savedRecommendations.forEach((recommendation) => {
    tripState.savedRecommendationsByDestination.set(
      destinationKey(recommendation.city, recommendation.country),
      recommendation
    );
    primeRecommendationCache(recommendation, { isSaved: true });
  });
}

function updateTripHeader(detail) {
  if (tripNameHeading) {
    tripNameHeading.textContent = detail.name;
  }
  if (renameTripInput) {
    renameTripInput.value = detail.name;
  }
}

function updateTripMode(detail) {
  const trainTrip = isTrainTrip(detail);
  if (segmentsHeadingIcon) {
    segmentsHeadingIcon.className = `bi ${trainTrip ? "bi-train-front-fill" : "bi-airplane-fill"} text-primary`;
  }
  if (segmentsHeadingLabel) {
    segmentsHeadingLabel.textContent = trainTrip ? "Trains" : "Flights";
  }
  if (recommendationsSection) {
    recommendationsSection.classList.remove("d-none");
  }
}

async function loadTrip() {
  setStatus("Loading trip...");
  setRecommendationStatus("Loading trip...");

  try {
    const response = await fetch(`/api/trips/${encodeURIComponent(tripId)}`);
    const payload = await handleResponse(response, "Trip load failed.");
    tripState.detail = payload;
    updateTripHeader(payload);
    updateTripMode(payload);
    renderJson(payload);
    renderItinerary(payload.extraction, {
      summary: itinerarySummary,
      emptyState: itineraryEmpty,
      container: itineraryContainer
    });
    loadSavedRecommendations(Array.isArray(payload.savedRecommendations) ? payload.savedRecommendations : []);
    renderRecommendationButtons(payload.extraction);
    setStatus("");
  } catch (error) {
    renderJson({ error: error.message });
    renderItinerary(null, {
      summary: itinerarySummary,
      emptyState: itineraryEmpty,
      container: itineraryContainer
    });
    resetRecommendationView("Unable to load recommendations because the trip could not be loaded.");
    setStatus(error.message || "Trip load failed");
  }
}

async function renameTrip(event) {
  event.preventDefault();
  if (!renameTripInput) {
    return;
  }

  setRenameTripAlert("");
  setRenameTripLoading(true);

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(`/api/trips/${encodeURIComponent(tripId)}/name`, {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
        [csrfState.headerName]: csrfToken
      },
      body: JSON.stringify({
        name: renameTripInput.value
      })
    });
    const payload = await handleResponse(response, "Trip rename failed.");
    tripState.detail = payload;
    updateTripHeader(payload);
    renderJson(payload);
    if (renameTripModal) {
      renameTripModal.hide();
    }
  } catch (error) {
    setRenameTripAlert(error.message || "Trip rename failed.");
  } finally {
    setRenameTripLoading(false);
  }
}

async function generateRecommendation() {
  if (!tripState.selectedDestination) {
    return;
  }

  setGenerateLoading(true);
  setRecommendationStatus(`Generating recommendations for ${tripState.selectedDestination.city}...`);

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(`/api/trips/${encodeURIComponent(tripId)}/recommendations/generate`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        [csrfState.headerName]: csrfToken
      },
      body: JSON.stringify({
        city: tripState.selectedDestination.city,
        country: tripState.selectedDestination.country,
        days: recommendationDays()
      })
    });
    const payload = await handleResponse(response, "Recommendation generation failed.");
    showRecommendation(payload, {
      statusMessage: `${payload.days}-day recommendation generated for ${payload.city}`,
      allowSave: true,
      isSaved: false
    });
  } catch (error) {
    resetRecommendationView(error.message || "Recommendation generation failed.");
    setRecommendationStatus("Recommendation error");
  } finally {
    setGenerateLoading(false);
  }
}

async function deleteTrip() {
  setDeleteTripAlert("");
  setDeleteTripLoading(true);

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(`/api/trips/${encodeURIComponent(tripId)}`, {
      method: "DELETE",
      headers: {
        [csrfState.headerName]: csrfToken
      }
    });
    await handleResponse(response, "Trip delete failed.");
    if (deleteTripModal) {
      deleteTripModal.hide();
    }
    window.location.assign("/trips");
  } catch (error) {
    setDeleteTripAlert(error.message || "Trip delete failed.");
    setDeleteTripLoading(false);
  }
}

async function saveRecommendation() {
  if (!tripState.currentRecommendation) {
    return;
  }

  setSaveLoading(true);
  setRecommendationStatus(`Saving itinerary for ${tripState.currentRecommendation.city}...`);

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(`/api/trips/${encodeURIComponent(tripId)}/recommendations`, {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
        [csrfState.headerName]: csrfToken
      },
      body: JSON.stringify(tripState.currentRecommendation)
    });
    const payload = await handleResponse(response, "Save failed.");
    tripState.savedRecommendationsByDestination.set(
      destinationKey(payload.city, payload.country),
      payload
    );
    tripState.canSaveCurrentRecommendation = false;
    tripState.selectedDays = payload.days;
    renderRecommendationDaysSelection();
    showRecommendation(payload, { allowSave: false, isSaved: true });
    setRecommendationStatus("");
  } catch (error) {
    setRecommendationStatus(error.message || "Save failed");
  } finally {
    setSaveLoading(false);
  }
}

generateRecommendationButton.addEventListener("click", () => {
  void generateRecommendation();
});

saveRecommendationButton.addEventListener("click", () => {
  void saveRecommendation();
});

if (renameTripForm) {
  renameTripForm.addEventListener("submit", (event) => {
    void renameTrip(event);
  });
}

recommendationDaysControl?.querySelectorAll("[data-days]").forEach((button) => {
  button.addEventListener("click", () => {
    const days = Number(button.dataset.days);
    if (!Number.isNaN(days)) {
      tripState.selectedDays = days;
      renderRecommendationDaysSelection();
    }
  });
});

renderRecommendationDaysSelection();

if (deleteTripSubmit) {
  deleteTripSubmit.addEventListener("click", () => {
    void deleteTrip();
  });
}

try {
  ensureCsrfToken();
  void loadTrip();
} catch (error) {
  setStatus(error.message || "Security token unavailable");
  resetRecommendationView("Security token unavailable.");
}
