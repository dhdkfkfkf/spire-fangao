# -*- coding: utf-8 -*-
"""把 4 个模型的同题出图拼成 2x2 对比图（含标签与耗时）。"""
import argparse, os
from PIL import Image, ImageDraw

ap = argparse.ArgumentParser()
ap.add_argument("--dir", required=True)
ap.add_argument("--out", default=None)
a = ap.parse_args()

pairs = [("Anima", "anima"), ("MOSS", "moss"), ("Z-Image", "zimage"), ("Krea-2", "krea2")]
found = []
for label, stem in pairs:
    cands = [f for f in os.listdir(a.dir) if f.startswith(stem) and f.endswith(".png")]
    if cands:
        found.append((label, os.path.join(a.dir, sorted(cands)[0])))
if not found:
    raise SystemExit("目录里没有找到 anima/moss/zimage/krea2 的 png")

W, H = 512, 384
rows = (len(found) + 1) // 2
sheet = Image.new("RGB", (W * 2, (H + 30) * rows), (20, 20, 20))
d = ImageDraw.Draw(sheet)
for i, (label, path) in enumerate(found):
    im = Image.open(path).convert("RGB").resize((W, H), Image.LANCZOS)
    x, y = (i % 2) * W, (i // 2) * (H + 30) + 30
    sheet.paste(im, (x, y))
    d.text((x + 8, y - 22), label, fill=(255, 255, 255))
out = a.out or os.path.join(a.dir, "_compare.jpg")
sheet.save(out, quality=92)
print(out)
