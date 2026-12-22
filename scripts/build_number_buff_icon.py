#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成「基准号数 X」常驻 Buff 图标：128x128 RGBA（内容 106 居中，匹配现有能力图标规格）。

深蓝黑板底 + 金色十二刻度环 + 金色 X，游戏会在右下角叠加当前 X 数值。
输出：src/main/resources/fangaoResources/images/powers/BaseNumber.png
      art/powers/BaseNumber_preview.png
运行：python scripts/build_number_buff_icon.py
"""
import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "powers", "BaseNumber.png")
ART = os.path.join(ROOT, "art", "powers", "BaseNumber_preview.png")

S = 512  # 超采样绘制


def lerp_color(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def main():
    rng = random.Random(20261222)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    # 圆角底板（深蓝黑板 + 纵向渐变）
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle((22, 22, S - 22, S - 22), radius=78, fill=255)
    grad = Image.new("RGB", (S, S), (0, 0, 0))
    gp = grad.load()
    top = (31, 48, 92)
    bot = (12, 20, 44)
    for y in range(S):
        c = lerp_color(top, bot, y / float(S - 1))
        for x in range(S):
            gp[x, y] = c
    base = grad.convert("RGBA")
    base.putalpha(mask)
    img = Image.alpha_composite(img, base)

    # 厚涂笔触质感（限制在底板内）
    stroke = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    sd = ImageDraw.Draw(stroke)
    for _ in range(95):
        x = rng.randint(30, S - 30)
        y = rng.randint(30, S - 30)
        ln = rng.randint(22, 80)
        ang = rng.uniform(-0.7, 0.7)
        w = rng.randint(3, 9)
        col = rng.choice([(48, 72, 126), (20, 32, 66), (40, 58, 104), (16, 26, 56)])
        x2 = x + math.cos(ang) * ln
        y2 = y + math.sin(ang) * ln
        sd.line((x, y, x2, y2), fill=col + (rng.randint(45, 100),), width=w)
        sd.ellipse((x2 - w // 2, y2 - w // 2, x2 + w // 2, y2 + w // 2), fill=col + (60,))
    stroke.putalpha(Image.composite(stroke.getchannel("A"), Image.new("L", (S, S), 0), mask))
    img = Image.alpha_composite(img, stroke)

    # 金色十二刻度环
    ring = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    rd = ImageDraw.Draw(ring)
    cx = cy = S // 2
    r = 178
    rd.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(196, 145, 44, 235), width=12)
    rd.ellipse((cx - r + 16, cy - r + 16, cx + r - 16, cy + r - 16), outline=(244, 205, 92, 120), width=3)
    for i in range(12):
        a = -math.pi / 2 + i * 2 * math.pi / 12
        r0 = r - 18
        r1 = r + (16 if i % 3 == 0 else 8)
        w = 10 if i % 3 == 0 else 6
        x0, y0 = cx + math.cos(a) * r0, cy + math.sin(a) * r0
        x1, y1 = cx + math.cos(a) * r1, cy + math.sin(a) * r1
        rd.line((x0, y0, x1, y1), fill=(246, 208, 100, 235), width=w)
        if i % 3 == 0:
            rd.ellipse((x1 - 8, y1 - 8, x1 + 8, y1 + 8), fill=(250, 218, 116, 245))
    # 环外暖色光晕
    glow = ring.filter(ImageFilter.GaussianBlur(12))
    img = Image.alpha_composite(img, glow)
    img = Image.alpha_composite(img, ring)

    # 中央金色 X（衬线粗体，深色描边 + 暖色高光）
    font = None
    for fp in ["C:/Windows/Fonts/georgiab.ttf", "C:/Windows/Fonts/constanb.ttf",
               "C:/Windows/Fonts/timesbd.ttf"]:
        if os.path.exists(fp):
            try:
                font = ImageFont.truetype(fp, 250)
                break
            except Exception:
                pass
    tx = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    td = ImageDraw.Draw(tx)
    text = "X"
    bbox = td.textbbox((0, 0), text, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    px = (S - tw) / 2 - bbox[0]
    py = (S - th) / 2 - bbox[1] - 6
    # 阴影
    sh = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(sh).text((px + 7, py + 10), text, font=font, fill=(8, 10, 20, 210))
    sh = sh.filter(ImageFilter.GaussianBlur(4))
    img = Image.alpha_composite(img, sh)
    # 深棕描边
    td.text((px, py), text, font=font, fill=(250, 214, 106, 255),
            stroke_width=16, stroke_fill=(64, 36, 14, 255))
    # 暖橙高光
    hi = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(hi).text((px - 2, py - 3), text, font=font, fill=(255, 236, 160, 150))
    img = Image.alpha_composite(img, tx)
    img = Image.alpha_composite(img, hi)

    # 圆角边框（深棕外沿 + 金线内沿）
    bd = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bdraw = ImageDraw.Draw(bd)
    bdraw.rounded_rectangle((22, 22, S - 22, S - 22), radius=78, outline=(34, 22, 14, 240), width=16)
    bdraw.rounded_rectangle((38, 38, S - 38, S - 38), radius=64, outline=(214, 164, 62, 180), width=5)
    img = Image.alpha_composite(img, bd)

    # 裁剪回圆角并缩到 106 居中，和现有 buff 图标同规格
    inner = img.resize((106, 106), Image.LANCZOS)
    out = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    out.alpha_composite(inner, (11, 11))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    os.makedirs(os.path.dirname(ART), exist_ok=True)
    out.save(OUT)
    # 预览放大版
    prev = Image.new("RGBA", (256, 256), (46, 42, 54, 255))
    big = out.resize((256, 256), Image.LANCZOS)
    prev.alpha_composite(big)
    prev.convert("RGB").save(ART)
    print("saved", OUT)


if __name__ == "__main__":
    main()
