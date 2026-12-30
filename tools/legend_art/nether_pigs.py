"""Piglins, brutes, hoglins and zoglins: boars, with a snout, tusks and a temper."""
from nether_kit import *

PIG = ramp('48201a 82422f bc7450 df9d70 f0be90 fadcb8'); SNOUT = ramp('5c2428 9a4a48 cc7a6c e8a290 f6c8b4 fde4d6'); SCAR = ramp('5a1e20 8e3a38 b85e54 d68a78'); BRISTLE = ramp('140a08 2a1610 48281a 6c4028 946040')
BROWN = ramp('160c08 2e1a10 4e2e1a 74482a 9c6a42 c49468'); BLACK = ramp('08070a 141216 24212a 38343e 544e58')


def boar_head(r, h, c, flesh_, pink, brow, tusk, eye, crest=None, broken=0, big=1.0, gold=None, scar=None, tail=None):
    """c: the middle of a head of eight by eight by eight; big: how large its tusks are"""
    x0, y0, z0 = c; void = plain(VOID); ivory_ = tusk
    r.c(h, flesh_, (x0, y0 + 0.9, z0 + 0.5), (9.4, 5.9, 7.2)); r.c(h, flesh_, (x0, y0 + 3.8, z0 + 0.7), (7.8, 0.7, 5.8)); r.c(h, flesh_, (x0, y0 - 2.4, z0 + 1.2), (8.4, 2.4, 5.4)); r.c(h, void, (x0, y0 + 0.5, z0 - 3.0), (8.6, 1.9, 0.4))
    for s in (1, -1):
        w = r.tilt(h, brow, (x0 + s * 0.3, y0 + 1.9, z0 - 3.5), (18, s * -6, s * -14), (0 if s > 0 else -4.9, -0.65, -0.7), (4.9, 1.5, 1.8)); 
        if scar and s > 0: r.tilt(w, scar, (x0 + 3.0, y0 + 2.0, z0 - 3.5), (0, 0, 8), (-0.3, -0.75, -0.8), (0.6, 1.8, 2.0)); r.tilt(h, scar, (x0 + 3.9, y0 - 1.0, z0 - 3.9), (0, 0, 18), (-0.3, -1.4, -0.15), (0.6, 2.4, 0.4))
        r.c(h, flesh_, (x0 + s * 4.0, y0 - 1.5, z0 - 2.4), (1.7, 3.6, 3.0)); r.c(h, flesh_, (x0 + s * 4.75, y0 - 0.6, z0 + 0.8), (0.6, 3.6, 3.8))
        r.c(h, plain('f4ecd6'), (x0 + s * 2.7, y0 + 0.4, z0 - 3.22), (2.0, 1.1, 0.36)); r.c(h, plain(eye), (x0 + s * 2.55, y0 + 0.4, z0 - 3.32), (0.8, 1.1, 0.36))
    # the snout: a bridge with folds, the disc, two deep nostrils
    r.tilt(h, flesh_, (x0, y0 + 0.4, z0 - 3.0), (24, 0, 0), (-1.4, -1.0, -2.2), (2.8, 1.7, 2.6)); r.c(h, flesh_, (x0, y0 - 1.75, z0 - 3.6), (4.0, 2.5, 2.4)); r.tilt(h, flesh_, (x0, y0 + 0.05, z0 - 4.0), (20, 0, 0), (-1.6, -0.25, -0.3), (3.2, 0.5, 0.7))
    d = r.tilt(h, pink, (x0, y0 - 1.7, z0 - 4.9), (-10, 0, 0), (-2.2, -1.3, -0.6), (4.4, 2.6, 1.1), name='disc'); [r.tilt(d, void, (x0 + s * 1.0, y0 - 1.65, z0 - 5.5), (0, 0, s * 14), (-0.38, -0.6, -0.12), (0.76, 1.2, 0.3)) for s in (1, -1)]; r.c(d, pink, (x0, y0 - 0.4, z0 - 4.8), (2.8, 0.5, 1.1))
    # the mouth, with a jaw that carries the tusks
    r.c(h, void, (x0, y0 - 3.2, z0 - 1.6), (6.4, 1.0, 4.2)); teeth(r, h, ivory_, x0, y0 - 2.9, z0 - 3.9, 6, 0.55, 0.95, 0.6)
    j = r.bone('jaw', h, (x0, y0 - 2.9, z0 + 2.0)); r.c(j, flesh_, (x0, y0 - 4.0, z0 - 0.9), (6.6, 1.2, 6.2)); r.tilt(j, flesh_, (x0, y0 - 4.0, z0 - 3.9), (16, 0, 0), (-1.5, -0.6, -0.5), (3.0, 1.2, 1.0)); teeth(r, j, ivory_, x0, y0 - 3.5, z0 - 3.9, 4, 0.5, 0.85, 0.5, down=False)
    for s in (1, -1):
        n = 1 if s == broken else 3; k = r.horn(j, ivory_, (x0 + s * 3.0, y0 - 3.7, z0 - 3.9), [(112, s * 34, 0), (-22, s * 16, 0), (-26, s * -6, 0)][:n], [2.0 * big, 1.6 * big, 1.3 * big][:n], [1.3, 1.0, 0.6][:n], f'tusk{s}_')
        if gold: r.c(k[0], gold, (x0 + s * 3.0, y0 - 3.7, z0 - 3.9 + (2.0 * big - 0.2 if s == broken else 0.9 * big)), (1.6, 1.6, 0.8))
    if crest:
        for i, (z, L, w, a) in enumerate(((-2.6, 1.3, 1.0, 34), (-1.5, 1.9, 1.2, 40), (-0.2, 2.3, 1.4, 46), (1.2, 2.5, 1.5, 54), (2.6, 2.6, 1.6, 66))): r.tilt(h, crest, (x0, y0 + 3.8, z0 + z), (-a, 0, 0), (-w / 2, -0.4, -0.9), (w, L + 0.4, 1.4))
    if tail:
        # a braid that begins high on the head, held by rings
        r.c(h, tail[1], (x0, y0 + 4.5, z0 + 1.4), (2.2, 1.0, 2.2)); parent, at = h, np.array((x0, y0 + 4.8, z0 + 1.4))
        for i, (L, w, a) in enumerate(((2.4, 1.7, -40), (2.6, 1.6, -62), (2.6, 1.4, -50), (2.2, 1.1, -10))): parent = r.tilt(parent, tail[0], tuple(at), (a, 0, 0), (-w / 2, -0.3, -w / 2), (w, L + 0.3, w), name=f'braid{i}'); at = at + (0, L, 0)
        r.c(parent, tail[1], (at[0], at[1] - 2.2, at[2]), (1.7, 0.8, 1.7))


def ear(r, bone, s, at, flesh_, pink, long=5.6, wide=4.6, ring=None, notch=False):
    """hangs from its root and bends out at its end; seen from the front one looks into it"""
    x, y, z = at; r.box(bone, flesh_, (x - 0.1 if s > 0 else x - 1.0, y - long * 0.62, z - wide / 2), (1.1, long * 0.62 + 0.5, wide)); r.box(bone, pink, (x + (-0.3 if s > 0 else 0.0), y - long * 0.6, z - wide / 2 + 0.8), (0.3, long * 0.55, wide - 1.4))
    q = r.tilt(bone, flesh_, (x + s * 0.5, y - long * 0.6, z), (0, 0, s * -24), (-0.45, -long * 0.42, -wide * 0.4), (0.9, long * 0.45, wide * (0.55 if notch else 0.78)), name=f'{bone}_tip'); r.tilt(q, flesh_, (x + s * 0.5, y - long, z + 0.2), (0, 0, s * -14), (-0.35, -1.1, -wide * 0.18), (0.7, 1.3, wide * 0.36))
    if ring:
        for dz in ring[1]:
            for dy, dx, h_, w in ((0, 0.75, 2.0, 0.45), (0, -0.75, 2.0, 0.45), (-0.9, 0, 0.45, 1.9)): r.c(q, ring[0], (x + s * 0.5 + dx, y - long * 0.9 + dy, z + dz), (w, h_, 0.45))


def hoof(r, L, x, mat, y=0.0, w=3.6, z=-0.3):
    for s in (1, -1): r.box(L, mat, (x + s * w * 0.27 - w * 0.23, y, z - w * 0.62), (w * 0.46, 1.9, w * 1.14)); r.tilt(L, mat, (x + s * w * 0.27, y, z - w * 0.6), (0, s * 6, 0), (-w * 0.19, 0, -0.35), (w * 0.38, 1.1, 0.6))


def hand(r, A, s, x, mat, nail, y=12.0):
    """a fist with three thick fingers and a thumb"""
    r.c(A, mat, (x, y + 1.7, 0), (3.3, 2.0, 3.5))
    for i in range(3): r.box(A, mat, (x - 0.55 + s * 0.35, y - 0.1 + 0.2 * (i == 1), -1.6 + i * 1.12), (1.2, 1.6, 0.95)); r.box(A, nail, (x - 0.5 + s * 0.75, y - 0.25 + 0.2 * (i == 1), -1.5 + i * 1.12), (0.9, 0.7, 0.75))
    r.box(A, mat, (x - 0.9 - s * 0.9, y + 0.5, -2.2), (1.1, 1.7, 1.1))


def pigman(name, brute=False):
    r = Fine(name, 4); hide_ = skin(PIG if not brute else ramp('3a1814 6e3426 a4603f c98659 e0a878 f0caa0'), 21, 0.56); pink = skin(SNOUT, 22, 0.52); brow = skin(PIG, 23, 0.44); gold = metal(GOLD, 24, 0.56); tusk = ivory(25, dark=-0.05); belt = leather(26, 0.4, BROWN); coat = cloth(BROWN if not brute else BLACK, 27); hoof_ = charred(HOOF, seed=28, base=0.4); rough = charred(BROWN if not brute else BLACK, seed=29, base=0.5)
    h = r.bone('head', None, (0, 24, 0)); r.bone('hat', h, (0, 24, 0)); boar_head(r, h, (0, 28, 0), hide_, pink, brow, tusk, '1c0c08' if not brute else 'a01408', crest=None if brute else charred(BRISTLE, seed=30, base=0.5, grain=(0.5, 5, 0.5)), tail=(charred(BRISTLE, seed=30, base=0.4, grain=(0.5, 5, 0.5)), gold) if brute else None, broken=-1 if not brute else 1, big=1.0 if not brute else 1.35, gold=gold, scar=skin(SCAR, 31, 0.6) if brute else None)
    for s, side in ((-1, 'right'), (1, 'left')): e = r.bone(f'{side}_ear', h, (s * 4.5, 30, 0), (0, 0, s * -30)); ear(r, e, s, (s * 4.5, 30, 0), hide_, pink, ring=(gold, (-0.75, 0.55) if s < 0 else ()) if not brute or s < 0 else None, notch=s > 0)
    b = r.bone('body', None, (0, 24, 0)); r.bone('jacket', b, (0, 24, 0))
    # a barrel of a chest over a round belly
    r.c(b, hide_, (0, 21.0, 0), (7.8, 5.8, 4.4)); r.c(b, hide_, (0, 16.0, -0.2), (7.4, 5.0, 4.6)); r.c(b, hide_, (0, 16.2, -2.4), (5.4, 3.8, 0.9)); r.c(b, pink, (0, 15.6, -2.92), (0.6, 0.6, 0.2)); r.c(b, hide_, (0, 23.9, 0.6), (5.4, 1.0, 4.0))
    for s in (1, -1): r.tilt(b, hide_, (s * 2.0, 21.2, -2.2), (6, s * -8, 0), (-1.8, -1.5, -0.5), (3.6, 3.0, 1.0))
    # belt, buckle and what hangs from them
    r.c(b, belt, (0, 13.3, 0), (8.4, 1.7, 5.1)); r.c(b, gold, (0, 13.3, -2.8), (2.6, 2.1, 0.6)); r.c(b, belt, (0, 13.3, -3.05), (1.2, 0.9, 0.3)); r.tilt(b, cloth(BROWN if not brute else BLACK, 40, torn=2.2), (0, 12.7, -2.5), (4, 0, 0), (-1.8, -6.4, 0), (3.6, 6.4, 0), name='apron'); r.tilt(b, cloth(BROWN if not brute else BLACK, 41, torn=2.6), (0, 12.7, 2.6), (-5, 0, 0), (-3, -7.2, 0), (6, 7.2, 0), name='tail')
    if not brute:
        # an open coat with a border of gold, a strap over the shoulder and a purse: gold is all it thinks of
        r.c(b, coat, (0, 18.9, 2.5), (8.5, 9.6, 0.7)); [r.c(b, coat, (s * 4.2, 18.9, 0.3), (0.6, 9.6, 4.8)) for s in (1, -1)]; [r.tilt(b, coat, (s * 3.3, 23.6, -2.5), (3, 0, s * 5), (-1.2, -9.4, -0.3), (2.4, 9.4, 0.7), name=f'lapel{s}') for s in (1, -1)]; [r.tilt(b, gold, (s * 3.3 - s * 1.1, 23.6, -2.7), (3, 0, s * 5), (-0.25, -9.4, -0.2), (0.5, 9.4, 0.7)) for s in (1, -1)]
        r.c(b, charred(BRISTLE, seed=43, base=0.62, grain=(0.6, 3, 0.6)), (0, 23.7, 1.7), (9.4, 1.6, 2.8)); r.tilt(b, belt, (0.2, 19.0, -3.2), (0, 0, 36), (-5.2, -0.55, -0.15), (10.4, 1.1, 0.4)); r.tilt(b, gold, (-0.6, 18.4, -3.45), (0, 0, 36), (-0.8, -0.8, -0.1), (1.6, 1.6, 0.4))
        q = r.tilt(b, belt, (3.6, 13.2, -1.6), (0, 0, 6), (-0.2, -3.0, -1.3), (1.9, 2.9, 2.4), name='purse'); r.c(q, gold, (4.4, 13.2, -1.6), (1.4, 0.5, 1.7)); r.c(q, belt, (4.4, 12.7, -1.6), (2.0, 0.6, 2.6))
    else:
        # two straps, a plate of gold on one shoulder and on the heart: it guards what others only want
        for s in (1, -1): r.tilt(b, belt, (0, 19.0, -2.95), (0, 0, s * 40), (-5.2, -0.6, -0.15), (10.4, 1.2, 0.4)); r.tilt(b, belt, (0, 19.0, 2.45), (0, 0, s * 40), (-5.2, -0.6, -0.2), (10.4, 1.2, 0.4))
        r.tilt(b, gold, (0, 19.0, -3.3), (0, 0, 45), (-1.4, -1.4, -0.2), (2.8, 2.8, 0.6)); r.tilt(b, metal(BRASS, 44, 0.4), (0, 19.0, -3.7), (0, 0, 45), (-0.6, -0.6, -0.1), (1.2, 1.2, 0.3)); r.c(b, metal(BRASS, 45, 0.4), (0, 14.9, 0), (8.6, 0.9, 5.2))
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 6.0; A = r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.bone(f'{side}_sleeve', A, (s * 5, 22, 0)); r.c(A, hide_, (x, 21.9, 0), (4.0, 4.0, 4.1)); r.c(A, hide_, (x, 18.7, 0), (3.5, 3.2, 3.6)); r.c(A, hide_, (x, 15.6, 0), (3.7, 3.4, 3.8)); hand(r, A, s, x, hide_, hoof_)
        r.c(A, belt, (x, 15.4, 0), (4.1, 2.8, 4.2)); r.c(A, gold, (x, 14.0, 0), (4.3, 0.7, 4.4)); r.c(A, gold, (x, 16.9, 0), (4.3, 0.6, 4.4))
        if not brute: r.tilt(A, coat, (x, 23.6, 0), (0, 0, s * -7), (-2.2, -2.7, -2.3), (4.4, 3.0, 4.6)); r.tilt(A, gold, (x, 23.6, 0), (0, 0, s * -7), (-2.25, -3.0, -2.35), (4.5, 0.5, 4.7))
        elif s < 0:
            for i in range(3): r.tilt(A, gold, (x - 0.3, 24.0 - i * 1.6, 0), (0, 0, 16 + 8 * i), (-2.4, -0.7, -2.5 + 0.1 * i), (4.4, 1.5, 5.0 - 0.2 * i))
            r.horn(A, tusk, (x - 1.2, 24.6, 0), [(80, -30, 0), (16, 0, 0)], [2.0, 1.8], [1.3, 0.8], 'pike')
        else: r.c(A, gold, (x, 19.0, 0), (3.9, 1.1, 4.0))
        x = s * 1.9; L = r.bone(f'{side}_leg', None, (x, 12, 0)); r.bone(f'{side}_pants', L, (x, 12, 0)); r.c(L, rough, (x, 9.6, 0), (3.9, 5.0, 4.3)); r.c(L, hide_, (x, 6.6, 0), (3.3, 2.2, 3.7)); r.c(L, hide_, (x, 6.7, -1.9), (2.4, 1.6, 0.6)); r.c(L, hide_, (x, 3.6, 0.2), (3.0, 4.2, 3.2)); r.c(L, belt, (x, 3.6, 0.2), (3.4, 2.6, 3.6)); r.c(L, belt, (x, 7.6, 0), (4.1, 0.9, 4.5)); hoof(r, L, x, hoof_)
    return r


def piglin(): return pigman('piglin')
def piglin_brute(): return pigman('piglin_brute', brute=True)


def piglin_baby():
    """all head and ears, with eyes that want everything; somebody has given it a waistcoat and one ring"""
    r = Fine('piglin_baby', 4); hide_ = skin(PIG, 121, 0.66, rough=0.1); pink = skin(SNOUT, 122, 0.6, rough=0.1); gold = metal(GOLD, 124, 0.6); void = plain('120a0a'); coat = cloth(BROWN, 125); belt = leather(126, 0.42, BROWN); hoof_ = charred(HOOF, seed=128, base=0.45); h = r.bone('head', None, (0, 9, 0)); r.bone('hat', h, (0, 9, 0))
    r.c(h, hide_, (0, 12.1, 0.1), (8.8, 5.9, 6.8)); r.c(h, hide_, (0, 15.1, 0.2), (7.2, 0.7, 5.4)); r.c(h, hide_, (0, 12.0, 0.4), (9.3, 3.6, 4.6)); r.c(h, hide_, (0, 9.2, -0.2), (6.6, 0.7, 5.2))
    for s in (1, -1):
        r.c(h, void, (s * 2.75, 12.3, -3.35), (2.1, 2.2, 0.3)); r.c(h, plain('f6efdc'), (s * 3.25, 12.3, -3.42), (0.9, 1.9, 0.3)); r.c(h, plain('ffffff'), (s * 2.45, 12.95, -3.5), (0.6, 0.6, 0.3)); r.tilt(h, skin(PIG, 129, 0.5), (s * 2.7, 13.8, -3.4), (10, 0, s * -9), (-1.3, -0.3, -0.35), (2.6, 0.7, 0.8)); r.c(h, pink, (s * 3.4, 10.4, -3.36), (1.6, 1.0, 0.3))
        r.horn(h, ivory(130, dark=-0.05), (s * 1.9, 9.6, -3.6), [(104, s * 20, 0)], [1.3], [0.7], f'tusk{s}_')
    d = r.c(h, pink, (0, 10.7, -4.1), (3.4, 2.4, 1.3)); [r.c(h, void, (s * 0.75, 10.8, -4.75), (0.6, 0.9, 0.2)) for s in (1, -1)]; r.c(h, hide_, (0, 12.0, -3.7), (2.0, 0.6, 0.8)); r.c(h, plain('6a2c28'), (0, 9.35, -3.35), (2.6, 0.35, 0.3))
    for i, (z, L, a) in enumerate(((-1.6, 1.3, 20), (-0.4, 1.7, 34), (1.0, 1.7, 50))): r.tilt(h, charred(BRISTLE, seed=131, base=0.55), (0, 15.2, z), (-a, 0, 0), (-0.55, -0.3, -0.5), (1.1, L + 0.3, 1.0))
    for s, side in ((-1, 'right'), (1, 'left')):
        e = r.bone(f'{side}_ear', h, (s * 4.2, 13, 0)); e = r.bone(f'{side}_ear_r1', e, (s * 5.2, 11.25, 0), (0, 0, s * -35)); r.box(e, hide_, (s * 5.2 - 0.5, 9.4, -2.1), (1.0, 5.0, 4.2)); r.box(e, pink, (s * 5.2 - s * 0.45 - 0.15, 9.8, -1.4), (0.3, 4.0, 2.8)); q = r.tilt(e, hide_, (s * 5.2, 9.6, 0), (0, 0, s * -26), (-0.45, -2.1, -1.6), (0.9, 2.3, 3.2), name=f'{side}_ear_tip')
        if s > 0: [r.c(q, gold, (s * 5.2 + dx, 8.2 + dy, 0), (w, g, 0.4)) for dx, dy, w, g in ((0.65, 0, 0.4, 1.6), (-0.65, 0, 0.4, 1.6), (0, -0.7, 1.6, 0.4))]
        x = s * 4.0; A = r.bone(f'{side}_arm', None, (x, 9, 0)); r.c(A, coat, (x, 8.2, 0), (2.4, 2.0, 3.2)); r.c(A, gold, (x, 7.1, 0), (2.5, 0.4, 3.3)); r.c(A, hide_, (x, 6.0, 0), (1.9, 2.4, 2.7)); r.c(A, hoof_, (x, 4.4, 0), (2.0, 0.9, 2.6))
        x = s * 1.5; L = r.bone(f'{side}_leg', None, (x, 4, 0)); r.c(L, charred(BROWN, seed=132, base=0.42), (x, 3.0, 0), (2.8, 2.0, 2.9)); r.c(L, hide_, (x, 1.6, 0), (2.3, 1.4, 2.4)); hoof(r, L, x, hoof_, w=2.7, z=-0.1)
    b = r.bone('body', None, (0, 6, -0.5)); r.c(b, hide_, (0, 6.5, 0), (5.6, 5.0, 3.0)); r.c(b, hide_, (0, 5.9, -1.5), (3.6, 3.0, 0.7)); r.c(b, coat, (0, 6.7, 1.5), (6.2, 4.6, 0.5)); [r.c(b, coat, (s * 2.9, 6.7, 0), (0.6, 4.6, 3.3)) for s in (1, -1)]; [r.c(b, coat, (s * 2.35, 6.9, -1.75), (1.5, 4.2, 0.5)) for s in (1, -1)]; [r.c(b, gold, (s * 1.6, 6.9, -1.82), (0.4, 4.2, 0.5)) for s in (1, -1)]; r.c(b, belt, (0, 4.3, 0), (6.3, 1.0, 3.7)); r.c(b, gold, (0, 4.3, -1.95), (1.4, 1.2, 0.4))
    return r


HIDE_ = ramp('3a1a16 6e382a a0604a ca8a6c e4b090 f4d4b6'); PALE_ = ramp('5e382c 9a6a54 cc9c80 e8c4a6 f8e4cc'); MANE = ramp('0c090c 1c1619 322629 4e3a38 72564c 987a66'); ROT = ramp('1e2018 3e4230 666a4a 90906a b8b48c dcd6b4'); DEAD = ramp('2c1a20 54323a 82525a ac7a7c cca4a0 e6ccc4'); ROTMANE = ramp('0e0f0d 1e211a 343a2a 505840 74795a'); BONE_ = ramp('3a342a 6e6450 a2967a ccc0a0 e8dfc4 fbf6e4')


def rotten(a, b, seed, low=11.0, much=0.7):
    """dead hide: pale above, and what lies in the damp has turned green"""
    x, y = skin(a, seed, 0.52), skin(b, seed + 9, 0.5)
    def m(f):
        p, al, _ = x(f); q = y(f)[0]; w = noise(f.p, 4.2, seed + 3) + 0.3 * (noise(f.p, 1.3, seed + 4) - 0.5) + 0.45 * np.clip((low - f.y) / low, -0.6, 1) < 1.02 * much; return np.where(w[..., None], p, q), al, None
    return m


def hog(name, dead=False):
    """a hill of shoulders with a ram's plate of bone on its brow; the dead one shows what was below"""
    r = Fine(name, 3); hide_ = skin(HIDE_, 201, 0.5) if not dead else rotten(DEAD, ROT, 201); pale = skin(PALE_, 202, 0.5) if not dead else skin(ROT, 202, 0.56); pink = skin(SNOUT, 203, 0.5) if not dead else skin(DEAD, 203, 0.6); mane_ = charred(MANE if not dead else ROTMANE, seed=204, base=0.5, grain=(0.7, 6, 0.7)); tusk = ivory(205, dark=-0.02) if not dead else charred(BONE_, seed=205, base=0.62); plate = charred(BONE_, seed=206, base=0.56, rough=0.3); bone = charred(BONE_, seed=207, base=0.6); void = plain('0a0606'); hoof_ = charred(HOOF, seed=208, base=0.4)
    h = r.bone('head', None, (0, 22, -12), (50, 0, 0))
    # in the numbers of the head its nose points to the front and its brow upwards
    r.c(h, hide_, (0, 21.9, -15.8), (13, 7.2, 8.6)); r.c(h, hide_, (0, 21.9, -22.4), (11, 6.2, 6.0)); r.c(h, hide_, (0, 21.6, -26.8), (8.6, 5.0, 5.0)); r.c(h, hide_, (0, 24.3, -25.2), (6.4, 1.2, 7.6))
    d = r.c(h, pink, (0, 21.9, -30.0), (8.4, 5.6, 2.0)); [r.tilt(h, void, (s * 2.0, 22.0, -31.05), (0, 0, s * 16), (-0.8, -1.2, -0.1), (1.6, 2.4, 0.3)) for s in (1, -1)]; r.tilt(h, pink, (0, 24.6, -29.8), (-14, 0, 0), (-2.6, -0.4, -1.0), (5.2, 1.0, 2.0))
    # the plate that it charges with
    r.c(h, plate, (0, 25.8, -16.4), (7.6, 1.6, 5.4)); r.tilt(h, plate, (0, 26.0, -19.0), (16, 0, 0), (-2.4, -0.8, -5.0), (4.8, 1.5, 5.6)); [r.tilt(h, plate, (s * 3.4, 26.0, -16.6), (0, s * 12, s * 26), (-0.4 if s > 0 else -2.8, -0.7, -2.4), (3.2, 1.3, 4.6)) for s in (1, -1)]; r.tilt(h, plate, (0, 26.4, -17.6), (30, 0, 0), (-0.8, -0.4, -1.6), (1.6, 1.6, 2.4))
    for s, side in ((-1, 'right'), (1, 'left')):
        # it looks up from under the plate; of the dead one a half is only skull
        bare = dead and s > 0; r.c(h, void, (s * 4.2, 25.2, -20.9), (3.2, 0.8, 2.6)); r.c(h, void, (s * 5.7, 24.4, -20.9), (0.6, 1.6, 2.6)); r.tilt(h, hide_ if not bare else bone, (s * 4.3, 25.5, -19.0), (-14, s * -14, s * -10), (-2.3, -0.9, -0.8), (4.6, 1.7, 1.7)); r.c(h, hide_ if not bare else bone, (s * 5.9, 21.6, -18.2), (1.8, 5.2, 5.4)); r.tilt(h, hide_ if not bare else bone, (s * 4.4, 24.7, -22.6), (10, 0, s * -8), (-1.5, -0.8, -0.6), (3.0, 1.5, 1.2))
        if not bare: r.c(h, plain('f6ecd0' if not dead else 'dcdcb8'), (s * 4.5, 25.45, -20.9), (1.9, 0.5, 1.9)); r.c(h, plain('220a06'), (s * 4.1, 25.6, -20.7), (0.9, 0.5, 1.5))
        else: r.c(h, ember(ramp('5a4a08 b89a18 ecd850 fbf4b0'), base=0.75), (s * 4.3, 25.5, -20.8), (1.3, 0.4, 1.3), tag='eyes'); r.c(h, bone, (s * 3.2, 22.4, -26.6), (3.0, 5.2, 6.4)); r.c(h, bone, (s * 2.6, 24.5, -25.4), (2.4, 1.6, 6.6)); r.c(h, void, (s * 4.85, 21.6, -27.2), (0.3, 1.8, 2.6)); [r.c(h, tusk, (s * 4.5, 19.3, -28.6 + 1.7 * i), (0.9, 1.6, 0.9)) for i in range(5)]
        e = r.bone(f'{side}_ear', h, (s * 6, 24, -15), (0, 0, s * 40)); r.box(e, hide_, (6.0 if s > 0 else -10.4, 23.3, -17.2), (4.4, 1.3, 4.4)); r.box(e, pink, (6.4 if s > 0 else -10.2, 23.2, -16.6), (3.8, 0.4, 3.0)); q = r.tilt(e, hide_, (s * 10.2, 24, -15), (0, 0, s * 30), (0 if s > 0 else -3.4, -0.6, -1.6), (3.4, 1.0, 3.2 if s > 0 else 2.2), name=f'{side}_ear_tip')
        # the great tusks grow out of the sides of the muzzle, spread and rise
        t = r.bone(f'{side}_horn', h, (s * 7, 20, -24)); r.c(t, hide_ if not bare else bone, (s * 5.2, 20.6, -24.2), (3.0, 3.6, 4.6)); parent, at = t, np.array((s * 6.4, 20.0, -24.4))
        for i, (L, w, lean, fwd) in enumerate(((3.2, 2.7, 44, 6), (3.4, 2.3, -16, 4), (3.2, 1.8, -22, 6), (2.6, 1.1, -20, 8))[:4 if not bare else 2]): parent = r.tilt(parent, tusk, tuple(at), (fwd, 0, s * lean), (-w / 2, -0.5, -w / 2), (w, L + 0.5, w), name=f'{side}_tusk{i}'); at = at + (0, L, 0)
    j = r.bone('jaw', h, (0, 19.4, -13.5)); r.c(h, void, (0, 18.9, -21), (8.4, 0.8, 14)); r.tilt(j, pale if not dead else bone, (0, 18.6, -13.5), (-3, 0, 0), (-4.3, -1.7, -15.2), (8.6, 2.0, 15.6)); teeth(r, h, tusk, 0, 19.2, -28.8, 5, 0.9, 1.6, 1.2)
    for s in (1, -1):
        for i in range(4): r.box(j, tusk, (s * 3.7 - 0.45, 18.2, -27.6 + i * 2.4), (0.9, 1.6 + 0.7 * (i == 0), 1.0))
    if not dead: r.tilt(j, mane_, (0, 17.0, -23.5), (30, 0, 0), (-1.6, -3.6, -0.6), (3.2, 4.0, 1.4))
    # hump, barrel, hips
    b = r.bone('body', None, (0, 17, 0)); r.c(b, hide_, (0, 18.0, -7.2), (15.6, 13.4, 10.8)); r.c(b, hide_, (0, 25.0, -7.4), (11.4, 2.0, 9.2)); r.c(b, hide_, (0, 17.0, 9.6), (13.2, 11.0, 7.2)); r.c(b, pale, (0, 11.3, -0.6), (10.6, 2.6, 20))
    if not dead: r.c(b, hide_, (0, 17.0, 1.8), (14.4, 11.8, 9.6))
    else:
        # one side of the ribs is bare, and there is nothing between them but night
        r.c(b, hide_, (-2.6, 17.0, 1.8), (9.2, 11.8, 9.6)); r.c(b, void, (3.4, 17.4, 1.8), (5.2, 9.0, 9.4)); r.c(b, hide_, (3.6, 22.1, 1.8), (6.8, 1.6, 9.6))
        for i in range(4): z = -1.4 + i * 2.2; q = r.tilt(b, bone, (6.3, 21.6, z), (0, 0, 10), (-0.5, -5.0, -0.6), (1.2, 5.2, 1.2)); r.tilt(q, bone, (6.3, 16.8, z), (0, 0, 34), (-0.5, -4.0 + 0.6 * (i == 2), -0.55), (1.1, 4.2 - 0.6 * (i == 2), 1.1))
    [r.tilt(b, hide_, (s * 7.4, 18.4, -8.0), (0, 0, s * -6), (-1.2, -5.2, -3.8), (2.2, 9.6, 7.6)) for s in (1, -1)]; [r.tilt(b, hide_, (s * 6.4, 16.4, 9.8), (0, 0, s * -5), (-1.0, -4.4, -3.0), (1.8, 8.0, 6.0)) for s in (1, -1)]
    t = r.tilt(b, hide_, (0, 21.0, 13.0), (38, 0, 0), (-0.8, -5.0, -0.7), (1.6, 5.2, 1.4), name='tail'); r.c(t, mane_, (0, 15.6, 13.0), (2.4, 3.0, 2.0))
    # its mane: blades of bristle from the brow to the middle of the back
    m = r.bone('mane', b, (0, 31, -7))
    for i in range(10):
        z = -14.0 + i * 2.1; L = (3.0, 4.6, 5.6, 6.0, 5.8, 5.2, 4.4, 3.6, 2.8, 2.0)[i]; yy = 23.8 + (1.6 if 0 < i < 6 else 0) - 0.3 * max(0, i - 5)
        if dead and i in (3, 6, 7): continue
        k = r.tilt(m, mane_, (0, yy, z), (-26 - 3 * i, 0, 0), (-0.8, -0.8, -1.3), (1.6, L * 0.55 + 0.8, 2.6)); r.tilt(k, mane_, (0, yy + L * 0.55, z), (-16, 0, 0), (-0.45, -0.2, -0.9), (0.9, L * 0.55, 1.8))
        if i in (1, 3, 5): [r.tilt(m, mane_, (s * 1.3, yy - 0.2, z + 0.8), (-34 - 3 * i, 0, s * 26), (-0.5, -0.8, -1.0), (1.0, L * 0.5 + 0.8, 2.0)) for s in (1, -1)]
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 4.0; L = r.bone(f'{side}_front_leg', None, (x, 14, -8.5)); r.c(L, hide_, (x, 11.2, -8.5), (6.2, 7.0, 6.8)); r.c(L, hide_, (x, 6.2, -8.4), (4.8, 5.0, 5.2)); r.c(L, plate if not dead else bone, (x, 7.6, -11.0), (3.4, 2.4, 0.9)); r.c(L, mane_, (x, 3.2, -8.4), (5.4, 2.4, 5.8)); hoof(r, L, x, hoof_, w=5.4, z=-8.6)
        x = s * 5.0; L = r.bone(f'{side}_hind_leg', None, (x, 11, 10)); r.c(L, hide_, (x, 9.0, 9.8), (5.4, 5.4, 6.2)); bare = dead and s < 0
        if bare: r.c(L, bone, (x, 4.6, 10.6), (1.8, 5.0, 1.9)); r.c(L, bone, (x, 6.6, 10.4), (2.6, 1.6, 2.6)); r.c(L, bone, (x, 2.2, 10.5), (2.4, 1.2, 2.4))
        else: r.c(L, hide_, (x, 4.8, 10.6), (3.8, 4.6, 4.2)); r.c(L, mane_, (x, 2.8, 10.4), (4.4, 2.0, 4.8))
        hoof(r, L, x, hoof_, w=4.4, z=10.0)
    return r


def hog_baby(name, dead=False):
    """round, with ears that are too large for it, and the first two points of its tusks"""
    r = Fine(name, 4); hide_ = skin(HIDE_, 221, 0.6, rough=0.1) if not dead else rotten(DEAD, ROT, 221, low=6.0); pale = skin(PALE_, 222, 0.62, rough=0.08) if not dead else skin(ROT, 222, 0.62); pink = skin(SNOUT, 223, 0.6) if not dead else skin(DEAD, 223, 0.66); mane_ = charred(MANE if not dead else ROTMANE, seed=224, base=0.56, grain=(0.6, 5, 0.6)); tusk = ivory(225, dark=-0.05); void = plain('100808'); hoof_ = charred(HOOF, seed=228, base=0.45); stripe = skin(PALE_ if not dead else DEAD, 229, 0.7, rough=0.08)
    h = r.bone('head', None, (0, 11, -7), (50, 0, 0)); r.c(h, hide_, (0, 11.4, -9.0), (9.8, 5.0, 6.6)); r.c(h, hide_, (0, 11.2, -13.4), (8.0, 4.2, 4.0)); r.c(h, pink, (0, 11.2, -16.6), (5.2, 3.8, 1.9)); r.c(h, hide_, (0, 11.3, -15.4), (5.8, 3.6, 1.8)); [r.c(h, void, (s * 1.3, 11.4, -17.55), (0.9, 1.4, 0.2)) for s in (1, -1)]; r.c(h, pale, (0, 9.0, -12.2), (6.4, 1.2, 7.2))
    for s, side in ((-1, 'right'), (1, 'left')):
        # the eyes look up from below its brow
        r.c(h, void, (s * 2.7, 13.45, -13.4), (2.0, 0.5, 2.2)); r.c(h, plain('f6eccf'), (s * 3.1, 13.6, -13.4), (0.9, 0.4, 1.8)); r.c(h, plain('ffffff'), (s * 2.3, 13.65, -12.8), (0.6, 0.4, 0.6)); r.c(h, hide_, (s * 2.7, 13.5, -11.9), (2.8, 0.9, 0.9)); r.c(h, void, (s * 4.0, 12.6, -13.4), (0.4, 1.6, 2.2)); r.c(h, plain('f6eccf'), (s * 4.12, 12.5, -13.4), (0.4, 1.0, 1.6))
        r.tilt(h, tusk, (s * 3.0, 9.6, -16.0), (0, 0, s * -28), (-0.6, -0.4, -0.6), (1.2, 2.2, 1.2)); r.tilt(h, tusk, (s * 3.8, 11.1, -16.0), (0, 0, s * -6), (-0.4, -0.2, -0.4), (0.8, 1.5, 0.8))
        e = r.bone(f'{side}_ear', h, (s * 5, 12, -8.5), (0, 0, s * 50)); r.box(e, hide_, (4.6 if s > 0 else -8.8, 11.4, -10.6), (4.2, 1.2, 4.2)); r.box(e, pink, (5.0 if s > 0 else -8.4, 11.3, -10.0), (3.4, 0.4, 2.8)); r.tilt(e, hide_, (s * 8.6, 12, -8.5), (0, 0, s * 28), (0 if s > 0 else -2.6, -0.5, -1.5), (2.6, 0.9, 3.0))
        for z, w in ((-4.5, 'front'), (4.5, 'hind')): x = s * 2.5; L = r.bone(f'{side}_{w}_leg', None, (x, 6, z)); r.c(L, hide_, (x, 4.6, z), (3.2, 3.4, 3.4)); r.c(L, mane_, (x, 2.5, z), (2.8, 1.4, 3.0)); hoof(r, L, x, hoof_, w=2.9, z=z - 0.1)
    b = r.bone('body', None, (0, 0, 0)); r.c(b, hide_, (0, 10.2, -3.0), (8.4, 7.6, 7.6)); r.c(b, hide_, (0, 9.8, 3.4), (7.6, 7.0, 7.0)); r.c(b, pale, (0, 6.4, 0), (6.0, 1.2, 11.6)); r.tilt(b, hide_, (0, 12.0, 6.8), (40, 0, 0), (-0.5, -2.8, -0.5), (1.0, 3.0, 1.0)); r.c(b, mane_, (0, 9.9, 8.6), (1.4, 1.4, 1.4))
    # young boars wear stripes
    for s in (1, -1):
        for y, a in ((12.2, 1), (9.6, 0)): r.c(b, stripe, (s * 4.05, y, -2.8 - 0.6 * a), (0.5, 0.9, 5.0 + a)); r.c(b, stripe, (s * 3.65, y - 0.3, 3.4), (0.5, 0.9, 4.2 + a))
    for i in range(6): z = -7.0 + i * 1.8; L = (1.8, 2.8, 3.2, 2.8, 2.2, 1.6)[i]; r.tilt(b, mane_, (0, 13.6, z), (-30 - 5 * i, 0, 0), (-0.7, -0.4, -0.7), (1.4, L + 0.4, 1.4))
    return r


def hoglin(): return hog('hoglin')
def zoglin(): return hog('zoglin', dead=True)
def hoglin_baby(): return hog_baby('hoglin_baby')
def zoglin_baby(): return hog_baby('zoglin_baby', dead=True)


ALL = dict(piglin=piglin, piglin_brute=piglin_brute, piglin_baby=piglin_baby, hoglin=hoglin, zoglin=zoglin, hoglin_baby=hoglin_baby, zoglin_baby=zoglin_baby); TAGS = dict(zoglin=('eyes',))
if __name__ == '__main__': run(ALL, sys.argv[1:], TAGS)
