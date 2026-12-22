#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""离线预览 Spine 骨架动画（不依赖 OpenGL）：
读取生成的 vincent.json / vincent.atlas / vincent.png，按骨骼层级和关键帧做 2D 变换，
把每个动画的若干帧拼成检查图。仅用于开发期确认动作/接缝/皮肤。

用法：python scripts/preview_spine_anim.py
输出：art/battle_rig/spine_preview_*.png
"""
import json
import math
import os
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPINE_DIR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "char", "mainChar", "spine")
OUT_DIR = os.path.join(ROOT, "art", "battle_rig", "spine_preview")


def parse_atlas(path):
    lines = open(path, encoding="utf-8").read().splitlines()
    regions = {}
    page = None
    i = 0
    while i < len(lines):
        l = lines[i]
        if l.strip() and not l.startswith(" ") and ":" not in l and not l.endswith(".png"):
            name = l.strip()
            reg = {}
            i += 1
            while i < len(lines) and (lines[i].startswith(" ") or not lines[i].strip()):
                s = lines[i].strip()
                if ":" in s:
                    k, v = s.split(":", 1)
                    reg[k.strip()] = v.strip()
                i += 1
            x, y = [int(z) for z in reg["xy"].split(",")]
            w, h = [int(z) for z in reg["size"].split(",")]
            regions[name] = (x, y, w, h)
            continue
        i += 1
    return regions


def mat_mul(a, b):
    return np.array([
        [a[0][0]*b[0][0] + a[0][1]*b[1][0], a[0][0]*b[0][1] + a[0][1]*b[1][1], a[0][0]*b[0][2] + a[0][1]*b[1][2] + a[0][2]],
        [a[1][0]*b[0][0] + a[1][1]*b[1][0], a[1][0]*b[0][1] + a[1][1]*b[1][1], a[1][0]*b[0][2] + a[1][1]*b[1][2] + a[1][2]],
        [0.0, 0.0, 1.0],
    ], dtype=np.float64)


def mat_translate(x, y):
    return np.array([[1, 0, x], [0, 1, y], [0, 0, 1]], dtype=np.float64)


def mat_rotate(deg):
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], dtype=np.float64)


def mat_scale(sx, sy):
    return np.array([[sx, 0, 0], [0, sy, 0], [0, 0, 1]], dtype=np.float64)


def sample_timeline(keys, t, default=0.0, fields=("angle",)):
    if not keys:
        return (default,) * len(fields) if len(fields) > 1 else default
    if t <= keys[0]["time"]:
        k = keys[0]
    elif t >= keys[-1]["time"]:
        k = keys[-1]
    else:
        k0 = keys[0]
        k1 = keys[-1]
        for a, b in zip(keys, keys[1:]):
            if a["time"] <= t <= b["time"]:
                k0, k1 = a, b
                break
        span = k1["time"] - k0["time"]
        f = 0.0 if span <= 1e-9 else (t - k0["time"]) / span
        out = []
        for fld in fields:
            v0 = k0.get(fld, default)
            v1 = k1.get(fld, default)
            out.append(v0 + (v1 - v0) * f)
        return tuple(out) if len(fields) > 1 else out[0]
    return tuple(k.get(fld, default) for fld in fields) if len(fields) > 1 else k.get(fields[0], default)


def compute_bone_world(data, anim_name, t):
    bones = data["bones"]
    anim_bones = data.get("animations", {}).get(anim_name, {}).get("bones", {})
    by_name = {b["name"]: b for b in bones}
    world = {}

    def get_world(name):
        if name in world:
            return world[name]
        b = by_name[name]
        bx = b.get("x", 0.0)
        by = b.get("y", 0.0)
        rot = b.get("rotation", 0.0)
        sx = b.get("scaleX", 1.0)
        sy = b.get("scaleY", 1.0)
        tr = anim_bones.get(name, {})
        if "rotate" in tr:
            rot = sample_timeline(tr["rotate"], t, 0.0, ("angle",))
        if "scale" in tr:
            sx, sy = sample_timeline(tr["scale"], t, 1.0, ("x", "y"))
        local = mat_mul(mat_translate(bx, by), mat_mul(mat_rotate(rot), mat_scale(sx, sy)))
        parent = b.get("parent")
        if parent:
            m = mat_mul(get_world(parent), local)
        else:
            m = local
        world[name] = m
        return m

    for b in bones:
        get_world(b["name"])
    return world


def anim_duration(data, anim_name):
    anim = data.get("animations", {}).get(anim_name, {})
    mx = 0.0
    for bone_tr in anim.get("bones", {}).values():
        for keys in bone_tr.values():
            for k in keys:
                mx = max(mx, k.get("time", 0.0))
    return mx


def render_frame(data, atlas_img, regions, skin_name, anim_name, t, scale=0.55, pad=40, bg=(238, 229, 211)):
    skin = data["skins"][skin_name]
    world = compute_bone_world(data, anim_name, t)
    # bounds of skeleton approx x [-270, 260], y [-20, 1190]
    W = int(620 * scale * 1.3) + pad * 2
    H = int(1230 * scale) + pad * 2
    ox = W / 2.0
    oy = H - pad - 20 * scale
    canvas = np.zeros((H, W, 4), dtype=np.float32)
    canvas[..., :3] = np.array(bg, dtype=np.float32)
    canvas[..., 3] = 255.0
    bone_map = {b["name"]: b for b in data["bones"]}
    for slot in data["slots"]:
        sname = slot["name"]
        atts = skin.get(sname, {})
        att_name = slot.get("attachment")
        if not att_name or att_name not in atts:
            continue
        att = atts[att_name]
        path = att.get("path", att_name)
        if path not in regions:
            continue
        rx, ry, rw, rh = regions[path]
        part = atlas_img[ry:ry+rh, rx:rx+rw]
        # Spine attachment x,y: 若未写则 0；width/height 即显示宽高
        ax = att.get("x", 0.0)
        ay = att.get("y", 0.0)
        dw = att.get("width", rw)
        dh = att.get("height", rh)
        bw = slot.get("bone", sname)
        M = world.get(bw)
        if M is None:
            continue
        # attachment center world
        cxw = M[0][0] * ax + M[0][1] * ay + M[0][2]
        cyw = M[1][0] * ax + M[1][1] * ay + M[1][2]
        # image right = +x local, image up = +y local
        col0 = np.array([M[0][0], M[1][0]])  # local x axis in skeleton space
        col1 = np.array([M[0][1], M[1][1]])  # local y axis in skeleton space
        # source -> screen affine; source pixels top-left (u,v), center (dw/2, dh/2)
        # world = center_world + col0*(u-dw/2)/dw*dw? attachment width in skeleton units, image pixel width rw
        # pixel offset (u-dw/2) maps to local x units = (u-dw/2) * (dw/rw), then col0
        kx = dw / float(rw)
        ky = dh / float(rh)
        # screen = (ox + scale*cxw, oy - scale*cyw)
        # u contribution: s*col0.x*kx, s*col1.x*ky
        a00 = scale * col0[0] * kx
        a01 = -scale * col1[0] * ky
        a10 = -scale * col0[1] * kx
        a11 = scale * col1[1] * ky
        tx = ox + scale * cxw - a00 * (dw / 2.0) - a01 * (dh / 2.0)
        ty = oy - scale * cyw - a10 * (dw / 2.0) - a11 * (dh / 2.0)
        Aff = np.array([[a00, a01, tx], [a10, a11, ty]], dtype=np.float64)
        # premultiply alpha composite via warpAffine on RGBA (premultiply to avoid dark fringes)
        src = part.astype(np.float32)
        a = src[..., 3:4] / 255.0
        pm = np.concatenate([src[..., :3] * a, src[..., 3:4]], axis=2)
        warped = cv2.warpAffine(pm, Aff, (W, H), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT, borderValue=(0,0,0,0))
        wa = warped[..., 3:4] / 255.0
        # composite over canvas (canvas opaque)
        canvas[..., :3] = warped[..., :3] + canvas[..., :3] * (1.0 - wa)
        canvas[..., 3:4] = np.maximum(canvas[..., 3:4], warped[..., 3:4])
    return Image.fromarray(np.clip(canvas[..., :3], 0, 255).astype(np.uint8), "RGB")


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    data = json.load(open(os.path.join(SPINE_DIR, "vincent.json"), encoding="utf-8"))
    regions = parse_atlas(os.path.join(SPINE_DIR, "vincent.atlas"))
    atlas_img = np.asarray(Image.open(os.path.join(SPINE_DIR, "vincent.png")).convert("RGBA"))

    jobs = [
        ("Idle", "rational", 4),
        ("Attack", "rational", 6),
        ("Skill", "rational", 4),
        ("Power", "rational", 5),
        ("Hit", "rational", 4),
        ("Die", "rational", 5),
        ("Palette", "rational", 5),
        ("PaletteFrenzy", "frenzy", 5),
        ("SwitchToFrenzy", "frenzy", 6),
        ("SwitchToRational", "rational", 6),
    ]
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 16)
    except Exception:
        font = ImageFont.load_default()

    frames_all = []
    for anim_name, skin, n in jobs:
        dur = anim_duration(data, anim_name)
        frames = []
        for i in range(n):
            t = dur * i / max(1, n - 1) if n > 1 else 0.0
            im = render_frame(data, atlas_img, regions, skin, anim_name, t)
            frames.append((t, im))
        frames_all.extend([(anim_name, t, im) for t, im in frames])
        # per-anim sheet
        w, h = frames[0][1].size
        sheet = Image.new("RGB", (w * n, h + 26), (30, 30, 36))
        d = ImageDraw.Draw(sheet)
        for i, (t, im) in enumerate(frames):
            sheet.paste(im, (i * w, 0))
            d.text((i * w + 6, h + 4), "%s  t=%.2fs" % (anim_name, t), font=font, fill=(235, 226, 205))
        sheet.save(os.path.join(OUT_DIR, anim_name + ".png"))
        print("preview", anim_name, "dur", round(dur, 2), "size", frames[0][1].size)

    # static skin comparison
    r = render_frame(data, atlas_img, regions, "rational", "Idle", 0.0)
    f = render_frame(data, atlas_img, regions, "frenzy", "Idle", 0.0)
    w, h = r.size
    comp = Image.new("RGB", (w * 2, h + 26), (30, 30, 36))
    comp.paste(r, (0, 0)); comp.paste(f, (w, 0))
    d = ImageDraw.Draw(comp)
    d.text((6, h + 4), "rational", font=font, fill=(235, 226, 205))
    d.text((w + 6, h + 4), "frenzy", font=font, fill=(235, 226, 205))
    comp.save(os.path.join(OUT_DIR, "skin_compare.png"))
    print("saved previews ->", OUT_DIR)


if __name__ == "__main__":
    main()
