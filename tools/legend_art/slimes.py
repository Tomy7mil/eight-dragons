"""Cubes that hop. The slime has swallowed somebody who was not quick enough; the magma cube is a crust that keeps breaking; the sulfur cube is a piece of a hot spring that has learned to look around."""
from night import *

JELLY = ramp('0f3a12 1f6b22 3da23a 6ccf5c a6ee8a e0ffd0'); GEL = ramp('0a2a10 134a1a 22742a 3f9c40 74c468'); BASALT = ramp('0c0809 1c1517 332828 50403c 74605a a08c84'); LAVA = ramp('7a1204 d8400a ff8c1c ffce4c fff8d0'); STEEL = ramp('20262e 46525e 7c8a98 b4c0cc e8eef4'); SULFUR = ramp('4a4414 8a7e22 c4b83c e8e070 f8f6b4 fffff0'); CRUST = ramp('6a3c24 a8683c d89c64 f0cc98 fff0d4'); EARTHY = ramp('1c1010 3a2220 5c3a32 8a5c4c')


def jelly(colours, seed=1, alpha=92, rim=0.55, base=0.6, hole=None, glint=True):
    """half transparent: thicker at its edges, with a light on it. hole: how much of the upper or lower side (parts from the border) belongs to the slab that stands on it and must not be drawn"""
    def m(f):
        e = f.edge / f.k; t = base + 0.18 * (noise(f.p, 3.0, seed) - 0.5) + 0.16 * smooth(1.2, 0, e); rgb, _, _ = tone(f, t, colours, ao=0); a = alpha + (225 - alpha) * rim * smooth(1.1, 0.1, e) + 20 * (noise(f.p, 2.2, seed + 1) - 0.5)
        if glint and f.side not in 'ud': q = (f.u > 0.10) & (f.u < 0.16 + 0.02) & (f.v > 0.14) & (f.v < 0.52) | (f.u > 0.10) & (f.u < 0.34) & (f.v > 0.14) & (f.v < 0.14 + 0.5 / f.size[1]); rgb = np.where(q[..., None], 255.0, rgb); a = np.where(q, 170.0, a)
        if hole and f.side in hole: h = hole[f.side]; a = np.where((f.u * f.size[0] > h) & ((1 - f.u) * f.size[0] > h) & (f.v * f.h / f.k > h) & ((1 - f.v) * f.h / f.k > h), 0.0, a)
        return rgb, np.clip(a, 0, 255), None
    return m


def orb(iris, seed=1, white=None, size=0.5):
    """a big wet eye"""
    c = ramp(iris)
    def m(f):
        t = 0.2 + 0.6 * f.v; rgb, a, _ = tone(f, t, c, ao=0.1)
        if f.side == 'n': rgb = np.where(((f.u > 0.18) & (f.u < 0.46) & (f.v > 0.14) & (f.v < 0.42))[..., None], 255.0, rgb); rgb = np.where(((f.u > 0.62) & (f.u < 0.78) & (f.v > 0.62) & (f.v < 0.78))[..., None], c[-1] * 0.5 + 127, rgb)
        return rgb, a, None
    return m


def slime():
    r = Fine('slime', 6); gel = skin(GEL, 3, base=0.55, soft=0.2); bone = charred(BONE, seed=9, base=0.62, rough=0.18); steel = metal(STEEL, 5); gold = metal(BRASS, 7); C = 'cube'
    r.bone(C, None, (0, 24, 0))
    # what it has eaten: a skull that still looks surprised, a sword, some coins; and its own dark heart behind them
    r.c(C, gel, (0, 1.9, 0.9), (3.4, 1.7, 2.6)); r.c(C, gel, (0.2, 2.9, 1.1), (2.2, 0.8, 1.7))
    q = r.tilt(C, bone, (1.6, 5.0, 1.0), (-18, 40, 18), (-1.35, -1.0, -1.35), (2.7, 2.2, 2.7)); [r.c(q, void, (1.6 + s * 0.6, 5.1, -0.4), (0.75, 0.75, 0.25)) for s in (1, -1)]; r.c(q, void, (1.6, 4.5, -0.4), (0.35, 0.4, 0.25)); r.c(q, bone, (1.6, 3.7, 0.1), (1.8, 0.8, 1.7)); [r.c(q, void, (1.6 + i * 0.45, 3.85, -0.78), (0.16, 0.5, 0.1)) for i in (-1, 0, 1)]
    q = r.tilt(C, steel, (-1.5, 3.2, 0.6), (30, 30, 24), (-0.5, 0.2, -0.16), (1.0, 3.5, 0.32)); r.c(q, gold, (-1.5, 3.1, 0.6), (2.4, 0.5, 0.6)); r.c(q, leather(seed=3), (-1.5, 2.2, 0.6), (0.5, 1.5, 0.5)); r.c(q, gold, (-1.5, 1.4, 0.6), (0.8, 0.6, 0.8))
    for x, y, z, a, b in ((2.2, 1.7, -1.5, 70, 10), (2.7, 2.2, -0.4, 20, 50), (-2.2, 1.6, -1.4, 80, 0), (-2.4, 2.0, 2.0, 30, 20)): r.tilt(C, gold, (x, y, z), (a, 0, b), (-0.65, -0.65, -0.14), (1.3, 1.3, 0.28))
    bub = plain('d8ffc4')
    for x, y, z, w in ((-2.7, 6.0, 1.2, 0.5), (-2.2, 6.4, 2.2, 0.7), (0.0, 6.5, 2.6, 0.5), (3.1, 3.0, 2.4, 0.4), (-3.0, 3.6, 2.6, 0.45), (0.4, 6.6, -0.6, 0.6)): r.c(C, bub, (x, y, z), (w, w, w))
    # ---- a face that is only appetite
    for n, s in (('right_eye', -1), ('left_eye', 1)): r.bone(n, None, (0, 24, 0)); r.c(n, orb('020a04 08200c 14481a 34902c'), (s * 2.1, 4.9, -3.75), (2.1, 2.1, 1.3)); r.tilt(n, skin(JELLY, 13, base=0.42), (s * 2.1, 6.0, -3.9), (0, 0, s * -9), (-1.35, -0.3, -0.7), (2.7, 0.75, 1.4))
    M = 'mouth'; r.bone(M, None, (0, 24, 0)); r.c(M, plain('06180a'), (0.1, 2.35, -3.85), (3.0, 1.0, 0.7)); r.c(M, plain('06180a'), (0.1, 2.95, -3.85), (4.2, 0.5, 0.7)); r.c(M, plain('d05a70'), (0.5, 2.05, -3.95), (1.5, 0.45, 0.65)); [r.box(M, tooth(5), (x, 2.5, -4.35), (0.5, 0.65, 0.35)) for x in (-1.4, 1.0)]
    return r


def slime_outer():
    r = Fine('slime_outer', 6); C = 'cube'; r.bone(C, None, (0, 24, 0)); J = lambda s, **k: jelly(JELLY, s, **k)
    # it stands in its own slaver, and its corners have run
    r.c(C, J(3, glint=False, hole={'u': 0.55}, alpha=130), (0, 0.55, 0), (9.0, 1.1, 9.0)); r.c(C, J(5, hole={'u': 0.6, 'd': 0.02}), (0, 3.8, 0), (8.0, 5.4, 8.0)); r.c(C, J(7, glint=False, hole={'u': 0.95, 'd': 0.02}), (0, 6.95, 0), (6.9, 0.9, 6.9)); r.c(C, J(9, glint=False, hole={'d': 0.02}, base=0.7), (0, 7.7, 0), (5.0, 0.6, 5.0))
    for x, z, y, L, w, side in ((3.55, -4.05, 6.4, 3.6, 0.6, 'n'), (0.2, -4.05, 6.4, 1.0, 0.9, 'n'), (-1.6, 4.05, 6.4, 2.4, 1.0, 'n'), (1.9, 4.05, 6.4, 1.4, 0.8, 'n'), (4.05, 0.8, 6.4, 2.8, 0.9, 'e'), (4.05, -1.8, 6.4, 1.3, 0.8, 'e'), (-4.05, 1.4, 6.4, 1.9, 1.0, 'e'), (-4.05, -1.2, 6.4, 3.0, 0.7, 'e')): r.box(C, J(11, glint=False, alpha=150, base=0.72), (x - (w / 2 if side == 'n' else 0.18), y - L, z - (0.18 if side == 'n' else w / 2)), (w, L, 0.36) if side == 'n' else (0.36, L, w))
    return r


def magma_cube():
    r = Fine('magma_cube', 5); rock = lambda s, b=0.5: charred(BASALT, seed=20 + s, base=b, rough=0.3); lava = lambda s: ember(LAVA, seed=30 + s, scale=1.6, base=0.42, much=0.8); G = np.random.default_rng(7)
    # eight slabs of crust that lie on one another; between them it is never quite closed, and when it jumps it opens
    for i in range(8):
        n = f'cube{i}'; y = 7.5 - i; r.bone(n, None, (0, 24, 0)); k = (0.86, 0.95, 1.0, 1.0, 1.0, 1.02, 1.04, 1.0)[i]; r.c(n, lava(i), (0, y, 0), (6.9 * k, 0.98, 6.9 * k), tag='heart')
        # each slab is broken into blocks of its own size, with fire in the joints
        for side in range(4):
            x = -4.0 * k; cuts = [G.uniform(0.28, 0.72) * 8 * k] if i % 3 else sorted(G.uniform(0.2, 0.8, 2) * 8 * k)
            if side == 0 and i in (2, 3, 5): cuts = [2.6 * k, 5.4 * k]
            for a, b in zip([0, *cuts], [*cuts, 8 * k]):
                if b - a < 0.7: continue
                w = b - a - 0.28; m = x + (a + b) / 2; o = 3.65 * k + G.uniform(-0.12, 0.28); h = 0.74 + 0.1 * G.random(); d = 1.1
                c = {0: ((m, y, -o), (w, h, d)), 1: ((o, y, m), (d, h, w)), 2: ((m, y, o), (w, h, d)), 3: ((-o, y, m), (d, h, w))}[side]; r.c(n, rock(i * 4 + side, 0.42 + 0.03 * (7 - i)), *c)
    t = 'cube0'; r.c(t, rock(40, 0.62), (0, 7.95, 0), (5.6, 0.5, 5.8)); r.c(t, lava(9), (0.6, 8.15, 0.4), (2.6, 0.24, 2.2), tag='heart'); [r.c(t, rock(41 + i, 0.66), c, s) for i, (c, s) in enumerate((((-1.7, 8.3, 0.6), (1.4, 0.7, 3.0)), ((2.4, 8.25, 0.2), (1.0, 0.6, 3.2)), ((0.6, 8.3, 2.1), (3.0, 0.7, 1.2)), ((0.4, 8.2, -1.6), (2.6, 0.5, 1.4))))]
    H = lambda lo, L: spike(BASALT, LAVA[1:], axis=2, lo=lo, length=L, glow=0.9, rings=0.9)
    for s in (1, -1): r.horn(t, H(0.2, 3.4), (s * 3.0, 7.7, -0.8), [(44, s * 30, 0), (28, s * -18, 0)], [1.7, 1.7], [1.25, 0.75], f'horn{s}')
    # eyes on the third slab, a mouth of fire on the sixth; both open with it
    for s in (1, -1): r.c('cube2', void, (s * 2.0, 5.35, -3.95), (2.2, 1.35, 0.7)); r.c('cube2', ember(ramp('c84808 ff9c20 ffe070 fffbe0'), scale=0.8, base=0.66, much=0.4), (s * 1.9, 5.3, -4.1), (1.35, 0.85, 0.6), tag='eyes'); r.tilt('cube1', rock(50 + s, 0.66), (s * 0.4, 6.15, -4.0), (0, 0, s * -13), (0 if s > 0 else -3.4, -0.3, -0.6), (3.4, 0.75, 1.2))
    r.c('cube5', ember(LAVA, scale=1.0, base=0.62, much=0.5), (0, 2.5, -3.9), (4.0, 0.72, 0.8), tag='heart'); [r.tilt('cube4', rock(55 + i, 0.6), (x, 3.25, -4.25), (0, 0, a), (-0.33, -L, -0.3), (0.66, L, 0.6)) for i, (x, a, L) in enumerate(((-1.5, 6, 0.9), (-0.4, -4, 0.6), (0.6, 5, 0.75), (1.6, -8, 1.0)))]; [r.tilt('cube6', rock(60 + i, 0.6), (x, 1.75, -4.2), (0, 0, a), (-0.33, 0, -0.3), (0.66, L, 0.6)) for i, (x, a, L) in enumerate(((-1.0, 6, 0.7), (1.05, -6, 0.6)))]
    c = 'inside_cube'; r.bone(c, None, (0, 24, 0)); r.c(c, ember(LAVA, scale=1.4, base=0.6, much=0.6), (0, 4, 0), (4.6, 4.6, 4.6), tag='heart')
    return r


def crystal(colours, seed=1, base=0.62, alpha=255):
    def m(f):
        t = base + 0.26 * (f.u - 0.5) * (1 if f.side in 'nw' else -1) + 0.2 * (f.t - 0.5); rgb, a, _ = tone(f, t, colours, ao=0.0); rgb = np.where((f.edge < 1)[..., None], rgb * 0.7 + 255 * 0.3, rgb); return rgb, a * alpha / 255, None
    return m


def cluster(r, b, at, seed, k=1.0, up=(0, 0)):
    """sulfur grows in pointed crystals that lean apart"""
    G = np.random.default_rng(seed); x, y, z = at
    for i in range(4): L = (2.6, 1.9, 1.5, 1.2)[i] * k; w = (1.1, 0.9, 0.8, 0.7)[i] * k; a = i * 1.7 + seed; lean = 8 if i == 0 else 30; q = r.tilt(b, crystal(SULFUR, seed + i, 0.56 + 0.06 * i), (x + 0.5 * k * math.cos(a) * (i > 0), y - 0.3, z + 0.5 * k * math.sin(a) * (i > 0)), (up[0] + lean * math.sin(a), 0, up[1] - lean * math.cos(a)), (-w / 2, 0, -w / 2), (w, L, w)); r.tilt(q, crystal(SULFUR, seed + i, 0.8), (x + 0.5 * k * math.cos(a) * (i > 0), y - 0.3 + L, z + 0.5 * k * math.sin(a) * (i > 0)), (0, 45, 0), (-w * 0.35, -0.1, -w * 0.35), (w * 0.7, 0.55 * k, w * 0.7))


def sulfur_shell(name, H, small=False):
    """the clear crust. H: half of its size; what it has taken in (a block) must be seen through it"""
    r = Fine(name, 4 if not small else 5); C = 'cube'; r.bone(C, None, (0, 24, 0)); k = H / 9; S = 2 * H; glass = lambda s, **o: jelly(ramp('7a7a34 b4b45c dcdc8c f2f2bc fdfde6'), s, **{'alpha': 96, 'rim': 0.75, 'base': 0.62, 'glint': False, **o}); dark = skin(EARTHY, 5, base=0.5)
    r.c(C, glass(3, glint=True), (0, 24, 0), (S, S, S)); edge = skin(ramp('8a7a34 bcae54 e0d684 f6f0b4 fffce0'), 7, base=0.62)
    # its corners have grown a rind
    for x in (1, -1):
        for y in (1, -1):
            for z in (1, -1):
                w = (3.4 if (x + y * 2 + z * 3) % 4 else 4.6) * k; r.c(C, edge, (x * (H - w / 2 + 0.25), 24 + y * (H - 0.9 * k + 0.25), z * (H - 0.9 * k + 0.25)), (w, 1.8 * k, 1.8 * k)); r.c(C, edge, (x * (H - 0.9 * k + 0.25), 24 + y * (H - w / 2 + 0.25), z * (H - 0.9 * k + 0.25)), (1.8 * k, w, 1.8 * k)); r.c(C, edge, (x * (H - 0.9 * k + 0.25), 24 + y * (H - 0.9 * k + 0.25), z * (H - w / 2 + 0.25)), (1.8 * k, 1.8 * k, w))
    # vents: a ring of crust around a hole
    def vent(at, axis, w):
        for i, (q, d, m) in enumerate(((1.5, 0.35, CRUST), (1.15, 0.8, CRUST), (0.8, 1.25, CRUST), (0.42, 1.32, None))):
            s = [w * q] * 3; s[axis] = d * 2 * k; s[(axis + 1) % 3] *= (0.8, 1.0, 1.0, 1.0)[i]; r.c(C, skin(m, 9 + i, base=0.5 + 0.12 * i) if m is not None else skin(CRUST, 13, base=0.12), at, tuple(s))
    vent((H, 24 + 1.5 * k, 1.5 * k), 0, 3.4 * k); vent((-H, 24 - 2.4 * k, -1.0 * k), 0, 2.8 * k); vent((1.6 * k, 24 + 2.6 * k, H), 2, 3.6 * k)
    if not small: vent((-2.6, 24 + H, 2.0), 1, 3.2)
    for i, (x, z, q) in enumerate(((5.0, 4.4, 1.5), (-5.6, -4.6, 1.15), (4.4, -5.6, 0.9)) if not small else ((2.4, 1.6, 1.0), (-2.6, -2.0, 0.75))): cluster(r, C, (x, 24 + H, z), 5 + i * 3, q)
    cluster(r, C, (-H, 24 + 3.4 * k, 4.4 * k), 17, 1.0 * (0.8 if small else 1), up=(0, -70))
    # ---- a quiet face: wide eyes, a small mouth that thinks it over
    e = 1.0 if not small else 0.8; ex, ey = (4.9, 24 - 1.4) if not small else (2.9, 24 - 0.6)
    for s in (1, -1): r.c(C, edge, (s * ex, ey, -H - 0.05), (3.9 * e, 3.9 * e, 0.7)); r.c(C, orb('140a08 34201a 6a4430 b8784c'), (s * ex, ey, -H - 0.25), (2.9 * e, 2.9 * e, 0.9)); r.tilt(C, skin(CRUST, 21, base=0.6), (s * ex, ey + 1.9 * e, -H - 0.2), (0, 0, s * 9), (-2.1 * e, -0.4 * e, -0.6), (4.2 * e, 1.0 * e, 1.2))
    r.c(C, dark, (0, ey - 3.4 * k, -H - 0.1), (2.6 * k, 0.9 * k, 0.5)); r.c(C, dark, (0, ey - 3.9 * k, -H - 0.1), (1.6 * k, 0.8 * k, 0.5)); r.c(C, skin(CRUST, 23, base=0.75), (0, ey - 2.7 * k, -H - 0.2), (3.0 * k, 0.6 * k, 0.7))
    return r


def sulfur_heart(name, H):
    """what is inside while it has not swallowed anything: a piece of the bottom of a hot spring, in layers"""
    r = Fine(name, 4 if H > 5 else 5); C = 'cube'; r.bone(C, None, (0, 24, 0)); k = H / 8; G = np.random.default_rng(3); bands = ((-7.0, 1.7, 13.4, CRUST, 0.42), (-5.2, 2.0, 14.6, CRUST, 0.62), (-3.0, 2.5, 13.6, ramp('8a6a24 c49a38 e8c85c f8e898 fffad8'), 0.55), (-0.4, 2.7, 14.8, SULFUR, 0.5), (2.2, 2.5, 13.0, SULFUR, 0.66), (4.4, 1.9, 11.0, ramp('8c8c6c c0c098 e4e4c4 f8f8e8 ffffff'), 0.62), (5.9, 1.2, 7.6, ramp('8c8c6c c0c098 e4e4c4 f8f8e8 ffffff'), 0.78))
    for i, (y, h, w, c, b) in enumerate(bands): r.c(C, skin(c, 30 + i, base=b, soft=0.2), (G.uniform(-0.5, 0.5) * k, 24 + y * k, G.uniform(-0.5, 0.5) * k), (w * k, h * k, (w - G.uniform(0, 1.6)) * k))
    for i, (x, z, q) in enumerate(((1.8, -1.0, 1.0), (-2.8, 1.8, 0.8))): cluster(r, C, (x * k, 24 + 6.2 * k, z * k), 41 + i * 5, q * k)
    return r


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-':
        o = Image.new('RGB', (1500, 600)); s = [slime(), slime_outer()]; m = magma_cube(); b = [sulfur_heart('sulfur_cube_inner', 8), sulfur_shell('sulfur_cube', 9)]; d = [sulfur_heart('sulfur_cube_small_inner', 4), sulfur_shell('sulfur_cube_small', 5, True)]; wide = {f'cube{i}': {'p': (0, (4 - i) * 0.9, 0)} for i in range(8)}
        for i, (rs, kw) in enumerate(((s, dict(center=(0, 4, 0), zoom=27)), ([m], dict(center=(0, 4.5, 0), zoom=26)), ([m], dict(center=(0, 4.5, 0), zoom=20, pose=wide)), (b, dict(center=(0, 24.5, 0), zoom=11.5)), (d, dict(center=(0, 24.5, 0), zoom=19)))): o.paste(draw(rs, 28, -16, (300, 300), **kw), (300 * i, 0)); o.paste(draw(rs, 200 if i else -20, -30 if i else -6, (300, 300), **kw), (300 * i, 300))
        o.save(sys.argv[1])
    else: [store(r) for r in (slime(), slime_outer(), magma_cube(), sulfur_heart('sulfur_cube_inner', 8), sulfur_shell('sulfur_cube', 9), sulfur_heart('sulfur_cube_small_inner', 4), sulfur_shell('sulfur_cube_small', 5, True))]
