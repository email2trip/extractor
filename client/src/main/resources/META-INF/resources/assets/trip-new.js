const fileForm = document.getElementById("file-form");
const statusBox = document.getElementById("status");
const fileInput = document.getElementById("mail-file");
const createTripButton = document.getElementById("create-trip-button");
const createTripSpinner = document.getElementById("create-trip-spinner");
const createTripLabel = document.getElementById("create-trip-label");

const { csrfState, ensureCsrfToken, handleResponse } = window.httpUi;

function setStatus(message, variant = "secondary") {
  statusBox.className = `alert alert-${variant} mb-0`;
  statusBox.textContent = message;
}

function setLoading(isLoading) {
  createTripButton.disabled = isLoading;
  createTripSpinner.classList.toggle("d-none", !isLoading);
  createTripLabel.textContent = isLoading ? "Creating..." : "Create Trip";
}

fileForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  if (!fileInput.files.length) {
    setStatus("Select an .eml file before creating the trip.", "warning");
    return;
  }

  const formData = new FormData();
  formData.append("file", fileInput.files[0]);

  setLoading(true);
  setStatus("Processing email and creating trip...", "secondary");

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch("/api/trips", {
      method: "POST",
      headers: {
        [csrfState.headerName]: csrfToken
      },
      body: formData
    });
    const payload = await handleResponse(response, "Trip creation failed.");
    setStatus("Trip created. Redirecting...", "success");
    window.location.assign(payload.redirectUrl);
  } catch (error) {
    setStatus(error.message || "Trip creation failed.", "danger");
    setLoading(false);
  }
});

try {
  ensureCsrfToken();
} catch (error) {
  setStatus(error.message || "Security token unavailable.", "danger");
}
