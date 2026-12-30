"""The Void: what was there before the first block. It has no legs, it comes out of the floor; it has no face, there is a hole full of teeth, and at the bottom of it the last star. Between its ribs
hang what is left of the worlds that it has eaten, and in one of them there is still a light on. Four units are a block. python3 body.py <folder> [move ...]"""
import math, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).resolve().parents[1] / 'deep_art')]
from life_dread import *
NIGHT = ramp('0c0c12 1a1a25 2c2c3c 44445a 60607a 82829c a8a8c0'); ASH = ramp('24242c 42424e 66667a 9090a2 bcbcca e4e4ec'); BLOOD = ramp('3a0208 7a0a14 c81824 ff4a40 ffc0a8'); STAR = ramp('6a7090 a8b0d0 e4eaff ffffff ffffff')
DIRT = ramp('1c1512 2e231d 45352b 5c483a 74604e'); GRASS = ramp('1a2416 2a3a22 3e5230 566c40 728a56'); PLANK = ramp('2a2018 43342a 60503e 7e6c54 9c8a70'); ROCK = ramp('1c1d20 303236 4a4c52 686b72 8a8d94'); LEAF = ramp('121c12 1e2e1c 2e442a 42603a'); WARM = ramp('8a3c08 d87818 ffc050 fff0b0'); OLDGOLD = ramp('2c2210 4e3c1a 7a602a a88a44 d2b870')


def blocky(colours, seed=1, base=0.5, top=None, step=1.0):
    """a piece of some world: square grains, and turf on top if there was any"""
    def m(f):
        q = noise(np.stack([np.floor(f.x / step), np.floor(f.y / step), np.floor(f.z / step)], -1), 1.0, seed); rgb, a, _ = tone(f, base + 0.34 * (q - 0.5), colours, steps=6, ao=0.12)
        if top is not None and f.side != 'd': turf = (f.side == 'u') | (f.v < 0.34 + 0.2 * (noise(np.stack([f.x, 0 * f.x, f.z], -1), 0.8, seed + 2) - 0.5)); rgb = np.where(turf[..., None], tone(f, 0.55 + 0.3 * (q - 0.5), top, steps=5, ao=0)[0], rgb)
        return rgb, a, None
    return m


def abyss(cx, cy, R):
    """the bottom of its face: black, and one small light very far away"""
    def m(f):
        d = np.hypot(f.x - cx, f.y - cy); rgb = np.zeros((*d.shape, 3)) + (2, 2, 4); ring = np.abs(d - R * 0.62) < 0.35; rgb = np.where(ring[..., None], np.array([38, 3, 8.0]), rgb); star = d < 0.62; near = np.exp(-(d / 1.5) ** 2)
        g = np.clip(near * 150 + star * 255, 0, 255); col = np.where(star[..., None], 255.0, np.array([170, 185, 235.0])); return np.where(star[..., None], 255.0, rgb), np.full(d.shape, 255.0), (np.broadcast_to(col, rgb.shape), g)
    return m


def hem(mat):
    """cloth into which the red of the floor climbs"""
    def m(f):
        rgb, a, _ = mat(f); q, on, _, _ = seams(f, BLOOD, 7, 0.022, 0.6, 77); low = np.clip(1 - (f.y - 1) / 15, 0, 1); keep = (on > 0) & (noise(f.p, 4.5, 78) < 0.2 + 0.75 * low); g = np.where(keep, 255.0 * (0.5 + 0.5 * low), 0); return np.where(keep[..., None], q, rgb), a, (q, g)
    return m


SHREDS = []


def broken(mat, much, seed=5):
    """a skin with something behind it that wants out: the cracks are wide, and it is not dark in them"""
    def m(f):
        rgb, a, g = mat(f); q, on, _, _ = seams(f, BLOOD, 6.5 - 1.5 * much, 0.013 + 0.012 * much, 1.0, 90); on = (on > 0) & (noise(f.p, 9, 91) < 0.4 + 0.3 * much); hot = noise(f.p, 3.4, seed + 92); lost = (noise(f.p, 6.5, 93) > 0.86 - 0.13 * much)
        near = noise(f.p, 6.5, 93) > 0.82 - 0.13 * much; rgb = np.where(near[..., None], rgb * 0.45, rgb); rgb = np.where(lost[..., None], np.array([6, 3, 6.0]), rgb); on = on & ~lost; heat = np.array([255, 58, 30.0]) * (0.7 + 0.3 * hot)[..., None] + np.array([0, 150, 120.0]) * (np.clip(hot - 0.6, 0, 1) * 2.0)[..., None]
        col = np.where(on[..., None], heat, 0 if g is None else g[0]); gl = np.where(on, 210.0 + 45 * hot, 0 if g is None else np.where(lost, 0, g[1])); return np.where(on[..., None], heat, rgb), a, (col, gl)
    return m


def the_void(moves=True, stage=1):
    r = Fine('the_void' + ('' if stage == 1 else f'_{stage}'), 2, 3.3); night = flesh(NIGHT, seed=11, base=0.44); low = flesh(NIGHT, seed=13, base=0.3); vein = flesh(NIGHT, veins=(BLOOD, 5, 0.034, 0.75, 5), seed=11, base=0.42); deep = flesh(MAW, seed=17, base=0.4); bone = charred(ASH, seed=19, base=0.52, rough=0.24); tooth = charred(TEETH, seed=23, base=0.62); wet = hem(cloth(NIGHT, 29, 0.42, 3.0)); blood = fire(BLOOD, 0.6, 31); star = fire(STAR, 0.7, 37)
    if stage > 1: night, low, vein, bone, wet = (broken(q, 0.35 if stage == 2 else 1.0, 5 + i) for i, q in enumerate((night, low, vein, bone, wet)))
    SHREDS.clear()
    def rag(p, at, w, L, rx=0, rz=0, ry=0, wide=2.4, least=0.5):
        n = f'rag{len(SHREDS)}'; SHREDS.append(n); r.bone(n, p, at, (rx, ry, rz)); r.box(n, rags(wet, L, at[1], 300 + len(SHREDS), wide, least), (at[0] - w / 2, at[1] - L, at[2] - 0.3), (w, L, 0.6)); return n
    r.bone('root', None, (0, 0, 0)); r.bone('pool', 'root', (0, 0, 0)); r.bone('skirt', 'root', (0, 0, 2)); r.bone('body', 'root', (0, 18, 2))
    # it comes out of the floor like cloth out of water, and that stays on the floor when it bends down
    for ring, (rad, y, L, n, lean) in enumerate(((5.4, 27, 29, 9, 14), (7.6, 21, 25, 11, 30), (10.5, 13, 21, 14, 50))):
        for i in range(n):
            a = 360 * (i + 0.5 * ring) / n; s, c = math.sin(math.radians(a)), math.cos(math.radians(a)); k = r.bone(f'turn{ring}_{i}', 'skirt', (0, y, 2), (0, a, 0)); m = rag(k, (0, y, 2 - rad), 6.4 + ring * 1.6, L + (i * 7 % 5), -lean, 0, 0, 2.6, 0.7)
    r.c('body', low, (0, 17, 2), (10, 14, 8)); r.c('body', night, (0, 25, 2.6), (11, 6, 9))
    for i in range(8): y = 23 + i * 3.7; r.c('body' if i < 2 else 'body', bone, (0, y, 6.4), (4.4, 2.5, 4)); r.tilt('body', bone, (0, y, 8), (-38 - i * 3, 0, 0), (-0.8, -0.8, 0), (1.6, 1.6, 5.4 + (i % 3) * 1.4))
    # the cage
    r.bone('chest', 'body', (0, 31, 4)); r.c('chest', deep, (0, 40, 7.4), (22, 24, 0.8))
    for sd in (-1, 1): r.c('chest', low, (sd * 11.4, 40, 5), (1.6, 25, 5))
    for n, sd in (('r_ribs', -1), ('l_ribs', 1)):
        r.bone(n, 'chest', (sd * 11, 41, 5))
        for i in range(7):
            y = 51 - i * 3.6; q = (0.86, 0.98, 1.06, 1.08, 1.0, 0.88, 0.7)[i]; r.c(n, bone, (sd * 6.4, y, 6.4), (11, 1.7, 1.8)); a = r.tilt(n, bone, (sd * 11.6, y, 6.4), ((3 - i) * 2.6, sd * -9, 0), (-1, -0.95, -11 * q), (2, 1.9, 11.6 * q)); b = r.tilt(a, bone, (sd * 11.6, y, 6.4 - 10.4 * q), (4, sd * 52, 0), (-0.85, -0.85, -8.4 * q), (1.7, 1.7, 8.8 * q)); r.tilt(b, tooth, (sd * 11.6, y, 6.4 - 18.4 * q), (10, sd * 24, 0), (-0.55, -0.55, -4), (1.1, 1.1, 4.4))
    # what it has eaten: three small worlds on threads, and in one house the light is on
    r.bone('worlds', 'chest', (0, 52, 0)); r.box('worlds', deep, (-5.2, 45, -0.2), (0.4, 7, 0.4)); r.box('worlds', deep, (4.8, 41, 0.8), (0.4, 11, 0.4)); r.box('worlds', deep, (-1.2, 34, 1.8), (0.4, 18, 0.4))
    w = r.bone('world0', 'worlds', (-5, 46, 0), (0, 24, 9)); turf = blocky(DIRT, 3, 0.5, GRASS); r.c(w, turf, (-5, 40.4, 0), (7, 2.6, 6.4)); r.c(w, blocky(DIRT, 5, 0.4), (-5, 38.4, 0), (4.6, 1.8, 4.2)); r.c(w, blocky(PLANK, 7), (-5.6, 43, 0.2), (3.6, 2.8, 3.4))
    for sd in (-1, 1): r.tilt(w, blocky(ROCK, 9, 0.36), (-5.6, 46.4, 0.2), (0, 0, sd * 48), (-0.3, -3.2, -2.1), (0.7, 3.4, 4.2))
    r.box(w, fire(WARM, 0.75, 41), (-6.1, 42.6, -1.7), (1, 1.1, 0.3)); r.c(w, blocky(PLANK, 8, 0.3), (-2.7, 42.8, -1), (0.8, 2.6, 0.8)); r.c(w, blocky(LEAF, 11), (-2.7, 45, -1), (2.8, 2.6, 2.8))
    w = r.bone('world1', 'worlds', (5, 42, 1), (6, -18, -14)); r.c(w, blocky(ROCK, 13), (5, 37, 1), (6.4, 2.8, 5.6)); r.c(w, blocky(OLDGOLD, 14), (3.8, 40, 1.4), (1.6, 3.6, 1.6)); r.c(w, blocky(OLDGOLD, 15), (6.6, 39.4, 0.2), (1.6, 2.2, 1.6)); r.tilt(w, blocky(OLDGOLD, 16), (3.8, 41.8, 1.4), (0, 0, -24), (-1.2, 0, -1.2), (2.4, 0.9, 2.4))
    w = r.bone('world2', 'worlds', (-1, 35, 2), (-8, 40, 16)); r.c(w, turf, (-1, 30.6, 2), (5, 2.4, 5)); r.c(w, blocky(PLANK, 18, 0.3), (-1, 33, 2), (1, 3, 1)); r.c(w, blocky(LEAF, 19), (-1, 35.4, 2), (3.6, 2.8, 3.6))
    r.bone('core', 'chest', (0, 43, 1)); r.tilt('core', star, (0, 43, 1), (45, 45, 0), (-1.5, -1.5, -1.5), (3, 3, 3)); r.tilt('core', blood, (0, 43, 1), (20, 10, 45), (-1, -1, -1), (2, 2, 2))
    # shoulders like a yoke, torn above
    r.c('chest', night, (0, 54.6, 4), (30, 7, 11)); r.c('chest', vein, (0, 58.6, 4.4), (21, 4, 9)); r.c('chest', low, (0, 51, 5), (24, 2.4, 9))
    for sd in (-1, 1):
        r.c('chest', night, (sd * 16, 55, 3.4), (9, 9, 10)); r.c('chest', bone, (sd * 17.4, 59, 3.4), (6, 3, 8))
        for i in range(4): r.tilt('chest', bone, (sd * (9 + i * 3.4), 59 - i * 0.6, 6 - i), (-22 + i * 5, 0, sd * (-10 - i * 13)), (-0.9, 0, -0.9), (1.8, 7.4 - i * 0.6, 1.8))
        rag('chest', (sd * 9, 54, 9.6), 11, 26, 9, sd * -5); rag('chest', (sd * 13.5, 52, -1.6), 7, 15, -4, sd * 4)
    rag('chest', (0, 56, 9.9), 12, 34, 11)
    # the head: a hood of night around a hole
    r.bone('neck', 'chest', (0, 57, 0), (20, 0, 0)); r.c('neck', night, (0, 58.6, -4), (9, 8, 11)); r.c('neck', bone, (0, 63, -3), (3, 1.6, 9))
    r.bone('head', 'neck', (0, 60, -9), (-14, 0, 0)); cy, cz, R = 61, -16, 8.8
    r.c('head', night, (0, cy + 0.6, cz + 7.6), (19, 19, 4)); r.c('head', low, (0, cy + 1.4, cz + 10.8), (13.6, 14, 4)); r.c('head', abyss(0, cy, R), (0, cy, cz + 5), (16, 16, 0.6))
    for i in range(16):
        a = 360 * i / 16; s, c = math.sin(math.radians(a)), math.cos(math.radians(a)); x, y = c * R, cy + s * R
        r.tilt('head', night if i % 2 else vein, (x, y, cz), (0, 0, -a), (-0.8, -2.1, -0.6), (3.2, 4.2, 6.4)); r.tilt('head', low, (x, y, cz + 2.6), (0, 0, -a), (-2, -1.9, -1), (1.6, 3.8, 4))
        if i not in (3, 4): r.tilt('head', bone, (c * (R + 2.2), cy + s * (R + 2.2), cz + 1.6), (0, 0, -a), (-0.4, -1.3, -1.2), (2.2 + (i * 5 % 3), 2.6, 3))
    for row, (z, n, rad, L0, tip) in enumerate(((cz - 0.2, 21, R - 0.7, 2.5, 0), (cz + 1.6, 17, R - 0.8, 2.3, 9), (cz + 3.4, 13, R - 0.9, 1.9, 17))):
        for i in range(n): a = 360 * (i + 0.5 * row) / n; s, c = math.sin(math.radians(a)), math.cos(math.radians(a)); L = L0 * (0.55 + 0.75 * ((i * 7 + row * 3) % 5) / 4); k = r.tilt('head', tooth, (c * rad, cy + s * rad, z), (0, -14, -a), (-L, -0.5 + row * 0.05, -0.45), (L, 1 - row * 0.1, 0.9)); r.tilt(k, tooth, (c * rad - L * 1, cy + s * rad, z), (0, -20, 0), (-L * 0.62, -0.26, -0.26), (L * 0.68, 0.52, 0.52))
    # hair that is no hair: what runs from the hole
    for i, (x, L) in enumerate(((-5.4, 13), (-2.6, 18), (0.6, 22), (3.4, 16), (5.8, 11))): rag('head', (x, cy - R - 0.4 + abs(x) * 0.24, cz + 1.4), 2.7, L, 16, x * -0.6, 0, 1.3, 0.35)
    # a crown of what is left of other skies
    r.bone('halo', 'head', (0, 74, cz + 9)); H_ = (turf, blocky(ROCK, 51), blocky(PLANK, 52), turf, blocky(OLDGOLD, 53), blocky(ROCK, 54, 0.36), turf, blocky(PLANK, 55), blocky(ROCK, 56, 0.6), blocky(LEAF, 57))
    for i, m in enumerate(H_): a = math.radians(36 * i); q = 2.2 + (i * 7 % 4) * 0.55; x, y, z = math.cos(a) * 12.6, 73 + (i * 5 % 4) * 1.5 + 2.2 * math.sin(a * 2), cz + 9 + math.sin(a) * 12.6; r.tilt('halo', m, (x, y, z), (i * 47 % 90, i * 71 % 90, i * 29 % 90), (-q / 2, -q / 2, -q / 2), (q, q, q), name=f'piece{i}')
    # two arms on which it leans, with one bone too many in the fingers
    for n, sd in SIDES:
        x = sd * 19; a = r.bone(f'{n}_arm', 'chest', (sd * 18, 55, 2), (-26, 0, sd * -40)); r.c(a, night, (x, 44, 2), (7.4, 23, 7.4)); r.c(a, vein, (x - sd * 3.2, 45, 0.4), (2.4, 17, 5)); r.c(a, bone, (x + sd * 3.4, 47, 2), (1.6, 14, 4)); r.c(a, bone, (x, 32, 2.6), (6, 5.4, 6.4)); r.tilt(a, bone, (x, 32, 4.8), (-50, 0, sd * 10), (-1.1, -1.1, 0), (2.2, 2.2, 9))
        rag(a, (x, 52, 5.8), 9, 26, 10, 0); rag(a, (x + sd * 3.9, 52, 2), 9, 24, 0, sd * -6, 90); rag(a, (x - sd * 1, 38, 5.4), 7, 14, 8, 0)
        f = r.bone(f'{n}_fore', a, (x, 32, 2), (-14, 0, sd * 46)); r.c(f, night, (x, 18, 2), (6, 27, 6)); r.c(f, bone, (x, 19, -1.2), (2.6, 21, 1.4)); r.c(f, vein, (x + sd * 2.4, 22, 2.6), (2, 15, 4.6)); rag(f, (x, 30, 4.8), 7.6, 24, 7); rag(f, (x + sd * 3.1, 28, 2), 7, 17, 0, sd * -4, 90)
        h = r.bone(f'{n}_hand', f, (x, 5, 2), (-34, 0, sd * -4)); r.c(h, night, (x, 2.4, 1.6), (9, 7, 4)); r.c(h, bone, (x, 2.6, 3.7), (6.6, 6, 1))
        for i in range(5):
            thumb = i == (4 if sd < 0 else 0); u = (i - 2) * 1.95; L = (7, 8.6, 9.4, 8.6, 7)[i]; p = (x + u, 2.6 if thumb else -0.8, 1.4); q = r.bone(f'{n}_f{i}', h, p, (-10, 0, (i - 2) * -8 + (sd * 40 if thumb else 0)))
            r.c(q, night, (p[0], p[1] - L / 2, p[2]), (2, L, 2.1)); r.c(q, bone, (p[0], p[1] - L, p[2]), (2.5, 2, 2.5)); q2 = r.bone(f'{n}_g{i}', q, (p[0], p[1] - L, p[2]), (34, 0, 0)); r.c(q2, night, (p[0], p[1] - L * 1.42, p[2]), (1.6, L * 0.86, 1.7)); q3 = r.tilt(q2, tooth, (p[0], p[1] - L * 1.84, p[2]), (30, 0, 0), (-0.7, -5.6, -0.7), (1.4, 6, 1.4)); r.tilt(q3, tooth, (p[0], p[1] - L * 1.84 - 5.2, p[2]), (16, 0, 0), (-0.4, -3.2, -0.4), (0.8, 3.4, 0.8))
    # four more, thin, folded over its back like the legs of something that waits
    for n, sd in SIDES:
        for k, (y, z, up, over, L1, L2) in enumerate(((57, 7, -146, 128, 23, 34), (52, 8, -112, 104, 22, 32))):
            b = r.bone(f'{n}_b{k}', 'chest', (sd * 11, y, z), (-16 + k * 6, sd * (12 + k * 10), sd * up)); r.c(b, night, (sd * 11, y - L1 / 2, z), (2.6, L1, 2.6)); r.c(b, bone, (sd * 11, y - L1, z), (3.2, 3, 3.2)); c = r.bone(f'{n}_c{k}', b, (sd * 11, y - L1, z), (-16, 0, sd * over)); r.c(c, night, (sd * 11, y - L1 - L2 / 2, z), (2, L2, 2)); r.c(c, bone, (sd * 11, y - L1 - L2, z), (2.4, 2, 2.4))
            h = r.bone(f'{n}_d{k}', c, (sd * 11, y - L1 - L2, z), (-12, 0, sd * 10))
            for i in range(4): r.tilt(r.tilt(h, night, (sd * 11 + (i - 1.5) * 0.8, y - L1 - L2 - 0.6, z), (6 - i * 4, 0, (i - 1.5) * 15), (-0.4, -6, -0.4), (0.8, 6.2, 0.8)), tooth, (sd * 11 + (i - 1.5) * 0.8, y - L1 - L2 - 6.4, z), (-22, 0, 0), (-0.32, -5.4, -0.32), (0.64, 5.6, 0.64))
    if moves: import motions; motions.give(r)
    return r



def shard(k):
    """a piece of an eaten world, as it throws them: around the point that flies"""
    r = Fine(f'shard{k}', 2, 1.0); turf = blocky(DIRT, 3 + k, 0.5, GRASS); r.bone('root', None, (0, 0, 0)); r.bone('all', 'root', (0, 0, 0), (18, 30, 12))
    if k == 0: r.c('all', turf, (0, -1, 0), (12, 5, 11)); r.c('all', blocky(DIRT, 5, 0.4), (0.6, -4.4, 0), (8, 3, 7)); r.c('all', blocky(PLANK, 7), (-1.6, 4, 0), (6, 5, 6)); r.c('all', blocky(ROCK, 9, 0.36), (-1.6, 7.2, 0), (7.4, 1.6, 7.4)); r.box('all', fire(WARM, 0.75, 41), (-2.6, 3, -3.3), (1.8, 2, 0.4)); r.c('all', blocky(LEAF, 11), (3.8, 3.4, 2), (3.4, 4, 3.4))
    if k == 1: r.c('all', blocky(ROCK, 13), (0, -1, 0), (12, 6, 10)); r.c('all', blocky(ROCK, 15, 0.4), (-0.8, -4.8, 0.6), (7, 3, 6)); r.c('all', blocky(OLDGOLD, 14), (-2.6, 4.6, 1), (3, 6, 3)); r.c('all', blocky(OLDGOLD, 15), (3, 3.6, -1), (3, 4, 3))
    if k == 2: r.c('all', turf, (0, -1, 0), (11, 4.6, 11)); r.c('all', blocky(DIRT, 6, 0.4), (0, -4.2, 0), (6.6, 3, 6.6)); r.c('all', blocky(PLANK, 18, 0.3), (0, 3.4, 0), (2, 5, 2)); r.c('all', blocky(LEAF, 19), (0, 7.4, 0), (7.4, 5, 7.4))
    r.anim('idle', 40, {'all': [(0, (0, 0, 0), 'l'), (40, (360, 360, 0), 'l')]}, loop=True); return r


if __name__ == '__main__':
    out = Path(sys.argv[1]); r = the_void(False); r.paint(); print(r.tex, len(r.boxes), 'boxes')
    r.sheet(out / 'void.png', ((22, 6), (90, 4), (200, 14)), size=(560, 640), bg=(38, 38, 46)); r.render(8, -4, (620, 620), zoom=22, center=(0, 60, -10), bg=(38, 38, 46)).save(out / 'face.png')
