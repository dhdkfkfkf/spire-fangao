#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""从 MOSS 理性态概念图拆分战斗立绘部件（全画布对齐 PNG），用于后续 Spine 绑定。

运行：E:/ComfyUI/python_embeded/python.exe scripts/build_battle_rig_rational.py
"""
import json
import os
import sys
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter, distance_transform_edt

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = r"E:/ComfyUI/ComfyUI/output/fangao-concept/v2_moss_rational_20261221_00001_.png"
OUT = os.path.join(ROOT, "art", "battle_rig", "rational", "parts")
DEBUG = os.path.join(ROOT, "art", "battle_rig", "rational")


def load():
    img = Image.open(SRC).convert("RGB")
    arr = np.asarray(img).astype(np.float32)
    return img, arr


def bg_alpha(arr, lo=14.0, hi=52.0):
    h, w, _ = arr.shape
    corners = np.concatenate([
        arr[:40, :40].reshape(-1, 3), arr[-40:, -40:].reshape(-1, 3),
        arr[:40, -40:].reshape(-1, 3), arr[-40:, :40].reshape(-1, 3),
    ])
    bg = np.median(corners, axis=0)
    dist = np.sqrt(((arr - bg) ** 2).sum(axis=2))
    return np.clip((dist - lo) / (hi - lo), 0.0, 1.0)


def pmask(points, size=(832, 1216), blur=0.8):
    im = Image.new("L", size, 0)
    ImageDraw.Draw(im).polygon(points, fill=255)
    if blur:
        im = im.filter(ImageFilter.GaussianBlur(blur))
    return np.asarray(im, dtype=np.float32) / 255.0


def union(*ms):
    out = ms[0].copy()
    for m in ms[1:]:
        out = np.maximum(out, m)
    return out


def subtract(a, b):
    return np.clip(a - b, 0, 1)


def save_layer(name, rgb, alpha):
    os.makedirs(OUT, exist_ok=True)
    a = np.clip(alpha, 0, 1).astype(np.float32)
    src_rgb = np.asarray(rgb, dtype=np.float32)

    # 去白边（defringe）：把非核心区域（半透明边缘）的 RGB 换成最近内部不透明像素的颜色，
    # 避免抠图边缘残留米白画布色在游戏深色场景里形成白圈。
    solid = (a > 0.92).astype(np.uint8)
    core = cv2.erode(solid, np.ones((3, 3), np.uint8), iterations=1) > 0
    if core.sum() < 10:
        core = solid > 0
    clean_rgb = src_rgb.copy()
    if core.any():
        _, inds = distance_transform_edt(~core, return_indices=True)
        noncore = ~core
        clean_rgb[noncore] = src_rgb[inds[0][noncore], inds[1][noncore]]

    # 收紧半透明边缘（保留贴边抗锯齿），进一步去掉外围亮边
    a2 = np.clip((a - 0.30) / 0.66, 0.0, 1.0)
    a2 = gaussian_filter(a2, sigma=0.35)

    rgba = np.dstack([np.clip(clean_rgb, 0, 255).astype(np.uint8),
                      (np.clip(a2, 0, 1) * 255).astype(np.uint8)])
    Image.fromarray(rgba, "RGBA").save(os.path.join(OUT, name + ".png"))


# ---- 512/832x1216 坐标（来自网格标注）----
HEAD = [(300, 0), (520, 0), (520, 195), (495, 205), (455, 213), (425, 206),
        (395, 214), (370, 195), (340, 185), (325, 140), (320, 90), (300, 60)]

# 躯干（含上衣与外套上半；双臂、尺、圆规之后从其上挖掉并补画）
TORSO = [(338, 176), (470, 188), (505, 205), (535, 260), (548, 360),
         (545, 470), (525, 560), (535, 630), (540, 680), (525, 695),
         (330, 695), (318, 640), (325, 585), (340, 555), (340, 480),
         (340, 360), (340, 280), (325, 230)]

ARM_FRONT_FULL = [(315, 210), (365, 225), (365, 360), (360, 520), (355, 610),
                  (365, 640), (365, 720), (330, 730), (310, 700), (295, 650),
                  (300, 630), (270, 620), (225, 580), (205, 500), (200, 420),
                  (215, 320), (245, 250), (280, 220)]
ARM_FRONT_UPPER = [(280, 220), (365, 225), (365, 380), (360, 530), (330, 560),
                   (280, 560), (240, 540), (205, 500), (200, 420), (215, 320),
                   (245, 250)]
ARM_FRONT_FORE = [(240, 520), (340, 530), (355, 600), (365, 640), (365, 720),
                  (330, 735), (300, 700), (290, 650), (300, 630), (250, 615),
                  (220, 580)]
# 右手圆规（连在右手/前臂上）
COMPASS = [(270, 685), (368, 680), (402, 755), (402, 825), (385, 874),
           (315, 880), (268, 835), (265, 760)]
# 左臂（远侧持尺的手 + 袖子 + 金尺）
ARM_BACK = [(452, 410), (520, 425), (565, 455), (672, 452), (682, 535),
            (625, 580), (585, 610), (530, 610), (500, 590), (488, 560),
            (470, 540), (455, 480)]
DIVIDER = [(416, 512), (492, 512), (492, 650), (416, 650)]

# 外套下摆：左侧长后摆 / 右侧前片（忽略手臂遮挡处，后面 inpaint 补）
COAT_BACK = [(185, 585), (380, 585), (455, 640), (455, 960), (430, 985),
             (370, 980), (250, 940), (165, 905), (160, 870), (190, 720)]
COAT_FRONT = [(470, 600), (525, 560), (575, 620), (605, 800), (605, 940),
              (560, 930), (520, 945), (475, 935), (490, 760)]

LEG_BACK = [(305, 640), (370, 640), (375, 760), (372, 900), (362, 1010),
            (360, 1090), (395, 1125), (392, 1190), (246, 1190), (244, 1128),
            (278, 1100), (268, 980), (275, 880), (290, 760)]
LEG_FRONT = [(420, 640), (545, 640), (565, 900), (560, 1060), (625, 1100),
             (635, 1170), (590, 1185), (460, 1180), (465, 1110), (480, 1060),
             (450, 900)]


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(DEBUG, exist_ok=True)
    img, arr = load()
    H, W, _ = arr.shape
    # GrabCut 前景（比色差阈值干净，背景完全透明）
    bgr = cv2.cvtColor(np.clip(arr, 0, 255).astype(np.uint8), cv2.COLOR_RGB2BGR)
    gc_mask = np.zeros((H, W), np.uint8)
    bgd = np.zeros((1, 65), np.float64)
    fgd = np.zeros((1, 65), np.float64)
    cv2.grabCut(bgr, gc_mask, (150, 5, 530, 1205), bgd, fgd, 6, cv2.GC_INIT_WITH_RECT)
    fg = np.where((gc_mask == 1) | (gc_mask == 3), 1.0, 0.0).astype(np.float32)
    fg = gaussian_filter(fg, sigma=0.9)

    # 各 mask
    m_head = pmask(HEAD)
    m_torso = pmask(TORSO)
    m_af_full = pmask(ARM_FRONT_FULL)
    m_af_up = pmask(ARM_FRONT_UPPER)
    m_af_fore = union(pmask(ARM_FRONT_FORE), pmask(COMPASS))
    m_div = pmask(DIVIDER)
    m_ab = pmask(ARM_BACK) * (1.0 - m_div)
    m_cb = pmask(COAT_BACK) * (1.0 - m_div)
    m_cf = pmask(COAT_FRONT)

    # inpaint 清理版本：先把部件区域外填成该部件的代表色，避免背景/金色道具渗入补洞
    def inpaint_part(remove_mask, part_mask, radius=7):
        inside = part_mask > 0.45
        mk = (np.clip(remove_mask * part_mask, 0, 1) * 255).astype(np.uint8)
        mk = cv2.dilate(mk, np.ones((7, 7), np.uint8), iterations=2)
        base = arr.copy()
        clean = inside & (remove_mask < 0.2)
        if clean.sum() > 50:
            med = np.median(arr[clean], axis=0)
        else:
            med = np.array([24.0, 46.0, 92.0], dtype=np.float32)
        base[~inside] = med
        bgr = cv2.cvtColor(np.clip(base, 0, 255).astype(np.uint8), cv2.COLOR_RGB2BGR)
        res = cv2.inpaint(bgr, mk, radius, cv2.INPAINT_TELEA)
        return cv2.cvtColor(res, cv2.COLOR_BGR2RGB).astype(np.float32)

    # 躯干：去掉前臂/圆规/左臂尺区域并补画
    torso_img = inpaint_part(union(m_af_full, m_ab), m_torso, radius=7)
    torso_alpha = np.clip(m_torso * fg, 0, 1)
    save_layer("torso", torso_img, torso_alpha)

    # 外套左后摆：去掉前臂/圆规并补画
    cb_img = inpaint_part(union(m_af_full, pmask(COMPASS)), m_cb, radius=9)
    cb_alpha = np.clip(m_cb * fg, 0, 1)
    save_layer("coat_back", cb_img, cb_alpha)
    # 外套右前片
    cf_img = inpaint_part(m_ab, m_cf, radius=7)
    cf_alpha = np.clip(m_cf * fg, 0, 1)
    save_layer("coat_front", cf_img, cf_alpha)

    # 头
    save_layer("head", arr, np.clip(m_head * fg, 0, 1))

    # 近侧上臂（从原图切出，肩部与躯干重叠）
    save_layer("arm_front_upper", arr, np.clip(m_af_up * fg, 0, 1))
    # 近侧前臂+手+圆规：去掉手/圆规下方误带的蓝色外套背景（否则挥臂会拖出蓝色板）
    m_fore = m_af_fore.copy()
    red, green, blue_ch = arr[..., 0], arr[..., 1], arr[..., 2]
    blue_dom = (blue_ch > red * 1.08) & (blue_ch > green * 0.98)
    lower = np.zeros((H, W), dtype=bool)
    lower[650:, :] = True
    m_fore = np.where(lower & blue_dom, 0.0, m_fore)
    save_layer("arm_front_fore", arr, np.clip(m_fore * fg, 0, 1))
    # 远侧手臂+手+金尺
    save_layer("arm_back", arr, np.clip(m_ab * fg, 0, 1))

    # ---- 合成双腿：用原图裤腿纹理合成完整裤腿 + 原始靴子 ----
    def make_leg_full(poly, pants_src, boot_box, out_name):
        m = pmask(poly)
        leg = np.zeros((H, W, 3), dtype=np.float32)
        alpha = np.zeros((H, W), dtype=np.float32)
        ys_all = [p[1] for p in poly]
        top = min(ys_all)
        bx0, by0, bx1, by1 = boot_box
        # 裤腿纹理：取原图可见裤腿区域，纵向铺到靴口
        sx0, sy0, sx1, sy1 = pants_src
        patch = arr[sy0:sy1, sx0:sx1]
        xs_all = [p[0] for p in poly]
        lx0, lx1 = min(xs_all), max(xs_all)
        target_bot = by0 + 22
        tex = Image.fromarray(np.clip(patch, 0, 255).astype(np.uint8)).resize(
            (lx1 - lx0, max(1, target_bot - top)), Image.LANCZOS)
        tex = np.asarray(tex).astype(np.float32)
        leg[top:target_bot, lx0:lx1] = tex
        # 越靠上（藏在衣摆里）越暗一点
        ys = np.arange(H, dtype=np.float32)[:, None]
        shade = np.clip(1.0 - (target_bot - ys) / 900.0, 0.84, 1.0)
        leg *= shade[..., None]
        leg_alpha = m.copy()
        # 靴子用原图（GrabCut 前景内）
        leg[by0:by1, bx0:bx1] = arr[by0:by1, bx0:bx1]
        boot_mask = np.zeros((H, W), dtype=np.float32)
        boot_mask[by0:by1, bx0:bx1] = 1.0
        leg_alpha = np.maximum(leg_alpha * (1 - boot_mask), boot_mask * fg)
        # 合成裤腿部分只保留在腿形状内
        save_layer(out_name, leg, np.clip(leg_alpha * np.maximum(m, boot_mask), 0, 1))

    make_leg_full(LEG_BACK, (270, 985, 345, 1070), (240, 1095, 402, 1200), "leg_back")
    make_leg_full(LEG_FRONT, (445, 700, 540, 1010), (450, 1070, 640, 1190), "leg_front")

    # debug overlay sheet
    sheet = Image.new("RGB", (W * 2, H), (30, 30, 36))
    # original vs masks overlay
    overlay = np.array(img).astype(np.float32)
    colors = {"head": (255, 80, 80), "torso": (80, 140, 255), "af": (255, 220, 60),
              "ab": (80, 255, 120), "cb": (255, 80, 255), "cf": (80, 255, 255)}
    for nm, m in (("head", m_head), ("torso", m_torso), ("af", m_af_full),
                  ("ab", m_ab), ("cb", m_cb), ("cf", m_cf)):
        c = np.array(colors[nm], dtype=np.float32)
        overlay = overlay * (1 - m[..., None] * 0.45) + c[None, None, :] * m[..., None] * 0.45
    sheet.paste(img, (0, 0))
    sheet.paste(Image.fromarray(np.clip(overlay, 0, 255).astype(np.uint8)), (W, 0))
    sheet.save(os.path.join(DEBUG, "masks_debug.png"))

    # composite of saved layers (back-to-front)
    order = ["leg_back", "leg_front", "coat_back", "coat_front", "torso",
             "arm_back", "arm_front_upper", "arm_front_fore", "head"]
    comp = Image.new("RGBA", (W, H), (235, 225, 205, 255))
    for n in order:
        p = os.path.join(OUT, n + ".png")
        if os.path.exists(p):
            comp.alpha_composite(Image.open(p).convert("RGBA"))
    comp.convert("RGB").save(os.path.join(DEBUG, "parts_composite.png"))
    print("saved parts ->", OUT)


if __name__ == "__main__":
    main()
