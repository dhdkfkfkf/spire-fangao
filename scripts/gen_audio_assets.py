#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""生成数学家梵高的战斗 UI 音效（OGG Vorbis）。

输出：
  src/main/resources/fangaoResources/audio/sfx/enter_frenzy.ogg
  src/main/resources/fangaoResources/audio/sfx/switch_rational.ogg
  src/main/resources/fangaoResources/audio/sfx/palette_click.ogg
  src/main/resources/fangaoResources/audio/sfx/palette_confirm.ogg

运行：python scripts/gen_audio_assets.py
需要：numpy、scipy、ffmpeg（libvorbis）
"""
import math
import os
import shutil
import subprocess
import tempfile
import wave

import numpy as np
from scipy.signal import butter, sosfilt

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "fangaoResources", "audio", "sfx")
SR = 44100


def t_grid(dur):
    n = int(SR * dur)
    return np.linspace(0.0, dur, n, endpoint=False), n


def env_exp(t, attack, decay):
    return (1.0 - np.exp(-t / max(attack, 1e-4))) * np.exp(-t / max(decay, 1e-4))


def add(buf, start, sig, pan=0.0):
    i = int(start * SR)
    if i >= buf.shape[0]:
        return
    n = min(len(sig), buf.shape[0] - i)
    if n <= 0:
        return
    left = math.sqrt((1.0 - pan) * 0.5)
    right = math.sqrt((1.0 + pan) * 0.5)
    buf[i:i + n, 0] += sig[:n] * left
    buf[i:i + n, 1] += sig[:n] * right


def bell(freq, dur, decay=6.0, amp=0.25, attack=0.006, partials=(1.0, 2.0, 3.01, 4.2)):
    t, _ = t_grid(dur)
    sig = np.zeros_like(t)
    for i, ratio in enumerate(partials):
        f = freq * ratio
        if f > SR * 0.45:
            continue
        w = 1.0 / (i + 1.0) ** 1.7
        sig += w * np.sin(2 * np.pi * f * t + 0.3 * i) * np.exp(-t * (decay + i * 2.2))
    sig *= (1.0 - np.exp(-t / max(attack, 1e-4)))
    sig *= amp
    fade = int(SR * 0.03)
    if len(sig) > fade:
        sig[-fade:] *= np.linspace(1.0, 0.0, fade)
    return sig


def noise_band(dur, lo, hi, attack, decay, amp, seed=1):
    rng = np.random.default_rng(seed)
    t, n = t_grid(dur)
    x = rng.standard_normal(n)
    sos = butter(2, [lo / (SR / 2.0), hi / (SR / 2.0)], btype='bandpass', output='sos')
    x = sosfilt(sos, x)
    x *= env_exp(t, attack, decay) * amp
    fade = int(SR * 0.02)
    if len(x) > fade:
        x[-fade:] *= np.linspace(1.0, 0.0, fade)
    return x


def low_thump(dur=0.42, f0=95.0, f1=42.0, amp=0.65):
    t, _ = t_grid(dur)
    frac = t / dur
    freq = f0 * (f1 / f0) ** frac
    phase = 2 * np.pi * np.cumsum(freq) / SR
    sig = np.sin(phase) * np.exp(-t * 9.5) * (1.0 - np.exp(-t / 0.006))
    sig += 0.25 * np.sin(2 * phase) * np.exp(-t * 15.0)
    sig = np.tanh(sig * 1.6) * amp
    fade = int(SR * 0.03)
    if len(sig) > fade:
        sig[-fade:] *= np.linspace(1.0, 0.0, fade)
    return sig


def gliss(dur, f0, f1, attack, decay, amp, shape='sine'):
    t, _ = t_grid(dur)
    freq = f0 * (f1 / f0) ** (t / dur)
    phase = 2 * np.pi * np.cumsum(freq) / SR
    if shape == 'triangle':
        raw = 2.0 / np.pi * np.arcsin(np.sin(phase))
    else:
        raw = np.sin(phase)
    sig = raw * env_exp(t, attack, decay) * amp
    fade = int(SR * 0.025)
    if len(sig) > fade:
        sig[-fade:] *= np.linspace(1.0, 0.0, fade)
    return sig


def normalize(buf, peak=0.82):
    m = float(np.max(np.abs(buf)))
    if m > 1e-6:
        buf *= peak / m
    return buf


def stereo_delay(sig, delay_ms=7.0, mix=0.18):
    """轻微 Haas 宽度，避免单声道干瘪。"""
    d = int(SR * delay_ms / 1000.0)
    out = np.zeros((len(sig) + d, 2), dtype=np.float64)
    out[:len(sig), 0] += sig * (1.0 - mix)
    out[:len(sig), 1] += sig * (1.0 - mix)
    out[d:d + len(sig), 1] += sig * mix
    return out


def write_ogg(name, buf):
    buf = np.clip(buf, -1.0, 1.0)
    pcm = np.int16(buf * 32767.0)
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        raise RuntimeError("ffmpeg not found")
    os.makedirs(OUT, exist_ok=True)
    out_path = os.path.join(OUT, name)
    with tempfile.TemporaryDirectory() as td:
        wav_path = os.path.join(td, "sfx.wav")
        with wave.open(wav_path, "wb") as w:
            w.setnchannels(2)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(pcm.tobytes())
        subprocess.run([
            ffmpeg, "-y", "-loglevel", "error", "-i", wav_path,
            "-c:a", "libvorbis", "-q:a", "4", out_path
        ], check=True)
    print("saved", out_path)


def gen_enter_frenzy():
    dur = 0.95
    buf = np.zeros((int(SR * dur), 2), dtype=np.float64)
    add(buf, 0.015, low_thump(0.45, 95.0, 40.0, 0.72), 0.0)
    add(buf, 0.0, noise_band(0.62, 260.0, 2400.0, 0.035, 0.22, 0.34, seed=11), -0.45)
    add(buf, 0.04, noise_band(0.55, 900.0, 5200.0, 0.05, 0.2, 0.19, seed=12), 0.45)
    add(buf, 0.02, gliss(0.42, 196.0, 784.0, 0.03, 0.22, 0.16, 'triangle'), 0.0)
    notes = [(523.25, 0.04, 0.24), (783.99, 0.09, 0.19),
             (1046.5, 0.145, 0.15), (1568.0, 0.21, 0.10)]
    for f, st, a in notes:
        add(buf, st, bell(f, 0.55, decay=7.5, amp=a, attack=0.008,
                          partials=(1.0, 2.0, 3.0, 4.2)), 0.0)
    add(buf, 0.22, noise_band(0.38, 2500.0, 7000.0, 0.02, 0.12, 0.09, seed=13), 0.2)
    return normalize(buf, 0.84)


def gen_switch_rational():
    dur = 0.82
    buf = np.zeros((int(SR * dur), 2), dtype=np.float64)
    for st, pan in [(0.02, -0.25), (0.30, 0.25)]:
        t, _ = t_grid(0.05)
        tick = np.sin(2 * np.pi * 1760.0 * t) * np.exp(-t * 150.0)
        tick += 0.35 * np.sin(2 * np.pi * 2637.0 * t) * np.exp(-t * 190.0)
        add(buf, st, tick * 0.11, pan)
    notes = [(1046.5, 0.00, 0.21), (783.99, 0.085, 0.22),
             (659.25, 0.17, 0.24), (523.25, 0.255, 0.26)]
    for f, st, a in notes:
        add(buf, st, bell(f, 0.58, decay=6.0, amp=a, attack=0.008,
                          partials=(1.0, 2.0, 2.99)), -0.15 + st * 0.5)
    t, _ = t_grid(0.78)
    pad = (np.sin(2 * np.pi * 130.8 * t) + 0.35 * np.sin(2 * np.pi * 196.0 * t))
    pad *= env_exp(t, 0.12, 0.34) * 0.10
    add(buf, 0.0, pad, 0.0)
    add(buf, 0.02, noise_band(0.55, 300.0, 1800.0, 0.08, 0.2, 0.10, seed=21), -0.3)
    add(buf, 0.10, noise_band(0.45, 1200.0, 4500.0, 0.06, 0.16, 0.06, seed=22), 0.35)
    return normalize(buf, 0.72)


def gen_palette_click():
    dur = 0.24
    buf = np.zeros((int(SR * dur), 2), dtype=np.float64)
    t, _ = t_grid(0.09)
    tap = (np.sin(2 * np.pi * 520.0 * t) * np.exp(-t * 48.0)
           + 0.55 * np.sin(2 * np.pi * 860.0 * t) * np.exp(-t * 62.0)
           + 0.30 * np.sin(2 * np.pi * 1540.0 * t) * np.exp(-t * 88.0))
    tap *= (1.0 - np.exp(-t / 0.003)) * 0.42
    add(buf, 0.0, tap, 0.0)
    add(buf, 0.0, noise_band(0.06, 900.0, 5200.0, 0.002, 0.012, 0.23, seed=31), 0.15)
    t2, _ = t_grid(0.13)
    dab = np.sin(2 * np.pi * 360.0 * t2) * np.exp(-t2 * 32.0) * (1 - np.exp(-t2 / 0.008))
    add(buf, 0.025, dab * 0.16, -0.2)
    add(buf, 0.03, noise_band(0.12, 450.0, 1700.0, 0.01, 0.05, 0.07, seed=32), 0.0)
    return normalize(buf, 0.78)


def gen_palette_confirm():
    dur = 0.58
    buf = np.zeros((int(SR * dur), 2), dtype=np.float64)
    add(buf, 0.0, noise_band(0.32, 380.0, 2000.0, 0.045, 0.11, 0.22, seed=41), -0.35)
    add(buf, 0.015, noise_band(0.30, 1200.0, 4800.0, 0.05, 0.1, 0.10, seed=42), 0.35)
    add(buf, 0.03, bell(587.33, 0.42, decay=7.0, amp=0.24, attack=0.005,
                        partials=(1.0, 2.0, 3.0, 4.0)), -0.1)
    add(buf, 0.145, bell(880.0, 0.40, decay=7.5, amp=0.19, attack=0.005,
                         partials=(1.0, 2.0, 3.0)), 0.15)
    add(buf, 0.21, bell(1760.0, 0.28, decay=11.0, amp=0.07, attack=0.004,
                        partials=(1.0, 2.0)), 0.2)
    return normalize(buf, 0.74)


def main():
    write_ogg("enter_frenzy.ogg", gen_enter_frenzy())
    write_ogg("switch_rational.ogg", gen_switch_rational())
    write_ogg("palette_click.ogg", gen_palette_click())
    write_ogg("palette_confirm.ogg", gen_palette_confirm())


if __name__ == "__main__":
    main()
