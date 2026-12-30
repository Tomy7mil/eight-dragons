"""Hondura, the mother of the wardens: older and heavier than anything that walks. Blind, with a crown of ears, on arms like pillars; her ribs open over a light in which her children sleep."""
from life import *
from life_dread import ear, rags, cloth, finger, INK, DEAD, MAW, TEETH, WET

HIDE = ramp('0a0f15 121b23 1c2933 293a46 3a4d5a 536876'); OLD = ramp('24211e 403b34 625a4e 877d6c aca18c ccc3ae'); SOUL = ramp('0a3a44 1c7c84 5ec8c0 c8f4e8 ffffff')


@life
def hondura():
    r = Fine('hondura', 2, 2.6); hd = flesh(HIDE, seed=151, base=0.46); bare = flesh(HIDE, seed=153, base=0.36); dark = flesh(MAW, seed=155, base=0.36); bone = charred(OLD, seed=157, base=0.52, rough=0.2); pale = flesh(DEAD, seed=158, base=0.46); tooth = charred(TEETH, seed=159, base=0.6); soul = fire(SOUL, 0.6, 161); gd = charred(GOLD, seed=163, base=0.36, rough=0.3); wet = cloth(WET, 165, 0.42, 4.4)
    near = flesh(HIDE, veins=(SOUL, 7, 0.022, 0.5, 9), seed=151, base=0.42); H = 27; C = [0]
    def rag(p, at, w, L, rx=0, rz=0, ry=0, seed=0):
        """sculk that hangs from her like wet cloth"""
        n = f'rag{C[0]}'; C[0] += 1; r.bone(n, p, at, (rx, ry, rz)); r.box(n, rags(wet, L, at[1], 200 + C[0] + seed, 2.0, 0.45), (at[0] - w / 2, at[1] - L, at[2] - 0.3), (w, L, 0.6)); return n
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, H, 6))
    # behind she is small: what was once a body is dragged along
    r.c('body', hd, (0, H + 1, 11), (17, 14, 14)); r.c('body', bare, (0, H - 6, 10), (12, 6, 13)); r.c('body', hd, (0, H + 8, 9), (14, 6, 12))
    r.bone('chest', 'body', (0, H + 3, 4)); r.c('chest', hd, (0, H + 21, -5), (34, 11, 20)); r.c('chest', hd, (0, H + 26.6, -3), (26, 5, 15)); r.c('chest', hd, (0, H + 10, 3), (24, 20, 9)); r.c('chest', bare, (0, H - 1, -1), (18, 5, 15))
    for sd in (-1, 1): r.c('chest', near, (sd * 14, H + 9, -4.6), (5, 17, 13))
    r.c('chest', dark, (0, H + 8, -1.6), (24, 17, 1.4)); r.c('chest', dark, (0, H + 16.6, -5), (23, 1.2, 10)); r.c('chest', dark, (0, H + 0.4, -5), (23, 1, 10))
    # her heart is a light, and before it her children sleep, upside down and folded
    def lamp(f):
        """brightest in the middle, and nothing at its border"""
        d = np.hypot(f.x / 12, (f.y - (H + 8.6)) / 9); t = np.clip(1.02 - 0.86 * d + 0.12 * (noise(f.p, 3.2, 161) - 0.5), 0, 0.99); rgb, _, _ = tone(f, t, SOUL, steps=12, ao=0); a = np.full(t.shape, 255.0); return rgb, a, (rgb, np.clip(1.25 - d, 0, 1) * 255)
    r.bone('heart', 'chest', (0, H + 15, -6)); r.box('heart', lamp, (-11.5, H + 0.6, -4), (23, 16, 1), tag='heart'); r.c('heart', soul, (0, H + 8.6, -5), (6, 6, 2.4), tag='heart')
    for k, (x, y, q) in enumerate(((-7, H + 14, 0.72), (0.3, H + 15.6, 0.86), (7.2, H + 13.6, 0.66))):
        r.box('heart', dark, (x - 0.3, y - 1, -8.7), (0.6, H + 17 - y + 1, 0.6)); n = r.bone(f'child{k}', 'heart', (x, y, -8.4), (0, 0, (k - 1) * -4)); r.box(n, dark, (x - 0.5 * q, y - 3 * q, -8.9), (1 * q, 3.4 * q, 1)); r.box(n, dark, (x - 1.7 * q, y - 8 * q, -9.4), (3.4 * q, 5.4 * q, 2)); r.box(n, dark, (x - 1.4 * q, y - 10.8 * q, -9.6), (2.8 * q, 3 * q, 2.4))
        for sd in (-1, 1): r.tilt(n, dark, (x + sd * 1.2 * q, y - 9.4 * q, -8.6), (0, 0, sd * 128), (-0.5, 0, -0.4), (1, 2.8 * q, 0.8)); r.box(n, dark, (x + sd * 1.9 * q - 0.5, y - 7.6 * q, -9.8), (1, 4.2 * q, 1.4))
    # ribs like the bars of a gate: they stand forward and bend towards each other
    for n, sd in (('r_ribs', -1), ('l_ribs', 1)):
        r.bone(n, 'chest', (sd * 14, H + 9, -10))
        for i in range(6):
            y = H + 16 - i * 3; q = (0.8, 0.95, 1, 1, 0.92, 0.78)[i]; a = r.tilt(n, bone, (sd * 14.6, y, -10.4), ((2 - i) * 3.4, sd * -14, 0), (-1.2, -1.1, -7 * q), (2.4, 2.2, 7.6 * q)); b = r.tilt(a, bone, (sd * 14.6, y, -10.4 - 6.6 * q), (0, sd * 56, 0), (-1, -0.95, -7 * q), (2, 1.9, 7.6 * q)); r.tilt(b, tooth, (sd * 14.6, y, -10.4 - 13.2 * q), (0, sd * 26, 0), (-0.7, -0.7, -5 * q), (1.4, 1.4, 5.6 * q))
    # stones on her back, and between them the empty cradles
    for i, (z, y, L, rx) in enumerate(((-9, H + 28, 8, 8), (-4.4, H + 28.6, 12, 16), (0.6, H + 28, 13, 26), (5, H + 21, 11, 40), (9.4, H + 11, 9, 46), (14, H + 9.6, 7, 52))): p = 'chest' if i < 4 else 'body'; k = r.tilt(p, bone, (0, y - 1, z), (rx, 0, (i % 2 - 0.5) * 7), (-2, 0, -1.6), (4, L * 0.7, 3.2)); r.tilt(k, bone, (0, y - 1 + L * 0.64, z), (-10, 0, 0), (-1.3, 0, -1.1), (2.6, L * 0.44, 2.2))
    for sd in (-1, 1):
        for z, y, w, p in ((-2, H + 28, 7, 'chest'), (10, H + 10, 6, 'body')):
            k = r.tilt(p, bone, (sd * 8, y, z), (0, 0, sd * 24), (-w / 2, 0, -w / 2), (w, 1.4, w), name=f'cradle{sd}{z}'); r.tilt(k, dark, (sd * 8, y + 1, z), (0, 0, 0), (-w / 2 + 1, 0, -w / 2 + 1), (w - 2, 0.6, w - 2))
            for a in range(0, 360, 60): r.tilt(k, bone, (sd * 8 + math.sin(math.radians(a)) * w * 0.46, y + 0.6, z + math.cos(math.radians(a)) * w * 0.46), (14 * math.cos(math.radians(a)), 0, 14 * math.sin(math.radians(a))), (-0.55, 0, -0.55), (1.1, 4, 1.1))
    # a head that hangs low before her shoulders: a slab without a face, and a jaw that is too long
    r.bone('neck', 'chest', (0, H + 20, -13), (16, 0, 0)); r.c('neck', hd, (0, H + 19, -17), (15, 13, 11)); r.bone('head', 'neck', (0, H + 19, -21), (-10, 0, 0)); hy, hz = H + 19, -21
    r.c('head', hd, (0, hy + 2, hz - 6), (17, 11, 13)); r.c('head', pale, (0, hy + 5.6, hz - 11), (15, 6, 9)); r.c('head', pale, (0, hy + 2.4, hz - 17), (12, 6, 7)); r.c('head', pale, (0, hy + 8.4, hz - 8), (9, 2.2, 11)); r.c('head', dark, (0, hy - 2, hz - 11), (12, 2.4, 19)); r.c('head', bare, (0, hy + 1, hz - 9), (15.6, 5, 11))
    r.bone('jaw', 'head', (0, hy - 2, hz - 2)); r.c('jaw', bare, (0, hy - 6, hz - 9), (14, 4.6, 16)); r.c('jaw', pale, (0, hy - 6.4, hz - 18.6), (10.6, 4, 6)); r.c('jaw', dark, (0, hy - 3.6, hz - 11), (10, 0.8, 18))
    for i in range(8):
        for sd in (-1, 1): L = (5.4, 3.6, 4.8, 3.2, 4.2, 3, 3.6, 2.6)[i]; w = 4.6 if i < 3 else 5.8; r.box('head', tooth, (sd * w - 0.7, hy - 0.6 - L, hz - 20 + i * 2.2), (1.4, L, 1.4)); r.box('jaw', tooth, (sd * (w - 0.3) - 0.6, hy - 4.2, hz - 20.4 + i * 2.2), (1.2, L * 0.8, 1.2))
    for i in range(4): q = (i - 1.5) * 2.5; r.box('head', tooth, (q - 0.8, hy - 5.8 + (i % 2), hz - 20.8), (1.6, 5.4, 1.4)); r.box('jaw', tooth, (q + 0.4, hy - 4.6, hz - 21.4), (1.4, 4, 1.3))
    for i, (x, z, L, q) in enumerate(((-6.4, -8, 13, -34), (-4, -15, 8, -14), (0, -19, 5, 0), (4, -15, 8, 14), (6.4, -8, 13, 34))): rag('jaw', (x, hy - 7.6, hz + z), 4, L, 6, i * 1.5 - 3, q)
    # the crown: ears, one behind the other
    for n, sd in (('r_crown', -1), ('l_crown', 1)):
        r.bone(n, 'head', (sd * 6.8, hy + 6, hz - 4), (0, sd * 16, 0)); X, YY, Z = sd * 6.8, hy + 6, hz - 4
        for k, (rx, rz, w, h, dz) in enumerate(((-6, 8, 13, 27, 3.4), (-10, 38, 14, 30, 0.6), (-4, 68, 12, 25, -2), (8, 96, 9, 17, -4))):
            e = r.bone(f'{n}{k}', n, (X, YY, Z + dz), (rx, sd * (10 + 8 * k), sd * rz)); r.box(e, ear(X, YY - 1.6, sd, w, h, 171 + k, OLD, 0.3), (X - (2.4 if sd > 0 else w + 0.4), YY - 1.6, Z + dz), (w + 2.8, h, 0)); r.tilt(e, pale, (X, YY - 2, Z + dz), (0, 0, sd * 12), (-1.7, 0, -1.4), (3.4, 6, 2.8)); r.tilt(e, pale, (X, YY - 1.6, Z + dz), (0, 0, sd * -6), (-0.8, 4, -0.7), (1.6, h * 0.62, 1.4))
    # arms like the pillars of a bridge, on which she walks
    for n, sd in SIDES:
        x = sd * 20; a = r.bone(f'{n}_arm', 'chest', (sd * 16, H + 23, -6), (4, 0, sd * -5)); r.c(a, hd, (x, H + 20, -6), (14, 15, 15)); r.c(a, bone, (x + sd * 5.6, H + 25, -6), (6, 8, 12)); r.c(a, bare, (x, H + 6, -6), (10, 16, 11))
        for q in range(3): r.tilt(a, bone, (x + sd * 6, H + 25 - q * 5, -8 + q * 3), (0, 0, sd * (46 + q * 20)), (-1.2, 0, -1.2), (2.4, 7 - q, 2.4))
        rag(a, (x, H + 13, -12), 9, 20, -4, 0, 0); rag(a, (x + sd * 6.4, H + 14, -5), 10, 24, 0, sd * -4, sd * 90); rag(a, (x, H + 14, 1.6), 10, 22, 6)
        f = r.bone(f'{n}_fore', a, (x, H - 1, -6), (-10, 0, sd * 4)); r.c(f, hd, (x, H - 9, -6), (13, 17, 13.4)); r.c(f, bone, (x + sd * 0.6, H - 8, -12.8), (8, 13, 2)); r.c(f, pale, (x, H - 19, -6), (9, 6, 9.4)); rag(f, (x - sd * 1, H - 1.6, 1.4), 11, 17, 5)
        h = r.bone(f'{n}_hand', f, (x, 5.6, -6), (6, 0, 0)); r.c(h, pale, (x, 4.2, -7.4), (13, 6.4, 11))
        for i in range(4): q = r.tilt(h, pale, (x + (i - 1.5) * 3.5, 5.4, -12), (-6, (1.5 - i) * 8, 0), (-1.6, -2, -7), (3.2, 3.6, 7.6)); q2 = r.tilt(q, pale, (x + (i - 1.5) * 3.5, 5.2, -18.6), (24, 0, 0), (-1.3, -1.7, -6), (2.6, 3, 6.6)); r.tilt(q2, tooth, (x + (i - 1.5) * 3.5, 4.8, -24.2), (4, 0, 0), (-0.8, -1.2, -5), (1.6, 2, 5.4))
        r.tilt(h, pale, (x - sd * 5.6, 4.4, -7), (4, sd * 54, 0), (-1.5, -1.8, -7), (3, 3.4, 7.4))
        lx = sd * 7.4; g = r.bone(f'{n}_leg', 'body', (lx, H - 3, 15), (-18, 0, sd * -4)); r.c(g, hd, (lx, H - 7, 15), (8, 13, 10)); s = r.bone(f'{n}_shin', g, (lx, H - 13, 16), (36, 0, 0)); r.c(s, bare, (lx, H - 18.4, 16), (6, 12, 6.6)); ft = r.bone(f'{n}_foot', s, (lx, 4, 16.4), (-18, 0, 0)); r.c(ft, pale, (lx, 2, 14.6), (8, 4, 9))
        for i in range(3): r.tilt(ft, tooth, (lx + (i - 1) * 2.6, 1.2, 10.6), (4, (1 - i) * 10, 0), (-0.8, -0.9, -4), (1.6, 1.8, 4.4))
    # what she drags behind her: a cloak of the same wet stuff, and the bell of the city at its end
    t, end = snake(r, 'body', hd, (0, H + 1, 17), 6, 8, 9, 3, 'tail', (-12, 0, 0), (5, 0, 0)); r.c('tail6', gd, (end[0], end[1] - 0.4, end[2] + 1.6), (6.4, 6.4, 5)); r.c('tail6', gd, (end[0], end[1] - 0.4, end[2] + 4.6), (8, 8, 2)); r.c('tail6', dark, (end[0], end[1] - 0.4, end[2] + 5.4), (6, 6, 1)); r.c('tail6', bone, (end[0], end[1] - 0.4, end[2] + 5.8), (1.6, 1.6, 3))
    for i in range(5):
        for sd in (-1, 1): z = 20 + i * 8; rag(f'tail{i + 1}', (sd * (4.2 - i * 0.5), H + 1, z), 9, 15 - i, 0, sd * -10, 90)
    for sd in (-1, 1): rag('chest', (sd * 9, H + 20, 7.4), 11, 27, 10, sd * -3); rag('body', (sd * 8.8, H + 6, 10), 13, 21, 0, sd * -5, 90)
    # her ribs turn on their own hinge: what was written as a turn to the side is one round the vertical
    RIBS = ('r_ribs', 'l_ribs')

    # ---------------------------------------------------------------- moves
    T = lambda a, b, c: {n: ((a, b, 0), -0.09 * i, (c, 0, 0)) for i, n in enumerate(t)}
    r.wave('idle', 96, {'chest.s': ((0.012, 0.016, 0.01), 0), 'heart': ((5, 0, 4), 0.1), 'heart.s': ((0.05, 0.05, 0.05), 0, (0, 0, 0), 2), 'neck': ((2, 7, 0), 0.1), 'head': ((3, 8, 3), 0.3), 'r_crown': ((3, 5, 4), 0, (0, 0, 0), 2), 'l_crown': ((3, -5, -4), 0.3, (0, 0, 0), 2), 'body.p': ((0, 0.5, 0), 0.2), 'r_ribs': ((0, 0, -3), 0), 'l_ribs': ((0, 0, 3), 0), **T(1.6, 6, 0)})
    w = {'body.p': ((0, 1, 0), 0.1, (0, 0, 0), 2), 'body': ((0, 3, 3), 0), 'chest': ((2, -4, -3), 0.05), 'neck': ((3, 0, 0), 0.2, (4, 0, 0), 2), 'head': ((3, 3, 0), 0.4, (0, 0, 0), 2), 'heart': ((12, 0, 7), 0.2, (0, 0, 0), 2), **T(3, 8, 0)}
    for n, ph in (('r_arm', 0), ('l_leg', 0.1), ('l_arm', 0.5), ('r_leg', 0.6)): w[n] = ((-24, 0, 0), ph)
    for n, ph in (('r', 0), ('l', 0.5)): w[f'{n}_fore'] = ((-22, 0, 0), ph + 0.2, (-14, 0, 0)); w[f'{n}_hand'] = ((18, 0, 0), ph + 0.3, (6, 0, 0)); w[f'{n}_shin'] = ((-22, 0, 0), ph + 0.8, (12, 0, 0))
    r.wave('walk', 44, w); F = lambda L, *q: ' / '.join(q + (f'{L} 0,0,0',))
    # one hand from the side: 18
    r.anim('swipe', 40, {'body': F(40, '11 -6,14,-6 o', '18 6,-16,6 i', '25 5,-14,5'), 'chest': F(40, '11 -8,16,-8 o', '18 8,-20,8 i', '25 6,-18,6'), 'r_arm': F(40, '11 -76,0,52 o', '18 -58,0,-46 i', '25 -46,0,-42'), 'r_fore': F(40, '11 -36,0,0 o', '18 8,0,0 i', '25 4,0,0'), 'r_hand': F(40, '11 -30,0,0', '18 24,0,0 i', '25 20,0,0'), 'l_arm': F(40, '11 8,0,-6', '18 -10,0,-4', '25 -8,0,-4'), 'head': F(40, '11 0,-22,0', '18 6,24,0'), 'jaw': F(40, '11 10,0,0', '18 30,0,0', '25 20,0,0'), 'heart': F(40, '11 0,0,-20', '18 0,0,30 i', '28 0,0,-16')})
    sw = lambda b: {'r_': 'l_', 'l_': 'r_'}.get(b[:2], b[:2]) + b[2:]; r.anims['swipe2'] = {**r.anims['swipe'], 'bones': {sw(b): {c: [[f[0], f[1], -f[2], -f[3], f[4]] if c == 'r' else f for f in fr] for c, fr in ch.items()} for b, ch in r.anims['swipe']['bones'].items()}}
    # she rises and falls with both: 26
    r.anim('slam', 58, {'body': F(58, '15 -34,0,0 o', '20 -38,0,0', '26 12,0,0 i', '38 9,0,0'), 'body.p': F(58, '15 0,4,8 o', '20 0,5,8', '26 0,-3,-2 i', '38 0,-3,-2'), 'chest': F(58, '15 -16,0,0', '26 12,0,0 i', '38 10,0,0'), **{f'{n}_arm': F(58, f'15 -96,0,{q * 20} o', f'20 -104,0,{q * 22}', '26 -26,0,0 i', '38 -24,0,0') for n, q in (('r', 1), ('l', -1))}, **{f'{n}_fore': F(58, '15 -30,0,0', '26 -6,0,0 i', '38 -6,0,0') for n in 'rl'}, **{f'{n}_leg': F(58, '15 34,0,0 o', '20 38,0,0', '26 -8,0,0 i', '38 -8,0,0') for n in 'rl'}, 'neck': F(58, '15 -14,0,0', '26 24,0,0 i', '38 20,0,0'), 'jaw': F(58, '15 40,0,0', '26 0,0,0 i'), 'tail1': F(58, '15 40,0,0', '26 -6,0,0'), 'r_ribs': F(58, '15 0,0,-34', '24 0,0,-34', '28 0,0,0'), 'l_ribs': F(58, '15 0,0,34', '24 0,0,34', '28 0,0,0'), 'heart': F(58, '15 40,0,0', '26 -40,0,0 i', '34 24,0,0', '42 -12,0,0')})
    # her chest opens, the bell swells, and what it says goes straight ahead: 34 to 46
    r.anim('boom', 66, {'body': F(66, '14 -26,0,0 o', '30 -30,0,0', '34 -18,0,0 i', '46 -18,0,0'), 'body.p': F(66, '14 0,3,4 o', '30 0,3,5', '34 0,2,-3 i', '46 0,2,-2'), **{f'{n}_leg': F(66, '14 26,0,0 o', '30 30,0,0', '34 18,0,0', '46 18,0,0') for n in 'rl'}, 'r_arm': F(66, '14 -30,0,44 o', '30 -34,0,50', '34 6,0,60 i', '46 4,0,56'), 'l_arm': F(66, '14 -30,0,-44 o', '30 -34,0,-50', '34 6,0,-60 i', '46 4,0,-56'), 'r_fore': F(66, '14 -30,0,0', '46 -20,0,0'), 'l_fore': F(66, '14 -30,0,0', '46 -20,0,0'), 'r_ribs': F(66, '16 0,-20,-70 o', '30 0,-22,-76', '46 0,-22,-80'), 'l_ribs': F(66, '16 0,20,70 o', '30 0,22,76', '46 0,22,80'), 'heart': F(66, '14 -40,0,0', '30 -60,0,0', '46 -56,0,0'), 'heart.s': '0 1 / 14 1.15 / 20 1.05 / 26 1.3 / 32 1.1 / 34 1.6 i / 46 1.4 / 66 1', 'heart.p': F(66, '14 0,0,-1', '34 0,1,-4 i', '46 0,1,-3'), 'neck': F(66, '14 -26,0,0', '30 -34,0,0', '34 -40,0,0', '46 -40,0,0'), 'jaw': F(66, '30 10,0,0', '34 44,0,0 i', '46 44,0,0'), 'r_crown': F(66, '14 0,20,20', '34 0,-24,-24 i', '46 0,-20,-20'), 'l_crown': F(66, '14 0,-20,-20', '34 0,24,24 i', '46 0,20,20')})
    # a cry that shakes the vault: 20 to 52
    r.anim('scream', 70, {'body': F(70, '10 6,0,0', '18 -16,0,0 o', '52 -14,0,0'), 'body.p': F(70, '10 0,-3,2', '18 0,1,0 o', '52 0,1,0'), 'neck': F(70, '10 30,0,0', '18 -30,0,0 o', '52 -28,0,0'), 'head': F(70, '10 20,0,0', '18 -24,0,0 o', '26 -20,14,8', '34 -24,-14,-8', '42 -20,14,8', '52 -22,0,0'), 'jaw': F(70, '10 0,0,0', '18 58,0,0 o', '26 50,0,0', '34 60,0,0', '42 50,0,0', '52 56,0,0'), 'r_crown': F(70, '10 0,30,26', '18 0,-30,-26 o', '24 0,-22,-18', '30 0,-32,-28', '36 0,-22,-18', '44 0,-32,-28', '52 0,-26,-20'), 'l_crown': F(70, '10 0,-30,-26', '18 0,30,26 o', '24 0,22,18', '30 0,32,28', '36 0,22,18', '44 0,32,28', '52 0,26,20'), **{f'{n}_leg': F(70, '18 16,0,0', '52 14,0,0') for n in 'rl'}, **{f'{n}_arm': F(70, '10 -10,0,0', '18 14,0,0', '52 14,0,0') for n in 'rl'}, 'heart': F(70, '18 0,0,30', '26 0,0,-30', '34 0,0,30', '42 0,0,-30', '52 0,0,14')})
    # she holds still, and listens: 20 to 80
    r.anim('hush', 96, {'body.p': F(96, '16 0,-4,1', '84 0,-4,1'), 'neck': F(96, '16 10,0,0', '30 6,26,0', '52 6,-26,0', '72 8,10,0', '84 8,0,0'), 'head': F(96, '16 10,0,0', '30 4,18,16', '52 4,-18,-16', '72 6,6,8', '84 6,0,0'), 'r_crown': F(96, '16 0,-34,-30 o', '40 0,-30,-24', '64 0,-36,-32', '84 0,-34,-30'), 'l_crown': F(96, '16 0,34,30 o', '40 0,30,24', '64 0,36,32', '84 0,34,30'), 'r_hand': F(96, '20 -14,0,0', '84 -14,0,0'), 'r_ribs': F(96, '16 0,0,10', '84 0,0,10'), 'l_ribs': F(96, '16 0,0,-10', '84 0,0,-10'), 'heart.s': '0 1 / 16 0.8 / 84 0.8 / 96 1', **{n: F(96, '16 -3,0,0', '84 -3,0,0') for n in t}, **{f'{n}_arm': F(96, '16 -12,0,0', '84 -12,0,0') for n in 'rl'}, **{f'{n}_fore': F(96, '16 -16,0,0', '84 -16,0,0') for n in 'rl'}})
    # lowers her head (18) and runs until 50
    st = {'r': [], 'l': []}
    for k in range(18, 51, 4):
        for n, q in (('r', 1), ('l', -1)): st[n].append((k, q * (1 if (k // 4) % 2 else -1)))
    r.anim('charge', 66, {'body': F(66, '16 -8,0,0 o', '20 8,0,0', '50 8,0,0', '54 -16,0,0 o'), 'body.p': F(66, '16 0,-2,6 o', '20 0,0,-2', '50 0,0,-2'), 'neck': F(66, '16 34,0,0 o', '50 30,0,0', '54 -20,0,0 o'), 'head': F(66, '16 20,0,0', '50 18,0,0', '54 -10,0,0'), 'jaw': F(66, '16 30,0,0', '50 40,0,0', '53 0,0,0'), **{f'{n}_arm': F(66, *(f'{k} {-34 * q},0,0' for k, q in st[n])) for n in 'rl'}, **{f'{n}_leg': F(66, *(f'{k} {34 * q},0,0' for k, q in st[n])) for n in 'rl'}, **{f'{n}_fore': F(66, *(f'{k} {-30 if q > 0 else 0},0,0' for k, q in st[n])) for n in 'rl'}, 'r_crown': F(66, '16 0,34,20', '50 0,34,20'), 'l_crown': F(66, '16 0,-34,-20', '50 0,-34,-20')})
    # rings the bell of her tail to call: 22
    r.anim('call', 50, {'tail1': F(50, '12 50,0,0 o', '18 56,0,0', '22 0,0,0 i', '28 20,0,0'), 'tail2': F(50, '12 30,0,0', '22 -10,0,0 i'), 'tail3': F(50, '12 30,0,0', '22 -14,0,0 i'), 'tail4': F(50, '12 20,0,0', '22 -10,0,0 i'), 'neck': F(50, '12 -20,0,0', '40 -24,0,0'), 'head': F(50, '12 -20,0,0', '40 -20,0,0'), 'jaw': F(50, '20 10,0,0', '24 36,0,0 o', '40 30,0,0'), 'body': F(50, '14 -6,0,0', '22 4,0,0')})
    lie = {'body.p': (0, -17, 0), 'r_arm': (-44, 0, 12), 'l_arm': (-50, 0, -12), 'r_fore': (2, 0, 0), 'l_fore': (-4, 0, 0), 'r_hand': (42, 0, 0), 'l_hand': (54, 0, 0), 'r_leg': (-46, 0, 14), 'l_leg': (-46, 0, -14), 'r_shin': (74, 0, 0), 'l_shin': (74, 0, 0), 'r_foot': (-12, 0, 0), 'l_foot': (-12, 0, 0), 'neck': (38, 24, 0), 'head': (14, 20, 10), 'r_crown': (0, 40, 30), 'l_crown': (0, -40, -30), 'tail1': (-4, 24, 0), 'tail2': (0, 26, 0), 'tail3': (0, 28, 0), 'tail4': (0, 28, 0), 'tail5': (0, 26, 0), 'tail6': (0, 20, 0), 'r_ribs': (0, 0, 14), 'l_ribs': (0, 0, -14)}
    v3 = lambda v: ','.join(f'{q:g}' for q in v)
    r.anim('sleep', 120, {**{k: f'0 {v3(v)} / 120 {v3(v)}' for k, v in lie.items()}, 'chest.s': '0 1,1,1 / 60 1.03,1.05,1.02 / 120 1,1,1', 'heart.s': '0 0.8 / 10 0.9 / 20 0.8 / 60 0.8 / 70 0.9 / 80 0.8 / 120 0.8'}, loop=True)
    r.anim('wake', 70, {**{k: f'0 {v3(v)} / 16 {v3(v)} / 40 0,0,0' for k, v in lie.items() if k not in ('neck', 'head', 'r_crown', 'l_crown')}, 'neck': f'0 {v3(lie["neck"])} / 10 {v3(lie["neck"])} / 26 10,0,0 / 40 -30,0,0 / 58 -28,0,0 / 70 0,0,0', 'head': f'0 {v3(lie["head"])} / 14 10,-20,-10 / 26 10,20,10 / 42 -26,0,0 / 50 -20,10,0 / 58 -24,-10,0 / 70 0,0,0', 'jaw': '38 0,0,0 / 44 58,0,0 o / 58 54,0,0 / 70 0,0,0', 'r_crown': f'0 {v3(lie["r_crown"])} / 20 0,-20,-16 / 34 0,20,10 / 44 0,-32,-28 o / 58 0,-28,-24 / 70 0,0,0', 'l_crown': f'0 {v3(lie["l_crown"])} / 20 0,20,16 / 34 0,-20,-10 / 44 0,32,28 o / 58 0,28,24 / 70 0,0,0'})
    r.anim('phase', 74, {'body.p': '16 0,-10,0 / 30 0,-11,0 / 40 0,4,3 o / 60 0,3,3 / 74 0,0,0', 'body': '16 8,0,0 / 30 10,0,0 / 40 -30,0,0 o / 60 -26,0,0 / 74 0,0,0', **{f'{n}_leg': '16 -26,0,0 / 30 -28,0,0 / 40 30,0,0 o / 60 26,0,0 / 74 0,0,0' for n in 'rl'}, **{f'{n}_shin': '16 44,0,0 / 30 46,0,0 / 40 0,0,0 / 74 0,0,0' for n in 'rl'}, 'r_arm': '16 -40,0,0 / 30 -42,0,0 / 40 -20,0,64 o / 60 -20,0,60 / 74 0,0,0', 'l_arm': '16 -40,0,0 / 30 -42,0,0 / 40 -20,0,-64 o / 60 -20,0,-60 / 74 0,0,0', 'neck': '16 40,0,0 / 30 44,0,0 / 40 -30,0,0 o / 60 -28,0,0 / 74 0,0,0', 'jaw': '30 0,0,0 / 40 60,0,0 o / 60 56,0,0 / 74 0,0,0', 'r_ribs': '30 0,0,10 / 40 0,-20,-80 o / 60 0,-20,-76 / 74 0,0,0', 'l_ribs': '30 0,0,-10 / 40 0,20,80 o / 60 0,20,76 / 74 0,0,0', 'heart.s': '30 0.7 / 40 1.5 o / 46 1.2 / 52 1.5 / 58 1.2 / 74 1', 'r_crown': '30 0,30,20 / 40 0,-34,-30 o / 60 0,-30,-26 / 74 0,0,0', 'l_crown': '30 0,-30,-20 / 40 0,34,30 o / 60 0,30,26 / 74 0,0,0'})
    r.anim('stun', 80, {'body.p': '8 0,-12,0 i / 80 0,-12,0', 'body': '5 -10,0,6 o / 8 4,0,-6 i / 40 4,0,-3 / 80 4,0,-6', 'r_arm': '8 -56,0,24', 'l_arm': '8 -40,0,-34', 'r_fore': '8 -20,0,0', 'l_fore': '8 -40,0,0', 'r_leg': '8 -40,0,10', 'l_leg': '8 -36,0,-12', 'r_shin': '8 60,0,0', 'l_shin': '8 56,0,0', 'neck': '8 34,0,10 / 40 30,12,-6 / 80 34,0,10', 'head': '8 20,0,12 / 40 16,0,-12 / 80 20,0,12', 'jaw': '8 26,0,0', 'r_ribs': '8 0,-14,-64 o', 'l_ribs': '8 0,14,64 o', 'heart.s': '8 1.3 / 16 1.1 / 24 1.3 / 32 1.1 / 40 1.3 / 48 1.1 / 56 1.3 / 64 1.1 / 72 1.3', 'r_crown': '8 0,30,34', 'l_crown': '8 0,-30,-34'}, hold=True)
    r.anim('death', 96, {'body.p': '14 0,3,2 o / 30 0,-6,0 / 46 0,-15,0 i / 96 0,-17,0', 'body': '14 -26,0,0 o / 30 -6,0,8 / 46 0,0,-12 i / 96 0,0,-14', 'neck': '14 -40,0,0 / 30 -20,20,0 / 50 40,0,-10 i / 96 44,10,-14', 'head': '14 -20,0,0 / 22 -16,14,0 / 30 -16,-14,0 / 50 20,0,-10 i', 'jaw': '14 60,0,0 / 34 50,0,0 / 60 14,0,0', 'r_arm': '14 -30,0,50 / 30 -60,0,20 / 46 -76,0,24 i', 'l_arm': '14 -30,0,-50 / 30 -50,0,-20 / 46 -66,0,-34 i', 'r_hand': '46 60,0,0', 'l_hand': '46 60,0,0', 'r_leg': '14 26,0,0 / 46 -46,0,14 i', 'l_leg': '14 26,0,0 / 46 -46,0,-14 i', 'r_shin': '46 74,0,0', 'l_shin': '46 74,0,0', 'r_ribs': '14 0,-20,-80 o / 60 0,-20,-70', 'l_ribs': '14 0,20,80 o / 60 0,20,70', 'heart.s': '14 1.5 / 24 1.1 / 34 1.4 / 48 1 / 62 1.2 / 78 0.9 / 96 0.6', 'r_crown': '14 0,-34,-30 / 50 0,40,40', 'l_crown': '14 0,34,30 / 50 0,-40,-40', **{n: '46 0,14,0' for n in t}}, hold=True)
    for m in r.anims.values():
        # the light does not swing as a bell would
        for f in m['bones'].get('heart', {}).get('r', ()): f[1:4] = [q * 0.1 for q in f[1:4]]
        for f in m['bones'].get('heart', {}).get('s', ()): f[1:4] = [1 + (q - 1) * 0.14 for q in f[1:4]]
        m['bones'].get('heart', {}).pop('p', None)
        for b in RIBS:
            for f in m['bones'].get(b, {}).get('r', ()): f[1:4] = [0.0, -f[3], 0.0]
    for name, L, much in (('idle', 96, 1), ('walk', 44, 3), ('sleep', 120, 0.6)):
        m = r.anims[name]
        for i in range(C[0]): m['bones'][f'rag{i}'] = {'r': [[L * q / 8, much * 1.6 * math.sin(math.tau * (q / 8 + 0.17 * i)) + (4 if name == 'walk' else 0), 0.0, much * 0.9 * math.sin(math.tau * (q / 8 + 0.29 * i)), 'c'] for q in range(9)]}
        for i in range(3): m['bones'][f'child{i}'] = {'r': [[L * q / 8, much * 1.5 * math.sin(math.tau * (q / 8 + 0.3 * i)), 0.0, much * 2 * math.sin(math.tau * (q / 8 + 0.21 * i)), 'c'] for q in range(9)]}
    return r
