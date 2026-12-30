"""Blocks and icons of the dungeons, drawn from shapes with light and an outline."""
import json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd

OUT = Path(__file__).resolve().parents[2] / 'dungeons/src/main/resources/assets/dragon_dungeons'
K = 8
ramp = lambda s: np.array([[int(c[i:i + 2], 16) for i in (0, 2, 4)] for c in s.split()], float)
STONE = ramp('16141c 262430 3a3846 525060 6e6c7e 908ea0 b8b6c6')
GOLD = ramp('4a2608 7e4a10 b87c1c e4ae34 fcd968 fff6c0')
STEEL = ramp('1e222c 3c4454 647084 94a2b4 c8d4e0 ffffff')
RUNE = ramp('0a4a58 128898 34d0d8 a4fff4 ffffff')
PURPLE = ramp('1c0a36 40167a 7030c4 a868f4 dcb8ff ffffff')
WOOD = ramp('24120a 42220f 663a1a 8c5628 b47a3e d8a464')
ROPE = ramp('4a3216 7a5628 a8803e d0aa60 f0d490')
EMBER = ramp('3a0a04 8a1c06 dc4a0c ff9a20 ffe070 ffffe0')


class Pic:
    def __init__(s, n=32):
        s.n = n; s.a = np.zeros((n, n, 4)); s.noise = nd.gaussian_filter(np.random.default_rng(5).random((n, n)), 0.7); s.noise = (s.noise - s.noise.mean()) / s.noise.std()

    def lay(s, draw, colours, base=0.5, light=0.5, rough=0.05, swell=4.0, steps=10):
        im = Image.new('L', (s.n * K, s.n * K)); draw(ImageDraw.Draw(im)); m = np.asarray(im.resize((s.n, s.n), Image.BOX)) > 127
        h = np.sqrt(np.clip(nd.distance_transform_edt(m) / swell, 0, 1)); gy, gx = np.gradient(nd.gaussian_filter(h, 0.6)); v = base + light * (-gx * 0.75 - gy) + rough * s.noise
        q = (np.floor(np.clip(v, 0, 0.999) * steps) + 0.5) / steps * (len(colours) - 1); i = np.floor(q).astype(int); k = (q - i)[..., None]
        s.a[m] = np.dstack([colours[i] * (1 - k) + colours[np.minimum(i + 1, len(colours) - 1)] * k, np.full((s.n, s.n), 255.)])[m]; return s

    def poly(s, pts, *c, **k): return s.lay(lambda d: d.polygon([(x * K, y * K) for x, y in pts], fill=255), *c, **k)
    def oval(s, x, y, rx, ry, *c, **k): return s.lay(lambda d: d.ellipse([(x - rx) * K, (y - ry) * K, (x + rx) * K, (y + ry) * K], fill=255), *c, **k)
    def ring(s, x, y, r, w, *c, **k): return s.lay(lambda d: d.ellipse([(x - r) * K, (y - r) * K, (x + r) * K, (y + r) * K], outline=255, width=int(w * K)), *c, **k)
    def line(s, pts, w, *c, **k): return s.lay(lambda d: d.line([(x * K, y * K) for x, y in pts], fill=255, width=int(w * K), joint='curve'), *c, **k)

    def dot(s, x, y, c): s.a[int(y), int(x)] = [*[int(c[i:i + 2], 16) for i in (0, 2, 4)], 255]; return s

    def edge(s):
        on = s.a[..., 3] > 0; ring = nd.binary_dilation(on) & ~on; w = np.stack([nd.maximum_filter(np.where(on, s.a[..., c], 0), 3) for c in range(3)], -1); s.a[ring, :3] = w[ring] * 0.22 + [8, 4, 10]; s.a[ring, 3] = 255; return s

    def save(s, name):
        p = OUT / 'textures' / f'{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(s.a, 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True)


def animated(name, frames, time=3, blend=True):
    p = OUT / 'textures' / f'{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(np.concatenate(frames), 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True)
    p.with_suffix('.png.mcmeta').write_text(json.dumps({'animation': {'frametime': time, 'interpolate': blend}}) + '\n')


def slab_of_stone(seed, n=32, colours=STONE, mid=0.42):
    r = np.random.default_rng(seed); g = np.zeros((n, n))
    for s, w in ((0.6, .35), (2, .5), (5, .5)): f = nd.gaussian_filter(r.random((n, n)), s, mode='wrap'); g += (f - f.mean()) / f.std() * w
    v = np.clip(mid + g * 0.09, 0, 0.999) * (len(colours) - 1); i = v.astype(int); k = (v - i)[..., None]; q = colours[i] * (1 - k) + colours[np.minimum(i + 1, len(colours) - 1)] * k
    return np.dstack([np.round(q / 6) * 6, np.full((n, n), 255.)])


def bevel(a, x0, y0, x1, y1, up=1.0):
    a[y0, x0:x1 + 1, :3] *= 1 + .35 * up; a[y0:y1 + 1, x0, :3] *= 1 + .22 * up; a[y1, x0:x1 + 1, :3] *= 1 - .38 * up; a[y0:y1 + 1, x1, :3] *= 1 - .28 * up


GLYPHS = ['.#.#.#', '######', '#.##.#', '.####.', '##..##', '#.#.#.', '.#..#.', '##.#.#']


def blocks():
    # the plinth of the seal and of the waystone: carved stone with gold
    side = slab_of_stone(1); bevel(side, 0, 0, 31, 31); side[3:5, 2:30, :3] = GOLD[3]; side[4, 2:30, :3] = GOLD[1]; side[27:29, 2:30, :3] = GOLD[2]; bevel(side, 2, 7, 29, 24, -1)
    for i in range(4):
        for x, c in enumerate(GLYPHS[i]):
            for y, d in enumerate(GLYPHS[(i * 3 + 1) % 8]):
                if c == '#' and d == '#': side[12 + y, 4 + i * 6 + x, :3] = RUNE[2]
    top = slab_of_stone(2); bevel(top, 0, 0, 31, 31); y, x = np.mgrid[0:32, 0:32] - 15.5; r = np.hypot(x, y); top[(r > 12) & (r < 13.4), :3] = GOLD[3]; top[(r > 6.6) & (r < 7.8), :3] = GOLD[2]; a = np.arctan2(y, x)
    top[(r > 8.4) & (r < 11.4) & (np.abs(np.sin(a * 6)) < 0.3), :3] = RUNE[2]; top[r < 5, :3] = RUNE[1]; top[r < 3.4, :3] = RUNE[3]
    for n, t in (('seal_side', side), ('seal_top', top)): p = Pic(); p.a = t; p.save('block/' + n)
    pillar = slab_of_stone(3); bevel(pillar, 0, 0, 31, 31)
    for y0 in (3, 12, 21):
        g = GLYPHS[y0 % 8]
        for x0, c in enumerate(g):
            for y1, d in enumerate(GLYPHS[(y0 + 3) % 8]):
                if c == '#' and d == '#': pillar[y0 + y1, 13 + x0, :3] = RUNE[3]
    p = Pic(); p.a = pillar; p.save('block/waystone')
    # the curtain of light: runes that rise in a golden mist
    frames = []; dice = np.random.default_rng(9); base = nd.gaussian_filter(dice.random((32, 32)), (3, 1.2), mode='wrap'); base = (base - base.min()) / np.ptp(base); marks = [(dice.integers(0, 26), dice.integers(0, 32), dice.integers(0, 8)) for _ in range(7)]
    for f in range(16):
        v = np.roll(base, -f * 2, 0); a = np.zeros((32, 32, 4)); a[..., :3] = GOLD[2] * (1 - v[..., None]) + GOLD[4] * v[..., None]; a[..., 3] = 70 + 70 * v
        for x0, y0, g in marks:
            for y1, d in enumerate(GLYPHS[g][:6]):
                for x1, c in enumerate(GLYPHS[(g + 3) % 8]):
                    if c == '#' and d == '#': a[(y0 + y1 - f * 2) % 32, x0 + x1] = [255, 250, 210, 225]
        frames.append(a)
    animated('block/seal_barrier', frames, 2)
    # traps
    for name, colours, seed in (('spike_trap', STONE, 11), ('fire_vent', ramp('08060a 141016 241e26 38303a 524854'), 12)):
        a = slab_of_stone(seed, colours=colours, mid=0.52); bevel(a, 0, 0, 31, 31, 0.8); bevel(a, 3, 3, 28, 28, -0.8)
        if name == 'spike_trap':
            for q in range(4):
                for w in range(4): cx, cy = 7 + q * 6, 7 + w * 6; a[cy - 1:cy + 1, cx - 1:cx + 1, :3] = [10, 8, 14]; a[cy + 1, cx - 1:cx + 1, :3] *= 1.25
            b = a.copy(); b[3:29, 3:29, :3] *= 0.8; b[[3, 28], 3:29, :3] = GOLD[2]; b[3:29, [3, 28], :3] = GOLD[2]
        else:
            for q in range(5): a[6 + q * 4:8 + q * 4, 6:26, :3] = [150, 40, 8]; a[6 + q * 4, 6:26, :3] = [70, 16, 6]
            b = a.copy()
            for q in range(5): b[6 + q * 4:8 + q * 4, 6:26, :3] = [255, 190, 60]
        for n, t in ((name, a), (name + '_on', b)): p = Pic(); p.a = t; p.save('block/' + n)
    s = Pic(16)
    for x0 in (1, 6, 11): s.poly([(x0 + 1.6, 1), (x0 + 3.6, 16), (x0 - 0.4, 16)], STEEL, base=0.55, light=0.9, swell=1.5)
    s.save('block/spikes')
    # the dark crystal
    c = slab_of_stone(21, colours=PURPLE, mid=0.45); y, x = np.mgrid[0:32, 0:32]
    for k in range(-32, 64, 9): m = np.abs(x + y * 0.6 - k) < 0.9; c[m, :3] = PURPLE[4]; m = np.abs(x + y * 0.6 - k - 2) < 1; c[m, :3] *= 0.75
    frames = [np.dstack([np.clip(c[..., :3] * (1 + 0.16 * np.sin(f / 8 * 2 * np.pi + (x + y) / 9)[..., None]), 0, 255), c[..., 3]]) for f in range(8)]; animated('block/dark_crystal', frames, 4)
    # drawn by the renderer: a circle of runes, a halo
    n = 128; y, x = np.mgrid[0:n, 0:n] - n / 2 + 0.5; r = np.hypot(x, y) / (n / 2); a = np.arctan2(y, x); g = np.zeros((n, n))
    for rr, w, v in ((0.95, .014, 1), (0.88, .008, .8), (0.62, .012, 1), (0.34, .01, .9)): g = np.maximum(g, np.clip(1.6 - np.abs(r - rr) / w, 0, 1) * v)
    im = Image.new('L', (n * 4, n * 4)); d = ImageDraw.Draw(im); C = n * 2
    for k in range(3): pts = [(C + np.cos(np.pi * 2 * i / 4 + k * np.pi / 6) * n * 2 * 0.61, C + np.sin(np.pi * 2 * i / 4 + k * np.pi / 6) * n * 2 * 0.61) for i in range(5)]; d.line(pts, fill=230, width=6)
    g = np.maximum(g, np.asarray(im.resize((n, n), Image.BOX)) / 255); t = np.floor((a + np.pi) / (2 * np.pi) * 24).astype(int); u = ((a + np.pi) / (2 * np.pi) * 24 % 1); v = (r - 0.66) / 0.18
    for i in range(24): G = GLYPHS[i * 5 % 8]; H = GLYPHS[(i * 3 + 2) % 8]; m = (t == i) & (v > 0) & (v < 1) & (u > 0.2) & (u < 0.8); g[m] = np.maximum(g[m], np.vectorize(lambda p, q: float(G[min(5, int(p * 6))] == '#' and H[min(5, int(q * 6))] == '#'))((u[m] - 0.2) / 0.6, v[m]))
    for name, al in (('sigil', g), ('halo', np.clip(1 - r, 0, 1) ** 2.2)): p = Pic(n); p.a = np.dstack([np.full((n, n, 3), 255.), al * 255]); p.save('effect/' + name)
    y, x = np.mgrid[0:16, 0:16]; v = 205 + 30 * (y < 5) + 20 * ((x + y) % 7 < 2); v[[0, 15], :] = 255; v[:, [0, 15]] = 255; p = Pic(16); p.a = np.dstack([v, v, v, np.full((16, 16), 255)]).astype(float); p.save('effect/facet')


def items():
    p = Pic(); p.poly([(9, 28), (5, 15), (13, 3), (18, 13), (16, 27)], RUNE, base=0.42, light=0.9).poly([(18, 28), (16, 17), (23, 9), (28, 19), (24, 28)], RUNE, base=0.5, light=0.9).line([(13, 4), (13, 26)], 0.9, RUNE[3:], base=0.8).line([(22, 11), (21, 27)], 0.9, RUNE[3:], base=0.8); p.edge(); p.save('item/dungeon_shard')
    p = Pic(); p.ring(10, 10, 7.6, 3, GOLD).oval(10, 10, 3, 3, RUNE, base=0.7).line([(14.6, 14.6), (28, 28)], 3.4, GOLD).poly([(22, 26), (25.5, 22.5), (29, 26), (25.5, 29.5)], GOLD).poly([(16.6, 21), (20, 17.6), (22.6, 20.2), (19.2, 23.6)], GOLD)
    for a in range(5): import math; p.poly([(10 + math.cos(a * 1.257 - 2.3) * 7, 10 + math.sin(a * 1.257 - 2.3) * 7 - 0.0), (10 + math.cos(a * 1.257 - 2.05) * 7, 10 + math.sin(a * 1.257 - 2.05) * 7), (10 + math.cos(a * 1.257 - 2.18) * 10, 10 + math.sin(a * 1.257 - 2.18) * 10)], GOLD, base=0.7)
    p.edge(); p.save('item/dungeon_key')
    p = Pic()
    for y in (22, 17, 12): p.lay(lambda d, y=y: d.ellipse([5 * K, (y - 4) * K, 27 * K, (y + 5) * K], outline=255, width=int(3.6 * K)), ROPE, light=0.9, swell=1.8)
    for i in range(12):
        for y in (22, 17, 12): p.a[min(31, y + 3 + (i % 2)), 7 + int(i * 1.6)][:3] *= 0.7
    p.line([(24, 11), (27, 5), (24, 3)], 2.2, STEEL).line([(24, 3), (20.5, 5), (21, 8)], 2, STEEL).edge(); p.save('item/escape_rope')
    for name, metal, gem in (('rare', STEEL, RUNE), ('epic', GOLD, PURPLE), ('legendary', GOLD, EMBER)):
        p = Pic(); p.poly([(4, 15), (28, 15), (27, 27), (5, 27)], WOOD, base=0.45); p.poly([(4, 14), (6, 7), (11, 4.6), (21, 4.6), (26, 7), (28, 14)], WOOD, base=0.55, light=0.8)
        for x in (6.4, 25.6): p.line([(x, 6.6), (x, 27)], 2.6, metal, light=0.8)
        p.line([(4, 14.6), (28, 14.6)], 2.2, metal).line([(5, 27), (27, 27)], 1.8, metal).oval(16, 15.4, 5, 5.2, metal).poly([(16, 11.4), (19, 15.4), (16, 19.4), (13, 15.4)], gem, base=0.65, light=1); p.edge(); p.save(f'item/{name}_casket')
    maps()


PAPER = ramp('4a3216 8a6434 c49c5c e4c688 f6e6b8 fffbe6')


def maps():
    """A rolled chart with the corner turned up, a cross on it and a seal that tells whose it was."""
    for n, (band, wax) in enumerate(((ROPE, ramp('3a0a08 7a1810 b8281c e4503c ff9080')), (STEEL, ramp('0a1a3a 143a80 2a64c8 5c9cf0 b8dcff')), (GOLD, ramp('1c0a36 40167a 7030c4 a868f4 dcb8ff'))), 1):
        p = Pic(); p.poly([(5, 9), (19, 3), (28, 20), (14, 28)], PAPER, base=0.62, light=0.5, rough=0.09, swell=7)
        p.line([(9, 12), (13, 10), (15, 14), (19, 13)], 1.1, WOOD, base=0.35).line([(12, 19), (16, 18), (18, 21)], 1.1, WOOD, base=0.35)
        p.line([(19, 14), (24, 19)], 1.9, ramp('5a0a06 9a1810 d83020 ff6a50')).line([(24, 14), (19.6, 19.4)], 1.9, ramp('5a0a06 9a1810 d83020 ff6a50'))
        p.poly([(2.6, 9.6), (5.4, 6.6), (18, 1.6), (20.6, 3.6), (18.4, 6.4), (6, 12)], PAPER, base=0.5, light=1, swell=2.4); p.poly([(11.6, 28.4), (13.4, 25.2), (26.4, 18.4), (29.4, 20), (27.4, 23.2), (14.6, 30.4)], PAPER, base=0.48, light=1, swell=2.4)
        p.line([(10, 5.2), (12.6, 10.2)], 2.2, band, light=0.8).oval(12.2, 8, 3.1, 3.1, wax, base=0.55, light=1); p.edge(); p.save(f'item/treasure_map_{n}')


if __name__ == '__main__':
    blocks(); items()
