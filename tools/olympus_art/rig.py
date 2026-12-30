"""Creatures made of boxes: bones, boxes painted by material, animations by keyframes and a small renderer to look at them.

Coordinates are pixels (16 to a block) in the pose of rest: x to the left of the creature, y up from the floor, z to its back.
Rotations are degrees as the game understands them: x > 0 bends forward and down, x < 0 on an arm raises it to the front.
"""
import json, math
from pathlib import Path
import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / 'olympus/src/main/resources/assets/olympus_wrath'
SIZES = [(64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512), (1024, 512), (1024, 1024)]
OPTIONAL = {'weapon', 'cape', 'cape2', 'cape3', 'jaw', 'skirt_f', 'skirt_b', 'neck', 'head_beard', 'r_foot', 'l_foot', 'r_leg', 'l_leg', 'r_shin', 'l_shin', 'r_fore', 'l_fore', 'r_hand', 'l_hand', 'fr_foot', 'fl_foot'}   # what shared moves may name and some bodies lack
hexc = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
ramp = lambda s: np.array([hexc(c) for c in s.split()], float)


def _hash(ix, iy, iz, seed):
    n = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 668265263 + iz.astype(np.int64) * 2147483647 + seed * 1274126177) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535.0


def noise(p, scale, seed=0):
    """smooth noise from 0 to 1 at the points p (..., 3); scale can be one number or one per axis"""
    q = p / np.asarray(scale, float) + 1000.5; i = np.floor(q); f = q - i; f = f * f * (3 - 2 * f); out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = np.abs(1 - dx - f[..., 0]) * np.abs(1 - dy - f[..., 1]) * np.abs(1 - dz - f[..., 2])
                out = out + w * _hash(i[..., 0] + dx, i[..., 1] + dy, i[..., 2] + dz, seed)
    return out


class Face:
    """What a material gets to paint one side of a box."""
    def __init__(s, side, w, h, p, lo, size, box):
        s.side, s.w, s.h, s.p, s.box = side, w, h, p, box
        s.x, s.y, s.z = p[..., 0], p[..., 1], p[..., 2]
        s.j, s.i = np.mgrid[0:h, 0:w]                         # row from the top, column
        s.u, s.v = (s.i + 0.5) / w, (s.j + 0.5) / h
        s.edge = np.minimum(np.minimum(s.i, w - 1 - s.i), np.minimum(s.j, h - 1 - s.j))
        s.t = (s.y - lo[1]) / max(size[1], 1e-6)              # height inside the box, 0 below
        s.lo, s.size = lo, size


class Rig:
    def __init__(self, name, scale=1.0):
        self.name, self.scale = name, scale
        self.bones, self.boxes, self.anims, self.decals = {}, [], {}, []
        self._n = 0

    # ---- building
    def bone(self, name, parent, p, r=(0, 0, 0)):
        self.bones[name] = dict(parent=parent, p=tuple(map(float, p)), r=tuple(map(float, r))); return name

    def box(self, bone, mat, lo, size, grow=0.0, tag=None, sides=None, **opt):
        ints, g = [], []
        for s in size:
            n = 0 if s == 0 else max(1, int(round(s))); ints.append(n); g.append(0 if s == 0 else (s - n) / 2 + grow)
        lo = [lo[k] + (size[k] - ints[k]) / 2 for k in range(3)]
        b = dict(bone=bone, mat=mat, lo=lo, size=ints, g=g, tag=tag, opt=opt, id=len(self.boxes)); self.boxes.append(b); return b

    def c(self, bone, mat, center, size, grow=0.0, tag=None, **opt):
        """a box around its centre"""
        return self.box(bone, mat, [center[k] - size[k] / 2 for k in range(3)], size, grow, tag, **opt)

    def tilt(self, parent, mat, pivot, r, lo, size, grow=0.0, tag=None, name=None, **opt):
        """a box with a turn of its own; lo is measured from the pivot. Returns the name of its bone"""
        self._n += 1; name = name or f'{parent}_{self._n}'; self.bone(name, parent, pivot, r)
        self.box(name, mat, [pivot[k] + lo[k] for k in range(3)], size, grow, tag, **opt); return name

    def decal(self, box, side, x, y, rows, pal):
        """pixel art over a side of a box: x, y from its top left corner (negative x counts from the right); pal: char -> 'rrggbb' or 'rrggbb*' if it glows, '-' for a hole"""
        self.decals.append((box['id'], side, x, y, rows if isinstance(rows, list) else rows.split('/'), pal))

    # ---- texture
    def _regions(self, b):
        w, h, d = b['size']; u, v = b['uv']
        return {'u': (u + d, v, w, d), 'd': (u + d + w, v, w, d), 'w': (u, v + d, d, h), 'n': (u + d, v + d, w, h), 'e': (u + d + w, v + d, d, h), 's': (u + d + w + d, v + d, w, h)}

    @staticmethod
    def _points(side, lo, size, w, h):
        j, i = np.mgrid[0:h, 0:w] + 0.5; x0, y0, z0 = lo; W, H, D = size; one = np.ones_like(i)
        return np.stack({'n': (x0 + i, y0 + H - j, z0 * one), 's': (x0 + W - i, y0 + H - j, (z0 + D) * one), 'w': (x0 * one, y0 + H - j, z0 + D - i),
                         'e': ((x0 + W) * one, y0 + H - j, z0 + i), 'u': (x0 + i, (y0 + H) * one, z0 + D - j), 'd': (x0 + i, y0 * one, z0 + D - j)}[side], -1)

    def pack(self):
        order = sorted(self.boxes, key=lambda b: -(b['size'][1] + b['size'][2]))
        for W, H in SIZES:
            x = y = row = 0; ok = True
            for b in order:
                w, h = 2 * (b['size'][0] + b['size'][2]), b['size'][1] + b['size'][2]
                if x + w > W: x, y, row = 0, y + row, 0
                if w > W or y + h > H: ok = False; break
                b['uv'] = (x, y); x += w; row = max(row, h)
            if ok: self.tex = (W, H); return
        raise ValueError('too large: ' + self.name)

    def paint(self):
        self.pack(); W, H = self.tex
        img, glow = np.zeros((H, W, 4)), np.zeros((H, W, 4))
        for b in self.boxes:
            for side, (u, v, w, h) in self._regions(b).items():
                if w == 0 or h == 0: continue
                f = Face(side, w, h, self._points(side, b['lo'], b['size'], w, h), b['lo'], b['size'], b)
                rgb, a, g = b['mat'](f)
                img[v:v + h, u:u + w] = np.dstack([rgb, a]); glow[v:v + h, u:u + w] = np.dstack([g[0], g[1]]) if g is not None else 0
        for i, side, x, y, rows, pal in self.decals:
            b = self.boxes[i]; u, v, w, h = self._regions(b)[side]
            if x < 0: x += w + 1 - len(rows[0])
            for j, line in enumerate(rows):
                for k, ch in enumerate(line):
                    if ch in ' .' or not (0 <= x + k < w and 0 <= y + j < h): continue
                    c = pal[ch]; at = (v + y + j, u + x + k)
                    if c == '-': img[at] = 0; glow[at] = 0; continue
                    img[at] = (*hexc(c), 255); glow[at] = (*hexc(c), 255) if c.endswith('*') else 0
        self.img, self.glow = img, glow; return img, glow

    # ---- animations: {bone: 'tick x,y,z ease / ...'}; a bone name with .p moves, with .s scales. Ease: s smooth, i starts slow, o ends slow, l straight, h holds
    def anim(self, name, length, keys, loop=False, hold=False):
        out = {}
        for k, text in keys.items():
            bone, ch = (k.split('.') + ['r'])[:2]; rest = [1, 1, 1] if ch == 's' else [0, 0, 0]
            if bone not in self.bones:
                if bone in OPTIONAL: continue
                raise KeyError(f'{self.name}.{name}: {bone}')
            fr = text if isinstance(text, list) else [self._key(x) for x in text.split('/')]
            fr = [[float(t), *map(float, v), e] for t, v, e in fr]
            if fr[0][0] > 0: fr.insert(0, [0.0, *rest, 's'])
            if fr[-1][0] < length and not hold: fr.append([float(length), *(fr[0][1:4] if loop else rest), 's'])
            out.setdefault(bone, {})[ch] = fr
        self.anims[name] = dict(len=length, loop=loop, hold=hold, bones=out)

    @staticmethod
    def _key(x):
        q = x.split(); v = [float(a) for a in q[1].split(',')]
        return float(q[0]), (v * 3 if len(v) == 1 else v), (q[2] if len(q) > 2 else 's')

    def wave(self, name, length, parts, steps=8, loop=True):
        """a cycle: {bone: (amplitudes xyz, phase 0..1, constant xyz, times per cycle)}"""
        keys = {}
        for k, (amp, ph, *more) in parts.items():
            base = more[0] if more else (0, 0, 0); m = more[1] if len(more) > 1 else 1; n = steps * max(1, int(m))
            if k.endswith('.s'): base = tuple(1 + b for b in base)
            keys[k] = [(length * i / n, [base[a] + amp[a] * math.sin(math.tau * (m * i / n + ph)) for a in range(3)], 'c') for i in range(n + 1)]
        self.anim(name, length, keys, loop=loop)

    def pose(self, name, t):
        a = self.anims[name]; out = {}
        for bone, chans in a['bones'].items():
            out[bone] = {}
            for ch, fr in chans.items():
                if t <= fr[0][0]: v = fr[0][1:4]
                elif t >= fr[-1][0]: v = fr[-1][1:4]
                else:
                    k = next(i for i in range(1, len(fr)) if fr[i][0] >= t); p, q = fr[k - 1], fr[k]; x = (t - p[0]) / max(1e-6, q[0] - p[0]); e = q[4]
                    x = x * x * (3 - 2 * x) if e == 's' else x ** 3 if e == 'i' else 1 - (1 - x) ** 3 if e == 'o' else 0 if e == 'h' else x
                    v = [p[1 + i] + (q[1 + i] - p[1 + i]) * x for i in range(3)]
                out[bone][ch] = v
        return out

    # ---- writing
    def settle(self, step=0.03):
        """Sides of two boxes that lie in the same plane would flicker over each other: the later box grows a hair, so that it is the one seen."""
        mats = self._matrices({}); done = []
        for b in self.boxes:
            m, p, s = mats[b['bone']], self.bones[b['bone']]['p'], b['size']; lo = [b['lo'][0] - p[0], -(b['lo'][1] + s[1] - p[1]), b['lo'][2] - p[2]]
            mid = (m @ np.array([*(lo[k] + s[k] / 2 for k in range(3)), 1]))[:3]; ax = [m[:3, k] for k in range(3)]
            for k in range(3):
                if min(s[a] for a in range(3) if a != k) == 0: continue
                half = [s[a] / 2 + b['g'][a] for a in range(3)]
                for _ in range(8):
                    if not any(self._meet(mid, ax, half, k, sign, o) for o in done for sign in (-1, 1)): break
                    half[k] += step
                b['g'][k] = half[k] - s[k] / 2
            done.append((mid, ax, [s[a] / 2 + b['g'][a] for a in range(3)], s))

    @staticmethod
    def _meet(mid, ax, half, k, sign, other):
        """whether the side of a box towards one axis lies in a side of another box that looks the same way, and covers some of it"""
        omid, oax, ohalf, osize = other; n = ax[k] * sign; at = mid + n * half[k]
        for q in range(3):
            d = float(n @ oax[q])
            if abs(d) < 0.9995 or abs(float(n @ (omid - at)) + ohalf[q]) > 0.012 or min(osize[a] for a in range(3) if a != q) == 0: continue
            a1, a2 = [a for a in range(3) if a != k]; o1, o2 = [a for a in range(3) if a != q]; gap = omid - at
            # two rectangles in one plane: apart if one of their four edges parts them
            for e in (ax[a1], ax[a2], oax[o1], oax[o2]):
                r = half[a1] * abs(e @ ax[a1]) + half[a2] * abs(e @ ax[a2]) + ohalf[o1] * abs(e @ oax[o1]) + ohalf[o2] * abs(e @ oax[o2])
                if abs(float(gap @ e)) > r - 0.25: break
            else: return True
        return False

    def save(self):
        self.settle(); self.paint(); d = OUT / 'textures/entity'; d.mkdir(parents=True, exist_ok=True)
        Image.fromarray(np.clip(self.img, 0, 255).astype(np.uint8), 'RGBA').save(d / f'{self.name}.png', optimize=True)
        g = self.glow[..., 3].any(); f = d / f'{self.name}_glow.png'
        if g: Image.fromarray(np.clip(self.glow, 0, 255).astype(np.uint8), 'RGBA').save(f, optimize=True)
        elif f.exists(): f.unlink()
        r3 = lambda v: [round(float(q), 3) for q in v]; bones = []
        for n, b in self.bones.items():
            base = self.bones[b['parent']]['p'] if b['parent'] else (0, 24, 0); p = b['p']; cubes = []
            for q in self.boxes:
                if q['bone'] != n: continue
                lo, s = q['lo'], q['size']
                cubes.append([*q['uv'], *r3((lo[0] - p[0], -(lo[1] + s[1] - p[1]), lo[2] - p[2])), *s, *r3(q['g'])])
            bones.append(dict(n=n, **({'p': b['parent']} if b['parent'] else {}), o=r3((p[0] - base[0], base[1] - p[1], p[2] - base[2])), **({'r': r3(b['r'])} if any(b['r']) else {}), **({'c': cubes} if cubes else {})))
        anims = {k: dict(len=a['len'], **({'loop': True} if a['loop'] else {}), **({'hold': True} if a['hold'] else {}),
                         bones={b: {c: [[*r3(f[:4]), f[4]] for f in fr] for c, fr in ch.items()} for b, ch in a['bones'].items()}) for k, a in self.anims.items()}
        (OUT / 'rigs').mkdir(parents=True, exist_ok=True)
        (OUT / f'rigs/{self.name}.json').write_text(json.dumps(dict(tex=list(self.tex), scale=self.scale, glow=bool(g), bones=bones, anims=anims), separators=(',', ':')))

    # ---- looking at it
    def _matrices(self, pose):
        def rot(r):
            x, y, z = (math.radians(a) for a in r); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
            return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
        done = {}
        for n, b in self.bones.items():
            q = pose.get(n, {}); r = [b['r'][k] + q.get('r', (0, 0, 0))[k] for k in range(3)]; m = np.eye(4); m[:3, :3] = rot(r) @ np.diag(q.get('s', (1, 1, 1)))
            base = self.bones[b['parent']]['p'] if b['parent'] else (0, 0, 0); mv = q.get('p', (0, 0, 0)); p = b['p']
            m[:3, 3] = (p[0] - base[0] + mv[0], -(p[1] - base[1]) - mv[1], p[2] - base[2] + mv[2])
            done[n] = (done[b['parent']] if b['parent'] else np.eye(4)) @ m
        return done

    def render(self, yaw=30, pitch=12, size=(300, 360), pose=None, zoom=None, center=None, bg=(74, 82, 96)):
        if not hasattr(self, 'img'): self.paint()
        pose = pose or {}; mats = self._matrices(pose); W, H = size; col = np.zeros((H, W, 3)); col[:] = bg; zb = np.full((H, W), 1e9); quads = []
        for b in self.boxes:
            p = self.bones[b['bone']]['p']; m = mats[b['bone']]; w, h, d = b['size']; g = b['g']; lo = b['lo']
            x0, x1 = lo[0] - p[0] - g[0], lo[0] - p[0] + w + g[0]; y0, y1 = -(lo[1] + h - p[1]) - g[1], -(lo[1] - p[1]) + g[1]; z0, z1 = lo[2] - p[2] - g[2], lo[2] - p[2] + d + g[2]
            corner = {'n': [(x0, y0, z0), (x1, y0, z0), (x0, y1, z0)], 's': [(x1, y0, z1), (x0, y0, z1), (x1, y1, z1)], 'w': [(x0, y0, z1), (x0, y0, z0), (x0, y1, z1)], 'e': [(x1, y0, z0), (x1, y0, z1), (x1, y1, z0)],
                      'u': [(x0, y0, z1), (x1, y0, z1), (x0, y0, z0)], 'd': [(x0, y1, z1), (x1, y1, z1), (x0, y1, z0)]}
            nrm = {'n': (0, 0, -1), 's': (0, 0, 1), 'w': (-1, 0, 0), 'e': (1, 0, 0), 'u': (0, -1, 0), 'd': (0, 1, 0)}
            for side, reg in self._regions(b).items():
                if reg[2] == 0 or reg[3] == 0: continue
                quads.append(([(m @ np.array([*q, 1]))[:3] for q in corner[side]], m[:3, :3] @ np.array(nrm[side], float), reg))
        allp = np.array([q for c, _, _ in quads for q in c]); lo, hi = allp.min(0), allp.max(0)
        ctr = np.array(center) * [1, -1, 1] if center is not None else (lo + hi) / 2; zoom = zoom or min(W, H) * 0.86 / max(np.linalg.norm((hi - lo)[[0, 2]]), hi[1] - lo[1]) * 1.05
        ya, pi = math.radians(-yaw), math.radians(pitch)
        V = np.array([[1, 0, 0], [0, math.cos(pi), math.sin(pi)], [0, -math.sin(pi), math.cos(pi)]]) @ np.array([[math.cos(ya), 0, math.sin(ya)], [0, 1, 0], [-math.sin(ya), 0, math.cos(ya)]])
        L0, L1 = (np.array(v) / np.linalg.norm(v) for v in ((0.2, -1.0, -0.7), (-0.2, -1.0, 0.7)))
        for c, n, (ru, rv, rw, rh) in quads:
            a, bx, by = (V @ (q - ctr) for q in c); e1, e2 = bx - a, by - a; A = np.array([[e1[0], e2[0]], [e1[1], e2[1]]]) * zoom; det = np.linalg.det(A)
            if abs(det) < 1e-6: continue
            o = np.array([a[0], a[1]]) * zoom + [W / 2, H / 2]; pts = np.array([o, o + A[:, 0], o + A[:, 1], o + A[:, 0] + A[:, 1]]); mn, mx = np.floor(pts.min(0)).astype(int), np.ceil(pts.max(0)).astype(int)
            mn = np.maximum(mn, 0); mx = np.minimum(mx, [W, H])
            if (mn >= mx).any(): continue
            yy, xx = np.mgrid[mn[1]:mx[1], mn[0]:mx[0]] + 0.5; q = np.linalg.inv(A) @ np.stack([xx.ravel() - o[0], yy.ravel() - o[1]]); s, t = q
            ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1); z = (a[2] + s * e1[2] + t * e2[2]).reshape(yy.shape); ti = np.clip((s * rw).astype(int), 0, rw - 1) + ru; tj = np.clip((t * rh).astype(int), 0, rh - 1) + rv
            px = self.img[tj, ti].reshape(*yy.shape, 4); gl = self.glow[tj, ti].reshape(*yy.shape, 4); ok = ok.reshape(yy.shape) & (px[..., 3] > 25)
            sl = np.s_[mn[1]:mx[1], mn[0]:mx[0]]; ok &= z < zb[sl]; nn = n / max(1e-9, np.linalg.norm(n)); li = min(1, 0.4 + 0.6 * (max(0, nn @ L0) + max(0, nn @ L1)))
            rgb = px[..., :3] * li; ga = gl[..., 3:] / 255; rgb = rgb * (1 - ga) + gl[..., :3] * ga; zb[sl][ok] = z[ok]; col[sl][ok] = rgb[ok]
        return Image.fromarray(np.clip(col, 0, 255).astype(np.uint8))

    def sheet(self, path, views=((25, 10), (90, 5), (205, 15)), pose=None, size=(300, 380), **kw):
        ims = [self.render(y, p, size, pose, **kw) for y, p in views]; out = Image.new('RGB', (size[0] * len(ims), size[1]))
        for i, im in enumerate(ims): out.paste(im, (i * size[0], 0))
        out.save(path); return path

    def strip(self, path, anims=None, frames=6, size=(170, 200), yaw=40, pitch=10, zoom=None):
        anims = anims or list(self.anims); out = Image.new('RGB', (size[0] * frames, size[1] * len(anims))); lo = [1e9] * 3; hi = [-1e9] * 3
        for b in self.boxes:
            for k in range(3): lo[k] = min(lo[k], b['lo'][k]); hi[k] = max(hi[k], b['lo'][k] + b['size'][k])
        zoom = zoom or min(size) * 0.62 / max(hi[k] - lo[k] for k in range(3)); ctr = [(lo[k] + hi[k]) / 2 for k in range(3)]
        for j, a in enumerate(anims):
            L = self.anims[a]['len']
            for i in range(frames): out.paste(self.render(yaw, pitch, size, self.pose(a, L * (i + 0.5) / frames), zoom, ctr), (i * size[0], j * size[1]))
        out.save(path); return path
