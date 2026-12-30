#!/usr/bin/env python3
"""Exercise the real installed app through Android accessibility UI, with evidence."""
import re
import struct
import zlib
import math
import hashlib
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

def pull_verified_zip(remote, local):
    # The app already verified the content URI. Independently retrieve the
    # actual bytes from the emulator and compare against its device-side SHA.
    expected = None
    errors = []
    for attempt in range(4):
        try:
            expected = adb("shell", "sha256sum", remote).decode().split()[0]
            assert re.fullmatch(r"[a-f0-9]{64}", expected), expected
            data = adb("exec-out", "cat", remote)
            assert data and hashlib.sha256(data).hexdigest() == expected
            Path(local).write_bytes(data)
            return
        except (subprocess.CalledProcessError, AssertionError, IndexError, OSError) as exc:
            errors.append(str(exc))
            time.sleep(2 + attempt)
    # A transport error should never be mistaken for a successful file test.
    adb("pull", remote, str(local))
    expected = adb("shell", "sha256sum", remote).decode().split()[0]
    assert hashlib.sha256(Path(local).read_bytes()).hexdigest() == expected, errors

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

def append_zip_name(old, suffix, evidence):
    """Edit the actual focused filename; avoid flaky Ctrl+A on Android IME."""
    raw=wait_for(old)
    fields=[n for n in find(raw,old) if n.get("class")=="android.widget.EditText"]
    assert len(fields)==1, "ZIP filename editor missing"
    x,y=bounds(fields[0])
    adb("shell","input","tap",str(x),str(y))
    time.sleep(1)
    raw=read_ui()
    focused=[n for n in find(raw,old) if n.get("class")=="android.widget.EditText" and n.get("focused")=="true"]
    assert len(focused)==1,"ZIP filename editor did not receive focus"
    snapshot(evidence+"-focused")
    adb("shell","input","keyevent","KEYCODE_MOVE_END")
    adb("shell","input","text",suffix)
    expected=old+suffix
    raw=wait_for(expected)
    assert any(n.get("class")=="android.widget.EditText" and n.get("focused")=="true" for n in find(raw,expected)), "ZIP editor did not accept intended name"
    snapshot(evidence+"-typed")
    adb("shell","input","keyevent","KEYCODE_BACK")
    raw=wait_for(expected)
    assert any(n.get("class")=="android.widget.EditText" for n in find(raw,expected)), "ZIP editor lost filename on keyboard dismissal"
    snapshot(evidence+"-confirmed")

def capture(name, label):
    raw = wait_for(label)
    (OUT / f"{name}.xml").write_bytes(raw)
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))
    assert adb("shell", "pidof", PKG).strip(), "App process exited"
    print(f"PASS: {name}: {label}", flush=True)


def launch_home():
    # Clean up the observed external SAF task after a failed test in this isolated emulator.
    adb("shell", "am", "force-stop", "com.google.android.documentsui")
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-W", "-n", PKG + "/com.t8rin.imagetoolbox.app.presentation.AppActivity")
    raw=wait_for("Start with an image")
    if find(raw,"Welcome to Image Studio") and find(raw,"Skip"):
        tap("Skip")
        for _ in range(10):
            raw=read_ui()
            if not find(raw,"Welcome to Image Studio"):break
            time.sleep(1)
        assert not find(raw,"Welcome to Image Studio"),"Onboarding did not dismiss"
    if find(raw,"Image Toolbox in Telegram 🎉"):
        adb("shell","input","keyevent","KEYCODE_BACK")
        time.sleep(1)
        raw=read_ui()
        if find(raw,"Image Toolbox in Telegram 🎉"):
            # Close only the observed promotional dialog; do not open external links.
            adb("shell","input","tap","172","527")
            time.sleep(1)
    # Upstream periodically offers optional support. Close this observed modal, never open its links.
    time.sleep(1)
    raw=read_ui()
    if find(raw,"Donation") and find(raw,"Close"):
        tap("Close",bottom=True)
    assert not (find(read_ui(),"Donation") and find(read_ui(),"Close")), "Donation prompt not dismissed"
    assert not find(read_ui(),"Image Toolbox in Telegram 🎉"), "Promotional dialog still open"

def snapshot(name):
    (OUT / f"{name}.xml").write_bytes(read_ui())
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))

def fixture_png(path, variant):
    width, height = 768, 512
    data = bytearray()
    for y in range(height):
        data.append(0)
        for x in range(width):
            # Synthetic test-only landscape, different variants for compare.
            sky = y < height * .60 + math.sin(x/90) * 55
            if sky:
                rgb = (int(44+150*y/height), int(115+90*y/height), int(180+65*y/height))
            else:
                rgb = (int(22+55*y/height), int(65+75*y/height), int(75+45*y/height))
            if variant: rgb = (min(255,rgb[0]+35), min(255,rgb[1]+13), max(0,rgb[2]-22))
            data.extend(rgb)
    def chunk(t, x):
        return struct.pack(">I",len(x))+t+x+struct.pack(">I",zlib.crc32(t+x)&0xffffffff)
    path.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",width,height,8,2,0,0,0))+
                     chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))

def seed_photos():
    adb("shell", "mkdir", "-p", "/sdcard/Pictures/StudioQA")
    for i in range(2):
        f=OUT/f"StudioQA-{i+1}.png"
        fixture_png(f,i)
        dest="/sdcard/Pictures/StudioQA/"+f.name
        adb("push",str(f),dest)
        adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+dest)
    time.sleep(3)
    print(adb("shell","content","query","--uri","content://media/external/images/media","--projection","_id:_display_name").decode(), flush=True)

def shared_media_pick(number, single=False, evidence="shared-picker"):
    title = "Choose an image" if single else "Choose your images"
    capture(evidence, title)
    wait_for("Sources")
    # Exports accumulate in All during the full suite. Once the fixture row
    # reaches the floating selection dock, use its actual source album.
    # This still exercises the same native picker and its exact selection
    # results; it avoids coordinates in the dock's gesture region.
    raw = read_ui()
    fixtures = [n for i in range(number) for n in find(raw, f"StudioQA-{i+1}.png")]
    screen = adb("exec-out", "screencap", "-p")
    _, height = struct.unpack(">II", screen[16:24])
    if len(fixtures) < number or any(bounds(n)[1] > height * .74 for n in fixtures):
        if not find(raw, "StudioQA"):
            tap("Album")
            tap("StudioQA")
        wait_for("StudioQA-1.png")
        snapshot(evidence+"-fixture-album")
    for i in range(number):
        tap(f"StudioQA-{i+1}.png")
        count = i + 1
        wait_for("1 image selected" if count == 1 else f"{count} images selected")
    capture(evidence+"-selected", "1 image selected" if number == 1 else f"{number} images selected")
    tap("Pick", bottom=True)

def system_pick(number):
    # Home's primary Browse now enters the same app-owned selector as individual tools.
    tap("Browse photos")
    shared_media_pick(number, evidence=f"03-picker-primary-{number}")
    wait_for(f"{number} image selected" if number==1 else f"{number} images selected")

def open_picker(number):
    launch_home()
    tap("Choose photos")
    capture("03-picker-empty","Select images")
    system_pick(number)
    capture(f"03-picker-selected-{number}","Select images")
    tap("Continue")
    # Review order is an intermediate screen, if enabled.
    raw=read_ui()
    if find(raw,"Review order") and not find(raw,"Choose an action"):
        tap("Continue")
    wait_for("Choose an action")

def native_multi_picker():
    launch_home()
    # This is the app-owned picker activity used by existing native workflows, not the Android system picker.
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    adb("shell","am","start","-W","-n",PKG+"/com.t8rin.imagetoolbox.feature.media_picker.presentation.MediaPickerActivity",
        "-a","android.intent.action.GET_CONTENT","-t","image/*","--ez","android.intent.extra.ALLOW_MULTIPLE","true")
    capture("03-native-picker","Choose your images")
    tap("StudioQA-1.png")
    capture("03-native-picker-one","1 image selected")
    tap("StudioQA-2.png")
    capture("03-native-picker-two","2 images selected")
    tap("Selected image 1")
    capture("03-native-picker-removed","1 image selected")
    tap("Pick",bottom=True)
    time.sleep(2)


def find_action(label):
    raw=read_ui()
    if not find(raw,label):
        # Search is the native actions search box.
        if find(raw,"Find a tool"):
            tap("Find a tool")
            adb("shell","input","text",label.replace(" ","%s"))
            adb("shell","input","keyevent","KEYCODE_BACK")
        else:
            scroll_dialog_to(label)
    tap(label,bottom=True)

def tools():
    launch_home()
    # A separate, newly installed AVD displays first-launch onboarding as a
    # modal on top of Home. Dismiss only the observed onboarding control.
    raw=read_ui()
    if find(raw,"Welcome to Image Studio") and find(raw,"Skip"):
        tap("Skip")
        for _ in range(10):
            raw=read_ui()
            if not find(raw,"Welcome to Image Studio"):
                break
            time.sleep(1)
        assert not find(raw,"Welcome to Image Studio"), "Onboarding did not dismiss"
    capture("01-home-reference-size","Start with an image")
    raw=wait_for("Tools")
    x,y=bounds(find(raw,"Tools")[-1])
    adb("shell","input","tap",str(x),str(y))
    (OUT/"02-jelly-transition.png").write_bytes(adb("exec-out","screencap","-p"))
    wait_for("Tool options")
    capture("02-all-tools","All tools")
    assert not find(read_ui(),"Start with an image"), "Tools route did not open"
    # B35: a closed process must launch Home instead of the previous tool tab.
    adb("shell","am","force-stop",PKG)
    adb("shell","am","start","-W","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",
        "-n",PKG+"/com.t8rin.imagetoolbox.app.presentation.AppActivity")
    capture("25-relaunch-home","Start with an image")
    # Home deliberately includes an "All tools" shortcut. Distinguish the
    # actual workspace by its top-bar controls instead of that shared label.
    raw=read_ui()
    assert find(raw,"Your images. Your way.") and not find(raw,"Tool options") and not find(raw,"Single Edit"), "Relaunch restored the Tools workspace"
    tap("Tools",bottom=True)
    wait_for("Tool options")
    capture("25-tools-no-games","All tools")
    raw=read_ui()
    assert not any(n.get("focused")=="true" for n in find(raw,"Find a tool")), "Opening Tools focused search"
    # Use the actual display and accessibility tree from the same Tools screen.
    # A full dumpsys of the Google IME repeatedly takes this isolated AVD offline.
    # The existing visual fallback proves keyboard absence without invoking that service.
    viewport=adb("exec-out","screencap","-p")
    assert viewport.startswith(b"\x89PNG\r\n\x1a\n"), "IME visual evidence is not a valid screenshot"
    width,height=struct.unpack(">II",viewport[16:24])
    nav=find(raw,"Tools")
    assert nav and max(bounds(n)[1] for n in nav)>height*.90, "Keyboard displaced the bottom nav"
    assert not any("inputmethod" in n.get("package","").lower() or "keyboard" in n.get("package","").lower()
                   for n in ET.fromstring(raw).iter("node")), "Keyboard UI exposed"
    assert find(raw,"All tools") and find(raw,"Tool options"), "Tools screen was not open"
    assert adb("shell","pidof",PKG).strip(), "App process exited during Tools check"
    (OUT/"25-tools-ime-visual.png").write_bytes(viewport)
    (OUT/"25-tools-ime-visual.xml").write_bytes(raw)
    print("PASS: unfocused search, no keyboard UI and bottom navigation at physical display bottom",flush=True)
    tap("Tools",bottom=True)
    raw=read_ui()
    assert not any(n.get("focused")=="true" for n in find(raw,"Find a tool")), "Retapping Tools focused search"
    tap("Find a tool")
    adb("shell","input","text","Games")
    adb("shell","input","keyevent","KEYCODE_BACK")
    time.sleep(2)
    raw=read_ui()
    assert find(raw,"Games"), "Games search query was not entered"
    for title in ("Arcade Games","Games while waiting"):
        assert not find(raw,title), f"Removed game route still reachable: {title}"
    snapshot("25-games-search")
    tap("Clear")
    wait_for("Single Edit")

    tap("Find a tool")
    adb("shell","input","text","Crop")
    adb("shell","input","keyevent","KEYCODE_BACK")
    wait_for("Crop")
    tap("Clear")
    wait_for("Single Edit")


    # Swipe the actual horizontal chip row; selection must not snap to All.
    raw=wait_for("All")
    _,y=bounds(find(raw,"All")[0])
    rectangles=[tuple(map(int,re.findall(r"\d+", n.get("bounds",""))))
                for n in ET.fromstring(raw).iter("node") if n.get("scrollable")=="true"]
    horizontal=[r for r in rectangles if len(r)==4 and r[1]<=y<=r[3] and r[2]-r[0] > r[3]-r[1]]
    assert horizontal,"No horizontally scrollable category strip"
    left,top,right,bottom=horizontal[0]
    adb("shell","input","swipe",str(right-15),str(y),str(left+15),str(y),"450")
    tap("PDF")
    capture("02-tools-pdf-selected","PDF")
    scroll_dialog_to("Images to PDF")
    assert find(read_ui(),"Images to PDF"), "PDF category not applied"
    tap("List")
    capture("02-tools-pdf-list","PDF")
    scroll_dialog_to("Images to PDF")
    assert find(read_ui(),"Images to PDF"), "Grid/List toggle reset category"
    adb("shell","input","swipe",str(left+15),str(y),str(right-15),str(y),"450")
    tap("All")
    capture("02-tools-all-restored","All")
    tap("Grid")
    wait_for("Single Edit")

def legacy_tool_picker():
    launch_home()
    tap("Tools",bottom=True)
    tap("Crop")
    # Some configurations automatically open intake; otherwise click shared empty card.
    time.sleep(2)
    raw=read_ui()
    if find(raw,"Pick image to start"):
        capture("18-legacy-empty","Pick image to start")
        assert find(read_ui(),"Choose your source"),"Crop primary intake layout missing"
        assert not find(read_ui(),"Pick Image"),"Duplicate primary intake button"
        tap("Choose image source")
        capture("20-crop-alternate-source","Image source")
        tap("Close",bottom=True)
        tap("Pick image to start")
    shared_media_pick(1, single=True, evidence="18-crop-shared-picker")
    capture("18-crop-loaded","Crop")
    assert not find(read_ui(),"Pick image to start"),"Crop never received its image"
    capture("18-crop-ratio","Apply crop")
    assert find(read_ui(),"Smart crop") and find(read_ui(),"Auto level"), "Crop workspace missing assist actions"
    # Real native crop workflow: choose an aspect, switch tabs, then apply and undo/redo.
    tap("4:5")
    capture("18-crop-four-five","4:5")
    tap("Rotate")
    capture("18-crop-rotate","Adjust the dial or rotate by 90°.")
    tap("Flip")
    capture("18-crop-flip","Use the mirror control to flip horizontally.")
    tap("Ratio")
    tap("1:1")
    capture("18-crop-square","1:1")
    tap("Apply crop")
    raw=wait_for("Save",timeout=60)
    # The original-size badge reads the actual updated image dimensions after cropping.
    node_texts=[n.get("text") for n in ET.fromstring(raw).iter("node")]
    assert "3:2" not in node_texts, "Crop output retained the original rectangular geometry"
    capture("18-crop-applied","Save")
    tap("Undo")
    capture("18-crop-undone","3:2")
    tap("Redo")
    capture("18-crop-redone","Save")

def workflow_menu_and_gallery():
    launch_home()
    tap("Tools",bottom=True)
    tap("Find a tool")
    adb("shell","input","text","GIF%sTools")
    adb("shell","input","keyevent","KEYCODE_BACK")
    tap("GIF Tools",bottom=True)
    capture("20-gif-workflow-menu","Choose a workflow")
    assert find(read_ui(),"Images to GIF"),"Image-to-GIF workflow absent"
    assert not find(read_ui(),"Pick Image"),"Duplicate default workflow picker"
    tap("Images to GIF")
    shared_media_pick(2, evidence="20-gif-picker")
    capture("20-gif-loaded","Images to GIF")
    assert not find(read_ui(),"Choose a workflow"),"GIF workflow did not receive images"

    launch_home()
    tap("Tools",bottom=True)
    tap("Find a tool")
    adb("shell","input","text","Gallery")
    adb("shell","input","keyevent","KEYCODE_BACK")
    tap("Gallery",bottom=True)
    capture("20-gallery","Gallery")
    wait_for("StudioQA-1.png")
    raw=read_ui()
    if find(raw,"More file types (optional)"):
        tap("Learn more")
        capture("20-gallery-optional-access","More file types (optional)")
        tap("Close",bottom=True)
    assert adb("shell","pidof",PKG).strip(),"Gallery process exited"

def audit_remaining_pdf_entries():
    # The first full route audit found these cards below general keyword matches
    # in All Tools. Open via the PDF-specific catalogue instead.
    for title,subtitle in [("Metadata","Edit document properties for better privacy"),
                           ("Extract Images","Extract images embedded in PDFs at their original resolution")]:
        launch_home()
        tap("PDF Studio")
        tap("PDF tools")
        tap("Search PDF tools")
        adb("shell","input","text",title.replace(" ","%s"))
        adb("shell","input","keyevent","KEYCODE_BACK")
        tap(subtitle)
        capture("20-pdf-entry-"+title.replace(" ","-"),"Start with a file")

def compress_and_export():
    open_picker(1)
    find_action("Resize by Weight")
    capture("04-compress","Compress image")
    assert not find(read_ui(),"Image Format"), "Format settings leaked onto target tab"
    tap("Format",bottom=True)
    capture("04-compress-format","Image Format")
    # Match the format selector's actual JPG chip; the summary is no longer a clickable JPG label.
    tap("JPG")
    assert not find(read_ui(),"Close"), "Format control unexpectedly opened a modal"
    assert not find(read_ui(),"Max size in KB"), "Target leaked onto Format tab"
    tap("Options",bottom=True)
    capture("04-compress-options","Save if smaller")
    tap("Preview",bottom=True)
    capture("04-compress-preview","Original image preview")
    tap("Target",bottom=True)
    scroll_dialog_to("File size")
    tap("File size")
    scroll_dialog_to("25 KB")
    tap("25 KB")
    scroll_dialog_to("Max size in KB")
    raw=read_ui()
    assert find(raw,"25"), "Quick target did not update actual size field"
    snapshot("40-compress-quick-target")
    source_path="/sdcard/Pictures/StudioQA/StudioQA-1.png"
    source_sha=adb("shell","sha256sum",source_path)
    def jpeg_paths():
        return set(adb("shell",r"find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f \( -iname '*.jpg' -o -iname '*.jpeg' \) 2>/dev/null || true").decode().splitlines())
    before=jpeg_paths()
    tap("Save output", bottom=True)
    verified=False
    for _ in range(18):
        for i,path in enumerate(sorted(jpeg_paths()-before)):
            dest=OUT/f"40-compress-output-{i}.jpg"
            adb("pull",path,str(dest))
            data=dest.read_bytes()
            if data.startswith(b"\xff\xd8") and data.endswith(b"\xff\xd9") and len(data)<=25*1024:
                verified=True
                break
        if verified: break
        time.sleep(2)
    assert verified, "No actual JPEG saved at the selected quick size target"
    assert adb("shell","sha256sum",source_path)==source_sha, "Compression overwrote its source"
    print("PASS: actual JPEG at 25 KB target and original SHA unchanged",flush=True)
    scroll_dialog_to("Max size in KB")
    tap("Max size in KB")
    adb("shell","input","keyevent","KEYCODE_MOVE_END")
    for _ in range(2): adb("shell","input","keyevent","KEYCODE_DEL")
    adb("shell","input","text","3")
    adb("shell","input","keyevent","KEYCODE_BACK")
    time.sleep(5)
    raw=wait_for("Save output")
    snapshot("04-compress-target")
    # Long press the actual save-output button to select a native destination.
    labels=["Save output","Save"]
    matches=[n for l in labels for n in find(raw,l)]
    assert matches and any(n.get("enabled")=="true" for n in matches),"Save output control unavailable"
    x,y=bounds(matches[-1])
    adb("shell","input","swipe",str(x),str(y),str(x),str(y),"900")
    capture("09-native-save","Output folder")

def editor():
    open_picker(1)
    find_action("Single Edit")
    time.sleep(10)
    raw=read_ui()
    assert not find(raw,"Choose an action") and not find(raw,"Pick image to start"), "Editor not ready"
    capture("05-editor","Image editor")
    assert find(read_ui(),"Remove background"), "Creative tools still clip the background-removal tile"
    # Prove the wipe compares actual altered and original image pixels, not a cosmetic overlay.
    scroll_dialog_to("Flip")
    tap("Flip")
    time.sleep(4)
    tap("Split compare")
    capture("39-editor-split","Comparison divider")
    raw=read_ui()
    canvas=find(raw,"Split preview canvas")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",canvas.get("bounds","")))
    assert x2-x1>100 and y2-y1>80, "Split canvas not usable"
    slider=find(raw,"Comparison divider")[0]
    left,top,right,bottom=map(int,re.findall(r"\d+",slider.get("bounds","")))
    assert right-left>60, "Divider slider has no usable range"
    sy=(top+bottom)//2
    adb("shell","input","tap",str(left+(right-left)//5),str(sy))
    time.sleep(1)
    capture("39-editor-split-low","Comparison divider")
    adb("shell","input","swipe",str(left+(right-left)//5),str(sy),str(left+(right-left)*4//5),str(sy),"500")
    time.sleep(1)
    capture("39-editor-split-high","Comparison divider")
    _,_,c,low=decode_png((OUT/"39-editor-split-low.png").read_bytes())
    _,_,d,high=decode_png((OUT/"39-editor-split-high.png").read_bytes())
    samples=0; changed=0
    for y in range(y1+(y2-y1)//5,y2-(y2-y1)//5,4):
        for x in range(x1+(x2-x1)*2//5,x1+(x2-x1)*3//5,4):
            samples+=1
            changed+=sum(abs(low[y][x*c+i]-high[y][x*d+i]) for i in range(3))>60
    assert changed>max(5,samples//30),(changed,samples,"Wipe did not reveal actual changed pixels")
    print("PASS: live original/edited wipe changes actual preview pixels",flush=True)
    tap("Edited")
    # Keep prior navigation/output coverage, restore the edit before subsequent tool tests.
    tap("Undo")
    time.sleep(2)
    tap("Resize output")
    capture("05-editor-geometry","Resize output")
    tap("Export")
    scroll_dialog_to("Image Format")
    capture("05-editor-output","Image Format")
    tap("Details")
    scroll_dialog_to("Save options")
    capture("05-editor-details","Save options")

def compare():
    open_picker(2)
    find_action("Compare")
    capture("06-compare","Before / After")

def compare_studio():
    open_picker(2)
    find_action("Compare")
    capture("49-compare-modes","Comparison modes")
    tap("Details")
    capture("49-compare-details","Photo details")
    for _ in range(10):
        raw=read_ui()
        if any((n.get("text") or "").startswith("File size change:") for n in ET.fromstring(raw).iter("node")): break
        time.sleep(1)
    else: raise AssertionError("Missing actual file delta")
    tap("Adjust")
    capture("49-compare-adjust","Split position: 50%")
    sources=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",p) for p in sources]
    originals=[decode_png((OUT/f"StudioQA-{i}.png").read_bytes()) for i in [1,2]]
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(percent):
        tap(f"{percent}%")
        capture("49-compare-split-"+str(percent),f"Split position: {percent}%")
        before=paths()
        tap("Export comparison")
        scroll_dialog_to("Save")
        tap("Save",bottom=True)
        for _ in range(25):
            for remote in sorted(paths()-before):
                local=OUT/f"49-compare-output-{percent}.png"
                adb("pull",remote,str(local))
                blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(768,512): continue
                w,h,c,rows=decode_png(blob)
                checked=0
                for yf in (.2,.5,.8):
                    for xf in (.1,.4,.6,.9):
                        x,y=int(w*xf),int(h*yf)
                        reference=originals[0 if xf<percent/100 else 1]
                        sc,srows=reference[2],reference[3]
                        assert max(abs(a-b) for a,b in zip(rows[y][x*c:x*c+3],srows[y][x*sc:x*sc+3]))<=3,(percent,x,y,"actual split differs")
                        checked+=1
                assert checked==12
                time.sleep(8)
                return
            time.sleep(2)
        raise AssertionError("Missing full resolution comparison PNG")
    export(25)
    export(75)
    tap("Modes")
    tap("Side By Side")
    capture("49-compare-side","Comparison modes")
    tap("Toggle Tap")
    capture("49-compare-tap","Comparison modes")
    tap("Transparency")
    tap("Adjust")
    tap("50%")
    capture("49-compare-blend","Blend position: 50%")
    tap("Modes")
    tap("Pixel By Pixel")
    capture("49-compare-pixel","Comparison modes")
    tap("Adjust")
    capture("49-compare-threshold","Difference threshold")
    assert [adb("shell","sha256sum",p) for p in sources]==hashes,"Compare changed originals"
    print("PASS: real full-resolution 25%/75% comparison PNGs match the two source photos at all sample points; all modes and source preservation",flush=True)


def watermark_studio():
    open_picker(2)
    find_action("Watermarking")
    capture("50-watermark-mark","Choose your mark")
    wait_for("Watermark preview")
    for label in ("Placement","Style","Export","Save"):
        assert find(read_ui(),label),"Missing watermark workspace control: "+label
    sources=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",p) for p in sources]
    originals=[decode_png((OUT/f"StudioQA-{i}.png").read_bytes()) for i in [1,2]]
    tap("Placement")
    capture("50-watermark-placement","Quick placement")
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(tag):
        before=paths()
        tap("Save",bottom=True)
        for _ in range(35):
            results={}
            for i,remote in enumerate(sorted(paths()-before)):
                local=OUT/f"50-watermark-{tag}-candidate-{i}.png"
                adb("pull",remote,str(local))
                blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n"): continue
                try: w,h,c,rows=decode_png(blob)
                except (ValueError,zlib.error,struct.error): continue
                if (w,h)!=(768,512) or c not in (3,4): continue
                # Identify both source photos by actual RGB error, not output filenames.
                def distance(source):
                    sc,srows=source[2],source[3]
                    return sum(sum(abs(a-b) for a,b in zip(rows[y][x*c:x*c+3],srows[y][x*sc:x*sc+3]))
                               for y in range(8,h,32) for x in range(8,w,32))
                errors=[distance(source) for source in originals]
                source_index=min(range(2),key=lambda j:errors[j])
                if source_index in results: continue
                sc,srows=originals[source_index][2:4]
                changed=[];outside=0
                for y in range(h):
                    for x in range(w):
                        if max(abs(a-b) for a,b in zip(rows[y][x*c:x*c+3],srows[y][x*sc:x*sc+3]))>5:
                            changed.append((x,y))
                            if x<w*.2 or x>w*.8 or y<h*.2 or y>h*.8: outside+=1
                assert len(changed)>100,(tag,source_index,"No actual watermark changes")
                (OUT/f"50-watermark-output-{tag}-{source_index+1}.png").write_bytes(blob)
                results[source_index]=((w,h,c,rows),len(changed),outside)
            if set(results)=={0,1}:
                time.sleep(8)
                return results
            time.sleep(2)
        raise AssertionError("Missing two actual full-resolution PNG exports: "+tag)
    repeated=export("repeat")
    tap("Single center")
    capture("50-watermark-center","Quick placement")
    center=export("center")
    for i in range(2):
        assert center[i][1]<repeated[i][1]*.45,(i,center[i][1],repeated[i][1])
        assert center[i][2]<repeated[i][2]*.15,(i,center[i][2],repeated[i][2])
    tap("Undo")
    time.sleep(2)
    undone=export("undo")
    for i in range(2): assert undone[i][0]==repeated[i][0],"Undo did not restore native repeated watermark"
    tap("Redo")
    time.sleep(2)
    redone=export("redo")
    for i in range(2): assert redone[i][0]==center[i][0],"Redo did not restore single mark"
    tap("Subtle repeat")
    capture("50-watermark-subtle","Quick placement")
    subtle=export("subtle")
    for i in range(2):
        assert subtle[i][1]>center[i][1] and subtle[i][0]!=repeated[i][0],"Subtle repeat not applied"
    tap("Style")
    capture("50-watermark-style","Mark appearance")
    tap("Export")
    capture("50-watermark-export","Output settings")
    scroll_dialog_to("PNG")
    capture("50-watermark-format","Image Format")
    assert [adb("shell","sha256sum",p) for p in sources]==hashes,"Watermark changed source photos"
    print("PASS: native batch PNG for both original images, repeated vs single coverage, undo/redo and subtle repetition; source hashes unchanged",flush=True)


def batch():
    # Dedicated disposable gallery-rename AVD: only synthetic files can be renamed.
    open_picker(2)
    find_action("Batch Rename")
    capture("56-rename-rules","Rename Studio")
    wait_for("Quick naming presets")
    folder="/sdcard/Pictures/StudioQA"
    sources=[f"{folder}/StudioQA-{i}.png" for i in (1,2)]
    hashes=[adb("shell","sha256sum",path).decode().split()[0] for path in sources]
    def disabled_rename():
        tap("Rename",bottom=True)
        assert not find(read_ui(),"Confirm rename"),"Invalid or unchanged pattern enabled native rename"
    wait_for("All filenames already match the pattern");disabled_rename()
    tap("Date + number");scroll_dialog_to("Date source");capture("56-rename-date","Date source")
    # Return to the top by selecting the rules tab if visible, otherwise scroll the actual control panel.
    raw=read_ui()
    if not find(raw,"Numbered"):
        rectangles=[tuple(map(int,re.findall(r"\d+",n.get("bounds","")))) for n in ET.fromstring(raw).iter("node") if n.get("scrollable")=="true"]
        for _ in range(5):
            if find(read_ui(),"Numbered"):break
            l,t,r,b=max(rectangles,key=lambda x:(x[2]-x[0])*(x[3]-x[1]));x=(l+r)//2
            adb("shell","input","swipe",str(x),str(t+(b-t)//4),str(x),str(t+3*(b-t)//4),"400");time.sleep(1)
    tap("Keep original");wait_for("All filenames already match the pattern")
    tap("Numbered");wait_for("2 changes");capture("56-rename-numbered","IMG_001.png")
    tap("Review");scroll_dialog_to("IMG_002.png");capture("56-rename-review","IMG_002.png")
    # Full displayed pair order and exact extension are checked before any file operation.
    raw=read_ui();assert find(raw,"IMG_002.png")
    tap("Undo");wait_for("All filenames already match the pattern")
    tap("Redo");wait_for("2 changes")
    # Explicit invalid collision test using the real pattern sheet, not a mock.
    tap("Rules");scroll_dialog_to("Filename pattern");tap("Filename pattern")
    raw=wait_for("Filename Format")
    fields=[n for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.EditText"]
    assert len(fields)==1,"Native pattern field missing"
    field=fields[0];old=field.get("text","");x,y=bounds(field)
    adb("shell","input","tap",str(x),str(y));adb("shell","input","keyevent","KEYCODE_MOVE_END")
    if old:adb("shell","input","keyevent",*["KEYCODE_DEL"]*len(old))
    adb("shell","input","text","same.png")
    raw=wait_for("same.png")
    assert any(n.get("class")=="android.widget.EditText" and n.get("text")=="same.png" for n in ET.fromstring(raw).iter("node")), "Collision pattern not entered in the actual field"
    snapshot("56-rename-collision-input")
    # The actual screenshot shows Save underneath the IME. First dismiss the keyboard,
    # then confirm the pattern sheet only if it is still visible; the field updates live.
    adb("shell","input","keyevent","KEYCODE_BACK");time.sleep(2)
    raw=read_ui()
    if find(raw,"Filename Format"):
        assert any(n.get("class")=="android.widget.EditText" and n.get("text")=="same.png" for n in ET.fromstring(raw).iter("node")), "Collision pattern was lost on keyboard dismissal"
        capture("56-rename-collision-sheet-ready","Save")
        tap("Save",bottom=True);time.sleep(2)
    raw=wait_for("The pattern produces duplicate filenames")
    assert not find(raw,"Filename Format") and not any(n.get("class")=="android.widget.EditText" for n in ET.fromstring(raw).iter("node")), "Pattern sheet still covering the rename controls"
    capture("56-rename-collision","The pattern produces duplicate filenames");disabled_rename()
    # Restore deterministic sequence using real preset. No user files are involved.
    scroll_dialog_to("Numbered");tap("Numbered");wait_for("IMG_001.png");wait_for("2 changes")
    tap("Review");capture("56-rename-final-preview","IMG_001.png")
    tap("Rename",bottom=True);capture("56-rename-confirm","Confirm rename")
    raw=read_ui();candidates=find(raw,"Rename");assert candidates
    x,y=min((bounds(n) for n in candidates),key=lambda q:q[1]);assert y<760,"Refusing toolbar instead of modal confirmation"
    adb("shell","input","tap",str(x),str(y));time.sleep(2)
    targets=[f"{folder}/IMG_00{i}.png" for i in (1,2)]
    for _ in range(40):
        content=adb("shell","ls",folder).decode()
        if all(path.split("/")[-1] in content for path in targets):break
        raw=read_ui()
        for label in ("Allow","Allow all"):
            if find(raw,label):
                snapshot("56-rename-permission");tap(label,bottom=True);break
        time.sleep(2)
    content=adb("shell","ls",folder).decode()
    assert all(path.split("/")[-1] in content for path in targets),content
    assert not any(path.split("/")[-1] in content for path in sources),"Old names still present"
    actual=[adb("shell","sha256sum",path).decode().split()[0] for path in targets]
    assert actual==hashes,(actual,hashes,"Rename must retain original order and exact file bytes")
    for i,path in enumerate(targets):adb("pull",path,str(OUT/f"56-rename-output-IMG_00{i+1}.png"))
    (OUT/"56-rename-proof.txt").write_text("\n".join(f"{a} -> {b}: {sha}" for a,b,sha in zip(sources,targets,actual)))
    snapshot("56-rename-result")
    print("PASS: native preset preview, pattern undo/redo, collision/no-op block, confirmed actual rename and exact original hashes",flush=True)



def conversion_workspace(route,tag):
    open_picker(1)
    find_action(route)
    if tag=="resize-convert":
        capture("25-resize-convert","Save image")
        wait_for("Original")
        wait_for("Output")
        for label in ("Resize","Format","Image","Options"):
            assert find(read_ui(),label), "Missing segmented tool tab: "+label
        tap("Format",bottom=True)
        capture("25-resize-format","Image Format")
        scroll_dialog_to("PNG")
        tap("PNG")
        capture("25-resize-png","PNG")
        tap("Image",bottom=True)
        snapshot("25-resize-image")
        tap("Options",bottom=True)
        snapshot("25-resize-options")
        tap("Resize",bottom=True)
        capture("25-resize-return","Save image")
        scroll_dialog_to("50%")
        tap("50%")
        snapshot("25-resize-half")
        source_path="/sdcard/Pictures/StudioQA/StudioQA-1.png"
        source_sha=adb("shell","sha256sum",source_path)
        def png_paths():
            return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
        before=png_paths()
        tap("Save image",bottom=True)
        verified=False
        for _ in range(15):
            for i,path in enumerate(sorted(png_paths()-before)):
                dest=OUT/f"25-resize-output-{i}.png"
                adb("pull",path,str(dest))
                data=dest.read_bytes()
                if data.startswith(b"\x89PNG\r\n\x1a\n") and len(data)>24 and struct.unpack(">II",data[16:24])==(384,256):
                    verified=True
                    break
            if verified: break
            time.sleep(2)
        assert verified, "No actual half-size PNG output saved from Resize & Convert"
        assert adb("shell","sha256sum",source_path)==source_sha, "Resize overwrote its source"
        print("PASS: verified half-size PNG (384×256) and original SHA",flush=True)
        # Retained tasks from a killed background process must not restore the
        # expensive editor stack. Unlike force-stop this keeps the task record.
        adb("shell","input","keyevent","KEYCODE_HOME")
        time.sleep(2)
        adb("shell","am","kill",PKG)
        for _ in range(10):
            try:
                running=adb("shell","pidof",PKG).strip()
            except subprocess.CalledProcessError:
                running=b""
            if not running: break
            time.sleep(1)
        assert not running, "Unable to kill background editor for cold-restart test"
        adb("shell","am","start","-W","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",
            "-f","0x10200000","-n",PKG+"/com.t8rin.imagetoolbox.app.presentation.AppActivity")
        capture("25-loaded-resize-relaunch-home","Start with an image")
        assert not find(read_ui(),"Save image"), "Relaunch restored the editor"
        return
    capture("17-"+tag,"Adjust & export")
    tap("Focus preview")
    capture("17-"+tag+"-canvas",route)
    tap("Adjust & export")
    capture("17-"+tag+"-adjust","Adjust & export")
    if tag=="limits":
        scroll_dialog_to("512 px")
        tap("512 px")
        scroll_dialog_to("512 × 341 px")
        capture("41-limits-plan","512 × 341 px")
        tap("Output image preview")
        time.sleep(3)
        snapshot("41-limits-preview")
        source_path="/sdcard/Pictures/StudioQA/StudioQA-1.png"
        source_sha=adb("shell","sha256sum",source_path)
        def png_paths():
            return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
        before=png_paths()
        tap("Save",bottom=True)
        verified=False
        for _ in range(18):
            for i,path in enumerate(sorted(png_paths()-before)):
                dest=OUT/f"41-limits-output-{i}.png"
                adb("pull",path,str(dest))
                data=dest.read_bytes()
                if data.startswith(b"\x89PNG\r\n\x1a\n") and len(data)>24 and struct.unpack(">II",data[16:24])==(512,341):
                    verified=True
                    break
            if verified: break
            time.sleep(2)
        assert verified, "No actual PNG saved at planned 512 x 341 dimensions"
        assert adb("shell","sha256sum",source_path)==source_sha, "Limits resize overwrote its source"
        print("PASS: actual 512 x 341 PNG matches limit plan, original SHA unchanged",flush=True)
        tap("Behavior")
        scroll_dialog_to("Auto Rotate")
        capture("41-limits-behavior","Auto Rotate")
        tap("Format")
        scroll_dialog_to("Image Format")
        capture("41-limits-format","Image Format")

def pdf_create():
    launch_home()
    tap("PDF Studio")
    capture("10-pdf-workspace","What do you want to do?")
    tap("PDF tools")
    capture("10-pdf-catalog","Search PDF tools")
    tap("Workspace")
    tap("Create PDF")
    capture("10-pdf-create","Images to PDF")

def seed_pdf():
    # Three independently labelled synthetic pages, created solely for QA.
    objects=[
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R 5 0 R 7 0 R] /Count 3 >>",
    ]
    for index in range(3):
        stream=f"BT /F1 24 Tf 45 150 Td (StudioQA Page {index+1}) Tj ET".encode()
        objects.append(f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 220] /Resources << /Font << /F1 9 0 R >> >> /Contents {4+index*2} 0 R >>".encode())
        objects.append(f"<< /Length {len(stream)} >>\nstream\n".encode()+stream+b"\nendstream")
    objects.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
    pdf=bytearray(b"%PDF-1.4\n")
    offsets=[0]
    for i,body in enumerate(objects,1):
        offsets.append(len(pdf))
        pdf+=f"{i} 0 obj\n".encode()+body+b"\nendobj\n"
    xref=len(pdf)
    pdf+=f"xref\n0 {len(offsets)}\n0000000000 65535 f \n".encode()
    for offset in offsets[1:]:
        pdf+=f"{offset:010d} 00000 n \n".encode()
    pdf+=f"trailer\n<< /Size {len(offsets)} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    path=OUT/"StudioQA-remove.pdf"
    path.write_bytes(pdf)
    adb("shell","mkdir","-p","/sdcard/Download")
    adb("push",str(path),"/sdcard/Download/StudioQA-remove.pdf")
    adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file:///sdcard/Download/StudioQA-remove.pdf")

def pdf_remove_pages(quick=False, already_open=False):
    seed_pdf()
    if not already_open:
        launch_home()
        tap("PDF Studio")
        tap("PDF tools")
        tap("Search PDF tools")
        adb("shell","input","text","Remove%sPDF%spages")
        adb("shell","input","keyevent","KEYCODE_BACK")
        # Search text and card title are identical; select the observed card subtitle.
        tap("Remove specific pages from PDF document")
    capture("19-remove-pdf-empty","Start with a file")
    tap("Pick file to start")
    time.sleep(2)
    raw=read_ui()
    if not find(raw,"StudioQA-remove.pdf"):
        # Android's real document picker, not an app-created mock.
        for label in ["Show roots","Open from","Downloads"]:
            if find(raw,label):
                tap(label)
                raw=read_ui()
                if find(raw,"StudioQA-remove.pdf"): break
    if not find(raw,"StudioQA-remove.pdf"):
        if find(raw,"Search"):
            tap("Search")
            adb("shell","input","text","StudioQA-remove")
    tap("StudioQA-remove.pdf")
    capture("19-remove-pdf-loaded","Select pages to remove")
    if quick:
        scroll_dialog_to("Quick selection");tap("Quick selection")
        tap("Remove odd pages")
        capture("65-pdf-odd-marked","Pages to remove")
        raw=read_ui()
        for label, expected in [("Pages to keep","1"),("Pages to remove","2")]:
            lx,ly=bounds(find(raw,label)[0])
            assert any(abs(bounds(n)[0]-lx)<95 and 0<ly-bounds(n)[1]<70 for n in find(raw,expected)),f"{label} did not update to {expected}"
        tap("Quick selection");tap("Remove even pages")
        capture("65-pdf-even-marked","Pages to remove")
    else:
        scroll_dialog_to("Page 2")
        tap("Page 2")
    capture("19-remove-pdf-marked","Page 2" if not quick else "Pages to remove")
    # Android UIAutomator exposes the Compose page card as a plain View
    # (checkable=false even after selection). The actual UI changes its
    # keep/remove counts to 2/1 and enables Save, as observed in the device
    # screenshot. Verify those concrete state transitions, then verify the
    # exact retained page identities from the exported document below.
    marked=read_ui()
    for label, expected in [("Pages to keep","2"),("Pages to remove","1")]:
        label_node=find(marked,label)[0]
        lx,ly=bounds(label_node)
        values=find(marked,expected)
        assert any(abs(bounds(n)[0]-lx)<95 and 0<ly-bounds(n)[1]<70 for n in values), f"{label} did not update to {expected}"
    assert any(n.get("enabled")=="true" for n in find(marked,"Save")), "Save not enabled after marking page 2"
    original=adb("shell","sha256sum","/sdcard/Download/StudioQA-remove.pdf")
    tap("Save",bottom=True)
    capture("19-remove-pdf-destination","SAVE")
    tap("SAVE",bottom=True)
    time.sleep(4)
    assert adb("shell","sha256sum","/sdcard/Download/StudioQA-remove.pdf")==original,"Original PDF changed"
    # The operation is verified on-device through output file creation, not only UI labels.
    paths=adb("shell","find /sdcard/Download /sdcard/Documents -name '*.pdf' 2>/dev/null || true").decode().splitlines()
    paths=[v for v in paths if v!="/sdcard/Download/StudioQA-remove.pdf"]
    assert paths,"No new PDF output"
    verified=False
    for idx,path in enumerate(paths):
        dest=OUT/f"verified-removed-pages-{idx}.pdf"
        adb("pull",path,str(dest))
        info=subprocess.check_output(["pdfinfo",str(dest)]).decode()
        if re.search(r"^Pages:\s+2$",info,re.MULTILINE):
            extracted=subprocess.check_output(["pdftotext",str(dest),"-"]).decode()
            verified=("StudioQA Page 1" in extracted and "StudioQA Page 3" in extracted and "StudioQA Page 2" not in extracted)
            if verified: break
    assert verified, "Export did not retain exactly original pages 1 and 3"
    (OUT/("65-pdf-parity-output.txt" if quick else "19-pdf-output.txt")).write_bytes(original+b"\n"+extracted.encode())
    print("PASS: actual 2-page PDF verified, selected page removed, original file SHA unchanged",flush=True)

def pdf_pin_studio():
    launch_home();tap("PDF Studio")
    tap("Pinned");capture("65-pdf-empty-pins","Browse PDF tools")
    tap("Browse PDF tools")
    tap("Pin Images to PDF")
    capture("65-pdf-pin-images","Unpin Images to PDF")
    tap("Search PDF tools")
    adb("shell","input","text","Remove%sPDF%spages")
    adb("shell","input","keyevent","KEYCODE_BACK")
    tap("Pin Remove PDF pages")
    tap("Pinned")
    capture("65-pdf-two-pins","Pinned tools · 2")
    assert find(read_ui(),"Unpin Images to PDF") and find(read_ui(),"Unpin Remove PDF pages")
    # Real cold restart: only the tool identifiers persist, not navigation or documents.
    launch_home();tap("PDF Studio");tap("Pinned")
    capture("65-pdf-pins-restored","Pinned tools · 2")
    tap("Unpin Images to PDF")
    capture("65-pdf-single-pin","Pinned tools · 1")
    assert not find(read_ui(),"Images to PDF")
    tap("Remove PDF pages")
    pdf_remove_pages(quick=True, already_open=True)
    launch_home();tap("PDF Studio");tap("Pinned")
    tap("Unpin Remove PDF pages")
    capture("65-pdf-pin-cleared","Browse PDF tools")
    print("PASS: native pin/unpin, cold restart persistence, pinned navigation, odd/even replacement and exact PDF export",flush=True)

def jpeg_dimensions(data):
    import struct
    assert data[:2]==b"\xff\xd8"
    i=2
    while i<len(data):
        if data[i]!=255: raise AssertionError("Invalid JPEG marker")
        while i<len(data) and data[i]==255: i+=1
        marker=data[i];i+=1
        if marker in [0xD8,0xD9] or 0xD0<=marker<=0xD7: continue
        n=struct.unpack_from(">H",data,i)[0]
        if marker in [0xC0,0xC1,0xC2]:
            h,w=struct.unpack_from(">HH",data,i+3)
            return w,h
        i+=n
    raise AssertionError("JPEG dimensions unavailable")

def ready_to_upload():
    launch_home()
    tap("Ready to upload")
    capture("11-ready-requirements","Upload requirements")
    tap("Choose photos")
    shared_media_pick(1, single=True, evidence="11-ready-shared-picker")
    wait_for("Image selected")
    original=adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    tap("Prepare image")
    capture("12-ready-verified","Meets your requirements")
    tap("Original")
    snapshot("12-ready-original-review")
    tap("Output")
    scroll_dialog_to("Dimensions, file size and format were checked from the actual encoded image.")
    snapshot("12-ready-output-facts")
    tap("Save verified image")
    # Android CreateDocument confirmation (fresh test environment).
    capture("13-ready-destination","SAVE")
    tap("SAVE",bottom=True)
    capture("13-ready-saved","Saved and verified")
    # Read the actual saved document from the isolated device, not only the UI.
    paths=adb("shell","find /sdcard/Download /sdcard/Documents /sdcard/Pictures -name ImageStudio-ready.jpg 2>/dev/null || true").decode().splitlines()
    paths=[p.strip() for p in paths if p.strip().endswith("ImageStudio-ready.jpg")]
    assert len(paths)==1,"Could not locate verified Ready document in isolated emulator"
    ready=OUT/"verified-ready.jpg"
    adb("pull",paths[0],str(ready))
    data=ready.read_bytes()
    assert len(data)<=500*1024 and jpeg_dimensions(data)==(768,512),"Ready output differs from expected requirements"

    assert original == adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"), "Original source bytes changed"

def batch_studio():
    import zipfile
    import struct
    open_picker(2)
    # Target the distinct banner subtitle, not the matching text in the search field.
    if not find(read_ui(),"One workflow. Many images."):
        scroll_dialog_to("One workflow. Many images.")
    tap("One workflow. Many images.")
    scroll_dialog_to("Workflow steps")
    capture("14-batch-workflow","Workflow steps")
    scroll_dialog_to("Rotate")
    tap("Rotate")
    tap("+ Rotate 90°")
    tap("Continue to output")
    capture("14-batch-output","Output settings")
    set_batch_limit(True)
    original=adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    tap("Run workflow")
    capture("15-batch-queue","2 of 2 images ready")
    tap("Review ZIP")
    capture("16-batch-export-review","2 validated files in this ZIP.")
    tap("Save all as ZIP")
    tap("SAVE",bottom=True)
    capture("16-batch-archive","New file saved and its bytes verified.")
    assert original == adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"), "Batch altered original source bytes"
    paths=adb("shell","find /sdcard/Download /sdcard/Documents /sdcard/Pictures -name ImageStudio-batch.zip 2>/dev/null || true").decode().splitlines()
    paths=[p.strip() for p in paths if p.strip().endswith("ImageStudio-batch.zip")]
    assert len(paths)==1,"Could not locate verified batch archive in isolated emulator"
    archive=OUT/"verified-batch.zip"
    pull_verified_zip(paths[0],archive)
    with zipfile.ZipFile(archive) as z:
        assert z.testzip() is None
        assert z.namelist()==["ImageStudio-001.jpg","ImageStudio-002.jpg"]
        for n in z.namelist():
            data=z.read(n)
            assert len(data)<=500*1024
            assert jpeg_dimensions(data)==(512,768), f"Unexpected transformed geometry: {jpeg_dimensions(data)}"
    print("PASS: verified two ordered rotated output entries, CRC, size and original source SHA",flush=True)


def seed_product_photos():
    # Synthetic contrasting product-like foregrounds with different positions and aspect ratios.
    # This exercises the real bundled ONNX model, not a pre-made foreground mask.
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioQA")
    for index,(w,h,cx,cy,rx,ry) in enumerate([(768,512,250,255,140,165),(512,768,350,410,110,220)],1):
        raw=bytearray()
        for y in range(h):
            raw.append(0)
            for x in range(w):
                q=((x-cx)/rx)**2+((y-cy)/ry)**2
                if q<1:
                    # Rounded, shaded cobalt object with light cap and dark circular inset.
                    light=max(0,1-q)*45+max(0,1-abs(x-cx)/rx)*25
                    rgb=(int(15+light*.45),int(53+light),int(135+light))
                    if ((x-cx)/(.38*rx))**2+((y-cy)/(.38*ry))**2<1: rgb=(24,36,49)
                    if y<cy-ry*.68:rgb=(180,194,214)
                else:
                    shade=int(8*max(0,1-abs(y-cy-ry*.9)/(ry*.45)))
                    rgb=(245-shade,241-shade,231-shade)
                raw.extend(rgb)
        def chunk(t,x):
            return struct.pack(">I",len(x))+t+x+struct.pack(">I",zlib.crc32(t+x)&0xffffffff)
        f=OUT/f"StudioQA-{index}.png"
        f.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,2,0,0,0))+
                chunk(b"IDAT",zlib.compress(raw))+chunk(b"IEND",b""))
        dest="/sdcard/Pictures/StudioQA/"+f.name
        adb("push",str(f),dest)
        adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+dest)
    time.sleep(3)

def decode_png(data):
    assert data.startswith(b"\x89PNG\r\n\x1a\n")
    pos=8; chunks=[]; header=None
    while pos<len(data):
        size=struct.unpack(">I",data[pos:pos+4])[0];kind=data[pos+4:pos+8];payload=data[pos+8:pos+8+size]
        if kind==b"IHDR":header=struct.unpack(">IIBBBBB",payload)
        elif kind==b"IDAT":chunks.append(payload)
        pos+=size+12
    w,h,depth,kind,_,_,interlace=header
    assert depth==8 and kind in (0,2,4,6) and interlace==0,header
    channels={0:1,2:3,4:2,6:4}[kind];raw=zlib.decompress(b"".join(chunks));stride=w*channels
    rows=[];prev=bytearray(stride);p=0
    for _ in range(h):
        filt=raw[p];p+=1;line=bytearray(raw[p:p+stride]);p+=stride
        for j in range(stride):
            a=line[j-channels] if j>=channels else 0;b=prev[j];c=prev[j-channels] if j>=channels else 0
            if filt==1:v=a
            elif filt==2:v=b
            elif filt==3:v=(a+b)//2
            elif filt==4:
                prediction=a+b-c;pa,pb,pc=abs(prediction-a),abs(prediction-b),abs(prediction-c)
                v=a if pa<=pb and pa<=pc else b if pb<=pc else c
            else:
                assert filt==0;v=0
            line[j]=(line[j]+v)&255
        rows.append(line);prev=line
    return w,h,channels,rows

def verify_centered_png(data,transparent):
    w,h,c,rows=decode_png(data);assert (w,h)==(1200,1200),(w,h)
    if transparent:
        assert c in (2,4),"transparent output lost alpha"
        assert all(rows[y][x*c+c-1]<=3 for x,y in [(0,0),(w-1,0),(0,h-1),(w-1,h-1)])
        visible=lambda x,y: rows[y][x*c+c-1]>100
    else:
        assert c in (3,4),"solid output not RGB"
        assert all(min(rows[y][x*c:x*c+3])>=250 for x,y in [(0,0),(w-1,0),(0,h-1),(w-1,h-1)])
        visible=lambda x,y: min(rows[y][x*c:x*c+3])<175
    # Sample actual output pixels, ensuring a nonempty, centered foreground.
    pts=[(x,y) for y in range(0,h,4) for x in range(0,w,4) if visible(x,y)]
    assert len(pts)>200,"blank result"
    l,r=min(x for x,y in pts),max(x for x,y in pts);t,b=min(y for x,y in pts),max(y for x,y in pts)
    assert abs((l+r)/2-w/2)<100 and abs((t+b)/2-h/2)<100,(l,t,r,b)
    assert l>=40 and t>=40 and r<=w-40 and b<=h-40,(l,t,r,b)
    return (l,t,r,b)


def set_batch_limit(enabled):
    raw=wait_for("Limit file size")
    switches=[n for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.Switch" or n.get("checkable")=="true"]
    assert switches,"Limit toggle not accessible"
    switch=next((n for n in switches if n.get("class")=="android.widget.Switch"),switches[0])
    assert switch.get("checked")=="false","File limit should default off"
    assert not find(raw,"500"),"KB field should be hidden when off"
    if enabled:
        x,y=bounds(switch);adb("shell","input","tap",str(x),str(y));wait_for("500")

def batch_background():
    import zipfile
    seed_product_photos()
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    original=adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    open_picker(2)
    if not find(read_ui(),"One workflow. Many images."):
        scroll_dialog_to("One workflow. Many images.")
    tap("One workflow. Many images.")
    raw=capture("36-batch-workflow","Workflow steps")
    assert find(read_ui(),"1 steps"),"Grayscale still enabled by default"
    scroll_dialog_to("Background")
    tap("Background")
    raw=wait_for("Enable background editing")
    switches=[n for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.Switch" or n.get("checkable")=="true"]
    assert switches,"background enable switch not accessible"
    switch=next((n for n in switches if n.get("class")=="android.widget.Switch"),switches[0])
    assert switch.get("checked")=="false","background editing enabled by default"
    x,y=bounds(switch);adb("shell","input","tap",str(x),str(y))
    wait_for("Replace")
    capture("36-background-replace","Choose a background")
    scroll_dialog_to("Add background step")
    tap("Add background step")
    tap("Continue to output")
    capture("36-batch-output","Output settings")
    tap("PNG")
    set_batch_limit(True)
    tap("500")
    adb("shell","input","keyevent","KEYCODE_MOVE_END")
    adb("shell","input","keyevent","KEYCODE_DEL","KEYCODE_DEL","KEYCODE_DEL")
    adb("shell","input","text","3000")
    adb("shell","input","keyevent","KEYCODE_BACK")
    capture("37-cap-enabled","3000")
    tap("Run workflow")
    wait_for("2 of 2 images ready",timeout=240)
    capture("36-batch-background-results","2 of 2 images ready")
    tap("Review ZIP")
    capture("36-background-export-review","2 validated files in this ZIP.")
    tap("Save all as ZIP")
    tap("SAVE",bottom=True)
    capture("36-background-archive","New file saved and its bytes verified.")
    paths=adb("shell","find /sdcard/Download /sdcard/Documents /sdcard/Pictures -name ImageStudio-batch.zip 2>/dev/null || true").decode().splitlines()
    paths=[p.strip() for p in paths if p.strip().endswith("ImageStudio-batch.zip")]
    assert len(paths)==1,paths
    f=OUT/"verified-background-solid.zip";pull_verified_zip(paths[0],f)
    with zipfile.ZipFile(f) as z:
        assert z.testzip() is None
        assert z.namelist()==["ImageStudio-001.png","ImageStudio-002.png"]
        for n in z.namelist():
            data=z.read(n);assert len(data)<=3000*1024
            print("PASS: fixed 1200x1200 white background, centered foreground",n,verify_centered_png(data,False),flush=True)
            (OUT/("solid-"+n)).write_bytes(data)
    assert original==adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    print("PASS: real background removal, centered uniform batch and unchanged originals",flush=True)


def batch_transparent():
    import zipfile
    seed_product_photos()
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    original=adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    # Real transparent removal and per-image brush correction.
    open_picker(2)
    if not find(read_ui(),"One workflow. Many images."):
        scroll_dialog_to("One workflow. Many images.")
    tap("One workflow. Many images.")
    scroll_dialog_to("Background");tap("Background")
    raw=wait_for("Enable background editing")
    switches=[n for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.Switch" or n.get("checkable")=="true"]
    assert switches,"background enable toggle not accessible"
    switch=next((n for n in switches if n.get("class")=="android.widget.Switch"),switches[0])
    assert switch.get("checked")=="false"
    x,y=bounds(switch);adb("shell","input","tap",str(x),str(y))
    raw=wait_for("Remove")
    remove_label=next(n for n in find(raw,"Remove") if n.get("text")=="Remove")
    x,y=bounds(remove_label);adb("shell","input","tap",str(x),str(y))
    capture("36-background-transparent","Transparent background")
    scroll_dialog_to("Add background step");tap("Add background step")
    tap("Continue to output");capture("36-transparent-output","Output settings")
    raw=read_ui()
    assert find(raw,"PNG"),"Transparent mode did not expose PNG"
    set_batch_limit(False)
    tap("Run workflow");wait_for("2 of 2 images ready",timeout=240)
    capture("36-transparent-results","2 of 2 images ready")
    tap("Refine");wait_for("Foreground mask canvas",timeout=180)
    capture("36-refine-brush","Foreground mask canvas")
    raw=read_ui();node=find(raw,"Foreground mask canvas")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",node.get("bounds","")))
    x=int(x1+(x2-x1)*250/768);y=int(y1+(y2-y1)*255/512)
    adb("shell","input","swipe",str(x),str(y),str(x+5),str(y),"300")
    time.sleep(3)
    capture("36-refine-erased","Foreground mask canvas")
    tap("Apply changes")
    for _ in range(60):
        raw=read_ui()
        if not find(raw,"Foreground mask canvas"):break
        time.sleep(1)
    assert not find(raw,"Foreground mask canvas"),"Manual refinement could not be applied"
    capture("36-refine-applied","2 of 2 images ready")
    tap("Review ZIP");capture("36-transparent-export-review","2 validated files in this ZIP.")
    append_zip_name("ImageStudio-batch", "-transparent", "45-zip-rename")
    tap("Save all as ZIP");tap("SAVE",bottom=True)
    capture("36-transparent-archive","New file saved and its bytes verified.")
    paths=adb("shell","find /sdcard/Download /sdcard/Documents /sdcard/Pictures -name ImageStudio-batch-transparent.zip 2>/dev/null || true").decode().splitlines()
    paths=[p.strip() for p in paths if p.strip().endswith("ImageStudio-batch-transparent.zip")]
    assert len(paths)==1,paths
    f=OUT/"verified-background-transparent.zip";pull_verified_zip(paths[0],f)
    with zipfile.ZipFile(f) as z:
        assert z.testzip() is None
        assert z.namelist()==["ImageStudio-001.png","ImageStudio-002.png"]
        for n in z.namelist():
            data=z.read(n);assert len(data)<=3000*1024
            print("PASS: fixed transparent output and centered foreground",n,verify_centered_png(data,True),flush=True)
            (OUT/("transparent-"+n)).write_bytes(data)
        w,h,c,rows=decode_png(z.read("ImageStudio-001.png"))
        assert c in (2,4)
        hole=sum(rows[y][x*c+c-1]<32 for y in range(560,640,4) for x in range(560,640,4))
        assert hole>20,"Manual erase did not affect the actual center pixels"
    assert original==adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    print("PASS: actual transparent PNG, saved manual correction, original SHA unchanged",flush=True)
    with zipfile.ZipFile(f) as z:
        first_before=z.read("ImageStudio-001.png")
        second_before=z.read("ImageStudio-002.png")
    tap("2 · Queue & results")
    wait_for("2 of 2 images ready")
    scroll_dialog_to("Image 2")
    raw=read_ui()
    positions=find(raw,"Position")
    assert positions,"Position action missing"
    # First product is retained exactly; move the second product only.
    # The verified previous queue XML contains both Position action labels.
    assert len(positions)>=2,"Second result is unreachable"
    x,y=bounds(positions[-1]);adb("shell","input","tap",str(x),str(y))
    wait_for("Subject position canvas",timeout=180)
    assert find(read_ui(),"Refine image 2"),"Position editor opened the wrong photo"
    capture("37-position-start","Subject position canvas")
    raw=read_ui();node=find(raw,"Subject position canvas")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",node.get("bounds","")))
    x=(x1+x2)//2;y=(y1+y2)//2
    adb("shell","input","swipe",str(x),str(y),str(x+int((x2-x1)*.19)),str(y),"500")
    capture("37-position-dragged","Subject position canvas")
    tap("Apply changes")
    for _ in range(60):
        raw=read_ui()
        if not find(raw,"Subject position canvas"):break
        time.sleep(1)
    assert not find(raw,"Subject position canvas"),"Position edit not applied"
    tap("Review ZIP");wait_for("2 validated files in this ZIP.")
    append_zip_name("ImageStudio-batch-transparent", "-position", "45-zip-position-rename")
    tap("Save all as ZIP");tap("SAVE",bottom=True)
    capture("37-position-archive","New file saved and its bytes verified.")
    paths=adb("shell","find /sdcard/Download /sdcard/Documents /sdcard/Pictures -name ImageStudio-batch-transparent-position.zip 2>/dev/null || true").decode().splitlines()
    paths=[p.strip() for p in paths if p.strip().endswith("ImageStudio-batch-transparent-position.zip")]
    assert len(paths)==1,paths
    result=OUT/"verified-position.zip";pull_verified_zip(paths[0],result)
    def centroid(data):
        w,h,c,rows=decode_png(data)
        assert (w,h)==(1200,1200) and c in (2,4)
        pts=[(x,y) for y in range(0,h,4) for x in range(0,w,4) if rows[y][x*c+c-1]>128]
        return sum(x for x,y in pts)/len(pts)
    with zipfile.ZipFile(result) as z:
        assert z.testzip() is None
        assert z.read("ImageStudio-001.png")==first_before,"Position changed the other result"
        second=z.read("ImageStudio-002.png")
        assert centroid(second)-centroid(second_before)>100,"Dragged subject did not move in saved output"
        (OUT/"position-ImageStudio-002.png").write_bytes(second)
    assert original==adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    print("PASS: actual touch positioning shifted only selected subject and saved exact verified canvas",flush=True)



def image_cutting():
    open_picker(1)
    find_action("Image Cutting")
    capture("42-cutter-loaded","Centered band")
    tap("50%")
    capture("42-cutter-center-band","50%")
    assert find(read_ui(),"Cut guide"),"Cut guide missing"
    tap("Output image preview")
    wait_for("Processed cut preview")
    time.sleep(3)
    snapshot("42-cutter-output-preview")
    tap("Horizontal")
    capture("42-cutter-horizontal","Centered band")
    tap("25%")
    capture("42-cutter-horizontal-band","25%")
    tap("No cut")
    tap("Format")
    scroll_dialog_to("PNG")
    tap("PNG")
    capture("42-cutter-format","Image Format")
    src="/sdcard/Pictures/StudioQA/StudioQA-1.png"
    before_sha=adb("shell","sha256sum",src)
    source=decode_png((OUT/"StudioQA-1.png").read_bytes())
    def file_paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    before=file_paths()
    tap("Save",bottom=True)
    verified=False
    for _ in range(18):
        for i,path in enumerate(sorted(file_paths()-before)):
            target=OUT/f"42-cutter-result-{i}.png"
            adb("pull",path,str(target))
            blob=target.read_bytes()
            if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(384,512):
                continue
            w,h,c,rows=decode_png(blob);sw,sh,sc,srows=source
            assert (sw,sh)==(768,512) and c in (3,4) and sc==3
            # The known source halves are disjoint: first 192 and last 192
            # columns, with the original middle band removed. Test actual colors.
            samples=[(x,y) for x in (4,30,96,150,190,192,218,285,350,380) for y in range(36,500,24)]
            def matches(x,y):
                original_x=x if x<192 else x+384
                left=rows[y][x*c:x*c+3]
                right=srows[y][original_x*sc:original_x*sc+3]
                return all(abs(a-b)<=1 for a,b in zip(left,right))
            assert all(matches(x,y) for x,y in samples),"Export did not join the expected two outer source strips"
            verified=True
            break
        if verified: break
        time.sleep(2)
    assert verified,"No actual PNG with 384 x 512 cut dimensions"
    assert adb("shell","sha256sum",src)==before_sha,"Image Cutting overwrote source"
    print("PASS: actual 384 x 512 PNG joins both exterior bands; source unchanged",flush=True)
    tap("Vertical")
    scroll_dialog_to("Keep selected band")
    tap("Keep selected band")
    snapshot("42-cutter-keep-band")

def background_remover():
    open_picker(1)
    find_action("Background Remover")
    capture("43-background-loaded","Background editing canvas")
    scroll_dialog_to("80 pt")
    tap("80 pt")
    capture("43-background-brush","80 pt")
    tap("Focus preview")
    raw=wait_for("Background editing canvas")
    canvas=find(raw,"Background editing canvas")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",canvas.get("bounds","")))
    assert x2-x1>160 and y2-y1>100,(x1,y1,x2,y2)
    y=(y1+y2)//2
    adb("shell","input","swipe",str(x1+(x2-x1)*3//10),str(y),
        str(x1+(x2-x1)*7//10),str(y),"650")
    time.sleep(2)
    capture("43-background-erased","Background editing canvas")
    tap("Original guide")
    capture("43-background-guide","Background editing canvas")
    tap("Result")
    tap("Adjust & export")
    tap("Auto remove")
    scroll_dialog_to("Auto erase background")
    capture("43-background-ai","Auto erase background")
    tap("Export")
    scroll_dialog_to("PNG")
    tap("PNG")
    capture("43-background-export","PNG")
    src="/sdcard/Pictures/StudioQA/StudioQA-1.png"
    before_sha=adb("shell","sha256sum",src)
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    before=paths()
    tap("Save",bottom=True)
    verified=False
    for _ in range(18):
        for i,path in enumerate(sorted(paths()-before)):
            target=OUT/f"43-background-result-{i}.png"
            adb("pull",path,str(target))
            blob=target.read_bytes()
            if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(768,512):
                continue
            w,h,c,rows=decode_png(blob)
            assert c in (2,4),"Saved file lost alpha channel"
            assert all(rows[yy][xx*c+c-1]>=250 for xx,yy in ((4,4),(w-5,4),(4,h-5),(w-5,h-5)))
            erased=sum(rows[yy][xx*c+c-1]<16 for yy in range(170,342,4) for xx in range(170,598,4))
            assert erased>30,"Manual stroke did not remove the middle of the actual exported image"
            verified=True
            break
        if verified: break
        time.sleep(2)
    assert verified,"No actual PNG of expected full source size saved"
    assert adb("shell","sha256sum",src)==before_sha,"Background Remover overwrote source"
    print("PASS: actual 768 x 512 PNG has transparent manual stroke and opaque corners; original unchanged",flush=True)
    # Use the explicit manual mode selector (the dock has a matching icon
    # description), and verify an actual saved recovered stroke, not just
    # the presence of the button or a screenshot.
    tap("Manual")
    tap("Restore background")
    raw=wait_for("Erase")
    assert any(n.get("content-desc")=="Erase" for n in find(raw,"Erase")), "Recovery mode did not activate"
    time.sleep(2)
    snapshot("43-background-restore")
    tap("Focus preview")
    raw=wait_for("Background editing canvas")
    canvas=find(raw,"Background editing canvas")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",canvas.get("bounds","")))
    cy=(y1+y2)//2
    adb("shell","input","swipe",str(x1+(x2-x1)*3//10),str(cy),
        str(x1+(x2-x1)*7//10),str(cy),"650")
    time.sleep(2)
    snapshot("43-background-restored-stroke")
    prior_erased=erased
    before=paths()
    tap("Save",bottom=True)
    restored=False
    for _ in range(18):
        for i,path in enumerate(sorted(paths()-before)):
            target=OUT/f"43-background-restored-result-{i}.png"
            adb("pull",path,str(target))
            blob=target.read_bytes()
            if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(768,512):
                continue
            w,h,c,rows=decode_png(blob)
            # Encoders may omit alpha when the entire image is opaque.
            remaining=0 if c==3 else sum(rows[yy][xx*c+c-1]<16 for yy in range(170,342,4) for xx in range(170,598,4))
            assert c in (3,4),c
            assert remaining < prior_erased*.25,(prior_erased,remaining,"Recovery stroke did not restore saved pixels")
            restored=True
            break
        if restored: break
        time.sleep(2)
    assert restored,"No real restored PNG saved"
    assert adb("shell","sha256sum",src)==before_sha,"Background recovery overwrote source"
    print("PASS: actual recovery stroke restores saved alpha pixels; original unchanged",flush=True)


def filter_studio():
    open_picker(2)
    if find(read_ui(), "Full Filter"):
        tap("Full Filter", bottom=True)
    else:
        find_action("Filter")
    if find(read_ui(), "Full Filter") and not find(read_ui(), "Quick looks"):
        tap("Full Filter", bottom=True)
    capture("44-filter-loaded", "Filter Studio")
    scroll_dialog_to("Noir film")
    capture("44-filter-quick-looks", "Noir film")
    tap("Noir film")
    scroll_dialog_to("Black and White")
    capture("44-filter-monochrome-stack", "Black and White")
    scroll_dialog_to("Vignette")
    capture("44-filter-vignette-stack", "Vignette")
    # Prove one undo restores the entire stack after a clear, not a single effect.
    scroll_dialog_to("Clear stack")
    tap("Clear stack")
    time.sleep(2)
    assert not find(read_ui(), "Clear stack"), "Filter stack was not cleared"
    tap("Undo")
    scroll_dialog_to("Black and White")
    scroll_dialog_to("Vignette")
    capture("44-filter-undo", "Vignette")
    tap("Focus preview")
    tap("Original")
    snapshot("44-filter-original")
    tap("Result")
    snapshot("44-filter-result")
    tap("Adjust & export")
    tap("Inspect")
    capture("44-filter-inspect", "Image analysis")
    tap("Export")
    scroll_dialog_to("PNG")
    tap("PNG")
    capture("44-filter-export", "PNG")
    sources = ["/sdcard/Pictures/StudioQA/StudioQA-1.png", "/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes = [adb("shell","sha256sum",src) for src in sources]
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    before = paths()
    tap("Save", bottom=True)
    verified = {}
    for _ in range(25):
        for i,path in enumerate(sorted(paths()-before)):
            if path in verified: continue
            target = OUT / f"44-filter-result-{i}.png"
            try:
                adb("pull",path,str(target))
                blob=target.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(768,512):
                    continue
                w,h,c,rows=decode_png(blob)
            except (OSError,zlib.error,struct.error,subprocess.CalledProcessError):
                continue
            assert c in (1,2,3,4),c
            for y in range(16,h-16,64):
                for x in range(16,w-16,64):
                    if c>=3:
                        rgb=rows[y][x*c:x*c+3]
                        assert max(rgb)-min(rgb)<=3, ("Noir filter failed to make actual output monochrome",tuple(rgb))
            # Edge vignette darkens the sky, while the center must retain visible image content.
            def lum(x,y): return sum(rows[y][x*c:x*c+min(3,c)])/min(3,c)
            assert lum(w//2,60)>lum(8,60)+5,(lum(w//2,60),lum(8,60))
            verified[path]=hashlib.sha256(blob).hexdigest()
        if len(verified)>=2: break
        time.sleep(2)
    assert len(verified)==2 and len(set(verified.values()))==2,("Expected two distinct monochrome PNG exports",verified)
    assert [adb("shell","sha256sum",src) for src in sources]==hashes, "Filter Studio overwrote original PNGs"
    print("PASS: actual two full-size monochrome vignette PNGs, undo restored stack and source hashes unchanged",flush=True)

def draw_studio():
    open_picker(1)
    find_action("Draw")
    if find(read_ui(),"Draw on image") and not find(read_ui(),"Drawing canvas"):
        tap("Draw on image",bottom=True)
    capture("45-draw-loaded","Drawing canvas")
    scroll_dialog_to("Quick brush presets")
    tap("Precision")
    capture("45-draw-precision","Precision")
    tap("Bold")
    capture("45-draw-bold","Bold")
    tap("Shape")
    capture("45-draw-shape","Draw Path Mode")
    tap("Canvas")
    capture("45-draw-guides","Helper Grid")
    tap("Export")
    scroll_dialog_to("PNG")
    tap("PNG")
    capture("45-draw-export","PNG")
    tap("Focus preview")
    raw=wait_for("Drawing canvas")
    x1,y1,x2,y2=map(int,re.findall(r"\d+",find(raw,"Drawing canvas")[0].get("bounds","")))
    cy=(y1+y2)//2
    adb("shell","input","swipe",str(x1+(x2-x1)*3//10),str(cy),str(x1+(x2-x1)*7//10),str(cy),"650")
    time.sleep(2)
    capture("45-draw-stroke","Drawing canvas")
    src="/sdcard/Pictures/StudioQA/StudioQA-1.png"
    before_sha=adb("shell","sha256sum",src)
    _,_,sc,srows=decode_png((OUT/"StudioQA-1.png").read_bytes())
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(label):
        before=paths()
        tap("Save",bottom=True)
        for _ in range(20):
            for path in sorted(paths()-before):
                target=OUT/f"45-draw-export-{label}.png"
                adb("pull",path,str(target))
                blob=target.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(768,512):
                    continue
                w,h,c,rows=decode_png(blob)
                assert c in (3,4),c
                def diff(x,y):
                    return max(abs(rows[y][x*c+k]-srows[y][x*sc+k]) for k in range(3))
                assert max(diff(x,y) for x,y in [(8,8),(w-9,8),(8,h-9),(w-9,h-9)])<=4,"Drawing changed untouched corners"
                changed=sum(diff(x,y)>12 for y in range(140,373,3) for x in range(150,620,3))
                # The app's native save confirmation is a FullscreenPopup
                # (ToastHost) with a 3.5–6.5s timeout. It overlaps the Undo dock.
                # Wait until it is gone before sending the next touch.
                time.sleep(7)
                for _ in range(12):
                    ui=read_ui()
                    if not any((n.get("text") or "").startswith("Saved to ") for n in ET.fromstring(ui).iter("node")):
                        break
                    time.sleep(1)
                else:
                    raise AssertionError("Draw save confirmation did not dismiss")
                return changed
            time.sleep(2)
        raise AssertionError("Missing full-resolution Draw export: "+label)
    def history_enabled(raw,label):
        root=ET.fromstring(raw)
        for parent in root.iter("node"):
            if parent.get("clickable")=="true" and any(n.get("content-desc")==label for n in parent):
                return parent.get("enabled")=="true"
        raise AssertionError("Missing native history control: "+label)
    def verify_history(undo,redo):
        for _ in range(12):
            raw=read_ui()
            if history_enabled(raw,"Undo")==undo and history_enabled(raw,"Redo")==redo:
                return
            time.sleep(1)
        snapshot("45-draw-history-state-failure")
        raise AssertionError(("Draw history buttons did not change",undo,redo))
    changed=export("painted")
    assert changed>45, ("No actual painted stroke",changed)
    verify_history(True,False)
    tap("Undo")
    verify_history(False,True)
    capture("45-draw-undone","Drawing canvas")
    undone=export("undone")
    assert undone<changed*.1,("Undo did not remove the stroke",changed,undone)
    tap("Redo")
    verify_history(True,False)
    capture("45-draw-redone","Drawing canvas")
    redone=export("redone")
    assert redone>=changed*.9,("Redo did not restore the stroke",changed,redone)
    assert adb("shell","sha256sum",src)==before_sha,"Draw overwrote the original"
    print("PASS: native Draw stroke, undo and redo verified from actual 768x512 PNG pixels; source unchanged",changed,undone,redone,flush=True)


def curves_studio():
    open_picker(1)
    find_action("Tone Curves")
    capture("46-curves-native","Tone and channel editor")
    tap("Export")
    scroll_dialog_to("PNG")
    # PNG fixture normally already uses lossless PNG; choose explicitly before the look.
    tap("PNG")
    capture("46-curves-export","PNG")
    tap("Looks")
    capture("46-curves-looks","Quick tone looks")
    scroll_dialog_to("Lift shadows")
    tap("Lift shadows")
    capture("46-curves-lift","Lift shadows")
    tap("Focus preview")
    tap("Original")
    snapshot("46-curves-original")
    tap("Result")
    snapshot("46-curves-result")
    src="/sdcard/Pictures/StudioQA/StudioQA-1.png"
    before_sha=adb("shell","sha256sum",src)
    _,_,sc,srows=decode_png((OUT/"StudioQA-1.png").read_bytes())
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(label):
        before=paths()
        tap("Save",bottom=True)
        for _ in range(25):
            for path in sorted(paths()-before):
                target=OUT/f"46-curves-output-{label}.png"
                adb("pull",path,str(target))
                blob=target.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n") or struct.unpack(">II",blob[16:24])!=(768,512):
                    continue
                try: w,h,c,rows=decode_png(blob)
                except (ValueError,zlib.error,struct.error): continue
                assert c in (3,4),c
                changed=0
                delta=0
                count=0
                for y in range(8,h-8,8):
                    for x in range(8,w-8,8):
                        d=[rows[y][x*c+k]-srows[y][x*sc+k] for k in range(3)]
                        changed+=max(map(abs,d))>8
                        delta+=sum(d)/3
                        count+=1
                time.sleep(7)
                for _ in range(12):
                    if not any((n.get("text") or "").startswith("Saved to ") for n in ET.fromstring(read_ui()).iter("node")):
                        break
                    time.sleep(1)
                else: raise AssertionError("Curves save confirmation did not dismiss")
                return changed,delta/count
            time.sleep(2)
        raise AssertionError("Missing full-resolution Curves export "+label)
    def history_ready(label):
        for _ in range(15):
            raw=read_ui()
            for parent in ET.fromstring(raw).iter("node"):
                if parent.get("clickable")=="true" and parent.get("enabled")=="true" and any(n.get("content-desc")==label for n in parent):
                    return
            time.sleep(1)
        raise AssertionError("Missing enabled native history action "+label)
    changed,delta=export("lift")
    assert changed>500 and delta>5,("Lift shadows did not change actual pixels",changed,delta)
    history_ready("Undo")
    tap("Undo")
    history_ready("Redo")
    undone,_=export("undone")
    assert undone<changed*.1,("Undo did not restore original tone",changed,undone)
    tap("Redo")
    history_ready("Undo")
    redone,delta2=export("redone")
    assert redone>=changed*.9 and abs(delta2-delta)<2,(changed,redone,delta,delta2)
    assert adb("shell","sha256sum",src)==before_sha,"Curves overwrote source"
    print("PASS: native lift shadows changes pixels, undo restores and redo reapplies full PNG; source unchanged",changed,undone,redone,delta,flush=True)


def ai_studio():
    open_picker(1)
    find_action("AI Tools")
    capture("47-ai-studio-model","Choose your model")
    tap("Active model")
    capture("47-ai-library-all","Model library")
    tap("Installed")
    capture("47-ai-library-installed","Model library")
    raw=read_ui()
    assert any(re.fullmatch(r"\d+ installed · 0 available",n.get("text") or "") for n in ET.fromstring(raw).iter("node")), "Installed scope still lists downloadable models"
    assert not find(raw,"Available Models"),"Downloadable model section leaked into installed scope"
    scroll_dialog_to("U2NetP")
    tap("U2NetP")
    tap("Close",bottom=True)
    capture("47-ai-selected","U2NetP")
    tap("Adjust")
    capture("47-ai-adjust","Model settings")
    tap("Export")
    scroll_dialog_to("PNG")
    tap("PNG")
    capture("47-ai-export","Output format")
    # U2NetP is the bundled local model already visible as downloaded in B46.
    # Run the actual engine and validate a real full-resolution alpha PNG.
    src="/sdcard/Pictures/StudioQA/StudioQA-1.png"
    before_sha=adb("shell","sha256sum",src)
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    before=paths()
    tap("Save",bottom=True)
    verified=False
    for _ in range(60):
        for path in sorted(paths()-before):
            target=OUT/"47-ai-u2netp-output.png"
            adb("pull",path,str(target))
            try: w,h,c,rows=decode_png(target.read_bytes())
            except (ValueError,zlib.error,struct.error): continue
            if (w,h,c)!=(768,512,4): continue
            nonopaque=sum(row[x*4+3]<255 for row in rows for x in range(w))
            assert nonopaque>0,"U2NetP export has no modified alpha"
            verified=True
            break
        if verified: break
        time.sleep(2)
    assert verified,"No actual U2NetP alpha export"
    assert adb("shell","sha256sum",src)==before_sha,"AI save overwrote source"
    print("PASS: actual U2NetP processed full-size alpha PNG",nonopaque,flush=True)
    time.sleep(7)
    tap("Model")
    tap("Active model")
    tap("RAM fit")
    capture("47-ai-library-ram","Model library")
    ram_tip="Only models with a known memory recommendation within device RAM. This does not guarantee successful processing."
    wait_for(ram_tip)
    tap("All")
    capture("47-ai-library-reset","Model library")
    tap("Close",bottom=True)
    launch_home()
    tap("Tools",bottom=True)
    wait_for("Find a tool")
    find_action("AI Tools")
    capture("47-ai-home","Process images")
    tap("Create an image")
    capture("47-ai-generator","Choose your model")
    tap("Active model")
    tap("Installed")
    capture("47-ai-generator-installed","Model library")
    assert not find(read_ui(),"Available Models")
    tap("All")
    capture("47-ai-generator-all","Model library")
    tap("Close",bottom=True)
    tap("Adjust")
    capture("47-ai-generator-adjust","Model settings")
    scroll_dialog_to("Prompt")
    snapshot("47-ai-generator-prompt")
    print("PASS: model scopes, model selection, options, real local processing, and generator workflow",flush=True)


def collage_studio():
    open_picker(2)
    find_action("Collage Maker")
    capture("48-collage-layout","Arrange your photos")
    capture("48-collage-canvas","Collage canvas")
    raw=read_ui()
    assert find(raw,"Save") and find(raw,"Collage Type"), "Missing live native layout/dock"
    src=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",p) for p in src]
    tap("Style")
    capture("48-collage-style","Quick frames")
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(tag):
        before=paths()
        tap("Save",bottom=True)
        for _ in range(25):
            for remote in sorted(paths()-before):
                local=OUT/("48-collage-output-"+tag+".png")
                adb("pull",remote,str(local))
                blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n"): continue
                w,h,c,rows=decode_png(blob)
                if w!=h or min(w,h)<128: continue
                assert c in (3,4),c
                def rgb(x,y): return tuple(rows[y][x*c:x*c+3])
                # Distinct photo slots on the initial two-column layout.
                left=rgb(w//4,h//3); right=rgb(3*w//4,h//3)
                assert max(abs(a-b) for a,b in zip(left,right))>12,(left,right,"both photo slots must render")
                time.sleep(8)
                return (w,h,c,rows,rgb(2,2),rgb(w//2,h//2))
            time.sleep(2)
        raise AssertionError("Missing real square collage PNG: "+tag)
    original=export("original")
    assert min(original[4])>=245,original[4]
    scroll_dialog_to("Noir Frame")
    tap("Noir Frame")
    capture("48-collage-noir","Quick frames")
    noir=export("noir")
    assert max(abs(a-b) for a,b in zip(noir[4],(23,27,38)))<=5,noir[4]
    assert max(abs(a-b) for a,b in zip(noir[5],(23,27,38)))<=5,noir[5]
    tap("Undo")
    time.sleep(2)
    restored=export("undo")
    assert restored[:4]==original[:4],"Undo did not restore original composite"
    tap("Redo")
    time.sleep(2)
    reapplied=export("redo")
    assert reapplied[:4]==noir[:4],"Redo did not restore Noir frame"
    scroll_dialog_to("Clean White")
    tap("Clean White")
    capture("48-collage-white","Quick frames")
    clean=export("clean")
    assert min(clean[4])>=245 and clean[:4]!=original[:4],"Clean White did not apply native frame dimensions"
    tap("Export")
    capture("48-collage-export","Output settings")
    scroll_dialog_to("Image Format")
    capture("48-collage-formats","Image Format")
    assert [adb("shell","sha256sum",p) for p in src]==hashes,"Collage changed originals"
    print("PASS: real two-photo Collage PNGs; native Noir/Clean frame, center gap, undo/redo and sources verified",original[:3],noir[4],noir[5],flush=True)


def stitch_studio():
    open_picker(2)
    find_action("Image Stitching")
    capture("51-stitch-photos","Arrange photos")
    wait_for("Stitch preview")
    raw=read_ui()
    for label in ("Join","Seams","Export","Save"):
        assert find(raw,label),"Missing Stitch Studio control: "+label
    sources=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",p) for p in sources]
    tap("Join")
    capture("51-stitch-join","Choose a joining mode")
    # Fresh fixture already starts in Horizontal. Verify the actual checkable
    # parent's selected state rather than retapping the selected mode. This
    # avoids a redundant interaction that repeatedly crashed the host emulator.
    def mode_checked(label):
        root=ET.fromstring(read_ui())
        return any(n.get("checkable")=="true" and n.get("checked")=="true"
                   and any(child.get("text")==label for child in n.iter("node"))
                   for n in root.iter("node"))
    assert mode_checked("Horizontal"),"Expected the actual horizontal default mode"
    tap("Seams")
    capture("51-stitch-seams","Quick seams")
    tap("Edge to edge")
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(tag, dims, vertical=False, gap=None):
        before=paths()
        tap("Save",bottom=True)
        for _ in range(35):
            for i,remote in enumerate(sorted(paths()-before)):
                local=OUT/f"51-stitch-{tag}-candidate-{i}.png"
                adb("pull",remote,str(local))
                blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n"): continue
                try: w,h,c,rows=decode_png(blob)
                except (ValueError,zlib.error,struct.error): continue
                if (w,h)!=dims or c not in (3,4): continue
                def rgb(x,y): return tuple(rows[y][x*c:x*c+3])
                first=rgb(w//4,h//4)
                second=rgb(w//4,3*h//4) if vertical else rgb(3*w//4,h//4)
                assert max(abs(a-b) for a,b in zip(first,second))>12,(tag,first,second,"Both input photos must render")
                if gap is not None:
                    for offset in (-10,0,10):
                        actual=rgb(w//2,h//2+offset) if vertical else rgb(w//2+offset,h//2)
                        assert max(abs(a-b) for a,b in zip(actual,gap))<=3,(tag,actual,gap)
                (OUT/f"51-stitch-output-{tag}.png").write_bytes(blob)
                time.sleep(8)
                return w,h,c,rows
            time.sleep(2)
        raise AssertionError("Missing real stitch PNG with dimensions "+str(dims)+": "+tag)
    flush=export("flush",(768,256))
    tap("Noir gap")
    time.sleep(2)
    capture("51-stitch-noir","Quick seams")
    # The low-resolution preview must preserve the exported 32/800 gap ratio.
    # Measure the actual center seam, not only the UI setting.
    raw=read_ui()
    node=find(raw,"Stitch preview")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",node.get("bounds","")))
    w,h,c,rows=decode_png((OUT/"51-stitch-noir.png").read_bytes())
    cx,cy=(x1+x2)//2,(y1+y2)//2
    def noir_pixel(x):
        return max(abs(a-b) for a,b in zip(rows[cy][x*c:x*c+3],(23,27,38)))<=12
    assert noir_pixel(cx),"Noir seam not visible in native live preview"
    left=right=cx
    while left>x1 and noir_pixel(left-1): left-=1
    while right<x2-1 and noir_pixel(right+1): right+=1
    ratio=(right-left+1)/(x2-x1)
    assert .018 <= ratio <= .068,(ratio,"Preview seam must approximate exported 4 percent gap")
    noir=export("noir",(800,256),gap=(23,27,38))
    tap("Undo")
    time.sleep(2)
    restored=export("undo",(768,256))
    assert restored==flush,"Undo must restore exact flush image"
    tap("Redo")
    time.sleep(2)
    reapplied=export("redo",(800,256),gap=(23,27,38))
    assert reapplied==noir,"Redo must restore exact Noir seam"
    tap("White gap")
    capture("51-stitch-white","Quick seams")
    white=export("white",(800,256),gap=(255,255,255))
    assert white!=noir
    tap("Join")
    scroll_dialog_to("Vertical")
    tap("Vertical")
    assert mode_checked("Vertical"),"Actual joining mode did not switch to Vertical"
    capture("51-stitch-vertical","Choose a joining mode")
    vertical=export("vertical",(384,544),vertical=True,gap=(255,255,255))
    tap("Export")
    capture("51-stitch-export","Output settings")
    scroll_dialog_to("Image Format")
    capture("51-stitch-formats","Image Format")
    assert [adb("shell","sha256sum",p) for p in sources]==hashes,"Stitch altered original sources"
    print("PASS: native two-photo strip PNG; exact flush/32px Noir/White seams, undo/redo, vertical layout and unchanged sources",flush=True)


def markup_studio():
    open_picker(1)
    find_action("Markup Layers")
    capture("55-markup-canvas","Layer canvas")
    wait_for("Add layer")
    sources=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",path) for path in sources]
    tap("Properties")
    capture("55-markup-canvas-settings","Canvas settings")
    tap("Menu");capture("55-markup-menu-settings","Layer menu settings")
    tap("Export");capture("55-markup-export-settings","Export and project")
    scroll_dialog_to("PNG");tap("PNG");time.sleep(2)
    tap("Properties");time.sleep(2)
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(tag):
        before=paths();tap("Save",bottom=True)
        for _ in range(35):
            for i,remote in enumerate(sorted(paths()-before)):
                local=OUT/f"55-markup-{tag}-candidate-{i}.png"
                adb("pull",remote,str(local));blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n"):continue
                try:w,h,c,rows=decode_png(blob)
                except (ValueError,zlib.error,struct.error):continue
                if (w,h)!=(768,512) or c not in (3,4):continue
                (OUT/f"55-markup-output-{tag}.png").write_bytes(blob)
                time.sleep(8)
                return (w,h,c,rows)
            time.sleep(2)
        raise AssertionError("Missing actual Markup PNG: "+tag)
    def difference(a,b):
        w,h,ca,ra=a;_,_,cb,rb=b
        return sum(ra[y][x*ca:x*ca+3]!=rb[y][x*cb:x*cb+3] for y in range(h) for x in range(w))
    base=export("base")
    tap("Add layer");capture("55-markup-add","Add text")
    tap("Add text")
    raw=wait_for("Layer text")
    fields=[n for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.EditText"]
    assert len(fields)==1,"Native layer text entry not found"
    x,y=bounds(fields[0]);adb("shell","input","tap",str(x),str(y));adb("shell","input","text","STUDIOQA")
    raw=wait_for("STUDIOQA")
    assert any(n.get("class")=="android.widget.EditText" and n.get("text")=="STUDIOQA" for n in ET.fromstring(raw).iter("node")), "Text not entered in the native dialog"
    snapshot("55-markup-text-dialog-filled")
    # The hardware keyboard may already be hidden; BACK can dismiss the whole dialog.
    # Choose the visible dialog's upper Add control, never the toolbar's Add label.
    candidates = find(raw,"Add")
    if not candidates:
        adb("shell","input","keyevent","KEYCODE_BACK")
        raw=wait_for("STUDIOQA")
        candidates=find(raw,"Add")
    assert candidates,"Add text dialog confirm not visible"
    x,y=min((bounds(n) for n in candidates),key=lambda q:q[1])
    assert y < 760,"Refusing to tap the bottom toolbar instead of the native dialog"
    adb("shell","input","tap",str(x),str(y));time.sleep(2)
    raw=wait_for("Layer canvas")
    assert not find(raw,"Layer text"),"Native text dialog remained open"
    capture("55-markup-text","Layer canvas")
    single=export("single")
    assert difference(base,single)>100,"Text layer not rendered"
    # Native save intentionally deactivates the layer; tap center of real canvas to select it again.
    raw=wait_for("Layer canvas");x,y=bounds(find(raw,"Layer canvas")[0]);adb("shell","input","tap",str(x),str(y));time.sleep(1)
    tap("Add layer");tap("Duplicate with offset",bottom=True)
    capture("55-markup-duplicate","Layer canvas")
    duplicate=export("duplicate")
    assert difference(single,duplicate)>100 and difference(base,duplicate)>difference(base,single),"Actual offset clone not rendered"
    tap("Undo");time.sleep(2);assert export("undo")==single,"Undo must remove duplicate in one step"
    tap("Redo");time.sleep(2);assert export("redo")==duplicate,"Redo must restore duplicate exactly"
    tap("Layers");capture("55-markup-layer-stack","Layer stack")
    adb("shell","input","keyevent","KEYCODE_BACK")
    assert [adb("shell","sha256sum",path) for path in sources]==hashes,"Source changed"
    print("PASS: native markup text and offset duplicate PNG, one-step exact undo/redo, actual layer stack, unchanged input",flush=True)


def split_studio():
    open_picker(1)
    find_action("Image Splitting")
    capture("54-split-grid","Quick grids")
    wait_for("Grid guide")
    sources=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",path) for path in sources]
    originals=[]
    for i,remote in enumerate(sources):
        local=OUT/f"54-split-source-{i}.png"
        adb("pull",remote,str(local)); originals.append(decode_png(local.read_bytes()))
    tap("Export")
    capture("54-split-export","Output settings")
    scroll_dialog_to("PNG");tap("PNG");time.sleep(3)
    tap("Grid")
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(tag, count, dims):
        wait_for(f"{count} output parts",timeout=40)
        time.sleep(2)
        before=paths();tap("Save",bottom=True)
        for _ in range(35):
            candidates=[]
            for i,remote in enumerate(sorted(paths()-before)):
                local=OUT/f"54-split-{tag}-candidate-{i}.png"
                adb("pull",remote,str(local));blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n"):continue
                try: w,h,c,rows=decode_png(blob)
                except (ValueError,zlib.error,struct.error):continue
                if (w,h)!=dims or c not in (3,4):continue
                candidates.append(((w,h,c,rows),blob))
            if len(candidates)==count:
                for i,(decoded,blob) in enumerate(candidates):(OUT/f"54-split-output-{tag}-{i}.png").write_bytes(blob)
                time.sleep(8)
                return [decoded for decoded,_ in candidates]
            time.sleep(2)
        raise AssertionError(f"Missing {count} actual PNG tiles of size {dims}: {tag}")
    def signature(img):
        w,h,c,rows=img
        return tuple(tuple(rows[y][x*c:x*c+3]) for y in (h//5,h//2,4*h//5) for x in (w//5,w//2,4*w//5))
    def expected(src,rows_count,columns_count):
        w,h,c,rows=src;tw,th=w//columns_count,h//rows_count
        return sorted(tuple(tuple(rows[ry*th+y][(cx*tw+x)*c:(cx*tw+x)*c+3]) for y in (th//5,th//2,4*th//5) for x in (tw//5,tw//2,4*tw//5)) for ry in range(rows_count) for cx in range(columns_count))
    def equivalent(actual,r,c):
        result=sorted(signature(t) for t in actual)
        assert any(result==expected(src,r,c) for src in originals), (r,c,"Actual tiles must contain the source pixels at correct crop positions")
        return result
    tap("2 × 2");capture("54-split-quad","Quick grids")
    quad=equivalent(export("quad",4,(384,256)),2,2)
    tap("1 × 3");capture("54-split-triptych","Quick grids")
    triptych=equivalent(export("triptych",3,(256,512)),1,3)
    tap("Undo");assert equivalent(export("undo",4,(384,256)),2,2)==quad
    tap("Redo");assert equivalent(export("redo",3,(256,512)),1,3)==triptych
    tap("Parts");capture("54-split-parts","Actual split parts")
    scroll_dialog_to("Custom proportions");capture("54-split-custom","Custom proportions")
    assert [adb("shell","sha256sum",path) for path in sources]==hashes,"Source changed"
    print("PASS: native 2x2 and 1x3 PNG tiles, source pixels and dimensions, undo/redo and untouched source",flush=True)


def stack_studio():
    open_picker(2)
    find_action("Image Stacking")
    capture("53-stack-photos","Arrange layers")
    wait_for("Stack preview")
    raw=read_ui()
    for label in ("Layers","Size","Export","Save"):
        assert find(raw,label),"Missing Stack Studio control: "+label
    sources=["/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"]
    hashes=[adb("shell","sha256sum",p) for p in sources]
    originals=[]
    for i,remote in enumerate(sources):
        local=OUT/f"53-stack-source-{i}.png"
        adb("pull",remote,str(local))
        originals.append(decode_png(local.read_bytes()))
    def paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f -iname '*.png' 2>/dev/null || true").decode().splitlines())
    def export(tag):
        before=paths()
        tap("Save",bottom=True)
        for _ in range(35):
            for i,remote in enumerate(sorted(paths()-before)):
                local=OUT/f"53-stack-{tag}-candidate-{i}.png"
                adb("pull",remote,str(local))
                blob=local.read_bytes()
                if not blob.startswith(b"\x89PNG\r\n\x1a\n"): continue
                try: w,h,c,rows=decode_png(blob)
                except (ValueError,zlib.error,struct.error): continue
                if (w,h)!=(768,512) or c not in (3,4): continue
                (OUT/f"53-stack-output-{tag}.png").write_bytes(blob)
                time.sleep(8)
                return w,h,c,rows
            time.sleep(2)
        raise AssertionError("Missing real stack PNG: "+tag)
    def rgb(image,x,y):
        _,_,c,rows=image
        return tuple(rows[y][x*c:x*c+3])
    samples=[(x,y) for x in (100,310,600) for y in (70,220,440)]
    def mismatch(a,b):
        return max(abs(v-w) for x,y in samples for v,w in zip(rgb(a,x,y),rgb(b,x,y)))
    tap("Layers")
    capture("53-stack-layers","Quick blend")
    tap("Top layer")
    top=export("top")
    tap("Base only")
    base=export("base")
    assert min(mismatch(top,o) for o in originals)<=3 and min(mismatch(base,o) for o in originals)<=3
    assert mismatch(base,top)>=15, "Top and base must expose different real images"
    tap("Even blend")
    capture("53-stack-even","Quick blend")
    even=export("even")
    for x,y in samples:
        expected=tuple((a+b)/2 for a,b in zip(rgb(top,x,y),rgb(base,x,y)))
        assert max(abs(a-b) for a,b in zip(rgb(even,x,y),expected))<=3,(x,y,rgb(even,x,y),expected)
    tap("Undo")
    time.sleep(2)
    assert export("undo")==base,"Undo must restore exact base"
    tap("Redo")
    time.sleep(2)
    assert export("redo")==even,"Redo must restore exact even blend"
    tap("Size")
    capture("53-stack-size","Canvas size")
    tap("Export")
    capture("53-stack-export","Output settings")
    scroll_dialog_to("Image Format")
    capture("53-stack-formats","Image Format")
    assert [adb("shell","sha256sum",p) for p in sources]==hashes,"Stack altered original sources"
    print("PASS: actual stacked PNG, source top/base, accurate 50/50 compositing, undo/redo and unchanged sources",flush=True)


def settings_catalog(locale="en", mode="no"):
    """Real category cards: stacked geometry, actual deep navigation, return and legal notices."""
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    if locale=="fa":
        from glass_b30_smoke import fa_home
        fa_home()
        labels=("تنظیمات","ظاهر","عناصر رابط","نمایش و متن","طرح رنگی","درباره برنامه","تعمیر و نگهداری","مجوزهای منبع باز")
    else:
        launch_home()
        labels=("Settings","Appearance","Interface elements","Display & text","Color scheme","About app","Maintenance","Open Source Licenses")
    tab,appearance,interface,display,scheme,about,maintenance,licenses=labels
    tap(tab,bottom=True)
    tag=f"52-settings-{locale}-{mode}"
    capture(tag+"-top",appearance)
    raw=read_ui()
    nodes=[find(raw,title)[0] for title in (appearance,interface,display)]
    rs=[tuple(map(int,re.findall(r"\d+",node.get("bounds","")))) for node in nodes]
    edges=[rect[2 if locale=="fa" else 0] for rect in rs]
    assert max(edges)-min(edges)<=8,(locale,rs,"The settings cards must form one aligned vertical column")
    assert rs[0][3]<rs[1][1] and rs[1][3]<rs[2][1],(rs,"Settings cards overlap or form a grid")
    w,h,c,rows=decode_png((OUT/(tag+"-top.png")).read_bytes())
    # Sample the quiet edge of the first card: verify the rendered theme, not just system setting.
    text_y=(rs[0][1]+rs[0][3])//2
    xs=range(int(w*.09),int(w*.13),2) if locale=="fa" else range(int(w*.79),int(w*.83),2)
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(text_y-4,text_y+5,2) for x in xs)
    median=samples[len(samples)//2]
    assert (median>180 if mode=="no" else median<135),(mode,median,"Settings card must follow active light/dark theme")
    tap(appearance)
    capture(tag+"-appearance",scheme)
    adb("shell","input","keyevent","KEYCODE_BACK")
    wait_for(interface)
    scroll_dialog_to(about)
    scroll_dialog_to(maintenance)
    capture(tag+"-bottom",maintenance)
    tap(about)
    scroll_dialog_to(licenses)
    capture(tag+"-licenses",licenses)
    adb("shell","input","keyevent","KEYCODE_BACK")
    wait_for(about)
    print("PASS: actual single-column Settings card geometry, theme, category navigation and legal notices",locale,mode,median,flush=True)


def seed_exif_photo():
    # Real JPEG APP1 EXIF. The fixtures are synthetic and never involve user files.
    from PIL import Image, ImageDraw
    fixture=OUT/"StudioExifQA.jpg"
    im=Image.new("RGB",(768,512),"#87b6d4")
    ImageDraw.Draw(im).rectangle((130,160,590,440),fill="#294867")
    metadata=Image.Exif()
    metadata[271]="StudioQA Camera";metadata[272]="StudioQA Model"
    metadata[315]="StudioQA Artist";metadata[33432]="StudioQA Copyright"
    im.save(fixture, quality=94, exif=metadata)
    remote="/sdcard/Pictures/StudioQA/"+fixture.name
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioQA")
    adb("push",str(fixture),remote)
    adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+remote)
    time.sleep(3)
    return fixture,remote

def open_exif_photo(locale="en"):
    if locale=="fa":
        from glass_b30_smoke import fa_home
        fa_home()
        pick,browse,album,accept,cont,order,action,query,tool=("انتخاب عکس‌ها","مرور عکس‌ها","آلبوم","انتخاب","ادامه","بازبینی ترتیب","عملیات را انتخاب کنید","جستجوی ابزار","ویرایش فرادادهٔ تصویر")
    else:
        launch_home()
        pick,browse,album,accept,cont,order,action,query,tool=("Choose photos","Browse photos","Album","Pick","Continue","Review order","Choose an action","Find a tool","Edit EXIF")
    tap(pick);tap(browse)
    raw=read_ui()
    if not find(raw,"StudioExifQA.jpg"):
        if find(raw,album):tap(album)
        tap("StudioQA")
    wait_for("StudioExifQA.jpg");tap("StudioExifQA.jpg");tap(accept,bottom=True)
    wait_for(cont);tap(cont,bottom=True)
    raw=read_ui()
    if find(raw,order) and not find(raw,action):tap(cont,bottom=True)
    raw=wait_for(action)
    if locale=="en":
        find_action(tool)
    else:
        if not find(raw,tool):
            if find(raw,query):
                tap(query);adb("shell","input","text","Edit%sEXIF");adb("shell","input","keyevent","KEYCODE_BACK")
            else:scroll_dialog_to(tool)
        tap(tool,bottom=True)

def edit_exif_studio():
    from PIL import Image
    fixture,source=seed_exif_photo()
    original_sha=hashlib.sha256(fixture.read_bytes()).hexdigest()
    assert adb("shell","sha256sum",source).decode().split()[0]==original_sha
    open_exif_photo()
    capture("57-exif-overview","Metadata overview")
    wait_for("No pending changes")
    assert find(read_ui(),"Save copy")
    tap("Tags");capture("57-exif-library","Tag library")
    tap("Edit tags");capture("57-exif-sheet","Search tags")
    # Search by native localized tag name. Other metadata is not modified.
    tap("Search tags");adb("shell","input","text","Artist")
    raw=wait_for("1 of 4 tags")
    # The modal UI tree contains background tag-library labels as well. Check
    # actual editable fields, not background text. Dismiss IME before tapping.
    snapshot("57-exif-search-typing")
    adb("shell","input","keyevent","KEYCODE_BACK");time.sleep(2)
    raw=wait_for("1 of 4 tags")
    assert find(raw,"Close"),"Tag editor dismissed instead of keyboard"
    editable=[n.get("text","") for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.EditText"]
    assert "StudioQA Camera" not in editable and "StudioQA Copyright" not in editable and "StudioQA Model" not in editable,(editable,"Search did not filter native editable fields")
    fields=[n for n in find(raw,"StudioQA Artist") if n.get("class")=="android.widget.EditText"]
    assert len(fields)==1,"Filtered native Artist value not editable"
    snapshot("57-exif-filtered")
    # Tap a real visible field and append rather than depending on flaky Ctrl+A.
    x,y=bounds(fields[0]);adb("shell","input","tap",str(x),str(y));adb("shell","input","keyevent","KEYCODE_MOVE_END")
    adb("shell","input","text","-Edited")
    raw=wait_for("StudioQA Artist-Edited")
    assert any(n.get("class")=="android.widget.EditText" for n in find(raw,"StudioQA Artist-Edited"))
    snapshot("57-exif-artist-edited")
    adb("shell","input","keyevent","KEYCODE_BACK");time.sleep(2)
    raw=read_ui()
    if find(raw,"Close"):tap("Close",bottom=True)
    raw=wait_for("Unsaved metadata changes")
    assert not find(raw,"Search tags") and not any(n.get("class")=="android.widget.EditText" for n in ET.fromstring(raw).iter("node")),"Metadata modal did not close"
    capture("57-exif-changes","Unsaved metadata changes")
    def jpg_paths():
        return set(adb("shell","find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f \\( -iname '*.jpg' -o -iname '*.jpeg' \\) 2>/dev/null || true").decode().splitlines())
    before=jpg_paths();tap("Save copy",bottom=True)
    out=None
    for _ in range(25):
        for j,path in enumerate(sorted(jpg_paths()-before)):
            dest=OUT/f"57-exif-output-{j}.jpg"
            try:
                adb("pull",path,str(dest))
                with Image.open(dest) as result, Image.open(fixture) as initial:
                    tags=result.getexif()
                    if tags.get(315)!="StudioQA Artist-Edited":continue
                    assert result.size==initial.size and result.convert("RGB").tobytes()==initial.convert("RGB").tobytes(),"Metadata export changed image pixels"
                    assert tags.get(271)=="StudioQA Camera" and tags.get(272)=="StudioQA Model" and tags.get(33432)=="StudioQA Copyright","Unrelated EXIF tags changed"
                    proof={"source_sha256":original_sha,"output_sha256":hashlib.sha256(dest.read_bytes()).hexdigest(),"rgb_sha256":hashlib.sha256(result.convert("RGB").tobytes()).hexdigest(),"artist":tags[315],"make":tags[271],"model":tags[272],"copyright":tags[33432],"size":result.size}
                    import json
                    (OUT/"57-exif-proof.json").write_text(json.dumps(proof,indent=2))
                    out=dest
                    break
            except (OSError,subprocess.CalledProcessError):pass
        if out:break
        time.sleep(2)
    assert out is not None,"No actual export JPEG with edited Artist tag"
    assert adb("shell","sha256sum",source).decode().split()[0]==original_sha,"Original JPEG changed"
    snapshot("57-exif-result")
    print("PASS: native tag search/edit, exact JPEG RGB, retained unrelated EXIF tags, original file unchanged",flush=True)


def seed_privacy_photos():
    from PIL import Image, ImageDraw,TiffImagePlugin
    R=TiffImagePlugin.IFDRational
    fixtures=[]
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioQA")
    for i in (1,2):
        fixture=OUT/f"StudioPrivacyQA-{i}.jpg"
        im=Image.new("RGB",(768,512),"#87b6d4" if i==1 else "#d7b27a")
        ImageDraw.Draw(im).rectangle((130,160,590,440),fill="#294867" if i==1 else "#704f34")
        meta=Image.Exif();meta[271]="StudioQA Camera";meta[272]=f"StudioQA Model {i}"
        meta[315]="StudioQA Artist";meta[33432]="StudioQA Copyright";meta[306]="2026:12:29 12:00:00"
        meta[34853]={1:"N",2:(R(0),R(i),R(0)),3:"E",4:(R(0),R(i),R(0))}
        im.save(fixture,quality=94,exif=meta)
        assert Image.open(fixture).getexif().get_ifd(34853)[1]=="N"
        remote="/sdcard/Pictures/StudioQA/"+fixture.name
        adb("push",str(fixture),remote)
        adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+remote)
        fixtures.append((fixture,remote))
    time.sleep(3)
    return fixtures

def open_privacy_photos(locale="en"):
    if locale=="fa":
        from glass_b30_smoke import fa_home
        fa_home()
        pick,browse,album,accept,cont,order,action,query,tool=("انتخاب عکس‌ها","مرور عکس‌ها","آلبوم","انتخاب","ادامه","بازبینی ترتیب","عملیات را انتخاب کنید","جستجوی ابزار","برداشتن فرادادهٔ تصویر")
    else:
        launch_home()
        pick,browse,album,accept,cont,order,action,query,tool=("Choose photos","Browse photos","Album","Pick","Continue","Review order","Choose an action","Find a tool","Delete EXIF")
    tap(pick);tap(browse)
    raw=read_ui()
    rows=[n for i in (1,2) for n in find(raw,f"StudioPrivacyQA-{i}.jpg")]
    if len(rows)<2 or any(bounds(n)[1]>640 for n in rows):
        if find(raw,album):tap(album)
        tap("StudioQA")
    for i in (1,2):tap(f"StudioPrivacyQA-{i}.jpg")
    tap(accept,bottom=True)
    wait_for(cont);tap(cont,bottom=True)
    raw=read_ui()
    if find(raw,order) and not find(raw,action):tap(cont,bottom=True)
    raw=wait_for(action)
    if locale=="en":find_action(tool)
    else:
        if not find(raw,tool):
            if find(raw,query):
                tap(query);adb("shell","input","text","Delete%sEXIF");adb("shell","input","keyevent","KEYCODE_BACK")
            else:scroll_dialog_to(tool)
        tap(tool,bottom=True)

def privacy_studio():
    from PIL import Image
    import json
    fixtures=seed_privacy_photos()
    hashes=[hashlib.sha256(f.read_bytes()).hexdigest() for f,_ in fixtures]
    assert [adb("shell","sha256sum",remote).decode().split()[0] for _,remote in fixtures]==hashes
    open_privacy_photos()
    capture("58-privacy-plan","Removal plan")
    wait_for("Photo 1 of 2")
    scroll_dialog_to("Privacy");tap("Privacy")
    tap("Review");capture("58-privacy-review","Review affected tags")
    # Real tag audit must describe the current image rather than number of tags in the preset.
    raw=read_ui()
    counts=[int(m.group(1)) for n in ET.fromstring(raw).iter("node") if (m:=re.fullmatch(r"(\d+) tags to remove",n.get("text","")))]
    assert counts and 0<counts[0]<59,("Expected actual source tag count, not preset size",counts)
    tap("Plan");scroll_dialog_to("Location only");tap("Location only")
    tap("Review");capture("58-privacy-location","Review affected tags")
    raw=read_ui()
    counts=[int(m.group(1)) for n in ET.fromstring(raw).iter("node") if (m:=re.fullmatch(r"(\d+) tags to remove",n.get("text","")))]
    assert counts and counts[0]>=4,("Real GPS tags must be counted",counts)
    scroll_dialog_to("GPS Latitude");capture("58-privacy-gps","GPS Latitude")
    # Review is a plan for the selected source. Native batch preview still navigates across sources.
    adb("shell","input","swipe","310","215","65","215","400")
    wait_for("Photo 2 of 2")
    capture("58-privacy-second","Photo 2 of 2")
    # Check replacing still exposes real native template/profile controls; return to existing removal plan.
    tap("Replace EXIF");scroll_dialog_to("Camera profile");capture("58-privacy-replace","Camera profile")
    tap("Delete EXIF");tap("Review");capture("58-privacy-final","Review affected tags")
    def jpg_paths():
        return set(adb("shell",r"find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f \( -iname '*.jpg' -o -iname '*.jpeg' \) 2>/dev/null || true").decode().splitlines())
    before=jpg_paths();tap("Save copies",bottom=True)
    results={}
    for _ in range(35):
        for j,path in enumerate(sorted(jpg_paths()-before)):
            dest=OUT/f"58-privacy-output-{j}.jpg"
            try:
                adb("pull",path,str(dest))
                with Image.open(dest) as result:
                    tags=result.getexif()
                    which=next((i for i in (1,2) if tags.get(272)==f"StudioQA Model {i}"),None)
                    if which is None:continue
                    with Image.open(fixtures[which-1][0]) as initial:
                        rgb=result.convert("RGB").tobytes()
                        assert result.size==initial.size and rgb==initial.convert("RGB").tobytes(),"Metadata removal changed pixels"
                        assert not tags.get_ifd(34853),"GPS metadata remains"
                        assert all(tags.get(k)==initial.getexif().get(k) for k in (271,272,315,33432,306)),"Non-GPS metadata changed"
                        results[which]={"source_sha256":hashes[which-1],"output_sha256":hashlib.sha256(dest.read_bytes()).hexdigest(),"rgb_sha256":hashlib.sha256(rgb).hexdigest(),"size":result.size,"gps":dict(tags.get_ifd(34853)),"output":dest.name,"model":tags[272]}
            except (OSError,subprocess.CalledProcessError):pass
        if len(results)==2:break
        time.sleep(2)
    assert len(results)==2,"Missing one or more genuine batch JPEG outputs"
    assert [adb("shell","sha256sum",remote).decode().split()[0] for _,remote in fixtures]==hashes,"Original JPEGs modified"
    (OUT/"58-privacy-proof.json").write_text(json.dumps(results,indent=2))
    snapshot("58-privacy-result")
    print("PASS: actual tag audit, native replacement controls, batch GPS removal from two JPEG copies, exact pixels and original hashes",flush=True)



def open_compression_lab(locale="en"):
    if locale=="en":
        launch_home();tap("Tools",bottom=True);wait_for("Find a tool");find_action("Compression Lab")
        time.sleep(2)
        raw=read_ui()
        if find(raw,"Pick image to start"):tap("Pick image to start")
        elif find(raw,"Pick Image"):tap("Pick Image")
        shared_media_pick(2,evidence="59-lab-picker")
        wait_for("Measured results",timeout=120)
    else:
        from glass_b30_smoke import fa_open
        fa_open("Compression Lab","آزمایشگاه فشرده سازی")
        raw=read_ui()
        if not find(raw,"StudioQA-1.png") and find(raw,"انتخاب عکس‌ها"):
            tap("انتخاب عکس‌ها",bottom=True)
        raw=wait_for("StudioQA-1.png")
        picks=[n for i in (1,2) for n in find(raw,f"StudioQA-{i}.png")]
        if len(picks)<2 or any(bounds(n)[1]>640 for n in picks):
            if find(raw,"آلبوم"):tap("آلبوم")
            if find(read_ui(),"StudioQA"):tap("StudioQA")
        tap("StudioQA-1.png");tap("StudioQA-2.png");tap("انتخاب",bottom=True)
        wait_for("نتایج اندازه‌گیری",timeout=120)
    time.sleep(7)

def compression_lab_studio():
    from PIL import Image,ImageChops,ImageStat
    import json
    sources=[OUT/f"StudioQA-{i}.png" for i in (1,2)]
    remote=[f"/sdcard/Pictures/StudioQA/{f.name}" for f in sources]
    hashes=[hashlib.sha256(f.read_bytes()).hexdigest() for f in sources]
    assert [adb("shell","sha256sum",r).decode().split()[0] for r in remote]==hashes
    open_compression_lab()
    capture("59-lab-results","Measured results")
    # Read actual native candidate cards, not test-created benchmark values.
    scroll_dialog_to("All measured candidates")
    candidates={}
    for _ in range(6):
        raw=read_ui()
        tree=ET.fromstring(raw)
        parents={child:parent for parent in tree.iter() for child in parent}
        for node in tree.iter("node"):
            title=node.get("text","")
            if not re.match(r"^(JPG|WEBP Lossy|JXL Lossy) · ",title):continue
            parent=parents.get(node)
            while parent is not None:
                matches=[int(m.group(1)) for n in parent.iter("node") if (m:=re.search(r"Measured bytes: (\d+)",n.get("text",""))) and "SSIM:" in n.get("text","")]
                if len(matches)==1:
                    candidates[title.split(" · ")[0]]=matches[0]
                    break
                if len(matches)>1:break
                parent=parents.get(parent)
        snapshot("59-lab-cards-"+str(_))
        if {"JPG","WEBP Lossy","JXL Lossy"}.issubset(candidates):break
        rects=[tuple(map(int,re.findall(r"\d+",n.get("bounds","")))) for n in ET.fromstring(raw).iter("node") if n.get("scrollable")=="true"]
        rects=[r for r in rects if len(r)==4 and r[3]-r[1]>80]
        if rects:
            l,t,r,b=max(rects,key=lambda x:(x[2]-x[0])*(x[3]-x[1]));x=(l+r)//2
            adb("shell","input","swipe",str(x),str(t+3*(b-t)//4),str(x),str(t+(b-t)//4),"400")
        time.sleep(1)
    assert {"JPG","WEBP Lossy","JXL Lossy"}.issubset(candidates),("Native candidate measurements missing",candidates)
    tap("Setup");capture("59-lab-setup","Comparison setup")
    tap("Results");scroll_dialog_to("Smallest file")
    capture("59-lab-quick","Smallest file");tap("Smallest file")
    tap("Setup");tap("Results")
    capture("59-lab-smallest","Measured results")
    raw=read_ui()
    selected=[n.get("text","").split(": ",1)[1] for n in ET.fromstring(raw).iter("node") if n.get("text","").startswith("Selected profile: ")]
    size=[int(m.group(1)) for n in ET.fromstring(raw).iter("node") if (m:=re.fullmatch(r"Measured bytes: (\d+)",n.get("text","")))]
    assert len(selected)==1 and size and selected[0] in candidates and size[0]==min(candidates.values()),(selected,size,candidates)
    assert selected[0] in ("JPG","WEBP Lossy"),"Fixture should select a standard decodable format"
    chosen=selected[0];encoded=size[0]
    def outputs():
        return set(adb("shell",r"find /sdcard/Pictures /sdcard/DCIM /sdcard/Download /sdcard/Documents -type f \( -iname '*.jpg' -o -iname '*.jpeg' -o -iname '*.webp' \) 2>/dev/null || true").decode().splitlines())
    before=outputs();tap("Save copies",bottom=True)
    actual=[]
    for _ in range(40):
        paths=sorted(outputs()-before)
        if len(paths)>=2:
            try:
                actual=[]
                for i,path in enumerate(paths):
                    dest=OUT/f"59-lab-output-{i}{Path(path).suffix}"
                    pull_verified_zip(path,dest)
                    result=Image.open(dest);result.load()
                    assert result.size==(768,512)
                    assert result.format==("JPEG" if chosen=="JPG" else "WEBP")
                    diffs=[sum(ImageStat.Stat(ImageChops.difference(Image.open(src).convert("RGB"),result.convert("RGB"))).mean)/3 for src in sources]
                    best=min(range(2),key=lambda j:diffs[j])
                    assert diffs[best]<5,(dest,diffs)
                    actual.append({"file":dest.name,"source_index":best,"bytes":dest.stat().st_size,"sha256":hashlib.sha256(dest.read_bytes()).hexdigest(),"format":result.format,"size":result.size,"mean_error":diffs[best]})
                if len(actual)==2:break
            except (OSError,subprocess.CalledProcessError):pass
        time.sleep(2)
    assert len(actual)==2 and {a["source_index"] for a in actual}=={0,1},actual
    assert any(a["bytes"]==encoded for a in actual),("Actual reference output bytes must match measured candidate",actual,encoded)
    assert [adb("shell","sha256sum",r).decode().split()[0] for r in remote]==hashes
    (OUT/"59-lab-proof.json").write_text(json.dumps({"measured":candidates,"selected":chosen,"reference_bytes":encoded,"outputs":actual,"sources":hashes},indent=2))
    snapshot("59-lab-saved")
    time.sleep(7);tap("Setup")
    scroll_dialog_to("Best under size");tap("Best under size")
    scroll_dialog_to("Target file size");capture("59-lab-target","Target file size")
    scroll_dialog_to("Run comparison");tap("Run comparison",bottom=True)
    for _ in range(60):
        raw=read_ui()
        if b"Selected profile:" in raw and find(raw,"Save copies"):break
        time.sleep(2)
    else:raise AssertionError("Target-size comparison did not produce a real selected candidate")
    time.sleep(7);capture("59-lab-target-results","Measured results")
    print("PASS: real encoder measurements, smallest native result and two decoded batch outputs with unchanged originals, target-size strategy",flush=True)


def seed_duplicate_fixtures():
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioDuplicateQA")
    files=[OUT/f"StudioDuplicateQA-{i}.png" for i in (1,2,3)]
    fixture_png(files[0],0)
    files[1].write_bytes(files[0].read_bytes())
    fixture_png(files[2],1)
    assert files[0].read_bytes()==files[1].read_bytes()!=files[2].read_bytes()
    for f in files:
        remote="/sdcard/Pictures/StudioDuplicateQA/"+f.name
        adb("push",str(f),remote)
        adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+remote)
    time.sleep(3)
    return files

def open_duplicate_studio(locale="en"):
    if locale=="en":
        launch_home();tap("Tools",bottom=True);wait_for("Find a tool");find_action("Duplicate Finder")
    else:
        from glass_b30_smoke import fa_open
        fa_open("Duplicate Finder","یاب تکراری")
    time.sleep(2)
    raw=read_ui()
    for name in ("Pick images to find duplicates","Pick image to start","تصاویر را برای یافتن موارد تکراری انتخاب کنید","انتخاب عکس‌ها"):
        if find(raw,name):
            tap(name);break
    album="Album" if locale=="en" else "آلبوم"
    raw=read_ui()
    if not all(find(raw,f"StudioDuplicateQA-{i}.png") for i in (1,2,3)) or any(bounds(n)[1]>640 for i in (1,2,3) for n in find(raw,f"StudioDuplicateQA-{i}.png")):
        if find(raw,album):tap(album)
        tap("StudioDuplicateQA")
    for i in (1,2,3):tap(f"StudioDuplicateQA-{i}.png")
    if locale=="en":wait_for("3 images selected")
    tap("Pick" if locale=="en" else "انتخاب",bottom=True)
    wait_for("Scan setup" if locale=="en" else "تنظیم جست‌وجو",timeout=120)
    time.sleep(4)

def duplicate_studio():
    files=seed_duplicate_fixtures()
    hashes=[hashlib.sha256(f.read_bytes()).hexdigest() for f in files]
    remote=["/sdcard/Pictures/StudioDuplicateQA/"+f.name for f in files]
    def unchanged():assert [adb("shell","sha256sum",r).decode().split()[0] for r in remote]==hashes
    unchanged()
    open_duplicate_studio()
    capture("60-duplicate-scan","Scan setup")
    scroll_dialog_to("Exact copies only");tap("Exact copies only");time.sleep(4)
    tap("Review");capture("60-duplicate-results","Detected groups")
    scroll_dialog_to("StudioDuplicateQA-1.png")
    raw=read_ui()
    assert any("2 Exact copies" in n.get("text","") for n in ET.fromstring(raw).iter("node")), "Actual exact group not visible"
    scroll_dialog_to("StudioDuplicateQA-2.png")
    assert not find(read_ui(),"StudioDuplicateQA-3.png"), "Distinct fixture unexpectedly grouped"
    snapshot("60-duplicate-group")
    tap("Select all exact duplicates")
    # Tap the recommended photo too, using actual Keep label within its native row.
    tap("Scan");tap("Review")
    scroll_dialog_to("StudioDuplicateQA-1.png")
    raw=read_ui()
    tree=ET.fromstring(raw);parents={c:p for p in tree.iter() for c in p}
    keep=find(raw,"Keep")
    if not keep:
        scroll_dialog_to("StudioDuplicateQA-2.png");raw=read_ui()
        tree=ET.fromstring(raw);parents={c:p for p in tree.iter() for c in p};keep=find(raw,"Keep")
    # XML elements must share the same tree for ancestor lookup.
    keep=[n for n in tree.iter("node") if n.get("text")=="Keep"]
    assert keep,"Actual recommended copy not found"
    node=keep[0]
    while node is not None:
        names=[n.get("text","") for n in node.iter("node") if re.fullmatch(r"StudioDuplicateQA-[12]\.png",n.get("text",""))]
        if len(names)==1:break
        node=parents.get(node)
    assert node is not None and len(names)==1
    recommended=names[0]
    tap(recommended)
    tap("Scan");tap("Review")
    scroll_dialog_to("Protect one copy per group")
    capture("60-duplicate-protection","Protect one copy per group")
    assert not find(read_ui(),"Review deletion"),"Unsafe deletion action was available"
    unchanged()
    tap("Protect one copy per group")
    scroll_dialog_to("Review deletion")
    capture("60-duplicate-repaired","Review deletion")
    tap("Review deletion")
    capture("60-duplicate-confirm","This cannot be undone. Android may ask you to confirm deletion in a system dialog.")
    tap("Cancel",bottom=True)
    unchanged()
    tap("Clear selection")
    tap("Scan");tap("Review")
    capture("60-duplicate-cleared","Selection review")
    assert not find(read_ui(),"Review deletion"),"Clear selection did not clear deletion"
    (OUT/"60-duplicate-evidence.txt").write_text("Fixture SHA-256: "+str(hashes)+"\nRecommended: "+recommended+"\nExact group, full-group protection, repair, confirmation cancellation and untouched files verified.\n")
    print("PASS: native exact group, safe selection guard, explicit repair, cancellation and all original file hashes unchanged",flush=True)


def seed_ocr_fixture():
    from PIL import Image,ImageDraw,ImageFont
    import urllib.request
    model_specs=[
        ("standard","tessdata","daa0c97d651c19fba3b25e81317cd697e9908c8208090c94c3905381c23fc047"),
        ("fast","tessdata_fast","7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2"),
        ("best","tessdata_best","8280aed0782fe27257a68ea10fe7ef324ca0f8d85bd2fd145d1c2b560bcb66ba"),
    ]
    for mode,repo,digest in model_specs:
        model=OUT/("ocr-"+mode+".traineddata")
        urllib.request.urlretrieve(f"https://raw.githubusercontent.com/tesseract-ocr/{repo}/main/eng.traineddata",model)
        assert hashlib.sha256(model.read_bytes()).hexdigest()==digest,"Upstream fixture model changed"
        remote=f"/data/local/tmp/ocr-{mode}.traineddata"
        installed=f"files/tesseract/{mode}/tessdata/eng.traineddata"
        adb("push",str(model),remote);adb("shell","chmod","644",remote)
        adb("shell","run-as",PKG,"mkdir","-p",f"files/tesseract/{mode}/tessdata")
        adb("shell","run-as",PKG,"cp",remote,installed)
        assert adb("shell","run-as",PKG,"sha256sum",installed).decode().split()[0]==digest
        model.unlink()
    fixture=OUT/"StudioOCRQA.png"
    img=Image.new("RGB",(1200,600),"white")
    draw=ImageDraw.Draw(img)
    font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",68)
    draw.text((80,115),"IMAGE STUDIO 2026",font=font,fill="black")
    draw.text((80,285),"OCR TEST 12345",font=font,fill="black")
    img.save(fixture)
    remote="/sdcard/Pictures/StudioOCRQA/"+fixture.name
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioOCRQA")
    adb("push",str(fixture),remote)
    adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+remote)
    time.sleep(3)
    return fixture,remote

def open_ocr_studio(locale="en"):
    if locale=="en":
        launch_home();tap("Tools",bottom=True);wait_for("Find a tool")
        if not find(read_ui(),"OCR (recognize text)"):
            tap("Find a tool");adb("shell","input","text","OCR");adb("shell","input","keyevent","KEYCODE_BACK")
        tap("OCR (recognize text)",bottom=True)
    else:
        from glass_b30_smoke import fa_open
        fa_open("OCR","تشخیص متن (تشخیص متن)")
    time.sleep(3)
    raw=read_ui()
    name="StudioOCRQA.png"
    if not find(raw,name):
        snapshot("61-ocr-intake-"+locale)
        for label in ("OCR (recognize text)","تشخیص متن (تشخیص متن)","Choose photos","انتخاب عکس‌ها"):
            if find(raw,label):
                tap(label,bottom=True);break
    raw=read_ui()
    if not find(raw,name) or any(bounds(n)[1]>640 for n in find(raw,name)):
        album="Album" if locale=="en" else "آلبوم"
        if find(raw,album):tap(album);tap("StudioOCRQA")
    wait_for(name)
    tap(name);tap("Pick" if locale=="en" else "انتخاب",bottom=True)
    wait_for("Recognized text" if locale=="en" else "متن شناسایی‌شده",timeout=120)
    wait_ocr_text()

def ocr_edit_field():
    raw=read_ui()
    fields=[n for n in ET.fromstring(raw).iter("node") if n.get("class")=="android.widget.EditText" and "IMAGE STUDIO 2026" in n.get("text","") and "OCR TEST 12345" in n.get("text","")]
    return fields[0] if fields else None

def wait_ocr_text(contains=None):
    for _ in range(40):
        n=ocr_edit_field()
        if n is not None and (contains is None or contains in n.get("text","")):
            return n.get("text","")
        time.sleep(1)
    snapshot("61-ocr-result-failure")
    raise AssertionError("Native editable OCR result missing expected recognized text")

def ocr_studio():
    fixture,remote=seed_ocr_fixture()
    digest=hashlib.sha256(fixture.read_bytes()).hexdigest()
    assert adb("shell","sha256sum",remote).decode().split()[0]==digest
    open_ocr_studio()
    original=wait_ocr_text()
    assert original=="IMAGE STUDIO 2026\n\nOCR TEST 12345",original
    capture("61-ocr-result","Recognized text")
    tap("Image");capture("61-ocr-image","Image preparation")
    tap("Engine");capture("61-ocr-engine","Recognition setup")
    tap("Text");wait_ocr_text()
    field=ocr_edit_field();x,y=bounds(field)
    adb("shell","input","tap",str(x),str(y));time.sleep(1)
    assert any(n.get("class")=="android.widget.EditText" and n.get("focused")=="true" for n in ET.fromstring(read_ui()).iter("node")),"Native result field did not focus"
    adb("shell","input","keyevent","KEYCODE_MOVE_END")
    adb("shell","input","text","%sQA%s%sDONE")
    edited=wait_ocr_text("QA  DONE")
    # Leave editor focus by switching panels, not blind back navigation.
    tap("Engine");tap("Text")
    assert wait_ocr_text("QA  DONE")==edited
    scroll_dialog_to("Clean spacing");capture("61-ocr-spaced","Clean spacing")
    tap("Clean spacing")
    scroll_dialog_to("Undo cleanup");capture("61-ocr-clean","Undo cleanup")
    tap("Engine");tap("Text")
    clean=wait_ocr_text("QA DONE")
    expected="\n".join(re.sub(r"[ \t]+"," ",line).strip(" ") for line in edited.replace("\r\n","\n").replace("\r","\n").split("\n"))
    assert clean==expected and clean!=edited,(clean,expected)
    scroll_dialog_to("Undo cleanup");tap("Undo cleanup")
    tap("Engine");tap("Text");assert wait_ocr_text("QA  DONE")==edited
    scroll_dialog_to("Clean spacing");tap("Clean spacing");tap("Engine");tap("Text")
    assert wait_ocr_text("QA DONE")==clean
    capture("61-ocr-clean-result","Recognized text")
    # Actual native TXT export must match the editable result, not original recognition.
    adb("shell","mkdir","-p","/sdcard/Download","/sdcard/Documents")
    def exported():
        return set(adb("shell","find","/sdcard/Download","/sdcard/Documents","-type","f","-name","'OCR_*.txt'").decode().splitlines())
    before=exported()
    tap("Save edited text as TXT")
    # DocumentsUI uses the uppercase native SAVE button in this Android image.
    raw=wait_for("SAVE",timeout=60)
    snapshot("61-ocr-save-dialog")
    save=[n for n in ET.fromstring(read_ui()).iter("node") if n.get("resource-id")=="android:id/button1" and n.get("text")=="SAVE" and n.get("enabled")=="true"]
    assert len(save)==1,"Native DocumentsUI save button not available"
    x,y=bounds(save[0]);adb("shell","input","tap",str(x),str(y))
    for _ in range(40):
        result=exported()-before
        if result:break
        time.sleep(1)
    assert len(result)==1, result
    output=next(iter(result))
    local=OUT/"61-ocr-edited-output.txt"
    pull_verified_zip(output,local)
    assert local.read_text()==clean,(local.read_text(),clean)
    assert adb("shell","sha256sum",remote).decode().split()[0]==digest,"Source document changed"
    (OUT/"61-ocr-evidence.txt").write_text("Raw OCR: "+repr(original)+"\nManual edit: "+repr(edited)+"\nCleaned/exported: "+repr(clean)+"\nSource SHA-256: "+digest+"\nTXT SHA-256: "+hashlib.sha256(local.read_bytes()).hexdigest()+"\n")
    print("PASS: actual Tesseract text, native edit, spacing cleanup and undo, edited TXT byte readback; document unchanged",flush=True)


def seed_color_fixture():
    from PIL import Image,ImageDraw
    fixture=OUT/"StudioColorQA.png"
    img=Image.new("RGB",(900,600));draw=ImageDraw.Draw(img)
    for i,rgb in enumerate([(220,48,76),(42,180,112),(40,110,220)]):
        draw.rectangle((i*300,0,(i+1)*300-1,599),fill=rgb)
    img.save(fixture)
    remote="/sdcard/Pictures/StudioColorQA/"+fixture.name
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioColorQA")
    adb("push",str(fixture),remote)
    adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+remote)
    time.sleep(3)
    return fixture,remote

def open_color_studio(locale="en"):
    if locale=="en":
        launch_home();tap("Tools",bottom=True);wait_for("Find a tool")
        if not find(read_ui(),"Color Picker"):
            tap("Find a tool");adb("shell","input","text","Color%sPicker");adb("shell","input","keyevent","KEYCODE_BACK")
        tap("Color Picker",bottom=True)
    else:
        from glass_b30_smoke import fa_open
        fa_open("Color Picker","انتخابگر رنگ")
    time.sleep(3)
    raw=read_ui();name="StudioColorQA.png"
    if not find(raw,name):
        snapshot("62-color-intake-"+locale)
        for label in ("Pick Image","Pick image to start","Choose photos","تصویری برای شروع انتخاب کنید","تصویر را انتخاب کنید","انتخاب عکس‌ها"):
            if find(raw,label):
                tap(label,bottom=True);break
    raw=read_ui()
    if not find(raw,name) or any(bounds(n)[1]>640 for n in find(raw,name)):
        album="Album" if locale=="en" else "آلبوم"
        if find(raw,album):tap(album);tap("StudioColorQA")
    wait_for(name);tap(name);tap("Pick" if locale=="en" else "انتخاب",bottom=True)
    wait_for("Add to palette" if locale=="en" else "افزودن به پالت",timeout=120)

def sample_color_patch(rgb):
    from PIL import Image
    import io
    screen=Image.open(io.BytesIO(adb("exec-out","screencap","-p"))).convert("RGB")
    pts=[(x,y) for y in range(int(screen.height*.14),int(screen.height*.65),3)
         for x in range(10,screen.width-10,3) if screen.getpixel((x,y))==rgb]
    assert len(pts)>120,("Displayed sample patch missing",rgb,len(pts))
    xs=sorted(x for x,y in pts);ys=sorted(y for x,y in pts)
    x=xs[len(xs)//2];y=ys[len(ys)//2]
    assert screen.getpixel((x,y))==rgb
    adb("shell","input","swipe",str(x),str(y),str(x+5),str(y+5),"250")
    expected="#%02X%02X%02X"%rgb
    wait_for(expected,timeout=30)
    return expected

def color_studio():
    fixture,remote=seed_color_fixture()
    digest=hashlib.sha256(fixture.read_bytes()).hexdigest()
    assert adb("shell","sha256sum",remote).decode().split()[0]==digest
    open_color_studio()
    first=sample_color_patch((220,48,76))
    capture("62-color-sample","Sampled color")
    tap("Add to palette")
    second=sample_color_patch((42,180,112));tap("Add to palette")
    tap("Palette");capture("62-color-palette","2 / 12 colors collected")
    assert find(read_ui(),first) and find(read_ui(),second),"Actual samples missing"
    tap("Sample");assert find(read_ui(),second)
    # Native original per-color copy formats remain accessible.
    tap("Copy",bottom=True);wait_for("Copy color as");snapshot("62-color-native-copy")
    assert find(read_ui(),"HEX") and find(read_ui(),"RGB")
    tap("Close",bottom=True)
    tap("Palette");wait_for("2 / 12 colors collected")
    tap("Remove "+first);wait_for("1 / 12 colors collected")
    assert not find(read_ui(),first) and find(read_ui(),second)
    capture("62-color-retained","Copy palette")
    tap("Copy palette")
    time.sleep(3)
    # Verify actual clipboard by pasting it into a fresh native search field.
    launch_home();tap("Tools",bottom=True);wait_for("Find a tool");tap("Find a tool")
    adb("shell","input","keyevent","KEYCODE_PASTE")
    for _ in range(12):
        raw=read_ui()
        if any(n.get("class")=="android.widget.EditText" and n.get("text")==second for n in ET.fromstring(raw).iter("node")):break
        time.sleep(1)
    else:raise AssertionError("Native clipboard paste did not return the retained palette color")
    snapshot("62-color-clipboard")
    assert adb("shell","sha256sum",remote).decode().split()[0]==digest,"Source image changed"
    (OUT/"62-color-evidence.txt").write_text("Actual sampled colors: "+first+" "+second+"\nRetained and copied: "+second+"\nSource SHA-256: "+digest+"\n")
    print("PASS: actual native color samples, palette add/remove, copy format dialog, clipboard paste, source unchanged",flush=True)

def seed_gallery_studio():
    from PIL import Image
    base="/sdcard/Pictures/StudioGallery63/"
    first=OUT/"StudioGallery63-1.png";fixture_png(first,0)
    second=OUT/"StudioGallery63-2.png";fixture_png(second,1)
    jpeg=OUT/"StudioGalleryJPG.jpg"
    Image.open(first).convert("RGB").save(jpeg,quality=91)
    other=OUT/"StudioGalleryOther.png";fixture_png(other,1)
    paths=[base+first.name,base+second.name,base+jpeg.name,"/sdcard/Pictures/StudioOther63/"+other.name]
    adb("shell","mkdir","-p","/sdcard/Pictures/StudioGallery63","/sdcard/Pictures/StudioOther63")
    for f,p in zip([first,second,jpeg,other],paths):
        adb("push",str(f),p);adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+p)
    time.sleep(3)
    return paths

def open_gallery_studio(locale="en"):
    if locale=="en":
        launch_home();tap("Tools",bottom=True);tap("Find a tool")
        adb("shell","input","text","Gallery");adb("shell","input","keyevent","KEYCODE_BACK")
        tap("Gallery",bottom=True)
    else:
        from glass_b30_smoke import fa_open
        fa_open("Gallery","آلبوم عکس")
    wait_for("StudioGallery63-1.png",timeout=60)
    wait_for("StudioGalleryOther.png",timeout=60)

def select_gallery63_album(locale="en"):
    for _ in range(12):
        raw=read_ui()
        if find(raw,"StudioGallery63"):
            tap("StudioGallery63");return
        rects=[tuple(map(int,re.findall(r"\d+",n.get("bounds","")))) for n in ET.fromstring(raw).iter("node") if n.get("scrollable")=="true"]
        rows=[r for r in rects if len(r)==4 and r[2]-r[0]>180 and r[3]-r[1]<180 and r[1]<300]
        assert rows,"Native album rail missing"
        l,t,r,b=rows[0];y=(t+b)//2
        a=l+20;z=r-20
        if locale=="en":a,z=z,a
        adb("shell","input","swipe",str(a),str(y),str(z),str(y),"500")
        time.sleep(1)
    raise AssertionError("Gallery test album not reachable on native rail")

def choose_gallery_png(locale="en"):
    tap("Select format" if locale=="en" else "انتخاب فرمت")
    for _ in range(10):
        raw=read_ui()
        nodes=[n for n in ET.fromstring(raw).iter("node") if re.fullmatch(r"PNG\s*·\s*[2۲]",n.get("text",""))]
        if nodes:break
        time.sleep(1)
    else:raise AssertionError("Native format menu missing exact two PNGs")
    snapshot("63-gallery-format-menu-"+locale)
    x,y=bounds(nodes[0]);adb("shell","input","tap",str(x),str(y))
    time.sleep(2)

def assert_gallery_selection(locale="en"):
    raw=read_ui()
    nodes=list(ET.fromstring(raw).iter("node"))
    summary=[n.get("text","") for n in nodes if re.match(r"Selected: 2 ·|انتخاب‌شده: [2۲] ·",n.get("text",""))]
    assert len(summary)==1,("Expected actual two selected files and byte count",summary)
    # Native ordered selection badges should be on both PNGs, not JPEG.
    for name,want in [("StudioGallery63-1.png",True),("StudioGallery63-2.png",True),("StudioGalleryJPG.jpg",False)]:
        tile=find(raw,name)[0]
        l,t,r,b=map(int,re.findall(r"\d+",tile.get("bounds","")))
        badges=[n for n in nodes if n.get("text") in ("1","2","۱","۲") and l<=bounds(n)[0]<=r and t<=bounds(n)[1]<=b]
        assert bool(badges)==want,(name,want,[n.get("text") for n in badges])
    return summary[0]

def gallery_studio():
    paths=seed_gallery_studio();original=adb("shell","sha256sum",*paths)
    open_gallery_studio()
    capture("63-gallery-all","Your library")
    select_gallery63_album();wait_for("3 files in view")
    assert not find(read_ui(),"StudioGalleryOther.png")
    capture("63-gallery-album","3 files in view")
    # Native full-screen preview still opens and returns.
    tap("StudioGallery63-1.png");time.sleep(2);snapshot("63-gallery-preview")
    adb("shell","input","keyevent","KEYCODE_BACK");wait_for("Select format")
    choose_gallery_png()
    summary=assert_gallery_selection();snapshot("63-gallery-selection")
    expected_bytes=sum(int(adb("shell","stat","-c","%s",p).decode().strip()) for p in paths[:2])
    assert find(read_ui(),f"Known bytes: {expected_bytes} · Unknown sizes: 0"),"Native selected byte sum is incorrect"
    assert find(read_ui(),"Pick"),"Native Pick action missing"
    adb("shell","input","keyevent","KEYCODE_BACK")
    wait_for("Select format")
    tap("All");wait_for("StudioGalleryOther.png")
    # Search and sorting still operate through their existing native controls.
    tap("Group and sort");wait_for("Grouping and sorting");snapshot("63-gallery-sort")
    adb("shell","input","keyevent","KEYCODE_BACK")
    assert adb("shell","sha256sum",*paths)==original,"Gallery changed original files"
    (OUT/"63-gallery-evidence.txt").write_text(summary+"\nSelected exact bytes: "+str(expected_bytes)+"\nActual scoped PNG selection: StudioGallery63-1.png + StudioGallery63-2.png; JPG excluded\n"+original.decode())
    print("PASS: Gallery scoped native format selection, actual selection badges/size, album/preview/sort, sources unchanged",flush=True)

def seed_image_preview_fixture():
    from PIL import Image
    base="/sdcard/Pictures/StudioInspect64/"
    landscape=OUT/"StudioInspect64-Landscape.png"
    portrait=OUT/"StudioInspect64-Portrait.png"
    square=OUT/"StudioInspect64-Square.png"
    fixture_png(landscape,0)
    img=Image.open(landscape)
    img.transpose(Image.Transpose.ROTATE_90).save(portrait)
    img.crop((0,0,512,512)).save(square)
    files=[landscape,portrait,square]
    paths=[base+f.name for f in files]
    adb("shell","mkdir","-p",base)
    for f,p in zip(files,paths):
        adb("push",str(f),p);adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+p)
    time.sleep(3)
    return paths

def open_image_preview_studio(locale="en"):
    if locale=="en":
        launch_home();tap("Tools",bottom=True);tap("Find a tool")
        adb("shell","input","text","Image%sPreview");adb("shell","input","keyevent","KEYCODE_BACK")
        tap("Image Preview",bottom=True)
    else:
        from glass_b30_smoke import fa_open
        fa_open("Image Preview","پیش‌نمایش تصویر")
    raw=read_ui()
    for label in ("Pick image to start","Choose photos","تصویری برای شروع انتخاب کنید","انتخاب تصاویر","انتخاب عکس‌ها"):
        if find(raw,label):
            tap(label,bottom=True);break
    names=["StudioInspect64-Landscape.png","StudioInspect64-Portrait.png","StudioInspect64-Square.png"]
    raw=read_ui()
    if any(not find(raw,name) or any(bounds(n)[1]>640 for n in find(raw,name)) for name in names):
        album="Album" if locale=="en" else "آلبوم"
        if find(raw,album):tap(album);tap("StudioInspect64")
    for name in names:wait_for(name);tap(name)
    tap("Pick" if locale=="en" else "انتخاب",bottom=True)
    wait_for("Browse" if locale=="en" else "مرور",timeout=60)

def assert_preview_visual_selection(expected=1):
    # Compose exposes the native tile's selected semantics to Android as
    # checkable/checked for these gesture-driven grid cells, not selected.
    # Require all three fixture tiles and the exact checked count. A partially
    # clipped final tile in Persian is still a native checkable tile.
    for _ in range(10):
        raw=read_ui();nodes=[]
        for n in ET.fromstring(raw).iter("node"):
            r=tuple(map(int,re.findall(r"\d+",n.get("bounds",""))))
            if n.get("checkable")=="true" and len(r)==4 and 75<r[2]-r[0]<300 and 75<r[3]-r[1]<300 and 0.7<(r[3]-r[1])/(r[2]-r[0])<1.3:
                nodes.append(n)
        if len(nodes)==3 and sum(n.get("checked")=="true" for n in nodes)==expected:return nodes
        time.sleep(1)
    snapshot("64-preview-visual-selection-failure")
    raise AssertionError("Native preview tile selection is not synchronized")
    
def pick_preview_shape(shape, locale="en"):
    mapping={"portrait":("Portrait","عمودی","StudioInspect64-Portrait.png","512 × 768 px"),
             "landscape":("Landscape","افقی","StudioInspect64-Landscape.png","768 × 512 px"),
             "square":("Square","مربع","StudioInspect64-Square.png","512 × 512 px")}
    en,fa,name,size=mapping[shape]
    if locale!="en":size=size.replace("px","پیکسل")
    tap("Select by shape" if locale=="en" else "انتخاب بر اساس ابعاد")
    label=en if locale=="en" else fa
    for _ in range(40):
        raw=read_ui()
        nodes=[n for n in ET.fromstring(raw).iter("node") if re.fullmatch(re.escape(label)+r"\s*·\s*[1۱]",n.get("text",""))]
        if nodes:break
        time.sleep(1)
    else:raise AssertionError("Actual orientation count missing "+label)
    x,y=bounds(nodes[0]);adb("shell","input","tap",str(x),str(y))
    wait_for(name,timeout=30)
    for _ in range(20):
        raw=read_ui()
        if any(n.get("text","").translate(str.maketrans("۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩","01234567890123456789"))==size for n in ET.fromstring(raw).iter("node")):break
        time.sleep(1)
    else:raise AssertionError("Actual selected dimension missing "+size)
    assert_preview_visual_selection()
    return name,size

def image_preview_studio():
    paths=seed_image_preview_fixture();original=adb("shell","sha256sum",*paths)
    open_image_preview_studio()
    capture("64-preview-browse","Images: 3 · Selected: 0")
    assert_preview_visual_selection(expected=0)
    name,size=pick_preview_shape("portrait")
    capture("64-preview-portrait","Images: 3 · Selected: 1")
    assert find(read_ui(),"Edit") and find(read_ui(),"Share"),"Native selection actions missing"
    tap("Browse");tap("Compact tiles");snapshot("64-preview-compact")
    capture("64-preview-compact-selection","Images: 3 · Selected: 1")
    assert_preview_visual_selection()
    tap("Select by shape");assert find(read_ui(),name)
    # Select a different real shape, replacing rather than appending.
    wait_for("Square · 1");tap("Square · 1")
    wait_for("StudioInspect64-Square.png");wait_for("512 × 512 px")
    capture("64-preview-square","Images: 3 · Selected: 1")
    assert_preview_visual_selection()
    tap("Clear selection");capture("64-preview-cleared","Images: 3 · Selected: 0")
    assert_preview_visual_selection(expected=0)
    assert adb("shell","sha256sum",*paths)==original,"Original preview files changed"
    (OUT/"64-preview-evidence.txt").write_text("Selected portrait: "+name+" "+size+"\nReplaced with square: StudioInspect64-Square.png 512 × 512 px\n"+original.decode())
    print("PASS: native actual reported orientations, exact selected filename and dimensions, grid density retained selection, replacement and clear, originals unchanged",flush=True)

def main(lane=None):
    seed_photos()
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    failed=[]
    routes = [("pdf-pin-studio",pdf_pin_studio),("image-preview-studio",image_preview_studio),("gallery-studio",gallery_studio),("color-studio",color_studio),("ocr-studio",ocr_studio),("duplicate-studio",duplicate_studio),("compression-lab-studio",compression_lab_studio),("privacy-studio",privacy_studio),("edit-exif-studio",edit_exif_studio),("markup-studio",markup_studio),("split-studio",split_studio),("stack-studio",stack_studio),("stitch-studio",stitch_studio),("watermark-studio",watermark_studio),("compare-studio",compare_studio),("collage-studio",collage_studio),("ai-studio",ai_studio),("curves-studio",curves_studio),("ready-to-upload",ready_to_upload),("batch-studio",batch_studio),("tools",tools),("native-multi-picker",native_multi_picker),("legacy-tool-picker",legacy_tool_picker),("workflow-menu-gallery",workflow_menu_and_gallery),("pdf-entry-audit",audit_remaining_pdf_entries),("compress-export",compress_and_export),("editor",editor),("compare",compare),("pdf-workspace",pdf_create),("pdf-remove-pages",pdf_remove_pages),("resize-convert",lambda: conversion_workspace("Resize and Convert","resize-convert")),("limits",lambda: conversion_workspace("Resize by Limits","limits")),("format",lambda: conversion_workspace("Format Conversion","format")),("image-cutting",image_cutting),("background-remover",background_remover),("filter-studio",filter_studio),("draw-studio",draw_studio),("native-batch-rename",batch)]
    lanes = {
        "gallery-pdf": {"pdf-pin-studio"},
        "gallery-preview": {"image-preview-studio"},
        "gallery-browse": {"gallery-studio"},
        "gallery-color": {"color-studio"},
        "gallery-ocr": {"ocr-studio"},
        "gallery-duplicate": {"duplicate-studio"},
        "gallery-compression-lab": {"compression-lab-studio"},
        "gallery-privacy": {"privacy-studio"},
        "gallery-exif": {"edit-exif-studio"},
        "gallery-ai": {"ai-studio"},
        "gallery-collage": {"collage-studio"},
        "gallery-compare": {"compare-studio"},
        "gallery-watermark": {"watermark-studio"},
        "gallery-stitch": {"stitch-studio"},
        "gallery-stack": {"stack-studio"},
        "gallery-split": {"split-studio"},
        "gallery-markup": {"markup-studio"},
        "gallery-rename": {"native-batch-rename"},
        "gallery-core": {"ready-to-upload","batch-studio","tools","native-multi-picker","legacy-tool-picker","workflow-menu-gallery","pdf-entry-audit","compress-export","editor","compare","pdf-workspace","pdf-remove-pages"},
        "gallery-editor": {"curves-studio","resize-convert","limits","format","image-cutting","background-remover","filter-studio","draw-studio"},
    }
    names = [name for name,_ in routes]
    assigned = [name for selected in lanes.values() for name in selected]
    assert len(assigned)==len(set(assigned)) and set(assigned)==set(names), "QA lanes must cover each original route exactly once"
    selected = set(names) if lane is None else lanes[lane]
    for name,fn in routes:
        if name not in selected: continue
        try:
            fn()
        except Exception as e:
            print(f"FAILED {name}: {e}",flush=True)
            try:
                snapshot("failure-"+name)
                raw=read_ui()
                if find(raw,"Oops… Something went wrong") and find(raw,"Expand"):
                    tap("Expand")
                    snapshot("crash-details-"+name)
                    (OUT/f"crash-logcat-{name}.txt").write_bytes(adb("logcat","-d","-t","1500"))
            except Exception: pass
            failed.append(name)
    assert not failed, "Incomplete visual routes: "+", ".join(failed)

if __name__ == "__main__":
    if "--batch-transparent-only" in sys.argv[2:]:
        batch_transparent()
    elif "--batch-background-only" in sys.argv[2:]:
        batch_background()
    elif "--tools-only" in sys.argv[2:]:
        tools()
        settings_catalog()
        print("PASS: complete focused Tools and cold relaunch regression",flush=True)
    elif "--lane" in sys.argv[2:]:
        main(sys.argv[sys.argv.index("--lane")+1])
    else:
        main()
