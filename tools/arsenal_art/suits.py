"""What is worn. Two lines of clothes, each with its own way up: the light one and that of the archers, which are in metals.py, and that of the mages (sorcerer, archmage; the
apprentice and the elemental robes are of the grimoires). python3 suits.py <folder for the pictures> [names]"""
from kit import *
SUITS = {}
LINEN = ramp('4a4438 6e6654 968c74 b8ae94 d6ceb6 f0ead6'); COAT = ramp('1a120a 33230f 523a1c 74552c 9a7844 c4a26c'); MOSS = ramp('141a0e 26301a 3c4a28 566838 768a50 9cb074'); IRONS = ramp('1a1e24 343a44 565e6a 808a96 b0b8c0 e0e6ea')
SOOT = ramp('08080c 12121a 1e1e2a 2e2e3e 46465a 6a6a80'); DUSK_ = ramp('0c0c14 1a1a28 2a2a3e 40405a 60607e 8c8cab'); VIOLET = ramp('1a1230 2e204e 4a3476 6a50a0 9078c4 c0aee8'); NIGHTB = ramp('0e1026 1a1e42 2a3064 424a8c 6670b4 98a4dc'); AMETHYST = ramp('4a1a7c 7c38bc b070ec dcb4ff fff0ff')
SILVERS = ramp('2a3040 4c566a 78849a a8b4c6 d6e0ea ffffff'); BUCKLE = ramp('3d2410 7a5020 b88434 e4b858 fbe6a0')


def suit(f): SUITS[f.__name__] = f; return f


def cowl(r, mat, inner, trim=None, beak=1.0, tail=1.0, mantle=None, hem=0.0):
    """a hood with a point over the forehead, open round the face, that falls to a tip behind; and the cloth of it round the neck"""
    h = part(r, 'h', 'head'); r.box(h, mat, (-4, 25, -0.6), (8, 7, 4.8), 0.5); r.tilt(h, mat, (0, 32.3, 0.6), (5, 0, 0), (-4.4, -0.9, -4.6), (8.8, 1.5, 8.6))
    for sd in (-1, 1):
        x = 0 if sd > 0 else -5; k = r.tilt(h, mat, (0, 33.0, -4.2), (20, 0, sd * 11), (x, -0.9, -1.7 * beak), (4.9, 1.1, 2.8 + beak)); r.tilt(k, trim or mat, (0, 33.0, -4.2), (0, 0, 0), (x, -1.0, -1.7 * beak - 0.3), (4.9, 0.8, 0.45))
        c = r.tilt(h, mat, (sd * 4.75, 31.8, -1.2), (-5, 0, sd * 3), (-0.55, -8, -3.5), (1.1, 8.2, 4.2)); r.tilt(c, trim or mat, (sd * 4.75, 31.8, -1.2), (0, 0, 0), (-0.6, -7.8, -3.9), (1.1, 7.8, 0.5)); r.tilt(c, inner, (sd * 4.1, 31.8, -1.2), (0, 0, 0), (-0.2, -7.6, -3.2), (0.4, 7.4, 3.4))
        # crossed under the chin
        r.tilt(h, mat, (0, 21.6, -3.3), (8, 0, sd * -22), (-0.3 if sd > 0 else -4.9, 0, -0.5), (5.2, 1.7, 1))
    r.box(h, mat, (-4.6, 23.2, -1.6), (9.2, 2.2, 5.8), 0.3)
    # it falls behind in one long fold that ends in a point
    k = r.tilt(h, mat, (0, 32.2, 3.4), (16, 0, 0), (-3.4, -7.4, -0.6), (6.8, 7.4, 1.9)); k = r.tilt(k, mat, (0, 25.2, 4.6), (-20, 0, 0), (-2.5, -3.6 * tail, -0.4), (5, 3.8 * tail, 1.4)); r.tilt(k, mat, (0, 25.2 - 3.4 * tail, 4.7), (-10, 0, 0), (-1.2, -2.2, -0.2), (2.4, 2.4, 0.9))
    if mantle:
        c = part(r, 'c', 'body'); r.box(c, mantle, (-4.6, 20.4 - hem, -2.5), (9.2, 3.8 + hem, 5), 0.42)
        for n, sd in SD: a = part(r, 'c', f'{n}_arm'); r.tilt(a, mantle, (sd * 5.7, 24.9, 0), (0, 0, sd * 17), (-2.6, -3.5 - hem, -2.7), (5.1, 3.6 + hem, 5.4))
    return h


def strap(r, mat, bone='c_body'):
    """over one shoulder and across the chest, before and behind"""
    for z in (-2.95, 2.45): r.tilt(bone, mat, (0, 18.4, z), (0, 0, 36), (-0.65, -7, 0), (1.3, 14, 0.5))


def boots(r, mat, fold, sole, high=6.0):
    """the soft ones of a mage"""
    for n, sd in SD:
        b = part(r, 'b', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(b, mat, (lx, 0, -2), (4, high, 4), 0.34, form='leg'); r.box(b, fold, (lx, high - 1.2, -2), (4, 1.6, 4), 0.56); r.box(b, sole, (lx, 0, -2.4), (4, 0.8, 4.6), 0.4); r.box(b, mat, (lx + 0.3, 0.6, -3.5), (3.4, 1.8, 1.7), 0.18)


def trousers(r, mat):
    c = part(r, 'l', 'body'); r.box(c, mat, (-4, 11.6, -2), (8, 2, 4), 0.26)
    for n, sd in SD: l = part(r, 'l', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, mat, (lx, 0.4, -2), (4, 11.6, 4), 0.2)


def belt(r, mat, metal_, buckle=True, y=12.4, piece='c', pouches=0, pouch=None):
    c = part(r, piece, 'body'); r.box(c, mat, (-4, y, -2), (8, 1.7, 4), 0.56)
    if buckle: r.box(c, metal_, (-1.1, y - 0.2, -2.95), (2.2, 2.1, 0.5)); r.box(c, mat, (-0.5, y + 0.3, -3.05), (1, 1.1, 0.4))
    for i in range(pouches): x = (2.2, -4.4)[i]; r.box(c, pouch, (x, y - 1.7, -3.5), (2.2, 2.4, 1.2)); r.box(c, pouch, (x - 0.1, y - 0.1, -3.7), (2.4, 0.9, 1.4)); r.box(c, metal_, (x + 0.8, y - 0.5, -3.9), (0.6, 0.6, 0.3))


def flaps(r, front, side=None, back=None, long=7, w=3.2, start=12.4):
    """what hangs from the belt goes with the legs"""
    for n, sd in SD:
        l = part(r, 'c', f'{n}_leg'); cx = sd * 1.95
        if front is not None: r.tilt(l, front, (cx, start, -2.5), (3, 0, sd * 2), (-w / 2, -long, -0.35), (w, long, 0.5))
        if side is not None: r.tilt(l, side, (sd * 4.15, start, 0), (0, 0, sd * 5), (-0.25, -long + 1, -1.9), (0.5, long - 1, 3.8))
        if back is not None: r.tilt(l, back, (cx, start, 2.4), (-3, 0, 0), (-2.05, -long - 1.5, -0.15), (4.1, long + 1.5, 0.5))


def arms(r, sleeve, bracer=None, trim=None, glove=None, strapped=None, puff=0.24):
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4; r.box(a, sleeve, (x0, 15.6, -2), (4, 8.4, 4), puff)
        if bracer: r.box(a, bracer, (x0, 13, -2), (4, 4.6, 4), 0.33); r.box(a, trim or bracer, (x0, 17.2, -2), (4, 0.6, 4), 0.42); r.box(a, trim or bracer, (x0, 13, -2), (4, 0.5, 4), 0.4)
        if strapped: r.box(a, strapped, (x0, 14.5, -2), (4, 0.5, 4), 0.4); r.box(a, strapped, (x0, 15.8, -2), (4, 0.5, 4), 0.4)
        if glove: r.box(a, glove, (x0, 12, -2), (4, 1.6, 4), 0.3)


def breeches(r, mat, knee=None, thigh=None, trim=None):
    c = part(r, 'l', 'body'); r.box(c, mat, (-4, 11.6, -2), (8, 2, 4), 0.26)
    for n, sd in SD:
        l = part(r, 'l', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, mat, (lx, 0.4, -2), (4, 11.6, 4), 0.2)
        if knee: r.tilt(l, knee, (lx + 2, 8.6, -2.5), (4, 0, 0), (-1.5, -2.6, -0.35), (3, 2.8, 0.7)); r.box(l, trim or knee, (lx, 7.4, -2), (4, 0.5, 4), 0.3)
        if thigh and sd > 0: r.box(l, thigh, (lx, 9, -2), (4, 0.8, 4), 0.36); r.box(l, thigh, (lx + 3.7, 7.2, -1.2), (0.9, 3, 2.2), 0.1)


def tall_boots(r, mat, cuff, sole, strap_=None, buckle=None, shin=None, high=6.4):
    for n, sd in SD:
        b = part(r, 'b', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(b, mat, (lx, 0.4, -2), (4, high, 4), 0.34, form='leg'); r.box(b, mat, (lx + 0.2, 0.5, -3.6), (3.6, 1.9, 2), 0.16); r.box(b, sole, (lx, 0, -3.5), (4, 0.7, 5.6), 0.26)
        r.tilt(b, cuff, (lx + 2, high + 0.9, 0), (3, 0, 0), (-2, -1.4, -2), (4, 1.5, 4), 0.46)
        if strap_:
            for y in (2.6, 4.2): r.box(b, strap_, (lx, y, -2), (4, 0.5, 4), 0.42); r.box(b, buckle or strap_, (sd * 1.95 + sd * 1.5 - 0.4, y - 0.1, -2.75), (0.9, 0.9, 0.4))
        if shin: r.box(b, shin, (lx + 0.6, 1.8, -2.7), (2.8, 4.6, 0.7), 0.06)


BRASS = ramp('4a2c0c 84561c c08a30 e8bc58 fce8a4')
hemmed_ = lambda mat, trim, rows=1, top=False: edged(mat, trim, rows=rows * 2, top=top)


def gown(r, mat, sleeve, trim, belt, long=10.6, wide=0.5):
    """a robe whose skirt goes with the legs and whose sleeves open at the hand"""
    c = part(r, 'c', 'body'); r.box(c, mat, (-4, 12, -2), (8, 12, 4), 0.44); r.box(c, belt, (-4, 13, -2), (8, 1.4, 4), 0.62)
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4; r.box(a, sleeve, (x0, 16, -2), (4, 8, 4), 0.36); r.box(a, hemmed_(sleeve, trim), (x0, 12.6, -2), (4, 4.2, 4), 0.95); l = part(r, 'c', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, hemmed_(mat, trim), (lx, 12.2 - long, -2), (4, long, 4), wide + 0.14)
    return c


@suit
def suit_sorcerer():
    """night blue and silver: more than an apprentice, and of no element yet"""
    r = body('suit_sorcerer'); m = drape(NIGHTB, 0.5, wide=2.8); v = drape(VIOLET, 0.48, wide=2.4); s = wrought(SILVERS, 0.6); gem = light(AMETHYST, 0.6); h = cowl(r, m, v, trim=s, beak=1.0, tail=1.3)
    r.tilt(h, gem, (0, 32.4, -5.9), (0, 0, 45), (-0.8, -0.8, -0.4), (1.6, 1.6, 0.8)); c = gown(r, m, m, SILVERS, hide(VIOLET, 0.4)); r.box(c, v, (-1.4, 14.4, -2.7), (2.8, 9, 0.6), 0.06); r.box(c, s, (-1, 12.9, -3), (2, 1.7, 0.6))
    # a short mantle with a border, held by a stone
    r.box(c, drape(VIOLET, 0.5, wide=2.4, trim=SILVERS, band='points'), (-4.4, 19.6, -2.4), (8.8, 4.6, 4.9), 0.5); r.box(c, gem, (-0.8, 21.8, -3.6), (1.6, 1.6, 0.6))
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); r.tilt(a, drape(VIOLET, 0.5, wide=2.4, trim=SILVERS, band='points'), (sd * 5.8, 24.9, 0), (0, 0, sd * 14), (-2.6, -4.6, -2.8), (5.2, 4.8, 5.6)); l = part(r, 'c', f'{n}_leg'); r.box(l, hemmed_(v, SILVERS), (sd * 1.1 - 0.9, 3.2, -2.95), (1.8, 9, 0.5))
    k = r.box(c, hide(ramp('1a1018 30202c 4c3444 6e5060 947888 c0a8b4'), 0.5), (3, 10.6, -1.6), (2.4, 3.4, 3)); r.box(c, plain('e8dcc0'), (3.2, 13.6, -1.4), (2, 0.9, 2.6))
    r.tilt(c, drape(NIGHTB, 0.5, wide=2.8, trim=SILVERS, band='diamonds'), (0, 23.4, 3.1), (7, 0, 0), (-4.4, -16.5, 0), (8.8, 16.5, 0.4), name='c_cape'); trousers(r, drape(NIGHTB, 0.32, folds=0.08)); boots(r, tooled(NIGHTB, 0.4), s, tooled(NIGHTB, 0.2), high=5); return r


def archmage(e):
    q = HUES[e]; r = body(f'suit_archmage_{e}'); m = drape(q['cloth'], 0.52, wide=2.8); u = drape(q['lining'], 0.5, wide=2.4); st = wrought(q['steel'], 0.6); hem_ = drape(q['lining'], 0.52, wide=2.4, trim=q['steel'], band='points'); shine = light(q['glow'], 0.62)
    # the hat of the grimoires, taller, with a crown of dragonsteel round it
    h = part(r, 'h', 'head'); b = r.tilt(h, m, (0, 30.6, 0), (-5, 0, 0), (-7, 0, -7), (14, 0.9, 14)); r.tilt(b, st, (0, 30.6, 0), (0, 0, 0), (-7.2, 0.15, -7.2), (14.4, 0.6, 14.4)); r.tilt(b, st, (0, 31.4, 0), (0, 0, 0), (-4.7, 0, -4.7), (9.4, 1.6, 9.4))
    for x, z, k in ((0, -4.9, 3), (-3.2, -4.7, 2.1), (3.2, -4.7, 2.1), (-4.9, -1.6, 1.8), (4.9, -1.6, 1.8), (-4.9, 2, 1.6), (4.9, 2, 1.6)): r.tilt(b, st, (x, 32.6, z), (0, 90 if abs(x) > 4 else 0, 0), (-0.7, 0, -0.35), (1.4, k, 0.7))
    r.tilt(b, shine, (0, 31.6, -5.1), (0, 0, 45), (-0.9, -0.2, -0.4), (1.8, 1.8, 0.8)); p = b; at = (0, 32.8, 0)
    for w, l, t in ((8.2, 3.4, (-3, 0, 0)), (6, 3.2, (-9, 0, 4)), (4.2, 3, (-18, 0, 8)), (2.6, 2.8, (-34, 0, 12)), (1.4, 2.4, (-46, 0, 14))): n = r.tilt(p, m, at, t, (-w / 2, -0.5, -w / 2), (w, l + 0.5, w)); p = n; at = (at[0], at[1] + l, at[2])
    r.tilt(p, shine, at, (0, 0, 0), (-0.8, -0.3, -0.8), (1.6, 1.6, 1.6)); c = gown(r, m, m, q['steel'], st, long=11.2, wide=0.56)
    r.box(c, runes(q['glow'], u), (-1.6, 14.4, -2.7), (3, 6, 0.6), 0.06)
    # a mantle with points, a high collar and shoulders of dragonsteel
    r.box(c, hem_, (-4.4, 19.2, -2.4), (8.8, 5, 4.9), 0.52); g = r.box(c, st, (-1.7, 20.6, -3.7), (3.4, 3.4, 0.7)); r.box(c, shine, (-0.9, 21.4, -3.95), (1.8, 1.8, 0.6))
    for sd in (-1, 1): r.tilt(c, hemmed_(m, q['steel'], top=True), (sd * 2.6, 23.6, 1.2), (-14, sd * -34, 0), (-2.6, 0, 0.6), (5.2, 3.8, 0.6))
    r.tilt(c, hemmed_(m, q['steel'], top=True), (0, 23.6, 2.6), (-16, 0, 0), (-3, 0, 0), (6, 4, 0.6))
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); r.tilt(a, hem_, (sd * 5.8, 24.9, 0), (0, 0, sd * 14), (-2.7, -5, -2.9), (5.4, 5.2, 5.8)); r.tilt(a, st, (sd * 6, 25.2, 0), (0, 0, sd * 17), (-2.9, -1.6, -2.6), (5.8, 1.8, 5.2)); r.tilt(a, st, (sd * 8.1, 25, 0), (0, 0, sd * -22), (-0.8, -1.2, -1.6), (1.4, 2.6, 3.2))
        l = part(r, 'c', f'{n}_leg'); r.box(l, hemmed_(runes(q['glow'], u, seed=8 + sd), q['steel']), (sd * 1.5 - 1.2, 1.8, -3), (2.6, 10.4, 0.5))
    k = r.tilt(c, drape(q['cloth'], 0.52, wide=2.8, trim=q['steel'], band='diamonds'), (0, 23.6, 3.2), (6, 0, 0), (-5, -20, 0), (10, 20, 0.6), name='c_cape'); b = r.boxes[-1]; r.decal(b, 's', (b['size'][0] - 9) // 2, 4, SIGNS[e], {'#': '%02x%02x%02x*' % tuple(int(v) for v in q['glow'][2])})
    trousers(r, drape(q['cloth' if e == 'arcane' else 'lining'], 0.34, folds=0.08)); boots(r, tooled(q['skin'], 0.44, stitch=q['steel']), st, tooled(q['skin'], 0.22), high=5.4)
    for n, sd in SD: b = part(r, 'b', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.tilt(b, st, (lx + 2, 0.8, -3.6), (-24, 0, 0), (-1, -0.5, -1.6), (2, 1.2, 1.8))
    return r


for _e in ELEMENTS:
    for _f, _n in ((archmage, 'archmage'),): SUITS[f'suit_{_n}_{_e}'] = (lambda f, e: lambda: f(e))(_f, _e)


if __name__ != '__main__': sys.modules['suits'] = sys.modules[__name__]
import metals
for _k in metals.MATS: SUITS[f'suit_light_{_k}'] = (lambda k: lambda: metals.light_armour(k))(_k); SUITS[f'suit_archer_{_k}'] = (lambda k: lambda: metals.archer(k))(_k)
for _e in ELEMENTS: SUITS[f'suit_hide_{_e}'] = (lambda e: lambda: metals.light_armour('scales', e))(_e); SUITS[f'suit_mail_{_e}'] = (lambda e: lambda: metals.light_armour('steel', e))(_e); SUITS[f'suit_archer_hide_{_e}'] = (lambda e: lambda: metals.archer_hide(e))(_e); SUITS[f'suit_archer_mail_{_e}'] = (lambda e: lambda: metals.archer_mail(e))(_e)


if __name__ == '__main__':
    out = Path(sys.argv[1]); only = sys.argv[2:]
    for n, f in SUITS.items():
        if only and not any(n == o or n.startswith(o + '_') and o.endswith('*') for o in only) and n not in only: continue
        r = f(); r.settle(); try_on(r); r.sheet(out / f'{n}.png', views=((28, -6), (205, -6)), size=(300, 480), zoom=(9.6 if 'archmage' in n else 11.6), center=(0, 21.5 if 'archmage' in n else 17, 0)); print(n, r.tex, len(r.boxes))
