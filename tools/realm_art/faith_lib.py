"""What the art of the faiths shares: the boxes, materials and moves of tools/olympus_art, a tall body in armour, crosses, wings and flames.
Coordinates: pixels, x to the left of the figure, y up from the floor, z to its back."""
import sys, math, json
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]; sys.path[:0] = [str(ROOT / 'tools/dungeon_art'), str(ROOT / 'tools/olympus_art')]
import numpy as np
import rig
ASSETS = ROOT / 'realms/src/main/resources/assets/dragon_realms'; DATA = ROOT / 'realms/src/main/resources/data'
rig.OUT = ASSETS
from mobs_lib import *   # noqa: E402,F401,F403
from creatures import ALL
ALL.clear()

STEEL = ramp('1a1e28 38404e 646e7e 96a1b0 c4ccd6 e8edf2 ffffff'); GILT = ramp('4a2a0c 7e4e14 b67c22 dcaa3c f4d270 fdf0b4 ffffff'); LINEN_W = ramp('7a7a86 a6a6ae cbcac8 e4e1d8 f4f0e6 ffffff'); CRIMSON = ramp('3a0610 640c18 96141e c0242a dc4a40 f49080')
NIGHT = ramp('050407 0c0a10 17131c 27202c 3d3340 5e505e 8c7a86'); HELL = ramp('4a0404 960c08 e02a10 ff6a20 ffc050 fff4c0'); BLOOD = ramp('1e0206 3c060c 640c14 8c161a b83028 e06a50'); MAIL = ramp('14161c 2a2e38 484e5a 6c7480 98a0aa c4cad0'); HOLY = ramp('b87c22 e8b848 fbe08a fff6cc ffffff')
OLDWOOD = ramp('1c130c 36261a 54402c 755d42 987e5c c0a880'); MOSS = ramp('14200e 24381a 3a5626 547638 789a4e a6c078'); GREYSTONE = ramp('2c2e30 46494b 65686a 868988 a8aaa6 cccdc6')


def mail(colours=MAIL, seed=51):
    """rings of iron, one row against the next"""
    def m(f):
        a = f.i + (f.j // 1 % 2); t = 0.42 + 0.2 * (a % 2 == 0) + 0.12 * (noise(f.p, 3, seed) - 0.5) + around(f, 0.16) + form(f) * 0.5; return paint(f, t, colours, 9)
    return m


def crossed(base, colour=CRIMSON, side='n', w=0.2, y=0.6, span=0.8, tall=0.86, edge=None):
    """a cross painted over the cloth, on the sides that are named"""
    def m(f):
        rgb, a, g = base(f)
        if f.side not in side: return rgb, a, g
        W, H = f.w, f.h; th = max(1, round(W * w)); th += (W - th) % 2; c0 = (W - th) // 2; yc = round(H * (1 - y)); arm = (W - round(W * span)) // 2; top = round(H * (1 - tall)); bot = H - max(1, round(H * 0.1))
        v = (f.i >= c0) & (f.i < c0 + th) & (f.j >= top) & (f.j < bot); h = (f.i >= arm) & (f.i < W - arm) & (f.j >= yc) & (f.j < yc + th); on = (v | h)
        # the ends open a little, as those of the knights did
        if W >= 9: on |= ((f.i == arm) | (f.i == W - arm - 1)) & (f.j >= yc - 1) & (f.j < yc + th + 1); on |= ((f.j == top) | (f.j == bot - 1)) & (f.i >= c0 - 1) & (f.i < c0 + th + 1)
        lum = (rgb @ np.array([0.3, 0.55, 0.15])) / 255; red = paint(f, 0.3 + 0.42 * lum, colour, 9, ao=False)[0]
        return np.where(on[..., None], red, rgb), a, g
    return m


_cloth = cloth
def cloth(colours, *a, ragged=0, **k):
    """the same cloth, without the lower side where it is torn"""
    c = _cloth(colours, *a, ragged=ragged, **k)
    def m(f):
        rgb, al, g = c(f); return (rgb, al * 0, None) if ragged and f.side == 'd' else (rgb, al, g)
    return m


def knight_body(r, s, under, plate, trim, cloth_, k=0.86, leg=None, shoulders=True, feet=True, collar=True):
    """Tall and slender: legs are half of it. 64 * s pixels to the top of the head. Returns where hands and legs are."""
    leg = leg or plate; Y = lambda y: y * s; B = k * s; o = {}
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', (0, Y(32), 0)); r.bone('torso', 'hips', (0, Y(33.5), 0)); r.bone('chest', 'torso', (0, Y(39), 0)); r.bone('neck', 'chest', (0, Y(50.5), 0)); r.bone('head', 'neck', (0, Y(53), 0))
    r.box('hips', under, (-6 * B, Y(29), -3.9 * B), (12 * B, 5.4 * s, 7.8 * B)); r.box('torso', cloth_, (-5.5 * B, Y(33.2), -3.7 * B), (11 * B, 7 * s, 7.4 * B)); r.box('chest', cloth_, (-7.9 * B, Y(39), -4.6 * B), (15.8 * B, 11.6 * s, 9.2 * B), tag='chest'); chest = r.boxes[-1]
    r.box('neck', under, (-2.9 * B, Y(49.4), -2.9 * B), (5.8 * B, 4.6 * s, 5.8 * B))
    if collar: r.box('chest', plate, (-4.6 * B, Y(49.4), -4.2 * B), (9.2 * B, 2.6 * s, 8.6 * B)); r.box('chest', trim, (-4.9 * B, Y(51.2), -4.5 * B), (9.8 * B, 0.9 * s, 9.2 * B))
    for n, sd in SIDES:
        ax = sd * 10.6 * B; a = r.bone(f'{n}_arm', 'chest', (sd * 9.2 * B, Y(47.6), 0)); r.box(a, under, (ax - 2.6 * B, Y(37.4), -2.7 * B), (5.2 * B, 11.6 * s, 5.4 * B))
        if shoulders:
            for i, (w, h) in enumerate(((9, 3.4), (8.2, 3.2), (7.2, 3))): r.tilt(a, plate, (ax, Y(50.4 - i * 2.5), 0), (0, 0, sd * (20 - i * 6)), (-w / 2 * B, -h * s, -(4.7 - i * 0.35) * B), (w * B, h * s, (9.4 - i * 0.7) * B)); r.tilt(a, trim, (ax, Y(50.4 - i * 2.5), 0), (0, 0, sd * (20 - i * 6)), (-(w / 2 + 0.2) * B, -(h + 0.1) * s, -(4.9 - i * 0.35) * B), ((w + 0.4) * B, 0.8 * s, (9.8 - i * 0.7) * B)) if i in (0, 2) else 0
        f = r.bone(f'{n}_fore', a, (ax, Y(38), 0)); r.box(f, plate, (ax - 2.7 * B, Y(27.8), -2.8 * B), (5.4 * B, 9.6 * s, 5.6 * B)); r.box(f, trim, (ax - 3 * B, Y(35.8), -3.1 * B), (6 * B, 1 * s, 6.2 * B)); r.box(f, plate, (ax - 3.3 * B, Y(27.4), -3.4 * B), (6.6 * B, 3.6 * s, 6.8 * B)); r.tilt(f, plate, (ax, Y(38.4), 2.2 * B), (-20, 0, 0), (-1.9 * B, -2 * s, 0), (3.8 * B, 4 * s, 2 * B))
        h = r.bone(f'{n}_hand', f, (ax, Y(26.8), 0)); r.box(h, plate, (ax - 2.4 * B, Y(22.8), -2.7 * B), (4.8 * B, 4.6 * s, 5.4 * B)); r.box(h, under, (ax - sd * 2.9 * B - 0.9 * B, Y(23.6), -3 * B), (1.8 * B, 3 * s, 2 * B)); o[a] = (ax, Y(47.6)); o[h] = (ax, Y(24.6), 0)
        lx = sd * 3.4 * B; a = r.bone(f'{n}_leg', 'hips', (lx, Y(31), 0)); r.box(a, under, (lx - 3 * B, Y(15.6), -3.2 * B), (6 * B, 15.4 * s, 6.4 * B)); r.box(a, leg, (lx - 3.3 * B, Y(18.4), -3.6 * B), (6.6 * B, 9 * s, 4 * B))
        f = r.bone(f'{n}_shin', a, (lx, Y(16.4), 0)); r.box(f, leg, (lx - 2.9 * B, Y(9.4), -2.9 * B), (5.8 * B, 7 * s, 6.4 * B)); r.box(f, leg, (lx - 2.4 * B, Y(2.4), -2.3 * B), (4.8 * B, 7.4 * s, 4.9 * B)); r.box(f, trim, (lx - 3.1 * B, Y(14.6), -3.2 * B), (6.2 * B, 0.9 * s, 6.9 * B)); r.tilt(f, leg, (lx, Y(16.6), -2.9 * B), (0, 0, 45), (-2 * s, -2 * s, -1.1 * s), (4 * s, 4 * s, 2 * s)); r.tilt(f, trim, (lx, Y(16.6), -3.9 * B), (0, 0, 45), (-0.9 * s, -0.9 * s, -0.9 * s), (1.8 * s, 1.8 * s, 1.2 * s))
        h = r.bone(f'{n}_foot', f, (lx, Y(2.8), 0)); r.box(h, leg, (lx - 2.6 * B, 0, -5 * B), (5.2 * B, 3 * s, 8 * B)); r.box(h, leg, (lx - 1.7 * B, 0, -7.4 * B), (3.4 * B, 1.9 * s, 2.8 * B)); o[f'{n}_leg'] = lx
    return o, chest


def robes(r, s, mat, belt, y=33, length=21, k=0.86, d=8.6, w=13.4, side=None, split=True, sides=0.6, buckle=None):
    """a long surcoat: front and back follow the legs, the sides are shorter"""
    B = k * s; Y = lambda q: q * s
    for n, z, rot in (('skirt_f', -d / 2, -3), ('skirt_b', d / 2 - 1.1, 3)): r.bone(n, 'hips', (0, Y(y), z * B), (rot, 0, 0)); r.box(n, mat, (-w / 2 * B * 0.92, Y(y - length), z * B), (w * B * 0.92, length * s, 1))
    for n, sd in SIDES: x = sd * w / 2; r.bone(f'skirt_{n}', 'hips', (x * B, Y(y), 0), (0, 0, sd * -5)); r.box(f'skirt_{n}', side or mat, (x * B - 0.5, Y(y - length * sides), -d / 2 * B), (1, length * sides * s, d * B))
    r.box('hips', belt, (-(w / 2 + 0.4) * B, Y(y - 0.6), -(d / 2 + 0.4) * B), ((w + 0.8) * B, 2.4 * s, (d + 0.8) * B))
    if buckle: r.box('hips', buckle, (-1.7 * s, Y(y - 1.1), -(d / 2 + 1.3) * B), (3.4 * s, 3.4 * s, 1.2 * s))


def longsword(r, bone, at, s, L=34, name='weapon', blade=None, hilt=None, grip=None, w=3.6, guard=11, fire=None, gem=None, fuller=None, wavy=False):
    """points to the front; its edges are up and down"""
    x, y, z = at; blade = blade or metal(STEEL, 0.68, hammered=0.05); hilt = hilt or metal(GILT, 0.55); r.bone(name, bone, at); q = lambda m, c0, sz: r.box(name, m, (x + c0[0] * s, y + c0[1] * s, z + c0[2] * s), tuple(v * s for v in sz))
    q(grip or wood(LEATHER), (-0.8, -0.8, -3.6), (1.6, 1.6, 11)); q(hilt, (-1.5, -1.5, 7), (3, 3, 2.8)); q(hilt, (-1.1, -guard / 2, -5.4), (2.2, guard, 1.9))
    for sd in (-1, 1): q(hilt, (-1.4, sd * guard / 2 - 1.2, -5.9), (2.8, 2.4, 2.6))
    q(hilt, (-1.3, -1.9, -6.2), (2.6, 3.8, 2.8))
    if gem: q(gem, (-1.6, -1, -5.6), (3.2, 2, 1.8))
    z0 = -5.8; parts = ((0, 0.2, 1.05), (0.2, 0.86, 0.94), (0.86, 0.94, 0.66), (0.94, 1, 0.3)) if not wavy else tuple((i / 8, (i + 1) / 8, (1.15, 0.9, 1.2, 0.86, 1.1, 0.8, 0.86, 0.4)[i]) for i in range(8))
    for i, (a, b, k) in enumerate(parts): oy = (0.35 if i % 2 else -0.35) if wavy else 0; q(blade, (-0.45, -w * k / 2 + oy, z0 - L * b), (0.9, w * k, L * (b - a)))
    q(fuller or metal(MAIL, 0.4), (-0.55, -0.45, z0 - L * 0.74), (1.1, 0.9, L * 0.72))
    if fire:
        for i in range(5): h = (5, 7, 6, 5, 3.4)[i]; q(fire, (0, w * 0.3, z0 - L * (0.12 + i * 0.19) - 3), (0, h, 6)); q(fire, (0, -w * 0.3 - h * 0.5, z0 - L * (0.2 + i * 0.19) - 2), (0, h * 0.5, 5))


def halberd(r, bone, at, s, L=64, name='weapon', blade=None, shaft=None, trim=None):
    x, y, z = at; blade = blade or metal(STEEL, 0.64, hammered=0.06); trim = trim or metal(GILT, 0.55); r.bone(name, bone, at); q = lambda m, c0, sz: r.box(name, m, (x + c0[0] * s, y + c0[1] * s, z + c0[2] * s), tuple(v * s for v in sz)); t = -L * 0.6
    q(shaft or wood(ramp('2a1610 4c2c1c 74482c 9c6a40 c49460')), (-0.8, -0.8, t), (1.6, 1.6, L)); q(trim, (-1.2, -1.2, t - 0.6), (2.4, 2.4, 9)); q(trim, (-1.1, -1.1, L * 0.4 - 1), (2.2, 2.2, 3))
    for i, (h0, h, z0, l) in enumerate(((1, 2.4, -1, 5), (3.4, 2.4, -2.4, 8), (5.8, 1.8, -3.6, 11), (7.6, 1, -4.6, 13))): q(blade, (-(0.75 - i * 0.12), h0, t + z0 + 3), (1.5 - i * 0.24, h, l * 0.9))
    for h0, h, l in ((-3, 2, 3.4), (-5, 2, 2.2), (-6.8, 1.8, 1.2)): q(blade, (-0.5, h0, t + 5 - l / 2), (1, h, l))
    for z0, l, w in ((0, 6, 2.2), (6, 4, 1.5), (10, 3, 0.8)): q(blade, (-0.45, -w / 2, t - z0 - l), (0.9, w, l))


def kite(r, bone, at, s, name='shield', field=None, rim=None, emblem=CRIMSON, turn=(0, 0, 0)):
    """the long shield of the riders, seen from the front (-z)"""
    x, y, z = at; rim = rim or metal(STEEL, 0.6); field = field or cloth(LINEN_W, 0.62, folds=0.02); r.bone(name, bone, at, turn)
    rows = ((9.4, 2.4, 13), (6.2, 3.4, 15.6), (-1.6, 8, 16.4), (-6.6, 5.2, 14.4), (-11, 4.6, 11.4), (-14.6, 3.8, 7.8), (-17.4, 3, 4))
    for i, (y0, h, w) in enumerate(rows): e = 0.5 * abs(i - 2) * 0.12; r.box(name, rim, (x - w / 2 * s, y + y0 * s, z - 0.5 * s + e), (w * s, h * s + 0.05, 1.1 * s)); r.box(name, field, (x - (w / 2 - 0.9) * s, y + (y0 + (0.9 if i == len(rows) - 1 else 0)) * s, z - 1.1 * s + e), ((w - 1.8) * s, (h - (0.9 if i in (0, len(rows) - 1) else 0)) * s, 1.1 * s))
    c = cloth(emblem, 0.55, folds=0.04); r.box(name, c, (x - 1.5 * s, y - 14.4 * s, z - 1.6 * s), (3 * s, 24 * s, 0.9 * s)); r.box(name, c, (x - 6.4 * s, y + 0.4 * s, z - 1.6 * s), (12.8 * s, 3 * s, 0.9 * s)); g = metal(GILT, 0.6)
    r.tilt(name, g, (x, y + 1.9 * s, z - 1.6 * s), (0, 0, 45), (-1.9 * s, -1.9 * s, -1 * s), (3.8 * s, 3.8 * s, 1.4 * s))


def rest(r, moves=('idle', 'walk'), **turns):
    for m in moves: fixed(r, m, **turns)


def adopt(r, s, two=True, **k):
    """the moves of the others, for legs that are longer"""
    moves_humanoid(r, **k); humanoid_moves(r, two=two, s=s * 1.3)
