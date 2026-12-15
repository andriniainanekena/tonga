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
  const refreshCounts = async (): Promise<void> => {
    if (document.hidden) return;
    try {
      const response = await fetch("/dashboard/summary", {
        headers: { Accept: "application/json" },
        credentials: "same-origin",
      });
      if (!response.ok) return;
      const counts: Record<string, number> = (await response.json()) as Record<string, number>;
      for (const [name, value] of Object.entries(counts)) {
        const element = dashboard.querySelector<HTMLElement>(`[data-stat="${name}"]`);
        if (element) element.textContent = String(value);
      }
    } catch {
      // Keep the latest visible values when the server is unavailable.
    }
  };
  window.setInterval(() => {
    void refreshCounts();
  }, 5000);
}
