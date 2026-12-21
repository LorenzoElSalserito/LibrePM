document.getElementById("databaseSettingsBtn").addEventListener("click", () => window.splashApi.openDatabaseSettings());
document.getElementById("retryBtn").addEventListener("click", () => {
    const status = document.getElementById("status");
    status.textContent = "Nuovo tentativo…";
    status.className = "status";
    status.setAttribute("role", "status");
    status.setAttribute("aria-live", "polite");
    document.body.dataset.state = "loading";
    document.getElementById("loader").style.display = "";
    document.getElementById("retryBtn").style.display = "none";
    document.getElementById("bugBtn").style.display = "none";
    window.splashApi.retry();
});
document.getElementById("bugBtn").addEventListener("click", () => window.librepm.reportBug("startup"));
