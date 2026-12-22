#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""Generate Vincent card base / frame / art-slot assets.

Geometry is defined in the 512x512 StS custom-card texture space, rendered at
4x and downsampled to 1024 and 512 outputs.

First asset set: Rough Stroke (red / common / attack).
    base_linen_canvas_512/1024.png   - universal textless linen base
    frame_red_512/1024.png           - red-hue painterly frame overlay
    deco_common_512/1024.png         - common rarity sparse decoration
    art_roughstroke_250x190.png      - card art slot image
    art_roughstroke_500x380.png      - large card art slot image
"""
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy.ndimage import gaussian_filter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "art", "card_assets")
PREV = os.path.join(OUT, "previews")
BG_OUT = os.path.join(OUT, "bg")
RES_IMG = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images")
RES_CARDUI = os.path.join(RES_IMG, "cardui")
RES_BG = os.path.join(RES_CARDUI, "bg")
SOURCE_ART = os.path.abspath(os.path.join(ROOT, "..", "..", "..",
                                          "E:/ComfyUI/ComfyUI/output/fangao-vg2/moss_roughstroke_00001_.png"))
# fall back to E:/ path if the relative path does not resolve
if not os.path.exists(SOURCE_ART):
    SOURCE_ART = "E:/ComfyUI/ComfyUI/output/fangao-vg2/moss_roughstroke_00001_.png"

BASE = 512
SS = 4
W = BASE * SS

# 512-space card geometry
BODY = (106, 46, 406, 466)          # 300 x 420, center (256, 256)
BODY_R = 16
ART = (131, 89, 381, 279)           # 250 x 190, center (256, 184)
INNER_INSET = 17                    # paint band 0..17 px
INNER_LINE_INSET = 20.5
TITLE_SAFE = (122, 284, 390, 320)
DESC_SAFE = (120, 326, 392, 440)
TYPE_SAFE = (196, 438, 316, 462)
COST_CENTER = (128, 67)             # card_orb.png bbox (94,33)-(162,101)
COST_RADIUS = 34
NUMBER_CENTER = (380, 67)
NUMBER_SIZE = (38, 34)


def sc(v):
    return int(round(v * SS))


def rounded_rect_mask(rect, radius, size=W):
    im = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle(tuple(sc(v) for v in rect), radius=sc(radius), fill=255)
    return im


def inset_rect(rect, inset):
    return (rect[0] + inset, rect[1] + inset, rect[2] - inset, rect[3] - inset)


def rr_points(rect, radius, n_arc=36):
    """Return polyline points of a rounded rectangle (512 coords, image y-down)."""
    x0, y0, x1, y1 = rect
    r = max(0.0, radius)
    pts = []
    # top-left corner: center (x0+r, y0+r), angle 180 -> 270
    cx, cy = x0 + r, y0 + r
    for i in range(n_arc + 1):
        a = math.radians(180 + 90 * i / n_arc)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    # top edge to top-right
    pts.append((x1 - r, y0))
    cx, cy = x1 - r, y0 + r
    for i in range(n_arc + 1):
        a = math.radians(270 + 90 * i / n_arc)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    # right edge
    pts.append((x1, y1 - r))
    cx, cy = x1 - r, y1 - r
    for i in range(n_arc + 1):
        a = math.radians(0 + 90 * i / n_arc)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    # bottom edge
    pts.append((x0 + r, y1))
    cx, cy = x0 + r, y1 - r
    for i in range(n_arc + 1):
        a = math.radians(90 + 90 * i / n_arc)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    # left edge
    pts.append((x0, y0 + r))
    return pts


class PathSampler:
    def __init__(self, rect, radius, n_arc=36):
        self.pts = rr_points(rect, radius, n_arc)
        self.cum = [0.0]
        for i in range(1, len(self.pts)):
            dx = self.pts[i][0] - self.pts[i - 1][0]
            dy = self.pts[i][1] - self.pts[i - 1][1]
            self.cum.append(self.cum[-1] + math.hypot(dx, dy))
        self.length = self.cum[-1]

    def sample(self, t):
        """t in 0..1 -> (x, y, tx, ty)"""
        if t < 0 or t >= 1:
            t = t % 1.0
        target = t * self.length
        lo, hi = 0, len(self.cum) - 1
        while lo + 1 < hi:
            mid = (lo + hi) // 2
            if self.cum[mid] <= target:
                lo = mid
            else:
                hi = mid
        seg = self.cum[hi] - self.cum[lo]
        f = 0.0 if seg <= 1e-9 else (target - self.cum[lo]) / seg
        x0, y0 = self.pts[lo]
        x1, y1 = self.pts[hi]
        x = x0 + (x1 - x0) * f
        y = y0 + (y1 - y0) * f
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy) or 1.0
        return x, y, dx / ln, dy / ln


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def field(size, sigma, seed):
    rng = np.random.default_rng(seed)
    a = rng.random((size, size)).astype(np.float32)
    a = gaussian_filter(a, sigma=sigma, mode="wrap")
    a -= a.min()
    mx = a.max() or 1.0
    return a / mx


def upscale(arr, size):
    im = Image.fromarray((np.clip(arr, 0, 1) * 255).astype(np.uint8), "L")
    return np.asarray(im.resize((size, size), Image.BILINEAR), dtype=np.float32) / 255.0


def soft_light_layer(size, draw_fn, blur=6):
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    if blur:
        layer = layer.filter(ImageFilter.GaussianBlur(blur))
    return layer


# ---------------------------------------------------------------------------
# Base canvas
# ---------------------------------------------------------------------------
def make_base(name="base_linen_canvas", artwork=False):
    rng = np.random.default_rng(20261221 if not artwork else 20261222)
    y = np.linspace(0, 1, W, dtype=np.float32)[:, None]
    x = np.linspace(0, 1, W, dtype=np.float32)[None, :]

    # warm rice white -> light ochre gradient, lighter toward upper center
    if artwork:
        top = np.array([242, 230, 206], dtype=np.float32)
        bot = np.array([214, 181, 132], dtype=np.float32)
    else:
        top = np.array([247, 238, 220], dtype=np.float32)
        bot = np.array([228, 201, 158], dtype=np.float32)
    grad = top[None, None, :] * (1 - y[..., None]) + bot[None, None, :] * y[..., None]
    grad = np.broadcast_to(grad, (W, W, 3)).copy()

    # large soft tonal clouds (low contrast)
    clouds = upscale(field(64, 3.2, 11), W)
    clouds2 = upscale(field(64, 2.2, 12), W)
    tone = (clouds - 0.5) * 15.0 + (clouds2 - 0.5) * 7.0
    grad += tone[..., None]
    # warm/cool tint drift
    grad[..., 0] += (clouds - 0.5) * 7.0
    grad[..., 2] -= (clouds2 - 0.5) * 9.0

    # fine linen weave: irregular threads + slubs
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    pitch = 8.0  # 2 px at 512
    row_phase = np.random.default_rng(21).normal(0, 0.35, (W, 1)).astype(np.float32)
    col_phase = np.random.default_rng(22).normal(0, 0.35, (1, W)).astype(np.float32)
    h_thread = np.sin(2 * math.pi * (xx / pitch + row_phase * 0.04))
    v_thread = np.sin(2 * math.pi * (yy / pitch + col_phase * 0.04))
    # thread irregularity (every few threads thicker)
    h_slub = upscale(field(128, 0.7, 23), W) - 0.5
    v_slub = upscale(field(128, 0.7, 24), W) - 0.5
    weave = 0.55 * h_thread + 0.45 * v_thread + 1.1 * h_slub + 0.9 * v_slub
    weave_amp = 11.5 if artwork else 8.5
    grad += (weave * weave_amp)[..., None]

    # tiny grain
    grain = rng.normal(0, 2.8, (W, W)).astype(np.float32)
    grad += grain[..., None]

    # subtle oil paint traces: broad translucent sweeps near edges/corners
    trace = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    td = ImageDraw.Draw(trace)
    tr = random.Random(777)
    trace_colors = [
        (196, 163, 108, 56),   # pale ochre
        (168, 143, 104, 46),   # warm shadow
        (120, 148, 176, 38),   # pale blue-grey
        (226, 195, 118, 42),   # pale chrome yellow
        (186, 106, 72, 32),    # muted terracotta
        (93, 105, 131, 30),    # dusty ultramarine
    ]
    for i in range(46 if artwork else 34):
        side = tr.choice(["top", "left", "right", "bottom", "corner"])
        if side == "top":
            cx, cy = tr.uniform(130, 380), tr.uniform(52, 104)
        elif side == "left":
            cx, cy = tr.uniform(114, 146), tr.uniform(80, 440)
        elif side == "right":
            cx, cy = tr.uniform(366, 398), tr.uniform(80, 440)
        elif side == "bottom":
            cx, cy = tr.uniform(130, 380), tr.uniform(412, 458)
        else:
            cx, cy = tr.choice([(128, 74), (384, 74), (128, 440), (384, 440)])
            cx += tr.uniform(-12, 12)
            cy += tr.uniform(-12, 12)
        ang = tr.uniform(0, math.pi)
        ln = tr.uniform(34, 98)
        wd = tr.uniform(9, 24)
        col = trace_colors[tr.randrange(len(trace_colors))]
        x0, y0 = sc(cx - math.cos(ang) * ln / 2), sc(cy - math.sin(ang) * ln / 2)
        x1, y1 = sc(cx + math.cos(ang) * ln / 2), sc(cy + math.sin(ang) * ln / 2)
        td.line((x0, y0, x1, y1), fill=col, width=sc(wd))
    trace = trace.filter(ImageFilter.GaussianBlur(sc(4.5)))
    trace_a = np.asarray(trace, dtype=np.float32) / 255.0
    grad = grad * (1 - trace_a[..., 3:4] * 0.9) + trace_a[..., :3] * 255.0 * trace_a[..., 3:4] * 0.9

    # cleaner, flatter text zone: blend toward smooth warm parchment tone
    smooth = gaussian_filter(grad, sigma=(sc(9), sc(9), 0))
    safe = np.zeros((W, W), dtype=np.float32)
    for rect in (TITLE_SAFE, DESC_SAFE, TYPE_SAFE):
        rx0, ry0, rx1, ry1 = (sc(v) for v in rect)
        safe[ry0:ry1, rx0:rx1] = 1.0
    # feather the safe zone
    safe = gaussian_filter(safe, sigma=sc(5))
    # also clean the art-slot backing slightly
    clean_mix = 0.78 if artwork else 0.72
    grad = grad * (1 - safe[..., None] * clean_mix) + smooth * (safe[..., None] * clean_mix)

    # a few quiet pigment touches around the outer corners/header only
    rgb = Image.fromarray(np.clip(grad, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    touches = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    fd = ImageDraw.Draw(touches)
    fr = random.Random(9931)
    touch_cols = [(182, 70, 48, 74), (224, 176, 74, 70), (70, 100, 152, 62),
                  (196, 168, 116, 52), (140, 78, 48, 52)]
    # zone: (cx, cy, spread_x, spread_y) — header corners, bottom corners, side strips
    zones = [
        (154, 69, 18, 10), (356, 69, 18, 10),
        (124, 432, 10, 18), (388, 432, 10, 18),
        (256, 54, 92, 6), (256, 455, 92, 5),
    ]
    for _ in range(26):
        z = fr.choice(zones)
        cx = z[0] + fr.uniform(-z[2], z[2])
        cy = z[1] + fr.uniform(-z[3], z[3])
        ang = fr.uniform(0, math.pi)
        ln = fr.uniform(5, 12)
        wd = fr.uniform(1.4, 2.8)
        col = touch_cols[fr.randrange(len(touch_cols))]
        fd.line((sc(cx - math.cos(ang) * ln), sc(cy - math.sin(ang) * ln),
                 sc(cx + math.cos(ang) * ln), sc(cy + math.sin(ang) * ln)),
                fill=col, width=max(2, sc(wd)))
    touches = touches.filter(ImageFilter.GaussianBlur(sc(1.8)))
    rgb.alpha_composite(touches)

    # art slot backing: soft inset shadow / dark matte edge
    slot = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    sd = ImageDraw.Draw(slot)
    ax0, ay0, ax1, ay1 = (sc(v) for v in ART)
    # darken the slot back slightly (seen only if art has transparent edge)
    sd.rectangle((ax0, ay0, ax1 - 1, ay1 - 1), fill=(52, 38, 28, 105))
    # inner shadow: blurred border
    inner_sh = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    isd = ImageDraw.Draw(inner_sh)
    isd.rectangle((ax0, ay0, ax1 - 1, ay1 - 1), outline=(28, 20, 16, 210), width=sc(3))
    inner_sh = inner_sh.filter(ImageFilter.GaussianBlur(sc(3)))
    sd.bitmap((0, 0), inner_sh.split()[3], fill=(24, 17, 13, 255))
    rgb.alpha_composite(slot)

    # outer edge vignette, then clip with body silhouette
    arr = np.asarray(rgb.convert("RGB"), dtype=np.float32)
    mask_body = rounded_rect_mask(BODY, BODY_R)
    edge = np.asarray(mask_body.filter(ImageFilter.GaussianBlur(sc(4))), dtype=np.float32) / 255.0
    # darken near inner edge of the body by 4%
    arr *= (0.955 + 0.045 * edge)[..., None]
    rgb = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    # apply anti-aliased body alpha (mask is rendered at 4x and downsampled)
    rgba = np.asarray(rgb, dtype=np.uint8).copy()
    m = np.asarray(mask_body, dtype=np.float32) / 255.0
    rgba[..., 3] = (np.asarray(rgb)[..., 3].astype(np.float32) * m).astype(np.uint8)
    out = Image.fromarray(rgba, "RGBA")
    save_512_1024(out, name)


def save_512_1024(im, name):
    im1024 = im.resize((1024, 1024), Image.LANCZOS)
    im512 = im.resize((512, 512), Image.LANCZOS)
    im1024.save(os.path.join(OUT, f"{name}_1024.png"))
    im512.save(os.path.join(OUT, f"{name}_512.png"))
    return im512, im1024


# ---------------------------------------------------------------------------
# Painterly frame
# ---------------------------------------------------------------------------
PALETTES = {
    "red": {
        "contour": ["#1A2038", "#221C2A", "#2A1A14", "#16243F"],
        "contour_hi": "#D99A45",
        "band_base": [(110, 39, 31), (88, 30, 25), (124, 49, 35)],
        "strokes": [
            ("#C9342B", 24), ("#A92720", 22), ("#7C201C", 15),
            ("#E6A039", 10), ("#F0BE5A", 4), ("#D65A2C", 9),
            ("#4B2118", 11), ("#8C2E24", 13),
        ],
        "shadow": "#2B120F",
        "calm": (72, 31, 25),
        "highlight": "#F6C66F",
        "inner_line": ["#3A2318", "#2A2636", "#4A2C1D"],
    },
    "yellow": {
        "contour": ["#2A2116", "#1E2338", "#332012", "#1B2A3A"],
        "contour_hi": "#F2D37B",
        "band_base": [(163, 118, 28), (132, 91, 24), (175, 131, 36)],
        "strokes": [
            ("#E7B32E", 22), ("#D79A21", 20), ("#B97D1B", 12),
            ("#F2D05C", 14), ("#F6DC7A", 8), ("#9A6A1F", 10),
            ("#4A3118", 10), ("#C58A26", 12),
        ],
        "shadow": "#2F210E",
        "calm": (80, 56, 22),
        "highlight": "#FFF0B0",
        "inner_line": ["#3B2A18", "#2B2A36", "#59401F"],
    },
    "blue": {
        "contour": ["#111C3C", "#172138", "#1B1A2C", "#0F2440"],
        "contour_hi": "#E9C75A",
        "band_base": [(26, 44, 94), (20, 37, 80), (30, 58, 104)],
        "strokes": [
            ("#27479B", 22), ("#1C3278", 20), ("#14245C", 14),
            ("#2B7A78", 15), ("#3A8E7A", 8), ("#E8C85A", 9),
            ("#172038", 10), ("#345BA8", 12),
        ],
        "shadow": "#0B1228",
        "calm": (20, 29, 62),
        "highlight": "#F2DC8A",
        "inner_line": ["#141D38", "#1E2B46", "#2A3B5A"],
    },
    "neutral": {
        "contour": ["#1F1C1A", "#211D28", "#2A2018", "#18202A"],
        "contour_hi": "#B8A27A",
        "band_base": [(66, 61, 56), (50, 46, 44), (74, 68, 60)],
        "strokes": [
            ("#6B6258", 20), ("#4C4740", 18), ("#877B69", 14),
            ("#3B3A42", 12), ("#A38F6C", 10), ("#5F6D7A", 8),
            ("#2C2826", 12), ("#B7A37C", 6),
        ],
        "shadow": "#161412",
        "calm": (46, 41, 37),
        "highlight": "#D8C7A4",
        "inner_line": ["#2A2420", "#1C1B22", "#3B2F25"],
    },
    "artwork": {
        "contour": ["#1A1410", "#241810", "#151A2B", "#2B1A12"],
        "contour_hi": "#C9A24A",
        "band_base": [(52, 36, 27), (38, 27, 22), (63, 43, 29)],
        "strokes": [
            ("#8C3B22", 18), ("#6B2A1B", 16), ("#27479B", 14),
            ("#1C3278", 10), ("#D9A63A", 14), ("#F2D37B", 7),
            ("#2B7A78", 6), ("#2D1E15", 12), ("#A85A2C", 10),
        ],
        "shadow": "#140E0B",
        "calm": (42, 28, 21),
        "highlight": "#F6D88A",
        "inner_line": ["#D9B15A", "#2A1C14", "#F0D07A"],
        "inner_dark": "#20160F",
    },
}

WEIGHTS = None


def weighted_color(rng, entries):
    global WEIGHTS
    total = sum(w for _, w in entries)
    r = rng.random() * total
    acc = 0
    for col, w in entries:
        acc += w
        if r <= acc:
            return col
    return entries[-1][0]


def jitter_color(rgb, amt, rng):
    return tuple(max(0, min(255, int(c + rng.uniform(-amt, amt)))) for c in rgb)


def draw_dab(layer, cx, cy, length, width, angle, color, alpha=255, curve=0.0, rng=None):
    """Draw an impasto dab in 512 coords onto 2048 RGBA layer.
    curve is an added angular change along the dab (radians)."""
    n = 6
    px, py = cx, cy
    a = angle
    step = length / max(1, n - 1)
    # to draw curved, walk backwards/forwards from center
    pts = [(cx, cy)]
    x, y, ang = cx, cy, angle
    for _ in range(n // 2):
        ang += curve / n
        x += math.cos(ang) * step
        y += math.sin(ang) * step
        pts.append((x, y))
    x, y, ang = cx, cy, angle
    for _ in range(n // 2):
        ang -= curve / n
        x -= math.cos(ang) * step
        y -= math.sin(ang) * step
        pts.insert(0, (x, y))
    for i, (px, py) in enumerate(pts):
        f = 1.0 - abs((i / (len(pts) - 1)) - 0.5) * 1.25  # taper toward ends
        rad = max(0.8, width * (0.35 + 0.65 * f))
        layer.ellipse((sc(px - rad), sc(py - rad), sc(px + rad), sc(py + rad)),
                      fill=(color[0], color[1], color[2], alpha))


def make_frame(hue="red", seed=20261221, density=1.0, swirl=1.0,
               band_inset=17.0, line_inset=20.5, contour_width=4.6,
               line_width=2.0, double_line=False, ornament=False):
    pal = PALETTES[hue]
    rng = random.Random(seed)
    body_mask = rounded_rect_mask(BODY, BODY_R)
    inner_r = max(6.0, 11.0 - (band_inset - 17.0) * 0.45)
    inner_mask = rounded_rect_mask(inset_rect(BODY, band_inset), inner_r)
    band_mask = Image.fromarray(
        np.clip(np.asarray(body_mask, dtype=np.int16) - np.asarray(inner_mask, dtype=np.int16), 0, 255).astype(np.uint8),
        "L")

    # --- base color of the band (mottled) ---
    arr = np.zeros((W, W, 4), dtype=np.uint8)
    base_cols = pal["band_base"]
    n1 = upscale(field(64, 2.6, seed + 5), W)
    n2 = upscale(field(64, 1.2, seed + 6), W)
    for i in range(3):
        c0 = np.array(base_cols[0][i], dtype=np.float32)
        c1 = np.array(base_cols[1][i], dtype=np.float32)
        c2 = np.array(base_cols[2][i], dtype=np.float32)
        arr[..., i] = np.clip(c0 * (1 - n1) + c1 * n1 + (c2 - c0) * n2 * 0.5, 0, 255).astype(np.uint8)
    arr[..., 3] = 255
    band_base = Image.fromarray(arr, "RGBA")

    band_layer = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    band_layer.alpha_composite(band_base)

    # --- strokes along the perimeter band ---
    half = band_inset / 2.0
    mid_r = max(7.0, 14.0 - (band_inset - 17.0) * 0.45)
    mid_path = PathSampler(inset_rect(BODY, half), mid_r)
    strokes = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    sdraw = ImageDraw.Draw(strokes)
    edge_off = 22.0 + (band_inset - 17.0) * 0.5
    corner_thr = 26.0 + (band_inset - 17.0) * 0.5

    def add_brush_pass(count, length_range, width_range, alpha_range, highlight_prob=0.28):
        for i in range(count):
            t = rng.random()
            bx, by, tx, ty = mid_path.sample(t)
            nx, ny = -ty, tx
            lat = rng.gauss(0, half * 0.38)
            lat = max(-(half - 1.2), min(half - 1.2, lat))
            cx = bx + nx * lat
            cy = by + ny * lat
            base_angle = math.atan2(ty, tx)
            rhythm = math.sin(t * 2 * math.pi * 11 + seed) * 0.30
            curl = math.sin(t * 2 * math.pi * 5 + 0.7) * 0.22
            corner_boost = 0.0
            for ccx, ccy in ((BODY[0] + edge_off, BODY[1] + edge_off),
                             (BODY[2] - edge_off, BODY[1] + edge_off),
                             (BODY[0] + edge_off, BODY[3] - edge_off),
                             (BODY[2] - edge_off, BODY[3] - edge_off)):
                if abs(cx - ccx) < corner_thr and abs(cy - ccy) < corner_thr:
                    corner_boost = 0.55
            ang = base_angle + rhythm + curl + rng.uniform(-0.40, 0.40) + corner_boost * rng.uniform(-0.8, 0.8) * swirl
            ln = rng.uniform(*length_range) * (1.0 + (band_inset - 17.0) * 0.035)
            wd = rng.uniform(*width_range) * (1.0 + (band_inset - 17.0) * 0.035)
            cv = rng.uniform(-0.9, 0.9) * (0.45 + corner_boost) * swirl
            colhex = weighted_color(rng, pal["strokes"])
            col = jitter_color(hex_rgb(colhex), 10, rng)
            sh = hex_rgb(pal["shadow"])
            draw_dab(sdraw, cx + 1.1, cy + 1.4, ln, wd * 0.95, ang + 0.03,
                     jitter_color(sh, 6, rng), alpha=rng.randint(75, 125), curve=cv)
            draw_dab(sdraw, cx, cy, ln, wd, ang, col, alpha=rng.randint(*alpha_range), curve=cv)
            if rng.random() < highlight_prob:
                hi = jitter_color(hex_rgb(pal["highlight"]), 12, rng)
                draw_dab(sdraw, cx - 0.8, cy - 0.9, ln * 0.72, wd * 0.42, ang + rng.uniform(-0.08, 0.08),
                         hi, alpha=rng.randint(90, 170), curve=cv)

    add_brush_pass(int(430 * density), (13, 26), (4.4, 7.0), (185, 240), highlight_prob=0.20)
    add_brush_pass(int(270 * density), (7, 14), (2.3, 4.0), (190, 250), highlight_prob=0.32)

    sa = np.asarray(strokes, dtype=np.float32)
    bm = np.asarray(band_mask, dtype=np.float32) / 255.0
    sa[..., 3] *= bm
    strokes = Image.fromarray(np.clip(sa, 0, 255).astype(np.uint8), "RGBA")
    band_layer.alpha_composite(strokes)
    ba = np.asarray(band_layer, dtype=np.float32)
    ba[..., 3] *= bm
    band_layer = Image.fromarray(np.clip(ba, 0, 255).astype(np.uint8), "RGBA")

    # bottom-center calm plate for the card type label
    calm = np.zeros((W, W), dtype=np.float32)
    cx0, cy0, cx1, cy1 = sc(184), sc(max(430.0, BODY[3] - band_inset - 1.0)), sc(328), sc(467)
    calm[cy0:cy1, cx0:cx1] = 1.0
    calm = gaussian_filter(calm, sigma=sc(3.0))
    ba2 = np.asarray(band_layer, dtype=np.float32)
    calm_col = np.array(pal["calm"], dtype=np.float32)
    blend = (calm * 0.82)[..., None]
    ba2[..., :3] = ba2[..., :3] * (1 - blend) + calm_col[None, None, :] * blend
    band_layer = Image.fromarray(np.clip(ba2, 0, 255).astype(np.uint8), "RGBA")

    # paint ridge texture
    bl_rgba = np.asarray(band_layer, dtype=np.float32)
    band_alpha = bl_rgba[..., 3:4].copy()
    bl = bl_rgba[..., :3].copy()
    ridge = upscale(field(256, 1.6, seed + 31), W) - 0.5
    bl *= (1.0 + ridge[..., None] * 0.13)
    band_layer = Image.fromarray(np.clip(np.concatenate([bl, band_alpha], axis=2), 0, 255).astype(np.uint8), "RGBA")

    # --- outer contour ---
    contour = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    cd = ImageDraw.Draw(contour)
    c_center = contour_width / 2.0 + 0.3
    cpath = PathSampler(inset_rect(BODY, c_center), 14)
    base_line = []
    for i in range(1280):
        t = i / 1280
        x, y, tx, ty = cpath.sample(t)
        wob = math.sin(t * 2 * math.pi * 23) * 0.32 + 0.12 * math.sin(t * 2 * math.pi * 57 + 0.7)
        nx, ny = -ty, tx
        base_line.append((sc(x + nx * wob), sc(y + ny * wob)))
    base_line.append(base_line[0])
    cd.line(base_line, fill=hex_rgb(pal["contour"][0]) + (255,), width=sc(contour_width), joint="curve")
    n_pts = 460
    c_scale = contour_width / 4.6
    for i in range(n_pts):
        t = i / n_pts
        x, y, tx, ty = cpath.sample(t)
        nx, ny = -ty, tx
        wob = math.sin(t * 2 * math.pi * 23) * 0.32
        rad = (2.15 + 0.38 * math.sin(t * 2 * math.pi * 17 + 1.1) + rng.uniform(-0.14, 0.14)) * c_scale
        col = jitter_color(hex_rgb(rng.choice(pal["contour"])), 8, rng)
        cd.ellipse((sc(x + nx * wob - rad), sc(y + ny * wob - rad),
                    sc(x + nx * wob + rad), sc(y + ny * wob + rad)),
                   fill=(col[0], col[1], col[2], rng.randint(150, 235)))
    cpath2 = PathSampler(inset_rect(BODY, c_center + 2.7), 13)
    for i in range(280):
        t = i / 280
        x, y, tx, ty = cpath2.sample(t)
        if rng.random() < 0.62:
            col = jitter_color(hex_rgb(pal["contour_hi"]), 14, rng)
            rad = rng.uniform(0.45, 0.85) * (0.85 + 0.15 * c_scale)
            cd.ellipse((sc(x - rad), sc(y - rad), sc(x + rad), sc(y + rad)),
                       fill=(col[0], col[1], col[2], rng.randint(60, 120)))

    ca = np.asarray(contour, dtype=np.float32)
    body_a = np.asarray(body_mask, dtype=np.float32) / 255.0
    ca[..., 3] *= body_a
    contour = Image.fromarray(np.clip(ca, 0, 255).astype(np.uint8), "RGBA")

    # --- thin inner protection line ---
    inner = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    i_r = max(6.0, 11.0 - (line_inset - 20.5) * 0.5)
    ipath = PathSampler(inset_rect(BODY, line_inset), i_r)
    inner_pts = []
    for i in range(1400):
        t = i / 1400
        x, y, tx, ty = ipath.sample(t)
        nx, ny = -ty, tx
        wob = math.sin(t * 2 * math.pi * 13 + 0.4) * 0.26 + 0.07 * math.sin(t * 2 * math.pi * 37)
        inner_pts.append((sc(x + nx * wob), sc(y + ny * wob)))
    inner_pts.append(inner_pts[0])
    idraw = ImageDraw.Draw(inner)
    seg = []
    segs = []
    for px, py in inner_pts:
        x512, y512 = px / SS, py / SS
        if y512 > 428 and 184 < x512 < 328:
            if len(seg) > 1:
                segs.append(seg)
            seg = []
        else:
            seg.append((px, py))
    if len(seg) > 1:
        segs.append(seg)
    inner_col = hex_rgb(pal["inner_line"][0])
    if double_line:
        dark_col = hex_rgb(pal.get("inner_dark", "#20160F"))
        for sg in segs:
            idraw.line(sg, fill=dark_col + (235,), width=sc(line_width * 1.9), joint="curve")
        for sg in segs:
            idraw.line(sg, fill=inner_col + (245,), width=sc(line_width), joint="curve")
    else:
        for sg in segs:
            idraw.line(sg, fill=inner_col + (185,), width=sc(line_width), joint="curve")
    ia = np.asarray(inner, dtype=np.float32)
    n_ia = np.asarray(Image.fromarray((upscale(field(256, 2.0, seed + 71), W) * 255).astype(np.uint8), "L")
                      .resize((W, W), Image.BILINEAR), dtype=np.float32) / 255.0
    ia[..., 3] *= (0.82 + 0.25 * n_ia)
    inner = Image.fromarray(np.clip(ia, 0, 255).astype(np.uint8), "RGBA")

    frame = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    frame.alpha_composite(band_layer)

    # optional gilded corner scrolls for artwork mounts
    if ornament:
        orn = Image.new("RGBA", (W, W), (0, 0, 0, 0))
        od = ImageDraw.Draw(orn)
        gold_cols = [(214, 168, 78), (242, 208, 122), (176, 118, 48), (48, 72, 132), (58, 43, 30)]
        for ccx, ccy in ((BODY[0] + band_inset * 0.55, BODY[1] + band_inset * 0.55),
                         (BODY[2] - band_inset * 0.55, BODY[1] + band_inset * 0.55),
                         (BODY[0] + band_inset * 0.55, BODY[3] - band_inset * 0.55),
                         (BODY[2] - band_inset * 0.55, BODY[3] - band_inset * 0.55)):
            for k in range(30):
                rr = rng.uniform(0.0, band_inset * 0.62)
                aa = rng.uniform(0, math.tau)
                px = ccx + math.cos(aa) * rr
                py = ccy + math.sin(aa) * rr
                ang = aa + math.pi / 2 + rng.uniform(-0.45, 0.45)
                col = jitter_color(gold_cols[rng.randrange(len(gold_cols))], 12, rng)
                ln = rng.uniform(5, 12)
                wd = rng.uniform(2.0, 3.8)
                draw_dab(od, px + 0.7, py + 0.8, ln, wd, ang, (20, 13, 10), alpha=90, curve=0.5)
                draw_dab(od, px, py, ln, wd, ang, col, alpha=rng.randint(180, 240), curve=0.5)
                if rng.random() < 0.5:
                    draw_dab(od, px - 0.4, py - 0.5, ln * 0.6, wd * 0.4, ang, (255, 232, 158),
                             alpha=rng.randint(100, 180), curve=0.5)
        oa = np.asarray(orn, dtype=np.float32)
        oa[..., 3] *= bm
        orn = Image.fromarray(np.clip(oa, 0, 255).astype(np.uint8), "RGBA")
        frame.alpha_composite(orn)

    frame.alpha_composite(contour)
    frame.alpha_composite(inner)

    fa = np.asarray(frame, dtype=np.float32)
    fa[..., 3] *= body_a
    frame = Image.fromarray(np.clip(fa, 0, 255).astype(np.uint8), "RGBA")
    return frame


def make_deco(hue, rarity, seed=987654):
    """Rarity decoration overlay: clipped to the frame band and corners."""
    if rarity == "common":
        count_a, count_b = 60, 25
        lr, wr = (7, 15), (2.4, 4.2)
        hi_p = 0.25
        gold_p = 0.0
    elif rarity == "uncommon":
        count_a, count_b = 190, 120
        lr, wr = (8, 18), (2.8, 5.2)
        hi_p = 0.38
        gold_p = 0.0
    else:
        count_a, count_b = 300, 200
        lr, wr = (9, 22), (3.2, 6.0)
        hi_p = 0.46
        gold_p = 0.16
    pal = PALETTES[hue]
    rng = random.Random(seed)
    body_mask = rounded_rect_mask(BODY, BODY_R)
    inner_mask = rounded_rect_mask(inset_rect(BODY, INNER_INSET), 11)
    band_mask = np.asarray(body_mask, dtype=np.float32) - np.asarray(inner_mask, dtype=np.float32)
    band_mask = np.clip(band_mask, 0, 255) / 255.0

    layer = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    path = PathSampler(inset_rect(BODY, 8.5), 14)

    def add(count, lr_, wr_):
        for _ in range(count):
            t = rng.random()
            bx, by, tx, ty = path.sample(t)
            nx, ny = -ty, tx
            lat = max(-7.0, min(7.0, rng.gauss(0, 3.0)))
            cx, cy = bx + nx * lat, by + ny * lat
            # bias extra density at corners
            near_corner = any(abs(cx - ccx) < 28 and abs(cy - ccy) < 28 for ccx, ccy in
                              ((BODY[0] + 22, BODY[1] + 22), (BODY[2] - 22, BODY[1] + 22),
                               (BODY[0] + 22, BODY[3] - 22), (BODY[2] - 22, BODY[3] - 22)))
            if not near_corner and rng.random() < 0.42:
                continue
            ang = math.atan2(ty, tx) + rng.uniform(-0.55, 0.55) + (rng.uniform(-0.7, 0.7) if near_corner else 0)
            ln = rng.uniform(*lr_)
            wd = rng.uniform(*wr_)
            if gold_p and rng.random() < gold_p:
                col = jitter_color((232, 190, 84), 16, rng)
            else:
                col = jitter_color(hex_rgb(weighted_color(rng, pal["strokes"])), 12, rng)
            cv = rng.uniform(-0.8, 0.8) if near_corner else rng.uniform(-0.25, 0.25)
            # shadow + body + ridge
            draw_dab(d, cx + 0.9, cy + 1.1, ln, wd, ang, hex_rgb(pal["shadow"]),
                     alpha=rng.randint(55, 100), curve=cv)
            draw_dab(d, cx, cy, ln, wd, ang, col, alpha=rng.randint(175, 235), curve=cv)
            if rng.random() < hi_p:
                hi = jitter_color(hex_rgb(pal["highlight"]) if not (gold_p and rng.random() < 0.5)
                                  else (255, 236, 170), 12, rng)
                draw_dab(d, cx - 0.6, cy - 0.7, ln * 0.65, wd * 0.38, ang, hi,
                         alpha=rng.randint(110, 190), curve=cv)

    add(count_a, lr, wr)
    add(count_b, (4, 10), (1.8, 3.4))
    # small gold/light flecks for rare
    if rarity == "rare":
        for _ in range(55):
            t = rng.random()
            bx, by, tx, ty = path.sample(t)
            nx, ny = -ty, tx
            lat = max(-7, min(7, rng.gauss(0, 3)))
            cx, cy = bx + nx * lat, by + ny * lat
            rad = rng.uniform(0.7, 1.8)
            col = jitter_color((242, 205, 104), 16, rng)
            d.ellipse((sc(cx - rad), sc(cy - rad), sc(cx + rad), sc(cy + rad)),
                      fill=(col[0], col[1], col[2], rng.randint(150, 235)))

    la = np.asarray(layer, dtype=np.float32)
    la[..., 3] *= band_mask
    return Image.fromarray(np.clip(la, 0, 255).astype(np.uint8), "RGBA")


# ---------------------------------------------------------------------------
# Art slot layer & previews
# ---------------------------------------------------------------------------
def make_art():
    src = Image.open(SOURCE_ART).convert("RGB")
    w, h = src.size
    target_ratio = 250.0 / 190.0
    cur_ratio = w / h
    if cur_ratio > target_ratio:
        nw = int(round(h * target_ratio))
        left = (w - nw) // 2
        src = src.crop((left, 0, left + nw, h))
    else:
        nh = int(round(w / target_ratio))
        top = (h - nh) // 2
        src = src.crop((0, top, w, top + nh))
    art500 = src.resize((500, 380), Image.LANCZOS)
    art250 = src.resize((250, 190), Image.LANCZOS)
    art500.save(os.path.join(OUT, "art_roughstroke_500x380.png"))
    art250.save(os.path.join(OUT, "art_roughstroke_250x190.png"))
    # 实装：把《粗笔打击》的正式卡图同步到四个号数变体
    for n in (2, 3, 4, 6):
        art250.save(os.path.join(RES_IMG, "cards", f"RoughStroke{n}.png"))
    # positioned layer in 512 canvas
    layer = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    layer.paste(art250.convert("RGBA"), (ART[0], ART[1]))
    layer.save(os.path.join(OUT, "layer_art_roughstroke_512.png"))
    layer2 = layer.resize((1024, 1024), Image.LANCZOS)
    layer2.save(os.path.join(OUT, "layer_art_roughstroke_1024.png"))
    return art250, art500, layer


def compose(base, art_layer, frame, deco=None, size=512):
    im = base.copy().convert("RGBA")
    im.alpha_composite(art_layer)
    im.alpha_composite(frame)
    if deco is not None:
        im.alpha_composite(deco)
    return im


def make_previews(base512, frame512, deco512, art_layer512):
    comp512 = compose(base512, art_layer512, frame512, deco512)
    comp512.save(os.path.join(OUT, "composite_roughstroke_textless_512.png"))

    # large preview on a dark gallery backdrop
    base1024 = Image.open(os.path.join(OUT, "base_linen_canvas_1024.png")).convert("RGBA")
    frame1024 = Image.open(os.path.join(OUT, "frame_red_1024.png")).convert("RGBA")
    deco1024 = Image.open(os.path.join(OUT, "deco_common_red_1024.png")).convert("RGBA")
    art1024 = Image.open(os.path.join(OUT, "layer_art_roughstroke_1024.png")).convert("RGBA")
    comp1024 = compose(base1024, art1024, frame1024, deco1024)
    comp1024.save(os.path.join(OUT, "composite_roughstroke_textless_1024.png"))
    bg = Image.new("RGBA", (1180, 1180), (22, 23, 30, 255))
    # soft vignette
    vig = Image.new("L", (1180, 1180), 0)
    vd = ImageDraw.Draw(vig)
    vd.ellipse((-160, -160, 1340, 1340), fill=255)
    vig = vig.filter(ImageFilter.GaussianBlur(160))
    bg = Image.composite(Image.new("RGBA", (1180, 1180), (37, 38, 48, 255)), bg, vig)
    # shadow behind card
    shadow = Image.new("RGBA", (1180, 1180), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle((98, 110, 1082, 1094), radius=52, fill=(0, 0, 0, 150))
    shadow = shadow.filter(ImageFilter.GaussianBlur(34))
    bg.alpha_composite(shadow)
    bg.alpha_composite(comp1024, (78, 78))
    bg.convert("RGB").save(os.path.join(PREV, "preview_roughstroke_textless_1024.png"))

    # 2x2 layer sheet
    try:
        font_b = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 26)
        font_s = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 19)
    except Exception:
        font_b = ImageFont.load_default()
        font_s = ImageFont.load_default()
    panel = 512
    pad = 26
    sheet_w = pad * 3 + panel * 2
    sheet_h = 100 + pad * 3 + (panel + 58) * 2
    sheet = Image.new("RGB", (sheet_w, sheet_h), (22, 23, 30))
    sd = ImageDraw.Draw(sheet)
    sd.text((pad, 26), "《粗笔打击》普通卡 · 无字分层素材 (512×512)", font=font_b, fill=(242, 234, 216))
    sd.text((pad, 64), "底图 / 卡图区域 / 红色边框 / 四层合成（未叠加真实费用、号数、牌名、描述）",
            font=font_s, fill=(166, 168, 184))

    panels = [
        ("1  通用无字底图  base_linen_canvas_512", base512, (48, 51, 64)),
        ("2  卡图区域  art_roughstroke_250×190", art_layer512, (48, 51, 64)),
        ("3  红色边框  frame_red_512 + deco_common", compose(Image.new("RGBA", (512, 512), (0, 0, 0, 0)),
                                                         Image.new("RGBA", (512, 512), (0, 0, 0, 0)),
                                                         frame512, deco512), (48, 51, 64)),
        ("4  合成预览（无字，无费用/号数/牌名/描述）", comp512, (48, 51, 64)),
    ]
    for idx, (label, im, tile_bg) in enumerate(panels):
        col = idx % 2
        row = idx // 2
        x = pad + col * (panel + pad)
        y = 100 + row * (panel + 58 + pad)
        tile = Image.new("RGBA", (panel, panel), tile_bg + (255,))
        # faint checker/gallery gradient
        tdraw = ImageDraw.Draw(tile)
        tdraw.rectangle((0, 0, panel, panel), fill=tile_bg + (255,))
        tile.alpha_composite(im, (0, 0))
        sheet.paste(tile.convert("RGB"), (x, y))
        sd.text((x, y + panel + 10), label, font=font_s, fill=(228, 218, 196))
    sheet.save(os.path.join(PREV, "preview_roughstroke_layers.png"))

    # layout guide overlay
    guide = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    guide.alpha_composite(comp512)
    gd = ImageDraw.Draw(guide)
    def rect_outline(rect, color, width=2):
        gd.rectangle((rect[0], rect[1], rect[2] - 1, rect[3] - 1), outline=color, width=width)
    rect_outline(BODY, (90, 210, 255, 230), 2)
    rect_outline(ART, (255, 180, 70, 240), 2)
    rect_outline(TITLE_SAFE, (255, 90, 120, 230), 2)
    rect_outline(DESC_SAFE, (255, 90, 120, 230), 2)
    rect_outline(TYPE_SAFE, (190, 130, 255, 230), 2)
    # cost orb circle
    ccx, ccy = COST_CENTER
    gd.ellipse((ccx - COST_RADIUS, ccy - COST_RADIUS, ccx + COST_RADIUS, ccy + COST_RADIUS),
               outline=(120, 255, 180, 230), width=2)
    # number medallion
    ncx, ncy = NUMBER_CENTER
    nrx, nry = NUMBER_SIZE[0] / 2, NUMBER_SIZE[1] / 2
    gd.ellipse((ncx - nrx, ncy - nry, ncx + nrx, ncy + nry), outline=(120, 255, 180, 230), width=2)
    # inner line
    pts = [(int(round(x)), int(round(y))) for x, y, _, _ in
           [(p[0], p[1], 0, 0) for p in rr_points(inset_rect(BODY, INNER_LINE_INSET), 11)]]
    gd.line(pts + [pts[0]], fill=(255, 255, 255, 110), width=1)

    # guide sheet with legend
    gw, gh = 1160, 660
    gsheet = Image.new("RGB", (gw, gh), (22, 23, 30))
    gsheet.paste(guide.convert("RGB"), (30, 64))
    gd2 = ImageDraw.Draw(gsheet)
    gd2.text((30, 20), "512×512 纹理坐标 / 叠加安全区示意", font=font_b, fill=(242, 234, 216))
    legend = [
        ((90, 210, 255), "卡牌轮廓 body: (106,46)-(406,466), 300×420"),
        ((255, 180, 70), "卡图区 art: (131,89)-(381,279), 250×190"),
        ((120, 255, 180), "费用球 (128,67) r=34"),
        ((120, 255, 180), "号数铭牌 (380,67) 38×34"),
        ((255, 90, 120), "牌名安全区 (122,284)-(390,320)"),
        ((255, 90, 120), "描述安全区 (120,326)-(392,440)"),
        ((190, 130, 255), "类型文字区 (196,438)-(316,462)"),
        ((255, 255, 255), "内保护线: 内缩 20.5px"),
    ]
    ly = 96
    for col, text in legend:
        gd2.rectangle((560, ly + 4, 584, ly + 24), outline=col, width=2)
        gd2.text((596, ly), text, font=font_s, fill=(228, 218, 196))
        ly += 54
    gd2.text((560, ly + 20), "资产坐标系：图像左上为原点；", font=font_s, fill=(166, 168, 184))
    gd2.text((560, ly + 50), "512 / 1024 纹理均与游戏 CustomCard", font=font_s, fill=(166, 168, 184))
    gd2.text((560, ly + 80), "背景绘制中心 (256,256) 对齐。", font=font_s, fill=(166, 168, 184))
    gsheet.save(os.path.join(PREV, "layout_guides_512.png"))


def compose_backgrounds(frames, decos):
    """Flatten base + hue frame + rarity deco into runtime card backgrounds."""
    os.makedirs(BG_OUT, exist_ok=True)
    os.makedirs(RES_BG, exist_ok=True)

    def _compose(key, base_name, frame_name, deco_name=None):
        for suffix in ("1024", "512"):
            base = Image.open(os.path.join(OUT, f"{base_name}_{suffix}.png")).convert("RGBA")
            frame = Image.open(os.path.join(OUT, f"{frame_name}_{suffix}.png")).convert("RGBA")
            base.alpha_composite(frame)
            if deco_name:
                deco = Image.open(os.path.join(OUT, f"{deco_name}_{suffix}.png")).convert("RGBA")
                base.alpha_composite(deco)
            base.save(os.path.join(BG_OUT, f"{key}_{suffix}.png"))
            base.save(os.path.join(RES_BG, f"{key}_{suffix}.png"))

    for hue in ("red", "yellow", "blue"):
        for rarity in ("common", "uncommon", "rare"):
            _compose(f"{hue}_{rarity}", "base_linen_canvas", f"frame_{hue}", f"deco_{rarity}_{hue}")
    _compose("neutral_common", "base_linen_canvas", "frame_neutral", "deco_common_neutral")
    _compose("artwork", "base_artwork", "frame_artwork")

    # 1x1 transparent utility texture for suppressing stock frame/banner overlays
    trans = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    trans.save(os.path.join(RES_CARDUI, "transparent.png"))


def make_matrix_preview():
    rows = [
        ("red", "红 Red"),
        ("yellow", "黄 Yellow"),
        ("blue", "蓝 Blue"),
        ("neutral", "中性 Neutral（无色衍生）"),
        ("artwork", "著作牌 Artwork（装裱框）"),
    ]
    cols = [("common", "Common 普通"), ("uncommon", "Uncommon 罕见"), ("rare", "Rare 稀有")]
    tile_w, tile_h, pad = 288, 334, 22
    left_w, head_h = 246, 124
    width = left_w + 3 * tile_w + pad * 4
    height = head_h + 5 * tile_h + pad * 6
    sheet = Image.new("RGB", (width, height), (20, 21, 28))
    d = ImageDraw.Draw(sheet)
    try:
        font_b = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 28)
        font_m = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 21)
        font_s = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 18)
    except Exception:
        font_b = font_m = font_s = ImageFont.load_default()
    d.text((pad, 24), "文森特普通牌底图 × 色相 × 稀有度（无卡图 / 无文字）", font=font_b, fill=(242, 234, 216))
    for c, (_, title) in enumerate(cols):
        cx = left_w + pad + c * (tile_w + pad) + tile_w // 2
        d.text((cx - d.textlength(title, font=font_m) / 2, head_h - 40), title, font=font_m, fill=(228, 218, 196))
    for r, (hue, label) in enumerate(rows):
        y = head_h + pad + r * (tile_h + pad)
        # keep row labels inside the left gutter
        for li, line in enumerate(label.split("（")):
            if li > 0:
                line = "（" + line
            d.text((pad, y + tile_h // 2 - 24 + li * 26), line, font=font_s, fill=(228, 218, 196))
        for c, (rarity, _) in enumerate(cols):
            x = left_w + pad + c * (tile_w + pad)
            d.rounded_rectangle((x, y, x + tile_w, y + tile_h - 8), radius=14, fill=(44, 47, 60))
            if hue == "neutral":
                key = "neutral_common" if rarity == "common" else None
            elif hue == "artwork":
                key = "artwork" if rarity == "common" else None
            else:
                key = f"{hue}_{rarity}"
            if key:
                bgp = os.path.join(BG_OUT, f"{key}_512.png")
                im = Image.open(bgp).convert("RGBA").resize((244, 244), Image.LANCZOS)
                sheet.paste(im, (x + (tile_w - 244) // 2, y + 14), im)
            else:
                txt = "—"
                d.text((x + tile_w / 2 - 8, y + tile_h / 2 - 28), txt, font=font_m, fill=(110, 112, 128))
    os.makedirs(PREV, exist_ok=True)
    sheet.save(os.path.join(PREV, "preview_hue_rarity_grid.png"))


def make_artwork_preview():
    """Preview strip: artwork base + artwork mount + neutral frame."""
    base = Image.open(os.path.join(BG_OUT, "artwork_512.png")).convert("RGBA")
    neutral = Image.open(os.path.join(BG_OUT, "neutral_common_512.png")).convert("RGBA")
    red = Image.open(os.path.join(BG_OUT, "red_common_512.png")).convert("RGBA")
    width, height = 3 * 512 + 4 * 28, 620
    sheet = Image.new("RGB", (width, height), (20, 21, 28))
    d = ImageDraw.Draw(sheet)
    try:
        font_b = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 26)
        font_s = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 18)
    except Exception:
        font_b = font_s = ImageFont.load_default()
    d.text((28, 20), "著作牌装裱框 / 无色衍生牌中性框 / 普通红框 对照", font=font_b, fill=(242, 234, 216))
    for i, (label, im) in enumerate((("著作牌：base_artwork + frame_artwork", base),
                                     ("无色衍生：中性框", neutral),
                                     ("普通牌：红 Common", red))):
        x = 28 + i * (512 + 28)
        sheet.paste(im, (x, 78), im)
        d.text((x, 78 + 512 + 8), label, font=font_s, fill=(206, 206, 220))
    sheet.save(os.path.join(PREV, "preview_special_frames.png"))


def main():
    for d in (OUT, PREV, BG_OUT, RES_BG):
        os.makedirs(d, exist_ok=True)
    print("rendering base canvases...")
    make_base("base_linen_canvas", artwork=False)
    make_base("base_artwork", artwork=True)

    print("rendering hue frames...")
    for hue in ("red", "yellow", "blue", "neutral"):
        frame = make_frame(hue)
        save_512_1024(frame, f"frame_{hue}")

    print("rendering artwork mount frame...")
    art_frame = make_frame("artwork", seed=20261231, density=1.55, swirl=1.45,
                           band_inset=20.0, line_inset=22.5, contour_width=6.2,
                           line_width=1.8, double_line=True, ornament=True)
    save_512_1024(art_frame, "frame_artwork")

    print("rendering rarity decorations...")
    for hue in ("red", "yellow", "blue", "neutral"):
        for rarity in ("common", "uncommon", "rare"):
            if hue == "neutral" and rarity != "common":
                continue
            deco = make_deco(hue, rarity)
            save_512_1024(deco, f"deco_{rarity}_{hue}")

    print("rendering RoughStroke art + backgrounds...")
    art250, art500, art_layer512 = make_art()
    compose_backgrounds(None, None)

    print("rendering previews...")
    base512 = Image.open(os.path.join(OUT, "base_linen_canvas_512.png")).convert("RGBA")
    frame512 = Image.open(os.path.join(OUT, "frame_red_512.png")).convert("RGBA")
    deco512 = Image.open(os.path.join(OUT, "deco_common_red_512.png")).convert("RGBA")
    make_previews(base512, frame512, deco512, art_layer512)
    make_matrix_preview()
    make_artwork_preview()
    print("done ->", OUT)
    print("backgrounds ->", RES_BG)


if __name__ == "__main__":
    main()
