(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.connectNative) {
    return;
  }

  let blockImages = false;
  let adblockEnabled = false;
  let port = null;

  function connect() {
    try {
      port = browser.runtime.connectNative("orbitSaver");
      port.onMessage.addListener((msg) => {
        if (msg && typeof msg.disableImages === "boolean") {
          blockImages = msg.disableImages;
        }
        if (msg && typeof msg.adblockEnabled === "boolean") {
          adblockEnabled = msg.adblockEnabled;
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
    browser.webRequest.onBeforeRequest.addListener(
      (details) => {
        if (blockImages && details.type === "image") {
          return { cancel: true };
        }
        if (!adblockEnabled || !details || !details.url) {
          return {};
        }
        if (details.type === "main_frame") {
          return {};
        }
        if (!details.url.startsWith("http://") && !details.url.startsWith("https://")) {
          return {};
        }
        return browser.runtime
          .sendNativeMessage("orbitAdblock", {
            url: details.url,
            sourceUrl: details.documentUrl || details.originUrl || "",
            type: details.type || "other",
          })
          .then((res) => (res && res.block ? { cancel: true } : {}))
          .catch(() => ({}));
      },
      { urls: ["<all_urls>"] },
      ["blocking"]
    );
  }

  connect();
})();
