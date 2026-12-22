#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""四模型《12》数字样稿对比：MOSS / Anima / Z-Image / Krea-2。"""
import json
import os
import subprocess
import sys
import time
from PIL import Image, ImageDraw, ImageFont

COMFY = r"E:/ComfyUI"
OUT_ROOT = r"E:/ComfyUI/ComfyUI/output"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PREV = os.path.join(ROOT, "art", "numeral12")
SEED = 20261221
PREFIX_BASE = "fangao-numeral12"

POS = (
    "An elegant, tall, slender classical serif numeral \"12\" — the only content in the entire image. "
    "Renaissance-era fine book typography proportions, clear and dignified, moderate stroke contrast, "
    "natural flowing serifs, no calligraphic flourishes and no ornaments. "
    "The numerals are painted in deep burnt umber / dark brown oil pigment with a few restrained "
    "pale ochre-gold paint highlights along the strokes. Fine, natural oil-paint brush texture on the "
    "surface, as if hand-painted with a brush on canvas; warm ochre-yellow Post-Impressionist palette, "
    "handcrafted painterly texture. The silhouette of the numerals stays crisp, sharp and clearly legible. "
    "Single isolated numeral \"12\" centered, straight-on, flat front view, no perspective distortion, "
    "occupying about 70 percent of the frame with generous even margins. "
    "Plain clean warm off-white cream background, subtle canvas grain only, no other elements."
)
NEG = (
    "thin strokes, illegible numerals, distorted typography, handwritten calligraphy, medieval manuscript, "
    "parchment texture, metallic gold, 3D embossed letters, excessive ornaments, baroque decoration, "
    "glowing effects, strong drop shadow, rough unreadable edges, excessive paint splashes, background objects, "
    "extra text, watermark, letters, words, other numbers, extra digits, symbols, border, badges, frame, "
    "decorative flourishes, metal relief, complex scene, photograph, 3d render"
)
NOTE = ("design a classical serif numeral font specimen for an original card game. The artwork contains only "
        "the number 12. Numeral body painted in deep burnt umber oil pigment with restrained pale ochre-gold "
        "highlights, fine oil paint brush texture, Post-Impressionist warm ochre-yellow palette, crisp readable "
        "silhouette, centered, flat front view, 70% of frame, clean warm off-white cream background.")


def run_model(key, cmd, name):
    t0 = time.time()
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=600)
    elapsed = time.time() - t0
    if r.returncode != 0:
        print(key, "FAIL", (r.stderr or r.stdout)[-1000:])
        return None
    try:
        data = json.loads(r.stdout[r.stdout.index("{"):])
    except Exception:
        print(key, "BAD JSON", r.stdout[-500:])
        return None
    imgs = data.get("images") or []
    if not imgs:
        print(key, "NO IMAGE", r.stdout[-500:])
        return None
    img = imgs[0].replace("/", os.sep)
    print("%s ok %.1fs -> %s" % (key, elapsed, img), flush=True)
    return {"key": key, "name": name, "seconds": round(elapsed, 1), "image": img}


def main():
    os.makedirs(PREV, exist_ok=True)
    jobs = [
        ("moss", "MOSS-Image", [sys.executable, "moss_gen.py",
                               "--prompt", POS, "--negative", NEG,
                               "--size", "1024x1024", "--seed", str(SEED),
                               "--steps", "25", "--cfg", "2.5",
                               "--sampler", "er_sde", "--scheduler", "simple",
                               "--prefix", PREFIX_BASE + "/moss_num12"]),
        ("anima", "Anima Turbo", [sys.executable, "anima_gen.py",
                                 "--prompt", POS, "--negative", NEG,
                                 "--workflow", "fast", "--size", "1024x1024",
                                 "--seed", str(SEED), "--prefix", PREFIX_BASE + "/anima_num12"]),
        ("zimage", "Z-Image Turbo", [sys.executable, "zimage_gen.py",
                                     "--prompt", POS + " Avoid: " + NEG,
                                     "--size", "1024x1024", "--seed", str(SEED),
                                     "--prefix", PREFIX_BASE + "/zimage_num12"]),
        ("krea", "Krea-2 LoRA 0.5", [sys.executable, "krea_gen.py",
                                    "--prompt", NOTE + " Avoid: " + NEG,
                                    "--size", "1024x1024", "--seed", str(SEED),
                                    "--steps", "8", "--cfg", "1.0",
                                    "--sampler", "euler", "--scheduler", "simple",
                                    "--lora-strength", "0.5",
                                    "--prefix", PREFIX_BASE + "/krea_num12"]),
    ]
    results = []
    for key, name, cmd in jobs:
        res = run_model(key, cmd, name)
        if res:
            results.append(res)
    with open(os.path.join(PREV, "results.json"), "w", encoding="utf-8") as f:
        json.dump(results, f, ensure_ascii=False, indent=2)

    if not results:
        sys.exit("all models failed")
    try:
        ft = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 30)
        fm = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 20)
    except Exception:
        ft = fm = ImageFont.load_default()
    tile = 512
    pad = 24
    sheet = Image.new("RGB", (pad * 3 + tile * 2, 78 + pad * 3 + (tile + 52) * 2), (22, 23, 30))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 20), "《12》数字字体样稿 · 四模型对比（同提示词 / seed 20261221 / 1024²）",
           font=ft, fill=(242, 234, 216))
    for i, r in enumerate(results):
        col, row = i % 2, i // 2
        x = pad + col * (tile + pad)
        y = 78 + row * (tile + 52 + pad)
        try:
            im = Image.open(r["image"]).convert("RGB").resize((tile, tile), Image.LANCZOS)
            sheet.paste(im, (x, y))
        except Exception as e:
            d.text((x + 20, y + 20), "load fail: %s" % e, font=fm, fill=(255, 120, 120))
        d.text((x + 4, y + tile + 10), "%s  ·  %.1fs" % (r["name"], r["seconds"]),
               font=fm, fill=(228, 218, 196))
    out = os.path.join(PREV, "compare_numeral12.png")
    sheet.save(out)
    print("saved", out)


if __name__ == "__main__":
    main()
