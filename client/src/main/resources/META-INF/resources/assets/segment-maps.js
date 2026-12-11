(() => {
// Minimal Leaflet integration for per-segment route previews.
// Docs:
// https://leafletjs.com/examples/quick-start/

const LEAFLET_PRIMARY_COLOR = "#0d6efd";
const LEAFLET_SECONDARY_COLOR = "#6c757d";
const TRAIN_NETWORK_COLOR = "#495057";
const CARTO_TILE_LAYER_URL = "https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png?key={apiKey}";
const CARTO_TILE_LAYER_OPTIONS = {
  subdomains: "abc",
  attribution:
    '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors ' +
    '&copy; <a href="https://carto.com/attributions">CARTO</a>'
};
const RECOMMENDATION_TILE_LAYER_URL = "https://tile.openstreetmap.org/{z}/{x}/{y}.png";
const RECOMMENDATION_TILE_LAYER_OPTIONS = {
  maxZoom: 19,
  attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
};
const RECOMMENDATION_INTEREST_STYLE = {
  CULTURE_HISTORIC: { color: "#0d6efd", iconClass: "bi-bank" },
  NATURE: { color: "#146c43", iconClass: "bi-tree-fill" },
  SHOPPING: { color: "#997404", iconClass: "bi-bag-fill" },
  NIGHTLIFE: { color: "#6f42c1", iconClass: "bi-moon-stars-fill" },
  RELIGIOUS: { color: "#7a4b1f", iconClass: "bi-building" }
};
let canadaTrainNetworkPromise = null;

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

function stationCoordinate(station) {
  if (!station || station.latitude == null || station.longitude == null) {
    return null;
  }
  return [station.latitude, station.longitude];
}

function fitMapToSegment(map, departureCoordinate, arrivalCoordinate, container) {
  const leftOverlayWidth = overlayPaddingLeft(container);
  map.fitBounds([departureCoordinate, arrivalCoordinate], {
    paddingTopLeft: [leftOverlayWidth, 24],
    paddingBottomRight: [24, 24],
    maxZoom: 6
  });
}

function fitMapToBounds(map, bounds, container, maxZoom = 6) {
  const leftOverlayWidth = overlayPaddingLeft(container);
  map.fitBounds(bounds, {
    paddingTopLeft: [leftOverlayWidth, 24],
    paddingBottomRight: [24, 24],
    maxZoom
  });
}

function fitMapToSegmentWidth(map, departureCoordinate, arrivalCoordinate, container) {
  fitMapToBounds(map, L.latLngBounds([departureCoordinate, arrivalCoordinate]), container, 9);
}

function overlayPaddingLeft(container) {
  const overlay = container.closest(".segment-map-card")?.querySelector(".segment-overlay");
  return overlay ? overlay.getBoundingClientRect().width + 32 : 48;
}

function isCanadaTrainSegment(segment) {
  return segment.originStation?.countryCode === "CA"
    && segment.destinationStation?.countryCode === "CA";
}

async function loadCanadaTrainNetwork() {
  if (!canadaTrainNetworkPromise) {
    canadaTrainNetworkPromise = fetch("/api/train-networks/ca/shapes")
      .then((response) => {
        if (!response.ok) {
          throw new Error(`Train network request failed with status ${response.status}`);
        }
        return response.json();
      });
  }
  return canadaTrainNetworkPromise;
}

function shapeCoordinates(shape) {
  return (shape?.points || [])
    .filter((point) => point?.latitude != null && point?.longitude != null)
    .map((point) => [point.latitude, point.longitude]);
}

function trainNetworkBounds(shapes) {
  const bounds = L.latLngBounds([]);
  (shapes || []).forEach((shape) => {
    const coordinates = shapeCoordinates(shape);
    if (coordinates.length < 2) {
      return;
    }
    coordinates.forEach((coordinate) => bounds.extend(coordinate));
  });
  return bounds.isValid() ? bounds : null;
}

function drawTrainNetwork(map, shapes) {
  const layerGroup = L.layerGroup().addTo(map);
  (shapes || []).forEach((shape) => {
    const coordinates = shapeCoordinates(shape);
    if (coordinates.length < 2) {
      return;
    }
    L.polyline(coordinates, {
      color: TRAIN_NETWORK_COLOR,
      weight: 2,
      opacity: 0.38,
      interactive: false
    }).addTo(layerGroup);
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

function stationPinIcon(color) {
  return L.divIcon({
    className: "",
    html: `
      <div class="airport-pin" style="background:${color}">
        <i class="bi bi-train-front-fill"></i>
      </div>
    `,
    iconSize: [28, 28],
    iconAnchor: [14, 14]
  });
}

function recommendationPinIcon(color, iconClass = "bi-geo-alt-fill") {
  return L.divIcon({
    className: "",
    html: `
      <div class="airport-pin recommendation-pin" style="background:${color}">
        <i class="bi ${iconClass}"></i>
      </div>
    `,
    iconSize: [32, 32],
    iconAnchor: [16, 16]
  });
}

function recommendationVisualStyle(preview) {
  const preferredCategory = preview?.preferredCategory;
  if (!preferredCategory || !RECOMMENDATION_INTEREST_STYLE[preferredCategory]) {
    return {
      color: LEAFLET_PRIMARY_COLOR,
      iconClass: "bi-geo-alt-fill"
    };
  }
  return RECOMMENDATION_INTEREST_STYLE[preferredCategory];
}

function centerMapOnPointWithOverlay(map, coordinate, container, zoom = 14) {
  map.setView(coordinate, zoom, {
    animate: false
  });

  const leftPadding = overlayPaddingLeft(container);
  const rightPadding = 24;
  const horizontalOffset = (leftPadding - rightPadding) / 2;
  if (horizontalOffset <= 0) {
    return;
  }

  const shiftedCenter = map.unproject(
    map.project(coordinate, zoom).subtract([horizontalOffset, 0]),
    zoom
  );
  map.setView(shiftedCenter, zoom, {
    animate: false
  });
}

async function renderSegmentMap(segment) {
  const container = document.getElementById(segment.elementId);
  if (!container) {
    return;
  }

  const isTrainSegment = segment.originStation && segment.destinationStation;
  const departureCoordinate = isTrainSegment
    ? stationCoordinate(segment.originStation)
    : segmentCoordinate(segment.departureAirport);
  const arrivalCoordinate = isTrainSegment
    ? stationCoordinate(segment.destinationStation)
    : segmentCoordinate(segment.arrivalAirport);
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
  const cartoApiKey = document.getElementById("trip-page").dataset.cartoApiKey;
  const tileLayer = cartoApiKey
    ? L.tileLayer(CARTO_TILE_LAYER_URL, { ...CARTO_TILE_LAYER_OPTIONS, maxZoom: 17, apiKey: encodeURIComponent(cartoApiKey) })
    : L.tileLayer(RECOMMENDATION_TILE_LAYER_URL, { ...RECOMMENDATION_TILE_LAYER_OPTIONS, maxZoom: 17 });
  tileLayer.addTo(map);
  L.control.zoom({ position: "topright" }).addTo(map);

  let networkShapes = null;
  let networkBounds = null;
  if (isTrainSegment && isCanadaTrainSegment(segment)) {
    try {
      networkShapes = await loadCanadaTrainNetwork();
      networkBounds = trainNetworkBounds(networkShapes);
    } catch (error) {
      console.warn("Failed to load Canada train network shapes", error);
    }
  }

  const departureMarker = L.marker(departureCoordinate, {
    icon: isTrainSegment ? stationPinIcon(LEAFLET_PRIMARY_COLOR) : airportPinIcon(LEAFLET_PRIMARY_COLOR)
  })
    .bindTooltip(isTrainSegment
      ? `${segment.originStation.name || "Origin station"}`
      : `${segment.departureAirport.code} · ${segment.departureAirport.name || ""}`.trim())
    .addTo(map);
  airportLabel(departureMarker, isTrainSegment ? segment.originStation.name : segment.departureAirport.code, "right");

  const arrivalMarker = L.marker(arrivalCoordinate, {
    icon: isTrainSegment ? stationPinIcon(LEAFLET_SECONDARY_COLOR) : airportPinIcon(LEAFLET_SECONDARY_COLOR)
  })
    .bindTooltip(isTrainSegment
      ? `${segment.destinationStation.name || "Destination station"}`
      : `${segment.arrivalAirport.code} · ${segment.arrivalAirport.name || ""}`.trim())
    .addTo(map);
  airportLabel(arrivalMarker, isTrainSegment ? segment.destinationStation.name : segment.arrivalAirport.code, "top");

  if (networkBounds) {
    fitMapToSegmentWidth(map, departureCoordinate, arrivalCoordinate, container);
    drawTrainNetwork(map, networkShapes);
    return;
  }

  L.polyline([departureCoordinate, arrivalCoordinate], {
    color: LEAFLET_PRIMARY_COLOR,
    weight: 3,
    opacity: 0.85
  }).addTo(map);

  fitMapToSegment(map, departureCoordinate, arrivalCoordinate, container);
}

function placeCoordinate(place) {
  if (!place || place.latitude == null || place.longitude == null) {
    return null;
  }
  return [place.latitude, place.longitude];
}

function renderRecommendationLeafletMap(preview) {
  const container = document.getElementById(preview.elementId);
  if (!container) {
    return;
  }

  const coordinate = placeCoordinate(preview.place);
  const fallbackPoint = preview.fallbackPoint || preview.fallbackAirport;
  const fallbackCoordinate = segmentCoordinate(fallbackPoint);
  const mapCoordinate = coordinate || fallbackCoordinate;
  if (!mapCoordinate) {
    renderMapFallback(preview.elementId, "Map unavailable for this place.");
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
  L.tileLayer(RECOMMENDATION_TILE_LAYER_URL, RECOMMENDATION_TILE_LAYER_OPTIONS).addTo(map);
  L.control.zoom({ position: "topright" }).addTo(map);

  if (coordinate) {
    const visualStyle = recommendationVisualStyle(preview);
    L.marker(coordinate, {
      icon: recommendationPinIcon(visualStyle.color, visualStyle.iconClass)
    })
      .bindTooltip(
        [preview.place.name, preview.city, preview.country].filter(Boolean).join(" · "),
        { direction: "top" }
      )
      .addTo(map);

    L.circleMarker(coordinate, {
      radius: 22,
      color: visualStyle.color,
      weight: 2,
      opacity: 0.55,
      fillColor: visualStyle.color,
      fillOpacity: 0.08
    }).addTo(map);

    centerMapOnPointWithOverlay(map, coordinate, container, 16);
    return;
  }

  const isTrainFallback = fallbackPoint?.icon === "train";
  const fallbackMarker = L.marker(fallbackCoordinate, {
    icon: isTrainFallback ? stationPinIcon(LEAFLET_SECONDARY_COLOR) : airportPinIcon(LEAFLET_SECONDARY_COLOR)
  })
    .bindTooltip(
      [
        fallbackPoint?.tooltip || fallbackPoint?.code || fallbackPoint?.name,
        "fallback"
      ].filter(Boolean).join(" · "),
      { direction: "top" }
    )
    .addTo(map);
  airportLabel(fallbackMarker, fallbackPoint?.label || fallbackPoint?.code || fallbackPoint?.name, "top");

  L.circleMarker(fallbackCoordinate, {
    radius: 18,
    color: LEAFLET_SECONDARY_COLOR,
    weight: 2,
    opacity: 0.45,
    fillColor: LEAFLET_SECONDARY_COLOR,
    fillOpacity: 0.08
  }).addTo(map);

  centerMapOnPointWithOverlay(map, fallbackCoordinate, container, 11);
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
    segments.forEach((segment) => {
      renderSegmentMap(segment).catch((error) => {
        console.error("Failed to render segment map", error);
        renderMapFallback(segment.elementId, "Map unavailable for this segment.");
      });
    });
  },
  renderRecommendationPlace(preview) {
    if (!preview) {
      return;
    }
    if (!window.L) {
      renderMapFallback(preview.elementId, "Leaflet failed to load.");
      return;
    }
    renderRecommendationLeafletMap(preview);
  }
};
})();
