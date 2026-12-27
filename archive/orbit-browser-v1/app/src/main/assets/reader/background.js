(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.connectNative) {
    return;
  }

  let blockImages = false;
  let port = null;
  const seenMediaUrls = new Set();

  const STREAM_EXTS = [".m3u8", ".mpd"];
  const SUBTITLE_EXTS = [".vtt", ".srt", ".ass"];
  const VIDEO_EXTS = [".mp4", ".webm", ".mkv", ".m4v", ".mov"];
  const AUDIO_EXTS = [".mp3", ".m4a", ".aac", ".ogg", ".opus", ".flac"];

  function stripQueryAndHash(url) {
    return url.split("?")[0].split("#")[0].trim().toLowerCase();
  }

  function hasAnyExtension(cleanUrl, exts) {
    return exts.some((ext) => cleanUrl.endsWith(ext));
  }

  function isCapturableMedia(url, mimeType) {
    if (!url || typeof url !== "string") return false;
    if (url.startsWith("blob:") || url.startsWith("data:")) return false;

    const cleanUrl = stripQueryAndHash(url);
    const mime = (mimeType || "").split(";")[0].trim().toLowerCase();

    if (
      hasAnyExtension(cleanUrl, STREAM_EXTS) ||
      mime.includes("mpegurl") ||
      mime.includes("dash+xml")
    ) {
      return true;
    }
    if (hasAnyExtension(cleanUrl, SUBTITLE_EXTS) || mime === "text/vtt") {
      return true;
    }
    if (hasAnyExtension(cleanUrl, VIDEO_EXTS) || mime.startsWith("video/")) {
      return true;
    }
    if (hasAnyExtension(cleanUrl, AUDIO_EXTS) || mime.startsWith("audio/")) {
      return true;
    }
    return false;
  }

  function postCapturedMedia(url, pageUrl, mimeType) {
    if (!port || !url) return;
    if (seenMediaUrls.has(url)) return;
    if (seenMediaUrls.size > 500) {
      seenMediaUrls.clear();
    }
    seenMediaUrls.add(url);
    try {
      port.postMessage({
        action: "mediaCaptured",
        url,
        pageUrl: pageUrl || "",
        mimeType: mimeType || "",
      });
    } catch (_) {
      // Port may have disconnected
    }
  }

  function connect() {
    try {
      port = browser.runtime.connectNative("orbitSaver");
      port.onMessage.addListener((msg) => {
        if (msg && typeof msg.disableImages === "boolean") {
          blockImages = msg.disableImages;
        }
      });
      port.onDisconnect.addListener(() => {
        port = null;
      });
    } catch (_) {
      port = null;
    }
  }

  if (browser.webRequest && browser.webRequest.onBeforeRequest) {
    // Blocking listener dedicated to Data Saver image blocking.
    browser.webRequest.onBeforeRequest.addListener(
      (details) => {
        if (blockImages && details.type === "image") {
          return { cancel: true };
        }
        return {};
      },
      { urls: ["<all_urls>"] },
      ["blocking"]
    );

    // Non-blocking passive observer for media/stream/subtitle URLs.
    browser.webRequest.onBeforeRequest.addListener(
      (details) => {
        if (details && details.url && isCapturableMedia(details.url, "")) {
          const pageUrl = details.documentUrl || details.originUrl || "";
          postCapturedMedia(details.url, pageUrl, "");
        }
      },
      { urls: ["<all_urls>"] }
    );
  }

  if (browser.webRequest && browser.webRequest.onResponseStarted) {
    try {
      browser.webRequest.onResponseStarted.addListener(
        (details) => {
          if (!details || !details.url) return;
          let mimeType = "";
          if (Array.isArray(details.responseHeaders)) {
            for (const h of details.responseHeaders) {
              if (h && h.name && h.name.toLowerCase() === "content-type" && h.value) {
                mimeType = h.value.split(";")[0].trim();
                break;
              }
            }
          }
          if (isCapturableMedia(details.url, mimeType)) {
            const pageUrl = details.documentUrl || details.originUrl || "";
            postCapturedMedia(details.url, pageUrl, mimeType);
          }
        },
        { urls: ["<all_urls>"] },
        ["responseHeaders"]
      );
    } catch (_) {
      // Ignore if responseHeaders extraInfoSpec is unavailable
    }
  }

  if (browser.runtime.onMessage) {
    browser.runtime.onMessage.addListener((msg) => {
      if (msg && msg.type === "orbitMediaDom" && msg.url) {
        if (isCapturableMedia(msg.url, msg.mimeType || "")) {
          postCapturedMedia(msg.url, msg.pageUrl || "", msg.mimeType || "");
        }
      }
    });
  }

  connect();
})();
