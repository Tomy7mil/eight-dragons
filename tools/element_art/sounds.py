"""The voice of arcane magic, made from nothing with numpy: the hum of the beam, a singularity that opens and bursts, and crystal chimes.
usage: sounds.py   (writes to elements/src/main/resources/assets/dragon_elements; needs ffmpeg)"""
import json
import subprocess
from pathlib import Path

import numpy as np
from scipy.signal import butter, sosfilt

OUT = Path(__file__).resolve().parents[2] / "elements/src/main/resources/assets/dragon_elements"
R = 44100
rng = np.random.default_rng(808)


def t(s):
    return np.arange(int(R * s)) / R


def band(x, lo, hi):
    return sosfilt(butter(2, (lo, hi), "band", fs=R, output="sos"), x)


def low(x, f):
    return sosfilt(butter(2, f, "low", fs=R, output="sos"), x)


def crystal(f, s, soft=3.2):
    """A struck crystal: partials that are not in tune and die at their own pace."""
    x = t(s)
    return sum(a * np.sin(2 * np.pi * f * r * x + p) * np.exp(-x * soft * d) for r, a, d, p in ((1, 1, 1, 0), (2.76, 0.45, 1.7, 1), (5.4, 0.22, 2.9, 2), (0.501, 0.25, 0.7, 0))) * np.minimum(1, x / 0.003)


def beam(shift):
    """Half a second that overlaps with the next one: a low chord that beats, air, and glass that sings."""
    s = 0.62
    x = t(s)
    hum = sum(np.sin(2 * np.pi * f * shift * x + 1.4 * np.sin(2 * np.pi * f * shift * 0.5 * x) + k) / (1 + k * 0.5) for k, f in enumerate((73.4, 110.2, 146.9, 221.0)))
    sing = sum(np.sin(2 * np.pi * f * shift * x + 0.8 * np.sin(2 * np.pi * 7 * x + k)) for k, f in enumerate((880, 1318.5, 1760))) * 0.10
    air = band(rng.normal(0, 1, len(x)), 900, 5200) * (0.13 + 0.05 * np.sin(2 * np.pi * 23 * x))
    return (np.tanh(hum * 0.8) * 0.6 + sing + air) * np.minimum(1, x / 0.10) * np.minimum(1, (s - x) / 0.26) ** 1.3


def opening():
    s = 1.0
    x = t(s)
    f = 60 + 260 * (x / s) ** 2.2
    swell = np.sin(2 * np.pi * np.cumsum(f) / R) + 0.5 * np.sin(2 * np.pi * np.cumsum(f * 1.5) / R)
    air = band(rng.normal(0, 1, len(x)), 300, 3600) * 0.5 * (x / s) ** 1.6
    dust = np.zeros_like(x)
    for k in range(9):
        i = int(R * (0.08 + 0.085 * k))
        c = crystal(1500 * 2 ** (k / 7), 0.4, 9)[:len(x) - i]
        dust[i:i + len(c)] += c * 0.09
    return (swell * 0.42 * (x / s) ** 0.8 + air + dust) * np.minimum(1, x / 0.04) * np.minimum(1, (s - x) / 0.12)


def burst():
    s = 1.7
    x = t(s)
    boom = np.sin(2 * np.pi * (42 * x + 5.5 * (1 - np.exp(-x * 16)))) * np.exp(-x * 4.2)
    crack = low(rng.normal(0, 1, len(x)), 2600) * np.exp(-x * 17) * 0.8
    glass = np.zeros_like(x)
    for k in range(14):
        i = int(R * (0.02 + 0.6 * rng.random() ** 1.7))
        c = crystal(rng.uniform(900, 3600), 0.7, rng.uniform(5, 9))[:len(x) - i]
        glass[i:i + len(c)] += c * 0.10
    return (boom + crack + glass) * np.minimum(1, (s - x) / 0.3)


def chime(notes):
    y = np.zeros(int(R * 1.8))
    for k, f in enumerate(notes):
        i = int(R * 0.085 * k)
        c = crystal(f, 1.8, 2.6)[:len(y) - i]
        y[i:i + len(c)] += c * (0.8 - 0.1 * k)
    for d, g in ((0.037, 0.3), (0.061, 0.22), (0.103, 0.15), (0.171, 0.10)):
        i = int(R * d)
        y[i:] += g * low(y, 4200)[:-i]
    return y * np.minimum(1, (1.8 - t(1.8)) / 0.4)


SOUNDS = {"beam": [beam(1), beam(1.03), beam(0.97)], "open": [opening()], "burst": [burst(), burst()], "chime": [chime((1174.7, 1568, 1760, 2349.3)), chime((1046.5, 1396.9, 1760, 2093))]}
NAMES = {"beam": "arcane_beam", "open": "singularity_open", "burst": "singularity_burst", "chime": "arcane_chime"}
SAID = {"arcane_beam": ("Arcane beam hums", "Zumba un rayo arcano"), "singularity_open": ("Singularity opens", "Se abre una singularidad"), "singularity_burst": ("Singularity bursts", "Estalla una singularidad"), "arcane_chime": ("Crystal chimes", "Tintinea un cristal")}

if __name__ == "__main__":
    index = {}
    folder = OUT / "sounds/arcane"
    folder.mkdir(parents=True, exist_ok=True)
    for name, takes in SOUNDS.items():
        for i, y in enumerate(takes):
            pcm = (y / np.abs(y).max() * 0.82 * 32767).astype("<i2").tobytes()
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(R), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "4", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(folder / f"{name}_{i}.ogg")], input=pcm, check=True)
        index["arcane." + name] = {"subtitle": "subtitles.dragon_elements." + NAMES[name], "sounds": [f"dragon_elements:arcane/{name}_{i}" for i in range(len(takes))]}
    (OUT / "sounds.json").write_text(json.dumps(index, indent=2) + "\n")
    print(sum(len(v) for v in SOUNDS.values()), "sounds")
