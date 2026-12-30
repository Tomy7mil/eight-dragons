"""Feet on the ground. The moves are written by hand, and in many of them a foot sinks into the floor or hangs over it: here every move is walked through once, and each frame is mended.
A limb that goes too deep bends at its joints until it stands on the floor; what is left, and what hangs in the air while the creature stands or walks, is mended by the height of the whole body."""
import math, re
import numpy as np

# limbs: (upper part, lower part, foot, which way it bends); feet: which bones stand on the floor; walk: how much of a gap below the feet is closed while standing and walking; free: moves in which it jumps, digs or lies; lie: moves in which the arms are laid down
ARMS = [(f'{n}_arm', f'{n}_fore', f'{n}_hand', 1) for n in 'rl']; LEGS = [(f'{n}_leg', f'{n}_shin', f'{n}_foot', -1) for n in 'rl']
SPEC = {
    'hondura': dict(limbs=ARMS + LEGS, feet=r'(fore|shin)$', walk=1, drop=0.5, lie=('stun',), free=()),
    'listener': dict(limbs=[], feet=r'_foot$', walk=1, free=('rise', 'sink', 'pounce', 'death', 'hang', 'unfold', 'fall', 'land')),
    'still_one': dict(limbs=[], feet=r'_shin$', walk=1, free=('rise', 'sink', 'death')),
    'bone_gnawer': dict(limbs=[], feet=r'_b$', walk=1, drop=1.9, free=('dive', 'rise', 'death')),
    'chorister': dict(limbs=[], feet=r'^robe', walk=1, free=('death', 'chant')),
    'bell_golem': dict(limbs=[], feet=r'_shin', walk=1, free=('death',)),
    'lantern_stag': dict(limbs=[], feet=r'_foot', walk=0.6, free=('leap', 'death'))}
STAND = ('idle', 'walk')


def channel(fr, t, loop):
    """as the game does it, also the soft curves of cycles"""
    if t <= fr[0][0]: return list(fr[0][1:4])
    if t >= fr[-1][0]: return list(fr[-1][1:4])
    k = next(i for i in range(1, len(fr)) if fr[i][0] >= t); a, b = fr[k - 1], fr[k]; x = (t - a[0]) / max(1e-4, b[0] - a[0]); e = b[4]
    if e == 'c':
        p = fr[k - 2] if k > 1 else fr[-2] if loop else a; q = fr[k + 1] if k + 1 < len(fr) else fr[1] if loop else b
        return [0.5 * (2 * a[i] + (b[i] - p[i]) * x + (2 * p[i] - 5 * a[i] + 4 * b[i] - q[i]) * x * x + (3 * a[i] - p[i] - 3 * b[i] + q[i]) * x ** 3) for i in (1, 2, 3)]
    x = x * x * (3 - 2 * x) if e == 's' else x ** 3 if e == 'i' else 1 - (1 - x) ** 3 if e == 'o' else 0 if e == 'h' else x
    return [a[i] + (b[i] - a[i]) * x for i in (1, 2, 3)]


def pose(r, name, t): a = r.anims[name]; return {b: {c: channel(fr, t, a['loop']) for c, fr in ch.items()} for b, ch in a['bones'].items()}


class Body:
    def __init__(self, r, feet):
        self.r = r; self.up = {n: b['parent'] for n, b in r.bones.items()}; self.boxes = {}
        for b in r.boxes:
            p, s, lo, g = r.bones[b['bone']]['p'], b['size'], b['lo'], b['g']; x0, y0, z0 = lo[0] - p[0] - g[0], -(lo[1] + s[1] - p[1]) - g[1], lo[2] - p[2] - g[2]; x1, y1, z1 = x0 + s[0] + 2 * g[0], y0 + s[1] + 2 * g[1], z0 + s[2] + 2 * g[2]
            self.boxes.setdefault(b['bone'], []).append(np.array([[x, y, z, 1] for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]).T)
        self.feet = [n for n in r.bones if re.search(feet, n)]; self.whole = {}

    def below(self, root):
        """a bone and all that hangs on it"""
        if root not in self.whole:
            out = []
            for n in self.r.bones:
                q = n
                while q and q != root: q = self.up[q]
                if q and n in self.boxes: out.append(n)
            self.whole[root] = out
        return self.whole[root]

    def low(self, mats, roots):
        """height of the lowest corner over the floor, in units of the model"""
        return min((-(mats[n] @ c)[1].max() for f in roots for n in self.below(f) for c in self.boxes[n]), default=0.0)


def bend(r, p, limb, a, flat):
    """bends a limb and lays its foot flat, by as much as it is near the floor: gives the pose, and how much each joint was turned"""
    q = {k: dict(v) for k, v in p.items()}; u, l, f, s = limb; turns = [s * a, -2 * s * a, s * a]
    for bone, w in zip((u, l, f), turns): x = list(q.setdefault(bone, {}).get('r', [0, 0, 0])); x[0] += w; q[bone]['r'] = x
    m = r._matrices(q)[f]; tilt = -math.degrees(math.atan2(-m[1, 2], m[2, 2])) * flat; q[f]['r'][0] += tilt; turns[2] += tilt
    return q, turns


def calm(v, loop, most=18.0):
    """no joint may turn by more than so many degrees from one frame to the next because of what is mended here: where it does, it begins a little earlier and ends a little later"""
    for _ in range(12):
        d = np.abs(np.diff(v, axis=0)).max(1); fast = np.where(d > most)[0]
        if not len(fast): break
        near = np.zeros(len(v), bool)
        for k in fast: near[max(0, k - 2):k + 4] = True
        a = np.vstack([v[-2] if loop else v[0], v[:-1]]); b = np.vstack([v[1:], v[1] if loop else v[-1]]); v = np.where(near[:, None], (a + 2 * v + b) / 4, v)
        if loop: v[-1] = v[0]
    return v


def plant(r):
    spec = SPEC.get(r.name)
    if not spec: return r
    r.settle(); body = Body(r, spec['feet']); drop = spec.get('drop', 0.0)
    for name, anim in r.anims.items():
        if name in spec['free']: continue
        n = max(4, math.ceil(anim['len'] / 2)); times = [anim['len'] * i / n for i in range(n + 1)]; bends = {l[0]: [] for l in spec['limbs']}; lift = []; last = {}
        for t in times:
            p = pose(r, name, t); root = p.setdefault('root', {}); root['p'] = list(np.array(root.get('p', [0, 0, 0])) - (0, drop, 0)); mats = r._matrices(p)
            for l in spec['limbs']:
                flat = min(1.0, max(0.0, (4 - body.low(mats, [l[2]])) / 3)); best = None
                if name in spec.get('lie', ()) and l[3] > 0 and anim['len'] * 0.12 < t < anim['len'] * 0.85:
                    # once everything is tried, then only what is close to the frame before
                    tries = []; near = last.get(l[0])
                    for up in ([near[0] + k for k in (-6, -2, 0, 2, 6)] if near else range(-40, 81, 20)):
                        for a in ([near[1] + k for k in (-6, -2, 0, 2, 6)] if near else range(-60, 71, 10)):
                            q, turns = bend(r, p, (*l[:3], 1), a, 1.0); q[l[0]]['r'][0] += up; m = r._matrices(q); q[l[2]]['r'][0] += math.degrees(math.atan2(-m[l[2]][1, 2], m[l[2]][2, 2])) * -1; m = r._matrices(q); h = body.low(m, [l[1]]); hand = body.low(m, [l[2]])
                            tries.append((max(0, -h) * 4 + abs(hand) + 0.02 * abs(up) + 0.01 * abs(a), (up, a), q, [q[b]['r'][0] - p.get(b, {}).get('r', [0])[0] for b in l[:3]]))
                    best = min(tries, key=lambda x: x[0]); p = best[2]; mats = r._matrices(p); bends[l[0]].append(best[3]); last[l[0]] = best[1]; continue
                for a in np.arange(0, 80, 2.5):
                    q, turns = bend(r, p, l, a, flat); h = body.low(r._matrices(q), [l[1]])
                    if best is None or h > best[0]: best = (h, a, q, turns)
                    if h >= -0.12: break
                if best[0] >= -0.12 and best[1] > 0:
                    lo_, hi_ = best[1] - 2.5, best[1]
                    for _ in range(4):
                        mid = (lo_ + hi_) / 2; q, turns = bend(r, p, l, mid, flat); h = body.low(r._matrices(q), [l[1]])
                        if h >= -0.12: hi_ = mid; best = (h, mid, q, turns)
                        else: lo_ = mid
                p = best[2]; mats = r._matrices(p); bends[l[0]].append(best[3])
        for l in spec['limbs']:
            v = calm(np.array(bends[l[0]], float), anim['loop'])
            if max(abs(x) for q in v for x in q) < 0.2: continue
            for k, bone in enumerate(l[:3]):
                ch = anim['bones'].setdefault(bone, {}); fr = ch.get('r', [[0.0, 0, 0, 0, 'l']]); ch['r'] = [[t, *(np.array(channel(fr, t, anim['loop'])) + (q[k], 0, 0)), 'l'] for t, q in zip(times, v)]
        # and now that the limbs are where they should be, the height of the body, tick by tick
        ticks = [anim['len'] * i / math.ceil(anim['len']) for i in range(math.ceil(anim['len']) + 1)]
        for t in ticks:
            p = pose(r, name, t); root = p.setdefault('root', {}); root['p'] = list(np.array(root.get('p', [0, 0, 0])) - (0, drop, 0)); h = body.low(r._matrices(p), body.feet); lift.append((-h if h < 0 else -h * spec['walk'] if name in STAND else 0.0) - drop)
        if max(map(abs, lift)) > 0.05:
            ch = anim['bones'].setdefault('root', {}); fr = ch.get('p', [[0.0, 0, 0, 0, 'l']]); ch['p'] = [[t, *(np.array(channel(fr, t, anim['loop'])) + (0, y, 0)), 'l'] for t, y in zip(ticks, lift)]
    return r
