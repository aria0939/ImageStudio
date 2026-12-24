#!/usr/bin/env python3
"""Entry-state evidence for installed ImageStudio catalogue routes.
Runs on an isolated fresh emulator with no user files/accounts.
Does not perform edits, exports, external links, purchases or downloads.
An observed entry or picker is not a loaded-state functional test.
"""
import argparse
import json
import re
import shlex
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "ru.tech.imageresizershrinker.debug"
parser = argparse.ArgumentParser()
parser.add_argument("manifest", type=Path)
parser.add_argument("out", type=Path)
parser.add_argument("--shard", type=int, default=0)
parser.add_argument("--shards", type=int, default=1)
args = parser.parse_args()
assert 0 <= args.shard < args.shards
args.out.mkdir(parents=True, exist_ok=True)

def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=30)

def read_ui():
    adb("shell", "uiautomator", "dump", "/sdcard/studio-audit.xml")
    return adb("shell", "cat", "/sdcard/studio-audit.xml")

def find(raw,label):
    return [n for n in ET.fromstring(raw).iter("node")
            if n.get("text")==label or n.get("content-desc")==label]

def tap_node(n):
    l,t,r,b=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    assert r>l and b>t
    adb("shell","input","tap",str((l+r)//2),str((t+b)//2))
    time.sleep(.6)

def wait(label,timeout=12):
    until=time.monotonic()+timeout
    while time.monotonic()<until:
        raw=read_ui()
        if find(raw,label): return raw
        time.sleep(.4)
    raise RuntimeError(f"Missing visible label: {label}")

def tap(label, bottom=False):
    found=find(wait(label),label)
    tap_node(found[-1] if bottom else found[0])

def fresh_tools():
    adb("shell","am","force-stop","com.google.android.documentsui")
    adb("shell","am","force-stop",PKG)
    adb("shell","am","start","-W","-n",PKG+"/com.t8rin.imagetoolbox.app.presentation.AppActivity")
    raw=wait("Start with an image",25)
    if find(raw,"Image Toolbox in Telegram 🎉"):
        adb("shell","input","keyevent","KEYCODE_BACK")
        raw=read_ui()
    if find(raw,"Donation") and find(raw,"Close"): tap("Close",bottom=True)
    tap("Tools",bottom=True)
    wait("All tools")

def enter(route):
    fresh_tools()
    title=route["title"]
    tap("Find a tool")
    query=title.replace(" ","%s")
    adb("shell","input","text",shlex.quote(query))
    adb("shell","input","keyevent","KEYCODE_BACK")
    # Search text and result label can match exactly. Only tap a rendered
    # non-editable tool result, never the EditText.
    until=time.monotonic()+10
    target=[]
    while time.monotonic()<until:
        raw=read_ui()
        target=[n for n in find(raw,title) if n.get("class")!="android.widget.EditText" and n.get("focused")!="true"]
        if target: break
    if not target:
        raise RuntimeError("Search result title not visible as a card")
    tap_node(target[-1])
    time.sleep(2)
    raw=read_ui()
    if find(raw,"All tools") and find(raw,"Find a tool"):
        raise RuntimeError("Navigation remained in catalogue")
    if find(raw,"Oops… Something went wrong"):
        raise RuntimeError("Crash/error surface visible")
    packages={n.get("package") for n in ET.fromstring(raw).iter("node")}
    if find(raw,"Choose an image") or find(raw,"Choose your images"):
        status="picker-observed"
    elif any("documentsui" in p for p in packages if p):
        status="system-picker-observed"
    elif find(raw,title) and PKG in packages:
        status="entry-title-observed"
    else:
        status="needs-manual-screen-identification"
    return status,raw

def capture(stem,raw=None):
    if raw is None: raw=read_ui()
    (args.out/(stem+".xml")).write_bytes(raw)
    (args.out/(stem+".png")).write_bytes(adb("exec-out","screencap","-p"))

results=[]
for route in json.loads(args.manifest.read_text()):
    if route["id"] % args.shards != args.shard: continue
    stem=f'{route["id"]:02d}-{route["route"]}'
    try:
        status,raw=enter(route)
        capture(stem,raw)
        error=None
    except Exception as exc:
        status,error="needs-review",str(exc)
        try: capture(stem)
        except Exception as capture_exc: error+=f"; capture: {capture_exc}"
    result={**route,"status":status,"error":error}
    results.append(result)
    (args.out/"results.json").write_text(json.dumps(results,indent=2,ensure_ascii=False)+"\n")
    print(json.dumps(result,ensure_ascii=False),flush=True)
# This records findings, not a release gate. It fails if the shard couldn't
# create evidence for at least one route, rather than silently reporting success.
assert results and any((args.out/f'{r["id"]:02d}-{r["route"]}.png').is_file() for r in results)
