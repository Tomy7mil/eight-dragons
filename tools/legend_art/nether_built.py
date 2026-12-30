"""Those that somebody has built: of iron, of copper and of snow."""
from nether_kit import *

CAST = ramp('2c2826 524b47 80776f b0a79c d8d0c3 f4eee2'); RUST = ramp('2a120a 542614 843e1e b0602e d48c50'); JOINT = ramp('0c0b0c 1c1a1b 322f30 4e4a4a 6e6867'); LEAF = ramp('0e2208 1f4210 3a6c1c 5e9a2c 96c850'); POPPY = ramp('5a0808 a01410 dc2c1c ff6a48'); HEARTH = ramp('b4480a f8902a ffd078 fff6d8')


def plate(seed, base=0.56):
    """cast iron painted by the weather: rust only gathers low, where the water stays"""
    m, rust = metal(CAST, seed, base, worn=0.14, scratch=0), metal(RUST, seed + 1, 0.5, worn=0, scratch=0)
    def f_(f):
        rgb, a, _ = m(f); q = rust(f)[0]; low = smooth(0.5, 0.0, (f.y - f.lo[1]) / 2.2) if f.side not in 'ud' else 0 * f.y; w = np.clip(low * (noise(f.p, (0.7, 3, 0.7), seed + 5) - 0.42) * 3.2, 0, 0.72)[..., None]; return rgb * (1 - w) + q * w, a, None
    f_.cast = True; return f_


def flower(r, bone, at, turn, colours, size=1.0):
    q = r.tilt(bone, plain('2f5a18'), at, turn, (-0.2, -0.2, -0.2), (0.4, 1.2 * size, 0.4)); x, y, z = at; m = charred(colours, seed=77, base=0.6)
    for i in range(4): r.tilt(q, m, (x, y + 1.1 * size, z), (0, 90 * i + 45, 0), (-0.55 * size, -0.1, 0.1 * size), (1.1 * size, 0.4, 1.1 * size))
    r.c(q, plain('1a1008' if colours is POPPY else 'e8a01c'), (x, y + 1.4 * size, z), (0.8 * size, 0.5, 0.8 * size))


def vine(r, bone, points, seed, wide=0.7, leaves=True):
    """a stem from point to point, leaves on both sides"""
    m = charred(LEAF, seed=seed, base=0.36); leaf = charred(LEAF, seed=seed + 1, base=0.62, rough=0.2)
    for k, (a, b) in enumerate(zip(points, points[1:])):
        d = np.array(b) - a; L = float(np.linalg.norm(d)); ang = math.degrees(math.atan2(d[0], -d[1])); n = r.tilt(bone, m, tuple(a), (0, 0, -ang), (-wide / 2, -L, -0.25), (wide, L, 0.5))
        for i in range(int(L / 1.5)):
            s = 1 if (i + k) % 2 else -1; r.tilt(n, leaf, (a[0], a[1] - 0.9 - 1.5 * i, a[2]), (12, 0, s * -38), (-0.1 if s > 0 else -1.7, -0.6, -0.45), (1.8, 1.3, 0.4))


def iron_golem(name='iron_golem'):
    """the patience of a village, cast in iron: a stove for a heart, a face like that of the people who made it, and poppies for the children"""
    r = Fine(name, 4); iron = plate(801); light = plate(802, 0.68); dark = metal(JOINT, 803, 0.5); band = metal(JOINT, 804, 0.7); rivet = metal(CAST, 805, 0.8); void = plain('0a0605'); fire = ember(HEARTH, seed=806, base=0.55, much=0.6)
    # head: a helmet with the features of a villager
    h = r.bone('head', None, (0, 31, -2)); z = -3.5; r.c(h, iron, (0, 38.6, z), (7.8, 8.2, 7.4)); r.c(h, light, (0, 43.0, z), (6.4, 0.8, 6.2)); r.c(h, iron, (0, 34.4, z - 0.1), (6.8, 1.8, 6.8)); r.c(h, dark, (0, 32.8, z + 0.6), (5.2, 1.6, 4.8)); r.c(h, void, (0, 38.4, z - 3.6), (6.8, 2.2, 0.6))
    r.c(h, light, (0, 40.4, z - 3.7), (8.4, 1.8, 1.6)); [r.tilt(h, light, (s * 0.2, 39.9, z - 4.2), (10, 0, s * -7), (0 if s > 0 else -4.1, -0.55, -0.5), (4.1, 1.2, 1.2)) for s in (1, -1)]
    for s in (1, -1): r.c(h, ember(ramp('6a1c08 c04a14 f8902a ffd890'), base=0.6), (s * 2.0, 38.2, z - 3.85), (1.5, 1.1, 0.4), tag='eyes'); r.c(h, iron, (s * 3.2, 36.4, z - 3.4), (1.7, 2.2, 1.2)); r.c(h, band, (s * 4.0, 38.4, z + 0.4), (0.9, 3.0, 3.0)); r.c(h, rivet, (s * 4.4, 38.4, z + 0.4), (0.6, 1.2, 1.2)); [r.c(h, rivet, (s * 3.4, 42.0, z + q), (1.0, 0.7, 0.7)) for q in (-2.4, 2.4)]
    r.tilt(h, light, (0, 39.4, z - 4.0), (-14, 0, 0), (-0.9, -4.0, -1.0), (1.8, 4.6, 1.6)); r.c(h, light, (0, 34.6, z - 5.0), (2.2, 2.6, 1.9)); r.c(h, dark, (0, 34.9, z - 3.55), (4.4, 0.5, 0.4)); r.c(h, band, (0, 38.6, z + 3.8), (3.4, 6.0, 0.7))
    # breast: two plates over a barrel, with the door of a stove between them
    b = r.bone('body', None, (0, 31, 0)); r.c(b, dark, (0, 27, -0.4), (15.6, 11.2, 9.0)); r.c(b, iron, (0, 31.0, -0.3), (16.8, 3.4, 10.2)); r.c(b, light, (0, 32.6, -0.3), (12.6, 1.0, 8.6)); r.c(b, dark, (0, 33.0, -1.6), (7.0, 1.4, 6.4))
    for s in (1, -1):
        r.tilt(b, iron, (s * 5.4, 27.6, -5.2), (4, s * 7, 0), (-2.9, -4.6, -0.9), (5.8, 8.6, 1.9)); r.tilt(b, iron, (s * 8.0, 26.8, -0.4), (0, 0, s * 3), (-1.0, -5.4, -4.6), (1.9, 10.6, 9.2)); r.c(b, band, (s * 5.4, 23.4, -5.6), (6.2, 1.1, 1.6)); [r.c(b, rivet, (s * x, y, -6.35), (0.8, 0.8, 0.6)) for x, y in ((3.4, 30.8), (7.3, 30.8), (7.3, 25.0))]
        r.tilt(b, iron, (s * 4.2, 27.0, 4.5), (0, s * 6, 0), (-3.9, -5.4, -0.6), (7.8, 10.4, 1.6))
    r.c(b, band, (0, 26.9, 4.9), (1.8, 10, 1.4)); [r.c(b, rivet, (0, y, 5.8), (1.0, 1.0, 0.5)) for y in (30.4, 27, 23.6)]
    r.c(b, void, (0, 26.8, -5.2), (4.8, 5.6, 1.0)); r.c(b, fire, (0, 26.4, -5.5), (4.0, 4.6, 0.6), tag='heart'); r.c(b, band, (0, 29.9, -5.9), (6.0, 1.2, 1.4)); r.c(b, band, (0, 23.7, -5.9), (6.0, 1.2, 1.4)); [r.c(b, band, (s * 2.6, 26.8, -5.9), (0.9, 5.6, 1.3)) for s in (1, -1)]; [r.c(b, dark, (x, 26.8, -6.0), (0.55, 5.4, 0.7)) for x in (-1.2, 0, 1.2)]
    # waist: rings, a belt, a plate in front
    r.c(b, dark, (0, 19.4, -0.1), (8.0, 4.6, 5.2)); [r.c(b, band, (0, y, -0.1), (9.0, 1.0, 6.0)) for y in (20.4, 18.8)]; r.c(b, iron, (0, 16.4, 0), (10.6, 2.6, 6.6)); r.tilt(b, iron, (0, 17.2, -3.3), (6, 0, 0), (-2.0, -4.4, -0.6), (4.0, 5.0, 1.2)); r.c(b, rivet, (0, 16.4, -4.0), (1.4, 1.4, 0.6))
    for s, side in ((-1, 'right'), (1, 'left')):
        x = s * 11.1; A = r.bone(f'{side}_arm', None, (0, 31, 0)); r.c(A, dark, (x - s * 0.6, 29.4, 0), (4.4, 5.6, 5.2)); r.tilt(A, iron, (x, 32.4, 0), (0, 0, s * 10), (-2.9, -2.2, -3.6), (5.6, 3.4, 7.2)); r.tilt(A, light, (x + s * 0.3, 30.2, 0), (0, 0, s * 16), (-2.5, -1.8, -3.3), (5.0, 2.4, 6.6)); r.c(A, rivet, (x + s * 0.8, 34.0, 0), (1.6, 0.9, 1.6))
        r.c(A, dark, (x, 24.6, 0), (3.0, 7.0, 3.4)); [r.c(A, band, (x + q * 1.5, 24.6, 0.9 * q), (0.8, 6.8, 1.0)) for q in (1, -1)]; r.c(A, band, (x, 20.6, 0), (4.4, 2.8, 4.8)); r.c(A, rivet, (x + s * 2.3, 20.6, 0), (0.6, 1.6, 1.6))
        r.c(A, iron, (x, 14.2, 0), (5.0, 10.6, 6.4)); r.c(A, light, (x + s * 0.5, 14.4, 0), (5.0, 7.0, 5.0)); r.c(A, band, (x, 18.6, 0), (5.5, 1.2, 6.9)); r.c(A, band, (x, 10.0, 0), (5.5, 1.4, 6.9)); [r.c(A, rivet, (x, 18.6, q * 3.6), (0.8, 0.8, 0.5)) for q in (1, -1)]
        r.c(A, dark, (x, 8.0, 0), (4.0, 2.8, 5.4)); r.c(A, iron, (x + s * 0.6, 7.8, 0), (3.8, 2.8, 6.0))
        for i in range(3): r.box(A, iron, (x - 1.2 + s * 0.8, 3.6 + 0.3 * (i != 1), -3.0 + 2.05 * i), (2.4, 3.6, 1.8)); r.box(A, band, (x - 1.3 + s * 0.8, 5.6, -3.05 + 2.05 * i), (2.6, 0.7, 1.9))
        r.tilt(A, iron, (x - s * 1.6, 8.0, -2.2), (-6, 0, s * 8), (-0.9, -4.0, -1.0), (1.8, 4.2, 2.0))
        x = 4.5 if s > 0 else -4.5; L = r.bone(f'{side}_leg', None, (5 if s > 0 else -4, 13, 0)); r.c(L, dark, (x, 13.4, -0.4), (4.4, 4.6, 4.2)); r.c(L, iron, (x, 11.8, -0.5), (5.8, 5.6, 5.2)); r.c(L, band, (x, 8.4, -0.5), (4.8, 1.6, 4.6)); r.c(L, light, (x, 8.6, -3.0), (3.8, 2.6, 1.0)); r.c(L, rivet, (x, 8.6, -3.6), (1.2, 1.2, 0.5)); r.c(L, iron, (x, 5.0, -0.5), (5.4, 5.2, 5.0)); r.c(L, light, (x, 5.2, -3.1), (2.2, 4.6, 0.7)); r.c(L, band, (x, 2.6, -0.5), (6.0, 1.2, 5.6)); r.c(L, iron, (x, 1.1, -0.9), (6.0, 2.2, 6.4))
    # what grew on it while it stood watch
    vine(r, b, [(-6.4, 33.2, -6.6), (-4.6, 29.2, -6.7), (-6.6, 25.4, -6.8), (-5.2, 21.6, -6.6)], 811); vine(r, b, [(-6.8, 33.0, 5.6), (-4.0, 28.2, 6.0), (-5.4, 22.6, 6.0)], 813); vine(r, 'left_leg', [(6.6, 13.2, -3.6), (5.4, 9.4, -4.0), (6.2, 5.8, -3.8)], 815); vine(r, 'right_arm', [(-12.0, 33.4, -3.9), (-10.6, 29.8, -3.7), (-11.8, 26.6, -2.4)], 817)
    flower(r, b, (-6.0, 32.8, -5.0), (-30, 0, 14), POPPY, 1.5); flower(r, b, (-5.0, 27.0, -6.6), (-80, 0, 0), POPPY, 1.1); flower(r, 'right_arm', (-11.6, 34.2, -1.6), (-10, 0, -12), ramp('8a5a08 d89a10 f8d030 fff09a'), 1.2); flower(r, 'left_leg', (5.6, 8.0, -4.0), (-80, 0, 10), ramp('8a5a08 d89a10 f8d030 fff09a'), 1.0); flower(r, h, (2.6, 43.2, -1.6), (-6, 0, 16), POPPY, 1.3)
    return r


def cracks(level):
    """the same body, but only the cracks in it"""
    r = iron_golem(f'iron_golem_cracks_{level}'); r.body_of = 'iron_golem'; much = dict(low=0.42, medium=0.56, high=0.78)[level]
    none = lambda f: (np.zeros(f.u.shape + (3,)), np.zeros(f.u.shape), None)
    def m(f):
        n1, n2, w = noise(f.p, 5.0, 851), noise(f.p, 3.1, 852), noise(f.p, 9.0, 853); line = np.minimum(np.abs(n1 - 0.5), np.abs(n2 - 0.5) + 0.01); t = smooth(1 - much, 1.12 - much, w) * 0.034; on = line < t; return np.zeros(on.shape + (3,)) + hexc('0c0806'), np.where(on, 255.0, 0.0), None
    for b in r.boxes: b['mat'] = m if getattr(b['mat'], 'cast', False) else none
    r.decals = []; return r


# ---- copper

COPPER = {'': ('4a1c10 8c3e24 c86a44 ee9c70 ffcaa0 ffe9d0', None), '_exposed': ('3e2a20 745340 a87e64 cfa386 e8c8ac f8e6d2', ('20483e 3c7a68 62a892 92d0b8', 0.62)), '_weathered': ('163a30 2e6252 4e9078 78b898 a8dcbc d6f4e0', ('4a2a1c 84543a b07a58 d0a080', 0.66)), '_oxidized': ('10382f 1f6252 389a80 62c8a8 98e8c8 d4fcea', None)}
PARTS = dict(left_leg=(None, (0, 29, 0)), right_leg=(None, (0, 29, 0)), body=(None, (0, 29, 0)), head=('body', (0, 35, 0)), right_arm=('body', (-4, 35, 0)), left_arm=('body', (4, 35, 0)))
# the statues: the bones of the game's own poses, and where in them the parts of the standing one have to go
POSES = dict(
    running=([('left_leg', None, (0.936, 29.0, 0.0), (0.0, 0.0, 0.0)), ('left_leg_r1', 'left_leg', (1.936, 29.0, 0.0), (45.0, 0.0, 0.0)), ('right_leg', None, (-3.064, 29.0, 0.0), (0.0, 0.0, 0.0)), ('right_leg_r1', 'right_leg', (-2.016, 29.0, -0.9), (-50.0, 0.0, 0.0)), ('body', None, (-1.064, 29.0, 0.0), (0.0, 0.0, 0.0)), ('head', 'body', (-0.364, 34.6, -1.8), (0.0, 0.0, 0.0)), ('right_arm', 'body', (-5.064, 35.0, 0.0), (0.0, 0.0, 0.0)), ('right_arm_r1', 'right_arm', (-4.364, 35.248, -1.62), (57.5, 0.0, 0.0)), ('left_arm', 'body', (2.936, 35.0, 0.0), (0.0, 0.0, 0.0)), ('left_arm_r1', 'left_arm', (3.668, 35.0, 0.0), (-49.93, -3.07, -2.57)), ('body_r1', 'body', (0.036, 28.9, 0.7), (6.9, -0.37, -4.46))],
        dict(left_leg=('left_leg_r1', (-0.152, 0.1, 0.0)), right_leg=('right_leg_r1', (0.128, 0.1, 0.01)), head=('head', (-0.364, -0.3, -1.8)), right_arm=('right_arm_r1', (-0.416, 0.358, -1.656)), left_arm=('left_arm_r1', (-0.3, 0.1, 0.0)), body=('body_r1', (0.016, 0.016, 0.2)))),
    sitting=([('left_leg', None, (2.0, 26.0, -2.075), (0.0, 0.0, 0.0)), ('left_leg_r1', 'left_leg', (2.05, 28.0, -1.0), (-90.0, 0.0, 0.0)), ('right_leg', None, (-2.1, 26.1, -2.075), (0.0, 0.0, 0.0)), ('right_leg_r1', 'right_leg', (-2.05, 28.0, -1.0), (-90.0, 0.0, 0.0)), ('body', None, (0.0, 27.0, 2.325), (0.0, 0.0, 0.0)), ('head', 'body', (0.0, 33.0, 2.125), (0.0, 0.0, 0.0)), ('right_arm', 'body', (-4.0, 32.6, 0.525), (25.0, 0.0, 0.0)), ('right_arm_r1', 'right_arm', (-4.0, 32.511, 0.645), (-60.0, 0.0, 0.0)), ('left_arm', 'body', (4.0, 32.6, 0.625), (25.0, 0.0, 0.0)), ('left_arm_r1', 'left_arm', (4.0, 32.602, 0.544), (-60.0, 0.0, 0.0)), ('body_r1', 'body', (0.0, 28.0, -2.0), (0.0, 0.0, -180.0))],
        dict(left_leg=('left_leg_r1', (0.05, -1.975, 1.0)), right_leg=('right_leg_r1', (-0.05, -1.975, 1.0)), body=('body', (0.0, -5.0, 0.3)), head=('head', (0.0, -4.0, -0.2)), right_arm=('right_arm_r1', (-0.075, -2.516, 0.648)), left_arm=('left_arm_r1', (0.075, -2.354, 0.645)))),
    star=([('left_leg', None, (1.0, 29.0, 0.0), (0.0, 0.0, 0.0)), ('left_leg_r1', 'left_leg', (2.65, 27.0, 0.0), (0.0, 0.0, -15.0)), ('right_leg', None, (-3.0, 29.0, 0.0), (0.0, 0.0, 0.0)), ('right_leg_r1', 'right_leg', (-2.65, 27.0, 0.01), (0.0, 0.0, 15.0)), ('body', None, (0.0, 29.0, 0.0), (0.0, 0.0, 0.0)), ('head', 'body', (0.0, 35.0, 0.0), (0.0, 0.0, 0.0)), ('right_arm', 'body', (-4.0, 35.0, 0.0), (0.0, 0.0, 0.0)), ('rightItem', 'right_arm', (-5.0, 27.6, -1.0), (0.0, 0.0, 0.0)), ('right_arm_r1', 'right_arm', (-3.0, 34.0, 0.0), (0.0, 0.0, 110.0)), ('left_arm', 'body', (4.0, 35.0, 0.0), (0.0, 0.0, 0.0)), ('left_arm_r1', 'left_arm', (3.0, 34.0, 0.0), (0.0, 0.0, -110.0))],
        dict(left_leg=('left_leg_r1', (0.65, 0.5, 0.0)), right_leg=('right_leg_r1', (-0.65, 0.5, 0.01)), body=('body', (0.0, 0.0, 0.0)), head=('head', (0.0, 0.0, 0.0)), right_arm=('right_arm_r1', (2.5, 3.0, 0.0)), left_arm=('left_arm_r1', (-2.5, 3.0, 0.0)))))


def patina(colours, other, seed, base=0.55):
    m = metal(colours, seed, base, worn=0.2, scratch=0.05)
    if other is None: return m
    n_, much = other; o = metal(ramp(n_), seed + 7, 0.55, worn=0, scratch=0)
    def f_(f): rgb, a, _ = m(f); q = o(f)[0]; w = noise(f.p, 2.6, 861) + 0.3 * (noise(f.p, 0.9, 862) - 0.5) + 0.12 * (f.t < 0.2) > much; return np.where(w[..., None], q, rgb), a, None
    return f_


class Moved:
    """builds a part somewhere else than in its own place"""
    def __init__(s, r, d): s.r, s.d = r, np.array(d)
    def c(s, b, m, at, size, **k): return s.r.c(b, m, tuple(s.d + at), size, **k)
    def tilt(s, b, m, at, *a, **k): return s.r.tilt(b, m, tuple(s.d + at), *a, **k)


def copper_golem(stage='', pose=None):
    """a servant with a key in its back: a diver's helmet with two round windows, a kettle for a belly with a gauge on it, and a rod that waits for the lightning"""
    r = Fine('copper_golem' + (f'_{pose}' if pose else '') + stage, 5); c, o = COPPER[stage]; c = ramp(c); main = patina(c, o, 871); light = patina(c, o, 872, 0.72); dark = patina(c, None, 873, 0.24); void = plain('0c0a0a'); iron = metal(JOINT, 874, 0.6); lamp = {'': 'c87020 ffa851 ffdd99 fff7d2', '_exposed': 'a8601c e08a34 ffc070 ffe8b8', '_weathered': '8a4a20 c77c4a ecaa4f f8d890', '_oxidized': '6a3a20 bf7141 d49943 f0c878'}[stage]
    def dim(f): rgb, a, _ = tone(f, 0.6 + 0.3 * (0.5 - np.hypot(f.u - 0.4, f.v - 0.35)), ramp('3a2a1c 7a5634 b08a58 d8bc8c')); return rgb, a, (ember(ramp(lamp), base=0.72, much=0.3)(f)[0], a)
    if pose:
        for n, p, at, turn in POSES[pose][0]: r.bone(n, p, at, turn)
        place = POSES[pose][1]
    else:
        for n, (p, at) in PARTS.items(): r.bone(n, p, at)
        place = {n: (n, (0, 0, 0)) for n in PARTS}
    P = {n: (b, Moved(r, d)) for n, (b, d) in place.items()}
    b, q = P['body']; q.c(b, main, (0, 32.0, 0), (7.6, 5.6, 5.6)); q.c(b, dark, (0, 29.4, 0), (6.4, 0.9, 4.8)); q.c(b, light, (0, 34.6, 0), (6.6, 0.9, 4.9)); q.c(b, light, (0, 30.4, 0), (8.0, 0.8, 6.0)); q.c(b, main, (0, 32.2, -2.8), (5.2, 3.6, 0.7))
    q.c(b, light, (0.8, 32.4, -3.2), (2.8, 2.8, 0.5)); q.c(b, plain('f0e8d0'), (0.8, 32.4, -3.4), (2.0, 2.0, 0.3)); q.tilt(b, plain('a02818'), (0.8, 32.4, -3.55), (0, 0, 38), (-0.15, 0, -0.05), (0.3, 1.0, 0.2)); q.c(b, plain('201810'), (0.8, 32.4, -3.6), (0.4, 0.4, 0.2)); q.c(b, dark, (-2.0, 33.2, -3.2), (0.8, 0.8, 0.4)); q.c(b, dark, (-2.0, 31.6, -3.2), (0.8, 0.8, 0.4)); [q.c(b, light, (s * 3.3, 30.4, z), (0.5, 0.5, 6.4 if z == 0 else 0.5)) for s in (1, -1) for z in (0,)]
    # the key in its back turns while it works
    k = q.tilt(b, iron, (0, 32.4, 2.6), (0, 0, 0), (-0.4, -0.4, 0), (0.8, 0.8, 1.9), name='key'); [q.c(k, light, (s * 1.3, 32.4, 4.7), (1.8, 2.4, 0.7)) for s in (1, -1)]; [q.c(k, void, (s * 1.3, 32.4, 4.7), (0.7, 1.1, 0.8)) for s in (1, -1)]; q.c(k, light, (0, 32.4, 4.7), (1.4, 0.8, 0.8))
    h, q = P['head']; q.c(h, main, (0, 37.6, 0), (7.6, 4.6, 9.0)); q.c(h, light, (0, 39.8, 0), (6.4, 0.8, 7.6)); q.c(h, main, (0, 37.4, 0), (8.2, 3.2, 6.6)); q.c(h, light, (0, 35.4, 0), (7.9, 0.9, 9.4)); q.c(h, dark, (0, 34.9, 0), (4.8, 0.5, 4.8)); q.c(h, light, (0, 38.0, 4.6), (4.4, 2.8, 0.6))
    for s in (1, -1): q.c(h, light, (s * 2.05, 37.8, -4.6), (3.3, 3.3, 1.0)); q.c(h, void, (s * 2.05, 37.8, -4.95), (2.5, 2.5, 0.5)); q.c(h, dim, (s * 2.05, 37.8, -5.1), (2.0, 2.0, 0.4), tag='lit'); q.c(h, plain('fff8e8'), (s * 2.05 - 0.45, 38.35, -5.28), (0.5, 0.5, 0.2)); q.c(h, iron, (s * 4.2, 37.4, 0), (0.7, 2.2, 2.2)); q.c(h, light, (s * 4.5, 37.4, 0), (0.5, 1.2, 1.2))
    q.c(h, main, (0, 36.0, -5.2), (1.9, 2.4, 1.6)); q.c(h, light, (0, 34.9, -5.3), (2.2, 0.7, 1.9)); q.c(h, dark, (0, 35.0, -4.6), (4.6, 0.4, 0.5))
    q.c(h, dark, (0, 40.5, 0), (3.0, 0.9, 3.0)); q.c(h, main, (0, 42.2, 0), (1.3, 3.6, 1.3)); q.c(h, light, (0, 41.6, 0), (1.8, 0.6, 1.8)); q.c(h, main, (0, 45.9, 0), (3.8, 3.8, 3.8)); q.c(h, light, (0, 45.9, 0), (4.1, 0.8, 4.1)); q.c(h, light, (0, 47.8, 0), (2.4, 0.5, 2.4)); q.c(h, dark, (0, 43.9, 0), (2.4, 0.6, 2.4))
    for s, side in ((-1, 'right'), (1, 'left')):
        A, q = P[f'{side}_arm']; x = s * 5.5; q.c(A, light, (x, 34.8, 0), (3.0, 2.6, 3.8)); q.c(A, dark, (x, 32.9, 0), (1.9, 1.6, 2.1)); q.c(A, iron, (x, 32.0, 0), (1.3, 1.6, 1.4)); q.c(A, main, (x, 29.8, 0), (2.7, 3.6, 3.4)); q.c(A, light, (x, 31.4, 0), (3.0, 0.7, 3.7)); q.c(A, light, (x, 28.2, 0), (3.0, 0.7, 3.7))
        q.c(A, dark, (x, 27.4, 0), (1.9, 1.2, 2.4)); q.c(A, main, (x + s * 0.8, 26.6, 0), (0.9, 1.9, 2.6)); q.c(A, main, (x - s * 0.8, 26.6, 0), (0.9, 1.9, 1.4))
        L, q = P[f'{side}_leg']; x = s * 2.0; q.c(L, dark, (x, 28.2, 0), (2.3, 1.8, 2.3)); q.c(L, main, (x, 26.6, 0), (2.9, 2.2, 3.0)); q.c(L, light, (x, 27.6, 0), (3.2, 0.6, 3.3)); q.c(L, main, (x, 24.9, -0.3), (3.6, 1.8, 4.2)); q.c(L, dark, (x, 24.2, -0.3), (3.8, 0.5, 4.5))
    if stage: r.body_of = 'copper_golem' + (f'_{pose}' if pose else '')
    return r


# ---- snow

SNOW = ramp('7a92ac a4bccf cbdeea e6f2f8 f8fdff ffffff'); COAL_ = ramp('060608 121217 24242b 3e3e48'); TWIG = ramp('1e120a 3c2614 60401f 875f32 b08a54'); WOOL = ramp('4a0a10 861820 c02c2c e85a48 ff9078'); CARROT = ramp('7a2c08 c4540e f4822a ffb060')


def snow_golem():
    """rolled by cold hands and dressed with what there was at home: a scarf, a carrot, coals, two branches"""
    r = Fine('snow_golem', 4); snow = skin(SNOW, 901, 0.68, rough=0.3, ao=0.0); packed = skin(SNOW, 902, 0.46, rough=0.2, ao=0.02); coal = charred(COAL_, seed=903, base=0.56); twig = charred(TWIG, seed=904, base=0.5); wool = cloth(WOOL, 905); stripe = cloth(ramp('8a8272 beb6a2 e4dcc8 fbf6ea'), 906)
    def ball(b, x, y, z, R, tilt=0):
        # a ball out of three boxes that cross each other, and flattened where it was rolled
        n = r.tilt(b, snow, (x, y, z), (0, tilt, 0), (-R, -R * 0.72, -R * 0.82), (2 * R, 1.44 * R, 1.64 * R)); r.c(n, snow, (x, y, z), (1.64 * R, 1.44 * R, 2 * R)); r.c(n, snow, (x, y, z), (1.6 * R, 2 * R, 1.6 * R)); r.c(n, snow, (x, y, z), (1.84 * R, 1.72 * R, 1.84 * R)); return n
    L = r.bone('lower_body', None, (0, 0, 0)); r.c(L, packed, (0, 1.0, 0), (9.6, 2.0, 9.6)); ball(L, 0, 5.8, 0, 6.2); r.c(L, packed, (3.8, 0.6, 3.6), (4.2, 1.2, 4.0)); r.c(L, packed, (-4.2, 0.5, -3.8), (3.8, 1.0, 3.6))
    U = r.bone('upper_body', None, (0, 11, 0)); ball(U, 0, 15.6, 0, 5.0, 0); h = r.bone('head', None, (0, 20, 0)); ball(h, 0, 24.0, 0, 4.0)
    # buttons, not quite in a line
    for b, x, y, z, a in ((U, 0.2, 17.8, -4.6, 10), (U, -0.2, 15.6, -5.1, -8), (U, 0.3, 13.2, -4.7, 20), (L, 0.0, 8.0, -6.1, 5)): r.tilt(b, coal, (x, y, z), (0, 0, a), (-0.65, -0.65, -0.4), (1.3, 1.3, 0.8))
    f = -3.95
    for s in (1, -1): r.tilt(h, coal, (s * 1.7, 25.2, f), (0, 0, s * 12), (-0.65, -0.75, -0.4), (1.3, 1.5, 0.8)); r.c(h, plain('8a8a98'), (s * 1.7 - 0.25, 25.6, f - 0.45), (0.35, 0.35, 0.2)); r.tilt(h, twig, (s * 1.8, 26.9, f + 0.1), (0, 0, s * 12), (-0.9, -0.18, -0.4), (1.8, 0.36, 0.6))
    for x, y in ((-2.0, 23.0), (-1.1, 22.2), (0, 21.9), (1.1, 22.2), (2.0, 23.0)): r.c(h, coal, (x, y, f + 0.1), (0.75, 0.7, 0.7))
    n = r.bone('nose', h, (0, 24.0, -3.6)); k = r.tilt(n, charred(CARROT, seed=907, base=0.6, grain=(3, 3, 0.6)), (0, 24.0, -3.6), (4, 8, 0), (-0.65, -0.65, -1.6), (1.3, 1.3, 1.8)); r.tilt(k, charred(CARROT, seed=908, base=0.55, grain=(3, 3, 0.6)), (0, 24.0, -5.1), (6, 6, 0), (-0.42, -0.42, -1.5), (0.84, 0.84, 1.6)); r.tilt(k, charred(CARROT, seed=909, base=0.5), (0, 24.0, -6.5), (0, 4, 0), (-0.22, -0.22, -1.1), (0.44, 0.44, 1.2))
    # the scarf goes round once and hangs down in front
    for i, (y, w, m) in enumerate(((20.4, 8.2, wool), (19.6, 8.7, stripe), (19.0, 9.0, wool))): r.tilt(U, m, (0, y, 0), (4, 6 * i, 3 - 2 * i), (-w / 2, -0.45, -w / 2), (w, 0.95, w))
    k = r.tilt(U, wool, (2.4, 19.6, -4.4), (-10, 0, 7), (-1.1, -6.6, -0.35), (2.2, 6.8, 0.7), name='scarf'); [r.box(k, stripe, (1.25, 19.6 - y, -4.8), (2.3, 0.9, 0.85)) for y in (2.6, 4.6, 6.6)]; [r.box(k, wool, (1.35 + 0.55 * i, 12.2, -4.65), (0.4, 0.9, 0.5)) for i in range(4)]; r.tilt(U, wool, (2.6, 19.4, -4.5), (0, 0, 40), (-1.0, -1.0, -0.6), (2.0, 2.0, 1.2))
    for s, side, turn, p in ((-1, 'right', (0, 180, -57.3), (-5, 18, -1)), (1, 'left', (0, 0, 57.3), (5, 18, 1))):
        # along the arm: x grows from the shoulder to the hand
        A = r.bone(f'{side}_arm', None, p, turn); x, y, z = p[0], p[1] - 1, p[2]; r.box(A, twig, (x - 1, y - 0.6, z - 0.6), (6.4, 1.2, 1.2)); k = r.tilt(A, twig, (x + 5.0, y, z), (0, 8, -12), (-0.2, -0.45, -0.45), (4.4, 0.9, 0.9)); r.tilt(A, twig, (x + 3.4, y, z), (0, -34, -28), (0, -0.3, -0.3), (2.6, 0.6, 0.6))
        for a, b_, L_ in ((-34, 6, 2.6), (2, -14, 3.0), (30, 10, 2.4)): r.tilt(k, twig, (x + 9.0, y, z), (0, b_, a), (-0.2, -0.28, -0.28), (L_, 0.56, 0.56))
    return r


ALL = dict(iron_golem=iron_golem, **{f'iron_golem_cracks_{k}': (lambda k=k: cracks(k)) for k in ('low', 'medium', 'high')}, snow_golem=snow_golem)
for _s in COPPER: ALL['copper_golem' + _s] = lambda s=_s: copper_golem(s)
STATUES = {f'copper_golem_{_p}': (lambda p=_p: copper_golem('', p)) for _p in POSES}
TAGS = dict(iron_golem=('eyes', 'heart'), **{f'iron_golem_cracks_{k}': () for k in ('low', 'medium', 'high')}, copper_golem=('lit',))
if __name__ == '__main__':
    run(ALL, sys.argv[1:], TAGS)
    # the statues are other bodies with the same pictures
    run(STATUES, sys.argv[1:], {})
    for _n in STATUES:
        for _f in (LEGENDS / 'textures/entity').glob(_n + '*.png'): _f.unlink()
globals().update({k: v for k, v in {**ALL, **STATUES}.items() if k != 'copper_golem'})
