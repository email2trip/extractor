const registerForm = document.getElementById("register-form");
const registerAlert = document.getElementById("register-alert");
const registerButton = document.getElementById("register-button");
const registerSpinner = document.getElementById("register-spinner");
const registerButtonLabel = document.getElementById("register-button-label");
const registerEmailInput = document.getElementById("register-email");
const registerPasswordInput = document.getElementById("register-password");

const REGISTER_ENDPOINT = "/api/auth/register";

const { csrfState, ensureCsrfToken, parsePayload } = window.httpUi;

function setRegisterLoading(isLoading) {
  registerButton.disabled = isLoading;
  registerSpinner.classList.toggle("d-none", !isLoading);
  registerButtonLabel.textContent = isLoading ? "Registering..." : "Register";
}

function setRegisterAlert(message) {
  if (!message) {
    registerAlert.textContent = "";
    registerAlert.classList.add("d-none");
    return;
  }
  registerAlert.textContent = message;
  registerAlert.classList.remove("d-none");
}

registerForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  setRegisterAlert("");
  setRegisterLoading(true);

  try {
    const csrfToken = ensureCsrfToken();
    const response = await fetch(REGISTER_ENDPOINT, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        [csrfState.headerName]: csrfToken
      },
      body: JSON.stringify({
        email: registerEmailInput.value,
        password: registerPasswordInput.value
      })
    });

    if (response.status === 201) {
      window.location.assign("/login?registered");
      return;
    }

    const payload = await parsePayload(response);
    throw new Error(payload.detail || payload.message || "Registration failed.");
  } catch (error) {
    setRegisterAlert(error.message || "Registration failed.");
  } finally {
    setRegisterLoading(false);
  }
});
