"""The holy books while somebody reads them: open, with their own covers and pages. python3 faith_books.py (after faith_data.py, whose items it completes)"""
import json
from pathlib import Path
import numpy as np
from PIL import Image
R = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms'
I = 'dragon_realms:item/'
hexed = lambda h: np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)

# cover, its trim, paper, ink, first letter and drawing of the page
BOOKS = {
    'prayer_book': ('743a22', 'e0b44c', 'f2e8cc', '6a5438', 'b0262a', ['...g...', '...g...', '.ggggg.', '...g...', '...g...', '...g...', '...g...'], {'g': 'c8962e'}),
    'black_grimoire': ('2c2028', '7a1c20', 'cdbd9e', '4a1a1a', 'c82a1a', ['r.....r', '.r...r.', 'rrrrrrr', '.r.r.r.', '..rrr..', '..r.r..', '...r...'], {'r': 'a01e1a'}),
    'book_of_songs': ('3a5626', 'a8b46a', 'e6e2c0', '4a5a34', '3a7a34', ['...b...', '..bbb..', '.b.b.b.', '...b...', '.bbbbb.', '...b...', '...b...'], {'b': '4a7a3a'}),
}


def paint(name):
    cover, trim, paper, ink, first, drawing, pal = BOOKS[name]
    r = np.random.default_rng(7)
    t = np.zeros((32, 32, 4), np.uint8)
    def put(x, y, c, k=1.0): t[y, x] = (*np.clip(hexed(c) * k, 0, 255).astype(int), 255)
    for y in range(16):
        for x in range(12):
            put(x, y, paper, 1 - .12 * (x > 10) - .05 * (y in (0, 15)) + r.normal() * .012)
            # lines of writing under the drawing
            if y in (10, 12, 14) and 1 < x < 10 - 2 * (y == 14): put(x, y, ink, 1.05 + r.normal() * .08)
        for x in range(12, 24): put(x, y, trim if x in (13, 22) or y in (1, 14) else cover, 1 + r.normal() * .05)
    for y, row in enumerate(drawing):
        for x, k in enumerate(row):
            if k in pal: put(x + 2, y + 1, pal[k])
    put(1, 10, first), put(2, 10, first), put(1, 11, first)
    for y in range(16, 20):
        for x in range(8): put(x, y, paper, .86 + .1 * (y % 2))
    Image.fromarray(t).save(R / f'textures/item/{name}_open.png')


side = lambda u0, v0, u1, v1: {'uv': [u0, v0, u1, v1], 'texture': '#t'}


def half(sx, a):
    turn = {'origin': [8, 8, 8], 'axis': 'y', 'angle': a}
    page = side(0, 0, 6, 8) if sx < 0 else side(6, 0, 0, 8)
    return [{'from': [min(8, 8 + sx * 5.8), 3.4, 8], 'to': [max(8, 8 + sx * 5.8), 12.6, 8.6], 'rotation': turn, 'faces': {f: side(6, 0, 12, 8) for f in ('north', 'south')} | {f: side(6, 0, 7, 8) for f in ('east', 'west', 'up', 'down')}},
            {'from': [min(8, 8 + sx * 5.3), 3.9, 7.1], 'to': [max(8, 8 + sx * 5.3), 12.1, 8], 'rotation': turn, 'faces': {'north': page} | {f: side(0, 8, 4, 10) for f in ('east', 'west', 'up', 'down')}}]


for name in BOOKS:
    paint(name)
    hand = {'rotation': [0, 180, 0], 'translation': [-3.4, 1.4, 1], 'scale': [.72, .72, .72]}      # to the middle, between both hands
    (R / f'models/item/{name}_open.json').write_text(json.dumps({'textures': {'t': f'{I}{name}_open', 'particle': f'{I}{name}_open'}, 'elements': half(1, 22.5) + half(-1, -22.5),
                                                                  'display': {'thirdperson_righthand': hand, 'thirdperson_lefthand': hand, 'firstperson_righthand': hand, 'firstperson_lefthand': hand}}, indent=2) + '\n')
    p = R / f'items/{name}.json'
    item = json.loads(p.read_text())
    case = item['model']['cases'][0]
    closed = case['model']['on_false'] if case['model']['type'] == 'minecraft:condition' else case['model']
    case['model'] = {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_true': {'type': 'minecraft:model', 'model': f'{I}{name}_open'}, 'on_false': closed}
    p.write_text(json.dumps(item, indent=2, ensure_ascii=False) + '\n')
print(len(BOOKS), 'books')
