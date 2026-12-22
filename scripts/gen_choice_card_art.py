#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成号数 +1 / -1 与色相选择卡图，使选择界面与梵高卡牌风格一致。

输出（250x190 与 500x380）：
  cards/NumberUp.png, NumberUp_p.png
  cards/NumberDown.png, NumberDown_p.png
  cards/HueRed.png, HueRed_p.png
  cards/HueYellow.png, HueYellow_p.png
  cards/HueBlue.png, HueBlue_p.png
运行：python scripts/gen_choice_card_art.py
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CARDS = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cards")
PREVIEW = os.path.join(ROOT, "art", "tmp_choice_card_art.jpg")


def paint_symbol(base, symbol, accent, accent_dark):
    """在 500x380 卡图上叠一个厚涂风格的大号 +1 / -1。"""
    W, H = base.size
    mask = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(mask)
    font = None
    for fp in ["C:/Windows/Fonts/georgiab.ttf", "C:/Windows/Fonts/constanb.ttf",
               "C:/Windows/Fonts/msyhbd.ttc"]:
        if os.path.exists(fp):
            try:
                font = ImageFont.truetype(fp, 190)
                break
            except Exception:
                pass
    bbox = d.textbbox((0, 0), symbol, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    px = (W - tw) / 2 - bbox[0]
    py = (H - th) / 2 - bbox[1] - 4
    # 深色衬底：压暗符号后方，保证在繁杂画面上清晰
    shade = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shade)
    sd.rounded_rectangle((px + bbox[0] - 42, py + bbox[1] - 26,
                          px + bbox[2] + 42, py + bbox[3] + 30),
                         radius=34, fill=(10, 16, 38, 118))
    shade = shade.filter(ImageFilter.GaussianBlur(10))
    img = Image.alpha_composite(base.convert("RGBA"), shade)

    # 阴影
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).text((px + 8, py + 10), symbol, font=font,
                                fill=(8, 10, 20, 220), stroke_width=14, stroke_fill=(8, 10, 20, 180))
    shadow = shadow.filter(ImageFilter.GaussianBlur(4))
    img = Image.alpha_composite(img, shadow)

    # 描边 + 金色主体
    top = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(top).text((px, py), symbol, font=font, fill=accent + (255,),
                             stroke_width=16, stroke_fill=accent_dark + (255,))
    img = Image.alpha_composite(img, top)

    # 油画笔触高光：只在字形 mask 内叠一些短笔触
    glyph_mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(glyph_mask).text((px, py), symbol, font=font, fill=255,
                                    stroke_width=10, stroke_fill=255)
    rng = np.random.default_rng(20261222)
    arr = np.asarray(img).astype(np.float32)
    gm = np.asarray(glyph_mask).astype(np.float32) / 255.0
    noise = rng.normal(0, 10.0, (H, W, 1)).astype(np.float32)
    highlight = np.clip((arr[..., :3].mean(axis=2, keepdims=True) - 120.0) / 130.0, 0, 1)
    arr[..., :3] = np.clip(arr[..., :3] + (noise + highlight * 18.0) * gm[..., None], 0, 255)
    return Image.fromarray(arr.astype(np.uint8), "RGBA")


def save_pair(name, im500):
    im500 = im500.convert("RGB").resize((500, 380), Image.LANCZOS)
    im500.save(os.path.join(CARDS, name + "_p.png"))
    im500.resize((250, 190), Image.LANCZOS).save(os.path.join(CARDS, name + ".png"))
    return name


def main():
    base = Image.open(os.path.join(CARDS, "BaseCalibration_p.png")).convert("RGB")
    up = paint_symbol(base, "+1", (248, 202, 74), (58, 33, 14))
    down = paint_symbol(base, "-1", (244, 176, 72), (58, 33, 14))
    outs = [
        save_pair("NumberUp", up),
        save_pair("NumberDown", down),
    ]
    # 色相选择：使用对应的梵高画作卡图
    for name, src in [("HueRed", "RedVineyard"), ("HueYellow", "Sunflowers"), ("HueBlue", "TheStarryNight")]:
        s_p = os.path.join(CARDS, src + "_p.png")
        s = os.path.join(CARDS, src + ".png")
        if os.path.exists(s_p):
            Image.open(s_p).convert("RGB").save(os.path.join(CARDS, name + "_p.png"))
        else:
            Image.open(s).convert("RGB").resize((500, 380), Image.LANCZOS).save(os.path.join(CARDS, name + "_p.png"))
        Image.open(os.path.join(CARDS, name + "_p.png")).resize((250, 190), Image.LANCZOS).save(os.path.join(CARDS, name + ".png"))
        outs.append(name)

    sheet = Image.new("RGB", (5 * 260, 230), (40, 36, 46))
    d = ImageDraw.Draw(sheet)
    for i, n in enumerate(outs):
        im = Image.open(os.path.join(CARDS, n + ".png")).convert("RGB")
        sheet.paste(im, (i * 260 + 5, 5))
        d.text((i * 260 + 6, 202), n, fill=(235, 226, 205))
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    sheet.save(PREVIEW, quality=92)
    print("saved choice card art ->", CARDS)
    print("preview ->", PREVIEW)


if __name__ == "__main__":
    main()
