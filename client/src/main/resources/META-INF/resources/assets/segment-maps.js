// Minimal Leaflet integration for per-segment route previews.
// Docs:
// https://leafletjs.com/examples/quick-start/

const LEAFLET_PRIMARY_COLOR = "#0d6efd";
const LEAFLET_SECONDARY_COLOR = "#6c757d";
const LEAFLET_TILE_LAYER_URL = "https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png";
const LEAFLET_TILE_LAYER_OPTIONS = {
  subdomains: "abc",
  maxZoom: 17,
  attribution:
    '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors ' +
    '&copy; <a href="https://carto.com/attributions">CARTO</a>'
};

function mapFallbackMarkup(message) {
  return `
    <div class="d-flex h-100 w-100 align-items-center justify-content-center bg-body-tertiary text-center text-secondary small p-3">
      ${message}
    </div>
  `;
}

function renderMapFallback(elementId, message) {
  const container = document.getElementById(elementId);
  if (!container) {
    return;
  }
  container.innerHTML = mapFallbackMarkup(message);
}

function segmentCoordinate(airport) {
  if (!airport || airport.latitude == null || airport.longitude == null) {
    return null;
  }
  return [airport.latitude, airport.longitude];
}

function fitMapToSegment(map, departureCoordinate, arrivalCoordinate, container) {
  const overlay = container.closest(".segment-map-card")?.querySelector(".segment-overlay");
  const leftOverlayWidth = overlay ? overlay.getBoundingClientRect().width + 32 : 48;
  map.fitBounds([departureCoordinate, arrivalCoordinate], {
    paddingTopLeft: [leftOverlayWidth, 24],
    paddingBottomRight: [24, 24],
    maxZoom: 6
  });
}

function airportLabel(marker, code, direction) {
  marker.bindTooltip(code || "", {
    permanent: true,
    direction,
    offset: direction === "right" ? [10, 0] : [-10, 0],
    className: "airport-code-label"
  });
}

function airportPinIcon(color) {
  return L.divIcon({
    className: "",
    html: `
      <div class="airport-pin" style="background:${color}">
        <i class="bi bi-airplane-fill"></i>
      </div>
    `,
    iconSize: [28, 28],
    iconAnchor: [14, 14]
  });
}

function renderSegmentMap(segment) {
  const container = document.getElementById(segment.elementId);
  if (!container) {
    return;
  }

  const departureCoordinate = segmentCoordinate(segment.departureAirport);
  const arrivalCoordinate = segmentCoordinate(segment.arrivalAirport);
  if (!departureCoordinate || !arrivalCoordinate) {
    renderMapFallback(segment.elementId, "Map unavailable for this segment.");
    return;
  }

  container.innerHTML = "";
  const map = L.map(container, {
    zoomControl: false,
    attributionControl: true,
    dragging: true,
    scrollWheelZoom: true,
    doubleClickZoom: true,
    boxZoom: true,
    keyboard: true,
    tapHold: true,
    touchZoom: true
  });
  L.tileLayer(LEAFLET_TILE_LAYER_URL, LEAFLET_TILE_LAYER_OPTIONS).addTo(map);
  L.control.zoom({ position: "topright" }).addTo(map);

  const departureMarker = L.marker(departureCoordinate, {
    icon: airportPinIcon(LEAFLET_PRIMARY_COLOR)
  })
    .bindTooltip(`${segment.departureAirport.code} · ${segment.departureAirport.name || ""}`.trim())
    .addTo(map);
  airportLabel(departureMarker, segment.departureAirport.code, "right");

  const arrivalMarker = L.marker(arrivalCoordinate, {
    icon: airportPinIcon(LEAFLET_SECONDARY_COLOR)
  })
    .bindTooltip(`${segment.arrivalAirport.code} · ${segment.arrivalAirport.name || ""}`.trim())
    .addTo(map);
  airportLabel(arrivalMarker, segment.arrivalAirport.code, "top");

  L.polyline([departureCoordinate, arrivalCoordinate], {
    color: LEAFLET_PRIMARY_COLOR,
    weight: 3,
    opacity: 0.85
  }).addTo(map);

  fitMapToSegment(map, departureCoordinate, arrivalCoordinate, container);
}

window.segmentMaps = {
  async render(segments) {
    if (!segments.length) {
      return;
    }
    if (!window.L) {
      segments.forEach((segment) => renderMapFallback(segment.elementId, "Leaflet failed to load."));
      return;
    }
    segments.forEach(renderSegmentMap);
  }
};
