#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""战斗立绘 V2 提示词（强制右向侧身）测试，默认 Z-Image Turbo。"""
import argparse
import json
import os
import subprocess
import sys
import time

COMFY = r"E:/ComfyUI"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "art", "battle_concept")

BASE_NEG = (
    "front view, facing the viewer, facing camera, looking at viewer, looking at camera, "
    "straight-on frontal pose, symmetrical frontal stance, facing left, left-facing profile, "
    "back view, mirrored character, anime, cartoon, chibi, photorealism, photo, 3D render, CGI, "
    "glossy digital painting, smooth airbrush, text, letters, typography, watermark, signature, "
    "frame, border, UI, card frame, logo, multiple characters, two people, crowd, extra limbs, "
    "extra arms, extra hands, extra fingers, deformed hands, fused fingers, bad anatomy, "
    "cropped head, cropped feet, cut off limbs, low quality, blurry, busy background, scenery, landscape, buildings"
)

POSE = (
    "Strict right-facing side view: the character's body is turned at a 45-degree angle toward the RIGHT edge of the image, "
    "head in a clear right-facing profile with nose pointing right and eyes looking to the right, both feet planted in a "
    "right-facing stance, full body visible from head to boots, centered with generous margins. "
    "NEVER face the viewer, NEVER front view. "
)

POS_RATIONAL = (
    POSE +
    "A 19th-century mathematician inspired by Vincent van Gogh: neatly combed red hair and a neat red beard, "
    "calm serious blue eyes, a brass measuring monocle over one eye. "
    "He wears a buttoned-up high-collar deep ultramarine scholar's long coat with brass buttons and fine golden "
    "ruler markings, a brass proportional divider hanging at his waist, dark trousers and worn brown boots. "
    "In his right hand he holds a large brass drafting compass with a tiny golden glowing point, pointing forward "
    "to the right; in his left hand he holds a brass folding scale ruler with a faint translucent golden geometric projection. "
    "Calm, restrained, precise upright posture, orderly silhouette. "
    "Post-Impressionist oil painting style inspired by Vincent van Gogh: visible thick directional impasto brushstrokes, "
    "comma-like dabs, confident dark contour outlines, deep ultramarine and cobalt blue, chrome yellow, burnt sienna "
    "and warm ochre palette, hand-painted on canvas. "
    "Plain clean warm cream background with only faint canvas grain, no scenery, no other characters. "
    "The character faces ONLY to the right. Strictly no paintbrush, no painter's palette, no easel, no beret."
)
NEG_RATIONAL = BASE_NEG + (
    ", holding paintbrush, holding palette, wooden palette, straw hat, beret, wild chaotic pose, running, "
    "leaping, glowing eyes, wizard, mage, armor, weapon, sword, cape flying"
)

POS_FRENZY = (
    POSE +
    "A 19th-century painter inspired by Vincent van Gogh in wild creative frenzy: messy windblown red hair and "
    "wild red beard, intense eyes with swirling golden starry light, a cracked brass monocle askew, collar torn open "
    "revealing a white bandage over his left ear. "
    "He wears a deep ultramarine scholar's coat flung open like a billowing cloak, sunflower-yellow and vermilion "
    "lining, splashes of crimson, chrome yellow and cobalt paint on the fabric, dark trousers and paint-stained brown boots. "
    "In his right hand he swings a long-handled oil paintbrush toward the right, thick bristles dripping blue, gold and "
    "vermilion impasto paint; in his left hand he holds a wooden painter's palette with glowing crimson, chrome-yellow "
    "and ultramarine paint blobs. Dynamic forward-leaning right-facing pose, coat hem flying to the left behind him, swirling wind. "
    "Post-Impressionist oil painting style inspired by Vincent van Gogh: thick directional impasto strokes, comma-like dabs, "
    "rhythmic hatching, dark contour outlines, deep ultramarine and cobalt blue, chrome yellow, vivid orange, viridian "
    "green and burnt sienna, emotionally charged color. "
    "Plain clean warm cream background with only faint canvas grain, no scenery, no other characters. "
    "The character faces ONLY to the right."
)
NEG_FRENZY = BASE_NEG + (
    ", calm static pose, stiff standing, holding compass, holding ruler, wizard, mage, armor, sword, beret, straw hat, motion blur"
)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--states", default="rational,frenzy")
    ap.add_argument("--seed", default="20261221")
    ap.add_argument("--model", default="zimage", choices=["zimage"])
    a = ap.parse_args()
    os.makedirs(OUT, exist_ok=True)
    res = []
    for st in [s.strip() for s in a.states.split(",") if s.strip()]:
        pos = POS_RATIONAL if st == "rational" else POS_FRENZY
        neg = NEG_RATIONAL if st == "rational" else NEG_FRENZY
        cmd = [sys.executable, "zimage_gen.py",
               "--prompt", pos + " Avoid: " + neg,
               "--size", "832x1216", "--seed", a.seed,
               "--prefix", "fangao-concept/zimage_v2_%s_%s" % (st, a.seed)]
        t0 = time.time()
        r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=600)
        el = time.time() - t0
        print(st, "rc", r.returncode, "%.1fs" % el, flush=True)
        if r.returncode != 0:
            print((r.stderr or r.stdout)[-800:], flush=True)
            continue
        data = json.loads(r.stdout[r.stdout.index("{"):])
        img = (data.get("images") or [None])[0]
        print(" ->", img, flush=True)
        res.append({"state": st, "seed": a.seed, "seconds": round(el, 1), "image": img})
    with open(os.path.join(OUT, "zimage_v2_results.json"), "w", encoding="utf-8") as f:
        json.dump(res, f, ensure_ascii=False, indent=2)


if __name__ == "__main__":
    main()
