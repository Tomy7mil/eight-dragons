"""Blocks of tiny cubes with light painted on them, and a small renderer to look at them without the game.
Coordinates are pixels of the player's body: y goes down, the back is +z and begins at 2."""
import math
import numpy as np
from PIL import Image
from scipy import ndimage as nd

RND = np.random.default_rng(11).random((64, 64, 64))
GLOW, DYED = 1, 2
GREY = np.array([[v] * 3 for v in np.linspace(52, 226, 9)])


class Model:
    """A box of cubes, 2 eighths of a pixel big unless said otherwise. Each has a ramp of colours and a brightness."""

    def __init__(self, motion, box, unit=2, pivot=(0, 0, 0), reach=1, halo=None):
        self.motion, self.pivot, self.reach, self.halo, self.u = motion, pivot, reach, halo, unit
        lo, hi = np.array(box[:3], float), np.array(box[3:], float)
        self.o = np.floor(lo * 8 / unit) * unit / 8
        self.n = np.ceil((hi - self.o) * 8 / unit).astype(int) + 1
        g = [self.o[a] + (np.arange(self.n[a]) + .5) * unit / 8 for a in range(3)]
        self.X, self.Y, self.Z = np.meshgrid(*g, indexing='ij')
        s = tuple(self.n)
        self.on, self.v, self.ramp, self.flag = np.zeros(s, bool), np.zeros(s), np.zeros(s, int), np.zeros(s, int)
        self.ramps = []
        # noise in blocks of half a pixel, so that the faces stay big
        k = max(1, 4 // unit)
        i, j, l = np.meshgrid(*[np.arange(n) // k % 64 for n in s], indexing='ij')
        self.noise = RND[i, j, l]

    def put(self, mask, colors, v=.5, noise=.12, glow=False, dyed=False):
        """v: brightness, a number or a function of x, y, z."""
        v = v(self.X, self.Y, self.Z) if callable(v) else v
        v = np.broadcast_to(v, self.X.shape) + (self.noise - .5) * noise
        self.on |= mask
        self.v[mask] = v[mask]
        self.ramps.append(GREY if dyed else colors)
        self.ramp[mask] = len(self.ramps) - 1
        self.flag[mask] = GLOW * glow + DYED * dyed
        return self

    def paint(self, mask, *a, **k):
        """Only colours what is there already."""
        return self.put(mask & self.on, *a, **k)

    def add(self, mask, dv):
        """Makes what is there lighter or darker."""
        self.v[mask & self.on] += dv
        return self

    def cut(self, mask):
        self.on &= ~mask
        return self

    # ---- shapes

    def box(self, x0, y0, z0, x1, y1, z1):
        return (self.X > x0) & (self.X < x1) & (self.Y > y0) & (self.Y < y1) & (self.Z > z0) & (self.Z < z1)

    def ball(self, x, y, z, rx, ry=None, rz=None):
        ry, rz = rx if ry is None else ry, rx if rz is None else rz
        return ((self.X - x) / rx) ** 2 + ((self.Y - y) / ry) ** 2 + ((self.Z - z) / rz) ** 2 < 1

    def soft(self, x0, y0, z0, x1, y1, z1, r=1.0, p=2.0):
        """A box with round edges: r is one radius, or one for each axis."""
        r = np.broadcast_to(np.asarray(r, float), 3)
        q = [np.maximum(0, np.abs(c - (a + b) / 2) - ((b - a) / 2 - t)) / max(t, 1e-6) for c, a, b, t in zip((self.X, self.Y, self.Z), (x0, y0, z0), (x1, y1, z1), r)]
        return (sum(k ** p for k in q) < 1) & self.box(x0, y0, z0, x1, y1, z1)

    def tube(self, pts, r0, r1=None, flat=None):
        """A bent stick through points. flat: squeezes it along an axis, e.g. (1, 1, .5)."""
        r1 = r0 if r1 is None else r1
        pts = [np.array(p, float) for p in pts]
        if len(pts) > 2:
            e = [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
            pts = [.5 * (2 * e[i] + (e[i + 1] - e[i - 1]) * t + (2 * e[i - 1] - 5 * e[i] + 4 * e[i + 1] - e[i + 2]) * t ** 2 + (3 * e[i] - e[i - 1] - 3 * e[i + 1] + e[i + 2]) * t ** 3) for i in range(1, len(e) - 2) for t in np.linspace(0, 1, 8, endpoint=False)] + [pts[-1]]
        f = 1 / np.array(flat or (1, 1, 1), float)
        m = np.zeros(self.on.shape, bool)
        for i in range(len(pts) - 1):
            d = (pts[i + 1] - pts[i]) * f
            g = [(c - pts[i][a]) * f[a] for a, c in enumerate((self.X, self.Y, self.Z))]
            t = np.clip(sum(g[a] * d[a] for a in range(3)) / max(1e-9, d @ d), 0, 1)
            r = r0 + (r1 - r0) * (i + t) / (len(pts) - 1)
            m |= sum((g[a] - t * d[a]) ** 2 for a in range(3)) < r * r
        return m

    def skin(self, mask, t=.26):
        """The outer layer of a shape, or of what is there."""
        k = max(1, round(t * 8 / self.u))
        return mask & ~nd.binary_erosion(mask, iterations=k)

    def over(self, mask, t=.26):
        """A layer on the outside of a shape."""
        k = max(1, round(t * 8 / self.u))
        return nd.binary_dilation(mask, iterations=k) & ~mask

    # ---- light

    def shaded(self, strength=1.0):
        """Edges catch light, corners between things are dark, and it gets darker downwards."""
        on = self.on.astype(float)
        s = 8 / self.u
        wide, near = nd.gaussian_filter(on, s * .55, mode='constant'), nd.gaussian_filter(on, s * .22, mode='constant')
        v = self.v + strength * ((.5 - wide) * .55 + (.5 - near) * .30)
        # what lies free above is lit, what is under something is not
        above = np.zeros_like(on)
        k = max(1, int(s * .5))
        above[:, k:] = on[:, :-k]
        up = (self.on & (np.roll(self.on, 1, 1) == 0))
        v = v + strength * (.10 * up - .07 * above * (~up))
        ys = np.nonzero(self.on.any((0, 2)))[0]
        if len(ys): v = v - strength * .10 * ((np.arange(self.n[1]) - ys[0]) / max(1, ys[-1] - ys[0]) - .4)[None, :, None]
        return np.where(self.flag & GLOW, self.v, v)

    def colors(self):
        v, rgb = np.clip(self.shaded(), 0, 1), np.zeros((*self.on.shape, 3))
        for i, r in enumerate(self.ramps):
            m = self.ramp == i
            rgb[m] = np.asarray(r)[np.round(v[m] * (len(r) - 1)).astype(int)]
        return rgb

    def json(self):
        on, rgb = self.on, np.clip(self.colors(), 0, 255).astype(int)
        color = (rgb[..., 0] & 0xFC) << 16 | (rgb[..., 1] & 0xFC) << 8 | (rgb[..., 2] & 0xFC)
        color = np.where(on, color << 2 | self.flag, -1)
        quads, u, off = [], self.u, np.round(self.o * 8).astype(int)
        for axis in range(3):
            for side in (0, 1):
                sl = [slice(None)] * 3
                moved = np.roll(on, 1 if side == 0 else -1, axis)
                sl[axis] = 0 if side == 0 else -1
                moved[tuple(sl)] = False
                free = on & ~moved
                face = {0: (4, 5), 1: (0, 1), 2: (2, 3)}[axis][side]
                for k in np.nonzero(free.any(tuple(a for a in range(3) if a != axis)))[0]:
                    layer = np.take(np.where(free, color, -1), k, axis)
                    layer = (layer if axis != 0 else layer.T).copy()
                    first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
                    for b in range(layer.shape[1]):
                        for a in range(layer.shape[0]):
                            c = layer[a, b]
                            if c < 0: continue
                            w = 1
                            while a + w < layer.shape[0] and layer[a + w, b] == c: w += 1
                            h = 1
                            while b + h < layer.shape[1] and (layer[a:a + w, b + h] == c).all(): h += 1
                            layer[a:a + w, b:b + h] = -1
                            at = [0, 0, 0]
                            at[axis], at[first], at[second] = (k + side) * u, a * u, b * u
                            quads += [face, *(int(at[i] + off[i]) for i in range(3)), w * u, h * u, int(c) >> 2, int(c) & 3]
        out = {'motion': self.motion, 'pivot': list(self.pivot), 'quads': quads}
        if self.reach != 1: out['reach'] = self.reach
        if self.halo: out['halo'] = self.halo
        return out


# ---- looking at it

def dye(grey, color):
    v = grey / 150; white = max(0, v - 1) * .55; v = min(v, 1.12)
    return [min(255, c * v + 255 * white) for c in color]


def preview(parts, yaw=205, pitch=12, size=230, zoom=9.5, color=(154, 74, 42), arms=True, body=True, top=-7.5, background=(58, 62, 74), jaw=0):
    """Orthographic picture of a player that wears it."""
    joints = dict(HEAD=(0, 0, 0), BODY=(0, 0, 0), RIGHT_ARM=(-5, 2, 0), LEFT_ARM=(5, 2, 0), RIGHT_LEG=(-1.9, 12, 0), LEFT_LEG=(1.9, 12, 0))
    faces = []

    def quad(f, x, y, z, w, h, c, glow, fix=None):
        axis = f // 2; axis = {0: 1, 1: 2, 2: 0}[axis]
        first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
        p = np.array([[x, y, z]] * 4, float)
        p[1:3, first] += w; p[2:4, second] += h
        n = np.zeros(3); n[axis] = 1 if f % 2 else -1
        if fix is not None: p, n = fix(p, n)
        faces.append((p, n, c, glow))
    if body:
        limbs = dict(HEAD=(-4, -8, -4, 4, 0, 4), BODY=(-4, 0, -2, 4, 12, 2), RIGHT_ARM=(-3, -2, -2, 1, 10, 2), LEFT_ARM=(-1, -2, -2, 3, 10, 2), RIGHT_LEG=(-2, 0, -2, 2, 12, 2), LEFT_LEG=(-2, 0, -2, 2, 12, 2))
        tones = dict(HEAD=(120, 92, 70), BODY=(104, 116, 132), LEFT_LEG=(78, 80, 96), RIGHT_LEG=(78, 80, 96))
        for b, box in limbs.items():
            if 'ARM' in b and not arms: continue
            o = np.array(joints[b], float); lo, hi = np.array(box[:3]) + o, np.array(box[3:]) + o
            for f in range(6):
                axis = {0: 1, 1: 2, 2: 0}[f // 2]; at = list(lo)
                if f % 2: at[axis] = hi[axis]
                first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
                quad(f, *at, hi[first] - lo[first], hi[second] - lo[second], tones.get(b, (112, 100, 92)), False)
    for part in parts:
        q = part['quads']; fix = None
        if part['motion'] == 'JAW' and jaw:
            c, s = math.cos(jaw * part.get('reach', 1)), math.sin(jaw * part.get('reach', 1)); R = np.array([[1, 0, 0], [0, c, -s], [0, s, c]]); v = np.array(part['pivot'], float)
            fix = lambda p, n, R=R, v=v: ((p - v) @ R.T + v, R @ n)
        for i in range(0, len(q), 8):
            c = (q[i + 6] >> 16 & 255, q[i + 6] >> 8 & 255, q[i + 6] & 255)
            if q[i + 7] & DYED: c = dye(c[0], color)
            quad(q[i], *(v / 8 for v in q[i + 1:i + 6]), c, q[i + 7] & GLOW, fix)
    a, b = math.radians(yaw), math.radians(pitch)
    turn = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    turn = np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]]) @ turn
    H = int(size * 1.15); img, depth = np.zeros((H, size, 3)) + background, np.full((H, size), 1e9)
    for p, n, c, glow in faces:
        n = turn @ n
        if n[2] >= 0: continue
        s = (turn @ p.T).T
        u, v, d = s[:, 0] * zoom + size / 2, (s[:, 1] - top) * zoom, s[:, 2]
        x0, x1, y0, y1 = int(max(0, u.min())), int(min(size - 1, u.max() + 1)), int(max(0, v.min())), int(min(H - 1, v.max() + 1))
        if x1 < x0 or y1 < y0: continue
        gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        e1, e2 = np.array([u[1] - u[0], v[1] - v[0]]), np.array([u[3] - u[0], v[3] - v[0]])
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6: continue
        px, py = gx + .5 - u[0], gy + .5 - v[0]
        k, l = (px * e2[1] - py * e2[0]) / det, (py * e1[0] - px * e1[1]) / det
        z = d[0] + k * (d[1] - d[0]) + l * (d[3] - d[0])
        m = (k >= -.01) & (k <= 1.01) & (l >= -.01) & (l <= 1.01) & (z < depth[gy, gx])
        light = 1 if glow else .62 + .38 * max(0, float(n @ np.array([-.35, -.75, -.56])))
        depth[gy[m], gx[m]] = z[m]
        img[gy[m], gx[m]] = np.array(c, float) * light
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
