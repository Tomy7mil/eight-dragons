"""python3 map_art.py: the little drawings that the map of the world is made of, in one picture (map/glyphs.png, 40x40 each) and what they are called (map/glyphs.txt),
the pins that players put on it and the signs of what they have found"""
import math, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
R = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms'
G = R / 'textures/gui/map'
G.mkdir(parents=True, exist_ok=True)
INK, N, S = (64, 42, 24), 40, 8
ALL = []


class Pen:
    """Draws in points of the small picture, eight times as big; everything stands on the line y = 36."""
    def __init__(self, seed):
        self.img = Image.new('RGBA', (N * S, N * S), (0, 0, 0, 0)); self.d = ImageDraw.Draw(self.img); self.r = random.Random(seed)

    def q(self, pts): return [(x * S, y * S) for x, y in pts]

    def poly(self, pts, fill, w=1.1, ink=INK):
        p = self.q(pts); self.d.polygon(p, fill=fill)
        if w: self.d.line(p + [p[0], p[1]], fill=ink, width=int(w * S), joint='curve')

    def line(self, pts, w=1.0, ink=INK): self.d.line(self.q(pts), fill=ink, width=max(1, int(w * S)), joint='curve')

    def blob(self, x, y, rx, ry, fill, bumps=7, rough=.16, w=1.1, shade=None):
        a0 = self.r.random() * 6; pts = []
        for i in range(60):
            a = i / 60 * 2 * math.pi; k = 1 + rough * abs(math.sin(a * bumps / 2 + a0)) - rough / 2
            pts.append((x + math.cos(a) * rx * k, y + math.sin(a) * ry * k))
        self.poly(pts, fill, w)
        if shade:
            m = Image.new('L', self.img.size, 0); ImageDraw.Draw(m).polygon(self.q(pts), fill=255)
            c = Image.new('L', self.img.size, 255); ImageDraw.Draw(c).ellipse([(x - rx * 1.25) * S, (y - ry * 1.35) * S, (x + rx * .55) * S, (y + ry * .75) * S], fill=0)
            m = Image.composite(m, Image.new('L', m.size, 0), c).filter(ImageFilter.GaussianBlur(3))
            self.img.paste(Image.new('RGBA', self.img.size, shade + (255,)), (0, 0), m.point(lambda v: int(v * .55)))
            self.d = ImageDraw.Draw(self.img); self.line(pts + pts[:1], w)

    def done(self, name):
        small = self.img.resize((N, N), Image.LANCZOS); ALL.append((name, small))


def dark(c, k=.72): return tuple(int(v * k) for v in c)


def round_tree(name, seed, fill, x=20, h=17, r=8.2, trunk=(118, 80, 48), w=1.1):
    p = Pen(seed); p.poly([(x - 1.3, 36), (x - .9, 36 - h * .45), (x + .9, 36 - h * .45), (x + 1.3, 36)], trunk, .8)
    p.blob(x, 36 - h * .45 - r * .75, r, r * .95, fill, 7 + seed % 3, .2, w, dark(fill)); p.done(name)


def pine(name, seed, fill, h=24, w=7.4, snow=False):
    p = Pen(seed); x = 20; p.line([(x, 36), (x, 32)], 1.8)
    for k in range(3):
        a, b = 33 - k * h * .27, 33 - k * h * .27 - h * .46; q = w * (1 - k * .25)
        p.poly([(x - q, a), (x, b), (x + q, a), (x + q * .4, a - 1.1), (x, a + .2), (x - q * .4, a - 1.1)], fill, 1)
        p.poly([(x + q * .12, b + 2.2), (x + q * .92, a - .4), (x + q * .35, a - 1.2)], dark(fill), 0)
        if snow: p.poly([(x, b), (x - q * .5, a - (a - b) * .42), (x - q * .1, a - (a - b) * .52), (x + q * .3, a - (a - b) * .38), (x + q * .34, a - (a - b) * .6)], (246, 246, 242), .6)
    p.done(name)


def mountain(name, seed, fill=(196, 180, 152), snow=False, h=26, w=17):
    p = Pen(seed); r = p.r; x = 20 + r.uniform(-2, 2); top = 36 - h
    left = [(20 - w, 36), (20 - w * .62 + r.uniform(-1, 1), 36 - h * .36), (20 - w * .4 + r.uniform(-1, 1), 36 - h * .5), (x, top)]
    right = [(x, top), (20 + w * .3 + r.uniform(-1, 1), 36 - h * .62), (20 + w * .52 + r.uniform(-1, 1), 36 - h * .4), (20 + w, 36)]
    p.poly(left + right[1:], fill, 0)
    ridge = [(x, top), (x + 1.4, 36 - h * .74), (x - .6, 36 - h * .52), (x + 2.2, 36 - h * .28), (x + .6, 36)]
    p.poly(ridge + [right[3], right[2], right[1]], dark(fill, .74), 0)
    if snow:
        p.poly([(x, top), (x - w * .3, 36 - h * .64), (x - w * .16, 36 - h * .7), (x - w * .04, 36 - h * .56), (x + 1, 36 - h * .7)], (250, 250, 248), 0)
        p.poly([(x, top), (x + 1, 36 - h * .7), (x + w * .1, 36 - h * .58), (x + w * .24, 36 - h * .7)], (214, 220, 226), 0)
    for k in range(4):   # strokes down the dark side
        a = .2 + k * .19; px = x + w * a * .8; py = top + h * a * 1.02 + 1.5
        p.line([(px, py), (px + 1.6, py + h * .2)], .7)
    p.line(left, 1.3); p.line(right, 1.3); p.line(ridge[:3], .8); p.done(name)


def hill(name, seed, fill, h=9, w=14):
    p = Pen(seed); pts = [(20 + math.cos(a) * w, 36 - math.sin(a) * h) for a in [math.pi - i * math.pi / 20 for i in range(21)]]
    p.poly(pts, fill, 0); p.poly([q for q in pts if q[0] > 23] + [(24, 36)], dark(fill, .84), 0); p.line(pts, 1.2)
    for k in range(3): p.line([(25 + k * 2.8, 36 - h * (.72 - k * .16)), (26.4 + k * 2.8, 36 - h * (.44 - k * .12))], .7)
    p.done(name)


def tufts(name, seed, ink, flowers=None):
    p = Pen(seed)
    for k in range(3):
        x, y = 10 + k * 9 + p.r.uniform(-2, 2), 35 - p.r.uniform(0, 5)
        for a in (-1.7, 0, 1.7): p.line([(x, y), (x + a, y - 4.2 + abs(a) * .5)], .8, ink)
        if flowers: c = flowers[k % len(flowers)]; p.d.ellipse([(x - 1.5) * S, (y - 7) * S, (x + 1.5) * S, (y - 4) * S], fill=c, outline=INK, width=S // 2)
    p.done(name)


def wave(name, seed, n):
    p = Pen(seed); ink = (52, 84, 104)
    for k in range(n):
        x, y = 8 + k * 9 + p.r.uniform(-1, 1), 33 - (k % 2) * 6
        p.line([(x + t * .5, y - 2.1 * abs(math.sin(t * math.pi / 8))) for t in range(0, 25)], .9, ink)
    p.done(name)


def dune(name, seed):
    p = Pen(seed)
    for x, y, w, h in ((13, 35, 11, 6), (26, 33, 10, 5)):
        pts = [(x - w, y), (x - w * .3, y - h * .62), (x + w * .15, y - h), (x + w * .5, y - h * .4), (x + w, y)]
        p.poly(pts, (240, 214, 146), 0); p.poly([(x + w * .15, y - h), (x + w * .5, y - h * .4), (x + w, y), (x + w * .2, y)], (212, 178, 108), 0); p.line(pts, 1)
    p.done(name)


def cactus(name, seed):
    p = Pen(seed); c = (110, 142, 78)
    p.line([(20, 36), (20, 20)], 5); p.line([(20, 35.5), (20, 20.6)], 3, c); p.line([(20, 29), (14.5, 29), (14.5, 24)], 3.6); p.line([(20, 29), (14.5, 29), (14.5, 24.4)], 1.9, c)
    p.line([(20, 26), (25.5, 26), (25.5, 21)], 3.6); p.line([(20, 26), (25.5, 26), (25.5, 21.4)], 1.9, c); p.done(name)


def mesa(name, seed):
    p = Pen(seed); w, h = 14, 15 + seed % 3 * 2; pts = [(20 - w, 36), (20 - w * .72, 36 - h * .5), (20 - w * .62, 36 - h), (20 + w * .5, 36 - h), (20 + w * .66, 36 - h * .5), (20 + w, 36)]
    p.poly(pts, (206, 124, 74), 0)
    for k, c in ((.78, (232, 176, 120)), (.5, (168, 84, 52)), (.24, (222, 158, 104))): p.d.rectangle([(20 - w * (1 - k * .36)) * S, (36 - h * k - 1.1) * S, (20 + w * (1 - k * .46)) * S, (36 - h * k + 1.1) * S], fill=c)
    p.poly([(20 + w * .2, 36 - h), (20 + w * .5, 36 - h), (20 + w * .66, 36 - h * .5), (20 + w, 36), (20 + w * .4, 36)], (150, 82, 52, 255), 0); p.line(pts, 1.2); p.done(name)


def acacia(name, seed):
    p = Pen(seed); p.line([(20, 36), (19, 28), (14, 23)], 1.6); p.line([(19, 28), (26, 21)], 1.4)
    p.blob(13, 21.5, 7, 2.8, (148, 156, 74), 5, .16, 1, (110, 116, 54)); p.blob(26, 19, 8, 3, (156, 164, 80), 5, .16, 1, (110, 116, 54)); p.done(name)


def palm(name, seed):
    p = Pen(seed); p.line([(18, 36), (19, 28), (22, 20)], 1.9); c = (98, 146, 58)
    for a in (-2.9, -2.3, -1.4, -.7, -.1): p.poly([(22, 20), (22 + math.cos(a) * 6, 20 + math.sin(a) * 6 - 1), (22 + math.cos(a) * 11, 21.5 + math.sin(a) * 7), (22 + math.cos(a) * 6, 21.6 + math.sin(a) * 4)], c, .8)
    p.done(name)


def reeds(name, seed):
    p = Pen(seed)
    for k in range(5):
        x = 11 + k * 4.5; h = 9 + p.r.random() * 6; p.line([(x, 35), (x + .8, 35 - h)], .9)
        if k % 2 == 0: p.line([(x + .7, 35 - h + 3), (x + .8, 35 - h - 1)], 2.4, (112, 74, 42))
    p.line([(6, 35.4), (14, 36), (22, 35.2), (32, 36)], .8, (52, 84, 104)); p.done(name)


def spike(name, seed, c, d, n=3):
    p = Pen(seed)
    for x, h, w in ((13, 12, 4), (27, 14, 4.2), (20, 22, 5))[-n:]:
        p.poly([(x - w, 36), (x - w * .1, 36 - h), (x + w, 36)], c, 0); p.poly([(x - w * .1, 36 - h), (x + w, 36), (x + w * .1, 36)], d, 0); p.line([(x - w, 36), (x - w * .1, 36 - h), (x + w, 36)], 1.1)
    p.done(name)


def mushroom(name, seed, cap, stem=(226, 210, 178), dots=(246, 236, 214)):
    p = Pen(seed); p.poly([(18, 36), (18.4, 27), (21.6, 27), (22, 36)], stem, 1)
    pts = [(20 + math.cos(a) * 9, 27.5 - math.sin(a) * 9.5) for a in [math.pi - i * math.pi / 16 for i in range(17)]]; p.poly(pts, cap, 1.2)
    for x, y, r in ((16, 23, 1.3), (21, 20.6, 1.5), (25, 24, 1.1)): p.d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=dots)
    p.done(name)


def serpent():
    p = Pen(3); c = (96, 130, 120)
    for x, w, h in ((27, 5.5, 8), (15.5, 5, 6.5)):
        out = [(x + math.cos(a) * w, 34 - math.sin(a) * h) for a in [math.pi - i * math.pi / 14 for i in range(15)]]; p.line(out, 4.6); p.line(out, 2.6, c)
    p.line([(35, 34), (36, 26), (34, 22)], 4.6); p.line([(35, 34), (36, 26), (34, 22.4)], 2.6, c); p.poly([(36.5, 19.5), (28, 21.5), (33, 24.6)], c, 1); p.line([(8.5, 34), (6, 28.5), (3.5, 29)], 1.6)
    for x in (4, 13, 22, 31): p.line([(x, 35.4), (x + 3, 34.4), (x + 6, 35.4)], .8, (52, 84, 104))
    p.done('serpent')


def ship():
    p = Pen(4); p.poly([(8, 28), (32, 28), (28, 34), (12, 34)], (150, 100, 58), 1.1); p.line([(20, 28), (20, 9)], 1.3)
    p.poly([(21, 11), (30, 17), (21, 24)], (240, 228, 198), 1); p.poly([(19, 13), (11, 19), (19, 25)], (240, 228, 198), 1); p.poly([(20, 9), (26, 7.6), (20, 6.2)], (176, 52, 40), .7)
    p.line([(5, 35.4), (11, 34.4), (17, 35.6), (23, 34.6), (29, 35.6), (35, 34.6)], .8, (52, 84, 104)); p.done('ship')


def floe(name, seed):
    p = Pen(seed)
    for x, y, w in ((13, 33, 8), (27, 30, 7)): p.poly([(x - w, y), (x - w * .5, y - 3), (x + w * .6, y - 3.4), (x + w, y - .6), (x + w * .3, y + 1.6)], (240, 246, 248), 1, (92, 120, 136))
    p.done(name)


def bone(name, seed):
    p = Pen(seed)
    for k in range(4):
        x = 10 + k * 6; p.line([(x, 36), (x - 1.5, 27 - k % 2 * 2), (x + 3, 22 - k % 2)], 2.6); p.line([(x, 36), (x - 1.5, 27 - k % 2 * 2), (x + 3, 22.4 - k % 2)], 1.3, (232, 222, 196))
    p.done(name)


def flames(name, seed):
    p = Pen(seed)
    for x, h in ((13, 9), (26, 11)): p.poly([(x - 3.4, 36), (x - 3.6, 36 - h * .4), (x - .6, 36 - h), (x + 1, 36 - h * .5), (x + 2.8, 36 - h * .7), (x + 3.4, 36 - h * .2), (x + 2, 36)], (238, 146, 60), .9); p.poly([(x - 1.4, 36), (x - .4, 36 - h * .5), (x + 1.4, 36)], (250, 214, 110), 0)
    p.done(name)


def chorus(name, seed):
    p = Pen(seed); c = (150, 112, 158)
    for w, k in ((3.4, INK), (1.8, c)): p.line([(20, 36), (20, 26), (14, 26), (14, 20)], w, k); p.line([(20, 27), (20, 18), (26, 18), (26, 13)], w, k)
    for x, y in ((14, 19), (26, 12)): p.d.ellipse([(x - 2.4) * S, (y - 2.4) * S, (x + 2.4) * S, (y + 2.4) * S], fill=(206, 176, 210), outline=INK, width=S)
    p.done(name)


def stones(name, seed, c):
    p = Pen(seed); p.blob(14, 33, 5, 3.2, c, 4, .1, 1, dark(c)); p.blob(25, 32, 6.4, 4.4, c, 5, .1, 1, dark(c)); p.done(name)


def glyphs():
    for i in range(3): round_tree(f'oak{i}', 10 + i, ((142, 162, 88), (128, 152, 78), (152, 168, 96))[i], h=16 + i, r=7.8 + i * .5)
    for i in range(2): round_tree(f'birch{i}', 20 + i, ((180, 188, 104), (168, 182, 96))[i], h=20, r=6.8, trunk=(238, 232, 214))
    for i in range(2): round_tree(f'dark{i}', 30 + i, ((92, 116, 66), (82, 106, 60))[i], h=14, r=9.6, trunk=(84, 56, 34))
    for i in range(2): round_tree(f'cherry{i}', 40 + i, ((236, 172, 186), (228, 158, 176))[i], h=17, r=8, trunk=(92, 58, 50))
    for i in range(2): round_tree(f'pale{i}', 50 + i, ((200, 200, 190), (188, 190, 180))[i], h=17, r=8.4, trunk=(206, 200, 190))
    for i in range(2): round_tree(f'mangrove{i}', 60 + i, ((116, 136, 74), (106, 126, 66))[i], h=22, r=7.6)
    for i in range(3): pine(f'pine{i}', 70 + i, ((112, 142, 100), (100, 130, 92), (120, 148, 106))[i], h=22 + i * 2, w=6.6 + i * .4)
    for i in range(2): pine(f'snowpine{i}', 80 + i, (136, 158, 138), h=23 + i * 2, snow=True)
    for i in range(4): mountain(f'mountain{i}', 90 + i, h=(24, 27, 21, 29)[i], w=(16, 17, 15, 18)[i])
    for i in range(4): mountain(f'peak{i}', 100 + i, (204, 200, 196), True, h=(26, 30, 24, 28)[i], w=(16, 18, 16, 17)[i])
    for i in range(3): hill(f'hill{i}', 110 + i, ((178, 176, 126), (170, 172, 120), (186, 182, 134))[i], h=8 + i * 1.5, w=13 + i)
    for i in range(3): tufts(f'grass{i}', 120 + i, (112, 112, 58))
    for i in range(2): tufts(f'flowers{i}', 125 + i, (104, 116, 60), ((226, 92, 74), (246, 206, 84), (238, 232, 226)))
    for i in range(3): wave(f'wave{i}', 130 + i, (2, 3, 2)[i])
    for i in range(2): dune(f'dune{i}', 135 + i)
    cactus('cactus0', 1)
    for i in range(3): mesa(f'mesa{i}', 140 + i)
    for i in range(2): acacia(f'acacia{i}', 145 + i)
    for i in range(2): palm(f'palm{i}', 150 + i)
    for i in range(2): round_tree(f'jungle{i}', 155 + i, ((104, 150, 62), (92, 138, 54))[i], h=23, r=8.6)
    for i in range(2): reeds(f'reeds{i}', 160 + i)
    for i in range(2): spike(f'spike{i}', 165 + i, (220, 238, 244), (158, 194, 210), 3 - i)
    for i in range(2): floe(f'floe{i}', 168 + i)
    mushroom('mushroom0', 1, (196, 70, 60)); mushroom('mushroom1', 2, (164, 122, 84))
    serpent(); ship()
    mushroom('crimson0', 3, (172, 36, 40), (112, 52, 62), (240, 170, 80)); mushroom('warped0', 4, (46, 146, 136), (62, 70, 90), (240, 170, 80))
    bone('bone0', 5); flames('flames0', 6); spike('basalt0', 7, (112, 108, 112), (74, 72, 78)); chorus('chorus0', 8); stones('stones0', 9, (222, 218, 164)); stones('rocks0', 10, (186, 176, 156))
    cols = 10; rows = (len(ALL) + cols - 1) // cols; sheet = Image.new('RGBA', (cols * N, rows * N), (0, 0, 0, 0))
    for i, (_, img) in enumerate(ALL): sheet.paste(img, (i % cols * N, i // cols * N))
    sheet.save(G / 'glyphs.png'); (G / 'glyphs.txt').write_text('\n'.join(n for n, _ in ALL) + '\n'); print(len(ALL), 'glyphs')
    paper = Image.new('RGBA', sheet.size, (226, 207, 160, 255)); paper.alpha_composite(sheet); return paper


# ---- signs of what has been found (32x32, drawn at half of that) and pins
M = 32


class Sign:
    def __init__(self): self.img = Image.new('RGBA', (M * S, M * S), (0, 0, 0, 0)); self.d = ImageDraw.Draw(self.img)
    def q(self, pts): return [(x * S, y * S) for x, y in pts]
    def poly(self, pts, fill, w=1.3, ink=INK):
        p = self.q(pts); self.d.polygon(p, fill=fill)
        if w: self.d.line(p + [p[0], p[1]], fill=ink, width=int(w * S), joint='curve')
    def line(self, pts, w=1.3, ink=INK): self.d.line(self.q(pts), fill=ink, width=max(1, int(w * S)), joint='curve')
    def rect(self, x, y, w, h, fill, k=1.3): self.poly([(x, y), (x + w, y), (x + w, y + h), (x, y + h)], fill, k)
    def disc(self, x, y, r, fill, w=1.3, ry=None):
        ry = ry or r; self.d.ellipse([(x - r) * S, (y - ry) * S, (x + r) * S, (y + ry) * S], fill=fill, outline=INK if w else None, width=int(w * S))
    def save(self, folder, name, glow=True):
        img = self.img.resize((M, M), Image.LANCZOS); (G / folder).mkdir(exist_ok=True)
        if glow:
            rim = Image.new('RGBA', img.size, (246, 232, 196, 0)); rim.putalpha(img.getchannel('A').filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(.9)).point(lambda v: min(255, int(v * .9)))); rim.alpha_composite(img); img = rim
        img.save(G / folder / f'{name}.png'); SIGNS.append((name, img))


SIGNS = []
STONE, STONE2, RED, GOLD = (200, 188, 164), (150, 136, 114), (176, 52, 40), (232, 184, 60)


def dragon_head(s, c, dy=0):
    d, bone = tuple(int(v * .68) for v in c), (232, 218, 186)
    P = lambda *p: [(x, y + dy) for x, y in p]
    # two long horns that sweep back, and spines down the neck
    s.poly(P((17, 8), (22, 4.6), (31, 3.2), (24.4, 7.6), (20, 10.4)), bone, 1.1); s.poly(P((14.6, 7.4), (18, 2.6), (25.4, .4), (20, 5), (17.4, 8.6)), bone, 1.1)
    s.poly(P((22.6, 10.8), (28.6, 11.6), (24.6, 14.6), (30, 17), (25.4, 18.6), (30, 22.6), (25, 23)), d, 1)
    # open jaws
    s.poly(P((15, 25), (14.6, 20.6), (9.4, 21.6), (3.6, 20.4), (6, 18.6), (12, 17.6), (18, 16)), d, 1.1)
    s.poly(P((26, 25), (26, 15), (23, 9.6), (17.4, 6.8), (12.4, 8.6), (9.6, 11.2), (5, 11.4), (2, 13.6), (2.2, 16), (8, 16.6), (13.4, 16.4), (16.4, 18.4), (15, 25)), c)
    for x in (4, 7.2, 10.4): s.poly(P((x, 16), (x + .9, 18.4), (x + 1.8, 16.2)), (250, 246, 234), .5)
    s.line(P((12, 9.4), (16, 10), (18.6, 9)), 1.2); s.disc(15.4, 11.9 + dy, 1.7, GOLD, .7); s.poly(P((15.1, 10.4), (15.9, 11.9), (15.1, 13.4)), INK, 0); s.disc(4.4, 13.4 + dy, .6, INK, 0)
    s.poly(P((21.6, 25), (23.8, 16), (25.4, 25)), d, 0)


def signs():
    for name, c in dict(fire=(186, 62, 44), ice=(130, 186, 214), lightning=(128, 92, 178), water=(62, 122, 178), plant=(94, 142, 66), earth=(166, 116, 66), wind=(176, 206, 190)).items():
        s = Sign(); s.poly([(1.5, 30.5), (3, 21), (8, 16), (24, 16), (29, 21), (30.5, 30.5)], STONE2); s.poly([(7, 30.5), (8, 23), (16, 20), (24, 23), (25, 30.5)], INK, 0); dragon_head(s, c, 1); s.save('sign', 'lair_' + name)
        s = Sign(); dragon_head(s, c, -.5)
        for k in range(4): s.line([(3 + k, 24 + k * 1.8), (29 - k, 25.5 + (3 - k) * 1.2)], 1.5, (110, 76, 44)); s.line([(4 + k * 2, 29.5 - k * 1.4), (28 - k * 2, 24.5 + k)], 1.2, (146, 104, 62))
        s.save('sign', 'nest_' + name)
    s = Sign(); s.rect(6, 11, 20, 19, STONE)
    for x in (6, 12.7, 19.4): s.rect(x, 6.5, 6.6, 5, STONE)
    s.poly([(12, 30), (12, 21), (16, 17), (20, 21), (20, 30)], INK, 0)
    for x in (14, 16, 18): s.line([(x, 30), (x, 19.5)], .7, STONE2)
    s.disc(16, 13.6, 1.8, RED, .8); s.save('sign', 'dungeon')
    s = Sign(); s.poly([(2.5, 11), (16, 3.5), (29.5, 11)], STONE); s.rect(3.5, 11, 25, 2.6, STONE); s.rect(2.5, 27, 27, 3, STONE)
    for x in (5, 11, 17.5, 23.5): s.rect(x, 13.6, 3.4, 13.4, (226, 216, 194), 1)
    s.save('sign', 'temple')
    s = Sign(); s.rect(11, 11, 10, 19, STONE); s.rect(9, 7, 14, 5, STONE)
    for x in (9, 13.6, 18.4): s.rect(x, 4, 4.4, 3.4, STONE, 1)
    s.poly([(14, 30), (14, 25), (18, 25), (18, 30)], INK, 0); s.rect(15.2, 15, 1.6, 4, INK, 0); s.save('sign', 'tower')
    s = Sign(); s.rect(11.5, 13, 9, 17, (178, 166, 186)); s.poly([(9, 13.5), (16, 1.5), (23, 13.5)], (108, 80, 152)); s.poly([(14, 30), (14, 25.5), (18, 25.5), (18, 30)], INK, 0); s.disc(16, 18.5, 1.9, GOLD, .8); s.disc(25.5, 6, 1.4, GOLD, .6); s.disc(6.5, 9, 1, GOLD, .6); s.save('sign', 'mage')
    s = Sign(); s.poly([(5, 30), (5, 14), (9, 12), (10, 17), (14, 15), (15, 30)], STONE); s.poly([(18, 30), (18, 20), (22, 18), (23, 9), (27, 11), (27, 30)], STONE); s.line([(3, 30), (29, 30)], 1.4); s.line([(8, 20), (10, 20)], .8); s.line([(21, 25), (24, 25)], .8); s.save('sign', 'ruin')
    s = Sign(); s.poly([(3, 29), (13, 9), (23, 29)], (196, 164, 112)); s.poly([(10.5, 29), (13, 17), (15.5, 29)], INK, 0); s.line([(13, 9), (11, 5)], 1.2); s.line([(13, 9), (15, 5)], 1.2)
    s.poly([(24, 29), (23.6, 24), (26, 20), (27.6, 24), (29.5, 25), (28.6, 29)], (238, 146, 60), 1); s.save('sign', 'camp')
    s = Sign(); s.rect(13.8, 12, 4.4, 18, STONE); s.rect(9.5, 28, 13, 2.6, STONE); s.poly([(8, 13), (16, 4), (24, 13)], (150, 100, 58)); s.disc(16, 16.5, 2, GOLD, .9); s.save('sign', 'shrine')
    s = Sign(); s.poly([(1.5, 30), (4, 18), (11, 9), (20, 7), (27, 14), (30.5, 30)], STONE2); s.poly([(9, 30), (10, 21), (16, 16), (22, 21), (23, 30)], INK, 0); s.disc(13.6, 23, 1.2, GOLD, 0); s.disc(18.4, 23, 1.2, GOLD, 0); s.save('sign', 'cave')
    s = Sign(); s.poly([(8, 30), (8, 13), (11, 8), (21, 8), (24, 13), (24, 30)], STONE); s.line([(16, 13), (16, 23)], 1.6); s.line([(12.4, 16.6), (19.6, 16.6)], 1.6); s.line([(3, 30), (29, 30)], 1.5); s.save('sign', 'graves')
    s = Sign(); s.poly([(6, 30), (6, 12), (9.5, 7), (22.5, 7), (26, 12), (26, 30)], (214, 204, 184)); s.disc(16, 16, 4.6, (246, 240, 226), 1); s.rect(13.6, 19, 4.8, 3.6, (246, 240, 226), 1); s.disc(14.2, 16, 1.2, INK, 0); s.disc(17.8, 16, 1.2, INK, 0); s.line([(3, 30), (29, 30)], 1.5); s.poly([(5, 30), (7.5, 25.6), (9, 30)], (94, 142, 66), .8); s.save('sign', 'tomb')
    s = Sign(); s.rect(3, 18, 26, 7, (176, 60, 52)); s.rect(3, 15, 8, 6, (240, 234, 218)); s.line([(4, 25), (4, 29)], 2); s.line([(28, 25), (28, 29)], 2); s.line([(3, 11), (3, 25)], 2); s.save('sign', 'bed')
    s = Sign(); s.rect(6, 3, 20, 27, (54, 40, 74)); s.poly([(11, 8), (21, 8), (21, 25), (11, 25)], (150, 78, 214)); s.line([(13, 22), (15, 17), (13.6, 13), (16, 9.6)], 1.3, (222, 176, 250)); s.line([(18.6, 23.4), (17.4, 19), (19.4, 14.6)], 1.3, (222, 176, 250)); s.save('sign', 'portal')
    s = Sign(); s.poly([(3, 27), (3, 6), (6, 3), (26, 3), (29, 6), (29, 27)], (40, 52, 74)); s.poly([(7, 24), (7, 8), (25, 8), (25, 24)], (24, 122, 128)); s.disc(16, 16, 5.6, (110, 236, 222)); s.disc(16, 16, 3, (24, 90, 100), 0); s.disc(16, 16, 1.2, (220, 255, 248), 0); s.save('sign', 'portal_echo')
    s = Sign(); s.poly([(3, 28), (3, 4), (29, 4), (29, 28)], (236, 242, 250)); s.poly([(9, 23), (9, 9), (23, 9), (23, 23)], (134, 174, 240), 0); s.disc(16, 16, 5.2, (196, 220, 255), 0); s.disc(16, 16, 2.4, (255, 255, 255), 0); s.save('sign', 'portal_aether')
    s = Sign(); s.poly([(7, 30), (7, 20), (25, 20), (25, 30)], (178, 128, 76)); s.poly([(4, 20.5), (16, 9), (28, 20.5)], (120, 82, 48)); s.poly([(14, 30), (14, 24), (18, 24), (18, 30)], INK, 0); s.save('sign', 'hut')
    s = Sign(); s.disc(16, 16, 11.5, (72, 130, 104)); s.disc(16, 16, 6, (214, 232, 160)); s.disc(16, 16, 3, INK, 0, 4.4); s.save('sign', 'eye')
    s = Sign(); s.poly([(11, 30), (12.6, 19), (19.4, 19), (21, 30)], (238, 222, 190)); s.poly([(4, 20), (7, 10), (16, 5), (25, 10), (28, 20)], (206, 110, 160))
    for x, y in ((11, 14), (17, 11), (22, 15.6)): s.disc(x, y, 1.6, (250, 236, 240), .7)
    s.disc(6, 5, 1.2, GOLD, .5); s.disc(27, 4.6, 1.2, GOLD, .5); s.save('sign', 'pixie')
    s = Sign(); s.poly([(2, 27), (6, 20), (14, 17), (23, 19), (30, 27)], (214, 192, 140)); s.line([(17, 18), (18.6, 11), (18, 6)], 1.6, (112, 76, 44))
    for a in (-2.9, -2.1, -1, -.2): s.poly([(18, 6), (18 + math.cos(a) * 4, 5 + math.sin(a) * 4), (18 + math.cos(a) * 8.6, 7.4 + math.sin(a) * 5)], (98, 146, 58), .9)
    for x in (2, 12, 22): s.line([(x, 29.6), (x + 2.6, 28.4), (x + 5.2, 29.6)], 1, (52, 84, 104))
    s.save('sign', 'siren')
    s = Sign(); s.disc(16, 16, 12, GOLD); s.rect(14.4, 8, 3.2, 10.5, INK, 0); s.disc(16, 22.5, 1.9, INK, 0); s.save('sign', 'goal')
    s = Sign(); s.poly([(6, 6), (26, 6), (26, 22), (16, 30), (6, 22)], STONE); s.line([(11, 13), (16, 18), (21, 13)], 1.6); s.save('sign', 'other')


def pins():
    """a drop of one colour that the game tints, and what is drawn on it in ink"""
    s = Sign(); a = [(16 + math.cos(w) * 10.5, 12.5 + math.sin(w) * 10.5) for w in [2.62 + k * (4.18 / 30) for k in range(31)]]; s.poly(a + [(16, 31)], (250, 250, 250), 1.5); s.save('pin', 'drop')
    ink = (44, 30, 18)
    def new(name, f): s = Sign(); f(s); s.save('pin', name, False)
    new('cross', lambda s: (s.line([(11.5, 8), (20.5, 17)], 2.8, ink), s.line([(20.5, 8), (11.5, 17)], 2.8, ink)))
    new('flag', lambda s: (s.line([(12.4, 6), (12.4, 19)], 1.8, ink), s.poly([(12.4, 6), (21.5, 9.4), (12.4, 13)], ink, 0)))
    new('house', lambda s: (s.poly([(9, 12.6), (16, 6), (23, 12.6)], ink, 0), s.poly([(11, 12), (21, 12), (21, 19), (11, 19)], ink, 0), s.poly([(14.8, 19), (14.8, 15), (17.2, 15), (17.2, 19)], (250, 250, 250), 0)))
    new('chest', lambda s: (s.poly([(9.6, 11.4), (11, 7.6), (21, 7.6), (22.4, 11.4)], ink, 0), s.poly([(9.6, 12.6), (22.4, 12.6), (22.4, 18.6), (9.6, 18.6)], ink, 0), s.poly([(14.8, 11), (17.2, 11), (17.2, 14.6), (14.8, 14.6)], (250, 250, 250), 0)))
    new('skull', lambda s: (s.disc(16, 11.4, 5.8, ink, 0), s.poly([(12.8, 14), (19.2, 14), (19.2, 19), (12.8, 19)], ink, 0), s.disc(13.8, 11.8, 1.6, (250, 250, 250), 0), s.disc(18.2, 11.8, 1.6, (250, 250, 250), 0)))
    new('dragon', lambda s: s.poly([(21.6, 19), (22.4, 11.6), (24, 5.4), (19, 8), (17.6, 4.6), (15.4, 8.4), (8.4, 12.4), (8.6, 14.8), (14.4, 15.6), (14.8, 19)], ink, 0))
    new('swords', lambda s: (s.line([(10, 6.5), (21, 17.5)], 1.9, ink), s.line([(22, 6.5), (11, 17.5)], 1.9, ink), s.line([(18, 18.6), (22, 14.6)], 1.7, ink), s.line([(14, 18.6), (10, 14.6)], 1.7, ink)))
    new('pick', lambda s: (s.line([(12, 19.4), (18.6, 9)], 2, ink), s.line([(10.6, 8.6), (15.6, 6.6), (21, 8.6), (23, 13)], 2.2, ink)))
    new('tree', lambda s: (s.poly([(16, 4.6), (22, 13), (10, 13)], ink, 0), s.poly([(16, 8.4), (23, 17), (9, 17)], ink, 0), s.line([(16, 16), (16, 20)], 2, ink)))
    new('wheat', lambda s: (s.line([(16, 20), (16, 6)], 1.5, ink), *[(s.line([(16, y), (12.4, y - 2.8)], 2, ink), s.line([(16, y), (19.6, y - 2.8)], 2, ink)) for y in (9.6, 13, 16.4)]))
    new('anchor', lambda s: (s.line([(16, 8), (16, 19)], 1.9, ink), s.disc(16, 6.6, 1.9, (0, 0, 0, 0), 1.2), s.line([(12, 10.4), (20, 10.4)], 1.6, ink), s.line([(9.6, 14), (11.4, 17.6), (16, 19.4), (20.6, 17.6), (22.4, 14)], 1.8, ink)))
    new('horse', lambda s: s.line([(11.4, 18.6), (10, 13), (11.4, 8.6), (16, 6.4), (20.6, 8.6), (22, 13), (20.6, 18.6)], 2.8, ink))
    new('star', lambda s: s.poly([(16 + math.sin(k * math.pi / 5) * (7.6 if k % 2 == 0 else 3.2), 12.6 - math.cos(k * math.pi / 5) * (7.6 if k % 2 == 0 else 3.2)) for k in range(10)], ink, 0))
    new('heart', lambda s: s.poly([(16, 19), (9.6, 12.4), (9.6, 8.6), (12.4, 6.8), (16, 9.6), (19.6, 6.8), (22.4, 8.6), (22.4, 12.4)], ink, 0))
    new('eye', lambda s: (s.poly([(8.6, 12.6), (12, 9), (16, 7.8), (20, 9), (23.4, 12.6), (20, 16.2), (16, 17.4), (12, 16.2)], ink, 0), s.disc(16, 12.6, 2.9, (250, 250, 250), 0), s.disc(16, 12.6, 1.4, ink, 0)))
    new('question', lambda s: (s.line([(12.4, 9.6), (13.4, 7), (16, 6), (19, 7), (19.8, 9.6), (18, 12), (16.2, 13.4), (16.2, 15.4)], 2.2, ink), s.disc(16.2, 18.6, 1.4, ink, 0)))


def badges():
    """what the signs of a plan stand on: a round piece of parchment, and a red one for where nobody may go"""
    for name, fill, rim in (('badge', (244, 230, 194), INK), ('badge_no', (238, 196, 176), (150, 40, 30)), ('badge_on', (255, 224, 128), INK)):
        s = Sign(); s.d.ellipse([3.2 * S, 4 * S, 30 * S, 30.8 * S], fill=(40, 26, 14, 90)); s.d.ellipse([2 * S, 2 * S, 28.6 * S, 28.6 * S], fill=fill, outline=rim, width=int(1.8 * S)); s.img.resize((M, M), Image.LANCZOS).save(G / f'{name}.png')


def rose():
    n = 96; k = 4; img = Image.new('RGBA', (n * k, n * k), (0, 0, 0, 0)); d = ImageDraw.Draw(img); c = n * k / 2
    for r, w, a in ((36, 5, 210), (32, 2, 160), (12, 3, 200)): d.ellipse((c - r * k, c - r * k, c + r * k, c + r * k), outline=INK + (a,), width=w)
    for i in range(32):
        w = i * math.pi / 16; d.line((c + math.sin(w) * 32 * k, c - math.cos(w) * 32 * k, c + math.sin(w) * 36 * k, c - math.cos(w) * 36 * k), fill=INK + (190,), width=3)
    for order in (1, 0):
        for i in range(8):
            if (i % 2 == 0) != (order == 0): continue
            w = i * math.pi / 4; L = 45 if i % 2 == 0 else 29; tip = (c + math.sin(w) * L * k, c - math.cos(w) * L * k)
            for side, fill in ((1, INK), (-1, (238, 222, 182))):
                q = (c + math.sin(w + side * math.pi / 8) * 9 * k, c - math.cos(w + side * math.pi / 8) * 9 * k); d.polygon([(c, c), tip, q], fill=fill + (255,), outline=INK + (255,))
    d.polygon([(c, c), (c, c - 45 * k), (c + math.sin(math.pi / 8) * 9 * k, c - math.cos(math.pi / 8) * 9 * k)], fill=(168, 44, 32, 255), outline=INK + (255,))
    img.resize((n, n), Image.LANCZOS).save(G / 'rose.png')


if __name__ == '__main__':
    signs(); pins(); badges(); rose()
    w = Image.new('RGBA', (12 * 36, 5 * 36), (226, 207, 160, 255))
    for i, (_, im) in enumerate(SIGNS): w.alpha_composite(im, (i % 12 * 36 + 2, i // 12 * 36 + 2))
    w.resize((w.width * 4, w.height * 4), Image.NEAREST).save('work/v22/signs.png')
    p = glyphs(); p.resize((p.width * 3, p.height * 3), Image.NEAREST).save('work/v22/glyphs.png')
