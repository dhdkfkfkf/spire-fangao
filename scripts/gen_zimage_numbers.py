#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""用 Z-Image Turbo 生成 1-12 数字样稿（同 seed / 同提示词模板）。"""
import glob
import json
import os
import subprocess
import sys
import time

COMFY = r"E:/ComfyUI"
OUT_ROOT = r"E:/ComfyUI/ComfyUI/output/fangao-numeral12"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOG = os.path.join(ROOT, "art", "numeral12", "zimage_numbers.jsonl")
SEED = 20261221

NEG = (
    "thin strokes, illegible numerals, distorted typography, handwritten calligraphy, medieval manuscript, "
    "parchment texture, metallic gold, 3D embossed letters, excessive ornaments, baroque decoration, "
    "glowing effects, strong drop shadow, rough unreadable edges, excessive paint splashes, background objects, "
    "extra text, watermark, letters, words, other numbers, extra digits, symbols, border, badges, frame, "
    "decorative flourishes, metal relief, complex scene, photograph, 3d render"
)


def positive(n):
    return (
        "An elegant, tall, slender classical serif numeral \"%s\" — the only content in the entire image. "
        "Renaissance-era fine book typography proportions, clear and dignified, moderate stroke contrast, "
        "natural flowing serifs, no calligraphic flourishes and no ornaments. "
        "The numeral is painted in deep burnt umber / dark brown oil pigment with a few restrained "
        "pale ochre-gold paint highlights along the strokes. Fine, natural oil-paint brush texture on the "
        "surface, as if hand-painted with a brush on canvas; warm ochre-yellow Post-Impressionist palette, "
        "handcrafted painterly texture. The silhouette of the numeral stays crisp, sharp and clearly legible. "
        "Single isolated numeral \"%s\" centered, straight-on, flat front view, no perspective distortion, "
        "occupying about 70 percent of the frame with generous even margins. "
        "Plain clean warm off-white cream background, subtle canvas grain only, no other elements. "
        "Avoid: %s" % (n, n, NEG)
    )


def main():
    os.makedirs(os.path.join(ROOT, "art", "numeral12"), exist_ok=True)
    for n in range(1, 13):
        existing = sorted(glob.glob(os.path.join(OUT_ROOT, "zimage_num_%d_*.png" % n)))
        if existing:
            print("skip existing", n, existing[0], flush=True)
            continue
        cmd = [sys.executable, "zimage_gen.py",
               "--prompt", positive(n),
               "--size", "1024x1024",
               "--seed", str(SEED),
               "--prefix", "fangao-numeral12/zimage_num_%d" % n]
        print("gen", n, flush=True)
        t0 = time.time()
        r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=600)
        elapsed = time.time() - t0
        rec = {"n": n, "seconds": round(elapsed, 1), "seed": SEED}
        if r.returncode != 0:
            rec["status"] = "error"
            rec["error"] = (r.stderr or r.stdout)[-1000:]
            print("FAIL", n, rec["error"], flush=True)
        else:
            try:
                data = json.loads(r.stdout[r.stdout.index("{"):])
                imgs = data.get("images") or []
                rec["status"] = "ok"
                rec["image"] = imgs[0] if imgs else None
                print("ok %.1fs -> %s" % (elapsed, rec["image"]), flush=True)
            except Exception as e:
                rec["status"] = "error"
                rec["error"] = str(e) + " " + r.stdout[-400:]
                print("FAIL parse", n, rec["error"], flush=True)
        with open(LOG, "a", encoding="utf-8") as f:
            f.write(json.dumps(rec, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
