"""Who lives in the Echo: bodies, skins and moves. Two pixels for each unit, sixteen units to a block; the front looks towards -z."""
import math, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).resolve().parents[1] / 'legend_art'), str(Path(__file__).resolve().parents[1] / 'olympus_art')]
from sculpt import *
from bodies import snake, quadruped, SIDES

# nothing of what lives here has seen the sun: ash, bone, wet black. Warm light belongs to the stag alone
HOLLOW = ramp('0a1218 121e26 1e2e38 2e424c 465c64 6c8286'); PALE = ramp('2a2a2e 4a494c 6c6a6a 908c86 b4aea2 d6d0c0'); GLOW = ramp('0a3038 14606a 2ca0a4 8ce0dc e6fffa'); BONE = ramp('2c2823 4a433a 6e6556 958b77 bab09a dcd4c0'); DUSTY = ramp('242220 3c3934 58544c 7a7569 a19b8c c6c0b0')
CLAW = ramp('16181a 2a2d2e 44494a 686c6a 949690 c4c4b8'); ROBE = ramp('0c1016 161c25 232c38 35404d 4c5966 6e7c87'); GOLD = ramp('100f0c 211e17 353027 4d473a 696253 908877'); STONE = ramp('0f141b 1a222c 28323e 3a4654 52606e 7a8892'); LAMP = ramp('8a4a08 d08420 f8b848 ffe08c fffbe0'); ROSE = ramp('241f2c 443c50 6e6480 a098b0 d8d4e2')
FUR = ramp('0e1115 191e24 282f36 3b444b 556067 7e898c'); MOTH = ramp('1a1a1f 303036 4c4c52 6e6d70 959290 beb9b0'); SHELL = ramp('2c2823 4a433a 6e6556 958b77 bab09a dcd4c0'); FLESHY = ramp('1c2024 30363a 4a5254 6c7472 969a92 c2c2b6'); JELLY = ramp('0e151b 1a262e 2e3f48 4c6068 7a8c90 b2bebc')
GLASS = ramp('1e1b28 38334a 5e5876 908aa8 c6c2d8 f6f4ff')
ALL = {}


rough_flesh = flesh


def life(f): ALL[f.__name__] = f; return f


# ---- quiet planes: what is alive here is told by its shapes, by light on edges and by few marks, never by grain
def _plane(f, base, seed, much):
    """one tone for each side, a broad and soft change over it, a lit edge above and a dark one below"""
    e = f.edge / f.k; side = f.side not in 'ud'; t = base + much * (noise(f.p, 7.5, seed) - 0.5) + 0.05 * (np.round(noise(f.p, 2.4, seed + 1) * 3) / 3 - 0.5) + 0.07 * (0.5 - (2 * f.u - 1) ** 2) * side
    return t + 0.13 * (e < 0.55) * (f.t > 0.75) * side + 0.07 * (e < 0.55) * (f.side == 'u') - 0.06 * (e < 0.55) * (f.t < 0.25) * side


def flesh(colours, veins=None, spots=None, seed=51, base=0.42, rough=0.24):
    """as in sculpt.py, but smooth"""
    def m(f):
        rgb, al, _ = tone(f, _plane(f, base, seed, rough * 0.5), colours, steps=9); g = np.zeros(al.shape); gc = np.zeros(rgb.shape)
        if veins: q, a, _, _ = seams(f, *veins); rgb = np.where(a[..., None] > 0, q, rgb); gc, g = q, a
        if spots: _, _, (sc, sg) = rough_flesh(colours, None, spots, seed, base)(f); on = sg > 0; rgb = np.where(on[..., None], sc, rgb); gc = np.where(on[..., None], sc, gc); g = np.where(on, sg, g)
        return rgb, al, (gc, g)
    return m


def charred(colours, veins=None, seed=41, base=0.44, grain=(1.1, 3.2, 1.1), rough=0.3):
    """bone, stone and metal: smooth faces with a few chips along their edges"""
    def m(f):
        e = f.edge / f.k; t = _plane(f, base, seed, rough * 0.45); t = t + 0.13 * (e < 0.55) * (noise(f.p, 1.7, seed + 2) > 0.62)
        if not veins: return tone(f, t, colours, steps=9)
        q, a, line, w = seams(f, *veins); rgb, al, _ = tone(f, t - 0.14 * smooth(0.08, 0, line - w) * (w > 0.002), colours, steps=9); return np.where(a[..., None] > 0, q, rgb), al, (q, a)
    return m



def fire(colours, base=0.62, seed=15): return ember(colours, seed, 2.2, base, 0.5)


def skin_of(colours, x0, z0, sign, reach, a0=0, a1=90, seed=33, fold=5, light=GLOW, holes=0.9):
    """thin skin that lies flat, stretched between fingers that go out from a point: its border hangs in bows and shines a little"""
    def m(f):
        a, b = (f.x - x0) * sign, f.z - z0; ang = np.degrees(np.arctan2(b, np.maximum(a, 1e-3))); rad = np.hypot(a, b); k = np.abs(((ang - a0) / ((a1 - a0) / fold)) % 1 - 0.5) * 2; end = reach * (0.8 + 0.2 * k ** 1.5) - 0.8 * noise(np.stack([a, 0 * a, b], -1), 1.3, seed)
        on = (rad < end) & (ang >= a0 - 3) & (ang <= a1 + 3) & ~((noise(np.stack([a, 0 * a, b], -1), 2.6, seed + 4) > holes) & (rad > reach * 0.45)); t = 0.34 + 0.3 * k - 0.16 * (1 - k) + 0.16 * (noise(f.p, 1.8, seed + 1) - 0.5) + 0.22 * rad / reach
        rgb, _, _ = tone(f, t, colours, ao=0); rim = on & (rad > end - 0.9); vein = on & (np.abs(noise(np.stack([a, 0 * a, b], -1), 3.0, seed + 2) - 0.5) < 0.02); g = np.where(rim, 210.0, np.where(vein, 150.0, 0)); return rgb, np.where(on, 255.0, 0), (np.broadcast_to(light[2], rgb.shape), g)
    return m


def flick(L, *q): return ' / '.join(q + (f'{L} 0,0,0',))


# =========================================================================================== those who are dangerous
@life
def bell_golem():
    """What the city had for guards: a bell with legs and two fists that ring it. It has cracked, and out of the crack somebody looks."""
    r = Fine('bell_golem', 2, 1.0); st = charred(STONE, seed=61, base=0.7, rough=0.3); st2 = charred(STONE, seed=63, base=0.56); gd = charred(GOLD, seed=65, base=0.62, rough=0.26); gl = fire(GLOW, 0.5); dark = flesh(ramp('020203 060608 0c0b0f 151318'), seed=67); pale = flesh(PALE, seed=68, base=0.78)
    r.bone('root', None, (0, 0, 0)); r.bone('hips', 'root', (0, 15, 0)); r.box('hips', st, (-6.4, 12, -5), (12.8, 5, 10)); r.bone('chest', 'hips', (0, 17, 0))
    # the bell: wide below, and hollow; its clapper swings
    r.box('chest', gd, (-11.4, 16, -10), (22.8, 3.2, 20)); r.box('chest', gd, (-10, 19, -8.8), (20, 5, 17.6)); r.box('chest', gd, (-8.8, 24, -7.8), (17.6, 7, 15.6)); r.box('chest', gd, (-7, 31, -6.4), (14, 3, 12.8)); r.box('chest', dark, (-9.6, 15.4, -8.4), (19.2, 1, 16.8))
    for y, q in ((20.2, 10.3), (29.4, 9.1)): r.box('chest', st, (-q, y, -q + 1.2), (q * 2, 1, q * 2 - 2.4))
    # the crack, wider above than below. An ear lies against it from within, and a hand has come out and holds the edge
    for y, h, w, x in ((17, 4, 2.4, 0.8), (20.6, 4, 4.4, 0.2), (24.2, 7, 8.2, 0), (30.8, 2.6, 4.4, -0.6)): z = -10.2 if y < 19 else -9 if y < 24 else -8; r.box('chest', dark, (x - w / 2, y, z), (w, h, 1.2))
    r.bone('face', 'chest', (1.8, 26, -7)); r.box('face', pale, (0.2, 24.2, -8.5), (3.2, 6.6, 0.9)); r.box('face', pale, (0.9, 23.2, -8.4), (2, 1.4, 0.8)); r.box('face', dark, (0.9, 25.4, -8.7), (1.8, 4.2, 0.5)); r.box('face', pale, (1.5, 26, -8.9), (0.7, 2.6, 0.5)); r.box('face', pale, (0.1, 24.6, -8.9), (0.7, 5.8, 0.6)); r.box('face', pale, (0.6, 30.2, -8.9), (2.4, 0.7, 0.6))
    r.bone('grip', 'chest', (-1.6, 25.6, -7.6)); r.box('grip', pale, (-2.4, 24, -9.4), (2.2, 3.6, 1.6))
    for i, (y, L, rz) in enumerate(((28.0, 7.4, 16), (26.8, 8.4, 4), (25.6, 8.0, -8), (24.4, 6.4, -20))): a = r.tilt('grip', pale, (-1.6, y, -9.2), (0, 0, rz), (-L * 0.55, -0.5, -0.5), (L * 0.55, 1.05, 1)); b = r.tilt(a, pale, (-1.6 - L * 0.55, y, -9.2), (0, -34, -6), (-L * 0.48, -0.42, -0.4), (L * 0.5, 0.9, 0.9)); r.box(a, pale, (-1.6 - L * 0.55 - 0.65, y - 0.62, -9.9), (1.3, 1.3, 1.3))
    r.tilt('grip', pale, (-1.2, 24, -9.2), (0, 0, 66), (-4, -0.5, -0.5), (4, 1.1, 1))
    r.bone('clapper', 'chest', (0, 21, 0)); r.box('clapper', st, (-0.8, 12.4, -0.8), (1.6, 9, 1.6)); r.c('clapper', st, (0, 11.6, 0), (4.4, 4, 4.4))
    r.box('chest', st, (-10.6, 31.6, -5), (21.2, 5.4, 10.4)); r.box('chest', st2, (-6, 35.6, -4.4), (12, 3, 9))
    # where a head should be there is the loop by which it hung, and what is left of the chain
    r.bone('head', 'chest', (0, 37, -1)); r.box('head', st, (-4.4, 37.4, -3), (2.4, 8, 4.4)); r.box('head', st, (2, 37.4, -3), (2.4, 8, 4.4)); r.box('head', st, (-4.4, 44, -3), (8.8, 2.6, 4.4))
    for k in range(3): r.tilt('head', gd, (0.4 * k, 45 + k * 3.4, -0.8), (0, 90 * (k % 2), 14 * k), (-1.4, 0, -0.5), (2.8, 4.4, 1)); 
    for sd in (-1, 1): r.tilt('head', st, (sd * 3.2, 45.6, -1), (0, 0, sd * 24), (-1, 0, -1), (2, 4.4, 2))
    for n, sd in SIDES:
        a = r.bone(f'{n}_arm', 'chest', (sd * 12.6, 34, 0)); r.c(a, st, (sd * 13.4, 34, 0), (7, 7.4, 8)); r.box(a, st2, (sd * 13.4 - 2.4, 21, -2.6), (4.8, 12, 5.2)); r.tilt(a, st, (sd * 15, 37, 0), (0, 0, sd * -38), (-1.4, 0, -1.4), (2.8, 5, 2.8)); f = r.bone(f'{n}_fore', a, (sd * 13.4, 22, 0), (-10, 0, 0)); r.box(f, st, (sd * 13.4 - 3.6, 9, -4), (7.2, 13, 8)); r.box(f, gd, (sd * 13.4 - 4, 17, -4.4), (8, 2, 8.8)); h = r.bone(f'{n}_hand', f, (sd * 13.4, 9, 0)); r.box(h, st, (sd * 13.4 - 4.8, 2, -5.2), (9.6, 7.6, 10.4)); r.box(h, st2, (sd * 13.4 - 4.2, 1.2, -4.6), (8.4, 1.4, 9.2))
        g = r.bone(f'{n}_leg', 'hips', (sd * 4.8, 13.6, 0)); r.box(g, st2, (sd * 4.8 - 2.8, 6, -3), (5.6, 8, 6)); k = r.bone(f'{n}_shin', g, (sd * 4.8, 7, 0)); r.box(k, st, (sd * 4.8 - 3.8, 0, -5), (7.6, 7.4, 9.4)); r.box(k, gd, (sd * 4.8 - 4, 5, -5.2), (8, 1.4, 9.8))
    r.wave('idle', 80, {'chest': ((1.4, 0, 1), 0), 'clapper': ((7, 0, 5), 0.1), 'face.p': ((0.5, 0.2, 0), 0.3), 'face': ((0, 0, 4), 0.2), 'grip': ((0, 0, 3), 0.5, (0, 0, 0), 2), 'r_arm': ((2, 0, 1), 0.1, (0, 0, 4)), 'l_arm': ((2, 0, 1), 0.6, (0, 0, -4))})
    r.wave('walk', 34, {'hips.p': ((0, 1, 0), 0.06, (0, -0.4, 0), 2), 'hips': ((0, 7, 5), 0), 'chest': ((0, -9, -4), 0, (5, 0, 0)), 'clapper': ((16, 0, 10), 0.2, (0, 0, 0), 2), 'r_leg': ((-26, 0, 0), 0), 'l_leg': ((26, 0, 0), 0), 'r_shin': ((-14, 0, 0), 0.17, (14, 0, 0)), 'l_shin': ((-14, 0, 0), 0.67, (14, 0, 0)), 'r_arm': ((18, 0, 0), 0, (0, 0, 5)), 'l_arm': ((-18, 0, 0), 0, (0, 0, -5)), 'head': ((0, 5, 0), 0)})
    # a fist from the side: 15; both from above: 22; and it strikes itself: 24
    r.anim('swing', 34, {'chest': flick(34, '9 -6,34,0 o', '15 8,-36,0 i', '21 6,-34,0'), 'r_arm': flick(34, '9 -60,0,46 o', '15 -76,0,-34 i', '21 -70,0,-36'), 'r_fore': flick(34, '9 -40,0,0', '15 -6,0,0 i'), 'head': flick(34, '9 0,-30,0', '15 0,24,0'), 'l_leg': flick(34, '9 -10,0,0', '15 -24,0,0 i', '22 -20,0,0'), 'clapper': flick(34, '9 0,0,-26', '15 0,0,34 i', '22 0,0,-20')})
    r.anim('slam', 48, {'chest': flick(48, '14 -24,0,0 o', '18 -26,0,0', '22 32,0,0 i', '32 28,0,0'), 'r_arm': flick(48, '14 -166,0,14 o', '18 -170,0,14', '22 -70,0,0 i', '32 -66,0,0'), 'l_arm': flick(48, '14 -166,0,-14 o', '18 -170,0,-14', '22 -70,0,0 i', '32 -66,0,0'), 'hips.p': flick(48, '14 0,1,2', '22 0,-3,-2 i', '32 0,-3,-2'), 'clapper': flick(48, '14 40,0,0', '22 -40,0,0 i', '28 20,0,0', '34 -12,0,0'), 'head': flick(48, '14 -20,0,0', '22 -14,0,0')})
    r.anim('toll', 60, {'r_arm': flick(60, '16 -20,60,70 o', '20 -20,64,76', '24 -34,-30,-8 i', '30 -30,-20,10'), 'r_fore': flick(60, '16 -80,0,0 o', '24 -96,0,0 i', '30 -80,0,0'), 'l_arm': flick(60, '16 -20,-60,-70 o', '20 -20,-64,-76', '24 -34,30,8 i', '30 -30,20,-10'), 'l_fore': flick(60, '16 -80,0,0 o', '24 -96,0,0 i', '30 -80,0,0'), 'chest': flick(60, '16 -8,0,0', '24 6,0,0 i', '26 4,0,5', '29 4,0,-5', '32 3,0,4', '35 2,0,-4', '38 2,0,2'), 'clapper': flick(60, '16 0,0,0', '24 0,0,0', '27 0,0,50 o', '33 0,0,-50', '39 0,0,36', '45 0,0,-20'), 'head': flick(60, '16 20,0,0', '24 -26,0,0 i', '40 -20,0,0')})
    r.anim('death', 40, {'hips.p': '10 0,-1,0 / 20 0,-9,0 i', 'chest': '10 -10,0,8 o / 20 8,0,-8 i / 30 60,0,-6 i / 33 54,0,-6 / 36 58,0,-6', 'r_arm': '10 -50,0,30 / 26 -40,0,20', 'l_arm': '10 -50,0,-30 / 26 -40,0,-20', 'head': '10 -30,0,0 / 30 30,0,20', 'r_leg': '20 -60,0,14', 'l_leg': '20 40,0,-14', 'r_shin': '20 90,0,0', 'l_shin': '20 60,0,0', 'clapper': '16 0,0,40 / 24 0,0,-40 / 32 0,0,20 / 40 0,0,0'}, hold=True); return r


@life
def crystal_urchin():
    """Somebody curled up here, long ago, and the glass has grown through them. It still turns over in its sleep."""
    r = Fine('crystal_urchin', 2, 1.0); skn = flesh(PALE, seed=71, base=0.44); ink = flesh(FUR, seed=72, base=0.4); cr = lambda a, lo, l: spike(GLASS, GLASS[2:], axis=a, lo=lo, length=l, glow=0.3, rings=9); Y = 8.5
    r.bone('root', None, (0, 0, 0)); r.bone('body', 'root', (0, Y, 0)); r.bone('ball', 'body', (0, Y, 0)); r.c('ball', ink, (0, Y, 0), (9, 9.6, 9.6)); r.c('ball', skn, (0, Y + 1, 1), (6, 10.4, 10.4)); [r.c('ball', skn, (0, Y + 1.6, z), (10, 8, 1.1)) for z in (-2.6, -0.4, 1.8, 4)]; [r.c('ball', skn, (0, Y + 6 - abs(i - 1.5) * 0.7, -3.4 + i * 2.4), (1.8, 1.6, 1.5)) for i in range(4)]
    import random; q = random.Random(5); pts = [(math.acos(1 - 2 * (i + 0.5) / 26), math.pi * (1 + 5 ** 0.5) * i) for i in range(26)]
    for i, (th, ph) in enumerate(pts):
        x, y, z = math.sin(th) * math.cos(ph), math.cos(th), math.sin(th) * math.sin(ph)
        if z < -0.72: continue
        # the turn that brings +y of a box to where it points: first about x, then about z
        rx, rz = math.degrees(math.asin(-z)), math.degrees(math.atan2(x, y)); L = q.uniform(7, 15) * (0.6 if z < -0.3 or y < -0.4 else 1); w = q.uniform(1.4, 2.8); at = (x * 5, Y + y * 5, z * 5); k = r.bone(f'spine{i}', 'ball', at, (rx, 0, rz))
        r.box(k, cr(1, at[1] + 1, L), (at[0] - w / 2, at[1], at[2] - w / 2), (w, L * 0.7, w)); r.box(k, cr(1, at[1], L), (at[0] - w * 0.3, at[1] + L * 0.66, at[2] - w * 0.3), (w * 0.6, L * 0.4, w * 0.6))
    r.bone('head', 'ball', (0, Y, -5)); r.c('head', skn, (0, Y - 0.4, -7.4), (5.4, 6, 5)); r.c('head', skn, (0, Y + 1.6, -9.4), (4.4, 2.6, 1.6)); r.c('head', flesh(ramp('020203 060608 0c0b0f'), seed=74), (0, Y - 1.8, -9.8), (3.2, 2.8, 0.8)); r.c('head', skn, (0, Y - 3.8, -9), (3.8, 1.2, 2.4))
    # out of the mouth and where the eyes were
    for x, y, rx, rz, L, w in ((-0.6, Y - 1.8, 74, -12, 5, 1.3), (0.7, Y - 2, 88, 10, 6.4, 1.1), (0.1, Y - 1.4, 62, 2, 4, 0.9), (-1.3, Y + 1.4, 66, -16, 4.4, 1), (1.4, Y + 1.5, 70, 20, 3.4, 1)): r.tilt('head', cr(1, y, L), (x, y, -9.6), (rx, 0, rz), (-w / 2, 0, -w / 2), (w, L, w))
    for n, sd in SIDES:
        for m, z in (('f', -3.4), ('b', 3.6)): a = r.bone(f'{m}{n}_leg', 'body', (sd * 3.6, 4.6, z)); r.box(a, skn, (sd * 3.6 - 0.8, 1, z - 0.8), (1.6, 5, 1.6)); r.box(a, skn, (sd * 3.6 - 1.3, 0, z - 2), (2.6, 1.2, 2.8)); [r.box(a, skn, (sd * 3.6 - 1.3 + 0.95 * q, 0, z - 4.4), (0.7, 0.8, 2.6)) for q in range(3)]
    legs = ('fr', 'fl', 'br', 'bl'); r.wave('idle', 40, {'body.p': ((0, 0.4, 0), 0), 'ball.s': ((0.02, 0.02, 0.02), 0), 'head': ((3, 6, 0), 0.2)}); r.wave('walk', 10, {'body.p': ((0, 0.7, 0), 0, (0, 0, 0), 2), 'ball': ((0, 0, 4), 0), **{f'{n}_leg': ((-34, 0, 0), ph) for n, ph in (('fr', 0), ('bl', 0), ('fl', 0.5), ('br', 0.5))}})
    hid = lambda a, b, L: {f'{n}_leg.s': f'0 1 / {a} 0.01 / {b} 0.01 / {L} 1' for n in legs}
    # it pulls in its feet (12), rolls until 44
    r.anim('roll', 54, {'ball': '6 14,0,0 o / 12 0,0,0 / 44 1440,0,0 l / 54 1440,0,0 h', 'body.p': flick(54, '8 0,3,0 o', '12 0,-1.6,0 i', '44 0,-1.6,0'), 'head.s': '0 1 / 10 0.3 / 44 0.3 / 54 1', **hid(10, 44, 54)}); r.anims['roll']['bones']['ball']['r'][-1] = [54, 1440, 0, 0, 'h']
    r.anim('burst', 40, {'ball.s': '0 1 / 12 0.78 o / 16 0.74 / 18 1.24 i / 26 1.06 / 40 1', 'body.p': flick(40, '12 0,-2,0 o', '18 0,3,0 i', '24 0,0,0'), 'ball': flick(40, '14 0,0,8', '15 0,0,-8', '16 0,0,8')}); r.anim('bump', 20, {'body.p': flick(20, '5 0,0,3 o', '8 0,2,-7 i', '12 0,0,-4'), 'ball': flick(20, '5 -20,0,0 o', '8 30,0,0 i', '12 20,0,0')})
    r.anim('death', 28, {'body.p': '6 0,4,0 o / 14 0,-3,0 i', 'ball': '6 -30,0,20 / 14 0,0,100 i / 28 0,0,96', 'ball.s': '14 1,1,1 / 28 0.9,0.7,0.9', **{f'{n}_leg': '14 0,0,0 / 28 40,0,0' for n in legs}}, hold=True); return r
