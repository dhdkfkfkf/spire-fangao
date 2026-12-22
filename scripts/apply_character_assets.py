#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""应用角色级图片资产：
1. 选角背景 charBG.png（1920x1200，cover 裁切用户提供的高清图）；
2. 阵亡立绘 corpse.png（用当前理性态骨架部件合成的倒地姿态，替换风云占位）；
3. 删除未再使用的风云 rest.png / main.png（main.png 由 Spine 骨架取代）。
"""
import math
import os
import shutil
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_BG = r"C:/Users/10797/.zcode/cli/image-cache/sess_57401581-3013-404a-9a15-6109109f3c12/image-382f104ef513a3ba2992439b18e28f3c.jpg"
ART_DIR = os.path.join(ROOT, "art", "charSelect")
CHAR_IMG_DIR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "char", "mainChar")
CHAR_SELECT_DIR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "charSelect")
RIG_PARTS = os.path.join(ROOT, "art", "battle_rig", "rational", "parts")

PART_ORDER = [
    "leg_back", "leg_front", "coat_back", "coat_front",
    "torso", "arm_back", "arm_front_upper", "arm_front_fore", "head",
]


def fit_cover(im, size):
    target_w, target_h = size
    src_w, src_h = im.size
    scale = max(target_w / src_w, target_h / src_h)
    w, h = int(round(src_w * scale)), int(round(src_h * scale))
    resized = im.resize((w, h), Image.LANCZOS)
    left = (w - target_w) // 2
    top = (h - target_h) // 2
    return resized.crop((left, top, left + target_w, top + target_h))


def build_char_bg():
    os.makedirs(ART_DIR, exist_ok=True)
    src_copy = os.path.join(ART_DIR, "charBG_source.jpg")
    if os.path.exists(SRC_BG):
        shutil.copyfile(SRC_BG, src_copy)
    source = src_copy if os.path.exists(src_copy) else SRC_BG
    im = Image.open(source).convert("RGB")
    bg = fit_cover(im, (1920, 1200))
    out = os.path.join(CHAR_SELECT_DIR, "charBG.png")
    bg.save(out)
    print("charBG ->", out, bg.size)


def compose_rig():
    canvas = Image.new("RGBA", (832, 1216), (0, 0, 0, 0))
    for name in PART_ORDER:
        p = os.path.join(RIG_PARTS, name + ".png")
        if os.path.exists(p):
            canvas.alpha_composite(Image.open(p).convert("RGBA"))
    return canvas


def build_corpse():
    rig = compose_rig()
    bbox = rig.getbbox()
    if bbox is None:
        raise RuntimeError("empty rig composite")
    rig = rig.crop(bbox)
    # 顺时针旋转 90°，让角色躺倒；再缩放到 699x300 的阵亡槽位。
    lying = rig.rotate(-90, expand=True)
    canvas = Image.new("RGBA", (699, 300), (0, 0, 0, 0))
    max_w, max_h = 660, 284
    s = min(max_w / lying.width, max_h / lying.height)
    nw, nh = max(1, int(lying.width * s)), max(1, int(lying.height * s))
    lying = lying.resize((nw, nh), Image.LANCZOS)
    x = (699 - nw) // 2
    y = (300 - nh) // 2
    canvas.alpha_composite(lying, (x, y))
    out = os.path.join(CHAR_IMG_DIR, "corpse.png")
    canvas.save(out)
    print("corpse ->", out, canvas.size)


def remove_legacy():
    for name in ("rest.png", "main.png"):
        p = os.path.join(CHAR_IMG_DIR, name)
        if os.path.exists(p):
            os.remove(p)
            print("removed legacy", p)


if __name__ == "__main__":
    build_char_bg()
    build_corpse()
    remove_legacy()
