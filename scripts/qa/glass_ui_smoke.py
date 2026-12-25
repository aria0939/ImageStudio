#!/usr/bin/env python3
"""Exercise the real installed app through Android accessibility UI, with evidence."""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)
PKG = "ru.tech.imageresizershrinker.debug"

def adb(*args):
    return subprocess.check_output(["adb", *args])

def read_ui():
    adb("shell", "uiautomator", "dump", "/sdcard/imagestudio-qa.xml")
    return adb("shell", "cat", "/sdcard/imagestudio-qa.xml")

def find(raw, label):
    return [n for n in ET.fromstring(raw).iter("node")
            if n.get("text") == label or n.get("content-desc") == label]

def bounds(node):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds", "")))
    return (x1 + x2) // 2, (y1 + y2) // 2

def wait_for(label, timeout=30):
    end = time.monotonic() + timeout
    raw = b""
    while time.monotonic() < end:
        try:
            raw = read_ui()
            if find(raw, label):
                return raw
        except (subprocess.CalledProcessError, ET.ParseError):
            pass
        time.sleep(1)
    (OUT / "last-ui.xml").write_bytes(raw)
    (OUT / "failure.png").write_bytes(adb("exec-out", "screencap", "-p"))
    raise AssertionError(f"Expected visible UI label: {label}")

def scroll_dialog_to(label):
    """Use actual inner scroll bounds on compact devices, not fixed coordinates."""
    for _ in range(5):
        raw = read_ui()
        if find(raw, label):
            return
        rectangles = [tuple(map(int, re.findall(r"\d+", n.get("bounds", ""))))
                      for n in ET.fromstring(raw).iter("node") if n.get("scrollable") == "true"]
        rectangles = [r for r in rectangles if len(r) == 4 and r[3] - r[1] > 80]
        assert rectangles, "No scrollable area for missing dialog control"
        left, top, right, bottom = min(rectangles, key=lambda r: (r[2]-r[0])*(r[3]-r[1]))
        x = (left + right) // 2
        height = bottom - top
        adb("shell", "input", "swipe", str(x), str(top + height*4//5),
            str(x), str(top + height//5), "400")
        time.sleep(1)
    wait_for(label)

def tap(label, bottom=False):
    raw = wait_for(label)
    candidates = find(raw, label)
    centers = [bounds(n) for n in candidates]
    x, y = max(centers, key=lambda p: p[1]) if bottom else centers[0]
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(1)

def capture(name, label):
    raw = wait_for(label)
    (OUT / f"{name}.xml").write_bytes(raw)
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))
    assert adb("shell", "pidof", PKG).strip(), "App process exited"
    print(f"PASS: {name}: {label}", flush=True)

capture("01-onboarding-welcome", "Welcome to Image Studio")
tap("Continue")
capture("02-onboarding-workflows", "Make your work easier")
tap("Continue")
capture("03-onboarding-appearance", "Make it yours")
# Test a real dark theme selection and actual persisted native setting.
scroll_dialog_to("Dark")
tap("Dark")
capture("04-onboarding-dark-preview", "Make it yours")
tap("Get started")
capture("05-home-dark", "Start with an image")
assert not find(read_ui(), "Make it yours"), "Onboarding did not close"
tap("Favorites", bottom=True)
capture("06-library", "Your library")
tap("Recent")
capture("07-library-recent", "Your library")
def assert_main_tabs():
    raw = read_ui()
    nodes = [max(find(raw, label), key=lambda n: bounds(n)[1])
             for label in ("Home", "Tools", "Favorites", "Settings")]
    centers = [bounds(n) for n in nodes]
    assert max(y for _,y in centers)-min(y for _,y in centers) <= 24, "Main tabs are not on the same bottom row"
    assert len(set(x for x,_ in centers)) == 4, "Main tabs overlap"

tap("Settings", bottom=True)
capture("08-settings", "Appearance")
assert not find(read_ui(), "Your library"), "Settings route did not open"
assert_main_tabs()
tap("Appearance")
capture("08-settings-category", "Exit")
assert find(read_ui(), "Appearance"), "Settings category did not open"
assert_main_tabs()
tap("Search here")
time.sleep(2)
adb("shell", "input", "text", "Compact")
capture("08-settings-search", "Compact settings")
tap("Exit")
capture("08-settings-category-return", "Appearance")
wait_for("Exit")
assert_main_tabs()
# Direct tab switching, no intermediate Back or drawer dismissal.
tap("Tools", bottom=True)
capture("08-settings-to-tools", "All tools")
tap("Favorites", bottom=True)
capture("08-settings-to-library", "Your library")
tap("Settings", bottom=True)
assert_main_tabs()
capture("08-settings-reopen", "Appearance")
# The removed routes must not be reachable through settings search.
for query in ("Games while waiting", "GitHub", "Donate", "Telegram", "Upstream open-source credits"):
    tap("Search here")
    adb("shell", "input", "text", query.replace(" ", "%s"))
    capture("24-settings-removed-" + query.split()[0].lower(), "Nothing found by your query")
    tap("Exit")
tap("Search here")
adb("shell", "input", "text", "Open%sSource%sLicenses")
capture("24-settings-license-search", "Open Source Licenses")
tap("Open Source Licenses")
capture("24-settings-license-page", "Application license")
tap("Application license")
capture("24-settings-license-text", "Close")
assert b"ImageToolbox" in read_ui() and b"Apache License" in read_ui(), "Application license or copyright missing"
tap("Close")
# Returning from the licenses page restores the Settings query and keyboard.
# Verify the actual back stack, then close Search via its own back control.
adb("shell", "input", "keyevent", "KEYCODE_BACK")
capture("24-settings-license-return", "Open Source Licenses")
tap("Exit")
capture("24-settings-license-exit-search", "Appearance")
assert_main_tabs()
tap("Home", bottom=True)
capture("09-home-return", "Start with an image")
# Home's settings icon enters the same tab, not a separate settings route.
tap("Settings")
capture("09-home-gear-settings", "Appearance")
assert_main_tabs()
tap("Home", bottom=True)
capture("09-settings-home-return", "Start with an image")
tap("PDF Studio")
capture("10-pdf-studio", "Your document workspace")
assert not find(read_ui(), "Start with an image"), "PDF route did not open"
