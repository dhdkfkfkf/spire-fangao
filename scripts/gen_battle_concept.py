#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""战斗立绘概念草稿：先用 Z-Image Turbo（无 LoRA）出理性 / 狂热双态。
用法：python scripts/gen_battle_concept.py --state rational|frenzy|both
"""
import argparse
import json
import os
import subprocess
import sys
import time
from PIL import Image, ImageDraw, ImageFont

COMFY = r"E:/ComfyUI"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "art", "battle_concept")
SEED_DEFAULT = "20261221,20261222"

NEG_COMMON = (
    "anime, cartoon, chibi, photorealism, photo, 3D render, CGI, glossy digital painting, smooth airbrush, "
    "text, letters, typography, watermark, signature, frame, border, UI, card frame, logo, "
    "multiple characters, two people, crowd, extra limbs, extra arms, extra hands, extra fingers, deformed hands, "
    "fused fingers, bad anatomy, cropped head, cropped feet, cut off limbs, low quality, blurry, "
    "busy background, scenery, landscape, buildings"
)

POS_RATIONAL = (
    "Full-body character concept art for a Slay the Spire style game, a single male character standing in a "
    "three-quarter view facing right, full figure from head to boots, both feet visible, centered with generous margins. "
    "A 19th-century mathematician inspired by Vincent van Gogh: neatly combed red hair and a neat red beard, "
    "calm serious blue eyes, a brass measuring monocle over one eye. "
    "He wears a buttoned-up high-collar deep ultramarine scholar's long coat with brass buttons and fine golden "
    "ruler markings, a brass proportional divider hanging at his waist, dark trousers and worn brown boots. "
    "In his right hand he holds a large brass drafting compass with a tiny golden glowing point; in his left hand "
    "he holds a brass folding scale ruler with a faint translucent golden geometric projection. "
    "Calm, restrained, precise upright posture, orderly silhouette. "
    "Post-Impressionist oil painting style inspired by Vincent van Gogh: visible thick directional impasto brushstrokes, "
    "comma-like dabs, confident dark contour outlines, deep ultramarine and cobalt blue, chrome yellow, burnt sienna "
    "and warm ochre palette, hand-painted on canvas. "
    "Plain clean warm cream background with only faint canvas grain, no scenery, no other characters. "
    "Isolated full-body character design, clean readable silhouette. "
    "Strictly no paintbrush, no painter's palette, no easel, no beret."
)

NEG_RATIONAL = NEG_COMMON + (
    ", holding paintbrush, holding palette, wooden palette, straw hat, beret, wild chaotic pose, running, "
    "leaping, glowing eyes, magic sparkles, wizard, mage, armor, weapon, sword, cape flying"
)

POS_FRENZY = (
    "Full-body character concept art for a Slay the Spire style game, a single male character in a three-quarter view "
    "facing right, full figure from head to boots, both feet visible, centered with generous margins. "
    "A 19th-century painter inspired by Vincent van Gogh in a state of wild creative frenzy: messy windblown red hair "
    "and wild red beard, intense eyes with swirling golden starry light, a cracked brass monocle askew, collar torn open "
    "revealing a white bandage over his left ear. "
    "He wears a deep ultramarine scholar's coat now flung open like a billowing cloak, sunflower-yellow and vermilion "
    "lining, splashes of crimson, chrome yellow and cobalt paint on the fabric, dark trousers and paint-stained brown boots. "
    "In his right hand he swings a long-handled oil paintbrush with thick bristles dripping blue, gold and vermilion "
    "impasto paint; in his left hand he holds a wooden painter's palette with glowing crimson, chrome-yellow and "
    "ultramarine paint blobs. "
    "Dynamic forward-leaning pose, coat hem flying, swirling wind. "
    "Post-Impressionist oil painting style inspired by Vincent van Gogh: thick directional impasto strokes, "
    "comma-like dabs, rhythmic hatching, dark contour outlines, deep ultramarine and cobalt blue, chrome yellow, "
    "vivid orange, viridian green and burnt sienna, emotionally charged color. "
    "Plain clean warm cream background with only faint canvas grain, no scenery, no other characters. "
    "Isolated full-body character design, clean readable silhouette."
)

NEG_FRENZY = NEG_COMMON + (
    ", calm static pose, stiff standing, holding compass, holding ruler, wizard, mage, armor, sword, cape calm, beret, straw hat, motion blur"
)


def run(state, seed):
    prompt = (POS_RATIONAL if state == "rational" else POS_FRENZY) + " Avoid: " + \
             (NEG_RATIONAL if state == "rational" else NEG_FRENZY)
    cmd = [sys.executable, "zimage_gen.py",
           "--prompt", prompt,
           "--size", "832x1216",
           "--seed", str(seed),
           "--prefix", "fangao-concept/zimage_%s_%s" % (state, seed)]
    t0 = time.time()
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=600)
    elapsed = time.time() - t0
    if r.returncode != 0:
        raise RuntimeError((r.stderr or r.stdout)[-1000:])
    data = json.loads(r.stdout[r.stdout.index("{"):])
    imgs = data.get("images") or []
    if not imgs:
        raise RuntimeError("no image: " + r.stdout[-400:])
    print("%s seed %s ok %.1fs -> %s" % (state, seed, elapsed, imgs[0]), flush=True)
    return {"state": state, "seed": seed, "seconds": round(elapsed, 1), "image": imgs[0]}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--state", choices=["rational", "frenzy", "both"], default="both")
    ap.add_argument("--seeds", default=SEED_DEFAULT)
    a = ap.parse_args()
    os.makedirs(OUT, exist_ok=True)
    states = ["rational", "frenzy"] if a.state == "both" else [a.state]
    seeds = [s.strip() for s in a.seeds.split(",") if s.strip()]
    results = []
    for st in states:
        for sd in seeds:
            try:
                results.append(run(st, sd))
            except Exception as e:
                print("FAIL", st, sd, e, flush=True)
    with open(os.path.join(OUT, "results.json"), "w", encoding="utf-8") as f:
        json.dump(results, f, ensure_ascii=False, indent=2)
    if not results:
        return
    # contact sheet 2 cols (seeds) x states
    try:
        ft = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 26)
        fm = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 19)
    except Exception:
        ft = fm = ImageFont.load_default()
    tile_w, tile_h = 416, 608
    pad = 22
    rows = len(states)
    cols = len(seeds)
    sheet = Image.new("RGB", (pad * (cols + 1) + tile_w * cols, 74 + pad * (rows + 1) + (tile_h + 40) * rows),
                      (24, 25, 32))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 18), "文森特战斗立绘概念 · 第一轮（Z-Image Turbo，无 LoRA，832×1216）",
           font=ft, fill=(242, 234, 216))
    bykey = {(r["state"], r["seed"]): r for r in results}
    for ri, st in enumerate(states):
        for ci, sd in enumerate(seeds):
            x = pad + ci * (tile_w + pad)
            y = 74 + pad + ri * (tile_h + 40 + pad)
            d.rounded_rectangle((x, y, x + tile_w, y + tile_h), radius=10, fill=(48, 50, 62))
            r = bykey.get((st, sd))
            if r:
                try:
                    im = Image.open(r["image"]).convert("RGB").resize((tile_w, tile_h), Image.LANCZOS)
                    sheet.paste(im, (x, y))
                except Exception as e:
                    d.text((x + 10, y + 10), str(e), font=fm, fill=(255, 120, 120))
                label = "%s · seed %s · %.0fs" % ("理性态" if st == "rational" else "狂热态", sd, r["seconds"])
            else:
                label = "%s · seed %s · FAILED" % (st, sd)
            d.text((x + 4, y + tile_h + 8), label, font=fm, fill=(228, 218, 196))
    out = os.path.join(OUT, "concept_round1.png")
    sheet.save(out)
    print("saved", out)


if __name__ == "__main__":
    main()
