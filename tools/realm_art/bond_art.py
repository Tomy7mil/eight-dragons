"""python3 bond_art.py: what belongs to homes and families: hearth, cradle, rings, bouquet, toys, drawing and letter; pictures, models, recipes and the rest of the data."""
import json, math, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book
import numpy as np
from PIL import Image, ImageDraw
R = Path(__file__).resolve().parents[2] / 'realms/src/main/resources'
A, D = R / 'assets/dragon_realms', R / 'data'
M, N = 'minecraft:', 'dragon_realms:'
S = 8
rng = np.random.default_rng(11)


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n')


# ---- pictures: drawn eight times larger, then made small, with a grain and a dark edge
def picture(name, draw, edge=(46, 30, 24), size=32, folder='item'):
    im = Image.new('RGBA', (size * S, size * S))
    d = ImageDraw.Draw(im)
    draw(d, lambda *p: [(x * S, y * S) for x, y in p], lambda x, y, r, c, ry=None: d.ellipse([(x - r) * S, (y - (ry or r)) * S, (x + r) * S, (y + (ry or r)) * S], fill=c))
    a = np.asarray(im.resize((size, size), Image.BOX)).astype(float)
    m = a[..., 3] > 110
    a[..., :3] = a[..., :3] * (1 + rng.normal(size=(size, size, 1)) * .03)
    out = np.zeros((size, size, 4), np.uint8)
    out[m, :3] = np.clip(a[m, :3], 0, 255)
    out[m, 3] = 255
    if edge:
        e = np.zeros_like(m)
        e[1:] |= m[:-1]; e[:-1] |= m[1:]; e[:, 1:] |= m[:, :-1]; e[:, :-1] |= m[:, 1:]
        out[e & ~m] = (*edge, 255)
    p = A / f'textures/{folder}/{name}.png'
    p.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(out).save(p)


def ring(gold, light, dark, gem):
    def draw(d, q, dot):
        dot(16, 19, 9.5, dark); dot(15.6, 18.6, 9, gold)
        d.arc([7.6 * S, 10.6 * S, 23.6 * S, 26.6 * S], 170, 280, fill=light, width=int(1.3 * S))
        im = d._image; hole = Image.new('L', im.size, 0); h = ImageDraw.Draw(hole); h.ellipse([(16 - 6.2) * S, (19 - 6.2) * S, (16 + 6.2) * S, (19 + 6.2) * S], fill=255)
        im.paste((0, 0, 0, 0), mask=hole)
        if gem:
            d.polygon(q((11.5, 8), (13.5, 4.5), (18.5, 4.5), (20.5, 8), (16, 12.6)), fill=gem[1]); d.polygon(q((11.5, 8), (13.5, 4.5), (16, 8)), fill=gem[0]); d.polygon(q((14.5, 8), (17.5, 8), (16, 12.6)), fill=gem[2]); d.polygon(q((13.5, 4.5), (18.5, 4.5), (16, 8)), fill=gem[0])
        else:   # two hands of a leaf that hold a small heart
            dot(14.6, 9.6, 2, gem_heart); dot(17.4, 9.6, 2, gem_heart); d.polygon(q((12.8, 10.3), (19.2, 10.3), (16, 13.8)), fill=gem_heart); dot(14.4, 9, .8, (255, 190, 190, 255))
    return draw


gem_heart = (206, 44, 60, 255)
picture('promise_ring', ring((206, 214, 226, 255), (250, 252, 255, 255), (128, 138, 156, 255), ((226, 250, 255, 255), (122, 206, 240, 255), (70, 150, 214, 255))), (38, 40, 56))
picture('wedding_ring', ring((238, 190, 74, 255), (255, 240, 170, 255), (176, 116, 30, 255), None), (74, 40, 14))


def bouquet(d, q, dot):
    for x0, x1 in ((10, 14), (13, 15.4), (16, 16), (19, 16.6), (22, 18)): d.line(q((x0, 12), (x1, 22)), fill=(70, 122, 52, 255), width=int(1.4 * S))
    d.polygon(q((8, 15), (24, 15), (18.4, 24), (13.6, 24)), fill=(236, 226, 206, 255)); d.polygon(q((8, 15), (16, 18), (13.6, 24)), fill=(250, 244, 230, 255)); d.polygon(q((13.6, 24), (18.4, 24), (20.4, 29), (11.6, 29)), fill=(222, 208, 182, 255))
    d.polygon(q((12.8, 22.6), (19.2, 22.6), (19.2, 24.8), (12.8, 24.8)), fill=(196, 54, 84, 255)); d.polygon(q((18.6, 23.6), (23, 21.4), (22.4, 26)), fill=(222, 84, 110, 255))
    for x, y in ((7.6, 13.6), (24.4, 13.6), (12, 15.4), (20.6, 15.4)): d.ellipse([(x - 2.4) * S, (y - 1.3) * S, (x + 2.4) * S, (y + 1.3) * S], fill=(92, 150, 64, 255))
    for x, y, r, c, l in ((9.6, 10.4, 3, (232, 92, 116), (255, 170, 180)), (22.4, 10.2, 3, (244, 244, 250), (255, 255, 255)), (16, 6.6, 3.4, (246, 200, 84), (255, 236, 160)), (13, 11.6, 2.8, (176, 122, 220), (218, 184, 248)), (19.4, 11.8, 2.8, (240, 134, 160), (255, 200, 210)), (16.2, 13.2, 2.4, (244, 244, 250), (255, 255, 255))):
        for i in range(5): t = i * math.tau / 5 - math.pi / 2; dot(x + math.cos(t) * r * .62, y + math.sin(t) * r * .62, r * .55, (*c, 255))
        dot(x - r * .3, y - r * .4, r * .4, (*l, 255)); dot(x, y, r * .32, (250, 214, 90, 255) if c[2] > 90 else (150, 84, 30, 255))


picture('bouquet', bouquet, (44, 40, 34))


def drawing(d, q, dot):
    d.polygon(q((4, 6), (27, 4), (29, 26), (6, 28)), fill=(244, 236, 214, 255)); d.polygon(q((25, 4.2), (27, 4), (27.4, 8), (23.6, 6.6)), fill=(214, 200, 168, 255))
    w = int(1.1 * S)
    d.line(q((6.4, 23.6), (28, 21.8)), fill=(92, 164, 76, 255), width=int(1.6 * S)); dot(9, 9.4, 2, (246, 190, 50, 255))
    for t in range(8): a = t * math.tau / 8; d.line(q((9 + math.cos(a) * 2.6, 9.4 + math.sin(a) * 2.6), (9 + math.cos(a) * 3.8, 9.4 + math.sin(a) * 3.8)), fill=(246, 190, 50, 255), width=int(.7 * S))
    d.line(q((17, 21), (17, 15), (21, 11.6), (25, 14.6), (25, 20.6)), fill=(196, 70, 56, 255), width=w); d.line(q((16, 15.4), (21, 11.2), (26, 14.8)), fill=(196, 70, 56, 255), width=w)
    for x, h, c in ((9.6, 5.4, (66, 104, 190, 255)), (13.6, 4, (190, 80, 150, 255))):
        y = 23 - h; dot(x, y - 1.4, 1.5, c); d.line(q((x, y), (x, y + h * .55)), fill=c, width=w); d.line(q((x, y + h * .55), (x - 1.4, 23)), fill=c, width=w); d.line(q((x, y + h * .55), (x + 1.4, 23)), fill=c, width=w); d.line(q((x - 1.9, y + 1.6), (x + 1.9, y + 1)), fill=c, width=w)


picture('drawing', drawing, (92, 74, 52))


def letter(d, q, dot):
    d.polygon(q((4, 8), (28, 8), (28, 24), (4, 24)), fill=(240, 228, 200, 255)); d.polygon(q((4, 24), (13, 15), (19, 15), (28, 24)), fill=(228, 212, 176, 255)); d.polygon(q((4, 8), (28, 8), (16, 18)), fill=(250, 242, 220, 255))
    d.line(q((4, 8), (16, 18), (28, 8)), fill=(184, 156, 108, 255), width=int(.7 * S)); dot(16, 17, 3.2, (188, 42, 58, 255)); dot(15, 16.2, 1, (240, 130, 130, 255)); dot(16.9, 16.2, 1, (240, 130, 130, 255)); d.polygon(q((14.1, 16.6), (17.8, 16.6), (16, 18.9)), fill=(240, 130, 130, 255))


picture('letter', letter, (84, 62, 40))


def ball(d, q, dot):
    dot(16, 17, 10.5, (206, 66, 58, 255)); d.pieslice([5.5 * S, 6.5 * S, 26.5 * S, 27.5 * S], 200, 262, fill=(240, 214, 140, 255)); d.pieslice([5.5 * S, 6.5 * S, 26.5 * S, 27.5 * S], 320, 20, fill=(76, 132, 190, 255)); d.pieslice([5.5 * S, 6.5 * S, 26.5 * S, 27.5 * S], 80, 140, fill=(98, 160, 86, 255))
    dot(16, 16.4, 2.6, (246, 236, 210, 255)); dot(12, 11.4, 2, (255, 240, 226, 255), 1.2)
    for t in range(12): a = t * math.tau / 12; dot(16 + math.cos(a) * 8.6, 17 + math.sin(a) * 8.6, .5, (250, 236, 200, 255))


picture('toy_ball', ball, (56, 24, 26))


def horse(d, q, dot):
    W, L, K = (178, 122, 70, 255), (214, 162, 104, 255), (120, 74, 40, 255)
    d.arc([3 * S, 14 * S, 29 * S, 31 * S], 25, 155, fill=(176, 52, 48, 255), width=int(2 * S))
    for x0, x1 in ((10, 8), (13, 12), (20, 21), (23, 25)): d.line(q((x0, 19), (x1, 28)), fill=K if x0 in (13, 20) else W, width=int(2.2 * S))
    d.rounded_rectangle([8 * S, 13.6 * S, 25 * S, 20.4 * S], 3 * S, fill=W); d.rounded_rectangle([9 * S, 13.8 * S, 24 * S, 16 * S], S, fill=L)
    d.polygon(q((8, 17), (12.6, 14), (11, 6), (7, 5)), fill=W); d.polygon(q((3.4, 9), (8, 4), (11.4, 6.4), (10, 10), (5, 12.4)), fill=L); d.polygon(q((8.6, 4.6), (9.4, 1.6), (11.2, 5.4)), fill=W); dot(7.6, 7.4, .8, (40, 26, 20, 255))
    for i in range(5): dot(11.6 + i * .5, 5.4 + i * 2.1, 1.6, (236, 214, 160, 255))
    for i in range(4): dot(25.4 + i * .5, 15 + i * 1.9, 1.5, (236, 214, 160, 255))
    d.polygon(q((13.6, 13), (20.4, 13), (21, 17.4), (13, 17.4)), fill=(62, 110, 176, 255)); d.line(q((13, 17.2), (21, 17.2)), fill=(240, 200, 90, 255), width=int(.9 * S))


picture('toy_horse', horse, (54, 32, 20))


def bear(d, q, dot):
    B, L, K = (164, 112, 66, 255), (208, 162, 110, 255), (132, 86, 48, 255)
    for x in (10, 22): dot(x, 26, 3.4, K); dot(x, 26.4, 1.9, L); dot(x - (2 if x < 16 else -2), 18.4, 2.8, K)
    dot(16, 21, 7, B); dot(16, 22, 4.4, L)
    for x in (9.8, 22.2): dot(x, 5.8, 3, B); dot(x, 6, 1.6, L)
    dot(16, 10.4, 7.2, B, 6.6); dot(16, 12.8, 3.2, L, 2.5); dot(16, 11.7, 1.2, (50, 30, 24, 255), .9)
    for x in (12.8, 19.2): dot(x, 9.2, 1, (30, 20, 20, 255)); dot(x - .3, 8.9, .35, (255, 255, 255, 255))
    d.polygon(q((16, 17), (11.6, 15), (11.6, 19)), fill=(196, 54, 60, 255)); d.polygon(q((16, 17), (20.4, 15), (20.4, 19)), fill=(196, 54, 60, 255)); dot(16, 17, 1.2, (232, 100, 96, 255))


picture('toy_bear', bear, (52, 32, 22))


def blanket(d, q, dot):
    """16 x 16, the quilt of the cradle: patches with a stitch"""
    C = ((236, 226, 206), (150, 186, 214), (238, 180, 172), (190, 210, 160))
    for i in range(4):
        for j in range(4): c = C[(i + j * 2 + (j // 2)) % 4]; d.rectangle([i * 4 * S, j * 4 * S, (i * 4 + 4) * S - 1, (j * 4 + 4) * S - 1], fill=(*c, 255)); d.rectangle([(i * 4 + 3) * S, j * 4 * S, (i * 4 + 4) * S - 1, (j * 4 + 4) * S - 1], fill=tuple(int(v * .86) for v in c) + (255,))


picture('quilt', blanket, None, 16, 'block/home')


def keepsake(d, q, dot):
    d.polygon(q((5, 7), (25, 4), (28, 25), (8, 28)), fill=(236, 222, 190, 255)); d.polygon(q((5, 7), (8, 6.6), (11, 27.6), (8, 28)), fill=(206, 184, 144, 255)); d.polygon(q((25, 4), (28, 25), (26.4, 25.3), (23.4, 4.3)), fill=(216, 198, 160, 255))
    d.line(q((17, 14), (16, 19), (18.4, 24)), fill=(104, 124, 70, 255), width=int(1.1 * S)); d.ellipse([12.2 * S, 18.4 * S, 16.6 * S, 20.8 * S], fill=(124, 142, 82, 255)); d.ellipse([17 * S, 20 * S, 21.6 * S, 22.2 * S], fill=(112, 132, 76, 255))
    for i in range(6): t = i * math.tau / 6 - math.pi / 2; dot(16.6 + math.cos(t) * 3.1, 11.4 + math.sin(t) * 3.1, 2.1, (196, 84, 108, 255)); dot(16.2 + math.cos(t) * 3.1, 11 + math.sin(t) * 3.1, 1.1, (226, 132, 146, 255))
    dot(16.6, 11.4, 1.7, (214, 170, 84, 255)); d.line(q((6, 23), (28, 19.6)), fill=(178, 52, 74, 255), width=int(1.1 * S))


picture('keepsake', keepsake, (84, 62, 40))


for n in ('promise_ring', 'wedding_ring', 'bouquet', 'drawing', 'letter', 'keepsake', 'toy_ball', 'toy_horse', 'toy_bear'):
    write(A / f'items/{n}.json', {'model': {'type': M + 'model', 'model': N + 'item/' + n}})
    write(A / f'models/item/{n}.json', {'parent': M + 'item/generated', 'textures': {'layer0': N + 'item/' + n}})


# ---- models of the two blocks
def box(a, b, tex, only=None, uv=None, turn=None, light=None, shade=None):
    e = {'from': list(a), 'to': list(b)}
    if turn: e['rotation'] = dict(origin=turn[0], axis=turn[1], angle=turn[2])
    if shade is False: e['shade'] = False
    if light: e['light_emission'] = light
    e['faces'] = {f: ({'texture': '#' + (tex if isinstance(tex, str) else tex.get(f, tex['all']))} | ({'uv': uv} if uv else {})) for f in only or ('north', 'south', 'east', 'west', 'up', 'down')}
    return e


def block(name, textures, elements):
    write(A / f'models/block/{name}.json', {'parent': M + 'block/block', 'ambientocclusion': True, 'textures': textures, 'elements': elements})
    write(A / f'items/{name}.json', {'model': {'type': M + 'model', 'model': N + 'block/' + name}})
    write(A / f'blockstates/{name}.json', {'variants': {f'facing={f}': {'model': N + 'block/' + name} | ({'y': y} if y else {}) for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})


T = M + 'block/'
# a small hearth: a step, a mouth with an arch, a shelf of wood with a pot over the fire
block('hearth', dict(particle=T + 'stone_bricks', s=T + 'stone_bricks', c=T + 'cobblestone', b=T + 'bricks', w=T + 'stripped_dark_oak_log', we=T + 'stripped_dark_oak_log_top', l=T + 'campfire_log_lit', f=T + 'campfire_fire', i=T + 'cauldron_side', d=T + 'blackstone'), [
    box((0, 0, 0), (16, 2, 16), 's'), box((0, 2, 3), (3, 12, 16), 's'), box((13, 2, 3), (16, 12, 16), 's'), box((3, 2, 14), (13, 12, 16), {'all': 'd'}, ('north', 'south')), box((3, 10, 3), (13, 12, 16), 'b'), box((3, 8.6, 3), (5, 10, 14), 'b'), box((11, 8.6, 3), (13, 10, 14), 'b'),
    box((-0.4, 12, 1.4), (16.4, 14, 16), {'all': 'w', 'east': 'we', 'west': 'we'}), box((2.4, 14, 5), (13.6, 16, 16), 's'), box((0.3, 2, 2.4), (2.7, 3.6, 3), 'c'), box((13.3, 2, 2.4), (15.7, 3.6, 3), 'c'),
    box((4, 2, 6), (12, 4, 8), 'l', uv=[0, 4, 16, 8]), box((4, 2, 10), (12, 4, 12), 'l', uv=[0, 4, 16, 8]), box((5, 4, 5.4), (7, 5.6, 12.6), 'l', uv=[0, 0, 16, 4]), box((9, 4, 5.4), (11, 5.6, 12.6), 'l', uv=[0, 0, 16, 4]),
    box((3.4, 3, 9), (12.6, 10, 9), 'f', ('north', 'south'), [0, 0, 16, 16], light=15, shade=False), box((8, 3, 4.4), (8, 10, 13.6), 'f', ('east', 'west'), [0, 0, 16, 16], light=15, shade=False)])
# the cradle: two rockers, a box of planks with a higher head, a mattress and a quilt
P, L = 'p', 'w'
block('cradle', dict(particle=T + 'oak_planks', p=T + 'oak_planks', w=T + 'stripped_oak_log', m=T + 'white_wool', q=N + 'block/home/quilt'), [
    box((1, 0.6, 2.4), (15, 1.6, 3.6), L), box((1, 0.6, 12.4), (15, 1.6, 13.6), L), box((0, 1, 2.4), (2, 2, 3.6), L, turn=([1, 1, 3], 'z', -22.5)), box((14, 1, 2.4), (16, 2, 3.6), L, turn=([15, 1, 3], 'z', 22.5)), box((0, 1, 12.4), (2, 2, 13.6), L, turn=([1, 1, 13], 'z', -22.5)), box((14, 1, 12.4), (16, 2, 13.6), L, turn=([15, 1, 13], 'z', 22.5)),
    box((3, 1.6, 1.6), (13, 3, 14.4), P), box((2, 2, 1), (3, 8, 15), P), box((13, 2, 1), (14, 8, 15), P), box((3, 2, 1), (13, 7, 2), P), box((3, 2, 14), (13, 11, 15), P), box((4.4, 11, 14.1), (11.6, 12.4, 14.9), L),
    box((1.8, 8, 0.8), (3.2, 8.8, 15.2), L), box((12.8, 8, 0.8), (14.2, 8.8, 15.2), L), box((1.7, 1.6, 0.7), (3.3, 9.6, 2.3), L), box((12.7, 1.6, 0.7), (14.3, 9.6, 2.3), L), box((1.7, 1.6, 13.7), (3.3, 12, 15.3), L), box((12.7, 1.6, 13.7), (14.3, 12, 15.3), L),
    box((3, 3, 2), (13, 4.6, 14), 'm'), box((4.4, 4.6, 10.6), (11.6, 5.8, 13.6), 'm'), box((2.9, 4.4, 2), (13.1, 5, 8), 'q')])

# ---- data
for n in ('hearth', 'cradle'): write(D / f'dragon_realms/loot_table/blocks/{n}.json', {'type': M + 'block', 'pools': [{'rolls': 1, 'entries': [{'type': M + 'item', 'name': N + n}], 'condition': {'type': M + 'survives_explosion'}}]})
write(D / 'minecraft/tags/block/mineable/pickaxe.json', {'values': [N + 'hearth']})
write(D / 'minecraft/tags/block/mineable/axe.json', {'values': [N + 'cradle']})
write(D / 'curios/tags/item/ring.json', {'values': [N + 'wedding_ring']})
write(D / 'dragon_realms/curios/entities/bonds.json', {'entities': [M + 'player'], 'slots': ['ring']})


def shaped(name, pattern, key, count=1, category='misc'): write(D / f'dragon_realms/recipe/bond/{name}.json', {'type': M + 'crafting_shaped', 'category': category, 'pattern': pattern, 'key': key, 'result': {'id': N + name, 'count': count}})


def shapeless(name, things): write(D / f'dragon_realms/recipe/bond/{name}.json', {'type': M + 'crafting_shapeless', 'category': 'misc', 'ingredients': things, 'result': {'id': N + name, 'count': 1}})


shaped('hearth', ['BBB', 'WCW', 'BBB'], dict(B=M + 'stone_bricks', W='#minecraft:planks', C=M + 'campfire'), category='building')
shaped('cradle', ['S S', 'PWP', 'S S'], dict(S=M + 'stick', P='#minecraft:planks', W='#minecraft:wool'), category='building')
shaped('promise_ring', [' D ', 'I I', ' I '], dict(D=M + 'diamond', I=M + 'iron_ingot'))
shapeless('bouquet', ['#minecraft:small_flowers'] * 3 + [M + 'paper'])
shapeless('toy_ball', ['#minecraft:wool', M + 'string'])
shaped('toy_horse', [' P ', 'PPP', 'S S'], dict(P='#minecraft:planks', S=M + 'stick'))
shaped('toy_bear', ['WSW', ' W '], dict(W='#minecraft:wool', S=M + 'string'))
recipe_book.unlock('realms')


def advance(name, icon, parent=N + 'bond/root', trigger=M + 'impossible', toast=True, frame='task'):
    write(D / f'dragon_realms/advancement/bond/{name}.json', {'parent': parent, 'criteria': {'done': {'trigger': trigger}}, 'display': {'icon': {'id': icon}, 'title': {'translate': f'advancement.dragon_realms.bond.{name}'}, 'description': {'translate': f'advancement.dragon_realms.bond.{name}.desc'}, 'show_toast': toast, 'announce_to_chat': toast} | ({'frame': frame} if frame != 'task' else {}), 'requirements': [['done']]})


advance('root', N + 'bouquet', 'iceandfire:iceandfire/root', M + 'tick', False)
advance('wed', N + 'wedding_ring', frame='goal')
advance('child', N + 'cradle', N + 'bond/wed', frame='goal')
advance('chimera', N + 'toy_bear', N + 'bond/child')
advance('grown', N + 'toy_horse', N + 'bond/child', frame='goal')
