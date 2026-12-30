"""The people of the villages and the trader who walks from one to the next. The bodies are here; the clothes of the lands, the signs of the trades and the badges are those of trades.py,
whole this time: whoever came back wears the same in rags."""
from wild import *
from wild_cow import F
import trades, zombie_villagers as zv
from trades import LANDS, TRADES, LEVELS
R = ramp; BLACK = flat('0c0a0c')

FACES = dict(plains=(R('4a2618 7e4a32 b87a56 dca27c f2c8a4 ffe6cc'), R('1c100a 3a2214 5e3a22 86583a'), '1c4a1a 2f7a2c 58b04c a8e08c'), desert=(R('2e160c 5a301c 8a5232 b47850 d8a078 f0c8a0'), R('0a0808 1a1412 2e2420 463832'), '2a1608 5a3214 8e5a28 c89050'), jungle=(R('341a0e 663a20 9a6238 c48a58 e4b480 f8d8ac'), R('0c0a08 201a14 3a2e24 584838'), '1c3a0c 3c701c 70a838 b8e07c'),
             savanna=(R('200e08 422214 6a3c24 925c3c b88260 daac88'), R('080606 141010 241e1c 3a322e'), '241208 4a2a10 7c4c20 b8804a'), snow=(R('6a3a30 a4685a d89c8a f2c4b2 fce2d6 fff4ee'), R('6a4a1c a8803a d8b468 f4dca0'), '143a6a 2a6cac 5ca8e4 b4e0ff'), swamp=(R('3a2a1a 6a5236 9e8258 c6aa7e e2ccA4'.lower()), R('14160e 2a2c1e 464834 686a50'), '3a3a0c 6c6c1c a4a43c dcdc88'), taiga=(R('5a2e24 92584a c88a74 eab49c f8d8c4 fff0e4'), R('3a140a 6e2c14 a44c24 d0783c'), '0c3a3a 1c6c6a 48a8a0 a4e4dc'))
SHIRT = R('5a5244 8c8270 beb39c e2dac6 f8f3e6'); TROUS = R('1c1814 342c26 524840 72665a 968878'); BOOT = R('140c08 2c1c12 4a3220 6c4c32 90704e')


def face(r, s, h='head', old=True):
    """a long, kind face: high forehead, thick brows, eyes with lids, the nose of the family"""
    skn, hair, eyes = s['face']; K = lambda n=0, **k: coat(skn, seed=23 + n, base=0.62, soft=0.05, **k); B = lambda n=0: coat(hair, seed=43 + n, base=0.5); lip = solid(s.get('lip', R('5a241e 8c463a b87060 dc9c88')), base=0.55)
    r.c(h, K(), (0, 30.8, 0.2), (7.7, 5.8, 7.4)); r.c(h, K(1), (0, 33.7, 0.3), (6.3, 0.6, 6.0)); r.c(h, K(2), (0, 27.0, 0.2), (7.1, 3.4, 6.8)); r.c(h, K(3), (0, 25.0, -0.2), (5.8, 1.8, 6.0)); r.c(h, K(4), (0, 24.4, -2.4), (3.4, 1.3, 1.6))
    for q in (1, -1):
        r.c(h, K(5), (q * 2.7, 27.3, -3.2), (1.9, 1.7, 1.3)); eye(r, h, (q * 1.95, 29.35, -3.55), (1.75, 1.25), iris(eyes, side=q, white='f4f0e8', pupil='round'), K(6), q, lid=0.12, tilt=1, deep=0.5, brow=0.35, rim='2a1a14'); r.tilt(h, B(1), (q * 1.95, 30.75, -3.75), (0, 0, q * -1), (-1.55, -0.35, -0.4), (3.1, 0.75, 0.9)); r.c(h, K(7), (q * 1.95, 28.45, -3.6), (1.7, 0.3, 0.4))
        r.tilt(h, K(8), (q * 3.8, 28.6, 0.6), (0, q * -24, 0), (-0.3, -1.1, -0.5), (0.7, 2.4, 1.6)); r.c(h, B(2), (q * 3.86, 30.2, 1.7), (0.4, 3.4, 3.6)); r.c(h, B(3), (q * 3.86, 29.4, -0.6), (0.36, 1.8, 0.9))
    r.c(h, B(5), (0, 30.65, -3.7), (1.2, 0.65, 0.8)); r.c(h, B(4), (0, 29.6, 3.9), (7.7, 4.4, 0.5)); n = 'nose'; r.tilt(n, K(9), (0, 30.0, -3.7), (-14, 0, 0), (-0.85, -4.2, -1.2), (1.7, 4.4, 1.9)); r.c(n, K(10), (0, 25.6, -5.4), (2.3, 2.7, 2.4)); r.c(n, K(12), (0, 24.1, -5.5), (1.9, 0.6, 2.0)); [r.c(n, K(11), (q * 1.15, 25.1, -5.0), (0.8, 1.4, 1.6)) for q in (1, -1)]; r.c(n, coat(skn, seed=9, base=0.72), (0, 25.9, -6.55), (1.3, 1.1, 0.3))
    r.c(h, flat('3a1c18'), (0, 24.3, -3.3), (4.2, 0.26, 0.24)); [r.c(h, flat('3a1c18'), (q * 2.2, 24.54, -3.24), (0.45, 0.26, 0.2)) for q in (1, -1)]; r.c(h, lip, (0, 23.95, -3.3), (2.8, 0.4, 0.3))


def hand(r, bone, K, at, q):
    x, y, z = at; r.c(bone, K, at, (2.2, 1.7, 1.5)); [r.c(bone, K, (x - q * 1.5, y + 0.62 - i * 0.45, z - 0.15), (1.3, 0.42, 1.0)) for i in range(4)]


def villager(r, s):
    skn = s['face'][0]; K = lambda n=0: coat(skn, seed=63 + n, base=0.62, soft=0.05); S_ = lambda n=0: coat(SHIRT, seed=73 + n, base=0.58, soft=0.05); T = lambda n=0: coat(TROUS, seed=83 + n, base=0.55, soft=0.05); boot = solid(BOOT, base=0.55); b, a = 'body', 'arms'
    face(r, s); r.c(b, K(), (0, 23.6, 0.1), (3.8, 1.6, 3.4)); r.c(b, S_(), (0, 18.0, 0), (7.6, 11.6, 4.8)); r.c(b, S_(1), (0, 23.3, 0), (6.0, 0.9, 5.0)); r.c(b, K(1), (0, 22.6, -2.3), (1.8, 1.7, 0.4))
    # arms folded in peace, one hand on the other sleeve; this bone leans forward
    for q in (1, -1): r.c(a, S_(2), (q * 5.8, 20.0, -1.0), (3.6, 6.4, 3.6)); r.c(a, S_(3), (q * 4.0, 16.9, -1.0 - 0.3 * q), (6.6, 3.0, 3.1)); r.c(a, S_(4), (q * 1.1, 16.9, -1.0 - 0.3 * q), (1.0, 3.3, 3.4))
    hand(r, a, K(2), (-1.4, 17.4, -3.0), 1); hand(r, a, K(3), (1.7, 16.4, 0.9), -1)
    for q, side in ((-1, 'right'), (1, 'left')): L, x = f'{side}_leg', q * 2.0; r.c(L, T(), (x, 8.6, 0), (3.5, 6.8, 3.8)); r.c(L, boot, (x, 3.6, 0.1), (3.3, 3.6, 3.5)); r.c(L, solid(BOOT, base=0.68), (x, 5.4, 0.1), (3.6, 0.8, 3.8)); r.c(L, boot, (x, 1.2, -0.4), (3.5, 2.0, 4.4)); r.c(L, solid(BOOT, base=0.3), (x, 0.25, -0.4), (3.7, 0.5, 4.7))


def child(r, s):
    """round cheeks and a tuft that no comb can hold down, only a hat"""
    skn, hair, eyes = s['face']; K = lambda n=0: coat(skn, seed=23 + n, base=0.66, soft=0.04); B = lambda n=0: coat(hair, seed=43 + n, base=0.52); S_ = lambda n=0: coat(SHIRT, seed=73 + n, base=0.6, soft=0.04); h, b = 'head', 'body'
    r.c(h, K(), (0, 12.2, 0.1), (7.8, 6.6, 6.7)); r.c(h, K(1), (0, 8.9, 0.0), (6.6, 1.4, 5.9)); r.c(h, B(), (0, 15.7, 0.3), (7.2, 0.8, 6.2)); r.c(h, B(1), (0, 13.4, 3.4), (7.9, 4.6, 0.6)); free = coat(hair, seed=45, base=0.52, skip=s.get('hat', False)); r.lock(h, free, (-0.4, 15.9, -0.6), (-20, 0, 14), 1.8, 1.6, 0.9, 'u', 'x'); r.lock(h, free, (0.8, 15.9, -0.2), (-34, 0, -18), 1.4, 1.3, 0.8, 'u', 'x'); [r.lock(h, B(4 + q), (q * 2.0, 15.9, -3.0), (0, 0, q * 14), 1.9, 2.6, 0.6, along='x') for q in (1, -1)]
    for q in (1, -1):
        eye(r, h, (q * 1.95, 11.6, -3.4), (1.75, 1.8), iris(eyes, side=q, white='f8f5ee', pupil='big'), K(5), q, lid=0.04, tilt=-5, deep=0.4, brow=0.25, rim='2a1a14'); r.tilt(h, B(7), (q * 2.0, 13.2, -3.5), (0, 0, q * 8), (-1.1, -0.25, -0.3), (2.2, 0.5, 0.6)); r.c(h, solid(R('b04a40 d8786a f0a494'), base=0.55), (q * 2.6, 9.95, -3.3), (1.2, 0.7, 0.2)); r.tilt(h, K(6), (q * 3.85, 11.0, 0.5), (0, q * -24, 0), (-0.3, -0.9, -0.4), (0.6, 1.9, 1.3)); r.c(h, B(8), (q * 3.88, 13.6, 1.2), (0.4, 3.2, 3.6))
    r.c('nose', K(7), (0, 9.8, -4.1), (1.9, 2.2, 1.7)); r.c(h, flat('3a1c18'), (0, 8.75, -3.0), (1.8, 0.22, 0.2)); [r.c(h, flat('3a1c18'), (q * 0.95, 8.93, -3.0), (0.3, 0.22, 0.2)) for q in (1, -1)]
    r.c(b, S_(), (0, 5.2, 0), (3.9, 5.2, 2.7)); r.c(b, K(8), (0, 8.0, 0), (2.0, 0.7, 1.9))
    for q, side in ((-1, 'right'), (1, 'left')): L, x = f'{side}_leg', q * 1.0; r.c(L, coat(TROUS, seed=83), (x, 2.2, 0), (1.7, 1.6, 1.7)); r.c(L, solid(BOOT, base=0.55), (x, 0.7, -0.2), (1.9, 1.4, 2.4))
    a = 'right_hand'; r.c(a, S_(1), (-3, 5.7, -1.8), (1.8, 3.8, 1.8)); r.c(a, S_(2), (3, 5.7, -1.8), (1.8, 3.8, 1.8)); r.c('middlearm_r1', S_(3), (0, 5.6, -1.8), (4.2, 1.7, 1.7)); r.c('middlearm_r1', K(9), (0.5, 5.7, -2.7), (1.5, 1.1, 0.5))


def clothes(r, s):
    """of a land, of a trade, or the badge: borrowed from those who have no more use for them"""
    kind, n = s['what']; r.deep = 0.55
    if kind == 'baby': r.borrow(zv.land_baby(n), ('right_arm', 'left_arm', 'right_leg', 'left_leg')); main, second, _ = LANDS[n]; C = lambda k=0: coat(main, seed=700 + k, base=0.6, soft=0.05); r.c('right_hand', C(), (-3, 6.0, -1.8), (2.3, 3.4, 2.3)); r.c('right_hand', C(1), (3, 6.0, -1.8), (2.3, 3.4, 2.3)); r.c('middlearm_r1', C(2), (0, 5.6, -1.8), (3.0, 2.1, 2.1)); r.c('right_hand', coat(second, seed=703, base=0.6), (-3, 4.5, -1.8), (2.45, 0.7, 2.45)); r.c('right_hand', coat(second, seed=703, base=0.6), (3, 4.5, -1.8), (2.45, 0.7, 2.45)); return
    p = trades.people(Fine('x', 4)); {'land': lambda: trades.land(p, n, 0.0), 'trade': lambda: trades.trade(p, n, 0.0), 'level': lambda: trades.badge(p, n)}[kind](); r.borrow(p, ('right_arm', 'left_arm', 'right_leg', 'left_leg'))
    if kind != 'land': return
    main, second, sash = LANDS[n]; C = lambda k=0: coat(main, seed=700 + k, base=0.58, soft=0.06, grain=3); D = lambda k=0: coat(second, seed=720 + k, base=0.58, soft=0.05); a = 'arms'
    for q in (1, -1): r.c(a, C(), (q * 5.95, 20.1, -1.0), (4.2, 7.0, 4.2)); r.c(a, D(), (q * 6.0, 23.4, -1.0), (4.4, 0.8, 4.4)); r.c(a, C(1), (q * 4.4, 16.9, -1.0 - 0.3 * q), (6.6, 3.7, 3.8)); r.c(a, D(1), (q * 1.7, 16.9, -1.0 - 0.3 * q), (1.1, 4.0, 4.1))
    if n in ('snow', 'taiga'): [r.c(a, trades.fluff(main if n == 'snow' else second, 787), (q * 1.7, 16.9, -1.0 - 0.3 * q), (1.4, 4.5, 4.6)) for q in (1, -1)]
    if n == 'savanna': [r.c(a, coat(second, seed=730 + i, base=0.65), (q * 5.95, 18.4 + i * 1.5, -1.0), (4.35, 0.5, 4.35)) for q in (1, -1) for i in (0, 1)]


# ---- the wandering trader
NIGHTB = R('0a1030 16205a 26388c 3c58bc 6a88dc a8bcf4'); GOLDT = R('5a3a08 a0701a dca83a f8d878 fff4c0'); WINER = R('2c0810 5a1420 8c2834 b84a50 dc8480'); PACK = R('1e1008 40240f 6a4220 966438 c09060'); ROLL = R('4a4434 847a5e beb28a e6dcb4 fcf6da')


def trader(r, s):
    """he carries his shop on his back: a hood against the weather, a moustache, a lantern for the last mile"""
    face(r, s); skn, hair, _ = s['face']; r.deep = 0.0; C = lambda n=0, **k: coat(NIGHTB, seed=3 + n, grain=3, soft=0.06, base=0.56, **k); G = solid(GOLDT, base=0.6); W = lambda n=0: coat(WINER, seed=33 + n, base=0.58); K = lambda n=0: coat(skn, seed=63 + n, base=0.62, soft=0.05); H = lambda n=0: coat(hair, seed=43 + n, base=0.5); P = lambda n=0: solid(PACK, seed=80 + n, base=0.55); h, b, a = 'head', 'body', 'arms'; Q = 'hat'
    # moustache and beard
    [r.tilt(h, H(1), (q * 0.6, 24.9, -3.7), (0, 0, q * 18), (0 if q > 0 else -2.9, -0.5, -0.35), (2.9, 1.0, 0.9)) for q in (1, -1)]; r.lock(h, H(2), (0, 24.0, -2.9), (-6, 0, 0), 2.6, 2.8, 1.2, along='x')
    # the hood, open in front, its border sewn in gold
    r.c(Q, C(), (0, 34.3, 0.6), (8.4, 1.4, 7.8)); r.c(Q, C(1), (0, 35.2, 1.4), (5.6, 0.8, 5.2)); r.c(Q, C(2), (0, 29.6, 4.5), (8.6, 9.6, 1.0)); [r.c(Q, C(3), (q * 4.35, 29.6, 1.0), (0.9, 9.6, 6.8)) for q in (1, -1)]; [r.c(Q, G, (q * 4.4, 29.8, -2.8), (1.0, 9.0, 0.9)) for q in (1, -1)]; r.c(Q, G, (0, 34.2, -3.6), (8.8, 1.5, 0.9)); r.c(Q, solid(WINER, base=0.7), (0, 34.3, -4.15), (1.4, 1.3, 0.4)); r.tilt(Q, C(4), (0, 33.6, 4.8), (28, 0, 0), (-2.4, -1.4, -0.4), (4.8, 2.2, 3.0))
    # robe, collar, sash, a coat that opens over a wine red tunic
    r.c(b, W(), (0, 18.4, 0), (7.8, 11.2, 5.2)); [r.tilt(b, C(5), (q * 2.9, 23.6, -0.1), (0, 0, q * 1.5), (-1.55, -12.0, -3.1), (3.0, 12.2, 6.2)) for q in (1, -1)]; r.c(b, C(6), (0, 17.6, 2.75), (6.0, 12.2, 0.7)); [r.tilt(b, G, (q * 1.35, 23.6, -3.15), (0, 0, q * 1.5), (-0.4, -12.0, -0.12), (0.7, 12.1, 0.4)) for q in (1, -1)]; r.c(b, C(7), (0, 23.7, 0.3), (7.6, 1.6, 6.8)); r.c(b, G, (0, 13.8, 0), (8.4, 1.5, 6.4)); r.c(b, solid(R('0a4a48 1ca09a 64ece0 e0fffa'), base=0.65), (0, 13.8, -3.3), (1.6, 1.6, 0.5))
    for q in (1, -1): n = r.tilt(b, C(8), (q * 2.3, 12.8, -2.8), (-3, 0, q * 2), (-1.95, -8.6, -0.1), (3.9, 8.8, 0.5), name=f'sway{1 if q > 0 else 2}'); r.c(n, G, (q * 2.3, 4.6, -2.85), (4.0, 0.8, 0.55)); r.c(b, C(9), (q * 4.0, 8.6, 0.0), (0.6, 8.8, 5.6)); r.c(b, G, (q * 4.02, 4.6, 0), (0.64, 0.8, 5.7))
    n = r.tilt(b, C(10), (0, 12.8, 2.8), (3, 0, 0), (-4.0, -8.6, -0.3), (8.0, 8.8, 0.5), name='sway3'); r.c(n, G, (0, 4.6, 2.75), (8.1, 0.8, 0.55)); r.c(b, W(1), (0, 9.0, -2.4), (2.0, 7.6, 0.4))
    for q in (1, -1): r.c(a, C(11), (q * 5.9, 20.0, -1.0), (4.1, 7.0, 4.1)); r.c(a, C(12), (q * 4.4, 16.9, -1.0 - 0.3 * q), (6.4, 3.6, 3.7)); r.c(a, G, (q * 1.7, 16.9, -1.0 - 0.3 * q), (0.9, 3.9, 4.0)); r.c(a, W(2), (q * 1.0, 16.9, -1.0 - 0.3 * q), (0.8, 3.2, 3.3))
    hand(r, a, K(2), (-1.4, 17.4, -3.0), 1); hand(r, a, K(3), (1.7, 16.4, 0.9), -1)
    for q, side in ((-1, 'right'), (1, 'left')): L, x = f'{side}_leg', q * 2.0; r.c(L, W(3), (x, 8.6, 0), (3.4, 6.8, 3.6)); r.c(L, solid(LINEN_, base=0.55, streak=(1, 0.9, 0.14)), (x, 3.8, 0.1), (3.0, 4.0, 3.2)); r.c(L, P(), (x, 1.0, -0.4), (3.4, 1.9, 4.4)); r.c(L, solid(PACK, base=0.3), (x, 0.25, -0.4), (3.6, 0.5, 4.7)); [r.c(L, P(1), (x, 1.9, -1.6 + i * 1.3), (3.5, 0.4, 0.6)) for i in range(2)]
    # the shop: a frame with a chest, a rolled blanket, a pot, scrolls, a lantern that burns
    r.c(b, P(2), (0, 17.0, 5.4), (7.6, 9.6, 4.0)); r.c(b, P(3), (0, 21.2, 5.5), (8.0, 1.8, 4.4)); [r.c(b, G, (q * 2.4, 17.6, 7.5), (0.8, 8.8, 0.3)) for q in (1, -1)]; [r.c(b, G, (q * 2.4, 18.6, 7.7), (1.2, 1.2, 0.4)) for q in (1, -1)]; [r.tilt(b, P(4), (q * 2.7, 23.9, -0.2), (0, 0, q * 3), (-0.6, -9.6, -3.35), (1.2, 9.9, 0.5)) for q in (1, -1)]; [r.c(b, P(4), (q * 2.8, 24.5, 1.4), (1.2, 0.5, 6.0)) for q in (1, -1)]
    r.c(b, solid(ROLL, seed=90, base=0.6, streak=(0, 1.5, 0.12)), (0, 23.4, 5.6), (10.4, 2.6, 2.6)); [r.c(b, solid(WINER, base=0.55), (q * 3.4, 23.4, 5.6), (0.8, 2.9, 2.9)) for q in (1, -1)]; r.c(b, solid(R('3a1c10 6e3a22 a45e3c d08c60'), base=0.55), (0, 11.6, 5.6), (6.0, 1.6, 3.0))
    for i, (x, z, L_) in enumerate(((-3.4, 6.6, 5.6), (-2.4, 4.8, 6.6), (-3.8, 4.6, 5.0))): r.tilt(b, solid(ROLL, seed=95 + i, base=0.68), (x, 21.6, z), (-4 * i, 0, 6 - 5 * i), (-0.5, 0, -0.5), (1.0, L_, 1.0))
    l = r.bone('sway0', b, (5.2, 22.4, 5.4), (0, 0, 0)); iron = solid(R('14161c 2c3038 4c525e 7a8290'), base=0.55); r.c(b, P(5), (4.6, 22.4, 5.4), (2.6, 0.6, 0.6)); r.c(l, iron, (5.6, 21.6, 5.4), (0.3, 1.4, 0.3)); r.c(l, iron, (5.6, 20.7, 5.4), (2.0, 0.5, 2.0)); r.c(l, iron, (5.6, 17.7, 5.4), (2.2, 0.5, 2.2)); r.c(l, ember(R('b4540c f09c28 ffdc78 fff8d8'), scale=0.8, base=0.66, much=0.4), (5.6, 19.2, 5.4), (1.4, 2.6, 1.4), tag='heart'); [r.c(l, iron, (5.6 + i * 0.85, 19.2, 5.4 + j * 0.85), (0.3, 2.8, 0.3)) for i in (1, -1) for j in (1, -1)]
    pot = solid(R('2c1410 5c2c20 944c34 c47a54 e8ac84'), base=0.55); r.c(b, pot, (-4.9, 17.0, 5.6), (2.2, 2.6, 2.6)); r.c(b, pot, (-4.9, 18.7, 5.6), (1.4, 0.8, 1.6)); r.c(b, solid(R('0a3a5a 1c78a8 5cc0e8 d0f4ff'), base=0.6), (-4.6, 13.6, 5.2), (1.4, 2.2, 1.4)); r.c(b, P(6), (-4.6, 15.0, 5.2), (0.8, 0.6, 0.8))


LINEN_ = R('4a3c2a 7c6a4c ab9870 d2c298 ece0bc')
L7 = list(LANDS)
ALL = [F('villager', 'villager#main', villager, {f'villager_{n}': dict(face=FACES[n]) for n in L7}), F('villager_baby', 'villager_baby#main', child, {f'villager_{n}_baby': dict(face=FACES[n], hat=n in ('desert', 'snow', 'swamp', 'taiga')) for n in L7}), F('wandering_trader', 'wandering_trader#main', trader, {'wandering_trader': dict(face=(R('3e2014 6e4028 a2683f c89062 e6ba8c fadcb4'), R('5a544c 8e867a c2bab0 ece6dc'), '3a2008 74441c b47c34 ecc070'))})]
WEAR = [*[F(f'v_{n}', 'villager#main', clothes, {f'v_{n}': dict(what=('land', n))}) for n in L7], *[F(f'v_{n}', 'villager#main', clothes, {f'v_{n}': dict(what=('trade', n))}) for n in TRADES], *[F(f'v_level_{n}', 'villager#main', clothes, {f'v_level_{n}': dict(what=('level', n))}) for n in LEVELS], *[F(f'v_baby_{n}', 'villager_baby#main', clothes, {f'v_baby_{n}': dict(what=('baby', n))}) for n in L7]]
if __name__ == '__main__': [write(a(), tags=('heart',) if i == 2 else ()) for i, a in enumerate(ALL + WEAR)]
