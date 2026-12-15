"use strict";
const menuButton = document.querySelector("#menu-toggle");
const sidebar = document.querySelector("#sidebar");
menuButton?.addEventListener("click", () => {
    const isOpen = sidebar?.classList.toggle("sidebar-open") ?? false;
    menuButton.setAttribute("aria-expanded", String(isOpen));
});
document.querySelectorAll("form[data-confirm]").forEach((form) => {
    form.addEventListener("submit", (event) => {
        const message = form.dataset.confirm ?? "Are you sure?";
        if (!window.confirm(message)) {
            event.preventDefault();
        }
    });
});
const dashboard = document.querySelector("[data-dashboard-refresh]");
if (dashboard) {
    const stats = Array.from(dashboard.querySelectorAll("[data-stat]"));
    const missingNote = dashboard.querySelector("[data-missing-note]");
    let refreshing = false;
    const refreshCounts = async () => {
        if (document.hidden || refreshing)
            return;
        refreshing = true;
        try {
            const response = await fetch("/dashboard/summary", {
                headers: { Accept: "application/json" },
                credentials: "same-origin",
            });
            if (!response.ok)
                return;
            const counts = (await response.json());
            if (missingNote && typeof counts.missing === "number") {
                missingNote.hidden = counts.missing === 0;
            }
            for (const element of stats) {
                const name = element.dataset.stat;
                if (name && typeof counts[name] === "number") {
                    element.textContent = String(counts[name]);
                }
            }
        }
        catch {
            // Keep the latest visible values when the server is unavailable.
        }
        finally {
            refreshing = false;
        }
    };
    window.setInterval(() => {
        void refreshCounts();
    }, 5000);
}
