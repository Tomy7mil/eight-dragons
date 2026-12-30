"""Weapon silhouettes for the 32x32 item icons.

Most weapons lie on the diagonal, so they are drawn in weapon space: (s, d), where s runs along the weapon from the
bottom-left corner (0) to the top-right corner (31) and d is the sideways offset (positive = up/left, the lit side).
A shape is a list of (part, polygon) in drawing order; parts: grip, shaft, metal, blade, guard, gem, string, arrow.
"""
import math

N = 32


def sd(s, d):
    """weapon space -> image space (pixels, y down)"""
    return (s - d + 0.5, 31.5 - s - d)


def P(part, pts):
    return (part, [sd(*p) for p in pts])


def XY(part, pts):
    return (part, pts)


def bar(part, s0, s1, w, w1=None):
    w1 = w if w1 is None else w1
    return P(part, [(s0, w), (s1, w1), (s1, -w1), (s0, -w)])


def disc(part, s, d, r, n=20, rs=None):
    rs = rs or r
    return P(part, [(s + rs * math.cos(2 * math.pi * i / n), d + r * math.sin(2 * math.pi * i / n)) for i in range(n)])


def sym(part, half):
    """polygon symmetric around the weapon axis from its left half [(s, d>=0), ...]"""
    return P(part, half + [(s, -d) for s, d in reversed(half)])


def curve(part, f, w, s0, s1, tip=None, n=16):
    """blade following centre line d=f(s) with half width w(s)"""
    ss = [s0 + (s1 - s0) * i / n for i in range(n + 1)]
    pts = [(s, f(s) + w(s)) for s in ss]
    if tip: pts.append(tip)
    return P(part, pts + [(s, f(s) - w(s)) for s in reversed(ss)])


def arc(part, cs, cd, r, a0, a1, w, n=14):
    """ring segment in weapon space, angles in degrees (0 = towards the tip, 90 = left)"""
    a = [math.radians(a0 + (a1 - a0) * i / n) for i in range(n + 1)]
    return P(part, [(cs + (r + w) * math.cos(t), cd + (r + w) * math.sin(t)) for t in a]
             + [(cs + (r - w) * math.cos(t), cd + (r - w) * math.sin(t)) for t in reversed(a)])


def mirror(items):
    return items


def crescent(part, s, side, reach, half):
    """bearded axe blade: s centre, side +1 left / -1 right, wide curved edge and a solid neck"""
    k = side
    return P(part, [(s - 1.9, k * 0.6), (s - 2.3, k * reach * 0.42), (s - half * 0.8, k * reach * 0.66), (s - half, k * reach * 0.84), (s - half * 0.55, k * reach * 0.99),
                    (s, k * reach * 1.04), (s + half * 0.55, k * reach * 0.99), (s + half, k * reach * 0.84), (s + half * 0.8, k * reach * 0.62), (s + 2.3, k * reach * 0.42), (s + 1.9, k * 0.6)])


def dagger():
    return [bar('grip', 5, 10.4, 0.95), disc('metal', 5, 0, 1.3), sym('blade', [(11, 1.5), (18, 1.55), (23, 1.2), (27.6, 0)]),
            P('guard', [(10.2, 0), (9.4, 3.6), (10.6, 3.8), (11.8, 1.2), (11.8, -1.2), (10.6, -3.8), (9.4, -3.6)]), disc('gem', 10.8, 0, 0.8)]


def parrying_dagger():
    return [bar('grip', 4, 9.4, 0.9), disc('metal', 4, 0, 1.3), sym('blade', [(10, 1.05), (22, 0.95), (28.4, 0)]),
            P('guard', [(9.2, 0), (9.2, 3.2), (10.8, 4.8), (16.4, 4.6), (12, 3.2), (11, 1.1), (11, -1.1), (12, -3.2), (16.4, -4.6), (10.8, -4.8), (9.2, -3.2)]), disc('gem', 10.1, 0, 0.8)]


def longsword():
    return [bar('grip', 1.6, 7.0, 0.85), disc('metal', 1.4, 0, 1.25), sym('blade', [(7.6, 1.3), (26, 1.1), (31.2, 0)]),
            P('guard', [(6.8, 0), (7.0, 4.4), (6.2, 5.4), (7.4, 5.6), (8.4, 4.2), (8.5, 0.8), (8.5, -0.8), (8.4, -4.2), (7.4, -5.6), (6.2, -5.4), (7.0, -4.4)]), disc('gem', 7.6, 0, 0.8)]


def sword():
    return [bar('grip', 2.0, 6.8, 0.9), disc('metal', 1.8, 0, 1.3), sym('blade', [(7.6, 1.5), (24, 1.45), (27, 1.1), (31, 0)]),
            P('guard', [(6.6, 0), (6.6, 2.4), (8.2, 4.8), (9.8, 4.5), (8.9, 1.5), (8.9, -1.5), (9.8, -4.5), (8.2, -4.8), (6.6, -2.4)]), disc('gem', 7.7, 0, 0.9)]


def katana():
    f = lambda s: 2.0 * math.sin(math.pi * (s - 7) / 26) - 0.5
    g = lambda s: -0.5 * math.sin(math.pi * (s + 1) / 12)
    return [curve('grip', g, lambda s: 0.85, 0.8, 7.8), curve('blade', f, lambda s: 0.95, 8.4, 28.6, tip=(31.2, f(30.4) + 0.4)), P('guard', [(7.6, 2.2), (8.8, 2.2), (8.8, -2.2), (7.6, -2.2)])]


def saber():
    f = lambda s: 3.4 * math.sin(math.pi * (s - 7) / 27) - 0.8
    return [bar('grip', 1.8, 7.4, 0.85), curve('blade', f, lambda s: 1.05 + 0.35 * max(0, min(1, (s - 15) / 9)), 8, 28.2, tip=(31, 0.6)),
            arc('guard', 4.6, -0.3, 3.3, -168, -8, 0.6), P('guard', [(7, 3.4), (8.4, 3.2), (8.4, -3.4), (7, -3.4)]), disc('metal', 1.6, 0, 1.2)]


def rapier():
    return [bar('grip', 1.4, 5.6, 0.8), disc('metal', 1.2, 0, 1.1), sym('blade', [(6, 0.75), (24, 0.62), (31.4, 0.3)]),
            arc('guard', 4.4, 0, 3.0, 25, 150, 0.5), arc('guard', 4.4, 0, 3.0, -150, -25, 0.5),
            P('guard', [(5.8, 4.8), (6.8, 4.8), (7.4, 1.1), (7.4, -1.1), (6.8, -4.8), (5.8, -4.8), (6, 0)])]


def greatsword():
    return [bar('grip', 1.4, 7.8, 0.9), disc('metal', 1.3, 0, 1.25), sym('blade', [(8.4, 1.4), (11, 1.4), (11.6, 3.2), (12.8, 1.9), (26, 1.75), (31.2, 0)]),
            P('guard', [(7.4, 0), (7.6, 4.6), (6.4, 6.6), (7.8, 7.0), (9.2, 5.0), (9.4, 1), (9.4, -1), (9.2, -5.0), (7.8, -7.0), (6.4, -6.6), (7.6, -4.6)]), disc('gem', 8.4, 0, 0.95)]


def battle_hammer():
    out = [bar('shaft', 1.6, 24.4, 1.3), bar('grip', 2.6, 9, 1.35), disc('metal', 1.9, 0, 1.6), P('blade', [(16.2, 5.6), (23.8, 5.6), (23.8, -5.6), (16.2, -5.6)])]
    for k in (1, -1): out.append(P('metal', [(15.4, k * 5.0), (15.4, k * 7.4), (16.2, k * 8.2), (22.4, k * 8.2), (23.8, k * 7.2), (24.6, k * 5.0)]))
    return out + [P('guard', [(15.8, 1.7), (25.2, 1.7), (25.2, -1.7), (15.8, -1.7)]), disc('gem', 20, 0, 1.5)]


def warhammer():
    return [bar('shaft', 1.6, 25, 1.25), bar('grip', 2.6, 9, 1.3), disc('metal', 1.9, 0, 1.6),
            P('blade', [(18.8, 1), (19.4, 4.0), (18.0, 4.4), (18.0, 7.8), (24.0, 7.2), (24.6, 4.2), (23.4, 3.8), (23.8, 1)]),
            P('blade', [(19.2, -1), (23.6, -1), (22.6, -4.4), (18.4, -8.8), (19.8, -4.2)]),
            sym('blade', [(24, 1.5), (26, 1.7), (30.4, 0)]), P('metal', [(18.4, 1.7), (24.6, 1.7), (24.6, -1.7), (18.4, -1.7)]), disc('gem', 21.4, 0, 1.1)]


def spear():
    return [bar('shaft', 0.9, 22, 1.0), disc('metal', 1.1, 0, 1.1), bar('grip', 8, 13, 1.1),
            sym('blade', [(19.6, 1.2), (21.6, 3.3), (24.4, 2.7), (31.2, 0)]), bar('metal', 17.4, 20.4, 1.5), P('guard', [(17.6, 0), (19.4, 4.4), (20.4, 4.0), (19.2, 0), (20.4, -4.0), (19.4, -4.4)])]


def halberd():
    return [bar('shaft', 0.9, 23, 1.0), disc('metal', 1.1, 0, 1.1), bar('grip', 6, 11, 1.1), crescent('blade', 18.6, 1, 8.4, 5.2), P('blade', [(17.4, -1), (20.8, -1), (20, -3.8), (15.6, -8.2), (17, -3.6)]),
            sym('blade', [(21.6, 1.5), (23.6, 1.9), (31, 0)]), bar('metal', 15.6, 22, 1.5), disc('gem', 18.8, 0, 1.0)]


def pike():
    return [bar('shaft', 0.9, 24, 0.95), disc('metal', 1.1, 0, 1.1), bar('grip', 7, 12, 1.05), bar('metal', 18.6, 24, 1.25),
            sym('blade', [(22.8, 1.2), (24.2, 2.2), (26.2, 1.9), (31.2, 0)])]


def lance():
    return [bar('grip', 2.4, 8, 1.2), disc('metal', 2.2, 0, 1.6), sym('blade', [(10, 2.5), (20, 1.7), (31.2, 0)]),
            P('guard', [(7.4, 5.4), (9.0, 5.2), (12.4, 2.2), (12.4, -2.2), (9.0, -5.2), (7.4, -5.4)]), P('metal', [(16, 2.2), (17.2, 2.1), (17.2, -2.1), (16, -2.2)])]


def throwing_knife():
    return [arc('metal', 4.8, 0, 1.5, 0, 360, 0.6, 20), bar('grip', 6.2, 11, 0.9), sym('blade', [(10.8, 1.0), (13.4, 1.8), (20, 1.5), (28, 0)]), bar('guard', 10.4, 11.4, 1.6)]


def tomahawk():
    return [bar('shaft', 3, 24.4, 1.2), bar('grip', 4, 10, 1.3), crescent('blade', 19, 1, 7.6, 4.2), P('blade', [(17.8, -1), (20.6, -1), (20.4, -3), (17.6, -7.4), (18.2, -3)]),
            bar('metal', 16.8, 21.4, 1.6), disc('gem', 19.2, 0, 0.9)]


def javelin():
    return [bar('shaft', 1.4, 24, 0.95), P('guard', [(3.4, 0), (0.9, 2.8), (3.4, 3.2), (7.4, 0.9), (7.4, -0.9), (3.4, -3.2), (0.9, -2.8)]), bar('grip', 11, 16, 1.1),
            sym('blade', [(23, 1.0), (21.2, 3.2), (24.4, 2.8), (31.2, 0)]), bar('metal', 20.8, 23.2, 1.3)]


def boomerang():
    return [XY('blade', [(5.5, 30), (3.0, 22), (2.6, 11), (4.6, 5.2), (10, 2.6), (21, 2.8), (30, 5.4), (29.4, 7.6), (20, 8.0), (11.4, 8.4), (8.4, 11.4), (8.2, 20), (7.8, 29.4)]),
            XY('grip', [(2.6, 11.6), (2.6, 14.2), (8.6, 14.2), (8.6, 11.6)]), XY('grip', [(11.6, 2.4), (14.2, 2.4), (14.2, 8.6), (11.6, 8.6)]),
            XY('gem', [(5.2, 7), (7, 5.2), (8.6, 7), (7, 8.8)])]


def battleaxe():
    return [bar('shaft', 1.6, 26, 1.25), bar('grip', 2.6, 9, 1.3), disc('metal', 1.9, 0, 1.6), crescent('blade', 18.6, 1, 9.4, 6.0), crescent('blade', 18.6, -1, 9.4, 6.0),
            sym('blade', [(23.4, 1.4), (25, 1.6), (29.6, 0)]), bar('metal', 15.6, 22.4, 1.8), disc('gem', 18.8, 0, 1.4)]


def flanged_mace():
    out = [bar('shaft', 1.6, 18, 1.2), bar('grip', 2.6, 9, 1.3), disc('metal', 1.9, 0, 1.6), disc('metal', 21, 0, 2.6, rs=4.6)]
    for k in (1, -1):
        out.append(P('blade', [(16.6, k * 1.6), (18.6, k * 3.2), (19.6, k * 6.6), (22.6, k * 6.6), (24.6, k * 3.4), (26, k * 1.6), (21, k * 2.7)]))
    return out + [sym('blade', [(16.6, 0.8), (21, 1.2), (26, 0.9), (30.2, 0)]), bar('guard', 14.6, 16.6, 2.1)]


def glaive():
    f = lambda s: 2.0 * math.sin(math.pi * (s - 15) / 19)
    return [bar('shaft', 0.9, 18, 1.0), disc('metal', 1.1, 0, 1.1), bar('grip', 7, 12, 1.1), curve('blade', f, lambda s: 1.6 + 1.5 * math.sin(math.pi * min(1, (s - 16) / 14)), 17, 28.4, tip=(31, -0.2)),
            P('blade', [(18.6, -1), (22.4, -1.6), (18.4, -6.2), (17.8, -4)]), bar('metal', 14.6, 18, 1.6), P('guard', [(16.6, 3.4), (18.2, 3.0), (18.2, -3.0), (16.6, -3.4)])]


def quarterstaff():
    return [bar('shaft', 4, 27, 1.1), bar('grip', 11.4, 19.6, 1.2), sym('blade', [(0.4, 0), (2.4, 2.0), (6, 1.8), (7.6, 1.2)]), sym('blade', [(23.4, 1.2), (25, 1.8), (28.6, 2.0), (30.6, 0)]),
            bar('guard', 7.2, 8.8, 2.2), bar('guard', 22.2, 23.8, 2.2)]


def scythe():
    return [bar('shaft', 0.9, 27.4, 1.05), disc('metal', 1.1, 0, 1.1), bar('grip', 5, 10, 1.15), P('grip', [(14, -0.5), (15.4, -0.5), (14.4, -4), (13, -4)]),
            XY('blade', [(29.6, 6.6), (27.4, 2.4), (21, 0.8), (12.5, 1.4), (5.6, 5.2), (1.4, 12.6), (6.8, 8.6), (13, 6.6), (20, 6.8), (25.2, 9.4)]),
            bar('metal', 23.2, 26.6, 1.7), disc('gem', 25, 0, 0.9)]


def club():
    return [bar('grip', 2.4, 10, 1.4), disc('metal', 2.4, 0, 1.7), sym('blade', [(9.6, 1.5), (17, 2.8), (24, 4.2), (28, 3.4), (29.4, 0)]), bar('metal', 17.4, 18.8, 3.2), bar('metal', 23, 24.4, 4.4)]


def axe():
    return [bar('shaft', 2, 24.6, 1.25), bar('grip', 3, 9, 1.3), disc('metal', 2, 0, 1.5), crescent('blade', 18.8, 1, 8.8, 5.6), P('blade', [(17, -1), (20.6, -1), (21.2, -3.6), (16.4, -3.6)]),
            bar('metal', 16.2, 21.4, 1.8), disc('gem', 18.8, 0, 1.1)]


def pickaxe():
    return [bar('shaft', 2, 24.6, 1.25), bar('grip', 3, 9, 1.3), disc('metal', 2, 0, 1.5),
            XY('blade', [(5.0, 4.4), (12, 1.8), (20, 2.6), (25.8, 6.2), (29.4, 12), (30.2, 20), (27.6, 27), (26.6, 20), (24.4, 13.4), (18.6, 7.6), (12, 5.4)]),
            bar('metal', 22.4, 26.8, 1.9), disc('gem', 24.6, 0, 1.0)]


def shovel():
    return [bar('shaft', 2, 20, 1.2), bar('grip', 3, 9, 1.3), disc('metal', 2, 0, 1.7), sym('blade', [(18.4, 2.0), (19.6, 4.2), (25, 4.4), (28, 2.8), (30.2, 0)]), bar('metal', 16.4, 20.4, 1.6)]


def hoe():
    return [bar('shaft', 2, 26, 1.2), bar('grip', 3, 9, 1.3), disc('metal', 2, 0, 1.5),
            XY('blade', [(26.8, 4.0), (22, 1.8), (13, 2.2), (6.6, 6.6), (8.6, 9.2), (14, 6.8), (21, 7.0), (25, 8.6)]), bar('metal', 23, 26.6, 1.8)]


def _bow(pull, arrow, thick=1.75, recurve=True):
    """limbs bulge to the upper left; the string runs between the tips and bends to the lower right when drawn"""
    bend = pull * 1.4
    tips = [(3.2 + bend * .6, 28.2 + bend * .3), (28.2 + bend * .3, 3.2 + bend * .6)]
    out = []
    # limb as a polyline with thickness, in (t, bulge) space
    n = 22; mid = []
    for i in range(n + 1):
        t = i / n
        x = tips[0][0] + (tips[1][0] - tips[0][0]) * t; y = tips[0][1] + (tips[1][1] - tips[0][1]) * t
        b = (math.sin(math.pi * t) ** 0.8) * (9.4 + pull * 0.35)
        if recurve: b -= 1.7 * math.exp(-((t - 0.0) / 0.07) ** 2) + 1.7 * math.exp(-((t - 1) / 0.07) ** 2)
        mid.append((x - b * 0.7071, y - b * 0.7071, thick * (0.55 + 0.55 * math.sin(math.pi * t) ** 0.6)))
    a, b = [], []
    for i, (x, y, w) in enumerate(mid):
        x0, y0, _ = mid[max(0, i - 1)]; x1, y1, _ = mid[min(n, i + 1)]
        l = math.hypot(x1 - x0, y1 - y0) or 1; nx, ny = -(y1 - y0) / l, (x1 - x0) / l
        a.append((x + nx * w, y + ny * w)); b.append((x - nx * w, y - ny * w))
    nock = ((mid[0][0] + mid[-1][0]) / 2 + pull * 2.1, (mid[0][1] + mid[-1][1]) / 2 + pull * 2.1)
    for t in (mid[0], mid[-1]):
        l = math.hypot(nock[0] - t[0], nock[1] - t[1]); nx, ny = -(nock[1] - t[1]) / l * .55, (nock[0] - t[0]) / l * .55
        out.append(XY('string', [(t[0] + nx, t[1] + ny), (nock[0] + nx, nock[1] + ny), (nock[0] - nx, nock[1] - ny), (t[0] - nx, t[1] - ny)]))
    out.append(XY('blade', a + b[::-1]))
    c = mid[n // 2]
    g0, g1 = mid[n // 2 - 3], mid[n // 2 + 3]
    out.append(XY('grip', [(g0[0] - 1.5, g0[1] - 1.5), (g1[0] - 1.5, g1[1] - 1.5), (g1[0] + 1.6, g1[1] + 1.6), (g0[0] + 1.6, g0[1] + 1.6)]))
    if arrow:
        q = (1.2 + pull * 1.9, 1.2 + pull * 1.9)
        out.insert(2, XY('arrow', [(nock[0] + .6, nock[1] - .6), (q[0] + .6, q[1] - .6), (q[0] - .6, q[1] + .6), (nock[0] - .6, nock[1] + .6)]))
        out.append(XY('blade', [(q[0] - 1.4, q[1] - 1.4), (q[0] + 3.6, q[1] + .2), (q[0] + 2.0, q[1] + 2.0), (q[0] + .2, q[1] + 3.6)]))
    return out


def longbow_standby(): return _bow(0, False)
def longbow_pulling_0(): return _bow(1.0, True)
def longbow_pulling_1(): return _bow(2.1, True)
def longbow_pulling_2(): return _bow(3.2, True)


def _crossbow(pull, bolt):
    """stock from the lower right to the upper left, limbs across its front"""
    def M(part, pts):  # crossbow space: a = towards the front (upper left), c = sideways (towards the upper right)
        return XY(part, [(29.5 - a * .7071 + c * .7071, 29.5 - a * .7071 - c * .7071) for a, c in pts])
    tip = 13.6 - pull * 1.1; back = 26.2 - pull * 1.5
    n = 12; f, b = [], []
    for i in range(n + 1):
        t = -1 + 2 * i / n
        a = 33.4 - (33.4 - back) * abs(t) ** 1.7; w = 1.9 - 1.0 * abs(t)
        f.append((a + w, t * tip)); b.append((a - w, t * tip))
    nock = 26.6 - pull * 3.0 if pull or bolt else back - .6
    out = [M('shaft', [(1.4, -2.2), (1.4, 1.2), (8, 1.6), (14, 1.9), (36.4, 1.9), (36.4, -1.9), (14, -1.9), (9, -2.6)]),
           M('grip', [(9, -1.6), (13, -1.6), (10, -6.2), (7, -5.4)])]
    for k in (1, -1):
        out.append(M('string', [(back, k * tip), (nock, 0), (nock - 1.1, 0), (back - 1.1, k * tip)]))
    out += [M('blade', f + b[::-1]), M('metal', [(30.4, 2.5), (36.8, 2.5), (36.8, -2.5), (30.4, -2.5)]), M('metal', [(14.6, 2.3), (17, 2.3), (17, -2.3), (14.6, -2.3)]),
            M('gem', [(32, 1.2), (34.4, 1.2), (34.4, -1.2), (32, -1.2)])]
    if bolt:
        out += [M('arrow', [(nock, .75), (38, .75), (38, -.75), (nock, -.75)]), M('blade', [(36.6, 1.9), (41, 0), (36.6, -1.9)])]
    return out


def heavy_crossbow_standby(): return _crossbow(0, False)
def heavy_crossbow_pulling_0(): return _crossbow(1.0, False)
def heavy_crossbow_pulling_1(): return _crossbow(1.9, False)
def heavy_crossbow_pulling_2(): return _crossbow(2.8, False)
def heavy_crossbow_loaded(): return _crossbow(2.8, True)


TYPES = ('dagger parrying_dagger longsword katana saber rapier greatsword battle_hammer warhammer spear halberd pike lance '
         'longbow_standby longbow_pulling_0 longbow_pulling_1 longbow_pulling_2 heavy_crossbow_standby heavy_crossbow_pulling_0 '
         'heavy_crossbow_pulling_1 heavy_crossbow_pulling_2 heavy_crossbow_loaded throwing_knife tomahawk javelin boomerang '
         'battleaxe flanged_mace glaive quarterstaff scythe').split()
TOOLS = 'sword axe pickaxe shovel hoe'.split()


def get(name):
    return globals()[name]()
