"""The masonry of the seven mausoleums: for each element its own way to lay stone. Four pictures each (bricks, cracked, carved, tiles), and the bars and the lock
of the gate. Everything is drawn here from formulas; no picture is read. Run: python3 tombs.py [sheet.png]"""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]; RES = ROOT / 'elements/src/main/resources'; A = RES / 'assets/iceandfire'
RAMP = {
    'fire': '0e0a0c 1a1416 28201f 38302e 4a413d 645750', 'lightning': '14181c 222a2e 34403f 4a5a55 66786d 8c9f8c', 'water': '08222a 0f343c 1a4c52 2a686a 448883 6cb0a4',
    'plant': '14170c 22281a 343d28 4a5538 65714c 8a9468', 'earth': '2a160c 43261a 613a24 814f30 a06a42 c08f62', 'wind': '6a7684 8a97a4 a9b6bf c5d0d5 dde5e6 f4f8f6', 'arcane': '08060f 120e1e 1e1832 2e264a 443a68 64588e'}
GLOW = {'fire': ('7a1c06', 'e8560e', 'ffc04a'), 'lightning': ('1f5c6a', '46c8d8', 'd8fbff'), 'water': ('0c5a6a', '1fb4c0', 'a8fff0'), 'plant': ('2e5c14', '74b428', 'd4f47a'), 'earth': ('8a4a10', 'e09a2c', 'ffe28c'), 'wind': ('4f9db0', '9fe4ea', 'ffffff'), 'arcane': ('4c1c98', 'b060ff', 'f4dcff')}
hexa = lambda s: np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)], float)
Y, X = np.mgrid[0:16, 0:16]


def noise(seed, n=16):
    """soft and it repeats"""
    r = np.random.default_rng(seed); a = np.zeros((16, 16))
    for k, w in ((2, 0.2), (4, 0.4), (8, 0.4)):
        g = r.random((k, k)); q = 16 // k; u = (X / q) % 1; v = (Y / q) % 1; i, j = X // q, Y // q; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v); at = lambda b, c: g[(j + c) % k, (i + b) % k]
        a += w * ((at(0, 0) * (1 - u) + at(1, 0) * u) * (1 - v) + (at(0, 1) * (1 - u) + at(1, 1) * u) * v)
    return (a - a.min()) / (a.max() - a.min())


def shade(e, height, seed=1, rough=0.16, base=0.52):
    """a relief (0 is a joint, 1 a face) lit from above and from the left, in the six colours of the element"""
    h = height; up = h - np.roll(h, 1, 0); left = h - np.roll(h, 1, 1); down = h - np.roll(h, -1, 0); v = base * h + 0.1 + 0.16 * np.clip(up, -1, 1) + 0.07 * np.clip(left, -1, 1) - 0.12 * np.clip(down, -1, 1) + rough * (noise(seed) - 0.5)
    c = np.array([hexa(q) for q in RAMP[e].split()]); return c[np.clip((v * 6).astype(int), 0, 5)]


def blocks(rows):
    """courses: (height, [widths], shift); returns the relief and the number of each stone"""
    h = np.ones((16, 16)); n = np.zeros((16, 16), int); y = 0; k = 0
    for tall, widths, shift in rows:
        x = shift
        for w in widths:
            for a in range(w): n[y:y + tall, (x + a) % 16] = k
            h[y:y + tall, (x + w - 1) % 16] = 0; x += w; k += 1
        h[y + tall - 1, :] = 0; y += tall
    return h, n


def stones(e):
    s = list(RAMP).index(e) * 10 + 3; each = np.random.default_rng(s).random(40)
    if e == 'fire':      # upright columns of cooled lava, of different heights
        h = np.ones((16, 16)); n = np.zeros((16, 16), int)
        for i, (x, w) in enumerate(((0, 4), (4, 5), (9, 3), (12, 4))): h[:, (x + w - 1) % 16] = 0; n[:, x:x + w] = i; cut = (3, 11, 7, 14)[i]; h[cut, x:x + w] = 0; n[:cut, x:x + w] += 4
    elif e == 'lightning': h, n = blocks([(8, [16], 0), (8, [16], 0)]); h[:, :] = 1; h[7, :] = 0; h[15, :] = 0; h[:8, 15] = 0; h[8:, 7] = 0; n = (Y // 8) * 2 + ((X + (Y // 8) * 8) // 16) % 2      # big plates of tuff with rivets
    elif e == 'water':   # scales, each row over the one below
        h = np.zeros((16, 16)); n = np.zeros((16, 16), int); free = np.ones((16, 16), bool)
        for up in (1, 0):
            r = Y // 4 - up; shift = np.where(r % 2, 4, 0); c = np.round((X - 3.5 - shift) / 8); dx = X - 3.5 - shift - c * 8; d = np.hypot(dx / 4.3, (Y - r * 4 + 0.5) / 6.6); on = free & (d <= 1); h[on] = np.where(d[on] > 0.84, 0.02, 0.95 - 0.45 * d[on]); n[on] = ((r % 4) * 2 + c.astype(int) % 2)[on]; free &= ~on
    elif e == 'plant':   # field stones, and what has grown between them
        r = np.random.default_rng(s); p = [(2, 2), (9, 1), (14, 6), (5, 8), (11, 11), (1, 13), (7, 14)]; d = np.stack([np.hypot((X - a + 8) % 16 - 8, (Y - b + 8) % 16 - 8) for a, b in p]); o = np.sort(d, 0); n = d.argmin(0); h = np.clip((o[1] - o[0]) * 0.8, 0, 1)
    elif e == 'earth':   # rammed earth: thin layers, one harder than the other
        h = np.ones((16, 16)); wave = np.round(noise(s) * 1.6).astype(int); q = (Y + wave) % 16; n = np.digitize(q, [3, 5, 9, 11, 14]); h[np.isin(q, [2, 8, 13])] = 0.25
    elif e == 'wind':    # large smooth stones with fine joints
        h, n = blocks([(5, [9, 7], 0), (6, [6, 10], 3), (5, [8, 8], 5)]); h = np.where(h == 0, 0.45, 1.0)
    else:                # six-sided stones
        h = np.ones((16, 16)); p = [(4, 0), (12, 0), (0, 8), (8, 8)]; hexd = lambda a, b: np.maximum(np.abs(a) * 0.5 + np.abs(b) * 0.866 * 1.155, np.abs(a)); d = np.stack([hexd((X - a + 8) % 16 - 7.5, (Y - b + 8) % 16 - 7.5) for a, b in p]); o = np.sort(d, 0); n = d.argmin(0); h = (o[1] - o[0] > 1.05).astype(float)
    return h, n, each


def glow(a, e, where, strength=None):
    dark, mid, hot = map(hexa, GLOW[e]); strength = np.ones((16, 16)) if strength is None else strength
    for lo, c in ((0.0, dark), (0.45, mid), (0.85, hot)): a[where & (strength >= lo)] = c
    return a


def crack(seed, n=2):
    """lines that wander over the stone and over its edges"""
    r = np.random.default_rng(seed); m = np.zeros((16, 16), bool)
    for _ in range(n):
        x, y, a = r.random() * 16, r.random() * 16, r.random() * 6.28
        for _ in range(17): m[int(y) % 16, int(x) % 16] = True; x += math.cos(a); y += math.sin(a); a += r.normal() * 0.7
    return m


def bricks(e, broken=False):
    h, n, each = stones(e); s = list(RAMP).index(e) * 10 + 3; h = h * (0.82 + 0.3 * (each[n % 40] - 0.5) * 2 * (0.35 if e == 'wind' else 1)); a = None
    if broken: h = np.where(crack(s + 5, 2), 0, h)
    a = shade(e, h, s, 0.1 if e == 'wind' else 0.2)
    if e == 'fire': seam = (h < 0.1) & (noise(s + 1) > (0.8 if not broken else 0.66)); glow(a, e, seam, noise(s + 2))
    if e == 'lightning':
        for x, y in ((1, 1), (13, 1), (9, 9), (5, 9), (1, 5), (13, 5), (9, 13), (5, 13)): a[y, x] = hexa('a86a48'); a[(y + 1) % 16, x] = hexa('4a2a1e')
    if e == 'plant': moss = (h < 0.35) & (noise(s + 1) > 0.35) | (noise(s + 4) > (0.86 if not broken else 0.72)); g = [hexa(c) for c in ('2c4a18', '44701f', '64962e')]; a[moss] = np.array(g)[np.clip((noise(s + 7) * 3).astype(int), 0, 2)][moss]
    if e == 'arcane':
        r = np.random.default_rng(s + 2)
        for _ in range(2 if not broken else 3): a[r.integers(16), r.integers(16)] = hexa(('b890f0', '8c60d0', 'e8dcff')[r.integers(3)])
    return a


def tiles(e):
    """what one walks on"""
    s = list(RAMP).index(e) * 10 + 7
    if e in ('fire', 'earth'): h, n = blocks([(8, [8, 8], 0), (8, [8, 8], 4)])
    elif e == 'lightning': h = np.ones((16, 16)); h[(X + Y) % 16 == 0] = 0; h[(X - Y) % 16 == 0] = 0; n = ((X + Y) // 16 + 2 * ((X - Y) // 16)) % 4
    elif e == 'water': h, n = blocks([(4, [8, 8], 0), (4, [8, 8], 4), (4, [8, 8], 0), (4, [8, 8], 4)])
    elif e == 'plant': h, n, _ = stones(e); h = np.minimum(h * 1.4, 1)
    elif e == 'wind': h, n = blocks([(16, [16], 0)]); q = np.maximum(abs(X - 7), abs(Y - 7)); h[q == 5] = 0.5; h = np.where(h == 0, 0.5, h)
    else: h, n = blocks([(8, [8, 8], 0), (8, [8, 8], 0)]); h[(np.abs(X % 8 - 3) + np.abs(Y % 8 - 3)) == 3] = 0.3
    each = np.random.default_rng(s).random(40); return shade(e, h * (0.72 + 0.2 * each[n % 40]), s, 0.14, 0.46)


def carved(e):
    """a sign cut into a framed stone, with what is left of its light"""
    s = list(RAMP).index(e) * 10 + 9; h = np.full((16, 16), 0.8); h[0] = h[15] = h[:, 0] = h[:, 15] = 1.05; edge = np.minimum.reduce([X, Y, 15 - X, 15 - Y]); h[edge == 1] = 0.1; x, y = X - 7.5, Y - 7.5; r = np.hypot(x, y); a = np.arctan2(y, x)
    if e == 'fire': m = (np.abs(x) < np.clip((y + 6) * 0.42, 0, 3.4)) & (y > -5.4) & (y < 5) & ~((np.abs(x) < np.clip((y - 0) * 0.5, 0, 1.6)) & (y > 0))        # a flame
    elif e == 'lightning': m = (r < 2.2) | (np.abs(r - 4.7) < 0.75) & (np.abs(x) > 1.6)                                                                                    # a coil about its core
    elif e == 'water': m = np.any([np.abs(y - q - 1.35 * np.sin(x * 0.8)) < 0.72 for q in (-3.6, 0, 3.6)], 0) & (np.abs(x) < 5.4)                                         # three waves
    elif e == 'plant': m = (np.abs(x) < 0.8) & (np.abs(y) < 5.5) | np.any([(np.abs(np.abs(x) - (q - y) * 0.9) < 0.75) & (np.abs(x) < 4) & (y < q + 0.3) for q in (4, 0.5, -3)], 0)   # a leaf with its veins
    elif e == 'earth': m = np.any([np.abs(np.abs(x) + np.abs(y) - q) < 0.72 for q in (2, 5.4)], 0)                                                                       # a square in a square
    elif e == 'wind': m = np.abs(((a / (2 * np.pi) * 3.1 - r) % 3.1) - 1.55) < 0.62; m &= r < 5.6                                                                        # one curl
    else: m = (np.abs(x) * np.abs(y) < 2.8) & (r < 6.4) | (np.abs(np.abs(x) - np.abs(y)) < 0.6) & (r < 5)                                                                                                       # a star of four points
    h[m] = 0; c = shade(e, h, s, 0.1); return glow(c, e, m, np.clip(0.95 - r / 8 + (noise(s) - 0.5) * 0.5, 0, 1))


IRON = [hexa(q) for q in '101216 1c1f26 2c313a 444b56 646d7a 98a2ae'.split()]; BRASS = [hexa(q) for q in '2e1a08 5a3812 8c5e20 bc8a34 e4be60 fdeaa4'.split()]


def bars():
    """square bars with bands of brass"""
    a = np.zeros((16, 16, 4))
    for x in (1, 5, 9, 13):
        for i, c in enumerate((4, 2)): a[:, x + i, :3] = IRON[c]; a[:, x + i, 3] = 255
    for y in (3, 11): a[y, :, :3] = BRASS[4]; a[y + 1, :, :3] = BRASS[2]; a[y:y + 2, :, 3] = 255; a[y, 1::4, :3] = BRASS[5]; a[y + 1, 2::4, :3] = BRASS[1]
    edge = np.zeros((16, 16, 4)); edge[:, 7:9] = [*IRON[3], 255]; edge[:, 8, :3] = IRON[1]; return a, edge


def lock():
    a = np.zeros((16, 16, 3)); edge = np.minimum.reduce([X, Y, 15 - X, 15 - Y]); v = 2 + (noise(77) * 1.6).astype(int); a[:] = np.array(IRON)[np.clip(v, 0, 5)]; a[edge == 0] = BRASS[2]; a[0] = BRASS[4]; a[:, 0] = BRASS[3]; a[edge == 1] = IRON[0]
    for x in (2, 13):
        for y in (2, 13): a[y, x] = BRASS[5]
    r = np.hypot(X - 7.5, Y - 7.5); a[r < 5] = BRASS[3]; a[(r < 5) & (Y < 6)] = BRASS[4]; a[(r < 5) & (r > 4)] = BRASS[1]; hole = (np.hypot(X - 7.5, Y - 6.5) < 1.6) | (np.abs(X - 7.5) < 1) & (Y > 6) & (Y < 11); a[hole] = hexa('06060a'); return a


def save(a, name): p = A / f'textures/block/{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); q = np.dstack([a, np.full((16, 16), 255.)]) if a.shape[2] == 3 else a; Image.fromarray(np.clip(q, 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True)
def w(p, d): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(d, indent=2) + '\n')


KINDS = {'bricks': lambda e: bricks(e), 'cracked_bricks': lambda e: bricks(e, True), 'carved': carved, 'tiles': tiles}


# ---- where they are, what is in their chests, and who carries the key

LAND = {
    'fire': ['minecraft:desert', 'minecraft:plains'],
    'lightning': ['#minecraft:is_savanna', 'minecraft:sunflower_plains', 'minecraft:swamp', 'minecraft:mangrove_swamp'],
    'water': [f'minecraft:{b}' for b in ('ocean', 'lukewarm_ocean', 'cold_ocean', 'warm_ocean', 'deep_ocean', 'deep_lukewarm_ocean', 'deep_cold_ocean')],
    'plant': [f'minecraft:{b}' for b in ('jungle', 'sparse_jungle', 'bamboo_jungle', 'forest', 'flower_forest', 'dark_forest', 'dappled_forest', 'pale_garden')],
    'earth': ['#minecraft:is_badlands', 'minecraft:stony_peaks', 'minecraft:taiga', 'minecraft:old_growth_pine_taiga', 'minecraft:old_growth_spruce_taiga'],
    'wind': [f'minecraft:{b}' for b in ('meadow', 'cherry_grove', 'birch_forest', 'old_growth_birch_forest', 'windswept_hills', 'windswept_gravelly_hills', 'windswept_forest')],
    'arcane': ['minecraft:end_highlands', 'minecraft:end_midlands']}
# the share of the places that are tried: with it each of them is about as frequent as the mausoleum of ice
CHANCE = {**{e: 1.0 for e in LAND}, 'water': 0.6}
# what stands in for the things of the cold: leather of the frost troll, sapphires (half of them), ice, and the torch
OWN = {
    'fire': (('minecraft:magma_cream', 1, 3), ('minecraft:quartz', 2, 6), ('minecraft:magma_block', 1, 3), 'minecraft:campfire'),
    'lightning': (('iceandfire:amphithere_feather', 1, 2), ('minecraft:amethyst_shard', 2, 6), ('minecraft:copper_ingot', 2, 6), 'minecraft:copper_torch'),
    'water': (('iceandfire:shiny_scales', 1, 3), ('minecraft:nautilus_shell', 1, 2), ('minecraft:prismarine_crystals', 1, 4), 'minecraft:sea_lantern'),
    'plant': (('iceandfire:troll_leather_forest', 1, 3), ('minecraft:emerald', 1, 3), ('minecraft:moss_block', 1, 3), 'minecraft:shroomlight'),
    'earth': (('iceandfire:troll_leather_mountain', 1, 3), ('minecraft:raw_gold', 2, 5), ('minecraft:clay_ball', 2, 6), 'minecraft:lantern'),
    'wind': (('iceandfire:stymphalian_bird_feather', 1, 3), ('minecraft:lapis_lazuli', 2, 7), ('minecraft:feather', 2, 5), 'minecraft:lantern'),
    'arcane': (('iceandfire:ectoplasm', 1, 3), ('minecraft:ender_pearl', 1, 3), ('minecraft:chorus_fruit', 1, 3), 'minecraft:end_rod')}
LEADERS = {'fire': 'rogue_mage', 'lightning': 'rogue_mage', 'plant': 'root_shaman', 'earth': 'necromancer', 'wind': 'rogue_mage'}   # in the sea and in the End nobody wanders: there the key comes from the same creatures elsewhere


def data():
    D = RES / 'data/iceandfire'; ice = json.loads((ROOT / 'iceandfire/src/main/resources/data/iceandfire/loot_table/chest/mausoleum_chest.json').read_text())
    for e in RAMP:
        leather, gem, stuff, torch = OWN[e]; t = json.loads(json.dumps(ice)); out = []; count = lambda a, b: {'type': 'set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b} if b > a else a}
        for q in t['pools'][0]['entries']:
            n = q['name'].split(':')[1]
            if n == 'dread_shard': q = {**q, 'name': f'iceandfire:mausoleum_{e}_bricks', 'modifier': count(2, 8)}
            elif n == 'troll_leather_frost': q = {**q, 'name': leather[0], 'modifier': count(*leather[1:])}
            elif n.startswith('ice_dragon'): q = {**q, 'name': 'iceandfire:' + n.replace('ice', e)}
            elif n == 'sapphire_gem': out.append({**q, 'weight': 12}); q = {**q, 'name': gem[0], 'modifier': count(*gem[1:]), 'weight': 13}
            elif n == 'packed_ice': q = {**q, 'name': stuff[0], 'modifier': count(*stuff[1:])}
            elif n == 'dread_torch': q = {**q, 'name': torch}
            out.append(q)
        t['pools'][0].update(name='mausoleum_' + e, entries=out); w(D / f'loot_table/chest/mausoleum_{e}.json', t)
        w(D / f'tags/worldgen/biome/structure_gen/mausoleum_{e}.json', {'values': LAND[e]})
        s = {'type': 'dragon_elements:mausoleum', 'tomb': e, 'biomes': f'#iceandfire:structure_gen/mausoleum_{e}', 'spawn_overrides': {}, 'step': 'surface_structures'}
        if CHANCE[e] != 1: s['chance'] = CHANCE[e]
        w(D / f'worldgen/structure/mausoleum_{e}.json', s)
        if e in LEADERS: w(RES / f'data/dragon_elements/neoforge/biome_modifier/leader_{e}.json', {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'dragon_dungeons'}], 'type': 'neoforge:add_spawns', 'biomes': f'#iceandfire:structure_gen/mausoleum_{e}', 'spawners': [{'type': 'dragon_dungeons:' + LEADERS[e], 'count': 1, 'weight': 4}]})
        for k in ('cracked_bricks', 'carved', 'tiles'): w(D / f'recipe/mausoleum_{e}_{k}.json', {'type': 'minecraft:stonecutting', 'ingredient': f'iceandfire:mausoleum_{e}_bricks', 'result': {'id': f'iceandfire:mausoleum_{e}_{k}'}})
    # one grid for all of the Overworld, as for the dragons: in each place comes out the one of its land
    grid = {'type': 'minecraft:random_spread', 'separation': 12, 'spacing': 32}; close = {**grid, 'separation': 8, 'spacing': 19, 'exclusion_zone': {'other_set': 'minecraft:villages', 'chunk_count': 8}}      # closer than those of the ice, as many places are too steep for them
    w(D / 'worldgen/structure_set/mausoleums.json', {'placement': {**close, 'salt': 712904433}, 'structures': [{'structure': f'iceandfire:mausoleum_{e}', 'weight': 1} for e in RAMP if e != 'arcane']})
    w(D / 'worldgen/structure_set/mausoleum_end.json', {'placement': {**grid, 'salt': 712904457}, 'structures': [{'structure': 'iceandfire:mausoleum_arcane', 'weight': 1}]})
    w(D / 'tags/worldgen/structure/mausoleums.json', {'values': ['iceandfire:mausoleum'] + [f'iceandfire:mausoleum_{e}' for e in RAMP]})
    # the key, as often as the lich leaves it
    chance = {'type': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': 0.1, 'enchanted_chance': {'type': 'minecraft:linear', 'base': 0.15, 'per_level_above_first': 0.05}}
    w(RES / 'data/dragon_elements/loot_table/mausoleum_key.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'iceandfire:dread_key'}], 'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:killed_by_player'}, chance]}}]})
    for n in sorted(set(LEADERS.values())):
        w(RES / f'data/dragon_elements/loot_modifiers/key_{n}.json', {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'dragon_dungeons'}], 'type': 'neoforge:add_table', 'condition': {'type': 'neoforge:loot_table_id', 'loot_table_id': 'dragon_dungeons:entities/' + n}, 'table': 'dragon_elements:mausoleum_key'})


NAMES = {'fire': ('Fire', 'del fuego'), 'lightning': ('Lightning', 'del rayo'), 'water': ('Water', 'del agua'), 'plant': ('Plant', 'de las plantas'), 'earth': ('Earth', 'de la tierra'), 'wind': ('Wind', 'del viento'), 'arcane': ('Arcane', 'arcano')}
STONES = [f'iceandfire:mausoleum_{e}_{k}' for e in NAMES for k in ('bricks', 'cracked_bricks', 'carved', 'tiles')] + ['iceandfire:mausoleum_bars']


def texts():
    """for the languages of Ice and Fire, and for our own"""
    en, es = {}, {}
    for e, (n, s) in NAMES.items():
        b = f'block.iceandfire.mausoleum_{e}_'
        en |= {b + 'bricks': f'{n} Mausoleum Bricks', b + 'cracked_bricks': f'Cracked {n} Mausoleum Bricks', b + 'carved': f'Carved {n} Mausoleum Stone', b + 'tiles': f'{n} Mausoleum Tiles', f'structure.iceandfire.mausoleum_{e}': f'{n} Mausoleum'}
        es |= {b + 'bricks': f'Ladrillos del mausoleo {s}', b + 'cracked_bricks': f'Ladrillos agrietados del mausoleo {s}', b + 'carved': f'Piedra tallada del mausoleo {s}', b + 'tiles': f'Losas del mausoleo {s}', f'structure.iceandfire.mausoleum_{e}': f'Mausoleo {s}'}
    b = 'block.iceandfire.mausoleum_'; en |= {b + 'bars': 'Mausoleum Bars', b + 'lock': 'Mausoleum Lock'}; es |= {b + 'bars': 'Reja de mausoleo', b + 'lock': 'Cerradura de mausoleo'}
    k = 'item.iceandfire.dread_key.jei_desc'; en[k] = 'Opens the gate of any mausoleum. One time in ten it is dropped by the liches of the snow, rogue mages, necromancers and root shamans.'; es[k] = 'Abre la reja de cualquier mausoleo. Una de cada diez veces la sueltan los liches de la nieve, los magos renegados, los nigromantes y los chamanes de las raíces.'
    k = 'message.dragon_elements.mausoleum_locked'; return (en, es), ({k: 'Locked. It opens with: %s'}, {k: 'Está cerrada. Se abre con: %s'})


def main():
    T = lambda n: f'iceandfire:block/{n}'; drops = lambda n: w(RES / f'data/iceandfire/loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'iceandfire:{n}'}], 'condition': {'type': 'minecraft:survives_explosion'}}]})
    def item(n, m): w(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': m}})
    names = []
    for e in RAMP:
        for k, f in KINDS.items():
            n = f'mausoleum_{e}_{k}'; names.append(n); save(f(e), n); w(A / f'models/block/{n}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': T(n)}}); w(A / f'blockstates/{n}.json', {'variants': {'': {'model': T(n)}}}); item(n, T(n)); drops(n)
    b, edge = bars(); save(b, 'mausoleum_bars'); save(edge, 'mausoleum_bars_edge'); n = 'mausoleum_bars'; tex = {'bars': T(n), 'edge': T(n + '_edge'), 'particle': T(n)}; parts = []
    for part in ('post_ends', 'post', 'cap', 'cap_alt', 'side', 'side_alt'): w(A / f'models/block/{n}_{part}.json', {'parent': f'minecraft:block/iron_bars_{part}', 'textures': tex})
    no = {d: 'false' for d in ('north', 'south', 'east', 'west')}; M = lambda p, **k: {'model': T(f'{n}_{p}'), **k}
    parts = [{'apply': M('post_ends')}, {'when': no, 'apply': M('post')}] + [{'when': {**no, d: 'true'}, 'apply': M(p, **k)} for d, p, k in (('north', 'cap', {}), ('east', 'cap', {'y': 90}), ('south', 'cap_alt', {}), ('west', 'cap_alt', {'y': 90}))]
    parts += [{'when': {d: 'true'}, 'apply': M(p, **k)} for d, p, k in (('north', 'side', {}), ('east', 'side', {'y': 90}), ('south', 'side_alt', {}), ('west', 'side_alt', {'y': 90}))]
    w(A / f'blockstates/{n}.json', {'multipart': parts}); w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': T(n)}}); item(n, f'iceandfire:item/{n}'); drops(n)
    n = 'mausoleum_lock'; save(lock(), n); w(A / f'models/block/{n}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': T(n)}}); w(A / f'blockstates/{n}.json', {'variants': {'': {'model': T(n)}}}); item(n, T(n))
    data()
    if len(sys.argv) > 1:
        o = Image.new('RGB', (4 * 200 + 210, 8 * 100), (50, 50, 56)); k = 6
        for i, e in enumerate(RAMP):
            for j, q in enumerate(KINDS): im = Image.open(A / f'textures/block/mausoleum_{e}_{q}.png').convert('RGB'); t = Image.new('RGB', (32, 16)); t.paste(im, (0, 0)); t.paste(im, (16, 0)); o.paste(t.resize((192, 96), 0), (j * 200 + 4, i * 100 + 2))
        for j, q in enumerate(('mausoleum_bars', 'mausoleum_lock')): im = Image.open(A / f'textures/block/{q}.png').convert('RGBA').resize((192, 192), 0); o.paste(im, (806, j * 200 + 4), im)
        o.save(sys.argv[1])


if __name__ == '__main__': main()
