"""Art of the sorcery table, the scrolls, the codices, the gems and the icons of the greater spells. Called by generate.py."""
from generate import *

AMBER = ramp('3a2410 6a4420 9c6c34 c89850 e8c480 fff0c8')
SCROLLS = {  # paper, rods, ribbon
    '0': (PAGE, WOOD, ramp('4a3420 6a4c30 8c6844 a8845c c4a47c e0c8a4')), '1': (ramp('5c5844 8c8668 bcb490 dcd6b4 f0ecd4 ffffff'), SILVER, ramp('0a2c5c 14509c 2c7cd0 58a8ec 9cd4fc e0f4ff')),
    '2': (ramp('5c4a5c 8c748c baa4ba dcccdc f0e6f0 ffffff'), GOLD, ramp('3a0c54 641a8c 9438c0 bc68e0 dca4f4 f8e0ff')), '3': (ramp('7a5a1c b08c38 e0c060 f8e490 fff6c8 ffffff'), GOLD, ramp('6a0c14 a01c20 d8382c f46c48 ffa87c ffe0c8'))}
STAR4 = lambda cx, cy, a, b, turn=0: [(cx + math.cos(turn + i * TAU / 8) * (a if i % 2 == 0 else b), cy + math.sin(turn + i * TAU / 8) * (a if i % 2 == 0 else b)) for i in range(8)]


def scrolls():
    # lies along the diagonal: paper roll, a rod that comes out at both ends, ribbon around the middle
    band = lambda s0, s1, w: [along(s0, -w), along(s1, -w), along(s1, w), along(s0, w)]
    for tier, (paper, rods, ribbon) in SCROLLS.items():
        knob = [(*along(2.2), 2.2), (*along(34.4), 2.2)] if tier != '0' else []
        parts = [(shape(polys=[band(1.5, 35, 1.2)], dots=knob), rods, 0.6), (shape(polys=[band(4.5, 32, 5.2)]), paper, 0.2), (shape(polys=[[along(6, 4.4), along(30.5, 4.4), along(29.5, 8.6), along(7.5, 8.2)]]), paper, 1.1),
                 (shape(polys=[band(4.5, 7, 5.4), band(29.5, 32, 5.4)]), rods if tier in '23' else paper, 0.9 if tier in '23' else -0.6)]
        parts += [(shape(polys=[band(16.4, 20.2, 5.4)]), ribbon, 0.3)]
        img = paint(parts, 5)
        for k in range(5):      # lines of writing on the loose edge
            for q in range(3 if k % 2 else 2):
                px, py = along(9.5 + k * 4.4 + q, 6.4)
                if img[int(py), int(px), 3]: img[int(py), int(px), :3] = paper[1]
        frames = 12 if tier == '3' else 1; sheet = np.concatenate([img] * frames)
        if tier == '3':
            for f in range(frames):     # a gleam that runs over the gold
                for y in range(32):
                    for x in range(32):
                        if sheet[f * 32 + y, x, 3] and abs((x - y + 32) / 64 - (f / frames * 1.6 - 0.3)) < 0.05: sheet[f * 32 + y, x, :3] += (255 - sheet[f * 32 + y, x, :3]) * 0.65
        save(sheet, f'item/scroll_{tier}.png', frames, 3)
        if tier == '0':
            save(paint(parts[:-1] + [(shape(polys=[band(17.6, 19.2, 5.4)]), LEATHER, 0.5)], 6), 'item/blank_scroll.png')
    for school, colors in SCHOOLS.items():      # wax seal with the sign of the element
        cx, cy = along(18.3); lump = [(cx + math.cos(a) * (6.1 + 0.7 * math.sin(a * 5 + len(school))), cy + math.sin(a) * (6.1 + 0.7 * math.sin(a * 5 + len(school)))) for a in np.linspace(0, TAU, 40)]
        c = AMBER if school == 'earth' else colors
        img = paint([(shape(polys=[lump]), c, -0.7)], 9); mark = shape(**emblem(school, cx, cy, 3.3), need=0.42); img[mark, :3] = c[5]
        rim = shape(dots=[(cx, cy, 5.2)]) & ~shape(dots=[(cx, cy, 4.3)]) & ~mark; img[rim, :3] = img[rim, :3] * 0.72
        save(img, f'item/seal_{school}.png')


def gems():
    cuts = {'fire': 8, 'ice': 6, 'lightning': 4, 'water': 12, 'plant': 5, 'earth': 6, 'wind': 10, 'arcane': 7}
    for school, n in cuts.items():
        c = AMBER if school == 'earth' else SCHOOLS[school]; cx, cy, R = 16, 16, 12.5; turn = -math.pi / 2
        P = lambda r, k: (cx + r * math.cos(turn + k * TAU / n), cy + r * math.sin(turn + k * TAU / n) * (1.08 if n < 8 else 1))
        img = np.zeros((32, 32, 4)); full = shape(polys=[[P(R, k) for k in range(n)]])
        for k in range(n):      # every facet has its own light
            a = turn + (k + 0.5) * TAU / n; lit = -math.cos(a) * 0.6 - math.sin(a); m = shape(polys=[[P(R, k), P(R, k + 1), P(R * 0.56, k + 1), P(R * 0.56, k)]], need=0.4)
            img[m, :3] = c[int(np.clip(round(2.2 + lit * 1.6), 1, 5))]; img[m, 3] = 255
        table = shape(polys=[[P(R * 0.58, k) for k in range(n)]]); img[table, :3] = c[3]; img[table, 3] = 255
        yy, xx = np.mgrid[0:32, 0:32]; img[table & (xx + yy < 29), :3] = c[4]; img[shape(**emblem(school, cx, cy, 3.6), need=0.42) & table, :3] = c[1]
        edge = full & ~ndi.binary_erosion(full); img[full & (img[..., 3] == 0)] = (*c[2], 255); img[edge, :3] = c[0]; img[8:10, 11:13, :3] = 255
        save(img, f'item/{school}_gem.png')


def ink():
    glass = ramp('1a2040 34406c 5c6c9c 8c9cc4 c0cce4 ffffff')
    sheet = []
    for f in range(12):
        img = paint([(shape(polys=[[(7, 17), (12, 13), (20, 13), (25, 17), (26, 27), (22, 30), (10, 30), (6, 27)]]), glass, 0.3), (shape(polys=[[(8.5, 19), (23.5, 19), (24.3, 26.5), (21.5, 28.6), (10.5, 28.6), (7.8, 26.5)]]), ARCANE, -0.8),
                     (shape(polys=[[(12, 9), (20, 9), (20, 14), (12, 14)]]), glass, 0.9), (shape(polys=[[(11, 6.5), (21, 6.5), (21, 10), (11, 10)]]), GOLD, 0.4), (shape(**emblem('arcane', 16, 23.5, 3.4), need=0.42), GOLD, 1.8)], 13)
        for k in range(5):      # sparks that turn inside
            a = TAU * (f / 12 + k / 5); x, y = int(16 + math.cos(a) * 6.4), int(23.6 + math.sin(a) * 3.2); img[y, x, :3] = ARCANE[5 if k % 2 else 4]
        sheet.append(img)
    save(np.concatenate(sheet), 'item/arcane_ink.png', 12, 3)


def codices():
    """three layers: the cover, grey so that the game dyes it; pages and metal; and the stone in the middle, grey too"""
    grey = ramp('3c3c3c 606060 8a8a8a b0b0b0 d4d4d4 f4f4f4'); stone = ramp('585858 808080 a8a8a8 cccccc eeeeee ffffff'); steel = ramp('16141c 302c3c 504a64 787090 a8a0bc e4dcf4')
    night = ramp('101838 20306c 3c58a4 6c94d8 a8d0f8 f4fcff')
    page = shape(polys=[[(8, 4.5), (28, 4.5), (28, 29), (8, 29)]]); front = shape(polys=[[(4, 2), (26, 2), (26, 27), (4, 27)]]); back = shape(polys=[[(6, 5), (29.5, 5), (29.5, 30.5), (6, 30.5)]]); spine = shape(polys=[[(3, 2), (7.6, 2), (7.6, 27), (3, 27)]])
    corner = lambda k: [[(26, 2), (26, 2 + k), (26 - k, 2)], [(26, 27), (26, 27 - k), (26 - k, 27)], [(8, 2), (8 + k * 0.8, 2), (8, 2 + k * 0.8)], [(8, 27), (8 + k * 0.8, 27), (8, 27 - k * 0.8)]]
    bands = lambda ys, h=2: [[(3, y), (7.8, y), (7.8, y + h), (3, y + h)] for y in ys]; cx, cy = 17, 14.5
    ringed = lambda r0, r1: shape(dots=[(cx, cy, r1)]) & ~shape(dots=[(cx, cy, r0)])
    looks = {
        'leather': [(shape(polys=bands((6, 20), 1.4) + [[(24, 13), (30, 13), (30, 16), (24, 16)]]), LEATHER, 0.8), (ringed(2.6, 4.4), WOOD, 1.4)],
        'gilded': [(shape(polys=bands((5, 13.5, 22)) + corner(6) + [[(24, 12), (30, 12), (30, 17), (24, 17)]]), GOLD, 0.4), (ringed(3, 5), GOLD, 0.8), (shape(lines=[([(11, 5), (23, 5)], 0.9), ([(11, 24), (23, 24)], 0.9)], need=0.4), GOLD, 1.2)],
        'dragonbone': [(shape(polys=bands((3, 8, 13, 18, 23), 3)), BONE, 0.4), (shape(polys=[[(26.8, 1), (18, 1.6), (22.5, 4.2), (23.6, 9.5)], [(26.8, 28), (18, 27.4), (22.5, 24.8), (23.6, 19.5)], [(8, 1.6), (14.5, 2), (9.6, 6)], [(8, 27.4), (14.5, 27), (9.6, 23)]]), BONE, 0.9),
                       (ringed(3.2, 5.2), BONE, 0.6), (shape(polys=[[(cx + math.cos(a - 0.3) * 5, cy + math.sin(a - 0.3) * 5), (cx + math.cos(a) * 8.6, cy + math.sin(a) * 8.6), (cx + math.cos(a + 0.3) * 5, cy + math.sin(a + 0.3) * 5)] for a in (0.79, 2.36, 3.93, 5.5)]), BONE, 1)],
        'dragonsteel': [(shape(polys=bands((4, 13, 22), 3) + [[(8, 2), (26, 2), (26, 5.4), (8, 5.4)], [(8, 23.6), (26, 23.6), (26, 27), (8, 27)], [(23, 11), (30.5, 11), (30.5, 18), (23, 18)]]), steel, 0.3), (ringed(3.2, 5.8), steel, 0.7),
                        (shape(polys=[[(15.6, 5), (18.4, 5), (18, 9.4), (16, 9.4)], [(15.6, 24), (18.4, 24), (18, 19.6), (16, 19.6)]]), steel, 1), (shape(dots=[(10, 3.8, 0.8), (24, 3.8, 0.8), (10, 25.2, 0.8), (24, 25.2, 0.8), (28.6, 14.5, 1)], need=0.35), ARCANE, 1.8)],
        'celestial': [(shape(polys=bands((3.5, 13.5, 23.5), 2) + corner(5)), SILVER, 0.6), (ringed(3.4, 4.8) | (ringed(6.6, 7.6)), SILVER, 0.7), (shape(polys=[STAR4(11.6, 7.4, 2.6, 0.7), STAR4(22.6, 21.8, 2.6, 0.7), STAR4(22.4, 6.6, 1.7, 0.6), STAR4(11.4, 22.4, 1.7, 0.6)], need=0.32), night, 2.2),
                      (shape(polys=[[(24, 12), (29, 12.4), (31, 14.5), (29, 16.6), (24, 17)]]), SILVER, 0.6)],
        'eternal': [(shape(polys=bands((3, 13, 23), 3) + corner(7) + [[(23.5, 11), (31, 11), (31, 18), (23.5, 18)]]), GOLD, 0.6), (shape(polys=[[(cx + s * 4, cy - 2), (cx + s * 8.6, cy - 9.5), (cx + s * 7.6, cy - 4), (cx + s * 9.2, cy - 2), (cx + s * 7, cy + 0.4), (cx + s * 7.6, cy + 4), (cx + s * 4, cy + 2.6)] for s in (-1, 1)]), GOLD, 1.2),
                    (ringed(3.4, 5.2), GOLD, 1), (shape(polys=[STAR4(cx, 5, 2.2, 0.7), STAR4(cx, 24.4, 2.2, 0.7)], need=0.35), ARCANE, 2.2)]}
    yy, xx = np.mgrid[0:32, 0:32]
    for name, trim in looks.items():
        whole = paint([(back, grey, -1.2), (page, PAGE, 1), (front, grey), (spine, grey, -0.7)] + trim, 11)
        for y in range(28, 30): whole[y, 9:27:2, :3] = PAGE[2]
        covered = np.zeros((32, 32), bool); covered[page & ~front & ~spine] = True
        for t_ in trim: covered |= t_[0]
        # the metal throws a little shadow on the leather
        shade = ndi.binary_dilation(np.any([t_[0] for t_ in trim], axis=0)) & ~covered & front; whole[shade, :3] *= 0.8
        cover = whole.copy(); cover[covered] = 0; over = whole.copy(); over[~covered] = 0
        r = {'leather': 2.6}.get(name, 3.3); jewel = shape(dots=[(cx, cy, r)])
        img = paint([(jewel, stone, 0.8)], 3, False); img[..., :3][jewel & (np.hypot(xx + 0.5 - cx + 1.2, yy + 0.5 - cy + 1.2) < 1.1)] = 255; cover[jewel] = 0; over[jewel] = 0
        save(cover, f'item/{name}_codex_cover.png'); save(img, f'item/{name}_codex_gem.png')
        frames = 16 if name in ('celestial', 'eternal', 'dragonsteel') else 1; sheet = []
        for f in range(frames):
            o = over.copy(); solid = o[..., 3] > 0
            if frames > 1:
                line = np.abs((xx + yy) / 62 - (f / frames * 1.8 - 0.4)) < 0.045; o[solid & line, :3] += (255 - o[solid & line, :3]) * 0.6
                if name != 'celestial': pass
                else:
                    for k, (x, y) in enumerate(((13, 11), (21, 10), (24, 16), (10, 17), (20, 24), (14, 4))):
                        if (f + k * 3) % 16 < 6 and not solid[y, x]: o[y, x] = (*night[5 if (f + k * 3) % 16 in (2, 3) else 4], 255)
            sheet.append(o)
        save(np.concatenate(sheet), f'item/{name}_codex_trim.png', frames, 2)


def table():
    """textures of the block, 32x32, and the picture behind its menu"""
    dusk = ramp('0e0a18 1e1630 34264e 4c3a6c 6a5490 9078b4'); velvet = ramp('200630 3a0e54 581c7c 7a30a4 a054cc cc90ec')
    wood = np.zeros((32, 32, 4)); wood[..., 3] = 255; g = noise(3, 32, 32, 1.1); long_ = ndi.gaussian_filter(np.random.default_rng(5).random((32, 32)), (0.5, 5), mode='wrap'); long_ = (long_ - long_.min()) / np.ptp(long_)
    for y in range(32):
        for x in range(32):
            edge = min(y % 16, 15 - y % 16); wood[y, x, :3] = dusk[int(np.clip(1.1 + long_[y, x] * 2.8 + (g[y, x] - 0.5) - (edge == 0) * 1.6 + (y % 16 == 1) * 0.7, 0, 5))]
    save(wood, 'block/sorcery_table_wood.png')
    side = wood.copy()
    for y in range(32):         # carved frame with a rune in the middle, inlaid with gold
        for x in range(32):
            e = min(x, y, 31 - x, 31 - y)
            if e in (0, 1): side[y, x, :3] = dusk[4 if x + y < 31 else 1]
            elif e == 3: side[y, x, :3] = GOLD[3 if x + y < 31 else 2]
            elif e == 4: side[y, x, :3] = dusk[0]
    mark = shape(**emblem('arcane', 16, 16, 7.5), need=0.42); ring_ = shape(dots=[(16, 16, 10.4)]) & ~shape(dots=[(16, 16, 9.2)]); side[ring_, :3] = GOLD[3]; side[mark, :3] = ARCANE[3]; side[mark & ~ndi.binary_dilation(~mark), :3] = ARCANE[5]
    save(side, 'block/sorcery_table_side.png')
    top = np.zeros((32, 32, 4)); top[..., 3] = 255; g = noise(8, 32, 32, 1.4)
    for y in range(32):
        for x in range(32):
            e = min(x, y, 31 - x, 31 - y); c = velvet[int(np.clip(1.4 + g[y, x] * 2, 0, 5))]
            if e == 0: c = dusk[3]
            elif e == 1: c = GOLD[4 if (x + y) % 3 else 2]
            elif e == 3: c = GOLD[3 if (x + y) % 2 else 1]
            top[y, x, :3] = c
    s = np.asarray(Image.fromarray(np.clip(sigil('arcane'), 0, 255).astype(np.uint8), 'RGBA').resize((22, 22), Image.LANCZOS), float)[..., 3] / 255; top[5:27, 5:27, :3] += (GOLD[4] - top[5:27, 5:27, :3]) * np.clip(s * 1.3, 0, 1)[..., None]
    save(top, 'block/sorcery_table_top.png')
    cloth = np.zeros((32, 32, 4))
    for x in range(32):         # hangs in points with a tassel each
        low = 20 - abs(x % 8 - 3.5) * 2.4
        for y in range(int(low)):
            cloth[y, x] = (*velvet[int(np.clip(2.6 + math.sin(x * 1.57) * 1.1 - y * 0.05, 0, 5))], 255)
            if y > low - 2.6: cloth[y, x, :3] = GOLD[4 if x % 2 else 2]
        if x % 8 in (3, 4): cloth[int(low):int(low) + 4, x] = (*GOLD[3 if x % 8 == 3 else 2], 255)
    save(cloth, 'block/sorcery_table_cloth.png')
    # little things on the table, in patches of 8x8: wax, flame, gold, crystal / glass, ink, paper, leather
    parts = np.zeros((32, 32, 4)); wax = ramp('8c7c60 b8a884 dccfae f0e8d0 fcf8ea ffffff')
    for k, c in enumerate((wax, FIRE, GOLD, ARCANE, ramp('1a2040 34406c 5c6c9c 8c9cc4 c0cce4 ffffff'), ramp('0a0410 1a0a28 300f48 5c1c80 a038c8 f080e8'), PAGE, LEATHER, velvet, AQUA, VERDE, BONE, FIRE, ICE, BOLT, STEEL)):
        g = noise(k + 60, 8, 8, 0.7); y0, x0 = k // 4 * 8, k % 4 * 8
        for y in range(8):
            for x in range(8): parts[y0 + y, x0 + x] = (*c[int(np.clip(4.6 - y * 0.32 + (g[y, x] - 0.5) * 1.6 if k != 1 else 5 - y * 0.35, 1, 5))], 255)
    for y in range(16, 32):     # backs of books: two golden lines
        if y % 8 in (1, 6):
            for x in range(32): parts[y, x, :3] = GOLD[3 if x % 2 else 4]
    save(parts, 'block/sorcery_table_parts.png')
    menu(wood, velvet, dusk)


def menu(wood, velvet, dusk):
    W, H = 230, 238; out = np.zeros((256, 256, 4)); tile = np.tile(wood, (8, 8, 1))
    out[:H, :W] = tile[:H, :W]; out[:H, :W, :3] *= 0.8
    yy, xx = np.mgrid[0:H, 0:W]; e = np.minimum(np.minimum(xx, W - 1 - xx), np.minimum(yy, H - 1 - yy)); lit = xx / W + yy / H < 1
    for k, a, b in ((0, dusk[0], dusk[0]), (1, GOLD[4], GOLD[2]), (2, GOLD[3], GOLD[1]), (3, dusk[0], dusk[0])): out[:H, :W, :3][(e == k) & lit] = a; out[:H, :W, :3][(e == k) & ~lit] = b
    def rect(x, y, w, h, c, a=255): out[y:y + h, x:x + w] = (*c, a)
    def frame(x, y, w, h, light, dark):
        rect(x, y, w, 1, light); rect(x, y, 1, h, light); rect(x, y + h - 1, w, 1, dark); rect(x + w - 1, y, 1, h, dark)
    for x, y in ((4, 4), (W - 14, 4), (4, H - 14), (W - 14, H - 14)):    # golden corners
        m = shape(10, polys=[STAR4(5, 5, 5, 1.5)], need=0.4); out[y:y + 10, x:x + 10][m] = (*GOLD[4], 255)
    # cloth under the book and the title
    x0, y0, w, h = 40, 16, 182, 106; g = noise(4, h, w, 2)
    for j in range(h):
        for i in range(w):
            q = min(i, j, w - 1 - i, h - 1 - j); out[y0 + j, x0 + i, :3] = GOLD[3 if (i + j) % 3 else 1] if q == 1 else velvet[0] if q == 0 else velvet[int(np.clip(1.0 + g[j, i] * 1.6, 0, 5))]
    # the open book
    bx, by, bw, bh = 44, 20, 174, 98; rect(bx, by, bw, bh, (0, 0, 0), 0); g = noise(12, bh, bw, 1.1)
    mid = 130
    for j in range(bh):
        for i in range(bw):
            x = bx + i; q = min(i, j, bw - 1 - i, bh - 1 - j); d = abs(x - mid)
            if q < 2: c = LEATHER[1 if q == 0 else 3]
            else:
                c = PAGE[4] * (1 - 0.35 * math.exp(-d / 5)) - (g[j, i] - 0.5) * 22 - (14 if q < 4 else 0) - (10 if bh - j < 7 and j % 2 else 0)
                if d < 1: c = PAGE[0]
            out[by + j, x] = (*np.clip(c, 0, 255), 255)
    # the right page ends where the cells do
    for x, y in ((47, 23), (209, 23), (47, 108), (209, 108)):
        m = shape(8, polys=[STAR4(4, 4, 4, 1.2)], need=0.4); out[y:y + 8, x:x + 8][m] = (*PAGE[1], 255)
    s = np.asarray(Image.fromarray(np.clip(sigil('arcane'), 0, 255).astype(np.uint8), 'RGBA').resize((62, 62), Image.LANCZOS), float)[..., 3] / 255
    for cx in (87, 174):
        y1, x1 = 24 + 46 - 31, cx - 31; out[y1:y1 + 62, x1:x1 + 62, :3] += (PAGE[2] - out[y1:y1 + 62, x1:x1 + 62, :3]) * (s * 0.55)[..., None]
    # slots
    def slot(x, y, c=GOLD): rect(x - 1, y - 1, 18, 18, (16, 10, 26)); frame(x - 1, y - 1, 18, 18, (6, 4, 12), (70, 54, 96)); frame(x - 2, y - 2, 20, 20, c[2], c[4])
    hints = [(16, 22, 'item/leather_codex_cover.png'), (16, 49, 'item/scroll_0.png'), (16, 72, 'item/scroll_0.png'), (16, 99, 'item/arcane_ink.png')]
    for x, y, p in hints:
        slot(x, y); im = np.asarray(Image.open(OUT / p).convert('RGBA').crop((0, 0, 32, 32)).resize((16, 16), Image.LANCZOS), float); a = im[..., 3:] / 255 * 0.28; out[y:y + 16, x:x + 16, :3] = out[y:y + 16, x:x + 16, :3] * (1 - a) + im[..., :3].mean(-1, keepdims=True) * a
    for j in range(3): rect(23, 67 + j, 2, 1, GOLD[4])           # the two scrolls go together
    for r_ in range(3):
        for c_ in range(9): slot2(rect, frame, 35 + c_ * 18, 154 + r_ * 18)
    for c_ in range(9): slot2(rect, frame, 35 + c_ * 18, 212)
    frame(33, 152, 164, 56, GOLD[1], GOLD[3]); frame(33, 210, 164, 20, GOLD[1], GOLD[3])
    save(out, 'gui/sorcery_table.png')


def slot2(rect, frame, x, y): rect(x - 1, y - 1, 18, 18, (30, 22, 46)); frame(x - 1, y - 1, 18, 18, (8, 6, 16), (84, 66, 114))


def greater_icons():
    fern = lambda x0, y0, x1, y1, w: [(x0 + (x1 - x0) * t + (y1 - y0) / math.hypot(x1 - x0, y1 - y0) * w * s * math.sin(math.pi * t ** 0.75), y0 + (y1 - y0) * t - (x1 - x0) / math.hypot(x1 - x0, y1 - y0) * w * s * math.sin(math.pi * t ** 0.75)) for s, ts in ((1, np.linspace(0, 1, 14)), (-1, np.linspace(1, 0, 14))) for t in ts]
    rays = lambda n, L, w, turn, cx=16, cy=16, L0=1: [fern(cx + math.cos(turn + i * TAU / n) * L0, cy + math.sin(turn + i * TAU / n) * L0, cx + math.cos(turn + i * TAU / n) * L, cy + math.sin(turn + i * TAU / n) * L, w) for i in range(n)]
    moon = lambda cx, cy, R1, turn, k=1.35, w=0.5: [(cx + R1 * math.cos(turn + a), cy + R1 * math.sin(turn + a)) for a in np.linspace(-k, k, 20)] + [(cx + (R1 - R1 * w * math.cos(a / k * math.pi / 2)) * math.cos(turn + a), cy + (R1 - R1 * w * math.cos(a / k * math.pi / 2)) * math.sin(turn + a)) for a in np.linspace(k, -k, 20)]
    flame = lambda cx, cy, s: [(cx, cy - 1.5 * s), (cx + .45 * s, cy - .6 * s), (cx + .85 * s, cy - .8 * s), (cx + .9 * s, cy + .3 * s), (cx + .45 * s, cy + s), (cx - .45 * s, cy + s), (cx - .9 * s, cy + .3 * s), (cx - .65 * s, cy - .4 * s), (cx - .3 * s, cy - .2 * s)]
    cry = lambda x0, y0, x1, y1, w: (lambda nx, ny: [(x0 + nx * w * .6, y0 + ny * w * .6), (x0 * .35 + x1 * .65 + nx * w, y0 * .35 + y1 * .65 + ny * w), (x1, y1), (x0 * .35 + x1 * .65 - nx * w, y0 * .35 + y1 * .65 - ny * w), (x0 - nx * w * .6, y0 - ny * w * .6)])(-(y1 - y0) / math.hypot(x1 - x0, y1 - y0), (x1 - x0) / math.hypot(x1 - x0, y1 - y0))
    swirl = lambda cx, cy, r0, r1, a0, turns, sq=1: [(cx + (r0 + (r1 - r0) * t) * math.cos(a0 + t * turns), cy + (r0 + (r1 - r0) * t) * math.sin(a0 + t * turns) * sq) for t in np.linspace(0, 1, 50)]
    circle = lambda cx, cy, r, sq=1: swirl(cx, cy, r, r, 0, TAU, sq)
    drop = lambda x, y, s: [(x, y - 1.6 * s), (x + .8 * s, y), (x + .6 * s, y + .8 * s), (x, y + s), (x - .6 * s, y + .8 * s), (x - .8 * s, y)]
    man = lambda s=1, y=0: dict(dots=[(16, 9.5 + y, 3.6 * s)], polys=[[(16 - 6 * s, 28 + y), (16 - 5 * s, 15 + y), (16 + 5 * s, 15 + y), (16 + 6 * s, 28 + y)]])
    shield = lambda k=1: [(16, 16 - 13 * k), (16 + 11 * k, 16 - 9 * k), (16 + 10 * k, 16 + 3 * k), (16, 16 + 13 * k), (16 - 10 * k, 16 + 3 * k), (16 - 11 * k, 16 - 9 * k)]
    cloud = lambda y=0: [(8, 10 + y, 5), (15, 7.5 + y, 6), (23, 10 + y, 5.2)]
    bolt = lambda x, y, s: [(x + 2 * s, y), (x - 4 * s, y + 7 * s), (x - .5 * s, y + 7 * s), (x - 3 * s, y + 13 * s), (x + 4 * s, y + 4.6 * s), (x + .8 * s, y + 4.6 * s)]
    sword = lambda cx, cy, a, L: [[(cx + math.cos(a) * u * L - math.sin(a) * v, cy + math.sin(a) * u * L + math.cos(a) * v) for u, v in ((-0.4, 2), (0.7, 2), (1.05, 0), (0.7, -2), (-0.4, -2))], [(cx + math.cos(a) * u * L - math.sin(a) * v, cy + math.sin(a) * u * L + math.cos(a) * v) for u, v in ((-0.52, 4.2), (-0.34, 4.2), (-0.34, -4.2), (-0.52, -4.2))], [(cx + math.cos(a) * u * L - math.sin(a) * v, cy + math.sin(a) * u * L + math.cos(a) * v) for u, v in ((-0.9, 1), (-0.5, 1), (-0.5, -1), (-0.9, -1))]]
    cross = lambda x, y, s, w: [[(x - w, y - s), (x + w, y - s), (x + w, y - w), (x + s, y - w), (x + s, y + w), (x + w, y + w), (x + w, y + s), (x - w, y + s), (x - w, y + w), (x - s, y + w), (x - s, y - w), (x - w, y - w)]]
    cap = lambda x, y, s: [(x - 6 * s, y), (x - 5 * s, y - 3.6 * s), (x, y - 6 * s), (x + 5 * s, y - 3.6 * s), (x + 6 * s, y)]
    art = {
        'fire_wheel': ('fire', [dict(polys=[flame(16 + 11.5 * math.cos(a), 16 + 11.5 * math.sin(a), 3.4) for a in np.arange(8) * TAU / 8]), dict(lines=[(circle(16, 16, 9), 3.4)]), dict(lines=[([(16 - 8 * math.cos(a), 16 - 8 * math.sin(a)), (16 + 8 * math.cos(a), 16 + 8 * math.sin(a))], 1.8) for a in (0, TAU / 6, TAU / 3)], dots=[(16, 16, 2.8)])]),
        'flame_pillars': ('fire', [dict(lines=[(circle(16, 27, 13, 0.28), 1.6)]), dict(polys=[[(4, 27), (3.6, 12), (6.5, 6), (9.4, 12), (9, 27)], [(23, 27), (22.6, 12), (25.5, 6), (28.4, 12), (28, 27)]]), dict(polys=[[(12, 29), (11, 11), (13, 7), (16, 1), (19, 7), (21, 11), (20, 29)]]), dict(polys=[[(14.4, 28), (14, 14), (16, 8), (18, 14), (17.6, 28)]])]),
        'magma_armor': ('fire', [dict(polys=[shield()], ramp=CHAR), dict(lines=[([(8, 9), (13, 12), (12, 18), (17, 21), (16, 27)], 1.5), ([(24, 9), (19, 12), (21, 17), (17, 21)], 1.5), ([(13, 12), (19, 12)], 1.3)]), dict(polys=[flame(16, 15, 4)])]),
        'solar_beam': ('fire', [dict(polys=rays(10, 12, 1.8, 0.2, 9, 9, 5)), dict(polys=[[(9, 5), (13, 9), (31, 25), (31, 31), (25, 31), (5, 13)]]), dict(polys=[[(9, 8), (31, 27.6), (31, 31), (27.6, 31), (8, 9)]]), dict(dots=[(9, 9, 5)])]),
        'glacial_spear': ('ice', [dict(polys=[cry(14, 18, 7, 8, 1.8), cry(14, 18, 24, 25, 1.8), cry(10, 22, 3, 17, 1.5), cry(10, 22, 15, 29, 1.5)]), dict(lines=[([(3, 29), (18, 14)], 2.4)]), dict(polys=[cry(15, 17, 30, 2, 3.8)])]),
        'frost_nova': ('ice', [dict(lines=[(circle(16, 16, 14), 1.4), (circle(16, 16, 9.4), 1.2)]), dict(polys=[cry(16 + 4 * math.cos(a), 16 + 4 * math.sin(a), 16 + 14.5 * math.cos(a), 16 + 14.5 * math.sin(a), 2.2) for a in np.arange(8) * TAU / 8]), dict(dots=[(16, 16, 4)])]),
        'winter_mantle': ('ice', [dict(polys=[shield()]), dict(lines=[([(16 - math.cos(a) * 8, 15 - math.sin(a) * 8), (16 + math.cos(a) * 8, 15 + math.sin(a) * 8)], 1.7) for a in (math.pi / 2, math.pi / 6, -math.pi / 6)] + [([(16 + math.cos(a + s * 0.28) * 7.6, 15 + math.sin(a + s * 0.28) * 7.6), (16 + math.cos(a) * 4.8, 15 + math.sin(a) * 4.8)], 1.2) for a in np.arange(6) * TAU / 6 + math.pi / 6 for s in (-1, 1)])]),
        'absolute_zero': ('ice', [dict(polys=[cry(16, 16, 16 + 15 * math.cos(a), 16 + 15 * math.sin(a), 2.6) for a in np.arange(12) * TAU / 12]), dict(dots=[(16, 16, 9.4)]), dict(lines=[(swirl(16, 16, 5.6, 5.6, 0, TAU, 1.15), 2.6)], ramp=ramp('ffffff ffffff ffffff ffffff ffffff ffffff')), dict(polys=[cry(11, 22, 21, 9, 1)])]),
        'thunder_clap': ('lightning', [dict(lines=[(swirl(16, 16, r, r, a - 0.8, 1.6), 1.8) for r in (10, 14) for a in (0, math.pi)]), dict(polys=[[(9, 9), (14, 6), (15.4, 13), (15.4, 22), (11, 24), (8, 19)], [(23, 9), (18, 6), (16.6, 13), (16.6, 22), (21, 24), (24, 19)]]), dict(polys=[bolt(16, 1, 1), bolt(16, 22, 0.7)])]),
        'storm_cloud': ('lightning', [dict(dots=cloud(), polys=[[(4, 10), (28, 10), (27, 15), (5, 15)]], ramp=STEEL), dict(polys=[bolt(9, 14, 0.9), bolt(23, 14, 0.9)]), dict(polys=[bolt(16, 12, 1.4)])]),
        'static_field': ('lightning', [man(), dict(lines=[([(16 + (12 + 1.7 * (-1) ** k) * math.cos(a0 + k * 0.18), 16 + (12 + 1.7 * (-1) ** k) * math.sin(a0 + k * 0.18)) for k in range(10)], 1.5) for a0 in (0.1, 2.2, 4.3)]), dict(dots=[(16 + 13 * math.cos(a), 16 + 13 * math.sin(a), 1.9) for a in (1.95, 4.05, 6.15)])]),
        'ion_beam': ('lightning', [dict(lines=[(circle(7, 25, 6), 1.5), (circle(15, 17, 5), 1.4), (circle(22, 10, 4), 1.3)]), dict(polys=[[(3, 24), (27, 0), (32, 0), (32, 5), (8, 29)]]), dict(polys=[[(5, 25.6), (30, 0.6), (31.4, 2), (6.4, 27)]]), dict(dots=[(6, 26, 4.4)])]),
        'healing_rain': ('water', [dict(dots=cloud(), polys=[[(4, 10), (28, 10), (27, 15), (5, 15)]], ramp=CLOUD), dict(polys=[drop(6, 22, 2.2), drop(26, 22, 2.2), drop(10, 28.4, 1.8), drop(22, 28.4, 1.8)]), dict(polys=cross(16, 22.5, 5.4, 1.8), ramp=VERDE)]),
        'geyser': ('water', [dict(lines=[(circle(16, 27, 12, 0.3), 1.8)]), dict(polys=[[(11, 28), (13, 14), (9, 9), (4, 12), (5, 6), (11, 5), (16, 1), (21, 5), (27, 6), (28, 12), (23, 9), (19, 14), (21, 28)]]), dict(lines=[([(14, 26), (15.2, 13), (12, 7)], 1.4), ([(18, 26), (17, 13), (20, 7)], 1.4)], dots=[(4, 18, 1.5), (28, 18, 1.5), (7, 22, 1.1), (25, 22, 1.1)])]),
        'mist_form': ('water', [dict(lines=[([(1, y + 1.5 * math.sin(0)), (8, y + 2), (16, y - 1), (24, y + 2), (31, y)], 2.2) for y in (24, 29)] + [([(1, 9), (7, 11), (12, 8)], 2), ([(20, 8), (26, 11), (31, 8)], 2)], ramp=CLOUD), man(0.95), dict(lines=[([(4, 19), (11, 17), (18, 20), (28, 17)], 2), ([(8, 24.4), (16, 22.6), (25, 25)], 1.8)], ramp=CLOUD), dict(dots=[(14.4, 9.4, 0.9), (17.6, 9.4, 0.9)])]),
        'abyssal_tentacles': ('water', [dict(lines=[(circle(16, 27, 14, 0.3), 1.8)]), dict(lines=[([(8, 28), (4, 20), (7, 13), (3, 7), (6, 3)], 3.6), ([(24, 28), (28, 20), (25, 13), (29, 7), (25, 3)], 3.6)], ramp=ramp('0a0828 1c1c5c 34389c 5c68cc 94a4ec dce4ff')), dict(lines=[([(16, 30), (13, 22), (19, 15), (14, 8), (17, 3), (21, 5)], 4.6)], ramp=ramp('0a0828 1c1c5c 34389c 5c68cc 94a4ec dce4ff')), dict(dots=[(14.6, 24, 1), (15.8, 19.6, 1), (17.6, 15.6, 1), (15.8, 11.4, 0.9)])]),
        'healing_sap': ('plant', [dict(polys=[fern(16, 30, 4, 14, 3.4), fern(16, 30, 28, 14, 3.4)]), dict(polys=[drop(16, 15, 8)], ramp=GOLD), dict(polys=cross(16, 15.6, 4.4, 1.5), ramp=ramp('ffffff ffffff ffffff ffffff ffffff ffffff'))]),
        'spore_cloud': ('plant', [dict(polys=[[(13.5, 29), (14.4, 17), (17.6, 17), (18.5, 29)], [(5, 30), (6, 24), (8, 24), (9, 30)], [(23, 30), (24, 23), (26, 23), (27, 30)]], ramp=BONE), dict(polys=[cap(16, 19, 1.5), cap(7, 25, 0.8), cap(25, 24, 0.9)], ramp=ramp('2c0c40 541c74 8438a8 b468d4 dca4f0 fce8ff')), dict(dots=[(12, 14.4, 1.5), (19, 13, 1.7), (16, 17, 1.1), (5, 8, 1.3), (27, 7, 1.6), (10, 4, 1), (22, 3, 1), (29, 14, 1)])]),
        'thorn_armor': ('plant', [dict(polys=[shield()], ramp=WOOD), dict(lines=[(swirl(16, 16, 7.6, 7.6, 0, TAU, 1.1), 2.4)]), dict(polys=[cry(16 + 7 * math.cos(a), 16 + 7.8 * math.sin(a), 16 + 14.4 * math.cos(a + .2), 16 + 14.6 * math.sin(a + .2), 1.7) for a in np.arange(8) * TAU / 8]), dict(polys=rays(5, 5.4, 1.9, -1.57), ramp=BLOSSOM)]),
        'petal_dance': ('plant', [dict(lines=[(swirl(16, 16, 14, 5, a, 3.4), 1.5) for a in (0, TAU / 3, 2 * TAU / 3)]), dict(polys=[fern(16 + 11 * math.cos(a) - 4 * math.sin(a), 16 + 11 * math.sin(a) + 4 * math.cos(a), 16 + 11 * math.cos(a) + 4 * math.sin(a), 16 + 11 * math.sin(a) - 4 * math.cos(a), 2.6) for a in np.arange(6) * TAU / 6], ramp=BLOSSOM), dict(polys=rays(5, 6.4, 2.2, 0.4), ramp=BLOSSOM), dict(dots=[(16, 16, 1.7)], ramp=GOLD)]),
        'seismic_rift': ('earth', [dict(polys=[[(1, 20), (9, 15), (8, 22), (3, 29)], [(31, 20), (23, 15), (24, 22), (29, 29)], [(4, 10), (12, 8), (10, 14), (4, 16)], [(28, 10), (20, 8), (22, 14), (28, 16)]]), dict(polys=[[(17, 1), (13, 8), (17, 12), (11, 19), (15, 23), (10, 31), (21, 31), (18, 24), (22, 18), (17.6, 12.6), (20, 7)]], ramp=FIRE), dict(lines=[([(17, 4), (15.5, 8.4), (18, 12.4), (14.5, 18.6), (17, 23.4), (15.6, 30)], 1.5)], ramp=FIRE)]),
        'crystal_rain': ('earth', [dict(lines=[([(x, 1), (x - 4, 11)], 1.2) for x in (13, 21, 30)]), dict(polys=[cry(13, 5, 8, 18, 2.4), cry(28, 6, 24, 17, 2.4)], ramp=QUARTZ), dict(polys=[cry(21, 11, 15, 28, 3.6)], ramp=QUARTZ), dict(polys=[[(3, 31), (9, 25), (13, 29), (19, 28), (25, 25), (29, 31)]])]),
        'sandstorm': ('earth', [dict(lines=[(swirl(16, 6 + i * 5.4, 13.6 - i * 2.2, 13.6 - i * 2.2, 0.6 + i, 5.6, 0.32), 2.4) for i in range(5)], ramp=ramp('4c3418 7c5828 b08440 d8b068 f4d89c fff4d4')), dict(dots=[(4, 14, 1.4), (28, 17, 1.6), (7, 25, 1.2), (25, 27, 1.3), (29, 5, 1)])]),
        'diamond_skin': ('earth', [dict(polys=[shield()]), dict(polys=[[(9, 9), (23, 9), (27, 14), (16, 27), (5, 14)]], ramp=ramp('083c44 107080 28acb8 60dcdc b0f8f4 ffffff')), dict(polys=[[(12, 9), (20, 9), (16, 14)], [(5.6, 14), (11.4, 14), (15, 24)]], ramp=ramp('083c44 107080 28acb8 60dcdc b0f8f4 ffffff'))]),
        'air_slash': ('wind', [dict(polys=[moon(3, 26, 15, -0.75)]), dict(polys=[moon(5, 25, 23, -0.75, 1.2, 0.34)]), dict(lines=[([(2, 30), (9, 24)], 1.4), ([(13, 30), (18, 26)], 1.3), ([(2, 19), (6, 14)], 1.3)])]),
        'gale': ('wind', [dict(lines=[([(1, 9), (18, 9)] + swirl(18, 6, 3, 2, 1.57, -4), 2.2), ([(1, 24), (17, 24)] + swirl(17, 27, 3, 2, -1.57, 4), 2.2)]), dict(lines=[([(1, 16.5), (24, 16.5)] + swirl(24, 11.8, 4.7, 2.4, 1.57, -4.4), 3)]), dict(lines=[([(4, 12.8), (13, 12.8)], 1.3), ([(6, 20.4), (15, 20.4)], 1.3)])]),
        'tornado': ('wind', [dict(polys=[[(3, 4), (29, 4), (21, 17), (18, 30), (14, 30), (12, 18)]]), dict(lines=[(swirl(16 + (i % 2) * 1.4 - 0.7, 5 + i * 5.2, 14 - i * 2.8, 14 - i * 2.8, 0.2 + i, 5.8, 0.24), 1.9) for i in range(5)]), dict(dots=[(4, 20, 1.4), (27, 22, 1.6), (6, 27, 1.1)], ramp=ROCKS)]),
        'storm_wings': ('wind', [dict(polys=[fern(16 + s * 1.5, 19, 16 + s * (14.6 - i * 1.2), 3 + i * 5, 2.7) for s in (-1, 1) for i in range(5)], ramp=CLOUD), dict(lines=[([(16 + s * 1.6, 20), (16 + s * 7, 8), (16 + s * 14, 3)], 2) for s in (-1, 1)]), dict(polys=[cry(16, 27, 16, 8, 2)], ramp=GOLD)]),
        'arcane_bolts': ('arcane', [dict(lines=[([(2, 27), (9, 22), (12, 12)], 1.5), ([(5, 31), (15, 26), (20, 20)], 1.5), ([(1, 20), (5, 12), (6, 7)], 1.4)]), dict(polys=[STAR4(24, 14, 7.4, 2), STAR4(14, 6, 5.4, 1.6), STAR4(26, 27, 4.4, 1.4)]), dict(polys=[STAR4(24, 14, 4, 1.4), STAR4(14, 6, 2.6, 1)])]),
        'blink': ('arcane', [dict(lines=[(circle(9, 18, 7, 1.6), 2.4)]), dict(lines=[(circle(24, 14, 6.4, 1.7), 2.6)]), dict(polys=[[(9, 14), (18, 14), (18, 10), (26, 16.5), (18, 23), (18, 19), (9, 19)]])]),
        'healing_light': ('arcane', [dict(polys=rays(12, 15.5, 1.5, 0.13, L0=7)), dict(dots=[(16, 16, 9.4)], ramp=GOLD), dict(polys=cross(16, 16, 7.4, 2.4), ramp=ramp('ffffff ffffff ffffff ffffff ffffff ffffff'))]),
        'spectral_swords': ('arcane', [dict(lines=[(circle(16, 19, 13, 0.4), 1.4)]), dict(polys=sword(6.5, 15, math.pi / 2 + 0.2, 11) + sword(25.5, 15, math.pi / 2 - 0.2, 11)), dict(polys=sword(16, 15, math.pi / 2, 14.5))]),
        'arcane_shield': ('arcane', [dict(polys=[[(16 + 14.5 * math.cos(a), 16 + 14.5 * math.sin(a)) for a in np.arange(6) * TAU / 6 + TAU / 12]]), dict(polys=[[(16 + 11.5 * math.cos(a), 16 + 11.5 * math.sin(a)) for a in np.arange(6) * TAU / 6 + TAU / 12]], ramp=ramp('1a0430 2c0850 48107c 6c20a4 9c48cc d090f0')), dict(polys=[STAR4(16, 16, 8.4, 2.4)])]),
        'time_slip': ('arcane', [dict(dots=[(16, 16, 14.4)], ramp=GOLD), dict(dots=[(16, 16, 12)], ramp=ramp('1a0430 2c0850 48107c 6c20a4 9c48cc d090f0')), dict(lines=[([(16 + 9 * math.cos(a), 16 + 9 * math.sin(a)), (16 + 11.4 * math.cos(a), 16 + 11.4 * math.sin(a))], 1.3) for a in np.arange(12) * TAU / 12] + [([(16, 16), (16, 7.6)], 1.8), ([(16, 16), (22, 19.6)], 1.8)], ramp=GOLD), dict(lines=[(swirl(16, 16, 5, 13, 1.2, 5.2), 1.2)])]),
        'black_hole': ('arcane', [dict(lines=[(swirl(16, 16, 15.4, 6, a, 4), 2) for a in (0, TAU / 3, 2 * TAU / 3)]), dict(polys=[[(1, 20), (10, 13), (22, 10), (31, 11), (24, 18), (11, 22)]]), dict(dots=[(16, 16, 6.6)], ramp=ramp('000000 060008 0c0012 14001c 200430 300848')), dict(lines=[([(3, 20), (10, 20.4), (20, 18), (29, 12)], 1.8)])]),
        'dragon_spirit': ('arcane', [dict(polys=[[(12, 16), (1, 13), (3, 6), (0, 1), (9, 3), (17, 9)], [(18, 16), (30, 22), (26, 25), (25, 31), (18, 26), (13, 20)]]), dict(polys=[[(4, 31), (8, 21), (13, 14), (20, 9), (22, 13), (17, 18), (12, 24)]]), dict(polys=[[(17, 4), (24, 1), (22, 5), (30, 9), (31, 12), (25, 12), (28, 15), (21, 15.6), (16, 12)]]), dict(dots=[(23.4, 8.4, 1.1)], ramp=ramp('ffffff ffffff ffffff ffffff ffffff ffffff'))]),
    }
    for name, (school, layers) in art.items(): icon(name, school, layers)


def run():
    scrolls(); gems(); ink(); codices(); table(); greater_icons()
