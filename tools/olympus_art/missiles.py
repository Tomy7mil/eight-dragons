"""What flies: every one lies along z with its point to the front and its middle at the origin."""
from creatures import *


@creature
def labrys_():
    r = Rig('labrys'); r.bone('root', None, (0, 0, 0)); labrys(r, 'root', (0, 0, 6), 1.0, L=30); return r


@creature
def spear_():
    r = Rig('spear'); r.bone('root', None, (0, 0, 0)); spear(r, 'root', (0, 0, 6), 0.8, L=52, tassel=hair(RED)); return r


@creature
def trident_():
    r = Rig('trident'); r.bone('root', None, (0, 0, 0)); trident(r, 'root', (0, 0, 8), 1.0, L=52); return r


@creature
def harpe_():
    r = Rig('harpe'); r.bone('root', None, (0, 0, 0)); harpe(r, 'root', (0, 0, 10), 1.0); return r


@creature
def arrow_():
    r = Rig('arrow'); r.bone('root', None, (0, 0, 0)); r.box('root', wood(), (-0.5, -0.5, -9), (1, 1, 18)); r.box('root', metal(SILVER, 0.6), (-1.5, -0.5, -12), (3, 1, 3)); r.box('root', metal(SILVER, 0.7), (-0.5, -0.5, -14), (1, 1, 2))
    r.box('root', feathers(RED, 3, cut=False), (-2.5, 0, 5), (5, 0, 5)); r.box('root', feathers(RED, 3, cut=False), (0, -2.5, 5), (0, 5, 5)); return r


@creature
def rock_():
    r = Rig('rock'); r.bone('root', None, (0, 0, 0)); m = stone(ramp('241f28 3e3640 5c5058 7c6c6c a08e84 c8b8a4'), 0.5, veins=(LAVA, 7, 0.05, 0.35)); r.box('root', m, (-8, -7, -8), (16, 14, 16)); r.box('root', m, (-6, -9, -6), (12, 18, 12)); r.tilt('root', m, (0, 0, 0), (0, 45, 0), (-7, -6, -7), (14, 12, 14)); r.tilt('root', m, (0, 0, 0), (40, 0, 20), (-7, -7, -7), (14, 14, 14)); return r


@creature
def skull_():
    r = Rig('skull'); r.bone('root', None, (0, 0, 0)); b = bone_mat(); a = r.box('root', b, (-4, -2, -4), (8, 7, 8)); r.box('root', b, (-3, -5, -4), (6, 3, 5)); r.decal(a, 'n', 1, 2, ['ee..ee', 'ee..ee', '..kk..'], {'e': '3fe0d0*', 'k': '1a1210'}); r.decal(r.boxes[1], 'n', 0, 0, ['k.k.k.', '.k.k.k'], {'k': '2a1f1a'})
    r.box('root', horn(), (-5.5, 3, -2), (1.5, 4, 3)); r.box('root', horn(), (4, 3, -2), (1.5, 4, 3)); return r


def bone_mat(): return stone(BONE, 0.6, 21, dark=0.12)
