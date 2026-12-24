#!/usr/bin/env python3
"""Real high-volume compression demo with exact source/output bytes."""
import time,subprocess,json,hashlib
from pathlib import Path
from PIL import Image
import teaser_capture as c
OUT=c.OUT
def prepare():
 im=Image.open("core/resources/src/main/res/drawable/filter_preview_source_3.webp").convert("RGB")
 # A deliberately high-resolution test source; no extra noise or fabricated data.
 im=im.resize((3600,2300),Image.Resampling.LANCZOS)
 local=OUT/"StudioDemo-Large.png";im.save(local)
 c.adb("shell","mkdir","-p","/sdcard/Pictures/StudioDemo")
 dest="/sdcard/Pictures/StudioDemo/StudioDemo-Large.png"
 c.adb("push",str(local),dest)
 c.adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+dest)
 time.sleep(2)
 return local,dest
def jpgs():
 return set(c.adb("shell",r"find /sdcard/Download /sdcard/Documents /sdcard/Pictures -type f \( -iname '*.jpg' -o -iname '*.jpeg' \) 2>/dev/null || true").decode().splitlines())
def pick_large():
 r=c.raw()
 if c.find(r,"Pick images"):c.tap("Pick images")
 elif c.find(r,"Pick image to start"):c.tap("Pick image to start")
 elif c.find(r,"Pick Image"):c.tap("Pick Image")
 c.tap("StudioDemo-Large.png")
 c.wait("1 image selected")
 c.tap("Pick",True)
 c.wait("Compress image")
def main():
 source,srcpath=prepare();c.onboard();c.home()
 def entry(mark):
  mark("home");c.tap("Tools",True);mark("tools")
  c.swipe(.5,.8,.5,.43,450);mark("scroll-down")
  c.swipe(.5,.42,.5,.85,430);mark("scroll-back")
  c.scroll_to("Resize by Weight");c.tap("Resize by Weight",True);mark("compress-entry")
  pick_large();mark("original-loaded")
 c.record("09-compress-entry-proof",entry,65)
 before=jpgs()
 def settings(mark):
  mark("original");c.tap("Format",True);c.wait("Image Format");c.tap("JPG");mark("jpg")
  c.tap("Target",True);c.scroll_to("Max size in KB");c.tap("Max size in KB")
  c.adb("shell","input","text","250");c.adb("shell","input","keyevent","KEYCODE_BACK");mark("target-set")
  time.sleep(2)
  # Normal save. If the native folder selector appears, use its existing default Save.
  c.tap("Save output",True);mark("save")
  r=c.raw()
  if c.find(r,"Output folder"):
   c.tap("Save",True);mark("folder-save")
  time.sleep(2)
 c.record("10-compress-proof",settings,60)
 deadline=time.monotonic()+35
 paths=[]
 while time.monotonic()<deadline:
  paths=sorted(jpgs()-before)
  if len(paths)==1:break
  time.sleep(1)
 assert len(paths)==1,"New native JPEG output could not be located"
 result=OUT/"StudioDemo-Compressed.jpg";c.adb("pull",paths[0],str(result))
 size=result.stat().st_size;original=source.stat().st_size
 with Image.open(result) as im: im.verify()
 assert 0<size<=250*1024 and size<original,"Actual output exceeds 250 KiB or did not shrink"
 assert c.adb("shell","sha256sum",srcpath).decode().split()[0]==hashlib.sha256(source.read_bytes()).hexdigest(),"Original source changed"
 facts={"original_bytes":original,"output_bytes":size,"reduction_percent":round(100*(1-size/original),1),"target_kib":250,"source_dimensions":[3600,2300],"output":result.name}
 (OUT/"compress-proof.json").write_text(json.dumps(facts,indent=2))
 print("PASS actual native compression",facts,flush=True)
if __name__=="__main__":main()
