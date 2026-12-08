importScripts("detection.js");

const frames = new Set();
const host = "app.transcriptreminder";
let native = null;
let heartbeat = null;
let retryAfter = 0;

function releaseNative() {
  const connection = native;
  native = null;
  if (connection) connection.disconnect();
}

function reportActive() {
  if (!frames.size || Date.now() < retryAfter) return;
  try {
    if (!native) {
      const connection = chrome.runtime.connectNative(host);
      native = connection;
      connection.onDisconnect.addListener(() => {
        void chrome.runtime.lastError;
        if (native === connection) {
          native = null;
          retryAfter = Date.now() + 15_000;
        }
      });
    }
    native.postMessage({ active: true });
  } catch {
    releaseNative();
    retryAfter = Date.now() + 15_000;
  }
}

chrome.runtime.onConnect.addListener(port => {
  // Ports belong to individual documents and close when a tab/frame navigates or exits.
  if (port.name !== "joined-meeting" || port.sender?.id !== chrome.runtime.id ||
      !port.sender.tab || !port.sender.url || !MeetingDetection.providerFor(port.sender.url)) {
    port.disconnect();
    return;
  }
  frames.add(port);
  port.onDisconnect.addListener(() => {
    frames.delete(port);
    if (frames.size) return;
    clearInterval(heartbeat);
    heartbeat = null;
    retryAfter = 0;
    try {
      native?.postMessage({ active: false });
    } finally {
      releaseNative();
    }
  });
  if (frames.size === 1) {
    reportActive();
    heartbeat = setInterval(reportActive, 5_000);
  }
});
