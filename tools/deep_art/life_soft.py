"""Those who do no harm: the moth that wears a skull, the snail that lives in one, the sigh over the sea, and the stag of bone and candles, the only warm light down here."""
from life import *


@life
def lamp_moth():
    r = Fine('lamp_moth', 2, 0.8); fz = flesh(MOTH, seed=81, base=0.74, rough=0.34); dk = flesh(ramp('0c0c10 18181d 2a2a30'), seed=83); gl = fire(GLOW, 0.42); sk = flesh(PALE, seed=84, base=0.62); W = ramp('2a2a30 44434a 646268 86827f aca79f'); Y = 8
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, Y, 0)); r.c('body', fz, (0, Y, 0), (5, 5, 6)); r.c('body', fz, (0, Y + 0.6, -2.6), (6, 5, 3)); r.box('body', sk, (-2, Y + 2.7, -3.4), (4, 0.8, 4)); r.box('body', sk, (-1.3, Y + 2.7, 0.4), (2.6, 0.7, 1.6)); [r.box('body', dk, (x - 0.65, Y + 3.3, -1.8), (1.3, 0.4, 1.4)) for x in (-1, 1)]; r.box('body', dk, (-0.3, Y + 3.3, -0.1), (0.6, 0.4, 0.7)); r.bone('head', 'body', (0, Y + 0.6, -3.6)); r.c('head', fz, (0, Y + 0.8, -5.4), (4.2, 4, 3.6)); r.box('head', dk, (-0.5, Y - 1.4, -7), (1, 1.8, 1))
    for sd in (-1, 1):
        r.c('head', dk, (sd * 2, Y + 1.4, -6.4), (1.6, 2, 1.8));  n = r.bone(f'feel{sd}', 'head', (sd * 1.2, Y + 2.4, -6), (-28, sd * -24, sd * 14))
        for i in range(4): r.box(n, fz, (sd * 1.2 - (1.6 - i * 0.35), Y + 2.4 + i * 1.7, -6.2), (3.2 - i * 0.7, 0.9, 0.4))
        r.box(n, dk, (sd * 1.2 - 0.25, Y + 2.2, -6.2), (0.5, 7, 0.5))
        # two wings on each side, with eyes on them
        for q, z, ln, a0, a1, rz in (('up', -1.8, 15, -28, 44, 8), ('low', 1.2, 11, 10, 84, -6)):
            w = r.bone(f'{"l" if sd > 0 else "r"}_{q}', 'body', (sd * 1.8, Y + 1.6, z), (0, 0, sd * -rz)); base = skin_of(W, sd * 1.8, z, sd, ln, a0, a1, 91 if q == 'up' else 93, 3, MOTH[1:], 1.2)
            def eyed(f, base=base, z=z, ln=ln, sd=sd, a=(a0 + a1) / 2):
                rgb, al, g = base(f); d = np.hypot((f.x - sd * 1.8) * sd - math.cos(math.radians(a)) * ln * 0.62, f.z - z - math.sin(math.radians(a)) * ln * 0.62); ring = (d > 2.3) & (d < 3.3); on = d < 2.3; rgb = np.where(on[..., None], hexc('08080b'), np.where(ring[..., None], hexc('a8a298'), rgb)); return rgb, al, None
            r.box(w, eyed, (sd * 1.8 - (0 if sd > 0 else ln + 1), Y + 1.6, z - (ln * 0.5 if q == 'up' else 0)), (ln + 1, 0, ln * 1.5 if q == 'up' else ln + 1))
        for i, z in enumerate((-2, 0, 1.8)): r.tilt('body', dk, (sd * 1.6, Y - 2, z), (12, 0, sd * 22), (-0.3, -3.6, -0.3), (0.6, 3.8, 0.6))
    # the lamp that hangs behind it
    r.bone('lamp', 'body', (0, Y - 0.2, 2.8), (-22, 0, 0)); r.box('lamp', fz, (-1.8, Y - 2, 2.6), (3.6, 3.6, 3)); r.c('lamp', fz, (0, Y - 0.4, 7.6), (4.4, 4.4, 5)); r.c('lamp', gl, (0, Y - 0.4, 9.6), (2.4, 2.4, 1.8)); r.c('lamp', dk, (0, Y - 0.4, 5.6), (5.2, 1, 1)); r.c('lamp', dk, (0, Y - 0.4, 10.2), (2.4, 2.4, 1)); [r.box('lamp', dk, (x, y, 5.2), (0.6, 0.6, 5)) for x in (-2.7, 2.1) for y in (Y - 3.1, Y + 1.7)]
    fl = lambda a: {'l_up': ((0, 0, a), 0, (0, 0, -8)), 'r_up': ((0, 0, -a), 0, (0, 0, 8)), 'l_low': ((0, 0, a * 0.8), -0.1, (0, 0, -4)), 'r_low': ((0, 0, -a * 0.8), -0.1, (0, 0, 4))}
    r.wave('idle', 10, {**fl(46), 'body.p': ((0, 0.8, 0), 0.4), 'lamp': ((7, 0, 0), 0.2)}); r.wave('walk', 7, {**fl(54), 'body.p': ((0, 1, 0), 0.4), 'body': ((0, 0, 0), 0, (12, 0, 0)), 'lamp': ((8, 0, 0), 0.2, (-10, 0, 0))})
    r.anim('rest', 60, {'l_up': '6 0,0,-74 / 30 0,0,-66 / 54 0,0,-74', 'r_up': '6 0,0,74 / 30 0,0,66 / 54 0,0,74', 'l_low': '6 0,0,-60 / 30 0,0,-52 / 54 0,0,-60', 'r_low': '6 0,0,60 / 30 0,0,52 / 54 0,0,60', 'body.p': '6 0,-2.6,0 / 60 0,-2.6,0'}, loop=False, hold=True)
    r.anim('death', 20, {'body': '6 -20,0,40 / 20 0,0,176', 'body.p': '20 0,-5,0 i', 'l_up': '20 0,0,-70', 'r_up': '20 0,0,70'}, hold=True); return r


@life
def bell_snail():
    r = Fine('bell_snail', 2, 0.95); sk = flesh(FLESHY, seed=101, base=0.55, spots=None); ft = flesh(FLESHY, seed=103, base=0.62); gd = charred(GOLD, seed=105, base=0.54, rough=0.3); st = charred(STONE, seed=107, base=0.5); gl = fire(GLOW); inn = flesh(ramp('0c0a14 1c1828 302a40'), seed=109)
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 2, 0)); r.box('body', ft, (-5, 0, -7), (10, 2.2, 20)); r.box('body', sk, (-4, 1.8, -8), (8, 3.4, 18)); r.bone('tail', 'body', (0, 2, 12)); r.box('tail', ft, (-3, 0, 12.4), (6, 1.8, 6)); r.box('tail', sk, (-2, 1.2, 11.6), (4, 1.8, 5))
    # neck, head and four stalks
    r.bone('neck', 'body', (0, 3.4, -7), (-22, 0, 0)); r.box('neck', sk, (-3.2, 1.6, -14), (6.4, 5.2, 8)); r.bone('head', 'neck', (0, 4, -13), (20, 0, 0)); r.box('head', sk, (-3.6, 1.8, -17.6), (7.2, 5.6, 5.4)); r.box('head', ft, (-2.4, 1.4, -18.2), (4.8, 1.6, 2))
    for sd in (-1, 1):
        a = r.bone(f'stalk{sd}', 'head', (sd * 2, 7, -16), (12, 0, sd * 16)); r.box(a, sk, (sd * 2 - 0.7, 6.8, -16.7), (1.4, 6.6, 1.4)); r.c(a, ft, (sd * 2, 14, -16), (2.2, 2.2, 2.2)); r.c(a, inn, (sd * 2, 14, -17), (1.2, 1.2, 0.5)); r.tilt('head', sk, (sd * 2.4, 3, -17.6), (70, sd * -24, 0), (-0.5, 0, -0.5), (1, 3.4, 1))
    # its house is a skull that somebody has left behind; it looks back over the way it has come
    bn = charred(SHELL, seed=105, base=0.56, rough=0.24); r.bone('shell', 'body', (0, 5, 3), (-6, 0, 0)); r.box('shell', bn, (-7, 8.4, -4.6), (14, 9.4, 15)); r.box('shell', bn, (-6, 17.4, -3.4), (12, 2.4, 12.4)); r.box('shell', bn, (-6, 9, -6), (12, 7.4, 2)); r.box('shell', bn, (-4.4, 19.4, -1.6), (8.8, 0.9, 8.6))
    r.box('shell', bn, (-6, 5.2, 4), (12, 4, 7.4)); r.box('shell', bn, (-4.4, 3.6, 8.6), (8.8, 5.4, 3)); r.box('shell', bn, (-7.2, 14.2, 9.4), (14.4, 2, 1.8)); [r.box('shell', inn, (sd * 3.4 - 2.1, 10, 10.2), (4.2, 4, 0.8)) for sd in (-1, 1)]; r.box('shell', inn, (-0.9, 7.4, 11.4), (1.8, 2.4, 0.5)); [r.box('shell', bn, (-3.9 + i * 1.35, 2.6, 10.4), (1.1, 2.4, 1)) for i in range(6)]; r.box('shell', inn, (-5.6, 4.4, -3), (11.2, 1, 11))
    [r.box('shell', bn, (sd * 6.6 - 0.8, 6, -1), (1.6, 4, 9)) for sd in (-1, 1)]; r.tilt('shell', inn, (2.4, 19.6, 0), (0, 24, 0), (-0.25, 0.4, -4), (0.5, 0.5, 9))
    # the old bell hangs behind its teeth
    r.bone('clapper', 'shell', (0, 8, 7)); r.c('clapper', gd, (0, 4.6, 7), (3.4, 2.6, 3.4)); r.c('clapper', gd, (0, 3.2, 7), (4.4, 1, 4.4))
    r.wave('idle', 80, {'neck': ((4, 9, 0), 0), 'head': ((4, 6, 3), 0.2), 'stalk1': ((7, 0, 9), 0.1, (0, 0, 0), 2), 'stalk-1': ((7, 0, 9), 0.6, (0, 0, 0), 2), 'shell.s': ((0.008, 0.012, 0.008), 0), 'tail': ((0, 5, 0), 0.4)})
    r.wave('walk', 40, {'body.s': ((0, 0, 0.07), 0), 'body.p': ((0, 0, 0.6), 0), 'neck': ((5, 3, 0), 0.2, (6, 0, 0)), 'head': ((4, 0, 0), 0.4), 'shell': ((3, 0, 4), 0.3), 'clapper': ((16, 0, 10), 0.4), 'stalk1': ((6, 0, 4), 0.1), 'stalk-1': ((6, 0, 4), 0.3), 'tail': ((0, 6, 0), 0.5)})
    # goes inside: only a bell is left
    r.anim('hide', 16, {'neck': '8 40,0,0 / 16 60,0,0', 'neck.p': '10 0,1,9', 'neck.s': '10 0.5,0.5,0.5', 'tail.p': '10 0,1,-8', 'tail.s': '10 0.4,0.6,0.4', 'body.s': '10 0.8,0.8,0.66', 'shell.p': '12 0,-4.2,0 i', 'shell': '10 -4,0,0 / 12 10,0,0 i'}, hold=True); r.anim('ring', 40, {'shell': '3 0,0,12 o / 9 0,0,-10 / 15 0,0,7 / 21 0,0,-5 / 28 0,0,3 / 40 0,0,0', 'clapper': '3 0,0,-40 / 9 0,0,40 / 15 0,0,-26 / 21 0,0,18 / 40 0,0,0'})
    r.anim('eat', 40, {'neck': '8 30,0,0 / 32 30,0,0 / 40 0,0,0', 'head': '8 10,0,0 / 12 20,0,6 / 16 10,0,-6 / 20 20,0,6 / 24 10,0,-6 / 28 20,0,0 / 40 0,0,0'}); r.anim('death', 24, {'neck.p': '14 0,1,9', 'neck.s': '14 0.4', 'tail.s': '14 0.3', 'body.s': '14 0.6,0.5,0.6', 'shell.p': '14 0,-4.2,0', 'shell': '14 0,0,0 / 24 0,0,86 i'}, hold=True); return r


@life
def sigh():
    """What is left of a breath that somebody held for too long: a bell of clear water with ribbons, that drifts and takes along who stands below."""
    r = Fine('sigh', 2, 1.35); Y = 24
    def bell(seed, y0, h, skirt=False):
        def m(f):
            n = noise(f.p, (2.6, 4, 2.6), seed); v = (f.y - Y + 2) / 15; ang = np.arctan2(f.z, f.x) * 8 / math.tau; rib = np.abs(ang % 1 - 0.5); line = rib > 0.42; t = 0.42 + 0.5 * v + 0.16 * (n - 0.5) + 0.2 * line; rgb, _, _ = tone(f, t, JELLY, ao=0.03)
            # windows between the ribs, through which its light is seen, and a hem in scallops
            pane = (rib < 0.3 - 0.9 * (v - 0.36) ** 2 * 4) & (v > 0.2) & (v < 0.55) & (n < 0.74); a = np.where(pane, 0.0, 255.0)
            if skirt: a = np.where(f.y - y0 < 1.5 * (rib / 0.5) ** 2 * 1.4, 0.0, a)
            return rgb, a, (rgb, np.where(line, 120.0, 40 + 50 * n))
        return m
    rib = lambda seed, L: (lambda f: (tone(f, 0.75 - 0.55 * (Y - f.y) / L + 0.2 * (noise(f.p, 1.2, seed) - 0.5), JELLY, ao=0)[0], np.where((np.abs(f.x - f.lo[0] - f.size[0] / 2) if f.size[0] else np.abs(f.z - f.lo[2] - f.size[2] / 2)) < 0.6 + 1.6 * noise(np.stack([0 * f.y, f.y, 0 * f.y], -1), 2.4, seed + 3), 255.0, 0), None))
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, Y, 0)); [r.box(b, bell(sd, y0, h, b == 'hem'), (-w / 2, y0, -d / 2), (w, h, d)) for b, y0, h, sd, big, small in (('body', Y, 6, 111, 14, 9), ('body', Y + 5.8, 3.4, 113, 11, 7), ('body', Y + 9, 2, 115, 7, 4)) for w, d in ((big, small), (small, big), (big * 0.84, big * 0.84))]; r.bone('hem', 'body', (0, Y + 0.6, 0)); [r.box('hem', bell(117, Y - 2, 3, True), (-w / 2, Y - 2, -d / 2), (w, 3, d)) for w, d in ((16, 10), (10, 16), (13.4, 13.4))]
    fc = flesh(PALE, seed=119, base=0.66); ln = flesh(ramp('0c0d10 16181c'), seed=120); r.c('body', fc, (0, Y + 2.8, -3.4), (5, 6.4, 3.4)); r.c('body', fc, (0, Y - 0.8, -3.6), (3.4, 1.4, 2.6)); [r.box('body', ln, (sd * 1.2 - 0.8, Y + 3.2, -5.3), (1.6, 0.5, 0.4)) for sd in (-1, 1)]; r.box('body', ln, (-0.7, Y + 0.7, -5.3), (1.4, 0.9, 0.4)); r.c('body', fire(GLOW, 0.36), (0, Y + 4, 1), (3, 4, 3))
    names = []
    for i in range(8):
        a = i * math.tau / 8; x, z = math.cos(a) * 5.6, math.sin(a) * 5.6; p = 'hem'; y = Y - 1
        for k in range(3): n = r.bone(f'arm{i}{k}', p, (x, y, z)); L = 7 - k; r.box(n, rib(121 + i, 22), (x - (1.5 if i % 4 != 0 else 0), y - L, z - (1.5 if i % 4 == 0 else 0)), (3 if i % 4 != 0 else 0, L, 3 if i % 4 == 0 else 0)); p = n; y -= L; names.append((n, i, k))
    for i in range(3): a = i * 2.1; x, z = math.cos(a) * 1.8, math.sin(a) * 1.8; n = r.bone(f'mid{i}', 'body', (x, Y + 1, z)); r.box(n, flesh(FLESHY, seed=121 + i, base=0.4), (x - 0.5, Y - 12, z - 0.5), (1, 13, 1))
    arms = lambda a, open_: {n: ((a * math.sin(i * math.tau / 8) * (1 - 0.2 * k), 0, a * math.cos(i * math.tau / 8) * (1 - 0.2 * k)), -0.12 * k, ((open_ if k == 0 else -open_ * 0.4) * math.sin(i * math.tau / 8), 0, (-open_ if k == 0 else open_ * 0.4) * -math.cos(i * math.tau / 8) * -1)) for n, i, k in names}
    beat = {'body.s': ((0.08, -0.09, 0.08), 0), 'hem.s': ((0.12, 0, 0.12), -0.08), 'body.p': ((0, 1.6, 0), 0.25)}; r.wave('idle', 60, {**beat, **arms(9, 8), **{f'mid{i}': ((5, 0, 5), 0.3 * i) for i in range(3)}}); r.wave('walk', 44, {**beat, **arms(12, 14), 'body': ((0, 0, 0), 0, (8, 0, 0))})
    # it breathes in, and holds whoever is below: 14
    r.anim('lift', 60, {'body.s': '10 1.2,0.74,1.2 / 16 0.84,1.24,0.84 o / 30 1.05,0.95,1.05 / 44 0.95,1.05,0.95 / 60 1', 'hem.s': '10 1.3,1,1.3 / 16 0.8,1,0.8 / 60 1'}); r.anim('death', 26, {'body.s': '10 1.3,0.5,1.3 / 26 0.2,1.6,0.2', 'body.p': '26 0,10,0'}, hold=True); return r


@life
def lantern_stag():
    """Bone and candles. Nobody has ever heard it walk, and it is the only one down here that comes when it is called."""
    r = Fine('lantern_stag', 2, 1.12); H = 25; fr = flesh(FUR, seed=131, base=0.5, rough=0.3); lt = charred(BONE, seed=133, base=0.62, rough=0.24); hf = charred(ramp('141824 283040 48546c 7c8ca0'), seed=135); an = charred(BONE, seed=137, base=0.54); gl = fire(ramp('ffc050 ffdc80 fff4c0 ffffff'), 0.8); gt = charred(BONE, seed=138, base=0.5); wx = flesh(ramp('8a7c62 b8a888 dccfb0 f4ecd4 fffaec'), seed=136, base=0.6); dk = flesh(ramp('08090c 121418 20242a'), seed=139)
    spots = flesh(FUR, seed=141, base=0.46, rough=0.3)
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, H, 0)); r.box('body', spots, (-5, H - 4.6, -10), (10, 10, 11)); r.box('body', spots, (-4.6, H - 3.6, 0.4), (9.2, 9, 11.4)); r.box('body', lt, (-3.6, H - 5.2, -8), (7.2, 2, 16)); r.box('body', lt, (-3.8, H - 3, -11), (7.6, 7, 2))
    # its ribs lie outside, and so does its back
    for i in range(6):
        for sd in (-1, 1): k = r.tilt('body', lt, (sd * 4.9, H + 4.6, -8.4 + i * 2.7), (0, 0, sd * -4), (-0.5, -6.6 + 0.4 * i, -0.55), (1, 6.8 - 0.4 * i, 1.1)); r.tilt(k, lt, (sd * 4.9, H - 1.8 + 0.4 * i, -8.4 + i * 2.7), (0, 0, sd * 44), (-0.45, -2.6, -0.5), (0.9, 2.8, 1))
    for i in range(8): r.box('body', lt, (-0.8, H + 5, -9.6 + i * 2.6), (1.6, 1.5, 1.7))
    # candles have been set on it, and somebody keeps lighting them
    for x, z, h in ((-2.6, -5, 3), (2.4, -1.6, 4.2), (-2, 3.4, 2.4), (2.6, 6.8, 3.2)): r.box('body', wx, (x - 0.9, H + 5, z - 0.9), (1.8, h, 1.8)); r.box('body', wx, (x - 1.4, H + 5, z - 1.2), (2.6, 0.8, 2.6)); r.c('body', gl, (x, H + 5.9 + h, z), (0.9, 1.7, 0.9), tag='flame')
    r.bone('tail', 'body', (0, H + 4, 11), (30, 0, 0)); r.box('tail', lt, (-1.6, H - 2.4, 10.8), (3.2, 7, 2)); r.c('tail', gt, (0, H - 2.6, 11.8), (1.8, 1.8, 1.8))
    r.bone('neck', 'body', (0, H + 3, -9), (28, 0, 0)); r.box('neck', fr, (-2.8, H + 0.6, -12.4), (5.6, 14, 6.4)); r.box('neck', lt, (-2.2, H + 0.4, -13.4), (4.4, 10, 2.4)); r.bone('neck2', 'neck', (0, H + 13, -9)); r.box('neck2', fr, (-2.2, H + 12, -11.8), (4.4, 6, 5.2))
    r.bone('head', 'neck2', (0, H + 16.6, -9.6), (-26, 0, 0)); hy, hz = H + 16.6, -9.6; r.box('head', lt, (-2.9, hy - 1.4, hz - 6), (5.8, 5.6, 7.4)); r.box('head', lt, (-1.8, hy - 0.8, hz - 12), (3.6, 3.2, 7)); r.box('head', lt, (-1.4, hy - 2, hz - 11), (2.8, 1, 8)); r.box('head', dk, (-1.5, hy - 1.1, hz - 11.4), (3, 0.5, 8)); r.box('head', dk, (-1, hy + 0.6, hz - 12.3), (2, 1.2, 0.8))
    for sd in (-1, 1):
        r.c('head', dk, (sd * 2.8, hy + 1.8, hz - 4), (0.8, 2.4, 2.6)); r.c('head', gl, (sd * 2.9, hy + 1.8, hz - 4), (0.8, 0.8, 0.8)); e = r.bone(f'ear{sd}', 'head', (sd * 2.6, hy + 3, hz - 0.2), (0, sd * -16, sd * 62)); r.box(e, fr, (sd * 2.6 - 1.2, hy + 3, hz - 1), (2.4, 5.6, 1.2)); r.box(e, lt, (sd * 2.6 - 0.7, hy + 3.6, hz - 1.3), (1.4, 4, 0.6))
        # antlers: a beam that goes back and up, four points, and a lamp on a thread from three of them
        a = r.bone(f'antler{sd}', 'head', (sd * 1.8, hy + 4, hz - 1), (-26, 0, sd * 30)); r.box(a, an, (sd * 1.8 - 0.9, hy + 3.6, hz - 1.9), (1.8, 9, 1.8)); b = r.bone(f'antb{sd}', a, (sd * 1.8, hy + 12, hz - 1), (-14, 0, sd * -34)); r.box(b, an, (sd * 1.8 - 0.8, hy + 11.6, hz - 1.8), (1.6, 9, 1.6)); c = r.bone(f'antc{sd}', b, (sd * 1.8, hy + 20, hz - 1), (20, 0, sd * -20)); r.box(c, an, (sd * 1.8 - 0.6, hy + 19.6, hz - 1.6), (1.2, 7, 1.2))
        ends = []
        for k, (q, y, t, L) in enumerate(((a, hy + 6, (62, 0, sd * 8), 6), (a, hy + 11, (30, 0, sd * 58), 7), (b, hy + 16, (48, 0, sd * 40), 6.6), (b, hy + 19, (-30, 0, sd * 44), 5.4))): n = r.tilt(q, an, (sd * 1.8, y, hz - 1), t, (-0.55, 0, -0.55), (1.1, L, 1.1)); ends.append((n, y + L))
        for k, (n, y) in enumerate((*ends[1:], (c, hy + 26))):
            lb = r.bone(f'lamp{sd}{k}', n, (sd * 1.8, y - 0.4, hz - 1)); r.bones[lb]['lampy'] = True; h = (3.2, 4.4, 2.6, 3.8)[k]; r.box(lb, wx, (sd * 1.8 - 0.8, y - 0.6, hz - 1.8), (1.6, h, 1.6)); r.box(lb, wx, (sd * 1.8 - 1.2, y - 1.2, hz - 2.2), (2.4, 1, 2.4)); r.box(lb, wx, (sd * 1.8 - 1, y - 2.6, hz - 1.6), (0.7, 1.8, 0.7)); r.c(lb, gl, (sd * 1.8, y + h + 0.3, hz - 1), (0.9, 1.8, 0.9), tag='flame')
    # candles stand upright whatever the antlers do
    mats = r._matrices({})
    for n, b in r.bones.items():
        if b.pop('lampy', False):
            m = mats[b['parent']][:3, :3]; R = m.T; sy = -R[2, 0]; b['r'] = (math.degrees(math.atan2(R[2, 1], R[2, 2])), math.degrees(math.asin(max(-1, min(1, sy)))), math.degrees(math.atan2(R[1, 0], R[0, 0])))
    for p, z in (('f', -7), ('b', 9)):
        for n, sd in SIDES:
            x = sd * 3.2; bk = p == 'b'; a = r.bone(f'{p}{n}_leg', 'body', (x, H - 1, z), (-8 if bk else 4, 0, 0)); r.box(a, fr, (x - 1.9, H - 11, z - 2.4), (3.8, 11.6, 5 if bk else 4.4)); k = r.bone(f'{p}{n}_shin', a, (x, H - 10.4, z), (22 if bk else -6, 0, 0)); r.box(k, fr, (x - 1.2, 5.6, z - 1.3), (2.4, 9.6, 2.6)); f = r.bone(f'{p}{n}_foot', k, (x, 6, z), (-14 if bk else 2, 0, 0)); r.box(f, lt, (x - 1.1, 1.8, z - 1.2), (2.2, 5, 2.4)); r.box(f, hf, (x - 1.4, 0, z - 2), (2.8, 2.2, 3.4)); r.box(f, gt, (x - 1.2, 2.1, z - 1.5), (2.4, 0.6, 2.8))
    lamps = {n: ((1.5, 0, 1.5), 0.13 * i) for i, n in enumerate(k for k in r.bones if k.startswith('lamp'))}
    r.wave('idle', 90, {'body.s': ((0.012, 0.014, 0), 0), 'neck': ((3, 5, 0), 0.1), 'head': ((3, 8, 2), 0.3), 'ear1': ((0, 0, 9), 0, (0, 0, 0), 3), 'ear-1': ((0, 0, 9), 0.4, (0, 0, 0), 3), 'tail': ((6, 8, 0), 0.2, (0, 0, 0), 2), **lamps})
    w = {'body.p': ((0, 0.8, 0), 0.1, (0, 0, 0), 2), 'neck': ((5, 0, 0), 0.2, (8, 0, 0), 2), 'head': ((4, 0, 0), 0.5, (-6, 0, 0), 2), 'tail': ((8, 6, 0), 0, (12, 0, 0), 2), **{n: ((3, 0, 2), 0.2 + 0.13 * i, (0, 0, 0), 2) for i, n in enumerate(lamps)}}
    for n, ph in (('fr', 0), ('bl', 0.04), ('fl', 0.5), ('br', 0.54)): bk = n[0] == 'b'; w[f'{n}_leg'] = ((-32, 0, 0), ph); w[f'{n}_shin'] = ((-26, 0, 0), ph + 0.2, (18 if bk else -18, 0, 0)); w[f'{n}_foot'] = ((22, 0, 0), ph + 0.3, (6, 0, 0))
    r.wave('walk', 24, w)
    r.anim('graze', 90, {'neck': '14 74,0,0 / 76 74,0,0 / 90 0,0,0', 'neck2': '14 26,0,0 / 76 26,0,0 / 90 0,0,0', 'head': '14 -10,0,0 / 24 -4,0,0 / 32 -12,0,0 / 40 -4,0,0 / 48 -12,0,0 / 60 -4,8,0 / 76 -10,0,0 / 90 0,0,0'}); r.anim('bow', 40, {'neck': '12 50,0,0 / 26 50,0,0 / 40 0,0,0', 'head': '12 20,0,0 / 26 20,0,0 / 40 0,0,0', 'body': '12 10,0,0 / 26 10,0,0 / 40 0,0,0', 'fr_leg': '12 -50,0,0 / 26 -50,0,0 / 40 0,0,0', 'fr_shin': '12 90,0,0 / 26 90,0,0 / 40 0,0,0', 'fl_leg': '12 -20,0,0 / 26 -20,0,0 / 40 0,0,0'})
    r.anim('start', 24, {'neck': '4 -20,0,0 o / 16 -18,0,0 / 24 0,0,0', 'head': '4 -10,0,0 o / 10 -10,30,0 / 16 -10,-20,0 / 24 0,0,0', 'ear1': '4 0,0,-40 / 24 0,0,0', 'ear-1': '4 0,0,40 / 24 0,0,0'}); r.anim('leap', 26, {'body': '5 8,0,0 / 9 -24,0,0 o / 18 16,0,0 / 26 0,0,0', 'neck': '5 10,0,0 / 9 14,0,0 / 26 0,0,0', **{f'f{n}_leg': '5 -10,0,0 / 9 -64,0,0 o / 18 -40,0,0 / 26 0,0,0' for n in 'rl'}, **{f'f{n}_shin': '9 80,0,0 / 18 10,0,0 / 26 0,0,0' for n in 'rl'}, **{f'b{n}_leg': '5 -20,0,0 / 9 50,0,0 o / 18 30,0,0 / 26 0,0,0' for n in 'rl'}})
    r.anim('death', 40, {'body.p': '10 0,-4,0 / 24 0,-20,0 i', 'body': '10 10,0,0 / 24 0,0,-84 i', 'neck': '10 -20,0,0 / 26 50,0,0', 'head': '26 20,0,10', **{f'{n}_leg': f'14 -30,0,0 / 26 {a},0,0' for n, a in (('fr', -30), ('fl', -16), ('br', 20), ('bl', 10))}, **{f'{n}_shin': '14 70,0,0 / 26 20,0,0' for n in ('fr', 'fl', 'br', 'bl')}}, hold=True); return r
