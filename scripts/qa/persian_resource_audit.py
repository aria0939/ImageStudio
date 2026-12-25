"""Validate Persian resource coverage (actual engine keys stay invariant)."""
from pathlib import Path
import xml.etree.ElementTree as ET
import re, collections
base=Path("core/resources/src/main/res")
def index(folder):
    result={}
    for path in folder.glob("*.xml"):
        for node in ET.parse(path).getroot():
            if node.tag not in ("string","plurals","string-array"): continue
            name=node.get("name")
            if not name: continue
            assert name not in result, f"Duplicate resource {name}: {path}"
            result[name]=node
    return result
en=index(base/"values")
fa=index(base/"values-fa")
allowed={"key_ocr_engine_language_value"} # engine identifiers, not visible text
missing={k for k,v in en.items() if v.get("translatable","true")!="false" and k not in fa}-allowed
assert not missing, f"Missing Persian translations: {missing}"
# Menu/primary workspace strings must be Persian. Keep actual file names and raw legal text unchanged.
for k,v in fa.items():
    if not k.startswith("studio_"): continue
    text="".join(v.itertext())
    text=re.sub(r"%[\d$.*+-]*[a-zA-Z]","",text)
    assert not re.search(r"[A-Za-z]{2,}",text), f"English studio label {k}: {text}"
print(f"PASS: {len(fa)} Persian resource entries; no ordinary translatable English fallback")
