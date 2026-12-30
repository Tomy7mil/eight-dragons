"""The small pictures of the armour of each material, light and for archers. python3 badges.py <picture to look at> The light and the archer's armours are drawn by icons16.py, which has to run after this."""
from scipy import ndimage as ndi
from icons import *
from metals import MATS, FELT, TAN, WHITE, BONE_
J, I_ = np.mgrid[0:32, 0:32]
DARK = TAN * 0.62
WHITE = six(np.vstack([WHITE, WHITE[-1:]]))


def grainy(im, kind, m, trim, where):
    """what makes copper copper and diamond diamond, also in a picture this small"""
    on = where & (im[..., 3] > 0); rim = on & ~ndi.binary_erosion(im[..., 3] > 0)
    if kind == 'copper':
        n = g.noise(77, 32, 32, 1.1); t = 0.84 + 0.32 * n; im[on & ~rim, :3] = np.clip(im[on & ~rim, :3] * t[on & ~rim][:, None], 0, 255)
    elif kind == 'diamond':
        a = (I_ + J) // 5; b = (I_ - J) // 5; tone = ((a * 7 + b * 13) % 5 - 2) * 0.09; t = 1 + tone; im[on & ~rim, :3] = np.clip(im[on & ~rim, :3] * t[on & ~rim][:, None], 0, 255); spark = on & ~rim & ((I_ + J) % 5 == 0) & ((a + b) % 3 == 0); im[spark, :3] = m[5]
    elif kind == 'gold': line = on & ~rim & ((I_ + J) % 7 == 0) & (J % 2 == 0); im[line, :3] = np.clip(im[line, :3] * 0.8, 0, 255)
    elif kind == 'leather': n = g.noise(31, 32, 32, 0.9); t = 0.9 + 0.2 * n; im[on, :3] = np.clip(im[on, :3] * t[on][:, None], 0, 255)
    elif kind in ('netherite', 'aetherite'): t = 1 + 0.1 * (J % 4 == 0) - 0.08 * (J % 4 == 2); im[on & ~rim, :3] = np.clip(im[on & ~rim, :3] * t[on & ~rim][:, None], 0, 255)
    return im


def rows(im, m, where, knot=None):
    """little plates in rows"""
    on = where & (im[..., 3] > 0); r = J // 4; i = (I_ + (r % 2) * 2) % 4; j = J % 4
    im[on & (j == 0), :3] = np.clip(im[on & (j == 0), :3] * 1.22, 0, 255); im[on & (j == 3), :3] *= 0.6; im[on & (i == 3) & (j > 0), :3] *= 0.76
    if knot is not None: k = on & (j == 1) & (i == 1) & (r % 2 == 0); im[k, :3] = knot
    return im


OPEN = [(16, 11.4), (21.6, 12), (21.6, 22), (19.6, 26.8), (12.4, 26.8), (10.4, 22), (10.4, 12)]; DOME = [(16, 2.6), (22.6, 4), (26.8, 8.6), (27.6, 13.6), (4.4, 13.6), (5.2, 8.6), (9.4, 4)]; CHEEK = [(4.6, 13), (10.8, 13), (11.4, 22), (12.4, 27), (8, 25.6), (5, 20)]
PLATES = [(9, 3.6), (23, 3.6), (23.6, 13), (21.6, 19), (10.4, 19), (8.4, 13)]


GEM = [None]; SOFT = [TAN]


def light_helm(kind, m, trim):
    q = []; b = lambda *p, **k: P(*p, **k)
    if kind in ('netherite', 'aetherite', 'steel'):
        for f in (lambda p: p, flip): q += [(P(f([(7, 11), (2.4, 9), (0.6, 4), (4.6, 5.6), (9, 7)])), m, 0.2), (P(f([(0.6, 5.6), (1.2, 0.6), (4.4, 5.4)])), trim, 0.6)]
    if kind == 'scales':
        for f in (lambda p: p, flip): q += [(P(f([(9, 8), (4.6, 6.4), (1.4, 0.6), (6.4, 2.6), (12, 5)])), trim, 0.6), (P(f([(6, 17), (1, 13.6), (5.4, 13)])), trim, 0.3)]
    if kind == 'gold':
        for f in (lambda p: p, flip): q += [(P(f([(7, 15), (3.6, 11), (2.6, 6), (1, 1), (5, 4), (7.4, 9)])), m, 0.4), (P(f([(7, 17), (3, 14), (0.6, 8.6), (5, 11)])), m, 0)]
    if kind == 'iron': q.append((P([(8, 5), (13, 0.8), (19, 0.8), (24, 5), (20, 6), (12, 6)]), m, 0.1))
    if kind == 'diamond':
        for x, w, k in ((9, 2.4, 3), (16, 2.8, 0.2), (23, 2.4, 3)): q.append((P([(x - w, 9), (x, k), (x + w, 9)]), m, 0.9))
    if kind == 'copper': q += [(P([(14.6, 0.6), (17.4, 0.6), (17.4, 4), (14.6, 4)]), trim, 0.6)]
    q += [(P([(5, 12), (27, 12), (27, 24), (22, 30), (10, 30), (5, 24)]), DARK), (P(OPEN), VOID), (P(DOME), m, 0.4), (P(CHEEK), m, 0.1), (P(flip(CHEEK)), m, -0.2)]
    fur = ramp('5c4830 8a6e4c b49670 d8c4a0 f0e4c8 fffaec')
    q.append((P([(3.8, 11), (28.2, 11), (28.4, 14.6), (3.6, 14.6)]), fur if kind == 'leather' else m, 0.7))
    if kind == 'iron': q.append((P([(14.9, 11), (17.1, 11), (17.1, 20.4), (14.9, 20.4)]), m, 0.6))
    if kind in ('gold', 'diamond'): q.append((P([(16, 9), (18, 12.4), (16, 15.4), (14, 12.4)]), six(trim), 1.2))
    if kind in ('netherite', 'aetherite'): q.append((P([(11, 12), (21, 12), (21, 13.6), (11, 13.6)]), trim, 0.6))
    if kind in ('scales', 'steel'): q.append((P([(16, 8.4), (18.2, 11.6), (16, 14.8), (13.8, 11.6)]), six(GEM[0]), 1.2))
    im = g.paint(q, 5); w = P(DOME) | P(CHEEK) | P(flip(CHEEK)); return dress(im, 'scales', m, w & (J < 11) | (P(CHEEK) | P(flip(CHEEK))) & (J > 14)) if kind == 'scales' else grainy(im, kind, m, trim, w)


def light_coat(kind, m, trim):
    ex = [(P([(11, 14.6), (21, 14.6), (20.6, 17), (11.4, 17)]), m, 0.4), (P([(11.6, 17), (20.4, 17), (20, 19.4), (12, 19.4)]), m, 0), (P([(15.4, 4.6), (16.6, 4.6), (16.6, 14.6), (15.4, 14.6)]), m, 1)]
    if kind == 'copper': ex.append((D(16, 10, 3), trim, 0.5))
    if kind == 'gold': ex += [(L([(16, 5.6), (16, 14.6)], 1.2), m, 1.6), (L([(11.6, 10), (20.4, 10)], 1.2), m, 1.6), (L([(12.8, 6.8), (19.2, 13.2)], 1), m, 1.4), (L([(19.2, 6.8), (12.8, 13.2)], 1), m, 1.4), (D(16, 10, 1.8), six(trim), 1)]
    if kind in ('netherite', 'aetherite'): ex += [(L([(11.6, 6.4), (16, 13), (20.4, 6.4)], 1.2), trim, 0.8)]
    if kind == 'diamond': ex += [(P([(16, 6), (18, 11), (16, 14), (14, 11)]), m, 1.6)]
    if kind == 'leather': ex += [(L([(10, 5), (22.4, 19)], 2), DARK, 0.4), (D(16.4, 12, 1.6), trim, 1)]
    if kind == 'scales': ex += [(P([(10.6, 7), (14, 8.4), (10.8, 9)]), trim, 1), (P(flip([(10.6, 7), (14, 8.4), (10.8, 9)])), trim, 1), (P([(10.6, 10.6), (14, 12), (10.8, 12.6)]), trim, 1), (P(flip([(10.6, 10.6), (14, 12), (10.8, 12.6)])), trim, 1)]
    if kind in ('scales', 'steel'): ex += [(P([(16, 6.4), (18.4, 9.6), (16, 12.8), (13.6, 9.6)]), six(GEM[0]), 1.2)]
    im = coat(SOFT[0], m, DARK, guard=m, shoulder=m, tails=m, buckle=six(trim), collar=None, extra=ex)
    if kind in ('netherite', 'aetherite', 'diamond', 'scales', 'steel'):
        c_ = trim if kind == 'scales' else m; sp = g.paint([(P([(3, 6), (0.8, 1), (6, 4)]), c_, 0.8), (P(flip([(3, 6), (0.8, 1), (6, 4)])), c_, 0.4)], 6); hole = im[..., 3] == 0; im[hole] = sp[hole]
    w = P(TRUNK) | P(ARM) | P(flip(ARM)); return dress(im, 'scales', m, P(TRUNK) & (J < 19) & ~P([(10, 5), (22, 5), (22, 14), (10, 14)]) | P([(6, 24.4), (26, 24.4), (26, 31.4), (6, 31.4)])) if kind == 'scales' else grainy(im, kind, m, trim, w)


THIGH = [(7, 7), (13.2, 7), (12.8, 14.4), (6.8, 14.4)]; SHIN = [(7, 20), (12.4, 20), (12.8, 27.4), (6.6, 27.4)]


def light_legs(kind, m, trim):
    im = legs(SOFT[0], DARK, knee=m, buckle=six(trim)); q = g.paint([(P(THIGH), m, 0.4), (P(flip(THIGH)), m, 0.1)], 9); on = q[..., 3] > 0; im[on] = q[on]; return grainy(im, kind, m, trim, P(THIGH) | P(flip(THIGH)) | (P([(6, 15), (13, 15), (13, 23), (6, 23)]) | P(flip([(6, 15), (13, 15), (13, 23), (6, 23)]))))


SHANK = [(6, 10.6), (14, 10.6), (14, 20.6), (6, 20.6)]; SHANK2 = [(18, 8), (26, 8), (26, 18), (18, 18)]


def light_boots(kind, m, trim, cuff=None):
    im = boots(SOFT[0], m if cuff is None else cuff, DARK, toe=m); q = g.paint([(P([(20, 9), (26, 9), (26, 18), (20, 17)]), m, 0), (P([(8, 12), (14, 12), (14, 21), (8, 21)]), m, 0.5)], 9); on = q[..., 3] > 0; im[on] = q[on]; return grainy(im, kind, m, trim, P(FRONT_) | P(BACK))


def bow_hat(kind, m, trim, cloth_, plume, horns=None):
    """the hood: cloth of the tone of the armour, and plates at the brow, down the middle and at the cheeks"""
    q = [(P([(23, 9), (27, 4), (31, 1.4), (31.2, 4.4), (27.6, 9.6), (24.6, 13)]), plume, 0.5)]
    if horns is not None: q += [(P([(9, 7), (5.4, 4.4), (4.4, 0.4), (8.4, 2.6), (12, 5.4)]), horns, 0.6), (P(flip([(9, 7), (5.4, 4.4), (4.4, 0.4), (8.4, 2.6), (12, 5.4)])), horns, 0.3)]
    rim = [(16, 5), (23.4, 9.2), (25, 18), (22.6, 26.6), (16, 30.2), (9.4, 26.6), (7, 18), (8.6, 9.2)]
    q += [(P(HOOD), cloth_, 0.2), (P([(14.2, 1.2), (17.8, 1.2), (17.8, 7), (14.2, 7)]), m, 0.7), (P(rim), m, 0.4), (P(FACE), VOID), (P([(8, 9.4), (16, 5), (24, 9.4), (24, 12.6), (16, 8.6), (8, 12.6)]), m, 0.8), (P([(16, 5), (18.2, 7.8), (16, 10.6), (13.8, 7.8)]), six(trim), 1.2)]
    im = g.paint(q, 5); return grainy(im, kind, m, trim, P(rim) & ~P(FACE))


def bow_coat(kind, m, trim, felt, plume, soft, knot):
    im = coat(soft, m, six(DARK), tails=m, buckle=six(trim), extra=[(P(flip([(10.4, 2.4), (4, 3.6), (0.8, 10), (2, 14.6), (9, 13)])), m, 0.6), (P([(4.6, 5), (1.8, 9), (1.2, 16), (4, 14)]), plume, 0.4), (P([(7, 5.4), (4.4, 9.6), (4, 17), (6.8, 14.4)]), six(WHITE), 0.2),
        (P([(10, 2.4), (22, 2.4), (20.4, 6.6), (16, 8.8), (11.6, 6.6)]), felt, 0.4), (P([(12.6, 6), (16, 8), (15.4, 14), (12.4, 13)]), felt, 0.2), (L([(23, 6), (9.6, 21)], 2.2), DARK, 0.6), (D(17.4, 12.4, 1.5), six(trim), 1)])
    body_ = P(TRUNK) & (J > 8); clear = body_ & ~L([(23, 6), (9.6, 21)], 2.6) & ~P([(12.2, 5.6), (16.6, 7.6), (16, 14.6), (12, 13.6)]) & ~P([(8, 20), (24, 20), (24, 24), (8, 24)]); tail = P([(6, 24.4), (26, 24.4), (26, 31.4), (6, 31.4)])
    im = rows(im, m, clear | tail, knot) if kind != 'scales' else dress(im, 'scales', m, clear | tail | P(flip([(10.4, 2.4), (4, 3.6), (0.8, 10), (2, 14.6), (9, 13)]))); return grainy(im, kind, m, trim, clear | tail)


def bow_legs(kind, m, trim, soft, felt, knot):
    im = legs(soft, six(DARK), knee=m, buckle=six(trim)); t = [(6.8, 7), (14.4, 7), (13.6, 14.6), (6.4, 14.6)]; q = g.paint([(P(t), m, 0.2), (P(flip(t)), m, 0), (P([(6, 21.6), (13.6, 21.6), (13.6, 24), (6, 24)]), felt, 0.4), (P(flip([(6, 21.6), (13.6, 21.6), (13.6, 24), (6, 24)])), felt, 0.1)], 9); on = q[..., 3] > 0; im[on] = q[on]; w = P(t) | P(flip(t))
    im = rows(im, m, w, knot) if kind != 'scales' else dress(im, 'scales', m, w); return grainy(im, kind, m, trim, w)


def material(kind):
    """@return the eight pictures of one material: the light one and that of the archers"""
    q = MATS[kind]; m = six(np.vstack([q['m'][:1], q['m'][1:6]])); tr = six(q['trim']); pl = six(q['feather']); felt = six(FELT[kind]); knot = TAN[4] if kind not in ('netherite', 'aetherite') else tr[3]
    light = (light_helm(kind, m, tr), light_coat(kind, m, tr), light_legs(kind, m, tr), light_boots(kind, m, tr)); return light, (bow_hat(kind, m, tr, felt, pl), bow_coat(kind, m, tr, felt, pl, TAN * 0.85, knot), bow_legs(kind, m, tr, TAN * 0.8, felt, knot), light_boots(kind, m, tr, cuff=felt))


def dragon(e, steel):
    q = HUES[e]; m = six(q['steel']) if steel else q['hide']; tr = six(q['glow']); soft = six(q['skin']); kind = 'steel' if steel else 'scales'; bone = six(BONE_); cloth_ = six(q['cloth']); trim = tr if steel else bone; belly = six(bellied(m))
    b = boots(soft, cloth_, soft * 0.5, toe=belly if not steel else m); s = g.paint([(P([(20, 9), (26, 9), (26, 18), (20, 17)]), m, 0), (P([(8, 12), (14, 12), (14, 21), (8, 21)]), m, 0.5)], 9); on = s[..., 3] > 0; b[on] = s[on]
    if not steel: b = dress(b, 'scales', m, on)
    return bow_hat(kind, m, trim, cloth_, cloth_ if steel else m, horns=m if steel else bone), bow_coat(kind, m, trim, cloth_, cloth_ if steel else m, soft, tr[3]), bow_legs(kind, m, trim, soft, cloth_, tr[3]), b


def quick(e, steel):
    """the light one of a dragon"""
    q = HUES[e]; GEM[0] = q['glow']; SOFT[0] = six(q['skin']) if not steel else six(q['steel']) * 0.72; m = six(q['steel']) if steel else q['hide']; kind = 'steel' if steel else 'scales'; tr = six(q['glow']) if steel else six(BONE_)
    try: return light_helm(kind, m, tr), light_coat(kind, m, tr), light_legs(kind, m, tr), light_boots(kind, m, tr)
    finally: SOFT[0] = TAN


def every():
    out = {}
    for k in MATS: out[f'light_{k}'], out[f'archer_{k}'] = material(k)
    for e in ELEMENTS: out[f'{e}_hide'] = quick(e, False); out[f'{e}_mail'] = quick(e, True); out[f'{e}_archer_hide'] = dragon(e, False); out[f'{e}_archer_mail'] = dragon(e, True)
    return out


if __name__ == '__main__':
    al = every(); W = Image.new('RGBA', (4 * 4 * 100, ((len(al) + 3) // 4) * 100), (139, 139, 139, 255))
    for i, (n, ims) in enumerate(al.items()):
        for k, im in enumerate(ims): W.alpha_composite(Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA').resize((96, 96), 0), ((i % 4 * 4 + k) * 100 + 2, i // 4 * 100 + 2))
    W.save(sys.argv[1])
