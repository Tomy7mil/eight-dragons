"""python3 accord_art.py: the chart of the realms (parchment, the little drawings of places, swords, a cart) and the treaty"""
import json, math, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
R = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms'
G = R / 'textures/gui/accord'
G.mkdir(parents=True, exist_ok=True)
INK, S = (58, 38, 22), 8


def noise(n, cell, seed):
    rnd = random.Random(seed)
    k = n // cell + 2
    small = Image.new('L', (k, k))
    small.putdata([rnd.randint(0, 255) for _ in range(k * k)])
    return small.resize((k * cell, k * cell), Image.BICUBIC).crop((0, 0, n, n))


def parchment(n=512):
    img = Image.new('RGBA', (n, n))
    a, b, c = noise(n, 90, 1), noise(n, 22, 2), noise(n, 3, 3)
    px, pa, pb, pc = img.load(), a.load(), b.load(), c.load()
    for y in range(n):
        for x in range(n):
            u, v = abs(x - n / 2 + .5) / (n / 2), abs(y - n / 2 + .5) / (n / 2)
            edge = max(u, v) + (pb[x, y] - 128) / 128 * .018
            t = pa[x, y] / 255 * .5 + pb[x, y] / 255 * .25
            col = [226 - 30 * t, 206 - 36 * t, 160 - 46 * t]
            g = (pc[x, y] - 128) / 128 * 5
            burn = max(0, min(1, (edge - .9) / .1)) ** 1.6 * .62
            col = [int(max(0, min(255, (k + g) * (1 - burn) + d * burn))) for k, d in zip(col, (96, 62, 30))]
            px[x, y] = (*col, 255 if edge < 1.005 else 0)
    net = Image.new('RGBA', (n, n), (0, 0, 0, 0)); d = ImageDraw.Draw(net)
    # a faint net, as on old charts
    for i in range(1, 8):
        p = i * n // 8
        for q in range(24, n - 24, 9):
            d.line((p, q, p, q + 3), fill=(*INK, 26)); d.line((q, p, q + 3, p), fill=(*INK, 26))
    img.alpha_composite(net)
    # rose of the winds below on the left
    big = Image.new('RGBA', (n * 2, n * 2), (0, 0, 0, 0)); r = ImageDraw.Draw(big)
    cx, cy, R1 = 118, 2 * n - 118, 62
    r.ellipse((cx - 46, cy - 46, cx + 46, cy + 46), outline=(*INK, 120), width=3)
    r.ellipse((cx - 40, cy - 40, cx + 40, cy + 40), outline=(*INK, 80), width=2)
    for k in range(8):
        w = k * math.pi / 4
        L = R1 if k % 2 == 0 else R1 * .58
        tip = (cx + math.sin(w) * L, cy - math.cos(w) * L)
        for side, shade in ((1, 190), (-1, 70)):
            q = (cx + math.sin(w + side * math.pi / 8) * 15, cy - math.cos(w + side * math.pi / 8) * 15)
            r.polygon([(cx, cy), tip, q], fill=(*INK, shade))
    img.alpha_composite(big.resize((n, n), Image.LANCZOS))
    img.save(G / 'chart.png')


def ink(name, draw, n=48):
    img = Image.new('RGBA', (n * S, n * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw(d, lambda *p: [v * S for v in p])
    img = img.resize((n, n), Image.LANCZOS)
    # a rim of light so that it stands out on the paper
    glow = Image.new('RGBA', img.size, (244, 228, 188, 0))
    glow.putalpha(img.getchannel('A').filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(1.1)).point(lambda v: min(255, int(v * .85))))
    glow.alpha_composite(img)
    glow.save(G / f'{name}.png')


def house(d, q, x, y, w, h, roof=(168, 84, 48), wall=(236, 214, 170)):
    d.rectangle(q(x, y, x + w, y + h), fill=wall, outline=INK, width=S)
    d.polygon(q(x - 2, y, x + w / 2, y - h * .85, x + w + 2, y), fill=roof, outline=INK, width=S)
    d.rectangle(q(x + w / 2 - 1.3, y + h - 4.5, x + w / 2 + 1.3, y + h), fill=INK)


def tower(d, q, x, y, w, h, roof=None, wall=(206, 190, 160)):
    d.rectangle(q(x, y, x + w, y + h), fill=wall, outline=INK, width=S)
    if roof: d.polygon(q(x - 1.5, y, x + w / 2, y - w * 1.25, x + w + 1.5, y), fill=roof, outline=INK, width=S)
    else:
        for i in range(3):
            a = x + i * w / 3 + .4
            d.rectangle(q(a, y - 2.6, a + w / 5, y), fill=wall, outline=INK, width=S // 2)
    d.rectangle(q(x + w / 2 - .8, y + h * .3, x + w / 2 + .8, y + h * .3 + 3), fill=INK)


def draw_hamlet(d, q): house(d, q, 14, 25, 11, 10); house(d, q, 26, 28, 9, 8, (150, 100, 52))
def draw_big_hamlet(d, q): house(d, q, 8, 22, 9, 8, (150, 100, 52)); house(d, q, 30, 23, 9, 8); house(d, q, 17, 27, 13, 11, (178, 92, 50))
def draw_town(d, q):
    house(d, q, 6, 24, 9, 8, (150, 100, 52)); house(d, q, 33, 24, 9, 8); tower(d, q, 20, 12, 8, 22, (96, 120, 132)); house(d, q, 11, 31, 11, 9, (178, 92, 50)); house(d, q, 27, 31, 10, 9, (150, 100, 52))
def draw_city(d, q):
    tower(d, q, 20, 11, 8, 18, (96, 120, 132)); house(d, q, 12, 21, 8, 8); house(d, q, 28, 21, 8, 8)
    d.rectangle(q(7, 28, 41, 40), fill=(196, 180, 150), outline=INK, width=S)
    for i in range(7): d.rectangle(q(8 + i * 4.8, 25.6, 10.6 + i * 4.8, 28.4), fill=(196, 180, 150), outline=INK, width=S // 2)
    tower(d, q, 4, 23, 7, 18); tower(d, q, 37, 23, 7, 18)
    d.pieslice(q(20, 30, 28, 42), 180, 360, fill=INK); d.rectangle(q(20, 36, 28, 40), fill=INK)
def draw_kingdom(d, q):
    draw_city(d, q)
    tower(d, q, 13, 14, 7, 15, (170, 60, 48)); tower(d, q, 28, 14, 7, 15, (170, 60, 48)); tower(d, q, 19, 12, 10, 17)
    d.rectangle(q(7, 28, 41, 40), fill=(196, 180, 150), outline=INK, width=S)
    for i in range(7): d.rectangle(q(8 + i * 4.8, 25.6, 10.6 + i * 4.8, 28.4), fill=(196, 180, 150), outline=INK, width=S // 2)
    tower(d, q, 4, 23, 7, 18); tower(d, q, 37, 23, 7, 18)
    d.pieslice(q(20, 30, 28, 42), 180, 360, fill=INK); d.rectangle(q(20, 36, 28, 40), fill=INK)
    # a crown over it all
    d.polygon(q(17, 1.5, 20.5, 4.6, 24, .8, 27.5, 4.6, 31, 1.5, 30, 8.6, 18, 8.6), fill=(232, 184, 60), outline=INK, width=S)
def draw_inn(d, q):
    house(d, q, 15, 25, 15, 12, (178, 92, 50)); d.line(q(34, 20, 34, 38), fill=INK, width=S); d.rectangle(q(31, 22, 38, 27), fill=(232, 184, 60), outline=INK, width=S)


def swords(d, q):
    for m in (1, -1):
        X = lambda x: 24 + m * (x - 24)
        d.line(q(X(12), 12, X(33), 33), fill=INK, width=5 * S); d.line(q(X(12.5), 12.5, X(32), 32), fill=(226, 226, 232), width=int(2.6 * S))
        d.line(q(X(28), 36, X(36), 28), fill=INK, width=3 * S); d.line(q(X(33), 33, X(39), 39), fill=(140, 40, 30), width=3 * S)


def cart(d, q):
    d.polygon(q(10, 20, 38, 20, 35, 30, 13, 30), fill=(168, 116, 64), outline=INK, width=S)
    d.pieslice(q(12, 8, 36, 32), 180, 360, fill=(238, 224, 190), outline=INK, width=S)
    for x in (17, 31): d.ellipse(q(x - 5, 27, x + 5, 37), fill=(120, 80, 44), outline=INK, width=S); d.ellipse(q(x - 1.2, 30.8, x + 1.2, 33.2), fill=INK)


def dove(d, q):
    d.ellipse(q(15, 20, 33, 31), fill=(248, 246, 238), outline=INK, width=S); d.ellipse(q(29, 14, 37, 22), fill=(248, 246, 238), outline=INK, width=S)
    d.polygon(q(37, 17, 41, 18.5, 37, 20), fill=(226, 160, 60)); d.polygon(q(24, 24, 12, 8, 30, 20), fill=(248, 246, 238), outline=INK, width=S); d.polygon(q(16, 25, 6, 30, 16, 29), fill=(248, 246, 238), outline=INK, width=S)
    d.ellipse(q(33, 16, 34.4, 17.4), fill=INK)


def ring():
    """drawn round a place in red ink, by a hand that was in a hurry"""
    n = 64
    img = Image.new('RGBA', (n * S, n * S), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    pts = []
    for i in range(140):
        w = i / 120 * 2 * math.pi - 1.1
        r = 27.5 - 2.4 * i / 140 + math.sin(w * 3) * .5
        pts.append(((32 + math.cos(w) * r) * S, (32 + math.sin(w) * r * .92) * S))
    for i, (a, b) in enumerate(zip(pts, pts[1:])): d.line((*a, *b), fill=(166, 34, 22, 235), width=int(S * (1.9 + math.sin(i / 14) * .6)))
    img.resize((n, n), Image.LANCZOS).save(G / 'ring.png')


def treaty():
    n = 32
    img = Image.new('RGBA', (n * S, n * S), (0, 0, 0, 0)); d = ImageDraw.Draw(img); q = lambda *p: [v * S for v in p]
    edge, paper, fold = (84, 58, 34), (240, 224, 180), (214, 192, 142)
    d.rounded_rectangle(q(7, 5, 25, 27), S, fill=paper, outline=edge, width=S)
    for y in (3, 24): d.rounded_rectangle(q(4.5, y, 27.5, y + 5), 2.4 * S, fill=fold, outline=edge, width=S)
    for i, w in enumerate((12, 13, 10, 12)): d.line(q(10, 11 + i * 2.6, 10 + w, 11 + i * 2.6), fill=(128, 98, 66), width=S)
    d.polygon(q(14, 20, 12, 30, 15.4, 27.6, 17, 31, 18, 20), fill=(150, 34, 34), outline=edge, width=S // 2)
    d.ellipse(q(11.4, 16.6, 20, 25.2), fill=(190, 44, 40), outline=(96, 20, 20), width=S); d.ellipse(q(13.8, 19, 17.6, 22.8), outline=(236, 150, 130), width=S // 2)
    img.resize((n, n), Image.LANCZOS).save(R / 'textures/item/treaty.png')
    (R / 'items/treaty.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': 'dragon_realms:item/treaty'}}, indent=2) + '\n')
    (R / 'models/item/treaty.json').write_text(json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'dragon_realms:item/treaty'}}, indent=2) + '\n')


parchment()
for k in ('hamlet', 'big_hamlet', 'town', 'city', 'kingdom', 'inn'): ink(k, globals()['draw_' + k])
ring(); ink('swords', swords); ink('cart', cart); ink('dove', dove)
treaty()
sheet = Image.new('RGBA', (48 * 10 + 512, 512), (40, 36, 30, 255))
sheet.paste(Image.open(G / 'chart.png'), (0, 0))
for i, k in enumerate(('hamlet', 'big_hamlet', 'town', 'city', 'kingdom', 'inn', 'swords', 'cart', 'dove')): sheet.alpha_composite(Image.open(G / f'{k}.png'), (60 + i * 48 % 400, 80 + i // 8 * 60)); sheet.alpha_composite(Image.open(G / f'{k}.png').resize((144, 144), Image.LANCZOS), (520 + i % 3 * 150, 10 + i // 3 * 150))
sheet.alpha_composite(Image.open(R / 'textures/item/treaty.png').resize((64, 64), Image.NEAREST), (300, 300))
import sys
if len(sys.argv) > 1: sheet.save(sys.argv[1])
