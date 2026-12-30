"""The seven materials of the game, each with a surface of its own, and what is made of them: the light armour, of small plates over dried leather, and that of the
archers, of rows of little plates with feathers. What it is made of has to be seen from afar: that is why the plates cover nearly everything, and the leather only
shows where the body bends. The scales and the steel of the dragons use the archers' shape as well. python3 suits.py <folder> light_* archer_*"""
from kit import *
from kit import _hash
import suits
SD = (('right', -1), ('left', 1)); LX = {-1: -3.9, 1: -0.1}
BONE_ = ramp('2a1e16 4e3c2c 806850 b09878 d8c6a4 f4ead0'); TAN = ramp('2c1a0e 543620 80593a ac8256 d2ae7c f0d8aa'); LACE = ramp('5c2420 98403a d06a58 f0a890')
MATS = {
    'leather': dict(m='241309 42230f 6a3a1c 92552b b57341 d59b66 f0c896', trim='3d2410 7a5020 b88434 e4b858 fbe6a0', feather='4a2c1c 7c5436 b08a5c dcc094 fbeed0'),
    'copper': dict(m='3c170c 6a2c18 984a2a c4643c e4835a f8ae8a ffdccb', trim='4a1c0c 80381a b85c30 ea9058 ffcaa4', feather='5a2410 984a24 d0743e f4a874 ffe0c4'),
    'iron': dict(m='2a2c30 4c5056 74787e 9da1a6 c4c7ca e4e6e7 ffffff', trim='1c1e22 34383e 545a62 7c828a aab0b6', feather='5a1614 8c2622 c0443a e4786a fcc0b4'),
    'gold': dict(m='4c2606 884c08 bc7a0e e2a61a f8cc38 fdec78 fffbd8', trim='4a0e10 861c1c c03630 ec7460 ffc8b8', feather='6c6656 a09a86 ccc6b0 ece8d8 ffffff'),
    'diamond': dict(m='08302e 0e5a56 14908a 26beb0 52e2d2 9af8ea e6fffc', trim='0a2a4c 124a7c 1e78b0 58b0dc b8e8ff', feather='1c4a70 3078a4 5cb0d0 a0def0 ecfcff'),
    'netherite': dict(m='0e0b0d 1c181b 2e292d 433d42 5d565c 7e767c aaa2a8', trim='3a200c 70421a a8702c d8a452 f8dc9c', feather='140e10 2c1c1e 4c2c2c 7c4440 b87864'),
    'aetherite': dict(m='120f20 25244a 394374 4e6096 6c82b8 96aad6 d0dcf4', trim='20586c 3c94a8 74ccd8 b4f0f4 f4ffff', feather='5c7490 90a8c4 bcd2e6 e2f0fa ffffff'),
}
MATS = {k: {q: ramp(c) for q, c in v.items()} for k, v in MATS.items()}


def surface(kind, m, trim, base=0.56, seed=6, rivets=True, glow=None, inlay=True):
    """a plate of that very material: hammered copper, brushed iron with rivets, engraved gold, cut diamond, dark netherite with a line of gold, stitched leather"""
    def f_(f):
        side = f.side not in 'ud'; big = side and f.w >= 11 and f.h >= 7; mid = side and f.w >= 4 and f.h >= 4
        shine = 0.15 * np.sin((f.u * 0.8 + f.v * 0.9) * math.pi * 1.2 + 0.5); rim = 0.13 * (f.edge == 0) * ((f.j == 0) | (f.i == 0)) - 0.17 * (f.edge == 0) * ((f.j == f.h - 1) | (f.i == f.w - 1)); t = base + form(f) * 0.6 + rim
        over = np.zeros(f.u.shape, bool); col = None; g = None
        if kind == 'leather':
            t = t + 0.18 * (noise(f.p, 2.6, seed) - 0.5) + 0.1 * (noise(f.p, 0.8, seed + 1) - 0.5) + around(f, 0.14) - 0.12 * (f.edge == 1) * big
            if big: over = (f.edge == 2) & ((f.i + f.j) % 3 != 0); col = TAN[5]
        elif kind == 'copper':
            # dents of the hammer: round, light above and dark below
            q = noise(f.p, 1.15, seed); t = t + shine * 0.7 + 0.42 * (q - 0.5) + 0.05 * (noise(f.p, 0.5, seed + 3) - 0.5)
        elif kind == 'iron': t = t + shine * 1.25 + 0.05 * (_hash(f.j.astype(int), 0 * f.j.astype(int), 0 * f.j.astype(int), seed) - 0.5) + 0.04 * (noise(f.p, 1.8, seed) - 0.5)
        elif kind == 'gold':
            t = t + shine * 1.35 + 0.05 * (noise(f.p, 1.8, seed) - 0.5)
            if big and inlay:
                # a border and, inside, a tendril that winds
                a = f.i - (f.w - 1) / 2; wave = np.abs(np.abs(a) - (1.4 + 1.3 * np.sin(f.j * 1.05))) < 0.6; t = t - 0.2 * (f.edge == 2) - 0.2 * (wave & (f.edge > 3) & (f.w >= 9)) + 0.08 * (f.edge == 1)
        elif kind == 'diamond':
            # facets: triangles, each of one tone, and a spark where they meet
            x, y = ((f.x if f.side in 'nsud' else f.z) * Fine.K, (f.y if side else f.z) * Fine.K); c = 7.0; a = np.floor(x / c + 0.31); b = np.floor(y / c + 0.17); u, v = x / c + 0.31 - a, y / c + 0.17 - b; up = (u + v > 1) if seed % 2 else (u > v)
            tone = _hash(a.astype(int), b.astype(int), up.astype(int), seed); t = base + 0.26 * (tone - 0.5) + 0.07 * (up * 2.0 - 1) + shine * 0.6 + rim * 1.25 + form(f) * 0.4
            if mid: t = t + 0.24 * (np.abs(u - v if not seed % 2 else u + v - 1) < 0.15) * (tone > 0.35)
        else:
            t = t + shine * 0.8 + 0.12 * (noise(f.p, (0.6, 3.2, 0.6), seed) - 0.5) + 0.05 * (noise(f.p, 0.6, seed + 1) - 0.5)
            if big and inlay: over = f.edge == 2; col = 'trim'
        rgb, a, _ = paint(f, t, m, 14, rim=0.0)
        if col is not None and over.any(): rgb = np.where(over[..., None], paint(f, 0.5 + 0.8 * (t - base), trim, 9, ao=False)[0] if isinstance(col, str) else col * (0.8 + 0.5 * t[..., None]), rgb)
        if rivets and big and kind in ('iron', 'copper', 'netherite', 'aetherite', 'steel') and f.w >= 11 and f.h >= 7:
            c = 3 if kind in ('netherite', 'aetherite') else 2; r = np.isin(f.i, (c, f.w - 1 - c)) & np.isin(f.j, (c, f.h - 1 - c)); d = np.isin(f.i, (c, f.w - 1 - c)) & np.isin(f.j, (c + 1, f.h - c)); rgb = np.where(d[..., None], m[1], rgb); rgb = np.where(r[..., None], m[-1], rgb)
        if glow is not None and big and f.side == 'n': on = (f.i == f.w // 2) & (f.edge > 2); c = paint(f, np.full(f.u.shape, 0.62), glow, 6, ao=False)[0]; rgb = np.where(on[..., None], c, rgb); g = (c, np.where(on, 255.0, 0))
        return np.clip(rgb, 0, 255), a, g
    return f_


def lames(kind, m, trim, lace=TAN, base=0.55, seed=14, wide=4, tall=5):
    """rows of little plates laced to one another: each with a light of its own, a round foot, a dark gap and the knot of the lace"""
    def f_(f):
        if f.side in 'ud': return paint(f, np.full(f.u.shape, base - 0.1), m, 12)
        k = Fine.K; a = np.floor((f.x if f.side in 'ns' else f.z) * k).astype(int); b = -np.ceil(f.y * k).astype(int); row = b // tall; a = a + (row % 2) * (wide // 2); i, j = a % wide, b % tall; cell = _hash(a // wide, row, 0 * row, seed)
        t = base + 0.18 * (j == 0) + 0.1 * (j == 1) - 0.06 * (j == tall - 2) + 0.12 * (i == 0) - 0.12 * (i == wide - 1) + 0.2 * (cell - 0.5) * (1.9 if kind == 'diamond' else 0.8) + around(f, 0.16)
        if kind == 'copper': t = t + 0.24 * (noise(f.p, 1.1, seed) - 0.5)
        if kind == 'diamond': t = t + 0.14 * (i + j < wide - 1)
        rgb, al, _ = paint(f, t, m, 14, rim=0.03)
        gap = (j == tall - 1) & ((i == 0) | (i == wide - 1)); rgb = np.where((j == tall - 1)[..., None], rgb * 0.62, rgb); rgb = np.where(gap[..., None], m[0], rgb)
        if kind in ('netherite', 'aetherite'): on = (j == 0) & (row % 2 == 0); rgb = np.where(on[..., None], paint(f, t - 0.1, trim, 9)[0], rgb)
        elif lace is not None: knot = (j == 1) & (i == wide // 2 - (wide % 2 == 0)) & (row % 2 == 0); rgb = np.where(knot[..., None], lace[2], rgb)
        return rgb, al, None
    return f_


# ---------------------------------------------------------------- the light armour

def strap(r, mat, bone='c_body'):
    for z in (-3.35, 2.45): r.tilt(bone, mat, (0, 18.4, z), (0, 0, 36), (-0.65, -7, 0), (1.3, 14, 0.5))


def under(r, soft, loose):
    """dried leather from the neck to the ankles: it is what shows between the plates"""
    c = part(r, 'c', 'body'); r.box(c, soft, (-4, 12, -2), (8, 12, 4), 0.24)
    for n, sd in SD: a = part(r, 'c', f'{n}_arm'); r.box(a, soft, (-8 if sd < 0 else 4, 13, -2), (4, 11, 4), 0.26)
    l = part(r, 'l', 'body'); r.box(l, loose, (-4, 11.6, -2), (8, 2, 4), 0.28)
    for n, sd in SD: l = part(r, 'l', f'{n}_leg'); r.box(l, loose, (LX[sd], 0.4, -2), (4, 11.6, 4), 0.22)


def spike(r, bone, mat, at, turn, w=1.5, long=3.4, tip=0.55):
    """a point in two steps"""
    k = r.tilt(bone, mat, at, turn, (-w / 2, -0.3, -w / 2), (w, long * 0.55 + 0.3, w)); return r.tilt(k, mat, (at[0], at[1] + long * 0.5, at[2]), (0, 0, 0), (-w * tip / 2, 0, -w * tip / 2), (w * tip, long * 0.5, w * tip))


def crest(r, h, kind, pl, tr, gem):
    """what tells one helmet from the others in the dark"""
    if kind == 'leather':
        # a cap with ears that tie under the chin, and the fur of its lining
        fur = tooled(ramp('4a3624 76593c a58560 ceb48c ead8b8 fff6e0'), 0.55, grain=0.5, edge=0)
        r.box(h, fur, (-4, 28.7, -4), (8, 1.5, 8), 0.98)
        for sd in (-1, 1): r.tilt(h, pl, (sd * 4.8, 29.2, -0.6), (0, 0, sd * 9), (-0.4, -5.4, -1.9), (0.8, 5.6, 3.8)); r.tilt(h, fur, (sd * 4.8, 29.2, -0.6), (0, 0, sd * 9), (-0.55, -5.9, -2.1), (1.1, 1.1, 4.2))
        r.box(h, tr, (-0.7, 32.7, -0.7), (1.4, 0.9, 1.4))
    elif kind == 'copper':
        # a round dome with ribs and a knob
        r.box(h, pl, (-2.6, 33, -2.6), (5.2, 1, 5.2), 0.2)
        for x in (-1, 0, 1): r.tilt(h, pl, (x * 3, 32.8, 0), (0, 0, x * -26), (-0.35, -0.2, -4.4), (0.7, 0.9, 8.8))
        r.box(h, tr, (-0.9, 34, -0.9), (1.8, 0.8, 1.8)); r.box(h, tr, (-0.5, 34.7, -0.5), (1, 1.5, 1), 0.05)
    elif kind == 'iron':
        r.box(h, pl, (-0.45, 32.6, -4), (0.9, 1.9, 7.6)); r.box(h, pl, (-0.45, 33.6, -2.6), (0.9, 1.7, 5)); r.box(h, pl, (-0.45, 29.6, 4.2), (0.9, 3.6, 0.9)); r.box(h, pl, (-0.5, 26.9, -5.0), (1, 3.6, 0.7))
    elif kind == 'gold':
        # wings at the temples and a small crown
        for sd in (-1, 1):
            for i, (l, a) in enumerate(((6.2, -26), (5.4, -44), (4.4, -62), (3.2, -80))): r.tilt(h, pl, (sd * 5.0, 30.8 - i * 0.7, -1.8 + i * 0.2), (a, 0, sd * -9), (-0.25, 0, -0.65), (0.5, l, 1.3))
            r.box(h, gem, (sd * 5.0 - 0.45, 29.6, -2.5), (0.9, 1.4, 1.4))
        for x, k in ((-2.8, 1.5), (-1.4, 2.1), (0, 3), (1.4, 2.1), (2.8, 1.5)): r.box(h, pl, (x - 0.55, 31.6, -5.05), (1.1, k, 0.6))
        r.box(h, gem, (-0.6, 31.4, -5.3), (1.2, 1.2, 0.5))
    elif kind == 'diamond':
        for x, z, k, t in ((0, -4.3, 4.2, (-16, 0, 0)), (-2.3, -4.2, 3, (-14, 0, 12)), (2.3, -4.2, 3, (-14, 0, -12)), (-4.3, -2.2, 2.4, (-26, 0, 18)), (4.3, -2.2, 2.4, (-26, 0, -18)), (-4.4, 1.2, 1.8, (-34, 0, 18)), (4.4, 1.2, 1.8, (-34, 0, -18))): spike(r, h, pl, (x, 32, z), t, 1.4, k)
        r.tilt(h, gem, (0, 31, -5.1), (0, 0, 45), (-0.8, -0.8, -0.3), (1.6, 1.6, 0.6))
    elif kind == 'scales':
        # the horns of the dragon, its crest, and small ones at the jaw
        for sd in (-1, 1):
            k = r.tilt(h, tr, (sd * 3.6, 32, -2.8), (-52, 0, sd * -22), (-0.9, -0.5, -0.9), (1.8, 3, 1.8)); k = r.tilt(k, tr, (sd * 3.6, 34.4, -2.8), (-16, 0, sd * 8), (-0.65, 0, -0.65), (1.3, 2.8, 1.3)); r.tilt(k, tr, (sd * 3.6, 37.1, -2.8), (26, 0, sd * 8), (-0.4, -0.1, -0.4), (0.8, 2.2, 0.8))
            for y, z in ((29.6, 0.6), (27.4, 1)): r.tilt(h, tr, (sd * 4.7, y, z), (-70, 0, sd * -34), (-0.4, 0, -0.4), (0.8, 2, 0.8))
        for z, k in ((-3.6, 1.6), (-1.4, 2), (0.9, 1.7), (3.1, 1.2)): r.tilt(h, tr, (0, 32.9, z), (-42, 0, 0), (-0.35, -0.3, -0.55), (0.7, k + 0.4, 1.1))
    else:
        # two horns that go back from the temples, and a brow like an anvil
        for sd in (-1, 1): k = r.tilt(h, pl, (sd * 4.8, 30.8, -2.6), (-70, 0, sd * -24), (-0.9, -0.5, -1), (1.8, 3.6, 2)); k = r.tilt(k, pl, (sd * 4.8, 33.7, -2.6), (30, 0, sd * 8), (-0.65, 0, -0.7), (1.3, 3, 1.4)); r.tilt(k, tr, (sd * 4.8, 36.5, -2.6), (26, 0, sd * 6), (-0.4, -0.1, -0.4), (0.8, 2, 0.8))
        r.tilt(h, pl, (0, 31.6, -4.7), (12, 0, 0), (-2.6, -0.6, -0.7), (5.2, 1.6, 1.1)); r.tilt(h, tr, (0, 31.7, -5.2), (12, 0, 0), (-1.6, -0.25, -0.35), (3.2, 0.5, 0.5))


def light_armour(kind, e=None):
    """for whoever fights close by and does not stand still: close to the body, and free at the waist, the elbows and the knees. kind: a material of the game, or the scales or the steel of the dragon e"""
    if e is None:
        q = MATS[kind]; r = body(f'suit_light_{kind}'); S_ = lambda b, seed=6, riv=True, inlay=True: surface(kind, q['m'], q['trim'], b, seed=seed, rivets=riv, inlay=inlay); pl = S_(0.57); low = S_(0.47, 11); skull = S_(0.55, 7, kind != 'netherite' and kind != 'aetherite', False); hi = S_(0.67, 9); small = S_(0.6, 5, False)
        tan = tooled(TAN, 0.46, stitch=TAN); loose = tooled(TAN, 0.38); dark = tooled(TAN, 0.26); tr = metal(q['trim'], 0.56); gem = light(q['trim'], 0.62) if kind in ('gold', 'diamond') else tr
    else:
        q = HUES[e]; gem = light(q['glow'], 0.62); tan = tooled(q['skin'], 0.48, stitch=bellied(q['hide'])); loose = drape(q['skin'], 0.34, folds=0.1); dark = tooled(q['skin'], 0.26)
        if kind == 'scales': r = body(f'suit_hide_{e}'); h_ = q['hide']; pl = skull = wyrm(h_, 0.55); low = wyrm(h_, 0.46, seed=7); hi = wyrm(bellied(h_), 0.52, seed=9); small = wyrm(h_, 0.6, seed=5); tr = horn(BONE_, 1.2, base=0.6)
        else: r = body(f'suit_mail_{e}'); m = q['steel']; b_ = bellied(m); S_ = lambda b, seed=6, glow=None: surface('steel', m, b_, b, seed=seed, rivets=False, glow=glow); pl = S_(0.57); low = S_(0.47, 11); skull = S_(0.55, 7); hi = S_(0.67, 9); small = S_(0.6, 5); tr = gem; tan = links(m, 0.42); loose = links(m, 0.36)
    under(r, tan, loose); dusky = kind in ('netherite', 'aetherite', 'steel')
    h = part(r, 'h', 'head')
    r.box(h, dark, (-4.1, 23.4, -1.2), (8.2, 3.4, 5.4), 0.3); r.box(h, skull, (-4, 29.6, -4), (8, 2.8, 8), 0.6); r.box(h, skull, (-4, 26, 0.4), (8, 4, 3.8), 0.52); r.box(h, skull, (-3.1, 32.6, -3.1), (6.2, 0.6, 6.2), 0.3)
    if kind != 'leather':
        r.box(h, hi, (-4, 29.4, -4), (8, 0.7, 8), 0.8)
        for sd in (-1, 1): r.tilt(h, pl, (sd * 4.6, 29.6, -2.3), (0, 0, sd * 3), (-0.35, -4.6, -1.8), (0.7, 4.8, 3.4)); r.tilt(h, small, (sd * 4.4, 25.6, -3.5), (0, sd * -24, sd * 18), (-0.3, -1.1, -0.5), (0.6, 1.9, 1.8))
    crest(r, h, kind, small, tr, gem); c = part(r, 'c', 'body')
    # the breast: two plates that meet in a ridge over a thin one; at the belly narrow ones, with leather at both sides
    r.box(c, pl, (-3.9, 17.8, -2), (7.8, 5.2, 4), 0.44, form='chest'); r.box(c, hi, (-3, 22.5, -2.2), (6, 1.4, 4.4), 0.36)
    for sd in (-1, 1): r.tilt(c, pl, (0, 22.8, -2.75), (5, sd * -9, sd * 5), (0.05 if sd > 0 else -3.55, -5.2, -0.3), (3.5, 5, 0.5)); r.box(c, dark, (sd * 3 - 0.5, 22.5, -2.1), (1, 1.9, 4.2), 0.48)
    for i, w in enumerate((5.8, 5, 4.2)): r.box(c, (low, pl, low)[i], (-w / 2, 16.3 - i * 1.3, -2.62 - 0.03 * i), (w, 1.35, 0.6)); r.box(c, (low, pl, low)[i], (-w / 2 - 0.4, 16.3 - i * 1.3, 2.05 + 0.03 * i), (w + 0.8, 1.35, 0.5))
    r.box(c, dark, (-4, 12.2, -2), (8, 1.3, 4), 0.46); r.box(c, tr, (-1, 11.9, -2.9), (2, 1.9, 0.5)); r.box(c, dark, (-0.4, 12.4, -3), (0.8, 0.9, 0.4))
    if kind == 'leather':
        strap(r, dark); r.box(c, tr, (-0.9, 17.6, -3.6), (1.8, 1.8, 0.4))
    elif kind == 'copper':
        r.box(c, tr, (-1.7, 18.8, -3.6), (3.4, 2.2, 0.5)); r.box(c, tr, (-1.1, 18.2, -3.6), (2.2, 3.4, 0.5)); r.box(c, small, (-1, 18.9, -3.85), (2, 2, 0.5))
    elif kind == 'iron': r.tilt(c, hi, (0, 22.6, -3.2), (5, 0, 0), (-0.4, -5, -0.35), (0.8, 5, 0.6))
    elif kind == 'gold':
        for i in range(8): r.tilt(c, hi, (0, 19.9, -3.5), (0, 0, i * 45), (-0.35, 0.9, -0.15), (0.7, 2.3 if i % 2 == 0 else 1.6, 0.3))
        r.box(c, gem, (-0.9, 19, -3.9), (1.8, 1.8, 0.6))
    elif kind == 'scales':
        # claws hold it closed over a stone that keeps something of the breath
        for i in range(3):
            for sd in (-1, 1): r.tilt(c, tr, (sd * 2.6, 21.6 - i * 1.7, -3.35), (0, 0, sd * 66), (-0.35, -0.2, -0.3), (0.7, 1.8, 0.6))
        r.tilt(c, gem, (0, 22.2, -3.7), (0, 0, 45), (-0.8, -0.8, -0.3), (1.6, 1.6, 0.6))
    elif kind == 'diamond':
        for x, a, k in ((0, 0, 3), (-1.1, 24, 2.2), (1.1, -24, 2.2)): spike(r, c, small, (x, 18.4, -3.3), (6, 0, a), 1.2, k)
    else:
        for sd in (-1, 1): r.tilt(c, tr, (sd * 0.3, 18, -3.45), (4, 0, sd * -34), (-0.25, 0, -0.2), (0.5, 4.4, 0.35))
        r.tilt(c, tr, (0, 18.4, -3.6), (0, 0, 45), (-0.6, -0.6, -0.2), (1.2, 1.2, 0.5))
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4; out = sd * 8.1
        for i, (w, k) in enumerate(((5.7, 2.4), (5.2, 2), (4.6, 1.8))[:2 if kind in ('leather', 'copper') else 3]): r.tilt(a, (hi, pl, low)[i], (sd * 6, 25.4 - i * 1.5, 0), (0, 0, sd * (15 - i * 6)), (-w / 2, -k, -2.65 + i * 0.12), (w, k, 5.3 - i * 0.24))
        if kind == 'copper': r.tilt(a, tr, (sd * 7.9, 23.2, 0), (0, 0, sd * 14), (-0.3, -1.7, -1.1), (0.6, 3.4, 2.2)); r.tilt(a, tr, (sd * 7.9, 23.2, 0), (0, 0, sd * 14), (-0.3, -1.1, -1.7), (0.6, 2.2, 3.4)); r.tilt(a, small, (sd * 8.1, 23.2, 0), (0, 0, sd * 14), (-0.3, -0.9, -0.9), (0.6, 1.8, 1.8))
        elif kind == 'gold':
            for i in range(4): r.tilt(a, (hi, pl)[i % 2], (sd * 7.7, 21.8, -1.95 + i * 1.3), (0, 0, sd * 5), (-0.2, -3.2, -0.55), (0.4, 3.4, 1.1))
        elif kind == 'diamond':
            for z, k, t in ((-1.4, 2.2, -14), (0.2, 3.2, 0), (1.7, 2, 16)): spike(r, a, small, (sd * 6.4, 24.8, z), (t, 0, sd * -30), 1.3, k)
        elif dusky or kind == 'scales':
            for z in (-1.3, 1.3): spike(r, a, tr if kind == 'scales' else small, (sd * 7.2, 24, z), (0, 0, sd * -48), 1.4, 2.8)
        r.box(a, pl, (x0, 13, -2), (4, 3.8, 4), 0.36); r.box(a, hi, (x0, 16.4, -2), (4, 0.7, 4), 0.48); r.box(a, dark, (x0, 11.9, -2), (4, 1.1, 4), 0.3); r.tilt(a, small, (out, 16.8, 0), (0, 0, sd * -12), (-0.25, -3.4, -1.3), (0.5, 4.2, 2.6))
        l = part(r, 'c', f'{n}_leg')
        if kind == 'gold':
            for i in range(3): r.tilt(l, (pl, hi, pl)[i], (sd * (0.75 + i * 1.3), 12.4, -2.5), (4, 0, sd * (1 + i * 2)), (-0.6, -5.2, -0.3), (1.2, 5.2, 0.5))
        else: r.tilt(l, pl, (sd * 2.15, 12.5, -2.4), (4, 0, sd * 5), (-1.6, -4.2, -0.35), (3.2, 4.2, 0.55))
        r.tilt(l, pl, (sd * 4.15, 12.5, 0), (0, 0, sd * 8), (-0.25, -4.6, -1.8), (0.5, 4.6, 3.6)); r.tilt(l, hi, (sd * 4.75, 8, 0), (0, 0, sd * 8), (-0.3, -0.4, -1.6), (0.6, 0.9, 3.2))
        g = part(r, 'l', f'{n}_leg'); lx = LX[sd]; r.box(g, pl, (lx + 0.35, 8, -2.45), (3.3, 3.4, 0.6), 0.04); r.tilt(g, hi, (lx + 2, 7.7, -2.6), (8, 0, 0), (-1.5, -1.9, -0.4), (3, 2.3, 0.8)); r.tilt(g, small, (sd * 3.95, 7, 0), (0, 0, 0), (-0.25, -1.2, -1.2), (0.5, 2.2, 2.4)); r.box(g, dark, (lx, 6.8, -2), (4, 0.6, 4), 0.28)
        b = part(r, 'b', f'{n}_leg'); r.box(b, tan, (lx, 0.4, -2), (4, 5.6, 4), 0.32, form='leg'); r.box(b, dark, (lx, 0, -3.4), (4, 0.7, 5.5), 0.26); r.box(b, pl, (lx + 0.35, 1.9, -2.75), (3.3, 4.4, 0.7), 0.08); r.box(b, hi, (lx, 5.5, -2), (4, 0.8, 4), 0.46); r.box(b, dark, (lx, 3.4, -2), (4, 0.6, 4), 0.38)
        r.box(b, tan, (lx + 0.2, 0.6, -3.5), (3.6, 1.7, 1.9), 0.12); r.tilt(b, pl, (lx + 2, 2.3, -2.6), (14, 0, 0), (-1.8, -1.3, -1.5), (3.6, 0.8, 1.9)); r.box(b, hi, (lx + 0.1, 0.6, -4), (3.8, 1.2, 0.9), 0.1)
        if kind == 'gold':
            for i, k in enumerate((2.6, 1.8)): r.tilt(b, hi, (sd * 4.1, 4.2 - i * 1.2, 0.6), (-52 - i * 14, 0, sd * -8), (-0.2, 0, -0.5), (0.4, k, 1))
    return r


# ---------------------------------------------------------------- the archers

def feathered(r, bone, mats, at, turn, n=3, long=6, spread=16, w=1.5):
    """a tuft that opens like a fan"""
    for i in range(n): a = (i - (n - 1) / 2) * spread; k = long * (1 - 0.14 * abs(i - (n - 1) / 2)); r.tilt(bone, mats[i % len(mats)], at, (turn[0], turn[1], turn[2] + a), (-w / 2, -0.4, -0.15 + 0.12 * i), (w, k, 0.3))


def bowman(name, plate, plate_hi, lame, soft, loose, dark, cloth_, plume, tr, gem, horns=None):
    """who fights from afar: a pointed hood with plates over it, one big shoulder on the side of the bow, a coat of rows that opens for the step, feathers and a quiver's strap"""
    r = body(name); under(r, soft, loose); h = part(r, 'h', 'head'); quill = [feathers(c, rows=3, tip=c2, cut=False) for c, c2 in plume]; hood_, inner, cloth_ = cloth_
    # a hood with a point, close to the head; plates go over it from the brow to the nape, and two more keep the cheeks
    suits.cowl(r, hood_, inner, trim=plate_hi, beak=1.25, tail=1.15)
    # the spine: narrow plates that lie on the cloth, one after the other, from the point over the brow to the nape
    for i, (z, w, k) in enumerate(((-4.3, 2.2, 2.9), (-1.5, 2.6, 2.9), (1.3, 2.2, 2.9))): r.tilt(h, plate if i % 2 else plate_hi, (0, 32.3, 0.6), (5, 0, 0), (-w / 2, 0.3, z), (w, 0.62 + 0.08 * (i % 2), k))
    for sd in (-1, 1):
        # a plate from the temple to the jaw, and a smaller one over it
        r.tilt(h, plate, (sd * 5.25, 31, -2.6), (-6, 0, sd * 4), (-0.25, -7, -1.7), (0.5, 7, 3)); r.tilt(h, plate_hi, (sd * 5.55, 31.4, -2.2), (-6, 0, sd * 4), (-0.25, -3, -1.2), (0.5, 3, 2.4))
    r.tilt(h, gem, (0, 33.1, -6.35), (0, 0, 45), (-0.65, -0.65, -0.3), (1.3, 1.3, 0.5))
    # two feathers that lie back along the hood
    r.box(h, tr, (5.4, 30.7, -0.6), (0.7, 1.2, 1.2))
    for i, (k, a) in enumerate(((6.6, -62), (5.2, -80))): r.tilt(h, quill[i % len(quill)], (6.0, 31.3, 0), (a, 0, -7 - i * 3), (-0.15, -0.3, -0.6), (0.3, k, 1.2))
    if horns:
        for sd in (-1, 1): spike(r, h, horns, (sd * 3, 32.6, -3), (-62, 0, sd * -20), 1.2, 3.4)
    c = part(r, 'c', 'body')
    # the coat: little plates from the breast to half way down the thighs, a yoke in one piece, and a scarf
    r.box(c, lame, (-4, 13.2, -2), (8, 9.6, 4), 0.44); r.box(c, plate, (-3.7, 20.4, -2), (7.4, 2.9, 4), 0.56); r.box(c, cloth_, (-3.6, 22.6, -2.5), (7.2, 1.7, 5), 0.42); r.tilt(c, cloth_, (-1.6, 22.8, -3.1), (4, 0, -7), (-1.3, -4.4, -0.2), (2.4, 4.4, 0.4))
    r.box(c, dark, (-4, 12.3, -2), (8, 1.3, 4), 0.6); r.box(c, tr, (-1, 12, -3.0), (2, 1.9, 0.5)); r.box(c, dark, (-0.4, 12.5, -3.1), (0.8, 0.9, 0.4))
    for z in (-3.05, 2.55): r.tilt(c, dark, (0, 18, z), (0, 0, 34 if z < 0 else 34), (-0.75, -6.9, 0), (1.5, 13.4, 0.5))
    r.tilt(c, tr, (1.6, 20.4, -3.2), (0, 0, 34), (-0.9, -0.6, -0.3), (1.8, 1.2, 0.5)); r.box(c, gem, (-3.2, 21.2, -2.95), (1.5, 1.5, 0.4))
    # a purse for the points, and feathers waiting to be used
    r.box(c, soft, (-5.2, 9.8, -1.2), (1.6, 3, 2.6), 0.1); r.box(c, dark, (-5.3, 11.8, -1.3), (1.7, 1.1, 2.8), 0.12)
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4
        if sd > 0:
            # the arm that holds the bow
            for i, (w, k) in enumerate(((6, 2.7), (5.6, 2.5), (5.1, 2.2), (4.6, 2))): r.tilt(a, (plate_hi, plate, plate, plate_hi)[i], (6, 25.6 - i * 1.7, 0), (0, 0, 17 - i * 6), (-w / 2, -k, -2.95 + i * 0.12), (w, k, 5.9 - i * 0.24))
            r.box(a, plate, (x0, 12.8, -2), (4, 5, 4), 0.4); r.box(a, plate_hi, (x0, 17.2, -2), (4, 0.7, 4), 0.54); r.box(a, dark, (x0, 14.8, -2), (4, 0.6, 4), 0.48); r.tilt(a, plate_hi, (6, 17.2, -2.5), (0, 0, 0), (-1.1, -4.6, -0.3), (2.2, 4.8, 0.6))
        else:
            # the arm that draws: free, with feathers at the shoulder and a glove of three fingers
            r.tilt(a, soft, (-6, 25.2, 0), (0, 0, -8), (-2.6, -2, -2.6), (5.2, 2.2, 5.2)); r.tilt(a, dark, (-6, 25.3, 0), (0, 0, -8), (-2.7, -0.5, -1.1), (5.4, 0.7, 2.2))
            for i in range(5): r.tilt(a, quill[i % len(quill)], (-8.4, 24.6 - 0.25 * abs(i - 2), -2 + i), ((i - 2) * 9, 0, -10 - 2 * (i % 2)), (-0.15, -6 + 0.8 * abs(i - 2), -0.75), (0.3, 6.2 - 0.8 * abs(i - 2), 1.5))
            r.box(a, dark, (x0, 12, -2), (4, 2.6, 4), 0.34); r.box(a, soft, (x0, 14.6, -2), (4, 2.2, 4), 0.32); r.box(a, tr, (x0, 14.2, -2), (4, 0.5, 4), 0.42)
        l = part(r, 'c', f'{n}_leg'); r.tilt(l, lame, (sd * 2.1, 12.8, -2.5), (4, 0, sd * 5), (-1.9, -6.2, -0.3), (3.8, 6.2, 0.6)); r.tilt(l, lame, (sd * 4.25, 12.8, 0), (0, 0, sd * 8), (-0.3, -6.4, -2.1), (0.6, 6.4, 4.2)); r.tilt(l, lame, (sd * 2, 12.8, 2.5), (-5, 0, 0), (-2.1, -7, -0.3), (4.2, 7, 0.6))
        g = part(r, 'l', f'{n}_leg'); lx = LX[sd]; r.box(g, lame, (lx, 7.6, -2), (4, 4, 4), 0.3); r.tilt(g, plate_hi, (lx + 2, 7.6, -2.5), (8, 0, 0), (-1.5, -2, -0.4), (3, 2.4, 0.8)); r.box(g, dark, (lx, 6.8, -2), (4, 0.6, 4), 0.34)
        b = part(r, 'b', f'{n}_leg'); r.box(b, soft, (lx, 0.4, -2), (4, 6.6, 4), 0.32, form='leg'); r.box(b, dark, (lx, 0, -3.4), (4, 0.7, 5.5), 0.26); r.box(b, soft, (lx + 0.2, 0.6, -3.5), (3.6, 1.7, 1.9), 0.12); r.tilt(b, cloth_, (lx + 2, 7.4, 0), (3, 0, 0), (-2, -1.4, -2), (4, 1.5, 4), 0.62)
        r.box(b, plate, (lx + 0.5, 1.9, -2.8), (3, 4.6, 0.7), 0.08); r.box(b, plate_hi, (lx + 0.1, 0.6, -3.95), (3.8, 1.3, 1.1), 0.1)
        for y in (2.6, 4.6): r.box(b, dark, (lx, y, -2), (4, 0.6, 4), 0.54)
    return r


WHITE = ramp('5c5448 948a78 c4bca8 e8e2d2 ffffff'); # hood and scarf are of the tone of what the armour is made of
FELT = {k: q['m'][1:] * np.array([0.72, 0.74, 0.76, 0.76, 0.8, 0.9])[:, None] for k, q in MATS.items()}; FELT['gold'] = ramp('3c1e06 6e3c08 a06410 c88c1e e4b03c f6d878')
felt = lambda c, trim=None: (drape(c, 0.5, wide=2.6), drape(c, 0.22, folds=0.1), drape(c, 0.5, wide=2.2, trim=trim))


def archer(kind):
    q = MATS[kind]; S_ = lambda b, seed=6, riv=False: surface(kind, q['m'], q['trim'], b, seed=seed, rivets=riv, inlay=False); tall = {'diamond': 5, 'leather': 6}.get(kind, 5)
    return bowman(f'suit_archer_{kind}', S_(0.57), S_(0.68, 9), lames(kind, q['m'], q['trim'], tall=tall), tooled(TAN, 0.42, stitch=TAN), tooled(TAN, 0.34), tooled(TAN, 0.24), felt(FELT[kind]), [(q['feather'], q['feather'][1:]), (WHITE, q['feather'][1:])], metal(q['trim'], 0.56), light(q['trim'], 0.6) if kind in ('gold', 'diamond') else metal(q['trim'], 0.62))



def archer_hide(e):
    """scales sewn in rows, and the crest of the dragon over the brow"""
    q = HUES[e]; h = q['hide']; belly = bellied(h)
    return bowman(f'suit_archer_hide_{e}', wyrm(h, 0.55), wyrm(belly, 0.52, seed=9), wyrm(h, 0.5, seed=7), tooled(q['skin'], 0.5, stitch=belly), drape(q['skin'], 0.34, folds=0.1), tooled(q['skin'], 0.26), felt(q['cloth'] * 0.86), [(h, belly), (WHITE, h[2:])], horn(BONE_, 1.2, base=0.6), light(q['glow'], 0.6), horns=horn(BONE_, 1.2, base=0.6))


def archer_mail(e):
    """the same coat in dragonsteel, with a line that shines on the arm of the bow"""
    q = HUES[e]; m = q['steel']; belly = bellied(m); shine = light(q['glow'], 0.62)
    return bowman(f'suit_archer_mail_{e}', surface('steel', m, belly, 0.57, rivets=False), surface('steel', m, belly, 0.62, seed=9, glow=q['glow'], rivets=False), lames('steel', m, belly, lace=np.repeat(q['glow'][2:3], 6, 0)), tooled(q['skin'], 0.46, stitch=m), links(m, 0.4), tooled(q['skin'], 0.24), felt(q['cloth'], m), [(q['cloth'], m), (WHITE, q['cloth'][2:])], shine, shine, horns=surface('steel', m, belly, 0.6))
