#!/usr/bin/env python3
"""Real Android interaction capture for ImageStudio product trailer; no audio."""
import subprocess,time,sys,xml.etree.ElementTree as ET,re,os,json
from pathlib import Path
from PIL import Image,ImageEnhance
OUT=Path(sys.argv[1]); OUT.mkdir(parents=True,exist_ok=True)
PKG="ru.tech.imageresizershrinker.debug"
W,H=540,1200
events={}
def adb(*args):return subprocess.check_output(["adb",*args])
def raw():
 adb("shell","uiautomator","dump","/sdcard/demo.xml")
 return adb("shell","cat","/sdcard/demo.xml")
def find(r,name):
 return [n for n in ET.fromstring(r).iter("node") if n.get("text")==name or n.get("content-desc")==name]
def bounds(n):
 x1,y1,x2,y2=map(int,re.findall(r"\d+",n.get("bounds","")))
 return (x1+x2)//2,(y1+y2)//2
def wait(name,timeout=22):
 deadline=time.monotonic()+timeout
 while time.monotonic()<deadline:
  try:
   r=raw()
   if find(r,name):return r
  except (subprocess.CalledProcessError,ET.ParseError):pass
  time.sleep(.25)
 raise AssertionError("Missing "+name)
def tap(name,bottom=False):
 a=find(wait(name),name);x,y=max(map(bounds,a),key=lambda p:p[1]) if bottom else bounds(a[0])
 adb("shell","input","tap",str(x),str(y));time.sleep(.4)
def press(x,y):adb("shell","input","tap",str(round(x*W)),str(round(y*H)));time.sleep(.4)
def swipe(x1,y1,x2,y2,ms=550):
 adb("shell","input","swipe",str(round(x1*W)),str(round(y1*H)),str(round(x2*W)),str(round(y2*H)),str(ms));time.sleep(.65)
def snap(name):
 (OUT/(name+".png")).write_bytes(adb("exec-out","screencap","-p"))
 (OUT/(name+".xml")).write_bytes(raw())
def scroll_to(name,limit=5):
 for _ in range(limit):
  if find(raw(),name):return
  swipe(.60,.80,.60,.34,450)
 wait(name)
def home():
 adb("shell","am","force-stop","com.google.android.documentsui")
 adb("shell","am","force-stop",PKG)
 adb("shell","am","start","-W","-n",PKG+"/com.t8rin.imagetoolbox.app.presentation.AppActivity")
 wait("Start with an image")
 r=raw()
 if find(r,"Donation") and find(r,"Close"):tap("Close",True)
 if find(r,"Image Toolbox in Telegram 🎉"):adb("shell","input","keyevent","KEYCODE_BACK")
def tools(query=None):
 tap("Tools",True)
 wait("All tools")
 if query:
  tap("Find a tool"); adb("shell","input","text",query.replace(" ","%s"))
  adb("shell","input","keyevent","KEYCODE_BACK");time.sleep(.4)
def pick(n,single=False):
 wait("Choose an image" if single else "Choose your images")
 for i in range(n):tap(f"StudioDemo-{i+1}.png")
 wait("1 image selected" if n==1 else f"{n} images selected")
 tap("Pick",True)
def choose_from_home(n,action):
 home();tap("Choose photos");tap("Browse photos")
 pick(n)
 tap("Continue")
 r=raw()
 if find(r,"Review order") and not find(r,"Choose an action"):tap("Continue")
 scroll_to(action);tap(action,True)
def prepare_photos():
 adb("shell","mkdir","-p","/sdcard/Pictures/StudioDemo")
 base=Image.open("core/resources/src/main/res/drawable/filter_preview_source_3.webp").convert("RGB")
 # Two example versions, intentionally different, so compare slider visibly moves.
 source=[base,ImageEnhance.Contrast(ImageEnhance.Color(base).enhance(.50)).enhance(.86),
         Image.open("core/resources/src/main/res/drawable/filter_preview_source.webp").convert("RGB")]
 for i,photo in enumerate(source,1):
  f=OUT/f"StudioDemo-{i}.png";photo.save(f)
  dest="/sdcard/Pictures/StudioDemo/"+f.name
  adb("push",str(f),dest)
  adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+dest)
 time.sleep(2)

def onboard():
 adb("shell","am","start","-W","-n",PKG+"/com.t8rin.imagetoolbox.app.presentation.AppActivity")
 r=wait("Welcome to Image Studio")
 tap("Continue");tap("Continue")
 wait("Make it yours");scroll_to("Dark");tap("Dark");tap("Get started");wait("Start with an image")
def record(name,fn,seconds=36):
 # All commands in this clip are real UI interactions on the isolated emulator.
 dest=f"/sdcard/{name}.mp4"
 adb("shell","rm","-f",dest)
 log=OUT/(name+".record.log")
 with open(log,"wb") as fd:
  p=subprocess.Popen(["adb","shell","screenrecord","--size",f"{W}x{H}","--bit-rate","6000000","--time-limit",str(seconds),dest],stdout=fd,stderr=fd)
  start=time.monotonic()
  clip_events=[]
  def mark(label):clip_events.append({"label":label,"time":round(time.monotonic()-start,3)})
  try:
   time.sleep(.65);mark("start");fn(mark);time.sleep(.8);mark("end")
  finally:
   try:adb("shell","pkill","-2","screenrecord")
   except subprocess.CalledProcessError:pass
   try:p.wait(timeout=12)
   except subprocess.TimeoutExpired:p.terminate()
   time.sleep(.6)
   adb("pull",dest,str(OUT/(name+".mp4")))
   events[name]=clip_events
   (OUT/"timelines.json").write_text(json.dumps(events,indent=2))
 snap(name+"-end")
 print("CAPTURE",name,flush=True)
def scroll_demo(mark):
 mark("home");tap("Tools",True);mark("tools");time.sleep(.5)
 swipe(.53,.79,.53,.45,460);mark("scroll-down")
 swipe(.55,.79,.55,.49,400);mark("scroll-down-2")
 swipe(.54,.44,.54,.79,400);mark("scroll-up")
 swipe(.54,.39,.54,.83,450);mark("top")
def crop_intro(mark):
 mark("tools");tap("Crop",True);wait("Choose your source");mark("intake");tap("Pick image to start");mark("picker")
 pick(1,True);wait("Crop");mark("loaded")
def crop_active(mark):
 # The existing Crop screenshot has the active lower-right handle near x=.94,y=.63.
 # Native handling is verified in the final screenshot, not asserted from taps alone.
 mark("whole-image");swipe(.925,.61,.72,.56,1000);mark("crop-drag-1")
 swipe(.076,.35,.15,.41,850);mark("crop-drag-2");time.sleep(.4)
def compare_active(mark):
 mark("before-after-start");swipe(.50,.535,.82,.535,1300);mark("original")
 swipe(.82,.535,.24,.535,1400);mark("edited")
 swipe(.24,.535,.48,.535,500);mark("split")
def resize_active(mark):
 mark("adjust");tap("Focus preview");mark("focus");time.sleep(.65)
 tap("Adjust & export");mark("adjust-return")
 scroll_to("Image Format");mark("format-list")
def compress_active(mark):
 mark("compress");tap("Format",True);wait("Image Format");mark("format-tab");tap("JPG");mark("jpg")
 tap("Target",True);mark("target-tab")
 scroll_to("Max size in KB");tap("Max size in KB");adb("shell","input","text","200");adb("shell","input","keyevent","KEYCODE_BACK");mark("size-limit")
 time.sleep(2)
def ready_active(mark):
 mark("requirements");tap("Prepare image");mark("preparing");wait("Meets your requirements",45);mark("verified")
 tap("Original");mark("original");tap("Output");mark("output")
 scroll_to("Actual encoded output verified");mark("facts")
def batch_active(mark):
 mark("workflow");tap("Run workflow");mark("running")
 wait("2 of 2 images ready",45);mark("queue");tap("Review ZIP");mark("zip-review")
 wait("2 validated files in this ZIP.");mark("zip-ready")
def main():
 prepare_photos();onboard()
 tasks=[]
 def go_crop(): home();tools("Crop");wait("Crop")
 tasks.append(("01-tools-scroll",home,scroll_demo))
 tasks.append(("02-crop-entry",go_crop,crop_intro))
 # crop live follows entry (do not reset app between these clips)
 tasks.append(("03-crop-active",lambda:wait("Crop"),crop_active))
 tasks.append(("04-resize-active",lambda:choose_from_home(1,"Resize and Convert"),resize_active))
 tasks.append(("05-compress-active",lambda:choose_from_home(1,"Resize by Weight"),compress_active))
 tasks.append(("06-compare-active",lambda:choose_from_home(2,"Compare"),compare_active))
 def pre_ready():home();tap("Ready to upload");tap("Choose photos");pick(1,True);wait("Image selected")
 tasks.append(("07-ready-active",pre_ready,ready_active))
 def pre_batch():
  choose_from_home(2,"One workflow. Many images.")
  # Dedicated workflow card may use unique subtitle.
  scroll_to("Workflow steps");scroll_to("+ Rotate 90°");tap("+ Rotate 90°")
 tasks.append(("08-batch-active",pre_batch,batch_active))
 failures=[]
 for name,pre,fn in tasks:
  try:pre();record(name,fn,55)
  except Exception as x:
   failures.append(name+" "+str(x));print("FAIL",name,x,flush=True)
   try:snap(name+"-failure")
   except Exception:pass
 (OUT/"capture-status.json").write_text(json.dumps({"failures":failures},indent=2))
 assert not failures, "; ".join(failures)
if __name__=="__main__":main()
