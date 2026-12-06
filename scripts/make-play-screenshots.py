#!/usr/bin/env python3
"""Turn phone screenshots into Play-ready 1080x1920 PNGs.

Usage:
    python3 scripts/make-play-screenshots.py shot1.png shot2.png ...

Each input is scaled to fit inside 1080x1720 and centred on the app's dark
background, so the result is exactly 1080x1920 with no cropping of the UI.
"""
import os
import sys
from PIL import Image

BG = (11, 18, 32)
W, H = 1080, 1920
MAX_W, MAX_H = 1000, 1720
OUT_DIR = "/downloads/play"


def convert(path):
    img = Image.open(path).convert("RGB")
    scale = min(MAX_W / img.width, MAX_H / img.height)
    img = img.resize((int(img.width * scale), int(img.height * scale)), Image.LANCZOS)
    canvas = Image.new("RGB", (W, H), BG)
    canvas.paste(img, ((W - img.width) // 2, (H - img.height) // 2))
    os.makedirs(OUT_DIR, exist_ok=True)
    out = os.path.join(OUT_DIR, os.path.splitext(os.path.basename(path))[0] + "-1080x1920.png")
    canvas.save(out, "PNG")
    print(out)


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    for p in sys.argv[1:]:
        convert(p)
