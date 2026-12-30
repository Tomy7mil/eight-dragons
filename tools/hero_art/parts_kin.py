"""Humans, elves, dwarves and orcs."""
from parts_lib import *

GOLDEN, DARKHAIR, IRON, LEATHER = 'c89838', '3a2c26', '8a8e98', '6a4426'


def leaf_ear(s, pivot, rot, long, wide, bend, amp=.5, sharp=1.0, **more):
    """An ear like a leaf: a rim around a hollow that is darker and warmer. bend: how far the tip goes up."""
    e = s.add('HEAD', pivot, (-wide - abs(bend) - .5, -long - .5, -1), (wide + abs(bend) + .5, 2.2, 1), 2, rot, 'EAR', amp=amp, push=(.55, 0, 0), **more)
    t = -e.Y / long
    c = bend * np.clip(t, 0, 1) ** 2.2
    half = wide * np.interp(t, (-.2, -.1, .1, .28, .5, .75, .92, 1), (.2, .62, .98, 1, .80, .46 * sharp, .20 * sharp, .06))
    d = np.abs(e.X - c) / half
    shape = (d < 1) & (t < 1) & (t > -.2)
    # thicker at the root
    e.put(shape & (np.abs(e.Z) < .62 - .3 * np.clip(t, 0, 1)), 'M', lambda x, y, z: .50 + .07 * t, .03, soft=.08)
    hollow = (d < .62) & (t < .78) & (t > -.05)
    e.cut(hollow & (e.Z < -.12))
    e.tone(hollow & (e.Z < .13), lambda x, y, z: -.20 + .14 * t + .05 * (np.abs(x - c) < .15))
    e.tone(d > .72, .05)
    return e


def elf_long():
    s = Set()
    leaf_ear(s, (4.1, -3.7, .2), (-44, 8, 76), 8.6, 1.45, -1.5)
    # a leaf of metal on a little chain
    p = s.add('HEAD', (4.95, -2.3, .5), (-1.2, 0, -.8), (1.3, 3.2, .8), 2, kind='HANG', swing=1.4, push=(.7, 0, 0))
    p.put(p.box(-.13, 0, -.13, .13, .9, .13), 'A', lambda x, y, z: .55 + .25 * np.sign(np.sin(y * 12)))
    t = (p.Y - .8) / 2.1
    p.put((np.abs(p.X) < .8 * np.sin(np.clip(t, 0, 1) * np.pi) ** .8 + .02) & (t > 0) & (t < 1) & (np.abs(p.Z) < .2), 'A', lambda x, y, z: .62 - .22 * t + .22 * (np.abs(x) < .13))
    # a fine circlet with a drop on the brow
    s.pair()
    c = s.add('HEAD', (0, 0, 0), (-4.9, -7.4, -4.9), (4.9, -4.4, 4.9), 2, hide='dressed')
    q, a = np.maximum(np.abs(c.X), np.abs(c.Z)), np.where(np.abs(c.X) > np.abs(c.Z), 4.6, np.abs(c.X)) / 4.6
    c.put((q > 4.52) & (q < 4.8) & (np.abs(c.Y + 6.6 - 1.1 * (1 - a) ** 2 * (c.Z < 0)) < .19), 'A', lambda x, y, z: .55 + .10 * np.sin((x + z) * 3))
    d = s.add('HEAD', (0, -5.1, -4.8), (-.6, -.7, -.4), (.6, 1.1, .4), 2, push=(0, 0, -.6))
    d.put(np.abs(d.X) / .5 + np.abs(d.Y - .1) / .85 + np.abs(d.Z) / .6 < 1, 'A', lambda x, y, z: .74 - y * .2, glow=True)
    return s.middle()


def elf_dawn():
    s = Set()
    e = leaf_ear(s, (3.9, -4.3, .3), (-30, 14, 42), 6.4, 1.6, -.7, amp=.7)
    # two cuffs over the rim
    for y in (2.3, 3.2): e.put((np.abs(e.Y + y) < .26) & (np.abs(e.X + .05) < 1.75) & (np.abs(e.Z) < .7), 'A', lambda x, y, z: .60 + .12 * np.sin(x * 4))
    s.pair()
    # laurel: two branches of leaves that meet in front
    for q in range(6):
        a = math.radians(16 + q * 27)
        x, z = 4.72 * math.sin(a), -4.72 * math.cos(a)
        k = max(abs(math.sin(a)), abs(math.cos(a)))
        x, z = x / k * .985, z / k * .985
        l = s.add('HEAD', (x, -6.35 - .10 * q, z), (-.9, -2.5, -.4), (.9, .3, .4), 2, (-13, -math.degrees(a), 48 - 3 * q), push=(.62 * math.sin(a), 0, -.62 * math.cos(a)))
        t = -l.Y / 2.35
        l.put((np.abs(l.X) < .78 * np.sin(np.clip(t * .93 + .07, 0, 1) * np.pi) ** .75) & (np.abs(l.Z) < .25), 'A', lambda x, y, z: .52 + .16 * t + .2 * (np.abs(x) < .13) - .08 * (x > .13), .06)
    s.pair()
    b = s.add('HEAD', (0, -6.1, -4.62), (-5, -.4, -.3), (5, .4, 9.6), 2, push=(0, 0, -.62), hide='dressed')
    band = (np.abs(b.Y) < .26) & (np.maximum(np.abs(b.X), np.abs(b.Z - 4.62)) > 4.55) & (np.maximum(np.abs(b.X), np.abs(b.Z - 4.62)) < 4.8)
    b.put(band, 'A', lambda x, y, z: .36 + .12 * np.sin((x + z) * 5))
    g = s.add('HEAD', (0, -6.5, -4.9), (-.8, -1.2, -.5), (.8, 1.2, .5), 2, push=(0, 0, -.6))
    g.put(np.abs(g.X) / .72 + np.abs(g.Y) / 1.1 + np.abs(g.Z) / .9 < 1, 'c8fff0', lambda x, y, z: .55 - x * .2 - y * .2, glow=True)
    return s.middle()


def elf_moon():
    s = Set()
    e = leaf_ear(s, (4.0, -3.4, .1), (-16, 0, 100), 8.2, 1.7, .9, amp=1)
    s.pair()
    # rings through the lower rim
    for q, d in enumerate((2.6, 3.7, 4.8)):
        h = s.add('HEAD', (1.45 - .2 * q, -d, 0), (-.9, -.9, -.4), (.9, .9, .4), 2, (0, 90, 0), parent=e)
        r = np.hypot(h.X, h.Y)
        h.put((r < .72) & (r > .3) & (np.abs(h.Z) < .13), 'A', lambda x, y, z: .60 - y * .22)
    s.pair()
    # a crescent on the brow, held by a fine chain
    m = s.add('HEAD', (0, -6.0, -4.75), (-1.6, -1.6, -.4), (1.6, 1.6, .4), 2, push=(0, 0, -.62))
    m.put((np.hypot(m.X, m.Y) < 1.35) & (np.hypot(m.X, m.Y + .75) > 1.02) & (np.abs(m.Z) < .3), 'A', lambda x, y, z: .66 - np.abs(x) * .12)
    m.put(m.ball(0, -.25, 0, .42), 'd8f0ff', .7, glow=True)
    c = s.add('HEAD', (0, 0, 0), (-4.9, -7.6, -4.9), (4.9, -5.2, 4.9), 2, hide='dressed')
    q = np.maximum(np.abs(c.X), np.abs(c.Z))
    c.put((q > 4.52) & (q < 4.8) & (np.abs(c.Y + 6.6 - .6 * (1 - np.where(np.abs(c.X) > np.abs(c.Z), 4.6, np.abs(c.X)) / 4.6)) < .14), 'A', lambda x, y, z: .5 + .16 * np.sign(np.sin((x + z) * 6)))
    s.middle()
    prev = None
    for i in range(3):
        b = s.add('HEAD', (4.7, -3.6, -2.6) if i == 0 else (0, 2.4, 0), (-.9, -.2, -.9), (.9, 3.2, .9), 2, kind='HANG', parent=prev, i=i, n=3, swing=.8, **({'push': (.6, 0, -.3)} if i == 0 else {}))
        plait(b, .62 - .06 * i, 2.4, 'd8dce8')
        if i == 2:
            b.put((np.hypot(b.X, b.Z) < .72) & (np.abs(b.Y - 1.7) < .3), 'A', .62)
            b.put((np.hypot(b.X, b.Z) < .45 - .1 * (b.Y - 2)) & (b.Y >= 2) & (b.Y < 3.2), 'd8dce8', .5)
        prev = b
    return s.pair()


def plait(b, r, long, paint, v=.5, y0=0):
    """Hair of three strands: beads that lean to one side and the other."""
    w = 1.15
    k = (b.Y - y0) / w
    side = np.sign(np.sin(k * np.pi))
    lean = np.abs((k % 1) - .5) * 2
    m = (np.hypot((b.X - side * r * .28 * (1 - lean)) / 1.0, b.Z / .9) < r * (1.08 - .30 * lean ** 2)) & (b.Y >= y0) & (b.Y < y0 + long)
    b.put(m, paint, lambda x, y, z: v + .14 - .30 * lean ** 2 + .08 * np.sin((x * side + y) * 9), .06, soft=.05)
    return b


# ---- humans

def human_scarf():
    s = Set()
    c = s.add('BODY', (0, 0, 0), (-6, -1.6, -5), (6, 3.6, 5), 4, grow=(1.12, 1, 1.28))
    side = np.abs(c.X) / 4.3 > np.abs(c.Z) / 2.4
    dist = np.hypot(np.maximum(np.abs(c.X) - 4.0, 0), np.maximum(np.abs(c.Z) - 2.1, 0))
    dist = np.where((np.abs(c.X) < 4.0) & (np.abs(c.Z) < 2.1), -1, dist)
    # two turns, the lower one hangs in front
    sag = np.where(c.Z < 0, 1.0 * (1 - (c.X / 5) ** 2), 0)
    for y0, r, k in ((1.55, 1.05, 1.0), (.2, 1.3, .6)):
        y = c.Y - y0 - sag * k
        m = (((dist - .35) / r) ** 2 + (y / 1.05) ** 2 < 1) & (dist > 0)
        crease = np.sin(y * 4.2 + (c.X + c.Z * .8) * .9 + k * 5)
        c.put(m, 'M', lambda x, yy, z: .50 + .11 * crease - .07 * y, .05)
        c.put(m & (np.abs(y - .55 + .12 * c.X * np.sign(c.Z)) < .30) & (k == 1.0), 'A', lambda x, yy, z: .52, .05)
    c.cut((c.Y < 0) & (np.abs(c.X) < 4.1) & (np.abs(c.Z) < 4.1))
    # the knot and two ends in the wind
    q = s.add('BODY', (2.3, 1.3, 3.1), (-1.4, -1.4, -1.2), (1.4, 1.4, 1.2), 4, (0, 0, 20), push=(0, 0, .8), by='pack')
    q.put(q.ball(0, 0, 0, 1.25, 1.05, .95), 'M', lambda x, y, z: .52 + .12 * np.sin(y * 3 + x * 2), .05)
    def strip(p, i, t, m):
        band = ((t > .70) & (t < .76)) | ((t > .81) & (t < .87))
        p.put(m, 'M', lambda x, y, z: .50 + .07 * np.sin(x * 2.6 + t * 6) - .06 * t, .06)
        p.put(m & band, 'A', .54, .05)
        # threads at the end
        p.cut((t > .955) & (np.floor(p.X / .5 + 40) % 2 == 0))
    cloth(s, (2.5, 1.7, 3.3), 6, 2.15, lambda t: 1.15 + .35 * t, strip, rest=3, phase=0, first=(16, 0, -7), by='pack')
    cloth(s, (1.8, 1.8, 3.1), 5, 1.9, lambda t: 1.05 + .30 * t, strip, rest=2, phase=2, first=(12, 0, 12), by='pack')
    return s.middle()


def human_sash():
    s = Set()
    c = s.add('HEAD', (0, 0, 0), (-5.2, -8.6, -5.4), (5.2, -5.4, 5.2), 2, hide='dressed')
    q = np.maximum(np.abs(c.X), np.abs(c.Z))
    a = np.where(np.abs(c.X) > np.abs(c.Z), c.Z, c.X)
    front = c.Z < -4.3
    band = (q > 4.52) & (q < 4.8) & (np.abs(c.Y + 6.3) < .56)
    c.put(band, 'A', lambda x, y, z: .50 + .13 * (y < -6.6) - .12 * (np.abs(y + 6.3) < .2) + .04 * np.sin(a * 6))
    # points: a high one in the middle
    for x0, h in ((0, 1.7), (-2, 1.05), (2, 1.05), (-3.7, .65), (3.7, .65)):
        c.put(front & (q > 4.52) & (q < 4.8) & (c.Y < -6.6) & (c.Y > -6.8 - h * (1 - np.abs(c.X - x0) / .85)), 'A', lambda x, y, z: .60)
    c.put(c.ball(0, -6.7, -5.0, .62, .8, .36), 'M', lambda x, y, z: .66 - x * .25 - (y + 6.7) * .2, glow=True)
    for x0 in (-2, 2): c.put(c.ball(x0, -6.35, -4.95, .3, .3, .25), 'M', .62, glow=True)
    # the sash, in two pieces for the waist
    for lo, hi in ((-.6, 6.8), (6.8, 12.4)):
        b = s.add('BODY', (0, lo if lo > 0 else 0, 0), (-5.2, (lo if lo < 0 else 0), -3.2), (5.2, hi - (lo if lo > 0 else 0), 3.2), 4, grow=(1.18, 1, 1.42))
        y = b.Y + (lo if lo > 0 else 0)
        mid = 4.6 - 8.6 * y / 11
        d = (b.X - mid) * .79
        m = around(b, .75, .1) & (np.abs(d) < 1.45) | ((np.abs(b.X) < 4.75) & (b.X > 1.9) & (np.abs(b.Z) < 2.75) & (y < 0) & (y > -.6))
        b.put(m, 'M', lambda xx, yy, zz: .50 + .10 * np.sin(d * 3.6 + y * .3), .05)
        b.put(m & (np.abs(np.abs(d) - 1.2) < .27), 'A', .52, .05)
    # brooch
    g = s.add('BODY', (1.35, 4.3, -2.85), (-1.5, -1.5, -.7), (1.5, 1.5, .5), 2, push=(.2, 0, -1.4))
    r, w = np.hypot(g.X, g.Y), np.arctan2(g.X, g.Y)
    g.put((r < 1.05 + .28 * np.cos(w * 8)) & (np.abs(g.Z) < .3), 'A', lambda x, y, z: .60 - y * .10 + .06 * np.cos(w * 8))
    g.put(g.ball(0, 0, -.25, .55, .55, .4), 'M', lambda x, y, z: .66 - y * .3 - x * .2, glow=True)
    def strip(p, i, t, m):
        p.put(m, 'M', lambda x, y, z: .48 + .08 * np.sin(x * 3), .05)
        p.put(m & (np.abs(np.abs(p.X) - 1.0) < .27) | m & (t > .86), 'A', .52, .05)
        p.cut((t > .97) & (np.floor(p.X / .5 + 40) % 2 == 0))
    k = s.add('BODY', (-4.4, 10.4, 0), (-1, -1.2, -1.3), (.8, 1.2, 1.3), 4, grow=(1.18, 1, 1.42))
    k.put(k.ball(0, 0, 0, .9, 1.0, 1.2), 'M', lambda x, y, z: .54 + .1 * np.sin(y * 4), .05)
    cloth(s, (-4.9, 10.8, -.5), 4, 2.0, lambda t: 1.15 + .25 * t, strip, rest=1, phase=1, first=(2, 90, 0), kind='SWAY', amp=.7)
    return s.middle()


def human_cape():
    s = Set()
    # a shoulder of steel: three plates that lie over each other
    p = s.add('LEFT_ARM', (1.1, -.4, 0), (-3.4, -4, -4), (4, 4.4, 4), 4, grow=(1.18, 1.1, 1.24))
    q = ((np.abs(p.X - .15) / 2.75) ** 4 + (np.abs(p.Z) / 2.75) ** 4 + (np.minimum(p.Y, 0) / -3.0) ** 4) ** .25
    for j, (y0, y1, r) in enumerate(((1.5, 3.4, 1.0), (-.1, 1.9, 1.10), (-4, .5, 1.20))):
        rim = y1 + .5 * (np.abs(p.Z) < 1.2) - .25 * (np.abs(p.Z) > 2.4)
        m = (q < r) & (q > r - .24) & (p.Y > y0) & (p.Y < rim) & (p.X > -2.4)
        p.put(m, 'A', lambda x, y, z: .46 + .06 * (y < y0 + 1) - .02 * j, .05)
        p.put(m & (p.Y > rim - .5), 'A', .68, .04)
        for z in (-1.75, 1.75): p.put(p.ball(2.75 * r + .1, y1 - 1.0, z, .42), 'A', .78, 0)
    # a crest of cloth
    p.put((np.abs(p.X - .15) < .5) & (q >= 1.18) & (p.Y < -1.2) & (((p.X * 0) + (p.Z / 3.4) ** 2 + (p.Y / 4.4) ** 2) < 1), 'M', lambda x, y, z: .5 + .12 * np.sin(z * 5), .06)
    # a strap over the chest
    b = s.add('BODY', (0, 0, 0), (-5, -.6, -3), (5, 6.9, 3), 4, grow=(1.18, 1, 1.42))
    d = (b.X - (4.2 - 9.4 * b.Y / 7.2)) * .62
    b.put(around(b, .7, .1) & (np.abs(d) < .62), '5a3a26', lambda x, y, z: .5 + .12 * (np.abs(d) > .36), .06)
    g = s.add('BODY', (1.9, 1.75, -2.6), (-1, -1, -.6), (1, 1, .5), 2, (0, 0, 38), push=(.3, 0, -1.35))
    g.put((np.maximum(np.abs(g.X), np.abs(g.Y)) < .82) & (np.maximum(np.abs(g.X), np.abs(g.Y)) > .42) & (np.abs(g.Z) < .3) | (np.abs(g.X) < .16) & (np.abs(g.Y) < .7) & (np.abs(g.Z) < .2), 'A', .64)
    # half a cape
    def strip(p, i, t, m):
        fold = np.sin(p.X * 1.9 + .9) * .5 + np.sin(p.X * 3.3) * .25
        p.put(m, 'M', lambda x, y, z: .49 + .15 * fold * (.4 + .6 * t) - .05 * t, .05)
        edge = np.abs(p.X) > 2.35 + 1.05 * t
        p.put(m & (edge | (t > .915)) & (t < .96), 'A', lambda x, y, z: .52 + .05 * fold, .05)
        if i == 0: p.put(m & (p.Y < .8), 'A', .56, .05)
    cloth(s, (2.6, .4, 2.75), 7, 2.35, lambda t: 2.75 + 1.1 * t, strip, rest=1.5, phase=0, first=(6, 0, 0), end=.45, push=(.2, 0, 1.1), by='back')
    return s.middle()


# ---- dwarves

def strands(p, lean=0.0, k=5.2):
    x = p.X + lean * p.Y
    return .11 * np.sin(x * k + .8 * np.sin(p.Y * 1.3)) + .05 * np.sin(x * k * 2.3 + p.Y)


def beard_face(s, sides=True, low=.8):
    """What grows on the jaw itself, from ear to ear."""
    f = s.add('HEAD', (0, 0, 0), (-5.4, -4.6, -5.6), (5.4, low + .3, 1.2), 4, push=(0, .1, -.6), grow=(1.13, 1, 1))
    q = np.maximum(np.abs(f.X), -f.Z)
    line = np.interp(np.abs(f.X), (0, 1.0, 1.9, 2.8, 4), (-1.15, -1.15, -1.9, -2.6, -3.0))
    m = (f.Z < -4.0) & (np.abs(f.X) < 4.3) & (f.Z > -5.3 + .12 * np.abs(f.X) - .1 * (f.Y > -.6)) & (f.Y > line) & (f.Y < low)
    # the sides go up to the ears
    m |= (np.abs(f.X) > 4.0) & (np.abs(f.X) < 4.95 - .5 * (f.Z > -1.5)) & (f.Z < .1) & (f.Z > -4.6) & (f.Y > -3.0 - .75 * np.maximum(0, f.Z + 2.4)) & (f.Y < .1 - .95 * np.maximum(0, f.Z + 3.4) + .3 * np.sin(f.Z * 5))
    f.put(m, 'M', lambda x, y, z: .50 + strands(f, .1 * np.sign(x)) - .03 * y, .08)
    f.cut((f.Y > 0) & (f.Z > -4.0))
    return f


def brows(s, thick=.62, lean=-11):
    b = s.add('HEAD', (2.2, -5.15, -4.6), (-1.9, -1, -.8), (2.6, 1, .5), 2, (0, 0, lean), push=(0, 0, -.6))
    m = (np.abs(b.Y + .06 * b.X ** 2 * .5) < thick * (1 - .10 * np.abs(b.X))) & (b.Z > -.45) & (b.X > -1.55) & (b.X < 2.2)
    b.put(m, 'M', lambda x, y, z: .46 + .15 * np.sin(x * 6 + y * 5), .08)


def moustache(s, pts, r=(.62, .72, .5, .15)):
    m = s.add('HEAD', (0, 0, 0), (-.2, -4.2, -6.6), (6.4, 3.4, -3.9), 2, push=(0, .05, -.62))
    k, t = m.curve(pts, r)
    m.put(k, 'M', lambda x, y, z: .55 + .13 * np.sin(m.near * 7 + t * 5) - .10 * t, .06)
    return m


def ring(p, y, r, w=.36, gem=False):
    d = np.hypot(p.X, p.Z)
    p.put((d < r) & (np.abs(p.Y - y) < w), 'A', lambda x, yy, z: .56 + .16 * (np.abs(yy - y) > w * .55) - .05 * x, .05)
    if gem: p.put(p.ball(0, y, -r, .4, .4, .3), 'e8f6ff', .6, glow=True)


def braids(s, pivot, n, step, r, end=1.0, rings=(), front=True, swing=1, kind='HANG', bone='HEAD', first=(0, 0, 0), rest=0, push=(0, 0, -.7), paint='M', unit=3, **more):
    prev = None
    for i in range(n):
        w = r(i / n) + .6
        last = i == n - 1
        p = s.add(bone, pivot if i == 0 else (0, step, 0), (-w, -.4, -w), (w, step + (1.9 * end if last else .3), w), unit, first if i == 0 else (rest, 0, 0), kind, prev, i=i, n=n, swing=swing,
                  **({'front': True} if front else {}), **({'push': push} if i == 0 else {}), **more)
        plait(p, r((i + .5) / n), step + .3, paint, .48, -.2)
        if last:
            t = np.clip((p.Y - step) / (1.7 * end), 0, 1)
            p.put((np.hypot(p.X, p.Z) < r(1) * (1.15 - .95 * t ** 1.5)) & (p.Y >= step - .1) & (t < 1), paint, lambda x, y, z: .54 + .13 * np.sin(x * 8 + z * 5) - .16 * t, .08)
        for at, gem in rings:
            y = at * n * step - i * step
            if 0 <= y < step: ring(p, y, r(at) * 1.18 + .08, .42, gem)
        prev = p
    return prev


def dwarf_braid():
    s = Set()
    brows(s)
    moustache(s, [(0, -2.9, -4.6), (1.5, -2.85, -5.1), (2.9, -1.7, -5.3), (3.4, -.2, -5.2), (3.3, 1.2, -5.0)])
    braids(s, (3.1, .3, -4.7), 2, 2.1, lambda t: .56 - .08 * t, .7, ((.72, False),), swing=.9)
    s.pair()
    beard_face(s)
    # the fall of the beard turns into one thick plait
    f = s.add('HEAD', (0, .2, -4.55), (-3.4, -.6, -1.2), (3.4, 4.6, 1), 4, kind='HANG', i=0, n=5, swing=.7, front=True, push=(0, .1, -.9))
    t = np.clip(f.Y / 4.0, 0, 1)
    f.put((np.abs(f.X) < 3.1 - 1.9 * t ** 1.3) & (np.abs(f.Z) < .72 + .15 * t) & (f.Y < 4.1), 'M', lambda x, y, z: .50 + strands(f, .22 * np.sign(x)) - .05 * t, .08)
    prev = f
    for i in range(1, 4):
        p = s.add('HEAD', (0, 3.9 if i == 1 else 2.0, 0), (-1.8, -.5, -1.6), (1.8, 2.4 + (1.8 if i == 3 else 0), 1.6), 3, kind='HANG', parent=prev, i=i, n=5, swing=.7, front=True)
        r = 1.12 - .13 * i
        plait(p, r, 2.3, 'M', .48, -.2)
        if i == 3:
            q = np.clip((p.Y - 2) / 1.8, 0, 1)
            p.put((np.hypot(p.X, p.Z) < r * (1.2 - q ** 1.4)) & (p.Y > 1.9) & (q < 1), 'M', lambda x, y, z: .55 + .13 * np.sin(x * 8) - .16 * q, .08)
        ring(p, .2, r * 1.12 + .12, .5, i == 1)
        if i == 3: ring(p, 1.75, r * 1.05 + .1, .32)
        prev = p
    return s.middle()


def dwarf_twin():
    s = Set()
    brows(s, .7, -15)
    moustache(s, [(0, -2.8, -4.7), (1.6, -3.0, -5.3), (3.2, -2.0, -5.5), (4.0, -.4, -5.5), (3.7, 1.4, -5.3)], (.75, .85, .75, .3))
    braids(s, (1.75, .5, -4.85), 4, 2.35, lambda t: 1.02 - .22 * t, 1.0, ((.10, False), (.50, True), (.93, False)), swing=.75, first=(0, 0, -5))
    # side whiskers that end in a point
    w = s.add('HEAD', (4.5, -2.2, -2.2), (-.6, -.8, -1.4), (.8, 3.4, 1.4), 3, (0, 0, -8), kind='HANG', swing=.4, push=(.6, 0, 0))
    t = np.clip(w.Y / 3, 0, 1)
    w.put((np.abs(w.X) < .5) & (np.abs(w.Z) < 1.2 - 1.1 * t) & (w.Y < 3), 'M', lambda x, y, z: .50 + .13 * np.sin(z * 6) - .08 * t, .08)
    s.pair()
    beard_face(s, low=1.1)
    return s.middle()


def dwarf_fan():
    s = Set()
    brows(s, .66, -6)
    # points of the moustache curl up
    moustache(s, [(0, -2.9, -4.7), (1.7, -2.5, -5.3), (3.7, -2.0, -5.6), (5.2, -2.7, -5.5), (5.3, -3.9, -5.3), (4.6, -4.0, -5.2)], (.72, .82, .66, .45, .30, .12))
    # small plaits at the sides, inside the beard
    braids(s, (3.5, .2, -5.0), 3, 1.9, lambda t: .50 - .06 * t, .6, ((.35, False), (.92, False)), swing=.6, first=(0, 0, -6))
    s.pair()
    beard_face(s)
    prev = None
    for i, (h, w0, w1) in enumerate(((3.0, 3.5, 4.0), (3.0, 4.0, 3.9), (3.2, 3.9, 2.6))):
        p = s.add('HEAD', (0, .1, -4.5) if i == 0 else (0, (3.0, 3.0)[i - 1] - .1, 0), (-4.6, -.5, -1.3), (4.6, h + 1.8, 1), 4, kind='HANG', parent=prev, i=i, n=4, swing=.55, front=True, **({'push': (0, .1, -.9)} if i == 0 else {}))
        t = np.clip(p.Y / h, 0, 1)
        half = w0 + (w1 - w0) * t
        lock = np.abs(np.sin(p.X * 1.55 + .8))
        end = h + (.15 if i < 2 else 1.4 * lock - .35 * np.abs(p.X))
        thick = .85 * np.sqrt(np.clip(1.06 - (p.X / half) ** 2, 0, 1)) + .05
        p.put((np.abs(p.X) < half) & (np.abs(p.Z + .1) < thick) & (p.Y < end) & (p.Y > -.4), 'M', lambda x, y, z: .47 + .12 * lock + strands(p) * .8 - .04 * i, .08)
        prev = p
    # a clasp with a rune in the middle
    c = s.add('HEAD', (0, .5, -.95), (-1.8, -1.4, -.5), (1.8, 1.6, .7), 2, parent=s.parts[-2][0])
    c.put((np.abs(c.X) + np.abs(c.Y) * .75 < 1.45) & (np.abs(c.Z) < .3), 'A', lambda x, y, z: .52 + .14 * (np.abs(x) + np.abs(y) * .75 > 1.1), .04)
    c.put(((np.abs(c.X) < .16) & (np.abs(c.Y) < .9) | (np.abs(np.abs(c.X) - .3 - c.Y * .5) < .16) & (np.abs(c.Y) < .5)) & (c.Z < 0) & (c.Z > -.45), 'bff0ff', .6, glow=True)
    return s.middle()


# ---- orcs

def orc_ear(s, rot=(-14, 0, 74), long=4.6, wide=1.5, rings=2, notch=True):
    e = leaf_ear(s, (4.0, -3.9, .3), rot, long, wide, .25, amp=.8, sharp=1.25)
    if notch: e.cut((e.X > .35 + .5 * np.abs(e.Y + long * .55) * 1.6) & (e.Y < -1))
    for q in range(rings):
        h = s.add('HEAD', (-wide * .82 + .16 * q, -1.1 - 1.05 * q, 0), (-.8, -.8, -.4), (.8, .8, .4), 2, (0, 90, 0), parent=e)
        r = np.hypot(h.X, h.Y)
        h.put((r < .66) & (r > .28) & (np.abs(h.Z) < .13), 'A' if q or True else IRON, lambda x, y, z: .60 - y * .22)
    return e


def jaw(s):
    """The lower jaw stands out, the tusks grow out of it."""
    j = s.add('HEAD', (0, 0, 0), (-4.6, -2.0, -5.4), (4.6, .5, -3.0), 4, push=(0, .15, -.62))
    j.put((np.abs(j.X) < 3.6 - .5 * (j.Y > -.4)) & (j.Z < -4.0) & (j.Z > -4.95 + .1 * np.abs(j.X)) & (j.Y > -1.15) & (j.Y < .3), 'M', lambda x, y, z: .53 - .06 * y - .05 * np.abs(x) * .5, .07)
    return j


def tusk(s, x, high, r, lean=.35, cap=True, broken=False):
    t = s.add('HEAD', (x, -.9, -4.8), (-1.2, -high - .5, -1.7), (2.0, .7, 1.0), 2, push=(0, .15, -.62))
    m, k = t.curve([(0, .3, 0), (lean * .9, -high * .35, -.55), (lean * 1.6, -high * .72, -.5), (lean * 1.2, -high, -.1)], (r, r * .92, r * .6, .08 if not broken else r * .55))
    if broken: m &= t.Y > -high * .62 + .35 * np.sin(t.X * 6)
    t.put(m, 'ece0c0', lambda x, y, z: .42 + .24 * k, .04)
    if cap: t.put(m & (np.abs(k - .30) < .085) | (t.near < 1.22) & (np.abs(k - .30) < .06), 'A', .58)
    return t


def orc_topknot():
    s = Set()
    orc_ear(s)
    tusk(s, 2.3, 2.6, .56)
    s.pair()
    jaw(s)
    b = s.add('HEAD', (0, -8.2, .9), (-2.3, -4.6, -2.3), (2.3, .8, 2.3), 4, push=(0, -.8, 0))
    b.put(b.ball(0, .1, 0, 2.1, .9, 2.1), DARKHAIR, lambda x, y, z: .45 + .14 * np.sin(np.arctan2(x, z) * 9), .08)
    b.put((np.hypot(b.X, b.Z) < .95) & (b.Y > -1.7) & (b.Y < 0), 'A', lambda x, y, z: .50 + .16 * np.sin(y * 7.5), .05)
    b.put(b.ball(0, -2.7, 0, 1.55, 1.45, 1.55), DARKHAIR, lambda x, y, z: .48 + .15 * np.sin(np.arctan2(x, z) * 7 + y * 2), .08)
    # and what falls from it
    prev = None
    for i in range(4):
        w = (1.25, 1.3, 1.1, .8)[i]
        p = s.add('HEAD', (0, -10.9, 1.7) if i == 0 else (0, 2.3, 0), (-1.8, -.6, -1.4), (1.8, 2.7 + (1.3 if i == 3 else 0), 1.4), 4, (62, 0, 0) if i == 0 else ((-34, 0, 0), (-16, 0, 0), (-4, 0, 0))[i - 1], kind='HANG', parent=prev, i=i, n=4, swing=.8,
                  **({'push': (0, -.8, 0)} if i == 0 else {}))
        t = (i + p.Y / 2.3) / 4
        p.put((np.abs(p.X) < w * (1 - .25 * np.clip(t * 4 - 3, 0, 1.3))) & (np.abs(p.Z) < .75 - .2 * t) & (p.Y > -.4) & (p.Y < 2.45 + (1.4 * np.abs(np.sin(p.X * 2.8)) if i == 3 else 0)), DARKHAIR, lambda x, y, z: .50 + strands(p, 0, 6), .08)
        prev = p
    return s.middle()


def teeth(s, n=7, y=1.6, sag=2.0, big=1.5):
    """A string of teeth over the chest."""
    b = s.add('BODY', (0, 0, 0), (-4.8, -.6, -2.9), (4.8, 5.2, 2.9), 2, grow=(1.18, 1, 1.42))
    line = np.where(b.Z < -2, y + sag * np.sqrt(np.clip(1 - (b.X / 4.3) ** 2, 0, 1)) - .9, 0)
    b.put(around(b, .52, .27) & (np.abs(b.Y - line) < .2) & ((b.Z < -2) | (np.abs(b.X) > 3.4) | (b.Y < .3)), '5a3a26', .45)
    for i in range(n):
        x = (i - (n - 1) / 2) * 1.12
        l = big * (1 - .09 * abs(i - (n - 1) / 2))
        y0 = y + sag * math.sqrt(max(0, 1 - (x / 4.3) ** 2)) - .9
        m, k = b.curve([(x, y0, -2.55), (x + .06, y0 + l * .5, -2.6), (x, y0 + l, -2.5)], (.36, .27, .08))
        b.put(m, 'ece0c0' if i % 3 else 'A', lambda xx, yy, z: .58 - .16 * (1 - k), .05)


def orc_crest():
    s = Set()
    orc_ear(s, (-30, 0, 92), 4.2, 1.45, 1, False)
    tusk(s, 1.45, 1.6, .40, .12, False)
    tusk(s, 2.75, 2.4, .52, .45)
    s.pair()
    jaw(s)
    # the comb of hair: tufts from the brow to the nape
    for q in range(9):
        a = q / 8
        y, z = (-8.2 + .1 * q * 0, -3.6 + 7.9 * a / .72) if a < .72 else (-8.2 + (a - .72) / .28 * 4.6, 4.35)
        tilt = -14 - 34 * a if a < .72 else -62 - 60 * (a - .72) / .28
        h = 2.9 + 1.5 * math.sin(a * math.pi * .95 + .15)
        p = s.add('HEAD', (0, y, z), (-.9, -h - .3, -1.3), (.9, .9, 1.3), 4, (tilt, 0, 0), 'SWAY', i=q, amp=.35, push=(0, -.8, .2) if a < .72 else (0, -.2, .8))
        t = np.clip(-p.Y / h, 0, 1)
        m = (np.abs(p.X) < .72 - .3 * t) & (np.abs(p.Z - .25 * t) < 1.0 * (1 - t ** 1.8)) & (p.Y > -h) & (p.Y < .7)
        p.put(m, DARKHAIR, lambda x, yy, z: .46 + .14 * np.sin(z * 5 + yy * .8) + .10 * t, .08)
        p.put(m & (t > .70 + .06 * np.sin(p.Z * 7)), 'A', lambda x, yy, z: .50 + .10 * np.sin(z * 5), .08)
    teeth(s)
    return s.middle()


def orc_bone():
    s = Set()
    orc_ear(s, (-10, 0, 66), 5.0, 1.45, 1)
    s.pair()
    tusk(s, 2.35, 2.9, .60)
    t = tusk(s, -2.35, 2.9, .60, -.35, False, True)
    jaw(s)
    # a long plait down the back, bound with leather and rings
    c = s.add('HEAD', (0, -7.0, 0), (-4.9, -1.9, -4.9), (4.9, 2, 5.6), 4, push=(0, -.6, .3))
    c.put((np.abs(c.X) < 2.0 - .10 * np.abs(c.Z)) & (c.Y > -1.65 - .0 * c.X) & (c.Y < -1.0) & (c.Z > -4.3) & (c.Z < 5.0) | (np.abs(c.X) < 1.7) & (c.Z > 4.0) & (c.Z < 5.0) & (c.Y > -1.6) & (c.Y < 1.6), DARKHAIR, lambda x, y, z: .48 + .14 * np.sin(x * 6 + .6 * np.sin(z)), .08)
    braids(s, (0, -6.0, 4.9), 6, 2.35, lambda t: 1.05 - .35 * t, 1.2, ((.18, False), (.5, False), (.82, False)), front=False, swing=.7, first=(14, 0, 0), push=(0, 0, 1.0), paint=DARKHAIR)
    # the skull of a beast on the shoulder
    k = s.add('LEFT_ARM', (1.6, -2.3, -.2), (-3.2, -3.2, -4.4), (3.6, 3.4, 3.4), 4, (4, -18, 12), grow=(1.2, 1.1, 1.24))
    m = k.ball(0, 0, .6, 2.6, 2.0, 2.5) | k.poly((-1.7, -1.5), (1.7, -1.5), (1.2, .9), (-1.2, .9)) & (k.Z < 0) & (k.Z > -3.9) & (k.Y > -1.4 - .22 * k.Z * 1.0 - 1.2)
    k.put(m, 'e4d8b8', lambda x, y, z: .52 - .05 * y + .03 * z, .10)
    k.cut(k.ball(1.25, -.35, -1.75, .8, .7, .9) | k.ball(-1.25, -.35, -1.75, .8, .7, .9) | k.ball(0, .3, -4.1, .55, .55, .7) | (k.Y > 1.2) & (np.abs(k.X) < 2) & (np.abs(k.Z - .4) < 2.0))
    k.tone(k.ball(1.25, -.35, -1.75, 1.3, 1.2, 1.5) | k.ball(-1.25, -.35, -1.75, 1.3, 1.2, 1.5), -.22)
    for x in (-1.0, -.35, .35, 1.0): k.put(k.box(x - .22, .7, -3.8, x + .22, 1.6, -3.3), 'f4ecd4', .6)
    for sx in (-1, 1):
        h, t = k.curve([(sx * 2.0, -1.0, .8), (sx * 2.9, -2.0, 1.4), (sx * 2.9, -3.1, .6)], (.62, .48, .1))
        k.put(h, 'A', lambda x, y, z: .46 + .2 * t, .06)
    return s.middle()


SETS = dict(human=[human_scarf, human_sash, human_cape], elf=[elf_long, elf_dawn, elf_moon], dwarf=[dwarf_braid, dwarf_twin, dwarf_fan], orc=[orc_topknot, orc_crest, orc_bone])
