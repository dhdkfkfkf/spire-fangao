#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成狂热态战斗特效贴图与预览图（梵高油画风）。

输出到 src/main/resources/fangaoResources/images/ui/frenzy/：
  sky.png          星空油画背景（厚涂漩涡、星晕、月亮）
  frame.png        画面边缘的厚涂油彩边框
  swirl.png        厚涂漩涡笔触（白色遮罩，运行时染色）
  star.png         金色星晕（白色遮罩，运行时染色）
  sunflower.png    向日葵装饰
  cypress.png      柏树剪影
  cypress_r.png    镜像柏树
  petal.png        漂浮花瓣 / 笔触（白色遮罩）
  ember.png        四角星火光
  dab.png          厚涂颜料碎片
  warmth.png       暖金光晕
  vignette.png     暗角
  burst_ring.png   进入狂热的星芒冲击环

另输出预览图：art/ui/frenzy_fx_preview.png（1280x720）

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

# 与 FrenzyScreenFx.java 中的 STAR_POS 保持一致（归一化坐标 x, y, 相对 min(w,h) 的大小）
STARS = [
    (0.080, 0.120, 0.062),
    (0.210, 0.095, 0.050),
    (0.340, 0.175, 0.046),
    (0.505, 0.080, 0.056),
    (0.635, 0.195, 0.042),
    (0.765, 0.100, 0.065),
    (0.115, 0.405, 0.042),
    (0.925, 0.420, 0.050),
    (0.430, 0.330, 0.040),
    (0.650, 0.455, 0.044),
]

VORTICES = [
    # cx, cy, radius(相对 W), 方向, 强度
    (0.175, 0.330, 0.200, 1.0, 1.00),
    (0.790, 0.265, 0.215, -1.0, 0.95),
    (0.505, 0.470, 0.260, 1.0, 0.82),
    (0.295, 0.770, 0.140, -1.0, 0.78),
    (0.745, 0.755, 0.150, 1.0, 0.78),
]

DEEP = [(15, 28, 76), (21, 43, 108), (27, 62, 136), (28, 79, 152)]
COBALT = [(24, 58, 142), (32, 84, 166), (35, 112, 176), (25, 105, 154)]
TEAL = [(18, 118, 146), (30, 136, 150), (56, 150, 150), (80, 142, 170)]
VIOLET = [(70, 66, 142), (96, 78, 156), (118, 82, 142)]
GOLD = [(236, 178, 66), (250, 212, 112), (214, 132, 44)]
CREAM = [(255, 236, 164), (255, 226, 132)]
CRIMSON = [(158, 46, 42), (118, 36, 46), (190, 70, 38)]


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a + 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def white_rgba(alpha, w=None, h=None):
    hh = alpha.shape[0] if h is None else h
    ww = alpha.shape[1] if w is None else w
    arr = np.full((hh, ww, 4), 255, dtype=np.uint8)
    arr[..., 3] = np.clip(alpha * 255.0, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def lerp_color(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def clamp_color(c):
    return tuple(int(max(0, min(255, v))) for v in c)


def flow_vector(x, y, w, h):
    vx = 14.0 + 6.0 * math.sin(y * 0.012)
    vy = 5.0 * math.sin(x * 0.010 + y * 0.013)
    for cx, cy, rr, direction, strength in VORTICES:
        dx = (x / w - cx) * w
        dy = (y / h - cy) * h
        radius = rr * w
        r2 = (dx * dx + dy * dy) / (radius * radius)
        if r2 > 8.0:
            continue
        fall = math.exp(-r2 * 1.35)
        inv = 1.0 / math.sqrt(dx * dx + dy * dy + 1.0)
        tx = -dy * inv
        ty = dx * inv
        swirl = direction * strength * fall * 48.0
        vx += tx * swirl - dx * inv * fall * 5.0
        vy += ty * swirl - dy * inv * fall * 5.0
    return vx, vy


def trace_stroke(x, y, field, step, steps, w, h, margin=40.0):
    pts = [(x, y)]
    for _ in range(steps):
        vx, vy = field(x, y, w, h)
        n = math.hypot(vx, vy)
        if n < 1e-4:
            break
        x += vx / n * step
        y += vy / n * step
        if x < -margin or y < -margin or x > w + margin or y > h + margin:
            break
        pts.append((x, y))
    return pts


def brush_line(draw, pts, width, color, rng):
    if len(pts) < 2:
        return
    width = int(max(1, round(width)))
    dark = clamp_color((color[0] * 0.58, color[1] * 0.58, color[2] * 0.62))
    light = clamp_color((color[0] + 52, color[1] + 46, color[2] + 34))
    shadow = [(p[0] + 1.6, p[1] + 1.6) for p in pts]
    draw.line(shadow, fill=dark, width=width + 2, joint="curve")
    draw.line(pts, fill=color, width=width, joint="curve")
    hi = [(p[0] - 0.9, p[1] - 1.1) for p in pts]
    draw.line(hi, fill=light, width=max(1, width // 3), joint="curve")
    for p in (pts[0], pts[-1]):
        r = width * 0.5
        draw.ellipse((p[0] - r, p[1] - r, p[0] + r, p[1] + r), fill=color)


def pick_sky_color(nx, ny, rng):
    near_star = False
    for sx, sy, ss in STARS:
        if math.hypot((nx - sx) * 16.0 / 9.0, ny - sy) < ss * 1.9:
            near_star = True
            break
    if near_star and rng.random() < 0.70:
        return rng.choice(GOLD + CREAM)
    if math.hypot((nx - 0.88) * 16.0 / 9.0, ny - 0.16) < 0.17 and rng.random() < 0.65:
        return rng.choice(GOLD + CREAM + [(226, 142, 52)])
    r = rng.random()
    if ny > 0.72 and r < 0.20:
        return rng.choice(GOLD + [(120, 116, 54), (66, 102, 70)])
    if r < 0.14:
        return rng.choice(GOLD + CRIMSON)
    if r < 0.48:
        return rng.choice(DEEP + COBALT)
    if r < 0.78:
        return rng.choice(COBALT + TEAL)
    if r < 0.90:
        return rng.choice(VIOLET + TEAL)
    return rng.choice(GOLD + CREAM)


def painted_ring(draw, cx, cy, radius, width, color, rng, wobble=0.04, segments=72):
    pts = []
    phase = rng.random() * math.pi * 2
    for i in range(segments + 1):
        a = (i / segments) * math.pi * 2
        rr = radius * (1.0 + wobble * math.sin(a * 7 + phase) + wobble * 0.5 * math.sin(a * 13))
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    for i in range(0, len(pts) - 1, 3):
        seg = pts[i:i + 5]
        if len(seg) < 2:
            continue
        c = clamp_color((color[0] + rng.randint(-16, 16),
                         color[1] + rng.randint(-12, 12),
                         color[2] + rng.randint(-10, 10)))
        draw.line(seg, fill=c, width=max(1, int(width + rng.uniform(-1, 1))), joint="curve")


def draw_sky_star(draw, cx, cy, radius, rng):
    # 梵高式星晕：多层颤动色环 + 明亮核心 + 短促放射笔触
    rings = [
        (1.00, max(2.0, radius * 0.12), (214, 142, 46)),
        (0.78, max(2.0, radius * 0.14), (244, 190, 68)),
        (0.54, max(2.0, radius * 0.14), (255, 224, 128)),
    ]
    for frac, width, color in rings:
        painted_ring(draw, cx, cy, radius * frac, width, color, rng, wobble=0.045)
    core = radius * 0.25
    draw.ellipse((cx - core, cy - core, cx + core, cy + core), fill=(255, 246, 198))
    for i in range(14):
        a = rng.random() * math.pi * 2
        r0 = radius * rng.uniform(0.18, 0.30)
        r1 = radius * rng.uniform(0.45, 0.86)
        draw.line((cx + math.cos(a) * r0, cy + math.sin(a) * r0,
                   cx + math.cos(a) * r1, cy + math.sin(a) * r1),
                  fill=rng.choice(CREAM + GOLD), width=max(1, int(radius * 0.07)))


def draw_sky_moon(draw, cx, cy, radius, rng):
    for frac, width, color in [(1.35, max(2, radius * 0.11), (208, 118, 42)),
                               (1.08, max(2, radius * 0.12), (242, 172, 56)),
                               (0.83, max(2, radius * 0.11), (255, 214, 108))]:
        painted_ring(draw, cx, cy, radius * frac, width, color, rng, wobble=0.05)
    # 新月
    pts_outer = []
    pts_inner = []
    for i in range(48):
        a = -math.pi * 0.62 + i / 47.0 * math.pi * 1.24
        pts_outer.append((cx + math.cos(a) * radius, cy + math.sin(a) * radius))
    for i in range(48):
        a = math.pi * 0.62 - i / 47.0 * math.pi * 1.02
        pts_inner.append((cx + math.cos(a) * radius * 0.78 + radius * 0.24,
                          cy + math.sin(a) * radius * 0.78))
    # 用较稳妥的圆盘减法生成新月遮罩，避免内外弧线接错
    moon = Image.new("L", (int(radius * 4), int(radius * 4)), 0)
    md = ImageDraw.Draw(moon)
    mcx = mcy = radius * 2
    md.ellipse((mcx - radius, mcy - radius, mcx + radius, mcy + radius), fill=255)
    md.ellipse((mcx - radius * 0.72 + radius * 0.38, mcy - radius,
                mcx + radius * 0.72 + radius * 0.38, mcy + radius), fill=0)
    moon_rgb = Image.new("RGB", moon.size, (255, 220, 122))
    draw._image.paste(moon_rgb, (int(cx - radius * 2), int(cy - radius * 2)), moon)


def make_sky(w=1024, h=576):
    rng = random.Random(20261222)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = xx / (w - 1)
    ny = yy / (h - 1)
    stops = [
        (0.00, (10, 18, 52)),
        (0.18, (17, 36, 96)),
        (0.38, (23, 66, 132)),
        (0.58, (23, 98, 132)),
        (0.78, (46, 92, 96)),
        (1.00, (54, 64, 48)),
    ]
    arr = np.zeros((h, w, 3), dtype=np.float32)
    for i in range(len(stops) - 1):
        y0, c0 = stops[i]
        y1, c1 = stops[i + 1]
        mask = (ny >= y0) & (ny <= y1)
        t = np.clip((ny - y0) / (y1 - y0), 0.0, 1.0)[..., None]
        seg = np.array(c0, dtype=np.float32) * (1.0 - t) + np.array(c1, dtype=np.float32) * t
        arr += seg * mask[..., None]
    base = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB")
    draw = ImageDraw.Draw(base)

    # 大量顺流短笔触，构成颜料流动的星空
    for i in range(4700):
        x = rng.uniform(-30, w + 30)
        y = rng.uniform(-30, h + 30)
        steps = rng.randint(7, 19)
        step = rng.uniform(3.0, 7.5)
        pts = trace_stroke(x, y, flow_vector, step, steps, w, h)
        if len(pts) < 3:
            continue
        color = pick_sky_color(x / w, y / h, rng)
        width = rng.uniform(1.8, 5.4)
        if i % 13 == 0:
            # 偶尔拉出较粗的厚涂长笔触，形成明显色带
            width = rng.uniform(5.5, 9.5)
            steps = rng.randint(12, 24)
            pts = trace_stroke(x, y, flow_vector, rng.uniform(5.0, 8.0), steps, w, h)
        brush_line(draw, pts, width, color, rng)

    # 星与月
    for sx, sy, ss in STARS:
        cx = sx * w
        cy = sy * h
        radius = ss * min(w, h) * 0.95
        draw_sky_star(draw, cx, cy, radius, rng)
    moon_x, moon_y = 0.885 * w, 0.155 * h
    draw_sky_moon(draw, moon_x, moon_y, 0.068 * min(w, h), rng)

    # 轻微颗粒与柔化，保留笔触
    noise = np.random.default_rng(7).normal(0.0, 2.6, (h, w, 1)).astype(np.float32)
    final = np.clip(np.asarray(base).astype(np.float32) + noise, 0, 255).astype(np.uint8)
    return Image.fromarray(final, "RGB")


def make_frame(w=1024, h=576):
    rng = random.Random(20261223)
    rgb = Image.new("RGB", (w, h), (0, 0, 0))
    mask = Image.new("L", (w, h), 0)
    draw = ImageDraw.Draw(rgb)
    mdraw = ImageDraw.Draw(mask)

    def edge_flow(x, y, ww, hh):
        nx0, ny0 = x / ww, y / hh
        dl = min(nx0, 1.0 - nx0) * ww
        dt = min(ny0, 1.0 - ny0) * hh
        if dt < dl:
            # 顶边 / 底边横向流动
            dir_sign = -1.0 if ny0 < 0.5 else 1.0
            vx = 26.0 * (1.0 if dir_sign > 0 else -1.0)
            vy = 10.0 * math.sin(x * 0.022 + (0.0 if ny0 < 0.5 else 2.0))
        else:
            vx = 10.0 * math.sin(y * 0.021 + (0.0 if nx0 < 0.5 else 2.0))
            vy = 26.0 * (1.0 if nx0 > 0.5 else -1.0)
        # 四角漩涡
        for cx, cy, direction in [(0.055, 0.10, 1.0), (0.945, 0.10, -1.0),
                                  (0.055, 0.90, -1.0), (0.945, 0.90, 1.0)]:
            dx = (nx0 - cx) * ww
            dy = (ny0 - cy) * hh
            R = 0.135 * ww
            r2 = (dx * dx + dy * dy) / (R * R)
            if r2 < 7.0:
                fall = math.exp(-r2 * 1.25)
                inv = 1.0 / math.sqrt(dx * dx + dy * dy + 1.0)
                swirl = direction * fall * 52.0
                vx += -dy * inv * swirl - dx * inv * fall * 6.0
                vy += dx * inv * swirl - dy * inv * fall * 6.0
        return vx, vy

    border_colors = COBALT + TEAL + VIOLET + GOLD + [(236, 122, 52)] + CRIMSON
    for i in range(2300):
        side = rng.random()
        band = rng.uniform(8, 108)
        if side < 0.32:
            x, y = rng.uniform(-20, w + 20), band
        elif side < 0.60:
            x, y = rng.uniform(-20, w + 20), h - band
        elif side < 0.80:
            x, y = band, rng.uniform(-20, h + 20)
        else:
            x, y = w - band, rng.uniform(-20, h + 20)
        # 角落额外聚集漩涡笔触
        if rng.random() < 0.32:
            cx, cy = rng.choice([(0.055, 0.10), (0.945, 0.10), (0.055, 0.90), (0.945, 0.90)])
            a = rng.random() * math.pi * 2
            r = rng.uniform(0.0, 0.18) * w
            x = cx * w + math.cos(a) * r
            y = cy * h + math.sin(a) * r
        steps = rng.randint(8, 22)
        pts = trace_stroke(x, y, edge_flow, rng.uniform(3.5, 7.5), steps, w, h, margin=80.0)
        if len(pts) < 3:
            continue
        color = rng.choice(border_colors)
        if rng.random() < 0.10:
            color = rng.choice(GOLD + CREAM + [(230, 126, 48)])
        width = rng.uniform(3.0, 8.5)
        brush_line(draw, pts, width, color, rng)
        mdraw.line(pts, fill=255, width=int(width + 3), joint="curve")

    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    edge_dist = np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, h - 1 - yy))
    band_alpha = 1.0 - smoothstep(34.0, 118.0, edge_dist)
    corner = np.zeros((h, w), dtype=np.float32)
    for cx, cy in [(0, 0), (w, 0), (0, h), (w, h)]:
        d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
        corner = np.maximum(corner, 1.0 - smoothstep(120.0, 235.0, d))
    edge_mask = np.clip(np.maximum(band_alpha, corner * 0.90), 0.0, 1.0)
    stroke_mask = np.asarray(mask).astype(np.float32) / 255.0
    alpha = np.clip(stroke_mask * edge_mask, 0.0, 1.0)
    arr = np.dstack([np.asarray(rgb), (alpha * 255).astype(np.uint8)])
    out = Image.fromarray(arr, "RGBA")
    return out.filter(ImageFilter.GaussianBlur(0.35))


def make_warmth(w=512, h=288):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = (xx / (w - 1)) * 2.0 - 1.0
    ny = (yy / (h - 1)) * 2.0 - 1.0
    dx = nx * 0.92
    dy = (ny - 0.28) * 1.20
    r = np.sqrt(dx * dx + dy * dy)
    ang = np.arctan2(dy, dx)
    core = np.clip(1.0 - r / 1.05, 0.0, 1.0) ** 2.0
    rays = (0.5 + 0.5 * np.sin(ang * 14.0 + 0.5)) * np.clip(1.0 - r / 1.25, 0.0, 1.0) ** 3.0
    edge = np.clip(np.abs(nx) * 0.55 + np.abs(ny) * 0.45 - 0.30, 0.0, 1.0)
    a = np.clip(core * 0.62 + edge * 0.20 + rays * 0.10, 0.0, 0.74)
    col = np.zeros((h, w, 3), dtype=np.float32)
    col[..., 0] = (0.96 * core + 0.58 * rays + 0.44 * (1.0 - core)) * 255.0
    col[..., 1] = (0.64 * core + 0.34 * rays + 0.12 * (1.0 - core)) * 255.0
    col[..., 2] = (0.20 * core + 0.08 * rays + 0.10 * (1.0 - core)) * 255.0
    arr = np.dstack([col, a * 255.0]).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def make_vignette(w=512, h=288):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = (xx / (w - 1)) * 2.0 - 1.0
    ny = (yy / (h - 1)) * 2.0 - 1.0
    box = np.maximum(np.abs(nx), np.abs(ny))
    rad = np.sqrt(nx * nx * 0.78 + ny * ny * 0.9)
    edge = np.maximum(smoothstep(0.72, 1.0, box), smoothstep(0.80, 1.16, rad))
    edge = np.clip(edge, 0.0, 1.0)
    # 边缘带一点绯红危险感，但主体是深蓝紫油画暗角
    a = (edge ** 2.1) * 0.52
    t = edge
    col = np.zeros((h, w, 3), dtype=np.float32)
    col[..., 0] = 20.0 + 86.0 * t
    col[..., 1] = 12.0 + 20.0 * t
    col[..., 2] = 38.0 + 26.0 * t
    arr = np.dstack([col, a * 255.0]).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def make_swirl(n=512):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    c = (n - 1) / 2.0
    dx = (xx - c) / c
    dy = (yy - c) / c
    r = np.sqrt(dx * dx + dy * dy)
    ang = np.arctan2(dy, dx)
    alpha = np.zeros((n, n), dtype=np.float32)
    for arm in range(3):
        phase = ang - arm * (math.pi * 2.0 / 3.0) + 3.15 * np.log(r + 0.105)
        d = np.arctan2(np.sin(phase), np.cos(phase))
        width = 0.52 - 0.10 * r
        arm_a = np.exp(-(d / width) ** 2)
        alpha = np.maximum(alpha, arm_a)
    core = np.exp(-(r / 0.16) ** 2) * 0.85
    alpha = np.maximum(alpha, core)
    radial = smoothstep(0.97, 0.72, r) * smoothstep(0.03, 0.10, r)
    ridge = 0.70 + 0.19 * np.sin(ang * 29.0 + r * 46.0 + 0.7) + 0.11 * np.sin(r * 78.0 - ang * 13.0)
    alpha = np.clip(alpha * radial * ridge, 0.0, 1.0)
    img = Image.fromarray((alpha * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.6))
    return white_rgba(np.asarray(img).astype(np.float32) / 255.0)


def make_star(n=256):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    c = (n - 1) / 2.0
    dx = (xx - c) / c
    dy = (yy - c) / c
    r = np.sqrt(dx * dx + dy * dy)
    ang = np.arctan2(dy, dx)
    alpha = np.exp(-(r / 0.10) ** 2) * 1.0 + np.exp(-(r / 0.24) ** 2) * 0.32
    for R, wd, amp in [(0.34, 0.045, 0.55), (0.52, 0.052, 0.40), (0.70, 0.056, 0.28)]:
        rr = R * (1.0 + 0.038 * np.sin(ang * 7.0 + R * 19.0) + 0.018 * np.sin(ang * 13.0))
        ring = np.exp(-((r - rr) / wd) ** 2)
        brush = 0.65 + 0.35 * np.sin(ang * 22.0 + R * 42.0)
        alpha += ring * amp * brush
    rays = np.maximum(np.cos(ang * 4.0), 0.0) ** 10.0 * np.exp(-(r / 0.46) ** 2) * 0.32
    rays += np.maximum(np.cos(ang * 8.0 + 0.4), 0.0) ** 16.0 * np.exp(-(r / 0.38) ** 2) * 0.16
    alpha = (alpha + rays) * smoothstep(1.0, 0.82, r)
    img = Image.fromarray((np.clip(alpha, 0, 1) * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.55))
    return white_rgba(np.asarray(img).astype(np.float32) / 255.0)


def make_ember(n=64):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    cx = cy = (n - 1) / 2.0
    dx = (xx - cx) / (n * 0.5)
    dy = (yy - cy) / (n * 0.5)
    r = np.sqrt(dx * dx + dy * dy)
    core = np.exp(-(r * 5.4) ** 2)
    axis = np.exp(-(np.abs(dx) * 17.0) ** 2) + np.exp(-(np.abs(dy) * 17.0) ** 2)
    diag = (np.exp(-(np.abs(dx + dy) * 22.0) ** 2) + np.exp(-(np.abs(dx - dy) * 22.0) ** 2)) * 0.35
    halo = np.clip(1.0 - r, 0.0, 1.0) ** 2.4 * 0.45
    a = np.clip(core + (axis + diag) * np.clip(1.0 - r, 0.0, 1.0) * 0.60 + halo, 0.0, 1.0)
    return white_rgba(a, n, n)


def make_dab(n_w=128, n_h=96):
    rng = np.random.default_rng(20261222)
    yy, xx = np.mgrid[0:n_h, 0:n_w].astype(np.float32)
    u = (xx / (n_w - 1)) * 2.0 - 1.0
    v = (yy / (n_h - 1)) * 2.0 - 1.0
    center = 0.18 * np.sin(u * math.pi * 1.1 + 0.4)
    body = np.clip(1.0 - u * u, 0.0, 1.0) ** 0.60
    varying = 0.78 + 0.22 * np.sin(u * 7.0 + 0.8)
    half_thick = 0.40 * body * varying + 0.02
    d = (v - center) / half_thick
    a = np.exp(-d * d * 2.1) * np.clip(body * 3.2, 0.0, 1.0)
    bristle = 0.66 + 0.24 * np.sin(v * 27.0 + u * 4.0) + 0.10 * np.sin(v * 47.0 - u * 6.0)
    dry = 0.80 + 0.20 * np.sin(u * 14.0 + 1.7)
    noise = 0.92 + 0.08 * rng.random((n_h, n_w))
    a = np.clip(a * bristle * dry * noise * 1.08, 0.0, 1.0)
    img = Image.fromarray((a * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.55))
    return white_rgba(np.asarray(img).astype(np.float32) / 255.0, n_w, n_h)


def make_petal(n=64):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    u = (xx / (n - 1)) * 2.0 - 1.0
    v = (yy / (n - 1)) * 2.0 - 1.0
    body = np.clip(1.0 - u * u, 0.0, 1.0) ** 0.55
    half = 0.50 * body + 0.02
    a = np.exp(-(v / half) ** 4.0) * smoothstep(-1.0, -0.78, u) * smoothstep(1.0, 0.78, u)
    ridge = 0.82 + 0.18 * np.sin(v * 15.0)
    img = Image.fromarray((np.clip(a * ridge, 0, 1) * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.5))
    return white_rgba(np.asarray(img).astype(np.float32) / 255.0, n, n)


def make_sunflower(n=320):
    ss = 2
    size = n * ss
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2.0
    rng = random.Random(20261224)

    def petal(ang, r0, r1, halfw, color, vein, outline):
        px, py = math.cos(ang), math.sin(ang)
        nx, ny = -py, px
        left = []
        right = []
        for i in range(26):
            t = i / 25.0
            rr = r0 + (r1 - r0) * t
            w = halfw * (math.sin(math.pi * t) ** 0.62) * (0.88 + 0.12 * math.sin(t * 9.0))
            left.append((c + px * rr + nx * w, c + py * rr + ny * w))
            right.append((c + px * rr - nx * w, c + py * rr - ny * w))
        pts = left + right[::-1]
        d.polygon(pts, fill=color, outline=outline)
        d.line([(c + px * r0, c + py * r0), (c + px * (r0 + (r1 - r0) * 0.86), c + py * (r0 + (r1 - r0) * 0.86))],
               fill=vein, width=max(2, ss * 2))
        d.line(pts + [pts[0]], fill=outline, width=max(2, ss * 2), joint="curve")

    outer_colors = [(224, 132, 34), (242, 162, 44), (204, 106, 30), (250, 186, 58)]
    inner_colors = [(252, 204, 62), (255, 220, 94), (236, 174, 42)]
    # 外层花瓣
    for k in range(24):
        ang = k * (math.pi * 2.0 / 24.0) + rng.uniform(-0.055, 0.055)
        r1 = size * rng.uniform(0.455, 0.492)
        petal(ang, size * 0.185, r1, size * 0.054,
              rng.choice(outer_colors), (255, 206, 92), (106, 50, 22))
    # 内层花瓣
    for k in range(16):
        ang = k * (math.pi * 2.0 / 16.0) + 0.2 + rng.uniform(-0.05, 0.05)
        petal(ang, size * 0.125, size * rng.uniform(0.32, 0.355), size * 0.046,
              rng.choice(inner_colors), (255, 235, 132), (122, 64, 24))
    # 花盘
    cr = size * 0.155
    d.ellipse((c - cr, c - cr, c + cr, c + cr), fill=(74, 38, 20), outline=(46, 22, 14), width=ss * 4)
    d.ellipse((c - cr * 0.82, c - cr * 0.82, c + cr * 0.82, c + cr * 0.82), fill=(102, 54, 24))
    for i in range(110):
        a = i * 2.399963
        rr = cr * 0.78 * math.sqrt(i / 110.0)
        x = c + math.cos(a) * rr
        y = c + math.sin(a) * rr
        r = size * 0.011 * (0.8 + 0.4 * rng.random())
        col = rng.choice([(164, 96, 34), (190, 116, 42), (128, 68, 26), (212, 144, 56)])
        d.ellipse((x - r, y - r, x + r, y + r), fill=col)
    d.ellipse((c - cr * 0.32, c - cr * 0.32, c + cr * 0.32, c + cr * 0.32), fill=(150, 86, 32))
    img = img.resize((n, n), Image.LANCZOS)
    # 轻微油画颗粒
    arr = np.asarray(img).astype(np.float32)
    noise = np.random.default_rng(9).normal(0.0, 6.0, (n, n, 1)).astype(np.float32)
    arr[..., :3] = np.clip(arr[..., :3] + noise, 0, 255)
    return Image.fromarray(arr.astype(np.uint8), "RGBA")


def make_cypress(w=256, h=512):
    rng = random.Random(20261225)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = xx / w
    ny = yy / h
    mask = np.zeros((h, w), dtype=np.float32)
    flames = [(0.50, 0.36, 0.055, 1.0), (0.36, 0.50, 0.070, 0.94), (0.64, 0.46, 0.072, 0.96)]
    for cx, top, halfw, life in flames:
        t = np.clip((ny - top) / (0.98 - top), 0.0, 1.0)
        wobble = 0.035 * np.sin(ny * 15.0 + cx * 12.0)
        half = halfw * (t ** 0.62) * (1.05 - 0.28 * t)
        d = np.abs(nx - (cx + wobble * (1.0 - 0.3 * t)))
        flame_a = (d < half) & (ny > top)
        # 顶部/边缘柔化
        edge = np.clip((half - d) / (halfw * 0.16 + 1e-5), 0.0, 1.0)
        mask = np.maximum(mask, np.where(flame_a, edge * life, 0.0))
    mask = np.clip(mask, 0.0, 1.0)

    rgb = Image.new("RGB", (w, h), (8, 30, 28))
    d = ImageDraw.Draw(rgb)
    colors = [(8, 34, 30), (10, 48, 42), (14, 62, 54), (18, 74, 72), (26, 88, 88),
              (18, 46, 74), (34, 86, 66), (62, 92, 50), (92, 82, 38)]
    for i in range(1200):
        x = rng.uniform(w * 0.08, w * 0.92)
        y0 = h * rng.uniform(0.30, 1.02)
        length = rng.uniform(40, 150)
        pts = []
        for k in range(10):
            t = k / 9.0
            yy0 = y0 - t * length
            xx0 = x + math.sin(t * 6.0 + x * 0.03) * rng.uniform(5, 13) * t
            pts.append((xx0, yy0))
        col = rng.choice(colors)
        width = rng.uniform(3.0, 8.5)
        brush_line(d, pts, width, col, rng)
    # 高光暖色短笔触
    for i in range(90):
        x = rng.uniform(w * 0.20, w * 0.78)
        y0 = h * rng.uniform(0.46, 0.95)
        length = rng.uniform(18, 55)
        d.line((x, y0, x + rng.uniform(-7, 7), y0 - length),
               fill=rng.choice([(158, 132, 46), (116, 122, 50), (192, 148, 54)]),
               width=rng.randint(2, 4))
    arr = np.dstack([np.asarray(rgb), (mask * 232.0).astype(np.uint8)])
    out = Image.fromarray(arr, "RGBA").filter(ImageFilter.GaussianBlur(0.55))
    return out


def make_burst_ring(n=512):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    c = (n - 1) / 2.0
    dx = (xx - c) / c
    dy = (yy - c) / c
    r = np.sqrt(dx * dx + dy * dy)
    ang = np.arctan2(dy, dx)
    wobble = 1.0 + 0.058 * np.sin(ang * 12.0 + 0.4) + 0.022 * np.sin(ang * 24.0)
    ring = np.exp(-((r - 0.64 * wobble) / 0.030) ** 2)
    fine = 0.66 + 0.24 * np.sin(ang * 36.0 + 0.6) + 0.10 * np.sin(ang * 64.0)
    outer = np.exp(-((r - 0.73 * wobble) / 0.050) ** 2)
    petals = np.maximum(np.cos(ang * 12.0), 0.0) ** 4.0 * np.exp(-((r - 0.78) / 0.12) ** 2)
    inner = np.exp(-((r - 0.49 * wobble) / 0.026) ** 2) * 0.55
    inner_glow = np.exp(-((r - 0.42) / 0.15) ** 2) * 0.16
    a = np.clip(ring * fine * 0.95 + outer * petals * 0.85 + inner * fine + inner_glow, 0.0, 1.0)
    img = Image.fromarray((a * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.8))
    return white_rgba(np.asarray(img).astype(np.float32) / 255.0)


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
        dst[...] = np.clip(dst + lc[..., :3] * a * 0.85, 0, 255)
        return Image.fromarray(b.astype(np.uint8), "RGB").convert("RGBA")
    base.alpha_composite(layer, (int(x), int(y)))
    return base


def preview(assets):
    W, H = 1280, 720
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    nx, ny = xx / W, yy / H
    r = np.zeros((H, W, 3), dtype=np.float32)
    r[..., 0] = 14 + 18 * (1.0 - ny) + 8 * nx
    r[..., 1] = 20 + 22 * (1.0 - ny) + 6 * nx
    r[..., 2] = 32 + 34 * (1.0 - ny) + 16 * nx
    base = Image.fromarray(np.clip(r, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    # 1) 背景星空（半透明叠在原战斗背景上）
    sky = assets["sky"].resize((W, H), Image.LANCZOS).convert("RGBA")
    sky.putalpha(175)
    base.alpha_composite(sky, (0, 0))

    def add_tex(name, size, x, y, color, alpha, angle=0.0):
        nonlocal base
        im = assets[name]
        if isinstance(size, (int, float)):
            im = im.resize((int(size), int(size)), Image.LANCZOS)
        else:
            im = im.resize((int(size[0]), int(size[1])), Image.LANCZOS)
        im = tint(im, color, alpha)
        if angle:
            im = im.rotate(angle, resample=Image.BICUBIC, expand=True)
        base = add_layer(base, im, x, y, "add")

    # 2) 暖金背景光 + 粗漩涡
    base = add_layer(base, tint(assets["warmth"].resize((W, H), Image.LANCZOS), (1.0, 0.88, 0.66), 0.78), 0, 0, "add")
    add_tex("swirl", 650, -110, 100, (1.0, 0.64, 0.24), 0.28, 15)
    add_tex("swirl", 620, W - 500, -90, (0.34, 0.58, 1.0), 0.26, 205)
    add_tex("swirl", 520, 80, H - 360, (0.22, 0.72, 0.86), 0.20, 105)
    add_tex("swirl", 520, W - 500, H - 340, (1.0, 0.58, 0.24), 0.22, 310)

    # 3) 油彩边框（在角色/卡牌之下，避免遮挡）
    frame = assets["frame"].resize((W, H), Image.LANCZOS).copy()
    fa = np.asarray(frame).astype(np.float32)
    fa[..., 3] *= 0.92
    base.alpha_composite(Image.fromarray(fa.astype(np.uint8), "RGBA"), (0, 0))

    # 4) 背景柏树与向日葵
    for name, x, y, size, alpha in [
        ("cypress", -30, H - 620, (300, 620), 0.76),
        ("cypress_r", W - 270, H - 620, (300, 620), 0.76),
    ]:
        im = assets[name].resize(size, Image.LANCZOS).copy()
        ia = np.asarray(im).astype(np.float32)
        ia[..., 3] *= alpha
        base.alpha_composite(Image.fromarray(ia.astype(np.uint8), "RGBA"), (x, y))

    for name, cx, cy, size, angle, alpha in [
        ("sunflower", W * 0.085, H * 0.70, 190, -12, 0.88),
        ("sunflower", W * 0.925, H * 0.30, 155, 18, 0.82),
        ("sunflower", W * 0.91, H * 0.76, 118, 40, 0.76),
    ]:
        im = assets[name].resize((size, size), Image.LANCZOS)
        im = im.rotate(angle, resample=Image.BICUBIC, expand=True)
        ia = np.asarray(im).astype(np.float32)
        ia[..., 3] *= alpha
        base.alpha_composite(Image.fromarray(ia.astype(np.uint8), "RGBA"),
                             (int(cx - im.width / 2), int(cy - im.height / 2)))

    # 5) 模拟战斗角色与手牌
    d = ImageDraw.Draw(base)
    d.ellipse((W * 0.14, H * 0.40, W * 0.35, H * 0.86), fill=(24, 30, 48, 255), outline=(220, 154, 50, 255), width=4)
    d.ellipse((W * 0.66, H * 0.34, W * 0.86, H * 0.80), fill=(52, 30, 34, 255), outline=(230, 96, 52, 255), width=4)
    for i in range(5):
        x = W * 0.30 + i * W * 0.105
        y = H * 0.72 + (i % 2) * 8
        d.rounded_rectangle((x, y, x + W * 0.085, y + H * 0.24), radius=10,
                            fill=(224, 210, 178, 255), outline=(84, 62, 38, 255), width=4)

    # 6) 前景：暗角、四角漩涡
    base.alpha_composite(tint(assets["vignette"].resize((W, H), Image.LANCZOS), (1, 1, 1), 0.78), (0, 0))
    add_tex("swirl", 380, -80, -70, (1.0, 0.72, 0.28), 0.34, 25)
    add_tex("swirl", 360, W - 300, -80, (1.0, 0.46, 0.20), 0.30, 190)
    add_tex("swirl", 320, -70, H - 280, (0.35, 0.62, 1.0), 0.28, 105)
    add_tex("swirl", 360, W - 310, H - 300, (1.0, 0.68, 0.26), 0.32, 310)
    add_tex("swirl", 300, W * 0.40, -140, (0.4, 0.7, 1.0), 0.18, 70)
    add_tex("swirl", 260, W * 0.55, H - 180, (1.0, 0.5, 0.2), 0.18, 230)

    # 7) 星晕（与 Java 端 STAR_POS 对应）
    star_colors = [(1.0, 0.84, 0.42), (1.0, 0.76, 0.30), (1.0, 0.92, 0.60)]
    for i, (sx, sy, ss) in enumerate(STARS):
        size = ss * min(W, H) * 2.5
        c = star_colors[i % len(star_colors)]
        add_tex("star", size, sx * W - size / 2, sy * H - size / 2, c, 0.88, i * 17)

    # 8) 漂浮花瓣、火星、厚涂碎片
    rng = random.Random(20261226)
    palette = [(1.0, 0.86, 0.38), (1.0, 0.55, 0.18), (0.95, 0.27, 0.16),
               (1.0, 0.72, 0.28), (0.42, 0.64, 1.0), (0.30, 0.82, 0.82)]
    for i in range(20):
        sz = rng.randint(22, 56)
        col = rng.choice(palette[:4])
        add_tex("petal", sz, rng.randint(0, W), rng.randint(0, H), col, rng.uniform(0.42, 0.78), rng.randint(0, 360))
    for i in range(76):
        sz = rng.randint(10, 28)
        col = rng.choice(palette)
        add_tex("ember", sz, rng.randint(0, W), rng.randint(0, H), col, rng.uniform(0.45, 0.92), 0)
    for i in range(26):
        wdt, hgt = rng.randint(46, 96), rng.randint(18, 38)
        col = rng.choice(palette[:4] if i % 5 else palette)
        add_tex("dab", (wdt, hgt), rng.randint(-20, W - 30), rng.randint(-20, H - 30),
                col, rng.uniform(0.30, 0.56), rng.randint(0, 360))

    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    base.convert("RGB").save(PREVIEW)
    print("saved preview", PREVIEW)


def main():
    os.makedirs(OUT, exist_ok=True)
    assets = {
        "sky": make_sky(),
        "frame": make_frame(),
        "warmth": make_warmth(),
        "vignette": make_vignette(),
        "swirl": make_swirl(),
        "star": make_star(),
        "ember": make_ember(),
        "dab": make_dab(),
        "petal": make_petal(),
        "sunflower": make_sunflower(),
        "cypress": make_cypress(),
        "burst_ring": make_burst_ring(),
    }
    assets["cypress_r"] = assets["cypress"].transpose(Image.FLIP_LEFT_RIGHT)

    for name, img in assets.items():
        img.save(os.path.join(OUT, name + ".png"), optimize=True)
    print("saved frenzy fx assets ->", OUT)
    preview(assets)


if __name__ == "__main__":
    main()
