#!/usr/bin/env python3
"""Source inventory of public Screen routes on the Android 35 audit emulator."""
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

repo = Path(sys.argv[1])
output = Path(sys.argv[2])
screen = (repo / "core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/utils/navigation/Screen.kt").read_text()
strings = {}
for path in sorted((repo / "core/resources/src/main/res/values").glob("strings*.xml")):
    for el in ET.parse(path).getroot().findall("string"):
        strings[el.attrib["name"]] = "".join(el.itertext())
routes = []
pattern = re.compile(r'^([ \t]*)(?:data (?:class|object)|class) (\w+)(?:(?!\n\s*@Serializable)[\s\S])*?\s:\sScreen\(\s*(?://[^\n]*\n\s*)?id\s*=\s*([^,\n]+),\s*title\s*=\s*R\.string\.(\w+)', re.M)
for match in pattern.finditer(screen):
    indent, name, expr, key = match.groups()
    if expr.isdecimal():
        id_ = int(expr)
    elif name == "ComicToPdf" and expr.endswith("88 else 81"):
        id_ = 88
    else:
        continue
    group = "tool"
    if len(indent) > 4:
        group = "svg" if name in {"ImagesToSvg", "Editor", "Optimizer"} else "pdf"
    if name == "PalettePdfTool":
        group = "pdf"
    routes.append({"id": id_, "route": name, "group": group, "title_key": key, "title": strings[key]})
routes.sort(key=lambda r:r["id"])
ids = [r["id"] for r in routes]
assert len(ids) == len(set(ids)), f"duplicate device route ID: {ids}"
# If future versions add/remove routes, require updating the audit inventory.
assert ids == list(range(94)), f"missing or new public Screen IDs: {ids}"
output.parent.mkdir(parents=True, exist_ok=True)
output.write_text(json.dumps(routes, ensure_ascii=False, indent=2)+"\n")
print(f"{len(routes)} public screen IDs on Android 35 (source inventory, not runtime coverage)")
