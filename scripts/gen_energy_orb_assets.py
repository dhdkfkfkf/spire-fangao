#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成文森特双态能量球资产（理性 / 狂热 + 过渡闪光）与预览。

输出：
  src/main/resources/fangaoResources/images/char/mainChar/orb/rational/*.png (128x128)
  src/main/resources/fangaoResources/images/char/mainChar/orb/frenzy/*.png   (128x128)
  src/main/resources/fangaoResources/images/char/mainChar/orb/vfx.png       (256x256)
  src/main/resources/fangaoResources/images/char/mainChar/orb/transition_flash.png (256x256)
  art/energy_orb/preview_states.png / preview_transition.png / orb_preview.gif
"""
import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy.ndimage import gaussian_filter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES_ORB = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "char", "mainChar", "orb")
OUT = os.path.join(ROOT, "art", "energy_orb")

SS = 4
N = 512  # 128 * 4
CX = CY = N // 2
R = 59.0 * SS


def cxy(x, y):
    return CX + x * SS, CY + y * SS


def hx(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def circle_mask(radius=R, feather=1.6):
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    d = np.hypot(xs - CX, ys - CY)
    return np.clip((radius - d) / feather + 0.5, 0.0, 1.0)


def annulus_mask(inner, outer, feather=1.5):
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    d = np.hypot(xs - CX, ys - CY)
    a = np.clip((outer - d) / feather + 0.5, 0.0, 1.0)
    b = np.clip((d - inner) / feather + 0.5, 0.0, 1.0)
    return a * b


def radial_bg(stops, rmax=R):
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    d = np.clip(np.hypot(xs - CX, ys - CY) / rmax, 0.0, 1.0)
    ts = [s[0] for s in stops]
    cols = [np.array(s[1], dtype=np.float32) for s in stops]
    out = np.zeros((N, N, 3), dtype=np.float32)
    for ch in range(3):
        out[..., ch] = np.interp(d, ts, [c[ch] for c in cols])
    return out


def grain(seed, amp=4.0, sigma=0.7):
    rng = np.random.default_rng(seed)
    a = rng.normal(0, amp, (N, N)).astype(np.float32)
    a = gaussian_filter(a, sigma=sigma, mode="reflect")
    return a


def to_pil(rgb, alpha):
    arr = np.zeros((N, N, 4), dtype=np.uint8)
    arr[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    arr[..., 3] = np.clip(alpha * 255.0, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def draw_dab(draw, px, py, length, width, angle, color, curve=0.0, steps=7):
    """curved tapered impasto dab; px,py in 128-space; angle radians."""
    pts = [(px, py)]
    x, y, a = px, py, angle
    step = length / max(1, steps - 1)
    for _ in range(steps // 2):
        a += curve / steps
        x += math.cos(a) * step
        y += math.sin(a) * step
        pts.append((x, y))
    x, y, a = px, py, angle
    for _ in range(steps // 2):
        a -= curve / steps
        x -= math.cos(a) * step
        y -= math.sin(a) * step
        pts.insert(0, (x, y))
    for i, (qx, qy) in enumerate(pts):
        f = 1.0 - abs(i / (len(pts) - 1) - 0.5) * 1.2
        rad = max(0.6, width * (0.35 + 0.65 * f))
        X, Y = cxy(qx, qy)
        rr = rad * SS
        draw.ellipse((X - rr, Y - rr, X + rr, Y + rr), fill=color)


def arc_points(radius, a0, a1, n=40):
    pts = []
    for i in range(n + 1):
        a = a0 + (a1 - a0) * i / n
        pts.append((math.cos(a) * radius, math.sin(a) * radius))
    return pts


def draw_polyline(draw, pts, color, width):
    xy = [cxy(x, y) for x, y in pts]
    draw.line(xy, fill=color, width=max(1, int(round(width * SS))), joint="curve")


def downsample128(im):
    return im.resize((128, 128), Image.LANCZOS)


def downsample256(im):
    return im.resize((256, 256), Image.LANCZOS)


# ---------------------------------------------------------------------------
# 理性：构图仪 / 十二刻度
# ---------------------------------------------------------------------------
def make_rational():
    out = {}
    # layer1: opaque deep-blue schematic orb
    rgb = radial_bg([
        (0.0, (34, 62, 118)),
        (0.35, (28, 54, 104)),
        (0.70, (17, 36, 78)),
        (1.0, (9, 20, 46)),
    ])
    # concentric faint blueprint rings (radially symmetric -> rotation safe)
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    d = np.hypot(xs - CX, ys - CY) / R
    rings = np.sin(d * math.pi * 2 * 6.0) * 0.5 + 0.5
    rgb += (rings[..., None] - 0.5) * np.array([8.0, 14.0, 22.0])
    # faint warm center glow for number readability backdrop
    glow = np.clip(1.0 - d / 0.55, 0, 1) ** 2
    rgb += glow[..., None] * np.array([26.0, 26.0, 12.0])
    rgb += np.stack([grain(101, 3.0), grain(102, 3.0), grain(103, 3.0)], axis=2)
    # subtle canvas weave
    weave = (np.sin(xs * 0.8) + np.sin(ys * 0.8)) * 1.8
    rgb += weave[..., None]
    out["layer1"] = downsample128(to_pil(rgb, circle_mask()))

    # layer1d: dimmed no-energy orb
    rgb = radial_bg([
        (0.0, (35, 43, 62)),
        (0.45, (26, 32, 46)),
        (1.0, (12, 15, 22)),
    ])
    rgb += (rings[..., None] - 0.5) * np.array([4.0, 5.0, 7.0])
    rgb += np.stack([grain(111, 2.0), grain(112, 2.0), grain(113, 2.0)], axis=2)
    out["layer1d"] = downsample128(to_pil(rgb, circle_mask() * 0.96))

    # layer2: dial ring + fine ticks (rotates slowly)
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d2 = ImageDraw.Draw(layer)
    # two thin concentric circles
    for rad, a in ((45.5, 150), (38.0, 100)):
        pts = arc_points(rad, 0, math.tau - 0.12)
        draw_polyline(d2, pts, hx("#E9C76A", a), 0.9)
    # 48 radial ticks on r=50..53
    for i in range(48):
        ang = i / 48 * math.tau
        r0 = 49.0 if i % 4 == 0 else 50.4
        r1 = 53.2
        p0 = (math.cos(ang) * r0, math.sin(ang) * r0)
        p1 = (math.cos(ang) * r1, math.sin(ang) * r1)
        col = hx("#F6E4B0" if i % 4 == 0 else "#E9C76A", 185 if i % 4 == 0 else 120)
        draw_polyline(d2, [p0, p1], col, 0.85 if i % 4 == 0 else 0.55)
    out["layer2"] = downsample128(layer)

    # layer3: golden spiral + compass triangle (rotates opposite)
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    glow = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d3 = ImageDraw.Draw(layer)
    gd = ImageDraw.Draw(glow)
    # logarithmic golden spiral
    sp = []
    for i in range(120):
        th = i / 119 * math.pi * 2.6
        rr = 3.0 * math.exp(0.115 * th)
        if rr > 44:
            break
        sp.append((math.cos(th) * rr, math.sin(th) * rr))
    draw_polyline(gd, sp, hx("#F4D67A", 130), 2.6)
    draw_polyline(d3, sp, hx("#F7E7B2", 225), 1.15)
    # compass star triangle (golden triangle) / geometry chords
    for k in range(3):
        a = k * math.tau / 3 + 0.15
        p0 = (0, 0)
        p1 = (math.cos(a) * 41, math.sin(a) * 41)
        draw_polyline(d3, [p0, p1], hx("#E9C76A", 120), 0.55)
    # central ring
    draw_polyline(d3, arc_points(9.0, 0, math.tau), hx("#F7E7B2", 220), 1.1)
    # small diamond at spiral end
    if sp:
        ex, ey = sp[-1]
        r = 2.2
        d3.polygon([cxy(ex, ey - r), cxy(ex + r, ey), cxy(ex, ey + r), cxy(ex - r, ey)],
                   fill=hx("#FFF2C6", 240))
    glow = glow.filter(ImageFilter.GaussianBlur(SS * 1.2))
    layer.alpha_composite(glow)
    out["layer3"] = downsample128(layer)

    # layer4: arc segments / orbit fragments (rotates)
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d4 = ImageDraw.Draw(layer)
    specs = [
        (42.0, -0.5, 1.3, "#E9C76A", 130, 1.6),
        (33.0, 1.1, 2.8, "#B8D0F0", 120, 1.4),
        (24.0, 2.7, 4.1, "#E9C76A", 120, 1.3),
        (49.0, 3.6, 4.6, "#F6E4B0", 110, 1.2),
    ]
    for rad, a0, a1, col, al, wd in specs:
        draw_polyline(d4, arc_points(rad, a0, a1), hx(col, al), wd)
        # diamond node at arc start
        px, py = math.cos(a0) * rad, math.sin(a0) * rad
        r = 1.7
        d4.polygon([cxy(px, py - r), cxy(px + r, py), cxy(px, py + r), cxy(px - r, py)],
                   fill=hx(col, 220))
    out["layer4"] = downsample128(layer)

    # layer5: twelve orbit tick nodes + sparkles (rotates fast-ish)
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d5 = ImageDraw.Draw(layer)
    for i in range(12):
        ang = i / 12 * math.tau
        rr = 46.0
        px, py = math.cos(ang) * rr, math.sin(ang) * rr
        if i % 3 == 0:
            # longer needle marker in pale gold
            pts = [(px - math.cos(ang) * 3.2, py - math.sin(ang) * 3.2),
                   (px + math.cos(ang) * 3.2, py + math.sin(ang) * 3.2)]
            draw_polyline(d5, pts, hx("#FFF0BE", 230), 1.5)
            # crossbar
            nx, ny = -math.sin(ang), math.cos(ang)
            d5.ellipse((cxy(px, py)[0] - 3.5 * SS, cxy(px, py)[1] - 3.5 * SS,
                        cxy(px, py)[0] + 3.5 * SS, cxy(px, py)[1] + 3.5 * SS),
                       fill=hx("#F0C85A", 235))
        else:
            r = 1.15
            d5.ellipse((cxy(px - r, py - r)[0], cxy(px - r, py - r)[1],
                        cxy(px + r, py + r)[0], cxy(px + r, py + r)[1]),
                       fill=hx("#F6E4B0", 190))
    # inner 4 star sparkles
    for i in range(4):
        ang = i * math.tau / 4 + 0.55
        px, py = math.cos(ang) * 33.0, math.sin(ang) * 33.0
        r = 2.6
        X, Y = cxy(px, py)
        d5.polygon([(X, Y - r * SS), (X + r * 0.32 * SS, Y), (X, Y + r * SS), (X - r * 0.32 * SS, Y)],
                   fill=hx("#FBEBC0", 210))
        d5.polygon([(X - r * SS, Y), (X, Y - r * 0.32 * SS), (X + r * SS, Y), (X, Y + r * 0.32 * SS)],
                   fill=hx("#FBEBC0", 210))
    out["layer5"] = downsample128(layer)

    # layer2d..layer5d: dim desaturated versions of rotational layers
    for key in ("layer2", "layer3", "layer4", "layer5"):
        im = out[key].copy()
        arr = np.asarray(im, dtype=np.float32)
        lum = arr[..., :3].mean(axis=2, keepdims=True)
        arr[..., :3] = lum * 0.65 + np.array([58.0, 64.0, 78.0]) * 0.35
        arr[..., 3] *= 0.42
        out[key + "d"] = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")

    out["layer6"] = make_rational_base(on=True)
    out["layer6d"] = make_rational_base(on=False)
    return out


def make_rational_base(on=True):
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    inner = 48.0 * SS
    outer = 62.0 * SS
    # outer dark contour ring
    d.ellipse((CX - outer, CY - outer, CX + outer, CY + outer),
              fill=hx("#070E1E" if on else "#0B0F17", 255))
    # main rim fill (bezel)
    o2 = 57.5 * SS
    d.ellipse((CX - o2, CY - o2, CX + o2, CY + o2),
              fill=hx("#1B2C50" if on else "#252B38", 255))
    # highlight arc upper-left on bezel
    if on:
        hl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        hd = ImageDraw.Draw(hl)
        hd.arc((CX - 54 * SS, CY - 54 * SS, CX + 54 * SS, CY + 54 * SS),
               start=195, end=255, fill=hx("#9FB8E0", 170), width=int(2.4 * SS))
        hl = hl.filter(ImageFilter.GaussianBlur(SS * 0.7))
        layer.alpha_composite(hl)
    # inner cut (transparent center) with soft inner shadow
    cut = Image.new("L", (N, N), 0)
    cd = ImageDraw.Draw(cut)
    cut_r = inner
    # punch transparent hole by drawing with alpha 0 using separate mask composition:
    arr = np.asarray(layer).copy()
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    dist = np.hypot(xs - CX, ys - CY)
    hole = np.clip((cut_r - dist) / (SS * 1.4) + 0.5, 0, 1)
    arr[..., 3] = (arr[..., 3].astype(np.float32) * (1.0 - hole)).astype(np.uint8)
    layer = Image.fromarray(arr, "RGBA")
    # inner shadow onto transparent center margin
    shadow = np.clip(1.0 - np.abs(dist - cut_r) / (SS * 4.0), 0, 1) ** 2
    sh = np.zeros((N, N, 4), dtype=np.uint8)
    sh[..., :3] = 4 if not on else 6, 10 if not on else 14, 20 if not on else 34
    sh[..., 3] = (shadow * (180 if on else 120)).astype(np.uint8)
    layer.alpha_composite(Image.fromarray(sh, "RGBA"))
    d = ImageDraw.Draw(layer)
    # gold inner bezel line
    bez_r = 52.0 * SS
    d.ellipse((CX - bez_r, CY - bez_r, CX + bez_r, CY + bez_r),
              outline=hx("#E9C76A" if on else "#7A7460", 235 if on else 170), width=int(1.5 * SS))
    # outer thin gold rim
    d.ellipse((CX - 58.2 * SS, CY - 58.2 * SS, CX + 58.2 * SS, CY + 58.2 * SS),
              outline=hx("#B9963F" if on else "#615C4E", 170 if on else 110), width=int(0.9 * SS))
    # 12 major ticks (number chain 1-12) on the bezel
    for i in range(12):
        ang = i / 12 * math.tau - math.pi / 2
        major = i % 3 == 0
        r0 = 52.8 if major else 54.2
        r1 = 58.3 if major else 57.0
        p0 = (math.cos(ang) * r0, math.sin(ang) * r0)
        p1 = (math.cos(ang) * r1, math.sin(ang) * r1)
        col = hx("#F6E4B0" if on else "#8C876F", 235 if major else (185 if on else 120))
        draw_polyline(d, [p0, p1], col, 1.25 if major else 0.85)
    # tiny dots between ticks
    for i in range(48):
        if i % 4 == 0:
            continue
        ang = i / 48 * math.tau - math.pi / 2
        px, py = math.cos(ang) * 55.6, math.sin(ang) * 55.6
        X, Y = cxy(px, py)
        rr = 0.55 * SS
        d.ellipse((X - rr, Y - rr, X + rr, Y + rr),
                  fill=hx("#C7D3EA" if on else "#5A5E68", 130 if on else 70))
    if on:
        # top-left bright glint
        gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        gd = ImageDraw.Draw(gl)
        gd.arc((CX - 56 * SS, CY - 56 * SS, CX + 56 * SS, CY + 56 * SS),
               start=205, end=238, fill=hx("#FFFFFF", 200), width=int(1.3 * SS))
        gl = gl.filter(ImageFilter.GaussianBlur(SS * 0.5))
        layer.alpha_composite(gl)
    return downsample128(layer)


# ---------------------------------------------------------------------------
# 狂热：梵高旋涡 / 厚涂火焰
# ---------------------------------------------------------------------------
def make_frenzy():
    out = {}
    rng = random.Random(20261221)

    # layer1: swirling fiery impasto background
    rgb = radial_bg([
        (0.0, (96, 30, 18)),
        (0.40, (118, 38, 20)),
        (0.72, (82, 27, 16)),
        (1.0, (38, 16, 10)),
    ])
    arr = np.zeros((N, N, 4), dtype=np.float32)
    arr[..., :3] = rgb
    arr[..., 3] = 255
    base = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    dabs = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dabs)
    palette = ["#C9342B", "#A92720", "#E3502B", "#F08A2A", "#D65A2C", "#7C201C", "#F2C04E", "#4B2118"]
    # spiral ring of short thick dabs, avoid very center so number stays readable
    for i in range(260):
        ang = rng.uniform(0, math.tau)
        rr = rng.uniform(20, 56)
        px, py = math.cos(ang) * rr, math.sin(ang) * rr
        tangent = ang + math.pi / 2 + rng.uniform(-0.65, 0.65) + 0.35 * math.sin(rr / 12)
        col = hx(rng.choice(palette), rng.randint(170, 235))
        ln = rng.uniform(5.0, 11.5)
        wd = rng.uniform(1.3, 2.8)
        draw_dab(dd, px + 0.4, py + 0.5, ln, wd, tangent, hx("#2A0E09", 90), curve=rng.uniform(-1.4, 1.4))
        draw_dab(dd, px, py, ln, wd, tangent, col, curve=rng.uniform(-1.4, 1.4))
        if rng.random() < 0.35:
            draw_dab(dd, px - 0.3, py - 0.4, ln * 0.65, wd * 0.45, tangent, hx("#FFE08A", 150),
                     curve=rng.uniform(-1.2, 1.2))
    # radial center darken to keep digit readable
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    dist = np.hypot(xs - CX, ys - CY)
    center_shade = np.clip(1.0 - dist / (34 * SS), 0, 1) ** 1.3
    arr2 = np.asarray(dabs, dtype=np.float32)
    # darken dabs near center
    fac = (1.0 - center_shade * 0.55)[..., None]
    arr2[..., :3] *= fac
    dabs = Image.fromarray(np.clip(arr2, 0, 255).astype(np.uint8), "RGBA")
    base.alpha_composite(dabs)
    ba = np.asarray(base, dtype=np.float32)
    ba[..., :3] += grain(201, 4.0)[..., None]
    base = Image.fromarray(np.clip(ba, 0, 255).astype(np.uint8), "RGBA")
    out["layer1"] = downsample128(_clip_alpha(base, circle_mask()))

    # layer1d: smoldering dim background
    rgb = radial_bg([
        (0.0, (58, 30, 24)),
        (0.5, (44, 24, 20)),
        (1.0, (20, 13, 11)),
    ])
    arr = np.zeros((N, N, 4), dtype=np.float32)
    arr[..., :3] = rgb
    arr[..., 3] = 255
    base = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    dabs = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dabs)
    for i in range(80):
        ang = rng.uniform(0, math.tau)
        rr = rng.uniform(22, 54)
        px, py = math.cos(ang) * rr, math.sin(ang) * rr
        tangent = ang + math.pi / 2 + rng.uniform(-0.6, 0.6)
        col = hx(rng.choice(["#5B2A20", "#4A211A", "#6A3A25", "#3B2620"]), rng.randint(55, 95))
        draw_dab(dd, px, py, rng.uniform(5, 10), rng.uniform(1.2, 2.4), tangent, col,
                 curve=rng.uniform(-1.3, 1.3))
    base.alpha_composite(dabs)
    out["layer1d"] = downsample128(_clip_alpha(base, circle_mask() * 0.96))

    # helper for swirl dab layers
    def swirl_layer(specs, glow_col=None, glow_alpha=0, seed=1, shadow=True):
        layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        gd_layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        d = ImageDraw.Draw(layer)
        gd = ImageDraw.Draw(gd_layer)
        r = random.Random(seed)
        for (count, rmin, rmax, lnr, wdr, palette, curve_amt, alpha_r) in specs:
            for _ in range(count):
                ang = r.uniform(0, math.tau)
                rr = r.uniform(rmin, rmax)
                px, py = math.cos(ang) * rr, math.sin(ang) * rr
                tangent = ang + math.pi / 2 + r.uniform(-0.45, 0.45)
                col = hx(r.choice(palette), r.randint(*alpha_r))
                ln = r.uniform(*lnr)
                wd = r.uniform(*wdr)
                cv = r.uniform(-curve_amt, curve_amt)
                if shadow:
                    draw_dab(d, px + 0.45, py + 0.55, ln, wd * 0.95, tangent + 0.03, hx("#1F0B08", 95), curve=cv)
                draw_dab(d, px, py, ln, wd, tangent, col, curve=cv)
                if r.random() < 0.42:
                    draw_dab(d, px - 0.35, py - 0.4, ln * 0.66, wd * 0.42, tangent, hx("#FFE49A", 165), curve=cv)
                if glow_col is not None:
                    draw_dab(gd, px, py, ln * 0.9, wd * 0.9, tangent, hx(glow_col, glow_alpha), curve=cv)
        if glow_col is not None:
            gd_layer = gd_layer.filter(ImageFilter.GaussianBlur(SS * 1.5))
            layer.alpha_composite(gd_layer)
        return layer

    # layer2: crimson impasto vortex arms
    layer2 = swirl_layer([
        (60, 24, 47, (6.5, 14.0), (2.0, 4.0),
         ["#C9342B", "#A92720", "#E3502B", "#7C201C", "#D65A2C"], 1.6, (180, 245)),
    ], glow_col="#E3502B", glow_alpha=55, seed=301)
    out["layer2"] = downsample128(layer2)

    # layer3: blazing chrome-yellow swirl rays
    layer3 = swirl_layer([
        (46, 18, 39, (5.5, 12.5), (1.7, 3.4),
         ["#F2C04E", "#F6D778", "#F08A2A", "#E8A23A", "#FFE28A"], 1.7, (190, 250)),
    ], glow_col="#F2C04E", glow_alpha=70, seed=302)
    out["layer3"] = downsample128(layer3)

    # layer4: ultramarine / viridian complementary swirl arcs
    layer4 = swirl_layer([
        (38, 34, 52, (5.5, 11.0), (1.4, 2.7),
         ["#27479B", "#345BA8", "#1C3278", "#2B7A78", "#3A8E7A"], 1.8, (135, 205)),
    ], glow_col="#27479B", glow_alpha=45, seed=303)
    out["layer4"] = downsample128(layer4)

    # layer5: flying embers / sparks
    layer5 = swirl_layer([
        (34, 28, 53, (3.0, 6.5), (1.0, 1.9),
         ["#FFE28A", "#F6D778", "#F2A63A", "#FF8A3A", "#FFF0BE"], 1.4, (210, 250)),
    ], glow_col="#FFC65A", glow_alpha=65, seed=304, shadow=False)
    out["layer5"] = downsample128(layer5)

    for key in ("layer2", "layer3", "layer4", "layer5"):
        im = out[key].copy()
        arr = np.asarray(im, dtype=np.float32)
        lum = arr[..., :3].mean(axis=2, keepdims=True)
        arr[..., :3] = lum * 0.55 + np.array([62.0, 45.0, 40.0]) * 0.45
        arr[..., 3] *= 0.38
        out[key + "d"] = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")

    out["layer6"] = make_frenzy_base(on=True)
    out["layer6d"] = make_frenzy_base(on=False)
    return out


def _clip_alpha(im, mask):
    arr = np.asarray(im.convert("RGBA"), dtype=np.float32).copy()
    arr[..., 3] *= mask
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")


def make_frenzy_base(on=True):
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    outer = 62.0 * SS
    # ragged thick umber outer contour via overlapping dabs
    rng = random.Random(401 if on else 402)
    for i in range(150):
        a = i / 150 * math.tau
        rr = 59.6 + math.sin(a * 17) * 0.45
        px, py = math.cos(a) * rr, math.sin(a) * rr
        col = hx("#1B0F0B" if on else "#121011", 255)
        draw_dab(d, px, py, 2.6, 1.9, a + math.pi / 2, col)
    # band fill
    band_img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    bd = ImageDraw.Draw(band_img)
    band_mask = annulus_mask(47.5 * SS, 58.5 * SS, feather=1.2)
    arr = np.zeros((N, N, 4), dtype=np.float32)
    arr[..., :3] = np.array([74, 28, 20] if on else [42, 33, 30], dtype=np.float32)
    arr[..., 3] = 255
    band_img = Image.fromarray(arr.astype(np.uint8), "RGBA")
    # thick directional paint dabs around band
    palette = (["#C9342B", "#A92720", "#E3502B", "#F08A2A", "#F2C04E", "#7C201C", "#D65A2C", "#27479B"]
               if on else ["#492A22", "#3E2620", "#573227", "#45302A", "#2F2A2C"])
    dab_img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dab_img)
    for i in range(260):
        a = rng.uniform(0, math.tau)
        rr = rng.uniform(49.5, 56.5)
        px, py = math.cos(a) * rr, math.sin(a) * rr
        tangent = a + math.pi / 2 + rng.uniform(-0.55, 0.55) + 0.25 * math.sin(a * 9)
        col = hx(rng.choice(palette), rng.randint(170, 240) if on else rng.randint(80, 130))
        ln = rng.uniform(4.5, 9.5)
        wd = rng.uniform(1.5, 2.9)
        cv = rng.uniform(-1.2, 1.2)
        if on:
            draw_dab(dd, px + 0.4, py + 0.5, ln, wd * 0.95, tangent, hx("#170A07", 90), curve=cv)
        draw_dab(dd, px, py, ln, wd, tangent, col, curve=cv)
        if on and rng.random() < 0.40:
            draw_dab(dd, px - 0.3, py - 0.35, ln * 0.62, wd * 0.4, tangent, hx("#FFE49A", 160), curve=cv)
    # clip band fill+dabs to annulus
    band_img.alpha_composite(dab_img)
    band_img = _clip_alpha(band_img, band_mask)
    layer.alpha_composite(band_img)
    # punch transparent center + inner shadow
    arr = np.asarray(layer).copy()
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    dist = np.hypot(xs - CX, ys - CY)
    cut_r = 47.0 * SS
    hole = np.clip((cut_r - dist) / (SS * 1.5) + 0.5, 0, 1)
    arr[..., 3] = (arr[..., 3].astype(np.float32) * (1.0 - hole)).astype(np.uint8)
    layer = Image.fromarray(arr, "RGBA")
    shadow = np.clip(1.0 - np.abs(dist - cut_r) / (SS * 4.2), 0, 1) ** 2
    sh = np.zeros((N, N, 4), dtype=np.uint8)
    sh[..., :3] = (16, 6, 4)
    sh[..., 3] = (shadow * (175 if on else 110)).astype(np.uint8)
    layer.alpha_composite(Image.fromarray(sh, "RGBA"))
    d = ImageDraw.Draw(layer)
    # inner warm gold-ochre line
    bez_r = 49.5 * SS
    d.ellipse((CX - bez_r, CY - bez_r, CX + bez_r, CY + bez_r),
              outline=hx("#E8B24A" if on else "#6C5A44", 225 if on else 140), width=int((1.35 if on else 1.0) * SS))
    # four cardinal chrome-yellow impasto dabs
    if on:
        for k in range(4):
            ang = k * math.tau / 4 - math.pi / 2
            px, py = math.cos(ang) * 53.5, math.sin(ang) * 53.5
            draw_dab(d, px + 0.4, py + 0.5, 8.0, 2.7, ang + math.pi / 2, hx("#23100B", 120), curve=0.5)
            draw_dab(d, px, py, 8.0, 2.6, ang + math.pi / 2, hx("#F6D778", 235), curve=0.5)
            draw_dab(d, px - 0.3, py - 0.4, 5.0, 1.2, ang + math.pi / 2, hx("#FFF2C0", 210), curve=0.5)
        # soft top-left highlight
        gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        gd = ImageDraw.Draw(gl)
        gd.arc((CX - 56 * SS, CY - 56 * SS, CX + 56 * SS, CY + 56 * SS),
               start=202, end=240, fill=hx("#FFE5A8", 140), width=int(1.8 * SS))
        gl = gl.filter(ImageFilter.GaussianBlur(SS * 0.8))
        layer.alpha_composite(gl)
    return downsample128(layer)


# ---------------------------------------------------------------------------
# 过渡闪光 & 能量获得 VFX
# ---------------------------------------------------------------------------
def make_transition_flash():
    S = 512
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    gd = ImageDraw.Draw(glow)
    cx = cy = S // 2
    rng = random.Random(555)
    # radial burst strokes alternating gold/cream/blue-cyan
    cols = ["#FFE9A8", "#F6C64E", "#FFF6D8", "#9FC4FF", "#E8A23A", "#DCEBFF"]
    for i in range(48):
        a = i / 48 * math.tau + rng.uniform(-0.04, 0.04)
        r0 = rng.uniform(128, 152)
        r1 = rng.uniform(188, 224)
        p0 = (cx + math.cos(a) * r0, cy + math.sin(a) * r0)
        p1 = (cx + math.cos(a) * r1, cy + math.sin(a) * r1)
        col = hx(rng.choice(cols), rng.randint(130, 220))
        wd = int(rng.uniform(4.5, 9.5))
        d.line([p0, p1], fill=col, width=wd)
        gd.line([p0, p1], fill=hx("#FFD980", 110), width=wd + 8)
    # thin concentric rings
    d.ellipse((cx - 170, cy - 170, cx + 170, cy + 170), outline=hx("#FFF2C8", 170), width=4)
    d.ellipse((cx - 205, cy - 205, cx + 205, cy + 205), outline=hx("#BBD4FF", 110), width=3)
    glow = glow.filter(ImageFilter.GaussianBlur(12))
    glow.alpha_composite(im)
    # also radial bright dots
    dd = ImageDraw.Draw(glow)
    for i in range(24):
        a = rng.uniform(0, math.tau)
        rr = rng.uniform(110, 220)
        px, py = cx + math.cos(a) * rr, cy + math.sin(a) * rr
        rad = rng.uniform(3, 8)
        dd.ellipse((px - rad, py - rad, px + rad, py + rad), fill=hx("#FFF0BE", 190))
    return glow.resize((256, 256), Image.LANCZOS)


def make_vfx():
    S = 512
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    gd = ImageDraw.Draw(glow)
    cx = cy = S // 2
    rng = random.Random(777)
    # swirl arms
    for i in range(20):
        a0 = i / 20 * math.tau
        pts = []
        for k in range(28):
            f = k / 27
            ang = a0 + f * 2.2
            rr = 30 + f * 200
            pts.append((cx + math.cos(ang) * rr, cy + math.sin(ang) * rr))
        col = hx(rng.choice(["#FFE7A0", "#F2B94A", "#FFF3D0", "#E86A34", "#B8D4FF"]), rng.randint(90, 175))
        d.line(pts, fill=col, width=int(rng.uniform(4, 10)))
        gd.line(pts, fill=hx("#FFD27A", 80), width=18)
    # bright core
    d.ellipse((cx - 46, cy - 46, cx + 46, cy + 46), fill=hx("#FFF2C8", 160))
    gd.ellipse((cx - 95, cy - 95, cx + 95, cy + 95), fill=hx("#FFB64A", 110))
    glow = glow.filter(ImageFilter.GaussianBlur(26))
    glow.alpha_composite(im)
    glow = glow.filter(ImageFilter.GaussianBlur(2.0))
    return glow.resize((256, 256), Image.LANCZOS)


# ---------------------------------------------------------------------------
# 预览
# ---------------------------------------------------------------------------
def rot_image(im128, angle_deg):
    return im128.rotate(angle_deg, resample=Image.BICUBIC)


def compose_orb(res, state="rational", blend=0.0, on=True, angles=(0, 0, 0, 0, 0),
                fren_angles=(0, 0, 0, 0, 0), flash_img=None, flash=0.0, flash_angle=0.0,
                size=256):
    """Simulate in-game compositing at 128 then upscale for preview."""
    def build(d, a):
        canvas = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        for i in range(5):
            key = ("layer%d" % (i + 1)) if on else ("layer%dd" % (i + 1))
            layer = rot_image(d[key], a[i])
            canvas.alpha_composite(layer)
        rim = d["layer6"] if on else d["layer6d"]
        canvas.alpha_composite(rim)
        return canvas
    a_r = [math.degrees(x) % 360 for x in angles[:5]]
    a_f = [math.degrees(x) % 360 for x in fren_angles[:5]]
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    if blend < 0.999:
        r = build(res["rational"], a_r)
        if blend > 0.001:
            arr = np.asarray(r, dtype=np.float32).copy()
            arr[..., 3] *= (1.0 - blend)
            r = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
        img.alpha_composite(r)
    if blend > 0.001:
        f = build(res["frenzy"], a_f)
        if blend < 0.999:
            arr = np.asarray(f, dtype=np.float32).copy()
            arr[..., 3] *= blend
            f = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
        img.alpha_composite(f)
    # flash additive
    if flash_img is not None and flash > 0.01:
        fl = flash_img.resize((256, 256), Image.LANCZOS)
        # scale flash around center
        scale = 0.78 + (1.0 - flash) * 0.55
        new_sz = max(8, int(256 * scale))
        fl = fl.resize((new_sz, new_sz), Image.LANCZOS).rotate(flash_angle, resample=Image.BICUBIC, expand=True)
        canvas = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        canvas.alpha_composite(img)
        big = canvas.resize((256, 256), Image.LANCZOS)
        fa = np.asarray(fl, dtype=np.float32)
        fa[..., 3] *= flash
        fl = Image.fromarray(np.clip(fa, 0, 255).astype(np.uint8), "RGBA")
        tmp = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
        tmp.alpha_composite(fl, ((256 - fl.width) // 2, (256 - fl.height) // 2))
        # additive blend approximation
        b = np.asarray(big, dtype=np.float32)
        t = np.asarray(tmp, dtype=np.float32)
        ta = t[..., 3:4] / 255.0
        b[..., :3] = np.clip(b[..., :3] + t[..., :3] * ta, 0, 255)
        out = Image.fromarray(b.astype(np.uint8), "RGBA")
    else:
        out = img.resize((256, 256), Image.LANCZOS)
    if size != 256:
        out = out.resize((size, size), Image.LANCZOS)
    return out


def make_previews(rational, frenzy, flash, vfx):
    os.makedirs(OUT, exist_ok=True)
    res = {"rational": rational, "frenzy": frenzy}
    # state row preview
    bg = Image.new("RGBA", (1280, 760), (22, 23, 30, 255))
    d = ImageDraw.Draw(bg)
    try:
        ft = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 28)
        fm = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 20)
        fs = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 17)
    except Exception:
        ft = fm = fs = ImageFont.load_default()
    d.text((32, 22), "文森特双态能量球 · 理性 / 狂热 / 切换过程", font=ft, fill=(242, 234, 216))
    d.text((32, 62), "理性：深群青构图仪 + 金色十二刻度；狂热：朱红旋涡厚涂 + 铬黄火焰；切换 0.9 秒交叉溶解 + 闪光环",
           font=fs, fill=(166, 168, 184))
    angles_r = (math.radians(20), math.radians(50), math.radians(100), math.radians(140), math.radians(80))
    angles_f = (math.radians(-10), math.radians(120), math.radians(-80), math.radians(70), math.radians(-140))
    cells = [
        ("理性 · 有能量", compose_orb(res, on=True, blend=0.0, angles=angles_r)),
        ("理性 · 无能量", compose_orb(res, on=False, blend=0.0, angles=angles_r)),
        ("狂热 · 有能量", compose_orb(res, on=True, blend=1.0, fren_angles=angles_f)),
        ("狂热 · 无能量", compose_orb(res, on=False, blend=1.0, fren_angles=angles_f)),
    ]
    for i, (label, im) in enumerate(cells):
        x = 40 + i * 305
        # dark cell
        d.rounded_rectangle((x - 8, 104, x + 272, 372), radius=14, fill=(44, 47, 60))
        bg.alpha_composite(im, (x, 116))
        d.text((x + 4, 384), label, font=fm, fill=(228, 218, 196))
    # transition row
    d.text((32, 438), "切换过程（交叉溶解 + 扩闪光环；示意 0.25 / 0.50 / 0.75 / 1.00）", font=fm, fill=(228, 218, 196))
    ts = [0.18, 0.42, 0.66, 0.88]
    for i, t in enumerate(ts):
        sm = t * t * (3 - 2 * t)
        fl = max(0.0, 1.0 - t) if t < 0.95 else 0.0
        # flash decays over transition
        fl = (1.0 - abs(t - 0.5) * 2.0) * 0.9 if False else max(0.0, 1.0 - t) ** 1.3
        im = compose_orb(res, blend=sm, angles=angles_r, fren_angles=angles_f,
                         flash_img=flash, flash=fl, flash_angle=360 * t)
        x = 40 + i * 305
        d.rounded_rectangle((x - 8, 482, x + 272, 750), radius=14, fill=(44, 47, 60))
        bg.alpha_composite(im, (x, 494))
        d.text((x + 4, 760 - 24), "过渡 t=%.2f" % t, font=fs, fill=(200, 202, 216))
    bg.convert("RGB").save(os.path.join(OUT, "preview_states.png"))

    # spritesheet of individual layers
    sheet = Image.new("RGB", (6 * 160 + 40, 2 * 190 + 80), (20, 21, 28))
    sd = ImageDraw.Draw(sheet)
    sd.text((20, 16), "能量球分层素材（上：理性 / 下：狂热）", font=fm, fill=(242, 234, 216))
    for row, (name, dct) in enumerate((("理性", rational), ("狂热", frenzy))):
        for i, key in enumerate(("layer1", "layer2", "layer3", "layer4", "layer5", "layer6")):
            im = dct[key].resize((144, 144), Image.LANCZOS)
            x = 20 + i * 160
            y = 56 + row * 190
            sd.rounded_rectangle((x - 4, y - 4, x + 148, y + 148), radius=10, fill=(46, 48, 62))
            sheet.paste(im, (x, y), im)
            sd.text((x, y + 150), "%s %s" % (name, key), font=fs, fill=(210, 212, 224))
    sheet.save(os.path.join(OUT, "preview_layers.png"))

    # animated gif: rational -> transition -> frenzy -> transition -> rational
    frames = []
    fps = 15
    total = 60  # 4.0s loop
    for f in range(total):
        tsec = f / fps
        # cycle: 0-0.8 rational, 0.8-1.7 to frenzy, 1.7-2.5 frenzy, 2.5-3.4 back rational, 3.4-4.0 rational
        if tsec < 0.8:
            blend, flash_v, phase = 0.0, 0.0, "r"
        elif tsec < 1.7:
            p = (tsec - 0.8) / 0.9
            blend = p * p * (3 - 2 * p)
            flash_v = max(0.0, 1.0 - p) ** 1.3
            phase = "to_f"
        elif tsec < 2.5:
            blend, flash_v, phase = 1.0, 0.0, "f"
        elif tsec < 3.4:
            p = (tsec - 2.5) / 0.9
            blend = 1.0 - p * p * (3 - 2 * p)
            flash_v = max(0.0, 1.0 - p) ** 1.3
            phase = "to_r"
        else:
            blend, flash_v, phase = 0.0, 0.0, "r"
        if phase == "f":
            fr = (tsec - 1.7) * 1.0
            fa = (tsec - 1.7) * 1.0
            ar = [x + tsec * 0.5 for x in angles_r]
            af = [x + tsec * 1.8 for x in angles_f]
        elif phase == "to_f":
            ar = [x + tsec * 0.6 for x in angles_r]
            af = [x + tsec * 1.1 for x in angles_f]
        elif phase == "to_r":
            ar = [x + tsec * 0.6 for x in angles_r]
            af = [x + tsec * 1.4 for x in angles_f]
        else:
            ar = [x + tsec * 0.6 for x in angles_r]
            af = angles_f
        im = compose_orb(res, blend=blend, angles=ar, fren_angles=af,
                         flash_img=flash, flash=flash_v, flash_angle=tsec * 220, size=160)
        frame = Image.new("RGB", (180, 180), (23, 24, 31))
        frame.paste(im, (10, 10), im)
        frames.append(frame)
    frames[0].save(os.path.join(OUT, "orb_preview.gif"), save_all=True, append_images=frames[1:],
                   duration=int(1000 / fps), loop=0, optimize=True)
    # save vfx / flash preview too
    vpre = Image.new("RGB", (640, 340), (22, 23, 30))
    vd = ImageDraw.Draw(vpre)
    vd.text((20, 12), "获得能量 VFX / 切换闪光环（加色混合示意）", font=fm, fill=(242, 234, 216))
    vimg = Image.new("RGBA", (256, 256), (22, 23, 30, 255))
    vimg.alpha_composite(vfx)
    fimg = Image.new("RGBA", (256, 256), (22, 23, 30, 255))
    fimg.alpha_composite(flash)
    vpre.paste(vimg.convert("RGB"), (40, 60))
    vpre.paste(fimg.convert("RGB"), (340, 60))
    vd.text((40, 320), "orb/vfx.png", font=fs, fill=(200, 202, 216))
    vd.text((340, 320), "orb/transition_flash.png", font=fs, fill=(200, 202, 216))
    vpre.save(os.path.join(OUT, "preview_vfx.png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    for state in ("rational", "frenzy"):
        os.makedirs(os.path.join(RES_ORB, state), exist_ok=True)
    print("generating rational orb...")
    rational = make_rational()
    print("generating frenzy orb...")
    frenzy = make_frenzy()
    for state, dct in (("rational", rational), ("frenzy", frenzy)):
        for name, im in dct.items():
            im.save(os.path.join(RES_ORB, state, name + ".png"))
    print("generating vfx / flash...")
    flash = make_transition_flash()
    vfx = make_vfx()
    flash.save(os.path.join(RES_ORB, "transition_flash.png"))
    vfx.save(os.path.join(RES_ORB, "vfx.png"))
    print("generating previews...")
    make_previews(rational, frenzy, flash, vfx)
    print("done ->", RES_ORB)


if __name__ == "__main__":
    main()
