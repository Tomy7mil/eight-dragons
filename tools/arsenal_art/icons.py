"""The small pictures of the clothes, drawn like those of the robes: shapes with the light from the upper left. python3 icons.py <picture to look at> The light and the archer's armours are drawn by icons16.py, which has to run after this."""
from kit import *
sys.path.insert(0, str(ROOT / 'tools/magic_art'))
import generate as g
from suits import LINEN, COAT, MOSS, IRONS, SOOT, DUSK_, VIOLET, NIGHTB, AMETHYST, SILVERS, BUCKLE
six = lambda c: np.array([c[min(len(c) - 1, i)] for i in range(6)]) if len(c) < 6 else c[:6]
P = lambda *polys, **k: g.shape(polys=list(polys), **k)
D = lambda x, y, r=1.6: g.shape(dots=[(x, y, r)])
L = lambda pts, w: g.shape(lines=[(pts, w)])
flip = lambda poly: [(32 - x, y) for x, y in poly]


def dress(im, kind, colours, where):
    """scales or rings over a part of a finished picture"""
    j, i = np.mgrid[0:32, 0:32]; on = where & (im[..., 3] > 0)
    if kind == 'scales': row = j // 3; t = 1 + 1.15 * SCALE[j % 3, (i + (row % 2) * 2) % 4]
    else: t = 1 + 0.13 * ((i + j % 2) % 2 == 0) - 0.1 * (j % 2)
    im[on, :3] = np.clip(im[on, :3] * t[on][:, None], 0, 255); return im


HOOD = [(16, 0.8), (22, 4.4), (26.6, 11), (27.6, 21), (30, 28.6), (23, 29.6), (16, 31.4), (9, 29.6), (2, 28.6), (4.4, 21), (5.4, 11), (10, 4.4)]; FACE = [(16, 7), (21, 11.4), (22.4, 18), (20.6, 24.4), (16, 27.6), (11.4, 24.4), (9.6, 18), (11, 11.4)]
VOID = ramp('050506 08080a 0c0c10 101016 14141a 18181e')


def hood(cloth_, rim, brow=None, mask=None, eyes=None, horns=None, crest=None, gem=None, kind=None, dressing=None):
    q = []
    if horns is not None:
        for f in (lambda p: p, flip): q.append((P(f([(8, 9), (4.4, 6), (1.2, 1.4), (0.8, 6.6), (3.6, 12.4), (6.6, 14)])), horns, 0.4))
    if crest is not None: q.append((P([(12.4, 5), (14, 0.6), (16, 3), (18, 0.6), (19.6, 5)]), crest, 0.3))
    n = len(q); q += [(P(HOOD), cloth_, 0.2), (P([(16, 5.6), (23, 9.4), (24.6, 18), (22.4, 26.6), (16, 30), (9.6, 26.6), (7.4, 18), (9, 9.4)]), rim, 0.2), (P(FACE), VOID)]
    if mask is not None: q.append((P([(9.7, 19.4), (16, 17.8), (22.3, 19.4), (20.6, 25), (16, 28), (11.4, 25)]), mask, 0.3))
    if brow is not None: q.append((P([(8.4, 9.4), (16, 6), (23.6, 9.4), (23.4, 12), (16, 8.8), (8.6, 12)]), brow, 0.5))
    if gem is not None: q.append((P([(16, 5), (18.4, 8), (16, 11), (13.6, 8)]), gem, 1.2))
    im = g.paint(q, 5)
    if kind: im = dress(im, kind, cloth_, P(HOOD) & ~P([(16, 5.6), (23, 9.4), (24.6, 18), (22.4, 26.6), (16, 30), (9.6, 26.6), (7.4, 18), (9, 9.4)]))
    return im


def helm(plate, rings, glow):
    fin = [(6, 11), (1.4, 6), (0.8, 1.4), (4.6, 4), (8.6, 8)]
    im = g.paint([(P(fin), plate, -0.2), (P(flip(fin)), plate, -0.4), (P([(5, 16), (27, 16), (27, 28), (22, 31), (10, 31), (5, 28)]), rings), (P(FACE), VOID), (P([(16, 2.4), (23, 4.4), (27, 10), (27.4, 16), (22.6, 15), (16, 12.6), (9.4, 15), (4.6, 16), (5, 10), (9, 4.4)]), plate, 0.4), (P([(5, 15), (9.8, 14.4), (10.4, 24), (7, 27)]), plate, 0.1), (P(flip([(5, 15), (9.8, 14.4), (10.4, 24), (7, 27)])), plate, -0.3), (P([(14.6, 1.6), (17.4, 1.6), (17.2, 16), (14.8, 16)]), plate, 0.9), (P([(16, 6), (18.2, 9), (16, 12), (13.8, 9)]), glow, 1.2)], 7)
    return dress(im, 'mail', rings, P([(5, 24), (27, 24), (27, 31), (5, 31)]))


ARM = [(9, 4), (3, 9), (1.6, 22), (7.4, 23.4), (10, 13)]; TRUNK = [(9, 3.6), (23, 3.6), (23.4, 15), (24.4, 28), (7.6, 28), (8.6, 15)]


def coat(sleeve, main, belt, guard=None, front=None, strap=None, shoulder=None, gem=None, tails=None, collar=None, buckle=None, kind=None, extra=()):
    q = [(P(ARM), sleeve, 0), (P(flip(ARM)), sleeve, -0.3)]
    if guard is not None: q += [(P([(1.8, 16.6), (8.8, 17.4), (7.6, 24), (1.4, 23)]), guard, 0.2), (P(flip([(1.8, 16.6), (8.8, 17.4), (7.6, 24), (1.4, 23)])), guard, -0.2)]
    if tails is not None: q += [(P([(7.6, 26), (15, 26), (14, 31.4), (6, 31.4)]), tails, 0.1), (P(flip([(7.6, 26), (15, 26), (14, 31.4), (6, 31.4)])), tails, -0.2)]
    q.append((P(TRUNK), main, 0.2)); fr = P([(11.6, 6), (20.4, 6), (20, 19.6), (16, 22), (12, 19.6)])
    if front is not None: q.append((fr, front, 0.4))
    if strap is not None: q.append((L([(10, 5), (22.6, 20.6)], 2.2), strap, 0.3))
    q.append((P([(8.2, 20.4), (23.8, 20.4), (24, 23.6), (8, 23.6)]), belt, 0.2))
    if collar is not None: q.append((P([(10, 2.4), (22, 2.4), (20.4, 6.4), (16, 8.6), (11.6, 6.4)]), collar, 0.4))
    if shoulder is not None: q += [(P([(10.4, 2.8), (4, 4.4), (1, 10), (8.6, 10.4)]), shoulder, 0.5), (P(flip([(10.4, 2.8), (4, 4.4), (1, 10), (8.6, 10.4)])), shoulder, 0.1)]
    if buckle is not None: q.append((P([(14, 20), (18, 20), (18, 24), (14, 24)]), buckle, 0.8))
    if gem is not None: q.append((P([(16, 9), (18.4, 12), (16, 15), (13.6, 12)]), gem, 1.2))
    im = g.paint(q + list(extra), 6)
    if kind == 'scales': im = dress(im, 'scales', main, P([(10.4, 2.8), (4, 4.4), (1, 10), (8.6, 10.4)]) | P(flip([(10.4, 2.8), (4, 4.4), (1, 10), (8.6, 10.4)])) | (fr if front is not None else fr & False))
    if kind == 'mail': im = dress(im, 'mail', main, P(TRUNK) & ~fr)
    return im


LEGS = [(7, 4), (25, 4), (26.4, 28.6), (18.2, 28.6), (16, 13), (13.8, 28.6), (5.6, 28.6)]


def legs(main, belt, knee=None, buckle=None, kind=None, side=None):
    q = [(P(LEGS), main, 0.2)]
    if side is not None: q += [(P([(6.8, 7), (9.4, 7), (8.6, 24), (6, 24)]), side, 0.4), (P(flip([(6.8, 7), (9.4, 7), (8.6, 24), (6, 24)])), side, 0)]
    k = [(7, 15.6), (12.6, 15.6), (12.4, 21), (9.6, 22.6), (6.6, 21)]
    if knee is not None: q += [(P(k), knee, 0.5), (P(flip(k)), knee, 0.2)]
    q.append((P([(6.6, 3), (25.4, 3), (25.6, 7), (6.4, 7)]), belt, 0.4))
    if buckle is not None: q.append((P([(14, 2.6), (18, 2.6), (18, 7.4), (14, 7.4)]), buckle, 0.8))
    im = g.paint(q, 7)
    if kind == 'scales' and knee is not None: im = dress(im, 'scales', knee, P(k) | P(flip(k)))
    if kind == 'mail': im = dress(im, 'mail', main, P(LEGS) & (np.mgrid[0:32, 0:32][0] > 7))
    return im


BACK = [(18, 5), (26, 5), (26, 18), (30.5, 21), (30.5, 26), (18, 26)]; FRONT_ = [(6, 8), (14, 8), (14, 20), (19, 23), (19, 29), (6, 29)]


def boots(main, fold, sole, wrap=None, toe=None, kind=None):
    q = [(P(BACK), main, -0.4), (P([(18, 24.4), (30.5, 24.4), (30.5, 26.4), (18, 26.4)]), sole), (P([(17.6, 3.6), (26.4, 3.6), (26.4, 8.4), (17.6, 8.4)]), fold, -0.2), (P(FRONT_), main, 0.4), (P([(6, 27.2), (19, 27.2), (19, 29.6), (6, 29.6)]), sole)]
    if wrap is not None: q += [(P([(6, 15), (14, 16), (14, 18.4), (6, 17.4)]), wrap, 0.3), (P([(18, 12.4), (26, 13.4), (26, 15.6), (18, 14.6)]), wrap, 0)]
    if toe is not None: q += [(P([(13, 21.6), (19.4, 23), (19.4, 27.4), (13.6, 27.4)]), toe, 0.6), (P([(25, 18.8), (31, 20.8), (31, 24.6), (25.6, 24.6)]), toe, 0.2)]
    q.append((P([(5.6, 6.5), (14.4, 6.5), (14.4, 11.6), (5.6, 11.6)]), fold, 0.4)); im = g.paint(q, 8)
    if kind: im = dress(im, kind, fold, P([(5.6, 6.5), (14.4, 6.5), (14.4, 11.6), (5.6, 11.6)]) | P([(17.6, 3.6), (26.4, 3.6), (26.4, 6.4), (17.6, 6.4)]))
    return im


def tall_hat(cloth_, steel, glow):
    q = [(P([(0.6, 25.4), (9, 21.4), (23, 21.4), (31.4, 25.4), (24, 30), (8, 30)]), cloth_, -0.3), (P([(0.6, 25.4), (4, 27.6), (8, 28.6), (24, 28.6), (28, 27.6), (31.4, 25.4), (24, 30.4), (8, 30.4)]), steel, 0.2), (P([(7.6, 24), (10.4, 13), (14.4, 5.4), (22.4, 0.8), (28, 4.8), (22.4, 7), (22.4, 15), (24.4, 24)]), cloth_, 0.5)]
    for x, y in ((9.6, 17.4), (12.8, 16.2), (16, 14.8), (19.2, 16.2), (22.4, 17.4)): q.append((P([(x - 1.7, 23), (x, y), (x + 1.7, 23)]), steel, 0.5))
    q += [(P([(7.8, 24.6), (8.6, 21), (23.6, 21), (24.2, 24.6), (16, 26.2)]), steel, 0.4), (P([(16, 19), (18.8, 22.6), (16, 26.2), (13.2, 22.6)]), six(glow), 1.2), (D(27.4, 5.2, 1.8), six(glow), 1.2)]
    return g.paint(q, 5)


def gown(cloth_, lining, trim, belt, gem, mantle, glow=None, shoulder=None):
    q = [(P([(9, 4), (2, 10), (0.6, 23), (8, 25), (10, 13)]), cloth_, -0.1), (P(flip([(9, 4), (2, 10), (0.6, 23), (8, 25), (10, 13)])), cloth_, -0.3), (P([(0.4, 21.6), (8.4, 22.8), (8, 25.6), (0.2, 24.4)]), trim, 0.2), (P(flip([(0.4, 21.6), (8.4, 22.8), (8, 25.6), (0.2, 24.4)])), trim), (P([(9, 4), (23, 4), (23, 15), (26.6, 30), (5.4, 30), (9, 15)]), cloth_, 0.2),
         (P([(5.8, 28.2), (26.2, 28.2), (26.6, 31), (5.4, 31)]), trim, 0.2), (P([(13.6, 12), (18.4, 12), (19.4, 30.4), (12.6, 30.4)]), lining, 0.5)]
    if glow is not None: q += [(D(16, y, 0.9), six(glow), 1) for y in (22, 24.8, 27.6)]
    q += [(P([(8.8, 16.6), (23.2, 16.6), (23.4, 19.4), (8.6, 19.4)]), belt, 0.3), (P([(9.4, 2.6), (22.6, 2.6), (27.6, 9.4), (21, 12.4), (16, 14.4), (11, 12.4), (4.4, 9.4)]), mantle, 0.3), (P([(4.4, 9), (11, 11.6), (16, 13.6), (21, 11.6), (27.6, 9), (27.6, 11), (21, 13.8), (16, 15.8), (11, 13.8), (4.4, 11)]), trim, 0.4)]
    if shoulder is not None: q += [(P([(9.6, 2.4), (4.4, 3.4), (1.6, 8), (8.4, 8.6)]), shoulder, 0.6), (P(flip([(9.6, 2.4), (4.4, 3.4), (1.6, 8), (8.4, 8.6)])), shoulder, 0.2)]
    q.append((P([(16, 6), (18.6, 9.2), (16, 12.4), (13.4, 9.2)]), six(gem), 1.2)); return g.paint(q, 6)


PIECES = ('helmet', 'chestplate', 'leggings', 'boots')


def every():
    bone = ramp('241a16 463830 746252 a89480 d8c8b0 f0e6d4'); out = {}
    amethyst = six(AMETHYST)
    out['sorcerer'] = (hood(NIGHTB, VIOLET, brow=SILVERS, gem=amethyst), gown(NIGHTB, VIOLET, SILVERS, VIOLET * 0.7, AMETHYST, VIOLET), legs(NIGHTB * 0.85, VIOLET, buckle=SILVERS), boots(NIGHTB, SILVERS, NIGHTB * 0.5))
    for e in ELEMENTS:
        q = HUES[e]; h, sk, st, gl, cl, li = q['hide'], q['skin'], six(q['steel']), six(q['glow']), q['cloth'], q['lining']; belly = bellied(h)
        out[f'{e}_archmage'] = (tall_hat(cl, st, q['glow']), gown(cl, li, st, st, q['glow'], li, glow=q['glow'], shoulder=st), legs(cl * 0.85 if e == 'arcane' else li, st, buckle=gl), boots(sk, st, sk * 0.5, toe=st))
    return out


def save(im, name):
    p = ASSETS / f'textures/item/{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True)


if __name__ == '__main__':
    al = every(); W = Image.new('RGBA', (4 * 4 * 100, ((len(al) + 3) // 4) * 100), (139, 139, 139, 255))
    for i, (n, ims) in enumerate(al.items()):
        for k, im in enumerate(ims): W.alpha_composite(Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA').resize((96, 96), 0), ((i % 4 * 4 + k) * 100 + 2, i // 4 * 100 + 2))
    W.save(sys.argv[1])
