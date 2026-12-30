"""The frost, the roots and the sand."""
from mobs_lib import *


@creature
def frost_knight():
    s = 0.66; r = Rig('frost_knight'); pl = metal(FROSTED, 0.46, hammered=0.2, rivets=True); dk = metal(ramp('0a0e1a 141e34 22345a 38527c 5a7ca4 90b4d0'), 0.4); ic = icy(); fu = fur(ramp('2a3040 4a566c 7c8ca4 b0c0d0 dce6ee ffffff'), 0.55, 4); Y = lambda q: q * s
    o = humanoid(r, s, dk, 1.22, 'man', pl, pl, belly=dk, hands=pl, pelvis=dk); B = 1.22 * s
    # a helmet closed like a bucket, with a slit of cold light and a crown of ice
    h = r.box('head', pl, (-5 * s, Y(50.6), -5.4 * s), (10 * s, 11 * s, 10.6 * s)); W = h['size'][0]; r.decal(h, 'n', 0, 2, ['k' * W, 'k' + 'e' * (W - 2) + 'k', '.' * W, '.k' * W, '.' * W, '.k' * W], {'k': '0a1020', 'e': '8ce4ff*'}); r.box('head', metal(FROSTED, 0.62), (-0.9 * s, Y(50.2), -6.2 * s), (1.8 * s, 11.4 * s, 1.2 * s)); r.box('head', metal(FROSTED, 0.6), (-5.5 * s, Y(59), -5.9 * s), (11 * s, 1.8 * s, 11.6 * s))
    for i in range(7): a = math.radians(-120 + 40 * i); x, z = 4.6 * math.sin(a), -4.6 * math.cos(a); crystal(r, 'head', (x * s, Y(60.4), z * s), (12 * z / 4.6, 0, -14 * x / 4.6), 2.3 * s, (7.4 - 1.1 * abs(i - 3)) * s, ic, f'crown{i}')
    cuirass(r, s, pl, o, 1.24, trim=metal(FROSTED, 0.66)); r.box('chest', ic, (-2.2 * s, Y(41), -8.4 * s), (4.4 * s, 5 * s, 1.6 * s)); r.box('chest', fu, (-9.6 * B, Y(47.4), -6 * B), (19.2 * B, 3.8 * s, 12.4 * B)); r.box('chest', fu, (-6 * B, Y(49.8), -4.6 * B), (12 * B, 2.6 * s, 10 * B))
    pauldrons(r, s, pl, o, 1.24, layers=2); skirt(r, s, cloth(ramp('0c1430 1a2a58 2e4a88 4a74b4 7aa4d8'), 0.44, trim=FROSTED, ragged=3), metal(FROSTED, 0.56, rivets=True), 28, 13, 14.6, 9.6, bulk=1.2, straps=pl); bracers(r, s, pl, o, 1.2)
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]
        for i, (dx, l, a) in enumerate(((0.5, 11, 24), (2.8, 8, 46), (-1.6, 7.4, 8))): crystal(r, f'{n}_arm', (x + sd * dx * s, Y(50.6), (i - 1) * 2 * s), (0, 0, sd * -a), 3.2 * s, l * s, ic, f'{n}_ice{i}')
    cape(r, s, fu, 17, 38, 48, 7.6)
    # the axe: a wide blade of ice on a black shaft
    x, y, z = o['r_hand']; r.bone('weapon', 'r_hand', (x, y, z)); m = z - 24 * s; r.box('weapon', wood(ramp('0a0a10 181a26 2c3042 464c62 6a7288')), (x - 1.1 * s, y - 1.1 * s, z - 31 * s), (2.2 * s, 2.2 * s, 48 * s)); r.box('weapon', pl, (x - 1.8 * s, y - 1.8 * s, m - 3.6 * s), (3.6 * s, 3.6 * s, 7.2 * s)); r.box('weapon', pl, (x - 1.7 * s, y - 1.7 * s, z + 14.4 * s), (3.4 * s, 3.4 * s, 3.4 * s))
    for i, (h0, hh, l) in enumerate(((-4, 3, 5.6), (-7, 3.4, 9), (-10, 3.4, 13.4), (-12.6, 3, 17.6), (-14.4, 2.2, 20.4))): r.box('weapon', ic if i > 1 else pl, (x - (1.1 - i * 0.14) * s, y + h0 * s, m - (l * 0.52) * s), ((2.2 - i * 0.28) * s, hh * s, l * s))
    for q, l in ((-1.4, 6), (1.4, 4.4)): crystal(r, 'weapon', (x, y + 1.6 * s, m + q * s), (q * 8, 0, 0), 2 * s, l * s, ic, f'spike{int(q)}')
    moves_humanoid(r, idle=64, walk=30, stride=24, arm=10, heavy=1.5, capes=3); humanoid_moves(r, s=s)
    warp(r, 'cleave', 18, 'rift', 21, 46); warp(r, 'cleave', 18, 'cleave', 18, 38); warp(r, 'sweep', 15, 'sweep', 15, 32); lie_down(r, 30); only(r, 'idle', 'walk', 'cleave', 'sweep', 'rift', 'death')
    for a in ('idle', 'walk'): fixed(r, a, r_arm='-6,0,10', r_fore='-22,0,0', weapon='-52,0,0')
    over(r, 'rift', {'l_leg': '14 -30,0,0 / 21 -84,0,-6 i / 34 -84,0,-6 / 46 0,0,0', 'l_shin': '14 40,0,0 / 21 88,0,0 i / 34 88,0,0 / 46 0,0,0', 'r_leg': '21 6,0,6 i / 34 6,0,6 / 46 0,0,0', 'r_shin': '21 80,0,0 i / 34 80,0,0 / 46 0,0,0', 'r_foot': '21 40,0,0 i / 34 40,0,0 / 46 0,0,0', 'hips.p': '14 0,1,2 / 21 0,-7.4,-2 i / 34 0,-7.4,-2 / 46 0,0,0'}); return r


@creature
def ice_wraith():
    s = 0.56; r = Rig('ice_wraith'); ic = icy(0.56); hot = icy(0.72, 0.8); c = cloth(ramp('1a2c50 34588a 5e8cbc 94bedc c8e4f2 f4fcff'), 0.52, ragged=5); Y = lambda q: q * s
    o = humanoid(r, s, ic, 0.72, 'none', waist=False); dark = plain('0a1830'); a = r.box('head', dark, (-3.3 * s, Y(52), -3.8 * s), (6.6 * s, 8 * s, 7 * s)); W = a['size'][0]; r.decal(a, 'n', 0, 1, ['e' + '.' * (W - 2) + 'e'], {'e': 'c8f8ff*'})
    # a hood that opens upwards like a flame, a mask of ice with a long chin
    for sd in (-1, 1): r.tilt('head', c, (sd * 4.2 * s, Y(50), 0), (0, 0, sd * -4), (-1 * s, 0, -5 * s), (2 * s, 11.4 * s, 9.4 * s)); r.tilt('head', c, (sd * 2 * s, Y(60), 1 * s), (24, 0, sd * -14), (-2 * s, 0, -4 * s), (4 * s, 7 * s, 7 * s))
    r.box('head', c, (-4.6 * s, Y(59.4), -4.8 * s), (9.2 * s, 2.6 * s, 9.4 * s)); r.box('head', c, (-4.6 * s, Y(49), 2.6 * s), (9.2 * s, 11.6 * s, 2.4 * s))
    for i, (x, l) in enumerate(((-2, 5), (0, 8.4), (2, 5.6))): crystal(r, 'head', (x * s, Y(52.6), -3.6 * s), (176, 0, 0), 2.2 * s, l * s, ic, f'beard{i}')
    r.c('chest', hot, (0, Y(43), -1 * s), (4.4 * s, 6 * s, 9 * s)); r.box('chest', c, (-9 * s, Y(45.4), -4.6 * s), (18 * s, 4.6 * s, 9.2 * s))
    for i, (x, l) in enumerate(((-7, 12), (-3.6, 17), (0, 14), (3.6, 18), (7, 11))): r.tilt('chest', c, (x * s, Y(48), 4.6 * s), (12, 0, x * 1.4), (-2.1 * s, -l * s, 0), (4.2 * s, l * s, 1), name=f'shred{i}')
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.box(f'{n}_arm', c, (x - 3 * s, Y(37.4), -3 * s), (6 * s, 10 * s, 6 * s))
        for q in (-1.5, 0, 1.5): crystal(r, f'{n}_hand', (x + q * s, Y(23), -0.8 * s), (172, 0, q * 5), 1.2 * s, 7 * s, ic, f'{n}_claw{int(q * 2)}')
    # below the waist it is only icicles
    r.box('hips', ic, (-4.2 * s, Y(24), -3 * s), (8.4 * s, 8 * s, 6 * s)); r.bone('drip', 'hips', (0, Y(25), 0))
    for i, (x, z, w, l) in enumerate(((0, 0, 4.6, 23), (-3, 0.8, 3.2, 15), (3, 0.6, 3.2, 17), (-1.4, -2, 2.6, 11), (1.6, 2.4, 2.6, 13))): crystal(r, 'drip', (x * s, Y(26), z * s), (176, 0, x * 1.6), w * s, l * s, ic, f'icicle{i}')
    # the five spears make a halo
    for i in range(5): an = (i - 2) * 36; q = math.radians(an); n = r.bone(f'spear{i}', 'chest', (17.6 * math.sin(q), 25 + 13.6 * math.cos(q), 3), (0, 0, -an)); ice_shaft(r, n, r.bones[n]['p'], hot, ic, up=True)
    lift = 1.2; ring = {f'spear{i}.p': ((0, 0.8, 0), i * 0.2) for i in range(5)}
    r.wave('idle', 56, {**ring, 'hips.p': ((0, 1.6, 0), 0, (0, lift, 0)), 'chest': ((2, 0, 2), 0.2, (4, 0, 0)), 'head': ((2, 6, 0), 0.4), 'r_arm': ((5, 0, 3), 0.1, (-20, 0, 16)), 'l_arm': ((5, 0, 3), 0.6, (-20, 0, -16)), 'r_fore': ((6, 0, 0), 0.3, (-34, 0, 0)), 'l_fore': ((6, 0, 0), 0.8, (-34, 0, 0)), 'drip': ((6, 0, 4), -0.1), **{f'shred{i}': ((7, 0, 4), -0.1 * i) for i in range(5)}})
    r.wave('walk', 30, {**ring, 'hips.p': ((0, 1.2, 0), 0, (0, lift, 0)), 'hips': ((0, 0, 0), 0, (16, 0, 0)), 'head': ((0, 0, 0), 0, (-14, 0, 0)), 'r_arm': ((5, 0, 0), 0, (30, 0, 14)), 'l_arm': ((5, 0, 0), 0.5, (30, 0, -14)), 'drip': ((6, 0, 3), -0.1, (18, 0, 0)), **{f'shred{i}': ((8, 0, 4), -0.12 * i, (20, 0, 0)) for i in range(5)}})
    up = f'0 0,{lift},0 / '
    # the halo turns to the front, and one spear goes every four ticks from 16
    r.anim('volley', 42, {'hips.p': up + f'12 0,{lift + 3},0 o / 34 0,{lift + 3},0 / 42 0,{lift},0', **{f'spear{i}': f'12 90,0,0 o / 36 90,0,0 / 42 0,0,0' for i in range(5)}, **{f'spear{i}.p': f'10 0,0,-3 / {14 + i * 4} 0,0,4 / {16 + i * 4} 0,0,-10 i / {18 + i * 4} 0,0,0 / 42 0,0,0' for i in range(5)}, **{f'spear{i}.s': '37 1,1,1 / 38 0.05,0.05,0.05 / 42 1,1,1' for i in range(5)}, 'r_arm': '12 -120,0,50 o / 16 -90,-20,0 i / 20 -110,0,40 / 24 -90,-20,0 / 28 -110,0,40 / 32 -90,-20,0 / 42 0,0,0', 'l_arm': '12 -120,0,-50 o / 16 -100,0,-46 / 20 -90,20,0 / 24 -110,0,-40 / 28 -90,20,0 / 34 -90,20,0 / 42 0,0,0', 'chest': '12 -14,0,0 o / 34 -6,0,0 / 42 0,0,0', 'drip': '12 -14,0,0 / 34 -14,0,0 / 42 0,0,0'})
    r.anim('breath', 38, {'hips.p': up + f'10 0,{lift + 2},3 o / 13 0,{lift},-3 i / 30 0,{lift},-3 / 38 0,{lift},0', 'chest': '10 -26,0,0 o / 13 26,0,0 i / 18 26,14,0 / 24 26,-14,0 / 30 26,0,0 / 38 0,0,0', 'head': '10 -20,0,0 o / 13 -14,0,0 i / 30 -14,0,0 / 38 0,0,0', 'r_arm': '10 -30,0,70 / 13 30,0,50 i / 30 30,0,50 / 38 0,0,0', 'l_arm': '10 -30,0,-70 / 13 30,0,-50 i / 30 30,0,-50 / 38 0,0,0', 'drip': '13 24,0,0 / 30 24,0,0 / 38 0,0,0'})
    r.anim('death', 26, {'hips.p': up + f'8 0,{lift + 3},0 o / 26 0,-14,0 i', 'chest': '8 -30,0,0 o / 26 40,0,20', 'head': '8 -40,0,0 / 26 30,0,0', 'r_arm': '8 -130,0,50 / 26 -20,0,60', 'l_arm': '8 -130,0,-50 / 26 -20,0,-60', 'drip.s': '10 1,1,1 / 26 1.3,0.2,1.3', **{f'spear{i}.p': f'8 0,4,0 o / 20 {(i - 2) * 6},{-34 + abs(i - 2) * 4},{(i % 3 - 1) * 6} i' for i in range(5)}, **{f'spear{i}': f'20 {80 + i * 20},{i * 70},0 i' for i in range(5)}}, hold=True); return r


def ice_shaft(r, bone, at, hot, ic, up=False):
    """a spear of ice, 14 long; to the front, or upwards"""
    x, y, z = at
    for w, a, l, m in ((1, -7, 7, ic), (2.2, 0, 4, ic), (1.4, 4, 2.4, hot), (0.7, 6.2, 1.8, hot)): r.box(bone, m, (x - w / 2, y + a if up else y - w / 2, z - w / 2 if up else z - a - l), (w, l, w) if up else (w, w, l))


@creature
def thornling():
    r = Rig('thornling'); gr = skin(LEAF, 0.5, 0.3, spots=(0.2, 0.62, 2.4)); lf = feathers(LEAF, 4, 0.56, tip=ramp('5c1a2a 942c3a cc5048 f08466')); th = horn(ramp('4a1420 8c2a34 d06048 f8c08c'), 50, base=0.6); rt = wood(BARK); r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 3, 0)); r.bone('head', 'body', (0, 5, 0))
    r.box('body', gr, (-3, 2.4, -3), (6, 3, 6)); a = r.box('head', gr, (-4, 4.6, -4), (8, 5, 8)); r.box('head', gr, (-3, 9.2, -3), (6, 1.6, 6)); r.decal(a, 'n', 0, 0, ['.oe..eo.', '.ee..ee.', '........', 'kfkfkfkf', '.kfkfkf.'], {'e': 'ffd23c*', 'o': 'fff8c8*', 'k': '2a0810', 'f': 'fff0d0'})
    for i, (x, y, z, rx, rz) in enumerate(((0, 10.4, 0, 0, 0), (-3, 9.6, -1.6, 20, 36), (3, 9.6, -1.6, 20, -36), (-2.6, 9.6, 2.6, -36, 28), (2.6, 9.6, 2.6, -36, -28), (-4, 7, 1, 0, 80), (4, 7, 1, 0, -80), (0, 7.4, 4, -84, 0), (-4, 6, -2.4, 0, 96), (4, 6, -2.4, 0, -96))): r.tilt('head', th, (x, y, z), (rx, 0, rz), (-0.5, -0.4, -0.5), (1, 2.6 if i else 3.6, 1), name=f'thorn{i}')
    for i, (x, z, a, b) in enumerate(((-3.4, 0.6, 0, 58), (3.4, 0.6, 0, -58), (0, 3.6, -62, 0))): r.tilt('head', lf, (x, 9.4, z), (a, 0, b), (-2.4, 0, -0.3), (4.8, 7.4, 0), name=f'leaf{i}')
    for i, (x, z) in enumerate(((-2.4, -2.2), (2.4, -2.2), (-2.4, 2.2), (2.4, 2.2))): n = r.bone(f'leg{i}', 'body', (x, 3, z), (0, 0, (18 if x < 0 else -18) * -1)); r.box(n, rt, (x - 0.7, 0, z - 0.7), (1.4, 3.4, 1.4)); r.box(n, rt, (x - 0.9, 0, z - 1.8), (1.8, 0.8, 2))
    r.wave('idle', 30, {'head.s': ((0.05, -0.05, 0.05), 0), 'head': ((3, 6, 4), 0.2), **{f'leaf{i}': ((8, 0, 8), 0.2 * i) for i in range(3)}})
    r.wave('walk', 8, {'body.p': ((0, 1, 0), 0, (0, 1, 0), 2), 'body': ((0, 0, 10), 0), 'head': ((5, 0, 4), 0.2), **{f'leg{i}': ((46, 0, 0), (0, 0.5, 0.5, 0)[i]) for i in range(4)}, **{f'leaf{i}': ((16, 0, 14), 0.2 * i) for i in range(3)}})
    r.anim('attack', 15, {'body.p': '4 0,-1,2 / 7 0,3,-4 i / 10 0,0,-3 / 15 0,0,0', 'body': '4 -14,0,0 / 7 30,0,0 i / 15 0,0,0', 'head.s': '4 1,0.8,1 / 7 1.1,1.2,1.1 i / 15 1,1,1', 'leg0': '7 -50,0,0 / 15 0,0,0', 'leg1': '7 -50,0,0 / 15 0,0,0', 'leaf0': '7 0,0,-40 / 15 0,0,0', 'leaf1': '7 0,0,40 / 15 0,0,0'})
    r.anim('burst', 24, {'head.s': '4 0.9,0.8,0.9 / 7 1.3,1.2,1.3 o / 10 1.15,1.1,1.15 / 13 1.55,1.45,1.55 o / 16 1.35,1.3,1.35 / 19 1.9,1.8,1.9 o / 20 0.3,0.2,0.3 i', 'head': '7 0,0,7 / 10 0,0,-7 / 13 0,0,9 / 16 0,0,-9 / 19 0,0,0', **{f'thorn{i}.s': '6 1,1,1 / 19 1.3,2,1.3' for i in range(10)}, 'body.p': '6 0,-1.4,0 / 19 0,-1.4,0', 'leaf0': '19 0,0,50', 'leaf1': '19 0,0,-50', 'leaf2': '19 -50,0,0'}, hold=True)
    r.anim('rise', 22, {'root.p': '0 0,-12,0 / 4 0,-10,0 / 10 0,-6,0 / 14 0,3,0 o / 18 0,0,0 i', 'head': '4 0,0,16 / 7 0,0,-16 / 10 0,0,16 / 14 0,0,0', **{f'leaf{i}': f'0 {-60 if i == 2 else 0},0,{(50, -50, 0)[i]} / 10 {-60 if i == 2 else 0},0,{(50, -50, 0)[i]} / 16 0,0,0 o' for i in range(3)}})
    r.anim('death', 18, {'body': '8 0,0,170 i / 18 0,0,176', 'body.p': '4 0,5,0 o / 10 0,5,0 i / 18 0,4.4,0', 'head.s': '18 0.7,0.6,0.7', **{f'leg{i}': f'8 {40 if i < 2 else -40},0,0 / 11 -20,0,0 / 14 20,0,0 / 18 0,0,0' for i in range(4)}}, hold=True); return r


@creature
def root_shaman():
    s = 0.56; r = Rig('root_shaman'); bk = wood(BARK, base=0.46); sk = skin(ramp('1e140c 3a2818 5a4026 7e5e3a a48456 ccb088'), 0.5, 0.3); lf = feathers(LEAF, 4, 0.52); lo = feathers(LEAF, 5, 0.42, tip=ramp('5a3a10 8c6018 c08a28 e8b84a')); gem = light(GEM, 0.62); Y = lambda q: q * s; bone = bone_mat()
    o = humanoid(r, s, sk, 0.82, 'man', sk, bk, pelvis=bk); r.box('head', sk, (-3.6 * s, Y(51.6), -3 * s), (7.2 * s, 8 * s, 7 * s))
    # the mask: a long board with a brow, a nose, painted cheeks and teeth, bigger than the head
    r.bone('mask', 'head', (0, Y(55), -4 * s), (6, 0, 0)); a = r.box('mask', wood(ramp('2a160a 502c14 7c4a22 a86c34 cc9450'), base=0.54), (-6 * s, Y(46.6), -6 * s), (12 * s, 17 * s, 2 * s)); W, H, _ = a['size']; E = W // 2 - 1
    rows = ['w' * W, '.' * W, 'r' * (W // 2 - 1) + '..' + 'r' * (W - W // 2 - 1), 'k' * E + '.' * (W - 2 * E) + 'k' * E, 'kee'.ljust(E, 'k')[:E] + '.' * (W - 2 * E) + 'kee'.ljust(E, 'k')[:E][::-1], '.' * W, 'w' + '.' * (W - 2) + 'w', 'ww' + '.' * (W - 4) + 'ww', 'k' * W, 'fk' * W, 'k' * W]; r.decal(a, 'n', 0, 0, [q[:W] for q in rows[:H]], {'w': 'f0e6cc', 'r': 'b83a24', 'k': '180c06', 'e': 'a8ff5a*', 'f': 'f0e6cc'})
    r.box('mask', bk, (-6.6 * s, Y(59.6), -7 * s), (13.2 * s, 2.2 * s, 2.4 * s)); r.box('mask', bk, (-1.2 * s, Y(53.4), -7.8 * s), (2.4 * s, 6.4 * s, 2.4 * s))
    for sd in (-1, 1): r.box('mask', bone, (sd * 6.6 * s - 0.8 * s, Y(48), -5.6 * s), (1.6 * s, 4 * s, 1.6 * s))
    # antlers that are branches, with leaves
    for sd in (-1, 1):
        n = r.bone(f'horn{sd}', 'head', (sd * 3 * s, Y(60.6), -1 * s), (-6, 0, sd * -34)); X, Z = sd * 3 * s, -1 * s; r.box(n, bk, (X - 1 * s, Y(60), Z - 1 * s), (2 * s, 9 * s, 2 * s)); m = r.bone(f'horn{sd}b', n, (X, Y(68.4), Z), (0, 0, sd * 30)); r.box(m, bk, (X - 0.8 * s, Y(68), Z - 0.8 * s), (1.6 * s, 8 * s, 1.6 * s))
        r.tilt(n, bk, (X, Y(65), Z), (30, 0, sd * -40), (-0.7 * s, 0, -0.7 * s), (1.4 * s, 6 * s, 1.4 * s)); r.tilt(m, bk, (X, Y(71), Z), (-20, 0, sd * -50), (-0.6 * s, 0, -0.6 * s), (1.2 * s, 5 * s, 1.2 * s)); r.tilt(m, lf, (X, Y(75), Z), (0, 20, sd * 20), (-2.4 * s, -5 * s, 0), (4.8 * s, 6 * s, 0), name=f'sprig{sd}'); r.tilt(n, lf, (X + sd * 2 * s, Y(67), Z), (0, -30, sd * -30), (-2 * s, -5 * s, 0), (4 * s, 6 * s, 0))
    # a mantle of leaves in three layers, moss and a belt of roots
    for i, (w, y0, l, z) in enumerate(((17, 50.6, 8, 4), (19, 46, 9, 4.8), (20, 40, 12, 5.6))): r.tilt('chest', lo if i else lf, (0, Y(y0), z * s), (8 + i * 2, 0, 0), (-w / 2 * s, -l * s, 0), (w * s, l * s, 1), name=f'cloak{i}')
    r.box('chest', lf, (-8.8 * s, Y(45.4), -5 * s), (17.6 * s, 5.4 * s, 10 * s)); r.tilt('chest', lf, (0, Y(46), -5 * s), (-6, 0, 0), (-6.4 * s, -6 * s, -0.4 * s), (12.8 * s, 6.4 * s, 1), name='bib')
    for i, x in enumerate((-4, -1.4, 1.4, 4)): r.box('chest', bone, ((x - 0.6) * s, Y(41.6 - 0.8 * (i in (1, 2))), -6.6 * s), (1.2 * s, 3 * s, 1.2 * s))
    skirt(r, s, lo, wood(ramp('2a1a0e 4e341c 7a5630 a88048')), 28.4, 13, 12.6, 8.6)
    for n, sd in SIDES: x = o[f'{n}_arm'][0]; r.box(f'{n}_fore', bk, (x - 2.8 * s, Y(27), -2.8 * s), (5.6 * s, 3 * s, 5.6 * s)); r.tilt(f'{n}_fore', lf, (x + sd * 2 * s, Y(33), 0), (0, 0, sd * 16), (-0.2 * s, -7 * s, -2.4 * s), (0, 7 * s, 4.8 * s), name=f'{n}_frond')
    tx, ty, tz = staff(r, 'r_hand', (o['r_hand'][0], o['r_hand'][1], o['r_hand'][2] - 1 * s), s, 56, bk, front=True); r.tilt('weapon', gem, (tx, ty + 4 * s, tz), (0, 45, 0), (-1.8 * s, -2.6 * s, -1.8 * s), (3.6 * s, 5.2 * s, 3.6 * s))
    for i in range(3): q = math.radians(120 * i + 30); n = r.bone(f'root{i}', 'weapon', (tx + 1.2 * s * math.cos(q), ty - 1 * s, tz + 1.2 * s * math.sin(q)), (34 * math.sin(q), 0, -34 * math.cos(q))); p = r.bones[n]['p']; r.box(n, bk, (p[0] - 0.7 * s, p[1], p[2] - 0.7 * s), (1.4 * s, 5.4 * s, 1.4 * s)); r.tilt(n, bk, (p[0], p[1] + 5 * s, p[2]), (-60 * math.sin(q), 0, 60 * math.cos(q)), (-0.6 * s, 0, -0.6 * s), (1.2 * s, 4.6 * s, 1.2 * s))
    r.tilt('weapon', lf, (tx, ty - 3 * s, tz), (0, 0, 20), (0, -8 * s, -2 * s), (0, 8 * s, 4 * s), name='tassel')
    moves_humanoid(r, idle=56, walk=26, stride=24, arm=12); humanoid_moves(r, two=False, s=s)
    warp(r, 'sweep', 15, 'attack', 10, 24); warp(r, 'call', 20, 'heal', 20, 42); warp(r, 'stomp', 16, 'roots', 12, 30); warp(r, 'cast', 10, 'cast', 12, 40); r.anims['call'] = r.anims.pop('cast'); lie_down(r); only(r, 'idle', 'walk', 'attack', 'heal', 'roots', 'call', 'death')
    for m in ('idle', 'walk'): fixed(r, m, r_arm='-46,0,10', r_fore='-44,0,0', weapon='-10,0,0'); L = r.anims[m]['len']; over(r, m, {**{f'cloak{i}': f'0 {k},0,0 / {L // 2} {k + 4 + i},0,0 / {L} {k},0,0' for i in range(3) for k in [10 if m == 'walk' else 0]}, 'tassel': f'0 0,0,0 / {L // 2} 10,0,8 / {L} 0,0,0'})
    over(r, 'heal', {'weapon': '0 -10,0,0 / 12 20,0,0 / 20 80,0,0 o / 34 80,0,0 / 42 -10,0,0'})
    over(r, 'roots', {'r_arm': '8 -120,0,14 o / 12 -50,0,4 i / 22 -50,0,4 / 30 -46,0,10', 'r_fore': '8 -50,0,0 / 12 -30,0,0 i / 22 -30,0,0 / 30 -44,0,0', 'weapon': '8 40,0,0 / 12 -20,0,0 i / 22 -20,0,0 / 30 -10,0,0'})
    over(r, 'call', {'r_arm': '0 -46,0,10 / 40 -46,0,10', 'r_fore': '0 -44,0,0 / 40 -44,0,0', 'weapon': '0 -10,0,0 / 40 -10,0,0', 'l_hand': '12 -30,0,0 / 16 30,0,0 / 20 -40,0,0 o / 30 -40,0,0 / 40 0,0,0'}); return r


def wraps(base=0.5, seed=23, dirt=0.3):
    """bandages that go around, each turn a little crooked over the one before"""
    def m(f):
        along = (f.x if f.side in 'nsud' else f.z); y = (f.y if f.side not in 'ud' else f.z) + 0.24 * along; row = np.floor(y / 3); q = y / 3 - row
        t = base + 0.04 + 0.18 * (noise(np.stack([row, row, 0 * row], -1), 0.51, seed) - 0.5) + 0.2 * (q - 0.4) - 0.24 * (q < 0.3) + 0.05 * (noise(f.p, 1.3, seed + 1) - 0.5) - dirt * smooth(0.6, 0.85, noise(f.p, 6, seed + 2)) + around(f, 0.1); return paint(f, t, LINEN, 9)
    return m


@creature
def royal_mummy():
    s = 0.54; r = Rig('royal_mummy'); w = wraps(); gd = metal(ramp('4a2408 8a4c10 c8861c f0bc34 ffe27a fff8cc'), 0.56, hammered=0.08); dirty = cloth(LINEN, 0.42, ragged=4, wide=5); Y = lambda q: q * s
    def striped(f): rgb, a, _ = gd(f); on = (np.round(f.y if f.side not in 'ud' else f.z).astype(int) % 3 == 0) if f.side != 'u' else (np.round(np.abs(f.x)).astype(int) % 3 == 0); return np.where(on[..., None], paint(f, 0.5 + 0.2 * f.v, BLUE)[0], rgb), a, None
    o = humanoid(r, s, w, 0.98, 'man', w, w)
    # the mask of gold: a calm face with eyes that are not, the striped cloth of kings, a cobra and a beard
    a = r.box('head', gd, (-4.4 * s, Y(51.6), -5 * s), (8.8 * s, 9.6 * s, 9 * s)); W = a['size'][0]; r.decal(a, 'n', 0, 1, ['b' * 2 + '.' * (W - 4) + 'b' * 2, 'be' + '.' * (W - 4) + 'eb', '.' * W], {'b': '0c1c50', 'e': '6ae0ff*'}); r.box('head', gd, (-0.8 * s, Y(54.4), -6.2 * s), (1.6 * s, 3.4 * s, 1.6 * s)); r.box('head', plain('12245a'), (-1 * s, Y(46.6), -6.2 * s), (2 * s, 5.4 * s, 2 * s)); r.box('head', gd, (-1.2 * s, Y(46), -6.4 * s), (2.4 * s, 1 * s, 2.4 * s))
    r.box('head', striped, (-5.6 * s, Y(59.4), -5.6 * s), (11.2 * s, 3.4 * s, 11 * s)); r.box('head', striped, (-5.4 * s, Y(49), 1 * s), (10.8 * s, 12 * s, 4.6 * s))
    for sd in (-1, 1): r.tilt('head', striped, (sd * 5 * s, Y(61), -1 * s), (0, 0, sd * 12), (-1.4 * s, -15.6 * s, -4 * s), (2.8 * s, 15.6 * s, 6.6 * s), name=f'nemes{sd}')
    r.box('head', gd, (-0.9 * s, Y(60.4), -7.2 * s), (1.8 * s, 5 * s, 2 * s)); r.box('head', gd, (-1.5 * s, Y(63), -7.8 * s), (3 * s, 2.4 * s, 1.6 * s)); r.decal(r.boxes[-1], 'n', 0, 0, ['r.r'], {'r': 'ff4030*'})
    # a wide collar in rows, a pectoral with a scarab, a belt and an apron
    def collar(f): rgb, a, _ = gd(f); k = (f.j if f.side not in 'ud' else np.round(np.abs(f.x) + 0 * f.z).astype(int)) % 3; rgb = np.where((k == 1)[..., None], paint(f, 0.5, BLUE)[0], np.where((k == 2)[..., None] & (f.i % 2 == 0)[..., None], paint(f, 0.5, RED)[0], rgb)); return rgb, a, None
    r.box('chest', collar, (-9.4 * s, Y(44.4), -5.8 * s), (18.8 * s, 5.2 * s, 11.6 * s)); r.box('chest', gd, (-2.6 * s, Y(40), -6.4 * s), (5.2 * s, 4.6 * s, 1.4 * s)); r.decal(r.boxes[-1], 'n', 0, 0, ['.b.', 'bbb', '.b.'], {'b': '4adcc0*'}); r.box('hips', gd, (-7 * s, Y(28), -4.6 * s), (14 * s, 2.6 * s, 9.2 * s)); r.tilt('hips', striped, (0, Y(28.4), -4.8 * s), (-4, 0, 0), (-3.2 * s, -14 * s, -0.4 * s), (6.4 * s, 14 * s, 1), name='skirt_f')
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.box(f'{n}_fore', gd, (x - 3.2 * s, Y(30.4), -3.2 * s), (6.4 * s, 2.8 * s, 6.4 * s)); r.tilt(f'{n}_fore', dirty, (x, Y(29), 2 * s), (10, 0, sd * 6), (-1.4 * s, -13 * s, 0), (2.8 * s, 13 * s, 0), name=f'{n}_strip'); r.tilt(f'{n}_arm', dirty, (x + sd * 2 * s, Y(40), 1 * s), (0, 0, sd * 8), (0, -10 * s, -1.4 * s), (0, 10 * s, 2.8 * s), name=f'{n}_strip2')
    r.tilt('hips', dirty, (3 * s, Y(27), 3.6 * s), (12, 0, 0), (-1.5 * s, -18 * s, 0), (3 * s, 18 * s, 0), name='trail')
    # the bandage that it throws: from its breast to the front
    r.bone('band', 'root', (-2, 21, -8)); r.box('band', w, (-3.4, 20.4, -18), (2.8, 1.2, 10)); r.bone('noose', 'root', (-2, 21, -8)); r.box('noose', w, (-4.6, 18.8, -11.4), (5.2, 4.4, 3.4))
    moves_humanoid(r, idle=60, walk=32, stride=20, arm=6); humanoid_moves(r, s=s); warp(r, 'cleave', 18, 'attack', 13, 28); warp(r, 'call', 20, 'sand', 14, 36); warp(r, 'throw', 15, 'wrap', 13, 36); lie_down(r, 28); only(r, 'idle', 'walk', 'attack', 'sand', 'wrap', 'death')
    for m in ('idle', 'walk'):
        L = r.anims[m]['len']; k = 0 if m == 'idle' else 8; over(r, m, {'r_arm': f'0 -52,0,4 / {L // 2} -46,0,6 / {L} -52,0,4', 'l_arm': f'0 -38,0,-6 / {L // 2} -44,0,-4 / {L} -38,0,-6', 'r_fore': f'0 -26,0,0 / {L} -26,0,0', 'l_fore': f'0 -34,0,0 / {L} -34,0,0', 'head': f'0 4,0,6 / {L // 2} 8,0,-5 / {L} 4,0,6', 'band.s': f'0 0.01 / {L} 0.01', 'noose.s': f'0 0.01 / {L} 0.01', **{f'{n}_strip': f'0 60,0,0 / {L // 2} 72,0,8 / {L} 60,0,0' for n in 'rl'}, 'trail': f'0 {k},0,0 / {L // 2} {k + 8},0,6 / {L} {k},0,0'})
    over(r, 'attack', {'r_arm': '7 -160,0,10 o / 10 -166,0,10 / 13 -50,-6,0 i / 20 -46,-6,0 / 28 -52,0,4', 'l_arm': '7 -160,0,-10 o / 10 -166,0,-10 / 13 -50,6,0 i / 20 -46,6,0 / 28 -38,0,-6', 'chest': '7 -24,0,0 o / 10 -28,0,0 / 13 36,0,0 i / 20 34,0,0 / 28 0,0,0'})
    over(r, 'wrap', {'r_arm': '0 -52,0,4 / 9 -30,40,30 o / 13 -90,-14,0 i / 19 -90,-14,0 / 26 -50,-20,0 / 36 -52,0,4', 'r_fore': '0 -26,0,0 / 9 -90,0,0 / 13 0,0,0 i / 19 0,0,0 / 26 -80,0,0 / 36 -26,0,0', 'l_arm': '0 -38,0,-6 / 13 20,0,-30 / 19 -80,10,0 / 26 -40,14,0 / 36 -38,0,-6', 'band.s': '0 0.01 / 12 0.01 / 13 1,1,0.1 / 19 1,1,12 l / 21 1,1.4,12 / 27 1,1,0.4 / 28 0.01 / 36 0.01', 'noose.s': '0 0.01 / 12 0.01 / 13 1 / 27 1 / 28 0.01 / 36 0.01', 'noose.p': '13 0,0,0 / 19 0,0,-118 l / 21 0,0,-118 / 27 0,0,-4 / 36 0,0,0'})
    over(r, 'sand', {'band.s': '0 0.01 / 36 0.01', 'noose.s': '0 0.01 / 36 0.01'}); return r


@creature
def scorpion():
    s = 0.78; r = Rig('scorpion'); sh = chitin(ramp('1c0c06 3e1c0c 6e3816 a05c24 d08c40 f8d088'), base=0.46, mark=(ramp('0c0604 1c0e08 341a0e 50301a'), 4, 0.62)); pale = chitin(ramp('3a2410 6e4a20 a47a3a d4ac64 f4dca4'), 31, 0.5); st = horn(ramp('140a10 3a1430 6c2450 a84a80 e8a0c0'), 50, base=0.5); Y = 7 * s; r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, Y, 0))
    r.box('body', sh, (-7 * s, Y - 2.6 * s, -9 * s), (14 * s, 5.4 * s, 9 * s)); r.box('body', sh, (-5.4 * s, Y - 1.8 * s, -10.4 * s), (10.8 * s, 4 * s, 2 * s))
    for i, (w, h) in enumerate(((13.4, 6), (12.4, 5.8), (11, 5.2), (9.4, 4.6))): r.box('body', sh, (-w / 2 * s, Y - 2.6 * s, i * 2.8 * s - 0.6 * s), (w * s, h * s, 2.6 * s)); r.box('body', pale, (-w * 0.42 * s, Y - 2.9 * s, i * 2.8 * s - 0.4 * s), (w * 0.84 * s, 2 * s, 2.8 * s))
    r.bone('head', 'body', (0, Y, -10 * s)); a = r.box('head', sh, (-3.6 * s, Y - 1.6 * s, -13 * s), (7.2 * s, 4 * s, 3.6 * s)); W = a['size'][0]; r.decal(a, 'n', 0, 0, ['e' + '.' * (W - 2) + 'e', '.' + 'e' + '.' * (W - 4) + 'e' + '.'], {'e': 'ffb03c*'})
    for n, sd in SIDES:
        f = r.bone(f'{n}_fang', 'head', (sd * 1.8 * s, Y - 1 * s, -12.6 * s), (20, 0, 0)); r.box(f, pale, (sd * 1.8 * s - 1 * s, Y - 2.2 * s, -15.4 * s), (2 * s, 2 * s, 3.2 * s))
        # pincers: arm, forearm, a fat hand and a finger that closes
        a = r.bone(f'{n}_arm', 'body', (sd * 6 * s, Y, -8 * s), (0, sd * 42, sd * 8)); r.box(a, sh, (sd * 6 * s - (0 if sd > 0 else 8 * s), Y - 1.5 * s, -9.6 * s), (8 * s, 3 * s, 3.2 * s)); f = r.bone(f'{n}_fore', a, (sd * 13.6 * s, Y, -8 * s), (0, sd * 74, 0)); r.box(f, sh, (sd * 13.6 * s - (0 if sd > 0 else 6 * s), Y - 1.8 * s, -9.8 * s), (6 * s, 3.6 * s, 3.6 * s))
        h = r.bone(f'{n}_hand', f, (sd * 19 * s, Y, -8 * s), (0, sd * -6, 0)); lo = lambda x, l: sd * x * s - (0 if sd > 0 else l * s); r.box(h, sh, (lo(18.6, 7), Y - 2.8 * s, -11.6 * s), (7 * s, 5.6 * s, 7.4 * s)); r.box(h, sh, (lo(25, 7), Y - 1.6 * s, -11.8 * s), (7 * s, 3 * s, 2.6 * s)); r.box(h, pale, (lo(31.4, 2.4), Y - 1 * s, -11 * s), (2.4 * s, 1.8 * s, 1.8 * s)); c = r.bone(f'{n}_claw', h, (sd * 25 * s, Y, -5 * s), (0, sd * 14, 0)); r.box(c, sh, (lo(24.6, 7), Y - 1.4 * s, -6.6 * s), (7 * s, 2.6 * s, 2.6 * s)); r.box(c, pale, (lo(31, 2.2), Y - 0.9 * s, -6.8 * s), (2.2 * s, 1.6 * s, 1.8 * s))
        for i in range(4):
            z = (-6 + i * 3.6) * s; an = (34, 12, -12, -36)[i]; a = r.bone(f'{n}{i}_a', 'body', (sd * 5.6 * s, Y - 0.6 * s, z), (0, sd * an, sd * -28)); r.box(a, sh, (lo(5.6, 8), Y - 1.6 * s, z - 1.1 * s), (8 * s, 2.2 * s, 2.2 * s)); b = r.bone(f'{n}{i}_b', a, (sd * 13.2 * s, Y - 0.6 * s, z), (0, 0, sd * 82)); r.box(b, sh, (lo(13, 8), Y - 1.3 * s, z - 0.9 * s), (8 * s, 1.8 * s, 1.8 * s)); r.box(b, pale, (lo(20.4, 2.6), Y - 0.9 * s, z - 0.6 * s), (2.6 * s, 1.1 * s, 1.1 * s))
    p = 'body'; z = 10.4 * s; y = Y + 0.4 * s; names = []
    for i, (l, w) in enumerate(((7, 5.4), (7, 5), (6.6, 4.6), (6.2, 4.4), (6, 4.6))): n = r.bone(f'tail{i + 1}', p, (0, y, z), ((42, 46, 40, 34, 30)[i], 0, 0)); r.box(n, sh, (-w / 2 * s, y - w / 2 * s, z), (w * s, w * s, (l + 0.6) * s)); r.box(n, pale, (-0.7 * s, y + (w / 2 - 0.4) * s, z + 0.6 * s), (1.4 * s, 1.2 * s, (l - 1.6) * s)); p = n; z += l * s; names.append(n)
    t = r.bone('sting', p, (0, y, z), (10, 0, 0)); r.box(t, st, (-2.8 * s, y - 2.6 * s, z), (5.6 * s, 5.2 * s, 5.4 * s)); u = r.bone('needle', t, (0, y, z + 5 * s), (46, 0, 0)); r.box(u, st, (-1.1 * s, y - 1.1 * s, z + 4.6 * s), (2.2 * s, 2.2 * s, 4 * s)); r.box(u, light(ramp('6cc828 b4f45a eaffa8'), 0.6), (-0.6 * s, y - 0.6 * s, z + 8 * s), (1.2 * s, 1.2 * s, 3 * s))
    leg = {}
    for i in range(4):
        for n, sd in SIDES: ph = ((i % 2) * 0.5 + (0.5 if sd > 0 else 0)) % 1; leg[f'{n}{i}_a'] = ((0, sd * 20, sd * 0), ph); leg[f'{n}{i}_b'] = ((0, 0, -sd * 18), ph + 0.25)
    sway = lambda a: {n: ((a, a * 1.4, 0), 0.1 * i) for i, n in enumerate(names)}
    r.wave('idle', 50, {'body.p': ((0, 0.4, 0), 0), **sway(2.4), 'sting': ((8, 0, 0), 0.3), 'r_claw': ((0, 12, 0), 0, (0, -4, 0), 2), 'l_claw': ((0, 12, 0), 0.3, (0, 4, 0), 2), 'r_arm': ((3, 4, 0), 0.1), 'l_arm': ((3, 4, 0), 0.6), 'r_fang': ((0, 12, 0), 0, (0, 0, 0), 3), 'l_fang': ((0, -12, 0), 0, (0, 0, 0), 3)})
    r.wave('walk', 14, {**leg, 'body.p': ((0, 0.5, 0), 0.1, (0, 0, 0), 2), 'body': ((0, 3, 0), 0), **sway(3), 'r_arm': ((3, 6, 0), 0.1), 'l_arm': ((3, 6, 0), 0.6)})
    # one pincer (8) and then the other (14)
    grab = lambda n, sd, t: {f'{n}_arm': f'{t - 4} 0,{sd * 26},{sd * 14} o / {t} 0,{sd * -30},0 i / {t + 4} 0,{sd * -26},0 / 26 0,0,0', f'{n}_fore': f'{t - 4} 0,{sd * -40},0 o / {t} 0,{sd * 4},0 i / {t + 4} 0,{sd * 4},0 / 26 0,0,0', f'{n}_claw': f'{t - 4} 0,{sd * -46},0 o / {t} 0,{sd * -46},0 / {t + 1} 0,{sd * 10},0 i / {t + 5} 0,{sd * 8},0 / 26 0,0,0'}
    r.anim('attack', 26, {**grab('r', -1, 8), **grab('l', 1, 14), 'body': '4 0,14,0 / 8 0,-20,0 i / 10 0,-20,0 / 14 0,20,0 i / 18 0,16,0 / 26 0,0,0', 'body.p': '4 0,0,2 / 8 0,0,-3 i / 11 0,0,-1 / 14 0,0,-4 i / 26 0,0,0', 'tail1': '8 -10,0,0 / 14 -10,0,0 / 26 0,0,0'})
    # the tail draws back, and falls in front of it: 16
    r.anim('sting', 34, {'body': '10 -8,0,0 o / 16 10,0,0 i / 24 10,0,0 / 34 0,0,0', 'body.p': '10 0,1.6,5 o / 16 0,1,-5 i / 24 0,1,-5 / 34 0,0,0', 'tail1': '10 -34,0,0 o / 16 40,0,0 i / 24 38,0,0 / 34 0,0,0', 'tail2': '10 8,0,0 o / 16 0,0,0 i / 34 0,0,0', 'tail3': '10 14,0,0 / 16 -16,0,0 i / 24 -14,0,0 / 34 0,0,0', 'tail4': '10 14,0,0 / 16 -20,0,0 i / 24 -18,0,0 / 34 0,0,0', 'tail5': '10 16,0,0 / 16 -16,0,0 i / 24 -14,0,0 / 34 0,0,0', 'sting': '10 30,0,0 / 16 14,0,0 i / 24 14,0,0 / 34 0,0,0', 'needle.s': '10 1.4 / 16 1.3 / 34 1', 'r_arm': '10 0,-30,-10 / 24 0,-36,-10 / 34 0,0,0', 'l_arm': '10 0,30,10 / 24 0,36,10 / 34 0,0,0', 'r_claw': '10 0,40,0 / 24 0,40,0 / 34 0,0,0', 'l_claw': '10 0,-40,0 / 24 0,-40,0 / 34 0,0,0'})
    r.anim('death', 26, {'body.p': '6 0,3,0 o / 12 0,-3,0 i', 'body': '6 -16,0,10 / 12 0,0,0 i', **{f'{n}{i}_a': f'6 0,0,{sd * -20} / 12 0,0,{sd * 26} i / 26 0,0,{sd * 22}' for i in range(4) for n, sd in SIDES}, **{f'{n}{i}_b': f'12 0,0,{sd * 20} / 26 0,0,{sd * 50}' for i in range(4) for n, sd in SIDES}, 'tail1': '6 -30,0,0 / 16 -40,30,0 i', 'tail2': '16 -46,10,0 i', 'tail3': '16 -36,10,0 i', 'tail4': '16 -30,10,0 i', 'tail5': '16 -24,0,0 i', 'r_claw': '6 0,40,0 / 14 0,0,0', 'l_claw': '6 0,-40,0 / 14 0,0,0'}, hold=True); return r
