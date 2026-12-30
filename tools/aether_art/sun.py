"""The dead who keep the fortresses, and the one whom they wait for: the Solstice, a sundial that lost its sun."""
from kit import *

PLATE = ramp('6a7690 98a6bc c4cedc e2e8f0 f6f8fb ffffff'); NIGHT = ramp('0c1030 1a2258 2c3a8a 4a5cbc 7c90e0 b8c8fa'); DUSKY = ramp('1a1a3a 2e3060 4a4e90 7478be a4aae2 d4daf8')


def bone_(seed=14, base=0.56): return matte(BONE, seed, base, 0.08)


def crystal_(r, bone, at, L, w, turn, mat):
    n = r.bone(f'{bone}_i{r._n}', bone, at, turn); r._n += 1; [r.box(n, mat, (at[0] - w * k / 2, at[1] + L * a, at[2] - w * k / 2), (w * k, L * h, w * k)) for a, h, k in ((0, 0.5, 1), (0.5, 0.3, 0.7), (0.8, 0.2, 0.35))]


HOURS = 7


def shining(r, much):
    """by its own light: every plate shines a little, whatever side it turns to whoever looks"""
    paint = r.paint
    def both(*a, **k):
        out = paint(*a, **k); g = r.glow; dim = (g[..., 3] == 0) & (r.img[..., 3] > 0); g[dim] = r.img[dim]; g[..., 3][dim] = round(255 * much); return out
    r.paint = both; return r


def solstice():
    """a figure of white plates that floats under an arch. By day it is a sundial, and a sundial only has the hours of daylight: over the arch seven straight slabs stand in a fan from one horizon to the other, all of one family, the longest at the top. Below the hips there is nothing but the body and its point.
    By night arch and hours fold away, and a crescent of the moon is left with three short marks on its back. Never a closed ring with things around it, however many: too many signs of people with whom nobody wants to have anything to do are made that way. Two faces: that of the day in front, that of the night behind"""
    r = Fine('solstice', 2); pl = matte(PLATE, 3, 0.6, 0.06); deep = matte(NIGHT, 4, 0.5, 0.06); gold = matte(SUN, 6, 0.56, 0.08); st = metal(STEEL, 7, 0.56, 0.12); void = plain(VOID); r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', (0, 44, 0)); r.bone('dial', 'root', (0, 56, 7)); d = 'dial'; cy, cz = 56, 7
    # by day: an arch of short pieces, open below, with a gilded tip at each end at the height of the hips
    day = r.bone('day', d, (0, cy, cz))
    for i in range(-7, 8): n = r.tilt(day, st, (0, cy, cz), (0, 0, i * 14), (-3.8, 28.6, -1.3), (7.6, 3.2, 2.6))
    for q in (1, -1): r.tilt(day, gold, (0, cy, cz), (0, 0, q * 107), (-2.6, 28.0, -1.8), (5.2, 4.4, 3.6)); r.tilt(day, gold, (0, cy, cz), (0, 0, q * 113), (-1.6, 28.8, -1.2), (3.2, 2.8, 2.4))
    # by night: a crescent, thick in the back and thinner towards both ends, which do not meet
    moon = r.bone('moon', d, (0, cy, cz)); pale = lit(ramp('8ea2d8 b4c4ec d4def8 ecf2fe ffffff'), 5, 4, 0.66, 0.08)
    for i in range(17):
        a = -22.5 + (i - 8) * 13.5; k = max(0.0, 1 - (abs(i - 8) / 8.6) ** 2); w = 1.2 + 10.5 * k; n = r.tilt(moon, pale, (0, cy, cz), (0, 0, a), (-3.9, 32.0 - w, -1.6), (7.8, w, 3.2))
        if w > 4: r.box(n, lit(COLD, 3, 3, 0.74, 0.16), (-3.2, cy + 32.0 - w * 0.72, cz - 2.0), (6.4, w * 0.44, 0.6), tag='scale')
    def slab(n, w, L, y0, edge, light): r.box(n, pl, (-w / 2, y0, cz - 1.5), (w, L, 3.0)); r.box(n, deep, (-w / 2 + 0.9, y0 + 1.0, cz - 2.0), (w - 1.8, L - 2.0, 0.6)); r.box(n, edge, (-w / 2 - 0.5, y0 - 0.3, cz - 1.9), (w + 1, 1.4, 3.8)); r.box(n, lit(light, 4, 2, 0.72, 0.2), (-0.6, y0 + 2.4, cz - 2.3), (1.2, L - 4.4, 0.5), tag='hours')
    # the seven hours of the day, and the three of the night
    for h in range(HOURS): slab(r.bone(f'hour{h}', d, (0, cy, cz), (0, 0, (h - 3) * 28)), 5.6, (19, 16, 12.5, 9)[abs(h - 3)], cy + 34.4, gold, SUN)
    for h in range(3): slab(r.bone(f'dusk{h}', d, (0, cy, cz), (0, 0, -22.5 + (h - 1) * 27)), 4.4, 7.4, cy + 34.4, st, COLD)
    # the figure: no legs; its robe is of plates that lie over one another and end in the hand of the dial
    r.bone('torso', 'hips', (0, 48, 0)); r.bone('chest', 'torso', (0, 56, 0)); r.bone('neck', 'chest', (0, 69, 0)); r.bone('head', 'neck', (0, 72, 0))
    r.c('torso', deep, (0, 51.4, 0), (7, 9.4, 5.4)); r.c('chest', deep, (0, 61, 0), (12, 11, 7.4)); r.c('chest', pl, (0, 64, -3.9), (15.6, 7.6, 2)); r.c('chest', pl, (0, 64, 4.0), (15.6, 7.6, 1.8)); r.c('chest', pl, (0, 57.6, -3.6), (9.4, 4.0, 1.6)); r.c('chest', pl, (0, 57.6, 3.7), (9.4, 4.0, 1.4)); r.c('chest', gold, (0, 60.0, -4.3), (8.4, 0.9, 1.6)); r.c('chest', gold, (0, 68.2, 0), (13, 1.0, 9.4)); r.c('neck', deep, (0, 70, 0), (5, 4.4, 5)); r.c('torso', gold, (0, 48.4, 0), (9.6, 1.2, 7.8))
    r.bone('heart', 'chest', (0, 64, -4.8)); r.c('heart', lit(SUN, 3, 1.6, 0.7, 0.3), (0, 64, -5.0), (3.4, 3.4, 1.2), tag='heart')
    # the robe: a dark core, and around it slabs that touch neither it nor each other
    for i, (yy, w, dp, L) in enumerate(((45.0, 12.6, 9.6, 5.6), (38.6, 15.0, 11.4, 5.8), (32.2, 12.0, 9.4, 5.6), (26.4, 8.2, 6.8, 4.8))):
        p = r.bone(f'robe{i}', 'hips' if i == 0 else f'robe{i - 1}', (0, yy + L / 2, 0)); r.c(p, deep, (0, yy, 0), (w * 0.46, L + 1.2, dp * 0.46))
        for q in (1, -1): r.c(p, pl, (0, yy, q * dp / 2), (w * 0.74, L, 1.3)); r.c(p, pl, (q * w / 2, yy, 0), (1.3, L, dp * 0.66)); r.c(p, gold, (0, yy - L / 2 + 0.6, q * (dp / 2 + 0.3)), (w * 0.74, 0.8, 1.2)); r.c(p, gold, (q * (w / 2 + 0.3), yy - L / 2 + 0.6, 0), (1.2, 0.8, dp * 0.66))
    # the hand of the dial: a blade that gets narrower down to a point
    g = r.bone('gnomon', 'robe3', (0, 24, 0)); [r.c(g, st if i % 2 else pl, (0, 21.6 - 4.4 * i, 0.0), (1.8, 4.8, w)) for i, w in enumerate((9, 7.2, 5.2, 3.2, 1.6))]; r.c(g, lit(COLD, 5, 2, 0.75, 0.2), (0, 12, 0), (2.1, 17, 0.9), tag='scale')
    # the head: one block, two masks; it turns when the night comes
    K = 1.32; Y = lambda y: 72.4 + (y - 72) * K; B = lambda mat, c, s, tag=None: r.c('head', mat, (c[0] * K, Y(c[1]), c[2] * K), tuple(v * K for v in s), tag=tag)
    B(deep, (0, 77, 0), (8.6, 9.4, 7)); B(gold, (0, 82.0, 0), (9.8, 1.0, 8.4)); B(pl, (0, 83.2, 0), (8.0, 1.6, 6.6))
    B(pl, (0, 77.2, -4.0), (8.4, 9.6, 1.6)); B(gold, (0, 80.6, -4.8), (8.8, 0.9, 0.9)); B(pl, (0, 77.0, -5.0), (1.3, 5.6, 1.0)); B(gold, (0, 73.3, -4.8), (2.6, 0.6, 0.6))
    for q in (1, -1): B(void, (q * 2.4, 78.0, -4.8), (2.7, 1.3, 0.6)); B(lit(SUN, 3, 1, 0.8, 0.1), (q * 2.4, 78.0, -5.0), (2.0, 0.7, 0.6), 'eyes'); B(pl, (q * 2.6, 75.2, -4.8), (2.0, 1.6, 0.5)); B(gold, (q * 4.7, 77, 0), (0.9, 6.0, 5))
    B(deep, (0, 77.2, 4.0), (8.4, 9.6, 1.6)); B(st, (0, 80.6, 4.8), (8.8, 0.9, 0.9)); B(deep, (0, 77.0, 5.0), (1.3, 5.6, 1.0)); B(st, (0, 73.4, 4.8), (3.4, 0.5, 0.6))
    for q in (1, -1): B(plain('8ea4f0'), (q * 2.4, 77.6, 4.9), (2.8, 0.55, 0.5)); B(lit(COLD, 3, 1, 0.8, 0.1), (q * 2.4, 75.6, 4.9), (0.5, 3.2, 0.5), 'tears')
    # long arms of plates; in the left hand a bell
    for n, q in SIDES:
        x = q * 11; r.bone(f'{n}_arm', 'chest', (x, 65, 0), (0, 0, q * 12)); r.bone(f'{n}_fore', f'{n}_arm', (x, 53, 0)); r.bone(f'{n}_hand', f'{n}_fore', (x, 39.6, 0)); r.c(f'{n}_arm', pl, (x + q * 0.6, 66.6, 0), (8.6, 4.2, 9.4)); r.c(f'{n}_arm', gold, (x + q * 0.6, 64.2, 0), (9.2, 0.9, 10)); r.c(f'{n}_arm', pl, (x + q * 0.4, 69.2, 0), (5.6, 1.4, 6.4)); r.c(f'{n}_arm', deep, (x, 58.4, 0), (3.2, 11, 3.2)); r.c(f'{n}_fore', pl, (x, 52.6, 0), (4.6, 2.6, 4.8)); r.c(f'{n}_fore', deep, (x, 47, 0), (2.8, 10, 2.8)); r.c(f'{n}_fore', pl, (x, 45.4, 0), (5.0, 8.2, 5.2)); r.c(f'{n}_fore', gold, (x, 41.0, 0), (5.6, 0.9, 5.8)); r.c(f'{n}_hand', deep, (x, 38.4, -0.2), (3.6, 3.2, 4)); r.c(f'{n}_hand', deep, (x, 35.8, -1.2), (3.2, 2.8, 1.8))
    bl = r.bone('bell', 'l_hand', (11, 37, -1)); r.c(bl, st, (11, 35, -1), (1.3, 4, 1.3)); [r.c(bl, gold, (11, 32 - i * 2.4, -1), (w, 2.6, w)) for i, w in enumerate((4.4, 6.2, 8.4))]; r.c(bl, st, (11, 25.4, -1), (2, 2, 2))
    # ---- moves. The dial rocks a little by itself: that is done where it is drawn, so no move may touch the bone 'dial' but death
    float_ = {'root.p': ((0, 2.0, 0), 0), 'robe1': ((3, 0, 2), 0.1), 'robe2': ((4, 0, 3), 0.2), 'robe3': ((4, 0, 3), 0.3), 'chest': ((1.5, 0, 0), 0.2), 'head': ((2, 4, 0), 0.35), 'l_arm': ((4, 0, 2), 0.1, (-8, 0, 4)), 'r_arm': ((4, 0, -2), 0.3, (-8, 0, -4)), 'l_fore': ((3, 0, 0), 0.2, (-24, 0, 0)), 'r_fore': ((3, 0, 0), 0.4, (-24, 0, 0)), 'bell': ((3, 0, 4), 0.3, (24, 0, 0))}
    r.wave('idle', 90, float_); r.wave('walk', 60, {**float_, 'hips': ((2, 0, 1), 0, (9, 0, 0)), 'robe1': ((4, 0, 2), 0.1, (6, 0, 0)), 'robe2': ((5, 0, 3), 0.2, (8, 0, 0)), 'robe3': ((5, 0, 3), 0.3, (8, 0, 0)), 'head': ((2, 3, 0), 0.35, (-8, 0, 0))})
    # drives an hour into the ground (18); lifts an arm from which the light comes (from 26 to 60); sweeps the shadow round (from 30 to 110); rings the bell (12, 32, 52: then nobody may move until 82)
    r.anim('strike', 36, {'r_arm': '12 -168,0,-14 o / 18 -40,0,-6 i / 26 -36,0,-6 / 36 0,0,0', 'r_fore': '12 -40,0,0 / 18 -4,0,0 i / 36 0,0,0', 'chest': '12 -14,-16,0 o / 18 24,8,0 i / 26 20,6,0 / 36 0,0,0', 'head': '12 -10,8,0 / 18 14,0,0 i / 36 0,0,0', 'root.p': '12 0,5,0 o / 18 0,-4,-4 i / 26 0,-3,-4 / 36 0,0,0'})
    r.anim('light', 76, {'r_arm': '24 -186,0,-10 o / 60 -184,0,-12 / 76 0,0,0', 'l_arm': '24 -20,0,40 / 60 -22,0,44 / 76 0,0,0', 'r_fore': '24 0,0,0 / 60 0,0,0 / 76 0,0,0', 'chest': '24 -16,0,0 / 60 -18,0,0 / 76 0,0,0', 'head': '24 -26,0,0 / 60 -28,0,0 / 76 0,0,0', 'root.p': '24 0,10,0 o / 60 0,12,0 / 76 0,0,0', 'heart.s': '24 1.6,1.6,1.6 / 40 2.0,2.0,2.0 / 60 1.6,1.6,1.6 / 76 1,1,1'})
    r.anim('sweep', 124, {'r_arm': '26 -92,0,-6 o / 110 -92,0,-6 / 124 0,0,0', 'r_fore': '26 0,0,0 / 110 0,0,0 / 124 0,0,0', 'l_arm': '26 -30,0,50 / 110 -30,0,50 / 124 0,0,0', 'head': '26 6,0,0 / 110 6,0,0 / 124 0,0,0', 'gnomon.s': '26 1,1.3,1.3 / 110 1,1.3,1.3 / 124 1,1,1', 'root.p': '26 0,6,0 o / 110 0,6,0 / 124 0,0,0'})
    ring_ = ' / '.join(f'{t} {a},0,0 {e}' for t, a, e in ((8, -30, 'o'), (12, 34, 'i'), (22, -16, 's'), (28, -30, 'o'), (32, 34, 'i'), (42, -16, 's'), (48, -36, 'o'), (52, 44, 'i'))); r.anim('toll', 94, {'l_arm': '8 -112,0,10 o / 82 -112,0,10 / 94 0,0,0', 'l_fore': '8 -20,0,0 / 82 -20,0,0 / 94 0,0,0', 'bell': ring_ + ' / 82 0,0,0 / 94 0,0,0', 'head': '8 0,-20,6 / 52 0,-20,6 / 60 -6,0,0 / 82 -6,0,0 / 94 0,0,0', 'r_arm': '8 0,0,-20 / 60 -60,0,-10 / 82 -60,0,-10 / 94 0,0,0'})
    # throws splinters of an hour (14, 20, 26); then the bow in which its head turns: that is done where it is drawn, since it stays turned
    r.anim('hail', 40, {'l_arm': '10 -70,40,0 o / 14 -80,-30,0 i / 40 0,0,0', 'r_arm': '10 -130,0,-20 o / 14 -70,0,-6 i / 17 -130,0,-20 / 20 -70,0,-6 i / 23 -130,0,-20 / 26 -70,0,-6 i / 40 0,0,0', 'chest': '10 -8,-14,0 / 14 10,10,0 i / 20 10,-6,0 / 26 12,10,0 / 40 0,0,0'})
    r.anim('turn', 70, {'head': '14 30,0,0 / 24 30,0,0 / 52 -8,0,0 o / 70 0,0,0', 'chest': '14 26,0,0 / 26 26,0,0 / 50 -14,0,0 / 70 0,0,0', 'l_arm': '14 -50,0,-20 / 26 -50,0,-20 / 50 -20,0,80 o / 70 -8,0,4', 'r_arm': '14 -50,0,20 / 26 -50,0,20 / 50 -20,0,-80 o / 70 -8,0,-4', 'root.p': '20 0,-8,0 / 50 0,12,0 o / 70 0,0,0'}, hold=True)
    r.anim('rise', 80, {'root.p': '0 0,-90,0 / 60 0,8,0 o / 80 0,0,0', 'head': '0 60,0,0 / 50 50,0,0 / 66 -10,0,0 / 80 0,0,0', 'chest': '0 40,0,0 / 50 34,0,0 / 66 -10,0,0 / 80 0,0,0', 'l_arm': '0 -20,0,-16 / 50 -20,0,-16 / 66 -30,0,70 / 80 0,0,0', 'r_arm': '0 -20,0,16 / 50 -20,0,16 / 66 -30,0,-70 / 80 0,0,0', 'heart.s': '0 0.1,0.1,0.1 / 50 0.1,0.1,0.1 / 62 2,2,2 / 80 1,1,1'})
    r.anim('daze', 60, {'root.p': '10 0,-14,0 i / 50 0,-14,0 / 60 0,0,0', 'head': '10 34,0,12 / 26 30,0,-10 / 42 34,0,10 / 60 0,0,0', 'chest': '10 26,0,0 / 50 24,0,0 / 60 0,0,0', 'l_arm': '10 10,0,6 / 50 10,0,6 / 60 0,0,0', 'r_arm': '10 10,0,-6 / 50 10,0,-6 / 60 0,0,0'})
    return shining(r, 0.34)


def hour():
    """one of its slabs, driven into the ground"""
    r = Fine('hour', 2); pl = matte(PLATE, 3, 0.6, 0.06); deep = matte(NIGHT, 4, 0.5, 0.06); gold = matte(SUN, 6, 0.56, 0.08); r.bone('root', None, (0, 0, 0)); b = r.bone('slab', 'root', (0, 0, 0), (0, 0, 3)); r.box(b, pl, (-10, -6, -3.2), (20, 58, 6.4)); r.box(b, gold, (-11, 49, -4), (22, 3.4, 8)); r.box(b, gold, (-11, 41, -3.8), (22, 1.4, 7.6))
    for s in (1, -1): r.box(b, deep, (-7.4, 4, s * 3.4 - 0.5), (14.8, 35, 1)); r.box(b, lit(SUN, 4, 3, 0.72, 0.2), (-1.4, 7, s * 3.8 - 0.5), (2.8, 29, 1))
    for x, z, w, h in ((-9, -5, 7, 3), (4, -6, 6, 2.4), (7, 3, 6, 3.4), (-6, 4.6, 8, 2.6)): r.box('root', matte(PLATE, 9, 0.44), (x - w / 2, -1, z - 2.5), (w, h + 1, 5))
    r.anim('idle', 40, {'slab': '0 0,0,0'}, loop=True); r.anim('fall', 8, {'slab.p': '0 0,120,0 / 8 0,0,0 i'}, hold=True); return shining(r, 0.22)


ALL = {f.__name__: f for f in (solstice, hour)}
if __name__ == '__main__':
    for n in sys.argv[2:] or ALL: q = ALL[n](); look(q, f'{sys.argv[1]}/{n}.png'); print(n, q.tex, len(q.boxes), len(q.bones), {k: v['len'] for k, v in q.anims.items()})
