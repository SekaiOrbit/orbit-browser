(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.sendMessage) {
    return;
  }

  const host = (location && location.hostname || "").toLowerCase();
  if (!host) return;

  browser.runtime
    .sendMessage({ type: "orbitGetCosmeticCss", url: location.href })
    .then((res) => {
      if (!res || !res.css || typeof res.css !== "string") return;
      if (document.getElementById("orbit-adblock-cosmetic")) return;
      const style = document.createElement("style");
      style.id = "orbit-adblock-cosmetic";
      style.textContent = res.css;
      (document.head || document.documentElement).appendChild(style);
    })
    .catch(() => {});
})();
