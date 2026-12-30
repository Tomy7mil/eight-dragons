"""Two that are like nobody else: the armadillo and the sniffer, with their young."""
from wild import *
from wild_cow import INNER, low, F
R = ramp; BLACK = flat('0c0a0c')

PLATE = R('2e1a16 5c382e 8e5e4c b88470 dcb09a f4d8c6'); PINKS = R('6a3a3a a06058 d08c80 f0b8a8 fcdcd0'); CLAW = solid(R('4a3c30 8a7660 ccb898 f0e4cc'), base=0.6)


def tiles(f):
    """the shield of an armadillo: rows of small plates"""
    x = f.X if abs(f.n[0]) < 0.6 else f.Z; y = f.Z if abs(f.n[1]) > 0.6 else f.Y; w, h = 1.6, 1.25; row = np.floor(y / h); d = np.maximum(np.abs(((x + (row % 2) * w / 2) % w) - w / 2) / w, np.abs((y % h) - h / 2) / h) * 2; return d - 0.74


def armadillo(r, s):
    """a small knight: a shield in front, one behind, and rings between them. All that vanishes when it rolls up hangs from one bone without turns of its own"""
    r.apart['cube'] = 'instead'
    S_ = lambda n=0: coat(PLATE, (tiles, PLATE, -0.1), seed=3 + n, jag=0, base=0.6, soft=0.04); B = lambda n=0: coat(PLATE, (lambda f: 0.16 - np.abs(((f.X if abs(f.n[0]) < 0.6 else f.Y) % 1.5) - 0.75), PLATE, -0.14), seed=13 + n, jag=0, base=0.66, soft=0.04); K = lambda n=0: coat(PINKS, seed=23 + n); dark = coat(PLATE, seed=9, base=0.22); b, h = 'body', 'head'
    for z, w, y0, H, mat in ((-4.6, 7.6, 1.9, 7.4, S_()), (-3.2, 8.7, 1.6, 8.6, S_(1)), (3.6, 8.7, 1.6, 8.6, S_(2)), (5.2, 7.2, 1.9, 7.0, S_(3))): r.c(b, mat, (0, y0 + H / 2, z), (w, H, 2.2)); r.c(b, mat, (0, y0 + H / 2 + 0.7, z), (w * 0.72, H, 2.0))
    r.c(b, dark, (0, 5.9, 0.2), (7.6, 7.8, 5.4))
    for i, z in enumerate((-1.5, -0.1, 1.3, 2.5)): r.c(b, B(i), (0, 5.8 + 0.12 * (i in (1, 2)), z), (9.0, 8.2, 1.0)); r.c(b, B(i), (0, 6.6 + 0.12 * (i in (1, 2)), z), (6.4, 8.4, 0.98))
    r.c(b, K(), (0, 1.9, 0.2), (6.0, 0.9, 9.6))
    r.c(h, K(1), (0, 5.2, -7.2), (2.9, 3.0, 2.8)); r.c(h, S_(4), (0, 6.6, -7.2), (2.4, 0.7, 2.8)); n = r.tilt(h, K(2), (0, 4.9, -8.2), (30, 0, 0), (-0.85, -0.95, -2.8), (1.7, 1.8, 3.2)); r.c(n, S_(5), (0, 5.7, -9.4), (1.2, 0.4, 2.6)); r.c(n, solid(R('3a1c1c 6e3a38 a05c58 cc8a84'), base=0.6), (0, 4.95, -11.1), (1.1, 1.0, 0.5)); r.c(n, BLACK, (0, 4.25, -9.8), (1.3, 0.15, 1.8))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 1.42, 5.5, -7.9), (0.95, 0.95), iris('0a0606 1c1210 3a2622 7a5a4c', side=q, pupil='big'), K(3), q, way='x', deep=0.3, brow=0.2, lid=0.08); e = r.bone(f'ear{q}', f'{side}_ear', (q * 1.0, 6.7, -6.6), (-8, q * -16, q * 12)); r.c(e, K(4), (q * 1.1, 7.7, -6.6), (1.1, 1.8, 0.7)); r.c(e, K(5), (q * 1.1, 9.0, -6.6), (1.35, 1.4, 0.6)); r.c(e, K(6), (q * 1.1, 9.9, -6.6), (0.8, 0.6, 0.5)); r.c(e, solid(INNER, base=0.5), (q * 1.1, 8.5, -6.96), (0.75, 2.2, 0.12))
        for g, z in ((f'{side}_front_leg', -4.0), (f'{side}_hind_leg', 4.0)): x = q * 2.1; r.c(g, K(7), (x, 1.9, z), (2.0, 2.4, 2.2)); r.c(g, S_(6), (x, 2.4, z - 0.1), (2.3, 1.1, 2.3)); [r.c(g, CLAW, (x + i * 0.6, 0.4, z - 1.2), (0.45, 0.8, 1.3)) for i in (-1, 0, 1)]
    t = 'tail'; [r.c(t, B(5 + i), (0, 5.2 - 1.3 * i, 5.6), (1.7 - 0.3 * i, 1.5, 1.7 - 0.3 * i)) for i in range(5)]
    ball(r, B, S_, dark, (0, 5.0, -1.0), 1.0); r.c('cube', K(8), (0, 3.6, -5.95), (2.2, 3.2, 0.5)); r.c('cube', S_(7), (0, 5.8, -5.95), (2.8, 1.8, 0.7))


def ball(r, B, S_, dark, at, k):
    x, y, z = at; c = 'cube'; r.c(c, dark, at, (6.6 * k, 6.6 * k, 8.0 * k)); r.c(c, dark, at, (8.6 * k, 6.2 * k, 6.4 * k)); r.c(c, dark, at, (6.2 * k, 8.6 * k, 6.4 * k))
    for i, dz in enumerate((-3.4, -1.7, 0, 1.7, 3.4)): e = 1 - 0.028 * dz * dz; m = S_(20 + i) if abs(dz) > 3 else B(20 + i); r.c(c, m, (x, y, z + dz * k), (9.6 * e * k, 7.4 * e * k, 1.35 * k)); r.c(c, m, (x, y, z + dz * k), (7.4 * e * k, 9.7 * e * k, 1.33 * k))
    r.c(c, S_(30), (x, y, z), (6.6 * k, 6.6 * k, 9.7 * k))


def pup(r, s):
    r.apart['cube'] = 'instead'
    S_ = lambda n=0: coat(PLATE, (tiles, PLATE, -0.09), seed=3 + n, jag=0, base=0.66, soft=0.04); B = lambda n=0: coat(PLATE, seed=13 + n, base=0.7, soft=0.04); K = lambda n=0: coat(PINKS, seed=23 + n); dark = coat(PLATE, seed=9, base=0.25); b, h = 'body', 'head'
    for z, w, H, m in ((-2.4, 5.0, 4.2, S_()), (3.4, 5.0, 4.2, S_(1))): r.c(b, m, (0, 4.0, z), (w, H, 1.8)); r.c(b, m, (0, 4.4, z), (w * 0.72, H, 1.6))
    r.c(b, dark, (0, 4.0, 0.5), (4.6, 4.0, 4.4)); [(r.c(b, B(i), (0, 4.0, z), (5.5, 4.4, 0.95)), r.c(b, B(i), (0, 4.4, z), (4.0, 4.5, 0.93))) for i, z in enumerate((-0.9, 0.5, 1.9))]; r.c(b, K(), (0, 1.9, 0.5), (3.8, 0.5, 5.6))
    r.c(h, K(1), (0, 4.6, -3.6), (2.6, 2.6, 2.2)); r.c(h, S_(2), (0, 5.8, -3.6), (2.0, 0.5, 2.0)); n = r.tilt(h, K(2), (0, 4.2, -4.4), (24, 0, 0), (-0.7, -0.75, -1.8), (1.4, 1.4, 2.0)); r.c(n, solid(R('3a1c1c 6e3a38 a05c58 cc8a84'), base=0.6), (0, 4.2, -6.3), (0.8, 0.7, 0.35))
    for q, side in ((-1, 'right'), (1, 'left')):
        eye(r, h, (q * 1.27, 4.9, -4.2), (0.95, 1.0), iris('0a0606 1c1210 3a2622 7a5a4c', side=q, pupil='big'), K(3), q, way='x', deep=0.3, brow=0.15); e = f'{side}_ear_'; x, y, z = r.at(f'{side}_ear'); e = r.bone(f'ear{q}', h, (q * 0.9, 5.7, -3.2), (-8, q * -16, q * 14)); r.c(e, K(4), (q * 1.0, 6.7, -3.2), (1.2, 2.0, 0.6)); r.c(e, K(5), (q * 1.0, 7.8, -3.2), (0.8, 0.5, 0.45)); r.c(e, solid(INNER, base=0.5), (q * 1.0, 6.7, -3.52), (0.7, 1.4, 0.1))
        for g, z in ((f'{"left" if q < 0 else "right"}_front_leg', -1.5), (f'{side}_hind_leg', 2.5)): x = q * 1.45; r.c(g, K(7), (x, 1.2, z), (1.5, 1.7, 1.6)); [r.c(g, CLAW, (x + i * 0.45, 0.25, z - 0.85), (0.35, 0.5, 0.8)) for i in (-1, 0, 1)]
    t = 'tail'; [r.tilt(t, B(5 + i), (0, 3.6 - 0.55 * i, 4.0 + 0.9 * i), (-20, 0, 0), (-0.55 + 0.1 * i, -0.5, 0), (1.1 - 0.2 * i, 1.0 - 0.15 * i, 1.1)) for i in range(4)]; ball(r, B, S_, dark, (0, 3.3, 0.5), 0.66); r.c('cube', K(8), (0, 2.6, -2.75), (1.6, 2.2, 0.4))


# ---- the sniffer
MOSSG = R('0c2a20 164834 246c48 3c945c 6cbc78 b0e0a4'); RUST = R('2c0a0a 541412 86241c b43c2a d86448 f49c7c'); BEAK = R('6a4204 a87010 e4a828 fcd054 ffec94 fffbd0'); HOOVES = R('16121c 2a2434 443c50 685e76 948aa0'); PETAL = [R('8a1c4a d44884 ff94bc ffd4e4'), R('8a5a04 d8a010 ffdc4c fff6b8'), R('1c3c8a 3c74d8 84b8ff d4e8ff')]


def sniffer(r, s):
    """a meadow that has got up to look for seeds: moss on its back in slabs, red wool in ropes, a beak that is all nose"""
    k = s.get('k', 1.0); baby = k != 1; b, h = 'body', 'head'; X, Y0, Z = (12.5, 4.0, 20.0) if not baby else (7.0, 2.2, 10.0); T = 33.0 if not baby else 17.0; M = lambda n=0: coat(MOSSG, (spots(5 * k + 1, 0.55, 7), MOSSG, 0.07), seed=3 + n, grain=4 * k + 1); W = lambda n=0: coat(RUST, seed=23 + n, grain=4 * k + 1); H_ = solid(HOOVES, base=0.5); Hh = T - Y0
    r.c(b, W(), (0, Y0 + Hh * 0.38, 0), (2 * X - 1.6 * k, Hh * 0.72, 2 * Z - 1.0)); r.c(b, W(1), (0, Y0 + Hh * 0.36, 0), (2 * X - 5 * k, Hh * 0.72, 2 * Z + 0.6 * k)); r.c(b, coat(RUST, seed=9, base=0.36), (0, Y0 + 0.2, 0), (2 * X - 6 * k, 1.2, 2 * Z - 5 * k))
    r.c(b, M(), (0, T - 4.0 * k, 0), (2 * X + 0.8 * k, 7.4 * k, 2 * Z + 0.8 * k)); r.c(b, M(1), (0, T - 0.6 * k, 0), (2 * X - 3.4 * k, 1.8 * k, 2 * Z - 3.4 * k))
    for i, (x, z, w, d, t) in enumerate(((-5.0, -11.5, 11, 12, 1.5), (5.6, -6.0, 10, 13, 2.0), (-5.2, 4.0, 11, 14, 2.1), (5.0, 11.0, 11, 12, 1.4))): r.c(b, M(2 + i), (x * k * (1 if not baby else 0.86), T + (0.3 + t / 2) * k, z * k * (1 if not baby else 0.8)), (w * k * 0.9, t * k, d * k * 0.8))
    # the edge of the turf hangs over, and below it the wool in ropes
    n = 6 if not baby else 4
    for q in (1, -1):
        for i in range(n):
            z = -Z + (i + 0.5) * 2 * Z / n; w = 2 * Z / n * 0.94; r.lock(b, M(10 + i), (q * (X + 0.35 * k), T - (6.0 + 1.6 * (i % 2)) * k, z), (0, 0, q * -2), (4.6 + 1.2 * (i % 2)) * k, w, 1.2 * k); r.lock(b, W(10 + i), (q * (X - 0.5 * k), Y0 + Hh * 0.58, z), (0, 0, q * -3), Hh * (0.56 + 0.07 * (i % 2)), w * 0.96, 1.4 * k)
    for sgn, z in ((-1, -Z), (1, Z)):
        for i, x in enumerate((-0.66, 0, 0.66)): r.lock(b, M(20 + i), (x * X, T - 7.0 * k, z + sgn * 0.3 * k), (sgn * 2, 0, 0), 4.6 * k, X * 0.62, 1.2 * k, along='x'); (sgn > 0) and r.lock(b, W(20 + i), (x * X, Y0 + Hh * 0.56, z - 0.4 * k), (sgn * 3, 0, 0), Hh * 0.5, X * 0.62, 1.4 * k, along='x')
    # what grows on it
    stem = solid(R('123a18 246424 449438 7cc460'), base=0.55)
    for i, (x, z, c, t) in enumerate(((-6.4, -9.0, 0, 3.4), (6.6, -2.6, 1, 2.8), (-3.4, 5.6, 1, 2.4), (5.4, 11.6, 0, 3.0), (-7.4, 11.0, 2, 2.6), (1.6, -13.6, 2, 2.4))[:6 if not baby else 3]):
        kk = 1 if not baby else 0.62; x, z = x * k, z * k; f = r.bone(f'flower{i}', b, (x, T + 1.2 * k, z), (4 * (-1) ** i, 0, 7 * (-1) ** (i // 2))); r.c(f, stem, (x, T + 1.2 * k + t * kk / 2, z), (0.6 * kk, t * kk, 0.6 * kk)); r.c(f, solid(PETAL[c], base=0.6), (x, T + 1.2 * k + t * kk + 0.3 * kk, z), (2.6 * kk, 0.7 * kk, 1.0 * kk)); r.c(f, solid(PETAL[c], base=0.5), (x, T + 1.2 * k + t * kk + 0.3 * kk, z), (1.0 * kk, 0.72 * kk, 2.6 * kk)); r.c(f, solid(PETAL[1 if c != 1 else 0], base=0.7), (x, T + 1.2 * k + t * kk + 0.7 * kk, z), (0.9 * kk, 0.7 * kk, 0.9 * kk)); r.tilt(f, stem, (x, T + 1.6 * k, z), (0, 30 * i, 50), (0, -0.2, -0.4 * kk), (2.0 * kk, 0.3, 0.8 * kk))
    # head
    if not baby: hy0, hy1, hx, hz0, hz1, by0, by1, bz0, ny = 2.0, 20.0, 6.5, -31.0, -20.0, 5.0, 17.0, -40.0, 19.0
    else: hy0, hy1, hx, hz0, hz1, by0, by1, bz0, ny = 3.0, 12.0, 5.0, -17.0, -8.0, 4.0, 9.0, -21.0, 12.0
    hm = (hz0 + hz1) / 2; hh = hy1 - hy0; r.c(h, W(30), (0, hy0 + hh * 0.5, hm), (2 * hx - 1.0, hh - 0.6, hz1 - hz0)); r.c(h, W(31), (0, hy0 + hh * 0.56, hm + 0.6), (2 * hx + 0.2, hh * 0.6, (hz1 - hz0) * 0.76)); r.c(h, M(31), (0, hy1 + 0.2, hm + 1.2 * k), (2 * hx - 2.4 * k, 1.6 * k, (hz1 - hz0) * 0.8)); r.lock(h, M(32), (0, hy1 + 0.4, hz0 + 1.6 * k), (-34, 0, 0), 4.4 * k, 5.6 * k, 1.2 * k, along='x')
    Bk = lambda n=0: solid(BEAK, seed=40 + n, base=0.6, soft=0.06, grain=3); lw = 'lower_beak'; r.c(lw, Bk(), (0, (by0 + by1) / 2 + 0.6, (bz0 + hz0) / 2), (2 * hx - 0.6, by1 - by0 - 1.4, hz0 - bz0 - 0.4)); r.c(lw, Bk(1), (0, (by0 + by1) / 2 + 0.4, (bz0 + hz0) / 2 - 0.4), (2 * hx - 3.0, by1 - by0 - 0.4, hz0 - bz0)); r.c(lw, solid(BEAK, base=0.36), (0, by0 + (by1 - by0) * 0.34, bz0 - 0.1), (2 * hx - 1.4, 0.5 * k + 0.2, 0.7)); r.c(lw, solid(BEAK, base=0.42), (0, by0 + 0.7 * k, (bz0 + hz0) / 2), (2 * hx - 3.4, 1.2 * k, hz0 - bz0 - 1.0))
    ns = 'nose'; nt = 2.2 if not baby else 3.2; r.c(ns, Bk(2), (0, ny + 0.2 - nt / 2, (bz0 + hz0) / 2), (2 * hx + 0.2, nt, hz0 - bz0)); r.c(ns, Bk(3), (0, ny + 0.4 * k, (bz0 + hz0) / 2 + 0.6 * k), (2 * hx - 3.4 * k, 1.0 * k, hz0 - bz0 - 2.4 * k)); r.c(ns, Bk(4), (0, ny - 1.6 * k, bz0 - 0.3), (2 * hx - 1.8 * k, 2.8 * k, 1.0))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(ns, flat('2a1404'), (q * hx * 0.42, ny + 0.95 * k, bz0 + 2.6 * k), (2.2 * k, 0.3, 3.0 * k)); r.c(ns, Bk(5), (q * hx * 0.42, ny + 0.9 * k, bz0 + 4.6 * k), (3.0 * k, 0.9 * k, 1.2 * k)); eye(r, h, (q * (hx + 0.1), hy0 + hh * 0.78, hz0 + 2.0 * k + 0.4), (2.4 * k + 0.3, 1.9 * k + 0.3), iris('0a0608 241016 5a2430 b06070', side=q, pupil='big'), W(33), q, way='x', lid=0.34, tilt=4, deep=0.5, brow=0.7 * k)
        e = f'{side}_ear'; ex, ey, ez = r.at(e); L = 19.0 if not baby else 11.0; d = 7.0 if not baby else 3.0; cz = ez + (0.5 if not baby else -0.5); r.c(e, W(34), (q * (hx + 0.6 * k + 0.2), ey - L * 0.34, cz), (1.3 * k + 0.2, L * 0.7, d * 0.86)); r.c(e, W(35), (q * (hx + 0.7 * k + 0.2), ey - L * 0.76, cz), (1.5 * k + 0.2, L * 0.44, d)); r.c(e, coat(RUST, seed=36, base=0.4), (q * (hx + 0.7 * k + 0.2), ey - L * 0.99, cz), (1.3 * k + 0.2, L * 0.08, d * 0.62))
        for g, z in (('front', -15.0 if not baby else -7.0), ('mid', 0.0), ('hind', 15.0 if not baby else 7.0)):
            n = f'{side}_{g}_leg'; x = q * (7.5 if not baby else 4.0); lh = 10 if not baby else 5; r.c(n, W(40), (x, lh * 0.66, z), (6.0 * k, lh * 0.72, 6.4 * k)); r.c(n, H_, (x, lh * 0.2, z - 0.4 * k), (6.8 * k, lh * 0.4, 7.4 * k)); [r.c(n, solid(HOOVES, base=0.68), (x + i * 2.1 * k, lh * 0.13, z - 4.3 * k), (1.6 * k, lh * 0.26, 1.4 * k)) for i in (-1, 0, 1)]


ALL = [F('armadillo', 'armadillo#main', armadillo, {'armadillo': {}}), F('armadillo_baby', 'armadillo_baby#main', pup, {'armadillo_baby': {}}), F('sniffer', 'sniffer#main', sniffer, {'sniffer': {}}), F('sniffer_baby', 'sniffer_baby#main', sniffer, {'snifflet': dict(k=0.55)})]
if __name__ == '__main__': [write(a()) for a in ALL]
