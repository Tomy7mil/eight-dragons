"""The chest that the dungeons give, and the creature that looks like it."""
from mobs_lib import *

OLDGOLD = ramp('1e1208 4a2e10 84561c b8862e dcb452 f6e08c'); DARKWOOD = ramp('100908 21130f 382018 512f20 6c422a 8a5a38'); FLESH = ramp('2a0610 5a0e1e 92202e c43c42 e86a5e ffa890'); RUNE = ['kk#kk', 'k#k#k', '#k#k#', 'k#k#k', 'kk#kk']


def planks(colours=DARKWOOD, seed=3, step=4):
    def m(f):
        j = np.round(f.y) if f.side not in 'ud' else np.round(f.z); row = np.floor(j / step); along = (f.x if f.side in 'nsud' else f.z)
        t = 0.44 + 0.34 * (noise(np.stack([along / 7, j * 1.1, row * 9], -1), 1, seed) - 0.5) + 0.14 * (noise(np.stack([row, row, row], -1), 0.51, seed + 1) - 0.5) - 0.24 * (j % step == 0); return paint(f, t, colours, 9)
    return m


def coffer(r, crooked=0.0):
    """14 x 14 x 14: bones box, lid (its hinge is at the back) and lock"""
    wd = planks(); gd = metal(OLDGOLD, 0.48, hammered=0.34); dk = plain('0c0608'); r.bone('root', None, (0, 0, 0)); r.bone('box', 'root', (0, 0, 0)); r.bone('lid', 'box', (0, 9, 7)); r.bone('lock', 'lid', (0, 9.5, -7), (0, 0, crooked))
    r.box('box', wd, (-6.5, 0.6, -6.5), (13, 8.4, 13)); r.box('lid', wd, (-6.5, 9, -6.5), (13, 3.6, 13)); r.box('lid', wd, (-6.5, 12, -5), (13, 1.8, 10))
    for x in (-7, 5):      # corners and bands
        for z in (-7, 5): r.box('box', gd, (x, 0, z), (2, 9, 2)); r.box('lid', gd, (x, 9, z), (2, 4, 2))
        for z in (-5.4, 3.4): r.box('lid', gd, (x, 12.4, z), (2, 1.7, 2))
    for x in (-4.4, 2.8): r.box('box', gd, (x, 0.4, -6.9), (1.6, 8.6, 13.8)); r.box('lid', gd, (x, 9, -6.9), (1.6, 4, 13.8)); r.box('lid', gd, (x, 12.4, -5.2), (1.6, 1.7, 10.4))
    r.box('lid', dk, (-5.9, 8.8, -5.9), (11.8, 0.4, 11.8)); r.box('box', gd, (-6.8, 7.6, -6.8), (13.6, 1.4, 13.6)); r.box('box', gd, (-6.8, 0.2, -6.8), (13.6, 1.4, 13.6)); r.box('lid', gd, (-6.8, 9, -6.8), (13.6, 1.2, 13.6))
    a = r.box('lock', gd, (-2.5, 6.4, -8), (5, 5, 1.4)); r.decal(a, 'n', 0, 0, RUNE, {'#': '7ae8ff*', 'k': '2a1a12'}); r.box('lock', metal(OLDGOLD, 0.62), (-1.5, 11, -7.7), (3, 1, 1)); r.box('lock', metal(OLDGOLD, 0.4), (-1.5, 5.6, -7.7), (3, 1, 1)); return wd, gd, dk


@creature
def reward_chest():
    r = Rig('reward_chest'); wd, gd, dk = coffer(r); coin = metal(GOLD, 0.62, hammered=0.5)
    # a heap that is inside the lid while it is shut
    r.box('box', stone(ramp('3d2410 6e4216 a86a20 d89a34 f4c858 fbe89a'), 0.52, 5, dark=0.1), (-5.6, 8.2, -5.6), (11.2, 1.2, 11.2)); r.box('box', coin, (-3.6, 9, -3), (7, 1, 6.4))
    for i, (x, z, a) in enumerate(((-3.4, -3.8, 20), (3, -2.4, -30), (-1, 2.8, 50), (3.4, 3, 10), (-4, 1.6, -15), (0.6, -4.2, 70))): r.tilt('box', coin, (x, 9.6, z), (18, a, 12 - i * 5), (-1.2, -0.3, -1.2), (2.4, 0.8, 2.4), name=f'coin{i}')
    r.tilt('box', light(ramp('1a5a9c 3aa0e0 7ae8ff e4fdff'), 0.6), (-0.8, 10, -0.4), (20, 30, 24), (-1, -0.6, -1), (2, 2.4, 2), name='gem'); r.tilt('box', light(ramp('4a1a7c 8238b2 c88cf8 f4e4ff'), 0.6), (2, 9.8, 0.8), (-14, 50, -20), (-0.8, -0.6, -0.8), (1.6, 2, 1.6), name='gem2')
    r.bone('light', 'box', (0, 9.2, 0)); r.box('light', ray(ramp('c87818 f4b83c ffe68a fffbe0')), (-5.8, 9.2, -5.8), (11.6, 11, 11.6)); r.box('light', ray(ramp('f4b83c ffe68a fffbe0 ffffff'), 37), (-3.4, 9.2, -3.4), (6.8, 14, 6.8))
    r.anim('idle', 40, {'light.s': '0 0.01'}, hold=True)
    r.anim('open', 14, {'lid': '0 0,0,0 / 2 3,0,0 / 9 -112,0,0 o / 11 -100,0,0 / 14 -104,0,0', 'light.s': '0 0.01 / 3 0.9,0.1,0.9 / 10 1,1.15,1 o / 14 1', 'lock': '2 0,0,-4 / 9 0,0,3 / 14 0,0,0', 'gem.p': '5 0,0,0 / 9 0,1,0 o / 14 0,0,0'}, hold=True); return r


@creature
def mimic():
    r = Rig('mimic'); coffer(r, 7.0); fl = skin(FLESH, 0.44, 0.24); wet = skin(FLESH, 0.62, 0.2); t = horn(ramp('6e5a40 a89470 dccca0 f8f0d4 ffffff'), 60, base=0.62)
    # what is hidden when it is shut: the throat with its eyes and the lower teeth are inside the lid, the upper teeth inside the box
    r.box('box', plain('180408'), (-5.9, 8.3, -5.9), (11.8, 0.9, 11.8)); r.box('box', fl, (-5.2, 8.6, 0.6), (10.4, 3, 5)); e = r.box('box', plain('1c0408'), (-4.4, 9, -0.6), (8.8, 3, 3)); W = e['size'][0]; r.decal(e, 'n', 0, 0, ['ee' + '.' * (W - 4) + 'ee', 'oe' + '.' * (W - 4) + 'eo', 'ee' + '.' * (W - 4) + 'ee'], {'e': 'ffb82a*', 'o': 'fff8c8*'})
    r.box('lid', fl, (-4.6, 8.5, -3), (9.2, 0.8, 8))
    for q in range(5):
        x = -5 + q * 2.5; h = (3.2, 2.2, 1.8, 2.2, 3.2)[q]; r.tilt('box', t, (x, 9, -5.6), (0, 0, 45), (-0.8, -0.8, -0.6), (1.6, 1.6, 1.2)); r.box('box', t, (x - 0.8, 8.8, -6.2), (1.6, h * 0.6, 1.3)); r.box('box', t, (x - 0.45, 8.8, -5.9), (0.9, h, 0.9))
        if q < 4: x += 1.25; h = (2.6, 3.6, 3.6, 2.6)[q]; r.box('lid', t, (x - 0.8, 9.1 - h * 0.6, -6.2), (1.6, h * 0.6, 1.3)); r.box('lid', t, (x - 0.45, 9.1 - h, -5.9), (0.9, h, 0.9))
    for sd in (-1, 1):
        for i, z in enumerate((-3.4, -0.4, 2.6)): r.box('box', t, (sd * 5.6 - 0.6, 8.8, z - 0.6), (1.2, 2 - i * 0.3, 1.2)); r.box('lid', t, (sd * 5.6 - 0.6, 7.2 + i * 0.3, z + 0.8), (1.2, 1.9 - i * 0.3, 1.2))
    r.bone('tongue', 'box', (0, 9.8, 1)); r.box('tongue', wet, (-2.2, 9.2, -8), (4.4, 1.2, 9)); r.bone('tip', 'box', (0, 9.8, -7)); r.box('tip', wet, (-2.7, 9, -11), (5.4, 1.6, 4.4)); r.box('tip', wet, (-1.7, 9.2, -12.6), (3.4, 1.2, 2))
    legs = {}
    for a, z, turn in (('f', -4.6, 24), ('b', 4.6, -24)):
        for n, sd in SIDES:
            k = f'{a}{n}'; x = sd * 5; p = r.bone(f'{k}_leg', 'box', (x, 1.6, z), (0, sd * turn, sd * -30)); lo = x if sd > 0 else x - 5; r.box(p, fl, (lo, 0.5, z - 1.2), (5, 2.4, 2.4)); q = r.bone(f'{k}_shin', p, (x + sd * 4.6, 1.8, z), (0, 0, sd * 104)); lo = x + sd * 4.6 - (0 if sd > 0 else 6.4); r.box(q, fl, (lo, 0.9, z - 0.9), (6.4, 1.8, 1.8)); r.box(q, t, (lo + (5.8 if sd > 0 else -2), 1.2, z - 0.5), (2.6, 1.1, 1)); legs[k] = sd
    UP = 4.4; hide = {f'{k}_leg.s': '0 0.01' for k in legs} | {'tongue.s': '0 1,1,0.4', 'tip.p': '0 0,0,8.4', 'tip.s': '0 0.6,0.6,0.5'}
    r.anim('closed', 40, {**hide, 'lid': '0 0,0,0', 'box.p': '0 0,0,0', 'box': '0 0,0,0'}, hold=True)
    LAP = {'tongue': ((4, 10, 0), 0, (6, 0, 0)), 'tip': ((8, 14, 0), -0.1, (24, 0, 0))}
    r.wave('idle', 44, {'box.p': ((0, 0.6, 0), 0, (0, UP, 0)), 'box': ((2, 0, 2), 0.2, (-4, 0, 0)), 'lid': ((7, 0, 0), 0.1, (-34, 0, 0)), **LAP, 'lock': ((0, 0, 5), 0, (0, 0, 0), 2)})
    r.wave('walk', 16, {'box.p': ((0, 1.1, 0), 0, (0, UP, 0), 2), 'box': ((3, 4, 5), 0.1, (4, 0, 0)), 'lid': ((13, 0, 0), 0.2, (-30, 0, 0), 2), **LAP, **{f'{k}_leg': ((0, 26, sd * 0), 0 if k in ('fr', 'bl') else 0.5) for k, sd in legs.items()}, **{f'{k}_shin': ((0, 0, sd * 18), 0.25 if k in ('fr', 'bl') else 0.75) for k, sd in legs.items()}})
    B = lambda a: f'0 0,{UP},0 / {a}'
    out = {f'{k}_leg.s': '0 0.01 / 5 0.01 / 10 1.15 o / 13 1' for k in legs}
    r.anim('open', 22, {**out, 'box.p': f'0 0,0,0 / 5 0,0,0 / 10 0,{UP + 4},0 o / 15 0,{UP - 1},0 / 22 0,{UP},0', 'box': '5 0,0,0 / 7 0,0,9 / 9 0,0,-9 / 12 -16,0,0 / 22 -4,0,0', 'lid': '4 0,0,0 / 5 -8,0,0 / 6 -1,0,0 / 11 -82,0,0 o / 17 -76,0,0 / 22 -34,0,0', 'tongue.s': '0 1,1,0.4 / 8 1,1,0.4 / 13 1,1,1.5 o / 22 1,1,1', 'tip.p': '0 0,0,8.4 / 8 0,0,8.4 / 13 0,2,-4 o / 22 0,0,0', 'tip.s': '0 0.6,0.6,0.5 / 8 0.6,0.6,0.5 / 13 1 / 22 1', 'tongue': '13 -20,16,0 / 17 -14,-16,0 / 22 6,0,0'})
    # opens as far as it can and shuts: 11
    r.anim('attack', 22, {'box.p': B(f'8 0,{UP + 1},3 o / 11 0,{UP - 1},-9 i / 14 0,{UP - 1},-8 / 22 0,{UP},0'), 'box': '0 -4,0,0 / 8 -30,0,0 o / 11 20,0,0 i / 14 16,0,0 / 22 -4,0,0', 'lid': '0 -34,0,0 / 8 -96,0,0 o / 11 0,0,0 i / 12 -7,0,0 / 14 0,0,0 / 22 -34,0,0', 'tongue.s': '0 1 / 8 1,1,0.5 / 14 1,1,0.4 / 22 1', 'tip.p': '8 0,0,7 / 14 0,0,8.4 / 22 0,0,0', 'fr_leg': '8 0,30,0 / 11 0,-20,0 i / 22 0,0,0', 'fl_leg': '8 0,-30,0 / 11 0,20,0 i / 22 0,0,0'})
    # the tongue is out from 11 to 17 and in again at 25
    r.anim('tongue', 34, {'box.p': B(f'9 0,{UP - 2},3 / 12 0,{UP},-2 i / 25 0,{UP},-2 / 34 0,{UP},0'), 'box': '0 -4,0,0 / 9 -14,0,0 / 12 4,0,0 i / 25 4,0,0 / 34 -4,0,0', 'lid': '0 -34,0,0 / 9 -20,0,0 / 12 -70,0,0 o / 24 -64,0,0 / 27 0,0,0 i / 34 -34,0,0', 'tongue': '0 6,0,0 / 11 0,0,0 / 25 0,0,0 / 34 6,0,0', 'tip': '0 24,0,0 / 11 0,0,0 / 25 0,0,0 / 34 24,0,0', 'tongue.s': '0 1 / 11 1,1,0.6 / 17 1.1,1,11.6 l / 19 1.1,1,11.6 / 25 1,1,1 / 34 1', 'tip.p': '0 0,0,0 / 11 0,0,3 / 17 0,-0.6,-85 l / 19 0,-0.6,-85 / 25 0,0,0 / 34 0,0,0', 'tip.s': '11 1 / 17 1.3 / 25 1'})
    r.anim('jump', 36, {'box.p': B(f'8 0,1,0 / 11 0,{UP + 2},0 o / 21 0,{UP},0 / 23 0,1,0 i / 30 0,2,0 / 36 0,{UP},0'), 'box': '0 -4,0,0 / 8 10,0,0 / 12 -26,0,0 o / 20 16,0,0 / 23 0,0,0 i / 36 -4,0,0', 'lid': '0 -34,0,0 / 8 -4,0,0 / 14 -80,0,0 o / 20 -84,0,0 / 23 0,0,0 i / 25 -14,0,0 / 27 0,0,0 / 36 -34,0,0', **{f'{k}_shin': f'8 0,0,{sd * -40} / 13 0,0,{sd * -64} o / 20 0,0,{sd * -20} / 23 0,0,{sd * -44} i / 36 0,0,0' for k, sd in legs.items()}, **{f'{k}_leg': f'8 0,0,{sd * 26} / 13 0,0,{sd * -26} o / 23 0,0,{sd * 30} i / 36 0,0,0' for k, sd in legs.items()}})
    r.anim('death', 26, {'box.p': B(f'6 0,{UP + 4},0 o / 13 0,0.4,0 i / 26 0,0,0'), 'box': '0 -4,0,0 / 6 -24,0,14 o / 13 0,0,-3 i / 26 0,0,0', 'lid': '0 -34,0,0 / 6 -100,0,0 o / 13 -118,0,0 i / 16 -108,0,0 / 26 -114,0,0', 'tongue.s': '0 1 / 13 1,1,1.5 / 26 1,1,1.5', 'tongue': '0 6,0,0 / 6 -40,0,0 / 13 34,20,0 i / 26 36,22,0', 'tip.p': '13 -4,-5,-5 i / 26 -4,-5.6,-5', 'tip': '0 24,0,0 / 13 60,20,0 / 26 64,20,0', **{f'{k}_leg': f'13 0,0,{sd * 30} i / 26 0,0,{sd * 34}' for k, sd in legs.items()}, **{f'{k}_shin': f'13 0,0,{sd * -60} i / 26 0,0,{sd * -80}' for k, sd in legs.items()}}, hold=True); return r
