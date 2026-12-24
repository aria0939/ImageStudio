#!/usr/bin/env python3
"""Actual PDF catalogue/workspace rerun on unchanged B30 app source."""
import glass_gallery as g
import time
def clean_launch():
 original()
 r=g.read_ui()
 if g.find(r,"Weblate") and g.find(r,"Dismiss Forever"):
  # The observed optional contribution prompt intercepted the original Home tap.
  g.tap("Dismiss Forever")
  g.wait_for("Start with an image")
 assert not (g.find(g.read_ui(),"Weblate") and g.find(g.read_ui(),"Got it")), "Weblate prompt still covers Home"
original=g.launch_home
g.launch_home=clean_launch
g.pdf_create()
print("PASS: actual PDF Studio workspace, PDF-specific catalogue and Images to PDF entry",flush=True)
