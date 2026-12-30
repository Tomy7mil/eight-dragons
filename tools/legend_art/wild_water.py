"""What swims and what sits at the shore: fishes, squids, dolphins, frogs, axolotls, turtles, the nautilus and the one that drowned."""
from wild import *
from wild_cow import low, F
from wild_cat import SNOW, INK, GUM
from wild_air import show, shaped
R = ramp; BLACK = flat('0c0a0c')


def fin(colours, seed=1, rays=5, cut=None, spread=0.0, edge=None):
    """a fin: rays that open towards its free end, and a border with small steps. cut(a, b): which spots are left, a along the body and b away from it, 0 to 1"""
    def m(f):
        flatx = f.side in 'we'; a = f.u if f.side in 'nude' else 1 - f.u; b = 1 - f.v
        q = np.abs(((a - 0.5) * (1 + spread * b) + 0.5) * rays % 1 - 0.5); t = 0.5 + 0.22 * (q < 0.2) - 0.1 * (1 - b); rgb = lit(f, t, colours, 0.3, rim=0)
        if edge is not None: rgb = np.where((b > 0.8)[..., None], lit(f, 0.6, edge, 0.2), rgb)
        return rgb, np.where((cut(a, b) if cut else 1 - b + 0.12 * (q < 0.25)) > 0, 255.0, 0), None
    return m


# ---- small fishes
def fishbody(r, bone, C, x, ys, zs, widths, tall):
    """a trunk of slices: middle heights, places along the back, widths and heights"""
    for i, (y, z0, z1, w, h) in enumerate(zip(ys, zs, zs[1:], widths, tall)): r.box(bone, C(i), (x - w / 2, y - h / 2, z0), (w, h, z1 - z0 + 0.1))


def cod(r, s):
    C = lambda n=0: coat(s['main'], (lambda f: 1.35 - f.Y, s['belly'], 0.1), (dots(1.5, 5, 0.3, 0.7), s['spot']), (lambda f: 0.14 - np.abs(f.Y - 2.2 - 0.12 * np.sin(f.Z)), s['belly'], 0.05), seed=3 + n, base=0.55); fn = s['fin']
    r.c('body', C(), (0, 2.1, 1.3), (2.1, 3.9, 2.8)); r.c('body', C(1), (0, 2.1, 3.8), (1.8, 3.2, 2.6)); r.c('body', C(2), (0, 2.1, 6.0), (1.2, 2.1, 2.2)); r.c('body', C(3), (0, 2.0, 1.2), (2.5, 2.6, 2.4))
    h = 'head'; r.c(h, C(4), (0, 2.1, -1.4), (2.1, 3.7, 2.8)); r.c(h, C(5), (0, 1.9, -1.0), (2.4, 2.4, 1.8)); r.c('nose', C(6), (0, 2.3, -3.2), (1.7, 2.2, 1.0)); r.c('nose', C(7), (0, 2.5, -3.9), (1.3, 1.2, 0.5)); r.c('nose', BLACK, (0, 1.5, -3.4), (1.3, 0.25, 1.0)); j = r.bone('jaw', h, (0, 1.4, -2.0)); r.c(j, coat(s['belly'], seed=9), (0, 1.15, -3.0), (1.4, 0.6, 1.5)); r.c(j, coat(s['belly'], seed=9), (0, 0.6, -3.1), (0.25, 0.7, 0.25))
    for q, side in ((-1, 'right'), (1, 'left')): eye(r, h, (q * 1.18, 2.9, -2.0), (0.95, 0.95), iris('6a4a10 b89030 f0d060 fff4b0', side=q), C(8), q, way='x', deep=0.3, brow=0.12); g = f'{side}_fin'; r.c(g, fin(fn, rays=4), (q * 2.0, 1.0, 0.0), (2.0, 0, 2.0)); r.c(h, coat(s['main'], seed=11, base=0.45), (q * 1.12, 1.9, -0.25), (0.2, 2.2, 0.35))
    r.box('top_fin', fin(fn, rays=4, cut=lambda a, b: 1.05 - b - 0.7 * a), (0, 3.7, -1), (0, 1.9, 2.6)); r.box('top_fin', fin(fn, rays=4, cut=lambda a, b: 1.0 - b - 0.6 * a), (0, 3.4, 2.0), (0, 1.6, 2.6)); r.box('tail_fin', fin(fn, rays=7, cut=lambda a, b: 0.22 + 0.9 * a - np.abs(b - 0.5) * 0.9 - 0.55 * (a > 0.74) * (np.abs(b - 0.5) < 0.18)), (0, 0, 6.6), (0, 4.2, 4.2)); r.box('body', fin(fn, rays=4, cut=lambda a, b: b - 0.2 - 0.5 * a), (0, -0.6, 3.4), (0, 1.4, 2.4))


def salmon(r, s):
    red, back, belly = s['main'], s['back'], s['belly']; C = lambda n=0: coat(red, (lambda f: 2.5 - f.Y, belly, 0.05), (lambda f: f.Y - 5.6, back), (lambda f: np.minimum(dots(1.3, 5, 0.28, 0.6)(f), f.Y - 3.6), INK, 0.1), seed=3 + n, grain=2); H = lambda n=0: coat(back, (lambda f: 2.9 - f.Y, belly, 0.05), seed=23 + n); fn = s['fin']
    a, b, h = 'body_front', 'body_back', 'head'; r.c(a, C(), (0, 4.0, -3.4), (3.0, 4.9, 7.0)); r.c(a, C(1), (0, 4.0, -3.4), (3.5, 3.0, 6.0)); r.c(a, C(2), (0, 6.5, -2.0), (1.6, 0.6, 5.0)); r.c(b, C(3), (0, 4.0, 2.6), (2.7, 4.4, 3.8)); r.c(b, C(4), (0, 4.0, 5.6), (2.1, 3.4, 2.8)); r.c(b, C(5), (0, 4.0, 7.8), (1.5, 2.5, 2.2))
    r.c(h, H(), (0, 4.1, -8.2), (2.5, 4.0, 2.4)); r.c(h, H(1), (0, 4.3, -9.8), (1.9, 2.8, 1.6)); r.c(h, H(2), (0, 4.4, -10.8), (1.4, 1.7, 0.8)); r.c(h, H(2), (0, 3.6, -11.1), (0.9, 0.8, 0.4)); r.c(h, BLACK, (0, 3.0, -9.9), (1.5, 0.25, 1.8)); j = r.bone('jaw', h, (0, 3.0, -8.4)); r.c(j, H(3), (0, 2.6, -9.8), (1.5, 0.7, 2.4)); r.c(j, H(4), (0, 3.1, -10.9), (0.7, 0.6, 0.4))
    for q, side in ((-1, 'right'), (1, 'left')): eye(r, h, (q * 1.36, 4.8, -8.9), (0.9, 0.9), iris('6a4a10 b89030 f0d060 fff4b0', side=q), H(5), q, way='x', deep=0.3, brow=0.12); r.c(h, H(6), (q * 1.36, 3.9, -7.3), (0.25, 3.0, 0.5)); r.c(f'{side}_fin', fin(fn, rays=4), (q * 2.5, 2.5, -6.2), (2.2, 0, 2.2))
    r.box('top_front_fin', fin(fn, rays=5, cut=lambda a, b: 1.05 - b - 0.7 * a), (0, 6.4, -2.4), (0, 2.2, 3.6)); r.box('top_back_fin', fin(fn, rays=3, cut=lambda a, b: 0.9 - b - 0.5 * a), (0, 6.0, 4.6), (0, 1.4, 1.8)); r.box('back_fin', fin(fn, rays=8, cut=lambda a, b: 0.24 + 0.9 * a - np.abs(b - 0.5) * 0.9 - 0.6 * (a > 0.7) * (np.abs(b - 0.5) < 0.2)), (0, 1.4, 8.4), (0, 5.2, 4.8)); r.box(b, fin(fn, rays=4, cut=lambda a, b: b - 0.2 - 0.5 * a), (0, 0.9, 4.0), (0, 1.6, 2.4))


PALEF = R('6a6a6a a0a0a0 cccccc eaeaea fafafa ffffff')


def tropical(r, s):
    """white, for the game gives it one of sixteen colours; the pattern is a second picture with a colour of its own"""
    big = r.layer.startswith('tropical_fish_large'); y0 = 5.0 if big else 2.0; k = 1.0 if big else 0.5; P = s.get('marks', []); C = lambda n=0: coat(PALEF, *P, seed=3 + n, base=0.62, jag=0.15)
    def fn(cut, rays=6):
        m0 = fin(PALEF, rays=rays, cut=cut)
        def m(f):
            rgb, a, g = m0(f)
            if getattr(f, 'only', False): on = np.zeros(f.u.shape, bool); [on.__ior__(np.asarray(q[0](f)) > 0) for q in P]; a = np.where(on, a, 0)
            return rgb, a, g
        m.coat = True; return m
    b = 'body'
    if big:
        r.c(b, C(), (0, 5, 0.2), (2.0, 6.0, 4.2)); r.c(b, C(1), (0, 5, -2.2), (1.7, 4.4, 1.4)); r.c(b, C(2), (0, 4.8, -3.2), (1.2, 2.2, 0.9)); r.c(b, C(3), (0, 5, 2.6), (1.4, 4.2, 1.2)); r.c(b, C(4), (0, 5, 0.2), (2.4, 3.8, 2.8))
        r.box('top_fin', fn(lambda a, q: 0.25 + 0.95 * a - q + 0.0 * a - 1.2 * (a > 0.9), 6), (0, 7.8, -2.6), (0, 4.4, 6.4)); r.box('bottom_fin', fn(lambda a, q: q - 0.75 + 0.95 * a - 1.2 * (a > 0.9), 6), (0, -2.0, -2.6), (0, 4.2, 6.4)); r.box('tail', fn(lambda a, q: 0.24 + 0.8 * a - np.abs(q - 0.5) - 0.5 * (a > 0.7) * (np.abs(q - 0.5) < 0.2), 8), (0, 2.0, 2.8), (0, 6.0, 5.2)); ey, ez, fy = 5.7, -2.1, 3.6
    else:
        r.c(b, C(), (0, 2, -0.2), (1.9, 3.0, 3.8)); r.c(b, C(1), (0, 2, -2.5), (1.5, 2.2, 1.0)); r.c(b, C(2), (0, 1.9, -3.2), (1.0, 1.2, 0.6)); r.c(b, C(3), (0, 2, 2.3), (1.3, 2.1, 1.6)); r.c(b, C(4), (0, 2, -0.2), (2.3, 1.9, 2.8))
        r.box('top_fin', fn(lambda a, q: 1.0 - q - 0.55 * a, 6), (0, 3.3, -2.2), (0, 2.8, 5.0)); r.box('tail', fn(lambda a, q: 0.2 + 1.0 * a - np.abs(q - 0.5) - 0.55 * (a > 0.66) * (np.abs(q - 0.5) < 0.22), 7), (0, 0.2, 2.8), (0, 3.6, 5.8)); r.box(b, fn(lambda a, q: q - 0.1 - 0.6 * a, 4), (0, -0.6, 0.4), (0, 1.4, 2.4)); ey, ez, fy = 2.5, -1.9, 1.5
    for q, side in ((-1, 'right'), (1, 'left')): eye(r, b, (q * (0.92 if big else 0.82), ey, ez), (0.95, 0.95), iris('9a9a9a e0e0e0 ffffff ffffff', side=q, dark='050505'), C(5), q, way='x', deep=0.3, brow=0.0 + 0.1); r.c(f'{side}_fin', fn(lambda a, q: 1.0 - np.hypot(a - 0.45, q - 0.5) * 1.6, 4), (q * 2.0, fy - 0.5, 0.0), (2.0, 2.2, 0))


bar = lambda every, wide, z0=0.0: (lambda f: wide - np.abs(((f.Z - z0 + every / 2) % every) - every / 2))
G_ = PALEF
SMALL = {1: [(bar(2.4, 0.55, -0.6), G_)], 2: [(lambda f: 1.9 - f.Y, G_)], 3: [(dots(1.2, 3, 0.42), G_)], 4: [(lambda f: 0.42 - np.abs(((f.Y * 1.0 + 0.5 * np.abs(((f.Z) % 2) - 1)) % 1.2) - 0.6), G_)], 5: [(lambda f: f.Z - 0.8, G_), (lambda f: 0.4 - np.abs(f.Z + 1.2), G_)], 6: [(lambda f: 0.45 - np.abs(f.Y - 2.0), G_), (lambda f: f.Y - 3.4, G_)]}
LARGE = {1: [(lambda f: 0.7 - np.abs(np.hypot(f.Y - 5, f.Z - 0.4) - 2.0), G_), (lambda f: f.Z - 3.4, G_)], 2: [(bar(3.0, 0.7, 0.2), G_)], 3: [(dots(1.7, 9, 0.4), G_)], 4: [(lambda f: 0.45 - np.abs(((f.Y + f.Z) % 2.2) - 1.1), G_)], 5: [(lambda f: 5.0 - f.Y, G_)], 6: [(lambda f: -0.4 - f.Z, G_), (lambda f: 0.5 - np.abs(f.Z - 1.8), G_)]}


PUFT = R('4a2c08 86540e c88a1c f0be3a ffe27a fff6c0'); PUFB = R('8a7a5e c4b494 ece0c4 fbf6e6 ffffff'); PUFS = R('3a2006 6a3e0c 9a641a c49034'); SPINE = solid(R('8a6a34 ccac68 f4e0a8 fffbe0'), base=0.65); TEAL = R('0c4a5a 1c8098 4cc0d4 a4ecf4')


def puffer(r, s):
    """angry in three sizes; the angrier, the rounder"""
    n = r.layer; b = 'body'; k, y0 = (1.5, 2.0) if 'small' in n else (2.5, 4.5) if 'medium' in n else (4.0, 6.0); top = y0 + (0.2 if k < 2 else 0.1 * k); C = lambda i=0: coat(PUFT, (lambda f: top - 0.35 * k - f.Y, PUFB, 0.08), (lambda f: np.minimum(dots(1.6 if k > 2 else 1.0, 7, 0.36, 0.8)(f), f.Y - top), PUFS), seed=3 + i, grain=2)
    if k < 2:
        r.c(b, C(), (0, 1.9, -0.1), (2.9, 1.9, 2.9)); r.c(b, C(1), (0, 1.8, 0.0), (3.2, 1.2, 2.2)); r.c(b, C(2), (0, 1.8, 1.7), (1.5, 1.2, 0.8)); r.c(b, C(3), (0, 1.8, -1.75), (1.3, 0.9, 0.5)); r.c(b, BLACK, (0, 1.7, -2.02), (0.7, 0.2, 0.06)); r.c('back_fin', fin(PUFT, rays=3), (0, 2.0, 3.0), (2.0, 0, 2.4)); r.box('back_fin', fin(PUFT, rays=4, cut=lambda a, q: 0.4 + 0.7 * a - np.abs(q - 0.5)), (0, 1.2, 1.9), (0, 1.6, 2.2))
        for q, side in ((-1, 'right'), (1, 'left')): e = f'{side}_eye'; r.c(e, C(4), (q * 0.95, 3.0, -0.9), (1.2, 0.8, 1.3)); eye(r, e, (q * 1.45, 3.0, -1.05), (0.95, 0.8), iris('0a5a50 18a08c 50dcc0 e8fff8', side=q), C(5), q, way='x', deep=0.3, brow=0.12); r.c(f'{side}_fin', fin(TEAL, rays=3), (q * 2.1, 2.0, -0.5), (1.4, 0, 1.8))
        return
    r.c(b, C(), (0, y0, 0), (2 * k - 0.5, 2 * k - 0.7, 2 * k - 0.3)); r.c(b, C(1), (0, y0, 0), (2 * k + 0.3, 2 * k - 1.6, 2 * k - 1.2)); r.c(b, C(2), (0, y0, 0), (2 * k - 1.5, 2 * k + 0.3, 2 * k - 1.3)); lip = solid(R('7a4a2c b87c50 e8b484 ffdcb4'), base=0.6); m = -k - 0.15; my = y0 - 0.25 * k; r.c(b, lip, (0, my, m), (0.62 * k, 0.4 * k, 0.6)); r.c(b, BLACK, (0, my, m - 0.32), (0.4 * k, 0.12 * k, 0.06)); r.c(b, flat('fbf6e6'), (0, my + 0.06 * k, m - 0.34), (0.2 * k, 0.1 * k, 0.06))
    for q, side in ((-1, 'right'), (1, 'left')): eye(r, b, (q * 0.62 * k, y0 + 0.42 * k, -k - 0.08 + 0.12), (0.5 * k, 0.5 * k), iris('0a5a50 18a08c 50dcc0 e8fff8', side=q, white=None), C(5), q, lid=0.1, tilt=12, deep=0.4, brow=0.3); r.c(f'{side}_blue_fin', fin(TEAL, rays=3), (q * (k + 1.1), r.at(f'{side}_blue_fin')[1], r.at(f'{side}_blue_fin')[2]), (2.2, 0, 2.2) if k < 3 else (2.2, 1.6, 0))
    r.box(b, fin(PUFT, rays=5, cut=lambda a, q: 0.3 + 0.8 * a - np.abs(q - 0.5)), (0, y0 - 0.45 * k, k), (0, 0.9 * k, 0.75 * k))
    # spines: little pyramids on every edge, on the bones that the game turns outwards
    def spine(bone, at, d, L=None): L = L or 0.42 * k; u = np.array(d, float) / np.linalg.norm(d); a = np.array(at, float); r.limb(bone, SPINE, tuple(a), tuple(a + u * L * 0.6), 0.5, 0.5, over=0.05); r.limb(bone, SPINE, tuple(a + u * L * 0.5), tuple(a + u * L), 0.26, 0.26, over=0.05)
    row = (-0.66, 0, 0.66); K = k * 0.92
    for t in row:
        for zz, name in ((-1, 'top_front_fin'), (1, 'top_back_fin'), (-1, 'bottom_front_fin'), (1, 'bottom_back_fin')): up = 1 if 'top' in name else -1; spine(b, (t * k, y0 + up * K, zz * K), (0.25 * t, up, zz))
        for q in (1, -1): spine(b, (q * K, y0 + 0.9 * t * k, K), (q, 0.25 * t, 1)); spine(b, (q * (k + 0.1), y0 + 0.7 * t * k, 0.0), (q, 0.3 * t, 0)); t > 0.1 or spine(b, (q * K, y0 + 0.9 * t * k, -K), (q, 0.25 * t, -1)); spine(b, (q * K, y0 + (1 if t > 0 else -1) * K * 0.95, t * k * 0.7), (q, 1 if t > 0 else -1, 0.2 * t)) if t else None
        spine(b, (0, y0 + k + 0.1, t * k * 0.8), (0, 1, 0.3 * t)) if k > 3 else None


# ---- squids
DEEP = R('0a1220 15233a 243a58 3a567a 5c7c9e 8ca8c4'); GLOW = R('042c34 085058 107e80 24b4a4 66e4c4 c8fff0'); SUCK = R('4a5a70 8094a8 b4c4d0 dce6ec')


def squid(r, s):
    """a mantle that ends in fins, two great eyes that think, eight arms with cups"""
    main = s['main']; lit_ = s.get('glow'); baby = 'baby' in r.layer; k = 0.66 if baby else 1.0; y0 = 11.0 if baby else 16.0; b = 'body'
    def skin(n=0):
        m0 = coat(main, (lambda f: f.Y - (y0 + 4.6 * k), main, -0.14), (dots(2.6, 7, 0.32, 0.55), main, 0.16), seed=3 + n, grain=3)
        if not lit_: return m0
        d = dots(2.6, 7, 0.30, 0.55)
        def m(f): rgb, a, _ = m0(f); on = (d(f) > 0) & (a > 0); c = np.where(on[..., None], hexc('9cffe0'), rgb); return c, a, (c, np.where(on, 235.0, 0))
        return m
    P = lambda c, size, n=0: r.c(b, skin(n), (c[0] * k, y0 + c[1] * k, c[2] * k), tuple(v * k for v in size))
    P((0, 1.2, 0), (10.4, 12.4, 10.4)); P((0, 1.0, 0), (12.0, 9.0, 8.2), 1); P((0, 1.0, 0), (8.2, 9.0, 12.0), 2); P((0, 7.6, 0), (7.4, 1.8, 7.4), 3); P((0, 8.8, 0), (4.4, 1.2, 4.4), 4); P((0, -6.2, 0), (9.4, 3.8, 9.4), 5); P((0, -5.4, 0), (10.6, 1.4, 10.6), 6)
    for q in (1, -1):
        r.tilt(b, skin(7), (q * 3.6 * k, y0 + 7.4 * k, 1.0 * k), (0, 0, q * -26), (0 if q > 0 else -4.4 * k, -4.4 * k, -0.4), (4.4 * k, 4.8 * k, 0.8)); r.tilt(b, skin(8), (q * 3.6 * k, y0 + 7.4 * k, 1.0 * k), (0, 0, q * -26), ((4.2 if q > 0 else -5.8) * k, -3.6 * k, -0.3), (1.6 * k, 3.0 * k, 0.6))
        eye(r, b, (q * 2.75 * k, y0 - 2.9 * k, -5.95 * k), (3.0 * k, 2.8 * k), iris(s['eye'], pupil='bar', side=q, white=None, glow=bool(lit_)), skin(9), q, lid=0.16, tilt=5, deep=0.5, brow=0.6 * k)
    r.c(b, skin(10), (0, y0 - 6.0 * k, -5.2 * k), (2.2 * k, 2.6 * k, 1.6 * k)); r.c(b, BLACK, (0, y0 - 7.2 * k, -5.4 * k), (1.2 * k, 0.3, 1.0 * k)); r.c(b, solid(R('2a1812 5a3a28 90684a c89c70'), base=0.5), (0, y0 - 8.2 * k, 0), (2.0 * k, 1.4 * k, 2.0 * k))
    cup = solid(SUCK if not lit_ else R('3a8a80 7accb8 c4f4e4 f4fffa'), base=0.65)
    for i in range(8):
        t = f'tentacle{i}'; p = r.bones[t]['p']; x, y, z = p; seg = ((1.0, -0.2, 6.2), (0.85, 5.6, 5.6), (0.6, 10.8, 4.6), (0.4, 15.0, 3.0)) if not baby else ((0.85, -0.2, 2.6), (0.65, 2.2, 2.2), (0.42, 4.2, 1.6)); parent = t; bend = 0
        for j, (w, d, L) in enumerate(seg):
            n = t if j == 0 else super(Beast, r).bone(f'{t}_{j}', parent, (x, y - d, z + (0.0)), (7 if j < 3 else 12, 0, 0)); r.shift[n] = np.zeros(3); r.c(n, skin(11 + j), (x, y - d - L / 2, z), (2.0 * w, L + 0.3, 2.0 * w)); parent = n
            for c in range(max(1, int(L // 1.7))): r.c(n, cup, (x, y - d - 0.9 - c * 1.7, z - w - 0.05), (0.9 * w, 0.9 * w + 0.1, 0.35))


# ---- dolphins
SEA = R('1a2430 32445a 526c86 7c98b0 a8c0d2 d6e4ec'); FOAM = R('6a7a88 a0b0bc d2dce2 f0f5f7 ffffff')


def dolphin(r, s):
    """one line from its beak to its flukes, dark above, light below, and that smile"""
    C = lambda n=0: coat(SEA, (lambda f: 4.4 - f.Y - 0.03 * np.maximum(0, f.Z) ** 1.3, FOAM, 0.05), (lambda f: 0.35 - np.abs(f.Y - 5.2 - 0.12 * f.Z), SEA, 0.12), (lambda f: f.Y - 7.6, SEA, -0.12), seed=3 + n, grain=4, ao=0.4, rim=0.02); b, h, t = 'body', 'head', 'tail'; D = lambda n=0: coat(SEA, seed=23 + n, base=0.45)
    r.c(b, C(), (0, 5.6, 0.6), (7.0, 6.8, 11.6)); r.c(b, C(1), (0, 5.4, 0.4), (8.0, 4.6, 10.0)); r.c(b, C(2), (0, 5.5, 6.6), (6.2, 6.0, 2.6)); r.c(b, C(3), (0, 9.0, 0.6), (4.0, 0.7, 9.4))
    r.c(h, C(4), (0, 5.6, -6.8), (6.8, 6.4, 3.8)); r.c(h, C(5), (0, 5.8, -9.2), (5.6, 5.2, 2.2)); r.c(h, C(6), (0, 6.6, -10.4), (4.0, 3.2, 1.4)); r.c('nose', C(7), (0, 3.9, -12.6), (2.6, 1.3, 4.6)); r.c('nose', C(8), (0, 3.9, -14.9), (1.8, 1.1, 0.9)); r.c('nose', BLACK, (0, 3.15, -12.4), (2.4, 0.22, 4.2)); j = r.bone('jaw', h, (0, 3.2, -9.6)); r.c(j, coat(FOAM, seed=9), (0, 2.65, -12.2), (2.3, 0.85, 4.8)); r.c(h, C(9), (0, 3.0, -9.6), (4.6, 1.6, 2.4)); r.c(h, BLACK, (0, 8.85, -6.4), (0.9, 0.15, 0.6))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 3.44, 5.5, -7.7), (1.2, 1.1), iris('0a0c12 1a2430 324660 6a88a8', side=q, pupil='big'), D(1), q, way='x', deep=0.4, brow=0.3, lid=0.1); r.tilt(h, BLACK, (q * 1.7, 3.5, -10.6), (-26, 0, 0), (-0.75, -0.1, -0.1), (1.5, 0.2, 1.7))
        g = f'{side}_fin'; r.box(g, D(2), (q * 2.0 - 0.5, 4.2, -1.0), (1.0, 3.0, 4.2)); r.box(g, D(3), (q * 2.0 - 0.4, 4.6, 3.0), (0.8, 2.2, 2.2)); r.box(g, D(4), (q * 2.0 - 0.3, 5.0, 5.0), (0.6, 1.3, 1.4))
    n = 'back_fin_'; r.tilt(n, D(5), (0, 8.8, 1.0), (-14, 0, 0), (-0.5, -0.4, 0), (1.0, 2.0, 4.0)); r.tilt(n, D(6), (0, 10.4, 2.0), (-24, 0, 0), (-0.42, -0.2, 0), (0.84, 1.6, 2.8)); r.tilt(n, D(7), (0, 11.7, 3.3), (-34, 0, 0), (-0.34, -0.2, 0), (0.68, 1.2, 1.6))
    r.c(t, C(10), (0, 4.6, 8.0), (4.8, 4.8, 4.4)); r.c(t, C(11), (0, 4.6, 11.4), (3.4, 3.6, 4.0)); r.c(t, C(12), (0, 4.6, 14.4), (2.0, 2.4, 3.0)); f = 'tail_fin'; r.c(f, D(8), (0, 4.5, 16.2), (3.0, 0.9, 3.0))
    for q in (1, -1): r.tilt(f, D(9), (q * 0.6, 4.5, 15.6), (0, q * 26, 0), (0 if q > 0 else -4.4, -0.4, 0), (4.4, 0.8, 3.2)); r.tilt(f, D(10), (q * 0.6, 4.5, 15.6), (0, q * 26, 0), (4.2 if q > 0 else -6.2, -0.32, 0.9), (2.0, 0.64, 1.9))


def calf_(r, s):
    C = lambda n=0: coat(SEA, (lambda f: 1.9 - f.Y, FOAM, 0.05), seed=3 + n, grain=3, base=0.6, ao=0.4, rim=0.02); D = lambda n=0: coat(SEA, seed=23 + n, base=0.5); b, h, t = 'body', 'head', 'tail'
    r.c(b, C(), (0, 2.6, 0.2), (5.0, 4.8, 8.0)); r.c(b, C(1), (0, 2.5, 0.0), (6.0, 3.2, 7.0)); r.c(b, C(2), (0, 5.1, 0.2), (3.0, 0.5, 6.0)); r.c(h, C(3), (0, 2.7, -5.4), (5.2, 4.8, 3.0)); r.c(h, C(4), (0, 3.0, -7.2), (4.2, 3.8, 1.4)); r.c('nose', C(5), (0, 1.5, -8.9), (2.0, 1.0, 2.2)); r.c('nose', BLACK, (0, 0.95, -8.8), (1.8, 0.2, 2.0)); j = r.bone('jaw', h, (0, 1.0, -7.4)); r.c(j, coat(FOAM, seed=9), (0, 0.55, -8.6), (1.8, 0.65, 2.4))
    for q, side in ((-1, 'right'), (1, 'left')): eye(r, h, (q * 2.64, 2.7, -5.9), (1.3, 1.3), iris('0a0c12 1a2430 324660 6a88a8', side=q, pupil='big'), D(1), q, way='x', deep=0.4, brow=0.25); g = f'{side}_fin'; r.box(g, D(2), (q * 1.8 - 0.4, 0.4, -3.1), (0.8, 2.3, 3.4)); r.box(g, D(3), (q * 1.8 - 0.3, 0.8, 0.2), (0.6, 1.5, 1.9))
    r.tilt('back_fin_', D(4), (0, 5.0, -0.4), (-14, 0, 0), (-0.4, -0.3, 0), (0.8, 1.5, 2.6)); r.tilt('back_fin_', D(5), (0, 6.1, 0.4), (-26, 0, 0), (-0.32, -0.2, 0), (0.64, 1.2, 1.6)); r.c(t, C(6), (0, 1.7, 5.6), (3.4, 3.0, 3.6)); r.c(t, C(7), (0, 1.6, 8.4), (2.0, 2.0, 3.0))
    for q in (1, -1): r.tilt('tail_fin', D(6), (q * 0.4, 1.5, 9.4), (0, q * 24, 0), (0 if q > 0 else -4.0, -0.35, 0), (4.0, 0.7, 2.6))


# ---- frogs
def webbed(r, g, mat, x, z, q, toes_, L, tip):
    for a in toes_: n = r.tilt(g, mat, (x, 0.3, z), (0, q * a, 0), (-0.4, -0.28, -L), (0.8, 0.56, L + 0.4)); r.c(n, tip, (x, 0.32, z - L), (1.2, 0.62, 1.0))


def frog(r, s):
    """a mouth with a frog around it"""
    r.apart.update(croaking_body='on', tongue='on')
    main, belly, spot = s['main'], s['belly'], s['spot']; C = lambda n=0: coat(main, (lambda f: 2.2 - f.Y, belly, 0.06), (dots(2.0, 5, 0.36, 0.6), spot), seed=3 + n, grain=2.4); T = solid(s['tip'], base=0.65); b, h = 'body', 'head'
    r.c(b, C(), (0, 2.6, 0.6), (6.8, 3.0, 8.2)); r.c(b, coat(belly, seed=5, base=0.6), (0, 1.7, -2.4), (6.0, 1.6, 3.2)); r.c(b, C(1), (0, 2.6, 4.9), (4.6, 2.4, 1.0)); r.c(h, C(2), (0, 4.6, -0.7), (6.9, 2.4, 6.2)); r.c(h, C(3), (0, 4.4, -4.0), (5.6, 2.0, 0.9)); r.c(h, C(4), (0, 5.6, 1.8), (5.0, 1.2, 5.0)); r.c(h, C(5), (0, 4.4, 3.4), (5.8, 2.4, 2.6)); r.c(h, flat('2a1014'), (0, 3.3, -1.6), (6.6, 0.3, 5.0)); [r.c(h, BLACK, (q * 0.8, 5.0, -4.48), (0.35, 0.3, 0.06)) for q in (1, -1)]
    r.c('tongue', solid(GUM, base=0.7), (0, 3.15, 1.4), (2.6, 0.4, 6.4)); r.c('croaking_body', coat(belly, seed=9, base=0.72, soft=0.02), (0, 2.1, -2.5), (5.8, 2.2, 3.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        e = f'{side}_eye'; r.c(e, C(6), (q * 2.2, 6.6, -1.5), (2.4, 2.0, 2.6)); r.c(e, C(7), (q * 2.2, 7.7, -1.4), (1.7, 0.4, 1.8)); eye(r, e, (q * 3.44, 6.8, -1.8), (2.0, 1.6), iris(s['eye'], pupil='bar', side=q), C(8), q, way='x', lid=0.08, deep=0.5, brow=0.25)
        a = f'{side}_arm'; r.c(a, C(9), (q * 4.0, 2.1, -2.2), (1.9, 2.8, 2.4)); r.c(a, C(10), (q * 4.3, 0.9, -2.6), (1.5, 1.6, 1.6)); webbed(r, f'{side}_hand', C(11), q * 4.3, -3.0, q, (-46, -10, 24), 2.4, T)
        l = f'{side}_leg'; r.tilt(l, C(12), (q * 4.0, 2.0, 5.6), (0, q * 12, 0), (-1.3, -1.6, -4.6), (2.6, 3.0, 5.2)); r.c(l, C(13), (q * 4.8, 0.9, 3.8), (2.2, 1.7, 3.6)); webbed(r, f'{side}_foot', C(14), q * 5.2, 2.6, q, (-50, -20, 10), 3.0, T)


FROGS = {'frog_temperate': dict(main=R('4a1c08 86380e c4601c ec8c38 fcbc70 ffe2b0'), belly=R('8a6a44 c8a474 f0d8ac fdf2d8'), spot=R('3a1406 662a0c 98481a'), tip=R('8a3a10 d47028 fcb060'), eye='6a3c04 b87a10 f4c038 fff0a0'), 'frog_cold': dict(main=R('10280c 1e4a16 347a26 58a83c 90d46c ccf4ac'), belly=R('6a6a3c a4a45e d8d690 f6f4cc'), spot=R('0a1c08 163410 244e1a'), tip=R('3a6a1c 74a838 bce46c'), eye='5a2404 a8500c ec9030 ffd490'), 'frog_warm': dict(main=R('3a3e3a 666c64 989e90 c4c8b6 e6e8d8 fafaf0'), belly=R('8a7c6a c0b29c ece0cc fbf6ea'), spot=R('2a322e 4a544c 6e7a6e'), tip=R('8a6a34 ccac60 f4dc9c'), eye='1a3a5a 3c74a4 78b4dc c8ecfc')}


def tadpole(r, s):
    C = lambda n=0: coat(R('140e0a 2a1e16 46342a 66503e 8a7058 b4987c'), (lambda f: 1.5 - f.Y, R('4a3a2a 7c664c b09874 dcc8a4'), 0.05), seed=3 + n); b = 'body'; r.c(b, C(), (0, 2.0, -1.4), (2.9, 2.0, 2.9)); r.c(b, C(1), (0, 1.5, -1.4), (3.3, 0.9, 2.1)); r.c(b, C(2), (0, 1.9, -3.0), (1.8, 1.2, 0.5)); r.c(b, BLACK, (0, 1.7, -3.27), (0.9, 0.18, 0.06)); r.c('tail', C(3), (0, 2.0, 1.4), (1.1, 1.1, 3.0)); r.c('tail', C(4), (0, 2.0, 3.8), (0.6, 0.6, 2.2)); r.box('tail', fin(R('2a1e16 46342a 66503e 8a7058 b4987c'), rays=9, cut=lambda a, q: 1.05 - np.abs(q - 0.5) * 2 - 0.55 * np.maximum(0, a - 0.35) - 0.3 * (a < 0.12)), (0, 0.7, 0), (0, 2.6, 7.2))
    for q in (1, -1): eye(r, b, (q * 1.5, 2.5, -2.1), (1.0, 0.95), iris('0a0806 1c120c 3a2616 8a6a4c', side=q, pupil='big'), C(5), q, way='x', deep=0.3, brow=0.1)


# ---- axolotls
def gill(r, bone, mat, tipm, at, dirs):
    for d, L in dirs:
        u = np.array(d, float) / np.linalg.norm(d); a = np.array(at, float); r.limb(bone, mat, tuple(a), tuple(a + u * L), 0.75, 0.7, over=0.1); side = np.cross(u, (0, 0, 1.0)); side /= max(1e-6, np.linalg.norm(side))
        for i in range(3): p = a + u * L * (0.45 + 0.27 * i); w = 1.9 - 0.35 * i; r.limb(bone, tipm, tuple(p - side * w / 2 + u * 0.35), tuple(p + side * w / 2 + u * 0.35), 0.45, 0.45, over=0.05)


def axolotl(r, s):
    """a smile with feathers, forever a child"""
    baby = 'baby' in r.layer; main, belly, plume = s['main'], s['belly'], s['plume']; P = coat(plume, seed=9, base=0.6); Q = coat(plume, seed=10, base=0.75); b, h = 'body', 'head'; name = lambda n: n + '_' if n + '_' in r.bones else n
    if not baby:
        C = lambda n=0: coat(main, (lambda f: 3.6 - f.Y, belly, 0.06), (dots(2.2, 5, 0.26, 0.35), s['spot']), seed=3 + n, grain=3); r.c(b, C(), (0, 4.4, 0.6), (6.6, 3.8, 9.6)); r.c(b, C(1), (0, 4.3, 0.6), (7.6, 2.6, 8.0)); r.c(b, C(2), (0, 6.5, 1.0), (3.4, 0.5, 8.0)); r.box(b, fin(plume, rays=9, cut=lambda a, q: 0.1 + a - q), (0, 6.4, -2.6), (0, 1.8, 8.8))
        r.c(h, C(3), (0, 5.0, -6.2), (7.6, 4.8, 4.2)); r.c(h, C(4), (0, 4.8, -8.4), (6.6, 3.8, 1.2)); r.c(h, C(5), (0, 7.5, -6.0), (5.2, 0.5, 3.2)); r.c(h, flat(s['mouth']), (0, 3.9, -9.03), (3.4, 0.25, 0.06)); [r.c(h, flat(s['mouth']), (q * 1.85, 4.15, -9.03), (0.4, 0.3, 0.06)) for q in (1, -1)]; [r.c(h, solid(R('c0405a e87890 f8b4c0'), base=0.6), (q * 2.6, 4.2, -9.0), (0.9, 0.6, 0.1)) for q in (1, -1)]
        gill(r, 'top_gills', P, Q, (0, 7.2, -5.0), (((-1.0, 1.0, 0.2), 3.4), ((1.0, 1.0, 0.2), 3.4))); gill(r, 'left_gills', P, Q, (-3.6, 5.0, -5.0), (((-1, 0.55, 0.3), 4.2), ((-1, -0.35, 0.3), 3.6))); gill(r, 'right_gills', P, Q, (3.6, 5.0, -5.0), (((1, 0.55, 0.3), 4.2), ((1, -0.35, 0.3), 3.6)))
        for q in (1, -1): eye(r, h, (q * 3.2, 5.7, -8.5), (1.2, 1.2), iris(s['eye'], side=q, pupil='big'), C(6), q, deep=0.6, brow=0.15)
        t = 'tail'; r.c(t, C(7), (0, 4.6, 8.0), (3.2, 3.0, 4.6)); r.c(t, C(8), (0, 4.6, 12.0), (1.9, 2.0, 4.0)); r.c(t, C(9), (0, 4.6, 15.0), (1.0, 1.1, 2.6)); r.box(t, fin(plume, rays=12, cut=lambda a, q: 1.04 - np.abs(q - 0.5) * 2 - 0.9 * np.maximum(0, a - 0.55) ** 1.5 * 2.2), (0, 1.8, 6.0), (0, 5.8, 12.6))
        for q, side in ((-1, 'right'), (1, 'left')):
            for g, z in ((f'{side}_front_leg', -3.0), (f'{side}_hind_leg', 4.0)): x = q * 3.8; r.c(g, C(10), (x, 2.6, z), (1.5, 2.6, 1.6)); r.c(g, C(11), (x, 0.4, z), (1.1, 2.4, 1.2)); r.c(g, C(12), (x, -1.0, z - 0.4), (1.5, 0.7, 1.5)); [r.tilt(g, P, (x, -1.1, z - 0.9), (0, a, 0), (-0.22, -0.25, -1.2), (0.45, 0.5, 1.3)) for a in (-32, 0, 32)]
        return
    C = lambda n=0: coat(main, (lambda f: 0.7 - f.Y, belly, 0.06), seed=3 + n); r.c(b, C(), (0, 1.1, 1.9), (3.4, 2.0, 5.6)); r.box(b, fin(plume, rays=6, cut=lambda a, q: 0.15 + a - q), (0, 2.0, -0.6), (0, 1.0, 4.8)); r.c(h, C(3), (0, 1.8, -2.9), (5.6, 3.0, 3.6)); r.c(h, C(4), (0, 1.7, -4.7), (4.6, 2.3, 0.6)); r.c(h, C(5), (0, 3.4, -2.8), (3.8, 0.4, 2.4)); r.c(h, flat(s['mouth']), (0, 1.1, -5.03), (2.0, 0.2, 0.06)); [r.c(h, solid(R('c0405a e87890 f8b4c0'), base=0.6), (q * 1.7, 1.3, -5.02), (0.6, 0.4, 0.08)) for q in (1, -1)]
    gill(r, 'top_gills', P, Q, (0, 3.0, -3.0), (((-0.9, 1, 0.2), 2.4), ((0.9, 1, 0.2), 2.4))); gill(r, 'left_gills', P, Q, (2.6, 2.0, -3.0), (((1, 0.5, 0.3), 2.6),)); gill(r, 'right_gills', P, Q, (-2.6, 2.0, -3.0), (((-1, 0.5, 0.3), 2.6),)); t = 'tail'; r.c(t, C(7), (0, 1.3, 6.2), (1.7, 1.6, 2.8)); r.c(t, C(8), (0, 1.4, 8.6), (0.9, 0.9, 2.6)); r.box(t, fin(plume, rays=9, cut=lambda a, q: 1.04 - np.abs(q - 0.5) * 2 - 0.9 * np.maximum(0, a - 0.5) ** 1.5 * 2.4), (0, 0, 4.8), (0, 3.0, 7.4))
    for q in (1, -1): eye(r, h, (q * 2.2, 2.3, -4.62), (1.15, 1.2), iris(s['eye'], side=q, pupil='big'), C(6), q, deep=0.5, brow=0.12)
    for g, x, z in (('right_front_leg', -2.0, 0.5), ('left_front_leg', 2.0, 0.5), ('left_hind_leg', 2.0, 3.5), (name('right_leg_r1'), -2.0, 3.5)): q = 1 if x > 0 else -1; r.c(g, C(10), (x + q * 0.8, 0.9, z), (1.8, 0.8, 0.9)); r.c(g, P, (x + q * 2.0, 0.85, z), (0.9, 0.5, 1.4))


AX = {'lucy': dict(main=R('8a4a62 c07c94 eaaec0 f8d2dc fdeaee ffffff'), belly=R('a8647c d894a8 f4c4d0 fde6ec'), plume=R('5a0c34 9a1c54 d8407c f47cac ffc0dc'), spot=R('c07c94 eaaec0 f8d2dc'), eye='140614 2c1030 5a2c60 a878b0', mouth='a83c60'), 'wild': dict(main=R('1c120c 3a281c 5e4430 846448 ac8a66 d2b48e'), belly=R('5a4430 8e7050 c4a67e ead4ae'), plume=R('2c1410 5a2c22 8c4c3a bc7860 e4ac94'), spot=R('140c08 2a1c12 443020'), eye='0c0806 281a10 6a4a24 c89a50', mouth='1c100a'), 'gold': dict(main=R('6a3e04 a86c0c e8a820 fcd048 ffe88c fff8cc'), belly=R('a87820 e4b848 fce494 fff8d4'), plume=R('7a2a04 c04e0c f48424 ffb45c ffe0b0'), spot=R('a86c0c d8941c f4b83c'), eye='1a0c04 3a2008 7a4c14 d8a040', mouth='8a4a08'), 'cyan': dict(main=R('4a6a80 7ca4bc b4d4e4 dceff6 f6fcfe ffffff'), belly=R('3a86a4 70bcd4 b4e4f2 e8f9fd'), plume=R('5a0c3c 981c60 d44484 f484b0 ffc4dc'), spot=R('4c98b8 84c4dc b4e4f0'), eye='0c0a1c 1c1c44 44508c 90a4d8', mouth='8a3c5c'), 'blue': dict(main=R('1a1c5a 32389a 5460cc 8490ec b8c0fa e4e8ff'), belly=R('4a50a8 7c84d8 b4bcf4 e4e8ff'), plume=R('7a3004 bc5a0c f08c28 ffb868 ffe2b8'), spot=R('2a2e80 444cb0 6470d4'), eye='0a0818 201c50 5450a8 a8a8f0', mouth='1c1c5c')}


# ---- turtles
SHELL = R('10301c 1c5230 2e7a44 4ea05c 84c47c c0e4a8'); RIMS = R('0c2414 164024 245c34'); HIDE_ = R('2a4a24 4a7038 76984e a4bc70 ced89c ecf0cc'); PLAS = R('6a6440 a09a64 d4cc90 f2ecc0 fffce4')


def scutes(f):
    """plates of a shell with light rims"""
    a, b_ = (f.X, f.Z) if abs(f.n[1]) > 0.6 else (f.Z, f.Y * 1.3) if abs(f.n[0]) > 0.6 else (f.X, f.Y * 1.3); w, h = 5.4, 4.6; row = np.floor((b_ + 1.2) / h); x = (a + (row % 2) * w / 2 + 50 * w + w / 2) % w - w / 2; y = (b_ + 1.2) / h - row - 0.5; d = np.maximum(np.abs(x) / w * 2 + 0.35 * np.abs(y) * 2, np.abs(y) * 2); t = 0.62 - 0.2 * d + 0.05 * (noise(f.W, 2, 5) - 0.5); rgb = lit(f, t, SHELL, 0.4); return np.where((d > 0.86)[..., None], lit(f, 0.5, RIMS, 0.4), rgb), np.full(f.u.shape, 255.0), None


def turtle(r, s):
    """an old map on its back, a beak, oars for arms"""
    r.apart['egg_belly'] = 'on'
    K = lambda n=0: coat(HIDE_, (dots(1.5, 5, 0.42, 1.0), HIDE_, -0.22), seed=3 + n, base=0.62); b, h = 'body_', 'head'; edge = coat(SHELL, (lambda f: 0.35 - np.abs(((f.X + f.Z) % 3.2) - 1.6), PLAS, 0), seed=9, base=0.5)
    r.c(b, edge, (0, 4.4, 2.8), (18.4, 1.8, 18.2)); r.c(b, scutes, (0, 6.2, 2.8), (16.4, 2.6, 16.8)); r.c(b, scutes, (0, 8.0, 2.8), (13.4, 1.8, 13.6)); r.c(b, scutes, (0, 9.2, 2.8), (9.4, 1.0, 9.6)); r.c(b, edge, (0, 4.4, 2.8), (15.4, 1.7, 20.4)); r.c(b, coat(PLAS, (stripes('Z', 4.2, 0.2, 3), PLAS, -0.25), seed=11), (0, 2.3, 2.2), (11.2, 2.8, 17.6)); r.c(b, K(), (0, 3.6, -7.4), (7.4, 3.4, 2.4)); r.lock(b, K(1), (0, 3.4, 12.2), (0, 0, 0), 2.2, 1.6, 1.4, 's', 'x')
    r.c('egg_belly_', coat(PLAS, seed=13), (0, 0.4, 2.0), (8.8, 1.8, 14.0))
    r.c(h, K(2), (0, 3.8, -9.4), (5.2, 4.4, 5.2)); r.c(h, K(3), (0, 6.1, -9.2), (3.8, 0.5, 3.8)); r.c(h, K(4), (0, 3.3, -12.2), (4.0, 3.0, 1.4)); bk = solid(R('3a3a24 6a6a40 a09e62 d0cc90'), base=0.55); r.c(h, bk, (0, 3.6, -13.0), (2.6, 1.9, 0.9)); r.c(h, bk, (0, 2.5, -13.2), (1.2, 0.8, 0.5)); r.c(h, BLACK, (0, 2.05, -12.0), (3.4, 0.25, 1.8)); j = r.bone('jaw', h, (0, 2.0, -9.8)); r.c(j, coat(PLAS, seed=14), (0, 1.5, -11.2), (3.4, 0.9, 3.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 2.68, 4.4, -10.8), (1.5, 1.4), iris('0c0a06 28200c 5a4a1c a48c48', side=q, pupil='big'), K(5), q, way='x', lid=0.22, tilt=4, deep=0.4, brow=0.35); g = f'{side}_front_leg'
        r.c(g, K(6), (q * 7.4, 2.6, -3.6), (5.0, 1.5, 4.4)); r.tilt(g, K(7), (q * 9.4, 2.6, -3.6), (0, q * -10, 0), (0 if q > 0 else -4.6, -0.6, -1.9), (4.6, 1.2, 4.0)); r.tilt(g, K(8), (q * 13.6, 2.6, -2.9), (0, q * -24, 0), (0 if q > 0 else -4.8, -0.45, -1.4), (4.8, 0.9, 2.8)); g = f'{side}_hind_leg'; x = q * 3.5; r.c(g, K(9), (x, 1.9, 12.8), (3.2, 1.3, 4.0)); r.c(g, K(10), (x + q * 0.4, 1.7, 16.2), (4.0, 1.0, 4.0)); [r.c(g, K(11), (x + q * 0.4 + i * 1.35, 1.6, 18.8), (1.1, 0.8, 1.6)) for i in (-1, 0, 1)]


def hatchling(r, s):
    K = lambda n=0: coat(HIDE_, seed=3 + n, base=0.62); b, h = 'body', 'head'; ridge = coat(SHELL, (lambda f: 0.4 - np.abs(((f.Z + 0.2) % 1.5) - 0.75) - 0.25, RIMS), seed=9, base=0.6); r.c(b, ridge, (0, 1.2, 1.1), (4.0, 0.9, 4.2)); r.c(b, ridge, (0, 1.9, 1.1), (3.0, 0.8, 3.2)); r.c(b, ridge, (0, 2.45, 1.1), (1.2, 0.5, 2.2)); r.c(b, coat(PLAS, seed=11), (0, 0.6, 1.0), (3.2, 0.7, 3.6)); r.c(h, K(2), (0, 1.8, -2.3), (2.9, 2.6, 2.6)); r.c(h, K(3), (0, 1.4, -3.8), (1.8, 1.3, 0.6)); r.c(h, BLACK, (0, 0.95, -3.7), (1.4, 0.15, 0.8)); j = r.bone('jaw', h, (0, 0.9, -2.6)); r.c(j, coat(PLAS, seed=14), (0, 0.65, -3.3), (1.6, 0.4, 1.4))
    for q, side in ((-1, 'right'), (1, 'left')): eye(r, h, (q * 1.5, 2.2, -3.0), (1.05, 1.1), iris('0c0a06 28200c 5a4a1c a48c48', side=q, pupil='big'), K(5), q, way='x', deep=0.3, brow=0.15); r.c(f'{side}_front_leg', K(6), (q * 3.0, 0.4, -0.6), (2.4, 0.5, 1.2)); r.c(f'{side}_hind_leg', K(7), (q * 2.7, 0.35, 2.6), (1.6, 0.45, 1.1))


# ---- the nautilus
CREAMS = R('6a5a4c a08e7a d6c6ac f2e8d2 fdf9ee ffffff'); FLAME = R('4a1008 86200e c44020 e87040 f8a878'); PURP = R('2a0e1c 54203a 864060 b4708c dca8bc'); ROTS = R('2a2c20 4c4e3a 78785a a2a07c cac6a0 e6e2c8'); MOLD = R('14240e 264418 3e6a26 60903c 90b864'); SLIME = R('0c1c1a 163430 265650 3e7c70 68a894')


def nautilus(r, s):
    """a house in the form of a snail's thought, and in its door a hundred fingers and two eyes like windows. It swims with its back to the front"""
    baby = 'baby' in r.layer; dead = s.get('dead', False); base, band = (ROTS, MOLD) if dead else (CREAMS, FLAME); k = 0.5 if baby else 1.0; oy, oz = (0, 0.2) if baby else (0, 0); cy, cz = 9.0, 0.0
    def V(p): return ((p[0]) * k, p[1] * 0.46 if baby else p[1], p[2] * k + oz)
    def flames(f):
        y, z = (f.Y / 0.46, (f.Z - oz) / k) if baby else (f.Y, f.Z); an = np.arctan2(y - cy, -(z - cz)); rr = np.hypot(y - cy, z - cz); return (np.cos(an * 7 + 0.5 * rr * 0.55) - 0.30 - 1.6 * (rr < 3.4) - 0.9 * (np.abs(f.X) / k > 6.2) * (rr < 4.6)) * 1.2
    def whorl(f):
        y, z = (f.Y / 0.46, (f.Z - oz) / k) if baby else (f.Y, f.Z); an = np.arctan2(y - cy, z - cz); rr = np.hypot(y - cy, z - cz); return np.where((abs(f.n[0]) > 0.7) & (rr < 7.6), 0.34 - np.abs(((rr - an * 0.62) % 3.9) - 1.95), -1)
    C = lambda n=0: coat(base, (flames, band, 0.02), (whorl, base, -0.3), *([(dots(3.4, 9, 0.34, 0.5), R('0c100a 181e14 2a3222'))] if dead else []), seed=3 + n, grain=4, jag=0.25); sh = 'shell'
    for i, (c, size) in enumerate((((0, 9.0, 0), (12.4, 14.6, 12.6)), ((0, 9.0, 0), (11.0, 17.8, 8.4)), ((0, 8.8, 0), (11.4, 9.6, 15.8)), ((0, 9.2, 0), (13.8, 9.4, 9.0)), ((0, 5.0, 7.0), (12.8, 9.4, 8.4)), ((0, 4.6, 11.4), (13.8, 8.8, 1.4)))): r.c(sh, C(i), V(c), tuple(v * (0.46 if baby and j == 1 else k) for j, v in enumerate(size)))
    L_ = lambda n=0: coat(PURP if not dead else SLIME, (dots(1.8 * k + 0.3, 5, 0.34, 0.8), CREAMS if not dead else MOLD), seed=23 + n); b = 'body'; T = lambda n=0: coat(s['arms'], (lambda f: 0.35 - np.abs(((f.Z / k) % 2.4) - 1.2), s['arms'], -0.2), seed=33 + n, base=0.62)
    r.c(b, L_(), V((0, 4.2, 10.7)), tuple(v * k for v in (9.6, 7.0, 7.8))); r.c(b, L_(1), V((0, 7.6, 11.4)), tuple(v * k for v in (9.0, 1.4, 8.0))); r.c(b, L_(2), V((0, 8.4, 9.6)), tuple(v * k for v in (6.4, 0.8, 5.4)))
    for q in (1, -1): x, y, z = V((q * 4.9, 5.4, 13.5)); eye(r, b, (x, y, z), (2.5 * k, 2.6 * k), iris(s['eye'], side=-q, pupil='round', glow=dead), L_(3), q, way='x', lid=0.12, deep=0.5, brow=0.5 * k)
    u, l = 'upper_mouth', 'lower_mouth'; r.c('inner_mouth', flat('1a0810'), V((0, 4.0, 14.2)), tuple(v * k for v in (5.6, 3.6, 1.4))); r.c('inner_mouth', solid(R('1a1412 3a2c26 6a5448 a08a74'), base=0.55), V((0, 4.2, 15.2)), tuple(v * k for v in (1.8, 1.8, 1.6)))
    for bone, y, xs, ln in ((u, 6.9, (-3.8, -1.9, 0, 1.9, 3.8), (5.0, 6.4, 5.4, 6.6, 4.6)), (u, 5.4, (-3.0, 3.0), (5.8, 5.2)), (l, 2.9, (-3.6, -1.2, 1.2, 3.6), (5.6, 6.6, 6.0, 5.4)), (l, 1.2, (-2.6, 0, 2.6), (6.2, 5.0, 6.4))):
        for i, (x, L) in enumerate(zip(xs, ln)): p = V((x, y, 14.0)); L = L - 1.2; n = r.tilt(bone, T(i), p, ((y - 4.2) * 2.4, x * 2.2, 0), tuple(v * k for v in (-0.6, -0.6, 0)), tuple(v * k for v in (1.2, 1.2, L * 0.62))); r.box(n, T(i + 5), (p[0] - 0.4 * k, p[1] - 0.4 * k, p[2] + L * 0.6 * k), tuple(v * k for v in (0.8, 0.8, L * 0.44)))
    if dead:
        void = flat('0a0c08'); r.c(sh, void, (6.86, 12.2, -2.4), (0.4, 3.8, 4.0)); r.c(sh, void, (-3.0, 17.7, 1.4), (3.4, 0.5, 3.6)); r.lock(sh, coat(MOLD, seed=50), (-6.8, 15.0, 1.0), (0, 0, 6), 6.0, 4.0, 0.7); r.lock(sh, coat(MOLD, seed=51), (2.0, 17.4, -4.4), (-8, 0, 0), 5.0, 4.4, 0.7, along='x'); r.c(sh, coat(MOLD, seed=52), (2.4, 18.0, -0.4), (5.0, 0.8, 6.0))
    if 'coral' in r.layer:
        def branch(bone, c, at, tall, seed):
            M = lambda n=0: solid(c, seed + n, base=0.6); x, y, z = at
            for i, (dx, dz, a, e, h_) in enumerate(((0, 0, 0, 0, 1.0), (0.6, 0.4, 0, -30, 0.7), (-0.6, -0.3, 0, 32, 0.74), (0.1, 0.8, 34, 0, 0.6), (0.2, -0.8, -34, 6, 0.55))): n = r.tilt(bone, M(i), (x + dx, y + 0.24 * tall * (i > 0), z + dz), (a, 0, e), (-0.6, 0, -0.6), (1.2, tall * h_ * 0.7, 1.2)); r.c(n, M(i + 6), (x + dx, y + 0.24 * tall * (i > 0) + tall * h_ * 0.78, z + dz), (1.7, tall * h_ * 0.26, 1.7))
        branch('yellow_coral', R('7a5204 c08c0c f4c82c ffec84'), (6.2, 13.6, 3.0), 6.6, 60); branch('red_coral', R('5a0a0c 9a1a1c dc3a34 fc8470'), (6.4, 4.4, -5.6), 7.0, 70); branch('blue_coral', R('0c1c6a 1c3cac 3c70ec 8cb4ff'), (-6.6, 5.4, -4.4), 6.8, 80); branch('pink_coral', R('6a1450 ac2c84 e860b8 ffa8dc'), (-3.6, 17.4, 5.4), 5.6, 90)


NA = dict(arms=R('6a1c14 a8362a dc6a50 f4a488 ffd8c4'), eye='7a3c04 cc7c10 f8bc38 fff0a0'); ZN = dict(dead=True, arms=R('101e1c 1e3a36 325a52 52847a 88b4a8'), eye='4a6a08 90c010 d8f84c f8ffb8')
PAL = R('3a4238 6a7464 a0a892 cfd3bc eef0e0 ffffff')
ALL = [F('cod', 'cod#main', cod, {'cod': dict(main=R('2a2014 4e3e28 7c6644 a88e64 ccb48a e8d8b4'), belly=R('8a7c62 c4b694 ece2c6 fbf7e8'), spot=R('2a1e12 4a3820 6e5634'), fin=R('3a2c1a 6a5436 a08660 d0b88e'))}), F('salmon', 'salmon#main', salmon, {'salmon': dict(main=R('3a0c0c 6e1c18 a83428 d45c48 f0947c ffc8b4'), back=R('18241c 2c4030 48644a 709068 a4bc94'), belly=R('7a6a5e b8a898 e4d8c8 f8f2e8'), fin=R('3a1c14 6a3826 a0603e d49468'))}),
       F('tropical_small', 'tropical_fish_small#main', tropical, {'tropical_a': {}, **{f'tropical_a_pattern_{i}': dict(marks=m, only=True) for i, m in SMALL.items()}}), F('tropical_large', 'tropical_fish_large#main', tropical, {'tropical_b': {}, **{f'tropical_b_pattern_{i}': dict(marks=m, only=True) for i, m in LARGE.items()}}),
       F('pufferfish_small', 'pufferfish_small#main', puffer, {'pufferfish_small': {}}), F('pufferfish_medium', 'pufferfish_medium#main', puffer, {'pufferfish_medium': {}}), F('pufferfish_big', 'pufferfish_big#main', puffer, {'pufferfish_big': {}}),
       F('squid', 'squid#main', squid, {'squid': dict(main=DEEP, eye='8a94a8 c8d0dc f0f4f8 ffffff')}), F('squid_baby', 'squid_baby#main', squid, {'squid_baby': dict(main=DEEP, eye='8a94a8 c8d0dc f0f4f8 ffffff')}), F('glow_squid', 'glow_squid#main', squid, {'glow_squid': dict(main=GLOW, glow=True, eye='4ac8a8 8cf4d4 d0fff0 ffffff')}), F('glow_squid_baby', 'glow_squid_baby#main', squid, {'glow_squid_baby': dict(main=GLOW, glow=True, eye='4ac8a8 8cf4d4 d0fff0 ffffff')}),
       F('dolphin', 'dolphin#main', dolphin, {'dolphin': {}}), F('dolphin_baby', 'dolphin_baby#main', calf_, {'dolphin_baby': {}}), F('frog', 'frog#main', frog, FROGS), F('tadpole', 'tadpole#main', tadpole, {'tadpole': {}}), F('axolotl', 'axolotl#main', axolotl, {f'axolotl_{k}': v for k, v in AX.items()}), F('axolotl_baby', 'axolotl_baby#main', axolotl, {f'axolotl_{k}_baby': v for k, v in AX.items()}),
       F('turtle', 'turtle#main', turtle, {'turtle': {}}), F('turtle_baby', 'turtle_baby#main', hatchling, {'turtle_baby': {}}), F('nautilus', 'nautilus#main', nautilus, {'nautilus': NA}), F('nautilus_baby', 'nautilus_baby#main', nautilus, {'nautilus_baby': NA}), F('zombie_nautilus', 'zombie_nautilus#main', nautilus, {'zombie_nautilus': ZN}), F('zombie_nautilus_coral', 'zombie_nautilus_coral#main', nautilus, {'zombie_nautilus_coral': ZN})]
if __name__ == '__main__': [write(a()) for a in ALL]
