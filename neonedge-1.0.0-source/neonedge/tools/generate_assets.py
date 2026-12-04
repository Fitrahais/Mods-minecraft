#!/usr/bin/env python3
"""Membuat ulang suara dan gambar bawaan mod (semuanya buatan sendiri).

Butuh numpy, Pillow, dan ffmpeg (libvorbis). Jalankan dari root proyek:
    python3 tools/generate_assets.py
"""
import pathlib
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/neonedge"
RATE = 44100
rng = np.random.default_rng(7)


def t(seconds):
    return np.linspace(0, seconds, int(RATE * seconds), endpoint=False)


def sweep(x, start, end):
    freq = start * (end / start) ** (x / x[-1])
    return np.sin(2 * np.pi * np.cumsum(freq) / RATE)


def lowpass(signal, width):
    return np.convolve(signal, np.ones(width) / width, mode="same")


def zap():
    x = t(0.45)
    buzz = np.sign(sweep(x, 1800, 140)) * 0.5
    crackle = rng.uniform(-1, 1, x.size) * (rng.random(x.size) > 0.6)
    return (buzz + crackle * 0.5) * np.exp(-x * 8)


def boom():
    x = t(0.9)
    noise = lowpass(rng.uniform(-1, 1, x.size), 60) * 4
    return (sweep(x, 110, 35) + noise) * np.exp(-x * 5)


def shatter():
    x = t(0.7)
    out = np.zeros(x.size)
    for _ in range(26):
        start = int(rng.random() ** 2 * x.size * 0.6)
        length = x.size - start
        ping = np.sin(2 * np.pi * rng.uniform(2200, 7800) * x[:length])
        out[start:] += ping * np.exp(-x[:length] * rng.uniform(14, 40)) * rng.uniform(0.2, 1)
    return out


def soul():
    x = t(1.3)
    vibrato = np.sin(2 * np.pi * 5.5 * x) * 6
    phase = 2 * np.pi * np.cumsum(300 + x * 220 + vibrato) / RATE
    breath = lowpass(rng.uniform(-1, 1, x.size), 14)
    envelope = np.sin(np.pi * x / x[-1]) ** 1.5
    return (np.sin(phase) + 0.4 * np.sin(phase * 1.5) + breath) * envelope


def chime():
    x = t(0.8)
    out = np.zeros(x.size)
    for i, freq in enumerate((880, 1108.7, 1318.5)):
        start = int(i * 0.07 * RATE)
        part = x[: x.size - start]
        out[start:] += (np.sin(2 * np.pi * freq * part) + 0.3 * np.sin(4 * np.pi * freq * part)) * np.exp(-part * 6)
    return out


def write_ogg(name, signal):
    signal = signal / np.max(np.abs(signal)) * 0.8
    fade = int(RATE * 0.01)
    signal[-fade:] *= np.linspace(1, 0, fade)
    target = ASSETS / "sounds/kill" / f"{name}.ogg"
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        path = pathlib.Path(folder) / "a.wav"
        with wave.open(str(path), "wb") as out:
            out.setnchannels(1)
            out.setsampwidth(2)
            out.setframerate(RATE)
            out.writeframes((signal * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(path), "-c:a", "libvorbis",
                        "-q:a", "4", "-map_metadata", "-1", str(target)], check=True)


def pixel_art(rows, palette):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, row
        for x, char in enumerate(row):
            if char != ".":
                image.putpixel((x, y), palette[char])
    return image


def presets():
    folder = ASSETS / "presets"
    folder.mkdir(parents=True, exist_ok=True)
    palette = {
        "k": (10, 12, 24, 255), "c": (45, 240, 255, 255), "w": (235, 255, 255, 255),
        "m": (255, 43, 214, 255), "p": (124, 92, 255, 255), "g": (80, 88, 110, 255),
    }
    pixel_art([
        "..............kk",
        ".............kwk",
        "............kwck",
        "...........kwck.",
        "..........kwck..",
        ".........kwck...",
        "........kwck....",
        "..km...kwck.....",
        "..kmk.kwck......",
        "...kmkwck.......",
        "....kmck........",
        "....gkmk........",
        "...gkgkmk.......",
        "..pkg..kmk......",
        "kppk....kk......",
        "kpk.............",
    ], palette).save(folder / "neon_sword.png")
    pixel_art([
        "............kkkk",
        "...........kwwck",
        "..........kwcck.",
        "...........kck..",
        "........mkkck...",
        ".........kpk....",
        "........kpkmk...",
        ".......kpk......",
        "......kgk.......",
        ".....kgk........",
        "....kpk.........",
        "...kgk..........",
        "..kgk...........",
        ".kpk............",
        "kmk.............",
        "kk..............",
    ], palette).save(folder / "plasma_spear.png")
    anchor = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            ring = max(abs(x - 7.5), abs(y - 7.5))
            color = (18, 8, 34, 255)
            if ring in (6.5, 3.5):
                color = (124, 92, 255, 255)
            elif ring < 2:
                color = (255, 43, 214, 255) if (x + y) % 2 else (45, 240, 255, 255)
            elif (x * 5 + y * 3) % 13 == 0:
                color = (52, 28, 92, 255)
            anchor.putpixel((x, y), color)
    anchor.save(folder / "void_anchor.png")


def icon():
    image = Image.new("RGBA", (128, 128), (12, 13, 20, 255))
    draw = ImageDraw.Draw(image)
    draw.rectangle((6, 6, 121, 121), outline=(124, 92, 255, 255), width=4)
    draw.polygon([(64, 18), (96, 64), (64, 110), (32, 64)], fill=(255, 43, 214, 255))
    draw.polygon([(64, 18), (64, 110), (32, 64)], fill=(124, 92, 255, 255))
    draw.polygon([(64, 36), (80, 64), (64, 92), (48, 64)], fill=(45, 240, 255, 255))
    image.save(ASSETS / "icon.png")


if __name__ == "__main__":
    for sound in (zap, boom, shatter, soul, chime):
        write_ogg(sound.__name__, sound())
    presets()
    icon()
    print("Asset dibuat di", ASSETS)
