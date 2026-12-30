"""The small pictures of the light and the archer's armours. Those of a dragon are the old picture of its heavy armour with little taken away and little put on: no sleeves, an open face, a belt; a strap, a hood. The others follow the same shapes: sixteen dots a side, from the front, both halves alike. python3 icons16.py <picture to look at>"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image
ROOT = Path(__file__).resolve().parents[2]; OUT = ROOT / 'arsenal/src/main/resources/assets/dragon_arsenal/textures/item'
IAF = ROOT / 'iceandfire/src/main/resources/assets/iceandfire/textures/item'; ELE = ROOT / 'elements/src/main/resources/assets/iceandfire/textures/item'
PIECES = ('helmet', 'chestplate', 'leggings', 'boots')
rgb = lambda s: [np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)]) for c in s.split()]
B, b, n, t = rgb('2a1a10 573722 7a5232 a0764a'); K = rgb('0c0b0e')[0]; W, V = rgb('ece8dc a59f92')
# the left half of the pictures; the right one is its mirror. o line, 1-4 dark to bright, B b n t leather, g G the stone, k shade
HALF = dict(
    light_helmet='........ ........ .....ooo ....o444 ...o4433 ...o4333 ..oo3333 ..o44443 ..o222gG ..o33okk ..o33okk ..o32okk ..o22okk ...ooo.. ........ ........',
    light_chestplate='........ ........ ...ooo.. ..o444o. ..o4433o ..o44333 ..oo4333 ...o4333 ...o3333 ...o3332 ...BnttG ...Bbnng ...o3322 ...o2221 ....oooo ........',
    light_leggings='........ ........ ...BBBBB ...Bnttg ...o4433 ...o4332 ...o433o ...o433o ...o432o ...o332o ...Bnnb. ...Bnbb. ...BBBB. ........ ........ ........',
    light_boots='........ ........ ........ ...BBB.. ...Btn.. ...Bnb.. ...o43.. ...o43o. ...o33o. ..o433o. .o4333o. .o3222o. .oooooo. ........ ........ ........',
    archer_hood='........ .......o .....oo4 ....o443 ...o4433 ..o443gG ..o43okk .o44okkk .o43okkk .o43okkk .o433okk .oo433ok o44332oo o3333222 .oo22211 ...ooooo',
    archer_chestplate='........ ........ ...ooo.. ..o444o. .o44433o .o443333 o4433333 o33o3333 .oo.o333 ....o332 ...Bnttg ...Bbnnb ..o43322 ..o33221 ..oooooo ........',
    archer_leggings='........ ........ ...BBBBB ...Bnttg ...o4433 ...o4332 ...Btnno ...Bnbbo ...o432o ...o332o ...o332o ...o222o ...oooo. ........ ........ ........',
    archer_boots='........ ........ ...ooo.. ...o44o. ...o33o. ...BBBB. ...Btnb. ...Bnbb. ...BgGB. ...Bnbb. ..o433o. .o4333o. .o3222o. .oooooo. ........ ........')
CREST = dict(knob=[(7, 1, 'o'), (6, 1, 'o'), (7, 2, '4'), (6, 2, 'o')], ridge=[(7, 0, 'o'), (7, 1, '4'), (6, 1, 'o'), (7, 2, '4'), (7, 3, '4')], sun=[(3, 1, 'G'), (3, 2, '4'), (4, 2, 'o'), (5, 1, '4'), (7, 0, 'G'), (7, 1, '4')], shard=[(4, 1, '4'), (4, 2, '3'), (3, 3, 'o'), (6, 0, '4'), (6, 1, '4'), (7, 1, '3')],
             horns=[(1, 1, 'y'), (1, 2, 'y'), (2, 3, 'y'), (2, 4, 'x'), (1, 3, 'x'), (3, 4, 'x')])


def mirrored(name, five, stone, horn, crest=None):
    rows = HALF[name].split(); a = np.zeros((16, 16, 4), np.uint8); pal = {'o': five[0], **{str(i): five[i] for i in (1, 2, 3, 4)}, 'B': B, 'b': b, 'n': n, 't': t, 'g': stone[0], 'G': stone[1], 'k': K, 'x': horn[0], 'y': horn[1]}
    put = [(x, y, c) for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.'] + (CREST[crest] if crest else [])
    for x, y, c in put: a[y, x] = (*pal[c], 255); a[y, 15 - x] = (*pal['3' if c == '4' else c], 255)
    return a


def tones(*files):
    """the line and four tones of an old picture"""
    p = np.concatenate([np.asarray(Image.open(f).convert('RGBA'))[:16, :16].reshape(-1, 4) for f in files]); p = p[p[:, 3] > 200][:, :3].astype(float); p = p[np.argsort(p @ (0.3, 0.59, 0.11))]; m = len(p)
    pick = lambda q, w: np.median(p[int(m * q):max(int(m * w), int(m * q) + 1)], axis=0); return [pick(0, 0.12), pick(0.26, 0.4), pick(0.45, 0.62), pick(0.66, 0.84), pick(0.9, 1)]


def dot(a, x, y, c): a[y, x] = (*np.clip(c, 0, 255).astype(np.uint8), 255)


def belt(a, y, stone):
    """leather round the waist, where the picture has something"""
    on = [x for x in range(16) if a[y, x, 3] or a[y + 1, x, 3]]; l, r = min(on), max(on)
    for x in range(l, r + 1): dot(a, x, y, B if x in (l, r) else t if x < 7 else n); dot(a, x, y + 1, B if x in (l, r) else n if x < 7 else b)
    for x in (7, 8): dot(a, x, y, stone[1]); dot(a, x, y + 1, stone[0])


def edge(a, line):
    """a dark line where something was cut away"""
    on = a[..., 3] > 0; p = np.pad(on, 1); open_ = ~(p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]); return on & open_


def strap(a, line):
    """from the right shoulder down to the left hip, with the ends of two arrows behind the shoulder"""
    for y in range(3, 11):
        x = 11 - int((y - 3) * 0.95 + 0.5)
        for k, c in ((0, t), (1, b)):
            if a[y, x + k, 3]: dot(a, x + k, y, c)
    for x, y, c in ((12, 0, W), (12, 1, V), (14, 0, W), (13, 1, W), (13, 2, V)):
        if not a[y, x, 3]: dot(a, x, y, c)


def hooded(five, stone, cloth, steel):
    """a hood of the very colours of the old picture: its ribs or its scales, and its brighter rim"""
    a = mirrored('archer_hood', five, stone, rgb(HORN)); rows = HALF['archer_hood'].split(); full = [r + r[::-1] for r in rows]
    p = cloth[..., :3].astype(float); lum = p @ (0.3, 0.59, 0.11); on = cloth[..., 3] > 200; line = lum[on].min() + 0.24 * (np.quantile(lum[on], 0.95) - lum[on].min())
    if steel:                                                       # the columns of the leggings, and the edge above them
        cols = [np.median(p[5:9, x][on[5:9, x] & (lum[5:9, x] > line)], axis=0) for x in range(4, 12) if (on[5:9, x] & (lum[5:9, x] > line)).any()]
        rim = np.median(p[on & (np.arange(16)[:, None] <= 3) & (lum > line)], axis=0) if (on & (np.arange(16)[:, None] <= 3) & (lum > line)).any() else five[4]
    for y in range(16):
        for x in range(16):
            c = full[y][x]
            if c not in '1234': continue
            if steel: col = cols[x % len(cols)] * (1 if c in '34' else 0.8)
            else: col = five[int(c)]
            edge_ = y and full[y - 1][x] == 'o' and y < 6
            dot(a, x, y, rim if steel and edge_ else col)
    return a


def dragon(old, kind, piece, steel, stone, five, horn, legs=None):
    a = old.copy(); line = five[0]
    if piece == 'chestplate':
        if steel: a[11:, :3] = 0; a[11:, 13:] = 0; a[13:, 3:13] = 0; belt(a, 11, stone)
        else: belt(a, 11, stone)
        if kind == 'light':
            before = edge(a, line); c = 2 if steel else 3; a[:10, :c] = 0; a[:10, 16 - c:] = 0
            for y, x in zip(*np.where(edge(a, line) & ~before)): dot(a, x, y, line)
        else: strap(a, line)
    elif piece == 'helmet':
        if kind == 'archer': return hooded(five, stone, old if not steel else legs, steel)
        top = 7 if steel else 8                                         # the mask comes off: an open face with a brow and two cheeks
        a[top:, 5:11] = 0; a[13 if not steel else 12:, :] = 0
        for y in range(top, 13 if not steel else 12):
            for x in (5, 10): dot(a, x, y, line)
            for x in range(6, 10): dot(a, x, y, K)
        for x in range(5, 11): dot(a, x, top, line)
        for x in (7, 8): dot(a, x, top - 1, stone[1] if x == 7 else stone[0])
    elif piece == 'leggings':
        on = np.where(a[..., 3].any(1))[0]; y = on[0]; belt(a, y, stone); rows = range(on[-1] - 1, on[-1] + 1) if kind == 'light' else range(y + 4, y + 6)
        for r in rows:
            for x in range(16):
                if a[r, x, 3]: dot(a, x, r, B if (x == 0 or not a[r, x - 1, 3] or x == 15 or not a[r, x + 1, 3]) else t if (r == rows[0] and x < 8) else n if r == rows[0] or x < 8 else b)
    else:
        on = np.where(a[..., 3].any(1))[0]; y = on[0] + (0 if kind == 'light' else 2)
        for r in range(y, y + (2 if kind == 'light' else 3)):
            for x in range(16):
                if a[r, x, 3]: dot(a, x, r, B if (not a[r, x - 1, 3] or not a[r, x + 1, 3]) else (t, n, b)[r - y])
        if kind == 'archer':
            for x in (4, 11): dot(a, x, y + 1, stone[1]) if a[y + 1, x, 3] else None
    return a


SKINS = dict(fire='red', ice='blue', lightning='electric', water='abyssal', plant='verdant', earth='granite', wind='cirrus', arcane='midnight')
GLOWS = dict(fire='ff9a2e ffe07a', ice='7fe3ff e6fbff', lightning='b98cff f0dcff', water='2fd0c8 b4fff4', plant='8fdc4a e4ff9e', earth='f0a63c ffe2a0', wind='8fd8f4 ffffff', arcane='d66cff ffd2ff')
HORN = '8d8a79 d8d3bb'
METALS = dict(leather=('3a2314 6b4326 8a5a34 a9733f c89458', 'b88a3a f0cf7a', None), copper=('4a2115 96482c bd6240 dc8258 f6b48c', 'a8472a ffc79c', 'knob'), iron=('33363a 7a7f84 a3a8ac cacdd0 f4f6f7', '4f79a8 b8dcf6', 'ridge'), gold=('5a3208 b87612 e0a31c fbd038 fff49a', 'c22c2c ff8a74', 'sun'),
              diamond=('0c3a40 1f8f8c 34bdb2 62e2d4 c8fff4', '2a62c8 9ad0ff', 'shard'), netherite=('17141a 312d35 423d46 5a545e 80788a', 'c8901e ffd972', 'horns'), aetherite=('161e44 34478e 4c64b4 6c88d6 b0c6fa', '58cfe8 d8fbff', 'horns'))
NAMES = {'iron': 'scout', 'diamond': 'shade'}


def every():
    out = {}
    for m, (five, stone, crest) in METALS.items():
        five, stone = rgb(five), rgb(stone); horn = stone if m in ('netherite', 'aetherite') else rgb(HORN)
        for p in PIECES:
            out[f'{NAMES.get(m, m + "_light")}_{p}'] = mirrored(f'light_{p}', five, stone, horn, crest if p == 'helmet' else None)
            a = mirrored('archer_hood' if p == 'helmet' else f'archer_{p}', five, stone, horn); out[f'{m}_archer_{p}'] = a
            if p == 'chestplate': strap(a, five[0])
    at = lambda f: next(d / f for d in (IAF, ELE) if (d / f).exists()); old = lambda f: np.asarray(Image.open(at(f)).convert('RGBA'))[:16, :16].copy()
    for e, skin in SKINS.items():
        for name, one, two, steel in ((f'dragonsteel_{e}', 'mail', 'archer_mail', True), (f'armor_{skin}', 'hide', 'archer_hide', False)):
            five = tones(at(f'{name}_chestplate.png'), at(f'{name}_leggings.png'))
            for p in PIECES:
                for kind, end in (('light', one), ('archer', two)): out[f'{e}_{end}_{p}'] = dragon(old(f'{name}_{p}.png'), kind, p, steel, rgb(GLOWS[e]), five, rgb(HORN), old(f'{name}_leggings.png'))
    return out


if __name__ == '__main__':
    al = every()
    if len(sys.argv) > 1:
        old = {}; at = lambda f: next(d / f for d in (IAF, ELE) if (d / f).exists()); z = 64
        rows = [[f'{NAMES.get(m, m + "_light")}', f'{m}_archer', None] for m in METALS] + [[f'{e}_mail', f'{e}_archer_mail', f'dragonsteel_{e}'] for e in SKINS] + [[f'{e}_hide', f'{e}_archer_hide', f'armor_{s}'] for e, s in SKINS.items()]
        im = Image.new('RGB', (3 * (4 * (z + 4) + 18), len(rows) * (z + 6)), (139, 139, 139))
        for i, (one, two, heavy) in enumerate(rows):
            for j, s in enumerate((heavy, one, two)):
                for k, p in enumerate(PIECES):
                    if s is None: continue
                    a = Image.open(at(f'{s}_{p}.png')).convert('RGBA').crop((0, 0, 16, 16)) if j == 0 else Image.fromarray(al[f'{s}_{p}']); a = a.resize((z, z), 0); im.paste(a, (j * (4 * (z + 4) + 18) + k * (z + 4), i * (z + 6) + 3), a)
        im.save(sys.argv[1])
    else:
        for q, a in al.items(): assert (OUT / f'{q}.png').exists(), q; Image.fromarray(a).save(OUT / f'{q}.png', optimize=True)
        print(len(al))
