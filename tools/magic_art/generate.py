#!/usr/bin/env python3
"""Draws every texture of the grimoires mod. Run from anywhere: python3 tools/magic_art/generate.py [preview.png]"""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage as ndi

OUT = Path(__file__).resolve().parents[2] / 'grimoires/src/main/resources/assets/dragon_grimoires/textures'
hexc = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
ramp = lambda s: np.array([hexc(c) for c in s.split()], float)
TAU = math.tau

FIRE = ramp('3a0a08 7a1a0a c43a0c f2741a ffb640 fff0a8')
ICE = ramp('0e2c5c 1f5fa0 3f9ad8 7fcbf2 c0ecff ffffff')
BOLT = ramp('260a58 5420a8 8a46e0 b583ff dcc4ff ffffff')
AQUA = ramp('04205c 0a4cac 1a86e4 42c8f0 a0f4ec ffffff')
CORAL = ramp('4c1020 86243a c4485a f07a78 ffb09c ffe4d4')
PEARL = ramp('3c4660 6c7c9c 9cb0c8 c8dce4 ecf8f6 ffffff')
ROCKS = ramp('241812 46301f 74523a a27a56 d0a878 f6dcb0'); QUARTZ = ramp('2a0c5c 5a1eb0 9048ea c088ff e6ccff ffffff')
AIR = ramp('10343c 1f646c 48a4a8 8cd8d4 ccf8f0 ffffff'); CLOUD = ramp('4c5c66 74868e a4b8bc ccdcdc e8f4f2 ffffff')
VERDE = ramp('0c2a0a 1c5a14 3a9424 74c83c b8ec78 f4ffd0')
BLOSSOM = ramp('4c1030 8c2450 cc4c80 f088ac ffc0d8 fff0f6')
ARCANE = ramp('2c0640 6a1290 b828c0 f060d0 ffb4ec ffffff')
GOLD = ramp('3d2410 7a4c1c b67c2c e2b04c f8dc88 fff8d0')
SILVER = ramp('20242e 4a5264 78839a a8b4c8 d4deea ffffff')
STEEL = ramp('1a1522 38304a 5e5478 8a80a8 bab2d4 f0ecff')
WOOD = ramp('1c100c 3a2216 5a3822 7c5232 a07248 c49a6c')
BONE = ramp('4c4437 776d59 a1967c c6bb9e e2d9bf f8f3e2')
CHAR = ramp('0e0a0c 1e1618 342628 503a3a 745654 a08078')
PAGE = ramp('6a543a 9a805a c8ae80 e6d2a6 f6e8c8 fffaea')
LEATHER = ramp('24120c 46261a 6c3e28 8e583a b07a54 d0a078')


def save(img, path, frames=0, time=3, interpolate=False):
    p = OUT / path; p.parent.mkdir(parents=True, exist_ok=True)
    (img if isinstance(img, Image.Image) else Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA')).save(p, optimize=True)
    if frames > 1:
        anim = {'frametime': time}
        if interpolate: anim['interpolate'] = True
        Path(str(p) + '.mcmeta').write_text(json.dumps({'animation': anim}))


def noise(seed, h, w, scale, frames=1):
    r = np.random.default_rng(seed).random((frames, h, w))
    out = ndi.gaussian_filter(r, (frames / 8, scale, scale), mode='wrap')
    out = (out - out.min()) / (np.ptp(out) + 1e-9)
    return out[0] if frames == 1 else out


def white(alpha):
    out = np.full(alpha.shape + (4,), 255.0); out[..., 3] = np.clip(alpha, 0, 1) * 255
    return out


# ---------------------------------------------------------------- effects

def grid(n):
    y, x = (np.mgrid[0:n, 0:n] + 0.5) / n * 2 - 1
    return x, y, np.hypot(x, y)


def effects():
    x, y, r = grid(64)
    save(white(np.clip(1 - r, 0, 1) ** 2.2), 'effect/glow.png')
    n = noise(3, 64, 64, 5) * 0.65 + noise(4, 64, 64, 2.2) * 0.35
    save(white(np.clip((1 - r * (0.72 + 0.62 * n)) * 1.7, 0, 1) ** 1.4 * (0.45 + 0.75 * n)), 'effect/puff.png')
    # flame: chunky pixels in three steps, like the game's own fire
    x, y, r = grid(32); a = np.arctan2(y, x); n = noise(8, 32, 32, 3) * 0.55 + noise(9, 32, 32, 1.3) * 0.45
    v = 1.3 - r * (0.8 + 0.6 * n) - 0.28 * np.abs(np.sin(a * 2.5 + r * 4)) * r + (noise(10, 32, 32, 1.6) - 0.5) * 0.35
    f = np.zeros((32, 32, 4)); f[..., :3] = 255; f[..., :3] *= np.select([v > 1.0, v > 0.8, v > 0.62], [1.0, 0.86, 0.7], 0.52)[..., None]
    f[..., 3] = np.select([v > 1.0, v > 0.8, v > 0.62, v > 0.48], [255, 235, 190, 110], 0); f[r > 1] = 0
    save(f, 'effect/flame.png')
    u = (np.arange(32) + 0.5) / 32 * 2 - 1
    save(white(np.tile(np.clip(1 - np.abs(u), 0, 1) ** 1.6, (8, 1))), 'effect/beam.png')
    x, y, r = grid(128); a = np.arctan2(y, x)
    wobble = 0.03 * np.sin(a * 9) + 0.02 * np.sin(a * 23 + 1)
    ring = np.exp(-((r - 0.86 - wobble) / 0.035) ** 2) + 0.5 * np.clip((r - 0.35) / 0.5, 0, 1) ** 2 * (r < 0.87 + wobble) * 0.7
    save(white(ring * (r < 1)), 'effect/ring.png')
    # water: caustic net, drawn twice one above the other so that it can flow; drop with a gleam
    n = 32; yy, xx = np.mgrid[0:n, 0:n]; q = np.random.default_rng(14); seeds = q.random((15, 2)) * n
    d = np.sort(np.array([np.hypot((yy - a + n / 2) % n - n / 2, (xx - b + n / 2) % n - n / 2) for a, b in seeds]), 0)
    net = np.clip(1 - (d[1] - d[0]) / 1.7, 0, 1); body = noise(15, n, n, 3)
    t = np.zeros((n, n, 4)); lvl = np.select([net > 0.66, net > 0.25, body > 0.55], [1.0, 0.88, 0.72], 0.6)
    t[..., :3] = 255 * lvl[..., None] ** [1.1, 0.7, 0.5]; t[..., 3] = 255 * np.select([net > 0.66, net > 0.25], [1.0, 0.92], 0.82)
    save(np.concatenate([t, t]), 'effect/water.png')
    x, y, r = grid(12); f = white((r < 0.95).astype(float)); f[..., :3] *= np.where(r > 0.7, 0.72, 0.9)[..., None]; f[2:5, 3:5] = 255; f[8:10, 6:9, :3] = 255
    save(f, 'effect/drop.png')
    wing(); ice(); meteor(); book(); growth(); stone(); wind()
    for name in ('fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind', 'arcane'): save(sigil(name), f'effect/sigil_{name}.png')


def wind():
    """streams of air that join at the borders, a curl, and a grey feather with its quill"""
    n = 64; yy, xx = np.mgrid[0:n, 0:n]; line = np.zeros((n, n)); q = np.random.default_rng(23)
    for i in range(11):
        y0, bend, ph, long_, at = q.random() * n, q.uniform(2, 5), q.random() * TAU, q.uniform(0.3, 0.75), q.random() * n
        d = (yy - y0 - bend * np.sin(xx / n * TAU + ph) + n / 2) % n - n / 2; along = ((xx - at) % n) / n
        line = np.maximum(line, np.exp(-(d / q.uniform(0.9, 2.1)) ** 2) * np.clip(np.sin(np.clip(along / long_, 0, 1) * math.pi) * 1.5, 0, 1) * q.uniform(0.6, 1))
    haze = noise(31, n, n, 5) * 0.22; a = np.select([line > 0.62, line > 0.34, line > 0.16], [0.95, 0.62, 0.34], haze); save(white(a), 'effect/wind.png')
    k = 4; img = Image.new('L', (32 * k, 32 * k), 0); d = ImageDraw.Draw(img)
    path = [(17 * k + math.cos(t) * (0.8 + t * 1.55) * k, 15.5 * k + math.sin(t) * (0.8 + t * 1.45) * k) for t in np.linspace(0, 7.9, 90)] + [(17 * k + math.cos(7.9) * 13 * k - i * 1.6 * k, 15.5 * k + math.sin(7.9) * 12.3 * k + i * i * 0.05 * k) for i in range(1, 8)]
    for w, f in ((12, 100), (6, 255)): d.line(path, fill=f, width=w, joint='curve')
    save(white(np.asarray(img.resize((32, 32), Image.LANCZOS), float) / 255), 'effect/curl.png')
    w, h = 16, 32; out = np.zeros((h, w, 4))
    for y in range(h):
        t = (y + 0.5) / h; half = 7.4 * math.sin(math.pi * min(1, t * 0.8 + 0.2) ** 0.9) ** 0.65 if t > 0.12 else 0.8
        for x in range(w):
            e = abs(x + 0.5 - 8)
            if e > half or e > 1.2 and (y * 7 + int(e) * 3 + (x > 8) * 5) % 23 == 0 and e > half - 3: continue
            barb = 0.86 + 0.14 * ((y + int(e)) % 3 != 0) - 0.16 * (e > half - 1.2); out[y, x] = (*(np.array([255] * 3) * (1.0 if e < 1 else barb * (0.97 if x < 8 else 0.88))), 255)
    save(out, 'effect/plume.png')


def wing():
    """feathers of fire fanning out from the shoulder (left middle)"""
    n = 128; k = 4; img = Image.new('L', (n * k, n * k), 0)
    for layer, (count, length, bright) in enumerate([(11, 1.0, 120), (9, 0.72, 175), (7, 0.45, 240)]):
        for i in range(count):
            t = i / (count - 1); ang = math.radians(-52 + 112 * t)
            L = n * k * length * (0.98 - 0.42 * t ** 1.5) * 0.94; w = n * k * (0.05 + 0.012 * layer)
            ox, oy = n * k * 0.02, n * k * (0.4 + 0.12 * t)
            pts = []
            for s in np.linspace(0, 1, 22):
                bend = 0.35 * s * s
                cx, cy = ox + math.cos(ang + bend) * L * s, oy + math.sin(ang + bend) * L * s
                hw = w * math.sin(math.pi * min(1, s * 0.86 + 0.14)) ** 0.7
                nx, ny = -math.sin(ang + bend), math.cos(ang + bend)
                pts.append(((cx + nx * hw, cy + ny * hw), (cx - nx * hw, cy - ny * hw)))
            f = Image.new('L', img.size, 0); d = ImageDraw.Draw(f)
            d.polygon([p[0] for p in pts] + [p[1] for p in reversed(pts)], fill=bright)
            d.line([((a[0] + b[0]) / 2, (a[1] + b[1]) / 2) for a, b in pts], fill=min(255, bright + 60), width=5)
            img = Image.fromarray(np.maximum(np.asarray(img) * (np.asarray(f) == 0) + np.asarray(img) * 0.35 * (np.asarray(f) > 0), np.asarray(f)).astype(np.uint8))
    a = np.asarray(img.resize((n, n), Image.LANCZOS), float) / 255
    a = np.clip(a + ndi.gaussian_filter(a, 4) * 0.35, 0, 1) * (0.72 + 0.4 * noise(9, n, n, 4))
    a[:, :2] = 0
    save(white(a), 'effect/wing.png')


def ice():
    h, w = 32, 48; out = np.zeros((h, w, 4)); n = noise(12, h, w, 2.5)
    for f in range(3):
        for i in range(16):
            for j in range(h):
                v = 0.35 + 0.3 * (1 - j / h) + 0.3 * (n[j, f * 16 + i] - 0.5) + (0.35 if i in (0, 15) else 0)
                if (i * 2 + j) % 23 == 5 or (i * 3 - j) % 29 == 7: v += 0.35
                c = ICE[int(np.clip(v * 6, 1, 5))]
                out[j, f * 16 + i] = (*c, 205 + 50 * (v > 0.7))
    save(out, 'effect/ice.png')


def meteor():
    n = 32; h = noise(21, n, n, 2.4); g = np.hypot(ndi.sobel(h, 0, mode='wrap'), ndi.sobel(h, 1, mode='wrap'))
    crack = np.abs(noise(22, n, n, 3.2) - 0.5) < 0.055; warm = ndi.gaussian_filter(crack.astype(float), 1.2, mode='wrap')
    out = np.zeros((n, n, 4)); out[..., 3] = 255
    for j in range(n):
        for i in range(n):
            c = CHAR[int(np.clip(h[j, i] * 5 - g[j, i] * 2 + 0.5, 0, 4))]
            c = c * (1 - min(1, warm[j, i] * 1.7)) + FIRE[3] * min(1, warm[j, i] * 1.7)
            if crack[j, i]: c = FIRE[5] if h[j, i] > 0.5 else FIRE[4]
            out[j, i, :3] = c
    save(out, 'effect/meteor.png')


def book():
    """64x64: covers above, open pages below, spine in the middle"""
    n = 64; out = np.zeros((n, n, 4)); r = np.random.default_rng(5); out[..., 3] = 255
    for j in range(32):
        for i in range(n):
            e = min(i, n - 1 - i, j, 31 - j); s = abs(i - 31.5)
            out[j, i, :3] = GOLD[3 if (i + j) % 3 else 4] if e == 1 or s < 1.5 else LEATHER[int(np.clip(2 + r.normal() * 0.5 - (e == 0) - (s < 4), 0, 5))]
    for j in range(32, n):
        for i in range(n):
            s = abs(i - 31.5); out[j, i, :3] = PAGE[int(np.clip(4.6 - 2.6 * math.exp(-s / 3) - (min(i, n - 1 - i) < 1) + r.normal() * 0.2, 0, 5))]
    for side in (0, 32):
        for line in range(36, 61, 3):
            i = side + 5
            while i < side + 27:
                w = int(r.integers(2, 6)); out[line, i:min(i + w, side + 27), :3] = LEATHER[1]; i += w + 1
        cx = side + 16
        for a in np.linspace(0, TAU, 40): out[int(47 + 5 * math.sin(a)), int(cx + 5 * math.cos(a)), :3] = hexc('a8341c')
    save(out, 'effect/book.png')


def growth():
    """grey textures of the plants, coloured by the game: leaf and petal (tip above), bark and flesh"""
    n = 32; yy, xx = np.mgrid[0:n, 0:n]; u = (xx + 0.5) / n * 2 - 1; v = 1 - (yy + 0.5) / n        # v: 0 root, 1 tip
    half = np.sin(np.pi * v ** 0.72) ** 0.8; teeth = 0.07 * ((v * 9 + 0.2) % 1)
    inside = np.abs(u) < half * 0.96 - teeth; vein = ((v * 6 - np.abs(u) * 2.2) % 1 < 0.17); mid = np.abs(u) < 0.075
    val = np.select([mid, vein, np.abs(u) > half * 0.82 - teeth], [1.0, 0.98, 0.7], 0.84) + (noise(51, n, n, 1.2) - 0.5) * 0.14
    leaf = np.zeros((n, n, 4)); leaf[..., :3] = 255 * np.clip(val, 0, 1)[..., None]; leaf[..., 3] = 255 * inside; save(leaf, 'effect/leaf.png')
    half = np.clip(1.15 * np.sin(np.pi * np.clip(v, 0, 1) ** 1.25) ** 0.62, 0, 1); notch = (v > 0.9 - 0.1 * np.abs(u)) & (np.abs(u) < 0.12)
    inside = (np.abs(u) < half * 0.98) & ~notch; streak = 0.5 + 0.5 * np.sin(u / np.maximum(half, 0.1) * 11)
    val = 0.82 + 0.14 * streak * (1 - v * 0.5) + 0.08 * (v > 0.8) - 0.2 * (np.abs(u) > half * 0.88) + (noise(52, n, n, 1.4) - 0.5) * 0.1
    petal = np.zeros((n, n, 4)); petal[..., :3] = 255 * np.clip(val, 0, 1)[..., None]; petal[..., 3] = 255 * inside; save(petal, 'effect/petal.png')
    r = np.random.default_rng(53).random((n, n)); fib = ndi.gaussian_filter(r, (4, 0.7), mode='wrap'); fib = (fib - fib.min()) / np.ptp(fib)
    val = np.select([fib > 0.68, fib > 0.45, fib > 0.25], [1.0, 0.88, 0.76], 0.6)
    bark = np.full((n, n, 4), 255.0); bark[..., :3] *= val[..., None]; save(bark, 'effect/bark.png')
    q = noise(54, n, n, 1.7); val = np.select([q > 0.72, q > 0.4], [1.0, 0.92], 0.8)
    flesh = np.full((n, n, 4), 255.0); flesh[..., :3] *= val[..., None]; save(flesh, 'effect/flesh.png')


def stone():
    """grey textures of the earth, coloured by the game: rock with cracks and layers, and crystal"""
    n = 32; yy, xx = np.mgrid[0:n, 0:n]; q = np.random.default_rng(61); seeds = q.random((9, 2)) * n
    d = np.sort(np.array([np.hypot((yy - a + n / 2) % n - n / 2, (xx - b + n / 2) % n - n / 2) for a, b in seeds]), 0)
    grain = noise(62, n, n, 0.9); layer = q.random(8)[(yy // 4) % 8]
    val = 0.78 + layer * 0.14 + (grain - 0.5) * 0.34; val = np.where(d[1] - d[0] < 1.1, val * 0.6, val); val = np.round(np.clip(val, 0, 1) * 9) / 9
    rock = np.full((n, n, 4), 255.0); rock[..., :3] *= val[..., None]; save(rock, 'effect/stone.png')
    val = 0.84 + (noise(63, n, n, 1.5) - 0.5) * 0.12; streak = (xx + yy * 0.5) % 16
    val = np.where(streak < 2.2, 1.0, np.where(streak > 14.5, 0.72, val)); gem = np.full((n, n, 4), 255.0); gem[..., :3] *= np.clip(val, 0, 1)[..., None]; save(gem, 'effect/gem.png')


def rune(d, cx, cy, size, seed, angle, width):
    """little invented letter made of strokes on a 3x4 grid"""
    r = np.random.default_rng(seed); pts = [(x, y) for x in (-1, 0, 1) for y in (-1.4, -0.4, 0.6, 1.4)]
    c, s = math.cos(angle), math.sin(angle); tr = lambda p: (cx + (p[0] * c - p[1] * s) * size, cy + (p[0] * s + p[1] * c) * size)
    d.line([tr((0, -1.4)), tr((0, 1.4))] if seed % 2 else [tr((-1, -1.4)), tr((-1, 1.4))], fill=255, width=width)
    for _ in range(3):
        a, b = r.choice(len(pts), 2, replace=False); d.line([tr(pts[a]), tr(pts[b])], fill=235, width=width)


def sigil(name):
    n, k = 256, 4; N = n * k; c = N / 2; img = Image.new('L', (N, N), 0); d = ImageDraw.Draw(img)
    P = lambda r, a: (c + r * c * math.cos(a), c + r * c * math.sin(a))
    ring = lambda r, w, f=255: d.ellipse([c - r * c, c - r * c, c + r * c, c + r * c], outline=f, width=w)
    def poly(r, sides, turn, step=1, w=7, f=230):
        for i in range(sides): d.line([P(r, turn + i * TAU / sides), P(r, turn + (i + step) * TAU / sides)], fill=f, width=w)
    ring(0.965, 10); ring(0.925, 4, 200); ring(0.74, 8)
    count = 24
    for i in range(count):
        a = i * TAU / count; x, y = P(0.832, a); rune(d, x, y, 25, i * 13 + len(name), a + math.pi / 2, 7)
    if name == 'fire':
        poly(0.74, 3, -math.pi / 2, w=9); poly(0.74, 3, math.pi / 2, w=9); ring(0.37, 7)
        for i in range(6):          # flames in the corners of the star
            a = -math.pi / 2 + i * TAU / 6; pts = []
            for t in np.linspace(0, 1, 16): pts.append(P(0.44 + 0.24 * t, a + 0.13 * math.sin(math.pi * t ** 0.7) + 0.05 * math.sin(t * 7)))
            for t in np.linspace(1, 0, 16): pts.append(P(0.44 + 0.24 * t, a - 0.13 * math.sin(math.pi * t ** 0.7) + 0.05 * math.sin(t * 7)))
            d.polygon(pts, fill=205)
        for i in range(8):
            a = i * TAU / 8; d.polygon([P(0.32, a), P(0.13, a - 0.36), P(0.13, a + 0.36)], outline=255, width=6)
        d.ellipse([c - 0.1 * c, c - 0.1 * c, c + 0.1 * c, c + 0.1 * c], fill=255)
    elif name == 'ice':
        poly(0.74, 6, 0, w=8); poly(0.74, 6, 0, step=2, w=5, f=170)
        for i in range(6):          # snowflake
            a = i * TAU / 6 + TAU / 12; d.line([P(0, 0), P(0.62, a)], fill=255, width=11)
            for r0, L in ((0.2, 0.12), (0.34, 0.17), (0.48, 0.12)):
                for s in (-1, 1):
                    x, y = P(r0, a); d.line([(x, y), (x + math.cos(a + s * 0.95) * L * c, y + math.sin(a + s * 0.95) * L * c)], fill=240, width=8)
            x, y = P(0.665, a); d.regular_polygon((x, y, 20), 4, rotation=-math.degrees(a), fill=230)
        ring(0.12, 7)
    elif name == 'plant':
        ring(0.16, 7); ring(0.44, 5, 190)
        def leaf(a, r0, r1, w, f, vein=True):
            pts = [P(r0 + (r1 - r0) * t, a + w * math.sin(math.pi * t ** 0.75)) for t in np.linspace(0, 1, 18)] + [P(r0 + (r1 - r0) * t, a - w * math.sin(math.pi * t ** 0.75)) for t in np.linspace(1, 0, 18)]
            d.polygon(pts, fill=f)
            if vein: d.line([P(r0, a), P(r1 - 0.04, a)], fill=0, width=7)
        for i in range(8): leaf(i * TAU / 8, 0.17, 0.46, 0.27, 215)         # flower in the middle
        for i in range(8): leaf(i * TAU / 8 + TAU / 16, 0.49, 0.73, 0.13, 235)
        for i in range(8):          # vine that waves between the leaves, with thorns
            a0 = i * TAU / 8; d.line([P(0.585 + 0.075 * math.cos(t * TAU), a0 + t * TAU / 8) for t in np.linspace(0, 1, 24)], fill=255, width=8, joint='curve')
            for t in (0.06, 0.94): d.polygon([P(0.66, a0 + (t - 0.05) * TAU / 8), P(0.66, a0 + (t + 0.05) * TAU / 8), P(0.715, a0 + t * TAU / 8)], fill=255)
        d.ellipse([c - 0.07 * c, c - 0.07 * c, c + 0.07 * c, c + 0.07 * c], fill=255)
    elif name == 'earth':
        poly(0.74, 6, TAU / 12, w=9); poly(0.74, 4, 0, w=6, f=190); poly(0.74, 4, TAU / 8, w=6, f=190)
        for i in range(6):          # crystals that grow outwards, with their edges
            a = i * TAU / 6 + TAU / 12
            d.polygon([P(0.22, a - 0.3), P(0.5, a - 0.2), P(0.69, a), P(0.5, a + 0.2), P(0.22, a + 0.3)], fill=215)
            d.line([P(0.24, a), P(0.69, a)], fill=0, width=7); d.line([P(0.5, a - 0.2), P(0.45, a), P(0.5, a + 0.2)], fill=0, width=7)
            b = a + TAU / 12; d.polygon([P(0.42, b), P(0.52, b - 0.09), P(0.63, b), P(0.52, b + 0.09)], fill=255)
        poly(0.2, 6, TAU / 12, w=8); d.polygon([P(0.13, i * TAU / 6 + TAU / 12) for i in range(6)], fill=255)
    elif name == 'wind':
        ring(0.5, 5, 190)
        for i in range(4):          # four gusts that come out of the middle and curl at the edge
            a0 = i * TAU / 4
            for off, w, f in ((0, 13, 255), (0.17, 7, 200), (0.32, 4, 150)):
                d.line([P(0.1 + 0.53 * t, a0 + off + t * 2.2) for t in np.linspace(0, 1, 50)], fill=f, width=w, joint='curve')
            x, y = P(0.6, a0 + 2.42); d.line([(x + math.cos(s + a0) * (0.025 + s * 0.014) * c, y + math.sin(s + a0) * (0.025 + s * 0.014) * c) for s in np.linspace(0, 6.4, 36)], fill=255, width=8, joint='curve')
        for i in range(8):          # feathers between the gusts
            a = i * TAU / 8 + 0.2; pts = [P(0.53 + 0.19 * t, a + 0.09 * math.sin(math.pi * t ** 0.7)) for t in np.linspace(0, 1, 14)] + [P(0.53 + 0.19 * t, a - 0.09 * math.sin(math.pi * t ** 0.7)) for t in np.linspace(1, 0, 14)]
            d.polygon(pts, fill=210); d.line([P(0.53, a), P(0.7, a)], fill=0, width=5)
        ring(0.1, 7); d.ellipse([c - 0.055 * c, c - 0.055 * c, c + 0.055 * c, c + 0.055 * c], fill=255)
    elif name == 'arcane':
        poly(0.74, 7, -math.pi / 2, step=3, w=6, f=210); poly(0.74, 7, -math.pi / 2, step=2, w=4, f=150); ring(0.3, 7); ring(0.26, 3, 180)
        for i in range(7):          # planets in the points of the star, with their moons
            x, y = P(0.655, -math.pi / 2 + i * TAU / 7); q = (0.05 if i % 2 else 0.035) * c; d.ellipse([x - q, y - q, x + q, y + q], fill=0, outline=255, width=7)
            x, y = P(0.48, -math.pi / 2 + (i + 0.5) * TAU / 7); d.polygon([(x + math.cos(b) * L * c, y + math.sin(b) * L * c) for j in range(8) for b, L in [(j * TAU / 8, 0.075 if j % 2 == 0 else 0.018)]], fill=255)
        d.polygon([P(0.21, i * TAU / 16) if i % 2 else P(0.0, 0) for i in range(2)] + [P(0.21 if i % 4 == 0 else 0.13 if i % 2 == 0 else 0.055, i * TAU / 16) for i in range(17)], fill=255)
        d.ellipse([c - 0.045 * c, c - 0.045 * c, c + 0.045 * c, c + 0.045 * c], fill=0)
    elif name == 'water':
        ring(0.5, 5, 190)
        for i in range(8):          # waves curling around the ring
            a0 = i * TAU / 8; pts = []
            for t in np.linspace(0, 1, 26):
                pts.append(P(0.53 + 0.15 * math.sin(math.pi * t) ** 1.4 + 0.02 * t, a0 + t * TAU / 8 * 1.12))
            d.line(pts, fill=255, width=9, joint='curve')
            hook = [P(0.62 - 0.075 * math.cos(s), a0 + TAU / 8 * 0.62 + 0.11 * math.sin(s)) for s in np.linspace(0.2, 4.4, 20)]
            d.line(hook, fill=225, width=7, joint='curve')
        for i in range(3):          # three streams spinning towards a drop
            for w, off, f in ((11, 0, 255), (5, 0.2, 180)):
                d.line([P(0.47 * (1 - t) + 0.17 * t, i * TAU / 3 + off + t * 2.7) for t in np.linspace(0, 1, 40)], fill=f, width=w, joint='curve')
        drop = [(c + 0.115 * c * math.sin(s) * math.sin(s / 2) ** 1.3 * 1.25, c - 0.15 * c * math.cos(s)) for s in np.linspace(0, TAU, 50)]
        d.polygon(drop, fill=255)
    else:
        poly(0.74, 8, 0, step=3, w=6, f=200); ring(0.5, 7); ring(0.46, 3, 180)
        for i in range(8):          # bolts running outwards
            a = i * TAU / 8 + TAU / 16; pts = [P(0.5, a), P(0.57, a + 0.07), P(0.6, a - 0.05), P(0.72, a)]; d.line(pts, fill=255, width=9, joint='curve')
        z = [(0.1, -0.36), (-0.2, 0.05), (-0.02, 0.05), (-0.1, 0.36), (0.2, -0.06), (0.02, -0.06)]
        d.polygon([(c + x * c, c + y * c) for x, y in z], fill=255)
        for i in range(12): d.line([P(0.4, i * TAU / 12), P(0.44, i * TAU / 12)], fill=230, width=8)
    a = np.asarray(img.resize((n, n), Image.LANCZOS), float) / 255
    return white(np.clip(a + ndi.gaussian_filter(a, 2.5) * 0.55, 0, 1))


# ---------------------------------------------------------------- pixel art painter

SS = 8


def canvas(n=32):
    img = Image.new('L', (n * SS, n * SS), 0); return img, ImageDraw.Draw(img)


def mask(img, n=32, need=0.5):
    return np.asarray(img, float).reshape(n, SS, n, SS).mean((1, 3)) / 255 >= need


def shape(n=32, need=0.5, **kw):
    """polygon / ellipse / line in pixel coordinates to a pixel mask"""
    img, d = canvas(n); s = lambda pts: [(x * SS, y * SS) for x, y in pts]
    for p in kw.get('polys', []): d.polygon(s(p), fill=255)
    for (x, y, r) in kw.get('dots', []): d.ellipse([(x - r) * SS, (y - r) * SS, (x + r) * SS, (y + r) * SS], fill=255)
    for pts, w in kw.get('lines', []): d.line(s(pts), fill=255, width=max(1, int(w * SS)), joint='curve')
    return mask(img, n, need)


def paint(parts, seed=1, outline=True, n=32):
    """parts: (mask, ramp[, brightness]) from back to front; bevelled by the shape of every part, light from the upper left"""
    out = np.zeros((n, n, 4)); grain = noise(seed, n, n, 0.8)
    for part in parts:
        m, colors = part[0], part[1]; bright = part[2] if len(part) > 2 else 0
        if not m.any(): continue
        h = np.minimum(ndi.distance_transform_edt(np.pad(m, 1))[1:-1, 1:-1], 3.0)
        light = -(np.gradient(h, axis=0) + np.gradient(h, axis=1))
        v = 2.4 - light * 1.35 + (h - 1.5) * 0.35 + (grain - 0.5) * 1.1 + bright
        idx = np.clip(np.round(v), 1, 5).astype(int)
        edge = m & ~ndi.binary_erosion(m, border_value=0)
        if outline: idx[edge & (light > -0.2)] = np.minimum(idx, 1)[edge & (light > -0.2)]
        out[m, :3] = colors[idx[m]]; out[m, 3] = 255
    if outline:
        full = out[..., 3] > 0; rim = full & ~ndi.binary_erosion(full, border_value=0)
        out[rim, :3] = out[rim, :3] * 0.5
    return out


# ---------------------------------------------------------------- wands (32x32, handle in the lower left)

def along(s, d=0.0):
    """s pixels from the butt towards the upper right, d sideways"""
    return 3 + (s + d) * 0.7071, 29 - (s - d) * 0.7071


def rod(a, b, wa, wb, bend=0.0, twist=0.0):
    left, right = [], []
    for t in np.linspace(0, 1, 40):
        s = a + (b - a) * t; w = (wa + (wb - wa) * t) / 2 + twist * math.sin(s * 1.9); o = bend * math.sin(t * math.pi * 2)
        left.append(along(s, o - w)); right.append(along(s, o + w))
    return left + right[::-1]


def blob(pts): return [along(s, d) for s, d in pts]


def wands():
    grip = lambda: [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), GOLD), (shape(polys=[rod(2.4, 9.5, 2.5, 2.4)]), LEATHER), (shape(polys=[rod(9.2, 11, 3.8, 3.8)]), GOLD)]
    wraps = [(shape(lines=[(blob([(3.6 + i * 1.9, -1.6), (4.8 + i * 1.9, 1.6)]), 0.9)], need=0.35), LEATHER, 1.6) for i in range(3)]
    amethyst = ramp('2a1040 5a2c80 8a54b4 b68adc dcc0f4 ffffff')
    save(paint(grip() + wraps + [(shape(polys=[rod(10.5, 27, 2.6, 1.9, 0.5)]), WOOD), (shape(polys=[rod(25, 27, 3.4, 3.4)]), GOLD),
                                 (shape(polys=[blob([(26.5, -1.7), (30, -2.3), (34, 0), (30, 2.3), (26.5, 1.7)])]), amethyst, 1)], 2), 'item/apprentice_wand.png')

    def animated(name, body, glow_at, colors, frames, particle):
        sheet = np.zeros((32 * frames, 32, 4)); base = paint(body, 7)
        yy, xx = np.mgrid[0:32, 0:32]
        for f in range(frames):
            img = base.copy(); beat = 0.5 + 0.5 * math.sin(TAU * f / frames)
            gx, gy, gr = glow_at; dist = np.hypot(xx + 0.5 - gx, yy + 0.5 - gy); heat = np.clip(1 - dist / (gr * 2.4), 0, 1) * (0.2 + 0.28 * beat)
            solid = img[..., 3] > 0
            img[solid, :3] += (colors[4] - img[solid, :3]) * heat[solid, None]
            particle(img, f, frames)
            sheet[f * 32:(f + 1) * 32] = img
        save(sheet, f'item/{name}_wand.png', frames, 2)

    def put(img, x, y, c, under=True):
        x, y = int(math.floor(x)), int(math.floor(y))
        if 0 <= x < 32 and 0 <= y < 32 and (not under or img[y, x, 3] == 0): img[y, x] = (*c, 255)

    # fire: charred wood, a dragon claw holding a living flame
    gem = along(30.5); claw = [(shape(lines=[(blob(p), 1.7)]), BONE) for p in
                               ([(24.5, -0.5), (26.5, -3.6), (30, -4.6), (33.4, -3.2)], [(24.5, 0.5), (26.5, 3.6), (30, 4.6), (33.4, 3.2)])]
    body = grip() + wraps + [(shape(polys=[rod(10.5, 25.5, 2.6, 2.8, 0.6, 0.35)]), CHAR), (shape(polys=[rod(23.6, 25.6, 4.2, 4.6)]), GOLD)] + claw + [(shape(dots=[(*gem, 2.6)]), FIRE, 1.6)]
    r = np.random.default_rng(3); sparks = [(r.uniform(-3, 3), r.random(), r.uniform(0.7, 1.2)) for _ in range(9)]
    def flames(img, f, n):
        for sx, ph, sp in sparks:
            t = (f / n + ph) % 1; put(img, gem[0] + sx + math.sin(t * 6 + sx) * 0.8, gem[1] - 1.5 - t * 7 * sp, FIRE[5 - int(t * 4)])
        for i in range(16, 26, 2):  # embers inside the wood
            x, y = along(i, 0.3); g = 0.5 + 0.5 * math.sin(TAU * (f / n) + i)
            if g > 0.35: put(img, x, y, FIRE[2 + int(g * 2.9)], False)
    animated('fire', body, (*gem, 3), FIRE, 12, flames)

    # ice: frosted bone, cluster of crystals
    shard = lambda s0, d0, s1, d1, w: blob([(s0, d0 - w * 0.6), ((s0 * 0.4 + s1 * 0.6), d0 * 0.4 + d1 * 0.6 - w), (s1, d1), ((s0 * 0.4 + s1 * 0.6), d0 * 0.4 + d1 * 0.6 + w), (s0, d0 + w * 0.6)])
    body = [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), SILVER), (shape(polys=[rod(2.4, 9.5, 2.5, 2.4)]), ramp('0c1a30 1c3454 2f5478 4c7a9e 7aa6c4 b0d2e6')), (shape(polys=[rod(9.2, 11, 3.8, 3.8)]), SILVER),
            (shape(polys=[rod(10.5, 24.5, 2.5, 2.5, 0.3)]), ramp('34507a 5a86b0 86b4d6 b4dcf0 dcf4ff ffffff'), 0.4), (shape(polys=[rod(17, 18.4, 3.6, 3.6)]), SILVER),
            (shape(polys=[shard(23, -1, 29.5, -6.4, 1.5)]), ICE, 0.4), (shape(polys=[shard(23, 1, 29.5, 6.4, 1.5)]), ICE, 0.2), (shape(polys=[shard(22.5, 0, 38, 0, 2.7)]), ICE, 1), (shape(polys=[rod(22.4, 24.4, 4.8, 4.2)]), SILVER)]
    tip = along(31); flakes = [(r.uniform(-7, 7), r.random(), r.uniform(0.7, 1.1)) for _ in range(7)]
    def frost(img, f, n):
        for sx, ph, sp in flakes:
            t = (f / n + ph) % 1; put(img, tip[0] + sx, tip[1] - 5 + t * 14 * sp, ICE[5] if t < 0.6 else ICE[3])
        s = 24 + (f / n) * 26   # gleam travelling along the crystals
        for d in np.linspace(-6, 6, 25):
            x, y = along(s + abs(d) * 0.2, d); xi, yi = int(x), int(y)
            if 0 <= xi < 32 and 0 <= yi < 32 and img[yi, xi, 3] > 0 and s > 24.5: img[yi, xi, :3] = img[yi, xi, :3] * 0.35 + 255 * 0.65
    animated('ice', body, (*tip, 3.4), ICE, 16, frost)

    # lightning: dark steel fork with a caged spark
    orb = along(30)
    fork = [(shape(lines=[(blob(p), 1.6)]), STEEL, 0.8) for p in ([(22.5, 0), (25, -3.2), (27.5, -4), (30, -3.4), (32, -4.6), (35.5, -2.6)], [(22.5, 0), (25, 3.2), (27.5, 4), (30, 3.4), (32, 4.6), (35.5, 2.6)])]
    body = [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), GOLD), (shape(polys=[rod(2.4, 9.5, 2.5, 2.4)]), ramp('140a26 281648 40286c 5e4094 8464bc b498e0')), (shape(polys=[rod(9.2, 11, 3.8, 3.8)]), GOLD),
            (shape(polys=[rod(10.5, 23.5, 2.3, 2.6)]), STEEL), (shape(polys=[rod(14, 15.4, 3.6, 3.6)]), GOLD), (shape(polys=[rod(18.5, 19.9, 3.6, 3.6)]), GOLD)] + fork + [(shape(dots=[(*orb, 2.1)]), BOLT, 1.8)]
    def arcs(img, f, n):
        q = np.random.default_rng(f // 2 + 50)
        for _ in range(2):
            a = q.uniform(0, TAU); x, y = orb
            for i in range(6):
                x += math.cos(a) * 1.05 + q.normal() * 0.6; y += math.sin(a) * 1.05 + q.normal() * 0.6; put(img, x, y, BOLT[5 - i // 2])
        s = 11 + (f / n * 2 % 1) * 13
        for i in range(3):
            x, y = along(s + i, (-1) ** i * 0.7); put(img, x, y, BOLT[5 - i], False)
    animated('lightning', body, (*orb, 2.6), BOLT, 12, arcs)

    # water: branch of coral that holds a ball of living water
    ball = along(31.2)
    arms = [(shape(lines=[(blob(p), w)]), CORAL, 0.5) for p, w in (([(21, 0), (24, -3.4), (27.6, -4.8), (31, -4.6), (33.4, -5.6)], 1.7), ([(21, 0), (24, 3.4), (27.6, 4.8), (31, 4.6), (33.4, 5.6)], 1.7), ([(25, -3.6), (25.4, -6)], 1.4), ([(25, 3.6), (25.4, 6)], 1.4), ([(16, 0), (18, 3.2)], 1.4), ([(13, 0), (15.4, -3)], 1.4))]
    teal = ramp('04262e 0a4450 14707c 28a0a4 6cd4cc c4f8ec')
    body = [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), PEARL), (shape(polys=[rod(2.4, 9.5, 2.5, 2.4)]), teal), (shape(polys=[rod(9.2, 11, 3.8, 3.8)]), GOLD),
            (shape(polys=[rod(10.5, 23.5, 2.7, 2.6, 0.5, 0.3)]), CORAL), (shape(polys=[rod(20.4, 22, 4, 4)]), GOLD)] + arms + [(shape(dots=[(*ball, 3.5)]), AQUA, 1.3), (shape(dots=[(ball[0] - 1.1, ball[1] - 1.1, 0.9)]), PEARL, 3)]
    ring_ = [(r.random(), r.uniform(4.6, 7.2), r.uniform(-0.5, 0.5)) for _ in range(6)]
    def drops(img, f, n):
        for ph, rad, tilt in ring_:      # drops that go around the ball
            a = TAU * (f / n + ph); put(img, ball[0] + math.cos(a) * rad, ball[1] + math.sin(a) * rad * 0.45 + math.cos(a) * rad * tilt, AQUA[5 if math.sin(a) > 0.3 else 3])
        for i in range(-4, 5):           # and a ripple inside it
            for j in range(-4, 5):
                if math.hypot(i, j) < 3.2 and (math.hypot(i + 1, j + 1) * 1.1 - f / n * 3) % 3 < 0.6: put(img, ball[0] + i, ball[1] + j, AQUA[4], False)
    animated('water', body, (*ball, 3), AQUA, 12, drops)

    # plant: living branch wrapped by a vine, with an open flower on the tip
    heart = along(30.5); petal = lambda a, L, w: [(heart[0] + math.cos(a) * L * s - math.sin(a) * w * o, heart[1] + math.sin(a) * L * s + math.cos(a) * w * o) for s, o in ((0.1, 0.4), (0.55, 1), (0.9, 0.75), (1, 0), (0.9, -0.75), (0.55, -1), (0.1, -0.4))]
    leaf = lambda s, d, out: blob([(s, d), (s + 1.6, d + out * 1.0), (s + 4.2, d + out * 3.6), (s + 3.8, d + out * 1.2), (s + 1.4, d)])
    vine = blob([(s, 1.7 * math.sin(s * 0.85)) for s in np.linspace(1, 25, 60)])
    body = [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), WOOD, 0.4), (shape(polys=[rod(2.4, 10, 2.6, 2.4, 0.2, 0.3)]), WOOD, -0.4), (shape(polys=[rod(9.6, 26.5, 2.5, 2.7, 0.7, 0.4)]), WOOD, 0.5),
            (shape(lines=[(vine, 1.15)], need=0.4), VERDE, 0.3), (shape(polys=[leaf(12, 1, 1), leaf(17.5, -1, -1), leaf(21, 1, 1), leaf(6.5, -1, -1)]), VERDE, 1.2)]
    body += [(shape(polys=[petal(a + 0.4, 7.2, 1.5) for a in np.arange(5) * TAU / 5]), VERDE, 0), (shape(polys=[petal(a, 6.4, 2.3) for a in np.arange(5) * TAU / 5 - 0.3]), BLOSSOM, 0.2),
             (shape(polys=[petal(a + 0.63, 4.4, 1.7) for a in np.arange(5) * TAU / 5 - 0.3]), BLOSSOM, 1.5), (shape(dots=[(*heart, 1.9)]), GOLD, 1.6)]
    motes = [(r.random(), r.uniform(-6, 6), r.uniform(0.7, 1.2), r.integers(3)) for _ in range(8)]
    def pollen(img, f, n):
        for ph, sx, sp, kind in motes:
            t = (f / n + ph) % 1; c = (GOLD[5], BLOSSOM[4], VERDE[4])[kind]
            if t < 0.85: put(img, heart[0] + sx + math.sin(t * TAU + sx) * 1.6, heart[1] + (6 - t * 14 * sp if kind == 0 else -7 + t * 17 * sp), c)
        for i in range(2, 25, 2):   # light that climbs along the vine
            if (i / 12 - f / n) % 1 < 0.17: x, y = along(i, 1.7 * math.sin(i * 0.85)); put(img, x, y, VERDE[5], False)
    animated('plant', body, (*heart, 1.8), GOLD, 16, pollen)

    # earth: column of rock with a claw that holds a great crystal, and stones that float around it
    top = along(31); shard = lambda s0, d0, s1, d1, w: blob([(s0, d0 - w * 0.6), (s0 + (s1 - s0) * 0.62, d0 + (d1 - d0) * 0.62 - w), (s1, d1), (s0 + (s1 - s0) * 0.62, d0 + (d1 - d0) * 0.62 + w), (s0, d0 + w * 0.6)])
    claw = [(shape(lines=[(blob(p), w)]), ROCKS, 0.4) for p, w in (([(20, 0), (22.5, -3.6), (26, -4.8), (29, -4.0)], 2.0), ([(20, 0), (22.5, 3.6), (26, 4.8), (29, 4.0)], 2.0))]
    body = [(shape(polys=[rod(0, 2.8, 3.2, 3.8)]), GOLD), (shape(polys=[rod(2.4, 9.6, 2.6, 2.5)]), LEATHER), (shape(polys=[rod(9.2, 11, 4, 4)]), GOLD),
            (shape(polys=[rod(10.5, 21.5, 2.9, 3.3, 0.4, 0.5)]), ROCKS), (shape(polys=[shard(14, 1.2, 17.5, 5.6, 1.1), shard(12.5, -1.2, 16, -5, 1.0)]), QUARTZ, 0.8), (shape(polys=[rod(19.6, 21.4, 4.4, 4.4)]), GOLD),
            (shape(polys=[shard(21.5, 0, 39.5, 0, 3.1)]), QUARTZ, 0.6)] + claw
    moons = [(i / 5, r.uniform(5.4, 7.6), r.uniform(-0.6, 0.6)) for i in range(5)]
    def stones(img, f, n):
        for k, (ph, rad, tilt) in enumerate(moons):
            a = TAU * (f / n + ph); x, y = top[0] + math.cos(a) * rad, top[1] + math.sin(a) * rad * 0.5 + math.cos(a) * rad * tilt
            for i, j in ((0, 0), (1, 0), (0, 1)): put(img, x + i, y + j, (QUARTZ if k == 0 else ROCKS)[4 if i + j == 0 else 2])
        for i in range(22, 39):     # light that climbs through the crystal
            if (i / 17 - f / n) % 1 < 0.16: x, y = along(i, 0.4); put(img, x, y, QUARTZ[5], False)
    animated('earth', body, (*top, 2.4), QUARTZ, 16, stones)

    # wind: white staff with two golden wings that hold a ball of air, and the breeze that turns around it
    eye = along(31.5)
    quill = lambda s0, d0, s1, d1, w: blob([(s0, d0 - w * 0.4), (s0 + (s1 - s0) * 0.5, d0 + (d1 - d0) * 0.5 - w), (s1, d1), (s0 + (s1 - s0) * 0.6, d0 + (d1 - d0) * 0.6 + w), (s0, d0 + w * 0.4)])
    wings = [(shape(polys=[quill(21, o * 1.2, s1, o * d1, 1.15)], need=0.4), ramp_, z) for o in (-1, 1) for s1, d1, ramp_, z in ((24.5, 8.6, AIR, -0.3), (28, 8.4, CLOUD, 0), (31.5, 7.4, CLOUD, 0.4), (35, 5.6, GOLD, 0.4))]
    body = [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), GOLD), (shape(polys=[rod(2.4, 9.5, 2.5, 2.4)]), ramp('123840 1e5860 34808a 60aab0 98d0d0 d0f0ec')), (shape(polys=[rod(9.2, 11, 3.8, 3.8)]), GOLD),
            (shape(polys=[rod(10.5, 24, 2.4, 2.4, 0.4)]), CLOUD, 0.3), (shape(polys=[rod(15, 16.2, 3.4, 3.4)]), GOLD)] + wings + [(shape(polys=[rod(20, 22, 4.4, 3.8)]), GOLD, 0.6), (shape(dots=[(*eye, 2.9)]), AIR, 1.6)]
    def breeze(img, f, n):
        for k in range(2):
            for i in range(7):      # two tails of air that go around
                a = TAU * (f / n + k / 2) - i * 0.27; rad = 5.6 + k * 1.3
                put(img, eye[0] + math.cos(a) * rad, eye[1] + math.sin(a) * rad * 0.62 - math.cos(a) * rad * 0.4, AIR[5 - i // 2])
        for i in range(-3, 4):      # and the swirl inside the ball
            for j in range(-3, 4):
                d_ = math.hypot(i, j)
                if d_ < 2.7 and math.cos(math.atan2(j, i) * 2 + d_ * 1.5 - TAU * f / n * 2) > 0.45: put(img, eye[0] + i, eye[1] + j, AIR[5], False)
    animated('wind', body, (*eye, 2.6), AIR, 12, breeze)

    # arcane: twisted dark staff whose two horns hold a star that never touches them
    star = along(32.5); horn = lambda o: blob([(22, o * 0.6), (24, o * 3.6), (28, o * 5.4), (33.5, o * 4.4), (30, o * 3.6), (26.6, o * 2.4), (25, 0)])
    dusk = ramp('120a1e 2a1840 482a68 6c4494 9468bc c4a0e4')
    body = [(shape(polys=[rod(0, 2.6, 3.0, 3.4)]), GOLD), (shape(polys=[rod(2.4, 9.5, 2.5, 2.4)]), ramp('3a0c34 641a58 922c7c bc509c e088c0 ffc8e8')), (shape(polys=[rod(9.2, 11, 3.8, 3.8)]), GOLD),
            (shape(polys=[rod(10.5, 24, 2.7, 2.4, 0.6, 0.35)]), dusk), (shape(polys=[rod(15, 16.2, 3.4, 3.4)]), GOLD), (shape(polys=[horn(1), horn(-1)]), dusk, 0.6), (shape(polys=[rod(21, 23.4, 4.4, 4)]), GOLD, 0.4),
            (shape(**emblem('star', *star, 3.1), need=0.4), ARCANE, 1.8)]
    def twinkle(img, f, n):
        for k in range(4):
            a = TAU * (f / n + k / 4); put(img, star[0] + math.cos(a) * 5.4, star[1] + math.sin(a) * 5.4 * 0.5 - math.cos(a) * 1.6, ARCANE[4 if k % 2 else 3])
        if f % 4 < 2: put(img, star[0] - 4, star[1] - 3.4, ARCANE[5])
        else: put(img, star[0] + 3.4, star[1] - 4.4, ARCANE[5])
    animated('arcane', body, (*star, 2.6), ARCANE, 12, twinkle)


# ---------------------------------------------------------------- grimoires

def emblem(kind, cx, cy, s):
    p = lambda pts: [[(cx + x * s, cy + y * s) for x, y in pts]]
    if kind == 'fire': return dict(polys=p([(0, -1.25), (0.35, -0.5), (0.75, -0.75), (0.85, 0.3), (0.45, 1), (-0.45, 1), (-0.85, 0.3), (-0.6, -0.35), (-0.3, -0.1)]))
    if kind == 'ice': return dict(lines=[([(cx - math.cos(a) * s * 1.15, cy - math.sin(a) * s * 1.15), (cx + math.cos(a) * s * 1.15, cy + math.sin(a) * s * 1.15)], 1.3) for a in (math.pi / 2, math.pi / 6, -math.pi / 6)])
    if kind == 'lightning': return dict(polys=p([(0.35, -1.25), (-0.75, 0.15), (-0.1, 0.15), (-0.35, 1.25), (0.75, -0.2), (0.1, -0.2)]))
    if kind == 'water': return dict(polys=p([(0, -1.35), (0.5, -0.45), (0.9, 0.3), (0.65, 0.95), (0, 1.2), (-0.65, 0.95), (-0.9, 0.3), (-0.5, -0.45)]))
    if kind == 'plant': return dict(polys=p([(0.95, -1.15), (0.95, -0.1), (0.5, 0.65), (-0.2, 0.75), (-0.75, 1.3), (-1.05, 1.05), (-0.6, 0.4), (-0.75, -0.25), (-0.2, -0.9)]))
    if kind == 'earth': return dict(polys=p([(-0.15, -1.3), (0.35, -0.65), (0.3, 1.1), (-0.45, 1.1), (-0.5, -0.6)]) + p([(0.95, -0.55), (1.1, 0.1), (0.85, 1.1), (0.4, 1.1), (0.45, 0.1)]) + p([(-1.0, -0.15), (-0.6, 0.4), (-0.55, 1.1), (-1.1, 1.1), (-1.25, 0.4)]))
    if kind == 'wind': return dict(lines=[([(cx + (x + 0) * s, cy + y * s) for x, y in pts], 1.25) for pts in ([(-1.25, -0.35), (0.35, -0.35), (0.75, -0.7), (0.45, -1.15), (0.05, -1.0)], [(-1.25, 0.2), (0.95, 0.2), (1.25, -0.2)], [(-0.9, 0.75), (0.2, 0.75), (0.55, 1.05), (0.2, 1.35)])])
    if kind == 'eye': return dict(polys=p([(-1.3, 0), (-0.6, -0.72), (0.6, -0.72), (1.3, 0), (0.6, 0.72), (-0.6, 0.72)]))
    return dict(polys=p([(0, -1.2), (0.28, -0.28), (1.2, 0), (0.28, 0.28), (0, 1.2), (-0.28, 0.28), (-1.2, 0), (-0.28, -0.28)]))


def grimoires():
    red, blue = ramp('2c0808 5a1210 8a201a b43a28 d8603c f49a68'), ramp('0a1a38 14345c 225484 3a7cb0 66a8d6 a8daf4')
    purple, black = ramp('160832 2e1458 4a2484 6c3cb0 9664d8 c8a4f8'), ramp('0c0a10 1a1620 2c2634 443a50 645874 948aa8')
    spec = {'novice': (LEATHER, SILVER, 'star', SILVER, 1), 'fire': (red, GOLD, 'fire', FIRE, 10), 'ice': (blue, SILVER, 'ice', ICE, 10),
            'lightning': (purple, GOLD, 'lightning', BOLT, 10), 'water': (ramp('042028 083c48 0e5e6a 1c8a90 4cbcb4 a4ecdc'), PEARL, 'water', AQUA, 10),
            'plant': (ramp('16200c 283a16 3e5a24 5a8034 80aa4c b8d884'), ramp('2a1a10 4c3220 74502e 9c7444 c49c64 e8cc98'), 'plant', VERDE, 10),
            'earth': (ramp('1e1410 3a281e 5c4030 825e44 ac8460 dcb88c'), GOLD, 'earth', QUARTZ, 10),
            'wind': (ramp('3c5058 647c84 94acb0 c0d4d2 e2eeea ffffff'), GOLD, 'wind', ramp('0c4a54 1c8088 2c9ca0 68ccc8 b4f0e8 ffffff'), 10), 'arcane': (ramp('160a2c 2c1450 4a2478 6c3c9c 9460c0 c89ce4'), GOLD, 'arcane', ARCANE, 10), 'draconic': (black, GOLD, 'eye', FIRE, 42)}
    for name, (cover, metal, sign, colors, frames) in spec.items():
        page = shape(polys=[[(8, 4.5), (28, 4.5), (28, 29), (8, 29)]]); front = shape(polys=[[(4, 2), (26, 2), (26, 27), (4, 27)]]); back = shape(polys=[[(6, 5), (29.5, 5), (29.5, 30.5), (6, 30.5)]])
        corners = [[(26, 2), (26, 8), (20, 2)], [(26, 27), (26, 21), (20, 27)], [(8, 2), (13, 2), (8, 7)], [(8, 27), (13, 27), (8, 22)]]
        body = [(back, cover, -1.2), (page, PAGE, 1), (front, cover), (shape(polys=[[(3, 2), (7.6, 2), (7.6, 27), (3, 27)]]), cover, -0.7)]
        body += [(shape(polys=[[(3, y), (7.8, y), (7.8, y + 2), (3, y + 2)]]), metal) for y in (5, 13.5, 22)] + [(shape(polys=[c]), metal, 0.4) for c in corners]
        if name != 'novice': body += [(shape(polys=[[(24, 12), (30, 12), (30, 17), (24, 17)]]), metal, 0.6), (shape(dots=[(27, 14.5, 1.4)]), colors, 1.5)]
        base = paint(body, 11)
        for y in range(28, 30): base[y, 9:27:2, :3] = PAGE[2]        # page edges
        disc = shape(dots=[(17, 14.5, 6.4)]); inner = shape(dots=[(17, 14.5, 5.3)]); mark = shape(**emblem(sign, 17, 14.5, {'star': 4.4, 'lightning': 5.2}.get(sign, 4.1)), need=0.42)
        sheet = np.zeros((32 * frames, 32, 4)); yy, xx = np.mgrid[0:32, 0:32]
        for f in range(frames):
            img = base.copy(); beat = 0.5 + 0.5 * math.sin(TAU * f / frames)
            for y, x in zip(*np.nonzero(disc)): img[y, x, :3] = metal[3 if (x - 17) + (y - 14.5) < 0 else 1]
            img[inner, :3] = cover[0] * 0.6
            pal, look = colors, 1.0
            if name == 'draconic':  # the eye changes between the elements, and blinks
                k = f / frames * 7; pal = [FIRE, ICE, BOLT, AQUA, VERDE, QUARTZ, AIR][int(k) % 7]; look = 0.25 if k % 1 < 0.1 else 1
            d = np.hypot(xx + 0.5 - 17, yy + 0.5 - 14.5)
            if name != 'novice': img[inner, :3] += (pal[1] - img[inner, :3]) * (np.clip(1 - d / 6.5, 0, 1) * (0.5 + 0.5 * beat))[inner, None]
            m = mark if look == 1 else mark & (np.abs(yy + 0.5 - 14.5) < 1)
            lvl = np.clip(4.7 - d * 0.42 + beat * 0.9, 2, 5).astype(int); img[m, :3] = pal[lvl[m]]
            if name == 'draconic' and look == 1: img[(np.abs(xx - 16.5) < 0.9) & (np.abs(yy + 0.5 - 14.5) < 2.6) & m, :3] = (10, 6, 14)
            sheet[f * 32:(f + 1) * 32] = img
        save(sheet, f'item/{name}_grimoire.png', frames, 3)


# ---------------------------------------------------------------- spell icons

def icons():
    R = {'fire': FIRE, 'ice': ICE, 'lightning': BOLT, 'water': AQUA, 'plant': VERDE, 'earth': ROCKS, 'wind': AIR}
    fern = lambda x0, y0, x1, y1, w: [(x0 + (x1 - x0) * t + (y1 - y0) / math.hypot(x1 - x0, y1 - y0) * w * s * math.sin(math.pi * t ** 0.75), y0 + (y1 - y0) * t - (x1 - x0) / math.hypot(x1 - x0, y1 - y0) * w * s * math.sin(math.pi * t ** 0.75)) for s, ts in ((1, np.linspace(0, 1, 14)), (-1, np.linspace(1, 0, 14))) for t in ts]
    rays = lambda n, L, w, turn, cx=16, cy=16, L0=1: [fern(cx + math.cos(turn + i * TAU / n) * L0, cy + math.sin(turn + i * TAU / n) * L0, cx + math.cos(turn + i * TAU / n) * L, cy + math.sin(turn + i * TAU / n) * L, w) for i in range(n)]
    crescent = lambda cx, cy, R1, turn, k=1.35: [(cx + R1 * math.cos(turn + a), cy + R1 * math.sin(turn + a)) for a in np.linspace(-k, k, 18)] + [(cx + R1 * (0.62 * math.cos(turn + a) + 0.0), cy + R1 * (0.62 * math.sin(turn + a))) if abs(a) < k * 0.8 else (cx + R1 * math.cos(turn + a), cy + R1 * math.sin(turn + a)) for a in np.linspace(k, -k, 18)]
    snake = [(16 + 9 * math.cos(t) * (1 - t * 0.05), 21 - t * 2.1 + 3 * math.sin(t)) for t in np.linspace(0, 6.2, 40)]
    flame = lambda cx, cy, s: [(cx, cy - 1.5 * s), (cx + .45 * s, cy - .6 * s), (cx + .85 * s, cy - .8 * s), (cx + .9 * s, cy + .3 * s), (cx + .45 * s, cy + s), (cx - .45 * s, cy + s), (cx - .9 * s, cy + .3 * s), (cx - .65 * s, cy - .4 * s), (cx - .3 * s, cy - .2 * s)]
    cry = lambda x0, y0, x1, y1, w: (lambda nx, ny: [(x0 + nx * w * .6, y0 + ny * w * .6), (x0 * .35 + x1 * .65 + nx * w, y0 * .35 + y1 * .65 + ny * w), (x1, y1), (x0 * .35 + x1 * .65 - nx * w, y0 * .35 + y1 * .65 - ny * w), (x0 - nx * w * .6, y0 - ny * w * .6)])(-(y1 - y0) / math.hypot(x1 - x0, y1 - y0), (x1 - x0) / math.hypot(x1 - x0, y1 - y0))
    zig = [(20, 3), (10, 17), (15.5, 17), (11, 29), (23, 13.5), (17, 13.5)]
    feathers = lambda s: [[(16 + s * 1, 17), (16 + s * (13 - i * 1.5), 4 + i * 4.6), (16 + s * (12.5 - i * 1.8), 8.5 + i * 4.6), (16 + s * 2, 20 + i)] for i in range(4)]
    art = {
        'ember_lance': ('fire', [dict(polys=[[(3, 29), (9, 17), (14, 18), (22, 10), (15, 21), (14, 25)]]), dict(polys=[cry(9, 23, 28, 4, 2.6)])]),
        'dragon_breath': ('fire', [dict(polys=[[(1, 9), (4, 6), (2, 1), (8, 5), (12, 5), (20, 8), (20, 10.5), (12, 11.5), (17, 14.5), (16, 16.5), (9, 16), (5, 20), (1, 21)]]), dict(polys=[[(18, 12.5), (26, 12), (31, 16), (28, 19), (31, 23), (26, 24), (26, 30), (21, 26), (17, 29), (17, 23), (13, 21), (18, 18)]]), dict(polys=[[(19, 14), (26, 17), (25, 21), (21, 24), (18, 20)]], dots=[(8.5, 8.6, 1)])]),
        'phoenix_rise': ('fire', [dict(polys=feathers(1) + feathers(-1)), dict(polys=[[(16, 5), (19, 12), (18, 22), (20.5, 29), (16, 25), (11.5, 29), (14, 22), (13, 12)]])]),
        'falling_star': ('fire', [dict(polys=[[(30, 2), (24, 14), (18, 25), (7, 14), (17, 7)]]), dict(polys=[[(27, 5), (17, 22), (10, 15)]]), dict(dots=[(11.5, 20.5, 6.5)])]),
        'frost_shards': ('ice', [dict(polys=[cry(4, 17, 16, 4, 2.1), cry(15, 28, 28, 16, 2.1)]), dict(polys=[cry(6, 26, 27, 5, 2.9)])]),
        'glacier_burst': ('ice', [dict(polys=[cry(8, 28, 3, 13, 2.4), cry(24, 28, 29, 13, 2.4)]), dict(polys=[cry(11, 28, 9.5, 8, 2.8), cry(21, 28, 23, 9, 2.8)]), dict(polys=[cry(16, 29, 16, 2, 3.4)])]),
        'frozen_tomb': ('ice', [dict(polys=[[(8, 3), (24, 3), (28, 8), (28, 26), (24, 29), (8, 29), (4, 26), (4, 8)]]), dict(dots=[(16, 11, 3.4)], polys=[[(10, 25), (11, 16), (21, 16), (22, 25)]])]),
        'blizzard': ('ice', [dict(lines=[([(16 + (13.5 - t * 6) * math.cos(a0 + t * 3), 16 + (13.5 - t * 6) * math.sin(a0 + t * 3)) for t in np.linspace(0, 1, 14)], 2) for a0 in (0, TAU / 3, 2 * TAU / 3)]),
                             dict(lines=[([(16 - math.cos(a) * 7, 16 - math.sin(a) * 7), (16 + math.cos(a) * 7, 16 + math.sin(a) * 7)], 1.8) for a in (math.pi / 2, math.pi / 6, -math.pi / 6)])]),
        'chain_spark': ('lightning', [dict(lines=[([(5, 7), (10, 9), (9, 14), (15, 16), (20, 13), (21, 20), (27, 25)], 2)]), dict(dots=[(5, 7, 3), (15, 16, 3), (27, 25, 3)])]),
        'storm_step': ('lightning', [dict(lines=[([(2, y), (13 + d, y)], 1.4) for y, d in ((8, 0), (15, -3), (22, 1))]), dict(polys=[[(13, 4), (20, 4), (20, 18), (29, 22), (29, 27), (13, 27)]]), dict(polys=[[(18, 7), (14.5, 16), (17, 16), (15.5, 24), (22, 14), (18.6, 14)]])]),
        'tempest_orb': ('lightning', [dict(lines=[([(16 + 13 * math.cos(t) * math.cos(.5) - 5 * math.sin(t) * math.sin(.5), 16 + 13 * math.cos(t) * math.sin(.5) + 5 * math.sin(t) * math.cos(.5)) for t in np.linspace(0, TAU, 40)], 1.5),
                                                  ([(16 + 13 * math.cos(t) * math.cos(-.8) - 5 * math.sin(t) * math.sin(-.8), 16 + 13 * math.cos(t) * math.sin(-.8) + 5 * math.sin(t) * math.cos(-.8)) for t in np.linspace(0, TAU, 40)], 1.5)]), dict(dots=[(16, 16, 6.5)])]),
        'thunder_judgement': ('lightning', [dict(dots=[(8, 8, 5), (15, 6, 5.5), (23, 8, 5)]), dict(polys=[[(19, 8), (10, 20), (15, 20), (11, 30), (22, 17), (17, 17)]])]),
        'tide_blades': ('water', [dict(polys=[crescent(6, 21, 11, -0.7)]), dict(polys=[crescent(9, 19, 14.5, -0.7)]), dict(lines=[([(4, 29), (15, 20)], 1.3), ([(3, 22), (10, 17)], 1.2)])]),
        'bubble_prison': ('water', [dict(lines=[([(16 + 12.5 * math.cos(a), 15 + 12.5 * math.sin(a)) for a in np.linspace(0, TAU, 60)], 2.2)], dots=[(5, 27, 2), (27, 28, 1.6)]), dict(dots=[(16, 10.5, 3)], polys=[[(10.5, 22), (12, 14.5), (20, 14.5), (21.5, 22), (18, 23), (16, 21), (14, 23)]]), dict(lines=[([(16 + 9.4 * math.cos(a), 15 + 9.4 * math.sin(a)) for a in np.linspace(3.5, 4.4, 12)], 1.8)])]),
        'tidal_wave': ('water', [dict(polys=[[(1, 29), (1, 18), (6, 9), (14, 4), (23, 5), (29, 11), (29, 17), (25, 13), (20, 13), (17, 18), (20, 24), (31, 26), (31, 29)]]), dict(lines=[([(3, 26), (6, 16), (12, 9), (20, 7), (26, 11)], 1.5), ([(7, 27), (10, 18), (14, 13)], 1.4)], dots=[(27, 20, 1.6), (30, 5, 1.3), (23, 20, 1.2)])]),
        'leviathan': ('water', [dict(lines=[([(16 + 14 * math.cos(a), 26 + 4 * math.sin(a)) for a in np.linspace(0, TAU, 40)], 1.6), ([(16 + 8 * math.cos(a), 26 + 2 * math.sin(a)) for a in np.linspace(0, TAU, 40)], 1.3)]),
                                dict(lines=[([(17, 27), (24, 23), (24, 17), (15, 15), (9, 11), (12, 6), (18, 6)], 4.4)]), dict(polys=[[(15, 2), (22, 2), (29, 6), (29, 8), (23, 8.5), (28, 11), (21, 12), (15, 9)], [(17, 3), (9, 0), (13, 6)]]), dict(dots=[(20.5, 5, 1.2)])]),
        'razor_leaves': ('plant', [dict(lines=[([(16 + 14 * math.cos(a0 + t), 16 + 14 * math.sin(a0 + t)) for t in np.linspace(0, 1.2, 14)], 1.4) for a0 in (0.5, 0.5 + TAU / 3, 0.5 + 2 * TAU / 3)]), dict(polys=rays(3, 14.5, 4.6, -1.9)),
                                   dict(lines=[([(16, 16), (16 + 11 * math.cos(-1.9 + i * TAU / 3), 16 + 11 * math.sin(-1.9 + i * TAU / 3))], 1) for i in range(3)], dots=[(16, 16, 2.4)])]),
        'strangling_vines': ('plant', [dict(dots=[(16, 8, 4)], polys=[[(10, 27), (11, 13.5), (21, 13.5), (22, 27), (18, 30), (14, 30)]], ramp=ramp('10160e 20301c 34502c 4c7040 6c9458 90b878')),
                                       dict(lines=[([(16 + 9.5 * math.cos(t), 27 - t * 1.75 + 2.2 * math.sin(t)) for t in np.linspace(k * TAU / 2 + 0.1, k * TAU / 2 + 3.0, 14)], 2.4) for k in (0, 2, 4)]),
                                       dict(polys=[[(6, 22), (2, 20), (6, 19)], [(25, 17), (30, 14), (25, 14)], [(7, 11), (2, 8), (8, 8)], [(12, 23), (13, 19), (14.5, 23)], [(18, 13), (20, 9), (20.5, 13)]], ramp=BLOSSOM)]),
        'life_bloom': ('plant', [dict(polys=rays(6, 15, 3.4, 0.5)), dict(polys=rays(6, 13, 4.6, 0.02), ramp=BLOSSOM), dict(dots=[(16, 16, 4.2)], ramp=GOLD)]),
        'devourer': ('plant', [dict(polys=rays(9, 15.5, 3.2, 0.1, 13, 17), ramp=BLOSSOM), dict(polys=[[(4, 17), (6, 8), (14, 3), (23, 4), (30, 11), (18, 15)], [(4, 18), (17, 20), (29, 24), (22, 29), (12, 29), (6, 25)]]),
                               dict(polys=[[(x, 14.6 - (x - 14) * 0.28), (x + 3, 14 - (x - 14) * 0.28), (x + 1.8, 18.6 - (x - 14) * 0.22)] for x in (13, 17, 21, 25)] + [[(x, 20 + (x - 14) * 0.26), (x + 3, 20.6 + (x - 14) * 0.26), (x + 1.3, 16.6 + (x - 14) * 0.3)] for x in (12, 16, 20, 24)], ramp=BONE), dict(dots=[(17, 8, 1.7), (22, 7.6, 1.2)], ramp=GOLD)]),
        'boulder_toss': ('earth', [dict(lines=[([(2, 30), (9, 23)], 1.6), ([(1, 23), (6, 18)], 1.4), ([(9, 31), (14, 26)], 1.4)]), dict(polys=[[(9, 14), (12, 6), (20, 3), (27, 6), (30, 13), (28, 21), (21, 25), (13, 23)]]),
                                   dict(polys=[cry(14, 12, 9, 3, 1.7), cry(24, 12, 31, 5, 1.7), cry(18, 17, 17, 28, 1.7)], ramp=QUARTZ)]),
        'stone_jaws': ('earth', [dict(polys=[cry(4, 30, 13, 15, 2.6), cry(28, 30, 19, 15, 2.6)]), dict(polys=[cry(2, 28, 12, 7, 2.9), cry(30, 28, 20, 7, 2.9), cry(11, 31, 15, 20, 2), cry(21, 31, 17, 20, 2)]), dict(polys=[cry(16, 13, 16, 2, 1.7)], ramp=QUARTZ)]),
        'crystal_bulwark': ('earth', [dict(polys=[[(16, 3), (27, 7), (26, 18), (16, 29), (6, 18), (5, 7)]]), dict(polys=[[(16, 6), (24, 9), (23, 17), (16, 25), (9, 17), (8, 9)]], ramp=QUARTZ), dict(polys=[cry(3, 26, 3, 12, 1.7), cry(29, 26, 29, 12, 1.7), cry(16, 20, 16, 8, 1.9)], ramp=QUARTZ)]),
        'colossus': ('earth', [dict(polys=[[(3, 31), (4, 20), (9, 14), (23, 14), (28, 20), (29, 31)]]), dict(polys=[[(1, 16), (1, 6), (5, 3), (9, 6), (9, 14), (5, 18)], [(31, 16), (31, 6), (27, 3), (23, 6), (23, 14), (27, 18)], [(11, 5), (16, 3), (21, 5), (21, 13), (16, 16), (11, 13)]]),
                               dict(polys=[cry(16, 28, 16, 18, 2.4)], ramp=QUARTZ), dict(dots=[(13.8, 9, 1.2), (18.2, 9, 1.2)], ramp=GOLD)]),
    }
    quill = lambda x0, y0, x1, y1, w: fern(x0, y0, x1, y1, w)
    swirl = lambda cx, cy, r0, r1, a0, turns, sq=1: [(cx + (r0 + (r1 - r0) * t) * math.cos(a0 + t * turns), cy + (r0 + (r1 - r0) * t) * math.sin(a0 + t * turns) * sq) for t in np.linspace(0, 1, 40)]
    art |= {
        'feather_storm': ('wind', [dict(lines=[([(1, y), (12 + d, y - 5)], 1.3) for y, d in ((13, 0), (22, 2), (30, 5))]), dict(polys=[quill(8, 19, 24, 3, 2.6), quill(14, 30, 30, 15, 2.6)], ramp=CLOUD), dict(polys=[quill(6, 27, 29, 7, 3.4)], ramp=CLOUD), dict(lines=[([(5, 28), (26, 9.6)], 1)], ramp=GOLD)]),
        'skyfall': ('wind', [dict(lines=[(swirl(16, 5 + i * 5.2, 12.5 - i * 1.6, 12.5 - i * 1.6, 0.3 + i, 5.4, 0.3), 1.7) for i in range(5)]), dict(polys=[[(12.5, 7), (19.5, 7), (19.5, 18), (25, 18), (16, 29.5), (7, 18), (12.5, 18)]], ramp=CLOUD)]),
        'zephyr_mantle': ('wind', [dict(lines=[(swirl(16, 16, 13.4, 13.4, a, 2.2), 2) for a in (0.2, 0.2 + math.pi)]), dict(dots=[(16, 9.5, 3.4)], polys=[[(10, 27), (11.2, 14), (20.8, 14), (22, 27), (16, 24)]], ramp=CLOUD), dict(lines=[([(4, 20), (12, 17.5), (21, 19.5), (28, 15)], 1.8), ([(4, 13), (10, 15), (18, 13), (27, 9)], 1.4)])]),
        'great_roc': ('wind', [dict(lines=[(swirl(16, 27, 11, 4, 0, 9, 0.34), 1.5)]), dict(polys=[quill(15 + s * 1, 13, 15.5 + s * 15, 3 + i * 4.6, 2.4) for s in (-1, 1) for i in range(4)], ramp=CLOUD), dict(polys=[[(16, 4), (19, 9), (18.4, 18), (16, 23), (13.6, 18), (13, 9)]], ramp=CLOUD), dict(polys=[[(14.4, 6), (17.6, 6), (16, 11)], quill(16, 18, 11, 26, 1.7), quill(16, 18, 16, 28, 1.7), quill(16, 18, 21, 26, 1.7)], ramp=GOLD), dict(dots=[(14, 6.2, 0.8), (18, 6.2, 0.8)])]),
    }
    for name, (school, layers) in art.items(): icon(name, school, layers)


SCHOOLS = {'fire': FIRE, 'ice': ICE, 'lightning': BOLT, 'water': AQUA, 'plant': VERDE, 'earth': ROCKS, 'wind': AIR, 'arcane': ARCANE}


def icon(name, school, layers):
        x, y, r = grid(32)
        c = SCHOOLS[school]; out = np.zeros((32, 32, 4)); out[..., 3] = 255
        t = np.clip(1.05 - r * 0.8, 0, 1) + (noise(len(name), 32, 32, 3) - 0.5) * 0.25
        out[..., :3] = c[0] * 0.45 + (c[1] - c[0] * 0.45) * np.clip(t, 0, 1)[..., None] * 0.85
        allm = np.any([shape(**l, need=0.45) for l in layers], axis=0); halo = np.clip(ndi.gaussian_filter(allm.astype(float), 2.2) * 1.2, 0, 1)
        out[..., :3] += (c[2] - out[..., :3]) * (halo * 0.75)[..., None]
        for i, l in enumerate(layers):
            p = paint([(shape(**l, need=0.45), l.get('ramp', c), 0.1 + 1.3 * i / max(1, len(layers) - 1))], i + 3, False); m = p[..., 3] > 0
            shade = ndi.binary_dilation(m) & ~m; out[shade, :3] *= 0.55; out[m] = p[m]
        rim = np.zeros((32, 32), bool); rim[[0, -1]] = True; rim[:, [0, -1]] = True; out[rim, :3] = c[1]
        save(out, f'gui/spell/{name}.png')


# ---------------------------------------------------------------- interface

def interface():
    f = np.zeros((10, 64, 4)); f[..., 3] = 255
    for j in range(10):
        for i in range(64):
            e = min(i, 63 - i, j, 9 - j); f[j, i, :3] = [(14, 10, 24), GOLD[4 if j < 5 else 2], (22, 16, 40)][min(e, 2)]
    for j, i in ((0, 0), (0, 63), (9, 0), (9, 63)): f[j, i, 3] = 0
    f[3:7, 3:61, :3] = (12, 10, 30); save(f, 'gui/mana_frame.png')
    n = noise(31, 4, 64, 1.6); fill = np.zeros((4, 64, 4)); fill[..., 3] = 255
    blue = ramp('123a9c 1f62d8 3c94f8 6cc2ff a8e4ff e8fbff')
    for j in range(4):
        for i in range(64): fill[j, i, :3] = blue[int(np.clip(1.2 + n[j, i] * 2.8 + (j == 0) * 1.2 - (j == 3), 0, 5))]
    save(fill, 'gui/mana_fill.png')
    s = np.zeros((24, 24, 4)); s[..., 3] = 255
    for j in range(24):
        for i in range(24):
            e = min(i, 23 - i, j, 23 - j); s[j, i, :3] = [(14, 10, 24), GOLD[4] if i + j < 23 else GOLD[2], GOLD[2] if i + j < 23 else GOLD[1], (14, 10, 24)][min(e, 3)]
    for j in (0, 1, 22, 23):
        for i in (0, 1, 22, 23):
            if (j in (0, 23)) and (i in (0, 23)): s[j, i, 3] = 0
            elif 1 <= j <= 22 and 1 <= i <= 22: s[j, i, :3] = GOLD[5]
    save(s, 'gui/spell_slot.png')
    # wheel: dark glass ring with golden runes
    N, k = 256, 4; img = Image.new('L', (N * k, N * k), 0); d = ImageDraw.Draw(img); c = N * k / 2
    for r, w in ((0.985, 8), (0.955, 4), (0.56, 7)): d.ellipse([c - r * c, c - r * c, c + r * c, c + r * c], outline=255, width=w)
    for i in range(48):
        a = i * TAU / 48; L = 0.06 if i % 4 == 0 else 0.03; d.line([(c + math.cos(a) * 0.955 * c, c + math.sin(a) * 0.955 * c), (c + math.cos(a) * (0.955 - L) * c, c + math.sin(a) * (0.955 - L) * c)], fill=230, width=7)
    for i in range(16): rune(d, c + math.cos(i * TAU / 16) * 0.61 * c, c + math.sin(i * TAU / 16) * 0.61 * c, 14, i + 70, i * TAU / 16 + math.pi / 2, 5)
    line = np.asarray(img.resize((N, N), Image.LANCZOS), float) / 255; x, y, r = grid(N)
    out = np.zeros((N, N, 4)); glass = (r < 0.985) * np.where(r > 0.56, 0.62, 0.72)
    out[..., :3] = np.array([14, 10, 30]) + (GOLD[4] - np.array([14, 10, 30])) * line[..., None]; out[..., 3] = np.clip(np.maximum(glass, line), 0, 1) * 255
    save(out, 'gui/wheel.png')
    # empty curios slot
    m = shape(16, polys=[[(3, 2), (12.5, 2), (12.5, 14), (3, 14)]]); e = np.zeros((16, 16, 4)); e[m] = (85, 85, 85, 255); e[ndi.binary_erosion(m)] = (139, 139, 139, 255); e[3:13, 5] = (85, 85, 85, 255); e[6:10, 7:11] = (100, 100, 100, 255)
    save(e, 'slot/empty_grimoire_slot.png')


# ---------------------------------------------------------------- robes

ROBES = {   # cloth, lining, trim, jewel, emblem
    'apprentice': (ramp('1c1830 2e2a4e 443f6e 5c5890 7c7ab0 a4a4d0'), ramp('201a16 3c3028 5a4a3c 7c6852 a08a6e c4b094'), ramp('3a2c1a 6a5230 957848 bc9e66 dcc490 f4e6c0'), SILVER, 'star'),
    'fire': (ramp('24080a 480e10 741816 9c281e c4442c e87850'), ramp('140c0e 281a1c 40282a 5c3a3a 7e5450 a47a70'), GOLD, FIRE, 'fire'),
    'ice': (ramp('16305a 28548a 467eb4 74a8d4 a8d0ec dcf2ff'), ramp('5c7490 86a0b8 aec6d8 d0e2ee e8f4fa ffffff'), SILVER, ICE, 'ice'),
    'lightning': (ramp('160a2c 2a164e 422474 5e3a9c 8258c4 ae8ae8'), ramp('0e0c16 1c1a2a 302c46 484264 686088 968eb4'), GOLD, BOLT, 'lightning'),
    'water': (ramp('04202c 083c4c 0e6070 1c8c96 50bcb8 a8ece0'), ramp('0a1838 142c5c 24488a 3c70b8 74a8e0 c0e0fc'), GOLD, AQUA, 'water'),
    'plant': (ramp('0e2410 1c401a 2e6428 4a8c3a 78b854 b4e08c'), ramp('2c1c10 4a3220 6c4e32 906c48 b4946a d8bf98'), GOLD, BLOSSOM, 'plant'),
    'earth': (ramp('24140c 48291a 744528 a0683c cc9458 f0c890'), ramp('1c1a20 34303a 524c5a 746c7e a098aa d4ccdc'), GOLD, QUARTZ, 'earth'),
    'arcane': (ramp('1a0c34 321858 4e2a80 704aa8 9c78cc ccb0ec'), ramp('3a0c34 641a58 922c7c bc509c e088c0 ffc8e8'), GOLD, ARCANE, 'arcane'),
    'wind': (ramp('46565e 70848a a0b4b6 cadad8 e8f2ee ffffff'), ramp('16363e 24565e 3c7c84 64a4a8 98ccc8 d0f0e8'), GOLD, ramp('0c4a54 1c8088 34a8a8 78dcd0 c0faec ffffff'), 'wind'),
}


def robes():
    for name, (cloth, lining, trim, jewel, sign) in ROBES.items():
        t = np.zeros((64, 128, 4)); grain = noise(41, 64, 128, 0.7); fancy = name != 'apprentice'

        def box(u, v, w, h, d, colour):
            faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
            for face, (x0, y0, W, H) in faces.items():
                for j in range(H):
                    for i in range(W):
                        c = colour(face, i, j, W, H)
                        if c is not None: t[y0 + j, x0 + i] = (*c, 255)

        def fabric(ramp_, i, j, W, H, fold=2.3, base=2.4, x=0):
            return ramp_[int(np.clip(base + 0.95 * math.sin((i + x) * fold) - 0.9 * j / max(1, H) + (grain[(j * 3) % 64, (i * 5 + x * 7) % 128] - 0.5) * 1.3, 0, 5))]

        def hem(ramp_, rows, **kw):
            def f(face, i, j, W, H):
                if face in ('top', 'bottom'): return fabric(ramp_ if face == 'top' else lining, i, j, W, H, 0.8)
                k = H - 1 - j
                if k < rows: return trim[3 if (i + k) % 3 else 4] if k == rows - 1 or not fancy else (jewel[4] if i % 4 == 1 else trim[1])
                return fabric(ramp_, i, j, W, H, **kw)
            return f

        def brim(face, i, j, W, H):
            if face in ('top', 'bottom'):
                e = min(i, j, W - 1 - i, H - 1 - j)
                return trim[3 if (i + j) % 4 else 4] if e == 0 else fabric(cloth if face == 'top' else lining, i + j, 0, W, H, 0.7, 2.1 if e > 2 else 2.8)
            return trim[2 if i % 3 else 3]
        box(0, 0, 16, 1, 16, brim)
        def band(face, i, j, W, H):
            if face not in ('top', 'bottom') and j >= H - 2: return trim[4 if j == H - 2 else 2] if (i % 3 or not fancy) else jewel[4]
            return fabric(cloth, i, j, W, H, 1.7, 2.8)
        box(0, 17, 9, 5, 9, band); box(36, 17, 6, 4, 6, lambda f, i, j, W, H: fabric(cloth, i, j, W, H, 1.7, 2.9)); box(60, 17, 4, 4, 4, lambda f, i, j, W, H: fabric(cloth, i, j, W, H, 1.7, 3.1))
        box(76, 17, 2, 4, 2, lambda f, i, j, W, H: (jewel if fancy else trim)[4 if j < 2 else 3]); box(84, 17, 3, 3, 1, lambda f, i, j, W, H: jewel[5] if i == 1 and j == 1 else jewel[4] if (i + j) % 2 else trim[3])

        mark = shape(16, **emblem(sign, 8, 8, 3.2), need=0.4)
        def chest(face, i, j, W, H):
            if face == 'front':
                gap = abs(i - 3.5)
                if gap < 1.0 and j > 0: return lining[int(np.clip(3 - j * 0.12 + (j % 2) * 0.6, 0, 5))]
                if gap < 2.0: return trim[4 if (j + i) % 3 else 3]
                if j in (8, 9): return trim[2 if j == 9 else 3]
            if face == 'back' and j in (8, 9): return trim[2 if j == 9 else 3]
            if face in ('left', 'right') and j in (8, 9): return trim[1 if j == 9 else 2]
            return fabric(cloth, i, j, W, H, 1.9, 2.7)
        box(0, 32, 8, 12, 4, chest)
        box(24, 32, 4, 8, 4, lambda f, i, j, W, H: fabric(cloth, i, j, W, H, 1.6, 2.8)); box(40, 32, 5, 4, 6, hem(cloth, 2 if fancy else 1, base=2.6))
        def skirt(face, i, j, W, H):
            return hem(cloth, 3 if fancy else 1, fold=1.5, base=2.9)(face, i, j, W, H)
        box(62, 32, 5, 10, 6, skirt)
        def cape(face, i, j, W, H):
            if face in ('front', 'back'):
                if i in (0, W - 1): return trim[3 if j % 3 else 4]
                k = H - 1 - j
                if fancy and k < 3: return trim[2] if k == 0 else jewel[3 + (i + j) % 2] if (i + j) % 3 == 0 else trim[1]
                if face == 'back' and fancy and 3 <= j < 13:
                    y, x = j + 0, i + 3
                    if mark[min(15, y), min(15, x)]: return jewel[4 if (i + j) % 3 else 5]
                return fabric(cloth if face == 'back' else lining, i, j, W, H, 1.4, 3.0)
            return trim[2]
        box(96, 32, 10, 20, 1, cape)
        box(64, 0, 10, 3, 6, lambda f, i, j, W, H: trim[4 if (i + j) % 3 else 3] if f not in ('top', 'bottom') and j == 0 else jewel[5] if f == 'front' and fancy and j == 1 and i in (4, 5) else fabric(lining, i, j, W, H, 1.2, 3.0))
        box(96, 0, 5, 3, 6, lambda f, i, j, W, H: trim[4] if f not in ('top', 'bottom') and j == H - 1 else jewel[4] if f == 'top' and i == 2 and j in (2, 3) else trim[2] if f == 'top' and (i in (0, W - 1) or j in (0, H - 1)) else fabric(cloth, i, j, W, H, 1.1, 3.2))
        box(0, 48, 4, 12, 4, lambda f, i, j, W, H: fabric(lining, i, j, W, H, 1.5, 2.8)); box(44, 48, 8, 4, 4, lambda f, i, j, W, H: jewel[4] if f == 'front' and i in (3, 4) and j in (1, 2) else trim[3 if (i + j) % 3 else 2] if j in (0, H - 1) else LEATHER[2])
        box(16, 48, 4, 6, 4, lambda f, i, j, W, H: trim[3 if i % 2 else 4] if f not in ('top', 'bottom') and j == 0 else trim[2] if f == 'front' and j == 3 else fabric(LEATHER if name in ('apprentice', 'fire') else lining, i, j, W, H, 1.0, 2.3))
        box(32, 48, 3, 2, 3, lambda f, i, j, W, H: fabric(LEATHER if name in ('apprentice', 'fire') else lining, i, j, W, H, 1.0, 2.6))
        for layer in ('humanoid', 'humanoid_leggings'): save(t, f'entity/equipment/{layer}/{name}_robes.png')

        # inventory icons
        jewel_dot = lambda x, y, r=1.6: (shape(dots=[(x, y, r)]), jewel, 1.3)
        save(paint([(shape(polys=[[(1, 25), (9, 21), (23, 21), (31, 25), (24, 29), (8, 29)]]), cloth, -0.3), (shape(polys=[[(8, 24), (11, 13), (15, 6), (23, 2), (28, 6), (22, 8), (22, 15), (24, 24)]]), cloth, 0.5),
                    (shape(polys=[[(8, 24), (8.8, 20.5), (23.4, 20.5), (24, 24), (16, 25.5)]]), trim), jewel_dot(16, 22.6, 1.9)] + ([jewel_dot(27.5, 6.3, 1.7)] if fancy else []), 5), f'item/{name}_hat.png')
        save(paint([(shape(polys=[[(9, 4), (2, 10), (1, 23), (7, 24), (10, 13)]]), cloth, -0.2), (shape(polys=[[(23, 4), (30, 10), (31, 23), (25, 24), (22, 13)]]), cloth, -0.4), (shape(polys=[[(1, 21), (7.4, 22), (7, 25), (1, 24)]]), trim), (shape(polys=[[(31, 21), (24.6, 22), (25, 25), (31, 24)]]), trim),
                    (shape(polys=[[(9, 4), (23, 4), (23, 15), (26, 30), (6, 30), (9, 15)]]), cloth, 0.2), (shape(polys=[[(6.3, 28), (25.7, 28), (26, 31), (6, 31)]]), trim), (shape(polys=[[(14.5, 5), (17.5, 5), (18.5, 30), (13.5, 30)]]), lining, 0.4),
                    (shape(polys=[[(8.8, 15), (23.2, 15), (23.4, 18), (8.6, 18)]]), trim), (shape(polys=[[(9, 3), (23, 3), (16, 10)]]), trim, 0.3), jewel_dot(16, 7, 1.8), jewel_dot(16, 16.5, 1.5)], 6), f'item/{name}_robe.png')
        save(paint([(shape(polys=[[(7, 4), (25, 4), (27, 29), (18.4, 29), (16, 13), (13.6, 29), (5, 29)]]), lining, 0.3), (shape(polys=[[(6.6, 3), (25.4, 3), (25.6, 7), (6.4, 7)]]), LEATHER, 0.4), (shape(polys=[[(5, 26.5), (13.8, 26.5), (13.6, 29.5), (5, 29.5)], [(18.2, 26.5), (27, 26.5), (27, 29.5), (18.4, 29.5)]]), trim), jewel_dot(16, 5, 2)], 7), f'item/{name}_leggings.png')
        shoe = LEATHER if name in ('apprentice', 'fire') else lining
        save(paint([(shape(polys=[[(18, 6), (26, 6), (26, 18), (30.5, 21), (30.5, 26), (18, 26)]]), shoe, -0.5), (shape(polys=[[(6, 8), (14, 8), (14, 20), (19, 23), (19, 29), (6, 29)]]), shoe, 0.4), (shape(polys=[[(17.6, 4.5), (26.4, 4.5), (26.4, 8), (17.6, 8)], [(5.6, 6.5), (14.4, 6.5), (14.4, 10), (5.6, 10)]]), trim), jewel_dot(10, 16, 1.5)], 8), f'item/{name}_boots.png')


def preview(path):
    items = sorted((OUT / 'item').glob('*.png')) + sorted((OUT / 'gui/spell').glob('*.png')); k = 4; cols = 10
    rows = math.ceil(len(items) / cols); sheet = Image.new('RGBA', (cols * 36 * k, rows * 36 * k + 520), (58, 60, 70, 255))
    for i, p in enumerate(items):
        im = Image.open(p).convert('RGBA'); im = im.crop((0, 0, 32, 32)).resize((32 * k, 32 * k), Image.NEAREST); sheet.alpha_composite(im, ((i % cols) * 36 * k + 8, (i // cols) * 36 * k + 8))
    x = 8
    for p in ('sigil_wind', 'sigil_earth', 'wind', 'curl', 'plume', 'stone'):
        im = Image.open(OUT / f'effect/{p}.png').convert('RGBA').resize((236, 236)); black = Image.new('RGBA', im.size, (0, 0, 0, 255)); black.alpha_composite(im); sheet.paste(black, (x, rows * 36 * k + 8)); x += 240
    x = 8
    for n in list(ROBES)[-3:]: sheet.alpha_composite(Image.open(OUT / f'entity/equipment/humanoid/{n}_robes.png').resize((384, 192), Image.NEAREST), (x, rows * 36 * k + 260)); x += 390
    sheet.save(path)


if __name__ == '__main__':
    import arcana
    effects(); wands(); grimoires(); icons(); interface(); robes(); arcana.run()
    if len(sys.argv) > 1: preview(sys.argv[1])
    print(sum(1 for _ in OUT.rglob('*.png')), 'textures')
