"""The crypt: a guard behind a tower shield, a ghoul that goes on all fours, and the one who wakes them."""
from mobs_lib import *


@creature
def bone_guard():
    s = 0.54; r = Rig('bone_guard'); b = bone_mat(); dark = stone(ramp('1c1612 3a2c22 5c4834 80684c a48a68'), 0.45, 22, dark=0.1); ir = metal(IRON, 0.42, rivets=True); rust = metal(ramp('1a0f0c 38211a 5e3a28 8a5a38 b88452 dcb484'), 0.45, rivets=True); S = lambda *v: tuple(q * s for q in v)
    o = skeleton(r, s, b, dark, width=1.12); skull(r, s, b, 'ffb43c*')
    # an iron cap with a brow and one broken horn, chain over the neck, a torn tabard
    r.box('head', ir, S(-4.6, 57.4, -5.2), S(9.2, 4.6, 9.6)); r.box('head', rust, S(-4.9, 57, -5.6), S(9.8, 1.5, 10.2)); r.box('head', rust, S(-0.8, 53.8, -5.7), S(1.6, 4, 1)); r.tilt('head', rust, S(-4.4, 60, -0.6), (0, 0, 58), S(-1.2, 0, -1.2), S(2.4, 5.4, 2.4)); r.tilt('head', rust, S(4.4, 60, -0.6), (0, 0, -52), S(-1.2, 0, -1.2), S(2.4, 3, 2.4))
    r.box('chest', metal(IRON, 0.36, hammered=0.4), S(-5.6, 46.6, -4.4), S(11.2, 3.4, 8.8)); pauldrons(r, s, ir, {n: (o[n][0], 0) for n in ('r_arm', 'l_arm')}, 0.82, layers=2)
    skirt(r, s, cloth(ramp('1c0c18 3a1830 5c2a48 804264 a8648a'), 0.42, trim=BONE, ragged=3), rust, 28, 12, 12.6, 7.6)
    for n in 'rl': r.box(f'{n}_fore', ir, S(o[f'{n}_arm'][0] / s - 2, 27, -2), S(4, 6.4, 4)); r.box(f'{n}_shin', ir, S(o[f'{n}_leg'] / s - 2.1, 3.4, -2.6), S(4.2, 9, 4.4))
    # the shield: as tall as a man, planks between iron bands and a skull of bronze
    r.bone('shield', 'chest', S(3.4, 38, -9.4)); X = 3.4; pl = wood(ramp('150c0a 2c1a12 482c1c 684428 8a6038'), base=0.46)
    for i, (x, d) in enumerate(((-7.4, 0.9), (-3.7, 0.2), (0, 0), (3.7, 0.2), (7.4, 0.9))): r.box('shield', pl, S(X + x - 1.9, 12 + d * 1.6, -10.4 + d), S(3.8, 43 - d * 3.6, 1.6))
    for y in (14.4, 32, 50.6): r.box('shield', ir, S(X - 9.6, y, -10.9), S(19.2, 2.4, 2.6))
    for x in (-9.6, 8.2): r.box('shield', ir, S(X + x, 13.4, -10.2), S(1.6, 39.4, 2.2))
    k = r.box('shield', metal(BRONZE, 0.56, 0.2), S(X - 4, 34.6, -12.4), S(8, 7, 2.6)); r.box('shield', metal(BRONZE, 0.5, 0.2), S(X - 2.6, 31.6, -12.2), S(5.2, 3.4, 2.2)); r.decal(k, 'n', 0, 1, ['k' + '.' * (k['size'][0] - 2) + 'k'], {'k': '1a0c08'})
    for x, y in ((-6, 20), (6, 20), (-6, 47), (6, 47)): r.tilt('shield', rust, S(X + x, y, -10.6), (0, 0, 45), S(-1.1, -1.1, -1.5), S(2.2, 2.2, 1.8))
    # a mace with flanges
    x, y, z = o['r_hand']; r.bone('weapon', 'r_hand', (x, y, z)); r.box('weapon', wood(), (x - 0.9 * s, y - 0.9 * s, z - 16 * s), (1.8 * s, 1.8 * s, 22 * s)); r.box('weapon', ir, (x - 2 * s, y - 2 * s, z - 21 * s), (4 * s, 4 * s, 7 * s))
    for a in (0, 45, 90, 135): r.tilt('weapon', rust, (x, y, z - 17.6 * s), (0, 0, a), (-3.8 * s, -0.5 * s, -3 * s), (7.6 * s, 1 * s, 6 * s))
    moves_humanoid(r, idle=54, walk=24, stride=26, arm=10); humanoid_moves(r, two=False, s=s)
    warp(r, 'cleave', 18, 'attack', 10, 22); warp(r, 'thrust', 12, 'bash', 10, 28); warp(r, 'stun', 9, 'open', 6, 44); lie_down(r); only(r, 'idle', 'walk', 'attack', 'bash', 'open', 'death')
    for m in ('idle', 'walk'): fixed(r, m, l_arm='4,34,0', l_fore='-78,0,0', shield='4,0,0', r_arm='-14,0,10', r_fore='-30,0,0', weapon='-34,0,0')
    over(r, 'attack', {'l_arm': '0 4,34,0 / 6 -40,-24,-30 o / 13 -34,-30,-34 / 22 4,34,0', 'l_fore': '0 -78,0,0 / 6 -40,0,0 / 13 -40,0,0 / 22 -78,0,0', 'shield': '0 4,0,0 / 6 6,-62,0 o / 13 8,-70,0 / 22 4,0,0', 'shield.p': '0 0,0,0 / 6 9,0,8 o / 13 10,-1,9 / 22 0,0,0'})
    over(r, 'bash', {'chest': '0 0,0,0 / 7 6,30,0 o / 10 22,-14,0 i / 18 22,-14,0 / 28 0,0,0', 'l_arm': '0 4,34,0 / 7 10,34,0 / 10 -50,14,0 i / 18 -50,14,0 / 28 4,34,0', 'l_fore': '0 -78,0,0 / 10 -30,0,0 i / 18 -30,0,0 / 28 -78,0,0', 'shield': '0 4,0,0 / 7 10,-26,0 / 10 -18,12,0 i / 18 -18,12,0 / 28 4,0,0', 'shield.p': '0 0,0,0 / 7 1,1,3 o / 10 0,1,-7 i / 18 0,1,-7 / 28 0,0,0', 'r_arm': '0 -14,0,10 / 7 20,0,20 / 10 40,0,24 i / 18 40,0,24 / 28 -14,0,10', 'r_fore': '0 -30,0,0 / 28 -30,0,0'})
    over(r, 'open', {'l_arm': '0 4,34,0 / 6 -20,0,-60 o / 36 -20,0,-54 / 44 4,34,0', 'l_fore': '0 -78,0,0 / 6 -20,0,0 / 36 -20,0,0 / 44 -78,0,0', 'shield': '0 4,0,0 / 6 60,-70,20 o / 36 64,-70,16 / 44 4,0,0', 'shield.p': '0 0,0,0 / 6 13,-7,6 o / 36 13,-8,6 / 44 0,0,0', 'hips.p': '6 0,-3.4,1 / 36 0,-3.4,1 / 44 0,0,0', 'r_leg': '6 14,0,8 / 36 14,0,8 / 44 0,0,0', 'l_leg': '6 -34,0,-8 / 36 -34,0,-8 / 44 0,0,0', 'l_shin': '6 40,0,0 / 36 40,0,0 / 44 0,0,0', 'r_shin': '6 26,0,0 / 36 26,0,0 / 44 0,0,0', 'l_foot': '1 0,0,0', 'r_foot': '1 0,0,0'})
    over(r, 'death', {'shield': '0 4,0,0 / 10 -30,0,0 / 18 -88,0,0 i / 26 -88,0,0', 'shield.p': '10 0,-4,-4 / 18 0,-13,-12 i / 26 0,-13,-12'}); return r


@creature
def ghoul():
    s = 0.5; r = Rig('ghoul'); sk = skin(ramp('24202a 463e4a 726a6e a0988e c8c0aa ece6d0'), 0.54, 0.26, spots=(0.24, 0.6, 3.4)); b = bone_mat(); cl = cloth(ramp('1a120e 32241c 503a2c 6e5442'), 0.42, ragged=5); hr = hair(ramp('0e100c 1e221a 343a2c 4e5642')); P = lambda *v: tuple(q * s for q in v)
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', P(0, 20, 9)); r.bone('torso', 'hips', P(0, 21, 6)); r.bone('chest', 'torso', P(0, 23, -1)); r.bone('neck', 'chest', P(0, 26, -9)); r.bone('head', 'neck', P(0, 27, -13))
    # a back that is all spine and ribs
    r.box('hips', sk, P(-4.6, 16, 5.6), P(9.2, 7, 7.6)); r.box('torso', sk, P(-3.4, 18.4, -1), P(6.8, 6, 9)); r.box('chest', sk, P(-5.8, 17.6, -9.6), P(11.6, 9, 10.4), form='chest')
    for i in range(6): r.tilt(('chest', 'chest', 'chest', 'torso', 'torso', 'hips')[i], b, P(0, 26.4 - i * 0.55 - (i > 3) * 0.5, -8 + i * 3.6), (-28, 0, 0), P(-0.9, 0, -0.8), P(1.8, 3.4 - i * 0.3, 1.8))
    for i in range(3):
        for sd in (-1, 1): r.box('chest', b, P(sd * 5.9 - 0.4, 19 + (i % 2) * 0.4, -8 + i * 3.2), P(0.8, 6, 1.2))
    r.box('neck', sk, P(-2.4, 23.6, -14), P(4.8, 5, 6))
    h = r.box('head', sk, P(-4.2, 24.6, -20), P(8.4, 7.4, 9.6)); W = h['size'][0]; r.decal(h, 'n', 0, 1, ['k' * W, 'e' + 'k' * (W - 2) + 'e'], {'k': '16140e', 'e': 'ffe25a*'}); n = r.box('head', sk, P(-3.2, 23.4, -21.4), P(6.4, 3.4, 4)); r.decal(n, 'n', 0, 0, ['.' + 'k' * (n['size'][0] - 2) + '.', 'f.' * n['size'][0]], {'k': '241210', 'f': 'f4ecd0'})
    r.bone('jaw', 'head', P(0, 24.6, -14.6), (16, 0, 0)); r.box('jaw', sk, P(-3, 21.8, -21), P(6, 2.2, 7)); r.box('jaw', b, P(-2.8, 23.6, -20.8), P(5.6, 1.4, 1)); r.decal(r.boxes[-1], 'n', 0, 0, ['.-' * 4], {'-': '-'}); r.box('jaw', skin(RED, 0.4), P(-2.2, 23.5, -19.6), P(4.4, 0.8, 5))
    for sd in (-1, 1): r.tilt('head', sk, P(sd * 3.8, 29.6, -15), (0, sd * -66, sd * 34), P(0 if sd > 0 else -6, -1, -0.4), P(6, 1.8, 0.9), name=f'ear{sd}')
    for i, (x, l) in enumerate(((-2.4, 8), (0, 10), (2.4, 7))): r.tilt('head', hr, P(x, 31.6, -13), (56, 0, x * 4), P(-1.3, -l, -0.4), P(2.6, l, 0.9), name=f'lock{i}')
    for n, sd in SIDES:
        x = sd * 7.4; a = r.bone(f'{n}_arm', 'chest', P(sd * 5.6, 24.6, -7), (-12, 0, sd * 10)); r.box(a, sk, P(x - 1.9, 12, -9), P(3.8, 14, 4)); f = r.bone(f'{n}_fore', a, P(x, 13, -7), (-16, 0, 0)); r.box(f, sk, P(x - 1.5, 1.6, -8.6), P(3, 12, 3.2)); r.box(f, b, P(x - 1.9, 11.6, -9.2), P(3.8, 2.4, 4.2)); q = r.bone(f'{n}_hand', f, P(x, 2, -7), (24, 0, sd * -10)); r.box(q, sk, P(x - 2.2, 0.2, -10.6), P(4.4, 1.8, 5))
        for c in (-1.6, 0, 1.6): r.box(q, horn(ramp('140e0a 32261c 5e4a34 90765a')), P(x + c - 0.45, 0, -14.4), P(0.9, 1.1, 4.4))
        x = sd * 4.6; a = r.bone(f'{n}_leg', 'hips', P(x, 18.6, 9), (-52, sd * -14, 0)); r.box(a, sk, P(x - 2.2, 7.6, 6.8), P(4.4, 12, 5)); f = r.bone(f'{n}_shin', a, P(x, 8.4, 9), (104, 0, 0)); r.box(f, sk, P(x - 1.5, -3.4, 7.6), P(3, 12.4, 3)); q = r.bone(f'{n}_foot', f, P(x, -3, 9), (-52, 0, 0)); r.box(q, sk, P(x - 1.9, -4.4, 3), P(3.8, 1.9, 7.6))
    r.bone('rag', 'hips', P(0, 21.6, 12.6), (24, 0, 0)); r.box('rag', cl, P(-4.8, 11, 12.4), P(9.6, 11, 1)); r.box('hips', cl, P(-5, 19.6, 5.2), P(10, 3.6, 8.4))
    st = 30; r.wave('walk', 14, {'r_arm': ((st, 0, 0), 0), 'l_arm': ((st, 0, 0), 0.42), 'r_fore': ((14, 0, 0), 0.8, (-10, 0, 0)), 'l_fore': ((14, 0, 0), 0.22, (-10, 0, 0)), 'r_leg': ((-st, 0, 0), 0.1, (6, 0, 0)), 'l_leg': ((-st, 0, 0), 0.52, (6, 0, 0)), 'r_shin': ((22, 0, 0), 0.0), 'l_shin': ((22, 0, 0), 0.42), 'hips.p': ((0, 1.2, 0), 0.1, (0, 0.4, 0)), 'hips': ((6, 0, 0), 0.25), 'chest': ((-7, 4, 0), 0.2), 'head': ((6, 0, 0), 0.35, (-8, 0, 0)), 'jaw': ((8, 0, 0), 0, (6, 0, 0)), 'rag': ((16, 0, 0), 0, (10, 0, 0))})
    r.wave('idle', 50, {'chest.s': ((0.03, 0.03, 0), 0, (0, 0, 0), 2), 'chest': ((1.4, 2, 0), 0.1), 'head': ((3, 12, 9), 0.2), 'jaw': ((6, 0, 0), 0.4, (0, 0, 0), 2), 'neck': ((3, 0, 0), 0.6), 'r_hand': ((6, 0, 0), 0.3, (0, 0, 0), 2), 'rag': ((3, 0, 0), 0)})
    # rakes with one hand and then with the other: 6 and 11
    r.anim('attack', 20, {'hips': '3 -12,0,0 o / 6 6,0,0 i / 11 4,0,0 / 20 0,0,0', 'chest': '3 -22,34,0 o / 6 8,-26,0 i / 8 -10,-34,0 / 11 10,28,0 i / 14 8,28,0 / 20 0,0,0', 'head': '3 14,-28,0 / 6 -8,20,0 / 8 4,28,0 / 11 -8,-22,0 / 20 0,0,0', 'jaw': '3 26,0,0 / 11 30,0,0 / 14 0,0,0', 'r_arm': '3 -110,0,40 o / 6 -58,0,-30 i / 9 -30,0,-20 / 20 0,0,0', 'r_fore': '3 -40,0,0 / 6 0,0,0 i / 20 0,0,0', 'l_arm': '6 -20,0,-20 / 8 -112,0,-40 o / 11 -58,0,30 i / 14 -40,0,26 / 20 0,0,0', 'l_fore': '8 -40,0,0 / 11 0,0,0 i / 20 0,0,0'})
    # crouches until 10, flies with its arms open
    r.anim('pounce', 28, {'hips.p': '9 0,-4,4 / 12 0,2,0 o / 22 0,0,0 / 28 0,0,0', 'hips': '9 -6,0,0 / 12 -20,0,0 o / 20 14,0,0 / 28 0,0,0', 'chest': '9 14,0,0 / 12 -14,0,0 o / 20 16,0,0 / 28 0,0,0', 'head': '9 -20,0,14 / 12 10,0,0 / 20 -16,0,0 / 28 0,0,0', 'jaw': '9 10,0,0 / 12 38,0,0 o / 19 40,0,0 / 21 0,0,0 / 28 0,0,0', 'r_arm': '9 34,0,14 / 12 -96,0,34 o / 17 -100,0,30 / 20 -50,0,-14 i / 28 0,0,0', 'l_arm': '9 34,0,-14 / 12 -96,0,-34 o / 17 -100,0,-30 / 20 -50,0,14 i / 28 0,0,0', 'r_fore': '9 -40,0,0 / 12 -20,0,0 / 28 0,0,0', 'l_fore': '9 -40,0,0 / 12 -20,0,0 / 28 0,0,0', 'r_leg': '9 -20,0,0 / 12 74,0,0 o / 20 30,0,0 / 28 0,0,0', 'l_leg': '9 -20,0,0 / 12 74,0,0 o / 20 30,0,0 / 28 0,0,0', 'r_shin': '9 24,0,0 / 12 -76,0,0 o / 28 0,0,0', 'l_shin': '9 24,0,0 / 12 -76,0,0 o / 28 0,0,0'})
    bite = lambda a, c: f'8 {a} / ' + ' / '.join(f'{t} {a if (t // 4) % 2 else c}' for t in range(12, 48, 4)) + ' / 56 0,0,0'
    r.anim('eat', 56, {'hips.p': '8 0,-3,2 / 48 0,-3,2 / 56 0,0,0', 'chest': '8 26,0,0 / 48 26,0,0 / 56 0,0,0', 'head': bite('30,0,0', '6,8,0'), 'neck': bite('16,0,0', '4,0,0'), 'jaw': bite('4,0,0', '34,0,0'), 'r_arm': '8 -52,0,-22 / 48 -52,0,-22 / 56 0,0,0', 'l_arm': '8 -52,0,22 / 48 -52,0,22 / 56 0,0,0', 'r_fore': bite('-34,0,0', '-80,0,0'), 'l_fore': bite('-34,0,0', '-80,0,0')})
    r.anim('rise', 26, {'root.p': '0 0,-15,0 / 8 0,-12,0 / 20 0,0,0 o', 'hips': '0 -60,0,0 / 8 -56,0,0 / 20 0,0,0 o', 'r_arm': '0 -110,0,10 / 6 -130,0,20 o / 10 -84,0,0 i / 20 0,0,0', 'l_arm': '0 -80,0,0 / 8 -80,0,0 / 12 -130,0,-20 o / 16 -80,0,0 i / 24 0,0,0', 'head': '0 40,0,0 / 14 -20,0,20 / 26 0,0,0', 'jaw': '12 0,0,0 / 18 40,0,0 / 26 0,0,0'})
    r.anim('death', 24, {'hips': '6 -24,0,0 o / 14 0,0,80 i / 24 0,0,84', 'hips.p': '6 0,3,0 o / 14 0,-6,0 i / 24 0,-7,0', 'head': '6 -40,0,0 / 14 10,0,-30 / 24 14,0,-34', 'jaw': '6 40,0,0 / 24 20,0,0', 'r_arm': '6 -70,0,40 / 14 -20,0,-10 / 18 -40,0,-20 / 24 -36,0,-20', 'l_arm': '6 -70,0,-40 / 14 -60,0,0 / 24 -64,0,0', 'r_leg': '14 -20,0,0 / 24 -30,0,0', 'l_leg': '14 20,0,0 / 24 26,0,0'}, hold=True); return r


@creature
def necromancer():
    s = 0.56; r = Rig('necromancer'); c = cloth(ramp('06040e 100c1e 1e1834 2e264e 44386c 625290'), 0.5, ragged=3); inner = cloth(ramp('0a2a2c 124446 1c6462 2f8a84'), 0.46, ragged=2); b = bone_mat(); gl = light(SOULS, 0.6); Y = lambda q: q * s; gd = metal(ramp('1e1a10 463a1c 7a6630 b09a54 dccc8c'), 0.5)
    o = humanoid(r, s, c, 0.86, 'none')
    # the skull of a ram under a hood
    skull(r, s, b, '3fe0d0*', jaw=False); r.box('head', b, (-2.6 * s, Y(51.4), -9.6 * s), (5.2 * s, 4.6 * s, 5.6 * s)); r.decal(r.boxes[-1], 'n', 0, 0, ['k.k'], {'k': '1a1210'})
    for sd in (-1, 1):
        p = 'head'; q = (sd * 4 * s, Y(58.6), -1.4 * s); turn = ((-20, 0, sd * -62), (-64, 0, sd * 10), (-62, 0, sd * 16), (-56, 0, sd * 20))
        for i, (l, w) in enumerate(((8, 5), (8, 4.4), (7, 3.6), (6, 2.4))): n = r.bone(f'horn{sd}{i}', p, q, turn[i]); r.box(n, horn(ramp('4a4036 7a6c58 a89a7e d4c8a8 f4ecd0'), 1.8), (q[0] - w / 2 * s, q[1] - 0.4 * s, q[2] - w / 2 * s), (w * s, (l + 0.6) * s, w * s)); p = n; q = (q[0], q[1] + l * s, q[2])
    r.box('head', c, (-4.9 * s, Y(59.4), -4.6 * s), (9.8 * s, 3 * s, 10.4 * s)); r.box('head', c, (-4.9 * s, Y(49.6), 1.4 * s), (9.8 * s, 10.6 * s, 4.4 * s)); r.tilt('head', c, (0, Y(61.4), 4 * s), (58, 0, 0), (-2.8 * s, 0, -2 * s), (5.6 * s, 7 * s, 3.6 * s))
    for sd in (-1, 1): r.box('head', c, (sd * 4.5 * s - 0.9 * s, Y(50), -4 * s), (1.8 * s, 9.8 * s, 7 * s))
    # a mantle over the shoulders with small skulls, wide sleeves
    r.box('chest', c, (-9.6 * s, Y(44.6), -5.6 * s), (19.2 * s, 5.6 * s, 11.2 * s)); r.box('chest', gd, (-6 * s, Y(48.8), -5.9 * s), (12 * s, 1.5 * s, 11.8 * s))
    for x in (-6.4, 0, 6.4): k = r.box('chest', b, ((x - 1.7) * s, Y(43.4), -7 * s), (3.4 * s, 3.4 * s, 2.4 * s)); r.decal(k, 'n', 0, 0, ['kk'], {'k': '3fe0d0*'})
    r.box('chest', gl, (-1.2 * s, Y(38), -5.2 * s), (2.4 * s, 4 * s, 0.9 * s)); r.box('torso', gd, (-5.8 * s, Y(29.6), -4.3 * s), (11.6 * s, 2 * s, 8.6 * s)); r.tilt('torso', inner, (0, Y(30), -4.2 * s), (-3, 0, 0), (-3 * s, -20 * s, -0.4 * s), (6 * s, 20 * s, 1), name='stole')
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.box(f'{n}_fore', c, (x - 3.8 * s, Y(24.6), -3.6 * s), (7.6 * s, 10.6 * s, 8.6 * s)); r.box(f'{n}_fore', inner, (x - 2.9 * s, Y(23.8), -2.8 * s), (5.8 * s, 2 * s, 6.8 * s))
        for q in (-1.4, 0, 1.4): r.box(f'{n}_hand', b, (x + (q - 0.5) * s, Y(17.8), -1.4 * s), (1 * s, 5.4 * s, 1.2 * s))
    p = 'hips'
    for i, (w, d, y0, l) in enumerate(((13.6, 9.6, 29, 10), (16, 12, 20, 10), (18.4, 14, 11, 10))): n = r.bone(f'veil{i + 1}', p, (0, Y(y0), 0), (3, 0, 0)); r.box(n, c, (-w / 2 * s, Y(y0 - l), -d / 2 * s), (w * s, l * s, d * s)); r.box(n, inner, (-(w / 2 - 0.6) * s, Y(y0 - l - 1.4), -(d / 2 - 0.6) * s), ((w - 1.2) * s, 4 * s, (d - 1.2) * s)); p = n
    # the staff: a spine, and at its top a cage of ribs with a soul inside
    x, y, z = o['r_hand']; tx, ty, tz = staff(r, 'r_hand', (x, y, z - 1.4 * s), s, 54, horn(BONE, 2.2)); r.c('weapon', gl, (tx, ty + 3.4 * s, tz), (4 * s, 4.6 * s, 4 * s)); r.box('weapon', gd, (tx - 1.8 * s, ty - 1 * s, tz - 1.8 * s), (3.6 * s, 1.6 * s, 3.6 * s))
    for i in range(4): a = math.radians(45 + 90 * i); r.tilt('weapon', b, (tx + 2 * s * math.cos(a), ty, tz + 2 * s * math.sin(a)), (26 * math.sin(a), 0, -26 * math.cos(a)), (-0.6 * s, 0, -0.6 * s), (1.2 * s, 5 * s, 1.2 * s), name=f'rib{i}'); r.tilt(f'rib{i}', b, (tx + 2 * s * math.cos(a), ty + 4.8 * s, tz + 2 * s * math.sin(a)), (-63 * math.sin(a), 0, 63 * math.cos(a)), (-0.5 * s, 0, -0.5 * s), (1 * s, 4 * s, 1 * s), name=f'rib{i}b')
    lift = 2.6; hold = dict(r_arm=((2, 0, 1), 0.1, (-46, 0, 10)), r_fore=((2, 0, 0), 0.3, (-44, 0, 0)), weapon=((0, 0, 1.5), 0.2, (80, 0, 0)))
    r.wave('idle', 60, {**hold, 'hips.p': ((0, 1.4, 0), 0, (0, lift, 0)), 'chest': ((2, 0, 1.5), 0.2, (6, 0, 0)), 'head': ((2, 5, 0), 0.4, (0, 0, 0)), 'l_arm': ((5, 0, 3), 0.6, (-34, 10, -10)), 'l_fore': ((6, 0, 0), 0.8, (-60, 0, 0)), 'veil1': ((4, 0, 3), 0.1), 'veil2': ((6, 0, 4), -0.05), 'veil3': ((8, 0, 6), -0.2), 'stole': ((4, 0, 2), 0)})
    r.wave('walk', 34, {**hold, 'hips.p': ((0, 1, 0), 0, (0, lift, 0)), 'chest': ((2, 3, 0), 0.2, (16, 0, 0)), 'head': ((0, 0, 0), 0, (-14, 0, 0)), 'l_arm': ((5, 0, 0), 0.5, (-20, 10, -14)), 'l_fore': ((4, 0, 0), 0.5, (-40, 0, 0)), 'veil1': ((4, 0, 3), 0, (10, 0, 0)), 'veil2': ((6, 0, 4), -0.12, (10, 0, 0)), 'veil3': ((8, 0, 6), -0.25, (12, 0, 0)), 'stole': ((4, 0, 0), 0, (12, 0, 0))})
    up = f'0 0,{lift},0 / '
    # draws the staff back and points with it: 14
    r.anim('bolt', 32, {'hips.p': up + f'10 0,{lift + 1},2 / 14 0,{lift},-2 i / 32 0,{lift},0', 'chest': '10 -10,34,0 o / 14 18,-20,0 i / 20 16,-20,0 / 32 0,0,0', 'head': '10 6,-28,0 / 14 -10,16,0 / 20 -10,16,0 / 32 0,0,0', 'r_arm': '0 -46,0,10 / 10 -70,40,40 o / 14 -96,-10,0 i / 20 -92,-10,0 / 32 -46,0,10', 'r_fore': '0 -44,0,0 / 10 -60,0,0 / 14 -6,0,0 i / 20 -8,0,0 / 32 -44,0,0', 'weapon': '0 80,0,0 / 10 80,0,0 / 14 46,0,0 i / 20 48,0,0 / 32 80,0,0', 'l_arm': '10 -60,10,-30 / 14 20,0,-40 i / 20 20,0,-40 / 32 0,0,0', 'veil2': '10 -10,0,0 / 14 16,0,0 / 32 0,0,0', 'veil3': '10 -10,0,0 / 16 22,0,0 / 32 0,0,0'})
    # lifts both arms, and the floor with them: 26
    r.anim('raise', 46, {'hips.p': up + f'10 0,{lift - 2},0 / 26 0,{lift + 6},0 o / 38 0,{lift + 5},0 / 46 0,{lift},0', 'chest': '10 24,0,0 / 26 -22,0,0 o / 38 -20,0,0 / 46 0,0,0', 'head': '10 20,0,0 / 26 -26,0,0 o / 38 -22,0,0 / 46 0,0,0', 'r_arm': '0 -46,0,10 / 10 -20,0,20 / 26 -146,0,30 o / 38 -142,0,30 / 46 -46,0,10', 'r_fore': '0 -44,0,0 / 26 -20,0,0 / 46 -44,0,0', 'weapon': '0 80,0,0 / 26 150,0,0 / 38 150,0,0 / 46 80,0,0', 'l_arm': '10 -20,0,-20 / 26 -150,0,-30 o / 32 -146,0,-36 / 38 -150,0,-30 / 46 0,0,0', 'l_fore': '10 -40,0,0 / 26 -20,0,0 / 46 0,0,0', 'l_hand': '14 40,0,0 / 26 -30,0,0 / 46 0,0,0', 'veil3': '26 24,0,0 / 46 0,0,0'})
    # strikes the floor with the staff: 13
    r.anim('nova', 28, {'hips.p': up + f'9 0,{lift + 5},0 o / 13 0,{lift - 3},0 i / 20 0,{lift - 2.6},0 / 28 0,{lift},0', 'chest': '9 -12,0,0 o / 13 22,0,0 i / 20 20,0,0 / 28 0,0,0', 'head': '9 10,0,0 / 13 -14,0,0 / 28 0,0,0', 'r_arm': '0 -46,0,10 / 9 -110,0,10 o / 13 -50,0,0 i / 20 -50,0,0 / 28 -46,0,10', 'r_fore': '0 -44,0,0 / 9 -60,0,0 / 13 -30,0,0 i / 28 -44,0,0', 'weapon': '0 80,0,0 / 9 160,0,0 / 13 62,0,0 i / 20 62,0,0 / 28 80,0,0', 'l_arm': '9 -40,0,-60 / 13 -20,0,-90 i / 20 -20,0,-90 / 28 0,0,0', 'veil3.s': '9 0.9,1.1,0.9 / 13 1.3,0.8,1.3 / 28 1,1,1'})
    r.anim('death', 30, {'chest': '8 -30,0,0 / 26 60,0,0', 'head': '8 -40,0,0 / 26 40,0,0', 'hips.p': up + f'8 0,{lift + 2},0 / 28 0,-13,0 i', 'veil1.s': '10 1,1,1 / 28 1.5,0.3,1.5', 'r_arm': '0 -46,0,10 / 8 -120,0,50 / 26 -20,0,60', 'weapon': '0 80,0,0 / 12 80,0,60 / 26 0,0,90', 'l_arm': '8 -120,0,-40 / 26 -20,0,-60'}, hold=True); return r
