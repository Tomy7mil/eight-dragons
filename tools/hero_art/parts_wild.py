"""Those with a tail: dragonborn, felines and lycans."""
from parts_lib import *

DARK, BONE = '2a2428', 'e8dcc0'


# ---- dragonborn

def cheeks(s, rows=4, spikes=True):
    """Small plates along the jaw and the temple, and a ridge over the eye."""
    c = s.add('HEAD', (4.5, 0, 0), (-.5, -6.6, -4.4), (.9, -.2, 2.6), 4, push=(.55, 0, 0))
    row = np.floor((c.Y + 7) / 1.2)
    z = (c.Z + row * .75 + 9) % 1.5
    in_ = (c.Y > -4.6 + .55 * (c.Z + 4) * .2) & (c.Y < -.4) & (c.Z < 1.6 - .5 * np.abs(c.Y + 2.4)) & (c.Z > -4.2 + .8 * (c.Y < -3))
    c.put(in_ & (c.X < .5) & (z > .25), 'M', lambda x, y, zz: .56 - .16 * ((y + 7) % 1.2) - .06 * row % 2 * 0, .10)
    c.put(in_ & (c.X < 0), 'M', lambda x, y, zz: np.where(z > .25, .5, .24), .06)
    if spikes:
        for y, z0, l in ((-4.6, 1.2, 2.6), (-3.1, 1.7, 2.1), (-1.7, 1.2, 1.6)):
            h = s.add('HEAD', (4.6, y, z0), (-.6, -.6, -.4), (.6, .6, l + .2), 2, (6, 24, 0), push=(.55, 0, 0))
            h.put(np.hypot(h.X, h.Y) < .52 * (1 - np.clip(h.Z, 0, l) / l) + .06, 'A', lambda x, y, z: .42 + .12 * z)
    for q, (x, y, r) in enumerate(((1.35, -5.5, .55), (2.45, -5.75, .62), (3.5, -6.1, .55))):
        b = s.add('HEAD', (x, y, -4.45), (-.8, -.7, -.7), (.8, .7, .5), 2, (0, 0, -16), push=(.1, -.1, -.6))
        b.put((np.abs(b.X) < .56) & (np.abs(b.Y) < r * (1 - .35 * np.abs(b.X))) & (b.Z > -.38 + .2 * np.abs(b.Y)), 'M', lambda x, yy, z: .55 - yy * .22, .05)


def dragon_tail(s, spikes, long=17.5, thick=1.75, rests=(44, 8, 10, 10, 8, 2, -8), end=None):
    def draw(p, i, t, r, m):
        p.put(m, 'M', lambda x, y, z: .50 + scales(p) - .08 * t, .06)
        # plates below
        p.put(m & (p.Z < -r * .45) & (np.abs(p.X) < r * .72), 'A', lambda x, y, z: .50 - .16 * ((y + 40) % .95 < .3) - .06, .04)
        spikes(p, i, t, r)
        if i == len(rests) - 1 and end: end(p, long / len(rests))
    return tail(s, (0, 10.6, 1.6), long, (thick, thick * .86, thick * .66, thick * .44, .32), rests, draw, wag=6)


def spine(p, i, t, r, high=1.9, every=1.25, wide=.5):
    """Triangles on the back of the tail."""
    k = (p.Y + 40.3) % every / every
    h = r * .75 + high * (1 - .62 * t) * np.clip(1 - np.abs(k - .62) * 2.1, 0, 1)
    p.put((np.abs(p.X) < wide) & (p.Z > 0) & (p.Z < h) & (p.Y > -.2) & (p.Y < 2.7), 'A', lambda x, y, z: .36 + .16 * (z - r * .75), .06)


def dragon_spikes():
    s = Set()
    # long horns that sweep back
    horn(s, [(2.5, -7.4, -1.8), (3.2, -9.8, -.6), (3.9, -11.3, 2.4), (4.4, -11.7, 5.6), (4.7, -12.9, 8.2)], (1.15, 1.05, .85, .55, .12), lambda t: ('A', 'M', .55 * (1 - 6 * t)), rings=9)
    horn(s, [(3.6, -6.6, .4), (4.7, -7.6, 1.9), (5.4, -7.9, 4.2)], (.72, .52, .1), 'A', rings=5)
    cheeks(s)
    s.pair()
    dragon_tail(s, spine)
    # a few plates between the horns, down to the neck
    for y, z, h in ((-8.3, -2.6, 1.3), (-8.4, -.8, 1.7), (-8.4, 1.0, 1.9), (-8.2, 2.8, 1.7)):
        p = s.add('HEAD', (0, y, z), (-.5, -2.2, -1.2), (.5, .8, 1.6), 4, (-32, 0, 0), push=(0, -.7, 0))
        p.put((np.abs(p.X) < .5) & (np.abs(p.Z) < .95 * (1 + p.Y / h)) & (p.Y > -h), 'A', lambda x, y, z: .44 - y * .12)
    return s.middle()


def dragon_crest():
    s = Set()
    # a sail over the head, rays with skin between
    c = s.add('HEAD', (0, 0, 0), (-.75, -13.5, -4.6), (.75, -2.4, 9.2), 4, push=(0, -.8, .3))
    ray = np.zeros(c.n, bool)
    edge = np.zeros(c.n, bool)
    o = np.array([-6.2, 1.2])
    a, d = np.degrees(np.arctan2(-(c.Y - o[0]), c.Z - o[1])), np.hypot(c.Y - o[0], c.Z - o[1])
    k = (a + 40) / 27
    long = np.interp(a, (-40, -20, 15, 50, 90, 125, 150), (3.6, 5.2, 6.9, 7.4, 6.6, 5.6, 4.4)) - 1.25 * np.abs(((k + .5) % 1) - .5) ** 1.1 * 1.7
    in_ = (a > -42) & (a < 152) & (d < long) & ~((c.Y > -8.2) & (c.Z < 4.4))
    c.put(in_ & (np.abs(c.X) < .5), ('M', 'A', np.clip((d - 3.6) / 5.5, 0, .55)), lambda x, y, z: .46 - .05 * np.sin(d * 3), .05)
    rib = np.abs(((k + .5) % 1) - .5) * 27 * np.pi / 180 * d < .36
    c.put(in_ & rib, 'A', lambda x, y, z: .40 + .03 * d, .05)
    # short horns to the front
    horn(s.middle(), [(2.9, -7.6, -2.6), (3.6, -9.0, -3.4), (4.0, -10.6, -3.2)], (.85, .6, .1), 'A', rings=5)
    # frills behind the jaw
    for q, (rx, l) in enumerate(((-52, 4.6), (-84, 4.9), (-114, 4.0))):
        f = s.add('HEAD', (4.2, -3.6 + q * .5, .8), (-.4, -l - .3, -1.7), (.4, .4, 1.7), 4, (rx, 0, 26), 'FIN', amp=.6, i=q, push=(.55, 0, 0))
        t = -f.Y / l
        f.put((np.abs(f.Z) < .5 + 1.35 * np.sin(np.clip(t, 0, 1) * 2.4) ** 1.2 * .9) & (t > 0) & (t < 1 - .06 * np.abs(f.Z)) & (np.abs(f.X) < .3), ('M', 'A', .6 * t), lambda x, y, z: .46, .05)
        f.put((np.abs(f.Z) < .26) & (t < 1.02) & (np.abs(f.X) < .5) & (f.X > 0), 'A', .55)
    cheeks(s, spikes=False)
    s.pair()
    def plates(p, i, t, r):
        if i == 6: return
        for sx in (-1, 1): p.put((np.abs(p.X - sx * (r * .35 + (p.Z - r * .5) * .35)) < .3) & (p.Z > r * .3) & (p.Z < r * .8 + 1.35 * (1 - .45 * t) * np.clip(1 - np.abs((p.Y + 40.6) % 2.5 / 2.5 - .5) * 2, 0, 1)) & (p.Y > -.2) & (p.Y < 2.7), 'A', lambda x, y, z: .42 + .10 * z)
    def club(p, l):
        p.put(p.ball(0, l + .6, 0, 2.0, 2.0, 1.5), 'M', lambda x, y, z: .5 + scales(p), .06)
        for sx in (-1, 1):
            for y in (-.1, 1.4):
                m, t = p.curve([(sx * 1.2, l + y, 0), (sx * 2.5, l + y + .2, .5), (sx * 3.3, l + y + 1.3, .8)], (.62, .5, .1))
                p.put(m, 'A', .55)
    dragon_tail(s, plates, 16, 1.9, (46, 6, 8, 10, 8, 6, 0), club)
    return s.middle()


def dragon_wings():
    s = Set()
    horn(s, [(2.7, -7.4, -2.4), (3.9, -8.8, -2.2), (4.6, -10.4, -.8), (4.0, -12.0, .2)], (1.0, .85, .55, .1), lambda t: ('A', 'M', .5 * (1 - 6 * t)), rings=7)
    cheeks(s, spikes=False)
    # wings: the arm with its skin, then the hand with three fingers
    arm = s.add('BODY', (1.3, 2.4, 2.3), (-.8, -5.2, -.8), (8, 1.2, .8), 4, kind='WING', fold=(0, -66, -26), open=(0, -20, -8), beat=(0, 26, 26), lag=0, push=(0, 0, .9))
    m, t = arm.curve([(0, 0, 0), (3.2, -2.6, 0), (6.8, -3.6, 0)], (.85, .62, .52))
    arm.put(m, 'M', lambda x, y, z: .52 + .1 * np.sin(x * 4), .06)
    skin = s.add('BODY', (0, 0, 0), (-.5, -4.4, -.5), (8, 9.5, .5), 4, parent=arm, flat=True)
    top = np.interp(skin.X, (0, 3.2, 6.8), (0, -2.6, -3.6))
    low = np.interp(skin.X, (0, 6.8), (4.6, 7.8)) - 1.5 * np.sin(np.clip(skin.X / 6.8, 0, 1) * np.pi)
    skin.put((skin.X > 0) & (skin.X < 6.9) & (skin.Y > top) & (skin.Y < low), 'M', lambda x, y, z: .36 - .012 * (y - top) + .05 * np.sin(x * 2 + y * .7), .05)
    hand = s.add('BODY', (6.8, -3.5, 0), (-1, -2.3, -.6), (9, 11.8, .6), 4, parent=arm, kind='WING', fold=(0, 8, 74), open=(0, -6, 4), beat=(0, -10, 16), lag=.9)
    skin = s.add('BODY', (0, 0, 0), (-1, -2.3, -.5), (9.4, 11.8, .5), 4, parent=hand, flat=True)
    ends = [(8.6, 1.6), (6.0, 7.4), (0, 11.3)]
    out = np.zeros(skin.n, bool)
    for (x0, y0), (x1, y1) in zip(ends, ends[1:]):
        mx, my = (x0 + x1) / 2 * .74, (y0 + y1) / 2 * .78
        out |= skin.poly((0, 0), (x0, y0), ((x0 + mx) / 2 * 1.0, (y0 + my) / 2), (mx, my), ((x1 + mx) / 2, (y1 + my) / 2), (x1, y1))
    skin.put(out, ('M', 'A', lambda x, y, z: np.clip(.06 * np.hypot(x, y) - .42, 0, .5)), lambda x, y, z: .36 + .008 * np.hypot(x, y) + .05 * np.sin(x * 1.5 - y), .05)
    for k, (x, y) in enumerate(ends):
        m, t = hand.curve([(0, 0, 0), (x * .5 + .35 * (k < 2), y * .5 - .35, 0), (x, y, 0)], (.5, .36, .2))
        hand.put(m, 'M', lambda x, y, z: .54 - .1 * t, .05)
    m, t = hand.curve([(0, 0, 0), (-.1, -1.2, 0), (.6, -2.1, 0)], (.4, .3, .08))
    hand.put(m, 'A', .6)
    s.pair()
    def blade(p, l):
        p.put((np.abs(p.X) < .5) & (np.abs(p.Z) < 1.7 * np.sin(np.clip((p.Y - l + .8) / 3.4, 0, 1) * np.pi) ** .8), 'A', lambda x, y, z: .5 + .06 * z)
    dragon_tail(s, lambda p, i, t, r: spine(p, i, t, r, 1.1, .83, .25), 16.5, 1.45, (40, 6, 12, 14, 10, 4, -6), blade)
    return s.middle()


# ---- felines

def cat_ear(s, pivot, rot, high, wide, round_=0.0, tuft=0, mark=None, inner='A', amp=.9, tip=None, shift=.45, torn=False):
    """A shell that is open to the front, with hair at its root."""
    e = s.add('HEAD', pivot, (-wide - .4, -high - .3 - tuft, -.75), (wide + .4 + shift, .9, 1.5), 3, rot, 'EAR', amp=amp, push=(.45, -.75, 0))
    t = -e.Y / high
    k = np.clip(t, 0, 1)
    half = wide * np.clip(1 - k ** (1.15 + round_ * 1.7), 0, 1) ** (1 - .5 * round_) * (1 - .10 * np.clip(-t, 0, 1))
    c = shift * k * (1 - round_)
    d = np.abs(e.X - c) / np.maximum(half, .05)
    back = .30 + .85 * np.sqrt(np.clip(1 - np.minimum(d, 1) ** 2, 0, 1)) * (1 - .5 * k)
    shell = (t < 1) & (d < 1) & (e.Z > -.38) & (e.Z < back) & (e.Y < .5 - np.maximum(0, e.X + .3) * math.tan(math.radians(rot[2])) * 1.15)
    if torn: shell &= ~((e.X > c + .15 + 1.1 * np.abs(e.Y + high * .56)) & (e.Y < -.9))
    e.put(shell, 'M', lambda x, y, z: .49 + .07 * t - .05 * (z > .3), .07)
    if tip: e.put(shell & (t > .70 + .05 * np.sin(e.X * 7)), tip, .48, .07)
    if mark: e.put(shell & (e.Z > .35) & mark(e, t), DARK, .5, .06)
    hole = shell & (d < .68) & (t < .80) & (t > -.3)
    e.cut(hole & (e.Z < 0))
    e.put(hole & (e.Z >= 0) & (e.Z < .38), inner, lambda x, y, z: .32 + .20 * t, .05)
    # two locks at the inner edge
    lock = shell & (e.Z < 0) & (t < .50) & (e.X < c - half * .20 + .35 * np.sin(e.Y * 3.2))
    e.put(lock, ('M', 'ffffff', 0) if False else 'M', lambda x, y, z: .66 - .10 * t, .08)
    if tuft:
        m, q = e.curve([(c.max() * .9, -high * .84, .2), (c.max() * 1.0, -high - tuft * .5, .3), (c.max() * .7, -high - tuft, .7)], (.46, .32, .08))
        e.put(m, DARK, .45, .06)
        e.put(shell & (t > .78), DARK, .42, .06)
    return e


def cat_house():
    s = Set()
    cat_ear(s, (2.55, -7.9, -.7), (-4, -16, 13), 3.7, 1.75)
    # whiskers
    for q, r in enumerate((-9, 2, 13)):
        w = s.add('HEAD', (2.3, -1.9 + .32 * q, -4.55), (0, -.1, -.1), (3.4 - .3 * q, .1, .1), 1, (0, 14, r), push=(.3, 0, -.62))
        w.put(np.abs(w.Y) < .13, 'f4f0ea', lambda x, y, z: .6 - .05 * x, 0, soft=0)
    s.pair()
    def draw(p, i, t, r, m):
        ring = (t * 9.5 % 1 < .42) & (t < .84) & (p.Z > -r * .35)
        p.put(m, 'M', lambda x, y, z: .52 - .24 * ring - .05 * (z < 0) + .05 * np.sin(y * 5 + x * 7), .10)
        p.put(m & (t > .85 + .03 * np.sin(p.X * 9 + p.Z * 7)), 'A', .52, .08)
    tail(s, (0, 10.9, 1.7), 19, (.82, .80, .84, .9, .86, .5), (30, 14, 20, 24, 20, -4, -26, -30, -22), draw, unit=3, room=.4, wag=10, curl=1)
    return s.middle()


def fur(p, m, lean=1.0):
    """Tufts: brightness of locks that point along y."""
    a = np.arctan2(p.X, p.Z)
    return .13 * np.sin(a * 5 + np.floor(p.Y / 1.3) * 2.1) * lean - .13 * ((p.Y / 1.3 + .22 * np.sin(a * 5)) % 1) + .06


def cat_lynx():
    s = Set()
    cat_ear(s, (2.65, -7.9, -.4), (-6, -20, 17), 4.1, 1.7, tuft=2.0)
    # a beard of fur along the cheeks
    for q, (y, z, l, r) in enumerate(((-3.7, -2.6, 2.6, -26), (-2.6, -2.9, 3.0, -16), (-1.6, -3.2, 3.2, -5), (-2.8, -1.6, 2.5, -22), (-1.7, -1.9, 2.9, -10))):
        f = s.add('HEAD', (4.4, y, z), (-.7, -.6, -1.0), (.7, l + .2, 1.0), 3, (8, 0, r), kind='HANG', swing=.35, push=(.55, 0, 0))
        t = np.clip(f.Y / l, 0, 1)
        f.put(((f.X / .55) ** 2 + (f.Z / .9) ** 2 < (1 - t) ** 1.1 * 1.05) & (f.Y > -.5), ('M', 'A', 0) if q % 2 else 'M', lambda x, y, z: .56 - .24 * t + .07 * np.sin(z * 8), .08)
        f.put(f.on & (t > .72), DARK, .5)
    s.pair()
    def draw(p, i, t, r, m):
        shag = r * (1 + .13 * np.sin(np.arctan2(p.X, p.Z) * 6 + p.Y * 3))
        over = np.maximum(0, np.maximum(-p.Y, p.Y - 1.7))
        d = np.sqrt(p.X ** 2 + p.Z ** 2 + over ** 2)
        p.put(d < shag, 'M', lambda x, y, z: .5 + fur(p, m), .10)
        p.put((d < shag) & (t > .66), DARK, lambda x, y, z: .5 + .5 * fur(p, m), .08)
    tail(s, (0, 10.4, 1.6), 5.1, (1.0, 1.35, 1.45, .95), (58, 14, 10), draw, room=.6, wag=9)
    return s.middle()


def cat_snow():
    s = Set()
    cat_ear(s, (2.9, -7.7, -.2), (-4, -14, 24), 2.5, 1.65, round_=1, mark=lambda e, t: (t > .30) & (t < .85))
    for q, (y, l, r) in enumerate(((-2.2, 2.4, -20), (-1.4, 2.4, -6))):
        f = s.add('HEAD', (4.4, y, -2.6 + .9 * q), (-.6, -.6, -.9), (.6, l + .2, .9), 3, (10, 0, r), kind='HANG', swing=.3, push=(.55, 0, 0))
        t = np.clip(f.Y / l, 0, 1)
        f.put(((f.X / .5) ** 2 + (f.Z / .85) ** 2 < (1 - t) ** 1.1 * 1.05) & (f.Y > -.5), 'M', lambda x, y, z: .60 - .2 * t, .08)
    s.pair()
    def draw(p, i, t, r, m):
        a = np.arctan2(p.X, p.Z)
        shag = r * (1 + .07 * np.sin(a * 7 + p.Y * 4))
        over = np.maximum(0, np.maximum(-p.Y, p.Y - 2.6))
        in_ = np.sqrt(p.X ** 2 + p.Z ** 2 + over ** 2) < shag
        p.put(in_, 'M', lambda x, y, z: .54 + .6 * fur(p, m) - .06 * (z < 0), .10)
        # rosettes: rings of dark hair around a darker heart, and bands at the end
        y = p.Y + i * 21 / 8
        row = np.floor(y / 2.9)
        u, w = ((a / (2 * np.pi) * 3 + row * .5) % 1 - .5) * 3.0, (y / 2.9 % 1 - .5) * 2.9
        d = np.hypot(u, w * .95) + .12 * np.sin(a * 5 + y * 4)
        top = in_ & (t < .74) & (p.Z > -r * .55)
        p.put(top & (d < 1.22) & (d > .66), DARK, .52, .08)
        p.tone(top & (d <= .66), -.13)
        p.put(in_ & (t > .76) & (np.sin((t - .76) * 44) > .15), DARK, .5, .08)
    tail(s, (0, 10.5, 1.6), 21, (1.15, 1.45, 1.6, 1.65, 1.6, 1.15), (38, 10, 14, 16, 12, 2, -16, -26), draw, room=.5, wag=6)
    return s.middle()


# ---- lycans

def fur_tail(s, pivot, long, radii, rests, tip=.72, unit=4, wag=8, ragged=.10, back=None, curl=0):
    n = len(rests)
    def draw(p, i, t, r, m):
        a = np.arctan2(p.X, p.Z)
        lock = np.sin(a * 5 + np.floor(p.Y / 1.5 + i) * 2.4)
        over = np.maximum(0, np.maximum(-p.Y, p.Y - long / n))
        d = np.sqrt(p.X ** 2 + p.Z ** 2 + over ** 2)
        in_ = d < r * (1 + ragged * lock)
        p.put(in_, 'M', lambda x, y, z: .49 + fur(p, m) + .05 * (z > 0), .09)
        if back is not None: p.put(in_ & (p.Z > r * .35) & (t < tip), back, lambda x, y, z: .5 + fur(p, m), .09)
        p.put(in_ & (t > tip + .05 * lock), 'A', lambda x, y, z: .52 + .8 * fur(p, m), .08)
    return tail(s, pivot, long, radii, rests, draw, unit=unit, room=.6, wag=wag, curl=curl)


def lycan_wolf():
    s = Set()
    cat_ear(s, (2.6, -7.8, -.2), (-8, -14, 12), 4.3, 1.65, amp=.8, shift=.25)
    s.pair()
    fur_collar(s, tip='A')
    fur_tail(s, (0, 10.7, 1.6), 14.5, (.8, 1.45, 1.95, 1.9, 1.35, .3), (34, 8, 8, 4, -4, -8))
    return s.middle()


def fur_limb(s, y, rows, long, out, step, up=0.0, tip=None, lock=1.3, **more):
    """Rows of locks around an arm; up: how far it closes over the shoulder."""
    f = s.add('RIGHT_ARM', (-1, y, 0), (-2 - out - .9, -up - .6, -2 - out - .9), (2 + out + .9, rows * step + long + .4, 2 + out + .9), 5, **more)
    d = (np.abs(f.X / 2) ** 3.2 + np.abs(f.Z / 2) ** 3 + (np.maximum(0, -f.Y + .3) / max(up, .4)) ** 3) ** (1 / 3)
    around_ = np.arctan2(f.X, f.Z) * 2.55
    for r in reversed(range(rows)):
        k = np.floor(around_ / lock + r * .5)
        u = around_ / lock + r * .5 - k - .5
        t = (f.Y + (up if r == 0 else .3) - r * step) / (long * (.85 + .15 * np.sin(k * 2.3)) + (up if r == 0 else 0))
        q = np.clip(t, 0, 1)
        m = (t > 0) & (t < 1 - 1.3 * np.abs(u) ** 1.3) & (d > .94) & (d < 1 + out / 2 * (.35 + .75 * np.sin(q * np.pi * .75 + .35) - .5 * np.abs(u) + .12 * np.sin(k * 5.1 + r)))
        f.put(m, 'M', lambda x, yy, z: .60 - .30 * t + .10 * (np.abs(u) < .16) - .06 * (np.abs(u) > .4), .10)
        if tip: f.put(m & (t > .74), tip, .47, .08)
    if up: f.put((np.hypot(f.X, f.Z) < 1.6) & (f.Y < -up * .6) & (f.Y > -up - .3), 'M', lambda x, yy, z: .60 + .09 * np.sin(x * 5 + z * 3), .10)
    return f


def claws(s):
    """Fur on the forearm and claws over the fingers."""
    fur_limb(s, 5.2, 2, 2.6, 1.0, 1.4, grow=(1.18, 1, 1.18))
    for i, z in enumerate((-1.35, -.45, .45, 1.35)):
        c = s.add('RIGHT_ARM', (-2.85, 9.6, z), (-.9, -.6, -.4), (1.6, 2.6, .4), 2, (0, 0, 0), grow=(1.18, 1, 1.18))
        m, t = c.curve([(0, 0, 0), (-.25, 1.0, 0), (.45, 2.2, 0)], (.36, .30, .06))
        c.put(m, DARK, lambda x, y, zz: .5 + .25 * t, .05)


def lycan_beast():
    s = Set()
    cat_ear(s, (2.9, -7.5, .3), (-24, -8, 26), 4.4, 1.7, amp=.8, shift=.35, torn=True)
    s.pair()
    claws(s)
    # the arms carry fur up to the neck
    fur_limb(s, -1.4, 2, 3.0, 1.35, 1.75, up=1.7, tip='A', lock=1.55, grow=(1.25, 1.1, 1.3))
    s.pair()
    fur_collar(s, rows=2, long=2.7, out=1.7, tip='A', lock=1.8, y=-.3)
    fur_tail(s, (0, 10.7, 1.6), 9.5, (.9, 1.6, 1.7, 1.1, .25), (26, 6, 6, 2), tip=.8, ragged=.18)
    return s.middle()


def lycan_fox():
    s = Set()
    cat_ear(s, (2.7, -7.8, -.3), (-4, -18, 15), 5.6, 1.75, amp=1.1, shift=.35, tip=DARK, inner='A')
    for q, (y, z, l, r) in enumerate(((-3.3, -2.9, 2.7, -30), (-2.2, -3.0, 2.9, -18), (-2.4, -1.7, 2.6, -24))):
        f = s.add('HEAD', (4.35, y, z), (-.7, -.6, -1.0), (.7, l + .2, 1.0), 3, (10, 0, r), kind='HANG', swing=.3, push=(.55, 0, 0))
        t = np.clip(f.Y / l, 0, 1)
        f.put(((f.X / .5) ** 2 + (f.Z / .9) ** 2 < (1 - t) ** 1.1 * 1.05) & (f.Y > -.5), 'A' if q % 2 else 'M', lambda x, yy, zz: .58 - .16 * t, .08)
    s.pair()
    fur_tail(s, (0, 10.7, 1.6), 21, (.6, 1.0, 1.55, 1.95, 2.05, 1.6, .25), (40, 8, 12, 14, 12, 4, -8, -18), tip=.70, wag=8, ragged=.08, curl=.6)
    return s.middle()


SETS = dict(dragonborn=[dragon_spikes, dragon_crest, dragon_wings], feline=[cat_house, cat_lynx, cat_snow], lycan=[lycan_wolf, lycan_beast, lycan_fox])
