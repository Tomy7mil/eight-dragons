"""python3 people_items.py: the broom, the mug, the hammer of the smith and the egg: pictures and models."""
import json
from pathlib import Path
import numpy as np
from PIL import Image
A = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms'
r = np.random.default_rng(4)


def col(c, v): return tuple(int(np.clip((c >> s & 255) * v, 0, 255)) for s in (16, 8, 0)) + (255,)


def stroke(img, a, b, w, c, taper=0):
    """A thick line lit from the upper left."""
    a, b = np.array(a, float), np.array(b, float)
    d = b - a
    L = np.hypot(*d)
    u, n = d / L, np.array([-d[1], d[0]]) / L
    for y in range(32):
        for x in range(32):
            p = np.array([x, y]) - a
            t, s = p @ u, p @ n
            half = w / 2 * (1 - taper * np.clip(t / L, 0, 1))
            if -.4 <= t <= L + .4 and abs(s) <= half:
                img[y, x] = col(c, .98 + .28 * s / max(.5, half) * (1 if n[1] < 0 else -1) + r.normal() * .05)


def outline(img):
    m = img[..., 3] > 0
    e = np.zeros_like(m)
    e[1:] |= m[:-1]
    e[:-1] |= m[1:]
    e[:, 1:] |= m[:, :-1]
    e[:, :-1] |= m[:, 1:]
    img[e & ~m] = (34, 24, 20, 255)
    return img


def save(name, img): (A / 'textures/item').mkdir(parents=True, exist_ok=True); Image.fromarray(img).save(A / f'textures/item/{name}.png')


def data(name, model):
    for d in ('items', 'models/item'): (A / d).mkdir(parents=True, exist_ok=True)
    (A / f'items/{name}.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': f'dragon_realms:item/{name}'}}, indent=2) + '\n')
    (A / f'models/item/{name}.json').write_text(json.dumps(model, indent=1) + '\n')


flat = lambda name, parent='handheld': {'parent': f'minecraft:item/{parent}', 'textures': {'layer0': f'dragon_realms:item/{name}'}}
# broom: a stick and a bundle of twigs
i = np.zeros((32, 32, 4), np.uint8)
stroke(i, (3, 28), (20, 11), 2.2, 0x8A6238)
for k in range(9):
    o = (k - 4) * .95
    stroke(i, (18.5 + o * .35, 12.5 + o * .35), (28.5 + o * .75 + r.normal() * .5, 2.5 + o * .75 + r.normal() * .5), 1.5, 0xD0A85A if k % 2 else 0xB08A42)
stroke(i, (18, 9.5), (22.5, 14), 1.6, 0x9A3A2E), stroke(i, (20.5, 7), (25, 11.5), 1.3, 0x9A3A2E)
save('broom', outline(i)), data('broom', flat('broom'))
# hammer of a smith
i = np.zeros((32, 32, 4), np.uint8)
stroke(i, (4, 27), (22, 9), 2.8, 0x7A5030)
stroke(i, (5, 26), (9, 22), 3.4, 0x4A3222)
stroke(i, (15.5, 3.5), (28, 16), 8, 0x8A909A)
stroke(i, (15, 3), (17.5, 5.5), 8.6, 0xB4BAC4), stroke(i, (26.5, 14.5), (28.5, 16.5), 8.6, 0xA4AAB4)
save('smith_hammer', outline(i)), data('smith_hammer', flat('smith_hammer'))
# mug: a solid one, of staves and two hoops, with froth
t = np.zeros((32, 32, 4), np.uint8)
for y in range(20):
    for x in range(24): t[y, x] = col(0x9A6A3E, (.86 if x % 6 == 0 else 1.05) + r.normal() * .06) if y not in (3, 4, 15, 16) else col(0x8E949E, (1.15 if y in (3, 15) else .85) + r.normal() * .04)
for y in range(20, 32):
    for x in range(12): t[y, x] = col(0xF6ECD0, 1 - .08 * ((x * 7 + y * 3) % 4 == 0) + r.normal() * .02)
    for x in range(12, 24): t[y, x] = col(0x7A5230, 1 + r.normal() * .06)
    for x in range(24, 32): t[y, x] = col(0x8E949E, 1 + r.normal() * .06)
save('mug', t)
side = lambda u0, v0, u1, v1: {'uv': [u0, v0, u1, v1], 'texture': '#t'}
body = {'from': [5, 0, 5], 'to': [11, 8, 11], 'faces': {f: side(0, 0, 6, 10) for f in ('north', 'south', 'east', 'west')} | {'down': side(6, 10, 12, 16), 'up': side(0, 10, 6, 16)}}
froth = {'from': [5.4, 7.6, 5.4], 'to': [10.6, 9.2, 10.6], 'faces': {f: side(0, 10, 6, 12) for f in ('north', 'south', 'east', 'west')} | {'up': side(0, 10, 6, 16)}}
bar = lambda a, b: {'from': a, 'to': b, 'faces': {f: side(12, 10, 14, 14) for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
data('mug', {'textures': {'t': 'dragon_realms:item/mug', 'particle': 'dragon_realms:item/mug'}, 'elements': [body, froth, bar([7.4, 6, 2.6], [8.6, 7, 5]), bar([7.4, 1.6, 2.6], [8.6, 2.6, 5]), bar([7.4, 2.6, 2.6], [8.6, 6, 3.6])],
             'gui_light': 'side', 'display': {'thirdperson_righthand': {'rotation': [0, 180, 0], 'translation': [0, 2.2, 0], 'scale': [.62, .62, .62]}, 'thirdperson_lefthand': {'rotation': [0, 180, 0], 'translation': [0, 2.2, 0], 'scale': [.62, .62, .62]},
                                              'firstperson_righthand': {'rotation': [0, 20, 0], 'translation': [0, 3, 0], 'scale': [.6, .6, .6]}, 'firstperson_lefthand': {'rotation': [0, 20, 0], 'translation': [0, 3, 0], 'scale': [.6, .6, .6]},
                                              'ground': {'translation': [0, 3, 0], 'scale': [.5, .5, .5]}, 'gui': {'rotation': [25, 215, 0], 'translation': [0, 2.2, 0], 'scale': [1.15, 1.15, 1.15]}, 'fixed': {'translation': [0, 2, 0], 'scale': [.9, .9, .9]}}})
# a book that is being read
t = np.zeros((32, 32, 4), np.uint8)
for y in range(16):
    for x in range(12):
        t[y, x] = col(0xF0E6CC, 1 - .10 * (x > 10) + r.normal() * .015)
        if 1 < y < 14 and y % 2 == 0 and 1 < x < 10 - (y % 6 == 4) * 3: t[y, x] = col(0x6A5A48, 1.05)
    for x in range(12, 24): t[y, x] = col(0x6A2A26, (1.25 if x in (13, 22) or y in (1, 14) else 1) + r.normal() * .05)
t[16:20, :8] = col(0xDCCFAE, 1)
save('open_book', t)
half = lambda sx, a: [{'from': [min(8, 8 + sx * 5.6), 3.6, 8], 'to': [max(8, 8 + sx * 5.6), 12.4, 8.6], 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': a}, 'faces': {f: side(6, 0, 12, 8) for f in ('north', 'south')} | {f: side(6, 0, 7, 8) for f in ('east', 'west', 'up', 'down')}},
                     {'from': [min(8, 8 + sx * 5.2), 4, 7.3], 'to': [max(8, 8 + sx * 5.2), 12, 8], 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': a}, 'faces': {'north': side(0, 0, 6, 8)} | {f: side(0, 8, 4, 10) for f in ('east', 'west', 'up', 'down')}}]
hand = {'rotation': [0, 180, 0], 'translation': [-3.4, 1.4, 1], 'scale': [.72, .72, .72]}
data('open_book', {'textures': {'t': 'dragon_realms:item/open_book', 'particle': 'dragon_realms:item/open_book'}, 'elements': half(1, 22.5) + half(-1, -22.5), 'display': {'thirdperson_righthand': hand, 'thirdperson_lefthand': hand, 'ground': {'scale': [.5, .5, .5]}, 'gui': {'rotation': [20, 160, 0]}}})
# egg: somebody with a hood
i = np.zeros((32, 32, 4), np.uint8)
y, x = np.mgrid[0:32, 0:32]
q = ((x - 15.5) / (9.4 + .06 * (y - 16))) ** 2 + ((y - 16.5) / 12.6) ** 2
for yy in range(32):
    for xx in range(32):
        if q[yy, xx] < 1: i[yy, xx] = col(0x7A3A34 if yy > 17 or (xx - 15.5) ** 2 / 40 + (yy - 14) ** 2 / 34 > 1 else 0xE0B088, 1.14 - .3 * q[yy, xx] - .012 * (xx - 12) + r.normal() * .03)
for xx in (12, 13, 18, 19): i[13:15, xx] = (40, 34, 40, 255)
i[17:19, 7:25][i[17:19, 7:25][..., 3] > 0] = col(0xD0A048, 1)
save('citizen_spawn_egg', outline(i)), data('citizen_spawn_egg', flat('citizen_spawn_egg', 'generated'))
