"""The packs as they hang on the back."""
import math
import numpy as np
from scipy import ndimage as nd
from model import Model
from shapes import *

CANVAS = ramp('3a2a18', '6e5230', 'a08050', 'c8a878', 'ecd8b0', n=9)
TAN = ramp('301a0c', '603618', '9a6230', 'c89050', 'f0c890', n=9)
HIDE = ramp('1c0f0a', '3c2214', '64402a', '8c6040', 'c09468', n=9)
DARK = ramp('100c0e', '262024', '443a3e', '665a5c', '9c8e8a', n=9)
BRASS = ramp('4a2a0c', '8a5a1a', 'cc922e', 'f4cc66', 'fff4c4', n=9)
IRONS = ramp('15171c', '33373f', '5a606b', '8f97a2', 'dfe6ea', n=9)
WOOL = ramp('5a4434', '94785c', 'c8ac88', 'e8d4b0', 'fff6e2', n=9)
ROPE = ramp('4a3416', '86622c', 'be9650', 'e4c486', 'fdf0c8', n=9)
PAPER = ramp('6a5030', 'a88a58', 'd8bc88', 'f0e0b8', 'fffae6', n=9)
FLAME = ramp('d8500c', 'ff9a20', 'ffd860', 'fff8d0', n=5)
BLANKET = ramp('3c1010', '781f1c', 'b03a2c', 'd86c4c', 'f8b088', n=9)
WICKER = ramp('38200c', '6e4418', 'a87434', 'd4a45c', 'f6dc9c', n=9)
OAK = ramp('20120a', '4a2a14', '7c4c26', 'a8703c', 'd8a468', n=9)
Z = 2.1


def surface(m, x, y):
    """How far out the model reaches at a point."""
    i, j = [int((c - m.o[a]) * 8 / m.u) for a, c in ((0, x), (1, y))]
    k = np.nonzero(m.on[i, j])[0]
    return m.o[2] + (k[-1] + 1) * m.u / 8 if len(k) else Z


def straps(colors=HIDE, metal=BRASS, wide=1.15, x=2.55, dyed=False, chest=None):
    """Two straps over the shoulders that go under the arms, and one more across the chest."""
    m = Model('STRAPS', (-5, -1, -3, 5, 11, 3))
    for s in (-1, 1):
        a, b = sorted((s * (x - wide / 2), s * (x + wide / 2)))
        seam = lambda X, Y, Z_: .46 + .16 * (np.abs(np.abs(X - s * x) - wide / 2 + .2) < .14) * (np.floor(Y * 2) % 2)
        m.put(m.box(a, -.55, -2.55, b, 0, 2.6), colors, .55, dyed=dyed)
        m.put(m.box(a, -.55, -2.55, b, 5.6, -2.0), colors, seam, dyed=dyed)
        # down to the side in a soft bow
        side = m.tube([(s * x, 5.2, -2.3), (s * (x + .45), 6.9, -2.3), (s * 4.1, 8.5, -2.25)], wide / 2) & (m.Z < -2) & (m.Z > -2.55)
        m.put(side, colors, .44, dyed=dyed)
        m.put(m.box(min(s * 4, s * 4.5), 8, -2.55, max(s * 4, s * 4.5), 8.95, 2.3), colors, .42, dyed=dyed)
        buckle = m.box(a - .25, 4.1, -2.8, b + .25, 5.35, -2.3)
        m.put(buckle & ~m.box(a + .25, 4.5, -9, b - .25, 5.0, 9), metal, .62, .05)
    if chest:
        m.put(m.box(-x, chest, -2.55, x, chest + .75, -2), colors, .4, dyed=dyed)
        m.put(m.box(-.7, chest - .2, -2.8, .7, chest + .95, -2.3) & ~m.box(-.3, chest + .2, -9, .3, chest + .5, 9), metal, .64, .05)
    return m


def buckle(m, x, y, w=1.3, h=1.3, metal=BRASS, z=None):
    """A frame with its pin, on the outside at a point."""
    z = surface(m, x, y) if z is None else z
    f = m.box(x - w / 2, y - h / 2, z - .3, x + w / 2, y + h / 2, z + .3)
    m.put(f & ~m.box(x - w / 2 + .3, y - h / 2 + .3, -9, x + w / 2 - .3, y + h / 2 - .3, 99), metal, .62, .05)
    m.put(m.box(x - .13, y - h / 2, z - .3, x + .13, y + h / 2, z + .2), metal, .75, 0)


def belt(m, on, x, y0, y1, w=.9, colors=HIDE, dyed=False):
    """A strap that lies on the outside of a shape."""
    m.put(m.over(on) & (np.abs(m.X - x) < w / 2) & (m.Y > y0) & (m.Y < y1) & (m.Z > 2.6), colors, lambda X, Y, _: .5 + .12 * (np.abs(X - x) > w / 2 - .26), .08, dyed=dyed)


def roll(m, y, z, r, x0, x1, colors, stripes=None, belts=(), strap=HIDE, dyed=False):
    """Something rolled up: from its ends one sees the turns."""
    q = (m.Y - y) ** 2 + (m.Z - z) ** 2
    body = (q < r * r) & (m.X > x0) & (m.X < x1)
    turns = np.sqrt(q) * 2.4 + np.arctan2(m.Z - z, m.Y - y) / (2 * math.pi)
    end = (m.X < x0 + .3) | (m.X > x1 - .3)
    m.put(body, colors, np.where(end, .34 + .34 * (np.floor(turns) % 2), .52), .1, dyed=dyed)
    if stripes is not None:
        for s in stripes: m.put(body & ~end & (np.abs(m.X - s[0]) < s[1]), s[2], .55, .1, dyed=len(s) > 3)
    for b in belts:
        m.put((q < (r + .27) ** 2) & (np.abs(m.X - b) < .38), strap, .5, .08)
        m.put((q < (r + .5) ** 2) & (np.abs(m.X - b) < .5) & (np.abs(m.Y - y) < .5) & (m.Z > z), BRASS, .65, .05)


def lantern(x, y, z, metal=IRONS, flame=FLAME, color=0xFFA23C):
    """Hangs from its ring at x y z."""
    m = Model('SWING', (x - 1.4, y - .3, z - 1.4, x + 1.4, y + 4.4, z + 1.4), pivot=(x, y, z), halo=[x, y + 2.7, z, 5.2, color])
    ring_ = ((m.X - x) ** 2 + (m.Y - y - .45) ** 2 < .62 ** 2) & ((m.X - x) ** 2 + (m.Y - y - .45) ** 2 > .3 ** 2) & (np.abs(m.Z - z) < .15)
    m.put(ring_, metal, .6, .05)
    m.put(m.box(x - .5, y + .95, z - .5, x + .5, y + 1.3, z + .5) | m.box(x - .9, y + 1.25, z - .9, x + .9, y + 1.6, z + .9), metal, .5, .06)
    m.put(m.box(x - .72, y + 1.6, z - .72, x + .72, y + 3.4, z + .72), flame, lambda X, Y, Z_: .25 + .5 * (1 - np.hypot(X - x, Z_ - z) / .9) + .4 * (np.abs(Y - y - 2.8) < .5), .1, glow=True)
    for a in (-1, 1):
        for b in (-1, 1): m.put(m.box(min(x + a * .6, x + a * .9), y + 1.5, min(z + b * .6, z + b * .9), max(x + a * .6, x + a * .9), y + 3.5, max(z + b * .6, z + b * .9)), metal, .5, .05)
    m.put(m.box(x - .9, y + 3.4, z - .9, x + .9, y + 3.8, z + .9), metal, .45, .05)
    return m


def flap(m, on, y0, y1, colors, drop=1.2, half=9, dyed=False, trim=None, r=0):
    """The lid of leather: over the top and down the outside, longer in the middle. on: what it lies on."""
    edge = y1 + drop * np.clip(1 - np.abs(m.X) / half, 0, 1) ** .8
    lid = nd.binary_dilation(on, iterations=max(1, round(.3 * 8 / m.u))) & (m.Y > y0) & (m.Y < edge) & (m.Z > Z)
    lid &= ~on | m.skin(on)
    m.put(lid, colors, .5, .12, dyed=dyed)
    near = lid & (m.Y > edge - .3)
    m.put(near, trim or colors, .3 if trim is None else .5, .05, dyed=dyed and trim is None)
    out = lid & (np.abs(edge - .75 - m.Y) < .14) & (np.floor(m.X * 2) % 2 == 0) & (m.Z > 3)
    m.put(out, colors, .85, 0, dyed=dyed)
    return lid


# ---- 1: a small bag of leather with one strap across the chest

def satchel():
    m = Model('PACK', (-4, 1.5, 2, 4, 11, 6.5))
    bag = m.soft(-3.2, 2.6, Z, 3.2, 10, 5.0, (1.5, 1.5, 1.3)) & (np.abs(m.X) < 2.7 + .06 * (m.Y - 2.6))
    m.put(bag, TAN, lambda X, Y, _: .47 + .05 * np.sin(X * 1.3 + Y * .7))
    m.add(np.abs(np.abs(m.X) - 2.75) < .15, -.1)
    # a strip of leather around the bottom
    m.paint((m.Y > 8.7), HIDE, .5)
    m.paint((np.abs(m.Y - 8.6) < .15) & (np.floor(m.X * 2) % 2 == 0), TAN, .85, 0)
    flap(m, bag, 2.2, 5.8, TAN, 1.7, 3.4, dyed=True)
    all_ = m.on.copy()
    belt(m, all_, 0, 5.2, 8.6, .95)
    buckle(m, 0, 7.6, 1.5, 1.5)
    # a letter that looks out
    m.put(m.box(-1.9, 1.7, 2.9, .3, 3, 3.3), PAPER, .7, .1); m.put(m.box(-1.0, 1.95, 3.2, -.6, 2.35, 3.5), BLANKET, .55, 0)
    s = Model('STRAPS', (-5, -1, -3, 5, 11, 3))
    # from the right shoulder to the left hip
    line = lambda X: 0.2 + (X + 3.4) * 1.18
    band = np.abs(s.Y - line(s.X)) < .85
    front = band & (s.Z < -2) & (s.Z > -2.55) & (s.X > -3.6) & (s.X < 4.5)
    s.put(front, HIDE, lambda X, Y, _: .5 + .2 * (np.abs(np.abs(Y - line(X)) - .62) < .14) * (np.floor(X * 2) % 2))
    s.put(s.box(-4.0, -.55, -2.55, -2.3, .0, 2.6), HIDE, .55)
    s.put(s.box(4, 8.4, -2.55, 4.5, 9.9, 2.4), HIDE, .45)
    f = (np.abs(s.X + .2) < .8) & (np.abs(s.Y - line(-.2)) < .95) & (s.Z < -2.2) & (s.Z > -2.8)
    s.put(f & ~((np.abs(s.X + .2) < .45) & (np.abs(s.Y - line(-.2)) < .5)), BRASS, .65, .05)
    # a pouch that dangles from the side
    p = Model('SWING', (-4.9, 6, 2.6, -2.9, 9.6, 5), pivot=(-3.7, 6.3, 3.6), reach=.6)
    p.put(p.soft(-4.6, 6.9, 2.9, -3.1, 9.3, 4.5, .7), HIDE, .5); p.put(p.box(-4.35, 6.6, 3.2, -3.35, 7.05, 4.2), ROPE, .6); p.put(p.tube([(-3.8, 6.2, 3.7), (-3.8, 6.8, 3.7)], .2), ROPE, .5)
    return [s, m, p]


# ---- 2: canvas with a bedroll below and a coil of rope

def adventurer_pack():
    m = Model('PACK', (-5.2, -.2, 2, 5.4, 13.2, 7))
    bag = m.soft(-3.4, .7, Z, 3.4, 9.6, 5.3, (1.5, 1.6, 1.5)) & (np.abs(m.X) < 2.85 + .07 * m.Y)
    m.put(bag, CANVAS, lambda X, Y, Z_: .47 + .05 * (np.floor(X * 2) + np.floor(Y * 2)) % 2 * .6)
    m.add((np.abs(m.Y - 9) < .2), -.12)
    pocket = m.soft(-2.1, 5.6, 4.6, 2.1, 9.1, 6.25, (.7, .8, .8))
    m.put(pocket, CANVAS, .56)
    lid = m.soft(-2.35, 5.3, 4.5, 2.35, 6.9, 6.5, (.6, .5, .7)) & (m.Y < 6.9 - .1 * np.abs(m.X))
    m.put(lid, HIDE, .5); m.paint(lid & (np.abs(m.Y - 6.35) < .15) & (np.floor(m.X * 2) % 2 == 0), HIDE, .85, 0)
    m.put(m.box(-.3, 6.4, 6.3, .3, 7.3, 6.75), BRASS, .65, .05)
    flap(m, bag, .3, 3.9, TAN, .7, 3.6, dyed=True)
    all_ = m.on.copy()
    for x in (-1.75, 1.75):
        belt(m, all_, x, .2, 5.4, .8)
        buckle(m, x, 4.6, 1.25, 1.2)
    # pocket on the left
    m.put(m.soft(-4.7, 5.0, 2.6, -3.1, 9.2, 4.7, .7), CANVAS, .5); m.put(m.soft(-4.95, 4.7, 2.5, -3.1, 6.1, 4.9, .5), HIDE, .5)
    # the bedroll, held by two belts
    roll(m, 11.2, 3.9, 1.45, -4.6, 4.6, WOOL, [(-3.6, .28, BLANKET, 1), (3.6, .28, BLANKET, 1), (0, .5, BLANKET, 1)], (-2.1, 2.1))
    for x in (-2.1, 2.1): m.put(m.box(x - .38, 9.2, 3.2, x + .38, 9.9, 4.6), HIDE, .45)
    # rope: turns next to each other around a middle
    r = np.hypot((m.Y - 6.2) / 1.25, m.Z - 3.75)
    coil = (r < 1.75) & (r > .8) & (m.X > 3.2) & (m.X < 4.7)
    m.put(coil, ROPE, lambda X, Y, Z_: .38 + .34 * (np.sin(X * 8.2) > -.2) + .1 * np.sin(np.arctan2(Y - 6.2, Z_ - 3.75) * 9), .1)
    m.put(m.box(3.1, 3.7, 3.4, 4.95, 5.6, 4.1) & (r > .6), HIDE, .5)
    p = Model('SWING', (3.4, 7.8, 3, 4.9, 11, 4.6), pivot=(4.1, 8.2, 3.8), reach=.8)
    p.put(p.tube([(4.1, 8.0, 3.8), (4.2, 9.2, 3.8), (4.0, 10.4, 3.9)], .28), ROPE, lambda X, Y, _: .42 + .3 * (np.floor(Y * 3) % 2)); p.put(p.ball(4.0, 10.3, 3.9, .45), ROPE, .6)
    return [straps(dyed=False), m, p]


# ---- 3: dark leather, blanket on top, maps at the side and a lantern

def explorer_pack():
    m = Model('PACK', (-5.4, -3.2, 2, 5.4, 12.2, 7.4))
    bag = m.soft(-3.5, .9, Z, 3.5, 11.2, 5.4, (1.5, 1.6, 1.5)) & (np.abs(m.X) < 2.7 + .075 * m.Y)
    m.put(bag, HIDE, lambda X, Y, _: .5 + .05 * np.sin(Y * 1.1 + X))
    # seams that follow the shape
    m.paint((np.abs(np.abs(m.X) - (2.2 + .05 * m.Y)) < .14) & (np.floor(m.Y * 2) % 2 == 0) & (m.Z > 4), TAN, .8, 0)
    pocket = m.soft(-2.3, 6.4, 4.7, 2.3, 10.5, 6.5, (.8, .9, .9))
    m.put(pocket, HIDE, .6)
    m.put(m.soft(-2.5, 6.1, 4.7, 2.5, 7.9, 6.75, (.7, .6, .8)) & (m.Y < 7.3 + .55 * np.clip(1 - np.abs(m.X) / 1.4, 0, 1)), TAN, .5, .1, dyed=True)
    m.put(m.ball(0, 7.75, 6.6, .55, .55, .4), BRASS, .72, .05)
    flap(m, bag, .5, 4.2, TAN, 1.3, 3.4, dyed=True)
    all_ = m.on.copy()
    for x in (-2.0, 2.0):
        belt(m, all_, x, .4, 6.0, .75, TAN)
        buckle(m, x, 5.4, 1.2, 1.2)
    # corners of brass
    corner = nd.binary_dilation(bag) & ~bag & (np.abs(m.X) > 2.2) & (m.Y > 9.9) & (m.Z > 3)
    m.put(corner, BRASS, .55, .06)
    # a compass on the flap
    c = np.hypot(m.X, m.Y - 3.1); z = surface(m, 0, 3.1)
    m.put((c < 1.0) & (m.Z > z - .2) & (m.Z < z + .3), BRASS, .6, .05); m.put((c < .7) & (m.Z > z) & (m.Z < z + .35), PAPER, .75, 0)
    m.put((np.abs(m.X - (m.Y - 3.1) * .5) < .16) & (c < .6) & (m.Z > z) & (m.Z < z + .4), BLANKET, np.where(m.Y < 3.1, .6, .15), 0)
    roll(m, -.55, 5.15, 1.25, -4.0, 4.0, WOOL, [(-2.9, .35, BLANKET, 1), (2.9, .35, BLANKET, 1), (-.45, .2, BLANKET, 1), (.45, .2, BLANKET, 1)], (-1.7, 1.7), TAN)
    # case with maps
    q = np.hypot(m.X + 4.2, m.Z - 3.7)
    m.put((q < .95) & (m.Y > 1.6) & (m.Y < 8.6), TAN, lambda X, Y, _: .46 + .06 * np.sin(Y * 2))
    for y in (1.5, 4.8, 8.1): m.put((q < 1.12) & (np.abs(m.Y - y - .25) < .3), BRASS, .55, .05)
    m.put((q < .62) & (m.Y > -1.0) & (m.Y < 1.6), PAPER, lambda X, Y, Z_: .62 + .3 * (np.floor(q * 4) % 2) * (Y < -.7), .1)
    m.put((np.hypot(m.X + 3.85, m.Z - 4.1) < .4) & (m.Y > -2.2) & (m.Y < 1.6), PAPER, .75, .1)
    # arm of the lantern
    m.put(m.tube([(3.2, 3.6, 3.9), (4.3, 3.2, 4.2), (4.75, 3.9, 4.3)], .26), IRONS, .55, .05)
    return [straps(TAN, chest=3.4), m, lantern(4.75, 4.0, 4.3)]


# ---- 4: scales of a dragon, sewn over a hard shell; every element grows something else on it

HORN = ramp('1a1210', '3e2c24', '6e5444', 'a48a70', 'e6d4b4', n=9)
CRYSTAL = ramp('2a0c5c', '5a1eb0', '9048ea', 'c088ff', 'f4e4ff', n=9)
ELEMENTS = dict(
    fire=dict(scale=ramp('1e0606', '5a0f0c', 'a4231a', 'dc4a28', 'ffa060', n=9), leather=DARK, metal=ramp('3a1408', '7a3210', 'c06a1c', 'f4b040', 'fff0b0', n=9), eye=ramp('ff5a10', 'ffb030', 'fff4a0', n=5), halo=0xFF7A1E, horn=ramp('0c0808', '241816', '463430', '786058', 'c0a894', n=9)),
    ice=dict(scale=ramp('16385c', '2f6ca4', '5ea8d8', 'a6dcf4', 'ffffff', n=9), leather=ramp('1a2438', '33466a', '56709a', '88a4c8', 'd0e4f4', n=9), metal=ramp('2c3444', '5a6c88', '98acc4', 'd0e0ec', 'ffffff', n=9), eye=ramp('3cb4ff', 'a0ecff', 'ffffff', n=5), halo=0x7FE0FF, horn=ramp('4a9cd0', '8cd4f4', 'd0f4ff', 'ffffff', n=9)),
    lightning=dict(scale=ramp('140a2c', '321a60', '5a34a0', '8c62d4', 'd0b4ff', n=9), leather=ramp('0e0c18', '221e34', '3e3858', '665e88', 'a49cc4', n=9), metal=BRASS, eye=ramp('9040ff', 'd8a8ff', 'ffffff', n=5), halo=0xB37CFF, horn=BRASS),
    water=dict(scale=ramp('04203c', '0a4a74', '1684a8', '4cc4d0', 'c4fff0', n=9), leather=ramp('10202c', '20404c', '3a6670', '6a9a9c', 'b4dcd4', n=9), metal=ramp('3c3428', '7a6e58', 'b8ac90', 'e4dcc4', 'fffcf0', n=9), eye=ramp('1478ff', '50d0ff', 'e0ffff', n=5), halo=0x2FA8FF, horn=ramp('8a3c50', 'cc6c74', 'f4a89c', 'ffe0d0', n=9)),
    plant=dict(scale=ramp('10260c', '235016', '43842a', '7cba44', 'd0ee8c', n=9), leather=ramp('1c120a', '3c2814', '644624', '926c3c', 'c8a068', n=9), metal=BRASS, eye=ramp('58c820', 'c0f860', 'ffffd0', n=5), halo=0x7FE048, horn=ramp('1e120a', '442c18', '6e4c2a', '9c7446', 'd0a876', n=9)),
    earth=dict(scale=ramp('241a14', '4e3a2c', '7e6048', 'b08c68', 'e8ccA0', n=9), leather=ramp('181412', '342c28', '584c44', '84766a', 'bcaea0', n=9), metal=ramp('3a2008', '74441a', 'b0742e', 'e0aa58', 'fce4ac', n=9), eye=ramp('e87810', 'ffc050', 'fff4c0', n=5), halo=0xF0A03C, horn=CRYSTAL),
    wind=dict(scale=ramp('2c5a6c', '5a94a0', '98ccca', 'd8f2ea', 'ffffff', n=9), leather=ramp('1c2840', '344a70', '56749c', '8cacc8', 'd8e8f4', n=9), metal=BRASS, eye=ramp('50d8c0', 'b0fff0', 'ffffff', n=5), halo=0xBFF5E8, horn=ramp('9cb8c4', 'd4e8ec', 'ffffff', n=9)),
    arcane=dict(scale=ramp('08060e', '1c1630', '3a3058', '6a5c94', 'b8a8e0', n=9), leather=ramp('0e0a18', '241a3a', '43326a', '6c58a0', 'aa98d8', n=9), metal=ramp('1c1430', '4a3a78', '8a74c4', 'c4b0f0', 'f6eeff', n=9), eye=ramp('9a30ff', 'e090ff', 'ffffff', n=5), halo=0xD070FF, horn=ramp('1a1424', '3e3450', '6e6084', 'a894c4', 'ecd8ff', n=9)))


def scales(m, on, colors, high=1.45, wide=1.6, y0=0.0, glow=None):
    """Rows of scales that lie over each other; their tips stand out."""
    s = np.arctan2(m.X, m.Z - 1.4) * 4.3
    row = np.floor((m.Y - y0) / high)
    t = (m.Y - y0) / high - row
    u = (s / wide + .5 * (row % 2)) % 1 - .5
    tip = 1 - 1.9 * u * u          # where the scale ends in its row
    own = t < tip
    v = np.where(own, .34 + .3 * t / np.maximum(.3, tip) - .5 * np.abs(u) ** 1.5 + .10 * (np.abs(u) < .1), .2)
    m.put(on, colors, v, .1)
    if glow is not None: m.paint(on & ~own & (t > .8) & (m.noise > .35), glow, .35, .4, glow=True)
    tips = m.over(on, .25) & own & (t > .42) & (m.Z > 2.4)
    m.put(tips, colors, v + .12, .08)
    return tips


def spike(m, p, q, r, colors, v=.55, **k):
    m.put(m.tube([p, q], r, .1), colors, lambda X, Y, Z_: v + .25 * np.clip(((X - p[0]) ** 2 + (Y - p[1]) ** 2 + (Z_ - p[2]) ** 2) ** .5 / max(.1, math.dist(p, q)), 0, 1) - .1, .08, **k)


def dragon_pack(e):
    c = ELEMENTS[e]
    m = Model('PACK', (-5.6, -4, 2, 5.6, 13, 8.6))
    # the shell: shoulders above, a tail below
    half = np.interp(m.Y, [.4, 2, 4, 8, 11.6], [2.9, 3.45, 3.6, 3.1, 1.9]); deep = np.interp(m.Y, [.4, 2, 4.5, 8, 11.6], [2.2, 3.1, 3.6, 3.0, 1.5])
    d = (np.abs(m.X) / half) ** 2.6 + (np.maximum(0, m.Z - Z) / deep) ** 2.6
    shell = (d < 1) & (m.Y > .5) & (m.Y < 11.6) & (m.Z > Z)
    scales(m, shell, c['scale'], 1.75 if e == 'wind' else 1.45, 1.35 if e == 'wind' else 1.6, .4, c['eye'] if e in ('fire', 'lightning') else None)
    # lid of leather with an edge of metal
    edge = 4.0 + 1.25 * np.clip(1 - np.abs(m.X) / 2.6, 0, 1) ** 1.1
    grown = nd.binary_dilation(shell, iterations=3)
    lid = grown & (m.Y < edge) & (m.Y > .0) & (m.Z > Z)
    m.put(lid, c['leather'], .5, .12)
    m.put(lid & (m.Y > edge - .42), c['metal'], .55, .08)
    m.paint(lid & (np.abs(m.Y - edge + .85) < .14) & (np.floor(m.X * 2) % 2 == 0), c['metal'], .7, 0)
    # the eye of the dragon looks out of it
    z = surface(m, 0, 3); a = (m.X / 1.75) ** 2 + ((m.Y - 2.95) / .98) ** 2
    lens = np.abs(m.Y - 2.95) < 1.05 * (1 - (np.abs(m.X) / 1.95) ** 1.6)
    m.put(lens & (m.Z > z - .6) & (m.Z < z + .5), c['metal'], .6, .06)
    lens = np.abs(m.Y - 2.95) < .74 * (1 - (np.abs(m.X) / 1.5) ** 1.6)
    m.put(lens & (m.Z > z - .3) & (m.Z < z + .5 - .3 * a), c['eye'], lambda X, Y, _: .75 - .55 * np.abs(X) / 1.5, .1, glow=True)
    m.put((np.abs(m.X) < .2 * (1.3 - np.abs(m.Y - 2.95))) & lens & (m.Z > z - .3) & (m.Z < z + .5), DARK, .05, 0)
    # two belts hold the scales
    skin = m.on.copy()
    for x in (-2.05, 2.05):
        belt(m, skin & shell, x, 4.2, 7.4, .7, c['leather'])
        m.put(m.over(skin & shell, .5) & (np.abs(m.X - x) < .6) & (np.abs(m.Y - 6.6) < .6) & (m.Z > 3), c['metal'], .6, .06)
    ridge = [(y, .62 - .05 * i) for i, y in enumerate((5.9, 7.4, 8.8, 10.0, 11.0))]
    h = c['horn']
    if e == 'water':
        # a fin all the way down, with its rays
        base = np.interp(m.Y, np.arange(5.4, 11.5, .25), [surface(m, 0, y) for y in np.arange(5.4, 11.5, .25)]); out = m.Z - base; y = m.Y - out * .5
        top = 1.75 * np.sin(np.clip((y - 5.0) / 2.4, 0, 1) * 1.5) * np.clip(1 - (y - 8.6) / 4.2, 0, 1); ray = (y * .95) % 1 < .3
        m.put((np.abs(m.X) < .28) & (out > -.4) & (out < top - .3 * (~ray)) & (m.Y > 5.4) & (m.Y < 11.6), c['scale'], .78 - .12 * out, .06); m.paint((np.abs(m.X) < .28) & (out > .1) & ray & (m.Y > 5.4), h, .6, .06)
    elif e == 'wind':
        for y, r, z in [(y, r, surface(m, 0, y)) for y, r in ridge]: feather(m, (0, y - .5, z - .1), (0, y + 1.35, z + .7), r + .12, c['horn'])
    else:
        for y, r, z in [(y, r, surface(m, 0, y)) for y, r in ridge]: spike(m, (0, y - .2, z - .5), (0, y + .75, z + 1.05 + r * .4), r, h if e != 'earth' else c['scale'])
    parts = [straps(c['leather'], c['metal']), m]
    for s in (-1, 1):
        at = lambda x, y, z: (s * x, y, z)
        if e == 'fire':
            m.put(m.tube([at(2.5, 1.5, 3.6), at(3.7, .7, 4.5), at(4.3, -.9, 5.2), at(3.9, -2.5, 5.7)], .85, .16), h, lambda X, Y, _: .5 + .14 * np.sin(Y * 5 + np.abs(X) * 2) - .1 * (Y + .5) * .4, .06)
        elif e == 'ice':
            for p, q, r in (((2.4, 1.3, 3.8), (4.5, -2.4, 5.3), .82), ((3.1, 2.3, 3.8), (5.2, .2, 4.9), .55), ((1.4, .8, 3.9), (2.1, -1.5, 5.2), .5)): spike(m, at(*p), at(*q), r, h, .5)
            for x, y, l in ((1.0, 10.8, 2.0), (2.0, 9.6, 1.7), (2.9, 7.8, 1.5)): spike(m, at(x, y, 3.2), at(x + .1, y + l, 3.4), .42, h, .55)
        elif e == 'lightning':
            m.put(m.tube([at(2.5, 1.4, 3.7), at(3.6, .3, 4.5), at(4.2, -1.0, 5.0)], .6, .36), h, .55, .08)
            for q in ((5.0, -2.7, 5.2), (3.5, -2.9, 5.4)): m.put(m.tube([at(4.2, -.8, 5.0), at(*q)], .38, .12), h, .7, .08)
            zig = [(4.6, 5.0), (3.7, 6.9), (4.6, 7.0), (3.3, 9.8)]; around = np.arctan2(m.X, m.Z - 1.4) * 4.3
            for (x0, y0), (x1, y1) in zip(zig, zig[1:]):
                l = np.zeros(m.on.shape, bool)
                for t in np.linspace(0, 1, 9): l |= np.hypot(around - s * (x0 + (x1 - x0) * t), m.Y - y0 - (y1 - y0) * t) < .27
                m.put(m.over(shell, .5) & l & (m.Z > 3), c['eye'], .6, .2, glow=True)
        elif e == 'water':
            # fins like those of a fish, at the sides
            for k, ang in enumerate(np.linspace(-62, 34, 5)):
                l = (3.0, 3.5, 3.4, 2.8, 2.0)[k]; q = (3.0 + l * math.cos(math.radians(ang)) * .8, 5 + l * math.sin(math.radians(ang)), 4.0 + l * .24)
                m.put(m.tube([at(2.9, 5, 3.7), at(*q)], .24, .12), h, .6, .06)
                if k < 4:
                    b = np.linspace(-62, 34, 5)[k + 1]; n = (3.0, 3.5, 3.4, 2.8, 2.0)[k + 1]
                    for t in np.linspace(.08, .92, 8):
                        an, le = ang + (b - ang) * t, (l + (n - l) * t) * (.86 - .1 * math.sin(math.pi * t))
                        m.put(m.tube([at(2.9, 5, 3.7), at(3.0 + le * math.cos(math.radians(an)) * .8, 5 + le * math.sin(math.radians(an)), 4.0 + le * .24)], .17) & ~m.on, c['scale'], lambda X, Y, _: .5 + .12 * np.abs(X) - .25, .06)
        elif e == 'plant':
            m.put(m.tube([at(2.4, 1.6, 3.7), at(3.6, .5, 4.6), at(3.5, -1.0, 5.2), at(4.6, -2.3, 5.4)], .62, .2), h, .5, .14); m.put(m.tube([at(3.55, -.5, 5.0), at(2.5, -1.9, 5.5)], .32, .14), h, .55, .1)
            for p, a, l in (((4.6, -2.2, 5.4), -30, 1.8), ((3.6, -1.0, 5.2), 25, 1.6), ((2.5, -1.8, 5.5), -120, 1.5), ((3.4, 1.0, 4.6), 35, 1.9), ((3.5, 2.2, 4.0), 60, 1.6)): leaf(m, at(*p), a if s > 0 else 180 - a, l)
        elif e == 'earth':
            for p, q, r in (((2.5, 1.6, 3.8), (3.9, -2.2, 5.2), .9), ((3.2, 2.2, 3.6), (5.0, .4, 4.7), .62), ((1.6, 1.0, 4.0), (1.9, -1.2, 5.3), .55)): spike(m, at(*p), at(*q), r, CRYSTAL, .42, glow=False)
            for x, y in ((2.5, 5.2), (3.0, 7.6), (1.7, 9.4)): m.put(m.over(m.on, .5) & (((m.X - s * x) / 1.0) ** 2 + ((m.Y - y) / .4) ** 2 < 1) & (m.noise > .5) & (m.Z > 3), MOSS, .6, .3)
        elif e == 'arcane':
            # the long horns of its dragon, whose tips shine, a sail under them and stars on the scales
            path = [at(2.3, 1.5, 3.7), at(3.4, -.4, 5.0), at(4.3, -2.0, 6.2), at(4.8, -2.9, 7.6)]
            m.put(m.tube(path, .8, .2), h, lambda X, Y, _: .42 + .1 * np.sin(Y * 6) - .06 * Y, .06); m.paint(m.tube([path[2], path[3]], .7, .5) & (m.Y < -1.7), c['eye'], .6, .1, glow=True)
            m.put(m.tube([at(3.0, 2.4, 3.7), at(4.6, 1.5, 4.9)], .45, .12), h, .5, .08)
            for k, (ang, l) in enumerate(((-24, 2.9), (4, 3.3), (34, 2.9))):
                m.put(m.tube([at(2.9, 5.4, 3.6), at(2.9 + l * math.cos(math.radians(ang)) * .85, 5.4 + l * math.sin(math.radians(ang)), 4.3)], .22, .12), h, .62, .06)
                if k < 2:
                    for t in np.linspace(.1, .9, 7):
                        an = ang + 28 * t; le = 2.7 - .5 * math.sin(math.pi * t); m.put(m.tube([at(2.9, 5.4, 3.6), at(2.9 + le * math.cos(math.radians(an)) * .85, 5.4 + le * math.sin(math.radians(an)), 4.3)], .15) & ~m.on, ramp('1c0c3c', '4c208c', '8c48e0', 'd090ff', n=9), lambda X, Y, _: .1 + .13 * np.abs(X), .08)
            for x, y in ((1.2, 6.6), (2.7, 8.0), (.9, 9.6), (2.3, 6.0)):
                r = np.abs(m.X - s * x) + np.abs(m.Y - y); m.paint(m.over(shell, .5) & (r < .34) & (m.Z > 3), c['eye'], .95, 0, glow=True)
        else:
            for k, (a, l) in enumerate(((-78, 4.2), (-52, 4.0), (-26, 3.4), (0, 2.6))):
                feather(m, at(2.7, 1.8 + k * .5, 3.9), at(2.7 + l * math.cos(math.radians(a)) * .75, 1.8 + k * .5 + l * math.sin(math.radians(a)), 4.7 + .22 * k), .78, c['horn'] if k % 2 == 0 else c['scale'])
    if e == 'plant':
        # a flower in bloom on the shoulder
        for k in range(6):
            a = k * math.tau / 6; m.put(m.ball(-2.9 + .75 * math.cos(a), 5.0 + .75 * math.sin(a), 5.3, .55, .55, .42), PINK, .62 - .1 * (k % 2), .1)
        m.put(m.ball(-2.9, 5.0, 5.55, .42), AMBER, .8, .1, glow=True)
    # a fang on a cord
    p = Model('SWING', (2.9, 7.4, 3, 4.7, 11.6, 5), pivot=(3.7, 7.6, 3.9), reach=1)
    p.put(p.tube([(3.6, 7.5, 3.9), (3.75, 8.7, 3.9)], .17), ROPE, .5); p.put(p.box(3.35, 8.5, 3.5, 4.15, 8.95, 4.3), c['metal'], .6); p.put(p.tube([(3.75, 8.8, 3.9), (3.85, 10.0, 4.0), (3.55, 11.2, 4.1)], .46, .1), BONE, .72, .06)
    m.halo = [0, 2.95, surface(m, 0, 2.95) + .2, 3.0, c['halo']]
    return parts + [p]


def feather(m, p, q, w, colors):
    """A flat feather from p to q."""
    p, q = np.array(p, float), np.array(q, float); d = q - p; n = np.linalg.norm(d); d /= n
    g = [m.X - p[0], m.Y - p[1], m.Z - p[2]]; t = sum(a * b for a, b in zip(g, d))
    side = np.array([-d[1], d[0], 0]); side = side / np.linalg.norm(side) if np.linalg.norm(side) > .3 else np.array([1., 0, 0])
    if abs(d[2]) > .3 and abs(d[0]) < .1: side = np.array([1., 0, 0])
    u = sum(a * b for a, b in zip(g, side)); o = np.sqrt(np.maximum(0, sum(a * a for a in g) - t * t - u * u))
    k = np.clip(t / n, 0, 1); half = w * np.sin(np.pi * np.clip(k * .82 + .16, 0, 1)) ** .7
    m.put((t > 0) & (t < n) & (np.abs(u) < half) & (o < .2), colors, .5 + .32 * k - .28 * (np.abs(u) > half - .26) + .2 * (np.abs(u) < .14) - .1 * (np.floor(t * 3 + np.abs(u) * 2) % 2), .06)


def leaf(m, p, a, l, colors=LEAF):
    """A leaf that grows out of p; a: its angle in degrees, 90 is down."""
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
    g, h = m.X - p[0], m.Y - p[1]; t, u = g * c + h * s, h * c - g * s
    k = np.clip(t / l, 0, 1); half = l * .3 * np.sin(np.pi * np.clip(k * .9 + .08, 0, 1))
    m.put((t > 0) & (t < l) & (np.abs(u) < half) & (np.abs(m.Z - p[2] - .25 * np.abs(u) - .15 * t) < .2), colors, .6 - .2 * (np.abs(u) < .13) + .14 * (u < 0), .12)


# ---- 5: plates of dragonsteel around a core that burns with the element of the scales

DSTEEL = ramp('0a0c12', '1e222e', '3a4152', '66708a', 'c4d0e4', n=9)
GILD = ramp('3c200a', '7c4a14', 'c08428', 'eec05a', 'fff4c0', n=9)


def titan_pack():
    m = Model('PACK', (-5.6, -3, 2, 5.6, 13.4, 8))
    half = np.interp(m.Y, [0, 1.6, 5, 9.4, 12], [2.5, 3.5, 3.5, 2.8, 1.2]); deep = np.interp(m.Y, [0, 1.6, 5, 9.4, 12], [2.0, 2.7, 3.0, 2.4, 1.2])
    core = (np.abs(m.X) < half) & (m.Z < Z + deep - .75 * np.maximum(0, np.abs(m.X) - half + 1.3)) & (m.Z > Z) & (m.Y > 0) & (m.Y < 12)
    m.put(core, DSTEEL, .34, .1)
    # plates that lie over each other, each with a golden edge
    for i, (y0, y1, w) in enumerate(((9.0, 12.4, .72), (5.4, 10.2, .86), (.6, 6.6, .98))):
        low = y1 - 1.9 * np.abs(m.X) / half * .55
        plate = nd.binary_dilation(core, iterations=2 + i) & (np.abs(m.X) < half * w + .25) & (m.Y > y0) & (m.Y < low) & (m.Z > 2.9)
        m.put(plate, DSTEEL, lambda X, Y, _: .5 + .1 * np.sin(Y * 1.7) - .05 * np.abs(X), .09)
        m.paint(plate & ((m.Y > low - .45) | (np.abs(m.X) > half * w - .12)), GILD, .52, .08)
    z = surface(m, 0, 3.7); r = np.hypot(m.X, m.Y - 3.7); a = np.arctan2(m.Y - 3.7, m.X)
    m.put((r < 2.25) & (m.Z > z - 1.2) & (m.Z < z + .45), GILD, lambda X, Y, _: .5 + .12 * (r > 1.95), .07)
    m.put((r < 1.85) & (r > 1.1) & (m.Z > z) & (m.Z < z + .5), DSTEEL, .25, .05)
    m.put((r < 1.72) & (r > 1.25) & (np.floor(a / math.tau * 12) % 2 == 0) & (np.abs(a / math.tau * 12 % 1 - .5) < .34) & (m.Z > z) & (m.Z < z + .5), None, .72, .1, glow=True, dyed=True)
    m.put(m.ball(0, 3.7, z + .3, .98, .98, .8), None, lambda X, Y, _: .95 - .35 * r, .06, glow=True, dyed=True)
    # runes down the plates
    for y, k in ((7.6, 0), (8.9, 1), (10.9, 2)):
        zs = surface(m, 0, y)
        rune = [(np.abs(m.X) < .16) & (np.abs(m.Y - y) < .6) | (np.abs(np.abs(m.X) - (m.Y - y + .6) * .7) < .17) & (np.abs(m.Y - y) < .35), (np.abs(np.abs(m.X) + np.abs(m.Y - y) - .55) < .2), (np.abs(m.X) < .16) & (np.abs(m.Y - y) < .5)][k]
        m.put(rune & (m.Z > zs - .3) & (m.Z < zs + .25), None, .75, .05, glow=True, dyed=True)
    for s in (-1, 1):
        # columns at the sides, with fire inside
        q = np.hypot(m.X - s * 4.0, m.Z - 3.9)
        m.put((q < .92) & (m.Y > -1.2) & (m.Y < 9.2), DSTEEL, lambda X, Y, _: .5 + .1 * np.sin(Y * 2.2), .08)
        for y in (-1.3, 1.6, 5.4, 8.6): m.put((q < 1.12) & (np.abs(m.Y - y - .3) < .36), GILD, .55, .06)
        m.put((q < 1.0) & (q > .6) & ((m.Y > 2.6) & (m.Y < 5.2) | (m.Y > 6.4) & (m.Y < 8.4)) & (np.abs(m.X - s * 4.0) < .2) & (m.Z > 3.9), None, .7, .1, glow=True, dyed=True)
        m.put(m.tube([(s * 4.0, -1.1, 3.9), (s * 4.15, -1.8, 4.1), (s * 4.0, -2.7, 4.5)], .62, .14), GILD, .6, .06)
        m.put(m.tube([(s * 4.0, 9.2, 3.9), (s * 4.0, 10.6, 3.9)], .55, .12), GILD, .5, .06)
    m.halo = [0, 3.7, z + .8, 4.4, -1]
    parts = [straps(DARK, GILD, 1.3, chest=3.2), m]
    for s in (-1, 1):
        p = Model('SWING', (s * 2.2 - 1, 9.4, 3, s * 2.2 + 1, 13.6, 5.4), pivot=(s * 2.2, 9.8, 4.2), reach=.7)
        for i in range(4): p.put((np.abs(np.hypot((p.X - s * 2.2) * 1.3, p.Y - 10 - i * .68) - .32) < .16) & (np.abs(p.Z - 4.2) < .16) if i % 2 == 0 else (np.abs(np.hypot((p.Z - 4.2) * 1.3, p.Y - 10 - i * .68) - .32) < .16) & (np.abs(p.X - s * 2.2) < .16), GILD, .55, .05)
        p.put(p.ball(s * 2.2, 12.9, 4.2, .42, .6, .42), None, .8, .05, glow=True, dyed=True)
        parts.append(p)
    return parts


# ---- what cannot be made

GUMS = ramp('2a0412', '5c0c24', '94203c', 'c8485c', 'ff9c9c', n=9)
TOOTH = ramp('8a7448', 'c8b484', 'f0e4c0', 'fffdf0', n=7)


def mimic_pack():
    m = Model('PACK', (-4.6, 3, 2, 4.6, 12.4, 8))
    chest = m.soft(-3.7, 4.6, Z, 3.7, 11.2, 6.3, (.4, .4, .4))
    wood = lambda X, Y, Z_: .46 - .2 * (np.abs(Y * .62 % 1) < .16) + .07 * np.sin(X * 2.3 + np.floor(Y * .62) * 4) + .04 * np.sin(X * 7)
    m.put(chest, OAK, wood, .1)
    m.cut(m.box(-3.2, 4, 2.6, 3.2, 6.0, 5.8)); m.put(m.box(-3.25, 5.4, 2.5, 3.25, 6.1, 5.9), GUMS, .3)
    m.paint(m.box(-3.3, 4.5, 2.4, 3.3, 6, 5.95), GUMS, .4)
    rim = chest & (m.Y < 5.3) | chest & (m.Y > 10.5)
    m.paint(rim, IRONS, .42, .1)
    for x in (-3.1, 3.1): m.put(m.over(chest) & (np.abs(m.X - x) < .62) & (m.Z > 2.4), IRONS, .48, .1)
    for x in (-3.1, 3.1):
        for y in (5.5, 7.8, 10.2): m.put(m.ball(x, y, 6.65, .3), IRONS, .75, 0)
    for x in np.linspace(-2.9, 2.9, 6): spike(m, (x, 4.95, 6.05), (x + .1 * x / 3, 3.35 + .35 * (abs(x) > 2.5), 6.3), .4, TOOTH, .6)
    for z in (3.3, 4.6):
        for s in (-1, 1): spike(m, (s * 3.45, 4.9, z), (s * 3.55, 3.6, z), .36, TOOTH, .5)
    j = Model('JAW', (-4.6, .3, 1.8, 4.6, 6.4, 8), pivot=(0, 4.5, 2.3))
    q = ((j.Y - 4.5) / 3.3) ** 2 + ((j.Z - 4.1) / 2.4) ** 2
    lid = (np.abs(j.X) < 3.8) & (q < 1) & (j.Y < 4.5) & (j.Z > 2.0)
    j.put(lid, OAK, lambda X, Y, Z_: .5 - .2 * (np.abs(np.arctan2(Y - 4.5, Z_ - 4.1) * 1.9 % 1) < .14) + .07 * np.sin(X * 2.3), .1)
    j.cut((np.abs(j.X) < 3.2) & (((j.Y - 4.5) / 2.6) ** 2 + ((j.Z - 4.1) / 1.75) ** 2 < 1)); j.paint((np.abs(j.X) < 3.3) & (((j.Y - 4.5) / 2.75) ** 2 + ((j.Z - 4.1) / 1.95) ** 2 < 1), GUMS, .38)
    j.paint(j.Y > 3.85, IRONS, .42, .1); j.paint((j.Y > 3.8) & (np.abs(j.X) < 3.3) & (j.Z < 5.9) & (j.Z > 2.4), GUMS, .38)
    for x in (-3.15, 3.15): j.put(j.over(lid) & (np.abs(j.X - x) < .62) & (j.Y < 4.4) & (j.Z > 2.2), IRONS, .48, .1)
    # two eyes that never close
    for s in (-1, 1):
        j.put(j.ball(s * 1.45, 2.9, 6.0, 1.02, .92, .75), GUMS, .3); j.put(j.ball(s * 1.45, 2.95, 6.2, .76, .66, .74), ramp('d88010', 'ffd040', 'ffffc0', n=6), lambda X, Y, _: .9 - .5 * np.hypot(X - s * 1.45, Y - 2.95), .05, glow=True)
        j.put(j.ball(s * 1.45, 2.95, 6.8, .2, .56, .3), DARK, .05, 0)
        j.put((np.abs(j.Y - 1.95 - .32 * (1.45 - np.abs(j.X))) < .3) & (np.abs(j.X - s * 1.45) < 1.1) & (j.Z > 5.4) & (j.Z < 6.95), IRONS, .5, .08)
    for x in np.linspace(-2.4, 2.4, 5): spike(j, (x, 4.2, 6.1), (x, 5.75, 6.35), .42, TOOTH, .65)
    t = Model('SWING', (-1.6, 4.4, 4.6, 2.8, 11, 8.6), pivot=(.5, 4.9, 5.9), reach=.5)
    t.put(t.tube([(.4, 5.2, 4.9), (.5, 4.85, 6.3), (.75, 6.3, 7.1), (.9, 8.2, 7.05), (1.4, 9.7, 7.5)], .82, .5, (1, 1, .55)), GUMS, lambda X, Y, Z_: .68 - .22 * (np.abs(X - .5 - (Y - 5) * .14) < .16), .1)
    return [straps(HIDE, IRONS), m, j, t]


RUNE = ramp('1060d0', '40b8ff', 'c0f4ff', n=5)


def dwarven_pack():
    m = Model('PACK', (-5.8, -2, 2, 5.6, 13, 7.6))
    box_ = m.soft(-3.6, 1.9, Z, 3.6, 11.2, 5.9, (.9, .9, .9), 1.2)
    m.put(box_, IRONS, .34, .12)
    # frame of gold with knots between
    front = m.over(box_) & (m.Z > 2.4)
    w, y = np.abs(m.X), m.Y
    m.put(front & ((w > 2.75) | (y < 2.7) | (y > 10.4) | (np.abs(y - 6.5) < .4)), GILD, .5, .08)
    m.paint((m.Z > 5.6) & (np.abs(w - 3.05) < .15) & (np.floor(y * 2) % 2 == 0), IRONS, .3, 0)
    for cy in (4.6, 8.5):
        k = np.abs(np.sin(m.X * 2.05 + (y - cy) * 2.05)) < .28; l = np.abs(np.sin(m.X * 2.05 - (y - cy) * 2.05)) < .28
        m.put(front & (m.Z > 5.6) & (w < 2.5) & (np.abs(y - cy) < 1.5) & (k | l), GILD, np.where(k & ~l | (np.floor((m.X + y) * .65) % 2 == 0), .48, .34), .06)
    for x in (-3.05, 3.05):
        for yy in (2.4, 6.5, 10.7): m.put(m.ball(x, yy, 6.15, .46, .46, .38), GILD, .8, 0)
    # the stone of the clan is the lock
    d = w + np.abs(y - 6.5)
    m.put((d < 2.1) & (m.Z > 5.6) & (m.Z < 6.75), GILD, .55, .06); m.put((d < 1.5) & (m.Z > 5.6) & (m.Z < 6.8), IRONS, .2, .05)
    m.put((d < 1.15) & (m.Z > 5.6) & (m.Z < 7.05 - .35 * d), RUNE, lambda X, Y, _: .6 - .3 * (np.abs(X + (Y - 6.5) * .4) < .16), .15, glow=True)
    m.halo = [0, 6.5, 7, 2.6, 0x40B0FF]
    roll(m, .95, 4.3, 1.25, -3.9, 3.9, WOOL, None, (-2.2, 2.2), HIDE); m.paint((np.hypot(m.Y - .95, m.Z - 4.3) < 1.3) & (m.Y < 2) & (m.noise > .6), HIDE, .65, .3)
    # the pick of a miner
    m.put(m.tube([(-4.3, 11.6, 4.3), (-4.45, -.6, 4.6)], .3), OAK, lambda X, Y, _: .5 + .12 * (np.floor(Y * 1.5) % 2) * (Y > 8), .1)
    m.put(m.tube([(-4.45, 1.3, 7.4), (-4.45, -.2, 6.2), (-4.45, -.7, 4.6), (-4.45, -.1, 3.1), (-4.45, .7, 2.4)], .5, .5, (.8, 1, 1)), IRONS, .6, .08); m.put(m.box(-4.95, -1.1, 4.1, -3.95, .1, 5.1), GILD, .55, .06)
    for yy in (4.2, 8.8): m.put(m.box(-4.9, yy, 3.7, -3.5, yy + .6, 5.0), HIDE, .5)
    # mug at the other side
    p = Model('SWING', (3.5, 6.0, 3, 6, 10.4, 5.6), pivot=(4.4, 6.3, 4.2), reach=.9)
    c = np.hypot(p.X - 4.5, p.Z - 4.2)
    p.put((c < .95) & (p.Y > 7.4) & (p.Y < 9.8), OAK, lambda X, Y, Z_: .5 - .14 * (np.floor(np.arctan2(Z_ - 4.2, X - 4.5) * 2.4) % 2), .08); p.cut((c < .62) & (p.Y < 8.6))
    for yy in (7.7, 9.3): p.put((c < 1.05) & (c > .7) & (np.abs(p.Y - yy) < .2), GILD, .6, .05)
    p.put((np.abs(np.hypot(p.X - 5.4, p.Y - 8.5) - .55) < .2) & (np.abs(p.Z - 4.2) < .2) & (p.X > 5.3), GILD, .55, .05); p.put(p.tube([(4.4, 6.2, 4.2), (4.5, 7.5, 4.2)], .18), ROPE, .5)
    return [straps(HIDE, GILD, 1.3), m, p]


NIGHT = ramp('06040e', '120c24', '241a42', '42306e', '8a6cc4', n=9)
VIOLET = ramp('6a18d8', 'b060ff', 'f0d0ff', n=5)


def void_pack():
    m = Model('PACK', (-5.4, -2.6, 2, 5.4, 13.2, 8.2))
    # a tall lens of night with a rim
    d = (np.abs(m.X) / 3.7) ** 1.7 + (np.abs(m.Y - 5.6) / 6.0) ** 1.7
    m.put((d < 1) & (m.Z > Z) & (m.Z < 3.6), NIGHT, .42, .14)
    m.put((d < 1) & (d > .72) & (m.Z > Z) & (m.Z < 4.3), NIGHT, lambda X, Y, _: .62 + .1 * np.sin(np.arctan2(Y - 5.6, X) * 10), .14)
    m.put((d < .74) & (d > .64) & (m.Z > 3) & (m.Z < 4.0), VIOLET, .5, .4, glow=True)
    # stars far away
    m.paint((d < .6) & (m.Z > 3.3) & (m.noise > .965), VIOLET, .95, 0, glow=True); m.paint((d < .62) & (m.Z > 3.3) & (np.abs(m.X * .9 + (m.Y - 5.6) * .55 + .5 * np.sin(m.Y)) < .5) & (m.noise > .45), CRYSTAL, .25, .3, glow=True)
    # claws that hold what floats in the middle
    for sx in (-1, 1):
        for sy, l in ((-1, 1), (1, 1)): m.put(m.tube([(sx * 2.6, 5.6 + sy * 3.6, 3.6), (sx * 3.0, 5.6 + sy * 3.1, 5.2), (sx * 2.2, 5.6 + sy * 2.2, 6.7), (sx * 1.35, 5.6 + sy * 1.5, 7.1)], .72, .12), NIGHT, lambda X, Y, Z_: .4 + .09 * Z_ - .2, .08)
    for y0, y1 in ((-.2, -2.2), (11.4, 13.0)): spike(m, (0, y0, 3.2), (0, y1, 3.5), .6, NIGHT, .6)
    core = Model('SPIN', (-1.8, 3.1, 3.6, 1.8, 8.1, 7.2), pivot=(0, 5.6, 5.4), halo=[0, 5.6, 5.4, 5.4, 0x9A4CFF])
    c = np.abs(core.X) + np.abs(core.Z - 5.4) + np.abs(core.Y - 5.6) * .62
    core.put(c < 1.42, VIOLET, lambda X, Y, Z_: .45 + .3 * np.sign((X) * (Z_ - 5.4)) * .6 - .06 * (Y - 5.6), .08, glow=True)
    parts = [straps(NIGHT, CRYSTAL), m, core]
    for i, (x, y, z, r) in enumerate(((-4.3, 2.0, 4.4, .75), (4.4, 3.6, 4.2, .6), (-4.2, 8.4, 4.4, .55), (4.1, 9.2, 4.6, .8))):
        f = Model('FLOAT', (x - 1.2, y - 1.8, z - 1.2, x + 1.2, y + 1.8, z + 1.2), pivot=(x * .9 + i, y, z), reach=1.6)
        f.put(np.abs(f.X - x) + np.abs(f.Z - z) + np.abs(f.Y - y + (f.X - x) * .4) * .55 < r, NIGHT, .55, .15); f.paint(np.abs(f.X - x - .1) + np.abs(f.Y - y) * .5 < .3, VIOLET, .5, .2, glow=True)
        parts.append(f)
    return parts


def herbalist_basket():
    m = Model('PACK', (-5.6, -4.4, 2, 5.6, 13, 8))
    r = np.interp(m.Y, [3.4, 11.4], [3.55, 2.75]); q = (np.abs(m.X) / r) ** 2.6 + (np.maximum(0, m.Z - 2.1) / (r * 1.12)) ** 2.6
    basket = (q < 1) & (m.Y > 3.6) & (m.Y < 11.4) & (m.Z > Z)
    s = np.arctan2(m.X, m.Z - 2.4) * 4; row, col = np.floor(m.Y / .75), np.floor(s / 1.0)
    over = (row + col) % 2 == 0; u, t = s % 1 - .5, (m.Y / .75) % 1 - .5
    m.put(basket, WICKER, np.where(over, .56 - .7 * np.abs(t) ** 2 - .35 * np.abs(u) ** 2, .36 - .3 * np.abs(u)), .12)
    m.put(m.over(basket) & over & (np.abs(t) < .4) & (m.Z > 2.4), WICKER, .56 - .4 * np.abs(u), .1)
    for y in (3.6, 11.2): m.put(nd.binary_dilation((q < 1.16) & (np.abs(m.Y - y) < .2) & (m.Z > Z), iterations=1) & (m.Z > Z), WICKER, lambda X, Y, _: .5 + .2 * np.sin(s * 4.5 + Y * 3), .06)
    m.cut((q < .72) & (m.Y < 4.6)); m.put((q < .74) & (m.Y > 4.3) & (m.Y < 4.8) & (m.Z > Z), ramp('1a120a', '3c2a16', '5c4424', n=5), .5, .3)
    # a cloth over the rim
    f = m.over(m.on, .25) & (m.Y > 3.2) & (m.Y < 5.4 + .9 * np.cos(m.X * 1.9)) & (np.abs(m.X + .9) < 1.8) & (m.Z > 3.4)
    m.put(f, WHITE, lambda X, Y, _: .62 + .08 * np.cos(X * 1.9), .06); m.paint(f & ((np.floor(m.X * 1.35) % 2 == 0) ^ (np.floor(m.Y * 1.35) % 2 == 0)), RED, .55, .08)
    # herbs, flowers and mushrooms
    for x, z, a, l in ((-2.6, 3.6, -118, 3.6), (-2.0, 4.9, -100, 3.2), (2.8, 3.4, -58, 3.8), (2.2, 4.8, -76, 3.0), (-.4, 3.4, -95, 4.3), (.9, 3.6, -80, 3.7), (-3.0, 4.2, -150, 2.4), (3.1, 4.4, -28, 2.5)): leaf(m, (x, 4.6, z), a, l, LEAF if l > 3 else MOSS)
    for x, y, z, colors, n in ((-1.7, -.2, 4.6, PINK, 5), (1.7, .6, 4.9, BLUE, 5), (3.6, 1.7, 4.2, AMBER, 6)):
        m.put(m.tube([(x * .7, 4.6, z), (x, y, z)], .17), LEAF, .4)
        for k in range(n):
            a = k * math.tau / n - 1.57; m.put(m.ball(x + .68 * math.cos(a), y + .68 * math.sin(a), z + .15, .5, .5, .34), colors, .66 - .1 * (k % 2), .06)
        m.put(m.ball(x, y, z + .4, .38), AMBER if colors is not AMBER else HIDE, .8, .05)
    m.put(m.tube([(.2, 4.6, 5.2), (.3, 2.6, 5.4)], .42), CREAM, .7); m.put(m.ball(.3, 2.4, 5.4, 1.25, .95, 1.1) & (m.Y < 2.75), RED, .52, .06); m.paint(((m.X - .3) ** 2 + (m.Y - 1.9) ** 2 < .12) | ((m.X + .4) ** 2 + (m.Y - 2.4) ** 2 < .06) | ((m.X - 1.05) ** 2 + (m.Y - 2.3) ** 2 < .06), WHITE, .9, 0)
    # a sickle at the side and a bunch that dries
    m.put(m.tube([(-3.9, 10.4, 4.0), (-4.2, 7.0, 4.2)], .32), OAK, .5); m.put(m.tube([(-4.2, 7.0, 4.2), (-4.9, 5.0, 4.4), (-4.4, 2.9, 5.4), (-4.2, 2.8, 6.9)], .36, .12, (.7, 1, 1)), SILVER, .66, .06)
    p = Model('SWING', (3, 6, 3, 5.4, 11.6, 5.6), pivot=(4.0, 6.4, 4.2))
    p.put(p.tube([(3.9, 6.2, 4.2), (4.1, 7.4, 4.2)], .16), ROPE, .5)
    for k, x in enumerate((-.5, 0, .5)): p.put(p.tube([(4.1, 7.2, 4.2), (4.1 + x, 9.6, 4.2 + .2 * (k % 2))], .2), MOSS, .5); p.put(p.ball(4.1 + x * 1.2, 10.2, 4.2 + .2 * (k % 2), .48, .85, .45), PURPLE, .6, .35)
    p.put(p.box(3.6, 7.6, 3.8, 4.6, 8.1, 4.7), ROPE, .65)
    return [straps(HIDE, BRASS), m, p]


FOREST = ramp('0e1c14', '1e3a26', '38603c', '64905c', 'b0cc94', n=9)


def quiver_pack():
    m = Model('PACK', (-6.2, -7, 2, 6.2, 12.6, 7.4))
    bag = m.soft(-2.5, 1.6, Z, 2.5, 10.6, 5.0, (1.2, 1.5, 1.3))
    m.put(bag, HIDE, .5, .12)
    flap(m, bag, 1.2, 5.0, FOREST, 2.0, 2.6)
    buckle(m, 0, 7.4, 1.2, 1.2)
    # a leaf of silver on the flap
    z = surface(m, 0, 3.6); t = np.clip((m.Y - 1.9) / 3.6, 0, 1); half = 1.05 * np.sin(np.pi * t) ** .8
    l = (np.abs(m.X) < half) & (m.Y > 1.9) & (m.Y < 5.5) & (m.Z > z - .6) & (m.Z < z + .4)
    m.put(l, SILVER, .62, .05); m.paint(l & ((np.abs(m.X) < .14) | (np.abs((m.Y - np.abs(m.X) * .8) * 1.4 % 1) < .22)), SILVER, .3, 0)
    for s in (-1, 1):
        lo, hi = np.array([s * 2.3, 11.6, 3.9]), np.array([s * 4.2, .6, 4.6]); d = (hi - lo) / np.linalg.norm(hi - lo); n = np.linalg.norm(hi - lo)
        g = (m.X - lo[0]) * d[0] + (m.Y - lo[1]) * d[1] + (m.Z - lo[2]) * d[2]
        q = np.sqrt((m.X - lo[0] - g * d[0]) ** 2 + (m.Y - lo[1] - g * d[1]) ** 2 + (m.Z - lo[2] - g * d[2]) ** 2); r = np.interp(g, [0, n], [.95, 1.45])
        m.put((q < r) & (g > 0) & (g < n), FOREST, lambda X, Y, _: .46 + .06 * np.sin(g * 2.2), .1)
        for a, b in ((0, .9), (4.6, 5.3), (n - 1.1, n + .1)): m.put((q < r + .24) & (g > a) & (g < b), HIDE, .55, .08)
        m.put((np.abs(g - n + .5) < .2) & (q < r + .45), SILVER, .7, .05); m.put((np.abs(g - .3) < .32) & (q < r + .4), SILVER, .6, .05)
        m.put((q < 1.1) & (g > n - .4) & (g < n + .15), DARK, .1, 0)
        side = np.array([-d[1], d[0], 0])
        for k, (u, w, long_) in enumerate(((-.62, .35, 3.0), (.1, -.45, 3.9), (.68, .3, 3.3), (0, .62, 2.5))):
            b = lo + d * (n - .5) + side * u + np.array([0, 0, w]); e = b + d * (long_ + .4) + side * u * .35
            m.put(m.tube([b, e], .17), WOOD, .62, .08)
            colors = [RED, WHITE, FOREST, AMBER][(k + (s > 0)) % 4]
            for turn in (0, 1):
                ax = side if turn == 0 else np.array([0, 0, 1.])
                h = (m.X - e[0]) * d[0] + (m.Y - e[1]) * d[1] + (m.Z - e[2]) * d[2]; v = (m.X - e[0]) * ax[0] + (m.Y - e[1]) * ax[1] + (m.Z - e[2]) * ax[2]
                o = np.sqrt(np.maximum(0, (m.X - e[0]) ** 2 + (m.Y - e[1]) ** 2 + (m.Z - e[2]) ** 2 - h * h - v * v))
                m.put((h < .1) & (h > -1.7) & (np.abs(v) < .55 * np.clip((h + 1.75) / .7, 0, 1)) & (o < .17), colors, .55 + .1 * (np.floor(h * 4) % 2), .05)
    # feathers that dangle
    p = Model('SWING', (-1.8, 8.8, 4, 1.8, 13.2, 6.4), pivot=(0, 9.2, 5.1), reach=.9)
    p.put(p.tube([(0, 8.9, 5.1), (0, 10.0, 5.2)], .16), ROPE, .5)
    for a, x, c in ((0, -.55, WHITE), (0, .55, RED)): feather(p, (x * .4, 9.7, 5.2 + x * .1), (x * 1.6, 12.6, 5.3 + x * .1), .55, c)
    p.put(p.ball(0, 9.8, 5.2, .36), TEAL, .7, .05)
    return [straps(HIDE, SILVER, chest=3.0), m, p]


GLASS = ramp('4a6a78', '8ab4bc', 'd0ecec', 'ffffff', n=7)


def bottle(m, x, y, z, r, h, colors, kind=0):
    """Stands with its foot at y."""
    q = np.hypot(m.X - x, m.Z - z)
    body = (q < r) & (m.Y > y - h) & (m.Y < y) if kind == 0 else m.ball(x, y - r, z, r, r, r) if kind == 1 else (q < np.interp(m.Y, [y - h, y], [.35, r])) & (m.Y > y - h) & (m.Y < y)
    top = y - (h if kind != 1 else 2 * r)
    m.put(body, colors, lambda X, Y, Z_: .4 + .3 * (Y - top) / (y - top) - .35 * (X - x) / r * .5, .12, glow=True)
    m.paint(body & (m.Y < top + (y - top) * .3), GLASS, .5, .1)
    m.paint(body & (np.abs(m.X - x + r * .55) < .16) & (m.Y > top + .3) & (m.Y < y - .4), GLASS, 1, 0)
    m.put((q < .4) & (m.Y > top - .7) & (m.Y < top + .15), GLASS, .6, .05); m.put((q < .34) & (m.Y > top - 1.1) & (m.Y < top - .5), WOOD, .7, .08)


def alchemist_rack():
    m = Model('PACK', (-5.4, -3.4, 2, 5.4, 12.6, 7.6))
    m.put(m.box(-3.6, .9, Z, 3.6, 11.4, 2.6), OAK, lambda X, Y, _: .34 - .14 * (np.abs(X * .7 % 1) < .16), .1)
    for y in (1.0, 4.3, 7.7, 11.0): m.put(m.box(-3.7, y - .28, Z, 3.7, y + .28, 5.6), OAK, lambda X, Y, Z_: .56 + .06 * np.sin(X * 3) - .15 * (np.abs(X * .3 % 1) < .05), .1)
    for x in (-3.65, 3.65): m.put(m.box(x - .32, .4, Z, x + .32, 11.8, 5.8), OAK, lambda X, Y, _: .5 + .08 * np.sin(Y * 2.6), .1)
    for x in (-3.65, 3.65):
        for y in (.6, 4.3, 7.7, 11.4): m.put(m.box(x - .48, y - .42, 2.4, x + .48, y + .42, 6.05), BRASS, .52, .07)
    pots = dict(red=ramp('80081c', 'd8243c', 'ff7c7c', n=6), blue=ramp('0c3cb0', '2c8cf0', '9ce4ff', n=6), green=ramp('0c7a30', '3cd060', 'c0ff9c', n=6), gold=ramp('b05a08', 'f8ac20', 'fff0a0', n=6), violet=ramp('5a10a0', 'b040f0', 'f0b0ff', n=6), teal=ramp('046a70', '20c8c0', 'c0fff0', n=6))
    for x, y, r, h, c, k in ((-2.3, 4.0, .95, 0, 'red', 1), (0, 4.0, .78, 1.6, 'gold', 0), (2.3, 4.0, 1.0, 1.9, 'green', 2), (-2.4, 7.4, .72, 1.8, 'violet', 0), (-.3, 7.4, 1.05, 0, 'teal', 1), (2.2, 7.4, .9, 1.8, 'blue', 2), (-2.1, 10.7, 1.1, 1.8, 'gold', 2), (.4, 10.7, .72, 1.5, 'red', 0), (2.4, 10.7, .98, 0, 'violet', 1)): bottle(m, x, y, 4.3, r, h, pots[c], k)
    # rails so that nothing falls out
    for y in (3.1, 6.5, 9.8): m.put(m.box(-3.6, y - .13, 5.45, 3.6, y + .13, 5.75), BRASS, .6, .06)
    # a still on the roof, with its pipe
    m.put(m.ball(-1.7, -.6, 4.4, 1.35, 1.3, 1.2), COPPER, .56, .08); m.put(m.box(-2.4, .3, 3.7, -1.0, .8, 5.1), DARK, .4); m.put((np.hypot(m.X + 1.7, m.Z - 4.4) < .55) & (m.Y > -2.4) & (m.Y < -1.6), COPPER, .7, .06)
    m.put(m.tube([(-1.7, -2.2, 4.4), (-.5, -2.7, 4.4), (1.0, -1.7, 4.4), (2.1, -.9, 4.4)], .34, .26), COPPER, .62, .08)
    bottle(m, 2.2, .7, 4.4, .85, 0, pots['teal'], 1)
    p = Model('SWING', (3.6, 3.6, 3, 6.2, 8.6, 5.8), pivot=(4.6, 4.0, 4.3), reach=1, halo=[4.7, 6.7, 4.3, 3.0, 0xF060E0])
    p.put(p.tube([(4.5, 3.8, 4.3), (4.7, 5.3, 4.3)], .15), ROPE, .5); bottle(p, 4.7, 7.6, 4.3, .92, 0, ramp('a01080', 'f050c8', 'ffc8f0', n=6), 1)
    m.halo = [0, 6, 6, 3.4, 0x60A0FF]
    return [straps(HIDE, COPPER), m, p]


ALL = dict(satchel=satchel, adventurer_pack=adventurer_pack, explorer_pack=explorer_pack, **{'dragon_pack_' + e: (lambda e=e: dragon_pack(e)) for e in ELEMENTS}, titan_pack=titan_pack,
           mimic_pack=mimic_pack, dwarven_pack=dwarven_pack, herbalist_basket=herbalist_basket, quiver_pack=quiver_pack, alchemist_rack=alchemist_rack, void_pack=void_pack)


def build(names=None):
    return {n: [p.json() for p in f()] for n, f in ALL.items() if names is None or n in names}
