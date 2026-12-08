// Runs in the extension's isolated world. Match controls, never page or chat text.
const MeetingDetection = (() => {
  function providerFor(address) {
    const url = new URL(address);
    if (url.protocol !== "https:") return null;
    if (url.hostname === "meet.google.com" && /^\/[a-z]{3}-[a-z]{4}-[a-z]{3}\/?$/.test(url.pathname)) {
      return "meet";
    }
    if (["teams.microsoft.com", "teams.cloud.microsoft", "teams.live.com"].includes(url.hostname)) {
      return "teams";
    }
    if (/(^|\.)zoom\.(us|com)$/.test(url.hostname) && /^\/wc(?:\/|$)/.test(url.pathname)) {
      return "zoom";
    }
    return null;
  }

  // Some clients append a shortcut in parentheses to the accessible name.
  function namedButton(names) {
    const attributes = [];
    for (const name of names) {
      for (const attribute of ["aria-label", "data-tooltip", "title"]) {
        attributes.push(`[${attribute}="${name}" i]`, `[${attribute}^="${name} (" i]`);
      }
    }
    return `:is(button, [role="button"]):is(${attributes.join(",")})`;
  }

  const hangUp = namedButton(["Leave call", "Leave meeting", "Hang up", "Lämna samtalet",
    "Lämna samtal", "Lämna mötet", "Lämna möte", "Lägg på", "Avsluta samtalet"]);
  const leave = namedButton(["Leave", "End", "End meeting", "Lämna", "Avsluta", "Avsluta mötet"]);
  const inCallControls = namedButton(["Show participants", "Participants", "People", "Share content",
    "Share Screen", "Visa deltagare", "Deltagare", "Dela innehåll", "Dela skärm"]);
  const teamsJoin = namedButton(["Join now", "Join meeting", "Anslut nu", "Gå med nu"]);
  const teamsHangUp = '#hangup-button, [data-tid="call-hangup"], [data-cid="calling-hangup"]';
  const teamsControls = '#roster-button, #share-button, [data-tid="call-share"]';
  const zoomLeave = ".footer__leave-btn, .footer__leave-btn-container button";
  const meetControls = namedButton(["Show everyone", "People", "Meeting details", "Chat with everyone",
    "Present now", "Share screen", "Visa alla", "Deltagare", "Mötesinformation", "Chatta med alla",
    "Presentera nu", "Dela skärm"]);
  const zoomControls = ".participants-section-container, .footer-button__participants-icon, .footer__participants-icon, " +
    ".footer-button__share-icon, .sharing-entry-button-container";

  function visible(doc, selector) {
    for (const node of doc.querySelectorAll(selector)) {
      if (node.getClientRects().length && !node.closest('[hidden], [inert], [aria-hidden="true"]') &&
          doc.defaultView.getComputedStyle(node).visibility === "visible") return true;
    }
    return false;
  }

  function isJoined(doc, address) {
    switch (providerFor(address)) {
      case "meet":
        return visible(doc, hangUp) && visible(doc, meetControls);
      case "teams":
        if (visible(doc, teamsJoin)) return false;
        return visible(doc, teamsHangUp) || visible(doc, hangUp) ||
          (visible(doc, leave) && (visible(doc, teamsControls) || visible(doc, inCallControls)));
      case "zoom":
        // The waiting room can also have a Leave button. Require the in-call toolbar.
        return (visible(doc, zoomLeave) || visible(doc, hangUp) || visible(doc, leave)) &&
          (visible(doc, zoomControls) || visible(doc, inCallControls));
      default:
        return false;
    }
  }

  return { providerFor, isJoined };
})();
