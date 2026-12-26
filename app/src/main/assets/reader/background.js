(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.connectNative) {
    return;
  }

  let blockImages = false;
  let port = null;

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
  }

  connect();
})();
