#!/usr/bin/env python3
"""Builds the wizard tower: a structure template, its worldgen files and its loot."""
import gzip, json, math, random, struct
from pathlib import Path
R = Path(__file__).resolve().parents[2] / 'grimoires/src/main/resources'; ID = 'dragon_grimoires'; D = R / 'data' / ID
def w(p, o): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(o, indent=2, ensure_ascii=False) + '\n')

# ---- the little of NBT that a template needs
class Double(float): pass
def tag(v):
    if isinstance(v, bool): return 1, struct.pack('>b', v)
    if isinstance(v, Double): return 6, struct.pack('>d', v)
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, str): b = v.encode(); return 8, struct.pack('>H', len(b)) + b
    if isinstance(v, list): t = [tag(x) for x in v]; return 9, struct.pack('>bi', t[0][0] if t else 0, len(t)) + b''.join(x[1] for x in t)
    out = b''
    for k, x in v.items(): t, b = tag(x); n = k.encode(); out += struct.pack('>bH', t, len(n)) + n + b
    return 10, out + b'\0'

W, H, C = 21, 40, 10; world = {}; nbt = {}; entities = []; q = random.Random(7)
def put(x, y, z, block, **props): world[(x, y, z)] = (block if ':' in block else 'minecraft:' + block, tuple(sorted((k, str(v).lower()) for k, v in props.items()))); nbt.pop((x, y, z), None)
def chest(x, y, z, facing, table): put(x, y, z, 'chest', facing=facing, type='single', waterlogged=False); nbt[(x, y, z)] = {'id': 'minecraft:chest', 'LootTable': table}
rad = lambda x, z: math.hypot(x - C, z - C)
turn = lambda x, z: (math.atan2(x - C, z - C) / math.tau + 1) % 1     # 0 at the door, in the south
stone = lambda y: q.choices(['deepslate_bricks', 'cracked_deepslate_bricks', 'polished_deepslate', 'deepslate_tiles'], [7, 1.2, 1.4, 1 + (y < 4) * 2])[0]
FLOORS = [0, 7, 14, 21]; disc = [(x, z) for x in range(W) for z in range(W)]
for y in range(0, 22):
    out = 7.3 if y < 2 else 6.8 if y < 4 else 6.3
    for x, z in disc:
        r = rad(x, z)
        if r <= 5.2: put(x, y, z, 'dark_oak_planks' if y in FLOORS else 'air')
        elif r <= out: put(x, y, z, stone(y))
for x, z in disc:           # ribs outside, and rings of purple stone at every floor
    r = rad(x, z)
    if 6.3 < r <= 7.3 and round(turn(x, z) * 8, 1) % 1 in (0, 0.9, 0.1):
        for y in range(0, 21): put(x, y, z, 'polished_blackstone_bricks' if y % 7 else 'chiseled_polished_blackstone')
    for f in FLOORS[1:]:
        if 5.4 < r <= 6.3: put(x, f, z, 'purple_terracotta' if (x + z) % 2 else 'amethyst_block')
for x, z in disc:           # the balcony of the top, with arches and battlements
    r = rad(x, z)
    if r <= 8.3: put(x, 21, z, 'dark_oak_planks' if r <= 6.2 else 'polished_deepslate')
    if 6.2 < r <= 7.4: put(x, 20, z, 'polished_blackstone_brick_slab', type='top', waterlogged=False)
    if 7.3 < r <= 8.3:
        put(x, 22, z, 'deepslate_brick_wall' if False else 'deepslate_bricks')
        if (x * 3 + z * 5) % 2: put(x, 23, z, 'deepslate_brick_slab', type='bottom', waterlogged=False)
    if r <= 7.3:
        for y in range(22, 29): put(x, y, z, 'air')
for k in range(8):          # columns that hold the roof, with a light in every arch
    a = (k + 0.5) * math.tau / 8; x, z = C + round(math.sin(a) * 6.4), C + round(math.cos(a) * 6.4)
    for y in range(22, 28): put(x, y, z, 'polished_blackstone_bricks' if y not in (22, 27) else 'chiseled_polished_blackstone')
for x, z in disc:           # a tall pointed hat, a little bent, as wizards like them
    pass
for y in range(28, 40):
    t = (y - 28) / 11; bend = 2.2 * t * t; R0 = 8.6 * (1 - t) ** 1.15 + 0.35
    for x in range(W):
        for z in range(W):
            r = math.hypot(x - C - bend, z - C)
            if r <= R0 and (r > R0 - 1.7 or y > 36): put(x, y, z, 'purple_terracotta' if q.random() < 0.72 else 'purple_wool') if y not in (28, 32) else put(x, y, z, 'gold_block' if y == 32 else 'deepslate_tiles')
            elif r <= R0: put(x, y, z, 'air')
put(C + 2, 39, C, 'amethyst_block')
# stairs that go round against the wall, half a block at a time
for n, f in enumerate(FLOORS[:3]):
    for x, z in disc:
        if not 3.45 < rad(x, z) <= 5.2: continue
        t = (turn(x, z) - 0.06) % 1; k = int(t * 14); top = f + 1 + 0.5 * (k + 1)
        if top == int(top): put(x, int(top) - 1, z, 'dark_oak_slab', type='top', waterlogged=False) if int(top) - 1 != f + 7 else put(x, f + 7, z, 'dark_oak_planks')
        else: put(x, int(top), z, 'dark_oak_slab', type='bottom', waterlogged=False)
        if k >= 7 and top < f + 8: put(x, f + 7, z, 'air')
# windows
for f in FLOORS[:3]:
    for k in (1, 3, 5, 7):
        a = k * math.tau / 8 + (0.2 if f == 7 else 0)
        for r in (5.6, 6.2):
            x, z = C + round(math.sin(a) * r), C + round(math.cos(a) * r)
            for y in (f + 4, f + 5): put(x, y, z, 'purple_stained_glass' if y % 2 else 'magenta_stained_glass')
# the door
for y in (1, 2, 3):
    for z in range(C + 4, C + 8): put(C, y, z, 'air')
for z in (C + 7, C + 8): put(C, 0, z, 'polished_deepslate')
put(C, 3, C + 6, 'polished_blackstone_brick_slab', type='top', waterlogged=False)
for h, y in (('lower', 1), ('upper', 2)): put(C, y, C + 6, 'dark_oak_door', facing='north', half=h, hinge='left', open=False, powered=False)
for s in (-1, 1): put(C + s, 1, C + 8, 'polished_blackstone_brick_wall', up=True, north='none', south='none', east='none', west='none', waterlogged=False); put(C + s, 2, C + 8, 'soul_lantern', hanging=False, waterlogged=False)
light = lambda x, y, z, chain=1: [put(x, y - i, z, 'iron_chain', axis='y', waterlogged=False) for i in range(1, chain + 1)] and put(x, y - chain - 1, z, 'lantern', hanging=True, waterlogged=False)
candles = lambda x, y, z, n, colour='purple_': put(x, y, z, colour + 'candle', candles=n, lit=True, waterlogged=False)
for f in FLOORS[1:]: light(C, f, C)
light(C, 32, C, 2)
for y in (29, 30, 31): put(C, y, C, 'iron_chain', axis='y', waterlogged=False)
put(C, 28, C, 'lantern', hanging=True, waterlogged=False)
# ground floor: where visitors wait
for x, z in disc:
    if rad(x, z) <= 2.3: put(x, 1, z, 'purple_carpet' if rad(x, z) > 1.2 else 'magenta_carpet')
put(C - 3, 1, C - 1, 'bookshelf'); put(C - 3, 2, C - 1, 'bookshelf'); put(C - 3, 1, C, 'barrel', facing='up', open=False); candles(C - 3, 2, C, 3)
chest(C - 2, 1, C - 2, 'south', f'{ID}:chests/mage_tower'); put(C + 1, 1, C - 3, 'cauldron'); put(C, 1, C - 3, 'crafting_table'); put(C + 3, 1, C + 1, 'potted_allium')
# first: the library
for dx, dz in ((-1, -1), (0, -1), (1, -1), (-1, 0), (1, 0)):
    for y in (8, 9, 10): put(C + dx, y, C + dz, 'bookshelf')
put(C, 8, C, 'air'); put(C, 11, C - 1, 'bookshelf'); candles(C - 1, 11, C, 2); candles(C + 1, 11, C - 1, 4)
put(C, 8, C + 2, 'lectern', facing='south', has_book=False, powered=False); chest(C, 8, C, 'south', f'{ID}:chests/mage_tower'); put(C - 3, 8, C - 1, 'bookshelf'); put(C - 3, 9, C - 1, 'bookshelf'); put(C + 3, 8, C - 1, 'enchanting_table')
# second: potions and crystals
put(C, 15, C, 'polished_blackstone'); put(C, 16, C, 'brewing_stand', has_bottle_0=False, has_bottle_1=True, has_bottle_2=False); nbt[(C, 16, C)] = {'id': 'minecraft:brewing_stand'}
put(C - 1, 15, C, 'water_cauldron', level=3); put(C + 1, 15, C, 'barrel', facing='up', open=False); candles(C + 1, 16, C, 3)
for x, z, s in ((C - 3, C - 1, 0), (C - 2, C - 2, 1), (C - 3, C, 0)): put(x, 15, z, 'amethyst_block'); put(x, 16, z, 'amethyst_cluster' if s else 'large_amethyst_bud', facing='up', waterlogged=False)
chest(C + 2, 15, C - 2, 'west', f'{ID}:chests/mage_tower'); put(C + 3, 15, C, 'bookshelf'); put(C + 3, 16, C, 'skeleton_skull', rotation=12, powered=False)
# the top: the table, the best chest and its owner
for x, z in disc:
    r = rad(x, z)
    if r <= 6.2 and not (3.45 < r <= 5.2 and int((turn(x, z) - 0.06) % 1 * 14) >= 7): put(x, 21, z, 'amethyst_block' if abs(r - 3) < 0.45 else 'dark_oak_planks' if r > 3 else 'purple_glazed_terracotta', **({'facing': 'north'} if r <= 2.55 else {}))
put(C, 22, C, f'{ID}:sorcery_table', facing='south'); nbt[(C, 22, C)] = {'id': f'{ID}:sorcery_table'}
for dx, dz in ((-3, -1), (-3, 0), (-3, 1)): put(C + dx, 22, C + dz, 'bookshelf')
put(C - 3, 23, C - 1, 'bookshelf'); candles(C - 3, 23, C + 1, 4); chest(C, 22, C - 3, 'south', f'{ID}:chests/mage_tower_top')
for k in range(6):          # stones that float around the hat
    a = k * math.tau / 6 + 0.3; x, z = C + round(math.sin(a) * 9.6), C + round(math.cos(a) * 9.6); y = 29 + (k * 5) % 7
    if (x, y, z) not in world and 0 <= x < W and 0 <= z < W: put(x, y, z, 'amethyst_block'); put(x, y + 1, z, 'amethyst_cluster', facing='up', waterlogged=False); put(x, y - 1, z, 'end_rod', facing='down')
entities.append({'pos': [Double(C + 2.5), Double(22), Double(C + 1.5)], 'blockPos': [C + 2, 22, C + 1], 'nbt': {'id': 'minecraft:illusioner', 'PersistenceRequired': True, 'equipment': {'mainhand': {'id': 'minecraft:bow', 'count': 1}}}})
entities.append({'pos': [Double(C - 0.5), Double(15), Double(C + 2.5)], 'blockPos': [C - 1, 15, C + 2], 'nbt': {'id': 'minecraft:witch', 'PersistenceRequired': True}})

palette = {}; blocks = []
for p, state in sorted(world.items(), key=lambda e: (e[0][1], e[0])):
    b = {'pos': list(p), 'state': palette.setdefault(state, len(palette))}
    if p in nbt: b['nbt'] = nbt[p]
    blocks.append(b)
template = {'size': [W, H, W], 'entities': entities, 'blocks': blocks, 'palette': [{'id': n, **({'properties': dict(p)} if p else {})} for n, p in palette], 'DataVersion': 5141}
out = D / 'structure/mage_tower.nbt'; out.parent.mkdir(parents=True, exist_ok=True); out.write_bytes(gzip.compress(b'\x0a\0\0' + tag(template)[1], mtime=0))
# ---- worldgen
w(D / 'worldgen/template_pool/mage_tower.json', {'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'{ID}:mage_tower', 'processors': {'processors': []}, 'projection': 'rigid'}}]})
w(D / 'worldgen/structure/mage_tower.json', {'type': 'minecraft:jigsaw', 'biomes': f'#{ID}:has_structure/mage_tower', 'max_distance_from_center': 80, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'size': 1, 'spawn_overrides': {}, 'start_height': {'absolute': 0}, 'start_pool': f'{ID}:mage_tower', 'step': 'surface_structures', 'terrain_adaptation': 'beard_thin', 'use_expansion_hack': False})
w(D / 'worldgen/structure_set/mage_towers.json', {'placement': {'type': 'minecraft:random_spread', 'salt': 730218845, 'separation': 14, 'spacing': 34}, 'structures': [{'structure': f'{ID}:mage_tower', 'weight': 1}]})
w(D / 'tags/worldgen/biome/has_structure/mage_tower.json', {'values': [*('minecraft:' + b for b in 'plains sunflower_plains meadow snowy_plains savanna swamp cherry_grove'.split()), '#minecraft:is_forest', '#minecraft:is_taiga', '#minecraft:is_hill']})
# ---- loot
item = lambda n, weight=1, lo=1, hi=None: {'type': 'minecraft:item', 'name': n if ':' in n else f'{ID}:{n}', 'weight': weight, **({'modifier': {'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}} if hi else {})}
table = lambda n, weight=1: {'type': 'minecraft:loot_table', 'value': f'{ID}:scrolls/{n}', 'weight': weight}
book = {'type': 'minecraft:item', 'name': 'minecraft:book', 'weight': 2, 'modifier': {'type': 'minecraft:enchant_randomly'}}
uniform = lambda a, b: {'type': 'minecraft:uniform', 'min': a, 'max': b}; gems = [item(f'{s}_gem') for s in 'fire ice lightning water plant earth wind arcane'.split()]
w(D / 'loot_table/chests/mage_tower.json', {'type': 'minecraft:chest', 'pools': [{'rolls': uniform(1, 2), 'entries': [table('common', 6), table('rare', 3), table('epic', 1)]}, {'rolls': uniform(3, 6), 'entries': [item('blank_scroll', 4, 1, 3), item('arcane_ink', 3, 1, 3), item('minecraft:amethyst_shard', 4, 2, 6), item('minecraft:lapis_lazuli', 4, 3, 8), item('minecraft:glowstone_dust', 3, 2, 6), item('minecraft:book', 3, 1, 3), item('minecraft:experience_bottle', 2, 1, 4), item('minecraft:ender_pearl', 1), book]}]})
w(D / 'loot_table/chests/mage_tower_top.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 2, 'entries': [table('rare', 5), table('epic', 4), table('legendary', 1)]}, {'rolls': uniform(1, 2), 'entries': gems}, {'rolls': 1, 'entries': [item('leather_codex', 5), item('gilded_codex', 3), item('minecraft:diamond', 4, 2, 4), item('dragonbone_codex', 1)]}, {'rolls': uniform(2, 4), 'entries': [item('arcane_ink', 4, 2, 4), item('blank_scroll', 3, 2, 4), item('minecraft:gold_ingot', 3, 3, 7), item('minecraft:experience_bottle', 2, 3, 8), book]}]})
print(len(blocks), 'blocks', len(palette), 'states')
