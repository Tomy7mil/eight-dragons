"""Emblems in relief: shapes drawn big, turned into metal by the distance to their edge and the light, and made small again."""
import math
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd

N = 512
Y, X = np.mgrid[0:N, 0:N]
X, Y = (X + .5) / N * 2 - 1, (Y + .5) / N * 2 - 1
GOLD = [(58, 32, 12), (128, 80, 28), (206, 150, 58), (248, 214, 122), (255, 250, 214)]
SILVER = [(34, 36, 46), (92, 98, 116), (160, 168, 186), (218, 224, 236), (255, 255, 255)]


def ramp(colors, v):
    c = np.array(colors, float)
    v = np.clip(v, 0, 1) * (len(c) - 1)
    i = np.minimum(v.astype(int), len(c) - 2)
    f = (v - i)[..., None]
    return c[i] * (1 - f) + c[i + 1] * f


def tones(rgb):
    """A ramp out of one colour, dark to light."""
    c = np.array(rgb if not isinstance(rgb, int) else ((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255), float)
    return [c * .16, c * .42, c * .78, c * .55 + 255 * .42, c * .2 + 255 * .8]


def curve(pts, n=24):
    pts = [np.array(p, float) for p in pts]
    if len(pts) == 2: return pts
    e = [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
    out = []
    for i in range(1, len(e) - 2):
        for t in np.linspace(0, 1, n, endpoint=False):
            out.append(.5 * (2 * e[i] + (e[i + 1] - e[i - 1]) * t + (2 * e[i - 1] - 5 * e[i] + 4 * e[i + 1] - e[i + 2]) * t ** 2 + (3 * e[i] - e[i - 1] - 3 * e[i + 1] + e[i + 2]) * t ** 3))
    return out + [pts[-1]]


class Glyph:
    """Coordinates from -1 to 1, y goes down."""

    def __init__(self):
        self.m = np.zeros((N, N), bool)

    def _poly(self, pts):
        im = Image.new('1', (N, N))
        ImageDraw.Draw(im).polygon([((x + 1) / 2 * N, (y + 1) / 2 * N) for x, y in pts], fill=1)
        return np.array(im)

    def _line(self, pts, w0, w1=None):
        w1 = w0 if w1 is None else w1
        pts = curve(pts)
        m = np.zeros((N, N), bool)
        for i in range(len(pts) - 1):
            a, b = pts[i], pts[i + 1]
            d = b - a
            t = np.clip(((X - a[0]) * d[0] + (Y - a[1]) * d[1]) / max(1e-9, d @ d), 0, 1)
            r = w0 + (w1 - w0) * (i + t) / (len(pts) - 1)
            m |= (X - a[0] - t * d[0]) ** 2 + (Y - a[1] - t * d[1]) ** 2 < np.maximum(r, 0) ** 2
        return m

    def poly(self, *pts, both=False, smooth=False):
        pts = curve(list(pts) + [pts[0]]) if smooth else pts
        self.m |= self._poly(pts)
        if both: self.m |= self._poly([(-x, y) for x, y in pts])
        return self

    def line(self, *pts, w=.08, to=None, both=False):
        self.m |= self._line(pts, w, to)
        if both: self.m |= self._line([(-x, y) for x, y in pts], w, to)
        return self

    def disc(self, x, y, r, ry=None, both=False):
        for s in (1, -1) if both else (1,): self.m |= ((X - x * s) / r) ** 2 + ((Y - y) / (ry or r)) ** 2 < 1
        return self

    def ring(self, x, y, r, w):
        d = np.hypot(X - x, Y - y)
        self.m |= np.abs(d - r) < w
        return self

    def cut(self, fn):
        g = fn(Glyph()).m
        self.m &= ~g
        return self

    def gap(self, fn, w=.03):
        """Cuts a groove around something and adds it."""
        g = fn(Glyph()).m
        d = nd.distance_transform_edt(~g) / N * 2
        self.m = (self.m & (d > w)) | g
        return self

    def star(self, x, y, r, r2, n, turn=0):
        return self.poly(*[(x + math.sin(turn + i * math.pi / n) * (r if i % 2 == 0 else r2), y - math.cos(turn + i * math.pi / n) * (r if i % 2 == 0 else r2)) for i in range(2 * n)])


def metal(m, colors=GOLD, round_=.07, seed=1):
    """Shading of a raised shape: 0 to 1 and the coverage."""
    d = nd.distance_transform_edt(m) / N * 2
    h = np.sqrt(np.clip(1 - (1 - np.clip(d / round_, 0, 1)) ** 2, 0, 1)) * round_
    h = nd.gaussian_filter(h, 3)
    gy, gx = np.gradient(h, 2 / N)
    nz = 1 / np.sqrt(gx ** 2 + gy ** 2 + 1)
    lit = (gx * .55 + gy * .72 + .55) * nz
    lit = .5 + .62 * (lit - .5) + .1 * (-Y) + (nd.gaussian_filter(np.random.default_rng(seed).random((N, N)), 2) - .5) * .5
    return ramp(colors, lit)


def compose(m, colors=GOLD, size=64, glow=None, edge=(12, 8, 6), round_=.07):
    """The shape alone, with a dark rim and maybe a glow behind."""
    out = np.zeros((N, N, 4))
    far = nd.distance_transform_edt(~m) / N * 2
    if glow is not None:
        g = np.exp(-(far / .16) ** 2) * .55
        out[..., :3] = np.array(glow if not isinstance(glow, int) else ((glow >> 16) & 255, (glow >> 8) & 255, glow & 255), float)
        out[..., 3] = g
    rim = np.clip((.045 - far) / .02, 0, 1)
    out[..., :3] = out[..., :3] * (1 - rim[..., None]) + np.array(edge) * rim[..., None]
    out[..., 3] = np.maximum(out[..., 3], rim * .95)
    out[m, :3] = metal(m, colors, round_)[m]
    out[m, 3] = 1
    return small(out, size)


def small(out, size):
    k = N // size
    a = out[..., 3:]
    p = np.concatenate([out[..., :3] * a, a], -1).reshape(size, k, size, k, 4).mean((1, 3))
    rgb = p[..., :3] / np.maximum(p[..., 3:], 1e-6)
    return Image.fromarray(np.concatenate([np.clip(rgb, 0, 255), np.clip(p[..., 3:] * 255, 0, 255)], -1).astype(np.uint8), 'RGBA')


def medal(m, color, size=64, metal_=GOLD):
    """The shape on enamel inside a ring of metal."""
    r = np.hypot(X, Y)
    out = np.zeros((N, N, 4))
    inside = r < .84
    enamel = ramp(tones(color), .30 + .16 * (1 - r) - .10 * Y + (nd.gaussian_filter(np.random.default_rng(5).random((N, N)), 6) - .5) * .8)
    out[inside, :3] = enamel[inside] * .62
    # rays in the enamel
    rays = (np.cos(np.arctan2(Y, X) * 16) > .55) & (r > .3) & inside
    out[rays, :3] *= 1.16
    ringm = np.abs(r - .88) < .095
    out[ringm, :3] = metal(ringm, metal_, .09)[ringm]
    beads = np.zeros_like(ringm)
    for i in range(16): beads |= np.hypot(X - math.cos(i * math.pi / 8) * .88, Y - math.sin(i * math.pi / 8) * .88) < .035
    out[beads, :3] = metal(beads, tones(color), .035)[beads]
    out[r < .975, 3] = 1
    s = np.zeros((N, N), bool)
    big = m.copy()
    z = nd.zoom(big.astype(np.uint8), .74, order=0)
    o = (N - z.shape[0]) // 2
    s[o:o + z.shape[0], o:o + z.shape[1]] = z > 0
    shade = np.clip((.05 - nd.distance_transform_edt(~s) / N * 2) / .05, 0, 1) * .75 * inside
    out[..., :3] *= (1 - shade)[..., None]
    out[s, :3] = metal(s, metal_, .06)[s]
    return small(out, size)
