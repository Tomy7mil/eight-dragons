"""Horses, donkeys and mules with their foals, and the two that came back from the dead."""
from wild import *
from skeletons import IVORY, PALE
R = ramp

HOOF = R('16120f 2c2520 463b32 665648 8a7864'); INNER = R('3a2a28 6a4c46 9a746a c8a294'); GUM = R('3a1c1c 6e3a38 a05c58 cc8a84')


def hoof(r, g, s, x, z, L, front):
    H = solid(s.get('hoof', HOOF), base=0.55, streak=(1, 0.6, 0.05)); r.c(g, H, (x, 0.75, z - 0.35), (2.7, 1.5, 3.2)); r.c(g, H, (x, 1.75, z - 0.1), (2.3, 0.7, 2.5))
    F = coat(s['main'], *s.get('legs', []), seed=91, fringe=('d', 1.3), lock=1.3, skip=not s.get('feather')); r.c(g, F, (x, 2.0, z + 0.1), (3.0, 2.6, 3.0))


def horse(r, s):
    """a noble one: a high neck, a dry head, a deep chest, slim legs"""
    main, mane = s['main'], s['mane']; ass = s.get('ass', False); body, head, legs = s.get('body', []), s.get('head', []), s.get('legs', [])
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, grain=3.4, ao=0.34, rim=0.0, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, jag=0.5, **k); L = coat(main, *legs, seed=31, grain=3, ao=0.4, rim=0.02); M = lambda n=0, **k: coat(mane, *s.get('locks', []), seed=41 + n, base=0.55, **k); black = flat('0c0a0c')
    # ---- the trunk: two boxes across each other make a round barrel; plates of muscle at the shoulders and the haunches
    b = 'body'; r.c(b, B(), (0, 15.9, -0.6), (8.4, 9.4, 14.4)); r.c(b, B(1), (0, 15.7, -0.4), (9.7, 6.4, 13.2)); r.c(b, B(2), (0, 16.3, -8.7), (8.2, 8.8, 5.2)); r.c(b, B(3), (0, 17.0, -11.5), (6.0, 5.8, 1.6)); r.c(b, B(4), (0, 20.7, -6.6), (3.4, 1.2, 4.6)); r.c(b, B(5), (0, 16.4, 7.2), (8.4, 8.6, 5.4)); r.c(b, B(6), (0, 17.2, 9.9), (6.4, 6.2, 1.2)); r.c(b, B(7), (0, 20.7, 7.0), (5.4, 0.9, 4.8)); r.c(b, B(8), (0, 11.4, -4.4), (5.4, 1.2, 6.0))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(b, B(9), (q * 1.75, 13.9, -11.6), (3.1, 4.2, 1.6)); r.tilt(b, B(10), (q * 4.3, 19.9, -7.2), (14, 0, q * -2), (-0.6, -7.6, -2.2), (1.2, 8.0, 4.6))
        g = f'{side}_hind_leg'; r.tilt(g, B(11), (q * 3.75, 19.4, 7.6), (-7, 0, 0), (-1.35, -8.8, -3.3), (2.7, 9.0, 6.4)); r.limb(g, L, (q * 3.5, 11.6, 6.3), (q * 3.1, 7.4, 9.0), 2.5, 3.3); r.c(g, L, (q * 3.05, 7.0, 9.1), (2.0, 2.0, 2.3)); r.limb(g, L, (q * 3.0, 7.0, 9.2), (q * 3.0, 2.9, 8.3), 1.6, 1.9); r.c(g, L, (q * 3.0, 2.9, 8.2), (2.1, 1.4, 2.3)); r.limb(g, L, (q * 3.0, 2.9, 8.1), (q * 3.0, 1.5, 7.4), 1.8, 1.9); hoof(r, g, s, q * 3.0, 7.4, L, False)
        g = f'{side}_front_leg'; r.c(g, B(12), (q * 3.4, 11.4, -9.6), (2.9, 4.4, 3.9)); r.c(g, L, (q * 3.1, 8.6, -9.8), (2.2, 3.4, 2.7)); r.c(g, L, (q * 3.0, 6.7, -10.0), (2.3, 1.7, 2.5)); r.c(g, L, (q * 3.0, 4.4, -9.9), (1.6, 3.6, 1.9)); r.c(g, L, (q * 3.0, 2.8, -9.9), (2.1, 1.4, 2.3)); r.limb(g, L, (q * 3.0, 2.8, -10.0), (q * 3.0, 1.5, -10.6), 1.8, 1.9); hoof(r, g, s, q * 3.0, -10.6, L, True)
    # ---- neck and head stand in the frame of the game, that leans forward as a whole
    n = 'head_parts'; r.tilt(n, B(13), (0, 14.4, -10.0), (5, 0, 0), (-2.5, -1.0, -3.5), (5.0, 6.6, 7.0)); r.tilt(n, B(14), (0, 19.0, -10.3), (4, 0, 0), (-2.15, -0.6, -3.1), (4.3, 5.4, 6.2)); r.tilt(n, B(15), (0, 23.0, -10.5), (3, 0, 0), (-1.8, -0.6, -2.7), (3.6, 5.6, 5.4)); r.c(n, B(16), (0, 27.6, -9.4), (3.0, 3.4, 3.6))
    h = 'head'; r.c(h, H(), (0, 28.8, -11.0), (4.3, 4.3, 5.0)); r.c(h, H(1), (0, 31.0, -11.0), (3.0, 0.5, 4.2)); r.c(h, H(2), (0, 28.6, -14.8), (3.2, 3.6, 4.4)); r.c(h, H(3), (0, 30.45, -15.2), (1.9, 0.5, 5.6)); r.c(h, H(4), (0, 28.1, -18.0), (3.3, 3.2, 3.0)); r.c(h, H(5), (0, 27.7, -19.5), (2.8, 2.2, 0.8)); r.c(h, black, (0, 26.55, -17.4), (2.5, 0.35, 4.4))
    j = r.bone('jaw', h, (0, 27.2, -12.4)); r.c(j, H(6), (0, 26.0, -17.0), (2.3, 0.9, 4.6)); r.c(j, H(7), (0, 25.75, -18.8), (1.9, 0.9, 1.3)); r.c(j, solid(GUM, base=0.6), (0, 26.45, -17.2), (1.6, 0.2, 3.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, H(8), (q * 1.75, 27.6, -11.2), (1.3, 4.2, 4.4)); r.c(h, black, (q * 1.55, 28.5, -19.0), (0.5, 0.9, 1.0)); r.c(h, H(9), (q * 1.5, 29.15, -18.7), (0.8, 0.5, 1.7)); eye(r, h, (q * 2.32, 29.5, -12.95), (1.5, 1.25), iris(s.get('eye', '140806 301408 5a2c10 8a5020'), pupil='big', side=q), H(10), q, way='x', lid=0.2, tilt=10, deep=0.5, brow=0.35)
        e = r.bone(f'ear{q}', f'{side}_ear_' if ass else f'{side}_ear', (q * 1.25, 30.9, -9.4) if not ass else tuple(r.at(f'{side}_ear')), (0, 0, 0) if not ass else (-8, q * -18, q * 26)); E = coat(main, *s.get('ears', []), seed=61, soft=0.04); x, y, z = (q * 1.25, 30.9, -9.4) if not ass else r.at(f'{side}_ear')
        k = ((1.4, 1.0, 1.0), (1.3, 1.1, 0.85), (0.9, 0.8, 0.7), (0.45, 0.6, 0.5)) if not ass else ((1.4, 1.2, 1.0), (1.8, 2.4, 0.95), (1.5, 1.8, 0.8), (0.8, 1.2, 0.6)); y0 = y - 0.2
        for w, t, d in k: r.c(e, E, (x, y0 + t / 2, z), (w, t + 0.1, d)); y0 += t
        r.c(e, solid(INNER, base=0.5), (x, y + (1.3 if not ass else 3.0), z - 0.45), (0.8, 1.7 if not ass else 3.8, 0.25))
    # ---- a mane that falls to one side in locks, or stands up short on a donkey
    m = 'mane'
    if ass:
        r.c(m, M(0, fringe=('u', 0.8), lock=1.4), (0, 25.2, -7.1), (1.4, 14.0, 2.4)); r.c(m, M(1, fringe=('u', 0.9), lock=1.2), (0, 31.4, -8.6), (1.3, 1.6, 2.4))
        for i in range(5): r.tilt(m, M(2 + i), (0, 30.4 - 2.7 * i, -6.6), (0, 0, 0), (-0.6, -1.2, 0), (1.2, 2.4, 1.0))
    else:
        r.c(m, M(0, fringe=('s', 0.9), lock=1.8), (0, 24.6, -7.3), (1.7, 14.0, 2.6))
        for i in range(5): r.tilt(m, M(2 + i, fringe=('d', 1.9), lock=1.7), (0.55, 31.0 - 2.7 * i, -7.9), (14, 0, -16 + 1.5 * i), (-0.3, -4.9, -1.9), (0.85, 5.1, 3.5))
        r.tilt(h, M(8), (0, 31.3, -9.8), (0, 0, 0), (-1.1, -0.4, -2.8), (2.2, 0.8, 3.2)); r.tilt(h, M(9, fringe=('d', 1.9), lock=1.2), (0, 31.4, -12.6), (-18, 0, 0), (-1.25, -3.2, -0.5), (2.5, 3.4, 0.8))
    t = 'tail'; T2 = coat(mane, *s.get('locks', []), seed=71, base=0.55, fringe=('d', 2.2), lock=1.5)
    if ass: r.c(t, B(17), (0, 15.0, 8.6), (1.5, 6.4, 1.5)); t2 = r.bone('tail2', t, (0, 12.0, 8.6), (-9, 0, 0)); r.c(t2, B(18), (0, 10.4, 8.6), (1.3, 3.4, 1.3)); r.c(t2, T2, (0, 6.8, 8.6), (2.4, 5.6, 2.4))
    else: r.c(t, M(20), (0, 16.6, 8.5), (1.9, 3.4, 1.9)); r.c(t, M(21), (0, 12.8, 8.8), (2.9, 5.6, 2.7)); t2 = r.bone('tail2', t, (0, 10.6, 8.8), (-9, 0, 0)); r.c(t2, M(22, fringe=('d', 1.6)), (0, 8.4, 8.9), (3.2, 5.2, 2.9)); r.c(t2, T2, (0, 5.0, 8.9), (2.2, 5.0, 2.0))
    if ass: chest(r)


def chest(r, x0=6.5, y0=16.2, z0=5.0):
    """the two boxes that a donkey or a llama carries"""
    r.apart.update(left_chest='on', right_chest='on')
    wood = solid(R('2a180c 4e2e16 7a4c24 a4703a cc9a5a'), 81, streak=(1, 1.9, 0.10), soft=0.05); iron = solid(R('1a1c22 343842 565c68 868e9a c0c8d0'), 82, base=0.5); strap = solid(R('1e0e08 3c2012 60361e 8a5430'), 83); gold = solid(R('6a4410 b07c1c ecc048 fff0a0'), 84, base=0.65)
    for q, side in ((-1, 'right'), (1, 'left')):
        c = f'{side}_chest_'; x = q * x0; P = lambda m, at, size: r.c(c, m, (at[0], at[1] - 16.2 + y0, at[2] - 5.0 + z0), size); P(wood, (x, 16.2, 5), (2.9, 5.8, 7.4)); P(wood, (x, 19.9, 5), (3.1, 1.8, 7.7)); P(iron, (x, 19.0, 5), (3.3, 0.5, 7.9)); P(gold, (x + q * 1.55, 18.7, 5), (0.5, 1.5, 1.4))
        for z in (1.7, 8.3): P(iron, (x, 17.0, z), (3.3, 7.6, 0.7)); P(iron, (x, 20.75, z), (2.8, 0.4, 0.7))
        P(strap, (x - q * 1.6, 20.9, 3.4), (3.6, 0.4, 1.1)); P(strap, (x - q * 1.6, 20.9, 6.6), (3.6, 0.4, 1.1))


_dap = dots(2.1, 77, 0.36)
def dapple(f): return np.minimum(_dap(f), 0.6) - 2.4 * (f.Y > 20.2) - 2 * (f.Y < 11.5)


SNOW = R('70747e a8adb4 d6d9dc f0f1f1 fcfcfa ffffff'); INK = R('070708 101013 1c1c21 2b2b32 40404a 60606c'); BAY = R('2a0e06 521e0c 84381a b05a2c d08650 ecb488'); GOLD = R('4a2c0c 865418 c4882e e8b456 f8d88c fff2c4'); FLAX = R('6e5a38 a8906a d8c49c f2e4c4 fff8e6'); FOXY = R('340e06 681e0a a03c14 cc6026 ea9050 ffc490'); FOXM = R('280a06 501808 80300e aa4c1e d47c44'); STEEL = R('22242a 42464e 686e78 929aa4 bcc4cc e2e8ec'); SMOKE = R('0e0f12 1e2026 343840 50565f 747c88'); LIVER = R('120806 26120c 422218 643a28 885640 b08066'); RAVEN = R('0a090a 141214 221e20 342e30 4c4444')
low = lambda y: (lambda f: y - f.Y); snout = lambda f: np.minimum(-17.2 - f.z, 30.6 - f.y)
MUZ = R('1a1210 34241f 54403a 7c645c a8908a')
COATS = {
    'white': dict(main=SNOW, mane=R('8a8c94 bcbec4 e4e6e8 fafafa ffffff'), nose=(R('4a3e42 7e6c70 b09a9c dcc8c8'), 0.05), sock=(3.4, STEEL, 0.1), hoof=R('3a3228 665a48 94846a c4b292'), eye='14181e 2c3e54 5a7ca0 98bcd8'),
    'creamy': dict(main=GOLD, mane=FLAX, nose=(R('5a3c24 946844 c89a70 ecc8a0'), 0.05), sock=(3.2, SNOW, 0.05)),
    'chestnut': dict(main=FOXY, mane=FOXM, nose=(MUZ, 0.08), sock=(3.0, FOXM)),
    'brown': dict(main=BAY, mane=RAVEN, nose=(RAVEN, 0.1), sock=(8.4, RAVEN, 0.06), tips=RAVEN),
    'black': dict(main=INK, mane=R('0a0a0c 16161a 26262c 3c3c44 565662'), feather=True, eye='1c0c06 40200c 6e3c18 a06a30'),
    'gray': dict(main=STEEL, mane=SMOKE, body=[(dapple, STEEL, 0.13)], kbody=[(lambda f: np.minimum(_kid(f), 0.5) - 2 * (f.Y > 14.4), STEEL, 0.13)], nose=(SMOKE, 0.12), sock=(7.6, SMOKE, 0.08), feather=True),
    'darkbrown': dict(main=LIVER, mane=R('5e4a34 94785a c8aa86 ecd4b2 fff0d8'), nose=(R('0e0806 1e100c 34201a 523831'), 0.1), sock=(3.4, R('0e0806 1e100c 34201a 523831'), 0.1))}
_kid = dots(1.6, 78, 0.36)


def dressed(s, foal=False):
    """a coat as marks, for the body of a horse or for that of a foal"""
    k = 0.72 if foal else 1.0; s = dict(s); s['body'] = s.get('kbody' if foal else 'body', []); q = s.get('nose'); s.setdefault('head', [((lambda f: np.minimum(-11.2 - f.z, 23.6 - f.y)) if foal else snout, *q)] if q else []); q = s.get('sock'); s.setdefault('legs', [(low(q[0] * k), *q[1:])] if q else [])
    if 'tips' in s: s.setdefault('ears', [(lambda f: f.y - (25.9 if foal else 33.0), s['tips'])])
    return s


_big, _few, _ink = dots(1.9, 5, 0.42), dots(2.2, 15, 0.32, 0.6), dots(2.3, 25, 0.42, 0.85)
# what the game paints over a horse: legs, a blaze, patches, a blanket of spots
blaze = lambda f: np.where(f.z < -9.5, 1.0 - f.A - 1.4 * (f.y < 28.4) + 1.6 * (f.z < -17.4) * (f.y < 30.8), -1)
MARKS = {
    'white': dict(body=[], head=[(blaze, SNOW, 0.05)], legs=[(low(6.2), SNOW, 0.05)]),
    'whitefield': dict(body=[(lambda f: spots(6.0, 0.55, 9)(f) - 2 * (f.Y > 20.4), SNOW, 0.05)], head=[(lambda f: blaze(f) + 0.7, SNOW, 0.05)], legs=[(low(7.4), SNOW, 0.05)]),
    'whitedots': dict(body=[(lambda f: _big(f) - 3 * (f.Z < -1), SNOW, 0.05), (lambda f: _few(f) - 3 * (f.Z >= -1), SNOW, 0.05)], head=[(lambda f: blaze(f) - 0.4 - 1.5 * (f.z < -13.5), SNOW, 0.05)], legs=[]),
    'blackdots': dict(body=[(lambda f: np.where(f.Z > -1.5, f.Y - 13.2 + 0.7 * np.sin(f.Z), -1), SNOW, 0.05), (lambda f: _ink(f) - 3 * (f.Z < -2.5), RAVEN, 0.05)], head=[], legs=[(lambda f: _ink(f) - 3 * (f.Z < 0), RAVEN, 0.05)])}
GREYD = R('2e2826 544a44 80746a ab9e90 d2c6b6 ece4d8'); PALEM = R('6a5e54 a09284 d2c6b4 f0e8da fffaf0')
cross = lambda f: np.where(f.Y > 14.5, np.maximum(0.7 - f.A - 3 * (f.Y < 19.5) - 3 * (f.Z < -9), 0.62 - np.abs(f.Z + 6.6)), -1)
DONKEY = dict(ass=True, main=GREYD, mane=R('120e0e 241c1a 3a302c 584a44 7a6a62'), body=[(low(11.9), PALEM, 0.05), (cross, R('120e0e 241c1a 3a302c 584a44'))], head=[(lambda f: -16.6 - f.z, PALEM, 0.05), (lambda f: 1.15 - np.hypot(f.y - 29.5, f.z + 12.3), PALEM, 0.05)], legs=[(stripes('Y', 2.2, 0.35, 5, only=lambda f: 9 - f.Y), R('241c1a 3a302c 584a44 7a6a62')), ], ears=[(lambda f: f.y - 36.3, R('120e0e 241c1a 3a302c 584a44'))])
MULE = dict(ass=True, main=R('1c0e08 38200f 5c3820 86583a ac7e5a d0a884'), mane=RAVEN, body=[(low(11.9), R('5a3c26 8e6644 c09468 e4c096'), 0.05)], head=[(lambda f: -16.8 - f.z, R('5a4a3c 8e7c68 c4b298 ecdcc4'), 0.05), (lambda f: 1.1 - np.hypot(f.y - 29.5, f.z + 12.3), R('5a4a3c 8e7c68 c4b298 ecdcc4'))], legs=[(low(7.0), RAVEN, 0.06)], ears=[(lambda f: f.y - 36.0, RAVEN)])


KDONKEY = dict(DONKEY, kbody=[(low(8.0), PALEM, 0.05), (lambda f: np.where((f.Y > 9) & (f.Z > -7), np.maximum(0.6 - f.A - 3 * (f.Y < 13.4), 0.5 - np.abs(f.Z + 4.4)), -1), R('120e0e 241c1a 3a302c 584a44'))], head=[(lambda f: -10.9 - f.z, PALEM, 0.05), (lambda f: 1.3 - np.hypot(f.y - 22.9, f.z + 7.8), PALEM, 0.05)], legs=[(stripes('Y', 1.8, 0.3, 5, only=lambda f: 6.5 - f.Y), R('241c1a 3a302c 584a44 7a6a62'))], ears=[(lambda f: f.Y - 25.6, R('120e0e 241c1a 3a302c 584a44'))])
KMULE = dict(MULE, kbody=[(low(8.0), R('5a3c26 8e6644 c09468 e4c096'), 0.05)], head=[(lambda f: -11.0 - f.z, R('5a4a3c 8e7c68 c4b298 ecdcc4'), 0.05), (lambda f: 1.25 - np.hypot(f.y - 22.9, f.z + 7.8), R('5a4a3c 8e7c68 c4b298 ecdcc4'))], legs=[(low(5.0), RAVEN, 0.06)], ears=[(lambda f: f.Y - 25.4, RAVEN)])
kblaze = lambda f: np.where(f.z < -7.6, 0.75 - f.A + 1.4 * (f.z < -11.2) * (f.y < 23.6), -1)
_kbig, _kfew, _kink = dots(1.5, 5, 0.42), dots(1.7, 15, 0.32, 0.6), dots(1.7, 25, 0.42, 0.85)
KMARKS = {
    'white': dict(body=[], head=[(kblaze, SNOW, 0.05)], legs=[(low(4.4), SNOW, 0.05)]),
    'whitefield': dict(kbody=[(lambda f: spots(4.6, 0.55, 9)(f) - 2 * (f.Y > 14.8), SNOW, 0.05)], head=[(lambda f: kblaze(f) + 0.5, SNOW, 0.05)], legs=[(low(5.4), SNOW, 0.05)]),
    'whitedots': dict(kbody=[(lambda f: _kbig(f) - 3 * (f.Z < 0), SNOW, 0.05), (lambda f: _kfew(f) - 3 * (f.Z >= 0), SNOW, 0.05)], head=[(lambda f: kblaze(f) - 0.3, SNOW, 0.05)], legs=[]),
    'blackdots': dict(kbody=[(lambda f: np.where(f.Z > -1, f.Y - 9.6 + 0.6 * np.sin(f.Z), -1), SNOW, 0.05), (lambda f: _kink(f) - 3 * (f.Z < -2), RAVEN, 0.05)], head=[], legs=[(lambda f: _kink(f) - 3 * (f.Z < 0), RAVEN, 0.05)])}


def foal(r, s):
    """all legs: a short back, a short face with large eyes, a mane like a brush. The foal of a donkey hangs from other bones, in the same shape"""
    s = dressed(s, True); main, mane = s['main'], s['mane']; ass = 'neck_r1' in r.bones; body, head, legs = s['body'], s['head'], s['legs']; black = flat('0c0a0c')
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, grain=3, ao=0.36, rim=0.0, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, jag=0.4, **k); L = coat(main, *legs, seed=31, grain=3, ao=0.4, rim=0.02); M = lambda n=0, **k: coat(mane, seed=41 + n, **k)
    d = -1.0 if ass else 0.0; b = 'body'; r.c(b, B(), (0, 11.8 + d, 0.2), (6.2, 6.2, 12.0)); r.c(b, B(1), (0, 11.7 + d, 0.3), (7.4, 4.3, 10.8)); r.c(b, B(2), (0, 12.2 + d, -5.5), (6.0, 5.6, 3.4)); r.c(b, B(3), (0, 12.6 + d, -7.2), (4.4, 3.8, 0.9)); r.c(b, B(4), (0, 12.2 + d, 5.6), (6.2, 5.6, 3.4)); r.c(b, B(5), (0, 14.9 + d, 5.4), (3.8, 0.6, 3.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        g = f'{side}_hind_leg'; x = q * 2.35; r.tilt(g, B(11), (q * 2.7, 13.4 + d, 5.7), (-7, 0, 0), (-1.0, -5.4, -2.0), (2.0, 5.5, 4.0)); r.limb(g, L, (x, 8.4 + d, 4.7), (x, 5.2, 6.4), 1.7, 2.3); r.c(g, L, (x, 5.0, 6.5), (1.5, 1.5, 1.7)); r.limb(g, L, (x, 5.0, 6.5), (x, 1.9, 5.8), 1.2, 1.4); r.c(g, L, (x, 1.8, 5.7), (1.7, 1.1, 1.8)); H_ = solid(s.get('hoof', HOOF), base=0.55); r.c(g, H_, (x, 0.6, 5.2), (2.0, 1.2, 2.4))
        g = f'{side}_front_leg'; r.c(g, B(12), (q * 2.55, 8.8 + d, -5.1), (2.0, 3.4, 2.9)); r.c(g, L, (x, 6.4 + d * 0.5, -5.3), (1.6, 3.2, 2.0)); r.c(g, L, (x, 4.7, -5.4), (1.8, 1.3, 1.9)); r.c(g, L, (x, 3.0, -5.4), (1.2, 2.8, 1.4)); r.c(g, L, (x, 1.8, -5.4), (1.7, 1.1, 1.8)); r.c(g, H_, (x, 0.6, -5.8), (2.0, 1.2, 2.4))
    n, dn = ('neck_r1', -1.0) if ass else ('head_parts', 0.0); h, dh, dz = ('head_r1', -1.4, -2.4) if ass else ('head', 0.0, 0.0)
    # marks of the head are written for the foal of a horse
    def seen(m):
        def g(f):
            y, z = f.y, f.z; f.y, f.z = y - dh, z - dz; q = m(f); f.y, f.z = y, z; return q
        g.coat = getattr(m, 'coat', False); return g
    HH = lambda n=0, **k: seen(H(n, **k)); P = lambda bone, mat, c, size, **k: r.c(bone, mat, (c[0], c[1] + dh, c[2] + dz), size, **k)
    r.c(n, B(13), (0, 14.2 + dn, -5.7), (3.8, 5.2, 4.8)); r.c(n, B(14), (0, 18.4 + dn, -5.6), (3.1, 5.4, 4.0)); r.c(n, M(0, fringe=('s', 0.7), lock=1.3), (0, 18.9 + dn, -3.3), (1.4, 9.4, 1.6))
    P(h, HH(), (0, 22.4, -6.7), (4.2, 4.0, 4.6)); P(h, HH(1), (0, 24.5, -6.7), (3.0, 0.5, 3.4)); P(h, HH(2), (0, 22.0, -9.9), (2.9, 3.0, 2.8)); P(h, HH(3), (0, 23.5, -9.8), (1.6, 0.4, 3.0)); P(h, HH(4), (0, 21.6, -12.0), (2.8, 2.5, 2.2)); P(h, black, (0, 20.55, -11.3), (2.0, 0.3, 2.6)); P(h, M(8), (0, 24.7, -5.2), (1.3, 0.8, 1.6)); r.tilt(h, M(9, fringe=('d', 1.0), lock=1.1), (0, 24.8 + dh, -8.2 + dz), (-16, 0, 0), (-0.9, -1.6, -0.4), (1.8, 1.8, 0.6))
    j = r.bone('jaw', h, (0, 21.0 + dh, -8.4 + dz)); P(j, HH(6), (0, 20.05, -11.0), (2.0, 0.8, 3.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        P(h, HH(8), (q * 1.65, 21.4, -7.0), (1.2, 3.2, 3.6)); P(h, black, (q * 1.3, 22.0, -12.5), (0.45, 0.7, 0.8)); eye(r, h, (q * 2.24, 22.8 + dh, -8.35 + dz), (1.7, 1.6), iris(s.get('eye', '140806 301408 5a2c10 8a5020'), pupil='big', side=q), HH(10), q, way='x', lid=0.1, tilt=4, deep=0.45, brow=0.3)
        E = coat(main, *s.get('ears', []), seed=61, soft=0.04)
        if ass:
            e = f'{side}_ear_'; x, y, z = r.at(f'{side}_ear'); e = r.bone(f'ear{q}', e, (x, y, z), (-6, 0, q * 24)); y0 = y - 0.4
            for w, t, dd in ((1.3, 1.0, 0.9), (1.7, 2.0, 0.85), (1.4, 1.5, 0.7), (0.7, 0.9, 0.55)): r.c(e, E, (x, y0 + t / 2, z), (w, t + 0.1, dd)); y0 += t
            r.c(e, solid(INNER, base=0.5), (x, y + 2.2, z - 0.4), (0.8, 3.0, 0.25))
        else:
            e = r.bone(f'ear{q}', f'{side}_ear', (q * 1.9, 24.0, -4.6)); y0 = 23.9
            for w, t, dd in ((1.3, 0.9, 0.95), (1.3, 0.9, 0.8), (0.85, 0.7, 0.65), (0.4, 0.5, 0.45)): r.c(e, E, (q * 1.8, y0 + t / 2, -4.6), (w, t + 0.1, dd)); y0 += t
            r.c(e, solid(INNER, base=0.5), (q * 1.8, 25.1, -5.05), (0.75, 1.4, 0.25))
    t = 'tail_r1' if ass else 'tail'; dy = -1.5 if ass else 0; r.c(t, M(20), (0, 12.5 + dy, 7.8), (1.5, 1.5, 2.8)); r.c(t, M(21, fringe=('s', 1.3), lock=1.2), (0, 12.5 + dy, 11.0), (2.2, 2.2, 4.6))


# ---- the ones that came back
def dead_horse(r, s):
    """rotten, but on its feet: skin that has torn over the ribs and over the teeth, one clouded eye"""
    horse(r, s); bone = sunk(charred(R('2a2a18 5a5838 8e8a5c bcb688 dcd8b0'), seed=5, base=0.55, rough=0.2)); void = flat('0a0c06'); tooth = sunk(ivory(seed=4, dark=0.12)); b = 'body'
    for q, z0, n, y0 in ((1, -3.4, 5, 17.0), (-1, 0.6, 3, 16.2)):
        r.c(b, void, (q * 4.75, y0, z0 + n * 0.85 - 0.8), (0.5, 4.8, n * 1.7 + 0.5))
        for i in range(n): r.tilt(b, bone, (q * 4.85, y0 + 2.6, z0 + i * 1.7), (3 * (i % 2), 0, q * -1.5), (-0.35, -5.3 + 0.9 * (i % 2), -0.45), (0.8, 5.5 - 0.9 * (i % 2), 0.9))
    h = 'head'; r.c(h, void, (1.75, 27.0, -16.8), (0.4, 1.5, 4.4))
    for i in range(5): r.c(h, tooth, (1.86, 27.35, -15.4 - i * 0.78), (0.4, 0.9, 0.55)); r.c('jaw', tooth, (1.3, 26.65, -15.6 - i * 0.7), (0.45, 0.7, 0.5))
    for x, y, z in ((-4.2, 19.4, -8.8), (3.6, 20.8, 4.2), (-3.0, 20.9, 6.0)): r.c(b, coat(R('1a240c 34441a 566a2c 7e9444'), seed=8), (x, y, z), (1.4, 0.8, 1.8))


ROT = R('161c12 2e3a26 4c5c3c 6e8056 96a67a c2cca6'); ROTM = R('0c0e0a 1a1e14 2e3424 48503a 666e54')
DEAD = dict(main=ROT, mane=ROTM, body=[(lambda f: spots(3.2, 0.66, 9)(f), R('1c1a10 3a3420 5c5434 82784e aaa070'))], nose=(R('1a1810 34301e 545036 7c7650'), 0.05), sock=(6.0, R('0e160a 1c2c12 304620 4a6632'), 0.05), eye='8a1c0c d8481c ffa040 ffe08c', feather=True, hoof=R('0c0e0a 1c201a 343a30 545c4c'))
BOLT = ramp('0c3a6a 1c7ad0 64c8ff c4f0ff ffffff')


DREAD = ramp('10161e 243240 445a6c 6e8898 9cb4c0 c8dae2 eef8fc')


def bone_horse(r, s):
    """a skeleton that a bolt of lightning woke: something of it still runs through its bones"""
    IV, light = s.get('bone', IVORY), s.get('light', BOLT); bone = sunk(charred(IV, (light, 7, 0.022, 0.2, 11), seed=3, base=0.6, rough=0.22)); thin = sunk(charred(IV, seed=12, base=0.55, rough=0.22)); void = flat('050507'); lit_ = ember(light, scale=0.8, base=0.72, much=0.4); tooth = sunk(ivory(seed=3, dark=0.14)); H_ = solid(HOOF, base=0.4)
    k = s.get('k', 1.0); y1, z1, z2 = (19.2, -10.4, 9.0) if k == 1 else (13.6, -6.0, 6.4); b = 'body'; w = 3.7 if k == 1 else 2.7; n = 11 if k == 1 else 9
    for i in range(n): z = z1 + (z2 - z1) * i / (n - 1); r.c(b, bone, (0, y1, z), (1.9 * k, 1.8 * k, 1.3 * k)); r.tilt(b, thin, (0, y1 + 0.7 * k, z), (-28, 0, 0), (-0.3 * k, 0, -0.35 * k), (0.6 * k, (2.0 - 0.09 * i) * k, 0.8 * k)); 
    m = 7 if k == 1 else 6
    for i in range(m):
        z = z1 + 1.9 * k + i * 1.85 * k; ww = w * (0.86 + 0.14 * math.sin(i / (m - 1) * math.pi)); dn = (6.0 - 0.35 * abs(i - 1.5)) * k
        for q in (1, -1):
            a = r.tilt(b, thin, (q * 0.7 * k, y1, z), (0, 0, q * 12), (0 if q > 0 else -ww, -0.45 * k, -0.5 * k), (ww, 0.9 * k, 1.0 * k)); c = r.tilt(a, thin, (q * (0.7 * k + ww), y1 + 0.2 * k, z), (4, 0, q * -8), (-0.45 * k, -dn, -0.5 * k), (0.9 * k, dn, 1.0 * k))
            if i < m - 2: r.tilt(c, thin, (q * (0.7 * k + ww), y1 - dn + 0.5 * k, z), (0, 0, q * -4), (-ww * 0.72 if q > 0 else 0, -0.45 * k, -0.45 * k), (ww * 0.72, 0.8 * k, 0.9 * k))
    r.c(b, bone, (0, y1 - 6.9 * k, z1 + 5.0 * k), (1.5 * k, 1.0 * k, 9.5 * k)); r.c(b, lit_, (0, y1 - 3.4 * k, z1 + 4.2 * k), (1.7 * k, 2.3 * k, 1.9 * k), tag='heart')
    for q, side in ((-1, 'right'), (1, 'left')):
        x = q * (3.1 if k == 1 else 2.35); r.tilt(b, bone, (q * 3.1 * k, y1 + 0.9 * k, z1 + 1.6 * k), (16, 0, q * -5), (-0.4 * k, -5.6 * k, -1.5 * k), (0.8 * k, 5.8 * k, 3.0 * k)); r.tilt(b, bone, (q * 0.6 * k, y1 + 0.4 * k, z2 - 2.6 * k), (0, q * 10, q * 14), (0 if q > 0 else -2.9 * k, -0.9 * k, -1.7 * k), (2.9 * k, 1.8 * k, 4.6 * k))
        yh, zh, zf = (16.8, 7.4, -9.8) if k == 1 else (12.2, 5.4, -5.3); K = (10.8, 6.0, 7.0, 9.2, 2.6, 8.2) if k == 1 else (8.0, 4.3, 5.0, 6.5, 1.8, 5.8)
        g = f'{side}_hind_leg'; r.limb(g, bone, (x, yh, zh), (x, K[0], K[1]), 1.5 * k, 1.6 * k); r.c(g, bone, (x, K[0], K[1]), (2.1 * k, 1.9 * k, 2.1 * k)); r.limb(g, bone, (x, K[0], K[1]), (x, K[2], K[3]), 1.3 * k, 1.4 * k); r.c(g, bone, (x, K[2], K[3] + 0.2 * k), (1.8 * k, 1.8 * k, 2.1 * k)); r.limb(g, thin, (x, K[2], K[3]), (x, K[4], K[5]), 1.1 * k, 1.2 * k); r.c(g, bone, (x, K[4], K[5]), (1.7 * k, 1.2 * k, 1.8 * k)); r.c(g, H_, (x, 0.7 * k, K[5] - 0.8 * k), (2.4 * k, 1.4 * k, 2.8 * k))
        g = f'{side}_front_leg'; top = yh - 2.4 * k; r.c(g, bone, (x, (top + 6.7 * k) / 2 + 0.6 * k, zf), (1.4 * k, top - 6.7 * k, 1.5 * k)); r.c(g, bone, (x, top, zf), (2.0 * k, 1.8 * k, 2.2 * k)); r.c(g, bone, (x, 6.7 * k, zf - 0.1), (1.9 * k, 1.7 * k, 2.0 * k)); r.c(g, thin, (x, 4.5 * k, zf), (1.1 * k, 3.4 * k, 1.2 * k)); r.c(g, bone, (x, 2.5 * k, zf), (1.7 * k, 1.2 * k, 1.8 * k)); r.c(g, H_, (x, 0.7 * k, zf - 0.6 * k), (2.4 * k, 1.4 * k, 2.8 * k))
    # neck and skull in the leaning frame
    n = 'head_parts'
    if k == 1: ys, yb, zn, cy, cz = 27.6, 16.4, -9.8, 28.9, -11.0
    else: ys, yb, zn, cy, cz = 21.6, 13.6, -5.4, 22.3, -6.6
    for i in range(6): y = yb + (ys - yb) * i / 5.6; r.tilt(n, bone, (0, y, zn - 0.25 * abs(i - 2.5) * k + 0.6 * k), (0, 0, 0), (-1.0 * k, -0.85 * k, -1.1 * k), (2.0 * k, 1.5 * k, 2.2 * k)); r.tilt(n, thin, (0, y, zn + 1.3 * k), (62, 0, 0), (-0.3 * k, 0, -0.3 * k), (0.6 * k, 1.5 * k, 0.7 * k))
    h = 'head'; P = lambda bn, mat, c, size, **o: r.c(bn, mat, (c[0] * k, cy + c[1] * k, cz + c[2] * k), tuple(v * k for v in size), **o)
    L = 1.0 if k == 1 else 0.72
    P(h, bone, (0, 0.3, 0.2), (3.9, 3.5, 4.6)); P(h, void, (0, -0.4, -2.6), (3.0, 2.2, 1.8)); P(h, bone, (0, 1.2, -4.4 * L), (2.6, 1.5, 6.2 * L)); P(h, bone, (0, 0.6, -7.4 * L), (1.0, 1.0, 1.8)); P(h, void, (0, 0.1, -6.8 * L), (2.0, 1.4, 1.6)); P(h, bone, (0, -0.9, -5.6 * L), (2.7, 1.3, 5.4 * L)); P(h, bone, (0, -0.8, -8.6 * L), (2.5, 1.5, 1.3))
    j = r.bone('jaw', h, (0, cy - 1.2 * k, cz - 0.6 * k)); P(j, bone, (0, -3.0, -5.0 * L), (1.9, 0.9, 7.0 * L)); P(j, tooth, (0, -2.4, -8.0 * L), (1.7, 0.8, 0.6))
    for q in (1, -1):
        P(h, void, (q * 1.75, 0.5, -1.7), (0.7, 1.9, 2.0)); P(h, lit_, (q * 1.95, 0.45, -1.75), (0.5, 0.8, 0.9), tag='eyes'); P(h, bone, (q * 1.75, 1.75, -1.8), (0.9, 0.8, 2.8)); P(h, bone, (q * 1.8, -0.7, -1.9), (0.8, 0.8, 2.6)); P(h, bone, (q * 1.7, -1.5, 0.6), (0.7, 2.6, 1.9)); P(j, bone, (q * 1.35, -2.1, -0.4), (0.8, 2.6, 2.4)); P(h, bone, (q * 1.1, 2.4, 1.8), (0.8, 1.3, 0.8))
        for i in range(5): P(h, tooth, (q * 1.15, -1.75, (-3.6 - i * 0.85) * L), (0.55, 0.8, 0.6 * L)); P(j, tooth, (q * 0.8, -2.4, (-3.8 - i * 0.85) * L), (0.45, 0.6, 0.55 * L))
    P(h, tooth, (0, -1.75, -8.9 * L), (1.8, 0.7, 0.6))
    # what is left of the mane, and the bones of the tail
    rag = coat(R('14141a 26262e 40404a 60606c'), seed=9, fringe=('s', 1.6), lock=1.2)
    if k == 1:
        for i in range(4): r.tilt('mane', rag, (0, 28.6 - 3.1 * i, -7.8), (-10, 0, 0), (-0.25, -1.2, 0), (0.5, 2.2, 2.8))
        t = 'tail'; [r.tilt(t, bone if i % 2 else thin, (0, 17.4 - 1.6 * i, 8.2), (0, 0, 0), (-0.55, -1.3, -0.55), (1.1 - 0.08 * i, 1.35, 1.1 - 0.08 * i)) for i in range(6)]; r.tilt(t, coat(R('14141a 26262e 40404a 60606c'), seed=10, fringe=('d', 2.4), lock=1.0), (0, 9.4, 8.2), (0, 0, 0), (-0.9, -4.6, -0.3), (1.8, 5.0, 0.6))
    else: [r.c('tail', bone if i % 2 else thin, (0, 12.5, 7.4 + 1.1 * i), (0.85, 0.85, 0.95)) for i in range(6)]


def skins(b='', undress=dressed):
    m = KMARKS if b else MARKS; fit = (lambda s: s) if b else dressed
    return {**{f'horse_{n}{b}': fit(s) for n, s in COATS.items()}, **{f'horse_markings_{n}{b}': dict(fit(dict(COATS['black'], feather=True)), only=True, **q) for n, q in m.items()}}


F = lambda body, layer, make, sk, tags=(): (lambda **k: family(body, layer, make, sk, **k))
ALL = [F('horse', 'horse#main', horse, skins()), F('horse_baby', 'horse_baby#main', foal, skins('_baby')), F('donkey', 'donkey#main', horse, {'donkey': DONKEY}), F('mule', 'mule#main', horse, {'mule': MULE}), F('zombie_horse', 'zombie_horse#main', dead_horse, {'horse_zombie': dressed(DEAD)}), F('zombie_horse_baby', 'zombie_horse_baby#main', foal, {'horse_zombie_baby': DEAD}),
       F('donkey_baby', 'donkey_baby#main', foal, {'donkey_baby': KDONKEY}), F('mule_baby', 'mule_baby#main', foal, {'mule_baby': KMULE}), F('skeleton_horse', 'skeleton_horse#main', bone_horse, {'horse_skeleton': {}, 'dread_horse': dict(bone=DREAD, light=ramp('0a3a7a 1c8ae0 5ce0ff c8fbff ffffff'))}), F('skeleton_horse_baby', 'skeleton_horse_baby#main', bone_horse, {'horse_skeleton_baby': dict(k=0.72)})]
if __name__ == '__main__': [write(a(), tags=('eyes', 'heart') if i > 7 else ()) for i, a in enumerate(ALL)]
