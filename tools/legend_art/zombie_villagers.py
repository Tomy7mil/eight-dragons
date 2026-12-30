"""Villagers that came back: the long face, the brow in one piece and the great nose are still there. Their clothes are pictures of their own, by land and by trade, as the game has them."""
from trades import *
from zombies import hand, foot, REACH, big_eye

LIVID = ramp('15230d 2b461b 47702a 68963d 90b95b bad78c'); LIVID2 = ramp('24260f 47491f 6e6e33 96954d bcbb7a')
CLAY = lambda s, **k: cloth(ramp('2a2620 4c463a 746c5a 9e9680 c6bea6'), 960 + s, **k)


def zombie_villager():
    r = people(Fine('zombie_villager', 4)); sk = skin(LIVID, 3, base=0.55, stains=LIVID2, much=0.26); dim = skin(LIVID, 5, base=0.3); nose = skin(LIVID, 7, base=0.44); brow = cloth(ramp('0c0a06 1c160e 32281a 4c3e2a'), 9, base=0.5); nail = plain('2a2418'); h = 'head'; T = tooth(3, 0.1)
    # a long skull, eyes that have turned red, a brow in one piece
    r.c(h, sk, (0, 30.3, 0.3), (7.8, 7.0, 7.3)); r.c(h, sk, (0, 33.8, 0.4), (6.4, 0.6, 6.0)); r.c(h, sk, (0, 26.0, 0.9), (6.8, 2.4, 5.8)); r.c(h, void, (0, 28.6, -2.6), (6.6, 2.4, 1.4))
    for s in (1, -1):
        r.c(h, sk, (s * 3.4, 28.2, -2.3), (1.1, 3.0, 2.9)); r.c(h, sk, (s * 2.4, 27.0, -2.9), (2.6, 1.2, 1.6)); r.c(h, void, (s * 2.0, 28.7, -3.25), (2.4, 2.0, 0.3)); r.c(h, eyeball('ddd8b4', 'b01c1c', '2a0404', at=(0.5 - 0.1 * s, 0.6), size=0.42, small=0.15, glow=70), (s * 2.0, 28.65, -3.35), (1.5, 1.2 if s > 0 else 1.0, 0.5), tag='eyes'); r.c(h, dim, (s * 2.0, 29.5 - 0.15 * (s < 0), -3.45), (2.2, 0.5 + 0.3 * (s < 0), 0.6))
        r.tilt(h, sk, (s * 0.2, 30.1, -3.4), (8, 0, s * (-7 if s > 0 else 2)), (0 if s > 0 else -4.0, -0.5, -0.7), (4.0, 1.2, 1.5)); r.tilt(h, brow, (s * 0.0, 30.15, -4.15), (0, 0, s * (-7 if s > 0 else 2)), (0 if s > 0 else -3.7, -0.35, -0.2), (3.7, 0.8, 0.5)); r.tilt(h, sk, (s * 3.8, 28.4, 0.4), (0, s * -22, 0), (0 if s > 0 else -0.6, -1.1, -0.2), (0.6, 2.2, 1.4))
    r.tilt(h, nose, (0, 29.3, -3.5), (-9, 0, 0), (-0.95, -3.6, -1.3), (1.9, 3.8, 2.0)); r.c(h, nose, (0, 25.2, -4.95), (2.4, 1.7, 2.2)); r.c(h, sk, (1.0, 26.2, -5.9), (0.6, 0.6, 0.4)); [r.c(h, void, (s * 0.65, 24.5, -5.3), (0.55, 0.4, 0.8)) for s in (1, -1)]
    # a mouth under it, crooked
    r.c(h, sk, (0, 26.0, -2.9), (5.0, 0.7, 1.4)); r.c(h, void, (0, 24.9, -1.0), (4.8, 2.0, 3.8)); [r.box(h, T, (x - 0.25, 25.7 - L, -3.35), (0.5, L, 0.4)) for x, L in ((-1.9, 0.9), (-1.3, 0.5), (1.4, 0.6), (2.0, 1.0))]; j = r.bone('jaw', h, (0, 25.8, 1.7), (7, 0, 4)); r.c(j, sk, (0, 23.4, -0.9), (5.2, 1.1, 5.0)); r.c(j, void, (0, 24.3, -0.7), (4.2, 1.2, 3.8)); [r.c(j, sk, (s * 2.65, 24.6, 0.6), (0.8, 2.4, 2.0)) for s in (1, -1)]; [r.box(j, T, (x - 0.25, 23.8, -3.25), (0.5, L, 0.4)) for x, L in ((-1.6, 0.9), (0.4, 0.6), (1.7, 0.8))]
    # a thin old man under a shirt; the rest are the clothes of his land
    B = 'body'; r.c(B, sk, (0, 24.0, 0.3), (3.8, 1.6, 3.4)); r.c(B, CLAY(1), (0, 19.0, 0), (7.4, 9.4, 4.6)); r.c(B, CLAY(2), (0, 13.0, 0), (7.4, 2.8, 4.6)); r.c(B, sk, (0, 22.6, -2.35), (2.0, 2.0, 0.5))
    for s, side in ((-1, 'right'), (1, 'left')):
        A, x = f'{side}_arm', s * 6.0; r.c(A, sk, (x, 20.4, 0), (3.2, 7.0, 3.2)); r.c(A, sk, (x, 15.6, 0), (2.7, 4.4, 2.8)); r.c(A, dim, (x, 17.1, 0.9), (2.0, 1.2, 1.4)); hand(r, A, s, x, sk, nail)
        L, x = f'{side}_leg', s * 2.0; r.c(L, CLAY(4 + s, torn=1.6), (x, 8.8, 0), (3.6, 6.4, 3.8)); r.c(L, sk, (x, 4.2, 0.1), (2.5, 5.0, 2.6)); foot(r, L, x, sk, nail)
        if s < 0: r.tilt(L, CLAY(8), (x, 4.6, 0.1), (0, 0, 9), (-1.5, -0.6, -1.55), (3.0, 1.2, 3.1)); r.tilt(L, CLAY(9), (x, 3.6, 0.1), (0, 0, -8), (-1.45, -0.6, -1.5), (2.9, 1.2, 3.0))
    return r


def zombie_villager_baby():
    r = people(Fine('zombie_villager_baby', 5), True); sk = skin(LIVID, 403, base=0.62, stains=LIVID2, much=0.2); h = 'head'
    r.c(h, sk, (0, 12.4, 0.1), (7.8, 6.6, 6.8)); r.c(h, sk, (0, 15.8, 0.2), (6.4, 0.5, 5.6)); r.c(h, sk, (0, 8.8, 0.1), (6.6, 1.5, 6.0))
    for s in (1, -1): r.c(h, sk, (s * 2.6, 9.5, -3.0), (2.2, 1.4, 1.0)); r.c(h, big_eye('f4ecd8', 'c03028', '3a0808', side=s, glow=60), (s * 1.95, 11.4, -3.25), (1.8, 1.8, 0.5), tag='eyes'); r.tilt(h, cloth(ramp('0c0a06 1c160e 32281a 4c3e2a'), 9), (s * 0.1, 12.75, -3.4), (0, 0, s * 9), (0 if s > 0 else -3.2, -0.3, -0.3), (3.2, 0.65, 0.6)); r.tilt(h, sk, (s * 3.8, 11.0, 0.4), (0, s * -24, 0), (0 if s > 0 else -0.6, -0.8, -0.2), (0.6, 1.7, 1.1))
    r.c('nose', skin(LIVID, 407, base=0.5), (0, 9.7, -4.0), (1.7, 2.3, 1.5)); r.c(h, void, (0, 8.6, -3.1), (2.0, 0.6, 0.4)); r.box(h, tooth(3), (0.7, 8.5, -3.45), (0.45, 0.45, 0.25))
    B = 'body'; r.c(B, CLAY(20, base=0.6), (0, 5.3, 0), (4.0, 5.2, 2.7)); r.c(B, sk, (0, 8.0, 0), (2.0, 0.7, 1.9))
    for s, side in ((-1, 'right'), (1, 'left')): A, x = f'{side}_arm', s * 3.0; r.c(A, sk, (x, 6.5, 0), (1.7, 4.6, 1.7)); r.c(A, sk, (x, 4.3, 0), (1.85, 1.0, 1.85)); [r.c(A, sk, (x + (i - 0.5) * 0.85, 3.7, -0.1), (0.6, 0.6, 0.9)) for i in range(2)]; L, x = f'{side}_leg', s * 1.0; r.c(L, sk, (x, 1.7, 0), (1.6, 2.2, 1.6)); r.c(L, sk, (x, 0.45, -0.3), (1.8, 0.9, 2.4)); [r.box(L, sk, (x + (i - 1) * 0.58 - 0.24, 0, -1.85 + 0.12 * abs(i - 1)), (0.48, 0.55, 0.5)) for i in range(3)]
    return r


def land_baby(name):
    """the same clothes, inherited; the hat comes down to the eyebrows"""
    r = people(Fine(f'zv_baby_{name}', 4), True); main, second, sash = LANDS[name]; a = lambda s, **k: cloth(main, 970 + s, base=0.58, **k); b = lambda s, **k: cloth(second, 980 + s, base=0.58, **k); c = lambda s, **k: cloth(sash, 990 + s, **k); B, h = 'body', 'hat'
    r.c(B, a(1, torn=0.9), (0, 5.15, 0), (4.6, 5.9, 3.3)); r.c(B, b(1), (0, 7.75, 0), (4.3, 0.9, 3.5)); r.c(B, c(1), (0, 4.9, 0), (4.8, 0.9, 3.5)); r.tilt(B, c(2, torn=0.5), (0.9, 4.7, -1.85), (0, 0, 6), (-0.45, -2.4, 0), (0.9, 2.4, 0))
    for s, side in ((-1, 'right'), (1, 'left')): L = 4.4 if s < 0 else 3.0; r.c(f'{side}_arm', a(3 + s, torn=0.7), (s * 3, 9.05 - L / 2, 0), (2.3, L, 2.3))
    if name == 'desert': r.c(h, a(8), (0, 15.4, 0.2), (8.6, 1.9, 7.6)); r.tilt(h, c(3), (0, 14.3, 0.2), (0, 0, -4), (-4.5, -0.5, -4.0), (9.0, 1.0, 8.0)); r.c(h, a(9, torn=0.9), (0, 11.4, 3.75), (8.5, 6.4, 0.6)); [r.c(h, a(10 + s, torn=0.9), (s * 4.15, 11.6, 1.6), (0.6, 5.8, 4.4)) for s in (1, -1)]
    if name == 'jungle': r.c(h, c(3), (0, 14.4, 0.1), (8.3, 0.8, 7.4)); [r.tilt(h, frond(second, 740 + i), (3.9 * math.sin(i * 0.9), 14.7, -3.5 * math.cos(i * 0.9)), (24 if i % 2 else 42, -i * 51.4, 0), (-1.1, -0.4, 0), (2.2, 3.6, 0)) for i in range(7)]
    if name == 'savanna': r.c(h, c(3), (0, 14.0, 0.1), (8.3, 0.8, 7.4)); [r.c(h, skin(m, 760 + i, base=0.6), ((i - 2) * 1.6, 14.0, -3.75), (0.9, 1.0, 0.5)) for i, m in enumerate((second, CRIMSON, second, CRIMSON, second))]; r.tilt(h, plume(second, 765), (3.0, 14.4, 2.4), (-24, -30, -24), (-0.8, 0, 0), (1.6, 4.4, 0))
    if name == 'snow': r.c(h, b(4), (0, 15.5, 0.1), (8.5, 1.8, 7.5)); r.c(h, fluff(main, 780), (0, 14.4, 0), (9.2, 1.5, 8.2)); [r.c(h, fluff(main, 781 + s), (s * 4.3, 12.4, 0.4), (1.0, 3.4, 3.0)) for s in (1, -1)]; r.c(h, fluff(main, 784), (0, 17.0, 0.1), (2.2, 1.8, 2.2))
    if name == 'swamp': r.c(h, b(4, torn=1.2), (0, 15.2, 0.2), (8.6, 2.2, 7.6)); r.c(h, b(5), (0.4, 16.3, 0.2), (6.0, 0.7, 5.4)); [r.tilt(h, b(6 + i, torn=1.0), (x, 14.9, z), (0, ry, 0), (-0.9, -L, 0), (1.8, L, 0)) for i, (x, z, ry, L) in enumerate(((-2.6, 3.9, 0, 4.4), (0.6, 4.0, 0, 5.4), (4.35, 1.2, 90, 4.0)))]; r.c(h, skin(ramp('6a2a5a a85090 e08ac4 ffc8ea'), 795, base=0.65), (-2.2, 16.9, -1.6), (1.3, 0.9, 1.3))
    if name == 'taiga': r.c(h, fluff(second, 800), (0, 15.5, 0.2), (8.8, 2.0, 7.8)); r.c(h, fluff(second, 801), (0, 16.6, 0.2), (6.2, 0.7, 5.6)); [r.c(h, fluff(second, 803 + s), (s * 2.9, 17.0, -0.6), (1.6, 1.4, 1.0)) for s in (1, -1)]; [r.c(h, fluff(second, 806 + s), (s * 4.25, 12.6, 0.6), (0.8, 4.0, 3.4)) for s in (1, -1)]
    return r


def of_land(n): return land(people(Fine(f'zv_{n}', 4)), n)
def of_trade(n): return trade(people(Fine(f'zv_{n}', 4)), n)
def of_level(n): return badge(people(Fine(f'zv_level_{n}', 4)), n)


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-':
        o = Image.new('RGB', (1610, 1500)); base = zombie_villager(); L = list(LANDS); P = {k: v for k, v in REACH.items()}; q = dict(size=(230, 330), zoom=9.6, center=(0, 18, -1), pose={'right_arm': {'r': (-14, 0, 4)}, 'left_arm': {'r': (-50, 6, 0)}}); bb = zombie_villager_baby()
        for i, t in enumerate(TRADES): o.paste(draw([base, of_land(L[i % 7]), of_trade(t), of_level(list(LEVELS)[i % 5])], 28, -8, **q), (230 * (i % 7), 330 * (i // 7)))
        for i, t in enumerate(L): o.paste(draw([base, of_land(t)], 28, -8, **q), (230 * i, 660)); o.paste(draw([bb, land_baby(t)], 28, -8, size=(230, 230), zoom=13, center=(0, 8.5, 0), pose=REACH), (230 * i, 990))
        o.paste(draw([base], 20, -4, size=(280, 280), zoom=26, center=(0, 28, -2)), (0, 1220)); o.paste(draw([base, of_land('snow'), of_trade('shepherd')], 208, -12, size=(280, 280), zoom=8, center=(0, 17, 0)), (280, 1220)); o.paste(draw([base, of_land('desert'), of_trade('weaponsmith')], 208, -12, size=(280, 280), zoom=8, center=(0, 17, 0)), (560, 1220)); o.paste(draw([base, of_land('desert'), of_trade('cartographer')], 208, -12, size=(280, 280), zoom=8, center=(0, 17, 0)), (840, 1220)); o.paste(draw([bb], 20, -4, size=(280, 280), zoom=30, center=(0, 11, -2)), (1120, 1220)); o.save(sys.argv[1])
    else: [store(r) for r in (zombie_villager(), zombie_villager_baby(), *map(of_land, LANDS), *map(land_baby, LANDS), *map(of_trade, TRADES), *map(of_level, LEVELS))]
