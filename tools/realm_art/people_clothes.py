"""What people wear, by trade. Every outfit is a function that paints a layer; A and B are its cloths, C its leather or trimming."""
import numpy as np
from people_lib import *


def body_ring(L, r, slot, part='body', y0=0, y1=24, **kw):
    p = L.ring(part)
    y = grid(p[2], p[3])[0]
    L.put(p, slot, cloth(p, r, **kw), (y >= y0) & (y < y1))
    if y0 == 0: L.put(L.top(part), slot, .60 + r.normal(size=(L.top(part)[3], L.top(part)[2])) * .02)
    if y1 >= 24: L.put(L.under(part), slot, .40)


def shirt(L, r, slot, sleeve='long', neck='round', part='body', fold=.08, base=.54):
    body_ring(L, r, slot, part, fold=fold, base=base)
    f, b = L.side(part, 'front'), L.side(part, 'back')
    y, x = grid(f[2], f[3])
    m = np.abs(x - 7.5)
    cut = dict(round=(y < 2) & (m < 3), v=(y + m * 1.2 < 6) & (m < 4), laced=(y + m * 2 < 7.5) & (m < 3.4), high=np.zeros_like(y, bool), wide=(y < 3 - (m > 4)) & (m < 6))[neck]
    if part == 'body':
        rim = np.zeros_like(cut)
        rim[1:] |= cut[:-1]
        rim[:, 1:] |= cut[:, :-1]
        rim[:, :-1] |= cut[:, 1:]
        L.dim(f, .80, rim & ~cut)
        L.clear(f, cut)
    if neck == 'laced':
        for k in range(3): L.dot(f, 6 + k % 2 * 3, 2 + 2 * k, C, .35), L.dot(f, 9 - k % 2 * 3, 2 + 2 * k, C, .35)
        for k in range(3): L.dot(f, 7, 2 + 2 * k, C, .7), L.dot(f, 8, 2 + 2 * k, C, .55)
    if neck == 'high': L.dim((f[0] + 3, f[1], 10, 2), 1.12)
    edges(L, part, .88)
    long = dict(long=20, half=10, none=0, cap=5)[sleeve]
    if long:
        for p in ARMS if part == 'body' else SLEEVES:
            q = L.ring(p)
            y = grid(q[2], q[3])[0]
            L.put(q, slot, cloth(q, r, fold=fold * 1.1, base=base), y < long)
            L.put(L.top(p), slot, .62)
            L.dim((q[0], q[1] + long - 1, q[2], 1), .74)
            if sleeve == 'half': L.dim((q[0], q[1] + long - 3, q[2], 1), .84), L.dim((q[0], q[1] + long - 2, q[2], 1), 1.1)     # rolled up
            edges(L, p, .90)
    return L


def cuffs(L, slot, v=.5, y=17, n=3, parts=ARMS):
    for p in parts:
        q = L.ring(p)
        L.put((q[0], q[1] + y, q[2], n), slot, v)
        L.dim((q[0], q[1] + y + n - 1, q[2], 1), .8)
        L.dim((q[0], q[1] + y, q[2], 1), 1.12)


def trousers(L, r, slot, base=.50, patches=0):
    for i, p in enumerate(LEGS):
        q = L.ring(p)
        L.put(q, slot, cloth(q, r, fold=.09, base=base, soft=1.4))
        L.put(L.top(p), slot, .5), L.put(L.under(p), slot, .3)
        L.dim((q[0], q[1] + 11, q[2], 1), .90), L.dim((q[0], q[1] + 12, q[2], 1), 1.07)
        f = L.side(p, 'front')
        inner = 7 if i == 0 else 0
        L.dim((f[0] + inner, f[1], 1, 24), .80)
        edges(L, p, .88)
    b = L.ring('body')
    L.put((b[0], b[1] + 20, b[2], 4), slot, base - .03)
    for k in range(patches):
        q = L.side(LEGS[k % 2], 'front')
        x0, y0 = int(r.integers(1, 4)), int(r.integers(4, 15))
        L.put((q[0] + x0, q[1] + y0, 4, 4), B, .42 + r.normal(size=(4, 4)) * .05)
        for e in range(0, 4, 2): L.dim((q[0] + x0 + e, q[1] + y0, 1, 1), .5), L.dim((q[0] + x0 + e, q[1] + y0 + 3, 1, 1), .5)


def boots(L, r, high=9, slot=C, base=.44, cuff=True):
    for p in LEGS:
        q = L.ring(p)
        y = grid(q[2], q[3])[0]
        L.put(q, slot, leather(q, r, base), y >= 24 - high)
        L.put(L.under(p), slot, .18)
        L.dim((q[0], q[1] + 22, q[2], 2), .62)
        L.dim((q[0], q[1] + 20 - (high > 8), q[2], 1), .82)
        if cuff: L.dim((q[0], q[1] + 24 - high, q[2], 2), 1.22), L.dim((q[0], q[1] + 26 - high, q[2], 1), .74)
        if cuff and high > 7:
            o = L.ring(PANTS[LEGS.index(p)])
            L.put((o[0], o[1] + 24 - high, o[2], 3), slot, base + .10)
            L.dim((o[0], o[1] + 26 - high, o[2], 1), .72)


def belt(L, r, y=18, slot=C, buckle=True, part='body', n=3):
    b = L.ring(part)
    L.put((b[0], b[1] + y, b[2], n), slot, leather((0, 0, b[2], n), r, .42))
    L.dim((b[0], b[1] + y + n - 1, b[2], 1), .76), L.dim((b[0], b[1] + y, b[2], 1), 1.15)
    if buckle:
        f = L.side(part, 'front')
        L.put((f[0] + 6, f[1] + y, 4, n), METAL, .72)
        L.put((f[0] + 7, f[1] + y + 1, 2, max(1, n - 2)), slot, .25)


def vest(L, r, slot, long=20, open_=3, leathery=False, lace=False, sleeves=False):
    p = L.ring('jacket')
    y, x = grid(p[2], p[3])
    v = leather(p, r, .50) if leathery else cloth(p, r, fold=.07)
    front = (x >= 8) & (x < 24)
    gap = front & (np.abs(x - 15.5) < open_ - (y > 6) * .8)
    neck = front & (np.abs(x - 15.5) + y < 5.5)
    m = (y < long) & ~gap & ~neck
    L.put(p, slot, v, m)
    L.put(L.top('jacket'), slot, .58, np.abs(grid(16, 8)[1] - 7.5) > 3)
    edge = np.zeros_like(m)
    edge[:, 1:] |= ~m[:, :-1]
    edge[:, :-1] |= ~m[:, 1:]
    edge[1:] |= ~m[:-1] & (y[1:] < 7)
    edge[:-1] |= ~m[1:]
    L.dim(p, 1.18, m & edge)
    L.dim((p[0], p[1] + long - 2, p[2], 1), .82, m[long - 2:long - 1])
    if lace:
        f = L.side('jacket', 'front')
        for k in range(4):
            for c in range(5, 11): L.dot(f, c, 6 + 3 * k + (abs(c - 7.5) < 1), C, .62 if c % 2 else .45)


def skirt(L, r, slot, long=26, only=None, base=.52, fold=.17, trim=None, trim_v=.6, bands=0, open_=0):
    """Cloth around the legs, that hangs from the waist: 48 wide (right 8, front 16, left 8, back 16) and 28 tall."""
    s = L.flat(SKIRT)
    y, x = grid(s[2], s[3])
    m = y < long
    if only == 'front': m &= (x >= 8) & (x < 24)
    if only == 'apron': m &= (x >= 9) & (x < 23)
    if only == 'tabard': m &= (x >= 9) & (x < 23) | (x >= 33) & (x < 47)
    if only == 'coat': m &= ~((x >= 8) & (x < 24) & (np.abs(x - 15.5) < 3 + y * .14))
    if open_: m &= ~((x >= 8) & (x < 24) & (np.abs(x - 15.5) < open_ * y / 28))
    L.put(s, slot, cloth(s, r, fold=fold, base=base, light=.06, soft=1.3), m)
    if trim:
        L.put(s, trim, trim_v + .08 * wrapnoise(48, r, 1)[None, :], m & (y >= long - 3))
        L.dim(s, .8, m & (y == long - 3))
    for k in range(bands): L.put(s, trim or B, .55, m & (y == long - 7 - 4 * k))
    L.dim(s, .84, m & (y == long - 1))
    side = np.zeros_like(m)
    side[:, 1:] |= ~m[:, :-1]
    side[:, :-1] |= ~m[:, 1:]
    if only: L.dim(s, .84, m & side)
    return L


def dress(L, r, slot, under=B, neck='wide', sleeve='long', laced=True, trim=None, long=26):
    shirt(L, r, under, sleeve='long' if sleeve == 'long' else 'half', neck=neck)
    trousers(L, r, under, .46)
    boots(L, r, 6, cuff=False)
    p = L.ring('body')
    y, x = grid(p[2], p[3])
    front = (x >= 8) & (x < 24)
    m = (y >= 4) & ~(front & (y < 6) & (np.abs(x - 15.5) < 5)) | (np.abs(x - 15.5) > 5) & (np.abs(x - 15.5) < 7.5) & front | ~front & (y >= 3)
    waist = .10 * np.exp(-((y - 16) ** 2) / 8)
    L.put(p, slot, cloth(p, r, fold=.07) - waist, m)
    if laced:
        f = L.side('body', 'front')
        for k in range(5):
            L.dot(f, 6, 7 + 2 * k, B, .75), L.dot(f, 9, 7 + 2 * k, B, .75), L.dot(f, 7 + k % 2, 7 + 2 * k, B, .60), L.dot(f, 7 + (k + 1) % 2, 7 + 2 * k, slot, .26)
    if sleeve == 'over':
        for q in SLEEVES:
            o = L.ring(q)
            gy = grid(o[2], o[3])[0]
            L.put(o, slot, cloth(o, r), gy < 9), L.put(L.top(q), slot, .6)
            L.dim((o[0], o[1] + 8, o[2], 1), 1.2 if trim else .7)
    edges(L, 'body', .88)
    skirt(L, r, slot, long, trim=trim)


def apron(L, r, slot=None, color=0xE4DCCB, bib=True, long=20, stains=0):
    def paint(place, mask):
        v = cloth(place, r, fold=.09, base=.60)
        if slot: L.put(place, slot, v, mask)
        else: L.put(place, 0, np.array([color >> 16, color >> 8 & 255, color & 255])[None, None, :] * (.62 + .62 * v)[..., None], mask)
    p = L.ring('jacket')
    y, x = grid(p[2], p[3])
    m = np.abs(x - 15.5)
    if bib: paint(p, (y >= 5) & (m < 5.5) | (y >= 16) & (y < 24) & (m < 8))
    else: paint(p, (y >= 17) & (m < 8))
    if bib: L.put((p[0] + 8 + 2, p[1], 1, 5), slot or C, .5), L.put((p[0] + 8 + 13, p[1], 1, 5), slot or C, .5)
    L.put((p[0], p[1] + 17, p[2], 2), slot or C, .44, (m >= 8)[17:19])
    s = L.flat(SKIRT)
    y, x = grid(s[2], s[3])
    m = (x >= 9) & (x < 23) & (y < long)
    paint(s, m)
    L.dim(s, .82, m & ((x == 9) | (x == 22) | (y == long - 1)))
    f = L.side('jacket', 'front')
    L.dim((f[0] + 5, f[1] + 11, 6, 1), .74)
    for k in range(stains):
        x0, y0 = int(r.integers(10, 20)), int(r.integers(2, long - 4))
        L.dim((s[0] + x0, s[1] + y0, 3, 2), .74), L.dim((s[0] + x0 + 1, s[1] + y0 + 2, 1, 1), .8)


def robe(L, r, slot, trim=None, trim_v=.62, sash=None, open_=0, wide=True, hem=27):
    """Long, to the feet, with wide sleeves."""
    shirt(L, r, slot, 'long', 'high', fold=.10)
    trousers(L, r, slot, .38)
    boots(L, r, 5, cuff=False, base=.36)
    if wide:
        for p in SLEEVES:
            q = L.ring(p)
            y = grid(q[2], q[3])[0]
            L.put(q, slot, cloth(q, r, fold=.12), (y >= 8) & (y < 21))
            L.dim((q[0], q[1] + 8, q[2], 1), 1.10)
            if trim: L.put((q[0], q[1] + 18, q[2], 3), trim, trim_v)
            L.dim((q[0], q[1] + 20, q[2], 1), .75)
    skirt(L, r, slot, hem, trim=trim, trim_v=trim_v, open_=open_)
    f = L.side('body', 'front')
    if trim:
        L.put((f[0] + 7, f[1], 2, 24), trim, trim_v)
        L.dim((f[0] + 6, f[1], 1, 24), .82), L.dim((f[0] + 9, f[1], 1, 24), .82)
        L.put((L.flat(SKIRT)[0] + 15, L.flat(SKIRT)[1], 2, hem - 3), trim, trim_v - .04)
    if sash:
        b = L.ring('body')
        L.put((b[0], b[1] + 16, b[2], 4), sash, .52 + .10 * wrapnoise(b[2], r, 1)[None, :])
        L.dim((b[0], b[1] + 19, b[2], 1), .72)
        s = L.flat(SKIRT)
        L.put((s[0] + 18, s[1], 3, 13), sash, .56), L.dim((s[0] + 20, s[1], 1, 13), .78)


def cape(L, r, slot, trim=None, trim_v=.62, long=36, tatter=0, fur=False):
    p = L.flat(CAPE)
    y, x = grid(p[2], p[3])
    m = y < long - (r.integers(0, tatter + 1, p[2])[None, :] if tatter else 0)
    L.put(p, slot, cloth(p, r, fold=.16, soft=1.5), m)
    if trim:
        L.put(p, trim, trim_v, m & ((y >= long - 3) | (x < 1) | (x > p[2] - 2)))
        L.dim(p, .8, m & (y == long - 4))
    j = L.ring('jacket')     # over the shoulders
    gy, gx = grid(j[2], j[3])
    d = np.abs(gx - 15.5)
    if fur:
        furry = .62 + r.normal(size=(j[3], j[2])) * .10
        L.put(j, C if fur == 1 else 0, furry if fur == 1 else np.array([232, 226, 214])[None, None, :] * (.72 + .5 * (furry[..., None] - .4)), (gy < 5 - (r.random(j[2]) < .5)) & ((d > 2.5) | (gy > 2)))
        L.put(L.top('jacket'), C if fur == 1 else 0, .66 if fur == 1 else 0xDAD4C6)
        for p2 in SLEEVES:
            q = L.ring(p2)
            gy2 = grid(q[2], q[3])[0]
            f2 = .62 + r.normal(size=(q[3], q[2])) * .10
            L.put(q, C if fur == 1 else 0, f2 if fur == 1 else np.array([232, 226, 214])[None, None, :] * (.72 + .5 * (f2[..., None] - .4)), gy2 < 4 - (r.random(q[2]) < .5))
            L.put(L.top(p2), C if fur == 1 else 0, .66 if fur == 1 else 0xDAD4C6)
        if fur == 2:
            for k in range(9): L.put((j[0] + int(r.integers(0, j[2])), j[1] + int(r.integers(0, 4)), 1, 1), 0, 0x2A2626)
    else:
        L.put(j, slot, cloth(j, r, fold=.05), (gy < 3) & ((d > 3) | (gx < 8) | (gx >= 24)))
        L.put(L.top('jacket'), slot, .6)
        f = L.side('jacket', 'front')
        L.put((f[0] + 3, f[1] + 1, 2, 2), METAL, .75), L.put((f[0] + 11, f[1] + 1, 2, 2), METAL, .75)


def pouch(L, r, slot=C):
    for p in (L.ring('pouch'), L.top('pouch'), L.under('pouch')): L.put(p, slot, leather(p, r, .50))
    f = L.side('pouch', 'front')
    L.dim((f[0], f[1] + 3, f[2], 1), .62), L.put((f[0] + 3, f[1] + 3, 2, 2), METAL, .7)


def gloves(L, r, slot=C, y=15, base=.42):
    for p in ARMS:
        q = L.ring(p)
        gy = grid(q[2], q[3])[0]
        L.put(q, slot, leather(q, r, base), gy >= y), L.put(L.under(p), slot, .3)
        L.dim((q[0], q[1] + y, q[2], 1), 1.2), L.dim((q[0], q[1] + y + 2, q[2], 1), .8)
        o = L.ring(SLEEVES[ARMS.index(p)])
        L.put((o[0], o[1] + y, o[2], 3), slot, base + .12), L.dim((o[0], o[1] + y + 2, o[2], 1), .75)


def scarf(L, r, slot):
    j = L.ring('jacket')
    gy, gx = grid(j[2], j[3])
    L.put(j, slot, .52 + .10 * np.sin(gy * 1.7 + gx * .35), gy < 4)
    L.put(L.top('jacket'), slot, .6)
    f = L.side('jacket', 'front')
    L.put((f[0] + 9, f[1] + 4, 4, 9), slot, .50), L.dim((f[0] + 12, f[1] + 4, 1, 9), .78), L.dim((f[0] + 9, f[1] + 11, 4, 1), .7)


# ---- signs, drawn on a chest of 16 or a skirt
SIGNS = dict(
    cross=['..##..', '..##..', '######', '######', '..##..', '..##..', '..##..', '..##..'],
    star=['#'],
    tree=['...##...', '.######.', '########', '.##..##.', '...##...', '...##...', '..####..'],
    crown=['#..##..#', '#.####.#', '########', '########'],
    sun=['#..##..#', '..####..', '.######.', '########', '.######.', '..####..', '#..##..#'],
    axe=['##.#.##', '#######', '#######', '##.#.##', '...#...', '...#...', '...#...'],
    fang=['##....##', '##....##', '.#....#.', '.##..##.', '..#..#..'],
    wave=['.##...##', '#..#.#..', '....#...', '.##...##', '#..#.#..', '....#...'],
    moon=['..###..', '.##....', '##.....', '##.....', '.##....', '..###..'],
    paw=['.#.##.#.', '.#.##.#.', '#..##..#', '..####..', '.######.', '.##..##.'],
    skull=['.#####.', '#######', '#..#..#', '###.###', '.#####.', '.#.#.#.'],
    flame=['...#...', '..##...', '.###.#.', '.#####.', '#######', '.#####.', '..###..'],
    rose=['..##..', '.####.', '##..##', '.####.', '..##..', '...#..', '..##..'],
    hill=['...#...', '..###..', '.##.##.', '##...##', '#######'])


def pentagram(L, place, cx, cy, R, slot, v=.7, ring=True):
    """Point down, thin, inside a circle."""
    _, _, w, h = place
    y, x = grid(w, h)
    p = [(cx + R * np.sin(np.pi + k * 4 * np.pi / 5), cy - R * np.cos(np.pi + k * 4 * np.pi / 5)) for k in range(6)]
    m = np.zeros((h, w), bool)
    for (ax, ay), (bx, by) in zip(p, p[1:]):
        for t in np.linspace(0, 1, 40):
            i, j = int(round(ax + (bx - ax) * t)), int(round(ay + (by - ay) * t))
            if 0 <= i < w and 0 <= j < h: m[j, i] = True
    L.put(place, slot, v, m)
    if ring: L.put(place, slot, v - .14, (np.abs(np.hypot(x - cx, y - cy) - R - .3) < .55) & ~m)


def sign(L, place, name, cx, y0, slot, v=.7):
    if name == 'star': return pentagram(L, place, 7.5, y0 + 4, 5, slot, v, False)
    rows = SIGNS[name]
    w = len(rows[0])
    for j, row in enumerate(rows):
        for i, c in enumerate(row):
            if c == '#': L.dot(place, int(round(cx - w / 2)) + i, y0 + j, slot, v - .02 * j)
