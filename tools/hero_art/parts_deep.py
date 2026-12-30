"""Tieflings, tritons, faes, revenants and stonekin."""
from parts_lib import *
from parts_kin import leaf_ear, ring

BONE, DARK, OLDIRON = 'e4dcc4', '241e28', '5a5660'


# ---- tieflings: skin of the main colour, horns of the other one

def devil_tail(s, end, rests=(34, 14, 18, 22, 12, -8, -24, -28, -14), long=18.5, thick=.72, barbs=False):
    n = len(rests)
    def draw(p, i, t, r, m):
        p.put(m, 'M', lambda x, y, z: .50 + .07 * np.sin(y * 4.4) - .06 * (z < 0) - .10 * t, .05)
        if barbs and 0 < i < n - 1:
            p.put((np.abs(p.X) < .28) & (p.Z > 0) & (p.Z < r + .95 * np.clip(1 - np.abs(p.Y - 1.1) * 1.3, 0, 1)), 'A', .48)
        if i == n - 1: end(p, long / n)
    return tail(s, (0, 10.8, 1.7), long, (thick, thick * .92, thick * .75, thick * .6, thick * .5), rests, draw, unit=3, room=2.6, wag=11, curl=1.2)


def spade(p, l):
    y = p.Y - l + .6
    half = np.interp(y, (0, .5, 1.1, 2.0, 3.4), (.3, 1.9, 1.65, 1.0, 0))
    m = (np.abs(p.X) < half) & (y > .15 + .28 * np.abs(p.X)) & (np.abs(p.Z) < .55 - .1 * np.abs(p.X))
    p.put(m, 'A', lambda x, yy, z: .52 + .16 * (np.abs(x) < .25) - .05 * np.abs(x), .05)


def fork(p, l):
    for sx in (-1, 1):
        m, t = p.curve([(0, l - .4, 0), (sx * .8, l + .9, 0), (sx * 1.7, l + 1.6, 0), (sx * 1.5, l + 2.9, 0)], (.55, .5, .4, .08))
        p.put(m, 'A', lambda x, y, z: .46 + .2 * t, .05)


def barb(p, l):
    y = p.Y - l + .6
    m = (np.abs(p.X) < np.interp(y, (0, .6, 3.6), (.35, 1.25, 0))) & (y > 0) & (np.abs(p.Z) < .5) | (np.abs(p.Z) < np.interp(y, (0, .9, 3.0), (.35, 1.05, 0))) & (y > 0) & (np.abs(p.X) < .4)
    p.put(m, 'A', lambda x, yy, z: .48 + .05 * y, .05)
    for sx in (-1, 1):
        m, t = p.curve([(sx * .9, l + .2, 0), (sx * 1.7, l - .1, 0), (sx * 2.2, l - 1.0, 0)], (.42, .34, .06))
        p.put(m, 'A', .5)


def devil_ram():
    s = Set()
    leaf_ear(s, (4.0, -3.7, .3), (-30, 6, 78), 4.6, 1.3, -.4, amp=.7)
    pts = []
    for k in range(14):
        a = math.radians(-70 + k * 33)
        r = 3.35 - .165 * k
        pts.append((3.3 + .11 * k + (.6 if k > 1 else 0), -5.9 - r * math.cos(a) * 1.0 + .6, .7 + r * math.sin(a)))
    horn(s, pts, (1.05, 1.2, 1.15, 1.0, .8, .55, .12), 'A', rings=17, deep=.10, push=(.75, -.4, 0))
    s.pair()
    devil_tail(s, spade)
    return s.middle()


def devil_high():
    s = Set()
    leaf_ear(s, (4.0, -3.9, .3), (-22, 6, 64), 4.8, 1.25, -.5, amp=.7)
    h = horn(s, [(2.3, -7.4, -2.6), (3.3, -9.2, -3.2), (3.9, -11.4, -2.6), (3.6, -13.6, -1.4), (3.0, -15.2, -.9)], (1.05, .95, .75, .5, .1), lambda t: ('A', 'M', .7 * (1 - 5 * t)), rings=11, deep=.09)
    h.put((h.near < 1.22) & (np.abs(h.t - .30) < .045), 'd8b048', .62)
    horn(s, [(1.0, -6.9, -4.2), (1.2, -7.7, -4.9), (1.1, -8.6, -5.0)], (.5, .36, .08), 'A', unit=2, push=(0, -.2, -.6))
    s.pair()
    devil_tail(s, fork)
    return s.middle()


def devil_back():
    s = Set()
    leaf_ear(s, (4.0, -3.7, .3), (-46, 6, 82), 5.0, 1.25, -.5, amp=.7)
    horn(s, [(2.5, -7.2, -2.6), (3.4, -9.0, -1.8), (4.0, -9.7, 1.2), (4.3, -8.9, 4.2), (4.5, -8.6, 6.6), (4.7, -10.0, 8.6)], (1.15, 1.2, 1.05, .85, .55, .1), lambda t: ('A', 'M', .6 * (1 - 5 * t)), rings=13, deep=.10)
    horn(s, [(3.7, -6.2, -.8), (4.8, -6.7, .4), (5.2, -5.9, 2.6), (5.4, -6.1, 4.2)], (.7, .66, .45, .08), 'A', rings=7, push=(.7, -.1, 0))
    s.pair()
    devil_tail(s, barb, (38, 12, 14, 14, 10, 4, -6, -14, -12), 18, .85, True)
    return s.middle()


# ---- tritons

def fin(s, bone, pivot, rot, rays, flat_glow=True, kind='FIN', between=.80, unit=4, rim=True, alpha=.86, **more):
    """A skin between rays: rays are the ends of the bones, from the pivot."""
    r = np.array([(x, y) for x, y in rays], float)
    lo, hi = np.minimum(r.min(0), 0) - .6, np.maximum(r.max(0), 0) + .6
    b = s.add(bone, pivot, (lo[0], lo[1], -.5), (hi[0], hi[1], .5), unit, rot, kind, **more)
    f = s.add(bone, (0, 0, 0), (lo[0], lo[1], -.5), (hi[0], hi[1], .5), unit, parent=b, flat=True)
    m = np.zeros(f.n, bool)
    for (x0, y0), (x1, y1) in zip(rays, rays[1:]):
        mx, my = (x0 + x1) / 2 * between, (y0 + y1) / 2 * between
        m |= f.poly((0, 0), (x0, y0), ((x0 + mx) / 2 * 1.02, (y0 + my) / 2 * 1.02), (mx, my), ((x1 + mx) / 2 * 1.02, (y1 + my) / 2 * 1.02), (x1, y1))
    long = max(np.hypot(*e) for e in rays)
    d = np.hypot(f.X, f.Y) / long
    f.put(m, ('M', 'A', np.clip(d * 1.25 - .25, 0, 1)), lambda x, y, z: .47 + .08 * np.sin(d * 16) + .05 * d, .05, alpha=alpha)
    if rim:
        edge = m & ~nd.binary_erosion(m, np.ones((3, 3, 1)), border_value=0) & (d > .45)
        f.put(edge, 'A', .62, .04)
    for x, y in rays:
        k, t = b.curve([(0, 0, 0), (x, y, 0)], (.42, .30, .20))
        b.put(k & (np.abs(b.Z) < .5), ('M', 'A', t * .6), lambda xx, yy, zz: .44 + .10 * t, .05)
    return b


def forearm_fin(s):
    fin(s, 'RIGHT_ARM', (-2.9, 5.0, .4), (0, 25, 0), [(-1.0, -.6), (-2.7, .1), (-2.6, 2.0), (-1.4, 4.0), (0, 4.4)], amp=.35, push=(-.9, 0, 0))


def finned_tail(s, fluke, long=19, rests=(48, 6, 8, 8, 6, 2, -4, -6), spots=True, ribbon=0):
    n = len(rests)
    def draw(p, i, t, r, m):
        p.put(m, 'M', lambda x, y, z: .50 + scales(p, 1.0, .13) - .06 * t, .05)
        p.put(m & (p.Z < -r * .5), ('M', 'A', .35), .56, .05)
        if ribbon:
            for sz in (1, -1): p.put((np.abs(p.X) < .26) & (p.Z * sz > 0) & (p.Z * sz < r + ribbon * (.75 + .25 * np.sin((p.Y + i * long / n) * 2.2)) * min(1, .4 + t.max() * 1.2)) & (p.Y > -.1) & (p.Y < long / n + .1), ('M', 'A', lambda x, y, z: np.clip((z * sz - r) / ribbon, 0, 1)), lambda x, y, z: .46 + .10 * np.sin(y * 5), .05)
        if spots and 0 < i < n - 1:
            for sx in (-1, 1): p.put(p.on & (p.X * sx > r * .55) & (np.hypot(p.Y - long / n / 2, p.Z) < .55 - .2 * t), 'A', .72, .05, glow=True)
    parts = tail(s, (0, 10.6, 1.6), long, (1.35, 1.2, .95, .68, .45), rests, draw, wag=8, room=1.2 + ribbon)
    fluke(s, parts[-1], long / n)
    return parts


def fluke_fish(s, p, l):
    for sx in (-1, 1): fin(s, 'BODY', (0, l - .4, 0), (0, 0, 0), [(sx * .5, 2.2), (sx * 2.4, 4.6), (sx * 4.4, 5.9), (sx * 3.6, 2.6), (sx * 1.4, .6)], kind='STATIC', parent=p, between=.86)


def triton_fins():
    s = Set()
    fin(s, 'HEAD', (4.2, -3.6, .2), (-20, -32, 8), [(1.2, -3.6), (3.4, -4.2), (4.9, -2.2), (4.6, .4), (2.6, 1.9)], amp=1, push=(.6, 0, 0))
    forearm_fin(s)
    s.pair()
    fin(s, 'BODY', (0, 5.0, 2.1), (0, -90, 0), [(.6, -4.6), (2.8, -4.4), (4.3, -1.6), (4.4, 1.6), (2.8, 4.2), (.6, 4.8)], amp=.3, push=(0, 0, .9), by='pack')
    finned_tail(s, fluke_fish)
    return s.middle()


def triton_abyss():
    s = Set()
    fin(s, 'HEAD', (4.2, -3.4, .4), (-30, -48, 22), [(.6, -2.8), (2.6, -3.4), (3.7, -1.4), (3.2, .6)], amp=1, push=(.6, 0, 0))
    # lights along the jaw and the temple
    c = s.add('HEAD', (4.5, 0, 0), (-.4, -7.4, -4.2), (.5, -.4, 3), 2, push=(.6, 0, 0))
    for q, (y, z, r) in enumerate(((-1.4, -3.0, .42), (-1.7, -1.8, .36), (-2.3, -.7, .30), (-6.3, -2.9, .36), (-6.6, -1.7, .30), (-6.6, -.6, .24))): c.put(c.ball(.0, y, z, .36, r, r), 'A', .74, .03, glow=True)
    forearm_fin(s)
    s.pair()
    # a sail from the brow to the nape
    fin(s, 'HEAD', (0, -6.4, .6), (0, -90, 0), [(-4.6, -3.6), (-3.4, -6.4), (-.4, -7.4), (2.8, -6.6), (5.4, -4.4), (6.6, -1.4), (5.8, 1.8), (4.2, 3.6)], amp=.25, push=(0, -.75, .3), between=.84)
    # and a lantern that hangs before the eyes
    prev = None
    for i, (l, r) in enumerate(((3.2, -34), (2.6, -46), (1.9, -58))):
        p = s.add('HEAD', (0, -8.2, -3.4) if i == 0 else (0, -(3.2, 2.6)[i - 1], 0), (-1.2, -l - 1.9, -1.2), (1.2, .4, 1.2), 2, (r * (-1 if i else -.3) * (1 if i else 1), 0, 0), 'SWAY', prev, i=i, amp=.8, **({'push': (0, -.75, -.2)} if i == 0 else {}))
        p.put((np.hypot(p.X, p.Z) < .30 - .04 * i) & (p.Y > -l - .1) & (p.Y < .2), 'M', lambda x, y, z: .46 + .05 * np.sin(y * 6), .05)
        if i == 2: p.put(p.ball(0, -l - .5, 0, .78, .95, .78), 'A', lambda x, y, z: .78 - .25 * np.hypot(x, z), .03, glow=True)
        prev = p
    finned_tail(s, lambda s, p, l: fin(s, 'BODY', (0, l - .3, 0), (0, 90, 0), [(-1.2, 1.2), (-1.5, 3.4), (0, 4.8), (1.5, 3.4), (1.2, 1.2)], kind='STATIC', parent=p, between=.92), 22, (44, 8, 8, 6, 4, 0, -4, -8, -6), ribbon=1.5)
    return s.middle()


def triton_coral():
    s = Set()
    # coral that branches like antlers
    c = s.add('HEAD', (2.6, -7.5, -.8), (-2.4, -7.6, -3.4), (5.2, .8, 3.6), 3, push=(.3, -.75, 0))
    for q, (pts, r) in enumerate((([(0, .4, 0), (1.0, -1.8, 0), (1.5, -4.0, .5), (2.8, -6.6, .4)], (.72, .62, .5, .34)), ([(1.0, -1.8, 0), (2.4, -2.6, -.9), (3.4, -4.4, -1.5)], (.5, .42, .32)), ([(1.3, -3.2, .3), (.4, -4.6, 1.2), (.5, -6.0, 1.8)], (.46, .40, .30)),
                                  ([(2.0, -5.0, .5), (3.2, -5.2, 1.4), (3.9, -6.3, 1.8)], (.40, .34, .26)), ([(2.4, -2.6, -.9), (3.9, -2.4, -1.0), (4.6, -3.2, -.8)], (.36, .32, .26)))):
        m, t = c.curve(pts, r)
        c.put(m, 'M', lambda x, y, z: .50 + .10 * np.sin(x * 5 + y * 6 + z * 4) + .06 * t, .10)
        x, y, z = pts[-1]
        c.put(c.ball(x, y - .1, z, r[-1] + .16), 'A', .74, .04, glow=True)
    fin(s, 'HEAD', (4.2, -3.3, .4), (-24, -40, 26), [(.8, -2.6), (2.6, -2.9), (3.4, -.9), (2.6, .8)], amp=1, push=(.6, 0, 0))
    # long veils at the hips
    fin(s, 'BODY', (3.4, 9.6, 1.9), (0, -52, 0), [(.6, 0), (3.6, .6), (5.0, 3.4), (4.4, 7.6), (2.6, 9.4), (1.2, 6.4), (.2, 3.2)], amp=.6, i=1, push=(.5, 0, .9), between=.90, alpha=.72)
    s.pair()
    # a shell on the shoulder
    k = s.add('LEFT_ARM', (1.2, -2.0, 0), (-3, -2.4, -3.6), (3.8, 4.4, 3.6), 4, (0, 0, 8), grow=(1.2, 1.1, 1.24))
    r, a = np.hypot(k.Z, k.Y + 1.2), np.degrees(np.arctan2(k.Z, k.Y + 1.2))
    rib = np.cos(np.radians(a * 7.5))
    d = (k.X / 2.6) ** 2 + (k.Z / 3.1) ** 2 + ((k.Y - .4) / 2.8) ** 2
    m = (d < 1 + .10 * rib) & (d > .55) & (k.X > -.8 - .5 * k.Y * 0) & (k.Y < 2.8 + .5 * rib)
    k.put(m, ('M', 'A', np.clip(.5 + .5 * np.sin(r * 3.6), 0, 1) * .7), lambda x, y, z: .52 + .11 * rib, .06)
    def ray(s, p, l):
        fin(s, 'BODY', (0, l - .3, 0), (0, 0, 0), [(-.3, 5.4), (0, 6.2), (.3, 5.4)], kind='STATIC', parent=p)
        for sx in (-1, 1): fin(s, 'BODY', (0, l - .8, 0), (0, 0, 0), [(sx * 2.6, .2), (sx * 3.4, 1.8), (sx * 1.8, 3.2), (sx * .3, 3.6)], kind='STATIC', parent=p, between=.92)
    finned_tail(s, ray, 17, (46, 6, 8, 8, 6, 2, -4))
    return s.middle()


# ---- faes

def wing_skin(s, parent, outline, veins, base='M', glowing=(), alpha=.78, dark=True, unit=4, spots=(), stripes=0, border=.9):
    """The skin of a wing: outline is a closed curve, veins are lines in it."""
    pts = np.array(smooth_closed(outline))
    lo, hi = pts.min(0) - .5, pts.max(0) + .5
    f = s.add('BODY', (0, 0, 0), (lo[0], lo[1], -.5), (hi[0], hi[1], .5), unit, parent=parent, flat=True)
    m = f.poly(*[tuple(q) for q in pts])
    dist = nd.distance_transform_edt(np.pad(m[..., 0], 1))[1:-1, 1:-1, None] * unit / 8
    dist = np.repeat(dist, f.n[2], 2)
    far = np.hypot(f.X, f.Y) / np.hypot(*np.abs(pts).max(0))
    f.put(m, (base, 'A', np.clip(far * 1.5 - .45, 0, .85)), lambda x, y, z: .56 + .08 * np.sin(far * 22 + x) * (stripes > 0) - .10 * (1 - far), .05, alpha=lambda x, y, z: np.clip(alpha - .10 * far, 0, 1))
    for v in veins:
        k, t = f.curve([(x, y, 0) for x, y in v], (.34, .30, .22))
        f.put(m & k, (base, 'A', .15), lambda x, y, z: .24 + .08 * t, .04, alpha=.96)
    if border: f.put(m & (dist < border), (base, 'A', .25), lambda x, y, z: .20 + .04 * np.sin(x * 3 + y * 3), .06, alpha=.97)
    for x, y, r, kind in spots:
        d = np.hypot(f.X - x, f.Y - y)
        if kind == 'dot': f.put(m & (d < r), 'A', .84, .03, glow=True, alpha=1)
        else:
            f.put(m & (d < r), (base, 'A', .2), .18, .03, alpha=.98)
            f.put(m & (d < r * .74), 'A', .62, .03, alpha=.98, glow=True)
            f.put(m & (d < r * .40), (base, 'A', .2), .14, .03, alpha=.98)
            f.put(m & (np.hypot(f.X - x + r * .15, f.Y - y + r * .2) < r * .22), 'ffffff', .8, 0, alpha=1, glow=True)
    return f


def fae_wing(s, pivot, fold, open_, beat, lag, outline, veins, root=.5, **more):
    w = s.add('BODY', pivot, (-.6, -1, -.6), (1.6, 1, .6), 3, kind='WING', fold=fold, open=open_, beat=beat, lag=lag, push=(0, 0, .9), **{k: more.pop(k) for k in ('amp', 'speed') if k in more})
    w.put(w.ball(.4, 0, 0, .9, root, .45), 'M', .34)
    wing_skin(s, w, outline, veins, **more)
    return w


def feeler(s, pts, r, tip=None, feather=0, amp=1.0, i=0):
    pts = np.array(pts, float)
    e = s.add('HEAD', (1.3, -8.1, -3.0), pts.min(0) - 1.3, pts.max(0) + 1.3, 2, kind='SWAY', amp=amp, i=i, push=(0, -.75, 0))
    m, t = e.curve(pts, r)
    e.put(m, ('M', 'A', .0), lambda x, y, z: .22 + .10 * t, .04)
    if feather:
        k, t = e.curve(pts, (feather * .5, feather, feather * .8, .1), (1, 1, .22))
        e.put(k & ~m & (np.floor((e.Y + 20) / .5) % 2 == 0), 'M', lambda x, y, z: .52, .05)
    if tip: e.put(e.ball(*pts[-1], tip), 'A', .80, .03, glow=True)
    return e


def fae_butterfly():
    s = Set()
    fae_wing(s, (.9, 2.6, 2.4), (0, -33, -6), (0, -26, -4), (4, 31, 5), 0, [(0, 0), (2.6, -5.4), (7.4, -9.6), (11.6, -10.0), (12.6, -7.0), (11.0, -2.6), (7.6, .8), (3.2, 1.4)],
             [[(0, 0), (4.6, -4.4), (10.6, -8.8)], [(0, 0), (5.0, -2.8), (11.6, -5.6)], [(0, 0), (4.8, -.8), (9.6, -1.4)]], stripes=1, spots=((11.0, -8.6, .55, 'dot'), (11.6, -6.8, .5, 'dot'), (11.0, -5.0, .45, 'dot'), (10.2, -3.4, .4, 'dot'), (6.6, -5.2, 1.15, 'eye')))
    fae_wing(s, (.9, 4.2, 2.2), (0, -28, 6), (0, -21, 6), (-3, 26, 6), .55, [(0, 0), (3.6, -.4), (8.0, 1.0), (9.6, 4.6), (7.4, 8.6), (6.4, 10.6), (5.0, 8.4), (2.4, 5.4)],
             [[(0, 0), (4.4, 1.6), (8.8, 4.6)], [(0, 0), (3.8, 3.4), (6.8, 8.2)]], stripes=1, spots=((6.4, 4.4, 1.0, 'eye'), (8.6, 5.6, .42, 'dot'), (7.6, 7.4, .42, 'dot')))
    feeler(s, [(0, 0, 0), (.5, -2.4, -.8), (1.5, -4.6, -1.0), (2.5, -5.6, -.6)], (.24, .2, .18), .46)
    leaf_ear(s, (4.0, -3.7, .3), (-30, 8, 70), 4.0, 1.1, -.4, amp=.7)
    return s.pair()


def fae_dragonfly():
    s = Set()
    def blade(l, w, up): return [(0, 0), (l * .25, -w * .55 + up * .25), (l * .62, -w * .62 + up * .62), (l * .92, -w * .42 + up * .95), (l, up), (l * .90, w * .34 + up * .9), (l * .55, w * .42 + up * .55), (l * .2, w * .26 + up * .2)]
    def lines(l, w, up): return [[(0, 0), (l * .5, up * .5 - w * .18), (l * .95, up * .95 - w * .1)], [(0, 0), (l * .5, up * .5 + w * .16), (l * .86, up * .88 + w * .16)]]
    a = (14.6, 3.6, -5.4)
    fae_wing(s, (.8, 2.6, 2.6), (0, -27, 2), (0, -19, 0), (5, 26, 13), 0, blade(*a), lines(*a), alpha=.50, border=.36, speed=1.5, spots=((13.0, -5.4, .62, 'dot'),))
    b = (12.4, 3.4, 4.0)
    fae_wing(s, (.8, 4.0, 2.3), (0, -22, 8), (0, -15, 2), (-4, 22, 12), 1.5, blade(*b), lines(*b), alpha=.50, border=.36, speed=1.5, spots=((11.0, 3.2, .55, 'dot'),))
    feeler(s, [(0, 0, 0), (.2, -1.8, -.6), (.8, -3.2, -1.5)], (.2, .16, .14), .3)
    leaf_ear(s, (4.0, -3.7, .3), (-40, 8, 76), 5.0, 1.05, -.6, amp=.7)
    s.pair()
    # a slender tail like that of the insect
    def draw(p, i, t, r, m):
        p.put(m, 'M', lambda x, y, z: .46 + .10 * np.sin(y * 2.4), .05)
        p.put(m & (p.Y > 2.6) & (p.Y < 3.3), 'A', .66, .05, glow=True)
    tail(s, (0, 10.4, 1.7), 17, (.95, .62, .62, .60, .8), (58, 4, 4, 2, 0), draw, unit=3, room=.4, wag=4)
    return s.middle()


def fae_moth():
    s = Set()
    fae_wing(s, (.9, 2.4, 2.5), (0, -29, 2), (0, -24, -4), (4, 32, 7), 0, [(0, 0), (3.6, -4.6), (9.0, -6.6), (13.0, -5.2), (11.4, -2.2), (10.6, 1.4), (7.0, 3.2), (3.0, 2.2)],
             [[(0, 0), (5.0, -3.6), (12.0, -5.0)], [(0, 0), (5.4, -1.2), (10.6, -1.4)], [(0, 0), (4.6, 1.0), (8.6, 2.0)]], alpha=.96, border=.5, stripes=1, spots=((7.4, -2.6, 1.3, 'eye'),))
    # the hind wing ends in a long ribbon that flutters
    w = fae_wing(s, (.9, 4.6, 2.2), (0, -25, 8), (0, -19, 4), (-3, 28, 8), .6, [(0, 0), (4.4, .2), (7.8, 2.6), (7.6, 6.0), (5.6, 8.0), (3.6, 7.0), (1.6, 3.6)],
                 [[(0, 0), (4.2, 2.6), (6.6, 6.4)], [(0, 0), (3.0, 3.6), (4.6, 7.2)]], alpha=.96, border=.5, stripes=1, spots=((5.0, 4.2, .85, 'eye'),))
    prev = w
    for i in range(4):
        p = s.add('BODY', (5.7, 7.4, 0) if i == 0 else (0, 2.3, 0), (-1.6, -.3, -.4), (1.6, 3.0 + (.8 if i == 3 else 0), .4), 4, (0, 0, -10) if i == 0 else (0, 0, 5), 'CLOTH', prev, i=i, n=4, swing=.3, phase=i * 0 + 1)
        t = (i + p.Y / 2.3) / 4
        half = np.interp(t, (0, .35, .75, 1, 1.25), (.85, .55, .8, 1.0, 0))
        p.put((np.abs(p.X) < half) & (np.abs(p.Z) < .26) & (p.Y > -.25) & (p.Y < 2.4 + (.8 if i == 3 else 0)), ('M', 'A', np.clip(t, 0, .9)), lambda x, y, z: .54 - .18 * (np.abs(x) > half - .5), .05)
        prev = p
    feeler(s, [(0, 0, 0), (.9, -1.8, -1.0), (2.2, -3.2, -1.4), (3.6, -3.9, -1.2)], (.24, .2, .12), feather=.95)
    s.pair()
    fur_collar(s, y=-.8, rows=3, long=1.9, out=1.7, deep=1.05, tip='A', lock=1.35, v=.52)
    return s.middle()


# ---- revenants

def spine_bones(s, spikes=1.0):
    """The bones of the back come out."""
    for q in range(7):
        y = .8 + q * 1.62
        v = s.add('BODY', (0, y, 2.1), (-1.6, -.9, -.4), (1.6, 1.0, 2.8), 3, (-16, 0, 0), push=(0, 0, .95))
        v.put(v.ball(0, 0, .3, .85, .62, .8), 'M', lambda x, yy, z: .50 - yy * .10, .08)
        v.put((np.abs(v.Y) < .35) & (np.abs(v.X) < 1.4) & (v.Z < .4) & (v.Z > -.2), 'M', .46, .08)
        l = spikes * (1.5 - .10 * abs(q - 2))
        v.put((np.abs(v.X) < .32) & (np.abs(v.Y - .1 * v.Z) < .5 * (1 - (v.Z - .6) / l)) & (v.Z > 0) & (v.Z < .6 + l), 'M', lambda x, yy, z: .50 + .06 * z, .08)


def ribs(s, n=4, open_=.0):
    """A cage around the chest, away from the skin."""
    for q in range(n):
        y = 1.6 + q * 1.75
        w = (4.75, 4.95, 4.85, 4.5)[q]
        r = s.add('BODY', (0, y, 0), (-.5, -1.5, -4.5), (6, 2.5, 3.5), 4, grow=(1.16, 1, 1.32))
        end = .75 + .55 * q * (q > 1)
        m, t = r.curve([(.5, -.7, 2.6), (3.0, -.65, 2.75), (w, 0, 1.4), (w + .1, .55, -.7), (3.9, 1.0, -2.6), (2.2, 1.2, -3.05), (end, .9, -3.0)], (.42, .46, .50, .52, .50, .46, .36), (1, 1.25, 1))
        r.put(m, 'M', lambda x, yy, z: .54 - .10 * (r.Y > .6) + .06 * np.sin(t * 9) - .08 * (t > .93), .09)


def sternum(s):
    c = s.add('BODY', (0, 1.0, -2.95), (-1.2, -.8, -.6), (1.2, 6.4, .5), 3, grow=(1.16, 1, 1.32))
    w = np.interp(c.Y, (-.5, .6, 1.6, 4.8, 5.9), (.95, .8, .55, .62, .1))
    c.put((np.abs(c.X) < w) & (np.abs(c.Z) < .42) & (c.Y > -.5) & (c.Y < 5.9), 'M', lambda x, y, z: .52 - .10 * (np.abs(np.sin(y * 1.8)) < .25), .08)


def flame(s, bone, pivot, high, wide, i, rot=(0, 0, 0), amp=1.0, push=(0, -.7, 0), **more):
    p = s.add(bone, pivot, (-wide - .4, -high - .3, -wide - .4), (wide + .4, .5, wide + .4), 4, rot, 'FLAME', i=i, amp=amp, push=push, **more)
    t = np.clip(-p.Y / high, 0, 1)
    c = .32 * wide * np.sin(t * 5 + i * 1.7) * t
    r = np.hypot(p.X - c, p.Z - .5 * c) / (wide * np.sin(np.clip(t * .82 + .18, 0, 1) * np.pi) ** .75 * (1 - .25 * t) + .02)
    p.put((r < 1) & (p.Y < .3), 'A', lambda x, y, z: .80 - .46 * t + .22 * (1 - r) * (1 - t) - .10 * (r > .75), .10, glow=True)
    return p


def shard(s, bone, pivot, size, i, rot=(0, 0, 0), paint='M', glow=False, **more):
    p = s.add(bone, pivot, (-size, -size * 1.4, -size), (size, size * 1.4, size), 2, rot, 'FLOAT', i=i, **more)
    m, v = rock(p, (0, 0, 0), (size * .72, size * 1.3, size * .55), 31 + i, 9)
    p.put(m, paint, .52 + v * 1.3, .08, glow=glow)
    return p


def undead_crown():
    s = Set()
    ribs(s)
    s.pair()
    sternum(s)
    spine_bones(s, .5)
    c = s.add('HEAD', (0, 0, 0), (-5.6, -12.4, -5.6), (5.6, -6, 5.6), 4, (0, 0, 4), push=(0, -.5, 0), grow=(1.12, 1, 1.12))
    q = np.maximum(np.abs(c.X), np.abs(c.Z))
    side = np.where(np.abs(c.X) > np.abs(c.Z), c.Z, c.X)
    shell = (q > 4.5) & (q < 5.0)
    # a high point in the middle of every side and lower ones at its ends
    high = np.maximum(4.0 * np.clip(1 - np.abs(side) / 1.9, 0, 1), 2.6 * np.clip(1 - np.abs(np.abs(side) - 3.9) / 1.7, 0, 1))
    gap = (c.X > 1.6) & (c.Z < -1.2) & (c.Y < -7.4 + .5 * np.sin(c.X * 3 + c.Z * 2))
    m = shell & (c.Y < -6.6) & (c.Y > -8.3 - high) & ~gap
    c.put(m, OLDIRON, lambda x, y, z: .46 + .05 * (-8.3 - y), .10, soft=.2)
    c.put(m & ((c.Y > -7.1) | (np.abs(c.Y + 8.3) < .3)), OLDIRON, .66, .08)
    for x, z in ((0, -5), (0, 5), (5, 0), (-5, 0), (-3.5, -5)): c.put(c.ball(x, -7.75, z, .75 if z else .6, .75, .6 if z else .75) & (c.Y < -7.0), 'A', .74, .03, glow=True)
    # the piece that broke off still floats there
    for i, (x, y, z, h) in enumerate(((3.9, -9.6, -5.5, 2.2), (5.7, -9.0, -3.2, 1.7))):
        b = s.add('HEAD', (x, y, z), (-1.3, -h - .3, -.4), (1.3, 1, .4), 3, (0, 8 if i == 0 else 90, 14 - 26 * i), 'FLOAT', i=i, amp=.8, push=(.3, -.5, -.3))
        t = np.clip(-b.Y / h, 0, 1)
        b.put((np.abs(b.X) < 1.15 * (1 - t) + .05) & (b.Y < .7 + .2 * np.sin(b.X * 6)) & (np.abs(b.Z) < .3), OLDIRON, lambda xx, yy, zz: .56 + .06 * t, .10)
    # cold fire inside the crown
    for i, (x, z, h, w) in enumerate(((0, .4, 4.4, 1.5), (-2.1, 1.4, 3.0, 1.1), (2.0, 1.0, 3.2, 1.15), (.2, -1.9, 2.9, 1.1), (-.3, 3.0, 2.8, 1.0))): flame(s, 'HEAD', (x, -8.1, z), h, w, i)
    return s.middle()


def undead_flame():
    s = Set()
    # flames that sweep back like hair
    for i, (x, y, z, h, w, rx, rz) in enumerate(((1.4, -8.0, -2.4, 3.6, 1.25, -22, 8), (3.0, -7.9, -.6, 3.9, 1.2, -36, 18), (1.4, -8.1, 1.2, 5.4, 1.5, -34, 6), (3.2, -7.6, 2.6, 4.2, 1.2, -58, 20), (1.6, -6.4, 4.2, 4.4, 1.3, -82, 6))): flame(s, 'HEAD', (x, y, z), h, w, i, (rx, 0, rz))
    # the jaw: bone over the skin, with teeth
    j = s.add('HEAD', (0, 0, 0), (0, -4.4, -5.4), (5.4, .6, 1.2), 3, push=(.1, .1, -.6), grow=(1.13, 1, 1))
    m = (j.Z < -4.0) & (j.Z > -4.75) & (j.X < 4.6) & (j.Y > -1.1) & (j.Y < .35 - .06 * j.X) | (j.X > 4.0) & (j.X < 4.7) & (j.Z > -4.7) & (j.Z < .4) & (j.Y > -1.4 - .62 * np.maximum(0, j.Z + 2.6)) & (j.Y < .3 - .75 * np.maximum(0, j.Z + 2.6))
    j.put(m, 'M', lambda x, y, z: .52 - .07 * y, .09)
    j.put((np.abs(j.Z + 4.4) < .32) & (j.Y < -1.0) & (j.Y > -1.75) & (np.abs(j.X % 1.15 - .57) < .36) & (j.X < 3.6), 'M', .62, .06)
    # fire on the shoulders
    flame(s, 'LEFT_ARM', (1.3, -2.2, 0), 3.2, 1.25, 7, (0, 0, 14), grow=(1.1, 1.1, 1.1))
    flame(s, 'LEFT_ARM', (2.6, -1.9, 1.0), 2.3, .9, 8, (0, 0, 26), grow=(1.1, 1.1, 1.1))
    ribs(s, 3)
    s.pair()
    # the soul in the open chest
    c = s.add('BODY', (0, 3.6, -3.3), (-1.3, -1.4, -1.1), (1.3, 1.6, 1.1), 3, kind='FLOAT', i=2, amp=.5, push=(0, 0, -.95))
    d = np.sqrt((c.X / 1.05) ** 2 + (c.Y / 1.2) ** 2 + (c.Z / .85) ** 2)
    c.put(d < 1, 'A', lambda x, y, z: .98 - .42 * d, .06, glow=True)
    return s.middle()


def undead_guard():
    s = Set()
    # a broken horn on each side, one shorter than the other
    for sx, k in ((1, 1.0), (-1, .56)):
        h = horn(s, [(sx * 3.4, -6.8, -1.6), (sx * 5.2, -7.6, -1.8), (sx * 6.4, -9.4, -2.4), (sx * 6.2, -11.8, -3.0)], (1.1, 1.0, .75, .12), 'M', rings=7, push=(sx * .6, -.3, 0))
        if k < 1: h.cut(h.t > k + .03 * np.sin(h.Y * 9)); h.tone(h.t > k - .06, -.2)
    s.middle()
    # skulls on the shoulders, with light in their eyes
    k = s.add('LEFT_ARM', (1.5, -1.9, -.3), (-3, -3, -3.4), (3.4, 3.2, 3), 4, (2, -14, 10), grow=(1.2, 1.1, 1.24))
    k.put(k.ball(0, -.2, .3, 2.45, 2.1, 2.45) | k.box(-1.5, .4, -2.7, 1.5, 2.2, .6), 'M', lambda x, y, z: .53 - .04 * y, .09)
    eyes = k.ball(1.05, .15, -2.3, .72, .7, .9) | k.ball(-1.05, .15, -2.3, .72, .7, .9)
    k.cut(eyes | k.ball(0, 1.25, -2.8, .4, .5, .6) | (k.Y > 1.9) & (np.abs(k.X % .75 - .37) < .13) & (k.Z < -2.0) | (k.Y > .9) & (np.abs(k.X) < 2) & (np.abs(k.Z - .8) < 1.7))
    k.put((k.ball(1.05, .15, -1.7, .7, .7, .5) | k.ball(-1.05, .15, -1.7, .7, .7, .5)) & k.on, 'A', .74, .04, glow=True)
    ribs(s, 2)
    # plates on the forearms
    f = s.add('LEFT_ARM', (1, 5, 0), (.6, -.8, -2.8), (3.6, 5, 2.8), 4, grow=(1.18, 1, 1.18))
    f.put((f.X > 1.95) & (f.X < 2.75) & (np.abs(f.Z) < 1.9 - .22 * np.abs(f.Y - 1.6)) & (f.Y < 4.2), 'M', lambda x, y, z: .52 - .12 * (np.abs(np.sin(y * 1.9)) < .22), .10)
    s.pair()
    spine_bones(s, 1.45)
    # bits of bone that circle around
    for i in range(6):
        a = i * 60
        o = s.add('BODY', (0, (2.5, 6.0, 9.0)[i % 3], 0), (0, 0, 0), (.5, .5, .5), 4, (0, a, 0), 'FLOAT', i=i, amp=.9, speed=1.6)
        shard(s, 'BODY', (8.8 + (i % 2) * .8, 0, 0), 1.0, i, (20 * i, 30, 40), parent=o, amp=0, paint='M' if i % 3 else 'A', glow=i % 3 == 0)
    return s.middle()


# ---- stonekin

def stones(s, bone, pivot, rocks, unit=4, extra=None, grow=(1.18, 1.08, 1.22), rot=(0, 0, 0), **more):
    """Rocks that lie on each other: (x, y, z, rx, ry, rz, seed)."""
    r = np.array([k[:6] for k in rocks], float)
    p = s.add(bone, pivot, (r[:, :3] - r[:, 3:]).min(0) - .5, (r[:, :3] + r[:, 3:]).max(0) + .5, unit, rot, grow=grow, **more)
    for x, y, z, rx, ry, rz, seed in rocks:
        m, v = rock(p, (x, y, z), (rx, ry, rz), int(seed))
        p.put(m, 'M', .48 + v * 1.1, .12, soft=.16)
    if extra: extra(p)
    return p


def stone_crystal():
    s = Set()
    stones(s, 'LEFT_ARM', (1, 0, 0), [(.6, -1.3, 0, 2.9, 2.3, 2.8, 1), (1.5, .8, -.5, 1.9, 1.7, 2.0, 2)])
    for i, (x, y, z, l, r, rx, rz) in enumerate(((1.8, -2.6, .1, 5.2, .92, -10, 26), (.7, -2.9, 1.0, 3.8, .74, -34, 8), (2.8, -1.8, 1.1, 3.4, .66, -36, 52), (2.2, -2.2, -1.3, 3.0, .62, 30, 34), (.5, -2.8, -1.0, 2.5, .55, 24, 2))):
        crystal(s, 'LEFT_ARM', (1 + x, y, z), (rx, 0, rz), l, r, grow=(1.18, 1.08, 1.22))
    stones(s, 'LEFT_ARM', (1, 5, 0), [(1.5, 1.6, 0, 1.6, 2.3, 2.4, 5)], grow=(1.18, 1, 1.18))
    crystal(s, 'LEFT_ARM', (3.5, 6.6, .4), (0, 0, 62), 2.4, .52, grow=(1.18, 1, 1.18))
    # and some that break through the temples
    for i, (x, y, z, l, r, rx, rz) in enumerate(((3.3, -7.6, -1.4, 3.6, .7, 8, 24), (3.9, -7.0, .4, 2.8, .6, -24, 48), (2.0, -7.8, -.4, 2.4, .52, -12, 6))): crystal(s, 'HEAD', (x, y, z), (rx, 0, rz), l, r, push=(.4, -.75, 0))
    s.pair()
    # a ridge down the back
    for i, (x, y, l, r, rx, rz) in enumerate(((0, 2.2, 5.4, 1.0, -62, 0), (1.5, 3.8, 3.9, .78, -72, 22), (-1.6, 3.4, 4.2, .8, -66, -24), (.4, 5.6, 4.0, .82, -84, 4), (-1.0, 7.0, 2.9, .62, -92, -14), (1.2, 7.6, 2.5, .58, -96, 12))): crystal(s, 'BODY', (x, y, 1.9), (rx, 0, rz), l, r, unit=3, push=(0, 0, .95), by='pack')
    return s.middle()


def rune(p, u, v, kind):
    """Lines of a sign in two coordinates, about one and a half wide and two high."""
    a = np.abs
    if kind == 0: return (a(u) < .18) & (a(v) < 1.3) | (a(a(u) - .55 * (v + 1.3)) < .2) & (v < 0) & (v > -1.3) & (a(u) < .8)
    if kind == 1: return (a(a(u) + a(v) * .8 - .85) < .2) | (a(u) < .18) & (a(v) < .35)
    if kind == 2: return (a(u + .5) < .18) & (a(v) < 1.3) | (a(u - (v + .55) * .75) < .2) & (v > -1.25) & (v < .8) & (u > -.6) & (u < .8)
    return (a(u) < .18) & (a(v) < 1.3) | (a(a(v) - .55) < .17) & (a(u) < .7)


def slab(s, bone, pivot, w, h, d, kind, rot=(0, 0, 0), unit=3, seed=0, face=-1, **more):
    """A cut stone with a glowing sign on its front (-z)."""
    p = s.add(bone, pivot, (-w - .3, -h - .3, -d - .3), (w + .3, h + .3, d + .3), unit, rot, **more)
    q = np.maximum(np.maximum(np.abs(p.X) / w, np.abs(p.Y) / h) * 1.0, np.abs(p.Z) / d)
    cor = (np.abs(p.X) / w + np.abs(p.Y) / h < 1.62) & (q < 1)
    chip = SOFT[np.ix_(*[(np.arange(k) + 11 * seed + 3) % SOFT.shape[i] for i, k in enumerate(p.n)])] > .80
    cor &= ~(chip & (np.maximum(np.abs(p.X) / w, np.abs(p.Y) / h) > .72))
    p.put(cor, 'M', lambda x, y, z: .50 - .05 * y / h + .10 * (np.maximum(np.abs(x) / w, np.abs(y) / h) > .80), .12, soft=.16)
    k = min(w / 1.05, h / 1.7)
    line = rune(p, p.X / k, p.Y / k, kind)
    front = p.Z * -face < -d + .55 if face < 0 else p.Z > d - .55
    p.cut(cor & line & (p.Z < -d + .3))
    p.put(cor & line & (p.Z < -d + .75) & (p.Z >= -d + .3), 'A', .76, .03, glow=True)
    return p


def stone_rune():
    s = Set()
    slab(s, 'LEFT_ARM', (3.4, -.2, 0), 2.6, 3.0, .85, 0, (0, -90, 0), grow=(1.25, 1.08, 1.22))
    slab(s, 'LEFT_ARM', (1.2, -2.7, 0), 2.5, 2.4, .7, 1, (-90, 0, 0), seed=2, grow=(1.18, 1.12, 1.22))
    slab(s, 'LEFT_ARM', (3.5, 6.8, 0), 1.5, 2.4, .62, 2, (0, -90, 0), seed=4, grow=(1.18, 1, 1.18))
    # cheeks of stone
    slab(s, 'HEAD', (4.6, -2.0, -1.5), 1.9, 1.7, .5, 1, (0, -90, 0), seed=5, push=(.6, 0, 0))
    s.pair()
    slab(s, 'HEAD', (0, -6.9, -4.6), 1.9, 1.75, .62, 3, (-6, 0, 0), seed=6, push=(0, -.3, -.6))
    slab(s, 'BODY', (0, 3.4, -2.6), 2.5, 2.5, .62, 1, seed=7, grow=(1.1, 1, 1.38))
    slab(s, 'BODY', (0, 4.2, 2.6), 2.9, 3.4, .75, 0, (0, 180, 0), seed=8, push=(0, 0, .95), by='pack')
    # three small ones that float over the head
    for i in range(3):
        o = s.add('HEAD', (0, -11.6, 0), (0, 0, 0), (.5, .5, .5), 4, (0, i * 120, 0), 'FLOAT', i=i, amp=.8, speed=1.2, push=(0, -.6, 0))
        slab(s, 'HEAD', (0, 0, -4.6), .95, 1.35, .42, i, (8, 0, 0), unit=2, seed=9 + i, parent=o)
    return s.middle()


MOSSY, LEAFY = '6a8a34', '7ab03c'


def mossed(p, level=.0, thick=.72):
    """Moss on everything that looks up."""
    up = p.on & ~np.roll(p.on, 1, 1)
    grown = np.zeros_like(p.on)
    for k in range(3): grown |= np.roll(up, k, 1) & p.on
    wave = p.soft * 2.2 - 1.1
    p.put(grown & (p.Y < level + wave * 1.6), MOSSY, lambda x, y, z: .46 + .22 * (p.rough - .5) + .05, .10)
    # threads that hang down
    out = nd.binary_dilation(p.on, np.array([[[0, 1, 0]] * 1 + [[1, 1, 1]] + [[0, 1, 0]]] * 1).reshape(1, 3, 3) if False else nd.generate_binary_structure(3, 1)) & ~p.on
    col = (p.rough * 0 + np.take(p.rough, 0, 1)[:, None, :])
    p.put(out & (p.Y > level - 1.2) & (p.Y < level + 2.6 * col) & (col > .66), MOSSY, lambda x, y, z: .52 - .07 * (y - level), .12)


def mushroom(s, bone, pivot, high, r, rot=(0, 0, 0), i=0, **more):
    p = s.add(bone, pivot, (-r - .3, -high - r, -r - .3), (r + .3, .5, r + .3), 2, rot, 'SWAY', amp=.25, i=i, **more)
    p.put((np.hypot(p.X, p.Z) < .26 + .05 * p.Y / high) & (p.Y > -high) & (p.Y < .4), 'e8dcc0', .52, .06)
    d = np.hypot(p.X, p.Z)
    cap = (d < r) & (p.Y < -high + .25) & (p.Y > -high - r * .72 * np.sqrt(np.clip(1 - (d / r) ** 2, 0, 1)) - .1)
    p.put(cap, 'A', lambda x, y, z: .56 - .10 * d / r, .05, glow=True)
    p.put(cap & (((p.X * 1.9 + 7) % 1.3 < .42) & ((p.Z * 1.9 + 7.4) % 1.3 < .42)), 'ffffff', .5, 0, glow=True)
    return p


def stone_moss():
    s = Set()
    stones(s, 'LEFT_ARM', (1, 0, 0), [(.7, -1.2, 0, 3.0, 2.5, 3.0, 11), (1.7, 1.2, .4, 2.0, 2.0, 2.1, 12), (1.5, .4, -1.8, 1.5, 1.4, 1.3, 13)], extra=mossed)
    stones(s, 'LEFT_ARM', (1, 5, 0), [(1.4, 1.4, 0, 1.6, 2.2, 2.5, 15), (.2, 3.0, 1.2, 2.0, 1.4, 1.5, 16)], extra=lambda p: mossed(p, .2), grow=(1.18, 1, 1.18))
    s.pair()
    mushroom(s, 'LEFT_ARM', (2.4, -3.3, .8), 1.7, 1.25, (-6, 0, 14), 1, grow=(1.18, 1.08, 1.22))
    mushroom(s, 'LEFT_ARM', (3.6, -2.6, -.5), 1.2, .85, (10, 0, 30), 2, grow=(1.18, 1.08, 1.22))
    mushroom(s, 'RIGHT_ARM', (-2.2, -3.4, 1.0), 1.3, 1.0, (-10, 0, -10), 3, grow=(1.18, 1.08, 1.22))
    # a boulder on the back
    stones(s, 'BODY', (0, 3.4, 2.6), [(0, 0, .6, 3.8, 3.6, 2.2, 21), (-1.8, 3.2, .3, 2.3, 2.2, 1.6, 22), (2.0, 2.8, .2, 2.0, 2.0, 1.5, 23)], extra=lambda p: mossed(p, .4), grow=(1, 1, 1.28), by='pack')
    mushroom(s, 'BODY', (-1.6, .4, 4.4), 1.6, 1.05, (-38, 0, -14), 4, push=(0, 0, .95), by='pack')
    # moss like hair, with a sprout
    m = s.add('HEAD', (0, 0, 0), (-5, -9.6, -5), (5, -4, 5), 4, push=(0, -.7, 0), grow=(1.12, 1, 1.12))
    col = np.take(m.soft, 0, 1)[:, None, :]
    q = (np.abs(m.X) ** 9 + np.abs(m.Z) ** 9) ** (1 / 9)
    wave = .5 + .5 * np.sin(m.X * .9 + 1.3 * np.sin(m.Z * .7)) * np.cos(m.Z * .8 + .6)
    top = -8.55 - (.10 + .85 * wave) * np.clip(1.25 - (q / 4.9) ** 5, 0, 1)
    edge = np.where(np.abs(m.X) > np.abs(m.Z), m.Z + 3 * np.sign(m.X), m.X + 7 * np.sign(m.Z))
    low = -7.9 + 1.1 * np.sin(edge * 1.1) + .9 * np.sin(edge * 2.7 + 1) + 1.0 * (m.Z > 0)
    m.put((q < 4.95) & (m.Y > top) & ((m.Y < -8.45) | (q > 4.4) & (m.Y < low)), MOSSY, lambda x, y, z: .47 + .09 * (-8 - y) + .10 * wave, .20)
    for x, z, c in ((-2.4, -2.0, 'f4ecd0'), (2.6, 1.6, 'A'), (-1.8, 2.6, 'A'), (2.2, -3.0, 'f4ecd0')):
        m.put((np.abs(m.X - x) + np.abs(m.Z - z) < .8) & (m.Y > top - .5) & (m.Y < -8.6), c, .66, .05)
    t = s.add('HEAD', (.4, -8.3, -.6), (-3.4, -5.2, -1.4), (3.4, .6, 1.4), 3, kind='SWAY', amp=1.1, push=(0, -.75, 0))
    k, a = t.curve([(0, .4, 0), (.2, -1.6, 0), (-.1, -3.2, 0)], (.34, .3, .24))
    t.put(k, LEAFY, .40, .06)
    for sx, l in ((1, 2.9), (-1, 2.6)):
        k, a = t.curve([(0, -3.1, 0), (sx * l * .5, -4.3, 0), (sx * l, -3.9, 0)], (.3, 1.0, .1), (1, .75, .9))
        t.put(k & (np.abs(t.Z) < .8), LEAFY, lambda x, y, z: .54 + .12 * a - .12 * (np.abs(t.near) < .2), .06)
    return s.middle()


SETS = dict(tiefling=[devil_ram, devil_high, devil_back], triton=[triton_fins, triton_abyss, triton_coral], fae=[fae_butterfly, fae_dragonfly, fae_moth], revenant=[undead_crown, undead_flame, undead_guard], stonekin=[stone_crystal, stone_rune, stone_moss])
