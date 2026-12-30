"""All that goes with the gods of the North: other shapes that they take, what carries them, who serves them, and what they throw."""
from north import *
import creatures, copy


def merge(b, a, parent, offset, root='rider', skip=()):
    """puts a whole body into another one; its root gets another name and hangs from a bone there"""
    ren = lambda n: root if n == 'root' else n
    for n, q in a.bones.items():
        if n in skip: continue
        b.bones[ren(n)] = dict(parent=parent if n == 'root' else ren(q['parent']), p=tuple(q['p'][i] + offset[i] for i in range(3)), r=q['r'])
    for q in a.boxes: q = dict(q, bone=ren(q['bone']), lo=[q['lo'][i] + offset[i] for i in range(3)], id=len(b.boxes)); b.boxes.append(q)


def upper(a, name, drop=('root', 'hips.p', 'l_leg', 'r_leg', 'l_shin', 'r_shin', 'l_foot', 'r_foot', 'skirt_f', 'skirt_b', 'skirt_r', 'skirt_l')):
    """what a rider keeps of a move: all but the legs"""
    out = {}
    for n, ch in a.anims[name]['bones'].items():
        for c, fr in ch.items():
            if n in drop or f'{n}.{c}' in drop: continue
            out.setdefault('rider' if n == 'root' else n, {})[c] = copy.deepcopy(fr)
    return out


def with_(b, name, length, bones, keys, loop=False, hold=False):
    """a move out of the copied half of one body and the keys for the other one"""
    b.anim(name, length, keys, loop=loop, hold=hold); own = b.anims[name]['bones']
    for n, ch in bones.items():
        if n not in own: own[n] = {c: [f for f in fr if f[0] <= length] or fr[:1] for c, fr in ch.items()}


# ---- Sleipnir

def horse(r, front='', fur_=None):
    """the best of horses, says the Edda, and he has eight legs. Grey, with a mane like cut slate"""
    c = ramp('23262e 3c414c 5c636f 848c97 b0b7bf dadfe3'); coat = smoothm(c, 0.56, 3, 0.10, 0.2); dk = smoothm(c, 0.3, 4, 0.1, 0.16); lt = smoothm(c, 0.72, 5, 0.08, 0.12); mane = locks(ramp('5a6270 8a93a0 b8c0ca dfe4e9 fafcfd'), 0.5, 6, wide=2.2); hoof = smoothm(ramp('14141a 26262e 42424c 666672'), 0.5); lth = leather(ramp('100c0c 221a18 3a2e28 58483c 7a6856'), 3); gd = smoothm(GILT, 0.56); st = iron_(STEEL, 0.55); band = (ramp('10141e 1c2434 2c3850 44546e'), ramp('5c6a80 8c9cb0 bccad8 e4ecf2')); clothb = wool(ramp('141a26 222c3e 36455e 526582 7a8eaa'), 0.5, 3, 0.16, hem=band, width=3.0, sign='eyes')
    H = 35.0; r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, H, 0)); r.bone('front', 'body', (0, H, -10)); r.bone('back', 'body', (0, H, 11)); C = r.c; T = r.slab
    C('front', coat, (0, 38.4, -14), (15.0, 16.0, 17.0)); C('front', coat, (0, 35.0, -22.0), (11.6, 12.4, 5.0)); C('front', dk, (0, 29.8, -13), (9.8, 3.6, 13)); C('body', coat, (0, 38.6, 1.0), (14.2, 14.2, 16.0)); C('body', dk, (0, 31.2, 1.0), (10.4, 2.6, 15.0)); C('back', coat, (0, 39.4, 14.0), (15.4, 14.6, 15.0)); C('back', coat, (0, 40.0, 21.6), (12.0, 11.0, 3.4)); C('back', dk, (0, 46.8, 13.0), (5.0, 1.6, 15)); C('front', coat, (0, 46.6, -11.4), (7.6, 2.8, 12))
    for q in (1, -1): T('front', lt, (q * 7.0, 40.6, -15.4), (18, 0, q * -4), (2.2, 13.0, 8.0)); T('back', lt, (q * 7.2, 40.8, 14.4), (-14, 0, q * -4), (2.2, 11.4, 9.0))
    # four pairs of legs
    for i, (z, part, bk) in enumerate(((-19.5, 'front', 0), (-9.5, 'front', 0), (9.0, 'back', 1), (18.5, 'back', 1))):
        for n, q in SIDES:
            x = q * (5.4 if i in (0, 3) else 6.8); a, f, h = f'h{i}{n}_leg', f'h{i}{n}_shin', f'h{i}{n}_foot'; r.bone(a, part, (x, H, z), (-10 if bk else 6, 0, 0)); r.bone(f, a, (x, 19.0, z + (-0.8 if bk else 0.2)), (22 if bk else -8, 0, 0)); r.bone(h, f, (x, 7.0, z), (-12 if bk else 2, 0, 0))
            T(a, coat, (x, H + 1, z), (0, 0, q * -2), (5.8, 11.6, 8.6 if bk else 7.4), (0.5, 0.9, 0.5)); C(a, coat, (x, 22.4, z - 0.2), (4.4, 8.4, 5.4)); C(f, coat, (x, 18.6, z), (3.8, 4.0, 4.6)); C(f, dk, (x, 12.6, z + 0.2), (2.9, 10.0, 3.4)); C(h, dk, (x, 5.8, z), (3.8, 3.4, 4.2)); C(h, mane, (x, 4.6, z + 0.8), (5.0, 3.6, 5.4)); C(h, hoof, (x, 1.7, z - 0.6), (4.6, 3.4, 5.4)); C(h, st, (x, 0.35, z - 0.6), (4.9, 0.7, 5.8))
    # neck, head, bridle
    r.bone('neck_', 'front', (0, 43, -19), (34, 0, 0)); n = 'neck_'; C(n, coat, (0, 48.0, -20.4), (9.0, 13.0, 11.0)); C(n, coat, (0, 57.0, -20.0), (7.4, 8.6, 8.8)); [C(n, mane, (0, 45.0 + 4.6 * i, -14.6 + 0.9 * i), (2.6, 5.4, 3.4)) for i in range(4)]; [T(n, mane, (3.4 + 0.2 * i, 49.0 + 4.6 * i, -16.4 + 0.9 * i), (4, 0, -8), (1.6, 9.0, 4.8), (0.5, 0.9, 0.5)) for i in range(3)]
    r.bone('head_', n, (0, 61.0, -20.0), (-4, 0, 0)); h = 'head_'; C(h, coat, (0, 62.4, -22.4), (7.6, 7.4, 9.0)); T(h, coat, (0, 61.4, -26.0), (32, 0, 0), (6.2, 5.6, 14.0), (0.5, 0.5, 0.95)); T(h, lt, (0, 64.4, -26.0), (32, 0, 0), (3.4, 1.0, 12.0), (0.5, 0.5, 0.95)); T(h, dk, (0, 54.0, -35.4), (32, 0, 0), (6.0, 5.0, 4.6)); C(h, mane, (0, 66.0, -21.0), (3.0, 2.6, 7.4)); T(h, mane, (0, 66.4, -24.4), (28, 0, 0), (3.0, 1.6, 7.0), (0.5, 0.5, 0.95))
    r.bone('jaw_', h, (0, 58.6, -24.0), (30, 0, 0)); C('jaw_', coat, (0, 57.6, -29.4), (4.8, 2.4, 10.4)); T(h, plain('0a0a0e'), (1.6, 53.6, -37.4), (32, 0, 0), (1.0, 1.4, 0.4)); T(h, plain('0a0a0e'), (-1.6, 53.6, -37.4), (32, 0, 0), (1.0, 1.4, 0.4))
    for q in (1, -1):
        T(h, coat, (q * 2.6, 66.4, -19.6), (-14, q * 14, q * -10), (2.2, 5.4, 1.6), (0.5, 0, 0.5)); T(h, dk, (q * 2.6, 67.0, -20.5), (-14, q * 14, q * -10), (1.2, 3.6, 0.4), (0.5, 0, 0.5)); C(h, plain('0a0a0e'), (q * 3.7, 61.4, -25.4), (0.5, 2.0, 2.6)); C(h, shining('cfe4ff', 200, 'ffffff'), (q * 3.95, 61.6, -25.6), (0.3, 1.2, 1.4)); T(h, coat, (q * 3.4, 63.0, -25.4), (20, 0, q * -8), (1.4, 1.1, 3.6))
        T(h, lth, (q * 3.4, 58.4, -28.8), (32, 0, 0), (0.7, 1.4, 10.0)); T('neck_', lth, (q * 4.4, 53.6, -24.6), (38, 0, q * -6), (0.7, 17.0, 1.2), (0.5, 0.5, 0.5))
    T(h, lth, (0, 57.6, -31.6), (32, 0, 0), (7.0, 6.2, 1.3)); C(h, lth, (0, 63.6, -24.0), (8.2, 1.3, 1.3)); T(h, gd, (0, 63.8, -27.4), (32, 0, 0), (2.4, 2.4, 0.8)); T('front', lth, (0, 38.4, -24.4), (0, 0, 0), (15.8, 2.0, 1.4)); r.disc('front', gd, (0, 38.4, -25.2), 2.2, 0.9, axis='z'); [T('front', lth, (q * 7.7, 38.6, -16), (0, 0, 0), (0.8, 2.0, 17.6)) for q in (1, -1)]
    # the cloth under the rider, and the tail
    C('body', clothb, (0, 46.4, 2.0), (15.2, 1.4, 19.0)); [r.box('body', clothb, (q * 7.6 - 0.6, 33.4, -7.5), (1.3, 13.2, 19.0)) for q in (1, -1)]; C('body', lth, (0, 47.6, 2.0), (9.6, 1.8, 13.0)); C('body', lth, (0, 49.0, 7.6), (8.4, 2.6, 2.4)); C('body', lth, (0, 38.6, -3.0), (15.8, 15.0, 1.6))
    p = 'back'; y, z = 45.0, 22.6; t = []
    for i, (w, l) in enumerate(((4.4, 6), (5.6, 8), (5.4, 8), (3.6, 7))): n = r.bone(f'tail{i + 1}', p, (0, y, z), (-64 if i == 0 else -7, 0, 0)); r.box(n, mane, (-w / 2, y - w / 2, z - 0.6), (w, w, l + 0.8)); t.append(n); p = n; z += l
    return t


def horse_moves(r, t):
    """walk is a gallop in four waves; one step after the other runs through the four pairs"""
    LEG = [f'h{i}{n}' for i in range(4) for n in 'rl']; i = {'body.p': ((0, 0.4, 0), 0), 'neck_': ((2, 1.5, 0), 0.2), 'head_': ((2, 2, 0), 0.5)}; w = {'body.p': ((0, 2.4, 0), 0.05, (0, 0.6, 0), 2), 'body': ((5, 0, 0), 0.0), 'neck_': ((7, 0, 0), 0.1, (8, 0, 0)), 'head_': ((-4, 0, 0), 0.15)}
    for k in range(4):
        for n, q in SIDES: ph = 0.21 * k + (0.08 if q > 0 else 0); w[f'h{k}{n}_leg'] = ((-44, 0, 0), ph); w[f'h{k}{n}_shin'] = ((-34, 0, 0), ph + 0.2, (26, 0, 0) if k > 1 else (24, 0, 0)); w[f'h{k}{n}_foot'] = ((20, 0, 0), ph + 0.3)
    for k, n in enumerate(t): i[n] = ((3, 6, 0), -0.12 * k); w[n] = ((7, 5, 0), -0.14 * k, (22 if k == 0 else 3, 0, 0), 2)
    return i, w


SEAT = {'l_leg': (-62, 0, -26), 'r_leg': (-62, 0, 26), 'l_shin': (70, 0, 0), 'r_shin': (70, 0, 0), 'l_foot': (-10, 0, 0), 'r_foot': (-10, 0, 0), 'skirt_f': (-46, 0, 0), 'skirt_b': (16, 0, 0), 'skirt_l': (0, 0, -34), 'skirt_r': (0, 0, 34), 'cape': (22, 0, 0)}


def seated(r, seat=SEAT, skip=('cape',)):
    """who rides sits, in every move that does not say something else"""
    for a in r.anims.values():
        for b, v in seat.items():
            if b in skip and b in a['bones']: continue
            a['bones'].setdefault(b, {})['r'] = [[0, *v, 'l'], [a['len'], *v, 'l']]


@creature
def odin_rider():
    r = Body('odin_rider', 1.4); t = horse(r); o = odin(); merge(r, o, 'body', (0, 20.5, 3)); i, w = horse_moves(r, t); r.wave('idle', 70, i); r.wave('walk', 18, w)
    for n in ('idle', 'walk'):
        for b, ch in upper(o, 'idle' if n == 'idle' else 'walk').items(): r.anims[n]['bones'].setdefault(b, {c: [[f[0] * r.anims[n]['len'] / o.anims[n]['len'], *f[1:]] for f in fr] for c, fr in ch.items()})
    LEG = lambda k, n, up, lo: {f'h{k}{n}_leg': up, f'h{k}{n}_shin': lo}
    stand = lambda: {}
    with_(r, 'thrust', 28, upper(o, 'thrust'), {'body.p': '8 0,-1,2 / 12 0,-1,-5 i / 28 0,0,0', 'neck_': '8 -10,0,0 / 12 12,0,0 i / 28 0,0,0'})
    with_(r, 'sweep', 34, upper(o, 'sweep'), {'body': '9 0,0,-3 / 16 0,0,4 i / 34 0,0,0', 'neck_': '9 -8,10,0 / 16 4,-14,0 i / 34 0,0,0'}); with_(r, 'gungnir', 46, upper(o, 'gungnir'), {'body': '12 -7,0,0 / 22 -8,0,0 / 26 5,0,0 i / 46 0,0,0', 'neck_': '12 -14,0,0 / 26 10,0,0 i / 46 0,0,0', 'h0r_leg': '12 -50,0,0 / 22 -54,0,0 / 26 -10,0,0 i / 46 0,0,0', 'h0r_shin': '12 80,0,0 / 22 80,0,0 / 26 10,0,0 i / 46 0,0,0'})
    with_(r, 'write', 44, upper(o, 'write'), {'neck_': '10 -8,0,0 / 32 -8,0,0 / 44 0,0,0'})
    # rears: the front four hooves beat the air, and come down at 24
    up = {**{f'h0{n}_leg': f'14 -70,0,0 o / 17 -40,0,0 / 20 -80,0,0 / 24 -10,0,0 i / 40 0,0,0' for n in 'rl'}, **{f'h1{n}_leg': f'14 -50,0,0 o / 17 -78,0,0 / 20 -50,0,0 / 24 -6,0,0 i / 40 0,0,0' for n in 'rl'}, **{f'h{k}{n}_shin': '14 74,0,0 o / 20 70,0,0 / 24 6,0,0 i / 40 0,0,0' for k in (0, 1) for n in 'rl'}, **{f'h{k}{n}_leg': '14 38,0,0 o / 20 40,0,0 / 24 -10,0,0 i / 40 0,0,0' for k in (2, 3) for n in 'rl'}, **{f'h{k}{n}_shin': '14 -6,0,0 / 24 16,0,0 i / 40 0,0,0' for k in (2, 3) for n in 'rl'}}
    rear = {**up, 'body': '14 -40,0,0 o / 20 -42,0,0 / 24 9,0,0 i / 32 6,0,0 / 40 0,0,0', 'body.p': '14 0,8,8 o / 20 0,9,9 / 24 0,-4,-2 i / 32 0,-3,-1 / 40 0,0,0', 'neck_': '14 22,0,0 o / 20 26,0,0 / 24 -10,0,0 i / 40 0,0,0', 'head_': '14 20,0,0 / 24 -10,0,0 i / 40 0,0,0', 'jaw_': '10 14,0,0 / 20 14,0,0 / 24 0,0,0', 'rider': '14 26,0,0 o / 20 28,0,0 / 24 -4,0,0 i / 40 0,0,0'}
    with_(r, 'rear', 44, upper(o, 'plant'), rear)
    # over a hill and down again: up at 12, on the ground at 34
    with_(r, 'leap', 50, upper(o, 'idle'), {'body': '10 6,0,0 / 14 -26,0,0 o / 24 0,0,0 / 33 20,0,0 / 38 8,0,0 / 50 0,0,0', 'body.p': '10 0,-6,0 / 14 0,2,0 / 34 0,-5,0 i / 50 0,0,0', 'neck_': '10 10,0,0 / 14 -20,0,0 / 33 20,0,0 / 50 0,0,0', **{f'h{k}{n}_leg': ('10 20,0,0 / 14 -60,0,0 o / 24 -64,0,0 / 34 -14,0,0 / 50 0,0,0' if k < 2 else '10 -30,0,0 / 14 46,0,0 o / 24 40,0,0 / 34 -16,0,0 / 50 0,0,0') for k in range(4) for n in 'rl'}, **{f'h{k}{n}_shin': '14 40,0,0 / 24 54,0,0 / 34 10,0,0 / 50 0,0,0' for k in range(4) for n in 'rl'}})
    # over the plain, all eight hooves: a cycle
    r.wave('gallop', 14, w)
    for b, ch in upper(o, 'charge').items():
        if b not in ('r_arm', 'r_fore', 'weapon'): r.anims['gallop']['bones'].setdefault(b, ch)
    r.anims['gallop']['bones'].update({b: {'r': [[0, *v, 'l'], [14, *v, 'l']]} for b, v in (('r_arm', (-58, -10, 8)), ('r_fore', (-20, 0, 0)), ('weapon', (72, 0, 0)), ('chest', (24, 0, 0)), ('head', (-20, 0, 0)))})
    low = {**{f'h{k}{n}_leg': '10 -50,0,0 / 60 -50,0,0' for k in (0, 1) for n in 'rl'}, **{f'h{k}{n}_shin': '10 90,0,0' for k in (0, 1) for n in 'rl'}}
    with_(r, 'stun', 60, upper(o, 'stun', drop=('root', 'hips.p', 'l_leg', 'r_leg', 'l_shin', 'r_shin', 'l_foot', 'r_foot', 'cape')), {**low, 'body': '10 18,0,0', 'body.p': '10 0,-9,0', 'neck_': '10 24,0,6 / 30 22,0,-6 / 60 24,0,4', 'head_': '10 14,0,0'}, hold=True)
    with_(r, 'phase', 60, upper(o, 'phase'), {**{b: ' / '.join(f'{float(x.split()[0]) + 10:g} ' + ' '.join(x.split()[1:]) for x in v.split(' / ')) for b, v in rear.items()}})
    for n in ('wake', 'sleep', 'death'): with_(r, n, o.anims[n]['len'], upper(o, n), {'neck_': '10 6,0,0 / 30 6,0,0'}, hold=o.anims[n]['hold'])
    seated(r); r.hang = {'cape': 0.7, 'cape2': 0.35, 'cape3': 0.3, 'tail1': 0.5, 'tail2': 0.3, 'head_beard': 0.2}; r.near, r.middle, r.facezoom, r.faceat = 4.6, (0, 40, 0), 9, (0, 66, -20); return r


# ---- the goats and the chariot

def goat(r, name, x, z, tone_=0.5, grin=False):
    c = ramp('3a2e22 6a563e 9c8460 c8b288 eadab4 f8f0d8'); coat = smoothm(c, tone_, 3, 0.12, 0.22); dk = smoothm(c, tone_ - 0.24, 4); sh = locks(c, tone_ + 0.02, 5, wide=2.2); horn_ = smoothm(ramp('1c1612 3a2e26 62523f 8f7c60 baa888'), 0.5, 4, 0.14, 0.1); hoof = smoothm(ramp('100e0e 24201e 3e3834'), 0.5); lth = leather(HIDE_, 3); st = iron_(STEEL, 0.5); C, T = r.c, r.slab
    b = r.bone(name, 'root', (x, 20, z)); C(b, coat, (x, 21.4, z), (9.4, 11.0, 19.0)); C(b, sh, (x, 17.0, z), (9.0, 6.4, 16.0)); C(b, dk, (x, 27.2, z + 0.6), (4.0, 1.4, 18.0)); C(b, sh, (x, 21.0, z - 9.6), (7.4, 11.0, 3.4)); T(b, coat, (x, 27.0, z + 9.4), (-50, 0, 0), (2.6, 5.4, 2.0), (0.5, 0, 0.5)); C(b, lth, (x, 21.8, z - 3.4), (10.2, 12.0, 2.0)); [C(b, lth, (x + q * 5.0, 22.0, z + 4.0), (0.8, 1.6, 15.0)) for q in (1, -1)]; [C(b, st, (x + q * 5.3, 22.0, z - 3.4), (0.8, 2.4, 2.4)) for q in (1, -1)]
    for i, dz in enumerate((-7.0, 7.0)):
        for n, q in SIDES: a, f = f'{name}{i}{n}_leg', f'{name}{i}{n}_shin'; lx = x + q * 2.9; r.bone(a, b, (lx, 18.0, z + dz), (8 if i == 0 else -12, 0, 0)); r.bone(f, a, (lx, 9.8, z + dz), (-12 if i == 0 else 24, 0, 0)); C(a, coat, (lx, 14.6, z + dz), (3.8, 9.6, 5.0)); C(f, dk, (lx, 5.8, z + dz), (2.6, 8.8, 2.8)); C(f, hoof, (lx, 1.2, z + dz - 0.3), (3.2, 2.4, 3.6))
    n = r.bone(f'{name}_neck', b, (x, 24.4, z - 9.0), (34, 0, 0)); C(n, coat, (x, 28.8, z - 9.8), (5.6, 10.4, 6.4)); C(n, sh, (x, 26.6, z - 12.6), (4.4, 8.0, 1.8)); h = r.bone(f'{name}_head', n, (x, 33.0, z - 10.0), (8, 0, 0)); C(h, coat, (x, 34.6, z - 11.6), (5.6, 5.6, 6.0)); T(h, coat, (x, 34.0, z - 14.0), (26, 0, 0), (4.0, 4.0, 6.6), (0.5, 0.5, 0.95)); T(h, dk, (x, 31.4, z - 19.0), (26, 0, 0), (3.4, 2.4, 1.4)); T(h, sh, (x, 30.4, z - 16.4), (-10, 0, 0), (2.4, 6.0, 1.8), (0.5, 1, 0.5))
    if grin: [T(h, tooth(3), (x + (i - 1) * 1.0, 30.3, z - 18.6), (26, 0, 0), (0.7, 1.3, 0.6)) for i in range(3)]
    for q in (1, -1):
        C(h, shining('ffe28a', 200, 'fff8dc'), (x + q * 2.85, 35.0, z - 13.4), (0.3, 1.3, 1.6)); T(h, coat, (x + q * 3.4, 34.6, z - 10.0), (0, q * -10, q * 26), (4.0, 1.6, 0.9), (0 if q > 0 else 1, 0.5, 0.5)); r.horn(h, horn_, (x + q * 1.9, 37.0, z - 11.0), [(60, q * 14, 0), (-38, q * 8, 0), (-40, q * 8, 0), (-30, q * 6, 0)], [4.4, 4.4, 4.0, 3.0], [2.8, 2.4, 1.9, 1.2], f'{name}horn{"l" if q > 0 else "r"}')
    return name


@creature
def thor_chariot():
    r = Body('thor_chariot', 1.3); r.bone('root', None, (0, 0, 0)); goat(r, 'grisnir', -8.4, -36, 0.52); goat(r, 'gnjostr', 8.4, -34, 0.36, True); w = shaft(ramp('2a1a10 4c3018 744c28 9c6e3e c49660'), 3, 0.52); pl = smoothm(ramp('2a1a10 4c3018 744c28 9c6e3e c49660'), 0.5, 5); st = iron_(STEEL, 0.5); kn = inlay(pl, GILT); gd = smoothm(GILT, 0.55); lth = leather(HIDE_, 3); C, T = r.c, r.slab
    r.bone('car', 'root', (0, 9, 6)); c = 'car'; C(c, pl, (0, 10.4, 6), (24, 2.4, 20)); C(c, st, (0, 9.0, 6), (28.4, 1.6, 1.6)); C(c, w, (0, 13.0, -22), (2.0, 2.0, 40)); T(c, w, (0, 21.4, -36), (0, 0, 0), (22.0, 1.6, 1.6)); [T(c, lth, (q * 8.4, 21.0, -36), (0, 0, 0), (1.4, 3.6, 2.4)) for q in (1, -1)]
    C(c, kn, (0, 18.4, -4.4), (24, 14.6, 1.8)); C(c, st, (0, 26.2, -4.4), (25, 1.6, 2.6)); [(C(c, kn, (q * 12.2, 16.6, 4.4), (1.6, 11.0, 16)), T(c, st, (q * 12.2, 23.0, 4.0), (14, 0, 0), (2.2, 1.4, 17.4)), T(c, gd, (q * 11.0, 29.0, -4.4), (0, 0, 0), (2.4, 5.4, 2.4))) for q in (1, -1)]
    for n, q in SIDES:     # wheels of planks with an iron rim: no spokes
        a = r.bone(f'{n}_wheel', c, (q * 14.6, 9, 6)); r.disc(a, pl, (q * 14.6, 9, 6), 8.2, 1.8, axis='x'); r.disc(a, st, (q * 15.6, 9, 6), 2.6, 1.6, axis='x'); C(a, pl, (q * 15.4, 9, 6), (0.8, 13.6, 2.0))
        for i in range(8): T(a, st, (q * 14.6, 9, 6), (45 * i, 0, 0), (2.4, 1.6, 7.2), (0.5, -4.7, 0.5))
    o = thor(); merge(r, o, 'car', (0, 11.6, 8)); reins = r.bone('reins', 'car', (0, 36, -4)); [T('reins', lth, (q * 6.6, 38.0, -5.6), (-9, q * 4, 0), (0.6, 0.8, 30), (0.5, 0.5, 1)) for q in (1, -1)]
    g = {}
    for k, name in enumerate(('grisnir', 'gnjostr')):
        g[f'{name}.p'] = ((0, 1.8, 0), 0.05 + 0.1 * k, (0, 0.6, 0)); g[name] = ((5, 0, 0), 0.1 * k); g[f'{name}_neck'] = ((-6, 0, 0), 0.1 + 0.1 * k); g[f'{name}_head'] = ((4, 0, 0), 0.2 + 0.1 * k)
        for i in (0, 1):
            for n, q in SIDES: ph = 0.1 * k + 0.45 * i + (0.08 if q > 0 else 0); g[f'{name}{i}{n}_leg'] = ((-48, 0, 0), ph); g[f'{name}{i}{n}_shin'] = ((-34, 0, 0), ph + 0.2, (20 if i else -14, 0, 0))
    ride = {**g, 'car.p': ((0, 0.6, 0), 0, (0, 0, 0), 2), 'car': ((1.4, 0, 1.0), 0.1), 'chest': ((3, 0, 0), 0.1, (12, 0, 0)), 'head': ((2, 0, 0), 0.2, (-10, 0, 0)), 'cape': ((9, 3, 0), 0, (38, 0, 0), 2), 'head_beard': ((6, 0, 2), 0, (-10, 0, 0), 2)}
    r.wave('ride', 14, ride); S_ = {'r_arm': (-150, 0, 18), 'r_fore': (-26, 0, 0), 'weapon': (66, 0, 0), 'l_arm': (-62, 14, 0), 'l_fore': (-22, 0, 0), 'l_leg': (-16, 0, -10), 'r_leg': (10, 0, 10), 'l_shin': (22, 0, 0), 'r_shin': (10, 0, 0)}
    r.anims['ride']['bones'].update({b: {'r': [[0, *v, 'l'], [14, *v, 'l']]} for b, v in S_.items()})
    for n, q in SIDES: r.anims['ride']['bones'][f'{n}_wheel'] = {'r': [[0, 0, 0, 0, 'l'], [14, 180, 0, 0, 'l']]}
    r.anims['idle'] = r.anims['walk'] = r.anims['ride']; [r.anims.__setitem__(n, dict(r.anims['ride'], loop=False, hold=True, len=o.anims[n]['len'])) for n in ('stun', 'death', 'sleep', 'wake', 'phase')]
    r.hang = {'cape': 0.5, 'head_beard': 0.3}; r.near, r.middle, r.facezoom, r.faceat = 4.8, (0, 36, -14), 10, (0, 30, -40); return r


# ---- what Loki turns into

@creature
def loki_falcon():
    r = Body('loki_falcon', 1.0, 3); br = smoothm(ramp('3a2618 5e4028 86623e b08c5c d8ba88'), 0.5, 3); cr = smoothm(ramp('8c7450 b89e74 dcc8a0 f4e8cc fffaf0'), 0.6, 4); dk = smoothm(ramp('1a120e 30221a 4a362a 6a503e'), 0.5); yl = smoothm(ramp('6a4a10 b08020 e8b83c ffe28a'), 0.6); C, T = r.c, r.slab
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 12, 0)); T('body', br, (0, 12.6, -2.6), (8, 0, 0), (6.0, 5.6, 7.4)); T('body', br, (0, 12.4, 3.4), (4, 0, 0), (4.8, 4.4, 7.0)); T('body', br, (0, 12.6, 7.4), (0, 0, 0), (3.4, 2.8, 4.0)); T('body', cr, (0, 11.0, -3.4), (18, 0, 0), (5.0, 4.4, 7.0)); T('body', cr, (0, 10.8, 2.6), (-8, 0, 0), (3.8, 2.6, 6.4)); r.bone('head', 'body', (0, 13.4, -6.6)); C('head', br, (0, 14.6, -8.6), (5.0, 4.8, 5.4)); C('head', cr, (0, 13.0, -9.0), (4.2, 2.4, 4.6)); T('head', yl, (0, 14.0, -11.2), (24, 0, 0), (1.8, 1.8, 2.6), (0.5, 0.5, 0.9)); T('head', dk, (0, 13.0, -13.2), (58, 0, 0), (1.3, 1.3, 1.8))
    for q in (1, -1):
        C('head', shining('ffb030', 220, 'fff0c0'), (q * 2.5, 15.0, -10.0), (0.3, 1.3, 1.3)); C('head', dk, (q * 2.45, 13.0, -9.4), (0.5, 2.6, 1.2)); T('head', br, (q * 2.0, 16.2, -9.8), (10, 0, q * -12), (1.8, 0.8, 3.2)); C('body', yl, (q * 1.8, 7.6, 3.0), (1.2, 3.0, 1.2)); [T('body', dk, (q * 1.8 + (i - 1) * 0.9, 6.2, 2.6), (30, 0, 0), (0.6, 0.7, 2.4)) for i in range(3)]
        a = r.bone(f'{"l" if q > 0 else "r"}_wing', 'body', (q * 3.2, 14.2, -2.6)); b = r.bone(f'{"l" if q > 0 else "r"}_tip', a, (q * 16.2, 14.2, -3.0)); r.box(a, br, (min(q * 3.0, q * 16.6), 13.6, -5.0), (13.6, 1.6, 4.4)); r.box(b, br, (min(q * 16.0, q * 26.0), 13.7, -5.2), (10.0, 1.3, 3.4))
        for i in range(5): feather_(r, a, (q * (4.6 + 2.8 * i), 14.0 - 0.15 * (i % 2), -1.4), (90, 0, q * 0), 3.3, 9.6 + 0.4 * i, FEATHERS[i % 2], seed=i, t=0.5)
        for i in range(6): feather_(r, b, (q * (18.0 + 1.9 * i), 14.0 - 0.15 * (i % 2), -2.2 - 0.4 * i), (90, q * (8 + 8 * i), 0), 2.6, 12.4 - 0.5 * i, FEATHERS[i % 2], seed=10 + i, t=0.45)
    t = r.bone('tail', 'body', (0, 12.6, 6.0)); [feather_(r, 'tail', (x * 1.5, 12.6 - 0.12 * abs(x), 5.0), (92, x * -5, 0), 2.6, 10.6 - 0.5 * abs(x), FEATHERS[abs(x) % 2], seed=20 + x, t=0.45) for x in (-2, -1, 0, 1, 2)]
    fl = lambda a, b: {'l_wing': ((0, 0, a), 0), 'r_wing': ((0, 0, -a), 0), 'l_tip': ((0, 0, b), -0.16), 'r_tip': ((0, 0, -b), -0.16), 'body.p': ((0, -1.6, 0), 0.02), 'head': ((3, 0, 0), 0.1), 'tail': ((5, 0, 0), 0.2)}
    r.wave('idle', 14, fl(34, 26)); r.wave('walk', 9, fl(40, 30)); r.anim('dive', 12, {'l_wing': '4 0,58,-20 o', 'r_wing': '4 0,-58,20 o', 'l_tip': '4 0,-14,0 o', 'r_tip': '4 0,14,0 o', 'tail': '4 0,0,0', 'body': '4 6,0,0', 'head': '4 -6,0,0'}, hold=True); r.near, r.middle, r.facezoom, r.faceat = 8, (0, 12, 0), 24, (0, 13, -8); return r


@creature
def loki_salmon():
    r = Body('loki_salmon', 1.3, 3); c = ramp('26343c 48606a 7a949a b4c6c4 e6eee8 ffffff'); rose = ramp('6a2c2c a85048 dc8468 f8baa0'); C, T = r.c, r.slab
    def scale_(f):
        t = 0.5 + 0.3 * (0.5 - np.clip((f.y - 4.4) / 9.0, 0, 1)); x, y, a, b = cells(f, 1.6, 1.2, 3); t = t + 0.1 * (y > 0) + 0.06 * (a - 0.5); rgb, al, _ = tone(f, t, c, 10, 0.08); rgb = np.where((np.abs(f.y - 8.6) < 0.9)[..., None], tone(f, t + 0.05, rose, 8, 0.05)[0], rgb); dot = (noise(f.p, 0.55, 9) > 0.86) & (f.y > 10.4); return np.where(dot[..., None], np.array(hexc('1c262c'), float), rgb), al, None
    r.bone('root', None, (0, 0, 0)); r.bone('front', 'root', (0, 8.6, 0)); r.bone('back', 'front', (0, 8.6, 3)); r.bone('fin', 'back', (0, 8.6, 12)); C('front', scale_, (0, 8.8, -1.6), (4.4, 8.4, 10.0)); C('front', scale_, (0, 8.8, -7.6), (4.0, 7.2, 3.6)); T('front', smoothm(c, 0.46, 7), (0, 9.2, -10.6), (10, 0, 0), (3.6, 5.2, 5.0)); T('front', smoothm(c, 0.42, 7), (0, 9.4, -13.6), (16, 0, 0), (2.8, 3.0, 4.6)); T('front', smoothm(c, 0.66, 8), (0, 7.4, -12.4), (-10, 0, 0), (2.6, 1.7, 6.4)); C('front', plain('1a1216'), (0, 8.2, -13.4), (2.9, 0.4, 3.0))
    C('back', scale_, (0, 8.7, 6.0), (3.8, 6.6, 6.4)); C('back', scale_, (0, 8.6, 10.6), (2.8, 4.6, 5.0)); fin_ = smoothm(ramp('3a2c30 6a4a4c 9c706a d0a090'), 0.5); T('fin', fin_, (0, 9.4, 12.4), (30, 0, 0), (0.8, 3.4, 7.4), (0.5, 0.3, 0)); T('fin', fin_, (0, 7.8, 12.4), (-30, 0, 0), (0.8, 3.4, 7.4), (0.5, 0.7, 0)); T('front', fin_, (0, 12.4, -1.0), (22, 0, 0), (0.8, 3.6, 6.0), (0.5, 0, 0.5)); T('back', fin_, (0, 4.8, 6.6), (30, 0, 0), (0.7, 2.8, 3.6), (0.5, 1, 0.5))
    for q in (1, -1): r.slab('front', fin_, (q * 2.0, 6.0, -5.6), (10, q * 34, q * -30), (5.0, 0.7, 3.0), (0 if q > 0 else 1, 0.5, 0.3), name=f'f{"l" if q > 0 else "r"}'); C('front', shining('f0a030', 120, 'f0a030'), (q * 1.8, 10.2, -11.4), (0.3, 1.3, 1.3)); C('front', plain('0c1014'), (q * 1.92, 10.2, -11.4), (0.3, 0.7, 0.7))
    sw = {'front': ((0, 14, 0), 0), 'back': ((0, 22, 0), -0.2), 'fin': ((0, 30, 0), -0.36), 'fl': ((0, 0, 16), 0), 'fr': ((0, 0, -16), 0)}; r.wave('idle', 12, sw); r.wave('walk', 8, sw); r.near, r.middle, r.facezoom, r.faceat = 14, (0, 8, -2), 30, (0, 8, -10); return r


@creature
def loki_fly():
    r = Body('loki_fly', 0.55, 3); bd = iron_(ramp('10241e 1c4a3c 2f7a5c 5cb486 b0ecc4'), 0.5, 3); dk = smoothm(ramp('0c0c10 1c1c22 34343c 54545e'), 0.5); red = iron_(ramp('5a1c0a 963610 cc5e1c f0963c ffd090'), 0.55); C, T = r.c, r.slab
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, 10, 0)); C('body', bd, (0, 10, 0), (7.4, 7.0, 8.0)); T('body', bd, (0, 9.6, 6.0), (-14, 0, 0), (6.8, 6.2, 9.0)); T('body', dk, (0, 9.6, 7.4), (-14, 0, 0), (7.1, 6.5, 1.4)); r.bone('head', 'body', (0, 10.6, -4)); C('head', dk, (0, 10.4, -6.2), (5.4, 5.2, 4.0)); T('head', dk, (0, 7.4, -7.0), (-10, 0, 0), (1.2, 4.0, 1.2), (0.5, 0.6, 0.5))
    for q in (1, -1):
        T('head', red, (q * 2.5, 11.0, -6.6), (0, q * -14, q * -6), (3.2, 4.4, 4.2)); C('head', shining('ffb040', 180, 'ffe8b0'), (q * 2.9, 12.0, -8.7), (1.2, 1.0, 0.3)); T('head', dk, (q * 0.8, 13.0, -7.6), (60, q * 12, 0), (0.5, 2.8, 0.5), (0.5, 0, 0.5))
        for i in range(3): r.slab('body', dk, (q * 3.4, 7.4, -2.4 + 2.6 * i), ((i - 1) * -14, 0, q * -46), (0.8, 5.4, 0.8), (0.5, 1, 0.5), name=f'leg{q}{i}'); r.slab(f'leg{q}{i}', dk, (q * 3.4, 2.2, -2.4 + 2.6 * i), (0, 0, q * 40), (0.6, 4.4, 0.6), (0.5, 1, 0.5))
        def wing(f): v = (np.abs(((f.x * 0.5 + f.z * q * 0.0 + f.z * 0.3) % 3.4) - 1.7) < 0.22) | (f.edge / f.k < 0.5); rgb = np.where(v[..., None], np.array(hexc('5a7a80'), float), np.array(hexc('cfe8ec'), float)); return rgb, np.where(v, 235.0, 120.0), None
        a = r.bone(f'{"l" if q > 0 else "r"}_wing', 'body', (q * 2.4, 13.4, 0), (0, q * 24, 0)); r.box(a, wing, (min(q * 2.0, q * 16.0), 13.2, -1.6), (14.0, 0.4, 7.4))
    f = {'l_wing': ((0, 0, 44), 0, (0, 0, -20)), 'r_wing': ((0, 0, -44), 0, (0, 0, 20)), 'body.p': ((0, 0.8, 0), 0.2)}; r.wave('idle', 3, f, steps=4); r.wave('walk', 3, f, steps=4); r.near, r.middle, r.facezoom, r.faceat = 14, (0, 10, 0), 26, (0, 10, -6); return r


# ---- Huginn and Muninn, and what else belongs to the fight of Odin

@creature
def raven_():
    r = Body('raven', 1.25, 3); r.bone('root', None, (0, 0, 0)); raven(r, 'root', (0, 0, 0), 0, 'bird', 1.0); wg = smoothm(ramp('06070c 0e1220 1b2338 303e60 566a9c'), 0.5, 6, 0.06, 0.2); D = (ramp('0a0d18 161c2e 263050 3e4e78 6a80b0'), ramp('080a12 12172a 202a46 344468 5a70a0'))
    for q in (1, -1):
        s_ = 'l' if q > 0 else 'r'; a = r.bone(f'{s_}_wing', 'bird', (q * 1.6, 5.4, -1.0)); b = r.bone(f'{s_}_tip', a, (q * 8.4, 5.4, -1.2)); r.box(a, wg, (min(q * 1.4, q * 8.6), 5.0, -2.4), (7.2, 1.0, 2.8)); r.box(b, wg, (min(q * 8.2, q * 13.6), 5.05, -2.4), (5.4, 0.8, 2.2)); [feather_(r, a, (q * (2.6 + 1.9 * i), 5.2 - 0.1 * (i % 2), 0.0), (90, 0, 0), 2.2, 5.6 + 0.3 * i, D[i % 2], D[0], seed=i, t=0.35) for i in range(4)]; [feather_(r, b, (q * (9.4 + 1.25 * i), 5.2 - 0.1 * (i % 2), -0.6 - 0.2 * i), (90, q * (8 + 10 * i), 0), 1.7, 7.4 - 0.4 * i, D[i % 2], D[0], seed=9 + i, t=0.3) for i in range(5)]
    fly = lambda a, b: {'l_wing': ((0, 0, a), 0), 'r_wing': ((0, 0, -a), 0), 'l_tip': ((0, 0, b), -0.16), 'r_tip': ((0, 0, -b), -0.16), 'bird.p': ((0, -0.8, 0), 0.02), 'bird_head': ((3, 0, 0), 0.1)}
    r.wave('idle', 12, fly(36, 28)); r.wave('walk', 9, fly(42, 30)); r.anim('dive', 10, {'l_wing': '4 0,54,-24 o', 'r_wing': '4 0,-54,24 o', 'bird': '4 16,0,0'}, hold=True)
    # the folded wings belong to who sits
    for n in ('bird_wl', 'bird_wr'): r.boxes = [b for b in r.boxes if b['bone'] != n and r.bones.get(b['bone'], {}).get('parent') != n]
    r.near, r.middle, r.facezoom, r.faceat = 14, (0, 5, 0), 40, (0, 6, -3); return r


def slate_(seed=1, base=0.48): return smoothm(ramp('1c2028 30363f 4a525c 6a737c 929a9f bcc2c2'), base, seed, 0.2, 0.14, grain=4.0)


@creature
def runestone():
    """grows out of the ground and keeps one blow away from whoever stands behind it"""
    r = Body('runestone', 1.25, 3); r.bone('root', None, (0, 0, 0)); r.bone('stone', 'root', (0, 0, 0)); a = slate_(3); C, T = r.c, r.slab; line = ramp('5a2018 9a3a28 d06a4a f0a888')
    face_ = carved(beads(a, line), ('tree', 'wave', 'eye', 'house'), ramp('8a5a10 d8a030 ffdc78 fff6cc'), 6.0, 150, 'ns', 1.2, 5.0)
    C('stone', face_, (0, 17.0, 0), (17, 34, 5.4)); T('stone', a, (-1.0, 33.4, 0), (0, 0, 7), (14.6, 5.4, 5.0)); T('stone', a, (1.6, 36.8, 0), (0, 0, -9), (9.0, 4.4, 4.4)); [T('stone', a, (q * 8.0, 14.0, 0.2), (0, 0, q * 4), (2.4, 25.0, 4.6)) for q in (1, -1)]
    for i, (x, z, w, h) in enumerate(((-7, -4, 6, 5), (3, -5, 5, 4), (8, 1, 5, 6), (-3, 4.6, 7, 5), (6, 5, 4, 3))): T('root', slate_(5 + i, 0.4), (x, h * 0.3, z), (12 * (i % 3 - 1), 30 * i, 8 * (i % 2)), (w, h, w * 0.8))
    r.anim('idle', 40, {'stone': '0 0,0,0'}, loop=True); r.anims['walk'] = r.anims['idle']; r.anim('rise', 14, {'stone.p': '0 0,-40,0 / 10 0,1,0 o / 14 0,0,0', 'root.p': '0 0,-3,0 / 6 0,0,0'}, hold=True); r.anim('fall', 14, {'stone.p': '2 0.8,0,0 / 4 -0.8,-2,0 / 14 0,-42,0 i'}, hold=True); r.near, r.middle, r.facezoom, r.faceat = 11, (0, 18, 0), 22, (0, 22, 0); return r


@creature
def rune():
    """a tablet of light and slate that turns beside him: whoever breaks it takes the aim from his spear"""
    r = Body('rune', 1.6, 4); r.bone('root', None, (0, 0, 0)); r.bone('stone', 'root', (0, 6, 0)); a = slate_(4, 0.42); gd = smoothm(GILT, 0.6); C, T = r.c, r.slab
    C('stone', carved(a, ('spear',), ramp('b07818 f0c048 fff0a0 ffffff'), 7.4, 255, 'ns', 0.4, 0.8), (0, 6, 0), (8.4, 9.0, 2.2)); T('stone', a, (0, 10.6, 0), (0, 0, 45), (4.8, 4.8, 1.8)); T('stone', a, (0, 1.6, 0), (0, 0, 45), (4.6, 4.6, 1.7)); [C('stone', gd, (q * 4.4, 6, 0), (0.9, 9.6, 2.7)) for q in (1, -1)]; C('stone', gd, (0, 10.6, 0), (9.4, 0.9, 2.7)); C('stone', gd, (0, 1.4, 0), (9.4, 0.9, 2.7))
    r.anims['idle'] = dict(len=60, loop=True, hold=False, bones={'stone': {'r': [[0, 0, 0, 0, 'l'], [60, 0, 360, 0, 'l']], 'p': [[0, 0, 0, 0, 's'], [30, 0, 1.4, 0, 's'], [60, 0, 0, 0, 's']]}}); r.anims['walk'] = r.anims['idle']; r.near, r.middle, r.facezoom, r.faceat = 30, (0, 6, 0), 34, (0, 6, 0); return r


@creature
def serpent():
    """She who was put over his face, and drips. Hangs from the roof of the cave; the middle of the figure is where the rock begins"""
    r = Body('serpent', 2.2, 2); c = ramp('10201a 1e3a2c 34583e 567e54 88a874 c4d4a0'); bl = ramp('5a5a38 8c8a58 bcb884 e4dfb0 f8f4d4'); m = hide(c, 4.2, 3.4, 0.46, 4, belly=bl, rough=0.06); bm = smoothm(bl, 0.55, 5); fang = tooth(3); mouth = smoothm(ramp('3a1420 6a2838 a04c58 d08088'), 0.5); C, T = r.c, r.slab
    r.bone('root', None, (0, 0, 0)); rock = slate_(9, 0.34); C('root', rock, (0, -5, 0), (13, 12, 13)); T('root', rock, (0, -14, 0), (0, 30, 0), (9.4, 10, 9.4)); T('root', rock, (0, -22, 0), (0, 12, 0), (6.0, 10, 6.0)); T('root', rock, (0, -29, 0), (0, 40, 0), (3.0, 7, 3.0))
    n = 26; pts = []
    for i in range(n + 1): a = i * 0.62; R = 10.2 - 2.6 * i / n; pts.append((math.cos(a) * R, -3.0 - i * 0.78, math.sin(a) * R))
    for i in range(n):
        a, b = np.array(pts[i]), np.array(pts[i + 1]); d = b - a; L = float(np.linalg.norm(d)); w = 5.2 + 0.7 * math.sin(math.pi * min(1, i / 12)); yaw = math.degrees(math.atan2(d[0], d[2])); pit = -math.degrees(math.asin(d[1] / L)); T('root', m, tuple((a + b) / 2), (-pit if False else pit, yaw, 0), (w, w * 0.86, L + 1.6))
    p = 'root'; at = np.array(pts[-1]); x, y, z = at; names = []
    for i, (L, w, t) in enumerate(((7, 5.4, (-66, 200, 0)), (7, 5.0, (-14, 0, 0)), (7, 4.7, (18, 0, 0)), (7, 4.4, (26, 0, 0)), (6, 4.2, (22, 0, 0)))): b = r.bone(f'n{i}', p, (x, y, z), t); r.box(b, m, (x - w / 2, y - w * 0.43, z - 0.8), (w, w * 0.86, L + 1.6)); C(b, bm, (x, y - w * 0.40, z + L / 2), (w * 0.7, w * 0.16, L + 1.2)); p = b; names.append(b); z += L
    h = r.bone('head', p, (x, y, z), (-26, 0, 0)); C(h, m, (x, y + 0.6, z + 4.4), (7.0, 4.6, 8.6)); T(h, m, (x, y + 0.5, z + 8.0), (8, 0, 0), (5.0, 3.6, 6.6), (0.5, 0.5, 0.1)); [T(h, m, (x + q * 2.7, y + 2.8, z + 5.2), (8, q * -8, q * -14), (2.2, 1.2, 5.6)) for q in (1, -1)]; [C(h, shining('e8f05a', 230, 'ffffd0'), (x + q * 3.5, y + 1.7, z + 6.4), (0.4, 1.5, 2.0)) for q in (1, -1)]; [C(h, plain('10140c'), (x + q * 3.65, y + 1.7, z + 6.4), (0.4, 1.5, 0.6)) for q in (1, -1)]; C(h, mouth, (x, y - 1.2, z + 7.0), (4.4, 0.8, 9.0)); [T(h, fang, (x + q * 1.7, y - 1.0, z + 12.0), (12, 0, 0), (0.8, 3.6, 0.8), (0.5, 1, 0.5)) for q in (1, -1)]
    j = r.bone('jaw', h, (x, y - 1.6, z + 1.0), (18, 0, 0)); C(j, m, (x, y - 2.6, z + 6.4), (5.4, 1.8, 10.0)); C(j, mouth, (x, y - 1.6, z + 6.6), (3.8, 0.5, 8.4))
    r.wave('idle', 120, {**{b: ((3, 4, 2), -0.1 * i) for i, b in enumerate(names)}, 'head': ((4, 6, 3), -0.6), 'jaw': ((5, 0, 0), 0.2, (4, 0, 0))}); r.anims['walk'] = r.anims['idle']; r.anim('drip', 30, {'jaw': '8 22,0,0 o / 18 22,0,0 / 30 0,0,0', 'head': '8 -10,0,0 / 18 -10,0,0 / 30 0,0,0', 'n3': '8 -6,0,0 / 18 -6,0,0 / 30 0,0,0'}); r.near, r.middle, r.facezoom, r.faceat = 9, (0, -24, 0), 14, (0, -40, 4); return r


# ---- who serves them

@creature
def odin_wolf():
    r = Body('odin_wolf', 0.62, 3); c = ramp('181a20 2e323a 4a505a 6e7680 98a0a6 c8ccce ecefee'); coat = smoothm(c, 0.46, 3, 0.1, 0.24); dk = smoothm(c, 0.24, 4); lt = smoothm(c, 0.74, 5, 0.08, 0.14); ruff = locks(c, 0.5, 6, wide=2.6); nose_ = smoothm(ramp('06080c 10141a 1e252e 343e4a'), 0.5); claw_ = smoothm(ramp('1a2028 38424e 66747f 9eacb4'), 0.5); C, T = r.c, r.slab; H = 30.0
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, H, 0)); r.bone('front', 'body', (0, H, -6)); r.bone('back', 'body', (0, H, 7)); C('front', coat, (0, 31.6, -10), (13.4, 15.6, 15)); C('front', lt, (0, 27.0, -13), (9.6, 9.0, 11)); C('body', coat, (0, 33.0, 2), (10.6, 10.4, 14)); C('body', lt, (0, 28.6, 0.6), (7.4, 3.0, 11)); C('back', coat, (0, 32.8, 13), (11.2, 11.4, 11)); C('body', dk, (0, 38.4, 2), (5.0, 1.6, 19))
    for i, (z, y, l, w) in enumerate(((-14, 40.6, 9, 10.6), (-8.4, 40.6, 9, 9.4), (-2.4, 39.6, 8, 7.4))): T('front', ruff, (0, y, z), (60, 0, 0), (w, l, 2.6), (0.5, 1, 0.5)); [T('front', ruff, (q * (w / 2), y - 1.2, z + 0.4), (30, 0, q * 10), (4.2, l + 1, 2.0), (0.5, 1, 0.5)) for q in (1, -1)]
    T('front', lt, (0, 36.0, -17.6), (-8, 0, 0), (9.0, 13.0, 3.2), (0.5, 1, 0.5))
    for a, z, part in (('f', -13, 'front'), ('b', 13.6, 'back')):
        for n, q in SIDES:
            bk = a == 'b'; x = q * (5.0 if not bk else 4.6); up, lo, ft = f'{a}{n}_leg', f'{a}{n}_shin', f'{a}{n}_foot'; r.bone(up, part, (x, H - 1, z), (-14 if bk else 8, 0, 0)); r.bone(lo, up, (x, 15.4, z + (0.6 if not bk else -1.4)), (40 if bk else -14, 0, 0)); r.bone(ft, lo, (x, 5.0, z + (0.3 if not bk else -1.0)), (-26 if bk else 6, 0, 0)); T(up, coat, (x, 30.6, z - (1 if bk else 0)), (-12 if bk else 0, 0, q * -2), (5.0, 11.6, 9.0 if bk else 7.0), (0.5, 0.9, 0.5)); C(up, coat, (x, 18.6, z - (2.2 if bk else -0.4)), (3.8, 7.6, 5.4)); C(lo, lt, (x, 10.6, z + (-1.4 if bk else 0.5)), (3.0, 10.6, 3.6)); C(ft, lt, (x, 2.9, z - 1.0), (4.8, 3.6, 5.2)); [C(ft, lt, (x + i * 1.6, 1.7, z - 4.6 + 0.4 * abs(i)), (1.5, 2.8, 3.4)) for i in (-1, 0, 1)]; [C(ft, claw_, (x + i * 1.6, 0.9, z - 6.5 + 0.4 * abs(i)), (0.8, 0.9, 1.2)) for i in (-1, 0, 1)]
    r.bone('neck', 'front', (0, 37, -16), (-10, 0, 0)); C('neck', coat, (0, 38.6, -19.6), (9.0, 10.4, 10.0)); C('neck', ruff, (0, 43.6, -18.4), (8.0, 3.4, 11)); [T('neck', ruff, (q * 4.4, 42.4, -17.8), (40, 0, q * 14), (4.4, 9.6, 2.2), (0.5, 1, 0.5)) for q in (1, -1)]; hy, hz = 42.0, -23.4; h = r.bone('head', 'neck', (0, hy, hz), (18, 0, 0)); F = lambda m, c_, s_, b=h: C(b, m, (c_[0], hy + c_[1], hz + c_[2]), s_); G = lambda m, c_, t, s_, at=(0.5, 0.5, 0.5), b=h: T(b, m, (c_[0], hy + c_[1], hz + c_[2]), t, s_, at)
    F(coat, (0, 1.4, -3.0), (8.8, 7.8, 7.2)); F(coat, (0, 5.4, -2.6), (6.4, 1.2, 5.6)); G(dk, (0, 3.6, -7.0), (20, 0, 0), (3.2, 1.6, 5.4)); F(lt, (0, -0.6, -9.4), (4.6, 3.8, 8.0)); G(dk, (0, 1.6, -7.4), (8, 0, 0), (2.6, 1.2, 6.2), (0.5, 0.5, 0.85)); F(nose_, (0, 0.6, -13.4), (2.8, 1.9, 1.2)); F(plain('0a0608'), (0, -2.5, -8.4), (3.8, 0.6, 6.0))
    for q in (1, -1):
        G(lt, (q * 3.9, -0.4, -4.4), (0, q * -10, q * -8), (2.4, 5.8, 5.0)); F(plain('07090e'), (q * 2.6, 2.0, -6.6), (2.8, 2.0, 0.6)); F(shining('ffc84a', 230, 'fff2c0'), (q * 2.6, 2.0, -7.0), (1.7, 1.2, 0.4)); F(plain('140e06'), (q * 2.5, 2.0, -7.25), (0.6, 0.9, 0.2)); G(dk, (q * 0.8, 3.7, -6.8), (12, q * -10, q * -16), (3.9, 1.3, 2.0), (0 if q > 0 else 1, 0.5, 0.5)); e = r.bone(f'ear{"l" if q > 0 else "r"}', h, (q * 2.9, hy + 5.0, hz - 1.4), (-6, q * -10, q * 8)); [r.c(e, coat if i < 3 else dk, (q * 2.9, hy + 5.0 + 1.2 * i, hz - 1.4), (3.8 - 0.8 * i, 1.8, 1.7 - 0.2 * i)) for i in range(4)]; r.c(e, dk, (q * 2.9, hy + 6.4, hz - 2.2), (1.6, 3.0, 0.3)); [F(claw_, (q * 1.8, -3.0, -12.2 + 1.8 * i), (0.7, 1.7 if i == 0 else 0.9, 0.8)) for i in range(3)]
    r.bone('jaw', h, (0, hy - 2.4, hz - 4.6), (3, 0, 0)); F(lt, (0, -3.4, -8.2), (3.6, 1.5, 7.4), 'jaw'); F(smoothm(ramp('4a2430 74404c a0626c'), 0.5), (0, -2.6, -8.4), (2.4, 0.4, 5.4), 'jaw'); p = 'back'; y, z = 36.6, 18.4; t = []
    for i, (w, l) in enumerate(((4.2, 6.0), (6.0, 7.0), (6.4, 7.0), (3.6, 6.0))): n = r.bone(f'tail{i + 1}', p, (0, y, z), (-52 if i == 0 else 8, 0, 0)); r.box(n, ruff, (-w / 2, y - w / 2, z - 0.6), (w, w, l + 1.0)); t.append(n); p = n; z += l
    moves_quadruped(r, 18, 36, tail=t, necks=['neck']); quad_moves(r, 18, necks=['neck'], tail=t); a = r.anims; k = {'idle': a['idle'], 'walk': a['walk']}; k['attack'] = dict(a['bite'], len=22); k['trick'] = {**a['pounce'], 'len': 27, 'bones': {b: {c_: [[f[0] * 0.6, *f[1:]] for f in fr] for c_, fr in ch.items()} for b, ch in a['pounce']['bones'].items()}}; k['death'] = dict(a['death'], len=24, bones={b: {c_: [[f[0] * 24 / 46, *f[1:]] for f in fr] for c_, fr in ch.items()} for b, ch in a['death']['bones'].items()}); k['howl'] = a['roar']; r.anims = k; r.near, r.middle, r.facezoom, r.faceat = 9, (0, 24, 0), 20, (0, 38, -26); return r


def warrior(r, sk, dk, eye, mail, tn, hemt, beard, st, wd, shield_, cloak_=None, rust=False):
    """one of those who fought well: the same man, alive in gold or asleep in rime"""
    o = bones(r, 8.2, 3.6); lt = leather(HIDE_, 3); C, T = r.c, r.slab; gd = smoothm(GILT, 0.55)
    for n, q in SIDES:
        x = o[f'{n}_leg']; C(f'{n}_leg', tn, (x, 20.8, 0), (6.4, 13.4, 6.8)); C(f'{n}_shin', lt, (x, 8.6, 0), (5.2, 11.6, 5.6)); [T(f'{n}_shin', smoothm(LINEN, 0.45), (x, 11.6 - 3 * i, 0), (0, 0, q * (6 if i % 2 else -6)), (5.7, 1.4, 6.1)) for i in range(3)]; C(f'{n}_foot', lt, (x, 1.7, -1.2), (5.6, 3.2, 8.4))
    C('hips', tn, (0, 27.4, 0), (13.4, 5.2, 9.0)); L = 11
    for n, z, a in (('skirt_f', -4.3, -4), ('skirt_b', 4.3, 4)): r.bone(n, 'hips', (0, 28, z), (a, 0, 0)); r.box(n, hemt, (-6.8, 28 - L, z - 0.6), (13.6, L, 1.3)); r.box(n, mail, (-7.0, 22.4, z - (1.0 if z < 0 else 0.6)), (14.0, 6.2, 1.7))
    for n, q in SIDES: r.bone(f'skirt_{n}', 'hips', (q * 6.6, 28, 0), (0, 0, q * -5)); r.box(f'skirt_{n}', hemt, (q * 6.6 - 0.6, 28 - L, -4.2), (1.3, L, 8.4))
    C('torso', mail, (0, 34, 0), (12.8, 8.4, 8.6)); C('torso', lt, (0, 30.4, 0), (14.0, 2.4, 9.8)); C('torso', st, (0, 30.4, -5.1), (2.8, 3.0, 0.8)); C('chest', mail, (0, 43.2, 0), (16.0, 12.4, 9.8)); C('chest', mail, (0, 37.6, 0), (14.0, 3.4, 9.2)); C('chest', mail, (0, 49.4, 0.2), (10.4, 2.6, 7.4)); C('neck', sk, (0, 50.8, 0), (5.2, 5, 5.2)); T('chest', lt, (0, 43.0, -5.0), (0, 0, -36), (1.8, 17.0, 0.8))
    for n, q in SIDES: x = o[f'{n}_arm']; a, f, h = f'{n}_arm', f'{n}_fore', f'{n}_hand'; C(a, mail, (x - q * 0.3, 44.4, 0), (6.4, 7.6, 7.0)); C(a, tn, (x, 39.4, 0), (5.6, 6.0, 6.0)); C(f, tn, (x, 34.2, 0), (5.6, 5.8, 6.0)); C(f, lt, (x, 29.6, 0), (5.2, 6.0, 5.5)); C(h, sk, (x, 25.8, 0), (4.0, 1.6, 4.2)); fist(r, n, q, x, sk, 4.0, 25.2)
    e, z = face(r, sk, dk, eye, w=7.8, d=8.2, h=9.4, brow=beard, tilt=-8, glow=230 if rust else 150, white='202830' if rust else 'e8ecea'); H = 'head'; r.bone('head_beard', H, (0, 54, -3.4), (-6, 0, 0)); C('head_beard', beard, (0, 52.2, -4.2), (6.2, 5.6, 3.2)); T('head_beard', beard, (0, 50.2, -4.6), (6, 0, 0), (4.4, 6.0, 2.4), (0.5, 0.95, 0.5)); [T(H, beard, (q * 0.3, e - 2.9, z - 1.0), (6, q * -12, q * 20), (4.2, 1.5, 1.3), (0 if q > 0 else 1, 0.6, 0.5)) for q in (1, -1)]; [T(H, beard, (q * 3.8, e - 1.4, z + 2.4), (0, 0, q * 3), (1.3, 5.2, 3.2), (0.5, 0.9, 0.5)) for q in (1, -1)]; C(H, beard, (0, 55.0, 4.2), (8.2, 6.4, 1.8))
    # a helmet of four plates with a guard for the nose
    C(H, st, (0, 60.4, 0.2), (9.2, 3.0, 9.6)); C(H, st, (0, 62.6, 0.3), (7.8, 2.2, 8.0)); C(H, st, (0, 64.0, 0.4), (5.2, 1.4, 5.6)); C(H, gd if not rust else st, (0, 59.2, 0.2), (9.7, 1.2, 10.1)); C(H, gd if not rust else st, (0, 62.4, 0.2), (1.5, 4.6, 9.0)); C(H, gd if not rust else st, (0, 62.4, 0.2), (8.6, 4.6, 1.5)); C(H, st, (0, 57.0, -5.0), (1.6, 5.0, 0.8)); [C(H, st, (q * 4.4, 56.8, -1.2), (0.8, 4.6, 4.0)) for q in (1, -1)]
    if cloak_: r.bone('cape', 'chest', (0, 48, 5.2), (6, 0, 0)); r.box('cape', cloak_, (-7.6, 34, 4.8), (15.2, 14, 1.2)); r.bone('cape2', 'cape', (0, 34, 5.2)); r.box('cape2', cloak_, (-8.2, 21, 4.8), (16.4, 13.4, 1.2)); C('chest', cloak_, (0, 49.4, 2.6), (15.0, 2.8, 6.8))
    # shield of planks, axe
    x = o['l_arm']; b = r.bone('shield', 'l_fore', (x + 1.6, 30, -3.6), (0, 0, 0)); sc = (x + 1.6, 30, -4.4); r.disc(b, shield_[0], sc, 10.4, 1.2, axis='z'); C(b, shield_[1], (sc[0], sc[1], sc[2] - 0.75), (5.0, 19.4, 0.5)); [T(b, st, sc, (0, 0, 45 * i), (8.8, 1.1, 1.9), (0.5, -8.9, 0.5)) for i in range(8)]; r.disc(b, st, (sc[0], sc[1], sc[2] - 0.9), 3.0, 1.0, axis='z'); C(b, st, (sc[0], sc[1], sc[2] - 1.7), (3.0, 3.0, 1.2))
    x, y, zz = o['r_hand']; w = r.bone('weapon', 'r_hand', o['r_hand']); C(w, shaft(ASHWOOD, 4), (x, y, zz - 8), (1.5, 1.7, 30)); C(w, st, (x, y, zz - 20.4), (2.2, 3.0, 4.0)); [C(w, st, (x, y - 2.4 - 1.5 * i, zz - 20.4), (1.3 - 0.25 * i, 1.7, 3.6 + 2.0 * i)) for i in range(4)]
    return o


def serve_moves(r, idle=50):
    """like those of the lesser creatures of olympus: attack and trick land at 9"""
    from lesser import small_moves
    moves_humanoid(r, idle=idle, walk=22, stride=28, arm=16, capes=2 if 'cape2' in r.bones else 0)
    for a in ('idle', 'walk'): hold(r, a, 'l_arm', (-28, 20, 0)); hold(r, a, 'l_fore', (-34, 0, 0)); hold(r, a, 'shield', (56, 0, 0))
    small_moves(r, weapon='cleave', trick='throw', two=False); drape(r)


def planks(a, seed=3):
    """a round shield in one colour, and the joints of its planks"""
    def m(f): return tone(f, 0.52 + 0.14 * (noise(f.p, (0.8, 6, 2), seed) - 0.5), a, 8, 0.0)
    return m


@creature
def einheri():
    """fell in some battle that nobody remembers, and rose at a table"""
    r = Body('einheri', 0.55, 3); band = (ramp('4a3410 7a5a1c b08a34 dcba60'), ramp('3a1410 6e2a1c a84a30 d87a54')); warrior(r, flesh_(ramp('5a2c20 8c4c34 b87450 d89a70 ecbe94 f8dcb8'), 0.58), smoothm(ramp('2a100c 4a2018 6a3222'), 0.4), '5a8a4a', ring_mail(STEEL, 4, 0.5), wool(ramp('1c2c1e 30482f 4a6a44 6c8f62 98b88a'), 0.5, 3, 0.2), wool(ramp('1c2c1e 30482f 4a6a44 6c8f62 98b88a'), 0.5, 5, 0.2, hem=band, width=2.4), locks(ramp('5a3c14 8c6428 bc9244 e4c274 faeab4'), 0.5, 2, wide=1.6), iron_(STEEL, 0.58, 2), None, (planks(ramp('5a1410 8a2418 b83c26 dc6c4c')), planks(ramp('6a5a34 a08a54 d0ba80 efe2b4'))), wool(ramp('4a1410 74241a a03c2a c8644a e49878'), 0.48, 7, 0.24)); serve_moves(r); r.near, r.facezoom = 8.6, 26; return r


@creature
def hel_draugr():
    """died in his bed, and so nobody came for him"""
    r = Body('hel_draugr', 0.55, 3); ice_ = ramp('1a2c38 304a5a 4c6e80 7497a6 a6c4cc d8e8ea'); rst = iron_(ramp('1c100c 38211a 5c382a 7e523e a27458 c49a7c'), 0.44, 3); cl = ramp('10161e 1e2832 323f4c 4c5c6a 6c7e8c'); warrior(r, smoothm(ice_, 0.5, 3, 0.16, 0.12), smoothm(ramp('060a10 0e1620 182430 26364a'), 0.4), 'bfe8ff', ring_mail(ramp('1a1614 322822 4e3e34 6e584a 8e7666 b09a88'), 4, 0.42), wool(cl, 0.46, 3, 0.2), wool(cl, 0.46, 5, 0.2, torn=5.0), locks(ramp('6a8494 94b0bc c0d6dc e6f2f4 ffffff'), 0.5, 2, wide=1.6), rst, None, (planks(ramp('1c242c 303c46 4a5862 687882')), planks(ramp('2c2420 463a32 665648 867462'))), None, True)
    rime = smoothm(ramp('6a8ca8 9cbcd2 c8e0ee eaf6fc ffffff'), 0.62, 4); [r.slab('head_beard', rime, (x, 46.4 + abs(x) * 0.8, -4.9), (4, 0, x * 2), (0.9, 3.0 - 0.4 * abs(x), 0.9), (0.5, 1, 0.5)) for x in (-1.6, 0, 1.6)]; [r.c(f'{n}_arm', rime, (q * 11.0, 48.4, 0), (6.6, 1.0, 7.2)) for n, q in SIDES]; r.c('head', rime, (0.6, 65.0, 0.6), (4.6, 0.7, 5.0)); serve_moves(r, 64); r.near, r.facezoom = 8.6, 26; return r


# ---- what flies

def flying(name, scale=1.0): r = Body(name, scale, 3); r.bone('root', None, (0, 0, 0)); return r


@creature
def mjolnir_():
    r = flying('mjolnir', 1.3); mjolnir(r, 'root', (0, 0, 2), s=1.08); return r


@creature
def gungnir_():
    r = flying('gungnir', 1.4); gungnir(r, 'root', (0, 0, 8)); r.near = 7; return r


@creature
def loki_knife():
    r = flying('loki_knife', 1.16); gd = smoothm(GILT, 0.6); st = iron_(STEEL, 0.58, 1, 0.22); lt = leather(HIDE_, 3); C = r.c; C('root', lt, (0, 0, 5.6), (1.3, 1.5, 6.4)); C('root', gd, (0, 0, 1.8), (1.8, 3.6, 0.9)); C('root', gd, (0, 0, 9.1), (1.9, 2.2, 1.0)); [C('root', st, (0, d, -a), (0.8, hh, l)) for a, hh, l, d in ((0.4, 2.6, 4.2, 0), (4.0, 2.4, 3.4, 0.1), (6.8, 1.7, 2.6, 0.3), (8.8, 0.9, 1.6, 0.5))]; r.near = 20; return r


@creature
def north_axe():
    r = flying('north_axe', 0.62); st = iron_(STEEL, 0.58, 2); C = r.c; C('root', shaft(ASHWOOD, 4), (0, 0, 4), (1.6, 1.8, 28)); C('root', st, (0, 0, -8.4), (2.3, 3.2, 4.2)); [C('root', st, (0, -2.4 - 1.5 * i, -8.4), (1.4 - 0.25 * i, 1.7, 3.8 + 2.0 * i)) for i in range(4)]; r.near = 14; return r


@creature
def stake():
    """what he ties somebody to: a peg of iron with a ring"""
    r = flying('stake', 1.0); st = iron_(ramp('120e10 26201f 44393a 64575a 8a7d7e b0a5a4'), 0.5, 2); rst = iron_(ramp('1c100c 38211a 5c382a 7e523e a27458 c49a7c'), 0.5, 3); C, T = r.c, r.slab; T('root', st, (0, 5, 0), (8, 0, 6), (3.4, 11, 3.4)); T('root', st, (0.6, 10.8, 0.6), (8, 0, 6), (5.6, 2.2, 5.6)); T('root', rst, (0, 8.6, -3.6), (20, 0, 0), (4.8, 1.2, 1.2)); T('root', rst, (0, 4.8, -4.6), (20, 0, 0), (4.8, 1.2, 1.2)); [T('root', rst, (q * 1.9, 6.7, -4.1), (20, 0, 0), (1.2, 4.6, 1.2)) for q in (1, -1)]; [T('root', slate_(i), (x, 0.8, z), (0, 40 * i, 10), (4, 2.4, 3)) for i, (x, z) in enumerate(((-3, 1), (2.6, 2), (0.6, -3)))]; r.near = 24; return r


@creature
def high_seat():
    """Hlidskjalf: from here one sees all that happens. Two steps, a broad seat, posts with the heads of dragons, and a back that is carved from top to bottom"""
    r = Body('high_seat', 1.4, 3); r.bone('root', None, (0, 0, 0)); tb = ramp('1e120a 382213 57371f 7a5232 9c7048 be9668'); wd = shaft(tb, 3, 0.48, 1); pl = smoothm(tb, 0.44, 5); gd = smoothm(GILT, 0.56); st = slate_(4, 0.46); blue = wool(ramp('141a26 222c3e 36455e 526582 7a8eaa'), 0.5, 3, 0.16, hem=(ramp('10141e 1c2434 2c3850 44546e'), ramp('5c6a80 8c9cb0 bccad8 e4ecf2')), width=2.6, sign='eyes'); C, T = r.c, r.slab
    C('root', st, (0, 1.3, 2), (40, 2.6, 34)); C('root', st, (0, 3.9, 5), (32, 2.6, 26)); C('root', pl, (0, 10.6, 9), (22, 11, 15)); C('root', wd, (0, 16.6, 8), (24.6, 1.8, 17.6)); r.box('root', blue, (-7.6, 5.0, -0.5), (15.2, 12.6, 0.8)); C('root', blue, (0, 17.7, 7), (15.2, 0.7, 15.6))
    face_ = carved(pl, ('eye', 'feather', 'tree', 'spear'), ramp('8a5a10 d8a030 ffdc78 fff6cc'), 9.0, 120, 'n', 1.6, 3.0); C('root', face_, (0, 38.6, 17.6), (17.0, 43, 2.6)); C('root', gd, (0, 60.6, 17.4), (19.0, 1.2, 3.6)); C('root', gd, (0, 18.6, 16.0), (19.0, 1.0, 1.0)); T('root', pl, (0, 64.6, 17.6), (0, 0, 45), (11, 11, 2.4)); r.disc('root', gd, (0, 65.0, 15.9), 3.0, 0.9, axis='z')
    for q in (1, -1):
        C('root', wd, (q * 10.8, 34, 17.4), (4.4, 58, 4.4)); C('root', wd, (q * 11.0, 24.6, 7.6), (3.4, 2.6, 18)); C('root', wd, (q * 11.0, 20.6, 0.0), (3.4, 9.0, 3.4)); [C('root', gd, (q * 10.8, y, 17.4), (5.0, 1.0, 5.0)) for y in (28, 46)]
        # a dragon looks to each side from the top of the posts, and one along each arm
        a = r.bone(f'd{"l" if q > 0 else "r"}', 'root', (q * 10.8, 62, 17.4), (0, 0, q * -16)); C(a, wd, (q * 10.8, 66, 17.4), (4.0, 9, 4.2)); b = T(a, wd, (q * 11.4, 70, 17.4), (0, 0, q * 20), (11.0, 4.6, 4.4), (0.2 if q > 0 else 0.8, 0.5, 0.5)); T(b, wd, (q * 18.0, 68.4, 17.4), (0, 0, q * 8), (6.0, 2.0, 3.6), (0.4, 0.5, 0.5)); T(a, wd, (q * 8.6, 74, 17.4), (0, 0, q * 40), (2.4, 5.0, 2.4)); C(b, gd, (q * 14.6, 71.0, 15.0), (1.6, 1.4, 0.5))
        T('root', wd, (q * 11.0, 26.6, -1.6), (24, 0, 0), (4.0, 4.2, 7.0), (0.5, 0.5, 0.7)); T('root', wd, (q * 11.0, 24.4, -5.4), (12, 0, 0), (3.2, 1.8, 5.0)); [C('root', gd, (q * 11.0 + z, 27.6, -3.6), (0.5, 1.1, 1.1)) for z in (-2.0, 2.0)]
    r.anim('idle', 40, {'root': '0 0,0,0'}, loop=True); r.anims['walk'] = r.anims['idle']; r.anim('rise', 14, {'root.p': '0 0,-84,0 / 14 0,0,0 o'}, hold=True); r.anim('fall', 24, {'root.p': '6 0,-2,0 / 24 0,-86,0 i'}, hold=True); r.near, r.middle, r.facezoom, r.faceat = 6.6, (0, 34, 6), 12, (0, 50, 10); return r


if __name__ == '__main__':
    out = sys.argv[1]
    for n in sys.argv[2:]:
        r = creatures.ALL[n](); r.settle(); r.paint(); print(n, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones', round(max(b['lo'][1] + b['size'][1] for b in r.boxes) * r.scale / 16, 2), 'high'); q = dict(size=(520, 600)); c = getattr(r, 'middle', (0, 32, 0)); zo = getattr(r, 'near', 8.2); p = r.pose('idle', 12) if 'idle' in r.anims else None
        V = [r.render(35, 8, **q, zoom=zo, center=c, pose=p), r.render(212, 14, **q, zoom=zo, center=c, pose=p), r.render(26, 4, **q, zoom=getattr(r, 'facezoom', 20), center=getattr(r, 'faceat', (0, 56, 0)), pose=p)]
        im = Image.new('RGB', (1560, 600)); [im.paste(v, (520 * i, 0)) for i, v in enumerate(V)]; im.save(f'{out}/{n}.png')
