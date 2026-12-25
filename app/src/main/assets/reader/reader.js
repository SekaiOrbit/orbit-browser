(() => {
  if (typeof browser === "undefined" || !browser.runtime || !browser.runtime.connectNative) {
    return;
  }

  let port = null;

  function connect() {
    try {
      port = browser.runtime.connectNative("orbitReader");
      port.onMessage.addListener((msg) => {
        if (msg && msg.action === "extract") {
          const article = extractArticle();
          port.postMessage(article);
        }
      });
      port.onDisconnect.addListener(() => {
        port = null;
      });
    } catch (_) {
      port = null;
    }
  }

  function cleanText(text) {
    return (text || "").replace(/\s+/g, " ").trim();
  }

  function extractArticle() {
    const h1 = document.querySelector("h1");
    const title = cleanText((h1 && h1.innerText) || document.title || "");

    const authorMeta =
      document.querySelector('meta[name="author"]') ||
      document.querySelector('meta[property="article:author"]') ||
      document.querySelector('[rel="author"]') ||
      document.querySelector(".byline, .author");
    const byline = cleanText(
      authorMeta ? (authorMeta.getAttribute("content") || authorMeta.innerText) : ""
    );

    const siteMeta = document.querySelector('meta[property="og:site_name"]');
    const siteName = cleanText(
      (siteMeta && siteMeta.getAttribute("content")) || location.hostname || ""
    );

    const root =
      document.querySelector("article") ||
      document.querySelector('[role="main"]') ||
      document.querySelector("main") ||
      document.body;

    const paragraphs = [];
    if (root) {
      const blocks = root.querySelectorAll("p, h2, h3, blockquote, li");
      for (const el of blocks) {
        if (el.closest("nav, header, footer, aside, script, style, noscript")) {
          continue;
        }
        const text = cleanText(el.innerText);
        if (text.length >= 25 || (el.tagName === "H2" || el.tagName === "H3") && text.length >= 4) {
          paragraphs.push(text);
          if (paragraphs.length >= 250) break;
        }
      }
    }

    return {
      url: location.href,
      title: title,
      byline: byline,
      siteName: siteName,
      paragraphs: paragraphs,
    };
  }

  connect();
})();
