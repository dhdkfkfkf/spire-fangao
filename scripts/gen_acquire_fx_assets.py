#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成「收录名画」演出用的光晕与星芒贴图。

输出：
  src/main/resources/fangaoResources/images/ui/acquire_glow.png     512x512 RGBA 暖金径向光晕
  src/main/resources/fangaoResources/images/ui/acquire_sparkle.png  64x64 RGBA 四角星芒
运行：python scripts/gen_acquire_fx_assets.py
"""
import math
import os
import numpy as np
from PIL import Image, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "ui")


def make_glow(n=512):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    cx = cy = (n - 1) / 2.0
    dx = (xx - cx) / (n * 0.5)
    dy = (yy - cy) / (n * 0.5)
    r = np.sqrt(dx * dx + dy * dy)
    a = np.clip(1.0 - r, 0.0, 1.0)
    # 中心亮、外圈暖金，边缘平滑衰减
    a = a ** 2.4
    a = a * 0.92
    # 轻微十字星芒，让光源更像油画里的高光
    axis = np.exp(-(np.abs(dx) * 18.0) ** 2) + np.exp(-(np.abs(dy) * 18.0) ** 2)
    a = np.clip(a + axis * 0.10 * np.clip(1.0 - r, 0.0, 1.0), 0.0, 1.0)
    inner = np.clip(1.0 - r * 1.75, 0.0, 1.0) ** 1.8
    col = np.zeros((n, n, 3), dtype=np.float32)
    for i, (lo, hi) in enumerate([(255, 255), (188, 240), (92, 180)]):
        col[..., i] = (lo + (hi - lo) * inner) * 0.95
    rgba = np.dstack([col, a * 255.0]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def make_sparkle(n=256):
    # 超采样绘制四角星 + 中心圆点，再缩小到 64
    im = Image.new("L", (n, n), 0)
    c = n / 2.0
    pts = []
    for i in range(8):
        ang = -math.pi / 2 + i * math.pi / 4
        rad = c * (0.94 if i % 2 == 0 else 0.16)
        pts.append((c + math.cos(ang) * rad, c + math.sin(ang) * rad))
    from PIL import ImageDraw
    ImageDraw.Draw(im).polygon(pts, fill=255)
    d = ImageDraw.Draw(im)
    d.ellipse((c - n * 0.13, c - n * 0.13, c + n * 0.13, c + n * 0.13), fill=255)
    im = im.filter(ImageFilter.GaussianBlur(n * 0.018))
    a = np.asarray(im).astype(np.float32) / 255.0
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    r = np.sqrt((xx - c) ** 2 + (yy - c) ** 2) / c
    col = np.zeros((n, n, 3), dtype=np.float32)
    core = np.clip(1.0 - r * 2.0, 0.0, 1.0)
    for i, (lo, hi) in enumerate([(255, 255), (224, 252), (150, 210)]):
        col[..., i] = lo + (hi - lo) * core
    rgba = np.dstack([col, a * 255.0]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA").resize((64, 64), Image.LANCZOS)


def main():
    os.makedirs(OUT, exist_ok=True)
    g = make_glow(512)
    g.save(os.path.join(OUT, "acquire_glow.png"))
    s = make_sparkle(256)
    s.save(os.path.join(OUT, "acquire_sparkle.png"))
    print("saved acquire_glow.png / acquire_sparkle.png ->", OUT)


if __name__ == "__main__":
    main()
