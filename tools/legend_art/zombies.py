"""The dead that walk: somebody that was put into the ground in his clothes and came out again, and what the desert, the sea and the snow have made of others like him."""
from night import *

ROT = ramp('141d0d 2a3f1b 48692d 6b9145 90b563 bcd48f'); ROT2 = ramp('1c2312 34401f 56612f 7c8344 a4a45c'); TEAL = ramp('062b2c 0b4f50 137b79 25a39c 62cbbf'); HAIR = ramp('140c07 2a1a0f 45301c 65492c 8a6a44'); JEANS = ramp('100f2e 1e1b52 322d80 4b46a8 7a75cc')


def face(r, sk, x0=0, y0=28, z0=0, h='head', eyes=None, dark=None, teeth=None, nose='half', droop=(10, -14), ears=(1, 1), jaw=(8, 5), cheek=1, lids=(0.55, 1.0), brow=None, lit=False, sizes=((1.4, 1.2), (1.2, 0.95))):
    """a dead face: heavy brow, two unlike eyes deep in their sockets, half a nose, a cheek that has gone, and a jaw that hangs askew"""
    teeth = teeth or tooth(3, 0.1); dark = dark or sk; brow = brow or sk; e0, e1 = eyes
    # skull: crown, back, temples and cheekbones
    r.c(h, sk, (x0, y0 + 1.5, z0 + 0.35), (7.8, 5.0, 7.3)); r.c(h, sk, (x0, y0 + 4.0, z0 + 0.5), (6.4, 0.7, 6.0)); r.c(h, sk, (x0, y0 - 1.9, z0 + 1.3), (6.6, 2.0, 4.9)); r.c(h, void, (x0, y0 - 0.6, z0 - 2.4), (6.4, 2.4, 1.4))
    for q in (1, -1):
        r.c(h, sk, (x0 + q * 3.35, y0 - 0.7, z0 - 2.2), (1.3, 2.4, 3.0)); r.c(h, sk, (x0 + q * 1.95, y0 - 1.75, z0 - 3.05), (2.6, 0.95, 1.3)); r.c(h, void, (x0 + q * 1.8, y0 - 0.2, z0 - 3.2), (2.7, 2.4, 0.3))
        d = droop[0] if q > 0 else droop[1]; r.tilt(h, brow, (x0 + q * 0.3, y0 + 1.15, z0 - 3.35), (8, 0, -d if q > 0 else -d), (0 if q > 0 else -4.0, -0.55, -0.8), (4.0, 1.3, 1.7))
        big = q > 0; w, hh = sizes[0 if big else 1]; r.c(h, e0 if big else e1, (x0 + q * 1.8, y0 - 0.2, z0 - 3.3), (w, hh, 0.5), tag='eyes' if lit else None)
        k = lids[0 if big else 1]; r.c(h, dark, (x0 + q * 1.8, y0 + 0.85 - k / 2 + 0.1, z0 - 3.45), (2.3, k, 0.6)); r.c(h, dark, (x0 + q * 1.8, y0 - 1.2, z0 - 3.4), (2.0, 0.4, 0.5))
        if ears[0 if q > 0 else 1]: r.tilt(h, sk, (x0 + q * 3.9, y0 - 0.1, z0 + 0.3), (0, q * -22, 0), (0 if q > 0 else -0.6, -1.0, -0.2), (0.6, 2.0, 1.3))
        else: r.c(h, dark, (x0 + q * 3.95, y0 - 0.2, z0 + 0.6), (0.3, 1.0, 0.7))
    if nose == 'half': r.c(h, sk, (x0, y0 + 0.1, z0 - 3.5), (0.95, 1.5, 1.0)); r.c(h, dark, (x0 + 0.1, y0 - 0.95, z0 - 3.65), (1.3, 0.8, 1.0)); r.c(h, void, (x0 - 0.45, y0 - 1.2, z0 - 3.98), (0.6, 0.75, 0.5))
    elif nose == 'none': r.c(h, sk, (x0, y0 + 0.3, z0 - 3.4), (0.9, 1.1, 0.8)); [r.tilt(h, void, (x0 + q * 0.36, y0 - 0.85, z0 - 3.62), (0, 0, q * -20), (-0.26, -0.5, -0.2), (0.52, 1.0, 0.4)) for q in (1, -1)]
    # upper lip, teeth, and the hollow behind them: it moans, it does not grin
    r.c(h, sk, (x0, y0 - 1.75, z0 - 3.0), (4.4, 0.8, 1.6)); r.c(h, void, (x0, y0 - 2.9, z0 - 1.0), (4.6, 2.2, 3.9)); [r.tilt(h, sk, (x0 + q * 2.2, y0 - 1.9, z0 - 2.9), (0, 0, q * -10), (-0.5, -1.5, -0.7), (1.0, 1.7, 1.5)) for q in (1, -1)]
    for i, (x, w, L) in enumerate(((-1.45, 0.5, 0.6), (-0.8, 0.55, 1.1), (0.45, 0.6, 0.75), (1.05, 0.5, 0.5), (1.5, 0.45, 0.95))): r.box(h, teeth, (x0 + x - w / 2, y0 - 2.0 - L, z0 - 3.5), (w, L, 0.45))
    # the cheek that has gone: teeth from the side, and a string of skin
    if cheek:
        r.c(h, void, (x0 - cheek * 2.95, y0 - 2.5, z0 - 1.3), (0.6, 1.6, 2.2))
        for i in range(3): r.box(h, teeth, (x0 - cheek * 3.1 - 0.25, y0 - 2.9, z0 - 2.3 + i * 0.75), (0.5, 0.75, 0.55))
        r.tilt(h, sk, (x0 - cheek * 3.3, y0 - 1.7, z0 + 0.1), (0, 0, cheek * 4), (-0.25, -2.3, -0.4), (0.5, 2.3, 0.8))
    for q in (1, -1):
        if q != -cheek or not cheek: r.c(h, sk, (x0 + q * 2.95, y0 - 2.6, z0 - 0.7), (0.9, 2.0, 3.0))
    j = r.bone('jaw', h, (x0, y0 - 2.2, z0 + 1.7), (jaw[0], 0, jaw[1])); r.c(j, sk, (x0, y0 - 4.5, z0 - 0.9), (4.8, 1.1, 5.0)); r.c(j, sk, (x0, y0 - 4.75, z0 - 3.2), (2.6, 1.3, 0.9)); r.c(j, void, (x0, y0 - 3.5, z0 - 0.6), (4.0, 1.3, 3.6))
    for q in (1, -1): r.c(j, sk, (x0 + q * 2.5, y0 - 3.5, z0 + 0.7), (0.8, 2.4, 1.9))
    for x, w, L in ((-1.55, 0.5, 0.9), (-0.9, 0.5, 0.5), (-0.2, 0.55, 0.65), (1.35, 0.55, 1.0)): r.box(j, teeth, (x0 + x - w / 2, y0 - 4.05, z0 - 3.25), (w, L, 0.45))


def hand(r, A, s, x, sk, nail, y=12.0, w=2.7, z=0, spread=0.0):
    """palm, three fingers and a thumb, each with a long nail. The front of the arm looks up when a zombie stretches it out"""
    r.c(A, sk, (x, y + 1.3, z), (w, 1.7, w + 0.2))
    for i in range(3): q = r.tilt(A, sk, (x + (i - 1) * w * 0.33, y + 0.6, z - 0.5), (-10 + 8 * (i == 1), 0, (1 - i) * -5 - spread * (1 - i)), (-0.38, -1.35, -0.4), (0.76, 1.5, 0.9)); r.tilt(q, nail, (x + (i - 1) * w * 0.33, y - 0.6, z - 0.5), (24, 0, 0), (-0.26, -0.95, -0.25), (0.52, 1.0, 0.5))
    q = r.tilt(A, sk, (x - s * w * 0.5, y + 1.6, z - 0.3), (-8, 0, s * -26), (-0.4, -1.5, -0.45), (0.8, 1.6, 0.9)); r.tilt(q, nail, (x - s * w * 0.5, y + 0.3, z - 0.3), (16, 0, s * 14), (-0.25, -0.8, -0.25), (0.5, 0.8, 0.5))


def frame(r):
    """the bones of a grown humanoid of the game"""
    r.bone('head', None, (0, 24, 0)); r.bone('hat', 'head', (0, 24, 0)); r.bone('body', None, (0, 24, 0))
    for s, side in ((-1, 'right'), (1, 'left')): r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.bone(f'{side}_leg', None, (s * 1.9, 12, 0))


def foot(r, L, x, sk, nail, z=0):
    r.c(L, sk, (x, 1.5, z + 0.3), (2.7, 1.5, 2.9)); r.c(L, sk, (x, 0.65, z - 0.5), (3.0, 1.3, 3.4))
    for i in range(3): r.box(L, sk, (x + (i - 1) * 1.0 - 0.42, 0, z - 3.0 + 0.3 * abs(i - 1)), (0.84, 0.95, 1.2)); r.box(L, nail, (x + (i - 1) * 1.0 - 0.28, 0.25, z - 3.25 + 0.3 * abs(i - 1)), (0.56, 0.5, 0.5))


def zombie():
    r = Fine('zombie', 4); frame(r); sk = skin(ROT, 3, stains=ROT2, much=0.34); dull = skin(ROT, 5, base=0.34); nail = plain('2a2418'); bone = charred(BONE, seed=9, base=0.55, rough=0.2)
    shirt = lambda seed, **k: cloth(TEAL, seed, dirt=EARTH, **k); jeans = lambda seed, **k: cloth(JEANS, seed, **k); hide_ = leather(seed=4)
    face(r, sk, dark=dull, eyes=(eyeball('d2d3a6', 'a3a86f', '23260f', at=(0.42, 0.62), size=0.4), eyeball('b9bb88', '949a62', '23260f', at=(0.6, 0.7), size=0.36, small=0.12)), droop=(15, 4), jaw=(9, 5), lids=(0.7, 1.0))
    # what is left of brown hair, and the bare bone beside it: he was somebody like you
    hair = lambda s, **k: fur(HAIR, 80 + s, base=0.5, **{'torn': 2.0, **k}); h = 'head'; r.c(h, hair(1, torn=0.0), (1.1, 32.2, 0.6), (6.0, 1.0, 7.4)); r.c(h, hair(2), (0.4, 30.2, 4.1), (7.8, 5.0, 0.9)); r.c(h, hair(3), (4.0, 30.6, 0.9), (0.8, 4.2, 6.2)); r.c(h, hair(4), (-3.95, 30.4, 2.6), (0.7, 3.8, 2.8))
    r.c(h, hair(5, torn=1.3), (2.3, 31.5, -3.5), (3.9, 2.0, 0.7)); r.c(h, hair(6, torn=1.0), (-0.3, 31.9, -3.45), (1.6, 1.4, 0.6)); r.c(h, bone, (-2.9, 32.05, -1.2), (1.9, 0.5, 2.6)); r.c(h, bone, (-3.75, 31.1, -1.2), (0.6, 1.7, 2.0)); r.tilt(h, void, (-3.0, 32.25, -1.2), (0, 34, 0), (-0.12, -0.1, -1.1), (0.24, 0.2, 2.0))
    # neck, chest in what was a good shirt, a torn side with ribs, belly, belt
    r.c('body', sk, (0, 24.0, 0.3), (3.8, 1.6, 3.4)); r.c('body', shirt(11, torn=2.0, rise=0), (0, 19.6, 0), (8.0, 8.6, 4.2)); r.c('body', sk, (0, 15.6, 0.1), (6.8, 5.2, 3.5))
    r.c('body', shirt(12, rise=0), (0, 23.5, -0.1), (5.4, 0.9, 4.4)); [r.tilt('body', shirt(13 + q, rise=0, base=0.6), (q * 0.5, 23.9, -2.3), (0, 0, q * -38), (-0.6, -2.6, -0.2), (1.3, 2.8, 0.5)) for q in (1, -1)]; r.c('body', sk, (0, 22.8, -2.05), (1.6, 1.6, 0.4))
    r.c('body', void, (2.2, 16.6, -1.8), (3.2, 4.0, 0.5)); ribs_at(r, 'body', bone, 2.3, 17.9, -2.05, 3.3, 3, 1.35, 8); r.c('body', void, (3.45, 16.6, -0.3), (0.5, 4.0, 2.6)); [r.c('body', bone, (3.6, 17.7 - i * 1.35, -0.4), (0.6, 0.7, 2.8)) for i in range(3)]
    for x, w, L, z, a in ((-2.6, 2.6, 5.4, -2.35, -4), (0.4, 1.8, 3.4, -2.3, 5)): r.tilt('body', shirt(20 + int(x), torn=2.4, rise=0), (x, 17.8, z), (-3, 0, a), (-w / 2, -L, 0), (w, L, 0))
    for x, w, L in ((-2.2, 3.4, 6.6), (1.6, 3.6, 5.2)): r.tilt('body', shirt(26 + int(x), torn=2.8, rise=0), (x, 17.6, 2.35), (4, 0, x * 1.5), (-w / 2, -L, 0), (w, L, 0))
    r.c('body', jeans(30), (0, 12.8, 0), (7.7, 2.0, 4.1)); r.c('body', hide_, (0, 13.7, 0), (7.9, 0.9, 4.3)); r.c('body', metal(seed=2), (-0.4, 13.7, -2.25), (1.5, 1.3, 0.4)); r.c('body', hide_, (-0.4, 13.7, -2.4), (0.6, 0.5, 0.3)); r.tilt('body', hide_, (1.2, 13.7, -2.3), (0, 0, -34), (0, -0.4, -0.15), (2.2, 0.8, 0.3))
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 6.0
        if s < 0:
            r.c(A, shirt(40, torn=1.4, rise=0), (x, 20.9, 0), (4.0, 6.0, 4.0)); r.c(A, sk, (x, 17.4, 0), (3.0, 3.4, 3.0)); r.c(A, sk, (x, 14.9, 0), (2.7, 2.8, 2.8))
            q = r.tilt(A, shirt(41, torn=2.6, rise=0), (x, 18.6, 1.9), (84, 0, 0), (-1.7, -4.6, 0), (3.4, 4.6, 0), name='hang_r')
        else:
            r.c(A, shirt(42, torn=1.8, rise=0), (x, 21.8, 0), (4.0, 4.4, 4.0)); r.c(A, sk, (x, 19.4, 0), (3.0, 3.8, 3.0)); r.c(A, sk, (x, 17.3, 0.1), (2.7, 1.8, 2.7))
            # two bones where the forearm was
            r.c(A, bone, (x - 0.6, 15.2, 0), (0.8, 3.4, 0.9)); r.c(A, bone, (x + 0.55, 15.2, 0.2), (0.75, 3.4, 0.85)); r.tilt(A, sk, (x + 0.2, 16.8, 1.0), (0, 0, 5), (-1.0, -2.6, -0.35), (2.0, 2.8, 0.7)); r.c(A, sk, (x, 13.8, 0), (2.4, 0.8, 2.4))
        hand(r, A, s, x, sk, nail)
        L, x = f'{side}_leg', s * 1.95
        r.c(L, jeans(50 + s), (x, 9.0, 0), (3.7, 6.2, 3.9))
        if s < 0: r.tilt(L, cloth(EARTH, 57, base=0.62), (x - 0.2, 7.4, -2.0), (0, 0, 8), (-1.1, -1.1, -0.15), (2.2, 2.2, 0.3))
        if s < 0: r.c(L, jeans(55, rise=0), (x, 4.6, 0.1), (3.3, 4.6, 3.5)); r.c(L, hide_, (x, 2.6, 0), (3.6, 2.4, 3.8)); r.c(L, hide_, (x, 0.95, -0.5), (3.7, 1.5, 4.9)); r.c(L, leather(seed=6, base=0.26), (x, 0.2, -0.5), (3.9, 0.4, 5.1)); r.c(L, leather(seed=7, base=0.66), (x, 3.7, 0), (3.8, 0.5, 4.0))
        else: r.c(L, sk, (x, 6.0, -0.1), (3.0, 1.8, 3.3)); r.c(L, jeans(56, torn=2.2), (x, 4.0, 0.1), (3.4, 3.8, 3.6)); r.c(L, sk, (x, 3.0, 0.2), (2.3, 3.0, 2.3)); foot(r, L, x, sk, nail)
    return r


DRY = ramp('1c120a 3a2717 5e4327 84633d ab8859 d2b483'); ROBE = ramp('3d2f1c 6d5635 a08456 cdb180 ead7a8'); MADDER = ramp('260c08 511d14 843326 b25440 d88a6c'); UMBER = ramp('120c07 281b10 42301d 604a2f 84694a')
SEA = ramp('081c20 103539 1b5557 2f7d78 58a797 9ed2bc'); SEA2 = ramp('0c2a22 1a4836 2e6b4a 4f9064 86b888'); KELP = ramp('0c1c08 1c3a10 33601c 588a2a 94b84a'); NAVY = ramp('0c1220 1b2840 30435f 53698a 8a9fba'); SAIL = ramp('3c3a34 6e6a5c a09a86 cac4ac ebe6d0'); SCARLET = ramp('240a0c 56161a 8e2828 c04a3e e08468'); CORAL = ramp('521a34 963058 d85480 f590a4 ffd0cc'); SHELL = ramp('4a4038 857668 bcab98 e4d8c4 fff8ea')
COLD = ramp('0e1e2c 1c3a4e 345f76 5b8ca0 90b9c6 cbe4ea'); BLACKENED = ramp('05080c 0c131a 18232c 2a3842 445560'); COAT = ramp('0a1420 15293c 24455f 3f6a86 7ba0b4'); FUR = ramp('2a241f 51463c 7d6f60 aa9b88 d4c8b6'); PELT = ramp('130d09 2a1e15 453426 66503a 8e7455')
GLACE = ramp('1c5a94 3f92cc 7cc6ee b8e8fb f2fdff')


def ice(seed=1, base=0.55):
    """clear ice: hard light on its edges, a crack inside"""
    def m(f):
        e = f.edge / f.k; t = base + 0.3 * (f.t - 0.5) + 0.22 * (e < 0.26) + 0.2 * (np.abs(noise(f.p, 1.7, seed) - 0.5) < 0.05); return tone(f, t, GLACE, ao=0)
    return m


def fur(colours, seed=1, torn=0.7, base=0.6):
    """a border of fur: short locks, and none of them as long as the next"""
    def m(f):
        q = f.x + f.z if f.side not in 'ud' else f.x + 7 * np.floor(f.z); n = noise(np.stack([q, 0 * q, 0 * q], -1), 0.5, seed); rgb, a, _ = tone(f, base + 0.5 * (n - 0.5) + 0.2 * (f.t - 0.5), colours, ao=0.05)
        if f.side not in 'ud': a = np.where(f.y - f.lo[1] < torn * n, 0.0, a)
        elif f.side == 'd' and torn: a = 0 * a
        return rgb, a, None
    return m


def net(colours, seed=1, step=2.3):
    """a fishing net: ropes, and air between them"""
    def m(f):
        a, b = (f.x, f.y) if f.side in 'ns' else (f.z, f.y) if f.side in 'we' else (f.x, f.z); d = np.minimum(np.abs((a + b) / step % 1 - 0.5), np.abs((a - b) / step % 1 - 0.5)); on = d < 0.075; rgb, _, _ = tone(f, 0.55 + 0.2 * (noise(f.p, 1, seed) - 0.5), colours, ao=0); return rgb, np.where(on, 255.0, 0), None
    return m


def body(r, sk, chest=(7.0, 7.4, 3.8), belly=(6.2, 5.2, 3.2), neck=(3.6, 1.8, 3.2)):
    r.c('body', sk, (0, 24.0, 0.3), neck); r.c('body', sk, (0, 20.0, 0), chest); r.c('body', sk, (0, 15.4, 0.1), belly)


def dry_ribs(r, mat, ys, w=2.7, z=-1.95):
    """ribs that show under skin which has dried over them"""
    for i, y in enumerate(ys):
        for q in (1, -1): r.tilt('body', mat, (q * 0.55, y, z), (0, 0, q * -9), (0 if q > 0 else -w, -0.3, -0.18), (w, 0.6, 0.5))


def husk():
    r = Fine('husk', 4); frame(r); sk = skin(DRY, 103, stains=ramp('1c120a 332114 4d3520 6b4d30 8c6b45'), much=0.3); dull = skin(DRY, 105, base=0.3); nail = plain('1a120c')
    robe = lambda s, **k: cloth(ROBE, 110 + s, **k); red = lambda s, **k: cloth(MADDER, 140 + s, **k); dark = lambda s, **k: cloth(UMBER, 160 + s, **k); lit = ember(COAL, scale=0.8, base=0.72, much=0.4)
    face(r, sk, dark=dull, eyes=(lit, lit), nose='none', droop=(16, -12), ears=(0, 0), jaw=(12, -4), lids=(0.25, 0.25), cheek=-1, lit=True, sizes=((0.95, 0.8), (0.85, 0.7)))
    # the cloth of somebody who knew the desert, tied with a red cord; it did not help him
    h = 'head'; r.c(h, robe(1), (0, 32.3, 0.6), (8.4, 1.0, 7.4)); r.c(h, robe(2), (0, 30.6, -3.35), (8.3, 1.3, 0.9)); r.c(h, robe(3, torn=1.0), (0, 28.0, 4.35), (8.4, 8.6, 0.8))
    for q in (1, -1): r.c(h, robe(4 + q), (q * 4.25, 28.6, 1.1), (0.9, 7.6, 7.2)); r.tilt(h, robe(7 + q, torn=1.6), (q * 4.35, 26.6, -1.6), (0, 0, q * 5), (-0.4, -4.6, -1.0), (0.8, 5.0, 2.0))
    r.c(h, red(1), (0, 31.2, 0.5), (9.0, 0.7, 8.4)); r.c(h, red(2), (0, 30.3, 0.7), (8.9, 0.45, 8.3)); r.tilt(h, red(3, torn=1.2), (2.6, 31.0, 4.95), (6, 0, 10), (-0.5, -5.0, 0), (1.0, 5.0, 0)); r.tilt(h, red(4, torn=1.2), (3.6, 31.0, 4.95), (9, 0, -8), (-0.4, -3.8, 0), (0.8, 3.8, 0))
    body(r, sk, chest=(6.8, 7.4, 3.6), belly=(5.4, 5.4, 2.8)); dry_ribs(r, skin(DRY, 107, base=0.66), (21.4, 20.1, 18.8, 17.5)); r.c('body', skin(DRY, 108, base=0.62), (0, 19.8, -1.9), (0.9, 4.8, 0.5))
    # scarf, an open robe, a red sash
    r.c('body', robe(10), (0, 23.7, 0), (6.6, 1.8, 5.2)); r.tilt('body', robe(11), (0, 23.1, -2.4), (14, 0, -8), (-3.2, -0.9, -0.5), (6.4, 1.7, 1.1)); r.tilt('body', robe(12, torn=2.2), (-2.2, 22.8, -2.7), (3, 0, -3), (-1.1, -7.0, 0), (2.2, 7.0, 0), name='sway0')
    for q in (1, -1): r.c('body', robe(14 + q, torn=1.4), (q * 3.2, 18.3, -0.1), (1.9, 10.4, 4.4)); r.tilt('body', robe(17 + q, torn=2.6), (q * 2.6, 13.4, 2.2), (6, 0, q * 5), (-1.9, -7.2, 0), (3.8, 7.2, 0), name=f'sway{1 if q > 0 else 2}')
    r.c('body', robe(20, torn=1.0), (0, 18.0, 2.0), (7.6, 10.6, 0.7)); r.c('body', red(5), (0, 14.2, 0), (7.4, 1.9, 4.4)); r.tilt('body', red(6), (0, 14.2, -2.2), (0, 0, 9), (-3.6, -0.5, -0.25), (7.2, 0.9, 0.5)); r.tilt('body', red(7, torn=1.8), (1.9, 13.8, -2.5), (4, 0, 5), (-0.8, -6.2, 0), (1.6, 6.2, 0), name='sway3'); r.c('body', dark(1), (0, 12.6, 0), (7.4, 1.7, 3.9))
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 6.0; r.c(A, sk, (x, 19.0, 0), (2.4, 5.4, 2.5)); r.c(A, sk, (x, 16.4, 0.1), (2.6, 1.4, 2.7)); r.c(A, sk, (x, 14.8, 0), (2.1, 3.0, 2.2))
        r.c(A, robe(30 + s, torn=2.0 if s > 0 else 1.0), (x, 21.6 if s > 0 else 20.6, 0), (3.9, 4.8 if s > 0 else 6.8, 4.0)); [r.tilt(A, robe(33 + i), (x, 15.6 - i * 1.0, 0), (0, 0, s * (9 - 16 * i)), (-1.3, -0.4, -1.3), (2.6, 0.8, 2.6)) for i in range(2)]
        r.tilt(A, robe(36 + s, torn=2.2), (x, 18.6 if s < 0 else 20.4, 1.9), (84, 0, 0), (-1.6, -4.4, 0), (3.2, 4.4, 0), name=f'hang_{side[0]}'); hand(r, A, s, x, sk, nail, w=2.3)
        L, x = f'{side}_leg', s * 1.95; r.c(L, dark(4 + s), (x, 9.2, 0), (3.6, 5.8, 3.8)); r.c(L, dark(6 + s, torn=2.4), (x, 5.4, 0.1), (3.3, 4.2, 3.5)); r.c(L, sk, (x, 3.4, 0.1), (2.0, 4.4, 2.1))
        [r.tilt(L, robe(40 + i + s), (x, 3.9 - i * 1.1, 0.1), (0, 0, s * (-8 + 15 * i)), (-1.25, -0.45, -1.25), (2.5, 0.9, 2.5)) for i in range(3)]; foot(r, L, x, sk, nail); r.c(L, leather(seed=170), (x, 0.15, -0.5), (3.3, 0.35, 4.6)); r.tilt(L, leather(seed=171), (x, 1.2, -1.7), (-12, 0, 0), (-1.65, -0.3, -0.4), (3.3, 0.7, 0.8))
    return r


def drowned():
    r = Fine('drowned', 4); frame(r); sk = skin(SEA, 203, stains=SEA2, much=0.34); dull = skin(SEA, 205, base=0.28); nail = plain('0b2a2c'); lit = ember(ramp('0a4a5c 18a0b4 5cf0e8 d0fff6 ffffff'), scale=0.9, base=0.7, much=0.4)
    shirt = lambda s, **k: cloth(SAIL, 210 + s, stripes=(NAVY, 0.9, 1.1), **k); kelp = lambda s, **k: cloth(KELP, 240 + s, **k); red = lambda s, **k: cloth(SCARLET, 260 + s, **k); trousers = lambda s, **k: cloth(NAVY, 270 + s, **k); rope = cloth(ramp('3a2c18 6b5432 9c8052 c8ab78'), 280, base=0.55); shell = skin(SHELL, 285, base=0.6); coral = skin(CORAL, 286, base=0.55, soft=0.2)
    face(r, sk, dark=dull, eyes=(lit, lit), nose='none', droop=(10, -4), ears=(0, 0), jaw=(11, 3), lids=(0.2, 0.55), cheek=0, lit=True, sizes=((1.35, 1.2), (1.35, 1.0)))
    h = 'head'
    # ears like fins, gills, a red kerchief that has kept its colour, and what the sea has hung on him
    for q in (1, -1):
        for i, (a, L) in enumerate(((34, 2.6), (8, 3.0), (-20, 2.2))): r.tilt(h, skin(SEA, 206, base=0.62), (q * 3.8, 27.7 - i * 0.5, 0.4), (0, q * -34, q * -a), (0 if q > 0 else -L, -0.35, -0.2), (L, 0.7, 0.4)); 
        r.tilt(h, cloth(SEA2, 207, base=0.6), (q * 3.8, 27.4, 0.6), (0, q * -34, q * -8), (0 if q > 0 else -2.4, -1.3, 0), (2.4, 2.9, 0))
    r.c(h, red(1), (0, 31.8, 0.4), (8.3, 1.5, 7.7)); r.c(h, red(2), (0, 30.75, 0.3), (8.7, 0.9, 8.1)); r.c(h, red(3), (3.0, 30.4, 4.6), (1.6, 1.4, 1.0)); r.tilt(h, red(4, torn=1.4), (3.4, 30.2, 5.0), (14, 0, 12), (-0.7, -5.2, 0), (1.4, 5.2, 0)); r.tilt(h, red(5, torn=1.4), (2.6, 30.2, 5.0), (8, 0, -10), (-0.6, -4.2, 0), (1.2, 4.2, 0))
    for i, (x, z, L, w, ry) in enumerate(((-3.2, 4.4, 9, 1.8, 0), (-1.0, 4.5, 7, 1.6, 0), (-4.45, 1.6, 7.4, 1.8, 90), (4.45, 2.4, 6, 1.6, 90), (-4.4, -1.4, 4.4, 1.2, 90))): r.tilt(h, kelp(i, torn=2.0), (x, 30.4, z), (0, ry, 0), (-w / 2, -L, 0), (w, L, 0), name=f'kelp{i}')
    def branch(b, at, turns, L, w):
        q = r.tilt(b, coral, at, turns, (-w / 2, 0, -w / 2), (w, L, w)); e = (at[0], at[1] + L, at[2]); r.c(q, skin(CORAL, 287, base=0.85), (e[0], e[1], e[2]), (w * 1.25, 0.5, w * 1.25)); return q
    branch(h, (-3.6, 30.6, 3.4), (-34, 0, -48), 3.0, 1.1); branch(h, (-3.4, 30.8, 3.8), (-58, 0, -20), 2.2, 0.9)
    body(r, sk); r.c('body', shirt(1, torn=3.2), (0, 19.0, 0), (7.9, 9.4, 4.2)); r.c('body', sk, (0, 22.9, -1.9), (2.4, 1.8, 0.7)); [r.tilt('body', shirt(3 + q), (q * 0.9, 23.9, -2.2), (0, 0, q * -30), (-0.5, -2.8, -0.2), (1.0, 3.0, 0.5)) for q in (1, -1)]
    r.tilt('body', shirt(6, torn=3.0), (1.6, 17.4, -2.3), (-3, 0, 4), (-1.6, -4.6, 0), (3.2, 4.6, 0)); r.tilt('body', shirt(7, torn=3.0), (0, 17.0, 2.3), (4, 0, 0), (-3.6, -5.4, 0), (7.2, 5.4, 0))
    # the net that caught him, over a shoulder and to the hip
    r.tilt('body', net(ramp('2c2618 57492e 83714a b09c6c'), 290), (1.0, 18.6, -2.75), (0, 0, 24), (-2.4, -6.6, 0), (4.8, 12.6, 0)); r.tilt('body', net(ramp('2c2618 57492e 83714a b09c6c'), 291), (1.0, 18.6, 2.6), (0, 0, 24), (-2.4, -6.6, 0), (4.8, 12.6, 0)); r.c('body', skin(ramp('6a2408 b04a14 ec8030 ffc070'), 292, base=0.6), (-1.2, 18.9, -2.95), (1.0, 1.0, 0.4)); [r.tilt('body', skin(ramp('6a2408 b04a14 ec8030 ffc070'), 292, base=0.6), (-1.2, 18.9, -2.95), (0, 0, 72 * i + 10), (-0.32, 0.2, -0.16), (0.64, 1.5, 0.34)) for i in range(5)]
    r.c('body', rope, (0, 13.6, 0), (7.6, 0.9, 4.3)); r.c('body', rope, (1.8, 13.5, -2.4), (1.4, 1.4, 0.7)); r.tilt('body', rope, (1.6, 13.2, -2.5), (2, 0, 6), (-0.3, -4.0, -0.25), (0.6, 4.0, 0.5), name='sway0'); r.c('body', trousers(1), (0, 12.5, 0), (7.4, 1.6, 4.0))
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 6.0; r.c(A, sk, (x, 19.0, 0), (2.9, 5.6, 2.9)); r.c(A, sk, (x, 14.9, 0), (2.7, 4.0, 2.8)); r.c(A, shirt(20 + s, torn=2.0), (x, 21.4 if s < 0 else 22.0, 0), (3.9, 5.2 if s < 0 else 4.0, 4.0))
        r.tilt(A, kelp(20 + s, torn=2.0), (x, 15.4, 1.5), (84, 0, 0), (-0.9, -5.6, 0), (1.8, 5.6, 0), name=f'hang_{side[0]}'); r.tilt(A, kelp(22 + s), (x, 15.6, 0), (0, 0, s * 12), (-1.55, -0.5, -1.55), (3.1, 1.0, 3.1))
        if s > 0: [branch(A, (x + dx, 23.6, dz), (a, 0, b), L, w) for dx, dz, a, b, L, w in ((0.6, 0.6, -14, 26, 3.8, 1.2), (-0.4, 0.9, -22, -10, 2.8, 1.0), (0.9, -0.8, 18, 40, 2.4, 0.9))]
        else: r.c(A, shell, (x - 0.3, 24.0, 0.1), (3.0, 0.8, 2.8)); r.c(A, shell, (x - 0.5, 24.7, 0.2), (2.0, 0.8, 1.9)); r.c(A, skin(SHELL, 288, base=0.8), (x - 0.7, 25.3, 0.3), (1.0, 0.7, 1.0))
        hand(r, A, s, x, sk, nail, w=2.8, spread=9); r.c(A, cloth(SEA2, 208, base=0.6), (x, 11.5, -0.62), (2.7, 1.3, 0))
        L, x = f'{side}_leg', s * 1.95; r.c(L, trousers(3 + s), (x, 9.0, 0), (3.6, 6.2, 3.8)); r.c(L, trousers(6 + s, torn=2.6), (x, 5.8, 0), (3.7, 4.4, 3.9)); r.c(L, sk, (x, 3.6, 0.1), (2.4, 4.8, 2.5)); foot(r, L, x, sk, nail); r.tilt(L, cloth(SEA2, 209, base=0.62), (x, 0.55, -2.3), (0, 0, 0), (-1.6, 0, -1.7), (3.2, 0, 1.8))
        for i, (y, a, w) in enumerate(((7.4, 0, 1.1), (6.4, 1, 0.8))): r.c(L, shell, (x + s * 1.9, y, -0.7 + a), (0.6, w, w))
    return r


def frostbite():
    r = Fine('frostbite', 4); frame(r); sk = skin(COLD, 303, stains=ramp('0c1822 182c3a 2a4858 446a7a 6c93a0'), much=0.26); dull = skin(COLD, 305, base=0.26); black = skin(BLACKENED, 306, base=0.5); nail = plain('05070a'); lit = ember(ICE, scale=0.9, base=0.7, much=0.4)
    coat = lambda s, **k: cloth(COAT, 310 + s, **{'dirt': ramp('6a8698 9ab4c4 cadbe6 eef5fa'), 'rise': 0, **k}); hair = lambda s, **k: fur(FUR, 330 + s, **k); hide_ = lambda s, **k: cloth(PELT, 350 + s, **k); snow = skin(ramp('8aa4b8 b6ccda dbe8f0 f6fbfd ffffff'), 360, base=0.7); I = ice(365)
    face(r, sk, dark=dull, eyes=(lit, lit), nose='half', droop=(12, -8), ears=(0, 0), jaw=(7, -4), lids=(0.45, 0.6), cheek=0, lit=True, sizes=((1.15, 0.9), (1.1, 0.85))); h = 'head'; r.c(h, black, (0.1, 27.0, -3.85), (1.5, 0.95, 1.2))
    # the hood of a coat that was made for the mountains, snow on it, and ice where his breath was
    r.c(h, coat(1), (0, 32.4, 1.0), (8.6, 1.0, 7.2)); r.c(h, coat(2), (0, 28.4, 4.5), (8.6, 8.4, 0.9)); r.c(h, hair(1), (0, 32.0, -3.4), (9.6, 1.8, 1.7)); r.c(h, snow, (0.8, 33.2, 1.2), (6.2, 0.8, 5.0)); r.c(h, snow, (1.4, 33.8, 1.6), (3.6, 0.6, 3.0))
    for q in (1, -1): r.c(h, coat(4 + q), (q * 4.35, 28.6, 1.4), (0.9, 8.0, 6.4)); r.c(h, hair(3 + q), (q * 4.4, 28.2, -2.9), (1.5, 8.0, 1.8))
    for x, y, L in ((-3.1, 29.9, 1.3), (-2.2, 29.8, 0.8), (2.6, 30.1, 1.5), (3.3, 30.3, 0.9)): r.box(h, I, (x - 0.25, y - L, -4.35), (0.5, L, 0.5))
    for i, (x, L) in enumerate(((-1.7, 1.6), (-1.0, 2.8), (-0.2, 3.6), (0.6, 2.4), (1.4, 3.0), (2.0, 1.3))): r.box('jaw', I, (x - 0.33, 23.0 - L, -3.75 + 0.15 * (i % 2)), (0.66, L, 0.6))
    body(r, sk); r.c('body', coat(10, rise=5.5), (0, 18.6, 0), (8.0, 10.8, 4.4)); r.c('body', hair(10), (0, 23.6, 0), (7.0, 1.8, 5.4)); r.c('body', hair(11), (0, 13.0, 0), (8.5, 1.5, 4.9)); r.c('body', hair(12, torn=0.3), (0.2, 18.2, -2.3), (1.2, 9.6, 0.5)); r.c('body', hide_(1), (0, 15.6, 0), (8.2, 1.0, 4.6)); r.c('body', metal(IRON, 3), (0.2, 15.6, -2.6), (1.5, 1.4, 0.5))
    [r.c('body', leather(seed=351, base=0.6), (-1.1, y, -2.35), (1.3, 0.5, 0.4)) for y in (21.4, 19.4, 17.6)]
    # a coil of rope and an ice axe never used again; crystals that have grown out of his back
    for x, y, z, rx, rz, L, w in ((2.0, 21.8, 2.0, -58, 22, 6.0, 1.9), (0.2, 22.4, 2.0, -42, -6, 7.4, 2.2), (-1.8, 20.6, 2.0, -66, -26, 5.0, 1.7), (1.0, 18.6, 2.0, -84, 14, 4.0, 1.5)):
        q = r.tilt('body', I, (x, y, z), (rx, 0, rz), (-w / 2, 0, -w / 2), (w, L, w)); r.c(q, ice(366, 0.8), (x, y + L + 0.4, z), (w * 0.55, 0.9, w * 0.55))
    r.c('body', hide_(2), (0, 12.3, 0), (7.4, 1.4, 4.0))
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 6.0; r.c(A, coat(20 + s, torn=0.0 if s < 0 else 1.4, rise=3.6), (x, 19.8 if s < 0 else 20.8, 0), (3.9, 8.4 if s < 0 else 6.4, 4.0)); r.c(A, snow, (x + s * 0.2, 24.3, 0.1), (3.4, 0.9, 3.4)); r.c(A, snow, (x + s * 0.3, 24.9, 0.2), (2.0, 0.6, 2.2)); r.c(A, sk, (x, 15.6, 0), (2.7, 4.4, 2.8))
        if s < 0: r.c(A, hair(20), (x, 15.4, 0), (4.4, 1.6, 4.5)); hand(r, A, s, x, black, nail, w=2.7)
        else:
            # this arm froze through
            r.c(A, I, (x, 14.4, 0), (3.6, 4.2, 3.7)); r.tilt(A, I, (x + 0.8, 16.0, 0.4), (-20, 0, 24), (-0.7, 0, -0.7), (1.4, 3.0, 1.4)); hand(r, A, s, x, black, nail, w=2.7); r.c(A, ice(367), (x, 12.6, 0), (3.2, 1.2, 3.3))
        for i, (dx, L) in enumerate(((-1.2, 2.2), (0, 3.2), (1.1, 1.7))): r.tilt(A, I, (x + dx, 16.4 - 0.5 * i, 1.9), (82, 0, 0), (-0.32, -L, -0.3), (0.64, L, 0.6), name=f'ice_{side[0]}{i}')
        L, x = f'{side}_leg', s * 1.95; r.c(L, hide_(4 + s), (x, 9.0, 0), (3.6, 6.2, 3.9)); r.c(L, hide_(6 + s), (x, 5.2, 0), (3.4, 2.6, 3.6)); r.c(L, hair(30 + s), (x, 4.6, 0), (4.0, 1.5, 4.3)); r.c(L, leather(seed=353 + s), (x, 2.4, 0), (3.6, 4.0, 3.8)); r.c(L, leather(seed=355), (x, 0.95, -0.6), (3.7, 1.8, 5.0)); r.c(L, snow, (x, 1.95, -1.9), (3.0, 0.5, 2.2)); r.c(L, snow, (x, 0.3, -0.6), (4.0, 0.7, 5.3))
    return r


# ---- children: whole, round, with big eyes, in clothes that were bought to grow into

def child(name, sk, dark, eyes, seed=1, brows=(6, 6), mouth='tooth', ears=True, lit=False):
    r = Fine(name, 5); h = 'head'; r.bone(h, None, (0, 8.75, 0)); r.bone('hat', h, (0, 8.75, 0)); r.bone('body', None, (0, 6.5, 0))
    for s, side in ((-1, 'right'), (1, 'left')): r.bone(f'{side}_arm', None, (s * 3, 8.5, 0)); r.bone(f'{side}_leg', None, (s, 4, 0))
    r.c(h, sk, (0, 12.4, 0.1), (6.0, 4.7, 5.8)); r.c(h, sk, (0, 14.9, 0.2), (4.9, 0.5, 4.8)); r.c(h, sk, (0, 9.7, 0.1), (5.0, 1.4, 5.2))
    for q in (1, -1):
        r.c(h, sk, (q * 2.0, 10.35, -2.6), (1.8, 1.3, 1.0)); r.c(h, eyes[0 if q > 0 else 1], (q * 1.45, 11.75, -2.75), (1.5, 1.6, 0.5), tag='eyes' if lit else None); r.tilt(h, dark, (q * 1.45, 12.85, -2.85), (0, 0, q * brows[0 if q > 0 else 1]), (-0.95, -0.22, -0.3), (1.9, 0.5, 0.6))
        if ears: r.tilt(h, sk, (q * 2.9, 11.4, 0.4), (0, q * -24, 0), (0 if q > 0 else -0.6, -0.7, -0.2), (0.6, 1.5, 1.0))
    r.c(h, sk, (0, 10.95, -3.0), (0.8, 0.6, 0.6))
    if mouth: r.c(h, void, (0.15, 9.95, -2.66), (1.7, 0.62, 0.4)); r.box(h, tooth(seed), (0.35, 9.85, -2.98), (0.42, 0.42, 0.25)); r.box(h, tooth(seed), (-0.6, 9.62, -2.98), (0.42, 0.4, 0.25))
    return r


def limbs(r, sk, sleeve, leg, shoe, long=(5.0, 3.4), bare=(0, 0)):
    """arms in sleeves (long: how far they reach), small hands; legs and feet"""
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x, L = f'{side}_arm', s * 3.0, long[0 if s < 0 else 1]; r.c(A, sk, (x, 6.4, 0), (1.6, 4.2, 1.6)); r.c(A, sleeve, (x, 9.0 - L / 2, 0), (2.2, L, 2.2))
        if L < 4.8: r.c(A, sk, (x, 4.3, 0), (1.8, 1.0, 1.8)); [r.c(A, sk, (x + (i - 0.5) * 0.8, 3.65, -0.1), (0.6, 0.6, 0.9)) for i in range(2)]
        else: r.c(A, sk, (x, 3.8, 0), (1.3, 0.7, 1.3))
        G, x = f'{side}_leg', s * 1.0
        if leg is not None: r.c(G, leg, (x, 3.1, 0), (1.95, 2.2, 1.95))
        r.c(G, sk, (x, 1.6, 0), (1.5, 2.2, 1.5))
        if bare[0 if s < 0 else 1]: r.c(G, sk, (x, 0.45, -0.3), (1.8, 0.9, 2.4)); [r.box(G, sk, (x + (i - 1) * 0.58 - 0.24, 0, -1.85 + 0.12 * abs(i - 1)), (0.48, 0.55, 0.5)) for i in range(3)]
        else: r.c(G, shoe, (x, 0.95, -0.2), (2.05, 1.9, 2.6)); r.c(G, leather(seed=8, base=0.28), (x, 0.12, -0.2), (2.15, 0.3, 2.75))


def zombie_baby():
    sk = skin(ROT, 403, base=0.6, stains=ROT2, much=0.22); shirt = lambda s, **k: cloth(TEAL, 410 + s, **k); hair = lambda s, **k: fur(HAIR, 420 + s, **{'torn': 0.8, **k})
    r = child('zombie_baby', sk, skin(ROT, 404, base=0.36), (big_eye('f2f0cc', '8f9a3c', side=1), big_eye('f2f0cc', '8f9a3c', side=-1)), brows=(-8, 6)); h = 'head'
    # hair that nobody has combed for a long time
    r.c(h, hair(1, torn=0.0), (0, 15.1, 0.3), (6.3, 0.7, 5.8)); r.c(h, hair(2, torn=1.4), (0, 13.4, 3.1), (6.3, 3.4, 0.7)); r.c(h, hair(3, torn=1.4), (3.1, 13.7, 0.6), (0.6, 2.8, 5.0)); r.c(h, hair(4, torn=1.4), (-3.1, 13.7, 0.6), (0.6, 2.8, 5.0)); r.c(h, hair(5, torn=0.9), (0.9, 14.6, -2.95), (4.0, 1.5, 0.6))
    for x, z, a, b, L in ((0.4, 1.0, -26, 10, 1.9), (-0.7, 0.4, 12, 28, 1.5), (1.1, 0.0, 20, -24, 1.3)): r.tilt(h, hair(6, torn=0.0, base=0.7), (x, 15.3, z), (a, 0, b), (-0.4, -0.2, -0.35), (0.8, L, 0.7))
    r.c('body', sk, (0, 8.9, 0), (2.0, 0.6, 1.8)); r.c('body', shirt(1, torn=0.9), (0, 6.2, 0), (4.4, 5.6, 2.5)); r.c('body', shirt(2, base=0.62), (0, 8.8, 0), (2.8, 0.5, 2.6)); r.tilt('body', cloth(EARTH, 414, base=0.7), (0.9, 6.0, -1.3), (0, 0, -10), (-0.7, -0.7, -0.1), (1.4, 1.4, 0.25)); r.c('body', cloth(JEANS, 415), (0, 4.2, 0), (3.9, 0.9, 2.1))
    limbs(r, sk, shirt(3, torn=0.7), cloth(JEANS, 416), leather(seed=5), bare=(0, 1)); return r


def husk_baby():
    sk = skin(DRY, 433, base=0.62); robe = lambda s, **k: cloth(ROBE, 440 + s, **k); red = lambda s, **k: cloth(MADDER, 450 + s, **k); lit = [big_eye('ffe2a0', 'f08a1c', '5a1c04', side=q, glow=150) for q in (1, -1)]
    r = child('husk_baby', sk, skin(DRY, 434, base=0.34), lit, brows=(6, -4), ears=False, lit=True); h = 'head'
    # his father's headcloth: it slips over one brow and reaches the ground behind him
    r.c(h, robe(1), (0, 15.2, 0.3), (6.9, 0.9, 6.4)); r.tilt(h, robe(2), (0, 14.0, -3.1), (0, 0, -7), (-3.4, -0.5, -0.3), (6.8, 1.4, 0.7)); r.c(h, robe(3, torn=0.8), (0, 11.4, 3.3), (6.8, 7.4, 0.7)); [r.c(h, robe(4 + q, torn=0.8), (q * 3.3, 11.3, 0.7), (0.7, 7.4, 5.4)) for q in (1, -1)]
    r.tilt(h, red(1), (0, 14.7, 0.2), (0, 0, -5), (-3.65, -0.3, -3.6), (7.3, 0.6, 7.2)); r.tilt(h, red(2, torn=0.7), (2.0, 14.3, 3.85), (8, 0, 10), (-0.4, -3.4, 0), (0.8, 3.4, 0)); r.tilt(h, red(3, torn=0.7), (2.7, 14.3, 3.85), (10, 0, -8), (-0.35, -2.6, 0), (0.7, 2.6, 0))
    r.c('body', sk, (0, 6.6, 0), (3.6, 5.0, 1.9)); r.c('body', robe(8), (0, 8.7, -0.1), (4.4, 1.2, 3.0)); [r.c('body', robe(9 + q, torn=0.8), (q * 1.6, 5.9, 0), (1.4, 5.6, 2.5)) for q in (1, -1)]; r.c('body', robe(12, torn=0.9), (0, 5.4, 1.2), (4.3, 6.4, 0.5)); r.c('body', red(4), (0, 5.2, 0), (4.5, 0.9, 2.7)); r.tilt('body', red(5, torn=0.7), (-1.0, 5.0, -1.45), (4, 0, -5), (-0.45, -2.6, 0), (0.9, 2.6, 0)); r.c('body', cloth(UMBER, 455), (0, 4.3, 0), (3.8, 0.9, 2.0))
    limbs(r, sk, robe(13, torn=0.7), cloth(UMBER, 456, torn=0.5), None, long=(3.6, 5.2), bare=(1, 1)); return r


def drowned_baby():
    sk = skin(SEA, 463, base=0.62, stains=SEA2, much=0.24); shirt = lambda s, **k: cloth(SAIL, 470 + s, stripes=(NAVY, 0.6, 0.8), **k); lit = [big_eye('d8fff6', '1fb4c0', '083c4c', side=q, glow=170) for q in (1, -1)]; orange = skin(ramp('6a2408 b04a14 ec8030 ffc070'), 292, base=0.6)
    r = child('drowned_baby', sk, skin(SEA, 464, base=0.34), lit, brows=(-9, -9), ears=False, lit=True); h = 'head'
    for q in (1, -1):
        for i, (a, L) in enumerate(((30, 1.9), (2, 2.2), (-26, 1.6))): r.tilt(h, skin(SEA, 206, base=0.72), (q * 2.8, 11.6 - i * 0.35, 0.3), (0, q * -30, q * -a), (0 if q > 0 else -L, -0.28, -0.15), (L, 0.56, 0.3))
        r.tilt(h, cloth(SEA2, 207, base=0.7), (q * 2.8, 11.3, 0.45), (0, q * -30, 0), (0 if q > 0 else -1.8, -1.1, 0), (1.8, 2.3, 0))
    # half a shell for a cap, ribbed, and kelp for hair below it
    pink = skin(ramp('6a3448 b06a7a e8a4a4 fcd4c8 fff2ea'), 475, base=0.62)
    r.c(h, pink, (0, 15.0, 0.2), (6.6, 0.8, 6.4)); r.c(h, pink, (0, 15.7, 0.5), (5.4, 0.8, 5.2)); r.c(h, pink, (0, 16.3, 1.0), (3.4, 0.6, 3.6))
    for i in range(5): r.tilt(h, skin(SHELL, 476, base=0.75), ((i - 2) * 1.35, 15.35, -3.0), (0, (2 - i) * 11, 0), (-0.3, -0.45, 0), (0.6, 0.85, 5.6))
    for i, (x, z, L, ry) in enumerate(((-2.3, 3.0, 4.2, 0), (0.2, 3.05, 5.2, 0), (2.2, 3.0, 3.6, 0), (-3.05, 1.6, 3.4, 90), (3.05, 1.2, 4.0, 90))): r.tilt(h, cloth(KELP, 480 + i, torn=1.0), (x, 14.8, z), (0, ry, 0), (-0.75, -L, 0), (1.5, L, 0), name=f'kelp{i}')
    r.c('body', sk, (0, 6.4, 0), (3.7, 5.0, 2.0)); r.c('body', shirt(1, torn=0.8), (0, 6.6, 0), (4.4, 4.9, 2.5)); r.c('body', orange, (0.8, 6.5, -1.4), (0.6, 0.6, 0.3)); [r.tilt('body', orange, (0.8, 6.5, -1.4), (0, 0, 72 * i), (-0.22, 0.1, -0.12), (0.44, 0.95, 0.26)) for i in range(5)]; r.c('body', cloth(NAVY, 485), (0, 4.4, 0), (3.9, 1.1, 2.1))
    limbs(r, sk, shirt(3, torn=0.6), cloth(NAVY, 486, torn=0.4), None, long=(3.0, 3.0), bare=(1, 1)); return r


def frostbite_baby():
    sk = skin(COLD, 493, base=0.66); coat = lambda s, **k: cloth(COAT, 500 + s, base=0.56, dirt=ramp('6a8698 9ab4c4 cadbe6 eef5fa'), **{'rise': 0, **k}); hair = lambda s, **k: fur(FUR, 510 + s, **{'torn': 0.35, 'base': 0.68, **k}); red = lambda s: cloth(MADDER, 520 + s, base=0.6); snow = skin(ramp('8aa4b8 b6ccda dbe8f0 f6fbfd ffffff'), 360, base=0.7); I = ice(365); lit = [big_eye('eefaff', '4aa4e8', '0c3a6a', side=q, glow=130) for q in (1, -1)]
    r = child('frostbite_baby', sk, skin(COLD, 494, base=0.36), lit, brows=(13, 13), ears=False, lit=True); h = 'head'
    # a hood with a bobble, a frozen nose, a scarf, and mittens on a string so that they are not lost
    r.c(h, coat(1), (0, 15.1, 0.7), (6.7, 0.8, 5.7)); r.c(h, coat(2), (0, 12.0, 3.3), (6.7, 6.2, 0.7)); r.c(h, hair(1), (0, 14.9, -2.9), (7.2, 1.3, 1.2)); r.c(h, hair(9, torn=0), (0, 16.0, 1.6), (1.9, 1.7, 1.9)); r.c(h, snow, (0.5, 15.65, -0.3), (4.0, 0.5, 3.0))
    for q in (1, -1): r.c(h, coat(3 + q), (q * 3.3, 12.0, 0.9), (0.7, 6.0, 5.0)); r.c(h, hair(3 + q), (q * 3.3, 12.0, -2.6), (1.1, 6.0, 1.3))
    r.box(h, I, (-0.22, 9.95, -3.35), (0.45, 1.0, 0.4)); r.c(h, red(1), (0, 9.1, 0), (5.2, 1.2, 4.8)); r.tilt('body', red(2), (1.0, 8.9, -1.8), (6, 0, -6), (-0.6, -3.0, -0.2), (1.2, 3.0, 0.4)); r.tilt('body', hair(8), (1.0, 8.9, -1.8), (6, 0, -6), (-0.6, -3.6, -0.15), (1.2, 0.7, 0.3))
    r.c('body', coat(8, rise=1.6), (0, 6.3, 0), (4.5, 5.2, 2.7)); r.c('body', hair(6), (0, 4.1, 0), (4.7, 0.9, 2.9)); r.c('body', leather(seed=522), (0, 5.4, 0), (4.6, 0.6, 2.8)); r.c('body', metal(IRON, 3), (0, 5.4, -1.45), (0.9, 0.8, 0.3)); limbs(r, sk, coat(9), cloth(PELT, 523), leather(seed=524), long=(3.7, 3.7))
    for s, side in ((-1, 'right'), (1, 'left')): A = f'{side}_arm'; r.c(A, hair(12), (s * 3, 5.4, 0), (2.5, 0.8, 2.5)); r.c(A, red(4), (s * 3, 4.15, 0), (2.2, 2.4, 2.3)); r.c(A, red(5), (s * 1.9, 4.8, -0.2), (0.6, 0.9, 0.9)); r.c(f'{side}_leg', hair(14), (s, 2.0, -0.1), (2.3, 0.7, 2.5))
    return r


REACH = {'right_arm': {'r': (-80, -6, 0)}, 'left_arm': {'r': (-80, 6, 0)}}
ALL = dict(zombie=(zombie, 'zombie#main', 'zombie/zombie'), husk=(husk, 'husk#main', 'zombie/husk'), drowned=(drowned, 'drowned#main', 'zombie/drowned'), frostbite=(frostbite, 'frostbite#main', 'zombie/frostbite'),
           zombie_baby=(zombie_baby, 'zombie_baby#main', 'zombie/zombie_baby'), husk_baby=(husk_baby, 'husk_baby#main', 'zombie/husk_baby'), drowned_baby=(drowned_baby, 'drowned_baby#main', 'zombie/drowned_baby'), frostbite_baby=(frostbite_baby, 'frostbite_baby#main', 'zombie/frostbite_baby'))


if __name__ == '__main__':
    names = [a for a in sys.argv[2:]] or list(ALL); rigs = []
    if len(sys.argv) > 1 and sys.argv[1] != '-':
        for n in [n for n in names if n.endswith('_baby')]: names.remove(n); rigs.append((ALL[n][0](), dict(pose=REACH, center=(0, 8, 0), zoom=20, face=(38, (0, 11.5, -2)))))
        for n in names: rigs.append((ALL[n][0](), dict(pose=REACH, center=(0, 16, -2), zoom=11))); rigs.append((ALL[n][0](), dict(center=(0, 16, 0), zoom=11, yaw=-30, back=90, fyaw=-32)))
        contact(rigs, sys.argv[1])
    else: [store(ALL[n][0]()) for n in ALL]
