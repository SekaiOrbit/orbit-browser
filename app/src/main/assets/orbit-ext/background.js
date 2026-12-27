let blockerConfig = {
  mode: "standard",
  blockedHosts: [],
  allowlistedHosts: []
};

const port = browser.runtime.connectNative("orbitCore");
port.onMessage.addListener((msg) => {
  if (!msg || typeof msg !== "object") return;
  if (msg.type === "blockerConfig") {
    blockerConfig = {
      mode: msg.mode || "standard",
      blockedHosts: Array.isArray(msg.blockedHosts) ? msg.blockedHosts : [],
      allowlistedHosts: Array.isArray(msg.allowlistedHosts) ? msg.allowlistedHosts : []
    };
  } else if (msg.type === "extractReader") {
    browser.tabs.query({ active: true, currentWindow: true }).then((tabs) => {
      tabs.forEach((t) => browser.tabs.sendMessage(t.id, { type: "extractReader" }).catch(() => {}));
    });
  }
});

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
    if (docHost && blockerConfig.allowlistedHosts.includes(docHost)) return {};

    if (blockerConfig.mode === "standard" && docHost && reqHost === docHost) {
      return {};
    }

    if (matchesDomainSet(reqHost, blockerConfig.blockedHosts)) {
      port.postMessage({ type: "blockedRequest", host: reqHost, url: details.url });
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
    port.postMessage({
      ...msg,
      pageUrl: sender && sender.tab ? sender.tab.url : ""
    });
  }
});
