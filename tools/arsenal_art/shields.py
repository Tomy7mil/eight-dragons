"""Three kinds of shield: a tower to stand behind, a buckler to be quick with, and the ward of a mage. In the hand they look to the front (-z), with the fist at the origin.
python3 shields.py <folder for the pictures> [names]"""
from kit import *
SHIELDS = {}
IRONS = ramp('1a1e24 343a44 565e6a 808a96 b0b8c0 e0e6ea'); PLANK = ramp('24160c 422a16 664222 8c6036 b48450 d8b07c'); COAT = ramp('1a120a 33230f 523a1c 74552c 9a7844 c4a26c'); AMETHYST = ramp('4a1a7c 7c38bc b070ec dcb4ff fff0ff'); BONES = ramp('3a2e24 665442 94806a c0ae94 e2d4bc f8f0e0'); SILVERS = ramp('2a3040 4c566a 78849a a8b4c6 d6e0ea ffffff')


def grip(r): r.box('root', tooled(COAT, 0.42), (-0.8, -2.6, 0.2), (1.6, 5.2, 1)); r.box('root', tooled(COAT, 0.3), (-3, 1.2, -0.7), (6, 1, 0.5)); return r


def tower(name, face, rim, boss, sign=None, colour=None, tops=None, ridge=None):
    """as tall as from the shoulder to the knee, in three leaves that bend back"""
    r = Fine(name); r.bone('root', None, (0, 0, 0)); H = 20; y0 = -10.5
    mid = r.box('root', face, (-3.6, y0, -2.4), (7.2, H, 1.1)); r.box('root', rim, (-3.7, y0 + H - 0.2, -2.6), (7.4, 1.1, 1.4)); r.box('root', rim, (-3.7, y0 - 0.9, -2.6), (7.4, 1.1, 1.4))
    for sd in (-1, 1):
        w = r.bone(f'leaf{sd}', 'root', (sd * 3.5, 0, -2.3), (0, sd * -26, 0)); lo = 3.5 if sd > 0 else -7
        r.box(w, face, (lo, y0 + 0.8, -2.3), (3.5, H - 1.6, 1)); r.box(w, rim, (sd * 7 - 0.5, y0 + 1, -2.6), (1, H - 2, 1.5)); r.box(w, rim, (lo, y0 + H - 1, -2.5), (3.5, 1, 1.3)); r.box(w, rim, (lo, y0, -2.5), (3.5, 1, 1.3))
        if tops: k = r.bone(f'horn{sd}', w, (sd * 6.4, y0 + H - 0.4, -1.8), (-14, 0, sd * -16)); r.box(k, tops, (sd * 6.4 - 0.7, y0 + H - 0.6, -2.5), (1.4, 2.6, 1.4)); m = r.bone(f'tip{sd}', k, (sd * 6.4, y0 + H + 1.9, -1.8), (-10, 0, sd * 14)); r.box(m, tops, (sd * 6.4 - 0.4, y0 + H + 1.7, -2.2), (0.8, 2, 0.8))
    if boss: r.box('root', boss, (-1.8, -1.6, -3.5), (3.6, 3.6, 1.4)); r.box('root', boss, (-1, -0.8, -4), (2, 2, 0.8)); r.box('root', rim, (-0.6, y0 + 0.4, -2.75), (1.2, H - 0.8, 0.6))
    if ridge:
        for i, y in enumerate((-8, -4.4, -0.8, 2.8, 6.4)): r.box('root', ridge, (-0.9 + abs(i - 2) * 0.1, y, -3.2), (1.8 - abs(i - 2) * 0.2, 2.6, 1))
    if sign: r.decal(mid, 'n', 0, 6, SMALL[sign], {'#': colour})
    r.upright = True
    return grip(r)


# the same signs, seven by seven
SMALL = {'fire': '...#...|..##...|.###.#.|.#####.|##.#.##|##...##|.##.##.', 'ice': '#..#..#|.#.#.#.|..###..|#######|..###..|.#.#.#.|#..#..#', 'lightning': '....##.|...##..|..##...|.#####.|...##..|..##...|.##....', 'water': '...#...|...#...|..###..|.#####.|#.#####|##.####|.#####.',
         'plant': '....###|..#####|.###.##|.##.##.|##.###.|#.###..|#......', 'earth': '...#...|..###..|.##.##.|##.#.##|.##.##.|..###..|...#...', 'wind': '.###...|#...#..|#.#.#..|.##.#.#|....##.|#####..|...#...', 'arcane': '...#...|..#.#..|.#.#.#.|#.###.#|.#.#.#.|..#.#..|...#...'}
SMALL = {k: v.split('|') for k, v in SMALL.items()}


def disc(r, bone, mat, R, z, d, grow=0.0):
    """round, out of three boxes"""
    for i, (w, h) in enumerate(((1, 0.42), (0.8, 0.8), (0.42, 1))): r.box(bone, mat, (-R * w, -R * h, z - i * 0.04), (2 * R * w, 2 * R * h, d + i * 0.08), grow)


def buckler(name, face, rim, boss, spike=None, studs=None, blades=None):
    r = Fine(name); r.bone('root', None, (0, 0, 0)); R = 6; disc(r, 'root', rim, R, -1.6, 1); disc(r, 'root', face, R * 0.82, -2.2, 1); disc(r, 'root', boss, 2.1, -3.2, 1.2)
    if spike: r.box('root', spike, (-0.8, -0.8, -4.4), (1.6, 1.6, 1.4)); r.box('root', spike, (-0.4, -0.4, -5.2), (0.8, 0.8, 1))
    for i in range(8):
        a = math.radians(45 * i + 22.5); x, y = math.cos(a) * R * 0.66, math.sin(a) * R * 0.66
        if studs: r.box('root', studs, (x - 0.45, y - 0.45, -2.7), (0.9, 0.9, 0.6))
    if blades:
        for i in range(4): k = r.bone(f'fin{i}', 'root', (0, 0, -1.2), (0, 0, 45 + 90 * i)); r.box(k, blades, (-1.1, R * 0.86, -1.5), (2.2, 1.9, 0.6)); r.box(k, blades, (-0.5, R * 0.86 + 1.8, -1.4), (1, 1.1, 0.5))
    return grip(r)


def ward(name, frame, pane, heart, petals=None, crown=True):
    """a pane of crystal held in a frame, with a stone in the middle"""
    r = Fine(name); r.bone('root', None, (0, 0, 0)); g = r.bone('pane', 'root', (0, 0, -1.8), (0, 0, 45)); r.box(g, pane, (-4.2, -4.2, -2.1), (8.4, 8.4, 0.6))
    for i in range(4):
        k = r.bone(f'side{i}', 'root', (0, 0, -1.8), (0, 0, 45 + 90 * i)); r.box(k, frame, (-4.9, 4.1, -2.5), (9.8, 1.1, 1.4)); r.box(k, frame, (-5.3, 4.3, -2.7), (1.5, 1.5, 1.8))
        c = r.bone(f'end{i}', 'root', (0, 0, -1.8), (0, 0, 90 * i)); up = i == 0; down = i == 2
        r.box(c, frame, (-0.8, 6, -2.4), (1.6, 3.2 if up and crown else 4 if down else 1.8, 1.2)); r.box(c, frame, (-0.35, 1.4, -2.55), (0.7, 5, 0.6))
        if petals and not down: r.box(c, petals, (-0.45, 8.8 if up and crown else 7.4, -2.2), (0.9, 1.6, 0.8))
        if petals and not up and not down:
            for q in (-1, 1): m = r.bone(f'claw{i}{q}', c, (q * 1.2, 6.6, -1.8), (0, 0, q * -38)); r.box(m, petals, (q * 1.2 - 0.5, 6.4, -2.2), (1, 2.6, 0.8))
    disc(r, 'root', frame, 2, -2.9, 0.9); r.tilt('root', heart, (0, 0, -3.3), (0, 0, 45), (-1.1, -1.1, -0.5), (2.2, 2.2, 1)); return grip(r)


def crystal(colours, base=0.5):
    """a pane of cut stone: long lights that run across, and the edges of the cut"""
    def m(f):
        t = base + 0.16 * np.sin((f.i + f.j) * 0.9) + 0.14 * (noise(f.p, 3, 4) - 0.5) - 0.12 * (np.abs(f.i - f.j) < 1) - 0.12 * (np.abs(f.i + f.j - f.w + 1) < 1); return paint(f, t, colours, 8)
    return m


def every():
    iron = wrought(IRONS, 0.52); stitched = tooled(COAT, 0.52, stitch=ramp('6e6654 b8ae94 f0ead6')); bone = horn(BONES, 2.4, base=0.56); out = {}
    out['iron_tower'] = lambda n: tower(n, wood(PLANK, base=0.48), iron, metal(IRONS, 0.62)); out['iron_buckler'] = lambda n: buckler(n, stitched, iron, metal(IRONS, 0.62), studs=metal(IRONS, 0.7)); out['apprentice_ward'] = lambda n: ward(n, wood(PLANK, base=0.42), crystal(ramp('241440 3e2470 6a40a8 9c70d8 cca8f8 f4e4ff')), light(AMETHYST, 0.6))
    import suits, metals
    AMBER = ramp('5a1a10 a8301c ec6a40 ffb48c fff0e0'); SEA = ramp('0a2a5c 1c5cb0 50a4f0 b4e0ff f4ffff'); COAL = ramp('3a0e0a 8c2414 e85a28 ffb060 fff0c4'); SKY = ramp('1c6c80 40b0c4 8ce8ec d8ffff ffffff')
    for k, stone in (('copper', AMBER), ('iron', AMETHYST), ('gold', AMBER), ('diamond', SEA), ('netherite', COAL), ('aetherite', SKY)):
        m, trim = metals.MATS[k]['m'], metals.MATS[k]['trim']; two = k in ('netherite', 'gold'); plate = metals.surface(k, m, trim, 0.56, 6); bright = metals.surface(k, m, trim, 0.7, 7, rivets=False, inlay=False); edge = metals.surface(k, trim if k == 'netherite' else m, trim, 0.64, 8, rivets=False, inlay=False)
        gem = crystal(stone, 0.6); glass = np.concatenate([stone[:1] * 0.35, stone[:1] * 0.7, stone[:4]])
        if k != 'iron':
            out[f'{k}_tower'] = lambda n, p=plate, b=bright, e=edge, k=k, g=gem: tower(n, p, e, b if k in ('copper', 'netherite') else g, tops=e if k in ('gold', 'netherite') else None, ridge=b if k in ('diamond', 'aetherite') else None)
            out[f'{k}_buckler'] = lambda n, p=plate, b=bright, e=edge, k=k, g=gem: buckler(n, p, e, b if k in ('copper', 'netherite') else g, spike=e if k == 'netherite' else None, studs=e if k in ('copper', 'gold', 'netherite') else None, blades=e if k in ('diamond', 'aetherite') else None)
        out[f'{k}_ward'] = lambda n, b=bright if k == 'netherite' else edge, gl=glass, g=gem, k=k: ward(n, b, crystal(gl, 0.5), g, petals=b if k in ('gold', 'diamond', 'netherite', 'aetherite') else None, crown=k != 'copper')
    for e in ELEMENTS:
        q = HUES[e]; hot = '%02x%02x%02x*' % tuple(int(v) for v in q['glow'][2]); sc = wyrm(q['hide'], 0.52); steel = wrought(q['steel'], 0.52, line=bellied(q['steel'])); bright = wrought(q['steel'], 0.68); shine = light(q['glow'], 0.62)
        glass = np.concatenate([q['glow'][:1] * 0.35, q['glow'][:1] * 0.7, q['glow'][:4]])
        out[f'{e}_scale_tower'] = lambda n, sc=sc: tower(n, sc, bone, None, tops=horn(BONES, 1.8), ridge=bone); out[f'{e}_scale_buckler'] = lambda n, sc=sc, q=q: buckler(n, sc, tooled(q['skin'], 0.46), bone, spike=bone)
        out[f'{e}_scale_ward'] = lambda n, g=glass, s=shine: ward(n, bone, crystal(g, 0.44), s, petals=horn(BONES, 1.6))
        out[f'{e}_dragonsteel_tower'] = lambda n, a=steel, b=bright, e=e, h=hot: tower(n, a, b, None, sign=e, colour=h); out[f'{e}_dragonsteel_buckler'] = lambda n, a=steel, b=bright, s=shine: buckler(n, a, b, s, blades=b)
        out[f'{e}_dragonsteel_ward'] = lambda n, b=bright, g=glass, s=shine: ward(n, b, crystal(g, 0.56), s, petals=b)
    return out


if __name__ == '__main__':
    from PIL import ImageDraw
    out = Path(sys.argv[1]); only = sys.argv[2:]; ims = []
    for n, f in every().items():
        if only and not any(o in n for o in only): continue
        r = f(f'shield_{n}'); ims.append(r.render(24, 8, (190, 230), zoom=8, center=(0, 0, -2))); print(n, r.tex, len(r.boxes))
    W = min(len(ims), 6); im = Image.new('RGB', (190 * W, 230 * ((len(ims) + W - 1) // W)))
    for i, a in enumerate(ims): im.paste(a, (190 * (i % W), 230 * (i // W)))
    im.save(out / 'shields.png')
