"""What was inside of The Void all the time, and what crawls out of it. The shadow is taller than its skin was: a long pale face that smiles, a body that is a second mouth from the throat to the belly, six arms,
and behind its head a sun that has gone out. Four units are a block and a bit, as in body.py. python3 shadow.py <folder>"""
import math, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).resolve().parents[1] / 'deep_art')]
from life_dread import *
from body import blocky, NIGHT, BLOOD, STAR, ASH, SIDES
PITCH = ramp('030305 08080d 101018 1a1a26 282838 3c3c50'); PALE = ramp('5c5650 8c857b b8b0a2 dcd6c8 f2eee4'); GORE = ramp('1a0205 420610 80101a c4242a ff6a50'); EMBER = ramp('8a0a14 e02a1c ff8a4a ffe0b0 ffffff')


def lit(mat, k=0.35, c=(120, 26, 34)):
    """the light of the dead sun on its edges, hardly more than a guess"""
    def m(f):
        rgb, a, g = mat(f); e = np.minimum(np.minimum(f.u, 1 - f.u) * max(f.w, 1), np.minimum(f.v, 1 - f.v) * max(f.h, 1)) if hasattr(f, 'w') else np.minimum(np.minimum(f.u, 1 - f.u), np.minimum(f.v, 1 - f.v)) * 12
        q = np.clip(1 - e / 1.1, 0, 1)[..., None] * k * (f.side != 'd'); return rgb * (1 - q) + np.array(c, float) * q, a, g
    return m


def face(cy):
    """a face that somebody drew who had only heard of faces"""
    def m(f):
        n = noise(f.p, 5, 3); rgb, a, _ = tone(f, 0.62 + 0.24 * (n - 0.5) - 0.1 * np.clip((np.abs(f.x) - 3.5) / 3, 0, 1), PALE, steps=8, ao=0.16); g = np.zeros(f.x.shape); col = np.zeros_like(rgb)
        if f.side != 'n': return rgb * 0.8, a, None
        x, y = f.x, f.y - cy; black = np.zeros(x.shape, bool)
        for sd in (-1, 1):
            ex, ey = x - sd * 3.0, y - 3.4 - 0.12 * sd; d = (ex / 1.75) ** 2 + (ey / 2.7) ** 2; rgb = np.where((d < 1.7)[..., None], rgb * 0.45, rgb); black |= d < 1
            # what runs from them
            run = np.abs(ex - 0.35 * sd * np.sin(y * 0.9)) < 0.5 - 0.02 * (3.4 - y); black |= run & (y < 3) & (y > -5.2 - sd * 1.3)
            p = np.hypot(ex + sd * 0.35, ey + 0.4); on = p < 0.52; g = np.where(on, 255.0, np.maximum(g, np.exp(-(p / 0.9) ** 2) * 120 * (d < 1))); col = np.where((p < 1.8)[..., None], np.array([255, 236, 220.0]), col)
        black |= (np.abs(np.abs(x) - 0.55) < 0.28) & (np.abs(y + 0.9) < 0.75)
        # the smile goes further than the face would allow
        curve = -5.6 + 0.135 * x ** 2; wide = np.where(np.abs(x) < 5.6, 1.7 - 0.036 * x ** 2, 0); slit = np.abs(y - curve) < wide; teeth = slit & (np.abs(((x / 1.0) % 1) - 0.5) < 0.3) & (np.abs(y - curve) > 0.3) & (np.abs(y - curve) < wide - 0.25); black |= slit & ~teeth
        rgb = np.where(teeth[..., None], np.array([214, 204, 178.0]) * (0.7 + 0.3 * np.clip(np.abs(y - curve) / 1.4, 0, 1))[..., None], rgb)
        crack = (np.abs(x - 1.4 - 0.8 * np.sin(y * 1.7) - 0.25 * (y - 6)) < 0.2) & (y > 5.4) | (np.abs(y - 1.2 - 0.6 * np.sin(x * 2.1) - 0.4 * (x + 5)) < 0.18) & (x < -4.2); black |= crack
        rgb = np.where(black[..., None], np.array([5, 4, 6.0]), rgb); return rgb, a, (col, g)
    return m


def eye(cy):
    """what looks out of its chest"""
    def m(f):
        x, y = f.x / 2.5, (f.y - cy) / 3.0; d = np.hypot(x, y); lid = np.abs(x) > 1.02 * np.sqrt(np.clip(1 - y * y, 0, 1)); an = np.arctan2(y, x); vein = np.abs(np.sin(an * 5 + 3 * np.sin(d * 7))) < 0.16 + 0.1 * d
        col = np.where((d < 0.62)[..., None], np.array([255, 74, 30.0]) + np.clip(1 - np.abs(d - 0.34) / 0.2, 0, 1)[..., None] * np.array([0, 150, 110.0]), np.array([214, 178, 160.0])); col = np.where((vein & (d > 0.62))[..., None], np.array([190, 14, 20.0]), col)
        pupil = (np.abs(x) < 0.13 * (1 - np.clip(np.abs(y) / 0.62, 0, 1))+0.03) & (np.abs(y) < 0.6); col = np.where(pupil[..., None], 0.0, col); col = np.where(lid[..., None], np.array([30, 3, 6.0]), col)
        if f.side != 'n': return np.zeros((*f.x.shape, 3)) + (30, 3, 6), np.full(f.x.shape, 255.0), None
        return col, np.full(f.x.shape, 255.0), (col, np.where(pupil | lid, 0, 235.0))
    return m


def corona(cx, cy, R):
    """white where it touches the black, red where it ends"""
    def m(f):
        d = np.hypot(f.x - cx, f.y - cy) - R + 1.1 * (noise(f.p, 1.6, 9) - 0.5); q = np.clip(d / 6.5, 0, 1); col = np.stack([np.interp(q, (0, .12, .4, 1), v) for v in ((255, 255, 224, 90), (244, 170, 36, 4), (224, 90, 22, 12))], -1); a = np.where(noise(f.p, 1.2, 5) < 0.2 + 0.62 * q ** 1.4, 0.0, 255.0)
        return col * 0.5, a, (col, np.where(a > 0, 255.0 * (1 - 0.5 * q), 0))
    return m


SHREDS = []


def the_shadow(moves=True):
    r = Fine('the_shadow', 2, 3.3); ink = lit(flesh(PITCH, seed=11, base=0.42)); dim = flesh(PITCH, seed=13, base=0.3); vein = lit(flesh(PITCH, veins=(BLOOD, 6, 0.026, 0.8, 5), seed=11, base=0.4)); gore = flesh(GORE, seed=17, base=0.3); bone = charred(ASH, seed=19, base=0.4, rough=0.24); tooth = charred(TEETH, seed=23, base=0.72)
    hair = cloth(PITCH, 29, 0.4, 1.6); ember = fire(EMBER, 0.85, 31); star = fire(STAR, 0.8, 37); nail = charred(TEETH, seed=27, base=0.5); void = lambda f: (np.zeros((*f.x.shape, 3)) + (2, 1, 3), np.full(f.x.shape, 255.0), None)
    SHREDS.clear()
    def rag(p, at, w, L, rx=0, rz=0, ry=0, wide=1.7, least=0.3, mat=hair, thick=0.5):
        n = f'rag{len(SHREDS)}'; SHREDS.append(n); r.bone(n, p, at, (rx, ry, rz)); r.box(n, rags(mat, L, at[1], 300 + len(SHREDS), wide, least), (at[0] - w / 2, at[1] - L, at[2] - thick / 2), (w, L, thick)); return n
    r.bone('root', None, (0, 0, 0)); r.bone('pool', 'root', (0, 0, 0)); r.bone('skirt', 'root', (0, 0, 2)); r.bone('body', 'root', (0, 26, 2))
    # below the hips it is only what one tears when one tears the dark
    for ring, (rad, y, L, n, lean) in enumerate(((2.6, 33, 30, 7, 5), (4.0, 27, 27, 9, 15), (5.6, 19, 21, 11, 34))):
        for i in range(n):
            a = 360 * (i + 0.5 * ring) / n; k = r.bone(f'turn{ring}_{i}', 'skirt', (0, y, 2), (0, a, 0)); rag(k, (0, y, 2 - rad), 3.6 + ring * 1.3, L + (i * 7 % 6), -lean, 0, 0, 1.4, 0.35)
    # a waist that one could span
    r.c('body', dim, (0, 28, 2), (7, 12, 5.4)); r.c('body', ink, (0, 38, 2.4), (6, 12, 5))
    for i in range(12): y = 24 + i * 4.1; r.c('body' if i < 5 else 'body', bone, (0, y, 5.6), (2.8, 2.4, 2.6)); r.tilt('body', bone, (0, y, 6.6), (-46 + i * 1.5, 0, 0), (-0.6, -0.6, 0), (1.2, 1.2, 4.6 + (i % 3) * 1.2))
    # the second mouth: two halves of a chest, with teeth where they meet
    r.bone('chest', 'body', (0, 44, 3)); r.c('chest', gore, (0, 60, 5.4), (15, 28, 1.2)); r.c('chest', dim, (0, 59, 6.4), (13, 29, 1.6)); r.bone('core', 'chest', (0, 61, 2)); r.c('core', eye(61), (0, 61, 2.4), (5, 6, 1.4))
    for n, sd in SIDES:
        h = r.bone(f'{n}_ribs', 'chest', (sd * 8, 59, 5.6), (0, sd * -13, 0))
        for j, (y, w, hi, dep) in enumerate(((49, 5, 9, 6), (57.5, 6.4, 8.6, 7.4), (66, 7.8, 8.8, 8))): r.c(h, ink if j != 1 else vein, (sd * (w / 2 + 0.9), y, 5.4 - dep / 2), (w, hi, dep)); r.c(h, gore, (sd * (w / 2 + 1.2), y, 5.9 - dep / 2), (w - 1, hi - 1, dep))
        for i in range(12): y = 46 + i * 2.1; L = (3.4, 5.4, 4.2, 6.6)[i % 4] * (0.75 + 0.45 * math.sin(math.pi * i / 11)); dep = 6 if y < 53 else 7.4 if y < 62 else 8; r.tilt(h, tooth, (sd * 2.4, y + (0.9 if sd > 0 else 0), 5.4 - dep - 0.3), (0, sd * 10, sd * (9 - i * 1.6)), (-L if sd > 0 else 0, -0.7, -0.7), (L, 1.4, 1.4))
        for i in range(5): y = 47 + i * 5; r.tilt(h, bone, (sd * 7.4, y, 0.5), (0, sd * -30, sd * (10 + i * 5)), (0 if sd > 0 else -4.6, -0.6, -0.6), (4.6, 1.2, 1.2))
    # shoulders like the wings of something that does not fly
    r.c('chest', ink, (0, 72.6, 3.4), (21, 5, 6.4)); r.c('chest', dim, (0, 76, 3.4), (12, 3, 6))
    for sd in (-1, 1):
        r.c('chest', ink, (sd * 13.4, 73.4, 3), (6.4, 6, 7))
        for i in range(5): r.tilt('chest', bone, (sd * (6 + i * 2.6), 75.4 - i * 0.3, 5 - i * 0.4), (-30 + i * 8, 0, sd * (-8 - i * 15)), (-0.7, 0, -0.7), (1.4, 9.6 - abs(i - 2) * 1.7, 1.4))
        rag('chest', (sd * 7, 73, 7.4), 9, 40, 6, sd * -4, 0, 1.8, 0.3); rag('chest', (sd * 12.6, 72, 6.6), 5, 30, 4, sd * -9, 0, 1.6, 0.3)
    rag('chest', (0, 74, 7.8), 9, 46, 8, 0, 0, 1.8, 0.3)
    # a neck with too many bones, and the face
    r.bone('neck', 'chest', (0, 76, 2), (10, 0, 0)); r.c('neck', ink, (0, 82, 1.6), (4.2, 14, 4.2))
    for i in range(4): r.c('neck', bone, (0, 78.4 + i * 3, 3.9), (2.4, 1.7, 1.6))
    r.bone('head', 'neck', (0, 88, 0.6), (-10, 0, 0)); cy = 96.5
    r.c('head', dim, (0, cy + 0.6, 1.6), (13.6, 20, 9)); r.c('head', ink, (0, cy + 4.4, 5.4), (11, 13, 4)); r.c('head', face(cy), (0, cy, -3.3), (12, 18, 1.6)); r.c('head', void, (0, cy - 5, -1.9), (9, 7, 1.4))
    r.bone('jaw', 'head', (0, cy - 5.6, -1)); r.c('jaw', flesh(PALE, seed=7, base=0.5), (0, cy - 8.6, -3.0), (9, 2.6, 2.6)); r.c('jaw', void, (0, cy - 7, -1.4), (7.6, 4.6, 1))
    for i in range(7): r.tilt('jaw', tooth, ((i - 3) * 1.15, cy - 7.4, -3.4), (6, 0, (i - 3) * 3), (-0.4, 0, -0.4), (0.8, 1.7 + (i * 5 % 3) * 0.5, 0.8)); r.tilt('head', tooth, ((i - 3) * 1.15, cy - 6.2, -2.7), (-4, 0, 0), (-0.4, -1.5 - (i * 3 % 3) * 0.4, -0.4), (0.8, 1.9, 0.8))
    for i, (x, z, L, w) in enumerate(((-6.6, -3, 34, 3), (6.6, -3, 31, 3), (-7.2, 0, 40, 3.4), (7.2, 0, 42, 3.4), (-6.6, 4, 38, 4), (6.6, 4, 36, 4))): rag('head', (x, cy + 9.4, z), w, L, 0, x * -0.25, 90 if abs(x) > 7 else 0, 1.2, 0.3)
    for x in (-3, 3): rag('head', (x, cy + 10.4, 6.6), 6.4, 40, 7, x * -0.5, 0, 1.3, 0.35)
    r.c('head', hair, (0, cy + 10.4, 1.6), (14.4, 1.6, 10))
    for i in range(5): rag('head', ((i - 2) * 2.7, cy + 10.6, -4.3), 2, (9, 5, 3.4, 4.6, 11)[i], -3, (i - 2) * 1.5, 0, 0.9, 0.4)
    # the sun that has gone out: black, and around it what burns still
    r.bone('halo', 'head', (0, cy + 3, 9)); c = (0, cy + 3, 9)
    for k in range(6): r.tilt('halo', void, c, (0, 0, k * 30), (-12.8, -3.5, 0), (25.6, 7, 0.7 + k * 0.02))
    burn = corona(c[0], c[1], 12.4)
    for i in range(18): r.tilt('halo', burn, c, (0, 0, 20 * i), (-2.6, 11.8, 0.1 + (i % 3) * 0.04), (5.2, 3.6 + (i * 7 % 4) * 0.7, 0.5))
    for i in range(13): a = 27.7 * i; L = (8, 4, 6, 11, 5)[i % 5]; r.tilt('halo', burn, c, (0, 0, a), (-1.1, 13, 0.2), (2.2, L, 0.4)); r.tilt('halo', burn, c, (0, 0, a + 2), (-0.5, 13 + L * 0.8, 0.24), (1, L * 0.7, 0.3))
    # two arms, and each finger is a knife
    for n, sd in SIDES:
        x = sd * 15; a = r.bone(f'{n}_arm', 'chest', (x, 73, 2)); r.c(a, ink, (x, 59, 2), (4.4, 28, 4.4)); r.c(a, vein, (x - sd * 1.7, 61, 0.6), (1.8, 21, 3.4)); r.c(a, bone, (x, 46, 2), (5.2, 4.4, 5.2)); rag(a, (x, 71, 4.6), 5.4, 26, 5, 0, 0, 1.6, 0.3)
        f = r.bone(f'{n}_fore', a, (x, 45, 2)); r.c(f, ink, (x, 29, 2), (3.8, 33, 3.8)); r.c(f, bone, (x, 29, 0.1), (1.5, 27, 0.9)); r.tilt(f, bone, (x, 44, 3.4), (38, 0, 0), (-0.7, -0.6, 0), (1.4, 1.4, 8)); rag(f, (x, 43, 3.8), 4.6, 24, 4, 0, 0, 1.5, 0.3)
        h = r.bone(f'{n}_hand', f, (x, 13, 2)); r.c(h, ink, (x, 10, 2), (6.4, 7, 3)); r.c(h, bone, (x, 10.4, 0.6), (4.6, 5, 0.6))
        for i in range(5):
            thumb = i == (4 if sd < 0 else 0); u = (i - 2) * 1.45; L = (8, 10.6, 12, 10.6, 8)[i]; p = (x + u, 10.4 if thumb else 6.8, 1.8); q = r.bone(f'{n}_f{i}', h, p, (-10, 0, (i - 2) * -8 + (sd * 40 if thumb else 0)))
            r.c(q, ink, (p[0], p[1] - L / 2, p[2]), (1.4, L, 1.5)); r.c(q, bone, (p[0], p[1] - L, p[2]), (1.8, 1.6, 1.8)); q2 = r.bone(f'{n}_g{i}', q, (p[0], p[1] - L, p[2]), (34, 0, 0)); r.tilt(q2, nail, (p[0], p[1] - L, p[2]), (0, 0, 0), (-0.55, -L * 0.95, -0.55), (1.1, L * 0.95, 1.1))
    # and four more, that were folded for a long time
    for n, sd in SIDES:
        for k, (y, z, up, over, L1, L2) in enumerate(((73, 6, -132, 96, 27, 36), (66, 7, -98, 74, 25, 34))):
            b = r.bone(f'{n}_b{k}', 'chest', (sd * 9, y, z), (-10 + k * 6, sd * (14 + k * 10), sd * up)); r.c(b, ink, (sd * 9, y - L1 / 2, z), (2.6, L1, 2.6)); r.c(b, bone, (sd * 9, y - L1, z), (3.4, 3, 3.4)); c_ = r.bone(f'{n}_c{k}', b, (sd * 9, y - L1, z), (-10, 0, sd * over)); r.c(c_, ink, (sd * 9, y - L1 - L2 / 2, z), (2.2, L2, 2.2)); rag(c_, (sd * 9, y - L1, z + 1.4), 3.4, 18, 0, 0, 0, 1.2, 0.3)
            h = r.bone(f'{n}_d{k}', c_, (sd * 9, y - L1 - L2, z), (-12, 0, sd * 10)); r.box(h, nail, (sd * 9 - 0.5, y - L1 - L2 - 15, z - 1.3), (1, 15, 2.6)); r.c(h, bone, (sd * 9, y - L1 - L2, z), (3, 3, 3))
            for i in (-1, 1): r.tilt(h, nail, (sd * 9 + i, y - L1 - L2 - 0.4, z), (0, 0, i * 24), (-0.4, -8, -0.5), (0.8, 8, 1))
    if moves: import motions; motions.shadow(r, SHREDS)
    return r


def crawler(moves=True):
    """a hand that somebody lost in there. It has learned to walk, and to be hungry"""
    r = Fine('crawler', 2, 1.0); night = lit(flesh(NIGHT, seed=11, base=0.4), 0.2); low = flesh(NIGHT, seed=13, base=0.28); vein = flesh(NIGHT, veins=(BLOOD, 5, 0.04, 0.8, 5), seed=11, base=0.4); bone = charred(ASH, seed=19, base=0.5, rough=0.24); tooth = charred(TEETH, seed=23, base=0.66); dark = lambda f: (np.zeros((*f.x.shape, 3)) + (8, 1, 3), np.full(f.x.shape, 255.0), None); spark = fire(BLOOD, 0.9, 31)
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 10, 0)); r.c('body', night, (0, 10.6, 0.6), (10, 4.4, 11)); r.c('body', vein, (0, 12.6, 1.4), (7, 1.6, 8)); r.c('body', low, (0, 11, 7.6), (7, 5, 5)); r.c('body', bone, (0, 11.4, 10.6), (3.4, 3, 3)); r.tilt('body', bone, (1.6, 12.4, 10), (0, 24, 0), (-0.6, -0.6, 0), (1.2, 1.2, 5))
    for i in range(4): r.tilt('body', bone, ((i - 1.5) * 2.4, 12.8, -3.4), (-34, 0, 0), (-0.8, 0, -0.8), (1.6, 3.4 - abs(i - 1.5) * 0.6, 1.6))
    for i in range(3): n = f'rag{i}'; r.bone(n, 'body', ((i - 1) * 2.6, 12.4, 9.4), (62, (i - 1) * 16, 0)); r.box(n, rags(cloth(NIGHT, 29, 0.36, 1.6), 9, 12.4, 40 + i, 1.2, 0.35), ((i - 1) * 2.6 - 1.5, 3.4, 9.2), (3, 9, 0.4))
    r.bone('head', 'body', (0, 10.6, -4.6), (8, 0, 0)); cy, R = 10.4, 3.9; r.c('head', dark, (0, cy, -5.4), (7, 7, 0.8)); r.c('head', spark, (0, cy, -5.9), (1, 1, 0.4))
    for i in range(12):
        a = 30 * i; s_, c_ = math.sin(math.radians(a)), math.cos(math.radians(a)); x, y = s_ * R, cy + c_ * R; r.tilt('head', night if i % 2 else vein, (x, y, -5.4), (0, 0, -a), (-1.1, -1.0, -1.7), (2.2, 2, 3)); r.tilt('head', tooth, (s_ * (R - 0.7), cy + c_ * (R - 0.7), -6.4), (0, 0, -a), (-0.45, -1.4 - (i * 5 % 3) * 0.5, -0.4), (0.9, 1.6 + (i * 5 % 3) * 0.5, 0.8))
    # five fingers, that are legs now
    for i, (x, z, yaw) in enumerate(((-4.4, -3.4, 52), (4.4, -3.4, -52), (-5, 1.4, 98), (5, 1.4, -98), (3.6, 5.6, -150))):
        q = r.bone(f'leg{i}', 'body', (x, 10.4, z), (0, yaw, 0)); L = 8.6; a = r.bone(f'up{i}', q, (x, 10.4, z), (-34, 0, 0)); r.box(a, night, (x - 1.2, 9.2, z - L), (2.4, 2.4, L)); r.c(a, bone, (x, 10.4, z - L), (3, 3, 3)); b = r.bone(f'low{i}', a, (x, 10.4, z - L), (104, 0, 0)); r.box(b, night, (x - 1, 9.4, z - L * 2 + 1), (2, 2, L - 1)); r.tilt(b, tooth, (x, 10.4, z - L * 2 + 1), (-10, 0, 0), (-0.7, -0.7, -5), (1.4, 1.4, 5))
    if moves: import motions; motions.crawl(r)
    return r


def needle():
    """what the shadow throws: one of its own bones"""
    r = Fine('needle', 2, 1.0); r.bone('root', None, (0, 0, 0)); r.c('root', charred(TEETH, seed=5, base=0.6), (0, 0, -4), (2, 2, 18)); r.c('root', charred(TEETH, seed=6, base=0.7), (0, 0, -16), (1.2, 1.2, 8)); r.c('root', flesh(PITCH, seed=7, base=0.4), (0, 0, 8), (3.4, 3.4, 8)); r.c('root', fire(BLOOD, 0.9, 31), (0, 0, -11), (2.6, 2.6, 1))
    for i in range(3): r.tilt('root', flesh(PITCH, seed=8 + i, base=0.4), (0, 0, 9), (0, 0, i * 60), (-3.4, -0.4, -2), (6.8, 0.8, 7))
    r.anim('idle', 40, {'root': [(0, (0, 0, 0), 'l'), (40, (0, 0, 360), 'l')]}, loop=True); return r


if __name__ == '__main__':
    out = Path(sys.argv[1]); r = the_shadow(False); r.paint(); print(r.tex, len(r.boxes), 'boxes', len(SHREDS), 'rags')
    r.sheet(out / 'shadow.png', ((18, 6), (60, 4), (200, 14)), size=(560, 760), bg=(58, 12, 14), zoom=6.2, center=(0, 60, 0)); r.render(10, -4, (700, 700), zoom=18, center=(0, 94, -4), bg=(58, 12, 14)).save(out / 'shadow_face.png')
