#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""把用户提供的通关视频转换成游戏可播放的逐帧图片 + OGG 音频。

游戏内置 libGDX 没有视频解码器，因此：
  - 视频 -> 24fps / 1280x720 JPEG 帧序列（运行时按时间逐帧加载、只保留当前帧纹理）
  - 音频 -> OGG Vorbis（Gdx.audio.newMusic 播放）

输出：
  src/main/resources/fangaoResources/images/scenes/video/f_0001.jpg ...
  src/main/resources/fangaoResources/audio/victory_ending.ogg
运行：python scripts/process_cutscene_video.py [视频路径]
"""
import os
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_SRC = (r"C:/Users/10797/Documents/WeChat Files/wxid_7p73wizoydg622/FileStorage/"
               r"File/2026-12/video_20261222_012314/video_20261222_012314.mp4")
OUT_FRAMES = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "images", "scenes", "video")
OUT_AUDIO_DIR = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "audio")
OUT_AUDIO = os.path.join(OUT_AUDIO_DIR, "victory_ending.ogg")
FPS = 24
WIDTH, HEIGHT = 1280, 720


def run(cmd):
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode != 0:
        raise RuntimeError((r.stderr or r.stdout)[-1600:])


def main():
    src = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("--") else DEFAULT_SRC
    if not os.path.exists(src):
        raise RuntimeError("missing video: " + src)

    os.makedirs(OUT_FRAMES, exist_ok=True)
    os.makedirs(OUT_AUDIO_DIR, exist_ok=True)
    for fn in os.listdir(OUT_FRAMES):
        if fn.startswith("f_") and fn.lower().endswith(".jpg"):
            os.remove(os.path.join(OUT_FRAMES, fn))

    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        raise RuntimeError("ffmpeg not found in PATH")
    run([
        ffmpeg, "-hide_banner", "-loglevel", "error", "-y",
        "-i", src,
        "-vf", "fps=%d,scale=%d:%d:flags=lanczos" % (FPS, WIDTH, HEIGHT),
        "-q:v", "4",
        os.path.join(OUT_FRAMES, "f_%04d.jpg"),
    ])
    run([
        ffmpeg, "-hide_banner", "-loglevel", "error", "-y",
        "-i", src, "-vn",
        "-c:a", "libvorbis", "-q:a", "4",
        OUT_AUDIO,
    ])

    frames = sorted(f for f in os.listdir(OUT_FRAMES) if f.endswith(".jpg"))
    total = sum(os.path.getsize(os.path.join(OUT_FRAMES, f)) for f in frames)
    print("frames:", len(frames), "fps:", FPS, "size: %.1f MB" % (total / 1048576.0))
    print("audio:", OUT_AUDIO, "%.2f MB" % (os.path.getsize(OUT_AUDIO) / 1048576.0))
    print("duration: %.3f s" % (len(frames) / float(FPS)))


if __name__ == "__main__":
    main()
