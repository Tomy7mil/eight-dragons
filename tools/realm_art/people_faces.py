"""Bodies, faces, hair and beards."""
import numpy as np
from people_lib import *
LIP = 8


def hide(sex, slim, kind='skin'):
    """The bare body. kind: skin, fur, scales, stone, bone, gills."""
    L, r = Layer(slim), rng(7, len(kind), sex)
    for part in ('head', 'body') + ARMS + LEGS:
        for place in (L.ring(part), L.top(part), L.under(part)):
            x, y, w, h = place
            gy, gx = grid(w, h)
            v = .52 + .05 * (.5 - gy / max(1, h - 1)) + r.normal(size=(h, w)) * .012
            if kind == 'fur': v = v + .10 * wrapnoise(w, r, .7)[None, :] * np.sin(gy * 1.1 + 3 * wrapnoise(w, r, 2)[None, :]) + r.normal(size=(h, w)) * .04
            if kind == 'scales':
                cx, cy = (gx + (gy // 3 % 2) * 2) % 4, gy % 3
                v = v + np.where(cy == 2, -.11, .03) + np.where((cx == 0) & (cy > 0), -.07, 0) + np.where((cx == 2) & (cy == 0), .08, 0)
            if kind == 'stone':
                n = gaussian_filter(r.normal(size=(h, w)), 1.6, mode='wrap')
                n /= np.abs(n).max() + 1e-6
                v = v + np.round(n * 3) / 3 * .12 + r.normal(size=(h, w)) * .03 - .22 * (np.abs(n) < .05)
            if kind == 'bone': v = v + .03 * wrapnoise(w, r, 1)[None, :] - .03
            if kind == 'gills': v = v + .035 * np.sin(gx * 1.3 + gy * .5) * np.sin(gy * .8)
            L.put(place, SKIN, v)
    L.dim(L.under('head'), .72)
    for part in ('body',) + ARMS + LEGS: edges(L, part, .92)
    # chest and shoulders
    f = L.side('body', 'front')
    gy, gx = grid(f[2], f[3])
    L.dim(f, 1 - .10 * np.exp(-((gy - 9) ** 2) / 1.5) * (np.abs(gx - 7.5) > 1) - .08 * (np.abs(gx - 7.5) < .6) * (gy > 3) * (gy < 18))
    for p in ARMS:     # hands and elbows
        x, y, w, h = L.ring(p)
        L.dim((x, y + 11, w, 2), .95)
        L.dim((x, y + 19, w, 1), .90)
        for i in range(0, w, 2): L.dim((x + i, y + 21, 1, 3), .90)
    for p in LEGS:
        x, y, w, h = L.ring(p)
        L.dim((x, y + 11, w, 2), .94)
        fx, fy, fw, fh = L.side(p, 'front')
        for i in range(0, fw, 2): L.dim((fx + i, fy + 22, 1, 2), .86)
    if kind == 'bone':     # ribs and hollows
        for k in range(5): L.dim((f[0] + 1, f[1] + 5 + 3 * k, f[2] - 2, 1), .55)
        for p in ARMS + LEGS:
            x, y, w, h = L.ring(p)
            L.dim((x, y + 3, w, 6), .84), L.dim((x, y + 14, w, 6), .84)
    head(L, sex, kind)
    return L


def head(L, sex, kind):
    f = L.side('head', 'front')
    gy, gx = grid(16, 16)
    mid = np.abs(gx - 7.5)
    L.dim(f, 1 + .05 * np.exp(-((gy - 4) ** 2) / 10) - .10 * (mid > 6.4) - .12 * ((mid > 5) & (gy > 13)) - .07 * (gy > 14) + .05 * np.exp(-((gy - 10.5) ** 2 + (mid - 4.5) ** 2) / 3))
    for s in ('right', 'left'):
        p = L.side('head', s)
        d = gx if s == 'right' else 15 - gx     # 15 is next to the face
        L.dim(p, 1 - .06 * (d < 6) - .10 * (gy > 13) * (d > 8))
        if kind in ('skin', 'gills', 'bone'):   # an ear
            ear = (np.abs(d - 7.5) < 2) & (gy >= 7) & (gy <= 11) & ~((gy == 11) & (d > 8))
            L.dim(p, 1.13, ear), L.dim(p, .66, (np.abs(d - 7.5) < 1) & (gy >= 8) & (gy <= 10)), L.dim(p, .82, (gy == 12) & (np.abs(d - 7.5) < 2))
    L.dim(L.side('head', 'back'), 1 - .12 * (gy > 12))


def face(sex, n, kind='skin'):
    """n: 0..9, from young to old. Eyes, brows, nose, mouth, and the ones that blink and speak."""
    L, r = Layer(), rng(31, sex, n, len(kind))
    f = L.side('head', 'front')
    age = [0, 0, 1, 1, 2, 0, 1, 2, 3, 3][n]
    woman = sex == 1
    sh = lambda x, y, v: L.dot(f, x, y, SKIN, v)
    wide, low, brow, slant = r.integers(0, 2), r.integers(0, 2), int(r.integers(1, 3)) if not woman else 1, r.integers(-1, 2)
    skull = kind == 'bone'
    ey = 8
    lids, mouth = L.side('lids', 'front'), L.side('mouth', 'front')
    for side in (0, 1):
        X = (lambda c: c) if side == 0 else (lambda c: 15 - c)      # c counts from the temple of that side
        if skull:
            for y in range(7, 11):
                for c in range(2, 6): L.dot(f, X(c), y, SKIN, .10 if not (y == 10 and c == 5) else .3)
            L.dot(f, X(3), 8, EYE, .75), L.dot(f, X(4), 8, EYE, .95), L.dot(f, X(3), 9, EYE, .5), L.dot(f, X(4), 9, EYE, .75)
            continue
        # socket
        for c in range(2, 6): sh(X(c), 6, .47 if age < 2 else .43)
        sh(X(5), 7, .42), sh(X(6), 8, .45), sh(X(6), 7, .44)
        # lash line
        lash = .13 if woman else .24
        for c in range(2, 6): sh(X(c), 7, lash if c < 6 else .3)
        if woman: sh(X(1), 7, .30), sh(X(1), 8 if low else 6, .38)
        if not wide: sh(X(5), 7, .30)
        white, dull = np.array([236, 230, 222]), np.array([205, 196, 190])
        for y in (8, 9):
            for c in range(2, 6): L.put((f[0] + X(c), f[1] + y, 1, 1), 0, np.broadcast_to((white if y == 8 and side == 0 or y == 8 else dull), (1, 1, 3)))
        L.dot(f, X(3), 8, EYE, .20), L.dot(f, X(4), 8, EYE, .10), L.dot(f, X(3), 9, EYE, .62), L.dot(f, X(4), 9, EYE, .48)
        if kind in ('fur', 'scales'):      # slit pupils and no white
            for y in (8, 9):
                for c in range(2, 6): L.dot(f, X(c), y, EYE, .60 + .12 * (y == 9))
            for y in (8, 9): L.dot(f, X(4 if side else 3), y, EYE, .04)
        elif kind == 'stone':
            for y in (8, 9):
                for c in range(2, 6): L.dot(f, X(c), y, EYE, .9 - .15 * (y == 9))
        elif age == 0 and wide: L.put((f[0] + X(4 if side == 0 else 3), f[1] + 8, 1, 1), 0, 0xF6F2EC)
        for c in range(2, 6): sh(X(c), 10, .44 if age < 2 else .36)
        if age >= 2: sh(X(3), 11, .43), sh(X(4), 11, .42), sh(X(1), 9, .42), sh(X(1), 7, .42)
        if age >= 3: sh(X(0), 8, .40), sh(X(2), 11, .44), sh(X(1), 10, .42)
        # closed eyes
        for c in range(1, 6):
            for y in range(4): L.dot(lids, X(c), y, SKIN, .50 - .03 * y)
        for c in range(2, 6): L.dot(lids, X(c), 2, SKIN, .20 if woman else .28)
        # brows
        for c in range(1 if brow > 1 else 2, 7 if brow > 1 else 6):
            y = 5 + (1 if (slant > 0 and c >= 5) or (slant < 0 and c <= 2) else 0)
            L.dot(f, X(c), y, HAIR, .30 if not woman else .38)
            if brow > 1 and 2 <= c <= 5: L.dot(f, X(c), y - 1, HAIR, .42)
    # nose
    long = 11
    nw = r.integers(0, 2) if not woman else 0
    if skull:
        for x, y in ((7, 11), (8, 11), (6, 12), (7, 12), (8, 12), (9, 12)): sh(x, y, .16)
        for x in range(3, 13): sh(x, 14, .22 if x % 2 else .62), sh(x, 13, .55 if x % 2 else .70)
        return L
    if kind != 'fur':
        for y in range(6, long): sh(7, y, .60 + .02 * (y - 6)), sh(8, y, .53)
        sh(9, 9, .43), sh(9, 10, .42), sh(6, 10, .50)
        sh(6 - nw, long, .42), sh(6, long, .47), sh(7, long, .64), sh(8, long, .56), sh(9, long, .38), sh(9 + nw, long, .40)
        for x in range(6, 10): sh(x, 12, .43)
    else:       # a muzzle
        for y in range(9, 15):
            for x in range(4, 12): sh(x, y, .66 - .02 * (y - 9) + r.normal() * .02)
        for x in range(6, 10): sh(x, 10, .16)
        for x in (7, 8): sh(x, 11, .14), sh(x, 12, .26)
        for x in range(5, 11): sh(x, 13, .24)
        for x, y in ((4, 11), (5, 12), (11, 11), (10, 12), (4, 13), (11, 13)): sh(x, y, .40)
    # mouth
    if kind != 'fur':
        w0, w1 = (5, 10) if r.random() < .55 else (6, 10) if woman else (5, 11)
        for x in range(w0, w1 + 1):
            L.dot(f, x, 13, LIP, .30 if woman else .24)
            edge = x in (w0, w1)
            if not edge: L.dot(f, x, 14, LIP, .60 if woman else .50)
        sh(w0 - 1, 13 - (slant == 0), .44), sh(w1 + 1, 13 - (slant == 0), .44)
        if woman: L.dot(f, 7, 12, LIP, .45), L.dot(f, 8, 12, LIP, .45)
        for x in range(6, 10): sh(x, 15, .41)
    for x in range(1, 7):       # the one that speaks: 8x4 over columns 4..11, rows 12..15
        L.dot(mouth, x, 1, LIP, .34), L.dot(mouth, x, 3, LIP, .52)
        L.put((mouth[0] + x, mouth[1] + 2, 1, 1), 0, 0x3A1416 if 1 < x < 6 else 0x5A2422)
    for x in (3, 4): L.put((mouth[0] + x, mouth[1] + 1, 1, 1), 0, 0xD8D0C4)
    # what the years do
    if age >= 2:
        for x in range(4, 12): sh(x, 3 if x % 3 else 2, .46)
        for x, y in ((4, 11), (4, 12), (11, 11), (11, 12)): sh(x, y, .42)
    if age >= 3:
        for x in range(3, 13): sh(x, 1 + (x % 4 == 0), .47)
        for x, y in ((3, 13), (12, 13), (2, 12), (13, 12), (5, 11), (10, 11)): sh(x, y, .41)
    if n in (1, 5):     # freckles
        for x, y in ((3, 11), (5, 10), (2, 10), (12, 11), (10, 10), (13, 10), (6, 9), (4, 12)): sh(x, y, .43)
    if n == 7 and not woman:    # a scar
        for y in range(5, 13): L.dot(f, 12 if y < 9 else 13, y, SKIN, .70 if y % 2 else .36)
    return L


def kid(sex, n):
    """A child: large clear eyes low in the face, thin brows, hardly any nose. n: 0..3"""
    L, r = Layer(), rng(53, sex, n)
    f = L.side('head', 'front')
    sh = lambda x, y, v: L.dot(f, x, y, SKIN, v)
    lids, mouth = L.side('lids', 'front'), L.side('mouth', 'front')
    for side in (0, 1):
        X = (lambda c: c) if side == 0 else (lambda c: 15 - c)
        for c in range(2, 6): sh(X(c), 7, .22 if sex else .30)
        if sex: sh(X(1), 7, .34)
        for y in (8, 9, 10):
            for c in range(2, 6): L.put((f[0] + X(c), f[1] + y, 1, 1), 0, 0xF2ECE6 if y < 10 else 0xDCD2CC)
        for c in (3, 4):
            L.dot(f, X(c), 8, EYE, .26), L.dot(f, X(c), 9, EYE, .12 if c == 4 else .40), L.dot(f, X(c), 10, EYE, .74)
        L.put((f[0] + (X(3) if side == 0 else X(4)), f[1] + 8, 1, 1), 0, 0xFBF8F4)
        for c in range(2, 6): sh(X(c), 11, .46)
        # cheeks
        for x, y, v in ((2, 12, .80), (3, 12, .84), (2, 11, .80)): L.dot(f, X(x), y, LIP, v)
        for c in range(1, 6):
            for y in range(4): L.dot(lids, X(c), y, SKIN, .52 - .02 * y)
        for c in range(2, 6): L.dot(lids, X(c), 3, SKIN, .26)
        for c in range(2, 6): L.dot(f, X(c), 5 if (c < 5) == (n % 2 == 0) or n == 2 else 6, HAIR, .44)
    sh(7, 11, .60), sh(8, 11, .44), sh(7, 12, .44), sh(8, 12, .42)
    smile = n != 3
    for x in range(6, 10): L.dot(f, x, 14, LIP, .34)
    if smile: L.dot(f, 5, 13, LIP, .42), L.dot(f, 10, 13, LIP, .42)
    if n == 1: L.put((f[0] + 7, f[1] + 14, 1, 1), 0, 0xF0E8DC), L.dot(f, 7, 15, LIP, .4), L.dot(f, 8, 15, LIP, .4)      # a gap between the teeth
    if n in (1, 2):
        for x, y in ((3, 12), (5, 12), (6, 11), (10, 12), (12, 12), (9, 11), (4, 13), (11, 13)): sh(x, y, .42)
    for x in range(2, 6): L.dot(mouth, x, 1, LIP, .36), L.put((mouth[0] + x, mouth[1] + 2, 1, 1), 0, 0x4A1A1C)
    return L


# ---- hair
def strands(place, r, base=.46, streak=.14, shine=None):
    _, _, w, h = place
    y, _ = grid(w, h)
    v = base + streak * wrapnoise(w, r, .75)[None, :] + .05 * wrapnoise(w, r, 3)[None, :] + r.normal(size=(h, w)) * .03 - .10 * y / max(1, h - 1)
    if shine is not None: v = v + .15 * np.exp(-((y - shine) ** 2) / 3)
    return v


def curls(place, r, base=.44):
    _, _, w, h = place
    n = gaussian_filter(r.normal(size=(h, w)), .8, mode='wrap')
    return base + n / np.abs(n).max() * .30


def line(front, temple, ear, back, sway=0, r=None):
    """How low the hair comes along the ring of the head (64 wide): right side, face, left side, back."""
    y = np.zeros(64)
    for x in range(64):
        if 16 <= x < 32:
            m = abs(x - 23.5)
            y[x] = front if m < 5 else temple
        elif x < 16: y[x] = ear if 5 <= x <= 9 else back if x < 5 else temple if x > 12 else temple + (ear - temple) * .6
        elif x < 48: y[x] = ear if 38 <= x <= 42 else back if x > 42 else temple if x < 35 else temple + (ear - temple) * .6
        else: y[x] = back
    if r is not None: y = y + np.round(r.random(64) * sway)
    return y


HAIR_M = ['crop', 'part', 'bowl', 'curly', 'bald', 'shaven', 'long', 'tied', 'tonsure', 'swept']
HAIR_F = ['loose', 'braid', 'bun', 'bob', 'curls', 'crown', 'tied', 'veiled']


def hair(name, sex):
    L, r = Layer(), rng(5, len(name), ord(name[0]), sex)
    base, over = L.ring('head'), L.ring('hat')
    y = grid(64, 16)[0]
    tex = curls if name in ('curly', 'curls') else (lambda p, q: strands(p, q, shine=4))
    top = lambda p, q: (curls(p, q, .52) if name in ('curly', 'curls') else strands(p, q, .55, .12))

    def lay(l, volume=True, cap=True, low=None):
        m = y < l[None, :]
        L.put(base, HAIR, tex(base, r) - .06, m)
        L.dim(base, .78, m & (y >= l[None, :] - 1))
        if cap: L.put(L.top('head'), HAIR, top(L.top('head'), r))
        if volume:
            o = y < (l if low is None else low)[None, :] - (r.random(64) < .3)
            L.put(over, HAIR, tex(over, r), o)
            L.dim(over, .74, o & (y >= (l if low is None else low)[None, :] - 2))
            L.put(L.top('hat'), HAIR, top(L.top('hat'), r) + .02)
    if name == 'crop': lay(line(3, 5, 7, 11, 2, r), low=line(2, 4, 5, 9, 2, r))
    elif name == 'part':
        l = line(3, 6, 8, 12, 1, r)
        l[16:22] = 5
        l[22:26] = 4
        lay(l)
        t = L.top('hat')
        L.dim((t[0] + 11, t[1], 1, 16), .6)
    elif name == 'bowl': lay(line(5, 6, 9, 11, 1, r))
    elif name == 'curly': lay(line(4, 6, 8, 12, 3, r))
    elif name == 'bald':
        l = line(0, 0, 8, 12)
        l[16:32] = 0
        m = (y < l[None, :]) & (y > 4)
        L.put(base, HAIR, strands(base, r), m)
        L.put(over, HAIR, strands(over, r), m & (y > 5) & ((np.arange(64) < 13) | (np.arange(64) > 34))[None, :])
    elif name == 'shaven':
        l = line(2, 4, 7, 11)
        L.put(base, HAIR, .40 + r.normal(size=(16, 64)) * .05, (y < l[None, :]) & (r.random((16, 64)) < .72))
        t = L.top('head')
        L.put(t, HAIR, .42 + r.normal(size=(16, 16)) * .05, r.random((16, 16)) < .75)
    elif name in ('long', 'loose', 'curls'):
        l = line(3 if name == 'long' else 4, 9, 14, 16)
        l[14:18] = 13
        l[30:34] = 13
        lay(l)
        m = L.ring('mane')
        L.put(m, HAIR, tex(m, r), None)
        for p in (L.top('mane'), L.under('mane')): L.put(p, HAIR, .42)
        cut = r.integers(0, 4, m[2]) if name != 'curls' else r.integers(0, 6, m[2])
        L.clear(m, grid(m[2], m[3])[0] >= m[3] - cut[None, :])
        L.clear(L.under('mane'))
    elif name in ('tied', 'swept'):
        l = line(3, 4, 6, 14)
        lay(l, low=line(2, 3, 5, 13))
        if name == 'tied':
            m = L.ring('pony')
            L.put(m, HAIR, strands(m, r, .48))
            L.put((m[0], m[1] + 2, m[2], 2), C, .5)
            L.put(L.top('pony'), HAIR, .5)
    elif name == 'tonsure':
        l = line(4, 5, 7, 10)
        m = (y < l[None, :]) & (y > 1)
        L.put(base, HAIR, strands(base, r), m)
        L.put(over, HAIR, strands(over, r), m & (y > 2))
    elif name == 'braid':
        lay(line(3, 7, 10, 14), low=line(3, 6, 9, 13))
        m = L.ring('pony')
        gy, gx = grid(m[2], m[3])
        L.put(m, HAIR, .46 + .16 * np.sin((gy + np.abs(gx % 6 - 2.5)) * 1.55))
        L.put((m[0], m[1] + 13, m[2], 2), C, .6)
        L.put(L.top('pony'), HAIR, .5)
    elif name == 'bun':
        lay(line(3, 6, 8, 13), low=line(3, 5, 7, 12))
        for p in (L.ring('bun'), L.top('bun'), L.under('bun')): L.put(p, HAIR, curls(p, r, .5) * .6 + .2)
    elif name == 'bob':
        l = line(5, 11, 14, 14, 1, r)
        l[16:18] = 13
        l[30:32] = 13
        lay(l)
    elif name == 'crown':
        lay(line(3, 7, 10, 13), low=line(3, 6, 8, 12))
        gy, gx = grid(64, 4)
        L.put((over[0], over[1], 64, 4), HAIR, .52 + .2 * np.sin((gx + np.abs(gy - 1.5) * 1.4) * 1.5))
        for p in (L.ring('bun'), L.top('bun'), L.under('bun')): L.put(p, HAIR, curls(p, r, .5) * .6 + .2)
    elif name == 'veiled': lay(line(4, 7, 9, 10), volume=False)
    return L


BEARDS = ['none', 'stubble', 'short', 'moustache', 'goatee', 'long', 'chops', 'full']


def beard(name):
    L, r = Layer(), rng(77, len(name), ord(name[0]))
    y, x = grid(64, 16)
    base, over = L.ring('head'), L.ring('hat')
    d = np.abs(x - 23.5)        # from the middle of the face
    jaw = (d < 12) & ((y >= 12) & (d >= 3) | (y >= 14) | (d >= 6.5) & (y >= 9) & (d < 11))
    lip = (y == 12) & (d < 4)
    mouth = (y == 13) & (d < 3)
    v = strands(base, r, .42, .16)
    if name == 'stubble': L.put(base, HAIR, .40, (jaw | lip) & ~mouth & (r.random((16, 64)) < .42))
    if name in ('short', 'full', 'long'):
        L.put(base, HAIR, v, (jaw | lip) & ~mouth)
        L.put(over, HAIR, v + .06, (jaw & (y >= 13) | (name != 'short') & lip) & ~mouth & (d < 9))
    if name in ('moustache', 'goatee', 'chops', 'full', 'long'):
        if name != 'chops':
            m = lip | (y == 13) & (d >= 3) & (d < 4.6)
            L.put(base, HAIR, v, m), L.put(over, HAIR, v + .08, m)
        if name == 'moustache': L.put(over, HAIR, v, (y == 14) & (d >= 4) & (d < 5.6))
    if name == 'goatee':
        m = (y >= 14) & (d < 3) & ~((y == 14) & (d < 1))
        L.put(base, HAIR, v, m), L.put(over, HAIR, v + .05, (y >= 15) & (d < 3))
    if name == 'chops':
        m = (d >= 6) & (d < 11) & (y >= 8) & (y < 15)
        L.put(base, HAIR, v, m), L.put(over, HAIR, v + .05, m & (y > 9))
    if name in ('full', 'long'):
        b = L.ring('beard')
        w, h = b[2], b[3]
        gy, gx = grid(w, h)
        L.put(b, HAIR, strands(b, r, .48, .18))
        L.put(L.top('beard'), HAIR, .45)
        m = np.abs(gx - 9.5)
        end = (5 if name == 'full' else 12) - m * (.4 if name == 'full' else .9) + r.random(w)[None, :] * 1.5
        L.clear(b, gy > end)
    return L
