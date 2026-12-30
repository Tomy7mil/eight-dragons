"""The five ways of the pick, as small white pictures that the panel tints: python3 orders_art.py [sheet.png]"""
import math, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms/textures/gui/orders'
OUT.mkdir(parents=True, exist_ok=True)
S, K = 32, 8


def new():
    im = Image.new('L', (S * K, S * K), 0)
    return im, ImageDraw.Draw(im)


def line(d, *p, w=3.0, a=255):
    p = [(x * K, y * K) for x, y in p]
    d.line(p, fill=a, width=int(w * K), joint='curve')
    for x, y in (p[0], p[-1]): d.ellipse((x - w * K / 2, y - w * K / 2, x + w * K / 2, y + w * K / 2), fill=a)


def arrow(d, a, b, w=3.0, head=6.5):
    line(d, a, b, w=w)
    t = math.atan2(b[1] - a[1], b[0] - a[0])
    for s in (2.45, -2.45): line(d, b, (b[0] + math.cos(t + s) * head, b[1] + math.sin(t + s) * head), w=w)


def flat(d):
    line(d, (4, 6), (28, 6), w=1.6, a=120); line(d, (4, 26), (28, 26), w=1.6, a=120)
    arrow(d, (5, 16), (26, 16))


def down(d):
    line(d, (6, 5), (6, 28), w=1.6, a=120); line(d, (26, 5), (26, 28), w=1.6, a=120)
    arrow(d, (16, 5), (16, 26))


def up(d):
    line(d, (6, 4), (6, 27), w=1.6, a=120); line(d, (26, 4), (26, 27), w=1.6, a=120)
    arrow(d, (16, 27), (16, 6))


def steps_down(d):
    line(d, (3, 13), (9, 13), (9, 19), (15, 19), (15, 25), (21, 25), (21, 30), w=1.8, a=130)
    arrow(d, (10, 5), (27, 22))


def steps_up(d):
    line(d, (4, 29), (10, 29), (10, 23), (16, 23), (16, 17), (22, 17), (22, 11), (28, 11), w=1.8, a=130)
    arrow(d, (4, 21), (20, 5))


if __name__ == '__main__':
    sheet = Image.new('RGBA', (5 * 40, 40), (34, 26, 20, 255))
    for i, draw in enumerate((flat, down, up, steps_down, steps_up)):
        im, d = new()
        draw(d)
        a = im.resize((S, S), Image.LANCZOS)
        out = Image.merge('RGBA', (Image.new('L', (S, S), 255),) * 3 + (a,))
        out.save(OUT / f'{draw.__name__}.png')
        sheet.alpha_composite(out, (i * 40 + 4, 4))
    if len(sys.argv) > 1: sheet.resize((1000, 200), Image.NEAREST).save(sys.argv[1])
