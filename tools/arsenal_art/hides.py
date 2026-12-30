"""The leather of the light armours: dried, with the scales of a dragon on it, and with the breath of a dragon in it. python3 hides.py <picture to look at>"""
import math
from scipy import ndimage as ndi
from icons import *
DRY = ramp('2c1a0e 543620 80593a ac8256 d2ae7c f0d8aa')
# a hide that has been stretched to dry: neck above, four legs, and the edge drawn in between the pegs
HIDE = [(12.6, 2.2), (16, 3.4), (19.4, 2.2), (21, 6), (25.4, 4.2), (29.6, 6.4), (27.4, 11), (25.4, 15.4), (26.6, 20.4), (30, 25.6), (26, 28.6), (21.6, 26.4), (18.6, 27.2), (16, 30.4), (13.4, 27.2), (10.4, 26.4), (6, 28.6), (2, 25.6), (5.4, 20.4), (6.6, 15.4), (4.6, 11), (2.4, 6.4), (6.6, 4.2), (11, 6)]
PEGS = ((26.6, 7), (5.4, 7), (26.4, 25.6), (5.6, 25.6))
CRACKS = ([(21.4, 9), (19.6, 12), (20.6, 14.4), (18.8, 17)], [(9, 12.4), (11.4, 14), (11, 17), (13, 19.4)], [(22, 21.6), (19.6, 21), (18.4, 23.4)])
HEART = [(16, 6.6), (22, 9.2), (22.8, 15.4), (21.6, 21.6), (16, 25.6), (10.4, 21.6), (9.2, 15.4), (10, 9.2)]


def pegged(im, dark):
    for x, y in PEGS: im[int(y), int(x), :3] = dark
    return im


def dried():
    im = g.paint([(P(HIDE), DRY, 0.35), (P(HEART), DRY * 1.04, 0.5)], 21)
    # no seam round the middle: only lighter there, where the skin is thinnest
    rim = P(HEART) & ~ndi.binary_erosion(P(HEART)); plain = g.paint([(P(HIDE), DRY, 0.35)], 21); im[rim] = plain[rim]
    for pts in CRACKS:
        m = L(pts, 1.0) & (im[..., 3] > 0); im[m, :3] = im[m, :3] * 0.5; low = np.roll(np.roll(m, 1, 0), 1, 1) & ~m; im[low, :3] = np.clip(im[low, :3] * 1.12, 0, 255)
    return pegged(im, DRY[0])


def scaled(e):
    h = HUES[e]['hide']; back = DRY * 0.78; im = g.paint([(P(HIDE), back, 0.1)], 23); inner = ndi.binary_erosion(P(HIDE), iterations=2); j, i = np.mgrid[0:32, 0:32]
    # rows of scales, each over the one below, like the tiles of a roof: the lowest row first
    for row in range(5, -1, -1):
        for k in range(-3, 4):
            x, y = 16 + k * 5 + (2.5 if row % 2 else 0), 5.4 + row * 3.7
            one = (np.abs(i + .5 - x) <= 2.5) & (j + .5 >= y - 1.6) & ((i + .5 - x) ** 2 / 6.6 + np.maximum(0, j + .5 - y - 0.8) ** 2 / 9.5 <= 1)
            if (one & inner).sum() < 0.85 * one.sum(): continue
            low = one & ~np.roll(one, -1, 0); im[one, :3] = h[3]; im[one & (i + .5 < x), :3] = h[4]; im[one & (np.abs(i + .5 - x + 1) < 0.9) & (j + .5 < y + 1.6), :3] = h[5]; im[low, :3] = h[1]; im[one & (i + .5 > x + 1.5), :3] = h[2]
    return pegged(im, back[0])


def breathed(e):
    q = HUES[e]; skin = q['skin']; gl = six(q['glow']); im = g.paint([(P(HIDE), skin * 0.85, 0)], 25)
    # the breath stays in the cracks: it runs from the middle to the four legs and to the neck
    for pts in ([(16, 15), (18.6, 11.4), (22.4, 9.6), (26, 6.8)], [(16, 15), (13.2, 11.6), (9.8, 9.4), (6, 6.8)], [(16, 15), (19.4, 18.6), (21, 22), (26, 25.4)], [(16, 15), (12.4, 18.8), (11.2, 22), (6, 25.4)], [(16, 15), (16.8, 9), (15.6, 4)], [(16, 15), (15.4, 22), (16.2, 28)]):
        m = L(pts, 1.0) & (im[..., 3] > 0) & ~(ndi.binary_dilation(im[..., 3] == 0)); halo = ndi.binary_dilation(m) & ~m & (im[..., 3] > 0); im[halo, :3] = im[halo, :3] * 0.62 + gl[1] * 0.38
        far = np.hypot(*(np.mgrid[0:32, 0:32] - np.array([15, 16])[:, None, None])); im[m, :3] = np.where((far < 8)[..., None], gl[3], gl[2])[m]
    sign = SIGNS[e]
    disc = D(16, 15.5, 6.2); im[disc, :3] = skin[0] * 0.7
    ring = disc & ~ndi.binary_erosion(disc); im[ring, :3] = gl[2]
    for y in range(9):
        for x in range(9):
            if sign[y][x] == '#': im[11 + y, 11 + x, :3] = gl[4] if y < 5 else gl[3]
    return pegged(im, skin[0] * 0.5)


def feathered(im, seed=0):
    """two feathers across the corner"""
    white = ramp('6a5c4c 988a76 c0b49c e0d8c4 f6f2e6 ffffff'); grey = ramp('2c2620 4a4036 6e6252 948670 b8aa92 d8ccb4'); q = []
    for (x0, y0), (x1, y1), c, b in (((9, 30.4), (22.6, 17), grey, 0.2), ((13.4, 31.2), (30.4, 17.6), white, 0.4)):
        dx, dy = x1 - x0, y1 - y0; n = math.hypot(dx, dy); ux, uy = dx / n, dy / n; at = lambda t, o: (x0 + dx * t - uy * o, y0 + dy * t + ux * o); q.append((P([at(0.16, 0.6), at(0.34, 2.6), at(0.72, 2.9), at(1, 0.4), at(0.76, -2.2), at(0.34, -2), at(0.16, -0.6)]), c, b)); q.append((L([(x0, y0), at(0.92, 0)], 0.9), c * 0.7, 0))
    top = g.paint(q, 41 + seed); on = top[..., 3] > 0; im = im.copy(); im[on] = top[on]; return im


def all_hides():
    e_ = {'dried_leather': dried(), **{f'{e}_scaled_leather': scaled(e) for e in ELEMENTS}, **{f'{e}_breath_leather': breathed(e) for e in ELEMENTS}}
    return {**e_, 'feathered_leather': feathered(e_['dried_leather']), **{f'{e}_feathered_{k}_leather': feathered(e_[f'{e}_{k}_leather']) for k in ('scaled', 'breath') for e in ELEMENTS}}


def names(): return ['dried_leather'] + [f'{e}_{k}_leather' for k in ('scaled', 'breath') for e in ELEMENTS] + ['feathered_leather'] + [f'{e}_feathered_{k}_leather' for k in ('scaled', 'breath') for e in ELEMENTS]


if __name__ == '__main__':
    al = list(all_hides().values()); W = Image.new('RGBA', (9 * 136, 4 * 170), (139, 139, 139, 255))
    for k, im in enumerate(al):
        a = Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA'); x, y = (0, k // 17 * 2) if k % 17 == 0 else ((k % 17 - 1) % 8 + 1, (k % 17 - 1) // 8 + k // 17 * 2); W.alpha_composite(a.resize((128, 128), 0), (x * 136 + 4, y * 170 + 4)); W.alpha_composite(a.resize((32, 32), 0), (x * 136 + 50, y * 170 + 134))
    W.save(sys.argv[1])
