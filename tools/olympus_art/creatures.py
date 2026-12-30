"""Every boss: its model, its skin and its moves."""
import sys
from rig import *
from mats import *
from bodies import *
from moves import *
from gear import *

ALL = {}
def creature(f): ALL[f.__name__] = f; return f


def labrys(r, bone, at, s, blade=None, shaft=None, L=34, name='weapon', edge=None):
    x, y, z = at; blade = blade or metal(BRONZE, 0.42, 0.12); edge = edge or metal(SILVER, 0.66); shaft = shaft or wood(); r.bone(name, bone, at); m = z - L * 0.56 * s
    r.box(name, shaft, (x - 0.9 * s, y - 0.9 * s, z - L * 0.72 * s), (1.8 * s, 1.8 * s, L * s)); r.box(name, blade, (x - 1.5 * s, y - 1.5 * s, z + L * 0.26 * s), (3 * s, 3 * s, 2.4 * s)); r.box(name, blade, (x - 1.5 * s, y - 2 * s, m - 3.2 * s), (3 * s, 4 * s, 6.4 * s))
    for q in (0.05, 0.14): r.box(name, metal(GOLD), (x - 1.15 * s, y - 1.15 * s, z - L * q * s - s), (2.3 * s, 2.3 * s, 1.2 * s))
    for sd in (-1, 1):   # two crescents that open towards their edge, one over and one below the shaft
        for i, (h0, h, l) in enumerate(((1.8, 2, 4.4), (3.6, 2, 6.4), (5.4, 1.8, 9.4), (7, 1.6, 13), (8.4, 1.3, 16.4))): r.box(name, blade if i < 3 else edge, (x - (1.05 - i * 0.18) * s, y + (h0 if sd > 0 else -h0 - h) * s, m - l / 2 * s), ((2.1 - i * 0.36) * s, h * s, l * s))
    r.tilt(name, blade, (x, y, z - L * 0.72 * s), (0, 0, 45), (-1 * s, -1 * s, -3.4 * s), (2 * s, 2 * s, 3.6 * s))


@creature
def minotaur():
    s = 1.28; r = Rig('minotaur'); hide = fur(ramp('0e0708 211010 3a1d16 583222 7a4c34 a07454'), 0.47, 4); sk = skin(ramp('2a1210 4e251c 74402e 985c44 b87c5e d8a684'), 0.5, 0.2); hoof = horn(ramp('0c0a0c 1c181c 342e32 544a4c 7a6c68'), 50); gold = metal(GOLD, 0.52)
    o = humanoid(r, s, sk, 1.16, 'beast', hide, hoof, pelvis=hide); B = 1.16 * s
    r.box('chest', hide, (-7 * B, 45.5 * s, -2 * B), (14 * B, 7.5 * s, 8.4 * B)); r.tilt('chest', hide, (0, 50 * s, 2 * s), (18, 0, 0), (-5 * B, -1 * s, -3 * B), (10 * B, 5 * s, 8 * B)); r.box('torso', hide, (-5.2 * B, 31 * s, 1.5 * B), (10.4 * B, 8 * s, 3.4 * B))
    # head of a bull, lowered
    r.bones['neck'].update(r=(24, 0, 0)); r.bones['head'].update(p=(0, 52 * s, -2.5 * s), r=(-14, 0, 0)); Y = lambda y: y * s
    r.box('neck', hide, (-4.6 * B, Y(48), -4.2 * B), (9.2 * B, 7 * s, 8 * B))
    h = r.box('head', hide, (-5 * s, Y(50.5), -9 * s), (10 * s, 10 * s, 10 * s)); r.box('head', hide, (-4 * s, Y(50), -14 * s), (8 * s, 6.6 * s, 6 * s)); m = r.box('head', skin(ramp('1e1214 3a2426 5c3c3c 846060 b08c88')), (-4.4 * s, Y(49.6), -17.4 * s), (8.8 * s, 6 * s, 4 * s))
    W = m['size'][0]; r.decal(m, 'n', 1, 2, ['oo' + ' ' * (W - 6) + 'oo', 'oo' + ' ' * (W - 6) + 'oo'], {'o': '100608'}); r.bone('jaw', 'head', (0, Y(51), -7 * s)); r.box('jaw', hide, (-3.4 * s, Y(48.2), -16 * s), (6.8 * s, 2.4 * s, 9 * s))
    HW, HH, _ = h['size']; r.decal(h, 'n', 1, 3, ['bbbb' + ' ' * (HW - 10) + 'bbbb', ' eee' + ' ' * (HW - 10) + 'eee ', '  ee' + ' ' * (HW - 10) + 'ee  '], {'b': '0c0406', 'e': 'ff4a1a*'})
    for sd in (-1, 1): r.decal(h, 'w' if sd < 0 else 'e', 1 if sd > 0 else -1, 3, ['eee', ' ee'] if sd > 0 else ['eee', 'ee '], {'e': 'ff4a1a*'})
    r.tilt('head', gold, (0, Y(49.4), -17.6 * s), (0, 0, 0), (-2 * s, -3.4 * s, -0.6 * s), (4 * s, 3.8 * s, 1 * s), name='ring'); r.decal(r.boxes[-1], 'n', 1, 1, ['-' * (r.boxes[-1]['size'][0] - 2)] * (r.boxes[-1]['size'][1] - 2), {'-': '-'}); r.decal(r.boxes[-1], 's', 1, 1, ['-' * (r.boxes[-1]['size'][0] - 2)] * (r.boxes[-1]['size'][1] - 2), {'-': '-'})
    r.box('head', hair(ramp('0c0608 1c0e0e 34201a 54382a')), (-3.6 * s, Y(59), -8.6 * s), (7.2 * s, 3.4 * s, 8 * s))
    for sd in (-1, 1):
        r.tilt('head', hide, (sd * 5 * s, Y(56.5), -3 * s), (0, sd * 14, sd * 24), (0 if sd > 0 else -6 * s, -1.6 * s, -1 * s), (6 * s, 3.2 * s, 2 * s), name=f'ear{"rl"[sd > 0]}')
        # horns: out, forward and up
        b = r.bone(f'horn{sd}', 'head', (sd * 4.4 * s, Y(58.6), -5 * s), (0, 0, sd * -12)); r.box(b, horn(rings=3.2, axis=0), ((4 if sd > 0 else -11) * s, Y(56.6), -7.2 * s), (7 * s, 4.2 * s, 4.2 * s)); r.box(b, gold, ((9.2 if sd > 0 else -11.2) * s, Y(56.4), -7.4 * s), (2 * s, 4.6 * s, 4.6 * s))
        c = r.bone(f'horn{sd}b', b, (sd * 10.6 * s, Y(58.6), -5 * s), (28, sd * 20, sd * -52)); r.box(c, horn(rings=3.2, axis=0), ((10 if sd > 0 else -17) * s, Y(57), -6.7 * s), (7 * s, 3.3 * s, 3.3 * s))
        d = r.bone(f'horn{sd}c', c, (sd * 16.6 * s, Y(58.6), -5 * s), (14, sd * 10, sd * -34)); r.box(d, horn(ramp('6e5a44 b09a78 e4d4b0 fff8e4'), 3.2, axis=0), ((16 if sd > 0 else -22.5) * s, Y(57.5), -6.1 * s), (6.5 * s, 2.2 * s, 2.2 * s))
    # belt of bronze with a cloth, straps over the chest, bracers, a broken shackle
    bz = metal(BRONZE, 0.5, 0.22, rivets=True); skirt(r, s, cloth(RED, 0.46, trim=GOLD, key=True, ragged=2), bz, 28, 13, 17.6, 14, bulk=1.1); r.box('hips', gold, (-2.6 * s, Y(26.4), -9.2 * s), (5.2 * s, 5 * s, 1.4 * s))
    for sd in (-1, 1): r.tilt('chest', wood(LEATHER), (0, Y(43.5), -6.3 * s), (0, 0, sd * 40), (-1.2 * s, -9 * s, -0.4 * s), (2.4 * s, 17.5 * s, 1 * s))
    r.box('chest', gold, (-2.1 * s, Y(41.6), -7.6 * s), (4.2 * s, 4.2 * s, 1.6 * s)); bracers(r, s, bz, o, 1.16, legs=False); ax = o['r_arm'][0]; r.tilt('r_arm', bz, (ax, Y(50.8), 0), (0, 0, -15), (-5.4 * s, -4 * s, -5.8 * s), (10.4 * s, 4.4 * s, 11.6 * s)); r.tilt('r_arm', horn(), (ax - 2 * s, Y(50.6), 0), (0, 0, -30), (-1.2 * s, 0, -1.2 * s), (2.4 * s, 6 * s, 2.4 * s))
    lx = o['l_arm'][0]; snake(r, 'l_fore', metal(IRON), (lx, Y(27.5), -4.6 * s), 3, 3 * s, 1.8 * s, 1.8 * s, 'chain', direction='down')
    snake(r, 'hips', hide, (0, Y(28), 5 * s), 4, 6 * s, 2.6 * s, 1.8 * s, 'tail', (28, 0, 0), (-8, 0, 0), 'down', tip=hair(ramp('0c0608 1c0e0e 34201a 54382a')))
    labrys(r, 'r_hand', o['r_hand'], 1.5 * s, L=30)
    moves_humanoid(r, beast=True, heavy=1.4, stride=26, arm=16, tail=['tail1', 'tail2', 'tail3', 'tail4'])
    r.anims['walk']['bones']['r_arm']['r'] = [[0, -14, 0, 8, 's'], [24, -14, 0, 8, 's']]
    humanoid_moves(r, s=s)
    # lowers the horns (10) and throws whoever is in front of them to the sky: 14
    r.anim('gore', 34, {'chest': '9 46,0,0 / 11 48,0,0 / 15 -26,0,0 i / 22 -22,0,0 / 34 0,0,0', 'head': '9 26,0,0 / 11 30,0,0 / 15 -44,0,0 i / 22 -36,0,0 / 34 0,0,0', 'neck': '9 16,0,0 / 15 -20,0,0 i / 22 -14,0,0 / 34 0,0,0', 'hips.p': '9 0,-7,3 / 15 0,1,-8 i / 22 0,0,-6 / 34 0,0,0', 'r_arm': '9 40,0,24 / 15 60,0,40 i / 34 0,0,0', 'l_arm': '9 40,0,-24 / 15 60,0,-40 i / 34 0,0,0', 'l_leg': '9 -40,0,-4 / 15 -30,0,0 i / 22 -20,0,0 / 34 0,0,0', 'l_shin': '9 56,0,0 / 15 20,0,0 i / 34 0,0,0', 'r_leg': '9 -6,0,4 / 15 24,0,0 i / 34 0,0,0', 'r_shin': '9 40,0,0 / 15 10,0,0 i / 34 0,0,0'})
    # scrapes the floor before running: 24
    r.anim('scrape', 24, {'chest': '8 38,0,0 / 24 44,0,0', 'torso': '8 12,0,0 / 24 14,0,0', 'head': '8 -14,0,0 / 14 0,0,10 / 24 -30,0,0', 'r_leg': '6 -30,0,0 / 11 34,0,0 i / 14 -30,0,0 / 19 34,0,0 i / 24 -12,0,0', 'r_shin': '6 40,0,0 / 11 20,0,0 / 14 40,0,0 / 19 20,0,0 / 24 40,0,0', 'l_leg': '6 -20,0,0 / 24 -20,0,0', 'l_shin': '6 34,0,0 / 24 34,0,0', 'hips.p': '6 0,-3,0 / 24 0,-3,0', 'r_arm': '8 34,0,24 / 24 34,0,24', 'l_arm': '8 34,0,-24 / 24 34,0,-24'}, hold=True)
    return r
