// Browser-side itinerary rendering helpers.
// Docs:
// https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide
// https://developer.mozilla.org/en-US/docs/Web/API/Element/innerHTML

const ASCII_UPPERCASE_A_CODE_POINT = 65;
const REGIONAL_INDICATOR_SYMBOL_LETTER_A_CODE_POINT = 127462;

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function normalizeSegments(payload) {
  const segments = payload?.extraction?.segments;
  return Array.isArray(segments) ? [...segments] : [];
}

function normalizeEnrichedSegments(payload) {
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
  return [
    segment.flightNumber || "",
    airportCode(segment.departureAirport),
    airportCode(segment.arrivalAirport),
    segment.departureDate || "",
    segment.departureTime || ""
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
  const countryLabel = airport.countryName
    ? [countryFlagEmoji(airport.countryCode), airport.countryName].filter(Boolean).join(" ")
    : "";
  const values = [airport.name, countryLabel].filter(Boolean);
  if (!values.length) {
    return "";
  }
  return `
    <div class="small text-secondary mt-2">
      ${escapeHtml(values.join(" · "))}
    </div>
  `;
}

function airlineMetaLine(airline) {
  if (!airline?.name) {
    return "";
  }
  return `
    <div class="small text-secondary mt-1">
      ${escapeHtml(airline.name)}
    </div>
  `;
}

function renderItinerary(payload, elements) {
  const { summary, emptyState, container } = elements;
  const segments = normalizeSegments(payload).sort((left, right) =>
    segmentSortKey(left).localeCompare(segmentSortKey(right))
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
  const pnr = payload?.extraction?.pnr;
  const summaryCards = [
    {
      label: "Passenger",
      value: passenger || "-",
      icon: "bi-person-fill"
    },
    {
      label: "PNR",
      value: pnr || "-",
      icon: "bi-ticket-perforated-fill"
    }
  ];

  summary.innerHTML = summaryCards.map((item) => `
    <div class="col-12 col-md-6">
      <div class="card border h-100">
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
  container.innerHTML = segments.map((segment, index) => {
    const enrichment = enrichmentsBySegmentKey.get(segmentSortKey(segment));
    return `
      <article class="card border">
        <div class="card-body">
          <div class="d-flex flex-column flex-lg-row justify-content-between gap-3">
            <div>
              <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                <i class="bi bi-signpost-2 text-primary"></i>
                <span>Seg ${index + 1}</span>
              </div>
              <div class="text-secondary d-flex align-items-center gap-2">
                <i class="bi bi-airplane"></i>
                <span>${escapeHtml(segment.flightNumber || "Unknown")}</span>
              </div>
              ${airlineMetaLine(enrichment?.airline)}
            </div>
            <div class="row row-cols-1 row-cols-sm-2 g-3 flex-grow-1">
              <div class="col">
                <div class="border rounded p-3 h-100">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-arrow-up-right-circle-fill text-primary"></i>
                    <span>Departure airport</span>
                  </div>
                  <div class="fs-4 fw-semibold">${escapeHtml(segment.departureAirport || "-")}</div>
                  ${airportMetaLine(enrichment?.departureAirport)}
                </div>
              </div>
              <div class="col">
                <div class="border rounded p-3 h-100">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-arrow-down-right-circle-fill text-primary"></i>
                    <span>Arrival airport</span>
                  </div>
                  <div class="fs-4 fw-semibold">${escapeHtml(segment.arrivalAirport || "-")}</div>
                  ${airportMetaLine(enrichment?.arrivalAirport)}
                </div>
              </div>
              <div class="col">
                <div class="border rounded p-3 h-100">
                  <div class="text-secondary small text-uppercase mb-2 d-flex align-items-center gap-2">
                    <i class="bi bi-calendar-date-fill text-primary"></i>
                    <span>Departure date</span>
                  </div>
                  <div class="fs-5 fw-semibold">${escapeHtml(segment.departureDate || "-")}</div>
                </div>
              </div>
              <div class="col">
                <div class="border rounded p-3 h-100">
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
  }).join("");
}
