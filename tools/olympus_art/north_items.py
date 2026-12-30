"""Icons of the North, 32 x 32: what one takes home is drawn by hand from shapes; trophies are portraits of the bodies."""
import sys
from items import *
import items as I_
import north_all  # noqa: F401  fills the list of models
from north_kit import STEEL, GILT, ASHWOOD, HIDE_

EMBLEM_ = dict(
    garm=['##.....##', '#.#...#.#', '#..###..#', '#.......#', '#.oo.oo.#', '.#.....#.', '.#.###.#.', '..#.#.#..', '...###...'],
    loki=['....#....', '...##....', '..###..#.', '..####.##', '.########', '.###o####', '.##ooo###', '..##o###.', '...####..'],
    thor=['.#######.', '#########', '#########', '#########', '.#######.', '...###...', '...ooo...', '...###...', '...ooo...'],
    odin=['...###...', '..#####..', '..#####..', '#########', '.........', '..##.....', '.#oo#.--.', '..##.....', '.........'])
COVER_ = dict(garm=('26323e', 'cfeaf8'), loki=('4a2044', 'f4a04a'), thor=('6a4a16', 'dce6ee'), odin=('22304a', 'e8c86a'))
EDDA = ['...###...', '..#####..', '.#######.', '.#######.', '..#####..', '....#....', '....#....', '...###...', '..#...#..']
MOBS_ = dict(hel_draugr=('4c6e80', 'c49a7c', ['.#####.', '#######', '#o.#.o#', '#..#..#', '#######', '.#####.', '..###..']), einheri=('b83c26', 'e4c274', ['..###..', '.#####.', '#######', '#.o#o.#', '#..#..#', '.#####.', '..###..']), odin_wolf=('4a505a', 'ffc84a', ['#.....#', '##...##', '#######', '#o###o#', '.#####.', '..###..', '...#...']))
MOBS_ = {k: v for k, v in MOBS_.items()}
ST = ramp('1a2028 343e4a 56646f 7f8e99 aebbc4 dfe8ee ffffff'); GD = ramp('4a2e0c 8a5c1c c8923a f0c868 fff0b8'); WD = ramp('1c100a 3c2414 643e22 8e6036 b88850'); SV = ramp('3a424c 6a7682 9caab4 cad4da f2f8fa ffffff')


def at45(x, y, l, w):
    """a bar from (x, y) towards the upper right"""
    d = 0.7071; return [(x - w * d, y - w * d), (x + w * d, y + w * d), (x + l * d + w * d, y - l * d + w * d), (x + l * d - w * d, y - l * d - w * d)]


def mjolnir_icon():
    p = Pic(); p.poly(at45(5.5, 27, 17, 1.5), WD, 0.5, 0.4, round_=2); p.poly(at45(4.4, 28.2, 2.6, 2.2), ST, 0.56, 0.4, round_=2); p.poly(at45(12.4, 20.0, 1.4, 2.1), GD, 0.6, 0.4, round_=1.5)
    # the head lies across the handle
    d = 0.7071; c = (20.5, 12.0); L, W = 9.6, 4.6; B = lambda a0, a1, w0, w1=None: [(c[0] + (a * d + b * d), c[1] + (a * d - b * d)) for a, b in ((a0, -w0), (a1, -(w1 or w0)), (a1, w1 or w0), (a0, w0))]
    p.poly(B(-L, L, W), ST, 0.5, 0.45, 0.06, round_=4); p.poly(B(-L, -L + 2.8, W + 0.9), ST, 0.66, 0.4, 0.04, round_=2.4); p.poly(B(L - 2.8, L, W + 0.9), ST, 0.5, 0.4, 0.04, round_=2.4)
    for a in (-L + 3.4, L - 4.6): p.poly(B(a, a + 1.2, W + 0.3), GD, 0.62, 0.3, round_=1.2)
    q = c; p.poly([(q[0], q[1] - 3.2), (q[0] + 2.2, q[1]), (q[0], q[1] + 3.2), (q[0] - 2.2, q[1])], GD, 0.66, 0.3, round_=1.4); p.poly([(q[0], q[1] - 1.4), (q[0] + 1, q[1]), (q[0], q[1] + 1.4), (q[0] - 1, q[1])], ST, 0.3, 0.2, round_=1); p.done('mjolnir')


def gungnir_icon():
    p = Pic(); p.poly(at45(2.4, 30, 26, 0.95), WD, 0.56, 0.3, round_=1.4)
    for a in (3, 13.5, 20.5): p.poly(at45(2.4 + a * 0.7071, 30 - a * 0.7071, 1.5, 1.6), GD, 0.62, 0.3, round_=1.2)
    p.dots([(12, 19), (13, 18), (15, 16)], 'fff0a0'); blade = [(19.2, 12.8), (20.0, 7.4), (24.4, 3.4), (30.4, 1.4), (28.6, 7.6), (24.6, 12.0)]; p.poly(blade, ST, 0.6, 0.45, 0.04, round_=3); p.line([(20.6, 11.4), (28.6, 3.4)], 0.9, GD, w1=0.5, base=0.66)
    p.poly([(15.4, 13.4), (17.0, 11.8), (20.0, 14.8), (18.4, 16.4)], ST, 0.5, 0.4, round_=1.5); p.poly([(18.0, 16.0), (19.6, 14.4), (22.4, 17.4), (21.0, 18.8)], ST, 0.42, 0.4, round_=1.5) if False else None; p.done('gungnir')


def gleipnir_icon():
    p = Pic(); c = ramp('26303a 485662 73838f a5b4be d8e4ea ffffff'); r = ramp('2a1610 56301e 865238 b27e5c d8ae8c')
    def link(x, y, turn, m, big=1.0):
        t = math.radians(turn); L, W = 3.9 * big, 2.3 * big; pts = [(math.cos(a) * W, math.sin(a) * L) for a in np.linspace(0, math.tau, 26)]; q = [(x + u * math.cos(t) - v * math.sin(t), y + u * math.sin(t) + v * math.cos(t)) for u, v in pts]; p.line(q, 1.75, m, base=0.56, light=0.5, round_=1.4)
    for i in range(7): a = -0.6 + i * 0.86; link(16 + 8.6 * math.cos(a), 14 + 8.0 * math.sin(a), math.degrees(a) + (0 if i % 2 else 0), c)
    link(25.6, 22.6, -40, c); link(27.4, 27.0, 10, r, 0.9); p.done('gleipnir')


def draupnir_icon():
    p = Pic(); R = [(16 + 10.4 * math.cos(a), 13.4 + 8.2 * math.sin(a)) for a in np.linspace(0, math.tau, 50)]; p.line(R, 4.6, GD, base=0.5, light=0.5, round_=2.4); p.line([(16 + 10.4 * math.cos(a), 13.4 + 8.2 * math.sin(a) + 0.6 * math.sin(a * 9)) for a in np.linspace(0.3, 2.8, 40)], 1.0, SV, base=0.72, round_=0.8)
    for x, y, s in ((9.2, 25.6, 0.9), (16.2, 27.6, 1.1), (23.0, 25.2, 0.9)): p.line([(x + 2.4 * s * math.cos(a), y + 2.4 * s * math.sin(a)) for a in np.linspace(0, math.tau, 24)], 1.5, SV, base=0.62, light=0.5, round_=1)
    p.done('draupnir')


def shoes_icon():
    p = Pic(); b = ramp('2a0a04 5c1e0e 943c1c c8662e ee9a58 ffcf98'); fe = ramp('4a3422 7a5a38 a88656 d0b484 f0e4c8')
    for dx, dy in ((7.5, -3.5), (0, 0)):
        for k, (l, a) in enumerate(((8.4, 0.72), (7.0, 0.4), (5.4, 0.1))): x, y = 7.4 + dx, 19 + dy + k * 1.6; e = (x - l * math.cos(a), y - l * math.sin(a)); p.line([(x, y), e], 2.6, fe, w1=1.0, base=0.6 - 0.06 * k)
        p.poly([(7 + dx, 9 + dy), (14.4 + dx, 9 + dy), (14.8 + dx, 18 + dy), (21 + dx, 21.2 + dy), (23.6 + dx, 24.4 + dy), (22.6 + dx, 27 + dy), (7 + dx, 27 + dy)], b, 0.5, 0.45, 0.08, round_=4); p.poly([(6.4 + dx, 26.4 + dy), (23.4 + dx, 26.4 + dy), (22.4 + dx, 28.4 + dy), (6.6 + dx, 28.4 + dy)], WD, 0.3, 0.3, round_=1.2); p.poly([(6.4 + dx, 8 + dy), (15 + dx, 8 + dy), (15 + dx, 10.4 + dy), (6.4 + dx, 10.4 + dy)], fe, 0.6, 0.3, round_=1.2)
        p.line([(7 + dx, 14 + dy), (14.6 + dx, 17 + dy)], 1.1, GD, base=0.66); p.line([(14.6 + dx, 13 + dy), (7 + dx, 18.4 + dy)], 1.1, GD, base=0.6)
    p.done('loki_shoes')


def rime():
    p = Pic(); c = ramp('2a5a7c 5a9cc0 98cce4 d2eef8 ffffff')
    for pts, b in (([(16, 3), (20.6, 13), (17.4, 28), (13.6, 28), (11.4, 13)], 0.56), ([(6.6, 11), (10.6, 16), (12.4, 28), (8, 27), (4.6, 18)], 0.44), ([(25.6, 9.4), (27.6, 17), (23.4, 28), (19.4, 28), (21.2, 16)], 0.5)): p.poly(pts, c, b, 0.5, 0.06, round_=3)
    p.line([(16.4, 6), (15.4, 25)], 0.8, c, base=0.9, round_=0.6); p.poly([(5, 26), (27, 26), (25, 30), (7, 30)], ramp('26323e 44545f 6e7f8a 9aa9b2'), 0.45, 0.4, round_=2); p.done('hel_rime')


def arm_ring():
    p = Pic(); p.line([(16 + 9.4 * math.cos(a), 16.4 + 8.6 * math.sin(a)) for a in np.linspace(-1.1, 4.3, 50)], 4.0, SV, base=0.5, light=0.5, round_=2.2)
    for a in (-1.1, 4.3): p.oval(16 + 9.4 * math.cos(a), 16.4 + 8.6 * math.sin(a), 2.9, 2.9, SV, 0.62, 0.5, round_=2.6)
    for a in np.linspace(-0.4, 3.6, 9): x, y = 16 + 9.4 * math.cos(a), 16.4 + 8.6 * math.sin(a); p.line([(x - 1.2 * math.sin(a + 0.6), y + 1.2 * math.cos(a + 0.6)), (x + 1.2 * math.sin(a + 0.6), y - 1.2 * math.cos(a + 0.6))], 0.7, SV, base=0.2, light=0.1, round_=0.5)
    p.done('silver_arm_ring')


def edda():
    """bound in seal skin, with a tree and one red thread"""
    p = Pic(); cov = ramp('0c1016 1a222c 2c3946 435464 60768a 8aa0b2'); p.poly([(7, 4), (26, 4), (27, 5), (27, 27), (25, 29), (8, 29), (5, 27), (5, 6)], cov, 0.4, 0.3, 0.1, round_=1.5); p.poly([(8, 25.2), (27, 25.2), (27, 28), (8, 28)], PAPYRUS, 0.75, 0.1, 0.2); p.poly([(5, 5), (8, 4), (8, 28), (5, 27)], cov, 0.34, 0.3, round_=1.5); p.poly([(8, 4), (26, 4), (26, 25), (8, 25)], cov, 0.56, 0.3, 0.16, round_=2)
    for x, y in ((9, 5), (23, 5), (9, 22), (23, 22)): p.poly([(x, y), (x + 2.6, y), (x + 2.6, y + 2.6), (x, y + 2.6)], SV, 0.62, 0.4, round_=1.4)
    for j, r in enumerate(EDDA):
        for i, ch in enumerate(r):
            if ch == '#': p.a[10 + j, 13 + i, :3] = hexc('f2f6f8' if j < 2 else 'cfd8de' if j < 5 else 'a8b4bc')
    p.rows(8, 20, ['###'], {'#': 'b8402c'}); p.line([(26.6, 15), (28.4, 15)], 1.2, ramp('6a1c12 b8402c e87a5c'), base=0.6); p.done('edda')


SHOW_ = dict(garm=(36, 8), loki=(24, 6), thor=(24, 6), odin=(24, 6))


def portraits():
    for w in SHOW_:
        r = ALL[w](); r.settle(); r.paint(); save(f'{w}_trophy', portrait(r, *SHOW_[w], pose=r.pose('idle', 0), fill=31, con=1.3, gain=1.3))
    for w in MOBS_:
        r = ALL[w](); r.settle(); r.paint(); a = portrait(r, 26, 8, pose=r.pose('attack', 6), con=1.2); g = a[..., :3].mean(-1); on = a[..., 3] > 0; edge = on & ~nd.binary_erosion(on); lo, hi = np.percentile(g[on & ~edge], [5, 95]); q = np.round(np.clip((g - lo) / max(20, hi - lo), 0, 1) * 7) / 7; a[..., :3] = np.where(edge[..., None], np.array([44, 40, 46]), np.stack([q * 120 + 96, q * 118 + 92, q * 110 + 94], -1)); save(f'petrified_{w}', a)


def urns():
    """two urns of burnt clay with a band of lozenges, and a lid of skin that is tied with a cord"""
    import blocks as b
    c = ramp('1c1210 36241e 54392e 745444 96735e b8967e'); J, I = np.mgrid[0:32, 0:32]
    for q in (3, 4):
        t = 0.5 + 0.16 * (b.TILE(4, 700 + q) - 0.5) - 0.2 * np.abs((I % 32) / 15.5 - 1) ** 2; rgb = b.shade(t, c, 8); y0 = 12 if q == 3 else 9; d = np.abs(((I / 4) % 1) - 0.5) * 2 + np.abs(J - y0 - 3) / 3.4; on = ((d < 1.0) & (d > 0.62)) | (J == y0 - 1) | (J == y0 + 7) | ((d < 0.3)); rgb = np.where(on[..., None], b.shade(t + 0.2, ramp('6a2a1c a04a30 d07a54 eeb08c'), 6), rgb); cord = (J >= 3) & (J < 5); rgb = np.where((J < 3)[..., None], b.shade(t + 0.1, ramp('5a4a38 8a745a b8a084 dcc8aa'), 6), np.where(cord[..., None], b.shade(0.5 + 0.3 * ((I + J) % 4 < 2), ramp('2a1c12 5a4028 8e6a44'), 4), rgb)); b.save(f'amphora_{q}', rgb)
    t = 0.55 + 0.2 * (b.TILE(4, 720) - 0.5) - 0.2 * (np.hypot(I - 15.5, J - 15.5) > 12); b.save('urn_top', b.shade(t, ramp('5a4a38 8a745a b8a084 dcc8aa'), 7))


if __name__ == '__main__':
    I_.EMBLEM.clear(); I_.EMBLEM.update(EMBLEM_); I_.COVER.clear(); I_.COVER.update(COVER_); I_.MOBS.clear(); I_.MOBS.update(MOBS_); books(); eggs(); mjolnir_icon(); gungnir_icon(); gleipnir_icon(); draupnir_icon(); shoes_icon(); rime(); arm_ring(); edda(); urns(); portraits()
    if len(sys.argv) > 1: sheet(sys.argv[1], list(I_.ALLNAMES))
