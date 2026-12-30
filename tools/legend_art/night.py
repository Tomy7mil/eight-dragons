"""What the creatures of the night share: materials that are quiet (light and shade follow the form, a stain only where there is a reason for it), teeth, eyes, hands, and pictures to judge them by."""
import math, sys
from sculpt import *



class Fine(Fine):
    """what has no thickness gets a hair of it: the game draws both sides of a cloth, and in one plane they would flicker"""
    def box(self, *a, **k):
        b = super().box(*a, **k)
        for i in range(3):
            if b['size'][i] == 0: b['g'][i] = 0.02
        return b

    def lights(self, **much):
        """for pictures: how strongly the parts with a tag shine"""
        for b in self.boxes:
            if b['tag'] in much:
                for u, v, w, h in self._regions(b).values(): self.glow[v:v + h, u:u + w, 3] *= much[b['tag']]


VOID = '050507'
EARTH = ramp('1c140c 35271a 54402a 7a6042 a08660'); BONE = ramp('2c2822 5a5244 8c826c b9af94 dcd4ba f2edda fffdf2'); LEATHER = ramp('140c08 2c1b10 4a2f1c 6c4828 96693e'); BRASS = ramp('4a3a14 8a6e24 c8a63c f0d878 fff4c0'); IRON = ramp('1c1e22 363a40 5a6068 868c94 b8bec4')
PALE = ramp('5a4a20 b08a3a f2d27a fff0c0 fffdf4'); ICE = ramp('0c3a6a 2a7ac8 74c4f8 c8ecff ffffff'); COAL = ramp('5a1c04 b4480a f8902a ffd078 fff6d8')
TEETH = ramp('4a3a28 86704a bba476 e0d0a4 f6ecc8')


def plain(c):
    def m(f): return np.zeros(f.u.shape + (3,)) + hexc(c), np.full(f.u.shape, 255.0), None
    return m


void = plain(VOID)


def skin(colours, seed=1, base=0.52, stains=None, much=0.3, soft=0.12, scale=2.6):
    """flesh or anything smooth: broad light and shade; stains: a second ramp for patches with a clear border, much: how much of it they take"""
    def m(f):
        t = base + soft * (noise(f.p, 4.5, seed) - 0.5) * 2 + 0.05 * (noise(f.p, 1.2, seed + 1) - 0.5) + 0.12 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud'); rgb, a, _ = tone(f, t, colours, steps=12, ao=0.12)
        if stains is not None: n = noise(f.p, scale, seed + 5) + 0.12 * (noise(f.p, 0.9, seed + 6) - 0.5); on = n > 1 - much; rgb = np.where(on[..., None], tone(f, t + 0.04, stains, steps=12, ao=0.12)[0], rgb)
        return rgb, a, None
    return m


def cloth(colours, seed=1, torn=0.0, base=0.5, fold=0.4, dirt=None, rise=3.0, stripes=None, hem=0.0, axis=1, sign=1):
    """woven stuff that hangs in folds. torn: length of the rags at its lower end; dirt: a ramp that climbs up from below, rise: how far; stripes: (ramp, width, gap); hem: a border at the lower end"""
    def m(f):
        q = f.x + f.z * 0.9 if f.side not in 'ud' else f.x; n = noise(np.stack([q * 1.0, f.y * 0.10, 0 * q], -1), 1.5, seed); t = base + fold * (n - 0.5) + 0.10 * (noise(f.p, 3.4, seed + 1) - 0.5) + 0.014 * (((f.i + f.j) % 2) - 0.5); end = f.lo[1]; h = f.y - end
        c = colours; rgb, a, _ = tone(f, t, c, ao=0.10)
        if stripes is not None: r2, w, g = stripes; s = (f.y % (w + g)) < w; rgb = np.where(s[..., None], tone(f, t, r2, ao=0.10)[0], rgb)
        if hem and f.side not in 'ud': rgb = np.where((h < hem)[..., None], tone(f, t - 0.16, c, ao=0.1)[0], rgb)
        if dirt is not None: k = noise(np.stack([q, f.y * 0.5, 0 * q], -1), 1.3, seed + 3) * rise; rgb = np.where((h < k)[..., None], tone(f, t - 0.04, dirt, ao=0.1)[0], rgb)
        if torn and f.side not in 'ud':
            cut = torn * (0.15 + 0.85 * noise(np.stack([q * 1.0, 0 * q, 0 * q], -1), 0.75, seed + 2)); a = np.where(h < cut, 0.0, a); rgb = np.where((h < cut + 0.5)[..., None], rgb * 0.74, rgb)
        elif torn and f.side == 'd': a = np.zeros(a.shape)
        return rgb, a, None
    return m


def leather(colours=LEATHER, seed=1, base=0.5, stitch=None):
    def m(f):
        t = base + 0.18 * (noise(f.p, 2.4, seed) - 0.5) + 0.14 * (0.5 - (2 * f.u - 1) ** 2); rgb, a, _ = tone(f, t, colours, ao=0.2); return rgb, a, None
    return m


def metal(colours=BRASS, seed=1, base=0.55):
    def m(f):
        t = base + 0.22 * np.sin(f.x * 1.3 + f.y * 1.7 + 2 * noise(f.p, 3, seed)) * 0.5 + 0.1 * (noise(f.p, 0.8, seed + 1) - 0.5); rgb, a, _ = tone(f, t, colours, ao=0.22); return rgb, a, None
    return m


def eyeball(white, iris, pupil=VOID, at=(0.5, 0.5), size=0.32, small=0.14, glow=0):
    """an eye on the front of a box; the pupil looks where at says (parts of the box from its left and from above)"""
    w, i = (np.array(hexc(c), float) for c in (white, iris)); p = np.array(hexc(pupil), float)
    def m(f):
        rgb = np.zeros(f.u.shape + (3,)) + w * (0.82 + 0.18 * (1 - f.v))[..., None]; g = None
        if f.side == 'n':
            W, H = f.size[0], f.size[1]; dx, dy = np.abs(f.u - at[0]) * W, np.abs(f.v - at[1]) * H; d = np.maximum(dx, dy); rgb = np.where((d < size)[..., None], i, rgb); rgb = np.where((d < small)[..., None], p, rgb)
        if glow: g = (rgb, np.full(f.u.shape, float(glow)))
        return rgb, np.full(f.u.shape, 255.0), g
    return m


def big_eye(white, iris, pupil=VOID, side=1, glow=0, shut=0.0):
    """the eye of a child: much iris, a light in it, and it looks a little inwards"""
    w, i, p = (np.array(hexc(c), float) for c in (white, iris, pupil))
    def m(f):
        rgb = np.zeros(f.u.shape + (3,)) + w * (0.8 + 0.2 * f.v)[..., None]
        if f.side == 'n':
            W, H = f.size[0], f.size[1]; x = (f.u - 0.5 - 0.08 * side) * W; y = (f.v - 0.54) * H; q = (np.abs(x) < 0.5) & (np.abs(y) < 0.62); rgb = np.where(q[..., None], i * (0.75 + 0.5 * f.v)[..., None], rgb); q = (np.abs(x) < 0.3) & (np.abs(y) < 0.4); rgb = np.where(q[..., None], p, rgb)
            q = (x > -0.45) & (x < -0.05) & (y > -0.6) & (y < -0.2); rgb = np.where(q[..., None], 255.0, rgb)
        return np.clip(rgb, 0, 255), np.full(f.u.shape, 255.0), (rgb, np.full(f.u.shape, float(glow))) if glow else None
    return m


def tooth(seed=1, dark=0.0):
    def m(f): return tone(f, 0.62 - dark + 0.3 * (f.t - 0.5) + 0.1 * (noise(f.p, 0.8, seed) - 0.5), TEETH, ao=0.04)
    return m


def ribs_at(r, bone_, mat, x, y, z, w, n=3, step=1.5, tilt=8, s=1, drop=0.0):
    """a few ribs seen through a tear, one below the other"""
    for i in range(n): r.tilt(bone_, mat, (x, y - i * step, z), (0, 0, s * (tilt + 2 * i)), (-w / 2, -0.38, -0.35), (w, 0.76, 0.7))


# ---- pictures

def contact(rigs, path, views=None, size=(300, 400), old=None, cols=None, gap=0):
    """one row for each creature: the old one (a picture), front, back, face. rigs: [(rig, dict(zoom, center, face=(zoom, center), pose))]"""
    rows = []
    for r, o in rigs:
        r.settle(); r.paint(); r.lights(**o.get('lights', {})); pose = o.get('pose'); z, c = o.get('zoom', 11), o.get('center', (0, 16, 0)); fz, fc = o.get('face', (30, (0, 28, -2))); ims = [o['old']] if o.get('old') is not None else []
        ims += [r.render(o.get('yaw', 28), o.get('pitch', -8), size, pose, z, c), r.render(o.get('back', 208), o.get('bpitch', -12), size, pose, z, c), r.render(o.get('fyaw', 20), -3, size, pose, fz, fc)]; rows.append(ims)
    n = max(len(x) for x in rows); out = Image.new('RGB', (size[0] * n, size[1] * len(rows)))
    for j, ims in enumerate(rows):
        for i, im in enumerate(ims): out.paste(im, (size[0] * i, size[1] * j))
    out.save(path)


def draw(rigs, yaw=30, pitch=-12, size=(300, 300), pose=None, zoom=12, center=(0, 0, 0), bg=(74, 82, 96), lights=None):
    """like Rig.render, for several rigs in one place, and what is half transparent lets one see what is behind it"""
    W, H = size; col = np.zeros((H, W, 3)); col[:] = bg; zb = np.full((H, W), 1e9); quads = []; ctr = np.array(center) * [1, -1, 1]; ya, pi = math.radians(-yaw), math.radians(pitch)
    V = np.array([[1, 0, 0], [0, math.cos(pi), math.sin(pi)], [0, -math.sin(pi), math.cos(pi)]]) @ np.array([[math.cos(ya), 0, math.sin(ya)], [0, 1, 0], [-math.sin(ya), 0, math.cos(ya)]]); L0, L1 = (np.array(v) / np.linalg.norm(v) for v in ((0.2, -1.0, -0.7), (-0.2, -1.0, 0.7)))
    for r in rigs:
        if not hasattr(r, 'img'): r.settle(); r.paint(); r.lights(**(lights or {}))
        mats = r._matrices(pose or {})
        for b in r.boxes:
            p = r.bones[b['bone']]['p']; m = mats[b['bone']]; w, h, d = b['size']; g = b['g']; lo = b['lo']; x0, x1 = lo[0] - p[0] - g[0], lo[0] - p[0] + w + g[0]; y0, y1 = -(lo[1] + h - p[1]) - g[1], -(lo[1] - p[1]) + g[1]; z0, z1 = lo[2] - p[2] - g[2], lo[2] - p[2] + d + g[2]
            C = {'n': [(x0, y0, z0), (x1, y0, z0), (x0, y1, z0)], 's': [(x1, y0, z1), (x0, y0, z1), (x1, y1, z1)], 'w': [(x0, y0, z1), (x0, y0, z0), (x0, y1, z1)], 'e': [(x1, y0, z0), (x1, y0, z1), (x1, y1, z0)], 'u': [(x0, y0, z1), (x1, y0, z1), (x0, y0, z0)], 'd': [(x0, y1, z1), (x1, y1, z1), (x0, y1, z0)]}; N = {'n': (0, 0, -1), 's': (0, 0, 1), 'w': (-1, 0, 0), 'e': (1, 0, 0), 'u': (0, -1, 0), 'd': (0, 1, 0)}
            for side, reg in r._regions(b).items():
                if reg[2] and reg[3]:
                    c = [V @ ((m @ np.array([*q, 1]))[:3] - ctr) for q in C[side]]; a = r.img[reg[1]:reg[1] + reg[3], reg[0]:reg[0] + reg[2], 3]; soft = ((a > 25) & (a < 250)).any(); quads.append((soft, -(c[1] + c[2])[2] if soft else 0, c, m[:3, :3] @ np.array(N[side], float), reg, r))
    for soft, _, (a, bx, by), n, (ru, rv, rw, rh), r in sorted(quads, key=lambda q: (q[0], q[1])):
        e1, e2 = bx - a, by - a; A = np.array([[e1[0], e2[0]], [e1[1], e2[1]]]) * zoom
        if abs(np.linalg.det(A)) < 1e-6: continue
        o = np.array([a[0], a[1]]) * zoom + [W / 2, H / 2]; P = np.array([o, o + A[:, 0], o + A[:, 1], o + A[:, 0] + A[:, 1]]); mn, mx = np.maximum(np.floor(P.min(0)).astype(int), 0), np.minimum(np.ceil(P.max(0)).astype(int), [W, H])
        if (mn >= mx).any(): continue
        yy, xx = np.mgrid[mn[1]:mx[1], mn[0]:mx[0]] + 0.5; s, t = np.linalg.inv(A) @ np.stack([xx.ravel() - o[0], yy.ravel() - o[1]]); ok = ((s >= 0) & (s < 1) & (t >= 0) & (t < 1)).reshape(yy.shape); z = (a[2] + s * e1[2] + t * e2[2]).reshape(yy.shape); ti, tj = np.clip((s * rw).astype(int), 0, rw - 1) + ru, np.clip((t * rh).astype(int), 0, rh - 1) + rv
        px, gl = r.img[tj, ti].reshape(*yy.shape, 4), r.glow[tj, ti].reshape(*yy.shape, 4); sl = np.s_[mn[1]:mx[1], mn[0]:mx[0]]; ok &= (px[..., 3] > 25) & (z < zb[sl]); nn = n / max(1e-9, np.linalg.norm(n)); li = min(1, 0.4 + 0.6 * (max(0, nn @ L0) + max(0, nn @ L1))); ga = gl[..., 3:] / 255; rgb = px[..., :3] * li * (1 - ga) + gl[..., :3] * ga; al = np.maximum(px[..., 3:] / 255, ga); col[sl][ok] = (rgb * al + col[sl] * (1 - al))[ok]; zb[sl][ok] = z[ok]
    return Image.fromarray(np.clip(col, 0, 255).astype(np.uint8))


def store(r, tags=('eyes', 'heart')):
    """saves a rig; lights that it does not have get no picture, so that the game does not draw nothing"""
    has = [t for t in tags if any(b['tag'] == t for b in r.boxes)]; r.save(tags=has); d = LEGENDS / 'textures/entity'
    for t in ('glow', 'eyes', 'heart'):
        f = d / f'{r.name}_{t}.png'
        if f.exists() and (t not in has and t != 'glow' or not np.array(Image.open(f).convert('RGBA'))[..., 3].any()): f.unlink()
    print(r.name, r.tex, len(r.boxes), 'boxes')
