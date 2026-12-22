#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成 6 个遗物图标原图与事件插画原图（ComfyUI MOSS-Image）。

产物：
  art/relics/raw/<key>.png      1024x1024
  art/events/raw/yellow_house_manuscript.png  1024x1024
之后由 scripts/process_relic_event_art.py 抠透明背景并缩放。
"""
import json
import os
import subprocess
import sys
import time

COMFY = r"E:/ComfyUI"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_RELICS = os.path.join(ROOT, "art", "relics", "raw")
OUT_EVENTS = os.path.join(ROOT, "art", "events", "raw")

STYLE = (
    "Slay the Spire relic icon, hand-painted Post-Impressionist oil painting style inspired by Vincent van Gogh, "
    "thick directional impasto brushstrokes, visible canvas texture, bold dark contour outline, "
    "deep ultramarine and cobalt blue with chrome yellow, burnt sienna and warm ochre accents, "
    "a single object centered and filling about 70 percent of the square canvas, "
    "isolated on a plain flat dark charcoal background, no shadow, no text, no letters, no watermark, "
    "no frame, no border, no hands, no person, crisp readable silhouette at small size, game item icon"
)
NEG = (
    "text, letters, numbers, typography, watermark, signature, frame, border, UI, card frame, "
    "multiple objects, person, people, hands, character, scenery, landscape, buildings, busy background, "
    "blurry, low quality, photo, photorealistic, 3d render, CGI, anime, cartoon, chibi, smooth airbrush, "
    "smooth gradient, white background, checkered background"
)

RELICS = [
    ("GoldenRuler",
     STYLE + ". An ornate brass straight ruler with twelve engraved tick marks, subtle warm golden glow along its edge, slightly tilted."),
    ("BrokenCompass",
     STYLE + ". A brass drafting compass snapped in half on one side, cracked needle point, broken hinge and a few splintered brass shards."),
    ("WashJar",
     STYLE + ". An indigo ceramic water jar for washing paintbrushes, a hazy layer of unsettled cobalt blue and gold pigment floating at the rim, paint-stained opening."),
    ("RangingMonocle",
     STYLE + ". A single brass measuring monocle with an engraved brass vernier caliper ring around the lens frame, fine tick marks around the circular frame, glass lens catching a warm glint."),
    ("SaintRemyEasel",
     STYLE + ". A weathered wooden artist easel holding a blank cream canvas, corners stained with dried oil paint, worn wooden joints."),
    ("StarryPaletteBox",
     STYLE + ". An open dark night-blue wooden palette box, inside are three self-luminous paint wells glowing crimson red, chrome yellow and ultramarine blue, swirling starry night pattern on the inner lid."),
]

EVENT_PROMPT = (
    "Interior scene of Vincent van Gogh's Yellow House room, Post-Impressionist oil painting style inspired by Vincent van Gogh, "
    "thick directional impasto brushstrokes, visible canvas texture, bold dark contour outlines, deep ultramarine and cobalt blue, "
    "chrome yellow and burnt sienna palette. Warm yellow plaster wall covered with pinned charcoal drawings of concentric circles, "
    "geometric triangles and division grids drawn as abstract chalk scribbles, no readable text. "
    "In the corner a wooden table with a puddle of wet ultramarine blue paint and a faintly glowing heated brass straight ruler, "
    "a scorched black spiral burned into a calculation sheet on the wall. Atmospheric warm light from the left, quiet and mysterious mood. "
    "Composition: main wall and table objects in the upper two-thirds of the square image; the bottom quarter is a calm dark wooden tabletop "
    "and shadow area with no important detail, leaving safe space for an option overlay panel. No people, no characters, no UI, no frame, no watermark."
)
EVENT_NEG = (
    "person, people, character, hands, portrait, text, letters, readable typography, watermark, signature, frame, border, UI, "
    "card frame, logo, photo, photorealistic, 3d render, CGI, anime, cartoon, smooth airbrush, low quality, blurry, busy bottom foreground"
)


def run(prompt, negative, prefix, seed, out_path):
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    cmd = [sys.executable, "moss_gen.py",
           "--prompt", prompt, "--negative", negative,
           "--size", "1024x1024", "--seed", str(seed),
           "--steps", "25", "--cfg", "2.5",
           "--sampler", "er_sde", "--scheduler", "simple",
           "--prefix", prefix]
    t0 = time.time()
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=900)
    if r.returncode != 0:
        raise RuntimeError((r.stderr or r.stdout)[-1200:])
    data = json.loads(r.stdout[r.stdout.index("{"):])
    imgs = data.get("images") or []
    if not imgs:
        raise RuntimeError("no image: " + r.stdout[-500:])
    src = imgs[0]
    # 复制到项目 art 目录（保留原始输出）
    import shutil
    shutil.copyfile(src, out_path)
    print("%s ok %.1fs -> %s" % (os.path.basename(out_path), time.time() - t0, out_path), flush=True)
    return {"path": out_path, "seconds": round(time.time() - t0, 1), "src": src}


def main():
    os.makedirs(OUT_RELICS, exist_ok=True)
    os.makedirs(OUT_EVENTS, exist_ok=True)
    results = []
    for i, (key, prompt) in enumerate(RELICS):
        seed = 20261221 + i * 17
        out = os.path.join(OUT_RELICS, key + ".png")
        if os.path.exists(out) and os.path.getsize(out) > 10000 and "--force" not in sys.argv:
            print("skip existing", out, flush=True)
            continue
        results.append({"type": "relic", "key": key, **run(prompt, NEG, "fangao-relic/" + key, seed, out)})
    ev_out = os.path.join(OUT_EVENTS, "yellow_house_manuscript.png")
    if not (os.path.exists(ev_out) and os.path.getsize(ev_out) > 10000 and "--force" not in sys.argv):
        results.append({"type": "event", "key": "YellowHouseManuscript",
                        **run(EVENT_PROMPT, EVENT_NEG, "fangao-event/yellow_house_manuscript", 20261221, ev_out)})
    with open(os.path.join(ROOT, "art", "relic_event_gen_results.json"), "w", encoding="utf-8") as f:
        json.dump(results, f, ensure_ascii=False, indent=2)
    print("done", len(results))


if __name__ == "__main__":
    main()
