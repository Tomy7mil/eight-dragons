"""The lesser creatures that keep the temples."""
from creatures import *
from missiles import bone_mat

PALEHORN = ramp('5c4630 8c6e4c b89a70 dcc498 f4e6c4')


def small_moves(r, hit=9, trick=None, death=True, two=True, legs=True, s=1.0, weapon='cleave'):
    """the moves of the bosses, but quicker: the blow comes at the tick `hit`"""
    humanoid_moves(r, two=two, legs=legs, s=s, sleep='kneel' if legs else 'stand'); at = {'cleave': 18, 'thrust': 12, 'sweep': 15}; keep = {}
    def quick(src, name, hit0, length=None):
        a = r.anims[src]; k = hit / hit0; keep[name] = dict(len=a['len'] * k, loop=False, hold=False, bones={b: {c: [[f[0] * k, *f[1:]] for f in fr] for c, fr in ch.items()} for b, ch in a['bones'].items()})
    quick(weapon, 'attack', at[weapon]); quick(trick or 'throw', 'trick', {'throw': 15, 'cast': 10, 'stomp': 16, 'call': 20, 'cleave': 18}[trick or 'throw']); d = r.anims['death']; keep['death'] = dict(len=24, loop=False, hold=True, bones={b: {c: [[f[0] * 24 / 52, *f[1:]] for f in fr] for c, fr in ch.items()} for b, ch in d['bones'].items()})
    for n in ('idle', 'walk'): keep[n] = r.anims[n]
    r.anims = keep


@creature
def satyr():
    s = 0.52; r = Rig('satyr'); fu = fur(ramp('1c0f0a 38200f 5c3a1e 80562e a87a48 cca26a'), 0.48, 4); sk = skin(ramp('3c1a12 66341f 925636 ba7c50 d8a274 f0c8a0')); o = humanoid(r, s, sk, 1.0, 'beast', fu, horn(ramp('0c0a0c 1c181c 342e32 544a4c 7a6c68')), pelvis=fu)
    head_man(r, s, sk, hair(ramp('1c0f0a 38200f 5c3a1e 80562e')), hair(ramp('1c0f0a 38200f 5c3a1e 80562e')), 'f4c858*', size=(8.6, 9.4, 8.8)); r.box('chest', fu, (-3, 23, -2.9), (6, 3, 1))
    for sd in (-1, 1):
        b = r.bone(f'horn{sd}', 'head', (sd * 1.7, 31, -1.4), (-30, 0, sd * 14)); r.box(b, horn(PALEHORN, 2), (sd * 1.7 - 1, 30.6, -2.4), (2, 4, 2)); c = r.bone(f'horn{sd}b', b, (sd * 1.7, 34, -1.4), (-62, 0, sd * 14)); r.box(c, horn(PALEHORN, 2), (sd * 1.7 - 1, 33.8, -2.4), (2, 3.4, 2)); d = r.bone(f'horn{sd}c', c, (sd * 1.7, 36.6, -1.4), (-62, 0, sd * 14)); r.box(d, horn(PALEHORN, 2), (sd * 1.7 - 0.5, 36.4, -1.9), (1, 3, 1))
        r.tilt('head', sk, (sd * 2.4, 29.5, 0), (0, sd * 20, sd * 18), (0 if sd > 0 else -3.4, -0.8, -0.5), (3.4, 1.7, 1), name=f'ear{sd}')
    r.box('hips', wood(LEATHER), (-3.9, 14.4, -2.7), (7.8, 1.4, 5.4)); r.tilt('chest', cloth(ramp('2a3a14 46601e 6c8c2c 9ab84a')), (0, 22, 0), (0, 0, 38), (-0.7, -6.5, -3.2), (1.4, 13, 6.4))
    for i, h in enumerate((3.6, 3.1, 2.6, 2.1)): r.box('hips', wood(ramp('5c4420 8a6a34 b8944c e0c07c')), (2.2 + i * 0.95, 14.4 - h, -3.6), (0.9, h, 0.9))    # his flute
    snake(r, 'hips', fu, (0, 15, 2.2), 2, 2, 1.8, 1.2, 'tail', (40, 0, 0), (20, 0, 0), 'back'); club(r, 'r_hand', o['r_hand'], s * 1.35); moves_humanoid(r, idle=44, walk=20, beast=True, stride=32, arm=24, tail=['tail1', 'tail2']); small_moves(r, two=False, s=s)
    k = r.anims['trick'] = dict(len=26, loop=False, hold=False, bones={}); r.anim('trick', 26, {'chest': '6 40,0,0 / 9 52,0,0 / 20 48,0,0 / 26 0,0,0', 'head': '6 10,0,0 / 9 24,0,0 / 14 -20,0,0 / 26 0,0,0', 'l_leg': '6 -40,0,0 / 9 40,0,0 o / 26 0,0,0', 'r_leg': '6 -30,0,0 / 9 50,0,0 o / 26 0,0,0', 'l_shin': '6 60,0,0 / 9 10,0,0 / 26 0,0,0', 'r_shin': '6 60,0,0 / 9 10,0,0 / 26 0,0,0', 'r_arm': '9 60,0,20 / 26 0,0,0', 'l_arm': '9 60,0,-20 / 26 0,0,0'}); return r


@creature
def hoplite():
    s = 0.54; r = Rig('hoplite'); b = bone_mat(); dark = stone(ramp('1c1612 3a2c22 5c4834 80684c a48a68'), 0.45, 22, dark=0.1); bz = metal(BRONZE, 0.44, 0.34, rivets=True); S = lambda *v: tuple(q * s for q in v)
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', S(0, 28, 0)); r.bone('torso', 'hips', S(0, 30, 0)); r.bone('chest', 'torso', S(0, 37, 0)); r.bone('neck', 'chest', S(0, 49, 0)); r.bone('head', 'neck', S(0, 52, 0))
    r.box('hips', b, S(-5, 25, -2.6), S(10, 4, 5.2)); r.box('torso', b, S(-1.4, 28, -1), S(2.8, 10, 2.8)); r.box('neck', b, S(-1.3, 48, -1.3), S(2.6, 5, 2.6))
    for i in range(4): r.box('chest', b, S(-6.4 + i * 0.5, 38 + (3 - i) * 2.9, -3.8), S(12.8 - i, 1.5, 7.4))
    r.box('chest', dark, S(-4.6, 38, -2.4), S(9.2, 11, 4.8)); r.box('chest', b, S(-1.2, 38, -4.3), S(2.4, 11, 1.4)); o = {}
    for n, sd in SIDES:
        ax = sd * 9.4; a = r.bone(f'{n}_arm', 'chest', S(sd * 7.6, 47, 0)); r.box(a, b, S(ax - 1.4, 36.6, -1.4), S(2.8, 11.4, 2.8)); f = r.bone(f'{n}_fore', a, S(ax, 37, 0)); r.box(f, b, S(ax - 1.2, 25.6, -1.2), S(2.4, 11.6, 2.4)); h = r.bone(f'{n}_hand', f, S(ax, 25.8, 0)); r.box(h, b, S(ax - 1.8, 22, -1.8), S(3.6, 4, 3.6)); r.box(f, bz, S(ax - 2, 27, -2), S(4, 7, 4)); o[f'{n}_hand'] = S(ax, 23.6, 0); o[f'{n}_arm'] = S(ax, 0)
        lx = sd * 3.3; a = r.bone(f'{n}_leg', 'hips', S(lx, 27, 0)); r.box(a, b, S(lx - 1.6, 13.6, -1.6), S(3.2, 13.6, 3.2)); f = r.bone(f'{n}_shin', a, S(lx, 14, 0)); r.box(f, b, S(lx - 1.4, 2, -1.4), S(2.8, 12, 2.8)); r.box(f, bz, S(lx - 2.2, 3, -2.4), S(4.4, 10.6, 4.4)); h = r.bone(f'{n}_foot', f, S(lx, 2.6, 0)); r.box(h, b, S(lx - 2, 0, -5), S(4, 2.4, 7.6))
    k = r.box('head', b, S(-3.9, 52.2, -4.4), S(7.8, 8, 8)); r.box('head', b, S(-3, 50.4, -4.4), S(6, 2.4, 5)); W = k['size'][0]
    corinthian(r, s, bz, RED, eyes='ffc23c*'); cuirass(r, s, bz, o, 0.86); r.boxes[-1]['g'] = [q + 0.1 for q in r.boxes[-1]['g']]
    skirt(r, s, cloth(RED, 0.4, ragged=2), bz, 28, 9, 12, 7.4, straps=wood(LEATHER)); cape(r, s, cloth(RED, 0.4, ragged=3), 12, 30, 48, 4.6); pauldrons(r, s, bz, {n: (o[n][0] / s * s, 0) for n in ('r_arm', 'l_arm')}, 0.7, layers=1)
    aspis(r, 'l_fore', (o['l_arm'][0] + 1.6, 30 * s, -2.6), s * 0.95, 10.6, bz, emblem=LAMBDA); spear(r, 'r_hand', o['r_hand'], s * 0.92, L=54); moves_humanoid(r, idle=50, walk=22, stride=28, arm=14, capes=3); w = r.anims['walk']['bones']; w['l_arm']['r'] = [[0, -34, 24, 0, 's'], [22, -34, 24, 0, 's']]; w['l_fore']['r'] = [[0, -30, 0, 0, 's'], [22, -30, 0, 0, 's']]
    w['r_arm']['r'] = [[0, -6, 0, 8, 's'], [22, -6, 0, 8, 's']]; r.anims['idle']['bones']['l_arm']['r'] = [[0, -28, 20, 0, 's'], [50, -28, 20, 0, 's']]; r.anims['idle']['bones']['l_fore']['r'] = [[0, -34, 0, 0, 's'], [50, -34, 0, 0, 's']]; small_moves(r, weapon='thrust', two=False, s=s)
    # the spear upright, the shield before the body
    for a in ('idle', 'walk'):
        L = r.anims[a]['len']; b = r.anims[a]['bones']
        for k, v in (('weapon', (-84, 0, 0)), ('shield', (56, 0, 0))): b.setdefault(k, {})['r'] = [[0, *v, 's'], [L, *v, 's']]
    return r


@creature
def harpy():
    s = 0.44; r = Rig('harpy'); sk = skin(ramp('4a2a24 7c4c3c ac7858 d0a07c ecc8a4 fce4c8')); f1 = feathers(ramp('2a1a14 4c3222 76523a a27a58 ccaa84'), 4, cut=False); w1 = feathers(ramp('2a1a14 4c3222 76523a a27a58 ccaa84 f0dcc0'), 5); w2 = feathers(ramp('140c10 2a1c24 463040 6c4c5c 94707c'), 6); o = humanoid(r, s, sk, 0.92, 'none', female=True, arms=False, pelvis=f1, belly=f1); Y = lambda q: q * s
    head_man(r, s, sk, None, None, 'ffe25a*', size=(8, 9, 8.4)); r.box('head', horn(ramp('6e4216 a86a20 d89a34 f4c858')), (-0.8 * s, Y(54.6), -7.6 * s), (1.6 * s, 2 * s, 3.6 * s)); r.box('chest', f1, (-6.6 * s, Y(44), -4.6 * s), (13.2 * s, 6 * s, 9 * s))
    r.box('head', f1, (-4.8 * s, Y(57), -5 * s), (9.6 * s, 5.4 * s, 10 * s))
    for i, x in enumerate((-3, -1, 1, 3)): r.tilt('head', w1, (x * s, Y(61.6), 0), (-38 - 6 * (i % 2), 0, -x * 6), (-1.4 * s, 0, 0), (2.8 * s, 8 * s, 0), name=f'crest{i}')
    for i, x in enumerate((-3, 0, 3)): r.tilt('head', w2, (x * s, Y(58), 4.4 * s), (22, 0, x * 3), (-1.9 * s, -10 * s, 0), (3.8 * s, 10 * s, 1), name=f'mane{i}')
    wings(r, 'chest', (6.4 * s, Y(48), 1 * s), s, w1, w2, 3, 'wing', 15, 24, (0, 12, 8), f1)
    for n, sd in SIDES:
        lx = sd * 3.4 * s; a = r.bone(f'{n}_leg', 'hips', (lx, Y(26), 0), (-18, 0, 0)); r.box(a, f1, (lx - 3 * s, Y(15), -3.2 * s), (6 * s, 12 * s, 6.4 * s)); f = r.bone(f'{n}_shin', a, (lx, Y(16), 0), (34, 0, 0)); m = horn(ramp('4a3010 80581c b8882c e0b850')); r.box(f, m, (lx - 1.2 * s, Y(4), -1.2 * s), (2.4 * s, 13 * s, 2.4 * s)); h = r.bone(f'{n}_foot', f, (lx, Y(4), 0), (-16, 0, 0))
        for x, z in ((-2.4, -6), (0, -7), (2.4, -6)): r.box(h, m, (lx + (x - 0.8) * s, Y(1.6), z * s), (1.6 * s, 2 * s, -z * s)); r.box(h, horn(), (lx + (x - 0.6) * s, Y(0), (z - 1.4) * s), (1.2 * s, 2.6 * s, 1.8 * s))
        r.box(h, horn(), (lx - 0.6 * s, Y(0.6), 1 * s), (1.2 * s, 1.8 * s, 3.6 * s))
    for i, x in enumerate((-2.6, 0, 2.6)): r.tilt('hips', w2, (x * s, Y(28), 3.4 * s), (52, 0, x * 5), (-2 * s, -15 * s, 0), (4 * s, 15 * s, 1), name=f'tail{i + 1}')
    fl = {'r_wing1': ((0, 6, 46), 0, (0, 0, 8)), 'l_wing1': ((0, -6, -46), 0, (0, 0, -8)), 'r_wing2': ((0, 0, 30), -0.13), 'l_wing2': ((0, 0, -30), -0.13), 'r_wing3': ((0, 0, 26), -0.24), 'l_wing3': ((0, 0, -26), -0.24), 'hips.p': ((0, 1.6, 0), 0.22), 'r_leg': ((6, 0, 0), 0.1, (30, 0, 0)), 'l_leg': ((6, 0, 0), 0.3, (30, 0, 0)), 'r_shin': ((4, 0, 0), 0, (20, 0, 0)), 'l_shin': ((4, 0, 0), 0.2, (20, 0, 0)), 'tail2': ((8, 0, 0), 0.2)}
    r.wave('idle', 14, {**fl, 'chest': ((3, 0, 0), 0.2)}); r.wave('walk', 14, {**fl, 'hips': ((3, 0, 0), 0.2, (38, 0, 0)), 'head': ((0, 0, 0), 0, (-34, 0, 0))})
    r.anim('attack', 16, {'hips': '4 -20,0,0 / 7 -46,0,0 i / 11 -40,0,0 / 16 0,0,0', 'r_leg': '4 10,0,0 / 7 -70,0,-6 i / 11 -60,0,-6 / 16 0,0,0', 'l_leg': '4 10,0,0 / 7 -70,0,6 i / 11 -60,0,6 / 16 0,0,0', 'r_shin': '4 60,0,0 / 7 -10,0,0 i / 16 0,0,0', 'l_shin': '4 60,0,0 / 7 -10,0,0 i / 16 0,0,0', 'head': '4 20,0,0 / 7 40,0,0 i / 16 0,0,0', 'r_wing1': '4 0,10,60 / 9 0,20,20 / 16 0,0,0', 'l_wing1': '4 0,-10,-60 / 9 0,-20,-20 / 16 0,0,0'})
    r.anim('trick', 18, {'chest': '5 -26,0,0 / 7 24,0,0 i / 12 20,0,0 / 18 0,0,0', 'r_wing1': '5 0,-50,40 / 7 0,64,-10 i / 12 0,60,0 / 18 0,0,0', 'l_wing1': '5 0,50,-40 / 7 0,-64,10 i / 12 0,-60,0 / 18 0,0,0', 'head': '5 -10,0,0 / 7 -20,0,0 / 18 0,0,0'})
    r.anim('death', 24, {'hips': '8 60,0,40 / 24 80,0,160', 'hips.p': '24 0,-8,0 i', 'r_wing1': '8 0,40,70 / 24 0,60,60', 'l_wing1': '8 0,-40,-70 / 24 0,-60,-60', 'head': '10 40,0,0'}, hold=True); return r


@creature
def shade():
    s = 0.54; r = Rig('shade'); c = cloth(ramp('04060c 0a1018 141e2a 223040 34485a 4e6a7a'), 0.42, ragged=4); b = bone_mat(); gl = light(ramp('0a5a5a 1a9c94 3fe0d0 b8fff4'), 0.6); Y = lambda q: q * s
    o = humanoid(r, s, c, 0.9, 'none'); a = r.box('head', plain('04060c'), (-3.4 * s, Y(52), -3.6 * s), (6.8 * s, 7.6 * s, 7 * s)); W = a['size'][0]; r.decal(a, 'n', 0, 1, [('ee' + '.' * (W - 4) + 'ee') if W > 4 else 'e..e'[:W]], {'e': '3fe0d0*'})
    r.box('head', c, (-4.6 * s, Y(58), -5.4 * s), (9.2 * s, 3.4 * s, 10.4 * s)); r.box('head', c, (-4.6 * s, Y(50), 1.2 * s), (9.2 * s, 9 * s, 4 * s)); r.tilt('head', c, (0, Y(61), 3 * s), (52, 0, 0), (-3 * s, 0, -2.4 * s), (6 * s, 6 * s, 4 * s))
    for sd in (-1, 1): r.box('head', c, (sd * 4.4 * s - 1.1 * s, Y(50), -5 * s), (2.2 * s, 9.4 * s, 8 * s))
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.box(f'{n}_fore', c, (x - 3.6 * s, Y(23), -3.8 * s), (7.2 * s, 11 * s, 7.6 * s)); h = f'{n}_hand'
        for q in (-1.4, 0, 1.4): r.box(h, b, (x + (q - 0.5) * s, Y(17.4), -1.4 * s), (1 * s, 5.4 * s, 1.2 * s))
    p = 'hips'
    for i, (w, d, y0, l) in enumerate(((14, 9.6, 29, 9), (15.4, 10.6, 21, 9), (13, 9, 13, 11))): n = r.bone(f'veil{i + 1}', p, (0, Y(y0), 0), (4, 0, 0)); l += 1.6 * (i < 2); r.box(n, c if i == 2 else c.whole, (-w / 2 * s, Y(y0 - l), -d / 2 * s), (w * s, l * s, d * s)); p = n
    r.box('chest', gl, (-1.6 * s, Y(41), -5.4 * s), (3.2 * s, 3.2 * s, 1 * s)); r.tilt('chest', metal(IRON), (0, Y(46), -5 * s), (0, 0, 0), (-6 * s, -0.7 * s, -0.4 * s), (12 * s, 1.2 * s, 0.8 * s))
    r.wave('idle', 60, {'hips.p': ((0, 1.6, 0), 0, (0, 2.4, 0)), 'chest': ((2, 0, 1.5), 0.2, (10, 0, 0)), 'head': ((2, 3, 0), 0.4, (-6, 0, 0)), 'r_arm': ((5, 0, 3), 0.1, (-30, 0, 8)), 'l_arm': ((5, 0, 3), 0.6, (-30, 0, -8)), 'r_fore': ((5, 0, 0), 0.3, (-26, 0, 0)), 'l_fore': ((5, 0, 0), 0.8, (-26, 0, 0)), 'veil1': ((5, 0, 4), 0.1), 'veil2': ((8, 0, 6), -0.05), 'veil3': ((11, 0, 8), -0.2)})
    r.wave('walk', 30, {'hips.p': ((0, 1, 0), 0, (0, 2.4, 0)), 'chest': ((2, 3, 0), 0.2, (26, 0, 0)), 'head': ((0, 0, 0), 0, (-22, 0, 0)), 'r_arm': ((5, 0, 0), 0, (-64, 0, 8)), 'l_arm': ((5, 0, 0), 0.5, (-64, 0, -8)), 'veil1': ((4, 0, 3), 0, (14, 0, 0)), 'veil2': ((6, 0, 4), -0.12, (14, 0, 0)), 'veil3': ((8, 0, 6), -0.25, (16, 0, 0))}); small_moves(r, 8, 'cast', legs=False, s=s)
    r.anim('death', 24, {'chest': '8 -30,0,0 / 24 50,0,0', 'head': '8 -40,0,0 / 24 30,0,0', 'hips.p': '24 0,-13,0 i', 'veil1.s': '10 1,1,1 / 24 1.4,0.3,1.4', 'r_arm': '8 -120,0,40 / 24 -20,0,60', 'l_arm': '8 -120,0,-40 / 24 -20,0,-60'}, hold=True); return r


@creature
def empusa():
    s = 0.52; r = Rig('empusa'); sk = skin(PALE, 0.6); bz = metal(BRONZE, 0.52, 0.12); fu = fur(ramp('1c1210 38261e 5a4030 7c5c46 a08066'), 0.5, 4); cl = cloth(ramp('1a0408 3c0a14 6c1420 9c2230 cc4040'), 0.5, trim=GOLD, ragged=2); fire = flame(); Y = lambda q: q * s
    o = humanoid(r, s, sk, 0.94, 'man', sk, female=True); head_man(r, s, sk, None, None, 'ff8a1e*', size=(7.8, 9, 8.2)); r.box('head', light(LAVA, 0.6, scale=2), (-4.3 * s, Y(58.4), -4.6 * s), (8.6 * s, 3.4 * s, 9.2 * s)); r.box('head', light(LAVA, 0.5, scale=2), (-4.3 * s, Y(52), 1.6 * s), (8.6 * s, 7 * s, 3.4 * s))
    for i, (x, z, a, l) in enumerate(((-3, 3, 16, 14), (0, 4, 24, 17), (3, 3, 16, 14), (-1.6, 0, -6, 9), (1.6, 0, -6, 9), (0, -2, -20, 7))): r.tilt('head', fire, (x * s, Y(60), z * s), (a, 0, -x * 5), (-3.6 * s, 0, 0), (7.2 * s, l * s, 0), name=f'fire{i}'); r.tilt(f'fire{i}', fire, (x * s, Y(60), z * s), (0, 90, 0), (-3 * s, 0, 0), (6 * s, l * 0.9 * s, 0), name=f'fire{i}x')
    # one leg of bronze and the other of a donkey, as they say
    lx = o['r_leg']; r.box('r_leg', bz, (lx - 3.6 * s, Y(13.4), -3.8 * s), (7.2 * s, 12 * s, 7.6 * s), 0.1); r.box('r_shin', bz, (lx - 3.1 * s, Y(2), -3.3 * s), (6.2 * s, 12 * s, 6.6 * s), 0.1); lx = o['l_leg']; r.box('l_leg', fu, (lx - 3.6 * s, Y(13.4), -3.8 * s), (7.2 * s, 13 * s, 7.6 * s), 0.12); r.box('l_shin', fu, (lx - 2.9 * s, Y(2.4), -3 * s), (5.8 * s, 11.6 * s, 6 * s), 0.12); r.box('l_foot', horn(ramp('0c0a0c 1c181c 342e32 544a4c')), (lx - 3 * s, Y(-0.1), -4.6 * s), (6 * s, 3.6 * s, 7.4 * s), 0.1)
    cuirass(r, s, cl, o, 0.95, female=True, trim=metal(GOLD)); skirt(r, s, cl, metal(GOLD), 28, 14, 12.4, 8.6); bracers(r, s, metal(GOLD), o, 0.9, legs=False)
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]
        for q in (-1.5, 0, 1.5): r.box(f'{n}_hand', horn(ramp('1c0408 4c0c10 8c1c18 d8502c')), (x + (q - 0.45) * s, Y(18), -2.4 * s), (0.9 * s, 4.6 * s, 0.9 * s))
    moves_humanoid(r, idle=46, walk=22, stride=28, arm=20)
    for i in range(6): r.anims['idle']['bones'][f'fire{i}'] = {'r': [[q * 46 / 8, 7 * math.sin(math.tau * (q / 4 + i * 0.17)), 0, 6 * math.sin(math.tau * (q / 8 + i * 0.3)), 'c'] for q in range(9)]}; r.anims['walk']['bones'][f'fire{i}'] = {'r': [[q * 22 / 8, 16 + 7 * math.sin(math.tau * (q / 4 + i * 0.17)), 0, 0, 'c'] for q in range(9)]}
    small_moves(r, trick='call', s=s, weapon='sweep'); return r


@creature
def automaton():
    s = 0.72; r = Rig('automaton'); bz = metal(BRONZE, 0.46, 0.36, rivets=True); dk = metal(BRONZE, 0.32, 0.5); gd = metal(GOLD, 0.52); hot = light(LAVA, 0.62, scale=2); Y = lambda q: q * s; o = humanoid(r, s, bz, 1.5, 'man', bz, dk, belly=dk, hands=dk, pelvis=dk); B = 1.5 * s
    a = r.box('head', bz, (-5.4 * s, Y(51), -6 * s), (10.8 * s, 9.6 * s, 11 * s)); W = a['size'][0]; r.decal(a, 'n', 1, 3, ['k' * (W - 2), 'ee' + 'k' * (W - 6) + 'ee', 'k' * (W - 2)], {'k': '180c08', 'e': 'ffcc4a*'}); r.box('head', gd, (-5.8 * s, Y(58.6), -6.4 * s), (11.6 * s, 1.6 * s, 11.8 * s)); r.box('head', gd, (-1 * s, Y(60), -5.6 * s), (2 * s, 4 * s, 11.6 * s)); r.box('head', dk, (-3.4 * s, Y(50.4), -7 * s), (6.8 * s, 3 * s, 2 * s))
    f = r.box('chest', dk, (-5.4 * s, Y(38.4), -8.6 * s), (10.8 * s, 9.4 * s, 2 * s)); r.box('chest', hot, (-4.2 * s, Y(39.6), -8.8 * s), (8.4 * s, 7 * s, 1 * s))
    for i in range(4): r.box('chest', dk, ((-4.2 + i * 2.6) * s, Y(39), -9.4 * s), (1 * s, 8.4 * s, 1 * s))
    for sd in (-1, 1):    # chimneys and springs
        r.tilt('chest', dk, (sd * 6 * s, Y(48), 6 * s), (-14, 0, sd * -10), (-2 * s, 0, -2 * s), (4 * s, 12 * s, 4 * s), name=f'pipe{sd}'); r.box(f'pipe{sd}', gd, (sd * 6 * s - 2.6 * s, Y(58), 3.4 * s), (5.2 * s, 2 * s, 5.2 * s))
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; g = r.bone(f'{n}_gear', f'{n}_arm', (x + sd * 5.6 * s, Y(46.5), 0)); r.c(g, gd, (x + sd * 5.6 * s, Y(46.5), 0), (2 * s, 9 * s, 9 * s)); r.tilt(g, gd, (x + sd * 5.6 * s, Y(46.5), 0), (45, 0, 0), (-1.2 * s, -4.6 * s, -4.6 * s), (2.2 * s, 9.2 * s, 9.2 * s)); r.box(f'{n}_fore', gd, (x - 4.8 * s, Y(33), -5 * s), (9.6 * s, 1.8 * s, 10 * s)); r.box(f'{n}_hand', bz, (x - 4.6 * s, Y(19.5), -5 * s), (9.2 * s, 8 * s, 10 * s)); r.decal(r.boxes[-1], 'n', 1, 2, ['k.k.k', 'k.k.k', 'k.k.k'], {'k': '28140e'})
    pauldrons(r, s, gd, o, 1.35, layers=1); skirt(r, s, dk, gd, 27.4, 6, 15, 11); moves_humanoid(r, idle=60, walk=30, stride=22, arm=14, heavy=1.6)
    for n in 'rl': r.anims['idle']['bones'][f'{n}_gear'] = {'r': [[0, 0, 0, 0, 'l'], [60, 360, 0, 0, 'l']]}; r.anims['walk']['bones'][f'{n}_gear'] = {'r': [[0, 0, 0, 0, 'l'], [30, 360, 0, 0, 'l']]}
    small_moves(r, 14, 'stomp', s=s); return r


def spider(r, s, shell, soft, leg, mark=None, legs_len=1.0, fangs=True, head=True):
    """thorax, abdomen and eight legs of three joints. The body floats at y = 9 s."""
    y = 9 * s; r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, y, 0)); r.box('body', shell, (-5 * s, y - 3.4 * s, -6 * s), (10 * s, 7 * s, 12 * s)); r.box('body', shell, (-4 * s, y - 2 * s, -7.4 * s), (8 * s, 6.4 * s, 13 * s))
    r.bone('abdomen', 'body', (0, y + 1 * s, 5.4 * s), (-12, 0, 0)); r.box('abdomen', soft, (-7 * s, y - 4 * s, 7 * s), (14 * s, 12 * s, 16 * s)); r.box('abdomen', soft, (-5.6 * s, y - 2.6 * s, 5.4 * s), (11.2 * s, 9.6 * s, 20 * s)); r.box('abdomen', soft, (-5 * s, y - 5 * s, 9 * s), (10 * s, 14.4 * s, 11.6 * s))
    if mark: r.box('abdomen', mark, (-2.4 * s, y + 8.6 * s, 9.6 * s), (4.8 * s, 1.4 * s, 10 * s))
    for i, x in enumerate((-1.6, 1.6)): r.tilt('abdomen', shell, (x * s, y - 1 * s, 25 * s), (20, x * 8, 0), (-0.8 * s, -0.8 * s, 0), (1.6 * s, 1.6 * s, 3.6 * s), name=f'spin{i}')
    for i in range(4):
        an = (52, 18, -16, -48)[i]; z = (-4 + i * 2.6) * s
        for n, sd in SIDES:
            q = legs_len * s; a = r.bone(f'{n}{i}_a', 'body', (sd * 4.4 * s, y + 0.6 * s, z), (0, sd * an, sd * -34)); r.box(a, leg, (sd * 4.4 * s if sd > 0 else sd * 4.4 * s - 13 * q, y - 0.7 * s, z - 1.3 * s), (13 * q, 2.6 * s, 2.6 * s)); b = r.bone(f'{n}{i}_b', a, (sd * (4.4 * s + 12.4 * q), y + 0.6 * s, z), (0, 0, sd * 74)); r.box(b, leg, (sd * (4.4 * s + 12.4 * q) if sd > 0 else sd * (4.4 * s + 12.4 * q) - 15 * q, y - 0.4 * s, z - 1 * s), (15 * q, 2 * s, 2 * s)); c = r.bone(f'{n}{i}_c', b, (sd * (4.4 * s + 27 * q), y + 0.6 * s, z), (0, 0, sd * 28)); r.box(c, leg, (sd * (4.4 * s + 27 * q) if sd > 0 else sd * (4.4 * s + 27 * q) - 9 * q, y - 0.1 * s, z - 0.7 * s), (9 * q, 1.4 * s, 1.4 * s))
    if head:
        h = r.bone('head', 'body', (0, y, -6.4 * s)); b = r.box('head', shell, (-3.6 * s, y - 2.6 * s, -11 * s), (7.2 * s, 5.6 * s, 5.4 * s)); W = b['size'][0]; e = mark_eyes(W); r.decal(b, 'n', 0, 0, e, {'e': 'd8a0f0*', 'E': 'ff4a6a*'})
        for n, sd in SIDES: f = r.bone(f'{n}_fang', 'head', (sd * 1.6 * s, y - 2 * s, -10.6 * s), (0, 0, sd * 8)); r.box(f, horn(ramp('1c0f1c 402040 74386c b06ca0')), (sd * 1.6 * s - 0.8 * s, y - 5.6 * s, -11.6 * s), (1.6 * s, 4 * s, 1.8 * s))


def mark_eyes(W): return ['e' + '.' * (W - 2) + 'e', '.' + 'E' + '.' * (W - 4) + 'E' + '.'] if W >= 4 else ['e' * W]


def spider_walk(r, name='walk', length=14, stride=20, lift=16, extra=None):
    p = {}
    for i in range(4):
        for n, sd in SIDES: ph = ((i % 2) * 0.5 + (0.5 if sd > 0 else 0) + i * 0.06) % 1; p[f'{n}{i}_a'] = ((0, sd * stride, sd * lift * 0.0), ph); p[f'{n}{i}_b'] = ((0, 0, -sd * lift), ph + 0.25); p[f'{n}{i}_c'] = ((0, 0, sd * lift * 0.4), ph + 0.25)
    p.update({'body.p': ((0, 0.6, 0), 0.1, (0, 0, 0), 2), 'abdomen': ((3, 3, 0), 0), **(extra or {})}); r.wave(name, length, p)


@creature
def spiderling():
    s = 0.62; r = Rig('spiderling'); sh = chitin(ramp('08060c 16121e 2a2236 443852 685874 9c8cac')); spider(r, s, sh, fur(ramp('100c16 221a2e 3a2c4a 5a4870 806c98'), 0.48, 2.6), sh, light(ramp('4a1a7c 8238b2 b88cf0 e8d4ff'), 0.6)); spider_walk(r); r.wave('idle', 50, {'body.p': ((0, 0.4, 0), 0), 'abdomen': ((3, 0, 0), 0.2), 'head': ((3, 5, 0), 0.3), 'r_fang': ((0, 0, 10), 0, (0, 0, 0), 3), 'l_fang': ((0, 0, -10), 0, (0, 0, 0), 3)})
    r.anim('attack', 14, {'body': '3 -24,0,0 / 5 18,0,0 i / 9 14,0,0 / 14 0,0,0', 'r0_a': '3 0,0,60 / 5 0,30,-10 i / 14 0,0,0', 'l0_a': '3 0,0,-60 / 5 0,-30,10 i / 14 0,0,0', 'r0_b': '3 0,0,40 / 5 0,0,20 i / 14 0,0,0', 'l0_b': '3 0,0,-40 / 5 0,0,-20 i / 14 0,0,0', 'r_fang': '3 0,0,-40 / 5 0,0,10 / 14 0,0,0', 'l_fang': '3 0,0,40 / 5 0,0,-10 / 14 0,0,0'})
    r.anim('trick', 24, {'body.p': '4 0,-3,2 / 6 0,3,0 o / 24 0,0,0', 'body': '4 14,0,0 / 6 -26,0,0 / 16 10,0,0 / 24 0,0,0', **{f'{n}{i}_a': f'4 0,0,{sd * -20} / 6 0,0,{sd * 40} / 16 0,0,{sd * -20} / 24 0,0,0' for i in range(4) for n, sd in SIDES}})
    r.anim('death', 24, {'body': '10 0,0,180', 'body.p': '6 0,5,0 / 12 0,-2,0', **{f'{n}{i}_b': f'12 0,0,{sd * 40} / 24 0,0,{sd * 60}' for i in range(4) for n, sd in SIDES}, **{f'{n}{i}_a': f'12 0,0,{sd * -40}' for i in range(4) for n, sd in SIDES}}, hold=True); return r
