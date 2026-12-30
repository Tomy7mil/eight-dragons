"""The witch: an old woman of the swamp, with a hat that has seen more storms than she admits, a nose for potions, and all of her shop on her belt."""
from night import *

SALLOW = ramp('2c2420 56463a 84705a ab9678 cdbb98 e8dcc0'); ROBE = ramp('100818 231036 3c1c58 5b3080 8450a8 b084cc'); INK = ramp('07060c 121019 211d2e 342e46 504866'); GREENS = ramp('0c1a10 1b3820 2f5c34 4a864c 7cb474'); GREY = ramp('3a383c 66646a 94929a c0bec4 e8e6ea'); GEM = ramp('0a4a18 18a034 4ce860 c0ffc0 f4fff0'); PINK = ramp('5a0a4a b01c90 f050c8 ffa8ec fff0ff'); AMBER = ramp('5a3204 b87010 f8b830 ffe48c fffbe0'); GLASS = ramp('6a7c88 a0b4c0 d0e0e8 f0f8fc')


def bottle(r, parent, at, liquid, seed, turn=(0, 0, 0), k=1.0, name=None):
    """a flask on a cord: glass, what is in it and shines, a neck and a cork"""
    x, y, z = at; q = r.tilt(parent, ember(liquid, scale=0.9, base=0.5, much=0.5), at, turn, (-0.85 * k, -2.6 * k, -0.85 * k), (1.7 * k, 1.6 * k, 1.7 * k), tag='heart', name=name); r.c(q, skin(GLASS, seed, base=0.6), (x, y - 0.75 * k, z), (0.9 * k, 0.7 * k, 0.9 * k)); r.c(q, skin(GLASS, seed, base=0.7), (x, y - 2.75 * k, z), (1.4 * k, 0.3, 1.4 * k)); r.c(q, leather(ramp('4a2e18 7c5430 ac8050 d4ac78'), seed), (x, y - 0.2 * k, z), (0.6 * k, 0.6 * k, 0.6 * k)); return q


def witch():
    r = Fine('witch', 4); sk = skin(SALLOW, 3, base=0.55, stains=ramp('2a2820 505040 7c7c5c a4a47c c8c8a0'), much=0.2); dim = skin(SALLOW, 5, base=0.3); robe = lambda s, **k: cloth(ROBE, 10 + s, **k); ink = lambda s, **k: cloth(INK, 40 + s, **k); hair = lambda s, **k: cloth(GREY, 60 + s, torn=2.2, fold=0.8, **k); eye = lambda s: eyeball('e8e4a8', '6cb414', '0c1404', at=(0.5 - 0.06 * s, 0.56), size=0.42, small=0.2, glow=90); green = lambda s, **k: cloth(GREENS, 80 + s, **k); h = 'head'
    # ---- a face with a chin that wants to meet the nose
    r.bone(h, None, (0, 24, 0)); r.c(h, sk, (0, 30.6, 0.4), (7.4, 6.4, 7.0)); r.c(h, sk, (0, 26.6, 0.2), (6.0, 3.0, 5.8)); r.c(h, sk, (0, 24.9, -1.6), (3.8, 1.5, 3.6)); r.tilt(h, sk, (0, 24.7, -3.4), (-24, 0, 0), (-1.2, -0.9, -1.0), (2.4, 1.6, 1.6)); r.c(h, void, (0, 29.2, -3.0), (6.4, 1.9, 0.6))
    for s in (1, -1):
        r.c(h, sk, (s * 2.35, 27.55, -2.9), (2.0, 1.3, 1.5)); r.c(h, sk, (s * 3.3, 28.8, -1.8), (0.9, 2.6, 3.0)); r.c(h, dim, (s * 1.8, 28.35, -3.25), (1.9, 0.45, 0.5)); r.c(h, eye(s), (s * 1.75, 29.1, -3.3), (1.55, 1.15, 0.5), tag='eyes'); r.c(h, dim, (s * 1.75, 29.85 - 0.15 * (s < 0), -3.4), (1.9, 0.55 + 0.3 * (s < 0), 0.6))
        r.tilt(h, sk, (s * 0.4, 30.6, -3.3), (8, 0, s * -10), (0 if s > 0 else -3.5, -0.4, -0.6), (3.5, 1.1, 1.3)); r.tilt(h, cloth(GREY, 70 + s, base=0.6), (s * 0.6, 30.6, -3.9), (0, s * -4, s * -12), (0 if s > 0 else -3.4, -0.3, -0.2), (3.4, 0.65, 0.5))
        r.tilt(h, sk, (s * 3.6, 28.6, 0.2), (0, s * -26, s * -10), (0 if s > 0 else -1.5, -1.0, -0.25), (1.5, 2.2, 0.6)); r.c(h, metal(BRASS, 5), (s * 4.3, 27.0, 0.5), (0.45, 0.9, 0.45))
    r.c(h, sk, (0, 26.85, -3.0), (4.4, 0.7, 1.0)); r.tilt(h, void, (0.1, 26.0, -2.75), (0, 0, -7), (-1.7, -0.3, -0.3), (3.4, 0.55, 0.5)); r.box(h, tooth(3), (0.7, 25.75, -3.25), (0.5, 0.75, 0.35)); r.tilt(h, dim, (0, 25.5, -2.9), (0, 0, -7), (-1.5, -0.35, -0.3), (3.0, 0.4, 0.6))
    r.c(h, sk, (0, 29.1, -3.35), (1.1, 2.4, 0.9))
    # ---- the nose, that smells and moves by itself
    n = r.bone('nose', h, (0, 26, 0)); q = r.tilt(n, sk, (0, 29.6, -3.3), (-36, 0, 0), (-0.75, -3.4, -0.8), (1.5, 3.6, 1.7)); r.c(n, sk, (0, 26.9, -5.4), (1.9, 1.5, 1.9)); r.tilt(n, sk, (0, 26.7, -6.0), (16, 0, 0), (-0.7, -1.9, -0.6), (1.4, 2.0, 1.3)); [r.c(n, sk, (s * 0.95, 26.6, -4.7), (0.6, 1.0, 1.3)) for s in (1, -1)]; r.c(n, skin(ramp('3a1c18 6e3a30 a05c48 c88870'), 7), (0.95, 27.5, -5.8), (0.75, 0.75, 0.75)); r.tilt(n, ink(1), (1.1, 27.8, -5.9), (20, 0, -30), (-0.1, 0, -0.1), (0.2, 1.0, 0.2))
    # ---- grey hair that does not obey
    for i, (x, z, L, ry) in enumerate(((-2.6, 3.95, 9.5, 0), (0.2, 4.0, 11, 0), (2.7, 3.9, 8.5, 0), (-3.85, 2.2, 9, 90), (3.85, 2.4, 8, 90), (-3.8, -0.9, 6.4, 90), (3.8, -1.1, 7.6, 90))): r.tilt(h, hair(i, base=0.5 + 0.06 * (i % 3)), (x, 32.8, z), (5 if ry == 0 else 0, ry, 0), (-1.5, -L, 0), (3.0, L, 0), name=f'hair{i}')
    [r.tilt(h, hair(9 + s, base=0.62), (s * 3.45, 32.6, -3.5), (0, 0, s * -3), (-0.5, -6.6, 0), (1.0, 6.6, 0)) for s in (1, -1)]
    # ---- the hat: a brim like a broken plate, and a crown that leans back and falls over
    H = r.bone('hat', h, (0, 33.2, 0), (-5, 0, 3)); r.c(H, ink(2, base=0.6), (0, 33.2, 0), (15.6, 0.8, 10.6)); r.c(H, ink(3, base=0.6), (0, 33.25, 0), (10.8, 0.8, 15.6)); r.c(H, ink(4, base=0.6), (0, 33.2, 0), (13.6, 0.75, 13.6)); r.tilt(H, ink(5, base=0.7), (5.6, 33.3, -4.4), (0, 45, -16), (-1.8, -0.3, -1.8), (3.8, 0.6, 3.6)); r.tilt(H, ink(6, base=0.55), (-6.6, 33.2, 3.0), (0, 0, 22), (-2.6, -0.3, -2.4), (2.8, 0.6, 5.0))
    r.c(H, ink(7), (0, 34.8, 0), (9.0, 2.6, 9.0)); r.c(H, green(1, base=0.6), (0, 34.6, 0), (9.3, 1.5, 9.3)); r.c(H, metal(BRASS, 9), (0.4, 34.6, -4.75), (2.6, 2.2, 0.5)); r.c(H, ember(GEM, scale=0.8, base=0.55, much=0.5), (0.4, 34.6, -5.0), (1.4, 1.1, 0.4), tag='heart')
    a = r.tilt(H, ink(8), (0, 36.0, 0), (-7, 0, 5), (-3.6, -0.3, -3.6), (7.2, 3.8, 7.2), name='hat2'); b = r.tilt(a, ink(9), (0, 39.4, 0), (-10, 0, 7), (-2.6, -0.4, -2.6), (5.2, 3.8, 5.2), name='hat3'); c = r.tilt(b, ink(10), (0, 42.6, 0), (-26, 0, 10), (-1.8, -0.5, -1.8), (3.6, 3.6, 3.6), name='hat4'); d = r.tilt(c, ink(11), (0, 45.4, 0), (-52, 0, 12), (-1.1, -0.5, -1.1), (2.2, 3.6, 2.2), name='hat5'); e = r.tilt(d, ink(12), (0, 48.2, 0), (-40, 0, 0), (-0.6, -0.4, -0.6), (1.2, 2.6, 1.2), name='hat6')
    r.tilt(a, green(2, base=0.55), (-1.2, 37.8, -3.7), (0, 0, 12), (-1.2, -1.2, -0.1), (2.3, 2.3, 0.3)); [r.tilt(a, plain('d8d0b8'), (-1.2 + x, 37.8 + y, -3.95), (0, 0, 12 + t), (-0.35, -0.08, -0.05), (0.7, 0.16, 0.12)) for x, y, t in ((0, 1.2, 90), (1.15, 0.2, 0), (-0.2, -1.15, 90), (-1.2, -0.1, 0))]
    # toadstools and the feather of a crow
    RED = skin(ramp('4a0c0c 8a1a16 c83226 ee6248'), 91, base=0.6); STEM = skin(ramp('6a5c44 a4946e d6c8a0 f0e8cc'), 92, base=0.6)
    for x, z, k, t in ((4.6, 2.4, 1.0, 14), (5.7, 0.8, 0.7, -10)): q = r.tilt(H, STEM, (x, 33.5, z), (0, 0, -t), (-0.35, 0, -0.35), (0.7, 1.4 * k, 0.7)); r.c(q, RED, (x, 33.5 + 1.6 * k, z), (2.0 * k, 0.8, 2.0 * k)); r.c(q, RED, (x, 33.5 + 1.6 * k + 0.5, z), (1.2 * k, 0.5, 1.2 * k))
    r.tilt(H, feather(INK), (-4.5, 34.6, -1.0), (-34, 24, 26), (-0.9, 0, 0), (1.8, 6.5, 0), name='feather')
    # ---- robe, shawl with ragged ends, a dress of moss green under it
    B = 'body'; r.bone(B, None, (0, 24, 0)); r.c(B, sk, (0, 23.8, -0.6), (3.2, 1.4, 3.0)); r.c(B, robe(1), (0, 20.0, 0.1), (7.6, 7.6, 5.6)); r.c(B, robe(2), (0, 14.9, 0.1), (7.4, 3.2, 5.6)); r.c(B, green(3), (0, 11.4, -0.1), (6.0, 9.6, 5.4)); r.c(B, green(4, torn=1.6, dirt=EARTH), (0, 6.2, -0.1), (6.4, 6.0, 5.8))
    for s in (1, -1): r.c(B, robe(4 + s), (s * 2.9, 11.0, 0.2), (3.0, 6.0, 6.8)); r.c(B, robe(6 + s, torn=2.4, dirt=EARTH, rise=2.0), (s * 3.2, 5.8, 0.3), (3.6, 7.0, 7.6)); r.tilt(B, robe(8 + s, base=0.62), (s * 1.0, 13.6, -3.0), (0, 0, s * 9), (-0.6, -8.4, -0.35), (1.2, 8.4, 0.6))
    r.c(B, robe(9), (0, 11.0, 2.2), (6.4, 6.2, 2.8)); r.c(B, robe(12, torn=2.6, dirt=EARTH, rise=2.0), (0, 5.4, 2.5), (6.4, 7.0, 3.2)); r.c(B, robe(13, base=0.4), (0, 23.0, 1.0), (7.6, 1.8, 6.0)); [r.tilt(B, robe(14 + s, torn=1.8, base=0.4), (s * 2.6, 23.6, 0.2), (0, 0, s * 20), (-2.4, -4.6, -3.3), (4.8, 4.8, 6.8)) for s in (1, -1)]; r.c(B, metal(BRASS, 11), (0, 21.6, -3.3), (1.9, 1.9, 0.5)); r.c(B, ember(GEM, scale=0.8, base=0.5, much=0.5), (0, 21.6, -3.5), (1.0, 1.0, 0.4), tag='heart')
    # ---- her belt: flasks, a purse, herbs that dry
    r.c(B, leather(seed=21), (0, 14.0, 0.1), (7.9, 1.2, 6.1)); r.c(B, metal(BRASS, 13), (-0.2, 14.0, -3.1), (1.7, 1.7, 0.4)); bottle(r, B, (2.6, 13.6, -3.3), PINK, 23, (0, 0, -5), 1.1, 'flask0'); bottle(r, B, (-2.7, 13.7, -3.4), AMBER, 25, (0, 0, 6), 0.85, 'flask1'); bottle(r, B, (-4.3, 13.6, -0.8), ramp('0a3a5a 1478b4 48c4f8 b8f0ff f8ffff'), 27, (0, 0, 8), 1.0, 'flask2')
    r.c(B, leather(ramp('24140c 4a2c18 744a2a 9c6c42 c09468'), 31), (4.5, 12.4, 0.8), (1.8, 2.4, 2.8)); r.c(B, leather(seed=33, base=0.36), (4.6, 13.5, 0.8), (2.1, 0.7, 3.1)); [r.tilt(B, green(20 + i, torn=0.9, base=0.7), (0.4 + i * 0.9 - 1.0, 13.8, 3.4), (8, 0, (i - 1) * 9), (-0.7, -3.6, 0), (1.4, 3.6, 0), name=f'herb{i}') for i in range(3)]
    # ---- arms folded into wide sleeves, and the fingers that look out
    A = 'arms'; r.bone(A, None, (0, 21, -1), (-42.97, 0, 0))
    for s in (1, -1): r.c(A, robe(30 + s), (s * 5.4, 19.6, -1.0), (3.2, 7.0, 4.2)); r.c(A, robe(32 + s), (s * 4.0, 16.8, -1.0), (4.6, 4.2, 4.6)); r.c(A, robe(34 + s, base=0.3), (s * 1.75, 16.8, -1.0), (0.9, 4.8, 5.1)); r.tilt(A, robe(36 + s, torn=1.8), (s * 3.0, 15.0, 0.9), (43, 0, 0), (-1.9, -3.4, 0), (3.8, 3.4, 0), name=f'cuff{s}'); r.c(A, robe(38, base=0.44), (s * 5.4, 23.0, -1.0), (3.4, 0.8, 4.4))
    r.c(A, sk, (0, 16.9, -1.0), (2.9, 2.5, 2.6)); [r.box(A, sk, (-1.35 + i * 0.1, 16.0 + i * 0.62, -2.9), (2.5, 0.5, 0.8)) for i in range(4)]; [r.box(A, plain('3a2c34'), (-1.75 + i * 0.1, 16.05 + i * 0.62, -2.85), (0.5, 0.4, 0.6)) for i in range(4)]; r.box(A, metal(BRASS, 15), (0.3, 17.15, -3.05), (0.5, 0.7, 1.0))
    # ---- striped stockings, boots with a point
    for s, side in ((-1, 'right'), (1, 'left')): L, x = f'{side}_leg', s * 2.0; r.bone(L, None, (x, 12, 0)); r.c(L, cloth(INK, 50 + s, stripes=(ROBE[2:], 1.0, 1.0)), (x, 6.6, 0.2), (2.5, 8.4, 2.6)); r.c(L, leather(seed=51), (x, 2.4, 0.2), (3.1, 2.6, 3.3)); r.c(L, leather(seed=52, base=0.68), (x, 3.7, 0.2), (3.5, 0.6, 3.7)); r.c(L, leather(seed=53), (x, 0.9, -0.7), (3.0, 1.7, 5.0)); r.tilt(L, leather(seed=54), (x, 0.8, -3.0), (-26, 0, 0), (-0.95, -0.7, -1.9), (1.9, 1.3, 2.2)); r.c(L, metal(BRASS, 17), (x, 1.9, -1.9), (1.3, 0.5, 1.1))
    return r


def feather(colours):
    def m(f):
        x = np.abs(2 * f.u - 1); w = np.sin(np.clip((1 - f.v) * 1.05, 0, 1) ** 0.7 * math.pi) * 0.95 + 0.08; t = 0.55 + 0.2 * (x < 1.2 / f.w) + 0.12 * ((f.v * 9 + x * 1.4) % 1 < 0.3) - 0.1 * (f.u > 0.5); return tone(f, t, colours, ao=0)[0], np.where((x < w) & ~(((f.v * 7 + x) % 1 < 0.12) & (x > 0.55)) | (x < 1.2 / f.w), 255.0, 0), None
    return m


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': contact([(witch(), dict(center=(0, 23, 0), zoom=9.4, face=(27, (0, 29, -3)))), (witch(), dict(center=(0, 23, 0), zoom=9.4, yaw=-35, back=90, face=(22, (0, 15, -3)), fyaw=-30))], sys.argv[1], size=(340, 480))
    else: store(witch())
