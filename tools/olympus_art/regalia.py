"""What the players hold and wear. Weapons point to the front (-z) with the hand at the origin; clothes hang from the bones of a player,
in bones whose first letter says the piece: h helmet, c chestplate, l leggings, b boots, w worn relic."""
from missiles import *
from creatures import ALL
GOLDB = metal(ramp('6e3a10 a8641a d89a34 f4c858 fbe89a fffbe0 ffffff'), 0.5); DARK = metal(DARKSTEEL, 0.5); SOULM = light(ramp('0c6a6c 1eaaa0 3fe0d0 a0fff0 f0fffc'))


def weapon(name): r = Rig(name); r.bone('root', None, (0, 0, 0)); return r


@creature
def held_labrys(): r = weapon('held_labrys'); labrys(r, 'root', (0, 0, 4), 0.72, L=36, edge=metal(SILVER, 0.7)); return r


@creature
def held_chimera():
    r = weapon('held_chimera'); m = scales(ramp('200806 4a120a 7e2410 b84818 e08030 f8c060'), 3, 3); r.box('root', wood(), (-0.8, -0.8, -10), (1.6, 1.6, 22)); r.box('root', metal(GOLD), (-1.2, -1.2, 11), (2.4, 2.4, 2)); r.box('root', metal(GOLD), (-1.4, -1.4, -11), (2.8, 2.8, 2.4))
    f = fur(ramp('4a1c08 7e3410 b45a1c d88a34 f0b860'), 0.55); r.box('root', f, (-2.6, -2.4, -16), (5.2, 5.2, 5.4)); r.box('root', f, (-1.6, -2.2, -18.4), (3.2, 2.6, 2.6)); r.box('root', hair(ramp('5c1408 8e2a0e c04c18 e87a28 ffb048')), (-3.6, -3.4, -14.4), (7.2, 7.4, 3)); r.decal(r.boxes[-3], 'n', 0, 1, ['e...e'], {'e': 'ffd84a*'})
    for sd in (-1, 1): r.tilt('root', horn(), (sd * 2, 3, -13), (30, sd * 14, 0), (-0.6, 0, -0.6), (1.2, 5, 1.2))
    p = 'root'; q = (0, 0, 8)
    for i in range(4): n = r.bone(f'snake{i}', p, q, (0, 0, 40 if i % 2 else -34)); r.box(n, scales(ramp('0c2410 1c4a1c 3a7a2a 6cae3c b0dc68'), 2, 2), (q[0] - 0.6, q[1], q[2] - 0.6), (1.2, 3.4, 1.2)); q = (q[0], q[1] + 3.2, q[2]); p = n
    serpent_head(r, p, q, 0.6, scales(ramp('0c2410 1c4a1c 3a7a2a 6cae3c b0dc68'), 2, 2)); r.box('root', flame(), (-1.4, -1.2, -21.4), (2.8, 2.4, 3)); return r


@creature
def held_medusa():
    r = weapon('held_medusa'); sk = skin(ramp('2c4a2c 4a7040 72985a a0c07c d0e0a8'), 0.55); g = scales(ramp('0c2a14 1c4e22 367c34 62ac4a a8d874'), 2, 2); a = r.box('root', sk, (-3.4, -9, -3.4), (6.8, 7.4, 6.8)); W, H, _ = a['size']; r.box('root', sk, (-2.6, -10.4, -3), (5.2, 1.6, 5))
    r.decal(a, 'n', 0, 1, ['bb...bb', 'ee...ee', 'kk.d.kk', '...d...', '.rrrrr.', '..kkk..'], {'b': '1c4e22', 'e': 'f0ff7a*', 'k': '20301a', 'd': '4a7040', 'r': '8a2a2a'}); r.box('root', skin(ramp('4a0a0a 7a1414 a82020')), (-1.6, -11.4, -1.6), (3.2, 1, 3.2))
    for i, (x, z, rx, rz) in enumerate(((-2.6, -2.4, -30, 24), (0, -2.8, -44, 0), (2.6, -2.4, -30, -24), (-3, 0.4, 0, 46), (3, 0.4, 0, -46), (-1.6, 2.6, 34, 14), (1.6, 2.6, 34, -14), (0, 0, 0, 6))):
        n = r.bone(f's{i}a', 'root', (x, -1.8, z), (-rx, 0, -rz)); r.box(n, g, (x - 0.8, -1.8, z - 0.8), (1.6, 3.4, 1.6)); m = r.bone(f's{i}b', n, (x, 1.4, z), (rx * 0.9 - 20, 0, rz * 0.8)); r.box(m, g, (x - 0.65, 1.4, z - 0.65), (1.3, 3, 1.3)); serpent_head(r, m, (x, 4.4, z), 0.62, g, r0=(10, 0, 0))
    r.box('root', g, (-1, -1.6, -1), (2, 2.4, 2)); return r


@creature
def held_spindle():
    r = weapon('held_spindle'); w = web(255); v = light(ramp('5a2288 8238b2 b88cf0 f6eeff')); r.box('root', chitin(BLACK, base=0.5), (-0.7, -0.7, -9), (1.4, 1.4, 17))
    for i, k in enumerate((2.4, 3.6, 4.4, 4.2, 3, 1.8)): r.box('root', cloth(ramp('6a5a88 9a88b8 c8b8e0 ece4f8 ffffff'), 0.6, wide=1.6), (-k / 2, -k / 2, -9 + i * 1.7), (k, k, 1.7))
    r.box('root', metal(SILVER, 0.7), (-0.5, -0.5, -17), (1, 1, 8)); r.box('root', metal(SILVER, 0.8), (-0.25, -0.25, -19), (0.5, 0.5, 2)); r.box('root', v, (-1.2, -1.2, -10.4), (2.4, 2.4, 1.4))
    for i in range(4): n = r.tilt('root', chitin(BLACK, base=0.5), (0, 0, 3), (0, 0, 45 + i * 90), (-0.4, 0, -0.4), (0.8, 4, 0.8)); r.tilt(n, chitin(BLACK, base=0.6), (0, 4, 3), (-70, 0, 0), (-0.3, 0, -0.3), (0.6, 5, 0.6))
    return r


@creature
def held_hammer():
    r = weapon('held_hammer'); b = metal(BRONZE, 0.44, 0.25, rivets=True, veins=(LAVA, 5, 0.06, 0.45)); r.box('root', wood(), (-0.9, -0.9, -20), (1.8, 1.8, 30)); r.box('root', metal(GOLD), (-1.3, -1.3, 8), (2.6, 2.6, 3)); r.box('root', metal(GOLD), (-1.3, -1.3, -12), (2.6, 2.6, 1.6)); r.box('root', b, (-3.4, -6.4, -22), (6.8, 12.8, 7.6))
    for sd in (-1, 1): r.box('root', metal(GOLD), (-3.9, 4.6 if sd > 0 else -6.2, -22.5), (7.8, 1.6, 8.6)); r.box('root', b, (-2.8, 6.4 if sd > 0 else -9, -21.3), (5.6, 2.6, 6.2)); r.box('root', light(LAVA, 0.7), (-1.6, 9 if sd > 0 else -9.5, -20), (3.2, 0.5, 3.6))
    r.box('root', light(LAVA, 0.75), (-3.7, -1.4, -19.6), (7.4, 2.8, 2.8)); return r


@creature
def held_collar():
    r = weapon('held_collar'); l = cloth(ramp('0c0a12 1c1828 30283e 4a4058 6c6280')); R = 5
    for i in range(8): r.tilt('root', DARK, (0, -3, 0), (0, i * 45, 0), (-2.2, -1.4, -R - 0.6), (4.4, 2.8, 1.2)); r.tilt('root', metal(SILVER, 0.65), (0, -3, 0), (0, i * 45 + 22.5, 0), (-0.6, -0.6, -R - 2.8), (1.2, 1.2, 3))
    p = 'root'
    for i in range(4): r.box('root', DARK, (-0.5 if i % 2 else -1, -7.4 - i * 2.4, -5.8 if i % 2 else -5.3), (1 if i % 2 else 2, 3, 2 if i % 2 else 1))
    r.box('root', SOULM, (-1, -4, -6.6), (2, 2, 1)); return r


@creature
def held_achilles(): r = weapon('held_achilles'); spear(r, 'root', (0, 0, 4), 0.66, L=62, tip=metal(GOLD, 0.62), shaft=wood(ramp('3c2010 66381a 94562a c08040 e4b070')), tassel=hair(BLUE)); return r


@creature
def held_ares():
    r = weapon('held_ares'); b = metal(ramp('16060a 38101a 641c26 9a3034 d05a4c f8b090'), 0.5, veins=(ramp('6a0808 c01414 ff3a2a ffb090'), 4, 0.07, 0.6)); sword(r, 'root', (0, 0, 2), 0.78, L=30, blade=b, hilt=metal(BRONZE, 0.45), w=4.4); r.box('root', light(ramp('6a0808 c01414 ff3a2a ffb090')), (-1.1, -1.1, -3), (2.2, 2.2, 1.6)); return r


@creature
def held_trident(): r = weapon('held_trident'); trident(r, 'root', (0, 0, 6), 0.68, L=58); r.box('root', light(ramp('0c2a6c 1648a0 2a8cf0 7ad0ff e8ffff')), (-1.3, -1.3, -21.5), (2.6, 2.6, 2.6)); return r


@creature
def held_bident(): r = weapon('held_bident'); trident(r, 'root', (0, 0, 6), 0.68, L=58, mat=DARK, shaft=metal(ramp('0c0a14 1c1828 342c44 504664 74688c'), 0.45), points=2); r.box('root', SOULM, (-1.4, -1.4, -21.5), (2.8, 2.8, 2.8)); return r


@creature
def held_bolt():
    r = weapon('held_bolt'); l = light(ramp('2a50c0 5a8cff a8ccff f0f8ff ffffff'), 0.7); g = metal(GOLD, 0.6); r.box('root', g, (-1.1, -1.1, -2.6), (2.2, 2.2, 5.2)); r.box('root', g, (-1.5, -1.5, -3.6), (3, 3, 1)); r.box('root', g, (-1.5, -1.5, 2.6), (3, 3, 1))
    for d in (-1, 1):
        p = 'root'; q = (0, 0, d * 3)
        for i, (len_, w, turn) in enumerate(((6, 2.4, 32), (5, 2.2, -62), (7, 1.9, 58), (6, 1.3, -40), (3.4, 0.7, 0))):
            n = r.bone(f'z{d}{i}', p, q, (turn, 0, 0)); r.box(n, l, (q[0] - w * 0.3, q[1] - w / 2, q[2] - (len_ if d < 0 else 0)), (w * 0.6, w, len_)); q = (q[0], q[1], q[2] + d * len_); p = n
    return r


@creature
def held_harpe(): r = weapon('held_harpe'); harpe(r, 'root', (0, 0, 2), 0.86, L=20, blade=metal(ramp('3d3010 6e5a1c a89238 d8c868 f8f0a8 ffffff'), 0.6)); r.box('root', light(ramp('6e4216 d89a34 fbe89a fffbe0')), (-1, -1.6, -2.4), (2, 3.2, 1.6)); return r


def shield(name, mat, rim, emblem, pal, R):
    r = weapon(name); aspis(r, 'root', (0, 0, 0), 1, R, mat, rim, emblem, pal=pal); r.box('root', wood(), (-1, -3, 0), (2, 6, 1.6)); return r


@creature
def held_mirror(): return shield('held_mirror', metal(SILVER, 0.66, hammered=0.05), metal(BRONZE, 0.52), SUN, {'+': 'f4c858', '#': 'd89a34'}, 9)


@creature
def held_aegis():
    r = shield('held_aegis', metal(GOLD, 0.52, engraved='lines'), metal(GOLD, 0.62), None, None, 10); g = scales(ramp('0c2a14 1c4e22 367c34 62ac4a a8d874'), 2, 2); a = r.box('root', skin(ramp('2c4a2c 4a7040 72985a a0c07c d0e0a8'), 0.55), (-3.2, -3.8, -5.6), (6.4, 7, 2.6)); r.decal(a, 'n', 0, 1, ['ee..ee', 'kk..kk', '..dd..', '.rrrr.', '..kk..'], {'e': 'f0ff7a*', 'k': '20301a', 'd': '4a7040', 'r': '8a2a2a'})
    for i in range(9): q = -110 + i * 27.5; n = r.tilt('root', g, (0, 0.4, -4.2), (0, 0, q), (-0.7, 3, -0.7), (1.4, 3.6, 1.4)); a = math.radians(q); serpent_head(r, n, (0, 7, -4.2), 0.55, g, r0=(-80 + 10 * (i % 2), 0, 0))
    return r


# ---- clothes

def body(name):
    r = Rig(name)
    for n, p in dict(head=(0, 24, 0), body=(0, 24, 0), right_arm=(-5, 22, 0), left_arm=(5, 22, 0), right_leg=(-1.9, 12, 0), left_leg=(1.9, 12, 0)).items(): r.bone(n, None, p)
    return r


def part(r, piece, bone):
    n = f'{piece}_{bone}'
    if n not in r.bones: r.bone(n, bone, r.bones[bone]['p'])
    return n


SIDES = (('right', -1), ('left', 1))


def armour(name, plate, trim, strips, crest, divine):
    r = body(name); h = part(r, 'h', 'head'); corinthian(r, 0.93, plate, crest, base=24.2 - 52.2 * 0.93, bone=h, high=0.8, gold=trim, eyes='ffe8a0*' if divine else None)
    if divine:
        for sd in (-1, 1): r.tilt(h, trim, (sd * 5, 28.5, -1), (0, sd * 24, sd * -12), (0 if sd > 0 else -0.6, -1, 0), (0.6, 7, 7)); r.tilt(h, feathers(GOLD, 3, 0.65), (sd * 5.3, 29, 0), (0, sd * 34, sd * -20), (0, -2, 0), (0, 10, 9))
    c = part(r, 'c', 'body'); r.box(c, plate, (-4, 17, -2), (8, 7, 4), 0.95, form='chest'); r.box(c, plate, (-4, 12.4, -2), (8, 5, 4), 0.7, form='abs'); r.box(c, trim, (-4.6, 22.8, -2.7), (9.2, 1.6, 5.4), 0.5); r.box(c, trim, (-4, 12, -2), (8, 1.2, 4), 0.95)
    if divine: a = r.box(c, light(ramp('a86a20 f4c858 fffbe0'), 0.7), (-1.5, 19, -3.6), (3, 3, 0.8)); r.box(c, trim, (-2.2, 18.4, -3.3), (4.4, 4.4, 0.6)); r.tilt(c, cloth(PURPLE, 0.5, trim=GOLD, key=True), (0, 23.6, 3.2), (6, 0, 0), (-5, -19, 0), (10, 19, 0.8))
    else: r.decal(r.boxes[-4], 'n', 3, 1, ['.++.', '++++', '.++.'], {'+': 'f4c858'})
    for n, sd in SIDES:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4
        r.box(a, plate, (x0 - 0.5 if sd < 0 else x0 - 0.1, 21.2, -2.6), (4.6, 3.8, 5.2), 0.45); r.box(a, trim, (x0 - 0.6 if sd < 0 else x0 - 0.2, 20.6, -2.7), (4.8, 0.9, 5.4), 0.45)
        for i in range(3): r.box(a, strips, (x0 - 0.55 if sd < 0 else x0 + 3.85, 17.6, -2.4 + i * 1.7), (0.7, 3.2, 1.4)); r.box(a, strips, (x0 + 0.1 + i * 1.35, 17.8, -2.55), (1.1, 3, 0.5)); r.box(a, strips, (x0 + 0.1 + i * 1.35, 17.8, 2.05), (1.1, 3, 0.5))
        r.box(a, plate, (x0, 12.6, -2), (4, 4.4, 4), 0.42); r.box(a, trim, (x0, 16.6, -2), (4, 0.8, 4), 0.6)
        l = part(r, 'l', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, cloth(PURPLE if divine else RED, 0.45), (lx, 5.4, -2), (4, 6.6, 4), 0.32)
        for i in range(3): r.box(l, strips, (lx - 0.1 + i * 1.4, 6.4, -2.9), (1.2, 5.4, 0.7)); r.box(l, strips, (lx - 0.1 + i * 1.4, 6.4, 2.2), (1.2, 5.4, 0.7)); r.box(l, trim, (lx - 0.1 + i * 1.4, 5.8, -3), (1.2, 0.8, 0.8))
        for i in range(3): r.box(l, strips, (lx - 0.75 if sd < 0 else lx + 4.05, 6.4, -1.9 + i * 1.35), (0.7, 5.4, 1.1))
        b = part(r, 'b', f'{n}_leg'); r.box(b, plate, (lx, 0, -2), (4, 6.6, 4), 0.5, form='leg'); r.box(b, trim, (lx, 6, -2), (4, 0.8, 4), 0.68); r.box(b, trim, (lx + 1.2, 5.6, -3.1), (1.6, 2.6, 1)); r.box(b, wood(), (lx, -0.1, -3), (4, 1.2, 1.4), 0.4)
    l = part(r, 'l', 'body'); r.box(l, wood(), (-4, 11.6, -2), (8, 1.6, 4), 0.5); a = r.box(l, trim, (-1.2, 11.2, -3), (2.4, 2.4, 0.9))
    return r


@creature
def celestial_bronze(): return armour('celestial_bronze', metal(BRONZE, 0.54, 0.12), metal(GOLD, 0.52), cloth(LEATHER, 0.55, trim=GOLD), RED, False)


@creature
def olympian_gold(): return armour('olympian_gold', metal(ramp('7a4a14 b87c22 e4b040 f8dc80 fff4c0 ffffff'), 0.56, engraved='key'), metal(MARBLE, 0.62), cloth(WHITECLOTH, 0.6, trim=GOLD), PURPLE, True)


@creature
def nemean_pelt():
    r = body('nemean_pelt'); f = fur(ramp('4a2a0c 7e5018 b47c28 d8a444 f4d078 fff0b8'), 0.52); mn = hair(ramp('3c1406 6a280a 9c4812 cc701e f0a040'), 0.5); h = part(r, 'w', 'head'); r.box(h, f, (-4, 28, -4.4), (8, 4.6, 8.6), 0.8); a = r.box(h, f, (-2.4, 30.6, -8), (4.8, 3, 4)); r.box(h, plain('241008'), (-0.9, 32.7, -8.4), (1.8, 1, 0.8)); r.decal(r.boxes[-3], 'n', 0, 1, ['kk....kk', 'ek....ke'], {'e': 'ffd84a*', 'k': '3c1c08'})
    for sd in (-1, 1): r.box(h, bone_mat(), (sd * 1.9 - 0.4, 29, -7.8), (0.8, 1.8, 0.8)); r.box(h, f, (sd * 3.6 - 1.1, 33, -1.6), (2.2, 2.4, 1.2)); r.box(h, mn, (sd * 5 - 0.8, 23, -3), (1.6, 9, 7.4))
    r.box(h, mn, (-5, 32.8, -2.4), (10, 1.6, 7)); r.box(h, mn, (-5, 22.6, 4), (10, 11.6, 1.8)); b = part(r, 'w', 'body'); r.box(b, mn, (-4.6, 21.4, -3.2), (9.2, 3, 6.4), 0.5)
    k = r.tilt(b, f, (0, 23, 3.2), (7, 0, 0), (-4.8, -16, 0), (9.6, 16, 0.9), name='w_cape')
    for sd in (-1, 1): r.box(k, f, (sd * 4.6 - 1.3, 3.4, 3.2), (2.6, 5, 0.9)); r.box(b, f, (sd * 2.6 - 1.1, 17.4, -3.5), (2.2, 5, 1.2)); r.box(b, bone_mat(), (sd * 2.6 - 0.9, 16.4, -3.3), (1.8, 1.2, 0.8))
    r.box(b, metal(GOLD), (-1.3, 20.6, -4.1), (2.6, 2.6, 0.9)); t = r.bone('w_tail', k, (0, 7, 3.6), (8, 0, 0)); r.box(t, f, (-0.6, -1, 3.2), (1.2, 8, 1)); r.box(t, mn, (-1.1, -3.6, 2.8), (2.2, 3, 1.8)); return r


@creature
def golden_fleece():
    r = body('golden_fleece'); w = fur(ramp('8a5a10 c08a20 e8bc3c fae07c fff8c8 ffffff'), 0.6, 2, much=0.5); b = part(r, 'w', 'body')
    for x, y, z, sx, sy, sz in ((-4.8, 20.6, -3.1, 4.4, 4, 6.2), (-3.4, 17.4, -3.3, 4.6, 4.4, 1.4), (-0.8, 14.4, -3.3, 4.4, 4.2, 1.4), (1.8, 11.8, -3.2, 3.4, 3.8, 6.4), (-3.4, 17.4, 1.9, 4.6, 4.4, 1.4), (-0.8, 14.4, 1.9, 4.4, 4.2, 1.4)): r.box(b, w, (x, y, z), (sx, sy, sz), 0.2)
    r.box(b, metal(GOLD, 0.6), (-4, 21.6, -4), (2.4, 2.4, 1))
    for sd in (-1, 1): r.tilt(b, horn(GOLD), (-2.8 + sd * 1.4, 22.8, -3.8), (0, 0, sd * -60), (-0.5, 0, -0.4), (1, 2.6, 0.8))
    return r


@creature
def hades_helm():
    r = body('hades_helm'); m = metal(DARKSTEEL, 0.46, veins=(ramp('0c6a6c 1eaaa0 3fe0d0 a0fff0'), 4, 0.06, 0.5)); h = part(r, 'w', 'head'); corinthian(r, 0.95, m, None, base=24.2 - 52.2 * 0.95, bone=h, gold=DARK, eyes='3fe0d0*')
    for i in range(7): q = (i - 3) * 1.45; H = 5.4 - abs(i - 3) * 0.9; r.box(h, DARK, (q - 0.6, 33.6, -4.6), (1.2, H, 1.2)); r.box(h, SOULM, (q - 0.35, 33.6 + H, -4.35), (0.7, 0.9, 0.7))
    for sd in (-1, 1): r.tilt(h, horn(ramp('0c0a14 1c1828 342c44 504664 74688c')), (sd * 5, 30, 0), (-14, 0, sd * -40), (-0.9, 0, -0.9), (1.8, 5, 1.8)); r.tilt(h, horn(ramp('0c0a14 1c1828 342c44 504664 74688c')), (sd * 8, 33.4, -1), (-10, 0, sd * 8), (-0.6, 0, -0.6), (1.2, 5, 1.2))
    return r


@creature
def hermes_sandals():
    r = body('hermes_sandals'); l = wood(ramp('5c361c 8a5a2c b8843c e0b868 f8e0a0')); fe = feathers(WHITECLOTH, 3, 0.7, tip=GOLD, cut=True)
    for n, sd in SIDES:
        b = part(r, 'w', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(b, l, (lx, -0.2, -2.6), (4, 1, 4.8), 0.45)
        for y in (2.2, 4.4): r.box(b, metal(GOLD, 0.6), (lx, y, -2), (4, 0.8, 4), 0.42)
        r.box(b, metal(GOLD, 0.62), (lx + 1.4, 1, -2.7), (1.2, 4.4, 0.6)); s = lx - 0.6 if sd < 0 else lx + 4.6
        for i, (ln, hi, tw) in enumerate(((8, 4, 24), (6.4, 3, 46), (4.6, 2.2, 66))): k = r.bone(f'w_wing_{n}{i}', b, (s, 3 + i * 0.7, 0.6), (tw, sd * 26, 0)); r.box(k, fe, (s, 2 + i * 0.7, 0.6), (0, hi, ln))
    return r


@creature
def typhon_heart():
    r = body('typhon_heart'); b = part(r, 'w', 'body'); m = stone(ramp('0e0c14 1c1822 302832 4a3e44 6c5a58'), 0.5, veins=(LAVA, 4, 0.12, 0.8)); g = metal(DARKSTEEL, 0.5)
    for sd in (-1, 1):
        for i in range(4): r.tilt(b, g, (sd * (4.2 - i * 0.95), 23.6 - i * 1.1, -2.9), (0, 0, sd * 40), (-0.6, -0.9, -0.4), (1.2, 1.8, 0.8))
    r.box(b, m, (-1.9, 16.4, -4.2), (3.8, 3.8, 2)); r.box(b, m, (-1.2, 15.4, -4), (2.4, 1.4, 1.6)); r.box(b, light(LAVA, 0.75), (-1, 17.2, -4.7), (2, 2, 1)); return r


WORN = ['celestial_bronze', 'olympian_gold']


def wear():
    """the textures of the armour are also where the game looks for them"""
    import shutil
    for n in WORN:
        for d in ('humanoid', 'humanoid_leggings'): t = OUT / f'textures/entity/equipment/{d}/{n}.png'; t.parent.mkdir(parents=True, exist_ok=True); shutil.copy(OUT / f'textures/entity/{n}.png', t)


def petrify(names):
    """what is left of who looked at Medusa: the light and shadow of the skin, in marble with its veins"""
    from PIL import Image
    from rig import noise
    c = ramp('4c4a50 6c6a6e 8e8b8c b0aca8 cdc8c0 e6e2d8')
    for n in names:
        a = np.asarray(Image.open(OUT / f'textures/entity/{n}.png').convert('RGBA')).astype(float); on = a[..., 3] > 0; g = a[..., :3] @ np.array([0.3, 0.55, 0.15]); lo, hi = np.percentile(g[on], [3, 97]); J, I = np.mgrid[0:a.shape[0], 0:a.shape[1]]; q = np.stack([I, J, 0 * I], -1).astype(float)
        v = 0.3 + 0.5 * np.clip((g - lo) / (hi - lo), 0, 1) + 0.16 * (noise(q, 3, 4) - 0.5) - 0.3 * np.clip(1 - np.abs(noise(q, 7, 9) - 0.5) / 0.03, 0, 1); k = np.clip(v, 0, 1) * (len(c) - 1); i = np.floor(k).astype(int); w = (k - i)[..., None]; rgb = c[i] * (1 - w) + c[np.minimum(i + 1, len(c) - 1)] * w
        Image.fromarray(np.dstack([rgb, a[..., 3]]).astype(np.uint8), 'RGBA').save(OUT / f'textures/entity/{n}_stone.png', optimize=True)
