(() => {
const recommendationState = {
  cache: new Map(),
  selectedKey: null
};

const RECOMMENDATION_MAP_ELEMENT_ID = "recommendation-map";

const preferredInterests = new Set(
  (document.getElementById("recommendation-content")?.dataset.preferredInterests || "")
    .split(",")
    .map((value) => value.trim())
    .filter(Boolean)
);

const interestPresentation = {
  CULTURE_HISTORIC: {
    label: "Culture & Historic",
    emoji: "🏛️",
    style: "background-color:#e7f1ff;color:#0d6efd;border:1px solid #b6d4fe;"
  },
  NATURE: {
    label: "Nature",
    emoji: "🌿",
    style: "background-color:#d1e7dd;color:#146c43;border:1px solid #a3cfbb;"
  },
  SHOPPING: {
    label: "Shopping",
    emoji: "🛍️",
    style: "background-color:#fff3cd;color:#997404;border:1px solid #ffe69c;"
  },
  NIGHTLIFE: {
    label: "Nightlife",
    emoji: "🌙",
    style: "background-color:#f1e5ff;color:#6f42c1;border:1px solid #d4b8ff;"
  },
  RELIGIOUS: {
    label: "Religious",
    emoji: "⛪",
    style: "background-color:#efe3d3;color:#7a4b1f;border:1px solid #dcc3a5;"
  }
};

function recommendationKey(city, country, days) {
  return `${city}|${country}|${days}`;
}

function recommendationTabsMarkup(itinerary, selectedDayIndex) {
  return `
    <ul class="nav nav-tabs mb-0">
      ${itinerary.map((day, dayIndex) => `
        <li class="nav-item">
          <button
            type="button"
            class="nav-link ${dayIndex === selectedDayIndex ? "active" : ""}"
            data-day-tab-index="${dayIndex}">
            Day ${escapeHtml(day.day || dayIndex + 1)}
          </button>
        </li>
      `).join("")}
    </ul>
  `;
}

function recommendationHasAllCoordinates(payload) {
  const itinerary = Array.isArray(payload?.itinerary) ? payload.itinerary : [];
  return itinerary.every((day) => Array.isArray(day?.places)
    && day.places.every((place) => place?.latitude != null && place?.longitude != null));
}

function recommendationStageMarkup(stateEntry, place, fallbackPoint) {
  if (stateEntry?.geocodingStatus === "pending") {
    return `
      <div class="d-flex h-100 w-100 flex-column align-items-center justify-content-center text-center text-secondary small p-3 gap-3">
        <span class="spinner-border text-primary" aria-hidden="true"></span>
        <span>Geolocating places on the map...</span>
      </div>
    `;
  }

  if (stateEntry?.geocodingStatus === "done"
    && (!place || place.latitude == null || place.longitude == null)
    && !fallbackPoint) {
    return `
      <div class="d-flex h-100 w-100 align-items-center justify-content-center text-center text-secondary small p-3">
        Map unavailable for this place.
      </div>
    `;
  }

  return "";
}

function preferredInterestCategory(place) {
  if (!place?.category || place.category === "NONE") {
    return null;
  }
  return preferredInterests.has(place.category) ? place.category : null;
}

function recommendationDayMarkup(day, dayIndex, activeIndex, stateEntry, fallbackPoint) {
  const places = Array.isArray(day.places) ? day.places : [];
  const place = places[activeIndex] || null;
  const interest = place?.category && place.category !== "NONE"
    ? interestPresentation[place.category]
    : null;
  const isPreferred = interest && preferredInterests.has(place.category);

  return `
    <article class="card border trip-shell">
      <div class="card-body p-2">
        <div class="recommendation-day-summary px-2 pt-2 pb-3">
          <div class="recommendation-place-header mb-2">
            <div class="segment-header-line">
              <span class="segment-header-item">
                <i class="bi bi-compass-fill text-primary"></i>
                <span class="fw-semibold">${escapeHtml(day.title || "Recommendations")}</span>
              </span>
            </div>
            <div class="d-inline-flex align-items-center gap-2">
              <button type="button" class="recommendation-nav-button" data-direction="prev" data-day-index="${dayIndex}" ${activeIndex <= 0 ? "disabled" : ""}>
                <i class="bi bi-chevron-left"></i>
              </button>
              <button type="button" class="recommendation-nav-button" data-direction="next" data-day-index="${dayIndex}" ${activeIndex >= places.length - 1 ? "disabled" : ""}>
                <i class="bi bi-chevron-right"></i>
              </button>
            </div>
          </div>
          <div class="small text-secondary">${escapeHtml(day.summary || "")}</div>
        </div>
        <div class="segment-map-card recommendation-map-card">
          <div id="${RECOMMENDATION_MAP_ELEMENT_ID}" class="segment-map-canvas recommendation-map-canvas d-flex align-items-center justify-content-center text-center text-secondary small p-3">
            ${recommendationStageMarkup(stateEntry, place, fallbackPoint)}
          </div>
          <div class="segment-overlay recommendation-overlay">
            <div class="d-flex align-items-center gap-2 mb-2">
              <span class="recommendation-place-index">${activeIndex + 1}</span>
              <div class="fs-5 fw-semibold recommendation-place-title">${escapeHtml(place?.name || "-")}</div>
            </div>
            ${interest && isPreferred ? `
              <div class="mb-2">
                <span class="badge d-inline-flex align-items-center gap-2" style="${interest.style}">
                  <span>⭐</span>
                  <span>${escapeHtml(interest.emoji)}</span>
                  <span>${escapeHtml(interest.label)}</span>
                </span>
              </div>
            ` : ""}
            <div class="small text-secondary recommendation-place-description">${escapeHtml(place?.description || "No description available.")}</div>
          </div>
        </div>
      </div>
    </article>
  `;
}

function renderActiveRecommendationMap(payload, place, fallbackPoint) {
  window.segmentMaps?.renderRecommendationPlace({
    elementId: RECOMMENDATION_MAP_ELEMENT_ID,
    place,
    preferredCategory: preferredInterestCategory(place),
    fallbackPoint,
    city: payload?.city,
    country: payload?.country
  });
}

function bindRecommendationNavigation(payload, elements) {
  elements.content.querySelectorAll("[data-day-tab-index]").forEach((button) => {
    button.addEventListener("click", () => {
      const selectedDayIndex = Number(button.dataset.dayTabIndex);
      const stateEntry = recommendationState.cache.get(recommendationState.selectedKey);
      if (!stateEntry) {
        return;
      }
      stateEntry.selectedDayIndex = selectedDayIndex;
      renderRecommendations(payload, elements);
    });
  });

  elements.content.querySelectorAll(".recommendation-nav-button").forEach((button) => {
    button.addEventListener("click", () => {
      const dayIndex = Number(button.dataset.dayIndex);
      const direction = button.dataset.direction;
      const itinerary = Array.isArray(payload?.itinerary) ? payload.itinerary : [];
      const day = itinerary[dayIndex];
      const places = Array.isArray(day?.places) ? day.places : [];
      if (!places.length) {
        return;
      }
      const current = recommendationState.cache.get(recommendationState.selectedKey)?.daySelections?.[dayIndex] ?? 0;
      const next = direction === "next" ? current + 1 : current - 1;
      if (next < 0 || next >= places.length) {
        return;
      }
      recommendationState.cache.get(recommendationState.selectedKey).daySelections[dayIndex] = next;
      renderRecommendations(payload, elements);
    });
  });
}

function renderRecommendations(payload, elements) {
  const itinerary = Array.isArray(payload?.itinerary) ? payload.itinerary : [];
  if (!itinerary.length) {
    elements.content.innerHTML = "";
    return;
  }

  const stateEntry = recommendationState.cache.get(recommendationState.selectedKey);
  const daySelections = stateEntry?.daySelections || itinerary.map(() => 0);
  const selectedDayIndex = stateEntry?.selectedDayIndex ?? 0;
  if (stateEntry) {
    stateEntry.daySelections = daySelections;
    stateEntry.selectedDayIndex = selectedDayIndex;
  }

  const activeDay = itinerary[selectedDayIndex] || itinerary[0];
  const activeDayIndex = itinerary[selectedDayIndex] ? selectedDayIndex : 0;
  const activePlaceIndex = daySelections[activeDayIndex] || 0;
  const activePlace = Array.isArray(activeDay?.places) ? (activeDay.places[activePlaceIndex] || null) : null;
  const fallbackPoint = elements.fallbackPoint || elements.fallbackAirport || null;

  elements.content.innerHTML = `
    ${recommendationTabsMarkup(itinerary, activeDayIndex)}
    ${recommendationDayMarkup(activeDay, activeDayIndex, activePlaceIndex, stateEntry, fallbackPoint)}
  `;

  bindRecommendationNavigation(payload, elements);
  if (stateEntry?.geocodingStatus === "done") {
    renderActiveRecommendationMap(payload, activePlace, fallbackPoint);
  }
}

window.recommendationsUi = {
  hasAllCoordinates: recommendationHasAllCoordinates,
  key: recommendationKey,
  render: renderRecommendations,
  state: recommendationState
};
})();
