"""python3 people.py: paints every layer of the people into assets/dragon_realms/textures/people/<group>/<name>.png
python3 people.py sheet <out.png> [n]: a sheet of made up people, front and back, without the game."""
import sys
from pathlib import Path
import numpy as np
from PIL import Image
from people_lib import *
import people_faces as F, people_outfits as O

OUT = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/assets/dragon_realms/textures/people'
KINDS = ('skin', 'fur', 'scales', 'stone', 'bone', 'gills')


def dress(name, w, slim):
    L = Layer(slim)
    O.OUT[name][0](L, np.random.default_rng([len(name), sum(map(ord, name)), w]), w)
    return L


def hat(name):
    L = Layer()
    O.HATS[name](L, np.random.default_rng([3, sum(map(ord, name))]))
    return L


def everything():
    for s in (0, 1):
        for slim in (0, 1):
            for k in KINDS: yield f'body/{k}_{"mf"[s]}{"_slim" if slim else ""}', F.hide(s, slim, k)
        for n in range(10):
            yield f'face/{"mf"[s]}{n}', F.face(s, n)
        for n in range(4): yield f'face/kid_{"mf"[s]}{n}', F.kid(s, n)
        for k in KINDS[1:]:
            for n in range(3): yield f'face/{k}_{"mf"[s]}{n}', F.face(s, n * 3 + 1, k)
        for h in (F.HAIR_M, F.HAIR_F)[s]: yield f'hair/{h}', F.hair(h, s)
    for b in F.BEARDS[1:]: yield f'beard/{b}', F.beard(b)
    for n in O.OUT:
        for w in (0, 1):
            for slim in (0, 1): yield f'outfit/{n}_{"mf"[w]}{"_slim" if slim else ""}', dress(n, w, slim)
    for n in O.HATS: yield f'hat/{n}', hat(n)


# ---- a look at them
SKINS = [0xF0C8A0, 0xE0AC80, 0xC89068, 0xA87048, 0x7A4C30, 0x553220, 0xF6D8BC]
HAIRS = [0x2A2220, 0x4A3020, 0x7A5030, 0xB88848, 0xD8B878, 0x9A4422, 0x9A948C, 0xD8D4CC]
DYES = [0x7A3A2E, 0x3A5A7A, 0x5A6E3A, 0x8A6A3A, 0x6A4A6A, 0xB89868, 0x4A4A50, 0xA8A090, 0x2E5A50]
METALS = [0xC8A048, 0xB8BCC4]


def views(img, slim, has):
    """Front and back put together from the faces of the boxes."""
    k = U
    out = np.zeros(((40) * k, 48 * k, 4), np.uint8)
    probe = Layer(slim)
    aw = 3 if slim else 4

    def part(name, which, x, y, flip=False, height=None):
        px, py, w, h = probe.side(name, which)
        if height: h = height
        t = img[py:py + h, px:px + w]
        X, Y = int(x * k), int(y * k)
        d = out[Y:Y + h, X:X + w]
        m = t[..., 3] > 0
        d[m[:d.shape[0], :d.shape[1]]] = t[:d.shape[0], :d.shape[1]][m[:d.shape[0], :d.shape[1]]]
    sx, sy, sw, sh = Layer.flat(SKIRT)
    cx, cy, cw, ch = Layer.flat(CAPE)

    def blit(t, x, y):
        X, Y = int(x * k), int(y * k)
        m = t[..., 3] > 0
        out[Y:Y + t.shape[0], X:X + t.shape[1]][m] = t[m]
    for v, (s, ox) in enumerate((('front', 4), ('back', 28))):
        r, l = ('rarm', 'larm') if v == 0 else ('larm', 'rarm')
        rl, ll = ('rleg', 'lleg') if v == 0 else ('lleg', 'rleg')
        up = {'rarm': 'rsleeve', 'larm': 'lsleeve', 'rleg': 'rpants', 'lleg': 'lpants'}
        for a, b in ((0, 1),):
            for n, x, y in ((rl, ox + 4, 28), (ll, ox + 8, 28), ('body', ox + 4, 16), (r, ox + 4 - aw, 16), (l, ox + 12, 16)):
                part(n, s, x, y)
            for n, x, y in ((rl, ox + 4, 28), (ll, ox + 8, 28), (r, ox + 4 - aw, 16), (l, ox + 12, 16)): part(up[n], s, x, y)
            part('jacket', s, ox + 4, 16)
        if v == 0: blit(img[sy:sy + sh, sx + 8:sx + 24], ox + 4, 26)
        else:
            blit(img[sy:sy + sh, sx + 32:sx + 48], ox + 4, 26)
            blit(img[cy:cy + ch, cx:cx + cw], ox + 2, 16)
        part('head', s, ox + 4, 8), part('hat', s, ox + 4, 8)
        if 'beard' in has and v == 0: part('beard', s, ox + 5, 15)
        if v == 1:
            for p, x, y in (('mane', 4, 15), ('pony', 6.5, 14), ('bun', 6, 10)): part(p, s, ox + x, y)
        part('crown', s, ox + 4, 5), part('brim', s, ox + 2, 9)
        part('cone1', s, ox + 5, 2)
        part('cone2', s, ox + 6, 0)
    return out


def person(r, name=None):
    w = int(r.integers(0, 2))
    name = name or r.choice(list(O.OUT))
    slim = w == 1 or r.random() < .2
    ls = [F.hide(w, slim), F.face(w, int(r.integers(0, 10)))]
    hr = r.choice((F.HAIR_M, F.HAIR_F)[w])
    ls.append(F.hair(hr, w))
    if not w: ls.append(F.beard(r.choice(F.BEARDS)))
    ls.append(dress(name, w, slim))
    job = name.split('_')[0]
    hs = dict(farmer=['straw', 'felt', 'headscarf', 'cap', None], cook=['coif', 'cap', None], merchant=['beret', 'felt', 'turban', None], smith=['bandana', 'cap', None], miner=['helmet_lamp', 'cap'], mage=['wizard', 'hood', 'wizard'], tamer=['bandana', 'furcap', None], hunter=['hood', 'felt', 'hood'],
              priest=[None, 'cowl', 'wreath', 'zucchetto'], lord=['crown', 'circlet'], beggar=['rag', None], guard=['kettle', 'nasal', 'sallet', 'leafhelm', 'hornhelm'], knight=['sallet'])[job]
    h = r.choice(np.array(hs, object))
    if h: ls.append(hat(h))
    skin = int(r.choice(SKINS))
    lip = tuple(int((skin >> s & 255) * .55 + (0xB03A3A >> s & 255) * .45) for s in (16, 8, 0))
    colors = {SKIN: skin, HAIR: int(r.choice(HAIRS)), A: int(r.choice(DYES)), B: int(r.choice(DYES)), C: int(r.choice([0x6A4428, 0x4A3222, 0x8A6A48, 0x3A2E28])), EYE: int(r.choice([0x5A3A20, 0x3A7AB8, 0x4A8A4A, 0x7A7A80])), METAL: int(r.choice(METALS)), F.LIP: lip[0] << 16 | lip[1] << 8 | lip[2]}
    if name.startswith('priest_catholic_0'): colors[A], colors[B] = 0x26242A, 0x3A3840
    if name.startswith('priest_catholic_1'): colors[A], colors[B] = 0xF0ECE0, 0xF0ECE0
    if name.startswith('priest_satanic'): colors[A], colors[B] = 0x241E24, 0xA01E28
    if name.startswith('priest_old'): colors[A], colors[B] = 0x4E6A3C, 0x8A6A3A
    img = np.zeros((H, W, 4), np.uint8)
    for l in ls:
        for slot in range(9):
            m = (l.s == slot) & (l.a > 0)
            if m.any(): img[m, :3], img[m, 3] = (l.c[m] if slot == 0 else np.clip(shade(colors[slot], l.c[m][:, 0] / 255) * 255, 0, 255)), 255
    return img, slim


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == 'sheet':
        names, cells = list(O.OUT) if len(sys.argv) < 4 else sys.argv[3].split(','), []
        for i, n in enumerate(names * (1 if len(sys.argv) < 5 else int(sys.argv[4]))):
            img, slim = person(np.random.default_rng([i, 4]), n)
            cells.append(views(img, slim, 'beard'))
        cols = 8
        while len(cells) % cols: cells.append(np.zeros_like(cells[0]))
        sheet = np.concatenate([np.concatenate(cells[i:i + cols], 1) for i in range(0, len(cells), cols)], 0)
        bg = Image.new('RGBA', (sheet.shape[1], sheet.shape[0]), (112, 128, 118, 255))
        bg.alpha_composite(Image.fromarray(sheet))
        bg.resize((bg.width * 2, bg.height * 2), 0).save(sys.argv[2])
    else:
        n = 0
        for name, layer in everything():
            f = OUT / f'{name}.png'
            f.parent.mkdir(parents=True, exist_ok=True)
            Image.fromarray(layer.packed()).save(f, optimize=True)
            n += 1
        print(n, 'layers')
