"""Those that wait: the wardens of the sea temples, the shells of the End and the tree that walks when nobody looks."""
from nether_kit import *

PRISM = ramp('08211f 124239 226a59 3f9680 78c4a8 bfe8d2'); CORAL = ramp('3a0f08 7c2410 c44a18 f07f2c ffb866 ffe6b0'); OLD = ramp('2c2820 544d3c 857c62 b3aa8a d8d1b2 f2eeda'); DUSK = ramp('12122c 26285a 474c8c 7a80b8 aeb2dc dfe2f4'); DEEP = ramp('04100f 0a2422 163c38 28584f'); DEEPOLD = ramp('100e0a 26221a 423c2e 645c48')
EYE_R = ramp('5a0a10 b01c1c f0502c ffb070 fff0d0'); EYE_V = ramp('2c2a6a 6a5ad0 b8a4ff f0e8ff ffffff')


def keeper(name, plate, soft, spike_, iris, elder=False):
    """one eye behind the visor of an armour of sea stone, and under it the teeth of a deep fish"""
    r = Fine(name, 4 if not elder else 4); shell = charred(plate, seed=701, base=0.52, rough=0.26, grain=(2, 1.6, 2)); edge = charred(plate, seed=702, base=0.7, rough=0.2, grain=(2, 1.6, 2)); belly = skin(soft, 703, 0.6, rough=0.14); dark = skin(soft, 704, 0.3); void = plain('040a0b'); fang = ivory(705, dark=0.0); h = r.bone('head', None, (0, 24, 0)); y = 8
    r.c(h, dark, (0, y, 0.6), (12.4, 12.4, 13.6)); r.c(h, belly, (0, y - 6.2, 0.6), (9.6, 1.6, 11.6))
    # bands of plates, each one over the next
    for i, (z, w) in enumerate(((5.4, 12.6), (1.6, 13.4), (-2.4, 14.0))):
        r.tilt(h, shell, (0, y + 6.6, z), (-7, 0, 0), (-w * 0.42, -0.8, -2.5), (w * 0.84, 1.7, 5.4)); r.tilt(h, edge, (0, y + 7.2, z + 2.2), (-7, 0, 0), (-w * 0.42, -0.6, -0.2), (w * 0.84, 1.1, 0.9))
        for s in (1, -1): r.tilt(h, shell, (s * w * 0.47, y + 1.4, z), (0, s * -6, s * 3), (-0.9, -4.8, -2.5), (1.8, 9.8, 5.4)); r.tilt(h, shell, (s * w * 0.42, y - 5.0, z), (0, s * -6, s * 30), (-0.8, -2.2, -2.4), (1.7, 4.2, 5.0)); r.tilt(h, shell, (s * w * 0.42, y + 6.0, z), (0, 0, s * 42), (-2.0, -0.7, -2.4), (4.0, 1.5, 5.0))
    r.c(h, shell, (0, y + 0.6, 7.2), (9.4, 9.4, 1.8)); [r.tilt(h, dark, (s * 6.95, y - 2.2 + 0.0, -5.4 + 1.1 * i), (0, 0, s * 8), (-0.25, -1.6, -0.2), (0.6, 3.2, 0.45)) for s in (1, -1) for i in range(3)]
    # the face: a visor, the ball of the eye, and lids of stone
    r.c(h, shell, (0, y + 5.0, -6.6), (11.8, 3.0, 2.6)); [r.c(h, shell, (s * 5.4, y + 0.6, -6.6), (1.8, 7.0, 2.4)) for s in (1, -1)]; r.c(h, void, (0, y + 0.9, -6.4), (10, 6.4, 0.8)); r.c(h, plain('e8e6d2' if not elder else 'd8c8c4'), (0, y + 0.7, -6.9), (7.2, 4.2, 0.8)); r.c(h, plain('b8b49c' if not elder else 'a88a90'), (0, y + 2.5, -7.05), (7.2, 0.8, 0.7))
    e = r.bone('eye', h, (0, 24, -8.25)); r.c(e, ember(iris, base=0.42, much=0.3), (0, y, -7.25), (2.9, 2.9, 0.5), tag='eyes'); r.c(e, void, (0, y, -7.4), (0.9, 2.3, 0.5)); r.c(e, ember(iris[2:], base=0.9, much=0.1), (0.75, y + 0.75, -7.45), (0.7, 0.7, 0.4), tag='eyes')
    for s in (1, -1): r.tilt(h, edge, (0, y + 3.5, -7.6), (12, 0, s * (-7 if not elder else -12)), (0 if s > 0 else -5.6, -0.7, -0.7), (5.6, 1.5, 1.6)); r.tilt(h, shell, (0, y - 1.6, -7.4), (-10, 0, s * 5), (0 if s > 0 else -5.2, -0.9, -0.6), (5.2, 1.5, 1.4))
    r.c(h, void, (0, y - 3.6, -6.6), (9.0, 2.0, 1.2)); teeth(r, h, fang, 0, y - 2.4, -7.6, 7, 0.75, 1.2, 1.5, pick=lambda i: 1.2 if i % 2 else 0.8)
    j = r.bone('jaw', h, (0, y - 3.8, -2)); r.c(j, shell, (0, y - 5.0, -6.0), (10.0, 1.6, 4.4)); r.c(j, edge, (0, y - 4.6, -8.0), (7.8, 1.0, 0.8)); teeth(r, j, fang, 0, y - 4.4, -7.7, 6, 0.8, 1.35, 1.7, down=False, pick=lambda i: 1.3 if i in (0, 5) else 0.8)
    # what grows on stone in the sea
    if not elder: K = ((3.8, 15.4, -3.6, 1.6), (-3.2, 15.6, 3.0, 2.0), (-4.6, 15.2, 1.2, 1.3))
    else: K = ((3.8, 15.4, -3.4, 2.4), (5.0, 15.0, -0.8, 1.7), (-3.2, 15.6, 3.2, 2.6), (-4.8, 15.0, 1.0, 1.8), (2.2, 15.5, 5.0, 2.0), (-1.6, 15.8, -2.6, 1.5))
    for i, (x, yy, z, w) in enumerate(K): r.c(h, charred(OLD, seed=710 + i, base=0.6), (x, yy, z), (w, 1.2, w)); r.c(h, void, (x, yy + 0.6, z), (w * 0.45, 0.3, w * 0.45))
    if elder:
        # beards of weed that it has not shaken off in a thousand years, and a crack over the eye
        for x, z, L in ((-4.4, -7.2, 5.5), (-2.8, -7.7, 3.6), (4.6, -7.1, 4.6), (3.0, -7.6, 6.4), (6.6, -2, 6), (-6.7, 1, 7)): r.tilt(h, cloth(ramp('10200e 24401c 41682c 6c9444'), 720, torn=1.5), (x, y - 5.0, z), (-6, 0, x), (-0.7, -L, -0.2), (1.4, L, 0.5))
        r.tilt(h, void, (2.2, y + 5.2, -7.95), (0, 0, 28), (-0.25, -1.6, -0.1), (0.5, 3.0, 0.3)); r.tilt(h, void, (1.5, y + 3.9, -8.35), (0, 0, -20), (-0.2, -0.9, -0.1), (0.4, 1.6, 0.4))
    P = [(0, 16.08, 8.08), (0, 16.04, -8.04), (7.97, 15.97, 0), (-7.92, 15.92, 0), (-7.95, 8, -7.95), (8.02, 8, -8.02), (8.08, 8, 8.08), (-8.06, 8, 8.06), (0, 0.01, 7.99), (0, 0.07, -7.93), (7.93, 0.07, 0), (-8, 0, 0)]
    R = [(315, 0, 0), (45, 0, 0), (0, 0, 45), (0, 0, 315), (90, 45, 0), (90, 315, 0), (90, 225, 0), (90, 135, 0), (225, 0, 0), (135, 0, 0), (0, 0, 135), (0, 0, 225)]
    def thorn(f): return tone(f, 0.18 + 0.75 * np.clip((f.y - f.box['opt'].get('from_', 0)) / 10, 0, 1) + 0.16 * (noise(f.p, (1, 1.2, 1), 706) - 0.5), spike_, ao=0.05)
    for i, (p, q) in enumerate(zip(P, R)):
        n = r.bone(f'spike{i}', h, p, q); o = dict(from_=p[1] - 4.5); x, yy, z = p; cut = elder and i in (2, 7)
        r.box(n, thorn, (x - 1.25, yy - 4.5, z - 1.25), (2.5, 4.4, 2.5), **o); r.c(n, edge, (x, yy - 0.6, z), (3.2, 1.1, 3.2)); r.box(n, thorn, (x - 0.95, yy - 0.2, z - 0.95), (1.9, 3.2, 1.9), **o)
        if not cut: r.box(n, thorn, (x - 0.62, yy + 2.8, z - 0.62), (1.24, 2.4, 1.24), **o); r.box(n, thorn, (x - 0.34, yy + 5.0, z - 0.34), (0.68, 1.6, 0.68), **o)
    # the tail: three joints with a ridge, and a fan of rays
    t0 = r.bone('tail0', h, (0, 24, 0)); r.c(t0, dark, (0, y, 11), (4.4, 4.4, 8)); [r.tilt(t0, shell, (0, y + 2.2, 9.2 + 3.2 * i), (-10, 0, 0), (-1.9 + 0.2 * i, -0.5, -1.4), (3.8 - 0.4 * i, 1.2, 3.4)) for i in range(2)]; [r.tilt(t0, shell, (s * 2.2, y, 9.2 + 3.2 * i), (0, s * -10, 0), (-0.5, -1.9 + 0.2 * i, -1.4), (1.1, 3.8 - 0.4 * i, 3.4)) for s in (1, -1) for i in range(2)]
    t1 = r.bone('tail1', t0, (-1.5, 23.5, 14)); r.c(t1, dark, (0, y, 17.4), (3.0, 3.0, 7)); [r.tilt(t1, shell, (0, y + 1.5, 15.6 + 3 * i), (-10, 0, 0), (-1.3, -0.4, -1.2), (2.6, 1.0, 3.0)) for i in range(2)]; r.tilt(t1, thorn, (0, y + 1.6, 18), (-50, 0, 0), (-0.4, 0, -0.5), (0.8, 3.0, 1.0), from_=y - 2)
    t2 = r.bone('tail2', t1, (-1, 23, 20)); r.c(t2, dark, (0, y, 23), (2.0, 2.0, 6))
    def web(f): d = np.hypot(f.y - y, f.z - 23); return tone(f, 0.34 + 0.4 * np.clip(d / 10, 0, 1), spike_, ao=0)[0], np.where(d > 8.6 + 1.6 * noise(np.stack([f.y, 0 * f.y, f.z], -1), 1.3, 707), 0.0, 255.0), None
    r.box(t2, web, (-0.1, y - 7, 23.4), (0.3, 14, 9)); [r.tilt(t2, thorn, (0, y, 23.6), (a, 0, 0), (-0.35, -0.45, 0), (0.7, 0.9, L), from_=y - 8) for a, L in ((62, 8.4), (30, 9.6), (0, 8.2), (-30, 9.6), (-62, 8.4))]
    return r


def guardian(): return keeper('guardian', PRISM, DEEP, CORAL, EYE_R)
def elder_guardian(): return keeper('elder_guardian', OLD, DEEPOLD, DUSK, EYE_V, elder=True)


def dyed(h, pale=0.0):
    """five steps of one colour, cooler in the dark and warmer in the light"""
    c = np.array(hexc(h), float); g = c.mean(); out = []
    for k, cool in ((0.22, 14), (0.42, 9), (0.68, 4), (0.95, 0), (1.18, -6), (1.42, -10)): v = c * k + (255 - c * k) * max(0, k - 0.95) * 0.5; out.append(np.clip(v + np.array([-cool, -cool * 0.4, cool]), 0, 255))
    return np.array(out)


SHELLS = dict(shulker='976797', shulker_white='d8dcde', shulker_orange='ea6f13', shulker_magenta='b03aa6', shulker_light_blue='3da6d6', shulker_yellow='f4b81e', shulker_lime='68b41a', shulker_pink='e67f9f', shulker_gray='43474b', shulker_light_gray='8d8d86', shulker_cyan='17818f', shulker_purple='7030a4', shulker_blue='323699', shulker_brown='764a2b', shulker_green='51661c', shulker_red='a62623', shulker_black='26262c')


def shell(name):
    """a chiton as large as a chest: three storeys of polished shell, claws at the corners that close over the lower half, and somebody inside who has never been glad to see you"""
    r = Fine(name, 3); c = dyed(SHELLS[name]); void = plain('0c0612'); body_ = skin(ramp('4a4424 807840 b8ae62 e2da92 f8f4c8'), 734, 0.6, rough=0.12); under = skin(ramp('3a2c3c 64485e 94708a c4a0b4'), 735, 0.5); tooth = ivory(736, dark=0.04); lip = skin(c, 732, 0.84, rough=0.08); dark = skin(c, 733, 0.22, rough=0.06)
    def wall(f):
        # polished: it darkens towards the lip of the storey above it, with fine lines of growth
        g = grown(f) if f.side not in 'ud' else 0.7; t = 0.36 + 0.26 * g + 0.1 * (noise(f.p, 3.4, 731) - 0.5) - 0.07 * ((f.y * 0.9 + 0.25 * noise(f.p, 4, 730)) % 1 < 0.2) * (f.side not in 'ud'); return tone(f, t, c, ao=0.05)
    L = r.bone('lid', None, (0, 0, 0)); B = r.bone('base', None, (0, 0, 0))
    r.c(L, wall, (0, 14.0, 0), (11.2, 3.0, 11.2)); r.c(L, dark, (0, 8.4, 0), (12.0, 7.0, 12.0)); r.c(L, void, (0, 5.0, 0), (13.4, 0.6, 13.4))
    # the storeys: each wall leans over the next one and ends in a bright lip with a wave in it
    for a in range(4):
        q = r.bone(f'lid{a}', L, (0, 0, 0), (0, 90 * a, 0))
        for lo, hi, half, lean in ((4.4, 8.8, 7.6, 4), (8.4, 12.2, 6.9, 6), (11.8, 15.2, 6.1, 9)):
            n = r.tilt(q, wall, (0, hi, -half + 0.7), (lean, 0, 0), (-half + 0.2, lo - hi, -0.8), (half * 2 - 0.4, hi - lo, 1.3)); r.box(n, lip, (-half + 0.1, lo - 0.1, -half - 0.35), (half * 2 - 0.2, 1.0, 1.4)); r.box(n, lip, (-half * 0.36, lo - 0.6, -half - 0.45), (half * 0.72, 1.2, 1.3))
        k = r.bone(f'claw{a}', L, (0, 0, 0), (0, 90 * a + 45, 0))
        for y0, y1, z, w, t in ((11.6, 15.4, -8.3, 2.0, -26), (7.6, 12.4, -9.5, 2.5, -12), (2.6, 8.2, -10.3, 2.9, 0)): r.tilt(k, lip, (0, y1, z), (t, 0, 0), (-w / 2, y0 - y1, -0.7), (w, y1 - y0, 1.5))
        r.tilt(k, tooth, (0, 3.0, -10.2), (16, 0, 0), (-0.9, -1.8, -0.55), (1.8, 2.2, 1.1))
        # the base, a dish with notches for the claws
        q = r.bone(f'base{a}', B, (0, 0, 0), (0, 90 * a, 0)); n = r.tilt(q, wall, (0, 0.6, -7.0), (-3, 0, 0), (-7.2, 0, -0.7), (14.4, 4.6, 1.3)); r.box(n, lip, (-5.2, 4.6, -7.9), (10.4, 0.9, 1.4)); r.box(q, lip, (-7.8, 0, -7.95), (15.6, 1.3, 1.5)); [r.box(q, tooth, (x - 0.5, 5.2, -7.0), (1.0, 1.3, 0.8)) for x in (-3.4, 0, 3.4)]
    # a spiral on the top
    r.tilt(L, lip, (0, 15.2, 0), (0, 0, 0), (-3.0, 0, -3.0), (6.0, 0.8, 6.0)); r.c(L, dark, (0, 15.8, 0), (4.6, 0.6, 4.6)); r.c(L, lip, (0.4, 15.9, 0.4), (2.8, 0.7, 2.8)); r.c(L, dark, (0.7, 16.0, 0.7), (1.4, 0.7, 1.4))
    r.c(B, dark, (0, 2.2, 0), (13.0, 3.0, 13.0)); r.c(B, under, (0, 3.6, 0), (11.6, 1.2, 11.6)); r.c(B, void, (0, 0.4, 0), (14, 0.6, 14))
    # the one inside: soft, the colour of old butter, with angry lids
    h = r.bone('head', None, (0, 12, 0)); r.c(h, body_, (0, 9.2, 0), (5.8, 4.8, 5.6)); r.c(h, body_, (0, 11.8, 0.2), (4.4, 0.8, 4.2)); r.c(h, body_, (0, 6.4, 0.2), (4.6, 1.4, 4.6)); r.c(h, under, (0, 5.2, 0.4), (3.4, 1.6, 3.4)); r.c(h, void, (0, 9.5, -2.7), (5.0, 1.9, 0.5))
    for s in (1, -1): r.c(h, plain('f8f4e0'), (s * 1.35, 9.4, -2.9), (1.7, 1.2, 0.3)); r.c(h, plain('30101c'), (s * 1.0, 9.4, -3.0), (0.7, 1.2, 0.3)); r.tilt(h, body_, (s * 0.1, 10.3, -2.8), (12, 0, s * -15), (0 if s > 0 else -3.0, -0.35, -0.5), (3.0, 0.9, 1.1)); r.tilt(h, body_, (s * 1.5, 8.3, -2.8), (0, 0, s * -6), (-1.3, -0.35, -0.4), (2.6, 0.7, 0.8)); r.tilt(h, under, (s * 2.9, 7.4, -0.6), (0, 0, s * -30), (-0.35, -2.4, -0.4), (0.7, 2.6, 0.8))
    r.c(h, void, (0, 7.2, -2.7), (2.8, 0.5, 0.4)); [r.box(h, tooth, (x - 0.25, 7.0, -2.98), (0.5, 0.6, 0.3)) for x in (-0.8, 0.8)]
    if name != 'shulker': r.body_of = 'shulker'
    return r


BARK = ramp('1a1613 352d27 5a4f45 7f7367 a89d8f cdc5b6'); PALEWOOD = ramp('4a443c 7a7266 a8a092 d0c9ba eeeae0'); PALEMOSS = ramp('3a4038 5c655a 858f82 aeb6a8 d2d8ca'); AMBER = ramp('5a2204 b4540a f8941e ffd070 fff8d8')


def bark(seed, base=0.5, cracks=True):
    """long plates of bark with dark clefts between them"""
    def m(f):
        n = noise(f.p, (0.9, 6, 0.9), seed); cleft = np.abs(noise(f.p, (1.7, 9, 1.7), seed + 1) - 0.5); t = base + 0.34 * (n - 0.5) + 0.14 * (noise(f.p, 0.8, seed + 2) - 0.5) - (0.26 * (cleft < 0.035) if cracks else 0); return tone(f, t, BARK, ao=0.05)
    return m


def creaking():
    """a pale oak that somebody has asked to hate: crooked, hollow in the breast, with three eyes of resin where branches broke off"""
    r = Fine('creaking', 4); wood = bark(741); young = bark(742, 0.62, False); inner = charred(PALEWOOD, seed=743, base=0.5, grain=(0.6, 4, 0.6)); void = plain('0a0705'); moss = cloth(PALEMOSS, 744, torn=2.5); resin = ember(AMBER, base=0.6, much=0.6)
    def dull(f): rgb, a, _ = tone(f, 0.4 + 0.3 * (noise(f.p, 0.8, 745) - 0.5), ramp('2a1408 5a300e 8a5418'), ao=0.2); return rgb, a, (resin(f)[0], np.full(a.shape, 255.0))
    def lump(b, x, y, z, w, h, d, a=0): r.tilt(b, wood, (x, y, z), (0, 0, a), (-w / 2, -h / 2, -d / 2), (w, h, d))
    root = r.bone('root', None, (0, 0, 0)); u = r.bone('upper_body', root, (-1, 19, 0)); h = r.bone('head', u, (-4, 30, 0)); x0 = -4
    # the head: a stump that was split, with a crown of broken wood
    r.c(h, wood, (x0, 34.6, 0.2), (6.0, 8.8, 5.6)); r.c(h, wood, (x0 - 0.6, 30.4, 0.3), (4.2, 1.6, 4.0)); r.c(h, wood, (x0 + 2.9, 35.2, 0.6), (0.9, 6.4, 4.2)); r.c(h, wood, (x0 - 3.0, 33.8, 0.4), (0.8, 5.4, 3.8))
    for i, (x, z, hh, a, w) in enumerate(((-2.2, -1.8, 4.6, -10, 1.7), (-0.6, -2.0, 2.6, 4, 1.5), (1.0, -1.7, 3.6, 8, 1.6), (2.4, -0.4, 5.6, 14, 1.7), (2.0, 1.6, 3.2, 10, 1.6), (0.2, 2.2, 4.8, -4, 1.7), (-1.8, 1.8, 3.4, -12, 1.8), (-2.7, 0.2, 2.6, -16, 1.4))): k = r.tilt(h, wood, (x0 + x, 38.4, z), (z * 5, 0, a), (-w / 2, 0, -w / 2), (w, hh * 0.6, w)); r.tilt(k, wood, (x0 + x, 38.4 + hh * 0.55, z), (0, 0, a * 0.7), (-w * 0.3, 0, -w * 0.3), (w * 0.6, hh * 0.5, w * 0.6))
    r.c(h, inner, (x0, 39.0, 0.2), (4.2, 0.8, 4.0))
    # three knots for eyes, none at the height of another
    for i, (x, y, w, hh, a) in enumerate(((-1.5, 37.0, 2.3, 1.3, -8), (1.3, 35.0, 2.3, 1.3, 10), (-0.7, 32.6, 2.6, 1.3, 4))): r.tilt(h, void, (x0 + x, y, -2.62), (0, 0, a), (-w / 2 - 0.35, -hh / 2 - 0.35, -0.12), (w + 0.7, hh + 0.7, 0.3)); r.tilt(h, dull, (x0 + x, y, -2.75), (0, 0, a), (-w / 2, -hh / 2, -0.12), (w, hh, 0.3), tag='lit'); r.tilt(h, wood, (x0 + x, y + hh / 2 + 0.45, -2.7), (14, 0, a - 6), (-w / 2 - 0.6, -0.35, -0.6), (w + 1.2, 0.8, 1.0)); r.tilt(h, wood, (x0 + x, y - hh / 2 - 0.4, -2.7), (0, 0, a), (-w / 2 - 0.3, -0.3, -0.4), (w + 0.6, 0.6, 0.7))
    # antlers of twigs, with moss that hangs from them
    for s, (y, pieces) in ((1, (36.4, ((4.6, 1.2, -28), (4.2, 0.9, -30), (3.2, 0.6, 22)))), (-1, (34.4, ((4.4, 1.1, -10), (4.6, 0.8, -38), (3.0, 0.5, 26))))):
        p, x, yy = h, x0 + s * 2.8, y
        for i, (L, w, a) in enumerate(pieces):
            p = r.tilt(p, young, (x, yy, 0.4), (0, s * (10 if i else 0), s * a), (0 if s > 0 else -L, -w / 2, -w / 2), (L, w, w), name=f'twig{s}_{i}'); x += s * L * 0.94
            if i < 2: r.tilt(p, young, (x - s * L * 0.3, yy, 0.4), (0, 0, s * (-52 if i else 38)), (0 if s > 0 else -2.6, -w * 0.3, -w * 0.3), (2.6, w * 0.6, w * 0.6)); r.tilt(p, moss, (x - s * 1.2, yy, 0.4), (0, 0, -s * a), (-0.7, -4.4 + i, -0.1), (1.4, 4.4 - i, 0.3))
    # the trunk leans; the breast is open and there is only dark in it
    b = r.bone('body', u, (-1, 26, 1)); lump(b, 2.0, 22.6, 0.6, 6.2, 12.6, 5.2, 3); lump(b, -4.0, 26.6, 0.6, 6.4, 7.2, 5.2, -5); lump(b, -1.0, 28.6, 0.6, 11.8, 3.2, 5.6, 2); r.c(b, wood, (4.8, 28.4, 0.6), (2.6, 4.6, 4.4)); [r.tilt(b, void, (x, y, -2.05), (0, 0, a), (-w / 2, -L / 2, -0.2), (w, L, 0.45)) for x, y, w, L, a in ((1.0, 24.4, 2.6, 5.2, -10), (0.4, 26.6, 1.7, 2.6, 16), (1.9, 21.9, 1.5, 2.6, -24))]
    for x, y, L, a, w in ((-0.6, 24.6, 5.0, -7, 0.8), (2.5, 24.0, 4.6, -14, 0.8), (0.2, 27.9, 2.0, 30, 0.7), (2.4, 20.9, 2.2, -34, 0.7)): r.tilt(b, inner, (x, y, -2.2), (0, 0, a), (-w / 2, -L / 2, -0.35), (w, L, 0.7))
    for x, y, L, a in ((-0.3, 25.6, 1.5, 70), (2.1, 23.0, 1.4, -60), (0.0, 23.0, 1.1, 60)): r.tilt(b, wood, (x, y, -2.3), (0, 0, a), (-0.35, -L / 2, -0.3), (0.7, L, 0.6))
    r.tilt(b, wood, (2.6, 17.6, 0.4), (0, 0, 6), (-2.6, -2.4, -2.2), (5.2, 4.0, 4.4)); r.tilt(b, moss, (-5.4, 23.6, -2.0), (4, 0, 0), (-1.6, -5, -0.1), (3.2, 5.6, 0.3)); r.tilt(b, moss, (3.6, 27.0, 3.2), (-6, 0, 4), (-2.0, -7, -0.1), (4.0, 7.4, 0.3)); [r.tilt(b, wood, (x, 30.0, 1.4), (-18, 0, a), (-0.7, 0, -0.7), (1.4, L, 1.4)) for x, a, L in ((3.2, 18, 3.6), (5.2, 32, 4.4), (0.6, 4, 2.4))]
    def limb(A, x, y, z, parts, fingers):
        p = A
        for i, (L, w, a) in enumerate(parts): p = r.tilt(p, wood, (x, y, z), a, (-w / 2, -L, -w / 2), (w, L + 0.5, w * 0.95), name=f'{A}_{i}'); r.c(p, wood, (x, y - 0.4, z), (w + 0.7, 1.4, w + 0.6)); y -= L
        for i, (dx, dz, L, fx, fz) in enumerate(fingers): k = r.tilt(p, young, (x + dx, y + 0.4, z + dz), (fx, 0, fz), (-0.4, -L * 0.55, -0.4), (0.8, L * 0.55 + 0.4, 0.8)); r.tilt(k, young, (x + dx, y + 0.4 - L * 0.5, z + dz), (-fx * 1.4, 0, -fz * 1.2), (-0.25, -L * 0.5, -0.25), (0.5, L * 0.5, 0.5))
    limb(r.bone('right_arm', u, (-8, 28.5, 1.5)), -8.6, 29.2, 1.4, ((9.4, 2.6, (0, 0, 5)), (9.2, 2.1, (0, 0, -7))), ((-0.9, -0.7, 5.4, 10, 14), (0, -1.0, 6.2, 14, 0), (0.9, -0.6, 5.2, 8, -14), (0.2, 0.9, 4.0, -20, 4)))
    limb(r.bone('left_arm', u, (5, 28, 0.5)), 6.4, 29.6, 0.4, ((8.4, 3.0, (0, 0, -7)), (7.4, 2.3, (0, 0, 9))), ((-0.9, -0.7, 4.8, 10, 14), (0.1, -1.0, 5.4, 14, -2), (1.0, -0.4, 4.6, 8, -16)))
    r.tilt('left_arm_0', moss, (7.6, 26, 0.4), (0, 0, 8), (-0.1, -6, -1.3), (0.3, 6.4, 2.6))
    [r.c(q, skin(PALEMOSS, 746, 0.6, rough=0.3), c_, s_) for q, c_, s_ in (('left_arm_0', (6.4, 30.6, 0.6), (3.2, 0.7, 2.8)), (b, (-3.4, 30.4, 0.8), (3.6, 0.6, 4.2)), (h, (x0 + 1.4, 38.2, 2.2), (3.6, 1.6, 2.2)))]
    # legs of two ages, on spread roots
    for side, x, y, parts in (('left', 1.5, 16, ((7.6, 2.9, (0, 0, -3)), (7.4, 2.5, (4, 0, 4)))), ('right', -2.5, 19, ((9.4, 2.9, (0, 0, 4)), (8.6, 2.4, (3, 0, -5))))):
        q = r.bone(f'{side}_leg', root, (1.5, 16, 0.5) if side == 'left' else (-1, 17.5, 0.5)); limb(q, x, y, 0.5, parts, ())
        for a, L in ((0, 4.2), (-46, 3.8), (52, 3.4), (150, 3.4), (-140, 3.0)): r.tilt(q, wood, (x, 0.9, 0.4), (10, a, 0), (-0.8, -0.9, -L), (1.6, 1.5, L)); r.tilt(q, young, (x + L * -0.92 * math.sin(math.radians(a)), 0.55, 0.4 - L * 0.92 * math.cos(math.radians(a))), (0, a + 16, 0), (-0.45, -0.5, -1.7), (0.9, 0.9, 1.9))
    return r


ALL = dict(guardian=guardian, elder_guardian=elder_guardian, creaking=creaking, **{n: (lambda n=n: shell(n)) for n in SHELLS}); TAGS = dict(guardian=('eyes',), elder_guardian=('eyes',), creaking=('lit',))
globals().update(ALL)
POSE = dict(shulker={'lid': dict(p=(0, 7, 0), r=(0, 40, 0))}, shulker_cyan={'lid': dict(p=(0, 7, 0), r=(0, 40, 0))}, shulker_white={})
if __name__ == '__main__': run(ALL, sys.argv[1:], TAGS)
