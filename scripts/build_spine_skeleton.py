#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把分层立绘打包为 Spine 3.8.75 的 atlas + skeleton JSON（双 Skin 结构预埋）。

区域名：rational_<part>；skin: default / rational / frenzy。
  - 目前 frenzy skin 暂复用 rational 图，后续替换为狂热部件。
"""
import json
import math
import os
import zlib
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PARTS = os.path.join(ROOT, "art", "battle_rig", "rational", "parts")
PARTS_FRENZY = os.path.join(ROOT, "art", "battle_rig", "frenzy", "parts")
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "char", "mainChar", "spine")

ORIGIN_X, ORIGIN_Y = 415.0, 1190.0

# slot 顺序：从底到顶
SLOTS = [
    ("leg_back", "leg_back"),
    ("leg_front", "leg_front"),
    ("coat_back", "coat_back"),
    ("coat_front", "coat_front"),
    ("torso", "torso"),
    ("arm_back", "arm_back"),
    ("arm_front_upper", "arm_front_upper"),
    ("arm_front_fore", "arm_front_fore"),
    ("head", "head"),
]

# 骨骼定义：name, parent, pivot canvas (x, y)
BONES = [
    ("root", None, (415.0, 1190.0)),
    ("torso", "root", (400.0, 680.0)),
    ("head", "torso", (405.0, 205.0)),
    ("arm_back", "torso", (480.0, 470.0)),
    ("arm_front_upper", "torso", (312.0, 238.0)),
    ("arm_front_fore", "arm_front_upper", (300.0, 535.0)),
    ("coat_back", "torso", (350.0, 620.0)),
    ("coat_front", "torso", (500.0, 620.0)),
    ("leg_back", "root", (320.0, 670.0)),
    ("leg_front", "root", (480.0, 670.0)),
]


def wpt(p):
    return (p[0] - ORIGIN_X, ORIGIN_Y - p[1])


def pack_atlas(images, width=1024, pad=2):
    # images: list of (region_name, Image RGBA trimmed)
    items = sorted(images, key=lambda t: -t[1].height)
    placed = []
    x = pad
    y = pad
    row_h = 0
    for name, im in items:
        w, h = im.size
        if x + w + pad > width:
            x = pad
            y += row_h + pad
            row_h = 0
        placed.append((name, im, x, y, w, h))
        x += w + pad
        row_h = max(row_h, h)
    used_h = y + row_h + pad
    H = 256
    while H < used_h:
        H *= 2
    atlas_img = Image.new("RGBA", (width, H), (0, 0, 0, 0))
    for name, im, px, py, w, h in placed:
        atlas_img.paste(im, (px, py))
    # 游戏用 SkeletonMeshRenderer(premultipliedAlpha=true) 渲染 Spine：
    # 必须输出预乘 alpha 图集（RGB * A）；否则透明区 RGB 会按 GL_ONE 直接叠加，
    # 在游戏里表现为每个部件的矩形色块 / 亮边。alpha=0 的像素同时清零 RGB。
    arr = np.asarray(atlas_img).astype(np.float32)
    a = arr[..., 3:4] / 255.0
    arr[..., :3] = np.rint(arr[..., :3] * a)
    atlas_img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    return atlas_img, placed, width, H


def main():
    os.makedirs(OUT, exist_ok=True)
    # 读取理性部件并 trim
    trimmed = {}
    trimmed_frenzy = {}
    for slot, part in SLOTS:
        im = Image.open(os.path.join(PARTS, part + ".png")).convert("RGBA")
        bbox = im.getbbox()
        if bbox is None:
            raise RuntimeError("empty part: " + part)
        trimmed[part] = (im.crop(bbox), bbox)
        fpath = os.path.join(PARTS_FRENZY, part + ".png")
        if os.path.exists(fpath):
            fim = Image.open(fpath).convert("RGBA")
            fbbox = fim.getbbox()
            if fbbox is not None:
                trimmed_frenzy[part] = (fim.crop(fbbox), fbbox)

    has_frenzy = len(trimmed_frenzy) == len(SLOTS)
    regions = []
    for part, (crop, bbox) in trimmed.items():
        regions.append(("rational_" + part, crop))
    if has_frenzy:
        for part, (crop, bbox) in trimmed_frenzy.items():
            regions.append(("frenzy_" + part, crop))
    atlas_img, placed, aw, ah = pack_atlas(regions)
    atlas_img.save(os.path.join(OUT, "vincent.png"))

    entries = {name: (x, y, w, h) for name, im, x, y, w, h in placed}
    with open(os.path.join(OUT, "vincent.atlas"), "w", encoding="utf-8") as f:
        f.write("vincent.png" + chr(10))
        f.write("size: %d,%d\n" % (aw, ah))
        f.write("format: RGBA8888\n")
        f.write("filter: Linear,Linear\n")
        f.write("repeat: none\n")
        for name, (x, y, w, h) in entries.items():
            f.write(name + "\n")
            f.write("  rotate: false\n")
            f.write("  xy: %d, %d\n" % (x, y))
            f.write("  size: %d, %d\n" % (w, h))
            f.write("  orig: %d, %d\n" % (w, h))
            f.write("  offset: 0, 0\n")
            f.write("  index: -1\n")

    # 骨骼
    pivots = {name: pivot for name, parent, pivot in BONES}
    bones_json = []
    for name, parent, pivot in BONES:
        b = {"name": name}
        if parent is not None:
            wc = wpt(pivot)
            wp = wpt(pivots[parent])
            b["parent"] = parent
            b["x"] = round(wc[0] - wp[0], 2)
            b["y"] = round(wc[1] - wp[1], 2)
        bones_json.append(b)

    # 槽位 + skin 附件
    slots_json = []
    attachments = {}
    all_x, all_y = [], []
    for slot, part in SLOTS:
        slots_json.append({"name": slot, "bone": slot, "attachment": "part"})
        crop, bbox = trimmed[part]
        x0, y0, x1, y1 = bbox
        w, h = x1 - x0, y1 - y0
        cx, cy = (x0 + x1) / 2.0, (y0 + y1) / 2.0
        px, py = pivots[slot]
        dx = cx - px
        dy = py - cy
        all_x += [x0, x1]
        all_y += [y0, y1]
        attachments[slot] = {
            "part": {
                "path": "rational_" + part,
                "x": round(dx, 2),
                "y": round(dy, 2),
                "width": w,
                "height": h,
            }
        }
    skeleton_meta = {
        "hash": "vincent-rational-v1",
        "spine": "3.8.75",
        "x": round(min(all_x) - ORIGIN_X, 2),
        "y": round(ORIGIN_Y - max(all_y), 2),
        "width": round(max(all_x) - min(all_x), 2),
        "height": round(max(all_y) - min(all_y), 2),
        "fps": 24,
    }

    # 动画
    def rot_track(bone, amp, phase=0.0, dur=3.0, cycles=1, n=9):
        keys = []
        for i in range(n):
            t = dur * i / (n - 1)
            a = amp * math.sin(2 * math.pi * cycles * i / (n - 1) + phase)
            if i == n - 1:
                a = amp * math.sin(phase)
            keys.append({"time": round(t, 4), "angle": round(a, 3)})
        return bone, keys

    def simple_track(bone, keys):
        return {"rotate": [{"time": t, "angle": a} for t, a in keys]}

    def scale_track(bone, keys):
        return {"scale": [{"time": t, "x": x, "y": y} for t, x, y in keys]}

    def merge_tracks(*dicts):
        out = {}
        for d in dicts:
            for bone, tracks in d.items():
                if bone not in out:
                    out[bone] = {}
                out[bone].update(tracks)
        return out

    # 待机：呼吸与衣摆/手臂轻微摆动（3 秒循环）
    idle_bones = {}
    for bone, amp, ph in [("torso", 0.7, 0.0), ("head", 1.6, 0.7), ("arm_back", 1.2, 1.1),
                          ("arm_front_upper", 1.8, 0.4), ("arm_front_fore", 2.0, 0.9),
                          ("coat_back", 1.8, 1.4), ("coat_front", 1.5, 0.2),
                          ("leg_back", 0.5, 1.8), ("leg_front", 0.4, 0.5)]:
        b, keys = rot_track(bone, amp, ph)
        idle_bones[b] = {"rotate": keys}
    idle_bones = merge_tracks(idle_bones, {
        "torso": scale_track("torso", [(0.0, 1.0, 1.0), (1.5, 1.008, 0.996), (3.0, 1.0, 1.0)]),
    })

    # 攻击：蓄力后向右侧前刺圆规（面向右，正角度=向前）
    attack_bones = {
        "torso": simple_track("torso", [(0.0, 0.0), (0.10, 2.0), (0.21, -3.0), (0.34, -1.8), (0.60, 0.0)]),
        "head": simple_track("head", [(0.0, 0.0), (0.10, -1.5), (0.21, 2.5), (0.34, 1.2), (0.60, 0.0)]),
        "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.10, -8.0), (0.21, 18.0), (0.31, 15.0), (0.45, 6.0), (0.60, 0.0)]),
        "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.10, -12.0), (0.21, 58.0), (0.31, 46.0), (0.45, 16.0), (0.60, 0.0)]),
        "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.10, -6.0), (0.21, 12.0), (0.36, 7.0), (0.60, 0.0)]),
        "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.10, -3.0), (0.21, 8.0), (0.38, 2.5), (0.60, 0.0)]),
        "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.10, 1.0), (0.21, -0.8), (0.38, 0.2), (0.60, 0.0)]),
        "leg_back": simple_track("leg_back", [(0.0, 0.0), (0.21, 2.0), (0.60, 0.0)]),
        "leg_front": simple_track("leg_front", [(0.0, 0.0), (0.21, -3.0), (0.60, 0.0)]),
    }

    # 受击：身体向后（左）仰，衣摆与手臂滞后
    hit_bones = {
        "torso": simple_track("torso", [(0.0, 0.0), (0.08, 7.0), (0.20, 2.0), (0.35, 0.0)]),
        "head": simple_track("head", [(0.0, 0.0), (0.08, 4.0), (0.20, -1.0), (0.35, 0.0)]),
        "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.08, -12.0), (0.22, 4.0), (0.35, 0.0)]),
        "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.08, -8.0), (0.35, 0.0)]),
        "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.08, 10.0), (0.35, 0.0)]),
        "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.08, -6.0), (0.20, 3.0), (0.35, 0.0)]),
        "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.08, -4.0), (0.20, 2.0), (0.35, 0.0)]),
    }

    # 倒地：向后失去平衡并下沉（后续可用死亡图片替代）
    die_bones = {
        "root": simple_track("root", [(0.0, 0.0), (0.28, 6.0), (0.65, 13.0), (0.90, 13.0)]),
        "torso": simple_track("torso", [(0.0, 0.0), (0.30, 10.0), (0.65, 22.0), (0.90, 22.0)]),
        "head": simple_track("head", [(0.0, 0.0), (0.30, 6.0), (0.65, 12.0), (0.90, 12.0)]),
        "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.30, -10.0), (0.65, -18.0), (0.90, -18.0)]),
        "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.30, -8.0), (0.65, -12.0), (0.90, -12.0)]),
        "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.30, 8.0), (0.65, 16.0), (0.90, 16.0)]),
        "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.30, 6.0), (0.65, 12.0), (0.90, 12.0)]),
        "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.30, -3.0), (0.65, -5.0), (0.90, -5.0)]),
        "leg_back": simple_track("leg_back", [(0.0, 0.0), (0.30, -2.0), (0.90, 0.0)]),
        "leg_front": simple_track("leg_front", [(0.0, 0.0), (0.30, 3.0), (0.90, 2.0)]),
    }

    # 技能牌：抬起远侧持尺的手做小幅演算手势
    skill_bones = {
        "torso": simple_track("torso", [(0.0, 0.0), (0.12, -2.5), (0.28, 0.6), (0.42, 0.0)]),
        "head": simple_track("head", [(0.0, 0.0), (0.12, 1.8), (0.28, -0.5), (0.42, 0.0)]),
        "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.14, 14.0), (0.30, 4.0), (0.42, 0.0)]),
        "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.12, 4.0), (0.28, -1.0), (0.42, 0.0)]),
        "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.12, 8.0), (0.28, -1.0), (0.42, 0.0)]),
        "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.12, 4.0), (0.30, -1.0), (0.42, 0.0)]),
        "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.12, -3.0), (0.30, 1.0), (0.42, 0.0)]),
    }

    # 能力牌：高举圆规、短暂展开姿态
    power_bones = merge_tracks(
        {
            "torso": simple_track("torso", [(0.0, 0.0), (0.16, -1.8), (0.36, -0.6), (0.62, 0.0)]),
            "head": simple_track("head", [(0.0, 0.0), (0.16, 2.5), (0.36, 1.0), (0.62, 0.0)]),
            "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.12, -4.0), (0.28, 14.0), (0.46, 11.0), (0.62, 0.0)]),
            "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.12, -6.0), (0.28, 48.0), (0.46, 38.0), (0.62, 0.0)]),
            "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.16, 8.0), (0.30, 12.0), (0.62, 0.0)]),
            "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.16, 7.0), (0.40, 2.0), (0.62, 0.0)]),
            "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.16, -0.8), (0.40, -0.2), (0.62, 0.0)]),
        },
        {
            "torso": scale_track("torso", [(0.0, 1.0, 1.0), (0.28, 1.03, 0.98), (0.46, 1.0, 1.0), (0.62, 1.0, 1.0)]),
        },
    )

    # 调色盘（理性）：克制地抬起尺规比划
    palette_bones = merge_tracks(
        {
            "torso": simple_track("torso", [(0.0, 0.0), (0.14, 1.5), (0.34, -1.5), (0.52, 0.0)]),
            "head": simple_track("head", [(0.0, 0.0), (0.14, -1.5), (0.34, 1.2), (0.52, 0.0)]),
            "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.16, 7.0), (0.34, 3.0), (0.52, 0.0)]),
            "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.16, 28.0), (0.34, 10.0), (0.52, 0.0)]),
            "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.16, 20.0), (0.34, 6.0), (0.52, 0.0)]),
            "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.16, 5.0), (0.34, -1.5), (0.52, 0.0)]),
            "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.16, -1.0), (0.34, 0.5), (0.52, 0.0)]),
        },
        {
            "torso": scale_track("torso", [(0.0, 1.0, 1.0), (0.16, 1.015, 0.99), (0.34, 1.0, 1.0), (0.52, 1.0, 1.0)]),
        },
    )

    # 调色盘（狂热）：更大幅度的挥洒手势
    palette_frenzy_bones = merge_tracks(
        {
            "torso": simple_track("torso", [(0.0, 0.0), (0.16, -3.0), (0.36, 2.0), (0.58, 0.0)]),
            "head": simple_track("head", [(0.0, 0.0), (0.16, 2.5), (0.36, -1.2), (0.58, 0.0)]),
            "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.10, -6.0), (0.20, 16.0), (0.38, 8.0), (0.58, 0.0)]),
            "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.10, -10.0), (0.20, 44.0), (0.38, 18.0), (0.58, 0.0)]),
            "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.16, 22.0), (0.36, 10.0), (0.58, 0.0)]),
            "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.16, 9.0), (0.38, -2.0), (0.58, 0.0)]),
            "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.16, -2.5), (0.38, 1.0), (0.58, 0.0)]),
        },
        {
            "torso": scale_track("torso", [(0.0, 1.0, 1.0), (0.16, 1.03, 0.98), (0.38, 1.0, 1.0), (0.58, 1.0, 1.0)]),
        },
    )

    # 状态切换：狂热时向前/向外爆发，理性时收束回稳
    switch_frenzy = merge_tracks(
        {
            "torso": simple_track("torso", [(0.0, 0.0), (0.15, -2.5), (0.34, 1.5), (0.55, 0.0)]),
            "head": simple_track("head", [(0.0, 0.0), (0.15, 4.0), (0.34, -1.5), (0.55, 0.0)]),
            "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.15, 12.0), (0.34, 4.0), (0.55, 0.0)]),
            "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.15, 38.0), (0.34, 10.0), (0.55, 0.0)]),
            "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.15, 16.0), (0.34, -3.0), (0.55, 0.0)]),
            "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.15, 9.0), (0.34, -2.5), (0.55, 0.0)]),
            "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.15, -1.5), (0.34, 0.8), (0.55, 0.0)]),
            "leg_back": simple_track("leg_back", [(0.0, 0.0), (0.15, 2.0), (0.55, 0.0)]),
            "leg_front": simple_track("leg_front", [(0.0, 0.0), (0.15, -2.5), (0.55, 0.0)]),
        },
        {
            "torso": scale_track("torso", [(0.0, 1.0, 1.0), (0.15, 1.05, 0.96), (0.34, 1.015, 1.0), (0.55, 1.0, 1.0)]),
        },
    )
    switch_rational = merge_tracks(
        {
            "torso": simple_track("torso", [(0.0, 0.0), (0.14, 4.0), (0.34, -1.2), (0.50, 0.0)]),
            "head": simple_track("head", [(0.0, 0.0), (0.14, -4.0), (0.34, 1.5), (0.50, 0.0)]),
            "arm_front_upper": simple_track("arm_front_upper", [(0.0, 0.0), (0.14, 8.0), (0.34, -2.0), (0.50, 0.0)]),
            "arm_front_fore": simple_track("arm_front_fore", [(0.0, 0.0), (0.14, 10.0), (0.34, -2.0), (0.50, 0.0)]),
            "arm_back": simple_track("arm_back", [(0.0, 0.0), (0.14, -5.0), (0.34, 2.0), (0.50, 0.0)]),
            "coat_back": simple_track("coat_back", [(0.0, 0.0), (0.14, 5.0), (0.34, -1.5), (0.50, 0.0)]),
            "coat_front": simple_track("coat_front", [(0.0, 0.0), (0.14, -3.5), (0.34, 1.5), (0.50, 0.0)]),
        },
        {
            "torso": scale_track("torso", [(0.0, 1.0, 1.0), (0.14, 0.97, 1.03), (0.34, 1.0, 1.0), (0.50, 1.0, 1.0)]),
        },
    )

    rational_skin = {"attachments": attachments}
    frenzy_attachments = {}
    for slot, part in SLOTS:
        e = dict(attachments[slot]["part"])
        # 有狂热部件时替换为该 skin 专属贴图，否则回退复用理性贴图
        if has_frenzy:
            e["path"] = "frenzy_" + part
        frenzy_attachments[slot] = {"part": e}
    frenzy_skin = {"attachments": frenzy_attachments}

    data = {
        "skeleton": skeleton_meta,
        "bones": bones_json,
        "slots": slots_json,
        "skins": {
            "default": rational_skin,
            "rational": rational_skin,
            "frenzy": frenzy_skin,
        },
        "animations": {
            "Idle": {"bones": idle_bones},
            "Attack": {"bones": attack_bones},
            "Hit": {"bones": hit_bones},
            "Die": {"bones": die_bones},
            "Skill": {"bones": skill_bones},
            "Power": {"bones": power_bones},
            "Palette": {"bones": palette_bones},
            "PaletteFrenzy": {"bones": palette_frenzy_bones},
            "SwitchToFrenzy": {"bones": switch_frenzy},
            "SwitchToRational": {"bones": switch_rational},
        },
    }
    # 注意：Spine 3.8 的 skins 结构是 { skinName: { slotName: { attachmentName: {...} } } }
    skins = {}
    for skin_name, skin_obj in data["skins"].items():
        atts = skin_obj["attachments"]
        # 当前 atts 已经是 {slot: {part: {...}}}，直接使用
        skins[skin_name] = atts
    data["skins"] = skins
    with open(os.path.join(OUT, "vincent.json"), "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
    print("wrote spine assets ->", OUT)
    print("atlas size", aw, ah, "regions", len(entries), "frenzy", has_frenzy)


if __name__ == "__main__":
    main()
