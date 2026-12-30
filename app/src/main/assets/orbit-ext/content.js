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

  function extractArticleText() {
    const root = document.querySelector("article") || document.querySelector("main") || document.body;
    if (!root) return "";
    const blocks = [];
    root.querySelectorAll("h1, h2, h3, p, li, blockquote").forEach((el) => {
      const t = (el.innerText || "").trim();
      if (t.length > 20) blocks.push(t);
    });
    return blocks.join("\n\n").slice(0, 60000);
  }

  browser.runtime.onMessage.addListener((msg) => {
    if (msg && msg.type === "extractReader") {
      browser.runtime.sendMessage({
        type: "readerExtracted",
        title: document.title || "",
        url: location.href,
        content: extractArticleText()
      });
    }
  });

  function safeHttpUrl(value) {
    if (!value || typeof value !== "string") return "";
    try {
      const parsed = new URL(value);
      return (parsed.protocol === "http:" || parsed.protocol === "https:") && parsed.hostname
        ? parsed.href
        : "";
    } catch (_) {
      return "";
    }
  }

  document.addEventListener("contextmenu", (ev) => {
    if (!ev.isTrusted) return;
    const target = ev.target;
    if (!target || !target.closest) return;
    const anchor = target.closest("a[href]");
    const img = target.closest("img[src]");
    const linkUrl = safeHttpUrl(anchor ? anchor.href : "");
    const imageUrl = safeHttpUrl(img ? img.src : "");
    if (linkUrl || imageUrl) {
      const rawTitle = (anchor && anchor.textContent ? anchor.textContent.trim() : "") || (img ? img.alt : "");
      browser.runtime.sendMessage({
        type: "contextHit",
        linkUrl,
        imageUrl,
        title: String(rawTitle || "").slice(0, 300)
      });
    }
  }, true);

  scanMedia();
  const observer = new MutationObserver(() => scanMedia());
  if (document.documentElement) {
    observer.observe(document.documentElement, { childList: true, subtree: true });
  }
})();
