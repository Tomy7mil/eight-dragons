"""Creatures of fire and of wind."""
from nether_kit import *


SPEARS = [(9, 25, 0), (0, 25.12, 9), (-9, 25.46, 0), (0, 25.93, -9), (4.95, 22.42, 4.95), (-4.95, 22.8, 4.95), (-4.95, 22.99, -4.95), (4.95, 22.94, -4.95), (4.46, 12.04, 2.27), (-2.27, 12.11, 4.46), (-4.46, 12.65, -2.27), (2.27, 13.39, -4.46)]


def rod(f):
    """the shaft of a spear: gold above, and it glows where it nears the blade"""
    g = grown(f); t = 0.5 + 0.3 * (1 - g) + 0.2 * (0.5 - (2 * f.u - 1) ** 2) + 0.12 * (noise(f.p, (0.9, 2.4, 0.9), 17) - 0.5); rgb, a, _ = tone(f, t, GOLD, ao=0.05); return rgb, a, (rgb, 190 * smooth(0.75, 0.1, g))


def blaze():
    """a mask of old gold that a fire wears: it has no body, only a hearth behind ribs, and spears that turn around it"""
    r = Fine('blaze', 4); gold = metal(GOLD, 11, 0.5); dark = metal(BRASS, 12, 0.36); iron = metal(BRASS, 13, 0.6); void = plain(VOID); h = r.bone('head', None, (0, 24, 0)); y = 24
    # the fire inside, and the mask around it
    r.c(h, heat(FIRE, 0.95, 0.6, 3), (0, y, 0.2), (6.2, 6.4, 6.2)); r.c(h, void, (0, y - 0.4, -3.1), (6.6, 5.0, 0.5))
    r.c(h, gold, (0, y + 2.9, 0.1), (7.6, 2.6, 7.4)); r.c(h, dark, (0, y + 4.3, 0.3), (5.6, 0.6, 5.4)); r.c(h, gold, (0, y + 0.2, 3.5), (6.6, 7.2, 1.0)); r.c(h, dark, (0, y - 2.4, 3.9), (4.4, 1.0, 0.8))
    for s in (1, -1):
        r.tilt(h, gold, (s * 0.2, y + 1.5, -3.6), (16, 0, s * -17), (0 if s > 0 else -4.7, -0.7, -0.9), (4.7, 1.7, 1.9)); r.c(h, gold, (s * 3.55, y + 0.1, 0.5), (0.9, 6.0, 5.6)); r.c(h, dark, (s * 4.05, y + 0.2, 0.6), (0.5, 3.0, 3.0)); r.c(h, gold, (s * 3.35, y - 1.6, -2.9), (1.5, 3.4, 1.9))
        r.c(h, heat(FIRE, 0.86, 0.99, 5, rough=0.05), (s * 1.75, y + 0.15, -3.35), (1.9, 1.2, 0.5), tag='eyes')
    r.c(h, gold, (0, y - 0.5, -3.6), (0.9, 2.4, 1.0)); r.c(h, gold, (0, y - 1.3, -3.5), (5.2, 0.7, 1.2))
    # its mouth is the grate of a furnace
    r.c(h, heat(FIRE, 0.9, 0.45, 8), (0, y - 2.7, -3.3), (4.6, 2.1, 0.5), tag='mouth')
    for i in range(5): r.box(h, dark, (-2.0 + i - 0.24, y - 3.7, -3.7), (0.48, 2.3, 0.5))
    j = r.bone('jaw', h, (0, y - 2.6, 1.6)); r.c(j, gold, (0, y - 4.1, -1.0), (6.0, 1.1, 5.4)); r.tilt(j, gold, (0, y - 4.0, -3.7), (14, 0, 0), (-1.2, -1.0, -0.4), (2.4, 1.6, 0.9)); [r.c(j, dark, (s * 3.0, y - 3.0, 0.4), (0.8, 2.4, 1.8)) for s in (1, -1)]
    # its hair: a crown of tongues
    for i, (x, z, a, b, L, w) in enumerate(((0, -2.2, -8, 0, 4.2, 2.0), (2.3, -1.2, -2, -20, 3.6, 1.8), (-2.3, -1.2, -2, 20, 3.6, 1.8), (1.4, 1.6, 20, -12, 4.6, 2.2), (-1.5, 1.7, 22, 12, 4.2, 2.2), (0, 0.2, 6, 0, 5.6, 2.4))):
        flame(r, h, (x, y + 4.0, z), (L * 0.4, L * 0.34, L * 0.3), (w, w * 0.72, w * 0.42), ((-a, 0, -b), (-14, 0, b * 0.6), (-16, 0, b * 0.5)), seed=20 + i, name=f'hair{i}_')
    # the hearth: a column of fire that hangs from nothing, held by the ribs of an armour
    c = r.bone('core', None, (0, 18, 0)); parent = c; p = 18.2
    for i, (w, L, a) in enumerate(((3.6, 3.4, 0), (4.4, 3.6, 24), (3.8, 3.2, -18), (3.0, 3.0, 30), (2.1, 2.8, -20), (1.2, 2.6, 25))):
        b = r.bone(f'ember{i}', parent, (0, p, 0), (4 if i else 0, a, 0)); r.box(b, heat(FIRE, 0.86 - 0.14 * i, 0.98 - 0.12 * i, 40 + i), (-w / 2, p - L, -w / 2), (w, L, w), tag='heart' if i < 3 else None); parent = b; p -= L - 0.2
    r.c(c, dark, (0, 18.3, 0), (3.0, 1.0, 3.0))
    for i, (yy, w, f) in enumerate(((16.8, 3.2, 2.6), (14.6, 3.6, 2.8), (12.4, 3.0, 2.3), (10.4, 2.2, 1.4))):
        r.c(c, dark, (0, yy, 3.1 - 0.35 * max(0, i - 1)), (1.5, 1.7, 1.2)); z = 3.0 - 0.35 * max(0, i - 1)
        for s in (1, -1):
            a = r.tilt(c, iron, (s * 0.5, yy, z), (0, s * 14, s * -8), (0 if s > 0 else -w, -0.65, -0.4), (w, 1.3, 0.8)); ex = s * (0.5 + w); b = r.tilt(a, iron, (ex, yy, z - 0.1), (0, 0, 0), (-0.4, -0.6, -4.4 + 0.5 * i), (0.8, 1.2, 4.8 - 0.5 * i)); r.tilt(b, iron, (ex, yy, z - 4.4 + 0.5 * i), (0, s * 58, 0), (-0.4, -0.55, -f), (0.8, 1.1, f + 0.3))
    # twelve spears
    for i in range(12):
        at = SPEARS[i]
        n = r.bone(f'part{i}', None, at); x, yy, z = at; k = 1.0 if i < 4 else 0.86 if i < 8 else 0.7; L = 9.0 * k; b = r.bone(f'spear{i}', n, at, (0, 0, 0))
        # a shaft of hot metal that grows brighter towards its blade, two collars and a guard
        r.box(b, rod, (x - 0.7 * k, yy - L, z - 0.7 * k), (1.4 * k, L, 1.4 * k)); r.c(b, gold, (x, yy - 0.5, z), (2.2 * k, 1.0, 2.2 * k)); r.tilt(b, gold, (x, yy + 0.2, z), (0, 45, 0), (-0.6 * k, -0.2, -0.6 * k), (1.2 * k, 1.3 * k, 1.2 * k)); r.c(b, gold, (x, yy - L * 0.5, z), (2.0 * k, 0.8, 2.0 * k)); r.c(b, dark, (x, yy - L + 0.3, z), (2.6 * k, 0.9, 2.6 * k))
        r.tilt(b, heat(FIRE, 0.45, 0.98, 70 + i), (x, yy - L, z), (0, 45, 0), (-0.95 * k, -2.0 * k, -0.95 * k), (1.9 * k, 2.0 * k, 1.9 * k)); r.c(b, heat(FIRE, 0.12, 0.45, 80 + i), (x, yy - L - 2.7 * k, z), (1.0 * k, 1.7 * k, 1.0 * k))
    return r


LAVA_ = ramp('2a080c 581418 8c2224 b83830 d86450 f0a088'); CHILL = ramp('1c1420 3a2a3e 5c4460 7e6482 a48ca6 ccbccc'); CRUST = ramp('0c0a0e 1c181e 322c34 4c444e 6c626e 968a96'); STRAW = ramp('4a2018 8a5a40 c8a078 ecd4a8 fbf0d0'); FROSTSTRAW = ramp('2e2030 5e4a60 94849a c4bac8 ece8f0')


def strands(r, bone, s, at, rows, colours, seed):
    """bristles that hang from one root, each one in two pieces"""
    x, y, z0 = at
    def m(f):
        k = np.clip(np.abs(f.x - x) / 11, 0, 1); return tone(f, 0.08 + 0.95 * np.sqrt(k) + 0.14 * (noise(f.p, (2.5, 1, 1), seed) - 0.5), colours, ao=0.0)
    for i, (z, L, w) in enumerate(rows):
        t = r.tilt(bone, m, (x, y, z0 + z), (0, s * (7 - z) * 1.6, s * (6 * (i % 2) - 3)), (0 if s > 0 else -L * 0.55, -w / 2, -w / 2), (L * 0.55, w, w)); e = x + s * L * 0.52; t = r.tilt(t, m, (e, y, z0 + z), (0, 0, s * 20), (0 if s > 0 else -L * 0.35, -w * 0.38, -w * 0.38), (L * 0.35, w * 0.76, w * 0.76)); e += s * L * 0.33; r.tilt(t, m, (e, y, z0 + z), (0, 0, s * 22), (0 if s > 0 else -L * 0.24, -w * 0.25, -w * 0.25), (L * 0.24, w * 0.5, w * 0.5))


def walker(name, cold=False):
    """an old sorrow on two stilts: the feet are of the crust of the lava that it walks on, and still hot"""
    r = Fine(name, 3); c = CHILL if cold else LAVA_; hide_ = skin(c, 301, 0.5, rough=0.14); light = skin(c, 302, 0.66, rough=0.1); dark = skin(c, 303, 0.3, rough=0.1); crust = charred(CRUST, seed=304, base=0.5); hot = charred(CRUST, None if cold else (FIRE, 3.2, 0.07, 0.7, 9), seed=305, base=0.42); void = plain('0a0406'); straw = FROSTSTRAW if cold else STRAW; tusk = ivory(306, dark=0.05)
    b = r.bone('body', None, (0, 23, 0)); r.c(b, hide_, (0, 22.4, 0.3), (15.4, 12.8, 15.2)); r.c(b, hide_, (0, 21.6, 0.3), (15.9, 7.6, 12.4)); r.c(b, dark, (0, 15.7, 0.3), (12.6, 1.2, 12.6)); r.c(b, hide_, (0, 25.6, -7.4), (13.6, 5.4, 1.2))
    # a tired face: the brows rise in the middle, the lids hang, and so do the corners of its mouth
    for s, side in ((-1, 'right'), (1, 'left')):
        r.c(b, void, (s * 5.1, 22.3, -7.5), (3.8, 2.8, 0.7)); r.c(b, plain('efe6d2'), (s * 5.1, 22.1, -7.75), (3.0, 1.9, 0.5)); r.c(b, plain('140808'), (s * 4.6, 22.0, -7.9), (1.2, 1.7, 0.5)); r.tilt(b, light, (s * 5.1, 23.6, -7.7), (12, 0, s * 13), (-2.4, -0.9, -0.9), (4.8, 1.6, 1.7)); r.tilt(b, hide_, (s * 4.9, 25.3, -7.9), (8, 0, s * 20), (-2.7, -0.5, -0.5), (5.4, 1.1, 1.1)); r.tilt(b, dark, (s * 5.2, 20.7, -7.7), (0, 0, s * -8), (-1.9, -0.4, -0.3), (3.8, 0.8, 0.8))
        r.tilt(b, dark, (s * 1.0, 21.6, -7.95), (0, 0, s * 20), (-0.3, -0.7, -0.15), (0.6, 1.4, 0.5)); r.c(b, light, (s * 7.0, 19.4, -6.8), (2.0, 4.0, 3.0))
        r.tilt(b, void, (s * 3.6, 19.0, -7.9), (0, 0, s * 20), (0 if s > 0 else -3.4, -0.7, -0.3), (3.4, 1.3, 0.8)); r.tilt(b, light, (s * 3.4, 19.9, -7.9), (0, 0, s * 20), (0 if s > 0 else -4.0, -0.4, -0.6), (4.0, 0.9, 1.4))
        # whiskers at the corners
        r.tilt(b, dark, (s * 6.8, 17.9, -8.0), (-8, 0, s * -10), (-0.4, -4.6, -0.4), (0.8, 4.8, 0.8))
    r.c(b, void, (0, 18.8, -7.9), (8.0, 1.4, 0.8)); r.c(b, light, (0, 19.9, -8.0), (7.4, 0.9, 1.4)); j = r.bone('lip', b, (0, 18, -4)); r.c(j, hide_, (0, 16.9, -7.2), (12.2, 2.4, 3.2)); r.c(j, light, (0, 17.9, -8.3), (9.6, 1.0, 1.5)); [r.box(j, tusk, (x - 0.55, 18.0, -8.7), (1.1, h, 0.8)) for x, h in ((-3.0, 1.5), (2.6, 1.2))]
    # barnacles of crust on its back
    for i, (x, z, w) in enumerate(((-4.6, 5.6, 3.0), (-2.0, 6.6, 2.0), (5.4, 6.2, 2.4), (6.2, -5.6, 2.2))): r.c(b, crust, (x, 28.7, z), (w, 1.1, w)); r.c(b, crust, (x + 0.2, 29.4, z + 0.1), (w * 0.55, 0.8, w * 0.55))
    for i, (x, yy, w) in enumerate(((-3.6, 24.6, 3.4), (-1.2, 26.4, 2.2), (4.2, 19.4, 2.8), (2.4, 21.0, 1.8))): r.c(b, crust, (x, yy, 8.0), (w, w * 0.8, 1.0)); r.c(b, crust, (x + 0.3, yy + 0.2, 8.5), (w * 0.55, w * 0.45, 0.8))
    A = ((1.6, 11, 1.1), (4.6, 12, 1.2), (7.6, 10.5, 1.0), (10.8, 12, 1.2), (13.8, 10, 1.0))
    for s, side in ((-1, 'right'), (1, 'left')):
        for which, y, turn, rows in (('top', 28 if s < 0 else 29, 50, A), ('middle', 24 if s < 0 else 25, 65, A[:1] + A[2:4]), ('bottom', 19 if s < 0 else 20, 70, A[1:2] + A[3:4])): n = r.bone(f'{side}_{which}_bristle', b, (s * 8, y, -8), (0, 0, s * turn)); strands(r, n, s, (s * 8, y, -8), [(z, L * (1 if which == 'top' else 0.8), w) for z, L, w in rows], straw, 310)
        x = s * 4.0; L = r.bone(f'{side}_leg', None, (x, 16, 0)); r.c(L, dark, (x, 14.6, 0), (4.4, 3.2, 4.4)); r.c(L, hide_, (x, 11.2, 0), (3.0, 5.0, 3.0)); r.c(L, crust, (x, 8.6, 0), (3.8, 2.2, 3.8)); r.c(L, crust, (x, 8.8, -1.9), (2.4, 2.8, 0.9)); r.c(L, crust, (x, 5.0, 0), (2.8, 5.6, 2.8)); r.c(L, hot, (x, 2.4, 0), (3.6, 2.2, 3.6))
        for i in (-1, 0, 1): r.tilt(L, hot, (x + i * 0.9, 0, -0.4), (0, i * -20, 0), (-0.85, 0, -3.6 + 0.6 * abs(i)), (1.7, 1.5, 4.2 - 0.6 * abs(i)))
        r.tilt(L, hot, (x, 0, 1.0), (0, 0, 0), (-0.8, 0, 0), (1.6, 1.4, 2.0))
    return r


def walker_baby(name, cold=False):
    """a pebble with feet, astonished by everything"""
    r = Fine(name, 4); c = CHILL if cold else LAVA_; hide_ = skin(c, 321, 0.6, rough=0.1); light = skin(c, 322, 0.76, rough=0.08); dark = skin(c, 323, 0.36, rough=0.1); crust = charred(CRUST, seed=324, base=0.5); hot = charred(CRUST, None if cold else (FIRE, 2.4, 0.08, 0.8, 9), seed=325, base=0.42); void = plain('100608'); straw = FROSTSTRAW if cold else STRAW
    b = r.bone('body', None, (0, 7.25, 0)); r.c(b, hide_, (0, 7.6, 0), (7.0, 6.6, 7.6)); r.c(b, hide_, (0, 7.1, 0), (7.5, 4.4, 6.4)); r.c(b, dark, (0, 4.2, 0), (5.8, 0.6, 6.0))
    for s in (1, -1): r.c(b, void, (s * 2.2, 7.9, -3.85), (2.0, 2.2, 0.4)); r.c(b, plain('fff6e4'), (s * 1.75, 8.5, -4.0), (0.7, 0.7, 0.3)); r.c(b, plain('5a2420'), (s * 2.4, 7.2, -4.0), (0.9, 0.5, 0.3)); r.tilt(b, light, (s * 2.2, 9.6, -3.9), (0, 0, s * 16), (-1.2, -0.3, -0.3), (2.4, 0.6, 0.7)); r.c(b, light, (s * 3.1, 6.0, -3.8), (1.0, 0.8, 0.4))
    r.c(b, void, (0, 5.75, -3.9), (2.0, 0.45, 0.4)); [r.tilt(b, void, (s * 0.95, 5.75, -3.9), (0, 0, s * 38), (0 if s > 0 else -0.7, -0.2, -0.2), (0.7, 0.4, 0.4)) for s in (1, -1)]; r.c(b, light, (0, 5.0, -3.9), (3.0, 0.6, 0.8))
    def m(f): return tone(f, 0.1 + 0.95 * np.clip((f.y - 11) / 3.4, 0, 1), straw, ao=0.0)
    for i, z in ((0, 2), (1, 0), (2, -2)):
        n = r.bone(f'bristle{i}', b, (0, 11.5, z))
        for x, h, a in (((-2.2, 2.4, 14), (0.2, 3.2, -6), (2.3, 2.2, -18)), ((-1.2, 3.4, 10), (1.3, 3.0, -12)), ((-2.0, 2.2, 18), (0.1, 2.8, 4), (2.1, 2.5, -14)))[i]: t = r.tilt(n, m, (x, 10.7, z), (0, 0, a), (-0.4, 0, -0.4), (0.8, h * 0.6, 0.8)); r.tilt(t, m, (x, 10.7 + h * 0.55, z), (0, 0, a), (-0.25, 0, -0.25), (0.5, h * 0.55, 0.5))
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 1.5; L = r.bone(f'{side}_leg', None, (x, 4, 0)); r.c(L, dark, (x, 3.2, 0), (2.0, 1.8, 2.0)); r.c(L, crust, (x, 1.8, 0), (1.6, 1.4, 1.6)); [r.tilt(L, hot, (x + i * 0.4, 0, -0.2), (0, i * -18, 0), (-0.55, 0, -1.9), (1.1, 1.1, 2.5)) for i in (-1, 1)]
    return r


def variant(f, name, of, **kw):
    r = f(name, **kw); r.body_of = of; return r


def strider(): return walker('strider')
def strider_cold(): return variant(walker, 'strider_cold', 'strider', cold=True)
def strider_baby(): return walker_baby('strider_baby')
def strider_cold_baby(): return variant(walker_baby, 'strider_cold_baby', 'strider_baby', cold=True)


# how the game turns the spears, for the pictures
POSE = dict(blaze={**{f'part{i}': dict(r=(0, math.degrees(math.atan2(p[0], p[2])), 0)) for i, p in enumerate(SPEARS)}, **{f'spear{i}': dict(r=((-12, 10, -14)[i // 4], 0, 0)) for i in range(12)}})
ALL = dict(blaze=blaze, strider=strider, strider_cold=strider_cold, strider_baby=strider_baby, strider_cold_baby=strider_cold_baby); TAGS = dict(blaze=('eyes', 'heart'))
if __name__ == '__main__': run(ALL, sys.argv[1:], TAGS)
