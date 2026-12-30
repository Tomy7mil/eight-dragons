"""Those of whom one is afraid in the Echo. The measure is the warden: blind, wrong and patient. Limbs too long, one joint too many, ears and mouths where eyes should be; pale skin over black, and hardly any light."""
from life import *

INK = ramp('090b10 12161e 1c232c 28313b 38434d 4e5b66'); DEAD = ramp('2c2c32 4c4b50 6e6b6c 908b87 b0a99f cfc8ba'); MAW = ramp('020203 060608 0c0b0f 151318'); TEETH = ramp('5a5448 847c6a aaa28c ccc4ac e4deca')
WET = ramp('080c11 0f161d 18222b 22303a 314450 486068'); COLD = ramp('0a3038 14606a 2ca0a4 8ce0dc e6fffa'); HAIR = ramp('0a0c10 14181e 20262d 2e363e 424c54')


def ear(x0, y0, sd, wide, high, seed=5, colours=DEAD, thin=0.0):
    """a sail of skin that stands on its point: folds that run round from the root, veins, and a border that is dark, uneven and torn. thin: how much light comes through it"""
    def m(f):
        a, b = (f.x - x0) * sd, f.y - y0; t = np.clip(b / high, 0, 1); n1 = noise(np.stack([a * 0, b, 0 * a + seed], -1), 1.9, seed + 7); n2 = noise(np.stack([a, b, 0 * a + seed], -1), 1.1, seed + 8); out = wide * (0.16 + 0.84 * np.sin(np.pi * np.clip(t * 0.94 + 0.05, 0, 1)) ** 0.75) * (1 - 0.25 * t) * (0.86 + 0.18 * n1); inn = -wide * 0.12 * np.sin(np.pi * t)
        # here and there a piece is missing
        gap = np.abs(((b + 3 * n1 + seed * 1.7) / (high * 0.31)) % 1 - 0.5) * 2; out = out - wide * 0.3 * np.clip((gap - 0.86) / 0.14, 0, 1) * (t > 0.24); on = (b > 0) & (b < high * (0.94 + 0.06 * n2)) & (a > inn) & (a < out)
        q = np.clip((a - inn) / np.maximum(out - inn, 1e-3), 0, 1); edge = np.minimum((out - a), (high * 0.97 - b) * 0.7); r = np.hypot(a, b * 0.8); fold = np.abs(((r / 2.6 + 0.6 * q) % 1) - 0.5) * 2
        tt = 0.42 + 0.2 * fold - 0.2 * np.exp(-((q - 0.42) / 0.2) ** 2) * (1 - t) + 0.1 * (noise(f.p, 5, seed) - 0.5) - 0.34 * np.exp(-np.maximum(edge, 0) / (0.7 + 0.9 * n2)); rgb, _, _ = tone(f, tt, colours, steps=9, ao=0); vein = on & (np.abs(noise(np.stack([a, b, 0 * a], -1), 4.4, seed + 2) - 0.5) < 0.016); rgb = np.where(vein[..., None], rgb * 0.55, rgb)
        if not thin: return rgb, np.where(on, 255.0, 0), None
        glow = thin * 255 * np.clip(edge / (wide * 0.3), 0, 1) * np.clip(1.1 - 1.1 * t, 0, 1) * (0.5 + 0.5 * fold) * ~vein; return rgb, np.where(on, 255.0, 0), (np.broadcast_to(np.array(hexc('5a8a88'), float), rgb.shape), np.where(on, glow, 0))
    return m


def rags(mat, depth, y0, seed=3, wide=2.2, least=0.55):
    """cloth or skin that ends in shreds"""
    def m(f):
        rgb, a, g = mat(f); n = noise(np.stack([f.x + f.z * 0.7, 0 * f.x, 0 * f.x], -1), wide, seed); end = depth * (least + (1 - least) * n); a = np.where(y0 - f.y > end, 0.0, a); return rgb, a, None if g is None else (g[0], np.where(a > 0, g[1], 0))
    return m


def cloth(colours, seed=5, base=0.42, fold=3.4):
    """heavy cloth: broad folds that hang down"""
    def m(f):
        s = f.x if f.side in 'ns' else f.z; k = np.abs(((s / fold + 0.35 * noise(f.p, (6, 14, 6), seed)) % 1) - 0.5) * 2; t = base + 0.24 * (k - 0.5) * (f.side not in 'ud') + 0.12 * (noise(f.p, (9, 16, 9), seed + 1) - 0.5) + 0.06 * (f.t - 0.5); return tone(f, t, colours, steps=9)
    return m


def level(r, parent, yaw):
    """the turn that lays a hand flat on the ground, whatever the limb above it does"""
    from scipy.optimize import minimize
    want = _turn(r, (0, yaw, 0)); up = _whole(r, parent); return tuple(minimize(lambda a: ((up @ _turn(r, a) - want) ** 2).sum(), (0, 0, 0), method='Nelder-Mead', options=dict(xatol=1e-3, fatol=1e-6, maxiter=4000)).x)


def _turn(r, a):
    q = Fine('q', 1); q.bone('a', None, (0, 0, 0), a); return q._matrices({})['a'][:3, :3]


def _whole(r, bone): return r._matrices({})[bone][:3, :3]


def finger(r, bone, mat, at, r0, parts, w, nail=None):
    """a chain of thin bones with knuckles; parts: (length, turn of the next one)"""
    n = bone; p = np.array(at, float); turn = r0
    for i, (L, nx) in enumerate(parts):
        n = r.tilt(n, mat, tuple(p), turn, (-w / 2, -L, -w / 2), (w, L + 0.4, w)); r.box(n, mat, (p[0] - w * 0.68, p[1] - w * 0.68, p[2] - w * 0.68), (w * 1.36, w * 1.36, w * 1.36)); p = p - (0, L, 0); turn = nx; w *= 0.86
    if nail is not None: r.tilt(n, nail, tuple(p), (0, 0, 0), (-w * 0.4, -1.8, -w * 0.4), (w * 0.8, 2, w * 0.8))
    return n


def mouth(r, name, bone, c, w, lips, dark, teeth, turn=(0, 0, 0), n=None):
    """a mouth that is shut: two lips, teeth behind them and the dark, which opens"""
    x, y, z = c; m = r.bone(name, bone, c, turn); u, l, d = (r.bone(name + q, m, c) for q in ('_u', '_l', '_d')); r.box(d, dark, (x - w * 0.44, y - 0.25, z - 0.1), (w * 0.88, 0.5, 0.6)); n = n or max(3, int(w / 0.95))
    r.box(u, lips, (x - w / 2, y + 0.05, z - 0.7), (w, 0.9, 1.1)); r.box(l, lips, (x - w / 2 + 0.2, y - 0.95, z - 0.7), (w - 0.4, 0.9, 1.1))
    for i in range(n): q = x + (i - (n - 1) / 2) * (w * 0.8 / n); r.box(u, teeth, (q - 0.28, y - 0.7, z - 0.32), (0.56, 1.2, 0.4)); r.box(l, teeth, (q - 0.28, y - 0.5, z - 0.32), (0.56, 1.1, 0.4))
    return m


def gape(name, L, *q, much=1.0):
    """keys that open a mouth: (tick, from 0 to 1) ..."""
    f = lambda v: ' / '.join(f'{t} {v(o * much)}' for t, o in q); return {f'{name}_u.p': f(lambda o: f'0,{1.5 * o:.2f},0'), f'{name}_l.p': f(lambda o: f'0,{-2.1 * o:.2f},0'), f'{name}_d.s': f(lambda o: f'1,{1 + 7 * o:.2f},1')}


# =========================================================================================== the listener
@life
def listener():
    """It hangs under the caps, folded like something forgotten. Then it opens: four limbs with a joint too many, and all of it ears."""
    r = Fine('listener', 2, 1.0); ink = flesh(INK, seed=61, base=0.44); pale = flesh(DEAD, seed=63, base=0.5); skin = flesh(DEAD, seed=65, base=0.36); dark = flesh(MAW, seed=67, base=0.4); tooth = charred(TEETH, seed=69, base=0.6)
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 19, 2)); r.box('body', ink, (-2.3, 16.8, 0), (4.6, 4.2, 9)); r.bone('back', 'body', (0, 19, 7)); r.box('back', ink, (-3.6, 16, 7), (7.2, 5.4, 5.4)); r.box('back', skin, (-2.6, 20.6, 7.6), (5.2, 1.6, 4))
    r.bone('front', 'body', (0, 19, 0)); r.box('front', ink, (-4.4, 15.4, -10), (8.8, 7.4, 10.6)); r.box('front', skin, (-5.4, 21, -9.6), (10.8, 2.8, 6.4)); r.box('front', dark, (-3, 14.8, -9), (6, 1.2, 8.6))
    for i in range(5):
        for sd in (-1, 1): k = r.tilt('front', pale, (sd * 4.5, 21.6, -9 + i * 2.2), (0, 0, sd * -5), (-0.45, -5.6 + 0.3 * i, -0.45), (0.9, 5.6 - 0.3 * i, 0.9)); r.tilt(k, pale, (sd * 4.5, 16.2 + 0.3 * i, -9 + i * 2.2), (0, 0, sd * 58), (-0.4, -3.4, -0.4), (0.8, 3.6, 0.8))
    for i in range(9): z = -9.4 + i * 2.5; p = 'front' if i < 4 else 'body' if i < 7 else 'back'; r.tilt(p, pale, (0, (23.4, 23.6, 23.4, 22.6, 21, 20.8, 20.8, 21.8, 21.4)[i], z), (24, 0, 0), (-0.7, 0, -0.6), (1.4, 1.7, 1.3))
    # neck in two parts, and a head with nothing on it but a mouth
    r.bone('neck', 'front', (0, 20.6, -9), (-24, 0, 0)); r.box('neck', ink, (-1.7, 18.6, -16.4), (3.4, 3.8, 8)); r.bone('neck2', 'neck', (0, 20.6, -16), (20, 0, 0)); r.box('neck2', skin, (-1.4, 19, -22.4), (2.8, 3.2, 7)); r.bone('head', 'neck2', (0, 20.8, -22), (16, 0, 0))
    r.box('head', pale, (-3.2, 18.6, -29.4), (6.4, 5.2, 8.4)); r.box('head', pale, (-2.6, 18.6, -35), (5.2, 4.2, 6.2)); r.box('head', pale, (-1.9, 18.6, -39), (3.8, 3, 4.6)); r.box('head', skin, (-2.3, 23.2, -28.6), (4.6, 1.2, 6.6)); r.tilt('head', skin, (0, 22.8, -30), (14, 0, 0), (-1.6, -0.8, -6.6), (3.2, 1.2, 7)); r.box('head', dark, (-2.2, 17.8, -37.6), (4.4, 1, 15.6))
    r.bone('jaw', 'head', (0, 18.4, -22.6)); r.box('jaw', pale, (-2.8, 15.9, -31.4), (5.6, 1.8, 9.2)); r.box('jaw', pale, (-2, 16, -38), (4, 1.6, 7.2)); r.box('jaw', dark, (-1.8, 17.2, -37), (3.6, 0.6, 14.4))
    for i in range(9):
        for sd in (-1, 1): L = (2.8, 1.8, 2.4, 1.6, 2.1, 1.5, 1.8, 1.3, 1.5)[i]; w = 1.45 if i < 3 else 2.05; r.box('head', tooth, (sd * w - 0.28, 18.8 - L, -38.4 + i * 1.75), (0.56, L, 0.56)); r.box('jaw', tooth, (sd * (w + 0.15) - 0.28, 17.1, -37.6 + i * 1.75), (0.56, L * 0.8, 0.56))
    for i in range(3): q = (i - 1) * 1.0; r.box('head', tooth, (q - 0.28, 16.2, -39), (0.56, 2.7, 0.56)); r.box('jaw', tooth, (q + 0.22, 17.1, -38.2), (0.56, 2, 0.56))
    for n, sd in SIDES:
        e = r.bone(f'{n}_ear', 'head', (sd * 2.8, 22.6, -25), (-14, sd * 24, sd * 26)); x, y, z = sd * 2.8, 22.6, -25; r.box(e, ear(x, y - 1, sd, 12, 23), (x - (2 if sd > 0 else 14), y - 1, z), (16, 24, 0)); r.tilt(e, skin, (x, y - 1.4, z), (0, 0, sd * 12), (-1, 0, -0.8), (2, 5, 1.8)); r.tilt(e, skin, (x, y - 1, z), (0, 0, sd * -7), (-0.5, 3, -0.4), (1, 13, 0.8))
        # ears where there should be none
        for k, (p, at, t, w, h) in enumerate((('neck', (sd * 1.6, 21.6, -13), (-20, sd * 50, sd * 46), 4.6, 8), ('front', (sd * 4.8, 22.4, -6.6), (-14, sd * 60, sd * 52), 5.4, 10), ('body', (sd * 2.3, 20.4, 3), (0, sd * 70, sd * 56), 4, 7))): q = r.bone(f'{n}_ear{k}', p, at, t); r.box(q, ear(at[0], at[1] - 0.4, sd, w, h, 7 + k), (at[0] - (1 if sd > 0 else w), at[1] - 0.4, at[2]), (w + 1, h, 0))
        # limbs: up and out, down, and once more
        for q, hip, a, b, c, w in (('f', (sd * 4.6, 21.6, -7), (-14, 0, sd * -126), (0, 0, sd * 116), (10, 0, sd * 16), (13, 17, 11, 2.2)), ('b', (sd * 3.2, 18.4, 10.4), (22, 0, sd * -118), (0, 0, sd * 104), (-14, 0, sd * 18), (12, 14, 9.4, 2.4))):
            L1, L2, L3, t = w; m = q + n; X, YY, Z = hip; r.bone(f'{m}_leg', 'front' if q == 'f' else 'back', hip, a); r.box(f'{m}_leg', ink, (X - t / 2, YY - L1, Z - t / 2), (t, L1 + 1, t)); r.bone(f'{m}_shin', f'{m}_leg', (X, YY - L1, Z), b); r.c(f'{m}_shin', skin, (X, YY - L1, Z), (t * 1.12, t * 1.3, t * 1.12)); r.box(f'{m}_shin', ink, (X - t * 0.42, YY - L1 - L2, Z - t * 0.42), (t * 0.84, L2, t * 0.84))
            r.bone(f'{m}_wrist', f'{m}_shin', (X, YY - L1 - L2, Z), c); r.c(f'{m}_wrist', skin, (X, YY - L1 - L2, Z), (t * 0.94, t * 1.2, t * 0.94)); r.box(f'{m}_wrist', pale, (X - t * 0.34, YY - L1 - L2 - L3, Z - t * 0.34), (t * 0.68, L3, t * 0.68)); y0 = YY - L1 - L2 - L3; r.bone(f'{m}_foot', f'{m}_wrist', (X, y0, Z), level(r, f'{m}_wrist', sd * (-12 if q == 'f' else -26))); r.c(f'{m}_foot', pale, (X, y0 - 0.2, Z - 0.6), (3.2, 1.6, 3.4))
            for i in range(4): finger(r, f'{m}_foot', pale, (X + (i - 1.5) * 1.0, y0, Z - 1.6), (-74, (i - 1.5) * -17, 0), ((3.8, (-26, 0, 0)), (3.6, (30, 0, 0))), 0.9, tooth)
    limbs = ('fr', 'fl', 'br', 'bl'); sg = lambda n: -1 if n[1] == 'r' else 1
    twitch = lambda k, a: {f'{n}_ear{i}': ((a * 0.5, sd * a, 0), 0.13 * i + (0.4 if sd > 0 else 0) + k, (0, 0, 0), 2 + i % 2) for n, sd in SIDES for i in range(3)}
    r.wave('idle', 90, {'front.s': ((0.012, 0.02, 0), 0), 'neck': ((2, 9, 0), 0.1), 'neck2': ((2, 8, 0), 0.2), 'head': ((3, 6, 12), 0.3), 'r_ear': ((0, 12, 7), 0, (0, 0, 0), 2), 'l_ear': ((0, -12, -7), 0.35, (0, 0, 0), 3), 'body.p': ((0, 0.4, 0), 0.2), 'jaw': ((2, 0, 0), 0.1, (4, 0, 0)), **twitch(0, 12)})
    w = {'body.p': ((0, 0.8, 0), 0.1, (0, -2.4, 0), 2), 'front': ((3, 5, 2), 0.05), 'back': ((-3, -5, -2), 0.05), 'neck': ((3, 0, 0), 0.2, (14, 0, 0), 2), 'head': ((2, 0, 5), 0.5, (-8, 0, 0), 2), 'r_ear': ((0, 5, 5), 0.2, (0, 24, 0), 2), 'l_ear': ((0, 5, 5), 0.2, (0, -24, 0), 2), 'jaw': ((4, 0, 0), 0, (8, 0, 0), 2), **twitch(0, 8)}
    for n, ph in (('fr', 0), ('bl', 0.08), ('fl', 0.5), ('br', 0.58)): sd = sg(n); w[f'{n}_leg'] = ((-26, sd * 12, sd * -9), ph, (0, 0, 0)); w[f'{n}_shin'] = ((-10, 0, sd * -16), ph + 0.25); w[f'{n}_wrist'] = ((22, 0, sd * 8), ph + 0.3); w[f'{n}_foot'] = ((14, 0, 0), ph + 0.35)
    r.wave('walk', 18, w); F = flick
    ears = lambda L, *q: {k: v for n, sd in SIDES for k, v in {f'{n}_ear': F(L, *(f'{t} {x},{sd * y},{sd * z}' for t, x, y, z in q))}.items()}
    r.anim('listen', 52, {'neck': F(52, '8 -26,0,0 o', '10 -26,34,0', '26 -28,36,0', '29 -20,-38,0 o', '42 -20,-36,0'), 'head': F(52, '8 -6,0,30 o', '26 -8,0,40', '29 -10,0,-34 o', '42 -8,0,-40'), 'jaw': F(52, '8 16,0,0', '42 22,0,0'), **ears(52, (8, -10, -30, -20), (26, -6, -34, -24), (29, -10, -26, -14), (42, -8, -34, -22)), 'fr_leg': F(52, '8 -30,0,14 o', '42 -28,0,14'), 'fr_shin': F(52, '8 40,0,30 o', '42 40,0,30'), 'fr_wrist': F(52, '8 30,0,0 o', '42 26,0,0')})
    r.anim('bite', 24, {'body.p': F(24, '7 0,-3,5 o', '10 0,-2.6,-8 i', '14 0,-2.4,-7'), 'neck': F(24, '7 -40,0,0 o', '10 34,0,0 i', '14 28,0,0'), 'neck2': F(24, '7 40,0,0 o', '10 -16,0,0 i', '14 -14,0,0'), 'head': F(24, '7 -22,0,16 o', '10 -4,0,0 i', '13 -4,0,20', '16 -4,0,-18'), 'jaw': F(24, '6 66,0,0 o', '9 70,0,0', '10 2,0,0 i'), **ears(24, (6, 10, 34, 20), (14, 10, 34, 20))})
    r.anim('rake', 26, {'front': F(26, '7 -26,-16,12 o', '11 14,20,-10 i', '16 12,18,-8'), 'body': F(26, '7 -8,0,0', '11 6,0,0 i'), 'fr_leg': F(26, '7 -60,0,-30 o', '11 -50,0,96 i', '16 -44,0,90'), 'fr_shin': F(26, '7 0,0,60 o', '11 -30,0,-70 i', '16 -26,0,-60'), 'fr_wrist': F(26, '7 50,0,0', '11 -20,0,0 i'), 'neck': F(26, '7 14,0,0', '11 -14,0,0'), 'jaw': F(26, '7 20,0,0', '11 50,0,0'), **ears(26, (7, 0, 28, 14), (16, 0, 28, 14))})
    fr, bk = ('fr', 'fl'), ('br', 'bl')
    r.anim('pounce', 42, {'body.p': F(42, '12 0,-9,4 o', '15 0,2,0', '26 0,-5,0', '32 0,-4,0'), 'body': F(42, '12 6,0,0', '16 -28,0,0 o', '24 12,0,0', '30 6,0,0'), 'neck': F(42, '12 30,0,0', '16 -14,0,0', '24 30,0,0'), 'jaw': F(42, '14 16,0,0', '18 66,0,0', '25 66,0,0', '26 0,0,0 i'), **{f'{n}_leg': F(42, f'12 0,0,{sg(n) * -10} o', f'16 -96,0,{sg(n) * 40} o', f'24 -80,0,{sg(n) * 30}', '26 0,0,0 i') for n in fr}, **{f'{n}_shin': F(42, f'12 0,0,{sg(n) * 16} o', f'16 0,0,{sg(n) * -70} o', f'24 0,0,{sg(n) * -50}', '26 0,0,0 i') for n in fr}, **{f'{n}_leg': F(42, f'12 0,0,{sg(n) * -12} o', f'16 70,0,{sg(n) * 40} o', '24 40,0,0', '26 0,0,0 i') for n in bk}, **{f'{n}_shin': F(42, f'12 0,0,{sg(n) * 22} o', f'16 0,0,{sg(n) * -60} o', '26 0,0,0') for n in bk}, **ears(42, (12, 0, -20, -10), (16, 30, 40, 24), (30, 20, 34, 16))})
    # its cry: all its ears open: 14 to 30
    r.anim('shriek', 44, {'front': F(44, '10 12,0,0', '14 -24,0,0 o', '32 -22,0,0'), 'neck': F(44, '10 28,0,0', '14 -28,0,0 o', '32 -26,0,0'), 'neck2': F(44, '10 20,0,0', '14 -10,0,0 o', '32 -8,0,0'), 'head': F(44, '10 16,0,0', '14 -8,0,0 o', '18 -6,10,14', '22 -8,-10,-14', '26 -6,10,14', '32 -8,0,0'), 'jaw': F(44, '10 0,0,0', '14 78,0,0 o', '20 70,0,0', '26 80,0,0', '32 72,0,0'), **ears(44, (10, 10, 36, 20), (14, -10, -36, -20), (18, -6, -28, -12), (22, -10, -38, -22), (26, -6, -28, -12), (32, -10, -36, -20)), **{f'{n}_ear{i}': F(44, f'14 0,{sd * -40},{sd * -20} o', f'32 0,{sd * -36},{sd * -16}') for n, sd in SIDES for i in range(3)}})
    # as it hangs: head down, wrapped in its own arms, its ears over its face
    hang = {'body': (90, 0, 0), 'body.p': (0, 1, -2), 'neck': (70, 0, 0), 'neck2': (62, 0, 0), 'head': (10, 0, 0), 'jaw': (0, 0, 0)}
    for n, sd in SIDES: hang |= {f'{n}_ear': (54, sd * -20, sd * -34), f'f{n}_leg': (-60, 0, sd * 118), f'f{n}_shin': (150, 0, sd * -116), f'f{n}_wrist': (-126, sd * 10, sd * -34), f'f{n}_foot': (50, 0, 0), f'b{n}_leg': (118, 0, sd * 112), f'b{n}_shin': (-92, 0, sd * -104), f'b{n}_wrist': (84, 0, sd * -18), f'b{n}_foot': (0, 0, 0), **{f'{n}_ear{i}': (0, sd * 20, sd * 60) for i in range(3)}}
    v = lambda q: ','.join(f'{x:g}' for x in q); r.anim('hang', 160, {**{k: f'0 {v(q)} / 160 {v(q)}' for k, q in hang.items()}, 'front.s': '0 1,1,1 / 40 1.03,1.05,1 / 80 1,1,1 / 120 1.03,1.05,1 / 160 1,1,1', 'root': '0 0,0,0 / 40 0,4,1 / 80 0,0,0 / 120 0,-4,-1 / 160 0,0,0'}, loop=True)
    op = {**hang, 'neck': (0, 0, 0), 'neck2': (-30, 0, 0), 'head': (-40, 0, 24), 'jaw': (34, 0, 0)}
    for n, sd in SIDES: op |= {f'{n}_ear': (0, sd * -24, sd * -10), f'f{n}_leg': (-30, 0, sd * 40), f'f{n}_shin': (20, 0, sd * -60), f'f{n}_wrist': (0, 0, 0), f'f{n}_foot': (0, 0, 0), **{f'{n}_ear{i}': (0, 0, 0) for i in range(3)}}
    late = {'neck': 4, 'neck2': 8, 'head': 12, 'jaw': 26, 'fr_leg': 6, 'fr_shin': 10, 'fr_wrist': 14, 'fl_leg': 14, 'fl_shin': 18, 'fl_wrist': 22}; r.anim('unfold', 40, {k: f'0 {v(q)} / {late.get(k, 16)} {v(q)} / {min(39, late.get(k, 16) + 13)} {v(op[k])} o' for k, q in hang.items()}, hold=True)
    spread = {'body': (20, 0, 0), 'neck': (-20, 0, 0), 'jaw': (50, 0, 0), **{f'{n}_leg': (-20 if n[0] == 'f' else 20, 0, sg(n) * 24) for n in limbs}, **{f'{n}_shin': (0, 0, sg(n) * -50) for n in limbs}}
    r.anim('fall', 20, {k: f'0 {v(q)} / 10 {v([x * 1.08 for x in q])} / 20 {v(q)}' for k, q in spread.items()}, loop=True); r.anim('land', 24, {**{k: f'0 {v(q)} / 3 0,0,0 i' for k, q in spread.items()}, 'body.p': '3 0,0,0 / 5 0,-11,0 o / 12 0,-9,0 / 24 0,0,0', **{f'{n}_leg': f'0 0,0,{sg(n) * 24} / 5 0,0,{sg(n) * -26} o / 12 0,0,{sg(n) * -20} / 24 0,0,0' for n in limbs}, **{f'{n}_shin': f'0 0,0,{sg(n) * -50} / 5 0,0,{sg(n) * 40} o / 12 0,0,{sg(n) * 32} / 24 0,0,0' for n in limbs}, 'neck': '5 30,0,0 / 12 26,0,0 / 18 -30,0,0 / 24 0,0,0'})
    r.anim('rise', 30, {'root.p': '0 0,-30,0 / 14 0,-14,0 / 24 0,0,0 o', 'body': '0 -40,0,0 / 14 -30,0,0 / 30 0,0,0', 'neck': '0 -40,0,0 / 18 -30,20,0 / 30 0,0,0', 'jaw': '0 0,0,0 / 16 60,0,0 / 30 0,0,0'}); r.anim('sink', 30, {'root.p': '0 0,0,0 / 30 0,-34,0 i', 'body': '0 0,0,0 / 30 10,0,0', 'neck': '0 0,0,0 / 20 40,0,0'}, hold=True)
    r.anim('death', 36, {'body.p': '8 0,2,0 o / 20 0,-14,0 i / 36 0,-15,0', 'body': '8 -20,0,10 o / 20 0,0,-24 i / 36 0,0,-26', 'neck': '8 -40,0,0 / 20 26,0,0 / 28 34,20,0', 'head': '8 0,0,40 / 28 10,0,-30', 'jaw': '8 70,0,0 / 28 30,0,0', 'r_ear': '8 0,-40,-30 / 24 50,30,-30', 'l_ear': '8 0,40,30 / 24 50,-30,30', **{f'{n}_leg': f'8 -20,0,{sg(n) * 20} / 22 0,0,{sg(n) * -20} / 36 {-30 if n[0] == "f" else 30},0,{sg(n) * 50}' for n in limbs}, **{f'{n}_shin': f'22 0,0,{sg(n) * 40} / 36 0,0,{sg(n) * 40}' for n in limbs}}, hold=True); return r


# =========================================================================================== the gnawer
@life
def bone_gnawer():
    """Ribs, one behind the other, that walk on hands. It has two more hands where jaws should be. It swims through the dust and comes up where one stands."""
    r = Fine('bone_gnawer', 2, 1.0); bone = charred(BONE, seed=21, base=0.54, rough=0.22); pale = flesh(DEAD, seed=22, base=0.5); dark = flesh(MAW, seed=25, base=0.4); tooth = charred(TEETH, seed=26, base=0.6); Y = 10; N = 7
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, Y, -4)); p = 'body'; names = []
    for i in range(N):
        z = -12 + i * 6; w = (8, 10, 10.6, 10, 8.8, 7.2, 5.6)[i]; n = r.bone(f'seg{i}', p, (0, Y, z)) if i else 'body'; h = (6, 7.4, 7.8, 7.2, 6.2, 5.2, 4.2)[i]
        r.box(n, dark, (-w * 0.26, Y - h * 0.3, z), (w * 0.52, h * 0.8, 6.2)); r.box(n, bone, (-1.5, Y + h * 0.5, z - 0.3), (3, 2.4, 5.6)); r.tilt(n, bone, (0, Y + h * 0.5 + 2, z + 2), (38, 0, 0), (-0.7, 0, -0.8), (1.4, 4 - i * 0.3, 1.6))
        for k in range(2):
            for sd in (-1, 1): a = r.tilt(n, bone, (sd * 1.2, Y + h * 0.5 + 1.2, z + 1 + k * 2.8), (0, 0, sd * -76), (-0.6, -w * 0.5, -0.7), (1.2, w * 0.52, 1.4)); b = r.tilt(a, bone, (sd * 1.2, Y + h * 0.5 + 1.2 - w * 0.48, z + 1 + k * 2.8), (0, 0, sd * 64), (-0.55, -h * 0.72, -0.65), (1.1, h * 0.76, 1.3)); r.tilt(b, bone, (sd * 1.2, Y + h * 0.5 + 1.2 - w * 0.48 - h * 0.7, z + 1 + k * 2.8), (0, 0, sd * 66), (-0.5, -w * 0.3, -0.6), (1, w * 0.32, 1.2))
        for sd, q in ((-1, 'r'), (1, 'l')):
            x = sd * w * 0.42; L1, L2 = 9 - i * 0.4, 11.6 - i * 0.55; a = r.bone(f'{q}{i}_a', n, (x, Y + 1.6, z + 3), (0, sd * (30 - i * 11), sd * -116)); r.box(a, pale, (x - 0.9, Y + 1.6 - L1, z + 2.1), (1.8, L1 + 0.6, 1.8)); b = r.bone(f'{q}{i}_b', a, (x, Y + 1.6 - L1, z + 3), (0, 0, sd * 100)); r.c(b, pale, (x, Y + 1.6 - L1, z + 3), (2.1, 2.2, 2.1)); r.box(b, pale, (x - 0.7, Y + 1.6 - L1 - L2, z + 2.3), (1.4, L2, 1.4))
            y0 = Y + 1.6 - L1 - L2; hd = r.bone(f'{q}{i}_h', b, (x, y0, z + 3), level(r, b, sd * -30)); r.c(hd, pale, (x, y0 - 0.1, z + 2.6), (2.6, 1.3, 2.8)); [finger(r, hd, pale, (x + (j - 1) * 0.95, y0, z + 1.6), (-76, (j - 1) * -20, 0), ((2.8, (-24, 0, 0)), (2.6, (0, 0, 0))), 0.75) for j in range(3)]
        names.append(n); p = n
    # a long skull with nothing in it, and two hands that feed it
    r.bone('head', 'body', (0, Y + 1, -12)); r.box('head', bone, (-3.6, Y - 0.6, -20), (7.2, 5.4, 8.6)); r.box('head', bone, (-2.6, Y - 0.6, -25.4), (5.2, 3.8, 6)); r.box('head', bone, (-2.6, Y + 4.6, -18.6), (5.2, 1.3, 6.4)); r.box('head', dark, (-2.2, Y - 1.4, -24.6), (4.4, 1, 11)); r.box('head', bone, (-2.4, Y - 3.4, -23.4), (4.8, 1.8, 10))
    for sd in (-1, 1):
        r.c('head', dark, (sd * 2.9, Y + 2.2, -19.6), (1.8, 2.2, 1.2)); [r.box('head', tooth, (sd * 1.9 - 0.3, Y - 2, -25 + j * 1.6), (0.6, 1.7, 0.6)) for j in range(6)]; [r.box('head', tooth, (sd * 1.7 - 0.3, Y - 1.9, -22.8 + j * 1.6), (0.6, 1.4, 0.6)) for j in range(5)]
        q = 'l' if sd > 0 else 'r'; x = sd * 4.2; j = r.bone(f'{q}_jaw', 'head', (x, Y - 1, -15), (4, sd * -26, 0)); r.box(j, pale, (x - 0.9, Y - 1.9, -25), (1.8, 1.8, 10.4)); k = r.bone(f'{q}_palm', j, (x, Y - 1, -25), (0, sd * 40, 0)); r.box(k, pale, (x - 0.8, Y - 2.8, -28.6), (1.6, 3.6, 4)); [finger(r, k, pale, (x, Y + 0.3 - f * 1.1, -28.2), (-90, 0, 0), ((3.4, (0, 0, sd * 26)), (3, (0, 0, sd * 30)), (2, (0, 0, 0))), 0.8, tooth) for f in range(4)]
    legs = lambda amp: {f'{q}{i}_a': ((0, sd * amp, 0), ((i % 2) * 0.5 + (0.5 if sd > 0 else 0) + i * 0.08) % 1) for i in range(N) for sd, q in ((-1, 'r'), (1, 'l'))} | {f'{q}{i}_b': ((0, 0, sd * -amp * 0.8), ((i % 2) * 0.5 + (0.5 if sd > 0 else 0) + i * 0.08 + 0.25) % 1) for i in range(N) for sd, q in ((-1, 'r'), (1, 'l'))}; F = flick
    r.wave('idle', 70, {'body.p': ((0, 0.4, 0), 0), 'head': ((3, 8, 4), 0.2), 'r_jaw': ((0, 7, 0), 0, (0, 0, 0), 2), 'l_jaw': ((0, -7, 0), 0.3, (0, 0, 0), 2), 'r_palm': ((0, 9, 0), 0.2, (0, 0, 0), 3), 'l_palm': ((0, -9, 0), 0.6, (0, 0, 0), 3), **{n: ((1.4, 2.4, 0), 0.1 * i) for i, n in enumerate(names) if i}})
    r.wave('walk', 14, {**legs(22), 'body.p': ((0, 0.6, 0), 0.1, (0, 0, 0), 2), 'body': ((0, 4, 0), 0), **{n: ((0, 6, 0), -0.14 * i) for i, n in enumerate(names) if i}, 'head': ((2, 5, 0), 0.4)})
    r.anim('bite', 26, {'body.p': F(26, '8 0,1.4,4 o', '12 0,0,-6 i', '16 0,0,-5'), 'head': F(26, '8 -16,0,0 o', '12 8,0,0 i', '16 6,0,10', '19 6,0,-8'), 'r_jaw': F(26, '8 0,56,0 o', '11 0,58,0', '12 0,-18,0 i', '18 0,-16,0'), 'l_jaw': F(26, '8 0,-56,0 o', '11 0,-58,0', '12 0,18,0 i', '18 0,16,0'), 'r_palm': F(26, '8 0,-30,0 o', '12 0,14,0 i'), 'l_palm': F(26, '8 0,30,0 o', '12 0,-14,0 i'), 'body': F(26, '8 -10,0,0 o', '12 4,0,0 i')})
    # lowers its head (16), runs over everything until 44
    r.anim('charge', 56, {'body': '14 8,0,0 o / 18 -2,0,0 / 44 -2,0,0 / 56 0,0,0', 'head': '14 22,0,0 o / 44 18,0,0 / 48 -20,0,0 o / 56 0,0,0', 'body.p': '14 0,-1,5 o / 18 0,0,-3 / 44 0,0,-3 / 56 0,0,0', 'r_jaw': '14 0,44,0 o / 44 0,40,0 / 56 0,0,0', 'l_jaw': '14 0,-44,0 o / 44 0,-40,0 / 56 0,0,0', **{f'{q}{i}_a': ' / '.join(f'{t} 0,{sd * (26 if (t // 3 + i) % 2 else -26)},0' for t in range(3, 45, 3)) + ' / 56 0,0,0' for i in range(N) for sd, q in ((-1, 'r'), (1, 'l'))}})
    r.anim('dive', 26, {'root.p': '6 0,2,0 o / 26 0,-26,-4 i', 'body': '6 -14,0,0 o / 26 40,0,0 i', 'head': '6 -10,0,0 / 26 20,0,0'}, hold=True); r.anim('rise', 26, {'root.p': '0 0,-26,0 / 6 0,-20,0 / 12 0,6,0 o / 18 0,0,0 i', 'body': '0 -60,0,0 / 12 -46,0,0 / 18 0,0,0 i', 'r_jaw': '0 0,50,0 / 11 0,54,0 / 12 0,-18,0 i / 26 0,0,0', 'l_jaw': '0 0,-50,0 / 11 0,-54,0 / 12 0,18,0 i / 26 0,0,0'})
    r.anim('death', 36, {'body.p': '8 0,5,0 o / 18 0,-1,0 i', 'body': '8 -20,0,60 o / 18 0,0,176 i / 36 0,0,180', **{n: f'18 0,0,0 / 36 0,{(-1) ** i * 24},0' for i, n in enumerate(names) if i}, **{f'{q}{i}_a': f'18 0,0,{sd * 30} / 26 0,0,{sd * 60} / 36 0,0,{sd * 52}' for i in range(N) for sd, q in ((-1, 'r'), (1, 'l'))}, **{f'{q}{i}_b': f'18 0,0,{sd * 20} / 36 0,0,{sd * 40}' for i in range(N) for sd, q in ((-1, 'r'), (1, 'l'))}}, hold=True); return r


# =========================================================================================== the chorister
@life
def chorister():
    """A robe with nobody in it but mouths. It sings with the voice of somebody one knows."""
    r = Fine('chorister', 2, 1.2); rb = cloth(INK, 41, 0.42); rb2 = cloth(INK, 43, 0.36, 4.2); dark = flesh(MAW, seed=45, base=0.36); pale = flesh(DEAD, seed=47, base=0.52); lip = flesh(DEAD, seed=48, base=0.4); tooth = charred(TEETH, seed=49, base=0.66)
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 26, 0)); r.box('body', rb, (-4, 20, -3), (8, 11, 6)); r.box('body', rb, (-5.6, 27.6, -3.2), (11.2, 4.2, 6.8)); r.tilt('body', rb2, (0, 31.6, 3), (12, 0, 0), (-4.4, -17, -0.4), (8.8, 17, 1.4))
    r.bone('robe1', 'body', (0, 21, 0)); r.box('robe1', rags(rb, 11, 21.4, 5), (-5.2, 10.4, -3.8), (10.4, 11, 8)); r.bone('robe2', 'robe1', (0, 14, 0.4)); r.box('robe2', rags(rb2, 12, 15, 7, 1.7, 0.4), (-6.4, 3, -4.2), (12.8, 12, 9.4)); r.bone('robe3', 'robe2', (0, 8, 1)); r.box('robe3', rags(rb, 8.6, 8.6, 9, 1.4, 0.3), (-4.8, 0, -2.2), (9.6, 8.6, 9))
    # the hood, and in it three mouths: two of them where eyes should be
    r.bone('head', 'body', (0, 31, 0)); r.box('head', rb, (-3.9, 31, -3.4), (7.8, 10.4, 8)); h1 = r.tilt('head', rb, (0, 40.4, 1.6), (-46, 0, 0), (-3.1, -1.4, -3), (6.2, 5, 5)); h2 = r.tilt(h1, rb, (0, 44, 1.6), (-44, 0, 0), (-2.1, -0.6, -2.2), (4.2, 5, 3.6)); r.tilt(h2, rb, (0, 48.2, 1.4), (-34, 0, 0), (-1.2, -0.6, -1.4), (2.4, 5.4, 2.2)); r.box('head', dark, (-3.1, 31.4, -3.8), (6.2, 8.6, 0.8)); r.box('head', rb, (-4.2, 39.4, -5), (8.4, 2, 3))
    for sd in (-1, 1): r.box('head', rb, (sd * 3.7 - 0.8, 30.6, -4.9), (1.6, 9.8, 3))
    r.box('head', pale, (-2.4, 31.8, -4.1), (4.8, 7.4, 0.7))
    def m(k, b, c, w, turn=(0, 0, 0)): mouth(r, f'm{k}', b, c, w, lip, dark, tooth, turn)
    m(0, 'head', (-1.25, 37, -4.3), 2.0, (0, 0, -12)); m(1, 'head', (1.25, 37, -4.3), 2.0, (0, 0, 12)); m(2, 'head', (0, 33.6, -4.3), 3.6)
    m(3, 'body', (-1.2, 26.4, -3.3), 4.8, (0, 0, 8)); m(4, 'body', (2.2, 22.2, -3.3), 3.4, (0, 0, -22)); m(5, 'robe1', (-2.6, 18, -4), 3.8, (0, 0, -14)); m(6, 'robe1', (2.4, 15.4, -4), 4.2, (0, 0, 10)); m(7, 'robe2', (-1.6, 11.4, -4.4), 5, (0, 0, 4)); m(8, 'robe1', (-5.4, 16.6, 0), 4.2, (0, 90, 0)); m(9, 'robe1', (5.4, 17.6, 0.4), 4.2, (0, -90, 0))
    # behind the head a hand opens that is much too large
    r.bone('pipes', 'body', (0, 31, 4.6)); r.box('pipes', pale, (-5, 27.6, 3.6), (10, 4.4, 2)); FI = (12, 16.4, 19, 20.4, 19, 16.4, 12)
    for i in range(7):
        x = (i - 3) * 1.45; L = FI[i]; n = r.bone(f'pipe{i}', 'pipes', (x, 31, 4.6), (-12, 0, (i - 3) * 17)); r.box(n, pale, (x - 0.8, 31, 3.8), (1.6, L * 0.44, 1.6)); r.c(n, pale, (x, 31 + L * 0.44, 4.6), (2.1, 1.8, 2.1)); q = r.bone(f'tip{i}', n, (x, 31 + L * 0.44, 4.6), (22, 0, (i - 3) * 3)); r.box(q, pale, (x - 0.65, 31 + L * 0.44, 3.95), (1.3, L * 0.32, 1.3)); r.c(q, pale, (x, 31 + L * 0.76, 4.6), (1.7, 1.5, 1.7)); r.tilt(q, pale, (x, 31 + L * 0.76, 4.6), (26, 0, 0), (-0.5, 0, -0.5), (1, L * 0.24, 1))
    for n, sd in SIDES:
        a = r.bone(f'{n}_arm', 'body', (sd * 5.4, 30.4, 0), (-16, 0, sd * -24)); r.box(a, rb, (sd * 5.4 - 1.6, 20.6, -1.7), (3.2, 10.6, 3.4)); f = r.bone(f'{n}_fore', a, (sd * 5.4, 21, 0), (-46, 0, sd * 14)); r.box(f, rags(rb2, 8, 21, 11 + sd, 1.3, 0.4), (sd * 5.4 - 2, 13, -2), (4, 8, 4)); r.box(f, pale, (sd * 5.4 - 0.6, 7.6, -0.6), (1.2, 12.6, 1.2)); h = r.bone(f'{n}_hand', f, (sd * 5.4, 8, 0)); r.c(h, pale, (sd * 5.4, 7.4, 0), (2.6, 2, 1.4))
        for i in range(4): finger(r, h, pale, (sd * 5.4 + (i - 1.5) * 0.75, 6.8, 0), (12, 0, (i - 1.5) * 12), ((3.6, (-22, 0, 0)), (3.4, (-18, 0, 0)), (2.4, (0, 0, 0))), 0.7)
        b = r.bone(f'{n}_low', 'body', (sd * 3.2, 25.4, -2.6), (-60, sd * -34, 0)); r.box(b, pale, (sd * 3.2 - 0.55, 17.4, -3.15), (1.1, 8, 1.1)); finger(r, b, pale, (sd * 3.2, 17.6, -2.6), (-34, 0, sd * -10), ((3, (-20, 0, 0)), (2.4, (0, 0, 0))), 0.7)
    base = {'robe1': ((4, 0, 2), 0.1), 'robe2': ((6, 0, 3), -0.02), 'robe3': ((9, 0, 4), -0.14), 'pipes': ((0, 0, 2), 0), 'body.p': ((0, 1.2, 0), 0)}; F = flick; O = lambda L, ks, *q, much=1.0: {a: b for k in ks for a, b in gape(f'm{k}', L, *q, much=much).items()}
    r.wave('idle', 96, {**base, 'head': ((2, 4, 9), 0.2, (0, 0, 7)), 'r_arm': ((4, 0, 3), 0.1), 'l_arm': ((4, 0, 3), 0.6), 'r_hand': ((12, 0, 0), 0.3), 'l_hand': ((12, 0, 0), 0.8), **{f'pipe{i}': ((3, 0, 2), 0.14 * i) for i in range(7)}, **{f'tip{i}': ((8, 0, 0), 0.14 * i + 0.1) for i in range(7)}, 'm7_l.p': ((0, 0.3, 0), 0.1, (0, -0.3, 0), 3), 'm3_l.p': ((0, 0.24, 0), 0.5, (0, -0.24, 0), 4)})
    r.wave('walk', 56, {**base, 'body': ((2, 0, 2), 0, (11, 0, 0)), 'robe1': ((5, 0, 2), 0.1, (12, 0, 0)), 'robe2': ((7, 0, 3), -0.02, (10, 0, 0)), 'robe3': ((9, 0, 4), -0.14, (10, 0, 0)), 'head': ((2, 3, 5), 0.2, (-8, 0, 7)), **{f'tip{i}': ((8, 0, 0), 0.14 * i + 0.1) for i in range(7)}})
    r.anim('note', 34, {'r_arm': F(34, '10 -110,0,-20 o', '16 -56,0,20 i', '22 -50,0,16'), 'r_fore': F(34, '10 30,0,0', '16 40,0,0 i', '22 36,0,0'), 'l_arm': F(34, '10 -30,0,10', '16 -20,0,-20'), 'head': F(34, '10 -16,0,0', '16 10,0,0 i'), 'body': F(34, '10 -10,0,0 o', '16 10,0,0 i'), **O(34, (0, 1, 2), (0, 0), (12, 0.2), (15, 1), (22, 0.9), (34, 0)), **O(34, (3, 5), (0, 0), (14, 0.1), (17, 0.8), (24, 0.6), (34, 0))})
    # the choir: every mouth opens, and the hand behind it spreads: 20 to 62
    r.anim('chant', 74, {'body.p': F(74, '20 0,5,0', '60 0,6,0'), 'r_arm': F(74, '20 -130,0,34 o', '32 -120,0,46', '44 -134,0,34', '60 -126,0,44'), 'l_arm': F(74, '20 -130,0,-34 o', '32 -120,0,-46', '44 -134,0,-34', '60 -126,0,-44'), 'r_fore': F(74, '20 30,0,0', '60 30,0,0'), 'l_fore': F(74, '20 30,0,0', '60 30,0,0'), 'head': F(74, '20 -30,0,0 o', '60 -28,0,0'), 'pipes': F(74, '20 -10,0,0', '60 -10,0,0'), **{f'pipe{i}': F(74, f'20 0,0,{(i - 3) * 7}', f'60 0,0,{(i - 3) * 8}') for i in range(7)}, **{f'tip{i}': F(74, '20 -24,0,0', '40 -10,0,0', '60 -24,0,0') for i in range(7)}, **{a: b for k in range(10) for a, b in O(74, (k,), (0, 0), (10 + k % 4 * 2, 0.1), (20 + k % 3 * 2, 1), (30 + k % 3 * 2, 0.55), (40 + k % 3 * 2, 1), (50 + k % 3, 0.6), (60, 0.9), (74, 0)).items()}})
    # it says something, and it is not its voice
    r.anim('speak', 60, {'head': F(60, '10 -8,0,-20 o', '50 -8,0,-22'), 'l_hand': F(60, '16 -40,0,0', '46 -36,0,0'), **O(60, (2,), (0, 0), (8, 0.7), (13, 0.2), (18, 0.6), (24, 0.1), (30, 0.8), (36, 0.3), (42, 0.5), (50, 0.05), (60, 0))})
    r.anim('veil', 40, {'body.s': '0 1 / 14 0.7,1.25,0.7 / 20 1.1,0.9,1.1 / 40 1', 'body': '0 0,0,0 / 14 0,180,0 / 26 0,360,0 / 40 0,360,0 h', 'r_arm': F(40, '14 -60,0,-60', '26 -20,0,30'), 'l_arm': F(40, '14 -60,0,60', '26 -20,0,-30'), **O(40, range(10), (0, 0), (12, 0.8), (24, 0.5), (40, 0))})
    r.anim('death', 38, {'body.p': '8 0,4,0 o / 34 0,-22,0 i', 'body': '8 -20,0,0 o / 34 20,0,10', 'head': '8 -40,0,0 / 30 40,0,20', 'r_arm': '8 -120,0,40 / 32 10,0,10', 'l_arm': '8 -120,0,-40 / 32 10,0,-10', 'robe1.s': '10 1,1,1 / 34 1.2,0.3,1.2', 'robe2.s': '10 1,1,1 / 34 1.2,0.3,1.2', **{f'pipe{i}': f'10 0,0,{(i - 3) * 8} / 30 60,0,{(i - 3) * -12}' for i in range(7)}, **O(38, range(10), (0, 0), (8, 1), (22, 1), (36, 0.2))}, hold=True); return r


# =========================================================================================== the one that stands there
@life
def still_one():
    """At the border of the fog somebody stands. Nobody has ever seen it walk. Where there should be a face there is an ear."""
    r = Fine('still_one', 2, 1.15); ink = flesh(INK, seed=81, base=0.4); cl = cloth(HAIR, 83, 0.42, 2.6); pale = flesh(DEAD, seed=85, base=0.5); dark = flesh(MAW, seed=87)
    def shell(f):
        """an ear as large as a face: a spiral that goes in"""
        x, y = f.x, (f.y - 60.4) * 0.6; d = np.hypot(x, y); a = np.arctan2(y, x); k = ((d / 1.25 - a / math.tau) % 1); t = 0.34 + 0.4 * np.abs(k - 0.5) * 2 - 0.3 * (d < 1.0); return tone(f, t, DEAD, steps=9) if f.side == 'n' else tone(f, 0.5 + 0.12 * (noise(f.p, 4, 5) - 0.5), DEAD, steps=9)
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 30, 0)); r.box('body', cl, (-2.6, 28, -1.8), (5.2, 9, 3.6)); r.bone('chest', 'body', (0, 37, 0)); r.box('chest', cl, (-3.2, 36.4, -2.2), (6.4, 10.6, 4.4)); r.box('chest', cl, (-5, 44.4, -1.9), (10, 2.8, 3.8))
    for i in range(4): [r.box('chest', ink, (sd * 1.9 - 1.3, 37.4 + i * 1.8, -2.5), (2.6, 0.8, 0.5)) for sd in (-1, 1)]
    # what it wears hangs down to the ground
    for n, sd in SIDES:
        g = r.bone(f'{n}_leg', 'body', (sd * 1.5, 29, 0)); r.box(g, ink, (sd * 1.5 - 0.9, 14.4, -0.9), (1.8, 15, 1.8)); s = r.bone(f'{n}_shin', g, (sd * 1.5, 14.6, 0)); r.box(s, ink, (sd * 1.5 - 0.8, 0.4, -0.8), (1.6, 14.4, 1.6)); r.box(s, ink, (sd * 1.5 - 0.9, 0, -4.4), (1.8, 1, 5))
    r.bone('robe1', 'body', (0, 31, 0)); r.box('robe1', rags(cl, 20, 31, 91, 1.3, 0.5), (-3.4, 11, -2.6), (6.8, 20, 5.2)); r.bone('robe2', 'robe1', (0, 20, 1)); r.box('robe2', rags(cl, 17, 21, 93, 1.1, 0.35), (-3, 4, 0.6), (6, 17, 3.6))
    r.bone('neck', 'chest', (0, 46.6, 0), (6, 0, 0)); r.box('neck', ink, (-0.9, 46, -0.9), (1.8, 8.6, 1.8)); r.bone('head', 'neck', (0, 54.4, 0), (-6, 0, 0)); r.box('head', shell, (-3, 56.6, -3), (6, 7.6, 5.4)); r.box('head', shell, (-2.4, 54.6, -2.7), (4.8, 2.2, 4.6)); r.box('head', shell, (-1.6, 53.2, -2.3), (3.2, 1.6, 3.6)); r.box('head', shell, (-2.5, 64, -2.7), (5, 1.8, 4.8)); r.box('head', shell, (-1.7, 65.6, -2.2), (3.4, 1, 3.8)); r.c('head', dark, (0, 60.4, -2.95), (1.2, 1.8, 0.5))
    for i in range(7): x = (i - 3) * 0.95; r.tilt('head', rags(cl, 24, 66, 95 + i, 0.8, 0.4), (x, 66, 2.4), (5 + (i % 3) * 2, 0, (i - 3) * -2.4), (-0.6, -24, -0.2), (1.2, 24, 0.6))
    for n, sd in SIDES:
        a = r.bone(f'{n}_arm', 'chest', (sd * 4.8, 45.8, 0), (0, 0, sd * -5)); r.box(a, ink, (sd * 4.8 - 0.9, 31, -0.9), (1.8, 15.4, 1.8)); r.box(a, rags(cl, 13, 47, 97 + sd, 1, 0.4), (sd * 4.8 - 1.4, 34, -1.4), (2.8, 13, 2.8)); f = r.bone(f'{n}_fore', a, (sd * 4.8, 31.4, 0), (-6, 0, sd * 4)); r.c(f, pale, (sd * 4.8, 31.2, 0), (2, 2.2, 2)); r.box(f, ink, (sd * 4.8 - 0.75, 18.4, -0.75), (1.5, 13, 1.5)); w = r.bone(f'{n}_wrist', f, (sd * 4.8, 18.6, 0), (-6, 0, 0)); r.c(w, pale, (sd * 4.8, 18.4, 0), (1.7, 1.9, 1.7)); r.box(w, pale, (sd * 4.8 - 0.6, 9.4, -0.6), (1.2, 9, 1.2)); h = r.bone(f'{n}_hand', w, (sd * 4.8, 9.6, 0)); r.c(h, pale, (sd * 4.8, 8.8, 0), (1.4, 2.2, 2.6))
        for i in range(4): finger(r, h, pale, (sd * 4.8, 8, (i - 1.5) * 0.8), ((i - 1.5) * -5, 0, 0), ((3.4, (0, 0, sd * 8)), (3.2, (0, 0, sd * 7)), (1.8, (0, 0, 0))), 0.62)
    F = flick
    r.wave('idle', 200, {'chest.s': ((0, 0.006, 0.01), 0), 'head': ((0.6, 1.4, 1.2), 0.1, (4, 0, 17)), 'neck': ((0.4, 0, 0.5), 0.2, (0, 0, 5)), 'robe2': ((2, 0, 1), 0.3), 'r_arm': ((0.5, 0, 0.3), 0), 'l_arm': ((0.5, 0, 0.3), 0.5)})
    # it hardly moves above the hips; the steps are much too long
    r.wave('walk', 34, {'body.p': ((0, 0.8, 0), 0.1, (0, -1.4, 0), 2), 'chest': ((0, 2, 0), 0, (7, 0, 0)), 'head': ((0, 0, 0), 0, (-4, 0, 26)), 'neck': ((0, 0, 0), 0, (6, 0, 6)), 'r_leg': ((-34, 0, 0), 0), 'l_leg': ((34, 0, 0), 0), 'r_shin': ((-20, 0, 0), 0.2, (20, 0, 0)), 'l_shin': ((-20, 0, 0), 0.7, (20, 0, 0)), 'r_arm': ((3, 0, 0), 0, (6, 0, 0)), 'l_arm': ((-3, 0, 0), 0, (6, 0, 0)), 'robe1': ((6, 0, 0), 0.1, (6, 0, 0), 2), 'robe2': ((9, 0, 3), 0.2, (12, 0, 0), 2)})
    r.anim('listen', 60, {'head': F(60, '3 0,0,44 o', '40 0,0,48', '44 0,0,-60 o', '54 0,0,-58'), 'neck': F(60, '3 0,0,16 o', '40 0,0,18', '44 0,0,-20 o', '54 0,0,-20')})
    # an arm goes up very slowly, longer than it can be, and comes down: 26
    r.anim('reach', 52, {'chest': F(52, '18 -12,-10,0', '22 -14,-12,0', '27 34,12,0 i', '36 30,10,0'), 'body': F(52, '22 -4,0,0', '27 12,0,0 i', '36 10,0,0'), 'r_arm': F(52, '18 -172,0,8', '22 -178,0,8', '27 -72,0,0 i', '36 -66,0,0'), 'r_fore': F(52, '18 -8,0,0', '22 -16,0,0', '27 6,0,0 i', '36 0,0,0'), 'r_wrist': F(52, '18 -30,0,0', '27 10,0,0 i'), 'r_hand': F(52, '22 -40,0,0', '27 20,0,0 i'), 'r_arm.s': '18 1,1.2,1 / 27 1,1.35,1 i / 36 1,1.2,1 / 52 1,1,1', 'l_arm': F(52, '22 20,0,0', '27 -20,0,0'), 'head': F(52, '18 0,0,30', '27 -16,0,-20 i')})
    r.anim('rise', 40, {'root.p': '0 0,-40,0 / 40 0,0,0', 'r_arm': '0 -20,0,0 / 40 0,0,0'}); r.anim('sink', 34, {'root.s': '0 1 / 34 0.5,0.02,0.5 i', 'head': '34 60,0,0'}, hold=True)
    r.anim('death', 44, {'body.p': '14 0,2,0 / 40 0,-28,0 i', 'chest': '14 -20,0,0 / 40 50,0,10', 'neck': '14 -30,0,0 / 40 40,0,0', 'r_leg': '14 0,0,0 / 40 -80,0,10', 'l_leg': '14 0,0,0 / 40 60,0,-10', 'r_shin': '40 150,0,0', 'l_shin': '40 60,0,0', 'r_arm': '14 -60,0,20 / 40 -30,0,30', 'l_arm': '14 -60,0,-20 / 40 -30,0,-30'}, hold=True); return r
