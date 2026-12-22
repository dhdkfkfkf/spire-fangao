#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成狂热态战斗特效贴图与预览图。

输出：
  src/main/resources/fangaoResources/images/ui/frenzy/warmth.png       背景暖色油画光
  src/main/resources/fangaoResources/images/ui/frenzy/vignette.png     屏幕边缘燃烧暗角
  src/main/resources/fangaoResources/images/ui/frenzy/ember.png        漂浮火星/颜料点
  src/main/resources/fangaoResources/images/ui/frenzy/dab.png          厚涂笔触碎片
  src/main/resources/fangaoResources/images/ui/frenzy/swirl.png        星月漩涡笔触
  src/main/resources/fangaoResources/images/ui/frenzy/burst_ring.png   进入狂热冲击环
  art/ui/frenzy_fx_preview.png                                          效果预览（1280x720）

运行：python scripts/gen_frenzy_fx_assets.py
"""
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "ui", "frenzy")
PREVIEW = os.path.join(ROOT, "art", "ui", "frenzy_fx_preview.png")


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def white_rgba(alpha, w, h=None):
    if h is None:
        h = alpha.shape[0]
        w = alpha.shape[1]
    arr = np.full((h, w, 4), 255, dtype=np.uint8)
    arr[..., 3] = np.clip(alpha * 255.0, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def make_warmth(n_w=512, n_h=288):
    yy, xx = np.mgrid[0:n_h, 0:n_w].astype(np.float32)
    nx = (xx / (n_w - 1)) * 2.0 - 1.0
    ny = (yy / (n_h - 1)) * 2.0 - 1.0
    dx = nx * 0.92
    dy = (ny - 0.36) * 1.25
    r = np.sqrt(dx * dx + dy * dy)
    core = np.clip(1.0 - r / 1.05, 0.0, 1.0) ** 2.0
    edge = np.clip(np.abs(nx) * 0.55 + np.abs(ny) * 0.45 - 0.28, 0.0, 1.0)
    a = np.clip(core * 0.62 + edge * 0.22, 0.0, 0.72)
    col = np.zeros((n_h, n_w, 3), dtype=np.float32)
    col[..., 0] = (0.92 * core + 0.42 * (1.0 - core)) * 255.0
    col[..., 1] = (0.48 * core + 0.09 * (1.0 - core)) * 255.0
    col[..., 2] = (0.13 * core + 0.10 * (1.0 - core)) * 255.0
    arr = np.dstack([col, a * 255.0]).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def make_vignette(n_w=512, n_h=288):
    yy, xx = np.mgrid[0:n_h, 0:n_w].astype(np.float32)
    nx = (xx / (n_w - 1)) * 2.0 - 1.0
    ny = (yy / (n_h - 1)) * 2.0 - 1.0
    box = np.maximum(np.abs(nx), np.abs(ny))
    rad = np.sqrt(nx * nx * 0.78 + ny * ny * 0.9)
    edge = np.maximum(smoothstep(0.66, 1.0, box), smoothstep(0.72, 1.14, rad))
    edge = np.clip(edge, 0.0, 1.0)
    a = (edge ** 1.8) * 0.60
    t = edge
    col = np.zeros((n_h, n_w, 3), dtype=np.float32)
    col[..., 0] = (0.20 + 0.56 * t) * 255.0
    col[..., 1] = (0.025 + 0.13 * t) * 255.0
    col[..., 2] = (0.06 + 0.02 * t) * 255.0
    arr = np.dstack([col, a * 255.0]).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def make_ember(n=64):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    cx = cy = (n - 1) / 2.0
    dx = (xx - cx) / (n * 0.5)
    dy = (yy - cy) / (n * 0.5)
    r = np.sqrt(dx * dx + dy * dy)
    core = np.exp(-(r * 4.8) ** 2)
    halo = np.clip(1.0 - r, 0.0, 1.0) ** 2.2 * 0.60
    a = np.clip(core + halo, 0.0, 1.0)
    axis = (np.exp(-(np.abs(dx) * 20.0) ** 2) + np.exp(-(np.abs(dy) * 20.0) ** 2))
    a = np.clip(a + axis * 0.14 * np.clip(1.0 - r, 0.0, 1.0), 0.0, 1.0)
    return white_rgba(a, n, n)


def make_dab(n_w=128, n_h=96):
    rng = np.random.default_rng(20261222)
    yy, xx = np.mgrid[0:n_h, 0:n_w].astype(np.float32)
    u = (xx / (n_w - 1)) * 2.0 - 1.0
    v = (yy / (n_h - 1)) * 2.0 - 1.0
    center = 0.16 * np.sin(u * math.pi * 1.2 + 0.4)
    body = np.clip(1.0 - u * u, 0.0, 1.0) ** 0.65
    varying = 0.80 + 0.20 * np.sin(u * 7.0 + 0.8)
    half_thick = 0.36 * body * varying + 0.025
    d = (v - center) / half_thick
    a = np.exp(-d * d * 2.3) * np.clip(body * 3.2, 0.0, 1.0)
    bristle = 0.72 + 0.20 * np.sin(v * 24.0 + u * 4.0) + 0.08 * np.sin(v * 41.0 - u * 6.0)
    dry = 0.82 + 0.18 * np.sin(u * 13.0 + 1.7)
    noise = 0.92 + 0.08 * rng.random((n_h, n_w))
    a = np.clip(a * bristle * dry * noise, 0.0, 1.0)
    img = Image.fromarray((a * 255).astype(np.uint8), "L")
    img = img.filter(ImageFilter.GaussianBlur(0.7))
    return white_rgba(np.asarray(img).astype(np.float32) / 255.0, n_w, n_h)


def make_swirl(n=256):
    big_n = n * 2
    big = Image.new("L", (big_n, big_n), 0)
    d = ImageDraw.Draw(big)
    c = big_n / 2.0
    for arm in range(3):
        start = arm * (math.pi * 2 / 3.0)
        prev = None
        for i in range(80):
            t = i / 79.0
            ang = start + t * math.pi * 2.45
            rad = c * (0.13 + 0.72 * t)
            x = c + math.cos(ang) * rad
            y = c + math.sin(ang) * rad
            wdt = int(4 + 16 * (1.0 - t) + 2 * math.sin(t * 9.0))
            fill = int(150 + 95 * (1.0 - t))
            if prev is not None:
                d.line((prev[0], prev[1], x, y), fill=fill, width=max(2, wdt))
                d.ellipse((x - wdt / 2, y - wdt / 2, x + wdt / 2, y + wdt / 2), fill=fill)
            prev = (x, y)
    rng = random.Random(7)
    for i in range(12):
        ang = rng.uniform(0, math.pi * 2)
        rad = c * rng.uniform(0.15, 0.78)
        x = c + math.cos(ang) * rad
        y = c + math.sin(ang) * rad
        rr = rng.uniform(2.5, 6.0)
        d.ellipse((x - rr, y - rr, x + rr, y + rr), fill=rng.randint(130, 220))
    big = big.filter(ImageFilter.GaussianBlur(3.2)).resize((n, n), Image.LANCZOS)
    arr = np.asarray(big).astype(np.float32) / 255.0
    arr = np.clip(arr * 1.08, 0.0, 1.0)
    return white_rgba(arr, n, n)


def make_burst_ring(n=512):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    c = (n - 1) / 2.0
    dx = (xx - c) / c
    dy = (yy - c) / c
    r = np.sqrt(dx * dx + dy * dy)
    ang = np.arctan2(dy, dx)
    wobble = 1.0 + 0.018 * np.sin(ang * 7.0 + 0.4) + 0.010 * np.sin(ang * 13.0)
    ring = np.exp(-((r - 0.66 * wobble) / 0.028) ** 2)
    fine = 0.72 + 0.20 * np.sin(ang * 38.0 + 0.6) + 0.08 * np.sin(ang * 71.0)
    outer = np.exp(-((r - 0.73 * wobble) / 0.055) ** 2)
    streaks = np.clip(np.sin(ang * 27.0 + 0.9), 0.0, 1.0) ** 3 * 0.55
    inner = np.exp(-((r - 0.58) / 0.10) ** 2) * 0.16
    a = np.clip(ring * fine * 0.95 + outer * streaks + inner, 0.0, 1.0)
    img = Image.fromarray((a * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.8))
    arr = np.asarray(img).astype(np.float32) / 255.0
    return white_rgba(arr, n, n)


def tint(img, color, alpha_mul=1.0):
    arr = np.asarray(img).astype(np.float32)
    out = np.zeros_like(arr)
    out[..., 0] = color[0] * 255.0
    out[..., 1] = color[1] * 255.0
    out[..., 2] = color[2] * 255.0
    out[..., 3] = np.clip(arr[..., 3] * alpha_mul, 0, 255)
    return Image.fromarray(out.astype(np.uint8), "RGBA")


def add_layer(base, layer, x, y, mode="normal"):
    if mode == "add":
        b = np.asarray(base.convert("RGB")).astype(np.float32)
        l = np.asarray(layer).astype(np.float32)
        h, w = l.shape[:2]
        bh, bw = b.shape[:2]
        x0, y0 = int(x), int(y)
        x1, y1 = min(bw, x0 + w), min(bh, y0 + h)
        if x1 <= x0 or y1 <= y0:
            return base
        sx0, sy0 = max(0, -x0), max(0, -y0)
        sx1, sy1 = sx0 + (x1 - max(0, x0)), sy0 + (y1 - max(0, y0))
        lc = l[sy0:sy1, sx0:sx1]
        dst = b[max(0, y0):y1, max(0, x0):x1]
        a = lc[..., 3:4] / 255.0
        dst[...] = np.clip(dst + lc[..., :3] * a * 0.55, 0, 255)
        return Image.fromarray(b.astype(np.uint8), "RGB").convert("RGBA")
    base.alpha_composite(layer, (int(x), int(y)))
    return base


def preview(vignette, warmth, ember, dab, swirl, burst):
    W, H = 1280, 720
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    nx, ny = xx / W, yy / H
    r = np.zeros((H, W, 3), dtype=np.float32)
    r[..., 0] = 16 + 24 * (1.0 - ny) + 10 * nx
    r[..., 1] = 22 + 20 * (1.0 - ny) + 6 * nx
    r[..., 2] = 34 + 30 * (1.0 - ny) + 18 * nx
    base = Image.fromarray(np.clip(r, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    wl = tint(warmth.resize((W, H), Image.LANCZOS), (1.0, 0.86, 0.66), 0.85)
    base = add_layer(base, wl, 0, 0, "add")
    sw = tint(swirl.resize((760, 760), Image.LANCZOS), (1.0, 0.58, 0.24), 0.18).rotate(18, resample=Image.BICUBIC, expand=True)
    base = add_layer(base, sw, -120, 120, "add")
    sw2 = tint(swirl.resize((640, 640), Image.LANCZOS), (0.35, 0.55, 1.0), 0.13).rotate(200, resample=Image.BICUBIC, expand=True)
    base = add_layer(base, sw2, W - 500, -140, "add")

    d = ImageDraw.Draw(base)
    d.ellipse((W * 0.12, H * 0.38, W * 0.34, H * 0.85), fill=(26, 34, 52, 255))
    d.ellipse((W * 0.68, H * 0.34, W * 0.88, H * 0.80), fill=(52, 30, 34, 255))
    for i in range(5):
        x = W * 0.28 + i * W * 0.11
        y = H * 0.74 + (i % 2) * 8
        d.rounded_rectangle((x, y, x + W * 0.085, y + H * 0.24), radius=12,
                            fill=(218, 204, 174, 255), outline=(80, 58, 34, 255), width=4)

    corners = [(-90, -80, 480, (1.0, 0.70, 0.28), 0.28, 25),
               (W - 390, -90, 470, (1.0, 0.42, 0.20), 0.22, 190),
               (-80, H - 400, 450, (0.45, 0.58, 1.0), 0.18, 105),
               (W - 380, H - 390, 460, (1.0, 0.66, 0.25), 0.25, 310)]
    for x, y, s, c, a, ang in corners:
        img = tint(swirl.resize((s, s), Image.LANCZOS), c, a).rotate(ang, resample=Image.BICUBIC, expand=True)
        base = add_layer(base, img, x, y, "add")

    rng = random.Random(20261222)
    colors = [(1.0, 0.86, 0.38), (1.0, 0.55, 0.18), (0.92, 0.24, 0.16),
              (0.98, 0.72, 0.28), (0.45, 0.65, 1.0)]
    for i in range(58):
        sz = rng.randint(8, 26)
        c = rng.choice(colors)
        e = tint(ember.resize((sz, sz), Image.LANCZOS), c, rng.uniform(0.40, 0.85))
        base = add_layer(base, e, rng.randint(0, W), rng.randint(0, H), "add")
    for i in range(14):
        w, h = rng.randint(36, 82), rng.randint(16, 34)
        c = rng.choice(colors[:4] if i % 5 else colors)
        db = tint(dab.resize((w, h), Image.LANCZOS), c, rng.uniform(0.25, 0.48)).rotate(rng.randint(0, 360),
                                                                                       resample=Image.BICUBIC,
                                                                                       expand=True)
        base = add_layer(base, db, rng.randint(-20, W - 30), rng.randint(-20, H - 30), "add")

    vg = vignette.resize((W, H), Image.LANCZOS)
    base.alpha_composite(vg, (0, 0))

    ring = tint(burst.resize((780, 780), Image.LANCZOS), (1.0, 0.74, 0.30), 0.34)
    base = add_layer(base, ring, (W - 780) // 2, (H - 780) // 2 - 10, "add")
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    base.convert("RGB").save(PREVIEW)
    print("saved preview", PREVIEW)


def main():
    os.makedirs(OUT, exist_ok=True)
    warmth = make_warmth()
    vignette = make_vignette()
    ember = make_ember()
    dab = make_dab()
    swirl = make_swirl()
    burst = make_burst_ring()
    warmth.save(os.path.join(OUT, "warmth.png"))
    vignette.save(os.path.join(OUT, "vignette.png"))
    ember.save(os.path.join(OUT, "ember.png"))
    dab.save(os.path.join(OUT, "dab.png"))
    swirl.save(os.path.join(OUT, "swirl.png"))
    burst.save(os.path.join(OUT, "burst_ring.png"))
    print("saved frenzy fx assets ->", OUT)
    preview(vignette, warmth, ember, dab, swirl, burst)


if __name__ == "__main__":
    main()
