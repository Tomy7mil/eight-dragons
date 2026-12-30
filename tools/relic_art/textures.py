"""Cloth of the capes, sprites of the effects, the screens and the altar."""
import math
import numpy as np
from PIL import Image
from scipy import ndimage as nd
import shapes
from shapes import *
from icons_a import flame, leaf, feather

RNG = np.random.default_rng(3)


# ---- capes: 48x60, twice: outside on the left, lining on the right

W, H = 48, 60
V, U = np.mgrid[0:H, 0:W]
U, V = U + .5, V + .5


class Cloth:
    def __init__(self, colors, hem=None):
        """hem: how many pixels of the lower edge are missing, for each column."""
        self.v = .48 + .1 * np.sin(U * .52 + np.sin(V * .07) * 1.2) * np.clip(V / 26, 0, 1) - .06 * (V / H) + (RNG.random((H, W)) - .5) * .06
        self.rgb = colors[self.index(self.v, colors)]
        self.on = V < H - (hem if hem is not None else np.zeros(W))

    @staticmethod
    def index(v, colors):
        return np.clip(np.round(v * (len(colors) - 1)), 0, len(colors) - 1).astype(int)

    def put(self, mask, colors, v=.5, fold=.7):
        v = np.broadcast_to(v, U.shape) + (self.v - .48) * fold
        self.rgb = np.where(mask[..., None], colors[self.index(v, colors)], self.rgb)
        return self

    def rows(self, colors, step, wide, kind='feather', start=0, end=H, every=None):
        """Overlapping rows of feathers or scales, the upper ones above. colors: one ramp or several."""
        colors = colors if isinstance(colors, list) else [colors]
        rows = list(range(int((end - start) / step) + 2))
        for r in reversed(rows):
            top = start + r * step - step * .6
            shift = (r % 2) * wide / 2
            k = np.floor((U + shift) / wide)
            x = (U + shift) / wide - k - .5
            length = step * (2.1 if kind == 'feather' else 1.7)
            y = (V - top) / length
            shape = (y > 0) & (y < 1 - (2 * np.abs(x)) ** (2 if kind == 'feather' else 2.4) * .4) & (V >= start)
            lit = .42 + .3 * y - .1 * np.abs(x) * 2
            if kind == 'feather': lit = lit - .16 * (np.abs(x) < .5 / wide) + .06 * (np.floor(V + np.abs(x) * wide) % 2)
            rim = shape & (y > .93 - (2 * np.abs(x)) ** 2 * .4)
            c = colors[(every(r) if every else r) % len(colors)]
            self.put(shape, c, lit)
            self.put(rim, c, .14)
        return self

    def edge(self, colors, width=2):
        d = nd.distance_transform_edt(np.pad(self.on, 1))[1:-1, 1:-1]
        return self.put(self.on & (d <= width) & (V > 3), colors, .55 + .2 * (d <= 1))

    def side(self):
        out = np.zeros((H, W, 4), np.uint8)
        out[..., :3] = np.clip(self.rgb, 0, 255)
        out[..., 3] = self.on * 255
        return out


def waves(n, deep):
    x = np.arange(W) + .5
    return deep * (.5 + .5 * np.cos(x / W * 2 * np.pi * n))


def rags(deep, seed):
    r = np.random.default_rng(seed)
    pts = np.sort(r.choice(np.arange(1, W - 1), 9, False))
    x = np.concatenate([[0], pts, [W - 1]])
    y = np.where(np.arange(len(x)) % 2 == 0, r.uniform(.55, 1, len(x)), r.uniform(0, .25, len(x))) * deep
    return np.interp(np.arange(W), x, y)


def line(p, q, w=.7):
    (x0, y0), (x1, y1) = p, q
    l = (x1 - x0) ** 2 + (y1 - y0) ** 2
    t = np.clip(((U - x0) * (x1 - x0) + (V - y0) * (y1 - y0)) / l, 0, 1)
    return np.hypot(U - x0 - t * (x1 - x0), V - y0 - t * (y1 - y0)) < w


def capes():
    out = {}
    def cape(name, front, lining): out[name] = Image.fromarray(np.concatenate([front.side(), lining.side()], 1), 'RGBA')
    teal, green, gold = ramp('0c3444', '14707c', '2cb0a4', '90ecc0'), ramp('144c1c', '2c8c34', '6ccc50', 'd0f490'), ramp('7a4a08', 'd49c18', 'ffdc50', 'fff8b8')
    hem = waves(6, 4)
    blend = [gold, gold, green, green, green, teal, teal, teal, ramp('0c1c48', '1c4494', '4484d8', 'a4d4fc')]
    cape('amphithere_cape', Cloth(green, hem).rows(blend, 6, 8, every=lambda r: min(r, 8)), Cloth(teal, hem))
    brown, white = ramp('3a2414', '74502c', 'b08850', 'e4c890'), ramp('5c6478', '98a4b4', 'd4dce4', 'ffffff')
    hem = waves(5, 5)
    cape('hippogryph_cape', Cloth(brown, hem).rows([brown, white, ramp('2c1c14', '54382a', '846048', 'b89478')], 7, 9.6), Cloth(LEATHER, hem))
    hem = rags(17, 5)
    c = ramp('06050c', '100c1a', '1e1830', '342a50', '5c4a8c')
    s = Cloth(c, hem)
    glow = np.clip((V + hem - 38) / 24, 0, 1)
    s.put((RNG.random((H, W)) < glow ** 2 * .5), PURPLE, .5).put(np.hypot((U - 24) / 1, V - 20) < 8, c, .75).put((np.hypot(U - 24, V - 20) < 8) & (np.hypot(U - 27, V - 18.4) > 6.4), PURPLE, .72)
    cape('shadow_cape', s, Cloth(PURPLE, hem))
    red = [ramp('2c0a10', '6c141c', 'ac2c28', 'e4684c'), ramp('3c0c10', '84201c', 'c43c30', 'f48c64')]
    hem = waves(7, 3)
    m = Cloth(red[0], hem).rows(red, 4.4, 6, 'scale')
    m.put((np.abs(U - 24) < 2.4 + V * .02) & (V % 5 < 4), BONE, .45 + (4 - V % 5) * .08).edge(GOLD, 2)
    cape('dragon_mantle', m, Cloth(ramp('2a0c08', '6a240c', 'b4501c', 'f0943c'), hem).edge(GOLD, 2))
    c, web = ramp('18101c', '2c2030', '46344a', '74607c'), ramp('9c94a8', 'dcd8e4', 'ffffff')
    hem = waves(4, 7)
    s = Cloth(c, hem)
    ends = [(-14, 44), (0, 66), (12, 70), (24, 72), (36, 70), (48, 66), (62, 44)]
    for e in ends: s.put(line((24, 8), e, .55), web, .6)
    for k in range(1, 8):
        for (ax, ay), (bx, by) in zip(ends, ends[1:]):
            t = (k / 7.5) ** 1.15
            p, q = (24 + (ax - 24) * t, 8 + (ay - 8) * t), (24 + (bx - 24) * t, 8 + (by - 8) * t)
            mid = ((p[0] + q[0]) / 2 + (24 - (p[0] + q[0]) / 2) * .12, (p[1] + q[1]) / 2 - 2.2 * t)
            s.put(line(p, mid, .5) | line(mid, q, .5), web, .5)
    for k in range(4):
        for d in (-1, 1): s.put(line((24, 21 + k * 1.5), (24 + d * (7 + k), 15 + k * 5), .7) | line((24 + d * (7 + k), 15 + k * 5), (24 + d * (9 + k * .6), 20 + k * 6), .6), BLACK, .1)
    s.put(np.hypot((U - 24) / 4, (V - 27) / 5) < 1, BLACK, .45).put(np.hypot(U - 24, V - 20.5) < 3, BLACK, .5).put((np.abs(U - 24) < np.abs(V - 27) * .8 + .5) & (np.abs(V - 27) < 3), RED, .65)
    cape('spider_cape', s, Cloth(ramp('2c0c14', '5c1c28', '943444', 'cc6470'), hem))
    fur = ramp('1c2418', '38482c', '5c7044', '8c9c68')
    hem = rags(9, 2)
    t = Cloth(fur, hem)
    t.v = t.v + (nd.gaussian_filter(RNG.random((H, W)), (2.4, .5)) - .5) * 1.7
    t.rgb = fur[Cloth.index(t.v, fur)]
    hide = ((U - 24) / (13 + 2.5 * np.sin(V * .4))) ** 2 + ((V - 30) / 17) ** 2 < 1
    t.put(hide, ramp('5c4a34', '8c7450', 'bca47c', 'e0d0a8'), .55, .5).put(nd.binary_dilation(hide) & ~hide, DARKLEATHER, .3)
    for y in (18, 25, 32, 39): t.put(line((21, y), (27, y + 2), .7), DARKLEATHER, .3)
    t.put(line((24, 15), (24, 44), .5), DARKLEATHER, .35)
    cape('troll_cape', t, Cloth(LEATHER, hem))
    metal = [ramp('2c1a10', '6c4424', 'b07c40', 'e8bc74', 'fff0c4'), ramp('202834', '4c5c70', '8498ac', 'c4d4e0', 'ffffff')]
    x = (np.arange(W) + .5) % 8 - 4
    hem = np.abs(x) * 1.7
    m = Cloth(metal[0], hem).rows(metal, 9, 8)
    cape('stymphalian_cape', m, Cloth(RED, hem))
    return out


# ---- effects

def grid(n):
    y, x = np.mgrid[0:n, 0:n]
    return (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1


def picture(r, g, b, a):
    x = np.stack([np.broadcast_to(np.asarray(v, float), a.shape) for v in (r, g, b, a)], -1)
    return Image.fromarray((np.clip(x, 0, 1) * 255).astype(np.uint8), 'RGBA')


def noise(n, scale, seed):
    r = np.random.default_rng(seed)
    out = np.zeros((n, n))
    for o in range(3):
        k = scale * 2 ** o
        g = r.random((k, k))
        out += nd.zoom(np.pad(g, ((0, 2), (0, 2)), 'wrap'), n / k, order=3, mode='grid-wrap')[:n, :n] / 2 ** o
    return (out - out.min()) / (out.max() - out.min())


def spirit(draw):
    i = Item()
    draw(i)
    return i.image(dark=.35)


def eyes(i, x, y, d=3, color='1a0a14'):
    for s in (-1, 1): i.dots(color, (x + s * d / 2, y), (x + s * d / 2, y + 1))
    for s in (-1, 1): i.dot(x + s * d / 2, y - 1, 'ffffff')


def effects():
    e = {}
    x, y = grid(64)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    one = np.ones_like(r)
    e['glow'] = picture(1, 1, 1, np.clip(1 - r, 0, 1) ** 2.2)
    e['beam'] = picture(1, 1, 1, np.clip(1 - np.abs(x), 0, 1) ** 1.8)
    e['spark'] = picture(1, 1, 1, np.clip(np.clip(1 - r * 2.6, 0, 1) ** 1.5 * 1.4 + np.clip(1 - np.abs(x) * 14 - np.abs(y) * 1.05, 0, 1) + np.clip(1 - np.abs(y) * 14 - np.abs(x) * 1.05, 0, 1), 0, 1))
    ring = np.exp(-((r - .82) / .05) ** 2) + .55 * np.clip((r - .3) / .5, 0, 1) ** 2 * (r < .82)
    e['ring'] = picture(1, 1, 1, ring * (.8 + .2 * np.sin(a * 24)) * (r < .98))
    n = noise(64, 4, 1)
    e['puff'] = picture(.75 + .25 * n, .75 + .25 * n, .75 + .25 * n, np.clip((1 - r) * 1.7 - n * .75, 0, 1) ** .9)
    # one tongue of fire, hotter at its base
    t = (1 - y) / 2
    sway = .16 * np.sin(t * 5) * t
    wide = np.clip(.62 * (1 - t) ** .75 * np.clip(t * 7, 0, 1) ** .5, 0, 1)
    f = np.clip(1 - np.abs(x - sway) / np.maximum(wide, .01), 0, 1)
    f = np.clip(f + (noise(64, 5, 2) - .5) * .35 * t, 0, 1) * (f > 0)
    e['flame'] = picture(1, .85 + .15 * f, .7 + .3 * f, np.clip(f * 2.2, 0, 1))
    fac = noise(64, 3, 3)
    # ice: long flat facets with bright seams, whiter towards the tip and along the edges
    seeds = np.random.default_rng(5).uniform(-1.1, 1.1, (11, 2))
    far = np.sort(np.stack([np.hypot((x - sx) * 2.1, (y - sy) * .8) for sx, sy in seeds]), 0)
    cell = np.argmin(np.stack([np.hypot((x - sx) * 2.1, (y - sy) * .8) for sx, sy in seeds]), 0)
    shade = np.random.default_rng(6).uniform(.25, .8, 11)[cell] - .12 * y
    shade = np.clip(np.maximum(shade, np.clip(1 - (far[1] - far[0]) * 9, 0, 1) * .95) + np.clip(np.abs(x) - .86, 0, 1) * 4, 0, 1)
    e['crystal'] = picture(.38 + .62 * shade, .68 + .32 * shade, .94 + .06 * shade, .8 + .2 * fac)
    w = np.abs(noise(64, 4, 5) - .5) * 2
    caustic = np.clip(1 - w * 3.2, 0, 1)
    e['water'] = picture(.62 + .38 * caustic, .85 + .15 * caustic, 1, .5 + .5 * caustic)
    v = noise(64, 6, 7)
    crack = np.clip(1 - np.abs(noise(64, 4, 8) - .5) * 24, 0, 1)
    q = np.round((.45 + .5 * v) * 8) / 8 * (1 - .5 * crack)
    e['rock'] = picture(q * .98, q * .82, q * .66, one)
    e['sigil'] = sigil()
    # clock of the hourglass
    c = np.clip(np.exp(-((r - .9) / .025) ** 2) + np.exp(-((r - .74) / .015) ** 2) * .8, 0, 1)
    tick = (np.abs((a / (np.pi / 6)) % 1 - .5) > .5 - .06 / np.maximum(r, .1) * .6) & (r > .76) & (r < .88)
    for ang, l, th in ((-np.pi / 2, .6, .035), (-.4, .42, .05)):
        u, v2 = x * np.cos(ang) + y * np.sin(ang), -x * np.sin(ang) + y * np.cos(ang)
        c = np.maximum(c, (u > -.08) & (u < l) & (np.abs(v2) < th * (1 - u / l * .6)))
    c = np.maximum(np.maximum(c, tick), r < .06)
    e['clock'] = picture(1, .92, .7, np.clip(c + .12 * (r < .9), 0, 1))

    def leaf_(i): i.part(leaf(3, 28, 34, -45, .36), LEAF, bevel=3); i.part(L([(3, 29), (26, 6)], .5), MOSS, base=.7, line=False)
    e['leaf'] = spirit(leaf_)
    def feather_(i): i.part(P(*(smooth([(16, 2), (10.6, 9), (10.4, 20), (15.4, 27)]) + smooth([(16.6, 27), (21.6, 20), (21.4, 9), (16, 2)]))), WHITE, bevel=2.4, tex=lambda X, Y: .12 * np.sin((Y + np.abs(X - 16)) * 2.2)); i.part(L([(16, 5), (16, 31)], .6), CREAM, base=.55, line=False)
    e['feather'] = spirit(feather_)
    def soul(i):
        i.part(P(*smooth([(16, 3), (8, 7), (6.6, 15), (9, 22), (7.4, 29), (13, 26), (16.4, 30), (19, 25.6), (24.4, 28), (23.4, 21), (25.4, 14), (23.4, 7), (16, 3)])), ramp('1a8a86', '3cd4bc', 'a4fce4', 'ffffff'), bevel=5, base=.55)
        for s in (-1, 1): i.part(E(16 + 3.6 * s, 13.6, 1.9, 2.6), ramp('02201e', '0a4644'), line=False)
        i.part(E(16, 20, 1.7, 2.2), ramp('02201e', '0a4644'), line=False)
    e['soul'] = spirit(soul)
    def sword(i):
        i.part(P((16, .6), (19, 5), (18.6, 21), (13.4, 21), (13, 5)), ramp('1c4c7c', '3c94cc', '90e0fc', 'ffffff'), bevel=2.4, tex=lambda X, Y: .18 * (X < 16))
        i.part(P((7, 20), (25, 20), (23.6, 23.4), (8.4, 23.4)), ramp('0a1424', '3c6488', '74a4c4', 'c8ecf8'), bevel=1.3); i.part(R(14.6, 23, 17.4, 29), BLACK, bevel=1.2); i.gem(E(16, 29.4, 2.1), ICE)
    e['sword'] = spirit(sword)
    def note(i): i.part(E(9, 25, 5, 3.8, -20) | E(23, 22, 5, 3.8, -20) | L([(13.2, 24), (13.2, 6)], 1.1) | L([(27.2, 21), (27.2, 3)], 1.1) | P((12, 5), (28.4, 2), (28.4, 7.4), (12, 10.4)), PINK, bevel=2, base=.6)
    e['note'] = spirit(note)
    def wing(i):
        i.part(P(*smooth([(2, 24), (10, 6), (24, 2), (30, 8), (27, 17), (15, 25), (2, 24)])), ramp('b088d0', 'e4c4f4', 'ffffff'), bevel=3, base=.6)
        i.part(P(*smooth([(2, 24), (14, 22), (24, 21), (24, 28), (14, 30), (2, 24)])), ramp('b088d0', 'e4c4f4', 'ffffff'), bevel=2, base=.55)
        for p in ([(3, 23), (14, 12), (26, 8)], [(3, 24), (14, 19), (24, 14)]): i.part(L(p, .4), PURPLE, base=.7, line=False)
    e['wing'] = spirit(wing)
    def gem(i): i.gem(P((16, 1), (26, 12), (16, 31), (6, 12)), ramp('606070', 'a0a0b4', 'dcdcec', 'ffffff')); i.part(L([(7, 12), (25, 12)], .5), WHITE, base=.9, line=False)
    e['gem'] = spirit(gem)
    def pixie(i):
        i.part(P(*smooth([(16, 14), (22, 22), (23, 28), (16, 27), (9, 28), (10, 22), (16, 14)])), PINK, bevel=2.4, base=.6)
        i.part(L([(12, 18), (8, 22)], 1) | L([(20, 18), (24, 22)], 1) | L([(14, 27), (14, 31)], 1) | L([(18, 27), (18, 31)], 1), SKIN, base=.7)
        i.part(E(16, 10, 6.4), SKIN, bevel=4, base=.66)
        i.part((E(16, 8, 7.4, 6) & ~E(16.4, 12.4, 5.6, 5)) | E(22, 4, 2.6) | E(10, 4, 2.6), GOLD, bevel=2, base=.55)
        eyes(i, 16, 11, 5)
    e['pixie'] = spirit(pixie)

    def fire(i):
        i.part(flame(16, 29, 3.9, -1, .95), FIRE, bevel=4, base=.5); i.part(flame(16, 29, 2.3, 0), ramp('ffa62c', 'fff2a0', 'ffffff'), bevel=3, base=.55, line=False); eyes(i, 16, 21, 6, '5a1404')
    def ice(i):
        for k in range(6): i.gem(P(*turn([(4, -2), (11, -2.6), (15, 0), (11, 2.6), (4, 2)], 16, 16, k * 60 - 90)), ICE)
        i.part(E(16, 16, 7.4), ICE, bevel=4, base=.68); eyes(i, 16, 16, 6, '123258')
    def lightning(i):
        i.part(star(16, 16, 15.4, .56, 7, f_), BOLT, bevel=2, base=.55); i.part(E(16, 16, 7.6), BOLT, bevel=5, base=.72); eyes(i, 16, 16, 6, '200a4a')
    f_ = -90
    def water(i):
        i.part(P(*smooth([(16, 1.6), (9, 13), (6.6, 20), (9.6, 27.4), (16, 30), (22.4, 27.4), (25.4, 20), (23, 13), (16, 1.6)])), AQUA, bevel=6, base=.58); i.part(L([(5, 19), (1.6, 16.4)], 1.6, .5) | L([(27, 19), (30.4, 16.4)], 1.6, .5), AQUA, base=.7); eyes(i, 16, 20, 6, '061c48'); i.dots('ffffff', (11, 13), (11, 14), (12, 11))
    def plant(i):
        i.part(leaf(16, 10, 13, -150, .36) | leaf(16, 10, 13, -30, .36), LEAF, base=.55); i.part(E(16, 20, 9.4, 9), LEAF, bevel=6, base=.5)
        for k in range(5): i.part(E(16 + 3 * math.cos(k * 1.257 - 1.57), 7 + 3 * math.sin(k * 1.257 - 1.57), 2.4), PINK, bevel=1.4, base=.65)
        i.part(E(16, 7, 1.7), AMBER, base=.75); eyes(i, 16, 20, 7, '0c2a10')
    def earth(i):
        i.part(P((8, 8), (16, 4), (25, 8), (29, 18), (25, 28), (8, 28), (3, 18)), ROCK, bevel=4, noise=.16); i.gem(P((13, 10), (15, 1), (19, 9)), AMBER); i.part(E(4, 25, 3) | E(28, 25, 3), ROCK, noise=.1)
        for s in (-1, 1): i.part(E(16 + 4.6 * s, 17, 2.4), AMBER, base=.75, line=False)
        i.part(L([(11, 23), (16, 24.4), (21, 23)], .5), ROCK, base=.1, line=False)
    def wind(i):
        i.part(L([(5, 24), (13, 29), (24, 26), (28, 17), (24, 8), (14, 5), (7, 10), (8, 18), (15, 21), (20, 17)], 4.4, 2), AIR, bevel=3, base=.6); eyes(i, 16, 14, 6, '2c5868')
    for n, d in dict(fire=fire, ice=ice, lightning=lightning, water=water, plant=plant, earth=earth, wind=wind).items(): e['spirit_' + n] = spirit(d)
    return e


def sigil(n=128, sides=7):
    x, y = grid(n)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    v = np.exp(-((r - .95) / .016) ** 2) + np.exp(-((r - .74) / .012) ** 2) + np.exp(-((r - .3) / .016) ** 2)
    p = [(math.cos(k * 2 * math.pi / sides - math.pi / 2) * .74, math.sin(k * 2 * math.pi / sides - math.pi / 2) * .74) for k in range(sides)]
    def seg(p, q, w):
        dx, dy = q[0] - p[0], q[1] - p[1]
        t = np.clip(((x - p[0]) * dx + (y - p[1]) * dy) / (dx * dx + dy * dy), 0, 1)
        return np.exp(-(np.hypot(x - p[0] - t * dx, y - p[1] - t * dy) / w) ** 2)
    for k in range(sides): v = v + seg(p[k], p[(k + 3) % sides], .012)
    # letters between the outer circles
    rng = np.random.default_rng(5)
    for k in range(18):
        b = k / 18 * 2 * math.pi
        c, s = math.cos(b), math.sin(b)
        pts = [(c * (.845 + u) - s * w, s * (.845 + u) + c * w) for u, w in rng.choice([-.055, 0, .055], (4, 2))]
        for q0, q1 in zip(pts, pts[1:]):
            if q0 != q1: v = v + seg(q0, q1, .012)
    halo = nd.gaussian_filter(np.clip(v, 0, 1), n / 40) * .8
    return picture(1, 1, 1, np.clip(v + halo, 0, 1))


# ---- screens

def panel(d, x0, y0, x1, y1, fill, lightc, darkc, inset=False):
    d.rectangle([x0, y0, x1, y1], fill=fill)
    a, b = (darkc, lightc) if inset else (lightc, darkc)
    d.line([x0, y1, x0, y0, x1, y0], fill=a); d.line([x1, y0 + 1, x1, y1, x0 + 1, y1], fill=b)


def screens():
    from PIL import ImageDraw
    g = {}
    im = Image.new('RGBA', (256, 256)); w, h = 222, 210
    # carved stone of the night with golden corners
    n = noise(256, 16, 4)
    base = np.array([42, 34, 60]) + (n[..., None] - .5) * 16
    px = np.zeros((256, 256, 4), np.uint8); px[:h, :w, :3] = np.clip(base[:h, :w], 0, 255); px[:h, :w, 3] = 255
    im = Image.fromarray(px, 'RGBA'); d = ImageDraw.Draw(im)
    gold, bright, deep, shadow = (168, 122, 44), (244, 208, 112), (92, 60, 24), (14, 10, 24)
    d.rectangle([0, 0, w - 1, h - 1], outline=shadow); d.rectangle([1, 1, w - 2, h - 2], outline=gold); d.rectangle([2, 2, w - 3, h - 3], outline=deep); d.line([1, 1, w - 2, 1], fill=bright); d.line([1, 1, 1, h - 2], fill=bright)
    for cx, cy, sx, sy in ((0, 0, 1, 1), (w - 1, 0, -1, 1), (0, h - 1, 1, -1), (w - 1, h - 1, -1, -1)):
        for k in range(9):
            for j in range(9 - k): d.point([cx + sx * k, cy + sy * j], fill=bright if k + j == 8 else gold if (k + j) % 3 else deep)
        d.point([cx, cy], fill=(0, 0, 0, 0))
    def inset(x0, y0, x1, y1, c=(24, 18, 38)): panel(d, x0, y0, x1, y1, c, (98, 82, 130), shadow, True)
    inset(9, 17, 95, 88, (18, 13, 32))
    for k in range(400):
        x, y = RNG.integers(11, 94), RNG.integers(19, 87); dist = math.hypot(x - 52, y - 53)
        if dist > 30: im.putpixel((x, y), (34, 26, 56, 255))
    for k in range(26): im.putpixel((int(RNG.integers(11, 94)), int(RNG.integers(19, 87))), (150, 130, 210, 255))
    inset(99, 17, 213, 95)
    def slot(x, y, special=False):
        if special: d.rectangle([x - 2, y - 2, x + 17, y + 17], outline=gold); d.line([x - 2, y - 2, x + 17, y - 2], fill=bright)
        panel(d, x - 1, y - 1, x + 16, y + 16, (58, 48, 82) if not special else (34, 26, 52), (118, 100, 152), (12, 8, 22), True)
    for r in range(3):
        for c in range(9): slot(30 + c * 18, 127 + r * 18)
    for c in range(9): slot(30 + c * 18, 185)
    slot(44, 45, True); slot(17, 90, True); slot(71, 90, True)
    d.line([39, 98, 66, 98], fill=gold); d.line([39, 99, 66, 99], fill=deep); d.polygon([(52, 94), (57, 98), (52, 103), (47, 98)], fill=bright, outline=deep)
    g['altar'] = im
    x, y = grid(64); r, a = np.hypot(x, y), np.arctan2(y, x)
    s = np.asarray(sigil(128)).copy(); g['altar_circle'] = Image.fromarray(s, 'RGBA')
    b = Image.new('RGBA', (64, 64)); d = ImageDraw.Draw(b)
    for k, (f, l, o) in enumerate((((86, 60, 118), (142, 108, 184), (244, 208, 112)), ((116, 82, 158), (186, 150, 232), (255, 240, 176)), ((44, 38, 56), (62, 54, 76), (86, 78, 98)))):
        t = k * 18; d.rectangle([0, t, 36, t + 17], fill=o); d.rectangle([1, t + 1, 35, t + 16], fill=f); d.line([1, t + 1, 35, t + 1], fill=l); d.line([1, t + 16, 35, t + 16], fill=tuple(v * 6 // 10 for v in f))
        for q in ((0, t), (36, t), (0, t + 17), (36, t + 17)): b.putpixel(q, (0, 0, 0, 0))
    g['altar_buttons'] = b
    for name, c1, c2 in (('hud_slot', (74, 62, 100), (30, 24, 46)), ('hud_chosen', (244, 208, 112), (46, 34, 64))):
        X, Y = grid(52); m = np.maximum(np.maximum(np.abs(X), np.abs(Y)), (np.abs(X) + np.abs(Y)) * .62)
        p = np.zeros((52, 52, 4), np.uint8); inside = m < .985; p[inside] = (10, 6, 20, 235)
        rim = (m < .95) & (m > .83); p[rim] = (*c1, 255); p[rim & (X + Y > .3)] = (*(v * 6 // 10 for v in c1), 255); p[m <= .83] = (*c2, 205)
        g[name] = Image.fromarray(p, 'RGBA')
    x, y = grid(256); r = np.hypot(x, y)
    disc = np.clip(1 - np.abs(r - .72) / .27, 0, 1) ** .4 * .74
    s = np.asarray(sigil(256))[..., 3] / 255.
    band = (np.abs(r - .97) < .012) | (np.abs(r - .46) < .012)
    al = np.clip(np.maximum(np.where((r > .45) & (r < .98), .62, np.where(r <= .45, .74, 0)), s * .5 + band * .9), 0, 1) * (r < .99)
    k = np.clip(s * .45 + band, 0, 1)
    g['wheel'] = picture(.07 + .75 * k, .045 + .6 * k, .13 + .35 * k, al)
    return g


# ---- the altar

def altar():
    t = {}
    n = noise(32, 6, 9)
    def stone(a, light=1.0):
        v = np.clip(.42 + (n - .5) * .3 + a, 0, 1) * light
        return shapes.ramp('14101e', '2c2440', '4c4066', '7a6c98', 'b4a8cc')[np.clip(np.round(v * 6), 0, 6).astype(int)]
    y, x = np.mgrid[0:32, 0:32]
    def save(name, rgb): t[name] = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.full((32, 32), 255)]).astype(np.uint8), 'RGBA')
    joint = ((y % 11) == 0) | ((x + (y // 11 % 2) * 8) % 16 == 0)
    lit = ((y % 11) == 1)
    save('altar_stone', stone(-.26 * joint + .12 * lit))
    r = np.hypot(x - 15.5, y - 15.5)
    top = stone(-.2 * (np.abs(r - 12) < .8) - .2 * (np.abs(r - 6) < .7) + .08 * (r < 6))
    ang = np.arctan2(y - 15.5, x - 15.5)
    runes = (np.abs(r - 9) < 1.6) & (np.sin(ang * 9) > .55)
    top[runes] = GOLD[4]
    save('altar_top', top)
    gold = GOLD[np.clip(np.round((.55 + (n - .5) * .35 + .16 * np.sin((x + y) * .8)) * 6), 0, 6).astype(int)]
    save('altar_gold', gold)
    return t
