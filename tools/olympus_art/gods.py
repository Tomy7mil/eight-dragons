"""The gods of the sky, the sea, the war and the dead, and the two titans."""
from creatures import *
from trials import add_wave
from monsters import dragon_head

STORM = ramp('2a4a9c 4a86e8 8cc8ff d8f0ff ffffff'); SOULS = ramp('0a5a5a 1a9c94 3fe0d0 b8fff4'); SAND = ramp('7a4a10 c88420 f8c850 fff0b0')


def frozen(r, b, v):   # keeps a bone turned while it idles and walks
    for a in ('idle', 'walk'):
        if a in r.anims: r.anims[a]['bones'].setdefault(b, {})['r'] = [[0, *v, 'l'], [r.anims[a]['len'], *v, 'l']]


def bolt(r, bone, at, s, name='weapon', L=34, mat=None):
    """a thunderbolt of light: three broken pieces to each side of the hand, with barbs"""
    x, y, z = at; m = mat or light(STORM, 0.72, scale=4); core = plain('ffffff', True); r.bone(name, bone, at); r.box(name, metal(GOLD, 0.6), (x - 1.2 * s, y - 1.2 * s, z - 3 * s), (2.4 * s, 2.4 * s, 6 * s))
    for sd in (-1, 1):
        p = name; q = (x, y, z + sd * 2.6 * s)
        for i, (l, w, rx) in enumerate(((9, 3, 24), (4, 2.6, -110), (11, 2.2, 116), (3, 1.8, -112), (9, 1.4, 108))):
            b = r.bone(f'{name}_{"a" if sd < 0 else "b"}{i}', p, q, (rx * sd, 0, 0)); l *= L / 34; z0 = q[2] if sd > 0 else q[2] - l * s; r.box(b, m, (q[0] - w / 2 * s, q[1] - w * 0.3 * s, z0), (w * s, w * 0.6 * s, l * s)); r.box(b, core, (q[0] - w * 0.22 * s, q[1] - w * 0.34 * s, z0), (w * 0.44 * s, w * 0.68 * s, l * s)); p = b; q = (q[0], q[1], q[2] + sd * l * 0.92 * s)


def laurel(r, s, mat, y=59, base=0.0, bone='head', w=9.6):
    r.box(bone, mat, (-w / 2 * s, base + y * s, -5.6 * s), (w * s, 1 * s, (w + 0.6) * s))
    for i in range(9):
        a = math.radians(-150 + i * 37.5) if False else math.radians(i * 40 - 160); x, z = math.sin(a) * (w / 2 + 0.2) * s, -math.cos(a) * (w / 2 + 0.6) * s; r.tilt(bone, mat, (x, base + (y + 0.4) * s, z), (-24, math.degrees(-a), 0), (-0.8 * s, 0, -0.4 * s), (1.6 * s, 3.2 * s, 0.8 * s), name=f'leaf{i}')


@creature
def ares():
    s = 1.24; r = Rig('ares'); blood = ramp('5c0408 a80c10 f0301c ff9a5c ffe8c0'); sk = skin(ramp('3c1410 6e2c20 9c4a34 c8704e e8a07c fcd0b0'), 0.55, 0.14, veins=(blood, 11, 0.03, 0.25)); ds = metal(DARKSTEEL, 0.46, engraved='key', veins=(blood, 12, 0.04, 0.4)); dk = metal(DARKSTEEL, 0.4, rivets=True); gd = metal(GOLD, 0.48); cl = cloth(ramp('1c0408 400a0e 741418 a82420 d84c34'), 0.46, trim=GOLD, ragged=5); hot = light(blood, 0.66); Y = lambda q: q * s
    o = humanoid(r, s, sk, 1.16, 'man', dk, dk, pelvis=dk); head_man(r, s, sk, None, hair(ramp('0c0608 2a1010 4a1c18 7c3424'), 0.5), 'ff5a2a*'); corinthian(r, s, dk, ramp('3c0408 8a0c10 d42a1c ff7a3c'), eyes='ff6a2a*', high=1.7, gold=gd)
    for sd in (-1, 1):
        b = r.tilt('head', dk, (sd * 4.8 * s, Y(59), 0), (0, 0, sd * -58), (-1.2 * s, 0, -1.6 * s), (2.4 * s, 6 * s, 3.2 * s), name=f'horn{sd}'); r.tilt(b, metal(SILVER, 0.55), (sd * 4.8 * s, Y(64.6), 0), (0, 0, sd * 46), (-0.8 * s, 0, -1.1 * s), (1.6 * s, 6 * s, 2.2 * s), name=f'horn{sd}b')
    cuirass(r, s, ds, o, 1.14, trim=gd); lion = r.box('chest', gd, (-3 * s, Y(40), -8 * s), (6 * s, 6 * s, 2 * s)); W = lion['size'][0]; r.decal(lion, 'n', max(0, (W - 7) // 2), 0, GORGON[:7] if W > 8 else ['#.###.#', '#######', 'e+###+e', '#######', '.##o##.', '..#o#..'], {'#': '6e4216', '+': 'ff5a2a*', 'e': '6e4216', 'o': '1c0408'})
    skirt(r, s, cl, gd, 28, 14, 15.4, 11, straps=ds, bulk=1.08); bracers(r, s, ds, o, 1.14); pauldrons(r, s, ds, o, 1.1, layers=3, spike=metal(SILVER, 0.5)); cape(r, s, cl, 17, 40, z=6.4)
    for n, sd in SIDES: ax = o[f'{n}_arm'][0]; r.tilt(f'{n}_arm', metal(SILVER, 0.5), (ax + sd * 3 * s, Y(47), 0), (0, 0, sd * -58), (-0.9 * s, 0, -0.9 * s), (1.8 * s, 6 * s, 1.8 * s))
    bl = metal(DARKSTEEL, 0.55, veins=(blood, 8, 0.06, 0.7)); sword(r, 'r_hand', o['r_hand'], 1.3 * s, 30, blade=bl, hilt=gd, w=4.6); sword(r, 'l_hand', o['l_hand'], 1.3 * s, 24, name='weapon2', blade=bl, hilt=gd, w=4)
    moves_humanoid(r, idle=50, walk=22, stride=34, heavy=1.2, capes=3); humanoid_moves(r, two=False, s=s)
    # whirls with both swords: blows at 10, 16, 22 and 28
    arm = lambda sd: f'6 -80,{sd * -20},{sd * 60} o / 30 -84,{sd * -20},{sd * 76} / 44 0,0,0'
    r.anim('whirl', 44, {'root': '6 0,50,0 o / 10 0,-60,0 / 16 0,-300,0 l / 22 0,-540,0 l / 28 0,-720,0 l / 34 0,-720,0 / 44 0,-720,0', 'r_arm': arm(1), 'l_arm': arm(-1), 'r_fore': '6 -20,0,0 / 30 0,0,0', 'l_fore': '6 -20,0,0 / 30 0,0,0', 'weapon': '6 80,0,0 / 30 80,0,0 / 44 0,0,0', 'weapon2': '6 80,0,0 / 30 80,0,0 / 44 0,0,0', 'chest': '6 -6,0,0 / 14 14,0,0 / 30 14,0,0 / 44 0,0,0', 'hips.p': f'8 0,{-4 * s},0 / 28 0,{-4 * s},0 / 44 0,0,0', 'l_leg': '8 -30,0,-12 / 28 -30,0,-12 / 44 0,0,0', 'l_shin': '8 50,0,0 / 28 50,0,0 / 44 0,0,0', 'r_leg': '8 14,0,12 / 28 14,0,12 / 44 0,0,0', 'r_shin': '8 40,0,0 / 28 40,0,0 / 44 0,0,0', 'cape': '10 50,0,0 / 28 50,0,0 / 44 0,0,0'}); r.anims['whirl']['bones']['root']['r'][-1] = [44, 0, -720, 0, 's']
    # crossed blow of both: 14
    r.anim('cross', 32, {'chest': '9 -20,0,0 o / 14 28,0,0 i / 20 26,0,0 / 32 0,0,0', 'r_arm': '9 -150,-10,34 o / 14 -56,-34,-14 i / 20 -50,-40,-16 / 32 0,0,0', 'l_arm': '9 -150,10,-34 o / 14 -56,34,14 i / 20 -50,40,16 / 32 0,0,0', 'r_fore': '9 -40,0,0 / 14 -10,0,0 i / 32 0,0,0', 'l_fore': '9 -40,0,0 / 14 -10,0,0 i / 32 0,0,0', 'head': '9 10,0,0 / 14 -20,0,0 i / 32 0,0,0', 'l_leg': '14 -40,0,-4 i / 20 -40,0,-4 / 32 0,0,0', 'l_shin': '14 40,0,0 i / 20 40,0,0 / 32 0,0,0', 'r_leg': '14 28,0,4 i / 20 28,0,4 / 32 0,0,0', 'hips.p': f'9 0,0,{2 * s} / 14 0,{-3 * s},{-5 * s} i / 20 0,{-3 * s},{-5 * s} / 32 0,0,0'}); return r


@creature
def poseidon():
    s = 1.3; r = Rig('poseidon'); sea = ramp('0a8a9c 2cd4d8 a8fff4 ffffff'); sk = skin(ramp('0c3444 1c5c68 3c8c90 70b8b0 a8dccc e4f8ec'), 0.56, 0.12, veins=(sea, 11, 0.032, 0.32)); sc = scales(ramp('062430 0c4454 147484 2ca8a8 78d8c4 d8fff0'), 4, 3, 0.52); foam = hair(ramp('3c6c80 6ca4b0 a4d4d8 dcf4f0 ffffff'), 0.58, 6, curl=0.8); gd = metal(GOLD, 0.52, patina=0.08); cl = cloth(ramp('062c44 0c5068 1a8090 3cb8b4 98ecd8 f0fffa'), 0.42, trim=GOLD, key=True, ragged=3); coral = horn(ramp('5c1428 9c2c40 dc5c58 f8a08c ffe0cc'), 1.6); shell = horn(ramp('4a3c5c 8a78a0 c8b4c8 f0e4dc fffaf0'), 2); Y = lambda q: q * s
    o = humanoid(r, s, sk, 1.12, 'man', sc, sc, pelvis=sc); head_man(r, s, sk, foam, foam, '8cfff4*', long=8); 
    for i in range(7): a = (i - 3) * 25; h = 8 - abs(i - 3) * 1.1; b = r.tilt('head', coral, (math.sin(math.radians(a)) * 4 * s, Y(61.4), -3 * s + abs(i - 3) * 0.9 * s), (-10, 0, -a * 0.6), (-0.9 * s, 0, -0.9 * s), (1.8 * s, h * s, 1.8 * s), name=f'crown{i}'); p = r.bones[b]['p']; r.tilt(b, coral, (p[0], p[1] + h * 0.55 * s, p[2]), (0, 0, 40 if i % 2 else -40), (-0.6 * s, 0, -0.6 * s), (1.2 * s, 3 * s, 1.2 * s), name=f'crown{i}b')
    r.box('head', gd, (-4.9 * s, Y(59.8), -5.6 * s), (9.8 * s, 2 * s, 10.4 * s)); r.box('head', light(sea, 0.7), (-1.1 * s, Y(59.7), -6.2 * s), (2.2 * s, 2.2 * s, 1 * s))
    r.box('torso', gd, (-7 * s, Y(29), -4.9 * s), (14 * s, 2.6 * s, 9.8 * s)); r.tilt('chest', cl, (-7 * s, Y(49), 0), (0, 0, -30), (-3 * s, -19 * s, -6 * s), (5 * s, 20 * s, 12 * s), name='sash'); r.box('chest', gd, (3 * s, Y(44.4), -6.8 * s), (4 * s, 4 * s, 1.6 * s)); r.box('chest', light(sea), (4 * s, Y(45.4), -7.3 * s), (2 * s, 2 * s, 1 * s))
    skirt(r, s, cl, gd, 28, 17, 15.4, 11, straps=sc, bulk=1.04); bracers(r, s, gd, o, 1.1); pauldrons(r, s, shell, o, 1.06, layers=3, spike=coral); cape(r, s, cl, 17, 42, z=6.2)
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.tilt(f'{n}_fore', cloth(ramp('0c4a5c 1c8a94 5cd0c8 d0fff0'), 0.6, alpha=200), (x + sd * 3 * s, Y(34), 0), (0, 0, sd * -12), (0 if sd > 0 else -6 * s, -8 * s, 0), (6 * s, 10 * s, 0), name=f'{n}_fin'); lx = o[f'{n}_leg']; r.tilt(f'{n}_shin', cloth(ramp('0c4a5c 1c8a94 5cd0c8 d0fff0'), 0.6, alpha=200), (lx + sd * 2 * s, Y(12), 3 * s), (0, sd * -40, 0), (0 if sd > 0 else -6 * s, -8 * s, 0), (6 * s, 9 * s, 0), name=f'{n}_lfin')
    trident(r, 'r_hand', o['r_hand'], 1.15 * s, 60, mat=metal(GOLD, 0.58, veins=(sea, 7, 0.06, 0.5))); moves_humanoid(r, idle=66, walk=28, stride=26, heavy=1.1, capes=3); humanoid_moves(r, two=False, s=s)
    for a in ('idle', 'walk'): add_wave(r, ['r_arm'], (2, 0, 1), lambda i: 0, (-24, 0, 16), anims=(a,)); add_wave(r, ['r_fore'], (1, 0, 0), lambda i: 0, (-34, 0, 0), anims=(a,)); frozen(r, 'weapon', (-32, 0, 0))
    # nails the trident in the floor: 18
    r.anim('nail', 44, {'r_arm': '11 -150,-24,6 o / 14 -154,-24,6 / 18 -40,-30,0 i / 30 -38,-30,0 / 44 0,0,0', 'l_arm': '11 -140,30,-6 o / 14 -144,30,-6 / 18 -50,40,0 i / 30 -48,40,0 / 44 0,0,0', 'r_fore': '11 -50,0,0 / 18 -50,0,0 / 30 -50,0,0 / 44 0,0,0', 'l_fore': '11 -60,0,0 / 18 -60,0,0 / 30 -60,0,0 / 44 0,0,0', 'weapon': '11 170,0,0 o / 18 176,0,0 i / 30 176,0,0 / 44 0,0,0', 'chest': '11 -20,0,0 o / 18 26,0,0 i / 30 24,0,0 / 44 0,0,0', 'head': '11 10,0,0 / 18 -16,0,0 i / 30 -16,0,0 / 44 0,0,0', 'hips.p': f'11 0,{s},0 / 18 0,{-5 * s},0 i / 30 0,{-5 * s},0 / 44 0,0,0', 'l_leg': '18 -50,0,-8 i / 30 -50,0,-8 / 44 0,0,0', 'l_shin': '18 64,0,0 i / 30 64,0,0 / 44 0,0,0', 'r_leg': '18 -16,0,8 i / 30 -16,0,8 / 44 0,0,0', 'r_shin': '18 40,0,0 i / 30 40,0,0 / 44 0,0,0', 'cape': '18 40,0,0 / 44 0,0,0'}); return r


@creature
def hades():
    s = 1.3; r = Rig('hades'); sk = skin(ramp('2c2c44 4c4e68 76809a a8b0c0 d4dadf f4f8f8'), 0.52, 0.12, veins=(SOULS, 10, 0.03, 0.34)); robe = cloth(ramp('050508 0c0c14 171726 282a40 404666 6a7494'), 0.42); hem = cloth(ramp('050508 0c0c14 171726 282a40 404666 6a7494'), 0.42, trim=ramp('0a4a4c 1a8c88 3fe0d0 b8fff4'), key=True, ragged=6, glow_trim=True); dk = metal(DARKSTEEL, 0.44, engraved='key', veins=(SOULS, 9, 0.045, 0.4)); bone = horn(ramp('43352a 6e5a44 9a8464 c4ae88 e4d4b0 f8f0d8'), 2.2); fire = flame(SOULS); hr = hair(ramp('06060a 12121c 24263a 3e4460'), 0.5, 8); Y = lambda q: q * s; base = 5 * s
    o = humanoid(r, s, sk, 1.02, 'none', pelvis=robe, belly=robe, base=base); B = lambda q: base + q * s; head_man(r, s, sk, hr, hr, '3fe0d0*', long=10, base=base)
    r.box('head', dk, (-5 * s, B(58.6), -5.4 * s), (10 * s, 3.6 * s, 10.6 * s))
    for i in range(9): a = i * 40 - 160; q = math.radians(a); h = 9 if i == 4 else 6.4 if i % 2 == 0 else 4.4; r.tilt('head', dk, (math.sin(q) * 4.6 * s, B(61.6), -math.cos(q) * 5 * s), (-12, -a, 0), (-0.9 * s, 0, -0.6 * s), (1.8 * s, h * s, 1.2 * s), name=f'crown{i}')
    r.box('head', fire, (-3.4 * s, B(62), -3.6 * s), (6.8 * s, 7 * s, 7 * s)); r.box('chest', robe, (-8.9 * s, B(36.6), -5.6 * s), (17.8 * s, 13 * s, 11.2 * s)); r.box('torso', robe, (-6.6 * s, B(29), -4.6 * s), (13.2 * s, 9 * s, 9.2 * s)); r.box('torso', dk, (-7 * s, B(29.6), -5 * s), (14 * s, 2.8 * s, 10 * s))
    for i in range(3):
        for sd in (-1, 1): r.tilt('chest', bone, (sd * 1.4 * s, B(46 - i * 3), -6 * s), (0, sd * -10, sd * 14), (0 if sd > 0 else -6 * s, -0.7 * s, -0.6 * s), (6 * s, 1.4 * s, 1.2 * s), name=f'rib{i}{sd}')
    sk0 = r.box('torso', bone, (-2.4 * s, B(28.8), -6.6 * s), (4.8 * s, 4.6 * s, 2 * s)); r.decal(sk0, 'n', 0, 1, ['.ee.ee.'[:sk0['size'][0]], '.ee.ee.'[:sk0['size'][0]]], {'e': '3fe0d0*'})
    # the robe has no feet under it, only shadow
    layers = []
    for i, (w, h, y0) in enumerate(((15, 11, 28), (17.6, 11, 18.6), (20.4, 12.6, 9.4))): n = r.bone(f'robe{i}', 'hips' if i == 0 else f'robe{i - 1}', (0, B(y0), 0)); r.box(n, hem if i == 2 else robe, (-w / 2 * s, B(y0 - h), -w * 0.36 * s), (w * s, h * s, w * 0.72 * s)); layers.append(n)
    r.box('hips', robe, (-7.4 * s, B(24.6), -5.2 * s), (14.8 * s, 5 * s, 10.4 * s)); bracers(r, s, dk, o, 1.04, legs=False, base=base); pauldrons(r, s, dk, o, 1.04, layers=3, spike=bone, base=base); cape(r, s, [robe, robe, hem], 18, 46, base=base, z=6)
    for n, sd in SIDES: x = o[f'{n}_arm'][0]; r.box(f'{n}_arm', fire, (x - 2.6 * s, B(50.4), -2.6 * s), (5.2 * s, 6 * s, 5.2 * s)); r.tilt(f'{n}_fore', robe, (x, B(33), 0), (0, 0, 0), (-3.7 * s, -11 * s, -3 * s), (7.4 * s, 10 * s, 8 * s), name=f'{n}_sleeve')
    trident(r, 'r_hand', o['r_hand'], 1.15 * s, 62, mat=metal(DARKSTEEL, 0.55, veins=(SOULS, 6, 0.07, 0.7)), shaft=dk, points=2); moves_humanoid(r, idle=70, capes=3); r.anims.setdefault('walk', dict(len=44, loop=True, hold=False, bones={b: {c: [[f[0] * 44 / 70, *f[1:]] for f in fr] for c, fr in ch.items()} for b, ch in r.anims['idle']['bones'].items()}))
    add_wave(r, layers, (4, 0, 3), lambda i: -0.16 * i); add_wave(r, layers, (4, 0, 3), lambda i: -0.16 * i, (9, 0, 0), anims=('walk',)); add_wave(r, ['chest'], (2, 3, 0), lambda i: 0, (12, 0, 0), anims=('walk',)); add_wave(r, ['cape', 'cape2', 'cape3'], (5, 2, 2), lambda i: -0.15 * i, (18, 0, 0), anims=('walk',))
    humanoid_moves(r, two=False, legs=False, s=s, sleep='stand')
    for a in ('idle', 'walk'): add_wave(r, ['r_arm'], (2, 0, 1), lambda i: 0, (-24, 0, 16), anims=(a,)); add_wave(r, ['r_fore'], (1, 0, 0), lambda i: 0, (-34, 0, 0), anims=(a,)); frozen(r, 'weapon', (-32, 0, 0))
    # he sinks in his own shadow (12), and rises (from 24 to 36)
    r.anim('sink', 44, {'root.p': f'4 0,{3 * s},0 o / 13 0,{-90 * s},0 i / 24 0,{-90 * s},0 / 36 0,{2 * s},0 o / 44 0,0,0', 'root.s': '4 1,1.05,1 / 13 0.5,1.1,0.5 / 24 0.5,1.1,0.5 / 36 1,1,1', 'chest': '4 -10,0,0 / 13 20,0,0 / 36 -10,0,0 / 44 0,0,0', 'r_arm': '4 -90,0,30 / 13 -150,0,10 / 36 -60,0,40 / 44 0,0,0', 'l_arm': '4 -90,0,-30 / 13 -150,0,-10 / 36 -60,0,-40 / 44 0,0,0'})
    # draws the souls out of the living with his left hand: from 12 to 60
    r.anim('drain', 72, {'l_arm': '12 -98,20,0 o / 24 -92,24,0 / 36 -98,20,0 / 48 -92,24,0 / 60 -98,20,0 / 72 0,0,0', 'l_fore': '12 -6,0,0 / 60 -6,0,0 / 72 0,0,0', 'l_hand': '12 -60,0,0 / 24 -40,0,0 / 36 -60,0,0 / 48 -40,0,0 / 60 -60,0,0 / 72 0,0,0', 'chest': '12 -8,26,0 / 60 -12,28,0 / 72 0,0,0', 'head': '12 0,-24,0 / 60 -6,-26,0 / 72 0,0,0', 'hips.p': f'12 0,{4 * s},0 / 60 0,{7 * s},0 / 72 0,0,0', 'cape': '20 34,0,0 / 60 30,0,0 / 72 0,0,0'}); return r


@creature
def zeus():
    s = 1.42; r = Rig('zeus'); sk = skin(ramp('6a3c2c a06448 cc9068 eab88c fadcb4 fff4dc'), 0.6, 0.1, veins=(STORM, 12, 0.03, 0.28)); wh = hair(ramp('5c6480 98a4bc ccd6e2 f0f4f8 ffffff'), 0.62, 6, curl=0.7); gd = metal(GOLD, 0.56, engraved='key'); toga = cloth(ramp('5a6488 8c98b8 bcc8dc e4eaf2 ffffff'), 0.66, trim=GOLD, key=True, folds=0.18); blue = cloth(ramp('101c4c 1c3480 3058b8 5c90e0 a8d0ff'), 0.46, trim=GOLD, key=True); arc = light(STORM, 0.7); Y = lambda q: q * s
    o = humanoid(r, s, sk, 1.14, 'man', None, gd, pelvis=toga); head_man(r, s, sk, wh, wh, 'bfe4ff*', long=6); laurel(r, s, gd, 59)
    for i, x in enumerate((-3, 0, 3)): b = r.bone(f'spark{i}', 'head', (x * 1.6 * s, Y(68 - abs(x) * 0.7), 0), (0, 0, -x * 9)); q = r.bones[b]['p']; r.box(b, arc, (q[0] - 0.7 * s, q[1], q[2] - 0.7 * s), (1.4 * s, 5 * s, 1.4 * s)); r.tilt(b, arc, (q[0], q[1] + 0.6 * s, q[2]), (0, 0, 40), (-0.6 * s, -4 * s, -0.6 * s), (1.2 * s, 4 * s, 1.2 * s), name=f'spark{i}b')
    r.tilt('chest', toga, (6.4 * s, Y(50.4), 0), (0, 0, 34), (-3.6 * s, -25 * s, -6.6 * s), (8 * s, 26 * s, 13.2 * s), name='toga'); r.box('torso', toga, (-6.9 * s, Y(29), -4.9 * s), (13.8 * s, 6 * s, 9.8 * s)); r.box('torso', gd, (-7.2 * s, Y(28.6), -5.2 * s), (14.4 * s, 2.6 * s, 10.4 * s)); eagle = r.box('torso', gd, (-3 * s, Y(27.4), -6.4 * s), (6 * s, 5 * s, 2 * s)); W = eagle['size'][0]; r.decal(eagle, 'n', max(0, (W - 7) // 2), 1, ['b.....b', 'bb.b.bb', '.bbbbb.', '..bbb..', '...b...'], {'b': '8cc8ff*'}); r.box('l_arm', gd, (o['l_arm'][0] - 3.6 * s, Y(46.6), -4.6 * s), (7 * s, 5.4 * s, 9.2 * s)); r.box('l_arm', arc, (o['l_arm'][0] - 1.4 * s, Y(47.6), -5.4 * s), (2.8 * s, 2.8 * s, 1.2 * s))
    skirt(r, s, toga, gd, 28, 21, 15.4, 11, bulk=1.06); bracers(r, s, gd, o, 1.12); cape(r, s, blue, 18, 44, z=6.4)
    rp = r.bone('halo', 'chest', (0, Y(52), 9 * s))
    for i in range(12): a = r.bone(f'ray{i}', 'halo', (0, Y(52), 9 * s), (0, 0, i * 30)); r.box(a, gd, (-3.7 * s, Y(52) + 13 * s, 8.4 * s), (7.4 * s, 1.4 * s, 1.2 * s)); r.box(a, arc if i % 3 == 0 else gd, (-0.7 * s, Y(52) + 14.4 * s, 8.6 * s), (1.4 * s, (6 if i % 3 == 0 else 3.4) * s, 0.8 * s))
    bolt(r, 'r_hand', o['r_hand'], 1.1 * s); moves_humanoid(r, idle=60, walk=28, stride=26, heavy=1.1, capes=3); humanoid_moves(r, two=False, s=s)
    for a in r.anims: L = r.anims[a]['len']; r.anims[a]['bones'].setdefault('halo', {})['r'] = [[0, 0, 0, 0, 'l'], [L, 0, 0, 30 * max(1, round(L / 24)), 'l']]
    for i in range(3): add_wave(r, [f'spark{i}'], (0, 0, 12), lambda q, i=i: i * 0.3, (0, 0, (9, 0, -9)[i]), times=2)
    r.anims['idle']['bones']['weapon'] = r.anims['walk']['bones']['weapon'] = {'r': [[0, -14, 0, 0, 'l'], [60, -14, 0, 0, 'l']]}
    # floats with open arms while the storm falls: from 14 to 70
    r.anim('storm', 84, {'hips.p': f'14 0,{14 * s},0 o / 42 0,{17 * s},0 / 70 0,{14 * s},0 / 84 0,0,0 i', 'r_arm': '14 -140,0,40 o / 42 -150,0,36 / 70 -140,0,40 / 84 0,0,0', 'l_arm': '14 -140,0,-40 o / 42 -150,0,-36 / 70 -140,0,-40 / 84 0,0,0', 'chest': '14 -16,0,0 / 70 -18,0,0 / 84 0,0,0', 'head': '14 -14,0,0 / 70 -14,0,0 / 84 0,0,0', 'l_leg': '14 -20,0,-3 / 70 -24,0,-3 / 84 0,0,0', 'l_shin': '14 40,0,0 / 70 44,0,0 / 84 0,0,0', 'r_leg': '14 8,0,3 / 70 10,0,3 / 84 0,0,0', 'r_shin': '14 16,0,0 / 70 20,0,0 / 84 0,0,0', 'cape': '20 40,0,0 / 42 26,0,0 / 60 40,0,0 / 84 0,0,0'})
    # claps, and it thunders: 14
    r.anim('clap', 34, {'r_arm': '9 -80,0,70 o / 14 -88,-34,-10 i / 22 -84,-34,-10 / 34 0,0,0', 'l_arm': '9 -80,0,-70 o / 14 -88,34,10 i / 22 -84,34,10 / 34 0,0,0', 'chest': '9 -20,0,0 o / 14 16,0,0 i / 22 14,0,0 / 34 0,0,0', 'head': '9 -8,0,0 / 14 -8,0,0 / 34 0,0,0', 'weapon': '9 60,0,0 / 14 80,0,0 / 34 0,0,0', 'cape': '16 44,0,0 o / 34 0,0,0'}); return r


@creature
def kronos():
    s = 1.66; r = Rig('kronos'); sk = stone(ramp('1c1614 382c26 5a483a 846c54 b09878 dcc8a4'), 0.5, veins=(SAND, 10, 0.045, 0.55)); robe = cloth(ramp('0c0a10 1c1820 302a38 4c4250 7a6c78'), 0.44, trim=GOLD, key=True, ragged=5); gd = metal(GOLD, 0.44, patina=0.0, engraved='key'); gy = hair(ramp('2c2828 565050 8a827c c0b8ac f0ece0'), 0.52, 8); sand = light(SAND, 0.66); Y = lambda q: q * s
    o = humanoid(r, s, sk, 1.14, 'man', None, None, pelvis=robe); head_man(r, s, sk, gy, gy, 'fff0b0*', long=12); laurel(r, s, gd, 59.4)
    r.box('head', robe, (-5.5 * s, Y(53.4), -1.6 * s), (11 * s, 10.6 * s, 8.4 * s)); r.box('head', robe, (-5.5 * s, Y(61), -5.4 * s), (11 * s, 3 * s, 6 * s)); r.box('chest', robe, (-9.4 * s, Y(44), -6 * s), (18.8 * s, 7.4 * s, 12.6 * s)); r.box('torso', gd, (-7.2 * s, Y(28.6), -5.2 * s), (14.4 * s, 3 * s, 10.4 * s))
    # an hourglass where the heart should be
    r.box('chest', gd, (-3.4 * s, Y(44.8), -8.4 * s), (6.8 * s, 1.4 * s, 4 * s)); r.box('chest', gd, (-3.4 * s, Y(35), -8.4 * s), (6.8 * s, 1.4 * s, 4 * s)); r.box('chest', sand, (-2.4 * s, Y(41.4), -7.9 * s), (4.8 * s, 3.6 * s, 3 * s)); r.box('chest', sand, (-0.9 * s, Y(39.6), -7 * s), (1.8 * s, 2 * s, 1.8 * s)); r.box('chest', sand, (-2.4 * s, Y(36.4), -7.9 * s), (4.8 * s, 3.4 * s, 3 * s))
    for sd in (-1, 1): r.box('chest', gd, (sd * 3 * s - 0.5 * s, Y(35.4), -8 * s), (1 * s, 10 * s, 1 * s))
    skirt(r, s, robe, gd, 28, 23, 16, 11.6, bulk=1.06); bracers(r, s, gd, o, 1.12); pauldrons(r, s, gd, o, 1.06, layers=3); cape(r, s, robe, 19, 46, z=6.4)
    # the great clock behind his back, with its two hands
    cy = Y(50); cz = 11 * s; r.bone('halo', 'chest', (0, cy, cz)); R = 17 * s
    for i in range(12):
        a = r.bone(f'hour{i}', 'halo', (0, cy, cz), (0, 0, i * 30)); r.box(a, gd, (-4.7 * s, cy + R, cz - 0.9 * s), (9.4 * s, 2 * s, 1.8 * s)); r.box(a, gd, (-3.6 * s, cy + R * 0.72, cz - 0.4 * s), (7.2 * s, 0.9 * s, 0.8 * s))
        for q in ((0,) if i % 3 else (-1.4, 0, 1.4)): r.box(a, sand, ((q - 0.45) * s, cy + R * 0.8, cz - 1.1 * s), (0.9 * s, (3 if i % 3 else 4) * s, 1 * s))
        if i % 3 == 0: r.box(a, gd, (-0.9 * s, cy + R + 2 * s, cz - 0.6 * s), (1.8 * s, 5 * s, 1.2 * s))
    for n, l, w in (('hand_h', 9, 2), ('hand_m', 14, 1.3)): r.bone(n, 'chest', (0, cy, cz - 1.4 * s)); r.box(n, sand, (-w / 2 * s, cy - 3 * s, cz - (2 if l > 9 else 1.4) * s), (w * s, (l + 3) * s, 0.8 * s))
    harpe(r, 'r_hand', o['r_hand'], 1.1 * s, 34, blade=metal(SILVER, 0.58, veins=(SAND, 7, 0.05, 0.5)), hilt=gd, shaft=22); moves_humanoid(r, idle=80, walk=34, stride=24, heavy=1.3, capes=3); humanoid_moves(r, two=True, s=s)
    for a in r.anims:
        L = r.anims[a]['len']; b = r.anims[a]['bones']; turns = max(1, round(L / 40)); b['hand_m'] = {'r': [[0, 0, 0, 0, 'l'], [L, 0, 0, 360 * turns, 'l']]}; b['hand_h'] = {'r': [[0, 0, 0, 0, 'l'], [L, 0, 0, 360, 'l']]}
    for a in ('idle', 'walk'): add_wave(r, ['r_arm'], (2, 0, 1), lambda i: 0, (-30, 0, 14), anims=(a,)); add_wave(r, ['r_fore'], (1, 0, 0), lambda i: 0, (-40, 0, 0), anims=(a,)); frozen(r, 'weapon', (-24, 0, 0))
    # stops the world: closes his fist at 26, opens it at 86
    r.anim('stop', 100, {'l_arm': '14 -150,0,-24 o / 22 -156,0,-24 / 26 -98,24,0 i / 80 -98,24,0 / 86 -60,0,-50 o / 100 0,0,0', 'l_fore': '14 -30,0,0 / 26 -20,0,0 i / 80 -20,0,0 / 100 0,0,0', 'chest': '14 -20,-20,0 o / 26 10,24,0 i / 80 10,24,0 / 86 -10,0,0 o / 100 0,0,0', 'head': '14 -16,0,0 / 26 0,-20,0 i / 80 0,-20,0 / 100 0,0,0', 'hand_m': '22 0,0,720 / 26 0,0,730 / 86 0,0,730 / 100 0,0,1080', 'hand_h': '26 0,0,120 / 86 0,0,120 / 100 0,0,360', 'halo.s': '26 1.25,1.25,1 o / 80 1.25,1.25,1 / 100 1,1,1'}); return r


@creature
def typhon():
    s = 2.1; r = Rig('typhon'); fire = ramp('6a0c04 c02408 ff6a14 ffc040 fff6b8'); sk = skin(ramp('0e0a10 1e161c 34262a 54403c 7e6254 b0907c'), 0.46, 0.2, veins=(fire, 13, 0.035, 0.5)); sc = scales(ramp('0a0c14 161a26 282e3c 444c58 6c7880 a8b4b4'), 5, 4, 0.48, veins=(fire, 12, 0.04, 0.45), belly=ramp('3a1c14 6a3420 a05a34 d08c54 f0c088')); hr = flame(fire); hn = horn(ramp('0c0808 241816 48322a 7c5c48 b89474'), 3); iron = metal(DARKSTEEL, 0.42, rivets=True); Y = lambda q: q * s
    o = humanoid(r, s, sk, 1.24, 'none', pelvis=sc); head_man(r, s, sk, None, None, 'ffc040*', size=(8.4, 9.6, 9)); r.box('head', hr, (-5 * s, Y(59), -5 * s), (10 * s, 5 * s, 10.4 * s)); r.box('head', hr, (-5 * s, Y(50), 2 * s), (10 * s, 11 * s, 4 * s)); r.bone('head_beard', 'head', (0, Y(52.4), -4 * s), (-14, 0, 0)); r.box('head_beard', hr, (-4.6 * s, Y(50.6), -5.4 * s), (9.2 * s, 3.6 * s, 5 * s)); r.box('head_beard', hr, (-3.4 * s, Y(43.6), -5.2 * s), (6.8 * s, 8 * s, 3 * s)); plume = []
    for i, x in enumerate((-3.4, 0, 3.4)):
        p = 'head'
        for j in range(3): p = r.bone(f'flame{i}_{j}', p, (x * s, Y(63 + j * 5), (1 + j) * s), (34 if j == 0 else 16, 0, -x * 4 if j == 0 else 0)); w = 4 - j; r.box(p, hr, ((x - w / 2) * s, Y(62.6 + j * 5), (1 + j - w / 2) * s), (w * s, 6 * s, w * s)); plume.append(p)
    for sd in (-1, 1):
        p = 'head'; q = (sd * 4 * s, Y(59.6), -1 * s)
        for j, (l, w, rz) in enumerate(((7, 4, -62), (7, 3.2, 34), (6, 2.4, 30), (5, 1.5, 24))): p = r.bone(f'horn{sd}_{j}', p, q, (0 if j else -10, 0, sd * rz)); r.box(p, hn, (q[0] - w / 2 * s, q[1] - 0.4 * s, q[2] - w / 2 * s), (w * s, (l + 0.4) * s, w * s)); q = (q[0], q[1] + l * s, q[2])
        r.box('head', hn, (sd * 2.2 * s - 0.5 * s, Y(53.6), -6 * s), (1 * s, 2.6 * s, 1 * s))
    pauldrons(r, s, hn, o, 1.1, layers=2); vipers = []; heads = []
    for n, sd in SIDES:   # chains that a god once tied, claws, and the vipers of his shoulders
        x = o[f'{n}_arm'][0]; r.box(f'{n}_fore', iron, (x - 4.2 * s, Y(27.4), -4.2 * s), (8.4 * s, 4.6 * s, 8.4 * s)); snake(r, f'{n}_fore', iron, (x + sd * 2 * s, Y(27.4), 3 * s), 4, 3.4 * s, 2 * s, 2 * s, f'{n}_chain', direction='down', bend=(0, 90, 0))
        for q in (-2, 0, 2): r.box(f'{n}_hand', hn, (x + (q - 0.7) * s, Y(18.4), -3.4 * s), (1.4 * s, 5 * s, 1.4 * s))
        for k, (px, py, pz, rx, rz) in enumerate(((5, 50, 3, 30, -16), (9, 50, 3.6, 20, -44), (12, 47, 4, 34, -72), (7, 44, 5, 66, -56))):
            t, end = snake(r, 'chest', sc, (sd * px * s, Y(py), pz * s), 4, 8.4 * s, 5.4 * s, 4 * s, f'{n}_viper{k}_', (rx, 0, sd * rz), (-26, 0, 0), 'up'); vipers.append(t); h = f'{n}_vh{k}'; dragon_head(r, h, t[-1], end, 0.74 * s, sc, hn, 'ffc040*', f'{n}_vj{k}', (62, 0, 0)); heads.append(h)
    w = wings(r, 'chest', (4 * s, Y(47), 5 * s), s, feathers(ramp('060508 120e14 241c24 40323a 6a5458'), 5, 0.5), feathers(ramp('0e0a10 2a1214 6a1c0c c84414 ffa03c'), 5, 0.52), span=3, length=20, high=26, r0=(0, 30, -34))
    # two serpents instead of legs
    r.box('hips', sc, (-9.6 * s, Y(17), -6.4 * s), (19.2 * s, 10 * s, 12.8 * s)); coils = []
    for n, sd in SIDES:
        t1, e = snake(r, 'hips', sc, (sd * 5.6 * s, Y(24), 0), 2, 9.6 * s, 11 * s, 11.6 * s, f'{n}_low', (-8, 0, sd * 16), (24, 0, 0), 'down'); t, end = snake(r, 'root', sc, (sd * 10 * s, 5.4 * s, -7 * s), 11, 9 * s, 11.6 * s, 4 * s, f'{n}_coil', (0, 0, 0), (0, 0, 0), 'back')
        for i, b in enumerate(t): d = 0 if i == 0 else -(11.6 - 4) / 10 / 2 * s; r.bones[b]['r'] = (0, sd * (24, 34, 38, 38, 32, 10, -20, -36, -34, -16, 10)[i], 0); r.bones[b]['p'] = (r.bones[b]['p'][0], r.bones[b]['p'][1] + d * i, r.bones[b]['p'][2]); [q['lo'].__setitem__(1, q['lo'][1] + d * i) for q in r.boxes if q['bone'] == b]
        dragon_head(r, f'{n}_th', t[-1], (end[0], end[1] - 3.2 * s, end[2]), 0.8 * s, sc, hn, 'ffc040*', f'{n}_tj', (-24, 180, 0)); coils.append(t)
    moves_humanoid(r, idle=90); r.anims.setdefault('walk', dict(len=50, loop=True, hold=False, bones={b: {c: [[f[0] * 50 / 90, *f[1:]] for f in fr] for c, fr in ch.items()} for b, ch in r.anims['idle']['bones'].items()}))
    add_wave(r, ['chest'], (2, 6, 0), lambda i: 0, (8, 0, 0), anims=('walk',)); [add_wave(r, t, (3, 9, 4), lambda k, i=i: i * 0.17 - 0.14 * k) for i, t in enumerate(vipers)]; [add_wave(r, t, (0, 7, 0), lambda k, i=i: i * 0.5 - 0.13 * k) for i, t in enumerate(coils)]; add_wave(r, plume, (8, 0, 6), lambda i: i * 0.21, times=2); add_wave(r, heads, (6, 8, 0), lambda i: i * 0.27)
    for n, sd in SIDES: add_wave(r, w[n][:1], (0, 9, 4), lambda i: 0, anims=('idle', 'walk')); add_wave(r, w[n][1:], (0, 7 * sd, 0), lambda i: -0.12 * i, (0, sd * -10, 0))
    humanoid_moves(r, two=False, legs=False, s=s, sleep='stand'); W = lambda f: {f'{n}_wing1': f(sd) for n, sd in SIDES}
    # both fists: 22
    r.anim('hammer', 46, {'chest': '14 -26,0,0 o / 18 -28,0,0 / 22 50,0,0 i / 32 48,0,0 / 46 0,0,0', 'torso': '14 -10,0,0 / 22 26,0,0 i / 32 24,0,0 / 46 0,0,0', 'head': '14 16,0,0 / 22 -40,0,0 i / 32 -36,0,0 / 46 0,0,0', 'r_arm': '14 -176,-14,0 o / 18 -180,-14,0 / 22 -70,-14,0 i / 32 -66,-14,0 / 46 0,0,0', 'l_arm': '14 -176,14,0 o / 18 -180,14,0 / 22 -70,14,0 i / 32 -66,14,0 / 46 0,0,0', 'hips.p': f'14 0,{2 * s},{2 * s} / 22 0,{-5 * s},{-4 * s} i / 32 0,{-5 * s},{-4 * s} / 46 0,0,0', **W(lambda sd: f'14 0,{sd * -20},{sd * -20} / 22 0,{sd * 20},{sd * 10} i / 46 0,0,0')})
    # beats his wings, the hurricane begins: 12, 24, 36, 48
    r.anim('gale', 64, {**W(lambda sd: ' / '.join(f'{z - 7} 0,{sd * -40},{sd * -20} o / {z} 0,{sd * 44},{sd * 16} i' for z in (12, 24, 36, 48)) + ' / 64 0,0,0'), **{f'{n}_wing2': ' / '.join(f'{z - 7} 0,{sd * -20},0 / {z} 0,{sd * 30},0' for z in (12, 24, 36, 48)) + ' / 64 0,0,0' for n, sd in SIDES}, 'chest': '10 16,0,0 / 48 16,0,0 / 64 0,0,0', 'head': '10 -20,0,0 / 48 -20,0,0 / 64 0,0,0', 'r_arm': '10 20,0,50 / 48 20,0,50 / 64 0,0,0', 'l_arm': '10 20,0,-50 / 48 20,0,-50 / 64 0,0,0'})
    # breathes fire: from 16 to 60
    r.anim('breath', 72, {'chest': '11 -26,0,0 o / 16 24,20,0 / 38 24,-20,0 / 60 24,20,0 / 72 0,0,0', 'head': '11 -24,0,0 o / 16 -6,10,0 / 38 -6,-10,0 / 60 -6,10,0 / 72 0,0,0', 'head_beard': '16 30,0,0 / 60 30,0,0 / 72 0,0,0', 'r_arm': '16 30,0,40 / 60 30,0,40 / 72 0,0,0', 'l_arm': '16 30,0,-40 / 60 30,0,-40 / 72 0,0,0', **W(lambda sd: f'11 0,{sd * -30},{sd * -16} / 16 0,{sd * 10},0 / 60 0,{sd * 10},0 / 72 0,0,0')})
    # the vipers strike together: 14, 18, 22, 26
    r.anim('vipers', 44, {**{b: f'{8 + i % 4 * 4} {-26 if j == 0 else -14},0,0 o / {14 + i % 4 * 4} {44 if j == 0 else -6},0,0 i / {20 + i % 4 * 4} {36 if j == 0 else -6},0,0 / {32 + i % 4 * 3} 0,0,0' for i, t in enumerate(vipers) for j, b in enumerate(t)}, **{f'{n}_vj{k}': f'{8 + k * 4} 46,0,0 / {18 + k * 4} 40,0,0 / {24 + k * 4} 0,0,0' for n, sd in SIDES for k in range(4)}, 'chest': '12 20,0,0 / 28 26,0,0 / 44 0,0,0'}); return r
