"""What they throw, and what grows out of the floor."""
from mobs_lib import *
from mobs_wild import ice_shaft


@creature
def ice_spear():
    r = Rig('ice_spear'); r.bone('root', None, (0, 0, 0)); ice_shaft(r, 'root', (0, 0, 0), icy(0.72, 0.8), icy()); return r


@creature
def thorn():
    r = Rig('thorn'); r.bone('root', None, (0, 0, 0)); m = horn(ramp('4a1420 8c2a34 d06048 f8c08c'), 50, base=0.6)
    for w, z, l in ((2, 1, 3), (1.4, -1.6, 3), (0.7, -4, 3)): r.box('root', m, (-w / 2, -w / 2, z), (w, w, l))
    return r


@creature
def ice():
    r = Rig('ice'); r.bone('root', None, (0, 0, 0)); m = icy(0.6); h = icy(0.74, 0.7); parts = []
    for i, (x, z, w, l, a, b) in enumerate(((0, 0, 7, 27, 4, -4), (-6, -2, 5, 17, -6, 22), (6, 1, 5, 19, 6, -22), (1, -6, 4.4, 14, 26, -6), (-2, 6, 4.6, 16, -24, 8), (-8, 5, 3.4, 10, -20, 34), (8, -6, 3.4, 11, 24, -34))): parts.append(crystal(r, 'root', (x, -1, z), (a, 0, b), w, l, h if i == 0 else m, f'tooth{i}'))
    r.anim('grow', 44, {**{f'{n}.s': f'0 0.5,0.01,0.5 / {1 + i % 3} 0.6,0.05,0.6 / {3 + i % 3} 1.1,1.2,1.1 o / {6 + i % 3} 1,1,1 / 34 1,1,1 / 43 0.7,0.01,0.7 i' for i, n in enumerate(parts)}}, hold=True); return r


@creature
def roots():
    r = Rig('roots'); r.bone('root', None, (0, 0, 0)); m = wood(BARK, base=0.5); th = horn(ramp('4a1420 8c2a34 d06048 f8c08c'), 50, base=0.6); anims = {}
    # six roots that bend over and close
    for i in range(6):
        a = math.radians(60 * i); x, z = 14 * math.cos(a), 14 * math.sin(a); p = r.bone(f'arm{i}', 'root', (x, -2, z), (0, -60 * i + 90, 0)); q = (x, -2, z); prev = p
        for j, (l, w) in enumerate(((10, 4.4), (9, 3.6), (8, 2.8), (6, 1.8))):
            n = r.bone(f'r{i}{j}', prev, q, (0, 0, 0)); r.box(n, m, (q[0] - w / 2, q[1] - 0.5, q[2] - w / 2), (w, l + 1, w))
            if j < 3: r.tilt(n, th, (q[0] + (w / 2 - 0.4) * (1 if (i + j) % 2 else -1), q[1] + l * 0.5, q[2]), (0, 0, -70 if (i + j) % 2 else 70), (-0.5, 0, -0.5), (1, 3, 1))
            prev = n; q = (q[0], q[1] + l, q[2]); out, shut = ((-24, 14), (-16, 26), (-10, 30), (0, 34))[j]; anims[n] = f'0 {out * 0.4:.1f},0,0 / 10 {out},0,0 o / 16 {out},0,0 / 19 {shut},0,0 i / 56 {shut * 0.96:.1f},0,0 / 66 {out},0,0'
        anims[f'arm{i}.p'] = '0 0,-34,0 / 5 0,-30,0 / 12 0,-10,0 / 18 0,0,0 o / 56 0,0,0 / 66 0,-36,0 i'
    r.anim('grow', 66, anims, hold=True); return r


@creature
def bomb():
    r = Rig('bomb'); r.bone('root', None, (0, 0, 0)); m = metal(ramp('08080a 16161c 2a2a34 464652 6e6e7c a8a8b4'), 0.42); r.box('root', m, (-3, -3, -3), (6, 6, 6)); r.box('root', m, (-2, -3.7, -2), (4, 7.4, 4)); r.box('root', m, (-3.7, -2, -2), (7.4, 4, 4)); r.box('root', m, (-2, -2, -3.7), (4, 4, 7.4)); r.box('root', metal(BRONZE, 0.5), (-1.2, 3.4, -1.2), (2.4, 1.4, 2.4)); r.tilt('root', wood(ramp('6a5a3a a08a5a d0bc8a')), (0, 4.6, 0), (24, 0, 14), (-0.5, 0, -0.5), (1, 2.6, 1), name='fuse'); r.box('fuse', light(LAVA, 0.8), (-0.9, 7, -0.9), (1.8, 1.8, 1.8))
    a = r.boxes[3]; r.decal(a, 'n', 0, 1, ['e..e', '.kk.'], {'e': 'ff8a1e*', 'k': 'ffcc4a*'}); return r


@creature
def slag():
    r = Rig('slag'); r.bone('root', None, (0, 0, 0)); m = stone(ramp('0c0a0c 1e1a1e 36302e 544a44 7c6e62'), 0.42, veins=(LAVA, 6, 0.09, 0.7)); r.box('root', m, (-6, -5, -6), (12, 10, 12)); r.box('root', m, (-4.6, -6.6, -4.6), (9.2, 13.2, 9.2)); r.tilt('root', m, (0, 0, 0), (0, 45, 20), (-5, -4.6, -5), (10, 9.2, 10)); r.tilt('root', light(LAVA, 0.5), (0, 0, 0), (30, 20, 0), (-4.9, -4.9, -4.9), (9.8, 9.8, 9.8)); return r


@creature
def coral_trident():
    r = Rig('coral_trident'); r.bone('root', None, (0, 0, 0)); trident(r, 'root', (0, 0, 0), 0.62, mat=stone(CORAL, 0.54, dark=0.12), shaft=metal(DEEP, 0.5, hammered=0.3)); return r
