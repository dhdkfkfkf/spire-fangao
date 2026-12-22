# -*- coding: utf-8 -*-
"""文森特卡图批量出图（Krea-2 Turbo + darkbrush LoRA）。

用法：
  python scripts/gen_card_art.py --prompt-file art/prompts.txt --out E:/ComfyUI/ComfyUI/output/fangao
  python scripts/gen_card_art.py --prompt "A ..." --name sketchdefense

prompts.txt 每行：文件名<TAB>英文主体描述（不含风格后缀，脚本自动追加规范后缀）。
"""
import argparse
import json
import os
import subprocess
import sys

COMFY = r"E:/ComfyUI"
KREA = os.path.join(COMFY, "krea_gen.py")

NEG = ("photorealistic, photography, 3D render, CGI, smooth digital painting, airbrushed, "
       "symmetrical magic circle, rune circle, geometric mandala, flat vector art, clean icon, UI element, "
       "desaturated, grey palette, muddy colors, blurry subject, pure abstract, "
       "text, letters, logo, watermark, frame, border, "
       "red seal, red stamp, seal stamp, chop, chinese seal, artist signature, "
       "paper margin, white paper border, blank white area")

TAIL = ("The subject has a clearly defined readable silhouette with strong dark contour lines. "
        "High-saturation crimson red, cadmium yellow and ultramarine blue in bold clashing contrast. "
        "Rough free brushwork, heavy impasto paint buildup, visible palette-knife scrapes. "
        "Background mixing wet-on-wet watercolor blooms and bleeding pigment with thick oil impasto, "
        "painted edge to edge with no blank paper margin. Exaggerated dramatic lighting, "
        "light emerging from within the scene. Expressionist painting, semi-abstract forms but the "
        "object stays unmistakable, painterly texture over detail. Subject centered and filling the "
        "frame, readable at small card size. 4:3 landscape composition, full bleed artwork.")


def gen(name, subject, out_prefix, seed, size, lora_strength):
    prompt = "%s %s avoid: %s" % (subject.strip(), TAIL, NEG)
    cmd = [sys.executable, KREA,
           "--prompt", prompt,
           "--size", size,
           "--seed", str(seed),
           "--lora-strength", str(lora_strength),
           "--prefix", "%s/%s" % (out_prefix, name)]
    print("[gen]", name, flush=True)
    r = subprocess.run(cmd, cwd=COMFY, capture_output=True, text=True)
    if r.returncode != 0:
        print(r.stdout[-800:], r.stderr[-800:], file=sys.stderr)
        return None
    try:
        data = json.loads(r.stdout[r.stdout.index("{"):])
        img = data["images"][0]
        print("  ok %.1fs %s" % (data["seconds"], img), flush=True)
        return img
    except Exception:
        print(r.stdout[-500:], file=sys.stderr)
        return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--prompt")
    ap.add_argument("--name")
    ap.add_argument("--prompt-file")
    ap.add_argument("--out", default="fangao")
    ap.add_argument("--seed", type=int, default=20261221)
    ap.add_argument("--size", default="1024x768")
    ap.add_argument("--lora-strength", type=float, default=0.5)
    a = ap.parse_args()

    jobs = []
    if a.prompt and a.name:
        jobs.append((a.name, a.prompt))
    if a.prompt_file:
        with open(a.prompt_file, encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not line or line.startswith("#"):
                    continue
                parts = line.split("\t")
                if len(parts) < 2:
                    continue
                jobs.append((parts[0].strip(), parts[1].strip()))
    if not jobs:
        sys.exit("没有任务：用 --prompt/--name 或 --prompt-file")

    results = {}
    for name, subject in jobs:
        img = gen(name, subject, a.out, a.seed, a.size, a.lora_strength)
        if img:
            results[name] = img
    print(json.dumps(results, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
