#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""调色盘按钮 V2：非圆形画家调色盘轮廓 + 双卡输入→调和→结果输出。

理性态：深群青蓝图盘 + 黄铜十二齿计算拨盘 + 两张卡进 / 一张卡出
狂热态：厚涂旋涡盘 + 两张染色卡融成金框小画
"""
import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy.ndimage import gaussian_filter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "ui", "palette")
OUT = os.path.join(ROOT, "art", "palette_button")

N = 512
C = N // 2
R = 248.0


def hx(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def grid():
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    return xs, ys, np.hypot(xs - C, ys - C)


def grain(seed, amp=3.0):
    rng = np.random.default_rng(seed)
    return gaussian_filter(rng.normal(0, amp, (N, N)).astype(np.float32), sigma=0.7)


def draw_dab(draw, px, py, length, width, angle, color, curve=0.0, steps=7):
    """px, py are absolute 512-space coordinates here."""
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
        rad = max(1.0, width * (0.35 + 0.65 * f))
        draw.ellipse((qx - rad, qy - rad, qx + rad, qy + rad), fill=color)


def palette_geom():
    xs, ys, _ = grid()
    cx, cy, rx, ry = 252.0, 256.0, 204.0, 172.0
    body = (((xs - cx) / rx) ** 2 + ((ys - cy) / ry) ** 2) <= 1.0
    body |= (((xs - 160.0) / 104.0) ** 2 + ((ys - 304.0) / 94.0) ** 2) <= 1.0
    hcx, hcy, hr = 382.0, 314.0, 38.0
    hole = ((xs - hcx) ** 2 + (ys - hcy) ** 2) <= hr ** 2
    mask = (body & ~hole).astype(np.float32)
    return mask, (cx, cy, rx, ry), (hcx, hcy, hr)


def apply_contour(img, mask, dark_rgb, gold_rgb, dark_w=0.95, gold_alpha=0.85):
    arr = np.asarray(img, dtype=np.float32).copy()
    er = gaussian_filter(mask, 3.0) > 0.72
    outer = np.clip(mask - er.astype(np.float32), 0, 1)
    outer = np.clip(gaussian_filter(outer, 1.1) * 1.35, 0, 1)
    arr[..., :3] = arr[..., :3] * (1 - outer[..., None] * dark_w) + np.array(dark_rgb, dtype=np.float32) * outer[..., None] * dark_w
    in1 = gaussian_filter(mask, 5.0) > 0.84
    in2 = gaussian_filter(mask, 5.0) > 0.94
    gold = np.clip(in1.astype(np.float32) - in2.astype(np.float32), 0, 1)
    gold = np.clip(gaussian_filter(gold, 1.0) * 1.6, 0, 1) * mask
    arr[..., :3] = arr[..., :3] * (1 - gold[..., None] * gold_alpha) + np.array(gold_rgb, dtype=np.float32) * gold[..., None] * gold_alpha
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")


def make_rational_board():
    mask, _, (hcx, hcy, hr) = palette_geom()
    xs, ys, _ = grid()
    t = np.clip((ys - 70.0) / 380.0, 0, 1)
    top = np.array([35, 66, 124], dtype=np.float32)
    bot = np.array([12, 27, 62], dtype=np.float32)
    arr = top[None, None, :] * (1 - t[..., None]) + bot[None, None, :] * t[..., None]
    gridlines = ((np.abs(np.sin((xs - 252) * math.pi / 46.0)) < 0.055) |
                 (np.abs(np.sin((ys - 256) * math.pi / 46.0)) < 0.055)).astype(np.float32)
    gridlines *= 0.55
    arr += gridlines[..., None] * np.array([28.0, 44.0, 62.0])
    dist_c = np.hypot(xs - 252.0, ys - 256.0)
    glow = np.clip(1.0 - dist_c / 250.0, 0, 1) ** 2
    arr += glow[..., None] * np.array([14.0, 18.0, 10.0])
    arr += np.stack([grain(101, 2.5), grain(102, 2.5), grain(103, 2.5)], axis=2)
    base = np.zeros((N, N, 4), dtype=np.float32)
    base[..., :3] = arr
    base[..., 3] = mask * 255.0
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGBA")
    d = ImageDraw.Draw(img)
    for rr, al in ((176, 65), (150, 45)):
        d.ellipse((252 - rr, 256 - rr, 252 + rr, 256 + rr), outline=hx("#D9BE78", al), width=3)
    d.ellipse((hcx - hr - 5, hcy - hr - 5, hcx + hr + 5, hcy + hr + 5), outline=hx("#071022", 220), width=8)
    img = apply_contour(img, mask, (40, 26, 18), (218, 174, 82), dark_w=0.92, gold_alpha=0.85)
    return img.resize((256, 256), Image.LANCZOS)


def make_rational_spin():
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy = 252, 256
    sh = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.ellipse((cx - 80, cy - 72, cx + 80, cy + 96), fill=hx("#050A16", 135))
    sh = sh.filter(ImageFilter.GaussianBlur(10))
    layer.alpha_composite(sh)
    base_r = 70
    tooth_r = 82
    pts = []
    for i in range(12):
        a0 = i / 12 * math.tau
        for da, rr in ((-0.11, base_r), (-0.075, tooth_r), (0.075, tooth_r), (0.11, base_r)):
            a = a0 + da
            pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
        a1 = (i + 0.5) / 12 * math.tau
        pts.append((cx + math.cos(a1) * (base_r - 2), cy + math.sin(a1) * (base_r - 2)))
    d.polygon(pts, fill=hx("#E8C15A", 255), outline=hx("#5A3A1E", 255))
    d.ellipse((cx - 64, cy - 64, cx + 64, cy + 64), fill=hx("#C99C3E", 255), outline=hx("#5A3A1E", 255), width=5)
    d.ellipse((cx - 55, cy - 55, cx + 55, cy + 55), fill=hx("#132650", 255), outline=hx("#FFF0BE", 180), width=4)
    for i in range(12):
        a = i / 12 * math.tau - math.pi / 2
        r0 = 47 if i % 3 else 40
        d.line([(cx + math.cos(a) * r0, cy + math.sin(a) * r0),
                (cx + math.cos(a) * 53, cy + math.sin(a) * 53)],
               fill=hx("#F7E7B2", 230 if i % 3 == 0 else 160), width=5 if i % 3 == 0 else 3)
    sp = []
    for i in range(90):
        th = i / 89 * math.pi * 2.4
        rr = 3.0 * math.exp(0.095 * th)
        if rr > 34:
            break
        sp.append((cx + math.cos(th) * rr, cy + math.sin(th) * rr))
    if len(sp) > 1:
        d.line(sp, fill=hx("#F7E7B2", 225), width=5, joint="curve")
    d.polygon([(cx + 29, cy - 29), (cx + 8, cy + 10), (cx + 20, cy + 12)], fill=hx("#F2C04E", 240), outline=hx("#5A3A1E", 255))
    d.ellipse((cx - 9, cy - 9, cx + 9, cy + 9), fill=hx("#FFF0BE", 255), outline=hx("#5A3A1E", 255), width=3)
    return layer.resize((256, 256), Image.LANCZOS)


def draw_card_icon(d, cx, cy, w, h, angle_deg, fill, border, mark_color, shadow=True):
    rad = math.radians(angle_deg)
    ca, sa = math.cos(rad), math.sin(rad)
    hw, hh = w / 2.0, h / 2.0

    def rot(x, y):
        return (cx + x * ca - y * sa, cy + x * sa + y * ca)

    pts = [rot(-hw, -hh), rot(hw, -hh), rot(hw, hh), rot(-hw, hh)]
    if shadow:
        d.polygon([(x + 5, y + 7) for x, y in pts], fill=hx("#07101E", 110))
    d.polygon(pts, fill=fill, outline=border)
    pts2 = [rot(-hw + 7, -hh + 7), rot(hw - 7, -hh + 7), rot(hw - 7, hh - 7), rot(-hw + 7, hh - 7)]
    d.line(pts2 + [pts2[0]], fill=border, width=3)
    for k, fy in enumerate((-0.24, 0.0, 0.24)):
        p1 = rot(-hw * 0.48, hh * fy)
        p2 = rot(hw * 0.48, hh * fy)
        d.line([p1, p2], fill=mark_color, width=4 if k == 0 else 3)
    mp = rot(0, -hh * 0.58)
    rr = 8
    d.polygon([(mp[0], mp[1] - rr), (mp[0] + rr, mp[1]), (mp[0], mp[1] + rr), (mp[0] - rr, mp[1])],
              fill=mark_color)


def make_rational_front():
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.line([(206, 218), (188, 250), (196, 268)], fill=hx("#F2D77E", 210), width=7, joint="curve")
    d.polygon([(196, 282), (184, 264), (207, 263)], fill=hx("#F2D77E", 225))
    d.line([(214, 338), (192, 312), (198, 294)], fill=hx("#F2D77E", 170), width=6, joint="curve")
    d.polygon([(197, 279), (186, 298), (208, 297)], fill=hx("#F2D77E", 180))
    d.line([(318, 262), (348, 262)], fill=hx("#F2D77E", 220), width=8)
    d.polygon([(366, 262), (342, 247), (342, 277)], fill=hx("#F2D77E", 235))
    draw_card_icon(d, 128, 234, 72, 96, -14, hx("#F4E7CE", 255), hx("#1A2E5E", 255), hx("#C99C3E", 235))
    draw_card_icon(d, 138, 316, 72, 96, 9, hx("#F4E7CE", 255), hx("#1A2E5E", 255), hx("#C99C3E", 235))
    gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.rounded_rectangle((340, 212, 438, 318), radius=18, fill=hx("#F6D778", 90))
    gl = gl.filter(ImageFilter.GaussianBlur(13))
    layer.alpha_composite(gl)
    draw_card_icon(d, 388, 262, 76, 100, 6, hx("#FBF1DC", 255), hx("#B8872E", 255), hx("#27479B", 235))
    d.ellipse((388 - 19, 262 - 19, 388 + 19, 262 + 19), fill=hx("#27479B", 235), outline=hx("#E8C15A", 255), width=4)
    d.ellipse((388 - 10, 262 - 10, 388 + 10, 262 + 10), outline=hx("#FFF0BE", 220), width=3)
    return layer.resize((256, 256), Image.LANCZOS)


def make_rational_glow():
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.ellipse((252 - 92, 256 - 92, 252 + 92, 256 + 92), outline=hx("#FFE29A", 115), width=12)
    gd.rounded_rectangle((336, 208, 442, 326), radius=18, outline=hx("#FFE29A", 70), width=8)
    gd.ellipse((150, 230, 174, 254), fill=hx("#FFF6D8", 130))
    gd.ellipse((158, 286, 182, 310), fill=hx("#FFF6D8", 105))
    gl = gl.filter(ImageFilter.GaussianBlur(11))
    layer.alpha_composite(gl)
    return layer.resize((256, 256), Image.LANCZOS)


def make_frenzy_board():
    mask, _, (hcx, hcy, hr) = palette_geom()
    xs, ys, _ = grid()
    t = np.clip((ys - 70.0) / 380.0, 0, 1)
    top = np.array([132, 44, 24], dtype=np.float32)
    bot = np.array([48, 18, 13], dtype=np.float32)
    arr = top[None, None, :] * (1 - t[..., None]) + bot[None, None, :] * t[..., None]
    arr += np.stack([grain(201, 3.0), grain(202, 3.0), grain(203, 3.0)], axis=2)
    base = np.zeros((N, N, 4), dtype=np.float32)
    base[..., :3] = arr
    base[..., 3] = mask * 255.0
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGBA")
    rng = random.Random(2021)
    dabs = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dabs)
    pal = ["#C9342B", "#A92720", "#E3502B", "#F08A2A", "#F2C04E", "#7C201C", "#27479B", "#2B7A78", "#D65A2C"]
    for _ in range(210):
        a = rng.uniform(0, math.tau)
        rr = rng.uniform(20, 200)
        px, py = 252 + math.cos(a) * rr, 256 + math.sin(a) * rr * 0.85
        ang = a + math.pi / 2 + rng.uniform(-0.7, 0.7)
        col = hx(rng.choice(pal), rng.randint(155, 235))
        ln, wd, cv = rng.uniform(16, 42), rng.uniform(6, 11), rng.uniform(-1.4, 1.4)
        draw_dab(dd, px + 2, py + 2.5, ln, wd, ang, hx("#190A07", 85), curve=cv)
        draw_dab(dd, px, py, ln, wd, ang, col, curve=cv)
        if rng.random() < 0.38:
            draw_dab(dd, px - 1.5, py - 1.8, ln * 0.62, wd * 0.4, ang, hx("#FFE49A", 165), curve=cv)
    da = np.asarray(dabs, dtype=np.float32).copy()
    da[..., 3] *= mask
    img.alpha_composite(Image.fromarray(np.clip(da, 0, 255).astype(np.uint8), "RGBA"))
    d = ImageDraw.Draw(img)
    d.ellipse((hcx - hr - 5, hcy - hr - 5, hcx + hr + 5, hcy + hr + 5), outline=hx("#140A08", 235), width=9)
    img = apply_contour(img, mask, (24, 12, 9), (218, 158, 58), dark_w=0.96, gold_alpha=0.7)
    return img.resize((256, 256), Image.LANCZOS)


def make_frenzy_spin():
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rng = random.Random(3033)
    cx, cy = 252, 256
    d.ellipse((cx - 86, cy - 86, cx + 86, cy + 86), fill=hx("#3B150E", 235))

    def arm_layer(palette, count, rmin, rmax, lnr, wdr, glow=None):
        l = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        g = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        dd = ImageDraw.Draw(l)
        gd = ImageDraw.Draw(g)
        for _ in range(count):
            a = rng.uniform(0, math.tau)
            rr = rng.uniform(rmin, rmax)
            px, py = cx + math.cos(a) * rr, cy + math.sin(a) * rr
            tangent = a + math.pi / 2 + rng.uniform(-0.5, 0.5) + 0.35 * (rr / 80.0)
            col = hx(rng.choice(palette), rng.randint(185, 245))
            ln, wd, cv = rng.uniform(*lnr), rng.uniform(*wdr), rng.uniform(-1.5, 1.5)
            draw_dab(dd, px + 2, py + 2.5, ln, wd, tangent, hx("#1B0A07", 90), curve=cv)
            draw_dab(dd, px, py, ln, wd, tangent, col, curve=cv)
            if rng.random() < 0.4:
                draw_dab(dd, px - 1.5, py - 1.8, ln * 0.6, wd * 0.4, tangent, hx("#FFE6A0", 180), curve=cv)
            if glow:
                draw_dab(gd, px, py, ln * 0.9, wd * 0.9, tangent, hx(glow, 65), curve=cv)
        if glow:
            g = g.filter(ImageFilter.GaussianBlur(9))
            l.alpha_composite(g)
        return l

    layer.alpha_composite(arm_layer(["#C9342B", "#A92720", "#E3502B", "#7C201C", "#D65A2C"], 48, 48, 78, (26, 50), (8, 13), glow="#E3502B"))
    layer.alpha_composite(arm_layer(["#F2C04E", "#F6D778", "#F08A2A", "#FFE28A", "#E8A23A"], 36, 22, 60, (20, 42), (7, 11), glow="#F2C04E"))
    layer.alpha_composite(arm_layer(["#27479B", "#345BA8", "#2B7A78"], 18, 50, 82, (18, 34), (5, 8), glow=None))
    d = ImageDraw.Draw(layer)
    d.ellipse((cx - 20, cy - 20, cx + 20, cy + 20), fill=hx("#5A1B10", 255), outline=hx("#F6D778", 235), width=5)
    d.ellipse((cx - 10, cy - 10, cx + 10, cy + 10), fill=hx("#F2C04E", 245))
    d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=hx("#FFF0BE", 245))
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    dist = np.hypot(xs - cx, ys - cy)
    arr = np.asarray(layer, dtype=np.float32).copy()
    arr[..., 3] *= np.clip((96.0 - dist) / 2.0 + 0.5, 0, 1)
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").resize((256, 256), Image.LANCZOS)


def make_frenzy_front():
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.line([(200, 222), (176, 248), (190, 272)], fill=hx("#F08A2A", 150), width=16, joint="curve")
    gd.line([(210, 340), (180, 310), (192, 286)], fill=hx("#E3502B", 145), width=14, joint="curve")
    gd.line([(318, 260), (350, 262)], fill=hx("#F6D778", 160), width=18)
    gl = gl.filter(ImageFilter.GaussianBlur(8))
    layer.alpha_composite(gl)
    draw_card_icon(d, 126, 232, 74, 98, -14, hx("#C9342B", 255), hx("#2B120E", 255), hx("#FFD07A", 235))
    d.polygon([(115, 276), (128, 278), (122, 302)], fill=hx("#C9342B", 255))
    draw_card_icon(d, 138, 318, 74, 98, 10, hx("#E3AE3C", 255), hx("#2B120E", 255), hx("#27479B", 235))
    d.polygon([(150, 356), (164, 352), (160, 382)], fill=hx("#F2C04E", 255))
    gl2 = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gd2 = ImageDraw.Draw(gl2)
    gd2.rectangle((334, 202, 442, 322), fill=hx("#FFD27A", 110))
    gl2 = gl2.filter(ImageFilter.GaussianBlur(15))
    layer.alpha_composite(gl2)
    fx0, fy0, fx1, fy1 = 348, 216, 430, 316
    d.rounded_rectangle((fx0 + 5, fy0 + 7, fx1 + 5, fy1 + 7), radius=8, fill=hx("#1A0A07", 120))
    d.rounded_rectangle((fx0, fy0, fx1, fy1), radius=9, fill=hx("#E8B24A", 255), outline=hx("#3B1D12", 255), width=5)
    ix0, iy0, ix1, iy1 = fx0 + 13, fy0 + 13, fx1 - 13, fy1 - 13
    d.rectangle((ix0, iy0, ix1, iy1), fill=hx("#27479B", 255))
    rng = random.Random(909)
    for _ in range(26):
        px = rng.uniform(ix0 + 4, ix1 - 4)
        py = rng.uniform(iy0 + 4, iy1 - 4)
        col = hx(rng.choice(["#F2C04E", "#F08A2A", "#C9342B", "#2B7A78", "#F6D778", "#16295A"]), rng.randint(190, 245))
        draw_dab(d, px, py, rng.uniform(7, 15), rng.uniform(3, 5.5), rng.uniform(0, math.pi), col,
                 curve=rng.uniform(-1.4, 1.4))
    sx, sy = (ix0 + ix1) / 2, (iy0 + iy1) / 2
    d.ellipse((sx - 15, sy - 15, sx + 15, sy + 15), fill=hx("#5A1B10", 255), outline=hx("#F6D778", 245), width=4)
    d.ellipse((sx - 7, sy - 7, sx + 7, sy + 7), fill=hx("#F2C04E", 255))
    d.arc((fx0 + 3, fy0 + 3, fx1 - 3, fy1 - 3), 200, 260, fill=hx("#FFF0BE", 200), width=4)
    return layer.resize((256, 256), Image.LANCZOS)


def make_frenzy_glow():
    layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.rectangle((332, 200, 448, 334), outline=hx("#FFD27A", 100), width=14)
    gd.ellipse((252 - 94, 256 - 94, 252 + 94, 256 + 94), outline=hx("#FFB04A", 90), width=14)
    rng = random.Random(404)
    for _ in range(18):
        a = rng.uniform(0, math.tau)
        rr = rng.uniform(96, 132)
        px, py = 252 + math.cos(a) * rr, 256 + math.sin(a) * rr
        rad = rng.uniform(3, 7)
        gd.ellipse((px - rad, py - rad, px + rad, py + rad), fill=hx("#FFE6A0", 170))
    gl = gl.filter(ImageFilter.GaussianBlur(10))
    layer.alpha_composite(gl)
    return layer.resize((256, 256), Image.LANCZOS)


def make_flash():
    S = 512
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gl = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    gd = ImageDraw.Draw(gl)
    rng = random.Random(606)
    for i in range(34):
        t = i / 33.0
        x = 80 + t * 352
        y = 400 - t * 290 + rng.uniform(-28, 28)
        ang = math.radians(-38 + rng.uniform(-16, 16))
        ln = rng.uniform(50, 130)
        wd = rng.uniform(7, 16)
        col = hx(rng.choice(["#FFE9A8", "#F6C64E", "#FFF6D8", "#DCEBFF", "#FF8A4A", "#F08A2A"]),
                rng.randint(120, 215))
        p1 = (x - math.cos(ang) * ln / 2, y - math.sin(ang) * ln / 2)
        p2 = (x + math.cos(ang) * ln / 2, y + math.sin(ang) * ln / 2)
        d.line([p1, p2], fill=col, width=int(wd))
        gd.line([p1, p2], fill=hx("#FFD27A", 95), width=int(wd) + 12)
    cx = cy = S // 2
    rr = 190
    diamond = [(cx, cy - rr), (cx + rr, cy), (cx, cy + rr), (cx - rr, cy)]
    d.line(diamond + [diamond[0]], fill=hx("#FFF2C8", 210), width=8, joint="curve")
    d.line([(cx, cy - 160), (cx + 160, cy), (cx, cy + 160), (cx - 160, cy), (cx, cy - 160)],
           fill=hx("#BBD4FF", 150), width=4, joint="curve")
    gl = gl.filter(ImageFilter.GaussianBlur(14))
    gl.alpha_composite(im)
    return gl.resize((256, 256), Image.LANCZOS)


def main():
    os.makedirs(OUT, exist_ok=True)
    for state in ("rational", "frenzy"):
        os.makedirs(os.path.join(RES, state), exist_ok=True)
    print("generating palette button V2 assets...")
    rat = {
        "board": make_rational_board(),
        "spin": make_rational_spin(),
        "front": make_rational_front(),
        "glow": make_rational_glow(),
    }
    fren = {
        "board": make_frenzy_board(),
        "spin": make_frenzy_spin(),
        "front": make_frenzy_front(),
        "glow": make_frenzy_glow(),
    }
    for state, dct in (("rational", rat), ("frenzy", fren)):
        for old in ("back.png", "ring1.png", "ring2.png", "palette.png"):
            p = os.path.join(RES, state, old)
            if os.path.exists(p):
                os.remove(p)
        for k, im in dct.items():
            im.save(os.path.join(RES, state, k + ".png"))
    flash = make_flash()
    flash.save(os.path.join(RES, "transition_flash.png"))

    try:
        ft = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 28)
        fm = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 20)
        fs = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 17)
    except Exception:
        ft = fm = fs = ImageFont.load_default()

    def compose(blend=0.0, ar=0.0, af=0.0, fl=0.0, flang=0.0, glow_on=True, size=256):
        out = Image.new("RGBA", (256, 256), (0, 0, 0, 0))

        def stack(d, angle, alpha):
            img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
            for key, rot in (("board", 0), ("spin", angle), ("front", 0)):
                layer = d[key]
                if rot:
                    layer = layer.rotate(rot, resample=Image.BICUBIC)
                if alpha < 0.999:
                    arr = np.asarray(layer, dtype=np.float32).copy()
                    arr[..., 3] *= alpha
                    layer = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
                img.alpha_composite(layer)
            if glow_on:
                gl = d["glow"]
                if alpha < 0.999:
                    arr = np.asarray(gl, dtype=np.float32).copy()
                    arr[..., 3] *= alpha
                    gl = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
                img.alpha_composite(gl)
            return img
        if blend < 0.998:
            out.alpha_composite(stack(rat, ar, 1.0))
        if blend > 0.002:
            out.alpha_composite(stack(fren, af, blend))
        if fl > 0.01:
            f = flash.copy()
            arr = np.asarray(f, dtype=np.float32).copy()
            arr[..., 3] *= min(1.0, fl)
            f = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").rotate(flang, resample=Image.BICUBIC)
            b = np.asarray(out, dtype=np.float32)
            fa = np.asarray(f, dtype=np.float32)
            b[..., :3] = np.clip(b[..., :3] + fa[..., :3] * (fa[..., 3:4] / 255.0), 0, 255)
            out = Image.fromarray(b.astype(np.uint8), "RGBA")
        return out if size == 256 else out.resize((size, size), Image.LANCZOS)

    bg = Image.new("RGB", (1180, 780), (35, 36, 44))
    d = ImageDraw.Draw(bg)
    d.text((30, 22), "调色盘按钮 V2 · 画家调色盘轮廓 + 双卡→调和→结果（无文字）", font=ft, fill=(242, 234, 216))
    d.text((30, 62), "理性：蓝图盘 + 黄铜十二齿计算拨盘 + 两张卡进一张卡出 / 狂热：厚涂旋涡 + 两张染色卡融成金框小画",
           font=fs, fill=(166, 168, 184))
    ar, af = 20.0, -25.0
    items = [("理性 · 可用", compose(0.0, ar, af, glow_on=True), None),
             ("理性 · 禁用", compose(0.0, ar, af, glow_on=False), 0.6),
             ("狂热 · 可用", compose(1.0, ar, af, glow_on=True), None),
             ("狂热 · 禁用", compose(1.0, ar, af, glow_on=False), 0.6)]
    for i, (label, img, dimv) in enumerate(items):
        x = 34 + i * 285
        d.rounded_rectangle((x, 110, x + 256, 366), radius=18, fill=(52, 54, 68))
        if dimv is not None:
            arr = np.asarray(img, dtype=np.float32).copy()
            lum = arr[..., :3].mean(axis=2, keepdims=True)
            arr[..., :3] = lum * 0.78 + 18
            arr[..., 3] *= dimv
            img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
        bg.paste(img, (x, 110), img)
        d.text((x + 4, 376), label, font=fm, fill=(228, 218, 196))
    d.text((30, 438), "状态切换过程（交叉溶解 + 斜向笔触/金框闪光）", font=fm, fill=(228, 218, 196))
    for i, t in enumerate((0.15, 0.35, 0.55, 0.75, 0.92)):
        sm = t * t * (3 - 2 * t)
        fl = (1.0 - t) ** 1.3
        im = compose(sm, ar + t * 80, af + t * 150, fl, 25 * t, glow_on=True, size=180)
        x = 34 + i * 225
        d.rounded_rectangle((x, 480, x + 180, 660), radius=14, fill=(52, 54, 68))
        bg.paste(im, (x, 480), im)
        d.text((x + 4, 666), "t=%.2f" % t, font=fs, fill=(200, 202, 216))
    d.text((30, 712), "输出：rational/{board,spin,front,glow}.png + frenzy/{board,spin,front,glow}.png + transition_flash.png",
           font=fs, fill=(150, 152, 168))
    bg.save(os.path.join(OUT, "preview_states.png"))

    frames = []
    fps = 15
    total = 64
    for f in range(total):
        ts = f / fps
        if ts < 0.8:
            blend, fl = 0.0, 0.0
        elif ts < 1.6:
            p = (ts - 0.8) / 0.8
            blend, fl = p * p * (3 - 2 * p), (1 - p) ** 1.3
        elif ts < 2.4:
            blend, fl = 1.0, 0.0
        elif ts < 3.2:
            p = (ts - 2.4) / 0.8
            blend, fl = 1.0 - p * p * (3 - 2 * p), (1 - p) ** 1.3
        else:
            blend, fl = 0.0, 0.0
        im = compose(blend, ar + ts * 14, af - ts * 65, fl, ts * 90, glow_on=True, size=160)
        fr = Image.new("RGB", (190, 190), (32, 33, 41))
        fr.paste(im, (15, 15), im)
        frames.append(fr)
    frames[0].save(os.path.join(OUT, "palette_button_preview.gif"), save_all=True,
                   append_images=frames[1:], duration=int(1000 / fps), loop=0, optimize=True)
    print("done ->", RES)


if __name__ == "__main__":
    main()
