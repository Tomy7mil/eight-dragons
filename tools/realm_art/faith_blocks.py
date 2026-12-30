"""The pieces of the temples: built with the same boxes as the figures, painted, and written as models of the game with one texture each.
python3 faith_blocks.py <folder for the previews> [names]"""
from faith_lib import *
from PIL import Image
rig.SIZES = [(32, 32), (64, 64), (128, 128), (256, 256)]
ID = 'dragon_realms'; BLOCKS = {}
RACES = dict(human=0xD8B48A, elf=0x9ADF8A, dwarf=0xE08A3A, orc=0x7FAE4E, dragonborn=0xE0502E, feline=0xF0B04A, lycan=0x9AA4B8, tiefling=0xC83A4A, triton=0x3AB8C8, fae=0xF08AD8, revenant=0x6AE8C8, stonekin=0xA89A84)
marble = stone(MARBLE, 0.62, dark=0.14); gold = metal(GILT, 0.56); darkgold = metal(ramp('2a1408 5e3412 94601e c4902e e8c460 fff0b0'), 0.46); oak = wood(ramp('24130c 43261a 6a3e26 8f5a36 b47c4e d4a474')); ebony = wood(ramp('0c0808 1a1212 2c1e1c 42302a 5e483e 80685a')); black = stone(ramp('08070c 121019 1e1a28 2e283a 443c52 60566e'), 0.5, dark=0.3); hot = (HELL, 5, 0.06, 0.5)
blackhot = stone(ramp('08070c 121019 1e1a28 2e283a 443c52 60566e'), 0.5, veins=hot, dark=0.2); iron = metal(NIGHT, 0.52); redhot = light(HELL, 0.6); wax = plain('f0e6cc'); blackwax = plain('241c26'); linen = cloth(LINEN_W, 0.66, folds=0.08); page = plain('efe4c8'); mossy = stone(GREYSTONE, 0.52, moss=0.42); grey = stone(GREYSTONE, 0.55); glow = light(ramp('8a8a8a b8b8b8 dcdcdc f6f6f6 ffffff'), 0.7); bone = bone_mat()


def block(f): BLOCKS[f.__name__] = f; return f
def new(name): r = Rig(name); r.bone('root', None, (0, 0, 0)); return r
def B(r, m, x, y, z, w, h, d, **k): return r.box('root', m, (x - w / 2, y, z - d / 2), (w, h, d), **k)   # in the middle of x and z, y is its foot
def T(r, m, x, y, z, turn, w, h, d, name=None): return r.tilt('root', m, (x, y, z), turn, (-w / 2, 0, -d / 2), (w, h, d), name=name)


def octagon(r, m, y, h, w, x=0, z=0):
    """two boxes and their turn, as round as this gets"""
    k = 0.4142
    for i in range(4): T(r, m, x, y, z, (0, i * 45, 0), w * k + 0.3, h, w - (i % 2) * 0.02)


def candle(r, x, y, z, h=3.4, w=1.2, m=wax, fire=LAVA):
    B(r, m, x, y, z, w, h, w); B(r, plain('2a1c14'), x, y + h, z, 0.3, 0.5, 0.3); a = flame(fire, seed=int(abs(x * 7 + z * 3)) + 4)
    r.tilt('root', a, (x, y + h + 0.3, z), (0, 45, 0), (-0.8, 0, 0), (1.6, 2.4, 0)); r.tilt('root', a, (x, y + h + 0.3, z), (0, -45, 0), (-0.8, 0, 0), (1.6, 2.4, 0))


def fire(r, y, w, h, m):
    for i in range(3): r.tilt('root', m[i % len(m)], (0, y, 0), (0, i * 60 + 15, 0), (-w / 2, 0, 0), (w, h, 0))


def cross(r, m, x, y, z, h, w=1.0, d=0.8, up=0.64, span=0.56, ends=None):
    B(r, m, x, y, z, w, h, d); B(r, m, x, y + h * up, z, h * span, w, d)
    if ends:
        for px, py in ((x, y + h - 0.2), (x - h * span / 2, y + h * up + w / 2 - 0.8), (x + h * span / 2, y + h * up + w / 2 - 0.8)): B(r, ends, px, py, z, w * 1.5, 1.6, d * 1.4)


def book(r, x, y, z, cover, turn=(-24, 0, 0), s=1.0):
    n = r.bone('book', 'root', (x, y, z), turn)
    for sd in (-1, 1): r.tilt(n, cover, (x, y, z), (0, 0, sd * 5), (0 if sd > 0 else -3.6 * s, 0, -2.6 * s), (3.6 * s, 0.5, 5.2 * s)); r.tilt(n, page, (x, y + 0.5, z), (0, 0, sd * 5), (0 if sd > 0 else -3.3 * s, 0, -2.3 * s), (3.3 * s, 0.5, 4.6 * s)); r.decal(r.boxes[-1], 'u', 0, 1, ['.kk', '...', '.kk'], {'k': '6a5a48'})


# ---------------------------------------------------------------- the church

@block
def holy_altar():
    r = new('holy_altar'); B(r, marble, 0, 0, 0, 16, 1.6, 14); B(r, marble, 0, 1.6, 0.4, 13.4, 9.6, 10.6); B(r, marble, 0, 11, 0, 16, 2, 13.4); B(r, gold, 0, 10.6, 0, 14.6, 0.7, 11.8)
    for sx in (-1, 1):
        for sz in (-1, 1): B(r, marble, sx * 6.3, 1.6, sz * 4.6 + 0.4, 2, 9, 2); B(r, gold, sx * 6.3, 1.6, sz * 4.6 + 0.4, 2.4, 0.9, 2.4); B(r, gold, sx * 6.3, 9.6, sz * 4.6 + 0.4, 2.4, 0.9, 2.4)
    # linen over the table, and the cloth of the front with its cross
    B(r, linen, 0, 12.9, 0, 12, 0.4, 13.8); B(r, cloth(LINEN_W, 0.64, trim=GILT, folds=0.1), 0, 10.4, -6.9, 12, 2.6, 0.4); B(r, crossed(cloth(CRIMSON, 0.5, folds=0.1, trim=GILT), GILT, w=0.16, y=0.6, span=0.6), 0, 2.2, -5.3, 8.6, 8.4, 0.6)
    B(r, gold, 0, 13.3, 3.6, 4, 0.9, 2.6); cross(r, gold, 0, 14, 3.6, 9.4, 1.1, 1, ends=metal(GILT, 0.68))
    for sx in (-1, 1): B(r, gold, sx * 5.4, 13.3, 3.4, 2, 1.2, 2); candle(r, sx * 5.4, 14.4, 3.4, 4)
    book(r, 0, 13.6, -1.6, cloth(CRIMSON, 0.4), (-14, 0, 0), 0.8); B(r, gold, 4.6, 13.3, -2.6, 1.4, 0.5, 1.4); B(r, gold, 4.6, 13.7, -2.6, 0.6, 1.6, 0.6); B(r, gold, 4.6, 15.2, -2.6, 1.8, 1.7, 1.8); return r


@block
def holy_font():
    r = new('holy_font'); octagon(r, marble, 0, 1.4, 9); octagon(r, marble, 1.4, 1, 6.6); octagon(r, marble, 2.4, 5, 3.6); octagon(r, gold, 7, 0.8, 4.6); octagon(r, marble, 7.6, 1.6, 7); octagon(r, marble, 9, 1.2, 9.4)
    for i in range(8): a = math.radians(i * 45); T(r, marble, 4.6 * math.sin(a), 10, 4.6 * math.cos(a), (0, i * 45, 0), 4.6, 2.4, 1.3); T(r, gold, 4.7 * math.sin(a), 12.2, 4.7 * math.cos(a), (0, i * 45, 0), 4.7, 0.5, 1.5)
    octagon(r, water(), 10, 1.6, 8.2); cross(r, gold, 0, 11.4, 3.9, 6.4, 0.8, 0.7); return r


def water(colours='1c4a7a 3078ac 58a8d4 94d4ee d4f4ff', g=0):
    c = ramp(colours)
    def m(f): return paint(f, 0.5 + 0.5 * (noise(f.p, (2.6, 1, 2.6), 5) - 0.5) + 0.2 * (noise(f.p, 1.2, 6) > 0.72), c, 6, ao=False)
    return m


@block
def confessional():
    r = new('confessional'); B(r, oak, 0, 0, 0, 16, 1.4, 14); B(r, oak, 0, 1.4, 5.9, 15, 24, 1.2)
    for x in (-7.3, -2.4, 2.4, 7.3): B(r, oak, x, 1.4, -5.2, 1.5, 24, 1.5)
    for sd in (-1, 1): B(r, oak, sd * 7.2, 1.4, 0.4, 1, 24, 11); B(r, oak, sd * 2.4, 1.4, 0.4, 0.8, 24, 11)
    B(r, ebony, 0, 1.4, -4.6, 3.4, 9.6, 1); B(r, darkgold, 0, 11, -4.8, 3.6, 0.8, 1.3); B(r, cloth(PURPLE, 0.42, folds=0.3, wide=2), 0, 11.6, -4.2, 3.6, 11, 0.7)
    # two kneelers behind curtains, with the lattice through which one speaks
    for sd in (-1, 1):
        x = sd * 4.85; B(r, cloth(PURPLE, 0.46, folds=0.32, wide=2.2, trim=GILT), x - sd * 0.9, 6, -4.6, 2.6, 18, 0.7); B(r, plain('140a0a'), x, 1.4, -2.6, 3.6, 23, 0.4); B(r, oak, x, 1.4, -4.4, 3.4, 2.4, 2.6); B(r, cloth(CRIMSON, 0.5), x, 3.8, -4.4, 3, 0.7, 2.4)
        k = B(r, oak, sd * 7.4, 9, -0.5, 1, 7, 6); r.decal(k, 'e' if sd > 0 else 'w', 1, 1, ['k.k.', '.k.k', 'k.k.', '.k.k', 'k.k.'], {'k': '1c0e0a'})
    B(r, oak, 0, 25.2, 0, 16, 1.8, 14); B(r, darkgold, 0, 24.6, 0, 15.6, 0.8, 13.4)
    for i, (w, h) in enumerate(((11, 1.2), (7, 1.2), (3.4, 1))): B(r, oak, 0, 27 + i * 1.1, -3 + i * 0.6, w, h, 6)
    B(r, gold, 0, 28.6, -5.9, 0.9, 3.4, 0.7); B(r, gold, 0, 30.2, -5.9, 2.6, 0.8, 0.7)
    for x in (-4.85, 0, 4.85): b = B(r, oak, x, 21.4, -5.3, 4, 3.6, 1); r.decal(b, 'n', 0, 1, ['.kk.', 'k..k'], {'k': '3a2014'})
    return r


@block
def church_bell():
    r = new('church_bell'); B(r, marble, 0, 0, 0, 14, 1.4, 6)
    for sd in (-1, 1): B(r, oak, sd * 6, 1.4, 0, 1.8, 13.6, 2.2); T(r, oak, sd * 6, 2, 0, (28, 0, 0), 1.2, 6, 1.2); T(r, oak, sd * 6, 2, 0, (-28, 0, 0), 1.2, 6, 1.2); B(r, gold, sd * 6, 14.4, 0, 2.2, 0.9, 2.6); r.tilt('root', oak, (sd * 5.4, 10, 0), (0, 0, sd * -45), (-0.5, 0, -0.6), (1, 4.6, 1.2))
    B(r, oak, 0, 13, 0, 15.6, 2, 2.4); cross(r, gold, 0, 15, 0, 4.6, 0.8, 0.7); return r


def disc_floor(draw, W=96):
    """something flat of three by three blocks, painted by a function of x and y from -1 to 1"""
    j, i = np.mgrid[0:W, 0:W] + 0.5; x, y = i / W * 2 - 1, j / W * 2 - 1; rgb, a = draw(x, y); return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 255)]).astype(np.uint8), 'RGBA')


def line(x, y, p, q, w):
    d = np.array(q, float) - p; L = np.hypot(*d); d /= L; u = (x - p[0]) * d[0] + (y - p[1]) * d[1]; return (np.abs((x - p[0]) * d[1] - (y - p[1]) * d[0]) < w) & (u > -w) & (u < L + w)


def shade(x, y, on, colours, seed=3, base=0.6, a=255):
    p = np.stack([x * 24, y * 24, 0 * x], -1); t = np.clip(base + 0.5 * (noise(p, 2.6, seed) - 0.5) + 0.2 * (noise(p, 1.1, seed + 1) - 0.5), 0, 0.99) * (len(colours) - 1); k = np.floor(t).astype(int); return colours[k], np.where(on, float(a), 0)


def star5(x, y, R, w, turn=180):
    p = [(R * math.sin(math.radians(turn + i * 144)), -R * math.cos(math.radians(turn + i * 144))) for i in range(6)]; return np.any([line(x, y, p[i], p[i + 1], w) for i in range(5)], 0)


FLOORS = {}
def floor_(name):
    def g(f): FLOORS[name] = f; return f
    return g


@floor_('pentagram')
def f_pentagram(x, y):
    d = np.hypot(x, y); a = np.arctan2(y, x); on = (np.abs(d - 0.93) < 0.026) | (np.abs(d - 0.76) < 0.018) | star5(x, y, 0.75, 0.024); tick = (np.abs(d - 0.845) < 0.045) & (np.abs(((a / math.tau * 20) % 1) - 0.5) < 0.16) & ((np.floor(a / math.tau * 20) % 3) != 0); on |= tick | (d < 0.06)
    rgb, al = shade(x, y, on, HELL, base=0.52); halo = np.clip(1 - np.abs(d - 0.93) / 0.07, 0, 1) * 0.35 + np.clip(1 - d, 0, 1) * 0.12; return np.where((al > 0)[..., None], rgb, np.array([150, 14, 10.])), np.where(al > 0, 255, np.where(d < 0.99, halo * 255, 0))


@floor_('holy_seal')
def f_seal(x, y):
    d = np.hypot(x, y); cr = ((np.abs(x) < 0.1 + 0.12 * np.clip(np.abs(y) - 0.4, 0, 1)) & (np.abs(y) < 0.7)) | ((np.abs(y) < 0.1 + 0.12 * np.clip(np.abs(x) - 0.4, 0, 1)) & (np.abs(x) < 0.7)); ring = (np.abs(d - 0.93) < 0.045) | (np.abs(d - 0.79) < 0.02); g, _ = shade(x, y, d < 1, GILT, base=0.62); m, _ = shade(x, y, d < 1, MARBLE, 9, 0.62); red, _ = shade(x, y, d < 1, CRIMSON, 5, 0.5); a = np.arctan2(y, x); petals = (d > 0.3) & (d < 0.7) & (np.abs(((a / math.tau * 4) % 1) - 0.5) < 0.16)
    rgb = np.where((ring | (cr & (np.maximum(np.abs(np.abs(x) - 0), 0) > -1)))[..., None], g, np.where(petals[..., None], red, m)); inner = cr & ~(((np.abs(x) < 0.05) & (np.abs(y) < 0.62)) | ((np.abs(y) < 0.05) & (np.abs(x) < 0.62))); rgb = np.where((cr & ~inner)[..., None], red, rgb); return rgb, np.where(d < 0.975, 255, 0)


@floor_('shrine_circle')
def f_circle(x, y):
    d = np.hypot(x, y); a = np.arctan2(y, x); q = (a / math.tau * 12) % 1; n = np.floor(a / math.tau * 12); on = (np.abs(d - 0.93) < 0.022) | (np.abs(d - 0.66) < 0.018); r = (d - 0.8) / 0.1; s = (q - 0.5) / 0.22
    glyph = (np.abs(r) < 1) & (np.abs(s) < 1) & ((np.abs(s) < 0.22) | (np.abs(r - np.where(n % 3 == 0, s, np.where(n % 3 == 1, -s, 0.6 - np.abs(s) * 1.2))) < 0.24)); sp = np.abs(((d / 0.6 * 1.6 - a / math.tau * 3) % 1) - 0.5) < 0.1; on |= glyph | (sp & (d < 0.6) & (d > 0.08)); rgb, al = shade(x, y, on, ramp('8a8a8a b8b8b8 dcdcdc f6f6f6 ffffff'), base=0.65); return rgb, al


@block
def pulpit():
    r = new('pulpit'); B(r, marble, 0, 0, 0, 13, 1.4, 11); B(r, oak, 0, 1.4, 0.4, 9.4, 11, 7.4); B(r, oak, 0, 12, 0.2, 12.4, 1.4, 9.4); B(r, gold, 0, 11.4, 0.2, 11, 0.7, 8.4)
    for sd in (-1, 1): B(r, oak, sd * 4.7, 1.4, -3, 1.6, 10.6, 1.6); B(r, gold, sd * 4.7, 1.4, -3, 2, 0.8, 2); B(r, gold, sd * 4.7, 11, -3, 2, 0.8, 2)
    B(r, crossed(cloth(LINEN_W, 0.62, folds=0.08, trim=GILT), CRIMSON, w=0.16, y=0.62, span=0.62), 0, 4, -3.7, 6, 9, 0.5); B(r, oak, 0, 13, -3.4, 10.4, 3.6, 1.6); r.tilt('root', oak, (0, 16.8, -4), (-24, 0, 0), (-5.6, 0, 0), (11.2, 1, 9)); n = r.boxes[-1]['bone']; r.tilt(n, oak, (0, 17.8, 4), (0, 0, 0), (-5.6, 0, 0), (11.2, 0.7, 0.8))
    b = r.bone('book', n, (0, 17.8, 0.6))
    for sd in (-1, 1): r.tilt(b, cloth(CRIMSON, 0.4), (0, 17.8, 0.6), (0, 0, sd * 4), (0 if sd > 0 else -4.4, 0, -3), (4.4, 0.5, 6)); r.tilt(b, page, (0, 18.3, 0.6), (0, 0, sd * 4), (0 if sd > 0 else -4.1, 0, -2.7), (4.1, 0.5, 5.4)); r.decal(r.boxes[-1], 'u', 0, 1, ['.kk.', '.kkk', '.kk.', '.kkk'], {'k': '6a5a48'})
    for sd in (-1, 1): B(r, gold, sd * 5.2, 13.4, 3.6, 1.4, 1.6, 1.4); candle(r, sd * 5.2, 15, 3.6, 3)
    return r


@block
def holy_brazier():
    r = new('holy_brazier'); octagon(r, marble, 0, 1.2, 8); octagon(r, gold, 1.2, 0.8, 5)
    for i in range(3): a = i * 120 + 30; T(r, gold, 1.4 * math.sin(math.radians(a)), 1.4, 1.4 * math.cos(math.radians(a)), (12, a, 0), 1.2, 8, 1.2)
    octagon(r, gold, 4.4, 1, 3); octagon(r, gold, 8.6, 1.4, 6); octagon(r, gold, 10, 1.6, 8.6); octagon(r, metal(GILT, 0.68), 11.4, 0.9, 9.6); octagon(r, redhot, 11.7, 0.9, 7.6); fire(r, 12.2, 8, 10, [flame(ramp('b04a08 f08a1c ffcc4a fff2a8 ffffff'), 21), flame(ramp('b04a08 f08a1c ffcc4a fff2a8 ffffff'), 33)]); return r


def candelabrum(name, m, w, f, foot):
    r = new(name); octagon(r, foot, 0, 1.2, 7); octagon(r, m, 1.2, 1, 4.4); B(r, m, 0, 2, 0, 1.3, 13, 1.3)
    for y in (5, 9.6): B(r, m, 0, y, 0, 2.2, 1.2, 2.2)
    for x, y in ((6, 14.6), (3.2, 16.4)):
        for sd in (-1, 1): B(r, m, sd * x / 2, 10.6 + (3.2 - x) * 0.4 + 1.6, 0, x, 0.9, 0.9); B(r, m, sd * x, 10.6 + (3.2 - x) * 0.4 + 1.6, 0, 0.9, y - 12 - (3.2 - x) * 0.4, 0.9); B(r, m, sd * x, y, 0, 2, 0.8, 2); candle(r, sd * x, y + 0.7, 0, 3, 1.1, w, f)
    B(r, m, 0, 15, 0, 1, 3, 1); B(r, m, 0, 18, 0, 2.2, 0.8, 2.2); candle(r, 0, 18.7, 0, 3.6, 1.2, w, f); return r


@block
def candelabra(): return candelabrum('candelabra', gold, wax, LAVA, marble)
@block
def black_candelabra(): return candelabrum('black_candelabra', iron, blackwax, ramp('6a0808 c01414 ff3a2a ff9a6a ffe0c0'), black)


@block
def crucifix():
    r = new('crucifix'); B(r, marble, 0, 0, 0, 8, 1.6, 6); B(r, marble, 0, 1.6, 0, 5.4, 1.6, 4); cross(r, oak, 0, 3, 0, 27, 2.2, 1.8, 0.68, 0.6, ends=gold); T(r, gold, 0, 22.4, -0.9, (0, 0, 45), 2.6, 2.6, 0.8)
    for i in range(8): r.tilt('root', gold, (0, 22.4 + 1.3 * 1, 0.2), (0, 0, i * 45 + 22.5), (-0.35, 2.4, -0.3), (0.7, 3.4 if i % 2 else 2.6, 0.6))
    return r


def figure(r, s, base, body, robe_, wings_=None, skin_=None, pray=True, female=True):
    """somebody of stone, standing on a pedestal: thin boxes over the bones of the others"""
    Y = lambda y: base + y * s; q = lambda bone, m, lo, sz, **k: r.box(bone, m, (lo[0] * s, Y(lo[1]), lo[2] * s), tuple(v * s for v in sz), **k); sk = skin_ or body
    r.bone('torso', 'root', (0, Y(30), 0), (0, 0, 0)); q('torso', robe_, (-5, 28, -3.4), (10, 13, 6.8)); q('torso', robe_, (-6.4, 40, -3.8), (12.8, 9, 7.6)); q('torso', sk, (-1.8, 48, -1.8), (3.6, 4, 3.6)); r.bone('head', 'torso', (0, Y(51), 0), (12 if pray else 0, 0, 0))
    for i, (w, d, h) in enumerate(((11, 7.6, 12), (13, 9.4, 11), (15, 11.4, 8))): q('root', robe_, (-w / 2, 20 - i * 9.6 if i < 2 else 0, -d / 2), (w, h, d))
    return Y, q, sk


@block
def angel_statue():
    r = new('angel_statue'); s = 0.4; m = marble; ro = stone(ramp('8c8890 aca8aa cac5c2 e0dbd4 f0ece2 fffcf4'), 0.6, dark=0.05); fold = mix(ro, stone(ramp('8c8890 aca8aa cac5c2 e0dbd4 f0ece2 fffcf4'), 0.38, dark=0), lambda f: (np.sin((f.x if f.side in 'ns' else f.z) * 2.6 + 0.12 * f.y) > 0.5) & (f.side not in 'ud'))
    B(r, m, 0, 0, 0, 12, 1.6, 12); B(r, m, 0, 1.6, 0, 9.6, 3, 9.6); B(r, m, 0, 4.4, 0, 11, 1.2, 11); b = r.boxes[-2]; r.decal(b, 'n', 1, 1, ['g' * (b['size'][0] - 2)], {'g': 'c8963a'})
    Y, q, sk = figure(r, s, 5.6, m, fold); h = q('head', sk, (-3.4, 52, -3.6), (6.8, 8, 7)); r.decal(h, 'n', 0, 1, ['k.k'], {'k': '8a8690'}); q('head', stone(ramp('9a9288 bcb4a8 d8d0c4 ece6da faf6ee'), 0.55), (-4, 56, -4), (8, 5, 8)); q('head', stone(ramp('9a9288 bcb4a8 d8d0c4 ece6da faf6ee'), 0.5), (-4, 47, 0.6), (8, 10, 3.6))
    for n, sd in SIDES:
        a = r.bone(f'{n}_arm', 'torso', (sd * 7 * s, Y(47), 0), (-34, 0, sd * 4)); q(a, fold, (sd * 7.6 - 2.2, 36, -2.2), (4.4, 12, 4.4)); f = r.bone(f'{n}_fore', a, (sd * 7.6 * s, Y(37), 0), (-92, sd * 34, 0)); q(f, fold, (sd * 7.6 - 2.6, 28, -2.4), (5.2, 9, 5)); q(f, sk, (sd * 7.6 - 1.3, 23.4, -1.6), (2.6, 5, 3.2))
    # two wings, half open: long feathers side by side, and shorter ones over them
    fe = feathers(ramp('9a969c b8b4b4 d4cfc9 e8e3da f6f2e8 ffffff'), 4, 0.6, cut=False)
    for sd in (-1, 1):
        w = r.bone(f'wing{sd}', 'torso', (sd * 0.8, 23, 1.9), (6, sd * 30, 0))
        for i, (top, l) in enumerate(((23.4, 9), (25.4, 13), (27, 16.4), (28, 18.4), (28, 18), (27, 15.4))): x = 0.9 + i * 1.75; r.tilt(w, fe, (sd * (0.8 + x), top, 1.9), (0, 0, sd * -(3 + i * 2.4)), (-1.05, -l, i * 0.12), (2.1, l, 0.7))
        for i, (top, l) in enumerate(((23.8, 6), (25.8, 7.4), (27.5, 8.4), (28.5, 8.4), (28.4, 6.4))): x = 0.9 + i * 1.75; r.tilt(w, fe if i % 2 else m, (sd * (0.8 + x), top, 1.5), (0, 0, sd * -(1 + i * 2.4)), (-1.1, -l, -0.2), (2.2, l, 1.1))
    for i in range(12): a = r.bone(f'halo{i}', 'head', (0, Y(58), 4.4 * s), (0, 0, i * 30)); r.box(a, gold, (-1.5 * s, Y(58) + 6 * s, 4 * s), (3.2 * s, 0.6, 0.5))
    return r


# ---------------------------------------------------------------- the black temple

def skull_at(r, x, y, z, s=1.0, turn=0, eyes='ff5a1e*'):
    b = r.tilt('root', bone, (x, y, z), (0, turn, 0), (-1.5 * s, 0.8 * s, -1.6 * s), (3 * s, 2.6 * s, 3.2 * s)); W = r.boxes[-1]['size'][0]; r.decal(r.boxes[-1], 'n', 0, 1, ['k.k' if W >= 3 else 'kk'], {'k': '1a0a08'}); r.tilt(b, bone, (x, y, z), (0, 0, 0), (-1 * s, 0, -1.5 * s), (2 * s, 1 * s, 2 * s))


@block
def black_altar():
    r = new('black_altar'); B(r, black, 0, 0, 0, 16, 1.8, 14); B(r, blackhot, 0, 1.8, 0.3, 12.6, 9, 9.8); B(r, black, 0, 10.8, 0, 16, 2.2, 13.6); B(r, darkgold, 0, 10.2, 0, 14, 0.8, 11.4)
    f = B(r, iron, 0, 2.6, -5, 8, 7.8, 0.8); r.decal(f, 'n', 0, 0, ['r......r', '.rrrrrr.', '..r..r..', 'rrrrrrrr', '..r..r..', '...rr...', '...rr...', '........'], {'r': 'ff5a1e*'})
    for sx in (-1, 1):
        for sz in (-1, 1): B(r, iron, sx * 6.4, 1.8, sz * 4.7 + 0.3, 1.8, 9, 1.8); T(r, bone, sx * 7, 11.6, sz * 6, (sz * -16, 0, sx * 20), 1.4, 4.4, 1.4); T(r, bone, sx * 7.9, 15.4, sz * 6 + sz * 1.1, (sz * 20, 0, sx * -24), 0.8, 3, 0.8)
    B(r, cloth(BLOOD, 0.42, ragged=3, folds=0.2, trim=ramp('2a1408 5e3412 94601e c4902e e8c460')), 0, 6, -6.95, 7, 7, 0.4); B(r, cloth(BLOOD, 0.42), 0, 12.9, 0, 7, 0.4, 13.8)
    for sx, h in ((-1, 3.6), (1, 2.6)): B(r, iron, sx * 5.2, 13, 2.8, 2, 0.8, 2); candle(r, sx * 5.2, 13.7, 2.8, h, 1.3, blackwax, ramp('6a0808 c01414 ff3a2a ff9a6a ffe0c0'))
    skull_at(r, 0, 13.2, 3.4, 1.3); B(r, iron, -2.6, 13.2, -2, 0.7, 0.4, 5); B(r, darkgold, -2.6, 13.2, 0.4, 2.2, 0.5, 0.6); octagon(r, darkgold, 13.2, 0.8, 2.2, 2.6, -2); octagon(r, darkgold, 14, 1, 3.6, 2.6, -2); octagon(r, redhot, 14.6, 0.6, 2.8, 2.6, -2); return r


@block
def ember_font():
    r = new('ember_font'); octagon(r, black, 0, 1.6, 9); octagon(r, blackhot, 1.6, 1, 6)
    for i in range(4): a = i * 90 + 45; T(r, iron, 2.4 * math.sin(math.radians(a)), 1.6, 2.4 * math.cos(math.radians(a)), (-10, a, 0), 1.6, 5.4, 1.6); T(r, iron, 1.6 * math.sin(math.radians(a)), 6.6, 1.6 * math.cos(math.radians(a)), (34, a, 0), 1.5, 5, 1.5)
    octagon(r, blackhot, 3, 4.4, 2.4); octagon(r, black, 7.4, 1.8, 6); octagon(r, black, 9, 1.2, 8.8)
    for i in range(8): a = math.radians(i * 45); T(r, black, 4.3 * math.sin(a), 10, 4.3 * math.cos(a), (0, i * 45, 0), 4.2, 2, 1.2); T(r, bone, 4.9 * math.sin(a), 11.2, 4.9 * math.cos(a), (10 * math.cos(a), 0, -10 * math.sin(a)), 0.9, 3.4 if i % 2 else 2, 0.9)
    octagon(r, redhot, 9.8, 1.4, 7.8); return r


@block
def pact_stele():
    r = new('pact_stele'); B(r, black, 0, 0, 0, 14, 1.8, 12); B(r, black, 0, 1.8, 0.4, 11, 1.6, 8); b = B(r, blackhot, 0, 3.4, 1, 9.4, 17, 4.4); B(r, black, 0, 20, 1, 8, 3, 4); T(r, black, 0, 22.4, 1, (0, 0, 45), 4.4, 4.4, 3.4); W = b['size'][0]
    for i, l in enumerate(('r.rr..r', '.rr.rr.', 'r..rr.r', 'rr.r..r', '.r.rr.r')): r.decal(b, 'n', 1, 2 + i * 3, [l], {'r': 'ff6a20*'})
    r.tilt('root', page, (0, 14.6, -1.5), (-4, 0, 2), (-3, -8, -0.3), (6, 8, 0.4), name='pact'); r.decal(r.boxes[-1], 'n', 1, 1, ['kkkk', '....', 'kkk.', '....', 'kkkk', '...r'], {'k': '4a2a20', 'r': 'a01818'}); B(r, bone, 0, 14.4, -1.8, 7, 1, 1)
    for sd in (-1, 1): T(r, iron, sd * 4.2, 18, 1, (0, 0, sd * 40), 1.6, 6, 1.6); T(r, iron, sd * 7.7, 22.2, 1, (0, 0, sd * -10), 1.1, 5.4, 1.1); candle(r, sd * 5, 1.8, -4, 3 + sd * 0.6, 1.4, blackwax, ramp('6a0808 c01414 ff3a2a ff9a6a ffe0c0'))
    skull_at(r, 0, 21.6, -1.6, 1.1); return r


@block
def black_bell():
    r = new('black_bell'); B(r, black, 0, 0, 0, 14, 1.4, 6); B(r, iron, 0, 13, 0, 13.6, 2, 2.2)
    for sd in (-1, 1): B(r, iron, sd * 6, 1.4, 0, 1.8, 12.4, 2); T(r, iron, sd * 6.4, 14, 0, (0, 0, sd * 44), 1.8, 4, 1.8); T(r, iron, sd * 8.9, 16.6, 0, (0, 0, sd * -8), 1.2, 4.6, 1.2); T(r, iron, sd * 6, 2, 0, (30, 0, 0), 1, 5, 1); T(r, iron, sd * 6, 2, 0, (-30, 0, 0), 1, 5, 1); B(r, redhot, sd * 6, 8, 0, 2, 0.8, 2.2)
    skull_at(r, 0, 14.4, 0, 1.2); return r


@block
def bone_pulpit():
    r = new('bone_pulpit'); B(r, black, 0, 0, 0, 13, 1.4, 11); B(r, black, 0, 1.4, 1.2, 4, 11, 3)
    for i in range(5):
        y = 3 + i * 1.9
        for sd in (-1, 1): r.tilt('root', bone, (sd * 1.6, y, 0), (0, sd * 30, sd * 14), (0 if sd > 0 else -4.6 + i * 0.4, 0, -0.5), (4.6 - i * 0.4, 1, 1)); r.tilt(r.boxes[-1]['bone'], bone, (sd * (6 - i * 0.4), y, 0), (0, sd * 60, 0), (0 if sd > 0 else -3, 0, -0.5), (3, 1, 1))
    B(r, bone, 0, 2.4, -0.6, 1.4, 10.4, 1.2); B(r, iron, 0, 12.2, 0.4, 11.6, 1.2, 8.6); skull_at(r, 0, 9.2, -3.6, 1.4); B(r, iron, 0, 13, -3, 9, 3.4, 1.4); r.tilt('root', ebony, (0, 16.6, -3.6), (-24, 0, 0), (-5.4, 0, 0), (10.8, 0.9, 8.4)); n = r.boxes[-1]['bone']; b = r.bone('book', n, (0, 17.5, 0.6))
    for sd in (-1, 1): r.tilt(b, plain('160c12'), (0, 17.5, 0.6), (0, 0, sd * 4), (0 if sd > 0 else -4.2, 0, -2.8), (4.2, 0.5, 5.6)); r.tilt(b, plain('b8a684'), (0, 18, 0.6), (0, 0, sd * 4), (0 if sd > 0 else -3.9, 0, -2.5), (3.9, 0.5, 5)); r.decal(r.boxes[-1], 'u', 0, 0, ['.r..', 'rrr.', '.r..', 'r.r.'], {'r': '8a1414'}); T(r, bone, sd * 5.4, 13, 3.4, (-10, 0, sd * -12), 1.2, 5, 1.2)
    return r


@block
def black_brazier():
    r = new('black_brazier'); octagon(r, black, 0, 1.2, 8)
    for i in range(4): a = i * 90 + 45; s_, c_ = math.sin(math.radians(a)), math.cos(math.radians(a)); T(r, iron, 3.4 * s_, 1, 3.4 * c_, (-14, a, 0), 1.3, 7, 1.3); T(r, iron, 4.6 * s_, 11, 4.6 * c_, (16, a, 0), 1.2, 4.6, 1.2)
    octagon(r, iron, 6.4, 1.6, 5); octagon(r, blackhot, 8, 1.8, 7.4); octagon(r, iron, 9.8, 1.6, 9.4); octagon(r, redhot, 10.6, 0.9, 7.8); bf = ramp('ff6a20 b01810 3a0a1a 140816 08040c')
    def dark(seed):
        def m(f):
            v = f.t; n = noise(f.p, (1.6, 3.2, 1.6), seed); on = v < 1.02 - (2 * f.u - 1) ** 2 * 0.8 - 0.5 * n; t = np.clip(v * 1.1 - 0.05 + 0.4 * (n - 0.5) + 0.3 * np.abs(2 * f.u - 1), 0, 0.99); rgb = paint(f, t, bf, 7, ao=False)[0]; return rgb, np.where(on, 255., 0), None
        return m
    fire(r, 11, 8.6, 12, [dark(5), dark(12), dark(31)]); return r


@block
def demon_statue():
    r = new('demon_statue'); s = 0.4; st = stone(ramp('0c0b10 18161f 262330 38334a 504a64 6e6684'), 0.52, dark=0.2); hn = horn(ramp('140c10 281a20 443038 624a52 846a70')); B(r, black, 0, 0, 0, 12, 1.6, 12); b = B(r, blackhot, 0, 1.6, 0, 9.6, 3, 9.6); B(r, black, 0, 4.4, 0, 11, 1.2, 11)
    base = 5.6; o = humanoid(r2 := r, s, st, 0.92, 'beast', st, hn, base=base + 1.6) if False else None; Y = lambda y: base + y * s; q = lambda bn, m, lo, sz, **k: r.box(bn, m, (lo[0] * s, Y(lo[1]), lo[2] * s), tuple(v * s for v in sz), **k)
    # it sits on its heels at the edge, with a hand on the stone
    r.bone('torso', 'root', (0, Y(14), 3 * s), (24, 0, 0)); q('torso', st, (-5.4, 12, -1), (10.8, 12, 8), form='abs'); q('torso', st, (-8, 23, -2), (16, 11, 10), form='chest'); r.bone('head', 'torso', (0, Y(35), 1 * s), (-14, 0, 0)); h = q('head', st, (-4, 34, -5), (8, 8.4, 9)); q('head', st, (-2.4, 33, -8), (4.8, 4.6, 4)); r.decal(h, 'n', 0, 1, ['e.e'], {'e': 'ff5a1e*'})
    for n, sd in SIDES:
        b1 = r.bone(f'{n}_horn', 'head', (sd * 3.4 * s, Y(41), -1 * s), (-20, 0, sd * -46)); q(b1, hn, (sd * 3.4 - 1.4, 41, -2.4), (2.8, 6, 2.8)); b2 = r.bone(f'{n}_horn2', b1, (sd * 3.4 * s, Y(46.4), -1 * s), (-20, 0, sd * 44)); q(b2, hn, (sd * 3.4 - 0.9, 46, -1.9), (1.8, 7, 1.8))
        a = r.bone(f'{n}_leg', 'root', (sd * 5 * s, Y(13), 3 * s), (-78, sd * -26, 0)); q(a, st, (sd * 5 - 3, 1, 0), (6, 13, 6)); f = r.bone(f'{n}_shin', a, (sd * 5 * s, Y(2), 3 * s), (120, 0, 0)); q(f, st, (sd * 5 - 2.2, -9, 1), (4.4, 12, 4.4)); g = r.bone(f'{n}_foot', f, (sd * 5 * s, Y(-8), 3 * s), (-44, 0, 0)); q(g, hn, (sd * 5 - 2.6, -10, -3), (5.2, 3.4, 7))
        a = r.bone(f'{n}_arm', 'torso', (sd * 8 * s, Y(32), 2 * s), (-46 if n == 'r' else -20, 0, sd * 14)); q(a, st, (sd * 9.6 - 2.4, 21, -0.6), (4.8, 13, 5)); f = r.bone(f'{n}_fore', a, (sd * 9.6 * s, Y(22), 2 * s), (-30 if n == 'l' else -8, 0, 0)); q(f, st, (sd * 9.6 - 2, 11, 0), (4, 12, 4)); q(f, hn, (sd * 9.6 - 2.4, 8.6, -1.6), (4.8, 3, 6))
        # wings of skin between fingers, spread behind it
        w = r.bone(f'{n}_wing', 'torso', (sd * 1.4, 18, 3.4), (-20, sd * 26, 0)); mem = stone(ramp('1a0a10 2c1018 441a24 5e2834 7c3a44'), 0.45, dark=0.1)
        for i, (top, l) in enumerate(((19, 7), (22.6, 11.4), (26, 14), (28.2, 13), (28.8, 11), (28, 7.6))): x = 0.8 + i * 1.8; r.tilt(w, mem, (sd * (1.4 + x), top, 3.4), (0, 0, sd * -(2 + i * 4)), (-1.1, -l, 0), (2.2, l, 0.5)); r.tilt(w, st, (sd * (1.4 + x), top, 3.4), (0, 0, sd * -(2 + i * 4)), (-0.4, -l - 0.9, -0.3), (0.8, l + 1.3, 0.9)) if i % 2 else 0
        for (x0, y0), (x1, y1) in (((0, 17), (4.6, 26)), ((4.6, 26), (10.6, 28.6))): L = math.hypot(x1 - x0, y1 - y0); r.tilt(w, st, (sd * (1.4 + x0), y0, 3.4), (0, 0, sd * math.degrees(math.atan2(x1 - x0, y1 - y0))), (-0.7, 0, -0.6), (1.4, L, 1.4))
        T(r, hn, 0, 0, 0, (0, 0, 0), 0.1, 0.1, 0.1) if False else None
    return r


@block
def black_star():
    r = new('black_star'); B(r, black, 0, 0, 0, 8, 1.6, 6); B(r, black, 0, 1.6, 0, 5, 1.6, 4); B(r, iron, 0, 3, 0, 1.8, 9, 1.8); c = 20.5; R = 8.6
    for i in range(16): r.tilt('root', iron, (0, c, 0), (0, 0, i * 22.5), (-1.9, R, -0.9), (3.8, 1.3, 1.8))
    P = [(R * math.sin(math.radians(180 + i * 144)), R * math.cos(math.radians(180 + i * 144))) for i in range(6)]
    for i in range(5): (x0, y0), (x1, y1) = P[i], P[i + 1]; L = math.hypot(x1 - x0, y1 - y0); a = math.degrees(math.atan2(x1 - x0, y1 - y0)); r.tilt('root', redhot, (x0, c + y0, 0), (0, 0, -a if False else a), (-0.5, 0, -0.4), (1, L, 0.8))
    for i in range(5): a = 180 + i * 72; r.tilt('root', bone, (0, c, 0), (0, 0, a), (-0.6, R + 1, -0.6), (1.2, 2.6, 1.2))
    return r


# ---------------------------------------------------------------- the shrines of the old ones: what glows takes the colour of each god

@block
def shrine_altar():
    r = new('shrine_altar'); B(r, mossy, 0, 0, 0, 15, 1.4, 12)
    for sd in (-1, 1): T(r, mossy, sd * 4.8, 1, 0.3, (0, sd * 6, sd * -4), 4, 9.4, 8.4)
    B(r, grey, 0, 1, 1.6, 6, 8, 4); T(r, mossy, 0, 9.8, 0, (0, 2, 1), 16, 2.6, 12.6); b = r.boxes[-1]; W = b['size'][0]; r.decal(b, 'n', 1, 1, ['e.ee.e.ee.e.ee'], {'e': 'ffffff*'}); octagon(r, wood(OLDWOOD), 12.4, 1, 3.4, 0, -1.4); octagon(r, glow, 13, 0.7, 2.6, 0, -1.4)
    for x, z, a in ((-5, -2, 20), (5.2, 1, -30), (-3.4, 3.4, 60)): T(r, skin(LEAF, 0.5, 0.4), x, 12.4, z, (0, a, 0), 3, 0.5, 2); T(r, skin(LEAF, 0.6, 0.4), x, 12.8, z, (0, a + 60, 8), 2, 0.5, 1.6)
    candle(r, -6, 12.2, 2.6, 2.4, 1.3, wax); candle(r, 5.6, 12.2, -3, 1.6, 1.3, wax); B(r, mossy, 0, 12.2, 4, 4, 9, 2.4); T(r, mossy, 0, 20.6, 4, (0, 0, 45), 2.8, 2.8, 2.2); r.decal(r.boxes[-2], 'n', 0, 1, ['.ee.', 'e..e', 'e..e', '.ee.', '.e..', '.ee.'], {'e': 'ffffff*'}); return r


@block
def shrine_font():
    r = new('shrine_font'); octagon(r, mossy, 0, 3, 11); octagon(r, mossy, 3, 3, 9.6)
    for i in range(8): a = math.radians(i * 45 + 10); T(r, mossy if i % 3 else grey, 4.4 * math.sin(a), 6, 4.4 * math.cos(a), (0, i * 45 + 10, (i % 3 - 1) * 5), 4, 2.6 + (i * 7 % 3) * 0.8, 2.2)
    octagon(r, water('16464a 2a7a74 56b09c 98dcc4 e0fff4'), 6, 1.8, 7.6); octagon(r, glow, 7, 0.95, 2.4); T(r, wood(OLDWOOD), 4, 7, 3.6, (0, 0, -14), 1, 8, 1); T(r, skin(LEAF, 0.5, 0.4), 2.1, 13.6, 3.6, (0, 30, 0), 4.4, 1.8, 4); T(r, skin(LEAF, 0.6, 0.4), 1.4, 15.2, 3.2, (0, 10, 0), 2.6, 1.4, 2.6); return r


@block
def shrine_stele():
    r = new('shrine_stele'); B(r, mossy, 0, 0, 0, 13, 1.6, 10); T(r, mossy, 0, 1.2, 0.6, (1, 0, 2), 9.4, 13, 6); T(r, mossy, -0.3, 13.6, 0.7, (1, 0, 1), 8.2, 9, 5); T(r, mossy, -0.4, 22, 0.8, (0, 0, -8), 5.6, 4, 4); b = r.boxes[1]; c = r.boxes[2]
    r.decal(b, 'n', 2, 2, ['.eee.', 'e...e', 'e.e.e', 'e...e', '.eee.', '..e..', 'e.e.e', '.eee.'], {'e': 'ffffff*'}); r.decal(c, 'n', 1, 1, ['e...e', '.e.e.', '..e..', '.e.e.', 'e...e'], {'e': 'ffffff*'}); ro = wood(ramp('4a3a20 7a6236 a88c54 ccb47c e8d8a8'))
    B(r, ro, 0, 14.2, 0.6, 10.4, 1.5, 7)
    for i, x in enumerate((-3.4, 0, 3.4)): r.tilt('root', page, (x, 14.4, -3), (4, 0, (i - 1) * 4), (-0.9, -4.6, -0.2), (1.8, 4.6, 0.3))
    for x, z in ((-5, -3.4), (4.6, -3.8)): candle(r, x, 1.4, z, 2 + (x > 0), 1.3, wax)
    return r


@block
def shrine_chimes():
    r = new('shrine_chimes'); w = wood(OLDWOOD); m = metal(BRONZE, 0.52, 0.3)
    for sd in (-1, 1): B(r, mossy, sd * 6, 0, 0, 3, 1.6, 4); T(r, w, sd * 6, 1, 0, (0, 0, sd * 2), 1.8, 14, 1.8)
    B(r, w, 0, 11.4, 0, 13, 1.4, 1.4); B(r, w, 0, 14.4, 0, 16, 1.6, 2.6)
    for sd in (-1, 1): r.tilt('root', w, (sd * 7.6, 14.6, 0), (0, 0, sd * 14), (0 if sd > 0 else -2.6, 0, -1.3), (2.6, 1.6, 2.6)); snake(r, 'root', m, (sd * 4, 11.6, 0), 1, 4 + sd, 0.8, 0.8, f'pipe{sd}', direction='down'); r.tilt('root', page, (sd * 2.4, 11.4, -0.8), (0, 0, 0), (-0.7, -3.4, 0), (1.4, 3.4, 0.2))
    B(r, glow, 0, 12.8, 0, 1.6, 1.6, 1.6); return r


@block
def shrine_brazier():
    r = new('shrine_brazier'); octagon(r, mossy, 0, 2, 8.4); octagon(r, grey, 2, 4, 5); octagon(r, mossy, 6, 2.4, 7); octagon(r, mossy, 8.4, 2.6, 9.4); octagon(r, glow, 10.4, 0.9, 7.4); w = ramp('8a8a8a b8b8b8 dcdcdc f6f6f6 ffffff'); fire(r, 11, 7.6, 10, [flame(w, 21), flame(w, 33)]); b = r.boxes[4]
    for i in range(4): r.tilt('root', mossy, (4.2 * math.sin(math.radians(i * 90 + 45)), 9, 4.2 * math.cos(math.radians(i * 90 + 45))), (0, i * 90 + 45, 0), (-1.4, 0, -1), (2.8, 3.6, 2))
    return r


@block
def shrine_totem():
    r = new('shrine_totem'); w = wood(OLDWOOD, base=0.56); w2 = wood(ramp('2c1a12 54301e 82502e ac7644 d2a06a f0cc9a')); B(r, mossy, 0, 0, 0, 12, 2.4, 11)
    for i, (y, wd, h) in enumerate(((2.4, 8.4, 9), (11.4, 7.6, 8.4), (19.8, 7, 7))):
        b = B(r, w if i % 2 == 0 else w2, 0, y, 0, wd, h, wd * 0.9); W, H, _ = b['size']; B(r, w2 if i % 2 == 0 else w, 0, y + h - 0.6, 0, wd + 1, 1.2, wd * 0.9 + 1); B(r, w2 if i % 2 == 0 else w, 0, y + h * 0.36, -wd * 0.45 - 0.6, 1.6, 3, 1.6)
        r.decal(b, 'n', 0, 1, [' ' + 'kk' + ' ' * (W - 6) + 'kk ', ' ee' + ' ' * (W - 6) + 'ee ', '', '', '  ' + 'k' * (W - 4) + '  ', '  ' + 'w.' * ((W - 4) // 2) + '  '] if False else [' kk' + '.' * (W - 6) + 'kk ', ' ee' + '.' * (W - 6) + 'ee ', '.' * W, '.' * W, '.' * W, '..' + 'k' * (W - 4) + '..'], {'k': '1c100a', 'e': 'ffffff*'})
    for sd in (-1, 1): r.tilt('root', w2, (sd * 3.6, 16, 0), (0, sd * 14, sd * 16), (0 if sd > 0 else -5, -2, -0.6), (5, 5, 1.2)); r.tilt('root', feathers(MOSS, 3, 0.6), (sd * 3, 25.6, 0), (0, 0, sd * -26), (-1.4, 0, -0.4), (2.8, 6, 0.8))
    B(r, glow, 0, 27, 0, 2, 2.4, 2); r.tilt('root', feathers(MOSS, 3, 0.6), (0, 27, 1), (6, 0, 0), (-1.4, 0, -0.4), (2.8, 5, 0.8)); return r


# ---------------------------------------------------------------- bells, that swing by themselves: the pivot is the beam, over the origin

def bell(name, m, trim, inside=None):
    r = new(name); B(r, trim, 0, -2, 0, 1.4, 2, 1.4); octagon(r, m, -3.4, 1.6, 4.6); octagon(r, m, -7, 3.8, 6); octagon(r, trim, -4.4, 0.7, 6); octagon(r, m, -8.6, 1.8, 7.4); octagon(r, trim, -9.6, 1.2, 8.8); B(r, trim, 0, -10.6, 0, 0.9, 4, 0.9); B(r, inside or trim, 0, -11.4, 0, 1.8, 1.8, 1.8); return r


BELLS = dict(bell_holy=lambda: bell('bell_holy', gold, metal(GILT, 0.7)), bell_black=lambda: bell('bell_black', metal(NIGHT, 0.55, veins=hot), metal(NIGHT, 0.7), redhot), bell_old=lambda: bell('bell_old', metal(BRONZE, 0.5, 0.45), metal(BRONZE, 0.62, 0.2)))


# ---------------------------------------------------------------- windows

def window(draw, name):
    W = 32; j, i = np.mgrid[0:W, 0:W] + 0.5; x, y = i / W * 2 - 1, j / W * 2 - 1; cell, pal = draw(x, y); img = np.zeros((W, W, 4)); edge = (cell != np.roll(cell, 1, 0)) | (cell != np.roll(cell, 1, 1)); edge[0] = edge[:, 0] = False
    for k, c in pal.items(): on = cell == k; p = np.stack([x * 16, y * 16, 0 * x + k * 7], -1); t = np.clip(0.55 + 0.7 * (noise(p, 5, k) - 0.5) + 0.25 * (noise(p, 1.6, k + 3) - 0.5), 0, 0.99); c = ramp(c); img[on, :3] = c[np.floor(t * len(c)).astype(int)][on]; img[on, 3] = 196
    lead = edge | (i < 1) | (i > W - 1) | (j < 1) | (j > W - 1); img[lead] = (26, 24, 30, 255); return Image.fromarray(img.astype(np.uint8), 'RGBA')


def w_cross(x, y):
    d = np.hypot(x, y + 0.2); a = np.floor((np.arctan2(y + 0.2, x) / math.tau * 12) % 12); cr = ((np.abs(x) < 0.16) & (y > -0.86) & (y < 0.86)) | ((np.abs(y + 0.28) < 0.16) & (np.abs(x) < 0.62)); ring = (d > 0.42) & (d < 0.66)
    return np.where(cr, 1, np.where(ring, 2 + a % 2, np.where(d < 0.42, 4, 5 + a % 3))), {1: '8a161a c0242a e84a3a', 2: 'c88a24 f0c04a ffe890', 3: 'a86a14 d89a2c f8d060', 4: 'd8e8f4 f0f8ff ffffff', 5: '1c3a8a 2a5cc0 4a8ae8', 6: '163072 244ea8 3e78d4', 7: '2a4a9a 3a70cc 6aa0f0'}


def w_rose(x, y):
    d = np.hypot(x, y); a = (np.arctan2(y, x) / math.tau * 8) % 8; k = np.floor(a); q = np.abs(a - k - 0.5); pet = (d > 0.24) & (d < 0.8 - q * 0.5); return np.where(d < 0.24, 1, np.where(pet, 2 + k % 2, np.where(d < 0.92, 4 + k % 2, 6))), {1: 'f0c04a ffe890 fff8d0', 2: '9a1a4a d03a6a f07a9a', 3: '6a2a9a 9a4ad0 c88af0', 4: '1c5a8a 2a8ac0 5ac0e8', 5: '1a6a5a 2a9a80 5ad0b0', 6: '2a2a5a 3a3a80 5a5ab0'}


def w_lily(x, y):
    stem = (np.abs(x - 0.06 * np.sin(y * 4)) < 0.07) & (y > -0.1); leaf = ((np.abs(np.hypot(x - 0.36, y - 0.3) - 0.3) < 0.1) & (x < 0.4) & (y > 0.2)) | ((np.abs(np.hypot(x + 0.36, y - 0.5) - 0.3) < 0.1) & (x > -0.4) & (y > 0.4)); fl = (np.abs(x) < 0.12 + 0.36 * np.clip(-y - 0.1, 0, 0.5) * (1.3 + 0.5 * np.cos(x * 16))) & (y < -0.06) & (y > -0.72); heart = (np.abs(x) < 0.07) & (y < -0.3) & (y > -0.56); a = np.hypot(x, (y + 0.4) * 1.0); return np.where(heart, 3, np.where(fl, 1, np.where(stem | leaf, 2, np.where(a < 0.62, 4, 5 + (np.floor((x + y) * 2.5) % 2))))), {1: 'e0e4ec f4f6fa ffffff', 2: '1c6a2a 2f9a40 64cc68', 3: 'e0a020 f8cc48 fff0a0', 4: 'c89a34 ecc85a ffeaa0', 5: '223f94 3260c0 5488e4', 6: '1c357e 2a50a8 4474d0'}


def w_ember(x, y):
    d = np.hypot(x, y); a = np.floor((np.arctan2(y, x) / math.tau * 10) % 10); return np.where(star5(x, y, 0.72, 0.05), 1, np.where((d > 0.72) & (d < 0.88), 2, np.where(d < 0.72, 3 + a % 2, 5 + a % 2))), {1: 'ff7a20 ffb040 ffe890', 2: 'a81a14 e03a20 ff7a4a', 3: '3a0a14 5c121c 861e28', 4: '2a0812 480e18 6e1a22', 5: '16101e 241a30 382a48', 6: '100c18 1c1526 2e223c'}


def w_eye(x, y):
    e = np.abs(y) < 0.42 * np.cos(np.clip(x, -1, 1) * 1.7); d = np.hypot(x, y); a = np.floor((np.arctan2(y, x) / math.tau * 16) % 16); return np.where(e & (np.abs(x) < 0.07) & (np.abs(y) < 0.3), 1, np.where(e & (d < 0.32), 2, np.where(e, 3, 4 + a % 2))), {1: '100408 1c0810', 2: 'e04010 ff8a20 ffd050', 3: '8a1420 b82430 e04a48', 4: '2c1038 46185a 6a2a86', 5: '180a22 281238 40205a'}


def w_leaf(x, y):
    tr = (np.abs(x) < 0.07 + 0.1 * np.clip(y, 0, 1)) & (y > -0.1); d = np.hypot(x, (y + 0.3) * 1.15); k = np.floor((np.arctan2(y + 0.3, x) / math.tau * 7) % 7); cr = d < 0.6 + 0.06 * np.cos(np.arctan2(y + 0.3, x) * 7); return np.where(tr, 1, np.where(cr, 2 + k % 3, np.where(y > 0.72, 5, 6 + np.floor((d * 3) % 2)))), {1: '4a2c18 6e4426 966038', 2: '1c6a2a 2f9a40 64cc68', 3: '3a7a1c 5aa82c 92d850', 4: '146050 22887a 4cc0a4', 5: '6a4a24 8e6a34 b8924e', 6: 'b0c8a0 d0e4bc eefad8', 7: '9ac0b0 bcdccc e0f6ea'}


GLASS = dict(stained_glass_cross=w_cross, stained_glass_rose=w_rose, stained_glass_lily=w_lily, stained_glass_ember=w_ember, stained_glass_eye=w_eye, stained_glass_leaf=w_leaf)


# ---------------------------------------------------------------- writing

def js(path, data): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, separators=(',', ':')) if 'elements' in data else json.dumps(data, indent=2) + '\n')


def png(im, path): path.parent.mkdir(parents=True, exist_ok=True); im.save(path, optimize=True)


def euler(R):
    """x, y, z in degrees so that R = Rz Ry Rx"""
    y = math.asin(max(-1, min(1, -R[2, 0])))
    if abs(math.cos(y)) > 1e-5: return math.degrees(math.atan2(R[2, 1], R[2, 2])), math.degrees(y), math.degrees(math.atan2(R[1, 0], R[0, 0]))
    return 0.0, math.degrees(y), math.degrees(math.atan2(-R[0, 1], R[1, 1]))


def model(r, tex):
    """the boxes in the space of the blocks: x goes the other way, the middle of the floor is at 8 0 8"""
    W, H = r.tex; S = np.diag([-1., -1., 1.]); M = r._matrices({}); out = []; q3 = lambda v: [round(float(a), 3) + 0.0 for a in v]
    for b in r.boxes:
        m = M[b['bone']]; R = S @ m[:3, :3] @ S; o = S @ m[:3, 3] + [8, 0, 8]; p = r.bones[b['bone']]['p']; lo, sz, g = b['lo'], b['size'], b['g']
        x0, x1 = -(lo[0] + sz[0] + g[0] - p[0]), -(lo[0] - g[0] - p[0]); y0, y1 = lo[1] - g[1] - p[1], lo[1] + sz[1] + g[1] - p[1]; z0, z1 = lo[2] - g[2] - p[2], lo[2] + sz[2] + g[2] - p[2]; fr, to = o + [x0, y0, z0], o + [x1, y1, z1]; turn = euler(R)
        if any(abs(t) > 0.01 for t in turn): mid = (fr + to) / 2; c = o + R @ (mid - o); fr, to, o = fr + c - mid, to + c - mid, c     # turned around its own middle, so that it stays inside of what a model may measure
        if fr.min() < -16 or to.max() > 32: print('   out of bounds', r.name, b['bone'], q3(fr), q3(to)); fr, to = np.clip(fr, -16, 32), np.clip(to, -16, 32)
        faces = {}; reg = r._regions(b)
        for side, name in dict(n='north', s='south', w='east', e='west', u='up', d='down').items():
            u, v, w, h = reg[side]
            if w == 0 or h == 0: continue
            if not r.img[v:v + h, u:u + w, 3].any(): continue
            uv = [u, v, u + w, v + h] if side in 'nswe' else [u + w, v + h, u, v] if side == 'u' else [u + w, v, u, v + h]; faces[name] = dict(uv=q3([uv[0] * 16 / W, uv[1] * 16 / H, uv[2] * 16 / W, uv[3] * 16 / H]), texture='#all')
        if not faces: continue
        e = {'from': q3(fr), 'to': q3(to), 'faces': faces}
        if any(abs(t) > 0.01 for t in turn): e['rotation'] = dict(origin=q3(o), x=round(turn[0], 3), y=round(turn[1], 3), z=round(turn[2], 3))
        gl = np.mean([r.glow[v:v + h, u:u + w, 3].mean() / 255 for u, v, w, h in reg.values() if w and h])
        if gl > 0.45: e['light_emission'] = 15; e['shade_direction_override'] = 'up'
        out.append(e)
    return {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {'all': tex, 'particle': tex}, 'elements': out}


def display(model, s=0.55, y=0.0):
    model['display'] = {'gui': {'rotation': [24, 205, 0], 'translation': [0, y, 0], 'scale': [s] * 3}, 'ground': {'translation': [0, 3, 0], 'scale': [0.28] * 3}, 'fixed': {'rotation': [0, 180, 0], 'translation': [0, y, 0], 'scale': [s * 0.9] * 3}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.3] * 3},
                        'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.34] * 3}, 'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [0.34] * 3}}
    # in the hand: upright on the palm, the broad side to who holds it
    e = model.get('elements'); ex = [max(b['to'][k] for b in e) - min(b['from'][k] for b in e) for k in (0, 2)] if e else (16, 16)
    if min(ex) <= 11: model['display'] |= {f'thirdperson_{h}': {'rotation': [75, 180 if ex[0] >= ex[1] else 90, 0], 'translation': [0, 2.5, 0], 'scale': [0.44] * 3} for h in ('righthand', 'lefthand')}
    # what has a thin foot is taken by it, the fist around it
    if min(ex) <= 11 and all(wide(e, y) <= 1.8 for y in (4, 5.5, 7)):
        up = (5.5 - 8) * 0.44
        for h in ('righthand', 'lefthand'): model['display'][f'thirdperson_{h}']['translation'] = [0, round(-0.6 - up * np.cos(np.radians(75)), 2), round(-up * np.sin(np.radians(75)), 2)]
    return model


def wide(elements, y):
    """how far from the middle the thing reaches at this height"""
    return max([abs(b[k][i] - 8) for b in elements for k in ('from', 'to') for i in (0, 2) if b['from'][1] <= y <= b['to'][1]] or [99])


TURN = dict(north=0, east=90, south=180, west=270)


def states(name, models):
    """models: name of a model, or a list with one for every god"""
    v = {}
    for f, y in TURN.items():
        for g, m in enumerate(models if isinstance(models, list) else [models]): v[f'facing={f}' + (f',god={g}' if isinstance(models, list) else '')] = {'model': f'{ID}:block/{m}', **({'y': y} if y else {})}
    js(ASSETS / f'blockstates/{name}.json', {'variants': v})


def drops(name): js(DATA / f'{ID}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:{name}'}], 'condition': {'type': 'minecraft:survives_explosion'}}]})
def item(name, m=None): js(ASSETS / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:{m or "block/" + name}'}})


def tinted(img, glow, c):
    """what glows, in the colour of a god"""
    c = np.array([c >> 16 & 255, c >> 8 & 255, c & 255], float); k = glow[..., :3].mean(-1, keepdims=True) / 255; t = np.where(k < 0.75, c * k / 0.75, c + (255 - c) * (k - 0.75) / 0.25 * 0.8); on = glow[..., 3:] > 100; return np.where(on, np.dstack([t, glow[..., 3]]), img)


def build(n, out):
    r = BLOCKS[n](); r.paint(); old = n.startswith('shrine'); T0 = ASSETS / 'textures/block/faith'; flat = np.where(r.glow[..., 3:] > 100, r.glow, r.img)
    top = max(b['lo'][1] + b['size'][1] for b in r.boxes); s = min(0.62, 0.98 * 16 / top); yoff = -(top / 2 - 8) * s * 0.95
    if old:
        for i, (race, c) in enumerate(RACES.items()): png(Image.fromarray(np.clip(tinted(r.img, r.glow, c), 0, 255).astype(np.uint8), 'RGBA'), T0 / f'{n}_{race}.png'); js(ASSETS / f'models/block/{n}_{race}.json', {'parent': f'{ID}:block/{n}', 'textures': {'all': f'{ID}:block/faith/{n}_{race}', 'particle': f'{ID}:block/faith/{n}_{race}'}})
        js(ASSETS / f'models/block/{n}.json', display(model(r, f'{ID}:block/faith/{n}_elf'), s, yoff)); states(n, [f'{n}_{race}' for race in RACES])
    else: png(Image.fromarray(np.clip(flat, 0, 255).astype(np.uint8), 'RGBA'), T0 / f'{n}.png'); js(ASSETS / f'models/block/{n}.json', display(model(r, f'{ID}:block/faith/{n}'), s, yoff)); states(n, n)
    item(n); drops(n); r.sheet(f'{out}/b_{n}.png', views=((28, -20), (205, -24)), size=(300, 330)); print(n, r.tex, len(r.boxes), 'boxes, up to', round(top, 1))


def floors():
    plane = lambda tex, glow_: display({'ambientocclusion': False, 'textures': {'all': tex, 'particle': tex}, 'elements': [{'from': [-16, 0.35, -16], 'to': [32, 0.35, 32], 'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#all'}}, **({'light_emission': 14} if glow_ else {})}]}, 0.3)
    for n, f in FLOORS.items():
        im = disc_floor(f); T0 = ASSETS / 'textures/block/faith'
        if n == 'shrine_circle':
            for race, c in RACES.items(): a = np.asarray(im).astype(float); png(Image.fromarray(np.clip(tinted(a, a, c), 0, 255).astype(np.uint8), 'RGBA'), T0 / f'{n}_{race}.png'); t = f'{ID}:block/faith/{n}_{race}'; js(ASSETS / f'models/block/{n}_{race}.json', plane(t, True))
            states(n, [f'{n}_{race}' for race in RACES]); flat = f'block/faith/{n}_elf'
        else: png(im, T0 / f'{n}.png'); js(ASSETS / f'models/block/{n}.json', plane(f'{ID}:block/faith/{n}', n == 'pentagram')); states(n, n); flat = f'block/faith/{n}'
        js(ASSETS / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:{flat}'}}); item(n, f'item/{n}'); drops(n)


def glass():
    for n, f in GLASS.items():
        png(window(f, n), ASSETS / f'textures/block/faith/{n}.png'); t = f'{ID}:block/faith/{n}'; F = {'north': {'uv': [0, 0, 16, 16], 'texture': '#all', 'cullface': 'north'} , 'south': {'uv': [16, 0, 0, 16], 'texture': '#all'}}; del F['north']['cullface']; e = [{'from': [0, 0, 7.4], 'to': [16, 16, 8.6], 'faces': {**F, **{s: {'uv': [0, 0, 16, 0.5], 'texture': '#all'} for s in ('up', 'down')}, **{s: {'uv': [0, 0, 0.5, 16], 'texture': '#all'} for s in ('east', 'west')}}}]
        js(ASSETS / f'models/block/{n}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {'all': {'sprite': t, 'force_translucent': True}, 'particle': t}, 'elements': e}); js(ASSETS / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': t}}); states(n, n); item(n, f'item/{n}'); drops(n)


if __name__ == '__main__':
    out = sys.argv[1]; names = sys.argv[2:]
    for n in names or BLOCKS:
        if n in BLOCKS: build(n, out)
    if not names or 'floors' in names: floors()
    if not names or 'glass' in names: glass()
    if not names or 'bells' in names:
        for n, f in BELLS.items(): r = f(); r.save(); r.sheet(f'{out}/b_{n}.png', views=((28, 10),), size=(300, 330)); print(n, r.tex)
