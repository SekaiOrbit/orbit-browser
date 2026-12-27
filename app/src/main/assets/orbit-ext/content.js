(() => {
  const seenMedia = new Set();

  function reportMedia(url, kind, title) {
    if (!url || !/^https?:/i.test(url) || seenMedia.has(url)) return;
    seenMedia.add(url);
    browser.runtime.sendMessage({
      type: "mediaDetected",
      url,
      kind,
      title: title || document.title || url
    });
  }

  function scanMedia() {
    document.querySelectorAll("video, audio").forEach((el) => {
      const kind = el.tagName.toLowerCase() === "audio" ? "AUDIO" : "VIDEO";
      if (el.currentSrc) reportMedia(el.currentSrc, kind, el.getAttribute("title") || document.title);
      if (el.src) reportMedia(el.src, kind, el.getAttribute("title") || document.title);
      el.querySelectorAll("source").forEach((s) => {
        if (s.src) reportMedia(s.src, kind, document.title);
      });
    });
  }

  document.addEventListener("contextmenu", (ev) => {
    const target = ev.target;
    if (!target || !target.closest) return;
    const anchor = target.closest("a[href]");
    const img = target.closest("img[src]");
    const linkUrl = anchor ? anchor.href : "";
    const imageUrl = img ? img.src : "";
    if (linkUrl || imageUrl) {
      browser.runtime.sendMessage({
        type: "contextHit",
        linkUrl,
        imageUrl,
        title: (anchor && anchor.textContent ? anchor.textContent.trim() : "") || (img ? img.alt : "")
      });
    }
  }, true);

  scanMedia();
  const observer = new MutationObserver(() => scanMedia());
  if (document.documentElement) {
    observer.observe(document.documentElement, { childList: true, subtree: true });
  }
})();
