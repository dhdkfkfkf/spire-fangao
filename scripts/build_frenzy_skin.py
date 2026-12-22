#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""从理性态分层部件生成「狂热态」专属 Skin 贴图（共用同一套骨架/分区）。

做法：保持每张部件轮廓与画布对齐不变，做更浓郁的后印象派调色 + 绘制覆盖在衣服/手臂上的
红黄蓝厚涂颜料飞溅与金色余烬；这样不依赖新的 AI 出图，也不会破坏骨架绑定。
输出：art/battle_rig/frenzy/parts/<part>.png
"""
import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "battle_rig", "rational", "parts")
OUT = os.path.join(ROOT, "art", "battle_rig", "frenzy", "parts")
DEBUG = os.path.join(ROOT, "art", "battle_rig", "frenzy")

PARTS = [
    "leg_back", "leg_front", "coat_back", "coat_front",
    "torso", "arm_back", "arm_front_upper", "arm_front_fore", "head",
]

# 覆盖飞溅：按部位控制强度（同一张全画布叠加层，保证跨部件连续）
SPLASH_WEIGHT = {
    "leg_back": 0.35, "leg_front": 0.45, "coat_back": 0.72, "coat_front": 0.78,
    "torso": 0.62, "arm_back": 0.68, "arm_front_upper": 0.70, "arm_front_fore": 0.65,
    "head": 0.22,
}

PALETTE = [
    (214, 46, 34),    # 朱红
    (242, 190, 40),   # 铬黄
    (38, 68, 188),    # 群青
    (44, 142, 104),   # 翠绿
    (250, 120, 34),   # 亮橙
    (255, 232, 150),  # 厚涂高光
]


def color_grade(im, part):
    arr = np.asarray(im.convert("RGBA")).astype(np.float32) / 255.0
    rgb = arr[..., :3]
    lum = (rgb * np.array([0.299, 0.587, 0.114], dtype=np.float32)).sum(axis=2, keepdims=True)
    if part == "head":
        sat, con = 1.22, 1.06
        add = np.array([0.015, 0.004, -0.006], dtype=np.float32)
    elif part in ("arm_front_fore", "arm_back"):
        sat, con = 1.32, 1.10
        add = np.array([0.02, 0.01, -0.01], dtype=np.float32)
    else:
        sat, con = 1.48, 1.11
        add = np.array([0.025, 0.006, -0.012], dtype=np.float32)
    rgb = lum + (rgb - lum) * sat
    rgb = (rgb - 0.5) * con + 0.5 + add
    arr[..., :3] = np.clip(rgb, 0.0, 1.0)
    return Image.fromarray((arr * 255.0).astype(np.uint8), "RGBA")


def _stroke(d, rng, cx, cy, length, width, ang, col, alpha):
    """画一笔略带弧度、边缘不规则的厚涂笔触。"""
    steps = 4
    left, right = [], []
    for i in range(steps + 1):
        t = i / float(steps)
        x = cx + math.cos(ang) * (t - 0.5) * length
        y = cy + math.sin(ang) * (t - 0.5) * length
        # 轻微弯曲
        x += -math.sin(ang) * math.sin(t * math.pi) * width * 0.6
        y += math.cos(ang) * math.sin(t * math.pi) * width * 0.6
        w = width * (0.45 + 0.75 * math.sin(t * math.pi))
        nx, ny = -math.sin(ang), math.cos(ang)
        jl = rng.uniform(0.75, 1.2)
        jr = rng.uniform(0.75, 1.2)
        left.append((x + nx * w * jl, y + ny * w * jl))
        right.append((x - nx * w * jr, y - ny * w * jr))
    d.polygon(left + list(reversed(right)), fill=col + (alpha,))


def make_splash_canvas(w=832, h=1216):
    rng = random.Random(20261222)
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    def in_body(x, y):
        return 150 < x < 660 and 300 < y < 1080

    # 一簇簇的厚涂颜料：每簇一个主色 + 若干相邻笔触，更像衣服上蹭到的大块颜料
    clusters = []
    for _ in range(26):
        cx = rng.gauss(405, 110)
        cy = rng.gauss(660, 180)
        if not in_body(cx, cy):
            continue
        clusters.append((cx, cy, rng.choice(PALETTE)))
    for cx, cy, col in clusters:
        base_ang = rng.uniform(-1.1, 0.5)
        for _ in range(rng.randint(4, 8)):
            ox = cx + rng.gauss(0, 24)
            oy = cy + rng.gauss(0, 34)
            if not in_body(ox, oy):
                continue
            _stroke(d, rng, ox, oy, rng.uniform(14, 44), rng.uniform(3.0, 8.5),
                    base_ang + rng.uniform(-0.35, 0.35), col, rng.randint(120, 200))
        # 簇里夹一两笔对比色 / 高光，增加颜料厚度感
        for _ in range(rng.randint(1, 3)):
            ox = cx + rng.gauss(0, 18)
            oy = cy + rng.gauss(0, 24)
            if not in_body(ox, oy):
                continue
            hcol = rng.choice(PALETTE)
            _stroke(d, rng, ox, oy, rng.uniform(10, 26), rng.uniform(2.0, 5.5),
                    base_ang + rng.uniform(-0.5, 0.5), hcol, rng.randint(110, 190))

    # 零散飞溅小笔触
    for _ in range(55):
        cx = rng.gauss(405, 130)
        cy = rng.gauss(650, 210)
        if not in_body(cx, cy):
            continue
        _stroke(d, rng, cx, cy, rng.uniform(6, 20), rng.uniform(1.6, 4.2),
                rng.uniform(-1.2, 0.8), rng.choice(PALETTE), rng.randint(100, 190))

    # 头发/肩部附近少量飞溅
    for _ in range(8):
        cx = rng.gauss(420, 80)
        cy = rng.gauss(190, 70)
        if not (280 < cx < 560 and 30 < cy < 330):
            continue
        _stroke(d, rng, cx, cy, rng.uniform(5, 16), rng.uniform(1.5, 3.5),
                rng.uniform(-1.0, 0.8), rng.choice(PALETTE), rng.randint(90, 150))

    layer = layer.filter(ImageFilter.GaussianBlur(0.45))
    # 增加一点厚涂明暗对比
    arr = np.asarray(layer).astype(np.float32) / 255.0
    arr[..., :3] = np.clip((arr[..., :3] - 0.5) * 1.15 + 0.5, 0, 1)
    return Image.fromarray((arr * 255.0).astype(np.uint8), "RGBA")


def glow_rim(alpha, strength=0.30, color=(255, 176, 54)):
    # 外发光：基于 alpha 的轻微扩张 + 模糊
    a = np.asarray(alpha).astype(np.float32)
    im = Image.fromarray(a.astype(np.uint8), "L")
    dilated = im.filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(4.0))
    ga = (np.asarray(dilated).astype(np.float32) / 255.0) * strength
    glow = Image.new("RGBA", im.size, color + (0,))
    glow.putalpha(Image.fromarray((np.clip(ga, 0, 1) * 255).astype(np.uint8), "L"))
    return glow


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(DEBUG, exist_ok=True)
    splash = make_splash_canvas()

    # 先合成一张对照预览
    full_r = Image.new("RGBA", (832, 1216), (0, 0, 0, 0))
    full_f = Image.new("RGBA", (832, 1216), (0, 0, 0, 0))

    for part in PARTS:
        src_path = os.path.join(SRC, part + ".png")
        if not os.path.exists(src_path):
            print("missing part", part)
            continue
        im = Image.open(src_path).convert("RGBA")
        full_r.alpha_composite(im)
        graded = color_grade(im, part)
        alpha = im.getchannel("A")
        # 泼溅层按部位权重叠加，并且只保留在部件透明轮廓内
        w = SPLASH_WEIGHT.get(part, 0.5)
        sp = splash.copy()
        if w < 0.999:
            sa = sp.getchannel("A").point(lambda v: int(v * w))
            sp.putalpha(sa)
        comp = Image.alpha_composite(graded, sp)
        # 裁回部件 alpha
        a_np = np.asarray(alpha).astype(np.float32) / 255.0
        c_np = np.asarray(comp).astype(np.float32)
        c_np[..., 3] = np.clip(c_np[..., 3] * 0 + np.asarray(alpha).astype(np.float32), 0, 255)
        comp = Image.fromarray(c_np.astype(np.uint8), "RGBA")
        # 暖色外发光（强化狂热感；头部降低强度）
        rim_strength = 0.10 if part == "head" else 0.18
        rim = glow_rim(alpha, rim_strength)
        out = Image.alpha_composite(rim, comp)
        # 保持 alpha 仅在原部件范围内 + 边缘发光轻微溢出
        out.save(os.path.join(OUT, part + ".png"))
        full_f.alpha_composite(out)
        print("frenzy skin part ->", part)

    # 对照图：理性 | 狂热
    bg = (236, 226, 205, 255)
    sheet = Image.new("RGBA", (832 * 2, 1216), bg)
    sheet.alpha_composite(full_r, (0, 0))
    sheet.alpha_composite(full_f, (832, 0))
    sheet.convert("RGB").save(os.path.join(DEBUG, "rational_vs_frenzy.png"))
    print("preview ->", os.path.join(DEBUG, "rational_vs_frenzy.png"))


if __name__ == "__main__":
    main()
