let blockerConfig = {
  mode: "standard",
  blockedHosts: [],
  allowlistedHosts: []
};

let port = null;

function safePost(msg) {
  if (!port) return false;
  try {
    port.postMessage(msg);
    return true;
  } catch (_) {
    return false;
  }
}

function connectPort() {
  try {
    port = browser.runtime.connectNative("orbitCore");
    port.onMessage.addListener((msg) => {
      if (!msg || typeof msg !== "object") return;
      if (msg.type === "blockerConfig") {
        blockerConfig = {
          mode: msg.mode || "standard",
          blockedHosts: Array.isArray(msg.blockedHosts) ? msg.blockedHosts.slice(0, 5000) : [],
          allowlistedHosts: Array.isArray(msg.allowlistedHosts) ? msg.allowlistedHosts.slice(0, 5000) : []
        };
      } else if (msg.type === "extractReader") {
        const targetTabId = typeof msg.tabId === "number" ? msg.tabId : null;
        if (targetTabId !== null) {
          browser.tabs.sendMessage(targetTabId, { type: "extractReader" }).catch(() => {});
        } else {
          browser.tabs.query({ active: true, currentWindow: true }).then((tabs) => {
            tabs.forEach((t) => browser.tabs.sendMessage(t.id, { type: "extractReader" }).catch(() => {}));
          });
        }
      }
    });
    port.onDisconnect.addListener(() => {
      port = null;
      setTimeout(connectPort, 1000);
    });
  } catch (_) {
    port = null;
    setTimeout(connectPort, 1000);
  }
}

connectPort();

function extractHost(url) {
  try {
    return new URL(url).hostname.toLowerCase();
  } catch (_) {
    return "";
  }
}

function matchesDomainSet(host, list) {
  let cur = host;
  while (cur) {
    if (list.includes(cur)) return true;
    const dot = cur.indexOf(".");
    if (dot < 0) break;
    cur = cur.slice(dot + 1);
  }
  return false;
}

browser.webRequest.onBeforeRequest.addListener(
  (details) => {
    if (blockerConfig.mode === "off") return {};
    const reqHost = extractHost(details.url);
    if (!reqHost) return {};
    const docHost = extractHost(details.documentUrl || details.originUrl || "");
    if (docHost && matchesDomainSet(docHost, blockerConfig.allowlistedHosts)) return {};

    // A direct navigation to a blocked host must stay blocked in Standard mode.
    // The first-party exception applies only to subresources on that page.
    if (blockerConfig.mode === "standard" && details.type !== "main_frame" && docHost && reqHost === docHost) {
      return {};
    }

    if (matchesDomainSet(reqHost, blockerConfig.blockedHosts)) {
      safePost({ type: "blockedRequest", host: reqHost, url: details.url });
      return { cancel: true };
    }
    return {};
  },
  { urls: ["<all_urls>"] },
  ["blocking"]
);

browser.runtime.onMessage.addListener((msg, sender) => {
  if (!msg || typeof msg !== "object") return;
  if (msg.type === "mediaDetected" || msg.type === "contextHit" || msg.type === "readerExtracted") {
    safePost({
      ...msg,
      pageUrl: sender && sender.tab ? sender.tab.url : ""
    });
  }
});
