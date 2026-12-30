"""Spiders with knees above their backs, eight eyes, and fangs that fold; and their cousin of the mines, whose poison shines through its skin."""
from night import *

CHITIN = ramp('100b0b 271c1b 44332f 67524a 927c6f c4b09c'); FUZZ = ramp('1c1210 3a2621 5e4137 866353 b48f78'); MARK = ramp('2c0c08 5e1a10 98321a cc5c30 f09a60'); RED = ramp('4a0408 a80a14 ee1c24 ff4a3c ffa890'); FANG = ramp('0a0608 1c1216 3a2830 6a5058 a8929a')
MINE = ramp('04100f 0a2222 143c3a 236058 45907f 8cc8b4'); VENOM = ramp('0c3a10 2c8a1c 74dc34 c8ff80 fbffe4')
LEGS = (('front', 50, -1, 0), ('middle_front', 17, 0, 1), ('middle_hind', -17, 1, 1), ('hind', -46, 2, 0))


def aim(r, bone, mat, a, b, w, frame_, tag=None, over=0.3, name=None, deep=None):
    """a box from a to b (points of the resting creature) on a bone that is itself turned: frame_ = (pivot, matrix)"""
    P, M = frame_; v0, v1 = (M.T @ ((np.array(q) - P) * (1, -1, 1)) for q in (a, b)); d = v1 - v0; L = np.linalg.norm(d); d = d / L; at = tuple(np.array(P) + v0 * (1, -1, 1)); turn = (0, -math.degrees(math.asin(np.clip(d[2], -1, 1))), math.degrees(math.atan2(d[1], d[0])))
    return r.tilt(bone, mat, at, turn, (-over, -w / 2, -(deep or w) / 2), (L + 2 * over, w, deep or w), tag=tag, name=name)


def turned(r3):
    x, y, z = (math.radians(q) for q in r3); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def spider(name='spider', cave=False):
    r = Fine(name, 4); C = MINE if cave else CHITIN; shell = skin(C, 3, base=0.5, soft=0.14); dark = skin(C, 5, base=0.3); light = skin(C, 7, base=0.68); fuzz = skin(ramp('0a2a28 14504a 24786c 4aa892 90dcc4') if cave else FUZZ, 9, base=0.55); mark = ember(VENOM, scale=1.2, base=0.5, much=0.6) if cave else skin(MARK, 11, base=0.55); eye = ember(VENOM if cave else RED, scale=0.9, base=0.6, much=0.4); fang = skin(FANG, 13, base=0.5); T = 'heart' if cave else None
    # ---- legs: up to a knee, down to an ankle, and a foot with two hooks
    for side, s in (('right', -1), ('left', 1)):
        for n, yaw, z, mid in LEGS:
            q = f'{side}_{n}_leg'; rest = (0, {'front': 45, 'middle_front': 22.5, 'middle_hind': -22.5, 'hind': -45}[n] * s, (33.3 if mid else 45) * s); r.bone(q, None, (s * 4, 9, z), rest); P = np.array((s * 4.0, 9.0, z)); F = (P, turned(rest)); c, d = math.cos(math.radians(yaw)) * s, -math.sin(math.radians(yaw)); k = 1.12 if cave else 1.0
            at = lambda out, y: (P[0] + c * out, y, P[2] + d * out); w = 0.78 if cave else 1.0; lift = 0.8 * mid
            a, b, k1, k2, e, f_ = at(-1.6, 8.6), at(1.2, 9.6), at(5.6 * k, 14.2 + lift + cave), at(6.9 * k, 13.7 + lift + cave), at(10.6 * k, 4.4), at(12.4 * k, 0.2)
            aim(r, q, dark, a, b, 2.4 * w, F); aim(r, q, shell, b, k1, 2.1 * w, F); aim(r, q, light, k1, k2, 2.3 * w, F, over=0.5); aim(r, q, shell, k2, e, 1.7 * w, F); aim(r, q, dark, e, f_, 1.2 * w, F)
            m1 = tuple((np.array(b) + k1) / 2 + (0, 0.9, 0)); aim(r, q, fuzz, tuple(np.array(b) * 0.55 + np.array(k1) * 0.45), tuple(np.array(b) * 0.38 + np.array(k1) * 0.62), 2.45 * w, F, over=0); aim(r, q, fuzz, tuple(np.array(k2) * 0.62 + np.array(e) * 0.38), tuple(np.array(k2) * 0.48 + np.array(e) * 0.52), 2.05 * w, F, over=0)
            if cave: aim(r, q, mark, tuple(np.array(k2) * 0.18 + np.array(e) * 0.82), tuple(np.array(k2) * 0.06 + np.array(e) * 0.94), 1.5, F, over=0, tag=T)
            tip = np.array(f_); [aim(r, q, fang, f_, tuple(tip + (c * 0.9 - d * j * 0.5, -0.1, d * 0.9 + c * j * 0.5)), 0.5, F, over=0.1) for j in (1, -1)]
            # hairs that feel
            for g, (u, v, L) in enumerate(((b, k1, 1.7), (k2, e, 1.9))): mm = np.array(u) * 0.35 + np.array(v) * 0.65; aim(r, q, fang, tuple(mm), tuple(mm + (c * L * 0.7, L * 0.9, d * L * 0.7)), 0.4, F, over=0)
    # ---- the front half: a shield with a furrow in it
    r.bone('body0', None, (0, 9, 0)); r.c('body0', shell, (0, 9.2, -0.4), (6.6, 5.0, 7.2)); r.c('body0', light, (0, 11.8, -0.6), (4.8, 0.9, 5.4)); r.c('body0', dark, (0, 12.3, 0.2), (0.7, 0.4, 3.4)); r.c('body0', dark, (0, 6.6, -0.2), (4.6, 1.2, 5.4)); [r.tilt('body0', fuzz, (s * 2.6, 11.4, -0.4), (0, 0, s * 28), (-0.6 if s < 0 else -0.6, -0.4, -2.6), (1.6, 0.9, 5.2)) for s in (1, -1)]
    # ---- the back half: an egg, and what is drawn on it
    r.bone('body1', None, (0, 9, 9)); r.c('body1', dark, (0, 9.2, 3.6), (3.0, 3.0, 2.6)); B = 'body1'
    if cave:
        r.c(B, shell, (0, 9.6, 8.6), (7.6, 6.6, 8.0)); r.c(B, shell, (0, 9.8, 8.6), (6.0, 8.0, 6.2)); r.c(B, shell, (0, 9.6, 8.8), (8.8, 5.0, 5.8)); r.c(B, dark, (0, 9.8, 13.2), (5.2, 4.6, 2.4)); r.c(B, dark, (0, 10.0, 14.8), (2.8, 2.6, 1.8))
        for x, y, z, w in ((0, 13.8, 6.6, 1.9), (2.2, 13.3, 8.6, 2.2), (-2.3, 13.2, 9.2, 1.8), (0.3, 13.8, 10.8, 2.3), (4.4, 10.9, 7.4, 1.8), (-4.4, 10.7, 7.8, 2.1), (4.3, 10.4, 10.6, 1.5), (-4.2, 10.8, 11.0, 1.4)): r.c(B, dark, (x, y - 0.25 * (y > 13), z), (w + 0.7, w * 0.6 + 0.2, w + 0.7) if y > 13 else (w * 0.6 + 0.2, w + 0.7, w + 0.7)); r.c(B, mark, (x, y, z), (w, w * 0.9, w), tag=T)
    else:
        r.c(B, shell, (0, 9.7, 9.4), (9.0, 7.0, 9.4)); r.c(B, shell, (0, 10.0, 9.4), (7.2, 9.0, 7.6)); r.c(B, shell, (0, 9.6, 9.6), (10.4, 5.2, 7.0)); r.c(B, dark, (0, 9.8, 14.6), (6.4, 5.4, 2.6)); r.c(B, dark, (0, 9.6, 16.3), (3.4, 3.0, 1.8)); r.c(B, dark, (0, 5.7, 9.4), (5.6, 1.0, 7.0))
        # arrows towards the head, one behind the other
        for i, (z, w, y) in enumerate(((6.6, 2.0, 14.5), (8.6, 2.9, 14.5), (10.6, 2.5, 14.5), (12.3, 1.7, 14.5))):
            for s in (1, -1): r.tilt(B, mark, (0, y + 0.05, z), (0, s * -38, 0), (0 if s > 0 else -w, -0.35, -0.6), (w, 0.6, 1.1))
        for s in (1, -1): [r.c(B, fuzz, (s * 5.0, 10.4 - 0.4 * i, 7.0 + 2.6 * i), (0.9, 2.6, 1.5)) for i in range(3)]
        for x, y, z, L in ((3.0, 14.3, 6.6, 2.4), (-3.0, 14.3, 7.2, 2.0), (3.3, 14.2, 10.6, 2.6), (-3.3, 14.2, 11.2, 2.8), (4.6, 12.1, 8.2, 2.0), (-4.6, 12.1, 9.4, 2.2), (1.2, 14.2, 13.0, 2.4), (-1.4, 14.2, 12.6, 2.0), (4.6, 12.0, 12.2, 2.2), (-4.6, 12.0, 6.6, 1.8)): r.tilt(B, fang, (x, y, z), (-38 - 3 * x, 0, x * 7), (-0.18, 0, -0.18), (0.36, L, 0.36))
    for s in (1, -1): r.tilt(B, fang, (s * 0.8, 9.0 if cave else 8.8, 15.4 if cave else 16.8), (-22, s * 14, 0), (-0.4, -0.4, 0), (0.8, 0.8, 1.7))
    # ---- head: a low brow over eight eyes, jaws like two fists with a fang in each
    h = 'head'; r.bone(h, None, (0, 9, -3)); r.c(h, shell, (0, 9.6, -6.2), (7.0, 5.6, 6.2)); r.c(h, shell, (0, 12.4, -5.8), (5.4, 0.9, 5.0)); r.c(h, dark, (0, 9.2, -9.3), (6.0, 4.6, 1.0)); r.c(h, dark, (0, 6.8, -6.0), (5.4, 1.2, 5.0))
    [r.tilt(h, light, (s * 0.2, 12.0, -9.0), (18, 0, s * -10), (0 if s > 0 else -3.8, -0.5, -1.1), (3.8, 1.2, 2.4)) for s in (1, -1)]
    for s in (1, -1):
        r.c(h, shell, (s * 3.3, 8.4, -7.6), (1.6, 3.0, 3.6))
        for x, y, z, w in ((1.15, 10.0, -9.75, 1.55), (2.75, 10.3, -9.6, 1.05), (0.75, 11.55, -9.95, 0.8), (3.7, 10.7, -8.0, 0.9)): r.c(h, void, (s * x, y, z + 0.1), (w + 0.45, w + 0.45, 0.5) if x < 3.5 else (0.5, w + 0.4, w + 0.4)); r.c(h, eye, (s * x, y, z), (w, w, 0.55) if x < 3.5 else (0.6, w, w), tag='eyes')
        j = r.bone('jaw_l' if s > 0 else 'jaw_r', h, (s * 1.5, 8.4, -9.0), (0, 0, 0)); r.tilt(j, fuzz, (s * 1.5, 8.6, -9.4), (-12, 0, s * -4), (-1.25, -3.4, -1.3), (2.5, 3.8, 2.6)); r.tilt(j, fang, (s * 1.5, 5.4, -10.0), (18, 0, s * 12), (-0.6, -2.0, -0.6), (1.2, 2.3, 1.2)); r.tilt(j, (ember(VENOM, scale=0.8, base=0.6) if cave else fang), (s * 1.25, 3.6, -10.4), (40, 0, s * 18), (-0.38, -1.6, -0.38), (0.76, 1.8, 0.76), tag=T)
        # feelers beside the mouth
        q = r.tilt(h, shell, (s * 3.2, 7.4, -8.6), (0, s * 62, s * 24), (0 if s > 0 else -4.2, -0.7, -0.7), (4.2, 1.4, 1.4)); r.tilt(q, dark, (s * 7.2, 7.4, -8.6), (0, s * 14, s * 48), (0 if s > 0 else -3.0, -0.55, -0.55), (3.0, 1.1, 1.1))
    [r.tilt(h, fang, (x, 12.7, z), (-34, 0, x * 9), (-0.18, 0, -0.18), (0.36, L, 0.36)) for x, z, L in ((1.7, -5.4, 1.8), (-1.6, -5.0, 2.0), (0.4, -4.2, 1.6), (-2.4, -6.6, 1.4))]
    return r


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': contact([(f(), dict(center=(0, 8, 2), zoom=11.5, yaw=34, pitch=-22, bpitch=-28, back=215, face=(24, (0, 9, -8)), fyaw=18)) for f in (spider, lambda: spider('cave_spider', True))] + [(spider(), dict(center=(0, 8, 2), zoom=11.5, yaw=90, pitch=4, back=0, fyaw=0, face=(9, (0, 8, 0))))], sys.argv[1])
    else: store(spider()); store(spider('cave_spider', True))
