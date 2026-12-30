"""Models of worn relics out of small cubes. Coordinates are pixels of the player model, y goes down and the front is -z."""
import json, math
import numpy as np
from scipy import ndimage as nd
import icons, icons_a, icons_b
from shapes import *

BODY = dict(HEAD=(-4, -8, -4, 4, 0, 4), BODY=(-4, 0, -2, 4, 12, 2), RIGHT_ARM=(-3, -2, -2, 1, 10, 2), RIGHT_LEG=(-2, 0, -2, 2, 12, 2))
RND = np.random.default_rng(11).random((64, 64, 64))


def shade(colors, v):
    """Colours of a ramp for an array of brightness."""
    v = np.clip(np.asarray(v, float), 0, 1) * (len(colors) - 1)
    return colors[np.round(v).astype(int)]


class Model:
    """A block of cubes, 4 eighths of a pixel big unless said otherwise."""

    def __init__(self, bone, unit=4, motion=None, pivot=None, size=9, origin=(0, 0, 0)):
        self.bone, self.u, self.motion, self.pivot = bone, unit, motion, pivot
        n = int(round(size * 2 * 8 / unit))
        self.o = np.array(origin, float) - size
        self.n = n
        g = (np.arange(n) + .5) * unit / 8
        self.X, self.Y, self.Z = np.meshgrid(g + self.o[0], g + self.o[1], g + self.o[2], indexing='ij')
        self.on = np.zeros((n, n, n), bool)
        self.rgb = np.zeros((n, n, n, 3))
        self.glow = np.zeros((n, n, n), bool)
        self.noise = np.resize(RND, (n, n, n))

    def put(self, mask, colors, v=.5, noise=.12, glow=False):
        """v: brightness, a number or a function of x, y, z."""
        v = v(self.X, self.Y, self.Z) if callable(v) else v
        v = np.broadcast_to(v, self.X.shape) + (self.noise - .5) * noise
        self.on |= mask
        self.rgb[mask] = shade(colors, v)[mask]
        self.glow[mask] = glow
        return self

    def cut(self, mask):
        self.on &= ~mask
        return self

    def box(self, x0, y0, z0, x1, y1, z1):
        return (self.X > x0) & (self.X < x1) & (self.Y > y0) & (self.Y < y1) & (self.Z > z0) & (self.Z < z1)

    def ball(self, x, y, z, rx, ry=None, rz=None):
        ry, rz = rx if ry is None else ry, rx if rz is None else rz
        return ((self.X - x) / rx) ** 2 + ((self.Y - y) / ry) ** 2 + ((self.Z - z) / rz) ** 2 < 1

    def tube(self, pts, r0, r1=None):
        r1 = r0 if r1 is None else r1
        pts = [np.array(p, float) for p in pts]
        if len(pts) > 2:
            e = [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
            pts = [.5 * (2 * e[i] + (e[i + 1] - e[i - 1]) * t + (2 * e[i - 1] - 5 * e[i] + 4 * e[i + 1] - e[i + 2]) * t ** 2 + (3 * e[i] - e[i - 1] - 3 * e[i + 1] + e[i + 2]) * t ** 3) for i in range(1, len(e) - 2) for t in np.linspace(0, 1, 8, endpoint=False)] + [pts[-1]]
        m = np.zeros(self.on.shape, bool)
        for i in range(len(pts) - 1):
            d = pts[i + 1] - pts[i]
            t = np.clip(((self.X - pts[i][0]) * d[0] + (self.Y - pts[i][1]) * d[1] + (self.Z - pts[i][2]) * d[2]) / max(1e-9, d @ d), 0, 1)
            r = r0 + (r1 - r0) * (i + t) / (len(pts) - 1)
            m |= (self.X - pts[i][0] - t * d[0]) ** 2 + (self.Y - pts[i][1] - t * d[1]) ** 2 + (self.Z - pts[i][2] - t * d[2]) ** 2 < r * r
        return m

    def around(self, y0, y1, out=.5, inner=0.0):
        """A band around the bone: out pixels thick."""
        x0, _, z0, x1, _, z1 = BODY[self.bone]
        return self.box(x0 - out, y0, z0 - out, x1 + out, y1, z1 + out) & ~self.box(x0 - inner, -99, z0 - inner, x1 + inner, 99, z1 + inner)

    def turn(self):
        """How far around the bone, 0 to 1, starting in front."""
        x0, _, z0, x1, _, z1 = BODY[self.bone]
        return (np.arctan2(self.X - (x0 + x1) / 2, -(self.Z - (z0 + z1) / 2)) / (2 * np.pi)) % 1

    def along(self):
        """Pixels along the edge of the band; the same on all four sides."""
        x0, _, z0, x1, _, z1 = BODY[self.bone]
        dx, dz = self.X - (x0 + x1) / 2, self.Z - (z0 + z1) / 2
        side = np.abs(dx) / (x1 - x0) > np.abs(dz) / (z1 - z0)
        return np.where(side, dz, dx), side

    def relief(self, image, x, y, z, face='front', deep=2, scale=1, mask=None):
        """An icon that stands out of a surface; its middle is at x y z. The middle parts of it stand out more."""
        a = np.asarray(image)
        rgb, on = a[..., :3].astype(float), a[..., 3] > 0
        if mask is not None: on = on & mask
        if not on.any(): return self
        d = nd.distance_transform_edt(np.pad(on, 1))[1:-1, 1:-1]
        step = self.u / 8
        for i in range(32):
            for j in range(32):
                if not on[i, j]: continue
                for k in range(1 + min(deep - 1, int((d[i, j] - 1) * .75))):
                    u, v, w = (j - 15.5) * step, (i - 15.5) * step, -(k + .5) * step
                    px, py, pz = (x + u, y + v, z + w) if face == 'front' else (x + w, y + v, z - u) if face == 'right' else (x + u, y + v, z - w)
                    c = np.floor((np.array([px, py, pz]) - self.o) / step + 1e-6).astype(int)
                    if (c < 0).any() or (c >= self.n).any(): continue
                    self.on[tuple(c)] = True
                    self.rgb[tuple(c)] = rgb[i, j] * (1 if k or d[i, j] > 1 else .92)
        return self

    def light(self, *colors):
        """Cubes of these colours glow."""
        for c in colors:
            c = np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float)
            self.glow |= self.on & (np.abs(self.rgb - c).sum(-1) < 40)
        return self

    def shine(self, level=600):
        self.glow |= self.on & (self.rgb.sum(-1) > level)
        return self

    def json(self, mirror=False, bone=None):
        on, rgb, glow = self.on, np.clip(self.rgb, 0, 255).astype(int), self.glow
        color = rgb[..., 0] << 16 | rgb[..., 1] << 8 | rgb[..., 2]
        # a few colours less make bigger faces
        color = np.where(on, (color & 0xFCFCFC) << 1 | glow, -1)
        quads = []
        off = np.round(self.o * 8).astype(int)
        u = self.u
        for axis in range(3):
            for side in (0, 1):
                free = np.zeros_like(on)
                sl = [slice(None)] * 3
                moved = np.roll(on, 1 if side == 0 else -1, axis)
                sl[axis] = 0 if side == 0 else -1
                moved[tuple(sl)] = False
                free = on & ~moved
                # 3D data values: down up north south west east
                face = {0: (4, 5), 1: (0, 1), 2: (2, 3)}[axis][side]
                for k in np.nonzero(free.any(tuple(a for a in range(3) if a != axis)))[0]:
                    layer = np.take(np.where(free, color, -1), k, axis)
                    # first and second axis as the reader of the file expects them
                    layer = layer if axis != 0 else layer.T
                    layer = layer.copy()
                    for b in range(layer.shape[1]):
                        for a in range(layer.shape[0]):
                            c = layer[a, b]
                            if c < 0: continue
                            w = 1
                            while a + w < layer.shape[0] and layer[a + w, b] == c: w += 1
                            h = 1
                            while b + h < layer.shape[1] and (layer[a:a + w, b + h] == c).all(): h += 1
                            layer[a:a + w, b:b + h] = -1
                            at = [0, 0, 0]
                            at[axis] = (k + side) * u
                            first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
                            at[first], at[second] = a * u, b * u
                            quads += [face, *(int(at[i] + off[i]) for i in range(3)), w * u, h * u, int(c) >> 1, int(c) & 1]
        if mirror:
            for i in range(0, len(quads), 8):
                q = quads[i:i + 8]
                if q[0] in (4, 5): q[0], q[1] = 9 - q[0], -q[1]
                else: q[1] = -q[1] - q[4]
                quads[i:i + 8] = q
        out = {'bone': bone or self.bone, 'quads': quads}
        if self.motion: out['motion'] = self.motion
        if self.pivot is not None: out['pivot'] = [-self.pivot[0] if mirror else self.pivot[0], *self.pivot[1:]]
        return out


def both(m):
    """The same on the other arm or leg."""
    return [m.json(), m.json(True, m.bone.replace('RIGHT', 'LEFT'))]


def without(module, helper, name):
    """Icon without its chain or strap."""
    old = getattr(module, helper)
    setattr(module, helper, lambda i, *a, **k: i)
    try: return icons.draw(name, 0)
    finally: setattr(module, helper, old)


# ---- necklaces: the icon on the chest and the chain around the neck

CHAINS = dict(fire=GOLD, ice=SILVER, lightning=STEEL, water=TEAL, plant=WOOD, earth=DARKLEATHER, wind=SILVER, fang=DARKLEATHER, phoenix=GOLD, hydra=MOSS, gorgon=OLDGOLD, siren=PURPLE, treasure=GOLD, soul=BLACK, mana=GOLD, resonant=SILVER)


def necklace(name):
    colors = CHAINS[name.split('_')[0]]
    m = Model('BODY', 2, origin=(0, 5, 0), size=6.5)
    m.relief(icons.draw(name, 0), 0, 4.1, -2.25, deep=4)
    link = lambda x, y, z: .5 + .3 * np.sign(np.sin((x + z) * 6.2))
    for s in (-1, 1):
        a, b = sorted((s * 2.35, s * 2.85))
        m.put(m.box(a, -.35, -2.6, b, .15, 2.6), colors, link)
    m.put(m.box(-2.9, -.35, 2.25, 2.9, .4, 2.6), colors, link)
    if name in ('fire_necklace', 'lightning_necklace', 'gorgon_medallion', 'soul_gem', 'mana_pendant', 'phoenix_amulet', 'earth_necklace', 'siren_tear', 'resonant_heart'): m.shine(560)
    return [m.json()]


# ---- belts: the strap around the waist and the buckle of the icon

STRAPS = dict(fire=RED, ice=ICE, lightning=BOLT, water=TEAL, plant=WOOD, earth=ROCK, wind=AIR, alchemist=LEATHER, giant=DARKLEATHER, tool=LEATHER, serpent=AQUA, feast=RED)


def belt(name):
    colors = STRAPS[name.split('_')[0]]
    wide = 2.0 if name == 'giant_belt' else 1.5
    m = Model('BODY', 4, origin=(0, 10, 0), size=7)
    pattern = {'earth': lambda x, y, z: .4 + .25 * (np.floor((x + z + 40) / 1.5) % 2), 'plant': lambda x, y, z: .45 + .2 * np.sin(x * 2 + y * 3 + z * 2), 'serpent': lambda x, y, z: .4 + .3 * ((np.floor(x + 20) + np.floor(y * 2) + np.floor(z + 20)) % 2)}.get(name.split('_')[0], lambda x, y, z: .36 + .16 * (np.abs(y - 10.5) < wide / 2 - .4))
    m.put(m.around(10.5 - wide / 2, 10.5 + wide / 2), colors, pattern)
    if name in ('giant_belt', 'fire_belt', 'lightning_belt', 'alchemist_belt'): m.put(m.around(10.25, 10.75, 1) & (np.abs(m.along()[0]) % 2 < .5) & (np.abs(m.X) > 1), GOLD, .6)
    if name == 'plant_belt': m.put(m.around(9.5, 11.5, 1) & (m.noise > .72), LEAF, .6, .5)
    if name == 'ice_belt': m.put(m.around(10.5, 13, 1) & (m.Y < 11 + 2 * np.abs(np.sin(m.along()[0] * 1.6))) & (np.abs(m.X) > 1), ICE, .7, .3)
    if name == 'serpent_belt':
        m = Model('BODY', 4, origin=(0, 10, 0), size=7).put(m.around(9.75, 11.25), colors, pattern)
    b = Model('BODY', 2, origin=(0, 10, -3), size=5)
    b.relief(without(icons_b, 'strap', name), 0, 10.6 if name not in ('alchemist_belt', 'tool_belt', 'feast_belt') else 11.6, -2.5, deep=4)
    if name in ('fire_belt', 'lightning_belt', 'ice_belt', 'wind_belt'): b.shine(600)
    return [m.json(), b.json()]


# ---- charms hang from the left hip

def charm(name):
    m = Model('LEFT_LEG', 1, origin=(.6, 2.4, -2.4), size=2.6)
    m.relief(icons.draw(name, 0), .6, 2.4, -2.25, deep=5)
    m.put(m.box(.2, -.2, -2.75, 1, .8, -2.4), OLDGOLD, .6)
    if name in ('soul_lantern', 'pixie_lamp', 'dragon_heart', 'hourglass', 'dragon_eye', 'deep_voice'): m.shine(600)
    return [m.json()]


# ---- rings: a hoop around the fist with its stone

def ring_model(name):
    im = np.asarray(icons.draw(name, 0)).copy()
    # colours of the hoop from the lower part of the icon
    hoop = im[22:30][im[22:30, :, 3] > 0][:, :3].astype(float)
    hoop = hoop[np.argsort(hoop.sum(1))]
    colors = hoop[np.linspace(len(hoop) * .25, len(hoop) - 1, 6).astype(int)]
    m = Model('RIGHT_ARM', 4, origin=(-1, 8, 0), size=4)
    m.put(m.around(8, 9, .5), colors, lambda x, y, z: .4 + .35 * (y < 8.5))
    head = np.zeros((32, 32), bool); head[:18] = True
    if name in ('twin_seal', 'echo_ring', 'void_ring'): head[:26] = True
    g = Model('RIGHT_ARM', 1, origin=(-3.5, 7, 0), size=2.6)
    # the middle of the stone comes to the middle of the hoop
    g.relief(im, -3.5, 8.5 + (15.5 - 11) / 8, 0, 'right', 6, mask=head)
    if name in ('fire_ring', 'lightning_ring', 'mana_ring', 'echo_ring', 'shadow_ring', 'void_ring', 'blood_ring', 'greed_ring'): g.shine(420)
    return [m.json(), g.json()]


# ---- bracelets

def bracelet(name):
    m = Model('RIGHT_ARM', 4, origin=(-1, 6, 0), size=5)
    al, side = m.along()
    y = m.Y
    k = name.split('_')[0]
    front = ~side & (m.Z < 0)
    outer = side & (m.X < -1)
    if k == 'fire':
        m.put(m.around(4.5, 8), IRON, .4, .2).put(m.around(5.5, 7, 1) & (np.abs(al) % 2 < 1), FIRE, lambda x, y, z: .45 + (7 - y) * .25, glow=True).put(m.around(4.5, 5, 1) | m.around(7.5, 8, 1), COPPER, .5)
    if k == 'ice':
        m.put(m.around(4.5, 6.5), ICE, .55, .3).put(m.around(4, 5, 1), WHITE, .7).put(m.around(6, 9, 1) & (y < 6.5 + 2.4 * np.abs(np.sin(al * 1.9))), ICE, lambda x, y, z: .5 + (y - 6) * .15, .2)
    if k == 'lightning':
        zig = np.abs(y - 6.25 - np.where(np.floor(al * 1 + 20) % 2 == 0, .5, -.5)) < .5
        m.put(m.around(4.5, 8), BLACK, .45, .2).put(m.around(5, 7.5, 1) & zig, BOLT, .8, .1, True).put(m.around(4.5, 5, 1), COPPER, .5)
    if k == 'water':
        m.put(m.around(4.5, 8, 1) & (y < 7 + .8 * np.sin(al * 2.2)) & (y > 5 + .5 * np.sin(al * 2.2 + 1)), AQUA, lambda x, y, z: .75 - (y - 4.5) * .14 + .1 * np.sin(x * 3 + z * 3), .15)
    if k == 'plant':
        m.put(m.around(5, 7), WOOD, .5, .4).put(m.around(4.5, 7.5, 1) & (m.noise > .5), LEAF, .55, .6).put(m.around(5.5, 6.5, 1.5) & (np.abs(al) < .5), PINK, .7, .2).put(m.around(5.5, 6, 2) & (np.abs(al) < .3), AMBER, .7)
    if k == 'earth':
        m.put(m.around(4.5, 8, 1), ROCK, .5, .45).cut(m.around(5, 7.5, 1, .5) & (np.abs(al) < 1.5)).put(m.around(5, 7.5, .5) & (np.abs(al) < 1.5), PURPLE, .55, .6, True)
    if k == 'wind':
        t = m.turn()
        for o in (0, .5): m.put(m.around(3.5, 9, .5 + o) & (np.abs(((y - 3.5) / 4.6 - t * 1 - o) % 1 - .5) < .11), AIR if o else SILVER, .62, .2)
    if k == 'thorn':
        m.put(m.around(5, 7), ramp('200e0a', '4c2418', '7e4028', 'b06a48'), lambda x, y, z: .5 + .25 * np.sin((x + z) * 3 + y * 3)).put(m.around(5.5, 6.5, 1.5) & (np.abs(al % 1.5 - .75) < .3), BONE, .6).put(m.around(5.5, 6, 2) & (np.abs(al % 3 - .75) < .3), BONE, .8)
    if k == 'berserk':
        m.put(m.around(4, 8), LEATHER, .45, .25).put(m.around(4, 4.5, 1) | m.around(7.5, 8, 1), IRON, .55)
        for sk in (outer, front): m.put(m.around(4.5, 7.5, 1) & sk & (np.abs(al) < 1.5 - .5 * (y > 6.5)), BONE, .65, .15).put(m.around(5.5, 6, 1) & sk & (np.abs(np.abs(al) - .75) < .3), RED, .7, 0, True)
        m.put(m.tube([(-3.7, 5, -1.6), (-4.8, 4.6, -2), (-5, 3.2, -2)], .5, .2), BONE, .6).put(m.tube([(-3.7, 5, 1.6), (-4.8, 4.6, 2), (-5, 3.2, 2)], .5, .2), BONE, .6)
    if k == 'archer':
        m.put(m.around(3.5, 8.5), LEATHER, lambda x, y, z: .45 + .1 * np.sin(y * 4), .2).put(m.around(3.5, 8.5, 1) & (y % 1.5 < .5) & ~outer, DARKLEATHER, .5).put(m.around(4, 8, 1) & outer & (np.abs(al) < .3), GOLD, .65).put(m.around(6, 8, 1) & outer & (np.abs(np.abs(al) + y % 1 - 1) < .5), RED, .6)
    if k == 'smith':
        m.put(m.around(4.5, 8), IRON, .5, .2).put(m.around(4.5, 5, 1) | m.around(7.5, 8, 1), GOLD, .55).put(m.around(5.5, 7, 1) & (np.abs(al) < .5), STEEL, .75)
    if k == 'hook':
        m.put(m.around(4.5, 8), DARKLEATHER, .45, .2).put(m.box(-4.5, 4, -1, -3.5, 8, 1), STEEL, .55)
        for s in (-1, 1): m.put(m.tube([(-4, 8, 0), (-4, 9.6, 0), (-4, 10.4, 1.2 * s), (-4, 9.6, 2 * s)], .4, .25), SILVER, .7)
    if k == 'rune':
        m.put(m.around(4, 8), STEEL, .4, .15).put(m.around(4, 4.5, 1) | m.around(7.5, 8, 1), GOLD, .6)
        rune = ((np.abs(al) < .3) | (np.abs(np.abs(al) - (y - 5)) < .3)) & (y > 4.7) & (y < 7.3)
        m.put(m.around(4.5, 7.5, .5) & rune, ramp('1a6ab0', '4ac8ff', 'd8fbff'), .6, .3, True)
    return [m.json()]


# ---- heads

def circlet(m, y0, y1, colors, out=1.0, v=None):
    return m.put(m.around(y0, y1, out, .5), colors, v or (lambda x, y, z: .5 + .2 * (y < y0 + .5)))


def head(name):
    m = Model('HEAD', 4, origin=(0, -8, 0), size=8.5)
    al, side = m.along()
    front = ~side & (m.Z < 0)
    y = m.Y
    if name in ('dragon_crown', 'dread_crown'):
        dread = name == 'dread_crown'
        c = ramp('0a1424', '1c3450', '3c6488', '74a4c4', 'c8ecf8') if dread else GOLD
        circlet(m, -8, -6, c)
        high = np.where(np.abs(al) < 1.2, np.where(front, 5.4, 4) - np.abs(al) * 2.4, np.where(np.abs(np.abs(al) - 4.4) < .9, 3.6 - np.abs(np.abs(al) - 4.4) * 2.2, np.where(np.abs(np.abs(al) - 2.6) < .9, 2.2 - np.abs(np.abs(al) - 2.6) * 2, 0)))
        m.put(m.around(-14, -8, 1, .5) & (y > -8 - high), c, lambda x, y, z: .55 - (y + 8) * .06)
        if dread:
            m.put(m.box(-1.5, -9.5, -5.5, 1.5, -6.5, -4.5) | m.box(-1, -6.5, -5.5, 1, -5.5, -4.5), BONE, .7).put(m.box(-1, -8.5, -6, -.5, -7.5, -5) | m.box(.5, -8.5, -6, 1, -7.5, -5), ramp('58c8ff', 'ffffff'), .2, 0, True)
        else:
            m.put(m.around(-7.5, -6.5, 1.5, .5) & (np.abs(np.abs(al) - 2.6) < .5), RED, .7, .1, True).put(m.box(-.75, -9, -5.5, .75, -6.5, -4.5), RED, .7, .3, True)
            for s in (-1, 1): m.put(m.tube([(4.6 * s, -7, 1), (6.2 * s, -8, 2), (6.4 * s, -10.6, 3), (5.6 * s, -12.6, 3)], .85, .3), BONE, lambda x, y, z: .5 - (y + 7) * .06)
        return [m.json()]
    if name == 'arcane_circlet':
        circlet(m, -7, -6.25, SILVER)
        m.put(m.box(-.5, -7.5, -5.5, .5, -4.5, -4.5), PURPLE, .7, .3, True).put(m.box(-1, -7, -5.5, 1, -5.5, -4.5), PURPLE, .6, .3, True)
        parts = [m.json()]
        s = Model('HEAD', 4, 'SPIN', (0, -11, 0), origin=(0, -11, 0), size=8)
        for k in range(3):
            a = k * 2.094
            x, z = 5.6 * math.cos(a), 5.6 * math.sin(a)
            s.put(np.abs(s.X - x) + np.abs(s.Y + 10.5) * .6 + np.abs(s.Z - z) < 1.1, PURPLE if k else BLUE, .75, .3, True)
        return parts + [s.json()]
    if name == 'miner_lamp':
        y_ = ramp('5c3404', 'b87410', 'f0b020', 'ffe474', 'fffbd8')
        dome = m.box(-5, -10.5, -5, 5, -6, 5) & (((m.X / 5.2) ** 2 + (m.Z / 5.2) ** 2 + ((y + 6) / 4.6) ** 2 < 1.35)) & ~m.box(-4.5, -9, -4.5, 4.5, 0, 4.5)
        m.put(dome, y_, lambda x, y, z: .5 - (y + 8) * .08).put(m.box(-5.5, -6.5, -6.5, 5.5, -6, 5.5) & ~m.box(-4.5, -9, -4.5, 4.5, 0, 4.5), y_, .4).put(m.box(-.5, -11, -4.5, .5, -10, 4.5), y_, .75)
        m.put(m.box(-1.5, -9.5, -6.5, 1.5, -6.5, -4.5), IRON, .5).put(m.box(-1, -9, -7, 1, -7, -6), ramp('ffe890', 'ffffff'), .6, .3, True)
        return [m.json()]
    if name == 'laurel_crown':
        m.put(m.around(-7.5, -7, 1, .5), OLDGOLD, .5)
        leafy = (np.abs((np.abs(al) * 1 + (y + 7.25) * .9) % 1.5 - .75) < .45) & (np.abs(y + 7.25) < 1.5)
        m.put(m.around(-9, -5.5, 1, .5) & leafy & ~(front & (np.abs(al) < .6)), GOLD, lambda x, y, z: .7 - np.abs(y + 7.25) * .16, .3)
        m.put(m.around(-8, -6.5, 1.5, .5) & front & (np.abs(al) < .5), GREEN, .7, .2, True)
        return [m.json()]
    if name == 'ram_horns':
        circlet(m, -7.5, -6.5, LEATHER)
        for s in (-1, 1):
            m.put(m.tube([(3.6 * s, -8, -2.6), (5.6 * s, -9.4, -1), (6.8 * s, -8.6, 2.2), (7 * s, -5.6, 3), (6.8 * s, -3.6, 1), (7 * s, -4, -1.6), (7.6 * s, -5.4, -3)], 1.75, .5), BONE, lambda x, y, z: .55 + .2 * np.sin(np.arctan2(y + 6, z) * 9), .1)
        m.put(m.box(-.75, -8, -5.5, .75, -6, -4.5), RED, .7, .2, True)
        return [m.json()]
    # cyclops_eye: a band over the forehead with the eye
    circlet(m, -7.5, -6, DARKLEATHER)
    e = Model('HEAD', 2, origin=(0, -7, -5), size=3)
    d = np.hypot(e.X, e.Y + 6.75)
    e.put(e.ball(0, -6.75, -4.6, 2.4, 2.4, 1.6), SKIN, .5, .15).put(e.ball(0, -6.75, -5, 1.9, 1.9, 1.7) & (e.Z < -5), CREAM, .8, .1)
    e.put(e.on & (e.Z < -5.4) & (d < 1.15), ramp('0c3c5c', '1c7cb0', '5cc8ec'), .6, .5, True).put(e.on & (e.Z < -5.4) & (d < .55), BLACK, .05, 0)
    return [m.json(), e.json()]


# ---- gloves

GLOVES = dict(forge_gloves=(ramp('241008', '562410', '8c4418', 'c47838'), IRON), thief_gloves=(BLACK, PURPLE), duelist_gloves=(RED, CREAM), rain_gloves=(ramp('14301c', '2c5834', '4c8850', '88c078'), LEATHER), gardener_gloves=(ramp('5a4418', '9c7c34', 'd4b45c', 'f8e8a4'), LEAF), stone_fists=(ROCK, ROCK), dragon_claws=(ramp('10261c', '1e5238', '3a8c58', '7cc88a', 'd8f6c8'), GOLD))


def hands(name):
    skin, cuffs = GLOVES[name]
    m = Model('RIGHT_ARM', 4, origin=(-1, 8, 0), size=6)
    al, side = m.along()
    y = m.Y
    shell = m.box(-3.5, 5.5, -2.5, 1.5, 10.5, 2.5) & ~m.box(-3, -9, -2, 1, 10, 2)
    if name == 'thief_gloves': shell &= y < 9
    m.put(shell, skin, lambda x, y, z: .5 - (y - 8) * .05, .2)
    # fingers
    m.put(shell & (y > 8.5) & (side & (np.abs(np.abs(m.Z) % 1.25) < .3)), skin, .15)
    m.put(m.around(5, 6, 1), cuffs, .55, .2)
    outer = side & (m.X < -1)
    if name == 'forge_gloves': m.put(m.box(-4, 6.5, -1.5, -3.5, 9, 1.5), STEEL, .55).put(m.box(-4.5, 7, -1, -4, 7.5, 1) & (np.abs(np.abs(m.Z) % 1 - .25) < .3), FIRE, .7, 0, True)
    if name == 'thief_gloves': m.put(m.box(-4, 7, -.75, -3.5, 8.5, .75), GOLD, .6)
    if name == 'duelist_gloves': m.put(m.box(-4, 6, -2, -3.5, 9, 2) & (np.abs(np.abs(m.Z) - np.abs(y - 7.5)) < .35), SILVER, .7).put(m.around(4.5, 5, 1.5) | m.around(5.5, 6, 1), GOLD, .6)
    if name == 'rain_gloves': m.put(m.box(-4, 6, -1.5, -3.5, 9, 1.5) & ((np.abs(m.Z) < .3) | (np.abs(np.abs(m.Z) - (y - 6)) < .4) & (y < 7.5)), GOLD, .7)
    if name == 'gardener_gloves': m.put(m.box(-4, 6.5, -1, -3.5, 8.5, 1) & (np.hypot(m.Z, y - 7.5) < 1.1), WHITE, .8).put(m.box(-4.5, 7.2, -.3, -3.5, 7.8, .3), AMBER, .7).put(m.around(4.5, 5.5, 1.5) & (m.noise > .5), LEAF, .6, .4)
    if name == 'stone_fists':
        m.put(m.box(-4.5, 5, -3.5, 2.5, 11, 3.5) & ~m.box(-3, -9, -2, 1, 10, 2) & ~((np.abs(m.X + 1) > 3) & (np.abs(m.Z) > 3)), ROCK, .5, .5)
        m.cut((y > 8.5) & (m.X < -3.5) & (np.abs(np.abs(m.Z) % 1.75) < .3))
        m.put(m.on & ((np.abs(m.Z + (y - 8) * .7 + np.sin(y * 3) * .4) < .3) & (np.abs(m.X + 1) > 3)), AMBER, .65, .1, True)
    if name == 'dragon_claws':
        m.put(shell & ((np.floor(y * 2) + np.floor(al * 2 + 40)) % 4 == 0), skin, .8)
        for z in (-1.8, -.6, .6, 1.8): m.put(m.tube([(-3, 10, z), (-3.4, 11.4, z), (-2.6, 13, z)], .55, .2), BLACK, .65)
        m.put(m.tube([(1, 9.6, -1.6), (1.8, 10.8, -1.8), (1.2, 12, -1.8)], .55, .2), BLACK, .65).put(m.box(-4, 6.75, -.5, -3.5, 8.5, .5), FIRE, .7, .2, True)
    return both(m)


# ---- boots

CYAN_ = ramp('0c5c5c', '28c8b8', 'd8fff4')


def feet(name):
    m = Model('RIGHT_LEG', 4, origin=(0, 9, 0), size=6)
    y, X, Z = m.Y, m.X, m.Z
    al, side = m.along()
    def base(colors, top=6, toe=1.5, sole=None, v=.5, noise=.2):
        inside = m.box(-2, -9, -2, 2, 12, 2)
        m.put(m.box(-2.5, top, -2.5, 2.5, 12, 2.5) & ~inside, colors, lambda x, y, z: v - (y - 9) * .03, noise)
        m.put(m.box(-2.5, 9.5, -2.5 - toe, 2.5, 12, -2) & ~((y < 10) & (Z < -2.5 - toe + .6)), colors, v + .05, noise)
        if sole is not None: m.put(m.box(-2.5, 11.5, -2.5 - toe, 2.5, 12.5, 2.5), sole, .5, .2)
    parts = []
    if name == 'water_striders':
        base(TEAL, 6.5); m.put(m.around(6, 7, 1), AQUA, .65)
        for s in (-1, 1): m.put(m.box(-3.5 if s < 0 else 2.5, 7, -.5, -2.5 if s < 0 else 3.5, 11, 3.5) & (y > 7 + (Z + .5) * .7) & (y < 11 - (Z + .5) * .4), AQUA, .7, .3)
    if name == 'seven_league_boots':
        base(ramp('4c1c08', '94481c', 'd0803c', 'f8c080'), 5, 2, DARKLEATHER); m.put(m.around(4.5, 6, 1) & ((y < 5.5) | (np.abs(al % 1 - .5) < .3)), RED, .6).put(m.around(8.5, 9, 1), OLDGOLD, .5).put(m.box(-.75, 8, -3.5, .75, 9.5, -2.5), GOLD, .7)
    if name == 'wind_anklets':
        m.put(m.around(8.5, 9.5, .5), GOLD, .6).put(m.box(-2.5, 11.5, -2.5, 2.5, 12.5, 2.5), LEATHER, .5).put(m.around(9.5, 11.5, .5) & (np.abs(al - (y - 10.5)) < .3), GOLD, .5)
        w = Model('RIGHT_LEG', 4, 'FLAP', (-2.5, 9, .5), origin=(-3, 6, 4), size=6)
        for k, (l, a) in enumerate(((5, -62), (5.2, -40), (4.4, -18), (3.2, 4))):
            c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
            w.put(w.tube([(-2.9, 8.8, .5), (-3 , 8.8 + l * s, .8 + l * c)], .75, .35) & (np.abs(w.X + 2.9) < .6), WHITE if k % 2 == 0 else AIR, .7, .15)
        parts = both(w)
    if name == 'frost_boots':
        base(ramp('1c3c64', '3c74ac', '78b8e0', 'd0f4fc'), 6.5, 1.5, ICE); m.put(m.around(6, 7.5, 1), WHITE, .7, .4).put(m.tube([(-2.6, 9, 2), (-3.6, 7.4, 3.2)], .6, .2) | m.tube([(-2.6, 10.6, 2), (-4, 10, 3.4)], .6, .2) | m.tube([(0, 10, -3.6), (0, 8.6, -4.8)], .6, .2), ICE, .8)
    if name == 'ember_boots':
        base(ramp('14080a', '32140f', '5c2818', '944a28'), 6, 1.5); m.put(m.on & (np.abs(np.sin(X * 2 + y * 1.6) + np.sin(Z * 2.1 - y)) < .16), FIRE, .7, .3, True).put(m.box(-3, 11.5, -4.5, 3, 12.5, 3), FIRE, .6, .4, True).put(m.around(5.5, 6.5, 1), IRON, .5)
        m.put(m.around(9.5, 12, 1) & (y > 11.6 - 1.6 * np.abs(np.sin(al * 2.3))), FIRE, lambda x, y, z: .3 + (y - 9.5) * .25, .2, True)
    if name == 'goat_sandals':
        base(ramp('5c4c3c', '94806c', 'ccbca4', 'f8f0dc'), 6, .5, None, .6, .5); m.put(m.box(-2.5, 11, -4, 2.5, 12.5, 2.5) & ~(np.abs(X) < .3), ramp('14100e', '302822', '544840'), .5).put(m.around(5.5, 11, .5) & ((np.abs(np.abs(al) - np.abs((y % 3) - 1.5) * 1.3) < .35)), GOLD, .6)
    if name == 'silent_boots':
        base(BLACK, 6, 1); m.put(m.around(6, 7, 1), PURPLE, .5).put(m.around(7, 11, .5) & (y % 1 < .5), PURPLE, .35)
    if name == 'moss_slippers':
        base(ramp('1c3410', '3c6820', '6ca038', 'a8d468'), 8.5, 1.5, None, .55, .6); m.put(m.around(7.5, 9, 1) & (m.noise > .2), ramp('2c5018', '78b040', 'c8e888'), .6, .5)
        for x_, z_ in ((-1.4, -3.4), (1.2, -3.8), (0, -2.7)): m.put(m.ball(x_, 9.3, z_, .55), CYAN_, .8, .1, True)
    if name == 'quake_boots':
        base(IRON, 5.5, 2, ROCK); m.put(m.box(-3, 9.5, -5, 3, 12.5, -2.5) & ~((y < 10.5) & (Z < -4)), BRONZE, .55).put(m.around(5.5, 6.5, 1) | m.around(8, 9, 1), BRONZE, .6).put(m.box(-3.5, 11.5, -5, 3.5, 13, 3.5) & (m.noise > .3), ROCK, .5, .5).put(m.on & (y > 11.5) & (m.noise > .86), AMBER, .7, .2, True)
    return both(m) + parts


# ---- what holds a cape at the shoulders

def collar(name):
    m = Model('BODY', 4, origin=(0, 2, 0), size=8)
    X, y, Z = m.X, m.Y, m.Z
    edge = m.box(-4.5, -.5, -2.5, 4.5, 1.5, 3) & ~m.box(-4, 0, -2, 4, 12, 2) & ~m.box(-2.6, -2, -9, 2.6, .5, 2)
    clasps = lambda c: [m.put(m.ball(s * 3.4, .9, -2.6, 1.1), c, lambda x, y, z: .7 - (y - .9) * .2) for s in (-1, 1)]
    if name == 'amphithere_cape':
        m.put(edge, GOLD, .5, .3); clasps(TEAL)
        m.put(m.around(.5, 2.5, 1) & (np.abs(X) > 2) & (y < 2.5 - (np.abs(X) % 1)), AMBER, .6, .4)
    if name == 'hippogryph_cape': m.put(edge, ramp('54341c', '96683c', 'd0a468', 'f4e0b4'), .5, .4); clasps(SILVER)
    if name == 'shadow_cape':
        m.put(edge, BLACK, .4, .2)
        m.put(m.box(-4, -1.5, 1.5, 4, 1.5, 3.5) & ~m.box(-3, -9, 0, 3, 9, 2), BLACK, .45, .2); clasps(PURPLE)
    if name == 'dragon_mantle':
        c = ramp('2c0a10', '6c141c', 'ac2c28', 'e4684c')
        m.put(edge, c, .5, .4)
        for s in (-1, 1):
            m.put(m.ball(4.6 * s, .2, 0, 2.6, 1.9, 3.1) & ~m.box(-4, 0, -2, 4, 12, 2), c, lambda x, y, z: .5 - y * .1 + .16 * ((np.floor(x * 1.3) + np.floor(z * 1.3)) % 2), .1)
            for z in (-1.6, .2, 2): m.put(m.tube([(5.4 * s, -1, z), (6.6 * s, -3, z + .5)], .6, .2), BONE, .65)
        m.put(m.ball(0, 1.4, -2.6, 1.2), AMBER, .7, .3, True).put(m.box(-3.5, .8, -2.75, 3.5, 1.3, -2.25), GOLD, .6)
    if name == 'spider_cape':
        m.put(edge, BLACK, .4, .2).put(m.ball(0, 2, 3.4, 1.7, 2.1, 1.2), BLACK, .55).put(m.box(-.6, 1.4, 4, .6, 3, 5), RED, .6)
        for s in (-1, 1):
            for k in range(4): m.put(m.tube([(1 * s, 1.4 + k * .4, 3.4), ((3.4 + k * .4) * s, -.6 + k * 1.3, 4.2), ((5 + k * .2) * s, .8 + k * 1.8, 3)], .4, .25), BLACK, .6)
    if name == 'troll_cape':
        f = ramp('1c2418', '38482c', '5c7044', '8c9c68')
        m.put(m.box(-5, -1, -3, 5, 2, 3.5) & ~m.box(-4, 0, -2, 4, 12, 2) & ~m.box(-3, -3, -9, 3, .5, 2.5) & (m.noise > .12), f, .5, .8)
        m.put(m.tube([(-3, 1.6, -3), (-1, 2.6, -3.3), (1, 2.4, -3.3)], .6, .3) | m.tube([(3, 1.2, -3), (1.4, 1.2, -3.3)], .6, .3), BONE, .65)
    if name == 'stymphalian_cape':
        m.put(edge, BRONZE, .5, .2)
        for s in (-1, 1):
            for k in range(3): m.put(m.box(*((-6.5 + k * .5, -.5 + k * .8, -2.5 + k * .5, -4, .3 + k * .8, 3) if s < 0 else (4, -.5 + k * .8, -2.5 + k * .5, 6.5 - k * .5, .3 + k * .8, 3))), BRONZE if k % 2 else SILVER, .6, .2)
        m.put(m.ball(0, 1.2, -2.6, 1.1), RED, .7, .2, True).put(m.box(-3.5, .8, -2.75, 3.5, 1.3, -2.25), BRONZE, .6)
    return [m.json()]


def crystal():
    """Of the altar; here y goes up."""
    m = Model('BODY', 4, size=3)
    d = np.maximum(np.abs(m.X), np.abs(m.Z)) + np.abs(m.X + m.Z) * .15
    m.put(d < .95 - np.maximum(0, np.abs(m.Y) - .7) * .55, PURPLE, lambda x, y, z: .62 + y * .12 + .12 * np.sign(x) - .1 * np.sign(z), .15, True)
    return [m.json()]


def build(relics):
    """relics: name -> slot. Gives name -> list of parts."""
    kinds = dict(ring=ring_model, necklace=necklace, bracelet=bracelet, belt=belt, charm=charm, back=collar, head=head, hands=hands, feet=feet)
    out = {n: kinds[s](n) for n, s in relics.items()}
    out['altar_crystal'] = crystal()
    return out


# ---- a small renderer, to look at them without the game

def preview(parts, yaw=25, pitch=12, size=170, zoom=6.4):
    """Orthographic picture of a player that wears it."""
    joints = dict(HEAD=(0, 0, 0), BODY=(0, 0, 0), RIGHT_ARM=(-5, 2, 0), LEFT_ARM=(5, 2, 0), RIGHT_LEG=(-1.9, 12, 0), LEFT_LEG=(1.9, 12, 0))
    faces = []
    def quad(f, x, y, z, w, h, c, o):
        axis = {0: 1, 1: 1, 2: 2, 3: 2, 4: 0, 5: 0}[f]
        first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
        p = np.array([[x, y, z]] * 4, float)
        p[1:3, first] += w; p[2:4, second] += h
        n = np.zeros(3); n[axis] = 1 if f % 2 else -1
        faces.append((p + o, n, c))
    grey = 0x9A9AA6
    limbs = dict(BODY, LEFT_ARM=(-1, -2, -2, 3, 10, 2), LEFT_LEG=(-2, 0, -2, 2, 12, 2))
    for b, (x0, y0, z0, x1, y1, z1) in limbs.items():
        o = np.array(joints[b], float)
        for f in range(6):
            axis = {0: 1, 1: 1, 2: 2, 3: 2, 4: 0, 5: 0}[f]
            lo, hi = [x0, y0, z0], [x1, y1, z1]
            at = list(lo)
            if f % 2: at[axis] = hi[axis]
            first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
            quad(f, *at, hi[first] - lo[first], hi[second] - lo[second], grey, o)
    for p in parts:
        q, o = p['quads'], np.array(joints[p['bone']], float)
        for i in range(0, len(q), 8): quad(q[i], *(v / 8 for v in q[i + 1:i + 6]), q[i + 6], o)
    a, b = math.radians(yaw), math.radians(pitch)
    turn = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    turn = np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]]) @ turn
    img, depth = np.zeros((int(size * 1.9), size, 3)) + 44, np.full((int(size * 1.9), size), 1e9)
    # seen from the front: x of the model goes to the left of the picture
    for p, n, c in faces:
        n = turn @ n
        if n[2] >= 0: continue
        s = (turn @ p.T).T
        u, v, d = s[:, 0] * zoom + size / 2, (s[:, 1] + 10.5) * zoom + 12, s[:, 2]
        x0, x1, y0, y1 = int(max(0, u.min())), int(min(size - 1, u.max() + 1)), int(max(0, v.min())), int(min(img.shape[0] - 1, v.max() + 1))
        if x1 <= x0 or y1 <= y0: continue
        gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        e1, e2 = np.array([u[1] - u[0], v[1] - v[0]]), np.array([u[3] - u[0], v[3] - v[0]])
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6: continue
        px, py = gx + .5 - u[0], gy + .5 - v[0]
        k, l = (px * e2[1] - py * e2[0]) / det, (py * e1[0] - px * e1[1]) / det
        m = (k >= -.01) & (k <= 1.01) & (l >= -.01) & (l <= 1.01)
        z = d[0] + k * (d[1] - d[0]) + l * (d[3] - d[0])
        m &= z < depth[gy, gx]
        light = .62 + .38 * max(0, float(n @ np.array([-.35, -.75, -.56])))
        depth[gy[m], gx[m]] = z[m]
        img[gy[m], gx[m]] = np.array([c >> 16 & 255, c >> 8 & 255, c & 255]) * light
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
