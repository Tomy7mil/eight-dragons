"""The enderman: long, quiet and black as the space between two stars. When somebody looks at it the upper half of its head rises, and there is a mouth that nobody had seen."""
from night import *

NIGHT = ramp('040307 0b0911 15111f 231d33 3a3154 5d5084'); SHINE = ramp('3a0a5c 8a22c8 d868ff f6c0ff ffffff'); THORN = ramp('0c0a12 1a1626 2e2742 4a4066 73669a a69ac8'); BONEY = ramp('1a1428 3c3254 6e6290 a89cc4 dcd4ec')


def enderman():
    r = Fine('enderman', 4); sk = skin(NIGHT, 3, base=0.52, soft=0.12); deep = skin(NIGHT, 5, base=0.24); edge = skin(NIGHT, 7, base=0.74); vein = lambda n: charred(NIGHT, (SHINE, 3.4, 0.045, 0.5, n), seed=n, base=0.5, rough=0.16); eye = ember(SHINE, scale=0.9, base=0.7, much=0.4); fang = skin(BONEY, 9, base=0.62)
    def shard(lo, L, ax=2, glow=0.95): return spike(THORN, SHINE[1:], axis=ax, lo=lo, length=L, glow=glow, rings=1.4)
    # ---- the upper half of the head: a long skull without a nose, eyes like two cuts
    h = 'head'; r.bone(h, None, (0, 37, 0)); r.c(h, sk, (0, 42.4, 0.4), (7.6, 4.6, 7.2)); r.c(h, sk, (0, 44.8, 0.6), (6.0, 0.8, 6.0)); r.c(h, sk, (0, 41.4, 3.2), (6.2, 4.0, 3.0)); r.c(h, deep, (0, 41.2, -3.1), (7.0, 1.7, 0.9))
    r.c(h, sk, (0, 43.4, -3.5), (7.2, 2.0, 0.9)); r.c(h, sk, (0, 39.95, -3.4), (6.6, 0.9, 1.2)); r.c(h, edge, (0, 41.2, -3.6), (0.7, 2.0, 0.8))
    for s in (1, -1):
        r.tilt(h, edge, (s * 0.3, 42.25, -3.7), (10, 0, s * -7), (0 if s > 0 else -3.8, -0.35, -0.7), (3.8, 0.8, 1.3)); r.tilt(h, edge, (s * 0.5, 40.4, -3.6), (0, 0, s * -10), (0 if s > 0 else -3.4, -0.3, -0.5), (3.4, 0.6, 0.9)); r.tilt(h, eye, (s * 0.65, 41.05, -3.7), (0, 0, s * -9), (0 if s > 0 else -2.6, -0.32, -0.2), (2.6, 0.72, 0.4), tag='eyes')
        r.c(h, sk, (s * 3.6, 41.2, -1.6), (0.9, 3.2, 3.6)); r.c(h, edge, (s * 3.75, 39.7, -0.8), (0.7, 0.8, 4.6)); r.c(h, sk, (s * 3.2, 39.3, 0.6), (0.8, 1.4, 4.2))
    for i in range(6): x = (i - 2.5) * 1.0; L = (1.4, 1.9, 1.2, 1.4, 2.0, 1.3)[i]; r.box(h, fang, (x - 0.27, 39.6 - L, -3.25), (0.54, L, 0.5))
    for s in (1, -1): [r.box(h, fang, (s * 2.65 - 0.25, 39.4 - L, z), (0.5, L, 0.54)) for z, L in ((-2.4, 1.3), (-1.2, 1.0))]
    # ---- the lower half stays where it is; behind it there is only a throat, and it glows
    j = 'hat'; r.bone(j, h, (0, 37, 0)); r.c(j, sk, (0, 37.6, 0.1), (6.4, 1.5, 6.4)); r.c(j, sk, (0, 38.4, -3.55), (6.0, 2.2, 0.7)); r.c(j, edge, (0, 37.2, -3.5), (2.4, 0.9, 1.0)); r.c(j, void, (0, 41.0, 0.4), (5.6, 5.6, 5.4)); r.c(j, ember(SHINE, scale=1.5, base=0.34, much=0.6), (0, 40.8, -2.36), (2.6, 4.6, 0.3), tag='heart')
    for s in (1, -1): r.c(j, sk, (s * 3.1, 38.3, -0.8), (0.8, 2.1, 4.8)); r.c(j, sk, (s * 2.75, 40.8, -0.8), (0.4, 5.4, 1.2)); r.c(j, sk, (s * 2.75, 40.8, 1.6), (0.4, 5.4, 0.9)); [r.box(j, sk, (s * x - 0.17, 38.4, -2.6), (0.34, 5.0, 0.4)) for x in (1.9, 0.8)]
    for i in range(5): x = (i - 2) * 1.0; L = 0.9 + 0.5 * (i in (0, 4)); r.box(j, fang, (x - 0.25, 38.6, -2.95), (0.5, L, 0.45))
    # ---- a breast like a harness of bone, and hardly a waist
    b = 'body'; r.bone(b, None, (0, 38, 0)); r.c(b, sk, (0, 37.3, 0.2), (2.8, 1.6, 2.6)); r.c(b, sk, (0, 35.0, 0), (7.4, 3.6, 3.6)); r.c(b, vein(41), (0, 32.4, 0), (6.4, 3.0, 3.3)); r.c(b, deep, (0, 29.6, 0.1), (3.6, 4.0, 2.3)); r.c(b, sk, (0, 27.2, 0), (5.6, 2.2, 3.0)); r.c(b, edge, (0, 34.2, -1.9), (0.8, 4.6, 0.6))
    for s in (1, -1):
        r.tilt(b, edge, (s * 0.4, 36.4, -1.7), (0, 0, s * -6), (0 if s > 0 else -3.6, -0.4, -0.5), (3.6, 0.8, 0.9))
        for i, (y, w) in enumerate(((34.8, 3.4), (33.4, 3.3), (32.0, 2.9), (30.7, 2.2))): r.tilt(b, edge if i < 2 else sk, (s * 0.3, y, -1.75), (0, s * -8, s * (12 + 4 * i)), (0 if s > 0 else -w, -0.32, -0.35), (w, 0.64, 0.7))
        r.tilt(b, sk, (s * 1.4, 28.0, -1.2), (0, 0, s * 24), (-0.9, -1.6, -0.5), (1.8, 2.8, 1.0))
    # thorns of the crystal that burns on the towers of the End, down its spine
    for i, (y, L, a) in enumerate(((36.4, 3.4, 40), (34.0, 4.0, 30), (31.6, 3.2, 24), (29.4, 2.2, 18))): r.c(b, deep, (0, y, 1.9), (1.4, 1.5, 0.9)); r.horn(b, shard(2.0, L * 1.1), (0, y, 2.0), [(a, 0, 0), (-18, 0, 0)], [L * 0.55, L * 0.5], [1.1, 0.65], f'thorn{i}')
    # ---- limbs in three pieces, with knots where they bend
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 5.0; r.bone(A, None, (x, 36, 0)); r.c(A, sk, (x, 36.4, 0), (2.7, 2.6, 2.9)); r.tilt(A, edge, (x + s * 0.2, 37.6, 0), (0, 0, s * -18), (-1.5, -0.3, -1.6), (3.0, 0.8, 3.2)); r.c(A, sk, (x, 30.6, 0), (1.7, 9.4, 1.8)); r.c(A, edge, (x, 25.4, 0.1), (2.2, 2.0, 2.3)); r.c(A, vein(60 + s), (x, 19.4, 0), (1.5, 10.4, 1.6)); r.c(A, sk, (x, 14.0, 0), (1.9, 1.2, 2.1)); r.c(A, sk, (x, 12.6, 0), (1.7, 2.2, 2.4)); r.tilt(A, shard(0.8, 2.6), (x, 25.4, 0.8), (22, 0, 0), (-0.4, -0.4, 0), (0.8, 0.8, 2.4))
        for i in range(3): q = r.tilt(A, sk, (x, 11.7, (i - 1) * 0.85), (0, 0, s * -5), (-0.34, -2.6, -0.32), (0.68, 2.8, 0.64)); r.tilt(q, edge, (x, 9.3, (i - 1) * 0.85), (0, 0, s * 14), (-0.25, -2.3, -0.25), (0.5, 2.5, 0.5))
        q = r.tilt(A, sk, (x - s * 0.5, 12.4, -1.2), (-22, 0, s * 16), (-0.3, -2.4, -0.3), (0.6, 2.5, 0.6))
        L, x = f'{side}_leg', s * 2.0; r.bone(L, None, (x, 29, 0)); r.c(L, sk, (x, 27.6, 0), (2.3, 2.6, 2.7)); r.c(L, sk, (x, 21.2, 0), (1.9, 10.8, 2.1)); r.c(L, edge, (x, 15.2, -0.1), (2.3, 2.2, 2.5)); r.c(L, sk, (x, 8.4, 0.1), (1.5, 12.0, 1.7)); r.c(L, sk, (x, 1.9, 0.2), (1.9, 1.6, 2.2)); r.c(L, sk, (x, 0.5, -0.6), (1.9, 1.0, 3.0)); [r.box(L, edge, (x + i * 0.6 - 0.27, 0, -3.2 + 0.25 * abs(i)), (0.54, 0.6, 1.3)) for i in (-1, 0, 1)]
    return r


ANGRY = {'head': {'p': (0, 5, 0)}, 'hat': {'p': (0, -5, 0)}}
if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': o = dict(center=(0, 24, 0), zoom=7.2, face=(27, (0, 41, -2))); contact([(enderman(), dict(o, pitch=6)), (enderman(), dict(o, pose=ANGRY, yaw=-35, back=90, fyaw=-20, zoom=7.2, center=(0, 26, 0), face=(26, (0, 43, -2))))], sys.argv[1])
    else: store(enderman())
