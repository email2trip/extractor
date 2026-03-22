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
const EXTRACTION_ENDPOINT = "/api/extractions/eml";

function setStatus(message) {
  statusLabel.textContent = message;
}

function renderJson(payload) {
  resultBox.textContent = JSON.stringify(payload, null, 2);
}

function setLoading(isLoading) {
  extractButton.disabled = isLoading;
  extractSpinner.classList.toggle("d-none", !isLoading);
  extractButtonLabel.textContent = isLoading ? "Extracting..." : "Extract";
}

async function handleResponse(response) {
  const payload = await response.json();
  if (!response.ok) {
    throw new Error(payload.detail || payload.message || "Extraction failed.");
  }
  return payload;
}

fileForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (!fileInput.files.length) {
    renderJson({ error: "Select an .eml file before running extraction." });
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
    const response = await fetch(EXTRACTION_ENDPOINT, {
      method: "POST",
      body: formData
    });
    const payload = await handleResponse(response);
    renderJson(payload);
    renderItinerary(payload, {
      summary: itinerarySummary,
      emptyState: itineraryEmpty,
      container: itineraryContainer
    });
    setStatus("Extraction completed");
  } catch (error) {
    renderJson({ error: error.message });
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
