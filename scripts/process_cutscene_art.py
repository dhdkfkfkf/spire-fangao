#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把通关动画原图处理成 1920x1200 资源，并在第 3 张分镜右下盖上橙红色梵高签名。

输出：
  src/main/resources/fangaoResources/images/scenes/fangao_bg.jpg
  src/main/resources/fangaoResources/images/scenes/fangao1.png
  src/main/resources/fangaoResources/images/scenes/fangao2.png
  src/main/resources/fangaoResources/images/scenes/fangao3.png
  art/cutscene/preview.jpg
运行：E:/ComfyUI/python_embeded/python.exe scripts/process_cutscene_art.py
"""
import os
import numpy as np
import cv2
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "art", "cutscene", "raw")
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "scenes")
ART = os.path.join(ROOT, "art", "cutscene")
SIG = os.path.join(ROOT, "art", "signature_user.png")


def load_orange_signature(target_w=360):
    img = cv2.imread(SIG, cv2.IMREAD_COLOR)
    if img is None:
        return None
    rgb = cv2.cvtColor(img, cv2.COLOR_BGR2RGB).astype(np.int16)
    R, G, B = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    raw = ((R - G > 18) & (R - B > 36) & (R > 60)).astype(np.uint8) * 255
    k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))
    mask = cv2.morphologyEx(raw, cv2.MORPH_CLOSE, k, iterations=2)
    n, labels, stats, _ = cv2.connectedComponentsWithStats(mask, 8)
    clean = np.zeros_like(mask)
    h = mask.shape[0]
    for i in range(1, n):
        x, y, bw, bh, area = stats[i]
        if area >= 800 and (y + bh * 0.5) > h * 0.12:
            clean[labels == i] = 255
    ys, xs = np.where(clean > 0)
    if len(xs) == 0:
        return None
    pad = 4
    x0, x1 = max(0, xs.min() - pad), min(mask.shape[1], xs.max() + pad + 1)
    y0, y1 = max(0, ys.min() - pad), min(mask.shape[0], ys.max() + pad + 1)
    rgb_crop = rgb[y0:y1, x0:x1].astype(np.float32)
    m_crop = clean[y0:y1, x0:x1]
    alpha = cv2.GaussianBlur(m_crop, (0, 0), 1.2).astype(np.float32) / 255.0
    core = rgb_crop[m_crop > 0]
    med = np.median(core, axis=0).astype(np.float32)
    med = np.clip(med * np.array([1.10, 1.02, 0.92], dtype=np.float32), 0, 255)
    rgb_fill = np.where((m_crop > 0)[..., None], rgb_crop, med[None, None, :])
    rgb_fill = np.clip(rgb_fill * np.array([1.08, 1.01, 0.90], dtype=np.float32), 0, 255)
    th = max(1, int(round(target_w * alpha.shape[0] / float(alpha.shape[1]))))
    rs = cv2.resize(rgb_fill, (target_w, th), interpolation=cv2.INTER_AREA)
    as_ = cv2.resize(alpha, (target_w, th), interpolation=cv2.INTER_AREA)
    rgba = np.dstack([np.clip(rs, 0, 255), np.clip(as_ * 255, 0, 255)]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ART, exist_ok=True)
    for fn, outname in [("bg.png", "fangao_bg.jpg"), ("panel1.png", "fangao1.png"),
                        ("panel2.png", "fangao2.png"), ("panel3.png", "fangao3.png")]:
        src = os.path.join(RAW, fn)
        if not os.path.exists(src):
            raise RuntimeError("missing raw cutscene " + src)
        im = Image.open(src).convert("RGB").resize((1920, 1200), Image.LANCZOS)
        if fn == "panel3.png":
            sig = load_orange_signature(360)
            if sig is not None:
                # 放在右下角较暗的天空区域（留边距）
                sx, sy = 1920 - sig.width - 110, 1200 - sig.height - 95
                shadow = Image.new("RGBA", sig.size, (0, 0, 0, 0))
                shadow.putalpha(sig.getchannel("A").point(lambda v: int(v * 0.35)))
                sh = Image.new("RGBA", sig.size, (24, 14, 10, 0))
                sh.putalpha(shadow.getchannel("A"))
                base = im.convert("RGBA")
                base.alpha_composite(sh, (sx + 2, sy + 3))
                base.alpha_composite(sig, (sx, sy))
                im = base.convert("RGB")
        dst = os.path.join(OUT, outname)
        if outname.endswith(".jpg"):
            im.save(dst, quality=92, subsampling=1)
        else:
            im.save(dst)
        print("cutscene ->", dst, im.size)

    # 2x2 预览
    prev = Image.new("RGB", (960, 600), (26, 26, 32))
    for i, fn in enumerate(["fangao_bg.jpg", "fangao1.png", "fangao2.png", "fangao3.png"]):
        im = Image.open(os.path.join(OUT, fn)).convert("RGB").resize((480, 300), Image.LANCZOS)
        prev.paste(im, ((i % 2) * 480, (i // 2) * 300))
    prev.save(os.path.join(ART, "preview.jpg"), quality=92)
    print("preview ->", os.path.join(ART, "preview.jpg"))


if __name__ == "__main__":
    main()
