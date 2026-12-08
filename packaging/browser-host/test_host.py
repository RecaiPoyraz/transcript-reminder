"""Smoke-test the packaged native host against Chromium's length-prefixed stdio protocol."""
import json
import os
from pathlib import Path
import struct
import subprocess
import sys
import tempfile
import time

ORIGIN = "chrome-extension://dcgbpfhbdppjcipkndekkconnhmfakkg/"
HOST = str(Path(sys.argv[1]).resolve())


def frame(payload):
    return struct.pack("=I", len(payload)) + payload


def wait_for(predicate):
    deadline = time.monotonic() + 5
    while not predicate():
        if time.monotonic() >= deadline:
            raise AssertionError("Browser session markers did not reach expected state")
        time.sleep(0.02)


def send(process, active):
    process.stdin.write(frame(json.dumps({"active": active}).encode()))
    process.stdin.flush()


with tempfile.TemporaryDirectory() as temp:
    env = dict(os.environ, HOME=temp, LOCALAPPDATA=temp)
    base = Path(temp)
    if os.name != "nt":
        base = base / "Library" / "Application Support"
    sessions = base / "Transcript Reminder" / "BrowserSessions"
    sessions.mkdir(parents=True)
    markers = lambda: list(sessions.glob("session-*.active"))
    with subprocess.Popen([HOST, ORIGIN], stdin=subprocess.PIPE, env=env) as first, \
         subprocess.Popen([HOST, ORIGIN], stdin=subprocess.PIPE, env=env) as second:
        try:
            send(first, True)
            send(second, True)
            wait_for(lambda: len(markers()) == 2)
            first_marker = sessions / f"session-{first.pid}.active"
            os.utime(first_marker, (10, 10))
            send(first, True)
            wait_for(lambda: first_marker.stat().st_mtime > 10)
            send(first, False)
            wait_for(lambda: len(markers()) == 1)
            second.stdin.close()
            assert second.wait(timeout=5) == 0
            wait_for(lambda: not markers())
            send(first, True)
            wait_for(lambda: len(markers()) == 1)
            first.stdin.close()
            assert first.wait(timeout=5) == 0
            assert not markers()
        finally:
            first.kill()
            second.kill()

    malformed = [b"", b"{", b'{"active"', b'{"active":t', b'{"active":true', b'{"active":0}',
                 b'{"active":true,"other":0}', b'{"active":true}\0oops', b'{"active":true}!', b"x" * 129]
    for data in [frame(item) for item in malformed] + [b"\x01", struct.pack("=I", 10) + b"{}"]:
        result = subprocess.run([HOST, ORIGIN], input=frame(b'{"active":true}') + data,
                                capture_output=True, env=env, timeout=5)
        assert result.returncode == 1 and not result.stdout and not markers()
    result = subprocess.run([HOST, "chrome-extension://wrong/"], input=frame(b'{"active":true}'),
                            env=env, timeout=5)
    assert result.returncode == 1 and not markers()
print("Browser native messaging host protocol OK")
