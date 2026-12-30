"""What the gods of the North share: quiet materials, a body with the bones that all moves know, faces that are carved and not drawn, and signs of our own.
The bodies are built 62 units high and drawn larger in the world; every unit gets three pixels."""
import json, math, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'legend_art'))
from creatures import creature, SIDES, moves_humanoid, moves_quadruped, humanoid_moves, quad_moves, snake
from night import *
import rig as _rig

OLYMPUS = _rig.OUT
STEEL = ramp('14181e 2a323c 46525e 6c7a86 9aa8b2 ccd8de f2f8fa'); DARK = ramp('0c0e14 191d26 2a303c 404856 5c6676 808a9a'); GILT = ramp('3a2410 7a5420 b8893a e4be6a fae6a8 fffbe0'); ASHWOOD = ramp('2a1c12 4a3420 705234 96744c bc9a6c dcc094'); HIDE_ = ramp('1a100a 342014 523622 745238 987252 bc9a78')
BONE_ = ramp('4a4238 7c705e aa9c84 d0c4aa ece4ce fbf8ea'); LINEN = ramp('5a5244 8a7f6a b8ac92 dcd2ba f4eedc'); FROST = ramp('3a6a94 6aa4cc a4d4ec d8f2fc ffffff')


class Body(Fine):
    def __init__(self, name, scale=1.0, fine=3): super().__init__(name, fine, scale)
    def save(self, **k):
        super().save(out=OLYMPUS); f = OLYMPUS / f'rigs/{self.name}.json'; j = json.loads(f.read_text())
        if getattr(self, 'hang', None): j['hang'] = {b: v for b, v in self.hang.items() if b in self.bones}; f.write_text(json.dumps(j, separators=(',', ':')))

    def both(self, f):
        """the same for both sides: f(side of the name, -1 right or 1 left)"""
        for n, q in SIDES: f(n, q)

    def slab(self, bone, mat, p, r, size, at=(0.5, 0.5, 0.5), **k):
        """a turned box; at: where in it the pivot is (0 to 1 on every axis)"""
        return self.tilt(bone, mat, p, r, tuple(-size[i] * at[i] for i in range(3)), size, **k)

    def disc(self, bone, mat, c, r, h, turn=0, axis='y', **k):
        """eight sides out of four strips; each a hair higher than the last, so that they do not flicker"""
        for i in range(4):
            hh = h + 0.05 * i; a = turn + 45 * i; s = {'y': (2 * r, hh, 0.828 * r), 'z': (2 * r, 0.828 * r, hh), 'x': (hh, 2 * r, 0.828 * r)}[axis]
            self.slab(bone, mat, c, {'y': (0, a, 0), 'z': (0, 0, a), 'x': (a, 0, 0)}[axis], s, **k)


# ---- materials

def smoothm(colours, base=0.52, seed=1, much=0.10, down=0.10, steps=10, ao=0.13, grain=5.0):
    """anything that is quiet: a broad light from above, soft patches, dark where it ends"""
    def m(f): return tone(f, base + much * (noise(f.p, grain, seed) - 0.5) + down * (f.t - 0.5) * (f.side not in 'ud') + 0.07 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud'), colours, steps, ao)
    return m


def flesh_(colours, base=0.56, seed=1): return smoothm(colours, base, seed, 0.08, 0.06, 12, 0.10, 6.0)


def wool(colours, base=0.5, seed=1, fold=0.26, hem=None, width=2.4, sign='steps', torn=0.0):
    """heavy cloth: a few broad folds. hem: (ramp of the border, ramp of its pattern) woven into its lower end"""
    def m(f):
        q = f.x + f.z * 0.8; n = 0.5 + 0.5 * np.sin(q * 0.9 + 2.4 * noise(np.stack([q * 0.4, f.y * 0.06, 0 * q], -1), 1.0, seed)); t = base + fold * (n - 0.5) * (f.side not in 'ud') + 0.08 * (noise(f.p, 5, seed + 1) - 0.5) + 0.08 * (f.t - 0.5); rgb, a, _ = tone(f, t, colours, 10, 0.12)
        if hem and f.side not in 'ud':
            h = f.y - f.lo[1]; band = h < width; r2 = tone(f, t, hem[0], 8, 0.05)[0]; rgb = np.where(band[..., None], r2, rgb); k = np.floor(q / 0.67).astype(int); y = h / width
            on = woven(sign, k, y, q, h, width); rgb = np.where((band & on)[..., None], tone(f, t + 0.16, hem[1], 8, 0.05)[0], rgb); rgb = np.where(((h < 0.34) | (np.abs(h - width) < 0.2))[..., None] & band[..., None], tone(f, t + 0.05, hem[1], 8, 0.05)[0], rgb)
        if torn and f.side not in 'ud': cut = torn * noise(np.stack([q, 0 * q, 0 * q], -1), 1.3, seed + 3); a = np.where(f.y - f.lo[1] < cut, 0.0, a)
        elif torn and f.side == 'd': a = 0 * a
        return rgb, a, None
    return m


def woven(sign, k, y, q, h, width):
    """patterns of a tablet loom: steps that go up and down, or lozenges. Never a wheel, never a hook"""
    if sign == 'steps': j = k % 6; lev = np.minimum(j, 6 - j) / 3; return np.abs(y - 0.2 - 0.6 * lev) < 0.13
    if sign == 'eyes': d = np.abs((q % 4.0) - 2.0) / 2.0 + np.abs(y - 0.5) / 0.42; return (d < 0.95) & (d > 0.55) | (d < 0.22)
    return np.abs(((q / width) % 1.0) - 0.5) + np.abs(y - 0.5) < 0.34


def ring_mail(colours=STEEL, seed=1, base=0.42):
    """rows of rings, quiet: only every second one catches the light"""
    def m(f):
        a, b = plane(f); row = np.floor(b / 0.67); col = np.floor(a / 0.67 + (row % 2) * 0.5); on = (row + col) % 2 == 0; return tone(f, base + 0.13 * on + 0.1 * (noise(f.p, 5, seed) - 0.5), colours, 12, 0.1)
    return m


def iron_(colours=STEEL, base=0.5, seed=1, edge=0.16):
    """forged plates: calm in the middle, bright on the edge that the hammer left"""
    def m(f): e = f.edge / f.k; return tone(f, base + 0.12 * (noise(f.p, 3.2, seed) - 0.5) + edge * (e < 0.34) + 0.1 * (f.t - 0.5), colours, 10, 0.0)
    return m


def shaft(colours=ASHWOOD, seed=1, base=0.52, axis=2):
    def m(f): return tone(f, base + 0.16 * (noise(f.p, tuple(7 if i == axis else 0.9 for i in range(3)), seed) - 0.5) + 0.1 * (0.5 - (2 * f.u - 1) ** 2), colours, 8, 0.1)
    return m


def locks(colours, base=0.5, seed=1, axis='y', wide=1.5, tip=None):
    """hair as a carver cuts it: a few long furrows along the lock, no fringe and no fluff"""
    def m(f):
        q = (f.x if f.side in 'nsud' else f.z) if axis == 'y' else f.y if f.side in 'we' else f.x; k = np.abs(((q / wide + 0.12 * np.sin(f.y * 0.35 + seed)) % 1) - 0.5) * 2; t = base + 0.2 * (k - 0.5) - 0.16 * (k < 0.16) + 0.12 * (f.t - 0.5) + 0.08 * (noise(f.p, 5, seed) - 0.5); rgb, a, _ = tone(f, t, colours, 10, 0.1)
        if tip is not None: rgb = np.where((f.t < 0.3)[..., None], tone(f, t, tip, 10, 0.1)[0], rgb)
        return rgb, a, None
    return m


def inlay(base, line, glow=0):
    """a thin frame and a lozenge in its middle, of gold laid into iron"""
    def m(f):
        rgb, a, g = base(f)
        if f.side in 'ud': return rgb, a, g
        w, h = (f.size[0] if f.side in 'ns' else f.size[2]), f.size[1]; u, v = (f.u - 0.5) * w, (f.v - 0.5) * h; e = f.edge / f.k; d = np.abs(u) / 1.25 + np.abs(v) / 2.1; on = ((e > 0.6) & (e < 1.0)) | ((d < 1) & (d > 0.62)) | (d < 0.24); c = tone(f, 0.62 + 0 * a, line, 8, 0.05)[0]
        return np.where(on[..., None], c, rgb), a, (c, np.where(on, float(glow), 0.0)) if glow else g
    return m


def shining(c, power=255, core=None):
    c0 = np.array(hexc(c), float); c1 = c0 if core is None else np.array(hexc(core), float)
    def m(f): d = np.maximum(np.abs(2 * f.u - 1), np.abs(2 * f.v - 1)); rgb = np.where((d < 0.5)[..., None], c1, c0) + 0 * f.p; a = np.full(f.u.shape, 255.0); return rgb, a, (rgb, np.full(f.u.shape, float(power)))
    return m


def beads(base, line, step=2.0, sides='ns'):
    """a painted line down each edge, with a dot beside every second span of it"""
    def m(f):
        rgb, a, g = base(f); x = np.minimum(f.i, f.w - 1 - f.i) / f.k; y = (f.lo[1] + f.size[1] - f.y); on = (f.side in sides) & (((x >= 1.0) & (x < 1.4)) | ((x >= 2.0) & (x < 3.0) & (y % step < 1.0))); c = tone(f, 0.62 + 0 * a, line, 8, 0.05)[0]; return np.where(on[..., None], c, rgb), a, g
    return m


# signs of our own. Each is a small picture that is filled, so that nobody takes it for a letter of an old alphabet or for something worse:
# a wave that breaks, a house with its door, a flame on its logs, a tree with a round crown, a spear with its leaf, an eye, a feather
SIGNS = dict(
    wave=['...........', '....####...', '..#######..', '.####..###.', '.###....##.', '####.......', '####.......', '#####....##', '###########', '###########', '...........'],
    house=['...........', '....###....', '..#######..', '###########', '.#########.', '.#########.', '.###...###.', '.###...###.', '.###...###.', '.###...###.', '...........'],
    fire=['.....#.....', '....##.....', '....###....', '...####.#..', '..#####.##.', '..#########', '..####.####', '...##...##.', '....#####..', '...........', '.#########.'],
    tree=['...#####...', '..#######..', '.#########.', '.####.####.', '.#########.', '..##.####..', '...#####...', '.....#.....', '.....#.....', '.....#.....', '...#####...'],
    spear=['........###', '.......####', '......####.', '......###..', '.....###...', '....##.....', '...##......', '..##.......', '.##........', '##.........', '...........'],
    eye=['...........', '...........', '...#####...', '..##...##..', '.##.###.##.', '##..###..##', '.##.###.##.', '..##...##..', '...#####...', '...........', '...........'],
    feather=['........##.', '......####.', '.....#####.', '....####.#.', '...####.##.', '...###.##..', '..###.##...', '..#..##....', '..###......', '.##........', '#..........'])


def carved(base, names, colours, cell=6.0, glow=255, sides='nswe', gap=0.6, start=0.0, axis='y'):
    """signs cut one after the other along a stone or a shaft"""
    def m(f):
        rgb, a, g = base(f)
        if f.side not in sides: return rgb, a, g
        along = (f.lo[1] + f.size[1] - f.y) if axis == 'y' else f.z - f.lo[2]; w = f.size[0 if f.side in 'nsud' else 2] if axis == 'y' else f.size[1 if f.side in 'we' else 0]; across = ((f.x - f.lo[0]) if f.side in 'nsud' else (f.z - f.lo[2])) if axis == 'y' else ((f.y - f.lo[1]) if f.side in 'we' else f.x - f.lo[0])
        size = min(cell, w) * (1 - 0.0); i = np.floor((along - start) / (size + gap)).astype(int); y = ((along - start) - i * (size + gap)) / size; x = (across - (w - size) / 2) / size; on = np.zeros(a.shape, bool); ok = (x >= 0) & (x < 1) & (y >= 0) & (y < 1) & (i >= 0) & ((i + 1) * (size + gap) + start <= (f.size[1] if axis == 'y' else f.size[2]) + 0.5)
        for n, name in enumerate(names): bits = np.array([[c == '#' for c in q] for q in SIGNS[name]]); jx, jy = np.clip((x * 11).astype(int), 0, 10), np.clip((y * 11).astype(int), 0, 10); on |= ok & (i % len(names) == n) & bits[jy, jx]
        c = tone(f, 0.7 + 0 * a, colours, 8, 0)[0]; rgb = np.where(on[..., None], c, rgb); return rgb, a, (c, np.where(on, float(glow), 0.0)) if glow else g
    return m


# ---- the bones of a grown god, with the names that the shared moves use

def bones(r, shoulder=8.6, hip=3.7):
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', (0, 28, 0)); r.bone('torso', 'hips', (0, 30, 0)); r.bone('chest', 'torso', (0, 37, 0)); r.bone('neck', 'chest', (0, 49, 0)); r.bone('head', 'neck', (0, 52, 0)); o = {}
    for n, q in SIDES:
        x = q * (shoulder + 2.9); r.bone(f'{n}_arm', 'chest', (q * (shoulder + 1.6), 46.5, 0)); r.bone(f'{n}_fore', f'{n}_arm', (x, 37, 0)); r.bone(f'{n}_hand', f'{n}_fore', (x, 25.8, 0)); y = q * hip
        r.bone(f'{n}_leg', 'hips', (y, 27, 0)); r.bone(f'{n}_shin', f'{n}_leg', (y, 14, 0)); r.bone(f'{n}_foot', f'{n}_shin', (y, 2.6, 0)); o[f'{n}_arm'] = x; o[f'{n}_leg'] = y; o[f'{n}_hand'] = (x, 23.6, 0)
    return o


def fist(r, n, q, x, mat, w=4.2, y=25.4, knuckles=None):
    """a hand that holds something: the back of it, four fingers closed around, and the thumb over them. What it holds goes through at y 23.6"""
    h = f'{n}_hand'; r.c(h, mat, (x + q * 0.5, y - 1.6, 0.2), (w * 0.62, 4.4, w)); f = knuckles or mat
    for i in range(4): r.c(h, f, (x - q * w * 0.22, y - 0.6 - i * 1.02, -w * 0.1 + 0.12 * (i % 2)), (w * 0.9, 0.96, w * 0.92))
    r.slab(h, f, (x - q * w * 0.30, y - 0.2, -w * 0.52), (18, 0, q * -16), (1.3, 3.0, 1.3), (0.5, 0.8, 0.5))


def face(r, sk, dark, eyes, y=52, w=8.0, d=8.4, h=9.6, nose=1.0, brow=None, tilt=14, mouth=None, cheek=1.0, chin=1.0, age=0, lids=None, white='e8ecea', blind=0, scar=None, lip=None, eye_h=1.75, eye_w=2.0, brow_h=1.1, glow=150):
    """a carved head: skull, brow, sockets with eyes inside, cheekbones, nose, mouth and chin. eyes: colour of the iris; blind: the side whose lid is shut"""
    H = 'head'; z = -d / 2; L = lids or sk; brow = brow or dark
    r.c(H, sk, (0, y + h * 0.60, 0.3), (w, h * 0.78, d - 0.6)); r.c(H, sk, (0, y + h * 0.98, 0.5), (w * 0.8, 0.9, d * 0.8)); r.c(H, sk, (0, y + h * 0.16, 0.1), (w * 0.80, h * 0.34, d * 0.82)); r.c(H, sk, (0, y + 0.35, z + 1.5), (w * 0.44 * chin, 1.5, 2.2))
    e = y + h * 0.545
    r.c(H, sk, (0, e + 2.5, z + 0.2), (w * 0.9, 2.9, 0.9)); r.c(H, dark, (0, e, z + 0.55), (w * 0.88, 2.4, 0.4))
    r.slab(H, sk, (0, e + 1.0, z - 0.1), (-15, 0, 0), (1.6 * nose, 3.7, 1.3), (0.5, 1, 0.5)); r.c(H, sk, (0, e - 2.1, z - 0.4), (2.2 * nose, 1.1, 1.5))
    for q in (1, -1):
        if q == blind: r.c(H, L, (q * w * 0.265, e + 0.05, z + 0.3), (eye_w + 0.5, eye_h + 0.9, 0.7)); r.slab(H, dark, (q * w * 0.265, e - 0.55, z - 0.04), (0, 0, q * 5), (eye_w + 0.3, 0.34, 0.3)); r.slab(H, scar or L, (q * w * 0.31, e + 2.5, z - 0.32), (0, 0, q * 9), (0.36, 2.0, 0.3)); r.slab(H, scar or L, (q * w * 0.27, e - 2.2, z - 0.62), (12, 0, q * 9), (0.36, 1.7, 0.3))
        else:
            def ball(f, c=np.array(hexc(eyes), float), wh=np.array(hexc(white), float), q=q):
                rgb = wh * (0.72 + 0.28 * (1 - f.v))[..., None] + 0 * f.p; g = np.zeros(f.u.shape)
                if f.side == 'n': x, yy = (f.u - 0.5) * f.size[0] + (0.12 if q > 0 else -0.12), (f.v - 0.5) * f.size[1]; on = (np.abs(x) < 0.66) & (np.abs(yy) < 0.7); rgb = np.where(on[..., None], c * (1.12 - 0.5 * f.v)[..., None], rgb); p = (np.abs(x) < 0.34) & (np.abs(yy - 0.05) < 0.34); rgb = np.where(p[..., None], 12.0, rgb); g = np.where(on & ~p, float(glow), 0)
                return rgb, np.full(f.u.shape, 255.0), (rgb, g)
            r.c(H, ball, (q * w * 0.265, e - 0.05, z + 0.42), (eye_w, eye_h, 0.5)); r.c(H, L, (q * w * 0.265, e + eye_h * 0.5 + 0.12, z + 0.22), (eye_w + 0.4, 0.62, 0.7))
        r.slab(H, brow, (q * 0.62, e + 1.55, z - 0.25), (8, q * -9, q * tilt), (w * 0.43, brow_h, 1.2), (0 if q > 0 else 1, 0.5, 0.5))
        r.slab(H, sk, (q * w * 0.33, e - 1.55, z + 0.3), (12, q * -14, q * -10), (w * 0.34, 1.5 * cheek, 1.6)); r.slab(H, sk, (q * w * 0.36, e - 3.0, z + 0.9), (0, q * -12, q * 8), (1.8, 2.8, 2.2)); r.c(H, sk, (q * (w / 2 + 0.28), e - 0.6, 0.6), (0.8, 2.6, 1.7)); r.c(H, dark, (q * (w / 2 + 0.7), e - 0.6, 0.5), (0.12, 1.2, 0.7))
        if age: r.slab(H, dark, (q * w * 0.27, e - 1.25, z - 0.18), (0, 0, q * 8), (2.0, 0.24, 0.3))
    if mouth is not None: r.c(H, dark, (0, y + h * 0.215, z + 0.32), (w * 0.4, 0.5, 0.5)); r.c(H, lip or sk, (0, y + h * 0.17, z + 0.24), (w * 0.34, 0.55, 0.6))
    return e, z


def aim(r, anim_pose, bone, d):
    """the turn (x, y) that makes a weapon, which looks to the front of its bone, point along d: x to its left, y up, z to its back"""
    par = r.bones[bone]['parent']; m = r._matrices(anim_pose)[par][:3, :3]; q = np.array([d[0], -d[1], d[2]], float); q = np.linalg.inv(m) @ (q / np.linalg.norm(q)); q = q / np.linalg.norm(q); return round(math.degrees(math.asin(np.clip(q[1], -1, 1))), 1), round(math.degrees(math.atan2(-q[0], -q[2])), 1)
