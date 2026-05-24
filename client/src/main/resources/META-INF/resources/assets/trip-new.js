const { csrfState, ensureCsrfToken, handleResponse } = window.httpUi;

function setStatus(statusBox, message, variant = "secondary") {
  statusBox.className = `alert alert-${variant} mb-0`;
  statusBox.textContent = message;
}

function setLoading(form, isLoading) {
  const createTripButton = form.querySelector(".create-trip-button");
  const createTripSpinner = form.querySelector(".create-trip-spinner");
  const createTripLabel = form.querySelector(".create-trip-label");
  createTripButton.disabled = isLoading;
  createTripSpinner.classList.toggle("d-none", !isLoading);
  createTripLabel.textContent = isLoading ? "Creating..." : "Create Trip";
}

function bindTripUploadForm(form) {
  const statusBox = form.querySelector(".upload-status");
  const fileInput = form.querySelector("input[type='file']");
  const tripType = form.dataset.tripType || "flight";

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    if (!fileInput.files.length) {
      setStatus(statusBox, "Select an .eml file before creating the trip.", "warning");
      return;
    }

    const formData = new FormData();
    formData.append("file", fileInput.files[0]);
    formData.append("type", tripType);

    setLoading(form, true);
    setStatus(statusBox, "Processing email and creating trip...", "secondary");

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
      setStatus(statusBox, "Trip created. Redirecting...", "success");
      window.location.assign(payload.redirectUrl);
    } catch (error) {
      setStatus(statusBox, error.message || "Trip creation failed.", "danger");
      setLoading(form, false);
    }
  });
}

document.querySelectorAll(".trip-upload-form").forEach(bindTripUploadForm);

try {
  ensureCsrfToken();
} catch (error) {
  document.querySelectorAll(".upload-status").forEach((statusBox) => {
    setStatus(statusBox, error.message || "Security token unavailable.", "danger");
  });
}
