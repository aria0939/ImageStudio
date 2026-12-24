#!/usr/bin/env python3
"""Exercise manual Crop and Compress independently on the installed app."""
import glass_gallery as g
g.adb("shell","pm","grant",g.PKG,"android.permission.READ_MEDIA_IMAGES")
g.seed_photos()
failed=[]
for name,fn in [("manual-crop",g.legacy_tool_picker),("compress-export",g.compress_and_export)]:
    try:
        fn()
    except Exception as e:
        print(f"FAILED {name}: {e}",flush=True)
        failed.append(name)
        try:g.snapshot("failed-"+name)
        except Exception:pass
assert not failed,"Incomplete Crop/Compress checks: "+", ".join(failed)
