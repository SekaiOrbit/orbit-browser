(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.sendMessage) {
    return;
  }

  let enabled = false;
  let styleEl = null;
  let observer = null;

  const AD_CSS = `
    ytm-promoted-sparkles-web-renderer,
    ytm-promoted-sparkles-text-search-renderer,
    ytm-companion-slot-renderer,
    ytm-statement-banner-renderer,
    ytd-ad-slot-renderer,
    ytd-promoted-sparkles-web-renderer,
    ytd-display-ad-renderer,
    ytd-companion-slot-renderer,
    ytd-in-feed-ad-layout-renderer,
    .ytp-ad-module,
    .ytp-ad-overlay-container,
    .ytp-ad-image-overlay,
    .ytp-ad-text-overlay,
    .ad-showing .video-ads {
      display: none !important;
    }
  `;

  function applyCosmeticCss() {
    if (!enabled || styleEl) return;
    styleEl = document.createElement("style");
    styleEl.id = "orbit-yt-adblock-css";
    styleEl.textContent = AD_CSS;
    (document.head || document.documentElement).appendChild(styleEl);
  }

  function skipActiveAd() {
    if (!enabled) return;
    const player = document.querySelector("#movie_player, .html5-video-player");
    const isAdShowing = player && (
      player.classList.contains("ad-showing") ||
      player.classList.contains("ad-interrupting")
    );
    if (!isAdShowing) return;

    const video = document.querySelector("video.html5-main-video, #movie_player video, video");
    if (video && Number.isFinite(video.duration) && video.duration > 0) {
      video.muted = true;
      if (video.currentTime < video.duration - 0.1) {
        video.currentTime = video.duration;
      }
    }

    const skipSelectors = [
      ".ytp-ad-skip-button",
      ".ytp-ad-skip-button-modern",
      ".ytp-skip-ad-button",
      "button.ytp-ad-skip-button-container",
    ];
    for (const sel of skipSelectors) {
      const btn = document.querySelector(sel);
      if (btn && typeof btn.click === "function") {
        btn.click();
      }
    }
  }

  function startObserver() {
    if (observer || !document.documentElement) return;
    observer = new MutationObserver(() => {
      if (enabled) {
        applyCosmeticCss();
        skipActiveAd();
      }
    });
    observer.observe(document.documentElement, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ["class"],
    });
    setInterval(skipActiveAd, 400);
  }

  browser.runtime
    .sendMessage({ type: "orbitGetAdblockState" })
    .then((res) => {
      if (res && res.adblockEnabled && res.cosmeticEnabled !== false) {
        enabled = true;
        applyCosmeticCss();
        startObserver();
        skipActiveAd();
      }
    })
    .catch(() => {});
})();
