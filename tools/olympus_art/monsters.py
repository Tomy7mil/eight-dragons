"""Monsters and demigods: the hydra, Scylla, Achilles."""
from creatures import *
from trials import add_wave, dog_head


def dragon_head(r, name, parent, at, s, mat, crest, eyes, jaw, r0=(0, 0, 0), tongue=None):
    x, y, z = at; r.bone(name, parent, at, r0); C = lambda b, m, dx, dy, dz, w, h, d: r.box(b, m, (x + (dx - w / 2) * s, y + dy * s, z + dz * s), (w * s, h * s, d * s)); tooth = metal(ramp('8a7a5c c4ae88 f0e6c8 ffffff'), 0.62)
    a = C(name, mat, 0, -2.4, -7, 8.4, 6.6, 8); b = C(name, mat, 0, -1.8, -14.4, 6, 4.2, 8); C(name, mat, 0, 1.4, -15, 4.6, 2, 3); C(name, crest, 0, 3.8, -6.6, 6.6, 1.6, 6)
    for sd, side in ((-1, 'w'), (1, 'e')):
        r.decal(a, side, 1 if sd > 0 else -2, 1, ['bbb', 'eek'] if sd > 0 else ['bbb', 'kee'], {'b': '0a0c04', 'k': '14050a', 'e': eyes}); r.tilt(name, crest, (x + sd * 2.8 * s, y + 4 * s, z - 1.4 * s), (52, sd * 14, 0), (-1 * s, 0, -1 * s), (2 * s, 7 * s, 2 * s), name=f'{name}_horn{sd}'); r.tilt(name, crest, (x + sd * 4 * s, y - 0.4 * s, z), (0, sd * 34, 0), (-0.4 * s, -2.6 * s, 0), (0.8 * s, 5.2 * s, 5 * s), name=f'{name}_frill{sd}')
        for dz in (-14, -11.4, -9): r.box(name, tooth, (x + sd * 2.5 * s - 0.45 * s, y - 3.4 * s, z + dz * s), (0.9 * s, 1.9 * s, 0.9 * s))
    r.bone(jaw, name, (x, y - 1.8 * s, z - 5 * s)); C(jaw, mat, 0, -4.2, -13.6, 5.2, 2, 10); C(jaw, tongue or skin(ramp('4a0c14 8a2430 c44a50 e88078')), 0, -2.5, -12.4, 2.4, 0.7, 8)
    for sd in (-1, 1): r.box(jaw, tooth, (x + sd * 2 * s - 0.4 * s, y - 2.4 * s, z - 13 * s), (0.8 * s, 1.6 * s, 0.8 * s))


@creature
def hydra():
    s = 1.3; r = Rig('hydra'); G = ramp('08181a 0e2e2e 164a42 26705a 4c9c74 98d49c'); hide = scales(G, 5, 4, 0.5, belly=ramp('4a5030 7a8048 aab068 d8d898 f4f2cc')); crest = horn(ramp('2a0c30 561c52 8c3470 c45c8c f0a0b0'), 1.8); claw = horn(ramp('0c1210 2c3a30 6a7c60 b4c09c')); neck = scales(G, 4, 3, 0.52, veins=(ramp('4a8a10 8cd428 d8ff70 f8ffd0'), 9, 0.04, 0.45), belly=ramp('4a5030 7a8048 aab068 d8d898 f4f2cc'))
    face = scales(G, 3, 2, 0.56); q = quadruped(r, s, hide, 44, 21, chest=(26, 20), rump=(20, 17), leg=8.4, claws=claw); H = q['H']; heads, jaws, roots, segs = [], [], [], []; raw = skin(ramp('3c060a 7a1018 b42a2c e06050'), 0.5)
    for i, (x, y, pitch, yaw, n, w) in enumerate(((0, 9, -62, 0, 6, 8.6), (-7, 7, -52, 26, 5, 7.6), (7, 7, -52, -26, 5, 7.6), (-10.4, 2, -34, 48, 5, 7), (10.4, 2, -34, -48, 5, 7), (-4.4, 10, -80, 14, 6, 7), (4.4, 10, -80, -14, 6, 7))):
        at = (x * s, H + y * s, -q['L'] * (0.45 if i < 5 else 0.34)); t, end = snake(r, 'front', neck, at, n, 8.6 * s, w * s, w * 0.62 * s, f'neck{i}_', (pitch, yaw, 0), (0, 0, 0), 'front')
        for j, b in enumerate(t[1:]): r.bones[b]['r'] = ((-10, 16, 26, 24, 16)[j] * (1 if n == 6 else 0.9), -yaw * 0.12, 0)
        r.c('front', raw, at, (w * 0.8 * s, w * 0.8 * s, 6 * s)); hn, jn = ('head', 'jaw') if i == 0 else (f'head{i}', f'jaw{i}'); dragon_head(r, hn, t[-1], end, (1.16 if i == 0 else 0.92) * s, face, crest, 'f0ff50*', jn, (-8, 0, 0)); heads.append(hn); jaws.append(jn); roots.append(t[0]); segs.append(t)
        for j, b in enumerate(t[:-1]): p = r.bones[b]['p']; r.tilt(b, crest, (p[0], p[1] + w * 0.36 * s, p[2] - 4 * s), (-24, 0, 0), (-0.5 * s, 0, -1.6 * s), (1 * s, 3.6 * s, 3.2 * s), name=f'{b}_spine')
    for j, z in enumerate((-10, -3, 4, 11, 18)): r.tilt('body' if z < 10 else 'back', crest, (0, H + 9 * s, z * s), (24, 0, 0), (-0.8 * s, 0, -2 * s), (1.6 * s, (7 - abs(j - 1)) * s, 4.4 * s), name=f'spine{j}')
    t, end = snake(r, 'back', hide, q['tail'], 9, 8.4 * s, 13 * s, 3 * s, 'tail', (-18, 0, 0), (3, 0, 0), tip=crest)
    for j, b in enumerate(t[1:6]): p = r.bones[b]['p']; r.tilt(b, crest, (0, p[1] + (4 - j * 0.5) * s, p[2] + 3 * s), (30, 0, 0), (-0.6 * s, 0, -1.6 * s), (1.2 * s, 4.6 * s, 3.2 * s), name=f'{b}_spine')
    moves_quadruped(r, 30, 24, 70, tail=t, heads=heads, necks=roots); quad_moves(r, 13 * s, heads, jaws, roots, t)
    for i, names in enumerate(segs): add_wave(r, names[1:], (3.4, 5, 0), lambda k, i=i: i * 0.29 - 0.13 * k)
    for a in ('stun', 'death'):   # the necks fall one by one
        for i, names in enumerate(segs):
            for j, b in enumerate(names): z = 6 + i * 3; r.anims[a]['bones'].setdefault(b, {})['r'] = [[0, 0, 0, 0, 's'], [z, -14, 0, 0, 'o'], [z + 14, (34 if i < 5 else 48) if j == 0 else (10 if j < 3 else -14), 0, 0, 'i']]
    L = lambda f: {b: f(i, j) for i, names in enumerate(segs) for j, b in enumerate(names)}
    # three heads bite, one after another: 12, 18, 24
    def bite(i, j):
        z = {0: 24, 1: 12, 2: 18}.get(i)
        if z is None: return '12 -4,0,0 / 26 -4,0,0 / 40 0,0,0'
        back, out = ((-16, 40) if j == 0 else (-12, -16 if j in (1, 2, 3) else -2)); yaw = -r.bones[segs[i][0]]['r'][1] * 0.7 if j == 0 else 0
        return f'{z - 6} {back},0,0 o / {z} {out},{yaw},0 i / {z + 4} {out * 0.9},{yaw},0 / {z + 11} 0,0,0'
    r.anim('strike', 42, {**L(bite), **{jaws[i]: f'{z - 6} 44,0,0 o / {z - 1} 46,0,0 / {z + 1} 0,0,0 i' for i, z in ((0, 24), (1, 12), (2, 18))}, 'body.p': '12 0,-1,-3 / 24 0,-2,-7 i / 42 0,0,0'})
    # all heads rise and pour their breath: from 16 to 56
    r.anim('breathe', 68, {**L(lambda i, j: f'11 {-12 if j < 3 else 10},0,0 o / 16 {(18 if j == 0 else 4)},{8 if j == 0 else 0},0 / 36 {(20 if j == 0 else 4)},{-10 if j == 0 else 0},0 / 56 {(18 if j == 0 else 4)},{8 if j == 0 else 0},0 / 68 0,0,0'), **{jn: '11 4,0,0 / 16 44,0,0 / 56 42,0,0 / 68 0,0,0' for jn in jaws}, 'body.p': '11 0,1,3 / 16 0,-3,-2 / 56 0,-3,-2 / 68 0,0,0'})
    # each one spits: 12, 16, 20...
    r.anim('spit', 54, {**L(lambda i, j: f'{5 + i * 4} {-14 if j < 2 else -8},0,0 o / {12 + i * 4} {14 if j == 0 else 4},0,0 i / {17 + i * 4} {10 if j == 0 else 3},0,0 / {26 + i * 4} 0,0,0'), **{jn: f'{5 + i * 4} 0,0,0 / {10 + i * 4} 46,0,0 / {16 + i * 4} 30,0,0 / {22 + i * 4} 0,0,0' for i, jn in enumerate(jaws)}}); return r


@creature
def scylla():
    s = 1.35; r = Rig('scylla'); sk = skin(ramp('0c2a3a 1a4a5c 34748a 68a4b0 a4d4d4 e0f8f0'), 0.6, 0.1, veins=(ramp('0a8a9c 2cd4d8 a8fff4 ffffff'), 10, 0.035, 0.3)); sc = scales(ramp('061826 0c3044 145468 24848c 58bcb0 b4f0d8'), 4, 3, 0.5); ten = scales(ramp('10102e 1c2250 2c3f7c 4468a4 78a4cc c0e4ec'), 4, 4, 0.5, belly=ramp('5c3a5c 94607c c890a0 f0c4c4')); hide = fur(ramp('0a1420 14283a 24445a 40687c 749ca8 b8d8d8'), 0.48, 3); shell = horn(ramp('4a2c4c 8a5470 c88c94 f0c8b8 fff4e4'), 2.2); pearl = light(ramp('2cb8c8 8cf0ec e8fffc'), 0.7); hr = hair(ramp('041a18 0a3a34 146054 2c9078 68c8a0'), 0.5, 7, curl=0.4); base = 3 * s; Y = lambda q: base + q * s
    o = humanoid(r, s, sk, 0.96, 'none', female=True, pelvis=sc, base=base); head_man(r, s, sk, None, None, '8cfff4*', size=(8, 9.4, 8.4), brow='0a3a34', base=base)
    r.box('head', hr, (-4.7 * s, Y(58.4), -4.9 * s), (9.4 * s, 3.8 * s, 9.6 * s)); r.box('head', hr, (-4.7 * s, Y(50), 1.2 * s), (9.4 * s, 10 * s, 4 * s)); locks = []
    for i, x in enumerate((-4, -1.4, 1.4, 4)):
        p = 'head'
        for j in range(3): p = r.bone(f'lock{i}_{j}', p, (x * s, Y(52 - j * 7), 3.6 * s), ((14, 6, -8)[j], 0, x * (2.4 if j == 0 else 0.6))); r.box(p, hr, ((x - 1.6 + j * 0.2) * s, Y(44.4 - j * 7), 2.6 * s), ((3.2 - j * 0.4) * s, 8 * s, 2.2 * s)); locks.append(p)
    for i in range(7): a = (i - 3) * 24; r.tilt('head', shell, (math.sin(math.radians(a)) * 3.6 * s, Y(60.6), -3.4 * s), (-18, 0, -a), (-0.8 * s, 0, -0.6 * s), (1.6 * s, (7.4 - abs(i - 3) * 1.1) * s, 1.4 * s), name=f'crown{i}')
    r.box('head', pearl, (-1 * s, Y(59.6), -5.6 * s), (2 * s, 2 * s, 1.2 * s)); r.box('chest', sc, (-7.7 * s, Y(37), -5.2 * s), (15.4 * s, 9 * s, 10.2 * s))
    for sd in (-1, 1): r.tilt('chest', shell, (sd * 3.8 * s, Y(41.6), -5.6 * s), (-6, sd * -8, 0), (-3.4 * s, -2.8 * s, -1 * s), (6.8 * s, 5.6 * s, 2 * s), name=f'shell{sd}')
    r.box('torso', shell, (-6.1 * s, Y(29.4), -4.3 * s), (12.2 * s, 1.8 * s, 8.6 * s)); r.box('chest', pearl, (-0.9 * s, Y(44.6), -6.6 * s), (1.8 * s, 1.8 * s, 1.2 * s)); pauldrons(r, s, shell, o, 0.84, base=base, layers=2, spike=shell); bracers(r, s, sc, o, 0.92, base=base, legs=False)
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.tilt(f'{n}_fore', cloth(ramp('0c4a5c 1c8a94 5cd0c8 d0fff0'), 0.6, alpha=190), (x + sd * 2.6 * s, Y(33), 0), (0, 0, sd * -14), (0 if sd > 0 else -5 * s, -7 * s, 0), (5 * s, 8 * s, 0), name=f'{n}_fin')
        for q in (-1.5, 0, 1.5): r.box(f'{n}_hand', shell, (x + (q - 0.4) * s, Y(18.4), -2 * s), (0.8 * s, 4.4 * s, 0.8 * s))
    r.box('hips', sc, (-8.6 * s, Y(19), -7 * s), (17.2 * s, 7.4 * s, 14 * s)); r.box('hips', sc, (-10.4 * s, Y(10), -9 * s), (20.8 * s, 9.6 * s, 18 * s)); r.box('hips', ten, (-9 * s, Y(2), -8 * s), (18 * s, 8.4 * s, 16 * s)); dogs, djaws = [], []
    for i, a in enumerate((0, 48, -48, 100, -100)):
        ra = math.radians(a); n = r.bone(f'dog{i}', 'hips', (-math.sin(ra) * 9 * s, Y(17), -math.cos(ra) * 7.6 * s), (0, a, 0)); p = r.bones[n]['p']; r.box(n, hide, (p[0] - 3.4 * s, p[1] - 3.6 * s, p[2] - 8 * s), (6.8 * s, 7.2 * s, 11 * s)); r.box(n, hr, (p[0] - 2.6 * s, p[1] + 2.4 * s, p[2] - 7.4 * s), (5.2 * s, 2.6 * s, 9 * s)); jw = 'jaw' if i == 0 else f'jaw{i}'; hd = f'dhead{i}'; dog_head(r, hd, n, (p[0], p[1] + 0.8 * s, p[2] - 7 * s), 0.76 * s, hide, '8cfff4*', (10, 0, 0), jw); dogs.append(hd); djaws.append(jw)
    tents = []
    for i in range(8):
        a = 22.5 + i * 45; ra = math.radians(a); t, end = snake(r, 'root', ten, (-math.sin(ra) * 6 * s, 5.4 * s, -math.cos(ra) * 6 * s), 7, 7 * s, 8 * s, 2.2 * s, f'ten{i}_', (0, a, 0), (0, 0, 0), 'front'); w = 1 if i % 2 else -1
        for j, b in enumerate(t): r.bones[b]['r'] = ((10, 6, -4, -10, -20, -26, -30)[j], a if j == 0 else w * (0, 12, 20, 16, -14, -24, -30)[j], 0)
        r.bones[t[0]]['p'] = (r.bones[t[0]]['p'][0], 6 * s, r.bones[t[0]]['p'][2]); tents.append(t)
    moves_humanoid(r); r.anims.setdefault('walk', dict(len=40, loop=True, hold=False, bones={b: {c: [[f[0] * 40 / r.anims['idle']['len'], *f[1:]] for f in fr] for c, fr in ch.items()} for b, ch in r.anims['idle']['bones'].items()}))
    for i, t in enumerate(tents): add_wave(r, t, (3, 9, 0), lambda k, i=i: i * 0.21 - 0.12 * k)
    add_wave(r, dogs, (6, 9, 4), lambda i: i * 0.23); add_wave(r, djaws, (9, 0, 0), lambda i: i * 0.31, (9, 0, 0)); add_wave(r, locks, (5, 0, 4), lambda i: i * 0.13)
    humanoid_moves(r, two=False, legs=False, s=s, sleep='stand'); T = lambda f: {b: f(i, j) for i, t in enumerate(tents) for j, b in enumerate(t)}
    # two tentacles rise and fall in front: 18
    r.anim('slam', 42, {**T(lambda i, j: f'12 {(-64 if j == 0 else -10)},0,0 o / 14 {(-68 if j == 0 else -10)},0,0 / 18 {(-4 if j == 0 else 3)},{(-18 if i == 0 else 18) if j == 0 else 0},0 i / 28 {(-4 if j == 0 else 3)},{(-18 if i == 0 else 18) if j == 0 else 0},0 / 42 0,0,0' if i in (0, 7) else '18 0,0,0'), 'chest': '12 -20,0,0 o / 18 26,0,0 i / 28 22,0,0 / 42 0,0,0', 'r_arm': '12 -160,0,20 o / 18 -50,0,20 i / 28 -46,0,20 / 42 0,0,0', 'l_arm': '12 -160,0,-20 o / 18 -50,0,-20 i / 28 -46,0,-20 / 42 0,0,0'})
    # all around: 16
    r.anim('spin', 40, {'root': '10 0,-40,0 o / 24 0,340,0 i / 30 0,360,0 o / 40 0,360,0', **T(lambda i, j: f'10 {-10 if j == 0 else 0},0,0 / 16 {-6 if j == 0 else 4},{(10 if j else 0)},0 / 24 {-6 if j == 0 else 4},{(10 if j else 0)},0 / 40 0,0,0'), 'r_arm': '12 -20,0,70 / 26 -20,0,70 / 40 0,0,0', 'l_arm': '12 -20,0,-70 / 26 -20,0,-70 / 40 0,0,0'}); r.anims['spin']['bones']['root']['r'][-1] = [40, 0, 360, 0, 's']
    # the dogs throw themselves forwards: 14, 20 and 26
    r.anim('dogs', 42, {**{f'dog{i}.p': f'{z - 6} 0,0,{4 * s} o / {z} {q * s},{-2 * s},{-15 * s} i / {z + 3} {q * s},{-2 * s},{-14 * s} / {z + 11} 0,0,0' for i, z, q in ((1, 14, 0), (2, 20, 0), (0, 26, 0))}, **{f'dog{i}': f'{z - 6} 0,0,0 / {z} 0,{q},0 i / {z + 11} 0,0,0' for i, z, q in ((1, 14, -44), (2, 20, 44))}, **{jw: f'{z - 6} 48,0,0 o / {z - 1} 48,0,0 / {z + 1} 0,0,0 i' for jw, z in (('jaw1', 14), ('jaw2', 20), ('jaw', 26))}, 'chest': '8 -14,0,0 / 26 16,0,0 / 42 0,0,0', 'r_arm': '26 -80,0,10 / 34 -80,0,10 / 42 0,0,0', 'l_arm': '14 -80,0,-10 / 34 -80,0,-10 / 42 0,0,0'}); return r


@creature
def achilles():
    s = 1.05; r = Rig('achilles'); sk = skin(TAN, 0.6); bz = metal(BRONZE, 0.55, engraved='key'); gd = metal(GOLD, 0.54); red = cloth(RED, 0.5, trim=GOLD, key=True); hr = hair(ramp('5c2a0c 8c4a14 c07c24 e8b44c fce08c'), 0.55, 7, curl=0.4); Y = lambda q: q * s
    o = humanoid(r, s, sk, 1.02, 'man', None, wood()); head_man(r, s, sk, None, None, '8cc8ff*'); corinthian(r, s, gd, ramp('2c060c 7a1018 c42a26 f0684a'), eyes='bfe4ff*', high=1.3)
    for i, x in enumerate((-3, 0, 3)): r.tilt('head', hr, (x * s, Y(53), 4.6 * s), (16, 0, x * 3), (-1.7 * s, -8 * s, -0.8 * s), (3.4 * s, 9 * s, 2 * s), name=f'lock{i}')
    cuirass(r, s, bz, o, 1.0, trim=gd); sun = r.box('chest', gd, (-2.6 * s, Y(41), -7 * s), (5.2 * s, 5.2 * s, 1.4 * s)); r.decal(sun, 'n', 0, 0, ['k.k.k', '.kkk.', 'kkkkk', '.kkk.', 'k.k.k'], {'k': 'fff4b8*'}); skirt(r, s, red, gd, 28, 12, 14.8, 10, straps=metal(BRONZE, 0.5)); bracers(r, s, bz, o, 1.02); pauldrons(r, s, bz, o, 0.94, layers=3); cape(r, s, red, 15, 37, parts=3)
    lx = o['l_leg']; r.box('l_foot', light(ramp('8a1a0c e0482a ff9a5c ffe8c0'), 0.7), (lx - 1.7 * s, Y(1), 3.2 * s), (3.4 * s, 3 * s, 1 * s)); r.box('l_shin', light(ramp('8a1a0c e0482a ff9a5c ffe8c0'), 0.6), (lx - 0.7 * s, Y(3), 2.6 * s), (1.4 * s, 5 * s, 0.8 * s))
    spear(r, 'r_hand', o['r_hand'], s, 60, tip=gd, tassel=hair(RED)); ax = o['l_arm'][0]; r.bone('arm_s', 'l_fore', (ax, Y(20.2), -0.6 * s), (0, 0, 0)); aspis(r, 'arm_s', (ax, Y(20.2), -0.8 * s), s, 11.4, metal(BRONZE, 0.44), gd, ['+..+..+..', '.+.+.+...', '..+++....', '+++++++..', '..+++....', '.+.+.+...', '+..+..+..'], pal={'+': 'f4c858', '#': 'f4c858'}); r.bones['shield']['r'] = (0, 0, 0)
    moves_humanoid(r, idle=50, walk=20, stride=36, arm=20, capes=3); humanoid_moves(r, two=False, s=s)
    for a, z in (('idle', None), ('walk', None)): add_wave(r, ['l_arm'], (2, 2, 0), lambda i: 0, (-34, 34, -8), anims=(a,)); add_wave(r, ['l_fore'], (2, 0, 0), lambda i: 0.2, (-64, 0, 0), anims=(a,)); add_wave(r, ['arm_s'], (0, 0, 0), lambda i: 0, (96, -10, 0), anims=(a,)); r.anims[a]['bones'].setdefault('weapon', {})['r'] = [[0, -22, 0, 0, 'l'], [r.anims[a]['len'], -22, 0, 0, 'l']]
    guard = lambda t0, t1, end: {'l_arm': f'{t0} -52,4,-6 / {t1} -52,4,-6 / {end} 0,0,0', 'l_fore': f'{t0} -76,0,0 / {t1} -76,0,0 / {end} 0,0,0', 'arm_s': f'{t0} 116,-8,0 / {t1} 116,-8,0 / {end} 0,0,0'}
    # behind his shield, almost nothing gets through: from 8 to 60
    r.anim('guard', 70, {**guard(8, 60, 70), 'chest': '8 14,30,0 / 60 14,30,0 / 70 0,0,0', 'head': '8 -10,-26,0 / 60 -10,-26,0 / 70 0,0,0', 'hips.p': f'8 0,{-4 * s},0 / 60 0,{-4 * s},0 / 70 0,0,0', 'l_leg': '8 -44,0,-6 / 60 -44,0,-6 / 70 0,0,0', 'l_shin': '8 52,0,0 / 60 52,0,0 / 70 0,0,0', 'r_leg': '8 20,0,6 / 60 20,0,6 / 70 0,0,0', 'r_shin': '8 24,0,0 / 60 24,0,0 / 70 0,0,0', 'r_arm': '8 -20,0,40 / 60 -20,0,40 / 70 0,0,0', 'r_fore': '8 -96,0,0 / 60 -96,0,0 / 70 0,0,0', 'weapon': '8 20,0,0 / 60 20,0,0 / 70 0,0,0'})
    # blow with the shield: 11
    r.anim('bash', 28, {'chest': '7 4,-40,0 o / 11 10,40,0 i / 17 8,44,0 / 28 0,0,0', 'head': '7 0,30,0 / 11 0,-30,0 i / 28 0,0,0', 'l_arm': '7 -40,-20,-20 o / 11 -92,24,0 i / 17 -92,24,0 / 28 0,0,0', 'l_fore': '7 -90,0,0 o / 11 -20,0,0 i / 28 0,0,0', 'arm_s': '7 100,0,0 / 11 112,0,0 / 17 112,0,0 / 28 0,0,0', 'hips.p': f'7 0,-1,{3 * s} / 11 0,{-3 * s},{-7 * s} i / 17 0,{-3 * s},{-7 * s} / 28 0,0,0', 'l_leg': '11 -44,0,-4 i / 17 -44,0,-4 / 28 0,0,0', 'l_shin': '11 40,0,0 i / 17 40,0,0 / 28 0,0,0', 'r_leg': '11 34,0,4 i / 17 34,0,4 / 28 0,0,0'})
    # three lunges: 9, 17, 27
    st = lambda z, k: f'{z - 5} 30,10,16 o / {z} {-86 * k:.0f},-8,0 i'; r.anim('flurry', 42, {'r_arm': ' / '.join((st(9, 1), st(17, 1), st(27, 1.02), '32 -88,-6,0', '42 0,0,0')), 'r_fore': ' / '.join(f'{z - 5} -100,0,0 o / {z} 0,0,0 i' for z in (9, 17, 27)) + ' / 42 0,0,0', 'weapon': ' / '.join(f'{z - 5} 70,0,0 / {z} 86,0,0 i' for z in (9, 17, 27)) + ' / 34 86,0,0 / 42 0,0,0', 'chest': ' / '.join(f'{z - 5} 0,34,0 o / {z} 12,-30,0 i' for z in (9, 17, 27)) + ' / 32 12,-30,0 / 42 0,0,0', 'head': ' / '.join(f'{z - 5} 0,-28,0 / {z} -10,26,0' for z in (9, 17, 27)) + ' / 42 0,0,0', 'l_leg': '9 -36,0,-4 / 17 -20,0,-4 / 27 -50,0,-4 i / 32 -50,0,-4 / 42 0,0,0', 'l_shin': '9 30,0,0 / 17 20,0,0 / 27 44,0,0 / 42 0,0,0', 'r_leg': '9 26,0,4 / 17 -10,0,4 / 27 40,0,4 i / 32 40,0,4 / 42 0,0,0', 'hips.p': f'9 0,{-2 * s},{-3 * s} / 27 0,{-4 * s},{-6 * s} i / 32 0,{-4 * s},{-6 * s} / 42 0,0,0', **{k: v.replace('60', '34') for k, v in guard(6, 34, 42).items()}}); return r
