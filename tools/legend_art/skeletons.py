"""The skeletons of the game, sculpted anew in the likeness of the wither: real skulls with a light in their sockets, ribs one can look through, joints, hands. Bones and places are
those of the game's own models, so that they walk, draw their bows and wear armour as they always did."""
import math, sys
from sculpt import *

IVORY = ramp('2c2822 5a5244 8c826c b9af94 dcd4ba f2edda fffdf2'); BURNT = ramp('060608 111116 1f2026 32343c 4b4e58 6e727c a4a8b0'); FROST = ramp('1c2a36 3c5464 6c8a9a 9cbac6 c8e0e8 e8f6fa ffffff')
BOG = ramp('1e2014 3e4226 6a6c44 989468 bfb88c dcd6b0 f4f0d4'); SAND = ramp('33241a 664a30 987450 c29c70 dfc095 f2dcb4 fff2d4')
SOUL = ramp('06384a 0c7c94 30d0dc a0fbf4 f4ffff'); PALE = ramp('5a4a20 b08a3a f2d27a fff0c0 fffdf4'); ICE = ramp('0c3a6a 2a7ac8 74c4f8 c8ecff ffffff'); FEN = ramp('2a4a08 5a9a14 a8e838 dcff8c fbffe0'); COAL = ramp('5a1c04 b4480a f8902a ffd078 fff6d8')
SHROUD = ramp('050508 0c0c12 171822 262836 3a3c50'); HIDE = ramp('1c100a 3a2416 5e3e26 85603e aa8458'); LINEN = ramp('4a3c2a 7c6a4c ab9870 d2c298 ece0bc'); RIME = ramp('1c2834 34485a 566e82 7f98aa a9c0ce'); MOSS = ramp('141e08 283a10 44601c 68882e 94b04c')
HORN = ramp('0c0b10 1e1c24 36333e 565260 848090 b8b4c2')


def plain(c):
    def m(f): return np.zeros(f.u.shape + (3,)) + hexc(c), np.full(f.u.shape, 255.0), None
    return m


def cloth(colours, seed, torn=0.0, top=None):
    """woven, hangs in folds; torn: how long the fringe at its end is"""
    def m(f):
        fold = noise(f.p, (1.6, 30, 1.6), seed); w = ((f.i + f.j) % 2 - 0.5) * 0.05; rgb, a, _ = tone(f, 0.5 + 0.5 * (fold - 0.5) + w + 0.12 * (noise(f.p, 1.4, seed + 1) - 0.5), colours, ao=0.12)
        if torn:
            lo = f.lo[1]; cut = lo + torn * noise(np.stack([f.x * 1.0, 0 * f.x, f.z * 1.0], -1), 0.8, seed + 2); a = np.where(f.y < cut, 0.0, 255.0)
        return rgb, a, None
    return m


def skull(r, c, bone, soul, teeth, dark='050507', gap=None, king=False):
    """brow, cheeks, sockets with a light inside, a nose, teeth and a jaw; as the wither has them"""
    x0, y0, z0 = c; h = 'head'; void = plain(dark); lit = ember(soul, scale=0.8, base=0.72, much=0.4)
    r.c(h, bone, (x0, y0 + 1.15, z0 + 0.35), (8, 5.7, 7.3)); r.c(h, bone, (x0, y0 + 4.1, z0 + 0.5), (6.6, 0.7, 6)); r.c(h, bone, (x0, y0 - 1.9, z0 + 1.0), (6.4, 1.7, 5.2)); r.c(h, void, (x0, y0 - 0.9, z0 - 2.5), (6.4, 1.9, 1.4))
    for q in (1, -1):
        r.tilt(h, bone, (x0 + q * 0.2, y0 + 0.85, z0 - 3.35), (14, 0, q * -13), (0 if q > 0 else -4.4, -0.5, -1.0), (4.4, 1.35, 2.0))
        r.c(h, bone, (x0 + q * 3.25, y0 - 1.0, z0 - 2.4), (1.6, 2.9, 2.9)); r.c(h, bone, (x0 + q * 3.95, y0 + 0.6, z0 + 0.6), (0.5, 3.2, 4.6))
        if king: r.c(h, lit, (x0 + q * 1.9, y0 - 0.35, z0 - 3.2), (1.75, 1.2, 0.5), tag='eyes')
        else: r.c(h, void, (x0 + q * 1.9, y0 - 0.35, z0 - 3.22), (2.7, 2.2, 0.36)); r.tilt(h, void, (x0 + q * 2.3, y0 - 1.3, z0 - 3.22), (0, 0, q * 24), (-0.8, -0.5, -0.18), (1.6, 0.9, 0.36)); r.c(h, lit, (x0 + q * 1.85, y0 - 0.3, z0 - 3.33), (0.8, 0.7, 0.3), tag='eyes')
    r.c(h, bone, (x0, y0 - 0.2, z0 - 3.3), (0.9, 1.9, 0.9)); [r.tilt(h, void, (x0 + q * 0.36, y0 - 1.45, z0 - 3.42), (0, 0, q * -22), (-0.28, -0.55, -0.2), (0.56, 1.1, 0.4)) for q in (1, -1)]; r.c(h, bone, (x0, y0 - 2.2, z0 - 2.9), (4.9, 0.75, 1.7)); r.c(h, void, (x0, y0 - 3.0, z0 - 1.4), (4.6, 1.5, 3.6))
    for i in range(6):
        if i == gap: continue
        t = (0.8 + 0.5 * (i in (1, 4))); r.box(h, teeth, (x0 + (i - 2.5) * 0.8 - 0.28, y0 - 2.5 - t, z0 - 3.6), (0.56, t, 0.55))
    j = r.bone('jaw', h, (x0, y0 - 2.3, z0 + 1.7)); r.c(j, bone, (x0, y0 - 4.15, z0 - 1.1), (5.3, 0.8, 4.9)); r.tilt(j, bone, (x0, y0 - 4.1, z0 - 3.3), (16, 0, 0), (-1.0, -0.6, -0.5), (2.0, 1.1, 1.0))
    for q in (1, -1): r.c(j, bone, (x0 + q * 2.75, y0 - 3.0, z0 + 0.7), (0.9, 2.6, 1.9))
    for i in range(5): r.box(j, teeth, (x0 + (i - 2) * 0.9 - 0.27, y0 - 3.8, z0 - 3.4), (0.54, 0.5 + 0.4 * (i in (0, 4)), 0.5))


def rib(r, plain_, y, w, s, front, drop=0.0, broken=False):
    """one rib: out from the spine, forward, and in to the breastbone"""
    a = r.tilt('body', plain_, (s * 0.7, y, 1.35), (0, s * 12, s * -8), (0 if s > 0 else -w, -0.45, -0.5), (w, 0.9, 1.0)); ex = s * (0.7 + w)
    b = r.tilt(a, plain_, (ex, y, 1.2), (0, 0, s * -8), (-0.45, -0.42, -3.1), (0.9, 0.84, 3.6))
    if not broken: r.tilt(b, plain_, (ex, y - drop, -1.7), (0, s * 62, 0), (-0.4, -0.4, -front), (0.8, 0.8, front + 0.2))


def bones(name, colours, soul, veins=None, arm=5.0, seed=3, gap=None, broken=None, heart=None):
    r = Fine(name, 4); bone = charred(colours, veins, seed=seed, base=0.56, rough=0.26); thin = charred(colours, seed=seed + 9, base=0.52, rough=0.26); teeth = ivory(seed=seed, dark=0.14)
    r.bone('head', None, (0, 24, 0)); r.bone('hat', 'head', (0, 24, 0)); skull(r, (0, 28, 0), bone, soul, teeth, gap=gap, king=heart is not None)
    # the trunk: a spine, five pairs of ribs, collarbones, a breastbone and a pelvis
    r.bone('body', None, (0, 24, 0))
    for i in range(8): y = 23.3 - i * 1.42; k = 1.0 - 0.03 * abs(i - 5); r.c('body', bone, (0, y, 1.3), (1.9 * k, 1.05, 1.7 * k)); r.c('body', thin, (0, y - 0.7, 1.3), (1.2, 0.5, 1.1)); r.tilt('body', thin, (0, y, 2.0), (26, 0, 0), (-0.3, -0.3, 0), (0.6, 0.6, 1.1))
    for i, (w, front) in enumerate(((2.5, 2.3), (3.0, 2.5), (3.1, 2.5), (2.9, 1.9), (2.4, 0.9))):
        for s in (1, -1): rib(r, thin, 21.7 - i * 1.55, w, s, front, broken=broken == (i, s))
    r.c('body', bone, (0, 19.9, -1.95), (1.3, 4.4, 0.7)); r.c('body', bone, (0, 22.3, -1.8), (2.2, 0.9, 0.9))
    for s in (1, -1):
        r.tilt('body', bone, (s * 0.6, 22.7, -1.4), (0, s * -16, s * 5), (0 if s > 0 else -arm + 1.4, -0.42, -0.45), (arm - 1.4, 0.84, 0.9)); r.tilt('body', bone, (s * 2.6, 21.6, 2.05), (0, 0, s * -10), (-1.3, -1.5, -0.3), (2.6, 3, 0.55))
        r.tilt('body', bone, (s * 0.7, 12.9, 1.0), (0, s * 14, s * 16), (0 if s > 0 else -3.0, -0.9, -1.0), (3.0, 1.8, 1.9)); r.c('body', thin, (s * 1.5, 11.9, -0.6), (1.4, 0.8, 1.5))
    r.c('body', bone, (0, 12.5, 1.2), (2.2, 2.2, 1.8)); r.c('body', thin, (0, 11.9, -1.1), (1.7, 0.7, 0.8))
    if heart is not None: r.c('body', ember(heart, scale=1, base=0.6, much=0.6), (0, 19.2, -0.2), (1.7, 2.3, 1.5), tag='heart')
    for s, side in ((-1, 'right'), (1, 'left')):
        # arm: shoulder, one bone, elbow, two bones, hand
        x = s * arm; A = r.bone(f'{side}_arm', None, (x, 22, 0)); r.c(A, bone, (x, 23.0, 0), (2.1, 1.9, 2.1)); r.c(A, bone, (x, 20.3, 0), (1.25, 4.4, 1.25)); r.c(A, bone, (x, 17.7, 0.1), (1.75, 1.35, 1.7))
        for q in (1, -1): r.c(A, thin, (x + q * 0.42, 15.4, 0), (0.62, 3.8, 0.9))
        r.c(A, bone, (x, 13.4, 0), (1.7, 0.7, 1.5)); r.c(A, bone, (x, 12.7, 0), (1.6, 0.9, 2.0))
        for i in range(3): r.box(A, thin, (x - 0.35 - s * 0.45, 11.0 + 0.15 * (i == 1), -0.95 + i * 0.68), (0.55, 1.4, 0.5))
        r.box(A, thin, (x - 0.3 - s * 0.6, 11.6, -1.35), (0.5, 1.2, 0.5))
        # leg: hip, thigh, knee, two bones, foot
        x = s * 2.0; L = r.bone(f'{side}_leg', None, (x, 12, 0)); r.c(L, bone, (x, 11.3, 0), (2.0, 1.4, 2.0)); r.c(L, bone, (x, 8.9, 0), (1.35, 4, 1.4)); r.c(L, bone, (x, 6.4, 0), (1.9, 1.4, 1.9)); r.c(L, thin, (x, 6.5, -1.05), (1.1, 1.0, 0.5))
        r.c(L, bone, (x - s * 0.2, 3.6, -0.1), (0.95, 4.6, 1.0)); r.c(L, thin, (x + s * 0.6, 3.6, 0.35), (0.5, 4.4, 0.55)); r.c(L, bone, (x, 1.3, 0.2), (1.7, 1.1, 1.9)); r.c(L, bone, (x, 0.45, -0.7), (1.9, 0.9, 2.6))
        for i in (-1, 0, 1): r.box(L, thin, (x + i * 0.62 - 0.25, 0, -2.9 + 0.25 * abs(i)), (0.5, 0.6, 1.1))
    return r, bone, thin


def skeleton():
    r, bone, thin = bones('skeleton', IVORY, PALE, seed=3, gap=3, broken=(3, 1)); belt = charred(HIDE, seed=70, base=0.5)
    # it was an archer once: a belt over the ribs and a quiver on its back
    r.tilt('body', belt, (0, 18.4, -2.45), (0, 0, 38), (-5.0, -0.5, -0.2), (10, 1.0, 0.45)); r.tilt('body', belt, (0, 18.6, 2.5), (0, 0, -38), (-4.8, -0.5, -0.2), (9.6, 1.0, 0.45)); r.tilt('body', charred(ramp('4a3a14 8a6e24 c8a63c f0d878'), seed=71), (0.6, 18.9, -2.8), (0, 0, 38), (-0.8, -0.8, -0.1), (1.6, 1.6, 0.4))
    q = r.tilt('body', belt, (-1.2, 18.4, 3.9), (0, 0, -24), (-1.4, -4.4, -1.3), (2.8, 8.4, 2.6), name='quiver'); r.c(q, charred(HIDE, seed=72, base=0.36), (-1.2, 22.4, 3.9), (3.2, 0.7, 3.0)); r.c(q, charred(HIDE, seed=72, base=0.36), (-1.2, 14.6, 3.9), (3.0, 0.6, 2.8))
    for i, (x, z, h) in enumerate(((-1.8, 3.5, 2.6), (-0.7, 4.3, 3.0), (-1.0, 3.2, 2.1))): r.c(q, charred(HIDE, seed=75, base=0.6), (x, 22.6 + h / 2, z), (0.4, h, 0.4)); r.c(q, cloth(ramp('8a8a90 b8b8c0 dcdce4 ffffff'), 76 + i), (x, 22.8 + h, z), (0.25, 1.3, 1.1)); r.c(q, cloth(ramp('8a8a90 b8b8c0 dcdce4 ffffff'), 76 + i), (x, 22.8 + h, z), (1.1, 1.3, 0.25))
    return r


def wither_skeleton():
    r, bone, thin = bones('wither_skeleton', BURNT, SOUL, veins=(SOUL, 4, 0.035, 0.36, 7), seed=41, heart=SOUL)
    def horn(lo, L, ax=2, glow=0.85): return spike(HORN, SOUL[1:], axis=ax, lo=lo, length=L, glow=glow, rings=1.1)
    # the horns of its king, only smaller, and the beginning of a crown
    for s in (1, -1):
        r.horn('head', horn(0.4, 5), (s * 3.3, 31.0, 0.4), [(30, s * 40, 0), (18, s * -28, 0), (16, s * -18, 0)], [2.4, 2.2, 2.0], [1.5, 1.1, 0.7], f'horn{s}')
        r.horn('head', horn(-1.5, 3), (s * 1.6, 31.9, -1.6), [(66, s * 8, 0)], [2.3], [0.9], f'crown{s}')
        # plates and spikes on its shoulders
        A = f'{"left" if s > 0 else "right"}_arm'; r.tilt(A, bone, (s * 5.0, 23.5, 0), (0, 0, s * -16), (-1.7, -0.4, -1.8), (3.4, 1.0, 3.6)); r.horn(A, horn(0.2, 3), (s * 5.6, 24.0, 0.2), [(62, s * 34, 0)], [2.6], [1.0], f'shoulder{s}')
    r.horn('head', horn(-1.9, 3.4), (0, 32.1, -1.9), [(70, 0, 0)], [2.9], [1.05], 'crown0')
    # what is left of a cloak and of a skirt
    for i, (x, w, L) in enumerate(((-2.6, 3.0, 13), (0.3, 3.2, 15), (3.0, 2.8, 12))): r.tilt('body', cloth(SHROUD, 60 + i, torn=4.5), (x, 22.9, 2.75), (-6 - 2 * i, 0, x * 0.6), (-w / 2, -L, 0), (w, L, 0), name=f'cloak{i}')
    r.tilt('body', cloth(SHROUD, 66, torn=3), (0, 13.6, -2.1), (3, 0, 0), (-2.0, -7, 0), (4, 7, 0), name='skirt0'); r.c('body', charred(SHROUD, seed=67, base=0.6), (0, 13.6, 0.2), (6.0, 1.0, 4.5))
    return r


def stray():
    r, bone, thin = bones('stray', FROST, ICE, seed=81, gap=1); ice = ember(ICE, scale=1.2, base=0.55, much=0.4); rime = cloth(RIME, 82)
    # a hood and a scarf that froze to it
    r.c('head', cloth(RIME, 83), (0, 32.35, 0.8), (8.6, 0.9, 7.4)); r.c('head', cloth(RIME, 84), (0, 29.3, 4.35), (8.6, 7.0, 0.9)); [r.c('head', cloth(RIME, 85), (s * 4.35, 29.6, 1.6), (0.8, 6.4, 5.6)) for s in (1, -1)]
    r.c('body', cloth(RIME, 86), (0, 23.4, 0.1), (6.4, 1.8, 5.4)); r.tilt('body', cloth(RIME, 87, torn=3), (2.0, 22.8, -2.7), (4, 0, -6), (-1.3, -8, 0), (2.6, 8, 0), name='scarf'); r.tilt('body', cloth(RIME, 88, torn=4), (0, 23.0, 2.9), (-7, 0, 0), (-4, -13, 0), (8, 13, 0), name='cape')
    for i, (x, L) in enumerate(((-2.2, 1.7), (-0.9, 2.5), (0.6, 1.9), (2.0, 1.4))): r.box('jaw', ice, (x - 0.25, 24 - L - 0.1, -2.9), (0.5, L, 0.5))
    for s, side in ((-1, 'right'), (1, 'left')):
        for i, L in enumerate((2.4, 1.6)): r.tilt(f'{side}_arm', ice, (s * 5.0, 16.6 - i * 1.5, 0.9), (-24, 0, 0), (-0.3, -L, -0.3), (0.6, L, 0.6))
        r.c(f'{side}_leg', cloth(RIME, 89, torn=1.4), (s * 2.0, 4.0, 0), (2.4, 4.0, 2.4))
    return r


def bogged():
    r, bone, thin = bones('bogged', BOG, FEN, seed=91, gap=4, broken=(2, -1)); moss = cloth(MOSS, 92); vine = cloth(MOSS, 93)
    r.c('head', cloth(MOSS, 94), (-0.6, 32.4, 0.6), (7.0, 0.8, 6.6)); r.c('head', cloth(MOSS, 95, torn=2.6), (0, 30.3, 4.25), (7.6, 4.6, 0.5)); r.c('head', cloth(MOSS, 96, torn=2.2), (-4.25, 30.6, 1.0), (0.5, 4.2, 5)); r.c('head', moss, (2.4, 32.3, -2.0), (2.6, 0.6, 2.4))
    m = r.bone('mushrooms', 'head', (0, 24, 0)); stem = charred(LINEN, seed=97, base=0.7)
    def cap(c, seed):
        def f_(f):
            rgb, a, _ = tone(f, 0.55 + 0.2 * (noise(f.p, 1.2, seed) - 0.5), c); s = noise(f.p, 1.0, seed + 1) > 0.72; return np.where(s[..., None], np.array([240.0, 232, 214]), rgb), a, None
        return f_
    RED = ramp('4a0c0c 8a1a16 c83226 ee6248'); BROWN = ramp('2e1c10 5a3a20 8a6034 b48a54')
    for x, y, z, h, w, c in ((2.2, 32.4, -1.4, 2.2, 3.0, RED), (-2.4, 32.7, 1.6, 1.6, 2.4, RED), (0.4, 32.6, 2.4, 1.2, 1.9, BROWN)): r.c(m, stem, (x, y + h / 2, z), (0.9, h, 0.9)); r.c(m, cap(c, 98), (x, y + h + 0.5, z), (w, 1.1, w)); r.c(m, cap(c, 99), (x, y + h + 1.25, z), (w * 0.62, 0.6, w * 0.62))
    r.tilt(m, stem, (-4.2, 27.4, 1.0), (0, 0, 70), (-0.35, 0, -0.35), (0.7, 1.3, 0.7)); r.tilt(m, cap(BROWN, 100), (-5.4, 27.8, 1.0), (0, 0, 70), (-1, 0, -1), (2, 0.8, 2))
    r.c('body', cloth(MOSS, 101, torn=2), (-1.7, 22.2, 2.6), (4.4, 3.4, 0.6)); r.tilt('body', vine, (0, 18, -2.3), (0, 0, -34), (-4.6, -0.35, -0.2), (9.2, 0.7, 0.5)); r.tilt('body', cloth(MOSS, 102, torn=3.5), (2.6, 21.6, -2.0), (6, 0, 4), (-0.8, -8, 0), (1.6, 8, 0), name='vine0'); r.tilt('body', cloth(MOSS, 103, torn=3), (-1, 13.0, -1.7), (4, 0, 0), (-1.6, -6, 0), (3.2, 6, 0), name='vine1')
    for s, side in ((-1, 'right'), (1, 'left')): r.c(f'{side}_arm', cloth(MOSS, 104 + s, torn=1.8), (s * 5.0, 21.9, 0), (2.5, 3.2, 2.5)); r.c(f'{side}_leg', cloth(MOSS, 107 + s, torn=1.5), (s * 2.0, 2.0, 0.1), (2.3, 3.4, 2.4))
    return r


def parched():
    r, bone, thin = bones('parched', SAND, COAL, seed=111, arm=5.5, gap=2); wrap = cloth(LINEN, 112)
    # strips of linen, wound once and loose for a long time
    r.tilt('head', wrap, (0, 30.8, 0.2), (0, 0, 7), (-4.3, -0.8, -4.0), (8.6, 1.6, 8.2)); r.tilt('head', cloth(LINEN, 113), (0, 28.9, 0.6), (0, 0, -9), (-4.35, -0.6, -2.2), (8.7, 1.2, 6.4)); r.tilt('head', cloth(LINEN, 114, torn=3), (3.2, 30.4, 4.4), (-10, 0, 6), (-0.8, -7, 0), (1.6, 7, 0), name='strip0')
    for i, (y, a, w) in enumerate(((21.3, 9, 7.4), (19.0, -12, 7.6), (15.2, 8, 4.4), (13.4, -6, 6.2))): r.tilt('body', cloth(LINEN, 115 + i), (0, y, 0), (0, 0, a), (-w / 2, -0.75, -2.5 if w > 5 else -0.6), (w, 1.5, 5.2 if w > 5 else 3.2))
    r.tilt('body', cloth(LINEN, 120, torn=3), (-2.4, 13.2, -2.5), (4, 0, 4), (-0.9, -8, 0), (1.8, 8, 0), name='strip1'); r.tilt('body', cloth(LINEN, 121, torn=3), (1.8, 20.6, 2.8), (-9, 0, -5), (-1, -10, 0), (2, 10, 0), name='strip2')
    for s, side in ((-1, 'right'), (1, 'left')):
        for i, (y, a) in enumerate(((19.8, 8), (16.0, -9), (14.0, 6))): r.tilt(f'{side}_arm', cloth(LINEN, 122 + i), (s * 5.5, y, 0), (0, 0, s * a), (-1.05, -0.55, -1.05), (2.1, 1.1, 2.1))
        for i, (y, a) in enumerate(((9.2, -8), (4.2, 9), (2.4, -7))): r.tilt(f'{side}_leg', cloth(LINEN, 126 + i), (s * 2.0, y, 0), (0, 0, s * a), (-1.1, -0.6, -1.1), (2.2, 1.2, 2.2))
        r.tilt(f'{side}_arm', cloth(LINEN, 130, torn=2), (s * 5.5, 14.0, 1.1), (-14, 0, 0), (-0.5, -4.4, 0), (1, 4.4, 0), name=f'loose{s}')
    return r


ALL = dict(skeleton=skeleton, wither_skeleton=wither_skeleton, stray=stray, bogged=bogged, parched=parched)
if __name__ == '__main__':
    if len(sys.argv) > 1:
        out = Image.new('RGB', (420 * 3, 560 * len(ALL)))
        for j, (n, f) in enumerate(ALL.items()):
            r = f(); r.settle(); r.paint(); q = dict(size=(420, 560))
            for i, (a, e, z, c) in enumerate(((26, 8, 15.5, (0, 16, 0)), (208, 10, 15.5, (0, 16, 0)), (24, 4, 36, (0, 28, 0)))): out.paste(r.render(a, e, (420, 560), zoom=z, center=c), (420 * i, 560 * j))
        out.save(sys.argv[1])
    for n, f in ALL.items(): r = f(); r.save(tags=('eyes', 'heart') if n == 'wither_skeleton' else ('eyes',)); print(n, r.tex, len(r.boxes))
