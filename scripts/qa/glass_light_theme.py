#!/usr/bin/env python3
"""Real Persian Image Cutting workbench against both actual Android themes."""
import time
from glass_gallery import adb, capture, find, bounds, read_ui, tap, wait_for, snapshot, seed_photos, launch_home, decode_png, OUT, PKG
from glass_b30_smoke import fa_open

def cutter(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Image Cutting","برش تصویر")
    # AutoFilePicker can open immediately; use the actual picker if it does.
    for _ in range(10):
        raw=read_ui()
        if find(raw,"StudioQA-1.png"): break
        if find(raw,"انتخاب عکس‌ها") and not find(raw,"تصاویر خود را انتخاب کنید") and not find(raw,"یک تصویر انتخاب کنید"):
            tap("انتخاب عکس‌ها",bottom=True)
            break
        time.sleep(1)
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("انتخاب",bottom=True)
    label="حذف نوار عمودی"
    capture("43-fa-cutter-"+mode,label)
    raw=read_ui()
    node=find(raw,label)[0]
    cx,cy=bounds(node)
    w,h,c,rows=decode_png((OUT/("43-fa-cutter-"+mode+".png")).read_bytes())
    assert cx>w/2,"RTL heading moved to the wrong side"
    # The left interior of the RTL heading's glass card is blank. Check its
    # actual rendered surface rather than trusting the theme setting alone.
    samples=[sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
             for x in range(int(w*.10),int(w*.22),3)]
    samples.sort();median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Glass panel theme mismatch")
    assert find(raw,"راهنمای برش") and find(raw,"ذخیره"),"Missing localized cut/Save controls"
    print("PASS: actual Persian RTL workspace glass follows",mode,"median RGB",median,flush=True)
    tap("افقی")
    capture("43-fa-cutter-horizontal-"+mode,"حذف نوار افقی")

if __name__=="__main__":
    # This dedicated disposable AVD starts with default System theme. Set
    # Android light explicitly before onboarding; no user data is involved.
    adb("shell","cmd","uimode","night","no")
    launch_home()
    seed_photos()
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    adb("shell","cmd","locale","set-app-locales",PKG,"--user","0","--locales","fa")
    cutter("no")
    cutter("yes")
