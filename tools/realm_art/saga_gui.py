"""Frames, crests and lights of the sheet of people (client/SagaScreen): python3 saga_gui.py"""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
OUT = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms/textures/gui/saga'
OUT.mkdir(parents=True, exist_ok=True)
S = 8  # drawn that many times larger and made smaller afterwards


def shape(kind, size, inset):
    c, r, a = size / 2, size / 2 - inset, []
    if kind == 'circle': return None
    if kind == 'octagon': a = [(np.pi / 8 + i * np.pi / 4, r * 1.04) for i in range(8)]
    if kind == 'star': a = [(-np.pi / 2 + i * np.pi / 8, r if i % 2 == 0 else r * 0.8) for i in range(16)]
    return [(c + np.cos(t) * q, c + np.sin(t) * q) for t, q in a]


def fill(d, kind, size, inset, color):
    p = shape(kind, size, inset)
    d.ellipse([inset, inset, size - inset, size - inset], fill=color) if p is None else d.polygon(p, fill=color)


def frame(name, kind, metal, ground, glow=None, n=48):
    big = n * S
    im = Image.new('RGBA', (big, big))
    if glow:
        g = Image.new('RGBA', (big, big))
        fill(ImageDraw.Draw(g), kind, big, 3 * S, glow + (190,))
        im = Image.alpha_composite(im, g.filter(ImageFilter.GaussianBlur(2.2 * S)))
    d = ImageDraw.Draw(im)
    dark, mid, light = metal
    fill(d, kind, big, 4 * S, (18, 12, 10, 255))
    fill(d, kind, big, 5 * S, dark + (255,))
    fill(d, kind, big, 6 * S, mid + (255,))
    fill(d, kind, big, 8.5 * S, dark + (255,))
    fill(d, kind, big, 9.5 * S, ground[0] + (255,))
    a = np.asarray(im).astype(float)
    y, x = np.mgrid[0:big, 0:big] / big
    m = Image.new('L', (big, big)); fill(ImageDraw.Draw(m), kind, big, 9.5 * S, 255)
    inner = np.asarray(m)[..., None] / 255.0
    # the ground is lighter towards the middle; the metal catches the light from above on the left
    r = np.sqrt((x - .5) ** 2 + (y - .42) ** 2)[..., None]
    g0, g1 = np.array(ground[0]), np.array(ground[1])
    deep = g1 * np.clip(1 - r * 2.6, 0, 1) + g0 * np.clip(r * 2.6, 0, 1)
    ring = np.asarray(Image.new('L', (1, 1)))
    m2 = Image.new('L', (big, big)); dd = ImageDraw.Draw(m2); fill(dd, kind, big, 6 * S, 255); fill(dd, kind, big, 8.5 * S, 0)
    rim = np.asarray(m2)[..., None] / 255.0
    shine = np.clip(1.25 - (x + y)[..., None] * 0.95, 0, 1)
    metalc = np.array(light) * shine + np.array(dark) * (1 - shine) * 0.55 + np.array(mid) * (1 - shine) * 0.45
    a[..., :3] = a[..., :3] * (1 - rim) + metalc * rim
    a[..., :3] = a[..., :3] * (1 - inner) + deep * inner
    Image.fromarray(np.clip(a, 0, 255).astype('uint8')).resize((n, n), Image.LANCZOS).save(OUT / f'{name}.png')


GOLD, IRON, DULL = ((96, 62, 22), (196, 146, 62), (255, 226, 148)), ((52, 46, 46), (112, 102, 98), (176, 164, 156)), ((34, 30, 32), (62, 56, 58), (86, 78, 80))
for kind, name in (('circle', 'knack'), ('octagon', 'feat'), ('star', 'crown')):
    frame(f'{name}_known', kind, GOLD, ((44, 26, 16), (126, 74, 30)), (255, 190, 80))
    frame(f'{name}_open', kind, IRON, ((26, 22, 26), (74, 62, 66)))
    frame(f'{name}_shut', kind, DULL, ((16, 13, 16), (30, 26, 30)))

# soft light, to be coloured
n = 64
y, x = np.mgrid[0:n, 0:n]
r = np.sqrt((x - n / 2 + .5) ** 2 + (y - n / 2 + .5) ** 2) / (n / 2)
a = np.zeros((n, n, 4), 'uint8'); a[..., :3] = 255; a[..., 3] = (np.clip(1 - r, 0, 1) ** 1.8 * 255).astype('uint8')
Image.fromarray(a).save(OUT / 'light.png')
# a gem for each rank: full and empty, 16x8
im = Image.new('RGBA', (16 * S, 8 * S)); d = ImageDraw.Draw(im)
for i, (edge, face, top) in enumerate((((90, 56, 14, 255), (255, 200, 84, 255), (255, 244, 196, 255)), ((30, 26, 28, 255), (70, 62, 64, 255), (92, 84, 86, 255)))):
    ox = i * 8 * S
    q = lambda k: [(ox + 4 * S, k), (ox + 8 * S - k, 4 * S), (ox + 4 * S, 8 * S - k), (ox + k, 4 * S)]
    d.polygon(q(0.4 * S), fill=edge); d.polygon(q(1.5 * S), fill=face)
    d.polygon([(ox + 4 * S, 1.6 * S), (ox + 5.4 * S, 3.4 * S), (ox + 2.6 * S, 3.4 * S)], fill=top)
im.resize((16, 8), Image.LANCZOS).save(OUT / 'gem.png')
print('ok')
