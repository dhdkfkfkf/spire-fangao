#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把用户提供的高清梵高签名（橙红油彩）提取并压到选角按钮上。

- 底板：风云/原版同款玉色石质选角按钮（去掉旧「风云」字）
- 签名：art/signature_user.png（用户提供的 AI 完整版，保留橙红色调与油彩质感）
输出：
  src/main/resources/fangaoResources/images/charSelect/charButton.png
  art/charSelect/charButton_preview.png
  art/charSelect/signature_orange.png
"""
import os
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SIG_SRC = os.path.join(ROOT, "art", "signature_user.png")
OLD_BTN = os.path.join(ROOT, "art", "charSelect_button_fengyun_backup.png")
OUT_BTN = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "charSelect", "charButton.png")
PREVIEW = os.path.join(ROOT, "art", "charSelect", "charButton_preview.png")


def extract_signature_rgba():
    """提取橙红签名：保留原图油彩颜色，去除灰画布与顶部杂点。"""
    img = cv2.imread(SIG_SRC, cv2.IMREAD_COLOR)
    if img is None:
        raise RuntimeError("missing " + SIG_SRC)
    rgb = cv2.cvtColor(img, cv2.COLOR_BGR2RGB).astype(np.int16)
    R, G, B = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    raw = ((R - G > 18) & (R - B > 36) & (R > 60)).astype(np.uint8) * 255
    k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))
    mask = cv2.morphologyEx(raw, cv2.MORPH_CLOSE, k, iterations=2)
    mask = cv2.morphologyEx(mask, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8), iterations=1)

    h, w = mask.shape
    n, labels, stats, _ = cv2.connectedComponentsWithStats(mask, 8)
    clean = np.zeros_like(mask)
    for i in range(1, n):
        x, y, bw, bh, area = stats[i]
        # 签名主体笔画都很大；过滤掉画布顶部/边角的橙黄杂点
        if area >= 800 and (y + bh * 0.5) > h * 0.12:
            clean[labels == i] = 255

    ys, xs = np.where(clean > 0)
    if len(xs) == 0:
        raise RuntimeError("empty signature mask")
    pad = 4
    x0, x1 = max(0, xs.min() - pad), min(w, xs.max() + pad + 1)
    y0, y1 = max(0, ys.min() - pad), min(h, ys.max() + pad + 1)

    rgb_crop = rgb[y0:y1, x0:x1].astype(np.float32)
    m_crop = clean[y0:y1, x0:x1]
    alpha = cv2.GaussianBlur(m_crop, (0, 0), 1.2).astype(np.float32) / 255.0

    # 边缘颜色去灰：把笔画外像素填成笔画中位橙红色，缩放时不会出现灰色毛边
    core = rgb_crop[m_crop > 0]
    median_orange = np.median(core, axis=0).astype(np.float32)
    # 稍微提一点饱和/亮度，保证在玉色底板上仍读作橙色而不是褐色
    median_orange = np.clip(median_orange * np.array([1.10, 1.02, 0.92], dtype=np.float32), 0, 255)
    rgb_fill = np.where((m_crop > 0)[..., None], rgb_crop, median_orange[None, None, :])
    # 对原画像素做轻微增亮/提橙，保持梵高签名橙红色调
    rgb_fill = np.clip(rgb_fill * np.array([1.08, 1.01, 0.90], dtype=np.float32), 0, 255)
    return rgb_fill, alpha, (x0, y0, x1, y1)


def make_blank_button():
    """还原无字玉色石质按钮：把旧「风云」深色笔画 inpaint 掉。"""
    img = cv2.imread(OLD_BTN, cv2.IMREAD_UNCHANGED)
    if img is None:
        raise RuntimeError("missing " + OLD_BTN)
    bgr = img[..., :3].copy()
    alpha = img[..., 3]
    h, w = bgr.shape[:2]
    rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB).astype(np.int32)
    lum = rgb.mean(axis=2)
    yy, xx = np.mgrid[0:h, 0:w]
    inner = (xx >= 38) & (xx <= 162) & (yy >= 52) & (yy <= 146)
    text = ((lum < 150) & inner & (alpha > 200)).astype(np.uint8) * 255
    text = cv2.dilate(text, np.ones((5, 5), np.uint8), iterations=2)
    filled = cv2.inpaint(bgr, text, 8, cv2.INPAINT_TELEA)
    return np.dstack([filled, alpha])


def resize_rgba(rgb, alpha, target_w):
    h, w = alpha.shape
    target_h = max(1, int(round(target_w * h / float(w))))
    rgb_small = cv2.resize(rgb, (target_w, target_h), interpolation=cv2.INTER_AREA)
    a_small = cv2.resize(alpha, (target_w, target_h), interpolation=cv2.INTER_AREA)
    rgba = np.dstack([np.clip(rgb_small, 0, 255), np.clip(a_small, 0, 1) * 255.0]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def main():
    rgb, alpha, bbox = extract_signature_rgba()
    sig_img = resize_rgba(rgb, alpha, target_w=148)

    base_bgr = make_blank_button()
    base = Image.fromarray(cv2.cvtColor(base_bgr, cv2.COLOR_BGRA2RGBA), "RGBA")
    canvas = base.copy()
    # 签名居中略偏下，和原版图标视觉重心一致
    px = 100 - sig_img.width // 2
    py = 103 - sig_img.height // 2

    # 极淡的暖色投影，让橙红签名从玉色底上稍微浮起来
    shadow = Image.new("RGBA", (200, 200), (0, 0, 0, 0))
    sh = Image.new("RGBA", sig_img.size, (54, 30, 18, 0))
    sh.putalpha(sig_img.getchannel("A").point(lambda v: int(v * 0.22)))
    shadow.alpha_composite(sh, (px + 1, py + 2))
    canvas = Image.alpha_composite(canvas, shadow)
    canvas.alpha_composite(sig_img, (px, py))

    os.makedirs(os.path.dirname(OUT_BTN), exist_ok=True)
    canvas.save(OUT_BTN)

    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    sig_img.save(os.path.join(ROOT, "art", "charSelect", "signature_orange.png"))
    refs = [
        ("vanilla ironclad", os.path.join(ROOT, "art", "vanilla", "ironcladButton.png")),
        ("fengyun", os.path.join(ROOT, "art", "charSelect_button_fengyun_backup.png")),
    ]
    sheet = Image.new("RGB", (3 * 220 + 20, 236), (30, 32, 38))
    d = ImageDraw.Draw(sheet)
    try:
        f = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 15)
    except Exception:
        f = ImageFont.load_default()
    for i, (label, path) in enumerate(refs):
        im = Image.open(path).convert("RGBA")
        sheet.paste(im, (10 + i * 220, 10), im)
        d.text((12 + i * 220, 212), label, font=f, fill=(230, 228, 220))
    sheet.paste(canvas, (10 + 2 * 220, 10), canvas)
    d.text((12 + 2 * 220, 212), "new fangao", font=f, fill=(230, 228, 220))
    sheet.save(PREVIEW)
    print("button ->", OUT_BTN)
    print("preview ->", PREVIEW)
    print("signature bbox", bbox, "size", sig_img.size, "placed at", (px, py))


if __name__ == "__main__":
    main()
