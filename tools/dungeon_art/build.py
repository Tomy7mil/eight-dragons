"""Writes models, data and texts of the dungeons; art.py draws the pictures, mobs.py the creatures."""
import json, sys, zipfile
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book
from mobs_lang import TEXTS

R = Path(__file__).resolve().parents[2]; ID = 'dragon_dungeons'; A = R / f'dungeons/src/main/resources/assets/{ID}'; D = R / f'dungeons/src/main/resources/data/{ID}'
CLIENT = '/root/.gradle/caches/neoformruntime/artifacts/minecraft_26.4.1_client.jar'
LANG = [dict(), dict()]


def w(path, data): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n')
def t(key, en, es): LANG[0][key] = en; LANG[1][key] = es


# ---- blocks

def cube(x0, y0, z0, x1, y1, z1, side, top=None, uv=None, light=0):
    f = {}
    for d in ('north', 'south', 'east', 'west', 'up', 'down'):
        a = (x0, 16 - y1, x1, 16 - y0) if d in ('north', 'south') else (z0, 16 - y1, z1, 16 - y0) if d in ('east', 'west') else (x0, z0, x1, z1)
        f[d] = {'uv': list(uv or a), 'texture': f'#{top or side}' if d in ('up', 'down') else f'#{side}'}
    e = {'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': f}
    if light: e['light_emission'] = light
    return e


def block(name, states, models, item=None):
    w(A / f'blockstates/{name}.json', states)
    for n, m in models.items(): w(A / f'models/block/{n}.json', m)
    if item: w(A / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:block/{item}'}})


def blocks():
    T = lambda n: f'{ID}:block/{n}'; one = lambda n: {'variants': {'': {'model': T(n)}}}
    base = {'side': T('seal_side'), 'top': T('seal_top'), 'particle': T('seal_side')}
    block('dungeon_seal', one('dungeon_seal'), {'dungeon_seal': {'parent': 'minecraft:block/block', 'textures': base, 'elements': [cube(3, 0, 3, 13, 4, 13, 'side', 'top', None), cube(4, 4, 4, 12, 6, 12, 'side', 'top', None)]}})
    block('dungeon_waystone', one('dungeon_waystone'), {'dungeon_waystone': {'parent': 'minecraft:block/block', 'textures': {**base, 'stone': T('waystone')}, 'elements': [cube(1, 0, 1, 15, 3, 15, 'side', 'top'), cube(4, 3, 4, 12, 14, 12, 'stone'), cube(5, 14, 5, 11, 16, 11, 'stone')]}})
    block('seal_barrier', one('seal_barrier'), {'seal_barrier': {'parent': 'minecraft:block/cube_all', 'textures': {'all': {'sprite': T('seal_barrier'), 'force_translucent': True}}}})
    block('reward_chest', one('reward_chest'), {'reward_chest': {'textures': {'particle': 'minecraft:block/dark_oak_planks'}}})
    c = {'all': T('dark_crystal'), 'particle': T('dark_crystal')}; turned = lambda e, a, ax='y': {**e, 'rotation': {'origin': [8, 0, 8], 'axis': ax, 'angle': a}}
    block('dark_crystal', one('dark_crystal'), {'dark_crystal': {'parent': 'minecraft:block/block', 'textures': c, 'elements': [turned(cube(5.5, 0, 5.5, 10.5, 16, 10.5, 'all', light=10), 45), turned(cube(3, 0, 6, 6, 10, 9, 'all', light=10), 22.5), turned(cube(10, 0, 8, 13, 8, 11, 'all', light=10), -22.5), turned(cube(7, 0, 11, 10, 6, 13, 'all', light=10), 45)]}})
    spikes = [cube(0, 0, 0, 16, 16, 16, 'side', 'top')] + [{'from': [0, 16, z], 'to': [16, 32, z], 'shade': False, 'faces': {d: {'uv': [0, 0, 16, 16], 'texture': '#spikes'} for d in ('north', 'south')}} for z in (4, 8, 12)] + [{'from': [x, 16, 0], 'to': [x, 32, 16], 'shade': False, 'faces': {d: {'uv': [0, 0, 16, 16], 'texture': '#spikes'} for d in ('east', 'west')}} for x in (4, 8, 12)]
    for n, side in (('spike_trap', 'seal_side'), ('fire_vent', 'fire_vent')):
        side = 'minecraft:block/polished_blackstone' if n == 'fire_vent' else 'minecraft:block/stone_bricks'; on = {'parent': 'minecraft:block/block', 'textures': {'side': side, 'top': T(n + '_on'), 'spikes': T('spikes'), 'particle': T(n)}, 'elements': spikes if n == 'spike_trap' else spikes[:1]}
        block(n, {'variants': {f'stage={i}': {'model': T(n if i == 0 else n + ('_on' if i == 2 else '_click'))} for i in range(3)}}, {n: {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': side, 'bottom': side, 'top': T(n)}}, n + '_click': {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': side, 'bottom': side, 'top': T(n + '_on')}}, n + '_on': on}, n)
        w(D / f'loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:{n}'}], 'condition': {'type': 'minecraft:survives_explosion'}}]})
    w(R / 'dungeons/src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json', {'values': [f'{ID}:spike_trap', f'{ID}:fire_vent', f'{ID}:dark_crystal']})
    w(D / 'tags/block/loose.json', {'values': [f'{ID}:dark_crystal', '#minecraft:candles', 'minecraft:torch', 'minecraft:wall_torch', 'minecraft:soul_torch', 'minecraft:soul_wall_torch', 'minecraft:copper_torch', 'minecraft:copper_wall_torch', 'minecraft:cobweb', 'minecraft:decorated_pot', 'minecraft:snow', 'minecraft:brown_mushroom', 'olympus_wrath:amphora']})
    for n in ('dungeon_shard', 'dungeon_key', 'escape_rope', 'rare_casket', 'epic_casket', 'legendary_casket', 'treasure_map_1', 'treasure_map_2', 'treasure_map_3'):
        w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/{n}'}}); w(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{n}'}})
    w(A / 'items/dungeon_seeker.json', json.loads(zipfile.ZipFile(CLIENT).read('assets/minecraft/items/compass.json')))


# ---- what is found

def entry(name, weight=1, a=1, b=None):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else f'minecraft:{name}', 'weight': weight}
    if b or a > 1: e['modifier'] = [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b or a}}]
    return e


def pool(rolls, *entries, chance=None):
    p = {'rolls': rolls if isinstance(rolls, int) else {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': list(entries)}
    if chance: p['condition'] = {'type': 'minecraft:random_chance', 'chance': chance}
    return p


def table(name, *pools): w(D / f'loot_table/{name}.json', {'type': 'minecraft:chest', 'pools': list(pools)})
def add(name, target, mod, tab, chance): w(D / f'loot_modifiers/{name}.json', {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': mod}], 'type': 'neoforge:add_table', 'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'neoforge:loot_table_id', 'loot_table_id': f'{ID}:{target}'}, {'type': 'minecraft:random_chance', 'chance': chance}]}, 'table': tab})


def book(weight, lo, hi):
    return {'type': 'minecraft:item', 'name': 'minecraft:book', 'weight': weight, 'modifier': [{'type': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}, 'options': '#minecraft:on_random_loot'}]}


HEARTS = [entry(f'iceandfire:{e}_dragon_heart') for e in ('fire', 'ice', 'lightning')]
BLOOD = [entry(f'iceandfire:{e}_dragon_blood', 2, 1, 2) for e in ('fire', 'ice', 'lightning')]


def loot():
    S = f'{ID}:dungeon_shard'
    tiers = {
        1: ((1, 3), (3, 5), [entry('iron_ingot', 9, 2, 6), entry('gold_ingot', 6, 2, 5), entry('bread', 7, 2, 5), entry('arrow', 7, 6, 16), entry('iceandfire:silver_ingot', 6, 1, 4), entry('lapis_lazuli', 5, 3, 8), entry('emerald', 3, 1, 3), entry('iceandfire:manuscript', 4, 1, 2), book(3, 6, 14)]),
        2: ((2, 4), (3, 6), [entry('gold_ingot', 8, 3, 7), entry('iceandfire:silver_ingot', 8, 2, 6), entry('emerald', 5, 2, 5), entry('diamond', 2, 1, 1), entry('experience_bottle', 6, 2, 5), entry('golden_carrot', 6, 2, 5), entry('iceandfire:dragonbone', 4, 1, 3), entry('iceandfire:manuscript', 4, 1, 3), book(4, 12, 22)]),
        3: ((3, 5), (4, 6), [entry('diamond', 5, 1, 3), entry('emerald', 6, 3, 7), entry('iceandfire:dragonbone', 7, 2, 4), entry('iceandfire:sapphire_gem', 5, 1, 3), entry('golden_apple', 5, 1, 2), entry('experience_bottle', 6, 3, 8), entry('ender_pearl', 4, 1, 3), entry('iceandfire:dragonscales_red', 2, 1, 3), entry('iceandfire:dragonscales_blue', 2, 1, 3), book(5, 20, 30)]),
        4: ((4, 6), (4, 7), [entry('diamond', 7, 2, 4), entry('iceandfire:dragonbone', 8, 3, 6), entry('iceandfire:sapphire_gem', 6, 2, 4), entry('golden_apple', 6, 1, 3), entry('netherite_scrap', 2), entry('iceandfire:dragonscales_red', 3, 2, 4), entry('iceandfire:dragonscales_blue', 3, 2, 4), entry('iceandfire:dragonscales_electric', 3, 2, 4), *BLOOD, book(6, 28, 36)]),
        5: ((5, 8), (5, 7), [entry('diamond', 8, 3, 6), entry('iceandfire:dragonbone', 8, 4, 8), entry('netherite_scrap', 5, 1, 2), entry('enchanted_golden_apple', 1), entry('golden_apple', 6, 2, 4), entry('iceandfire:dragonscales_red', 3, 3, 6), entry('iceandfire:dragonscales_blue', 3, 3, 6), *BLOOD, entry('iceandfire:dragonsteel_fire_ingot', 1), entry('iceandfire:dragonsteel_ice_ingot', 1), book(7, 34, 44)]),
        6: ((7, 11), (6, 8), [entry('diamond', 8, 4, 8), entry('netherite_scrap', 6, 1, 3), entry('netherite_ingot', 2), entry('enchanted_golden_apple', 2), entry('iceandfire:dragonbone', 7, 6, 10), *BLOOD, entry('iceandfire:dragonsteel_fire_ingot', 3, 1, 2), entry('iceandfire:dragonsteel_ice_ingot', 3, 1, 2), entry('iceandfire:dragonsteel_lightning_ingot', 3, 1, 2), *HEARTS, book(8, 42, 54)])}
    for n, (shards, rolls, things) in tiers.items(): table(f'chests/tier_{n}', pool(1, entry(S, 1, *shards)), pool(rolls, *things))
    styles = {'crypt': ['bone', 'soul_lantern', 'iceandfire:witherbone', 'echo_shard'], 'frost': ['blue_ice', 'snowball', 'iceandfire:ice_dragon_blood', 'powder_snow_bucket'], 'roots': ['honey_bottle', 'glow_berries', 'moss_block', 'slime_ball'], 'sand': ['gold_block', 'rabbit_foot', 'cactus', 'suspicious_stew'], 'forge': ['magma_cream', 'blaze_rod', 'iceandfire:fire_dragon_blood', 'ancient_debris'],
              'void': ['chorus_fruit', 'ender_pearl', 'shulker_shell', 'crying_obsidian'], 'abyss': ['prismarine_crystals', 'nautilus_shell', 'heart_of_the_sea', 'iceandfire:shiny_scales'], 'tower': ['name_tag', 'saddle', 'clock', 'book'], 'echo': ['amethyst_shard', 'echo_shard', 'bell', 'music_disc_5']}
    for n, i in styles.items(): table(f'chests/{n}', pool((1, 2), entry(i[0], 6, 1, 4), entry(i[1], 6, 1, 3), entry(i[2], 4, 1, 2), entry(i[3], 1)))
    table('chests/champion', pool(1, entry(S, 1, 3, 5)), pool(1, entry(f'{ID}:rare_casket', 6), entry(f'{ID}:epic_casket', 2)), pool(1, entry('experience_bottle', 1, 6, 12)), pool(1, entry('olympus_wrath:obol', 1, 3, 8)))
    table('chests/conquest', pool(1, entry(S, 1, 10, 16)), pool(1, entry(f'{ID}:dungeon_key')), pool(1, entry(f'{ID}:epic_casket', 3), entry(f'{ID}:legendary_casket', 2)), pool(1, *HEARTS), pool(1, entry('olympus_wrath:tablet_fragment', 1, 1, 3)))
    grades = {'rare': ('rare', [entry('diamond', 1, 2, 4)]), 'epic': ('epic', [entry('netherite_scrap', 1, 1, 2)]), 'legendary': ('legendary', [entry('netherite_ingot'), *HEARTS])}
    for n, (g, fallback) in grades.items():
        table(f'cache/{n}', pool(1, *fallback))
        add(f'cache_{n}_relic', f'cache/{n}', 'dragon_relics', f'dragon_relics:relics/{g}', 1.0); add(f'cache_{n}_scroll', f'cache/{n}', 'dragon_grimoires', f'dragon_grimoires:scrolls/{g}', 1.0)
    for n, (g, relic, scroll) in {1: ('common', .06, .14), 2: ('common', .10, .20), 3: ('rare', .10, .20), 4: ('rare', .16, .28), 5: ('epic', .13, .24), 6: ('epic', .22, .34)}.items():
        add(f'tier_{n}_relic', f'chests/tier_{n}', 'dragon_relics', f'dragon_relics:relics/{g}', relic); add(f'tier_{n}_scroll', f'chests/tier_{n}', 'dragon_grimoires', f'dragon_grimoires:scrolls/{g}', scroll)
    add('conquest_relic', 'chests/conquest', 'dragon_relics', 'dragon_relics:relics/epic', 1.0); add('conquest_scroll', 'chests/conquest', 'dragon_grimoires', 'dragon_grimoires:scrolls/legendary', 0.5)

    # what treasure maps lead to
    M = lambda w1, w2, w3: [entry(f'{ID}:treasure_map_{i}', w) for i, w in ((1, w1), (2, w2), (3, w3)) if w]
    table('chests/treasure_1', pool((3, 5), entry('gold_ingot', 8, 3, 9), entry('emerald', 7, 2, 6), entry('iceandfire:silver_ingot', 7, 3, 8), entry('olympus_wrath:obol', 5, 2, 6), entry('diamond', 2, 1, 2), entry('iceandfire:sapphire_gem', 3, 1, 3)), pool((2, 3), entry('iron_sword', 3), entry('spartan_weaponry_unofficial:iron_saber', 4), entry('spartan_weaponry_unofficial:iron_rapier', 3), entry('golden_apple', 3), entry('experience_bottle', 4, 3, 8), entry('compass', 2), entry('spyglass', 2), book(4, 12, 22)), pool(1, entry(f'{ID}:rare_casket'), chance=.35), pool(1, *M(3, 1, 0), chance=.25))
    table('chests/treasure_2', pool((4, 6), entry('gold_block', 4, 1, 3), entry('emerald', 7, 5, 12), entry('diamond', 6, 2, 5), entry('olympus_wrath:obol', 5, 5, 12), entry('iceandfire:sapphire_gem', 5, 2, 6), entry('iceandfire:dragonbone', 4, 2, 5)), pool(2, entry('diamond_sword', 2), entry('spartan_weaponry_unofficial:diamond_saber', 3), entry('spartan_weaponry_unofficial:diamond_rapier', 3), entry('diamond_chestplate', 2), entry('diamond_boots', 2), entry('golden_apple', 3, 1, 3), book(4, 24, 34)), pool(1, entry(f'{ID}:rare_casket', 3), entry(f'{ID}:epic_casket', 2)), pool(1, *M(0, 3, 1), chance=.25))
    table('chests/treasure_3', pool((5, 7), entry('gold_block', 5, 3, 7), entry('emerald_block', 5, 1, 4), entry('diamond', 7, 5, 10), entry('netherite_scrap', 4, 1, 3), entry('olympus_wrath:obol', 5, 10, 24), entry('iceandfire:dragonbone', 5, 5, 10), *BLOOD), pool(3, entry('spartanfire:dragon_bone_saber', 3), entry('spartanfire:dragon_bone_longsword', 3), entry('spartan_weaponry_unofficial:diamond_greatsword', 3), entry('diamond_chestplate', 2), entry('diamond_helmet', 2), entry('enchanted_golden_apple', 1), book(4, 34, 48)), pool(1, entry(f'{ID}:epic_casket', 3), entry(f'{ID}:legendary_casket', 2)), pool(1, *HEARTS, chance=.5))


def recipes():
    def shaped(name, rows, key, count=1): w(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': key, 'result': {'id': f'{ID}:{name}', 'count': count}})
    S = f'{ID}:dungeon_shard'
    shaped('dungeon_key', ['SDS', ' G ', ' G '], {'S': S, 'D': 'minecraft:diamond', 'G': 'minecraft:gold_ingot'})
    shaped('escape_rope', [' S ', 'RRR', ' R '], {'S': S, 'R': 'minecraft:string'}, 2)
    shaped('dungeon_seeker', [' B ', 'BCB', ' B '], {'B': '#minecraft:stone_bricks', 'C': 'minecraft:compass'})
    shaped('rare_casket', ['SSS', 'SCS', 'SSS'], {'S': S, 'C': 'minecraft:chest'})
    shaped('epic_casket', ['SSS', 'RDR', 'SSS'], {'S': S, 'R': f'{ID}:rare_casket', 'D': 'minecraft:diamond'})
    shaped('legendary_casket', ['SSS', 'EHE', 'SSS'], {'S': S, 'E': f'{ID}:epic_casket', 'H': 'minecraft:netherite_ingot'})
    shaped('spike_trap', ['III', 'BRB', 'BBB'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:stone_bricks', 'R': 'minecraft:redstone'}, 2)
    shaped('fire_vent', ['III', 'BFB', 'BBB'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:polished_blackstone', 'F': 'minecraft:blaze_powder'}, 2)
    recipe_book.unlock('dungeons', {'dungeon_key': S, 'spike_trap': 'minecraft:redstone'})


# ---- where they are

ALL = {'colossus_tower': (['#minecraft:is_forest', '#minecraft:is_taiga', 'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:meadow', 'minecraft:savanna'], 2), 'catacombs': (['#minecraft:is_forest', 'minecraft:plains', 'minecraft:swamp', 'minecraft:dark_forest', 'minecraft:meadow', '#minecraft:is_taiga'], 3),
       'frozen_keep': (['minecraft:snowy_plains', 'minecraft:snowy_taiga', 'minecraft:ice_spikes', 'minecraft:grove', 'minecraft:snowy_slopes'], 4), 'root_warren': (['#minecraft:is_jungle', 'minecraft:dark_forest', 'minecraft:old_growth_birch_forest', 'minecraft:old_growth_pine_taiga', 'minecraft:old_growth_spruce_taiga'], 3),
       'buried_pyramid': (['minecraft:desert'], 5), 'cinder_forge': (['#minecraft:is_badlands', 'minecraft:savanna', 'minecraft:savanna_plateau', 'minecraft:stony_peaks', 'minecraft:windswept_savanna'], 3), 'abyssal_sanctuary': (['#minecraft:is_ocean'], 1), 'void_spire': (['minecraft:end_highlands', 'minecraft:end_midlands'], 1),
       'sunken_belfry': ([{'id': f'dragon_deep:{b}', 'required': False} for b in ('lamp_gardens', 'titan_ossuary', 'hanging_quarter', 'crystal_desert')], 1)}   # in the Echo, the world of the mod deep


def world():
    for n, (biomes, _) in ALL.items():
        w(D / f'tags/worldgen/biome/has_structure/{n}.json', {'values': biomes})
        w(D / f'worldgen/structure/{n}.json', {'type': f'{ID}:dungeon', 'dungeon': n, 'biomes': f'#{ID}:has_structure/{n}', 'spawn_overrides': {c: {'bounding_box': 'piece', 'spawns': []} for c in ('monster', 'ambient', 'underground_water_creature')}, 'step': 'surface_structures', 'terrain_adaptation': 'none' if n in ('abyssal_sanctuary', 'void_spire', 'sunken_belfry') else 'beard_thin'})
    def put(name, names, salt, spacing, separation, zone=None):
        p = {'type': 'minecraft:random_spread', 'salt': salt, 'spacing': spacing, 'separation': separation}
        if zone: p['exclusion_zone'] = {'other_set': zone, 'chunk_count': 8}
        w(D / f'worldgen/structure_set/{name}.json', {'placement': p, 'structures': [{'structure': f'{ID}:{n}', 'weight': ALL[n][1]} for n in names]})
    put('land', [n for n in ALL if n not in ('abyssal_sanctuary', 'void_spire', 'sunken_belfry')], 480915237, 30, 14, 'minecraft:villages'); put('sea', ['abyssal_sanctuary'], 915530217, 40, 18); put('end', ['void_spire'], 217704551, 34, 14); put('echo', ['sunken_belfry'], 604417733, 32, 14)
    w(D / 'tags/worldgen/structure/dungeons.json', {'values': [f'{ID}:{n}' for n in ALL]})


def goals():
    def goal(name, parent, icon, frame, en, es, den, des, xp=0, hidden=False):
        a = {'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'display': {'icon': {'id': icon}, 'title': {'translate': f'advancement.{ID}.{name}'}, 'description': {'translate': f'advancement.{ID}.{name}.desc'}, 'frame': frame}, 'requirements': [['done']]}
        if parent: a['parent'] = f'{ID}:{parent}'
        else: a['display']['background'] = 'minecraft:block/deepslate_bricks'
        if xp: a['rewards'] = {'experience': xp}
        w(D / f'advancement/{name}.json', a); t(f'advancement.{ID}.{name}', en, es); t(f'advancement.{ID}.{name}.desc', den, des)
    goal('root', None, f'{ID}:dungeon_shard', 'task', 'One Floor at a Time', 'Piso a piso', 'Win a floor of any dungeon', 'Supera un piso de cualquier mazmorra')
    goal('tenth_floor', 'root', 'minecraft:ladder', 'goal', 'No Fear of Heights', 'Sin vértigo', 'Win the tenth floor of a dungeon', 'Supera el décimo piso de una mazmorra', 100)
    for n, icon, en, es in (('catacombs', 'minecraft:skeleton_skull', 'Rest in Pieces', 'Descansen en trozos'), ('frozen_keep', 'minecraft:blue_ice', 'Cold Feet', 'Los pies fríos'), ('root_warren', 'minecraft:hanging_roots', 'The Root of Evil', 'La raíz del mal'), ('buried_pyramid', 'minecraft:gold_block', 'Tomb Raider for a Day', 'De tumba en tumba'), ('cinder_forge', 'minecraft:magma_block', 'Out of the Frying Pan', 'De las brasas al fuego'), ('abyssal_sanctuary', 'minecraft:sea_lantern', 'In Deep Water', 'Con el agua al cuello'), ('void_spire', 'minecraft:crying_obsidian', 'Staring Back', 'El vacío te mira'), ('sunken_belfry', 'minecraft:bell', 'For Whom the Bell Tolls', 'Por quién doblan las campanas')):
        goal(n, 'tenth_floor' if n in ('catacombs', 'void_spire', 'sunken_belfry') else 'root', icon, 'goal', en, es, f'Conquer {NAMES[n][0]}', f'Conquista {NAMES[n][1]}', 300)
    goal('colossus_tower', 'tenth_floor', f'{ID}:dungeon_key', 'challenge', 'Top of the World', 'En la cima del mundo', 'Conquer the twenty floors of the Tower of the Colossus', 'Conquista los veinte pisos de la Torre del Coloso', 1000)
    goal('rank_three', 'colossus_tower', f'{ID}:legendary_casket', 'challenge', 'Once More, With Feeling', 'Otra vez, pero peor', 'Conquer a dungeon at rank III or higher', 'Conquista una mazmorra en rango III o más', 1500)
    goal('treasure', 'root', f'{ID}:treasure_map_1', 'goal', 'X Marks the Spot', 'La cruz marca el sitio', 'Dig up the chest that a treasure map leads to', 'Desentierra el cofre al que lleva un mapa del tesoro', 150)
    goal('red_moon', 'root', 'minecraft:redstone', 'goal', 'Until Dawn', 'Hasta que amanezca', 'Defeat eight monsters under a red moon and live to see the sun', 'Acaba con ocho monstruos bajo la luna de sangre y llega vivo al amanecer', 200)


NAMES = {'colossus_tower': ('the Tower of the Colossus', 'la Torre del Coloso'), 'catacombs': ('the Forgotten Catacombs', 'las Catacumbas Olvidadas'), 'frozen_keep': ('the Frozen Keep', 'el Bastión Helado'), 'root_warren': ('the Root Warren', 'la Madriguera de Raíces'), 'buried_pyramid': ('the Buried Pyramid', 'la Pirámide Sepultada'), 'cinder_forge': ('the Cinder Forge', 'la Forja de Ceniza'), 'abyssal_sanctuary': ('the Abyssal Sanctuary', 'el Santuario Abisal'), 'void_spire': ('the Void Spire', 'la Aguja del Vacío'), 'sunken_belfry': ('the Sunken Belfry', 'el Campanario Hundido')}


def texts():
    t(f'itemGroup.{ID}', 'Dungeons', 'Mazmorras')
    for n, (en, es) in NAMES.items(): t(f'structure.{ID}.{n}', en[4:] if en.startswith('the ') else en, es.split(' ', 1)[1])
    for n, en, es in (('crypt', 'Crypt', 'Cripta'), ('frost', 'Halls of Frost', 'Salones de escarcha'), ('roots', 'Roots', 'Raíces'), ('sand', 'Royal Tombs', 'Tumbas reales'), ('forge', 'Forge', 'Forja'), ('void', 'Void', 'Vacío'), ('abyss', 'Abyss', 'Abismo'), ('tower', 'Guard of the Tower', 'Guardia de la torre'), ('echo', 'Those Who Listen', 'Los que escuchan')): t(f'style.{ID}.{n}', en, es)
    for n, en, es in (('waves', 'Defeat every wave', 'Derrota todas las oleadas'), ('siege', 'Hold out until the time is up', 'Resiste hasta que se acabe el tiempo'), ('crystals', 'Break the four dark crystals', 'Rompe los cuatro cristales oscuros'), ('champion', 'Defeat the champion', 'Derrota al campeón'), ('rest', 'A moment of peace', 'Un momento de paz')): t(f'task.{ID}.{n}', en, es)
    t(f'dungeon.{ID}.floor', 'Floor %s: %s', 'Piso %s: %s'); t(f'dungeon.{ID}.number', 'Floor %s', 'Piso %s'); t(f'dungeon.{ID}.ranked', '%s · Rank %s', '%s · Rango %s')
    t(f'bar.{ID}.wave', 'Wave %s of %s', 'Oleada %s de %s'); t(f'bar.{ID}.siege', '%s s left', 'quedan %s s'); t(f'bar.{ID}.crystals', '%s crystals left', 'quedan %s cristales'); t(f'bar.{ID}.rest', '%s left', 'quedan %s')
    M = f'message.{ID}.'
    for k, en, es in (('won', 'Floor cleared', 'Piso superado'), ('won.sub', 'The way is open', 'El camino está abierto'), ('conquered', 'Dungeon conquered!', '¡Conquistada!'), ('rest', 'Nobody lives here. Rest: your wounds close beside the fire', 'Aquí no vive nadie. Descansa: tus heridas se cierran junto al fuego'), ('built', '%s stands here now', '%s: construida aquí'), ('kept', 'The seal protects this floor until you win it', 'El sello protege este piso hasta que lo superes'), ('taken', 'You have already taken your share', 'Ya te has llevado tu parte'),
                      ('waystone', 'It will take you to the last floor you win', 'Te llevará al último piso que superes'), ('no_dungeon', 'There is no dungeon here', 'Aquí no hay ninguna mazmorra'), ('not_yet', 'It only works when the whole dungeon has been conquered', 'Solo funciona cuando se ha conquistado la mazmorra entera'), ('use_key', 'use a dungeon key to climb a rank', 'usa una llave de mazmorra para subir de rango'), ('rank', 'Rank %s', 'Rango %s'),
                      ('ascended', '%s has raised %s to rank %s', '%s ha subido %s al rango %s'), ('seeks', 'It now looks for: %s', 'Ahora busca: %s'), ('found', '%s: %s blocks away', '%s: a %s bloques'), ('not_found', '%s: none nearby. Try somewhere else or in another dimension', '%s: ninguna cerca. Prueba en otra zona o en otra dimensión')): t(M + k, en, es)
    for n, en, es in (('furious', '%s, Furious', '%s de la furia'), ('armored', '%s, Armoured', '%s de hierro'), ('swift', '%s, Swift', '%s del viento'), ('vampiric', '%s, Vampiric', '%s de sangre'), ('volatile', '%s, Volatile', '%s de pólvora'), ('chilling', '%s, Chilling', '%s de escarcha')): t(f'elite.{ID}.{n}', en, es)
    t(f'elite.{ID}.champion', 'Champion: %s', 'Campeón: %s')
    for n, en, es in (('dungeon_seal', 'Dungeon Seal', 'Sello de mazmorra'), ('seal_barrier', 'Curtain of the Seal', 'Cortina del sello'), ('dungeon_waystone', 'Dungeon Waystone', 'Piedra de paso'), ('reward_chest', 'Reward Chest', 'Cofre de recompensa'), ('spike_trap', 'Spike Trap', 'Trampa de pinchos'), ('fire_vent', 'Fire Vent', 'Trampa de fuego'), ('dark_crystal', 'Dark Crystal', 'Cristal oscuro')): t(f'block.{ID}.{n}', en, es)
    for n, en, es, ten, tes in (('dungeon_shard', 'Dungeon Shard', 'Fragmento de mazmorra', 'What the seals leave behind. Eight around a chest make a casket', 'Lo que dejan los sellos. Con ocho alrededor de un cofre se hace una arqueta'), ('dungeon_key', 'Dungeon Key', 'Llave de mazmorra', 'Use it on the last seal of a conquered dungeon to begin again, one rank harder and richer', 'Úsala en el último sello de una mazmorra conquistada para empezar de nuevo, con un rango más de peligro y de botín'),
                                ('escape_rope', 'Escape Rope', 'Cuerda de escape', 'Hold it for two seconds to get out of a dungeon', 'Mantenla dos segundos para salir de una mazmorra'), ('dungeon_seeker', 'Dungeon Compass', 'Brújula de mazmorras', 'Points to the closest dungeon. Crouch and use it to choose which', 'Señala la mazmorra más cercana. Agáchate y úsala para elegir cuál'),
                                ('rare_casket', 'Rare Casket', 'Arqueta rara', 'Holds a rare relic and a rare scroll', 'Guarda una reliquia rara y un pergamino raro'), ('epic_casket', 'Epic Casket', 'Arqueta épica', 'Holds an epic relic and an epic scroll', 'Guarda una reliquia épica y un pergamino épico'), ('legendary_casket', 'Legendary Casket', 'Arqueta legendaria', 'Holds a legendary relic and a legendary scroll', 'Guarda una reliquia legendaria y un pergamino legendario')): t(f'item.{ID}.{n}', en, es); t(f'item.{ID}.{n}.tip', ten, tes)
    for k, en, es in (('shard', 'Every reward chest of a dungeon holds some, more on the higher floors.', 'Los hay en todos los cofres de recompensa de las mazmorras, más cuanto más avanzas.'),
                      ('floors', 'Each floor closes when you go in. Defeat the waves, hold out, break the crystals or beat the champion, and the way opens. Each floor is harder than the last. The chest gives every player a share of their own.', 'Cada piso se cierra al entrar. Derrota las oleadas, resiste, rompe los cristales o vence al campeón y se abrirá el camino. Cada piso es más difícil que el anterior. El cofre le da su propia parte a cada jugador.'),
                      ('seeker', 'Crouch and use it to choose a dungeon; use it to point to the closest one.', 'Agáchate y úsala para elegir una mazmorra; úsala para que señale la más cercana.'),
                      ('places', 'Tower of the Colossus (20 floors): forests, taigas, plains. Catacombs (12): plains, forests, swamps. Frozen Keep: snow. Root Warren: jungles and old forests. Buried Pyramid: deserts. Cinder Forge: badlands and savannas. Abyssal Sanctuary: oceans. Void Spire (12): the outer End. Sunken Belfry (10): the Echo, behind the frame of an ancient city.', 'Torre del Coloso (20 pisos): bosques, taigas y llanuras. Catacumbas (12): llanuras, bosques y pantanos. Bastión Helado: nieve. Madriguera de Raíces: junglas y bosques viejos. Pirámide Sepultada: desiertos. Forja de Ceniza: badlands y sabanas. Santuario Abisal: océanos. Aguja del Vacío (12): islas exteriores del End. Campanario Hundido (10): el Eco, tras el marco de una ciudad antigua.'),
                      ('key', 'One comes in the last chest of every dungeon. Used on its last seal, the whole dungeon begins again at the next rank: stronger enemies and better loot.', 'En el último cofre de cada mazmorra hay una. Si la usas en su último sello, la mazmorra entera vuelve a empezar en el rango siguiente: enemigos más fuertes y mejor botín.'),
                      ('map', 'Use it to unroll it: it shows a stretch of land not far away with a cross. The chest lies three blocks under it, and somebody still keeps watch. Found in chests, shipwrecks and taverns; cartographers sell them too.', 'Úsalo para desenrollarlo: enseña una zona cercana con una cruz. El cofre está tres bloques debajo, y alguien sigue vigilándolo. Sale en cofres, naufragios y tabernas; los cartógrafos también los venden.'),
                      ('rope', 'Takes you out of the dungeon, to its front door. The floors that you have won stay won, and the waystone of the entrance takes you back to the last one.', 'Te saca de la mazmorra, a su entrada. Los pisos superados siguen superados, y la piedra de paso de la entrada te devuelve al último.'),
                      ('casket', 'Made with shards, and found where the champions fall. Open it for a relic and a scroll of its rarity.', 'Se hace con fragmentos, y las dejan los campeones. Ábrela para sacar una reliquia y un pergamino de su rareza.')): t(f'jei.{ID}.{k}', en, es)
    for n, en, es in ((1, "Sailor's Treasure Map", 'Mapa del tesoro de marinero'), (2, "Captain's Treasure Map", 'Mapa del tesoro de capitán'), (3, "King's Treasure Map", 'Mapa del tesoro de rey')): t(f'item.{ID}.treasure_map_{n}', en, es)
    t(f'item.{ID}.treasure_map.use', 'Use it to unroll it', 'Úsalo para desenrollarlo'); t(f'item.{ID}.treasure_map.worth', 'Treasure: %s', 'Tesoro: %s'); t(f'map.{ID}.name', 'Treasure of %s', 'Tesoro %s'); t(f'map.{ID}.dig', 'Three blocks under the cross', 'Tres bloques bajo la cruz')
    t(f'entity.{ID}.captain', 'Ghost of %s', 'Fantasma %s')
    owners = "Tooth Jack|Marta the Dry|Captain Salazar|The One-Eyed Abbess|Bartolo Ninefingers|Inés Blackwater|The Widow Garza|Old Lobo|Ginés the Mute|Lady Cuervo|Tomé Shipless|The Baker of Rota|Brother Odón|Red Sancha|The Drowned Twins|King Ramiro the Brief", "de Juan Muelas|de Marta la Seca|del capitán Salazar|de la abadesa Tuerta|de Bartolo Nueve Dedos|de Inés Aguanegra|de la viuda Garza|del viejo Lobo|de Ginés el Mudo|de doña Cuervo|de Tomé Sinbarco|del panadero de Rota|de fray Odón|de Sancha la Roja|de los gemelos ahogados|del rey Ramiro el Breve"
    for i, (en, es) in enumerate(zip(*(o.split('|') for o in owners))): t(f'map.{ID}.owner.{i}', en, es)
    hints = ("«Whoever finds it, may it do them more good than me.»", "«Quien lo encuentre, que le aproveche más que a mí.»"), ("«I did not trust the bank. Nor the sailors.»", "«No me fiaba del banco. Ni de los marineros.»"), ("«If you hear footsteps when you open it, do not turn round.»", "«Si al abrirlo oyes pasos, no te vuelvas.»"), ("«My crew still keeps watch. They were never paid.»", "«Mi tripulación sigue de guardia. Nunca les pagué.»"), ("«Dig by day. Believe me.»", "«Cava de día. Hazme caso.»"), ("«There was more, but I got thirsty.»", "«Había más, pero me entró sed.»"), ("«For my daughter, if she ever learns to read maps.»", "«Para mi hija, si algún día aprende a leer mapas.»"), ("«The skull is only a decoration. I think.»", "«La calavera es solo un adorno. Creo.»")
    for i, (en, es) in enumerate(hints): t(f'map.{ID}.hint.{i}', en, es)
    for k, en, es in (('treasure', 'You are not the only one who came for it…', 'No eres el único que ha venido a por él…'), ('map_elsewhere', 'This map is of the overworld', 'Este mapa es de la superficie'), ('map_water', 'You recognise nothing on it from here. Try farther inland', 'Desde aquí no reconoces nada. Prueba más tierra adentro'),
                      ('red_moon', 'Blood Moon', 'Luna de sangre'), ('red_moon.sub', 'Nobody sleeps tonight', 'Esta noche no duerme nadie'), ('red_moon.sleep', 'Who could sleep under a moon like that?', '¿Quién puede dormir con esa luna?'), ('red_moon.count', 'Blood moon: %s fallen', 'Luna de sangre: %s caídos'),
                      ('red_moon.over', 'The moon turns pale again. It is over', 'La luna vuelve a palidecer. Ya ha pasado'), ('red_moon.paid', 'Dawn finds you alive, with %s monsters less in the world. The night leaves you something', 'El amanecer te encuentra vivo, con %s monstruos menos en el mundo. La noche te deja algo')): t(f'message.{ID}.{k}', en, es)
    for k, (en, es) in TEXTS.items(): t(k, en, es)


if __name__ == '__main__':
    blocks(); loot(); recipes(); world(); goals(); texts()
    for l, i in (('en_us', 0), ('es_es', 1), ('es_mx', 1)): w(A / f'lang/{l}.json', LANG[i])
