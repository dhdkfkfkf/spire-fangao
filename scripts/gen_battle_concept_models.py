#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""战斗立绘概念：用指定模型跑理性 / 狂热双态（与 Z-Image 第一轮同提示词 / seed）。"""
import argparse
import json
import os
import subprocess
import sys
import time

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from gen_battle_concept_v2 import POS_RATIONAL, POS_FRENZY, NEG_RATIONAL, NEG_FRENZY
from gen_battle_concept import OUT  # noqa

COMFY = r"E:/ComfyUI"
SEED = "20261221"
SIZE = "832x1216"


def run(model, state, seed):
    pos = POS_RATIONAL if state == "rational" else POS_FRENZY
    neg = NEG_RATIONAL if state == "rational" else NEG_FRENZY
    prefix = "fangao-concept/v2_%s_%s_%s" % (model, state, seed)
    if model == "moss":
        cmd = [sys.executable, "moss_gen.py",
               "--prompt", pos + " Avoid: " + neg,
               "--negative", neg,
               "--size", SIZE, "--seed", seed,
               "--steps", "25", "--cfg", "2.5",
               "--sampler", "er_sde", "--scheduler", "simple",
               "--prefix", prefix]
    elif model == "anima":
        cmd = [sys.executable, "anima_gen.py",
               "--prompt", pos,
               "--negative", neg,
               "--workflow", "fast",
               "--size", SIZE, "--seed", seed,
               "--prefix", prefix]
    elif model == "krea":
        cmd = [sys.executable, "krea_gen.py",
               "--prompt", pos + " avoid: " + neg,
               "--size", SIZE, "--seed", seed,
               "--steps", "8", "--cfg", "1.0",
               "--sampler", "euler", "--scheduler", "simple",
               "--lora-strength", "0.5",
               "--prefix", prefix]
    elif model == "zimage":
        cmd = [sys.executable, "zimage_gen.py",
               "--prompt", pos + " Avoid: " + neg,
               "--size", SIZE, "--seed", seed,
               "--prefix", prefix]
    else:
        raise ValueError(model)
    t0 = time.time()
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=900)
    elapsed = time.time() - t0
    if r.returncode != 0:
        raise RuntimeError((r.stderr or r.stdout)[-1200:])
    data = json.loads(r.stdout[r.stdout.index("{"):])
    imgs = data.get("images") or []
    if not imgs:
        raise RuntimeError(r.stdout[-500:])
    img = imgs[0]
    print("%s %s seed %s ok %.1fs -> %s" % (model, state, seed, elapsed, img), flush=True)
    return {"model": model, "state": state, "seed": seed, "seconds": round(elapsed, 1), "image": img}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", required=True, choices=["moss", "anima", "krea", "zimage"])
    ap.add_argument("--seeds", default=SEED)
    ap.add_argument("--states", default="rational,frenzy")
    a = ap.parse_args()
    os.makedirs(OUT, exist_ok=True)
    seeds = [s.strip() for s in a.seeds.split(",") if s.strip()]
    states = [s.strip() for s in a.states.split(",") if s.strip()]
    results = []
    for st in states:
        for sd in seeds:
            try:
                results.append(run(a.model, st, sd))
            except Exception as e:
                print("FAIL", a.model, st, sd, e, flush=True)
    path = os.path.join(OUT, "v2_%s_results.json" % a.model)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(results, f, ensure_ascii=False, indent=2)
    print("saved", path)


if __name__ == "__main__":
    main()
