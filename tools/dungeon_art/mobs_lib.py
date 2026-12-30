"""What the creatures of the dungeons share: skeletons, the way of taking moves from the bosses at another speed, magic staffs."""
from creatures import *
from missiles import bone_mat

INKY = ramp('05050a 0c0c16 171826 26283a 3a3e54 585e78'); ICE = ramp('16345c 2c62a0 5a9cd4 94cdf0 cdeefc f6ffff'); FROSTED = ramp('1a2a48 34507c 5c80ac 8cb0d0 c0dcec f0fbff'); ROT = ramp('23261e 3c4232 5c644a 808a68 a6b08a ccd4b0')
BARK = ramp('1a100a 34221a 53382a 77543c 9c7652 c4a078'); LEAF = ramp('10260e 1e4418 356a24 569434 86be4a c2e87a'); GEM = ramp('0a4a2a 18884a 4ad070 b0ffb0 f0fff0'); VIOLET = ramp('1c0a34 3a1668 6a2cb0 9a4ce8 cc92ff f6e4ff'); SOULS = ramp('0a5a5a 1a9c94 3fe0d0 b8fff4 ffffff')
LINEN = ramp('4a3c28 76623f a48c5e ccb482 e6d4a6 f8ecca'); CORAL = ramp('5c1a2a 942c3a cc5048 f08466 ffba94 ffe6d0'); DEEP = ramp('04161e 0a2c3a 124a5a 1e7080 3a9ca4 7cccc8'); SLATE = ramp('1e2026 33363e 4c5058 6a6e76 8c9098 b0b4ba d6dade')


def skeleton(r, s, b, dark, ribs=True, legs=True, width=1.0):
    """bones on their own, in the proportions of the others"""
    S = lambda *v: tuple(q * s for q in v)
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', S(0, 28, 0)); r.bone('torso', 'hips', S(0, 30, 0)); r.bone('chest', 'torso', S(0, 37, 0)); r.bone('neck', 'chest', S(0, 49, 0)); r.bone('head', 'neck', S(0, 52, 0))
    r.box('hips', b, S(-5 * width, 25, -2.6), S(10 * width, 4, 5.2)); r.box('torso', b, S(-1.4, 28, -1), S(2.8, 10, 2.8)); r.box('neck', b, S(-1.3, 48, -1.3), S(2.6, 5, 2.6))
    if ribs:
        for i in range(4): r.box('chest', b, S((-6.4 + i * 0.5) * width, 38 + (3 - i) * 2.9, -3.8), S((12.8 - i) * width, 1.5, 7.4))
    r.box('chest', dark, S(-4.6 * width, 38, -2.4), S(9.2 * width, 11, 4.8)); r.box('chest', b, S(-1.2, 38, -4.3), S(2.4, 11, 1.4)); o = {}
    for n, sd in SIDES:
        ax = sd * 9.4 * width; a = r.bone(f'{n}_arm', 'chest', S(ax - sd * 1.8, 47, 0)); r.box(a, b, S(ax - 1.4, 36.6, -1.4), S(2.8, 11.4, 2.8)); r.box(a, b, S(ax - 2, 45.6, -2), S(4, 3, 4)); f = r.bone(f'{n}_fore', a, S(ax, 37, 0)); r.box(f, b, S(ax - 1.2, 25.6, -1.2), S(2.4, 11.6, 2.4))
        h = r.bone(f'{n}_hand', f, S(ax, 25.8, 0)); r.box(h, b, S(ax - 1.8, 22, -1.8), S(3.6, 4, 3.6)); o[f'{n}_hand'] = S(ax, 23.6, 0); o[f'{n}_arm'] = S(ax, 0)
        if not legs: continue
        lx = sd * 3.3; a = r.bone(f'{n}_leg', 'hips', S(lx, 27, 0)); r.box(a, b, S(lx - 1.6, 13.6, -1.6), S(3.2, 13.6, 3.2)); f = r.bone(f'{n}_shin', a, S(lx, 14, 0)); r.box(f, b, S(lx - 1.4, 2, -1.4), S(2.8, 12, 2.8)); r.box(f, b, S(lx - 2, 12.2, -2.4), S(4, 3, 3)); h = r.bone(f'{n}_foot', f, S(lx, 2.6, 0)); r.box(h, b, S(lx - 2, 0, -5), S(4, 2.4, 7.6)); o[f'{n}_leg'] = lx * s
    return o


def skull(r, s, b, eyes='3fe0d0*', bone='head', y=52, jaw=True):
    k = r.box(bone, b, (-4 * s, (y + 1.6) * s, -4.6 * s), (8 * s, 7.2 * s, 8.4 * s)); W = k['size'][0]; ew = 1 if W < 5 else 2 if W < 8 else 3
    row = 'e' * ew + '.' * (W - 2 * ew) + 'e' * ew; low = 'k' * ew + '.' * (W - 2 * ew) + 'k' * ew; r.decal(k, 'n', 0, 1, [low, row], {'e': eyes, 'k': '120c0c'})
    if jaw: r.bone('jaw', bone, (0, (y + 1.6) * s, -0.4 * s)); j = r.box('jaw', b, (-3 * s, (y - 0.4) * s, -4.6 * s), (6 * s, 2.2 * s, 5.4 * s)); r.decal(j, 'n', 0, 0, ['.k' * j['size'][0]], {'k': '241a16'})
    return k


def warp(r, src, hit, name, want, length=None, hold=False):
    """a move of another creature, so that its blow lands at the tick that is wanted"""
    a = r.anims[src]; length = length or a['len'] * want / hit; T = lambda t: t * want / hit if t <= hit else want + (t - hit) * (length - want) / (a['len'] - hit)
    r.anims[name] = dict(len=length, loop=False, hold=hold, bones={b: {c: [[T(f[0]), *f[1:]] for f in fr] for c, fr in ch.items()} for b, ch in a['bones'].items()})


def over(r, name, keys):
    """changes some bones of a move that exists"""
    a = r.anims[name]; bones = a['bones']; r.anim(name, a['len'], keys, loop=a['loop'], hold=a['hold']); new = r.anims[name]['bones']
    for b, ch in bones.items():
        for c, fr in ch.items(): new.setdefault(b, {}).setdefault(c, fr)


def mirror(r, src, name=None):
    """the same move with the other hand"""
    swap = lambda b: {'r_': 'l_', 'l_': 'r_'}.get(b[:2], b[:2]) + b[2:]; a = r.anims[src]
    r.anims[name or src] = {**a, 'bones': {n: {c: [[f[0], *((f[1], -f[2], -f[3]) if c == 'r' else (-f[1], f[2], f[3]) if c == 'p' else f[1:4]), f[4]] for f in fr] for c, fr in ch.items()} for b, ch in a['bones'].items() if (n := swap(b)) in r.bones and b != 'weapon'}}


def chain(r, name, length, *parts):
    """moves one after the other without going back to rest between them: (move, tick of its blow, tick wanted, last tick that is taken from it)"""
    out = {}; start = 0
    for i, (src, hit, want, cut) in enumerate(parts):
        last = i == len(parts) - 1
        for b, ch in r.anims[src]['bones'].items():
            for c, fr in ch.items():
                for f in fr:
                    if f[0] == 0 and i or f[0] > cut and not last: continue
                    t = start + (want - start) * f[0] / hit if f[0] <= hit else want + (f[0] - hit) * ((length - want) / (r.anims[src]['len'] - hit) if last else 1); out.setdefault(b, {}).setdefault(c, []).append([t, *f[1:]])
        start = want + cut - hit
    for ch in out.values():
        for c, fr in ch.items():
            rest = [1, 1, 1] if c == 's' else [0, 0, 0]
            if fr[0][0] > 0: fr.insert(0, [0, *rest, 's'])
            if fr[-1][0] < length: fr.append([length, *rest, 's'])
    r.anims[name] = dict(len=length, loop=False, hold=False, bones=out)


def only(r, *names):
    """forgets the moves that nobody uses"""
    r.anims = {k: v for k, v in r.anims.items() if k in names}


def lie_down(r, length=26):
    """the end of the bosses is too long for these"""
    warp(r, 'death', 48, 'death', length * 0.72, length, hold=True)


def fixed(r, name, **turns):
    """a part that stays in a pose while the rest goes on"""
    L = r.anims[name]['len']; over(r, name, {b.replace('__', '.'): f'0 {v} / {L} {v}' for b, v in turns.items()})


def staff(r, bone, at, s, L=50, shaft=None, name='weapon', front=False):
    """a stick held upright by the middle: up is y. Returns the point at its top. front: turned like the weapons of the bosses, for their moves"""
    x, y, z = at; r.bone(name, bone, at, (90 if front else 0, 0, 0)); r.box(name, shaft or wood(BARK), (x - 0.9 * s, y - L * 0.52 * s, z - 0.9 * s), (1.8 * s, L * s, 1.8 * s)); return x, y + L * 0.48 * s, z


def crystal(r, bone, at, turn, w, h, mat, name):
    """a tooth of ice that gets thinner in three steps"""
    x, y, z = at; r.bone(name, bone, at, turn)
    for k, y0, l in ((1, -0.06, 0.5), (0.72, 0.4, 0.36), (0.42, 0.7, 0.3)): r.box(name, mat, (x - w * k / 2, y + h * y0, z - w * k / 2), (w * k, h * l, w * k))
    return name


def icy(base=0.58, glow=0.0, seed=41):
    """clear ice: sharp facets of light, white edges"""
    def m(f):
        n = noise(f.p, (3.2, 5, 3.2), seed); t = base + 0.42 * (np.floor(n * 4) / 3 - 0.5) + 0.14 * (f.edge == 0) + 0.1 * (f.v < 0.3); rgb, a, _ = paint(f, t, ICE, 9, ao=False); return rgb, a, (rgb, np.full(f.u.shape, 255.0 * glow)) if glow else None
    return m


def ray(colours, seed=31, top=0.0):
    """light in the air: only shines, and fades upwards"""
    def m(f):
        a = np.clip(1 - f.t, 0, 1) ** 1.3 * (150 + 70 * noise(f.p, (1.4, 40, 1.4), seed)) if f.side not in 'ud' else np.full(f.u.shape, top); rgb = paint(f, 0.5 + 0.4 * (1 - f.t), colours, 6, ao=False)[0]; return rgb, 0 * a, (rgb, a)
    return m
