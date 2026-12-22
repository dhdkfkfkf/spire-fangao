#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成卡图总览拼图，便于逐张检查 MOSS 出图。"""
import json
import math
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CARDS = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "cards")
OUT = os.path.join(ROOT, "art", "card_assets", "previews")
STRINGS = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "localization", "zhs", "CardStrings.json")

SUBJECTS = [
    "RoughStroke2", "SketchDefense2", "GoldenRatio", "SpatulaTuning", "SketchDraft", "FractalAfterimage",
    "TrimEdge", "EmotionalFlood", "FinishingBlow", "DualTrackSwitch", "BlankBreath", "BlankStopBleed",
    "RulerStrike", "ToleranceCleave", "DivisionPierce", "TickCombo", "CharcoalJab", "BlurredStrike",
    "ScorchSweep", "SymmetricSlash", "RemainderStrike", "OverloadThrust", "DraftSwing", "GridShield",
    "BaseCalibration", "InkSample", "BrushWash", "ProjectionBarrier", "EchoGuard", "SealStopLoss",
    "FinalBreath", "PerspectiveSwap", "ZeroReset", "GoldenComposition", "StudioLamp", "FactorStrangle",
    "FrequencyCannon", "CrossSection", "PrimeRift", "HueSlash", "VortexRaid", "DiagonalCleave",
    "ScrapFlurry", "ChainBreakExecution", "ModulusRedirect", "CommonSupply", "FrameRecycle", "TuningAmplifier",
    "SymmetricGuard", "PhaseShuffle", "EmberRenewal", "GridLockdown", "CanvasFold", "ConcentricRings",
    "PigmentPrecipitation", "IgnitionThreshold", "MaterialReuse", "InverseLight", "StarMoonFinale",
    "OverlimitDeconstruct", "AbsoluteDivision", "SacrificialScroll", "AbyssVortex", "FinalExecution",
    "FullSpectrumRepaint", "TimeWhitespace", "MyriadReset", "CrazyResonance", "GeometrySanctuary",
    "InfiniteFractal", "SelfPortraitEngraving", "LossOfControlResonance", "AxiomEye", "EverBurningStudio",
]


def main():
    os.makedirs(OUT, exist_ok=True)
    names_zh = {}
    try:
        data = json.load(open(STRINGS, encoding="utf-8-sig"))
        for k, v in data.items():
            key = k.split(":")[-1]
            if key not in names_zh:
                names_zh[key] = v.get("NAME", key)
    except Exception:
        pass
    try:
        font_t = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 24)
        font_l = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 17)
    except Exception:
        font_t = ImageFont.load_default()
        font_l = ImageFont.load_default()

    per = 20
    cols = 4
    tile_w, tile_h = 380, 322
    label_h = 42
    pad = 18
    header_h = 66
    rows = math.ceil(per / cols)
    sheet_w = pad * (cols + 1) + tile_w * cols
    sheet_h = header_h + pad * (rows + 1) + (tile_h + label_h) * rows
    pages = math.ceil(len(SUBJECTS) / per)
    for page in range(pages):
        chunk = SUBJECTS[page * per:(page + 1) * per]
        sheet = Image.new("RGB", (sheet_w, sheet_h), (20, 21, 28))
        d = ImageDraw.Draw(sheet)
        d.text((pad, 18), "普通牌卡图检查 %d/%d（MOSS-Image · 250×190 放大预览）" % (page + 1, pages),
               font=font_t, fill=(242, 234, 216))
        for idx, name in enumerate(chunk):
            r, c = divmod(idx, cols)
            x = pad + c * (tile_w + pad)
            y = header_h + pad + r * (tile_h + label_h + pad)
            d.rounded_rectangle((x, y, x + tile_w, y + tile_h + label_h), radius=10, fill=(45, 48, 61))
            p = os.path.join(CARDS, name + ".png")
            if os.path.exists(p):
                im = Image.open(p).convert("RGB").resize((tile_w - 8, int((tile_w - 8) * 190 / 250)), Image.LANCZOS)
                sheet.paste(im, (x + 4, y + 4))
            zh = names_zh.get(name, name)
            d.text((x + 8, y + tile_h + 6), "%s  %s" % (zh, name), font=font_l, fill=(228, 218, 196))
        out = os.path.join(OUT, "card_art_sheet_%d.png" % (page + 1))
        sheet.save(out)
        print("saved", out)


if __name__ == "__main__":
    main()
