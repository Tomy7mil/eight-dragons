"""Weapons, helmets, shields and other things that creatures carry. In a hand everything points to the front (-z)."""
from rig import *
from mats import *


def spear(r, bone, at, s, L=56, name='weapon', tip=None, shaft=None, tassel=None):
    x, y, z = at; tip = tip or metal(BRONZE, 0.56); r.bone(name, bone, at); f = z - L * 0.6 * s
    r.box(name, shaft or wood(), (x - 0.7 * s, y - 0.7 * s, f), (1.4 * s, 1.4 * s, L * s)); r.box(name, metal(GOLD), (x - 1.1 * s, y - 1.1 * s, f - 0.5 * s), (2.2 * s, 2.2 * s, 2.6 * s))
    for w, l, o in ((3.2, 3, 0), (4.6, 2.6, 3), (3.4, 2.6, 5.6), (2, 2.6, 8.2), (0.9, 2.2, 10.8)): r.box(name, tip, (x - w / 2 * s, y - 0.45 * s, f - (o + l) * s), (w * s, 0.9 * s, l * s))
    r.box(name, tip, (x - 0.8 * s, y - 0.8 * s, z + L * 0.4 * s), (1.6 * s, 1.6 * s, 3.4 * s))
    if tassel: r.box(name, tassel, (x - 0.9 * s, y - 5 * s, f + 2.4 * s), (1.8 * s, 5 * s, 1.8 * s))


def trident(r, bone, at, s, L=58, name='weapon', mat=None, shaft=None, points=3):
    x, y, z = at; mat = mat or metal(GOLD, 0.56); r.bone(name, bone, at); f = z - L * 0.6 * s
    r.box(name, shaft or metal(BRONZE, 0.45, 0.3), (x - 0.9 * s, y - 0.9 * s, f), (1.8 * s, 1.8 * s, L * s)); r.box(name, mat, (x - 1.6 * s, y - 1.6 * s, f - 1.6 * s), (3.2 * s, 3.2 * s, 3.6 * s)); r.box(name, mat, (x - 6.6 * s, y - 1 * s, f - 3.6 * s), (13.2 * s, 2 * s, 2.4 * s))
    for px in ((-5.6, 0, 5.6) if points == 3 else (-5, 5)):
        l = 15 if px == 0 else 12; r.box(name, mat, (x + (px - 0.9) * s, y - 0.8 * s, f - (3 + l) * s), (1.8 * s, 1.6 * s, l * s)); r.box(name, metal(SILVER, 0.66), (x + (px - 1.7) * s, y - 0.5 * s, f - (3 + l) * s), (3.4 * s, 1 * s, 2 * s)); r.box(name, metal(SILVER, 0.7), (x + (px - 0.7) * s, y - 0.4 * s, f - (5.4 + l) * s), (1.4 * s, 0.8 * s, 2.6 * s))
    r.box(name, mat, (x - 1.4 * s, y - 1.4 * s, z + L * 0.4 * s - s), (2.8 * s, 2.8 * s, 3 * s))


def sword(r, bone, at, s, L=26, name='weapon', blade=None, hilt=None, w=3.4):
    """leaf shaped, as they were"""
    x, y, z = at; blade = blade or metal(SILVER, 0.6); hilt = hilt or metal(GOLD, 0.5); r.bone(name, bone, at)
    r.box(name, wood(), (x - 0.8 * s, y - 0.8 * s, z - 3 * s), (1.6 * s, 1.6 * s, 7 * s)); r.box(name, hilt, (x - 3.4 * s, y - 1.2 * s, z - 4.6 * s), (6.8 * s, 2.4 * s, 1.8 * s)); r.box(name, hilt, (x - 1.4 * s, y - 1.4 * s, z + 3.6 * s), (2.8 * s, 2.8 * s, 2 * s))
    for q0, q1, k in ((0, 0.3, 0.8), (0.3, 0.72, 1.15), (0.72, 0.9, 0.8), (0.9, 1, 0.36)): r.box(name, blade, (x - w * k / 2 * s, y - 0.5 * s, z - (4.6 + L * q1) * s), (w * k * s, 1 * s, L * (q1 - q0) * s))


def harpe(r, bone, at, s, L=22, name='weapon', blade=None, hilt=None, shaft=0):
    """a sword with a sickle, or a scythe if it has a shaft"""
    x, y, z = at; blade = blade or metal(SILVER, 0.62); hilt = hilt or metal(GOLD, 0.5); r.bone(name, bone, at)
    if shaft: r.box(name, wood(ramp('0c0a14 1c1828 342c44 504664 74688c')), (x - 1 * s, y - 1 * s, z - L * s), (2 * s, 2 * s, (L + shaft) * s)); r.box(name, hilt, (x - 1.4 * s, y - 1.4 * s, z + (shaft - 2) * s), (2.8 * s, 2.8 * s, 3 * s))
    else:
        r.box(name, wood(), (x - 0.8 * s, y - 0.8 * s, z - 3 * s), (1.6 * s, 1.6 * s, 7 * s)); r.box(name, hilt, (x - 2.6 * s, y - 1.2 * s, z - 4.4 * s), (5.2 * s, 2.4 * s, 1.6 * s)); r.box(name, blade, (x - 0.55 * s, y - 1.5 * s, z - (4.4 + L) * s), (1.1 * s, 3 * s, L * s))
    m = z - (4.4 + L) * s if not shaft else z - L * s; k = 1 if not shaft else 2.1; r.box(name, hilt, (x - 1.2 * s, y - 2 * s, m - 0.6 * s), (2.4 * s, 4 * s, 3 * s)); p = name; q = (x, y, m)
    for i, (l, h, rot) in enumerate(((5, 3.2, 26), (5, 2.8, 30), (4.6, 2.2, 32), (4.4, 1.5, 34), (3.4, 0.8, 30))): b = r.bone(f'{name}_b{i}', p, q, (rot, 0, 0)); r.box(b, blade, (q[0] - 0.55 * s, q[1] - h * k / 2 * s, q[2] - l * k * s), (1.1 * s, h * k * s, l * k * s + 0.4)); p = b; q = (q[0], q[1], q[2] - l * k * s)


def club(r, bone, at, s, L=20, name='weapon'):
    x, y, z = at; r.bone(name, bone, at); m = wood(ramp('24120a 44260f 6c4420 946634 bc8c50')); r.box(name, m, (x - 0.9 * s, y - 0.9 * s, z - 5 * s), (1.8 * s, 1.8 * s, 9 * s)); r.box(name, m, (x - 1.6 * s, y - 1.6 * s, z - L * 0.6 * s), (3.2 * s, 3.2 * s, L * 0.36 * s)); r.box(name, m, (x - 2.4 * s, y - 2.4 * s, z - L * s), (4.8 * s, 4.8 * s, L * 0.45 * s))
    for dx, dy, dz in ((-1, 0.3, 0.85), (1, -0.3, 0.7), (0.2, 1, 0.92), (-0.2, -1, 0.75)): r.box(name, m, (x + (dx * 2.5 - 0.7) * s, y + (dy * 2.5 - 0.7) * s, z - L * dz * s), (1.4 * s, 1.4 * s, 1.6 * s))


def aspis(r, bone, at, s, R=11, mat=None, rim=None, emblem=None, name='shield', pal=None):
    """the round shield, seen from the front; it hangs from the outer side of an arm"""
    x, y, z = at; mat = mat or metal(BRONZE, 0.5); rim = rim or metal(GOLD, 0.52); r.bone(name, bone, at)
    for i, (k, w) in enumerate(((1, 0.62), (0.88, 0.86), (0.64, 1))):
        e = i * 0.06 * s; r.box(name, rim, (x - R * w * s, y - R * k * s, z - 1.2 * s - e), (2 * R * w * s, 2 * R * k * s, 1.4 * s + 2 * e)); q = 0.86; r.box(name, mat, (x - R * w * q * s, y - R * k * q * s, z - 2.2 * s - e), (2 * R * w * q * s, 2 * R * k * q * s, 1.4 * s))
    b = r.box(name, mat, (x - R * 0.52 * s, y - R * 0.52 * s, z - 3.2 * s), (1.04 * R * s, 1.04 * R * s, 1.4 * s))
    if emblem: r.decal(b, 'n', max(0, (b['size'][0] - len(emblem[0])) // 2), max(0, (b['size'][1] - len(emblem)) // 2), emblem, pal or {'#': '8a161a', 'o': '2c060c', '+': 'f4c858'})
    return name


LAMBDA = ['...#...', '...#...', '..###..', '..#.#..', '.##.##.', '.#...#.', '##...##']; GORGON = ['.#.###.#.', '#.#####.#', '.#######.', '##+###+##', '.#######.', '.##ooo##.', '#.#####.#', '..#.#.#..']; SUN = ['+..+..+', '.+.+.+.', '..+++..', '+++++++', '..+++..', '.+.+.+.', '+..+..+']; OWL = ['#.....#', '##...##', '#+###+#', '#######', '.#.#.#.', '..###..']


def corinthian(r, s, mat, crest=None, y=52, bone='head', eyes=None, base=0.0, high=1.0, across=False, gold=None):
    """the helmet that only leaves the eyes and the mouth free, with a crest of horse hair"""
    Y = lambda q: base + q * s; a = r.box(bone, mat, (-5 * s, Y(y + 0.2), -5.4 * s), (10 * s, 10.6 * s, 10.8 * s)); W, H, _ = a['size']; ew = max(2, round(W * 0.26)); x0 = max(1, round(W * 0.12)); m = W // 2
    r.decal(a, 'n', x0, round(H * 0.4), ['e' * ew + '.' * (W - 2 * x0 - 2 * ew) + 'e' * ew, 'k' * ew + '.' * (W - 2 * x0 - 2 * ew) + 'k' * ew], {'e': eyes or '0a0608', 'k': '0a0608'})
    for j in range(round(H * 0.62), H): r.decal(a, 'n', m - (1 if W % 2 == 0 else 0), j, ['kk' if W % 2 == 0 else 'k'], {'k': '0a0608'})
    r.box(bone, gold or metal(GOLD), (-0.8 * s, Y(y + 3.4), -6.3 * s), (1.6 * s, 5 * s, 1.4 * s)); r.box(bone, gold or metal(GOLD), (-5.3 * s, Y(y + 7.2), -5.8 * s), (10.6 * s, 1.4 * s, 11.6 * s))
    for sd in (-1, 1): r.tilt(bone, mat, (sd * 3 * s, Y(y + 3), -5.4 * s), (0, sd * -8, 0), (-1.9 * s, -5 * s, -0.4 * s), (3.8 * s, 5.4 * s, 1.2 * s))
    if crest is not None:
        c = hair(crest, 0.55); r.box(bone, gold or metal(GOLD), (-0.9 * s, Y(y + 10.4), -5 * s) if not across else (-6 * s, Y(y + 10.4), -0.9 * s), (1.8 * s, 1.6 * s, 11 * s) if not across else (12 * s, 1.6 * s, 1.8 * s))
        if across:
            for i in range(5): q = (i - 2) * 2.9; r.box(bone, c, ((q - 1.5) * s, Y(y + 11.6), -1.1 * s), (3 * s, (6.4 - abs(i - 2) * 1.2) * high * s, 2.2 * s))
        else:
            for i, (z, h) in enumerate(((-6.4, 3.4), (-3.8, 5.2), (-1, 6), (1.8, 5.8), (4.4, 4.6))): r.box(bone, c, (-1.1 * s, Y(y + 11.4), z * s), (2.2 * s, h * high * s, 3 * s))
            p = bone
            for i in range(3): n = r.bone(f'{bone}_plume{i}', p, (0, Y(y + 13 - i * 6), (6.4 + i * 0.8) * s), (14 if i == 0 else -4, 0, 0)); r.box(n, c, (-1.1 * s, Y(y + 7 - i * 6), (5.6 + i * 0.8) * s), (2.2 * s, 6.4 * s, 2.4 * s)); p = n


def cuirass(r, s, mat, o, bulk=1.0, base=0.0, trim=None, female=False):
    """a breastplate with muscles over the chest and the belly"""
    k = 0.84 if female else 1; B = s * bulk
    r.box('chest', mat, (-8.9 * k * B, base + 38 * s, -5.6 * B), (17.8 * k * B, 11.8 * s, 11.2 * B), form='chest'); r.box('torso', mat, (-6.7 * k * B, base + 29.6 * s, -4.6 * B), (13.4 * k * B, 8.8 * s, 9.2 * B), form='abs')
    if trim: r.box('chest', trim, (-9.1 * k * B, base + 48.4 * s, -5.8 * B), (18.2 * k * B, 1.8 * s, 11.6 * B)); r.box('torso', trim, (-7 * k * B, base + 29 * s, -4.9 * B), (14 * k * B, 1.8 * s, 9.8 * B))


def serpent_head(r, bone, at, s, mat, eyes='ffe25a*', front=True, name=None, r0=(0, 0, 0)):
    """a small snake's head that looks to the front"""
    x, y, z = at; n = r.bone(name or f'{bone}_h', bone, at, r0); b = r.box(n, mat, (x - 1.7 * s, y - 1.2 * s, z - 3.6 * s), (3.4 * s, 2.4 * s, 4.4 * s)); r.box(n, mat, (x - 1.2 * s, y - 1 * s, z - 5.4 * s), (2.4 * s, 1.8 * s, 2 * s)); w = b['size'][2]
    for sd in 'we': r.decal(b, sd, 1 if sd == 'e' else -1, 0, ['e'], {'e': eyes})
    r.box(n, plain('d8203c'), (x - 0.3 * s, y - 0.9 * s, z - 7.6 * s), (0.6 * s, 0.3 * s, 2.4 * s)); return n


def wings(r, bone, at, s, mat, tip, span=3, name='wing', length=16, high=17, r0=(0, 30, 0), base=None):
    """two wings of three parts; every part folds over the one before"""
    x, y, z = at; out = {}
    for n, sd in (('r', -1), ('l', 1)):
        p = bone; q = (sd * x, y, z); names = []
        for i in range(span):
            nm = r.bone(f'{n}_{name}{i + 1}', p, q, (r0[0], sd * r0[1], sd * r0[2]) if i == 0 else (0, sd * -8, 0)); h = high * (1 - i * 0.16); l = length * (1 - i * 0.12); lo = (q[0] if sd > 0 else q[0] - l * s, q[1] - h * s, q[2] - 0.2 * s)
            r.box(nm, base or mat, (lo[0], q[1] - 2.4 * s, q[2] - 1.4 * s), (l * s, 3.6 * s, 2.6 * s)); r.box(nm, mat, (lo[0], q[1] - h * 0.55 * s, q[2]), (l * s, h * 0.5 * s, 1)); r.box(nm, tip, lo, (l * s, h * 0.72 * s, 0)); p = nm; q = (q[0] + sd * l * s, q[1], q[2]); names.append(nm)
        out[n] = names
    return out
