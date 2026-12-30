"""What the clothes and the shields of the arsenal share: the colours of the eight elements and a body to try things on. The boxes and the
materials are those of tools/olympus_art. Coordinates: pixels, x to the left of the figure, y up from the floor, z to its back."""
import sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]; sys.path[:0] = [str(ROOT / 'tools/olympus_art'), str(ROOT / 'tools')]
import numpy as np
import rig
from rig import *    # noqa: F401,F403
from mats import *   # noqa: F401,F403
from rig import _hash
ID = 'dragon_arsenal'; ASSETS = ROOT / f'arsenal/src/main/resources/assets/{ID}'; DATA = ROOT / 'arsenal/src/main/resources/data'; rig.OUT = ASSETS
ELEMENTS = 'fire ice lightning water plant earth wind arcane'.split()
SD = (('right', -1), ('left', 1))

# hide: the skin of the dragon, steel: its dragonsteel, glow: what shines, cloth and lining: as the robes of the grimoires, skin: the leather that goes with it
HUES = {
    'fire': dict(hide='1c0606 3a0c0a 641610 92261a bc4428 e07848', steel='1c0c10 3a1a1e 5e3034 8a5558 bc9094 ecd2d0 fff4f0', glow='7a1404 d8400c ff8a28 ffd070 fff6d0', cloth='24080a 480e10 741816 9c281e c4442c e87850', lining='140c0e 281a1c 40282a 5c3a3a 7e5450 a47a70', skin='140c0c 261816 3e2820 5a3c2e 7c5844 a48068'),
    'ice': dict(hide='10243c 1e426a 34689a 5a96c4 94c4e4 d4f0ff', steel='1a2b36 2e4a5a 4a6e86 7298b4 a8cce4 e0f4ff ffffff', glow='1c6cb8 4cacec 9adcff dcf6ff ffffff', cloth='16305a 28548a 467eb4 74a8d4 a8d0ec dcf2ff', lining='5c7490 86a0b8 aec6d8 d0e2ee e8f4fa ffffff', skin='1c2430 303c4c 4a5a6c 6a7c90 92a4b6 c0ced8'),
    'lightning': dict(hide='120a28 24124a 3e2076 6036a4 8a5ccc bc98ee', steel='140e24 281e40 443464 6a5490 9a84be ccbfe4 f8f4ff', glow='5420b8 9050f4 c698ff ecd8ff ffffff', cloth='160a2c 2a164e 422474 5e3a9c 8258c4 ae8ae8', lining='0e0c16 1c1a2a 302c46 484264 686088 968eb4', skin='121018 221e2c 383244 524a62 746a86 a298b4'),
    'water': dict(hide='04202c 083e50 0e6478 1e909a 56bcb8 aaeae0', steel='0a1c2c 123248 1c5064 34808e 6cb6bc bce4e2 ecfffc', glow='0a5cb0 1c9ce0 5cd8f4 b8f8ff ffffff', cloth='04202c 083c4c 0e6070 1c8c96 50bcb8 a8ece0', lining='0a1838 142c5c 24488a 3c70b8 74a8e0 c0e0fc', skin='0c1a22 18303a 284a54 3e6870 60908f 90bcb4'),
    'plant': dict(hide='0e200c 1c3c16 305e22 4e8634 7eb052 bcdc8c', steel='10180e 20321c 345030 547a48 86aa72 c4deae f0fadc', glow='3c8c14 7cd030 bcf468 ecffb8 ffffff', cloth='0e2410 1c401a 2e6428 4a8c3a 78b854 b4e08c', lining='2c1c10 4a3220 6c4e32 906c48 b4946a d8bf98', skin='1c140c 322416 4c3822 6c5232 8e7048 b89868'),
    'earth': dict(hide='20140c 402818 664428 906640 bc9262 e4c496', steel='16120f 2c2520 4a4036 74665a a69480 d8c8ae f6ecd8', glow='9c5408 e09018 ffc84c ffec9c fffce0', cloth='24140c 48291a 744528 a0683c cc9458 f0c890', lining='1c1a20 34303a 524c5a 746c7e a098aa d4ccdc', skin='1a120c 302218 4c3828 6e5440 947862 c0a48c'),
    'wind': dict(hide='34444e 566a76 82989e b0c4c4 d8e6e2 ffffff', steel='1c2836 34485a 566e82 829cae b4c8d4 e0ecf0 ffffff', glow='1c9088 48c8bc 98f0e0 d8fff4 ffffff', cloth='46565e 70848a a0b4b6 cadad8 e8f2ee ffffff', lining='16363e 24565e 3c7c84 64a4a8 98ccc8 d0f0e8', skin='262c30 3e484c 5c686c 7e8c8e a4b2b0 ced8d4'),
    'arcane': dict(hide='0e0820 201240 382268 583c94 8866c0 c4a4ec', steel='0c0a18 1c1832 342c54 584c80 8c80b4 c6bce4 f2ecff', glow='8c1ca8 d84cd8 ff94f0 ffd4fc ffffff', cloth='1a0c34 321858 4e2a80 704aa8 9c78cc ccb0ec', lining='3a0c34 641a58 922c7c bc509c e088c0 ffc8e8', skin='100c18 1e182c 322a44 4c4262 6e6286 9c90b2'),
}
HUES = {e: {k: ramp(v) for k, v in q.items()} for e, q in HUES.items()}
# the seven signs of the wheel and the one that stands in the middle, nine by nine
SIGNS = {
    'fire': '....#....|...##....|...###...|..####.#.|.#####.##|.########|.##.#####|..#...##.|...#.##..', 'ice': '....#....|.#..#..#.|..#.#.#..|...###...|#########|...###...|..#.#.#..|.#..#..#.|....#....',
    'lightning': '.....###.|....###..|...###...|..######.|.....##..|....##...|...##....|..##.....|.##......', 'water': '....#....|....#....|...###...|..#####..|.#######.|.##.####.|.##..###.|..#####..|...###...',
    'plant': '......###|...######|..###.##.|.###.###.|.##.####.|.#.####..|..####...|.#.......|#........', 'earth': '....#....|...###...|..##.##..|.##...##.|##..#..##|.##...##.|..##.##..|...###...|....#....',
    'wind': '..####...|.#....#..|.#..#.#..|..##..#.#|......##.|########.|.........|.#####...|......#..', 'arcane': '....#....|...#.#...|..#...#..|.#.###.#.|#..###..#|.#.###.#.|..#...#..|...#.#...|....#....'}
SIGNS = {k: v.split('|') for k, v in SIGNS.items()}


def mail(colours, seed=51, base=0.42):
    """rings, one row against the next"""
    def m(f):
        a = f.i + (f.j % 2); t = base + 0.09 * (a % 2 == 0) - 0.05 * (f.j % 2) + 0.16 * (noise(f.p, 3, seed) - 0.5) + around(f, 0.16) + form(f) * 0.5; return paint(f, t, colours, 9)
    return m


def hide(colours, base=0.5, seed=23, seam=None):
    """leather: soft light, small creases, and a seam if it has one"""
    def m(f):
        t = base + 0.2 * (noise(f.p, 4, seed) - 0.5) + 0.12 * (noise(f.p, 1.4, seed + 1) - 0.5) + around(f, 0.14) + form(f) * 0.6
        if seam and f.side not in 'ud': t = t - 0.13 * ((f.j == f.h - 1 - seam)) + 0.1 * ((f.j == f.h - 2 - seam) & (f.i % 2 == 0))
        return paint(f, t, colours, 10)
    return m


def edged(base, trim, rows=1, top=False, glow=False):
    """a border along the lower side, and along the upper one"""
    def m(f):
        rgb, a, g = base(f)
        if f.side in 'ud': return rgb, a, g
        on = (f.j >= f.h - rows) | (top & (f.j < rows)); tr = paint(f, np.full(f.u.shape, 0.62) + 0.1 * (f.i % 3 == 0), trim, 8)[0]; rgb = np.where(on[..., None], tr, rgb)
        if glow: g = (tr, np.where(on, 255.0, 0 if g is None else g[1]))
        return rgb, a, g
    return m


SCALE = np.array([[-0.02, 0.17, 0.24, 0.06], [-0.05, 0.12, 0.16, 0.0], [-0.24, -0.02, 0.0, -0.26]])


def drake(colours, base=0.5, seed=4, belly=None):
    """rows of scales of three by four, each with its light, its shadow and a tone of its own"""
    def m(f):
        a = np.round(f.x - 0.5 if f.side in 'nsud' else f.z - 0.5).astype(int); b = -np.round(f.y - 0.5 if f.side not in 'ud' else f.z - 0.5).astype(int); row = b // 3; a = a + (row % 2) * 2
        t = base + SCALE[b % 3, a % 4] + 0.16 * (noise(np.stack([a // 4, row, 0 * row], -1).astype(float), 0.51, seed) - 0.5) + around(f, 0.1)
        if belly is not None and f.side == 'n': return paint(f, 0.6 - 0.2 * (b % 3 == 2) + around(f, 0.16) + 0.05 * (noise(f.p, 2, seed) - 0.5), belly)
        return paint(f, t, colours)
    return m


def bellied(colours):
    """the lighter colour of the scales on the belly of the same dragon"""
    return np.clip(colours * 0.62 + np.array([232, 214, 182]) * 0.34, 0, 255)


def runes(colours, back, seed=5):
    """a column of small signs that shine, one below the other, the same on both sides"""
    def m(f):
        rgb, a, _ = back(f); mid = np.abs(f.i - (f.w - 1) / 2); on = (f.side == 'n') & (mid < 2.6) & (f.j % 5 < 3) & (f.j > 2) & (f.j < f.h - 4) & (_hash(np.floor(mid).astype(int), f.j, 0 * f.i, seed) > 0.42); c = paint(f, np.full(f.u.shape, 0.62), colours, 7, ao=False)[0]
        return np.where(on[..., None], c, rgb), a, (c, np.where(on, 255.0, 0))
    return m


class Fine(Rig):
    """the same boxes with a picture of twice the size: every pixel of the model has four of paint"""
    K = 2

    def _regions(self, b): return {k: tuple(v * self.K for v in q) for k, q in Rig._regions(self, b).items()}

    @classmethod
    def _points(cls, side, lo, size, w, h):
        j, i = (np.mgrid[0:h, 0:w] + 0.5) / cls.K; x0, y0, z0 = lo; W, H, D = size; one = np.ones_like(i)
        return np.stack({'n': (x0 + i, y0 + H - j, z0 * one), 's': (x0 + W - i, y0 + H - j, (z0 + D) * one), 'w': (x0 * one, y0 + H - j, z0 + D - i),
                         'e': ((x0 + W) * one, y0 + H - j, z0 + i), 'u': (x0 + i, (y0 + H) * one, z0 + D - j), 'd': (x0 + i, y0 * one, z0 + D - j)}[side], -1)

    def decal(self, box, side, x, y, rows, pal):
        rows = rows if isinstance(rows, list) else rows.split('/'); k = self.K; Rig.decal(self, box, side, x * k, y * k, [''.join(c * k for c in q) for q in rows for _ in range(k)], pal)

    def paint(self):
        self.pack(); W, H = self.tex; pack = self.pack; self.tex = (W * self.K, H * self.K); self.pack = lambda: None
        try: return Rig.paint(self)
        finally: self.tex = (W, H); del self.pack


# ---- finer materials, for pictures of twice the size

def lift(rgb, t): return np.clip(rgb * t[..., None], 0, 255)


def tooled(colours, base=0.5, seed=23, stitch=None, edge=0.12, grain=0.16):
    """leather that somebody has worked on: a bright edge, a groove inside of it, and stitches of another colour"""
    def m(f):
        t = base + grain * (noise(f.p, 2.6, seed) - 0.5) + 0.1 * (noise(f.p, 0.8, seed + 1) - 0.5) + around(f, 0.12) + form(f) * 0.5 - 0.1 * (f.v - 0.5) * (f.side not in 'ud')
        big = f.w >= 7 and f.h >= 5 and f.side not in 'ud'
        if big: t = t + edge * (f.edge == 0) - 0.12 * (f.edge == 1)
        rgb, a, g = paint(f, t, colours, 14, rim=0.0 if big else 0.06)
        if stitch is not None and big and f.w >= 9 and f.h >= 7: on = (f.edge == 2) & ((f.i + f.j) % 3 != 0); rgb = np.where(on[..., None], paint(f, t + 0.12, stitch, 8)[0], rgb)
        return rgb, a, g
    return m


def drape(colours, base=0.5, seed=8, wide=2.6, folds=0.2, trim=None, band='line', top=False, ragged=0):
    """cloth with narrow folds; its hem can have a border: a line, points or diamonds"""
    def m(f):
        along = f.x if f.side in 'ns' else f.z; t = base + folds * np.sin(along * math.tau / wide + 1.4 * noise(f.p, (5, 11, 5), seed) * math.tau * 0.5) * (0.5 + 0.5 * (1 - f.t)) + 0.1 * (noise(f.p, 2, seed + 1) - 0.5) + 0.04 * ((f.i + f.j) % 2 == 0) - 0.08 * (f.t < 0.1)
        if f.side in 'ud': t = np.full(f.u.shape, base + (0.06 if f.side == 'u' else -0.14)) + 0.08 * (noise(f.p, 1.6, seed) - 0.5)
        rgb, a, _ = paint(f, t, colours, 12, rim=0.03); r = f.h - 1 - f.j
        if ragged and f.side not in 'ud': cut = (ragged * noise(np.stack([along, 0 * along, 0 * along], -1), 1.1, seed + 2)).astype(int); a = np.where(r < cut, 0, a); r = r - cut
        elif ragged and f.side == 'd': a = a * 0
        if trim is not None and f.side not in 'ud' and f.h >= 6:
            q = np.round(along * Fine.K - 0.5).astype(int); on = (r == 0) | (r == 1)
            if band == 'points' and f.h >= 9: on = on | ((r >= 2) & (r <= 4) & (np.abs((q % 6) - 2.5) < 4.6 - r))
            if band == 'diamonds' and f.h >= 11: on = (r == 0) | (r == 6) | ((np.abs((q % 6) - 2.5) + np.abs(r - 3)) < 1.8)
            if top: on = on | (f.j < 2)
            rgb = np.where(on[..., None], paint(f, 0.6 + 0.4 * (t - base), trim, 9, ao=False)[0], rgb)
        return rgb, a, None
    return m


def wrought(colours, base=0.54, seed=6, line=None, glow=None, center=False):
    """a thin plate: light that falls across it, a bright edge, and a line engraved inside of the edge (in gold, or shining)"""
    def m(f):
        t = base + 0.16 * np.sin((f.u * 0.8 + f.v * 0.9) * math.pi * 1.2 + 0.5) + 0.07 * (noise(f.p, 1.8, seed) - 0.5) + form(f) * 0.7; big = f.w >= 6 and f.h >= 5
        t = t + (0.11 * (f.edge == 0) * ((f.j == 0) | (f.i == 0)) - 0.15 * (f.edge == 0) * ((f.j == f.h - 1) | (f.i == f.w - 1))); rgb, a, _ = paint(f, t, colours, 14, rim=0); g = None
        if big and f.side not in 'ud':
            on = f.edge == 2; rgb = np.where(on[..., None], paint(f, t - 0.02, line, 8, ao=False)[0] if line is not None else rgb * 0.78, rgb)
            if center and f.w >= 8 and f.side in 'ns': mid = (np.abs(f.i - (f.w - 1) / 2) < 1) & (f.edge > 2); rgb = np.where(mid[..., None], rgb * 1.16, rgb)
        if glow is not None and big and f.side == 'n':
            # one thin line down the middle
            on = (f.i == f.w // 2) & (f.edge > 2); c = paint(f, np.full(f.u.shape, 0.6), glow, 6, ao=False)[0]; rgb = np.where(on[..., None], c, rgb); g = (c, np.where(on, 255.0, 0))
        return np.clip(rgb, 0, 255), a, g
    return m


def links(colours, base=0.46, seed=51):
    """fine mail: rows of small rings, bright above and dark below"""
    def m(f):
        i = (f.i + (f.j // 2) % 2 * 1) % 3; j = f.j % 2; t = base + np.where(j == 0, np.where(i == 0, -0.1, 0.1), np.where(i == 0, -0.02, -0.1)) + 0.14 * (noise(f.p, 3, seed) - 0.5) + around(f, 0.18) + form(f) * 0.5
        return paint(f, t, colours, 12, rim=0.03)
    return m


PLATE = np.array([[-0.10, 0.10, 0.20, 0.20, 0.10, -0.10], [-0.02, 0.14, 0.24, 0.18, 0.06, -0.08], [0.0, 0.10, 0.14, 0.10, 0.0, -0.10], [-0.10, 0.02, 0.05, 0.02, -0.06, -0.20], [-0.28, -0.12, -0.04, -0.06, -0.16, -0.30]])


def wyrm(colours, base=0.5, seed=4, belly=None, tip=None):
    """scales of a dragon, each with a rounded light and a dark edge; every one has a tone of its own; belly: broad plates across"""
    def m(f):
        k = Fine.K; a = np.floor((f.x if f.side in 'nsud' else f.z) * k).astype(int); b = -np.ceil((f.y if f.side not in 'ud' else f.z) * k).astype(int)
        if belly is not None and f.side == 'n':
            q = b % 5; t = 0.56 + np.array([0.12, 0.08, 0.02, -0.08, -0.26])[q] + around(f, 0.2) + 0.06 * (noise(f.p, 1.6, seed) - 0.5); return paint(f, t, belly, 12, rim=0.04)
        row = b // 4; a = a + (row % 2) * 3; t = base + PLATE[b % 4 + (b % 4 == 3), a % 6] + 0.12 * (noise(np.stack([a // 6, row, 0 * row], -1).astype(float), 0.51, seed) - 0.5) + around(f, 0.12)
        rgb, al, g = paint(f, t, colours, 13, rim=0.03)
        if tip is not None: on = (b % 4 == 0) & (np.abs(a % 6 - 2.5) < 1); rgb = np.where(on[..., None], paint(f, t, tip, 9)[0], rgb)
        return rgb, al, g
    return m


def membrane(colours, ribs, base=0.46, seed=31, gaps=3, ragged=5):
    """the skin of a wing: thin, with veins, lighter below, and it ends in arcs between its bones"""
    def m(f):
        if f.side not in 'ns': rgb, a, g = paint(f, np.full(f.u.shape, base), colours); return rgb, a * (0 if f.side == 'd' else 1), g
        cell = f.u * gaps; q = cell - np.floor(cell); arc = np.sin(q * math.pi); r = f.h - 1 - f.j; cut = (arc * ragged * 1.5).astype(int); vein = np.abs(noise(f.p, (2.2, 5, 2), seed) - 0.5) < 0.035
        t = base + 0.16 * (1 - f.t) + 0.16 * (arc - 0.5) + 0.08 * (noise(f.p, 2.4, seed + 1) - 0.5) - 0.12 * vein; rgb, a, _ = paint(f, t, colours, 12, rim=0)
        rib = (np.abs(q - 0.5) > 0.5 - 1.1 / (f.w / gaps)); rgb = np.where(rib[..., None], paint(f, 0.5 + 0.2 * (f.u - 0.3), ribs, 8, ao=False)[0], rgb); return rgb, np.where((r < cut) & ~rib, 0, a), None
    return m


def body(name):
    r = Fine(name)
    for n, p in dict(head=(0, 24, 0), body=(0, 24, 0), right_arm=(-5, 22, 0), left_arm=(5, 22, 0), right_leg=(-1.9, 12, 0), left_leg=(1.9, 12, 0)).items(): r.bone(n, None, p)
    return r


def part(r, piece, bone):
    """the bone of one piece of the clothes: h head, c chest, l legs, b boots"""
    n = f'{piece}_{bone}'
    if n not in r.bones: r.bone(n, bone, r.bones[bone]['p'])
    return n


def try_on(r, face='d8a888', hair_='4a2c1c', shirt='8c8478', legs='5c5650', slim=False):
    """somebody to wear it, only for the pictures"""
    w = 3 if slim else 4
    r.box('head', skin(ramp(f'7a4c3a a87058 {face} f0c8a8')), (-4, 24, -4), (8, 8, 8)); b = r.boxes[-1]; r.box('head', plain(hair_), (-4, 29.6, -4), (8, 2.4, 8), 0.06); r.box('head', plain(hair_), (-4, 25, 0), (8, 5, 4), 0.06)
    r.decal(b, 'n', 1, 4, ['w#..#w'], {'w': 'f4f4f4', '#': '30445c'}); r.box('body', plain(shirt), (-4, 12, -2), (8, 12, 4))
    for n, sd in SD:
        x0 = -4 - w if sd < 0 else 4; r.box(f'{n}_arm', skin(ramp(f'7a4c3a a87058 {face} f0c8a8')), (x0, 12, -2), (w, 12, 4)); r.box(f'{n}_leg', plain(legs), (-3.9 if sd < 0 else -0.1, 0, -2), (4, 12, 4))
