#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把 MOSS 出图裁切为卡图 250×190 并替换到 mod 资源目录。

- 普通牌唯一卡图 69 张：来自 art/card_prompts.tsv 对应 MOSS 输出；
- 复用已有 MOSS 出图 4 张：SketchDefense / StudioLamp / GoldenComposition / DivisionPierce；
- 不处理著作牌（24 张保持原样/不需要卡图）。
"""
import os
import sys
from PIL import Image, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TSV = os.path.join(ROOT, "art", "card_prompts.tsv")
CARDS_DIR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cards")
OUT_MOSS = r"E:/ComfyUI/ComfyUI/output/fangao-cards/moss"
OUT_OLD = r"E:/ComfyUI/ComfyUI/output"

REUSE = {
    "RoughStroke": (
        os.path.join(OUT_OLD, "fangao-vg2", "moss_roughstroke_00001_.png"),
        ["RoughStroke2", "RoughStroke3", "RoughStroke4", "RoughStroke6"],
    ),
    "SketchDefense": (
        os.path.join(OUT_OLD, "fangao-vg2", "moss_sketchdefense_00001_.png"),
        ["SketchDefense2", "SketchDefense3", "SketchDefense4", "SketchDefense6"],
    ),
    "StudioLamp": (
        os.path.join(OUT_OLD, "fangao-vg3", "moss_studiolamp_00001_.png"),
        ["StudioLamp"],
    ),
    "GoldenComposition": (
        os.path.join(OUT_OLD, "fangao-vg2", "moss_goldencomposition_00001_.png"),
        ["GoldenComposition"],
    ),
    "DivisionPierce": (
        os.path.join(OUT_OLD, "fangao-vg3", "moss_divisionpierce_00001_.png"),
        ["DivisionPierce"],
    ),
}


def crop_art(src_path):
    im = Image.open(src_path).convert("RGB")
    w, h = im.size
    target = 250.0 / 190.0
    if w / h > target:
        nw = int(round(h * target))
        left = (w - nw) // 2
        im = im.crop((left, 0, left + nw, h))
    else:
        nh = int(round(w / target))
        top = (h - nh) // 2
        im = im.crop((0, top, w, top + nh))
    return im


def save_card_art(src_path, name):
    art = crop_art(src_path)
    art.resize((250, 190), Image.LANCZOS).save(os.path.join(CARDS_DIR, name + ".png"))
    # BaseMod SingleCardViewPopup 读取 500x380 的 _p.png 大图
    art.resize((500, 380), Image.LANCZOS).save(os.path.join(CARDS_DIR, name + "_p.png"))


def main():
    dry = "--dry-run" in sys.argv
    names = []
    with open(TSV, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            names.append(line.split("\t")[0])

    jobs = []
    for name in names:
        src = os.path.join(OUT_MOSS, name + "_00001_.png")
        jobs.append((name, src, [name]))
    for name, (src, targets) in REUSE.items():
        # reuse entries already exist in TSV? replace their generated target if they are in names
        if name in names:
            jobs = [j for j in jobs if j[0] != name]
        jobs.append((name, src, targets))

    missing = [n for n, s, _ in jobs if not os.path.exists(s)]
    print("jobs:", len(jobs), "target files:", sum(len(t) for _, _, t in jobs))
    if missing:
        print("MISSING sources:", ", ".join(missing))
        if not dry:
            sys.exit(1)
    if dry:
        return
    for name, src, targets in jobs:
        for t in targets:
            save_card_art(src, t)
    # 其余卡图（例如未画卡图的 24 张著作牌占位）也补一张 500x380 的 _p.png，
    # 避免右键大图预览空白。
    extra = 0
    for p in sorted(os.listdir(CARDS_DIR)):
        if not p.lower().endswith(".png") or p.lower().endswith("_p.png"):
            continue
        base = p[:-4]
        pp = os.path.join(CARDS_DIR, base + "_p.png")
        if not os.path.exists(pp):
            Image.open(os.path.join(CARDS_DIR, p)).convert("RGB").resize((500, 380), Image.LANCZOS).save(pp)
            extra += 1
    print("applied card art:", len(jobs), "subjects ->", sum(len(t) for _, _, t in jobs), "files; extra _p:", extra)


if __name__ == "__main__":
    main()
