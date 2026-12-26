(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.connectNative) {
    return;
  }

  let blockImages = false;
  let adblockEnabled = false;
  let adblockAggressive = false;
  let cosmeticEnabled = true;
  let hasComplexRules = false;
  let blockedHostSet = new Set();
  let port = null;

  const SECOND_LEVEL_TLDS = new Set(["co", "com", "org", "net", "gov", "edu", "ac"]);
  const STANDARD_SKIP_TYPES = new Set(["media", "font", "stylesheet", "websocket"]);
  const NATIVE_CHECK_TYPES = new Set(["script", "xmlhttprequest", "sub_frame", "image", "ping", "beacon"]);
  const YT_AD_URL_PATTERN = /(\/pagead\/|\/api\/stats\/ads|\/get_midroll_info|\/ptracking|[?&]oad=|[?&]adformat=)/i;

  function extractHost(rawUrl) {
    if (!rawUrl) return "";
    try {
      const host = new URL(rawUrl).hostname.toLowerCase();
      return host.startsWith("www.") ? host.slice(4) : host;
    } catch (_) {
      return "";
    }
  }

  function baseDomain(host) {
    if (!host) return "";
    const parts = host.split(".").filter(Boolean);
    if (parts.length <= 2) return host;
    const secondLast = parts[parts.length - 2];
    if (SECOND_LEVEL_TLDS.has(secondLast) && parts.length >= 3) {
      return parts.slice(-3).join(".");
    }
    return parts.slice(-2).join(".");
  }

  function matchesBlockedHost(host) {
    if (!host || blockedHostSet.size === 0) return false;
    let cur = host;
    while (cur) {
      if (blockedHostSet.has(cur)) return true;
      const dot = cur.indexOf(".");
      if (dot < 0 || dot + 1 >= cur.length) break;
      cur = cur.slice(dot + 1);
    }
    return false;
  }

  function connect() {
    try {
      port = browser.runtime.connectNative("orbitSaver");
      port.onMessage.addListener((msg) => {
        if (!msg) return;
        if (typeof msg.disableImages === "boolean") {
          blockImages = msg.disableImages;
        }
        if (typeof msg.adblockEnabled === "boolean") {
          adblockEnabled = msg.adblockEnabled;
        }
        if (typeof msg.adblockAggressive === "boolean") {
          adblockAggressive = msg.adblockAggressive;
        }
        if (typeof msg.cosmeticEnabled === "boolean") {
          cosmeticEnabled = msg.cosmeticEnabled;
        }
        if (typeof msg.hasComplexRules === "boolean") {
          hasComplexRules = msg.hasComplexRules;
        }
        if (Array.isArray(msg.blockedHosts)) {
          blockedHostSet = new Set(msg.blockedHosts);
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
        const reqType = details.type || "other";
        if (reqType === "main_frame") {
          return {};
        }
        if (!details.url.startsWith("http://") && !details.url.startsWith("https://")) {
          return {};
        }

        const sourceUrl = details.documentUrl || details.originUrl || "";
        const reqHost = extractHost(details.url);
        if (
          (reqHost.endsWith("youtube.com") || reqHost.endsWith("googlevideo.com")) &&
          YT_AD_URL_PATTERN.test(details.url)
        ) {
          if (port) {
            try {
              port.postMessage({
                action: "adblockBlocked",
                type: reqType,
                url: details.url,
                sourceUrl: sourceUrl,
              });
            } catch (_) {}
          }
          return { cancel: true };
        }
        if (!adblockAggressive) {
          if (!sourceUrl || STANDARD_SKIP_TYPES.has(reqType)) {
            return {};
          }
          const srcHost = extractHost(sourceUrl);
          if (reqHost && srcHost && baseDomain(reqHost) === baseDomain(srcHost)) {
            return {};
          }
        }

        if (matchesBlockedHost(reqHost)) {
          if (port) {
            try {
              port.postMessage({
                action: "adblockBlocked",
                type: reqType,
                url: details.url,
                sourceUrl: sourceUrl,
              });
            } catch (_) {}
          }
          return { cancel: true };
        }

        if (!hasComplexRules) {
          return {};
        }
        if (!adblockAggressive && !NATIVE_CHECK_TYPES.has(reqType)) {
          return {};
        }

        return browser.runtime
          .sendNativeMessage("orbitAdblock", {
            url: details.url,
            sourceUrl: sourceUrl,
            type: reqType,
          })
          .then((res) => (res && res.block ? { cancel: true } : {}))
          .catch(() => ({}));
      },
      { urls: ["<all_urls>"] },
      ["blocking"]
    );
  }

  if (browser.runtime && browser.runtime.onMessage) {
    browser.runtime.onMessage.addListener((msg) => {
      if (!msg) return undefined;
      if (msg.type === "orbitGetAdblockState") {
        return Promise.resolve({
          adblockEnabled: adblockEnabled,
          cosmeticEnabled: cosmeticEnabled,
        });
      }
      if (msg.type === "orbitGetCosmeticCss") {
        if (!adblockEnabled || !cosmeticEnabled || !msg.url) {
          return Promise.resolve({ css: "" });
        }
        return browser.runtime
          .sendNativeMessage("orbitAdblockCosmetic", { url: msg.url })
          .then((res) => ({ css: (res && res.css) || "" }))
          .catch(() => ({ css: "" }));
      }
      return undefined;
    });
  }

  connect();
})();
