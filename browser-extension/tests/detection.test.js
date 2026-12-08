const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const os = require("node:os");
const { spawnSync } = require("node:child_process");
const { createHash } = require("node:crypto");
const vm = require("node:vm");
const extension = path.join(__dirname, "..");
const code = fs.readFileSync(path.join(extension, "detection.js"), "utf8");
const { providerFor } = vm.runInNewContext(code + "\nMeetingDetection", { URL });

test("allows only supported hosts and meeting routes", () => {
  for (const host of ["teams.live.com", "teams.cloud.microsoft", "teams.microsoft.com"]) {
    assert.equal(providerFor(`https://${host}/v2/`), "teams");
  }
  assert.equal(providerFor("https://meet.google.com/abc-defg-hij?authuser=1"), "meet");
  for (const host of ["zoom.us", "us02web.zoom.us", "app.zoom.us", "zoom.com"]) {
    assert.equal(providerFor(`https://${host}/wc/123/join`), "zoom");
  }
  for (const url of ["https://meet.google.com/", "https://meet.google.com/landing",
    "https://meet.google.com.example.org/abc-defg-hij", "https://zoom.us/j/123",
    "https://notzoom.us/wc/123", "https://zoom.com/wcss", "http://teams.microsoft.com/"]) {
    assert.equal(providerFor(url), null);
  }
});

test("extension has the stable ID permitted by the desktop native host", () => {
  const manifest = JSON.parse(fs.readFileSync(path.join(extension, "manifest.json")));
  const hex = createHash("sha256").update(Buffer.from(manifest.key, "base64")).digest("hex");
  const id = [...hex.slice(0, 32)].map(d => "abcdefghijklmnop"[parseInt(d, 16)]).join("");
  assert.equal(id, "dcgbpfhbdppjcipkndekkconnhmfakkg");
  assert.deepEqual(manifest.permissions, ["nativeMessaging"]);
});

test("recognizes visible in-meeting controls for Teams, Zoom and Meet in Chromium", t => {
  const binary = [process.env.CHROME_BIN, "google-chrome", "chromium", "chrome"]
    .filter(Boolean).find(file => spawnSync(file, ["--version"]).status === 0);
  if (!binary) {
    if (process.env.CI) assert.fail("Chromium is required for meeting-control fixtures in CI");
    return t.skip("No Chromium binary. Set CHROME_BIN to run the browser fixtures.");
  }
  const teams = "https://teams.microsoft.com/v2/";
  const meet = "https://meet.google.com/abc-defg-hij";
  const zoom = "https://app.zoom.us/wc/123/start";
  const fixtures = [
    [teams, '<button id="hangup-button">Lämna</button>', true],
    [teams, '<button data-tid="call-hangup"></button>', true],
    [teams, '<button aria-label="Leave (Ctrl+Shift+H)"></button><button id="roster-button"></button>', true],
    [teams, '<button aria-label="Leave"></button><button aria-label="Join now"></button>', false],
    [teams, '<div style="display:none"><button id="hangup-button"></button></div>', false],
    [teams, '<div aria-hidden="true"><button id="hangup-button"></button></div>', false],
    [teams, '<p>Leave call</p><button>Hang up</button>', false],
    [zoom, '<button class="footer__leave-btn">Leave</button><div class="participants-section-container">2</div>', true],
    [zoom, '<button title="Lämna mötet"></button><button aria-label="Dela skärm"></button>', true],
    [zoom, '<button aria-label="Leave"></button>', false],
    [zoom, '<div class="participants-section-container"></div><button hidden class="footer__leave-btn"></button>', false],
    [meet, '<button aria-label="Leave call"></button><button aria-label="Show everyone"></button>', true],
    [meet, '<div role="button" title="Lämna samtalet">x</div><button data-tooltip="Presentera nu"></button>', true],
    [meet, '<button aria-label="Ask to join"></button><button aria-label="Turn on microphone"></button>', false],
    [meet, '<button aria-label="Leave call"></button>', false],
    [meet, '<button title="Leave call" style="visibility:hidden"></button><button aria-label="Show everyone"></button>', false],
    ["https://meet.google.com/", '<button aria-label="Leave call"></button><button aria-label="Show everyone"></button>', false]
  ];
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), "transcript-controls-"));
  try {
    const file = path.join(tmp, "fixtures.html");
    fs.writeFileSync(file, `<html><body><main></main><output></output><script>
      ${code}
      const failures = [];
      for (const [url, html, expected] of ${JSON.stringify(fixtures)}) {
        document.querySelector("main").innerHTML = html;
        if (MeetingDetection.isJoined(document, url) !== expected) failures.push(html);
      }
      document.querySelector("output").textContent = failures.length ? JSON.stringify(failures) : "all passed";
    </script></body></html>`);
    const run = spawnSync(binary, ["--headless", "--no-sandbox", "--disable-background-networking",
      "--disable-dev-shm-usage", "--disable-gpu", "--user-data-dir=" + path.join(tmp, "profile"),
      "--dump-dom", require("node:url").pathToFileURL(file).href],
    { encoding: "utf8", timeout: process.env.CI ? 45_000 : 10_000 });
    if (!run.stdout?.includes("<output>")) {
      if (!process.env.CI) return t.skip("Local Chromium did not render the fixture");
      assert.fail(`Chromium did not render the fixture: ${run.error?.message || run.stderr?.slice(-500)}`);
    }
    assert.equal(run.status, 0, run.stderr);
    assert.equal(run.stdout.match(/<output>(.*?)<\/output>/s)?.[1], "all passed");
  } finally {
    fs.rmSync(tmp, { recursive: true, force: true, maxRetries: 3 });
  }
});
