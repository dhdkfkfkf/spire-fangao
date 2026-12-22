#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把 MOSS 生成的遗物原图抠成透明背景图标，并输出 128 图标 / 128 描边 / 256 备用图；处理事件插画。

运行：E:/ComfyUI/python_embeded/python.exe scripts/process_relic_event_art.py
"""
import os
import sys
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW_RELICS = os.path.join(ROOT, "art", "relics", "raw")
RAW_EVENTS = os.path.join(ROOT, "art", "events", "raw")
OUT_RELICS = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "relics")
OUT_EVENTS = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "events")
ART_RELICS = os.path.join(ROOT, "art", "relics")

KEYS = ["GoldenRuler", "BrokenCompass", "WashJar", "RangingMonocle", "SaintRemyEasel", "StarryPaletteBox"]


def cutout(path):
    """GrabCut 抠出主体，返回 RGBA（原始分辨率）。"""
    bgr = cv2.imread(path, cv2.IMREAD_COLOR)
    h, w = bgr.shape[:2]
    scale = 512.0 / max(h, w)
    small = cv2.resize(bgr, (int(round(w * scale)), int(round(h * scale))), interpolation=cv2.INTER_AREA)
    sh, sw = small.shape[:2]
    mask = np.zeros((sh, sw), np.uint8)
    bgd = np.zeros((1, 65), np.float64)
    fgd = np.zeros((1, 65), np.float64)
    rect = (int(sw * 0.06), int(sh * 0.06), int(sw * 0.88), int(sh * 0.88))
    cv2.grabCut(small, mask, rect, bgd, fgd, 6, cv2.GC_INIT_WITH_RECT)
    fg = np.where((mask == 1) | (mask == 3), 255, 0).astype(np.uint8)
    # 形态学清理
    k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
    fg = cv2.morphologyEx(fg, cv2.MORPH_CLOSE, k, iterations=2)
    fg = cv2.morphologyEx(fg, cv2.MORPH_OPEN, k, iterations=1)
    # 保留较大的连通域（避免背景杂点；允许主体分裂成 2-3 块）
    n, labels, stats, _ = cv2.connectedComponentsWithStats(fg, 8)
    keep = np.zeros_like(fg)
    if n > 1:
        areas = [(stats[i, cv2.CC_STAT_AREA], i) for i in range(1, n)]
        areas.sort(reverse=True)
        max_area = areas[0][0]
        for area, idx in areas:
            if area >= max_area * 0.06 and area >= 60:
                keep[labels == idx] = 255
    # 填洞
    cnts, _ = cv2.findContours(keep, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    filled = np.zeros_like(keep)
    cv2.drawContours(filled, cnts, -1, 255, -1)
    # 回到原分辨率并羽化 1px
    alpha_big = cv2.resize(filled, (w, h), interpolation=cv2.INTER_LINEAR)
    alpha_big = cv2.GaussianBlur(alpha_big, (0, 0), 0.8)
    rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB)
    rgba = np.dstack([rgb, alpha_big])
    return Image.fromarray(rgba, "RGBA")


def square_icon(rgba, size=128, margin_ratio=0.06):
    bbox = rgba.getbbox()
    if bbox is None:
        raise RuntimeError("empty cutout")
    obj = rgba.crop(bbox)
    target = int(round(size * (1.0 - margin_ratio * 2)))
    s = min(target / obj.width, target / obj.height)
    nw, nh = max(1, int(round(obj.width * s))), max(1, int(round(obj.height * s)))
    obj = obj.resize((nw, nh), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.alpha_composite(obj, ((size - nw) // 2, (size - nh) // 2))
    return canvas


def white_outline(icon):
    a = icon.getchannel("A")
    # 轻微膨胀使描边更清楚
    a = a.filter(ImageFilter.MaxFilter(3))
    white = Image.new("RGBA", icon.size, (255, 255, 255, 0))
    white.putalpha(a)
    return white


def glow(icon, size=256, color=(255, 201, 92)):
    a = icon.getchannel("A").resize((size, size), Image.LANCZOS).filter(ImageFilter.GaussianBlur(size * 0.055))
    layer = Image.new("RGBA", (size, size), color + (0,))
    layer.putalpha(a)
    base = icon.resize((size, size), Image.LANCZOS)
    return Image.alpha_composite(layer, base)


def process_relics():
    os.makedirs(OUT_RELICS, exist_ok=True)
    os.makedirs(ART_RELICS, exist_ok=True)
    icons = []
    for key in KEYS:
        src = os.path.join(RAW_RELICS, key + ".png")
        if not os.path.exists(src):
            print("missing raw", key, flush=True)
            continue
        rgba = cutout(src)
        icon128 = square_icon(rgba, 128, 0.27)
        icon128.save(os.path.join(OUT_RELICS, key + ".png"))
        white_outline(icon128).save(os.path.join(OUT_RELICS, key + "Outline.png"))
        icon256 = square_icon(rgba, 256, 0.27)
        icon256.save(os.path.join(OUT_RELICS, key + "_256.png"))
        white_outline(icon256).save(os.path.join(OUT_RELICS, key + "Outline_256.png"))
        glow(icon256, 256).save(os.path.join(OUT_RELICS, key + "Glow_256.png"))
        icons.append((key, icon128))
        print("processed relic", key, flush=True)
    if icons:
        cols, cell, pad, label_h = 3, 148, 16, 24
        rows = (len(icons) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * cell + (cols + 1) * pad, rows * (cell + label_h) + (rows + 1) * pad),
                          (38, 34, 42))
        d = ImageDraw.Draw(sheet)
        try:
            f = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 15)
        except Exception:
            f = ImageFont.load_default()
        for i, (k, im) in enumerate(icons):
            r, c = divmod(i, cols)
            x = pad + c * (cell + pad)
            y = pad + r * (cell + label_h + pad)
            d.rounded_rectangle((x + 6, y + 4, x + 134, y + 132), radius=12, fill=(58, 52, 64))
            sheet.paste(im, (x + 6, y + 4), im)
            d.text((x + 4, y + 138), k, font=f, fill=(235, 226, 205))
        sp = os.path.join(ART_RELICS, "relic_icons_sheet.png")
        sheet.save(sp)
        print("sheet ->", sp, flush=True)


def process_event():
    src = os.path.join(RAW_EVENTS, "yellow_house_manuscript.png")
    if not os.path.exists(src):
        print("missing raw event", flush=True)
        return
    os.makedirs(OUT_EVENTS, exist_ok=True)
    im = Image.open(src).convert("RGB")
    # 居中裁成正方形后缩到 600x600；底部 25% 压暗/柔化，预留选项遮罩安全区
    w, h = im.size
    side = min(w, h)
    im = im.crop(((w - side) // 2, 0, (w - side) // 2 + side, side)).resize((600, 600), Image.LANCZOS)
    arr = np.asarray(im).astype(np.float32)
    y = np.arange(600, dtype=np.float32) / 600.0
    mask = np.clip((y - 0.70) / 0.28, 0.0, 1.0)[:, None, None]
    arr = arr * (1.0 - mask * 0.35)
    im = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    out = os.path.join(OUT_EVENTS, "yellow_house_manuscript.png")
    im.save(out)
    print("processed event ->", out, im.size, flush=True)


if __name__ == "__main__":
    process_relics()
    process_event()
