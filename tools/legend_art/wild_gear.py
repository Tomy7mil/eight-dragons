"""What people put on animals: saddles and bridles, armour for horses, wolves and nautili. Cut to measure for the new bodies."""
from wild import *
from wild_cow import F
from wild_air import show
from wild_odd import tiles
R = ramp; LEATH = R('1c0e08 3e2010 683818 965628 c4824a e8b484'); DARKL = R('0e0806 221208 3e2212 5e361e 865430'); GOLDS = R('5a3a08 a0701a dca83a f8d878 fff4c0'); IRONS = R('14181e 323a44 5c6672 8c97a3 bcc6d0 e8eef4'); CLOTHR = R('2c0810 5a1420 8c2834 b84a50 dc8480'); FLEECE = R('6a6252 a89e88 d8cfb8 f2ecdc ffffff')


def metal(colours, seed=1, base=0.55):
    """polished: a band of light across every plate, a bright upper edge, dents"""
    def m(f):
        b = 0.16 * np.exp(-((f.v - 0.3 - 0.12 * f.u) / 0.13) ** 2) * (f.side not in 'ud'); t = base + b + 0.10 * (noise(f.W, 1.8, seed) - 0.5) - 0.12 * (noise(f.W, 0.8, seed + 3) > 0.86); return lit(f, t, colours, 0.45, rim=0.12), np.full(f.u.shape, 255.0), None
    return m


def hide_(colours, seed=1, base=0.55, stitch=None):
    def m(f):
        t = base + 0.12 * (noise(f.W, 1.6, seed) - 0.5); rgb = lit(f, t, colours, 0.45, rim=0.06)
        if stitch is not None and min(f.w, f.h) > f.k * 2: e = np.floor(f.edge / 1.0); on = (e == 1) & ((f.i + f.j) % 4 < 2); rgb = np.where(on[..., None], hexc(stitch), rgb)
        return rgb, np.full(f.u.shape, 255.0), None
    return m


# ---- saddles
def seat(r, b, y, z, w, k=1.0, stirrup=True, low=None):
    """a saddle on a back at height y: a fleece, flaps, a seat between pommel and cantle, a girth and stirrups. w: half the width of the animal"""
    L, D, G = lambda n=0: hide_(LEATH, 3 + n, stitch='d8b078'), lambda n=0: hide_(DARKL, 13 + n), metal(GOLDS, 5, 0.6); I = metal(IRONS, 7, 0.55); X = w + 0.35
    r.c(b, coat(FLEECE, seed=9, base=0.55), (0, y + 0.3, z), (2 * w - 1.6, 0.7, 9.6 * k)); r.c(b, coat(CLOTHR, (lambda f: 0.35 - np.abs(f.Y - (y - 5.3 * k)), GOLDS, 0.05), seed=8), (0, y - 2.9 * k, z), (2 * X + 0.1, 5.9 * k, 9.4 * k)); r.c(b, L(), (0, y + 1.1 * k, z + 0.2), (w * 1.24, 1.2 * k, 7.0 * k)); r.c(b, L(1), (0, y + 1.7 * k, z + 0.6), (w * 0.84, 0.6 * k, 4.6 * k))
    r.c(b, D(), (0, y + 1.9 * k, z - 3.5 * k), (w * 0.9, 2.0 * k, 1.2 * k)); r.c(b, L(2), (0, y + 3.3 * k, z - 3.7 * k), (1.2 * k, 1.4 * k, 1.1 * k)); r.c(b, G, (0, y + 4.1 * k, z - 3.7 * k), (1.7 * k, 0.5 * k, 1.5 * k)); r.c(b, D(1), (0, y + 2.1 * k, z + 4.0 * k), (w * 1.24, 2.4 * k, 1.1 * k)); r.c(b, L(3), (0, y + 3.5 * k, z + 4.1 * k), (w * 0.86, 0.8 * k, 1.0 * k)); r.c(b, solid(R('3a3a2c 6a6a4c 9c9a70 c8c69c'), base=0.55, streak=(0, 1.4, 0.14)), (0, y + 1.7 * k, z + 5.7 * k), (w * 1.7, 1.9 * k, 1.9 * k))
    low = y - 10.4 * k if low is None else low; r.c(b, D(2), (0, low, z - 0.8), (2 * w - 0.4, 0.6, 1.7 * k))
    for q in (1, -1):
        r.c(b, L(4), (q * (X + 0.25), y - 2.6 * k, z - 0.4), (0.5, 6.6 * k, 4.8 * k)); r.c(b, L(5), (q * (X + 0.4), y - 1.0 * k, z - 0.4), (0.5, 3.0 * k, 3.2 * k)); r.c(b, G, (q * (X + 0.62), y - 2.0 * k, z - 0.4), (0.25, 0.9 * k, 0.9 * k)); r.c(b, D(3), (q * X, (y - 5.6 * k + low) / 2, z - 0.8), (0.45, y - 5.6 * k - low + 0.4, 1.6 * k)); r.c(b, G, (q * (X + 0.2), y - 6.6 * k, z - 0.8), (0.3, 1.0, 1.2))
        if stirrup: x = q * (X + 0.75); r.c(b, D(4), (x, y - 6.6 * k, z - 0.5), (0.35, 4.6 * k, 0.8)); r.c(b, I, (x, y - 9.0 * k, z - 0.5), (0.7, 0.6, 2.2 * k)); [r.c(b, I, (x, y - 10.1 * k, z - 0.5 + e * 1.0 * k), (0.6, 2.2 * k, 0.4)) for e in (1, -1)]; r.c(b, I, (x, y - 11.2 * k, z - 0.5), (1.9 * k, 0.5, 2.5 * k))


def horse_saddle(r, s):
    seat(r, 'saddle', 21.2, 0.5, 5.0); S_ = lambda n=0: hide_(LEATH, 23 + n, 0.5); G = metal(GOLDS, 5, 0.6); h, m = 'head_saddle', 'mouth_saddle_wrap'
    r.c(h, S_(), (0, 30.6, -13.75), (4.9, 0.8, 0.6)); r.c(h, S_(1), (0, 31.5, -9.4), (4.2, 0.5, 0.9)); r.c(m, S_(2), (0, 28.3, -16.0), (3.75, 4.2, 0.9)); r.c(m, S_(3), (0, 30.6, -14.9), (0.7, 0.45, 2.4))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.tilt(h, S_(4), (q * 2.62, 31.4, -9.4), (-24, 0, 0), (-0.2, -4.2, -0.4), (0.4, 4.4, 0.8)); r.c(h, S_(5), (q * 2.55, 27.4, -13.6), (0.4, 0.8, 5.0)); r.c(h, G, (q * 2.62, 30.6, -13.4), (0.5, 1.1, 1.1)); g = f'{side}_saddle_mouth'; r.c(g, G, (q * 2.05, 27.0, -16.6), (0.45, 1.7, 1.7)); r.c(g, flat('1c0e08'), (q * 2.12, 27.0, -16.6), (0.4, 0.7, 0.7))
        l = f'{side}_saddle_line'; r.limb(l, S_(6), (q * 2.3, 23.0, -20.2), (q * 3.1, 22.4, -12.6), 0.35, 0.6); r.limb(l, S_(7), (q * 3.1, 22.4, -12.6), (q * 1.6, 25.2, -4.4), 0.35, 0.6)


def pig_saddle(r, s): seat(r, 'body_', 14.4, 0.6, 5.0, 0.72, low=6.0)


def nautilus_saddle(r, s):
    b = 'shell'; seat(r, b, 18.0, 0.4, 3.6, 0.8, stirrup=False, low=17.6); L = lambda n=0: hide_(LEATH, 43 + n, 0.5); G = metal(GOLDS, 5, 0.6)
    for z in (-3.4, 3.6): r.c(b, L(), (0, 18.0, z), (11.8, 0.6, 1.2)); [(r.c(b, L(1), (q * 7.1, 13.6, z), (0.5, 9.4, 1.2)), r.c(b, L(2), (q * 6.2, 17.7, z), (1.6, 0.6, 1.2)), r.c(b, G, (q * 7.35, 11.0, z), (0.4, 1.6, 1.8))) for q in (1, -1)]


def camel_saddle(r, s):
    """a throne of rugs on the hump, with a frame of wood, tassels, a bridle with a pompom"""
    b, h = 'saddle', 'bridle'; W = lambda n=0: solid(R('2a1a0c 4e3218 7a5228 a4763e cca064'), 3 + n, base=0.5); G = metal(GOLDS, 5, 0.6); L = lambda n=0: hide_(LEATH, 13 + n, 0.5); red, blue = CLOTHR, R('0a1436 16266a 2a48a4 4c78d8 98b8f4')
    def rug(c, trim, lo, hi):
        def m(f): t = 0.58 + 0.04 * (((f.i + f.j) // 2) % 2); rgb = lit(f, t, c, 0.35); a = f.Z if abs(f.n[0]) > 0.5 or abs(f.n[1]) > 0.5 else f.X; y = f.Y; d = np.abs(((a + 60) % 3.0) - 1.5) + np.abs(((y + 60) % 3.4) - 1.7); on = (d < 1.2) & (d > 0.6) | (np.abs(y - lo - 0.8) < 0.4); return np.where(on[..., None], lit(f, 0.65, trim, 0.3), rgb), np.full(f.u.shape, 255.0), None
        return m
    r.c(b, rug(red, GOLDS, 24.2, 32), (0, 28.2, 0.0), (15.8, 8.2, 11.4)); r.c(b, rug(red, GOLDS, 24.2, 32), (0, 31.9, 0.0), (10.2, 1.4, 12.4)); r.c(b, rug(blue, FLEECE, 33, 38), (0, 35.4, -0.4), (9.8, 4.0, 9.6)); r.c(b, L(), (0, 38.0, -0.4), (7.6, 1.4, 8.8)); r.c(b, L(1), (0, 38.9, 0.0), (5.4, 0.8, 5.8))
    for z in (-5.4, 5.0): r.c(b, W(), (0, 38.8, z), (8.4, 1.0, 1.0)); [r.tilt(b, W(1), (q * 3.6, 38.6, z), (0, 0, q * -14), (-0.5, -5.8, -0.5), (1.0, 8.6, 1.0)) for q in (1, -1)]; r.c(b, W(2), (0, 40.6, z), (4.4, 1.2, 1.0)); r.c(b, G, (0, 41.6, z), (1.3, 1.1, 1.2))
    for q in (1, -1):
        [r.c(b, solid(GOLDS if i % 2 else blue, 30 + i, base=0.6), (q * 7.9, 23.4, -4.6 + i * 1.84), (0.6, 1.9, 0.9)) for i in range(6)]; r.c(b, L(2), (q * 7.65, 25.4, 8.2), (0.45, 9.6, 1.4)); r.c(b, L(2), (q * 7.65, 25.4, -8.6), (0.45, 9.6, 1.4)); r.tilt(b, solid(R('3a3024 6c5c44 a08c68 ccb890'), 9, base=0.55), (q * 7.6, 31.0, 7.4), (0, 0, q * -4), (-0.4, -6.2, -1.9), (1.8 if q > 0 else 1.8, 6.4, 3.8)); r.c(b, G, (q * 8.4, 28.6, 7.4), (0.6, 1.0, 1.0))
    r.c(b, L(3), (0, 20.0, -8.6), (14.8, 0.6, 1.4)); r.c(b, L(3), (0, 20.0, 8.2), (14.8, 0.6, 1.4)); r.c(b, L(4), (0, 31.6, 8.2), (15.0, 0.6, 1.4)); r.c(b, L(4), (0, 31.6, -8.6), (15.0, 0.6, 1.4))
    r.c(h, L(5), (0, 40.7, -27.2), (4.5, 4.2, 0.9)); r.c(h, L(6), (0, 43.4, -24.8), (6.0, 0.8, 0.8)); r.c(h, L(7), (0, 44.9, -21.0), (5.0, 0.5, 0.9)); r.c(h, solid(CLOTHR, 50, base=0.65), (0, 45.6, -22.6), (1.7, 1.6, 1.7))
    for q in (1, -1): r.c(h, L(8), (q * 3.05, 42.0, -20.4), (0.45, 5.4, 0.8)); r.c(h, L(9), (q * 2.7, 39.6, -24.0), (0.45, 0.8, 6.4)); r.c(h, G, (q * 2.4, 39.4, -27.4), (0.6, 1.7, 1.7)); r.c(h, solid(blue, 51, base=0.6), (q * 3.2, 38.2, -20.6), (0.8, 2.0, 0.9)); r.limb('reins', L(10), (q * 2.6, 39.2, -27.2), (q * 3.6, 36.8, -20.0), 0.4, 0.6); r.limb('reins', L(10), (q * 3.6, 36.8, -20.0), (q * 2.0, 40.4, -7.4), 0.4, 0.6)


# ---- armour of horses
def horse_armor(r, s):
    """a mask with a spine, a neck of lames, a breastplate with a keel, plates over the hips, a skirt of cloth below"""
    P = lambda n=0: show(s['plate'](3 + n), s.get('base', True)); T = lambda n=0: show(s['trim'](13 + n), s.get('over', True)); C = lambda n=0: show(coat(s['cloth'], seed=23 + n, base=0.55), s.get('base', True)); b, n, h = 'body', 'head_parts', 'head'
    r.c(b, P(), (0, 17.0, -12.7), (8.8, 7.0, 0.9)); r.c(b, P(1), (0, 16.6, -13.3), (2.4, 7.4, 0.7)); r.c(b, T(), (0, 20.7, -12.8), (9.0, 0.8, 1.1)); r.c(b, C(), (0, 12.4, -12.6), (8.4, 2.8, 0.6)); r.c(b, T(1), (0, 11.1, -12.65), (8.6, 0.6, 0.7)); r.c(b, T(2), (0, 17.6, -13.8), (1.5, 1.5, 0.5))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(b, P(2), (q * 5.35, 17.2, -8.6), (0.7, 7.0, 7.4)); r.c(b, P(3), (q * 5.7, 18.8, -8.6), (0.5, 3.2, 5.2)); r.c(b, T(3), (q * 5.4, 20.8, -8.6), (0.8, 0.7, 7.6)); r.c(b, T(3), (q * 5.4, 13.6, -8.6), (0.8, 0.6, 7.6)); r.c(b, C(1), (q * 5.3, 12.2, -8.6), (0.45, 2.6, 7.2)); r.c(b, P(4), (q * 3.7, 21.3, -8.6), (3.2, 0.7, 7.2))
        r.c(b, P(5), (q * 5.4, 17.4, 8.0), (0.7, 7.4, 6.4)); r.c(b, P(6), (q * 5.75, 19.0, 8.0), (0.5, 3.4, 4.4)); r.c(b, T(4), (q * 5.45, 13.6, 8.0), (0.8, 0.6, 6.6)); r.c(b, C(2), (q * 5.35, 12.2, 8.0), (0.45, 2.6, 6.2)); r.c(b, P(7), (q * 3.5, 17.4, 11.0), (4.0, 7.4, 0.7)); r.c(b, C(3), (q * 3.5, 12.4, 11.0), (4.0, 2.8, 0.5)); r.c(b, T(5), (q * 5.8, 17.0, -8.6), (0.35, 1.2, 1.2)); r.c(b, T(5), (q * 5.85, 17.2, 8.0), (0.35, 1.2, 1.2))
        for i in range(4): r.tilt(n, P(8 + i), (q * (2.75 + 0.18 * i), 27.8 - 3.0 * i, -9.6), (3, 0, q * -3), (-0.3, -1.7, -2.9), (0.6, 2.9, 5.6)); r.tilt(n, T(6), (q * (2.8 + 0.18 * i), 26.4 - 3.0 * i, -9.6), (3, 0, q * -3), (-0.35, -0.6, -3.0), (0.7, 0.6, 5.8))
        r.c(h, P(12), (q * 2.45, 29.4, -10.4), (0.6, 3.4, 3.2)); r.c(h, P(13), (q * 1.85, 29.3, -15.9), (0.5, 1.9, 3.6)); r.c(h, T(7), (q * 2.6, 28.0, -10.4), (0.6, 0.7, 3.4)); r.c(h, T(8), (q * 2.7, 30.0, -10.2), (0.5, 1.1, 1.1))
        g = f'{side}_front_leg'; x = q * 3.0; r.c(g, P(14), (x, 6.9, -11.15), (2.6, 2.0, 0.8)); r.c(g, P(15), (x, 4.5, -10.9), (2.1, 3.0, 0.7)); [r.c(g, T(9), (x, y, -10.0), (2.4, 0.5, 2.7)) for y in (5.7, 3.4)]; g = f'{side}_hind_leg'; r.c(g, P(16), (x, 7.4, 10.5), (2.3, 2.4, 0.7)); r.tilt(g, P(17), (x, 6.4, 8.0), (12, 0, 0), (-1.05, -3.2, -0.6), (2.1, 3.2, 0.7)); r.c(g, T(10), (x, 5.6, 8.8), (2.3, 0.5, 2.7))
    r.c(b, P(18), (0, 21.5, 8.0), (9.2, 0.7, 6.4)); r.c(b, P(19), (0, 22.0, 8.0), (3.0, 0.6, 6.6)); r.c(b, T(11), (0, 21.6, 4.8), (9.4, 0.8, 0.6))
    r.c(h, P(20), (0, 30.95, -15.6), (2.6, 0.6, 5.0)); r.c(h, P(21), (0, 31.55, -12.0), (4.6, 0.7, 3.0)); r.c(h, T(12), (0, 31.4, -15.2), (0.9, 0.6, 5.4)); r.c(h, T(12), (0, 30.9, -18.3), (2.8, 0.7, 0.6)); r.tilt(h, T(13), (0, 31.8, -12.0), (-14, 0, 0), (-0.6, 0, -0.6), (1.2, 1.4, 1.2)); r.tilt(h, T(14), (0, 33.1, -11.7), (-14, 0, 0), (-0.35, 0, -0.35), (0.7, 1.6, 0.7))


mt = lambda c, b=0.55: (lambda seed: metal(c, seed, b)); lt = lambda c, b=0.55, st=None: (lambda seed: hide_(c, seed, b, st)); GREYL = R('6a6a6a a4a4a4 d0d0d0 f0f0f0 ffffff')
DIA = R('0c4a52 1a8c94 3cd0d0 84f0e8 ccfff8 ffffff'); GOL = R('5a3604 a06c10 e4ac28 fcdc5c fff4a8 ffffff'); COP = R('3a1808 7a3818 b86434 e4925c fcc49c ffe8d4'); NETH = R('0c0a0e 1e1a22 342e38 4e4652 706674 a094a0')
ARMS = {'horse_armor_iron': dict(plate=mt(IRONS), trim=mt(R('1c2026 3a424c 626c78 8c96a2'), 0.45), cloth=CLOTHR), 'horse_armor_gold': dict(plate=mt(GOL), trim=mt(R('3a0c10 7a1820 b8303c e06c70'), 0.6), cloth=R('16104a 2a208c 4838c8 7c70ec b8b0fc')), 'horse_armor_diamond': dict(plate=mt(DIA), trim=mt(GOL, 0.6), cloth=R('0c1c5a 1c38a0 3860e0 7098fc b8d0ff')), 'horse_armor_copper': dict(plate=mt(COP), trim=mt(R('0c3a34 1c6c60 3ca48c 78d0b4'), 0.55), cloth=R('0c2c20 1a5038 2e7c54 58ac7c 9cd8b0')),
        'horse_armor_netherite': dict(plate=mt(NETH), trim=mt(GOL, 0.5), cloth=R('200a06 4a180a 80300e b8541a ec8c3c')), 'horse_armor_leather': dict(plate=lt(GREYL, 0.6), trim=lt(GREYL), cloth=GREYL, over=False, partial=True), 'horse_armor_leather_overlay': dict(plate=lt(GREYL), trim=lt(DARKL, 0.6, 'c49a60'), cloth=GREYL, base=False, partial=True)}


# ---- armour of wolves
def wolf_armor(r, s):
    """scutes of an armadillo sewn on a harness; the harness takes the dye"""
    base, over, crack = s.get('base'), s.get('over'), s.get('crack'); SC = R('3a2018 6a3c2e 9c6250 c88c74 ecbca4 ffe4d4')
    def P(n=0):
        m0 = coat(SC, (tiles, SC, -0.07), seed=3 + n, jag=0, base=0.62)
        if crack: w = crack; return coat(SC, (lambda f: w - np.minimum(np.abs(noise(f.W, 2.0, 5) - 0.5), np.abs(noise(f.W, 1.3, 9) - 0.5) + 0.02) * 6, R('0c0806 180e0a 241610'), 0), seed=3, jag=0)
        return show(m0, base)
    H = lambda n=0: show(hide_(GREYL if over else DARKL, 23 + n, 0.6), over) if not crack else show(flat('000000'), False); u, b, h = 'upper_body_', 'body_', 'real_head'
    # plates over the back and the sides, laid like tiles on the blocks of the body
    for i, z in enumerate((-3.35, -0.85)): r.c(u, P(i), (0, 14.35, z), (6.0, 0.7, 2.7)); [r.c(u, P(i + 3), (q * 4.05, 11.6 - 0.3 * i, z), (0.6, 4.6, 2.6)) for q in (1, -1)]
    for i, z in enumerate((2.0, 4.7, 7.2)): r.c(b, P(i + 7), (0, 13.45, z), (5.2, 0.6, 2.6)); [r.c(b, P(i + 9), (q * 3.15, 11.6, z), (0.6, 3.4, 2.5)) for q in (1, -1)]
    r.c(h, P(12), (0, 13.95, -6.8), (5.0, 0.6, 3.8)); r.c(h, P(13), (0, 12.9, -9.2), (3.6, 1.5, 0.5)); [r.c(h, P(14), (q * 3.25, 12.4, -6.9), (0.6, 2.4, 3.0)) for q in (1, -1)]; r.c(u, P(15), (0, 8.6, -6.95), (4.2, 3.0, 0.6))
    r.c(u, H(), (0, 6.1, -2.4), (5.4, 0.5, 1.6)); [r.c(u, H(1), (q * 4.0, 8.0, -2.4), (0.45, 4.0, 1.5)) for q in (1, -1)]; r.c(b, H(2), (0, 7.2, 3.6), (6.0, 0.5, 1.5)); [r.c(b, H(3), (q * 3.05, 8.8, 3.6), (0.45, 3.4, 1.5)) for q in (1, -1)]; r.c(u, H(4), (0, 10.4, -6.6), (4.6, 0.8, 0.8)); r.c(u, H(5), (0, 14.7, -2.1), (1.4, 0.4, 5.4)); r.c(h, H(6), (0, 14.25, -6.8), (1.3, 0.4, 3.9))


WOLFA = {'wolf_armor_scute': dict(base=True), 'wolf_armor_scute_overlay': dict(over=True, partial=True), 'wolf_armor_crackiness_low': dict(crack=0.06, only=True), 'wolf_armor_crackiness_medium': dict(crack=0.11, only=True), 'wolf_armor_crackiness_high': dict(crack=0.17, only=True)}


def nautilus_armor(r, s):
    P = lambda n=0: s['plate'](3 + n); T = lambda n=0: s['trim'](13 + n); b = 'shell'
    for i, (c, size) in enumerate((((0, 9.0, 0), (13.0, 15.0, 13.0)), ((0, 9.0, 0), (11.6, 18.4, 9.0)), ((0, 8.8, 0), (12.0, 10.2, 16.4)), ((0, 9.2, 0), (14.4, 10.0, 9.6)), ((0, 5.0, 6.0), (13.6, 10.0, 7.0)))): r.c(b, P(i), c, size)
    for q in (1, -1): r.c(b, T(), (q * 7.3, 9.2, 0), (0.6, 5.2, 5.2)); r.c(b, P(7), (q * 7.6, 9.2, 0), (0.6, 2.6, 2.6)); [r.c(b, T(1), (q * 7.25, 9.2 + a, z), (0.5, 1.2, 1.2)) for a, z in ((3.8, -3.6), (3.8, 3.6), (-3.6, -3.6), (-3.6, 3.6))]
    for i, (y, z, a) in enumerate(((18.2, -2.0, 0), (17.0, -5.4, 34), (13.6, -7.8, 62), (9.0, -8.6, 90), (17.2, 2.8, -24))): n = r.tilt(b, T(2), (0, y, z), (a, 0, 0), (-0.8, -0.2, -1.4), (1.6, 1.4, 2.8)); r.c(n, T(3), (0, y + 1.6, z), (0.8, 1.2, 1.4))
    r.c(b, T(4), (0, 5.0, 9.2), (14.0, 10.4, 0.8))


ALL = [F('horse_saddle', 'horse#saddle', horse_saddle, {'horse_saddle': {}}), F('pig_saddle', 'pig#saddle', pig_saddle, {'pig_saddle': {}}), F('nautilus_saddle', 'nautilus#saddle', nautilus_saddle, {'nautilus_saddle': {}}), F('camel_saddle', 'camel#saddle', camel_saddle, {'camel_saddle': {}}), F('horse_armor', 'horse_armor#main', horse_armor, ARMS), F('wolf_armor', 'wolf_armor#main', wolf_armor, WOLFA), F('nautilus_armor', 'nautilus_armor#main', nautilus_armor, {k.replace('horse', 'nautilus'): v for k, v in ARMS.items() if 'leather' not in k})]
if __name__ == '__main__': [write(a()) for a in ALL]
