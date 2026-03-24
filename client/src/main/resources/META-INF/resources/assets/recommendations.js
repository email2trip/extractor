const recommendationState = {
  cache: new Map(),
  selectedKey: null
};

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
    <ul class="nav nav-pills mb-3">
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

function recommendationDayMarkup(day, dayIndex, activeIndex) {
  const places = Array.isArray(day.places) ? day.places : [];
  const place = places[activeIndex] || null;
  const interest = place?.category && place.category !== "NONE"
    ? interestPresentation[place.category]
    : null;
  const isPreferred = interest && preferredInterests.has(place.category);

  return `
    <article class="card border trip-shell">
      <div class="card-body p-2">
        <div class="segment-map-card">
          <div class="recommendation-stage"></div>
          <div class="segment-overlay">
            <div class="mb-3">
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
            <div class="d-grid">
              <div class="segment-meta-card">
                <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                  <i class="bi bi-geo-alt-fill text-primary"></i>
                  <span>Point of interest</span>
                </div>
                <div class="d-flex align-items-center gap-2 mb-2">
                  <span class="recommendation-place-index">${activeIndex + 1}</span>
                  <div class="fs-5 fw-semibold">${escapeHtml(place?.name || "-")}</div>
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
                <div class="small text-secondary">${escapeHtml(place?.description || "No description available.")}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </article>
  `;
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

  elements.content.innerHTML = `
    ${recommendationTabsMarkup(itinerary, activeDayIndex)}
    ${recommendationDayMarkup(activeDay, activeDayIndex, daySelections[activeDayIndex] || 0)}
  `;

  bindRecommendationNavigation(payload, elements);
}

window.recommendationsUi = {
  key: recommendationKey,
  render: renderRecommendations,
  state: recommendationState
};
