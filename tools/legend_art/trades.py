"""What the people of the villages wear: the clothes of seven lands, the signs of fourteen trades and the badge of a master. Everything hangs on the bones head, hat (what one can take off) and body,
whose pivots are those of the game, so the living and the dead can wear the same. ragged: how torn it is (0 for the living)."""
from night import *

STRAW = ramp('4a3408 8a6414 c89c28 ecc850 fff0a0'); CANVAS = ramp('4a4438 80765e b2a688 d8ceb0 f6f0dc'); SOOT = ramp('0a0a0c 18181c 2a2a30 44444c 6a6a74'); WINE = ramp('24081e 4c1440 7c2864 a84888 d484b4'); CRIMSON = ramp('260608 581014 8e1c20 c03a34 e87e68'); BRICK = ramp('3a120c 6e281c 9c4430 c46a4c e4a080'); TWEED = ramp('1e140e 3e2a1c 60442e 866444 ae8c66')
WOOL = ramp('8a8478 b8b2a4 dcd8cc f4f2ea ffffff'); SKYGLASS = ramp('1c4a6a 3a86b4 80c4e4 d0f0ff ffffff'); PAPER = ramp('6a5838 a89060 d8c48c f0e4b8 fffae0'); STEELS = ramp('20262e 46525e 7c8a98 b4c0cc e8eef4')
wood = lambda s=1, b=0.55: charred(ramp('2a1a0c 4e3218 7a5228 a4763e cca064'), seed=s, base=b, rough=0.24, grain=(0.6, 3, 0.6))


def people(r, baby=False):
    """the bones of a villager that came back; grown up or small"""
    if baby:
        r.bone('head', None, (0, 8, 0)); r.bone('nose', 'head', (0, 9, -4)); r.bone('hat', 'head', (0, 12, 0)); r.bone('hat_rim', 'head', (0, 12.5, 0)); r.bone('body', None, (0, 5.25, 0))
        for s, side in ((-1, 'right'), (1, 'left')): r.bone(f'{side}_arm', None, (s * 3, 8.5, 0)); r.bone(f'{side}_leg', None, (s, 2.5, 0))
    else:
        r.bone('head', None, (0, 24, 0)); r.bone('hat', 'head', (0, 24, 0)); r.bone('body', None, (0, 24, 0))
        for s, side in ((-1, 'right'), (1, 'left')): r.bone(f'{side}_arm', None, (s * 5, 22, 0)); r.bone(f'{side}_leg', None, (s * 2, 12, 0))
    return r


# ---- the lands: (cloth, second cloth, sash)
LANDS = dict(plains=(ramp('231811 443126 684c3b 8f6f58 b99c82'), ramp('3a342a 6a604c 978a6e c2b594 e6dcc0'), LEATHER), desert=(ramp('5a4426 927244 c49e68 e6c894 f8e8c4'), ramp('5a2008 9c3c10 d4601c f28c40 ffc084'), ramp('4a1206 8a2a0c c44a18 ea7434 ffae74')), jungle=(ramp('2e2208 5a4412 8c6c20 ba9636 e2c464'), ramp('14240a 2a4814 487424 6ea43a a2d060'), ramp('24180a 463014 6c4c22 947038 bc9858')),
             savanna=(ramp('26060e 541020 862234 b4424c dc8078'), ramp('3a2806 70500e a47a1c d0a438 f2d070'), ramp('4a3a08 947418 d4ac30 f4d868 fff4b4')), snow=(ramp('6a6250 9c9278 c8bea0 e8e0c8 fffcee'), ramp('10282e 204850 38707a 5c9aa2 94c8cc'), ramp('2c1410 562a20 844434 ae6a54 d49c84')), swamp=(ramp('14160a 2a2e14 464a22 686c36 929654'), ramp('10200c 24421a 3e682a 60923e 92bc64'), ramp('20140c 402a1a 62442c 866446 ac8c68')),
             taiga=(ramp('4e4638 80745c b0a284 d8ccae f4ecd6'), ramp('14100e 2a221e 463a34 685850 90807a'), ramp('1c1a1e 38363e 585662 807e8c acaab8')))


def land(r, name, ragged=1.0, h='hat', seed=700):
    """tunic, skirt in four pieces, sleeves, sash, and what they put on their heads there"""
    main, second, sash = LANDS[name]; T = ragged; a = lambda s, **k: cloth(main, seed + s, **k); b = lambda s, **k: cloth(second, seed + 20 + s, **k); c = lambda s, **k: cloth(sash, seed + 40 + s, **k); B = 'body'
    r.c(B, a(1), (0, 19.0, 0.05), (8.15, 9.9, 5.5)); r.c(B, b(1), (0, 23.45, 0), (6.5, 1.3, 5.9)); [r.tilt(B, b(2 + q), (q * 0.5, 23.7, -2.85), (0, 0, q * -20), (-0.75, -7.2, -0.25), (1.5, 7.4, 0.5)) for q in (1, -1)]; r.c(B, c(1, base=0.55), (0, 14.1, 0), (8.45, 1.7, 5.9)); r.c(B, a(5), (0, 12.6, 0), (8.2, 1.9, 5.7))
    for q in (1, -1): r.tilt(B, a(6 + q, torn=2.6 * T, rise=1.6), (q * 2.25, 12.4, -2.9), (-3, 0, q * 3), (-1.95, -8.2 + 1.2 * (q > 0) * T, 0), (3.9, 8.2 - 1.2 * (q > 0) * T, 0), name=f'sway{1 if q > 0 else 2}'); r.tilt(B, a(9 + q, torn=2.8 * T), (q * 4.15, 12.4, 0), (0, q * 90, 0), (-2.9, -7.4, 0), (5.8, 7.4, 0))
    r.tilt(B, a(12, torn=2.6 * T), (0, 12.4, 2.95), (4, 0, 0), (-4.1, -8.4, 0), (8.2, 8.4, 0), name='sway3'); r.tilt(B, c(2, torn=1.2 * T), (1.7, 13.6, -3.05), (-2, 0, 5), (-0.85, -5.0, 0), (1.7, 5.0, 0), name='sway0')
    for s, side in ((-1, 'right'), (1, 'left')): L = 5.4 if s < 0 else 3.8; r.c(f'{side}_arm', a(14 + s, torn=1.8 * T), (s * 6, 24.1 - L / 2, 0), (4.15, L, 4.15)); r.c(f'{side}_arm', b(16 + s), (s * 6.05, 23.9, 0), (4.4, 0.8, 4.4))
    if name == 'desert': r.c(h, a(20), (0, 33.6, 0.2), (8.7, 1.9, 8.3)); r.c(h, c(4), (0, 32.3, 0.1), (9.0, 1.2, 8.7)); r.tilt(h, c(5), (0, 32.4, -4.3), (0, 0, 10), (-3.4, -0.5, -0.25), (6.8, 1.0, 0.5)); r.c(h, a(21, torn=1.6), (0, 29.6, 4.3), (8.7, 6.4, 0.7)); [r.c(h, a(22 + q, torn=1.8), (q * 4.3, 30.0, 1.9), (0.7, 5.6, 4.6)) for q in (1, -1)]; r.tilt(B, c(6, torn=1.4 * T), (-1.6, 13.6, -3.1), (-2, 0, -4), (-1.0, -6.6, 0), (2.0, 6.6, 0))
    if name == 'jungle':
        for i in range(7): x = i * 51.4; q = math.radians(x); r.tilt(h, frond(second, 740 + i), (4.0 * math.sin(q), 33.0, -3.9 * math.cos(q)), (24 if i % 2 else 40, -x, 0), (-1.1, -0.4, 0), (2.2, 4.0, 0))
        r.c(h, c(7), (0, 32.6, 0), (8.5, 0.9, 8.2)); [r.tilt(B, frond(second, 750 + i), (x, 23.6, z), (180 + a, ry, 0), (-1.5, 0, 0), (3.0, 4.6, 0)) for i, (x, z, a, ry) in enumerate(((-2.4, -2.9, 14, 0), (2.6, -2.9, 12, 0), (0, 3.0, -14, 0), (-3, 3.0, -12, 0), (3, 3.0, -12, 0)))]
    if name == 'savanna':
        r.c(h, c(7), (0, 31.9, 0), (8.5, 0.8, 8.2)); [r.c(h, skin(m, 760 + i, base=0.6), ((i - 2) * 1.7, 31.9, -4.25), (0.9, 1.1, 0.6)) for i, m in enumerate((second, CRIMSON, second, CRIMSON, second))]; r.tilt(h, plume(second, 765), (3.4, 32.2, 2.6), (-24, -30, -24), (-0.8, 0, 0), (1.6, 5.0, 0))
        [r.c(B, skin(m, 770 + i, base=0.6), ((i - 2) * 1.25, 22.2 - 0.9 * (2 - abs(i - 2)), -3.1), (0.85, 0.95, 0.5)) for i, m in enumerate((second, sash, CRIMSON, sash, second))]
    if name == 'snow': r.c(h, b(8), (0, 33.7, 0.1), (8.6, 2.0, 8.2)); r.c(h, fluff(main, 780), (0, 32.5, 0), (9.4, 1.7, 9.0)); [r.c(h, fluff(main, 781 + q), (q * 4.4, 30.4, 0.4), (1.1, 3.6, 3.4)) for q in (1, -1)]; r.c(h, fluff(main, 784), (0, 35.3, 0.1), (2.1, 1.7, 2.1)); r.c(B, fluff(main, 785), (0, 23.6, 0), (8.2, 1.9, 6.6)); r.c(B, fluff(main, 786), (0, 12.2, 0), (8.8, 1.3, 6.4)); [r.c(f'{side}_arm', fluff(main, 787), (s * 6, 18.9 if s < 0 else 20.4, 0), (4.7, 1.2, 4.7)) for s, side in ((-1, 'right'), (1, 'left'))]
    if name == 'swamp':
        r.c(h, cloth(second, 790, torn=1.6), (0, 33.3, 0.3), (8.7, 2.6, 8.3)); r.c(h, cloth(second, 791), (0.4, 34.5, 0.3), (6.4, 0.8, 6.2)); [r.tilt(h, cloth(second, 792 + i, torn=1.6), (x, 32.8, z), (0, ry, 0), (-0.9, -L, 0), (1.8, L, 0)) for i, (x, z, ry, L) in enumerate(((-3.0, 4.4, 0, 6), (0.4, 4.5, 0, 7.4), (3.0, 4.4, 0, 5), (4.4, 1.4, 90, 5), (-4.4, 0.6, 90, 6)))]
        r.c(h, skin(ramp('6a2a5a a85090 e08ac4 ffc8ea'), 795, base=0.65), (-2.4, 35.2, -1.8), (1.3, 0.9, 1.3)); r.c(B, cloth(second, 796, torn=2.2), (-2.4, 22.6, 0), (3.6, 3.4, 6.2))
    if name == 'taiga': r.c(h, fluff(second, 800), (0, 33.6, 0.2), (8.8, 2.4, 8.4)); r.c(h, fluff(second, 801), (0, 34.9, 0.3), (6.6, 0.8, 6.4)); r.tilt(h, fluff(second, 802), (2.6, 32.8, 4.4), (-28, 14, 0), (-1.0, -5.4, -0.9), (2.0, 5.4, 1.8)); r.c(B, fluff(second, 804), (0, 23.4, 0), (8.3, 1.7, 6.5)); [r.c(B, fluff(second, 805 + q, torn=1.0), (q * 3.1, 18.6, 0), (2.4, 8.0, 6.1)) for q in (1, -1)]
    return r


def fluff(colours, seed=1, torn=0.5, base=0.62):
    def m(f):
        q = f.x + f.z if f.side not in 'ud' else f.x + 5 * np.floor(f.z * 1.2); n = noise(np.stack([q, f.y * 0.5, 0 * q], -1), 0.7, seed); rgb, a, _ = tone(f, base + 0.34 * (n - 0.5) + 0.2 * (f.t - 0.5), colours, ao=0.05)
        if f.side not in 'ud': a = np.where(f.y - f.lo[1] < torn * n, 0.0, a)
        return rgb, a, None
    return m


def frond(colours, seed=1, base=0.55):
    def m(f):
        x = np.abs(2 * f.u - 1); v = 1 - f.v; w = np.sin(np.clip(v * 0.97 + 0.03, 0, 1) ** 0.75 * math.pi); t = base + 0.12 * (0.5 - v) - 0.1 * ((v * f.size[1] * 1.1 - x * 0.8) % 1 < 0.22) + 0.2 * (x < 1.1 / f.w); return tone(f, t, colours, ao=0)[0], np.where(x < w, 255.0, 0), None
    return m


def plume(colours, seed=1, base=0.55):
    def m(f):
        x = np.abs(2 * f.u - 1); w = np.sin(np.clip((1 - f.v) * 1.05, 0, 1) ** 0.7 * math.pi) * 0.95 + 0.08; t = base + 0.2 * (x < 1.2 / f.w) + 0.12 * ((f.v * 9 + x * 1.4) % 1 < 0.3); return tone(f, t, colours, ao=0)[0], np.where(x < w, 255.0, 0), None
    return m


def straw(seed=1, base=0.6, torn=0.0):
    """plaited"""
    def m(f):
        a, b = (f.i, f.j) if f.side != 'x' else (f.j, f.i); t = base + 0.1 * (((a // 2 + b // 2) % 2) - 0.5) + 0.16 * (noise(f.p, 1.8, seed) - 0.5); rgb, al, _ = tone(f, t, STRAW, ao=0.1)
        if torn and f.side in 'ud': al = np.where((f.edge / f.k < torn * noise(f.p, 0.8, seed + 1)), 0.0, al)
        return rgb, al, None
    return m


TRADES = 'armorer butcher cartographer cleric farmer fisherman fletcher leatherworker librarian mason nitwit shepherd toolsmith weaponsmith'.split()


def apron(r, mat, strap, T=1.0, top=20.6, w=6.2, long=6.4):
    r.c('body', mat(0), (0, (top + 14.8) / 2, -3.1), (w * 0.72, top - 14.8, 0.6)); r.c('body', mat(1), (0, 13.9, -3.15), (w + 0.4, 2.4, 0.7)); r.tilt('body', mat(2), (0, 12.9, -3.25), (-4, 0, 0), (-w / 2, -long, 0), (w, long, 0), name='sway_apron'); [r.tilt('body', strap, (q * w * 0.33, top, -3.1), (0, 0, q * 9), (-0.35, -0.2, -0.25), (0.7, 24.2 - top, 0.5)) for q in (1, -1)]; r.c('body', strap, (0, 14.4, 0), (8.6, 0.7, 6.3))


def trade(r, name, ragged=1.0, h='hat'):
    B, H, T = 'body', 'head', ragged; le = lambda s, c=LEATHER, b=0.5: leather(c, 820 + s, base=b); cl = lambda c, s, **k: cloth(c, 840 + s, **k); st = lambda s, b=0.58: metal(STEELS, 860 + s, base=b); gold = metal(BRASS, 870)
    if name == 'armorer':
        # a mask for the forge, pushed up; a heavy apron; tongs
        r.c(h, le(1), (0, 32.2, 0.1), (8.7, 1.1, 8.4)); q = r.tilt(h, st(1), (0, 32.4, -4.3), (-38, 0, 0), (-3.9, -1.4, -0.7), (7.8, 5.2, 1.0)); r.c(q, void, (0, 34.0, -5.05), (5.4, 0.8, 0.2)); r.c(q, st(2, 0.75), (0, 32.0, -5.05), (0.8, 2.2, 0.3)); [r.c(q, st(3, 0.7), (s * 3.3, 35.4, -5.05), (0.6, 0.6, 0.3)) for s in (1, -1)]; [r.c(h, st(4), (s * 4.4, 32.4, -2.6), (0.6, 1.7, 1.7)) for s in (1, -1)]
        apron(r, lambda i: le(5 + i, ramp('1c100a 38200f 5a361b 7e5230 a67a50')), le(9, b=0.3)); q = r.tilt(B, wood(3), (4.4, 13.6, -1.6), (0, 0, 8), (-0.35, -4.2, -0.35), (0.7, 5.0, 0.7)); r.c(q, st(6), (4.4, 14.6, -1.6), (1.2, 1.5, 2.8))
    if name == 'butcher':
        r.c(h, cl(CRIMSON, 1), (0, 32.0, 0), (8.6, 1.8, 8.3)); r.c(h, cl(CANVAS, 2, base=0.7), (0, 33.6, 0), (8.2, 1.6, 7.9)); r.c(h, cl(CRIMSON, 3), (3.0, 31.7, 4.5), (1.6, 1.3, 0.9)); r.tilt(h, cl(CRIMSON, 4, torn=1.0), (3.0, 31.6, 4.8), (12, 0, 12), (-0.6, -3.6, 0), (1.2, 3.6, 0))
        apron(r, lambda i: cl(CANVAS, 5 + i, base=0.72, torn=1.6 * T if i == 2 else 0, stripes=(CRIMSON, 0.6, 2.6) if i == 1 else None), cl(CRIMSON, 8)); q = r.tilt(B, wood(4), (-4.5, 14.2, -1.4), (0, 0, -8), (-0.35, -0.4, -0.35), (0.7, 2.6, 0.7)); r.c(q, st(7, 0.7), (-4.5, 12.4, -1.9), (0.35, 3.0, 3.2))
    if name == 'cartographer':
        r.c(H, gold, (2.05, 29.0, -4.35), (2.7, 2.7, 0.5)); r.c(H, jewel(SKYGLASS), (2.05, 29.0, -4.5), (1.7, 1.7, 0.4)); r.tilt(H, gold, (3.3, 28.0, -4.2), (0, 0, 6), (-0.15, -4.4, -0.15), (0.3, 4.6, 0.3)); r.c(H, gold, (4.1, 29.4, -2.4), (0.4, 0.5, 4.0))
        for i, (x, a) in enumerate(((-1.6, 22), (0.6, 14))): q = r.tilt(B, skin(PAPER, 881 + i, base=0.65), (x, 14.6, 3.8), (6, 0, a), (-0.85, 0, -0.85), (1.7, 9.4, 1.7)); r.c(q, cl(CRIMSON, 9), (x, 19.6, 3.8), (1.95, 0.9, 1.95)); r.c(q, skin(PAPER, 885, base=0.35), (x, 24.1, 3.8), (0.9, 0.2, 0.9))
        r.tilt(B, le(10), (0, 18.6, -3.05), (0, 0, 34), (-5.4, -0.45, -0.2), (10.8, 0.9, 0.4)); r.c(B, gold, (-2.6, 16.4, -3.3), (1.7, 1.7, 0.4)); r.c(B, jewel(PAPER), (-2.6, 16.4, -3.5), (1.0, 1.0, 0.3))
    if name == 'cleric':
        # a stole with golden ends, a hood that lies on the shoulders, a band on the brow
        r.c(h, gold, (0, 31.6, 0), (8.45, 0.8, 8.15)); r.c(h, jewel(ramp('4a0a3a 98207a e050b8 ffa8e8')), (0, 31.7, -4.3), (1.2, 1.4, 0.5)); r.c(B, cl(WINE, 11), (0, 23.9, 0.7), (7.6, 1.7, 7.0)); r.c(B, cl(WINE, 12), (0, 22.7, 3.4), (6.4, 3.0, 1.6))
        for q in (1, -1): r.tilt(B, cl(WINE, 13 + q, torn=1.2 * T), (q * 2.1, 23.2, -3.25), (0, 0, q * -1.5), (-1.0, -14.6, 0), (2.0, 14.6, 0)); r.tilt(B, metal(BRASS, 875), (q * 2.1, 23.2, -3.35), (0, 0, q * -1.5), (-1.0, -12.9, 0), (2.0, 1.0, 0)); q2 = r.tilt(B, metal(BRASS, 876), (q * 2.25, 18.0, -3.4), (0, 0, 45), (-0.55, -0.55, -0.1), (1.1, 1.1, 0.25)); r.c(q2, cl(WINE, 16), (q * 2.25, 18.0, -3.55), (0.4, 0.4, 0.2))
    if name == 'farmer':
        r.c(h, straw(890, torn=0.7 * T), (0, 31.9, 0), (15.4, 0.6, 11.4)); r.c(h, straw(891, torn=0.7 * T), (0, 31.95, 0), (11.4, 0.6, 15.4)); r.c(h, straw(892), (0, 31.9, 0), (13.4, 0.5, 13.4)); r.c(h, straw(893), (0, 33.6, 0), (8.9, 2.9, 8.7)); r.c(h, straw(894, 0.7), (0, 35.3, 0), (6.8, 0.8, 6.6)); r.c(h, cl(BRICK, 15), (0, 32.8, 0), (9.2, 1.0, 9.0)); [r.tilt(h, ear(), (4.7, 32.8, -1.8 + i * 0.9), (-18 + 14 * i, 0, -16), (-0.35, 0, -0.35), (0.7, 3.6 - 0.5 * i, 0.7)) for i in range(2)]
        r.tilt(B, le(12), (0, 18.2, -3.05), (0, 0, -32), (-5.2, -0.4, -0.2), (10.4, 0.8, 0.4)); r.c(B, cl(CANVAS, 17), (4.7, 12.6, 0), (1.9, 3.8, 3.6)); r.c(B, cl(CANVAS, 18, base=0.35), (4.8, 14.4, 0), (2.1, 0.7, 3.9)); [r.tilt(B, ear(), (4.7, 14.2, z), (z * 14, 0, -8), (-0.3, 0, -0.3), (0.6, 2.6, 0.6)) for z in (-0.9, 0.1, 1.0)]
    if name == 'fisherman':
        r.c(h, cl(TWEED, 21), (0, 32.0, 0), (12.4, 0.6, 12.0)); r.c(h, cl(TWEED, 22), (0, 33.6, 0), (8.8, 2.8, 8.5)); r.c(h, cl(ramp('5a2c08 9c5814 d48a2c f4b85c'), 23), (0, 32.7, 0), (9.1, 1.0, 8.8)); r.tilt(h, plume(CRIMSON, 24), (-4.7, 32.6, 0.4), (0, 90, 0), (-0.6, 0, 0), (1.2, 2.6, 0)); r.tilt(h, st(8), (4.7, 33.2, -1.4), (0, 0, 0), (-0.15, -1.6, -0.2), (0.3, 1.6, 0.4)); r.c(h, st(9), (4.7, 31.7, -1.0), (0.3, 0.4, 1.1))
        r.tilt(B, le(14), (0, 18.4, -3.05), (0, 0, 32), (-5.3, -0.4, -0.2), (10.6, 0.8, 0.4)); f = r.tilt(B, skin(ramp('1c3240 3a6478 6ca0b0 b0d4d8 f0fafa'), 893, base=0.55), (-4.6, 13.8, -1.0), (0, 0, 0), (-0.5, -4.4, -1.1), (1.0, 4.2, 2.2)); r.c(f, skin(ramp('1c3240 3a6478 6ca0b0 b0d4d8'), 894, base=0.4), (-4.6, 8.9, -1.0), (0.4, 1.6, 2.8)); r.c(f, void, (-4.6, 12.6, -1.5), (1.15, 0.4, 0.4))
    if name == 'fletcher':
        r.c(h, cl(ramp('10240e 22441c 3c6a30 60924e 94bc7c'), 25), (0, 32.3, 0), (9.0, 1.4, 9.4)); r.c(h, cl(ramp('10240e 22441c 3c6a30 60924e 94bc7c'), 26), (0, 33.6, 0.6), (7.8, 1.6, 7.4)); r.tilt(h, cl(ramp('10240e 22441c 3c6a30 60924e 94bc7c'), 27), (0, 32.1, -4.6), (10, 0, 0), (-3.0, -0.3, -2.2), (6.0, 0.6, 2.6)); r.tilt(h, plume(WOOL, 28, 0.7), (4.3, 32.9, 0.2), (-38, -70, -8), (-1.0, 0, 0), (2.0, 6.6, 0))
        q = r.tilt(B, le(16), (1.6, 14.6, 4.1), (0, 0, 20), (-1.3, 0, -1.2), (2.6, 7.6, 2.4)); r.c(q, le(17, b=0.72), (1.6, 21.9, 4.1), (2.9, 0.7, 2.7)); [(r.c(q, wood(5 + i), (1.6 + x, 23.4, 4.1 + z), (0.35, 2.8, 0.35)), r.c(q, plume(c, 30 + i), (1.6 + x, 24.6, 4.1 + z), (1.0, 1.7, 0))) for i, (x, z, c) in enumerate(((-0.6, -0.4, WOOL), (0.6, -0.2, CRIMSON), (0, 0.6, WOOL)))]; r.tilt(B, le(18), (0, 18.6, -3.05), (0, 0, -34), (-5.4, -0.45, -0.2), (10.8, 0.9, 0.4))
    if name == 'leatherworker':
        apron(r, lambda i: le(20 + i, ramp('2c1408 5a2c12 8c4a20 b87038 e0a066')), le(24, b=0.3)); r.c(B, le(25, b=0.3), (1.2, 12.4, -3.5), (2.6, 2.2, 0.5)); [r.c(B, st(10 + i), (0.6 + i * 0.7, 13.9, -3.6), (0.35, 1.5, 0.35)) for i in range(3)]; q = r.tilt(B, le(26, ramp('4a2c1a 85583a b88860 e0bc94')), (-4.6, 14.0, 0.4), (0, 0, -4), (-0.7, -4.6, -1.7), (1.4, 4.8, 3.4)); r.c(q, le(27, b=0.4), (-4.6, 13.2, 0.4), (1.6, 0.6, 3.6)); r.c(h, le(28), (0, 31.8, 0), (8.45, 1.0, 8.15))
    if name == 'librarian':
        # an open book against the rain, and spectacles
        q = r.tilt(h, cl(CRIMSON, 31, base=0.55), (0, 34.6, 0), (0, 0, 13), (-0.2, -0.3, -4.6), (6.0, 0.6, 9.2)); q2 = r.tilt(h, cl(CRIMSON, 32, base=0.55), (0, 34.6, 0), (0, 0, -13), (-5.8, -0.3, -4.6), (6.0, 0.6, 9.2)); r.c(q, skin(PAPER, 895, base=0.7), (2.8, 34.05, 0), (5.2, 0.6, 8.4)); r.c(q2, skin(PAPER, 896, base=0.7), (-2.8, 34.05, 0), (5.2, 0.6, 8.4)); r.c(h, gold, (0, 34.9, 0), (1.0, 0.6, 9.4)); r.tilt(h, cl(ramp('4a3a08 947418 d4ac30 f4d868'), 33, torn=0.8), (0.4, 34.4, -4.7), (0, 0, 3), (-0.4, -3.2, 0), (0.8, 3.2, 0))
        for s in (1, -1): r.c(H, gold, (s * 2.0, 28.8, -4.3), (2.6, 2.3, 0.4)); r.c(H, jewel(SKYGLASS), (s * 2.0, 28.8, -4.42), (1.8, 1.5, 0.35)); r.c(H, gold, (s * 4.05, 29.2, -2.2), (0.3, 0.4, 4.2))
        r.c(B, cl(CANVAS, 34, base=0.7), (0, 22.9, -3.0), (3.2, 1.6, 0.8)); r.tilt(B, cl(CANVAS, 35, base=0.7, torn=1.4 * T), (0, 22.4, -3.3), (0, 0, 3), (-1.3, -5.2, 0), (2.6, 5.2, 0)); q = r.tilt(B, cl(ramp('0c1a3a 1c3468 345c9c 6090c8'), 36), (-4.7, 14.0, -0.2), (0, 0, -3), (-0.75, -3.6, -1.4), (1.5, 3.7, 2.8)); r.c(q, skin(PAPER, 897, base=0.65), (-4.7, 12.2, -0.4), (1.0, 3.2, 2.8))
    if name == 'mason':
        apron(r, lambda i: cl(SOOT, 37 + i, base=0.55, torn=1.4 * T if i == 2 else 0), cl(CANVAS, 40, base=0.7)); r.c(B, cl(CANVAS, 41, base=0.72), (0, 14.2, 0), (8.9, 1.3, 6.6)); q = r.tilt(B, wood(8), (4.7, 13.8, -1.2), (0, 0, 6), (-0.35, -0.2, -0.35), (0.7, 2.0, 0.7)); r.c(q, st(12, 0.7), (4.7, 12.0, -1.2), (0.4, 3.0, 2.2)); r.c(B, skin(BRICK, 898, base=0.6), (-4.8, 12.6, 0.2), (1.7, 1.7, 3.0)); r.c(h, cl(CANVAS, 42), (0, 32.6, 0), (8.6, 2.2, 8.3)); r.c(h, cl(CANVAS, 43), (0, 33.9, 0), (6.8, 0.8, 6.6))
    if name == 'nitwit':
        g = ramp('0e2410 1f481f 3a7236 62a058 9ccc88'); r.tilt(B, cl(g, 44, torn=2.0 * T), (0, 23.0, -3.15), (0, 0, -3), (-2.6, -9.0, 0), (5.2, 9.0, 0)); r.c(B, cl(g, 45), (0, 23.5, 0), (7.2, 1.6, 6.4)); r.tilt(h, wood(9), (1.0, 33.6, 0.4), (-8, 0, -12), (-0.3, 0, -0.3), (0.6, 2.6, 0.6)); q = r.tilt(h, straw(899), (0.2, 34.0, 0.4), (0, 0, 5), (-2.6, 0, -2.6), (5.2, 1.0, 5.2)); r.c(q, straw(900, 0.4), (0.2, 35.1, 0.4), (3.6, 0.4, 3.6)); [r.c(q, skin(ramp('8aa0a8 b8d0d4 e0f0f0 ffffff'), 901, base=0.6), (0.2 + x, 35.5, 0.4 + z), (1.3, 1.1, 1.3)) for x, z in ((-0.7, 0.4), (0.8, -0.2))]
    if name == 'shepherd':
        r.c(h, cl(BRICK, 46), (0, 32.3, 0), (11.4, 0.7, 11.0)); r.c(h, cl(BRICK, 47), (0, 33.7, 0), (8.8, 2.4, 8.5)); r.c(h, cl(ramp('140c0a 2c1c18 48302a 68483e'), 48), (0, 33.0, 0), (9.1, 0.8, 8.8)); r.c(B, fluff(WOOL, 902, base=0.72), (0, 23.7, 0), (7.6, 2.2, 6.9)); r.tilt(B, fluff(WOOL, 903, torn=0.9, base=0.72), (2.0, 22.8, -3.4), (0, 0, 5), (-1.1, -6.4, -0.4), (2.2, 6.6, 0.8)); [r.tilt(B, st(14 + i, 0.7), (-4.6, 13.8, -1.0), (a, 0, 0), (-0.2, -4.0, -0.35), (0.4, 4.2, 0.7)) for i, a in enumerate((8, -8))]; r.c(B, le(30, b=0.35), (-4.6, 13.9, -1.0), (0.8, 1.5, 1.8))
    if name == 'toolsmith':
        apron(r, lambda i: cl(SOOT, 50 + i, base=0.62), le(31)); [r.c(B, le(32, b=0.6), (x, 12.6, -3.6), (1.7, 2.0, 0.5)) for x in (-1.6, 1.6)]; q = r.tilt(B, wood(10), (-1.6, 13.0, -3.6), (0, 0, 8), (-0.3, 0, -0.3), (0.6, 3.2, 0.6)); r.c(q, st(16), (-1.6, 16.3, -3.6), (2.6, 0.9, 0.8)); r.tilt(B, st(17), (1.6, 13.0, -3.6), (0, 0, -8), (-0.3, 0, -0.2), (0.6, 3.4, 0.4)); r.tilt(h, le(33), (0, 32.0, 0), (0, 0, -4), (-4.25, -0.5, -4.1), (8.5, 1.0, 8.2)); [r.c(h, st(18), (s * 1.5, 32.5, -4.4), (2.2, 1.8, 0.7)) for s in (1, -1)]; [r.c(h, jewel(AMBERS), (s * 1.5, 32.5, -4.65), (1.4, 1.1, 0.4)) for s in (1, -1)]
    if name == 'weaponsmith':
        apron(r, lambda i: cl(SOOT, 54 + i, base=0.5, torn=1.0 * T if i == 2 else 0), le(35, b=0.35)); r.c(H, le(36, SOOT), (-2.0, 28.9, -4.15), (2.5, 2.1, 0.5)); r.tilt(H, le(37, SOOT), (-0.6, 29.8, -4.1), (0, 0, 12), (-3.5, -0.3, -0.2), (7.6, 0.6, 0.4)); [r.tilt(H, le(38, SOOT), (s * 4.08, 30.4, 0), (s * 0, 0, 0), (-0.15, -0.3, -4.0), (0.3, 0.6, 8.0)) for s in (1, -1)]
        q = r.tilt(B, st(19, 0.66), (0.4, 17.4, 3.9), (0, 0, 32), (-0.75, -8.6, -0.2), (1.5, 9.4, 0.4)); r.c(q, gold, (0.4, 18.4, 3.9), (4.0, 0.8, 0.9)); r.c(q, le(39), (0.4, 20.2, 3.9), (0.7, 2.8, 0.7)); r.c(q, gold, (0.4, 21.9, 3.9), (1.1, 0.9, 1.1)); r.tilt(B, le(40), (0, 18.6, -3.05), (0, 0, 34), (-5.4, -0.45, -0.2), (10.8, 0.9, 0.4))
    return r


AMBERS = ramp('5a2c04 b06c10 f0ac30 ffe08c')


def jewel(colours, base=0.6):
    def m(f): t = base + 0.3 * (0.5 - f.v) + 0.2 * (0.5 - f.u); rgb, a, _ = tone(f, t, colours, ao=0); return np.where(((f.u < 0.4) & (f.v < 0.35))[..., None], 255.0, rgb), a, None
    return m


def ear():
    """wheat"""
    def m(f): t = 0.6 + 0.2 * ((f.y * 2) % 1 < 0.4) + 0.1 * f.t; return tone(f, t, STRAW, ao=0)[0], np.where((f.t > 0.4) | (np.abs(f.u - 0.5) < 0.2), 255.0, 0), None
    return m


LEVELS = dict(stone=ramp('2e2e30 58585c 88888e b8b8c0'), iron=ramp('4a4e54 868c94 c0c6cc f4f8fa'), gold=ramp('6a4208 c08414 f8c838 fff4a4'), emerald=ramp('06401c 0f8a3c 3cdc74 c0ffd8'), diamond=ramp('0a4a58 1ca4b4 64ecec e0ffff'))


def badge(r, level, at=(0, 14.15, -3.75), k=1.0):
    """the buckle of a master"""
    x, y, z = at; r.c('body', metal(BRASS, 950), (x, y, z), (2.7 * k, 2.3 * k, 0.5)); r.tilt('body', jewel(LEVELS[level]), (x, y, z - 0.2), (0, 0, 45), (-0.75 * k, -0.75 * k, -0.2), (1.5 * k, 1.5 * k, 0.4)); return r
