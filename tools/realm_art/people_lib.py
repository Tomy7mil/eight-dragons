"""How the skins of people are painted: layers of 128x256 (two pixels for each of the model) that the game puts together and colours for everybody.
A layer keeps for every pixel a colour of its own, or a shade (0..255) of one of the colours of whoever wears it (SLOT)."""
import numpy as np
from scipy.ndimage import gaussian_filter1d, gaussian_filter
U = 2
W, H = 64 * U, 128 * U
SKIN, HAIR, A, B, C, EYE, METAL = range(1, 8)
# u, v, width, height, depth in units of the model; the arms are 3 wide in the slim one
PARTS = dict(head=(0, 0, 8, 8, 8), hat=(32, 0, 8, 8, 8), body=(16, 16, 8, 12, 4), jacket=(16, 32, 8, 12, 4), rarm=(40, 16, 4, 12, 4), rsleeve=(40, 32, 4, 12, 4), larm=(32, 48, 4, 12, 4), lsleeve=(48, 48, 4, 12, 4),
             rleg=(0, 16, 4, 12, 4), rpants=(0, 32, 4, 12, 4), lleg=(16, 48, 4, 12, 4), lpants=(0, 48, 4, 12, 4),
             mane=(36, 64, 8, 10, 2), pony=(36, 76, 3, 8, 2), bun=(46, 76, 4, 4, 3), beard=(0, 78, 6, 6, 2), brim=(0, 88, 12, 1, 12), crown=(0, 101, 8, 4, 8), cone1=(32, 101, 6, 3, 6), cone2=(32, 110, 4, 3, 4), cone3=(48, 110, 2, 3, 2),
             pouch=(0, 114, 4, 4, 2), lids=(16, 114, 8, 2, 0), mouth=(16, 117, 4, 2, 0))
SKIRT, CAPE = (0, 64, 24, 14), (24, 64, 12, 18)
ARMS, LEGS, SLEEVES, PANTS = ('rarm', 'larm'), ('rleg', 'lleg'), ('rsleeve', 'lsleeve'), ('rpants', 'lpants')


def box(part, slim=False):
    u, v, w, h, d = PARTS[part]
    if slim and part in ARMS + SLEEVES: w = 3
    return u, v, w, h, d


class Layer:
    def __init__(self, slim=False):
        self.slim = slim
        self.c = np.zeros((H, W, 3), np.uint8)
        self.s = np.zeros((H, W), np.uint8)
        self.a = np.zeros((H, W), np.uint8)

    # ---- places: (x, y, w, h) in pixels
    def ring(self, part):
        u, v, w, h, d = box(part, self.slim)
        return u * U, (v + d) * U, 2 * (w + d) * U, h * U

    def side(self, part, which):
        u, v, w, h, d = box(part, self.slim)
        x = dict(right=0, front=d, left=d + w, back=2 * d + w)[which]
        return (u + x) * U, (v + d) * U, (d if which in ('right', 'left') else w) * U, h * U

    def top(self, part):
        u, v, w, h, d = box(part, self.slim)
        return (u + d) * U, v * U, w * U, d * U

    def under(self, part):
        u, v, w, h, d = box(part, self.slim)
        return (u + d + w) * U, v * U, w * U, d * U

    @staticmethod
    def flat(area):
        return tuple(k * U for k in area)

    # ---- paint
    def put(self, place, slot, v, mask=None, a=255):
        """v: shade 0..1 (number or array) of a slot, or with slot 0 a colour 0xRRGGBB (or array of rgb)."""
        x, y, w, h = place
        m = np.ones((h, w), bool) if mask is None else np.broadcast_to(mask, (h, w)).astype(bool)
        if slot: val = np.repeat((np.clip(np.broadcast_to(v, (h, w)), 0, 1) * 255).astype(np.uint8)[..., None], 3, 2)
        elif isinstance(v, int): val = np.broadcast_to(np.array([v >> 16, v >> 8 & 255, v & 255], np.uint8), (h, w, 3))
        else: val = np.broadcast_to(np.clip(v, 0, 255).astype(np.uint8), (h, w, 3))
        self.c[y:y + h, x:x + w][m] = val[m]
        self.s[y:y + h, x:x + w][m] = slot
        self.a[y:y + h, x:x + w][m] = a
        return self

    def dot(self, place, px, py, slot, v):
        x, y, w, h = place
        if 0 <= px < w and 0 <= py < h: self.put((x + px, y + py, 1, 1), slot, v)

    def dim(self, place, k, mask=None):
        """Darkens or lights up what is there."""
        x, y, w, h = place
        m = np.ones((h, w), bool) if mask is None else np.broadcast_to(mask, (h, w)).astype(bool)
        m = m & (self.a[y:y + h, x:x + w] > 0)
        k = np.broadcast_to(k, (h, w))[..., None]
        c = self.c[y:y + h, x:x + w]
        c[m] = np.clip(c.astype(float) * k, 0, 255).astype(np.uint8)[m]
        return self

    def clear(self, place, mask=None):
        x, y, w, h = place
        m = np.ones((h, w), bool) if mask is None else np.broadcast_to(mask, (h, w)).astype(bool)
        self.a[y:y + h, x:x + w][m] = 0
        self.s[y:y + h, x:x + w][m] = 0
        self.c[y:y + h, x:x + w][m] = 0

    def over(self, other):
        m = other.a > 0
        self.c[m], self.s[m], self.a[m] = other.c[m], other.s[m], other.a[m]
        return self

    def packed(self):
        """What the game reads: upper half the colour (or shade), lower half the slot; alpha says where there is something."""
        out = np.zeros((H * 2, W, 4), np.uint8)
        m = self.a > 0
        out[:H][m, :3] = self.c[m]
        out[:H, :, 3] = np.where(m, 255, 0)
        out[H:][m, 0] = self.s[m]
        out[H:, :, 3] = np.where(m, 255, 0)
        return out


# ---- values
def rng(*seed):
    return np.random.default_rng(abs(hash(tuple(seed))) % 2 ** 32 if not all(isinstance(s, int) for s in seed) else list(abs(s) for s in seed))


def wrapnoise(n, r, soft=2.0):
    x = gaussian_filter1d(r.normal(size=n), soft, mode='wrap')
    return x / (np.abs(x).max() + 1e-6)


def grid(w, h):
    return np.mgrid[0:h, 0:w]


def cloth(place, r, fold=.10, base=.52, light=.10, grain=.022, low=1.0, soft=2.0):
    """Folds that open towards the hem, light from above, threads."""
    _, _, w, h = place
    y, _ = grid(w, h)
    t = y / max(1, h - 1)
    folds = wrapnoise(w, r, soft)[None, :] * (.35 + .65 * t) + .5 * wrapnoise(w, r, 1)[None, :] * t
    return base + light * (.5 - t) + fold * folds * low + r.normal(size=(h, w)) * grain


def leather(place, r, base=.5):
    _, _, w, h = place
    n = gaussian_filter(r.normal(size=(h, w)), 1.1)
    return base + n / np.abs(n).max() * .07 + r.normal(size=(h, w)) * .02 + .07 * (.5 - grid(w, h)[0] / max(1, h - 1))


def mail(place, r):
    _, _, w, h = place
    y, x = grid(w, h)
    return .46 + .10 * ((x + y) % 2) - .07 * (y % 2) + .03 * np.sin(x * .8) + r.normal(size=(h, w)) * .03


def plate(place, r, base=.56):
    _, _, w, h = place
    y, x = grid(w, h)
    return base + .16 * np.cos((x % (4 * U)) / (4 * U) * np.pi * 1.0 - .9) - .10 * y / h + r.normal(size=(h, w)) * .02


def edges(layer, part, k=.86):
    """The corners of a box are a bit darker, so that it does not look like a box."""
    for s in ('right', 'front', 'left', 'back'):
        x, y, w, h = layer.side(part, s)
        for c in (0, w - 1): layer.dim((x + c, y, 1, h), k)


# ---- the same colours as the game (Faces.shade)
def shade(color, v):
    deep, bright = np.array([.24, .20, .30]), np.array([1, .97, .90])
    c = np.array([color >> 16, color >> 8 & 255, color & 255]) / 255
    dark = c * deep + [.022, .012, .045]
    light = c + (bright - c) * .62
    v = np.asarray(v, float)[..., None]
    return np.where(v < .5, dark + (c - dark) * np.clip(v * 2, 0, 1) ** .85, c + (light - c) * (v * 2 - 1))


def compose(layers, colors):
    img = np.zeros((H, W, 4), np.uint8)
    for l in layers:
        for slot in range(8):
            m = (l.s == slot) & (l.a > 0)
            if not m.any(): continue
            img[m, :3] = l.c[m] if slot == 0 else np.clip(shade(colors[slot], l.c[m][:, 0] / 255) * 255, 0, 255)
            img[m, 3] = 255
    return img
