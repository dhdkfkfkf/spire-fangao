#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成死亡图片（corpse）与篝火立绘（shoulder/rest）的 MOSS 原图。

输出：
  art/char_rest_corpse/raw/corpse.png   1344x576
  art/char_rest_corpse/raw/rest.png     1344x800
"""
import json
import os
import shutil
import subprocess
import sys
import time

COMFY = r"E:/ComfyUI"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "art", "char_rest_corpse", "raw")

STYLE = (
    "Post-Impressionist oil painting style inspired by Vincent van Gogh, thick directional impasto brushstrokes, "
    "visible canvas texture, bold dark contour outline, deep ultramarine and cobalt blue, chrome yellow, burnt sienna "
    "and warm ochre palette, hand-painted on canvas, 19th-century painterly detail"
)
CHAR = (
    "a 19th-century mathematician inspired by Vincent van Gogh: neat red hair and red beard, a brass monocle, "
    "wearing a buttoned deep ultramarine scholar's long coat with brass buttons and fine golden ruler markings, "
    "dark trousers and worn brown boots"
)
NEG = (
    "text, letters, numbers, typography, watermark, signature, frame, border, UI, multiple characters, two people, "
    "photo, photorealistic, 3d render, CGI, anime, cartoon, chibi, smooth airbrush, blurry, low quality, "
    "busy background, scenery, buildings, extra limbs, extra arms, extra hands, deformed hands, bad anatomy, cropped limbs"
)

CORPSE_PROMPT = (
    STYLE + ". A full-body character lying flat on the ground horizontally along the bottom of a wide image, head on the right "
    "and boots on the left, eyes closed, peaceful exhausted expression. " + CHAR + ". "
    "The long blue coat is spread out on the ground; his right hand rests limply on the ground, a brass drafting compass and "
    "a brass folding ruler lie dropped beside him. "
    "Single character, entire body visible with margins on all sides, centered low in the frame, isolated on a plain flat "
    "dark charcoal background, no shadow, no blood, no ground scenery, no text, no frame."
)
CORPSE_NEG = NEG + ", standing, walking, sitting, fire, landscape, bright background, white background"

REST_PROMPT = (
    STYLE + ". A full-body character sitting on the ground in the lower-left area of a wide image, body facing right toward an "
    "unseen campfire, knees bent in a relaxed seated pose, leaning slightly forward with one hand resting on his knee, "
    "holding a small brass drafting compass in the other hand, calm tired expression with softly closed eyes. " + CHAR + ". "
    "Warm orange campfire glow rim-lighting his right side and face, soft shadows. "
    "Single character, full body visible, sitting low in the bottom-left, upper and right areas completely empty, "
    "isolated on a plain flat dark charcoal background, no campfire, no logs, no scenery, no text, no frame."
)
REST_NEG = NEG + ", standing, walking, running, campfire fire, flames, logs, landscape, bright background, white background"


def run(prompt, neg, prefix, seed, size, out_path):
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    cmd = [sys.executable, "moss_gen.py",
           "--prompt", prompt, "--negative", neg,
           "--size", size, "--seed", str(seed),
           "--steps", "25", "--cfg", "2.5",
           "--sampler", "er_sde", "--scheduler", "simple",
           "--prefix", prefix]
    t0 = time.time()
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=1200)
    if r.returncode != 0:
        raise RuntimeError((r.stderr or r.stdout)[-1200:])
    data = json.loads(r.stdout[r.stdout.index("{"):])
    imgs = data.get("images") or []
    if not imgs:
        raise RuntimeError("no image: " + r.stdout[-500:])
    shutil.copyfile(imgs[0], out_path)
    print("ok", os.path.basename(out_path), "%.1fs" % (time.time() - t0), "->", out_path, flush=True)


def main():
    os.makedirs(RAW, exist_ok=True)
    jobs = [
        ("corpse.png", CORPSE_PROMPT, CORPSE_NEG, "fangao-rest-corpse/corpse", 20261222, "1344x576"),
        ("rest.png", REST_PROMPT, REST_NEG, "fangao-rest-corpse/rest", 20261222, "1344x800"),
    ]
    for fn, pos, neg, prefix, seed, size in jobs:
        out = os.path.join(RAW, fn)
        if os.path.exists(out) and os.path.getsize(out) > 10000 and "--force" not in sys.argv:
            print("skip existing", out, flush=True)
            continue
        run(pos, neg, prefix, seed, size, out)


if __name__ == "__main__":
    main()
