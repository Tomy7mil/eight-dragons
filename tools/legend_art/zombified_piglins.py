"""The zombified piglin: a warrior of the bastions who crossed over and rotted. One half of his face is still pig, the other is only skull; the gold he has kept."""
from night import *
from zombies import hand, REACH, big_eye, child

PORK = ramp('3a1418 743036 ac5254 d6827c efb0a2 fadacb'); MOULD = ramp('1a2410 344a1e 56742e 7f9e48 aec678'); LOIN = ramp('1c0e08 3c2012 63381e 8c5630 b67e50'); RAGRED = ramp('26080a 541216 8a2224 b64440 dc8070'); GOLD = ramp('4a2c06 8e5c10 d49c24 f8d458 fff6b8'); HOOF = ramp('100c0c 241c1c 40343a 64545a 8e7c80')


def frame(r):
    r.bone('head', None, (0, 24, 0)); r.bone('hat', 'head', (0, 24, 0)); r.bone('left_ear', 'head', (4.5, 30, 0), (0, 0, -30)); r.bone('right_ear', 'head', (-4.5, 30, 0), (0, 0, 30)); r.bone('body', None, (0, 24, 0)); r.bone('jacket', 'body', (0, 24, 0))
    for s, side in ((-1, 'right'), (1, 'left')): A = r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.bone(f'{side}_sleeve', A, (s * 5, 22, 0)); L = r.bone(f'{side}_leg', None, (s * 1.9, 12, 0)); r.bone(f'{side}_pants', L, (s * 1.9, 12, 0))


def zombified_piglin():
    r = Fine('zombified_piglin', 4); frame(r); sk = skin(PORK, 3, base=0.55, stains=MOULD, much=0.36); pink = skin(PORK, 5, base=0.62); dim = skin(PORK, 7, base=0.32); green = skin(MOULD, 9, base=0.5); bone = charred(BONE, seed=11, base=0.58, rough=0.2); thin = charred(BONE, seed=12, base=0.5, rough=0.2); gold = metal(GOLD, 13); ivory_ = tooth(5, 0.0); hoof = skin(HOOF, 15, base=0.5); h = 'head'
    lo = lambda s, **k: cloth(LOIN, 20 + s, **k); red = lambda s, **k: cloth(RAGRED, 40 + s, **k); lit = ember(PALE, scale=0.8, base=0.72, much=0.4)
    # ---- the living half (its left) and the bare one (its right)
    r.c(h, sk, (2.35, 29.0, 0.3), (5.2, 6.0, 7.2)); r.c(h, sk, (1.9, 31.8, 0.4), (5.0, 0.7, 6.0)); r.c(h, sk, (2.2, 25.4, 0.9), (4.6, 1.9, 5.6)); r.c(h, bone, (-2.35, 29.1, 0.4), (4.9, 5.7, 7.0)); r.c(h, bone, (-1.8, 31.7, 0.5), (4.4, 0.6, 5.6)); r.c(h, bone, (-2.0, 25.6, 1.1), (4.2, 1.6, 5.0)); r.c(h, green, (0.0, 30.6, 0.35), (1.0, 3.3, 7.35)); r.c(h, void, (0, 27.4, -2.7), (8.6, 2.6, 1.3))
    r.c(h, void, (2.9, 28.4, -3.3), (2.7, 2.1, 0.3)); r.c(h, eyeball('e8e4d0', 'c8a040', '2a1408', at=(0.4, 0.55), size=0.45, small=0.18), (2.85, 28.35, -3.42), (1.7, 1.35, 0.5)); r.c(h, dim, (2.85, 29.25, -3.55), (2.4, 0.5, 0.6)); r.c(h, dim, (2.85, 27.45, -3.5), (2.2, 0.4, 0.6)); r.tilt(h, sk, (0.4, 29.75, -3.4), (8, 0, -11), (0, -0.4, -0.8), (4.6, 1.2, 1.7)); r.c(h, sk, (4.4, 27.4, -2.3), (0.9, 3.4, 2.8)); r.c(h, pink, (3.1, 26.6, -3.0), (2.4, 1.3, 1.4))
    r.c(h, void, (-2.6, 28.3, -3.3), (2.9, 2.4, 0.4)); r.c(h, lit, (-2.5, 28.3, -3.4), (0.9, 0.8, 0.3), tag='eyes'); r.tilt(h, bone, (-0.4, 29.7, -3.4), (8, 0, 13), (-4.4, -0.4, -0.8), (4.4, 1.2, 1.7)); r.c(h, bone, (-4.3, 27.2, -2.2), (0.9, 2.9, 2.7)); r.c(h, bone, (-2.9, 26.6, -3.0), (2.4, 0.9, 1.3)); r.c(h, thin, (-4.7, 28.6, 0.6), (0.5, 3.0, 4.4)); r.tilt(h, void, (-2.8, 31.4, -2.9), (0, 0, 24), (-0.12, -1.8, -0.35), (0.24, 2.0, 0.3))
    # snout: flesh on one side, a hollow on the other, and a ring that nobody dared to take
    r.c(h, pink, (0.75, 26.2, -4.4), (2.3, 2.6, 2.4)); r.c(h, bone, (-1.1, 26.3, -4.1), (1.7, 2.1, 2.0)); r.c(h, pink, (0.55, 26.7, -5.6), (2.9, 2.1, 0.7)); r.c(h, void, (1.15, 26.7, -5.9), (0.6, 0.9, 0.35)); r.c(h, void, (-1.45, 26.4, -5.05), (0.8, 1.2, 0.3)); r.c(h, void, (-0.05, 26.7, -5.9), (0.55, 0.9, 0.35)); r.c(h, gold, (0.55, 25.2, -5.9), (1.4, 0.4, 0.4)); [r.c(h, gold, (0.55 + s * 0.55, 25.6, -5.9), (0.35, 0.8, 0.4)) for s in (1, -1)]; r.c(h, bone, (0, 28.0, -3.4), (0.9, 2.2, 1.0))
    [r.box(h, ivory_, (x - 0.27, 25.2 - L, z), (0.54, L, 0.5)) for x, z, L in ((-3.3, -3.2, 0.7), (-2.5, -3.4, 1.0), (-1.7, -3.6, 0.7), (3.0, -3.3, 0.7))]; r.c(h, void, (0, 24.8, -1.2), (6.2, 1.3, 4.0))
    j = r.bone('jaw', h, (0, 25.2, 1.8), (6, 0, 3)); r.c(j, sk, (1.7, 23.7, -1.2), (3.6, 1.3, 5.4)); r.c(j, bone, (-1.7, 23.8, -1.2), (3.3, 1.1, 5.2)); r.c(j, pink, (0.4, 23.5, -4.0), (2.6, 1.1, 0.8)); [r.c(j, m, (s * 3.2, 24.7, 0.6), (0.9, 2.2, 2.0)) for s, m in ((1, sk), (-1, bone))]; [r.box(j, ivory_, (x - 0.27, 24.2, -3.8), (0.54, L, 0.45)) for x, L in ((-2.4, 0.7), (-1.2, 0.5), (1.0, 0.6))]
    for x, L, a in ((2.7, 2.7, 12), (-3.1, 1.6, -10)): q = r.tilt(j, ivory(dark=0.05), (x, 23.9, -3.7), (-14, 0, -a), (-0.5, -0.2, -0.5), (1.0, L * 0.6, 1.0)); r.tilt(q, ivory(dark=-0.05), (x, 23.9 + L * 0.5, -3.7), (-16, 0, a * 1.5), (-0.36, 0, -0.36), (0.72, L * 0.55, 0.72)) if x > 0 else None
    # one ear hangs with rings in it; of the other there is a rag
    e = 'left_ear'; r.c(e, sk, (5.0, 27.6, 0), (0.9, 5.4, 4.2)); r.c(e, pink, (4.55, 27.5, -0.1), (0.3, 4.2, 2.8)); r.c(e, sk, (5.0, 24.6, 0.2), (0.8, 1.2, 2.6)); [r.c(e, gold, (5.0, y, 2.1), (1.4, 0.45, 0.9)) for y in (27.8, 26.4)]
    e = 'right_ear'; r.c(e, green, (-5.0, 29.2, 0), (0.8, 2.2, 3.6)); r.c(e, cloth(MOULD, 17, torn=1.8), (-5.0, 27.4, 0), (0.7, 2.6, 3.0))
    # ---- a heavy body: ribs on one side, straps, and a plate of gold with dents in it
    B = 'body'; r.c(B, sk, (0, 24.0, 0.4), (4.6, 1.6, 3.8)); r.c(B, sk, (0.6, 20.6, 0), (7.0, 7.0, 4.2)); r.c(B, sk, (0.3, 15.8, 0.1), (6.8, 4.4, 4.0)); r.c(B, pink, (0.4, 15.4, -1.7), (4.6, 3.6, 0.9)); r.c(B, dim, (-3.2, 19.6, 0), (1.4, 6.0, 3.4)); r.c(B, void, (-2.6, 19.4, -1.75), (2.8, 5.6, 0.8))
    for i in range(4): r.tilt(B, thin, (-2.5, 21.8 - i * 1.45, -2.05), (0, 0, 8), (-1.65, -0.42, -0.4), (3.3, 0.84, 0.8)); r.c(B, thin, (-3.95, 21.5 - i * 1.45, 0), (0.7, 0.84, 3.6))
    r.tilt(B, leather(seed=21), (0, 19.0, -2.3), (0, 0, -40), (-5.2, -0.65, -0.2), (10.4, 1.3, 0.5)); r.tilt(B, leather(seed=22), (0, 19.0, 2.25), (0, 0, 40), (-5.2, -0.65, -0.2), (10.4, 1.3, 0.5)); q = r.c(B, gold, (0.6, 18.8, -2.65), (2.4, 2.4, 0.5)); r.tilt(B, gold, (0.6, 18.8, -2.85), (0, 0, 45), (-0.6, -0.6, -0.15), (1.2, 1.2, 0.4)); r.c(B, dim, (0.6, 18.8, -3.02), (0.5, 0.5, 0.2))
    r.c(B, leather(seed=23), (0, 13.6, 0), (8.0, 1.5, 4.7)); r.c(B, gold, (0, 13.6, -2.5), (2.8, 2.2, 0.5)); r.c(B, void, (-0.5, 13.8, -2.78), (0.5, 0.5, 0.1)); r.c(B, void, (0.5, 13.8, -2.78), (0.5, 0.5, 0.1)); r.c(B, void, (0, 13.1, -2.78), (0.9, 0.3, 0.1)); [r.c(B, gold, (s * 2.6, 13.6, -2.45), (1.0, 1.0, 0.4)) for s in (1, -1)]; r.c(B, lo(1), (0, 12.4, 0), (7.6, 1.4, 4.2))
    r.tilt(B, red(1, torn=2.2, base=0.55), (0, 12.8, -2.5), (-3, 0, 0), (-1.7, -7.4, 0), (3.4, 7.4, 0), name='sway0'); r.tilt(B, metal(GOLD, 25), (0, 12.8, -2.62), (-3, 0, 0), (-1.7, -1.6, 0), (3.4, 0.6, 0), name='sway1'); r.tilt(B, lo(2, torn=2.4), (0, 12.8, 2.45), (4, 0, 0), (-3.4, -7.0, 0), (6.8, 7.0, 0), name='sway2'); [r.tilt(B, lo(3 + s, torn=2.2), (s * 3.9, 12.8, 0), (0, s * 90, 0), (-2.2, -5.6, 0), (4.4, 5.6, 0)) for s in (1, -1)]
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 6.0; r.c(A, sk, (x, 21.0, 0), (3.6, 5.8, 3.7)); r.c(A, sk, (x, 15.8, 0), (3.1, 4.8, 3.2))
        if s > 0:
            r.tilt(A, gold, (x + 0.2, 23.6, 0), (0, 0, -10), (-2.3, -0.7, -2.5), (4.6, 1.5, 5.0)); r.tilt(A, gold, (x + 0.6, 22.2, 0), (0, 0, -6), (-1.9, -0.8, -2.3), (3.8, 1.5, 4.6)); r.tilt(A, gold, (x + 1.0, 21.0, 0), (0, 0, -2), (-1.3, -0.8, -2.1), (2.6, 1.4, 4.2)); r.tilt(A, spike(GOLD, None, axis=1, rings=1.2), (x + 1.0, 24.4, 0), (0, 0, -24), (-0.5, 0, -0.5), (1.0, 2.2, 1.0)); r.c(A, leather(seed=26), (x, 15.6, 0), (3.5, 2.6, 3.6))
        else:
            r.c(A, thin, (x - 0.65, 17.6, -0.2), (0.85, 3.0, 0.9)); r.c(A, void, (x - 0.2, 17.4, -1.5), (1.9, 2.0, 0.4)); r.c(A, thin, (x + 0.1, 17.4, -1.6), (0.6, 2.2, 0.5)); r.c(A, gold, (x, 14.2, 0), (3.5, 0.8, 3.6)); r.c(A, gold, (x, 20.8, 0), (3.9, 0.7, 4.0)); r.tilt(A, red(5, torn=1.6), (x, 20.6, 2.0), (84, 0, 0), (-1.2, -3.6, 0), (2.4, 3.6, 0), name='hang_r')
        hand(r, A, s, x, green if s < 0 else sk, hoof, w=3.0)
        L, x = f'{side}_leg', s * 1.95; r.c(L, lo(8 + s), (x, 10.6, 0), (3.7, 3.0, 4.1)); r.c(L, sk, (x, 7.4, 0.1), (3.5, 4.4, 3.8)); r.c(L, sk, (x, 3.9, 0.4), (2.6, 3.6, 2.9)); r.c(L, hoof, (x, 1.2, 0.0), (3.2, 2.4, 3.6)); [r.c(L, hoof, (x + q * 0.85, 0.85, -1.9), (1.45, 1.7, 1.6)) for q in (1, -1)]; r.c(L, fur_(MOULD if s < 0 else PORK, 27), (x, 2.7, 0.2), (3.5, 1.3, 3.8))
        if s > 0: r.c(L, leather(seed=28), (x, 5.6, 0.1), (3.9, 1.2, 4.2)); r.c(L, gold, (x, 5.8, -2.1), (2.2, 2.0, 0.5))
        else: r.c(L, thin, (x - 0.3, 4.2, -1.0), (0.9, 2.8, 0.8)); r.c(L, void, (x - 0.3, 4.2, -0.9), (1.7, 2.6, 0.5))
    return r


def fur_(colours, seed): from zombies import fur; return fur(colours, seed, torn=0.7, base=0.5)


def zombified_piglin_baby():
    r = Fine('zombified_piglin_baby', 5); h = 'head'; r.bone(h, None, (0, 9, 0)); r.bone('hat', h, (0, 9, 0)); r.bone('left_ear', h, (4.2, 13, 0), (0, 0, -5)); r.bone('right_ear', h, (-4.2, 13, 0), (0, 0, 5)); r.bone('body', None, (0, 6, -0.5)); sk = skin(PORK, 403, base=0.64, stains=MOULD, much=0.3); pink = skin(PORK, 405, base=0.74); hoof = skin(HOOF, 15, base=0.5); gold = metal(GOLD, 13)
    for s, side in ((-1, 'right'), (1, 'left')): r.bone(f'{side}_arm', None, (s * 4, 9, 0)); r.bone(f'{side}_leg', None, (s * 1.5, 4, 0))
    # round cheeks, a soft snout, ears that are too large, and a patch of green like jam
    r.c(h, sk, (0, 12.4, 0.1), (8.6, 4.9, 6.8)); r.c(h, sk, (0, 14.95, 0.2), (7.0, 0.5, 5.6)); r.c(h, sk, (0, 9.7, 0.1), (7.4, 1.5, 6.0)); r.c(h, pink, (0, 10.6, -4.0), (3.2, 2.5, 1.7)); [r.c(h, void, (s * 0.7, 10.7, -4.85), (0.55, 0.85, 0.25)) for s in (1, -1)]; r.c(h, void, (0.1, 9.0, -3.2), (2.2, 0.6, 0.4)); [r.box(h, tooth(3), (x, 8.95, -3.6), (0.5, 0.75, 0.35)) for x in (-1.35, 0.95)]
    for s in (1, -1): r.c(h, pink, (s * 3.2, 10.2, -3.0), (2.0, 1.4, 1.0)); r.c(h, big_eye('faf2dc', 'd8a428' if s > 0 else 'f0ead0', '3a1c0a', side=s), (s * 2.45, 12.2, -3.3), (1.7, 1.8, 0.5)); r.tilt(h, skin(PORK, 407, base=0.36), (s * 0.9, 13.4, -3.4), (0, 0, s * 8), (0 if s > 0 else -2.6, -0.25, -0.3), (2.6, 0.55, 0.6))
    for s, side in ((1, 'left'), (-1, 'right')): q = r.tilt(f'{side}_ear', sk, (s * 4.2, 13.2, 0), (0, 0, s * -35), (0 if s > 0 else -0.9, -4.8 + 1.0 * (s < 0), -2.0), (0.9, 5.0 - 1.0 * (s < 0), 4.0)); r.c(q, pink, (s * 4.15, 10.9, 0), (0.3, 3.0, 2.6)); r.c(q, gold, (s * 4.7, 10.0, 1.9), (1.3, 0.4, 0.9)) if s > 0 else r.c(q, cloth(MOULD, 41, torn=0.6), (-4.65, 11.6, -0.4), (1.1, 1.4, 1.8))
    B = 'body'; r.c(B, sk, (0, 6.6, 0), (5.6, 4.8, 3.0)); r.c(B, pink, (0, 6.2, -1.3), (3.6, 3.2, 0.7)); r.tilt(B, leather(seed=21), (0, 6.9, -1.75), (0, 0, -34), (-3.4, -0.45, -0.15), (6.8, 0.9, 0.35)); r.c(B, gold, (0.2, 6.8, -1.95), (1.3, 1.3, 0.35)); r.c(B, cloth(LOIN, 43), (0, 4.5, 0), (5.9, 1.3, 3.3)); r.c(B, leather(seed=23), (0, 5.1, 0), (6.1, 0.6, 3.5)); r.tilt(B, cloth(RAGRED, 45, torn=0.8, base=0.6), (0, 4.8, -1.8), (-3, 0, 0), (-1.1, -3.2, 0), (2.2, 3.2, 0))
    for s, side in ((-1, 'right'), (1, 'left')): A, x = f'{side}_arm', s * 4.0; r.c(A, sk, (x, 7.0, 0), (2.1, 4.2, 2.6)); r.c(A, gold if s < 0 else cloth(RAGRED, 47), (x, 5.6, 0), (2.4, 0.7, 2.9)); r.c(A, hoof, (x, 4.4, 0), (2.2, 1.0, 2.7)); L, x = f'{side}_leg', s * 1.5; r.c(L, sk, (x, 2.6, 0), (2.5, 2.8, 2.6)); r.c(L, hoof, (x, 0.65, 0), (2.7, 1.3, 2.9)); [r.c(L, hoof, (x + q * 0.68, 0.5, -1.5), (1.15, 1.0, 0.8)) for q in (1, -1)]
    return r


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': P = {'right_arm': {'r': (-14, 0, 4)}, 'left_arm': {'r': (-60, 6, 0)}}; contact([(zombified_piglin(), dict(pose=P, face=(27, (0, 28, -2)))), (zombified_piglin(), dict(pose=REACH, yaw=-32, back=90, fyaw=-28, face=(27, (0, 28, -2)))), (zombified_piglin_baby(), dict(pose=REACH, center=(0, 8, 0), zoom=19, face=(32, (0, 12, -2))))], sys.argv[1])
    else: store(zombified_piglin()); store(zombified_piglin_baby())
