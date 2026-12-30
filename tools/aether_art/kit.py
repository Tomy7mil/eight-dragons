"""What the creatures of the Aether have in common: quiet planes, lit edges, clear eyes. Four pixels for each unit, sixteen units to a block; the front looks towards -z, the left of a creature is +x."""
import math, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).resolve().parents[1] / 'legend_art'), str(Path(__file__).resolve().parents[1] / 'olympus_art')]
from sculpt import *
from bodies import moves_humanoid, moves_quadruped, SIDES
from moves import humanoid_moves, quad_moves

OUT = Path(__file__).resolve().parents[2] / 'aether/src/main/resources/assets/dragon_aether'
VOID = '05070f'; HOOF = ramp('0e1220 1c2236 303a54 4a5876 6c7c9c 9aaac4'); STEEL = ramp('1a2232 38465e 64748e 95a5bc c6d2e0 eef4fa ffffff'); DARKSTEEL = ramp('0c1020 1a2238 2c3856 445478 66789e 98aac8')
MILK = ramp('6c7690 98a4ba c0c8d6 dde1e8 f1f2f4 ffffff'); PATCH = ramp('141a30 222c4c 34426c 4a5c8c 6a7eae 94a8d0'); MUZZLE = ramp('5a4a68 846c88 ac90a6 ccb2c0 e4d0d6 f6e8ea'); HORN = ramp('4a4654 7e7884 b0a8ac d6cec8 f0eadc fffcf2')
WOOL = ramp('0e1a44 18306c 284a98 3e68c0 6490dc a0c0f0'); CREAM = ramp('6a6678 989098 c2b8b4 e0d8cc f2ece0 ffffff'); HIDE = ramp('241c28 3c3040 5a4a5a 7c6a78 a08c98 c4b4bc'); WINE = ramp('2a0e30 4a1c54 6e3080 9450a8 bc7ccc e0b4ea')
FROSTICE = ramp('1c4a94 3478cc 5cacf0 94d2fc c6ecff f2fcff'); DEEPICE = ramp('0c1c50 16347c 2456ac 3c80d4 6cb0f0 b0dcff'); COLD = ramp('1a6ac8 3ea4f4 84d4ff c8f2ff ffffff'); BONE = ramp('5a6478 8a96a8 b6c0cc d8dfe4 f0f3f2 ffffff'); ROT = ramp('1c2e30 304c48 4c7060 74987c a2c09c cfe0c0')
VIOLET = ramp('1c1040 382072 6038b4 9060e8 c09cff ece0ff'); SUN = ramp('8a5a20 d09a3c f8d070 fff0b4 fffdf0')


def smooth01(x): return x * x * (3 - 2 * x)


def quiet(f, base, seed, much=0.1):
    """one tone for each side, a broad and soft change over it, a lit edge above and a dark one below"""
    e = f.edge / f.k; side = f.side not in 'ud'; t = base + much * (noise(f.p, 7.5, seed) - 0.5) + 0.07 * (0.5 - (2 * f.u - 1) ** 2) * side
    return t + 0.12 * (e < 0.5) * (f.t > 0.75) * side + 0.07 * (e < 0.5) * (f.side == 'u') - 0.07 * (e < 0.5) * (f.t < 0.25) * side


def matte(colours, seed=1, base=0.52, much=0.1, ao=0.07):
    def m(f): return tone(f, quiet(f, base, seed, much), colours, steps=10, ao=ao)
    return m


def plain(c):
    def m(f): return np.zeros(f.u.shape + (3,)) + hexc(c), np.full(f.u.shape, 255.0), None
    return m


def pied(a, b, seed=1, scale=6.0, amount=0.5, base=0.6, dark=0.5, at=(0, 0, 0)):
    """a hide of two colours in big patches with a clean border, that go on from box to box"""
    def m(f):
        n = noise(f.p + np.array(at, float), scale, seed) + 0.25 * (noise(f.p + np.array(at, float), scale * 0.4, seed + 1) - 0.5); on = n > amount; x = tone(f, quiet(f, base, seed + 2, 0.08), a, steps=10, ao=0.06)[0]; y = tone(f, quiet(f, dark, seed + 3, 0.08), b, steps=10, ao=0.06)[0]
        return np.where(on[..., None], y, x), np.full(on.shape, 255.0), None
    return m


def metal(colours=STEEL, seed=5, base=0.52, shine=0.22):
    """polished by hand: a bright edge, a soft band of light, dark corners"""
    def m(f):
        e = f.edge / f.k; band = np.exp(-(((f.u * 0.7 + f.v * 0.7) - 0.42) / 0.12) ** 2); t = base + 0.1 * (noise(f.p, 2.6, seed) - 0.5) + shine * 0.8 * band + 0.14 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud') + 0.18 * (e < 0.3) * (f.side != 'd'); return tone(f, t, colours, steps=11, ao=0.03)
    return m


def leather(colours=HIDE, seed=70, base=0.46):
    def m(f): e = f.edge / f.k; return tone(f, quiet(f, base, seed, 0.12) + 0.1 * (e < 0.3) * (noise(f.p, 1.9, seed + 2) > 0.5), colours, steps=9)
    return m


def cloth(colours, seed=30, base=0.5, folds=0.22, hem=None, torn=0.0):
    """heavy wool that falls in a few broad folds; hem: colours of the border below (ramp, height)"""
    def m(f):
        t = base + folds * (noise(f.p, (2.6, 40, 2.6), seed) - 0.5) + 0.05 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud'); rgb, a, _ = tone(f, t, colours, steps=9, ao=0.08)
        if hem is not None: on = (f.y - f.lo[1] < hem[1]) & (f.side not in 'ud'); rgb = np.where(on[..., None], tone(f, t + 0.16, hem[0], steps=8, ao=0.04)[0], rgb)
        if torn: cut = f.lo[1] + torn * noise(np.stack([f.x, 0 * f.x, f.z], -1), 0.9, seed + 2); a = np.where((f.y < cut) & (f.side not in 'ud'), 0.0, 255.0)
        return rgb, a, None
    return m


def ice(colours=FROSTICE, seed=1, base=0.5, light=None, veins=0.0, axis=1, lo=None, length=None):
    """cut ice: each side is one plane with a slanting band of light, bright edges; light: the colours that shine from within, more towards the far end (axis, lo, length) or in veins"""
    def m(f):
        e = f.edge / f.k; w = f.u * f.size[0 if f.side in 'nsud' else 2] - f.v * (f.size[1] if f.side not in 'ud' else f.size[2]) * 0.8; band = (np.abs((w / 3.4 + 0.3 * seed) % 1 - 0.5) < 0.13)
        t = base + 0.13 * band + 0.17 * (e < 0.3) + 0.12 * (f.t - 0.5) * (f.side not in 'ud') + 0.08 * (noise(f.p, 5, seed) - 0.5); rgb, a, _ = tone(f, t, colours, steps=9, ao=0.0)
        if light is None: return rgb, a, None
        if lo is not None: k = np.clip((f.p[..., axis] - lo) / length, 0, 1); g = smooth(0.25, 1.0, k); lit = tone(f, 0.35 + 0.6 * k + 0.1 * band, light, steps=8, ao=0)[0]; return rgb * (1 - g[..., None]) + lit * g[..., None], a, (lit, 235 * g)
        q, al, _, _ = seams(f, light, 4.5, 0.05, veins, seed + 5); return np.where(al[..., None] > 0, q, rgb), a, (q, al)
    return m


def lit(colours=COLD, seed=15, scale=1.6, base=0.62, much=0.4): return ember(colours, seed, scale, base, much)


def grade(colours, axis=1, lo=0.0, length=1.0, a=0.2, b=0.9, seed=3):
    """from one tone to another along an axis: horns, claws, feathers"""
    def m(f): k = np.clip((f.p[..., axis] - lo) / length, 0, 1); return tone(f, a + (b - a) * k + 0.08 * (noise(f.p, 1.6, seed) - 0.5) + 0.07 * (f.edge / f.k < 0.3), colours, steps=9, ao=0.03)
    return m


def eye(r, bone, c, size, iris, look=0.0, sleepy=0.0, lid=None, glow=False, white='f4f7fb', deep=0.6, tag=None):
    """a clear eye: dark socket, white, iris and a small light in it. look: how far it looks to its left; sleepy: how much of it the lid covers"""
    x, y, z = c; w, h = size; r.c(bone, plain(VOID), (x, y, z), (w + 0.5, h + 0.5, deep)); q = plain(white) if not glow else None
    if glow: r.c(bone, lit(iris, scale=1, base=0.78, much=0.3), (x, y, z - 0.16), (w, h, deep), tag=tag); return
    r.c(bone, q, (x, y, z - 0.14), (w, h, deep)); r.c(bone, matte(iris, 3, 0.5, 0), (x + look, y - 0.05 * h, z - 0.26), (w * 0.52, h * 0.92, deep)); r.c(bone, plain(VOID), (x + look, y - 0.08 * h, z - 0.36), (w * 0.26, h * 0.56, deep)); r.c(bone, plain('ffffff'), (x + look + w * 0.13, y + h * 0.24, z - 0.44), (w * 0.17, h * 0.22, deep))
    if lid is not None: r.c(bone, lid, (x, y + h * (0.5 - sleepy / 2) + 0.12, z - 0.42), (w + 0.7, h * sleepy + 0.5, deep + 0.3))


def limb(r, bone, mats, x, y0, y1, w0, w1, z=0.0, deep=1.0, sleeve=None):
    """two boxes that make an arm or a leg thinner towards its joint"""
    m = mats if isinstance(mats, (list, tuple)) else (mats, mats); h = y1 - y0; r.box(bone, m[0], (x - w0 / 2, y0 + h * 0.42, z - w0 * deep / 2), (w0, h * 0.58, w0 * deep)); r.box(bone, m[1], (x - w1 / 2, y0, z - w1 * deep / 2), (w1, h * 0.5, w1 * deep))


def skeleton(r, s, arm=5.4, leg=2.1, base=0.0):
    """the bones of a figure that stands on two legs, where the shared moves look for them"""
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', (0, 28 * s + base, 0)); r.bone('torso', 'hips', (0, 30 * s + base, 0)); r.bone('chest', 'torso', (0, 37 * s + base, 0)); r.bone('neck', 'chest', (0, 49 * s + base, 0)); r.bone('head', 'neck', (0, 52 * s + base, 0))
    for n, sd in SIDES:
        x = sd * arm; r.bone(f'{n}_arm', 'chest', (x, 46.5 * s + base, 0)); r.bone(f'{n}_fore', f'{n}_arm', (x, 37 * s + base, 0)); r.bone(f'{n}_hand', f'{n}_fore', (x, 25.8 * s + base, 0)); x = sd * leg; r.bone(f'{n}_leg', 'hips', (x, 27 * s + base, 0)); r.bone(f'{n}_shin', f'{n}_leg', (x, 14 * s + base, 0)); r.bone(f'{n}_foot', f'{n}_shin', (x, 2.6 * s + base, 0))


def flick(L, *q): return ' / '.join(q + (f'{L} 0,0,0',))


def low(r, mats, only=None):
    """height of the lowest corner over the floor"""
    y = 1e9
    for b in r.boxes:
        if only and not only(b['bone']): continue
        p, s, lo, g = r.bones[b['bone']]['p'], b['size'], b['lo'], b['g']; m = mats[b['bone']]
        for i in range(8): q = [lo[a] - p[a] - g[a] + (s[a] + 2 * g[a]) * (i >> a & 1) if a != 1 else -(lo[1] + s[1] - p[1]) - g[1] + (s[1] + 2 * g[1]) * (i >> 1 & 1) for a in range(3)]; y = min(y, -(m @ np.array([*q, 1]))[1])
    return y


def ground(r, whole='hips', stand=('idle', 'walk'), only=lambda n: True, skip=()):
    """feet on the floor: whatever a move does, nothing sinks into the ground, and who stands or walks does not hang over it"""
    for name, a in r.anims.items():
        if name in skip: continue
        chan = a['bones'].setdefault(whole, {}); L = a['len']; n = max(4, int(math.ceil(L / 2))); old = chan.get('p'); keys = []; need = []
        for i in range(n + 1):
            t = L * i / n; pose = r.pose(name, t); d = low(r, r._matrices(pose), only); need.append(-d if d < 0 or name in stand else 0.0); keys.append((t, pose.get(whole, {}).get('p', (0, 0, 0))))
        if max(map(abs, need)) < 0.06: continue
        k = [max(need[max(0, i - 1):i + 2]) if name not in stand else need[i] for i in range(n + 1)]; chan['p'] = [[t, float(v[0]), float(v[1] + q), float(v[2]), 'c' if i else 's'] for i, ((t, v), q) in enumerate(zip(keys, k))]
        if a['loop']: chan['p'][-1][1:4] = chan['p'][0][1:4]


def draw(rs, yaw, pitch, size=(420, 420), zoom=None, center=None, pose=None, bg=(74, 82, 96)):
    """draws several rigs in one place, with what is half transparent over what lies behind it. pose: one for each rig, or one for all"""
    W, H = size; col = np.zeros((H, W, 3)); col[:] = bg; zb = np.full((H, W), 1e9); quads = []
    for i, r in enumerate(rs):
        if not hasattr(r, 'img'): r.settle(); r.paint()
        p0 = (pose[i] if isinstance(pose, list) else pose) or {}; mats = r._matrices(p0)
        for b in r.boxes:
            p = r.bones[b['bone']]['p']; m = mats[b['bone']]; w, h, d = b['size']; g = b['g']; lo = b['lo']; x0, x1 = lo[0] - p[0] - g[0], lo[0] - p[0] + w + g[0]; y0, y1 = -(lo[1] + h - p[1]) - g[1], -(lo[1] - p[1]) + g[1]; z0, z1 = lo[2] - p[2] - g[2], lo[2] - p[2] + d + g[2]
            corner = {'n': [(x0, y0, z0), (x1, y0, z0), (x0, y1, z0)], 's': [(x1, y0, z1), (x0, y0, z1), (x1, y1, z1)], 'w': [(x0, y0, z1), (x0, y0, z0), (x0, y1, z1)], 'e': [(x1, y0, z0), (x1, y0, z1), (x1, y1, z0)], 'u': [(x0, y0, z1), (x1, y0, z1), (x0, y0, z0)], 'd': [(x0, y1, z1), (x1, y1, z1), (x0, y1, z0)]}
            nrm = {'n': (0, 0, -1), 's': (0, 0, 1), 'w': (-1, 0, 0), 'e': (1, 0, 0), 'u': (0, -1, 0), 'd': (0, 1, 0)}
            for side, reg in r._regions(b).items():
                if reg[2] and reg[3]: quads.append((r, [(m @ np.array([*q, 1]))[:3] for q in corner[side]], m[:3, :3] @ np.array(nrm[side], float), reg))
    allp = np.array([q for _, c, _, _ in quads for q in c]); lo, hi = allp.min(0), allp.max(0); ctr = np.array(center) * [1, -1, 1] if center is not None else (lo + hi) / 2; zoom = zoom or min(W, H) * 0.8 / max(hi - lo)
    ya, pi = math.radians(-yaw), math.radians(pitch); V = np.array([[1, 0, 0], [0, math.cos(pi), math.sin(pi)], [0, -math.sin(pi), math.cos(pi)]]) @ np.array([[math.cos(ya), 0, math.sin(ya)], [0, 1, 0], [-math.sin(ya), 0, math.cos(ya)]]); L0, L1 = (np.array(v) / np.linalg.norm(v) for v in ((0.2, -1.0, -0.7), (-0.2, -1.0, 0.7)))
    quads = [(r, [V @ (q - ctr) for q in c], n, reg) for r, c, n, reg in quads]; quads.sort(key=lambda q: -(q[1][1][2] + q[1][2][2]))
    for clear in (False, True):
        for r, (a, bx, by), n, (ru, rv, rw, rh) in quads:
            e1, e2 = bx - a, by - a; A = np.array([[e1[0], e2[0]], [e1[1], e2[1]]]) * zoom
            if abs(np.linalg.det(A)) < 1e-6: continue
            o = np.array([a[0], a[1]]) * zoom + [W / 2, H / 2]; pts = np.array([o, o + A[:, 0], o + A[:, 1], o + A[:, 0] + A[:, 1]]); mn, mx = np.maximum(np.floor(pts.min(0)).astype(int), 0), np.minimum(np.ceil(pts.max(0)).astype(int), [W, H])
            if (mn >= mx).any(): continue
            yy, xx = np.mgrid[mn[1]:mx[1], mn[0]:mx[0]] + 0.5; s, t = np.linalg.inv(A) @ np.stack([xx.ravel() - o[0], yy.ravel() - o[1]]); ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1); z = (a[2] + s * e1[2] + t * e2[2]).reshape(yy.shape); ti = np.clip((s * rw).astype(int), 0, rw - 1) + ru; tj = np.clip((t * rh).astype(int), 0, rh - 1) + rv
            px = r.img[tj, ti].reshape(*yy.shape, 4); gl = r.glow[tj, ti].reshape(*yy.shape, 4); al = px[..., 3]; ok = ok.reshape(yy.shape) & (((al > 25) & (al < 250)) if clear else (al >= 250)); sl = np.s_[mn[1]:mx[1], mn[0]:mx[0]]; ok &= z < zb[sl]
            li = min(1, 0.45 + 0.6 * (max(0, n @ L0) + max(0, n @ L1)) / max(1e-9, np.linalg.norm(n))); ga = gl[..., 3:] / 255; rgb = px[..., :3] * li * (1 - ga) + gl[..., :3] * ga
            if clear: k = al[..., None] / 255; new = col[sl] * (1 - k) + rgb * k; col[sl][ok] = new[ok]
            else: zb[sl][ok] = z[ok]; col[sl][ok] = rgb[ok]
    return Image.fromarray(np.clip(col, 0, 255).astype(np.uint8))


def look(r, path, zoom=None, moves=None, views=((28, 10), (90, 6), (205, 18)), size=(420, 420), face=None):
    """three sides, the face close up, and three moments of each move"""
    if not hasattr(r, 'img'): r.settle(); r.paint()
    ims = [r.render(y, p, size, zoom=zoom) for y, p in views]
    if face: ims.append(r.render(24, 6, size, zoom=face[1], center=face[0]))
    L = [m for m in (moves if moves is not None else r.anims) if m in r.anims]; w = size[0] * len(ims) // 6; out = Image.new('RGB', (size[0] * len(ims), size[1] + w * ((len(L) * 3 + 5) // 6)), (74, 82, 96)); [out.paste(im, (size[0] * i, 0)) for i, im in enumerate(ims)]
    lo = [min(b['lo'][k] for b in r.boxes) for k in range(3)]; hi = [max(b['lo'][k] + b['size'][k] for b in r.boxes) for k in range(3)]; z = 0.62 * w / max(hi[k] - lo[k] for k in range(3)); c = [(lo[k] + hi[k]) / 2 for k in range(3)]
    for i, m in enumerate(L):
        T = r.anims[m]['len']
        for k, f in enumerate((0.25, 0.45, 0.72)): out.paste(r.render(36, 10, (w, w), r.pose(m, T * f), z, c), (((i * 3 + k) % 6) * w, size[1] + ((i * 3 + k) // 6) * w))
    out.save(path)
