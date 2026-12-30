"""The forge, the void and the abyss."""
from mobs_lib import *


@creature
def slag_golem():
    s = 0.64; r = Rig('slag_golem'); hotv = (LAVA, 7, 0.07, 0.62); m = stone(ramp('0a0809 1a1618 302a2a 4a423e 6c605a 968a80'), 0.46, 11, veins=hotv, dark=0.16); crust = stone(ramp('120e0e 262020 403636 5e524c 86786e b4a698'), 0.52, 17, dark=0.2); hot = light(LAVA, 0.6, scale=2.4); ir = metal(ramp('0e0c10 221e24 3c3640 5a525c 827a84 b0a8b0'), 0.42, rivets=True); Y = lambda q: q * s
    o = humanoid(r, s, m, 1.62, 'man', m, crust, hands=crust, pelvis=m); B = 1.62 * s
    # no neck: a head like the mouth of a furnace, sunk between the shoulders
    r.bones['head'].update(p=(0, Y(49), -4 * s)); r.box('head', crust, (-5.6 * s, Y(47.4), -10.4 * s), (11.2 * s, 9.6 * s, 9.4 * s)); r.box('head', hot, (-4.2 * s, Y(48.4), -10.8 * s), (8.4 * s, 3.4 * s, 2 * s)); a = r.boxes[-2]; W = a['size'][0]; r.decal(a, 'n', 0, 1, ['k' + 'ee' + '.' * (W - 6) + 'ee' + 'k'], {'e': 'ffcc4a*', 'k': '0a0809'}); r.box('head', crust, (-6.2 * s, Y(54.6), -11.4 * s), (12.4 * s, 3 * s, 7 * s))
    r.bone('jaw', 'head', (0, Y(48.6), -5 * s)); r.box('jaw', crust, (-5 * s, Y(45.4), -11.2 * s), (10 * s, 3.2 * s, 7.4 * s))
    for x in (-3.4, 0, 3.4): r.box('jaw', crust, ((x - 0.8) * s, Y(48), -11 * s), (1.6 * s, 2.2 * s, 1.6 * s))
    # lumps, half melted moulds and the hole in its breast where the metal still boils
    r.box('chest', hot, (-3.6 * B, Y(39.6), -5.6 * B), (7.2 * B, 6 * s, 1.4 * B)); r.box('chest', ir, (-4.8 * B, Y(44.6), -5.8 * B), (9.6 * B, 2 * s, 1.8 * B)); r.box('chest', ir, (-4.8 * B, Y(38), -5.8 * B), (9.6 * B, 2 * s, 1.8 * B))
    for x in (-2, 0.4): r.box('chest', ir, (x * B, Y(39), -6 * B), (1.4 * B, 7 * s, 1.2 * B))
    for i, (x, y, z, w, h, a, b) in enumerate(((-7, 48, 1, 8, 9, 10, 24), (6, 48, 2, 7, 6, -8, -20), (0, 46, 6, 10, 9, -24, 4), (-3, 38, 6.6, 9, 9, 12, -10), (5, 40, 6, 6, 7, 0, 20))): r.tilt('chest', crust, (x * B * 0.8, Y(y), z * B * 0.8), (a, 0, b), (-w / 2 * s, -2 * s, -w / 2 * s), (w * s, h * s, w * s), name=f'lump{i}')
    for i, (x, z, l) in enumerate(((-5, 5, 13), (4.4, 5.6, 9))): r.tilt('chest', ir, (x * B * 0.8, Y(48), z * B * 0.8), (-16, 0, x * -2), (-2 * s, 0, -2 * s), (4 * s, l * s, 4 * s), name=f'pipe{i}'); r.tilt(f'pipe{i}', hot, (x * B * 0.8, Y(48), z * B * 0.8), (0, 0, 0), (-1.4 * s, (l - 0.4) * s, -1.4 * s), (2.8 * s, 1 * s, 2.8 * s)); r.tilt(f'pipe{i}', ir, (x * B * 0.8, Y(48), z * B * 0.8), (0, 0, 0), (-2.6 * s, (l - 2.6) * s, -2.6 * s), (5.2 * s, 1.6 * s, 5.2 * s))
    # the right fist is a block that never came out of its mould
    x = o['r_arm'][0]; r.box('r_fore', crust, (x - 4.8 * B, Y(24), -4.6 * B), (9.4 * B, 11 * s, 9.2 * B)); r.box('r_hand', ir, (x - 5.4 * B, Y(16.4), -5.4 * B), (10.6 * B, 9.6 * s, 10.6 * B)); r.box('r_hand', hot, (x - 4 * B, Y(15.8), -4 * B), (7.8 * B, 1.4 * s, 7.8 * B)); r.decal(r.boxes[-2], 'n', 2, 2, ['kkkkkk', 'k.kk.k', 'kkkkkk'], {'k': 'ff8a1e*'})
    x = o['l_arm'][0]; r.box('l_fore', crust, (x - 3.8 * B, Y(26), -3.8 * B), (7.4 * B, 9 * s, 7.6 * B)); r.box('l_hand', crust, (x - 3.6 * B, Y(18.6), -3.6 * B), (7.2 * B, 7.4 * s, 7.4 * B))
    for n in 'rl': lx = o[f'{n}_leg']; r.box(f'{n}_shin', crust, (lx - 3.8 * B, Y(0.4), -4.2 * B), (7.6 * B, 10 * s, 8 * B))
    moves_humanoid(r, idle=70, walk=36, stride=20, arm=12, heavy=1.8); humanoid_moves(r, s=s)
    warp(r, 'throw', 15, 'hurl', 21, 44); warp(r, 'backhand', 15, 'attack', 14, 32); warp(r, 'cleave', 18, 'slam', 23, 50); lie_down(r, 32); only(r, 'idle', 'walk', 'attack', 'slam', 'hurl', 'death')
    over(r, 'attack', {'r_fore': '10 -30,0,0 / 14 -4,0,0 i / 20 -8,0,0 / 32 0,0,0', 'jaw': '8 10,0,0 / 14 24,0,0 / 32 0,0,0'}); over(r, 'slam', {'jaw': '12 26,0,0 / 23 0,0,0 / 50 0,0,0', 'l_arm': '12 -160,0,-14 o / 18 -166,0,-14 / 23 -56,14,0 i / 36 -52,14,0 / 50 0,0,0', 'l_fore': '12 -30,0,0 / 23 -10,0,0 i / 50 0,0,0'}); return r


@creature
def forge_imp():
    s = 0.255; r = Rig('forge_imp'); sk = skin(ramp('3a0a0c 6e1814 a83020 d8502c f4844a ffc08a'), 0.52, 0.2); lt = wood(LEATHER); gd = metal(BRONZE, 0.56); ir = metal(IRON, 0.5); h = horn(ramp('1c1410 3a2a20 624a36 927454 c0a47c'), 1.6); o = humanoid(r, s, sk, 1.3, 'man', sk, horn(ramp('0c0a0c 1c181c 342e32 544a4c')), hands=lt); y = 49 * s; r.bones['head'].update(p=(0, y, 0)); r.bones['neck'].update(p=(0, y, 0))
    # a head that is almost as big as the rest, with goggles, ears like leaves and a grin
    a = r.box('head', sk, (-4, y, -4), (8, 6, 7)); r.box('head', sk, (-3, y + 5.6, -3), (6, 1.4, 5)); r.decal(a, 'n', 0, 0, ['........', '........', 'eo....oe', '........', 'k......k', '.kfkfkk.'], {'e': 'ffd040*', 'o': 'fffbe0*', 'k': '2a0608', 'f': 'fff4d0'}); r.box('head', sk, (-0.8, y + 1.8, -5.4), (1.6, 1.6, 1.8))
    r.box('head', lt, (-4.3, y + 4.4, -4.2), (8.6, 1.2, 7.6))
    for sd in (-1, 1):
        r.box('head', gd, (sd * 2 - 1.5, y + 3.8, -5.2), (3, 2.6, 1.4)); r.box('head', light(ramp('1a5a6c 3aa8b8 8ce8f0 e8ffff'), 0.6), (sd * 2 - 1, y + 4.2, -5.5), (2, 1.8, 1)); r.tilt('head', sk, (sd * 3.8, y + 3, -0.6), (0, sd * -30, sd * 22), (0 if sd > 0 else -6, -1.2, -0.4), (6, 2.6, 0.8), name=f'ear{sd}')
        n = r.bone(f'horn{sd}', 'head', (sd * 2.4, y + 6.6, -1.6), (-24, 0, sd * -24)); r.box(n, h, (sd * 2.4 - 0.8, y + 6.4, -2.4), (1.6, 2.8, 1.6)); r.tilt(n, h, (sd * 2.4, y + 9, -1.6), (40, 0, sd * 20), (-0.5, 0, -0.5), (1, 2, 1))
    # apron, belt and a sack of bombs
    r.box('chest', lt, (-2.6, 38 * s, -2.4), (5.2, 3, 0.8)); r.tilt('hips', lt, (0, 31 * s, -2.2), (-4, 0, 0), (-2.8, -5, -0.4), (5.6, 5, 0.8), name='skirt_f'); r.box('hips', ir, (-3, 28 * s, -2.4), (6, 1, 4.8)); m = metal(ramp('08080a 16161c 2a2a34 464652 6e6e7c'), 0.42)
    r.box('chest', wood(ramp('3a2c1c 5e4a30 8a7048 b49a68')), (-2.8, 33 * s, 1.6), (5.6, 5, 3.6))
    for x, q in ((-1.6, 0), (1.4, 0.4), (0, 1)): r.c('chest', m, (x, 33 * s + 5.4 + q, 3.4), (2.4, 2.4, 2.4)); r.box('chest', light(LAVA, 0.8), (x - 0.4, 33 * s + 6.8 + q, 3), (0.8, 0.9, 0.8))
    snake(r, 'hips', sk, (0, 27 * s, 1.6), 4, 2.6, 1.4, 0.9, 'tail', (30, 0, 0), (22, 0, 0), 'back'); t = r.bones['tail4']['p']
    for i, a in enumerate((0, 90)): r.tilt('tail4', flame(), (t[0], t[1], t[2] + 2), (90, 0, a), (-1.6, 0, 0), (3.2, 4, 0), name=f'flame{i}')
    # a smith's hammer as long as its arm, and the bomb of the other hand
    x, yy, z = o['r_hand']; r.bone('weapon', 'r_hand', (x, yy, z)); r.box('weapon', wood(), (x - 0.5, yy - 0.5, z - 6.5), (1, 1, 9)); r.box('weapon', ir, (x - 1.4, yy - 2.4, z - 8.6), (2.8, 4.8, 2.8)); r.box('weapon', gd, (x - 1.6, yy - 1, z - 8.8), (3.2, 1.2, 3.2))
    x, yy, z = o['l_hand']; r.bone('bomb', 'l_hand', (x, yy, z)); r.c('bomb', m, (x, yy - 2.4, z - 0.6), (3.6, 3.6, 3.6)); r.box('bomb', light(LAVA, 0.8), (x - 0.5, yy - 5.4, z - 1.1), (1, 1.4, 1))
    tails = ['tail1', 'tail2', 'tail3', 'tail4']; moves_humanoid(r, idle=30, walk=12, stride=40, arm=26, tail=tails); humanoid_moves(r, two=False, s=s); mirror(r, 'throw'); warp(r, 'throw', 15, 'bomb', 13, 26); warp(r, 'cleave', 18, 'attack', 8, 20); lie_down(r, 22); only(r, 'idle', 'walk', 'attack', 'bomb', 'death')
    for m in ('idle', 'walk'): fixed(r, m, weapon='-40,0,0', bomb__s='0.01')
    over(r, 'idle', {'hips.p': '0 0,0,0 / 8 0,-0.7,0 / 15 0,0,0 / 22 0,-0.7,0 / 30 0,0,0', 'head': '0 0,0,-6 / 15 0,0,6 / 30 0,0,-6'}); over(r, 'walk', {'hips.p': '0 0,0,0 / 3 0,1.6,0 / 6 0,0,0 / 9 0,1.6,0 / 12 0,0,0'})
    over(r, 'bomb', {'bomb.s': '0 0.01 / 3 1.2 o / 12.9 1 / 13 0.01 h / 26 0.01', 'weapon': '0 -40,0,0 / 26 -40,0,0', 'ear1': '4 0,0,20 / 13 0,0,-10 / 26 0,0,0', 'ear-1': '4 0,0,-20 / 13 0,0,10 / 26 0,0,0'})
    # hops back when it has struck: 13
    over(r, 'attack', {'l_leg': '8 -30,0,0 i / 13 -10,0,0 / 15 -60,0,0 o / 20 0,0,0', 'r_leg': '8 20,0,0 i / 13 -10,0,0 / 15 -60,0,0 o / 20 0,0,0'})
    ha = lambda a, b, n=4: ' / '.join(f'{4 + i * 4} {a if i % 2 else b}' for i in range(7)) + ' / 34 0,0,0'
    r.anim('laugh', 34, {'hips.p': ha('0,1.4,0', '0,-0.8,0'), 'chest': ha('-22,0,0', '-10,0,0'), 'head': ha('-26,0,8', '-10,0,-8'), 'l_arm': '4 -90,14,0 o / 28 -90,14,0 / 34 0,0,0', 'r_arm': '4 -20,-50,0 / 28 -20,-50,0 / 34 0,0,0', 'r_fore': '4 -90,0,0 / 28 -90,0,0 / 34 0,0,0', 'l_leg': ha('-20,0,0', '6,0,0'), 'r_leg': ha('6,0,0', '-20,0,0'), 'ear1': ha('0,0,24', '0,0,-10'), 'ear-1': ha('0,0,-24', '0,0,10'), 'tail1': ha('0,24,0', '0,-24,0')}); return r


@creature
def void_stalker():
    s = 0.74; r = Rig('void_stalker'); v = (VIOLET, 6, 0.05, 0.5); sk = skin(INKY, 0.42, 0.2, veins=v); pl = chitin(ramp('08060e 161022 2a1c42 463068 6e4c9c a884d8'), base=0.42); gl = light(VIOLET, 0.66); c = cloth(ramp('06040c 100a1c 1e1434 32224e 4a346e'), 0.44, ragged=7); Y = lambda q: q * s; th = horn(ramp('120a20 2c1a4a 583a8a 9a74d4 e4d0ff'), 50, base=0.5)
    o = humanoid(r, s, sk, 0.56, 'man', sk, pl)
    # no face: a long smooth head that opens in a line of light, and splinters that float over it
    a = r.box('head', pl, (-2.8 * s, Y(51), -4 * s), (5.6 * s, 11 * s, 7.4 * s)); W, H, _ = a['size']; r.decal(a, 'n', W // 2 - (W % 2 == 0), 1, ['e' * (2 - W % 2)] * (H - 2), {'e': 'cc92ff*'}); r.decal(a, 'n', 0, 3, ['e' + '.' * (W - 2) + 'e'], {'e': 'f6e4ff*'}); r.tilt('head', pl, (0, Y(60), 1 * s), (-40, 0, 0), (-2.2 * s, 0, -2.6 * s), (4.4 * s, 9 * s, 4 * s), name='crest')
    for i, (x, y, z, l) in enumerate(((-6, 60, 1, 6), (6, 61, 1, 6), (-4, 66, 3, 5), (4, 67, 3, 5), (0, 70, 2, 7))): n = r.bone(f'shard{i}', 'head', (x * s, Y(y), z * s), (0, 0, x * -4)); r.box(n, gl if i == 4 else pl, ((x - 0.9) * s, Y(y - l / 2), (z - 0.9) * s), (1.8 * s, l * s, 1.8 * s)); r.box(n, gl, ((x - 0.5) * s, Y(y - l / 2 - 1.6), (z - 0.5) * s), (1 * s, 1.8 * s, 1 * s))
    r.box('chest', gl, (-1 * s, Y(38), -4 * s), (2 * s, 9 * s, 2 * s)); r.box('chest', pl, (-6.4 * s, Y(46), -3.4 * s), (12.8 * s, 4 * s, 7 * s))
    for i in range(3):
        for sd in (-1, 1): r.tilt('chest', th, (sd * 1.4 * s, Y(39 + i * 3), -3.2 * s), (0, sd * 24, sd * (100 - i * 12)), (-0.6 * s, 0, -0.8 * s), (1.2 * s, 5.4 * s, 1.4 * s))
    for i in range(4): r.tilt('chest' if i < 2 else 'torso', th, (0, Y(48 - i * 5), 3 * s), (-116 - i * 6, 0, 0), (-0.8 * s, 0, -0.8 * s), (1.6 * s, (7 - i) * s, 1.6 * s))
    # arms that reach the floor, with fingers like knives
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.tilt(f'{n}_arm', pl, (x, Y(49), 0), (0, 0, sd * 24), (-2.4 * s, -3 * s, -2.8 * s), (4.8 * s, 4 * s, 5.6 * s)); r.tilt(f'{n}_arm', th, (x + sd * 1 * s, Y(50), 0), (0, 0, sd * -30), (-0.8 * s, 0, -0.8 * s), (1.6 * s, 8 * s, 1.6 * s)); r.box(f'{n}_fore', pl, (x - 2.2 * s, Y(26), -2.2 * s), (4.4 * s, 9 * s, 4.4 * s)); r.tilt(f'{n}_fore', th, (x, Y(35), 1.6 * s), (-150, 0, 0), (-0.7 * s, 0, -0.7 * s), (1.4 * s, 7 * s, 1.4 * s))
        for q in (-1.5, 0, 1.5): k = r.tilt(f'{n}_hand', th, (x + q * s, Y(23), -0.6 * s), (0, 0, q * 5), (-0.6 * s, -9 * s, -0.6 * s), (1.2 * s, 9.4 * s, 1.2 * s), name=f'{n}_k{int(q * 2)}'); r.tilt(k, gl, (x + q * s, Y(14.4), -0.6 * s), (-14, 0, 0), (-0.4 * s, -6 * s, -0.4 * s), (0.8 * s, 6.4 * s, 0.8 * s))
        lx = o[f'{n}_leg']; r.box(f'{n}_shin', pl, (lx - 2.1 * s, Y(6), -2.4 * s), (4.2 * s, 8 * s, 4.4 * s)); r.tilt(f'{n}_shin', th, (lx, Y(13), -2 * s), (24, 0, 0), (-0.7 * s, 0, -0.7 * s), (1.4 * s, 5 * s, 1.4 * s))
    for i, (x, l) in enumerate(((-5, 26), (-1.8, 36), (1.8, 32), (5, 24))): r.tilt('chest', c, (x * s, Y(49), 3.4 * s), (8, 0, x), (-1.9 * s, -l * s, 0), (3.8 * s, l * s, 1), name=f'rag{i}')
    for i, x in enumerate((-2.4, 2.4)): r.tilt('hips', c, (x * s, Y(29), (-2.6 if i else 2.4) * s), (-4 if i else 6, 0, 0), (-2.4 * s, -17 * s, 0), (4.8 * s, 17 * s, 1), name=('skirt_b', 'skirt_f')[i])
    moves_humanoid(r, idle=60, walk=26, stride=34, arm=16); humanoid_moves(r, s=s); chain(r, 'attack', 28, ('sweep', 15, 9, 17), ('cleave', 18, 16, 22)); lie_down(r, 26); only(r, 'idle', 'walk', 'attack', 'death')
    float_ = {f'shard{i}.p': f'0 0,0,0 / 15 0,{1.4 if i % 2 else -1},0 / 45 0,{-1 if i % 2 else 1.4},0 / 60 0,0,0' for i in range(5)}; over(r, 'idle', {**float_, 'chest': '0 14,0,0 / 30 17,0,3 / 60 14,0,0', 'head': '0 -8,0,-10 / 18 -8,10,-10 / 34 -12,-8,12 / 60 -8,0,-10', 'r_arm': '0 -26,0,8 / 30 -20,0,10 / 60 -26,0,8', 'l_arm': '0 -22,0,-8 / 30 -28,0,-10 / 60 -22,0,-8', 'r_fore': '0 -20,0,0 / 60 -20,0,0', 'l_fore': '0 -20,0,0 / 60 -20,0,0', **{f'rag{i}': f'0 0,0,0 / {20 + i * 6} 8,0,{4 - i * 2} / 60 0,0,0' for i in range(4)}})
    over(r, 'walk', {'chest': '0 26,8,0 / 13 26,-8,0 / 26 26,8,0', 'head': '0 -22,0,0 / 26 -22,0,0', **{f'rag{i}': f'0 22,0,0 / {8 + i * 3} 32,0,{4 - i * 2} / 26 22,0,0' for i in range(4)}})
    # the second slash is with the left hand
    over(r, 'attack', {'r_arm': '5 -120,60,30 o / 7 -120,64,30 / 9 -80,-30,0 i / 12 -60,-50,0 / 28 0,0,0', 'r_fore': '5 -50,0,0 / 9 0,0,0 i / 28 0,0,0', 'l_arm': '7 -40,0,-20 / 13 -130,-60,-30 o / 16 -80,30,0 i / 20 -56,52,0 / 28 0,0,0', 'l_fore': '13 -50,0,0 / 16 0,0,0 i / 28 0,0,0', 'chest': '5 6,46,0 o / 9 26,-40,0 i / 13 10,-52,0 o / 16 28,40,0 i / 20 26,48,0 / 28 0,0,0', 'head': '5 0,-36,0 / 9 -18,30,0 i / 13 0,40,0 / 16 -20,-30,0 i / 28 0,0,0'})
    # folds into a line (9), is a line somewhere else, unfolds (13), and falls with both hands: 22
    r.anim('blink', 38, {'root.s': '4 1,1,1 / 9 0.05,1.35,0.05 i / 11 0.05,1.4,0.05 / 14 1.1,0.95,1.1 o / 16 1,1,1 / 38 1,1,1', 'chest': '6 30,0,0 / 14 -30,0,0 o / 19 -34,0,0 / 22 44,0,0 i / 30 40,0,0 / 38 0,0,0', 'head': '6 30,0,0 / 14 10,0,0 / 22 -30,0,0 i / 30 -26,0,0 / 38 0,0,0', 'r_arm': '6 -60,-50,0 / 14 -150,0,34 o / 19 -160,0,36 / 22 -70,-10,0 i / 30 -60,-10,0 / 38 0,0,0', 'l_arm': '6 -60,50,0 / 14 -150,0,-34 o / 19 -160,0,-36 / 22 -70,10,0 i / 30 -60,10,0 / 38 0,0,0', 'r_fore': '6 -90,0,0 / 14 -40,0,0 / 22 0,0,0 i / 38 0,0,0', 'l_fore': '6 -90,0,0 / 14 -40,0,0 / 22 0,0,0 i / 38 0,0,0', 'hips.p': '19 0,1,2 / 22 0,-4,-4 i / 30 0,-4,-4 / 38 0,0,0', 'l_leg': '22 -44,0,-4 i / 30 -44,0,-4 / 38 0,0,0', 'l_shin': '22 44,0,0 i / 30 44,0,0 / 38 0,0,0', 'r_leg': '22 26,0,4 i / 30 26,0,4 / 38 0,0,0', 'r_shin': '22 20,0,0 i / 30 20,0,0 / 38 0,0,0'}); return r


@creature
def watcher():
    r = Rig('watcher'); C = 8.8; fl = skin(ramp('1a0a26 3a1a4e 62307a 8e52a4 bc86c8 e8c0e8'), 0.46, 0.26, spots=(0.16, 0.6, 3)); white = skin(ramp('6a5a78 a090a8 cfc4cc ece4e4 fbf6f0 ffffff'), 0.66, 0.1, veins=(ramp('7a1a4a b03a78 d868a0'), 6, 0.03, 0.62)); th = horn(ramp('140a1c 34204a 684884 a47cc0 e0c4f0'), 50, base=0.55); gl = light(VIOLET, 0.7)
    r.bone('root', None, (0, 0, 0)); h = r.bone('head', 'root', (0, C, 0))
    for w, hh, d, z in ((12, 12, 12, 0), (14, 9, 10, 1), (9, 14, 10, 1), (10, 10, 14.6, 0.6), (13, 11, 11, 0.6), (11, 13, 11, 0.6)): r.box(h, fl, (-w / 2, C - hh / 2, z - d / 2), (w, hh, d))
    # the ball inside, the iris that moves and gets narrow, and the lids
    r.box(h, white, (-5, C - 3.4, -7.4), (10, 6.8, 4)); r.box(h, white, (-4, C - 3, -8), (8, 6, 2)); i = r.bone('iris', h, (0, C, -8)); a = r.box(i, light(ramp('4a1a7c 8238b2 b05cff e0b0ff ffe8ff'), 0.56, scale=1.6, much=0.7), (-2.5, C - 2.5, -8.5), (5, 5, 1)); r.decal(a, 'n', 0, 0, ['v...v', '.....', '.....', '.....', 'v...v'], {'v': 'e8dce4'}); p = r.bone('pupil', i, (0, C, -8.5)); r.box(p, plain('08020e'), (-0.5, C - 2, -8.8), (1, 4, 0.6)); r.box(p, plain('08020e'), (-1, C - 1, -8.8), (2, 2, 0.6)); r.box(i, plain('ffffff', True), (0.9, C + 0.9, -8.9), (1, 1, 0.4))
    for n, sd in (('up', 1), ('low', -1)):
        k = r.bone(f'lid_{n}', h, (0, C, 0), (0, 0, 0)); r.box(k, fl, (-5.6, C + (1.8 if sd > 0 else -6), -8.6), (11.2, 4.2, 6)); r.box(k, fl, (-4.6, C + (2.2 if sd > 0 else -5.4), -9.2), (9.2, 3.2, 2))
        for x in (-4, -1.4, 1.4, 4): r.tilt(k, th, (x, C + sd * 2.4, -9), (90 - sd * 34, 0, x * -4), (-0.4, 0, -0.4), (0.8, 3, 0.8))
    for j, (x, z, l, a, b) in enumerate(((0, 0, 5, 8, 0), (-3.4, -1, 4, 10, 26), (3.4, -1, 4, 10, -26), (-2.4, 4, 4, -30, 20), (2.4, 4, 4, -30, -20))): r.tilt(h, th, (x, C + 6, z), (a, 0, b), (-0.9, 0, -0.9), (1.8, l, 1.8), name=f'horn{j}')
    # nerves behind and below
    tails = []
    for j, (x, y, a, b, l) in enumerate(((0, -1, 18, 0, 5), (-3.6, 1.6, 6, -22, 4), (3.6, 1.6, 6, 22, 4), (-2.6, -4.6, 40, -14, 4), (2.6, -4.6, 40, 14, 4))): names, end = snake(r, h, fl, (x, C + y, 6.4), 4, l, 2.2 if j == 0 else 1.7, 0.8, f'nerve{j}_', (-a, b, 0), (-12, b * 0.3, 0), 'back'); tails += names; r.c(names[-1], gl, (end[0], end[1], end[2] - 0.2), (1.4, 1.4, 1.4))
    sway = lambda a, m=1: {n: ((a, a * 1.2, 0), 0.17 * (q // 4) - 0.13 * (q % 4), (0, 0, 0), m) for q, n in enumerate(tails)}
    r.wave('idle', 60, {'root.p': ((0, 1.2, 0), 0), 'head': ((0, 0, 3), 0.2), **sway(9), 'iris.p': ((0.7, 0.4, 0), 0.1, (0, 0, 0), 2)}); r.wave('walk', 26, {'root.p': ((0, 1, 0), 0), 'head': ((0, 0, 5), 0.2), **sway(12)})
    for m, t in (('idle', 60), ('walk', 26)): over(r, m, {'lid_up': f'0 0,0,0 / {t - 9} 0,0,0 / {t - 6} 38,0,0 / {t - 5} 38,0,0 / {t} 0,0,0', 'lid_low': f'0 0,0,0 / {t - 9} 0,0,0 / {t - 6} -34,0,0 / {t - 5} -34,0,0 / {t} 0,0,0'})
    # looks (until 28), holds its look, and burns: 38
    r.anim('beam', 58, {'lid_up': '6 14,0,0 / 26 20,0,0 / 32 20,0,0 / 37 -34,0,0 i / 48 -34,0,0 / 58 0,0,0', 'lid_low': '6 -14,0,0 / 26 -20,0,0 / 32 -20,0,0 / 37 30,0,0 i / 48 30,0,0 / 58 0,0,0', 'pupil.s': '8 1,1,1 / 28 0.6,0.5,1 / 37 0.3,0.2,1 / 39 2.4,1.3,1 o / 48 2.2,1.2,1 / 58 1,1,1', 'iris.s': '28 0.85,0.85,1 / 37 0.7,0.7,1 / 39 1.35,1.35,1.2 o / 48 1.3,1.3,1.2 / 58 1,1,1', 'root.p': '28 0,0,0 / 36 0,0,2 / 39 0,0.4,4 o / 48 0,0,3 / 58 0,0,0', 'head.s': '28 1,1,1 / 37 0.94,0.94,1.06 / 39 1.08,1.08,0.94 o / 58 1,1,1', **{n: f'28 {-6 - 4 * (q % 4)},0,0 / 37 {10},0,0 / 40 {-20},0,0 o / 58 0,0,0' for q, n in enumerate(tails)}})
    r.anim('pulse', 28, {'lid_up': '4 40,0,0 / 11 40,0,0 / 13 -36,0,0 o / 20 -30,0,0 / 28 0,0,0', 'lid_low': '4 -36,0,0 / 11 -36,0,0 / 13 32,0,0 o / 20 28,0,0 / 28 0,0,0', 'head.s': '10 0.78,0.78,0.78 / 13 1.24,1.24,1.24 o / 18 1,1,1 / 28 1,1,1', **{n: f'10 30,0,0 / 13 -30,0,0 o / 28 0,0,0' for n in tails}})
    r.anim('death', 24, {'lid_up': '4 -30,0,0 / 10 -30,0,0 / 16 40,0,0', 'lid_low': '4 30,0,0 / 10 30,0,0 / 16 -36,0,0', 'pupil.s': '4 0.3,0.2,1 / 12 3,1.4,1', 'root.p': '6 0,3,0 o / 16 0,-3,0 i / 19 0,-1.4,0 / 22 0,-3,0', 'head': '6 -20,0,0 / 16 30,0,40 i / 24 34,0,46', 'head.s': '15 1,1,1 / 17 1.2,0.8,1.2 / 21 1,1,1', **{n: f'16 {24},0,0 i' for n in tails}}, hold=True); return r


@creature
def abyssal_guard():
    s = 0.55; r = Rig('abyssal_guard'); sc = scales(DEEP, 3, 3, 0.5); bel = scales(ramp('3a5a5a 5e8a84 8cb8a8 bce0cc e8fcec'), 3, 3, 0.52); co = stone(CORAL, 0.54, 33, dark=0.14); sh = chitin(ramp('2a1a2e 5a3450 8c5a78 c08ca0 ecc4c8 fff0ec'), 35, 0.56); fin = cloth(ramp('0a3a4a 14687a 24a0a8 5cd8d0 b8fff0'), 0.56, ragged=3, wide=2.4); gl = light(ramp('0a6a7c 1ab0b8 6cf0e4 e4fffa'), 0.66); Y = lambda q: q * s
    o = humanoid(r, s, sc, 1.02, 'man', sc, sc, belly=bel); r.bones['head'].update(p=(0, 52 * s, 0))
    # a helmet that was a shell, eyes of the deep, a jaw with needles and a light on a stalk
    a = r.box('head', sc, (-4.2 * s, Y(51.4), -5 * s), (8.4 * s, 8 * s, 8.4 * s)); W = a['size'][0]; r.decal(a, 'n', 0, 1, ['e' + '.' * (W - 2) + 'e', '.' * W, 'kf' * W], {'e': 'f4ffa0*', 'k': '04161e', 'f': 'e8fcec'}); r.box('head', sh, (-5 * s, Y(57), -5.8 * s), (10 * s, 4 * s, 10.4 * s)); r.box('head', sh, (-4 * s, Y(60.4), -4.4 * s), (8 * s, 2.4 * s, 8 * s)); r.box('head', sh, (-5 * s, Y(51), 0.6 * s), (10 * s, 7 * s, 4 * s))
    r.bone('jaw', 'head', (0, Y(52.6), -1 * s), (8, 0, 0)); r.box('jaw', sc, (-3.8 * s, Y(49.4), -5.6 * s), (7.6 * s, 2.6 * s, 6 * s)); r.box('jaw', horn(BONE), (-3.4 * s, Y(51.6), -5.4 * s), (6.8 * s, 1.8 * s, 1 * s)); r.decal(r.boxes[-1], 'n', 0, 0, ['.-' * 6], {'-': '-'})
    for i, (y, a, l) in enumerate(((62, -10, 9), (60, -44, 9), (55, -80, 7))): r.tilt('head', fin, (0, Y(y), 1 * s + i * 1.6 * s), (a, 0, 0), (0, 0, -2.6 * s), (0, l * s, 5.2 * s), name=f'crest{i}')
    for sd in (-1, 1): r.tilt('head', fin, (sd * 4.6 * s, Y(56), 0), (0, sd * -40, sd * -8), (0 if sd > 0 else -6 * s, -3 * s, 0), (6 * s, 6 * s, 0), name=f'gill{sd}')
    names, end = snake(r, 'head', sc, (0, Y(61.6), -4 * s), 3, 3.4 * s, 1.2 * s, 0.8 * s, 'lure', (26, 0, 0), (34, 0, 0), 'up'); r.c(names[-1], gl, end, (2.4 * s, 2.4 * s, 2.4 * s))
    # armour of coral that goes on growing
    cuirass(r, s, sh, o, 1.0); r.box('chest', co, (-9 * s, Y(46.6), -5.8 * s), (18 * s, 3.4 * s, 11.6 * s)); r.box('chest', gl, (-1.4 * s, Y(42), -6.6 * s), (2.8 * s, 2.8 * s, 1.4 * s))
    for n, sd in SIDES:
        x = o[f'{n}_arm'][0]; r.tilt(f'{n}_arm', co, (x, Y(50.4), 0), (0, 0, sd * 14), (-4.6 * s, -3.6 * s, -4.8 * s), (9.2 * s, 4.4 * s, 9.6 * s))
        for i, (dx, dz, a, b, l) in enumerate(((1, -1.6, -20, 20, 9), (2.6, 1.4, 14, 44, 8), (-1, 1.8, 24, 4, 7))): k = r.tilt(f'{n}_arm', co, (x + sd * dx * s, Y(50.6), dz * s), (a, 0, sd * -b), (-0.9 * s, 0, -0.9 * s), (1.8 * s, l * s, 1.8 * s), name=f'{n}_co{i}'); r.tilt(k, co, (x + sd * dx * s, Y(50.6 + l * 0.5), dz * s), (30, 0, sd * -50), (-0.7 * s, 0, -0.7 * s), (1.4 * s, 4 * s, 1.4 * s))
        r.tilt(f'{n}_fore', fin, (x + sd * 2 * s, Y(35), 1.4 * s), (0, sd * -60, sd * 10), (0 if sd > 0 else -7 * s, -9 * s, 0), (7 * s, 9 * s, 0), name=f'{n}_fin'); r.box(f'{n}_fore', sh, (x - 3.2 * s, Y(27), -3.2 * s), (6.4 * s, 5.4 * s, 6.4 * s)); lx = o[f'{n}_leg']; r.box(f'{n}_shin', sh, (lx - 3.2 * s, Y(5), -3.6 * s), (6.4 * s, 8 * s, 6.4 * s)); r.tilt(f'{n}_shin', fin, (lx, Y(12), 2.6 * s), (0, 0, 0), (0, -9 * s, 0), (0, 9 * s, 5 * s)); r.box(f'{n}_foot', fin, (lx - 3.6 * s, Y(0.6), -9 * s), (7.2 * s, 0.6, 7 * s))
    skirt(r, s, fin, co, 28.4, 12, 13.4, 8.8); trident(r, 'r_hand', o['r_hand'], s * 1.02, L=60, mat=co, shaft=metal(DEEP, 0.5, hammered=0.3))
    moves_humanoid(r, idle=54, walk=24, stride=28, arm=12); humanoid_moves(r, two=False, s=s); warp(r, 'thrust', 12, 'attack', 11, 26); warp(r, 'throw', 15, 'throw', 13, 44); warp(r, 'cleave', 18, 'tide', 18, 42); lie_down(r, 28); only(r, 'idle', 'walk', 'attack', 'throw', 'tide', 'death')
    for m in ('idle', 'walk'): fixed(r, m, r_arm='-10,0,10', r_fore='-24,0,0', weapon='-56,0,0'); L = r.anims[m]['len']; over(r, m, {**{f'crest{i}': f'0 0,0,0 / {L // 2} -10,0,0 / {L} 0,0,0' for i in range(3)}, 'lure1': f'0 0,0,0 / {L // 2} 10,0,6 / {L} 0,0,0', 'lure2': f'0 8,0,0 / {L // 2} -8,0,-6 / {L} 8,0,0', 'gill1': f'0 0,0,0 / {L // 2} 0,-20,0 / {L} 0,0,0', 'gill-1': f'0 0,0,0 / {L // 2} 0,20,0 / {L} 0,0,0'})
    for m in ('attack', 'tide'): over(r, m, {'jaw': '6 26,0,0 / 14 10,0,0 / 20 0,0,0'})
    return r
