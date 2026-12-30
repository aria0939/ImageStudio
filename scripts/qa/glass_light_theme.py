#!/usr/bin/env python3
"""Real Persian Image Cutting workbench against both actual Android themes."""
import time
from glass_gallery import adb, capture, find, bounds, read_ui, tap, wait_for, snapshot, seed_photos, launch_home, decode_png, scroll_dialog_to, OUT, PKG, settings_catalog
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

def draw(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Draw","نقاشی")
    raw=read_ui()
    if find(raw,"نقاشی روی تصویر") and not find(raw,"StudioQA-1.png"):
        tap("نقاشی روی تصویر")
    elif find(raw,"انتخاب عکس‌ها") and not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("انتخاب",bottom=True)
    label="قلم‌مو و رنگ"
    capture("45-fa-draw-brush-"+mode,label)
    raw=read_ui()
    w,h,c,rows=decode_png((OUT/("45-fa-draw-brush-"+mode+".png")).read_bytes())
    cx,cy=bounds(find(raw,label)[0])
    assert cx>w/2,"Draw Brush heading is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Draw Brush glass panel theme mismatch")
    assert find(raw,"بوم طراحی") and find(raw,"ذخیره"),"Missing localized Draw canvas or save"
    scroll_dialog_to("پیش‌تنظیم قلم‌مو")
    capture("45-fa-draw-presets-"+mode,"پیش‌تنظیم قلم‌مو")
    tap("خروجی")
    scroll_dialog_to("قالب تصویر")
    capture("45-fa-draw-export-"+mode,"قالب تصویر")
    # PNG format names are localized in Persian. Verify the actual rendered
    # lossless PNG compression control, not the English technical label.
    scroll_dialog_to("پی‌ان‌جی بدون اتلاف")
    capture("45-fa-draw-export-lossless-"+mode,"پی‌ان‌جی بدون اتلاف")
    print("PASS: actual Persian RTL Draw Brush/Export in",mode,"theme; median RGB",median,flush=True)

def curves(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Tone Curves","منحنی های تن")
    raw=read_ui()
    if find(raw,"انتخاب عکس‌ها") and not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("انتخاب",bottom=True)
    capture("46-fa-curves-"+mode,"ویرایش نور و کانال‌ها")
    raw=read_ui()
    cx,cy=bounds(find(raw,"ویرایش نور و کانال‌ها")[0])
    w,h,c,rows=decode_png((OUT/("46-fa-curves-"+mode+".png")).read_bytes())
    assert cx>w/2,"Curves heading is not RTL"
    assert find(raw,"ذخیره") and find(raw,"نتیجه"),"Missing localized preview and save"
    tap("جلوه‌ها")
    capture("46-fa-curves-looks-"+mode,"جلوه‌های سریع نور")
    scroll_dialog_to("روشن‌کردن سایه‌ها")
    tap("روشن‌کردن سایه‌ها")
    tap("خروجی")
    scroll_dialog_to("قالب تصویر")
    capture("46-fa-curves-export-"+mode,"قالب تصویر")
    print("PASS: actual Persian RTL Curves and native look in",mode,"theme",flush=True)

def ai_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("AI Tools","ابزارهای هوش مصنوعی")
    raw=read_ui()
    if find(raw,"پردازش تصاویر") and not find(raw,"StudioQA-1.png"):
        capture("47-fa-ai-home-"+mode,"ویرایش هوشمند")
        tap("پردازش تصاویر")
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("انتخاب",bottom=True)
    label="انتخاب مدل"
    capture("47-fa-ai-model-"+mode,label)
    raw=read_ui()
    w,h,c,rows=decode_png((OUT/("47-fa-ai-model-"+mode+".png")).read_bytes())
    cx,cy=bounds(find(raw,label)[0])
    assert cx>w/2,"AI Studio model heading is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"AI Studio glass theme mismatch")
    tap("مدل فعال")
    capture("47-fa-ai-library-"+mode,"کتابخانهٔ مدل‌ها")
    tap("نصب‌شده")
    capture("47-fa-ai-installed-"+mode,"کتابخانهٔ مدل‌ها")
    tap("بستن",bottom=True)
    tap("خروجی")
    capture("47-fa-ai-export-"+mode,"قالب خروجی")
    print("PASS: localized RTL AI Studio model library and Export",mode,median,flush=True)


def collage(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Collage Maker","کلاژ ساز")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        tap("انتخاب تصاویر")
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("StudioQA-2.png")
    tap("انتخاب",bottom=True)
    label="چیدمان عکس‌ها"
    capture("48-fa-collage-layout-"+mode,label)
    raw=read_ui()
    cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("48-fa-collage-layout-"+mode+".png")).read_bytes())
    assert cx>w/2,"Collage layout heading is not RTL"
    assert find(raw,"بوم کلاژ") and find(raw,"ذخیره"),"Missing localized native canvas or Save"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Collage glass panel theme mismatch")
    tap("سبک")
    capture("48-fa-collage-style-"+mode,"قاب‌های سریع")
    scroll_dialog_to("قاب تیره")
    tap("قاب تیره")
    tap("خروجی")
    capture("48-fa-collage-export-"+mode,"تنظیمات خروجی")
    print("PASS: actual Persian RTL Collage layout, quick frame and output",mode,median,flush=True)


def compare_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Compare","مقایسه")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        # Compare's actual empty-state button has a dedicated localized
        # two-image label, unlike the usual single-image picker.
        tap("دو تصویر برای شروع انتخاب کنید")
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("StudioQA-2.png")
    tap("انتخاب",bottom=True)
    label="حالت‌های مقایسه"
    capture("49-fa-compare-modes-"+mode,label)
    raw=read_ui()
    cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("49-fa-compare-modes-"+mode+".png")).read_bytes())
    assert cx>w/2,"Compare heading is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Compare glass theme mismatch")
    tap("تنظیم")
    raw=read_ui()
    if find(raw,"موقعیت تقسیم: ۵۰٪"):
        capture("49-fa-compare-adjust-"+mode,"موقعیت تقسیم: ۵۰٪")
        tap("۲۵٪")
        capture("49-fa-compare-25-"+mode,"موقعیت تقسیم: ۲۵٪")
    else:
        capture("49-fa-compare-adjust-"+mode,"موقعیت تقسیم: 50٪")
        tap("25٪")
        capture("49-fa-compare-25-"+mode,"موقعیت تقسیم: 25٪")
    tap("جزئیات")
    capture("49-fa-compare-details-"+mode,"جزئیات عکس‌ها")
    print("PASS: Persian RTL comparison tabs, real split and file details",mode,median,flush=True)


def watermark_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Watermarking","علامت‌گذاری")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("StudioQA-2.png")
    tap("انتخاب",bottom=True)
    label="انتخاب نشان"
    capture("50-fa-watermark-mark-"+mode,label)
    raw=read_ui()
    cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("50-fa-watermark-mark-"+mode+".png")).read_bytes())
    assert cx>w/2,"Watermark heading is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Watermark panel theme mismatch")
    assert find(raw,"ذخیره"),"Missing localized Save"
    tap("موقعیت")
    capture("50-fa-watermark-placement-"+mode,"موقعیت‌های سریع")
    tap("تک نشان وسط")
    capture("50-fa-watermark-center-"+mode,"موقعیت‌های سریع")
    tap("سبک")
    capture("50-fa-watermark-style-"+mode,"ظاهر نشان")
    tap("خروجی")
    capture("50-fa-watermark-export-"+mode,"تنظیمات خروجی")
    print("PASS: actual Persian RTL watermark tabs and native placement in",mode,median,flush=True)


def stitch_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Image Stitching","ترکیب تصاویر")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("StudioQA-2.png")
    tap("انتخاب",bottom=True)
    label="چیدمان عکس‌ها"
    capture("51-fa-stitch-photos-"+mode,label)
    raw=read_ui()
    cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("51-fa-stitch-photos-"+mode+".png")).read_bytes())
    assert cx>w/2,"Stitch title is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Stitch glass theme mismatch")
    assert find(raw,"ذخیره"),"Missing localized Save"
    tap("ترکیب")
    capture("51-fa-stitch-join-"+mode,"انتخاب روش ترکیب")
    tap("درزها")
    capture("51-fa-stitch-seams-"+mode,"درزهای سریع")
    tap("فاصله تیره")
    capture("51-fa-stitch-noir-"+mode,"درزهای سریع")
    tap("خروجی")
    capture("51-fa-stitch-export-"+mode,"تنظیمات خروجی")
    print("PASS: actual Persian RTL Stitch Studio tabs and preset",mode,median,flush=True)


def stack_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Image Stacking","انباشتن تصویر")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png")
    tap("StudioQA-1.png")
    tap("StudioQA-2.png")
    tap("انتخاب",bottom=True)
    label="چیدمان لایه‌ها"
    capture("53-fa-stack-photos-"+mode,label)
    raw=read_ui()
    cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("53-fa-stack-photos-"+mode+".png")).read_bytes())
    assert cx>w/2,"Stack title is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2)
                   for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Stack glass theme mismatch")
    assert find(raw,"ذخیره"),"Missing localized Save"
    tap("لایه‌ها")
    capture("53-fa-stack-layers-"+mode,"ترکیب سریع")
    tap("ترکیب برابر")
    capture("53-fa-stack-even-"+mode,"ترکیب سریع")
    tap("اندازه")
    capture("53-fa-stack-size-"+mode,"اندازه بوم")
    tap("خروجی")
    capture("53-fa-stack-export-"+mode,"تنظیمات خروجی")
    print("PASS: actual Persian RTL Stack Studio tabs and blend preset",mode,median,flush=True)


def split_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Image Splitting","تقسیم تصویر")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png");tap("StudioQA-1.png");tap("انتخاب",bottom=True)
    label="شبکه‌های سریع"
    capture("54-fa-split-grid-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("54-fa-split-grid-"+mode+".png")).read_bytes())
    assert cx>w/2,"Split heading is not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Split glass theme mismatch")
    assert find(raw,"ذخیره"),"Missing localized Save"
    tap("بخش‌ها");capture("54-fa-split-parts-"+mode,"بخش‌های واقعی تصویر")
    tap("خروجی");capture("54-fa-split-export-"+mode,"تنظیمات خروجی")
    print("PASS: real Persian Split Studio RTL tabs and theme",mode,median,flush=True)


def markup_studio(mode):
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_open("Markup Layers","لایه های نشانه گذاری")
    raw=read_ui()
    if not find(raw,"StudioQA-1.png"):
        tap("انتخاب عکس‌ها",bottom=True)
    wait_for("StudioQA-1.png");tap("StudioQA-1.png");tap("انتخاب",bottom=True)
    capture("55-fa-markup-canvas-"+mode,"بوم لایه‌ها")
    tap("افزودن لایه");capture("55-fa-markup-add-"+mode,"افزودن متن")
    adb("shell","input","keyevent","KEYCODE_BACK")
    tap("ویژگی‌ها")
    label="تنظیمات بوم"
    capture("55-fa-markup-properties-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("55-fa-markup-properties-"+mode+".png")).read_bytes())
    assert cx>w/2,"Markup heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Markup glass theme mismatch")
    tap("منو");capture("55-fa-markup-menu-"+mode,"تنظیمات منوی لایه")
    tap("خروجی");capture("55-fa-markup-export-"+mode,"خروجی و پروژه")
    print("PASS: native Persian Markup canvas, add menu, property tabs and theme",mode,median,flush=True)


def rename_studio(mode):
    from glass_b30_smoke import fa_home
    adb("shell","cmd","uimode","night",mode)
    time.sleep(2)
    fa_home();tap("انتخاب عکس‌ها");tap("مرور عکس‌ها")
    wait_for("StudioQA-1.png");tap("StudioQA-1.png");tap("StudioQA-2.png");tap("انتخاب",bottom=True)
    wait_for("ادامه");tap("ادامه",bottom=True)
    raw=read_ui()
    if find(raw,"بازبینی ترتیب") and not find(raw,"عملیات را انتخاب کنید"):tap("ادامه",bottom=True)
    raw=wait_for("عملیات را انتخاب کنید")
    label="تغییر نام دسته ای"
    if not find(raw,label):
        if find(raw,"جستجوی ابزار"):
            tap("جستجوی ابزار");adb("shell","input","text","Batch%sRename");adb("shell","input","keyevent","KEYCODE_BACK")
        else:scroll_dialog_to(label)
    tap(label,bottom=True)
    heading="خلاصه گروه"
    capture("56-fa-rename-rules-"+mode,heading)
    raw=read_ui();cx,cy=bounds(find(raw,heading)[0]);w,h,c,rows=decode_png((OUT/("56-fa-rename-rules-"+mode+".png")).read_bytes())
    assert cx>w/2,"Rename heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Rename glass theme mismatch")
    tap("شماره‌گذاری");capture("56-fa-rename-numbered-"+mode,"IMG_001.png")
    tap("بازبینی");scroll_dialog_to("IMG_002.png");capture("56-fa-rename-review-"+mode,"IMG_002.png")
    assert find(read_ui(),"تغییر نام دهید"),"Localized Rename action absent"
    print("PASS: native Persian Rename Studio preset and review, RTL theme",mode,median,flush=True)


def edit_exif_studio(mode):
    from glass_gallery import seed_exif_photo,open_exif_photo
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    seed_exif_photo();open_exif_photo("fa")
    label="خلاصه فراداده"
    capture("57-fa-exif-overview-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("57-fa-exif-overview-"+mode+".png")).read_bytes())
    assert cx>w/2,"Metadata heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Metadata glass theme mismatch")
    tap("برچسب‌ها");capture("57-fa-exif-library-"+mode,"کتابخانه برچسب‌ها")
    scroll_dialog_to("ویرایش برچسب‌ها");tap("ویرایش برچسب‌ها");capture("57-fa-exif-search-"+mode,"جستجوی برچسب‌ها")
    scroll_dialog_to("StudioQA Artist")
    assert any(n.get("class")=="android.widget.EditText" for n in find(read_ui(),"StudioQA Artist")),"Real editable JPEG metadata missing from Persian sheet"
    print("PASS: actual Persian metadata studio, search and RTL theme",mode,median,flush=True)


def privacy_studio(mode):
    from glass_gallery import seed_privacy_photos,open_privacy_photos
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    seed_privacy_photos();open_privacy_photos("fa")
    label="طرح حذف فراداده"
    capture("58-fa-privacy-plan-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("58-fa-privacy-plan-"+mode+".png")).read_bytes())
    assert cx>w/2,"Privacy plan heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Privacy glass theme mismatch")
    scroll_dialog_to("فقط مکان");tap("فقط مکان")
    tap("بازبینی");capture("58-fa-privacy-review-"+mode,"بازبینی برچسب‌های متاثر")
    tap("فرادادهٔ تصویر را جایگزین کنید");scroll_dialog_to("پروفایل دوربین");capture("58-fa-privacy-replace-"+mode,"پروفایل دوربین")
    print("PASS: Persian batch privacy plan, audit and native replacement in",mode,"theme",median,flush=True)



def compression_lab_studio(mode):
    from glass_gallery import open_compression_lab
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    open_compression_lab("fa")
    label="نتایج اندازه‌گیری"
    capture("59-fa-lab-results-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("59-fa-lab-results-"+mode+".png")).read_bytes())
    assert cx>w/2,"Compression Studio heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Compression Studio glass theme mismatch")
    scroll_dialog_to("کمترین حجم");capture("59-fa-lab-ranking-"+mode,"کمترین حجم")
    tap("آماده‌سازی");capture("59-fa-lab-setup-"+mode,"تنظیم مقایسه")
    print("PASS: Persian compression result and setup in",mode,"theme",median,flush=True)


def duplicate_studio(mode):
    from glass_gallery import open_duplicate_studio, seed_duplicate_fixtures
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    seed_duplicate_fixtures()
    open_duplicate_studio("fa")
    label="استودیوی تصاویر تکراری"
    capture("60-fa-duplicate-scan-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("60-fa-duplicate-scan-"+mode+".png")).read_bytes())
    assert cx>w/2,"Duplicate Studio heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"Duplicate Studio glass theme mismatch")
    scroll_dialog_to("فقط کپی های دقیق");tap("فقط کپی های دقیق");time.sleep(4)
    tap("بازبینی");capture("60-fa-duplicate-review-"+mode,"گروه‌های شناسایی‌شده")
    scroll_dialog_to("StudioDuplicateQA-1.png")
    capture("60-fa-duplicate-group-"+mode,"StudioDuplicateQA-1.png")
    print("PASS: Persian duplicate scan and review in",mode,"theme",median,flush=True)

def ocr_studio(mode):
    from glass_gallery import seed_ocr_fixture, open_ocr_studio, wait_ocr_text
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    seed_ocr_fixture()
    open_ocr_studio("fa")
    assert wait_ocr_text()=="IMAGE STUDIO 2026\n\nOCR TEST 12345"
    label="متن شناسایی‌شده"
    capture("61-fa-ocr-text-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("61-fa-ocr-text-"+mode+".png")).read_bytes())
    assert cx>w/2,"OCR result heading not RTL"
    samples=sorted(sum(rows[y][x*c:x*c+3])/3 for y in range(cy-6,cy+7,2) for x in range(int(w*.10),int(w*.22),3))
    median=samples[len(samples)//2]
    assert (median>190 if mode=="no" else median<105),(mode,median,"OCR Studio glass theme mismatch")
    tap("تصویر");capture("61-fa-ocr-image-"+mode,"آماده‌سازی تصویر")
    tap("موتور");capture("61-fa-ocr-engine-"+mode,"تنظیم تشخیص متن")
    tap("متن");capture("61-fa-ocr-return-"+mode,label)
    print("PASS: Persian RTL studio tabs and actual English OCR fixture in",mode,"theme",median,flush=True)

def color_studio(mode):
    from glass_gallery import seed_color_fixture, open_color_studio, sample_color_patch
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    seed_color_fixture();open_color_studio("fa")
    expected=sample_color_patch((220,48,76))
    label="رنگ نمونه‌برداری‌شده"
    capture("62-fa-color-sample-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,label)[0])
    w,h,c,rows=decode_png((OUT/("62-fa-color-sample-"+mode+".png")).read_bytes())
    assert cx>w/2,"Color Studio sampled heading not RTL"
    tap("افزودن به پالت");tap("پالت")
    capture("62-fa-color-palette-"+mode,"کپی پالت")
    assert find(read_ui(),expected),"Real sampled color missing in Persian palette"
    tap("نمونه");capture("62-fa-color-return-"+mode,label)
    print("PASS: Persian RTL Color Studio and actual hex in",mode,"theme",flush=True)

def gallery_studio(mode):
    from glass_gallery import seed_gallery_studio, open_gallery_studio, select_gallery63_album, choose_gallery_png, assert_gallery_selection
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    paths=seed_gallery_studio();original=adb("shell","sha256sum",*paths)
    open_gallery_studio("fa")
    capture("63-fa-gallery-all-"+mode,"کتابخانهٔ شما")
    raw=read_ui();cx,cy=bounds(find(raw,"کتابخانهٔ شما")[0])
    w,h,c,rows=decode_png((OUT/("63-fa-gallery-all-"+mode+".png")).read_bytes())
    assert cx>w/2,"Gallery header is not RTL"
    select_gallery63_album("fa");wait_for("StudioGalleryJPG.jpg")
    assert not find(read_ui(),"StudioGalleryOther.png")
    choose_gallery_png("fa")
    assert_gallery_selection("fa")
    snapshot("63-fa-gallery-selection-"+mode)
    adb("shell","input","keyevent","KEYCODE_BACK")
    assert adb("shell","sha256sum",*paths)==original
    print("PASS: Persian RTL Gallery actual scoped PNG selection in",mode,"theme",flush=True)

def image_preview_studio(mode):
    from glass_gallery import seed_image_preview_fixture, open_image_preview_studio, pick_preview_shape
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    paths=seed_image_preview_fixture();original=adb("shell","sha256sum",*paths)
    open_image_preview_studio("fa")
    capture("64-fa-preview-browse-"+mode,"مرور")
    pick_preview_shape("portrait","fa")
    label="انتخاب بر اساس ابعاد"
    capture("64-fa-preview-portrait-"+mode,label)
    raw=read_ui();cx,cy=bounds(find(raw,"مرور")[0])
    w,h,c,rows=decode_png((OUT/("64-fa-preview-portrait-"+mode+".png")).read_bytes())
    assert cx>w/2,"Preview browse segment is not RTL"
    assert find(raw,"StudioInspect64-Portrait.png")
    assert adb("shell","sha256sum",*paths)==original
    print("PASS: Persian RTL Preview actual portrait selection and exact dimensions in",mode,"theme",flush=True)

def pdf_pin_studio(mode):
    from glass_b30_smoke import fa_home
    adb("shell","cmd","uimode","night",mode);time.sleep(2)
    fa_home();tap("استودیو پی‌دی‌اف")
    tap("سنجاق‌شده‌ها")
    capture("65-fa-pdf-empty-"+mode,"مرور ابزارهای پی‌دی‌اف")
    tap("مرور ابزارهای پی‌دی‌اف")
    tap("سنجاق کردن تصاویر به پی‌دی‌اف")
    tap("سنجاق‌شده‌ها")
    capture("65-fa-pdf-pinned-"+mode,"برداشتن سنجاق تصاویر به پی‌دی‌اف")
    raw=read_ui();cx,cy=bounds(find(raw,"فضای کار")[0])
    w,h,c,rows=decode_png((OUT/("65-fa-pdf-pinned-"+mode+".png")).read_bytes())
    assert cx>w/2,"PDF workspace segments are not RTL"
    tap("برداشتن سنجاق تصاویر به پی‌دی‌اف")
    capture("65-fa-pdf-cleared-"+mode,"مرور ابزارهای پی‌دی‌اف")
    print("PASS: Persian RTL PDF pin and unpin in",mode,"theme",flush=True)

if __name__=="__main__":
    # This dedicated disposable AVD starts with default System theme. Set
    # Android light explicitly before onboarding; no user data is involved.
    adb("shell","cmd","uimode","night","no")
    launch_home()
    seed_photos()
    adb("shell","pm","grant",PKG,"android.permission.READ_MEDIA_IMAGES")
    adb("shell","cmd","locale","set-app-locales",PKG,"--user","0","--locales","fa")
    import sys
    modes = ("no","yes")
    if "--mode" in sys.argv[2:]:
        modes = ({"theme-light":"no","theme-dark":"yes"}[sys.argv[sys.argv.index("--mode")+1]],)
    for mode in modes:
        settings_catalog(locale="fa", mode=mode)
    for check in (cutter, draw, curves, ai_studio, collage, compare_studio, watermark_studio, stitch_studio, stack_studio, split_studio, markup_studio, rename_studio, edit_exif_studio, privacy_studio, compression_lab_studio, duplicate_studio, ocr_studio, color_studio, gallery_studio, image_preview_studio, pdf_pin_studio):
        for mode in modes:
            check(mode)
