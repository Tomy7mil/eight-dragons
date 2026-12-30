"""The outfits (trade, sex, variant) and what goes on the head."""
import numpy as np
from people_lib import *
from people_clothes import *

OUT, HATS = {}, {}


def outfit(name, sexes='mf'):
    def add(f):
        OUT[name] = (f, sexes)
        return f
    return add


@outfit('swaddle')
def _(L, r, w):
    """a baby in its blanket"""
    whole(L, r, 'body', A), whole(L, r, 'jacket', A, .56)
    x, y, wd, h = L.ring('jacket')
    gy, gx = grid(wd, h)
    for k in range(4):      # the turns of a band
        band = np.abs(gy - 4 - 6 * k - np.sin(gx / wd * 2 * np.pi + k) * 1.4)
        L.dim((x, y, wd, h), 1.16, band < 1.1), L.dim((x, y, wd, h), .84, (band >= 1.1) & (band < 2))


# ---- on the fields and in the kitchen
@outfit('farmer_0')
def _(L, r, w):
    if w: return dress(L, r, A, B, neck='round', sleeve='half')
    trousers(L, r, B, patches=1), shirt(L, r, A, 'half', 'laced'), boots(L, r, 8), belt(L, r)
    f, b = L.side('jacket', 'front'), L.side('jacket', 'back')
    for p in (f, b):
        for x in (3, 11): L.put((p[0] + x, p[1], 2, 20), C, .46), L.dim((p[0] + x + 1, p[1], 1, 20), .8)


@outfit('farmer_1')
def _(L, r, w):
    if w:
        dress(L, r, A, B, neck='wide', sleeve='half')
        return apron(L, r, None, 0xD8CDB4, bib=False)
    trousers(L, r, C, .52), shirt(L, r, B, 'long', 'v'), boots(L, r, 7), vest(L, r, A), belt(L, r, part='body'), cuffs(L, B, .66)


@outfit('farmer_2')
def _(L, r, w):
    trousers(L, r, B, patches=2), shirt(L, r, A, 'long', 'laced', base=.50), boots(L, r, 9), belt(L, r, buckle=False), scarf(L, r, C)
    if w: skirt(L, r, B, 22)
    else: skirt(L, r, A, 9, fold=.10)


@outfit('cook_0')
def _(L, r, w):
    if w: dress(L, r, A, B, neck='wide', sleeve='half')
    else: trousers(L, r, A), shirt(L, r, B, 'half', 'laced'), boots(L, r, 6, cuff=False)
    apron(L, r, None, 0xEEE8DA, long=22, stains=2)


@outfit('cook_1')
def _(L, r, w):
    if w: dress(L, r, A, B, neck='round', sleeve='over')
    else: trousers(L, r, C, .5), shirt(L, r, B, 'half', 'v'), vest(L, r, A, open_=2, lace=True), boots(L, r, 8)
    apron(L, r, C, bib=False, long=18, stains=3)


@outfit('cook_2')
def _(L, r, w):
    if w: dress(L, r, A, B, neck='wide', sleeve='half', trim=B)
    else: trousers(L, r, B), shirt(L, r, A, 'half', 'round'), boots(L, r, 6, cuff=False)
    apron(L, r, None, 0xB8574A, bib=not w, long=20)
    if not w: scarf(L, r, B)


# ---- trades
@outfit('merchant_0')
def _(L, r, w):
    if w: dress(L, r, A, B, neck='wide', sleeve='over', trim=METAL, laced=True)
    else:
        trousers(L, r, B), shirt(L, r, A, 'long', 'high'), boots(L, r, 10), skirt(L, r, A, 12, trim=METAL, fold=.12)
        f = L.side('body', 'front')
        for k in range(6): L.dot(f, 7, 2 + 3 * k, METAL, .85), L.dot(f, 8, 2 + 3 * k, METAL, .6)
    cuffs(L, METAL, .62), belt(L, r), pouch(L, r)


@outfit('merchant_1')
def _(L, r, w):
    trousers(L, r, B), shirt(L, r, B, 'long', 'high'), boots(L, r, 8)
    vest(L, r, A, long=24, open_=3), skirt(L, r, A, 24 if w else 20, only='coat', trim=METAL)
    if w: skirt(L, r, B, 26, only=None), skirt(L, r, A, 22, only='coat', trim=METAL)
    j = L.ring('jacket')
    gy, gx = grid(j[2], j[3])
    d = np.abs(gx - 15.5)
    L.put(j, C, .66 + r.normal(size=(24, j[2])) * .10, (d > 2) & (d < 5) & (gy < 24) & (gx >= 8) & (gx < 24) | (gy < 3) & (d > 2))
    L.put(L.top('jacket'), C, .7), belt(L, r, slot=METAL, buckle=False), pouch(L, r)


@outfit('merchant_2')
def _(L, r, w):
    if w: dress(L, r, B, A, neck='round', sleeve='over', trim=METAL)
    else: trousers(L, r, A), shirt(L, r, B, 'long', 'laced'), boots(L, r, 9), vest(L, r, A, open_=2, lace=True)
    # a sash from the shoulder
    for s, sg in (('front', 1), ('back', -1)):
        p = L.side('jacket', s)
        y, x = grid(16, 24)
        d = (x if sg > 0 else 15 - x) * 1.35 - y + 1
        L.put(p, METAL, .58 + .1 * (np.abs(d) < 1), np.abs(d) < 2.2)
    belt(L, r), pouch(L, r)


@outfit('smith_0')
def _(L, r, w):
    trousers(L, r, B, .44), shirt(L, r, A, 'cap' if not w else 'half', 'round'), boots(L, r, 9), apron(L, r, C, long=22), gloves(L, r, C, 16)
    for p in ARMS:      # soot
        q = L.ring(p)
        L.dim(q, .72, r.random((q[3], q[2])) < .16 * (grid(q[2], q[3])[0] > 5))


@outfit('smith_1')
def _(L, r, w):
    trousers(L, r, A, .46), shirt(L, r, B, 'half', 'v'), boots(L, r, 10), vest(L, r, C, 24, 0, leathery=True), skirt(L, r, C, 18, only='tabard', fold=.05), belt(L, r, 17, part='jacket'), cuffs(L, C, .4, 15, 5)
    f = L.side('jacket', 'front')
    for y in range(3, 16, 4): L.dot(f, 3, y, METAL, .7), L.dot(f, 12, y, METAL, .7)


@outfit('miner_0')
def _(L, r, w):
    trousers(L, r, B, .42, patches=2), shirt(L, r, A, 'half', 'laced', base=.46), boots(L, r, 10), belt(L, r), pouch(L, r)
    for s in ('front', 'back'):
        p = L.side('jacket', s)
        for x in (3, 11): L.put((p[0] + x, p[1], 2, 19), C, .42)
    for part in ('body',) + ARMS + LEGS:
        q = L.ring(part)
        L.dim(q, .74, gaussian_filter(r.normal(size=(q[3], q[2])), 1.2) > .22)
    for p in PANTS:      # knees
        f = L.side(p, 'front')
        L.put((f[0] + 1, f[1] + 9, 6, 6), C, .46), L.dim((f[0] + 1, f[1] + 14, 6, 1), .7)


@outfit('miner_1')
def _(L, r, w):
    trousers(L, r, C, .42), shirt(L, r, B, 'long', 'round', base=.44), vest(L, r, A, 22, 1, leathery=True), boots(L, r, 11), belt(L, r, part='jacket', y=17), gloves(L, r), pouch(L, r)
    for q in (L.ring('jacket'), L.ring('rleg'), L.ring('lleg')): L.dim(q, .78, gaussian_filter(r.normal(size=(q[3], q[2])), 1.2) > .25)


@outfit('mage_0')
def _(L, r, w):
    robe(L, r, A, trim=METAL, sash=B)
    s = L.flat(SKIRT)
    for k in range(9):    # stars
        x, y = int(r.integers(1, 46)), int(r.integers(3, 22))
        L.dot(s, x, y, METAL, .9), [L.dot(s, x + a, y + b, METAL, .55) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if k % 3 == 0]


@outfit('mage_1')
def _(L, r, w):
    robe(L, r, B, trim=None, open_=0)
    vest(L, r, A, 24, 3), skirt(L, r, B, 27), skirt(L, r, A, 25, only='coat', trim=METAL), belt(L, r, 16), pouch(L, r), cape(L, r, A, METAL, long=32)


@outfit('mage_2')
def _(L, r, w):
    robe(L, r, A, trim=B, trim_v=.55), belt(L, r, 16)
    f = L.side('jacket', 'front')
    y, x = grid(16, 24)
    ring = np.abs(np.hypot(x - 7.5, y - 8) - 3.2) < .6
    L.put(f, METAL, .8, ring), L.put((f[0] + 7, f[1] + 7, 2, 2), EYE, .85)


@outfit('tamer_0')
def _(L, r, w):
    trousers(L, r, B), shirt(L, r, B, 'long', 'laced'), vest(L, r, C, 24, 1, leathery=True), skirt(L, r, C, 12, only='coat', fold=.08), boots(L, r, 12), gloves(L, r, C, 13), belt(L, r, part='jacket', y=17)
    cape(L, r, C, None, long=20, fur=1)
    p = L.flat(CAPE)
    L.clear(p)


@outfit('tamer_1')
def _(L, r, w):
    trousers(L, r, C, .46), shirt(L, r, A, 'long', 'v'), boots(L, r, 11), gloves(L, r, C, 12), belt(L, r), pouch(L, r)
    # scales sewn on the chest and the shoulders
    for part in ('jacket',) + SLEEVES:
        q = L.ring(part)
        y, x = grid(q[2], q[3])
        c = (x + (y // 3 % 2) * 2) % 4
        v = .52 + np.where((y % 3 == 2) & (c % 3 == 0), -.20, 0) + np.where(y % 3 == 0, .10, 0) - np.where((y % 3 == 0) & (c % 3 == 0), .12, 0) + r.normal(size=(q[3], q[2])) * .03
        L.put(q, B, v, (y < 13) if part == 'jacket' else (y < 7)), L.put(L.top(part), B, .6)
    if w: skirt(L, r, A, 20, only='coat')


@outfit('hunter_0')
def _(L, r, w):
    trousers(L, r, C, .48), shirt(L, r, B, 'long', 'laced'), vest(L, r, A, 24, 1), skirt(L, r, A, 13, fold=.12), boots(L, r, 13), gloves(L, r, C, 14), belt(L, r, part='jacket', y=17), cape(L, r, A, None, long=30, tatter=3)
    for s, sg in (('front', 1), ('back', -1)):      # strap of the quiver
        p = L.side('jacket', s)
        y, x = grid(16, 24)
        d = (15 - x if sg > 0 else x) * 1.4 - y
        L.put(p, C, .40, np.abs(d) < 1.6)


@outfit('hunter_1')
def _(L, r, w):
    trousers(L, r, B), shirt(L, r, A, 'long', 'v'), vest(L, r, C, 20, 2, leathery=True, lace=True), boots(L, r, 12), gloves(L, r, C, 15), belt(L, r), pouch(L, r), scarf(L, r, B)
    if w: skirt(L, r, A, 14)


# ---- temples and thrones
@outfit('priest_catholic_0')
def _(L, r, w):
    robe(L, r, 0 or A, wide=True), belt(L, r, 16, A, buckle=False)
    f = L.side('jacket', 'front')
    L.put((f[0] + 5, f[1], 6, 2), 0, 0xF2EEE4)
    b = L.side('body', 'front')
    for k in range(7): L.dot(b, 7, 3 + 3 * k, B, .55), L.dot(b, 8, 3 + 3 * k, B, .4)
    for y in range(2, 9): L.dot(f, 4 + y // 3, y, METAL, .6), L.dot(f, 11 - y // 3, y, METAL, .5)
    sign(L, f, 'cross', 8, 9, METAL, .85)


@outfit('priest_catholic_1')
def _(L, r, w):
    robe(L, r, B, wide=True)        # white alb under a chasuble
    j = L.ring('jacket')
    y, x = grid(j[2], j[3])
    d = np.abs(np.where(x < 32, x - 15.5, x - 39.5))
    L.put(j, B, cloth(j, r, fold=.08, base=.62), (d < 8))
    L.put(j, METAL, .62, (d < 1.6) | (np.abs(y - 7) < 1.6) & (d < 6)), L.put(L.top('jacket'), B, .64)
    s = L.flat(SKIRT)
    y, x = grid(s[2], s[3])
    d = np.abs(np.where(x < 28, x - 15.5, x - 39.5))
    L.put(s, METAL, .62, (d < 1.6) & (y < 22)), L.put(s, METAL, .66, (y == 23) & (d < 8))
    for p in SLEEVES:
        q = L.ring(p)
        L.put((q[0], q[1] + 18, q[2], 3), METAL, .60)


@outfit('priest_satanic_0')
def _(L, r, w):
    robe(L, r, A, trim=B, trim_v=.5, sash=B), cape(L, r, A, B, .5, long=34, tatter=2)
    f = L.side('jacket', 'front')
    pentagram(L, f, 7.5, 9, 5.4, METAL, .72)


@outfit('priest_satanic_1')
def _(L, r, w):
    robe(L, r, B, trim=None), vest(L, r, A, 24, 2), skirt(L, r, B, 27), skirt(L, r, A, 26, only='coat', trim=METAL, trim_v=.45), belt(L, r, 16)
    for k in range(4): L.put((L.side('jacket', 'front')[0] + 2 + 9 * (k % 2), L.side('jacket', 'front')[1] + 6 + 5 * (k // 2), 3, 1), METAL, .6)


@outfit('priest_old_0')
def _(L, r, w):
    robe(L, r, A, trim=B, trim_v=.55), belt(L, r, 16, C, buckle=False)
    j, s = L.ring('jacket'), L.flat(SKIRT)
    for k in range(26):       # leaves over the shoulders
        x, y = int(r.integers(0, j[2])), int(r.integers(0, 6))
        L.put((j[0] + x, j[1] + y, min(2, j[2] - x), 1), 0, [0x5E8A3A, 0x7FA84A, 0x486E30, 0xA8893A][k % 4])
    for k in range(8): L.dot(s, int(r.integers(9, 23)), int(r.integers(6, 24)), B, .75)
    f = L.side('jacket', 'front')
    for y in range(2, 9): L.dot(f, 4 + y // 3, y, C, .6), L.dot(f, 11 - y // 3, y, C, .5)
    L.put((f[0] + 6, f[1] + 9, 4, 4), METAL, .7), L.put((f[0] + 7, f[1] + 10, 2, 2), EYE, .9)


@outfit('lord_0')
def _(L, r, w):
    if w: dress(L, r, A, B, neck='wide', sleeve='over', trim=METAL, laced=False)
    else:
        trousers(L, r, B), shirt(L, r, A, 'long', 'high'), boots(L, r, 12), skirt(L, r, A, 14, trim=METAL)
        f = L.side('body', 'front')
        L.put((f[0] + 7, f[1], 2, 18), METAL, .66)
    f = L.side('jacket', 'front')
    y, x = grid(16, 24)
    brocade = ((x + y) % 6 == 0) & ((x - y) % 6 == 0)
    L.put(f, METAL, .7, brocade & (y > 5)), cuffs(L, METAL, .66), belt(L, r, slot=METAL, buckle=False), cape(L, r, B, METAL, long=36, fur=2)
    for k in range(6): L.put((f[0] + 3 + 2 * k, f[1] + 5 + (0 if k in (0, 5) else 1 if k in (1, 4) else 2), 1, 1), METAL, .9)
    L.put((f[0] + 7, f[1] + 8, 2, 2), EYE, .8)


@outfit('lord_1')
def _(L, r, w):
    robe(L, r, A, trim=METAL, sash=METAL), cape(L, r, A, METAL, long=36, fur=1)


@outfit('beggar_0')
def _(L, r, w):
    trousers(L, r, B, .40, patches=3), shirt(L, r, A, 'half', 'laced', base=.42)
    if w: skirt(L, r, A, 22, base=.42)
    b = L.ring('body')
    y, x = grid(b[2], b[3])
    L.put(b, C, .40, (y >= 18) & (y < 20))      # a rope
    for part in ('body',) + ARMS + LEGS:         # stains and holes
        q = L.ring(part)
        n = gaussian_filter(r.normal(size=(q[3], q[2])), 1.1)
        L.dim(q, .72, n > .28), L.clear(q, (n < -.52) & (part != 'body'))
    for p in LEGS:                               # torn above bare feet
        q = L.ring(p)
        cut = 17 + r.integers(0, 4, q[2])
        L.clear(q, grid(q[2], q[3])[0] > cut[None, :]), L.clear(L.under(p))
    s = L.flat(SKIRT)
    L.clear(s, grid(s[2], s[3])[0] > 20 - r.integers(0, 6, s[2])[None, :])


@outfit('beggar_1')
def _(L, r, w):
    trousers(L, r, B, .38, patches=2), shirt(L, r, B, 'long', 'round', base=.40), cape(L, r, A, None, long=30, tatter=8), skirt(L, r, A, 16, base=.42)
    j = L.ring('jacket')
    y, x = grid(j[2], j[3])
    L.put(j, A, cloth(j, r, base=.42), y < 17 - r.integers(0, 6, j[2])[None, :]), L.put(L.top('jacket'), A, .5)
    s = L.flat(SKIRT)
    L.clear(s, grid(s[2], s[3])[0] > 15 - r.integers(0, 7, s[2])[None, :])
    for k in range(4):
        q = (j[0] + int(r.integers(0, 40)), j[1] + int(r.integers(4, 12)), 4, 4)
        L.put(q, C, .44), L.dim((q[0], q[1], 4, 1), .7), L.dim((q[0], q[1] + 3, 4, 1), .7)
    for p in LEGS:
        q = L.ring(p)
        L.put((q[0], q[1] + 17, q[2], 7), C, .36 + r.normal(size=(7, q[2])) * .05)       # rags for shoes
        for k in (18, 20, 22): L.dim((q[0], q[1] + k, q[2], 1), .7)


# ---- arms: A the surcoat, B its sign and trim
def guard(L, r, w, emblem, plates=1, long=20):
    trousers(L, r, C, .42)
    for part in ('body',) + ARMS:
        q = L.ring(part)
        L.put(q, METAL, mail(q, r) - .04), L.put(L.top(part), METAL, .5)
        edges(L, part, .85)
    for p in LEGS:
        q = L.ring(p)
        L.put((q[0], q[1], q[2], 9), METAL, mail((0, 0, q[2], 9), r) - .06)
    boots(L, r, 12, base=.40)
    gloves(L, r, C, 15, .40)
    j = L.ring('jacket')
    y, x = grid(j[2], j[3])
    d = np.abs(np.where(x < 28, x - 15.5, x - 39.5))
    m = (d < 8) & ~((y < 3) & (d < 3.5) & (x < 28))
    L.put(j, A, cloth(j, r, fold=.08), m)
    L.dim(j, .82, m & (d > 6.6))
    skirt(L, r, A, long, only='tabard', trim=B, trim_v=.58)
    belt(L, r, 17, part='jacket')
    sign(L, L.side('jacket', 'front'), emblem, 8, 6, B, .74), sign(L, L.side('jacket', 'back'), emblem, 8, 6, B, .66)
    if plates:
        for p in SLEEVES:
            q = L.ring(p)
            gy = grid(q[2], q[3])[0]
            L.put(q, METAL, plate(q, r), gy < 8), L.put(L.top(p), METAL, .74)
            L.dim((q[0], q[1] + 7, q[2], 1), .62), L.dim((q[0], q[1] + 4, q[2], 1), .78), L.dim((q[0], q[1] + 5, q[2], 1), 1.15)
        if plates > 1:
            for p in SLEEVES:
                q = L.ring(p)
                L.put((q[0], q[1] + 13, q[2], 7), METAL, plate((0, 0, q[2], 7), r)), L.dim((q[0], q[1] + 13, q[2], 1), 1.15), L.dim((q[0], q[1] + 19, q[2], 1), .65)
            for p in PANTS:
                q = L.ring(p)
                L.put((q[0], q[1] + 9, q[2], 13), METAL, plate((0, 0, q[2], 13), r)), L.dim((q[0], q[1] + 13, q[2], 1), .7), L.dim((q[0], q[1] + 12, q[2], 1), 1.15), L.dim((q[0], q[1] + 21, q[2], 1), .65)


for _name in SIGNS:
    OUT['guard_' + _name] = ((lambda e: lambda L, r, w: guard(L, r, w, e, 2 if e in ('cross', 'star') else 1))(_name), 'mf')


def knight(L, r, w, emblem):
    guard(L, r, w, emblem, 2, 24)
    j = L.ring('jacket')
    y, x = grid(j[2], j[3])
    L.put(j, METAL, plate(j, r), y < 5), L.put(L.top('jacket'), METAL, .72), L.dim((j[0], j[1] + 4, j[2], 1), .6)
    cape(L, r, A, B, long=36)


# the cross is for those of the Church only
OUT['knight'] = (lambda L, r, w: knight(L, r, w, 'cross'), 'mf')
for _name in SIGNS:
    if _name != 'cross': OUT['knight_' + _name] = ((lambda e: lambda L, r, w: knight(L, r, w, e))(_name), 'mf')


# ---- on the head: hat (over the hair), brim, crown and cone
def hat(name):
    def add(f):
        HATS[name] = f
        return f
    return add


def whole(L, r, part, slot, v=.55, fold=.05):
    for p in (L.ring(part), L.top(part), L.under(part)): L.put(p, slot, cloth(p, r, fold=fold, base=v))


def straw(p, r, base=.55):
    y, x = grid(p[2], p[3])
    v = base + .10 * ((x + y) % 2) - .06 * ((x + 2 * y) % 5 == 0) + r.normal(size=(p[3], p[2])) * .05
    return np.array([222, 184, 104])[None, None, :] * (.45 + v)[..., None]


def disc(L, part, cut=1):
    for p in (L.top(part), L.under(part)):
        n = p[2]
        y, x = grid(n, n)
        k = (n - 1) / 2
        L.clear(p, np.abs(x - k) + np.abs(y - k) > 2 * k - 2 * cut + .1)
    q = L.ring(part)        # and what stood on its edge there
    x = np.arange(q[2]) % (q[2] // 4)
    L.clear(q, ((x < 2 * cut) | (x >= q[2] // 4 - 2 * cut))[None, :])


@hat('straw')
def _(L, r):
    for p in (L.top('brim'), L.under('brim'), L.ring('brim'), L.ring('crown'), L.top('crown')): L.put(p, 0, straw(p, r, .58 if p[3] > 4 else .45))
    L.dim(L.under('brim'), .62)
    disc(L, 'brim', 2)
    c = L.ring('crown')
    L.put((c[0], c[1] + 5, c[2], 3), A, .5), L.dim((c[0], c[1] + 7, c[2], 1), .75)


@hat('felt')
def _(L, r):
    whole(L, r, 'brim', C, .5), whole(L, r, 'crown', C, .54), disc(L, 'brim', 2)
    c = L.ring('crown')
    L.put((c[0], c[1] + 6, c[2], 2), B, .5), L.dim(L.under('brim'), .7)


@hat('beret')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    L.put(b, A, cloth(b, r), y < 4), L.put(L.top('hat'), A, cloth(L.top('hat'), r, base=.56))
    L.put((b[0], b[1] + 4, b[2], 1), METAL, .7)
    whole(L, r, 'brim', A, .56, .08), disc(L, 'brim', 2), L.dim(L.under('brim'), .6)
    c = L.side('crown', 'right')
    for k in range(7): L.put((c[0] + 3 + k, c[1] + 7 - k, 3, 1), 0, [0xF0EAE0, 0xE8E0D0, 0xD8E4F0][k % 3])


@hat('cap')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = (x >= 16) & (x < 32)
    L.put(b, C, leather(b, r, .5), y < np.where(f, 5, 9)), L.put(L.top('hat'), C, leather(L.top('hat'), r, .54))
    L.dim(b, 1.25, y == np.where(f, 4, 8)), L.dim(b, .7, (x % 16 == 0) & (y < 8))


@hat('coif')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    cream = np.array([232, 224, 206])[None, None, :]
    m = (y < 4) | (f > 7) & ((f > 9) | (y < 12))
    L.put(b, 0, cream * (.55 + .8 * (cloth(b, r, fold=.08) - .1))[..., None], m), L.put(L.top('hat'), 0, cream[0] * .96)
    L.dim(b, .84, (y == 3) & (f < 7.6))


@hat('headscarf')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    L.put(b, A, cloth(b, r, fold=.09, base=.54), (y < 4) | (f > 7)), L.put(L.top('hat'), A, cloth(L.top('hat'), r))
    L.dim(b, 1.18, (y == 3) & (f < 8) | (np.abs(f - 7.8) < .5) & (y > 3))
    m = L.ring('mane')
    L.put(m, A, cloth(m, r, fold=.14)), L.put(L.top('mane'), A, .5), L.clear(m, grid(m[2], m[3])[0] > 11), L.clear(L.under('mane'))


@hat('bandana')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    L.put(b, A, cloth(b, r, fold=.06), (y < 5) & (y >= 0)), L.put(L.top('hat'), A, cloth(L.top('hat'), r))
    L.dim(b, .8, y == 4)
    p = L.side('hat', 'back')
    L.put((p[0] + 6, p[1] + 5, 2, 5), A, .5), L.put((p[0] + 9, p[1] + 5, 2, 4), A, .42)


@hat('helmet_lamp')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    L.put(b, METAL, plate(b, r, .46), y < 5), L.put(L.top('hat'), METAL, .52), L.dim(b, 1.3, y == 4), L.dim(b, .7, (x % 16 == 0) & (y < 4))
    f = L.side('hat', 'front')
    L.put((f[0] + 6, f[1], 4, 4), 0, 0xC8A050), L.put((f[0] + 7, f[1] + 1, 2, 2), 0, 0xFFF2B0)


@hat('wizard')
def _(L, r):
    whole(L, r, 'brim', A, .48), disc(L, 'brim', 2), L.dim(L.under('brim'), .65)
    for p in ('crown', 'cone1', 'cone2', 'cone3'): whole(L, r, p, A, .54, .08)
    c = L.ring('crown')
    L.put((c[0], c[1] + 4, c[2], 3), METAL, .60), L.dim((c[0], c[1] + 6, c[2], 1), .7)
    f = L.side('crown', 'front')
    L.put((f[0] + 6, f[1] + 3, 4, 5), METAL, .85), L.put((f[0] + 7, f[1] + 4, 2, 3), A, .3)
    for p in ('cone1', 'cone2'):
        q = L.ring(p)
        for k in range(4): L.dot(q, int(r.integers(0, q[2])), int(r.integers(0, q[3])), METAL, .8)


def hood(L, r, slot, trim=None, base=.52, deep=False):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    m = (y < (4 if not deep else 5)) | (f > (7 if not deep else 6))
    L.put(b, slot, cloth(b, r, fold=.07, base=base), m), L.put(L.top('hat'), slot, cloth(L.top('hat'), r, base=base + .05))
    rim = m & ((np.abs(f - (7.5 if not deep else 6.5)) < .6) & (y > 3) | (y == (3 if not deep else 4)) & (f < 8))
    if trim: L.put(b, trim, .55, rim)
    else: L.dim(b, 1.2, rim)
    L.put(L.under('hat'), slot, .3, grid(16, 16)[0] > 4)


@hat('hood')
def _(L, r): hood(L, r, A)


@hat('cowl')
def _(L, r): hood(L, r, A, B, .48, True)


@hat('rag')
def _(L, r):
    hood(L, r, A, None, .42)
    b = L.ring('hat')
    n = gaussian_filter(r.normal(size=(b[3], b[2])), 1.1)
    L.dim(b, .72, n > .25), L.put((b[0] + 40, b[1] + 5, 5, 5), C, .44), L.dim((b[0] + 40, b[1] + 5, 5, 1), .7)


@hat('zucchetto')
def _(L, r):
    t = L.top('hat')
    y, x = grid(16, 16)
    L.put(t, B, .5 + .1 * np.cos(np.hypot(x - 7.5, y - 7.5) / 3), np.hypot(x - 7.5, y - 7.5) < 6.5)


@hat('wreath')
def _(L, r):
    b = L.ring('hat')
    for x in range(64):
        for k in range(3):
            if r.random() < .8: L.put((b[0] + x, b[1] + 2 + k + int(r.integers(0, 2)), 1, 1), 0, [0x5E8A3A, 0x7FA84A, 0x486E30, 0x96B85A, 0xC8B04A][int(r.integers(0, 5))])
    for x in range(3, 64, 9): L.put((b[0] + x, b[1] + 2, 2, 2), 0, [0xE8E0F0, 0xD86A7A, 0xF0C850][x % 3])


@hat('circlet')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    L.put(b, METAL, .66 + .12 * np.cos(x / 3), (y == 3) | (y == 4)), L.dim(b, .75, y == 4)
    f = L.side('hat', 'front')
    L.put((f[0] + 6, f[1] + 2, 4, 3), METAL, .82), L.put((f[0] + 7, f[1] + 3, 2, 1), EYE, .85)


@hat('crown')
def _(L, r):
    c = L.ring('crown')
    y, x = grid(c[2], c[3])
    m = (y >= 5) | (y >= 1) & (np.abs(x % 8 - 3.5) < 1) | (y >= 3) & (np.abs(x % 8 - 3.5) < 2)
    L.put(c, METAL, .64 + .14 * np.cos(x / 2.5) - .03 * y, m), L.dim(c, .74, y == 7), L.dim(c, 1.2, y == 5)
    for k in range(8): L.put((c[0] + 3 + 8 * k, c[1] + 5, 2, 2), 0, [0xC8283A, 0x2A6AC8, 0x2AA85A][k % 3])


@hat('band')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    L.put(b, B, .5 + .12 * ((x // 2) % 2), (y == 3) | (y == 4) | (y == 5)), L.dim(b, .75, y == 5)


@hat('kettle')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    L.put(b, METAL, mail(b, r), (f > 7.6) & (y > 4) | (y >= 15) & (f > 5)), L.put(b, METAL, plate(b, r), y < 5), L.put(L.top('hat'), METAL, .7)
    for p in (L.top('brim'), L.under('brim'), L.ring('brim')): L.put(p, METAL, plate(p, r, .58))
    disc(L, 'brim', 3), L.dim(L.under('brim'), .5)
    c = L.ring('crown')
    L.put(c, METAL, plate(c, r, .62)), L.put(L.top('crown'), METAL, .74), L.dim((c[0], c[1], c[2], 1), 1.2)
    for k in range(0, c[2], 8): L.dim((c[0] + k, c[1] + 6, 1, 1), .4), L.dim((c[0] + k + 4, c[1], 1, 6), 1.14)


@hat('nasal')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    L.put(b, METAL, mail(b, r), (f > 7.6) & (y > 5)), L.put(b, METAL, plate(b, r), y < 6), L.put(L.top('hat'), METAL, .7)
    L.put(b, METAL, .66, (f < 1.1) & (y < 12)), L.dim(b, .72, (y == 5) & (f > 1.1)), L.dim(b, 1.18, y == 4), L.put(b, B, .6, (y == 3) & (f > 1.2))
    t = L.top('hat')
    L.put((t[0] + 7, t[1], 2, 16), METAL, .85)


@hat('sallet')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    slit = (y == 8) & (f < 6.6) & (f > .9) | (y == 9) & (f < 6) & (f > 1.4)
    m = ((y < 11) | (f > 7.6) & (y < 14)) & ~slit
    L.put(b, METAL, plate(b, r, .54), m), L.put(L.top('hat'), METAL, .68), L.dim(b, .62, (y == 7) & (f < 7) | (y == 10) & (f < 8)), L.dim(b, 1.25, (y == 6) & (f < 8))
    t = L.top('hat')
    L.put((t[0] + 7, t[1], 2, 16), METAL, .85)
    L.put(b, METAL, .84, (f < 1) & (y < 7))
    c = L.side('crown', 'right')


@hat('leafhelm')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    f = np.abs(x - 23.5)
    m = (y < 4 - (f < 2)) | (f > 6.6) & (f < 9) & (y < 12) | (f >= 9) & (y < 6) | (f < 1) & (y < 6)
    L.put(b, METAL, plate(b, r, .60), m), L.put(L.top('hat'), METAL, .72)
    L.put(b, B, .7, m & ((y + (f // 2)) % 5 == 0) & (y < 6)), L.dim(b, .74, (f > 8) & (f < 9) & (y < 12))


@hat('turban')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    v = .54 + .16 * np.sin((y * 1.5 + x * .22))
    L.put(b, B, v, y < 6), L.put(L.top('hat'), B, .6)
    c = L.ring('crown')
    y, x = grid(c[2], c[3])
    L.put(c, B, .56 + .16 * np.sin(y * 1.5 - x * .25)), L.put(L.top('crown'), B, .62)
    f = L.side('hat', 'front')
    L.put((f[0] + 7, f[1] + 2, 2, 2), METAL, .85)


@hat('furcap')
def _(L, r):
    b = L.ring('hat')
    y, x = grid(b[2], b[3])
    L.put(b, C, .58 + r.normal(size=(16, 64)) * .10, (y < 6) | (np.abs(x - 23.5) > 8.5) & (y < 11)), L.put(L.top('hat'), A, cloth(L.top('hat'), r))
    c = L.ring('crown')
    L.put(c, A, cloth(c, r)), L.put(L.top('crown'), A, .6)
