"""Small tools to draw 32x32 items out of shapes: masks at 8x size, bevelled shading in a ramp of colours, gems and outlines."""
import colorsys, math
import numpy as np
from PIL import Image
from scipy import ndimage as nd

N, S = 32, 8
YY, XX = np.mgrid[0:N * S, 0:N * S]
XX, YY = (XX + .5) / S, (YY + .5) / S


def ramp(*stops, n=7):
    """Colours from dark to light, given as hex; more steps are mixed in between."""
    c = np.array([[int(s[i:i + 2], 16) for i in (0, 2, 4)] for s in stops], float)
    at = np.linspace(0, len(c) - 1, n)
    return np.array([[np.interp(a, range(len(c)), c[:, k]) for k in range(3)] for a in at])


GOLD = ramp('4a2208', '8a4a10', 'd08a1c', 'f7c84a', 'fff6b8')
OLDGOLD = ramp('38200c', '6e4614', 'a8782a', 'd8ae58', 'f6e2a2')
SILVER = ramp('262c40', '525c7c', '8c98b4', 'c8d4e4', 'ffffff')
STEEL = ramp('14181f', '333b48', '5c6878', '94a2b0', 'dde6ea')
IRON = ramp('1c1c22', '42434c', '6e707a', 'a2a5ac', 'e2e4e6')
COPPER = ramp('35120c', '74301c', 'b45c34', 'e4946a', 'ffd8b4')
BRONZE = ramp('2c1a0c', '5e3a18', '96622c', 'c8944c', 'f0cf90')
BLACK = ramp('08070d', '191722', '2f2b3f', '4f4864', '8a80a6')
BONE = ramp('4a3a2c', '8a745a', 'c4b08c', 'eadcb8', 'fffbe8')
LEATHER = ramp('24120a', '4c2814', '7a4624', 'a86c3c', 'd8a068')
DARKLEATHER = ramp('140e10', '2e2024', '4c363a', '6e5252', '9c7c74')
WOOD = ramp('28160a', '523016', '805026', 'ac7a42', 'd8ac70')
RED = ramp('2c0410', '6e0a1c', 'b81c28', 'ee4c3c', 'ffb49a')
BLOOD = ramp('22020a', '56040f', '960c1a', 'd2262c', 'ff8a7a')
FIRE = ramp('4a0c08', 'a8240c', 'ec5c14', 'ffa62c', 'fff2a0')
ICE = ramp('123258', '2a6aa8', '58b0e4', 'a4e4fa', 'ffffff')
BOLT = ramp('200a4a', '4c1c9c', '8444e8', 'b88cff', 'f6ecff')
AQUA = ramp('061c48', '0c4494', '1c80d0', '50c4ec', 'd4fff6')
LEAF = ramp('0c2a10', '1c5618', '3c8c20', '78c238', 'd8f27c')
MOSS = ramp('1a2410', '36481c', '5c722c', '8c9e48', 'c6cf86')
ROCK = ramp('221a16', '4a3a2e', '7a624a', 'a88c6c', 'dcc8a4')
AMBER = ramp('4a1c04', '96480a', 'e08a18', 'ffc850', 'fff4c0')
AIR = ramp('2c5868', '5c9ca8', '98d4d4', 'd0f4ee', 'ffffff')
PURPLE = ramp('1c0832', '42146e', '7a30b4', 'b468e8', 'f0c8ff')
PINK = ramp('4a0c34', '96246a', 'dc54a2', 'ff9cd0', 'ffe8f6')
GREEN = ramp('062a1c', '0c5c3a', '18a05c', '54dc8a', 'd0ffd8')
TEAL = ramp('062a30', '0c5a5e', '1a9a92', '56dcc4', 'dcfff0')
BLUE = ramp('0c1248', '1c2c94', '3458dc', '78a0fc', 'e0ecff')
SKIN = ramp('4a2a1c', '8c5a3c', 'c08a60', 'e2b48a', 'f8dcbc')
WHITE = ramp('5a6478', '98a4b8', 'c8d2e0', 'eef4fa', 'ffffff')
CREAM = ramp('54402c', '96785a', 'ccb08c', 'ecdcbc', 'fffaea')
VOID = ramp('050210', '12062c', '2c0f58', '6a2cb8', 'd89cff')


# ---- masks, all of them in pixels of the item

def E(x, y, rx, ry=None, a=0):
    ry = rx if ry is None else ry
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
    u, v = XX - x, YY - y
    return ((u * c + v * s) / rx) ** 2 + ((v * c - u * s) / ry) ** 2 <= 1


def P(*pts):
    inside = np.zeros(XX.shape, bool)
    n = len(pts)
    for i in range(n):
        (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % n]
        if y0 == y1: continue
        cross = (YY < y0) != (YY < y1)
        inside ^= cross & (XX < (x1 - x0) * (YY - y0) / (y1 - y0) + x0)
    return inside


def R(x0, y0, x1, y1):
    return (XX >= x0) & (XX <= x1) & (YY >= y0) & (YY <= y1)


def smooth(pts, n=10):
    """Points of a soft curve that goes through all the given ones."""
    p = [np.array(q, float) for q in pts]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    out = []
    for i in range(1, len(p) - 2):
        for t in np.linspace(0, 1, n, endpoint=False):
            out.append(tuple(.5 * (2 * p[i] + (p[i + 1] - p[i - 1]) * t + (2 * p[i - 1] - 5 * p[i] + 4 * p[i + 1] - p[i + 2]) * t ** 2 + (3 * p[i] - p[i - 1] - 3 * p[i + 1] + p[i + 2]) * t ** 3)))
    return out + [tuple(p[-2])]


def L(pts, w0=1.0, w1=None, curved=True):
    """A stroke; its half width goes from w0 to w1."""
    w1 = w0 if w1 is None else w1
    pts = smooth(pts) if curved and len(pts) > 2 else [tuple(p) for p in pts]
    mask = np.zeros(XX.shape, bool)
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        dx, dy = x1 - x0, y1 - y0
        l = dx * dx + dy * dy or 1e-9
        t = np.clip(((XX - x0) * dx + (YY - y0) * dy) / l, 0, 1)
        w = w0 + (w1 - w0) * (i + t) / (len(pts) - 1)
        mask |= (XX - x0 - t * dx) ** 2 + (YY - y0 - t * dy) ** 2 <= w * w
    return mask


def ring(x, y, r, w, ry=None, a=0):
    ry = r if ry is None else ry
    return E(x, y, r, ry, a) & ~E(x, y, r - w, ry - w, a)


def star(x, y, r, k=.42, n=5, a=-90):
    return P(*[(x + math.cos(math.radians(a + i * 180 / n)) * (r if i % 2 == 0 else r * k), y + math.sin(math.radians(a + i * 180 / n)) * (r if i % 2 == 0 else r * k)) for i in range(2 * n)])


def turn(pts, x, y, a=0, s=1, flip=False):
    """Points around the origin, moved to a place, turned and scaled."""
    c, n = math.cos(math.radians(a)), math.sin(math.radians(a))
    return [((-u if flip else u) * s * c - v * s * n + x, (-u if flip else u) * s * n + v * s * c + y) for u, v in pts]


def low(mask):
    return mask.reshape(N, S, N, S).mean((1, 3))


NOISE = np.random.default_rng(7).random((N, N))


class Item:
    def __init__(self):
        self.rgb, self.a, self.keep = np.zeros((N, N, 3)), np.zeros((N, N), bool), np.zeros((N, N), bool)

    def part(self, mask, colors, bevel=2.0, light=1.0, base=.5, noise=0.0, line=True, tex=None, clip=None):
        """Paints a shape as if it were rounded at its rim. tex: brightness to add, from the coordinates."""
        if clip is not None: mask = mask & clip
        cover = low(mask)
        m = cover >= .45
        if not m.any(): return self
        d = nd.distance_transform_edt(np.pad(mask, 2))[2:-2, 2:-2] / S
        h = np.sqrt(np.clip(1 - (1 - np.clip(d / bevel, 0, 1)) ** 2, 0, 1)) * bevel
        h = nd.gaussian_filter(h, S * .4)
        gy, gx = np.gradient(h, 1 / S)
        lit = (gx * .55 + gy * .8) * light
        v = base + .38 * lit
        if tex is not None: v = v + tex(XX, YY)
        v = (v * mask).reshape(N, S, N, S).sum((1, 3)) / np.maximum(1, mask.reshape(N, S, N, S).sum((1, 3)))
        v += (NOISE - .5) * noise
        if line:
            # a darker rim where it lies over something else
            inner = nd.binary_erosion(m, border_value=0)
            over = self.a & nd.binary_dilation(m) & ~m
            self.rgb[over] *= .62
            v = np.where(m & ~inner, v - .07, v)
        idx = np.clip(np.round(v * (len(colors) - 1)), 0, len(colors) - 1).astype(int)
        self.rgb[m] = colors[idx][m]
        self.a |= m
        return self

    def dot(self, x, y, color, r=None):
        """Single pixels: color as hex."""
        c = [int(color[i:i + 2], 16) for i in (0, 2, 4)]
        x, y = int(x), int(y)
        if 0 <= x < N and 0 <= y < N:
            self.rgb[y, x] = c
            self.a[y, x] = True
        return self

    def dots(self, color, *pts):
        for x, y in pts: self.dot(x, y, color)
        return self

    def gem(self, mask, colors, x=None, y=None):
        """A cut stone: dark above, lit from below, with a white spark."""
        m = low(mask) >= .45
        if not m.any(): return self
        ys, xs = np.nonzero(m)
        y0, y1, x0, x1 = ys.min(), ys.max(), xs.min(), xs.max()
        self.part(mask, colors, bevel=1.6, base=.42, light=.55, tex=lambda X, Y: ((X - x0) / max(1, x1 - x0 + 1) + (Y - y0) / max(1, y1 - y0 + 1) - 1) * .34 + ((np.floor((X - Y) / 2) % 2) - .5) * .07)
        sx, sy = x0 + max(1, (x1 - x0) // 4), y0 + max(1, (y1 - y0) // 4)
        if m[sy, sx]: self.rgb[sy, sx] = (255, 255, 255)
        if x1 - x0 > 4 and m[sy, sx + 1]: self.rgb[sy, sx + 1] = colors[-1]
        return self

    def tint(self, mask, color, k):
        m = (low(mask) >= .45) & self.a
        c = np.array([int(color[i:i + 2], 16) for i in (0, 2, 4)], float)
        self.rgb[m] = self.rgb[m] * (1 - k) + c * k
        return self

    def image(self, outline=True, dark=.26):
        out = np.zeros((N, N, 4), np.uint8)
        out[self.a, :3] = np.clip(self.rgb[self.a], 0, 255)
        out[self.a, 3] = 255
        if outline:
            # each pixel of the outline is a dark version of what it touches
            grown = nd.binary_dilation(self.a)
            rim = grown & ~self.a
            weight = nd.convolve(self.a.astype(float), np.ones((3, 3)), mode='constant')
            for k in range(3):
                near = nd.convolve(np.where(self.a, self.rgb[..., k], 0), np.ones((3, 3)), mode='constant') / np.maximum(1, weight)
                out[..., k][rim] = np.clip(near[rim] * dark + (6, 3, 14)[k], 0, 255)
            out[rim, 3] = 255
        return Image.fromarray(out, 'RGBA')

    def copy(self):
        i = Item()
        i.rgb, i.a = self.rgb.copy(), self.a.copy()
        return i


def soft(size, fn):
    """RGBA picture from a function of coordinates -1..1 that gives r, g, b, a in 0..1."""
    y, x = np.mgrid[0:size, 0:size]
    x, y = (x + .5) / size * 2 - 1, (y + .5) / size * 2 - 1
    r, g, b, a = [np.broadcast_to(np.asarray(v, float), x.shape) for v in fn(x, y)]
    return Image.fromarray((np.clip(np.stack([r, g, b, a], -1), 0, 1) * 255).astype(np.uint8), 'RGBA')
