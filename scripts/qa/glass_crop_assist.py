#!/usr/bin/env python3
"""Focused Android UI evidence for B33's automatic crop controls and native grid."""
import math, re, struct, time, zlib, xml.etree.ElementTree as ET
import glass_gallery as g

def write_fixture(name, pixel):
    w,h=768,512
    data=bytearray()
    for y in range(h):
        data.append(0)
        for x in range(w): data.extend(pixel(x,y))
    def chunk(t,x): return struct.pack(">I",len(x))+t+x+struct.pack(">I",zlib.crc32(t+x)&0xffffffff)
    f=g.OUT/name
    f.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,2,0,0,0))+chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))
    dest="/sdcard/Pictures/StudioQA/"+name
    g.adb("shell","mkdir","-p","/sdcard/Pictures/StudioQA")
    g.adb("push",str(f),dest)
    g.adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+dest)
    return dest

def horizon(x,y):
    # Strong single edge, sloping down 8 degrees, exactly as synthetic geometry unit fixture.
    return (195,224,247) if y<195+math.tan(math.radians(8))*x else (36,74,63)

def bottle(x,y):
    # A rendered product silhouette with cap, rounded body, highlights, shading and soft shadow.
    dx=x-410
    if 110<=y<150 and abs(dx)<34:
        return (36+int(dx%7),43,58)
    if 145<=y<184 and abs(dx)<36+(y-145)*1.12:
        hw=36+(y-145)*1.12
    elif 184<=y<393 and abs(dx)<79:
        hw=79
    elif 393<=y<416 and (dx/79)**2+((y-393)/23)**2<=1:
        hw=79*math.sqrt(max(0,1-((y-393)/23)**2))
    else:
        shadow=math.exp(-((x-432)/88)**2-((y-423)/17)**2)
        b=int(238-47*shadow-12*y/512)
        return b,b,min(255,b+3)
    t=(dx/max(hw,1)+1)/2
    shine=math.exp(-((t-.24)/.11)**2)
    if 233<y<267:
        return (222+int(21*shine),209+int(25*shine),182+int(31*shine))
    return (int(110+76*math.sin(math.pi*t)+54*shine),int(18+23*shine),int(34+32*shine))

def matching(raw, label):
    return [n for n in ET.fromstring(raw).iter("node")
            if any(label in (n.get(k) or "").splitlines() or label in (n.get(k) or "").split(", ")
                   for k in ("text","content-desc")) or label in (n.get("text") or "")]

def await_label(label,timeout=45,enabled=None):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        raw=g.read_ui()
        tree=ET.fromstring(raw)
        parents={c:p for p in tree.iter() for c in p}
        nodes=[n for n in tree.iter("node") if label in (n.get("text") or "") or label in (n.get("content-desc") or "")]
        if enabled is not None:
            actionable=[]
            for n in nodes:
                while n is not None and n.get("clickable")!="true":
                    n=parents.get(n)
                if n is not None and n.get("enabled")==str(enabled).lower(): actionable.append(n)
            nodes=actionable
        if nodes: return raw,nodes
        time.sleep(.5)
    g.snapshot("failure-"+label.replace(" ","-"))
    raise AssertionError("Expected accessible control: "+label)

def click(label,enabled=True):
    _,nodes=await_label(label,enabled=enabled)
    x,y=g.bounds(nodes[0]);g.adb("shell","input","tap",str(x),str(y));time.sleep(.6)

def open_crop(name):
    g.launch_home();g.tap("Tools",bottom=True);g.tap("Crop")
    time.sleep(2);raw=g.read_ui()
    if g.find(raw,"Pick image to start"):g.tap("Pick image to start")
    g.wait_for("Choose an image");g.tap(name);g.tap("Pick",bottom=True)
    await_label("Apply crop")
    g.snapshot("crop-"+name+"-before")

def digest(path):
    return g.adb("shell","sha256sum",path).decode().split()[0]

def angle(expected,tolerance=2):
    stop=time.monotonic()+25
    while time.monotonic()<stop:
        raw=g.read_ui()
        for n in ET.fromstring(raw).iter("node"):
            a=(n.get("text") or "").strip()
            m=re.fullmatch(r"(-?\d+(?:\.\d+)?)[º°]",a)
            if m and abs(float(m.group(1))-expected)<=tolerance: return float(m.group(1))
        time.sleep(.5)
    g.snapshot("angle-unexpected")
    raise AssertionError(f"Native rotation should be {expected}°")

g.adb("shell","pm","grant",g.PKG,"android.permission.READ_MEDIA_IMAGES")
h=write_fixture("StudioQA-Horizon.png",horizon)
s=write_fixture("StudioQA-Subject.png",bottle)
before=[digest(h),digest(s)]
time.sleep(3)
failures=[]
def auto_test():
    open_crop("StudioQA-Horizon.png")
    click("Rotate")
    await_label("Undo",enabled=False)
    click("Auto level")
    # A confidently detected non-zero 8-degree horizon must create actual native rotation history.
    await_label("Undo",timeout=30,enabled=True)
    actual=angle(-8)
    g.snapshot("auto-level-applied")
    click("Undo");await_label("Redo",enabled=True);angle(0,0.2);g.snapshot("auto-level-undo")
    click("Redo");await_label("Undo",enabled=True);angle(actual,.2);g.snapshot("auto-level-redo")
    print("PASS: actual Auto level created reversible native crop rotation",flush=True)
def smart_test():
    open_crop("StudioQA-Subject.png")
    click("Free")
    click("Smart crop")
    # Real local ONNX subject inference must generate an actual changed bitmap, not an overlay.
    await_label("Save",timeout=90,enabled=True)
    g.snapshot("smart-crop-applied")
    click("Undo")
    end=time.monotonic()+25
    while time.monotonic()<end:
        raw=g.read_ui()
        if not g.find(raw,"Save"):break
        time.sleep(.5)
    else: raise AssertionError("Smart crop did not undo actual changed state")
    g.snapshot("smart-crop-undo")
    click("Redo");await_label("Save",enabled=True);g.snapshot("smart-crop-redo")
    print("PASS: actual Smart crop produced a reversible bitmap", flush=True)
for name,test in [("auto-level",auto_test),("smart-crop",smart_test)]:
    try: test()
    except Exception as e:
        failures.append(name)
        print(f"FAILED {name}: {e}",flush=True)
        g.snapshot("failed-"+name)
assert [digest(h),digest(s)]==before,"Crop modified input file"
print("PASS: both fixture inputs unchanged",flush=True)
assert not failures, "Incomplete Crop assist checks: "+", ".join(failures)
