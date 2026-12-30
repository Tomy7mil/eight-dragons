"""Hands that go where they shall go. One says where a hand is at every moment, in blocks: outward to its own side, up from the floor, and forward; shoulder and elbow follow from that. So a hand that
leans on the floor stays there while the body breathes, and a blow lands where the creature really strikes."""
import math
import numpy as np

UNIT = 3.3 / 16  # blocks


def rot(r):
    x, y, z = (math.radians(a) for a in r); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def euler(R, near):
    """the turns of a matrix, of the two ways to say them the one that is closer to those of before"""
    y = math.asin(max(-1, min(1, -R[2, 0]))); x = math.atan2(R[2, 1], R[2, 2]); z = math.atan2(R[1, 0], R[0, 0]); best = None
    for q in ((x, y, z), (x + math.pi, math.pi - y, z + math.pi)):
        v = [math.degrees(a) for a in q]; v = [a + 360 * round((n - a) / 360) for a, n in zip(v, near)]; far = sum(abs(a - n) for a, n in zip(v, near))
        if best is None or far < best[0]: best = (far, v)
    return best[1]


unit = lambda v: v / max(1e-9, np.linalg.norm(v))


def frame(y, x):
    y = unit(y); x = unit(x - y * (x @ y)); return np.stack([x, y, np.cross(x, y)], 1)


EASE = {'s': lambda x: x * x * (3 - 2 * x), 'i': lambda x: x ** 3, 'o': lambda x: 1 - (1 - x) ** 3, 'l': lambda x: x, 'q': lambda x: x * x, 'b': lambda x: 1 + 2.2 * (x - 1) ** 3 + 1.2 * (x - 1) ** 2}


class Line:
    """values over time: keys (t, value, ease); c goes through its keys in one curve"""
    def __init__(self, keys, loop=None):
        self.k = [(float(t), np.array(v, float), (e or ['s'])[0]) for t, v, *e in keys]; self.loop = loop

    def at(self, t):
        k = self.k
        if self.loop: t = t % self.loop
        if t <= k[0][0]: return k[0][1]
        if t >= k[-1][0]: return k[-1][1]
        i = next(i for i in range(1, len(k)) if k[i][0] >= t); a, b = k[i - 1], k[i]; x = (t - a[0]) / max(1e-6, b[0] - a[0])
        if b[2] == 'c':
            p = k[i - 2][1] if i > 1 else k[-2][1] if self.loop else a[1]; q = k[i + 1][1] if i + 1 < len(k) else k[1][1] if self.loop else b[1]
            return 0.5 * (2 * a[1] + (b[1] - p) * x + (2 * p - 5 * a[1] + 4 * b[1] - q) * x * x + (3 * a[1] - p - 3 * b[1] + q) * x ** 3)
        return a[1] + (b[1] - a[1]) * EASE[b[2]](x)


def swing(t0, t1, a0, a1, r0, r1, h0, h1, low=None, e='s', n=7):
    """an arc around the creature: angles from its front to the side of the hand, how far away, how high; low: how high in the middle"""
    out = []
    for i in range(1, n + 1):
        x = i / n; y = EASE[e](x); a = math.radians(a0 + (a1 - a0) * y); d = r0 + (r1 - r0) * y; h = h0 + (h1 - h0) * y
        if low is not None: h = h * (1 - math.sin(math.pi * y)) + low * math.sin(math.pi * y)
        out.append((t0 + (t1 - t0) * x, (math.sin(a) * d, h, math.cos(a) * d), 'l'))
    return out


class Limbs:
    def __init__(self, rig): self.r = rig; self.b = rig.bones

    def _off(self, n):
        p = self.b[n]['p']; q = self.b[self.b[n]['parent']]['p'] if self.b[n]['parent'] else (0, 0, 0); return np.array([p[0] - q[0], -(p[1] - q[1]), p[2] - q[2]])

    def chain(self, name, pose):
        """where a bone is, in the pose of what it hangs on"""
        if name is None: return np.eye(3), np.zeros(3)
        R, T = self.chain(self.b[name]['parent'], pose); q = pose.get(name, {}); mv = q.get('p', (0, 0, 0)); o = self._off(name) + np.array([mv[0], -mv[1], mv[2]])
        return R @ rot([self.b[name]['r'][k] + q.get('r', (0, 0, 0))[k] for k in range(3)]), T + R @ o

    def reach(self, bones, pose, goal, fingers, back, pole, before, stretch=False):
        """bones: upper, lower, end. All in the space of the model, where down is up"""
        up, lo, end = bones; R0, _ = self.chain(self.b[up]['parent'], pose); _, at = self.chain(up, {**pose, up: {}}); o1, o2 = self._off(lo), self._off(end); L1, L2 = np.linalg.norm(o1), np.linalg.norm(o2)
        to = goal - at; d = np.linalg.norm(to); own = L2
        if stretch: L2 = max(L2, d * 1.004 - L1)
        self.longer = L2 / own; u = to / max(1e-6, d); d = min(max(d, abs(L1 - L2) + 0.6), (L1 + L2) * 0.997); a = (L1 * L1 - L2 * L2 + d * d) / (2 * d); h = math.sqrt(max(0.0, L1 * L1 - a * a))
        v = unit(pole - u * (pole @ u)); elbow = at + u * a + v * h; wrist = at + u * d; side = np.cross(u, v)
        if side @ (R0 @ np.array([1.0, 0, 0])) < 0: side = -side
        X = np.array([1.0, 0, 0]); out = {}
        R1 = frame(elbow - at, side) @ frame(o1, X).T; R2 = frame(wrist - elbow, side) @ frame(o2, X).T
        f = unit(fingers); z = unit(back - f * (back @ f)); R3 = np.stack([np.cross(f, z), f, z], 1)
        for n, own, par in ((up, R1, R0), (lo, R2, R1), (end, R3, R2)):
            rest = np.array(self.b[n]['r']); was = before.get(n); e = euler(par.T @ own, rest + (was if was is not None else 0)); out[n] = np.array(e) - rest
        before.update(out); return out, wrist


def model(p, sd):
    """from blocks (outward, up, forward) to the space of the model"""
    return np.array([sd * p[0], -p[1], -p[2]]) / UNIT
