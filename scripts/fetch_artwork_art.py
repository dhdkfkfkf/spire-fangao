#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""下载梵高公版高清画作（Wikimedia Commons）并裁切为 24 张著作牌卡图。

输出：
  art/artworks/raw/<Key>.jpg            原始下载图（约 1280px 宽）
  src/main/resources/.../cards/<Key>.png    250x190 卡图
  src/main/resources/.../cards/<Key>_p.png  500x380 大图预览
  art/artworks/artwork_art_sheet.png    检查拼图
"""
import argparse
import concurrent.futures
import json
import os
import time
import urllib.parse
import urllib.request
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW_DIR = os.path.join(ROOT, "art", "artworks", "raw")
META_DIR = os.path.join(ROOT, "art", "artworks")
CARDS_DIR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cards")
UA = "FangaoModArtFetcher/1.0 (Slay the Spire mod; local developer)"

# key: (Wikimedia Commons file name, focus_x, focus_y, source note)
# focus 为 4:3 裁切时对齐的原图相对坐标 (0~1)，用于竖幅/横幅保留主体。
ARTWORKS = {
    "Sunflowers": ("Vincent van Gogh - Sunflowers (1888, National Gallery London).jpg", 0.50, 0.47, "National Gallery London, F454"),
    "WheatfieldWithCrows": ("Vincent van Gogh - Wheatfield with crows - Google Art Project.jpg", 0.50, 0.50, "Van Gogh Museum, F779"),
    "TheSower": ("Vincent van Gogh - The sower - Google Art Project.jpg", 0.50, 0.48, "Kröller-Müller, F422"),
    "SkullWithCigarette": ("Vincent van Gogh - Head of a skeleton with a burning cigarette - Google Art Project.jpg", 0.50, 0.58, "Van Gogh Museum, F212"),
    "ReaperInWheatfield": ("Vincent van Gogh - Wheatfield with a reaper - Google Art Project.jpg", 0.50, 0.50, "Van Gogh Museum, F618"),
    "TheYellowHouse": ("Vincent van Gogh - The yellow house ('The street').jpg", 0.50, 0.52, "Van Gogh Museum, F464"),
    "SunflowersInVase": ("Sunflowers - Vincent van Gogh (Munich version).jpg", 0.50, 0.46, "Neue Pinakothek, F456"),
    "TheMulberryTree": ("The Mulberry Tree by Vincent van Gogh.jpg", 0.50, 0.52, "Norton Simon, F637"),
    "TheStarryNight": ("Van Gogh - Starry Night - Google Art Project.jpg", 0.52, 0.50, "MoMA, F612"),
    "Irises": ("Irises-Vincent van Gogh.jpg", 0.50, 0.46, "Getty, F608"),
    "AlmondBlossom": ("Vincent van Gogh - Almond blossom - Google Art Project.jpg", 0.50, 0.48, "Van Gogh Museum, F671"),
    "EternalGate": ("At Eternity's Gate - Vincent Van Gogh.jpg", 0.50, 0.48, "Kröller-Müller, F702"),
    "NightCafe": ("Van Gogh - The Night Café (1888).jpg", 0.50, 0.55, "Yale University Art Gallery, F463"),
    "RedVineyard": ("Vincent van Gogh - Red Vineyard at Arles (1888).jpg", 0.50, 0.52, "Pushkin Museum, F495"),
    "ThePotatoEaters": ("Vincent van Gogh - The potato eaters - Google Art Project.jpg", 0.52, 0.48, "Van Gogh Museum, F82"),
    "PortraitOfDrGachet": ("Vincent van Gogh - Dr Paul Gachet - Google Art Project.jpg", 0.48, 0.42, " Musée d'Orsay, F753"),
    "StarryNightOverRhone": ("Starry Night Over the Rhone.jpg", 0.52, 0.52, "Musée d'Orsay, F474"),
    "BedroomInArles": ("Vincent van Gogh - De slaapkamer - Google Art Project.jpg", 0.50, 0.52, "Van Gogh Museum, F482"),
    "OliveTrees": ("Vincent van Gogh - Olive Trees - Google Art Project.jpg", 0.50, 0.50, "Nelson-Atkins / Google Art Project"),
    "Cypresses": ("Cypresses (Van Gogh).jpg", 0.50, 0.50, "Metropolitan Museum of Art, F613"),
    "SelfPortrait": ("Vincent van Gogh - Self-Portrait - Google Art Project.jpg", 0.50, 0.38, "Musée d'Orsay, F627"),
    "SelfPortraitBandagedEar": ("Vincent van Gogh - Self-Portrait with Bandaged Ear 1889 - Google Art Project.jpg", 0.52, 0.38, "Courtauld Institute, F527"),
    "CafeTerraceAtNight": ("Van Gogh - Terrasse des Cafés an der Place du Forum in Arles am Abend1.jpeg", 0.50, 0.42, "Kröller-Müller, F467"),
    "WheatfieldUnderThunderclouds": ("Vincent van Gogh - Wheatfield under thunderclouds - Google Art Project.jpg", 0.50, 0.50, "Van Gogh Museum, F778"),
}


def file_url(commons_name):
    quoted = urllib.parse.quote(commons_name.replace(" ", "_"))
    return "https://commons.wikimedia.org/wiki/Special:FilePath/" + quoted + "?width=1280"


def download_one(item):
    key, (name, fx, fy, note) = item
    out = os.path.join(RAW_DIR, key + ".jpg")
    if os.path.exists(out) and os.path.getsize(out) > 15000:
        return key, out, "cached"
    last_err = None
    for attempt in range(4):
        try:
            req = urllib.request.Request(file_url(name), headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=60) as r:
                data = r.read()
            if len(data) < 5000:
                raise RuntimeError("too small: %d bytes" % len(data))
            tmp = out + ".part"
            with open(tmp, "wb") as f:
                f.write(data)
            os.replace(tmp, out)
            return key, out, "downloaded %d KB" % (len(data) // 1024)
        except Exception as e:
            last_err = e
            time.sleep(3 + attempt * 4)
    return key, None, "FAILED: %s" % last_err


# 个别原图带画框/边缘，需要先裁掉画框再按 4:3 取景：(left, top, right, bottom) 归一化坐标。
INNER_CROPS = {
    "Cypresses": (0.13, 0.105, 0.87, 0.895),
}


def crop_to_4x3(im, focus_x=0.5, focus_y=0.5):
    w, h = im.size
    target = 250.0 / 190.0
    if w / float(h) > target:
        nw = int(round(h * target))
        nh = h
        left = int(round(focus_x * w - nw / 2.0))
        left = max(0, min(w - nw, left))
        top = 0
    else:
        nw = w
        nh = int(round(w / target))
        top = int(round(focus_y * h - nh / 2.0))
        top = max(0, min(h - nh, top))
        left = 0
    return im.crop((left, top, left + nw, top + nh))


def process():
    os.makedirs(META_DIR, exist_ok=True)
    ok = 0
    for key, (name, fx, fy, note) in ARTWORKS.items():
        raw = os.path.join(RAW_DIR, key + ".jpg")
        if not os.path.exists(raw):
            print("MISSING raw", key)
            continue
        im = Image.open(raw).convert("RGB")
        if key in INNER_CROPS:
            l, t, r, b = INNER_CROPS[key]
            w, h = im.size
            im = im.crop((int(l * w), int(t * h), int(r * w), int(b * h)))
        art = crop_to_4x3(im, fx, fy)
        art.resize((250, 190), Image.LANCZOS).save(os.path.join(CARDS_DIR, key + ".png"))
        art.resize((500, 380), Image.LANCZOS).save(os.path.join(CARDS_DIR, key + "_p.png"))
        ok += 1
    print("processed", ok, "artwork cards")
    build_sheet()


def build_sheet():
    keys = list(ARTWORKS.keys())
    cols, cw, ch, pad, label_h = 4, 250, 190, 16, 24
    rows = (len(keys) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cw + (cols + 1) * pad, rows * (ch + label_h) + (rows + 1) * pad),
                      (34, 32, 40))
    d = ImageDraw.Draw(sheet)
    try:
        f = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 14)
    except Exception:
        f = ImageFont.load_default()
    for i, k in enumerate(keys):
        p = os.path.join(CARDS_DIR, k + ".png")
        if not os.path.exists(p):
            continue
        r, c = divmod(i, cols)
        x = pad + c * (cw + pad)
        y = pad + r * (ch + label_h + pad)
        sheet.paste(Image.open(p).convert("RGB"), (x, y))
        d.text((x + 2, y + ch + 4), k, font=f, fill=(235, 226, 205))
    out = os.path.join(META_DIR, "artwork_art_sheet.png")
    sheet.save(out)
    print("sheet ->", out)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--fetch", action="store_true")
    ap.add_argument("--process", action="store_true")
    ap.add_argument("--workers", type=int, default=2)
    a = ap.parse_args()
    os.makedirs(RAW_DIR, exist_ok=True)
    if a.fetch:
        results = []
        with concurrent.futures.ThreadPoolExecutor(max_workers=a.workers) as ex:
            futs = [ex.submit(download_one, item) for item in ARTWORKS.items()]
            for fut in concurrent.futures.as_completed(futs):
                key, path, msg = fut.result()
                print(key, msg, flush=True)
                results.append({"key": key, "ok": path is not None, "msg": msg})
        with open(os.path.join(META_DIR, "download_results.json"), "w", encoding="utf-8") as f:
            json.dump(results, f, ensure_ascii=False, indent=2)
    if a.process:
        process()
    if not a.fetch and not a.process:
        process()


if __name__ == "__main__":
    main()
