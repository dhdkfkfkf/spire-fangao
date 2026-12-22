#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把 Z-Image 生成的 1-12 样稿抠成透明背景数字素材，并生成检查图。"""
import glob
import json
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import label

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_ROOT = r"E:/ComfyUI/ComfyUI/output/fangao-numeral12"
RES_NUM = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cardui", "numbers")
OUT = os.path.join(ROOT, "art", "numeral12")
SPRITE_H = 256


def extract(path):
    im = Image.open(path).convert("RGB")
    a = np.asarray(im).astype(np.float32)
    h, w, _ = a.shape
    corners = np.concatenate([
        a[:60, :60].reshape(-1, 3), a[-60:, -60:].reshape(-1, 3),
        a[:60, -60:].reshape(-1, 3), a[-60:, :60].reshape(-1, 3),
    ])
    bg = np.median(corners, axis=0)
    dist = np.sqrt(((a - bg) ** 2).sum(axis=2))
    alpha = np.clip((dist - 14.0) / 42.0, 0.0, 1.0)
    # 去掉背景噪点：只保留主要连通块
    mask = alpha > 0.18
    lab, n = label(mask)
    if n > 0:
        sizes = np.bincount(lab.ravel())
        sizes[0] = 0
        keep = np.zeros_like(mask)
        min_area = max(80, int(w * h * 0.0008))
        for i in range(1, n + 1):
            if sizes[i] >= min_area:
                keep |= (lab == i)
        alpha *= keep.astype(np.float32)
    ys, xs = np.where(alpha > 0.05)
    if len(xs) == 0:
        raise RuntimeError("no foreground found in " + path)
    x0, x1 = max(0, xs.min() - 2), min(w, xs.max() + 3)
    y0, y1 = max(0, ys.min() - 2), min(h, ys.max() + 3)
    rgba = np.dstack([a[y0:y1, x0:x1], alpha[y0:y1, x0:x1] * 255.0]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def main():
    os.makedirs(RES_NUM, exist_ok=True)
    os.makedirs(OUT, exist_ok=True)
    sprites = {}
    missing = []
    for n in range(1, 13):
        files = sorted(glob.glob(os.path.join(SRC_ROOT, "zimage_num_%d_*.png" % n)))
        if not files:
            missing.append(n)
            continue
        sp = extract(files[0])
        scale = SPRITE_H / sp.height
        nw = max(1, int(round(sp.width * scale)))
        sp = sp.resize((nw, SPRITE_H), Image.LANCZOS)
        # 左右留 4px 透明边，避免相邻/边缘被裁
        canvas = Image.new("RGBA", (nw + 8, SPRITE_H + 8), (0, 0, 0, 0))
        canvas.alpha_composite(sp, (4, 4))
        canvas.save(os.path.join(RES_NUM, "%d.png" % n))
        sprites[n] = canvas
    if missing:
        print("MISSING numbers:", missing)
        return
    # 1-12 透明素材检查表（暖米白底，带实际大小行）
    try:
        ft = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 26)
        fm = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 18)
    except Exception:
        ft = fm = ImageFont.load_default()
    cols, rows = 6, 2
    tile_w, tile_h = 230, 300
    pad = 18
    sheet = Image.new("RGB", (pad * (cols + 1) + tile_w * cols, 90 + pad * (rows + 1) + tile_h * rows + 110),
                      (243, 233, 212))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 18), "Z-Image Turbo · 数字 1–12 透明底素材", font=ft, fill=(62, 38, 24))
    for idx, n in enumerate(range(1, 13)):
        r, c = divmod(idx, cols)
        x = pad + c * (tile_w + pad)
        y = 74 + r * (tile_h + pad)
        d.rounded_rectangle((x, y, x + tile_w, y + tile_h), radius=10, fill=(249, 241, 224), outline=(210, 190, 158))
        sp = sprites[n]
        sc = 200.0 / sp.height
        im = sp.resize((max(1, int(round(sp.width * sc))), 200), Image.LANCZOS)
        sheet.paste(im, (x + (tile_w - im.width) // 2, y + 36), im)
        d.text((x + 10, y + 8), str(n), font=fm, fill=(120, 96, 72))
    # actual size row (card bottom-right height 36px @512 → sheet same pixel scale as card texture)
    y = 90 + pad * (rows + 1) + tile_h * rows + 14
    d.text((pad, y), "卡面右下角实际尺寸（512 纹理内字高 36px）：", font=fm, fill=(62, 38, 24))
    x = pad
    for n in range(1, 13):
        sp = sprites[n]
        sc = 36.0 / sp.height
        im = sp.resize((max(1, int(round(sp.width * sc))), 36), Image.LANCZOS)
        # 显示在 1x 下约 36px 高（直接贴到 512 尺寸尺度上）
        sheet.paste(im, (x, y + 34), im)
        x += im.width + 28
    out = os.path.join(OUT, "numbers_1_12_sheet.png")
    sheet.save(out)
    print("saved sprites ->", RES_NUM)
    print("saved sheet ->", out)


if __name__ == "__main__":
    main()
