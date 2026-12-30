"""What a lineage adds to the body, out of small cubes: joints with their own grid, colours that are painted with the palettes of the player, and a small renderer.

Everything is in pixels of the player model: y goes down, the front is -z, the left arm is at +x. A joint has its own space around its pivot;
tails, beards and cloth grow towards +y there, ears, horns and wings towards -y or +x.
"""
import functools, json, math, os, re
import numpy as np
from PIL import Image
from scipy import ndimage as nd

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..', '..', 'heroes', 'src', 'main')
RND = np.random.default_rng(5).random((97, 89, 83))
SOFT = nd.gaussian_filter(np.random.default_rng(9).random((97, 89, 83)), 1.4, mode='wrap')
SOFT = (SOFT - SOFT.min()) / (SOFT.max() - SOFT.min())
CHAINS = ('TAIL', 'CLOTH', 'HANG')


def rgb(c):
    if isinstance(c, str): c = int(c, 16)
    return np.array([c >> 16 & 255, c >> 8 & 255, c & 255], float) / 255


def ramp(c, v):
    """From deep shade (0) over the colour itself (.5) to its highlight (1). dragonheroes.client.body.Paint does the same."""
    v = np.clip(v, 0, 1)[..., None]
    dark = c * np.array([.24, .20, .30]) + np.array([.022, .012, .045])
    light = c + (np.array([1, .97, .9]) - c) * .62
    return np.where(v < .5, dark + (c - dark) * np.clip(v * 2, 0, 1) ** .85, c + (light - c) * (v * 2 - 1))


class Part:
    """A joint with its cubes. rot: degrees; the rest of the words go to the file for the renderer of the game."""

    def __init__(self, bone, pivot, lo, hi, unit=4, rot=(0, 0, 0), kind='STATIC', parent=None, flat=False, **more):
        self.bone, self.pivot, self.u, self.rot, self.kind, self.parent, self.flat, self.more = bone, np.array(pivot, float), unit, np.array(rot, float), kind, parent, flat, more
        s = unit / 8
        self.lo = np.floor(np.array(lo) / s).astype(int)
        n = np.ceil(np.array(hi) / s).astype(int) - self.lo
        self.n = tuple(n)
        g = [(np.arange(n[i]) + self.lo[i] + .5) * s for i in range(3)]
        self.X, self.Y, self.Z = np.meshgrid(*g, indexing='ij')
        self.on, self.glow = np.zeros(self.n, bool), np.zeros(self.n, bool)
        self.rgb, self.wm, self.wa, self.v, self.a = np.zeros((*self.n, 3)), np.zeros(self.n), np.zeros(self.n), np.zeros(self.n), np.ones(self.n)
        seed = abs(hash((bone, round(float(sum(self.pivot)) * 7), more.get('i', 0)))) % 50 if False else int(abs(float(sum(self.pivot)) * 7 + more.get('i', 0) * 13)) % 50
        ix = np.ix_(*[(np.arange(k) + self.lo[i] + 40 + seed) % RND.shape[i] for i, k in enumerate(self.n)])
        self.rough, self.soft = RND[ix], SOFT[ix]
        self.side = 0

    def put(self, mask, paint, v=.5, noise=.10, glow=False, alpha=1.0, soft=.12):
        """paint: 'M' or 'A' of the player, ('M', 'A', share) between both, or a colour in hex. v: brightness, a number or f(x, y, z)."""
        mask = np.broadcast_to(mask, self.n)
        v = v(self.X, self.Y, self.Z) if callable(v) else v
        v = np.broadcast_to(v, self.n) + (self.rough - .5) * noise + (self.soft - .5) * soft
        if isinstance(paint, tuple):
            t = paint[2](self.X, self.Y, self.Z) if callable(paint[2]) else paint[2]
            t = np.clip(np.broadcast_to(t, self.n), 0, 1)
            wm, wa = (1 - t, t) if paint[0] == 'M' else (t, 1 - t)
        else: wm, wa = float(paint == 'M'), float(paint == 'A')
        self.on |= mask
        self.wm[mask], self.wa[mask] = np.broadcast_to(wm, self.n)[mask], np.broadcast_to(wa, self.n)[mask]
        if isinstance(paint, str) and paint not in 'MA': self.rgb[mask] = rgb(paint)
        self.v[mask], self.glow[mask] = v[mask], glow
        self.a[mask] = np.broadcast_to(alpha(self.X, self.Y, self.Z) if callable(alpha) else alpha, self.n)[mask]
        return self

    def tone(self, mask, by):
        by = by(self.X, self.Y, self.Z) if callable(by) else by
        self.v += np.where(mask, by, 0)
        return self

    def cut(self, mask):
        self.on &= ~mask
        return self

    def box(self, x0, y0, z0, x1, y1, z1):
        return (self.X > x0) & (self.X < x1) & (self.Y > y0) & (self.Y < y1) & (self.Z > z0) & (self.Z < z1)

    def ball(self, x, y, z, rx, ry=None, rz=None):
        ry, rz = rx if ry is None else ry, rx if rz is None else rz
        return ((self.X - x) / rx) ** 2 + ((self.Y - y) / ry) ** 2 + ((self.Z - z) / rz) ** 2 < 1

    def curve(self, pts, r, flat=(1, 1, 1)):
        """Around a soft curve; r: list of radii along it. Gives the mask and how far along it every cube is, 0 to 1."""
        pts = [np.array(p, float) for p in pts]
        r = [r] if np.isscalar(r) else list(r)
        if len(pts) > 2:
            e = [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
            pts = [.5 * (2 * e[i] + (e[i + 1] - e[i - 1]) * t + (2 * e[i - 1] - 5 * e[i] + 4 * e[i + 1] - e[i + 2]) * t ** 2 + (3 * e[i] - e[i - 1] - 3 * e[i + 1] + e[i + 2]) * t ** 3)
                   for i in range(1, len(e) - 2) for t in np.linspace(0, 1, 7, endpoint=False)] + [pts[-1]]
        best, along = np.full(self.n, 1e9), np.zeros(self.n)
        f = np.array(flat, float)
        for i in range(len(pts) - 1):
            d = (pts[i + 1] - pts[i]) / f
            q = [(g - pts[i][k]) / f[k] for k, g in enumerate((self.X, self.Y, self.Z))]
            t = np.clip((q[0] * d[0] + q[1] * d[1] + q[2] * d[2]) / max(1e-9, d @ d), 0, 1)
            at = (i + t) / (len(pts) - 1)
            rad = np.interp(at, np.linspace(0, 1, len(r)), r)
            k = np.sqrt(sum((q[j] - t * d[j]) ** 2 for j in range(3))) / np.maximum(rad, .01)
            m = k < best
            best[m], along[m] = k[m], at[m]
        self.near = best
        return best < 1, along

    def poly(self, *pts, a='x', b='y'):
        """Prism over a polygon in two of the axes."""
        A, B = (getattr(self, k.upper()) for k in (a, b))
        inside = np.zeros(self.n, bool)
        for i in range(len(pts)):
            (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % len(pts)]
            if y0 == y1: continue
            inside ^= ((B < y0) != (B < y1)) & (A < (x1 - x0) * (B - y0) / (y1 - y0) + x0)
        return inside

    # ---- to faces

    def faces(self):
        """(face, corner in eighths, width, height, colours h x w x 9, glows) for every rectangle of the outside."""
        if self.flat: return self.sheet()
        on, out, u = self.on, [], self.u
        dense = nd.gaussian_filter(np.pad(on, 1).astype(float), .9)
        for axis in range(3):
            for side in (0, 1):
                pad = np.pad(on, 1)
                there = np.roll(pad, 1 if side == 0 else -1, axis)[1:-1, 1:-1, 1:-1]
                free = on & ~there
                # hollows are darker, edges lighter
                ao = np.roll(dense, 1 if side == 0 else -1, axis)[1:-1, 1:-1, 1:-1]
                k = .27 - ao
                v = self.v + np.where(k > 0, np.minimum(k, .3) * .42, np.maximum(k, -.32) * .62) * min(1, .25 + u * .1875)
                face = {0: (4, 5), 1: (0, 1), 2: (2, 3)}[axis][side]
                first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
                for k in np.nonzero(free.any(tuple(a for a in range(3) if a != axis)))[0]:
                    def layer(f):
                        f = np.take(f, k, axis)
                        return np.swapaxes(f, 0, 1) if axis == 0 else f
                    key = np.where(layer(free), 1 + layer(self.glow), 0).copy()
                    paint = np.stack([layer(self.rgb[..., 0]), layer(self.rgb[..., 1]), layer(self.rgb[..., 2]), layer(self.wm), layer(self.wa), layer(v), layer(self.a)], -1)
                    for a, b, w, h in rects(key):
                        at = [0, 0, 0]
                        at[axis], at[first], at[second] = k + side, a, b
                        out.append((face, [int((at[i] + self.lo[i]) * u) for i in range(3)], w * u, h * u, paint[a:a + w, b:b + h].swapaxes(0, 1), bool(self.glow_at(axis, k, a, b))))
        return out

    def glow_at(self, axis, k, a, b):
        return self.glow[k, b, a] if axis == 0 else self.glow[a, k, b] if axis == 1 else self.glow[a, b, k]

    def sheet(self):
        """A skin with nearly no thickness: only its two sides."""
        out = []
        on, glow = self.on.any(2), (self.on & self.glow).any(2)
        k = self.on.argmax(2)
        i, j = np.indices(k.shape)
        paint = np.stack([self.rgb[i, j, k, 0], self.rgb[i, j, k, 1], self.rgb[i, j, k, 2], self.wm[i, j, k], self.wa[i, j, k], self.v[i, j, k], np.where(on, self.a[i, j, k], 0)], -1)
        key = np.where(on, 1 + glow, 0)
        # one rectangle with holes is cheaper than many small ones
        for g in (1, 2):
            m = key == g
            if not m.any(): continue
            xs, ys = np.nonzero(m.any(1))[0], np.nonzero(m.any(0))[0]
            x0, x1, y0, y1 = xs[0], xs[-1] + 1, ys[0], ys[-1] + 1
            p = paint[x0:x1, y0:y1].copy()
            p[~m[x0:x1, y0:y1], 6] = 0
            for face, z in ((2, 0), (3, 1)):
                out.append((face, [int((x0 + self.lo[0]) * self.u), int((y0 + self.lo[1]) * self.u), z], int(x1 - x0) * self.u, int(y1 - y0) * self.u, p.swapaxes(0, 1), g == 2))
        return out


def rects(key):
    key = key.copy()
    for b in range(key.shape[1]):
        for a in range(key.shape[0]):
            c = key[a, b]
            if not c: continue
            w = 1
            while a + w < key.shape[0] and key[a + w, b] == c: w += 1
            h = 1
            while b + h < key.shape[1] and (key[a:a + w, b + h] == c).all(): h += 1
            key[a:a + w, b:b + h] = 0
            yield a, b, w, h


class Set:
    """All the joints of one shape of one lineage."""

    def __init__(self):
        self.parts = []

    def add(self, *args, **more):
        p = Part(*args, **more)
        self.parts.append((p, False, None))
        return p

    def pair(self):
        """Repeats what was added since the last call on the other side; call it with a joint or several."""
        start = getattr(self, 'done', 0)
        new = {}
        for p, _, _ in self.parts[start:]:
            p.side = 1
        for p, _, _ in list(self.parts[start:]):
            new[id(p)] = len(self.parts)
            self.parts.append((p, True, new.get(id(p.parent)) if p.parent is not None else None))
        self.done = len(self.parts)
        return self

    def middle(self):
        """What was added since the last call has no twin."""
        self.done = len(self.parts)
        return self

    def index(self, part):
        return next(i for i, (p, m, _) in enumerate(self.parts) if p is part and not m)

    def build(self):
        """The file for the game and the picture of the colours (above) and what they mean (below)."""
        patches, faces = [], {}
        for p, mirrored, _ in self.parts:
            if mirrored: continue
            faces[id(p)] = []
            for f in p.faces():
                faces[id(p)].append((f, len(patches)))
                patches.append(f[4])
        places, size = pack([(q.shape[1], q.shape[0]) for q in patches])
        img = np.zeros((size[1] * 2, size[0], 4), np.uint8)
        img[..., 3] = 255
        for q, (x, y) in zip(patches, places):
            h, w = q.shape[:2]
            tint = q[..., 3] + q[..., 4] > .01
            v = np.clip(q[..., 5], 0, 1)
            fixed = ramp(q[..., :3], v)
            c = np.where(tint[..., None], v[..., None], fixed)
            img[y:y + h, x:x + w, :3] = np.round(np.clip(c, 0, 1) * 255)
            c = np.stack([q[..., 3], q[..., 4], q[..., 6]], -1)
            img[y + size[1]:y + h + size[1], x:x + w, :3] = np.round(np.clip(c, 0, 1) * 255)
        joints = []
        for p, mirrored, parent in self.parts:
            quads = []
            for (face, at, w, h, q, glow), k in faces[id(p)]:
                x, y = places[k]
                tw, th = q.shape[1], q.shape[0]
                x0, du, f = at[0], tw, face
                if mirrored:
                    if face in (4, 5): f, x0 = 9 - face, -at[0]
                    else: x0, x, du = -at[0] - w, x + tw, -tw
                clear = (q[..., 6] < .999) & (q[..., 6] > .001)
                quads += [f, x0, at[1], at[2], w, h, x, y, du, th, int(glow) | (2 if clear.any() else 0)]
            s = -1 if mirrored else 1
            # a hair off the grid of the skin and of armour, so that no two faces share a plane
            e = .045 if p.parent is None else 0
            j = {'bone': swap(p.bone) if mirrored else p.bone, 'kind': p.kind, 'pivot': nums([(p.pivot[0] + e) * s, p.pivot[1] + e, p.pivot[2] - e]), 'rot': nums([p.rot[0], p.rot[1] * s, p.rot[2] * s])}
            if p.parent is not None: j['parent'] = parent if parent is not None else self.index(p.parent)
            if p.side: j['side'] = s
            for k, val in p.more.items():
                if k in ('fold', 'open', 'beat') or k == 'push': val = nums([val[0] * (s if k == 'push' else 1), val[1] * (1 if k == 'push' else s), val[2] * (1 if k == 'push' else s)])
                elif isinstance(val, (tuple, list)): val = nums(val)
                j[k] = val
            j['quads'] = [int(q) for q in quads]
            joints.append(j)
        return {'size': [int(s) for s in size], 'joints': joints}, Image.fromarray(img, 'RGBA')


def swap(bone):
    return bone.replace('RIGHT', '#').replace('LEFT', 'RIGHT').replace('#', 'LEFT')


def nums(v):
    return [round(float(x), 3) + 0.0 for x in v]


def pack(sizes, width=128):
    order = sorted(range(len(sizes)), key=lambda i: (-sizes[i][1], -sizes[i][0]))
    places, x, y, row = [None] * len(sizes), 0, 0, 0
    width = max(width, max(s[0] for s in sizes))
    free = []
    for i in order:
        w, h = sizes[i]
        # into the rest of an older row first
        for k, (fx, fy, fw, fh) in enumerate(free):
            if w <= fw and h <= fh:
                places[i] = (fx, fy)
                free[k] = (fx + w, fy, fw - w, fh)
                if fh - h >= 1: free.append((fx, fy + h, w, fh - h))
                break
        else:
            if x + w > width:
                if width > x: free.append((x, y, width - x, row))
                x, y, row = 0, y + row, 0
            places[i] = (x, y)
            row = max(row, h)
            if row > h: free.append((x, y + h, w, row - h))
            x += w
    return places, (width, -(-(y + row) // 8) * 8)


# ---- the palettes of the game, to look at the parts without it

@functools.cache
def races():
    src = open(os.path.join(ROOT, 'java', 'dragonheroes', 'Race.java')).read()
    out = {}
    for m in re.finditer(r'^\s+([A-Z]+)\((.*?)pal\((.*?)\), pal\((.*?)\)\)', src, re.M):
        out[m[1].lower()] = ([int(c, 16) for c in m[3].split(',')], [int(c, 16) for c in m[4].split(',')], float(re.match(r'[\d.]+', m[2])[0]))
    return out


def paint(img, main, accent):
    """What dragonheroes.client.body.Paint does."""
    a = np.asarray(img).astype(float) / 255
    h = a.shape[0] // 2
    c, k = a[:h, :, :3], a[h:, :, :3]
    w = k[..., 0] + k[..., 1]
    t = (k[..., 1] / np.maximum(w, 1e-6))[..., None]
    base = rgb(main) * (1 - t) + rgb(accent) * t
    # colours that lie between two others would be dull
    grey = base.mean(-1, keepdims=True)
    base = np.clip(grey + (base - grey) * (1 + 1.8 * t * (1 - t)), 0, 1)
    out = np.where((w > .01)[..., None], ramp(base, c[..., 0]), c)
    return np.dstack([out, k[..., 2]])


BONES = dict(HEAD=(0, 0, 0), BODY=(0, 0, 0), RIGHT_ARM=(-5, 2, 0), LEFT_ARM=(5, 2, 0), RIGHT_LEG=(-1.9, 12, 0), LEFT_LEG=(1.9, 12, 0))


def rot(r, chain):
    x, y, z = (math.radians(v) for v in r)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    X, Y, Z = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]), np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]), np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return X @ Y @ Z if chain else Z @ Y @ X


FOLDER = 'work/mc/new/assets/minecraft/textures/entity/'


def skin_quads(skin, slim, armor=None):
    """The player: boxes with the pictures of the game."""
    out = []
    def cube(tex, u, v, x0, y0, z0, w, h, d, grow, off, flip=False):
        k = tex.shape[1] // 64
        def add(face, at, fw, fh, tu, tv, tw, th, mu=False):
            p = tex[tv * k:(tv + th) * k, tu * k:(tu + tw) * k]
            if mu != flip: p = p[:, ::-1]
            out.append((face, np.array(at, float) + off, fw, fh, p))
        g = grow
        x1, y1, z1 = x0 + w + g, y0 + h + g, z0 + d + g
        x0, y0, z0 = x0 - g, y0 - g, z0 - g
        W, H, D = w + 2 * g, h + 2 * g, d + 2 * g
        add(2, (x0, y0, z0), W, H, u + d, v + d, w, h)
        add(3, (x0, y0, z1), W, H, u + 2 * d + w, v + d, w, h, True)
        add(4, (x0, y0, z0), D, H, u if not flip else u + d + w, v + d, d, h, True)
        add(5, (x1, y0, z0), D, H, u + d + w if not flip else u, v + d, d, h)
        add(0, (x0, y0, z0), W, D, u + d, v, w, d)
        add(1, (x0, y1, z0), W, D, u + d + w, v, w, d)
    s = np.asarray(Image.open(FOLDER + f'player/{"slim" if slim else "wide"}/{skin}.png').convert('RGBA')).astype(float) / 255
    a = 3 if slim else 4
    for g, uv in ((0, dict(HEAD=(0, 0), BODY=(16, 16), RIGHT_ARM=(40, 16), LEFT_ARM=(32, 48), RIGHT_LEG=(0, 16), LEFT_LEG=(16, 48))),
                  (.25, dict(HEAD=(32, 0), BODY=(16, 32), RIGHT_ARM=(40, 32), LEFT_ARM=(48, 48), RIGHT_LEG=(0, 32), LEFT_LEG=(0, 48)))):
        for b, (u, v) in uv.items():
            o = np.array(BONES[b], float)
            x, y, z, w, h, d = dict(HEAD=(-4, -8, -4, 8, 8, 8), BODY=(-4, 0, -2, 8, 12, 4), RIGHT_ARM=(1 - a, -2, -2, a, 12, 4), LEFT_ARM=(-1, -2, -2, a, 12, 4)).get(b, (-2, 0, -2, 4, 12, 4))
            cube(s, u, v, x, y, z, w, h, d, .5 if g and b == 'HEAD' else g, o)
    if armor:
        s = np.asarray(Image.open(FOLDER + f'equipment/humanoid/{armor}.png').convert('RGBA')).astype(float) / 255
        for b, (u, v) in dict(HEAD=(0, 0), BODY=(16, 16), RIGHT_ARM=(40, 16), LEFT_ARM=(40, 16), RIGHT_LEG=(0, 16), LEFT_LEG=(0, 16)).items():
            o = np.array(BONES[b], float)
            x, y, z, w, h, d = dict(HEAD=(-4, -8, -4, 8, 8, 8), BODY=(-4, 0, -2, 8, 12, 4), RIGHT_ARM=(-3, -2, -2, 4, 12, 4), LEFT_ARM=(-1, -2, -2, 4, 12, 4)).get(b, (-2, 0, -2, 4, 12, 4))
            cube(s, u, v, x, y, z, w, h, d, 1, o, b.startswith('LEFT'))
    return out


def preview(data, img, main, accent, yaw=25, pitch=10, size=(330, 460), zoom=11, skin='steve', slim=False, armor=None, pose=None, centre=(0, 10)):
    """Orthographic picture; yaw 0 is the front, 180 the back. pose: function of a joint and its angles that gives other angles."""
    tex = paint(img, main, accent)
    todo = []
    for face, at, w, h, p in skin_quads(skin, slim, armor): todo.append((*corners(face, at, w, h), p, False))
    frames = []
    for j in data['joints']:
        r = j['rot'] if pose is None else pose(j, j['rot'])
        m, t = rot(r, j['kind'] in CHAINS), np.array(j['pivot'], float)
        dressed = armor and j['bone'] not in ('RIGHT_LEG', 'LEFT_LEG')
        if dressed and 'push' in j: t = t + j['push']
        if 'parent' in j:
            pm, pt = frames[j['parent']]
            m, t = pm @ m, pm @ t + pt
        else: t = t + BONES[j['bone']]
        frames.append((m, t))
        if dressed and j.get('hide'): continue
        q = j['quads']
        for i in range(0, len(q), 11):
            f, x, y, z, w, h, u, v, du, dv, flag = q[i:i + 11]
            p, n = corners(f, np.array([x, y, z]) / 8, w / 8, h / 8)
            patch = tex[v:v + dv, min(u, u + du):max(u, u + du)]
            todo.append(((m @ p.T).T + t, m @ n, patch[:, ::-1] if du < 0 else patch, bool(flag & 1)))
    a, b = math.radians(yaw), math.radians(pitch)
    turn = np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]]) @ np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    W, H = size
    pic, depth = np.zeros((H, W, 3)) + np.array([.30, .34, .40]) * np.linspace(1.15, .8, H)[:, None, None], np.full((H, W), 1e9)
    sun = np.array([-.35, -.8, -.5]) / np.linalg.norm([.35, .8, .5])
    clear = []
    for p, n, patch, glow in todo:
        n = turn @ n
        if n[2] >= 0 and True:
            if not (patch.shape[-1] == 4 and patch[..., 3].min() < 1): continue
        s = (turn @ p.T).T
        # seen from the front the left arm is on the right side of the picture
        u, v, d = s[:, 0] * zoom + W / 2, (s[:, 1] - centre[1]) * zoom + H / 2, s[:, 2]
        x0, x1, y0, y1 = int(max(0, u.min())), int(min(W - 1, u.max() + 1)), int(max(0, v.min())), int(min(H - 1, v.max() + 1))
        if x1 < x0 or y1 < y0: continue
        e1, e2 = np.array([u[1] - u[0], v[1] - v[0]]), np.array([u[3] - u[0], v[3] - v[0]])
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6: continue
        gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        px, py = gx + .5 - u[0], gy + .5 - v[0]
        k, l = (px * e2[1] - py * e2[0]) / det, (py * e1[0] - px * e1[1]) / det
        m = (k >= 0) & (k < 1) & (l >= 0) & (l < 1)
        z = d[0] + k * (d[1] - d[0]) + l * (d[3] - d[0])
        m &= z < depth[gy, gx]
        if not m.any(): continue
        c = patch[np.clip((l * patch.shape[0]).astype(int), 0, patch.shape[0] - 1), np.clip((k * patch.shape[1]).astype(int), 0, patch.shape[1] - 1)]
        al = c[..., 3] if c.shape[-1] == 4 else np.ones(c.shape[:2])
        light = 1 if glow else .52 + .48 * max(0, float(n @ sun))
        m &= al > .1
        yy, xx, col, al, z = gy[m], gx[m], c[..., :3][m] * light, al[m], z[m]
        if patch.shape[-1] == 4 and ((patch[..., 3] < .99) & (patch[..., 3] > .1)).any(): clear.append((z.mean() if len(z) else 0, yy, xx, col, al, z))
        else: pic[yy, xx], depth[yy, xx] = col, z
    for _, yy, xx, col, al, z in sorted(clear, key=lambda c: -c[0]):
        m = z < depth[yy, xx]
        pic[yy[m], xx[m]] = pic[yy[m], xx[m]] * (1 - al[m][:, None]) + col[m] * al[m][:, None]
    return Image.fromarray((np.clip(pic, 0, 1) * 255).astype(np.uint8))


def corners(face, at, w, h):
    axis = {0: 1, 1: 1, 2: 2, 3: 2, 4: 0, 5: 0}[face]
    first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
    p = np.array([at] * 4, float)
    p[1:3, first] += w
    p[2:4, second] += h
    n = np.zeros(3)
    n[axis] = 1 if face % 2 else -1
    return p, n


# ---- things that several lineages share

def smooth_closed(pts, n=8):
    """A soft curve through all the points and back."""
    p = [np.array(q, float) for q in pts]
    k = len(p)
    out = []
    for i in range(k):
        a, b, c, d = p[i - 1], p[i], p[(i + 1) % k], p[(i + 2) % k]
        for t in np.linspace(0, 1, n, endpoint=False): out.append(tuple(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3)))
    return out


def tail(s, pivot, long, radii, rests, draw, unit=4, room=1.6, wag=7, flat=1.0, bone='BODY', kind='TAIL', push=(0, 0, .9), **more):
    """Segments one after the other. radii: along the whole tail; rests: degrees that each one turns up; draw(part, i, t, r): t 0..1 along the whole tail, r the radius there."""
    n, prev, parts = len(rests), None, []
    step = long / n
    for i, rx in enumerate(rests):
        big = max(np.interp([i / n, (i + 1) / n], np.linspace(0, 1, len(radii)), radii))
        w = big + room
        p = s.add(bone, pivot if i == 0 else (0, step, 0), (-w, -big * .7, -w), (w, step + big * .7 + (3 if i == n - 1 else 0), w), unit, (rx, 0, 0), kind, prev, i=i, n=n, wag=wag, **({'push': push} if i == 0 else {}), **more)
        t = (i + np.clip(p.Y / step, 0, 1)) / n
        r = np.interp(t, np.linspace(0, 1, len(radii)), radii)
        # round ends hide the bends
        over = np.maximum(0, np.maximum(-p.Y, p.Y - step))
        d = np.sqrt((p.X / flat) ** 2 + p.Z ** 2 + over ** 2)
        draw(p, i, t, r, d < r)
        prev = p
        parts.append(p)
    return parts


def scales(p, size=1.15, deep=.16):
    """Rows of overlapping scales around the y axis of a joint."""
    row = np.floor(p.Y / (size * .8) + 50)
    a = np.arctan2(p.X, p.Z) * np.maximum(1.2, np.hypot(p.X, p.Z).max() * .55) / size + row * .5
    u, w = (a % 1) - .5, (p.Y / (size * .8) + 50) % 1
    return deep * (.55 - w) + deep * .8 * (.25 - np.abs(u))


def horn(s, pts, radii, paint, bone='HEAD', pivot=(0, 0, 0), unit=3, rings=0, v=.5, push=(.3, -.7, 0), deep=.12, tip=.12, **more):
    """A curved horn; rings: ridges along it."""
    pts = np.array(pts, float)
    room = max(radii) + .3
    e = s.add(bone, pivot, pts.min(0) - room, pts.max(0) + room, unit, push=push, **more)
    m, t = e.curve(pts, radii)
    ridge = np.cos(t * rings * 2 * np.pi) if rings else 0
    if rings: m = e.near < 1 + .04 * ridge * (np.interp(t, np.linspace(0, 1, len(radii)), radii) > .55)
    e.put(m, paint(t) if callable(paint) else paint, lambda x, y, z: v + deep * ridge + tip * (t - .4), .03, soft=.06)
    e.t = t
    return e


def cloth(s, pivot, n, step, wide, paint, rest=4, thick=.5, unit=4, bone='BODY', phase=0, first=(0, 0, 0), kind='CLOTH', end=0, push=(0, 0, 1.0), **more):
    """A strip that hangs: wide(t) is half its width, paint(part, i, t, mask) gives it its colours. end: how ragged it ends."""
    prev, parts = None, []
    for i in range(n):
        w = max(wide(i / n), wide((i + 1) / n)) + .3
        last = i == n - 1
        p = s.add(bone, pivot if i == 0 else (0, step, 0), (-w, -.3, -thick), (w, step + .2 + (end + .5 if last else 0), thick), unit, first if i == 0 else (rest, 0, 0), kind, prev, i=i, n=n, phase=phase,
                  **({'push': push} if i == 0 else {}), **more)
        t = (i + p.Y / step) / n
        m = (np.abs(p.X) < wide(np.clip(t, 0, 1))) & (np.abs(p.Z) < thick / 2 + .01) & (p.Y > (-.25 if i else 0))
        if last: m &= p.Y < step + end * np.abs(np.sin(p.X * 2.4 + phase))
        paint(p, i, t, m)
        prev = p
        parts.append(p)
    return parts


def around(p, out=.5, inner=0.0, x=4, z0=-2, z1=2):
    """Between two boxes around the trunk."""
    zc, zh = (z0 + z1) / 2, (z1 - z0) / 2
    f = lambda o: (np.abs(p.X) < x + o) & (np.abs(p.Z - zc) < zh + o)
    return f(out) & ~f(inner)


def fur_collar(s, y=-.7, rows=3, long=2.5, out=1.5, paint='M', tip=None, v=.5, deep=1.35, sx=4.1, sz=2.2, lock=1.55, **more):
    """A mane around the neck: rows of locks that lie over each other."""
    p = s.add('BODY', (0, 0, 0), (-sx - out - 1, y - 1, -sz - out - 1), (sx + out + 1, y + rows * deep + long + .5, sz + out + 1), 4, grow=(1.14, 1, 1.32), **more)
    side = np.abs(p.X) / sx > np.abs(p.Z) / sz
    s_ = np.where(side, np.sign(p.X) * (sx + sz - np.abs(p.Z) * np.sign(1)) , p.X) + np.where(p.Z > 0, 31.3, 0)
    d = (np.abs(p.X / (sx + .001)) ** 5 * 1.0 + np.abs(p.Z / (sz + .001)) ** 5) ** .2
    dist = np.where(side, np.abs(p.X) - sx, np.abs(p.Z) - sz)
    dist = np.hypot(np.maximum(np.abs(p.X) - sx, 0), np.maximum(np.abs(p.Z) - sz, 0)) + np.where((np.abs(p.X) < sx) & (np.abs(p.Z) < sz), -1, 0)
    for r in reversed(range(rows)):
        y0 = y + r * deep
        u = (s_ / lock + r * .5) % 1 - .5
        k = np.floor(s_ / lock + r * .5)
        l = long * (.78 + .22 * np.sin(k * 2.7 + r * 1.9))
        t = (p.Y - y0) / l
        thick = out * (.62 + .10 * r) * (1 - .15 * r) + .5 * np.sin(np.clip(t, 0, 1) * np.pi)
        m = (t > 0) & (t < 1 - 1.15 * np.abs(u) ** 1.25 * 1.2) & (dist > 0) & (dist < thick * (1 - .55 * np.clip(t, 0, 1) ** 2))
        p.put(m, paint, lambda x, yy, z: v + .16 - .30 * t + .10 * (np.abs(u) < .17) - .10 * (np.abs(u) > .38), .10)
        if tip: p.put(m & (t > .66), tip, lambda x, yy, z: .52 - .1 * t, .08)
    # nothing inside the head
    p.cut((p.Y < 0) | (p.Y < .3) & (np.abs(p.X) > 4.5))
    return p


def rock(p, c, r, seed, facets=16):
    """A stone with flat sides. Gives the mask and the brightness of every side."""
    g = np.random.default_rng(seed)
    n = g.normal(size=(facets, 3))
    n /= np.linalg.norm(n, axis=1)[:, None]
    n = np.vstack([n, np.eye(3), -np.eye(3)])
    h = g.uniform(.80, 1.0, len(n))
    q = [(a - c[i]) / r[i] for i, a in enumerate((p.X, p.Y, p.Z))]
    k = np.stack([(q[0] * m[0] + q[1] * m[1] + q[2] * m[2]) / d for m, d in zip(n, h)])
    side = k.argmax(0)
    return k.max(0) < 1, (g.uniform(-.09, .09, len(n)) - n[:, 1] * .10)[side]


def crystal(s, bone, pivot, rot, long, r, paint='A', glow=True, unit=2, v=.5, **more):
    """A six sided needle that grows towards -y."""
    e = s.add(bone, pivot, (-r - .3, -long - .3, -r - .3), (r + .3, .8, r + .3), unit, rot, **more)
    t = -e.Y / long
    w = r * np.where(t < .68, .82 + .26 * np.clip(t, 0, 1), np.clip((1 - t) / .32, 0, 1) * .99)
    a = np.arctan2(e.X, e.Z)
    hexa = np.hypot(e.X, e.Z) * np.cos((a + math.pi / 6) % (math.pi / 3) - math.pi / 6)
    face = np.floor((a + math.pi / 6) / (math.pi / 3)) % 6
    e.put((hexa < w) & (t < 1), paint, lambda x, y, z: v - .12 + .30 * np.clip(t, 0, 1) + np.array([.10, -.06, .02, -.10, .05, -.03])[face.astype(int)] + .16 * (hexa > w * .86) * (np.abs((a / (math.pi / 3)) % 1 - .5) < .2), .06, glow=glow)
    return e
