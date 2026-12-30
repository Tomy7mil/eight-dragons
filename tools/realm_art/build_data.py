"""World generation, loot and biomes of the villages and cities."""
import json
from pathlib import Path
R = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/data/dragon_realms'
ID = 'dragon_realms'


def write(path, data):
    p = R / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n')


# ---- where every lineage lives
HAMLETS = {
    'human': ['plains', 'sunflower_plains', 'forest', 'meadow', 'flower_forest'],
    'elf': ['forest', 'birch_forest', 'old_growth_birch_forest', 'flower_forest', 'jungle', 'sparse_jungle', 'dappled_forest'],
    'dwarf': ['windswept_hills', 'windswept_forest', 'windswept_gravelly_hills', 'stony_shore', 'taiga', 'snowy_taiga', 'grove', 'meadow', 'old_growth_pine_taiga'],
    'orc': ['savanna', 'savanna_plateau', 'badlands', 'wooded_badlands', 'swamp', 'plains', 'taiga', 'windswept_savanna'],
    'dragonborn': ['badlands', 'eroded_badlands', 'wooded_badlands', 'desert', 'savanna_plateau', 'windswept_savanna', 'stony_shore', 'windswept_gravelly_hills'],
    'feline': ['desert', 'savanna', 'savanna_plateau'],
    'lycan': ['dark_forest', 'taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga', 'snowy_taiga'],
    'tiefling': ['dark_forest', 'badlands', 'swamp', 'pale_garden', 'mangrove_swamp'],
    'triton': ['ocean', 'lukewarm_ocean', 'cold_ocean', 'warm_ocean', 'beach', 'deep_lukewarm_ocean', 'deep_ocean', 'deep_cold_ocean'],
    'fae': ['flower_forest', 'cherry_grove', 'mushroom_fields', 'meadow', 'birch_forest', 'sunflower_plains', 'dappled_forest'],
    'revenant': ['pale_garden', 'swamp', 'dark_forest', 'snowy_plains', 'old_growth_spruce_taiga', 'mangrove_swamp'],
    'stonekin': ['meadow', 'windswept_hills', 'taiga', 'stony_shore', 'plains', 'old_growth_spruce_taiga', 'snowy_plains'],
}
WEIGHTS = {'human': 2, 'triton': 4, 'dwarf': 4, 'feline': 4, 'dragonborn': 4, 'lycan': 4, 'tiefling': 4, 'revenant': 4, 'elf': 3, 'fae': 4, 'orc': 3, 'stonekin': 3}
HAMLET_FAITHS = {'human': ['catholic', 'catholic', 'catholic', 'old'], 'tiefling': ['satanic', 'satanic', 'old'], 'revenant': ['old', 'old', 'satanic']}
TOWNS = {
    'human': (['plains', 'sunflower_plains', 'forest', 'meadow', 'birch_forest', 'flower_forest', 'taiga', 'dappled_forest', 'snowy_plains'], 5, ['catholic', 'catholic', 'catholic', 'old', 'satanic']),
    'feline': (['desert', 'savanna', 'savanna_plateau'], 5, ['old', 'old', 'catholic', 'satanic']),
    'elf': (['forest', 'birch_forest', 'flower_forest', 'old_growth_birch_forest', 'dappled_forest'], 2, ['old']),
    'dwarf': (['taiga', 'snowy_taiga', 'snowy_plains', 'windswept_hills', 'windswept_forest'], 3, ['old', 'old', 'catholic']),
    'tiefling': (['dark_forest', 'swamp', 'badlands', 'wooded_badlands'], 3, ['satanic']),
    'lycan': (['taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga', 'dark_forest'], 2, ['old']),
    'dragonborn': (['badlands', 'wooded_badlands', 'savanna_plateau', 'desert'], 3, ['old', 'satanic']),
}
CITY = ['plains', 'sunflower_plains', 'forest', 'meadow', 'birch_forest', 'flower_forest', 'savanna', 'savanna_plateau', 'taiga', 'snowy_plains', 'desert', 'dark_forest', 'swamp', 'badlands', 'wooded_badlands', 'dappled_forest', 'old_growth_birch_forest', 'snowy_taiga']
CITIES = {'catholic': [b for b in CITY if b not in ('dark_forest', 'swamp', 'badlands', 'wooded_badlands')], 'satanic': [b for b in CITY if b not in ('sunflower_plains', 'flower_forest', 'meadow')]}

# where the crowns of Crowns.java may stand
KINGDOMS = {
    'catholic': ['plains', 'sunflower_plains', 'meadow', 'forest', 'birch_forest', 'snowy_plains', 'dappled_forest'],
    'satanic': ['dark_forest', 'swamp', 'badlands', 'wooded_badlands', 'plains', 'forest'],
    'elf': ['forest', 'birch_forest', 'old_growth_birch_forest', 'flower_forest', 'jungle', 'sparse_jungle', 'dappled_forest'],
    'dwarf': ['taiga', 'snowy_taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga', 'windswept_hills', 'snowy_plains', 'grove'],
    'orc': ['savanna', 'savanna_plateau', 'swamp', 'taiga', 'windswept_savanna', 'wooded_badlands'],
    'feline': ['desert', 'savanna', 'savanna_plateau'],
}

INNS = {
    'human': ['plains', 'sunflower_plains', 'forest', 'meadow', 'birch_forest', 'snowy_plains', 'dappled_forest'], 'elf': ['forest', 'birch_forest', 'flower_forest', 'old_growth_birch_forest'],
    'dwarf': ['taiga', 'snowy_taiga', 'old_growth_pine_taiga', 'grove', 'snowy_plains'], 'feline': ['desert', 'savanna', 'savanna_plateau'], 'orc': ['savanna', 'badlands', 'wooded_badlands', 'swamp'], 'tiefling': ['dark_forest', 'swamp', 'pale_garden'],
}
WILDS = sorted({b for k, v in HAMLETS.items() if k != 'triton' for b in v} - {'stony_shore'})
GREEN = ['plains', 'sunflower_plains', 'forest', 'birch_forest', 'dark_forest', 'taiga', 'old_growth_spruce_taiga', 'meadow', 'snowy_plains', 'swamp', 'dappled_forest', 'old_growth_birch_forest', 'flower_forest']
# name: sort, lineages, biomes, weight
SIGHTS = {
    'wayside_shrine': ('wayside_shrine', ['human'], GREEN, 6), 'watchtower': ('watchtower', ['human', 'dwarf'], WILDS, 5), 'ruined_chapel': ('ruined_chapel', ['human'], GREEN, 5),
    'bandit_camp': ('bandit_camp', ['human'], WILDS, 9), 'toll_bridge': ('toll_bridge', ['human'], ['river', 'frozen_river'], 1),
    **{f'ruin_{r}': ('ruin', [r], b, 2) for r, b in HAMLETS.items() if r != 'triton'}, 'ruin_triton': ('ruin', ['triton'], ['beach', 'stony_shore', 'mangrove_swamp'], 2),
}


def biome_tag(name, biomes):
    write(f'tags/worldgen/biome/has_structure/{name}.json', {'values': [{'id': f'minecraft:{b}', 'required': False} for b in biomes]})


def structure(name, kind, race, faiths, biomes):
    biome_tag(name, biomes)
    write(f'worldgen/structure/{name}.json', {
        'type': f'{ID}:place', 'kind': kind, 'race': race, 'faiths': faiths, 'biomes': f'#{ID}:has_structure/{name}', 'step': 'surface_structures', 'terrain_adaptation': 'none',
        'spawn_overrides': {k: {'bounding_box': 'full', 'spawns': []} for k in ('monster', 'ambient')}})


def structures():
    for race, biomes in HAMLETS.items():
        structure(f'hamlet_{race}', 'hamlet', race, HAMLET_FAITHS.get(race, ['old']), biomes)
    for race, (biomes, _, faiths) in TOWNS.items():
        structure(f'town_{race}', 'town', race, faiths, biomes)
    for faith, biomes in CITIES.items():
        structure(f'city_{faith}', 'city', 'human', [faith], biomes)
    for race, biomes in HAMLETS.items():
        if race != 'triton':
            structure(f'big_hamlet_{race}', 'big_hamlet', race, HAMLET_FAITHS.get(race, ['old']), biomes)
    for race, biomes in INNS.items():
        structure(f'inn_{race}', 'inn', race, ['old', 'catholic'] if race == 'human' else ['satanic', 'old'] if race == 'tiefling' else ['old'], biomes)
    for name, (sort, races, biomes, _) in SIGHTS.items():
        biome_tag(name, biomes)
        write(f'worldgen/structure/{name}.json', {'type': f'{ID}:sight', 'sort': sort, 'races': races, 'biomes': f'#{ID}:has_structure/{name}', 'step': 'surface_structures', 'terrain_adaptation': 'none', 'spawn_overrides': {}})
    for crown, biomes in KINGDOMS.items():
        biome_tag(f'kingdom_{crown}', biomes)
    # which crown it is comes from the biome
    structure('kingdom', 'kingdom', 'human', ['catholic'], sorted({b for biomes in KINGDOMS.values() for b in biomes}))
    write('worldgen/structure_set/kingdoms.json', {'placement': {'type': f'{ID}:cluster', 'salt': 918273645, 'spacing': 140, 'separation': 64}, 'structures': [{'structure': f'{ID}:kingdom', 'weight': 1}]})

    def group(name, salt, spacing, separation, all):
        write(f'worldgen/structure_set/{name}.json', {'placement': {'type': 'minecraft:random_spread', 'salt': salt, 'spacing': spacing, 'separation': separation}, 'structures': [{'structure': f'{ID}:{n}', 'weight': w} for n, w in all]})
    group('hamlets', 918273641, 27, 13, [(f'hamlet_{r}', WEIGHTS[r]) for r in HAMLETS])
    group('inns', 918273646, 40, 18, [(f'inn_{r}', 1) for r in INNS])
    group('sights', 918273647, 16, 7, [(n, v[3]) for n, v in SIGHTS.items() if v[0] != 'toll_bridge'])
    group('bridges', 918273648, 11, 4, [('toll_bridge', 1)])
    group('big_hamlets', 918273644, 46, 24, [(f'big_hamlet_{r}', WEIGHTS[r]) for r in HAMLETS if r != 'triton'])
    group('towns', 918273642, 30, 16, [(f'town_{r}', TOWNS[r][1]) for r in TOWNS])
    group('cities', 918273643, 48, 24, [(f'city_{f}', 1) for f in CITIES])
    write('tags/worldgen/structure/realms.json', {'values': [f'{ID}:hamlet_{r}' for r in HAMLETS] + [f'{ID}:kingdom'] + [f'{ID}:inn_{r}' for r in INNS] + [f'{ID}:big_hamlet_{r}' for r in HAMLETS if r != 'triton'] + [f'{ID}:town_{r}' for r in TOWNS] + [f'{ID}:city_{f}' for f in CITIES]})


# ---- what is in the chests; things of mods that may be missing go through tags
OPTIONAL = {
    'magic': ['dragon_grimoires:novice_grimoire', 'dragon_grimoires:apprentice_wand', 'dragon_grimoires:arcane_ink', 'dragon_grimoires:blank_scroll', 'dragon_grimoires:leather_codex', 'dragon_grimoires:apprentice_hat', 'dragon_grimoires:apprentice_robe'],
    'gems': [f'dragon_grimoires:{e}_gem' for e in ('fire', 'ice', 'lightning', 'earth', 'plant', 'water', 'wind', 'arcane')],
    'jewels': [f'dragon_relics:{n}' for n in ('mana_ring', 'greed_ring', 'hawk_ring', 'magnet_ring', 'arcane_circlet', 'treasure_necklace', 'lucky_die', 'rune_bracelet', 'duelist_gloves')],
    'treasure': [f'dragon_relics:{n}' for n in ('dragon_crown', 'phoenix_amulet', 'thief_gloves', 'shadow_cape', 'mirror_charm', 'titan_seal', 'hourglass', 'void_ring')] + ['dragon_dungeons:epic_casket', 'dragon_grimoires:gilded_codex'],
    'trinkets': ['dragon_relics:relic_dust', 'dragon_dungeons:dungeon_shard', 'dragon_relics:miner_lamp', 'dragon_relics:tool_belt', 'dragon_relics:gardener_gloves', 'dragon_packs:satchel', 'dragon_dungeons:escape_rope'],
    'keys': ['dragon_dungeons:dungeon_key', 'dragon_dungeons:dungeon_seeker', 'dragon_dungeons:rare_casket'],
    'arms': [f'spartan_weaponry_unofficial:iron_{w}' for w in ('longsword', 'halberd', 'spear', 'rapier', 'warhammer', 'glaive')] + ['iceandfire:silver_sword', 'iceandfire:silver_axe'],
}


def tags():
    for name, items in OPTIONAL.items():
        write(f'tags/item/loot/{name}.json', {'values': [{'id': i, 'required': False} for i in items]})


def item(name, weight=5, low=1, high=1, enchant=0):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else f'minecraft:{name}', 'weight': weight}
    if name.startswith('#'):
        e = {'type': 'minecraft:tag', 'items': f'#{ID}:loot/{name[1:]}', 'expand': True, 'weight': weight}
    mods = []
    if high > 1:
        mods.append({'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}})
    if enchant:
        mods.append({'type': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': enchant, 'max': enchant + 8}, 'options': '#minecraft:on_random_loot'})
    if mods:
        e['modifier'] = mods
    return e


def table(name, *pools):
    write(f'loot_table/chests/{name}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': r if isinstance(r, int) else {'type': 'minecraft:uniform', 'min': r[0], 'max': r[1]}, 'entries': es} for r, es in pools]})


def faith(name):
    return 1, [{'type': 'minecraft:loot_table', 'value': f'{ID}:faith/{name}'}]


def empty(weight):
    return {'type': 'minecraft:empty', 'weight': weight}


def loot():
    food = [item('bread', 8, 1, 4), item('apple', 6, 1, 4), item('baked_potato', 5, 1, 4), item('carrot', 5, 1, 5), item('cooked_chicken', 3, 1, 3), item('wheat', 6, 2, 8), item('egg', 3, 1, 5), item('beetroot', 3, 1, 4), item('honey_bottle', 1), item('pumpkin_pie', 2, 1, 2), item('cookie', 3, 2, 6)]
    table('house_junk', ((0, 3), [item('stick', 5, 1, 4), item('string', 4, 1, 3), item('wheat', 5, 1, 4), item('bowl', 3), item('paper', 2, 1, 3), item('coal', 3, 1, 3), item('potato', 4, 1, 3), item('leather', 2), item('emerald', 1), empty(6)]))
    table('house_food', ((2, 5), food), (1, [item('emerald', 1), empty(5)]))
    table('house', ((2, 5), [item('emerald', 6, 1, 3), item('bread', 6, 1, 3), item('candle', 4, 1, 3), item('book', 3), item('iron_nugget', 5, 2, 8), item('gold_nugget', 4, 2, 7), item('string', 4, 1, 4), item('leather', 4, 1, 3), item('clock', 1), item('compass', 1), item('shears', 2), item('white_wool', 3, 1, 3), item('iceandfire:silver_nugget', 3, 1, 5), item('#trinkets', 1)]),
          (1, [item('emerald', 3, 2, 5), item('gold_ingot', 2), empty(6)]))
    table('rich_house', ((4, 7), [item('emerald', 9, 2, 6), item('gold_ingot', 6, 1, 4), item('iceandfire:silver_ingot', 5, 1, 4), item('golden_carrot', 3, 1, 3), item('book', 3, enchant=10), item('clock', 2), item('lapis_lazuli', 4, 2, 6), item('experience_bottle', 3, 1, 4), item('name_tag', 1), item('saddle', 1), item('painting', 2)]),
          (1, [item('diamond', 4, 1, 2), item('iceandfire:sapphire_gem', 3), item('golden_apple', 2), item('#jewels', 2), item('#magic', 2), empty(6)]))
    table('shop_food', ((4, 7), food + [item('cooked_beef', 4, 1, 4), item('cake', 1), item('golden_carrot', 1, 1, 2)]), (1, [item('emerald', 4, 1, 4), empty(3)]))
    table('shop_smith', ((3, 6), [item('iron_ingot', 9, 1, 5), item('coal', 6, 2, 8), item('gold_ingot', 3, 1, 3), item('iceandfire:silver_ingot', 4, 1, 4), item('copper_ingot', 4, 1, 5), item('iron_sword', 3, enchant=6), item('iron_pickaxe', 3), item('iron_axe', 3), item('iron_chestplate', 2), item('iron_helmet', 2), item('shield', 2), item('chainmail_chestplate', 2), item('#arms', 4), item('diamond', 1)]),
          (1, [item('emerald', 4, 1, 5), empty(3)]))
    table('shop_mage', ((3, 5), [item('book', 5, enchant=12), item('lapis_lazuli', 6, 2, 8), item('glowstone_dust', 5, 2, 6), item('redstone', 5, 2, 8), item('experience_bottle', 5, 1, 4), item('amethyst_shard', 5, 1, 5), item('ender_pearl', 2, 1, 2), item('blaze_powder', 2, 1, 2), item('iceandfire:fire_lily', 2), item('iceandfire:frost_lily', 2), item('iceandfire:pixie_dust', 3, 1, 3), item('#magic', 5), item('#gems', 3)]),
          (1, [item('emerald', 4, 1, 5), empty(3)]))
    table('shop_cloth', ((3, 6), [item(f'{c}_wool', 3, 1, 5) for c in ('white', 'red', 'blue', 'green', 'yellow', 'purple')] + [item('string', 5, 2, 8), item('leather', 4, 1, 4), item('leather_chestplate', 2), item('leather_boots', 2), item('red_carpet', 3, 1, 4), item('iceandfire:amphithere_feather', 1)]), (1, [item('emerald', 4, 2, 6), empty(2)]))
    table('shop_hunt', ((3, 6), [item('arrow', 8, 4, 16), item('bow', 3, enchant=5), item('leather', 5, 1, 5), item('rabbit_hide', 3, 1, 4), item('cooked_venison' if False else 'cooked_mutton', 4, 1, 4), item('crossbow', 2), item('feather', 5, 2, 6), item('lead', 2), item('spectral_arrow', 2, 2, 6), item('iceandfire:dragonbone_arrow', 1, 2, 5), item('iceandfire:hydra_arrow' if False else 'flint', 3, 1, 4)]), (1, [item('emerald', 4, 1, 4), empty(3)]))
    table('tavern', ((3, 6), food + [item('honey_bottle', 4, 1, 3), item('mushroom_stew', 3), item('rabbit_stew', 2), item('glass_bottle', 4, 1, 4), item('cooked_porkchop', 4, 1, 4)]), (1, [item('emerald', 4, 1, 5), item('gold_nugget', 3, 3, 9), empty(3)]))
    table('barracks', ((3, 6), [item('arrow', 8, 4, 16), item('bread', 6, 1, 4), item('cooked_beef', 4, 1, 3), item('iron_sword', 3, enchant=8), item('shield', 3), item('iron_helmet', 2), item('iron_chestplate', 2, enchant=5), item('iron_leggings', 2), item('iron_boots', 2), item('chainmail_chestplate', 3), item('crossbow', 2, enchant=5), item('#arms', 5), item('golden_apple', 1)]), (1, [item('emerald', 4, 1, 6), empty(2)]))
    table('temple_catholic', ((4, 7), [item('gold_ingot', 7, 1, 4), item('candle', 5, 1, 4), item('book', 4, enchant=15), item('golden_apple', 3), item('emerald', 7, 2, 6), item('bell', 1), item('iceandfire:silver_ingot', 5, 1, 4), item('experience_bottle', 4, 2, 5), item('white_banner', 1), item('quartz', 3, 2, 6)]),
          (1, [item('diamond', 3, 1, 2), item('#jewels', 3), item('totem_of_undying', 1), item('golden_sword', 2, enchant=20), empty(4)]), faith('catholic'))
    table('temple_satanic', ((4, 7), [item('blaze_powder', 5, 1, 4), item('nether_wart', 4, 1, 5), item('obsidian', 4, 1, 4), item('book', 4, enchant=15), item('bone', 5, 2, 6), item('emerald', 7, 2, 6), item('red_candle', 4, 1, 4), item('ghast_tear', 2), item('magma_cream', 3, 1, 3), item('experience_bottle', 4, 2, 5), item('redstone', 4, 3, 9), item('#gems', 2)]),
          (1, [item('diamond', 3, 1, 2), item('#jewels', 3), item('wither_skeleton_skull', 1), item('netherite_scrap', 1), item('golden_axe', 2, enchant=20), empty(4)]), faith('satanic'))
    table('temple_old', ((3, 6), [item('emerald', 6, 1, 4), item('amethyst_shard', 5, 1, 4), item('candle', 5, 1, 3), item('honeycomb', 4, 1, 4), item('golden_carrot', 3, 1, 3), item('experience_bottle', 4, 1, 4), item('book', 3, enchant=10), item('#trinkets', 3), item('iceandfire:pixie_dust', 3, 1, 3)]), (1, [item('#jewels', 2), item('diamond', 2), empty(5)]), faith('old'))
    table('vault', ((6, 9), [item('gold_ingot', 9, 3, 9), item('emerald', 9, 4, 12), item('diamond', 6, 1, 4), item('iceandfire:sapphire_gem', 5, 1, 4), item('iceandfire:silver_block', 2), item('gold_block', 3, 1, 2), item('golden_apple', 4, 1, 3), item('ancient_debris', 1), item('book', 4, enchant=28), item('diamond_sword', 2, enchant=22), item('diamond_chestplate', 1, enchant=22), item('iceandfire:dragonbone', 3, 2, 5)]),
          (1, [item('#treasure', 4), item('#jewels', 5), item('#keys', 5), item('enchanted_golden_apple', 1), item('netherite_ingot', 1)]))
    table('smugglers', ((3, 6), [item('emerald', 7, 2, 7), item('gunpowder', 5, 1, 5), item('gold_ingot', 4, 1, 4), item('ender_pearl', 3, 1, 3), item('spyglass', 2), item('tnt', 2, 1, 2), item('invisibility' if False else 'phantom_membrane', 3, 1, 3), item('book', 3, enchant=14), item('#trinkets', 4), item('#keys', 2), item('diamond', 2)]))
    table('royal', ((5, 8), [item('gold_ingot', 8, 3, 8), item('emerald', 9, 4, 10), item('diamond', 5, 1, 3), item('iceandfire:sapphire_gem', 5, 1, 3), item('golden_apple', 4, 1, 2), item('clock', 2), item('book', 4, enchant=24), item('goat_horn', 1), item('name_tag', 2), item('golden_carrot', 4, 2, 6), item('experience_bottle', 4, 3, 7), item('painting', 2)]),
          (1, [item('#treasure', 3), item('#jewels', 6), item('#keys', 3), item('diamond_helmet', 1, enchant=24), empty(3)]))
    table('library', ((4, 7), [item('book', 9, 1, 4), item('paper', 6, 2, 8), item('writable_book', 4), item('ink_sac', 4, 1, 4), item('feather', 3, 1, 4), item('lapis_lazuli', 5, 2, 7), item('candle', 3, 1, 3), item('map', 3), item('experience_bottle', 3, 1, 3), item('#magic', 4)]),
          (1, [item('book', 6, enchant=18), item('#gems', 3), item('emerald', 4, 1, 4), empty(2)]))
    table('thieves', ((4, 7), [item('emerald', 8, 3, 9), item('gold_ingot', 6, 2, 6), item('ender_pearl', 4, 1, 3), item('spyglass', 2), item('lead', 2), item('tripwire_hook', 4, 1, 3), item('iron_sword', 3, enchant=12), item('leather_boots', 2, enchant=15), item('gunpowder', 4, 1, 5), item('#trinkets', 5), item('#keys', 4), item('diamond', 3, 1, 2)]),
          (1, [item('#jewels', 5), item('#treasure', 1), empty(4)]))
    table('shrine', ((1, 3), [item('candle', 5, 1, 2), item('emerald', 4, 1, 2), item('bread', 4, 1, 2), item('gold_nugget', 4, 1, 5), item('poppy', 2), item('honeycomb', 3), item('golden_carrot', 1), item('#trinkets', 1), empty(3)]))
    table('watchtower', ((3, 5), [item('arrow', 8, 4, 14), item('spyglass', 3), item('map', 4), item('compass', 3), item('iron_ingot', 5, 1, 4), item('crossbow', 3, enchant=10), item('shield', 2), item('cooked_beef', 3, 1, 3), item('emerald', 4, 1, 4), item('#arms', 4)]), (1, [item('iron_chestplate', 3, enchant=10), item('#trinkets', 2), empty(4)]))
    table('chapel', ((3, 5), [item('candle', 6, 1, 4), item('book', 5, enchant=12), item('gold_ingot', 4, 1, 3), item('iceandfire:silver_ingot', 5, 1, 4), item('emerald', 5, 1, 4), item('experience_bottle', 3, 1, 3), item('golden_apple', 2)]), (1, [item('#jewels', 2), item('#magic', 3), empty(4)]))
    table('crypt', ((3, 6), [item('bone', 7, 2, 6), item('gold_ingot', 5, 1, 4), item('emerald', 5, 2, 5), item('iron_sword', 3, enchant=16), item('soul_lantern', 3, 1, 2), item('amethyst_shard', 4, 1, 4), item('experience_bottle', 4, 2, 5), item('diamond', 2, 1, 2), item('#trinkets', 4)]), (1, [item('#jewels', 4), item('#keys', 3), item('#treasure', 1), empty(3)]))
    table('bandits', ((3, 6), [item('emerald', 8, 2, 6), item('gold_nugget', 5, 4, 14), item('iron_ingot', 5, 1, 5), item('bread', 4, 1, 4), item('leather', 4, 1, 4), item('arrow', 5, 4, 12), item('lead', 2), item('gunpowder', 3, 1, 4), item('iron_axe', 2, enchant=8), item('red_wool', 3, 1, 4), item('clock', 1), item('#trinkets', 3)]), (1, [item('gold_ingot', 4, 2, 5), item('#jewels', 2), item('#arms', 4), item('diamond', 2), empty(3)]))
    table('toll', ((4, 7), [item('emerald', 9, 2, 6), item('gold_nugget', 8, 5, 16), item('gold_ingot', 4, 1, 4), item('paper', 4, 1, 5), item('ink_sac', 3, 1, 3), item('iron_sword', 2, enchant=8), item('bread', 3, 1, 3), item('fishing_rod', 3, enchant=10), item('salmon', 3, 1, 4)]), (1, [item('#trinkets', 3), item('diamond', 1), empty(4)]))
    table('ruins', ((4, 7), [item('emerald', 6, 2, 5), item('gold_ingot', 6, 1, 5), item('iceandfire:silver_ingot', 5, 1, 5), item('amethyst_shard', 5, 1, 5), item('book', 5, enchant=18), item('lapis_lazuli', 4, 2, 6), item('experience_bottle', 5, 2, 5), item('decorated_pot', 2), item('iceandfire:dragonbone', 3, 1, 3), item('golden_apple', 2)]), (1, [item('#jewels', 4), item('#keys', 5), item('#magic', 4), item('#treasure', 1), empty(2)]))
    table('grave', ((2, 4), [item('bone', 8, 1, 5), item('rotten_flesh', 5, 1, 4), item('gold_nugget', 4, 2, 8), item('soul_sand', 3, 1, 3), item('emerald', 3, 1, 2), item('iron_sword', 1, enchant=5), item('#trinkets', 1)]))


structures()
tags()
loot()
