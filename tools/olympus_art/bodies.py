"""Bodies that several creatures share, and the ways they move."""
import math
from rig import Rig
from mats import *

SIDES = (('r', -1), ('l', 1))


def humanoid(r, s, skin_, bulk=1.0, legs='man', leg=None, foot=None, belly=None, hands=None, pelvis=None, female=False, arms=True, base=0.0, waist=True):
    """Heroic proportions: 62 * s pixels tall. base raises it all (for those that stand on something that is not legs)."""
    B = lambda x: x * s * bulk; S = lambda *v: tuple(x * s for x in v); y0 = base; Y = lambda y: y0 + y * s
    skin_, leg, belly, hands, pelvis = (getattr(m, 'whole', m) for m in (skin_, leg or skin_, belly or skin_, hands or skin_, pelvis or skin_)); k = 0.84 if female else 1.0
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', (0, Y(28), 0)); r.bone('torso', 'hips', (0, Y(30), 0)); r.bone('chest', 'torso', (0, Y(37), 0)); r.bone('neck', 'chest', (0, Y(49), 0)); r.bone('head', 'neck', (0, Y(52), 0))
    out = {}
    if waist: r.box('hips', pelvis, (-B(6.5), Y(25), -B(4)), (B(13), 6 * s, B(8)))
    out['abs'] = r.box('torso', belly, (-B(6 * k), Y(30), -B(3.7)), (B(12 * k), 8 * s, B(7.4)), form='abs')
    out['chest'] = r.box('chest', skin_, (-B(8.6 * k), Y(40), -B(4.9)), (B(17.2 * k), 9.5 * s, B(9.8)), form='chest')
    r.box('chest', skin_, (-B(7.3 * k), Y(36.5), -B(4.3)), (B(14.6 * k), 4.5 * s, B(8.6)), form='abs')
    r.tilt('chest', skin_, (0, Y(49), 0), (0, 0, 0), (-B(5), -1 * s, -B(3.4)), (B(10), 3 * s, B(6.6)))  # trapezius
    r.box('neck', skin_, (-B(2.7), Y(48.5), -B(2.6)), (B(5.4), 5 * s, B(5.2)))
    if not female:
        for sd in (-1, 1): r.tilt('chest', skin_, (sd * B(4.2), Y(47.6), -B(4.6)), (-5, sd * -5, 0), (-B(3.7), -5.6 * s, -B(1.1)), (B(7.4), 5.6 * s, B(1.8)))  # pectorals
    if arms:
        for n, sd in SIDES:
            ax = sd * B(8.6 * k + 2.9); a = f'{n}_arm'; r.bone(a, 'chest', (sd * B(8.6 * k + 1.6), Y(46.5), 0)); aw = 5.8 * (0.86 if female else 1)
            r.box(a, skin_, (ax - B(aw / 2 + 0.8), Y(43.6), -B(3.8)), (B(aw + 1.6), 6 * s, B(7.6)))                             # shoulder
            r.box(a, skin_, (ax - B(aw / 2), Y(36), -B(aw / 2)), (B(aw), 8.4 * s, B(aw)), form='arm')
            f = f'{n}_fore'; r.bone(f, a, (ax, Y(37), 0)); r.box(f, skin_, (ax - B(aw / 2 - 0.05), Y(31), -B(aw / 2 + 0.2)), (B(aw - 0.1), 6.4 * s, B(aw + 0.3)), form='arm')
            r.box(f, skin_, (ax - B(aw / 2 - 0.6), Y(25.6), -B(aw / 2 - 0.5)), (B(aw - 1.2), 6 * s, B(aw - 1)))
            h = f'{n}_hand'; r.bone(h, f, (ax, Y(25.8), 0)); r.box(h, hands, (ax - B(2.5), Y(22), -B(2.7)), (B(5), 4.2 * s, B(5.4))); r.box(h, hands, (ax - sd * B(2.9) - B(0.9), Y(22.8), -B(3.1)), (B(1.8), 3 * s, B(1.9)))
            out[a] = (ax, Y(46.5)); out[h] = (ax, Y(23.6), 0)
    if legs == 'man':
        for n, sd in SIDES:
            lx = sd * B(3.7); a = f'{n}_leg'; r.bone(a, 'hips', (lx, Y(27), 0)); r.box(a, leg, (lx - B(3.7), Y(19), -B(3.9)), (B(7.4), 8.6 * s, B(7.8)), form='leg'); r.box(a, leg, (lx - B(3.2), Y(13.6), -B(3.4)), (B(6.4), 6 * s, B(6.8)))
            f = f'{n}_shin'; r.bone(f, a, (lx, Y(14), 0)); r.box(f, leg, (lx - B(3.1), Y(8), -B(2.9)), (B(6.2), 6.4 * s, B(6.6)), form='leg'); r.box(f, leg, (lx - B(2.4), Y(2.2), -B(2.2)), (B(4.8), 6.2 * s, B(4.8)))
            h = f'{n}_foot'; r.bone(h, f, (lx, Y(2.6), 0)); r.box(h, foot or skin_, (lx - B(2.9), Y(0), -B(6.2)), (B(5.8), 2.8 * s, B(9.4)))
            out[a] = lx
    elif legs == 'beast':     # hocks to the back and hooves
        for n, sd in SIDES:
            lx = sd * B(4.2); a = f'{n}_leg'; r.bone(a, 'hips', (lx, Y(27.5), 0), (-22, 0, sd * -3)); r.box(a, leg, (lx - B(4.2), Y(18.5), -B(4.6)), (B(8.4), 10 * s, B(9.2)), form='leg'); r.box(a, leg, (lx - B(3.4), Y(13.5), -B(3.6)), (B(6.8), 6 * s, B(7)))
            f = f'{n}_shin'; r.bone(f, a, (lx, Y(14.5), 0), (52, 0, 0)); r.box(f, leg, (lx - B(2.9), Y(5.5), -B(2.6)), (B(5.8), 9.6 * s, B(5.6)))
            g = f'{n}_hock'; r.bone(g, f, (lx, Y(6.3), 0.6 * s), (-38, 0, 0)); r.box(g, leg, (lx - B(2.3), Y(-1.4), -B(2)), (B(4.6), 8 * s, B(4.4)))
            h = f'{n}_foot'; r.bone(h, g, (lx, Y(-0.6), 0), (8, 0, 0)); r.box(h, foot or skin_, (lx - B(3), Y(-4.3), -B(3.8)), (B(6), 4 * s, B(7)))
            out[a] = lx
    return out


def head_man(r, s, skin_, hair_=None, beard=None, eyes='ffffff*', y=52, size=(8, 9.4, 8.6), brow=None, base=0.0, long=0, bone='head'):
    """A head with nose, brow, eyes that glow, hair and a beard of several locks."""
    Y = lambda q: base + q * s; w, h, d = (q * s for q in size); b = r.box(bone, skin_, (-w / 2, Y(y), -d / 2 - 0.4 * s), (w, h, d)); W, H, _ = b['size']
    ey = round(H * 0.42); ew = max(2, round(W * 0.24)); x0 = round(W * 0.14); dark = '3a1a18'
    if W < 6: ew, x0, ey = 1, 0, 1       # on a small face the nose would cover them
    for x in (x0, W - x0 - ew): r.decal(b, 'n', x, ey, ['b' * ew, 'e' * ew] + (['e' * ew] if s > 1.35 else []), {'b': brow or dark, 'e': eyes})
    r.box(bone, skin_, (-0.9 * s, Y(y + 3), -d / 2 - 1.7 * s), (1.8 * s, 3.4 * s, 1.6 * s)); r.box(bone, skin_, (-w * 0.42, Y(y + 5.9), -d / 2 - 0.95 * s), (w * 0.84, 1.2 * s, 1 * s))
    r.decal(b, 'n', round(W * 0.3), H - max(1 if W < 6 else 2, round(H * 0.17)), ['m' * (W - 2 * round(W * 0.3))], {'m': '5a2a26'})
    if hair_:
        r.box(bone, hair_, (-w / 2 - 0.7 * s, Y(y + 7.2), -d / 2 - 0.9 * s), (w + 1.4 * s, 3.2 * s, d + 1.6 * s)); r.box(bone, hair_, (-w / 2 - 0.7 * s, Y(y + 1.5), -d / 2 + 3.4 * s), (w + 1.4 * s, 6.5 * s, d - 2.8 * s))
        for i, x in enumerate((-2.6, 0, 2.6)): r.tilt(bone, hair_, (x * s, Y(y + 3), d / 2 + 0.2 * s), (10 + 4 * (i % 2), 0, x * 2), (-1.7 * s, -(5 + long) * s, -0.8 * s), (3.4 * s, (6 + long) * s, 2 * s), name=f'{bone}_lock{i}')
    if beard:
        r.box(bone, beard, (-w / 2 - 0.35 * s, Y(y - 0.9), -d / 2 - 0.9 * s), (w + 0.7 * s, 3.4 * s, d * 0.62)); r.box(bone, beard, (-w * 0.3, Y(y + 2.1), -d / 2 - 1.3 * s), (w * 0.6, 1.1 * s, 1 * s))
        r.bone(f'{bone}_beard', bone, (0, Y(y + 0.2), -d / 2 + 0.2 * s), (-12, 0, 0))
        for x, l, dz in ((-2.5, 4, 0), (2.5, 4, 0), (0, 6.2, -0.7), (-1.3, 7.6, 0.3), (1.3, 7.6, 0.3)): r.box(f'{bone}_beard', beard, ((x - 1.25) * s, Y(y + 0.4 - l), -d / 2 + (dz - 0.9) * s), (2.5 * s, l * s, 2.3 * s))
    return b


def cape(r, s, mat, width=15, length=36, y=48, z=5.4, base=0.0, parts=3, spread=0.5):
    """a cape in three lengths that can wave"""
    p = 'chest'; l = length / parts
    for i in range(parts):
        n = 'cape' if i == 0 else f'cape{i + 1}'; w = (width + i * spread * 3) * s; r.bone(n, p, (0, base + (y - i * l) * s, (z + i * 0.25) * s), (6 if i == 0 else 0, 0, 0)); m = mat[i] if isinstance(mat, (list, tuple)) else mat
        r.box(n, m if i == parts - 1 else getattr(m, 'plain', m), (-w / 2, base + (y - (i + 1) * l) * s, (z + i * 0.25) * s), (w, l * s, 1)); p = n


def skirt(r, s, mat, trim=None, y=27.5, length=10, w=14.4, d=9.4, straps=None, base=0.0, bulk=1.0):
    """four cloths around the hips; the ones at the front and back follow the legs"""
    w *= bulk; d *= bulk
    for n, z, rot in (('skirt_f', -d / 2, -5), ('skirt_b', d / 2 - 1, 5)): r.bone(n, 'hips', (0, base + y * s, z * s), (rot, 0, 0)); r.box(n, mat, (-w / 2 * s, base + (y - length) * s, z * s), (w * s, length * s, 1.2 * s))
    for n, sd in SIDES: x = sd * w / 2; r.bone(f'skirt_{n}', 'hips', (x * s, base + y * s, 0), (0, 0, sd * -6)); r.box(f'skirt_{n}', mat, ((x - 0.6) * s, base + (y - length) * s, -d / 2 * s), (1.2 * s, length * s, d * s))
    if trim: r.box('hips', trim, (-(w / 2 + 0.5) * s, base + (y - 0.6) * s, -(d / 2 + 0.5) * s), ((w + 1) * s, 2.6 * s, (d + 1) * s))
    if straps:
        for i in range(5): x = (i - 2) * w / 5.2; r.tilt('skirt_f', straps, (x * s, base + (y - 0.4) * s, -(d / 2 + 0.5) * s), (-3, 0, 0), (-1.1 * s, -length * 0.86 * s, -0.5 * s), (2.2 * s, length * 0.86 * s, 1 * s))


def bracers(r, s, mat, o, bulk=1.0, greaves=None, base=0.0, legs=True):
    for n, sd in SIDES:
        ax = o[f'{n}_arm'][0]; r.box(f'{n}_fore', mat, (ax - 3 * s * bulk, base + 27 * s, -3 * s * bulk), (6 * s * bulk, 7 * s, 6 * s * bulk), 0.15 * s)
        if legs: lx = o[f'{n}_leg']; r.box(f'{n}_shin', greaves or mat, (lx - 3.2 * s * bulk, base + 3 * s, -3.4 * s * bulk), (6.4 * s * bulk, 10 * s, 6.6 * s * bulk), 0.1 * s); r.tilt(f'{n}_shin', greaves or mat, (lx, base + 13.4 * s, -3.5 * s * bulk), (0, 0, 45), (-1.9 * s, -1.9 * s, -0.7 * s), (3.8 * s, 3.8 * s, 1.4 * s))


def pauldrons(r, s, mat, o, bulk=1.0, base=0.0, layers=2, spike=None):
    for n, sd in SIDES:
        ax = o[f'{n}_arm'][0]
        for i in range(layers): r.tilt(f'{n}_arm', mat, (ax, base + (50.6 - i * 2.4) * s, 0), (0, 0, sd * (16 - i * 5)), (-(4.4 + i * 0.35) * s * bulk, -3.4 * s, -(4.7 + i * 0.2) * s * bulk), ((8.8 + i * 0.7) * s * bulk, 3.6 * s, (9.4 + i * 0.4) * s * bulk))
        if spike: r.tilt(f'{n}_arm', spike, (ax + sd * 2 * s, base + 50 * s, 0), (0, 0, sd * 28), (-1 * s, 0, -1 * s), (2 * s, 5 * s, 2 * s))


def snake(r, parent, mat, at, count, seg, r0, r1, name='tail', first=(0, 0, 0), bend=(0, 0, 0), direction='back', belly=None, tip=None):
    """a chain of boxes that gets thinner; back: along z, down: hangs, up: rises"""
    x, y, z = at; p = parent; names = []
    for i in range(count):
        t = i / max(1, count - 1); q = r0 + (r1 - r0) * t; n = f'{name}{i + 1}'; r.bone(n, p, (x, y, z), first if i == 0 else bend); m = mat[i] if isinstance(mat, list) else tip if tip and i == count - 1 else mat
        if direction == 'back': r.box(n, m, (x - q / 2, y - q / 2, z - 0.12 * q), (q, q, seg + 0.24 * q)); z += seg
        elif direction == 'front': r.box(n, m, (x - q / 2, y - q / 2, z - seg - 0.12 * q), (q, q, seg + 0.24 * q)); z -= seg
        elif direction == 'up': r.box(n, m, (x - q / 2, y - 0.12 * q, z - q / 2), (q, seg + 0.24 * q, q)); y += seg
        else: r.box(n, m, (x - q / 2, y - seg - 0.12 * q, z - q / 2), (q, seg + 0.24 * q, q)); y -= seg
        p = n; names.append(n)
    return names, (x, y, z)


def quadruped(r, s, mat, length=34, height=26, front=0.0, back=0.0, chest=(15, 16), rump=(13, 13), leg=6.0, paw=None, claws=None, neck_at=(0, 6)):
    """A big cat or dog: body in three parts, legs with three joints, tail apart. Heights in s pixels; the floor is y = 0."""
    H = height * s; L = length * s; cw, ch = chest[0] * s, chest[1] * s; rw, rh = rump[0] * s, rump[1] * s
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, H, 0)); r.bone('front', 'body', (0, H, -L * 0.12)); r.bone('back', 'body', (0, H, L * 0.14))
    r.box('front', mat, (-cw / 2, H - ch * 0.62, -L * 0.52), (cw, ch, L * 0.46), form='back'); r.box('body', mat, (-cw * 0.44, H - ch * 0.5, -L * 0.14), (cw * 0.88, ch * 0.82, L * 0.34)); r.box('back', mat, (-rw / 2, H - rh * 0.58, L * 0.12), (rw, rh, L * 0.38))
    for a, z, w, part in (('f', -L * 0.38, cw, 'front'), ('b', L * 0.36, rw, 'back')):
        for n, sd in SIDES:
            q = leg * s; x = sd * (w / 2 - q * 0.32); up = f'{a}{n}_leg'; lo = f'{a}{n}_shin'; ft = f'{a}{n}_foot'; bk = a == 'b'
            r.bone(up, part, (x, H - 1 * s, z), (-14 if bk else 8, 0, 0)); r.box(up, mat, (x - q * 0.62, H * 0.46, z - q * 0.8), (q * 1.24, H * 0.58, q * (1.75 if bk else 1.5)), form='leg')
            r.bone(lo, up, (x, H * 0.5, z + q * 0.1), (38 if bk else -14, 0, 0)); r.box(lo, mat, (x - q * 0.45, H * 0.14, z - q * 0.38), (q * 0.9, H * 0.4, q * 0.95))
            r.bone(ft, lo, (x, H * 0.16, z + q * 0.06), (-24 if bk else 6, 0, 0)); r.box(ft, paw or mat, (x - q * 0.56, 0.4 * s, z - q * 1.02), (q * 1.12, H * 0.17, q * 1.6))
            if claws:
                for i in (-1, 0, 1): r.box(ft, claws, (x + i * q * 0.36 - 0.6 * s, 0.1 * s, z - q * 1.02 - 1.7 * s), (1.2 * s, 1.6 * s, 2.2 * s))
    return dict(H=H, L=L, neck=(0, H + neck_at[1] * s * 0.6, -L * 0.48), tail=(0, H + rh * 0.24, L * 0.49))


# ---------------------------------------------------------------- moves

def moves_humanoid(r, idle=60, walk=24, stride=30, arm=22, heavy=1.0, beast=False, float_=False, capes=0, tail=None):
    legs = ('r_leg' in r.bones); w = {}; i = {'chest': ((1.6, 0, 0), 0), 'chest.s': ((0.012, 0.008, 0.02), 0), 'head': ((1.2, 2.5, 0), 0.3), 'r_arm': ((1.6, 0, 1.2), 0.1, (0, 0, 3)), 'l_arm': ((1.6, 0, 1.2), 0.6, (0, 0, -3)), 'r_fore': ((2.5, 0, 0), 0.2, (-12, 0, 0)), 'l_fore': ((2.5, 0, 0), 0.7, (-12, 0, 0)), 'hips.p': ((0, 0.5 * r_s(r), 0), 0.25, (0, -0.4, 0))}
    if legs:
        i.update({'r_leg': ((0, 0, 0), 0, (-4, 4, 3)), 'l_leg': ((0, 0, 0), 0, (3, -4, -3)), 'r_shin': ((0, 0, 0), 0, (5, 0, 0)), 'l_shin': ((0, 0, 0), 0, (4, 0, 0))})
        w = {'r_leg': ((-stride, 0, 0), 0), 'l_leg': ((stride, 0, 0), 0), 'r_shin': ((-22, 0, 0), 0.17, (24 if not beast else 10, 0, 0)), 'l_shin': ((-22, 0, 0), 0.67, (24 if not beast else 10, 0, 0)), 'r_foot': ((12, 0, 0), 0.4), 'l_foot': ((12, 0, 0), 0.9)}
        w.update({'hips.p': ((0, 1.1 * r_s(r) * heavy, 0), 0.06, (0, -0.8 * heavy, 0), 2), 'hips': ((0, 6, 2.5 * heavy), 0), 'chest': ((0, -9, -2), 0, (6, 0, 0)), 'r_arm': ((arm, 0, 0), 0, (0, 0, 5)), 'l_arm': ((-arm, 0, 0), 0, (0, 0, -5)), 'r_fore': ((8, 0, 0), 0.1, (-24, 0, 0)), 'l_fore': ((-8, 0, 0), 0.1, (-24, 0, 0)), 'head': ((0, 5, 0), 0, (-4, 0, 0))})
    if capes:
        for k in range(capes): n = 'cape' if k == 0 else f'cape{k + 1}'; i[n] = ((3, 1.5, 1), 0.15 * k, (4 if k == 0 else 1, 0, 0)); w[n] = ((6, 2, 1.5), 0.2 - 0.17 * k, (16 if k == 0 else 7, 0, 0), 2)
    for n in ('skirt_f', 'skirt_b', 'skirt_r', 'skirt_l'):
        if n in r.bones: i[n] = ((1.5, 0, 0), 0.2 if n < 'skirt_c' else 0.6); w[n] = ((10 if n == 'skirt_f' else 8 if n == 'skirt_b' else 0, 0, 0), 0, (-13 if n == 'skirt_f' else 13 if n == 'skirt_b' else 0, 0, 0), 2)
    for n in r.bones:
        if n.endswith('_beard'): i[n] = ((3, 0, 1), 0.1); w[n] = ((5, 0, 2), 0.1, (6, 0, 0), 2)
    if tail:
        for k, n in enumerate(tail): i[n] = ((2, 5, 0), -0.1 * k); w[n] = ((3, 9, 0), -0.12 * k)
    r.wave('idle', idle, i)
    if w: r.wave('walk', walk, w)


def r_s(r):
    """rough scale of a model: one 60th of its height"""
    return max(b['lo'][1] + b['size'][1] for b in r.boxes) / 60


def moves_quadruped(r, walk=22, stride=32, idle=56, tail=(), heads=('head',), necks=()):
    k = r_s(r) * 2; i = {'front.s': ((0.012, 0.012, 0.0), 0), 'body.s': ((0.018, 0.018, 0), 0.02), 'body.p': ((0, 0.25 * k, 0), 0.3)}; w = {'body.p': ((0, 0.8 * k, 0), 0.1, (0, 0, 0), 2), 'front': ((3, 0, 2), 0.05, (0, 0, 0), 1), 'back': ((-3, 0, -2), 0.05)}
    for n, ph in (('fr', 0), ('bl', 0.08), ('fl', 0.5), ('br', 0.58)):
        bk = n[0] == 'b'; w[f'{n}_leg'] = ((-stride, 0, 0), ph); w[f'{n}_shin'] = ((-stride * 0.75, 0, 0), ph + 0.2, ((stride if not bk else stride * 0.4) * 0.6 * (1 if bk else -1), 0, 0)); w[f'{n}_foot'] = ((stride * 0.5, 0, 0), ph + 0.3, (4, 0, 0))
    for h in heads: i[h] = ((2, 4, 0), 0.2 + 0.3 * heads.index(h)); w[h] = ((3, 2, 0), 0.3 + 0.2 * heads.index(h), (0, 0, 0), 2)
    for h in necks: i[h] = ((2.5, 2, 0), 0.1 + 0.3 * necks.index(h)); w[h] = ((3, 0, 0), 0.1 + 0.3 * necks.index(h), (0, 0, 0), 2)
    for q, n in enumerate(tail): i[n] = ((3, 8, 0), -0.12 * q); w[n] = ((4, 10, 0), -0.14 * q)
    r.wave('idle', idle, i); r.wave('walk', walk, w)
