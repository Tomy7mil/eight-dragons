"""Rings, bracelets and necklaces. Every function draws one frame; f goes from 0 to 1 for the animated ones."""
import math
from shapes import *


def band(i, colors, x=16, y=20, r=9.2, w=2.7, ry=None, tex=None):
    """The hoop of a ring, seen a bit from above: the far side is thinner and darker."""
    ry = r * .92 if ry is None else ry
    outer, hole = E(x, y, r, ry), E(x, y - .3, r - w, ry - w * 1.08)
    i.part(outer & ~hole, colors, bevel=w * .62, tex=tex, base=.5)
    i.tint(ring(x, y - .3, r - w + 1, 1, ry - w * 1.08 + 1) & (YY < y - ry * .35), '100818', .35)
    return i


def flame(x, y, s=1, lean=0, w=1):
    return P(*smooth([(x - 2.4 * s * w, y), (x - 2.1 * s * w, y - 2.6 * s), (x + lean * s - .4 * s, y - 6.4 * s), (x + .7 * s * w, y - 3.7 * s), (x + 1.9 * s * w + lean * .3, y - 4.4 * s), (x + 2.4 * s * w, y - 1.6 * s), (x + 1.6 * s * w, y)]))


def leaf(x, y, l, a, w=.42):
    return P(*turn(smooth([(0, 0), (l * .35, -l * w), (l, 0)]) + smooth([(l, 0), (l * .35, l * w), (0, 0)]), x, y, a))


def feather(i, x, y, l, a, colors, w=.24, quill=True):
    i.part(P(*turn(smooth([(0, 0), (l * .3, -l * w), (l * .75, -l * w * .9), (l, 0)]) + smooth([(l, 0), (l * .7, l * w), (l * .25, l * w * .8), (0, 0)]), x, y, a)), colors, bevel=1.4,
           tex=lambda X, Y: ((np.floor(((X - x) * math.cos(math.radians(a - 40)) + (Y - y) * math.sin(math.radians(a - 40))) * .9) % 2) - .5) * .16)
    if quill: i.part(L(turn([(-l * .16, 0), (l * .85, 0)], x, y, a), .32), CREAM, bevel=.5, base=.7, line=False)
    return i


# ---- rings

def fire_ring(i, f):
    band(i, ramp('2c0e08', '7a2c0c', 'c8641c', 'f4a83c', 'ffe49a'))
    for k, (x, y, s, lean) in enumerate([(8.6, 13.4, .95, -2), (23.4, 13.4, .95, 2), (12, 11.6, 1.25, -1), (20.2, 11.6, 1.25, 1)]):
        i.part(flame(x, y, s * (1 + .13 * math.sin(f * 6.28 + k * 1.9)), lean + math.sin(f * 6.28 + k)), FIRE, base=.5)
    i.part(flame(16, 13.6, 1.75 + .12 * math.sin(f * 6.28), .5 * math.sin(f * 6.28), .95), FIRE, base=.62)
    i.part(flame(16.2, 13, .9, 0), ramp('ffa62c', 'fff2a0', 'ffffff'), base=.7, line=False)


def ice_ring(i, f):
    band(i, SILVER)
    for x, y, h, a in [(10, 13, 7, -34), (22, 13, 7, 34), (12.8, 12.4, 9, -16), (19.2, 12.4, 9, 16), (16, 13.4, 12, 0)]:
        i.gem(P(*turn([(-1.9, 0), (-2.1, -h * .62), (0, -h), (2.1, -h * .62), (1.9, 0)], x, y, a)), ICE)
    i.part(P((8, 12), (24, 12), (21.5, 15), (10.5, 15)), SILVER, bevel=1)


def lightning_ring(i, f):
    pts = [(16 + 9.4 * math.cos(math.radians(a)) * (1 if k % 2 else .84), 20 + 8.8 * math.sin(math.radians(a)) * (1 if k % 2 else .84)) for k, a in enumerate(range(-60, 241, 20))]
    i.part(L(pts, 1.45, curved=False), ramp('201438', '4c3a78', '8a78b8', 'c8bce8', 'ffffff'), bevel=1.2)
    bolt = P((18.5, 1.5), (10.5, 10.5), (14.8, 10.5), (12, 18.5), (22, 8.2), (17.2, 8.2), (21.5, 1.5))
    i.part(bolt, BOLT if f < .5 else ramp('4c1c9c', 'b88cff', 'f6ecff', 'ffffff'), base=.62)
    if f >= .5: i.dots('f6ecff', (7, 8), (25, 6), (24, 13), (8, 14))


def water_ring(i, f):
    band(i, ramp('0a2448', '1c5890', '4c9cc8', 'a4dcec', 'ffffff'))
    i.part(P(*smooth([(6, 14), (7, 7), (13, 2.6), (20, 3.6), (23.5, 8), (21, 11.5), (17.5, 10.8), (18.6, 8), (15.5, 7), (12.6, 9.4), (14, 13), (19, 15), (25.6, 13.5), (22, 17), (12, 17)])), AQUA, bevel=2, tex=lambda X, Y: .12 * np.sin((X + Y) * 1.3 + f * 6.28))
    i.dots('ffffff', (9, 6), (12, 4), (13, 3), (17, 3), (21, 5), (8, 8))
    i.gem(E(20, 12.6, 2.1), WHITE)


def plant_ring(i, f):
    i.part(L([(16 + 8 * math.cos(a) + .8 * math.sin(a * 5), 20 + 7.6 * math.sin(a) + .8 * math.cos(a * 5)) for a in np.linspace(-1.2, 4.4, 26)], 1.3), ramp('20140a', '46301a', '7a5a2c', 'a88c4c'), bevel=1.1)
    i.part(L([(16 + 7.8 * math.cos(a) - .9 * math.sin(a * 5), 20 + 7.4 * math.sin(a) - .9 * math.cos(a * 5)) for a in np.linspace(-1.2, 4.4, 26)], .75), LEAF, bevel=.9, base=.6)
    for x, y, l, a in [(9, 13, 6.5, -150), (23, 13, 6.5, -30), (24, 21, 5, 10), (7.6, 21, 5, 170)]: i.part(leaf(x, y, l, a), LEAF, base=.55)
    for k in range(5): i.part(E(16 + 3.4 * math.cos(k * 1.257 - 1.57), 8.6 + 3.4 * math.sin(k * 1.257 - 1.57), 2.5), PINK, bevel=1.6, base=.62)
    i.part(E(16, 8.6, 1.9), AMBER, base=.7)


def earth_ring(i, f):
    i.part(P((8, 13), (24, 13), (26.5, 18), (25, 26), (20, 29.5), (12, 29.5), (7, 26), (5.5, 18)) & ~P((12, 17), (20, 17), (21.5, 21), (19, 25.4), (13, 25.4), (10.5, 21)), ROCK, bevel=1.8, noise=.18)
    i.tint(L([(8, 20), (9, 23), (11, 26)], .35), '2a1c10', .7)
    i.tint(L([(23, 25), (22.8, 21), (24.5, 18)], .35), '2a1c10', .7)
    for x, y, h, a, c in [(11, 14, 6.5, -24, AMBER), (21, 14, 6.5, 24, AMBER), (16, 14.8, 11, 0, AMBER)]:
        i.gem(P(*turn([(-2.8, 0), (-3, -h * .55), (-1, -h), (1.4, -h * .92), (3, -h * .5), (2.6, 0)], x, y, a)), c)
    i.part(P((8, 13.2), (24, 13.2), (23, 16.4), (9, 16.4)), ROCK, bevel=1, noise=.15)


def wind_ring(i, f):
    i.part(L([(16 + (9 - k * .05) * math.cos(a), 20.6 + 8 * math.sin(a)) for k, a in enumerate(np.linspace(-.35, 4.9, 24))], 1.5, .5), SILVER, bevel=1.2)
    i.part(L([(9, 14.5), (8, 8), (13, 3.4), (19, 4.4), (20.5, 8.6), (17, 10.6), (14.6, 8.6)], 1.7, .6), AIR, base=.6)
    i.part(L([(13, 14.5), (20, 14.6), (25.6, 11.8), (26.4, 7.4), (23.6, 6.2)], 1.4, .5), AIR, base=.55)
    a = f * 6.28
    i.dots('ffffff', (16 + 11 * math.cos(a), 12 + 8 * math.sin(a)), (16 + 11 * math.cos(a + 3), 12 + 8 * math.sin(a + 3)))


def blood_ring(i, f):
    band(i, BLACK)
    for s in (-1, 1): i.part(L([(16 + 6.4 * s, 13), (16 + 6.2 * s, 8.4), (16 + 3.2 * s, 4.6)], 1.3, .45), BLACK, bevel=1, base=.6)
    i.gem(P(*smooth([(16, 2), (12.6, 7.6), (11.8, 11), (13.4, 14.2), (16, 15.2), (18.6, 14.2), (20.2, 11), (19.4, 7.6), (16, 2)])), BLOOD)
    i.part(E(16, 28.6, 1.3, 1.9), BLOOD, base=.6)


def magnet_ring(i, f):
    band(i, IRON, y=21, r=8.4)
    i.part(L([(9.5, 3.4), (9.2, 8.6), (11.4, 12.6), (16, 14.2), (20.6, 12.6), (22.8, 8.6), (22.5, 3.4)], 2.6), RED, bevel=2.2)
    for x in (9.5, 22.5): i.part(R(x - 2.8, 1.6, x + 2.8, 4.8), WHITE, bevel=1.2)
    if f >= .5: i.dots('ffe67a', (15, 3), (16, 5), (17, 3), (16, 2))
    else: i.dots('ffe67a', (14, 4), (15, 5), (17, 4), (18, 3))


def greed_ring(i, f):
    band(i, GOLD, w=3.6, r=10)
    i.part(R(9.4, 7.4, 22.6, 14.6), GOLD, bevel=1.8)
    i.gem(R(11.6, 4.2, 20.4, 12.4), GREEN)
    i.part(P((8.4, 13), (23.6, 13), (21.6, 16), (10.4, 16)), GOLD, bevel=1)
    for x, y in ((8.6, 20), (23.4, 20), (11.4, 26), (20.6, 26)): i.part(E(x, y, 1.35), RED, base=.6)


def mana_ring(i, f):
    band(i, SILVER, y=22, r=7.8, w=2.3)
    d = math.sin(f * 6.28) * .8
    i.gem(star(16, 8.6 + d, 7.6, .4, 4), BLUE)
    i.dots('ffffff', (16, 8 + d), (15, 8 + d), (16, 7 + d))
    i.dots('78a0fc', (8, 4 + 2 * d), (24, 4 - 2 * d), (7, 13 - d), (25, 13 + d))


def echo_ring(i, f):
    for k in range(3):
        i.part(ring(10 + k * 6, 22 - k * 6, 8.4 - k * .6, 2), [ramp('2a1250', '5a2ca0', '9a6ae0', 'd8b8ff'), PURPLE, ramp('4a1a78', 'b468e8', 'f0c8ff', 'ffffff')][k], bevel=1, base=.5 + k * .06)
    i.gem(E(22, 10, 2.2 + .5 * math.sin(f * 6.28)), PINK)


def twin_seal(i, f):
    i.part(ring(11.6, 19.6, 8.4, 2.6), STEEL, bevel=1.4)
    b = ring(20.4, 19.6, 8.4, 2.6)
    i.part(b & (YY < 20), RED, bevel=1.4)
    i.part(b & (YY >= 20) & ~ring(11.6, 19.6, 8.4, 2.6), RED, bevel=1.4)
    for s, c in ((-1, SILVER), (1, SILVER)):
        i.part(L([(16 - 5 * s, 13.6), (16 + 5.6 * s, 2.4)], 1.15, .5), c, bevel=1, base=.65)
        i.part(L([(16 - 5.8 * s, 9.6), (16 - 1.4 * s, 13.6)], .8), GOLD, bevel=.8)


def titan_seal(i, f):
    band(i, BRONZE, y=21, r=10, w=4)
    i.part(P((6, 5), (26, 5), (27.4, 9), (25, 14.5), (7, 14.5), (4.6, 9)), BRONZE, bevel=2.2)
    i.part(P((9, 6.6), (23, 6.6), (24, 9), (22.4, 12.6), (9.6, 12.6), (8, 9)), ramp('1c0e06', '3c2210', '5e3a18'), bevel=.8, line=False)
    i.part(R(10.4, 7.4, 21.6, 10) | R(14.8, 7.4, 17.2, 12.4), GOLD, bevel=.8, base=.65, line=False)
    i.dots('fff6b8', (7, 6), (24, 6))


def hawk_ring(i, f):
    band(i, SILVER, y=22, r=8, w=2.3)
    for s in (-1, 1):
        for k in range(4): feather(i, 16 + 2 * s, 12 + k * .6, 12.6 - k * 2.2, (-52 + k * 22) if s > 0 else (-128 - k * 22), BRONZE if k % 2 else ramp('3a2010', '7a4a24', 'c08a4c', 'f0cf90'), .2, False)
    i.part(P(*smooth([(12.6, 12), (13, 7), (16, 5), (19, 7), (19.4, 12), (16, 16), (12.6, 12)])), CREAM, bevel=2)
    i.part(P((14.4, 10.6), (17.6, 10.6), (16, 15)), AMBER, bevel=.8)
    i.dots('1c0e06', (14, 9), (18, 9))


def shadow_ring(i, f):
    band(i, BLACK, y=21, r=9)
    i.part(E(16, 8.6, 6.6) & ~E(18.6, 7, 5), PURPLE, bevel=1.6, base=.55)
    i.gem(E(18.4, 8.4, 2), ramp('3a0c5c', 'b43cf0', 'ffd8ff'))
    for k in range(3):
        a = f * 6.28 + k * 2.1
        i.part(L([(7 + k * 9, 14 - math.sin(a)), (6 + k * 9 + math.sin(a), 11), (7.4 + k * 9, 8 + math.sin(a))], .9, .2), ramp('191722', '4a2a78', '7a4ab8'), base=.6)


def rider_ring(i, f):
    pts = [(16 + 8.4 * math.cos(a), 19 + 8 * math.sin(a)) for a in np.linspace(-.9, 4.7, 26)]
    i.part(L(pts, 2.4, .7), ramp('10261c', '1e5238', '3a8c58', '7cc88a', 'd8f6c8'), bevel=2, tex=lambda X, Y: ((np.floor((np.arctan2(Y - 19, X - 16)) * 4.2) % 2) - .5) * .18)
    for a in np.linspace(-.5, 3.4, 7): i.part(P(*turn([(-1.1, 0), (1.1, 0), (0, -2.6)], 16 + 10 * math.cos(a), 19 + 9.6 * math.sin(a), math.degrees(a) + 90)), GOLD, bevel=.8)
    head = [(-4.6, 2), (-5, -1.6), (-2, -3.6), (2.4, -3.2), (5.4, -1), (7.6, .8), (6.8, 2.8), (1, 3.4)]
    i.part(P(*turn(head, 19, 9.6, -8)), ramp('10261c', '1e5238', '3a8c58', '7cc88a', 'd8f6c8'), bevel=2)
    i.part(L([(16.4, 7), (12.6, 4.6), (9.4, 4.8)], 1.1, .3), BONE, base=.6)
    i.part(L([(18, 6.2), (15.6, 2.8), (12.6, 1.8)], 1.1, .3), BONE, base=.6)
    i.dots('ffd23c', (20, 8), (21, 8)); i.dot(21, 9, '1a0a04')


def void_ring(i, f):
    a0 = f * 360
    i.part(E(16, 10, 8.4), ramp('2c0f58', '6a2cb8', 'd89cff'), bevel=1, tex=lambda X, Y: .3 * np.sin(np.arctan2(Y - 10, X - 16) * 3 + np.hypot(X - 16, Y - 10) * .9 - math.radians(a0)))
    i.part(E(16, 10, 4.8), ramp('000000', '050210', '12062c'), bevel=3, line=False)
    i.part(ring(16, 10, 5.4, .8), ramp('d89cff', 'ffffff'), bevel=.4, base=.7, line=False)
    for s, e in ((20, 62), (75, 118), (130, 164)):
        i.part(L([(16 + 9 * math.cos(math.radians(a)), 20 + 8.6 * math.sin(math.radians(a))) for a in range(s, e, 6)], 1.7), BLACK, bevel=1.4, base=.6)
    i.dots('d89cff', (7 + 2 * math.cos(math.radians(a0)), 3), (26, 4 + 2 * math.sin(math.radians(a0))), (6, 17), (26, 17))


# ---- bracelets: a wide hoop that lies down, open to the front

def cuff(i, colors, x=16, y=17, rx=12.4, ry=8.2, h=6.5, tex=None, inside=None, base=.5):
    back = E(x, y - h / 2, rx, ry * .72) & ~E(x, y - h / 2 + .4, rx - 2, ry * .72 - 1.6)
    hole = E(x, y - h / 2, rx - 1.6, ry * .72 - 1.4)
    i.part(E(x, y - h / 2, rx, ry * .72) | (R(x - rx, y - h / 2, x + rx, y + h / 2) | E(x, y + h / 2, rx, ry * .72)), colors, bevel=2.6, tex=tex, base=base)
    i.part(hole, inside if inside is not None else ramp('0c0810', '1c1424', '30243c'), bevel=1.5, line=False, light=-1, base=.35)
    return i


def fire_bracelet(i, f):
    cuff(i, IRON, h=8)
    for x, y in ((7, 17.4), (12, 20.8), (20, 20.8), (25, 17.4)):
        i.part(R(x - 1.5, y - 3.4, x + 1.5, y + 3.4), FIRE, bevel=1, base=.5 + .12 * math.sin(f * 6.28 + x), line=False)
    i.part(R(4.6, 12.6, 27.4, 13.8) & (YY > 13), COPPER, bevel=.6, line=False)
    i.part(P((13.4, 14.6), (18.6, 14.6), (20.6, 21), (16, 27.6), (11.4, 21)), IRON, bevel=1.4)
    i.part(flame(16, 24.6, 1.25 + .1 * math.sin(f * 6.28)), FIRE, base=.62)


def ice_bracelet(i, f):
    cuff(i, ICE, h=6.5, base=.5)
    for x, y, l, a in [(5, 19, 6, 118), (9.4, 21.5, 7.6, 104), (14, 23, 9, 94), (18.6, 23, 8, 84), (23, 21.4, 7, 74), (27, 18.6, 5.6, 60)]:
        i.gem(P(*turn([(0, -1.5), (l * .6, -1.2), (l, 0), (l * .6, 1.2), (0, 1.5)], x, y, a)), ICE)
    i.part(L([(4, 15), (10, 19.4), (16, 20.6), (22, 19.4), (28, 15)], .8), WHITE, base=.75, line=False)


def lightning_bracelet(i, f):
    cuff(i, BLACK, h=7)
    pts = [(4.4, 14), (7.6, 18.6), (9.4, 16.6), (12.8, 21.4), (15, 17.6), (17.8, 22), (20, 17.6), (23, 20), (24.8, 16), (27.8, 17)]
    i.part(L(pts, 1, curved=False), BOLT, base=.72 if f < .5 else .95)
    for x in (5.4, 26.6): i.part(E(x, 10, 2.5), COPPER, bevel=1.4); i.gem(E(x, 10, 1.4), BOLT)
    if f >= .5: i.part(L([(8, 9), (12, 6), (14.6, 8.6), (18, 5), (20.4, 8), (24, 9)], .5, curved=False), ramp('b88cff', 'ffffff'), base=.8)


def water_bracelet(i, f):
    cuff(i, AQUA, h=6, base=.52, tex=lambda X, Y: .13 * np.sin(X * .9 + Y * .5 + f * 6.28))
    for x, y, r in ((6.4, 19, 2.6), (11.4, 22, 3.2), (17.4, 22.6, 4), (23.6, 20.4, 2.8), (27, 15.8, 1.8)):
        i.part(E(x, y, r), ramp('1c80d0', '50c4ec', 'a8ecf8', 'ffffff'), bevel=r, base=.52)
        i.dot(x - r * .4, y - r * .5, 'ffffff')
    i.part(E(14 + math.sin(f * 6.28), 6 - f * 2, 1.4), ramp('50c4ec', 'ffffff'))


def plant_bracelet(i, f):
    i.part(ring(16, 16, 12, 2.4, 9.6), WOOD, bevel=1.2, tex=lambda X, Y: .16 * np.sin(np.arctan2(Y - 16, X - 16) * 14 + np.hypot(X - 16, Y - 16) * 2.4))
    for k, a in enumerate(range(0, 360, 40)):
        x, y = 16 + 11 * math.cos(math.radians(a)), 16 + 8.6 * math.sin(math.radians(a))
        i.part(leaf(x, y, 6, a + 40), LEAF, base=.52)
        i.part(leaf(x, y, 5, a - 60), MOSS, base=.55)
    for x, y in ((7, 22), (16, 25), (25, 21)):
        for k in range(5): i.part(E(x + 2 * math.cos(k * 1.257), y + 2 * math.sin(k * 1.257), 1.6), CREAM if x != 16 else PINK, bevel=1, base=.7)
        i.part(E(x, y, 1.1), AMBER, base=.75, line=False)


def earth_bracelet(i, f):
    cuff(i, ROCK, h=8, tex=lambda X, Y: ((np.floor(X / 3.4) + np.floor(Y / 3.4)) % 2 - .5) * .1)
    i.part(P(*smooth([(8, 19), (10, 13.6), (16, 11.6), (22, 13.6), (24, 19), (21, 25.6), (16, 28), (11, 25.6), (8, 19)])), ROCK, bevel=2)
    i.part(E(16, 19.6, 5.6, 6), PURPLE, bevel=2, light=-1, base=.35)
    for x, y, l, a in ((12.4, 16.6, 3.6, 40), (19.6, 16.6, 3.6, 140), (12, 22, 3.6, -30), (20, 22, 3.6, -150), (16, 25, 4, -90)): i.gem(P(*turn([(0, -1.3), (l, 0), (0, 1.3)], x, y, a)), ramp('7a30b4', 'b468e8', 'f0c8ff', 'ffffff'))


def wind_bracelet(i, f):
    a = f * 6.28
    i.part(L([(4, 12), (8, 7), (16, 5.4), (24, 7), (28, 12), (25, 17.4), (16, 19), (9, 17.6)], 2.2, .8), SILVER, bevel=1.8)
    i.part(L([(5, 19), (9, 23.4), (16, 25), (23, 23.4), (27, 19), (25.6, 15.8)], 2, .5), AIR, bevel=1.8, base=.6)
    i.part(L([(4.6, 12), (4, 16), (5.4, 20)], 2, 1.6), SILVER, bevel=1.6)
    i.part(L([(12, 13.4), (14.4, 10.8), (18, 11.4), (18.4, 14), (16, 14.6)], .8, .4), AIR, base=.7)
    i.dots('ffffff', (16 + 13 * math.cos(a), 15 + 11 * math.sin(a)), (16 - 13 * math.cos(a), 15 - 11 * math.sin(a)))


def thorn_bracelet(i, f):
    n = 11
    for k in range(n):
        a = k * 360 / n + 8
        i.part(P(*turn([(0, -1.9), (6, 0), (0, 1.9)], 16 + 9.4 * math.cos(math.radians(a)), 16 + 8.4 * math.sin(math.radians(a)), a + 22)), BONE, bevel=1)
    i.part(ring(16, 16, 10.6, 3, 9.6), ramp('200e0a', '4c2418', '7e4028', 'b06a48'), bevel=1.5, tex=lambda X, Y: .16 * np.sin(np.arctan2(Y - 16, X - 16) * 11))


def berserk_bracelet(i, f):
    cuff(i, LEATHER, h=9)
    for x in (6, 26): i.part(L([(x, 11), (x + (x - 16) * .16, 21)], 1.1), IRON, bevel=1)
    i.part(P(*smooth([(9.6, 16), (10, 11.4), (16, 9), (22, 11.4), (22.4, 16), (20.6, 20), (20, 24.6), (12, 24.6), (11.4, 20), (9.6, 16)])), BONE, bevel=2.4)
    for x in (13, 19): i.part(E(x, 16.4, 2, 2.2), ramp('1c0206', '6e0a1c', 'ff4c3c'), base=.35 + .3 * (f >= .5), light=-1, line=False)
    i.part(P((15.2, 19), (16.8, 19), (16, 21)), BLACK, line=False)
    for x in (13, 15, 17, 19): i.tint(R(x - .5, 22, x + .4, 24.6), '3a2a1c', .75)
    for s in (-1, 1): i.part(L([(16 + 5.6 * s, 11.6), (16 + 10 * s, 9.6), (16 + 11 * s, 4)], 1.8, .4), BONE, base=.55)


def archer_bracelet(i, f):
    i.part(P((8, 4), (24, 3), (26, 10), (24.4, 27), (9.6, 29), (6, 12)), LEATHER, bevel=2.2, tex=lambda X, Y: .05 * np.sin(Y * 2.4))
    for y in (8, 14, 20, 25.4): i.part(L([(6.6 + y * .08, y), (16, y + 1.4), (25.6 - y * .03, y - .6)], .75), DARKLEATHER, bevel=.8, base=.6)
    i.part(L([(16, 5), (16, 27)], .7), GOLD, base=.6)
    i.part(P((16, 2.2), (19, 7.4), (16, 6.2), (13, 7.4)), GOLD, base=.62)
    for k in range(3): i.part(P(*turn([(0, 0), (3.6, 2.4), (3.6, 4), (0, 1.6)], 16, 21 + k * 2, 0)) | P(*turn([(0, 0), (-3.6, 2.4), (-3.6, 4), (0, 1.6)], 16, 21 + k * 2, 0)), RED, bevel=.7, base=.6)


def smith_bracelet(i, f):
    cuff(i, IRON, y=22, h=7, ry=7, rx=11.6)
    for x, y in ((6.4, 21), (25.6, 21)): i.part(E(x, y, 1.4), GOLD, bevel=.8, base=.62)
    # an anvil sits on it, and the hammer above
    i.part(P((8, 13), (25.6, 13), (25.6, 16.4), (20.6, 18.4), (20, 21), (23, 24.6), (9.6, 24.6), (12.6, 21), (12, 18.4), (4.4, 15)), ramp('20242c', '4a5462', '7e8c9c', 'b8c6d0', 'ffffff'), bevel=1.6)
    i.part(L([(10.6, 11), (20, 5.4)], 1.05), WOOD, bevel=.9, base=.6)
    i.part(P(*turn([(-2.6, -4.6), (2.6, -4.6), (2.6, 4.6), (-2.6, 4.6)], 21.4, 5.4, -30)), GOLD, bevel=1.4)
    if f >= .5: i.dots('ffd86a', (9, 10), (7, 8), (12, 7), (14, 11), (6, 11))


def hook_bracelet(i, f):
    cuff(i, DARKLEATHER, y=21, h=7, ry=7, rx=11)
    i.part(R(12.4, 15, 19.6, 24), STEEL, bevel=1.4)
    i.part(L([(16, 19), (16, 8)], 1.2), STEEL, bevel=1.1)
    i.part(L([(16, 8), (16, 3.6)], 1.5), STEEL, bevel=1.2)
    for s in (-1, 1): i.part(L([(16, 5), (16 + 4.6 * s, 3), (16 + 8.6 * s, 6), (16 + 7.4 * s, 12.6)], 1.4, .4), SILVER, bevel=1.2, base=.6)
    i.part(ring(16, 20, 2.4, 1), GOLD, bevel=.6)


def rune_bracelet(i, f):
    cuff(i, STEEL, h=9)
    glyphs = [[(0, 0), (0, 5), (2, 3)], [(0, 5), (0, 0), (2.4, 2.4), (0, 4)], [(0, 0), (2.4, 2.4), (0, 5)], [(1.2, 0), (1.2, 5), (0, 2), (2.4, 2)], [(0, 0), (2.4, 5), (2.4, 0)]]
    for k, g in enumerate(glyphs):
        x, y = 5 + k * 5, 14.6 + 3.6 * math.sin((k + .4) / 5 * math.pi)
        i.part(L([(x + a, y + b) for a, b in g], .65, curved=False), ramp('1a6ab0', '4ac8ff', 'd8fbff'), base=.4 + .6 * (.5 + .5 * math.cos((f - k / 5) * 6.28)), line=False)
    i.part(L([(4, 12.4), (9, 16), (16, 17.2), (23, 16), (28, 12.4)], .6), GOLD, base=.6, line=False)


# ---- necklaces

def chain(i, colors, y=16.5, w=.95, spread=10.6, links=True):
    pts = smooth([(16 - spread, 2.6), (16 - spread * .93, 8), (16 - spread * .5, y - 2.6), (16, y), (16 + spread * .5, y - 2.6), (16 + spread * .93, 8), (16 + spread, 2.6)])
    if not links: return i.part(L(pts, w, curved=False), colors, bevel=w)
    for k in range(0, len(pts), 5): i.part(E(*pts[k], 1.35 if k % 2 == 0 else 1.1), colors, bevel=1.1, base=.55)
    return i


def fire_necklace(i, f):
    chain(i, GOLD, y=14)
    i.part(E(16, 20.6, 8, 8), GOLD, bevel=1.8)
    i.gem(E(16, 20.6, 6), ramp('4a0c08', 'a8240c', 'ec5c14'))
    i.part(flame(16, 26, 1.9 + .13 * math.sin(f * 6.28), math.sin(f * 6.28) * .8), FIRE, base=.62, line=False)
    i.part(flame(16, 26, 1, 0), ramp('ffc850', 'ffffff'), base=.6, line=False)
    for a in (200, 340, 90): i.part(P(*turn([(-1.6, 0), (1.6, 0), (0, -3.6)], 16 + 8 * math.cos(math.radians(a)), 20.6 + 8 * math.sin(math.radians(a)), a + 90)), GOLD, bevel=1)


def ice_necklace(i, f):
    chain(i, SILVER, y=13)
    for k in range(6):
        a = k * 60 - 90
        i.gem(P(*turn([(0, -1), (4, -1.5), (6, -.9), (9.4, 0), (6, .9), (4, 1.5), (0, 1)], 16, 20, a)), ICE)
        for s in (-1, 1): i.part(L(turn([(5.4, 0), (7.6, 2.4 * s)], 16, 20, a), .55), ICE, base=.7)
    i.gem(P(*[(16 + 3 * math.cos(math.radians(k * 60)), 20 + 3 * math.sin(math.radians(k * 60))) for k in range(6)]), ICE if f < .5 else ramp('58b0e4', 'a4e4fa', 'ffffff'))


def lightning_necklace(i, f):
    chain(i, STEEL, y=13)
    i.part(P(*smooth([(6.6, 19), (8.6, 14.6), (13, 13.6), (16, 11.6), (20, 13), (24, 14.6), (25.6, 18.6), (22, 21), (10, 21), (6.6, 19)])), ramp('201c34', '443c60', '7468a0', 'b4a8dc'), bevel=2.6)
    i.part(P((17.6, 17.4), (12, 24), (15.4, 24), (13, 30.4), (21, 22), (17.4, 22), (20.8, 17.4)), BOLT if f < .5 else ramp('b88cff', 'ffffff'), base=.7)


def water_necklace(i, f):
    chain(i, ramp('0c4a5c', '3c9cac', 'a8e4e0', 'ffffff'), y=13)
    shell = P(*smooth([(16, 28.6), (8, 24), (6, 17.6), (10, 13.6), (16, 12.6), (22, 13.6), (26, 17.6), (24, 24), (16, 28.6)]))
    i.part(shell, ramp('0c4494', '1c80d0', '50c4ec', 'a4ecf4', 'ffffff'), bevel=2, tex=lambda X, Y: .2 * np.sin(np.arctan2(X - 16, 30 - Y) * 15))
    i.part(P((13, 26), (19, 26), (18, 30), (14, 30)), GOLD, bevel=1)
    i.gem(E(16, 21.6, 3.3), WHITE)
    i.dot(15, 20, 'ffffff')


def plant_necklace(i, f):
    chain(i, WOOD, y=13, links=False)
    for x, y, a in ((6, 6, 20), (8.4, 11, 0), (26, 6, 160), (23.6, 11, 180)): i.part(leaf(x, y, 4.4, a), LEAF)
    i.part(P(*smooth([(16, 11.4), (11, 18), (9.6, 23), (12, 28), (16, 29.6), (20, 28), (22.4, 23), (21, 18), (16, 11.4)])), AMBER, bevel=3, base=.52)
    i.part(L([(16, 28), (15.6, 23), (16.6, 18.6)], .6), LEAF, base=.4, line=False)
    i.part(leaf(16, 23, 4.2, -40) | leaf(15.8, 25, 4, -145), LEAF, base=.55, line=False)
    i.dots('fff4c0', (12, 20), (12, 21), (13, 18))


def earth_necklace(i, f):
    chain(i, DARKLEATHER, y=12, links=False)
    i.part(P((9, 13), (23, 11.6), (26, 19), (22.4, 28), (11.6, 29.4), (6.4, 21)), ROCK, bevel=2.2, noise=.14)
    c = ramp('7a4a14', 'e08a18', 'ffc850', 'fff4c0')
    k = .45 + .25 * math.sin(f * 6.28)
    i.part(ring(16, 20.6, 5.4, 1.1), c, base=k, line=False)
    i.part(L([(16, 15), (16, 26)], .55) | L([(11, 20.6), (21, 20.6)], .55), c, base=k, line=False)
    i.part(P((16, 17.6), (19, 20.6), (16, 23.6), (13, 20.6)), c, base=k + .1)


def wind_necklace(i, f):
    chain(i, SILVER, y=11)
    feather(i, 12.6, 12, 13, 118, ramp('3c5878', '7c9cc4', 'c4dcf0', 'ffffff'), .24, False)
    feather(i, 19.4, 12, 13, 62, ramp('2c6c78', '5cb4b4', 'b4ece4', 'ffffff'), .24, False)
    feather(i, 16, 12, 18, 90, WHITE, .2, False)
    i.part(L([(16, 14), (16, 28)], .4), AIR, base=.2, line=False)
    i.gem(E(16, 11.6, 2.5), TEAL)


def fang_necklace(i, f):
    chain(i, DARKLEATHER, y=14, w=.9, links=False)
    for x, y, l, a in ((7.6, 11, 7, 106), (11.4, 14, 9.6, 98), (20.6, 14, 9.6, 82), (24.4, 11, 7, 74), (16, 15, 14, 90)):
        i.part(P(*turn(smooth([(0, -2.1), (l * .55, -1.5), (l, .4)]) + smooth([(l, .4), (l * .5, 1.4), (0, 2.1)]), x, y, a)), BONE, bevel=1.8)
        i.part(E(x, y, 1.9), RED if x == 16 else IRON, bevel=1.2)


def phoenix_amulet(i, f):
    chain(i, GOLD, y=11)
    w = 1 + .06 * math.sin(f * 6.28)
    for s in (-1, 1):
        for k, (l, a) in enumerate(((13.6, -44), (12.4, -20), (10.4, 4), (7.6, 28))):
            i.part(P(*turn(smooth([(0, -1), (l * .6, -2), (l, 0)]) + [(l * .6, 1.6), (0, 1.2)], 16 + 1.5 * s, 19 - k * .3, (a if s > 0 else 180 - a), w)), FIRE, bevel=1.4, base=.44 + .08 * k)
    for a, l in ((66, 9), (90, 11.4), (114, 9)): i.part(P(*turn([(0, -1.4), (l * .7, -1.6), (l, 0), (l * .7, 1.6), (0, 1.4)], 16, 20, a)), GOLD, bevel=1.2)
    i.part(P(*smooth([(16, 10), (13.4, 14), (13.2, 19), (16, 23), (18.8, 19), (18.6, 14), (16, 10)])), ramp('a8240c', 'ffa62c', 'fff2a0'), bevel=2.2)
    i.gem(E(16, 18.4, 2.2), RED)
    i.part(P((15, 12.4), (16, 9), (17, 12.4)), AMBER); i.dots('3a0a04', (15, 13), (17, 13))


def hydra_necklace(i, f):
    chain(i, ramp('16281c', '3c5c38', '7c9c5c', 'c8dc94'), y=11)
    c = ramp('0c2420', '14504a', '2a8c70', '6cc88c', 'e0f6a8')
    for x, l, b in ((9.4, 27, -5), (22.6, 27, 5), (16, 29, 0)):
        i.part(L([(16, 12), ((x + 16) / 2 + b, 17), (x, l - 3.6)], 2.1, 1.7), c, bevel=1.8, tex=lambda X, Y: .1 * np.sin(Y * 3))
        i.part(P((x - 2.8, l - 6), (x + 2.8, l - 6), (x + 2.2, l - 1.6), (x, l + 1.4), (x - 2.2, l - 1.6)), c, bevel=1.5, base=.58)
        i.dots('ffe04a', (x - 2, l - 5), (x + 1, l - 5))
    i.part(E(16, 12, 3), GOLD, bevel=1.4); i.gem(E(16, 12, 1.7), GREEN)


def gorgon_medallion(i, f):
    chain(i, OLDGOLD, y=9)
    i.part(E(16, 19, 10.4), OLDGOLD, bevel=1.7)
    i.part(E(16, 19, 8.4), ramp('1a2410', '36481c', '4c602a'), bevel=1, light=-1, line=False)
    for k, a in enumerate((-160, -130, -100, -75, -48, -20, 178, 2)):
        x, y = 16 + 8 * math.cos(math.radians(a)), 18 + 8 * math.sin(math.radians(a))
        i.part(L([(16 + 3 * math.cos(math.radians(a)), 17 + 3 * math.sin(math.radians(a))), (x - 1 + math.sin(f * 6.28 + k), y + 1), (x + 1.6 * math.cos(math.radians(a)), y + 1.6 * math.sin(math.radians(a)))], 1.2, .8), LEAF, bevel=1, base=.55)
    i.part(P(*smooth([(11.6, 16), (16, 13.4), (20.4, 16), (20.2, 21), (16, 26.6), (11.8, 21), (11.6, 16)])), ramp('3c4c34', '74886a', 'a8bc98', 'dce8cc'), bevel=2.2)
    e = 'fff27a' if f < .5 else 'ffffff'
    i.dots(e, (13, 19), (14, 19), (18, 19), (19, 19)); i.dots('8a1c18', (15, 23), (16, 23), (17, 23), (16, 24))


def siren_tear(i, f):
    chain(i, ramp('5c4c84', '9c8cc4', 'dcd0f4', 'ffffff'), y=12)
    i.gem(P(*smooth([(16, 10.4), (12.4, 17), (10.4, 21.6), (11.4, 26.4), (16, 29.2), (20.6, 26.4), (21.6, 21.6), (19.6, 17), (16, 10.4)])), ramp('0c3c74', '2478c0', '5cc4e8', 'c8a8f4', 'ffe4fa'))
    i.part(L([(13.4, 24.6), (15, 22 + math.sin(f * 6.28) * .7), (17, 24), (18.8, 22)], .5), ramp('ffffff', 'ffffff'), line=False, base=1)
    for s in (-1, 1): i.part(L([(16 + 2 * s, 13), (16 + 7 * s, 15), (16 + 9 * s, 20), (16 + 7 * s, 22)], 1.1, .4), PINK, base=.6)


def treasure_necklace(i, f):
    chain(i, GOLD, y=12)
    i.part(ring(16, 20, 8.6, 1.9), GOLD, bevel=1.1)
    i.part(E(16, 20, 6.7), CREAM, bevel=1, base=.62, line=False)
    a = -50 + 24 * math.sin(f * 6.28)
    i.part(P(*turn([(0, -1.7), (6.2, 0), (0, 1.7)], 16, 20, a)), RED, bevel=.8, base=.6)
    i.part(P(*turn([(0, -1.7), (-6.2, 0), (0, 1.7)], 16, 20, a)), STEEL, bevel=.8, base=.6)
    i.part(E(16, 20, 1.3), GOLD, base=.7)
    i.part(E(16, 11, 1.8), GOLD, bevel=1); i.dots('6e4614', (16, 15), (16, 25), (11, 20), (21, 20))


def soul_gem(i, f):
    chain(i, BLACK, y=11)
    for s in (-1, 1): i.part(L([(16 + 2 * s, 12), (16 + 9.6 * s, 14), (16 + 9 * s, 23), (16 + 3 * s, 29)], 1.7, .5), BLACK, bevel=1.4, base=.6)
    i.gem(P((16, 11.6), (22, 17.6), (20.6, 23), (16, 28), (11.4, 23), (10, 17.6)), ramp('4a0830', 'b01c5c', 'ff4e8a', 'ffb0cc', 'ffffff'))
    k = f * 6.28
    i.part(L([(16 + 2.6 * math.cos(k), 20 + 3 * math.sin(k)), (16, 20), (16 - 2.6 * math.cos(k), 20 - 3 * math.sin(k))], 1, .5), ramp('ffd8e8', 'ffffff'), base=.8, line=False)


def mana_pendant(i, f):
    chain(i, GOLD, y=11)
    i.part(P((16, 10.6), (23.6, 14), (23.6, 24), (16, 30), (8.4, 24), (8.4, 14)), GOLD, bevel=1.7)
    i.gem(P((16, 13), (21.6, 15.6), (21.6, 23), (16, 27.4), (10.4, 23), (10.4, 15.6)), BLUE)
    i.part(star(16, 20.4, 4.4 + .5 * math.sin(f * 6.28), .34, 4), ramp('78a0fc', 'e0ecff', 'ffffff'), base=.7, line=False)
