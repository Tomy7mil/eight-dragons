"""Those who fight for a faith: crusader and grand master, hell knight and herald of the abyss, the wardens of the old shrines, and the imps."""
from faith_lib import *

steel = metal(STEEL, 0.56, hammered=0.07); gilt = metal(GILT, 0.56); chain_ = mail(); white = cloth(LINEN_W, 0.62, folds=0.16, wide=5); DEEPGOLD = ramp('4a2a0c 7e4e14 a86e1c c48c2a dcaa3c'); red = cloth(CRIMSON, 0.5, folds=0.12)


def great_helm(r, s, plate, trim, eyes='0a0a10', y=52.4, k=1.0, cross=True):
    """closed like a bucket, a little narrower at the chin, with a cross of brass over the slit"""
    Y = lambda q: (y + q) * s; q = lambda m, lo, sz: r.box('head', m, (lo[0] * s * k, Y(lo[1]), lo[2] * s * k), (sz[0] * s * k, sz[1] * s, sz[2] * s * k))
    q(plate, (-4.1, -0.4, -4.4), (8.2, 4.8, 8.8)); a = q(plate, (-4.5, 4, -4.8), (9, 5.8, 9.6)); q(plate, (-3.9, 9.6, -4.1), (7.8, 1.5, 8.2)); q(trim, (-4.75, 3.7, -5.05), (9.5, 0.8, 10.1)); W, H, _ = a['size']
    r.decal(a, 'n', 0, H - 3, ['e' * W], {'e': eyes})
    for sd, x in (('w', -3), ('e', 0)): r.decal(a, sd, x if sd == 'w' else 0, H - 3, ['eee'], {'e': eyes})
    if cross: q(trim, (-0.75, -0.2, -5.4), (1.5, 9.4, 1)); q(trim, (-4, 5.7, -5.4), (8, 1.1, 1))
    for i in range(3): r.decal(r.boxes[a['id'] - 1], 'n', 1 + i % 2, 2 + i, ['k.k' if i % 2 == 0 else 'k'], {'k': '14161c'})
    return a


@creature
def crusader():
    s = 0.575; r = Rig('crusader'); Y = lambda q: q * s
    o, chest = knight_body(r, s, chain_, steel, gilt, crossed(white, w=0.2, y=0.58, span=0.8), collar=True)
    great_helm(r, s, steel, gilt); r.box('neck', chain_, (-3.5 * s, Y(49), -3.5 * s), (7 * s, 5 * s, 7 * s))
    robes(r, s, crossed(white, w=0.16, y=0.62, span=0.6, tall=0.94), wood(LEATHER), length=19, side=chain_, sides=0.42, buckle=gilt)
    # a white mantle with the cross on it, held by two clasps of gold
    man = cloth(LINEN_W, 0.55, folds=0.24, wide=4.4); cape(r, s, [crossed(man, w=0.17, y=0.66, span=0.66, tall=0.94, side='s'), man, cloth(LINEN_W, 0.5, folds=0.26, trim=GILT, wide=4.4)], 14, 42, 50, 5.2)
    for sd in (-1, 1): r.tilt('chest', gilt, (sd * 5.4 * s, Y(49), -4.3 * s), (0, 0, 45), (-1.2 * s, -1.2 * s, -0.7 * s), (2.4 * s, 2.4 * s, 1.2 * s))
    r.bone('sword', 'r_hand', o['r_hand']); longsword(r, 'sword', o['r_hand'], 0.62, L=36, name='sword_b'); r.box('sword_b', red, (o['r_hand'][0] - 0.9 * s, o['r_hand'][1] - 0.9 * s, 1.5 * s), (1.8 * s, 1.8 * s, 1.6 * s))
    halberd(r, 'r_hand', o['r_hand'], 0.6, L=66, name='halberd')
    x = o['l_arm'][0]; kite(r, 'l_fore', (x + 1.2 * s, Y(20.6), -1.6 * s), 0.6, turn=(90, 0, 0))
    adopt(r, s, two=False, idle=64, walk=25, stride=27, arm=8, heavy=1.1, capes=3)
    # 'weapon' of the moves is both of them
    for a in r.anims.values():
        w = a['bones'].pop('weapon', None)
        if w: a['bones']['sword'] = w; a['bones']['halberd'] = w
    warp(r, 'cleave', 18, 'slash', 11, 26); warp(r, 'thrust', 12, 'thrust', 11, 26); chain(r, 'combo', 46, ('sweep', 15, 11, 18), ('backhand', 15, 23, 18), ('cleave', 18, 36, 28))
    # behind the shield, head down: a cycle of 14; the blow at the end is 'bash'
    warp(r, 'thrust', 12, 'bash', 6, 20); lie_down(r, 28)
    shield_up = dict(l_arm='-62,34,0', l_fore='-46,0,0'); fixed(r, 'charge', l_arm='-58,40,0', l_fore='-52,0,0', chest='22,0,0', head='-16,0,0', r_arm='30,0,16', r_fore='-60,0,0', shield='14,0,0')
    over(r, 'bash', {'l_arm': '0 -58,40,0 / 4 -40,50,0 / 6 -92,10,0 i / 12 -92,10,0 / 20 0,0,0', 'l_fore': '0 -52,0,0 / 6 -6,0,0 i / 12 -6,0,0 / 20 0,0,0', 'r_arm': '0 30,0,16 / 12 40,0,24 / 20 0,0,0', 'r_fore': '0 -60,0,0 / 20 0,0,0', 'chest': '0 22,0,0 / 6 8,-30,0 i / 12 8,-30,0 / 20 0,0,0', 'shield': '0 14,0,0 / 6 0,0,0 i'})
    # the sword to the sky, and then down: the light falls at 20
    r.anim('judge', 40, {'r_arm': '9 -172,0,8 o / 16 -176,0,8 / 20 -84,0,-4 i / 30 -84,0,-4 / 40 0,0,0', 'r_fore': '9 -8,0,0 / 30 -4,0,0 / 40 0,0,0', 'sword': '9 -4,0,0 / 16 -4,0,0 / 20 80,0,0 i / 30 80,0,0 / 40 0,0,0', 'halberd': '9 -4,0,0 / 16 -4,0,0 / 20 80,0,0 i / 30 80,0,0 / 40 0,0,0', 'chest': '9 -12,14,0 o / 20 14,-10,0 i / 30 12,-10,0 / 40 0,0,0', 'head': '9 -22,0,0 / 20 -8,8,0 i / 30 -8,8,0 / 40 0,0,0', 'l_arm': '9 -20,0,-30 / 20 -50,20,-10 i / 40 0,0,0', 'l_fore': '9 -40,0,0 / 30 -60,0,0 / 40 0,0,0', 'l_leg': '9 -8,0,-4 / 20 -30,0,-4 i / 30 -30,0,-4 / 40 0,0,0', 'l_shin': '20 30,0,0 i / 30 30,0,0 / 40 0,0,0', 'r_leg': '9 6,0,4 / 20 18,0,4 i / 30 18,0,4 / 40 0,0,0'})
    # on one knee with the sword planted in the floor: prayer and vow, from 12 to the end
    K = f'0,{-13.6 * s:.2f},{1 * s:.2f}'; r.anim('pray', 60, {'hips.p': f'12 {K} / 50 {K} / 60 0,0,0', 'l_leg': '12 -86,0,-5 / 50 -86,0,-5 / 60 0,0,0', 'l_shin': '12 88,0,0 / 50 88,0,0 / 60 0,0,0', 'r_leg': '12 8,0,5 / 50 8,0,5 / 60 0,0,0', 'r_shin': '12 82,0,0 / 50 82,0,0 / 60 0,0,0', 'r_foot': '12 40,0,0 / 50 40,0,0 / 60 0,0,0', 'chest': '12 14,0,0 / 50 14,0,0 / 60 0,0,0', 'head': '12 26,0,0 / 50 24,0,0 / 60 0,0,0', 'r_arm': '12 -58,-26,0 / 50 -58,-26,0 / 60 0,0,0', 'r_fore': '12 -34,0,0 / 50 -34,0,0 / 60 0,0,0', 'sword': '12 -8,0,0 / 50 -8,0,0 / 60 0,0,0', 'halberd': '12 0,0,0 / 60 0,0,0', 'l_arm': '12 -30,10,0 / 50 -30,10,0 / 60 0,0,0', 'l_fore': '12 -50,0,0 / 50 -50,0,0 / 60 0,0,0', 'cape': '12 -8,0,0 / 60 0,0,0'})
    rest(r, l_arm='-22,8,-6', l_fore='-44,0,0', shield='0,0,0', r_arm='-6,0,7', r_fore='-16,0,0', sword='32,0,0', halberd='-64,0,0'); only(r, 'idle', 'walk', 'slash', 'thrust', 'combo', 'charge', 'bash', 'judge', 'pray', 'death'); return r


@creature
def grand_master():
    s = 0.655; r = Rig('grand_master'); Y = lambda q: q * s; glow = light(HOLY, 0.7); ivory = cloth(LINEN_W, 0.64, folds=0.14, trim=GILT, wide=5); pale = metal(ramp('3a3630 6e685c a89e8a d4ccb8 f0eada fffdf4 ffffff'), 0.6, hammered=0.05)
    o, chest = knight_body(r, s, chain_, pale, gilt, crossed(white, DEEPGOLD, w=0.12, y=0.62, span=0.7), k=0.88)
    a = great_helm(r, s, pale, gilt, eyes='ffe08a*', k=1.02); r.box('neck', chain_, (-3.6 * s, Y(49), -3.6 * s), (7.2 * s, 5 * s, 7.2 * s))
    # a crown of points and two wings that rise from the temples
    for i in range(8): b = math.radians(i * 45 + 22.5); r.tilt('head', gilt, (4.6 * s * math.sin(b), Y(62), 4.6 * s * math.cos(b)), (12 * math.cos(b), 0, -12 * math.sin(b)), (-0.7 * s, -0.4 * s, -0.5 * s), (1.4 * s, (3.6 if i % 2 else 2.4) * s, 1 * s))
    fe = feathers(ramp('8a7c60 c2b490 e6dcc0 f8f2e0 ffffff ffffff'), 4, 0.62, tip=GILT)
    for sd in (-1, 1):
        r.tilt('head', gilt, (sd * 4.8 * s, Y(58.4), -0.6 * s), (0, 0, 45), (-0.8 * s, -1.6 * s, -1.6 * s), (1.6 * s, 3.2 * s, 3.2 * s))
        for i, (h, d, t) in enumerate(((15, 5, 14), (12.4, 5, 34), (9, 4.4, 56))): r.tilt('head', fe, (sd * 5.3 * s, Y(58.4), 0.2 * s), (-t, sd * 14, sd * -(8 + i * 3)), (0, 0, -1.4 * s), (0, h * s, d * s), name=f'wing{sd}{i}')
    robes(r, s, crossed(cloth(LINEN_W, 0.62, folds=0.16, trim=GILT, wide=5), DEEPGOLD, w=0.13, y=0.66, span=0.6, tall=0.92), gilt, length=22, side=ivory, sides=0.7, buckle=glow)
    for n, sd in SIDES:   # tassets over the hips, and a third plate on the shoulders with a cross in relief
        r.tilt('hips', pale, (sd * 5.8 * s, Y(33), -2 * s), (-4, 0, sd * -9), (-2.6 * s, -9 * s, -2.6 * s), (2.6 * s if sd > 0 else 5.2 * s, 9 * s, 1.2 * s)); ax = o[f'{n}_arm'][0]
        r.tilt(f'{n}_arm', gilt, (ax + sd * 0.6 * s, Y(51.4), 0), (0, 0, sd * 20), (-4.9 * s, -0.6 * s, -4.9 * s), (9.8 * s, 1.6 * s, 9.8 * s)); r.tilt(f'{n}_arm', gilt, (ax + sd * 4 * s, Y(50.6), 0), (0, 0, sd * -10), (-0.7 * s, 0, -4.2 * s), (1.4 * s, 5 * s, 8.4 * s))
    man = cloth(CRIMSON, 0.44, folds=0.24, wide=4.4); cape(r, s, [crossed(man, ramp('7e4e14 b67c22 dcaa3c f4d270 fdf0b4'), w=0.12, y=0.66, span=0.6, tall=0.94, side='s'), man, cloth(CRIMSON, 0.42, folds=0.26, trim=GILT, key=True, wide=4.4)], 17, 46, 51, 5.8)
    r.box('chest', fur(ramp('8a8a92 bcbcc0 e0deda f6f4ee ffffff'), 0.6, 3), (-8.4 * s, Y(49.4), 1.2 * s), (16.8 * s, 3.4 * s, 5.4 * s))
    # a thin ring of light behind the head
    h = r.bone('halo', 'head', (0, Y(58), 6.4 * s))
    for i in range(16): b = r.bone(f'halo{i}', 'halo', (0, Y(58), 6.4 * s), (0, 0, i * 22.5)); r.box(b, glow, (-1.8 * s, Y(58) + 8.4 * s, 6.1 * s), (3.7 * s, 0.8 * s, 0.6 * s)); r.box(b, glow, (-0.4 * s, Y(58) + 9.2 * s, 6.2 * s), (0.8 * s, (2.6 if i % 4 == 0 else 1) * s, 0.4 * s))
    longsword(r, 'r_hand', o['r_hand'], 0.8, L=46, w=4.6, guard=14, blade=metal(ramp('8a7c5c c8bc98 ece4cc fcf8ec ffffff ffffff'), 0.66, hammered=0.04), fuller=glow, gem=glow)
    adopt(r, s, two=True, idle=70, walk=30, stride=25, arm=10, heavy=1.2, capes=3)
    warp(r, 'cleave', 18, 'slash', 16, 38); chain(r, 'combo', 66, ('sweep', 15, 14, 18), ('backhand', 15, 28, 18), ('cleave', 18, 46, 28)); warp(r, 'leap', 31, 'leap', 28, 48); warp(r, 'call', 20, 'judge', 20, 46); warp(r, 'death', 48, 'death', 30, 40, hold=True)
    K = f'0,{-13.6 * s:.2f},{1 * s:.2f}'; r.anim('pray', 70, {'hips.p': f'14 {K} / 58 {K} / 70 0,0,0', 'l_leg': '14 -86,0,-5 / 58 -86,0,-5 / 70 0,0,0', 'l_shin': '14 88,0,0 / 58 88,0,0 / 70 0,0,0', 'r_leg': '14 8,0,5 / 58 8,0,5 / 70 0,0,0', 'r_shin': '14 82,0,0 / 58 82,0,0 / 70 0,0,0', 'r_foot': '14 40,0,0 / 58 40,0,0 / 70 0,0,0', 'chest': '14 12,0,0 / 58 12,0,0 / 70 0,0,0', 'head': '14 24,0,0 / 58 22,0,0 / 70 0,0,0', 'r_arm': '14 -64,-34,0 / 58 -64,-34,0 / 70 0,0,0', 'r_fore': '14 -30,0,0 / 58 -30,0,0 / 70 0,0,0', 'weapon': '14 -6,0,0 / 58 -6,0,0 / 70 0,0,0', 'l_arm': '14 -64,34,0 / 58 -64,34,0 / 70 0,0,0', 'l_fore': '14 -30,0,0 / 58 -30,0,0 / 70 0,0,0'})
    # at rest the sword stands on its point before him, and both hands on it
    rest(r, ('idle',), r_arm='-40,-36,0', l_arm='-40,36,0', r_fore='-34,0,0', l_fore='-34,0,0', weapon='-34,0,0'); rest(r, ('walk',), r_arm='-6,0,10', r_fore='-26,0,0', weapon='-50,0,0')
    for m in ('idle', 'walk'): L = r.anims[m]['len']; over(r, m, {'halo': f'0 0,0,0 / {L} 0,0,45 l'})
    only(r, 'idle', 'walk', 'slash', 'combo', 'leap', 'judge', 'pray', 'death'); return r


def horned_helm(r, s, plate, trim, k=1.0, y=52.4, horns=14, eyes='ff5a1e*', colours=None):
    Y = lambda q: (y + q) * s; q = lambda m, lo, sz: r.box('head', m, (lo[0] * s * k, Y(lo[1]), lo[2] * s * k), (sz[0] * s * k, sz[1] * s, sz[2] * s * k)); a = q(plate, (-4.4, 1.6, -4.6), (8.8, 8, 9.4)); q(plate, (-3.7, 9.2, -3.9), (7.4, 1.6, 8)); W, H, _ = a['size']
    r.decal(a, 'n', 0, H - 5, ['.' + 'k' * (W - 2) + '.', '.ee' + 'k' * (W - 6) + 'ee.' if W > 6 else '.e' + 'k' * (W - 4) + 'e.'], {'e': eyes, 'k': '050308'})
    # the jaw is a beak of plates with teeth, a ridge runs over the skull
    for sd in (-1, 1): r.tilt('head', plate, (sd * 2.3 * s * k, Y(3.8), -4.8 * s * k), (8, sd * -16, sd * 6), (-2.4 * s * k, -5 * s, -1 * s), (4.8 * s * k, 5.6 * s, 2 * s))
    r.tilt('head', trim, (0, Y(4.6), -5.6 * s * k), (6, 0, 0), (-0.8 * s, -5.4 * s, -1 * s), (1.6 * s, 6 * s, 1.6 * s)); q(trim, (-0.8, 7.4, -5.2), (1.6, 3.6, 10)); hn = horn(colours or ramp('08060a 18121a 2e2430 4c3e4a 74626c a8949a'), 2.6)
    for sd in (-1, 1):
        b = r.bone(f'horn{sd}', 'head', (sd * 4 * s * k, Y(8), -1 * s), (-8, 0, sd * -62)); r.box(b, hn, (sd * 4 * s * k - 1.5 * s, Y(8), -2.5 * s), (3 * s, horns * 0.42 * s, 3 * s)); r.box(b, trim, (sd * 4 * s * k - 1.8 * s, Y(8.6), -2.8 * s), (3.6 * s, 1.2 * s, 3.6 * s)); p = b; y0 = 8 + horns * 0.4
        for i, (l, w, tx, tz) in enumerate(((0.38, 2.5, -10, 22), (0.38, 1.9, -12, 24), (0.36, 1.2, -10, 20))): c = r.bone(f'horn{sd}{i}', p, (sd * 4 * s * k, Y(y0), -1 * s), (tx, 0, sd * tz)); r.box(c, hn, (sd * 4 * s * k - w / 2 * s, Y(y0 - 0.3), (-1 - w / 2) * s), (w * s, horns * l * s, w * s)); p = c; y0 += horns * l * 0.94
    return a


@creature
def hell_knight():
    s = 0.6; r = Rig('hell_knight'); Y = lambda q: q * s; crack = (HELL, 5, 0.055, 0.5); plate = metal(NIGHT, 0.5, veins=crack, hammered=0.14); trim = metal(ramp('1e0a0a 4a1814 7e2c20 b04a30 dc7c50 fcc090'), 0.48); under = mail(NIGHT, 52); torn = cloth(BLOOD, 0.46, folds=0.24, ragged=5, wide=3.6)
    o, chest = knight_body(r, s, under, plate, trim, plate, k=0.9); horned_helm(r, s, plate, trim, horns=16)
    r.box('chest', plate, (-7.4 * s, Y(43.4), -5.9 * s), (14.8 * s, 6.4 * s, 2.4 * s), form='chest'); r.box('chest', light(HELL, 0.6), (-1 * s, Y(41.4), -6.2 * s), (2 * s, 7 * s, 1 * s)); r.box('chest', trim, (-1.8 * s, Y(40.6), -5.8 * s), (3.6 * s, 1.2 * s, 1.6 * s))
    for i in range(3): r.box('torso', plate, (-(5.4 - i * 0.25) * s, Y(33.6 + i * 2.2), -(4.2 - i * 0.1) * s), ((10.8 - i * 0.5) * s, 1.9 * s, 8.4 * s))
    for n, sd in SIDES:
        ax, ay = o[f'{n}_arm']
        for i, (dx, dz, l, t) in enumerate(((3.4, -2, 7, 38), (1.2, 1.8, 8.6, 18), (4, 2.6, 5.4, 60))): r.tilt(f'{n}_arm', trim if i == 1 else plate, (ax + sd * dx * 0.7 * s, Y(49.6), dz * s), (-dz * 3, 0, sd * -t), (-1 * s, 0, -1 * s), (2 * s, l * 0.6 * s, 2 * s), name=f'{n}_sp{i}'); r.tilt(f'{n}_sp{i}', trim if i == 1 else plate, (ax + sd * dx * 0.7 * s, Y(49.6), dz * s), (0, 0, 0), (-0.55 * s, l * 0.55 * s, -0.55 * s), (1.1 * s, l * 0.5 * s, 1.1 * s))
        for q in (0, 1): r.tilt(f'{n}_fore', trim, (ax + sd * 2.6 * s, Y(34 - q * 3.4), 0), (0, 0, sd * -58), (-0.6 * s, 0, -0.6 * s), (1.2 * s, (4 - q) * s, 1.2 * s))
        lx = o[f'{n}_leg']; r.tilt(f'{n}_shin', trim, (lx, Y(17), -3.4 * s), (-60, 0, 0), (-0.7 * s, 0, -0.7 * s), (1.4 * s, 4 * s, 1.4 * s)); r.tilt('hips', plate, (sd * 5 * s, Y(33), -3.4 * s), (-7, 0, sd * -8), (-2.8 * s, -9.6 * s, -0.8 * s), (5.6 * s, 9.6 * s, 1.4 * s), name=f'tasset{sd}'); r.tilt(f'tasset{sd}', trim, (sd * 5 * s, Y(33), -3.4 * s), (0, 0, 0), (-2.8 * s, -10 * s, -1 * s), (5.6 * s, 1.1 * s, 1.8 * s))
    robes(r, s, torn, wood(ramp('0a0608 1a1014 2e1e22 4a3034 6a484a')), length=20, side=torn, sides=0.6, buckle=trim, w=12); cape(r, s, [cloth(ramp('120206 26060c 440c12 6a141a 962a26 c45a44'), 0.42, folds=0.26), cloth(ramp('0e0205 1e050a 380a10 580f16 7e201e a84a3a'), 0.42, folds=0.26), cloth(ramp('0a0204 16040a 2c080e 480c12 6a1818 903c30'), 0.42, folds=0.26, ragged=8)], 15, 42, 50, 5.6)
    # a skull at the belt
    r.box('hips', bone_mat(), (-1.5 * s, Y(27.4), -6.8 * s), (3 * s, 3.2 * s, 2.4 * s)); r.decal(r.boxes[-1], 'n', 0, 0, ['kk'], {'k': '120606'})
    longsword(r, 'r_hand', o['r_hand'], 0.72, L=42, w=4.8, guard=13, blade=metal(ramp('14080a 34100c 6a1c10 a8341a e8702a ffd080'), 0.5, veins=(HELL, 3.4, 0.09, 0.7)), hilt=trim, grip=wood(NIGHT), fire=flame(HELL), fuller=light(HELL, 0.6), wavy=True)
    adopt(r, s, two=True, idle=58, walk=25, stride=28, arm=10, heavy=1.2, capes=3)
    warp(r, 'cleave', 18, 'slash', 13, 32); chain(r, 'combo', 48, ('sweep', 15, 12, 18), ('backhand', 15, 25, 20)); warp(r, 'stomp', 16, 'pentagram', 18, 38); warp(r, 'death', 48, 'death', 22, 30, hold=True)
    # the left hand throws the chain (10), pulls (22)
    r.anim('chain', 38, {'chest': '7 0,-30,0 o / 10 6,34,0 i / 18 6,34,0 / 23 -6,-26,0 i / 30 -6,-26,0 / 38 0,0,0', 'head': '7 0,26,0 / 10 -4,-30,0 i / 18 -4,-30,0 / 23 0,22,0 / 38 0,0,0', 'l_arm': '7 -40,0,-60 o / 10 -92,24,0 i / 18 -92,24,0 / 23 -30,-10,-50 i / 30 -30,-10,-50 / 38 0,0,0', 'l_fore': '7 -60,0,0 / 10 -2,0,0 i / 18 -2,0,0 / 23 -80,0,0 i / 30 -80,0,0 / 38 0,0,0', 'r_arm': '10 26,0,26 / 30 20,0,26 / 38 0,0,0', 'r_fore': '10 -40,0,0 / 30 -40,0,0 / 38 0,0,0', 'l_leg': '10 -26,0,-4 / 23 -8,0,-6 / 30 -8,0,-6 / 38 0,0,0', 'l_shin': '10 24,0,0 / 23 14,0,0 / 38 0,0,0', 'r_leg': '10 18,0,5 / 23 26,0,5 / 30 26,0,5 / 38 0,0,0'})
    # grabs with the open hand and drinks: 14 to 40
    r.anim('drink', 48, {'l_arm': '9 -30,0,-40 o / 13 -96,14,0 i / 40 -100,10,0 / 48 0,0,0', 'l_fore': '9 -70,0,0 / 13 -10,0,0 i / 40 -20,0,0 / 48 0,0,0', 'chest': '9 0,-24,0 / 13 -8,20,0 i / 40 -18,16,0 / 48 0,0,0', 'head': '13 -10,-14,0 / 24 -30,-10,0 / 40 -34,-10,0 / 48 0,0,0', 'r_arm': '13 20,0,40 / 40 16,0,50 / 48 0,0,0', 'r_fore': '13 -30,0,0 / 40 -30,0,0 / 48 0,0,0'})
    rest(r, r_arm='-8,0,9', r_fore='-24,0,0', weapon='-58,0,0'); only(r, 'idle', 'walk', 'slash', 'combo', 'chain', 'pentagram', 'drink', 'charge', 'death'); return r


@creature
def herald():
    s = 0.655; r = Rig('herald'); Y = lambda q: q * s; crack = (HELL, 6, 0.05, 0.42); plate = metal(NIGHT, 0.46, veins=crack); trim = metal(ramp('2a1408 5e3412 94601e c4902e e8c460 fff0b0'), 0.46); under = cloth(ramp('0a060c 16101a 261c2a 3c2e40 584860'), 0.42); robe = cloth(ramp('0a0508 180a10 2c1018 481820 6c2a2c 985048'), 0.44, folds=0.24, ragged=7, trim=ramp('2a1408 5e3412 94601e c4902e e8c460 fff0b0'), wide=3.8); b = bone_mat(); ember = light(HELL, 0.62)
    o, chest = knight_body(r, s, under, plate, trim, under, k=0.86)
    # the skull of a ram for a face, under a hood; the horns turn twice
    r.box('head', plain('060307'), (-3.4 * s, Y(53), -3.6 * s), (6.8 * s, 8.6 * s, 7.4 * s)); k = r.box('head', b, (-3.2 * s, Y(56), -5.4 * s), (6.4 * s, 5.6 * s, 3 * s)); W = k['size'][0]; r.decal(k, 'n', 0, 2, ['kk' + '.' * (W - 4) + 'kk' if W > 4 else 'k' * W, 'ee' + '.' * (W - 4) + 'ee' if W > 4 else 'e..e'], {'k': '1a0a08', 'e': 'ff6a20*'}); r.tilt('head', b, (0, Y(57.2), -5.2 * s), (10, 0, 0), (-1.9 * s, -5.6 * s, -2.2 * s), (3.8 * s, 6 * s, 3 * s)); r.tilt('head', b, (0, Y(51.8), -4.8 * s), (4, 0, 0), (-1.3 * s, -1.6 * s, -1.8 * s), (2.6 * s, 2 * s, 2.6 * s)); r.decal(r.boxes[-2], 'n', 1, 3, ['k'], {'k': '2a1410'})
    for sd in (-1, 1): r.tilt('head', robe, (sd * 4 * s, Y(50.6), 0.4 * s), (0, 0, sd * -3), (-0.9 * s, 0, -4.4 * s), (1.8 * s, 12 * s, 8.6 * s)); r.tilt('head', robe, (sd * 2.1 * s, Y(61.4), 0.6 * s), (0, 0, sd * -20), (-2.4 * s, 0, -4.2 * s), (4.8 * s, 2.4 * s, 8 * s))
    r.box('head', robe, (-4.2 * s, Y(50), 3.4 * s), (8.4 * s, 12.6 * s, 1.6 * s)); hn = horn(ramp('140c0c 2c1c18 4e3428 7a583e aa845e d8bc90'), 2.2)
    for sd in (-1, 1):
        p = 'head'; y0, z0 = 60.4, -2; x = sd * 3.4
        for i, (l, w, rx, rz) in enumerate(((5, 3.8, -10, 74), (5.4, 3.5, 6, -34), (5.4, 3, 30, -38), (5, 2.5, 34, -34), (4.6, 1.9, 30, -20), (3.6, 1.2, 24, -10))): n = r.bone(f'horn{sd}{i}', p, (x * s, Y(y0), z0 * s), (rx if i else -10, 0, sd * -rz)); r.box(n, hn, ((x - w / 2) * s, Y(y0 - 0.3), (z0 - w / 2) * s), (w * s, (l + 0.5) * s, w * s)); y0 += l; p = n
    # ribs over the plate, a high collar like claws, the seal burning on the chest
    for i in range(4):
        for sd in (-1, 1): r.tilt('chest', b, (sd * 1 * s, Y(41 + i * 2.3), -4.9 * s), (0, sd * 12, sd * 16), (0 if sd > 0 else -6 * s, 0, -0.8 * s), (6 * s, 1.1 * s, 1.2 * s))
    r.box('chest', b, (-0.8 * s, Y(40), -5.8 * s), (1.6 * s, 10 * s, 1.2 * s)); r.box('chest', ember, (-1.5 * s, Y(44.4), -6.4 * s), (3 * s, 3 * s, 1 * s))
    for i in range(5): a = (i - 2) * 34; r.tilt('chest', plate, (6.4 * s * math.sin(math.radians(a)), Y(50.4), (1 + 4 * math.cos(math.radians(a))) * s), (-14 * math.cos(math.radians(a)), a, 0), (-1.7 * s, 0, -0.5 * s), (3.4 * s, (8.4 - abs(i - 2) * 1.4) * s, 1 * s), name=f'collar{i}'); r.tilt(f'collar{i}', trim, (6.4 * s * math.sin(math.radians(a)), Y(50.4), (1 + 4 * math.cos(math.radians(a))) * s), (0, 0, 0), (-0.7 * s, (8.2 - abs(i - 2) * 1.4) * s, -0.4 * s), (1.4 * s, 2.4 * s, 0.8 * s))
    robes(r, s, robe, trim, length=29, side=robe, sides=0.98, buckle=ember, w=13.4, d=9.4)
    for n, sd in SIDES: ax = o[f'{n}_arm'][0]; r.tilt(f'{n}_fore', robe, (ax, Y(35), 0), (0, 0, 0), (-3.4 * s, -12 * s, -3.4 * s), (6.8 * s, 12 * s, 7.4 * s), name=f'{n}_sleeve')
    cape(r, s, [cloth(ramp('0a0406 160810 280e18 401620 60262a'), 0.42, folds=0.26)] * 2 + [cloth(ramp('0a0406 160810 280e18 401620 60262a'), 0.42, folds=0.26, ragged=9)], 17, 47, 50.6, 5.6)
    for i, x in enumerate((-4, 4)): snake(r, 'hips', metal(IRON, 0.4), (x * s, Y(32), -5.6 * s), 3 + i, 2.8 * s, 1.3 * s, 1.3 * s, f'link{i}', direction='down')
    # a seal of fire that turns behind the shoulders
    c = (0, Y(50), 8.6 * s); r.bone('seal', 'chest', c); R = 15 * s
    for i in range(20): q = r.bone(f'seal{i}', 'seal', c, (0, 0, i * 18)); r.box(q, ember, (-R * 0.17, c[1] + R, c[2] - 0.3 * s), (R * 0.34, 1 * s, 0.6 * s))
    for i in range(5): q = r.bone(f'star{i}', 'seal', c, (0, 0, i * 72 + 180)); L = 2 * R * math.sin(math.radians(72)); r.tilt(q, ember, (0, c[1] + R, c[2]), (0, 0, 18), (-0.4 * s, -L, -0.25 * s), (0.8 * s, L, 0.5 * s), name=f'star{i}b')
    harpe(r, 'r_hand', o['r_hand'], 0.74, L=34, shaft=30, blade=metal(ramp('1a0808 4a120c 8a2412 d04a1c ff9a40 ffe8b0'), 0.52, veins=(HELL, 3, 0.08, 0.6)), hilt=trim)
    adopt(r, s, two=True, idle=66, walk=32, stride=20, arm=8, heavy=0.8, capes=3)
    warp(r, 'cleave', 18, 'slash', 16, 38); chain(r, 'combo', 60, ('sweep', 15, 14, 18), ('backhand', 15, 28, 18), ('sweep', 15, 44, 20)); warp(r, 'call', 20, 'summon', 20, 46); warp(r, 'stomp', 16, 'pentagram', 20, 42); warp(r, 'cast', 10, 'chain', 10, 40); warp(r, 'cast', 10, 'drink', 14, 50); warp(r, 'death', 48, 'death', 30, 40, hold=True)
    rest(r, r_arm='-22,0,14', r_fore='-34,0,0', weapon='-30,0,0')
    for m in r.anims: L = r.anims[m]['len']; r.anims[m]['bones']['seal'] = {'r': [[0, 0, 0, 0, 'l'], [L, 0, 0, 72 * max(1, round(L / 40)), 'l']]}
    only(r, 'idle', 'walk', 'slash', 'combo', 'chain', 'summon', 'pentagram', 'drink', 'death'); return r


@creature
def warden():
    """One body for all the old gods; what crowns its head tells which one it keeps. What glows is tinted by the game, so it is white here."""
    s = 0.6; r = Rig('warden'); Y = lambda q: q * s; w = wood(OLDWOOD); mo = cloth(MOSS, 0.5, folds=0.22, ragged=6); st = stone(GREYSTONE, 0.55); glow = light(ramp('8a8a8a b8b8b8 dcdcdc f6f6f6 ffffff'), 0.7); hide = fur(ramp('241a12 3e2e20 5e4832 82684a a68c68 c8b490'), 0.5, 5); rope = wood(ramp('4a3a20 7a6236 a88c54 ccb47c e8d8a8')); g2 = metal(BRONZE, 0.5, 0.3)
    o, chest = knight_body(r, s, hide, w, g2, mo, k=0.88, collar=False)
    r.box('head', hide, (-3.8 * s, Y(53), -3.6 * s), (7.6 * s, 9 * s, 8 * s)); m = r.box('head', st, (-3.5 * s, Y(52.6), -5 * s), (7 * s, 9.2 * s, 2 * s)); W, H, _ = m['size']; r.decal(m, 'n', 0, 2, ['k' * W if W < 4 else '.ee' + '.' * (W - 6) + 'ee.' if W > 5 else 'e' + '.' * (W - 2) + 'e'], {'e': 'ffffff*', 'k': '101010'}); r.box('head', st, (-0.8 * s, Y(54), -5.9 * s), (1.6 * s, 6 * s, 1.4 * s)); r.box('head', st, (-3.9 * s, Y(60), -5.4 * s), (7.8 * s, 1.6 * s, 2 * s)); r.box('head', glow, (-0.6 * s, Y(59.8), -6 * s), (1.2 * s, 2.4 * s, 0.8 * s))
    r.box('chest', hide, (-8.6 * s, Y(47.4), -5 * s), (17.2 * s, 4.4 * s, 10.4 * s)); r.box('chest', st, (-3 * s, Y(41.4), -5.6 * s), (6 * s, 6 * s, 1.8 * s)); r.decal(r.boxes[-1], 'n', 0, 0, ['.e.', 'eee', '.e.'], {'e': 'ffffff*'})
    for sd in (-1, 1): r.tilt('chest', rope, (0, Y(43), -4.6 * s), (0, 0, sd * 42), (-0.8 * s, -8.6 * s, -0.6 * s), (1.6 * s, 17 * s, 1.2 * s))
    robes(r, s, mo, rope, length=22, side=hide, sides=0.6, buckle=st); cape(r, s, [hide, mo, mo], 15, 40, 50, 5.4)
    # crowns: tree, forge, sea, moon, bone, sun
    p = r.bone('tree', 'head', (0, Y(61), 0)); a = horn(OLDWOOD, 3)
    for sd in (-1, 1):
        q = r.tilt(p, a, (sd * 2.6 * s, Y(61), -0.6 * s), (-10, 0, sd * -34), (-0.9 * s, 0, -0.9 * s), (1.8 * s, 9 * s, 1.8 * s), name=f'ant{sd}'); q2 = r.tilt(q, a, (sd * 2.6 * s, Y(69.4), -0.6 * s), (-12, 0, sd * 30), (-0.7 * s, 0, -0.7 * s), (1.4 * s, 9 * s, 1.4 * s), name=f'ant{sd}b')
        for j, (y0, t, l) in enumerate(((65, -70, 5), (72, -66, 5.4), (75, 60, 4))): r.tilt(q if j == 0 else q2, a, (sd * 2.6 * s, Y(y0), -0.6 * s), (-18, 0, sd * t), (-0.5 * s, 0, -0.5 * s), (1 * s, l * s, 1 * s)); r.box(r.boxes[-1]['bone'], skin(LEAF, 0.5, 0.4), (sd * 2.6 * s - 1.2 * s, Y(y0 + l - 0.6), -1.6 * s), (2.4 * s, 1.8 * s, 2 * s))
    p = r.bone('forge', 'head', (0, Y(61), 0)); r.box(p, g2, (-4.3 * s, Y(60.4), -4.2 * s), (8.6 * s, 2.4 * s, 9 * s)); r.box(p, g2, (-2.4 * s, Y(62.4), -3 * s), (4.8 * s, 4.4 * s, 6.4 * s)); r.box(p, glow, (-1.4 * s, Y(66.4), -2 * s), (2.8 * s, 1.6 * s, 4.4 * s))
    for sd in (-1, 1): r.tilt(p, g2, (sd * 4.2 * s, Y(61.6), 0), (0, 0, sd * -58), (-1.2 * s, 0, -1.2 * s), (2.4 * s, 6 * s, 2.4 * s)); r.tilt(p, g2, (sd * 8.8 * s, Y(64.4), 0), (0, 0, sd * -8), (-0.8 * s, 0, -0.8 * s), (1.6 * s, 6 * s, 1.6 * s))
    p = r.bone('sea', 'head', (0, Y(61), 0)); co = stone(CORAL, 0.55)
    for i in range(7): t = (i - 3) * 24; r.tilt(p, co, (0, Y(59.6), 0.6 * s), (0, 0, -t), (-1 * s, 3 * s, -1 * s), (2 * s, (9.6 - abs(i - 3) * 1.1) * s, 1.8 * s)); r.tilt(p, glow, (0, Y(59.6), 0.6 * s), (0, 0, -t), (-0.7 * s, (12.4 - abs(i - 3) * 1.1) * s, -0.8 * s), (1.4 * s, 1.4 * s, 1.4 * s))
    for sd in (-1, 1): r.tilt(p, skin(DEEP, 0.55), (sd * 3.8 * s, Y(57), 0), (0, sd * 30, sd * -14), (0, -3 * s, 0), (0, 8 * s, 6 * s))
    p = r.bone('moon', 'head', (0, Y(61), 0)); sv = metal(SILVER, 0.66); c = Y(70)
    for i in range(9): t = 110 + i * 17.5; r.tilt(p, sv if 0 < i < 8 else glow, (0, c, 1 * s), (0, 0, t), (-1.7 * s, 5.6 * s, -0.7 * s), (3.4 * s, (2.8 - abs(i - 4) * 0.5) * s, 1.4 * s))
    r.box(p, glow, (-1.2 * s, c - 1.2 * s, 0.2 * s), (2.4 * s, 2.4 * s, 1.6 * s)); r.box(p, sv, (-4.1 * s, Y(60.6), -4.2 * s), (8.2 * s, 1.4 * s, 8.8 * s))
    p = r.bone('bone', 'head', (0, Y(61), 0)); bm = bone_mat()
    for i in range(7): t = math.radians(i * 360 / 7); r.tilt(p, bm, (3.6 * s * math.sin(t), Y(60.6), (0.4 - 3.8 * math.cos(t)) * s), (-14 * -math.cos(t), 0, -14 * math.sin(t)), (-0.6 * s, 0, -0.6 * s), (1.2 * s, (5.4 + (i % 2) * 2.4) * s, 1.2 * s)); r.tilt(p, glow, (3.6 * s * math.sin(t), Y(60.6), (0.4 - 3.8 * math.cos(t)) * s), (-14 * -math.cos(t), 0, -14 * math.sin(t)), (-0.4 * s, (5.4 + (i % 2) * 2.4) * s, -0.4 * s), (0.8 * s, 1.2 * s, 0.8 * s))
    p = r.bone('sun', 'head', (0, Y(61), 0)); c = Y(58)
    for i in range(16): r.tilt(p, metal(GILT, 0.6) if i % 2 else glow, (0, c, 4.6 * s), (0, 0, i * 22.5), (-1 * s, 6 * s, -0.4 * s), (2 * s, (6.4 if i % 2 == 0 else 4) * s, 0.8 * s)); r.tilt(p, metal(GILT, 0.55), (0, c, 4.6 * s), (0, 0, i * 22.5), (-1.5 * s, 5.4 * s, -0.6 * s), (3 * s, 1.4 * s, 1.2 * s))
    # a spear of old wood with a stone that shines
    x, y, z = o['r_hand']; r.bone('weapon', 'r_hand', (x, y, z)); r.box('weapon', w, (x - 0.9 * s, y - 0.9 * s, z - 34 * s), (1.8 * s, 1.8 * s, 58 * s)); r.box('weapon', rope, (x - 1.3 * s, y - 1.3 * s, z - 34 * s), (2.6 * s, 2.6 * s, 5 * s))
    for wd, l, q in ((4, 4, 34), (5.6, 4, 38), (4, 4, 42), (2, 4, 46)): r.box('weapon', st, (x - 0.7 * s, y - wd / 2 * s, z - (q + l) * s), (1.4 * s, wd * s, l * s))
    r.box('weapon', glow, (x - 0.9 * s, y - 0.9 * s, z - 45 * s), (1.8 * s, 1.8 * s, 8 * s))
    for sd in (-1, 1): r.tilt('weapon', hide, (x + sd * 1 * s, y, z - 31 * s), (0, 0, sd * 20), (-0.8 * s, -7 * s, -0.8 * s), (1.6 * s, 7 * s, 1.6 * s))
    adopt(r, s, two=True, idle=68, walk=27, stride=25, arm=10, heavy=1.1, capes=3)
    warp(r, 'thrust', 12, 'thrust', 11, 27); warp(r, 'sweep', 15, 'sweep', 14, 32); warp(r, 'stomp', 16, 'roots', 18, 40); lie_down(r, 28); rest(r, r_arm='-26,0,12', r_fore='-44,0,0', weapon='-20,0,0'); only(r, 'idle', 'walk', 'thrust', 'sweep', 'roots', 'death'); return r


@creature
def imp():
    s = 0.34; r = Rig('imp'); Y = lambda q: q * s; sk = skin(ramp('2a060a 561014 8a1e1a bc3a24 e46a3a ffb070'), 0.52, 0.2); d = skin(ramp('14060a 2a0c10 4a1616 6e2820 92443a'), 0.5); hn = horn(ramp('140c0c 2c1c18 4e3428 7a583e aa845e'))
    o = humanoid(r, s, sk, 0.8, 'beast', d, hn, pelvis=d); a = r.box('head', sk, (-5 * s, Y(50), -5.4 * s), (10 * s, 9 * s, 9.6 * s)); W, H, _ = a['size']; r.decal(a, 'n', 0, 0 if H < 4 else 1, ['ee' + '.' * (W - 4) + 'ee' if W > 4 else 'e' + '.' * (W - 2) + 'e'], {'e': 'ffd040*'}); r.box('head', d, (-3 * s, Y(49.6), -7 * s), (6 * s, 3 * s, 3 * s))
    for sd in (-1, 1): r.tilt('head', hn, (sd * 3.4 * s, Y(58), -2 * s), (-20, 0, sd * -26), (-1.3 * s, 0, -1.3 * s), (2.6 * s, 8 * s, 2.6 * s)); r.tilt('head', sk, (sd * 4.6 * s, Y(54), 0), (0, sd * -20, sd * -70), (-0.6 * s, 0, -1.8 * s), (1.2 * s, 9 * s, 3.6 * s))
    wn = wings(r, 'chest', (3 * s, Y(47), 4 * s), s, d, skin(ramp('3a0a10 6e1618 a02c22 cc5232 f08a50'), 0.5, 0.3), span=2, length=16, high=15, r0=(0, 30, 10)); snake(r, 'hips', sk, (0, Y(28), 4 * s), 4, 6 * s, 2.6 * s, 1.6 * s, 'tail', (20, 0, 0), (-10, 0, 0), 'back', tip=hn)
    moves_humanoid(r, idle=20, walk=16, stride=30, tail=['tail1', 'tail2', 'tail3', 'tail4']); humanoid_moves(r, two=True, s=s); warp(r, 'cleave', 18, 'attack', 8, 20); lie_down(r, 18); only(r, 'idle', 'walk', 'attack', 'death')
    for m in ('idle', 'walk'):
        L = r.anims[m]['len']
        for n, sd in SIDES:
            for i, b in enumerate(wn[n]): over(r, m, {b: f'0 0,{sd * 2},0 / {L / 4:.1f} 0,{sd * -34},0 / {L / 2:.1f} 0,{sd * 2},0 / {L * 3 / 4:.1f} 0,{sd * -34},0 / {L} 0,{sd * 2},0'})
    return r


if __name__ == '__main__':
    out = sys.argv[1]
    for n in sys.argv[2:] or list(ALL): r = ALL[n](); r.save(); r.sheet(f'{out}/{r.name}.png', views=((25, 8), (90, 4), (205, 12)), size=(420, 520)); r.strip(f'{out}/{r.name}_moves.png', size=(190, 200), frames=7); r.sheet(f'{out}/{r.name}_idle.png', views=((28, 8), (150, 8)), pose=r.pose('idle', 0), size=(420, 520), zoom=8.6); print(r.name, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones', ' '.join(r.anims))
