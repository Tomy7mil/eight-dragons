"""The sculpting tools of tools/olympus_art with finer paint: the boxes keep the measures of the game's own models, and every unit of them gets several pixels."""
import sys, math
from pathlib import Path
import numpy as np
from PIL import Image
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'olympus_art'))
import rig as _rig
from rig import Rig, Face, noise, ramp, hexc
from mats import smooth

LEGENDS = Path(__file__).resolve().parents[2] / 'legends/src/main/resources/assets/dragon_legends'


class Fine(Rig):
    """paint: pixels for each unit of the model"""
    def __init__(self, name, fine=2, scale=1.0):
        super().__init__(name, scale); self.fine = fine

    def _regions(self, b):
        k = getattr(self, '_k', 1); return {s: tuple(int(q * k) for q in r) for s, r in super()._regions(b).items()}

    def paint(self):
        self.pack(); k = self.fine; W, H = self.tex; img, glow = np.zeros((H * k, W * k, 4)), np.zeros((H * k, W * k, 4)); self._k = k
        for b in self.boxes:
            for side, (u, v, w, h) in self._regions(b).items():
                if w == 0 or h == 0: continue
                f = Face(side, w, h, self._sub(side, b['lo'], b['size'], w, h, k), b['lo'], b['size'], b); f.k = k
                rgb, a, g = b['mat'](f); img[v:v + h, u:u + w] = np.dstack([rgb, a])
                if g is not None: glow[v:v + h, u:u + w] = np.dstack([g[0], g[1]])
        for i, side, x, y, rows, pal in self.decals:
            b = self.boxes[i]; u, v, w, h = self._regions(b)[side]
            if x < 0: x += w + 1 - len(rows[0])
            for j, line in enumerate(rows):
                for q, ch in enumerate(line):
                    if ch in ' .' or not (0 <= x + q < w and 0 <= y + j < h): continue
                    c = pal[ch]; at = (v + y + j, u + x + q)
                    if c == '-': img[at] = 0; glow[at] = 0; continue
                    img[at] = (*hexc(c), 255); glow[at] = (*hexc(c), 255) if c.endswith('*') else 0
        self.img, self.glow = img, glow; return img, glow

    def part(self, tag):
        """takes what shines on the boxes with a tag out of the common light: it gets a picture of its own, that beats or flares on its own"""
        out = np.zeros(self.glow.shape)
        for b in self.boxes:
            if b['tag'] == tag:
                for u, v, w, h in self._regions(b).values(): out[v:v + h, u:u + w] = self.glow[v:v + h, u:u + w]; self.glow[v:v + h, u:u + w] = 0
        return out

    @staticmethod
    def _sub(side, lo, size, w, h, k):
        j, i = (np.mgrid[0:h, 0:w] + 0.5) / k; x0, y0, z0 = lo; W, H, D = size; one = np.ones_like(i)
        return np.stack({'n': (x0 + i, y0 + H - j, z0 * one), 's': (x0 + W - i, y0 + H - j, (z0 + D) * one), 'w': (x0 * one, y0 + H - j, z0 + D - i), 'e': ((x0 + W) * one, y0 + H - j, z0 + i),
                         'u': (x0 + i, (y0 + H) * one, z0 + D - j), 'd': (x0 + i, y0 * one, z0 + D - j)}[side], -1)

    def save(self, out=LEGENDS, tags=()):
        _rig.OUT, before = out, _rig.OUT
        self._k = 1; self.settle(); self.pack(); uv = {b['id']: b['uv'] for b in self.boxes}
        try: super().save()
        finally: _rig.OUT = before
        for tag in tags:
            q = self.part(tag); Image.fromarray(np.clip(q, 0, 255).astype(np.uint8), 'RGBA').save(out / f'textures/entity/{self.name}_{tag}.png', optimize=True)
        if tags: Image.fromarray(np.clip(self.glow, 0, 255).astype(np.uint8), 'RGBA').save(out / f'textures/entity/{self.name}_glow.png', optimize=True)
        # the numbers in the file are those of the model, not of the paint
        assert all(uv[b['id']] == b['uv'] for b in self.boxes)

    def horn(self, bone, mat, at, turns, lengths, widths, name=None):
        """a horn of several pieces, each one on the end of the last; turns: first the turn at its root and then those between the pieces. It grows towards the back"""
        parent, p = bone, np.array(at, float); out = []
        for i, (r, L, w) in enumerate(zip(turns, lengths, widths)):
            n = self.bone(f'{name or bone + "_horn"}{i}', parent, tuple(p), r); self.box(n, mat, (p[0] - w / 2, p[1] - w / 2, p[2] - 0.6), (w, w, L + 0.6)); out.append(n); parent = n; p = p + (0, 0, L)
        return out


# ---- paint for big creatures

def tone(f, t, colours, steps=14, ao=0.1, a=None, glow=None):
    """light from above, dark where a box ends, soft steps"""
    t = t + {'u': 0.09, 'd': -0.17, 'n': 0.02, 's': -0.03, 'w': 0, 'e': 0}[f.side]
    e = f.edge / f.k; t = t - ao * np.clip(1.1 - e, 0, 1)
    if f.side not in 'ud': t = t + 0.08 * (f.t - 0.45)
    t = np.clip(t, 0, 0.999); q = (np.floor(t * steps) + 0.5) / steps * (len(colours) - 1); i = np.floor(q).astype(int); m = (q - i)[..., None]
    return colours[i] * (1 - m) + colours[np.minimum(i + 1, len(colours) - 1)] * m, np.full(t.shape, 255.0) if a is None else a, glow


def plane(f):
    """two coordinates over a side that go on from box to box: along and down"""
    if f.side in 'ns': return f.x, -f.y
    if f.side in 'we': return f.z, -f.y
    return f.x, f.z


def cells(f, w, h, seed):
    a, b = plane(f); row = np.floor(b / h); a = a + (row % 2) * w / 2; col = np.floor(a / w); x, y = a / w - col - 0.5, b / h - row
    c = np.stack([col, row, 0 * row], -1); return x, y, noise(c, 0.51, seed), noise(c, 0.51, seed + 1)


def seams(f, colours, scale=9, width=0.03, amount=0.45, seed=5):
    """light that shines through cracks"""
    n1, n2 = noise(f.p, scale, seed), noise(f.p, scale * 0.55, seed + 3); line = np.minimum(np.abs(n1 - 0.5), np.abs(n2 - 0.5) + 0.012); where = noise(f.p, scale * 1.9, seed + 9); w = width * smooth(1 - amount, 1.15 - amount, where)
    on = line < w; q = np.clip(1 - line / np.maximum(w, 1e-6), 0, 0.99) * (len(colours) - 1); i = np.floor(q).astype(int); return colours[np.minimum(i + 1, len(colours) - 1)], np.where(on, 255.0, 0), line, w


def hide(colours, w=5, h=4, base=0.42, seed=4, veins=None, belly=None, much=0.34, rough=0.12, shine=0.0):
    """big overlapping scales; belly: ramp for broad plates below and in front"""
    def m(f):
        if belly is not None and (f.side == 'd' or f.side == 'n' and f.box['opt'].get('front')):
            b = f.z if f.side == 'd' else -f.y; s = (b / 4.5) % 1; t = 0.62 - 0.42 * np.abs(s - 0.38) - 0.3 * (s < 0.09) + 0.1 * (0.5 - (2 * f.u - 1) ** 2) + rough * (noise(f.p, 1.6, seed) - 0.5); return tone(f, t + 0.12 * (f.side == 'd'), belly)
        x, y, r, r2 = cells(f, w, h, seed); d = np.sqrt((x * 2.05) ** 2 + (np.clip(y - 0.32, 0, 1) * 1.45) ** 2)
        t = base + much * (0.72 * y - 0.42) * (d < 1) + 0.2 * (r - 0.5) + rough * (noise(f.p, 1.1, seed + 2) - 0.5) + 0.14 * (noise(f.p, 13, seed + 6) - 0.5)
        rim = np.exp(-((d - 0.9) / 0.09) ** 2); t = t + (0.17 + shine) * rim * (d < 1) - 0.24 * smooth(0.98, 1.06, d) + 0.05 * np.exp(-(x / 0.07) ** 2) * (y > 0.25) * (r2 > 0.4)
        g = None
        if veins:
            c, a, line, wd = seams(f, *veins); g = (c, a); t = t - 0.12 * smooth(0.09, 0.0, line - wd) * (wd > 0.002)
        rgb, al, _ = tone(f, t, colours); return (np.where(a[..., None] > 0, c, rgb), al, g) if veins else (rgb, al, None)
    return m


def spike(colours, tip=None, seed=12, rings=1.7, axis=2, lo=None, length=None, glow=0.0):
    """horn: rings, long scratches; towards its end it takes the colours of tip and shines"""
    def m(f):
        n = noise(f.p, (0.5, 0.5, 5), seed); s = f.p[..., axis]; t = 0.46 + 0.1 * np.sin(s * math.tau / rings + 1.5 * noise(f.p, 3, seed + 2)) + 0.34 * (n - 0.5) + 0.12 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud'); rgb, a, g = tone(f, t, colours)
        if tip is None or lo is None: return rgb, a, None
        k = np.clip((s - lo) / length, 0, 1) + 0.16 * (n - 0.5); r2 = tone(f, t + 0.12, tip)[0]; q = smooth(0.35, 0.95, k)[..., None]; rgb = rgb * (1 - q) + r2 * q
        return rgb, a, (r2, 255 * glow * smooth(0.55, 1.0, k)) if glow else None
    return m


def ivory(seed=21, dark=0.0):
    c = ramp('3c2a2e 7a6256 b8a084 e4d6b4 fcf6e0')
    def m(f): return tone(f, 0.66 - dark + 0.25 * (f.t - 0.5) + 0.2 * (noise(f.p, 0.8, seed) - 0.5), c, ao=0.05)
    return m


def sail(colours, veins, stars=None, seed=31, fingers=(), span=56.0, depth=56.0, x0=0.0, z0=0.0, sign=1, torn=5.0, alpha=255):
    """the skin of a wing: folds between the fingers, veins, a torn border at the back, and far stars in it. fingers: directions in degrees from the arm towards the back"""
    def m(f):
        a, b = (f.x - x0) * sign, f.z - z0; ang = np.degrees(np.arctan2(b, np.maximum(a, 1e-3))); r = np.hypot(a, b); near = np.min([np.abs(ang - q) for q in fingers], 0) if fingers else 30 + 0 * a; near = near * r / 57.3
        t = 0.34 + 0.24 * smooth(9, 0, near) - 0.12 * smooth(4, 14, near) + 0.2 * (noise(f.p, (14, 9, 9), seed) - 0.5) + 0.1 * (noise(f.p, 1.7, seed + 1) - 0.5) + 0.12 * (b / depth)
        n = noise(np.stack([a, 0 * a, b], -1), 7, seed + 2); vein = np.minimum(np.abs(n - 0.5), np.abs(noise(np.stack([a, 0 * a, b], -1), 3.6, seed + 3) - 0.5) + 0.03); t = t + 0.16 * (vein < 0.02)
        # between two fingers the border hangs in a bow, and time has torn it
        bow = 0 * a
        if fingers:
            q = sorted(fingers); mid = [(x + y) / 2 for x, y in zip(q, q[1:])]; wide = [(y - x) / 2 for x, y in zip(q, q[1:])]
            for c, w in zip(mid, wide): bow = np.maximum(bow, np.clip(1 - ((ang - c) / w) ** 2, 0, 1))
        end = depth - 9 * bow - torn * noise(np.stack([a, 0 * a, 0 * a], -1), 2.1, seed + 4) - 1.2; al = np.where(b < end, float(alpha), 0.0); t = t - 0.22 * smooth(3.5, 0, end - b)
        hole = noise(np.stack([a, 0 * a, b], -1), 4.2, seed + 8) + 0.5 * smooth(depth * 0.55, depth, b); al = np.where((hole > 1.16) & (near > 3), 0.0, al)
        rgb, _, _ = tone(f, t, colours, 16, ao=0.0); g = np.where((vein < 0.012) & (noise(f.p, 11, seed + 5) > 0.52), 150.0, 0); gc = np.zeros(rgb.shape) + veins
        if stars is not None:
            h = _rig._hash(f.i + int(x0) * 7, f.j, 0 * f.j, seed + 6); s = h > 0.9945; gc = np.where(s[..., None], stars[(h * 99991).astype(int) % len(stars)], gc); g = np.where(s, 255.0, g)
        return rgb, al, (gc, np.where(al > 0, g, 0))
    return m


def ember(colours, seed=15, scale=3, base=0.6, much=0.5):
    """what shines by itself"""
    def m(f):
        t = np.clip(base + much * (noise(f.p, scale, seed) - 0.5) + 0.2 * (0.5 - np.abs(f.u - 0.5)), 0, 0.99); rgb = tone(f, t, colours, 10, ao=0)[0]; a = np.full(t.shape, 255.0); return rgb, a, (rgb, a)
    return m


def charred(colours, veins=None, seed=41, base=0.44, grain=(1.1, 3.2, 1.1), rough=0.3):
    """old bone that has been in the fire: long grain, chips at the edges, light in its cracks"""
    def m(f):
        n = noise(f.p, grain, seed); c = noise(f.p, 0.9, seed + 1); t = base + rough * (n - 0.5) + 0.16 * (c - 0.5) + 0.14 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud'); e = f.edge / f.k
        t = t + 0.2 * (e < 0.3) * (noise(f.p, 1.3, seed + 2) > 0.5) - 0.2 * (np.abs(noise(f.p, 2.7, seed + 3) - 0.5) < 0.02)
        if not veins: return tone(f, t, colours)
        q, a, line, w = seams(f, *veins); rgb, al, _ = tone(f, t - 0.14 * smooth(0.08, 0, line - w) * (w > 0.002), colours); return np.where(a[..., None] > 0, q, rgb), al, (q, a)
    return m


def flesh(colours, veins=None, spots=None, seed=51, base=0.42, rough=0.24):
    """something soft that grows: lumps, folds, and spots that shine"""
    def m(f):
        n = noise(f.p, 4.2, seed); b = noise(f.p, 1.6, seed + 1); t = base + rough * (n - 0.5) + 0.2 * (b - 0.5) + 0.1 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud') - 0.12 * (np.abs(noise(f.p, 3.3, seed + 2) - 0.5) < 0.03); rgb, al, _ = tone(f, t, colours); g = np.zeros(al.shape); gc = np.zeros(rgb.shape)
        if veins: q, a, _, _ = seams(f, *veins); rgb = np.where(a[..., None] > 0, q, rgb); gc, g = q, a
        if spots:
            c, size, much = spots; k = f.p / size; cell = np.floor(k); d = 9 + 0 * n
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        o = cell + (dx, dy, dz); on = noise(o, 0.51, seed + 5) < much; at = o + 0.25 + 0.5 * np.stack([noise(o, 0.51, seed + 6 + i) for i in range(3)], -1); d = np.where(on, np.minimum(d, np.linalg.norm((k - at), axis=-1)), d)
            q = np.clip(1 - d / 0.3, 0, 0.99); on = d < 0.3; cc = tone(f, 0.25 + 0.75 * q, c, ao=0)[0]; rgb = np.where(on[..., None], cc, rgb); gc = np.where(on[..., None], cc, gc); g = np.where(on, 255.0, g)
        return rgb, al, (gc, g)
    return m
