"""The small ones: chickens, foxes and rabbits with their young."""
from wild import *
from wild_cow import INNER, low, F
from wild_cat import SNOW, INK, GUM, NOSE, DNOSE
R = ramp; BLACK = flat('0c0a0c')

LEG = R('5a3a0c a07018 dca638 f8d878'); COMB = R('4a0a0c 8c1416 cc2a24 f05a44'); EGG = R('7c7670 b0aaa0 dcd8ce f2f0e8 fdfcf8 ffffff'); COPPER = R('3a1408 742c10 b4521c e08434 f8b860 ffe0a0'); DUSK = R('16161e 2a2c3a 444858 646a7c 8a92a2 b8c0cc'); BOTTLE = R('08120e 10281e 1c4434 2e6a50 4c9474'); PEARL = R('4a5060 7a8294 aab2c0 d4dae2 f2f4f8')


def feathers(r, bone, mat, at, turn_, sizes, step=(0, 0, 0)):
    """flat feathers side by side: sizes: (across, thick, long) towards the back"""
    b = r.bone(f'{bone}_{r._n}f', bone, at, turn_); r._n += 1
    for i, (h, t, L) in enumerate(sizes): r.box(b, mat, (at[0] - t / 2 + step[0] * i, at[1] - h / 2 + step[1] * i, at[2] + step[2] * i), (t, h, L))
    return b


def chicken(r, s):
    """a full breast, a neck like a question mark, a fan of a tail"""
    main, tail = s['main'], s['tail']; cold = r.name == 'cold_chicken'; warm = s.get('kind') == 'warm'; b = 'body_'; h = 'head'; legm = solid(s.get('leg', LEG), base=0.6, streak=(1, 0.55, 0.12)); beak = solid(s.get('beak', LEG), base=0.65)
    B = lambda n=0, **k: coat(main, *s.get('body', []), seed=3 + n, grain=2, **k); H = lambda n=0, **k: coat(main, *s.get('head', []), seed=23 + n, grain=2, **k); T = coat(tail, *s.get('fan', []), seed=41, base=0.6); W = coat(main, *s.get('wing', []), seed=51)
    r.c(b, B(), (0, 7.7, -1.4), (5.6, 5.4, 5.0)); r.c(b, B(1), (0, 8.0, -4.0), (4.4, 4.4, 1.2)); r.c(b, B(2), (0, 7.3, -0.6), (4.2, 5.9, 4.8)); r.c(b, B(3), (0, 8.2, 2.4), (4.8, 4.4, 3.6)); r.tilt(b, B(4), (0, 10.2, 0.4), (20, 0, 0), (-1.9, -0.8, 0), (3.8, 1.4, 4.4))
    # the tail: feathers like the fingers of an open hand, the middle one the longest
    for a in (-2, -1, 0, 1, 2): r.lock(b, T, (a * 0.45, 9.8, 3.6), (-38 + 5 * abs(a), 0, a * 15), 6.2 - 0.8 * abs(a), 1.7, 0.6, 'u', 'x', ((1.0, 0.74), (0.6, 0.26)))
    r.c(h, H(), (0, 10.4, -4.3), (3.2, 4.0, 3.0)); r.c(h, H(1), (0, 9.4, -4.3), (4.2, 2.0, 3.8)); r.c(h, H(2), (0, 13.5, -4.5), (3.3, 3.3, 3.2)); [r.lock(h, H(3), (q * 1.5, 11.8, -4.3), (0, 0, q * -14), 3.0, 2.8, 0.6) for q in (1, -1)]; r.lock(h, H(4), (0, 11.4, -5.6), (-8, 0, 0), 2.6, 2.4, 0.7, along='x')
    k = 'beak'; r.c(k, beak, (0, 12.95, -6.7), (1.6, 0.9, 1.6)); r.c(k, beak, (0, 12.7, -7.7), (1.0, 0.9, 0.7)); j = r.bone('jaw', k, (0, 12.4, -6.0)); r.c(j, beak, (0, 12.25, -6.7), (1.2, 0.5, 1.3))
    red = solid(COMB, base=0.62, soft=0.04); [r.c('red_thing', red, (q * 0.5, 11.1, -6.35), (0.75, 1.9, 0.6)) for q in (1, -1)]
    if cold: [r.lock(h, coat(PEARL, seed=60 + i), (x, 14.9, -4.8 + 0.5 * abs(x)), (a, 0, x * 16), L, 1.5, 0.8, 'u', 'x', ((1.0, 0.62), (0.6, 0.38))) for i, (x, a, L) in enumerate(((0, -8, 3.0), (-1.0, -26, 2.4), (1.0, -26, 2.4), (0, -56, 2.6)))]
    else: r.c(h, red, (0, 15.2, -4.4), (0.9, 0.7, 3.6)); [r.c(h, red, (0, 15.4 + t / 2, z), (0.8, t, 0.95)) for z, t in ((-5.7, 1.1), (-4.5, 1.8), (-3.2, 1.3))]
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 1.68, 13.9, -5.35), (1.0, 1.0), iris('6a2404 c0540c f8a030 ffd878', side=q), H(5), q, way='x', deep=0.4, brow=0.2)
        w = f'{side}_wing'; r.c(w, W, (q * 3.3, 9.4, -0.7), (1.0, 3.4, 4.4)); r.c(w, W, (q * 3.55, 10.2, -0.9), (0.9, 1.8, 3.2))
        for i, (y, L) in enumerate(((10.0, 4.6), (8.9, 4.2), (7.9, 3.4))): r.tilt(w, W, (q * (3.5 - 0.12 * i), y, 0.2), (9 - 5 * i, q * -4, 0), (-0.32, -0.6, 0), (0.65, 1.2, L))
        g = f'{side}_leg'; x = q * 1.5; r.c(g, B(6), (x, 4.7, -0.1), (2.0, 1.8, 2.4)); r.c(g, legm, (x, 2.3, -0.3), (0.7, 3.8, 0.75)); [r.tilt(g, legm, (x, 0.28, -0.4), (0, a, 0), (-0.27, -0.28, -2.2), (0.55, 0.55, 2.3)) for a in (-30, 0, 30)]; r.c(g, legm, (x, 0.28, 0.5), (0.5, 0.5, 1.2))
        if cold: r.lock(g, B(7), (x, 4.0, -0.3), (0, 0, 0), 2.6, 1.9, 1.9, along='x')


def chick(r, s):
    main = s['down']; b = 'body'; legm = solid(s.get('leg', LEG), base=0.6); beak = solid(s.get('beak', LEG), base=0.65); B = lambda n=0, **k: coat(main, *s.get('stripe', []), seed=3 + n, base=0.62, soft=0.05, **k)
    r.c(b, B(), (0, 3.5, 0.3), (3.8, 3.2, 3.8)); r.c(b, B(1), (0, 3.3, 0.3), (4.2, 2.0, 3.0)); r.c(b, B(2), (0, 5.4, -0.9), (3.3, 2.9, 3.0)); r.c(b, B(3), (0, 7.0, -0.8), (2.0, 0.5, 1.8)); r.c(b, B(4), (0, 4.2, 2.4), (1.6, 1.2, 0.8)); r.c(b, B(5), (0, 7.4, -0.8), (0.5, 0.6, 0.5))
    r.c(b, beak, (0, 4.95, -2.75), (1.3, 0.55, 0.9)); j = r.bone('jaw', b, (0, 4.6, -2.3)); r.c(j, beak, (0, 4.5, -2.65), (1.0, 0.4, 0.7))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, b, (q * 1.62, 5.7, -1.75), (1.05, 1.15), iris('0a0608 1a1014 38262a 5a4448', pupil='none', side=q), B(6), q, way='x', deep=0.4, brow=0.2)
        w = 'left_wing' if q < 0 else 'right_wing'; r.c(w, B(7), (q * 2.15, 3.8, 0.4), (0.6, 1.6, 2.2)); g = f'{side}_leg'; x = q * 1.0; r.c(g, legm, (x, 1.1, 0.4), (0.5, 1.9, 0.5)); [r.tilt(g, legm, (x, 0.2, 0.3), (0, a, 0), (-0.2, -0.2, -1.2), (0.4, 0.4, 1.3)) for a in (-28, 0, 28)]


CHICKS = {
    'chicken_temperate': dict(main=EGG, tail=EGG, fan=[(lambda f: f.y - 13.2, R('4c4c58 7a7a86 a8a8b2 d0d0d6'))], down=R('7a5208 bc8a14 f0c430 ffe468 fff6b0')),
    'chicken_warm': dict(main=COPPER, tail=BOTTLE, kind='warm', body=[(lambda f: 7.4 - f.Y + 0.35 * f.Z, R('1c0c0a 341610 56281a 7e4228'))], head=[(lambda f: 12.0 - f.Y, R('6a3808 b06a14 e8a42c ffd45c fff0a8'))], wing=[(lambda f: f.Z - 2.2, BOTTLE), (lambda f: 0.4 - np.abs(f.Y - 9.2) - 3 * (f.Z > 2), R('6a3808 b06a14 e8a42c ffd45c fff0a8'))], down=R('5a2a08 9a5010 d88428 f8b858 ffdf9c'), stripe=[(lambda f: 0.55 - np.abs(f.A - 0.9) - 3 * (f.Y < 4.6), R('2c140a 54260f 7e3e18 a65c2a'))], leg=R('4a2a10 8a5a20 c88e3c ecc070')),
    'chicken_cold': dict(main=DUSK, tail=DUSK, body=[(lambda f: 6.6 - f.Y, PEARL)], head=[(lambda f: 11.2 - f.Y, PEARL)], wing=[(lambda f: f.Z - 2.6, PEARL)], fan=[(lambda f: f.y - 13.0, PEARL)], down=R('343a4c 5c6478 8c96aa bcc6d4 e4eaf2'), leg=R('5a3a38 966862 c89a90 ecc8bc'), beak=R('5a3a38 966862 c89a90 ecc8bc'))}


# ---- foxes
FOXR = R('3a1006 742408 b4460f e06c1c f89c44 ffcf8c'); FOXW = R('7a706c b4aaa2 e2dad0 f6f1ea fffdf9 ffffff'); SOCK = R('0c0809 1a1213 2c2022 443436 60504f'); ARCT = R('66707e 98a4b2 c8d2dc e8eef4 fafcfe ffffff'); ASH = R('323a46 566270 808e9e aebac8 d8e0e8')


def fox(r, s):
    """a wedge of a face, ears like sails, stockings, and more tail than fox"""
    main, light, sock = s['main'], s['light'], s['sock']; h = 'head'; b = 'body_'; nap = s.get('nap', False)
    face = [(lambda f: np.where(f.Z < -7.0, 5.9 - f.Y, 5.4 - f.Y + 0.42 * f.A), light, 0.08)]; B = lambda n=0: coat(main, (lambda f: 5.4 - f.Y + 1.2 * (f.Z < -1.8), light, 0.08), seed=3 + n); H = lambda n=0: coat(main, *face, seed=23 + n); L = coat(main, (lambda f: 3.9 - f.Y, sock), seed=31); T = lambda n=0: coat(main, (lambda f: f.Z - 16.2 + 0.4 * np.abs(f.X), light, 0.08), seed=41 + n)
    r.c(h, H(), (0, 6.9, -4.6), (6.0, 4.8, 4.4)); r.c(h, H(1), (0, 5.9, -4.1), (7.2, 3.0, 3.0)); r.c(h, H(2), (0, 9.4, -4.5), (4.2, 0.6, 3.2)); r.c(h, H(3), (0, 5.4, -7.5), (3.2, 2.5, 2.2)); r.c(h, H(4), (0, 5.1, -9.3), (2.2, 1.8, 2.2)); r.tilt(h, H(5), (0, 7.7, -6.6), (24, 0, 0), (-0.8, -0.8, -3.6), (1.6, 1.0, 4.0)); r.c(h, solid(DNOSE, base=0.45), (0, 5.8, -10.6), (1.1, 0.9, 0.7)); r.c(h, BLACK, (0, 4.05, -8.6), (1.7, 0.25, 3.0))
    j = r.bone('jaw', h, (0, 4.3, -6.4)); r.c(j, coat(light, seed=9), (0, 3.6, -8.2), (1.6, 0.65, 3.6)); r.c(j, solid(GUM, base=0.6), (0, 3.95, -8.4), (0.9, 0.15, 2.6))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 1.95, 7.35, -6.92), (1.5, 1.05), iris(s['eye'], pupil='slit', side=q), H(6), q, lid=0.18, tilt=15, deep=0.4, brow=0.45, asleep=nap); r.lock(h, H(7), (q * 3.1, 7.2, -4.4), (0, q * -14, q * -24), 3.4, 2.6, 0.8)
        e = r.bone(f'ear{q}', h, (q * 2.1, 9.2, -4.6), (0, q * -16, q * 9)); E = coat(main, (lambda f: np.where(f.side in 'sweu', f.y - 9.9, f.y - 11.2), sock), seed=61, soft=0.03)
        for i, (w, d) in enumerate(((2.4, 1.0), (2.0, 0.9), (1.4, 0.75), (0.7, 0.6))): r.c(e, E, (q * 2.1, 9.6 + i * 0.85, -4.6 + 0.05 * i), (w, 0.95, d))
        r.c(e, coat(light, seed=8, base=0.5), (q * 2.05, 10.3, -5.12), (1.4, 1.9, 0.2))
        g = f'{side}_front_leg'; x = q * 1.9; r.c(g, L, (q * 2.1, 6.4, 0.1), (1.7, 3.0, 2.6)); r.c(g, L, (x, 2.8, 0.0), (1.2, 4.6, 1.3)); r.c(g, L, (x, 0.5, -0.35), (1.5, 1.0, 1.8)); [r.c(g, L, (x + i * 0.48, 0.38, -1.35 + 0.1 * abs(i)), (0.42, 0.7, 0.4)) for i in (-1, 0, 1)]
        g = f'{side}_hind_leg'; r.tilt(g, L, (q * 2.1, 8.6, 6.8), (-12, 0, 0), (-0.85, -4.4, -1.7), (1.7, 4.6, 3.3)); r.limb(g, L, (x, 4.6, 5.8), (x, 2.9, 7.7), 1.3, 1.6); r.limb(g, L, (x, 3.1, 7.8), (x, 0.8, 7.3), 1.05, 1.15); r.c(g, L, (x, 0.5, 6.8), (1.5, 1.0, 1.9)); [r.c(g, L, (x + i * 0.48, 0.38, 5.75 + 0.1 * abs(i)), (0.42, 0.7, 0.4)) for i in (-1, 0, 1)]
    r.c(b, B(), (0, 7.6, -0.1), (4.8, 5.2, 4.4)); r.c(b, B(1), (0, 7.8, 3.8), (4.2, 4.4, 5.0)); r.c(b, B(2), (0, 7.8, 7.2), (4.7, 4.9, 3.4)); r.c(b, B(3), (0, 7.4, -2.4), (3.8, 4.2, 1.8)); r.c(b, B(4), (0, 6.5, -3.35), (2.8, 2.6, 0.5)); r.c(b, B(5), (0, 10.3, 3.2), (2.2, 0.5, 7.6))
    t = 'tail_'; r.c(t, T(), (0, 8.3, 9.8), (1.8, 1.8, 2.2)); r.c(t, T(1), (0, 8.2, 12.0), (3.0, 3.0, 3.4)); t2 = r.bone('tail2', t, (0, 8.2, 13.2), (-5, 0, 0)); r.c(t2, T(2), (0, 8.1, 14.9), (3.7, 3.7, 3.6)); r.c(t2, T(3), (0, 8.1, 17.3), (2.7, 2.7, 1.8)); r.c(t2, T(4), (0, 8.1, 18.6), (1.4, 1.4, 1.0))


def kit(r, s):
    main, light, sock = s['main'], s['light'], s['sock']; h = 'head'; b = 'body'; nap = s.get('nap', False); H = lambda n=0: coat(main, (lambda f: np.where(f.Z < -4.9, 4.8 - f.Y, 4.2 - f.Y + 0.5 * f.A), light, 0.08), seed=23 + n); B = lambda n=0: coat(main, (lambda f: 3.0 - f.Y + 1.2 * (f.Z < -0.8), light, 0.08), seed=3 + n); L = coat(main, (lambda f: 1.7 - f.Y, sock), seed=31); T = lambda n=0: coat(main, (lambda f: f.Z - 8.6, light, 0.08), seed=41 + n)
    r.c(h, H(), (0, 5.8, -2.4), (5.2, 4.2, 4.2)); r.c(h, H(1), (0, 4.9, -2.1), (6.0, 2.6, 3.0)); r.c(h, H(2), (0, 8.0, -2.4), (3.6, 0.5, 3.0)); r.c(h, H(3), (0, 4.4, -5.2), (2.4, 1.9, 1.6)); r.c(h, H(4), (0, 5.5, -5.0), (1.3, 0.7, 1.6)); r.c(h, solid(DNOSE, base=0.45), (0, 5.0, -6.2), (1.0, 0.75, 0.5)); r.c(h, BLACK, (0, 3.4, -5.0), (1.5, 0.2, 1.4)); j = r.bone('jaw', h, (0, 3.6, -3.8)); r.c(j, coat(light, seed=9), (0, 3.05, -4.8), (1.6, 0.5, 1.6))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 1.7, 6.0, -4.62), (1.5, 1.4), iris(s['eye'], pupil='big', side=q), H(6), q, lid=0.06, tilt=2, deep=0.4, brow=0.35, asleep=nap); r.lock(h, H(7), (q * 2.6, 6.0, -2.2), (0, 0, q * -20), 2.2, 2.2, 0.6)
        e = r.bone(f'ear{q}', h, (q * 1.9, 7.9, -2.8), (0, q * -14, q * 12)); E = coat(main, (lambda f: np.where(f.side in 'sweu', f.y - 8.6, f.y - 10.0), sock), seed=61, soft=0.03)
        for i, (w, d) in enumerate(((2.2, 0.9), (1.7, 0.75), (1.0, 0.6))): r.c(e, E, (q * 1.9, 8.3 + i * 0.8, -2.8), (w, 0.9, d))
        r.c(e, coat(light, seed=8, base=0.5), (q * 1.85, 8.8, -3.24), (1.2, 1.4, 0.15)); x = q * 1.4
        for g, z in ((f'{side}_front_leg', 0.0), (f'{side}_hind_leg', 4.0)): r.c(g, L, (x, 1.7, z), (1.5, 1.9, 1.7)); r.c(g, L, (x, 0.45, z - 0.25), (1.6, 0.9, 2.0))
    r.c(b, B(), (0, 4.2, 0.4), (4.0, 3.8, 3.0)); r.c(b, B(1), (0, 4.1, 3.2), (4.2, 3.8, 3.4)); r.lock(b, B(2), (0, 4.6, -1.1), (0, 0, 0), 2.2, 2.4, 0.7, along='x')
    t = 'tail'; r.c(t, T(), (0, 4.5, 5.6), (1.8, 1.8, 1.8)); r.c(t, T(1), (0, 4.5, 7.6), (2.7, 2.7, 2.6)); r.c(t, T(2), (0, 4.5, 9.3), (1.8, 1.8, 1.2))


RED = dict(main=FOXR, light=FOXW, sock=SOCK, eye='7a3c04 cc7c10 f8bc38 fff0a0'); SNO = dict(main=ARCT, light=FOXW, sock=ASH, eye='1a3a5a 3c7cac 78bce0 c8ecfc')
FOXES = {'fox': RED, 'fox_sleep': dict(RED, nap=True), 'fox_snow': SNO, 'fox_snow_sleep': dict(SNO, nap=True)}


# ---- rabbits
def rabbit(r, s):
    """a round back, a great haunch, ears that listen"""
    main = s['main']; b = 'body_'; h = 'head'; B = lambda n=0: coat(main, *s.get('body', []), seed=3 + n); H = lambda n=0: coat(main, *s.get('head', []), seed=23 + n); L = coat(main, *s.get('legs', s.get('body', [])), seed=31); belly = s.get('belly', main)
    r.c(b, B(), (0, 5.4, -0.4), (4.8, 5.2, 4.2)); r.c(b, B(1), (0, 5.4, 2.6), (6.0, 6.0, 4.6)); r.c(b, B(2), (0, 4.9, 5.2), (6.2, 5.8, 3.4)); r.c(b, B(3), (0, 8.6, 2.8), (4.2, 0.9, 5.0)); r.c(b, B(3), (0, 8.0, 5.6), (4.0, 0.9, 2.2)); r.lock(b, coat(belly, seed=7), (0, 6.6, -2.5), (-4, 0, 0), 3.6, 3.2, 0.9, along='x'); r.c(b, B(4), (0, 7.4, -1.3), (3.6, 2.6, 2.8))
    t = 'tail_'; r.c(t, coat(s.get('puff', SNOW), seed=8), (0, 6.0, 7.4), (2.7, 2.7, 1.7)); r.c(t, coat(s.get('puff', SNOW), seed=9), (0, 6.4, 8.3), (1.7, 1.7, 0.9))
    r.c(h, H(), (0, 9.4, -2.8), (4.3, 4.3, 4.3)); r.c(h, H(1), (0, 11.7, -2.6), (3.0, 0.5, 3.0)); r.c(h, H(2), (0, 9.1, -5.0), (2.6, 2.6, 0.9)); r.c(h, solid(NOSE, base=0.6), (0, 9.15, -5.85), (0.8, 0.5, 0.3)); r.c(h, flat('f4efe2'), (0, 7.45, -5.45), (0.75, 0.7, 0.25))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, coat(s.get('lips', belly), seed=10), (q * 0.65, 8.35, -5.35), (1.25, 1.2, 0.8)); r.tilt(h, whiskers(), (q * 1.1, 8.5, -5.6), (0, q * -24, 0), (0 if q > 0 else -2.2, -0.8, 0), (2.2, 1.6, 0)); eye(r, h, (q * 2.1, 9.85, -4.4), (1.6, 1.6), iris(s['eye'], pupil='big', side=q, glow=s.get('glow', False)), H(3), q, way='x', lid=0.06, deep=0.45, brow=0.3)
        e = r.bone(f'ear{q}', f'{side}_ear', (q * 1.2, 11.4, -2.0), (-7, q * -10, q * 7)); E = coat(main, *s.get('ears', []), seed=61); r.c(e, E, (q * 1.2, 12.5, -2.0), (1.4, 2.4, 0.85)); r.c(e, E, (q * 1.2, 14.9, -2.0), (1.8, 2.8, 0.8)); r.c(e, E, (q * 1.2, 16.6, -2.0), (1.1, 0.9, 0.65)); r.c(e, solid(INNER, base=0.6), (q * 1.2, 14.4, -2.44), (0.95, 3.6, 0.15))
        g = f'{side}_front_leg'; x = q * 1.6; r.c(g, L, (x, 2.5, -1.4), (1.3, 3.6, 1.5)); r.c(g, L, (x, 0.45, -1.9), (1.4, 0.9, 2.0)); g = f'{side}_hind_leg'; r.tilt(g, L, (q * 3.0, 6.0, 4.6), (10, 0, 0), (-0.95, -4.8, -2.4), (1.9, 5.0, 4.8)); r.c(g, L, (q * 3.1, 3.2, 5.2), (2.1, 3.0, 3.6)); r.tilt(g, L, (q * 3.1, 0.55, 5.6), (0, q * -8, 0), (-0.8, -0.5, -4.8), (1.6, 1.0, 5.4))


def bunny(r, s):
    main = s['main']; b = 'body'; h = 'head'; B = lambda n=0: coat(main, *s.get('kbody', []), seed=3 + n); H = lambda n=0: coat(main, *s.get('khead', []), seed=23 + n); L = coat(main, *s.get('kbody', []), seed=31); belly = s.get('belly', main)
    r.c(b, B(), (0, 3.4, -0.8), (3.0, 3.4, 2.4)); r.c(b, B(1), (0, 3.0, 1.4), (3.9, 3.8, 3.4)); r.c(b, B(2), (0, 5.0, 1.2), (2.6, 0.6, 2.6)); r.lock(b, coat(belly, seed=7), (0, 4.4, -2.0), (0, 0, 0), 2.2, 2.0, 0.6, along='x'); r.c('tail', coat(s.get('puff', SNOW), seed=8), (0, 3.4, 3.8), (1.9, 1.9, 1.4))
    r.c(h, H(), (0, 7.0, -2.0), (4.6, 3.9, 3.8)); r.c(h, H(1), (0, 9.05, -1.9), (3.2, 0.4, 2.6)); r.c(h, H(2), (0, 6.6, -4.0), (2.4, 2.0, 0.6)); r.c(h, solid(NOSE, base=0.6), (0, 6.65, -4.6), (0.7, 0.45, 0.25)); r.c(h, flat('f4efe2'), (0, 5.4, -4.25), (0.6, 0.5, 0.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, coat(s.get('lips', belly), seed=10), (q * 0.55, 6.05, -4.25), (1.1, 0.95, 0.5)); eye(r, h, (q * 2.24, 7.25, -3.3), (1.6, 1.7), iris(s['eye'], pupil='big', side=q, glow=s.get('glow', False)), H(3), q, way='x', lid=0.04, deep=0.45, brow=0.3)
        e = r.bone(f'ear{q}', f'{side}_ear', (q * 1.2, 8.8, -1.5), (-6, q * -10, q * 12)); E = coat(main, *s.get('kears', []), seed=61); r.c(e, E, (q * 1.2, 9.6, -1.5), (1.3, 1.8, 0.75)); r.c(e, E, (q * 1.2, 11.3, -1.5), (1.6, 2.0, 0.7)); r.c(e, E, (q * 1.2, 12.5, -1.5), (0.9, 0.6, 0.55)); r.c(e, solid(INNER, base=0.6), (q * 1.2, 11.0, -1.88), (0.85, 2.5, 0.12))
        g = f'{side}_front_leg_r1_' if f'{side}_front_leg_r1_' in r.bones else f'{side}_front_leg_r1'; r.c(g, L, (q * 1.0, 1.5, -1.5), (1.1, 2.4, 1.2)); r.c(g, L, (q * 1.0, 0.35, -1.8), (1.2, 0.7, 1.5)); g = f'{side}_hind_leg_'; r.c(g, L, (q * 1.9, 1.9, 2.0), (1.4, 2.8, 2.8)); r.c(g, L, (q * 1.9, 0.4, 1.3), (1.2, 0.8, 3.2))


GOLDB = R('6a4c1c a07c36 d4b060 f0d694 fcefc8 fffbea'); PEPPER = R('24221e 46423a 6c665a 948d7e bcb5a4 dcd6c8'); HAZEL = R('2c1a10 54341e 80522e a87848 cea474 e8caa2'); OATS = R('8a7a62 c0b092 e6d8bc f8f0de fffcf2')
BROWNE = '180c06 34190a 5c3014 8c5428'; ROSEE = '5a0c18 a41c30 e04458 ff98a0'
RAB = {'rabbit_brown': dict(main=HAZEL, belly=OATS, body=[(low(3.2), OATS)], ears=[(lambda f: f.y - 15.9, INK)], eye=BROWNE, legs=[(low(1.0), OATS)], kbody=[(low(1.6), OATS)]),
       'rabbit_white': dict(main=SNOW, eye=ROSEE), 'rabbit_black': dict(main=INK, puff=PEPPER, belly=PEPPER, eye='2a1408 5c3216 9a5c2c d09858'),
       'rabbit_gold': dict(main=GOLDB, belly=OATS, body=[(low(3.2), OATS)], eye=BROWNE, kbody=[(low(1.6), OATS)]),
       'rabbit_salt': dict(main=PEPPER, belly=OATS, body=[(low(3.2), OATS), (lambda f: f.Y - 7.6, R('16140f 2e2a24 4a453c 6a6458'))], ears=[(lambda f: f.y - 15.4, INK)], eye=BROWNE, kbody=[(low(1.6), OATS)]),
       'rabbit_white_splotched': dict(main=SNOW, body=[(lambda f: spots(3.4, 0.55, 12)(f), INK)], head=[(lambda f: 1.7 - np.hypot(f.Y - 9.9, f.Z + 3.8) + 0.4 - 4 * (f.X < 0.8), INK)], ears=[(lambda f: f.X, INK)], eye=BROWNE, legs=[], kbody=[(lambda f: spots(2.6, 0.55, 12)(f), INK)], khead=[(lambda f: 1.9 - np.hypot(f.Y - 7.3, f.Z + 2.9) - 4 * (f.X < 0.8), INK)], kears=[(lambda f: f.X, INK)]),
       'rabbit_toast': dict(main=INK, belly=SNOW, puff=INK, body=[(lambda f: 1.2 - f.Z - 0.25 * f.Y, SNOW)], head=[(lambda f: np.where(f.Z < -4.4, 1.5 - f.A, 0.9 - f.A + 0.6 * (f.Y > 10.6)), SNOW)], ears=[], legs=[(low(1.5), SNOW)], eye='101c34 24406e 4a78b4 98c0ec', kbody=[(lambda f: 0.2 - f.Z, SNOW)], khead=[(lambda f: np.where(f.Z < -3.7, 1.4 - f.A, 0.8 - f.A), SNOW)]),
       'rabbit_caerbannog': dict(main=SNOW, eye='6a0404 d01410 ff4a28 ffc080', glow=True, head=[(lambda f: 0.3 - np.abs(f.Y - 9.4 + 0.55 * (f.Z + 3.4)) - 3 * (f.X > -1) - 3 * (f.Z < -4.6), R('6a3a40 a4646a cc9094'))], ears=[(lambda f: np.where(f.X > 0, f.y - 16.2, -1), R('6a3a40 a4646a cc9094'))])}
B_ = lambda d: {k + '_baby': v for k, v in d.items()}
ALL = [F('chicken', 'chicken#main', chicken, {k: CHICKS[k] for k in ('chicken_temperate', 'chicken_warm')}), F('cold_chicken', 'cold_chicken#main', chicken, {'chicken_cold': CHICKS['chicken_cold']}), F('chicken_baby', 'chicken_baby#main', chick, B_(CHICKS)),
       F('fox', 'fox#main', fox, FOXES), F('fox_baby', 'fox_baby#main', kit, B_(FOXES)), F('rabbit', 'rabbit#main', rabbit, RAB), F('rabbit_baby', 'rabbit_baby#main', bunny, B_(RAB))]
if __name__ == '__main__': [write(a()) for a in ALL]
