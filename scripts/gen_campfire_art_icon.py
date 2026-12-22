#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成休息处「收录名画」选项图标（256x256 RGBA，内容范围对齐原版营火按钮约 221x144）。

深蓝厚涂底 + 金色画框 + 梵高《向日葵》画中画，右侧带调色盘与画笔点缀。
输出：src/main/resources/fangaoResources/images/ui/campfire_art.png
      art/ui/campfire_art_preview.png
运行：python scripts/gen_campfire_art_icon.py
"""
import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "ui", "campfire_art.png")
PREVIEW = os.path.join(ROOT, "art", "ui", "campfire_art_preview.png")
ART = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cards", "Sunflowers_p.png")

S = 1024  # 4x 超采样
# 原版营火图标内容区域：256 坐标中的 (17,59)-(238,203)
BX0, BY0, BX1, BY1 = 17 * 4, 59 * 4, 238 * 4, 203 * 4


def le(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def main():
    rng = random.Random(20261222)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    # 深蓝厚涂底板（圆角矩形，略不规则）
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle((BX0, BY0, BX1, BY1), radius=42, fill=255)

    grad = Image.new("RGB", (S, S), (0, 0, 0))
    gp = grad.load()
    top = (32, 54, 108)
    bot = (13, 23, 52)
    for y in range(BY0, BY1):
        c = le(top, bot, (y - BY0) / float(BY1 - BY0))
        for x in range(BX0, BX1):
            gp[x, y] = c
    base = grad.convert("RGBA")
    base.putalpha(mask)
    img = Image.alpha_composite(img, base)

    # 画面笔触：短促厚涂（蓝 / 金 / 赭）
    strokes = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    sd = ImageDraw.Draw(strokes)
    cols = [(42, 66, 126), (24, 38, 78), (202, 154, 56), (58, 82, 140), (18, 28, 58)]
    for _ in range(150):
        x = rng.randint(BX0 + 8, BX1 - 8)
        y = rng.randint(BY0 + 8, BY1 - 8)
        ln = rng.randint(36, 130)
        ang = rng.uniform(-0.65, 0.65)
        w = rng.randint(8, 22)
        c = rng.choice(cols)
        x2 = x + math.cos(ang) * ln
        y2 = y + math.sin(ang) * ln
        sd.line((x, y, x2, y2), fill=c + (rng.randint(50, 105),), width=w)
        sd.ellipse((x2 - w // 2, y2 - w // 2, x2 + w // 2, y2 + w // 2), fill=c + (70,))
    strokes.putalpha(Image.composite(strokes.getchannel("A"), Image.new("L", (S, S), 0), mask))
    img = Image.alpha_composite(img, strokes)

    # 画框外投影
    fx0, fy0, fx1, fy1 = 212, 300, 824, 762
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((fx0 + 8, fy0 + 12, fx1 + 8, fy1 + 12),
                                             radius=22, fill=(4, 8, 18, 190))
    shadow = shadow.filter(ImageFilter.GaussianBlur(10))
    img = Image.alpha_composite(img, shadow)

    # 金色画框（深棕外沿 + 金色立体层 + 暖色高光）
    frame = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    fd = ImageDraw.Draw(frame)
    fd.rounded_rectangle((fx0 - 18, fy0 - 18, fx1 + 18, fy1 + 18), radius=30,
                         fill=(52, 32, 14, 255))
    fd.rounded_rectangle((fx0 - 10, fy0 - 10, fx1 + 10, fy1 + 10), radius=24,
                         fill=(188, 138, 42, 255))
    fd.rounded_rectangle((fx0 - 10, fy0 - 10, fx1 + 10, fy1 + 10), radius=24,
                         outline=(246, 208, 104, 230), width=7)
    fd.rounded_rectangle((fx0, fy0, fx1, fy1), radius=16, outline=(74, 44, 16, 255), width=10)
    # 四角装饰
    for cx, cy in [(fx0 + 8, fy0 + 8), (fx1 - 8, fy0 + 8),
                   (fx0 + 8, fy1 - 8), (fx1 - 8, fy1 - 8)]:
        fd.ellipse((cx - 15, cy - 15, cx + 15, cy + 15), fill=(248, 212, 112, 255),
                   outline=(78, 46, 16, 255), width=5)
    img = Image.alpha_composite(img, frame)

    # 画中画：梵高《向日葵》
    art = Image.open(ART).convert("RGB")
    aw, ah = art.size  # 500x380
    tw, th = fx1 - fx0 - 16, fy1 - fy0 - 16
    target_ratio = tw / float(th)
    src_ratio = aw / float(ah)
    if src_ratio > target_ratio:
        cw = int(ah * target_ratio)
        art = art.crop(((aw - cw) // 2, 0, (aw + cw) // 2, ah))
    else:
        ch = int(aw / target_ratio)
        art = art.crop((0, (ah - ch) // 2, aw, (ah + ch) // 2))
    art = art.resize((tw, th), Image.LANCZOS).convert("RGBA")
    # 画布暗角
    vig = Image.new("L", (tw, th), 0)
    vd = ImageDraw.Draw(vig)
    vd.ellipse((-40, -30, tw + 40, th + 30), fill=255)
    vig = vig.filter(ImageFilter.GaussianBlur(18))
    dark = Image.new("RGBA", (tw, th), (12, 10, 18, 255))
    art = Image.composite(art, dark, vig)
    img.alpha_composite(art, (fx0 + 8, fy0 + 8))

    # 右下角小调色盘 + 画笔（少量点缀，避免小尺寸下杂乱）
    deco = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    dd = ImageDraw.Draw(deco)
    # 画笔：斜向穿过右下角
    dd.line((690, 742, 808, 662), fill=(86, 52, 24, 255), width=20)
    dd.line((690, 742, 808, 662), fill=(214, 166, 78, 235), width=7)
    dd.ellipse((668, 732, 708, 772), fill=(46, 28, 16, 255))
    dd.ellipse((676, 740, 700, 764), fill=(230, 188, 96, 255))
    # 调色盘
    dd.ellipse((660, 694, 806, 806), fill=(112, 72, 34, 255), outline=(44, 26, 14, 255), width=8)
    dd.ellipse((684, 706, 788, 778), fill=(226, 196, 128, 255))
    for cx, cy, c in [(702, 726, (206, 48, 34)), (738, 714, (244, 192, 48)),
                      (772, 738, (42, 82, 182)), (726, 756, (54, 146, 108)),
                      (764, 766, (242, 126, 40))]:
        dd.ellipse((cx - 12, cy - 12, cx + 12, cy + 12), fill=c + (255,),
                   outline=(66, 40, 18, 220), width=3)
    img = Image.alpha_composite(img, deco)

    # 厚描边：深棕外框 + 金线内沿（匹配营火图标的手绘边框）
    bd = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bdraw = ImageDraw.Draw(bd)
    bdraw.rounded_rectangle((BX0, BY0, BX1, BY1), radius=42,
                            outline=(42, 25, 13, 255), width=22)
    bdraw.rounded_rectangle((BX0 + 18, BY0 + 18, BX1 - 18, BY1 - 18), radius=30,
                            outline=(218, 168, 66, 190), width=6)
    # 压回底板圆角外沿，避免边框超出
    bd.putalpha(Image.composite(bd.getchannel("A"), Image.new("L", (S, S), 0), mask))
    img = Image.alpha_composite(img, bd)

    out_raw = img.resize((256, 256), Image.LANCZOS)
    # 裁剪实际内容并严格收进原版营火图标内容区域 (17,59)-(238,203)，避免外扩几像素显大
    bbox = out_raw.getbbox()
    obj = out_raw.crop(bbox)
    max_w, max_h = 221, 144
    sfit = min(max_w / float(obj.width), max_h / float(obj.height))
    nw, nh = max(1, int(round(obj.width * sfit))), max(1, int(round(obj.height * sfit)))
    obj = obj.resize((nw, nh), Image.LANCZOS)
    out = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    out.alpha_composite(obj, ((256 - nw) // 2, (256 - nh) // 2))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    out.save(OUT)

    prev = Image.new("RGBA", (384, 384), (40, 36, 46, 255))
    big = out.resize((320, 320), Image.LANCZOS)
    prev.alpha_composite(big, (32, 32))
    prev.convert("RGB").save(PREVIEW)
    print("saved", OUT)


if __name__ == "__main__":
    main()
