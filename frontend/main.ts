const menuButton = document.querySelector<HTMLButtonElement>("#menu-toggle");
const sidebar = document.querySelector<HTMLElement>("#sidebar");

menuButton?.addEventListener("click", () => {
  const isOpen = sidebar?.classList.toggle("sidebar-open") ?? false;
  menuButton.setAttribute("aria-expanded", String(isOpen));
});

document.querySelectorAll<HTMLFormElement>("form[data-confirm]").forEach((form) => {
  form.addEventListener("submit", (event) => {
    const message = form.dataset.confirm ?? "Are you sure?";
    if (!window.confirm(message)) {
      event.preventDefault();
    }
  });
});

const dashboard = document.querySelector<HTMLElement>("[data-dashboard-refresh]");
if (dashboard) {
  const stats = Array.from(dashboard.querySelectorAll<HTMLElement>("[data-stat]"));
  const missingNote = dashboard.querySelector<HTMLElement>("[data-missing-note]");
  let refreshing = false;
  const refreshCounts = async (): Promise<void> => {
    if (document.hidden || refreshing) return;
    refreshing = true;
    try {
      const response = await fetch("/dashboard/summary", {
        headers: { Accept: "application/json" },
        credentials: "same-origin",
      });
      if (!response.ok) return;
      const counts: Record<string, number> = (await response.json()) as Record<string, number>;
      if (missingNote && typeof counts.missing === "number") {
        missingNote.hidden = counts.missing === 0;
      }
      for (const element of stats) {
        const name = element.dataset.stat;
        if (name && typeof counts[name] === "number") {
          element.textContent = String(counts[name]);
        }
      }
    } catch {
      // Keep the latest visible values when the server is unavailable.
    } finally {
      refreshing = false;
    }
  };
  window.setInterval(() => {
    void refreshCounts();
  }, 5000);
}
