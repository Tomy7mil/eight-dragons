"""What all animals and villagers share: bones that come from the game's own models, places given as they are in the world, paint that knows how much light reaches every spot,
eyes with lids, and skins of many colours on one body.

A Beast has all bones of a body of the game already (wild_bones.json). Boxes are given in the pose of rest, x to its left, y up from the ground, z to its back. A bone of the game that
is turned (the trunk of most animals lies on its back, so to speak) has a child with a _ after its name that is upright again: boxes go there."""
import json, math, sys
from sculpt import *

BONES = json.loads((Path(__file__).with_name('wild_bones.json')).read_text())
DIRS = None


def euler(m):
    """the turns z, y, x of the game that make this matrix, in degrees x, y, z"""
    y = math.asin(max(-1, min(1, -m[2, 0]))); return tuple(math.degrees(a) for a in (math.atan2(m[2, 1], m[2, 2]), y, math.atan2(m[1, 0], m[0, 0])))


def turn(r):
    x, y, z = (math.radians(a) for a in r); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


class Beast(Fine):
    def __init__(self, name, layer, fine=4):
        super().__init__(name, fine); self.layer = layer; self.wear = None; self.only = False; self.deep = 0.0; self.apart = {}; self.shift = {}; self.game = [b[0] for b in BONES[layer]]
        for n, parent, o, r in BONES[layer]:
            base = self.bones[parent]['p'] if parent else (0, 24, 0); super().bone(n, parent or None, (base[0] + o[0], base[1] - o[1], base[2] + o[2]), r); self.shift[n] = np.zeros(3)
        m = self._matrices({})
        for n, parent, o, r in BONES[layer]:
            w = m[n]; at = np.array([w[0, 3], -w[1, 3], w[2, 3]]); s = np.array(self.bones[n]['p']) - at; q = w[:3, :3]; up = np.abs(q - np.eye(3)).max() < 1e-3
            if up: self.shift[n] = s
            else: self.shift[n + '_'] = s; super().bone(n + '_', n, self.bones[n]['p'], euler(q.T))

    def at(self, bone):
        """where the pivot of a bone is in the world"""
        p = np.array(self.bones[bone]['p']); return p - self.shift.get(bone + '_', self.shift[bone])

    def bone(self, name, parent, p, r=(0, 0, 0)):
        s = self.shift[parent] if parent else np.zeros(3); self.shift[name] = s; return super().bone(name, parent, tuple(np.array(p, float) + s), r)

    def box(self, bone, mat, lo, size, grow=0.0, tag=None, sides=None, **opt):
        s = self.shift[bone]; b = super().box(bone, mat, [lo[k] + s[k] for k in range(3)], size, grow, tag, sides, **opt)
        for k in range(3):
            if b['size'][k] == 0: b['g'][k] = 0.015          # a flat piece has two sides, and the one that looks away must not be seen through the other
        return b

    def limb(self, parent, mat, a, b, w, d, name=None, over=0.3, **opt):
        """a box from one point to another: w wide (x), d deep. Returns its bone"""
        a, b = np.array(a, float), np.array(b, float); v = b - a; L = np.linalg.norm(v); up = v / L
        # the bone turns so that its -y looks from a to b
        ux, uy, uz = up; rx = math.degrees(math.atan2(uz, -uy)); rz = math.degrees(math.asin(max(-1, min(1, ux))))
        q = turn((rx, 0, 0)) if abs(rz) < 1e-6 else None
        r = (rx, 0, 0) if q is not None else self._aim(up)
        return self.tilt(parent, mat, tuple(a), r, (-w / 2, -L - over, -d / 2), (w, L + 2 * over, d), name=name, **opt)

    def lock(self, parent, mat, pivot, r, L, wide, thick, way='d', along='z', taper=((1.0, 0.68), (0.58, 0.32)), name=None, root=0.35):
        """one big lock of hair, a wedge of two boxes with a clean step, that hangs from its pivot. way: 'd' down, 's' to the back, 'n' to the front, 'u' up; along: the axis of its width"""
        self._n += 1; name = name or f'{parent}_{self._n}'; self.bone(name, parent, pivot, r); a = dict(d=1, u=1, s=2, n=2)[way]; sign = -1 if way in 'dn' else 1; q = dict(x=0, y=1, z=2)[along]; t = 3 - a - q; at = -root
        for i, (w, part) in enumerate(taper):
            n = part * L + (root if i == 0 else 0); size = [0, 0, 0]; mid = list(pivot); size[a] = n + 0.02; size[q] = wide * w; size[t] = thick * (1 - 0.14 * i); mid[a] += sign * (at + n / 2); self.c(name, mat, mid, size); at += n
        return name

    def curl(self, bone, at, turns, lengths, widths, colours, name, ears=None, streak=0.05):
        """a horn of several pieces, each on the end of the last, that grows to the back until its first turn sends it elsewhere (y 90: to its left). colours: from its root to its tip, one ramp for each piece"""
        parent, p = bone, np.array(at, float)
        for i, (r, L, w) in enumerate(zip(turns, lengths, widths)):
            n = self.bone(f'{name}{i}', parent, tuple(p), r); self.box(n, solid(colours[min(i, len(colours) - 1)], seed=5 + i, base=0.6, soft=0.05, streak=(2, 1.2, streak)), (p[0] - w / 2, p[1] - w / 2, p[2] - 0.35 * w), (w, w, L + 0.35 * w)); parent = n; p = p + (0, 0, L)

    @staticmethod
    def _aim(up):
        # y of the game looks down: the local axis (0, 1, 0) must look towards b
        t = np.array([up[0], -up[1], up[2]]); z = np.array([0, 0, 1.0]); x = np.cross(t, z); x /= max(1e-9, np.linalg.norm(x)); z = np.cross(x, t); return euler(np.stack([x, t, z], 1))

    def borrow(self, other, without=()):
        """takes the boxes of a rig with other paints (and the bones that are only its own), except those that hang from the bones of without"""
        gone = set(without)
        for n, b in other.bones.items():
            if b['parent'] in gone: gone.add(n)
            elif n not in gone and n not in self.bones: self.bones[n] = dict(b); self.shift[n] = np.zeros(3)
        for b in other.boxes:
            if b['bone'] not in gone: q = dict(b, g=[0.015 if b['size'][k] == 0 else b['g'][k] for k in range(3)], id=len(self.boxes)); q.pop('uv', None); self.boxes.append(q)
        return self

    # ---- light
    def frames(self):
        mats = self._matrices({}); out = []
        for b in self.boxes:
            m, p, s, g = mats[b['bone']], self.bones[b['bone']]['p'], b['size'], b['g']; mid = np.array([b['lo'][0] + s[0] / 2 - p[0], -(b['lo'][1] + s[1] / 2 - p[1]), b['lo'][2] + s[2] / 2 - p[2], 1])
            c = (m @ mid)[:3]; F = np.diag([1, -1, 1.0]); out.append((F @ m[:3, :3] @ F, F @ c, np.array([s[k] / 2 + g[k] for k in range(3)])))
        return out                                                   # turn, middle and half sizes, with y up

    def _part(self, bone):
        while bone:
            if bone in self.apart: return bone
            bone = self.bones[bone]['parent']

    def shade(self, rays=20, reach=5.0):
        """for every side of every box: where its spots are in the world, where the side looks, and how open it is. What hangs from a bone of
        apart is not always there, so it throws no shadow on the rest: 'on' (a chest, on which the body does throw one) or 'instead' (a ball that is there when the body is not)"""
        global DIRS
        if DIRS is None:
            i = np.arange(rays) + 0.5; z = 1 - i / rays * 0.94; a = i * 2.39996; q = np.sqrt(1 - z * z); DIRS = np.stack([q * np.cos(a), q * np.sin(a), z], -1)
        fr = self.frames(); hid = {i for i, b in enumerate(self.boxes) if b['bone'].startswith('blink') or b['opt'].get('over') or b['opt'].get('ghost')}; solid = [i for i, b in enumerate(self.boxes) if min(b['size']) > 0 and i not in hid]
        R = np.array([fr[i][0] for i in solid]); C = np.array([fr[i][1] for i in solid]); H = np.array([fr[i][2] for i in solid]); rad = np.linalg.norm(H, axis=1) if solid else np.zeros(0); part = [self._part(b['bone']) for b in self.boxes]; theirs = np.array([hash(part[i]) if part[i] else 0 for i in solid]); self.light = {}; k = self.fine
        for i, b in enumerate(self.boxes):
            r, c, h = fr[i]; s = b['size']; mine = hash(part[i]) if part[i] else 0; may = (theirs == mine) | ((theirs == 0) & (mine != 0) & (self.apart.get(part[i]) == 'on'))
            for side, (w, hh) in dict(u=(s[0], s[2]), d=(s[0], s[2]), w=(s[2], s[1]), e=(s[2], s[1]), n=(s[0], s[1]), s=(s[0], s[1])).items():
                if w == 0 or hh == 0: continue
                p = self._sub(side, (0, 0, 0), s, w * k, hh * k, k); loc = p - np.array(s) / 2; loc = loc * np.array([h[q] * 2 / s[q] if s[q] else 0 for q in range(3)]); W = loc @ r.T + c
                n = r @ np.array({'n': (0, 0, -1), 's': (0, 0, 1), 'w': (-1, 0, 0), 'e': (1, 0, 0), 'u': (0, 1, 0), 'd': (0, -1, 0)}[side], float); few = W[k // 4::max(1, k // 2), k // 4::max(1, k // 2)]; pts = few.reshape(-1, 3) + n * 0.06
                t = np.cross(n, (0, 1, 0) if abs(n[1]) < 0.9 else (1, 0, 0)); t /= np.linalg.norm(t); q = np.cross(n, t); D = DIRS @ np.stack([t, q, n]); mid = pts.mean(0); far = np.linalg.norm(pts - mid, axis=1).max()
                near = np.where(may & (np.linalg.norm(C - mid, axis=1) < rad + far + reach) & (np.array(solid) != i))[0] if solid else (); op = np.ones(len(pts))
                if len(near):
                    hit = np.full((len(pts), len(D)), reach)
                    for j in near:
                        o = (pts - C[j]) @ R[j]; d = D @ R[j]; d = np.where(np.abs(d) < 1e-6, 1e-6, d); a1 = (-H[j] - o)[:, None, :] / d; a2 = (H[j] - o)[:, None, :] / d; lo = np.minimum(a1, a2).max(-1); hi = np.maximum(a1, a2).min(-1); on = (hi > np.maximum(lo, 0)); hit = np.where(on, np.minimum(hit, np.maximum(lo, 0)), hit)
                    op = (np.clip(hit / reach, 0, 1) ** 0.7).mean(1)
                op = op.reshape(few.shape[:2]); z = np.repeat(np.repeat(op, max(1, k // 2), 0), max(1, k // 2), 1)[:hh * k, :w * k]
                if k > 1 and min(z.shape) > 2: z = (z + np.roll(z, 1, 0) * 0 + z) / 2
                self.light[i, side] = (W, n, z)
        return self.light

    def paint(self):
        if not hasattr(self, 'light'): self.shade()
        self.pack(); k = self.fine; W, H = self.tex; img, glow = np.zeros((H * k, W * k, 4)), np.zeros((H * k, W * k, 4)); self._k = k
        for i, b in enumerate(self.boxes):
            for side, (u, v, w, h) in self._regions(b).items():
                if w == 0 or h == 0: continue
                f = Face(side, w, h, self._sub(side, b['lo'], b['size'], w, h, k), b['lo'], b['size'], b); f.k = k; f.W, f.n, f.open = self.light[i, side]; f.X, f.Y, f.Z = f.W[..., 0], f.W[..., 1], f.W[..., 2]; f.A = np.abs(f.X); f.px = lambda: (f.i, f.j)
                if b['opt'].get('over') != self.wear: continue
                if self.only and not getattr(b['mat'], 'coat', False): continue
                f.only = self.only; rgb, a, g = b['mat'](f)
                if self.deep: rgb = rgb * (1 - self.deep * np.clip(0.9 - f.open, 0, 0.8))[..., None]
                img[v:v + h, u:u + w] = np.dstack([rgb, a])
                if g is not None: glow[v:v + h, u:u + w] = np.dstack([g[0], g[1]])
        self.img, self.glow = img, glow; return img, glow

    def _matrices(self, pose):
        if not isinstance(pose, dict) or '#game' not in pose: return super()._matrices(pose)
        done = {}; q = pose['#game']
        for n, b in self.bones.items():
            x, y, z, rx, ry, rz, sx, sy, sz, vis = q[n]; m = np.eye(4); m[:3, :3] = turn([math.degrees(a) for a in (rx, ry, rz)]) @ np.diag([sx, sy, sz]); m[:3, 3] = (x, y - (0 if b['parent'] else 24), z); done[n] = (done[b['parent']] if b['parent'] else np.eye(4)) @ m
        return done

    def seen(self, pose=None, blink=False):
        """the boxes that are drawn"""
        q = (pose or {}).get('#game'); hid = set()
        for n, b in self.bones.items():
            if b['parent'] in hid or (n.startswith('blink') and not blink) or (q and not q[n][9]): hid.add(n)
        return [b for b in self.boxes if b['bone'] not in hid]


# ---- paint

def lit(f, t, colours, ao=0.5, steps=13, rim=0.05):
    """t: how light the thing itself is, 0 to 1. Light from above, dark where other parts are near, a lighter upper rim"""
    t = np.asarray(t, float) + (0.09 if f.n[1] > 0 else 0.17) * f.n[1] - ao * np.clip(0.9 - f.open, 0, 0.62)
    if f.side not in 'ud' and abs(f.n[1]) < 0.7: t = t + rim * (f.j < max(1, f.k // 3)) * (f.open > 0.72)
    t = np.clip(t, 0, 0.999); q = (np.floor(t * steps) + 0.5) / steps * (len(colours) - 1); i = np.floor(q).astype(int); m = (q - i)[..., None]; return colours[i] * (1 - m) + colours[np.minimum(i + 1, len(colours) - 1)] * m


def comb(a, w, seed):
    """a border of locks, w wide each: 0 at the tip of a lock, 1 between two of them"""
    q = np.floor(a / w); fr = a / w - q; one = noise(np.stack([q, 0 * q, 0 * q], -1), 0.51, seed); two = noise(np.stack([q, 0 * q, 0 * q], -1), 0.51, seed + 1); return np.clip(np.abs(fr - 0.5 - 0.16 * (two - 0.5)) * 2 * (0.75 + 0.25 * one) + 0.34 * one, 0, 1)


def coat(colours, *marks, seed=1, base=0.6, soft=0.08, jag=0.3, fringe=None, lock=1.9, skip=False, grain=2.6, ao=0.5, rim=0.05):
    """skin, hair or feathers. marks: (how far inside the mark, by a function of the face; its colours; lighter or darker). fringe: (side towards which the box ends in locks, how long);
    the sides are those of the bone: 'd' down, 'u' up, 's' back, 'n' front, 'x' away from the middle"""
    def m(f):
        if skip: return np.zeros(f.u.shape + (3,)), np.zeros(f.u.shape), None
        t = base + soft * (noise(f.W, grain, seed) - 0.5) * 2; rgb = lit(f, t, colours, ao, rim=rim); mine = np.zeros(f.u.shape, bool)
        for fn, c, *more in marks:
            on = fn(f) + jag * (noise(f.W, (0.9, 1.3, 0.9), seed + 7) - 0.5) > 0; rgb = np.where(on[..., None], lit(f, t + (more[0] if more else 0), c, ao, rim=rim), rgb); mine |= on
        al = np.full(f.u.shape, 255.0)
        if fringe:
            way, L = fringe; lo, hi = np.array(f.lo, float), np.array(f.lo, float) + f.size; ax = {'d': 1, 'u': 1, 'n': 2, 's': 2, 'x': 0, 'X': 0}[way]; d = f.p[..., ax] - lo[ax] if way in 'dnX' else hi[ax] - f.p[..., ax]
            along = (f.x + f.z if ax == 1 else f.x + f.y if ax == 2 else f.y + f.z); near = {'d': 'd', 'u': 'u', 'n': 'n', 's': 's', 'x': 'e', 'X': 'w'}[way]
            al = np.where((d < L * comb(along + seed * 0.37, lock, seed)) | (f.side == near), 0.0, 255.0)
        if getattr(f, 'only', False): al = np.where(mine, al, 0.0)
        return rgb, al, None
    m.coat = True; m.skip = skip; return m


def spots(size, much, seed):
    """patches that lie anywhere, the same over all parts of a body"""
    return lambda f: (noise(f.W, size, seed) - much) * 9


def stripes(axis, every, wide, seed=1, wave=0.35, sway=1.2, only=None):
    """bands across a body: axis X, Y or Z in the world"""
    def d(f):
        a = getattr(f, axis); o = f.Y if axis == 'Z' else f.Z; q = np.cos((a + wave * o * (0.3 if axis == 'Z' else 0.15) + sway * (noise(f.W, 3.0, seed) - 0.5)) * math.tau / every) * every / 4 - every / 4 + wide * (0.75 + 0.5 * noise(f.W, 2.2, seed + 1)); return np.minimum(q * 2, only(f)) if only else q * 2
    return d


def dots(size, seed, r=0.34, much=1.0):
    """small round spots, one in each cell of that size (or only in some)"""
    def d(f):
        k = f.W / size; cell = np.floor(k); best = 9 + 0 * f.u
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                for dz in (-1, 0, 1): o = cell + (dx, dy, dz); at = o + 0.14 + 0.72 * np.stack([noise(o, 0.51, seed + i) for i in range(3)], -1); q = np.linalg.norm(k - at, axis=-1) / (0.7 + 0.6 * noise(o, 0.51, seed + 4)); best = np.where(noise(o, 0.51, seed + 5) < much, np.minimum(best, q), best)
        return (r - best) * size * 2
    return d


def rosettes(size, seed, ring=(0.3, 0.52), only=None):
    """rings of dark spots, as an ocelot has them. Two marks: first the inside, then the ring"""
    def near(f):
        k = f.W / size; cell = np.floor(k); best = 9 + 0 * f.u
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                for dz in (-1, 0, 1): o = cell + (dx, dy, dz); at = o + 0.22 + 0.56 * np.stack([noise(o, 0.51, seed + i) for i in range(3)], -1); best = np.minimum(best, np.linalg.norm((k - at) * (1, 1.2, 1), axis=-1))
        return best
    clip = lambda f, q: np.minimum(q, only(f)) if only else q
    return (lambda f: clip(f, (ring[1] - near(f)) * size), lambda f: clip(f, np.minimum((ring[1] - near(f)), (near(f) - ring[0])) * size * 1.6 + 0.35 * (noise(f.W, 1.0, seed + 5) - 0.35)))


def whiskers(c='f4f0e8', rows=2, slope=0.3):
    """a plane with a few thin hairs that go out from its inner side"""
    def m(f):
        a = f.i if f.side == 'n' else f.w - 1 - f.i; a = a if f.lo[0] + f.size[0] / 2 > 0 else f.w - 1 - a; al = np.zeros(f.u.shape)
        for q in range(rows): y = (q + 0.5) / rows * f.h + (q - (rows - 1) / 2) * slope * a * 0.8; al = np.where(np.abs(f.j + 0.5 - y) < 0.55, 255.0, al)
        return np.zeros(f.u.shape + (3,)) + hexc(c), al, None
    return m


def sunk(mat, much=0.75):
    """a paint of sculpt.py that knows of the shadows here"""
    def m(f): rgb, a, g = mat(f); return rgb * (1 - much * np.clip(0.9 - f.open, 0, 0.8))[..., None], a, g
    return m


def flat(c, shine=0.0):
    c = np.array(hexc(c), float)
    def m(f): return np.zeros(f.u.shape + (3,)) + c, np.full(f.u.shape, 255.0), None
    return m


def solid(colours, seed=5, base=0.55, soft=0.08, grain=1.6, ao=0.5, streak=None):
    """horn, hoof, nose, wood: things without hair. streak: (axis, how wide, how strong)"""
    def m(f):
        t = base + soft * 2 * (noise(f.W, grain, seed) - 0.5)
        if streak: a, w, much = streak; t = t + much * (((f.p[..., a] / w) % 1 < 0.5) - 0.5)
        return lit(f, t, colours, ao), np.full(f.u.shape, 255.0), None
    return m


def ring(colours, wide=0.8, seed=5, base=0.6, tag=None):
    """a band around a neck: a box of which the two ends are open"""
    m0 = solid(colours, seed, base, ao=0.2)
    def m(f):
        rgb, a, _ = m0(f); return rgb, np.where((f.side in 'ns') & (f.edge > wide * f.k), 0.0, a), None
    return m


def iris(colours, pupil='round', white=None, glint=True, dark='0a0808', side=1, look=0.0, glow=False, rim='120c0a'):
    """an eye. colours: from the upper dark rim of the iris to its light lower part; pupil: round, slit, bar or none. side: which way its nose is, for the white in its corners"""
    c = np.array([hexc(x) for x in colours.split()], float) if isinstance(colours, str) else colours
    def m(f):
        if f.side not in 'nwe' or f.side in 'we' and f.w < f.k * 0.9: return np.zeros(f.u.shape + (3,)) + hexc(rim), np.full(f.u.shape, 255.0), None
        w, h = f.w, f.h; i, j = f.i, f.j; cx = (w - 1) / 2 + look * w; r = noise(np.stack([i * 1.0, j * 0.3, 0 * i], -1), 1.1, 9); t = np.clip((j + 0.5) / h + 0.16 * (r - 0.5), 0, 0.999) * len(c); rgb = c[t.astype(int)]
        if white: q = np.abs(i - cx) > w * 0.36; rgb = np.where(q[..., None], hexc(white), rgb)
        pw = {'round': 0.2, 'big': 0.24, 'slit': 0.09, 'bar': 0.36, 'none': 0}[pupil] * w; ph = {'round': 0.32, 'big': 0.36, 'slit': 0.45, 'bar': 0.16, 'none': 0}[pupil] * h; pw, ph = max(pw, 0.5 if pw else 0), max(ph, 0.5 if ph else 0)
        on = (np.abs(i - cx) <= pw) & (np.abs(j - (h - 1) / 2) <= ph); rgb = np.where(on[..., None], hexc(dark), rgb); rgb = np.where(((j == 0) | (i == 0) & (w > 5) | (i == w - 1) & (w > 5))[..., None], hexc(rim), rgb)
        if glint: g = max(1, round(w * (0.24 if pupil == 'big' else 0.16))); on = (i >= cx - w * 0.3) & (i < cx - w * 0.3 + g) & (j >= max(1, h * 0.18)) & (j < max(1, h * 0.18) + g); rgb = np.where(on[..., None], (255, 255, 255), rgb)
        a = np.full(f.u.shape, 255.0); return rgb.astype(float), a, ((rgb.astype(float), a) if glow else None)
    return m


def shut(fur, line='1a1210'):
    """a closed eye: hair with a line"""
    def m(f):
        rgb, a, _ = fur(f); on = (f.side in 'nwe') & (np.abs(f.j - f.h * 0.62 + 0.25 * np.abs(f.i - f.w / 2)) < max(0.6, f.k * 0.18)); return np.where(on[..., None], hexc(line), rgb), a, None
    return m


def eye(r, bone, at, size, ball, fur, s=1, way='n', deep=0.5, lid=0.0, tilt=0, rim='14100e', name=None, asleep=False, low=0.0, brow=0.7):
    """an eye in its socket: at is the middle of what one sees of it. way: 'n' looks forward, 'x' to the side s. lid: how much of it the upper lid covers (0 to 1), tilt: positive looks cross.
    There is a lid for blinking too (a bone blink..., which the game does not draw most of the time)"""
    x, y, z = at; w, h = size; name = name or f'{bone}{s}'; b = shut(fur) if asleep else ball; edge = fur if asleep else flat(rim)
    if way == 'n':
        r.c(bone, edge, (x, y, z + deep / 2 + 0.06), (w + 0.5, h + 0.45, deep)); r.c(bone, b, (x, y, z + deep / 2 - 0.04), (w, h, deep))
        if lid: r.tilt(bone, fur, (x, y + h * (0.5 - lid * 0.5) + 0.35, z), (0, 0, -s * tilt), (-w / 2 - 0.35, -0.35, -0.3), (w + 0.7, brow + h * lid * 0.5, 0.7))
        if low: r.c(bone, fur, (x, y - h / 2 + low / 2 - 0.1, z), (w + 0.4, low, 0.5))
        r.bone(f'blink{name}', bone, (x, y, z)); r.c(f'blink{name}', shut(fur), (x, y, z + 0.1), (w + 0.5, h + 0.45, 0.44))
    else:
        r.c(bone, edge, (x - s * (deep / 2 + 0.06), y, z + 0.13), (deep, h + 0.45, w + 0.26)); r.c(bone, b, (x - s * (deep / 2 - 0.04), y, z - 0.04), (deep, h, w + 0.08))      # one sees some of it from the front too
        if lid: r.tilt(bone, fur, (x, y + h * (0.5 - lid * 0.5) + 0.35, z), (-tilt, 0, 0), (-0.3, -0.35, -w / 2 - 0.35), (0.6, brow + h * lid * 0.5, w + 0.7))
        if low: r.c(bone, fur, (x, y - h / 2 + low / 2 - 0.1, z), (0.5, low, w + 0.4))
        r.bone(f'blink{name}', bone, (x, y, z)); r.c(f'blink{name}', shut(fur), (x - s * 0.1, y, z), (0.44, h + 0.45, w + 0.5))


# ---- one body, many skins

def family(body, layer, make, skins, fine=4, only=None, tags=(), light=None):
    """make(rig, style) sculpts and dresses; skins: name of the picture -> style; one with wear='collar' shows only the boxes that were made with
    over='collar', which no other skin shows; one with only=True shows nothing but the marks of coats. Returns the rigs, the first one with the body"""
    out = {}
    for n, style in skins.items():
        if only and n not in only and out: continue
        r = Beast(body, layer, fine); r.wear = style.get('wear'); r.only = style.get('only', False); r.partial = bool(style.get('partial') or r.only or r.wear); make(r, style); r.skin = n; out[n] = r
    rigs = list(out.values()); first = rigs[0]
    # what some skins do not show throws no shadow on the others (partial: a picture that is only laid over another one)
    for i, b in enumerate(first.boxes):
        if any(getattr(r.boxes[i]['mat'], 'skip', False) for r in rigs if r is first or not r.partial): b['opt']['ghost'] = True
    first.settle(); first.shade()
    for r in rigs[1:]:
        assert len(r.boxes) == len(first.boxes), f'{r.skin}: {len(r.boxes)} boxes and not {len(first.boxes)}'
        for a, b in zip(r.boxes, first.boxes): a['g'] = b['g']; assert a['size'] == b['size'], r.skin
        r.light = first.light
    return out


def write(rigs, tags=()):
    d = LEGENDS / 'textures/entity'; total = 0; first = next(iter(rigs.values()))
    for i, (n, r) in enumerate(rigs.items()):
        if i == 0:
            r.save(tags=tags)
            if n != r.name: [(d / f'{r.name}{t}.png').unlink(missing_ok=True) for t in ('_glow', *(f'_{t}' for t in tags)) if r.name not in rigs]
            if n != r.name or tags: r.paint()
        else: r.paint()
        pics = {f'_{t}': r.part(t) for t in tags}; pics['_glow'] = r.glow; pics[''] = r.img
        for t, pic in pics.items():
            im = np.clip(np.round(pic), 0, 255).astype(np.uint8); im[im[..., 3] == 0] = 0; f = d / f'{n}{t}.png'
            if im[..., 3].any(): Image.fromarray(im, 'RGBA').save(f, optimize=True); total += f.stat().st_size
            else: f.unlink(missing_ok=True)          # no light, no picture: the game would draw it for nothing
        if i == 0 and n != r.name and r.name not in rigs: (d / f'{r.name}.png').unlink(missing_ok=True)
    print(f'{first.name}: {len(first.boxes)} boxes, {first.tex}, {len(rigs)} skins, {total // 1024} KB', flush=True)
