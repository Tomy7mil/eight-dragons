"""Paints what the breath of the fire, ice and lightning dragons is made of: flames, embers, smoke, mist, flakes,
needles, rime that grows on the ground, crystals, glow and sparks, and the skins of their charges.

usage: breath_art.py <iceandfire assets dir>
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

RNG = np.random.default_rng(26)


def noise(size, cells, seed):
    """Smooth noise that repeats, 0 to 1."""
    r = np.random.default_rng(seed).random((cells, cells))
    a = np.arange(size) / size * cells
    i = a.astype(int)
    f = a - i
    f = f * f * (3 - 2 * f)
    x0, x1 = i % cells, (i + 1) % cells
    top = r[np.ix_(x0, x0)] * (1 - f)[None] + r[np.ix_(x0, x1)] * f[None]
    low = r[np.ix_(x1, x0)] * (1 - f)[None] + r[np.ix_(x1, x1)] * f[None]
    return top * (1 - f)[:, None] + low * f[:, None]


def fractal(size, cells, seed):
    return noise(size, cells, seed) * 0.55 + noise(size, cells * 2, seed + 1) * 0.3 + noise(size, cells * 4, seed + 2) * 0.15


def polar(size):
    a = (np.arange(size) + 0.5) / size * 2 - 1
    x, y = np.meshgrid(a, a)
    return x, y, np.hypot(x, y), np.arctan2(y, x)


def ramp(v, stops):
    """Colours by value: [(value, 'rrggbb', alpha)], in steps like the rest of the game."""
    out = np.zeros(v.shape + (4,), float)
    prev = None
    for at, colour, alpha in stops:
        c = np.array([int(colour[i:i + 2], 16) for i in (0, 2, 4)] + [alpha], float)
        if prev is not None:
            k = np.clip((v - prev[0]) / (at - prev[0]), 0, 1)[..., None]
            m = (v >= prev[0])
            out[m] = (prev[1] + (c - prev[1]) * k)[m]
        prev = (at, c)
    out[v >= prev[0]] = prev[1]
    return out


def steps(v, n):
    return np.round(v * n) / n


def flame(i, n):
    """A tongue of fire that shoots out hot and narrow, opens, tears and burns out. It flies to +x."""
    s = 32
    x, y, r, a = polar(s)
    t = i / (n - 1)
    body = fractal(s, 4, 100 + i // 2) * 0.7 + fractal(s, 6, 300 + i) * 0.3
    # a drop with a blunt head and a torn tail while it is young, a cloud when it is old
    young = np.clip(1 - t * 1.7, 0, 1)
    wide = (0.24 + 0.26 * np.clip((x + 1) / 1.6, 0, 1)) * young + (0.86 - 0.08 * t) * (1 - young)
    drop = 1 - np.hypot((x - 0.12 * young) * 1.03, y / wide)
    streak = (fractal(s, 3, 50 + i)[:, [s // 2]] + 0.5 * fractal(s, 7, 60 + i)[:, [s // 3]] - 0.75) * 0.55 * young
    v = drop * (1.35 - 0.4 * t) + (body - 0.5) * (0.5 + 1.2 * t) + streak * np.clip(0.4 - x, 0, 1.4)
    heat = np.clip(v, 0, 1.2) * (0.82 + 0.18 * young) + 0.30 * young - t * 0.30
    alpha = np.clip((v - 0.08 - 0.14 * t) * (2.1 + 2.6 * t), 0, 1) * (1 - 0.35 * t) * np.clip((1.02 - r) * 4.5, 0, 1)
    c = ramp(steps(np.clip(heat, 0, 1), 10), [(0, "4a0a04", 1), (0.12, "a32406", 1), (0.28, "ee5410", 1), (0.46, "ff931c", 1), (0.64, "ffcb40", 1), (0.82, "fff4ac", 1), (1, "ffffff", 1)])
    c[..., 3] = steps(alpha, 6) * 255
    return c


def smoke(i):
    s = 32
    x, y, r, a = polar(s)
    v = 1 - r + (fractal(s, 4, 500 + i * 7) - 0.5) * 0.95
    tone = 150 + 80 * fractal(s, 5, 600 + i * 5) + 25 * -y
    out = np.zeros((s, s, 4))
    out[..., :3] = steps(tone / 255, 12)[..., None] * 255
    out[..., 3] = steps(np.clip((v - 0.2) * 2.2, 0, 1), 4) * 230
    return out


def ember():
    s = 8
    x, y, r, a = polar(s)
    out = np.zeros((s, s, 4))
    out[r < 0.85] = (255, 120, 20, 190)
    out[r < 0.55] = (255, 205, 80, 255)
    out[r < 0.3] = (255, 255, 230, 255)
    return out


def glow():
    s = 32
    x, y, r, a = polar(s)
    out = np.full((s, s, 4), 255.0)
    out[..., 3] = np.clip(1 - r, 0, 1) ** 1.7 * 255
    return out


def mist(i):
    s = 32
    x, y, r, a = polar(s)
    v = 1 - r * 1.02 + (fractal(s, 4, 700 + i * 11) - 0.5) * 0.8
    k = fractal(s, 5, 800 + i * 3)
    out = ramp(steps(k, 7), [(0, "8fd0f4", 1), (0.5, "c9f0ff", 1), (1, "ffffff", 1)])
    out[..., 3] = steps(np.clip((v - 0.12) * 1.7, 0, 1), 5) * 225
    return out


def flake(i):
    s = 16
    out = np.zeros((s, s, 4))
    c = 7.5

    def dot(px, py, col):
        px, py = int(round(px)), int(round(py))
        if 0 <= px < s and 0 <= py < s:
            out[py, px] = col
    for k in range(6):
        an = np.radians(60 * k + 30)
        dx, dy = np.cos(an), np.sin(an)
        for q in np.arange(0, 7.2, 0.5):
            dot(c + dx * q, c + dy * q, (255, 255, 255, 255) if q < 5.5 else (170, 232, 255, 255))
        for b in ((3.4, 2.3), (5.2, 1.6)) if i == 0 else ((4.2, 2.6),) if i == 1 else ((2.6, 1.6), (4.4, 2.6)):
            for sgn in (-1, 1):
                bn = an + sgn * np.radians(58)
                for q in np.arange(0.5, b[1] + 0.1, 0.5):
                    dot(c + dx * b[0] + np.cos(bn) * q, c + dy * b[0] + np.sin(bn) * q, (150, 226, 255, 255))
    return out


def needle():
    """A splinter of ice that flies to +x."""
    s = 16
    out = np.zeros((s, s, 4))
    for px in range(1, 15):
        w = 1.6 * (1 - abs((px - 9.5) / 8.5)) ** 0.8
        for py in range(s):
            d = abs(py - 7.5)
            if d <= w:
                out[py, px] = (255, 255, 255, 255) if d < 0.6 and px > 4 else (140, 222, 255, 235 if px > 4 else 130)
    return out


def rime(i, n):
    """Ferns of frost on a surface, seen from above: they branch out from the middle."""
    s = 32
    out = np.zeros((s, s, 4))
    rng = np.random.default_rng(77)
    grow = (i + 1) / n
    x, y, r, a = polar(s)
    haze = np.clip(1 - r / (0.35 + 0.62 * grow), 0, 1) * (0.55 + 0.6 * fractal(s, 6, 900))
    out[..., :3] = (214, 244, 255)
    out[..., 3] = steps(np.clip(haze * 1.15, 0, 1), 6) * 150

    def line(px, py, an, length, depth):
        step = 0.6
        for q in np.arange(0, length * grow, step):
            ix, iy = int(px), int(py)
            if 0 <= ix < s and 0 <= iy < s:
                out[iy, ix] = (255, 255, 255, 255) if depth == 0 else (190, 238, 255, 245) if depth == 1 else (150, 220, 250, 225)
            if depth < 2 and q > 1.5 and int(q / step) % (4 if depth == 0 else 3) == 0:
                for sgn in (-1, 1):
                    line(px, py, an + sgn * np.radians(52 + rng.random() * 12), (length - q) * (0.55 if depth == 0 else 0.4), depth + 1)
            an += (rng.random() - 0.5) * 0.09
            px += np.cos(an) * step
            py += np.sin(an) * step
    for k in range(7):
        line(16, 16, 2 * np.pi * k / 7 + 0.2 + rng.random() * 0.35, 12 + rng.random() * 4, 0)
    return out


def crystal(i):
    """A group of crystals that stands on the ground (at the lower edge)."""
    s = 32
    out = np.zeros((s, s, 4))
    sets = (((16, 0, 27, 4.2), (9, -20, 17, 3.2), (23, 17, 19, 3.4), (5, -38, 9, 2.2), (28, 36, 10, 2.2)),
            ((14, -7, 24, 3.8), (21, 12, 28, 4), (7, -28, 13, 2.8), (27, 30, 14, 2.6)),
            ((12, -14, 21, 3.6), (18, 4, 18, 4), (25, 24, 23, 3.2), (6, -40, 10, 2.2)))[i]
    yy, xx = np.mgrid[0:s, 0:s] + 0.5
    for bx, tilt, length, half in sorted(sets, key=lambda q: -q[2]):
        t = np.radians(tilt)
        along = (xx - bx) * np.sin(t) + (s - yy) * np.cos(t)
        across = (xx - bx) * np.cos(t) - (s - yy) * np.sin(t)
        w = np.where(along < length * 0.72, half * (0.8 + 0.2 * along / length), half * np.clip((length - along) / (length * 0.28), 0, 1))
        m = (along >= 0) & (np.abs(across) <= w)
        k = across / np.maximum(w, 0.01)
        col = np.where((k < -0.25)[..., None], (236, 252, 255), np.where((k < 0.35)[..., None], (150, 224, 252), (84, 168, 226)))
        edge = np.abs(np.abs(across) - w) < 0.6
        col = np.where((edge & (k > 0))[..., None], (58, 128, 200), col)
        col = np.where((edge & (k <= 0))[..., None], (255, 255, 255), col)
        out[m, :3] = col[m]
        out[m, 3] = np.clip(150 + 90 * along / length, 0, 240)[m]
    return out


def spark(i):
    s = 16
    out = np.zeros((s, s, 4))
    rng = np.random.default_rng(40 + i)
    for arm in range(3 + i % 2):
        an = 2 * np.pi * arm / (3 + i % 2) + rng.random()
        px, py = 7.5, 7.5
        for q in range(14):
            if q % 3 == 0:
                an += (rng.random() - 0.5) * 2
            px += np.cos(an) * 0.6
            py += np.sin(an) * 0.6
            ix, iy = int(px), int(py)
            for ox, oy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                if 0 <= ix + ox < s and 0 <= iy + oy < s and out[iy + oy, ix + ox, 3] == 0:
                    out[iy + oy, ix + ox] = (126, 110, 255, 120)
            if 0 <= ix < s and 0 <= iy < s:
                out[iy, ix] = (255, 255, 255, 255)
    return out


def molten():
    """Rock that is still liquid: dark crust, and light in the cracks."""
    s = 64
    pts = np.random.default_rng(3).random((26, 2)) * s
    yy, xx = np.mgrid[0:s, 0:s] + 0.5
    d = np.stack([np.hypot((xx - px + s / 2) % s - s / 2, (yy - py + s / 2) % s - s / 2) for px, py in pts])
    d.sort(0)
    crack = d[1] - d[0] + (fractal(s, 8, 5) - 0.5) * 2.4
    v = np.clip(1 - crack / 5, 0, 1)
    c = ramp(steps(v, 10), [(0, "2a0b06", 1), (0.35, "5c1507", 1), (0.55, "c8360a", 1), (0.75, "ff9a1f", 1), (0.92, "ffe88a", 1), (1, "ffffff", 1)])
    c[..., 3] = 255
    return c


def shell(colours, seed):
    """A skin of flames, mist or light, with holes: it goes around the heart of a charge."""
    s = 64
    v = fractal(s, 5, seed)
    v = (v - v.min()) / (v.max() - v.min())
    c = ramp(steps(v, 10), [(0, colours[0], 1), (0.5, colours[1], 1), (0.8, colours[2], 1), (1, "ffffff", 1)])
    c[..., 3] = steps(np.clip((v - 0.42) * 3.2, 0, 1), 5) * 235
    return c


def frozen():
    s = 64
    pts = np.random.default_rng(9).random((18, 2)) * s
    yy, xx = np.mgrid[0:s, 0:s] + 0.5
    d = np.stack([np.hypot((xx - px + s / 2) % s - s / 2, (yy - py + s / 2) % s - s / 2) for px, py in pts])
    near = d.argmin(0)
    d.sort(0)
    tone = np.random.default_rng(10).random(18)[near] * 0.55 + 0.25 + fractal(s, 6, 12) * 0.2
    tone = np.where(d[1] - d[0] < 1.3, 1, tone)
    c = ramp(steps(np.clip(tone, 0, 1), 9), [(0, "2f86c8", 1), (0.5, "7fd0f4", 1), (0.85, "d8f6ff", 1), (1, "ffffff", 1)])
    c[..., 3] = 245
    return c


def main(out):
    part = Path(out) / "textures/particle/breath"
    orb = Path(out) / "textures/entity/charge"
    part.mkdir(parents=True, exist_ok=True)
    orb.mkdir(parents=True, exist_ok=True)
    names = []

    def put(name, a):
        Image.fromarray(np.asarray(a).clip(0, 255).astype("uint8")).save(part / f"{name}.png", optimize=True)
        names.append("iceandfire:breath/" + name)
    # the order is the one of BreathMote.Look
    for i in range(8):
        put(f"flame_{i}", flame(i, 8))
    for i in range(3):
        put(f"smoke_{i}", smoke(i))
    put("ember", ember())
    put("glow", glow())
    for i in range(3):
        put(f"mist_{i}", mist(i))
    for i in range(3):
        put(f"flake_{i}", flake(i))
    put("needle", needle())
    for i in range(6):
        put(f"rime_{i}", rime(i, 6))
    for i in range(3):
        put(f"crystal_{i}", crystal(i))
    for i in range(4):
        put(f"spark_{i}", spark(i))
    (Path(out) / "particles").mkdir(exist_ok=True)
    (Path(out) / "particles/breath.json").write_text(json.dumps({"textures": names}, indent=2) + "\n")
    for name, a in (("fire_heart", molten()), ("fire_shell", shell(("a81c04", "ff6a10", "ffd04a"), 21)), ("ice_heart", frozen()), ("ice_shell", shell(("5cb4e8", "b8eaff", "f0fcff"), 31)),
                    ("storm_heart", shell(("8a7cff", "d6dcff", "ffffff"), 41)), ("storm_shell", shell(("4420d8", "7a78ff", "cfe0ff"), 51))):
        Image.fromarray(a.clip(0, 255).astype("uint8")).save(orb / f"{name}.png", optimize=True)


if __name__ == "__main__":
    main(sys.argv[1])
