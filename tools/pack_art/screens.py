"""The insides of the packs, one picture for each. The slots are where dragonpacks.menu.PackMenu puts them."""
import math
import numpy as np
from PIL import Image
from scipy import ndimage as nd
import sculpts
from shapes import *
from sculpts import ELEMENTS, FOREST, NIGHT, DSTEEL, GILD, VIOLET, WICKER, OAK, HIDE, TAN, CANVAS, IRONS, BRASS, CRYSTAL, RUNE, GUMS, TOOTH, DARK

LEFT, TOP, POCKET_X, POCKET_Y, POCKET, W = 44, 24, 9, 30, 26, 220
GREY = ramp('343434', '686868', '9c9c9c', 'cccccc', 'ffffff', n=9)
#: rows, upgrades
SIZES = dict(satchel=(2, 1), adventurer_pack=(3, 2), explorer_pack=(4, 3), **{'dragon_pack_' + e: (5, 3) for e in ELEMENTS}, titan_pack=(6, 4), mimic_pack=(4, 2), dwarven_pack=(5, 3), herbalist_basket=(3, 2), quiver_pack=(4, 2), alchemist_rack=(4, 2), void_pack=(6, 3))


class Screen:
    def __init__(self, rows, pockets):
        self.rows, self.pockets, self.h = rows, pockets, TOP + rows * 18 + 14 + 86
        self.y, self.x = np.mgrid[0:self.h, 0:W]
        self.rgb, self.a, self.over, self.oa = np.zeros((self.h, W, 3)), np.zeros((self.h, W), bool), np.zeros((self.h, W, 3)), np.zeros((self.h, W), bool)
        r = np.random.default_rng(5); self.fine = r.random((self.h, W)); self.soft = nd.gaussian_filter(r.random((self.h, W)), 2.2); self.soft = (self.soft - self.soft.min()) / np.ptp(self.soft)

    def box(self, x0, y0, x1, y1, r=0):
        """Up to but without x1 and y1; r cuts the corners round."""
        dx = np.maximum(np.maximum(x0 + r - self.x - .5, self.x + .5 - x1 + r), 0); dy = np.maximum(np.maximum(y0 + r - self.y - .5, self.y + .5 - y1 + r), 0)
        return (self.x >= x0) & (self.x < x1) & (self.y >= y0) & (self.y < y1) & (np.hypot(dx, dy) <= max(r, .01))

    def put(self, mask, colors, v=.5, bevel=.16, line=True, dyed=False, noise=.05):
        """A piece of something with light from above and a dark line around it."""
        v = np.broadcast_to(v, mask.shape) + (self.fine - .5) * noise * 2
        if bevel:
            up, left = mask & ~np.roll(mask, 1, 0), mask & ~np.roll(mask, 1, 1); down, right = mask & ~np.roll(mask, -1, 0), mask & ~np.roll(mask, -1, 1)
            v = v + bevel * (up * 1.0 + left * .6) - bevel * (down * 1.1 + right * .7)
        c = colors[np.clip(np.round(v * (len(colors) - 1)), 0, len(colors) - 1).astype(int)]
        if line:
            rim = nd.binary_dilation(mask) & ~mask; old = rim & self.a; self.rgb[old] *= .45; self.over[old] *= .45
        if dyed: self.over[mask], self.oa[mask] = c[mask], True
        else: self.rgb[mask], self.oa[mask] = c[mask], False
        self.a |= mask

    def dots(self, points, colors, v=.8, dyed=False):
        m = np.zeros(self.a.shape, bool)
        for x, y in points:
            if 0 <= x < W and 0 <= y < self.h: m[int(y), int(x)] = True
        self.put(m, colors, v, 0, False, dyed, 0)

    def rivet(self, x, y, colors, r=2.2, dyed=False):
        d = np.hypot(self.x + .5 - x, self.y + .5 - y); self.put(d < r, colors, .5 - .12 * ((self.x - x) + (self.y - y)) / r, .1, True, dyed, 0)

    def slot(self, x, y, colors):
        """x, y: where the thing lies."""
        m = self.box(x - 1, y - 1, x + 17, y + 17); self.put(m, colors, .34, 0, False, noise=.015)
        self.put(self.box(x - 1, y - 1, x + 17, y) | self.box(x - 1, y - 1, x, y + 17), colors, .1, 0, False, noise=0); self.put(self.box(x, y + 16, x + 17, y + 17) | self.box(x + 16, y, x + 17, y + 17), colors, .62, 0, False, noise=0)

    def images(self):
        """The picture and what the dye goes on, both with an outline."""
        rim = nd.binary_dilation(self.a) & ~self.a; out = []
        for rgb, a in ((self.rgb, self.a & ~self.oa), (self.over, self.oa)):
            im = np.zeros((256, 256, 4), np.uint8); im[:self.h, :W][a, :3] = np.clip(rgb[a], 0, 255); im[:self.h, :W][a, 3] = 255; out.append(im)
        out[0][:self.h, :W][rim] = (14, 9, 12, 255); return Image.fromarray(out[0]), Image.fromarray(out[1]) if self.oa.any() else None


# ---- what they are made of: brightness for each pixel

def hide(s): return .44 + .22 * (s.soft - .5) - .1 * (s.fine > .94)
def canvas(s): return .5 + .06 * ((s.x + s.y) % 2) + .05 * (s.x % 4 == 0) - .05 * (s.y % 4 == 0) + .12 * (s.soft - .5)
def planks(s): return .5 + .1 * np.sin(s.y * .9 + 2.5 * np.sin(s.x * .045 + (s.y // 11) * 2)) - .24 * (s.y % 11 == 0) - .2 * ((s.x + (s.y // 11) * 47) % 83 == 0)
def plate(s): return .42 + .06 * np.sin(s.y * 2.1 + s.soft * 5) + .12 * (s.soft - .5)
def weave(s):
    a, b = s.x // 6, s.y // 4; o = (a + b) % 2 == 0; u, t = s.x % 6, s.y % 4; return np.where(o, .62 - .16 * (t == 3) - .1 * (t == 0) - .08 * ((u == 0) | (u == 5)), .38 - .1 * ((u == 0) | (u == 5)))
def scaled(s, w=10, h=7):
    row = s.y // h; t = (s.y % h + .5) / h; u = ((s.x + (row % 2) * w / 2) % w + .5) / w - .5; tip = 1 - 2.2 * u * u; return np.where(t < tip, .34 + .3 * t - .5 * np.abs(u) ** 1.4, .14)
def night(s): return .2 + .24 * s.soft + .7 * (s.fine > .992)


def frame(name):
    rows, pockets = SIZES[name]; s = Screen(rows, pockets); e = name[12:] if name.startswith('dragon_pack') else None; mid = TOP + rows * 18
    dye = name in ('satchel', 'adventurer_pack', 'explorer_pack')
    # material of the frame and its colours, of the lid, of the metal, of the slots
    skin = dict(satchel=(hide, TAN, hide, TAN, BRASS, ramp('2c1a10', '5a3a24', '8a6444', 'b48c64', 'e0bc90', n=9)), adventurer_pack=(canvas, CANVAS, hide, TAN, BRASS, ramp('30261a', '5e4c34', '8c7654', 'b89e74', 'e4cc9c', n=9)),
                explorer_pack=(hide, HIDE, hide, TAN, BRASS, ramp('201610', '463224', '745640', 'a07e60', 'd0ac88', n=9)), titan_pack=(plate, DSTEEL, plate, DSTEEL, GILD, ramp('10131c', '262c3c', '444e66', '6a7894', 'a4b4d0', n=9)),
                mimic_pack=(planks, OAK, plate, IRONS, IRONS, ramp('26060e', '4c101e', '782434', 'a4485a', 'dc8c94', n=9)), dwarven_pack=(plate, IRONS, plate, IRONS, GILD, ramp('181a20', '34383f', '585e68', '828a94', 'b8c0c8', n=9)),
                herbalist_basket=(weave, WICKER, hide, FOREST, BRASS, ramp('2c1e10', '58402a', '86684a', 'b09068', 'dcc09a', n=9)), quiver_pack=(hide, FOREST, hide, HIDE, SILVER, ramp('14221a', '2c4434', '4a6852', '749078', 'acc4a8', n=9)),
                alchemist_rack=(planks, OAK, planks, OAK, COPPER, ramp('1c1420', '3c2e44', '64506e', '907a98', 'c4b0cc', n=9)), void_pack=(night, NIGHT, night, NIGHT, CRYSTAL, ramp('0a0616', '201438', '3c2a60', '64508e', 'a088c8', n=9)))
    c = ELEMENTS.get(e)
    if e: k = c['scale']; skin[name] = (scaled, k, hide, c['leather'], c['metal'], np.clip(np.array([k[max(0, i - 1)] * .52 + 26 for i in range(9)]), 0, 255))
    tex, colors, lid, lids, metal, slots = skin[name]
    grey = slots.mean(-1, keepdims=True); slots = slots * .68 + grey * .32
    # pockets first: they come out from under the frame
    for i in range(pockets):
        y = POCKET_Y + i * POCKET; s.put(s.box(3, y - 5, 34, y + 21, 5), lids, lid(s) - .02, .14, dyed=False); s.dots([(5, y - 2 + 2 * k) for k in range(10)], metal, .6)
    s.put(s.box(30, 2, W, s.h, 9), colors, tex(s), .16)
    s.put(s.box(33, 5, W - 3, s.h - 3, 7) & ~s.box(34, 6, W - 4, s.h - 4, 6), colors, .78, 0, False) if name in ('satchel', 'explorer_pack', 'quiver_pack') else None
    # where the slots are it goes down
    for y0, y1 in ((TOP - 3, mid + 1), (mid + 13, s.h - 9)): s.put(s.box(LEFT - 4, y0, LEFT + 165, y1, 3), slots, .2 + .06 * (s.soft - .5), -.12)
    # the lid
    s.put(s.box(30, 0, W, 20, 8) | s.box(30, 8, W, 20), GREY if dye else lids, lid(s) + (.16 if dye else .02), .16, dyed=dye)
    if name != 'void_pack': s.put(s.box(30, 18, W, 21), metal, .55, .2, noise=.03)
    # the band between both halves
    s.put(s.box(30, mid + 1, W, mid + 13), lids, lid(s) - .06, .14, dyed=False)
    if name in ('satchel', 'adventurer_pack', 'explorer_pack', 'herbalist_basket', 'quiver_pack') or e:
        for y in (3, 16): s.dots([(x, y) for x in range(36, W - 5) if x % 5 < 3], GREY if dye else metal, .85 if dye else .68, dye)
        for y in (mid + 2, mid + 11): s.dots([(x, y) for x in range(33, W - 2) if x % 5 < 3], TAN if name != 'satchel' else HIDE, .75 if name != 'satchel' else .3)
    # belts with their buckles
    if name in ('satchel', 'adventurer_pack', 'explorer_pack', 'quiver_pack'):
        for x in (31, W - 11):
            s.put(s.box(x + 2, 21, x + 8, s.h - 6), HIDE if name != 'quiver_pack' else TAN, .42 + .1 * (s.soft - .5), .16)
            for y in range(28, s.h - 12, 9): s.dots([(x + 4, y), (x + 5, y)], DARK, .1)
            for y in (mid - 6, s.h - 22): s.put(s.box(x, y, x + 10, y + 12, 2) & ~s.box(x + 3, y + 3, x + 7, y + 9), metal, .56, .2, noise=.03); s.put(s.box(x + 4, y + 2, x + 6, y + 10), metal, .75, 0, False)
    corners = [(30, s.h - 13), (W - 13, s.h - 13)]
    if name in ('explorer_pack', 'dwarven_pack', 'titan_pack', 'mimic_pack', 'alchemist_rack', 'adventurer_pack'):
        for x, y in corners: s.put(s.box(30, 2, W, s.h, 9) & s.box(x, y, x + 13, y + 13) & ((np.abs(s.x + .5 - W / 2 - 15) + s.y) > (W - 30) / 2 + s.h - 18), metal, .5, .2, noise=.04)
    cx = (30 + W) // 2
    if e:
        # the eye watches from the band and spines go down both sides
        yy = mid + 7
        lens = np.abs(s.y + .5 - yy) < 7.5 * (1 - np.abs((s.x + .5 - cx) / 17) ** 1.7); s.put(lens, metal, .6, .2)
        lens = np.abs(s.y + .5 - yy) < 5 * (1 - np.abs((s.x + .5 - cx) / 12.5) ** 1.7); s.put(lens, c['eye'], .9 - .06 * np.abs(s.x + .5 - cx), 0, noise=.04); s.put(lens & (np.abs(s.x + .5 - cx) < 1.6), DARK, .05, 0, False)
        for sx, d in ((37, 1), (W - 7, -1)):
            for y in range(30, s.h - 12, 14):
                if abs(y - yy) < 13: continue
                t = (s.y - y) / 11.; s.put((t >= 0) & (t < 1) & (np.abs(s.x + .5 - sx) < 4.2 * np.clip(1 - t, 0, 1) ** .8), c['horn'], .75 - .45 * t, .16, noise=.03)
        for x in (36, W - 7): s.rivet(x, 9.5, metal, 3)
    elif name == 'titan_pack':
        for x in (31, W - 11):
            s.put(s.box(x, 21, x + 10, s.h - 14, 2), DSTEEL, .5 + .05 * np.sin(s.y * .8), .2)
            for y in range(26, s.h - 26, 24): s.put(s.box(x + 3, y + 4, x + 7, y + 18, 1), GREY, .8 + .14 * (np.abs(s.x + .5 - x - 5) < 1), .1, dyed=True); s.put(s.box(x - 1, y - 1, x + 11, y + 2), GILD, .55, .2)
        yy = mid + 7; d = np.hypot(s.x + .5 - cx, s.y + .5 - yy); s.put(d < 8.5, GILD, .55, .2); s.put(d < 6.4, DSTEEL, .15, 0); s.put(d < 4.4, GREY, 1 - .07 * d, 0, dyed=True)
        for k in range(8):
            x = cx - 62 + k * 7 + (68 if k > 3 else 0) + (16 if k > 3 else 0) - 0
            if k > 3: rune = [(0, 0), (0, 1), (0, 2), (0, 3), (0, 4), (0, 5), (1 + k % 2, k % 4), (2, k % 5), (1, 2 + k % 3), (3, 1 + k % 3)]; s.dots([(x + a, mid + 4 + b) for a, b in rune], GREY, .85, True)
        for x in (37, W - 7): s.rivet(x, 9.5, GILD, 3)
    elif name == 'mimic_pack':
        for x in (31, W - 10):
            s.put(s.box(x, 21, x + 9, s.h - 13), IRONS, .42 + .1 * (s.soft - .5), .2)
            for y in range(30, s.h - 16, 17): s.rivet(x + 4.5, y, IRONS, 2.4)
        # its teeth are in the band
        s.put(s.box(LEFT + 60, mid + 1, W, mid + 13), GUMS, .3, 0, False)
        for x in range(LEFT + 62, W - 14, 9): s.put((np.abs(s.x + .5 - x - 4) < 4 * (1 - (s.y - mid - 1) / 10)) & s.box(0, mid + 1, W, mid + 11), TOOTH, .7 - .03 * (s.y - mid), .16)
        for x in (cx + 14, cx + 32):
            dd = np.hypot((s.x + .5 - x) / 6.5, (s.y + .5 - 9.5) / 5.5); s.put(dd < 1.25, GUMS, .25, .1); s.put(dd < 1, AMBER, 1 - .55 * dd, 0); s.put((np.abs(s.x + .5 - x) < 1.6) & (dd < .85), DARK, .02, 0, False)
    elif name == 'dwarven_pack':
        for x in (31, W - 12):
            m = s.box(x, 21, x + 11, s.h - 13); s.put(m, IRONS, .2, .1); k = (np.abs(np.sin((s.x - x + s.y) * .285)) < .3) | (np.abs(np.sin((s.x - x - s.y) * .285)) < .3); s.put(m & k, GILD, .52, .1, noise=.04); s.put(m & (s.box(x, 0, x + 1, s.h) | s.box(x + 10, 0, x + 11, s.h)), GILD, .7, 0, False)
        yy = mid + 7; d = np.abs(s.x + .5 - cx) * .8 + np.abs(s.y + .5 - yy); s.put(d < 11, GILD, .55, .2); s.put(d < 7, RUNE, .75 - .08 * d + .3 * (s.x < cx) * (s.y < yy), 0)
        for x in (37, W - 7): s.rivet(x, 9.5, GILD, 3)
        for x in (cx + 22, cx + 34, cx + 46, cx + 58): s.dots([(x + a, mid + 4 + b) for a, b in [(0, k) for k in range(6)] + [(1, x % 4), (2, 1 + x % 4), (3, x % 3 + 2)]], RUNE, .5)
    elif name == 'herbalist_basket':
        for x, y, d in ((37, 30, 1), (W - 7, 44, -1), (36, mid + 34, 1), (W - 7, mid + 52, -1), (37, mid + 70, 1), (W - 8, mid + 22, -1)):
            for k, (dx, dy) in enumerate(((-2.5, 3), (2.5, 6), (-1, 9))): q = ((s.x + .5 - x - dx) * .8 + (s.y + .5 - y - dy) * .6 * d) / 5, ((s.y + .5 - y - dy) * .8 - (s.x + .5 - x - dx) * .6 * d) / 2.4; s.put(q[0] ** 2 + q[1] ** 2 < 1, LEAF, .5 + .1 * (k == 1), .16)
        for x, y, f in ((37, mid + 7, PINK), (W - 8, mid + 7, BLUE), (cx + 40, mid + 7, AMBER)):
            for k in range(5): a = k * 1.2566 - 1.57; s.put(np.hypot(s.x + .5 - x - 3.6 * math.cos(a), s.y + .5 - y - 3.6 * math.sin(a)) < 2.7, f, .66, .1)
            s.put(np.hypot(s.x + .5 - x, s.y + .5 - y) < 2, AMBER if f is not AMBER else HIDE, .8, 0)
    elif name == 'quiver_pack':
        for k in range(3):
            y = mid + 4 + k * 3; x0 = cx + 6 + k * 6; s.put(s.box(x0, y, x0 + 60, y + 1), WOOD, .75, 0); s.put(s.box(x0 + 50, y - 1, x0 + 60, y + 2), (RED, WHITE, AMBER)[k], .6, .1); s.dots([(x0 - 1, y), (x0 - 2, y), (x0, y - 1), (x0, y + 1)], SILVER, .85)
    elif name == 'alchemist_rack':
        for x in (31, W - 11):
            s.put(s.box(x, 21, x + 10, s.h - 13), OAK, .5 + .1 * np.sin(s.x * 2.) + .1 * (s.soft - .5), .18)
            for y in (22, mid - 2, s.h - 30): s.put(s.box(x - 1, y, x + 11, y + 6), COPPER, .55, .2)
        for k, f in enumerate((RED, BLUE, AMBER, PURPLE, GREEN)):
            x = cx + 12 + k * 14; s.put(s.box(x - 1, mid + 2, x + 2, mid + 6), WHITE, .7, 0); s.put(s.box(x - 1, mid + 1, x + 2, mid + 3), WOOD, .8, 0); d = np.hypot(s.x + .5 - x - .5, s.y + .5 - mid - 8.5); s.put(d < 4, f, .66 - .06 * (s.y - mid - 8), .1); s.dots([(x - 1, mid + 7), (x - 1, mid + 8)], WHITE, 1)
    elif name == 'void_pack':
        for y in (18, mid + 1, mid + 12): s.put(s.box(30, y, W, y + 1), VIOLET, .35 + .3 * np.sin(s.x * .09), 0, noise=.1)
        rim = s.box(30, 0, W, s.h, 9) & ~s.box(32, 2, W - 2, s.h - 2, 8); s.put(rim, VIOLET, .3 + .25 * np.sin(s.x * .05 + s.y * .07), 0, False, noise=.12)
        for x in (37, W - 8):
            for y, r in ((40, 5), (78, 3.4), (mid - 10, 4.4), (mid + 32, 5), (mid + 66, 3.6)): d = np.abs(s.x + .5 - x) * 1.5 + np.abs(s.y + .5 - y) * .7; s.put(d < r + 1.6, NIGHT, .7, .2); s.put(d < r - .4, VIOLET, .7 - .09 * d, 0)
        d = np.abs(s.x + .5 - cx) * .55 + np.abs(s.y + .5 - mid - 7); s.put(d < 8.4, NIGHT, .75, .2); s.put(d < 6, VIOLET, .95 - .11 * d, 0)
    for r in range(rows):
        for k in range(9): s.slot(LEFT + k * 18, TOP + r * 18, slots)
    y = mid + 14
    for r in range(4):
        for k in range(9): s.slot(LEFT + k * 18, y + r * 18 + (4 if r == 3 else 0), slots)
    for i in range(pockets): s.slot(POCKET_X, POCKET_Y + i * POCKET, slots)
    return s.images()


def buttons():
    """The small buttons in the common look, each in two lights: order, store, order in all, everything in, everything out; and the lamps of the upgrades."""
    w = common(); im = Image.new('RGBA', (128, 128)); ink, hot = np.array((226, 190, 122.)), np.array((255, 240, 200.))
    def button(k, row, draw):
        for v in range(2):
            s = w.board(14, 14, np.array((70, 53, 30.)) if v else w.BASE * 1.5, w.PALE if v else w.GOLD * .75); draw(s, hot if v else ink); im.paste(s.image(), (k * 28, row * 56 + v * 28))
    def bars(s, c, x=3, widths=(8, 6, 4)):
        for i, n in enumerate(widths): s.put(s.box(x, 3.5 + i * 3, n, 1.5), c)
    def arrow(s, c, x, y0, y1, up):
        a, b = (y0, y1) if up else (y1, y0); d = 1 if up else -1; s.put(s.box(x - .9, min(a + d * 2, b), 1.8, abs(b - a - d * 2)), c); s.shape([(x, a), (x + 3.2, a + d * 3.4), (x - 3.2, a + d * 3.4)] if up else [(x - 3.2, a + d * 3.4), (x + 3.2, a + d * 3.4), (x, a)], c)
    button(0, 0, bars)
    button(1, 0, lambda s, c: (arrow(s, c, 7, 2.4, 8, False), s.put(s.box(3, 8, 1.3, 3) | s.box(9.7, 8, 1.3, 3) | s.box(3, 10, 8, 1.3), c)))
    button(0, 1, lambda s, c: (bars(s, c, 2.4, (4, 4, 4)), arrow(s, c, 9.6, 2.8, 7, True), arrow(s, c, 9.6, 7, 11.2, False)))
    button(1, 1, lambda s, c: (s.put(s.box(3, 2.6, 8, 1.3), c), arrow(s, c, 7, 4.6, 11.6, True)))
    button(2, 1, lambda s, c: (s.put(s.box(3, 10.2, 8, 1.3), c), arrow(s, c, 7, 2.4, 9.4, False)))
    for k, (dark, lit, spot) in enumerate((((24, 96, 40), (64, 216, 96), (208, 255, 208)), ((84, 28, 24), (176, 58, 46), (255, 156, 136)))):
        for v in range(2):
            s = w.Sheet(7, 7); d = np.hypot(s.x - 3.5, s.y - 3.5); s.put(d < 3.4, (12, 9, 8)); s.put(d < 2.7, dark if not v else lit); s.put(d < 2.1, lit if not v else spot); s.put(np.hypot(s.x - 2.8, s.y - 2.8) < .8, spot); im.paste(s.image(), (56 + k * 14, v * 14))
    return im


def trash():
    """The bin that hangs at the right of every window, beside the hotbar: its own small board with one slot, and in that a bin as long as it is empty."""
    w = common(); im = Image.new('RGBA', (128, 64))
    s = w.Sheet(26, 24); s.frame(0, 0, 26, 24, corners=False, second=False); s.sunk(5, 4, 16, 16); im.paste(s.image(), (0, 0))
    for v, c in enumerate(((150, 122, 78), (236, 206, 140))):
        s = w.Sheet(16, 16); s.put(s.box(3, 4.5, 10, 1.5) | s.box(6.5, 3, 3, 1), c); s.shape([(4, 7), (12, 7), (11.2, 13.5), (4.8, 13.5)], c)
        for x in (5.5, 7.5, 9.5): s.put(s.box(x, 8, 1, 4.5), (24, 19, 16))
        im.paste(s.image(), (52 + v * 32, 0))
    return im


def halo():
    y, x = (np.mgrid[0:32, 0:32] + .5) / 16 - 1; r = np.hypot(x, y); a = np.clip(1 - r, 0, 1) ** 2; out = np.full((32, 32, 4), 255, np.uint8); out[..., 3] = a * 255; return Image.fromarray(out)


if __name__ == '__main__':
    import sys
    from icons import tint
    from worn_sheet import ACCENT
    names = sys.argv[2].split(',') if len(sys.argv) > 2 else list(SIZES); c = int(sys.argv[3]) if len(sys.argv) > 3 else 6; out = Image.new('RGB', (c * 224, -(-len(names) // c) * 236), (70, 90, 60))
    for k, n in enumerate(names):
        b, o = frame(n)
        if o: o = tint(o, ACCENT[n]); b.paste(o, (0, 0), o)
        out.paste(b, (k % c * 224 + 2, k // c * 236 + 2), b)
    out.save(sys.argv[1])


# ---- the common look of all windows (tools/hero_art/windows.py): the pack keeps its lid and its band

def common():
    import importlib.util
    from pathlib import Path
    spec = importlib.util.spec_from_file_location('windows', Path(__file__).resolve().parents[1] / 'hero_art/windows.py'); m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
    return m


def dress(name, base, over):
    w = common()
    rows, pockets = SIZES[name]; mid, h = TOP + rows * 18, TOP + rows * 18 + 14 + 86; s = w.Sheet(256, 256); x0 = 30
    for i in range(pockets): y = POCKET_Y + i * POCKET; s.frame(1, y - 7, 36, 30, corners=False, second=False)
    s.frame(x0, 0, W - x0, h); zones = ((3.5, 19.5), (mid + 1.5, mid + 12.5)); keep = np.zeros(s.a.shape, bool)
    for y0, y1 in zones:
        keep |= s.box(x0 + 4, y0, W - x0 - 8, y1 - y0); s.put(s.box(x0 + 3.5, y1, W - x0 - 7, .7), w.GOLD * .8); s.put(s.box(x0 + 3.5, y0 - .5, W - x0 - 7, .5), (6, 5, 6))
    old = np.asarray(base).astype(float).repeat(2, 0).repeat(2, 1); m = keep & (old[..., 3] > 0); s.rgb[m] = old[..., :3][m]; s.a[m] = 1
    for r in range(rows):
        for k in range(9): s.sunk(LEFT + k * 18, TOP + r * 18, 16, 16)
    for r in range(4):
        for k in range(9): s.sunk(LEFT + k * 18, mid + 14 + r * 18 + (4 if r == 3 else 0), 16, 16)
    for i in range(pockets): s.sunk(POCKET_X, POCKET_Y + i * POCKET, 16, 16)
    dye = None
    if over is not None: o = np.asarray(over).repeat(2, 0).repeat(2, 1).copy(); o[~keep] = 0; dye = Image.fromarray(o)
    return s.image(), dye


def bench():
    """The crafting table that hangs beside a pack; the places are those of dragonpacks.menu.PackMenu."""
    w = common(); s = w.Sheet(128, 128); s.frame(0, 0, 72, 128)
    for i in range(9): s.sunk(10 + i % 3 * 18, 21 + i // 3 * 18, 16, 16)
    s.shape([(33.5, 77), (38.5, 77), (38.5, 83), (43, 83), (36, 90), (29, 83), (33.5, 83)], w.DIM, .9); s.sunk(24, 92, 24, 24)
    return s.image()
