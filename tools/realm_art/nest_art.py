"""python3 nest_art.py [picture to look at]: the Moses basket of a child, empty while one waits, with everything ready, and with somebody asleep in it."""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image
R = Path(__file__).resolve().parents[2]; sys.path.insert(0, str(R / 'tools/magic_art'))
import generate as g
A = R / 'realms/src/main/resources/assets/dragon_realms'
ramp = lambda s: np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in s.split()], float)
P = lambda *polys: g.shape(polys=list(polys)); D = lambda x, y, r: g.shape(dots=[(x, y, r)]); L = lambda pts, w: g.shape(lines=[(pts, w)])
WICKER = ramp('3a220e 6a4420 966634 bd8a4c dcb076 f4d8a6'); INSIDE = WICKER * 0.62; LINEN = ramp('8c8474 b0a894 d0c8b4 e6dfcc f6f1e2 ffffff'); BLANKET = ramp('2c4c5e 46738a 6699ae 8cbccc b4dce4 dcf4f6'); SKIN = ramp('7c4a34 a86e4e cc9068 e6b088 f4cca6 ffe4c6'); HAIR = ramp('2a180e 442a18 5e3c22 7a5230 966a42 b48658'); STAR = ramp('8c5a10 c08a20 e4b43c f8d868 fff0a8 fffbe0')
TUB = [(2.6, 15.4), (29.4, 15.4), (27, 27.6), (23.4, 30.6), (8.6, 30.6), (5, 27.6)]; HOOD = [(2.6, 16), (3, 9.4), (6.4, 4.2), (11.8, 2.4), (15.4, 4.2), (15.8, 16)]; HOLLOW = [(5.8, 16), (6.2, 10.4), (8.6, 7), (12, 5.8), (13.8, 8), (13.8, 16)]


def woven(im, where):
    """over and under"""
    j, i = np.mgrid[0:32, 0:32]; on = where & (im[..., 3] > 0); up = ((i // 3 + j // 2) % 2 == 0); t = np.where(up, 1.1, 0.86) * np.where(j % 2 == 0, 1.05, 0.93); im[on, :3] = np.clip(im[on, :3] * t[on][:, None], 0, 255); return im


def basket(state):
    q = [(P(HOOD), WICKER, 0.2), (P(HOLLOW), INSIDE, -0.6)]
    if state == 'baby': q += [(D(11.4, 13, 4.3), LINEN, 0.2), (D(12, 13.2, 3.2), SKIN, 0.5), (P([(9.4, 11.4), (12, 9.6), (14.8, 11.2), (14.2, 11.9), (12, 11), (9.8, 12.4)]), HAIR, 0.2)]
    else: q.append((P([(6.6, 13), (13.8, 12.4), (15, 16.4), (6, 16.4)]), LINEN, 0.4))
    # the blanket: folded over the rim when somebody is in it, lying smooth otherwise
    q += [(P([(13, 13.6), (20, 11.4), (27.4, 13.6), (28.6, 17), (12.4, 17)]), BLANKET, 0.4)] if state != 'wait' else [(P([(14, 14.6), (28, 14.6), (28.4, 17), (13.6, 17)]), INSIDE, -0.4)]
    q += [(P(TUB), WICKER, 0.1), (P([(1.8, 14.8), (30.2, 14.8), (30.2, 17.4), (1.8, 17.4)]), WICKER, 0.9)]
    if state != 'wait': q += [(P([(14, 14.4), (26, 14.4), (25.4, 21.4), (22.6, 20.4), (20, 21.8), (17.2, 20.4), (14.8, 21.4)]), BLANKET, 0.3), (P([(14, 14.4), (26, 14.4), (25.9, 16.4), (14.1, 16.4)]), LINEN, 0.6)]
    im = g.paint(q, 12); cloth = P([(14, 14.4), (26, 14.4), (25.4, 21.8), (14.8, 21.8)]) if state != 'wait' else D(-9, -9, 1); im = woven(im, (P(TUB) & ~cloth) | (P(HOOD) & ~P(HOLLOW) & ~D(12, 13, 4.4)))
    if state == 'baby':
        for x in (10, 11, 13, 14): im[13, x, :3] = (60, 36, 26)
        im[15, 12, :3] = (196, 96, 84); im[14, 10, :3] = im[14, 14, :3] = (240, 160, 140)
        # asleep
        z = g.paint([(L([(19, 3.4), (22.6, 3.4), (19, 7), (22.6, 7)], 1), LINEN, 1), (L([(24.6, 0.8), (27.4, 0.8), (24.6, 3.6), (27.4, 3.6)], 0.9), LINEN, 1)], 3); on = (z[..., 3] > 0) & (im[..., 3] == 0); im[on] = z[on]
    if state == 'ready':
        s = g.paint([(P([(22.6, 1), (24, 4.6), (27.8, 4.8), (24.8, 7.2), (25.8, 10.8), (22.6, 8.8), (19.4, 10.8), (20.4, 7.2), (17.4, 4.8), (21.2, 4.6)]), STAR, 0.6)], 4); on = s[..., 3] > 0; im[on] = s[on]
    return im


STATES = ('wait', 'ready', 'baby')
if __name__ == '__main__':
    ims = {s: Image.fromarray(np.clip(basket(s), 0, 255).astype(np.uint8), 'RGBA') for s in STATES}
    if len(sys.argv) > 1:
        W = Image.new('RGBA', (3 * 330, 380), (139, 139, 139, 255))
        for k, im in enumerate(ims.values()): W.alpha_composite(im.resize((320, 320), 0), (k * 330 + 5, 5)); W.alpha_composite(im, (k * 330 + 150, 335))
        W.save(sys.argv[1])
    for s, im in ims.items():
        im.save(A / f'textures/item/moses_basket_{s}.png', optimize=True); (A / f'models/item/moses_basket_{s}.json').write_text(json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dragon_realms:item/moses_basket_{s}'}}, indent=2) + '\n')
    model = lambda s: {'type': 'minecraft:model', 'model': f'dragon_realms:item/moses_basket_{s}'}
    (A / 'items/moses_basket.json').write_text(json.dumps({'model': {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'cases': [{'when': s, 'model': model(s)} for s in ('ready', 'baby')], 'fallback': model('wait')}}, indent=2) + '\n')
