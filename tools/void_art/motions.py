"""How The Void moves. It leans on its hands like something that is too heavy for itself, and when it strikes it throws all of that behind one of them. Where a hand is, is said in blocks (see limbs.py): the
game asks the same bones where they are, so what one sees is what strikes. Times are ticks; the numbers in the comments are those of VoidFight. python3 motions.py <folder> [move ...]"""
import math
import numpy as np
from limbs import Limbs, Line, model, swing, unit

FINGERS = range(5)
# how it stands: bent forward, both hands on the floor
STAND = dict(body=(17, 0, 0), chest=(7, 0, 0), neck=(-9, 0, 0), head=(-6, 0, 0))
HAND = (5.6, 0.75, 4.6)
FLAT = (0.15, -0.22, 1.0)  # fingers of a hand that lies on the floor: outward, up, forward
P = lambda *q: q


def turn(p, a):
    """a point beside the creature, turned around its middle; towards its own side"""
    s, c = math.sin(math.radians(a)), math.cos(math.radians(a)); return (p[0] * c + p[2] * s, p[1], p[2] * c - p[0] * s)


class Moves:
    def __init__(self, r, stand=STAND, hand=HAND, flat=FLAT): self.r = r; self.l = Limbs(r); self.stand, self.hand, self.flat = stand, hand, flat

    def act(self, name, L, body, right=None, left=None, grip=None, extra=None, loop=False, hold=False, step=2.0, fine=(), legs=None, skirt=0.22, poles=None, stretch=None, raw=None):
        """body: what the trunk does, on top of how it stands. right, left: (t, (outward, up, forward), ease[, fingers]) of the two hands. fine: spans of time in which every tick counts"""
        r, l = self.r, self.l; HAND, FLAT, STAND = self.hand, self.flat, self.stand; T = sorted({0.0, float(L), *np.arange(0, L, step), *(float(t) for a, b in fine for t in np.arange(a, b + 0.1, 1.0))}); ends = L if loop else None; tracks = {}
        lines = {k: Line([(t, np.array(v, float), *e) for t, v, *e in q], ends) for k, q in body.items()}
        def put(b, ch, t, v): tracks.setdefault(b, {}).setdefault(ch, []).append([round(t, 2), *(float(a) for a in v), 'c' if loop else 'l'])
        hands = {'r': (right or [(0, HAND)], -1), 'l': (left or [(0, HAND)], 1)}; where = {}; grips = {n: Line((grip or {}).get(n, [(0, (0.1,))]), ends) for n in 'rl'}
        for n, (keys, sd) in hands.items():
            full = []; f = FLAT
            for t, p, *rest in keys:
                e = rest[0] if rest else 's'; f = rest[1] if len(rest) > 1 else f; full.append((t, (*p, *f), e))
            where[n] = Line(full, ends)
        before = {n: {} for n in 'rl'}
        for t in T:
            pose = {}
            for b in ('root', 'body', 'chest', 'neck', 'head'):
                v = np.array(STAND.get(b, (0, 0, 0)), float)
                if b in lines: v = v + lines[b].at(t)
                pose[b] = {'r': v}
                if b + '.p' in lines: pose[b]['p'] = lines[b + '.p'].at(t); put(b, 'p', t, pose[b]['p'])
                if b != 'root' or b in lines: put(b, 'r', t, v)
            # the cloth follows a little, and sinks where it would rise
            b = pose['body']['r'] - np.array(STAND['body']); put('skirt', 'r', t, (b[0] * skirt, b[1] * 0.7, b[2] * skirt)); mv = pose['body'].get('p', (0, 0, 0)); put('skirt', 'p', t, (mv[0] * 0.5, -abs(b[0] * skirt) * 0.16, mv[2] * 0.5))
            R, at = l.chain('chest', pose)
            for n, (_, sd) in hands.items():
                v = where[n].at(t); goal = model(v[:3], sd); f = np.array([sd * v[3], -v[4], -v[5]]); shoulder = at + R @ np.array([sd * 18.0, -24, -2])
                # the elbow points outward and back, and up when the hand is low
                pole = np.array([sd * 1.0, -0.35, 0.75]) if not poles else np.array([sd * poles[n][0], -poles[n][1], -poles[n][2]]); back = np.array([0, -1.0, 0]) if abs(f[1]) < 0.9 * np.linalg.norm(f) else np.array([0, 0, -1.0 if f[1] > 0 else 1.0])
                out, _ = l.reach((f'{n}_arm', f'{n}_fore', f'{n}_hand'), pose, goal, f, back, pole, before[n], n in (stretch or ''))
                for k, q in out.items(): put(k, 'r', t, q)
                k = l.longer
                if n in (stretch or ''): thin = k ** -0.25; put(f'{n}_fore', 's', t, (thin, k, thin)); put(f'{n}_hand', 's', t, (1 / thin, 1 / k, 1 / thin))
                g = float(grips[n].at(t)[0])
                # a hand that lies there is a claw: knuckles up, nails down
                for i in FINGERS: put(f'{n}_f{i}', 'r', t, (16 - g * 74 + 3 * math.sin(i * 1.7), 0, (i - 2) * -6 * (1 - min(1, abs(g))))); put(f'{n}_g{i}', 'r', t, (-62 - g * 40, 0, 0))
        if extra:
            for k, q in extra.items():
                b, ch = (k.split('.') + ['r'])[:2]; line = Line([(t, np.array(v if isinstance(v, tuple) else (v,) * 3, float), *e) for t, v, *e in q], ends)
                for t in T: put(b, ch, t, line.at(t))
        if legs:
            for b, q in legs.items():
                line = Line([(t, np.array(v, float), *e) for t, v, *e in q], ends)
                for t in T: put(b, 'r', t, line.at(t))
        for k, q in (raw or {}).items(): b, ch = k.split('.'); tracks.setdefault(b, {})[ch] = [[float(t), *map(float, v), e] for t, v, e in q]
        r.anims[name] = dict(len=L, loop=loop, hold=hold, bones={b: ch for b, ch in tracks.items() if b in r.bones})

    def mirror(self, name, new):
        """the same with the other hand"""
        a = self.r.anims[name]; out = {}
        def other(b):
            if b[:2] not in ('r_', 'l_'): return b
            b = ('l_' if b[0] == 'r' else 'r_') + b[2:]; return b[:-1] + str(4 - int(b[-1])) if b[2] in 'fg' and b[3:].isdigit() else b
        for b, ch in a['bones'].items(): out[other(b)] = {c: [[f[0], *((f[1], -f[2], -f[3]) if c == 'r' else (-f[1], f[2], f[3]) if c == 'p' else f[1:4]), f[4]] for f in q] for c, q in ch.items()}
        self.r.anims[new] = {**a, 'bones': out}


def fewer(a):
    """keys on a straight line between two others say nothing"""
    for b, ch in a['bones'].items():
        for c, q in ch.items():
            if len(q) < 3 or any(k[4] != 'l' for k in q[1:]): continue
            most = 0.35 if c == 'r' else 0.05 if c == 'p' else 0.006; keep = [q[0]]; i = 0
            while i < len(q) - 1:
                j = i + 1
                while j + 1 < len(q) and q[j + 1][0] > q[i][0]:
                    k = j + 1; w = q[k][0] - q[i][0]
                    if q[k][0] <= q[j][0] or any(abs(q[i][v] + (q[k][v] - q[i][v]) * (q[n][0] - q[i][0]) / w - q[n][v]) > most for n in range(i + 1, k) for v in (1, 2, 3)): break
                    j = k
                keep.append(q[j]); i = j
            ch[c] = keep


def lean(L, amp, phase=0.0, base=(0, 0, 0), m=1, n=12):
    """a slow wave, for loops"""
    return [(L * i / n, tuple(base[k] + amp[k] * math.sin(math.tau * (m * i / n + phase + 0.21 * k)) for k in range(3)), 'c') for i in range(n + 1)]


def spider(L, *q, late=2.5):
    """the four thin limbs: every key is (t, how far they unfold 0..1, how far they strike down 0..1, ease)"""
    d = {}
    for n, sd in (('r', -1), ('l', 1)):
        for k in (0, 1):
            w = k * late + (n == 'l') * late * 0.5
            d[f'{n}_b{k}'] = [(0, (0, 0, 0))] + [(min(L, t + w), (-34 * u + 66 * s, sd * (10 * u - 14 * s), sd * (-26 * u + 46 * s)), *e) for t, u, s, *e in q] + [(L, (0, 0, 0))]
            d[f'{n}_c{k}'] = [(0, (0, 0, 0))] + [(min(L, t + w), (-16 * u + 14 * s, 0, sd * (46 * u - 62 * s)), *e) for t, u, s, *e in q] + [(L, (0, 0, 0))]
            d[f'{n}_d{k}'] = [(0, (0, 0, 0))] + [(min(L, t + w + 1), (20 * u - 26 * s, 0, 0), *e) for t, u, s, *e in q] + [(L, (0, 0, 0))]
    return d


def give(r):
    from body import SHREDS
    m = Moves(r); standing(r, m); blows(r, m, HAND, FLAT); skin(r, m); hung(r, SHREDS)


def standing(r, m):
    Z = (0, 0, 0); home = lambda t, e='s': (t, HAND, e, FLAT)
    # ---- standing: the hands stay where they are, everything else breathes over them. Now and then a finger lifts
    L = 120
    m.act('idle', L, dict(body=lean(L, (2.6, 2.2, 2.0)), chest=lean(L, (2.0, 2.4, 1.4), 0.12), neck=lean(L, (3, 7, 3), 0.3), head=lean(L, (4, 6, 7), 0.45), **{'body.p': lean(L, (0.5, 0.9, 0.6), 0.1)}), loop=True, step=6, legs={
        f'{n}_{b}{k}': lean(L, (4, 5, 4) if b == 'b' else (3, 0, 6) if b == 'c' else (8, 0, 5), 0.2 + 0.3 * k + (n == 'l') * 0.15) for n in 'rl' for k in (0, 1) for b in 'bcd'})
    # ---- walking: it drags itself. A hand that lies on the floor goes back as fast as the creature goes forward: 5 blocks in half a round of 72, see TheVoid.stride
    L = 72; half = L / 2
    def pull(late):
        q = []
        for t, p, e in ((0, (5.2, 0.7, 8.2), 'l'), (half, (6.0, 0.7, 3.2), 'l'), (half + 8, (7.0, 3.0, 3.6), 'o'), (half + 22, (6.8, 4.2, 7.8), 'l'), (L - 4, (5.2, 1.4, 9.0), 'l'), (L, (5.2, 0.7, 8.2), 'i')): q.append((t, p, e))
        line = Line(q, L); return [(t, tuple(line.at(t + late)), 'l') for t in np.arange(0, L + 0.1, 3)]
    m.act('walk', L, dict(body=lean(L, (5, 7, 6), 0.0, (6, 0, 0)), chest=lean(L, (4, 9, 5), 0.06, (3, 0, 0)), neck=lean(L, (5, 6, 5), 0.3, (-6, 0, 0), 1), head=lean(L, (4, 5, 6), 0.4), **{'body.p': lean(L, (1.4, 1.5, 0.8), 0.1, m=2, n=16)}), pull(0), pull(half), loop=True, step=3, legs={
        f'{n}_{b}{k}': lean(L, (12, 6, 9) if b == 'b' else (8, 0, 14) if b == 'c' else (12, 0, 0), 0.2 + 0.5 * k + (n == 'l') * 0.25) for n in 'rl' for k in (0, 1) for b in 'bcd'})



def blows(r, m, HAND, FLAT):
    """what both of its bodies can do. A hand in the air: fingers spread, the back of it to where it comes from"""
    Z = (0, 0, 0); home = lambda t, e='s': (t, HAND, e, FLAT)
    FAN = (0.5, -0.35, 0.8)
    def wind(t, a, d=9.5, h=8.0, e='o', f=(0.8, 0.5, -0.3)): s = math.radians(a); return (t, (math.sin(s) * d, h, math.cos(s) * d), e, f)
    def cut(t0, t1, frm=112, to=-62, low=0.9, far=12.6, near=10.5): q = swing(t0, t1, frm, to, near, far, 5.0, 1.6, low, 's', 8); return [(t, p, e, (0.25, -0.18, 1.0)) for t, p, e in q]
    # right, left, and both from above: 18 to 24, 34 to 40, 58
    m.act('combo', 88, dict(
        body=[(0, Z), (10, (-10, 26, -6), 'o'), (16, (-6, 34, -8)), (23, (30, -30, 6), 'q'), (28, (28, -36, 6), 'o'), (33, (24, -38, 6)), (40, (32, 28, -6), 'q'), (45, (26, 34, -5), 'o'), (52, (-24, 4, 0), 'o'), (55, (-27, 0, 0)), (59, (40, 0, 0), 'i'), (64, (36, 0, 0), 'o'), (74, (30, 0, 0)), (88, Z)],
        chest=[(0, Z), (10, (-4, 18, 0), 'o'), (16, (-2, 24, 0)), (23, (10, -22, 0), 'q'), (33, (8, -24, 0)), (40, (10, 22, 0), 'q'), (45, (8, 24, 0)), (54, (-14, 0, 0), 'o'), (59, (18, 0, 0), 'i'), (74, (14, 0, 0)), (88, Z)],
        neck=[(0, Z), (12, (-4, -36, 0), 'o'), (23, (-24, 34, 0)), (33, (-22, 40, 0)), (40, (-24, -34, 0)), (46, (-20, -36, 0)), (54, (-22, 0, 0)), (59, (-34, 0, 0)), (74, (-30, 0, 0)), (88, Z)],
        head=[(0, Z), (14, (-6, -10, 14)), (23, (4, 8, -12)), (40, (4, -8, 12)), (54, (-16, 0, 0)), (59, (10, 0, 0)), (74, (6, 0, 0)), (88, Z)], **{'body.p': [(0, Z), (14, (0, 2, 3), 'o'), (23, (0, -3, -4), 'q'), (40, (0, -3, -4)), (54, (0, 6, 5), 'o'), (59, (0, -5, -5), 'i'), (74, (0, -4, -4)), (88, Z)]}),
        right=[(0, HAND, 's', FLAT), (5, (8.5, 4.5, 2.0), 'q'), wind(13, 118, 10.5, 6.6), wind(17, 114, 10.8, 6.0), *cut(17, 25), (32, (3.0, 1.2, 9.5), 's', FAN), (40, (6.5, 3.2, 6.0)), (47, (6.4, 9.0, 2.6), 'o', (0.2, 0.9, 0.2)), (54, (4.2, 15.6, 0.4), 'o', (0, 1, -0.4)), (56, (3.8, 15.9, 0.6), 's', (0, 1, -0.2)), (59, (2.2, 0.8, 11.6), 'q', (0, -0.3, 1)), (74, (2.4, 0.7, 11.2), 's', (0, -0.3, 1)), home(88)],
        left=[(0, HAND, 's', FLAT), (18, (6.4, 0.75, 4.0)), (24, (8.6, 4.2, 1.6), 'q'), wind(30, 118, 10.5, 6.4), wind(33, 114, 10.8, 6.0), *cut(33, 41), (46, (3.4, 4.0, 8.4), 's', FAN), (54, (4.2, 15.6, 0.4), 'o', (0, 1, -0.4)), (56, (3.8, 15.9, 0.6), 's', (0, 1, -0.2)), (59, (2.2, 0.8, 11.6), 'q', (0, -0.3, 1)), (74, (2.4, 0.7, 11.2), 's', (0, -0.3, 1)), home(88)],
        grip=dict(r=[(0, (0.1,)), (12, (-0.25,)), (26, (0.15,)), (54, (0.75,)), (59, (0.3,)), (88, (0.1,))], l=[(0, (0.1,)), (18, (0.15,)), (29, (-0.25,)), (42, (0.15,)), (54, (0.75,)), (59, (0.3,)), (88, (0.1,))]), fine=((15, 26), (31, 42), (54, 62)))

    m.mirror('combo', 'combo2')

    def ribs(*q): return {'r_ribs': [(t, (0, a, 0), *e) for t, a, *e in q], 'l_ribs': [(t, (0, -a, 0), *e) for t, a, *e in q]}
    def planted(L, w=6.4, z=5.0): return [(0, HAND, 's', FLAT), (8, (w, 0.75, z)), (L - 12, (w, 0.75, z)), home(L)]
    def both(q): return dict(right=q, left=q)
    # ---- its teeth: 17 and 31, for who stands before it
    L = 52
    m.act('bite', L, dict(
        body=[(0, Z), (10, (-16, 0, 5), 'o'), (14, (-18, 0, 7)), (18, (36, 0, 0), 'i'), (21, (34, 0, -2)), (26, (6, 0, -7), 'o'), (28, (4, 0, -8)), (32, (38, 0, 0), 'i'), (36, (36, 0, 0)), (L, Z)],
        chest=[(0, Z), (12, (-10, 0, 0), 'o'), (18, (22, 0, 0), 'i'), (27, (0, 0, 0)), (32, (24, 0, 0), 'i'), (36, (22, 0, 0)), (L, Z)],
        neck=[(0, Z), (12, (-34, 0, 0), 'o'), (18, (14, 0, 0), 'i'), (27, (-26, 0, 0), 'o'), (32, (16, 0, 0), 'i'), (36, (12, 0, 0)), (L, Z)],
        head=[(0, Z), (12, (-14, 0, 12), 'o'), (18, (-22, 0, -6), 'i'), (27, (-14, 0, -14), 'o'), (32, (-20, 0, 8), 'i'), (36, (-16, 0, 6)), (L, Z)], **{'body.p': [(0, Z), (13, (0, 2, 5), 'o'), (18, (0, -7, -8), 'i'), (27, (0, 0, 0), 'o'), (32, (0, -8, -9), 'i'), (36, (0, -7, -8)), (L, Z)]}),
        **both(planted(L, 6.8, 5.6)), extra={'head.s': [(0, 1), (13, 1.3, 'o'), (17, 1.42), (18, 0.92, 'l'), (22, 1.0), (28, 1.36, 'o'), (31, 1.45), (32, 0.92, 'l'), (38, 1.0), (L, 1)]}, legs=spider(L, (12, 0.8, 0, 'o'), (19, 0, 0.25, 'i'), (27, 0.7, 0), (33, 0, 0.25, 'i'), (40, 0, 0.1)), fine=((12, 34),))
    # ---- all the way around, for who is behind it: hands pass from 18 to 32, and in the other direction from 42 to 56
    def spin(name, L, raw, ends):
        out = (10.8, 1.1, 1.0); fan = (1, -0.1, 0.3); q = [(0, HAND, 's', FLAT), (7, (6.5, 3.0, 3.0), 'o'), (15, (6.0, 2.2, 6.0), 's', (0.2, -0.1, 1)), (20, out, 'q', fan), (ends, out, 's', fan), (ends + 8, (8.4, 0.8, 4.0), 's', FLAT), home(L)]
        m.act(name, L, dict(body=[(0, Z), (15, (16, -20, 0), 'o'), (20, (6, 0, 0), 'q'), (ends, (4, 0, 0)), (ends + 7, (20, 0, 0), 'o'), (L, Z)], chest=[(0, Z), (15, (14, -16, 0), 'o'), (20, (-4, 6, 0), 'q'), (ends, (-4, 4, 0)), (ends + 7, (12, 0, 0), 'o'), (L, Z)],
            neck=[(0, Z), (15, (10, 24, 0), 'o'), (20, (-22, 0, 0), 'q'), (ends, (-20, 0, 0)), (ends + 8, (-14, 0, 0)), (L, Z)], **{'body.p': [(0, Z), (15, (0, -8, 0), 'o'), (20, (0, 1, 0), 'q'), (ends, (0, 1, 0)), (ends + 7, (0, -6, 0), 'o'), (L, Z)]}), **both(q), raw={'root.r': raw}, fine=((14, ends + 2),),
            legs=spider(L, (15, 0.2, 0.3), (21, 1.3, 0, 'o'), (ends, 1.2, 0), (ends + 8, 0, 0.3)), grip=dict(r=[(0, (0.1,)), (15, (0.6,)), (20, (-0.2,)), (ends, (-0.2,)), (L, (0.1,))], l=[(0, (0.1,)), (15, (0.6,)), (20, (-0.2,)), (ends, (-0.2,)), (L, (0.1,))]))
    turnaround = [(0, Z, 's'), (12, (0, -26, 0), 's'), (17, (0, -30, 0), 's'), (33, (0, 360, 0), 's'), (33, Z, 'l')]
    spin('whirl', 58, turnaround + [(58, Z, 'l')], 33); spin('whirl2', 82, turnaround + [(38, (0, 14, 0), 'o'), (42, (0, 16, 0), 's'), (57, (0, -360, 0), 's'), (57, Z, 'l'), (82, Z, 'l')], 57)
    # ---- three fists, one after the other, and a step with each: 20, 34, 48
    L = 72; up_ = lambda t: (t, (6.6, 14.4, 0.2), 'o', (0.1, 1, -0.5)); fist = lambda t: (t, (2.6, 0.9, 10.2), 'i', (0, -0.6, 1)); rest_ = lambda t: (t, (3.4, 0.9, 7.6), 's', (0, -0.5, 1))
    def heave(a, sd): return [(a - 6, (-14, sd * 16, sd * -7), 'o'), (a - 3, (-16, sd * 18, sd * -8)), (a, (28, sd * -14, sd * 5), 'i')]
    m.act('pound', L, dict(body=[(0, Z), *heave(20, 1), *heave(34, -1), *heave(48, 1), (54, (26, -10, 0)), (L, Z)], chest=[(0, Z), (14, (-8, 12, 0), 'o'), (20, (14, -12, 0), 'i'), (28, (-6, -12, 0), 'o'), (34, (14, 12, 0), 'i'), (42, (-6, 12, 0), 'o'), (48, (16, -12, 0), 'i'), (54, (14, -8, 0)), (L, Z)],
        neck=[(0, Z), (15, (-14, -22, 0), 'o'), (20, (-28, 18, 0)), (29, (-14, 22, 0)), (34, (-28, -18, 0)), (43, (-14, -22, 0)), (48, (-28, 18, 0)), (56, (-24, 8, 0)), (L, Z)], **{'body.p': [(0, Z), (15, (0, 4, 3), 'o'), (20, (0, -4, -4), 'i'), (29, (0, 4, 1), 'o'), (34, (0, -4, -4), 'i'), (43, (0, 4, 1), 'o'), (48, (0, -5, -5), 'i'), (56, (0, -4, -4)), (L, Z)]}),
        right=[(0, HAND, 's', FLAT), (6, (8.0, 6.0, 2.6), 'q'), up_(14), (17, (6.4, 14.8, -0.2)), fist(20), rest_(28), (34, (3.6, 0.9, 6.4)), (38, (7.4, 7.0, 2.6), 'q'), up_(43), (45, (6.4, 14.8, -0.2)), fist(48), (57, (2.8, 0.9, 9.8)), home(L)],
        left=[(0, HAND, 's', FLAT), (20, (5.8, 0.75, 4.2)), (24, (7.6, 7.0, 2.6), 'q'), up_(29), (31, (6.4, 14.8, -0.2)), fist(34), rest_(42), (57, (4.4, 0.75, 6.2), 's', FLAT), home(L)],
        grip=dict(r=[(0, (0.1,)), (12, (1.0,)), (57, (1.0,)), (L, (0.1,))], l=[(0, (0.1,)), (20, (0.2,)), (27, (1.0,)), (46, (1.0,)), (57, (0.1,))]), legs=spider(L, (14, 0.9, 0, 'o'), (21, 0, 0.3, 'i'), (29, 0.8, 0, 'o'), (35, 0, 0.3, 'i'), (43, 0.8, 0, 'o'), (49, 0, 0.4, 'i'), (58, 0, 0.1)), fine=((13, 22), (28, 36), (42, 50)))
    # ---- throws itself across the floor: from 22 to 36
    L = 66
    m.act('lunge', L, dict(body=[(0, Z), (14, (26, 0, 0), 'o'), (21, (32, 0, 0)), (27, (44, 0, 0), 'o'), (31, (18, 0, 0), 's'), (36, (42, 0, 0), 'i'), (44, (38, 0, 0)), (L, Z)], chest=[(0, Z), (18, (6, 0, 0)), (26, (14, 0, 0), 'o'), (31, (-10, 0, 0)), (36, (20, 0, 0), 'i'), (44, (18, 0, 0)), (L, Z)],
        neck=[(0, Z), (14, (-30, 0, 0), 'o'), (21, (-36, 0, 0)), (31, (-30, 0, 0)), (36, (-40, 0, 0)), (46, (-34, 0, 0)), (L, Z)], head=[(0, Z), (16, (-10, 0, 10)), (20, (-10, 0, -10)), (30, (-14, 0, 0)), (46, (-6, 0, 0)), (L, Z)], **{'body.p': [(0, Z), (14, (0, -6, 12), 'o'), (21, (0, -8, 17)), (26, (0, -6, -10), 'o'), (31, (0, 3, -8)), (36, (0, -7, -9), 'i'), (44, (0, -6, -7)), (L, Z)]}),
        **both([(0, HAND, 's', FLAT), (6, (6.4, 2.6, 6.6), 'o'), (12, (5.2, 0.7, 9.0), 'i', (0.1, -0.5, 1)), (21, (5.0, 0.6, 9.4)), (26, (7.4, 1.4, 1.4), 'o', FAN), (30, (6.2, 8.4, 5.6), 's', (0, 0.5, 1)), (32, (4.6, 9.4, 8.6), 's', (0, 0.1, 1)), (36, (3.0, 0.8, 12.2), 'q', (0, -0.3, 1)), (46, (3.6, 0.8, 11.2), 's', (0, -0.3, 1)), home(L)]),
        grip={n: [(0, (0.1,)), (13, (0.7,)), (24, (0.7,)), (31, (-0.3,)), (36, (0.5,)), (50, (0.3,)), (L, (0.1,))] for n in 'rl'}, legs=spider(L, (16, 1.1, 0, 'o'), (22, 1.2, 0), (28, 0.2, 0.5, 'o'), (32, 0.9, 0), (37, 0, 0.7, 'i'), (48, 0, 0.3)), fine=((20, 38),), skirt=0.5)
    # ---- one arm becomes longer than any arm: 18, and back until 36
    L = 58
    m.act('grasp', L, dict(body=[(0, Z), (11, (-4, 34, -5), 'o'), (15, (-4, 40, -6)), (19, (24, -34, 6), 'i'), (24, (24, -36, 6)), (35, (2, 14, -4), 's'), (42, (4, 10, -2)), (L, Z)], chest=[(0, Z), (15, (0, 20, 0), 'o'), (19, (8, -22, 0), 'i'), (24, (8, -22, 0)), (36, (-2, 10, 0), 's'), (L, Z)], neck=[(0, Z), (14, (-12, -44, 0), 'o'), (19, (-20, 44, 0), 'i'), (25, (-20, 46, 0)), (36, (-10, -16, 0), 's'), (L, Z)],
        head=[(0, Z), (15, (0, -12, 16)), (20, (0, 10, 4)), (35, (0, -6, -8)), (L, Z)]), right=[(0, HAND, 's', FLAT), (6, (8.6, 4.0, 1.0), 'q'), (13, (8.4, 5.6, -5.4), 'o', (0.3, 0.2, 1)), (15, (8.4, 5.6, -5.8)), (19, (0.6, 1.5, 26.5), 'q', (0, 0, 1)), (24, (0.4, 1.4, 27.0), 's', (0, 0, 1)), (34, (3.0, 2.0, 9.6), 's', (0, 0, 1)), (42, (5.0, 2.2, 6.4), 's', FAN), home(L)], left=planted(L, 6.6, 3.6),
        stretch='r', grip=dict(r=[(0, (0.1,)), (13, (-0.3,)), (20, (-0.3,)), (24, (0.9,)), (38, (0.9,)), (46, (0.1,))]), legs=spider(L, (14, 0.8, 0, 'o'), (20, 0.2, 0.2), (40, 0.2, 0)), fine=((12, 38),))
    # ---- throws what it wears around its head: 20, 32, 44, 56
    L = 74; back_ = lambda t: (t, (7.6, 12.6, -2.6), 'o', (0, 0.8, -0.7)); fling = lambda t: (t, (1.6, 6.2, 11.6), 'q', (0, -0.1, 1)); down = lambda t: (t, (4.0, 2.4, 7.4), 's', FAN)
    def cast(a, sd): return [(a - 6, (-12, sd * 24, sd * -6), 'o'), (a - 3, (-13, sd * 27, sd * -6)), (a + 1, (20, sd * -20, sd * 4), 'i')]
    m.act('volley', L, dict(body=[(0, Z), *cast(20, 1), *cast(32, -1), *cast(44, 1), *cast(56, -1), (L, Z)], neck=[(0, Z), (15, (-16, -26, 0), 'o'), (21, (-24, 22, 0)), (27, (-16, 26, 0)), (33, (-24, -22, 0)), (39, (-16, -26, 0)), (45, (-24, 22, 0)), (51, (-16, 26, 0)), (57, (-24, -22, 0)), (L, Z)], chest=[(0, Z), (15, (-6, 10, 0)), (21, (10, -12, 0)), (27, (-6, -10, 0)), (33, (10, 12, 0)), (39, (-6, 10, 0)), (45, (10, -12, 0)), (51, (-6, -10, 0)), (57, (10, 12, 0)), (L, Z)]),
        right=[(0, HAND, 's', FLAT), (7, (8.6, 6.6, 2.2), 'q'), back_(15), (17, (7.6, 12.8, -3.0)), fling(21), down(28), (32, (7.2, 5.4, 4.0)), back_(39), (41, (7.6, 12.8, -3.0)), fling(45), down(54), home(L)], left=[(0, HAND, 's', FLAT), (16, (6.0, 1.6, 4.4)), (20, (8.4, 6.0, 2.4)), back_(27), (29, (7.6, 12.8, -3.0)), fling(33), down(40), (44, (7.2, 5.4, 4.0)), back_(51), (53, (7.6, 12.8, -3.0)), fling(57), down(64), home(L)],
        grip={n: [(0, (0.1,)), *((t, v) for a in q for t, v in ((a - 5, (0.8,)), (a - 1, (0.8,)), (a + 1, (-0.3,)))), (L, (0.1,))] for n, q in (('r', (20, 44)), ('l', (32, 56)))}, raw={'halo.r': [(0, Z, 's'), (16, (0, 200, 0), 'q'), (58, (0, 1180, 0), 'l'), (L, (0, 1440, 0), 'o')], 'halo.s': [(0, (1, 1, 1), 's'), (14, (1.25, 1.25, 1.25), 's'), (56, (0.7, 0.7, 0.7), 'l'), (L, (1, 1, 1), 's')]}, fine=((14, 22), (26, 34), (38, 46), (50, 58)))
    # ---- it looks: 26 to 92, and what it looks at burns
    L = 108; quake = [(t, (24 + (t // 6 % 2) * 1.6, 0, ((t // 6) % 2 * 2 - 1) * 1.3), 's') for t in range(30, 92, 6)]
    m.act('stare', L, dict(body=[(0, Z), (16, (-14, 0, 0), 'o'), (22, (-16, 0, 0)), (27, (24, 0, 0), 'i'), *quake, (94, (22, 0, 0)), (L, Z)], chest=[(0, Z), (20, (-8, 0, 0)), (27, (10, 0, 0), 'i'), (94, (8, 0, 0)), (L, Z)], neck=[(0, Z), (18, (-38, 0, 0), 'o'), (22, (-40, 0, 0)), (27, (-16, 0, 0), 'i'), (94, (-14, 0, 0)), (L, Z)], head=[(0, Z), (18, (-20, 0, 14), 'o'), (22, (-22, 0, 16)), (27, (-4, 0, 0), 'i'), *((t, (-4, 0, ((t // 9) % 2 * 2 - 1) * 5)) for t in range(36, 92, 9)), (94, (-4, 0, 0)), (L, Z)],
        **{'body.p': [(0, Z), (20, (0, 4, 5), 'o'), (27, (0, -5, -4), 'i'), (94, (0, -5, -4)), (L, Z)]}), **both(planted(L, 7.4, 6.2)), extra={'head.s': [(0, 1), (22, 1.1), (27, 1.34, 'i'), *((t, 1.3 + 0.07 * ((t // 6) % 2)) for t in range(33, 92, 6)), (96, 1.1), (L, 1)]}, legs=spider(L, (20, 1.0, 0, 'o'), (28, 1.2, 0), (92, 1.2, 0)))
    # ---- the thin ones drum on the floor from 16 on, and it comes up under everybody
    L = 82; beat = [(10, 1.0, 0, 'o')]
    for a in range(16, 62, 14): beat += [(a, 1.0, 0, 's'), (a + 3, 0, 1.0, 'i'), (a + 7, 0, 0.9), (a + 11, 0.9, 0, 'o')]
    m.act('claws', L, dict(body=[(0, Z), (12, (-6, 0, 0), 'o'), (19, (22, 0, 0), 'i'), *((t, (22 + 4 * (i % 2), (-1) ** i * 5, (-1) ** i * 3)) for i, t in enumerate(range(26, 64, 7))), (68, (18, 0, 0)), (L, Z)], neck=[(0, Z), (12, (-20, 0, 0)), (19, (-14, 0, 0)), (64, (-16, 0, 0)), (L, Z)], head=[(0, Z), *((t, (-8, 0, (-1) ** i * 11)) for i, t in enumerate(range(18, 66, 8))), (L, Z)], **{'body.p': [(0, Z), (19, (0, -5, -3), 'i'), (64, (0, -5, -3)), (L, Z)]}), **both(planted(L, 7.0, 6.4)), legs=spider(L, *beat, late=4), fine=((14, 68),))
    # ---- opens the cage and lets out what is in it: 34
    L = 70
    m.act('shades', L, dict(body=[(0, Z), (18, (20, 0, 0)), (28, (24, 0, 0)), (34, (-26, 0, 0), 'o'), (54, (-22, 0, 0)), (L, Z)], chest=[(0, Z), (28, (14, 0, 0)), (34, (-14, 0, 0), 'o'), (54, (-12, 0, 0)), (L, Z)], neck=[(0, Z), (28, (24, 0, 0)), (34, (-26, 0, 0), 'o'), (54, (-22, 0, 0)), (L, Z)], head=[(0, Z), (34, (-10, 0, 0)), (42, (-10, 0, 14)), (50, (-10, 0, -14)), (L, Z)], **{'body.p': [(0, Z), (28, (0, -6, 0)), (34, (0, 5, 2), 'o'), (54, (0, 4, 2)), (L, Z)]}),
        **both([(0, HAND, 's', FLAT), (10, (6.4, 4.0, 5.0)), (20, (3.0, 6.0, 5.8), 's', (-0.8, 0.3, 0.4)), (28, (2.6, 6.2, 5.6)), (34, (10.0, 9.4, 1.6), 'o', (1, 0.4, 0.3)), (54, (9.6, 8.6, 2.0)), home(L)]), extra={**ribs((0, 0), (28, -12), (34, 58, 'o'), (54, 50), (L, 0)), 'worlds': [(0, Z), (28, (10, 0, 6)), (34, (-26, 0, -8), 'o'), (44, (14, 0, 8)), (54, (-8, 0, -4)), (L, Z)], 'core.s': [(0, 1), (28, 0.6), (34, 3.0, 'o'), (54, 2.6), (L, 1)]}, legs=spider(L, (28, 0, 0.3), (35, 1.4, 0, 'o'), (54, 1.2, 0)), fine=((27, 36),))
    # ---- under the floor and out again, somewhere else: what it holds on to is the last one sees of it
    m.act('sink', 20, {'root.p': [(0, Z), (5, (0, 5, 0), 'o'), (18, (0, -100, 0), 'i'), (20, (0, -100, 0))], 'body': [(0, Z), (5, (-12, 0, 0), 'o'), (18, (10, 0, 0))], 'neck': [(0, Z), (6, (-30, 0, 0)), (18, (-50, 0, 0))]}, **both([(0, HAND, 's', FLAT), (12, (4.4, 0.6, 5.0)), (16, (3.0, 0.2, 3.4)), (20, (2.4, -5, 1.4), 'i')]), hold=True, step=1)
    L = 62
    m.act('rise', L, {'root.p': [(0, (0, -95, 0)), (5, (0, -72, 0), 'o'), (12, (0, 9, 0), 'i'), (18, (0, 4, 0)), (24, Z)], 'body': [(0, (-6, 0, 0)), (12, (-24, 0, 0), 'o'), (24, (-28, 0, 0)), (30, (34, 0, 0), 'i'), (42, (30, 0, 0)), (L, Z)], 'chest': [(0, Z), (12, (-12, 0, 0)), (25, (-14, 0, 0)), (30, (18, 0, 0), 'i'), (42, (14, 0, 0)), (L, Z)], 'neck': [(0, (-46, 0, 0)), (14, (-30, 0, 0)), (25, (-26, 0, 0)), (30, (-34, 0, 0)), (42, (-30, 0, 0)), (L, Z)], 'body.p': [(0, Z), (25, (0, 5, 3)), (30, (0, -5, -5), 'i'), (42, (0, -4, -4)), (L, Z)]},
        **both([(0, (2.6, -4.0, 1.6), 's', (0, 1, 0.2)), (4, (4.2, 2.6, 3.4), 'o'), (7, (5.2, 0.7, 4.6), 'i', FLAT), (10, (5.4, 1.4, 4.0), 's', (0.4, -0.6, 0.6)), (15, (8.6, 15.0, 0.6), 'o', (0.5, 0.9, 0)), (24, (6.0, 16.0, -0.4), 's', (0, 1, -0.4)), (26, (5.4, 16.0, -0.4)), (30, (2.6, 0.8, 11.2), 'q', (0, -0.3, 1)), (42, (3.0, 0.8, 10.6)), home(L)]), grip={n: [(0, (-0.3,)), (7, (0.5,)), (15, (-0.4,)), (24, (0.8,)), (31, (0.4,)), (L, (0.1,))] for n in 'rl'}, extra={'head.s': [(0, 1.2), (12, 1.4), (26, 1.2), (31, 1.0), (L, 1)]}, legs=spider(L, (12, 1.4, 0, 'o'), (24, 1.2, 0), (31, 0, 0.8, 'i'), (44, 0, 0.3)), fine=((0, 32),))
    # ---- curls up, and bursts: 34
    L = 62
    m.act('phase', L, dict(body=[(0, Z), (14, (34, 0, 0)), (29, (40, 0, 0)), (34, (-32, 0, 0), 'o'), (50, (-26, 0, 0)), (L, Z)], chest=[(0, Z), (14, (18, 0, 0)), (29, (24, 0, 0)), (34, (-16, 0, 0), 'o'), (50, (-12, 0, 0)), (L, Z)], neck=[(0, Z), (14, (34, 0, 0)), (29, (40, 0, 0)), (34, (-38, 0, 0), 'o'), (50, (-34, 0, 0)), (L, Z)], head=[(0, Z), (30, (10, 0, 0)), (34, (-14, 0, 0)), (38, (-12, 0, 16)), (43, (-12, 0, -16)), (48, (-12, 0, 12)), (L, Z)], **{'body.p': [(0, Z), (14, (0, -9, 2)), (29, (0, -12, 2)), (34, (0, 7, 3), 'o'), (50, (0, 5, 3)), (L, Z)]}),
        **both([(0, HAND, 's', FLAT), (8, (5.0, 6.0, 6.4)), (15, (1.4, 6.4, 5.6), 's', (-0.7, 0.6, 0)), (29, (1.0, 6.0, 5.4)), (34, (10.4, 10.6, 0.6), 'o', (1, 0.5, 0)), (50, (10.0, 9.6, 1.0)), home(L)]), extra={**ribs((0, 0), (29, -16), (34, 52, 'o'), (50, 44), (L, 0)), 'head.s': [(0, 1), (29, 0.8), (34, 1.5, 'o'), (50, 1.4), (L, 1)], 'core.s': [(0, 1), (29, 0.3), (34, 3.4, 'o'), (50, 2.8), (L, 1)]}, legs=spider(L, (14, 0, 0.7), (29, 0, 0.9), (35, 1.5, 0, 'o'), (50, 1.3, 0)), grip={n: [(0, (0.1,)), (15, (0.8,)), (30, (1.0,)), (34, (-0.4,)), (50, (-0.3,)), (L, (0.1,))] for n in 'rl'}, fine=((28, 36),))
    # ---- screams: 18 to 60
    L = 74; shake = [(t, (-8, 0, (-1) ** i * 13)) for i, t in enumerate(range(22, 60, 5))]
    m.act('scream', L, dict(body=[(0, Z), (12, (22, 0, 0)), (18, (-20, 0, 0), 'o'), *((t, (-16 - 3 * (i % 2), (-1) ** i * 5, 0)) for i, t in enumerate(range(26, 60, 8))), (L, Z)], chest=[(0, Z), (12, (12, 0, 0)), (18, (-12, 0, 0), 'o'), (58, (-8, 0, 0)), (L, Z)], neck=[(0, Z), (12, (30, 0, 0)), (18, (-34, 0, 0), 'o'), (58, (-26, 0, 0)), (L, Z)], head=[(0, Z), *shake, (L, Z)], **{'body.p': [(0, Z), (12, (0, -6, 0)), (18, (0, 5, 3), 'o'), (58, (0, 3, 3)), (L, Z)]}),
        **both([(0, HAND, 's', FLAT), (6, (5.6, 3.0, 5.0)), (12, (3.4, 5.4, 6.0), 's', (-0.3, 0.4, 0.8)), (18, (9.6, 5.0, 3.4), 'o', (1, 0.1, 0.6)), (30, (9.2, 6.0, 3.0)), (44, (9.6, 5.0, 3.6)), (58, (9.0, 4.6, 4.0)), home(L)]), extra={'head.s': [(0, 1), (12, 0.86), (18, 1.55, 'o'), *((t, 1.42 + 0.1 * (i % 2)) for i, t in enumerate(range(23, 60, 5))), (L, 1)], **ribs((0, 0), (12, -8), (18, 30, 'o'), (58, 24), (L, 0))}, legs=spider(L, (12, 0, 0.4), (19, 1.2, 0, 'o'), (58, 1.0, 0)), fine=((10, 20),))
    # ---- calls the dark, and brings it down: 96
    L = 118
    m.act('tide', L, dict(body=[(0, Z), (40, (-10, 0, 0)), (84, (-26, 0, 0)), (91, (-30, 0, 0)), (96, (38, 0, 0), 'i'), (106, (32, 0, 0)), (L, Z)], chest=[(0, Z), (84, (-14, 0, 0)), (91, (-16, 0, 0)), (96, (18, 0, 0), 'i'), (106, (14, 0, 0)), (L, Z)], neck=[(0, Z), (40, (-14, 0, 0)), (84, (-34, 0, 0)), (96, (-28, 0, 0)), (106, (-26, 0, 0)), (L, Z)], head=[(0, Z), (30, (0, 0, 10)), (60, (-6, 0, -10)), (84, (-10, 0, 0)), (L, Z)], **{'body.p': [(0, Z), (84, (0, 9, 3)), (91, (0, 11, 4)), (96, (0, -7, -5), 'i'), (106, (0, -6, -4)), (L, Z)]}),
        **both([(0, HAND, 's', FLAT), (18, (8.2, 5.0, 4.6), 's', (0.5, 0.2, 0.6)), (46, (10.4, 10.0, 2.4), 's', (0.7, 0.7, 0.2)), (84, (7.4, 16.4, -0.4), 's', (0.2, 1, -0.2)), (91, (6.6, 17.0, -1.0)), (96, (3.0, 0.8, 11.4), 'q', (0, -0.3, 1)), (106, (3.4, 0.8, 10.8)), home(L)]), raw={'halo.r': [(0, Z, 's'), (91, (0, 540, 0), 'q'), (96, (0, 720, 0), 'l'), (L, (0, 720, 0), 'l')]}, extra={'head.s': [(0, 1), (84, 1.3), (96, 1.05), (L, 1)]}, legs=spider(L, (46, 0.8, 0), (88, 1.5, 0), (97, 0, 1.0, 'i'), (106, 0, 0.6)), fine=((90, 98),))
    # ---- draws everything in, hand over hand: 30 to 130
    L = 146
    def rake(a): return [q for t in range(a, 126, 26) for q in ((t, (7.6, 1.8, 11.0), 'o', (0.1, -0.2, 1)), (t + 4, (6.8, 0.9, 10.6), 's', (0, -0.6, 1)), (t + 17, (3.6, 0.8, 4.6), 's', (0, -0.6, 1)), (t + 21, (6.6, 3.4, 6.0), 's', FAN))]
    m.act('pull', L, dict(body=[(0, Z), (24, (24, 0, 0)), *((t, (26, (-1) ** i * 13, (-1) ** i * -4)) for i, t in enumerate(range(34, 126, 13))), (130, (26, 0, 0)), (138, (-16, 0, 0), 'o'), (L, Z)], chest=[(0, Z), (24, (8, 0, 0)), *((t, (8, (-1) ** i * 9, 0)) for i, t in enumerate(range(36, 126, 13))), (130, (8, 0, 0)), (L, Z)], neck=[(0, Z), (24, (-14, 0, 0)), (130, (-16, 0, 0)), (138, (-28, 0, 0)), (L, Z)], head=[(0, Z), (24, (-16, 0, 0)), (60, (-18, 0, 18)), (95, (-18, 0, -18)), (130, (-18, 0, 0)), (L, Z)], **{'body.p': [(0, Z), (24, (0, -6, -2)), (130, (0, -7, -2)), (138, (0, 3, 2)), (L, Z)]}),
        right=[(0, HAND, 's', FLAT), (14, (7.0, 4.6, 7.6), 's', FAN), *rake(24), home(L)], left=[(0, HAND, 's', FLAT), (28, (5.8, 0.8, 4.4)), *rake(37), home(L)], extra={'head.s': [(0, 1), (24, 1.5, 'o'), (130, 1.7), (138, 1.1), (L, 1)], **ribs((0, 0), (24, 36, 'o'), (130, 48), (138, 0), (L, 0)), 'core.s': [(0, 1), (24, 2.2), (130, 3.4), (138, 1), (L, 1)]}, raw={'halo.r': [(0, Z, 's'), (130, (0, 1800, 0), 'q'), (L, (0, 1800, 0), 'l')]}, legs=spider(L, (24, 1.2, 0, 'o'), (130, 1.4, 0)))
    # ---- its head on the floor: that is when it can be hurt most
    L = 48; low = [(0, (6.8, 0.8, 7.6), 's', (0.4, -0.2, 1)), (24, (6.9, 0.8, 7.7)), (L, (6.8, 0.8, 7.6))]
    m.act('stun', L, dict(body=lean(L, (2.6, 1, 2.0), 0, (42, 0, 0)), chest=lean(L, (3.4, 0, 2), 0.1, (22, 0, 0)), neck=lean(L, (3, 0, 3), 0.2, (20, 0, 0)), head=lean(L, (4, 3, 5), 0.3, (-14, 6, 26)), **{'body.p': lean(L, (0, 1.2, 0), 0.1, (0, -13, -5))}), low, [(0, (7.4, 0.8, 5.0), 's', (0.6, -0.2, 0.8)), (24, (7.4, 0.8, 5.1)), (L, (7.4, 0.8, 5.0))], extra={'r_ribs': lean(L, (0, 5, 0), 0, (0, 34, 0)), 'l_ribs': lean(L, (0, 5, 0), 0.5, (0, -34, 0)), 'core.s': lean(L, (0.35, 0.35, 0.35), 0, (2.6, 2.6, 2.6))}, loop=True, step=3,
        legs={f'{n}_{b}{k}': lean(L, (3, 0, 3), 0.2 * k, (30, 0, sd * 26) if b == 'b' else (0, 0, sd * -14) if b == 'c' else (-10, 0, 0)) for n, sd in (('r', -1), ('l', 1)) for k in (0, 1) for b in 'bcd'})
    # ---- both hands into the floor up to the elbows, and what comes out of the cracks has hands too: 26
    L = 62
    m.act('swarm', L, dict(body=[(0, Z), (12, (-16, 0, 0), 'o'), (17, (-18, 0, 0)), (22, (44, 0, 0), 'i'), *((t, (42 + 3 * (i % 2), (-1) ** i * 4, 0)) for i, t in enumerate(range(27, 46, 4))), (L, Z)], chest=[(0, Z), (15, (-8, 0, 0)), (22, (20, 0, 0), 'i'), (46, (18, 0, 0)), (L, Z)], neck=[(0, Z), (15, (-20, 0, 0)), (22, (-36, 0, 0)), (46, (-34, 0, 0)), (L, Z)], head=[(0, Z), *((t, (0, 0, (-1) ** i * 12)) for i, t in enumerate(range(24, 48, 4))), (L, Z)], **{'body.p': [(0, Z), (15, (0, 5, 3)), (22, (0, -8, -5), 'i'), (46, (0, -8, -5)), (L, Z)]}),
        **both([(0, HAND, 's', FLAT), (10, (6.8, 10.0, 3.0), 'o', (0.2, 0.9, 0.2)), (16, (5.4, 14.6, 1.6), 's', (0, 1, 0)), (22, (4.4, -2.2, 8.4), 'q', (0, -1, 0.2)), (46, (4.6, -2.4, 8.0), 's', (0, -1, 0.2)), (52, (5.4, 2.4, 6.4), 's', FAN), home(L)]), legs=spider(L, (16, 1.2, 0, 'o'), (23, 0, 0.6, 'i'), (46, 0, 0.5)), fine=((14, 26),), grip={n: [(0, (0.1,)), (14, (0.5,)), (22, (0.2,)), (48, (0.6,)), (L, (0.1,))] for n in 'rl'})


def skin(r, m):
    """what only the first body does: it comes, it tears itself open, and is left behind"""
    Z = (0, 0, 0); home = lambda t, e='s': (t, HAND, e, FLAT); FAN = (0.5, -0.35, 0.8)
    def ribs(*q): return {'r_ribs': [(t, (0, a, 0), *e) for t, a, *e in q], 'l_ribs': [(t, (0, -a, 0), *e) for t, a, *e in q]}
    def both(q): return dict(right=q, left=q)
    # ---- not there yet; and then first the hands, then all of it, and last of all its face: 62, 70, 106
    m.act('sleep', 40, {'root.p': [(0, (0, -105, 0)), (40, (0, -105, 0))]}, loop=True, step=20)
    L = 130; grab = lambda a: [(0, (3.0, -6.0, 3.0), 's', (0, 1, 0.1)), (a - 34, (3.0, -5.0, 3.0)), (a - 18, (5.2, 6.4, 4.6), 'o', (0.2, 1, 0)), (a - 6, (5.6, 7.4, 5.0), 's', (0.2, 0.9, 0.3)), (a, (6.0, 0.8, 5.4), 'i', FLAT), (100, (6.0, 0.8, 5.2)), (106, (9.4, 4.6, 3.6), 'o', (1, 0.1, 0.6)), (118, (9.0, 4.6, 3.8)), home(L)]
    m.act('wake', L, {'root.p': [(0, (0, -105, 0)), (44, (0, -84, 0)), (72, (0, -74, 0)), (84, (0, -40, 0)), (90, (0, -36, 0)), (102, (0, 2, 0)), (108, Z)], 'body': [(0, (24, 0, 0)), (72, (30, 0, 0)), (84, (36, 10, 0)), (98, (28, -6, 0)), (106, (-24, 0, 0), 'o'), (118, (-18, 0, 0)), (L, Z)], 'neck': [(0, (30, 0, 0)), (98, (40, 0, 0)), (106, (-36, 0, 0), 'o'), (118, (-30, 0, 0)), (L, Z)], 'head': [(0, Z), (100, (10, 0, 0)), (106, (-8, 0, 0)), (110, (-8, 0, 14)), (115, (-8, 0, -14)), (120, (-6, 0, 8)), (L, Z)]}, grab(62), grab(70), extra={'head.s': [(0, 1), (98, 0.88), (106, 1.55, 'o'), (118, 1.42), (L, 1)]}, legs=spider(L, (60, 0.2, 0.6), (98, 0.1, 0.8), (107, 1.4, 0, 'o'), (118, 1.1, 0)), grip={n: [(0, (-0.2,)), (50, (-0.3,)), (62, (0.3,)), (L, (0.1,))] for n in 'rl'})
    # ---- it eats itself: what it holds in both hands is the hole that it was
    L = 180; gone = [(0, 1), (96, 1), (150, 0.02, 'i'), (L, 0.02)]
    m.act('death', L, dict(body=[(0, Z), (12, (-34, 0, 10), 'o'), (30, (-20, 24, -8)), (48, (-26, -26, 8)), (66, (-32, 6, 0)), (92, (26, 0, 0)), (L, (34, 0, 0))], chest=[(0, Z), (12, (-14, 0, 0), 'o'), (66, (-12, 0, 0)), (92, (22, 0, 0)), (L, (26, 0, 0))], neck=[(0, Z), (12, (-40, 0, 0), 'o'), (40, (-30, 20, 0)), (66, (-36, -20, 0)), (96, (34, 0, 0)), (L, (44, 0, 0))], head=[(0, Z), *((t, (0, 0, (-1) ** i * 28)) for i, t in enumerate(range(18, 76, 8))), (96, (24, 0, 0)), (L, (30, 0, 0))]),
        right=[(0, HAND, 's', FLAT), (10, (9.6, 11.0, 1.0), 'o', (0.8, 0.7, 0)), (26, (3.0, 9.4, 5.4), 's', (-0.6, 0.6, 0.2)), (44, (8.8, 8.0, 5.0), 's', FAN), (66, (9.4, 13.0, 0.4), 's', (0.6, 0.9, 0)), (90, (2.0, 6.0, 6.6), 's', (-0.8, 0.2, 0.2)), (L, (1.2, 5.6, 6.0))], left=[(0, HAND, 's', FLAT), (16, (9.6, 9.0, 3.0), 'o', FAN), (34, (8.4, 13.4, 0.4), 's', (0.4, 0.9, 0)), (52, (3.0, 9.6, 5.2), 's', (-0.6, 0.6, 0.2)), (68, (9.6, 11.6, 0.8), 's', (0.8, 0.7, 0)), (92, (2.0, 5.6, 6.8), 's', (-0.8, 0.2, 0.2)), (L, (1.2, 5.2, 6.2))],
        extra={'body.s': gone, 'skirt.s': gone, 'pool.s': gone, 'head.s': [(0, 1), (12, 1.5), (70, 1.6), (96, 2.0), (140, 2.4), (150, 0.5), (L, 0.5)], **ribs((0, 0), (12, 54, 'o'), (96, 84), (150, -20), (L, -20)), 'core.s': [(0, 1), (12, 3), (96, 5), (140, 9), (L, 9)]}, raw={'halo.r': [(0, Z, 's'), (96, (0, 500, 0), 'q'), (150, (0, 1800, 0), 'l'), (L, (0, 1800, 0), 'l')]}, hold=True,
        legs={k: [q for q in v if q[0] < L] + [(L, (20, 0, 0))] for k, v in spider(L, (14, 1.5, 0, 'o'), (40, 0, 0.8), (66, 1.6, 0), (96, 0, 1.0), (150, 0, 1.2)).items()})
    # ---- something in it wants out: it holds its chest shut, cannot, and tears it open. 100, and then the other one begins
    L = 108; shiver = lambda t0, t1, a, b: [(t, (a + (b - a) * (t - t0) / (t1 - t0) + 2.4 * (-1) ** i, 1.8 * (-1) ** i, 2.2 * (-1) ** (i // 2)), 'l') for i, t in enumerate(range(t0, t1, 3))]
    m.act('shed', L, dict(body=[(0, Z), (8, (-12, 0, 0), 'o'), *shiver(12, 42, 14, 30), (46, (-24, 0, 0), 'o'), *shiver(50, 74, -26, -32), (80, (30, 0, 0), 'i'), *shiver(83, 104, 34, 46), (L, (48, 0, 0))], chest=[(0, Z), (12, (8, 0, 0)), (42, (18, 0, 0)), (46, (-16, 0, 0), 'o'), (74, (-20, 0, 0)), (80, (14, 0, 0), 'i'), (L, (26, 0, 0))],
        neck=[(0, Z), (14, (22, 0, 0)), (42, (34, 0, 0)), (46, (-40, 0, 0), 'o'), (74, (-46, 0, 0)), (80, (10, 0, 0), 'i'), (L, (36, 0, 0))], head=[(0, Z), *((t, (6 * (-1) ** (i // 2), 0, 17 * (-1) ** i), 'l') for i, t in enumerate(range(12, 104, 4))), (L, (20, 0, 14))], **{'body.p': [(0, Z), (42, (0, -8, 0)), (46, (0, 6, 3), 'o'), (74, (0, 7, 3)), (80, (0, -7, -3), 'i'), (L, (0, -10, -3))]}),
        **both([(0, HAND, 's', FLAT), (9, (6.4, 6.6, 5.6), 'o', FAN), (15, (2.0, 7.2, 5.6), 'i', (-0.9, 0.2, 0.2)), (42, (1.6, 6.8, 5.8), 's', (-0.9, 0.2, 0.2)), (47, (9.4, 8.8, 4.0), 'o', (0.9, 0.4, 0.2)), (74, (10.0, 9.8, 2.6), 's', (0.9, 0.5, 0)), (81, (5.6, 0.8, 8.0), 'q', (0.2, -0.3, 1)), (L, (6.4, 0.7, 8.4), 's', (0.4, -0.2, 1))]), grip={n: [(0, (0.1,)), (15, (0.9,)), (44, (1.0,)), (47, (-0.4,)), (76, (-0.4,)), (82, (0.7,)), (L, (0.9,))] for n in 'rl'},
        extra={**ribs((0, 0), (15, -12), (42, -18), (47, 60, 'o'), (74, 84), (80, 60), (L, 96)), 'core.s': [(0, 1), (42, 0.2), (47, 2.2, 'o'), (74, 2.6), (100, 0.4), (L, 0.02)], 'worlds.s': [(0, 1), (47, 1), (74, 0.6), (92, 0.02), (L, 0.02)], 'head.s': [(0, 1), (42, 0.86), (47, 1.5, 'o'), (74, 1.6), (82, 1.1), (L, 0.94)], 'halo.s': [(0, 1), (74, 1.3), (100, 0.02, 'i'), (L, 0.02)]}, raw={'halo.r': [(0, Z, 's'), (100, (0, 1100, 0), 'q'), (L, (0, 1100, 0), 'l')]}, legs={k: [q for q in v if q[0] < L] + [(L, v[-2][1])] for k, v in spider(L, (14, 0, 0.8), (42, 0, 1.0), (48, 1.6, 0, 'o'), (76, 1.7, 0), (84, 0, 0.7, 'i')).items()}, hold=True, fine=((40, 50), (74, 84)))
    # ---- empty: what is left of it when the other one stands. It goes on from where shed ends
    L = 150; end = dict(body=(48, 0, 0), chest=(26, 0, 0), neck=(36, 0, 0), head=(20, 0, 14)); limp = lambda a, b, k: [(0, end[a]), (34, tuple(v * 1.05 for v in end[a])), (64, b, k), (L, b)]
    m.act('husk', L, {'body': limp('body', (66, 0, 6), 'i'), 'chest': limp('chest', (24, 4, 8), 'i'), 'neck': limp('neck', (34, 12, 0), 'i'), 'head': limp('head', (10, 0, 34), 'i'), 'body.p': [(0, (0, -10, -3)), (34, (0, -9, -3)), (64, (0, -15, -5), 'i'), (L, (0, -15.5, -5))]},
        [(0, (6.4, 0.7, 8.4), 's', (0.4, -0.2, 1)), (30, (6.6, 0.7, 8.4)), (64, (8.6, 0.5, 7.0), 'i', (0.8, -0.1, 0.6)), (L, (8.6, 0.5, 7.0))], [(0, (6.4, 0.7, 8.4), 's', (0.4, -0.2, 1)), (36, (6.8, 0.7, 8.2)), (70, (9.6, 0.5, 3.6), 'i', (1, -0.1, 0.1)), (L, (9.6, 0.5, 3.6))],
        extra={**ribs((0, 96), (30, 100), (66, 74, 'i'), (L, 72)), 'core.s': [(0, 0.02), (L, 0.02)], 'worlds.s': [(0, 0.02), (L, 0.02)], 'halo.s': [(0, 0.02), (L, 0.02)], 'body.s': [(0, 1), (34, (1.04, 1, 1.04)), (70, (1.1, 0.72, 0.94), 'i'), (L, (1.14, 0.62, 0.94))], 'skirt.s': [(0, 1), (34, 1), (74, (1.12, 0.62, 1.12), 'i'), (L, (1.16, 0.55, 1.16))]}, hold=True, legs={k: [(0, v[-2][1]), (60, tuple(q * 0.5 for q in v[-2][1])), (L, tuple(q * 0.4 for q in v[-2][1]))] for k, v in spider(L, (84, 0, 0.9)).items()})


def hung(r, SHREDS):
    # ---- what hangs from it, and what circles around its head
    for name, L, much in (('idle', 120, 1), ('walk', 72, 2.2)):
        a = r.anims[name]['bones']
        for i, n in enumerate(SHREDS): a[n] = {'r': [[L * q / 8, much * 2.2 * math.sin(math.tau * (q / 8 + 0.17 * i)) + (3 if name == 'walk' else 0), 0.0, much * 1.3 * math.sin(math.tau * (q / 8 + 0.29 * i)), 'c'] for q in range(9)]}
        a['halo'] = {'r': [[0, 0.0, 0.0, 0.0, 'l'], [L, 0.0, 360.0, 0.0, 'l']]}
        for i in range(10): a[f'piece{i}'] = {'r': [[L * q / 8, 0.0, 45.0 * q * (1 if i % 2 else -1), 0.0, 'l'] for q in range(9)], 'p': [[L * q / 8, 0.0, 1.1 * math.sin(math.tau * (q / 8 + i * 0.37)), 0.0, 'c'] for q in range(9)]}
    r.hang = {n: 0.34 if r.bones[n]['parent'].startswith('turn') else 0.6 for n in SHREDS}
    for a in r.anims.values(): fewer(a)


# ---------------------------------------------------------------- the other one
UPRIGHT = dict(body=(5, 0, 0), chest=(5, 0, 0), neck=(2, 0, 0), head=(-4, 0, 0))
HANGS = (5.2, 3.0, 2.6); DOWN = (0.12, -1.0, 0.3)


def shadow(r, SHREDS):
    m = Moves(r, UPRIGHT, HANGS, DOWN); Z = (0, 0, 0); HAND, FLAT = HANGS, DOWN; home = lambda t, e='s': (t, HAND, e, FLAT); FAN = (0.5, -0.35, 0.8)
    def ribs(*q): return {'r_ribs': [(t, (0, a, 0), *e) for t, a, *e in q], 'l_ribs': [(t, (0, -a, 0), *e) for t, a, *e in q]}
    def jaw(*q): return {'jaw.p': [(t, (0, -a, 0.12 * a), *e) for t, a, *e in q], 'jaw': [(t, (a * 1.5, 0, 0), *e) for t, a, *e in q]}
    def both(q): return dict(right=q, left=q)
    # ---- it hardly moves, and then its head does, too fast
    L = 140; tilt = [(0, Z), (26, (2, 0, 3)), (28, (0, 8, 27), 'l'), (58, (0, 9, 29)), (60, (4, -6, -4), 'l'), (92, (2, -8, -6)), (94, (10, 14, -31), 'l'), (122, (10, 15, -33)), (125, Z, 'l'), (L, Z)]
    m.act('idle', L, dict(body=lean(L, (2.2, 3, 2.4)), chest=lean(L, (1.8, 3, 1.8), 0.14), neck=lean(L, (3, 4, 2), 0.3), head=tilt, **{'body.p': lean(L, (0.6, 2.2, 0.6), 0.1)}), lean_hand(L, HAND, DOWN, 0.0), lean_hand(L, HAND, DOWN, 0.45), extra={**{f'{n}_ribs': lean(L, (0, 7 * sd, 0), 0, (0, 6 * sd, 0), 2, 16) for n, sd in (('r', 1), ('l', -1))}, 'core.s': lean(L, (0.3, 0.3, 0.3), 0, (1.2, 1.2, 1.2), 4, 24)}, loop=True, step=4, fine=((26, 30), (58, 62), (92, 96), (121, 126)), legs=waving(L, 1))
    # ---- it does not walk: it comes
    L = 72
    m.act('walk', L, dict(body=lean(L, (2, 4, 4), 0, (18, 0, 0)), chest=lean(L, (2, 4, 3), 0.1, (8, 0, 0)), neck=lean(L, (2, 3, 2), 0.3, (-18, 0, 0)), head=lean(L, (2, 3, 5), 0.4, (-6, 0, 0)), **{'body.p': lean(L, (0.6, 1.8, 0.4), 0.1, (0, 2, 0))}), lean_hand(L, (5.6, 3.4, -1.0), (0.2, -1, -0.5), 0.0, 1.6), lean_hand(L, (5.6, 3.4, -1.0), (0.2, -1, -0.5), 0.5, 1.6), loop=True, step=3, legs=waving(L, 1.4), skirt=0.9, extra={**{f'{n}_ribs': lean(L, (0, 5 * sd, 0), 0, (0, 14 * sd, 0)) for n, sd in (('r', 1), ('l', -1))}})
    blows(r, m, HAND, FLAT)
    # ---- both hands crossed over its head, and down: 18, and up again from below: 34
    L = 60
    m.act('rend', L, dict(body=[(0, Z), (13, (-18, 0, 0), 'o'), (16, (-20, 0, 0)), (20, (34, 0, 0), 'i'), (27, (36, 0, 0)), (31, (38, 0, 0)), (36, (-12, 0, 0), 'q'), (44, (-10, 0, 0)), (L, Z)], chest=[(0, Z), (14, (-10, 0, 0)), (20, (14, 0, 0), 'i'), (31, (16, 0, 0)), (36, (-10, 0, 0), 'q'), (L, Z)], neck=[(0, Z), (14, (-8, 0, 0)), (20, (-28, 0, 0)), (31, (-30, 0, 0)), (37, (6, 0, 0)), (L, Z)], head=[(0, Z), (12, (0, 0, 24)), (20, (0, 0, -10)), (34, (0, 0, 20)), (L, Z)]),
        **both([(0, HAND, 's', FLAT), (7, (7.2, 9.0, 4.0), 'q', FAN), (13, (-2.4, 17.6, 1.6), 'o', (-0.3, 1, 0)), (16, (-2.8, 17.9, 1.2)), (20, (9.6, 2.6, 9.6), 'q', (0.6, -0.5, 0.6)), (26, (8.0, 1.0, 5.0)), (30, (-2.4, 0.9, 6.0), 's', (-0.3, -0.4, 1)), (36, (10.4, 13.4, 6.0), 'q', (0.7, 0.7, 0.3)), (44, (10.0, 12.4, 3.0)), home(L)]), grip={n: [(0, (0.1,)), (13, (-0.3,)), (48, (-0.3,)), (L, (0.1,))] for n in 'rl'}, extra={**jaw((0, 0), (14, 5, 'o'), (24, 1), (36, 6, 'o'), (46, 1), (L, 0))}, legs=spider(L, (14, 1.4, 0, 'o'), (21, 0.2, 0.6, 'i'), (30, 0, 0.5), (36, 1.6, 0, 'o'), (46, 1.0, 0)), fine=((12, 38),))
    # ---- falls into itself, 12, stands behind somebody, 24, and strikes: 36
    L = 62; small = [(0, 1), (5, (1.15, 0.9, 1.15)), (12, (0.04, 1.3, 0.04), 'i'), (22, (0.04, 1.3, 0.04)), (28, (1.1, 1, 1.1), 'o'), (32, 1), (L, 1)]
    m.act('blink', L, dict(body=[(0, Z), (5, (12, 0, 0)), (12, (0, 160, 0), 'i'), (22, (0, 160, 0)), (22.01, (0, -120, 0), 'l'), (28, (-14, 0, 0), 'o'), (32, (-18, 0, 0)), (37, (40, 0, 0), 'i'), (46, (36, 0, 0)), (L, Z)], chest=[(0, Z), (28, (-10, 0, 0)), (32, (-12, 0, 0)), (37, (18, 0, 0), 'i'), (46, (14, 0, 0)), (L, Z)], neck=[(0, Z), (28, (-10, 0, 0)), (37, (-34, 0, 0)), (46, (-30, 0, 0)), (L, Z)], head=[(0, Z), (26, Z), (28, (0, 0, 34), 'l'), (34, (0, 0, 34)), (37, (0, 0, 0), 'i'), (L, Z)]),
        **both([(0, HAND, 's', FLAT), (8, (2.0, 9.0, 1.0), 's', (0, 1, 0)), (22, (2.0, 12.0, 0.6)), (28, (8.4, 17.4, 0.6), 'o', (0.3, 1, -0.2)), (33, (7.6, 18.4, -0.4)), (37, (2.6, 0.9, 10.6), 'q', (0, -0.4, 1)), (46, (3.0, 0.9, 10.0)), home(L)]), extra={'body.s': small, 'skirt.s': small, **jaw((0, 0), (26, 0), (30, 7, 'o'), (38, 2), (L, 0))}, legs=spider(L, (10, 0, 0.5), (28, 1.7, 0, 'o'), (37, 0, 0.9, 'i'), (48, 0, 0.4)), fine=((0, 38),))
    # ---- the four on its back go into the floor: 20, and 40
    L = 68
    m.act('spikes', L, dict(body=[(0, Z), (14, (-12, 0, 0), 'o'), (20, (22, 0, 0), 'i'), (28, (18, 0, 0)), (35, (-6, 0, 0)), (40, (26, 0, 0), 'i'), (52, (20, 0, 0)), (L, Z)], neck=[(0, Z), (14, (-10, 0, 0)), (20, (-18, 0, 0)), (35, (-14, 0, 0)), (40, (-22, 0, 0)), (L, Z)], head=[(0, Z), (22, (0, 0, -24), 'l'), (38, (0, 0, -24)), (40, (0, 0, 26), 'l'), (52, (0, 0, 26)), (L, Z)], **{'body.p': [(0, Z), (14, (0, 6, 0)), (20, (0, -6, -3), 'i'), (35, (0, 4, 0)), (40, (0, -8, -3), 'i'), (54, (0, -6, -3)), (L, Z)]}), **both([(0, HAND, 's', FLAT), (14, (9.0, 9.0, 2.0), 'o', (0.7, 0.3, 0.2)), (20, (8.0, 6.0, 5.0), 's', FAN), (35, (9.6, 10.0, 2.0)), (41, (8.0, 5.6, 5.0)), home(L)]), legs=spider(L, (14, 1.5, 0, 'o'), (20, 0, 1.3, 'i'), (27, 0, 1.2), (34, 1.5, 0, 'o'), (40, 0, 1.4, 'i'), (54, 0, 1.2), late=0.6), fine=((13, 22), (33, 42)))
    # ---- laughs, and is not alone: 22
    L = 70; ha = [(t, (-14 - 5 * (i % 2), 0, 3 * (-1) ** i)) for i, t in enumerate(range(18, 58, 3))]
    m.act('legion', L, dict(body=[(0, Z), (12, (10, 0, 0)), *ha, (L, Z)], neck=[(0, Z), (12, (20, 0, 0)), (18, (-24, 0, 0), 'o'), (56, (-22, 0, 0)), (L, Z)], head=[(0, Z), *((t, (-6 - 8 * (i % 2), 0, 9 * (-1) ** i)) for i, t in enumerate(range(18, 58, 3))), (L, Z)]), **both([(0, HAND, 's', FLAT), (12, (3.0, 9.6, 5.0), 's', (-0.6, 0.6, 0.2)), (20, (11.4, 12.4, 1.0), 'o', (1, 0.4, 0)), (56, (11.0, 11.6, 1.6)), home(L)]), extra={**jaw((0, 0), (18, 8, 'o'), *((t, 5 + 4 * (i % 2)) for i, t in enumerate(range(21, 57, 3))), (L, 0)), **ribs((0, 0), (20, 30, 'o'), (56, 26), (L, 0))}, legs=spider(L, (20, 1.7, 0, 'o'), (56, 1.5, 0)), fine=((14, 24),))
    # ---- opens its chest, and what is behind it looks into all directions: 30 to 112
    L = 128
    m.act('cross', L, dict(body=[(0, Z), (22, (16, 0, 0)), (30, (-16, 0, 0), 'o'), *((t, (-14 - 2 * (i % 2), 0, 0)) for i, t in enumerate(range(38, 112, 8))), (L, Z)], chest=[(0, Z), (22, (10, 0, 0)), (30, (-8, 0, 0), 'o'), (112, (-6, 0, 0)), (L, Z)], neck=[(0, Z), (22, (18, 0, 0)), (30, (-30, 0, 0), 'o'), (112, (-28, 0, 0)), (L, Z)], **{'body.p': [(0, Z), (22, (0, -4, 0)), (30, (0, 7, 0), 'o'), (112, (0, 6, 0)), (L, Z)]}), **both([(0, HAND, 's', FLAT), (16, (2.4, 11.0, 5.4), 's', (-0.8, 0.4, 0.2)), (24, (1.6, 11.0, 5.4)), (31, (12.0, 11.6, 0.6), 'o', (1, 0.1, 0)), (112, (12.0, 11.0, 0.8)), home(L)]), extra={**ribs((0, 0), (22, -8), (30, 74, 'o'), (112, 68), (L, 0)), 'core.s': [(0, 1), (24, 0.4), (30, 3.0, 'o'), *((t, 2.7 + 0.4 * (i % 2)) for i, t in enumerate(range(36, 112, 6))), (L, 1)], **jaw((0, 0), (30, 9, 'o'), (112, 8), (L, 0))}, legs=spider(L, (24, 0, 0.6), (31, 1.8, 0, 'o'), (112, 1.7, 0)), fine=((28, 34),))
    # ---- comes out of the back of what it wore: hands first, and at 84 everybody hears it
    L = 128; out = [(0, 0.16), (16, 0.3, 'o'), (34, 0.52), (52, 0.8), (66, 1, 'o'), (L, 1)]
    m.act('emerge', L, {'root.p': [(0, (0, 22, 8)), (16, (0, 26, 9), 'o'), (34, (0, 27, 8)), (52, (0, 20, 6)), (66, (0, 8, 3)), (78, Z), (L, Z)], 'body': [(0, (44, 0, 0)), (18, (34, 10, 6)), (34, (26, -12, -8)), (52, (30, 8, 4)), (66, (-10, 0, 0)), (76, (22, 0, 0)), (84, (-28, 0, 0), 'o'), (108, (-22, 0, 0)), (L, Z)], 'chest': [(0, (20, 0, 0)), (52, (14, 0, 0)), (76, (12, 0, 0)), (84, (-14, 0, 0), 'o'), (108, (-10, 0, 0)), (L, Z)], 'neck': [(0, (40, 0, 0)), (34, (30, 0, 0)), (66, (10, 0, 0)), (76, (26, 0, 0)), (84, (-34, 0, 0), 'o'), (108, (-28, 0, 0)), (L, Z)], 'head': [(0, (20, 0, 0)), *((t, (10, 0, 24 * (-1) ** i), 'l') for i, t in enumerate((20, 23, 40, 43, 58, 61))), (76, (16, 0, 0)), (84, (-10, 0, 0)), *((t, (-10, 0, 14 * (-1) ** i)) for i, t in enumerate(range(88, 110, 4))), (L, Z)]},
        [(0, (2.0, 9.0, 0.0), 's', (0, 1, 0.1)), (10, (3.4, 17.0, 1.0), 'o', (0.3, 1, 0.2)), (20, (7.0, 9.6, 6.0), 's', (0.3, -0.7, 0.6)), (52, (7.6, 7.0, 6.0)), (66, (6.0, 5.0, 4.0), 's', DOWN), (76, (2.0, 10.0, 5.6), 's', (-0.6, 0.6, 0.2)), (84, (11.6, 13.4, 0.6), 'o', (1, 0.5, 0)), (108, (11.2, 12.4, 1.0)), home(L)], [(0, (2.0, 8.0, 0.0), 's', (0, 1, 0.1)), (16, (3.4, 16.0, 1.0), 'o', (0.3, 1, 0.2)), (27, (7.0, 9.4, 6.0), 's', (0.3, -0.7, 0.6)), (54, (7.6, 7.0, 6.0)), (66, (6.0, 5.0, 4.0), 's', DOWN), (76, (2.0, 10.0, 5.6), 's', (-0.6, 0.6, 0.2)), (84, (11.6, 13.4, 0.6), 'o', (1, 0.5, 0)), (108, (11.2, 12.4, 1.0)), home(L)],
        extra={'root.s': out, 'halo.s': [(0, 0.02), (76, 0.02), (84, 1.5, 'o'), (96, 1), (L, 1)], **ribs((0, -13), (76, -13), (84, 66, 'o'), (108, 50), (L, 0)), **jaw((0, 0), (76, 0), (84, 11, 'o'), (108, 9), (L, 0)), 'core.s': [(0, 0.4), (76, 0.4), (84, 2.8, 'o'), (108, 2.4), (L, 1)]}, legs=spider(L, (40, 0, 1.0), (72, 0, 1.0), (84, 1.9, 0, 'o'), (108, 1.6, 0)), fine=((74, 86),))
    # ---- what makes no noise has nothing to say when it goes: it is drawn into its own sun
    m.act('sleep', 40, {'root.p': [(0, (0, -130, 0)), (40, (0, -130, 0))]}, loop=True, step=20)
    L = 180; gone = [(0, 1), (96, 1), (150, (0.02, 1.4, 0.02), 'i'), (L, 0.001)]
    m.act('death', L, dict(body=[(0, Z), (10, (-30, 0, 12), 'o'), (30, (22, 20, -10)), (48, (-24, -26, 10)), (66, (-34, 10, 0)), (96, (-20, 0, 0)), (L, (-14, 0, 0))], chest=[(0, Z), (10, (-14, 0, 0)), (66, (-14, 0, 0)), (L, (-10, 0, 0))], neck=[(0, Z), (10, (-36, 0, 0)), (44, (-20, 24, 0)), (66, (-40, -20, 0)), (96, (-46, 0, 0)), (L, (-50, 0, 0))], head=[(0, Z), *((t, (0, 0, (-1) ** i * 32), 'l') for i, t in enumerate(range(16, 84, 5))), (96, (-20, 0, 0)), (L, (-24, 0, 0))], **{'body.p': [(0, Z), (66, (0, 4, 0)), (150, (0, 34, 6), 'i'), (L, (0, 40, 6))]}),
        right=[(0, HAND, 's', FLAT), (10, (10.6, 14.0, 1.0), 'o', (0.8, 0.7, 0)), (26, (2.4, 15.4, 4.4), 's', (-0.6, 0.6, 0.2)), (44, (9.8, 9.0, 6.0), 's', FAN), (66, (8.4, 19.0, 0.4), 's', (0.4, 1, 0)), (96, (5.0, 21.0, -2.0), 's', (0, 1, 0)), (L, (1.2, 21.0, -2.4))], left=[(0, HAND, 's', FLAT), (16, (10.6, 11.0, 3.0), 'o', FAN), (34, (8.4, 18.0, 0.4), 's', (0.4, 1, 0)), (52, (2.6, 15.6, 4.2), 's', (-0.6, 0.6, 0.2)), (68, (9.6, 17.0, 0.8), 's', (0.8, 0.7, 0)), (96, (5.0, 21.0, -2.0), 's', (0, 1, 0)), (L, (1.2, 21.0, -2.4))],
        extra={'body.s': gone, 'skirt.s': gone, 'pool.s': gone, 'halo.s': [(0, 1), (12, 1.3), (96, 1.8), (140, 3.2), (150, 0.4, 'i'), (L, 0.001)], **ribs((0, 0), (12, 60, 'o'), (96, 88), (150, -10), (L, -10)), **jaw((0, 0), (10, 10, 'o'), (90, 12), (150, 14), (L, 14)), 'core.s': [(0, 1), (12, 2.4), (96, 3), (140, 3.6), (L, 3.6)]}, hold=True, legs={k: [q for q in v if q[0] < L] + [(L, (20, 0, 0))] for k, v in spider(L, (12, 1.8, 0, 'o'), (40, 0, 0.8), (66, 1.9, 0), (96, 1.4, 0), (150, 0, 1.2)).items()})
    for name, L, much in (('idle', 140, 1.2), ('walk', 72, 3)):
        a = r.anims[name]['bones']
        for i, n in enumerate(SHREDS): a[n] = {'r': [[L * q / 8, much * 2.4 * math.sin(math.tau * (q / 8 + 0.17 * i)) + (6 if name == 'walk' else 0), 0.0, much * 1.6 * math.sin(math.tau * (q / 8 + 0.29 * i)), 'c'] for q in range(9)]}
        a['halo'] = {'r': [[0, 0.0, 0.0, 0.0, 'l'], [L, 0.0, 0.0, 360.0, 'l']]}
    r.hang = {n: 0.5 if r.bones[n]['parent'].startswith('turn') else 0.7 for n in SHREDS}
    for a in r.anims.values(): fewer(a)


def crawl(r):
    """a hand on five fingers: they take turns like those of a pianist who is in a hurry"""
    def cycle(L, much, high, step):
        k = {'body': [(L * i / 8, [2 * math.sin(math.tau * i / 4), 5 * math.sin(math.tau * i / 8), 4 * math.sin(math.tau * i / 8 + 1)], 'c') for i in range(9)], 'body.p': [(L * i / 8, [0, high * abs(math.sin(math.tau * i / 8)), 0], 'c') for i in range(9)], 'head': [(L * i / 8, [6 * math.sin(math.tau * i / 8), 0, 9 * math.sin(math.tau * i / 8 + 2)], 'c') for i in range(9)]}
        for n in range(5):
            ph = (0, 0.5, 0.62, 0.12, 0.35)[n]
            k[f'leg{n}'] = [(L * i / 8, [0, step * math.sin(math.tau * (i / 8 + ph)) * (1 if n % 2 else -1), 0], 'c') for i in range(9)]; k[f'up{n}'] = [(L * i / 8, [-much * max(0, math.cos(math.tau * (i / 8 + ph))), 0, 0], 'c') for i in range(9)]; k[f'low{n}'] = [(L * i / 8, [0.6 * much * max(0, math.cos(math.tau * (i / 8 + ph))), 0, 0], 'c') for i in range(9)]
        return k
    legs = lambda **q: {f'{b}{n}': v for b, v in q.items() for n in range(5)}
    r.anim('idle', 48, cycle(48, 7, 0.5, 4), loop=True); r.anim('walk', 12, cycle(12, 30, 1.2, 26), loop=True)
    # crouches, and is in the air: 9
    r.anim('leap', 24, {'body': '7 -14,0,0 o / 10 26,0,0 i / 15 14,0,0 / 24 0,0,0', 'body.p': '7 0,-4,2 o / 10 0,3,-4 i / 15 0,0,0 / 24 0,0,0', 'head.s': '7 1.3,1.3,1.2 o / 10 0.85,0.85,1 i / 15 1,1,1 / 24 1,1,1', **legs(up='7 26.0,0,0 o / 10 -34.0,0,0 i / 15 -6.0,0,0 / 24 -0.0,0,0', low='7 -30.0,0,0 o / 10 -40.0,0,0 i / 15 6.0,0,0 / 24 -0.0,0,0')})
    r.anim('rise', 26, {'root.p': '0 0,-22,0 / 6 0,-14,0 o / 12 0,-13,0 / 18 0,3,0 i / 26 0,0,0', **legs(up='0 -70.0,0,0 / 12 -60.0,0,0 / 18 10.0,0,0 i / 26 -0.0,0,0', low='0 -70.0,0,0 / 12 -40.0,0,0 / 18 -0.0,0,0 / 26 -0.0,0,0')})
    r.anim('death', 22, {'body': '6 -20,0,30 o / 14 0,0,176 i / 22 0,0,180', 'body.p': '6 0,5,0 o / 14 0,-3,0 i / 22 0,-4,0', **legs(up='6 -40.0,0,0 / 14 -30.0,0,0 / 22 -66.0,0,0', low='6 20.0,0,0 / 14 30.0,0,0 / 22 70.0,0,0')}, hold=True)


def lean_hand(L, p, f, phase, much=1.0, n=12): return [(L * i / n, (p[0] + 0.25 * much * math.sin(math.tau * (i / n + phase)), p[1] + 0.35 * much * math.sin(math.tau * (i / n + phase + 0.2)), p[2] + 0.6 * much * math.sin(math.tau * (i / n + phase + 0.1))), 'c', f) for i in range(n + 1)]
def waving(L, much): return {f'{n}_{b}{k}': lean(L, tuple(much * v for v in ((5, 6, 6) if b == 'b' else (4, 0, 9) if b == 'c' else (12, 0, 5))), 0.2 + 0.3 * k + (n == 'l') * 0.17) for n in 'rl' for k in (0, 1) for b in 'bcd'}


if __name__ == '__main__':
    import sys
    from pathlib import Path
    from PIL import Image
    from body import the_void
    from shadow import the_shadow
    out = Path(sys.argv[1]); other = 'shadow' in sys.argv; r = the_shadow() if other else the_void(); r.paint(); names = [n for n in sys.argv[2:] if n != 'shadow'] or list(r.anims); W = 320
    for n in names:
        n, *span = n.split('@'); L = r.anims[n]['len']; a, b = map(float, span[0].split('-')) if span else (0, L); N = 12; im = Image.new('RGB', (W * 6, W * 2 * 2))
        for i in range(N):
            t = a + (b - a) * i / (N - (0 if r.anims[n]['loop'] else 1)); p = r.pose(n, t)
            for k, (y, pi) in enumerate(((28, 8), (90, 4))): im.paste(r.render(y, pi, (W, W), p, zoom=2.3 if other else 2.9, center=(0, 50, -14) if other else (0, 34, -16), bg=(58, 14, 16) if other else (38, 38, 46)), (W * (i % 6), W * (2 * (i // 6) + k)))
        im.save(out / f'{"s_" if other else ""}{n}.png')
    print(names)
