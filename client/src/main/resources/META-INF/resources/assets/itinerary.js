// Browser-side itinerary rendering helpers.
// Docs:
// https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide
// https://developer.mozilla.org/en-US/docs/Web/API/Element/innerHTML

const ASCII_UPPERCASE_A_CODE_POINT = 65;
const REGIONAL_INDICATOR_SYMBOL_LETTER_A_CODE_POINT = 127462;
const ENGLISH_LONG_DATE_FORMATTER = new Intl.DateTimeFormat("en-US", {
  weekday: "long",
  day: "numeric",
  month: "long",
  year: "numeric"
});

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function escapeAttribute(value) {
  return escapeHtml(value);
}

function normalizeSegments(payload) {
  if (payload?.tripType === "train") {
    const segments = payload?.trainExtraction?.segments;
    return Array.isArray(segments) ? [...segments] : [];
  }
  const segments = payload?.extraction?.segments;
  return Array.isArray(segments) ? [...segments] : [];
}

function normalizeEnrichedSegments(payload) {
  if (payload?.tripType === "train") {
    const segments = payload?.trainEnrichment?.segments;
    return Array.isArray(segments) ? [...segments] : [];
  }
  const segments = payload?.enrichment?.segments;
  return Array.isArray(segments) ? [...segments] : [];
}

function airportCode(value) {
  if (!value) {
    return "";
  }
  return typeof value === "string" ? value : (value.code || "");
}

function countryFlagEmoji(countryCode) {
  if (!countryCode || countryCode.length !== 2) {
    return "";
  }
  return countryCode
    .toUpperCase()
    .split("")
    .map((char) => {
      const regionalIndicatorCodePoint =
        REGIONAL_INDICATOR_SYMBOL_LETTER_A_CODE_POINT + (char.charCodeAt(0) - ASCII_UPPERCASE_A_CODE_POINT);
      return String.fromCodePoint(regionalIndicatorCodePoint);
    })
    .join("");
}

function segmentSortKey(segment) {
  if (segment.originStation || segment.destinationStation) {
    return [
      segment.trainNumber || "",
      segment.originStation || "",
      segment.destinationStation || "",
      segment.departureDate || "",
      segment.departureTime || ""
    ].join("|");
  }
  return [
    segment.flightNumber || "",
    airportCode(segment.departureAirport),
    airportCode(segment.arrivalAirport),
    segment.departureDate || "",
    segment.departureTime || ""
  ].join("|");
}

function segmentChronologicalSortKey(segment) {
  return [
    segment.departureDate || "",
    segment.departureTime || "",
    segmentSortKey(segment)
  ].join("|");
}

function enrichmentBySegmentKey(payload) {
  return new Map(
    normalizeEnrichedSegments(payload).map((segment) => [segmentSortKey(segment), segment])
  );
}

function airportMetaLine(airport) {
  if (!airport) {
    return "";
  }
  const airportName = airport.name ? escapeHtml(airport.name) : "";
  const countryLabel = airport.countryName
    ? escapeHtml([countryFlagEmoji(airport.countryCode), airport.countryName].filter(Boolean).join(" "))
    : "";
  if (!airportName && !countryLabel) {
    return "";
  }
  return `
    <div class="small text-secondary mt-2">
      ${airportName ? `<div>${airportName}</div>` : ""}
      ${countryLabel ? `<div>${countryLabel}</div>` : ""}
    </div>
  `;
}

function stationMetaLine(enrichment, prefix) {
  const city = enrichment?.[`${prefix}City`];
  const countryCode = enrichment?.[`${prefix}CountryCode`];
  const countryName = enrichment?.[`${prefix}CountryName`];
  const countryLabel = countryName
    ? [countryFlagEmoji(countryCode), countryName].filter(Boolean).join(" ")
    : "";
  if (!city && !countryLabel) {
    return "";
  }
  return `
    <div class="small text-secondary mt-2">
      ${city ? `<div>${escapeHtml(city)}</div>` : ""}
      ${countryLabel ? `<div>${escapeHtml(countryLabel)}</div>` : ""}
    </div>
  `;
}

function airlineMetaLine(airline) {
  if (!airline?.name) {
    return "";
  }
  const airlineLabel = [countryFlagEmoji(airline.countryCode), escapeHtml(airline.name)].filter(Boolean).join(" ");
  return airlineLabel;
}

function mapPreviewData(elementId, enrichment) {
  if (enrichment?.originLatitude != null
    && enrichment?.originLongitude != null
    && enrichment?.destinationLatitude != null
    && enrichment?.destinationLongitude != null) {
    return {
      elementId,
      originStation: {
        name: enrichment.originStation,
        latitude: enrichment.originLatitude,
        longitude: enrichment.originLongitude,
        countryCode: enrichment.originCountryCode
      },
      destinationStation: {
        name: enrichment.destinationStation,
        latitude: enrichment.destinationLatitude,
        longitude: enrichment.destinationLongitude,
        countryCode: enrichment.destinationCountryCode
      }
    };
  }
  if (!enrichment?.departureAirport || !enrichment?.arrivalAirport) {
    return null;
  }
  return {
    elementId,
    departureAirport: enrichment.departureAirport,
    arrivalAirport: enrichment.arrivalAirport
  };
}

function renderTrainSegment(segment, enrichment, index, mapElementId, initialMapMessage) {
  return `
    <article class="card border trip-shell">
      <div class="card-body p-2">
        <div class="segment-map-card">
          <div id="${mapElementId}" class="segment-map-canvas d-flex align-items-center justify-content-center text-center text-secondary small p-3">
            ${escapeHtml(initialMapMessage)}
          </div>
          <div class="segment-overlay">
            <div class="mb-3">
              <div class="segment-header-line mb-2">
                <span class="segment-header-item text-uppercase small">
                  <i class="bi bi-signpost-2 text-primary"></i>
                  <span>Seg ${index + 1}</span>
                </span>
                <span class="segment-header-item">
                  <i class="bi bi-train-front"></i>
                  <span>${escapeHtml(segment.trainNumber || "Train")}</span>
                </span>
              </div>
            </div>
            <div class="segment-overlay-grid">
              <div class="segment-meta-card">
                <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                  <i class="bi bi-arrow-up-right-circle-fill text-primary"></i>
                  <span>Departure station</span>
                </div>
                <div class="fs-4 fw-semibold">${escapeHtml(segment.originStation || "-")}</div>
                ${stationMetaLine(enrichment, "origin")}
              </div>
              <div class="segment-meta-card">
                <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                  <i class="bi bi-arrow-down-right-circle-fill text-primary"></i>
                  <span>Arrival station</span>
                </div>
                <div class="fs-4 fw-semibold">${escapeHtml(segment.destinationStation || "-")}</div>
                ${stationMetaLine(enrichment, "destination")}
              </div>
              <div class="segment-meta-card">
                <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                  <i class="bi bi-calendar-date-fill text-primary"></i>
                  <span>Departure date</span>
                </div>
                <div class="fs-5 fw-semibold">${escapeHtml(formatDepartureDate(segment.departureDate))}</div>
              </div>
              <div class="segment-meta-card">
                <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                  <i class="bi bi-clock-fill text-primary"></i>
                  <span>Departure time</span>
                </div>
                <div class="fs-5 fw-semibold">${escapeHtml(segment.departureTime || "-")}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </article>
  `;
}

function airportUsefulLinks(enrichment) {
  const airports = [enrichment?.departureAirport, enrichment?.arrivalAirport].filter(Boolean);
  const linksByUrl = new Map();

  airports.forEach((airport) => {
    if (!airport.wikipediaLink || linksByUrl.has(airport.wikipediaLink)) {
      return;
    }
    linksByUrl.set(airport.wikipediaLink, {
      code: airport.code,
      url: airport.wikipediaLink
    });
  });

  return [...linksByUrl.values()];
}

function usefulLinksMarkup(enrichment) {
  const links = airportUsefulLinks(enrichment);
  if (!links.length) {
    return "";
  }
  return `
    <div class="segment-links-footer">
      <span class="fw-semibold text-uppercase">Useful links:</span>
      <span class="ms-2 d-inline-flex flex-wrap gap-3">
        ${links.map((link) => `
          <a href="${escapeAttribute(link.url)}" target="_blank" rel="noreferrer noopener">
            <span>${escapeHtml(link.code)}</span>
            <i class="bi bi-arrow-up-right"></i>
          </a>
        `).join("")}
      </span>
    </div>
  `;
}

function formatDepartureDate(value) {
  if (!value) {
    return "-";
  }
  const parsedDate = new Date(`${value}T00:00:00`);
  if (Number.isNaN(parsedDate.getTime())) {
    return value;
  }
  return ENGLISH_LONG_DATE_FORMATTER.format(parsedDate);
}

function renderItinerary(payload, elements) {
  const { summary, emptyState, container } = elements;
  const segments = normalizeSegments(payload).sort((left, right) =>
    segmentChronologicalSortKey(left).localeCompare(segmentChronologicalSortKey(right))
  );
  const enrichmentsBySegmentKey = enrichmentBySegmentKey(payload);

  if (!segments.length) {
    summary.classList.add("d-none");
    summary.innerHTML = "";
    emptyState.classList.remove("d-none");
    container.innerHTML = "";
    return;
  }

  const passenger = payload?.extraction?.passenger;
  const isTrainTrip = payload?.tripType === "train";
  const codeCard = isTrainTrip
    ? {
        label: "Ticket",
        value: payload?.trainExtraction?.bookingCode || "-",
        icon: "bi-ticket-perforated-fill"
      }
    : {
        label: "PNR",
        value: payload?.extraction?.pnr || "-",
        icon: "bi-ticket-perforated-fill"
      };
  const summaryCards = [
    {
      label: "Passenger",
      value: (isTrainTrip ? payload?.trainExtraction?.passenger : passenger) || "-",
      icon: "bi-person-fill"
    },
    codeCard
  ];

  summary.innerHTML = summaryCards.map((item) => `
    <div class="col-12 col-md-6">
      <div class="card border trip-shell h-100">
        <div class="card-body">
          <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
            <i class="bi ${item.icon}"></i>
            <span>${escapeHtml(item.label)}</span>
          </div>
          <div class="fw-semibold fs-5">${escapeHtml(item.value)}</div>
        </div>
      </div>
    </div>
  `).join("");
  summary.classList.remove("d-none");
  emptyState.classList.add("d-none");
  const segmentMaps = [];
  container.innerHTML = segments.map((segment, index) => {
    const enrichment = enrichmentsBySegmentKey.get(segmentSortKey(segment));
    const mapElementId = `segment-map-${index}`;
    const mapData = mapPreviewData(mapElementId, enrichment);
    const initialMapMessage = mapData ? "Loading map..." : "Map unavailable for this segment.";
    if (mapData) {
      segmentMaps.push(mapData);
    }
    if (isTrainTrip) {
      return renderTrainSegment(segment, enrichment, index, mapElementId, initialMapMessage);
    }
    return `
      <article class="card border trip-shell">
        <div class="card-body p-2">
          <div class="segment-map-card">
            <div id="${mapElementId}" class="segment-map-canvas d-flex align-items-center justify-content-center text-center text-secondary small p-3">
              ${escapeHtml(initialMapMessage)}
            </div>
            <div class="segment-overlay">
              <div class="mb-3">
                <div class="segment-header-line mb-2">
                  <span class="segment-header-item text-uppercase small">
                    <i class="bi bi-signpost-2 text-primary"></i>
                    <span>Seg ${index + 1}</span>
                  </span>
                  <span class="segment-header-item">
                    <i class="bi bi-airplane"></i>
                    <span>${escapeHtml(segment.flightNumber || "Unknown")}</span>
                  </span>
                  <span class="segment-header-item">
                    ${airlineMetaLine(enrichment?.airline)}
                  </span>
                </div>
              </div>
              <div class="segment-overlay-grid">
                <div class="segment-meta-card">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-arrow-up-right-circle-fill text-primary"></i>
                    <span>Departure airport</span>
                  </div>
                  <div class="fs-4 fw-semibold">${escapeHtml(segment.departureAirport || "-")}</div>
                  ${airportMetaLine(enrichment?.departureAirport)}
                </div>
                <div class="segment-meta-card">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-arrow-down-right-circle-fill text-primary"></i>
                    <span>Arrival airport</span>
                  </div>
                  <div class="fs-4 fw-semibold">${escapeHtml(segment.arrivalAirport || "-")}</div>
                  ${airportMetaLine(enrichment?.arrivalAirport)}
                </div>
                <div class="segment-meta-card">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-calendar-date-fill text-primary"></i>
                    <span>Departure date</span>
                  </div>
                  <div class="fs-5 fw-semibold">${escapeHtml(formatDepartureDate(segment.departureDate))}</div>
                </div>
                <div class="segment-meta-card">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-clock-fill text-primary"></i>
                    <span>Departure time</span>
                  </div>
                  <div class="fs-5 fw-semibold">${escapeHtml(segment.departureTime || "-")}</div>
                </div>
              </div>
            </div>
          </div>
          ${usefulLinksMarkup(enrichment)}
        </div>
      </article>
    `;
  }).join("");
  window.segmentMaps?.render(segmentMaps);
}
