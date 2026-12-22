#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成文森特卡面费用球（卡片左上角能量点）三件套：
  cardui/card_orb.png  512x512（小卡，球心 128,67，直径约 70）
  cardui/big_orb.png   164x164（大图预览，球心 82,82，直径约 116）
  cardui/small_orb.png 20x20（极小图标）
"""
import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy.ndimage import gaussian_filter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES_CARDUI = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cardui")
PREV = os.path.join(ROOT, "art", "card_assets", "previews")

N = 512
C = N // 2
R = 250.0


def hx(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def grain(seed, amp=4.0, sigma=0.7):
    rng = np.random.default_rng(seed)
    return gaussian_filter(rng.normal(0, amp, (N, N)).astype(np.float32), sigma=sigma)


def draw_dab(draw, px, py, length, width, angle, color, curve=0.0, steps=7):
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
        f = 1.0 - abs(i / (len(pts) - 1) - 0.5) * 1.25
        rad = max(1.0, width * (0.35 + 0.65 * f))
        X, Y = C + qx, C + qy
        draw.ellipse((X - rad, Y - rad, X + rad, Y + rad), fill=color)


def make_master():
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    dx, dy = xs - C, ys - C
    dist = np.hypot(dx, dy)
    rng = random.Random(8841)

    # --- inner deep blue disc ---
    d = np.clip(dist / 200.0, 0.0, 1.0)
    inner = np.zeros((N, N, 3), dtype=np.float32)
    stops = [
        (0.0, (38, 68, 124)),
        (0.35, (26, 52, 100)),
        (0.72, (15, 33, 70)),
        (1.0, (8, 18, 42)),
    ]
    for ch in range(3):
        inner[..., ch] = np.interp(d, [s[0] for s in stops], [s[1][ch] for s in stops])
    inner += np.stack([grain(11, 3.0), grain(12, 3.0), grain(13, 3.0)], axis=2)
    # faint painted swirl rings
    theta = np.arctan2(dy, dx)
    swirl = np.sin(theta * 5 + dist * 0.055) * 0.5 + 0.5
    inner += (swirl[..., None] - 0.5) * np.array([6.0, 10.0, 16.0])
    base = np.zeros((N, N, 4), dtype=np.float32)
    base[..., :3] = inner
    base[..., 3] = 255
    disc = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGBA")

    # inner golden spiral + compass star (low contrast, behind number)
    detail = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dd = ImageDraw.Draw(detail)
    pts = []
    for i in range(120):
        th = i / 119 * math.pi * 2.8
        rr = 12.0 * math.exp(0.105 * th)
        if rr > 145:
            break
        pts.append((C + math.cos(th) * rr, C + math.sin(th) * rr))
    if len(pts) > 1:
        dd.line(pts, fill=hx("#E9C76A", 115), width=5, joint="curve")
    # 12 subtle radial ticks near r=160..178 (echo of rational orb 12 ticks)
    for i in range(12):
        a = i / 12 * math.tau - math.pi / 2
        r0 = 158 if i % 3 else 150
        r1 = 180
        dd.line([(C + math.cos(a) * r0, C + math.sin(a) * r0),
                 (C + math.cos(a) * r1, C + math.sin(a) * r1)],
                fill=hx("#E9C76A", 125 if i % 3 == 0 else 80), width=3)
    disc.alpha_composite(detail)

    # --- painterly rim (sunflower / impasto ring) ---
    rim = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dbase = np.zeros((N, N, 4), dtype=np.float32)
    dbase[..., :3] = np.array([68, 27, 20], dtype=np.float32)
    dbase[..., 3] = 255
    rim.alpha_composite(Image.fromarray(dbase.astype(np.uint8), "RGBA"))
    rdraw = ImageDraw.Draw(rim)
    palette = ["#C9342B", "#A92720", "#E3502B", "#F08A2A", "#F2C04E", "#F6D778",
               "#7C201C", "#D65A2C", "#27479B", "#2B7A78", "#B33A24", "#4B2118"]
    for i in range(340):
        a = rng.uniform(0, math.tau)
        rr = rng.uniform(198, 235)
        px, py = math.cos(a) * rr, math.sin(a) * rr
        tangent = a + math.pi / 2 + rng.uniform(-0.55, 0.55) + 0.25 * math.sin(a * 8)
        col = hx(rng.choice(palette), rng.randint(175, 245))
        ln = rng.uniform(16, 36)
        wd = rng.uniform(5.5, 10.5)
        cv = rng.uniform(-1.2, 1.2)
        draw_dab(rdraw, px + 2.0, py + 2.5, ln, wd * 0.95, tangent + 0.03, hx("#1A0A07", 95), curve=cv)
        draw_dab(rdraw, px, py, ln, wd, tangent, col, curve=cv)
        if rng.random() < 0.42:
            draw_dab(rdraw, px - 1.3, py - 1.6, ln * 0.62, wd * 0.4, tangent, hx("#FFE6A0", 170), curve=cv)
    # clip rim to annulus 190..240
    arr = np.asarray(rim, dtype=np.float32).copy()
    mask = np.clip((240.0 - dist) / 2.0 + 0.5, 0, 1) * np.clip((dist - 190.0) / 2.0 + 0.5, 0, 1)
    arr[..., 3] *= mask
    rim = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")

    out = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    # disc clipped to r<198
    darr = np.asarray(disc, dtype=np.float32).copy()
    dmask = np.clip((197.0 - dist) / 2.0 + 0.5, 0, 1)
    darr[..., 3] *= dmask
    disc = Image.fromarray(np.clip(darr, 0, 255).astype(np.uint8), "RGBA")
    out.alpha_composite(disc)
    out.alpha_composite(rim)

    od = ImageDraw.Draw(out)
    # outer dark contour (hand painted)
    for i in range(240):
        a = i / 240 * math.tau
        rr = 241.5 + math.sin(a * 19) * 1.2
        px, py = math.cos(a) * rr, math.sin(a) * rr
        draw_dab(od, px, py, 8.5, 5.4, a + math.pi / 2, hx("#0C0A12", 255))
    # gold inner bezel + shadow line
    od.ellipse((C - 192, C - 192, C + 192, C + 192), outline=hx("#1B120F", 235), width=12)
    od.ellipse((C - 190, C - 190, C + 190, C + 190), outline=hx("#E9C76A", 240), width=7)
    od.ellipse((C - 187, C - 187, C + 187, C + 187), outline=hx("#FFF0BE", 120), width=2)
    # top-left glint
    gl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.arc((C - 220, C - 220, C + 220, C + 220), start=198, end=242, fill=hx("#FFE9B0", 165), width=10)
    gl = gl.filter(ImageFilter.GaussianBlur(5))
    out.alpha_composite(gl)

    # circular alpha mask with slight painterly edge irregularity
    edge_noise = (np.sin(np.arctan2(dy, dx) * 13) * 1.4 + np.sin(np.arctan2(dy, dx) * 29) * 0.8)
    alpha = np.clip((249.0 + edge_noise - dist) / 2.2 + 0.5, 0, 1)
    arr = np.asarray(out, dtype=np.float32).copy()
    arr[..., 3] *= alpha
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")


def main():
    os.makedirs(RES_CARDUI, exist_ok=True)
    os.makedirs(PREV, exist_ok=True)
    master = make_master()

    # card_orb.png: 512 canvas, orb centered (128,67), diameter 72
    card = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    orb70 = master.resize((72, 72), Image.LANCZOS)
    card.alpha_composite(orb70, (128 - 36, 67 - 36))
    card.save(os.path.join(RES_CARDUI, "card_orb.png"))

    # big_orb.png: 164 canvas, orb centered (82,82), diameter 118
    big = Image.new("RGBA", (164, 164), (0, 0, 0, 0))
    orb118 = master.resize((118, 118), Image.LANCZOS)
    big.alpha_composite(orb118, (82 - 59, 82 - 59))
    big.save(os.path.join(RES_CARDUI, "big_orb.png"))

    # small_orb.png: 20x20
    small = master.resize((20, 20), Image.LANCZOS)
    small.save(os.path.join(RES_CARDUI, "small_orb.png"))

    # preview sheet
    bg = Image.new("RGBA", (1080, 430), (22, 23, 30, 255))
    d = ImageDraw.Draw(bg)
    try:
        ft = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 26)
        fm = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 19)
        fs = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 16)
    except Exception:
        ft = fm = fs = ImageFont.load_default()
    d.text((26, 16), "文森特卡面费用球（自定义能量点）", font=ft, fill=(242, 234, 216))
    # mock card crop: red_common bg 512 + orb + number
    bgp = os.path.join(ROOT, "art", "card_assets", "bg", "red_common_512.png")
    mock = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    if os.path.exists(bgp):
        mock.alpha_composite(Image.open(bgp).convert("RGBA"))
    mock.alpha_composite(card)
    d2 = ImageDraw.Draw(mock)
    try:
        nf = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 34)
        d2.text((128, 66), "1", font=nf, anchor="mm", fill=(255, 250, 235, 255),
                stroke_width=3, stroke_fill=(24, 16, 12, 255))
    except Exception:
        pass
    crop = mock.crop((70, 10, 220, 130)).resize((450, 360), Image.LANCZOS)
    bg.alpha_composite(crop, (26, 60))
    # big orb enlarged and actual
    bg.alpha_composite(big.resize((236, 236), Image.LANCZOS), (520, 70))
    bg.alpha_composite(small.resize((80, 80), Image.NEAREST), (800, 150))
    d.text((520, 318), "big_orb / small_orb / 实际 164 / 20", font=fs, fill=(200, 202, 216))
    d.text((26, 398), "左上：模拟卡面（红 Common + 费用球 + 白字 1）", font=fm, fill=(228, 218, 196))
    bg.convert("RGB").save(os.path.join(PREV, "energy_cost_orb_preview.png"))
    print("cost orb assets generated")


if __name__ == "__main__":
    main()
