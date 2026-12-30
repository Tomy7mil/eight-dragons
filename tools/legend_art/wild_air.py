"""What flies: bees, bats and parrots."""
from wild import *
from wild_cow import INNER, low, F
from wild_cat import SNOW, INK
R = ramp; BLACK = flat('0c0a0c')


def show(m, on):
    """a paint that only some skins have"""
    def g(f): rgb, a, q = m(f); return rgb, a if on else 0 * a, q
    g.skip = not on; return g


def shaped(mat, inside):
    """cuts a flat piece to a form: inside(u, v) says how far within it a spot is (0 is the border)"""
    def m(f):
        rgb, a, g = mat(f); u = f.u if f.side in 'nud' else 1 - f.u; return rgb, np.where(inside(u, f.v) > 0, a, 0), g
    return m


# ---- bees
HONEY = R('5a2c04 9a540a dc8e14 fcc02c ffe068 fff6b8'); BROWNB = R('140a08 2a1610 46281c 6a4230 90624a'); FLUFF = R('7a5a26 b89048 e8c884 fcecbc fffbe8'); POLLEN = R('a87408 e8b010 ffe044 fff8a0')


def wing(f):
    u, v = (f.u if f.lo[0] + f.size[0] / 2 > 0 else 1 - f.u), f.v; vein = (np.abs(v - 0.34 - 0.10 * u) < 0.05) | (np.abs(v - 0.62 + 0.12 * u) < 0.045) | (np.abs(u - 0.55 - 0.25 * (v - 0.5)) < 0.035); edge = (((u - 0.52) / 0.5) ** 2 + ((v - 0.5) / 0.5) ** 2); rgb = np.where((vein | (edge > 0.8))[..., None], hexc('8aa8bc'), hexc('dcecf4')); return rgb.astype(float), np.where((edge < 1.0) | (u < 0.2) & (np.abs(v - 0.5) < 0.2), 255.0, 0), None


def bee(r, s):
    """a flying cushion: a ruff of down, a pointed belly in rings, eyes as large as its face allows"""
    b = 'body'; angry, full = s.get('angry'), s.get('full'); Y = lambda n=0: coat(HONEY, seed=3 + n, base=0.62); D = lambda n=0: coat(BROWNB, seed=23 + n); W = lambda n=0: coat(FLUFF, seed=43 + n, base=0.62); P = solid(POLLEN, base=0.65)
    r.c(b, Y(), (0, 5.4, -3.7), (6.4, 6.0, 2.4)); r.c(b, Y(1), (0, 8.5, -3.6), (4.4, 0.6, 1.8)); r.c(b, W(), (0, 5.6, -2.0), (7.0, 6.8, 1.4)); r.c(b, W(1), (0, 9.0, -1.7), (4.6, 0.8, 1.8)); r.c(b, Y(2), (0, 5.5, -0.4), (6.7, 6.6, 1.9)); r.c(b, D(), (0, 5.4, 1.2), (6.9, 6.7, 1.5)); r.c(b, Y(3), (0, 5.3, 2.6), (6.3, 6.1, 1.5)); r.c(b, D(1), (0, 5.2, 3.9), (5.3, 5.1, 1.3)); r.c(b, Y(4), (0, 5.1, 4.9), (3.8, 3.7, 0.9)); r.c(b, D(2), (0, 5.0, 5.5), (2.0, 2.0, 0.6))
    r.c('stinger', solid(R('2a1a14 5a3c2c 8a6448 c49a78'), base=0.6), (0, 5.0, 6.1), (0.7, 0.7, 0.9)); r.c('stinger', solid(R('2a1a14 5a3c2c 8a6448 c49a78'), base=0.5), (0, 5.0, 6.9), (0.3, 0.3, 0.9))
    for q, side in ((-1, 'right'), (1, 'left')):
        ball = iris('3a0406 a01410 f04028 ffb080' if angry else '0a0a14 141a30 24345c 5c7cb0', pupil='none' if not angry else 'round', side=q, glow=bool(angry)); r.c(b, flat('080608'), (q * 2.35, 5.7, -4.75), (2.0, 2.9, 0.5)); r.c(b, ball, (q * 2.35, 5.7, -4.86), (1.6, 2.5, 0.5)); r.bone(f'blink{q}', b, (q * 2.35, 5.7, -4.9)); r.c(f'blink{q}', shut(Y(5)), (q * 2.35, 5.7, -4.92), (2.05, 2.95, 0.5))
        r.tilt(b, show(D(3), angry), (q * 2.2, 7.2, -5.0), (0, 0, q * -20), (-1.2, -0.3, -0.3), (2.4, 0.6, 0.6)); r.c(b, show(solid(R('c0504a e07a6c f4a090'), base=0.6), not angry), (q * 2.5, 3.8, -4.86), (1.0, 0.7, 0.2))
        a = f'{side}_antenna'; r.c(a, D(4), (q * 1.6, 8.9, -4.6), (0.5, 1.8, 0.5)); r.c(a, D(4), (q * 1.8, 9.6, -5.5), (0.5, 0.5, 1.8)); r.c(a, D(5), (q * 1.8, 9.6, -6.6), (0.9, 0.9, 0.8))
        w = f'{side}_wing'; r.tilt(w, wing, (q * 1.5, 9.0, -1.0), (6, 0, 0), (0 if q > 0 else -9.0, 0, -2.6), (9.0, 0, 6.0)); r.tilt(w, wing, (q * 1.5, 8.7, 1.4), (4, q * -22, 0), (0 if q > 0 else -6.0, 0, -1.4), (6.0, 0, 4.0))
        for g, z in (('front_legs', -2.0), ('middle_legs', 0.0), ('back_legs', 2.0)): r.c(g, D(6), (q * 1.9, 1.7, z), (0.6, 1.5, 0.7)); r.c(g, D(7), (q * 2.2, 0.6, z - 0.2), (0.5, 1.2, 0.5)); 
        r.c('back_legs', show(P, full), (q * 2.4, 1.3, 2.2), (1.2, 1.4, 1.4)); r.c('middle_legs', show(P, full), (q * 2.3, 1.1, 0.1), (0.9, 0.9, 0.9)); r.c(b, show(P, full), (q * 2.0, 3.0, -4.95), (0.7, 0.5, 0.2))
    r.c(b, flat('2a120a'), (0, 3.9 if not angry else 3.9, -4.93), (1.8, 0.28, 0.1)); [r.c(b, show(flat('2a120a'), not angry), (q * 0.95, 4.12, -4.93), (0.28, 0.28, 0.1)) for q in (1, -1)]; [r.c(b, show(P, full), c, (0.8, 0.5, 0.8)) for c in ((1.4, 8.95, -3.4), (-1.9, 9.45, -1.4), (0.4, 9.45, -1.0), (2.2, 8.95, 0.0))]


def bumble(r, s):
    b = 'body'; angry, full = s.get('angry'), s.get('full'); Y = lambda n=0: coat(HONEY, seed=3 + n, base=0.62); D = lambda n=0: coat(BROWNB, seed=23 + n); W = lambda n=0: coat(FLUFF, seed=43 + n, base=0.62); P = solid(POLLEN, base=0.65)
    r.c(b, Y(), (0, 3.1, -1.1), (4.0, 3.8, 1.8)); r.c(b, W(), (0, 3.2, 0.1), (4.3, 4.2, 0.9)); r.c(b, Y(1), (0, 3.1, 0.9), (4.0, 3.9, 0.9)); r.c(b, D(), (0, 3.0, 1.8), (3.8, 3.7, 1.0)); r.c(b, Y(2), (0, 2.9, 2.6), (3.0, 2.9, 0.8)); r.c(b, D(1), (0, 2.8, 3.1), (1.6, 1.6, 0.5)); r.c('stinger', solid(R('2a1a14 5a3c2c 8a6448 c49a78'), base=0.6), (0, 2.5, 3.6), (0.3, 0.3, 0.8)); r.c(b, W(1), (0, 5.2, 0.0), (2.4, 0.5, 1.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        ball = iris('3a0406 a01410 f04028 ffb080' if angry else '0a0a14 141a30 24345c 5c7cb0', pupil='none' if not angry else 'round', side=q, glow=bool(angry)); r.c(b, flat('080608'), (q * 1.35, 3.4, -1.92), (1.35, 1.9, 0.4)); r.c(b, ball, (q * 1.35, 3.4, -2.0), (1.1, 1.65, 0.4)); r.bone(f'blink{q}', b, (q * 1.35, 3.4, -2.0)); r.c(f'blink{q}', shut(Y(5)), (q * 1.35, 3.4, -2.06), (1.4, 1.95, 0.4)); r.tilt(b, show(D(3), angry), (q * 1.3, 4.4, -2.1), (0, 0, q * -20), (-0.8, -0.2, -0.2), (1.6, 0.4, 0.4)); r.c(b, show(solid(R('c0504a e07a6c f4a090'), base=0.6), not angry), (q * 1.45, 2.1, -2.02), (0.6, 0.4, 0.1))
        r.c('bone', D(4), (q * 1.2, 5.6, -2.3), (0.4, 1.3, 0.4)); r.c('bone', D(5), (q * 1.2, 6.2, -2.9), (0.6, 0.6, 0.9)); w = f'{side}_wing'; r.c(w, wing, (q * 3.0, 5.0, 0.5), (4.2, 0, 3.0))
        for g, z in (('front_legs', 0.0), ('middle_legs', 1.0), ('back_legs', 2.0)): r.c(g, D(6), (q * 1.1, 0.7, z), (0.45, 1.2, 0.45))
        r.c('back_legs', show(P, full), (q * 1.3, 0.9, 2.1), (0.8, 0.9, 0.9))
    r.c(b, flat('2a120a'), (0, 2.2, -2.04), (0.9, 0.22, 0.08)); [r.c(b, show(P, full), c, (0.6, 0.4, 0.6)) for c in ((0.8, 5.3, -1.2), (-1.0, 5.3, 0.8))]


BEES = {'bee': {}, 'bee_angry': dict(angry=1), 'bee_nectar': dict(full=1), 'bee_angry_nectar': dict(angry=1, full=1)}


# ---- bats
DUSKY = R('100b0c 221819 3c2a2a 5e4442 846460 ac8a82'); SKIN = R('1a0e12 34191f 562c34 7c464e a26a70')


def membrane(f):
    """skin between long fingers, with a border in bows"""
    side = 1 if f.lo[0] + f.size[0] / 2 > 0 else -1; u = np.abs(f.x - (1.5 * side)) / 8.0; v = (9 - f.y) / 8.0; bow = 0.80 - 0.20 * np.abs(np.sin(u * math.pi * 3.0)) - 0.16 * u; inside = (v < bow + 0.14) & (v > -0.05 + 0.16 * (u > 0.93)); ray = np.zeros(f.u.shape, bool)
    for a in (0.0, 0.36, 0.72, 1.06): ray |= np.abs(u - 0.04 - a * v * 0.9 * 1.1 - 0.12 * a) < 0.018
    t = 0.5 + 0.04 * np.sin(u * math.pi * 6) - 0.10 * v; return lit(f, np.where(ray, 0.75, t), SKIN, 0.2, rim=0), np.where(inside, 255.0, 0), None


def bat(r, s):
    """two hands with skin between the fingers, and ears that are the rest of it"""
    C = lambda n=0: coat(DUSKY, seed=3 + n); W = lambda n=0: coat(R('2a1c1a 54403a 86695e b4968a dcc4b6'), seed=13 + n); b = 'body'; h = 'head'; bone_ = solid(R('1e1214 3c2426 60403e 8a625c'), base=0.55)
    r.c(b, C(), (0, 4.9, 0.1), (3.0, 4.2, 2.4)); r.c(b, W(), (0, 5.6, -0.7), (2.6, 2.6, 1.6)); r.c(b, C(1), (0, 6.6, 0.2), (3.6, 1.4, 2.6)); r.c(b, C(2), (0, 2.7, 0.2), (2.0, 1.0, 1.8))
    r.c(h, C(3), (0, 8.4, -0.1), (3.5, 3.0, 2.8)); r.c(h, C(4), (0, 10.0, 0.0), (2.4, 0.4, 2.0)); r.c(h, W(1), (0, 7.7, -1.6), (1.8, 1.3, 0.9)); r.c(h, solid(R('2c1418 5a2c32 8a4c50 b8787a'), base=0.6), (0, 8.3, -2.0), (1.0, 0.6, 0.5)); r.c(h, solid(R('2c1418 5a2c32 8a4c50 b8787a'), base=0.6), (0, 8.8, -1.8), (0.5, 0.7, 0.3)); r.c(h, BLACK, (0, 7.15, -1.7), (1.2, 0.3, 0.7)); [r.c(h, flat('f4eee0'), (q * 0.42, 6.95, -1.95), (0.25, 0.5, 0.25)) for q in (1, -1)]
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 1.05, 8.9, -1.62), (0.9, 0.9), iris('4a1c04 a8480c f09030 ffd890', side=q), C(5), q, deep=0.3, brow=0.2); e = f'{side}_ear'
        for i, (w, y, x) in enumerate(((1.8, 10.2, 1.5), (2.3, 11.3, 1.9), (1.8, 12.4, 2.2), (1.0, 13.3, 2.4))): r.c(e, C(6), (q * x, y, 0.1), (w, 1.2, 0.8 - 0.1 * i))
        r.c(e, solid(R('3a1e22 683a3e 9a6464 c89492'), base=0.6), (q * 1.95, 11.5, -0.38), (1.3, 2.4, 0.2)); r.c('feet', bone_, (q * 0.7, 1.5, 0.0), (0.5, 1.5, 0.5)); [r.c('feet', bone_, (q * 0.7 + i * 0.3, 0.6, -0.1), (0.2, 0.7, 0.25)) for i in (-1, 0, 1)]
        w, t = f'{side}_wing', f'{side}_wing_tip'; r.box(w, membrane, (1.5 if q > 0 else -3.5, 1, 0.1), (2, 8, 0)); r.box(t, membrane, (3.5 if q > 0 else -9.5, 1, 0.1), (6, 8, 0)); r.tilt(w, bone_, (q * 1.5, 7.2, 0.1), (0, 0, q * -20), (0 if q > 0 else -2.4, -0.35, -0.35), (2.4, 0.7, 0.7)); r.c(t, bone_, (q * 3.6, 8.2, 0.1), (0.9, 0.9, 0.9)); r.c(t, bone_, (q * 3.6, 9.0, -0.1), (0.35, 0.9, 0.35))
        for a, L in ((-6, 6.0), (-34, 5.8), (-62, 5.6)): r.tilt(t, bone_, (q * 3.6, 8.2, 0.05), (0, 0, q * -a), (0 if q > 0 else -L, -0.18, -0.2), (L, 0.36, 0.4))


# ---- parrots
SCAR = R('4a0606 8c0e10 cc221c f04a34 ff8a6a'); SUN = R('7a4a04 bc8408 f4c41c ffe458 fff8b4'); AZUR = R('041a4a 0a3c90 1a6cd8 4ca4f8 a4d8ff'); TURQ = R('04323e 08687c 10a4b8 48d4dc aaf4f0'); LEAF = R('123006 28620c 50a018 88d038 ccf488'); HYAC = R('080c44 141f86 2a3cc8 5470f0 9cb4ff'); GREYP = R('26282e 4a4e56 767c86 a6acb4 d2d6da f2f4f6'); FACE = R('8a7a70 c0b2a8 eae2da fdfaf6'); BEAKD = R('08080a 16161a 2a2a30 484850 7a7a84'); BEAKL = R('5a4430 94785a ccb08c f0dcbc')


def parrot(r, s):
    """a tie of feathers: a hook of a beak, a bare cheek with lines, wings in three rows of colour, a tail like a train"""
    main, breast, w1, w2, w3 = s['main'], s['breast'], *s['wing']; tail1, tail2 = s['tail']; beak = solid(s.get('beak', BEAKD), base=0.5); leg = solid(R('2a2422 54484a 847470 b4a49c'), base=0.6)
    M = lambda n=0: coat(main, seed=3 + n, grain=2); b = 'body'; h = 'head'; r.c(b, M(), (0, 5.0, -2.9), (3.3, 5.2, 3.3)); r.c(b, coat(breast, seed=5, grain=2), (0, 5.2, -4.4), (2.7, 4.2, 0.9)); r.c(b, M(1), (0, 2.2, -2.7), (2.5, 1.4, 2.6)); r.c(b, coat(breast, seed=6, grain=2), (0, 7.3, -3.4), (2.9, 1.2, 2.6))
    H = coat(main, *s.get('head', []), seed=23, grain=2); r.c(h, H, (0, 9.0, -2.9), (2.8, 3.4, 3.0)); r.c(h, H, (0, 10.8, -2.9), (2.0, 0.5, 2.2)); r.c(h, H, (0, 7.3, -2.7), (2.5, 0.8, 2.4)); r.c('beak1', beak, (0, 9.1, -4.8), (1.4, 1.7, 1.2)); r.c('beak2', beak, (0, 8.7, -5.6), (1.0, 1.7, 0.7)); r.c('beak2', beak, (0, 7.8, -5.55), (0.55, 0.6, 0.45)); j = r.bone('jaw', h, (0, 8.0, -4.2)); r.c(j, beak, (0, 7.75, -4.7), (1.0, 0.7, 0.9))
    for i, (x, a, L) in enumerate(((0, -10, 3.2), (-0.45, -28, 2.7), (0.45, -28, 2.7))): r.lock('feather', coat(s.get('crest', main), seed=9 + i), (x, 10.7, -3.2 + 0.4 * abs(x)), (a, 0, x * 16), L, 0.9, 0.45, 'u', 'x', ((1.0, 0.7), (0.6, 0.3)))
    for q, side in ((-1, 'right'), (1, 'left')):
        cheek_ = s.get('face', FACE); lines = coat(cheek_, (lambda f: 0.1 - np.abs(((f.Y + 0.3 * f.Z) % 0.8) - 0.4) - 9 * (f.Y > 9.0), s.get('line', main)), seed=11, jag=0, base=0.7, soft=0.02); r.c(h, lines, (q * 1.3, 9.0, -3.6), (0.4, 2.0, 1.8)); eye(r, h, (q * 1.58, 9.45, -3.7), (0.85, 0.85), iris('5a4a08 b89c18 f4e060 fffbd0' if not s.get('dark') else '1a0c06 3a2010 6e4020 b07a44', side=q), lines, q, way='x', deep=0.3, brow=0.15)
        w = f'{side}_wing_'; x = q * 1.95; W = lambda c, n: coat(c, seed=n, grain=1.6); r.limb(w, W(w1, 31), (x, 7.4, -2.6), (x, 5.2, -1.0), 0.9, 3.2); r.limb(w, W(w2, 32), (x, 5.6, -1.2), (x, 3.7, 0.2), 0.8, 2.8); r.limb(w, W(w3, 33), (x, 4.2, -0.2), (x, 1.9, 1.5), 0.65, 2.1); r.limb(w, W(w3, 34), (x, 2.4, 1.2), (x, 1.0, 2.2), 0.5, 1.2)
        g = f'{side}_leg'; X = q * 0.95; r.c(g, M(4), (X, 1.9, -1.0), (1.2, 1.0, 1.4)); r.c(g, leg, (X, 1.0, -1.0), (0.6, 1.4, 0.6)); [r.tilt(g, leg, (X, 0.22, -1.0), (0, a, 0), (-0.2, -0.22, -1.3 if abs(a) < 90 else -1.0), (0.4, 0.44, 1.4 if abs(a) < 90 else 1.1)) for a in (-22, 22, 158, 202)]
    t = 'tail'; r.c(t, coat(tail1, seed=41), (0, 1.4, 0.7), (2.3, 4.2, 0.9)); [r.tilt(t, coat(tail1, seed=42), (q * 0.7, 1.0, 0.75), (0, 0, q * -5), (-0.45, -4.0, -0.25), (0.9, 4.2, 0.5)) for q in (1, -1)]; r.c(t, coat(tail2, seed=43), (0, -1.8, 0.75), (1.1, 4.4, 0.6))


PARROTS = {'parrot_red_blue': dict(main=SCAR, breast=SCAR, wing=(SCAR, SUN, AZUR), tail=(SCAR, AZUR)), 'parrot_blue': dict(main=HYAC, breast=HYAC, wing=(HYAC, HYAC, R('060830 0e1664 1c2a96 3c50c4')), tail=(HYAC, HYAC), face=SUN, line=SUN, dark=True, head=[]), 'parrot_green': dict(main=LEAF, breast=R('2a4a08 5a8c14 98cc30 d0f068 f4fcb8'), wing=(LEAF, SCAR, AZUR), tail=(LEAF, SCAR), beak=BEAKL, head=[(lambda f: np.minimum(f.y - 9.9, -2.6 - f.z), SUN)], line=LEAF, face=R('28620c 50a018 88d038 ccf488'), dark=True),
           'parrot_yellow_blue': dict(main=AZUR, breast=SUN, wing=(AZUR, TURQ, AZUR), tail=(AZUR, SUN), head=[(lambda f: np.minimum(f.y - 10.0, -2.2 - f.z), LEAF), (lambda f: 7.9 - f.y - 2 * (f.z > -2.4), INK)], line=INK), 'parrot_grey': dict(main=GREYP, breast=GREYP, wing=(GREYP, SNOW, R('26282e 3c4048 5a606a 80868e')), tail=(GREYP, GREYP), head=[(lambda f: 9.0 - np.abs(f.y - 9.4) * 7 - 3 * (f.z > -2.2), SUN)], face=R('9a3c08 d86414 f89838 ffc878'), line=R('9a3c08 d86414 f89838 ffc878'), crest=SUN, beak=R('3a342e 6c6258 a0958a d0c8bc'), dark=True)}
ALL = [F('bee', 'bee#main', bee, BEES), F('bee_baby', 'bee_baby#main', bumble, {k + '_baby': v for k, v in BEES.items()}), F('bat', 'bat#main', bat, {'bat': {}}), F('parrot', 'parrot#main', parrot, PARROTS)]
if __name__ == '__main__': [write(a()) for a in ALL]
