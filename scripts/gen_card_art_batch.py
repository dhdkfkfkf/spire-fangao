#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""文森特全卡图批量生成：MOSS-Image + Krea-2 LoRA 0.5。

读取 art/card_prompts.tsv，调用本地 ComfyUI 出图到
E:/ComfyUI/ComfyUI/output/fangao-cards/<model>/<name>_00001_.png。

支持断点续跑（已有输出自动跳过）。
"""
import argparse
import glob
import json
import os
import subprocess
import sys
import time
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TSV = os.path.join(ROOT, "art", "card_prompts.tsv")
LOG = os.path.join(ROOT, "art", "gen_log.jsonl")
COMFY = r"E:/ComfyUI"
OUT_ROOT = r"E:/ComfyUI/ComfyUI/output/fangao-cards"
MOSS = os.path.join(COMFY, "moss_gen.py")

TAIL = (
    "Post-Impressionist oil painting in the manner of Vincent van Gogh: "
    "short thick directional impasto strokes, comma-like dabs and rhythmic hatching, "
    "turbulent swirling brushwork, confident dark contour outlines, visible canvas weave and heavy paint ridges. "
    "Palette of ultramarine and cobalt blue, chrome yellow, vivid orange, viridian green and burnt sienna, "
    "with intense complementary contrast and emotionally charged color. "
    "Hand-painted alla prima oil on canvas, expressive, slightly restless energy, "
    "unmistakably Van Gogh's brush language. The brushstrokes build the form itself. "
    "Clear readable silhouette, subject centered filling the frame, readable at small card size. "
    "4:3 landscape composition, full bleed artwork, painted edge to edge."
)

NEG = (
    "photorealism, 3D rendering, generic fantasy concept art, watercolor aesthetics, "
    "clean vector graphics, sterile geometric designs, smooth digital airbrushing, "
    "anime, cartoon, smooth gradients, blurry subject, pure abstract, "
    "text, letters, logo, watermark, frame, border, "
    "red seal, red stamp, chinese seal, artist signature, paper margin, blank white area, "
    "nsfw, worst quality, low quality, jpeg artifact"
)
NO_FIGURE = "human figure, person, character portrait, people, crowd"


def load_jobs():
    jobs = []
    with open(TSV, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) != 4:
                print("skip malformed:", line[:80], file=sys.stderr)
                continue
            name, model, figures, subject = parts
            jobs.append({
                "name": name.strip(),
                "model": model.strip(),
                "figures": figures.strip() == "1",
                "subject": subject.strip(),
            })
    return jobs


def find_existing(name, model):
    pat = os.path.join(OUT_ROOT, model, name + "_*.png")
    hits = sorted(glob.glob(pat))
    return hits[0] if hits else None


def log(rec):
    os.makedirs(os.path.dirname(LOG), exist_ok=True)
    with open(LOG, "a", encoding="utf-8") as f:
        f.write(json.dumps(rec, ensure_ascii=False) + "\n")


def run_job(job, timeout=900, size="1024x768"):
    name = job["name"]
    model = job["model"]
    neg = NEG + ("" if job["figures"] else ", " + NO_FIGURE)
    subject = " ".join(job["subject"].split())
    seed = 20261221 + (zlib.crc32(name.encode("utf-8")) % 90000)
    prefix = "fangao-cards/%s/%s" % (model, name)

    if model == "moss":
        cmd = [sys.executable, MOSS,
               "--prompt", subject + " " + TAIL,
               "--negative", neg,
               "--size", size,
               "--seed", str(seed),
               "--steps", "25",
               "--cfg", "2.5",
               "--sampler", "er_sde",
               "--scheduler", "simple",
               "--prefix", prefix]
    else:
        raise ValueError("only MOSS is enabled now: " + model)

    t0 = time.time()
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True, timeout=timeout)
    elapsed = time.time() - t0
    if r.returncode != 0:
        raise RuntimeError("exit %s: %s" % (r.returncode, (r.stderr or r.stdout)[-1200:]))
    out = r.stdout
    try:
        data = json.loads(out[out.index("{"):])
    except Exception:
        raise RuntimeError("bad json: " + out[-800:])
    images = data.get("images") or []
    if isinstance(images, str):
        images = [images]
    if not images:
        raise RuntimeError("no image path in output: " + out[-500:])
    img = images[0]
    if not os.path.exists(img):
        # moss_gen returns absolute path; normalize separators just in case
        img2 = img.replace("/", os.sep)
        if os.path.exists(img2):
            img = img2
        else:
            raise RuntimeError("image missing after generation: " + img)
    return {
        "name": name, "model": model, "seed": seed,
        "seconds": round(elapsed, 1), "image": img,
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--only", help="comma separated names")
    ap.add_argument("--model", choices=["moss", "all"], default="all")
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--size", default="1024x768")
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()

    jobs = load_jobs()
    only = set(x.strip() for x in a.only.split(",") if x.strip()) if a.only else None
    jobs = [j for j in jobs if j["model"] == "moss"]
    if only is not None:
        jobs = [j for j in jobs if j["name"] in only]
    if a.limit:
        jobs = jobs[:a.limit]

    total = len(jobs)
    done = 0
    failed = []
    for idx, job in enumerate(jobs, 1):
        if find_existing(job["name"], job["model"]):
            print("[%d/%d] skip existing %s (%s)" % (idx, total, job["name"], job["model"]), flush=True)
            continue
        if a.dry_run:
            print("[%d/%d] would gen %s (%s)" % (idx, total, job["name"], job["model"]), flush=True)
            continue
        print("[%d/%d] gen %s (%s) ..." % (idx, total, job["name"], job["model"]), flush=True)
        try:
            rec = run_job(job, size=a.size)
            rec["status"] = "ok"
            print("    ok %.1fs -> %s" % (rec["seconds"], rec["image"]), flush=True)
            done += 1
        except Exception as e:
            rec = {"name": job["name"], "model": job["model"], "status": "error", "error": str(e)}
            print("    FAIL: %s" % e, flush=True)
            failed.append(job["name"])
        log(rec)
    print("SUMMARY generated=%d failed=%d (%s)" % (done, len(failed), ",".join(failed)), flush=True)


if __name__ == "__main__":
    main()
