#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把 MOSS 生成的死亡图 / 篝火立绘抠透明背景、去边并裁成游戏规格。

输出：
  src/main/resources/fangaoResources/images/char/mainChar/corpse.png     512x512 RGBA（内容约 380px 宽，对齐原版死亡图）
  src/main/resources/fangaoResources/images/char/mainChar/shoulder.png   1920x1136 RGBA
  src/main/resources/fangaoResources/images/char/mainChar/shoulder2.png  1920x1136 RGBA
  src/main/resources/fangaoResources/images/char/mainChar/rest.png       1920x1136 RGBA
  art/char_rest_corpse/preview.jpg
运行：E:/ComfyUI/python_embeded/python.exe scripts/process_rest_corpse_art.py
"""
import os
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import gaussian_filter, distance_transform_edt

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "art", "char_rest_corpse", "raw")
OUT_CHAR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "char", "mainChar")
PREVIEW = os.path.join(ROOT, "art", "char_rest_corpse", "preview.jpg")


def grabcut_rgba(path, margin_ratio=0.02, min_area_frac=0.003):
    bgr = cv2.imread(path, cv2.IMREAD_COLOR)
    if bgr is None:
        raise RuntimeError("missing " + path)
    H, W = bgr.shape[:2]
    scale = min(1.0, 760.0 / max(H, W))
    sw, sh = int(round(W * scale)), int(round(H * scale))
    small = cv2.resize(bgr, (sw, sh), interpolation=cv2.INTER_AREA)
    mask = np.zeros((sh, sw), np.uint8)
    bgd = np.zeros((1, 65), np.float64)
    fgd = np.zeros((1, 65), np.float64)
    mx, my = int(sw * margin_ratio), int(sh * margin_ratio)
    rect = (mx, my, sw - mx * 2, sh - my * 2)
    cv2.grabCut(small, mask, rect, bgd, fgd, 6, cv2.GC_INIT_WITH_RECT)
    fg = np.where((mask == 1) | (mask == 3), 255, 0).astype(np.uint8)
    k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
    fg = cv2.morphologyEx(fg, cv2.MORPH_CLOSE, k, iterations=2)
    fg = cv2.morphologyEx(fg, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8), iterations=1)
    n, labels, stats, _ = cv2.connectedComponentsWithStats(fg, 8)
    keep = np.zeros_like(fg)
    if n > 1:
        areas = sorted([(stats[i, cv2.CC_STAT_AREA], i) for i in range(1, n)], reverse=True)
        max_a = areas[0][0]
        thresh = max(25, max_a * min_area_frac)
        for a, idx in areas:
            if a >= thresh:
                keep[labels == idx] = 255
    cnts, _ = cv2.findContours(keep, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    filled = np.zeros_like(keep)
    cv2.drawContours(filled, cnts, -1, 255, -1)
    alpha = cv2.resize(filled, (W, H), interpolation=cv2.INTER_LINEAR).astype(np.float32) / 255.0
    rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB).astype(np.float32)
    alpha = defringe(rgb, alpha)
    return rgb, alpha


def defringe(rgb, a, erode_px=1):
    """去除抠图边缘残留背景色并把半透明边收紧；返回 alpha。"""
    solid = (a > 0.92).astype(np.uint8)
    ker = np.ones((2 * erode_px + 1, 2 * erode_px + 1), np.uint8)
    core = cv2.erode(solid, ker, iterations=1) > 0
    if core.sum() < 20:
        core = solid > 0
    if core.any():
        _, inds = distance_transform_edt(~core, return_indices=True)
        noncore = ~core
        # 只改 RGB（保留内部纹理），边缘像素在保存前复制最近内部颜色
        rgb_copy = rgb.copy()
        rgb[noncore] = rgb_copy[inds[0][noncore], inds[1][noncore]]
    a2 = np.clip((a - 0.28) / 0.68, 0.0, 1.0)
    a2 = gaussian_filter(a2, sigma=0.4)
    return a2


def make_rgba(rgb, alpha):
    return Image.fromarray(
        np.dstack([np.clip(rgb, 0, 255).astype(np.uint8),
                   (np.clip(alpha, 0, 1) * 255).astype(np.uint8)]), "RGBA")


def fit_canvas(im, tw, th, margin, bottom_align=True):
    bbox = im.getbbox()
    if bbox is None:
        raise RuntimeError("empty foreground")
    obj = im.crop(bbox)
    s = min((tw - margin * 2) / float(obj.width), (th - margin * 2) / float(obj.height))
    nw, nh = max(1, int(round(obj.width * s))), max(1, int(round(obj.height * s)))
    obj = obj.resize((nw, nh), Image.LANCZOS)
    canvas = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    x = (tw - nw) // 2
    y = th - margin - nh if bottom_align else (th - nh) // 2
    canvas.alpha_composite(obj, (x, y))
    return canvas


def main():
    os.makedirs(OUT_CHAR, exist_ok=True)
    # 死亡图片：对齐原版 512x512 画布与约 360~380px 的内容宽度，避免比战斗立绘大很多。
    rgb, alpha = grabcut_rgba(os.path.join(RAW, "corpse.png"), margin_ratio=0.015, min_area_frac=0.0015)
    corpse_src = make_rgba(rgb, alpha)
    cbbox = corpse_src.getbbox()
    if cbbox is None:
        raise RuntimeError("empty corpse foreground")
    obj = corpse_src.crop(cbbox)
    CORPSE_MAX_W = 380
    CORPSE_MAX_H = 118
    cs = min(CORPSE_MAX_W / float(obj.width), CORPSE_MAX_H / float(obj.height))
    cnw, cnh = max(1, int(round(obj.width * cs))), max(1, int(round(obj.height * cs)))
    obj = obj.resize((cnw, cnh), Image.LANCZOS)
    corpse = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    cx = (512 - cnw) // 2
    cy = 512 - 6 - cnh
    corpse.alpha_composite(obj, (cx, cy))
    # 角色面向右，倒下时头朝左更自然（对齐风云/战斗站位逻辑）
    corpse = corpse.transpose(Image.FLIP_LEFT_RIGHT)
    corpse.save(os.path.join(OUT_CHAR, "corpse.png"))

    # 篝火立绘（透明底 1920x1136，角色坐在左下）
    # 缩放到与游戏原版 shoulder（约 848x694 内容）接近的占比，避免遮挡营火界面中间按钮。
    REST_SCALE = 0.60
    REST_BOTTOM_MARGIN = 50
    rgb, alpha = grabcut_rgba(os.path.join(RAW, "rest.png"), margin_ratio=0.015, min_area_frac=0.0015)
    src = make_rgba(rgb, alpha)
    # 铺到 1920x1136 透明画布：保持左下锚点，只缩小人物本身。
    bbox = src.getbbox()
    obj = src.crop(bbox)
    canvas = Image.new("RGBA", (1920, 1136), (0, 0, 0, 0))
    s = max(1920 / 1344.0, 1136 / 800.0) * REST_SCALE
    nw, nh = int(round(obj.width * s)), int(round(obj.height * s))
    obj = obj.resize((nw, nh), Image.LANCZOS)
    ox = int(round(bbox[0] * 1920 / 1344.0))
    oy = max(0, 1136 - REST_BOTTOM_MARGIN - nh)
    canvas.alpha_composite(obj, (ox, oy))
    for name in ("shoulder.png", "shoulder2.png", "rest.png"):
        canvas.save(os.path.join(OUT_CHAR, name))

    # 预览：死亡图 + 篝火图（深色/暖色底）
    prev = Image.new("RGB", (1200, 720), (30, 28, 34))
    c_bg = Image.new("RGBA", (512, 512), (36, 33, 38, 255))
    c_bg.alpha_composite(corpse)
    c_small = c_bg.resize((300, 300), Image.LANCZOS)
    prev.paste(c_small.convert("RGB"), (10, 400))
    r_small = canvas.resize((960, 568), Image.LANCZOS)
    r_bg = Image.new("RGBA", (960, 568), (52, 34, 28, 255))
    r_bg.alpha_composite(r_small)
    prev.paste(r_bg.convert("RGB"), (230, 10))
    d = ImageDraw.Draw(prev)
    try:
        f = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 16)
    except Exception:
        f = ImageFont.load_default()
    d.text((10, 380), "corpse.png 512x512 (content ~380px wide)", font=f, fill=(235, 226, 205))
    d.text((240, 584), "shoulder/rest.png 1920x1136 (scaled preview)", font=f, fill=(235, 226, 205))
    prev.save(PREVIEW, quality=92)
    print("corpse ->", os.path.join(OUT_CHAR, "corpse.png"))
    print("shoulder/rest -> 1920x1136 RGBA")
    print("preview ->", PREVIEW)


if __name__ == "__main__":
    main()
