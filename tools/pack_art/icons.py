"""Pictures of the items. Packs are the worn sculpts seen from behind, reduced to 32 pixels and drawn over: outline, contrast and a spark of light. Upgrades are drawn by hand."""
import math
import numpy as np
from PIL import Image
from scipy import ndimage as nd
import model, sculpts
from shapes import *

K = 6       # each pixel of the icon is made out of so many
#: from where each one is seen, and how big
VIEWS = dict(quiver_pack=(196, 12), void_pack=(200, 6), mimic_pack=(208, 14))


def render(parts, yaw, pitch):
    """Colour, dyed and covered for each small pixel, fitted into the icon."""
    pts, faces = [], []
    a, b = math.radians(yaw), math.radians(pitch)
    turn = np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]]) @ np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    for part in parts:
        q = np.array(part['quads']).reshape(-1, 8)
        for f, x, y, z, w, h, c, flag in q:
            axis = (1, 2, 0)[f // 2]; first, second = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
            p = np.array([[x, y, z]] * 4, float) / 8; p[1:3, first] += w / 8; p[2:4, second] += h / 8
            n = np.zeros(3); n[axis] = 1 if f % 2 else -1; n = turn @ n
            if part['motion'] == 'JAW':
                cj, sj = math.cos(.42), math.sin(.42); v = np.array(part['pivot'], float); p = (p - v) @ np.array([[1, 0, 0], [0, cj, -sj], [0, sj, cj]]).T + v
            s = (turn @ p.T).T; pts.append(s)
            if n[2] < 0: faces.append((s, n, c, flag))
    pts = np.concatenate(pts); lo, hi = pts.min(0), pts.max(0); size = N * K
    zoom = (size - 2.2 * K) / max(hi[0] - lo[0], hi[1] - lo[1]); off = size / 2 - (lo + hi)[:2] / 2 * zoom
    img, depth, dyed = np.zeros((size, size, 3)), np.full((size, size), 1e9), np.zeros((size, size), bool)
    for s, n, c, flag in faces:
        u, v = s[:, 0] * zoom + off[0], s[:, 1] * zoom + off[1]
        x0, x1, y0, y1 = int(max(0, u.min())), int(min(size - 1, u.max() + 1)), int(max(0, v.min())), int(min(size - 1, v.max() + 1))
        gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        e1, e2 = np.array([u[1] - u[0], v[1] - v[0]]), np.array([u[3] - u[0], v[3] - v[0]]); det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6: continue
        px, py = gx + .5 - u[0], gy + .5 - v[0]; k, l = (px * e2[1] - py * e2[0]) / det, (py * e1[0] - px * e1[1]) / det
        z = s[0, 2] + k * (s[1, 2] - s[0, 2]) + l * (s[3, 2] - s[0, 2])
        m = (k >= -.02) & (k <= 1.02) & (l >= -.02) & (l <= 1.02) & (z < depth[gy, gx])
        light = 1.05 if flag & 1 else .66 + .42 * max(0, float(n @ np.array([-.4, -.6, -.68])))
        depth[gy[m], gx[m]] = z[m]; img[gy[m], gx[m]] = np.array([c >> 16 & 255, c >> 8 & 255, c & 255]) * light; dyed[gy[m], gx[m]] = bool(flag & 2)
    return img, dyed, depth < 1e8, depth


GREYS = ramp('404040', '6e6e6e', 'a4a4a4', 'd4d4d4', 'ffffff', n=8)


def layers(under, dyed, top=None):
    """Items drawn one over the other: the middle one takes the dye."""
    all_ = under.copy()
    for i in (dyed, top):
        if i is None: continue
        rim = nd.binary_dilation(i.a) & ~i.a & all_.a; all_.rgb[rim] *= .6; all_.rgb[i.a] = i.rgb[i.a]; all_.a |= i.a
    full = np.asarray(all_.image()).copy(); mine = dyed.a & ~top.a if top else dyed.a.copy(); over = np.zeros_like(full); over[mine] = full[mine]; full[mine] = 0
    return Image.fromarray(full), Image.fromarray(over)


def satchel_icon():
    u = Item(); u.part(L([(5, 14), (7, 5), (16, 2), (25, 5), (27, 14)], 1.3), LEATHER, 1.2); u.part(P((3, 13), (29, 13), (29.5, 25), (26, 30), (6, 30), (2.5, 25)), LEATHER, 3, noise=.07, base=.56); u.part(R(19, 6, 25, 14) , CREAM, 1); u.dots('b03a2c', (22, 9), (22, 10))
    for x in range(6, 27, 2): u.dots('e8b87c', (x, 27))
    d = Item(); d.part(P((3, 11), (6, 8.5), (26, 8.5), (29, 11), (30, 18), (24, 22.5), (16, 25), (8, 22.5), (2, 18)), GREYS, 3, base=.58, noise=.05)
    for x, y in ((5, 18), (7, 20), (9, 21), (12, 22), (20, 22), (23, 21), (25, 20), (27, 18)): d.dots('ffffff', (x, y - 1))
    t = Item(); t.part(R(14, 17, 18, 29), LEATHER, 1.4, base=.42); t.part(R(12, 21, 20, 27), GOLD, 1.4); t.part(R(14.4, 23, 17.6, 25), DARKLEATHER, 1, base=.2)
    return layers(u, d, t)


CANVAS = ramp('4a3820', '86683c', 'bc9c64', 'e2c894', 'fff0cc')


def bedroll(i, d, y, r, x0, x1, bands):
    i.part(R(x0, y - r, x1, y + r) | E(x0, y, r * .8, r) | E(x1, y, r * .8, r), CREAM, r, light=1.3)
    for a, b in bands: d.part(R(a, y - r + .2, b, y + r - .2), GREYS, r, light=1.3, line=False)


def adventurer_icon():
    u, d, t = Item(), Item(), Item(); u.part(P((8, 4), (24, 4), (26, 22), (23, 24.5), (9, 24.5), (6, 22)), CANVAS, 3, noise=.08); u.part(R(2.5, 12, 7, 22), CANVAS, 1.8); u.part(R(2, 11, 7.5, 14.5), LEATHER, 1.3)
    r = ring(27.5, 14.5, 4, 1.8, 6); u.part(r, ramp('4a3416', '86622c', 'be9650', 'e4c486', 'fdf0c8'), 1, tex=lambda X, Y: .14 * np.sin((X + Y) * 3)); bedroll(u, d, 26.5, 4, 4.5, 27.5, ((3.6, 6.2), (25.8, 28.4)))
    d.part(P((9, 1.5), (23, 1.5), (26, 5), (26, 12.5), (6, 12.5), (6, 5)), GREYS, 3, base=.56, noise=.05); u.part(R(10, 14, 22, 22), CANVAS, 2, base=.6)
    for x in (10.5, 21.5): t.part(R(x - 1.2, 1.5, x + 1.2, 16), LEATHER, 1.1); t.part(R(x - 2, 13.4, x + 2, 16.6), GOLD, 1.1); t.part(R(x - 1.2, 22.5, x + 1.2, 30.3), LEATHER, 1.1)
    t.part(R(12.5, 17, 19.5, 19), LEATHER, 1); t.dots('f7c84a', (15, 19), (16, 19), (15, 20), (16, 20)); return layers(u, d, t)


def explorer_icon():
    u, d, t = Item(), Item(), Item(); u.part(R(24.4, 1, 26.6, 9), CREAM, 1); u.part(R(23.5, 8, 28.8, 26), LEATHER, 2, base=.6); u.part(P((8, 8), (22, 8), (24, 27), (21, 30), (9, 30), (6, 27)), DARKLEATHER, 3, noise=.06, base=.56); bedroll(u, d, 5, 3.6, 5, 23, ((3.6, 6.2), (12.6, 15.4), (21.8, 24.2)))
    d.part(P((8, 9), (22, 9), (23.5, 12), (23.5, 17), (15, 20.5), (6.5, 17), (6.5, 12)), GREYS, 2.6, base=.58, noise=.05); d.part(R(9.5, 22, 20.5, 25), GREYS, 1.2, base=.6)
    for y in (9, 17, 25): t.part(R(23, y - 1.2, 29.3, y + 1.2), GOLD, 1)
    for x in (9.5, 19.5): t.part(R(x - .9, 1.5, x + .9, 19), LEATHER, 1); t.part(R(x - 1.7, 17, x + 1.7, 19.8), GOLD, 1)
    t.part(E(14.6, 13.6, 3.2), GOLD, 1.1); t.part(E(14.6, 13.6, 2), CREAM, 1, base=.8); t.dots('d02a24', (15, 12), (14, 13)).dots('28304c', (14, 14), (13, 15)); t.part(P((6, 26), (10, 30.5), (7, 30.5), (5.5, 28)), GOLD, 1); t.part(P((24.5, 26), (20, 30.5), (23, 30.5), (25, 28)), GOLD, 1)
    t.part(L([(6, 10), (3.4, 10.5), (3.2, 14)], .7), STEEL, .8); t.part(R(.8, 14.5, 5.6, 22.5), STEEL, 1.1); t.part(R(2, 16.3, 4.4, 21), FIRE, 1.4, base=.8, line=False); return layers(u, d, t)


def titan_icon():
    dark = ramp('10131c', '262c3c', '46506a', '7484a4', 'd0dcf0'); u, d, t = Item(), Item(), Item(); u.part(P((8, 6), (24, 6), (25.5, 18), (22, 26), (16, 31), (10, 26), (6.5, 18)), dark, 3, base=.5); u.part(P((8, 15.5), (16, 20), (24, 15.5), (24.4, 17.6), (16, 22.4), (7.6, 17.6)), GOLD, 1); u.part(P((9.6, 24), (16, 28.6), (22.4, 24), (22, 26), (16, 31), (10, 26)), GOLD, 1)
    for x in (5, 27):
        u.part(R(x - 2.6, 4, x + 2.6, 25), dark, 2, base=.52); u.part(P((x - 2.4, 4), (x, .4), (x + 2.4, 4)), GOLD, 1)
        for y in (4.6, 13.5, 24.5): u.part(R(x - 3.1, y - 1.2, x + 3.1, y + 1.2), GOLD, 1)
        d.part(R(x - .9, 7, x + .9, 11.3), GREYS, 3, base=.95, line=False); d.part(R(x - .9, 16, x + .9, 22), GREYS, 3, base=.95, line=False)
    u.part(E(16, 11.4, 6.4), GOLD, 1.8); u.part(E(16, 11.4, 4.8), dark, 1, base=.15); d.part(E(16, 11.4, 3.3), GREYS, 2, base=.95, line=False); d.dots('ffffff', (15, 10), (14, 10), (15, 9)); d.part(R(15.2, 23, 16.8, 27), GREYS, 1, base=.95, line=False); return layers(u, d)


def rack_icon():
    i = Item(); i.part(R(5, 9, 27, 30), WOOD, 1.5, base=.2)
    for k, (y, row) in enumerate(((18, (RED, AMBER, GREEN)), (28, (PURPLE, TEAL, BLUE)))):
        for x, c in zip((9.8, 16, 22.2), row): i.part(R(x - .9, y - 7, x + .9, y - 3), WHITE, 1); i.part(R(x - 1.2, y - 8, x + 1.2, y - 6.2), WOOD, 1, base=.8); i.part(E(x, y - 2, 2.9, 2.9), c, 1.6, light=1.2, base=.62); i.dots('ffffff', (int(x - 1), y - 4))
        i.part(R(5, y + .4, 27, y + 2.4), WOOD, 1, base=.72)
    i.part(R(3, 8.5, 6.2, 31), WOOD, 1.3, base=.6); i.part(R(25.8, 8.5, 29, 31), WOOD, 1.3, base=.6); i.part(R(2.6, 7.6, 29.4, 10), WOOD, 1.2, base=.76)
    for x in (4.6, 27.4):
        for y in (8.8, 19.4, 29.8): i.part(R(x - 2.2, y - 1.3, x + 2.2, y + 1.3), GOLD, 1)
    i.part(E(11, 5, 3.6, 3), COPPER, 2); i.part(L([(11, 2), (15, 1.2), (19, 3), (21, 4.5)], .8), COPPER, .8); i.part(E(22, 5.6, 2.3), TEAL, 1.4, base=.7); return i.image(), None


def dragon_icon(e):
    c = sculpts.ELEMENTS[e]; i = Item(); h = c['horn']
    for s in (-1, 1):
        q = lambda *p: [(16 + s * x, y) for x, y in p]
        if e in ('fire', 'lightning'): i.part(L(q((7, 9), (12, 6.5), (13, 1.5)), 2, .6), h, 1.6)
        if e == 'lightning': i.part(L(q((11.5, 6), (9, 1.5)), 1, .5), h, 1)
        if e == 'ice': i.part(P(*q((6, 9), (14.5, .5), (11, 11))), h, 1.6); i.part(P(*q((9, 11), (15.5, 7.5), (10, 14))), h, 1.2)
        if e == 'earth': i.part(P(*q((6, 9), (9, 1), (13, 3), (11.5, 11))), h, 1.4); i.part(P(*q((9, 11), (13, 6.5), (15.5, 8), (12, 14))), h, 1.1)
        if e == 'water': i.part(P(*q((9, 9), (15.6, 6), (13.8, 10), (15.8, 13), (13.4, 15), (14.4, 19), (9, 17))), c['scale'], 1, base=.72); [i.part(L(q((10, 13), t), .5), h, .5, base=.62, line=False) for t in ((14.5, 7.5), (14.6, 13), (13.4, 17.6))]
        if e == 'plant': i.part(L(q((7, 9), (11, 5), (11, 1.5)), 1.4, .6), h, 1.2); i.part(E(16 + s * 13, 3.6, 2.7, 1.6, -s * 40), LEAF, 1.2, base=.62); i.part(E(16 + s * 8.4, 2.4, 2.4, 1.4, s * 50), LEAF, 1.2, base=.7); i.part(E(16 + s * 13, 9, 2.4, 1.4, s * 30), LEAF, 1.2, base=.6)
        if e == 'arcane': i.part(L(q((7, 9.5), (10.5, 6.5), (12.6, 3), (13.4, .8)), 1.9, .7), h, 1.5); i.part(L(q((12.8, 2.6), (13.4, .6)), 1, .6), c['eye'], .8, base=.7, line=False); i.part(L(q((9.5, 11), (14.4, 8.2)), 1.2, .5), h, 1)
        if e == 'wind': [i.part(E(*q(t)[0], l, 1.9, s * a), h, 1.4, base=b) for t, l, a, b in (((12, 13), 3.6, 25, .55), ((12.4, 9), 4, -12, .75), ((11, 4.6), 4.6, -58, .62))]
    body = P((6, 9), (26, 9), (27, 15), (25, 23), (20.5, 29), (16, 31), (11.5, 29), (7, 23), (5, 15)); i.part(body, c['scale'], 3.4, base=.46)
    for row in range(6):
        y = 13.6 + row * 3.3
        for k in range(-3, 4):
            x = 16 + (k + .5 * (row % 2)) * 5; i.part(P((x - 2.6, y - 2.4), (x + 2.6, y - 2.4), (x + 2.3, y + .5), (x, y + 2.4), (x - 2.3, y + .5)), c['scale'], 1.6, base=.56 - .05 * abs(x - 16) / 4, light=1.2, clip=body & E(16, 16, 10.6, 15))
    i.part(P((8, 6), (24, 6), (27.4, 10), (27.6, 14.5), (21, 16.6), (16, 19.6), (11, 16.6), (4.4, 14.5), (4.6, 10)), c['leather'], 2.6, base=.55, noise=.05); i.part(P((4.4, 13.4), (11, 15.6), (16, 18.4), (21, 15.6), (27.6, 13.4), (27.6, 15.4), (21, 17.7), (16, 20.8), (11, 17.7), (4.4, 15.4)), c['metal'], 1)
    i.part(E(16, 5.8, 8.6) & E(16, 16.8, 8.6), c['metal'], 1.2, base=.6)
    i.part(E(16, 6.6, 7.4) & E(16, 16, 7.4), c['eye'], 1.6, base=.5, line=False); i.part(R(15.1, 8.6, 16.9, 14), DARKLEATHER, 1, base=.05, line=False); i.dots('ffffff', (13, 10))
    if e == 'plant': i.part(E(22.5, 21, 3.3), PINK, 1.6); i.dots('ffe070', (22, 20), (22, 21), (21, 21))
    return i.image(), None


def mimic_icon():
    i = Item(); iron, wood = STEEL, WOOD; i.part(R(3, 17, 29, 30.5), wood, 2, base=.46, tex=lambda X, Y: -.16 * (np.abs((Y - 17) % 4.4 - 4) < .5)); i.part(P((4, 17), (28, 17), (27, 14), (5, 14)), BLOOD, 2, base=.12)
    i.part(P((3, 13), (4, 5.5), (8, 2), (24, 2), (28, 5.5), (29, 13)), wood, 2.4, base=.56); i.part(R(3, 11, 29, 13.6), iron, 1, base=.5); i.part(R(3, 17.4, 29, 19.6), iron, 1, base=.5); i.part(R(3, 28.4, 29, 30.8), iron, 1, base=.4)
    for x in (5, 27): i.part(R(x - 2, 18, x + 2, 30.8), iron, 1.2, base=.48); i.part(P((x - 2, 13), (x - 1.6 + (x < 16), 4), (x + 1.6 - (x > 16), 4), (x + 2, 13)), iron, 1.2, base=.52)
    for x in (6.5, 11.5, 16.5, 21.5, 26): i.part(P((x - 1.9, 13), (x + 1.9, 13), (x, 17.4)), BONE, 1, base=.7); 
    for x in (4.2, 9, 23.6, 28): i.part(P((x - 1.6, 18.4), (x + 1.6, 18.4), (x, 14.6)), BONE, 1, base=.62)
    for x in (11, 21): i.part(E(x, 7.4, 3.5, 2.9), BLOOD, 1, base=.2); i.part(E(x, 7.4, 2.6, 2.2), AMBER, 1.6, base=.78); i.part(R(x - .8, 5.2, x + .9, 9.8), BLACK, 1, base=.05, line=False)
    i.part(L([(17, 16), (17.5, 21), (15.5, 25), (17.5, 28.4)], 2.8, 2), ramp('4a0a20', '94203c', 'cc4a60', 'ff9c9c'), 1.8, base=.6); return i.image(), None


def dwarven_icon():
    i = Item(); i.part(L([(29, 7), (27.5, 31)], 1), WOOD, 1); i.part(L([(22.5, 5), (28.6, 5.4), (31, 11)], 1.3, .7), STEEL, 1.2); i.part(R(4, 1.5, 24, 7.5), CREAM, 3, light=1.2); [i.part(R(x - 1.2, 1, x + 1.2, 8.4), LEATHER, 1) for x in (9, 19)]
    i.part(R(2.5, 7.5, 25.5, 30.5), IRON, 2, base=.26); i.part(R(6, 11, 22, 27), IRON, 1, base=.16)
    i.part(R(6, 11, 22, 27) & ((np.abs(np.sin((XX + YY + 3) * .52)) < .34) | (np.abs(np.sin((XX - YY + 5) * .52)) < .34)), GOLD, .8, base=.44, line=False)
    i.part(R(2.5, 7.5, 25.5, 30.5) & ~R(6, 11, 22, 27), GOLD, 1.4, base=.56)
    for x in (4.4, 23.6):
        for y in (9.4, 19, 28.6): i.part(E(x, y, 1.6), GOLD, 1, base=.8)
    i.part(P((14, 12), (21, 19), (14, 26), (7, 19)), GOLD, 1.3); i.gem(P((14, 14.4), (18.6, 19), (14, 23.6), (9.4, 19)), ramp('08306c', '1068d0', '40b8ff', 'c0f4ff')); return i.image(), None


def basket_icon():
    i = Item()
    for x, y, a in ((6, 9, 60), (11, 6, 80), (22, 6, 105), (27, 10, 130)): i.part(E(x, y, 6, 2.4, a), LEAF, 1.6, base=.55)
    i.part(E(16, 11, 5.4, 4), RED, 2.2); i.dots('ffffff', (14, 9), (18, 10), (16, 8), (13, 11)); i.part(R(14.4, 12, 17.6, 17), CREAM, 1)
    for x, y, c in ((7.5, 6, PINK), (24.5, 5.5, BLUE)):
        for k in range(5): i.part(E(x + 2.7 * math.cos(k * 1.257 - 1.57), y + 2.7 * math.sin(k * 1.257 - 1.57), 1.9), c, 1, base=.64, line=False)
        i.part(E(x, y, 1.4), AMBER, 1, base=.8)
    b = P((3.5, 14), (28.5, 14), (25.5, 30.5), (6.5, 30.5)); i.part(b, WOOD, 2, base=.56, tex=lambda X, Y: np.where((np.floor(X / 3) + np.floor(Y / 3)) % 2 == 0, .16, -.12) - .12 * (np.abs(Y % 3 - 1.5) > 1.1)); i.part(R(2.4, 12.6, 29.6, 16), WOOD, 1.4, base=.72, tex=lambda X, Y: .12 * np.sin((X + Y) * 2)); i.part(R(6, 28.6, 26, 31), WOOD, 1, base=.6)
    i.part(P((10, 15), (22, 15), (16, 24)), WHITE, 1.4, base=.8); [i.dots('d0342c', (x, y)) for x in range(10, 22) for y in range(15, 24) if (x // 2 + y // 2) % 2 and abs(x + .5 - 16) < 6 - (y - 15) * .66]; return i.image(), None


def quiver_icon():
    i = Item(); cols = (RED, WHITE, AMBER)
    for s in (-1, 1):
        q = lambda x, y: (16 + s * x, y)
        for k, (x, top) in enumerate(((7.4, 2.5), (10.2, 1), (13, 3))): i.part(L([q(x, 12), q(x + .6, top)], .6), WOOD, .6, base=.7); i.part(P(q(x - 1.2, top + 1), q(x + 1.8, top + .4), q(x + 1.6, top + 5), q(x - .8, top + 5)), cols[(k + (s > 0)) % 3], 1.2, base=.64)
        i.part(P(q(5.4, 9.5), q(14.4, 8.5), q(10.4, 30), q(4.4, 30.5)), sculpts.FOREST, 2.4, base=.52, noise=.06); i.part(P(q(5, 8.6), q(15, 7.4), q(14.8, 11), q(5.2, 12)), LEATHER, 1.2, base=.62); i.part(P(q(4.2, 28), q(11.2, 27.4), q(10.6, 31), q(4.2, 31)), SILVER, 1.2)
    i.part(P((10, 12), (22, 12), (21.4, 29), (10.6, 29)), LEATHER, 2.4, base=.5); i.part(P((9.4, 10), (22.6, 10), (22.4, 19), (16, 24.6), (9.6, 19)), sculpts.FOREST, 2.4, base=.62); i.part(E(16, 14.4, 6, 6) & P((16, 10.4), (19, 15.5), (16, 21), (13, 15.5)), SILVER, 1.4, base=.66); i.part(R(15.6, 12.6, 16.4, 20), SILVER, 1, base=.2, line=False)
    i.part(R(14.2, 23.6, 17.8, 27), GOLD, 1); return i.image(), None


DRAWN = dict(mimic_pack=mimic_icon, dwarven_pack=dwarven_icon, herbalist_basket=basket_icon, quiver_pack=quiver_icon, satchel=satchel_icon, adventurer_pack=adventurer_icon, explorer_pack=explorer_icon, titan_pack=titan_icon, alchemist_rack=rack_icon, **{'dragon_pack_' + e: (lambda e=e: dragon_icon(e)) for e in sculpts.ELEMENTS})


def pack(name):
    """The two layers of a pack: what stays as it is and what takes the colour of the dye."""
    if name in DRAWN: return DRAWN[name]()
    parts = [p for p in sculpts.build([name])[name] if p['motion'] != 'STRAPS']
    img, dyed, on, depth = render(parts, *VIEWS.get(name, (207, 13)))
    cells = lambda a: a.reshape(N, K, N, K, *a.shape[2:]).swapaxes(1, 2).reshape(N, N, K * K, *a.shape[2:])
    c, d, o, z = cells(img), cells(dyed), cells(on), cells(np.where(on, depth, np.nan))
    a = o.mean(-1) >= .42; tint = (d & o).sum(-1) > o.sum(-1) / 2
    rgb = np.zeros((N, N, 3))
    for i in range(N):
        for j in range(N):
            if not a[i, j]: continue
            m = o[i, j] & (d[i, j] == tint[i, j]); cols = c[i, j][m]
            # the colour that most of them are near, not the mean: small things stay sharp
            dist = np.abs(cols[:, None] - cols[None]).sum(-1); best = (dist < 70).sum(1).argmax(); rgb[i, j] = cols[dist[best] < 70].mean(0)
    # steps in depth get a dark line
    with np.errstate(all='ignore'): zz = np.nan_to_num(np.nanmean(z, -1), nan=99)
    behind = np.zeros((N, N), bool)
    for ax, s in ((0, 1), (0, -1), (1, 1), (1, -1)): behind |= (zz - np.roll(zz, s, ax) > 1.0) & np.roll(a, s, ax) & a
    rgb[behind] *= .74
    # more contrast and warmer lights
    lum = rgb.mean(-1, keepdims=True); rgb = np.clip((rgb - lum) * 1.12 + lum, 0, 255); rgb = np.clip((rgb - 100) * 1.16 + 108, 0, 255)
    item = Item(); item.rgb, item.a = rgb, a
    full = np.asarray(item.image(dark=.22)).copy()
    base, over = full.copy(), np.zeros_like(full)
    if d.any():
        over[tint & a] = full[tint & a]; base[tint & a] = (0, 0, 0, 0)
        # the dye multiplies: light grey is its own colour
        g = np.clip(over[..., :3].mean(-1, keepdims=True) * 1.28, 0, 255); over[..., :3] = np.where(over[..., 3:] > 0, g, 0)
    return Image.fromarray(base), Image.fromarray(over) if over[..., 3].any() else None


# ---- upgrades

def magnet():
    i = Item(); arc = L([(8, 25), (7, 14), (11, 7), (16, 5.5), (21, 7), (25, 14), (24, 25)], 3.6)
    i.part(arc, RED, 2.6, noise=.05); i.part(arc & (YY > 20), SILVER, 2.2); i.part(arc & (abs(YY - 20) < .6), DARKLEATHER, 1)
    for x in (4, 12, 20, 28): i.dots('8fe8ff', (x, 29))
    return i.dots('c8f8ff', (8, 30), (24, 30), (16, 27), (16, 24)).dots('5ab4ff', (4, 27), (28, 27), (15, 25), (17, 25))


def collector():
    i = Item(); i.part(P((4, 15), (28, 15), (25, 29), (7, 29)), LEATHER, 2.4, noise=.06); i.part(R(3, 13, 29, 17), LEATHER, 1.6, base=.62); i.part(P((9, 15), (23, 15), (16, 22)), DARKLEATHER, 1.2)
    i.part(E(16, 21, 2.2), GOLD, 1.2)
    i.part(R(14, 2, 18, 8) | P((9.5, 7.5), (22.5, 7.5), (16, 13.5)), GREEN, 1.6, light=1.1)
    return i.dots('ffffff', (6, 5), (25, 3)).dots('b0ffc8', (6, 4), (6, 6), (5, 5), (7, 5), (25, 2), (25, 4))


def feeder():
    i = Item(); i.part(E(16, 21, 11, 9.5), LEATHER, 3.4, noise=.08); i.part(P((9, 14), (23, 14), (20, 9), (12, 9)), LEATHER, 2)
    i.part(L([(9.5, 13.5), (16, 15), (22.5, 13.5)], 1.2), ROPE_, 1); i.part(L([(20, 14), (24, 17), (23, 20)], .8), ROPE_, .8)
    # a leg of meat and an apple look out
    i.part(E(12, 6.5, 4.2, 3.6, -30), ramp('4a1408', '8c3414', 'c8662c', 'f0a058', 'ffdca0'), 2); i.part(L([(15, 4), (18, 1.8)], 1.1), BONE, 1); i.part(E(20.5, 8, 3.5), RED, 2); i.part(L([(20.5, 5), (21.5, 3)], .6), WOOD, .6); i.dots('ffd0c0', (19, 7))
    return i.part(star(16, 22.5, 4.4), GOLD, 1.4, light=.8)


ROPE_ = ramp('4a3416', '86622c', 'be9650', 'e4c486', 'fdf0c8')


def potion_belt():
    i = Item(); i.part(L([(1.5, 11), (16, 15), (30.5, 11)], 3), LEATHER, 2, noise=.05)
    for x, y, c in ((7, 19, RED), (16, 21.5, BLUE), (25, 19, GREEN)):
        i.part(R(x - 1.3, y - 8, x + 1.3, y - 3), WHITE, 1); i.part(R(x - 1.6, y - 10, x + 1.6, y - 7.4), WOOD, 1); i.part(E(x, y + 1.5, 4.1, 4.8), c, 2, light=1.2); i.dots('ffffff', (x - 2, y)).dots('ffffff', (x - 2, y + 1)); i.part(R(x - 3.6, y - 4.4, x + 3.6, y - 2.6), DARKLEATHER, 1)
    return i


def torch_keeper():
    i = Item()
    for x, y in ((9, 6.5), (23, 6.5), (16, 4)):
        i.part(L([(x, y + 4), (16 + (x - 16) * .45, 29)], 1.6), WOOD, 1.4); i.part(R(x - 2, y + 2, x + 2, y + 5), BLACK, 1)
        i.part(P((x - 3, y + 3), (x - 2.4, y - .5), (x, y - 4), (x + 2.2, y - .5), (x + 3, y + 3)) | E(x, y + 2, 3, 2.4), FIRE, 2.2, light=.6, base=.62); i.dots('fff8d0', (x - .5, y + 1), (x - .5, y + 2))
    i.part(P((8, 17), (24, 17), (22, 30), (10, 30)), LEATHER, 2.2, noise=.06); i.part(R(7, 16, 25, 19.5), LEATHER, 1.4, base=.64); i.part(R(8.5, 24, 23.5, 26), DARKLEATHER, 1); return i.part(R(14, 23, 18, 27), GOLD, 1)


def workbench():
    i = Item(); i.part(P((2, 12), (16, 5), (30, 12), (16, 19)), WOOD, 1.6, base=.68)
    for k in (1, 2): i.part(L([(2 + 14 * k / 3, 12 + 7 * k / 3), (16 + 14 * k / 3, 5 + 7 * k / 3)], .45, curved=False), WOOD, .5, base=.2, line=False); i.part(L([(16 - 14 * k / 3, 5 + 7 * k / 3), (30 - 14 * k / 3, 12 + 7 * k / 3)], .45, curved=False), WOOD, .5, base=.2, line=False)
    i.part(P((2, 12), (16, 19), (16, 23), (2, 16)), WOOD, 1.2, base=.42); i.part(P((30, 12), (16, 19), (16, 23), (30, 16)), WOOD, 1.2, base=.3)
    for a, b in (((4, 16.5), (10, 29)), ((28, 16.5), (22, 29)), ((16, 22), (16, 30))): i.part(L([a, b], 1.2), WOOD, 1.1, base=.42)
    i.part(L([(22, 3), (14, 12)], 1), LEATHER, 1); return i.part(P((18, 1), (25, 3.4), (24, 7), (17.5, 4.6)), STEEL, 1.4)


def fire_lining():
    i = Item(); i.part(P((6, 3), (26, 3), (28, 27), (22, 25), (16, 29), (10, 25), (4, 27)), ramp('2a0c10', '5a1a1c', '94322a', 'cc5c40', 'ffa880'), 2.4, noise=.1)
    i.part(R(5, 2, 27, 6), OLDGOLD, 1.4)
    for x in range(8, 26, 4): i.dots('ffcf80', (x, 9), (x + 1, 9))
    i.part(P((10, 21), (10, 16), (13, 12), (14, 15), (17, 8.5), (20, 14), (22, 17), (21, 22), (16, 24)), FIRE, 2.6, base=.6); return i.part(P((13.5, 21), (14, 18), (16.5, 14.5), (18.5, 18.5), (18, 22), (16, 23)), AMBER, 1.4, base=.85, line=False)


def soul_charm():
    i = Item(); i.part(ring(16, 6, 4, 1.4), OLDGOLD, 1); i.part(P((16, 8), (27, 15), (24, 27), (16, 31), (8, 27), (5, 15)), OLDGOLD, 2)
    i.gem(P((16, 11), (24, 16.5), (21.5, 25), (16, 28), (10.5, 25), (8, 16.5)), ramp('04283c', '0a5c78', '18a8b4', '70f0e0', 'f0fffa'))
    # a soul in the stone
    i.part(P((12.4, 25), (12.4, 18), (16, 14.4), (19.6, 18), (19.6, 25), (17.8, 23.4), (16, 25.4), (14.2, 23.4)), ramp('60d8d8', 'c0fff8', 'ffffff'), 1.6, base=.8, line=False)
    return i.dots('04283c', (14, 18), (14, 19), (17, 18), (17, 19)).dots('ffffff', (11, 15), (12, 14))


UPGRADES = dict(magnet=magnet, collector=collector, feeder=feeder, potion_belt=potion_belt, torch_keeper=torch_keeper, workbench=workbench, fire_lining=fire_lining, soul_charm=soul_charm)


def tint(im, color):
    a = np.asarray(im).astype(float).copy(); a[..., :3] *= np.array(color) / 255; return Image.fromarray(a.astype(np.uint8))


if __name__ == '__main__':
    import sys
    from worn_sheet import ACCENT
    s = 128; out = Image.new('RGB', (9 * s, 3 * s), (139, 139, 139)); k = 0
    for n in sculpts.ALL:
        b, o = pack(n)
        if o: o = tint(o, ACCENT[n]); b.paste(o, (0, 0), o)
        b = b.resize((s, s), 0); out.paste(b, (k % 9 * s, k // 9 * s), b); k += 1
    for n, f in UPGRADES.items(): b = f().image().resize((s, s), 0); out.paste(b, (k % 9 * s, k // 9 * s), b); k += 1
    out.save(sys.argv[1])
