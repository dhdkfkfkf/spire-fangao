#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""从已完成的 12 张能力牌卡图中心裁切生成 128x128 Buff 图标（RGBA）。

这些图标用于状态栏的纯显示 Buff（VincentBuffPower）。
同时在 art/powers/power_icons_sheet.png 输出检查拼图。
"""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CARDS = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cards")
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "powers")
ART = os.path.join(ROOT, "art", "powers")

KEYS = [
    "GoldenComposition", "StudioLamp",
    "ConcentricRings", "PigmentPrecipitation", "IgnitionThreshold", "MaterialReuse", "InverseLight",
    "InfiniteFractal", "SelfPortraitEngraving", "LossOfControlResonance", "AxiomEye", "EverBurningStudio",
]


def rounded_mask(size, radius, feather=2):
    big = size * 4
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)
    d.rounded_rectangle((0, 0, big - 1, big - 1), radius=radius * 4, fill=255)
    m = m.resize((size, size), Image.LANCZOS)
    if feather:
        m = m.filter(ImageFilter.GaussianBlur(feather * 0.5))
    return m


def build_icon(key):
    src = os.path.join(CARDS, key + "_p.png")
    if not os.path.exists(src):
        src = os.path.join(CARDS, key + ".png")
    im = Image.open(src).convert("RGB")
    w, h = im.size
    side = min(w, h)
    left = (w - side) // 2
    top = (h - side) // 2
    crop = im.crop((left, top, left + side, top + side)).resize((128, 128), Image.LANCZOS)
    # 轻微暗角，让图标在状态栏上更聚焦
    vignette = Image.new("L", (128, 128), 0)
    vd = ImageDraw.Draw(vignette)
    vd.ellipse((-18, -18, 146, 146), fill=255)
    vignette = vignette.filter(ImageFilter.GaussianBlur(10))
    dark = Image.new("RGB", (128, 128), (18, 16, 24))
    crop = Image.composite(crop, dark, vignette)
    # 深色暖描边 + 圆角透明
    mask = rounded_mask(128, 20, feather=1)
    rgba = crop.convert("RGBA")
    rgba.putalpha(mask)
    border = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    bd = ImageDraw.Draw(border)
    bd.rounded_rectangle((1, 1, 126, 126), radius=20, outline=(34, 22, 14, 235), width=4)
    rgba = Image.alpha_composite(rgba, border)
    # 原版 buff 图标带透明留白；缩小到 106/128 避免状态栏里显大
    inner = rgba.resize((106, 106), Image.LANCZOS)
    padded = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    padded.alpha_composite(inner, (11, 11))
    rgba = padded
    out = os.path.join(OUT, key + ".png")
    rgba.save(out)
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ART, exist_ok=True)
    icons = []
    for k in KEYS:
        p = build_icon(k)
        icons.append((k, Image.open(p).convert("RGBA")))
    # contact sheet
    cols, cell, pad, label_h = 4, 148, 16, 24
    rows = (len(icons) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell + (cols + 1) * pad, rows * (cell + label_h) + (rows + 1) * pad),
                      (40, 36, 46))
    d = ImageDraw.Draw(sheet)
    try:
        f = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 15)
    except Exception:
        f = ImageFont.load_default()
    for i, (k, im) in enumerate(icons):
        r, c = divmod(i, cols)
        x = pad + c * (cell + pad)
        y = pad + r * (cell + label_h + pad)
        sheet.paste(im, (x + (cell - 128) // 2, y + 8), im)
        d.text((x + 4, y + 138), k, font=f, fill=(235, 226, 205))
    sp = os.path.join(ART, "power_icons_sheet.png")
    sheet.save(sp)
    print("saved", len(icons), "power icons ->", OUT)
    print("sheet ->", sp)


if __name__ == "__main__":
    main()
