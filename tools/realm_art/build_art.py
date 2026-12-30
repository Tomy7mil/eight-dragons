"""Model and texture of the portcullis of the cities."""
import json, random
from pathlib import Path
from PIL import Image
R = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms'


def write(path, data):
    p = R / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2) + '\n')


def texture():
    random.seed(7)
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            v = 62 + random.randint(-7, 7) + (10 if y < 2 or x < 2 else 0)
            rust = random.random() < 0.10
            img.putpixel((x, y), (v + (34 if rust else 0), v + (8 if rust else 2), v + (0 if rust else 8), 255))
    p = R / 'textures/block/portcullis.png'
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def box(a, b):
    return {'from': a, 'to': b, 'faces': {f: {'texture': '#iron'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}


def models():
    for name, low in (('portcullis', False), ('portcullis_bottom', True)):
        els = []
        for x in (1, 6.5, 12):
            els.append(box([x, 3 if low else 0, 6.5], [x + 3, 16, 9.5]))
            if low:
                els.append(box([x + 0.75, 0, 7.25], [x + 2.25, 3, 8.75]))
        for y in (4, 12):
            els.append(box([0, y, 7], [16, y + 2, 9]))
        write(f'models/block/{name}.json', {'ambientocclusion': False, 'textures': {'iron': 'dragon_realms:block/portcullis', 'particle': 'dragon_realms:block/portcullis'}, 'elements': els})
    write('blockstates/portcullis.json', {'variants': {f'axis={a},bottom={str(b).lower()}': {'model': f'dragon_realms:block/portcullis{"_bottom" if b else ""}', **({'y': 90} if a == 'z' else {})} for a in 'xz' for b in (False, True)}})


texture()
models()
