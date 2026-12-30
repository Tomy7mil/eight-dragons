"""The creeper: dry leaves that have grown around a sack of gunpowder. It has the face that everybody knows, only now it is hollow, and what lights up in there is the fuse."""
from night import *

LEAF = ramp('0b1a0a 1a3a15 2f6424 4f9838 82c75a c6eda2'); DRYLEAF = ramp('1c2414 3a4a28 62794a 8fa676 bccba4 e4ecd4'); BARK = ramp('0a1208 16240f 263c1a 3b5828 587a3e 7f9f60'); CLAW = ramp('040504 0c0f0b 191e17 2c3428 48533f'); FIRE = ramp('5a1404 c23c08 ff8a1e ffd566 fffbe0')


def leaf(colours, seed, base=0.55, point=0.45):
    """a leaf that hangs from its upper edge and ends in a point; a rib in the middle and veins that leave it"""
    def m(f):
        x = np.abs(2 * f.u - 1); n = noise(np.stack([f.v * 0 + f.v * f.size[1], np.sign(f.u - 0.5), 0 * f.u], -1), 0.9, seed); w = np.where(f.v < 1 - point, 0.9 + 0.1 * np.sin(f.v * 4), np.sqrt(np.clip((1 - f.v) / point, 0, 1))) - 0.16 * n
        vein = (f.v * f.size[1] * 0.8 - x * 0.7) % 1 < 0.2; t = base + 0.18 * (0.5 - f.v) + 0.08 * (f.u < 0.5) - 0.07 * vein; t = np.where(x > w - 0.26, t - 0.2, t); t = np.where(x < 1.1 / f.w, base + 0.22, t); rgb, a, _ = tone(f, t, colours, ao=0)
        return rgb, np.where(x < w, 255.0, 0), None
    return m


def core(colours=FIRE, dark='0c0605', seed=5, scale=1.2):
    """gunpowder: black until it burns. Its light is a picture of its own, as strong as the creeper is swollen"""
    def m(f):
        n = noise(f.p, scale, seed); k = noise(f.p, 0.8, seed + 1); rgb = np.zeros(f.u.shape + (3,)) + hexc(dark); rgb = rgb * (0.7 + 1.0 * k + 2.2 * (n > 0.74))[..., None]; g = tone(f, np.clip(0.36 + 0.75 * n, 0, 0.99), colours, ao=0)[0]; return rgb, np.full(f.u.shape, 255.0), (g, np.full(f.u.shape, 255.0))
    return m


def creeper():
    r = Fine('creeper', 4); bark = skin(BARK, 3, base=0.5, stains=LEAF, much=0.36); mask = skin(LEAF, 5, base=0.56, stains=DRYLEAF, much=0.3, soft=0.16); deep = skin(BARK, 7, base=0.24); claw = skin(CLAW, 8, base=0.5); fire = core(); h = 'head'
    r.bone(h, None, (0, 18, 0)); r.bone('body', None, (0, 18, 0))
    # ---- the head is a shell: a hollow box with the face cut out of its front
    r.c(h, mask, (0, 22.4, 0.65), (7.8, 6.8, 6.7)); r.c(h, mask, (0, 25.7, 0.4), (7.0, 0.8, 6.6)); r.c(h, void, (0, 21.2, -2.6), (6.8, 5.6, 0.9)); r.c(h, fire, (0, 20.2, -2.9), (3.4, 2.6, 0.5), tag='heart')
    Z = -3.35; D = 1.5
    r.c(h, mask, (0, 24.9, Z), (7.9, 1.8, D)); [r.tilt(h, mask, (q * 0.5, 24.2, Z - 0.35), (10, 0, q * 9), (0 if q > 0 else -3.7, -0.35, -0.75), (3.7, 1.0, 1.5)) for q in (1, -1)]
    for q in (1, -1):
        r.c(h, mask, (q * 3.45, 21.0, Z), (1.0, 6.0, D)); r.c(h, mask, (q * 2.1, 21.45, Z - 0.05), (2.0, 1.0, D)); r.c(h, mask, (q * 2.55, 19.5, Z), (1.2, 3.0, D)); r.tilt(h, mask, (q * 2.6, 21.0, Z - 0.6), (0, 0, q * -14), (-1.1, -0.4, -0.4), (2.2, 0.8, 0.8))
        r.c(h, mask, (q * 3.9, 20.0, 0.2), (0.7, 3.4, 4.6))
    r.c(h, mask, (0, 22.95, Z - 0.1), (1.9, 2.1, D)); r.c(h, mask, (0, 18.5, Z), (1.9, 1.1, D)); r.c(h, mask, (0, 18.0, -1.2), (6.6, 0.9, 4.4)); [r.c(h, mask, (q * 2.6, 18.0, Z), (1.8, 0.8, D)) for q in (1, -1)]
    # splinters where the mouth was torn open
    for x, y, L, a in ((-0.75, 21.75, 0.8, 6), (0.55, 21.75, 1.0, -8), (-1.75, 20.7, 0.7, 30), (1.8, 20.75, 0.8, -26)): r.tilt(h, deep, (x, y, Z - 0.35), (0, 0, a), (-0.22, -L, -0.3), (0.44, L, 0.6))
    # the stalk on its head is the fuse
    q = r.tilt(h, bark, (0.4, 25.9, 0.6), (-16, 0, -10), (-0.75, 0, -0.75), (1.5, 1.4, 1.5)); q = r.tilt(q, bark, (0.4, 27.2, 0.6), (34, 0, -24), (-0.5, -0.1, -0.5), (1.0, 1.9, 1.0)); q = r.tilt(q, bark, (0.4, 28.9, 0.6), (30, 0, 26), (-0.4, -0.1, -0.4), (0.8, 1.4, 0.8)); r.tilt(q, core(dark='1a120c'), (0.4, 30.2, 0.6), (12, 0, 16), (-0.42, 0, -0.42), (0.84, 0.9, 0.84), tag='heart')
    L = lambda s, b=0.55, dry=False: leaf(DRYLEAF if dry else LEAF, s, b)
    k = 20
    for x, z, ax, az, ln, w in ((-2.2, 1.6, -28, 24, 3.6, 2.2), (0.6, 2.9, -46, -4, 4.2, 2.4), (2.6, 1.4, -26, -34, 3.4, 2.2), (-0.8, 0.2, 20, 26, 2.8, 1.8)): k += 1; r.tilt(h, up(leaf(DRYLEAF if k % 3 == 0 else LEAF, k, 0.62)), (x, 26.0, z), (ax, 0, az), (-w / 2, 0, 0), (w, ln, 0))
    for i, x in enumerate((-2.7, 0.0, 2.7)): r.tilt(h, L(30 + i, 0.5, i == 1), (x, 25.8, 4.15), (14 - 4 * (i == 1), 0, -x * 2), (-1.7, -5.4 - (i == 1), 0), (3.4, 5.4 + (i == 1), 0)); r.tilt(h, L(34 + i, 0.4), (x * 0.9, 21.8, 4.1), (10, 0, -x), (-1.6, -4.4, 0), (3.2, 4.4, 0))
    for q in (1, -1):
        for i, z in enumerate((-0.8, 2.0)): r.tilt(h, L(40 + i + q, 0.52, i == 1), (q * 4.0, 25.4, z), (0, 90, 0), (-1.6, -4.6, 0), (3.2, 4.6, 0)); r.bones[list(r.bones)[-1]]['r'] = (0, q * -90, 0)
    # ---- a sack of powder, and leaves in rows around it, open down the front
    r.c('body', bark, (0, 12.0, 0.2), (6.4, 12.0, 3.4)); r.c('body', deep, (0, 11.6, -1.2), (4.6, 9.8, 1.0)); r.c('body', fire, (0, 12.4, -1.62), (2.2, 7.0, 0.5), tag='heart')
    for i, (y, a, w) in enumerate(((15.9, 10, 4.6), (13.8, -7, 4.8), (11.6, 9, 4.6), (9.6, -8, 4.2))): r.tilt('body', skin(BARK, 50 + i, base=0.66), (0, y, -1.95), (0, 0, a), (-w / 2, -0.3, -0.3), (w, 0.6, 0.6))
    for row, (y, out, ln) in enumerate(((17.8, 26, 4.6), (14.9, 22, 4.4), (12.0, 20, 4.4), (9.1, 18, 4.0))):
        for q in (1, -1):
            j = row % 2; r.tilt('body', L(60 + row * 7 + q, 0.62 - 0.05 * row, (row + (q > 0)) % 3 == 0), (q * 3.0, y, -1.75), (-out, q * 14, q * 7), (-1.6, -ln, 0), (3.2, ln, 0), name=f'leaf{row * 6 + 2 + (q > 0)}')
            n = r.bone(f'leaf{row * 6 + (q > 0)}', 'body', (q * 3.3, y + 0.3, 0.2 + 0.5 * j), (0, 0, q * -out)); r.tilt(n, L(90 + row * 7 + q, 0.56 - 0.05 * row, (row + (q < 0)) % 3 == 1), (q * 3.3, y + 0.3, 0.2 + 0.5 * j), (0, q * -90, 0), (-1.8, -ln, 0), (3.6, ln, 0))
        for i in range(2 + row % 2): x = (i - (1 + row % 2) / 2) * 3.0; r.tilt('body', L(120 + row * 7 + i, 0.55 - 0.05 * row, (row + i) % 3 == 0), (x, y + 0.2, 1.9), (out, 0, -x * 2.5), (-1.8, -ln - 0.3, 0), (3.6, ln + 0.3, 0), name=f'leaf{row * 6 + 4 + i}' if i < 2 else f'leaf{24 + row}')
    # ---- four short legs, roots for claws
    for n, sx, sz in (('right_front_leg', -1, -1), ('left_front_leg', 1, -1), ('right_hind_leg', -1, 1), ('left_hind_leg', 1, 1)):
        x, z = sx * 2.0, sz * 4.0; r.bone(n, None, (x, 6, z)); r.c(n, bark, (x, 3.8, z * 0.95), (3.5, 4.2, 3.6)); r.c(n, mask, (x, 1.4, z + sz * 0.1), (3.8, 2.5, 4.0)); r.c(n, bark, (x, 5.6, z * 0.72), (3.3, 1.6, 3.8))
        for i in range(3): r.tilt(n, claw, (x + (i - 1) * 1.2, 0.7, z - 1.9 if sz < 0 else z + 1.9), (0, (1 - i) * 10 * (1 if sz < 0 else -1), 0), (-0.48, -0.7, -1.0 if sz < 0 else 0), (0.96, 1.25, 1.0))
        n2 = r.bone(f'{n}_leaf', n, (x + sx * 1.7, 5.9, z), (0, 0, sx * -16)); r.tilt(n2, L(150 + sx + 3 * sz, 0.5), (x + sx * 1.7, 5.9, z), (0, sx * -90, 0), (-1.8, -4.2, 0), (3.6, 4.2, 0))
        r.tilt(n, L(160 + sx + 3 * sz, 0.6, sx * sz > 0), (x, 6.2, z + sz * 1.85), (sz * 16, 0, 0), (-1.7, -4.2, 0), (3.4, 4.2, 0))
    return r


def up(m):
    """the same leaf, but it stands"""
    def g(f):
        f.v = 1 - f.v; f.j = f.h - 1 - f.j; out = m(f); return out
    return g


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': contact([(creeper(), dict(center=(0, 14, 0), zoom=13, face=(34, (0, 21.5, -2)), lights={'heart': 0.06})), (creeper(), dict(center=(0, 14, 0), zoom=13, yaw=-40, back=90, face=(26, (0, 12, -2)), fyaw=-20))], sys.argv[1])
    else: store(creeper())
