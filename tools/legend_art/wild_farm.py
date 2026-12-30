"""Pigs, sheep and goats with their young."""
from wild import *
from wild_cow import HOOF, INNER, GUM, WHITE, NIGHT, SAND, low, F
R = ramp

ROSE = R('5e2a30 9a5058 cc7c80 eaa6a4 f8ccc6 ffeae4'); SNOUT = R('6a2e38 a8545e d88088 f0a8a8 fccfca'); DUROC = R('2e0e06 5c2010 8c3a1a b45c2c d48850 f0b888'); CURL = R('4e3c22 86693e ba9a62 dcc290 f2e0b8 fff6dc'); SOOT = R('1c1210 36241e 58403a 7c6058 a08678'); MUD = R('2a1a10 4a3220 6a4c32 8e6c4a'); BLACK = flat('0e0a0a')


def pig(r, s):
    """a barrel on short legs, a snout that never rests, ears that fall over its eyes, a tail like a spring"""
    main = s['main']; warm, cold = s.get('kind') == 'warm', s.get('kind') == 'cold'; big = r.name == 'cold_pig'; body, head, legs = s.get('body', []), s.get('head', []), s.get('legs', []); b = 'body_'; h = 'head'; hoof = solid(s.get('hoof', HOOF), base=0.55); nose = solid(s['nose'], base=0.62, soft=0.04)
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, grain=3.4, ao=0.42, rim=0.02, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, ao=0.42, **k); L = coat(main, *legs, seed=31, ao=0.45)
    r.c(b, B(), (0, 10.3, 0.3), (9.0, 7.6, 14.8)); r.c(b, B(1), (0, 10.0, 0.5), (10.2, 5.2, 12.4)); r.c(b, B(2), (0, 14.2, 0.9), (5.6, 0.9, 10.4)); r.c(b, B(3), (0, 10.5, 7.6), (7.8, 6.6, 1.6)); r.c(b, B(4), (0, 10.8, -5.8), (9.4, 7.2, 3.6)); r.c(b, B(5), (0, 6.4, 0.6), (6.4, 0.8, 11.0))
    t = r.bone('tail2', b, (0, 12.4, 8.4)); [r.c(t, L, c, z) for c, z in (((0, 12.4, 8.9), (0.8, 0.8, 1.2)), ((0.5, 12.6, 9.6), (1.7, 0.7, 0.7)), ((1.1, 13.3, 9.7), (0.7, 1.4, 0.7)), ((0.3, 13.8, 9.8), (1.5, 0.7, 0.7)), ((-0.2, 13.2, 10.2), (0.7, 1.0, 0.6)))]
    for q, side in ((-1, 'right'), (1, 'left')):
        x = q * 3.0; g = f'{side}_hind_leg'; r.tilt(g, B(6), (q * 3.95, 12.0, 6.6), (-5, 0, 0), (-1.0, -7.0, -2.5), (2.0, 7.2, 5.0)); r.c(g, L, (x, 4.8, 6.9), (3.4, 2.8, 3.7)); r.c(g, L, (x, 2.9, 7.2), (2.6, 2.4, 2.8))
        w = f'{side}_front_leg'; r.c(w, L, (x, 5.2, -5.0), (3.4, 3.6, 3.7)); r.c(w, L, (x, 2.9, -5.0), (2.6, 2.4, 2.8))
        for bone, z in ((g, 6.9), (w, -5.3)): [r.c(bone, hoof, (x + i * 0.72, 0.75, z), (1.3, 1.5, 2.7)) for i in (1, -1)]
    r.c(h, H(), (0, 12.4, -9.4), (7.2, 6.8, 6.0)); r.c(h, H(1), (0, 16.0, -9.2), (5.2, 0.7, 4.2)); r.c(h, H(2), (0, 11.0, -12.8), (4.6, 4.4, 2.2)); r.c(h, H(3), (0, 13.6, -13.0), (2.6, 0.9, 1.6)); r.c(h, H(4), (0, 10.8, -14.4), (3.8, 3.1, 1.6)); r.c(h, nose, (0, 10.9, -15.4), (4.5, 3.6, 0.7)); r.c(h, BLACK, (0, 8.95, -13.0), (3.4, 0.35, 2.6))
    j = r.bone('jaw', h, (0, 9.4, -9.8)); r.c(j, H(5), (0, 8.45, -12.0), (3.8, 0.9, 4.2)); r.c(j, solid(GUM, base=0.65), (0, 8.92, -12.6), (2.0, 0.2, 2.6))
    for q in (1, -1):
        r.c(h, BLACK, (q * 1.0, 10.95, -15.76), (0.85, 1.2, 0.1)); r.c(h, H(6), (q * 3.15, 9.9, -10.6), (1.5, 3.4, 3.8)); eye(r, h, (q * 2.85, 13.25, -12.55), (1.6, 1.5), iris(s.get('eye', '1a0c06 3a2010 6e4020 b07a44'), side=q, pupil='big', white='f2e8e2'), H(7), q, lid=0.1, tilt=4, deep=0.45, brow=0.4)
        e = r.bone(f'ear{q}', h, (q * 2.6, 15.6, -9.6), (-14, q * -16, q * 26)); E = coat(main, *s.get('ears', head), seed=61); r.c(e, E, (q * 2.6, 16.6, -9.6), (2.7, 2.1, 0.9)); f = r.bone(f'fold{q}', e, (q * 2.6, 17.4, -9.6), (118, 0, 0)); r.c(f, E, (q * 2.6, 18.4, -9.6), (2.5, 2.4, 0.7)); r.c(f, E, (q * 2.6, 19.9, -9.6), (1.4, 0.9, 0.6)); r.c(f, solid(s['nose'], base=0.6), (q * 2.6, 18.5, -9.16), (1.6, 2.0, 0.2))
        if not big: r.tilt(h, solid(R('6a5a44 b4a486 e8dcc0 fffaea'), base=0.7), (q * 1.9, 9.7, -13.9), (-16, 0, q * 26), (-0.3, 0, -0.3), (0.6, 1.8, 0.6)) if warm else r.tilt(h, coat(main, skip=True), (q * 1.9, 9.7, -13.9), (-16, 0, q * 26), (-0.3, 0, -0.3), (0.6, 1.8, 0.6))
    if not big: M = coat(SOOT, seed=70, skip=not warm); r.c(b, M, (0, 14.9, -3.4), (1.3, 1.0, 5.4)); r.c(b, M, (0, 14.8, 1.6), (1.0, 0.8, 4.0)); r.c(h, M, (0, 16.6, -9.0), (1.5, 1.2, 3.4))
    if big:
        for q in (1, -1):
            for i, (z, L_) in enumerate(((-5.4, 6.2), (-1.4, 5.6), (2.6, 5.6), (6.6, 6.0))): r.lock(b, B(20 + i), (q * 4.7, 10.6 + 0.4 * (i % 2), z), (0, 0, q * -7), L_, 3.9, 0.9)
            r.lock(h, H(12), (q * 3.5, 12.0, -9.0), (0, 0, q * -9), 4.2, 2.8, 0.8)
        r.lock(b, B(25), (0, 10.4, -7.6), (0, 0, 0), 4.6, 4.2, 0.9, along='x'); r.lock(h, H(13), (0, 16.4, -11.6), (-30, 0, 0), 2.4, 2.4, 0.8, along='x'); r.c(b, B(26), (0, 14.8, 0.6), (3.6, 0.7, 11.0))


def piglet(r, s):
    main = s['main']; body, head, legs = s.get('kbody', []), s.get('khead', []), s.get('klegs', []); b = 'body'; h = 'head'; hoof = solid(s.get('hoof', HOOF), base=0.55); nose = solid(s['nose'], base=0.62, soft=0.04); warm = s.get('kind') == 'warm'
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, grain=3, ao=0.42, rim=0.02, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, ao=0.42, **k); L = coat(main, *legs, seed=31, ao=0.45)
    r.c(b, B(), (0, 5.2, 0.6), (6.4, 5.6, 8.8)); r.c(b, B(1), (0, 5.0, 0.8), (7.2, 3.8, 7.2)); r.c(b, B(2), (0, 8.1, 1.0), (4.0, 0.6, 5.8)); t = r.bone('tail2', b, (0, 6.6, 5.0)); r.c(t, L, (0, 6.6, 5.3), (0.6, 0.6, 1.0)); r.c(t, L, (0.4, 7.0, 5.8), (1.2, 0.6, 0.6)); r.c(t, L, (0.8, 7.5, 5.8), (0.5, 0.9, 0.5))
    for q, side in ((-1, 'right'), (1, 'left')):
        for g, z in ((f'{side}_front_leg', -3.0), (f'{side}_hind_leg', 4.0)): x = q * 2.4; r.c(g, L, (x, 1.9, z), (2.0, 1.6, 2.1)); [r.c(g, hoof, (x + i * 0.52, 0.5, z - 0.15), (0.95, 1.0, 2.0)) for i in (1, -1)]
    r.c(h, H(), (0, 7.1, -3.8), (6.6, 5.6, 5.2)); r.c(h, H(1), (0, 10.1, -3.8), (4.8, 0.6, 3.6)); r.c(h, H(4), (0, 5.9, -6.9), (3.0, 2.4, 1.2)); r.c(h, nose, (0, 6.0, -7.7), (3.4, 2.6, 0.6)); r.c(h, BLACK, (0, 4.5, -5.9), (2.6, 0.3, 1.4)); j = r.bone('jaw', h, (0, 4.8, -4.2)); r.c(j, H(5), (0, 4.1, -5.4), (2.8, 0.6, 2.4))
    for q in (1, -1):
        r.c(h, BLACK, (q * 0.75, 6.05, -8.02), (0.65, 0.9, 0.1)); r.c(h, H(6), (q * 2.6, 5.4, -5.2), (1.6, 2.4, 2.4)); eye(r, h, (q * 2.05, 7.7, -6.52), (1.6, 1.6), iris(s.get('eye', '1a0c06 3a2010 6e4020 b07a44'), side=q, pupil='big', white='f2e8e2'), H(7), q, lid=0.06, tilt=-4, deep=0.45, brow=0.35)
        e = r.bone(f'ear{q}', h, (q * 2.6, 9.6, -3.6), (-10, q * -16, q * 34)); E = coat(main, *s.get('kears', head), seed=61); r.c(e, E, (q * 2.6, 10.4, -3.6), (2.3, 1.7, 0.8)); f = r.bone(f'fold{q}', e, (q * 2.6, 11.0, -3.6), (112, 0, 0)); r.c(f, E, (q * 2.6, 11.8, -3.6), (2.1, 1.8, 0.6)); r.c(f, solid(s['nose'], base=0.6), (q * 2.6, 11.8, -3.22), (1.3, 1.4, 0.2))
    M = coat(SOOT, seed=70, skip=not warm); r.c(h, M, (0, 10.6, -4.0), (1.1, 0.8, 2.6)); C = coat(main, seed=71, skip=s.get('kind') != 'cold')
    for q in (1, -1): r.lock(b, C, (q * 3.4, 5.4, -1.8), (0, 0, q * -8), 3.4, 3.2, 0.7); r.lock(b, C, (q * 3.4, 5.4, 2.2), (0, 0, q * -8), 3.4, 3.2, 0.7)
    r.lock(h, C, (0, 10.4, -5.8), (-26, 0, 0), 1.8, 1.8, 0.7, along='x')


PIGS = {'pig_temperate': dict(main=ROSE, nose=SNOUT, hoof=R('3a2024 6a4044 966468 bc8e8e'), body=[(low(7.4), ROSE, 0.1), (lambda f: f.Y - 14.0, ROSE, -0.07)], head=[(lambda f: 2.0 - np.hypot(f.X - 2.6, f.Y - 13.4) - 3 * (f.Z > -11), R('38262a 5e4448 8a686a b08e8c'))], legs=[(low(2.7), MUD, 0.05)], ears=[(lambda f: f.X - 0.5, R('38262a 5e4448 8a686a b08e8c'))],
            khead=[(lambda f: 1.9 - np.hypot(f.X - 2.1, f.Y - 7.8) - 3 * (f.Z > -5.5), R('38262a 5e4448 8a686a b08e8c'))], kears=[(lambda f: f.X - 0.5, R('38262a 5e4448 8a686a b08e8c'))]),
        'pig_warm': dict(main=DUROC, nose=R('24100c 482620 704038 966458 bc8c7c'), kind='warm', body=[(lambda f: f.Y - 13.8, SOOT), (low(7.4), DUROC, 0.1)], head=[(lambda f: -13.6 - f.Z, DUROC, 0.1)], legs=[(low(3.0), SOOT)], ears=[(lambda f: f.y - 19.3, SOOT)], kbody=[(lambda f: np.where(f.Y > 5.6, np.cos(f.X * 2.6) - 0.35, -1), CURL)], klegs=[(low(1.6), SOOT)]),
        'pig_cold': dict(main=CURL, nose=SOOT, kind='cold', body=[(low(7.6), CURL, 0.1)], head=[(lambda f: -13.8 - f.Z, SOOT, 0.1)], legs=[(low(3.4), SOOT, 0.1)], klegs=[(low(1.7), SOOT, 0.1)])}


# ---- sheep
FLEECE = R('7e7e84 aeaeb2 d2d2d2 ececea fbfbf9 ffffff'); MASK = R('1a1412 332824 524238 74604e 9a846c bca88c'); LAMB = R('6a564a 9c8472 ccb49e ecdcca faf2e6 ffffff')


def sheep(r, s):
    """shorn: slender, with a dark face and what the shears have left. The wool is another body, and takes any colour"""
    W = lambda n=0, **k: coat(FLEECE, (lambda f: 9 + 0 * f.u, FLEECE), seed=3 + n, base=0.56, soft=0.07, grain=2.2, **k); D = lambda n=0, **k: coat(MASK, *s.get('head', []), seed=23 + n, **k); L = coat(MASK, seed=31); b = 'body_'; h = 'head'; hoof = solid(HOOF, base=0.4)
    r.c(b, W(), (0, 15.2, 0.0), (7.2, 6.4, 14.6)); r.c(b, W(1), (0, 14.9, 0.4), (8.2, 4.4, 12.0)); r.c(b, W(2), (0, 18.5, 0.6), (4.0, 0.5, 11.0)); r.tilt(b, W(3), (0, 16.4, -6.6), (-14, 0, 0), (-2.2, -2.2, -2.4), (4.4, 5.0, 3.2)); r.lock(b, W(4), (0, 17.2, 7.6), (10, 0, 0), 4.0, 1.8, 1.4, along='x')
    for q, side in ((-1, 'right'), (1, 'left')):
        x = q * 2.7; g = f'{side}_hind_leg'; r.tilt(g, W(5), (q * 3.1, 15.6, 6.4), (-6, 0, 0), (-1.1, -6.4, -2.2), (2.2, 6.6, 4.4)); r.limb(g, L, (x, 10.0, 5.8), (x, 6.0, 7.4), 2.0, 2.4); r.limb(g, L, (x, 6.0, 7.4), (x, 1.8, 6.9), 1.6, 1.8); r.c(g, L, (x, 5.8, 7.5), (1.9, 1.5, 2.1)); [r.c(g, hoof, (x + i * 0.52, 0.75, 6.5), (0.95, 1.5, 2.4)) for i in (1, -1)]
        g = f'{side}_front_leg'; r.c(g, W(6), (x, 11.6, -4.9), (2.4, 4.4, 3.0)); r.c(g, L, (x, 8.2, -5.0), (1.9, 3.6, 2.2)); r.c(g, L, (x, 6.2, -5.1), (2.1, 1.5, 2.2)); r.c(g, L, (x, 3.6, -5.0), (1.6, 4.4, 1.8)); [r.c(g, hoof, (x + i * 0.52, 0.75, -5.3), (0.95, 1.5, 2.4)) for i in (1, -1)]
    r.c(h, D(), (0, 19.6, -9.5), (4.8, 4.8, 4.2)); r.c(h, D(1), (0, 18.8, -12.4), (3.3, 3.8, 2.6)); r.c(h, D(2), (0, 21.0, -12.2), (2.2, 0.7, 3.2)); r.c(h, D(3), (0, 18.0, -14.0), (3.2, 2.6, 1.6)); r.c(h, solid(R('3a2224 6a4446 9a6e6c c49a94'), base=0.6), (0, 18.6, -14.86), (1.7, 0.8, 0.3)); r.c(h, BLACK, (0, 16.75, -13.4), (2.6, 0.3, 2.4)); r.c(h, coat(FLEECE, seed=9), (0, 22.1, -8.9), (3.4, 0.6, 2.8))
    j = r.bone('jaw', h, (0, 17.3, -10.4)); r.c(j, D(4), (0, 16.35, -12.8), (2.4, 0.8, 3.6))
    for q in (1, -1):
        r.c(h, D(5), (q * 2.1, 18.4, -10.2), (1.0, 3.0, 3.4)); r.c(h, BLACK, (q * 1.0, 18.45, -14.84), (0.5, 0.4, 0.12)); eye(r, h, (q * 2.45, 20.0, -11.55), (1.8, 1.5), iris('5a3a0c a87424 dcac48 f8dc88', pupil='bar', side=q), D(6), q, way='x', lid=0.12, tilt=2, deep=0.6, brow=0.35)
        e = r.bone(f'ear{q}', h, (q * 2.2, 20.8, -8.4), (0, q * -10, q * 4)); r.c(e, D(7), (q * 3.4, 20.5, -8.6), (2.6, 1.4, 0.8)); r.c(e, D(8), (q * 5.0, 20.4, -8.6), (1.0, 0.9, 0.6)); r.c(e, solid(INNER, base=0.5), (q * 3.7, 20.4, -9.02), (2.0, 0.8, 0.15))


def wool(r, s):
    """a cloud: large round tufts, one against the other"""
    n = [0]; b = 'body_'; rnd = lambda k: noise(np.array([[n[0] * 1.0, k * 1.0, 0.0]]), 0.51, 3)[0] - 0.5
    def puff(bone, at, size, turn_=None): n[0] += 1; r.tilt(bone, coat(FLEECE, seed=n[0], base=0.6, soft=0.05, grain=2.6, ao=0.44, rim=0.03), at, turn_ or (9 * rnd(1), 9 * rnd(2), 9 * rnd(3)), tuple(-v / 2 for v in size), size)
    puff(b, (0, 15.2, 0.2), (9.0, 8.0, 16.6), (0, 0, 0)); puff(b, (0, 11.4, 0.4), (6.6, 1.4, 12.4), (0, 0, 0))
    # two rows on each side like the stones of a wall, and a third one over the back
    for q in (1, -1):
        for z, d, t in ((-6.6, 4.6, 2.2), (-2.2, 4.8, 2.8), (2.6, 5.2, 2.4), (7.0, 4.4, 2.2)): puff(b, (q * 4.4, 17.2, z), (t, 4.2, d))
        for z, d, t in ((-4.7, 5.4, 2.6), (0.4, 5.2, 2.9), (5.4, 5.4, 2.6)): puff(b, (q * 4.6, 13.2, z), (t, 4.6, d))
        for z, d in ((-5.4 if q > 0 else -3.4, 4.8), (-0.4 if q > 0 else 1.6, 5.4), (4.8 if q > 0 else 6.4, 4.8)): puff(b, (q * 2.2, 19.4, z), (4.6, 2.2, d))
        puff(b, (q * 2.0, 15.0 - q * 0.6, -8.5), (4.2, 5.6, 2.0)); puff(b, (q * 2.0, 15.6 + q * 0.6, 8.8), (4.2, 5.4, 1.8))
    puff(b, (0, 12.8, -8.9), (4.4, 3.6, 1.8)); puff(b, (0, 15.0, 10.2), (2.6, 4.2, 1.6), (-10, 0, 0))
    h = 'head'; puff(h, (-1.0, 22.5, -8.6), (3.6, 2.0, 3.8)); puff(h, (1.5, 22.6, -8.0), (3.0, 2.4, 3.6)); puff(h, (0.4, 22.6, -10.9), (3.2, 1.7, 2.0), (-8, 0, 4)); puff(h, (0, 19.4, -6.2), (5.8, 5.6, 2.0), (0, 0, 0))
    for q, side in ((-1, 'right'), (1, 'left')):
        puff(h, (q * 2.5, 18.0, -6.9), (1.4, 4.4, 2.0), (0, 0, q * -4))
        for g, z in ((f'{side}_front_leg', -5.0), (f'{side}_hind_leg', 6.6)): puff(g, (q * 2.9, 9.6, z), (3.9, 4.4, 4.3), (0, 0, 0)); puff(g, (q * 3.2, 8.0, z - 0.5), (3.6, 2.4, 3.6))


def lamb(r, s):
    """black legs like sticks, a black face, ears that are too long"""
    D = lambda n=0, **k: coat(MASK, seed=23 + n, **k); W = lambda n=0: coat(LAMB, seed=3 + n); L = coat(MASK, seed=31); b = 'body'; h = 'head'; hoof = solid(HOOF, base=0.4)
    r.c(b, W(), (0, 7.2, 0.5), (5.2, 4.0, 8.4)); t = r.bone('tail2', b, (0, 8.2, 4.8), (12, 0, 0)); r.c(t, W(1), (0, 7.0, 5.1), (1.4, 2.6, 1.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        for g, z in ((f'{side}_front_leg', -2.0), (f'{side}_hind_leg', 3.0)): x = q * 1.9; r.c(g, W(2), (x, 5.2, z), (1.9, 2.2, 2.1)); r.c(g, L, (x, 3.6, z), (1.4, 1.8, 1.5)); r.c(g, L, (x, 2.6, z), (1.6, 1.0, 1.7)); r.c(g, L, (x, 1.7, z), (1.25, 1.4, 1.35)); [r.c(g, hoof, (x + i * 0.4, 0.45, z - 0.2), (0.75, 0.9, 1.7)) for i in (1, -1)]
    r.c(h, D(), (0, 10.5, -3.6), (4.6, 4.4, 4.0)); r.c(h, D(1), (0, 9.7, -6.0), (3.2, 3.0, 1.4)); r.c(h, D(3), (0, 9.2, -6.8), (2.6, 1.9, 0.7)); r.c(h, solid(R('3a2224 6a4446 9a6e6c c49a94'), base=0.6), (0, 9.7, -7.2), (1.3, 0.6, 0.25)); r.c(h, BLACK, (0, 8.35, -6.2), (1.9, 0.25, 1.5)); j = r.bone('jaw', h, (0, 8.6, -4.6)); r.c(j, D(4), (0, 8.0, -5.8), (1.9, 0.6, 1.9))
    for q in (1, -1):
        eye(r, h, (q * 2.4, 11.0, -4.9), (1.6, 1.6), iris('5a3a0c a87424 dcac48 f8dc88', pupil='big', side=q), D(6), q, way='x', lid=0.06, tilt=0, deep=0.5, brow=0.35)
        e = r.bone(f'ear{q}', h, (q * 2.1, 11.7, -2.8), (0, q * -12, q * -24)); r.c(e, D(7), (q * 3.2, 11.6, -2.8), (2.4, 1.3, 0.7)); r.c(e, D(8), (q * 4.7, 11.5, -2.8), (0.9, 0.8, 0.5)); r.c(e, solid(INNER, base=0.5), (q * 3.4, 11.5, -3.18), (1.8, 0.7, 0.15))


def lambwool(r, s):
    n = [40]; b = 'body'; h = 'head'; rnd = lambda k: noise(np.array([[n[0] * 1.0, k * 1.0, 0.0]]), 0.51, 3)[0] - 0.5
    def puff(bone, at, size, turn_=None): n[0] += 1; r.tilt(bone, coat(FLEECE, seed=n[0], base=0.6, soft=0.05, grain=2.2, ao=0.44, rim=0.03), at, turn_ or (9 * rnd(1), 9 * rnd(2), 9 * rnd(3)), tuple(-v / 2 for v in size), size)
    puff(b, (0, 7.4, 0.4), (5.8, 4.6, 9.2), (0, 0, 0)); puff(b, (0.9, 9.8, -2.2), (3.4, 1.4, 3.4)); puff(b, (-1.0, 9.8, 0.8), (3.4, 1.4, 3.6)); puff(b, (0.8, 9.8, 3.4), (3.2, 1.3, 3.2)); puff(b, (0, 7.2, -4.3), (4.4, 3.8, 1.0)); puff(b, (0, 7.6, 5.0), (4.2, 3.6, 1.0))
    puff(h, (-0.7, 13.0, -2.8), (2.6, 1.4, 2.6)); puff(h, (1.0, 13.1, -2.4), (2.2, 1.6, 2.4)); puff(h, (0.2, 12.9, -4.6), (2.4, 1.1, 1.3)); puff(h, (0, 10.4, -1.4), (4.6, 4.2, 0.9), (0, 0, 0))
    for q, side in ((-1, 'right'), (1, 'left')): puff(b, (q * 2.9, 8.2, -2.6), (1.5, 2.8, 3.2)); puff(b, (q * 2.9, 8.3, 1.0), (1.6, 2.8, 3.6)); puff(b, (q * 2.9, 8.2, 4.0), (1.4, 2.8, 2.6)); puff(b, (q * 2.9, 6.0, -0.8), (1.6, 2.6, 3.6)); puff(b, (q * 2.9, 6.0, 2.8), (1.5, 2.6, 3.4)); puff(f'{side}_front_leg', (q * 1.95, 4.9, -2.0), (2.5, 1.8, 2.6), (0, 0, 0)); puff(f'{side}_hind_leg', (q * 1.95, 4.9, 3.0), (2.5, 1.8, 2.6), (0, 0, 0))


# ---- goats
SHAG = R('6c6862 a09a90 ccc6b8 e8e4d8 f8f6ee ffffff'); HORNG = [R('2a2422 463e3a 6a605a 90867e'), R('221d1c 3a3432 5a524e 7e756e'), R('161314 2a2627 443e3e 645c5a')]; DUN = R('4a3c30 7a6652 ac967a d2c0a2 ecdfc8')


def goat(r, s):
    """a mountain goat: high shoulders, a long face with a beard, horns in one long bow, eyes with a bar in them"""
    X = 0.5; B = lambda n=0, **k: coat(SHAG, *s['body'], seed=3 + n, grain=3, **k); H = lambda n=0, **k: coat(SHAG, *s['head'], seed=23 + n, **k); L = coat(SHAG, *s['legs'], seed=31); b = 'body'; h = 'head'; hoof = solid(HOOF, base=0.45)
    r.c(b, B(), (X, 11.9, -2.6), (8.0, 9.4, 8.8)); r.c(b, B(1), (X, 11.6, -2.4), (9.2, 6.4, 7.6)); r.c(b, B(2), (X, 17.0, -3.0), (4.6, 1.2, 6.4)); r.c(b, B(3), (X, 11.6, 4.4), (7.4, 8.0, 8.4)); r.c(b, B(4), (X, 15.8, 3.6), (4.4, 0.7, 6.6)); r.tilt(b, B(5), (X, 13.6, -6.0), (-30, 0, 0), (-2.4, -2.6, -4.4), (4.8, 5.8, 5.2)); t = r.bone('tail2', b, (X, 15.0, 8.4), (24, 0, 0)); r.c(t, B(6), (X, 15.3, 9.2), (1.8, 1.4, 2.4))
    for q, side in ((-1, 'right'), (1, 'left')):
        for i, (z, y, L_) in enumerate(((-4.6, 10.6, 6.0), (-0.8, 10.4, 5.6), (3.2, 10.0, 5.0), (6.8, 10.2, 5.0))): r.lock(b, B(10 + i), (X + q * (4.2 if i < 2 else 3.6), y, z), (0, 0, q * -6), L_, 3.7, 0.9)
        x = X + q * 2.0; g = f'{side}_front_leg'; r.c(g, L, (x, 8.0, -4.6), (2.6, 5.0, 3.0)); r.c(g, L, (x, 5.0, -4.7), (2.3, 1.7, 2.5)); r.c(g, L, (x, 2.9, -4.6), (1.8, 3.0, 2.0)); [r.c(g, hoof, (x + i * 0.58, 0.8, -4.9), (1.05, 1.6, 2.6)) for i in (1, -1)]
        g = f'{side}_hind_leg'; r.tilt(g, L, (x + q * 0.5, 12.0, 5.2), (-8, 0, 0), (-1.1, -6.0, -2.2), (2.2, 6.2, 4.4)); r.limb(g, L, (x, 6.6, 4.6), (x, 4.2, 6.2), 1.9, 2.3); r.limb(g, L, (x, 4.4, 6.2), (x, 1.6, 5.6), 1.6, 1.8); [r.c(g, hoof, (x + i * 0.58, 0.8, 5.3), (1.05, 1.6, 2.6)) for i in (1, -1)]
    r.lock(b, B(20), (X, 11.6, -7.6), (0, 0, 0), 5.6, 3.6, 1.0, along='x')
    r.c(h, H(), (X, 19.3, -9.8), (4.4, 4.4, 4.2)); r.c(h, H(1), (X, 21.6, -9.8), (3.2, 0.6, 3.0)); f = r.tilt(h, H(2), (X, 19.4, -11.0), (30, 0, 0), (-1.6, -1.9, -4.4), (3.2, 3.5, 4.8), name='face'); r.c(f, H(3), (X, 21.0, -13.2), (1.9, 0.6, 4.2)); r.c(f, H(4), (X, 18.9, -16.0), (3.0, 2.7, 1.8)); r.c(f, solid(R('241c1c 443636 6a5654 927a76'), base=0.55), (X, 19.6, -16.95), (1.8, 0.8, 0.3)); r.c(f, BLACK, (X, 17.6, -14.8), (2.6, 0.3, 3.2))
    j = r.bone('jaw', f, (X, 17.8, -11.6)); r.c(j, H(5), (X, 17.1, -14.6), (2.2, 0.8, 4.4)); r.lock(j, H(6), (X, 16.9, -15.2), (-18, 0, 0), 4.2, 1.9, 1.3, along='x')
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(f, BLACK, (X + q * 0.95, 19.4, -16.93), (0.5, 0.45, 0.12)); eye(r, h, (X + q * 2.26, 20.0, -11.5), (1.6, 1.3), iris('6a4a08 b88a18 ecc040 fff098', pupil='bar', side=q), H(7), q, way='x', lid=0.14, tilt=8, deep=0.6, brow=0.4)
        e = r.bone(f'ear{q}', h, (X + q * 2.0, 20.2, -8.6), (0, q * -14, q * -4)); r.c(e, H(8), (X + q * 3.3, 20.1, -8.6), (2.8, 1.5, 0.8)); r.c(e, H(9), (X + q * 5.0, 20.0, -8.6), (0.9, 0.9, 0.6)); r.c(e, solid(INNER, base=0.5), (X + q * 3.6, 20.0, -9.02), (2.2, 0.8, 0.15))
        r.curl(f'{side}_horn', (X + q * 1.15, 21.2, -10.2), [(72, q * 6, 0), (-20, q * 4, 0), (-24, 0, 0), (-24, 0, 0)], [2.8, 2.6, 2.4, 1.8], [1.6, 1.4, 1.1, 0.7], HORNG, f'{side}_horn_', streak=0.16)


def kid(r, s):
    B = lambda n=0, **k: coat(SHAG, *s.get('kbody', []), seed=3 + n, **k); H = lambda n=0, **k: coat(SHAG, *s.get('khead', []), seed=23 + n, **k); L = coat(SHAG, *s.get('klegs', []), seed=31); b = 'body'; h = 'HeadMain'; hoof = solid(HOOF, base=0.45)
    r.c(b, B(), (0, 6.4, 0.0), (5.0, 4.4, 8.4)); r.c(b, B(1), (0, 6.2, -1.6), (5.8, 3.4, 4.4)); r.c(b, B(2), (0, 8.8, 0.2), (2.6, 0.5, 6.4)); r.tilt(b, B(3), (0, 7.4, -3.2), (-24, 0, 0), (-1.6, -1.4, -1.8), (3.2, 3.2, 2.6)); t = r.bone('tail2', b, (0, 8.0, 4.2), (30, 0, 0)); r.c(t, B(4), (0, 8.2, 4.8), (1.3, 1.0, 1.6))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.lock(b, B(10), (q * 2.6, 6.2, -1.6), (0, 0, q * -6), 2.8, 2.8, 0.7); r.lock(b, B(11), (q * 2.4, 6.2, 2.0), (0, 0, q * -6), 2.8, 2.8, 0.7)
        for g, z in ((f'{side}_front_leg', -2.0), (f'{side}_hind_leg', 3.0)): x = q * 1.5; r.c(g, L, (x, 3.8, z), (1.8, 2.2, 2.0)); r.c(g, L, (x, 2.2, z), (1.4, 1.8, 1.6)); [r.c(g, hoof, (x + i * 0.46, 0.55, z - 0.15), (0.85, 1.1, 1.9)) for i in (1, -1)]
        eye(r, h, (q * 2.02, 11.0, -5.4), (1.6, 1.5), iris('6a4a08 b88a18 ecc040 fff098', pupil='bar', side=q), H(7), q, way='x', lid=0.08, tilt=0, deep=0.5, brow=0.35)
        e = r.bone(f'ear{q}', f'{side}_ear_', tuple(r.at(f'{side}_ear')), (0, q * -8, q * -22)); x, y, z = r.at(f'{side}_ear'); r.c(e, H(8), (x + q * 1.0, y, z), (2.4, 1.3, 0.7)); r.c(e, H(9), (x + q * 2.5, y - 0.1, z), (0.8, 0.8, 0.5)); r.c(e, solid(INNER, base=0.5), (x + q * 1.2, y - 0.1, z - 0.36), (1.8, 0.7, 0.15))
        n = f'{side}_horn_'; r.tilt(h, solid(HORNG[0], base=0.6), (q * 1.0, 12.1, -4.0), (-24, 0, 0), (-0.5, 0, -0.5), (1.0, 1.2, 1.0)); r.tilt(h, solid(HORNG[1], base=0.55), (q * 1.0, 13.1, -3.6), (-34, 0, 0), (-0.32, 0, -0.32), (0.65, 0.8, 0.65))
    r.c(h, H(), (0, 10.5, -4.4), (3.9, 3.7, 3.8)); r.c(h, H(1), (0, 9.9, -6.8), (2.8, 2.7, 1.6)); r.c(h, H(2), (0, 9.5, -7.9), (2.4, 1.8, 0.9)); r.c(h, solid(R('241c1c 443636 6a5654 927a76'), base=0.55), (0, 10.0, -8.42), (1.2, 0.6, 0.2)); r.c(h, BLACK, (0, 8.5, -7.2), (1.9, 0.25, 1.6)); r.c(h, H(3), (0, 12.6, -5.4), (1.6, 0.6, 1.8)); j = r.bone('jaw', h, (0, 8.8, -5.2)); r.c(j, H(5), (0, 8.15, -6.7), (1.8, 0.6, 2.4))


GOAT = dict(body=[(low(7.6), DUN, 0.05), (lambda f: np.where(f.Z > -6, 0.8 - np.abs(f.X - 0.5) - 2 * (f.Y < 15.4), -1), DUN)], head=[(lambda f: np.where(f.Z < -12, 18.2 - f.Y, -1) - 9 * (f.y < 16.9), DUN), ], legs=[(low(4.2), DUN)], kbody=[(lambda f: 0.7 - f.A - 2 * (f.Y < 8.2), DUN)], klegs=[(low(2.0), DUN)])
ALL = [F('pig', 'pig#main', pig, {k: PIGS[k] for k in ('pig_temperate', 'pig_warm')}), F('cold_pig', 'cold_pig#main', pig, {'pig_cold': PIGS['pig_cold']}), F('pig_baby', 'pig_baby#main', piglet, {k + '_baby': v for k, v in PIGS.items()}),
       F('sheep', 'sheep#main', sheep, {'sheep': {}, 'sheep_wool_undercoat': dict(only=True)}), F('sheep_wool', 'sheep#wool', wool, {'sheep_wool': {}}), F('sheep_baby', 'sheep_baby#main', lamb, {'sheep_baby': {}}), F('sheep_wool_baby', 'sheep_baby#wool', lambwool, {'sheep_wool_baby': {}}), F('goat', 'goat#main', goat, {'goat': GOAT}), F('goat_baby', 'goat_baby#main', kid, {'goat_baby': GOAT})]
if __name__ == '__main__': [write(a()) for a in ALL]
