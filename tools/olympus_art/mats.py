"""Materials: how the sides of the boxes of a creature are painted. Every one gives a value from 0 to 1 that a ramp of colours with
hue shift turns into paint, in few steps so that it stays pixel art. The patterns follow the position in the model, so they go on from box to box."""
import math
import numpy as np
from rig import noise, ramp, hexc

GOLD = ramp('3d2410 6e4216 a86a20 d89a34 f4c858 fbe89a fffbe0'); BRONZE = ramp('28140e 4e2a18 7e4a22 b0702e d89a48 f2c678 fff0c0'); PATINA = ramp('0c2a2c 1a4a46 2f7466 55a088 8cc8a8 c4ecd0')
IRON = ramp('121318 24272f 3c414c 5c6470 868f9a b6bec6 e8eef2'); DARKSTEEL = ramp('08080e 14141f 242636 3a3e54 5a607a 8a92ac c8d0e4'); SILVER = ramp('20242e 454e5e 76839a a8b6c8 d6e0ea ffffff')
MARBLE = ramp('6c6874 96909a bcb6b8 d8d2cc ece6dc faf6ec ffffff'); BONE = ramp('43352a 6e5a44 9a8464 c4ae88 e4d4b0 f8f0d8'); HORN = ramp('1c1410 3a2a20 624a36 927454 c0a47c e8d6b0')
TAN = ramp('4a2018 7a3a26 a85a3a cc7e56 e4a67c f4caa4 fee8cc'); PALE = ramp('5c3a40 8e5c58 bc8876 dcb098 f0d2ba fce8d6 fff8ee'); OLIVE = ramp('2c2416 4c3e22 70602e 94843e b8a85c d8cc8a')
RED = ramp('2c060c 560c14 8a161a b82a22 dc4c30 f08058'); PURPLE = ramp('1a0a30 34145a 5a2288 8238b2 ac62d4 d8a0f0'); WHITECLOTH = ramp('6e7288 9aa0b2 c2c8d2 dfe3e6 f2f2ee ffffff'); BLUE = ramp('06143c 0c2a6c 1648a0 2a72cc 54a4ea a0d8fa')
LEATHER = ramp('1c0e0a 38200f 5c361c 82502c a87044 cc9a6a'); LAVA = ramp('4a0a04 9a1c06 e04a0c ff8a1e ffcc4a fff6b8'); BLACK = ramp('060509 0e0c14 1a1824 2a2836 403e50 625f76')

KEY = ['######', '#....#', '#.##.#', '#..#.#', '####.#']


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)


def paint(f, t, colours, steps=11, a=None, glow=None, ao=True, rim=0.07):
    """light from above, darker borders, few steps"""
    t = t + {'u': 0.07, 'd': -0.16, 'n': 0.015, 's': -0.02, 'w': 0, 'e': 0}[f.side]
    if ao:
        t = t - rim * (f.edge == 0)
        if f.side not in 'ud': t = t + 0.05 * (f.j == 0) - 0.06 * (f.t < 0.12) + 0.05 * (f.t - 0.5)
    t = np.clip(t, 0, 0.999); q = (np.floor(t * steps) + 0.5) / steps * (len(colours) - 1); i = np.floor(q).astype(int); k = (q - i)[..., None]
    rgb = colours[i] * (1 - k) + colours[np.minimum(i + 1, len(colours) - 1)] * k
    return rgb, np.full(t.shape, 255.0) if a is None else a, glow


def around(f, much=0.1):
    """limbs look round"""
    return 0 if f.side in 'ud' or f.w < 3 else much * (0.55 - (2 * f.u - 1) ** 2)


def form(f):
    """muscles, by what the box says it is"""
    k = f.box['opt'].get('form'); t = np.zeros(f.u.shape); u = np.abs(2 * f.u - 1); v = f.v
    if k == 'chest' and f.side == 'n':
        line = 0.62 + 0.16 * u ** 2; t += 0.12 * np.exp(-((u - 0.45) / 0.35) ** 2) * (v < line) - 0.2 * (np.abs(v - line) < 0.7 / f.h) * (u < 0.92) - 0.16 * (u < 1.2 / f.w) - 0.07 * (v > line + 0.04) * (u > 0.5)
    elif k == 'chest' and f.side == 's': t += -0.17 * (u < 1.2 / f.w) + 0.12 * np.exp(-((u - 0.5) / 0.22) ** 2 - ((v - 0.35) / 0.25) ** 2) - 0.12 * (np.abs(v - 0.62 + 0.25 * u) < 0.8 / f.h)
    elif k == 'abs' and f.side == 'n':
        t += -0.17 * (u < 1.2 / f.w) - 0.13 * (np.abs(((v * 3 + 0.02) % 1) - 0.0) < 3.2 / f.h) * (u < 0.62) + 0.08 * (u < 0.55) - 0.1 * (np.abs(u - 0.66) < 1.1 / f.w)
    elif k == 'abs' and f.side == 's': t += -0.16 * (u < 1.2 / f.w) + 0.06 * (u < 0.5)
    elif k == 'arm' and f.side not in 'ud': t += 0.13 * np.exp(-((f.t - 0.62) / 0.24) ** 2) - 0.05 * (np.abs(f.t - 0.28) < 0.06)
    elif k == 'leg' and f.side not in 'ud': t += 0.1 * np.exp(-((f.t - 0.6) / 0.3) ** 2) - 0.09 * (np.abs(f.t - 0.06) < 0.07)
    return t


def skin(colours, base=0.56, rough=0.13, seed=1, veins=None, spots=None):
    def m(f):
        t = base + rough * (noise(f.p, 5, seed) - 0.5) + rough * 0.7 * (noise(f.p, 1.7, seed + 1) - 0.5) + around(f) + form(f); g = None
        if spots: t = t - spots[0] * smooth(spots[1], spots[1] + 0.12, noise(f.p, spots[2], seed + 7))
        if veins: g = cracks(f, *veins); t = t - 0.2 * (g[1] > 0)
        return paint(f, t, colours, glow=g)
    return m


def cracks(f, colours, scale=7, width=0.05, amount=0.5, seed=5):
    """glowing lines between cells, only in some places"""
    n1, n2 = noise(f.p, scale, seed), noise(f.p, scale * 0.6, seed + 3); line = np.minimum(np.abs(n1 - 0.5), np.abs(n2 - 0.5) + 0.02); on = (line < width) & (noise(f.p, scale * 2.2, seed + 9) > 1 - amount)
    q = np.clip(1 - line / width, 0, 0.99) * (len(colours) - 1); i = np.floor(q).astype(int)
    return colours[np.minimum(i + 1, len(colours) - 1)], np.where(on, 255.0, 0)


def fur(colours, base=0.5, length=5, seed=2, much=0.36, back=None, belly=0.0, stripes=None):
    """hairs that hang; back: (y from, y to, how much darker)"""
    def m(f):
        s = (1.05, length, 1.05) if f.side not in 'ud' else (1.05, 1.05, length); t = base + much * (noise(f.p, s, seed) - 0.5) + 0.16 * (noise(f.p, 4.5, seed + 1) - 0.5) + around(f, 0.07) + form(f) * 0.8
        if back: t = t - back[2] * smooth(back[0], back[1], f.y + 2 * noise(f.p, 3, seed + 4))
        if belly: t = t + belly * (f.side == 'd')
        if stripes: t = t - stripes[1] * (np.sin(f.z / stripes[0] * math.tau + 2.2 * noise(f.p, 6, seed + 5)) > 0.45)
        return paint(f, t, colours, 9)
    return m


def hair(colours, base=0.5, length=7, seed=3, curl=0.0):
    def m(f):
        q = f.p + np.stack([curl * np.sin(f.y * 1.3), 0 * f.y, curl * np.cos(f.y * 1.1)], -1); s = (0.95, length, 0.95) if f.side not in 'ud' else (0.95, 1, length)
        return paint(f, base + 0.55 * (noise(q, s, seed) - 0.5) + 0.1 * (f.t - 0.5), colours, 8)
    return m


def scales(colours, w=4, h=3, base=0.52, seed=4, much=0.3, veins=None, belly=None):
    """rows of rounded scales, each one with its own tone; belly: ramp for the front"""
    def m(f):
        a = f.i if f.side in 'nsud' else f.i; a = a + (np.round(f.lo[0]) if f.side in 'nsud' else np.round(f.lo[2])); b = np.round(f.y) if f.side not in 'ud' else np.round(f.z)
        row = np.floor(b / h); x = (a + (row % 2) * w / 2) % w; y = b - row * h; cell = np.stack([np.floor((a + (row % 2) * w / 2) / w), row, 0 * row], -1)
        d = np.hypot((x - w / 2 + 0.5) / (w / 2), (y - 0.2) / h); t = base + much * (0.55 - np.clip(y / h + 0.33, 0, 1) * 0 - d * 0.55) + 0.2 * (noise(cell, 0.51, seed) - 0.5) + around(f, 0.09) + 0.12 * (noise(f.p, 7, seed + 2) - 0.5)
        t = np.where(d > 1.02, t - 0.2, t); g = cracks(f, *veins) if veins else None
        if belly is not None and f.side == 'n':
            band = (np.round(f.y) % 3 == 0); return paint(f, 0.62 - 0.22 * band + around(f, 0.16) + 0.06 * (noise(f.p, 2, seed) - 0.5), belly, glow=g)
        return paint(f, t, colours, glow=g)
    return m


def metal(colours, base=0.5, patina=0.0, seed=6, rivets=False, engraved=None, veins=None, hammered=0.12, trim=None):
    """bands of light, scratches, patina in the corners; engraved: 'key' or 'lines'"""
    def m(f):
        t = base + 0.17 * np.sin((f.u * 0.9 + f.v * 0.7) * math.pi * 1.25 + 0.4) + hammered * (noise(f.p, 2.3, seed) - 0.5) + form(f) * 0.9 + (0 if f.side in 'ud' or f.w < 4 else 0.15 * np.exp(-((f.u - 0.34) / 0.13) ** 2)) - 0.1 * smooth(0.55, 1, f.v)
        t = t + 0.1 * (f.edge == 0) * (f.j == 0)
        if engraved == 'key' and f.h >= 7 and f.w >= 6 and f.side not in 'ud':
            j0 = f.h - 6; k = np.array([[c == '#' for c in r] for r in KEY]); on = (f.j >= j0) & (f.j < j0 + 5); t = t - 0.24 * (on & k[np.clip(f.j - j0, 0, 4), (f.i + int(f.lo[0])) % 6]) + 0.08 * on
        if engraved == 'lines' and f.side not in 'ud': t = t - 0.16 * ((f.j % 4) == 3)
        if rivets and f.w >= 5 and f.h >= 5: r = ((f.i == 1) | (f.i == f.w - 2)) & ((f.j == 1) | (f.j == f.h - 2)); t = t + 0.32 * r - 0.12 * (np.roll(r, 1, 0) & ~r)
        g = cracks(f, *veins) if veins else None; rgb, a, _ = paint(f, t, colours, 12, rim=0.1)
        if trim is not None and f.side not in 'ud': on = (f.j < 1) | (f.j == f.h - 1); rgb = np.where(on[..., None], paint(f, t + 0.12, trim)[0], rgb)
        if patina:
            p = noise(f.p, (4, 7, 4), seed + 3) * 0.7 + noise(f.p, 1.6, seed + 4) * 0.3 + 0.12 * (f.edge == 0) + 0.12 * f.v - 0.1 * (f.side == 'u'); on = p > 1 - patina
            rgb = np.where(on[..., None], paint(f, 0.35 + 0.6 * (p - 1 + patina) + 0.3 * (noise(f.p, 1.4, seed + 5) - 0.3), PATINA)[0], rgb)
        if g is not None: rgb = np.where(g[1][..., None] > 0, rgb * 0.4, rgb)
        return rgb, a, g
    return m


def cloth(colours, base=0.5, seed=8, trim=None, key=False, folds=0.22, ragged=0, glow_trim=False, wide=3.2, alpha=None):
    """folds that fall, a border with a meander at the bottom; ragged: how many pixels the lower end is torn"""
    tear = ragged
    def m(f):
        ragged = tear if f.size[1] > tear * 1.3 else 0      # what is too short to be torn stays whole
        along = f.x if f.side in 'ns' else f.z; t = base + folds * np.sin(along * math.tau / wide + 1.6 * noise(f.p, (6, 14, 6), seed) * math.tau * 0.4) * (0.45 + 0.55 * (1 - f.t)) + 0.1 * (noise(f.p, 3, seed + 1) - 0.5)
        if f.side in 'ud': t = np.full(f.u.shape, base)
        rgb, a, _ = paint(f, t, colours, 9); g = None; r = f.h - 1 - f.j - (ragged * noise(np.stack([along, 0 * along, 0 * along], -1), 1.7, seed + 2)).astype(int) if ragged else f.h - 1 - f.j
        if trim is not None and f.side not in 'ud' and f.h >= 6:
            tr = paint(f, 0.6 + 0.3 * (t - base), trim)[0]
            if key and f.h >= 9: k = np.array([[c == '#' for c in q] for q in KEY[::-1]]); on = (r == 0) | (r == 8 - 1 + 0) | ((r >= 1) & (r <= 5) & k[np.clip(r - 1, 0, 4), np.round(along).astype(int) % 6])
            else: on = (r == 0) | (r == 1)
            rgb = np.where(on[..., None], tr, rgb)
            if glow_trim: g = (tr, np.where(on, 255.0, 0))
        if alpha: a = np.full(a.shape, float(alpha))
        # of what is torn there is no lower side either, or a line would float under the holes
        if ragged and f.side != 'u': a = np.where(r < 0, 0, a) if f.side != 'd' else np.zeros(a.shape)
        return rgb, a, g
    same = (key, folds, 0, glow_trim, wide, alpha)
    # the same cloth where it goes on below: not torn, and without a border
    m.whole = cloth(colours, base, seed, trim, *same) if ragged else m
    m.plain = cloth(colours, base, seed, None, *same) if ragged or trim is not None else m
    return m


def stone(colours, base=0.5, seed=11, veins=None, bricks=None, moss=0.0, dark=0.24):
    def m(f):
        t = base + 0.3 * (noise(f.p, 5, seed) - 0.5) + 0.22 * (noise(f.p, 1.5, seed + 1) - 0.5) + form(f) * 0.7; line = np.abs(noise(f.p, 5.5, seed + 2) - 0.5); t = t - dark * (line < 0.02)
        if bricks:
            a = f.x if f.side in 'nsud' else f.z; b = f.y if f.side not in 'ud' else f.z; row = np.floor(b / bricks[1]); t = t - 0.25 * ((np.round(b) % bricks[1] < 1) | ((np.round(a + (row % 2) * bricks[0] / 2) % bricks[0]) < 1))
        g = cracks(f, *veins) if veins else None; rgb, a, _ = paint(f, t, colours, 9)
        if moss: p = noise(f.p, 4, seed + 5) + 0.25 * (f.side == 'u') - 0.2 * f.v; rgb = np.where((p > 1 - moss)[..., None], paint(f, 0.4 + 0.5 * (noise(f.p, 1.2, seed + 6) - 0.4), ramp('10240e 1e4216 366420 588a30 86b44c'))[0], rgb)
        if g is not None: rgb = np.where(g[1][..., None] > 0, rgb * 0.35, rgb)
        return rgb, a, g
    return m


def horn(colours=HORN, rings=2.6, seed=12, base=0.5, axis=1):
    def m(f): return paint(f, base + 0.13 * np.sign(np.sin(f.p[..., axis] * math.tau / rings)) + 0.18 * (noise(f.p, 1.8, seed) - 0.5) + around(f, 0.12), colours, 9)
    return m


def chitin(colours, seed=13, base=0.42, mark=None):
    """shell: dark with a strong shine; mark: (ramp, scale, threshold)"""
    def m(f):
        t = base + 0.4 * np.exp(-((f.u - 0.36) / 0.12) ** 2 - ((f.v - 0.3) / 0.24) ** 2) + 0.2 * (noise(f.p, 3, seed) - 0.5) + around(f, 0.12); rgb, a, _ = paint(f, t, colours, 9)
        if mark: rgb = np.where((noise(f.p, mark[1], seed + 3) > mark[2])[..., None], paint(f, t + 0.1, mark[0])[0], rgb)
        return rgb, a, None
    return m


def light(colours, base=0.65, seed=15, scale=3, much=0.5, alpha=255):
    """something that shines by itself: embers, lightning, souls"""
    def m(f):
        t = np.clip(base + much * (noise(f.p, scale, seed) - 0.5) + 0.12 * (0.5 - np.abs(f.u - 0.5)), 0, 0.99); rgb = paint(f, t, colours, 7, ao=False)[0]; a = np.full(t.shape, float(alpha)); return rgb, a, (rgb, a)
    return m


def flame(colours=LAVA, seed=16, up=True, tail=0.0):
    """a flat tongue of fire: transparent where it ends"""
    def m(f):
        v = f.t if up else 1 - f.t; n = noise(f.p, (1.6, 3.2, 1.6), seed); lim = 1.02 - (2 * f.u - 1) ** 2 * 0.75 - 0.55 * n; on = v < lim
        t = np.clip(1.05 - v * 0.95 + 0.35 * (n - 0.5), 0, 0.99); rgb = paint(f, t, colours, 6, ao=False)[0]; a = np.where(on, 255.0, 0); return rgb, a, (rgb, a)
    return m


def feathers(colours, rows=4, base=0.55, seed=17, tip=None, cut=True, across=3):
    """layers of feathers that point down; the last row has a jagged end"""
    def m(f):
        a = (f.x if f.side in 'nsud' else f.z); col = np.floor(a / across); off = (col % 2) * rows / 2; b = f.j + off; y = b % rows; x = a - col * across; t = base + 0.16 * (1 - y / rows) - 0.2 * (y < 1) + 0.16 * (noise(np.stack([col, np.floor(b / rows), 0 * col], -1), 0.51, seed) - 0.5) - 0.1 * (x < 1)
        rgb, al, _ = paint(f, t, colours, 9, ao=False)
        if tip is not None: rgb = np.where((f.v > 0.62)[..., None], paint(f, t, tip, 9, ao=False)[0], rgb)
        if cut and f.side in 'nswe' and (f.size[0] == 0 or f.size[2] == 0): al = np.where(f.h - 1 - f.j < off * 0.8 + 1.2 * (x < 1) * 1, 0, al)
        return rgb, al, None
    return m


def web(alpha=235):
    def m(f):
        on = (np.abs(((f.i * 0.7 + f.j) % 6) - 3) < 0.6) | (np.abs(((f.i * 1.3 - f.j) % 7) - 3) < 0.6) | ((f.i + 2 * f.j) % 9 < 1); rgb = np.full(f.u.shape + (3,), 0.0) + [226, 230, 240]; return rgb, np.where(on, float(alpha), 0), None
    return m


def wood(colours=LEATHER, seed=19, base=0.5):
    def m(f): return paint(f, base + 0.4 * (noise(f.p, (1.2, 9, 1.2), seed) - 0.5) + around(f, 0.1), colours, 8)
    return m


def plain(colour, glow=False):
    def m(f): rgb = np.zeros(f.u.shape + (3,)) + hexc(colour); a = np.full(f.u.shape, 255.0); return rgb, a, (rgb, a) if glow else None
    return m


def mix(a, b, where):
    """b where the function says so"""
    def m(f):
        x, y, w = a(f), b(f), where(f); rgb = np.where(w[..., None], y[0], x[0]); al = np.where(w, y[1], x[1]); ga, gb = x[2] or (x[0], 0 * x[1]), y[2] or (y[0], 0 * y[1])
        g = (np.where(w[..., None], gb[0], ga[0]), np.where(w, gb[1], ga[1])); return rgb, al, g if g[1].any() else None
    return m
