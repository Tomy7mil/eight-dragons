"""python3 vida_items.py: the letter of recommendation: picture and model."""
import json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
A = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms'
r = np.random.default_rng(7)


def data(name):
    (A / f'items/{name}.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': f'dragon_realms:item/{name}'}}, indent=2) + '\n')
    (A / f'models/item/{name}.json').write_text(json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dragon_realms:item/{name}'}}, indent=1) + '\n')


def letter():
    S = 8
    im = Image.new('RGBA', (32 * S, 32 * S))
    d = ImageDraw.Draw(im)
    q = lambda *p: [(x * S, y * S) for x, y in p]
    # a folded sheet, seen a bit from the side, with its flap and a seal of wax on a ribbon
    d.polygon(q((3, 11), (25, 5), (29, 20), (7, 26)), fill=(236, 220, 180, 255))
    d.polygon(q((3, 11), (25, 5), (17.5, 16.5)), fill=(247, 236, 204, 255))
    d.line(q((3, 11), (17.5, 16.5), (25, 5)), fill=(176, 146, 96, 255), width=int(.7 * S))
    d.line(q((7, 26), (13, 15.5)), fill=(206, 184, 138, 255), width=int(.5 * S))
    d.line(q((29, 20), (20, 13.2)), fill=(206, 184, 138, 255), width=int(.5 * S))
    d.polygon(q((15.5, 18), (18, 17.5), (19.6, 26.5), (17.6, 25.4), (15.8, 27.4)), fill=(150, 34, 34, 255))
    d.ellipse([(17.2 - 3.6) * S, (15.8 - 3.6) * S, (17.2 + 3.6) * S, (15.8 + 3.6) * S], fill=(176, 36, 34, 255))
    d.ellipse([(16.6 - 2.2) * S, (15.1 - 2.2) * S, (16.6 + 2.2) * S, (15.1 + 2.2) * S], fill=(214, 72, 58, 255))
    a = np.asarray(im.resize((32, 32), Image.BOX)).astype(float)
    m = a[..., 3] > 110
    a[..., :3] *= (1 + r.normal(size=(32, 32, 1)) * .03)
    out = np.zeros((32, 32, 4), np.uint8)
    out[m, :3] = np.clip(a[m, :3], 0, 255)
    out[m, 3] = 255
    e = np.zeros_like(m)
    e[1:] |= m[:-1]; e[:-1] |= m[1:]; e[:, 1:] |= m[:, :-1]; e[:, :-1] |= m[:, 1:]
    out[e & ~m] = (64, 42, 28, 255)
    Image.fromarray(out).save(A / 'textures/item/recommendation_letter.png')


letter(), data('recommendation_letter')
