(() => {
  let port = null;
  let scheduled = null;
  let paused = false;

  function disconnect() {
    if (port) {
      port.disconnect();
      port = null;
    }
  }

  function check() {
    scheduled = null;
    if (paused) return;
    if (!chrome.runtime?.id) {
      disconnect();
      observer.disconnect();
      clearInterval(poll);
      return;
    }
    if (!MeetingDetection.isJoined(document, location.href)) {
      disconnect();
      return;
    }
    if (port) return;
    const connection = chrome.runtime.connect({ name: "joined-meeting" });
    port = connection;
    connection.onDisconnect.addListener(() => {
      // Read lastError when a service worker or the extension is restarted.
      void chrome.runtime.lastError;
      if (port === connection) port = null;
    });
  }

  function scheduleCheck() {
    if (scheduled === null && !paused) scheduled = setTimeout(check, 400);
  }

  const observer = new MutationObserver(scheduleCheck);
  observer.observe(document.documentElement, {
    subtree: true, childList: true, attributes: true,
    attributeFilter: ["role", "id", "class", "style", "aria-label", "aria-hidden", "hidden",
      "inert", "title", "data-tooltip", "data-tid", "data-cid"]
  });
  // Covers SPA navigation and lost ports even when the controls don't change.
  const poll = setInterval(scheduleCheck, 5_000);
  addEventListener("pagehide", () => {
    paused = true;
    clearTimeout(scheduled);
    scheduled = null;
    disconnect();
  });
  addEventListener("pageshow", () => {
    paused = false;
    scheduleCheck();
  });
  check();
})();
