"""The bodies of the creatures of the Aether: python3 beings.py [name...]. Each one has the bones of its twin in the Nether, by the same names and in the same places, and is sculpted with the tools of
tools/legend_art, so the game walks it, arms it and lets it fall as the other one. They are no pets: a heaven is only another hard place."""
import math, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'legend_art'))
from nether_kit import *
import nether_pigs as pigs, skeletons as sk
from nether_pigs import ear, hoof

OUT = Path(__file__).resolve().parents[2] / 'aether/src/main/resources/assets/dragon_aether'
COAL = ramp('0c0e15 1b1f2a 303646 4c5467 727c92 a0aabd'); ASH = ramp('2c2f38 555a66 838a97 b0b6c0 d6dae0 f2f4f6'); MUZZLE = ramp('1e1c26 383440 5a5462 7e7884 a6a0a8 ccc6ca'); HORNS = ramp('17130f 382f27 655847 988a72 c6b999 ece3cb'); SCARS = ramp('3a2630 64424e 8e6470 b48c94')
SILVER = ramp('20262f 414b59 69778a 97a5b6 c3ced9 eaf0f5'); STEEL = ramp('12161e 252c38 3f4959 5f6b7d 8794a6 b8c3d0'); MIDNIGHT = ramp('080b16 111729 1d2743 2f3d63 465785 6679a8'); WINE = ramp('150a18 291330 42204c 603468 845088'); FLEECE = ramp('2e3440 58606e 868f9c b2bac4 d6dce2 f0f3f6'); PELT = ramp('0b0a0d 1a181d 2e2b32 48444d 68636e'); SOLE = ramp('08080b 16161c 2a2b34 454752 6a6d7a')
ROTTEN = ramp('151c1e 2c393a 4c5f5c 748a82 a0b4a6 cad6c6'); MOULDY = ramp('141d1a 25372f 3f5a4a 64866c 93b092'); BONES = ramp('343432 65645c 989688 c4c2b0 e4e2d2 f8f7ee'); COLD = ramp('0c3a5c 1f78b0 58b8e8 b4ecff f4feff'); GLACE = ramp('1b3f63 326a96 5698c2 8cc4e2 c4e8f6 f4fcff'); DEEPICE = ramp('0a1c3a 153660 25588e 4486bc 7cb6dc c0e4f4'); RIMED = ramp('4a5c74 75899f a2b3c5 cad6e2 e8eff5 ffffff')
SLEET = ramp('262c3a 454e60 6c778b 98a4b6 c4ced9 e8eef3'); GULL = ramp('2a2e36 4c525c 767d88 a4abb4 ced4da eef1f4'); QUILL = ramp('0d1220 1c2740 324468 56709a 8ea6c8 cfdcec'); LEG = ramp('14121a 2a2732 454250 696576 948fa2'); EYE_ = 'd6ecf6'


def cow_head(r, h, c, hide_, mask, snout, brow, horn_, teeth_, silver, lock, eye='10151e', white=EYE_, broken=1, big=1.0, scar=None, ring=True, dead=False, bone=None):
    """c: the middle of a head of eight by eight by eight. A long face that hangs forward from under a ridge of bone; broken: the side whose horn has been lost in a fight"""
    x, y, z = c; void = plain(VOID); own = lambda s: bone if dead and s > 0 else hide_; face = lambda s: bone if dead and s > 0 else mask
    r.c(h, hide_, (x, y + 0.7, z + 0.7), (8.4, 6.0, 7.0)); r.c(h, hide_, (x, y + 3.9, z + 0.9), (7.0, 0.7, 5.6)); r.c(h, hide_, (x, y - 2.6, z + 1.6), (6.8, 2.0, 5.0)); r.c(h, void, (x, y + 0.3, z - 2.9), (7.8, 2.0, 0.5))
    # the poll: a boss of bone between the horns, with a matted lock that hangs over the brow
    r.c(h, horn_, (x, y + 4.4, z - 0.6), (6.4, 1.5, 3.0)); [r.tilt(h, lock, (x + q, y + 5.0, z - 2.2), (-14, 0, a), (-w / 2, -L, -0.7), (w, L, 1.2)) for q, a, L, w in ((-1.6, -8, 2.6, 1.7), (0.3, 3, 3.5, 1.9), (1.9, 11, 2.2, 1.4))]; r.c(h, lock, (x, y + 5.1, z - 0.6), (4.6, 0.8, 3.4))
    for s in (1, -1):
        # brows like a shelf, eyes far below them, cheekbones that stand out
        w = r.tilt(h, brow if not (dead and s > 0) else bone, (x + s * 0.4, y + 1.4, z - 3.2), (20, s * -8, s * -19), (0 if s > 0 else -4.4, -0.5, -1.0), (4.4, 1.7, 2.2))
        if dead and s > 0: r.c(h, void, (x + s * 2.5, y + 0.2, z - 3.1), (2.6, 2.1, 0.5)); r.c(h, ember(COLD, base=0.8), (x + s * 2.4, y + 0.2, z - 3.3), (0.9, 0.8, 0.3), tag='eyes')
        else: r.c(h, plain(white), (x + s * 2.5, y - 0.1, z - 3.25), (1.8, 0.8, 0.36)); r.c(h, plain(eye), (x + s * 2.15, y - 0.1, z - 3.35), (0.6, 0.8, 0.36))
        r.tilt(h, own(s), (x + s * 3.6, y - 1.5, z - 2.2), (0, s * 14, s * 12), (-0.9, -1.9, -1.4), (1.7, 3.0, 3.0)); r.c(h, own(s), (x + s * 4.2, y - 0.4, z + 1.2), (0.7, 3.4, 3.8))
        # horns: out, forward and up; the broken one ends in a cap of silver
        n = 4 if s != broken else 2; parent, at = h, np.array((x + s * 2.9, y + 4.2, z - 0.4)); k = big
        for i, (L, wd, lean, fwd) in enumerate(((2.8, 2.3, 80, 0), (2.8, 1.9, -26, -14), (2.6, 1.4, -32, -10), (2.3, 0.8, -22, 4))[:n]): parent = r.tilt(parent, horn_, tuple(at), (fwd, 0, s * lean), (-wd * k / 2, -0.5, -wd * k / 2), (wd * k, L * k + 0.5, wd * k), name=f'horn{s}_{i}'); at = at + (0, L * k, 0)
        if s == broken: r.c(parent, silver if not dead else horn_, (at[0], at[1] - 0.5, at[2]), (2.1 * k, 1.1, 2.1 * k)); r.tilt(parent, horn_, tuple(at), (0, 0, s * 12), (-0.5 * k, -0.2, -0.6 * k), (0.9 * k, 0.8, 1.0 * k))
        if scar and s < 0: r.tilt(w, scar, (x - 2.7, y + 1.7, z - 3.4), (0, 0, -8), (-0.3, -0.7, -0.95), (0.6, 1.9, 2.3)); r.tilt(h, scar, (x - 3.5, y - 1.2, z - 3.9), (0, 0, -16), (-0.25, -1.7, -0.1), (0.5, 2.8, 0.4))
    # the long bone of the nose, with a dent in it, and a heavy muzzle
    r.tilt(h, mask if not dead else bone, (x, y + 1.7, z - 3.0), (34, 0, 0), (-1.15, -4.6, -1.7), (2.3, 5.4, 3.0)); r.tilt(h, mask if not dead else bone, (x, y - 0.6, z - 4.3), (34, 0, 0), (-1.55, -2.0, -0.9), (3.1, 2.2, 2.4))
    for s in (1, -1): r.c(h, snout if not (dead and s > 0) else bone, (x + s * 1.35, y - 2.35, z - 5.3), (2.7, 2.9, 3.4)); r.tilt(h, void, (x + s * 1.55, y - 1.8, z - 7.05), (0, 0, s * -24), (-0.65, -0.55, -0.12), (1.3, 1.1, 0.3)); r.tilt(h, brow, (x + s * 1.5, y - 1.0, z - 6.4), (10, 0, s * -16), (-1.3, -0.35, -0.8), (2.6, 0.7, 1.5))
    if ring: r.c(h, silver, (x, y - 2.5, z - 7.3), (0.7, 0.6, 0.6)); [r.c(h, silver, (x + s * 1.0, y - 3.4, z - 7.3), (0.55, 1.9, 0.55)) for s in (1, -1)]; r.c(h, silver, (x, y - 4.4, z - 7.3), (2.3, 0.6, 0.6))
    # the mouth never closes over its teeth: long ones below, worn ones above
    r.c(h, void, (x, y - 3.8, z - 3.4), (4.6, 1.0, 6.0)); teeth(r, h, teeth_, x, y - 3.6, z - 6.7, 4, 0.8, 1.1, 0.8, pick=lambda i: (1.0, 0.5, 0.8, 1.2)[i])
    j = r.bone('jaw', h, (x, y - 3.4, z + 1.6)); r.c(j, own(-1), (x, y - 4.6, z - 1.8), (4.8, 1.3, 6.6)); r.c(j, snout, (x, y - 4.7, z - 5.4), (4.4, 1.6, 2.2)); teeth(r, j, teeth_, x, y - 4.2, z - 6.5, 5, 0.7, 0.85, 1.1, down=False, pick=lambda i: (1.5, 0.8, 1.0, 0.6, 1.4)[i]); r.tilt(j, lock, (x, y - 5.3, z - 4.6), (24, 0, 0), (-0.9, -2.2, -0.5), (1.8, 2.4, 1.0))
    if dead: [r.c(j, teeth_, (x + 2.3, y - 4.0, z - 4.2 + 1.2 * i), (0.4, 1.0, 0.7)) for i in range(3)]


def fist(r, A, s, x, mat, nail, y=12.0, w=3.5):
    """three thick fingers that end in hoof"""
    r.c(A, mat, (x, y + 1.9, 0), (w, 2.4, w + 0.2))
    for i in range(3): r.box(A, mat, (x - 0.55 + s * 0.4, y + 0.1 + 0.2 * (i == 1), -1.7 + i * 1.2), (1.3, 1.5, 1.05)); r.box(A, nail, (x - 0.55 + s * 0.45, y - 0.6 + 0.2 * (i == 1), -1.65 + i * 1.2), (1.2, 1.1, 0.95))
    r.box(A, mat, (x - 0.9 - s * 1.0, y + 0.6, -2.3), (1.2, 1.7, 1.2)); r.box(A, nail, (x - 0.85 - s * 1.0, y + 0.1, -2.25), (1.1, 0.8, 1.1))


def cowman(name, brute=False):
    """a bull that walks upright; what the piglins are to gold, these are to silver, and as little to be trusted"""
    r = Fine(name, 4); hide_ = skin(COAL if not brute else ramp('0b0a0d 1c1a20 322e37 504a56 76707e a49eac'), 21, 0.5, spots=0.1); mask = skin(ASH, 22, 0.5, rough=0.2, fold=0.05); snout = skin(MUZZLE, 23, 0.44, fold=0.06); brow = skin(COAL, 24, 0.4); horn_ = charred(HORNS, seed=25, base=0.56, rough=0.26); teeth_ = ivory(26, dark=0.12); silver = metal(SILVER, 27, 0.52); lock = charred(PELT, seed=28, base=0.44, grain=(0.6, 5, 0.6)); belt = leather(29, 0.36, PELT); coat = cloth(MIDNIGHT if not brute else WINE, 30); nail = charred(SOLE, seed=31, base=0.42); steel = metal(STEEL, 32, 0.46)
    h = r.bone('head', None, (0, 24, 0)); r.bone('hat', h, (0, 24, 0)); cow_head(r, h, (0, 28, 0), hide_, mask, snout, brow, horn_, teeth_, silver, lock, eye='0c1018' if not brute else '8c1410', white=EYE_ if not brute else 'f0dcc8', broken=1 if not brute else -1, big=1.0 if not brute else 1.3, scar=skin(SCARS, 33, 0.6))
    for s, side in ((-1, 'right'), (1, 'left')): e = r.bone(f'{side}_ear', h, (s * 4.5, 30, 0), (0, 0, s * -30)); q = r.bone(f'{side}_ear_out', e, (s * 4.5, 30, 0), (0, 0, s * 26)); ear(r, q, s, (s * 4.2, 30.2, 0.6), hide_, snout, long=4.8, wide=2.8, ring=(silver, (0.2,)) if s < 0 else None, notch=s > 0)
    b = r.bone('body', None, (0, 24, 0)); r.bone('jacket', b, (0, 24, 0))
    # the neck of a bull: the shoulders are higher than they should be
    r.c(b, hide_, (0, 21.0, 0), (8.0, 5.8, 4.8)); r.c(b, hide_, (0, 16.0, 0), (6.8, 5.0, 4.2)); r.c(b, hide_, (0, 23.8, 1.0), (7.0, 1.9, 5.0)); r.c(b, lock, (0, 24.3, 2.4), (4.6, 2.2, 3.0))
    [r.tilt(b, hide_, (s * 2.0, 21.2, -2.4), (6, s * -8, 0), (-1.9, -1.6, -0.5), (3.8, 3.1, 1.0)) for s in (1, -1)]
    r.c(b, belt, (0, 13.3, 0), (8.3, 1.7, 5.0)); r.c(b, silver, (0, 13.3, -2.8), (2.4, 2.2, 0.6)); r.c(b, plain(VOID), (0, 13.3, -3.08), (1.1, 1.0, 0.2)); r.tilt(b, cloth(MIDNIGHT if not brute else WINE, 40, torn=2.4), (0, 12.7, -2.5), (4, 0, 0), (-1.9, -6.8, 0), (3.8, 6.8, 0), name='apron'); r.tilt(b, cloth(MIDNIGHT if not brute else WINE, 41, torn=2.8), (0, 12.7, 2.6), (-5, 0, 0), (-3, -7.4, 0), (6, 7.4, 0), name='tail')
    if not brute:
        # a coat that has seen winters and a mantle of pelt
        r.c(b, coat, (0, 18.6, 2.6), (8.7, 10.0, 0.7)); [r.c(b, coat, (s * 4.3, 18.6, 0.3), (0.6, 10.0, 4.9)) for s in (1, -1)]; [r.tilt(b, coat, (s * 3.4, 23.6, -2.6), (3, 0, s * 4), (-1.2, -9.8, -0.3), (2.4, 9.8, 0.7), name=f'lapel{s}') for s in (1, -1)]; [r.tilt(b, silver, (s * 3.4 - s * 1.1, 23.6, -2.8), (3, 0, s * 4), (-0.22, -9.8, -0.2), (0.44, 9.8, 0.7)) for s in (1, -1)]
        r.c(b, charred(FLEECE, seed=43, base=0.4, grain=(0.8, 3, 0.8)), (0, 23.4, 2.4), (10.0, 2.4, 2.8)); [r.tilt(b, charred(FLEECE, seed=44, base=0.36, grain=(0.8, 3, 0.8)), (s * 4.2, 24.4, -0.2), (0, 0, s * -16), (-1.4, -2.0, -2.8), (2.8, 2.2, 5.8)) for s in (1, -1)]
        q = r.tilt(b, belt, (3.7, 13.2, -1.4), (0, 0, 8), (-0.2, -5.2, -0.5), (0.9, 5.0, 1.4), name='knife'); r.c(q, silver, (4.0, 13.2, -0.7), (1.0, 0.7, 1.8)); r.c(q, horn_, (4.0, 14.4, -0.7), (0.8, 1.9, 0.9))
    else:
        # chains and plates: it guards what the others only want
        for s in (1, -1): r.tilt(b, belt, (0, 19.0, -3.05), (0, 0, s * 40), (-5.3, -0.7, -0.15), (10.6, 1.4, 0.4)); r.tilt(b, belt, (0, 19.0, 2.5), (0, 0, s * 40), (-5.3, -0.7, -0.2), (10.6, 1.4, 0.4))
        r.tilt(b, steel, (0, 19.0, -3.4), (0, 0, 45), (-1.5, -1.5, -0.2), (3.0, 3.0, 0.6)); r.tilt(b, silver, (0, 19.0, -3.8), (0, 0, 45), (-0.7, -0.7, -0.1), (1.4, 1.4, 0.3)); r.c(b, steel, (0, 14.9, 0), (8.6, 1.0, 5.3)); [r.tilt(b, skin(SCARS, 45, 0.55), (sx, sy, -3.0), (0, 0, a), (-0.25, -1.5, -0.1), (0.5, 3.0, 0.4)) for sx, sy, a in ((2.6, 17.4, 30), (3.2, 17.0, 24), (-2.8, 22.0, -40))]
        for i in range(4): r.tilt(b, steel, (-3.4 + i * 1.1, 12.6 - 0.35 * (i in (1, 2)), -2.9), (0, 0, 45 * (i % 2)), (-0.45, -0.7, -0.2), (0.9, 1.3, 0.4))
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 6.0; A = r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.bone(f'{side}_sleeve', A, (s * 5, 22, 0)); r.c(A, hide_, (x, 21.8, 0), (4.0, 4.4, 4.2)); r.c(A, hide_, (x, 18.4, 0), (3.5, 3.4, 3.7)); r.c(A, hide_, (x, 15.6, 0), (3.7, 3.4, 3.9)); fist(r, A, s, x, hide_, nail)
        r.c(A, belt, (x, 15.5, 0), (4.1, 3.0, 4.3)); r.c(A, silver if s > 0 or brute else steel, (x, 14.0, 0), (4.3, 0.7, 4.5)); r.c(A, steel, (x, 17.0, 0), (4.3, 0.6, 4.5))
        if not brute: r.tilt(A, coat, (x, 23.6, 0), (0, 0, s * -7), (-2.25, -3.6, -2.35), (4.5, 3.9, 4.7)); r.c(A, cloth(MIDNIGHT, 46, torn=1.2), (x, 19.4, 0), (4.3, 1.8, 4.5))
        elif s > 0:
            # the shoulder with the iron: plates one under the other, and spikes on the first
            for i in range(3): r.tilt(A, steel, (x + 0.3, 24.2 - i * 1.7, 0), (0, 0, -16 - 8 * i), (-2.0, -0.8, -2.6 + 0.1 * i), (4.5, 1.6, 5.2 - 0.2 * i))
            for z in (-1.4, 1.4): r.horn(A, horn_, (x + 1.0, 24.6, z), [(78, 30, 0), (18, 0, 0)], [1.9, 1.7], [1.2, 0.7], f'pike{z}_')
        else: r.c(A, steel, (x, 19.2, 0), (4.0, 1.2, 4.2)); [r.c(A, steel, (x - 2.1, 19.2 - 0.9 * i, 0.3 * i), (0.5, 0.7, 0.9)) for i in range(1, 4)]
        x = s * 1.9; L = r.bone(f'{side}_leg', None, (x, 12, 0)); r.bone(f'{side}_pants', L, (x, 12, 0)); r.c(L, belt, (x, 9.6, 0), (3.9, 5.0, 4.3)); r.c(L, hide_, (x, 6.6, 0.2), (3.2, 2.4, 3.6)); r.c(L, steel, (x, 7.0, -1.9), (2.6, 2.2, 0.6)); r.c(L, hide_, (x, 3.7, 0.5), (2.7, 4.2, 2.9)); r.c(L, belt, (x, 4.4, 0.5), (3.1, 1.8, 3.3)); r.c(L, lock, (x, 2.3, 0.2), (3.5, 1.2, 3.8)); hoof(r, L, x, nail, w=3.7)
    return r


def cowling(): return cowman('cowling')
def cowling_brute(): return cowman('cowling_brute', brute=True)


def cowling_baby():
    """small, and nothing about it is sweet: the brow of the old ones, two points of horn, and a stare"""
    r = Fine('cowling_baby', 4); hide_ = skin(COAL, 121, 0.54, rough=0.12); mask = skin(ASH, 122, 0.52, rough=0.14); snout = skin(MUZZLE, 123, 0.48, rough=0.1); silver = metal(SILVER, 124, 0.54); void = plain(VOID); coat = cloth(MIDNIGHT, 125); belt = leather(126, 0.4, PELT); nail = charred(SOLE, seed=128, base=0.45); horn_ = charred(HORNS, seed=129, base=0.6); lock = charred(PELT, seed=130, base=0.46); h = r.bone('head', None, (0, 9, 0)); r.bone('hat', h, (0, 9, 0))
    r.c(h, hide_, (0, 12.2, 0.2), (8.2, 5.6, 6.6)); r.c(h, hide_, (0, 15.1, 0.3), (6.8, 0.6, 5.2)); r.c(h, hide_, (0, 9.4, 0.2), (6.4, 0.9, 5.2)); r.tilt(h, mask, (0, 13.0, -3.0), (24, 0, 0), (-1.3, -3.0, -0.8), (2.6, 3.4, 1.4))
    for s in (1, -1):
        r.c(h, void, (s * 2.5, 12.2, -3.2), (2.3, 1.5, 0.3)); r.c(h, plain(EYE_), (s * 2.45, 12.1, -3.32), (1.5, 0.9, 0.3)); r.c(h, plain('0c1018'), (s * 2.2, 12.1, -3.42), (0.55, 0.9, 0.3)); r.tilt(h, skin(COAL, 131, 0.4), (s * 0.5, 13.2, -3.3), (14, 0, s * -15), (0 if s > 0 else -3.6, -0.3, -0.7), (3.6, 1.2, 1.4)); r.tilt(h, horn_, (s * 2.8, 14.8, -0.4), (0, 0, s * 42), (-0.75, -0.4, -0.75), (1.5, 1.8, 1.5)); q = r.tilt(h, horn_, (s * 3.8, 15.9, -0.4), (0, 0, s * 14), (-0.45, -0.3, -0.45), (0.9, 1.5, 0.9))
    r.c(h, snout, (0, 10.5, -4.1), (4.0, 2.4, 1.9)); [r.tilt(h, void, (s * 1.0, 10.9, -5.1), (0, 0, s * -20), (-0.4, -0.4, -0.08), (0.8, 0.8, 0.2)) for s in (1, -1)]; r.c(h, void, (0, 9.25, -3.9), (3.0, 0.45, 1.6)); teeth(r, h, ivory(132, dark=0.1), 0, 9.0, -4.9, 3, 0.5, 0.9, 0.6, down=False); [r.tilt(h, lock, (x, 15.5, -2.4), (-12, 0, a), (-0.7, -1.9, -0.5), (1.4, 2.0, 0.9)) for x, a in ((-0.8, -8), (0.9, 10))]
    for s, side in ((-1, 'right'), (1, 'left')):
        e = r.bone(f'{side}_ear', h, (s * 4.2, 13, 0)); e = r.bone(f'{side}_ear_r1', e, (s * 4.2, 13.4, 0), (0, 0, s * 62)); r.box(e, hide_, (s * 4.2 - 0.45, 9.6, -1.2), (0.9, 3.9, 2.4)); r.box(e, snout, (s * 4.2 - s * 0.42 - 0.15, 9.9, -0.8), (0.3, 3.0, 1.6))
        x = s * 4.0; A = r.bone(f'{side}_arm', None, (x, 9, 0)); r.c(A, coat, (x, 8.0, 0), (2.4, 2.4, 3.2)); r.c(A, hide_, (x, 6.0, 0), (1.9, 2.4, 2.7)); r.c(A, nail, (x, 4.4, 0), (2.1, 1.0, 2.7)); r.c(A, silver, (x, 5.3, 0), (2.2, 0.4, 3.0)) if s < 0 else None
        x = s * 1.5; L = r.bone(f'{side}_leg', None, (x, 4, 0)); r.c(L, belt, (x, 3.1, 0), (2.8, 1.9, 2.9)); r.c(L, hide_, (x, 1.8, 0.1), (2.2, 1.6, 2.3)); hoof(r, L, x, nail, w=2.7, z=-0.1)
    b = r.bone('body', None, (0, 6, -0.5)); r.c(b, hide_, (0, 6.5, 0), (5.6, 5.0, 3.1)); r.c(b, coat, (0, 6.6, 1.5), (6.2, 4.8, 0.5)); [r.c(b, coat, (s * 2.9, 6.6, 0), (0.6, 4.8, 3.3)) for s in (1, -1)]; [r.c(b, coat, (s * 2.3, 6.8, -1.75), (1.6, 4.4, 0.5)) for s in (1, -1)]; r.c(b, charred(FLEECE, seed=133, base=0.38), (0, 8.7, 0.8), (6.8, 1.2, 3.2)); r.c(b, belt, (0, 4.3, 0), (6.3, 1.0, 3.7)); r.c(b, silver, (0, 4.3, -1.95), (1.3, 1.2, 0.4))
    return r


# ---- what the warmth leaves of them

def zombified_cowling():
    """one half of it still remembers what it was"""
    r = Fine('zombified_cowling', 4); hide_ = skin(ROTTEN, 51, 0.46, spots=0.2, rough=0.24); mask = skin(ASH, 52, 0.42, rough=0.26, spots=0.2); snout = skin(ROTTEN, 53, 0.38); brow = skin(ROTTEN, 54, 0.34); horn_ = charred(HORNS, seed=55, base=0.46, rough=0.34); bone = charred(BONES, seed=56, base=0.56, rough=0.24); thin = charred(BONES, seed=57, base=0.48, rough=0.24); teeth_ = ivory(58, dark=0.16); silver = metal(SILVER, 59, 0.4, scratch=0.3); lock = charred(MOULDY, seed=60, base=0.34, grain=(0.6, 5, 0.6)); belt = leather(61, 0.3, PELT); rag = lambda s, **k: cloth(ramp('0b1018 161f2c 273446 3c4c60 566a80'), 62 + s, **k); nail = charred(SOLE, seed=63, base=0.4); void = plain(VOID)
    h = r.bone('head', None, (0, 24, 0)); r.bone('hat', h, (0, 24, 0)); cow_head(r, h, (0, 28, 0), hide_, mask, snout, brow, horn_, teeth_, silver, lock, white='c8d6c4', broken=1, dead=True, bone=bone)
    e = r.bone('right_ear', h, (-4.5, 30, 0), (0, 0, 30)); q = r.bone('right_ear_out', e, (-4.5, 30, 0), (0, 0, -20)); ear(r, q, -1, (-4.2, 30.2, 0.6), hide_, snout, long=4.8, wide=2.8, notch=True); e = r.bone('left_ear', h, (4.5, 30, 0), (0, 0, -30)); r.c(e, cloth(MOULDY, 64, torn=1.0), (4.7, 29.2, 0.6), (0.7, 2.0, 2.2))
    B = r.bone('body', None, (0, 24, 0)); r.bone('jacket', B, (0, 24, 0)); r.c(B, hide_, (-0.8, 21.0, 0), (6.2, 5.8, 4.6)); r.c(B, hide_, (-0.4, 16.0, 0), (6.2, 5.0, 4.0)); r.c(B, hide_, (0, 23.8, 0.9), (6.6, 1.7, 4.6)); r.c(B, void, (2.8, 19.8, -0.2), (2.4, 6.0, 3.6)); r.c(B, lock, (0, 24.2, 2.3), (4.0, 1.8, 2.8))
    # its ribs are open on one side
    for i in range(4): r.tilt(B, thin, (2.6, 22.4 - i * 1.6, -2.2), (0, 0, -8), (-1.7, -0.44, -0.4), (3.4, 0.88, 0.8)); r.c(B, thin, (4.0, 22.1 - i * 1.6, 0), (0.75, 0.88, 3.8))
    r.c(B, belt, (0, 13.3, 0), (8.1, 1.6, 4.8)); r.c(B, silver, (0, 13.3, -2.7), (2.2, 2.0, 0.6)); r.c(B, rag(1), (0, 18.6, 2.5), (8.2, 9.6, 0.7)); r.tilt(B, rag(2, torn=3.0), (-3.0, 23.8, -2.5), (3, 0, 2), (-1.4, -9.0, -0.25), (2.8, 9.0, 0.6)); r.tilt(B, rag(3, torn=3.0), (0, 12.8, -2.45), (3, 0, 0), (-1.9, -7.2, 0), (3.8, 7.2, 0), name='sway0'); r.tilt(B, rag(4, torn=3.0), (0, 12.8, 2.45), (-4, 0, 0), (-3.2, -7.0, 0), (6.4, 7.0, 0), name='sway2')
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 6.0; A = r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.bone(f'{side}_sleeve', A, (s * 5, 22, 0)); r.c(A, hide_, (x, 21.8, 0), (3.8, 4.4, 4.0))
        if s > 0: r.c(A, bone, (x, 17.4, 0), (1.7, 5.0, 1.7)); r.c(A, bone, (x, 19.8, 0), (2.4, 1.2, 2.4)); r.c(A, hide_, (x, 14.9, 0), (3.0, 1.8, 3.2)); r.c(A, rag(5, torn=1.6), (x, 21.6, 0), (4.2, 4.6, 4.4))
        else: r.c(A, hide_, (x, 18.4, 0), (3.4, 3.4, 3.6)); r.c(A, hide_, (x, 15.6, 0), (3.5, 3.4, 3.7)); r.c(A, belt, (x, 15.5, 0), (3.9, 2.8, 4.1)); r.c(A, silver, (x, 14.0, 0), (4.1, 0.6, 4.3))
        fist(r, A, s, x, hide_ if s < 0 else thin, nail, w=3.3)
        x = s * 1.9; L = r.bone(f'{side}_leg', None, (x, 12, 0)); r.bone(f'{side}_pants', L, (x, 12, 0)); r.c(L, rag(7 + s, torn=1.4), (x, 9.2, 0), (3.8, 5.6, 4.2)); r.c(L, hide_, (x, 7.4, 0.1), (3.1, 3.6, 3.4)); r.c(L, hide_ if s < 0 else bone, (x, 3.9, 0.4), (2.6 if s < 0 else 1.7, 4.6, 2.8 if s < 0 else 1.8)); r.c(L, lock, (x, 2.2, 0.2), (3.3, 1.0, 3.6)); hoof(r, L, x, nail, w=3.6)
    return r


def zombified_cowling_baby():
    r = cowling_baby(); r.name = 'zombified_cowling_baby'; hide_ = skin(ROTTEN, 151, 0.5, spots=0.2, rough=0.22); rag = cloth(ramp('0b1018 161f2c 273446 3c4c60 566a80'), 152); bone = charred(BONES, seed=153, base=0.56)
    # the same small one, rotten: only the paint is another, one eye is gone and one horn
    for b in r.boxes: b['mat'] = REPAINT(b['mat'], hide_, rag, bone)
    r.c('head', bone, (2.6, 12.3, -3.28), (3.0, 2.2, 0.5)); r.c('head', plain(VOID), (2.5, 12.1, -3.5), (1.9, 1.5, 0.4)); r.c('head', ember(COLD, base=0.8), (2.4, 12.1, -3.65), (0.7, 0.7, 0.3), tag='eyes'); r.c('head', bone, (2.6, 10.3, -3.6), (2.6, 1.4, 1.6)); return r


def REPAINT(old, hide_, rag, bone):
    """what is hide becomes rotten hide, whatever was woven becomes a rag: the paints of the living one carry their colours with them"""
    cells = {k: v for k, v in zip(old.__code__.co_freevars, (c.cell_contents for c in old.__closure__ or ()))}; colours = cells.get('colours')
    if colours is None: return old
    same = lambda c: len(c) == len(colours) and np.allclose(c, colours); return hide_ if any(same(c) for c in (COAL, ASH, MUZZLE)) else rag if same(MIDNIGHT) else old


# =========================================================================================== cattle

def bull(name, dead=False):
    """the hill of shoulders of the hoglin, and in the place of tusks the horns of the oldest cattle there was, before anybody had a fence. It carries its head low"""
    r = Fine(name, 3); hide_ = skin(ramp('0d0e16 1c1f2e 30364c 4b536e 6f7894 9aa3ba'), 201, 0.46, spots=0.1) if not dead else pigs.rotten(ramp('1c2028 343a46 565e6c 7c8694 a4aeb8 ccd4da'), ROTTEN, 201); pale = skin(ASH, 202, 0.42) if not dead else skin(ROTTEN, 202, 0.5); snout = skin(MUZZLE, 203, 0.42); mane_ = charred(PELT if not dead else MOULDY, seed=204, base=0.42, grain=(0.7, 6, 0.7)); horn_ = charred(HORNS, seed=205, base=0.6, rough=0.28); frost = charred(GLACE, seed=206, base=0.56, rough=0.3); bone = charred(BONES, seed=207, base=0.56); void = plain(VOID); nail = charred(SOLE, seed=208, base=0.4); teeth_ = ivory(209, dark=0.14)
    h = r.bone('head', None, (0, 22, -12), (50, 0, 0))
    # in the numbers of the head its nose points to the front and its brow upwards
    r.c(h, hide_, (0, 21.9, -15.6), (12.4, 7.4, 8.8)); r.c(h, hide_, (0, 21.7, -22.0), (9.4, 6.4, 6.4)); r.c(h, pale, (0, 24.6, -22.6), (4.6, 1.4, 9.4)); r.c(h, hide_ if not dead else bone, (0, 21.2, -26.6), (8.0, 5.2, 4.6))
    r.c(h, snout, (0, 21.6, -29.6), (8.6, 5.0, 2.6)); [r.tilt(h, void, (s * 2.4, 22.6, -30.95), (0, 0, s * -22), (-1.0, -0.9, -0.1), (2.0, 1.8, 0.3)) for s in (1, -1)]; r.tilt(h, snout, (0, 24.3, -29.2), (-12, 0, 0), (-3.4, -0.4, -1.4), (6.8, 1.0, 2.8))
    # a plate of bone that has cracked in many fights, and a ridge over the eyes
    r.c(h, horn_, (0, 26.2, -14.6), (12.0, 2.0, 4.6)); r.c(h, mane_, (0, 27.2, -14.2), (7.2, 1.2, 4.8)); [r.tilt(h, mane_, (x, 27.0, -16.6), (0, a, 0), (-0.9, -0.5, -L), (1.8, 1.2, L)) for x, a, L in ((-1.3, 5, 3.8), (0.1, -2, 5.2), (1.5, -7, 3.4))]
    for s, side in ((-1, 'right'), (1, 'left')):
        bare = dead and s > 0; own = bone if bare else hide_; r.c(h, void, (s * 4.3, 25.2, -20.6), (2.6, 0.9, 2.8)); r.c(h, void, (s * 5.0, 24.2, -20.6), (0.8, 2.0, 2.8)); r.tilt(h, own, (s * 4.0, 25.8, -18.4), (-16, s * -18, s * -12), (-2.4, -1.0, -1.0), (4.8, 2.0, 2.0)); r.c(h, own, (s * 5.6, 21.4, -18.0), (1.8, 5.4, 5.6))
        if not bare: r.c(h, plain(EYE_ if not dead else 'c8d6c4'), (s * 4.3, 25.5, -20.7), (1.3, 0.5, 1.2)); r.c(h, plain('0c1018'), (s * 4.1, 25.62, -20.5), (0.6, 0.5, 0.9))
        else: r.c(h, ember(COLD, base=0.78), (s * 4.3, 25.5, -20.6), (1.3, 0.5, 1.3), tag='eyes'); r.c(h, bone, (s * 2.8, 21.6, -25.6), (3.4, 5.6, 7.6)); [r.c(h, teeth_, (s * 4.4, 18.9, -28.4 + 1.7 * i), (0.9, 1.7, 0.9)) for i in range(5)]
        e = r.bone(f'{side}_ear', h, (s * 6, 24, -15), (0, 0, s * 40)); r.box(e, hide_, (6.0 if s > 0 else -9.6, 23.4, -16.6), (3.6, 1.1, 3.0)); q = r.tilt(e, hide_, (s * 9.4, 23.9, -15.2), (0, 0, s * 26), (0 if s > 0 else -3.2, -0.5, -1.1), (3.2, 0.9, 2.2 if s > 0 else 1.4), name=f'{side}_ear_tip')
        # the horns: out to the sides, then forward, and up at the end, with old ice at their points. One of them has lost its own
        t = r.bone(f'{side}_horn', h, (s * 7, 20, -24)); parent, at = t, np.array((s * 5.4, 26.4, -14.8))
        for i, (L, w, lean, fwd, mt) in enumerate(((4.2, 3.4, 82, 0, horn_), (4.2, 2.9, 6, -34, horn_), (4.0, 2.3, -14, -34, horn_), (3.6, 1.6, -24, -14, frost), (2.6, 0.9, -16, 10, frost))[:5 if not bare and not (s < 0 and not dead) else 5 if not dead else 2]): parent = r.tilt(parent, mt if not dead else horn_, tuple(at), (fwd, 0, s * lean), (-w / 2, -0.7, -w / 2), (w, L + 0.7, w), name=f'{side}_horn{i}'); at = at + (0, L, 0)
    j = r.bone('jaw', h, (0, 19.4, -13.5)); r.c(h, void, (0, 18.8, -21), (7.6, 0.8, 14)); r.tilt(j, pale if not dead else bone, (0, 18.6, -13.5), (-3, 0, 0), (-3.8, -1.7, -14.8), (7.6, 2.0, 15.2)); teeth(r, h, teeth_, 0, 19.0, -28.6, 5, 0.9, 1.5, 1.1); [r.box(j, teeth_, (s * 3.3 - 0.4, 18.2, -27.0 + i * 2.4), (0.8, 1.5, 1.0)) for s in (1, -1) for i in range(4)]
    if not dead: r.tilt(j, mane_, (0, 17.2, -20.5), (24, 0, 0), (-1.8, -4.2, -1.0), (3.6, 4.6, 2.2))
    b = r.bone('body', None, (0, 17, 0)); r.c(b, hide_, (0, 18.4, -7.0), (15.4, 14.4, 11.0)); r.c(b, hide_, (0, 26.4, -7.0), (11.0, 2.6, 9.4)); r.c(b, hide_, (0, 16.8, 9.6), (12.6, 10.4, 7.2)); r.c(b, pale, (0, 11.2, -0.6), (10.0, 2.4, 20)); r.tilt(b, hide_, (0, 13.0, -11.6), (18, 0, 0), (-1.6, -3.6, -1.6), (3.2, 5.0, 3.4))
    if not dead: r.c(b, hide_, (0, 17.0, 1.8), (13.8, 11.6, 9.6))
    else:
        r.c(b, hide_, (-2.6, 17.0, 1.8), (8.8, 11.6, 9.6)); r.c(b, void, (3.2, 17.4, 1.8), (5.0, 9.0, 9.4)); r.c(b, hide_, (3.4, 22.0, 1.8), (6.6, 1.6, 9.6))
        for i in range(4): z = -1.4 + i * 2.2; q = r.tilt(b, bone, (6.0, 21.6, z), (0, 0, 10), (-0.5, -5.0, -0.6), (1.2, 5.2, 1.2)); r.tilt(q, bone, (6.0, 16.8, z), (0, 0, 34), (-0.5, -4.0 + 0.6 * (i == 2), -0.55), (1.1, 4.2 - 0.6 * (i == 2), 1.1))
    [r.tilt(b, hide_, (s * 7.2, 18.4, -7.8), (0, 0, s * -6), (-1.2, -5.6, -4.0), (2.3, 10.4, 8.0)) for s in (1, -1)]; [r.tilt(b, hide_, (s * 6.0, 16.4, 9.8), (0, 0, s * -5), (-1.0, -4.2, -3.0), (1.8, 7.8, 6.0)) for s in (1, -1)]
    t = r.tilt(b, hide_, (0, 20.8, 13.0), (30, 0, 0), (-0.7, -6.4, -0.6), (1.4, 6.6, 1.2), name='tail'); r.c(t, mane_, (0, 13.4, 13.0), (2.2, 3.6, 1.8))
    # frozen locks down the hump, few and large
    m = r.bone('mane', b, (0, 31, -7))
    for i in range(6):
        if dead and i in (2, 4): continue
        z = -12.6 + i * 3.0; L = (3.2, 4.2, 4.4, 3.8, 3.0, 2.0)[i]; r.tilt(m, mane_, (0, 27.0 - 0.5 * max(0, i - 3) - (2.6 if i > 4 else 0), z), (-52 - 4 * i, 0, 0), (-1.3, -0.8, -1.2), (2.6, L + 0.8, 2.2))
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 4.0; L = r.bone(f'{side}_front_leg', None, (x, 14, -8.5)); r.c(L, hide_, (x, 11.2, -8.5), (6.0, 7.0, 6.8)); r.c(L, hide_, (x, 6.2, -8.4), (4.4, 5.2, 4.8)); r.c(L, pale if not dead else bone, (x, 7.4, -10.8), (3.0, 2.4, 0.9)); r.c(L, mane_, (x, 3.0, -8.4), (5.0, 2.2, 5.6)); hoof(r, L, x, nail, w=5.2, z=-8.6)
        x = s * 5.0; L = r.bone(f'{side}_hind_leg', None, (x, 11, 10)); r.c(L, hide_, (x, 9.0, 9.8), (5.2, 5.4, 6.2)); bare = dead and s < 0
        if bare: r.c(L, bone, (x, 4.6, 10.6), (1.8, 5.0, 1.9)); r.c(L, bone, (x, 6.6, 10.4), (2.6, 1.6, 2.6)); r.c(L, bone, (x, 2.2, 10.5), (2.4, 1.2, 2.4))
        else: r.c(L, hide_, (x, 4.8, 10.6), (3.6, 4.6, 4.0)); r.c(L, mane_, (x, 2.8, 10.4), (4.2, 1.8, 4.6))
        hoof(r, L, x, nail, w=4.4, z=10.0)
    return r


def bull_baby(name, dead=False):
    """a calf that nobody would pat: long legs, a wedge of a head, and a brow that it has from its father"""
    r = Fine(name, 4); hide_ = skin(ramp('0d0e16 1c1f2e 30364c 4b536e 6f7894 9aa3ba'), 221, 0.52, rough=0.12) if not dead else pigs.rotten(ramp('1c2028 343a46 565e6c 7c8694 a4aeb8 ccd4da'), ROTTEN, 221, low=6.0); pale = skin(ASH, 222, 0.46) if not dead else skin(ROTTEN, 222, 0.56); snout = skin(MUZZLE, 223, 0.46); mane_ = charred(PELT if not dead else MOULDY, seed=224, base=0.46, grain=(0.6, 5, 0.6)); horn_ = charred(HORNS, seed=225, base=0.6); void = plain(VOID); nail = charred(SOLE, seed=228, base=0.44); white = EYE_ if not dead else 'c8d6c4'
    h = r.bone('head', None, (0, 11, -7), (50, 0, 0)); r.c(h, hide_, (0, 11.4, -9.0), (8.8, 5.0, 6.6)); r.c(h, hide_, (0, 11.2, -13.4), (6.8, 4.2, 4.0)); r.c(h, snout, (0, 11.2, -16.4), (5.6, 3.6, 2.4)); [r.tilt(h, void, (s * 1.5, 11.9, -17.65), (0, 0, s * -20), (-0.6, -0.5, -0.1), (1.2, 1.0, 0.2)) for s in (1, -1)]; r.c(h, pale, (0, 13.4, -13.2), (3.0, 0.8, 5.6)); r.c(h, pale, (0, 9.0, -12.2), (5.6, 1.2, 7.2)); r.c(h, mane_, (0, 14.1, -8.8), (4.4, 1.0, 3.6))
    for s, side in ((-1, 'right'), (1, 'left')):
        r.c(h, void, (s * 2.8, 13.45, -12.9), (2.0, 0.5, 2.0)); r.c(h, plain(white), (s * 2.8, 13.6, -13.0), (1.0, 0.4, 1.0)); r.c(h, plain('0c1018'), (s * 2.6, 13.68, -12.9), (0.5, 0.4, 0.8)); r.tilt(h, hide_, (s * 2.7, 13.8, -11.4), (-12, s * -16, s * -8), (-1.6, -0.5, -0.6), (3.2, 1.1, 1.2)); r.c(h, void, (s * 3.5, 12.6, -13.2), (0.4, 1.4, 2.0))
        parent, at = h, np.array((s * 3.4, 13.8, -8.4))
        for i, (L, w, lean, fwd) in enumerate(((1.6, 1.5, 66, 0), (1.4, 1.0, -20, -26))): parent = r.tilt(parent, horn_, tuple(at), (fwd, 0, s * lean), (-w / 2, -0.4, -w / 2), (w, L + 0.4, w)); at = at + (0, L, 0)
        e = r.bone(f'{side}_ear', h, (s * 5, 12, -8.5), (0, 0, s * 50)); r.box(e, hide_, (4.2 if s > 0 else -7.4, 11.5, -9.6), (3.2, 0.9, 2.4)); r.tilt(e, hide_, (s * 7.2, 12, -8.5), (0, 0, s * 26), (0 if s > 0 else -2.0, -0.4, -0.8), (2.0, 0.7, 1.7))
        for z, w in ((-4.5, 'front'), (4.5, 'hind')): x = s * 2.5; L = r.bone(f'{side}_{w}_leg', None, (x, 6, z)); r.c(L, hide_, (x, 4.8, z), (2.9, 3.0, 3.2)); r.c(L, hide_, (x, 2.8, z), (2.1, 2.6, 2.3)); hoof(r, L, x, nail, w=2.7, z=z - 0.1)
    b = r.bone('body', None, (0, 0, 0)); r.c(b, hide_, (0, 10.4, -3.0), (7.8, 7.6, 7.6)); r.c(b, hide_, (0, 9.8, 3.4), (7.0, 6.6, 7.0)); r.c(b, pale, (0, 6.6, 0), (5.4, 1.0, 11.4)); q = r.tilt(b, hide_, (0, 12.0, 6.8), (30, 0, 0), (-0.45, -4.0, -0.45), (0.9, 4.2, 0.9)); r.c(q, mane_, (0, 7.6, 6.8), (1.3, 1.8, 1.3)); [r.tilt(b, mane_, (0, 13.9, -6.0 + i * 2.6), (-54 - 5 * i, 0, 0), (-0.9, -0.5, -0.8), (1.8, (2.4, 2.8, 2.0)[i] + 0.5, 1.5)) for i in range(3)]
    return r


def aurochs(): return bull('aurochs')
def zombified_aurochs(): return bull('zombified_aurochs', dead=True)
def aurochs_baby(): return bull_baby('aurochs_baby')
def zombified_aurochs_baby(): return bull_baby('zombified_aurochs_baby', dead=True)


# =========================================================================================== what has frozen
import contextlib, nether_fire as fire, slimes, nether_ghasts as ghasts

@contextlib.contextmanager
def cast(module, **colours):
    """the body of the twin, cast in other matter: its colours are exchanged while it is made"""
    old = {k: getattr(module, k) for k in colours}
    try: [setattr(module, k, v) for k, v in colours.items()]; yield
    finally: [setattr(module, k, v) for k, v in old.items()]


BREATH = ramp('0a2f5c 1c66a8 3ea4dc 8cdcf8 d0f6ff ffffff'); PLUME = ramp('12151e 2a303e 5c6472 9aa1ab cdd2d8 eef1f4'); BEAK = ramp('08080c 15151c 2a2a34 464650 6a6a76'); TRACK = ramp('0c0d14 191c28 2c3142 454c62 646d88'); SKYHIDE = ramp('0b1020 182038 2a3658 42527c 6478a4 93a8cc')


def shaft(f):
    """the shaft of a spear of ice, and it shines where it nears the blade"""
    g = grown(f); t = 0.46 + 0.3 * (1 - g) + 0.2 * (0.5 - (2 * f.u - 1) ** 2) + 0.12 * (noise(f.p, (0.9, 2.4, 0.9), 17) - 0.5); rgb, a, _ = tone(f, t, GLACE, ao=0.05); return rgb, a, (rgb, 150 * smooth(0.6, 0.05, g))


def ice_blaze():
    """the mask of the blaze, forged of a glacier, and the fire behind it has frozen in the middle of a flame"""
    with cast(fire, GOLD=GLACE, BRASS=DEEPICE, FIRE=BREATH): r = fire.blaze()
    r.name = 'ice_blaze'
    for b in r.boxes:
        if b['mat'] is fire.rod: b['mat'] = shaft
        q = dict(zip(b['mat'].__code__.co_freevars, (c.cell_contents for c in b['mat'].__closure__ or ()))); c = q.get('colours')
        if c is not None and len(c) == len(FIRE) and np.allclose(c, FIRE): b['mat'] = heat(BREATH, q['t0'], q['t1'], q['seed'], q['axis'], q['rough'], q['shine'])
    # icicles grow from its chin
    ice = charred(GLACE, seed=71, base=0.62, rough=0.2); [r.tilt('jaw', ice, (x, 19.6, -2.6), (4, 0, a), (-0.4, -L, -0.4), (0.8, L, 0.8)) for x, a, L in ((-1.9, -4, 2.6), (-0.2, 0, 3.6), (1.7, 5, 2.2))]
    return r


def hoar_skeleton():
    """a knight of the fortresses, dead for longer than the snow remembers: bones as white as it, and ice where he had iron"""
    with cast(sk, BURNT=RIMED, SOUL=COLD, HORN=DEEPICE, SHROUD=ramp('0c1020 182040 283668 3e5190 6079b4')): r = sk.wither_skeleton()
    r.name = 'hoar_skeleton'; ice = charred(GLACE, seed=72, base=0.6, rough=0.22); [r.tilt('body', ice, (x, 15.0, z), (0, 0, a), (-0.35, -L, -0.35), (0.7, L, 0.7)) for x, z, a, L in ((-1.6, -1.4, -4, 2.2), (0.9, -1.6, 3, 3.0), (2.0, 0.8, 6, 1.8))]; [r.tilt('head', ice, (x, 24.6, -3.0), (0, 0, a), (-0.3, -L, -0.3), (0.6, L, 0.6)) for x, a, L in ((-1.4, -4, 1.4), (1.2, 6, 1.9))]
    return r


def ice_slime():
    """eight slabs of pack ice that ride over one another, and light from below in the cracks"""
    with cast(slimes, BASALT=GLACE, LAVA=ramp('06264e 0f5c9c 34a0dc 9ce2fa f0fdff')): r = slimes.magma_cube()
    r.name = 'ice_slime'
    for b in r.boxes:
        if b['tag'] == 'eyes': b['mat'] = ember(ramp('1c5c94 8cd4f4 e4faff ffffff'), scale=0.8, base=0.9, much=0.2)
    return r


# =========================================================================================== the walker on the white sea

def plume(r, bone, s, at, rows, colours, seed):
    """long feathers that hang from one root: narrow quills, frayed, the ends as dark as if they had been dipped in something"""
    x, y, z0 = at
    def m(f): k = np.clip(np.abs(f.x - x) / 11, 0, 1); return tone(f, 0.92 - 0.9 * k ** 1.6 + 0.16 * (noise(f.p, (3.0, 1, 1), seed) - 0.5), colours, ao=0.0)
    for i, (z, L, w) in enumerate(rows):
        t = r.tilt(bone, m, (x, y, z0 + z), (0, s * (7 - z) * 1.4, s * (6 * (i % 2) - 3)), (0 if s > 0 else -L * 0.55, -0.35, -w / 2), (L * 0.55, 0.7, w)); e = x + s * L * 0.52; t = r.tilt(t, m, (e, y, z0 + z), (0, 0, s * 16), (0 if s > 0 else -L * 0.38, -0.28, -w * 0.42), (L * 0.38, 0.56, w * 0.84)); e += s * L * 0.36; r.tilt(t, m, (e, y, z0 + z), (0, 0, s * 18), (0 if s > 0 else -L * 0.24, -0.2, -w * 0.24), (L * 0.24, 0.4, w * 0.48))


def stilts(name, warm=False):
    """what is left of a bird that wanted to fly to heaven and got there: a hollow face, a beak that has split, plumes that hang, and legs like nails. It looks at one as if one should have stayed at home"""
    down = GULL if not warm else ramp('3a2c30 685052 94787a c0a6a4 dcc8c4 f2e4e0'); r = Fine(name, 3); feather = skin(down, 301, 0.5, rough=0.22, fold=0.05); pale = skin(down, 302, 0.7, rough=0.16); shade = skin(GULL, 303, 0.26, rough=0.14); bone = charred(BONES, seed=304, base=0.58, rough=0.26); beak = charred(BEAK, seed=305, base=0.46); leg = charred(LEG, seed=306, base=0.44); claw = charred(SOLE, seed=307, base=0.36); ice = charred(GLACE, seed=308, base=0.6, rough=0.24) if not warm else leg; void = plain('050508'); lit = ember(COLD if not warm else ramp('3a1408 7c3010 c86020 f4b060'), base=0.8); track = skin(TRACK, 309, 0.4)
    b = r.bone('body', None, (0, 23, 0)); r.c(b, feather, (0, 22.6, 0.6), (14.6, 12.4, 14.6)); r.c(b, feather, (0, 21.8, 0.6), (15.6, 8.0, 12.0)); r.c(b, shade, (0, 15.9, 0.4), (12.4, 1.4, 12.4)); r.c(b, feather, (0, 28.9, 1.2), (11.4, 0.9, 11.6))
    # shoulders of old bone come through the plumage, and the spine
    [r.tilt(b, bone, (s * 5.2, 28.6, 1.0), (0, s * 10, s * -22), (-2.2, -0.6, -4.4), (4.4, 1.2, 7.0)) for s in (1, -1)]; [r.tilt(b, bone, (0, 29.2 - 0.25 * i * i, 1.0 + 2.1 * i), (-10 - 12 * i, 0, 0), (-0.7, -0.3, -0.7), (1.4, 1.9 - 0.25 * i, 1.4)) for i in range(4)]
    # the face: a disc like that of an owl, but it is a skull. The sockets go deep, and what looks out of them is small and far away
    r.c(b, bone, (0, 23.6, -7.3), (12.6, 9.4, 1.4)); r.c(b, bone, (0, 28.0, -7.2), (8.0, 1.6, 1.6)); r.c(b, bone, (0, 23.4, -7.9), (3.0, 7.6, 1.2))
    for s, side in ((-1, 'right'), (1, 'left')):
        r.c(b, void, (s * 3.9, 23.9, -7.95), (4.2, 4.6, 0.5)); r.tilt(b, void, (s * 4.4, 21.8, -7.95), (0, 0, s * 20), (-1.7, -1.4, -0.25), (3.4, 2.0, 0.5)); r.c(b, lit, (s * 3.5, 23.8, -8.2), (0.9, 0.9, 0.3), tag='eyes')
        r.tilt(b, bone, (s * 3.9, 26.5, -8.0), (16, 0, s * -20), (-3.0, -0.7, -0.9), (6.2, 1.5, 1.9)); r.tilt(b, bone, (s * 5.9, 23.0, -7.8), (0, s * -10, s * 8), (-0.7, -3.4, -0.6), (1.3, 6.4, 1.2)); r.tilt(b, bone, (s * 4.0, 20.4, -7.9), (0, 0, s * 16), (-2.2, -0.6, -0.5), (4.4, 1.2, 1.1))
        # something dark has run down from them for a long time
        r.tilt(b, track, (s * 3.5, 21.8, -8.2), (0, 0, s * 3), (-0.45, -4.8, -0.12), (0.9, 5.0, 0.3)); r.tilt(b, track, (s * 4.7, 21.0, -8.15), (0, 0, s * 5), (-0.3, -3.0, -0.1), (0.6, 3.2, 0.3))
    # a hooked beak, open, with a dark gap; one side of it has a crack
    q = r.tilt(b, beak, (0, 22.6, -8.0), (22, 0, 0), (-1.5, -1.6, -3.6), (3.0, 3.0, 4.0)); r.tilt(q, beak, (0, 21.6, -11.2), (44, 0, 0), (-1.0, -3.0, -0.9), (2.0, 3.6, 1.9)); r.tilt(q, void, (1.52, 22.4, -9.8), (0, 0, 14), (-0.05, -1.2, -0.2), (0.12, 2.2, 0.4)); r.c(b, void, (0, 19.6, -8.4), (2.6, 1.6, 2.2)); j = r.bone('lip', b, (0, 19.4, -7.4), (14, 0, 0)); r.c(j, beak, (0, 18.8, -9.2), (2.4, 0.9, 3.8)); r.c(j, beak, (0, 19.2, -10.9), (1.4, 0.9, 1.0))
    # ruff of feathers under the face, and ice on its back
    [r.tilt(b, pale if i % 2 else feather, (x, 19.0, -7.2), (8, 0, x * -2.6), (-1.1, -L, -0.4), (2.2, L, 0.9)) for i, (x, L) in enumerate(((-5.4, 3.4), (-3.4, 4.6), (-1.2, 3.8), (1.3, 5.0), (3.5, 3.9), (5.5, 4.4)))]; [r.tilt(b, ice, (x, 28.4, z), (a, 0, c), (-w / 2, 0, -w / 2), (w, L, w)) for x, z, a, c, w, L in ((-3.6, 4.4, -16, 14, 1.8, 3.4), (3.2, 5.6, -22, -12, 1.6, 2.6), (4.4, -2.0, 8, -20, 1.4, 2.2), (-5.0, -1.6, 6, 22, 1.3, 1.9))]
    A = ((0.8, 12, 2.4), (4.0, 13.5, 2.8), (7.6, 12.6, 2.6), (11.0, 13.2, 2.8), (14.2, 11, 2.2))
    for s, side in ((-1, 'right'), (1, 'left')):
        for which, y, turn, rows in (('top', 28 if s < 0 else 29, 50, A), ('middle', 24 if s < 0 else 25, 65, A[:1] + A[2:4]), ('bottom', 19 if s < 0 else 20, 70, A[1:2] + A[3:4])): n = r.bone(f'{side}_{which}_bristle', b, (s * 8, y, -8), (0, 0, s * turn)); plume(r, n, s, (s * 7.6, y, -8), [(z, L * (1.0 if which == 'top' else 0.84), w) for z, L, w in rows], QUILL if which == 'bottom' else PLUME, 310)
        # legs: thin, jointed, black, and at the end three claws and one behind, with a crust of the sea on them
        x = s * 4.0; L = r.bone(f'{side}_leg', None, (x, 16, 0)); r.c(L, shade, (x, 14.8, 0), (3.6, 3.0, 3.8)); r.c(L, leg, (x, 11.4, 0), (1.9, 5.0, 2.0)); r.c(L, leg, (x, 8.6, 0), (2.7, 1.9, 2.8)); r.tilt(L, leg, (x, 9.0, 1.2), (-30, 0, 0), (-0.5, -0.4, 0), (1.0, 1.0, 2.2)); r.c(L, leg, (x, 4.8, 0), (1.7, 6.2, 1.8)); r.c(L, ice, (x, 2.2, 0), (2.6, 2.0, 2.8)); r.c(L, ice, (x - 0.5 * s, 3.8, -0.3), (2.2, 1.0, 2.4))
        for i in (-1, 0, 1): q = r.tilt(L, leg, (x + i * 0.7, 0.5, -0.8), (0, i * -26, 0), (-0.6, -0.4, -4.0), (1.2, 1.2, 4.4)); r.tilt(q, claw, (x + i * 0.7, 0.8, -4.6), (24, 0, 0), (-0.4, -0.7, -2.0), (0.8, 0.9, 2.2))
        q = r.tilt(L, leg, (x, 0.5, 1.0), (0, 0, 0), (-0.55, -0.4, -0.4), (1.1, 1.1, 2.6)); r.tilt(q, claw, (x, 0.7, 3.4), (-26, 0, 0), (-0.35, -0.5, -0.2), (0.7, 0.8, 1.6))
    return r


def fledgling():
    """a skull on two sticks, with down that has never dried"""
    r = Fine('snowstrider_baby', 4); feather = skin(GULL, 321, 0.54, rough=0.16); shade = skin(GULL, 323, 0.32); bone = charred(BONES, seed=324, base=0.6, rough=0.2); beak = charred(BEAK, seed=325, base=0.46); leg = charred(LEG, seed=326, base=0.44); claw = charred(SOLE, seed=327, base=0.36); void = plain('050508')
    b = r.bone('body', None, (0, 7.25, 0)); r.c(b, feather, (0, 7.7, 0.2), (6.8, 6.4, 7.2)); r.c(b, feather, (0, 7.2, 0.2), (7.4, 4.4, 6.0)); r.c(b, shade, (0, 4.3, 0.2), (5.6, 0.7, 5.8)); r.c(b, bone, (0, 8.0, -3.6), (6.2, 4.8, 0.7)); r.c(b, bone, (0, 7.8, -3.95), (1.4, 3.8, 0.5))
    for s in (1, -1): r.c(b, void, (s * 1.9, 8.1, -3.95), (2.1, 2.3, 0.3)); r.c(b, ember(COLD, base=0.8), (s * 1.7, 8.0, -4.1), (0.55, 0.55, 0.2), tag='eyes'); r.tilt(b, bone, (s * 1.9, 9.6, -4.0), (12, 0, s * -18), (-1.5, -0.35, -0.4), (3.0, 0.8, 0.9)); r.tilt(b, skin(TRACK, 329, 0.4), (s * 1.7, 7.1, -4.1), (0, 0, s * 4), (-0.22, -2.2, -0.05), (0.44, 2.3, 0.15))
    q = r.tilt(b, beak, (0, 7.2, -4.0), (20, 0, 0), (-0.7, -0.8, -1.7), (1.4, 1.5, 1.9)); r.tilt(q, beak, (0, 6.8, -5.5), (44, 0, 0), (-0.45, -1.4, -0.4), (0.9, 1.7, 0.9)); r.c(b, beak, (0, 5.6, -4.4), (1.1, 0.5, 1.6))
    def m(f): return tone(f, 0.92 - 0.85 * np.clip((f.y - 11) / 3.4, 0, 1), PLUME, ao=0.0)
    for i, z in ((0, 2), (1, 0), (2, -2)):
        n = r.bone(f'bristle{i}', b, (0, 11.5, z))
        for x, h, a in (((-2.2, 2.4, 20), (0.2, 3.0, -8), (2.3, 2.0, -24)), ((-1.2, 3.2, 14), (1.3, 2.8, -16)), ((-2.0, 2.0, 24), (0.1, 2.6, 6), (2.1, 2.3, -20)))[i]: t = r.tilt(n, m, (x, 10.7, z), (-14, 0, a), (-0.5, 0, -0.25), (1.0, h * 0.6, 0.5)); r.tilt(t, m, (x, 10.7 + h * 0.55, z), (-18, 0, a), (-0.3, 0, -0.2), (0.6, h * 0.55, 0.4))
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 1.5; L = r.bone(f'{side}_leg', None, (x, 4, 0)); r.c(L, leg, (x, 3.0, 0), (1.2, 2.4, 1.2)); r.c(L, leg, (x, 1.9, 0), (1.5, 0.8, 1.5)); r.c(L, leg, (x, 1.0, 0), (1.0, 1.6, 1.0)); [r.tilt(L, claw, (x + i * 0.35, 0.05, -0.3), (0, i * -28, 0), (-0.35, 0, -1.9), (0.7, 0.6, 2.2)) for i in (-1, 0, 1)]
    return r


def snowstrider(): return stilts('snowstrider')
def snowstrider_warm(): return fire.variant(stilts, 'snowstrider_warm', 'snowstrider', warm=True)
def snowstrider_baby(): return fledgling()


# =========================================================================================== the ray

def skyray():
    """as large as a ghast and as sad: a shroud that has learnt to fly. Its face is on the edge that comes first, and arms hang from it as from the other one"""
    r = Fine('skyray', 4); back = skin(SKYHIDE, 401, 0.46, rough=0.24, spots=0.1); rim = skin(SKYHIDE, 402, 0.3, rough=0.16); pale = skin(GULL, 403, 0.6, rough=0.2); shade = skin(GULL, 404, 0.36, rough=0.16); old = skin(TRACK, 405, 0.42); void = plain('05050a'); tusk = ivory(406, dark=0.04); lit = ember(COLD, base=0.72)
    y = 8.0; b = r.bone('body', None, (0, y, 0)); r.c(b, back, (0, y + 1.2, 0.6), (13.0, 5.4, 15.4)); r.c(b, back, (0, y + 3.9, 1.0), (9.0, 1.6, 12.0)); r.c(b, back, (0, y + 5.0, 2.0), (4.6, 1.0, 9.0)); r.c(b, pale, (0, y - 2.6, 0.6), (11.8, 3.0, 14.4)); r.c(b, plain('0a0a12'), (0, y - 4.4, 1.0), (9.6, 0.9, 11.4)); ghasts.frill(r, b, shade, y - 3.4, n=4, half=6.0, long=2.6)
    # a spine comes through the hide
    [r.tilt(b, tusk, (0, y + 5.2 - 0.12 * i * i, -1.6 + 2.0 * i), (-34, 0, 0), (-0.5, -0.4, -0.5), (1.0, 2.0 - 0.18 * i, 1.0)) for i in range(5)]
    calm, fury = r.bone('calm', b, (0, y, -7)), r.bone('fury', b, (0, y, -7))
    # the face: a brow of bone over sockets that weep, and a mouth as wide as the head
    r.c(b, pale, (0, y + 2.6, -7.2), (12.0, 2.4, 1.6)); r.c(b, shade, (0, y + 0.4, -7.0), (11.4, 3.6, 0.8)); r.c(b, pale, (0, y + 0.3, -7.4), (2.2, 4.0, 1.4))
    for s in (1, -1):
        r.tilt(b, pale, (s * 3.7, y + 2.0, -8.0), (12, 0, s * 12), (-3.0, -0.7, -0.8), (6.0, 1.6, 1.7)); r.c(b, void, (s * 3.7, y + 0.2, -7.35), (4.0, 2.2, 0.5)); r.tilt(b, pale, (s * 4.6, y - 1.6, -7.3), (0, 0, s * -10), (-2.2, -0.7, -0.7), (4.6, 1.5, 1.5)); r.tilt(b, old, (s * 3.2, y - 0.8, -8.0), (0, 0, s * 4), (-0.45, -3.4, -0.2), (0.9, 3.6, 0.4)); r.tilt(b, old, (s * 4.6, y - 0.8, -7.95), (0, 0, s * 7), (-0.3, -2.2, -0.2), (0.6, 2.4, 0.4))
        r.tilt(calm, pale, (s * 3.7, y + 0.5, -7.6), (6, 0, s * 5), (-2.0, -1.2, -0.4), (4.0, 2.1, 0.8)); r.tilt(calm, old, (s * 3.7, y - 0.8, -7.75), (0, 0, s * 5), (-2.0, -0.3, -0.35), (4.0, 0.5, 0.7)); r.c(fury, lit, (s * 3.6, y + 0.1, -7.5), (2.9, 1.7, 0.5)); r.c(fury, ember(ramp('8cdcf8 d8f6ff ffffff'), base=0.8), (s * 3.3, y + 0.1, -7.65), (1.1, 1.1, 0.5))
        # the two fins that a ray has before its mouth: here they are hooks
        q = r.tilt(b, rim, (s * 6.2, y - 0.6, -6.6), (0, s * -8, s * 8), (-0.8, -1.4, -4.6), (1.6, 2.8, 5.2)); q = r.tilt(q, rim, (s * 6.2, y - 0.9, -10.8), (20, s * 24, 0), (-0.6, -1.1, -3.4), (1.2, 2.1, 3.8)); r.tilt(q, tusk, (s * 6.2, y - 1.1, -13.8), (26, s * 26, 0), (-0.4, -0.6, -2.4), (0.8, 1.2, 2.8))
    r.c(b, void, (0, y - 3.4, -7.1), (8.6, 2.8, 0.6)); r.tilt(calm, pale, (0, y - 2.7, -7.5), (6, 0, 0), (-4.4, -0.8, -0.7), (8.8, 1.5, 1.4)); r.tilt(calm, pale, (0, y - 4.3, -7.4), (-6, 0, 0), (-4.0, -0.7, -0.7), (8.0, 1.5, 1.4)); r.c(calm, old, (0, y - 3.5, -7.8), (7.6, 0.45, 0.8))
    r.c(fury, heat(BREATH, 0.5, 0.95, 410, rough=0.5), (0, y - 4.0, -7.2), (7.6, 3.8, 0.6)); r.c(fury, void, (0, y - 3.9, -6.9), (9.6, 5.6, 0.7)); r.tilt(fury, pale, (0, y - 1.7, -7.7), (-8, 0, 0), (-4.8, -0.5, -0.7), (9.6, 1.2, 1.4)); j = r.bone('jaw', fury, (0, y - 5.4, -4.5)); r.c(j, pale, (0, y - 6.2, -6.6), (8.8, 1.6, 3.4)); teeth(r, fury, tusk, 0, y - 2.0, -8.1, 8, 0.6, 1.15, 1.2, pick=lambda i: 1.5 if i in (1, 6) else 0.8); teeth(r, j, tusk, 0, y - 5.6, -8.1, 7, 0.6, 1.2, 1.0, down=False, pick=lambda i: 1.4 if i in (0, 6) else 0.7)
    # wings: four pieces on each side, the last ones torn like an old sail
    for side, s in (('wing_r', -1), ('wing_l', 1)):
        parent, x = b, 5.6
        for i, (w, d, th, z) in enumerate(((5.0, 14.0, 2.6, 0.4), (4.6, 12.4, 1.9, 1.2), (4.2, 9.8, 1.3, 2.6), (4.0, 6.4, 0.8, 4.4))):
            parent = r.bone(f'{side}{i}', parent, (s * x, y + 0.6, 0), (0, 0, s * (-3 if i else -8))); lo = (s * x if s > 0 else -x - w); r.box(parent, back, (lo - 0.2, y + 0.6 - th / 2 + 0.25, z - d / 2), (w + 0.4, th * 0.62, d)); r.box(parent, pale, (lo - 0.2, y + 0.6 - th / 2, z - d / 2 + 0.5), (w + 0.4, th * 0.42, d - 1.0)); r.tilt(parent, rim, (s * (x + w / 2), y + 0.6, z - d / 2 + 0.2), (0, s * -10, 0), (-w / 2 - 0.3, -th / 2 - 0.15, -0.8), (w + 0.6, th + 0.3, 1.6))
            # rags at the back edge
            for k in range(3): L = (3.4, 2.2, 4.2)[(k + i) % 3] - 0.3 * i; r.tilt(parent, shade if k % 2 else rim, (s * (x + w * (0.2 + 0.3 * k)), y + 0.5, z + d / 2 - 0.3), (6, s * -4, 0), (-w * 0.13, -0.2, 0), (w * 0.26, 0.45, L))
            x += w
    # a tail like a whip
    parent = b
    for i, (L, w) in enumerate(((5.0, 1.8), (5.0, 1.4), (4.8, 1.0), (4.6, 0.7))): z = 7.8 + i * 4.8; parent = r.bone(f'tail{i}', parent, (0, y + 1.0, z)); r.box(parent, rim, (-w / 2, y + 1.0 - w / 2, z), (w, w, L))
    r.tilt(parent, tusk, (0, y + 1.0, 7.8 + 4 * 4.8 - 0.4), (0, 0, 45), (-0.5, -0.5, 0), (1.0, 1.0, 2.4))
    for i, ((x, z), L) in enumerate(zip(ghasts.PLACES, (9, 13, 10, 12, 12.5, 11, 13, 10, 12))): ghasts.tentacle(r, i, None, (x * 0.82, -0.6 + 4.2, z), L, 1.9 if i % 2 else 1.6, shade, old)
    return r


# =========================================================================================== files and pictures
BEAST = dict(zoom=9, center=(0, 14, -4), face=(15, (0, 18, -20))); CALF = dict(zoom=17, center=(0, 9, -3), face=(24, (0, 10, -10)))
WALKS = dict(center=(0, 14, 0), zoom=10, face=(17, (0, 22, -6)))
SHOW = {'ice_blaze': dict(pose=fire.POSE['blaze'], center=(0, 15, 0), face=(26, (0, 24, -2))), 'ice_slime': dict(center=(0, 4, 0), zoom=26, face=(36, (0, 4, 0))), 'skyray': dict(center=(0, 3, 0), zoom=6.4, face=(16, (0, 6, -6)), pose=ghasts.SHUT), 'snowstrider': WALKS, 'snowstrider_warm': WALKS, 'snowstrider_baby': dict(center=(0, 7, 0), zoom=24, face=(34, (0, 8, -2))), 'aurochs': BEAST, 'zombified_aurochs': BEAST, 'aurochs_baby': CALF, 'zombified_aurochs_baby': CALF, 'zombified_cowling_baby': dict(center=(0, 8, 0), zoom=19, face=(34, (0, 12, -2))), 'cowling': dict(pose={'right_arm': {'r': (-20, 0, 4)}, 'left_arm': {'r': (12, 0, 0)}}), 'cowling_brute': dict(pose={'right_arm': {'r': (-30, 0, 4)}}), 'cowling_baby': dict(center=(0, 8, 0), zoom=19, face=(34, (0, 12, -2)))}
ALL = {f.__name__: f for f in (cowling, cowling_brute, cowling_baby, zombified_cowling, zombified_cowling_baby, aurochs, aurochs_baby, zombified_aurochs, zombified_aurochs_baby, ice_blaze, hoar_skeleton, ice_slime, snowstrider, snowstrider_warm, snowstrider_baby, skyray)}; TAGS = {n: ('eyes',) for n in ('zombified_cowling', 'zombified_cowling_baby', 'zombified_aurochs', 'snowstrider', 'snowstrider_warm', 'snowstrider_baby')} | {n: ('eyes', 'heart') for n in ('ice_blaze', 'hoar_skeleton', 'ice_slime')}


def write(names):
    for n in names:
        r = ALL[n](); r.save(out=OUT, tags=TAGS.get(n, ())); dark = OUT / f'textures/entity/{n}_glow.png'
        if hasattr(r, 'body_of'): (OUT / f'rigs/{n}.json').unlink()   # only another skin for a body that is there already
        if dark.exists() and not np.asarray(Image.open(dark).convert('RGBA'))[..., 3].any(): dark.unlink()
        print(n, r.tex, len(r.boxes), 'boxes')


def show(names, path, size=(300, 400)):
    """front, back and face of each one, and its twin beside it"""
    rows = []
    for n in names:
        o = SHOW.get(n, {}); r = ALL[n](); r.settle(); r.paint(); z, c = o.get('zoom', 11), o.get('center', (0, 16, 0)); fz, fc = o.get('face', (30, (0, 28, -2))); rows.append([r.render(28, -8, size, o.get('pose'), z, c), r.render(208, -12, size, o.get('pose'), z, c), r.render(20, -3, size, o.get('pose'), fz, fc), r.render(0, 0, size, o.get('pose'), fz, fc)])
    out = Image.new('RGB', (size[0] * 4, size[1] * len(rows))); [out.paste(im, (size[0] * i, size[1] * j)) for j, row in enumerate(rows) for i, im in enumerate(row)]; out.save(path)


if __name__ == '__main__':
    if sys.argv[1:2] == ['show']: show(sys.argv[3:] or list(ALL), sys.argv[2])
    else: write(sys.argv[1:] or list(ALL))
