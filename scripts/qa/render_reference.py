#!/usr/bin/env python3
"""Render ORIGINAL untouched HTML reference Tools screen using runner Chromium."""
import base64, json, time, urllib.request, sys
from pathlib import Path
BASE="http://127.0.0.1:9515"
def req(path, data=None, method=None):
    raw=json.dumps(data).encode() if data is not None else None
    r=urllib.request.Request(BASE+path,data=raw,headers={"Content-Type":"application/json"},method=method)
    return json.load(urllib.request.urlopen(r,timeout=30))["value"]
for _ in range(20):
    try:
        req("/status"); break
    except Exception: time.sleep(1)
s=req("/session",{"capabilities":{"alwaysMatch":{"browserName":"chrome","goog:chromeOptions":{"args":["--headless=new","--no-sandbox","--disable-dev-shm-usage","--allow-file-access-from-files","--window-size=393,873"]}}}})
sid=s["sessionId"];root="/session/"+sid
try:
    req(root+"/goog/cdp/execute",{"cmd":"Emulation.setDeviceMetricsOverride","params":{"width":393,"height":873,"deviceScaleFactor":1.5,"mobile":True}})
    req(root+"/url",{"url":Path(sys.argv[1]).resolve().as_uri()})
    time.sleep(1)
    def js(script): return req(root+"/execute/sync",{"script":script,"args":[]})
    js("const b=[...document.querySelectorAll('button')].find(x=>x.textContent.trim()==='Skip'); if(b)b.click();")
    time.sleep(.5)
    assert js("const b=document.querySelector('button[data-go=Tools]');if(!b)return false;b.click();return true;"),"Tools control absent"
    time.sleep(.5)
    assert js("return document.body.innerText.toLowerCase().includes('all tools');"),"Original Tools screen failed"
    Path(sys.argv[2]).write_bytes(base64.b64decode(req(root+"/screenshot")))
finally:
    req(root,method="DELETE")
