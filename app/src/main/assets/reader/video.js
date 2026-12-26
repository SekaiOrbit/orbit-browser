(() => {
  let lastTapTime = 0;
  let holdTimer = null;
  let activeSpeedVideo = null;

  function findTargetVideo(target) {
    if (!target) return null;
    if (target.tagName === "VIDEO") return target;
    return target.closest ? target.closest("video") : null;
  }

  document.addEventListener(
    "touchend",
    (e) => {
      if (holdTimer) {
        clearTimeout(holdTimer);
        holdTimer = null;
      }
      if (activeSpeedVideo) {
        activeSpeedVideo.playbackRate = 1.0;
        activeSpeedVideo = null;
      }
      const video = findTargetVideo(e.target);
      if (!video || !document.fullscreenElement) return;
      const now = Date.now();
      if (now - lastTapTime < 280 && e.changedTouches && e.changedTouches.length > 0) {
        const rect = video.getBoundingClientRect();
        const x = e.changedTouches[0].clientX - rect.left;
        if (x < rect.width * 0.35) {
          video.currentTime = Math.max(0, video.currentTime - 10);
        } else if (x > rect.width * 0.65) {
          video.currentTime = Math.min(video.duration || video.currentTime + 10, video.currentTime + 10);
        }
        lastTapTime = 0;
      } else {
        lastTapTime = now;
      }
    },
    { passive: true }
  );

  document.addEventListener(
    "touchstart",
    (e) => {
      const video = findTargetVideo(e.target);
      if (!video || !document.fullscreenElement) return;
      holdTimer = setTimeout(() => {
        activeSpeedVideo = video;
        video.playbackRate = 2.0;
      }, 450);
    },
    { passive: true }
  );

  const reportedSrcs = new Set();

  function scanMediaElements() {
    if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.sendMessage) {
      return;
    }
    const elements = document.querySelectorAll("video, audio, source, track");
    for (const el of elements) {
      const src = el.currentSrc || el.src || "";
      if (!src || src.startsWith("blob:") || src.startsWith("data:") || reportedSrcs.has(src)) {
        continue;
      }
      reportedSrcs.add(src);
      const mimeType = el.type || el.getAttribute("type") || "";
      try {
        browser.runtime.sendMessage({
          type: "orbitMediaDom",
          url: src,
          mimeType,
          pageUrl: location.href,
        });
      } catch (_) {
        // Ignore messaging errors if background is unavailable
      }
    }
  }

  document.addEventListener("loadedmetadata", scanMediaElements, true);
  scanMediaElements();
  setInterval(scanMediaElements, 3000);
})();
