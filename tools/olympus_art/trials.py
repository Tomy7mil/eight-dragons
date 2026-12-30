"""The trials of the heroes: Medusa, the lion of Nemea, the Chimera, Arachne, Talos and Cerberus. The Minotaur is in creatures.py."""
from creatures import *
from lesser import spider, spider_walk
from missiles import bone_mat


def add_wave(r, names, amp, phase, base=(0, 0, 0), anims=('idle', 'walk'), times=1):
    """a slow movement for more bones over the cycles that exist"""
    for a in anims:
        L = r.anims[a]['len']; b = r.anims[a]['bones']
        for i, n in enumerate(names): b.setdefault(n, {})['r'] = [[L * q / 8, *[base[k] + amp[k] * math.sin(math.tau * (times * q / 8 + phase(i) + 0.25 * (k == 2))) for k in range(3)], 'c'] for q in range(9)]


@creature
def medusa():
    s = 1.0; r = Rig('medusa'); sk = skin(ramp('24381c 42602e 66883e 8cac5a b4cc82 dcecb4'), 0.6, 0.1); sc = scales(ramp('0c1e10 163a1c 26602a 44883a 78b04c b8d878'), 4, 3, 0.5, belly=ramp('5c5a20 8c8a3a bcb860 e4e094 fcf8c8')); gold = metal(GOLD, 0.52); cl = cloth(ramp('1c0a2c 3a1650 5e2a7c 8848a8 b478cc'), 0.5, trim=GOLD, key=True, ragged=1); Y = lambda q: q * s
    o = humanoid(r, s, sk, 0.95, 'none', female=True, pelvis=sc); hd = head_man(r, s, sk, None, None, 'f8ff6a*', size=(8, 9.4, 8.4), brow='0c1e10')
    W, H, _ = hd['size']; r.decal(hd, 'n', round(W * 0.3), H - 2, ['mwmw'[:W - 2 * round(W * 0.3)]], {'m': '4a0c1c', 'w': 'f8f4e0'}); r.box('head', gold, (-4.4 * s, Y(59), -5 * s), (8.8 * s, 1.6 * s, 9.2 * s)); r.box('head', light(ramp('1c6428 3cb04a 8cf08c e8ffd8')), (-1 * s, Y(58.8), -5.6 * s), (2 * s, 2 * s, 1 * s)); r.box('head', sc, (-4.4 * s, Y(53), 0.8 * s), (8.8 * s, 9 * s, 4 * s))
    # her hair: snakes that rise and hang on all sides
    hs = [scales(ramp('0a2410 145020 288038 58b04c a4dc74'), 3, 2, 0.55), scales(ramp('24200a 4c4616 7c7628 aca444 dcd47c'), 3, 2, 0.55)]; snakes = []
    for i in range(13):
        a = i * math.tau / 13; ring = 0 if i % 2 else 1; x, z = math.sin(a) * (3.4 - ring * 0.6) * s, (0.2 - math.cos(a) * 3.2) * s; p = 'head'; q = (x, Y(60.4 + ring), z); names = []
        out = (math.degrees(-math.cos(a) * 0.95), 0, math.degrees(math.sin(a) * 0.95)); m = hs[i % 2]
        if z > 1.8 * s: out = (150 + 12 * ring, 0, out[2] * 0.5)
        rx, rz = (out[0] * (0.7 if z <= 1.8 * s else 1), out[2] * 0.7)
        for j in range(3):
            n = r.bone(f'hair{i}_{j}', p, q, (rx, 0, rz) if j == 0 else ((-18 if z <= 1.8 * s else -22) * (1 if z > -1 * s else -1.4), 0, -rz * 0.45)); w = (2.1 - j * 0.25) * s; r.box(n, m, (q[0] - w / 2, q[1] - 0.2 * s, q[2] - w / 2), (w, 3.7 * s, w)); p = n; q = (q[0], q[1] + 3.3 * s, q[2]); names.append(n)
        serpent_head(r, p, q, 0.72 * s, m, name=f'hair{i}_h', r0=(12, 0, 0)); snakes.append(names)
    # dress of the temple, jewels and bracers with snakes
    r.box('chest', cl, (-7.9 * s, Y(37), -5.2 * s), (15.8 * s, 9.6 * s, 10.2 * s)); r.box('chest', gold, (-8.1 * s, Y(45.6), -5.5 * s), (16.2 * s, 1.6 * s, 10.8 * s)); r.box('torso', gold, (-6.2 * s, Y(33.6), -4.4 * s), (12.4 * s, 1.4 * s, 8.8 * s)); r.box('torso', cl, (-5.9 * s, Y(29.6), -4 * s), (11.8 * s, 8 * s, 8 * s))
    r.box('hips', gold, (-7.2 * s, Y(27.6), -5 * s), (14.4 * s, 2.4 * s, 10 * s)); skirt(r, s, cl, None, 28, 13, 15, 10.6); bracers(r, s, gold, o, 0.92, legs=False); pauldrons(r, s, sc, o, 0.85, layers=2)
    for n, sd in SIDES:
        for q in (-1.5, 0, 1.5): x = o[f'{n}_arm'][0]; r.box(f'{n}_hand', horn(ramp('0c1e10 26602a 78b04c')), (x + (q - 0.4) * s, Y(18.6), -2 * s), (0.8 * s, 4 * s, 0.8 * s))
    # the tail: down from the hips, then away over the floor in curves
    t1, (x, y, z) = snake(r, 'hips', sc, (0, Y(27), 0.4 * s), 2, 9.4 * s, 13 * s, 13.4 * s, 'low', (-6, 0, 0), (22, 0, 0), 'down')
    bends = [18, 26, 20, -26, -34, -30, 10, 36, 34, 20, -20, -34]; tail, _ = snake(r, 'root', sc, (0, 6.6 * s, -5 * s), 12, 10 * s, 14 * s, 2.4 * s, 'tail', (0, 0, 0), (0, 0, 0), 'back', tip=horn(ramp('4a3010 80581c b8882c e0b850'), 1.6, axis=2))
    for i, n in enumerate(tail):
        t = i / 11; q = (14 + (2.4 - 14) * t) * s; b = r.bones[n]; base = r.bones[b['parent']]; dy = 0 if i == 0 else -(14 - 2.4) / 11 / 2 * s; b['r'] = (0, bends[i], 0); b['p'] = (b['p'][0], b['p'][1] + dy * i, b['p'][2])
        for k in r.boxes:
            if k['bone'] == n: k['lo'][1] += dy * i
    # the bow of a serpent of bronze
    bx = o['l_hand']; bw = metal(BRONZE, 0.52, 0.18); r.bone('bow', 'l_hand', bx); r.box('bow', wood(), (bx[0] - 1 * s, bx[1] - 3 * s, bx[2] - 1 * s), (2 * s, 6 * s, 2 * s))
    for sd in (-1, 1):
        p = 'bow'; q = (bx[0], bx[1] + sd * 2.8 * s, bx[2])
        for j, (l, an) in enumerate(((6, 24), (6, 22), (4.6, -34))): n = r.bone(f'bow{sd}{j}', p, q, (an * sd, 0, 0)); w = (1.7 - j * 0.3) * s; r.box(n, bw, (q[0] - w / 2, q[1] if sd > 0 else q[1] - l * s, q[2] - w / 2), (w, l * s, w)); p = n; q = (q[0], q[1] + sd * l * s, q[2])
    moves_humanoid(r, idle=70, walk=36)
    r.wave('walk', 36, {'hips': ((0, 9, 3), 0, (4, 0, 0)), 'chest': ((0, -10, -2), 0, (4, 0, 0)), 'head': ((0, 5, 0), 0, (-4, 0, 0)), 'r_arm': ((8, 0, 4), 0.1, (-14, 0, 12)), 'l_arm': ((8, 0, 4), 0.6, (-14, 0, -12)), 'r_fore': ((5, 0, 0), 0.2, (-34, 0, 0)), 'l_fore': ((5, 0, 0), 0.7, (-34, 0, 0)), 'skirt_f': ((5, 0, 0), 0.2), 'skirt_b': ((5, 0, 0), 0.6)})
    for i, n in enumerate(tail[1:]): r.anims['walk']['bones'][n] = {'r': [[36 * q / 8, 0, 20 * math.sin(math.tau * (q / 8 - i * 0.13)), 0, 'c'] for q in range(9)]}; r.anims['idle']['bones'][n] = {'r': [[70 * q / 8, 0, 4 * math.sin(math.tau * (q / 8 - i * 0.1)), 0, 'c'] for q in range(9)]}
    for i, names in enumerate(snakes): add_wave(r, names, (10, 0, 10), lambda j, i=i: i * 0.31 - j * 0.16)
    humanoid_moves(r, two=False, legs=False, s=s, sleep='stand')
    full = {'root': '4 0,30,0 / 8 0,40,0 / 18 0,-320,0 i / 30 0,-360,0 o'}; tl = {n: f'6 0,{-6 if i else 0},0 / 13 0,{14 if i > 2 else 4},0 / 20 0,{-10 if i > 2 else 0},0 / 30 0,0,0' for i, n in enumerate(tail)}
    r.anim('tail', 32, {'root': '8 0,44,0 o / 18 0,-330,0 i / 24 0,-360,0 o / 32 0,-360,0', **tl, 'chest': '8 0,-30,0 / 14 0,30,0 / 32 0,0,0', 'r_arm': '8 -40,0,40 / 18 -50,0,70 / 32 0,0,0', 'l_arm': '8 -40,0,-40 / 18 -50,0,-70 / 32 0,0,0'}); r.anims['tail']['bones']['root']['r'][-1] = [32, 0, -360, 0, 's']
    for f in r.anims['tail']['bones']['root']['r']: f[2] = f[2]
    r.anim('lunge', 28, {'hips.p': '9 0,1,7 o / 12 0,-7,-16 i / 17 0,-7,-15 / 28 0,0,0', 'hips': '9 -12,0,0 o / 12 34,0,0 i / 17 32,0,0 / 28 0,0,0', 'chest': '9 -16,0,0 o / 12 22,0,0 i / 17 20,0,0 / 28 0,0,0', 'head': '9 10,0,0 / 12 -40,0,0 i / 17 -38,0,0 / 28 0,0,0', 'r_arm': '9 -150,0,30 o / 12 -60,-24,0 i / 17 -40,-30,0 / 28 0,0,0', 'l_arm': '9 -150,0,-30 o / 12 -60,24,0 i / 17 -40,30,0 / 28 0,0,0', 'r_fore': '9 -50,0,0 / 12 -10,0,0 / 28 0,0,0', 'l_fore': '9 -50,0,0 / 12 -10,0,0 / 28 0,0,0', **{f'hair{i}_0': '9 -10,0,0 / 12 40,0,0 i / 17 36,0,0 / 28 0,0,0' for i in range(13)}})
    r.anim('bow', 34, {'chest': '6 0,52,0 / 17 0,56,0 / 26 0,52,0 / 34 0,0,0', 'head': '6 0,-46,0 / 26 0,-48,0 / 34 0,0,0', 'l_arm': '6 -92,48,0 / 26 -92,48,0 / 34 0,0,0', 'l_fore': '6 0,0,0 / 26 0,0,0 / 34 0,0,0', 'r_arm': '6 -88,-20,0 / 16 -92,-66,0 / 18 -92,-76,0 l / 21 -88,-20,0 / 23 -92,-70,0 / 25 -92,-76,0 l / 34 0,0,0', 'r_fore': '6 -40,0,0 / 16 -128,0,0 / 18 -110,0,0 l / 21 -40,0,0 / 23 -120,0,0 / 25 -100,0,0 l / 34 0,0,0', 'bow': '6 90,0,0 / 26 90,0,0 / 34 0,0,0'})
    r.anim('gaze', 74, {'chest': '10 -14,0,0 / 20 16,0,0 i / 64 18,0,0 / 74 0,0,0', 'head': '10 -24,0,0 / 20 -4,0,0 i / 28 -4,3,0 / 40 -4,-3,0 / 52 -4,3,0 / 64 -4,0,0 / 74 0,0,0', 'r_arm': '10 -110,-40,0 / 20 -40,0,76 i / 42 -46,0,82 / 64 -40,0,76 / 74 0,0,0', 'l_arm': '10 -110,40,0 / 20 -40,0,-76 i / 42 -46,0,-82 / 64 -40,0,-76 / 74 0,0,0', 'r_fore': '10 -90,0,0 / 20 -30,0,0 i / 64 -30,0,0 / 74 0,0,0', 'l_fore': '10 -90,0,0 / 20 -30,0,0 i / 64 -30,0,0 / 74 0,0,0', 'hips.p': '10 0,-1,2 / 20 0,3,-3 i / 64 0,3,-3 / 74 0,0,0',
        **{f'hair{i}_0': f'10 -14,0,0 / 20 {16 + i % 3 * 5},0,{(i % 5 - 2) * 6} i / 30 {8 + i % 3 * 5},0,{(i % 5 - 2) * -6} / 40 {18 + i % 3 * 5},0,{(i % 5 - 2) * 6} / 52 8,0,{(i % 5 - 2) * -6} / 64 18,0,0 / 74 0,0,0' for i in range(13)}})
    r.anim('dash', 30, {'hips.p': '8 0,-5,6 o / 11 0,-6,-8 i / 22 0,-6,-8 / 30 0,0,0', 'hips': '8 -6,0,0 / 11 46,0,0 i / 22 46,0,0 / 30 0,0,0', 'head': '8 0,0,0 / 11 -44,0,0 i / 22 -44,0,0 / 30 0,0,0', 'r_arm': '8 -30,0,20 / 11 60,0,20 i / 22 60,0,20 / 30 0,0,0', 'l_arm': '8 -30,0,-20 / 11 60,0,-20 i / 22 60,0,-20 / 30 0,0,0', **{n: f'8 0,{(-1) ** i * 16},0 / 13 0,{(-1) ** (i // 2) * 24},0 / 18 0,{-(-1) ** (i // 2) * 24},0 / 22 0,{(-1) ** (i // 2) * 16},0 / 30 0,0,0' for i, n in enumerate(tail) if i}})
    return r


def cat_head(r, name, parent, at, s, mat, mane=None, eyes='ffc23c*', r0=(0, 0, 0), jaw='jaw', nose='2a1210', teeth=True):
    x, y, z = at; r.bone(name, parent, at, r0); C = lambda m, dx, dy, dz, w, h, d, **k: r.box(name, m, (x + (dx - w / 2) * s, y + dy * s, z + dz * s), (w * s, h * s, d * s), **k); mz = metal(ramp('8a7a5c c4ae88 f0e6c8 ffffff'), 0.6)
    a = C(mat, 0, -4, -9, 11, 10, 10); C(mat, 0, -4.4, -14.6, 7.4, 6, 6.6); n = C(mat, 0, 0.4, -15.4, 4.4, 2.4, 7); r.decal(n, 'n', 0, 0, ['k' * n['size'][0]] * 2, {'k': nose}); C(mat, 0, 4.4, -9.8, 10, 2.6, 7)
    W = a['size'][0]; H = a['size'][1]; q = max(2, round(W * 0.26)); j = round(H * 0.3); r.decal(a, 'n', 0, j, ['b' * (q + 1) + '.' * (W - 2 * q - 2) + 'b' * (q + 1), 'be' + 'e' * (q - 2) + 'k' * 1 + '.' * (W - 2 * q - 2) + 'k' + 'e' * (q - 2) + 'eb'], {'b': '1a0c08', 'e': eyes, 'k': '1a0c08'})
    D = a['size'][2]
    for sd, side in ((-1, 'w'), (1, 'e')): r.decal(a, side, 0 if sd > 0 else -1, j + 1, ['ee' if D > 6 else 'e'], {'e': eyes}); r.tilt(name, mat, (x + sd * 4.2 * s, y + 5.4 * s, z - 3 * s), (0, sd * -14, sd * 16), (-1.9 * s, 0, -1 * s), (3.8 * s, 4.2 * s, 2 * s), name=f'{name}_ear{sd}')
    r.bone(jaw, name, (x, y - 2.6 * s, z - 7 * s)); r.box(jaw, mat, (x - 3.3 * s, y - 6 * s, z - 13.6 * s), (6.6 * s, 2.4 * s, 9 * s)); r.box(jaw, mane or mat, (x - 2 * s, y - 8.4 * s, z - 12.6 * s), (4 * s, 3 * s, 4 * s)); r.box(jaw, skin(ramp('4a0c14 8a2430 c44a50 e88078')), (x - 1.8 * s, y - 3.9 * s, z - 12.6 * s), (3.6 * s, 0.8 * s, 7 * s))
    if teeth:
        for sd in (-1, 1): r.box(name, mz, (x + sd * 2.8 * s - 0.6 * s, y - 6.4 * s, z - 14.2 * s), (1.2 * s, 2.6 * s, 1.2 * s)); r.box(jaw, mz, (x + sd * 2.2 * s - 0.5 * s, y - 3.8 * s, z - 13.2 * s), (1 * s, 1.9 * s, 1 * s))
    return a


def mane(r, bone, at, s, mat, rings=((-1, 10, 10, 0), (3.4, 12, 11.5, 1), (8, 12.5, 12.5, 2)), n=11):
    """locks around the neck, longer below; rings: how far back, radius, length, which"""
    x, y, z = at
    for dz, rad, length, k in rings:
        for i in range(n):
            a = (i + 0.5 * (k % 2)) * math.tau / n; cx, cy = math.sin(a), math.cos(a); L = length * (1.25 if cy < -0.3 else 1) * s; w = 5.2 * rad / 10 * s
            b = r.bone(f'mane{k}_{i}', bone, (x + cx * rad * 0.42 * s, y + cy * rad * 0.42 * s, z + dz * s), (0, 0, math.degrees(a))); p = r.bones[b]['p']; q = r.tilt(b, mat, p, (-34 - 6 * (i % 2), 0, 0), (-w / 2, 0, -1.2 * s), (w, L, 2.8 * s), name=f'lock{k}_{i}')


@creature
def nemean_lion():
    s = 1.0; r = Rig('nemean_lion'); gold = fur(ramp('3c1e08 744012 b0701e dc9e34 f6cc64 fff0b0'), 0.52, 3.4, back=(22, 40, 0.1)); mn = hair(ramp('200a04 4a1a08 80340e b85a18 e08c30 f8c060'), 0.5, 5, curl=0.5); claw = metal(SILVER, 0.66)
    q = quadruped(r, s, gold, 40, 24, chest=(17, 17), rump=(14, 14), leg=7, claws=claw); x, y, z = q['neck']; r.bone('neck', 'front', (0, y, z + 4), (-10, 0, 0)); r.box('neck', gold, (-6, y - 6, z - 6), (12, 13, 12)); cat_head(r, 'head', 'neck', (0, y + 3.4, z - 5), 1.08, gold, mn, r0=(10, 0, 0)); mane(r, 'neck', (0, y + 1, z - 5), 1.1, mn)
    r.box('front', mn, (-6.4, y + 1, z + 2), (12.8, 7.4, 15)); r.box('front', mn, (-6, y - 17, z), (12, 8, 11)); t, end = snake(r, 'back', gold, q['tail'], 5, 7, 4, 2.6, 'tail', (-34, 0, 0), (12, 0, 0)); r.c(t[-1], mn, (0, end[1], end[2] + 1), (5, 5, 7))
    moves_quadruped(r, 24, 34, tail=t, necks=('neck',)); quad_moves(r, 15, necks=('neck',), tail=t); return r


@creature
def chimera():
    s = 1.0; r = Rig('chimera'); body = fur(ramp('1c0a08 40160e 742a14 a8481c d47430 f0aa58'), 0.48, 3.4, stripes=(9, 0.14)); mn = mix(hair(ramp('140404 380a06 741a08 c03a0c f07820 ffc850'), 0.5, 5, curl=0.5), light(LAVA, 0.55, scale=3), lambda f: noise(f.p, 4, 77) > 0.74); goat = fur(ramp('2c2830 544e58 86808a b4aeb6 dcd8dc f8f6f4'), 0.55, 4); sc = scales(ramp('18200a 34420e 5a6e18 8a9c2c bcc850 e8ec90'), 3, 3); claw = horn(ramp('0c0608 2a1614 5c3020 9c6038'))
    q = quadruped(r, s, body, 42, 26, chest=(18, 18), rump=(15, 15), leg=7.4, claws=claw); x, y, z = q['neck']; r.bone('neck', 'front', (0, y, z + 4), (-6, 0, 0)); r.box('neck', body, (-6, y - 6, z - 6), (12, 13, 12)); cat_head(r, 'head', 'neck', (0, y + 3, z - 5), 1.1, body, mn, 'ffea6a*', r0=(8, 0, 0)); mane(r, 'neck', (0, y + 1, z - 5), 1.12, mn)
    for sd in (-1, 1): h = r.tilt('head', horn(), (sd * 3.6, y + 10, z - 9), (-34, 0, sd * 16), (-1.6, 0, -1.6), (3.2, 7, 3.2), name=f'lhorn{sd}'); r.tilt(h, horn(), (sd * 3.6, y + 16.4, z - 9), (-34, 0, 0), (-1.1, 0, -1.1), (2.2, 6, 2.2), name=f'lhorn{sd}b')
    # the goat that rises from its back
    H = q['H']; r.bone('gneck', 'front', (0, H + 8, 13), (-6, 0, 0)); r.box('gneck', goat, (-3.6, H + 4, 9), (7.2, 11, 8)); r.bone('gneck2', 'gneck', (0, H + 14, 13), (14, 0, 0)); r.box('gneck2', goat, (-3, H + 13, 10), (6, 11, 6)); r.bone('ghead', 'gneck2', (0, H + 23, 13), (0, 0, 0)); g = r.box('ghead', goat, (-3.4, H + 21, 5), (6.8, 7, 9)); r.box('ghead', goat, (-2.4, H + 20.4, -0.6), (4.8, 5, 6.4)); W = g['size'][0]
    for side, at in (('w', 2), ('e', 5)): r.decal(g, side, at, 1, ['ee', 'ek'], {'e': 'ff9a3c*', 'k': '1a0808'})
    r.bone('gjaw', 'ghead', (0, H + 21, 6)); r.box('gjaw', goat, (-1.9, H + 18.8, 0.2), (3.8, 2, 7)); r.tilt('gjaw', hair(ramp('544e58 86808a b4aeb6 f8f6f4')), (0, H + 19, 2), (10, 0, 0), (-1.2, -6, -1), (2.4, 6, 2), name='gbeard')
    for sd in (-1, 1):
        p = r.bone(f'ghorn{sd}', 'ghead', (sd * 1.9, H + 27.4, 9), (-30, 0, sd * 12)); k = (sd * 1.9, H + 27.4, 9)
        for i in range(4): w = 2.8 - i * 0.45; r.box(p, horn(rings=2), (k[0] - w / 2, k[1] - 0.4, k[2] - w / 2), (w, 5, w)); k = (k[0], k[1] + 4.4, k[2]); p = r.bone(f'ghorn{sd}_{i}', p, k, (-30, 0, sd * 5)) if i < 3 else p
        r.tilt('ghead', goat, (sd * 3.2, H + 25, 11), (0, sd * 24, sd * 16), (0 if sd > 0 else -4.6, -1, -0.6), (4.6, 2.2, 1.2), name=f'gear{sd}')
    # and the serpent that is its tail
    t, end = snake(r, 'back', sc, q['tail'], 7, 7, 5.2, 3.8, 'tail', (64, 0, 0), (4, 0, 0))
    for i, n in enumerate(t[3:]): r.bones[n]['r'] = (22, 0, 0)
    sn = serpent_head(r, t[-1], (0, end[1], end[2]), 2.1, sc, 'ff5a2a*', name='shead', r0=(-44, 180, 0)); r.bone('sjaw', 'shead', (0, end[1] - 1, end[2])); r.box('sjaw', sc, (-2.8, end[1] - 4.2, end[2] - 10), (5.6, 1.8, 10))
    moves_quadruped(r, 24, 34, tail=t, necks=('neck', 'gneck')); quad_moves(r, 16, necks=('neck',), tail=t)
    add_wave(r, ['gneck', 'gneck2', 'ghead'], (4, 6, 3), lambda i: 0.4 - 0.12 * i); add_wave(r, ['shead'], (8, 14, 0), lambda i: 0.1)
    # the goat calls the earthquake: 18
    r.anim('goat', 40, {'gneck': '10 -24,0,0 o / 18 26,0,0 i / 28 20,0,0 / 40 0,0,0', 'gneck2': '10 -20,0,0 o / 18 24,0,0 i / 28 20,0,0 / 40 0,0,0', 'ghead': '10 -20,0,0 o / 18 20,0,0 i / 28 10,0,0 / 40 0,0,0', 'gjaw': '8 30,0,0 / 22 30,0,0 / 40 0,0,0', 'body.p': '10 0,1,0 / 18 0,-4,0 i / 28 0,-4,0 / 40 0,0,0', 'head': '18 14,0,0 / 40 0,0,0', 'fr_leg': '10 -40,0,6 / 18 -12,0,6 i / 40 0,0,0', 'fr_shin': '10 50,0,0 / 18 0,0,0 i / 40 0,0,0'})
    # the serpent looks over the back and spits: 14 and 22
    r.anim('spit', 40, {**{n: f'9 {-14 if i > 1 else -22},0,0 o / 14 {8 if i > 1 else -10},0,0 i / 18 -10,0,0 / 22 {8 if i > 1 else -10},0,0 i / 30 0,0,0 / 40 0,0,0' for i, n in enumerate(t)}, 'shead': '9 -20,0,0 / 14 16,0,0 i / 18 -14,0,0 / 22 16,0,0 i / 40 0,0,0', 'sjaw': '9 40,0,0 / 24 40,0,0 / 40 0,0,0', 'head': '14 14,0,0 / 26 14,0,0 / 40 0,0,0', 'front': '14 8,0,0 / 26 8,0,0 / 40 0,0,0'}); return r


def dog_head(r, name, parent, at, s, mat, eyes, r0=(0, 0, 0), jaw='jaw', dark=None):
    x, y, z = at; r.bone(name, parent, at, r0); C = lambda b, m, dx, dy, dz, w, h, d: r.box(b, m, (x + (dx - w / 2) * s, y + dy * s, z + dz * s), (w * s, h * s, d * s)); tooth = metal(ramp('8a7a5c c4ae88 f0e6c8 ffffff'), 0.6)
    a = C(name, mat, 0, -4, -8, 10, 9, 9); b = C(name, mat, 0, -2.6, -16.6, 6.4, 5, 9); C(name, plain('0a0608'), 0, 0.8, -17.2, 3.4, 2.2, 2); C(name, mat, 0, 3.6, -8.8, 9, 2.4, 5); W = a['size'][0]
    r.decal(a, 'n', 0, 2, ['bb' + '.' * (W - 4) + 'bb', 'eee' + '.' * (W - 6) + 'eee', '.ee' + '.' * (W - 6) + 'ee.'], {'b': '050308', 'e': eyes})
    for sd, side in ((-1, 'w'), (1, 'e')): r.decal(a, side, 0 if sd > 0 else -1, 3, ['ee'], {'e': eyes}); e = r.tilt(name, mat, (x + sd * 3.6 * s, y + 4.6 * s, z - 2.4 * s), (-16, sd * -10, sd * 14), (-1.6 * s, 0, -1 * s), (3.2 * s, 4 * s, 2 * s), name=f'{name}_ear{sd}'); r.box(e, mat, (x + sd * 3.6 * s - 0.9 * s, y + 8.4 * s, z - 3.2 * s), (1.8 * s, 2.6 * s, 1.6 * s))
    r.bone(jaw, name, (x, y - 2.4 * s, z - 6 * s)); C(jaw, mat, 0, -5, -15.6, 5.4, 2.4, 11); C(jaw, light(ramp('0a5a5a 1a9c94 3fe0d0 b8fff4'), 0.5), 0, -2.9, -14, 3, 0.7, 9)
    for sd in (-1, 1):
        for i, dz in enumerate((-16, -13, -10)): r.box(name, tooth, (x + sd * 2.6 * s - 0.5 * s, y - (4.6 if i == 0 else 3.9) * s, z + dz * s), (1 * s, (2.4 if i == 0 else 1.5) * s, 1.1 * s)); r.box(jaw, tooth, (x + sd * 2.1 * s - 0.4 * s, y - 3 * s, z + (dz + 1.2) * s), (0.9 * s, 1.6 * s, 0.9 * s))
    return a


@creature
def cerberus():
    s = 1.0; r = Rig('cerberus'); soul = ramp('0a5a5a 1a9c94 3fe0d0 b8fff4'); hide = fur(ramp('07060c 14121c 262232 3c364c 5a526c 80789a'), 0.46, 3.2); hd = skin(ramp('07060c 16131f 2a2538 443c56 686080 9c94b4'), 0.45, 0.2, veins=(soul, 8, 0.045, 0.42)); mn = hair(ramp('050408 100e18 201c2c 383248 5a5270'), 0.5, 5); iron = metal(IRON, 0.5, rivets=True)
    q = quadruped(r, s, hd, 46, 30, chest=(24, 21), rump=(17, 17), leg=8.6, claws=horn(ramp('0c0a14 2a2438 5a5270 a8a0c0'))); x, y, z = q['neck']; tails = []; heads = []; necks = []; jaws = []
    for i, (nx, ry, ny) in enumerate(((0, 0, 4), (-8.4, 30, 0), (8.4, -30, 0))):
        n = r.bone(f'neck{i}', 'front', (nx, y + ny, z + 5), (-38 if i == 0 else -20, ry, 0)); r.box(n, hd, (nx - 5, y + ny - 6, z - 9), (10, 12, 16)); r.box(n, mn, (nx - 4, y + ny + 4, z - 6), (8, 4.4, 14)); r.box(n, iron, (nx - 5.6, y + ny - 6.6, z - 4), (11.2, 13.2, 3)); nm = 'head' if i == 0 else f'head{i}'; jw = 'jaw' if i == 0 else f'jaw{i}'
        for sd in (-1, 1): r.tilt(n, metal(SILVER, 0.6), (nx + sd * 5.4, y + ny + 2, z - 2.5), (0, 0, sd * -90), (-0.8, 0, -0.8), (1.6, 3.4, 1.6))
        dog_head(r, nm, n, (nx, y + ny + 1.6, z - 9), 1.16 if i == 0 else 1.0, hide, '3fe0d0*', (42 if i == 0 else 22, 0, 0), jw); heads.append(nm); necks.append(n); jaws.append(jw)
    r.box('front', mn, (-7, y + 4, z + 6), (14, 5, 16)); r.box('body', mn, (-4.6, q['H'] + 9, -5), (9.2, 3.6, 16)); snake(r, 'neck0', iron, (0, y - 4, z - 5), 4, 4, 2.4, 2.4, 'chain', direction='down', bend=(0, 90, 0))
    for j, (tx, ry) in enumerate(((-3, -18), (0, 0), (3, 18))): t, end = snake(r, 'back', scales(ramp('0c1a14 163424 26583a 48885a 84c088'), 3, 2), (tx, q['tail'][1], q['tail'][2]), 4, 6, 3.6, 2.4, f'tail{j}_', (-36, ry, 0), (6, ry * 0.4, 0)); serpent_head(r, t[-1], (tx, end[1], end[2]), 1.2, scales(ramp('0c1a14 163424 26583a 48885a 84c088'), 3, 2), '3fe0d0*', name=f'thead{j}', r0=(0, 180, 0)); tails += t
    moves_quadruped(r, 24, 32, tail=tails, heads=heads, necks=necks); quad_moves(r, 19, heads, jaws, necks, tails)
    # each head bites in its turn: 10, 16, 22
    k = lambda i, a, z0: {f'neck{i}': f'{z0 - 5} -20,0,0 o / {z0} 26,0,0 i / {z0 + 4} 22,0,0 / {z0 + 10} 0,0,0', ('head' if i == 0 else f'head{i}'): f'{z0 - 5} -14,0,0 o / {z0} 4,0,0 i / {z0 + 10} 0,0,0', ('jaw' if i == 0 else f'jaw{i}'): f'{z0 - 5} 46,0,0 o / {z0 - 1} 46,0,0 / {z0 + 1} 0,0,0 i'}
    r.anim('bites', 36, {**k(1, 0, 10), **k(2, 0, 16), **k(0, 0, 22), 'body.p': '10 0,-1,-3 / 16 0,-1,-6 / 22 0,-2,-10 i / 28 0,-1,-8 / 36 0,0,0', 'front': '5 -8,0,0 / 10 6,8,0 / 16 6,-8,0 / 22 12,0,0 i / 36 0,0,0', 'fr_leg': '10 -20,0,0 / 16 0,0,0 / 22 -26,0,0 / 36 0,0,0', 'fl_leg': '10 0,0,0 / 16 -20,0,0 / 22 -10,0,0 / 36 0,0,0'}); return r


@creature
def arachne():
    s = 1.15; r = Rig('arachne'); sh = chitin(ramp('060409 120c1c 221634 3a2656 60448a a084cc'), base=0.45); soft = mix(fur(ramp('0a0612 180e28 2c1a48 482c70 704c9c a884cc'), 0.46, 2.4), light(ramp('4a1a7c 8238b2 b88cf0 e8d4ff'), 0.6), lambda f: (f.y > 14) & (np.abs(np.abs(f.x) - 3 - 1.6 * np.sin(f.z * 0.55)) < 0.7)); sk = skin(ramp('3a2c4c 685474 967e9e c4aec4 e6d6e2 fcf4f8'), 0.6); cl = cloth(ramp('1c0828 3c1254 641e84 9438b0 c870d8'), 0.5, trim=SILVER, key=True)
    spider(r, s * 1.5, sh, soft, sh, None, 1.2, head=False); base = 12 * s * 1.5 - 25 * s; z0 = -7.4 * s * 1.5
    # the upper half is still a woman; it goes on where the head of the spider would be
    b2 = Rig('x'); k = 0.92 * s; o = humanoid(b2, k, sk, 0.94, 'none', female=True); head_man(b2, k, sk, None, None, 'd8a0f0*', size=(8, 9.4, 8.4), brow='2c1a48'); hr = hair(ramp('0a0610 1a1028 302044 503868 806098'), 0.5, 8)
    cuirass(b2, k, cl, o, 0.95, female=True, trim=metal(SILVER)); Y = lambda q: q * k
    b2.box('head', hr, (-4.6 * k, Y(58.4), -4.8 * k), (9.2 * k, 4 * k, 9.4 * k)); b2.box('head', hr, (-4.6 * k, Y(50), 1.6 * k), (9.2 * k, 10 * k, 3.6 * k))
    for i, x in enumerate((-3, 0, 3)): b2.tilt('head', hr, (x * k, Y(53), 4 * k), (12, 0, x * 2), (-1.8 * k, -17 * k, -1 * k), (3.6 * k, 18 * k, 2 * k), name=f'lock{i}')
    for sd in (-1, 1):
        for j, (h, a) in enumerate(((7, 20), (5, 44))): b2.tilt('head', metal(SILVER, 0.6), (sd * (2 + j * 2) * k, Y(61.6 - j), -2 * k), (-14, 0, sd * a), (-0.7 * k, 0, -0.7 * k), (1.4 * k, h * k, 1.4 * k), name=f'crown{sd}{j}')
    e = [q for q in b2.boxes if q['bone'] == 'head'][0]; W = e['size'][0]; b2.decal(e, 'n', 1, 2, ['e.' + '.' * (W - 6) + '.e'] if W > 6 else ['e' * 2], {'e': 'ff4a8a*'}); pauldrons(b2, k, sh, o, 0.82, layers=2, spike=metal(SILVER)); bracers(b2, k, sh, o, 0.9, legs=False)
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]
        for q in (-1.5, 0, 1.5): b2.box(f'{n}_hand', metal(SILVER, 0.6), (x + (q - 0.4) * k, Y(17), -2 * k), (0.8 * k, 5.4 * k, 0.8 * k))
    for n, sd in SIDES:   # four thin arms more, of a spider, from her back
        for j in (0, 1): a = b2.bone(f'{n}_x{j}', 'chest', (sd * 5 * k, Y(47 - j * 5), 4 * k), (0, sd * 40, sd * (-50 + j * 34))); b2.box(a, sh, (sd * 5 * k if sd > 0 else sd * 5 * k - 13 * k, Y(46 - j * 5), 3 * k), (13 * k, 2 * k, 2 * k)); c = b2.bone(f'{n}_y{j}', a, (sd * 17.4 * k, Y(47 - j * 5), 4 * k), (0, sd * -100, sd * 16)); b2.box(c, sh, (sd * 17.4 * k if sd > 0 else sd * 17.4 * k - 14 * k, Y(46.4 - j * 5), 3.4 * k), (14 * k, 1.4 * k, 1.4 * k)); b2.box(c, metal(SILVER, 0.6), (sd * 31.4 * k if sd > 0 else sd * 31.4 * k - 4 * k, Y(46.8 - j * 5), 3.8 * k), (4 * k, 0.8 * k, 0.8 * k))
    dy = 9 * s * 1.5 + 4 - Y(25); off = len(r.boxes)
    for n, b in b2.bones.items(): p = (b['p'][0], b['p'][1] + dy, b['p'][2] + z0 + 3) if n != 'root' else (0, 9 * s * 1.5, z0 + 3); r.bones['waist' if n == 'root' else n] = dict(parent='body' if n == 'root' else 'waist' if b['parent'] == 'root' else b['parent'], p=p, r=b['r'])
    for q in b2.boxes: q['lo'] = [q['lo'][0], q['lo'][1] + dy, q['lo'][2] + z0 + 3]; q['id'] += off; q['bone'] = 'waist' if q['bone'] == 'root' else q['bone']; r.boxes.append(q)
    r.decals += [(i + off, *d) for i, *d in b2.decals]
    moves_humanoid(r, idle=60); w = r.anims.pop('idle')['bones']; spider_walk(r, 'walk', 20, 18, 14); r.wave('idle', 60, {'body.p': ((0, 0.8, 0), 0), 'abdomen': ((3, 2, 0), 0.2), **{f'{n}{i}_b': ((0, 0, 2), i * 0.13) for n in 'rl' for i in range(4)}, **{f'{n}_y{j}': ((0, 14, 0), 0.2 * j) for n in 'rl' for j in (0, 1)}}); r.anims['idle']['bones'].update({k2: v for k2, v in w.items() if k2 not in r.anims['idle']['bones']})
    r.anims['walk']['bones'].update({k2: v for k2, v in r.anims['idle']['bones'].items() if k2 in ('chest', 'head', 'r_arm', 'l_arm', 'r_fore', 'l_fore')})
    for b in ('chest', 'head', 'r_arm', 'l_arm', 'r_fore', 'l_fore'): r.anims['walk']['bones'][b] = {c: [[f[0] / 3, *f[1:]] for f in fr] for c, fr in r.anims['idle']['bones'][b].items()}
    keep = {k2: dict(v) for k2, v in r.anims.items()}; humanoid_moves(r, two=False, legs=False, s=s, sleep='stand')
    legs = lambda f: {f'{n}{i}_{c}': f(i, sd, c) for i in range(4) for n, sd in SIDES for c in 'ab'}; curl = lambda t, k2: legs(lambda i, sd, c: f'{t} 0,0,{sd * (-26 if c == "a" else 34) * k2:.0f}')
    # two legs that nail the floor: 14 and 22
    r.anim('stab', 36, {'body': '9 -26,0,0 o / 14 10,0,0 i / 18 -14,0,0 o / 22 12,0,0 i / 28 8,0,0 / 36 0,0,0', 'r0_a': '9 0,20,-60 o / 14 0,34,6 i / 22 0,20,0 / 36 0,0,0', 'r0_b': '9 0,0,-30 / 14 0,0,-34 i / 36 0,0,0', 'l0_a': '9 0,0,40 / 14 0,0,60 / 18 0,-20,70 o / 22 0,-34,-6 i / 28 0,-34,-6 / 36 0,0,0', 'l0_b': '14 0,0,20 / 18 0,0,30 / 22 0,0,34 i / 36 0,0,0', 'chest': '9 -10,0,0 / 14 16,0,0 i / 22 18,0,0 / 36 0,0,0', 'r_arm': '9 -60,0,40 / 22 -20,0,50 / 36 0,0,0', 'l_arm': '9 -60,0,-40 / 22 -20,0,-50 / 36 0,0,0'})
    # weaves with all arms and throws the web: 16
    r.anim('weave', 38, {'chest': '8 -10,20,0 / 12 -14,-20,0 / 16 18,0,0 i / 26 14,0,0 / 38 0,0,0', 'r_arm': '8 -90,-30,0 / 12 -110,10,0 / 16 -86,0,20 i / 26 -84,0,24 / 38 0,0,0', 'l_arm': '8 -110,-10,0 / 12 -90,30,0 / 16 -86,0,-20 i / 26 -84,0,-24 / 38 0,0,0', 'r_fore': '8 -60,0,0 / 12 -40,0,0 / 16 0,0,0 i / 38 0,0,0', 'l_fore': '8 -40,0,0 / 12 -60,0,0 / 16 0,0,0 i / 38 0,0,0', 'abdomen': '12 30,0,0 / 16 -30,0,0 i / 38 0,0,0', **{f'{n}_x{j}': f'8 0,{sd * 20},{sd * 10} / 12 0,{sd * -10},0 / 16 0,{sd * 50},{sd * 16} i / 38 0,0,0' for n, sd in SIDES for j in (0, 1)}})
    # jumps to the roof of her hall, or on somebody: 10 to 30
    r.anim('jump', 46, {'body.p': '9 0,-8,0 o / 12 0,6,0 / 26 0,2,0 / 30 0,-8,0 i / 36 0,-7,0 / 46 0,0,0', 'body': '9 8,0,0 / 13 -30,0,0 o / 30 10,0,0 i / 46 0,0,0', **legs(lambda i, sd, c: f'9 0,0,{sd * (-24 if c == "a" else 20)} / 13 0,0,{sd * (30 if c == "a" else -30)} o / 24 0,0,{sd * (10 if c == "a" else 10)} / 30 0,0,{sd * (-24 if c == "a" else 20)} i / 46 0,0,0'), 'r_arm': '13 -150,0,30 / 30 -40,0,40 i / 46 0,0,0', 'l_arm': '13 -150,0,-30 / 30 -40,0,-40 i / 46 0,0,0', 'chest': '9 20,0,0 / 13 -16,0,0 / 30 30,0,0 i / 46 0,0,0'})
    for nm, more in (('stun', {'body.p': '8 0,-13,0', **curl(8, 1), 'abdomen': '8 14,0,0'}), ('death', {'body.p': '10 0,-6,0 / 40 0,-17,0 i', 'body': '10 -20,0,0 / 40 0,0,0', **legs(lambda i, sd, c: f'10 0,0,{sd * (-50 if c == "a" else 30)} / 44 0,0,{sd * (-46 if c == "a" else 96)}'), 'abdomen': '40 16,0,0'}), ('sleep', {'body.p': '0 0,-12,0', **curl(0, 1), 'r_arm': '0 -50,-30,0', 'l_arm': '0 -50,30,0'}), ('wake', {'body.p': '0 0,-12,0 / 10 0,-12,0 / 20 0,2,0 o / 56 0,0,0', **legs(lambda i, sd, c: f'0 0,0,{sd * (-26 if c == "a" else 34)} / 10 0,0,{sd * (-26 if c == "a" else 34)} / 22 0,0,0 o'), 'body': '12 0,0,0 / 24 -18,0,0 o / 44 -16,0,0 / 56 0,0,0', 'r0_a': '0 0,0,26 / 24 0,0,50 o / 44 0,0,50 / 56 0,0,0', 'l0_a': '0 0,0,-26 / 24 0,0,-50 o / 44 0,0,-50 / 56 0,0,0'}), ('phase', {'body.p': '14 0,-9,0 / 28 0,-10,0 / 34 0,5,0 o / 60 0,0,0', **legs(lambda i, sd, c: f'14 0,0,{sd * (-20 if c == "a" else 26)} / 28 0,0,{sd * (-22 if c == "a" else 28)} / 34 0,0,0 o'), 'body': '34 -22,0,0 i / 48 -18,0,0 / 60 0,0,0'})):
        old = r.anims[nm]; r.anim(nm, old['len'], {**{(b if c == 'r' else f'{b}.{c}'): [(f[0], f[1:4], f[4]) for f in fr] for b, ch in old['bones'].items() if b != 'hips' for c, fr in ch.items()}, **more}, hold=old['hold'])
    return r


@creature
def talos():
    s = 1.9; r = Rig('talos'); bz = metal(BRONZE, 0.47, 0.26, rivets=True, hammered=0.16); dk = metal(BRONZE, 0.33, 0.42); gd = metal(GOLD, 0.53, engraved='key'); hot = light(LAVA, 0.64, scale=4); vein = metal(BRONZE, 0.47, 0.2, veins=(LAVA, 13, 0.035, 0.4)); Y = lambda q: q * s
    o = humanoid(r, s, vein, 1.12, 'man', vein, dk, belly=bz, hands=bz, pelvis=dk); corinthian(r, s, bz, None, eyes='ffcc4a*'); B = 1.12 * s
    for i, (z, h) in enumerate(((-5.6, 3), (-3, 4.6), (0, 5.4), (3, 4.6), (5.4, 3))): r.box('head', gd, (-0.9 * s, Y(62), (z - 1.3) * s), (1.8 * s, h * s, 2.6 * s))
    for sd in (-1, 1): r.tilt('head', gd, (sd * 5 * s, Y(58), 0), (0, 0, sd * -30), (-0.6 * s, 0, -3 * s), (1.2 * s, 7 * s, 5 * s), name=f'fin{sd}')
    r.box('chest', dk, (-3.4 * s, Y(39.4), -7.4 * s), (6.8 * s, 7.8 * s, 2.4 * s)); r.box('chest', hot, (-2.4 * s, Y(40.6), -8 * s), (4.8 * s, 5 * s, 1.4 * s)); [r.box('chest', gd, (-3.8 * s, Y(q), -8.2 * s), (7.6 * s, 0.9 * s, 1.8 * s)) for q in (39.2, 42.7, 46.4)]
    for i in range(4): r.box('torso', gd, (-(6.2 - i * 0.1) * B, Y(30.4 + i * 2), -4.1 * B), (12.4 * B, 0.7 * s, 8.2 * B))
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.tilt('chest', dk, (sd * 4.6 * s, Y(48), 5 * s), (-16, 0, sd * -12), (-1.3 * s, 0, -1.3 * s), (2.6 * s, 9 * s, 2.6 * s), name=f'pipe{sd}'); r.box(f'pipe{sd}', gd, (sd * 4.6 * s - 1.7 * s, Y(55.6), 3.3 * s), (3.4 * s, 1.4 * s, 3.4 * s))
        r.box(f'{n}_fore', gd, (x - 3.9 * s, Y(33), -4 * s), (7.8 * s, 1.6 * s, 8 * s)); r.box(f'{n}_fore', bz, (x - 3.7 * s, Y(26), -3.8 * s), (7.4 * s, 7 * s, 7.6 * s)); r.box(f'{n}_hand', dk, (x - 3.4 * s, Y(20.6), -3.6 * s), (6.8 * s, 5.8 * s, 7.2 * s))
        for q in range(4): r.box(f'{n}_hand', bz, (x + (-3.2 + q * 1.65) * s, Y(20), -4.6 * s), (1.4 * s, 3.4 * s, 2 * s))
        lx = o[f'{n}_leg']; r.box(f'{n}_shin', gd, (lx - 3.9 * s, Y(12), -3.8 * s), (7.8 * s, 1.6 * s, 7.8 * s)); r.box(f'{n}_shin', bz, (lx - 3.6 * s, Y(3), -3.4 * s), (7.2 * s, 9 * s, 7 * s)); r.box(f'{n}_foot', bz, (lx - 3.6 * s, Y(0), -7 * s), (7.2 * s, 3 * s, 10.6 * s))
    lx = o['r_leg']; r.box('r_foot', hot, (lx - 1 * s, Y(3.4), 3.6 * s), (2 * s, 2 * s, 1.2 * s)); pauldrons(r, s, bz, o, 1.12, layers=2, spike=gd); skirt(r, s, dk, gd, 27.6, 7, 14, 9.6, straps=bz, bulk=1.1)
    moves_humanoid(r, idle=80, walk=34, stride=24, arm=14, heavy=1.4); humanoid_moves(r, s=s, sleep='stand')
    # both fists: 22
    r.anim('hammer', 46, {'chest': '14 -26,0,0 o / 18 -28,0,0 / 22 48,0,0 i / 32 46,0,0 / 46 0,0,0', 'torso': '14 -10,0,0 / 22 22,0,0 i / 32 20,0,0 / 46 0,0,0', 'head': '14 16,0,0 / 22 -40,0,0 i / 32 -36,0,0 / 46 0,0,0', 'r_arm': '14 -176,-14,0 o / 18 -180,-14,0 / 22 -66,-14,0 i / 32 -62,-14,0 / 46 0,0,0', 'l_arm': '14 -176,14,0 o / 18 -180,14,0 / 22 -66,14,0 i / 32 -62,14,0 / 46 0,0,0', 'r_fore': '14 -30,0,0 / 22 0,0,0 i / 46 0,0,0', 'l_fore': '14 -30,0,0 / 22 0,0,0 i / 46 0,0,0', 'hips.p': f'14 0,{1 * s:.1f},{2 * s:.1f} / 22 0,{-6 * s:.1f},{-3 * s:.1f} i / 32 0,{-6 * s:.1f},{-3 * s:.1f} / 46 0,0,0', 'l_leg': '14 4,0,0 / 22 -50,0,-5 i / 32 -50,0,-5 / 46 0,0,0', 'l_shin': '22 66,0,0 i / 32 66,0,0 / 46 0,0,0', 'r_leg': '14 4,0,0 / 22 -40,0,5 i / 32 -40,0,5 / 46 0,0,0', 'r_shin': '22 70,0,0 i / 32 70,0,0 / 46 0,0,0'}); return r
