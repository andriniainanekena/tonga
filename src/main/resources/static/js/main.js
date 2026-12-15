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
    const refreshCounts = async () => {
        if (document.hidden)
            return;
        try {
            const response = await fetch("/dashboard/summary", {
                headers: { Accept: "application/json" },
                credentials: "same-origin",
            });
            if (!response.ok)
                return;
            const counts = await response.json();
            for (const [name, value] of Object.entries(counts)) {
                const element = dashboard.querySelector(`[data-stat="${name}"]`);
                if (element)
                    element.textContent = String(value);
            }
        }
        catch {
            // Keep the latest visible values when the server is unavailable.
        }
    };
    window.setInterval(() => { void refreshCounts(); }, 5000);
}
