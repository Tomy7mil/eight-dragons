"""The gods of the North and their hound, as the Eddas tell of them."""
from north_kit import *
from north_moves import *


def mjolnir(r, bone, at, name='weapon', s=1.0, far=0):
    """a heavy head on a handle that came out too short, because a fly stung the smith; far: how much longer the handle is before the fist"""
    x, y, z = at; r.bone(name, bone, at); st = iron_(STEEL, 0.46, 5); gd = smoothm(GILT, 0.55); lt = shaft(ramp('1c100a 38200f 5a3820 7c5232 a07848'), 7); B = lambda m, c, w: r.c(name, m, (x + c[0] * s, y + c[1] * s, z + c[2] * s), tuple(v * s for v in w))
    B(lt, (0, 0, -1.2 - far / 2), (1.9, 1.9, 12.4 + far)); [B(gd, (0, 0, q), (2.3, 2.3, 0.8)) for q in (4.6, -2.6, -6.6 - far)]; B(st, (0, 0, 5.8), (2.7, 2.7, 1.7)); r.disc(name, st, (x, y, z + 7.6 * s), 1.5 * s, 0.7 * s, axis='x')
    kn = inlay(st, GILT)
    B(kn, (0, 0, -10.2 - far), (5.4, 9.0, 6.2)); B(st, (0, 0, -13.7 - far), (3.4, 5.0, 1.1))
    for q in (1, -1): B(st, (0, q * 5.6, -10.2 - far), (6.0, 2.4, 6.8)); B(gd, (0, q * 4.45, -10.2 - far), (6.3, 0.6, 7.1)); B(st, (0, q * 7.1, -10.2 - far), (5.0, 0.8, 5.6))


@creature
def thor():
    """Red beard, iron gloves, the belt of strength, a goatskin: a farmer's god, as broad as a door."""
    r = Body('thor', 1.3); Y = lambda q: q
    sk = flesh_(ramp('5a2c20 8c4c34 b87450 d89a70 ecbe94 f8dcb8'), 0.56); dk = smoothm(ramp('2a100c 4a2018 6a3222 86482e'), 0.4); wl = ramp('3c2810 664618 966a26 c0903c dcb862 f0d894'); band = (ramp('1a2438 2c3c5c 425a84 6484ae'), LINEN); tun = wool(wl, 0.5, 3); hemt = wool(wl, 0.5, 5, hem=band, width=2.8); cuff = wool(band[0], 0.5, 6); tr = wool(ramp('1c1e26 30343e 484e5a 666e7a 8a929c'), 0.44, 7)
    red = ramp('4a120a 7e2410 b03c18 d45e28 ec8644 f8b070'); br = locks(red, 0.5, 2, wide=1.8); hr = locks(red, 0.42, 3, wide=1.9); mst = locks(red, 0.62, 5, 'x', wide=1.2); st = iron_(STEEL, 0.48, 1); dst = iron_(DARK, 0.5, 2); gd = smoothm(GILT, 0.56); lt = leather(HIDE_, 3); goat = locks(ramp('6a6252 9a907a c4baa0 e2dac4 f6f2e4'), 0.56, 8, wide=2.6); horn_ = smoothm(ramp('3a2e22 6a563e 9c8460 c8b288 ead8b0'), 0.5, 4)
    o = bones(r, 10.4, 4.6)
    # legs: wool trousers, bands wound around the shins, shoes of one piece of leather
    for n, q in SIDES:
        x = o[f'{n}_leg']; r.c(f'{n}_leg', tr, (x, 21, 0), (8.0, 13.4, 8.4)); r.c(f'{n}_leg', tr, (x, 14.6, -0.2), (7.2, 3.6, 7.6)); r.c(f'{n}_shin', tr, (x, 8.6, 0.2), (5.6, 11, 5.8))
        for i in range(5): r.slab(f'{n}_shin', wool(LINEN, 0.42 + 0.04 * (i % 2), 9 + i, 0.1), (x, 12.2 - i * 2.0, 0.2), (0, 0, q * (7 if i % 2 else -5)), (6.6 - 0.14 * i, 1.8, 6.8 - 0.14 * i))
        r.c(f'{n}_foot', lt, (x, 1.7, -1.4), (6.6, 3.2, 9.4)); r.c(f'{n}_foot', leather(HIDE_, 4, 0.3), (x, 0.35, -1.6), (7.0, 0.7, 10.2)); r.c(f'{n}_foot', lt, (x, 3.4, 0.6), (6.2, 1.6, 6.0)); r.slab(f'{n}_foot', wool(LINEN, 0.5, 4), (x, 3.0, -3.2), (24, 0, 0), (6.9, 0.7, 1.2))
    # the tunic falls to the middle of the thigh
    r.c('hips', tun, (0, 27.6, 0), (17.6, 5.6, 11.8)); L = 12.5
    for n, z, a in (('skirt_f', -5.7, -4), ('skirt_b', 5.7, 4)): r.bone(n, 'hips', (0, 28, z), (a, 0, 0)); r.box(n, hemt, (-8.9, 28 - L, z - 0.7), (17.8, L, 1.5))
    for n, q in SIDES: r.bone(f'skirt_{n}', 'hips', (q * 8.6, 28, 0), (0, 0, q * -5)); r.box(f'skirt_{n}', hemt, (q * 8.6 - 0.7, 28 - L, -5.6), (1.5, L, 11.2))
    # Megingjord: broad plates of iron, and a buckle with a knot
    r.c('torso', tun, (0, 34, 0), (17.2, 8.2, 11.4)); r.c('torso', lt, (0, 31.0, 0), (18.6, 4.8, 12.8))
    for i in range(5):
        x = (i - 2) * 3.9; r.c('torso', st, (x, 31.0, -6.7), (3.3, 5.6, 1.0)) if i != 2 else None; r.c('torso', st, (x, 31.0, 6.7), (3.3, 5.6, 1.0))
    for q in (1, -1): [r.c('torso', st, (q * 9.6, 31.0, z), (1.0, 5.6, 3.3)) for z in (-3.6, 0, 3.6)]
    r.disc('torso', gd, (0, 31.0, -7.2), 3.7, 1.0, axis='z'); r.disc('torso', st, (0, 31.0, -7.7), 2.7, 1.0, axis='z'); r.disc('torso', gd, (0, 31.0, -8.0), 1.3, 1.0, axis='z')
    # chest
    r.c('chest', tun, (0, 43.4, 0), (20.4, 12.4, 12.6)); r.c('chest', tun, (0, 37.6, 0), (18.6, 3.6, 11.9)); r.c('chest', sk, (0, 47.6, -5.4), (4.4, 4.4, 2.2)); r.c('chest', cuff, (0, 44.9, -6.5), (5.8, 1.0, 0.8)); [r.c('chest', cuff, (q * 2.6, 47.4, -6.5), (0.9, 5.6, 0.8)) for q in (1, -1)]; r.c('chest', tun, (0, 50, 0.4), (13.4, 2.6, 8.6)); r.c('neck', sk, (0, 50.8, 0), (7.4, 5, 7.0))
    for q in (1, -1): r.slab('chest', tun, (q * 5.0, 45.2, -6.1), (-6, q * -7, 0), (8.4, 7.4, 1.8))
    # the goatskin over his shoulders: its forelegs are knotted under two brooches, its head lies on his left shoulder
    r.c('chest', goat, (0, 50.4, 2.8), (21.4, 3.6, 11.6)); r.c('chest', goat, (0, 46, 7.2), (20.8, 10.6, 3.0)); r.bone('cape', 'chest', (0, 42, 7.8), (4, 0, 0)); r.box('cape', goat, (-9.6, 30.6, 6.6), (19.2, 11.8, 2.4)); r.box('cape', goat, (-6.6, 25.4, 6.8), (13.2, 6.2, 2.0)); r.box('cape', goat, (-2.0, 21.6, 7.0), (4.0, 4.6, 1.6))
    for q in (1, -1):
        r.slab('chest', goat, (q * 8.0, 51.0, -3.8), (12, 0, q * 6), (6.0, 2.8, 6.8)); a = r.slab('chest', goat, (q * 6.8, 49.6, -7.2), (4, 0, q * -10), (3.6, 9.6, 1.6), (0.5, 1, 0.5)); r.slab('chest', horn_, (q * 5.3, 40.6, -7.5), (4, 0, q * -10), (2.8, 1.9, 1.9)); r.disc('chest', gd, (q * 7.2, 48.2, -8.3), 1.9, 0.9, axis='z'); r.c('chest', st, (q * 7.2, 48.2, -8.8), (1.5, 1.5, 0.7))
    # arms: sleeves to the elbow, bare, and the gloves without which nobody can hold that handle
    for n, q in SIDES:
        x = o[f'{n}_arm']; a, f, h = f'{n}_arm', f'{n}_fore', f'{n}_hand'; r.c(a, tun, (x - q * 0.6, 46.0, 0), (7.4, 6.4, 8.6)); r.c(a, tun, (x, 41.4, 0), (7.4, 6.4, 7.8)); r.c(a, wool(band[0], 0.5, 11, hem=band, width=2.0), (x, 38.6, 0), (8.0, 2.0, 8.4)); r.c(a, sk, (x, 37, 0), (6.4, 2.4, 6.8))
        r.c(f, sk, (x, 34.4, 0), (6.8, 5.2, 7.2)); r.slab(f, sk, (x + q * 0.4, 34.6, -0.6), (-6, 0, 0), (7.2, 3.6, 6.4))
        r.c(f, dst, (x, 29.4, 0), (7.4, 6.2, 7.8)); r.c(f, st, (x, 32.4, 0), (8.6, 1.3, 9.0)); r.c(f, st, (x, 26.8, 0), (7.8, 1.0, 8.2)); [r.c(f, gd, (x + q * 3.8, 29.6, z), (0.5, 1.0, 1.0)) for z in (-2.2, 0, 2.2)]
        r.c(h, dst, (x, 24.8, 0), (6.4, 2.6, 6.8)); fist(r, n, q, x, st, 6.2, 25.2)
    # the head
    e, z = face(r, sk, dk, '3a78c8', w=9.0, d=9.0, h=9.6, nose=1.18, brow=br, tilt=-9, mouth=None, cheek=1.15, brow_h=1.35, eye_w=2.0, glow=190)
    H = 'head'; r.c(H, hr, (0, 61.8, 1.4), (9.6, 2.6, 8.0)); r.c(H, hr, (0, 57.6, 4.6), (10.0, 8.4, 3.2)); r.c(H, hr, (0, 58.6, 5.6), (8.0, 6.4, 3.0)); [r.slab(H, hr, (x, 61.7, -3.6), (-26, x * -4, x * -5), (3.3, 1.7, 4.4), (0.5, 0.2, 0.3)) for x in (-3.0, 0, 3.0)]
    for q in (1, -1): r.c(H, hr, (q * 4.9, 58.4, 1.8), (1.2, 6.0, 5.0)); r.slab(H, hr, (q * 3.4, 54.4, 5.2), (14, 0, q * 4), (3.8, 4.8, 2.6), (0.5, 0.92, 0.5))
    r.slab(H, hr, (0, 54.4, 6.4), (30, 0, 0), (4.8, 6.4, 2.4), (0.5, 0.92, 0.5)); r.c(H, lt, (0, 53.0, 6.9), (5.2, 1.3, 3.0)); r.slab(H, hr, (0, 52.6, 7.4), (24, 0, 0), (4.0, 5.6, 2.2), (0.5, 0.92, 0.5))
    # the beard: a moustache of two wings, the mass of the chin, and two braids with rings
    r.bone('head_beard', H, (0, 54, -3.4), (-6, 0, 0)); b = 'head_beard'
    for q in (1, -1):
        r.slab(H, mst, (q * 0.3, e - 3.0, z - 1.9), (6, q * -14, q * 20), (5.6, 2.0, 1.6), (0 if q > 0 else 1, 0.6, 0.5)); r.slab(H, br, (q * 4.5, e - 1.4, z + 2.6), (0, 0, q * 3), (1.6, 5.6, 3.8), (0.5, 0.9, 0.5)); r.slab(b, br, (q * 3.4, 53.8, -3.2), (4, q * -10, q * 6), (3.8, 7.6, 3.6), (0.5, 0.86, 0.5))
        r.slab(b, br, (q * 2.0, 50.6, -6.0), (9, 0, q * -4), (2.9, 7.0, 2.7), (0.5, 0.9, 0.5)); r.slab(b, st, (q * 2.45, 44.4, -7.1), (9, 0, q * -4), (3.3, 1.3, 3.1)); r.slab(b, br, (q * 2.5, 43.8, -7.2), (6, 0, q * -4), (2.2, 2.9, 2.0), (0.5, 1, 0.5))
    r.c(b, br, (0, 52.0, -4.8), (6.2, 5.8, 4.0)); r.c(H, plain('3a1410'), (0, e - 4.35, z + 0.1), (2.6, 0.6, 0.5)); r.c(b, br, (0, 54.4, -4.9), (3.2, 1.6, 2.4))
    mjolnir(r, 'r_hand', o['r_hand'], s=1.08)
    moves_humanoid(r, idle=58, walk=26, stride=26, heavy=1.4, capes=1); humanoid_moves(r, two=False); thor_moves(r); drape(r); r.hang = {'cape': 0.7, 'head_beard': 0.35}; return r


FEATHERS = (ramp('4a3422 7a5a38 a88656 d0b484 ecdcb8'), ramp('5a4630 8c6e4a b89c70 dcc8a0 f6ecd2'))


def feather_(r, bone, at, turn, w, L, colours=None, tip=None, seed=1, name=None, t=0.5):
    """one broad feather: a vane of two halves, and its tip in another colour"""
    c = FEATHERS[0] if colours is None else colours; k = ramp('1c1410 32241a 4c382a 6a5240') if tip is None else tip
    def m(f): s_ = f.t; rgb, a, _ = tone(f, 0.5 + 0.14 * (np.sign(f.u - 0.5) * 0.5) - 0.1 * (np.abs(f.u - 0.5) < 0.09) + 0.05 * (((f.x * 0.7 + f.y) % 1.4) < 0.4), c, 8, 0.12); rgb = np.where((s_ < 0.24)[..., None], tone(f, 0.55 + 0.1 * (f.u - 0.5), k, 8, 0.1)[0], rgb); return rgb, a, None
    n = r.slab(bone, m, at, turn, (w, L * 0.82, t), (0.5, 1, 0.5), name=name); p = r.bones[n]['p']; r.c(n, m if False else smoothm(k, 0.5, seed), (p[0], p[1] - L * 0.88, p[2]), (w * 0.62, L * 0.16, t)); return n


def raven(r, parent, at, turn=0, name='raven', s=1.0, open_=False):
    """black, with blue in it: a wise bird, and no omen of evil"""
    x, y, z = at; bk = smoothm(ramp('05060a 0d1018 181d2a 28304a 46547a 7486b0'), 0.56, 3, 0.06, 0.2); wg = smoothm(ramp('06070c 0e1220 1b2338 303e60 566a9c'), 0.56, 6, 0.06, 0.26); beak_ = iron_(ramp('1c1e24 32363e 50565e 78808a a8b0ba'), 0.55); C = lambda b, m, c, w, **k: r.c(b, m, (x + c[0] * s, y + c[1] * s, z + c[2] * s), tuple(v * s for v in w), **k); T = lambda b, m, p, rot, w, at=(0.5, 0.5, 0.5), **k: r.slab(b, m, (x + p[0] * s, y + p[1] * s, z + p[2] * s), rot, tuple(v * s for v in w), at, **k)
    r.bone(name, parent, at, (0, turn, 0)); T(name, bk, (0, 3.6, 0.4), (-28, 0, 0), (3.6, 3.6, 6.0)); T(name, bk, (0, 4.4, -1.6), (-10, 0, 0), (3.0, 3.4, 2.8)); T(name, wg, (0, 2.6, 3.6), (-22, 0, 0), (2.6, 0.8, 4.6), (0.5, 0.5, 0.1))
    h = r.bone(f'{name}_head', name, (x, y + 6.0 * s, z - 2.0 * s)); C(h, bk, (0, 7.0, -2.4), (3.0, 2.8, 3.2)); C(h, bk, (0, 8.4, -2.0), (2.2, 0.5, 2.2)); T(h, beak_, (0, 6.9, -3.8), (8, 0, 0), (1.3, 1.2, 3.0), (0.5, 0.5, 0.95)); T(h, beak_, (0, 6.3, -3.8), (2, 0, 0), (1.0, 0.5, 2.3), (0.5, 0.5, 0.95))
    for q in (1, -1):
        C(h, shining('ffe9a8', 230, 'fff8e0'), (q * 1.46, 7.4, -3.0), (0.25, 0.8, 0.8)); w = r.bone(f'{name}_w{"l" if q > 0 else "r"}', name, (x + q * 1.7 * s, y + 5.0 * s, z - 1.4 * s), (0, 0, 0)); T(w, wg, (q * 1.9, 4.4, 0.8), (-30, q * -4, q * 3), (0.7, 3.4, 6.4)); T(w, wg, (q * 1.7, 2.9, 3.6), (-26, q * -8, 0), (0.6, 2.2, 5.6)); C(name, beak_, (q * 0.9, 0.9, -0.4), (0.7, 1.9, 0.7)); C(name, beak_, (q * 0.9, 0.2, -0.9), (1.0, 0.5, 2.0))
    return name


def gungnir(r, bone, at, name='weapon', L=66, s=1.0):
    """a spear of ash with a leaf of steel; the signs on it are pictures"""
    x, y, z = at; r.bone(name, bone, at); st = iron_(STEEL, 0.56, 5, 0.2); gd = smoothm(GILT, 0.55); w = shaft(ramp('201812 3c2e22 5e4a36 846a4e a88c68'), 7); f = -L * 0.60 * s; C = lambda m, c, q: r.c(name, m, (x + c[0] * s, y + c[1] * s, z + c[2] * s), tuple(v * s for v in q)); F = f / s
    C(w, (0, 0, -L * 0.10), (1.5, 1.5, L)); [C(gd, (0, 0, q), (1.9, 1.9, 0.8)) for q in (3.4, -3.8, F + 1, F + 4.6, L * 0.39)]; C(st, (0, 0, L * 0.415), (1.3, 1.3, 3.4))
    C(carved(smoothm(ramp('2a2018 4a3a2a 6e5840 927858'), 0.5), ('spear', 'eye', 'wave', 'house'), ramp('6a4a18 c89a3a ffe28a fff6d0'), 1.9, 210, 'we', 0.5, 0.4, 'z'), (0, 0, F + 9.2), (1.8, 2.0, 7.4))
    C(st, (0, 0, F - 1.6), (2.2, 2.2, 5)); blade = lambda a, h, l: C(st, (0, 0, F - a), (0.8, h, l)); [blade(*q) for q in ((4.6, 3.4, 2.4), (6.6, 4.6, 2.6), (9.2, 5.0, 3.4), (12.2, 4.2, 3.0), (14.8, 3.0, 2.8), (17.0, 1.7, 2.4), (18.6, 0.8, 1.4))]; C(gd, (0, 0, F - 9.6), (1.1, 1.0, 11)); [r.slab(name, st, (x, y + q * 1.2 * s, z + (F - 1.6) * s), (q * 24, 0, 0), (0.9 * s, 3.2 * s, 1.5 * s), (0.5, 0 if q > 0 else 1, 0.5)) for q in (1, -1)]


@creature
def odin():
    """A wanderer with a broad hat; who looks twice sees who he is. He gave an eye for one drink of wisdom."""
    r = Body('odin', 1.4); sk = flesh_(ramp('54403a 84685a b09280 d2b6a0 e8d4c0 f8ece0'), 0.56); dk = smoothm(ramp('1c1614 32282a 483a3a 604e4a'), 0.42); cl = ramp('141a26 222c3e 36455e 526582 7a8eaa a8b8cc'); band = (ramp('10141e 1c2434 2c3850 44546e'), ramp('5c6a80 8c9cb0 bccad8 e4ecf2')); cloak = wool(cl, 0.5, 3, 0.3); hemc = wool(cl, 0.48, 5, 0.3, hem=band, width=3.2, sign='eyes'); inn = wool(ramp('0c0e16 161a26 222838 323a4e'), 0.45, 8, 0.2)
    tn = wool(ramp('1a1c24 2c3038 444a54 626a74 868e96'), 0.46, 11, 0.24); hemt = wool(ramp('1a1c24 2c3038 444a54 626a74 868e96'), 0.46, 12, 0.24, hem=band, width=2.6); st = iron_(STEEL, 0.5, 1); dst = iron_(DARK, 0.5, 2); mail = ring_mail(STEEL, 4, 0.4); gd = smoothm(GILT, 0.56); lt = leather(ramp('100c0c 221a18 3a2e28 58483c 7a6856'), 3); wh = ramp('5c626e 8a929e b4bcc6 d8dee4 f2f5f8 ffffff'); br = locks(wh, 0.5, 2, wide=1.6); hr = locks(wh, 0.42, 3, wide=1.7); mst = locks(wh, 0.6, 5, 'x', wide=1.2); felt = smoothm(ramp('0e121c 1a2130 28334a 3c4a66 586a88'), 0.48, 4, 0.08, 0.06)
    o = bones(r, 8.6, 3.8)
    for n, q in SIDES:
        x = o[f'{n}_leg']; a, f, h = f'{n}_leg', f'{n}_shin', f'{n}_foot'; r.c(a, tn, (x, 20.6, 0), (6.8, 13.4, 7.2)); r.c(f, lt, (x, 8.4, 0), (5.8, 11.6, 6.0)); r.c(f, lt, (x, 13.4, 0), (6.6, 2.4, 6.9)); r.c(f, gd, (x, 12.0, 0), (6.2, 0.7, 6.4)); r.c(h, lt, (x, 1.7, -1.2), (5.8, 3.2, 8.8)); r.c(h, leather(ramp('100c0c 221a18 3a2e28'), 4, 0.3), (x, 0.35, -1.4), (6.2, 0.7, 9.6)); [r.slab(f, st, (x, 5.0 + 3 * i, -3.2), (0, 0, 0), (3.6, 1.8, 0.7)) for i in range(2)]
    # tunic to the knee, mail over it, a belt with a plain buckle
    r.c('hips', tn, (0, 27.4, 0), (14.4, 5.4, 9.8)); L = 14.5
    for n, z, a in (('skirt_f', -4.7, -4), ('skirt_b', 4.7, 4)): r.bone(n, 'hips', (0, 28, z), (a, 0, 0)); r.box(n, hemt, (-7.2, 28 - L, z - 0.6), (14.4, L, 1.3)); r.box(n, mail, (-7.5, 28 - 6.4, z - (1.0 if z < 0 else 0.6)), (15.0, 7.0, 1.7))
    for n, q in SIDES: r.bone(f'skirt_{n}', 'hips', (q * 7, 28, 0), (0, 0, q * -5)); r.box(f'skirt_{n}', hemt, (q * 7 - 0.6, 28 - L, -4.6), (1.3, L, 9.2)); r.box(f'skirt_{n}', mail, (q * 7 - (0.6 if q < 0 else 1.0) , 28 - 6.4, -4.9), (1.7, 7.0, 9.8))
    r.c('torso', mail, (0, 34, 0), (13.6, 8.4, 9.2)); r.c('torso', lt, (0, 30.4, 0), (15.0, 2.8, 10.6)); r.c('torso', st, (0, 30.4, -5.5), (3.4, 3.6, 0.9)); r.c('torso', gd, (0, 30.4, -5.9), (1.6, 1.8, 0.7)); [r.c('torso', gd, (x, 30.4, -5.35), (0.8, 1.2, 0.5)) for x in (-5.4, -3.6, 3.6, 5.4)]
    r.c('chest', mail, (0, 43.2, 0), (17.0, 12.4, 10.4)); r.c('chest', mail, (0, 37.6, 0), (15.0, 3.4, 9.8)); r.c('chest', tn, (0, 49.4, 0.2), (10.6, 2.6, 7.4)); r.c('neck', sk, (0, 50.8, 0), (5.4, 5, 5.4))
    # the cloak: over both shoulders, closed on the left with a brooch, and open where his spear arm is
    r.c('chest', cloak, (0, 48.9, 1.0), (20.4, 3.8, 11.8)); r.c('chest', cloak, (0, 50.8, 1.8), (13.0, 2.4, 9.0)); r.c('chest', cloak, (0, 43.4, 5.8), (20.6, 9.4, 2.6)); r.slab('chest', cloak, (3.4, 48.8, -5.5), (-3, 0, 24), (6.0, 14.6, 1.5), (0.5, 1, 0.5)); r.slab('chest', cloak, (7.6, 49.2, -5.4), (-3, 0, 6), (7.6, 14.8, 1.6), (0.5, 1, 0.5)); r.slab('chest', cloak, (-6.4, 49.6, -5.2), (-3, 0, -24), (4.6, 6.0, 1.4), (0.5, 1, 0.5))
    r.disc('chest', gd, (-4.4, 46.8, -6.6), 2.6, 1.0, axis='z'); r.disc('chest', st, (-4.4, 46.8, -7.1), 1.5, 0.9, axis='z'); r.slab('chest', gd, (-4.4, 46.8, -7.6), (0, 0, 40), (0.9, 7.2, 0.6))
    for i, (y1, l, w) in enumerate(((41.5, 13, 21.0), (28.5, 12.4, 22.6), (16.1, 12.4, 24.4))): n = ('cape', 'cape2', 'cape3')[i]; r.bone(n, 'chest' if i == 0 else ('cape', 'cape2')[i - 1], (0, y1, 5.8 + 0.3 * i), (5 if i == 0 else 0, 0, 0)); m = hemc if i == 2 else cloak; r.box(n, m, (-w / 2, y1 - l, 5.2 + 0.3 * i), (w, l + 0.4, 1.6)); r.box(n, m, (w / 2 - 1.4, y1 - l, -1.0), (1.4, l + 0.4, 7.4 + 0.3 * i)); r.box(n, inn, (-w / 2 + 0.4, y1 - l + (3.4 if i == 2 else 0), 4.9 + 0.3 * i), (w - 1.6, l - (3.4 if i == 2 else 0), 0.5))
    for n, q in SIDES:
        x = o[f'{n}_arm']; a, f, h = f'{n}_arm', f'{n}_fore', f'{n}_hand'; r.c(a, mail, (x, 43.4, 0), (6.6, 9.4, 7.0)); r.c(a, tn, (x, 39.2, 0), (6.0, 5.6, 6.4)); r.c(a, wool(cl, 0.5, 9, 0.3), (x - q * 0.2, 47.2, 0.4), (8.0, 4.2, 9.2)); r.c(a, gd, (x, 41.0, 0), (7.0, 1.1, 7.4)) if q < 0 else r.c(a, cloak, (x, 41.4, 0.2), (7.8, 9.2, 8.8))
        r.c(f, tn, (x, 34.2, 0), (6.0, 6.0, 6.4)); r.c(f, lt, (x, 29.8, 0), (5.6, 6.2, 5.9)); [r.c(f, st, (x + q * 2.7, y, 0), (0.8, 1.4, 4.8)) for y in (28.4, 30.8)]; r.c(h, sk, (x, 25.8, 0), (4.4, 1.6, 4.6)); fist(r, n, q, x, sk, 4.3, 25.2)
        if q > 0: r.c(f, cloak, (x + 0.2, 33.6, 0.4), (7.4, 7.6, 8.4))
        else: r.c(f, gd, (x, 26.6, 0), (5.6, 1.0, 5.9)); r.c(f, smoothm(ramp('6a7078 a4acb4 dce2e8 ffffff'), 0.6), (x, 27.7, 0), (5.5, 0.7, 5.8))
    e, z = face(r, sk, dk, 'e8b84a', w=8.0, d=8.4, h=9.8, nose=0.95, brow=mst, tilt=-6, cheek=1.0, age=1, blind=1, scar=smoothm(ramp('6a4238 9a6a5a c08e7c dcb0a0'), 0.5), brow_h=1.0, glow=170)
    H = 'head'; r.c(H, hr, (0, 57.4, 4.4), (9.0, 8.8, 2.4)); r.c(H, hr, (0, 61.4, 1.0), (8.6, 2.0, 8.0)); r.slab(H, hr, (0, 61.6, -3.0), (-20, 0, 0), (7.4, 1.2, 3.0), (0.5, 0.2, 0.3)); [r.slab(H, hr, (q * 3.5, 57.6, 3.2), (3, 0, q * 5), (2.6, 6.2, 3.6), (0.5, 0.92, 0.5)) for q in (1, -1)]; r.slab(H, hr, (0, 54.8, 5.2), (24, 0, 0), (5.2, 6.0, 1.8), (0.5, 0.92, 0.5)); [r.c(H, hr, (q * 4.3, 57.6, 0.8), (1.1, 6.6, 3.2)) for q in (1, -1)]
    r.bone('head_beard', H, (0, 54, -3.4), (-4, 0, 0)); b = 'head_beard'; r.c(b, br, (0, 52.4, -4.4), (6.4, 5.2, 3.4)); r.slab(b, br, (0, 51.4, -5.0), (16, 0, 0), (5.8, 8.6, 3.0), (0.5, 0.96, 0.5)); r.slab(b, br, (0, 44.4, -7.2), (6, 0, 0), (4.4, 7.4, 2.4), (0.5, 0.96, 0.5)); r.slab(b, br, (0, 37.6, -7.9), (2, 0, 0), (2.6, 3.8, 1.8), (0.5, 0.96, 0.5)); r.slab(b, gd, (0, 37.9, -7.9), (3, 0, 0), (3.3, 1.0, 2.5))
    for q in (1, -1): r.slab(H, mst, (q * 0.3, e - 3.0, z - 1.0), (6, q * -14, q * 30), (4.6, 1.6, 1.4), (0 if q > 0 else 1, 0.6, 0.5)); r.slab(b, br, (q * 2.6, 53.0, -3.6), (6, 0, q * -2), (2.6, 9.0, 2.6), (0.5, 0.9, 0.5)); r.slab(H, br, (q * 3.9, e - 1.4, z + 2.4), (0, 0, q * 3), (1.3, 5.4, 3.2), (0.5, 0.9, 0.5))
    # the hat, low over the side of the eye that he gave
    hb = r.bone('hat', H, (0, 60.0, 0), (-5, 0, -7)); r.disc(hb, felt, (0, 60.6, 0), 11.0, 1.1); r.c(hb, felt, (0, 62.4, 0.2), (9.4, 3.4, 9.8)); r.c(hb, felt, (0, 64.6, 0.3), (8.2, 1.6, 8.6)); r.c(hb, felt, (0, 65.6, 0.6), (5.6, 0.9, 6.4)); r.c(hb, lt, (0, 61.8, 0.2), (9.8, 1.3, 10.2)); r.c(hb, gd, (-4.0, 61.8, -4.2), (1.6, 1.9, 1.8))
    raven(r, 'chest', (9.6, 50.6, 0.4), 16, 'huginn', 0.92); raven(r, 'chest', (-9.4, 50.6, 0.8), -22, 'muninn', 0.92)
    gungnir(r, 'r_hand', o['r_hand']); moves_humanoid(r, idle=70, walk=30, stride=24, heavy=1.0, capes=3); humanoid_moves(r, two=False)
    for a in ('idle', 'walk'): hold(r, a, 'r_arm', (-24, 0, 24)); hold(r, a, 'r_fore', (-50, 0, 0)); hold(r, a, 'weapon', (*aim(r, r.pose(a, 0), 'weapon', (-0.16, 1, 0.02)), 0))
    a = r.anims['idle']['bones']; odin_moves(r, aim, ((-24, 0, 24), (-50, 0, 0), a['weapon']['r'][0][1:4])); drape(r); r.hang = {'cape': 0.8, 'cape2': 0.35, 'cape3': 0.3, 'head_beard': 0.25}; r.near, r.middle, r.facezoom, r.faceat = 7.0, (0, 34, 0), 23, (0, 56, 0); return r


def hold(r, anim, bone, v):
    """moves the middle of a cycle of a bone to another place"""
    ch = r.anims[anim]['bones'].setdefault(bone, {}); fr = ch.get('r') or [[0, 0, 0, 0, 'l'], [r.anims[anim]['len'], 0, 0, 0, 'l']]; mid = [sum(f[1 + i] for f in fr[:-1]) / max(1, len(fr) - 1) for i in range(3)]; ch['r'] = [[f[0], *(f[1 + i] - mid[i] + v[i] for i in range(3)), f[4]] for f in fr]


@creature
def loki():
    """Fair to look at and never at rest: hair like copper, lips that were once sewn together, and the falcon's cloak that was only lent to him. What is left of his bonds hangs from his wrists."""
    r = Body('loki', 1.16); sk = flesh_(ramp('7a4c3c b07c64 d8a688 f0cbb0 fae2ce fff2e6'), 0.6); dk = smoothm(ramp('240e14 42202a 603642 7e505c'), 0.42); plum = ramp('140a18 26142c 3c2244 58365f 7c5484 a680ac'); em = (ramp('5a1c0a 963610 cc5e1c f0963c'), ramp('f0a048 ffc878 ffe4b0 fff6dc')); coat = wool(plum, 0.5, 3, 0.2); hemc = wool(plum, 0.5, 5, 0.2, hem=em, width=2.2, sign='eyes'); lin = wool(ramp('4a1608 822c0e b84e18 e08038 f8b468'), 0.5, 8, 0.2)
    tr = smoothm(ramp('101016 1c1c26 2e2e3c 464658 62627a'), 0.48, 9); cop = ramp('4e1c0c 86341a bc5a28 e08a44 f6ba74 fee4b0'); hr = locks(cop, 0.5, 3, wide=1.5); hr2 = locks(cop, 0.62, 5, wide=1.3); brw = locks(cop, 0.34, 6, 'x'); lt = leather(ramp('180c0a 32190f 52301c 7a4e30 a4764c'), 3); boot = smoothm(ramp('381006 6a2410 a24420 d47438 f4aa68'), 0.46, 6); gd = smoothm(GILT, 0.6); st = iron_(STEEL, 0.58, 1, 0.22); bond = smoothm(ramp('100c10 221a20 3a2e36 584a54'), 0.5, 7)
    o = bones(r, 7.0, 3.3)
    for n, q in SIDES:
        x = o[f'{n}_leg']; a, f, h = f'{n}_leg', f'{n}_shin', f'{n}_foot'; r.c(a, tr, (x, 20.8, 0), (5.6, 13.4, 6.2)); r.c(f, tr, (x, 12.6, 0), (4.8, 3.6, 5.2)); r.c(f, boot, (x, 7.4, 0), (4.8, 9.4, 5.2)); r.c(f, lin, (x, 11.6, 0), (5.6, 1.7, 6.0)); r.c(h, boot, (x, 1.8, -1.0), (4.7, 2.8, 7.6)); r.slab(h, boot, (x, 1.7, -4.4), (-20, 0, 0), (3.6, 2.0, 3.4), (0.5, 0.5, 0.9)); r.c(h, leather(ramp('180c0a 32190f 52301c'), 4, 0.4), (x, 0.3, -0.8), (5.0, 0.6, 8.0)); [r.slab(f, gd, (x, 5.2 + 2.6 * i, 0), (0, 0, q * (12 if i % 2 else -12)), (5.1, 0.6, 5.5)) for i in range(2)]
        # the shoes that ran over sea and air: two small feathers at the heel
        [feather_(r, f, (x + q * 2.5, 4.4 + 1.2 * i, 2.0), (-112 - 14 * i, q * 16, 0), 1.7, 4.4 - 0.6 * i, seed=i, t=0.4) for i in range(2)]
    r.c('hips', coat, (0, 27.4, 0), (11.8, 5.2, 8.0)); L = 11
    for n, z, a in (('skirt_f', -3.9, -5), ('skirt_b', 3.9, 6)): r.bone(n, 'hips', (0, 28, z), (a, 0, 0)); r.slab(n, hemc, (2.0, 28, z), (0, 0, -7), (8.0, L, 1.1), (0.5, 1, 0.5)); r.slab(n, hemc, (-3.2, 28, z + (0.5 if z < 0 else -0.5)), (0, 0, 9), (6.4, L + 2.4, 1.1), (0.5, 1, 0.5))
    for n, q in SIDES: r.bone(f'skirt_{n}', 'hips', (q * 5.7, 28, 0), (0, 0, q * -7)); r.box(f'skirt_{n}', hemc, (q * 5.7 - 0.5, 28 - L + (1.5 if q > 0 else -1), -3.6), (1.1, L - (1.5 if q > 0 else -1), 7.2))
    r.c('torso', coat, (0, 33.8, 0), (10.8, 8.4, 7.4)); r.c('torso', lt, (0, 30.6, 0), (12.2, 1.8, 8.6)); r.slab('torso', lt, (0, 29.2, 0), (0, 0, -9), (12.6, 1.5, 9.0)); r.c('torso', gd, (-2.6, 30.4, -4.5), (2.2, 2.4, 0.7))
    r.c('chest', coat, (0, 43.0, 0), (13.8, 12.0, 8.8)); r.c('chest', coat, (0, 37.6, 0), (12.0, 3.4, 7.9)); r.slab('chest', wool(em[0], 0.5, 4, 0.1), (-0.6, 49.0, -4.7), (0, 0, 12), (1.4, 17.4, 0.7), (0.5, 1, 0.5)); r.slab('chest', coat, (3.2, 43.6, -4.4), (-3, -5, 0), (6.6, 9.6, 1.2)); [r.c('chest', gd, (1.0 + 0.62 * i, 46.4 - 3 * i, -5.2), (0.9, 0.9, 0.7)) for i in range(4)]
    r.c('chest', sk, (-1.4, 48.4, -3.7), (3.4, 2.8, 1.6)); r.c('neck', sk, (0, 50.8, 0), (4.6, 5, 4.8)); [r.slab('chest', lin, (q * 2.9, 49.6, -1.4), (0, q * 14, q * -14), (1.2, 4.2, 6.0)) for q in (1, -1)]; r.c('chest', lin, (0, 50.0, 3.0), (6.4, 4.0, 1.2))
    # Freyja's cloak of falcon feathers, over the back and the left shoulder only
    r.slab('chest', smoothm(ramp('4a3422 7a5a38 a88656 d0b484'), 0.5), (0, 49.6, 3.6), (0, 0, -3), (15.6, 2.4, 3.0)); r.disc('chest', gd, (4.8, 48.6, -4.8), 1.5, 0.8, axis='z')
    for j, (y, l, k) in enumerate(((50.4, 8.0, 5), (47.0, 9.4, 5))):
        for i in range(k): x = (i - (k - 1) / 2) * 3.1; feather_(r, 'chest', (x, y - 0.7 * (i % 2), 4.8 + 0.55 * (1 - j) + 0.25 * (i % 2)), (7, 0, x * -1.2), 3.3, l, FEATHERS[(i + j) % 2], seed=i + j)
    for j, (n, y, l, k, w) in enumerate((('cape', 42.6, 11.0, 6, 3.4), ('cape2', 33.6, 11.6, 6, 3.6), ('cape3', 24.6, 12.4, 5, 3.4))):
        r.bone(n, 'chest' if j == 0 else ('cape', 'cape2')[j - 1], (0, y, 5.0), (5 if j == 0 else 0, 0, 0))
        for i in range(k): x = (i - (k - 1) / 2) * 3.0; feather_(r, n, (x, y + 1.0 - 0.8 * (i % 2), 4.9 - 0.4 * j + 0.3 * (i % 2)), (4, 0, x * -1.0), w, l - (0.9 * abs(i - (k - 1) / 2) if j == 2 else 0), FEATHERS[(i + j) % 2], seed=i + 7 * j)
    for i in range(5): feather_(r, 'l_arm', (8.6 + 0.5 * i, 50.6 - 0.5 * i, -3.2 + 1.7 * i), (0, 90, 16 + 3 * i), 3.3, 8.2 + 0.5 * (i % 2), seed=20 + i)
    for i in range(4): feather_(r, 'l_arm', (10.2, 45.4 - 0.2 * i, -2.4 + 1.8 * i), (0, 90, 10), 3.2, 7.4, seed=30 + i)
    for n, q in SIDES:
        x = o[f'{n}_arm']; a, f, h = f'{n}_arm', f'{n}_fore', f'{n}_hand'; r.c(a, coat, (x - q * 0.4, 45.6, 0), (5.8, 6.4, 6.6)); r.c(a, coat, (x, 40.6, 0), (4.9, 7.4, 5.3)); r.c(f, coat, (x, 34.4, 0), (4.7, 6.0, 5.1)); r.c(f, lin, (x, 31.4, 0), (5.7, 1.5, 6.1)); r.c(f, lt, (x, 28.8, 0), (4.4, 4.6, 4.8)); [r.slab(f, gd, (x, 28.6, 0), (0, 0, w), (4.8, 0.5, 5.2)) for w in (16, -16)]
        r.c(f, bond, (x, 26.6, 0), (5.4, 1.2, 5.8)); r.slab(f, bond, (x + q * 2.7, 26.2, 1.6), (12, 0, q * 7), (1.0, 5.4 if q < 0 else 3.6, 1.0), (0.5, 1, 0.5)); r.c(h, sk, (x, 25.4, 0), (3.4, 1.6, 3.6)); fist(r, n, q, x, sk, 3.4, 25.0)
    e, z = face(r, sk, dk, 'f0a030', w=7.2, d=8.0, h=9.6, nose=0.78, brow=brw, tilt=-13, cheek=0.8, chin=0.9, brow_h=0.7, eye_h=1.6, glow=190); H = 'head'
    # a smile on one side only, and the marks of the thread that Brokk sewed his lips with
    r.c(H, dk, (0.0, e - 4.0, z + 0.28), (2.9, 0.34, 0.6)); r.slab(H, dk, (1.4, e - 4.0, z + 0.3), (0, 0, -28), (1.4, 0.34, 0.6), (0, 0.5, 0.5)); [r.c(H, smoothm(ramp('ae7c68 c89680 daac98'), 0.5), (-1.1 + 0.75 * i, e - 4.0 + d, z + 0.12), (0.3, 0.3, 0.4)) for i in (0, 1.5, 3) for d in (0.55, -0.55)]
    r.c(H, hr, (0, 61.4, 1.0), (7.8, 2.0, 8.0)); r.c(H, hr, (0, 57.4, 4.1), (8.0, 9.0, 2.4)); r.slab(H, hr2, (1.8, 61.2, -3.2), (-24, -14, -12), (6.2, 1.6, 4.0), (0.5, 0.2, 0.3)); r.slab(H, hr2, (-2.6, 61.0, -3.0), (-16, 10, 16), (3.0, 1.4, 4.4), (0.5, 0.2, 0.3)); r.slab(H, hr2, (4.2, 60.6, -1.6), (4, 0, 7), (1.5, 9.8, 3.4), (0.5, 0.96, 0.5)); r.slab(H, hr, (4.0, 53.6, 0.6), (4, 0, 4), (1.7, 6.6, 3.2), (0.5, 0.96, 0.5)); r.c(H, hr, (-4.0, 58.4, 1.6), (1.0, 5.4, 4.6))
    [r.slab(H, hr, (x, 54.4, 4.7), (9, 0, x * 1.4), (2.8, l, 1.7), (0.5, 0.95, 0.5)) for x, l in ((-2.7, 7.0), (0, 8.4), (2.7, 7.6))]; r.c(H, gd, (-4.1, e - 2.3, 0.5), (0.5, 1.3, 0.8))
    x, y, zz = o['r_hand']; w = r.bone('weapon', 'r_hand', o['r_hand']); r.c(w, lt, (x, y, zz + 0.6), (1.3, 1.5, 6.4)); r.c(w, gd, (x, y, zz - 3.2), (1.8, 3.6, 0.9)); r.c(w, gd, (x, y, zz + 4.1), (1.9, 2.2, 1.0)); [r.c(w, st, (x, y + d, zz - a), (0.8, hh, l)) for a, hh, l, d in ((5.4, 2.6, 4.2, 0), (9.0, 2.4, 3.4, 0.1), (11.8, 1.7, 2.6, 0.3), (13.8, 0.9, 1.6, 0.5))]
    moves_humanoid(r, idle=46, walk=20, stride=34, heavy=0.8, capes=3); humanoid_moves(r, two=False, sleep='kneel'); loki_moves(r); drape(r); r.hang = {'cape': 0.8, 'cape2': 0.35, 'cape3': 0.3, 'skirt_f': 0.1}; r.near, r.facezoom, r.faceat = 9.0, 30, (0, 56, 0); return r


@creature
def garm():
    """The best of hounds, says the Edda, and nobody ever came to fetch him. Lean, the colour of slate; rust of his chain on his breast, rime on his muzzle, and a brow that has waited too long."""
    r = Body('garm', 1.0); slate = ramp('10141c 1e2632 323e4e 4c5c70 6c8096 94a8bc'); coat = smoothm(slate, 0.46, 3, 0.12, 0.2); dkc = smoothm(slate, 0.3, 5, 0.1, 0.16); lit = smoothm(slate, 0.62, 6, 0.1, 0.1); mane = locks(slate, 0.4, 7, wide=2.6); rust = locks(ramp('2a1410 4a241a 6e3a28 94563c b87a58'), 0.46, 9, wide=2.2); rime = smoothm(ramp('6a8ca8 9cbcd2 c8e0ee eaf6fc ffffff'), 0.6, 4, 0.1, 0.1); nose_ = smoothm(ramp('06080c 10141a 1e252e 343e4a 5c6a78'), 0.5); claw_ = smoothm(ramp('1a2028 38424e 66747f 9eacb4 d4dee2'), 0.55); iron = iron_(ramp('120e10 26201f 44393a 64575a 8a7d7e b0a5a4'), 0.5, 2); rst = iron_(ramp('1c100c 38211a 5c382a 7e523e a27458 c49a7c'), 0.5, 3); ice = shining('bfe8ff', 120, 'f4fdff')
    def C(b, m, c, s, **k): r.c(b, m, c, s, **k)
    H = 32.0; r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, H, 0)); r.bone('front', 'body', (0, H, -6)); r.bone('back', 'body', (0, H, 7))
    # a deep chest whose ribs can be counted, a belly drawn up, hips and shoulder blades that stand out
    gap = smoothm(slate, 0.2, 8, 0.06, 0.1); rib = smoothm(slate, 0.6, 9, 0.06, 0.24)
    C('front', gap, (0, 34.4, -10), (10.4, 16.4, 16)); C('front', coat, (0, 42.4, -9.6), (8.6, 4.6, 15)); C('front', coat, (0, 25.6, -12.6), (6.6, 5.4, 11)); C('front', coat, (0, 33.6, -17.0), (12.0, 13.6, 4.4)); C('front', dkc, (0, 24.0, -12.0), (4.0, 3.4, 13))
    r.slab('front', rust, (0, 35.6, -18.8), (-6, 0, 0), (8.0, 10.6, 2.4), (0.5, 1, 0.5)); r.slab('front', rust, (0, 27.0, -18.2), (-10, 0, 0), (5.0, 6.6, 2.2), (0.5, 1, 0.5)); [r.slab('front', rust, (q * 3.4, 34.0, -18.6), (-4, 0, q * -9), (3.0, 8.4, 2.2), (0.5, 1, 0.5)) for q in (1, -1)]
    C('body', gap, (0, 37.0, 1.6), (8.2, 9.4, 15)); C('body', dkc, (0, 42.4, 2), (3.4, 1.8, 17)); [C('body', lit, (0, 43.2, -4.4 + 3.4 * i), (2.0, 1.5, 1.8)) for i in range(5)]; C('body', coat, (0, 36.4, 5.0), (7.6, 7.0, 7.4)); C('body', dkc, (0, 32.6, 2.6), (6.4, 3.0, 9.0)); C('body', coat, (0, 40.6, 2.4), (8.2, 3.0, 14))
    C('back', coat, (0, 36.6, 13.4), (10.6, 9.8, 10.8)); C('back', coat, (0, 41.0, 16.0), (7.6, 4.6, 7.2)); C('back', dkc, (0, 42.8, 14.0), (2.8, 1.4, 9.0))
    for q in (1, -1):
        # six ribs a side, each of two pieces: down from the spine, and then in towards the breastbone
        for i, (z, x, y0, l1, l2) in enumerate(((-13.2, 6.5, 42.0, 10.0, 8.0), (-10.0, 6.9, 42.2, 10.4, 7.6), (-6.8, 6.9, 42.2, 10.2, 6.6), (-3.6, 6.5, 42.0, 9.4, 5.4), (-0.5, 5.9, 41.8, 8.2, 4.0), (2.4, 5.2, 41.6, 6.6, 0))):
            part = 'front' if z < -4 else 'body'; a = r.slab(part, rib, (q * (x - 1.9), y0 + 0.6, z), (10, 0, q * -8), (1.8, l1, 2.1), (0.5, 1, 0.5))
            if l2: r.slab(a, rib, (q * (x - 1.9), y0 - l1 + 1.0, z), (12, 0, q * 36), (1.7, l2 + 0.6, 2.0), (0.5, 1, 0.5))
        # shoulder blade: a broad plate with a ridge along it, and the point of the shoulder in front
        a = r.slab('front', coat, (q * 5.9, 44.6, -9.6), (24, 0, q * -3), (2.4, 11.0, 6.4), (0.5, 1, 0.5)); r.slab(a, lit, (q * 7.0, 44.4, -9.8), (0, 0, 0), (1.3, 10.2, 1.5), (0.5, 1, 0.5)); r.slab('front', lit, (q * 6.2, 33.6, -16.2), (-20, 0, 0), (2.6, 4.4, 4.6))
        # hip bone, and the hollow behind it
        r.slab('back', lit, (q * 4.6, 42.6, 10.4), (-24, 0, q * -12), (2.4, 3.2, 6.4)); r.slab('back', lit, (q * 4.0, 40.8, 18.4), (30, 0, q * -8), (2.0, 5.0, 2.4))
    # mane: a few great locks that lie back, wet with rime
    for i, (z, y, l, w) in enumerate(((-14.5, 45.0, 8.6, 9.6), (-8.4, 44.6, 8.6, 8.4), (-2.4, 43.2, 7.6, 6.6))): r.slab('front', mane, (0, y, z), (62, 0, 0), (w, l, 2.4), (0.5, 1, 0.5)); [r.slab('front', mane, (q * (w / 2 + 0.2), y - 1.6, z + 0.6), (48, 0, q * 16), (4.4, l, 2.0), (0.5, 1, 0.5)) for q in (1, -1)]; r.slab('front', rime, (0, y - l * 0.38, z + l * 0.93), (62, 0, 0), (w * 0.7, 1.6, 2.7)) if i < 2 else None
    # legs
    for a, z, part in (('f', -14, 'front'), ('b', 14.4, 'back')):
        for n, q in SIDES:
            bk = a == 'b'; x = q * (5.6 if not bk else 5.2); up, lo, ft = f'{a}{n}_leg', f'{a}{n}_shin', f'{a}{n}_foot'
            r.bone(up, part, (x, H - 1, z), (-14 if bk else 8, 0, 0)); r.bone(lo, up, (x, 16.4, z + (0.6 if not bk else -1.4)), (40 if bk else -14, 0, 0)); r.bone(ft, lo, (x, 5.4, z + (0.3 if not bk else -1.0)), (-26 if bk else 6, 0, 0))
            if bk:
                r.slab(up, coat, (x, 33.4, z - 1.4), (-16, 0, q * -3), (5.0, 13.4, 9.6), (0.5, 0.9, 0.5)); r.slab(up, lit, (x + q * 2.2, 33.0, z - 3.4), (-20, 0, q * -3), (1.2, 10.6, 4.4), (0.5, 0.9, 0.5)); r.slab(up, coat, (x, 24.4, z + 2.4), (22, 0, 0), (4.0, 7.4, 5.0), (0.5, 0.8, 0.5))
                C(up, coat, (x, 19.4, z - 2.6), (4.0, 7.6, 5.8)); C(up, lit, (x, 18.4, z - 5.6), (3.2, 4.4, 1.2)); C(lo, coat, (x, 11.6, z - 1.4), (3.2, 11.4, 3.8)); C(lo, dkc, (x, 15.4, z + 1.4), (2.2, 4.8, 2.6)); C(lo, lit, (x, 9.0, z - 3.4), (2.0, 6.0, 0.8))
            else:
                r.slab(up, coat, (x, 33.0, z), (0, 0, q * -2), (4.8, 10.4, 7.2), (0.5, 0.9, 0.5)); r.slab(up, lit, (x + q * 2.2, 32.6, z - 0.8), (4, 0, q * -2), (1.2, 8.6, 3.4), (0.5, 0.9, 0.5)); C(up, coat, (x, 20.8, z + 0.6), (3.8, 9.4, 5.0)); C(up, lit, (x, 16.6, z - 2.2), (2.8, 3.0, 1.2)); C(lo, coat, (x, 11.4, z + 0.6), (3.2, 11.6, 3.9)); C(lo, dkc, (x, 16.0, z + 2.8), (2.4, 3.4, 1.8)); C(lo, rime, (x, 6.6, z + 0.6), (3.7, 1.6, 4.4))
            C(ft, coat, (x, 3.2, z - 1.0), (5.8, 4.0, 6.0)); C(ft, rime, (x, 5.0, z - 0.6), (5.2, 1.1, 5.2))
            for i in (-1, 0, 1): C(ft, coat, (x + i * 1.9, 2.0, z - 5.2 + 0.6 * abs(i)), (1.8, 3.2, 4.2)); r.slab(ft, claw_, (x + i * 1.9, 1.3, z - 7.6 + 0.6 * abs(i)), (14, 0, 0), (1.1, 1.3, 2.8), (0.5, 0.5, 0.8))
    # neck, collar and what is left of the chain
    r.bone('neck', 'front', (0, 40, -17), (-4, 0, 0)); C('neck', coat, (0, 41.2, -21.4), (10.6, 12.0, 12.4)); C('neck', mane, (0, 47.0, -19.6), (8.0, 3.6, 13)); [r.slab('neck', mane, (q * 5.0, 45.4, -18.6), (52, 0, q * 14), (4.0, 9.6, 2.2), (0.5, 1, 0.5)) for q in (1, -1)]
    C('neck', rst, (0, 40.8, -21.6), (12.4, 13.6, 4.0)); [C('neck', iron, (0, 40.8, z), (12.9, 14.1, 0.9)) for z in (-23.6, -19.6)]; [C('neck', iron, (q * 6.6, y, -21.6), (1.2, 1.8, 1.8)) for q in (1, -1) for y in (37.4, 44.2)]; [C('neck', iron, (x, 48.0, -21.6), (1.8, 1.2, 1.8)) for x in (-3.4, 3.4)]; r.disc('neck', iron, (0, 33.4, -21.6), 2.2, 1.5, axis='x')
    ch = [f'chain{i + 1}' for i in range(7)]; p = 'neck'; y = 32.4
    for i, n in enumerate(ch):
        r.bone(n, p, (0, y, -21.6), (-14, 0, 0) if i == 0 else (2, 0, 0)); turn = i % 2; w, d = (3.2, 1.2) if turn else (1.2, 3.2); broken = i == 6
        for k in (-1, 1):
            if turn: C(n, rst, (k * 1.25, y - 1.9, -21.6), (0.95, 4.6 if not broken else 2.6, 1.2))
            else: C(n, rst, (0, y - 1.9 + (0.8 if broken and k > 0 else 0), -21.6 + k * 1.25), (1.2, 4.6 if not (broken and k > 0) else 2.2, 0.95))
        C(n, rst, (0, y + 0.1, -21.6), (w, 1.0, d)); None if broken else C(n, rst, (0, y - 3.9, -21.6), (w, 1.0, d)); p = n; y -= 3.4
    # the head: a long muzzle, sunken cheeks, ears that hang back, one of them torn
    hx, hy, hz = 0, 45.0, -26.0; r.bone('head', 'neck', (hx, hy, hz), (22, 0, 0)); h = 'head'; F = lambda m, c, s, b=h, **k: r.c(b, m, (c[0], hy + c[1], hz + c[2]), s, **k); T = lambda m, c, t, s, at=(0.5, 0.5, 0.5), b=h: r.slab(b, m, (c[0], hy + c[1], hz + c[2]), t, s, at)
    F(coat, (0, 1.6, -3.6), (10.6, 9.0, 8.6)); F(coat, (0, 6.2, -3.0), (7.6, 1.2, 6.6)); T(lit, (0, 4.4, -8.4), (22, 0, 0), (4.2, 1.8, 6.4)); F(coat, (0, -0.6, -12.0), (5.6, 4.6, 11.0)); T(lit, (0, 2.0, -9.0), (7, 0, 0), (3.6, 1.4, 9.0), (0.5, 0.5, 0.85)); F(nose_, (0, 0.8, -17.8), (3.8, 2.4, 1.6)); [F(plain('05070a'), (q * 1.05, 0.6, -18.64), (0.9, 0.9, 0.12)) for q in (1, -1)]
    F(rime, (0, 1.9, -15.4), (3.2, 0.6, 3.2)); [T(rime, (q * 2.7, -0.9, -15.2), (0, 0, q * 4), (0.6, 2.8, 4.0)) for q in (1, -1)]
    for q in (1, -1):
        T(coat, (q * 4.4, -1.2, -5.6), (0, q * -10, q * 5), (3.0, 5.6, 6.0)); T(dkc, (q * 4.0, -0.6, -8.7), (0, q * -20, q * 6), (1.4, 3.4, 3.0)); F(plain('07090e'), (q * 3.2, 2.5, -7.8), (3.4, 2.6, 0.8))
        def eye(f, q=q):
            x, yy = (f.u - 0.5) * f.size[0] + 0.1 * q, (f.v - 0.5) * f.size[1]; rgb = np.zeros(f.u.shape + (3,)) + hexc('9ed8f4'); rgb = np.where(((np.abs(x) < 0.75) & (np.abs(yy) < 0.75))[..., None], np.array(hexc('eefbff'), float), rgb); pu = (np.abs(x) < 0.36) & (np.abs(yy) < 0.5); rgb = np.where(pu[..., None], np.array(hexc('0c2436'), float), rgb); return rgb, np.full(f.u.shape, 255.0), (rgb, np.where(pu, 0, 215.0))
        F(eye, (q * 3.1, 2.3, -8.3), (2.5, 1.9, 0.5)); T(lit, (q * 1.2, 4.9, -8.1), (12, q * -10, q * 21), (4.8, 1.6, 2.6), (0 if q > 0 else 1, 0.5, 0.5)); T(dkc, (q * 3.4, 1.0, -8.5), (0, q * -8, q * 16), (3.2, 0.9, 1.2)); [F(claw_, (q * 2.3, -3.4 - (0.5 if i == 0 else 0), -16.4 + 2.2 * i), (0.9, 2.4 if i == 0 else 1.2, 1.0)) for i in range(4)]
        e = r.bone(f'ear{"l" if q > 0 else "r"}', h, (q * 4.4, hy + 4.6, hz - 1.0), (-58, q * -10, q * 74)); w = 3.6
        for i, (ww, l) in enumerate(((4.0, 3.2), (3.2, 3.0), (2.0, 2.6))):
            if q < 0 and i == 2: continue
            r.c(e, coat, (q * 4.4 + (0.6 * i if q < 0 and i else 0), hy + 6.2 + 2.6 * i, hz - 1.0), (ww * (0.62 if q < 0 and i else 1), l, 1.6))
        r.c(e, dkc, (q * 4.4, hy + 7.0, hz - 1.9), (2.2, 3.6, 0.5))
    r.bone('jaw', h, (0, hy - 2.8, hz - 5.6), (4, 0, 0)); F(coat, (0, -3.9, -10.8), (4.4, 1.8, 10.4), 'jaw'); F(smoothm(ramp('2a1418 4a2430 74404c a0626c'), 0.5), (0, -3.0, -10.4), (3.2, 0.6, 7.0), 'jaw'); F(rime, (0, -4.9, -14.2), (2.4, 1.3, 2.4), 'jaw'); [F(claw_, (q * 1.7, -2.4, -15.0), (0.8, 2.0, 0.8), 'jaw') for q in (1, -1)]; F(plain('0a0608'), (0, -2.7, -9.6), (4.4, 0.7, 6.4))
    # a tail that he does not lift
    t = []; p = 'back'; y, z = 41.0, 19.0
    for i, (w, l) in enumerate(((4.6, 7.0), (5.0, 7.0), (4.4, 7.0), (2.8, 6.0))): n = r.bone(f'tail{i + 1}', p, (0, y, z), (-62 if i == 0 else 7, 0, 0)); r.box(n, mane, (-w / 2, y - w / 2, z - 0.6), (w, w, l + 1.0)); t.append(n); p = n; z += l
    moves_quadruped(r, 26, 30, tail=t, necks=['neck']); quad_moves(r, 21, necks=['neck'], tail=t); garm_moves(r); r.hang = {'chain1': 0.8, 'chain2': 0.3, 'chain3': 0.3, 'chain4': 0.2, 'tail1': -0.2, 'tail2': -0.3, 'tail3': -0.3}; r.middle, r.near, r.facezoom = (0, 28, -4), 8.2, 15; m = r._matrices(r.pose('idle', 12))['head'][:3, 3]; r.faceat = (0, -m[1] - 3, m[2] - 6); return r


if __name__ == '__main__':
    import creatures
    out = sys.argv[1]
    for n in sys.argv[2:]:
        r = creatures.ALL[n](); r.settle(); r.paint(); print(n, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones'); q = dict(size=(520, 640)); c = getattr(r, 'middle', (0, 32, 0)); zo = getattr(r, 'near', 8.2); fc = getattr(r, 'faceat', (0, 56, 0)); fz = getattr(r, 'facezoom', 26); p = getattr(r, 'stand', None)
        p = p or (r.pose('idle', 12) if 'idle' in r.anims else None); V = [r.render(28, 8, **q, zoom=zo, center=c, pose=p), r.render(208, 10, **q, zoom=zo, center=c, pose=p), r.render(18, 2, **q, zoom=fz, center=fc, pose=p)]
        im = Image.new('RGB', (1560, 640)); [im.paste(v, (520 * i, 0)) for i, v in enumerate(V)]; im.save(f'{out}/{n}.png')
