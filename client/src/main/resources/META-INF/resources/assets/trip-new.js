const { csrfState, ensureCsrfToken, handleResponse } = window.httpUi;

function setStatus(statusBox, message, variant = "secondary") {
  statusBox.className = `alert alert-${variant} mb-0 mt-4 upload-status`;
  statusBox.textContent = message;
}

function setLoading(form, isLoading) {
  const createTripButton = form.querySelector(".create-trip-button");
  const createTripSpinner = form.querySelector(".create-trip-spinner");
  const createTripLabel = form.querySelector(".create-trip-label");
  createTripButton.disabled = isLoading;
  form.querySelectorAll(".trip-file-input").forEach((input) => {
    input.disabled = isLoading;
  });
  createTripSpinner.classList.toggle("d-none", !isLoading);
  createTripLabel.textContent = isLoading ? "Creating..." : "Create Trip";
}

function bindTripUploadForm(form) {
  const statusBox = form.querySelector(".upload-status");
  const selectedTripTypeInput = form.querySelector(".selected-trip-type");
  let selectedFileInput = null;

  function selectFile(fileInput, files) {
    if (!files?.length) {
      return;
    }
    const dataTransfer = new DataTransfer();
    dataTransfer.items.add(files[0]);
    fileInput.files = dataTransfer.files;
    fileInput.dispatchEvent(new Event("change", { bubbles: true }));
  }

  form.querySelectorAll(".trip-file-input").forEach((fileInput) => {
    const zone = form.querySelector(`label[for="${fileInput.id}"]`);

    fileInput.addEventListener("change", () => {
      if (!fileInput.files.length) {
        return;
      }

      selectedFileInput = fileInput;
      selectedTripTypeInput.value = fileInput.dataset.tripType || "flight";

      form.querySelectorAll(".trip-file-input").forEach((otherInput) => {
        if (otherInput === fileInput) {
          return;
        }
        otherInput.value = "";
        const otherZone = form.querySelector(`label[for="${otherInput.id}"]`);
        otherZone?.classList.remove("trip-upload-zone-selected");
        const otherFileName = otherZone?.querySelector(".trip-file-name");
        if (otherFileName) {
          otherFileName.textContent = "No file selected";
        }
      });

      const selectedZone = form.querySelector(`label[for="${fileInput.id}"]`);
      selectedZone?.classList.add("trip-upload-zone-selected");
      const selectedFileName = selectedZone?.querySelector(".trip-file-name");
      if (selectedFileName) {
        selectedFileName.textContent = fileInput.files[0].name;
      }

      setStatus(
        statusBox,
        `${selectedTripTypeInput.value === "train" ? "Train" : "Flight"} email selected.`,
        "secondary"
      );
    });

    zone?.addEventListener("dragover", (event) => {
      event.preventDefault();
      zone.classList.add("trip-upload-zone-dragover");
    });

    zone?.addEventListener("dragleave", () => {
      zone.classList.remove("trip-upload-zone-dragover");
    });

    zone?.addEventListener("drop", (event) => {
      event.preventDefault();
      zone.classList.remove("trip-upload-zone-dragover");
      selectFile(fileInput, event.dataTransfer?.files);
    });
  });

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    if (!selectedFileInput || !selectedFileInput.files.length) {
      setStatus(statusBox, "Select an .eml file before creating the trip.", "warning");
      return;
    }

    const formData = new FormData();
    formData.append("file", selectedFileInput.files[0]);
    formData.append("type", selectedTripTypeInput.value || "flight");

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
