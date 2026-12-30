"""Cows of three climates and the ones that grow mushrooms, with their calves."""
from wild import *
R = ramp

HOOF = R('14100e 282220 40382f 5e5346 807260'); INNER = R('5a3834 96645c c8948a ecc4b8'); PINK = R('5e3438 9c6268 d09a9a f0c8c4 ffe4de'); GUM = R('3a1c1c 6e3a38 a05c58 cc8a84')
IVO = [R('4a3e30 8a7a60 c4b490 e6dab8 f8f0d8'), R('5a4c3a 9a8868 d0c09a eee2c0'), R('1e1814 3a302a 5a4c40 7e6e5c')]
WHITE = R('6e6a6e a6a2a2 d6d2ce f0eeea fcfbf8 ffffff'); NIGHT = R('0e0c0e 1c181a 2c2628 40383a 5a5050 7a6e6c'); RED = R('2c0a08 561610 84261a ae3c28 d0603e eb9068'); GINGER = R('3c1606 742c0a ac4c12 d87a24 f0a648 fcd088'); SAND = R('5a4632 947650 c8a878 e6cea4 f6e8cc')


def mushroom(r, bone, at, tall, wide, cap, dotted, tilt=(0, 0, 0), seed=1):
    x, y, z = at; stem = solid(R('5a4e40 9a8c76 ccbfa4 ece2cc fcf6e6'), seed); gill = solid(R('4a3a30 80685a b09684 d6c0ac'), seed + 1)
    def capm(f):
        rgb = lit(f, 0.55 + 0.1 * (noise(f.W, 1.5, seed) - 0.5), cap, 0.4)
        if dotted: on = (dots(1.9, seed + 3, 0.36, 0.9)(f) > 0) & (f.side != 'd'); rgb = np.where(on[..., None], lit(f, 0.7, R('8a8080 c8c0bc f0ece6 ffffff'), 0.3), rgb)
        return rgb, np.full(f.u.shape, 255.0), None
    b = r.tilt(bone, stem, at, tilt, (-wide * 0.17, -0.4, -wide * 0.17), (wide * 0.34, tall + 0.4, wide * 0.34)); r.c(b, gill, (x, y + tall, z), (wide * 0.8, 0.4, wide * 0.8)); r.c(b, capm, (x, y + tall + wide * 0.17, z), (wide, wide * 0.3, wide)); r.c(b, capm, (x, y + tall + wide * 0.42, z), (wide * 0.66, wide * 0.24, wide * 0.66))


def cow(r, s):
    """broad and calm: hip bones, a deep chest, a wet muzzle, eyes at the sides of a long face"""
    main = s['main']; kind = s['kind']; cold, warm, moss = kind == 'cold', kind == 'warm', kind == 'moss'; body, head, legs = s.get('body', []), s.get('head', []), s.get('legs', [])
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, grain=3.6, ao=0.42, rim=0.02, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, ao=0.45, **k); L = coat(main, *legs, seed=31, grain=3, ao=0.45); black = flat('100c0c'); b = 'body_'; hoof = solid(s.get('hoof', HOOF), base=0.5)
    r.c(b, B(), (0, 17.0, 0.9), (10.2, 9.6, 16.0)); r.c(b, B(1), (0, 16.3, 1.6), (11.8, 6.6, 12.4)); r.c(b, B(2), (0, 17.3, -5.2), (10.4, 9.4, 5.2)); r.c(b, B(3), (0, 13.8, -7.3), (5.0, 4.6, 3.0)); r.c(b, B(4), (0, 21.9, 1.4), (2.0, 0.7, 14.0)); r.c(b, B(5), (0, 17.7, 9.4), (8.4, 7.4, 1.6)); r.tilt(b, B(6), (0, 18.8, -6.8), (-6, 0, 0), (-3.0, -3.4, -2.6), (6.0, 6.6, 4.0))
    r.c(b, solid(PINK, base=0.6), (0, 11.7, 6.2), (4.2, 1.7, 4.0)); [r.c(b, solid(PINK, base=0.5), (q * 1.1, 10.6, 6.2 + z), (0.6, 0.8, 0.6)) for q in (1, -1) for z in (-1.0, 1.0)]
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(b, B(7), (q * 3.5, 21.3, 6.6), (2.4, 1.5, 2.6)); r.tilt(b, B(8), (q * 4.95, 20.8, -4.6), (10, 0, 0), (-0.6, -7.8, -2.2), (1.2, 8.0, 4.4))
        g = f'{side}_front_leg'; x = q * 3.9; r.c(g, L, (x, 9.9, -4.8), (3.5, 5.8, 3.8)); r.c(g, L, (x, 6.2, -4.9), (3.0, 2.0, 3.1)); r.c(g, L, (x, 3.8, -4.8), (2.4, 3.6, 2.6)); [r.c(g, hoof, (x + i * 0.76, 0.95, -5.2), (1.4, 1.9, 3.3)) for i in (1, -1)]
        g = f'{side}_hind_leg'; r.tilt(g, B(9), (q * 4.25, 19.0, 7.4), (-6, 0, 0), (-1.6, -8.6, -3.2), (3.2, 8.8, 6.0)); r.limb(g, L, (x, 11.0, 6.4), (x, 6.6, 8.3), 2.8, 3.3); r.limb(g, L, (x, 6.6, 8.4), (x, 2.1, 7.4), 2.2, 2.5); r.c(g, L, (x, 6.3, 8.5), (2.5, 1.8, 2.7)); [r.c(g, hoof, (x + i * 0.76, 0.95, 6.9), (1.4, 1.9, 3.3)) for i in (1, -1)]
        if cold: r.lock(g, L, (x, 6.4, 7.3), (-4, 0, 0), 4.0, 3.2, 3.4, along='x'); r.lock(f'{side}_front_leg', L, (x, 7.6, -4.9), (0, 0, 0), 5.0, 3.4, 3.4, along='x')
    t = r.bone('tail2', b, (0, 20.6, 10.2), (6, 0, 0)); r.c(t, B(10), (0, 16.8, 10.5), (1.0, 7.4, 1.0)); r.lock(t, coat(s.get('tuft', NIGHT), seed=44), (0, 13.2, 10.5), (0, 0, 0), 4.0, 1.8 if not cold else 2.6, 1.6 if not cold else 2.0, along='x')
    # ---- the head
    h = 'head'; r.c(h, H(), (0, 20.7, -9.9), (6.2, 6.2, 5.0)); r.c(h, H(1), (0, 24.0, -9.7), (4.4, 0.9, 3.2)); r.c(h, H(2), (0, 19.8, -13.0), (4.8, 5.0, 3.4)); r.c(h, H(3), (0, 22.0, -12.4), (3.4, 1.0, 3.2)); r.c(h, H(4), (0, 18.0, -15.2), (5.4, 3.4, 2.2)); N = solid(s.get('nose', NOSE), base=0.62, soft=0.04); r.c(h, N, (0, 18.7, -16.45), (4.4, 2.1, 0.7)); r.c(h, black, (0, 16.35, -14.6), (4.2, 0.35, 3.0))
    j = r.bone('jaw', h, (0, 17.0, -10.8)); r.c(j, H(5), (0, 15.8, -13.8), (4.0, 1.1, 4.8)); r.c(j, solid(GUM, base=0.65), (0, 16.4, -14.4), (2.4, 0.25, 3.4))
    for q in (1, -1):
        r.c(h, black, (q * 1.3, 18.75, -16.86), (0.95, 0.8, 0.12)); r.c(h, H(6), (q * 2.75, 18.8, -10.8), (1.2, 4.0, 4.2)); eye(r, h, (q * 3.36, 21.35, -11.95), (2.1, 1.7), iris('2a1408 5c3216 9a5c2c d09858', pupil='big', side=q, white='ddd4c8'), H(7), q, way='x', lid=0.16, tilt=6, deep=0.7, brow=0.4)
        e = r.bone(f'ear{q}', h, (q * 3.0, 22.3, -8.6), (0, q * -14, q * (18 if warm else 6))); E = coat(main, *s.get('ears', head), seed=61); r.c(e, E, (q * 4.2, 22.2, -8.6), (2.6, 1.7, 1.0)); r.c(e, E, (q * 6.0, 22.1, -8.6), (1.4, 1.2, 0.8)); r.c(e, solid(INNER, base=0.55), (q * 4.6, 22.1, -9.12), (2.2, 0.9, 0.2))
        if warm: r.curl(h, (q * 2.4, 24.0, -9.6), [(12, q * 84, 0), (24, 0, 0), (38, 0, 0), (26, 0, 0)], [3.0, 2.8, 2.6, 1.8], [2.1, 1.8, 1.4, 0.8], IVO, f'horn{q}_')
        elif cold: r.curl(h, (q * 2.2, 23.6, -9.4), [(-4, q * 98, 0), (4, 0, 0), (44, 0, 0), (24, 0, 0)], [2.6, 2.8, 2.2, 1.6], [1.7, 1.5, 1.2, 0.7], IVO, f'horn{q}_')
        else: r.curl(h, (q * 2.0, 24.1, -9.6), [(26, q * 78, 0), (34, 0, 0), (28, 0, 0)], [1.5, 1.3, 0.9], [1.3, 1.05, 0.65], IVO, f'horn{q}_')
    if warm:
        r.c(b, B(11), (0, 22.4, -4.6), (4.2, 2.0, 5.0)); r.c(b, B(12), (0, 23.6, -4.4), (2.8, 1.0, 3.2)); r.c(b, B(13), (0, 13.2, -9.0), (1.2, 4.6, 3.0)); r.c(b, B(14), (0, 15.4, -10.2), (1.1, 3.6, 2.0))
    if cold:
        # a long coat in a few large locks, and one over the eyes
        r.lock(h, H(10), (0, 24.5, -11.8), (-46, 0, 0), 4.2, 2.6, 0.9, along='x'); [r.lock(h, H(11 + q), (q * 2.35, 24.4, -12.7), (-10, 0, q * -9), 4.4, 1.7, 0.8, along='x') for q in (1, -1)]
        for q in (1, -1):
            for i, (z, L_) in enumerate(((-5.6, 6.4), (-1.2, 6.0), (3.2, 6.0), (7.4, 5.4))): r.lock(b, B(20 + i), (q * 5.45, 15.0, z), (0, 0, q * -5), L_, 4.3, 0.9)
            r.lock(b, B(25), (q * 1.6, 16.2, -9.2), (4, 0, q * -4), 6.0, 2.9, 1.0, along='x'); r.lock(h, H(14), (q * 3.0, 18.4, -10.4), (0, 0, q * -8), 4.0, 2.8, 0.8)
    if moss:
        c = s['cap']; k = s['kind2'] == 'red'
        for i, (x, y, z, t_, w, a) in enumerate(((2.6, 21.6, 0.4, 2.6, 4.8, (6, 0, -8)), (-2.8, 21.6, 4.6, 2.0, 3.8, (4, 0, 12)), (-1.6, 21.7, -2.2, 1.4, 2.8, (0, 0, 6)), (2.8, 21.5, 6.6, 1.2, 2.4, (0, 0, -10)), (0.6, 21.9, 4.0, 0.9, 1.9, (0, 0, 0)))): mushroom(r, b, (x, y, z), t_, w, c, k, a, 60 + i)
        mushroom(r, h, (0.6, 24.2, -9.6), 1.7, 3.6, c, k, (4, 0, -6), 70); mushroom(r, h, (-1.3, 24.1, -10.8), 0.8, 1.7, c, k, (-10, 0, 10), 71)
        for i, (q, y, z) in enumerate(((1, 17.6, 3.6), (-1, 18.4, -1.4))): mushroom(r, b, (q * 5.6, y, z), 0.9, 2.3, c, k, (0, 0, q * 52), 75 + i)


def calf(r, s):
    main = s['main']; kind = s['kind']; cold, warm, moss = kind == 'cold', kind == 'warm', kind == 'moss'; body, head, legs = s.get('kbody', s.get('body', [])), s.get('khead', []), s.get('klegs', [])
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, grain=3, ao=0.42, rim=0.02, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, ao=0.45, **k); L = coat(main, *legs, seed=31, ao=0.45); black = flat('100c0c'); b = 'body'; hoof = solid(s.get('hoof', HOOF), base=0.5)
    r.c(b, B(), (0, 9.1, 0.2), (7.0, 5.8, 11.4)); r.c(b, B(1), (0, 8.8, 0.6), (7.9, 4.0, 9.0)); r.c(b, B(2), (0, 9.4, -4.2), (7.2, 5.6, 3.2)); r.c(b, B(3), (0, 9.8, 5.9), (5.6, 4.4, 0.9)); r.c(b, B(4), (0, 12.0, 1.2), (1.6, 0.5, 8.6)); r.c(b, B(5), (0, 10.4, -5.6), (4.4, 4.0, 1.6))
    for q, side in ((-1, 'right'), (1, 'left')):
        for g, z in ((f'{side}_front_leg', -3.5), (f'{side}_hind_leg', 3.5)): x = q * 2.45; r.c(g, L, (x, 5.0, z), (2.6, 3.6, 2.8)); r.c(g, L, (x, 3.0, z), (2.2, 1.6, 2.3)); r.c(g, L, (x, 1.9, z), (1.8, 1.6, 1.9)); [r.c(g, hoof, (x + i * 0.56, 0.6, z - 0.2), (1.05, 1.2, 2.3)) for i in (1, -1)]
    t = r.bone('tail2', b, (0, 11.2, 6.3), (8, 0, 0)); r.c(t, B(10), (0, 9.4, 6.5), (0.8, 3.6, 0.8)); r.c(t, coat(s.get('tuft', NIGHT), seed=44), (0, 7.0, 6.5), (1.3, 1.8, 1.2))
    h = 'head'; r.c(h, H(), (0, 12.2, -7.0), (5.8, 5.6, 4.0)); r.c(h, H(1), (0, 15.15, -6.9), (4.2, 0.7, 2.8)); r.c(h, H(2), (0, 11.2, -9.5), (4.4, 4.2, 1.8)); r.c(h, H(4), (0, 10.4, -10.8), (4.2, 2.6, 1.6)); r.c(h, solid(s.get('nose', NOSE), base=0.62, soft=0.04), (0, 11.0, -11.7), (3.2, 1.5, 0.5)); r.c(h, black, (0, 9.2, -10.4), (3.0, 0.3, 2.0)); j = r.bone('jaw', h, (0, 9.8, -7.8)); r.c(j, H(5), (0, 8.75, -9.8), (3.0, 0.8, 3.2))
    for q in (1, -1):
        r.c(h, black, (q * 0.95, 11.05, -12.0), (0.7, 0.6, 0.1)); eye(r, h, (q * 3.08, 12.6, -8.45), (2.0, 1.8), iris('2a1408 5c3216 9a5c2c d09858', pupil='big', side=q, white='ddd4c8'), H(7), q, way='x', lid=0.12, tilt=4, deep=0.55, brow=0.4)
        e = r.bone(f'ear{q}', h, (q * 2.8, 13.6, -6.0), (0, q * -14, q * (24 if warm else 14))); E = coat(main, *s.get('kears', head), seed=61); r.c(e, E, (q * 3.9, 13.5, -6.0), (2.4, 1.6, 0.9)); r.c(e, E, (q * 5.5, 13.4, -6.0), (1.2, 1.1, 0.7)); r.c(e, solid(INNER, base=0.55), (q * 4.2, 13.4, -6.48), (2.0, 0.9, 0.2)); r.c(h, solid(IVO[0], base=0.6), (q * 1.9, 15.5, -6.6), (1.0, 0.9, 1.0))
        if warm: r.c(h, solid(IVO[1], base=0.6), (q * 2.2, 16.1, -6.6), (0.7, 0.8, 0.7))
        if cold: r.lock(b, B(20), (q * 3.7, 8.2, -2.4), (0, 0, q * -5), 3.4, 3.8, 0.8); r.lock(b, B(21), (q * 3.7, 8.2, 2.2), (0, 0, q * -5), 3.4, 3.8, 0.8); r.lock(h, H(12), (q * 1.4, 15.3, -9.0), (-12, 0, q * -6), 2.8, 1.8, 0.7, along='x')
    if cold: r.lock(h, H(13), (0, 15.4, -9.2), (-14, 0, 0), 3.4, 1.8, 0.8, along='x'); r.lock(b, B(22), (0, 9.4, -6.2), (0, 0, 0), 4.0, 3.6, 0.9, along='x')
    if warm: r.c(b, B(23), (0, 12.6, -3.2), (3.0, 1.0, 3.2))
    if moss: c = s['cap']; k = s['kind2'] == 'red'; mushroom(r, h, (0.3, 15.3, -6.8), 0.9, 2.6, c, k, (0, 0, -6), 70); mushroom(r, b, (1.4, 11.9, 1.6), 0.8, 2.2, c, k, (0, 0, -8), 60); mushroom(r, b, (-1.6, 11.9, 3.6), 0.5, 1.5, c, k, (0, 0, 10), 61)


NOSE = R('2a1a1c 58383c 96686a c89a98 e8c6c0')
blaze = lambda f: np.where(f.Z < -10.5, np.where(f.Y > 19.4, 1.1 - f.A, 1.5), 0.9 - f.A - 2 * (f.Y < 23))
patch = spots(6.2, 0.56, 5); kpatch = spots(4.6, 0.56, 8)
low = lambda y: (lambda f: y - f.Y)
HOL = dict(kind='short', main=NIGHT, body=[(patch, WHITE), (low(13.4), WHITE)], head=[(blaze, WHITE)], ears=[], legs=[(low(6.4), WHITE)], nose=NOSE, tuft=WHITE, kbody=[(kpatch, WHITE), (low(7.6), WHITE)], khead=[(lambda f: np.where(f.Y > 11, 0.9 - f.A, 1) - 3 * (f.Z > -8.8), WHITE)], kears=[], klegs=[(low(3.2), WHITE)])
WARM = dict(kind='warm', main=RED, body=[(low(13.2), SAND)], head=[(lambda f: np.where(f.Z < -13.6, 19.0 - f.Y, -1), SAND), (lambda f: np.where((f.Z < -10) & (f.A > 2.4), 1.35 - np.hypot(f.Y - 21.4, f.Z + 11.3), -1), SAND)], ears=[], legs=[(low(5.2), SAND)], nose=R('1a1010 3a2424 5e3c3a 8a5e58 b88a80'), tuft=NIGHT, kbody=[(low(7.4), SAND)], khead=[(lambda f: np.where(f.Z < -9.6, 11.6 - f.Y, -1), SAND)], kears=[], klegs=[(low(2.6), SAND)])
COLD = dict(kind='cold', main=GINGER, body=[(low(11.6), GINGER, 0.13), (lambda f: f.Y - 20.6, GINGER, -0.14)], head=[(lambda f: 1.7 - f.A - 3 * (f.Y < 23.2), GINGER, 0.1)], ears=[], legs=[(low(4.4), GINGER, 0.12)], kbody=[(low(7.4), GINGER, 0.13)], nose=PINK, tuft=GINGER)
AMAN = R('3c0406 78080c b4141a dc2c28 f25a44 ff9a7c'); CAPB = R('2a160c 543018 855028 b07a42 d6a66a'); CAPR = R('4a0408 900c12 cc1e1c ee4634 ff8a68'); BRO = R('241812 4a3426 745440 9c7a5e c2a284 e2cab0')
MRED = dict(kind='moss', kind2='red', main=AMAN, cap=CAPR, body=[(dots(5.2, 7, 0.36, 0.9), WHITE), (low(13.0), WHITE)], head=[(lambda f: np.where(f.Z < -14, 17.8 - f.Y, 0.8 - f.A - 3 * (f.Z > -11)), WHITE)], ears=[], legs=[(low(5.4), WHITE)], nose=R('2a2224 565052 8c8688 c0babc'), tuft=WHITE, kbody=[(dots(3.8, 7, 0.36, 0.9), WHITE)], khead=[(lambda f: np.where(f.Z < -9.8, 11.4 - f.Y, -1), WHITE)], kears=[], klegs=[(low(2.6), WHITE)])
MBRO = dict(MRED, kind2='brown', main=BRO, cap=CAPB, body=[(dots(5.2, 7, 0.36, 0.9), SAND), (low(13.0), SAND)], head=[(lambda f: np.where(f.Z < -14, 17.8 - f.Y, 0.8 - f.A - 3 * (f.Z > -11)), SAND)], legs=[(low(5.4), SAND)], tuft=SAND, kbody=[(dots(3.8, 7, 0.36, 0.9), SAND)], khead=[(lambda f: np.where(f.Z < -9.8, 11.4 - f.Y, -1), SAND)], klegs=[(low(2.6), SAND)])
F = lambda body, layer, make, sk: (lambda **k: family(body, layer, make, sk, **k))
ALL = [F('cow', 'cow#main', cow, {'cow_temperate': HOL}), F('warm_cow', 'warm_cow#main', cow, {'cow_warm': WARM}), F('cold_cow', 'cold_cow#main', cow, {'cow_cold': COLD}), F('mooshroom', 'mooshroom#main', cow, {'mooshroom_red': MRED, 'mooshroom_brown': MBRO}),
       F('cow_baby', 'cow_baby#main', calf, {'cow_temperate_baby': HOL}), F('warm_cow_baby', 'warm_cow_baby#main', calf, {'cow_warm_baby': WARM}), F('cold_cow_baby', 'cold_cow_baby#main', calf, {'cow_cold_baby': COLD}), F('mooshroom_baby', 'mooshroom_baby#main', calf, {'mooshroom_red_baby': MRED, 'mooshroom_brown_baby': MBRO})]
if __name__ == '__main__': [write(a()) for a in ALL]
