"""Those who carry the grey banner: four faces of one bitter family, their beast, their spirit and the teeth that they call out of the ground."""
from nether_kit import *

GREY = ramp('262c30 4a5557 73807f 9aa6a2 bdc6bf d9dfd6'); HAIR = ramp('08090b 15171a 25282c 3a3f44 565d62'); MAROON = ramp('160609 2c0d13 4c1a22 6c2a32 904248'); TEAL = ramp('071416 0f2a2c 1c4648 2e6666 4a8a86'); COAT = ramp('0c0a0a 1c1816 322b27 4c423c 6e6158'); NIGHT = ramp('050507 0d0d11 18181f 26262f 3c3c48'); AZURE = ramp('060f2a 0c2150 143a84 2259b4 4a88dc 90bcf4'); SILVER = ramp('20242e 454e5e 76839a a8b6c8 d6e0ea ffffff'); FUR = ramp('1a1410 382c22 5e4c3a 8a7258 b49a78 d8c4a0'); EMERALD = ramp('063a1c 0c7a38 28c864 8cf4ac f0fff4'); LINEN_ = ramp('3c3830 6c665a 9c9686 c8c2b0 e8e4d6')


def face(r, h, eye='2e6a44', hair=None, beard=None, scar=False, old=False, half=False):
    """a long skull, one brow for both eyes, a hook of a nose and a mouth that never learnt to smile"""
    grey = skin(GREY, 501, 0.56, rough=0.14); low = skin(GREY, 502, 0.4, rough=0.12); deep = plain('14181a'); brow = charred(HAIR if hair is None else hair, seed=503, base=0.5, grain=(3, 0.6, 0.6)); y = 24
    r.c(h, grey, (0, y + 6.2, 0.3), (7.8, 7.0, 7.4)); r.c(h, grey, (0, y + 9.7, 0.4), (6.6, 0.8, 6.2)); r.c(h, grey, (0, y + 2.0, 0.4), (6.8, 2.4, 6.4)); r.c(h, low, (0, y + 0.5, 0.5), (5.8, 1.4, 5.4)); r.c(h, deep, (0, y + 4.6, -3.3), (7.0, 2.0, 0.5))
    for s in (1, -1):
        r.tilt(h, grey, (s * 0.2, y + 6.4, -3.6), (16, 0, s * -10), (0 if s > 0 else -4.1, -0.6, -0.6), (4.1, 1.3, 1.5)); r.tilt(h, brow, (s * 0.15, y + 6.15, -4.0), (8, 0, s * -13), (0 if s > 0 else -4.0, -0.55, -0.55), (4.0, 1.1, 1.1))
        r.c(h, plain('dfe4dc'), (s * 2.1, y + 4.6, -3.5), (1.9, 1.0, 0.4)); r.c(h, plain(eye), (s * 1.75, y + 4.6, -3.62), (0.8, 1.0, 0.4)); r.tilt(h, low, (s * 2.2, y + 3.7, -3.6), (0, 0, s * -12), (-1.3, -0.3, -0.3), (2.6, 0.6, 0.7)); r.tilt(h, grey, (s * 3.0, y + 3.0, -3.2), (0, s * -8, s * -16), (-1.1, -0.55, -0.75), (2.1, 1.1, 1.5)); r.c(h, low, (s * 3.7, y + 4.9, 0.4), (0.9, 2.6, 3.2))
        r.tilt(h, low, (s * 1.3, y + 2.4, -3.2), (0, 0, s * 24), (-0.25, -1.7, -0.4), (0.5, 1.9, 0.7))
    r.c(h, deep, (0, y + 1.15, -3.1), (3.8, 0.5, 0.5)); [r.tilt(h, deep, (s * 1.8, y + 1.2, -3.1), (0, 0, s * 34), (0 if s > 0 else -1.0, -0.28, -0.25), (1.0, 0.55, 0.5)) for s in (1, -1)]; r.c(h, grey, (0, y + 0.45, -3.0), (3.2, 0.9, 1.0))
    n = r.bone('nose', h, (0, 26, 0)); r.tilt(n, grey, (0, y + 5.6, -3.7), (-14, 0, 0), (-0.75, -2.4, -1.0), (1.5, 2.8, 1.6)); r.tilt(n, grey, (0, y + 3.9, -4.7), (14, 0, 0), (-0.95, -1.9, -1.0), (1.9, 2.3, 1.8)); r.c(n, low, (0, y + 2.1, -5.1), (1.4, 0.6, 1.4))
    if scar: [r.tilt(h, skin(ramp('5a4448 8a6a6c b48c8a'), 505), (-2.7 + dx, y + yy, z), (0, 0, 16), (-0.25, -L / 2, -0.15), (0.5, L, 0.4)) for dx, yy, z, L in ((-0.5, 8.1, -3.4, 1.6), (0, 6.2, -4.55, 1.6), (0.8, 2.6, -3.95, 2.0))]
    if beard is not None:
        m = charred(beard, seed=506, base=0.45, grain=(0.6, 3, 0.6)); r.c(h, m, (0, y + 0.1, -2.9), (4.6, 1.8, 1.5)); r.c(h, m, (0, y - 1.2, -2.9), (3.4, 1.6, 1.3)); r.c(h, m, (0, y - 2.3, -2.8), (1.9, 1.4, 1.0)); [r.c(h, m, (s * 3.2, y + 1.6, -1.6), (1.0, 3.6, 3.4)) for s in (1, -1)]; [r.tilt(h, m, (s * 0.5, y + 2.15, -3.5), (0, 0, s * 20), (0 if s > 0 else -2.0, -0.4, -0.3), (2.0, 0.8, 0.7)) for s in (1, -1)]
    return grey, low


def fingers(r, A, x, y, z, s, mat, up=False):
    r.c(A, mat, (x, y + 0.9, z), (2.7, 1.6, 2.7))
    for i in range(4): r.box(A, mat, (x - 0.4 + s * 0.55, y - 1.1 + 0.2 * (i in (0, 3)), z - 1.4 + i * 0.72), (0.8, 1.5, 0.6))
    r.tilt(A, mat, (x - s * 0.8, y + 0.8, z - 1.2), (10, 0, s * -14), (-0.35, -1.5, -0.4), (0.7, 1.7, 0.7))


def raider(name, sleeve, trim, trousers, boot, robe, eye, bare=False, cuff=None, long_=8.0, skirt_trim=None, **face_kw):
    """head, trunk, the two kinds of arms (crossed and free) and legs"""
    r = Fine(name, 4); h = r.bone('head', None, (0, 24, 0)); grey, low = face(r, h, eye, **face_kw); r.bone('hat', h, (0, 24, 0)); b = r.bone('body', None, (0, 24, 0)); r.c(b, robe, (0, 20.6, 0), (8.2, 6.8, 5.8)); r.c(b, robe, (0, 15.0, 0), (7.6, 5.0, 5.4)); r.c(b, low, (0, 24.0, 0.3), (4.6, 1.2, 4.2))
    # the skirts of the coat, in four pieces that open when it walks
    if long_:
        for s in (1, -1): r.tilt(b, robe, (s * 0.2, 12.9, -2.7), (-3, 0, s * -2), (0 if s > 0 else -4.2, -long_, -0.4), (4.2, long_ + 0.6, 0.8), name=f'skirt{s}'); r.tilt(b, robe, (s * 4.0, 12.9, 0), (0, 0, s * -4), (-0.4, -long_, -2.9), (0.8, long_ + 0.6, 5.8), name=f'side{s}')
        r.tilt(b, robe, (0, 12.9, 2.7), (4, 0, 0), (-4.2, -long_, -0.4), (8.4, long_ + 0.6, 0.8), name='back')
        if skirt_trim:
            for s in (1, -1): r.box(f'skirt{s}', skirt_trim, (s * 0.2 - (0 if s > 0 else 0.8), 12.9 - long_, -3.25), (0.8, long_ + 0.4, 0.4)); r.box(f'skirt{s}', skirt_trim, ((0.2 if s > 0 else -4.4), 12.9 - long_, -3.25), (4.2, 0.8, 0.5)); r.box(f'side{s}', skirt_trim, (s * 4.0 - 0.5, 12.9 - long_, -2.9), (1.0, 0.8, 5.8))
            r.box('back', skirt_trim, (-4.2, 12.9 - long_, 2.45), (8.4, 0.8, 0.8))
    a = r.bone('arms', None, (0, 21, -1), (-43, 0, 0)); r.bone('left_shoulder', a, (0, 21, -1)); wrap = leather(510, 0.44)
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 6.0; q = a if s < 0 else 'left_shoulder'
        r.c(q, sleeve, (x, 20.6, -1), (4.1, 4.4, 4.2)); r.c(q, sleeve if not bare else grey, (x, 17.0, -1), (3.6, 3.6, 3.8)); r.tilt(a, sleeve if not bare else grey, (s * 4.6, 16.9, -1.2), (0, 0, 0), (-1.8, -1.75, -1.75), (3.6, 3.5, 3.5)); r.c(a, trim if not bare else wrap, (s * 2.7, 16.9, -1.2), (1.0, 3.9, 3.9)); r.c(a, grey, (s * 1.2, 16.6 + 0.35 * s, -1.3), (2.4, 2.4, 2.6)); [r.c(a, grey, (s * -0.6, 16.0 + 0.7 * i + 0.35 * s, -2.7), (1.6, 0.55, 0.7)) for i in range(3)]
        A = r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.c(A, sleeve, (x, 21.9, 0), (4.1, 4.2, 4.2)); r.c(A, sleeve if not bare else grey, (x, 18.6, 0), (3.5, 3.4, 3.6)); r.c(A, sleeve if not bare else grey, (x, 15.6, 0), (3.7, 3.4, 3.8) if not bare else (3.2, 3.4, 3.4)); fingers(r, A, x, 12.6, 0, s, grey)
        if bare: r.c(A, wrap, (x, 15.2, 0), (3.6, 2.6, 3.8)); r.c(A, trim, (x, 19.6, 0), (4.0, 1.0, 4.0))
        else: r.c(A, trim, (x, 14.2, 0), (4.1, 1.0, 4.2))
        x = s * 2.0; L = r.bone(f'{side}_leg', None, (x, 12, 0)); r.c(L, trousers, (x, 9.0, 0), (3.7, 6.2, 3.9)); r.c(L, boot, (x, 4.6, 0), (3.6, 4.6, 3.8)); r.c(L, boot, (x, 6.6, 0), (4.0, 1.1, 4.2)); r.c(L, boot, (x, 1.1, -0.5), (3.7, 2.2, 4.8)); r.c(L, charred(HIDE, seed=512, base=0.24), (x, 0.25, -0.5), (3.9, 0.5, 5.1))
    return r, h, b, grey, low


def pillager():
    """a hunter of people: fur over a wine-coloured coat, bolts on its belt, and a hood of leather with a rim of iron"""
    red = cloth(MAROON, 520); iron = metal(IRON, 521, 0.46); hide_ = leather(522, 0.42); dark = charred(NIGHT, seed=523, base=0.6)
    r, h, b, grey, low = raider('pillager', red, hide_, cloth(TEAL, 524), charred(HIDE, seed=525, base=0.5), red, '2e6a44', long_=4.6, skirt_trim=hide_, scar=True); fur = charred(FUR, seed=526, base=0.5, grain=(0.6, 2.4, 0.6))
    # the hood
    r.c(h, hide_, (0, 33.8, 0.6), (8.6, 1.5, 7.6)); r.c(h, hide_, (0, 29.8, 4.2), (8.4, 8.6, 0.8)); [r.c(h, hide_, (s * 4.15, 30.2, 1.7), (0.7, 7.6, 5.2)) for s in (1, -1)]; r.c(h, iron, (0, 32.9, -3.6), (8.8, 1.3, 0.9)); [r.c(h, iron, (s * 4.35, 32.9, 0), (0.6, 1.3, 7.6)) for s in (1, -1)]; [r.c(h, metal(IRON, 527, 0.7), (x, 32.9, -4.1), (0.6, 0.6, 0.4)) for x in (-2.8, 0, 2.8)]
    r.tilt(h, hide_, (4.2, 26.4, 0.2), (0, 0, -6), (-0.35, -1.8, -0.8), (0.7, 3.6, 1.6)); r.tilt(h, hide_, (-4.2, 26.4, 0.2), (0, 0, 6), (-0.35, -1.8, -0.8), (0.7, 3.6, 1.6))
    # fur on the shoulders, a belt with its great buckle, a strap and the bolts
    for i in range(11):
        a = -150 + 30 * i; q = r.bone(f'ruff{i}', b, (0, 23.9, 0.2), (0, a + 180, 0)); R = 3.5 + 2.7 * abs(math.sin(math.radians(a))); L = 3.0 + 0.7 * (i % 3); r.tilt(q, fur, (0, 25.0, 0.2 + R), (-42, 0, 5 * (i % 3 - 1)), (-1.15, -L, -0.5), (2.3, L, 1.1)); r.tilt(q, fur, (0.2, 25.4, 0.2 + R - 0.6), (-64, 0, -4), (-1.0, -L * 0.62, -0.5), (2.0, L * 0.62, 1.0))
    r.c(b, dark, (0, 13.6, 0), (8.8, 2.2, 6.4)); r.c(b, iron, (0, 13.6, -3.4), (3.8, 2.8, 0.7)); r.c(b, dark, (0, 13.6, -3.7), (1.8, 1.2, 0.4))
    r.tilt(b, hide_, (0.2, 18.4, -3.25), (0, 0, -34), (-5.0, -0.6, -0.2), (10, 1.2, 0.5)); r.tilt(b, hide_, (0, 18.4, 3.2), (0, 0, 34), (-5.0, -0.6, -0.2), (10, 1.2, 0.5))
    q = r.tilt(b, hide_, (4.9, 12.6, 0.4), (8, 0, -8), (-1.1, -4.6, -1.7), (2.2, 5.2, 3.4), name='bolts'); r.c(q, dark, (4.9, 13.1, 0.4), (2.5, 0.7, 3.8)); [r.c(q, charred(FUR, seed=528, base=0.7), (4.9 + 0.3 * (i % 2), 14.2 + 0.3 * (i % 2), -0.8 + i * 0.8), (0.4, 2.2, 0.4)) for i in range(4)]; [r.c(q, cloth(MAROON, 529), (4.9 + 0.3 * (i % 2), 14.9 + 0.3 * (i % 2), -0.8 + i * 0.8), (0.2, 1.1, 0.75)) for i in range(4)]
    return r


def vindicator():
    """the one with the axe: a black beard, arms bound for work, one plate of iron, and the apron of a butcher of trees"""
    coat = cloth(COAT, 530); iron = metal(IRON, 531, 0.5); hide_ = leather(532, 0.4); r, h, b, grey, low = raider('vindicator', coat, hide_, cloth(TEAL, 534), charred(NIGHT, seed=535, base=0.7), coat, '35607a', bare=True, long_=0, beard=HAIR); shirt = cloth(LINEN_, 536)
    # cropped hair, shaved at the sides
    m = charred(HAIR, seed=537, base=0.5, grain=(0.6, 0.6, 3)); r.c(h, m, (0, 34.0, 0.6), (4.4, 1.0, 7.0)); r.c(h, m, (0, 32.2, 4.1), (4.4, 4.0, 0.7)); r.c(h, m, (0, 34.4, -1.8), (3.0, 1.0, 2.6)); r.c(h, m, (0, 29.4, 4.15), (3.0, 2.4, 0.6))
    r.c(b, shirt, (0, 20.0, -2.75), (3.2, 7.4, 0.6)); [r.tilt(b, coat, (s * 1.3, 23.6, -3.0), (0, 0, s * 9), (0 if s > 0 else -2.6, -8.6, -0.3), (2.6, 8.8, 0.7)) for s in (1, -1)]; r.c(b, coat, (0, 23.6, 2.0), (7.0, 1.6, 2.6)); [r.c(b, coat, (s * 3.4, 23.6, 0), (1.6, 1.4, 5.2)) for s in (1, -1)]
    r.c(b, hide_, (0, 13.0, 0), (8.4, 2.2, 6.2)); r.c(b, iron, (0, 13.0, -3.3), (2.8, 2.4, 0.6)); r.c(b, plain('0a0a0c'), (0, 13.0, -3.55), (1.3, 1.1, 0.3)); r.tilt(b, hide_, (0, 12.4, -3.0), (-3, 0, 0), (-2.9, -8.2, -0.3), (5.8, 8.4, 0.6), name='apron'); r.box('apron', leather(533, 0.3), (-2.9, 4.2, -3.5), (5.8, 0.9, 0.5)); r.tilt(b, coat, (0, 12.4, 2.9), (3, 0, 0), (-4, -5.4, -0.3), (8, 5.6, 0.6)); [r.tilt(b, coat, (s * 4.1, 12.4, 0.4), (0, 0, s * -4), (-0.3, -4.8, -2.4), (0.6, 5.0, 4.8)) for s in (1, -1)]
    # the plate on its right shoulder, in both ways of holding the arms, and the strap that keeps it
    for q, z in (('right_arm', 0), ('arms', -1)):
        for i in range(3): r.tilt(q, iron, (-6.2, 23.7 - i * 1.5, z), (0, 0, 14 + 9 * i), (-2.6, -0.6, -2.5 + 0.12 * i), (4.7, 1.4, 5.0 - 0.24 * i))
        r.c(q, metal(IRON, 538, 0.7), (-6.6, 24.6, z), (1.2, 1.0, 1.2))
    r.tilt(b, hide_, (0.1, 18.6, -3.5), (0, 0, 40), (-5.3, -0.6, -0.2), (10.4, 1.2, 0.4)); r.tilt(b, hide_, (0, 18.6, 3.0), (0, 0, -40), (-5.3, -0.6, -0.2), (10.4, 1.2, 0.4))
    return r


def evoker():
    """a priest of nothing good: black cloth to the ground, gold at every border, a collar like a pair of wings and a green stone that listens"""
    black = cloth(NIGHT, 540); gold = metal(GOLD, 541, 0.52); r, h, b, grey, low = raider('evoker', black, gold, black, charred(NIGHT, seed=545, base=0.6), black, '3fbf62', long_=10.4, skirt_trim=gold, hair=HAIR)
    # bald, with a circlet; a thin beard that ends in a ring
    r.c(h, gold, (0, 31.6, 0.3), (8.4, 0.9, 7.9)); r.tilt(h, gold, (0, 31.9, -3.9), (0, 0, 45), (-0.9, -0.9, -0.4), (1.8, 1.8, 0.8)); r.tilt(h, ember(EMERALD, base=0.6), (0, 31.9, -4.35), (0, 0, 45), (-0.5, -0.5, -0.2), (1.0, 1.0, 0.4)); m = charred(HAIR, seed=546, base=0.5, grain=(0.5, 3, 0.5)); r.c(h, m, (0, 23.4, -3.2), (1.7, 2.6, 1.1)); r.c(h, m, (0, 21.4, -3.2), (1.1, 1.8, 0.8)); r.c(h, gold, (0, 22.2, -3.2), (1.5, 0.6, 1.2)); r.c(h, m, (0, 26.1, -3.7), (3.4, 0.45, 0.4))
    # the collar stands up behind the head
    for s in (1, -1):
        q = r.tilt(b, black, (s * 2.4, 23.0, 2.9), (-16, s * -16, s * -14), (-2.4, 0, -0.35), (4.8, 6.6, 0.8), name=f'collar{s}'); r.box(q, gold, (s * 2.4 - 2.5, 29.2, 2.45), (5.0, 0.8, 1.0)); r.box(q, gold, (s * 2.4 + s * 2.0 - 0.35, 23.0, 2.45), (0.8, 6.6, 1.0)); q = r.tilt(b, black, (s * 4.0, 23.0, 0.6), (0, s * -8, s * -24), (-0.4, 0, -2.6), (0.8, 4.0, 5.0), name=f'wing{s}'); r.box(q, gold, (s * 4.0 - 0.5, 26.6, -2.1), (1.0, 0.8, 5.2))
    # shoulders, a stole of gold and the stone
    [r.tilt(b, gold, (s * 1.4, 23.8, -3.0), (0, 0, s * 12), (0 if s > 0 else -1.5, -10.8, -0.4), (1.5, 11.2, 0.7)) for s in (1, -1)]; r.c(b, gold, (0, 13.0, 0), (8.0, 1.3, 6.2)); r.c(b, metal(BRASS, 542, 0.5), (0, 13.0, -3.3), (2.4, 2.4, 0.6))
    r.c(b, gold, (0, 20.2, -3.5), (3.0, 3.4, 0.8)); r.tilt(b, ember(EMERALD, base=0.55, much=0.6), (0, 20.2, -3.8), (0, 0, 45), (-0.95, -0.95, -0.5), (1.9, 1.9, 0.8), tag='heart'); [r.tilt(b, gold, (s * 1.3, 21.6, -3.5), (0, 0, s * 38), (-0.4, 0, -0.3), (0.8, 2.6, 0.6)) for s in (1, -1)]
    for s, side in ((-1, 'right'), (1, 'left')):
        for q, z in ((f'{side}_arm', 0), ('arms' if s < 0 else 'left_shoulder', -1)): r.tilt(q, gold, (s * 6.0, 23.9, z), (0, 0, s * 12), (-2.4, -0.5, -2.5), (4.8, 1.0, 5.0)); r.tilt(q, black, (s * 6.2, 24.6, z), (0, 0, s * 16), (-1.6, -0.4, -1.8), (3.2, 0.8, 3.6))
        # wide sleeves
        A = f'{side}_arm'; r.c(A, black, (s * 6.0, 15.4, 0.4), (4.4, 3.0, 5.0)); r.c(A, gold, (s * 6.0, 13.8, 0.4), (4.6, 0.7, 5.2))
    return r


def illusioner():
    """nobody has seen its whole face: the half that is of silver smiles for the other one, and pieces of the night sky stay in its cloak"""
    blue = cloth(AZURE, 550); silver = metal(SILVER, 551, 0.6); STAR = ramp('8ab4ff d8e8ff ffffff')
    r, h, b, grey, low = raider('illusioner', blue, silver, cloth(NIGHT, 554), charred(NIGHT, seed=555, base=0.7), blue, '6a3fb0', long_=9.4, skirt_trim=silver); dark = cloth(ramp('030614 07102a 0c1c44 143064 22488a'), 556)
    # the mask over the left half
    r.c(h, silver, (2.1, 29.0, -3.95), (3.6, 7.8, 1.1)); r.c(h, silver, (2.6, 25.0, -3.7), (2.2, 1.4, 1.1)); r.c(h, plain('05060c'), (2.3, 28.7, -4.45), (2.4, 1.1, 0.3)); r.c(h, ember(ramp('4a1c9a 9a5cf0 e2c8ff ffffff'), base=0.72), (2.2, 28.7, -4.55), (1.0, 0.8, 0.3), tag='eyes'); r.tilt(h, silver, (0.5, 30.0, -4.5), (0, 0, -14), (0, -0.4, -0.4), (3.5, 0.9, 0.8)); r.c(h, silver, (3.8, 28.6, -2.6), (0.7, 7.0, 2.4)); r.tilt(h, silver, (0.5, 28.5, -4.5), (-6, 0, 0), (-0.1, -4.0, -0.9), (0.9, 4.4, 1.2))
    for i in range(3): r.tilt(h, plain('05060c'), (1.1 + 0.85 * i, 25.6 + 0.28 * i, -4.45), (0, 0, -10 - 12 * i), (0, -0.25, -0.1), (1.0, 0.5, 0.3))
    r.tilt(h, ember(STAR, base=0.8), (2.2, 31.8, -4.6), (0, 0, 45), (-0.45, -0.45, -0.1), (0.9, 0.9, 0.3))
    # the hood, that ends in a long point
    r.c(h, blue, (0, 34.5, 0.3), (8.6, 1.4, 8.4)); r.c(h, blue, (0, 29.6, 4.3), (8.6, 9.4, 1.0)); [r.c(h, blue, (s * 4.35, 29.7, 0.6), (0.8, 9.4, 7.4)) for s in (1, -1)]; [r.c(h, blue, (s * 4.5, 29.6, -3.6), (1.0, 9.8, 1.6)) for s in (1, -1)]; r.tilt(h, blue, (0, 34.9, -3.6), (12, 0, 0), (-4.8, -0.8, -1.2), (9.6, 1.7, 1.8)); [r.c(h, silver, (s * 4.6, 29.4, -4.45), (0.7, 9.6, 0.5)) for s in (1, -1)]; r.tilt(h, silver, (0, 34.9, -4.6), (12, 0, 0), (-4.8, -0.85, -0.3), (9.6, 0.7, 0.6)); r.c(h, blue, (0, 24.6, 3.6), (8.8, 1.6, 2.4))
    p, at = h, np.array((0, 33.6, 3.6))
    for i, (L, w, a) in enumerate(((3.6, 5.4, -62), (3.4, 3.8, -44), (3.0, 2.4, -30), (2.2, 1.3, -20))): p = r.tilt(p, blue, tuple(at), (a, 0, 0), (-w / 2, -0.6, -w * 0.4), (w, L + 0.6, w * 0.8), name=f'tip{i}'); at = at + (0, L, 0)
    r.c(p, silver, (at[0], at[1] + 0.3, at[2]), (1.0, 1.0, 1.0))
    # a cloak with a moon for a clasp, and a few stars that are not sewn on
    k = r.tilt(b, dark, (0, 23.4, 3.3), (6, 0, 0), (-5.2, -19.4, -0.4), (10.4, 19.6, 0.8), name='cloak'); r.box(k, silver, (-5.2, 4.0, 2.75), (10.4, 0.7, 1.1)); [r.c(b, dark, (s * 4.0, 23.6, 0.4), (2.2, 1.6, 6.4)) for s in (1, -1)]
    for i, (x, y, s) in enumerate(((-3.4, 20, 0.8), (2.6, 21.4, 0.6), (3.6, 15.4, 0.9), (-1.2, 14.2, 0.6), (-3.8, 9.6, 0.7), (1.4, 8.4, 0.9), (0.4, 18.4, 0.5), (3.9, 7.0, 0.5))): r.tilt(k, ember(STAR, seed=560 + i, base=0.8), (x, y, 3.75), (0, 0, 45), (-s / 2, -s / 2, -0.05), (s, s, 0.3))
    r.c(b, silver, (0, 22.8, -3.2), (2.2, 2.2, 0.6)); r.c(b, blue, (0.6, 23.2, -3.45), (1.4, 1.5, 0.5)); r.c(b, silver, (0, 13.0, 0), (8.2, 1.2, 6.2)); r.c(b, silver, (0, 18.4, -3.05), (0.8, 7.4, 0.5))
    return r


STONE = ramp('141113 2a2627 48413f 6b625c 908679 b8ae9c'); SPIRIT = ramp('1a2434 34485e 5c7890 8eabc0 c0d8e4 f0fafc'); FURY = ramp('2a0a14 5c1a28 94303a c8584e f09a7c fee0c8')


def ravager():
    """a siege engine with a heart: the brow and the nose of its masters, the horns of a bull, and iron where walls would hurt it"""
    r = Fine('ravager', 3); hide_ = skin(STONE, 601, 0.54, rough=0.24); low = skin(STONE, 602, 0.34, rough=0.14); iron = metal(IRON, 603, 0.44); bright = metal(IRON, 604, 0.62); strap = leather(605, 0.4); horn_ = charred(ramp('1c1816 3e362e 6c6050 a09478 d0c6a2 f0ead0'), seed=606, base=0.56, grain=(2.4, 1.2, 2.4)); hair = charred(HAIR, seed=607, base=0.5, grain=(0.7, 5, 0.7)); cloth_ = cloth(TEAL, 608); edge = cloth(MAROON, 609); void = plain('0a0606'); tusk = ivory(610, dark=0.06); deep = plain('141012'); hoof_ = charred(HOOF, seed=611, base=0.45)
    b = r.bone('body', None, (0, 23, 2), (90, 0, 0)); t = r.bone('trunk', b, (0, 23, 2), (-90, 0, 0))
    r.c(t, hide_, (0, 27.0, 0.4), (14.6, 17.4, 15.6)); r.c(t, hide_, (0, 36.0, 0.0), (11.6, 2.4, 12.6)); r.c(t, hide_, (0, 25.4, 12.8), (12.4, 14.0, 10.4)); r.c(t, hide_, (0, 26.0, 20.2), (13.0, 14.6, 6.0)); r.c(t, low, (0, 18.0, 6), (10, 2.2, 24)); [r.c(t, hide_, (s * 6.4, 25.4, 0), (2.4, 11, 12)) for s in (1, -1)]
    # the caparison: a cloth over its back with a border, straps of leather and a rolled blanket behind the seat
    r.c(t, cloth_, (0, 33.2, 13.4), (13.6, 1.6, 9.0)); [r.tilt(t, cloth_, (s * 6.7, 33.6, 13.4), (0, 0, s * -4), (-0.4, -9.4, -4.5), (0.9, 9.6, 9.0), name=f'cloth{s}') for s in (1, -1)]; [r.box(f'cloth{s}', edge, (s * 6.7 - 0.55, 24.0, 8.8), (1.2, 1.4, 9.2)) for s in (1, -1)]; [r.box(f'cloth{s}', edge, (s * 6.7 - 0.5, 24.2, z), (1.1, 9.4, 1.0)) for s in (1, -1) for z in (8.9, 16.9)]
    r.c(t, strap, (0, 34.4, 12.6), (8.6, 1.4, 7.2)); r.tilt(t, strap, (0, 34.6, 16.2), (-14, 0, 0), (-4.2, 0, -0.6), (8.4, 3.0, 1.2)); r.tilt(t, strap, (0, 34.6, 9.2), (16, 0, 0), (-2.2, 0, -0.6), (4.4, 2.2, 1.2)); r.c(t, edge, (0, 35.4, 18.6), (9.8, 2.6, 2.6)); [r.c(t, strap, (x, 35.4, 18.6), (0.8, 2.9, 2.9)) for x in (-3, 3)]; r.c(t, strap, (0, 25.6, 10.4), (12.9, 14.8, 1.3))
    # a mane of black bristle along the hump, and a tail
    for i in range(7): z = -6.6 + 2.1 * i; L = (4.6, 6.4, 7.0, 6.4, 5.6, 4.4, 3.2)[i]; k = r.tilt(t, hair, (0, 36.8 - 0.4 * abs(i - 2), z), (-30 - 4 * i, 0, 0), (-1.0, -0.6, -1.2), (2.0, L * 0.6 + 0.6, 2.4)); r.tilt(k, hair, (0, 36.8 - 0.4 * abs(i - 2) + L * 0.55, z), (-18, 0, 0), (-0.55, -0.2, -0.8), (1.1, L * 0.55, 1.6)); [r.tilt(t, hair, (s * 2.0, 36.6, z + 0.8), (-34, 0, s * 34), (-0.7, -0.5, -0.9), (1.4, L * 0.55, 1.8)) for s in (1, -1) if i % 2 == 0 and i < 6]
    for i, (yy, z, w) in enumerate(((34.2, 21.0, 2.6), (33.0, 22.8, 2.2))): r.tilt(t, horn_, (0, yy, z), (38 - 60 * 0 + 14 * i, 0, 0), (-w / 2, -0.6, -1.0), (w, 1.8, 2.2))
    q = r.tilt(t, hide_, (0, 30, 22.8), (16, 0, 0), (-0.9, -9, -0.8), (1.8, 9.4, 1.6), name='tail'); r.c(q, hair, (0, 19.6, 22.8), (2.6, 4.4, 2.4))
    for s, side in ((-1, 'right'), (1, 'left')):
        # before: pillars, bound with iron and with the colours of the raid
        x = s * 8.0; L = r.bone(f'{side}_front_leg', None, (x, 37, -5)); r.c(L, hide_, (x, 31.4, -5), (8.2, 11.2, 8.8)); r.tilt(L, iron, (x, 36.6, -5), (0, 0, s * 12), (-4.6, -1.6, -4.8), (9.2, 2.2, 9.6)); r.tilt(L, iron, (x + s * 0.5, 34.4, -5), (0, 0, s * 20), (-4.2, -1.4, -4.5), (8.4, 1.9, 9.0)); r.horn(L, horn_, (x + s * 1.2, 37.8, -5), [(76, s * 30, 0), (14, 0, 0)], [3.0, 2.6], [2.0, 1.2], f'spike{s}_')
        r.c(L, hide_, (x, 21.6, -4.8), (7.2, 9.6, 7.6)); r.c(L, cloth_, (x, 18.8, -4.8), (7.7, 2.2, 8.1)); r.c(L, hide_, (x, 11.4, -4.8), (6.8, 11.4, 7.2)); r.c(L, iron, (x, 10.6, -4.8), (7.6, 6.4, 8.0)); [r.c(L, bright, (x, y, -4.8), (8.0, 0.9, 8.4)) for y in (13.4, 7.8)]; r.tilt(L, bright, (x, 10.6, -8.9), (0, 0, 45), (-1.3, -1.3, -0.4), (2.6, 2.6, 0.9)); r.c(L, hide_, (x, 4.2, -4.8), (7.6, 4.0, 8.0)); r.c(L, low, (x, 1.6, -4.8), (8.0, 3.0, 8.6))
        for i in (-1, 0, 1): r.tilt(L, hoof_, (x + i * 2.5, 0, -8.4), (0, i * -8, 0), (-1.15, 0, -1.8), (2.3, 2.6, 3.0))
        # behind: bent, made to push
        L = r.bone(f'{side}_hind_leg', None, (x, 37, 18)); r.c(L, hide_, (x - s * 0.4, 27.8, 17.6), (7.6, 12.4, 9.2)); r.tilt(L, hide_, (x - s * 1.0, 33.6, 17.6), (0, 0, s * 24), (-3.4, -1.6, -4.0), (6.6, 2.6, 8.0)); r.c(L, strap, (x - s * 0.4, 28.6, 17.6), (8.1, 1.4, 9.6)); r.c(L, bright, (x + s * 3.5, 28.6, 17.6), (0.8, 2.2, 2.2)); r.tilt(L, hide_, (x, 22.0, 17.0), (-16, 0, 0), (-3.4, -9.6, -3.8), (6.8, 11.0, 7.6)); r.c(L, cloth_, (x, 14.6, 19.0), (7.4, 1.8, 8.0)); r.tilt(L, hide_, (x, 13.6, 19.4), (10, 0, 0), (-3.0, -10.6, -3.2), (6.0, 11.4, 6.4)); r.c(L, low, (x, 2.2, 17.6), (7.2, 4.2, 8.0))
        for i in (-1, 0, 1): r.tilt(L, hoof_, (x + i * 2.3, 0, 14.2), (0, i * -8, 0), (-1.05, 0, -1.6), (2.1, 2.2, 2.6))
    n = r.bone('neck', None, (0, 31, 5.5)); r.c(n, hide_, (0, 27.0, -3.0), (11.0, 11.4, 19.0)); r.c(n, hair, (0, 21.6, -3.6), (4.4, 3.0, 9)); h = r.bone('head', n, (0, 15, -11.5))
    # the head: a wall with a face in it
    r.c(h, hide_, (0, 27.4, -16.4), (14.6, 14.4, 13.2)); r.c(h, hide_, (0, 34.9, -16.0), (12.4, 1.4, 11.0)); r.c(h, hide_, (0, 20.8, -16.6), (13.4, 3.4, 13.6)); r.c(h, void, (0, 18.8, -17.4), (11.8, 1.8, 13.4)); r.c(h, deep, (0, 26.8, -23.0), (13.4, 3.0, 0.8))
    for s, side in ((-1, 'right'), (1, 'left')):
        r.c(h, plain('e4e4d2'), (s * 4.0, 26.9, -23.2), (3.0, 1.7, 0.6)); r.c(h, plain('2a7a44'), (s * 3.4, 26.9, -23.35), (1.3, 1.7, 0.6)); r.tilt(h, hide_, (s * 0.3, 28.9, -23.2), (14, 0, s * -15), (0 if s > 0 else -7.4, -1.1, -1.2), (7.4, 2.4, 2.6)); r.tilt(h, hair, (s * 0.2, 28.2, -24.5), (6, 0, s * -16), (0 if s > 0 else -7.0, -0.8, -0.8), (7.0, 1.7, 1.6)); r.tilt(h, hide_, (s * 5.2, 23.8, -22.6), (0, s * -10, s * -10), (-2.0, -1.1, -1.6), (3.9, 2.2, 3.0)); r.c(h, hide_, (s * 7.0, 25.4, -15.6), (1.8, 9.0, 8.4))
        r.tilt(h, hide_, (s * 7.6, 30.4, -13.2), (0, s * 20, s * 14), (0 if s > 0 else -4.6, -1.0, -1.4), (4.6, 1.9, 3.0)); r.c(h, iron, (s * 7.2, 32.4, -18.6), (2.6, 4.8, 5.4))
        # horns: out, and then forward to where the wall is
        H = r.bone(f'{side}_horn', h, (-10 if s < 0 else 8, 29, -19.5), (63, 0, 0)); x0 = s * 8.4; p, at = H, np.array((x0, 29.4, -18.4))
        for i, (L, w, lean, fwd) in enumerate(((4.6, 4.2, 66, -34), (4.4, 3.6, -26, 8), (4.2, 2.9, -26, 10), (3.8, 2.0, -20, 12), (2.6, 1.1, -12, 12))): p = r.tilt(p, horn_ if i != 1 else horn_, tuple(at), (fwd, 0, s * lean), (-w / 2, -0.7, -w / 2), (w, L + 0.7, w), name=f'{side}_horn{i}'); at = at + (0, L, 0)
        r.box(f'{side}_horn1', bright, (x0 - 2.1, 34.6, -20.5), (4.2, 1.6, 4.2)); r.box(f'{side}_horn3', iron, (x0 - 1.4, 42.6, -19.8), (2.8, 1.2, 2.8))
    # an iron plate on the brow, with a spine
    r.tilt(h, iron, (0, 34.4, -21.6), (24, 0, 0), (-3.4, -4.6, -1.2), (6.8, 5.2, 1.6)); r.tilt(h, bright, (0, 34.2, -22.4), (24, 0, 0), (-0.8, -4.2, -1.5), (1.6, 4.8, 1.6)); r.c(h, iron, (0, 35.7, -16.4), (6.8, 1.2, 9.6)); [r.c(h, bright, (s * 2.6, 35.9, z), (1.1, 1.3, 1.1)) for s in (1, -1) for z in (-13.2, -19.6)]
    # the nose of the family, with a ring
    r.tilt(h, hide_, (0, 28.4, -23.4), (-12, 0, 0), (-1.8, -5.0, -1.6), (3.6, 5.8, 2.8)); r.tilt(h, hide_, (0, 24.0, -25.4), (12, 0, 0), (-2.3, -4.2, -2.4), (4.6, 5.0, 4.0)); r.c(h, low, (0, 19.9, -26.8), (3.6, 1.0, 3.0)); [r.c(h, bright, c_, s_) for c_, s_ in (((1.5, 18.6, -27.4), (0.7, 2.6, 0.7)), ((-1.5, 18.6, -27.4), (0.7, 2.6, 0.7)), ((0, 17.5, -27.4), (3.4, 0.7, 0.7)))]
    teeth(r, h, tusk, 0, 19.8, -23.6, 8, 1.1, 1.45, 1.7, pick=lambda i: 1.0 + 0.4 * (i in (1, 6)), deep=1.0)
    m = r.bone('mouth', h, (0, 17, -9.5)); r.c(m, hide_, (0, 15.6, -16.6), (14.0, 3.4, 14.4)); r.c(m, iron, (0, 14.8, -22.6), (9.4, 3.0, 3.0)); r.c(m, low, (0, 13.6, -16), (10, 1.2, 11)); r.c(m, plain('4a2226'), (0, 17.3, -16.4), (7.6, 0.6, 9)); teeth(r, m, tusk, 0, 17.0, -23.2, 6, 1.1, 1.7, 1.5, down=False, pick=lambda i: 0.8, deep=1.0); [r.c(m, bright, (x, 14.8, -24.2), (1.0, 1.0, 0.6)) for x in (-3.4, 0, 3.4)]
    for s in (1, -1): r.horn(m, tusk, (s * 6.0, 16.6, -21.4), [(96, s * 26, 0), (-18, s * -14, 0), (-18, 0, 0)], [3.0, 2.8, 2.2], [2.2, 1.7, 1.0], f'tusk{s}_')
    return r


def imp(name, colours, eyes, angry=False):
    """a splinter of a bad dream: the skull of an imp, a rag for a body and wings of broken glass"""
    r = Fine(name, 6); hide_ = skin(colours, 621, 0.56, rough=0.2); low = skin(colours, 622, 0.36, rough=0.14); void = plain('0a0e18' if not angry else '1a0408'); glass = ember(colours[2:], seed=623, scale=2.4, base=0.45, much=0.5); lit = ember(eyes, base=0.75); g = r.bone('root', None, (0, 26.5, 0)); h = r.bone('head', g, (0, 6.5, 0)); y = 6.5
    r.c(h, hide_, (0, y + 3.0, 0.2), (4.9, 3.5, 4.5)); r.c(h, hide_, (0, y + 4.95, 0.3), (3.9, 0.6, 3.6)); r.c(h, hide_, (0, y + 1.0, 0.5), (3.8, 1.0, 3.4)); r.c(h, void, (0, y + 2.3, -2.0), (4.4, 1.7, 0.3)); r.c(h, void, (0, y + 0.95, -1.6), (3.6, 1.1, 0.5))
    for s, side in ((-1, 'right'), (1, 'left')):
        r.c(h, lit, (s * 1.15, y + 2.35, -2.12), (1.3, 0.75, 0.3), tag='eyes'); r.tilt(h, hide_, (s * 0.1, y + 3.1, -2.1), (14, 0, s * (-16 if not angry else -24)), (0 if s > 0 else -2.6, -0.3, -0.35), (2.6, 0.8, 0.8)); r.c(h, hide_, (s * 2.1, y + 1.7, -1.7), (0.8, 1.7, 1.2))
        # ears like blades, and horns that have just begun
        e = r.tilt(h, hide_, (s * 2.3, y + 2.6, 0.3), (0, s * 24, s * -18), (0 if s > 0 else -2.4, -0.6, -0.5), (2.4, 1.3, 0.8), name=f'{side}_ear'); r.tilt(e, low, (s * 4.5, y + 2.6, 0.3), (0, 0, s * -16), (0 if s > 0 else -1.6, -0.35, -0.35), (1.6, 0.7, 0.6)); r.tilt(h, low, (s * 1.4, y + 5.0, -0.8), (-16, 0, s * 18), (-0.45, -0.2, -0.45), (0.9, 1.3, 0.9)); r.tilt(h, low, (s * 1.8, y + 6.0, -0.4), (-36, 0, s * 6), (-0.28, -0.1, -0.28), (0.56, 1.1, 0.56))
    for i in range(6): r.tilt(h, ivory(624), (-1.5 + 0.6 * i, y + 1.35, -1.95), (0, 0, 45), (-0.24, -0.24, -0.15), (0.48, 0.48, 0.3))
    j = r.bone('jaw', h, (0, y + 0.8, 0.8)); r.c(j, hide_, (0, y + 0.2, -0.6), (3.4, 0.6, 3.0)); [r.tilt(j, ivory(624), (-1.2 + 0.6 * i, y + 0.6, -1.95), (0, 0, 45), (-0.22, -0.22, -0.15), (0.44, 0.44, 0.3)) for i in range(5)]
    b = r.bone('body', g, (0, 6.5, 0)); r.c(b, hide_, (0, 5.2, 0), (3.0, 2.5, 2.0)); r.c(b, low, (0, 3.6, 0), (2.2, 1.2, 1.6)); [r.tilt(b, void, (0, 5.9 - 0.7 * i, -1.02), (0, 0, 0), (-0.9 + 0.1 * i, -0.12, -0.05), (1.8 - 0.2 * i, 0.24, 0.12)) for i in range(3)]
    # below the ribs there is only a rag, that ends in nothing
    p, at = b, np.array((0, 3.4, 0.1))
    for i, (L, w, a) in enumerate(((1.9, 2.5, 10), (1.8, 1.8, 14), (1.6, 1.1, 16), (1.4, 0.5, 18))): p = r.tilt(p, cloth(colours, 625 + i, torn=0.7), tuple(at), (a, 0, 5 * (-1) ** i), (-w / 2, -L, -w * 0.32), (w, L + 0.3, w * 0.64), name=f'rag{i}'); at = at + (0, -L + 0.2, 0)
    for s, side in ((-1, 'right'), (1, 'left')):
        A = r.bone(f'{side}_arm', b, (s * 1.75, 6.25, 0)); x = s * 2.05; r.c(A, hide_, (x, 6.0, 0), (1.3, 1.3, 1.3)); r.c(A, low, (x, 4.8, 0), (0.75, 1.6, 0.8)); r.c(A, hide_, (x, 3.7, 0), (1.1, 1.2, 1.1)); [r.box(A, low, (x - 0.5, 2.4, -0.55 + 0.4 * i), (0.75, 0.9, 0.3)) for i in range(3)]
        W = r.bone(f'{side}_wing', b, (s * 0.5, 5.5, 1.0))
        for a, L, w in ((34, 6.4, 1.5), (6, 7.0, 1.8), (-24, 5.2, 1.5)): k = r.tilt(W, glass, (s * 0.5, 4.8, 1.0), (a, 0, 0), (-0.15, -w / 2, 0), (0.3, w, L * 0.62)); r.tilt(k, glass, (s * 0.5, 4.8, 1.0 + L * 0.58), (-10, 0, 0), (-0.12, -w * 0.32, 0), (0.24, w * 0.62, L * 0.42))
    return r


def vex(): return imp('vex', SPIRIT, ramp('6ab4d8 c8f0ff ffffff'))
def vex_charging(): r = imp('vex_charging', FURY, ramp('ff6a1a ffc860 fff8d8'), angry=True); r.body_of = 'vex'; return r


def evoker_fangs():
    """two jaws of black rock that something green has woken"""
    r = Fine('evoker_fangs', 4); rock = charred(ramp('0c0b0d 1e1c20 36333a 545058 787480 a09ca6'), seed=631, base=0.46); crack = charred(ramp('0c0b0d 1e1c20 36333a 545058 787480'), (EMERALD, 6, 0.04, 0.42, 7), seed=632, base=0.42); fang = ivory(633, dark=0.02); b = r.bone('base', None, (-5, 0, -5)); r.c(b, crack, (0, -7, 0), (9.4, 10, 9.4)); r.c(b, rock, (0, -1.6, 0), (8.0, 3.0, 8.0)); r.c(b, plain('07130c'), (0, -0.2, 0), (6.2, 0.6, 6.2))
    for i in range(8): a = i * 45 + 12; q = r.bone(f'stone{i}', b, (0, -3, 0), (0, a, 0)); r.tilt(q, rock if i % 2 else crack, (0, -4 - (i % 3), -4.4), (-14 - 6 * (i % 2), 0, 8 * (i % 3 - 1)), (-1.8, -3, -0.9), (3.6, 6.2 + (i % 3), 2.0))
    for n, (px, pz), turn in (('upper_jaw', (1.5, -4.0), (0, 0, 117)), ('lower_jaw', (-1.5, 4.0), (0, 180, 243))):
        J = r.bone(n, b, (px, 0, pz), turn); X = lambda x, y, z: (px + x, y, pz + z)
        # x: 0 is the side with the teeth, y: down from the hinge to the lip
        r.c(J, crack, X(3.0, -3.4, 4), (2.8, 6.8, 7.4)); r.tilt(J, rock, X(3.2, -6.4, 4), (0, 0, 12), (-1.3, -5.0, -3.5), (2.6, 5.4, 7.0), name=f'{n}_mid'); r.tilt(f'{n}_mid', rock, X(3.2, -11.0, 4), (0, 0, 20), (-1.1, -3.8, -2.6), (2.2, 4.2, 5.2), name=f'{n}_lip'); [r.tilt(J, rock, X(4.2, -2 - 3.4 * i, 4), (0, 0, -30), (-0.6, -1.6, -1.2 + 0.2 * i), (1.6, 2.6, 2.4 - 0.4 * i)) for i in range(3)]
        for i, (y, L) in enumerate(((-3.4, 2.0), (-6.2, 2.9), (-9.0, 3.6))):
            for q in (1, -1): z = 4 + q * (3.0 - 0.35 * i); k = r.tilt(J, fang, X(2.0, y, z), (0, 0, 96 - 8 * i), (-0.75, -L * 0.6, -0.65), (1.5, L * 0.6 + 0.4, 1.3)); r.tilt(k, fang, X(2.0, y - L * 0.55, z), (0, 0, 16), (-0.45, -L * 0.55, -0.4), (0.9, L * 0.55, 0.8))
        k = r.tilt(f'{n}_lip', fang, X(2.6, -14.0, 4), (0, 0, 62), (-1.0, -3.0, -0.9), (2.0, 3.4, 1.8)); r.tilt(k, fang, X(2.6, -16.8, 4), (0, 0, 20), (-0.6, -2.4, -0.5), (1.2, 2.6, 1.0))
    return r


SHUT = {'right_arm': dict(s=(0, 0, 0)), 'left_arm': dict(s=(0, 0, 0))}; FREE = {'arms': dict(s=(0, 0, 0))}
ALL = dict(pillager=pillager, vindicator=vindicator, evoker=evoker, illusioner=illusioner, ravager=ravager, vex=vex, vex_charging=vex_charging, evoker_fangs=evoker_fangs); TAGS = dict(evoker=('heart',), illusioner=('eyes',), vex=('eyes',))
POSE = dict(pillager={**FREE, 'right_arm': dict(r=(-14, 0, 0)), 'left_arm': dict(r=(10, 0, 0))}, vindicator=SHUT, evoker=SHUT, illusioner=SHUT, vindicator2={**FREE, 'right_arm': dict(r=(-60, 0, 0)), 'left_arm': dict(r=(-20, 0, 0))}, evoker2={**FREE, 'right_arm': dict(r=(0, 0, 135)), 'left_arm': dict(r=(0, 0, -135))}, illusioner2={**FREE, 'right_arm': dict(r=(-90, -10, 0)), 'left_arm': dict(r=(-60, -20, 60))})
if __name__ == '__main__': run(ALL, sys.argv[1:], TAGS)
