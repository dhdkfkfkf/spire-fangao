#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成通关动画四张原图（背景 + 3 分镜），MOSS-Image，后续裁成 1920x1200。

输出：
  art/cutscene/raw/bg.png / panel1.png / panel2.png / panel3.png  (1280x800)
"""
import json
import os
import shutil
import subprocess
import sys
import time

COMFY = r"E:/ComfyUI"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "art", "cutscene", "raw")

STYLE = (
    "Post-Impressionist oil painting style inspired by Vincent van Gogh, thick directional impasto brushstrokes, "
    "visible canvas texture, bold dark contour lines, deep ultramarine and cobalt blue, chrome yellow, vivid orange, "
    "burnt sienna and warm ochre palette, emotionally charged color, cinematic wide 16:10 illustration"
)
CHAR = (
    "Vincent van Gogh as a 19th-century mathematician: red hair and beard, brass monocle, deep ultramarine scholar's "
    "long coat with brass buttons and fine golden ruler markings, dark trousers and boots"
)
NEG = (
    "text, letters, typography, watermark, signature, caption, UI, frame, border, card frame, logo, photo, "
    "photorealistic, 3d render, CGI, anime, cartoon, chibi, smooth airbrush, blurry, low quality, deformed hands, "
    "extra limbs, extra arms, extra hands, multiple people, crowd"
)

JOBS = [
    ("bg.png",
     STYLE + ". A quiet night scene in Arles: the Yellow House with warm glowing windows on the lower right, a huge "
     "swirling starry night sky filling the upper frame with luminous golden stars, halos and a crescent moon, a tall dark "
     "cypress silhouette on the left, empty street in cool blue shadows. No people, no text, no border. Wide cinematic 16:10 composition.",
     NEG + ", people, character, daytime, bright sun, snow"),
    ("panel1.png",
     STYLE + ". " + CHAR + " standing in profile facing right before a giant dark chalkboard that merges into a swirling starry "
     "night sky, drawing luminous golden geometric circles, triangles, a golden ratio spiral and constellations with a large "
     "brass drafting compass. Warm candle glow along his face and coat, golden lines glowing against deep ultramarine and "
     "starry night swirls. Full scene illustration, wide cinematic 16:10, no text, no border.",
     NEG + ", modern classroom, computer, neon, bright white background"),
    ("panel2.png",
     STYLE + ". " + CHAR + " in a burst of creative frenzy painting at a wooden easel with a long-handled brush in his right "
     "hand; a wooden painter's palette with glowing crimson, chrome yellow and ultramarine paint in his left hand; the distant "
     "Spire tower dissolves into swirling golden stars, sunflowers and thick paint strokes on the right; paint splashes of "
     "crimson, yellow, green and blue across his blue coat and the air; swirling starry night sky with turbulent brushwork; "
     "dynamic diagonal composition, full scene illustration, wide cinematic 16:10, no text, no border.",
     NEG + ", calm standing pose, empty hands, modern city, indoor office, bright white background"),
    ("panel3.png",
     STYLE + ". Quiet completion: " + CHAR + " seen from a three-quarter back view standing beside his easel in a sunflower "
     "field under a vast swirling starry night sky, looking up at a luminous golden constellation spiral and a bright star at "
     "its center; the finished canvas glows with blue and gold light; a few sunflowers in the lower left foreground; deep "
     "ultramarine, chrome yellow and warm orange palette, peaceful uplifting mood; the lower right area is calm dark blue "
     "with open sky for a signature; full scene illustration, wide cinematic 16:10, no text, no border.",
     NEG + ", crowded, city skyline, daytime, bright white background"),
]


def run(prompt, neg, prefix, seed, out_path):
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    cmd = [sys.executable, "moss_gen.py",
           "--prompt", prompt, "--negative", neg,
           "--size", "1280x800", "--seed", str(seed),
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
    print("ok", os.path.basename(out_path), "%.1fs" % (time.time() - t0), flush=True)


def main():
    os.makedirs(RAW, exist_ok=True)
    for i, (fn, pos, neg) in enumerate(JOBS):
        out = os.path.join(RAW, fn)
        if os.path.exists(out) and os.path.getsize(out) > 10000 and "--force" not in sys.argv:
            print("skip existing", fn, flush=True)
            continue
        run(pos, neg, "fangao-cutscene/" + os.path.splitext(fn)[0], 20261222 + i * 7, out)


if __name__ == "__main__":
    main()
