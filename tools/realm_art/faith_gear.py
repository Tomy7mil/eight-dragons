"""What is held and worn in the name of a faith: weapons, books, suits of armour, robes and symbols. Weapons point to the front (-z) with the hand at the origin;
clothes hang from the bones of a player, in bones whose first letter says the piece: h head, c chest, l legs, b boots, w worn at the neck.
python3 faith_gear.py <folder for the previews>"""
from faith_lib import *
import items, shutil
from PIL import Image
GEAR = {}
steel = metal(STEEL, 0.6, hammered=0.06); gilt = metal(GILT, 0.56); glow = light(HOLY, 0.7); white = cloth(LINEN_W, 0.62, folds=0.14, wide=5); chain_ = mail(); crack = (HELL, 5, 0.055, 0.5); night = metal(NIGHT, 0.52, veins=crack); nightp = metal(NIGHT, 0.55); rust = metal(ramp('1e0a0a 4a1814 7e2c20 b04a30 dc7c50 fcc090'), 0.48); ember = light(HELL, 0.62); bone = bone_mat(); hornm = horn(ramp('08060a 18121a 2e2430 4c3e4a 74626c a8949a'), 2.4)
DGOLD = ramp('2a1408 5e3412 94601e c4902e e8c460 fff0b0'); page = plain('efe4c8'); SD = (('right', -1), ('left', 1))


def gear(f): GEAR[f.__name__] = f; return f
def hand(name): r = Rig(name); r.bone('root', None, (0, 0, 0)); return r


@gear
def held_holy_longsword(): r = hand('held_holy_longsword'); longsword(r, 'root', (0, 0, 2), 0.72, L=34, w=3.8, guard=12, blade=metal(ramp('5c6474 8a94a6 b8c0cc dce2e8 f4f7fa ffffff'), 0.64, hammered=0.04), fuller=glow, gem=glow); return r


@gear
def held_holy_halberd(): r = hand('held_holy_halberd'); halberd(r, 'root', (0, 0, 6), 0.72, L=60); r.box('weapon', glow, (-0.9, -0.9, 6 - 36.5 * 0.72), (1.8, 1.8, 1.8)); r.box('weapon', cloth(CRIMSON, 0.5, trim=GILT), (-0.2, -7, 6 - 30 * 0.72), (0.5, 6, 4)); return r


@gear
def held_hell_sword(): r = hand('held_hell_sword'); longsword(r, 'root', (0, 0, 2), 0.72, L=36, w=4.8, guard=12, blade=metal(ramp('14080a 34100c 6a1c10 a8341a e8702a ffd080'), 0.5, veins=(HELL, 3.4, 0.09, 0.7)), hilt=rust, grip=wood(NIGHT), fire=flame(HELL), fuller=light(HELL, 0.6), wavy=True); return r


@gear
def held_hell_scythe(): r = hand('held_hell_scythe'); harpe(r, 'root', (0, 0, 4), 0.66, L=32, shaft=24, blade=metal(ramp('1a0808 4a120c 8a2412 d04a1c ff9a40 ffe8b0'), 0.52, veins=(HELL, 3, 0.08, 0.6)), hilt=metal(DGOLD, 0.48)); return r


def tome(name, cover, trim, emblem, pal, clasp):
    """closed, held by its spine, with the cover to the side"""
    r = hand(name); r.box('root', cover, (-1.5, -4.6, -7.6), (3, 9.2, 7.4)); r.box('root', page, (-1.1, -4.2, -7.9), (2.2, 8.4, 7.2)); r.box('root', cover, (-1.7, -4.7, -0.8), (3.4, 9.4, 1.4))
    for sd in (-1, 1):
        for y in (-4.8, 3): r.box('root', trim, (sd * 1.55 - 0.3, y, -7.8), (0.6, 1.8, 1.8))
        p = r.box('root', cover, (sd * 1.6 - 0.25, -3.6, -6.8), (0.5, 7.2, 5.4)); W, H = p['size'][2], p['size'][1]; r.decal(p, 'w' if sd < 0 else 'e', max(0, (W - len(emblem[0])) // 2), max(0, (H - len(emblem)) // 2), emblem, pal)
    r.box('root', clasp, (-1.8, -0.8, -8.2), (3.6, 1.6, 1.6)); return r


@gear
def held_prayer_book(): return tome('held_prayer_book', wood(ramp('2a1610 4c2418 743a22 9a5834 c08050')), gilt, ['.g.', 'ggg', '.g.', '.g.', '.g.'], {'g': 'f4d270'}, gilt)
@gear
def held_black_grimoire(): return tome('held_black_grimoire', wood(ramp('08060a 150e14 281a22 3e2a32 5c4048')), nightp, ['r.r', '.r.', 'rrr', '.r.', 'r.r'], {'r': 'ff5a1e*'}, ember)
@gear
def held_book_of_songs(): return tome('held_book_of_songs', wood(ramp('14200e 24381a 3a5626 547638 789a4e')), wood(OLDWOOD), ['.b.', 'b.b', '.b.', '.b.'], {'b': 'd8f0a0'}, stone(GREYSTONE))


# ---- suits

def body(name):
    r = Rig(name)
    for n, p in dict(head=(0, 24, 0), body=(0, 24, 0), right_arm=(-5, 22, 0), left_arm=(5, 22, 0), right_leg=(-1.9, 12, 0), left_leg=(1.9, 12, 0)).items(): r.bone(n, None, p)
    return r


def part(r, piece, bone):
    n = f'{piece}_{bone}'
    if n not in r.bones: r.bone(n, bone, r.bones[bone]['p'])
    return n


def limbs(r, under, plate, trim, spikes=None):
    """arms, legs and boots of plate"""
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4; r.box(a, under, (x0, 14, -2), (4, 9, 4), 0.32); r.box(a, plate, (x0, 12.2, -2), (4, 5, 4), 0.5); r.box(a, trim, (x0, 17, -2), (4, 0.8, 4), 0.66); r.box(a, plate, (x0, 11.8, -2), (4, 2, 4), 0.72); cx = x0 + 2 + sd * 0.4
        for i, (w, h) in enumerate(((5.8, 2.2), (5.4, 2), (5, 1.8))): r.tilt(a, plate, (cx, 25.2 - i * 1.6, 0), (0, 0, sd * (16 - i * 6)), (-w / 2, -h, -2.9 + i * 0.1), (w, h, 5.8 - i * 0.2)); r.tilt(a, trim, (cx, 25.2 - i * 1.6, 0), (0, 0, sd * (16 - i * 6)), (-w / 2 - 0.15, -h - 0.1, -3.05 + i * 0.1), (w + 0.3, 0.6, 6.1 - i * 0.2)) if i != 1 else 0
        if spikes:
            for dz, h, t in ((-1.4, 4.4, 34), (1.2, 5.4, 18)): r.tilt(a, spikes, (cx + sd * 1, 24.6, dz), (-dz * 5, 0, sd * t), (-0.6, 0, -0.6), (1.2, h, 1.2))
        lg = part(r, 'l', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(lg, under, (lx, 5, -2), (4, 7, 4), 0.28); r.box(lg, plate, (lx, 6.4, -2.6), (4, 5, 2), 0.36)
        b = part(r, 'b', f'{n}_leg'); r.box(b, plate, (lx, 0, -2), (4, 6, 4), 0.5, form='leg'); r.box(b, trim, (lx, 5.4, -2), (4, 0.8, 4), 0.68); r.tilt(b, plate, (lx + 2, 6.4, -2.6), (0, 0, 45), (-1.3, -1.3, -0.6), (2.6, 2.6, 1.2)); r.tilt(b, trim, (lx + 2, 6.4, -3.2), (0, 0, 45), (-0.6, -0.6, -0.4), (1.2, 1.2, 0.7)); r.box(b, plate, (lx, -0.1, -4), (4, 1.8, 2.4), 0.42); r.box(b, plate, (lx + 1, -0.1, -5.2), (2, 1.2, 1.4), 0.2)


@gear
def suit_templar():
    r = body('suit_templar'); h = part(r, 'h', 'head'); a = r.box(h, steel, (-4, 28.2, -4), (8, 4.4, 8), 0.75); r.box(h, steel, (-3.8, 24, -3.8), (7.6, 4.2, 7.6), 0.55); r.box(h, steel, (-3.6, 32.4, -3.6), (7.2, 1.2, 7.2), 0.4); r.box(h, gilt, (-4, 27.8, -4), (8, 0.7, 8), 0.95); W, H, _ = a['size']
    r.decal(a, 'n', 0, H - 2, ['k' * W], {'k': '0a0a10'}); r.decal(a, 'w', -1, H - 2, ['kkk'], {'k': '0a0a10'}); r.decal(a, 'e', 0, H - 2, ['kkk'], {'k': '0a0a10'}); r.box(h, gilt, (-0.6, 24, -5.3), (1.2, 8.8, 0.9)); r.box(h, gilt, (-3.6, 30.6, -5.2), (7.2, 0.9, 0.7)); b = r.boxes[1]; r.decal(b, 'n', 1, 2, ['k.k'], {'k': '14161c'}); r.decal(b, 'n', -2, 2, ['k.k'], {'k': '14161c'})
    c = part(r, 'c', 'body'); r.box(c, crossed(white, w=0.2, y=0.6, span=0.8), (-4, 13, -2), (8, 11, 4), 0.62); r.box(c, chain_, (-3.4, 23.2, -2.2), (6.8, 1.6, 4.4), 0.5); r.box(c, wood(LEATHER), (-4, 12.4, -2), (8, 1.6, 4), 0.8); r.box(c, gilt, (-1.2, 12.2, -3.1), (2.4, 2, 0.8)); limbs(r, chain_, steel, gilt)
    for sd in (-1, 1): r.tilt(c, gilt, (sd * 3, 23, -2.9), (0, 0, 45), (-0.8, -0.8, -0.3), (1.6, 1.6, 0.7))
    k = r.tilt(c, crossed(cloth(LINEN_W, 0.56, folds=0.22, wide=4.4, trim=GILT), w=0.16, y=0.74, span=0.62, tall=0.96, side='s'), (0, 23.6, 2.9), (6, 0, 0), (-5, -19, 0), (10, 19, 0.8), name='c_cape')
    # the surcoat goes on over the legs, half on each
    for n, sd in SD: l = part(r, 'l', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, cloth(LINEN_W, 0.62, folds=0.14, trim=CRIMSON, wide=5), (-sd * 1.9 if sd > 0 else -1.1, 4.4, -3), (3, 7.8, 0.6), 0.1); r.box(l, cloth(LINEN_W, 0.58, folds=0.14, trim=CRIMSON, wide=5), (-sd * 1.9 if sd > 0 else -1.1, 4.4, 2.4), (3, 7.8, 0.6), 0.1)
    return r


@gear
def suit_infernal():
    r = body('suit_infernal'); h = part(r, 'h', 'head'); a = r.box(h, nightp, (-4, 26, -4), (8, 6.8, 8), 0.72); W, H, _ = a['size']; r.box(h, nightp, (-3.6, 32.8, -3.4), (7.2, 1, 7.2), 0.4); ew = 2; r.decal(a, 'n', 0, H - 5, ['k' * W, 'k' + 'ee' + 'k' * (W - 6) + 'ee' + 'k'], {'k': '050308', 'e': 'ff5a1e*'})
    for sd in (-1, 1): r.tilt(h, nightp, (sd * 2.1, 28.2, -4.6), (8, sd * -16, sd * 6), (-2.1, -4.6, -0.8), (4.2, 5, 1.6))
    r.tilt(h, rust, (0, 28.8, -5.2), (6, 0, 0), (-0.7, -5, -0.8), (1.4, 5.4, 1.4)); r.box(h, rust, (-0.7, 31.4, -5), (1.4, 3.2, 9.6))
    for sd in (-1, 1):
        q = r.bone(f'h_horn{sd}', h, (sd * 4, 31, -0.6), (-6, 0, sd * -62)); r.box(q, hornm, (sd * 4 - 1.3, 31, -1.9), (2.6, 4.4, 2.6)); r.box(q, rust, (sd * 4 - 1.5, 31.6, -2.1), (3, 1, 3)); p = q; y0 = 35.2
        for i, (l, w, t) in enumerate(((4, 2.1, 24), (4, 1.6, 26), (3.6, 1, 20))): m = r.bone(f'h_horn{sd}{i}', p, (sd * 4, y0, -0.6), (-10, 0, sd * t)); r.box(m, hornm, (sd * 4 - w / 2, y0 - 0.3, -0.6 - w / 2), (w, l + 0.3, w)); p = m; y0 += l * 0.94
    c = part(r, 'c', 'body'); r.box(c, night, (-4, 17, -2), (8, 7, 4), 0.95, form='chest'); r.box(c, night, (-4, 12.6, -2), (8, 5, 4), 0.66, form='abs'); r.box(c, ember, (-0.8, 17.4, -3.4), (1.6, 5.4, 0.8)); r.box(c, rust, (-4, 23.4, -2), (8, 0.9, 4), 1.05); r.box(c, wood(ramp('0a0608 1a1014 2e1e22 4a3034 6a484a')), (-4, 12.2, -2), (8, 1.4, 4), 0.8); r.box(c, bone, (-1.2, 11.8, -3.6), (2.4, 2.4, 1.4)); r.decal(r.boxes[-1], 'n', 0, 0, ['kk'], {'k': '120606'})
    limbs(r, mail(NIGHT, 52), night, rust, nightp); r.tilt(c, cloth(ramp('0e0205 1e050a 380a10 580f16 7e201e a84a3a'), 0.44, folds=0.26, ragged=6), (0, 23.6, 3), (7, 0, 0), (-5, -19, 0), (10, 19, 0.8), name='c_cape')
    for n, sd in SD: l = part(r, 'l', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, cloth(BLOOD, 0.46, folds=0.24, ragged=3, wide=3.6), (-sd * 1.9 if sd > 0 else -1.1, 4.2, -3), (3, 8, 0.6), 0.1); r.box(l, cloth(BLOOD, 0.44, folds=0.24, ragged=3, wide=3.6), (-sd * 1.9 if sd > 0 else -1.1, 4.2, 2.4), (3, 8, 0.6), 0.1)
    return r


def robe(r, mat, sleeve, trim, belt, stole=None, long=11.4):
    """a robe down to the ankles: the skirt goes with the legs, one half on each"""
    c = part(r, 'c', 'body'); r.box(c, mat, (-4, 12, -2), (8, 12, 4), 0.55); r.box(c, trim, (-3.2, 23.2, -2), (6.4, 1.2, 4), 0.75)
    if belt: r.box(c, belt, (-4, 13, -2), (8, 1, 4), 0.78)
    for n, sd in SD:
        a = part(r, 'c', f'{n}_arm'); x0 = -8 if sd < 0 else 4; r.box(a, sleeve, (x0, 15, -2), (4, 9, 4), 0.42); r.box(a, sleeve, (x0, 12.6, -2), (4, 4.6, 4), 0.85); r.box(a, trim, (x0, 12.4, -2), (4, 0.7, 4), 0.98)
        l = part(r, 'c', f'{n}_leg'); lx = -3.9 if sd < 0 else -0.1; r.box(l, mat, (lx, 12 - long, -2), (4, long, 4), 0.72)
        if stole:
            r.box(c, stole, (sd * 2.2 - 0.9, 13.6, -3.1), (1.8, 10.8, 0.5)); r.box(l, stole, (sd * 0.3 - 0.9, 3.6, -3.2), (1.8, 8.6, 0.5))


@gear
def suit_priest():
    r = body('suit_priest'); ivory = cloth(LINEN_W, 0.64, folds=0.14, trim=GILT, wide=4.6); robe(r, ivory, cloth(LINEN_W, 0.62, folds=0.14, wide=4), gilt, None, stole=cloth(CRIMSON, 0.5, folds=0.06, trim=GILT)); c = 'c_body'
    # a chasuble over the shoulders with a cross, and the mitre
    r.box(c, crossed(cloth(CRIMSON, 0.48, folds=0.1, trim=GILT), ramp('7e4e14 b67c22 dcaa3c f4d270 fdf0b4'), w=0.14, y=0.62, span=0.56, tall=0.94, side='ns'), (-4.4, 15, -2.2), (8.8, 9.4, 4.4), 0.72)
    for sd in (-1, 1): r.box(c, gilt, (sd * 2 - 0.5, 23.8, -3.2), (1, 1, 0.6))
    h = part(r, 'h', 'head'); m = cloth(LINEN_W, 0.66, folds=0.04); r.box(h, gilt, (-4, 30.8, -4), (8, 1.6, 8), 0.5)
    for z, t in ((-4.2, 7), (3.4, -7)):
        n = r.tilt(h, crossed(m, ramp('7e4e14 b67c22 dcaa3c f4d270 fdf0b4'), w=0.12, y=0.5, span=0.5, tall=0.96, side='ns'), (0, 32.4, z), (t, 0, 0), (-4.2, 0, 0), (8.4, 4, 0.9))
        for i, (w, y) in enumerate(((6.6, 4), (4.6, 5.4), (2.4, 6.8))): r.tilt(n, m, (0, 32.4, z), (0, 0, 0), (-w / 2, y, 0), (w, 1.5, 0.9))
        r.tilt(n, gilt, (0, 32.4, z), (0, 0, 0), (-0.5, 0, -0.15 if z < 0 else 0.25), (1, 8, 0.8))
    for sd in (-1, 1): r.tilt(h, cloth(CRIMSON, 0.5, trim=GILT), (sd * 1.7, 31, 4.5), (4, 0, sd * 3), (-0.9, -8, 0), (1.8, 8, 0.4))
    return r


@gear
def suit_cultist():
    r = body('suit_cultist'); m = cloth(ramp('0a0508 180a10 2c1018 481820 6c2a2c 985048'), 0.46, folds=0.24, wide=3.8, trim=DGOLD); d = cloth(ramp('0a0508 180a10 2c1018 481820 6c2a2c 985048'), 0.42, folds=0.24, wide=3.4); robe(r, m, d, metal(DGOLD, 0.48), wood(ramp('0a0608 1a1014 2e1e22 4a3034 6a484a'))); c = 'c_body'
    r.box(c, metal(DGOLD, 0.5), (-1.6, 17.2, -3.2), (3.2, 3.2, 0.6)); r.decal(r.boxes[-1], 'n', 0, 0, ['r.r', '.r.', 'r.r'], {'r': 'ff5a1e*'})
    for sd in (-1, 1): r.tilt(c, metal(DGOLD, 0.45), (sd * 1.2, 20, -2.9), (0, 0, sd * -28), (-0.4, 0, -0.3), (0.8, 4.4, 0.6)); r.box(c, bone, (sd * 2.6 - 0.5, 10.6, -3.1), (1, 2.6, 0.8))
    # a deep hood with horns of a goat that come through the cloth, and a mask of bone
    h = part(r, 'h', 'head'); r.box(h, d, (-4, 24, -3.4), (8, 8.4, 8), 0.7); r.box(h, d, (-4, 30.6, -4.4), (8, 2.4, 2), 0.72); r.tilt(h, d, (0, 32.4, 2), (-26, 0, 0), (-2.6, -1, 0), (5.2, 3, 5)); k = r.box(h, bone, (-3.2, 25.4, -4.9), (6.4, 5.6, 0.9)); W = k['size'][0]; r.decal(k, 'n', 0, 1, ['kk' + '.' * (W - 4) + 'kk', '.e' + '.' * (W - 4) + 'e.', '.' * W, '..' + 'k' * (W - 4) + '..'], {'k': '1a0a08', 'e': 'ff6a20*'})
    for sd in (-1, 1): r.box(h, d, (sd * 4.4 - 0.7, 24, -4.9), (1.4, 8.6, 2), 0.2)
    for sd in (-1, 1):
        p = h; y0 = 32.4; x = sd * 2.6
        for i, (l, w, rx, rz) in enumerate(((3, 1.9, -16, 26), (3, 1.6, -22, 6), (2.8, 1.1, -26, -10))): n = r.bone(f'h_goat{sd}{i}', p, (x, y0, 0), (rx, 0, sd * rz)); r.box(n, hornm, (x - w / 2, y0 - 0.3, -w / 2), (w, l + 0.4, w)); y0 += l; p = n
    return r


@gear
def suit_druid():
    r = body('suit_druid'); m = cloth(ramp('2a2a18 444426 62603a 847f52 aaa474 d0ca9c'), 0.5, folds=0.22, wide=4, trim=MOSS); hide = fur(ramp('241a12 3e2e20 5e4832 82684a a68c68 c8b490'), 0.52, 4); robe(r, m, m, wood(OLDWOOD), wood(ramp('4a3a20 7a6236 a88c54 ccb47c e8d8a8'))); c = 'c_body'; r.box(c, hide, (-4.6, 20.4, -2.6), (9.2, 4, 5.2), 0.6)
    lf = lambda s: skin(LEAF, 0.5 + s * 0.05, 0.4)
    for i in range(7): r.tilt(c, lf(i % 3), (-3.9 + i * 1.3, 20.8, -3.4), (8, 0, (i - 3) * -5), (-0.9, -2.6 - (i % 2), -0.3), (1.8, 2.8 + (i % 2), 0.6)); r.tilt(c, lf(i % 3), (-3.9 + i * 1.3, 20.8, 3.2), (-8, 0, (i - 3) * -5), (-0.9, -2.6 - (i % 2), -0.3), (1.8, 2.8 + (i % 2), 0.6))
    for sd in (-1, 1): r.box(c, bone, (sd * 1.4 - 0.4, 18.6, -3.8), (0.8, 2.2, 0.8))
    r.box(c, light(ramp('2a7a4a 4ac07a 9af0b8 e8fff0'), 0.7), (-0.8, 17.8, -3.9), (1.6, 1.6, 1)); h = part(r, 'h', 'head'); a = horn(OLDWOOD, 2.4); r.box(h, wood(OLDWOOD), (-4, 30, -4), (8, 1.4, 8), 0.5)
    for i in range(10): t = math.radians(i * 36 + 10); r.tilt(h, lf(i % 3), (4.4 * math.sin(t), 31, -4.4 * math.cos(t)), (0, -math.degrees(t), 0), (-1.1, -0.6 + (i % 2) * 0.5, -0.6), (2.2, 1.9, 1))
    for sd in (-1, 1):
        q = r.tilt(h, a, (sd * 3, 31.4, -1), (-12, 0, sd * 30), (-0.7, 0, -0.7), (1.4, 5.6, 1.4), name=f'h_ant{sd}'); q2 = r.tilt(q, a, (sd * 3, 36.6, -1), (-8, 0, sd * -24), (-0.55, 0, -0.55), (1.1, 5, 1.1), name=f'h_ant{sd}b')
        for p, y0, t, l in ((q, 34, 66, 3), (q2, 38.4, 62, 3.2), (q2, 40.6, -50, 2.4)): r.tilt(p, a, (sd * 3, y0, -1), (-14, 0, sd * t), (-0.4, 0, -0.4), (0.8, l, 0.8))
    return r


def necklace(name, bead, make):
    r = body(name); b = part(r, 'w', 'body')
    for sd in (-1, 1):
        for i in range(5): x, y = sd * (3.4 - i * 0.62), 23.6 - i * 1.15; r.box(b, bead if i % 4 else gilt if name == 'symbol_catholic' else bead, (x - 0.42, y - 0.42, -2.75), (0.84, 0.84, 0.84))
    make(r, b); return r


@gear
def symbol_catholic(): return necklace('symbol_catholic', wood(ramp('2a1610 4c2418 743a22 9a5834 c08050')), lambda r, b: (r.box(b, gilt, (-0.5, 14.4, -3), (1, 3.8, 0.7)), r.box(b, gilt, (-1.4, 16.3, -3), (2.8, 1, 0.7))))
@gear
def symbol_satanic():
    def m(r, b): r.box(b, nightp, (-1.5, 14.8, -2.9), (3, 3, 0.5)); r.decal(r.boxes[-1], 'n', 0, 0, ['r.r', '.r.', 'rrr'], {'r': 'ff5a1e*'}); r.box(b, rust, (-0.4, 13.4, -3.1), (0.8, 1.6, 0.6)); r.box(b, rust, (-1, 13.9, -3.1), (2, 0.6, 0.5))
    return necklace('symbol_satanic', nightp, m)
@gear
def symbol_old():
    def m(r, b): r.box(b, stone(GREYSTONE), (-1.3, 14.9, -3), (2.6, 2.8, 0.7)); r.decal(r.boxes[-1], 'n', 0, 0, ['.e.', 'e.e', '.e.'], {'e': 'a8f0a0*'}); [r.tilt(b, feathers(MOSS, 2, 0.6), (x, 15, -2.8), (0, 0, x * 10), (-0.5, -2.8, -0.1), (1, 2.8, 0.3)) for x in (-1, 0, 1)]
    return necklace('symbol_old', bone, m)


# ---------------------------------------------------------------- icons

def leave(r, keep):
    """only the bones of one piece, for its icon"""
    q = Rig(r.name); q.bones = r.bones; q.boxes = [b for b in r.boxes if keep(b['bone'])]; q.anims = {}; ids = {b['id'] for b in q.boxes}; q.decals = [d for d in r.decals if d[0] in ids]
    m = {b['id']: i for i, b in enumerate(q.boxes)}; q.boxes = [{**b, 'id': i} for i, b in enumerate(q.boxes)]; q.decals = [(m[d[0]], *d[1:]) for d in q.decals]; return q


def owner(r, bone):
    while r.bones[bone]['parent'] and not (len(bone) > 1 and bone[1] == '_' and bone[0] in 'hclbw'): bone = r.bones[bone]['parent']
    return bone[0]


SUITS = dict(templar=('helmet', 'chestplate', 'leggings', 'boots'), infernal=('helmet', 'chestplate', 'leggings', 'boots'), priest=('helmet', 'chestplate'), cultist=('helmet', 'chestplate'), druid=('helmet', 'chestplate'))


def icons():
    items.D = ASSETS / 'textures/item'; P = items.portrait; S = items.save
    for n, y, p, t in (('holy_longsword', 90, 0, 45), ('holy_halberd', 90, 0, 45), ('hell_sword', 90, 0, 45), ('hell_scythe', 90, 0, 45)): S(n, P(GEAR['held_' + n](), y, p, t))
    for n in ('prayer_book', 'black_grimoire', 'book_of_songs'): S(n, P(GEAR['held_' + n](), 64, -16, 0, 27))
    for suit, pieces in SUITS.items():
        r = GEAR['suit_' + suit]()
        for piece in pieces:
            if piece == 'leggings': items.legs(suit, *((STEEL, GILT, STEEL, LINEN_W) if suit == 'templar' else (NIGHT, ramp('1e0a0a 4a1814 7e2c20 b04a30 dc7c50 fcc090'), NIGHT, BLOOD))); continue
            q = leave(r, lambda b: owner(r, b) == dict(helmet='h', chestplate='c', leggings='l', boots='b')[piece]); S(f'{suit}_{piece}', P(q, 24, -10, 0, 28))
    for n, f in (('rosary', 'symbol_catholic'), ('inverted_pendant', 'symbol_satanic'), ('old_talisman', 'symbol_old')): S(n, P(GEAR[f](), 0, 0, 0, 28))
    # a flask, two seals and a doll of straw
    r = hand('x'); w = metal(ramp('2a5a8a 4a90c4 86c4e8 c8ecfa ffffff'), 0.55, hammered=0.2); r.box('root', w, (-3.4, 0, -3.4), (6.8, 6.4, 6.8)); r.box('root', w, (-2.6, 6.4, -2.6), (5.2, 1.4, 5.2)); r.box('root', metal(ramp('8aa8b8 b8d0dc e0eef4 ffffff'), 0.6), (-1.2, 7.6, -1.2), (2.4, 2.6, 2.4)); r.box('root', wood(), (-1.4, 10, -1.4), (2.8, 1.8, 2.8)); r.box('root', gilt, (-0.6, 1.2, -3.9), (1.2, 4.6, 0.8)); r.box('root', gilt, (-1.9, 3.4, -3.9), (3.8, 1.2, 0.8)); r.box('root', gilt, (-1.5, 7.4, -1.5), (3, 0.7, 3)); S('holy_water', P(r, 24, -14, 12, 27))
    for n, ring, disc, emblem, pal in (('crusader_seal', gilt, cloth(LINEN_W, 0.66, folds=0.02), ['..rr..', '..rr..', 'rrrrrr', 'rrrrrr', '..rr..', '..rr..'], {'r': 'c0242a'}), ('infernal_seal', rust, nightp, ['r....r', '.r..r.', 'rrrrrr', '.rrrr.', '.r..r.', '..rr..'], {'r': 'ff6a20'})):
        r = hand('x')
        for i in range(4): r.tilt('root', ring, (0, 0, 0), (0, 0, i * 45), (-2.6, -6.2, -1), (5.2, 12.4, 2)); r.tilt('root', disc, (0, 0, 0), (0, 0, i * 45), (-2, -4.9, -1.3), (4, 9.8, 2.6))
        b = r.box('root', disc, (-3, -3, -1.8), (6, 6, 2)); r.decal(b, 'n', 0, 0, emblem, pal); S(n, P(r, 22, -12, 0, 26))
    r = hand('x'); st = wood(ramp('5a4418 8a6c28 b8963e dcbc60 f4dc90')); ro = plain('7a1a1a'); r.box('root', st, (-2.4, 4, -1.8), (4.8, 6, 3.6)); r.box('root', st, (-2.2, 10.4, -2), (4.4, 4.2, 4)); r.decal(r.boxes[-1], 'n', 0, 1, ['k..k', '....', '.kk.'], {'k': '1a0c0a'}); r.box('root', ro, (-2.6, 9.6, -2), (5.2, 1, 4)); r.box('root', ro, (-2.7, 4.6, -2.1), (5.4, 1, 4.2))
    for sd in (-1, 1): r.tilt('root', st, (sd * 2.2, 9, 0), (0, 0, sd * 70), (-1.1, 0, -1.1), (2.2, 5, 2.2)); r.tilt('root', st, (sd * 1.3, 4.4, 0), (0, 0, sd * 172), (-1.1, 0, -1.1), (2.2, 5, 2.2))
    r.tilt('root', metal(STEEL, 0.7), (0.6, 7.6, -1.6), (-64, 20, 0), (-0.4, 0, -0.4), (0.8, 7, 0.8)); r.tilt('root', metal(STEEL, 0.8), (0.6, 7.6, -1.6), (-64, 20, 0), (-1, 6.6, -1), (2, 0.8, 2)); S('cursed_doll', P(r, 24, -12, 0, 28))
    items.MOBS = dict(crusader=('e8e4dc', 'c0242a', ['...#...', '...#...', '.#####.', '...#...', '...#...', '...#...', '..###..']), grand_master=('f0e8d0', 'dcaa3c', ['#..#..#', '##.#.##', '.#####.', '..###..', '...#...', '..###..', '.#####.']), hell_knight=('1c161e', 'ff5a1e', ['#.....#', '#.....#', '##...##', '.#####.', '.#o#o#.', '.#####.', '..#.#..']),
                      herald=('2c1018', 'ff8a30', ['#..#..#', '.#####.', '..#.#..', '#######', '..#.#..', '...#...', '...#...']), warden=('54402c', '8ac88a', ['#.#.#.#', '.#.#.#.', '..###..', '.#o#o#.', '.#####.', '..###..', '...#...']), imp=('8a1e1a', 'ffd040', ['#.....#', '##...##', '#######', '.#o#o#.', '.#####.', '..#.#..', '.......'])); items.COVER = {}; items.eggs()


# ---------------------------------------------------------------- light

def effects():
    import effects as fx
    fx.D = ASSETS / 'textures/effect'; G = fx.grid; soft = lambda d, w: np.exp(-(d / w) ** 2); L = lambda x, y, p, q, w: soft(np.hypot(np.clip(((x - p[0]) * (q[0] - p[0]) + (y - p[1]) * (q[1] - p[1])) / ((q[0] - p[0]) ** 2 + (q[1] - p[1]) ** 2), 0, 1) * (q[0] - p[0]) + p[0] - x, np.clip(((x - p[0]) * (q[0] - p[0]) + (y - p[1]) * (q[1] - p[1])) / ((q[0] - p[0]) ** 2 + (q[1] - p[1]) ** 2), 0, 1) * (q[1] - p[1]) + p[1] - y), w)
    x, y = G(128); r = np.hypot(x, y); a = np.arctan2(y, x); inside = (r < 0.985) * 1.0
    ring = lambda q, w: soft(r - q, w)
    # the seal of the church: rings, a cross with open ends, and rays between its arms
    cr = np.maximum.reduce([L(x, y, (0, -0.6), (0, 0.6), 0.035), L(x, y, (-0.6, 0), (0.6, 0), 0.035)] + [L(x, y, (sx * 0.6 if h else -0.1 * 1, -0.1 if h else sx * 0.6), (sx * 0.6 if h else 0.1, 0.1 if h else sx * 0.6), 0.03) for sx in (-1, 1) for h in (0, 1)]); ray = (soft(((a / math.tau * 24) % 1) - 0.5, 0.12) * (r > 0.7) * (r < 0.86)) * 0.8; petal = soft(np.abs(((a / math.tau * 4 + 0.5) % 1) - 0.5) - 0.0, 0.05) * soft(r - 0.4, 0.14) * 0.9
    fx.save('seal', np.clip(ring(0.93, 0.03) + ring(0.66, 0.018) + cr + ray + petal + 0.16 * (1 - r), 0, 1) * inside)
    P = [(0.74 * math.sin(math.pi + i * math.tau * 2 / 5), -0.74 * math.cos(math.pi + i * math.tau * 2 / 5)) for i in range(6)]; st = np.maximum.reduce([L(x, y, P[i], P[i + 1], 0.03) for i in range(5)]); g = soft(np.abs(((a / math.tau * 15) % 1) - 0.5), 0.14) * (np.abs(r - 0.835) < 0.055) * ((np.floor(a / math.tau * 15) % 4) != 0); fx.save('star', np.clip(ring(0.93, 0.03) + ring(0.75, 0.02) + st + g + 0.22 * np.clip(1 - r, 0, 1), 0, 1) * inside)
    q = (a / math.tau * 12) % 1; n = np.floor(a / math.tau * 12); u, v = (q - 0.5) / 0.24, (r - 0.8) / 0.09; gl = np.where((np.abs(u) < 1) & (np.abs(v) < 1), np.maximum(soft(u, 0.24), soft(v - np.where(n % 3 == 0, u, np.where(n % 3 == 1, -u, 0.7 - np.abs(u) * 1.4)), 0.26)), 0); sp = soft((((r / 0.62) * 1.7 - a / math.tau * 3) % 1) - 0.5, 0.1) * (r < 0.62) * (r > 0.06); fx.save('rune', np.clip(ring(0.93, 0.024) + ring(0.66, 0.018) + gl + sp, 0, 1) * inside)
    x, y = G(64); r = np.hypot(x, y); fx.save('glow', np.clip(1 - r, 0, 1) ** 1.6)
    j, i = np.mgrid[0:128, 0:32]; k = noise(np.stack([i, j * 0.12, 0 * i], -1).astype(float), 4, 3); fx.save('beam', np.clip((j / 127) ** 0.7 * (0.45 + 0.75 * k), 0, 1))
    j, i = np.mgrid[0:64, 0:64]; k = noise(np.stack([np.minimum(i, 63 - i), j * 0.2, 0 * i], -1).astype(float), 5, 9); ln = np.maximum(soft((i % 16) - 7.5, 1.1), 0) * 0.5; fx.save('wall', np.clip((j / 63) ** 1.5 * (0.35 + 0.55 * k + ln) + (j > 60) * 0.5, 0, 1))
    # two links, one seen from the front and one from its side, that glow like iron from the forge
    j, i = np.mgrid[0:32, 0:16] + 0.5; e = np.abs(np.hypot((i - 8) / 5, (j - 8) / 8.5) - 0.8) < 0.24; s = (np.abs(i - 8) < 1.7) & (np.abs(j - 24) < 9.4) | (np.abs(i - 8) < 1.7) & (j < 1.6); on = (e | s) * 1.0; t = np.clip(0.55 + 0.6 * (noise(np.stack([i, j, 0 * i], -1), 3, 2) - 0.5) + 0.25 * s, 0, 0.99); c = ramp('7a1006 d8300e ff7a20 ffc458 fff0b0'); fx.save('chain', on, c[np.floor(t * 5).astype(int)])
    # small pictures of the blessings and the curses
    D2 = ASSETS / 'textures/mob_effect'; D2.mkdir(parents=True, exist_ok=True)
    art = dict(blessed=(['........gg........', '........gg........', '.....gg.gg.gg.....', '......g.gg.g......', '........gg........', '...gggggggggggg...', '...gggggggggggg...', '........gg........', '......g.gg.g......', '.....gg.gg.gg.....', '........gg........', '........gg........', '........gg........', '........gg........'], 'f4d270'),
               dark_fervour=(['........r.........', '.......rr.........', '.......rrr..r.....', '...r..rrrr.rr.....', '...rr.rrrrrrr.....', '...rrrrrrrrrrr....', '..rrrrryrrrrrr....', '..rrrryyyrryrrr...', '..rrryyyyyyyrrr...', '..rrryywwyyyrrr...', '...rrywwwwyyrr....', '...rryywwwyyrr....', '....rryywyyrr.....', '......rrrrr.......'], 'dc3018'),
               old_favour=(['..............gg..', '..........gggggg..', '.......ggggggwg...', '.....gggggggwgg...', '....ggggggwwgg....', '...gggggwwgggg....', '...ggggwggggg.....', '...gggwggggg......', '...ggwggggg.......', '...gwggggg........', '..bwggg...........', '.bb...............', 'bb................'], '6cc060'),
               cursed=(['....pppppppp......', '...pppppppppp.....', '..pppppppppppp....', '..ppkkppppkkpp....', '..pkkkkppkkkkp....', '..pkkrkppkrkkp....', '..ppkkppppkkpp....', '..pppppkkppppp....', '...ppppkkpppp.....', '....pppppppp......', '....p.pp.pp.......', '....p.pp.pp.......', '......pp..........'], '9a5aa8'),
               outcast=(['........cc........', '........cc........', '........c.........', '...ccc.c...ccc....', '...cccc...cccc....', '......c...........', '........c.........', '.......cc.........', '........c.........', '........cc........', '.......cc.........', '........cc........', '........cc........'], 'a8a4ae'))
    pal = dict(g=None, r=None, p=None, c=None, y='ff9a30', w='fff2b8', b='7a5230', k='1c1020')
    for n, (rows, col) in art.items():
        im = np.zeros((18, 18, 4)); oy = (18 - len(rows)) // 2
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == '.': continue
                c = np.array(hexc(pal[ch] or col), float) if not (n == 'cursed' and ch == 'r') else np.array(hexc('ff4a2a'), float); up = j == 0 or rows[j - 1][i:i + 1] in ('.', ''); im[oy + j, i] = (*np.clip(c * (1.18 if up else 1 - 0.02 * j), 0, 255), 255)
        im = np.pad(im, ((0, 0), (0, 0), (0, 0))); on = im[..., 3] > 0; Image.fromarray(im.astype(np.uint8), 'RGBA').save(D2 / f'{n}.png', optimize=True)


if __name__ == '__main__':
    out = sys.argv[1]
    for n, f in GEAR.items():
        r = f(); r.save(); views = ((35, -8), (200, -8)); r.sheet(f'{out}/g_{n}.png', views=views, size=(300, 380)); print(n, r.tex, len(r.boxes))
        if n.startswith('suit_'):
            for d in ('humanoid', 'humanoid_leggings'): t = ASSETS / f'textures/entity/equipment/{d}/{n}.png'; t.parent.mkdir(parents=True, exist_ok=True); shutil.copy(ASSETS / f'textures/entity/{n}.png', t)
    icons(); effects()
