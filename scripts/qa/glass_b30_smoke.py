#!/usr/bin/env python3
"""Focused direct workspaces and Persian RTL/large-font QA.
Run after English onboarding, before the full English fixture/output suite.
All media is synthetic; verify originals unchanged after loaded-state actions.
"""
import re
import time
import xml.etree.ElementTree as ET
from glass_gallery import adb, read_ui, find, bounds, tap, capture, shared_media_pick, launch_home, wait_for, snapshot, seed_photos, scroll_dialog_to, PKG

def open_tool(query, title):
    launch_home()
    tap("Tools",bottom=True)
    tap("Find a tool")
    adb("shell","input","text",query.replace(" ","%s"))
    adb("shell","input","keyevent","KEYCODE_BACK")
    tap(title,bottom=True)

def direct_workspaces():
    original = adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png")
    open_tool("Image Preview","Image Preview")
    capture("21-preview-intake","Choose your source")
    wait_for("Open folder")
    tap("Pick image to start")
    shared_media_pick(2,evidence="21-preview-picker")
    capture("21-preview-loaded","Images: 2 · Selected: 0")
    tap("Select all")
    capture("21-preview-selected","Images: 2 · Selected: 2")
    assert find(read_ui(),"Edit") and find(read_ui(),"Share"), "Selected-image actions missing"
    tap("Clear selection")
    capture("21-preview-cleared","Images: 2 · Selected: 0")

    open_tool("Color Picker","Color Picker")
    capture("21-color-intake","Choose your source")
    tap("Pick image to start")
    shared_media_pick(1,single=True,evidence="21-color-picker")
    capture("21-color-loaded","Sampled color")
    # Observed fixture image occupies x=24..369, y=332..562 on this emulator.
    # A quick tap must sample sky; a continuous drag must reach the green hill.
    def sampled_rgb(predicate, evidence):
        deadline = time.monotonic() + 15
        while time.monotonic() < deadline:
            raw = read_ui()
            for node in ET.fromstring(raw).iter("node"):
                code = node.get("text", "")
                if not re.fullmatch(r"#[0-9A-Fa-f]{6}", code):
                    continue
                rgb = tuple(int(code[i:i+2],16) for i in (1,3,5))
                if predicate(*rgb):
                    snapshot(evidence)
                    print(f"PASS: {evidence}: {code}", flush=True)
                    return rgb
            time.sleep(.5)
        snapshot(evidence+"-failed")
        raise AssertionError(f"Fixture color was not sampled: {evidence}")

    adb("shell","input","tap","196","400")
    sky = sampled_rgb(lambda r,g,b: 0 < r < g < b, "21-color-sky-tap")
    adb("shell","input","swipe","196","400","196","540","500")
    hill = sampled_rgb(lambda r,g,b: 0 < r < b < g, "21-color-hill-drag")
    assert sky != hill, "Different fixture pixels returned the same color"
    tap("Copy",bottom=True)
    capture("21-color-copy-formats","Copy color as")
    adb("shell","input","keyevent","KEYCODE_BACK")

    open_tool("Compare","Compare")
    capture("21-compare-intake","Pick two images to start")
    assert not find(read_ui(),"Pick Image"), "Duplicate Compare intake visible"
    tap("Choose image source")
    capture("21-compare-alternate","Image source")
    adb("shell","input","keyevent","KEYCODE_BACK")
    assert original == adb("shell","sha256sum","/sdcard/Pictures/StudioQA/StudioQA-1.png","/sdcard/Pictures/StudioQA/StudioQA-2.png"),"Preview actions changed an original"

def fa_home():
    adb("shell","am","force-stop","com.google.android.documentsui")
    adb("shell","am","force-stop",PKG)
    adb("shell","am","start","-W","-n",PKG+"/com.t8rin.imagetoolbox.app.presentation.AppActivity")
    wait_for("با یک تصویر شروع کنید")

def fa_open(query, title):
    fa_home()
    tap("ابزارها",bottom=True)
    wait_for("همه ابزارها")
    tap("جستجوی ابزار")
    # The app's search matches both English and localized titles; no keyboard
    # injection of Persian characters is needed.
    adb("shell","input","text",query.replace(" ","%s"))
    adb("shell","input","keyevent","KEYCODE_BACK")
    tap(title,bottom=True)

def persian_rtl():
    scale=adb("shell","settings","get","system","font_scale").decode().strip()
    adb("shell","cmd","locale","set-app-locales",PKG,"--user","0","--locales","fa")
    adb("shell","settings","put","system","font_scale","1.3")
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    try:
        # Settings is a real fourth navigation tab even in RTL and larger fonts.
        fa_home()
        tap("تنظیمات", bottom=True)
        capture("23-fa-settings-tab", "ظاهر")
        raw = read_ui()
        for label in ("خانه", "ابزارها", "موارد دلخواه", "تنظیمات"):
            assert find(raw, label), f"Missing main tab in Persian Settings: {label}"
        tap("اینجا جستجو کنید")
        adb("shell","input","text","Games%swhile%swaiting")
        capture("24-fa-settings-removed-games","با درخواست شما چیزی پیدا نشد")
        tap("خروج")
        tap("اینجا جستجو کنید")
        adb("shell","input","text","Open%sSource%sLicenses")
        capture("24-fa-settings-license-search","مجوزهای منبع باز")
        tap("مجوزهای منبع باز")
        capture("24-fa-settings-license-page","مجوز برنامه")
        tap("مجوز برنامه")
        capture("24-fa-settings-license-text","بستن")
        assert b"ImageToolbox" in read_ui() and b"Apache License" in read_ui(), "Application license or copyright missing in Persian"
        tap("بستن")
        adb("shell","input","keyevent","KEYCODE_BACK")
        capture("24-fa-settings-license-return","مجوزهای منبع باز")
        tap("خروج")
        tap("خانه", bottom=True)
        capture("23-fa-settings-home", "با یک تصویر شروع کنید")

        # Test new Persian workspace resources and physical directional placement.
        fa_open("Resize by Weight", "فشرده‌سازی تصویر")
        capture("25-fa-compress-intake", "انتخاب تصاویر")
        raw = read_ui()
        for label in ("Compress image", "Pick images", "Smaller files, same memories", "Local processing"):
            assert not find(raw, label), f"Unexpected English fallback: {label}"
        assert find(raw, "فشرده‌سازی تصویر")
        print("PASS: localized Compress workspace", flush=True)

        # Run before seeding images, so Gallery's actual empty state is tested.
        fa_open("Gallery","آلبوم عکس")
        capture("22-fa-gallery-empty","عکسی برای نمایش نیست")
        tap("دوباره تلاش کنید")
        capture("22-fa-gallery-retry","عکسی برای نمایش نیست")
        fa_open("Crop","برش")
        raw=wait_for("منبع تصویر را انتخاب کنید")
        # B33 gives the back button its localized semantic label "بازگشت".
        # Keep the physical-side assertion; capture evidence even if it fails.
        snapshot("22-fa-crop")
        back=find(raw,"بازگشت")
        assert back and bounds(back[0])[0]>196, "RTL Crop back action did not mirror"
        tap("انتخاب منبع تصویر")
        capture("22-fa-crop-source","منبع تصویر")
        tap("بستن",bottom=True)

        seed_photos()
        fa_open("GIF Tools","ابزارهای گیف")
        capture("22-fa-gif-large","عملیات را انتخاب کنید")
        scroll_dialog_to("تصاویر به گیف")
        tap("تصاویر به گیف")
        capture("22-fa-gif-picker","تصاویر خود را انتخاب کنید")
        tap("StudioQA-1.png")
        tap("StudioQA-2.png")
        snapshot("22-fa-gif-selected")
        tap("انتخاب",bottom=True)
        capture("22-fa-gif-loaded","تصاویر به گیف")
        assert not find(read_ui(),"عملیات را انتخاب کنید"),"GIF source did not open the loaded workspace"
    finally:
        adb("shell","cmd","locale","set-app-locales",PKG,"--user","0","--locales","en")
        if scale=="null":
            adb("shell","settings","delete","system","font_scale")
        else:
            adb("shell","settings","put","system","font_scale",scale)
        adb("shell","am","force-stop",PKG)
        time.sleep(2)

if __name__=="__main__":
    persian_rtl()
    # The localized scenario seeded the same test images.
    direct_workspaces()
