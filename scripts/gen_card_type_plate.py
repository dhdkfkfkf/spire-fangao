#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成卡牌类型标牌（攻击/技能/能力）的深色描金底板。"""
import os
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "ui", "card_type_plate.png")


def main():
    w, h = 128, 48
    ss = 2
    img = Image.new("RGBA", (w * ss, h * ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = 12 * ss
    # 外层深描边 + 暖金细边 + 深墨棕底
    d.rounded_rectangle((3 * ss, 3 * ss, w * ss - 3 * ss, h * ss - 3 * ss), radius=r,
                        fill=(25, 16, 10, 236), outline=(214, 170, 92, 255), width=2 * ss)
    d.rounded_rectangle((8 * ss, 8 * ss, w * ss - 8 * ss, h * ss - 8 * ss), radius=r - 4 * ss,
                        outline=(255, 224, 152, 90), width=1 * ss)
    img = img.resize((w, h), Image.LANCZOS).filter(ImageFilter.GaussianBlur(0.35))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT, optimize=True)
    print("saved", OUT)


if __name__ == "__main__":
    main()
