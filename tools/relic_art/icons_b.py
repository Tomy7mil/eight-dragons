"""Belts, charms, capes, crowns, gloves and boots."""
import math
from shapes import *
from icons_a import flame, leaf, feather


# ---- belts: a strap that goes around, with a big buckle

def strap(i, colors, y=16, h=3.6, tex=None, loop=True):
    """The strap seen from the front; its back shows above."""
    if loop: i.part(ring(16, y - 3.4, 13.4, 2.2, 7.4) & (YY < y - 1), colors, bevel=1, base=.32)
    top = [(2.4, y - h), (9, y - h + 2.2), (16, y - h + 3), (23, y - h + 2.2), (29.6, y - h)]
    bot = [(29.6, y + h), (23, y + h + 2.2), (16, y + h + 3), (9, y + h + 2.2), (2.4, y + h)]
    i.part(P(*(smooth(top) + smooth(bot))), colors, bevel=1.7, tex=tex)


def fire_belt(i, f):
    strap(i, ramp('240808', '5c1810', '943018', 'c85a2c'), h=3.4)
    i.part(P((16, 7), (24, 11), (24.4, 20), (16, 28), (7.6, 20), (8, 11)), GOLD, bevel=2)
    i.part(E(16, 17.4, 5.4), ramp('2c0610', '6e0a14', 'a8240c'), bevel=1.4, light=-1, line=False)
    i.part(flame(16, 22, 1.6 + .12 * math.sin(f * 6.28), .8 * math.sin(f * 6.28)), FIRE, base=.62, line=False)
    for s in (-1, 1): i.part(E(16 + 12 * s, 14.6, 1.5), FIRE, base=.6)


def ice_belt(i, f):
    strap(i, ramp('243850', '4c6c90', '84a4c4', 'c0dcec'), h=3.2)
    for s in (-1, 1): i.gem(P((16 + 4 * s, 10), (16 + 13 * s, 13), (16 + 10 * s, 16.4), (16 + 13 * s, 20), (16 + 4 * s, 23)), ICE)
    i.gem(P((16, 5), (21.4, 11), (21.4, 21), (16, 28.6), (10.6, 21), (10.6, 11)), ICE)
    i.part(L([(16, 8), (16, 25)], .45) | L([(12, 13), (20, 20)], .45) | L([(20, 13), (12, 20)], .45), WHITE, base=.9, line=False)


def lightning_belt(i, f):
    strap(i, ramp('181428', '302850', '504488', '7c70bc'), h=3.4)
    i.part(E(16, 17, 8.4), COPPER, bevel=1.6)
    i.part(E(16, 17, 6.2), ramp('0c0820', '201444', '3c2478'), bevel=1, light=-1, line=False)
    i.part(P((17.6, 10.4), (11.4, 17.8), (15.4, 17.8), (13.8, 24), (20.8, 15.8), (17, 15.8), (19.8, 10.4)), BOLT if f < .5 else ramp('b88cff', 'ffffff'), base=.72, line=False)
    for a in (0, 60, 120, 180, 240, 300): i.part(E(16 + 8 * math.cos(math.radians(a)), 17 + 8 * math.sin(math.radians(a)), 1.3), GOLD, bevel=.8, base=.6)


def water_belt(i, f):
    strap(i, ramp('0a3444', '146478', '2c9ca4', '78d4c8'), h=3, tex=lambda X, Y: .14 * np.sin(X * 1.4 + f * 6.28))
    # a trident as buckle
    i.part(L([(16, 6), (16, 29)], 1.15), GOLD, bevel=1)
    i.part(L([(9.4, 7), (9.8, 14), (16, 17.4), (22.2, 14), (22.6, 7)], 1.2), GOLD, bevel=1.1)
    for x, y in ((9.4, 6.6), (16, 4.6), (22.6, 6.6)): i.part(P((x - 2, y + 2), (x, y - 3.4), (x + 2, y + 2)), GOLD, bevel=.9, base=.62)
    i.gem(E(16, 17.4, 2.6), AQUA)
    i.part(E(16, 27.6, 1.6), GOLD)


def plant_belt(i, f):
    strap(i, ramp('241808', '4c3416', '7a5828', 'a88848'), h=2.8, tex=lambda X, Y: .16 * np.sin(X * .9 + Y * 2.2))
    for x, y, l, a in ((4, 13, 6, 60), (9, 16, 6, 110), (28, 13, 6, 120), (23, 16, 6, 70), (6, 19, 5, 20), (26, 19, 5, 160)): i.part(leaf(x, y, l, a), LEAF)
    for k in range(8): i.part(leaf(16, 17, 9, k * 45 + 10, .3), LEAF, base=.45)
    for k in range(6): i.part(leaf(16, 17, 6.6, k * 60, .36), PINK if k % 2 else ramp('6e0a3c', 'c83c84', 'ff8cc0', 'ffe0f0'), base=.58)
    i.part(E(16, 17, 2.4), AMBER, base=.68)


def earth_belt(i, f):
    strap(i, ramp('2a1a10', '54381e', '80603a', 'ac8c5c'), h=4)
    for x in (4.6, 8.8, 23.2, 27.4): i.part(R(x - 1.6, 12 + abs(16 - x) * -.12, x + 1.6, 22 - abs(16 - x) * .1), ROCK, bevel=1, noise=.15)
    i.part(P((10, 8), (22, 8), (26, 16), (22.6, 26), (9.4, 26), (6, 16)), ROCK, bevel=2.4, noise=.14)
    # a mountain
    i.part(P((8.6, 23), (14, 12.4), (17, 17), (19, 14.4), (23.4, 23)), AMBER, bevel=1.2)
    i.part(P((14, 12.4), (12, 16.2), (14, 15.4), (15.6, 16.6), (16, 15.4)), CREAM, base=.8, line=False)


def wind_belt(i, f):
    strap(i, ramp('3c5470', '7490b0', 'b0ccdc', 'eafcff'), h=2.8)
    i.part(L([(16, 17), (13, 16.6), (12, 13.4), (15, 10.4), (19.6, 11), (22, 15.6), (20, 21), (14.6, 23.4), (8.6, 21), (6.6, 14.4), (9.4, 8)], 1.9, .6), AIR, bevel=1.5, base=.58)
    i.gem(E(16, 17, 2.4), TEAL)
    for s, l in ((-1, 0), (1, 2)): i.part(L([(16 + 9 * s, 21), (16 + 10 * s, 25), (16 + (12 - l * .4) * s + math.sin(f * 6.28), 29)], 1.5, .4), AIR, base=.56)


def alchemist_belt(i, f):
    strap(i, LEATHER, y=12, h=2.8)
    i.part(R(12.6, 9.6, 19.4, 17), OLDGOLD, bevel=1.2); i.part(R(14.6, 11.4, 17.4, 15.2), DARKLEATHER, bevel=.8, light=-1, line=False)
    for x, y, c in ((6, 21, GREEN), (13, 24, PURPLE), (20, 24, FIRE), (27, 21, BLUE)):
        i.part(R(x - 1.1, y - 7, x + 1.1, y - 3), WHITE, bevel=1); i.part(R(x - 1.5, y - 8, x + 1.5, y - 6.4), WOOD, bevel=.6, base=.62)
        i.part(E(x, y, 3.2, 3.5), c, bevel=2.6, base=.55)
        i.dot(x - 1.4, y - 1.6, 'ffffff')


def giant_belt(i, f):
    strap(i, DARKLEATHER, h=5, y=16)
    for x in (4, 7.4, 24.6, 28): i.part(E(x, 16.4 - abs(16 - x) * .1, 1.4), IRON, bevel=1, base=.6)
    i.part(P((9, 6.6), (23, 6.6), (25, 9), (25, 24), (23, 26.6), (9, 26.6), (7, 24), (7, 9)), BRONZE, bevel=2)
    i.part(P((10.8, 9.6), (21.2, 9.6), (21.2, 23.6), (10.8, 23.6)), ramp('241408', '4c2c14', '7a4a24'), bevel=1.2, light=-1, line=False)
    # a fist
    i.part(P((11.8, 13), (20.4, 13), (20.8, 18), (18.4, 22.4), (13.4, 22.4), (11.4, 18.6)), GOLD, bevel=1.4)
    for x in (13.8, 16, 18.2): i.tint(L([(x, 12.6), (x, 16.4)], .32), '4a2208', .8)
    i.tint(L([(11.6, 17), (17.4, 17.4), (17.4, 19)], .32), '4a2208', .8)


def tool_belt(i, f):
    strap(i, LEATHER, y=12, h=2.8)
    i.part(R(12.8, 9.8, 19.2, 17), IRON, bevel=1.2); i.part(R(14.8, 11.8, 17.2, 15), DARKLEATHER, light=-1, line=False)
    i.part(L([(7, 13), (7, 27)], 1.1), WOOD); i.part(L([(2.4, 17.6), (7, 14.4), (12, 17.6)], 1.5, 1.1), STEEL, bevel=1.1, base=.6)
    i.part(R(20.6, 14, 28.6, 23), LEATHER, bevel=1.6); i.part(P((20, 13.6), (29.2, 13.6), (28, 17.6), (21.2, 17.6)), ramp('4c2814', '7a4624', 'a86c3c', 'd8a068'), bevel=1)
    i.part(E(24.6, 17.6, 1), GOLD, base=.7)
    i.part(L([(16, 17), (16, 25)], 1), WOOD); i.part(P((13.4, 24), (18.6, 24), (18.2, 28), (16, 30.4), (13.8, 28)), STEEL, bevel=1.1, base=.6)


def serpent_belt(i, f):
    c = ramp('0a2438', '145068', '1c8c94', '5cd0b0', 'd8fcd0')
    pts = [(28.6, 9), (23, 5.4), (12, 5.4), (4, 9), (3.4, 15), (9, 20.4), (17, 21), (24, 17.4)]
    i.part(L(pts, 1, 3), c, bevel=2.4, tex=lambda X, Y: ((np.floor(X * .5 + Y * .5) + np.floor(X * .5 - Y * .5)) % 2 - .5) * .14)
    i.part(P(*turn([(-3.6, -3), (2, -3.6), (7.6, -1.4), (8, 1), (2, 3.6), (-3.6, 3)], 22, 19.6, 28)), c, bevel=2, base=.55)
    i.part(L([(20, 15.6), (16.6, 12.4)], 1.3, .3), ramp('145068', '5cd0b0'), base=.6)
    i.dots('ffe04a', (23, 18), (24, 19)); i.dot(24, 18, '1a0a04')
    i.part(L([(28, 24), (29.4, 27)], .5), RED, base=.6); i.dots('fffbe8', (26, 25), (24, 24))


def feast_belt(i, f):
    strap(i, ramp('3a100c', '7a2418', 'b44c30', 'e08c5c'), y=12, h=2.8)
    i.part(E(16, 13, 4.6), GOLD, bevel=1.4); i.part(E(16, 13, 2.8), CREAM, base=.62, line=False)
    # a leg of meat and a loaf hang from it
    i.part(L([(5, 26), (8.4, 21)], 1.2), BONE); i.part(E(4.4, 27, 1.6), BONE); i.part(E(9.6, 19, 4.4, 5.4, 30), ramp('4a180c', '8c3818', 'c86c34', 'f0ac68'), bevel=2.6)
    i.part(E(22.6, 21.6, 6.4, 4.4, -16), ramp('5a3010', '9c5c20', 'd89c44', 'f8d88c'), bevel=2.8)
    for x in (19.6, 22.6, 25.6): i.tint(L([(x - 1, 18.6), (x + .6, 21)], .5), 'fff0c0', .6)
    i.part(L([(9.6, 14), (9.6, 16)], .5) | L([(22, 14), (22, 18)], .5), DARKLEATHER)


# ---- charms

def dragon_heart(i, f):
    k = 1 + .05 * math.sin(f * 6.28)
    heart = turn(smooth([(0, -5), (-4, -9.4), (-9.6, -7), (-10, -1), (-5.6, 6), (0, 11)]) + smooth([(0, 11), (5.6, 6), (10, -1), (9.6, -7), (4, -9.4), (0, -5)]), 16, 17.6, 0, k)
    i.part(L([(13, 10), (11, 5), (12.4, 2)], 1.7, 1.2), BLOOD, base=.45); i.part(L([(18, 9), (19.6, 4.6), (23, 3)], 1.9, 1.3), BLOOD, base=.55)
    i.part(P(*heart), RED, bevel=4.4, tex=lambda X, Y: ((np.floor(X * .42 + (np.floor(Y * .42) % 2) * .5) + np.floor(Y * .42)) % 2 - .5) * .1)
    v = ramp('ffa62c', 'fff2a0')
    for p in ([(16, 14), (13, 18), (14.6, 21), (12.6, 24)], [(13, 18), (9.4, 17)], [(16, 14), (19.6, 17), (18.4, 21.4), (20, 23.4)], [(19.6, 17), (23.4, 15.6)]): i.part(L(p, .55), v, base=.45 + .45 * math.sin(f * 6.28), line=False)


def soul_lantern(i, f):
    i.part(ring(16, 5, 3.6, 1.2), IRON, bevel=.7)
    i.part(P((10.6, 7.6), (21.4, 7.6), (24, 11.6), (8, 11.6)), IRON, bevel=1.4)
    i.part(R(9.4, 11.6, 22.6, 25), ramp('062a30', '0c5a5e', '1a9a92'), bevel=2, light=-1)
    i.part(flame(16, 24, 1.75 + .1 * math.sin(f * 6.28), 1.2 * math.sin(f * 6.28)), ramp('1a9a92', '56dcc4', 'dcfff0', 'ffffff'), base=.55, line=False)
    i.dots('062a30', (14, 20), (17, 20), (15, 22), (16, 22))
    for x in (9.8, 22.2): i.part(R(x - .9, 11, x + .9, 26), IRON, bevel=.8)
    i.part(P((8, 25), (24, 25), (22, 29.4), (10, 29.4)), IRON, bevel=1.4)


def pixie_lamp(i, f):
    i.part(ring(16, 4.6, 3, 1.1), GOLD, bevel=.7)
    i.part(R(12, 7, 20, 10), GOLD, bevel=1.1)
    i.part(P(*smooth([(12.4, 10), (8, 14.6), (7.6, 21), (10.6, 27), (16, 28.6), (21.4, 27), (24.4, 21), (24, 14.6), (19.6, 10)])), ramp('5a3c74', '9c74b4', 'dcb4e4', 'ffe8ff'), bevel=3, base=.42, light=.8)
    y = 19 + math.sin(f * 6.28)
    for s in (-1, 1): i.part(leaf(16, y, 6.4, -32 if s > 0 else 212, .42) | leaf(16, y + 1, 4.6, 30 if s > 0 else 150, .42), WHITE, base=.75, line=False)
    i.part(E(16, y - 2.6, 1.9), SKIN, base=.65, line=False); i.part(P((16, y - 1), (18.4, y + 5), (13.6, y + 5)), PINK, base=.6, line=False)
    i.part(E(16, y - 3.6, 2, 1.4), GOLD, base=.7, line=False)
    i.part(R(11, 27, 21, 30), GOLD, bevel=1)
    i.dots('ffffff', (11, 14), (10, 16), (12, 13))


def dragon_eye(i, f):
    i.part(P(*smooth([(2, 16), (8, 8.4), (16, 5.4), (24, 8.4), (30, 16), (24, 23.6), (16, 26.6), (8, 23.6), (2, 16)])), ramp('16240c', '2c4c1c', '4c7c30', '88b454'), bevel=2.4, tex=lambda X, Y: ((np.floor(X * .5) + np.floor(Y * .5)) % 2 - .5) * .14)
    i.part(P(*smooth([(5, 16), (10, 11), (16, 9), (22, 11), (27, 16), (22, 21), (16, 23), (10, 21), (5, 16)])), ramp('7a1c04', 'd8540c', 'ffac24', 'fff08c'), bevel=3, base=.55, line=False)
    w = 1.5 + .5 * math.sin(f * 6.28)
    i.part(P((16, 9), (16 + w, 16), (16, 23), (16 - w, 16)), ramp('050208', '1c0810'), line=False)
    i.dots('ffffff', (12, 12), (13, 12), (12, 13))
    for x, y in ((16, 3.4), (9, 5.4), (23, 5.4)): i.part(P((x - 1.6, y + 3), (x + (x - 16) * .14, y - 2), (x + 1.6, y + 3)), BONE, bevel=.9)


def dragon_whistle(i, f):
    i.part(L([(16, 5), (25, 3), (29, 8), (27, 14)], .7), RED, base=.55)
    i.part(L([(4.4, 21), (13, 16), (22, 14.4)], 2.6, 3.8), BONE, bevel=2.8)
    i.part(P(*turn([(-2, -4), (5.4, -4.4), (8.4, -1.4), (8, 1.4), (4.4, 2), (5, 4.4), (-2, 4)], 22, 14.6, -8)), BONE, bevel=2.2, base=.55)
    i.part(L([(20, 11), (15, 6.6), (10.6, 6.6)], 1.5, .4), BONE, base=.55)
    i.dots('3a0a04', (24, 12), (25, 12)); i.dot(24, 12, 'ff8c2c')
    for x, y in ((9, 18), (13, 16), (17, 15)): i.dots('4a3a2c', (x, y), (x + 1, y))
    i.part(L([(5.6, 23), (4, 19)], 1), GOLD, base=.6); i.part(L([(19.4, 18.6), (18.2, 11.6)], 1), GOLD, base=.6)
    if f >= .5: i.dots('ffe67a', (29, 18), (27, 21), (30, 21), (24, 22))


def hourglass(i, f):
    for y in (3.6, 28.4): i.part(R(6.4, y - 1.9, 25.6, y + 1.9), GOLD, bevel=1.3)
    i.part(P(*(smooth([(9, 5.6), (9.6, 11), (14.6, 16), (9.6, 21), (9, 26.6)]) + smooth([(23, 26.6), (22.4, 21), (17.4, 16), (22.4, 11), (23, 5.6)]))), ramp('3c6484', '7cacc4', 'c0e4ec', 'ffffff'), bevel=2, base=.42)
    c = ramp('7a30b4', 'b468e8', 'f0c8ff')
    i.part(P((11 + f, 8 + 3 * f), (21 - f, 8 + 3 * f), (16.6, 15), (15.4, 15)), c, bevel=1, line=False)
    i.part(P((10.4, 26.4), (16, 21.6 - 2.6 * f), (21.6, 26.4)), c, bevel=1, base=.6, line=False)
    i.part(L([(16, 15), (16, 25)], .4), c, base=.8, line=False)
    for x in (7.6, 24.4): i.part(L([(x, 5), (x, 27)], .95), GOLD, bevel=.8)
    i.dots('ffffff', (11, 8), (11, 9), (12, 22))


def lucky_die(i, f):
    top, left, right = [(16, 3), (27, 9), (16, 15), (5, 9)], [(5, 9), (16, 15), (16, 29), (5, 22.6)], [(27, 9), (16, 15), (16, 29), (27, 22.6)]
    i.part(P(*top), CREAM, bevel=.6, base=.85); i.part(P(*left), CREAM, bevel=.6, base=.6); i.part(P(*right), CREAM, bevel=.6, base=.36)
    def pip(x, y, rx, ry, a=0): i.part(E(x, y, rx, ry, a), RED, bevel=.8, base=.45, line=False)
    pip(16, 9, 2.6, 1.5)
    for u, v in ((.25, .25), (.75, .25), (.5, .5), (.25, .75), (.75, .75)): pip(5 + 11 * u, 9 + 6 * u + 13.6 * v, 1.15, 1.35)
    for u, v in ((.25, .25), (.5, .5), (.75, .75)): pip(27 - 11 * u, 9 + 6 * u + 13.6 * v, 1.15, 1.35)
    if f >= .5: i.dots('fff2a0', (28, 3), (29, 4), (27, 4), (28, 5), (28, 4), (3, 27), (4, 28), (2, 28), (3, 29), (3, 28))
    else: i.dots('fff2a0', (28, 4), (3, 28))


def mirror_charm(i, f):
    i.part(L([(16, 21), (16, 29)], 1.7), OLDGOLD, bevel=1.4); i.part(E(16, 29, 2.2), OLDGOLD, bevel=1.2)
    for a in range(0, 360, 45): i.part(E(16 + 9.4 * math.cos(math.radians(a)), 12 + 9.4 * math.sin(math.radians(a)), 1.9), OLDGOLD, bevel=1.2)
    i.part(E(16, 12, 9.8), OLDGOLD, bevel=1.6)
    d = f * 26 - 6
    i.part(E(16, 12, 7.6), ramp('5c84a4', '94bcd4', 'cce8f0', 'ffffff'), bevel=1.2, line=False, tex=lambda X, Y: np.where((X + Y > d + 12) & (X + Y < d + 17), .35, np.where((X + Y > d + 19) & (X + Y < d + 20.5), .3, -.05)))


def blood_vial(i, f):
    i.part(R(12.6, 2, 19.4, 6.4), WOOD, bevel=1.2)
    i.part(R(12, 6, 20, 9), WHITE, bevel=1, base=.5)
    glass = P((13, 8), (19, 8), (19, 12), (24, 20), (22, 28), (10, 28), (8, 20), (13, 12))
    i.part(glass, ramp('5c6c84', 'a4b4c8', 'e4ecf4', 'ffffff'), bevel=1.8, base=.45)
    i.part(P((9.4, 18.4 + math.sin(f * 6.28) * .5), (16, 17.6), (22.6, 18.4 - math.sin(f * 6.28) * .5), (23, 20), (21.4, 26.8), (10.6, 26.8), (9, 20)), BLOOD, bevel=2.4, base=.52, line=False)
    i.dots('ffffff', (12, 15), (11, 17), (11, 20)); i.dots('ff8a7a', (13 + int(f * 3), 22 - int(f * 3)), (18, 23 - int(f * 2)))
    i.part(L([(12, 9.4), (20, 9.4)], .8), GOLD, base=.6)
    i.part(L([(20, 10), (25, 12), (26, 16)], .45), GOLD, base=.6); i.part(E(26, 17.4, 1.5), BONE, base=.6)


# ---- capes: a wide cloth that hangs from two clasps

def cape(i, colors, hem, clasp=GOLD, tex=None, lining=None):
    """hem: the points of the lower edge from right to left."""
    if lining is not None: i.part(P((9, 5), (23, 5), (21, 13), (11, 13)), lining, bevel=2, light=-1, base=.35)
    folds = lambda X, Y: .13 * np.sin((X - 16) / (.34 + Y * .028) * .95) * np.clip((Y - 5) / 9, 0, 1) + (tex(X, Y) if tex else 0)
    i.part(P(*(smooth([(6, 4.4), (10, 7.6), (16, 9), (22, 7.6), (26, 4.4)]) + smooth([(26, 4.4), (28, 13), (29.4, 22), (30, 26)]) + hem + smooth([(2, 26), (2.6, 22), (4, 13), (6, 4.4)]))), colors, bevel=2.4, tex=folds)
    if clasp is not None:
        for x in (7.4, 24.6): i.part(E(x, 5, 2.5), clasp, bevel=1.4)
        i.part(L([(8, 5.6), (16, 8.4), (24, 5.6)], .6), clasp, base=.65)


def amphithere_cape(i, f):
    for r, (y, c) in enumerate(((21, ramp('0c3444', '14707c', '2cb0a4', '90ecc0')), (15, ramp('144c1c', '2c8c34', '6ccc50', 'd0f490')), (9.4, ramp('7a4a08', 'd49c18', 'ffdc50', 'fff8b8')))):
        n = 7 - r
        for k in range(n):
            u = (k - (n - 1) / 2) / ((n - 1) / 2)
            feather(i, 16 + u * (10.6 - r * 1.6), y, 9.6, 90 - u * 24, c, .3, False)
    i.part(L([(6.6, 6), (16, 9.6), (25.4, 6)], 2.2), GOLD, bevel=1.5)
    for x in (6.6, 25.4): i.gem(E(x, 5.6, 2.3), TEAL)


def hippogryph_cape(i, f):
    cape(i, ramp('3a2414', '74502c', 'b08850', 'e4c890'), [(26, 28), (22, 25.6), (18, 29), (14, 25.6), (10, 29), (6, 26)], SILVER)
    for r, y in enumerate((19, 13.6)):
        for k in range(5 - r):
            u = k - (4 - r) / 2
            feather(i, 16 + u * (5 - r * .4), y, 8.4, 90 - u * 7, ramp('5c6478', '98a4b4', 'd4dce4', 'ffffff') if (k + r) % 2 else ramp('54341c', '96683c', 'd0a468', 'f4e0b4'), .3, False)
    for x in (7.4, 24.6): i.part(E(x, 5, 2.7), SILVER, bevel=1.4)


def shadow_cape(i, f):
    a = f * 6.28
    hem = [(28, 29 + math.sin(a)), (25.6, 24), (23, 30), (20.4, 25), (17, 30.4 + math.sin(a + 1)), (14.4, 25), (11, 30), (8.4, 24.6), (4, 29 + math.sin(a + 2))]
    cape(i, ramp('06050c', '14101f', '261e3c', '443468', '7a5cb4'), hem, None, lining=PURPLE)
    i.part(P(*smooth([(6, 6), (9, 1.6), (16, .8), (23, 1.6), (26, 6), (22, 11), (16, 13), (10, 11), (6, 6)])) & ~E(16, 7.6, 5.4, 4), ramp('06050c', '1c162c', '342a50', '5c4a8c'), bevel=2)
    i.part(E(16, 7.6, 5.4, 4), ramp('000000', '0a0614'), line=False)
    if f < .85: i.dots('e06cff', (13, 7), (14, 7), (18, 7), (17, 7))


def dragon_mantle(i, f):
    c = ramp('2c0a10', '6c141c', 'ac2c28', 'e4684c')
    cape(i, c, [(28, 27.4), (24, 30), (20, 27.6), (16, 30.4), (12, 27.6), (8, 30), (4, 27.4)], None)
    # rows of scales
    for r in range(7):
        y = 24.6 - r * 3
        for k in range(8):
            x = 16 + (k - 3.5 + (r % 2) * .5) * (3.5 - r * .14)
            if abs(x - 16) < 12.6 - r * .9: i.part(E(x, y, 2.1, 2.5) & (YY > y - 1.4), c if (k + r) % 3 else ramp('4c0c10', 'a0201c', 'e0563c', 'ffa67c'), bevel=1.4)
    for s in (-1, 1):
        i.part(P(*smooth([(16 + 4 * s, 7), (16 + 8 * s, 2.4), (16 + 13.4 * s, 4), (16 + 14 * s, 9.6), (16 + 9 * s, 11), (16 + 4 * s, 7)])), c, bevel=2, base=.55)
        i.part(L([(16 + 11 * s, 6), (16 + 13 * s, 1)], 1.4, .3), BONE, base=.6)
    i.gem(E(16, 8, 2.8), AMBER)


def spider_cape(i, f):
    cape(i, ramp('18101c', '382838', '5c4458', '94788c'), [(27, 28), (23, 26), (19, 29.6), (16, 26.6), (13, 29.6), (9, 26), (5, 28)], None)
    w = ramp('8c8498', 'dcd8e4', 'ffffff')
    for x in (3.6, 9, 16, 23, 28.4): i.part(L([(16, 8), (x, 27)], .33), w, base=.7, line=False)
    for y, h in ((14, 6.2), (19, 9), (24, 11)): i.part(L([(16 - h, y - 1), (16 - h * .5, y + 1.2), (16, y), (16 + h * .5, y + 1.2), (16 + h, y - 1)], .33), w, base=.7, line=False)
    for s in (-1, 1):
        for k in range(4): i.part(L([(16 + 2 * s, 7 + k * .6), (16 + (7 + k) * s, 2.4 + k * 2.6), (16 + (11.6 + k * .3) * s, 6 + k * 3)], .75, .4), BLACK, base=.6)
    i.part(E(16, 6, 2.8), BLACK); i.part(E(16, 11, 3.8, 4.4), BLACK, bevel=3)
    i.part(P((14.4, 9), (17.6, 9), (16, 11), (17.6, 13), (14.4, 13), (16, 11)), RED, base=.65, line=False)
    i.dots('ff4c3c', (15, 5), (17, 5))


def troll_cape(i, f):
    i.part(P(*(smooth([(5, 6), (10, 3.6), (16, 5), (22, 3.6), (27, 6)]) + [(29.6, 12), (27.4, 15), (30, 21), (27, 23), (27.6, 28.6), (23, 26.4), (20, 30), (16, 27), (11.6, 30.4), (9, 26.4), (4, 28.4), (5, 23), (2, 20.6), (4.6, 15), (2.4, 12)])), ramp('1c2418', '38482c', '5c7044', '8c9c68'), bevel=3, noise=.22)
    i.part(P(*smooth([(9, 10), (16, 8), (23, 10), (22, 18), (24, 24), (16, 22), (8, 24), (10, 18), (9, 10)])), ramp('5c4a34', '8c7450', 'bca47c', 'e0d0a8'), bevel=2, noise=.1)
    for p in ([(12, 13), (15, 15)], [(20, 13.4), (18, 16.6)], [(13, 19), (15.4, 18)]): i.tint(L(p, .5), '3a2a1c', .6)
    tusk = turn(smooth([(0, -2.2), (5, -2), (9, 1.6)]) + smooth([(9, 1.6), (4, 1.8), (0, 2.2)]), 23, 6, -50)
    for s in (-1, 1):
        i.part(P(*[(16 + (x - 16) * s, y) for x, y in tusk]), BONE, bevel=1.6)
    i.part(L([(9, 7), (16, 9), (23, 7)], .8), LEATHER, base=.6)


def stymphalian_cape(i, f):
    c = [ramp('2c1a10', '6c4424', 'b07c40', 'e8bc74', 'fff0c4'), ramp('202834', '4c5c70', '8498ac', 'c4d4e0', 'ffffff')]
    for r, y in enumerate((18, 12, 7)):
        n = 7 - r
        for k in range(n):
            u = (k - (n - 1) / 2) / ((n - 1) / 2)
            a, l, x = 90 - u * 40, 11.6 - r, 16 + u * (9 - r)
            i.part(P(*turn([(0, -1.7), (l * .7, -1.9), (l, 0), (l * .7, 1.9), (0, 1.7)], x, y, a)), c[(k + r) % 2], bevel=1.4)
    i.part(P((9, 3), (23, 3), (25.6, 7), (16, 11), (6.4, 7)), BRONZE, bevel=1.8)
    i.gem(P((16, 3.6), (18.6, 6), (16, 9), (13.4, 6)), RED)


# ---- heads

def crown_base(i, colors, y=22, r=11.4, h=5, spikes=()):
    i.part(E(16, y - h, r, 3.6), colors, bevel=1, base=.25, light=-1)
    for p in spikes: i.part(P(*p), colors, bevel=1.4)
    i.part(R(16 - r, y - h, 16 + r, y) & ~E(16, y - h, r - .1, 3.4) | (E(16, y, r, 3.6) & (YY > y - h)) & ~(E(16, y - h, r, 3.4)), colors, bevel=1.7)


def dragon_crown(i, f):
    crown_base(i, GOLD, 23, 11.6, 5, [[(4.4, 19), (3, 8.6), (9.4, 17)], [(27.6, 19), (29, 8.6), (22.6, 17)], [(8, 20), (9.6, 5), (14.4, 19)], [(24, 20), (22.4, 5), (17.6, 19)], [(12, 21), (16, 2), (20, 21)]])
    for s in (-1, 1): i.part(L([(16 + 10 * s, 17), (16 + 13.4 * s, 12), (16 + 12.4 * s, 5)], 1.3, .3), BONE, base=.55)
    i.gem(P((16, 14), (19.4, 19), (16, 25), (12.6, 19)), RED if f < .5 else ramp('b81c28', 'ff7c5c', 'ffe0c0', 'ffffff'))
    for x, y in ((8.4, 22), (23.6, 22)): i.gem(E(x, y, 1.9), RED)


def arcane_circlet(i, f):
    i.part(ring(16, 15, 13, 1.7, 7.4), SILVER, bevel=1)
    i.part(L([(5, 19.4), (11, 22.6), (16, 24.6), (21, 22.6), (27, 19.4)], 1.2), SILVER, bevel=1)
    i.gem(P((16, 14.6), (20.4, 20), (16, 28.6), (11.6, 20)), PURPLE)
    for k, x in enumerate((7.6, 24.4)): i.gem(E(x, 21.4, 1.6), BLUE)
    a = f * 6.28
    for k in range(3): i.part(star(16 + 9 * math.cos(a / 3 + k * 2.094), 8 + 3.4 * math.sin(a / 3 + k * 2.094), 2.5, .35, 4), ramp('b468e8', 'f0c8ff', 'ffffff'), base=.65)


def miner_lamp(i, f):
    i.part(E(16, 19, 12, 11) & (YY < 20), ramp('5c3404', 'b87410', 'f0b020', 'ffe474', 'fffbd8'), bevel=4)
    i.part(E(16, 20.4, 14, 3.4), ramp('5c3404', 'b87410', 'f0b020', 'ffe474'), bevel=1.6, base=.55)
    i.part(L([(16, 8.6), (16, 14)], 1.6), ramp('8a5408', 'd89018', 'ffd450'), bevel=1.2)
    i.part(L([(6, 23), (9, 27), (16, 29), (23, 27), (26, 23)], .8), DARKLEATHER)
    i.part(E(16, 15.4, 5), IRON, bevel=1.4)
    i.part(E(16, 15.4, 3.6), ramp('ffc850', 'fff4c0', 'ffffff'), base=.5 + .3 * math.sin(f * 6.28), line=False)
    i.dots('fff4c0', (7, 8), (5, 6), (24, 8), (26, 6), (16, 2), (16, 4))


def dread_crown(i, f):
    c = ramp('0a1424', '1c3450', '3c6488', '74a4c4', 'c8ecf8')
    crown_base(i, c, 24, 11.4, 5, [[(4.6, 20), (2.4, 5), (9, 18)], [(27.4, 20), (29.6, 5), (23, 18)], [(8, 21), (9, 9), (13, 20)], [(24, 21), (23, 9), (19, 20)], [(12.6, 21), (16, 1.4), (19.4, 21)]])
    i.part(P(*smooth([(12, 18.4), (13, 14.6), (16, 13.4), (19, 14.6), (20, 18.4), (18.4, 22), (18, 25.6), (14, 25.6), (13.6, 22), (12, 18.4)])), BONE, bevel=1.8)
    for x in (14.2, 17.8): i.part(E(x, 19, 1.4, 1.5), ramp('1c5c9c', '58c8ff', 'ffffff'), base=.55 + .4 * math.sin(f * 6.28), line=False)
    i.tint(R(15, 23.4, 15.4, 26) | R(16.8, 23.4, 17.2, 26), '2a2a3c', .7)


def laurel_crown(i, f):
    i.part(L([(7, 7), (4, 14), (6.4, 22), (15.4, 28)], .8), OLDGOLD); i.part(L([(25, 7), (28, 14), (25.6, 22), (16.6, 28)], .8), OLDGOLD)
    for s in (-1, 1):
        for x, y, a in ((9, 26, 215), (5.6, 21, 235), (4, 15.6, 255), (5, 10, 285), (7.4, 6, 305)):
            for d in (-34, 34): 
                b = a + d
                X, B = (x, b) if s < 0 else (32 - x, 180 - b)
                i.part(leaf(X, y, 7, B, .24), GOLD if d > 0 else ramp("28380c", "5c7c1c", "a8b83c", "f0e88c"), bevel=1.2, base=.55)
    i.gem(E(16, 27.6, 2), GREEN)


def ram_horns(i, f):
    i.part(L([(9, 13), (16, 10.6), (23, 13)], 2.2), LEATHER, bevel=1.6)
    for s in (-1, 1):
        pts = [(16 + u * s, v) for u, v in ((3.6, 11), (7, 5), (12, 5.4), (14, 11.6), (12.4, 19), (7.4, 22), (4.2, 19), (6.2, 15.6))]
        i.part(L(pts, 3.7, .8), BONE, bevel=3, tex=lambda X, Y, s=s: .15 * np.sin(np.arctan2(Y - 14, (X - 16) * s - 8.6) * 11))
    i.gem(P((16, 8), (18.4, 11), (16, 15), (13.6, 11)), RED)


def cyclops_eye(i, f):
    i.part(L([(2, 13), (9, 14), (16, 13), (23, 14), (30, 13)], 2.4), DARKLEATHER, bevel=1.6)
    i.part(L([(4, 14), (6, 21), (4.6, 26)], 1.1, .6), DARKLEATHER)
    i.part(E(16, 15.6, 10), SKIN, bevel=2.4)
    i.part(E(16, 15.6, 7.8), CREAM, bevel=3, base=.68, line=False)
    x = 16 + 1.6 * math.sin(f * 6.28)
    i.part(E(x, 15.6, 4.7), ramp('0c3c5c', '1c7cb0', '5cc8ec', 'd0f8ff'), bevel=2, line=False)
    i.part(E(x, 15.6, 2.3), ramp('04040a', '14101c'), line=False)
    i.dots('ffffff', (x - 3, 12), (x - 2, 12), (x - 3, 13))
    for p in ([(9, 12), (11, 13.4)], [(22.6, 19), (20.4, 18)], [(10, 20.6), (12, 19)]): i.tint(L(p, .35), 'c81c28', .75)


# ---- gloves: a right hand that points up

def glove(i, colors, cuffs, tex=None, noise=0, fingers=True, s=0):
    i.part(L([(10.6, 19), (6.4, 15.4), (5, 11.6)], 2.5, 1.9), colors, bevel=2, tex=tex, noise=noise)
    if fingers:
        for x, y in ((11.6, 5.4), (15.6, 3.8), (19.6, 4.8), (23.2, 8)): i.part(L([(x * .75 + 4.4, 16), (x, y)], 2.1, 1.7), colors, bevel=1.7, tex=tex, noise=noise)
    i.part(P(*smooth([(9.4, 14), (16, 12.4), (24, 14), (24.6, 19), (22, 24), (11, 24), (8.8, 19), (9.4, 14)])), colors, bevel=2.8, tex=tex, noise=noise)
    i.part(P((9.4, 22.4), (23.2, 22.4), (25.6, 30), (7.4, 30)), cuffs, bevel=1.8)


def forge_gloves(i, f):
    glove(i, ramp('241008', '562410', '8c4418', 'c47838'), IRON)
    i.part(P((11, 14), (22, 14), (22.6, 21), (10.6, 21)), STEEL, bevel=1.4)
    k = .5 + .3 * math.sin(f * 6.28)
    for x in (12.6, 16.6, 20.4): i.part(E(x, 16, 1.4), FIRE, base=k)
    i.part(L([(12, 19.4), (21.4, 19.4)], .6), FIRE, base=k, line=False)
    i.part(L([(9, 24.6), (24, 24.6)], .7), COPPER, base=.6, line=False)


def thief_gloves(i, f):
    glove(i, ramp('100c14', '241c2c', '3e3248', '64546e'), ramp('100c14', '3a1c44', '643474', '9c64ac'))
    for x, y in ((11.6, 5.4), (15.6, 3.8), (19.6, 4.8), (23.2, 8)): i.part(E(x, y, 1.9, 2.4), SKIN, bevel=1.4)
    i.part(ring(16.4, 17.6, 3.5, 1.1), GOLD, bevel=.7); i.part(E(16.4, 17.6, 1.3), GOLD, base=.6)
    i.part(L([(20, 21), (28, 15)], .7), STEEL, base=.65); i.part(L([(28, 15), (29, 12)], .6), STEEL, base=.7)


def duelist_gloves(i, f):
    glove(i, ramp('5c0c1c', 'a01c30', 'dc4450', 'ff9c90'), CREAM)
    i.part(L([(8, 28), (10.6, 25.6), (13.2, 28), (16.4, 25.6), (19.4, 28), (22, 25.6), (25, 28)], .7), GOLD, base=.6, line=False)
    i.part(L([(12, 15), (21, 21)], .75) | L([(21, 15), (12, 21)], .75), SILVER, base=.72)
    i.part(E(16.5, 18, 1.8), GOLD, base=.65)


def rain_gloves(i, f):
    glove(i, ramp('14301c', '2c5834', '4c8850', '88c078'), LEATHER)
    # arrows fall behind it
    for x, y in ((4, 3 + 3 * f), (28, 4 - 2 * f + 3), (28.4, 19 + 2 * f)):
        i.part(L([(x, y), (x, y + 6)], .5), WOOD, base=.6); i.part(P((x - 1.6, y + 5.6), (x + 1.6, y + 5.6), (x, y + 9)), SILVER, bevel=.8, base=.7); i.part(P((x - 1.6, y - 1.6), (x, y), (x + 1.6, y - 1.6), (x + 1.4, y + 1), (x - 1.4, y + 1)), RED, bevel=.7, base=.6)
    i.part(P((16.5, 13.4), (20, 18), (17.4, 17.4), (17.4, 21.6), (15.6, 21.6), (15.6, 17.4), (13, 18)), GOLD, bevel=.9, base=.62)


def gardener_gloves(i, f):
    glove(i, ramp('5a4418', '9c7c34', 'd4b45c', 'f8e8a4'), LEAF)
    for k in range(6): i.part(E(16.5 + 2.6 * math.cos(k * 1.047), 17.4 + 2.6 * math.sin(k * 1.047), 1.6), WHITE, bevel=1, base=.75)
    i.part(E(16.5, 17.4, 1.5), AMBER, base=.7)
    i.part(L([(23, 9), (26.6, 4.6)], .7), LEAF); i.part(leaf(26, 5, 5.6, -100, .4) | leaf(26.4, 5.4, 5, 0, .4), LEAF, base=.62)


def stone_fists(i, f):
    i.part(P((8, 23), (24, 23), (26, 30.4), (6, 30.4)), ROCK, bevel=1.8, noise=.12)
    for x in (6.6, 12.2, 18, 23.8): i.part(P((x - 2.8, 5.4), (x - 1.6, 3.4), (x + 2, 3.4), (x + 3, 5.6), (x + 2.8, 13.6), (x - 2.8, 13.6)), ROCK, bevel=1.7, noise=.14)
    i.part(P((4.4, 12.4), (26.4, 12.4), (27.4, 19), (23.6, 25), (9, 25), (4.6, 20)), ROCK, bevel=2.6, noise=.14)
    i.part(P((3, 14.4), (12.4, 14), (16, 17), (14.6, 20.4), (5, 20.4)), ROCK, bevel=2, noise=.12, base=.56)
    i.part(L([(18, 16), (20, 19), (18.6, 22), (21, 24.4)], .65), AMBER, base=.55 + .35 * math.sin(f * 6.28), line=False)
    i.part(L([(20, 19), (24.6, 18)], .55), AMBER, base=.55 + .35 * math.sin(f * 6.28), line=False)


def dragon_claws(i, f):
    c = ramp('10261c', '1e5238', '3a8c58', '7cc88a', 'd8f6c8')
    glove(i, c, ramp('10261c', '1e5238', '3a8c58'), tex=lambda X, Y: ((np.floor(X * .55) + np.floor(Y * .55)) % 2 - .5) * .12)
    for x, y, a in ((11.6, 6.6, -98), (15.6, 5.4, -94), (19.6, 6.2, -86), (23.2, 9, -72), (5, 12.4, -112)):
        i.part(P(*turn([(0, -1.7), (4, -1.2), (7, .8), (3, 1.7), (0, 1.7)], x, y, a)), BLACK, bevel=1.2, base=.62)
    i.gem(P((16.5, 14), (19.4, 18), (16.5, 22), (13.6, 18)), FIRE)
    i.part(L([(9.4, 24.6), (23.4, 24.6)], .8), GOLD, base=.6)


# ---- boots: one that points to the right, its brother behind

def boot(i, colors, cuffs=None, sole=None, tex=None, noise=0, tall=0, second=True):
    def one(dx, dy, dark):
        shape = smooth([(10 + dx, 5 - tall + dy), (10.4 + dx, 13 + dy), (8.8 + dx, 20 + dy), (9 + dx, 26 + dy)]) + smooth([(9 + dx, 26 + dy), (16 + dx, 27 + dy), (26.6 + dx, 26.6 + dy)]) + smooth([(26.6 + dx, 26.6 + dy), (26.4 + dx, 22 + dy), (22 + dx, 19 + dy), (18.4 + dx, 16 + dy), (18.6 + dx, 5 - tall + dy)])
        i.part(P(*shape), colors, bevel=2.6, tex=tex, noise=noise, base=.36 if dark else .5)
        if sole is not None: i.part(P((8.4 + dx, 25.4 + dy), (27 + dx, 25.4 + dy), (27 + dx, 28.4 + dy), (15 + dx, 28.4 + dy), (14.4 + dx, 27.2 + dy), (13.6 + dx, 28.6 + dy), (8.4 + dx, 28.6 + dy)), sole, bevel=1, base=.36 if dark else .5)
        if cuffs is not None: i.part(P((8.8 + dx, 3.6 - tall + dy), (19.8 + dx, 3.6 - tall + dy), (19.4 + dx, 8.4 - tall + dy), (9.2 + dx, 8.4 - tall + dy)), cuffs, bevel=1.5, base=.36 if dark else .52)
    if second: one(-5, -1.6, True)
    one(1, 0, False)


def water_striders(i, f):
    boot(i, ramp('0a3444', '14707c', '2cb0a4', 'a4f0d0'), ramp('0c4494', '1c80d0', '50c4ec', 'd4fff6'), None)
    for x, y, a, l in ((9.6, 20, 200, 7), (10, 23, 170, 7), (25, 21, -30, 6)): i.part(P(*turn([(0, -1.6), (l, -2.6), (l * .8, 0), (l, 2.6), (0, 1.6)], x, y, a)), AQUA, bevel=1.2)
    i.part(L([(1, 29), (6, 27.8), (11, 29.4), (17, 27.8), (23, 29.4), (28, 28), (31, 29)], 1.2), AQUA, base=.72)
    i.gem(E(15.4, 14, 2), WHITE)


def seven_league_boots(i, f):
    boot(i, ramp('4c1c08', '94481c', 'd0803c', 'f8c080'), ramp('6e0a1c', 'b81c28', 'ee4c3c', 'ffb49a'), DARKLEATHER, tall=1)
    i.part(P((11, 7), (13, 10.6), (15.4, 7), (17.6, 10.6), (20, 7), (20, 4), (11, 4)), ramp('6e0a1c', 'b81c28', 'ee4c3c'), bevel=1, base=.55)
    i.part(L([(10.6, 17), (15, 18.4), (19.4, 17)], 1), OLDGOLD); i.part(R(13, 15.4, 17.4, 20), GOLD, bevel=1.1); i.part(R(14.4, 16.8, 16, 18.6), DARKLEATHER, line=False)
    i.part(star(23.6, 23, 2.2, .42, 5), GOLD, base=.7, line=False)


def wind_anklets(i, f):
    k = math.sin(f * 6.28) * 7
    i.part(P((6, 24.4), (27, 24.4), (28.6, 28), (6, 28.6)), LEATHER, bevel=1.3)
    i.part(L([(10, 24), (14, 18), (13, 12)], 1.2) | L([(24, 25), (18, 20), (13, 18)], 1.2) | L([(9.4, 23), (9, 18), (13.4, 13)], 1), GOLD, bevel=1)
    i.part(L([(8.4, 13.4), (13, 15), (18, 13.4)], 1.8), GOLD, bevel=1.3)
    for n, (a, l) in enumerate(((-64, 13), (-42, 13.6), (-20, 11.6), (2, 8.6))): feather(i, 17, 13 + n * .8, l, a + k * .7, WHITE, .24, False)
    for n, (a, l) in enumerate(((-122, 9.6), (-146, 8.6), (-170, 6.6))): feather(i, 9, 12.6 + n * .8, l, a - k * .7, AIR, .26, False)
    i.gem(E(13, 14, 1.7), TEAL)


def frost_boots(i, f):
    boot(i, ramp('1c3c64', '3c74ac', '78b8e0', 'd0f4fc'), WHITE, ICE)
    for x, y, l, a in ((9.4, 22, 5, 190), (10.6, 16, 5, 200), (27, 25, 4.6, -20), (22.6, 19.6, 4.6, -56)): i.gem(P(*turn([(0, -1.6), (l, 0), (0, 1.6)], x, y, a)), ICE)
    i.part(L([(15.4, 10.6), (15.4, 17.4)], .5) | L([(12.6, 12), (18.2, 16)], .5) | L([(18.2, 12), (12.6, 16)], .5), WHITE, base=.9, line=False)


def ember_boots(i, f):
    boot(i, ramp('14080a', '32140f', '5c2818', '944a28'), IRON, ramp('4a0c08', 'c8380c', 'ff9c24', 'fff2a0'))
    k = .55 + .3 * math.sin(f * 6.28)
    for p in ([(12, 11), (14.4, 14), (13, 18), (15.4, 21)], [(17, 13), (15.6, 17)], [(19, 21.4), (22.6, 22.6), (24, 24.4)]): i.part(L(p, .55), FIRE, base=k, line=False)
    for x, s in ((5, .8), (9.6, 1), (28.4, .8)): i.part(flame(x, 29.6, s + .1 * math.sin(f * 6.28 + x)), FIRE, base=.6)


def goat_sandals(i, f):
    i.part(P((6, 25), (27.6, 24), (28.6, 28), (14, 29.4), (6, 29)), WOOD, bevel=1.4)
    i.part(P(*(smooth([(9.6, 3), (9, 11), (10.4, 18), (7.4, 24.4)]) + [(18, 25.4)] + smooth([(18, 25), (17.4, 18), (19.6, 11), (19, 3)]))), ramp('5c4c3c', '94806c', 'ccbca4', 'f8f0dc'), bevel=2.6, tex=lambda X, Y: .14 * np.sin(X * 2.3 + np.sin(Y * .9) * 1.6))
    i.part(P((7, 22.4), (17, 21.6), (27, 23.4), (27.6, 25.6), (7, 26)), ramp('14100e', '302822', '544840', '887868'), bevel=1.6); i.tint(L([(20.6, 22.4), (21.4, 25.6)], .4), '0a0808', .9)
    i.part(L([(9.4, 9), (18.8, 12.4)], .9) | L([(18.8, 9), (9.6, 12.6)], .9) | L([(9.8, 15.6), (18, 18.6)], .9) | L([(18.4, 15.6), (9.6, 19)], .9), GOLD, base=.55)
    for s in (-1, 1): i.part(L([(14.4 + 3.4 * s, 5), (14.4 + 9 * s, 3), (14.4 + 11 * s, 8), (14.4 + 8.6 * s, 10.4)], 1.7, .4), BONE, base=.55)


def silent_boots(i, f):
    boot(i, ramp('0c0a14', '1e1a2e', '383050', '605484'), ramp('1c0832', '42146e', '7a30b4'), None)
    for y in (12, 15, 18): i.part(L([(10.6, y), (15, y + 1.2), (19.6, y)], .8), ramp('262038', '4c4270', '8074b0'), base=.6)
    for k, x in enumerate((3, 9, 16, 23, 29)): i.part(E(x + math.sin(f * 6.28 + k), 28.4 - (k % 2), 3.2, 2), ramp('2c2444', '4c3c74', '7c68ac'), bevel=1.8, base=.55)
    i.part(E(25.6, 23.4, 1.2), ramp('b468e8', 'f0c8ff'), base=.6, line=False)


def quake_boots(i, f):
    boot(i, IRON, BRONZE, ROCK, noise=.05)
    i.part(P((18, 19), (26, 21), (28.6, 24), (28.4, 28.4), (18, 28.4)), BRONZE, bevel=1.8)
    for x, y in ((21, 22.6), (25, 24)): i.part(E(x, y, 1), GOLD, base=.7, line=False)
    i.part(R(11, 13, 19, 16.4), BRONZE, bevel=1.1)
    k = .5 + .35 * math.sin(f * 6.28)
    for p in ([(4, 30.6), (8, 29.6), (11, 31)], [(18, 30.4), (22, 31), (27, 30), (31, 31)]): i.part(L(p, .65), AMBER, base=k)
    for x, y in ((3, 26), (30, 21), (29.6, 17)): i.part(P((x - 1.6, y), (x, y - 1.8), (x + 1.6, y - .4), (x + .6, y + 1.6)), ROCK, bevel=1)


# ---- not worn

def relic_dust(i, f):
    i.part(P(*smooth([(3, 27), (7, 21), (12, 16.6), (16, 14.4), (21, 17), (25, 21.6), (29, 27), (16, 29.6), (3, 27)])), ramp('4a2c7c', '8458c4', 'c49cf4', 'fff0c0', 'ffffff'), bevel=5, noise=.35, base=.5)
    pts = [(9, 22), (14, 18), (19, 20), (22, 25), (12, 26), (17, 24), (6, 26), (25, 26)]
    for k, (x, y) in enumerate(pts): i.dot(x, y, 'ffffff' if (k + int(f * 8)) % 4 == 0 else 'ffd86a')
    for k, (x, y, r) in enumerate(((16, 8, 3.4), (8, 12, 2), (24, 11, 2.4))): i.part(star(x, y - math.sin(f * 6.28 + k * 2), r * (.8 + .25 * math.sin(f * 6.28 + k * 2)), .34, 4), GOLD, base=.72)


# ---- from the Echo

SCULK = ramp('04141c', '0a2c38', '125060', '1c8080', '58c8b8'); GLOW = ramp('0c6464', '20c4b4', '8cf4dc', 'f0fffa')


def moss_slippers(i, f):
    moss = ramp('14280c', '2c5018', '4c8028', '80b444', 'c0e480')
    for dx, dy, b in ((-6, -5, .34), (1, 1, .52)):
        i.part(P(*(smooth([(7 + dx, 15 + dy), (6 + dx, 21 + dy), (7.4 + dx, 26 + dy)]) + smooth([(7.4 + dx, 26 + dy), (18 + dx, 27.4 + dy), (28.6 + dx, 26 + dy)]) + smooth([(28.6 + dx, 26 + dy), (30 + dx, 21 + dy), (27 + dx, 15.4 + dy), (24.6 + dx, 17.6 + dy)]) + smooth([(24.6 + dx, 18 + dy), (18 + dx, 17 + dy), (15 + dx, 14 + dy)]))), moss, bevel=2.6, base=b, tex=lambda X, Y: .16 * np.sin(X * 2.1 + Y) * np.sin(Y * 2.4 - X * .6))
        i.part(E(11 + dx, 14.6 + dy, 4.8, 1.9), ramp('0a1408', '182c10', '2c4c1c'), bevel=1, base=b)
        i.part(E(28.4 + dx, 14.6 + dy, 1.7), GLOW, base=.5 + .3 * math.sin(f * 6.28))
    for x, y in ((10, 24), (17, 25), (22, 22), (25, 26)): i.dots('e8ffb0', (x, y))
    for k, x in enumerate((13, 20)): i.part(L([(x, 21), (x + .6, 17 - k)], .5), moss, base=.7, line=False); i.part(E(x + .8, 16.4 - k, 1.3), GLOW, base=.55 + .35 * math.sin(f * 6.28 + 2 + k))


def resonant_heart(i, f):
    from icons_a import chain
    chain(i, SILVER, y=10)
    k = .5 + .5 * math.sin(f * 6.28)
    heart = P(*(smooth([(16, 14), (12.4, 10.6), (7, 12), (6.4, 18), (11, 24), (16, 29.4)]) + smooth([(16, 29.4), (21, 24), (25.6, 18), (25, 12), (19.6, 10.6), (16, 14)])))
    i.part(heart, SCULK, bevel=3, tex=lambda X, Y: .2 * np.sin(X * .9 + Y * 1.3) * np.sin(Y * .8 - X * .5))
    i.part(E(16, 19.4, 3.4 + 1.2 * k) & ~E(16, 19.4, 1.9 + 1.2 * k), GLOW, base=.5 + .3 * k, line=False)
    i.part(E(16, 19.4, 1.4 + .5 * k), ramp('8cf4dc', 'ffffff'), base=.8, line=False)
    for a in (200, 250, 300, 350): i.part(L([(16 + 5.6 * math.cos(math.radians(a)), 19 + 5 * math.sin(math.radians(a))), (16 + 8.4 * math.cos(math.radians(a + 12)), 18.6 + 7 * math.sin(math.radians(a + 12)))], .5), GLOW, base=.55, line=False)


def deep_voice(i, f):
    horn = [(5, 27), (12, 26.6), (18, 22), (21, 15), (23, 9)]
    i.part(L([(6, 25), (4, 14), (12, 6), (21, 10)], .7), DARKLEATHER, base=.5)
    i.part(L(horn, 1.7, 4.4), SCULK, bevel=3, tex=lambda X, Y: .16 * np.sin((X - Y) * 1.1))
    i.part(P(*turn([(-2, -6.4), (2.6, -7), (3.4, 0), (2.6, 7), (-2, 6.4)], 24, 7.6, -62)), BONE, bevel=1.8)
    i.part(E(25, 5.6, 4.6, 2.2, 28), GLOW, base=.45 + .3 * math.sin(f * 6.28), line=False)
    for x, y in ((11, 26), (18, 20)): i.part(E(x, y, 2.4, 3, 30), BONE, bevel=1.2, base=.55)
    i.part(E(4.6, 27, 2), BONE, bevel=1.2)
    r = 3 + f * 5
    for s in (-1, 1): i.dots('8cf4dc', (27 + int(s * r * .5), 3 + int(r * .4)))
