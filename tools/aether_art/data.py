"""Writes all files of data of the Aether: python3 data.py. What has a twin in the Nether comes from twin.py, the shape of the world from land.py; here is what is only of the Aether: tags, chests, barter, what the creatures leave, potions, trims, deeds."""
import json, re, shutil, sys
from pathlib import Path
import dyes, land, twin
from twin import A, D, ELSE, I, ID, NAMES, RES, ROOT, SPARTAN_NAMES, T, d, ids, m, put, read, swap
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book

EGGS = 'cowling cowling_brute zombified_cowling aurochs zombified_aurochs ice_blaze ice_slime snowstrider skyray hoar_skeleton solstice'.split()
SHAPES = lambda n, *k: [d(f'{n}_{q}') for q in k]


def flat(name, tex=None): put(A / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': d(tex or f'item/{name}')}}); put(A / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': d(f'item/{name}')}})


def look():
    for n in ('solstice_tablet', *(e + '_spawn_egg' for e in EGGS)): flat(n)
    flat('hoar_bone'); flat('hoar_bone_handle'); flat('hoar_bone_pole'); put(A / 'models/item/hoar_bone_pole.json', {'parent': 'spartan_weaponry_unofficial:item/base/pole', 'textures': {'layer0': d('item/hoar_bone_pole')}})
    # the skull is drawn by the same hand as those of the game, with a skin of its own (dyes.py), and so it is as large as they are everywhere
    for new, old in (('hoar_skull', 'wither_skeleton_skull'), ('hoar_wall_skull', 'wither_skeleton_wall_skull')): put(A / f'blockstates/{new}.json', json.loads(read(f'assets/minecraft/blockstates/{old}.json')))
    put(A / 'items/hoar_skull.json', json.loads(read('assets/minecraft/items/wither_skeleton_skull.json').replace('"wither_skeleton"', '"dragon_aether_hoar"')))
    put(A / 'models/block/liquid_aether.json', {'textures': {'particle': d('block/liquid_aether_still')}}); put(A / 'blockstates/liquid_aether.json', {'variants': {'': {'model': d('block/liquid_aether')}}})
    for n, k in (('rising_snow', 'flake'), ('dawn_mote', 'mote'), ('dusk_mote', 'mote'), ('anima', 'mote'), ('white_flame', 'white_flame'), ('cold_mist', 'mist'), ('whirl', 'flake')): put(A / f'particles/{n}.json', {'textures': [d(f'{k}_{i}') for i in range(len(list((A / 'textures/particle').glob(f'{k}_*.png'))))]})
    # what is worn, and two new colours for the trims of armour
    layer = [{'texture': d('aetherite')}]; put(A / 'equipment/aetherite.json', {'layers': {k: layer for k in ('horse_body', 'humanoid', 'humanoid_baby', 'humanoid_leggings', 'nautilus_body')}, 'trim_overrides': [{'palette': d('trim/aetherite_darker'), 'when': {'material': d('aetherite')}}]})
    for n, colour in (('aetherite', '#4E6096'), ('sky_basalt', '#42424C')): put(D / f'trim_material/{n}.json', {'description': {'color': colour, 'translate': f'trim_material.{ID}.{n}'}, 'palette_id': d('trim/' + n)})


# every creature and every hurt of the Aether, and its twin: whatever the game or one of our mods sorts the one into, the other goes there too
KIN = {**{e: e.replace('cowling_brute', 'piglin_brute').replace('cowling', 'piglin') for e in EGGS if 'cowling' in e}, 'aurochs': 'hoglin', 'zombified_aurochs': 'zoglin', 'ice_blaze': 'blaze', 'ice_slime': 'magma_cube', 'snowstrider': 'strider', 'skyray': 'ghast', 'hoar_skeleton': 'wither_skeleton', 'solstice': 'wither', 'frost_shot': 'small_fireball', 'hail_ball': 'fireball'}
HARM = {'frostburn': 'on_fire', 'rime': 'in_fire', 'liquid_aether': 'lava', 'frost_shot': 'fireball', 'hail': 'fireball', 'hail_burst': 'explosion', 'torpor': 'wither'}
FROST = [k for k in HARM if k not in ('torpor', 'hail_burst')]
# those whose twins no fire can hurt: no frost can hurt these
HARDY = 'zombified_cowling zombified_aurochs ice_blaze ice_slime snowstrider skyray hoar_skeleton solstice frost_shot hail_ball'.split()
# where the twin is because it is of fire, or because of the withering
UNLIKE = ('burn_in_daylight', 'freeze_hurts_extra_types', 'immune_to_wither', 'element/fire', 'left_alone')


def like(kind, twins, but):
    """all tags of a kind in which somebody's twin is"""
    out = {}; files = [(n[5:], read(n)) for n in NAMES if n.startswith('data/') and f'/tags/{kind}/' in n and n.endswith('.json')] + [('/'.join(f.parts[f.parts.index('data') + 1:]), f.read_text(encoding='utf-8-sig')) for f in sorted(ROOT.glob(f'*/src/*/resources/data/*/tags/{kind}/**/*.json')) if f.relative_to(ROOT).parts[0] != 'aether']
    for name, text in files:
        t = name[:-5]; inside = {v if isinstance(v, str) else v['id'] for v in json.loads(text)['values']}; here = [d(n) for n, o in twins.items() if m(o) in inside]
        if here and not t.endswith(tuple('/' + b for b in but)) and not re.search('is_fire|armor_stands$' if kind == 'damage_type' else '$^', t): out.setdefault(t, []).extend(h for h in here if h not in out.get(t, []))
    return out


def tag(path, values, replace=False): put(T / f'{path}.json', {**({'replace': True} if replace else {}), 'values': values})


def tags():
    all_ = twin.tags(); more = lambda k, v: all_.setdefault(k, []).extend(x for x in v if x not in all_.get(k, [])); b, i, mb, mi = f'{ID}/tags/block/', f'{ID}/tags/item/', 'minecraft/tags/block/', 'minecraft/tags/item/'
    stems = {w: [d(f'{w}_stem'), d(f'stripped_{w}_stem'), d(f'{w}_hyphae'), d(f'stripped_{w}_hyphae')] for w in ('dawn', 'dusk')}
    for w, v in stems.items(): more(b + w + '_stems', v); more(i + w + '_stems', v); more(mb + 'logs', ['#' + d(w + '_stems')]); more(mi + 'logs', ['#' + d(w + '_stems')]); more(mb + 'mineable/axe', ['#' + d(w + '_stems')])
    ground = ['aetherrack', 'dawn_nylium', 'dusk_nylium', 'whitestone', 'anima_sand', 'anima_soil', 'ice_column', 'rime_block', 'sky_basalt_ore', 'aether_silver_ore', 'celestial_debris']
    more(b + 'natural', [d(x) for x in ground] + [m('snow_block')]); more(b + 'base_stone', [d(x) for x in ('aetherrack', 'whitestone', 'ice_column')]); more(b + 'portal_frame', [d('eternal_ice')]); more(b + 'keeps_portals', ['#' + d('portal_frame'), m('snow_block')]); more(b + 'white_fire_base', [d('aetherrack'), d('anima_sand'), d('anima_soil'), d('rime_block')]); more(i + 'white_fire_base', [d('anima_sand'), d('anima_soil')])
    more(b + 'supports_grove_plants', ['#minecraft:dirt', d('dawn_nylium'), d('dusk_nylium'), d('aetherrack'), d('anima_soil'), m('farmland')]); more(b + 'supports_frost_wart', [d('anima_sand')]); more(b + 'infiniburn', [m('netherrack'), m('magma_block')])
    more(b + 'no_columns_on', [m('bedrock'), d('liquid_aether'), d('anima_sand'), d('aether_bricks'), d('aether_brick_fence'), d('aether_brick_stairs'), d('frost_wart'), m('chest'), m('spawner')]); more(b + 'guarded_by_cowlings', [d('aether_silver_ore'), d('silvered_whitestone'), I + 'silver_block', I + 'raw_silver_block', '#c:chests', '#minecraft:shulker_boxes', m('barrel')])
    # what they shrink from is plain fire, as the others shrink from the fire of souls; the great cattle from what grows in the other forest
    more(b + 'cowling_repellents', [m('fire'), m('torch'), m('lantern'), m('wall_torch'), m('campfire')]); more(i + 'cowling_repellents', [m('torch'), m('lantern'), m('campfire')]); more(i + 'cowling_food', [m('beef'), m('cooked_beef')]); more(b + 'aurochs_repellents', [d('dusk_sprout'), d('aether_portal'), d('aether_anchor')]); more(b + 'solstice_summon_base_blocks', [d('anima_sand'), d('anima_soil')]); more(b + 'warms', [m('fire'), m('soul_fire'), '#minecraft:campfires', m('lava'), m('magma_block'), m('lava_cauldron')])
    more(i + 'cowling_currency', [I + 'silver_ingot']); more(i + 'cowling_loved', ['#c:ores/silver'] + [I + n for n in ('silver_ingot', 'raw_silver', 'silver_block', 'raw_silver_block', *(f'silver_{k}' for k in ('sword', 'axe', 'pickaxe', 'shovel', 'hoe')), *(f'armor_silver_metal_{k}' for k in ('helmet', 'chestplate', 'leggings', 'boots')))] + [m('bell'), m('clock')] + [d('aether_silver_ore'), d('silvered_whitestone')]); more(i + 'cowling_safe_armor', [I + f'armor_silver_metal_{k}' for k in ('helmet', 'chestplate', 'leggings', 'boots')])
    more(i + 'aurochs_food', [d('dawn_sprout')]); more(i + 'snowstrider_food', [d('dusk_sprout')]); more(i + 'aetherite_materials', [d('aetherite_ingot')]); armor = [d(f'aetherite_{k}') for k in ('helmet', 'chestplate', 'leggings', 'boots')]; more(i + 'aetherite_armor', armor); more(i + 'chills', [d(f'aetherite_{k}') for k in ('sword', 'axe', 'spear', 'pickaxe', 'shovel', 'hoe')])
    more(f'{ID}/tags/fluid/liquid_aether', [d('liquid_aether')]); more(f'{ID}/tags/entity_type/at_home_in_cold', [d(e) for e in HARDY]); more('minecraft/tags/entity_type/immune_to_freezing', [d(e) for e in HARDY])
    for kind, twins, but in (('entity_type', KIN, UNLIKE), ('damage_type', HARM, ())):
        for t, values in like(kind, twins, but).items(): more(t, values)
    more('iceandfire/tags/entity_type/element/ice', [d('ice_blaze'), d('ice_slime')]); more('minecraft/tags/entity_type/powder_snow_walkable_mobs', [d('snowstrider')])
    more(mb + 'mineable/pickaxe', [d('daystar')]); more(mb + 'mineable/shovel', [d('weeping_snow')]); more(mb + 'fire', [d('white_fire')]); more(mb + 'portals', [d('aether_portal')]); more(mb + 'ice', [d('ice_column'), d('polished_ice_column')]); more(mb + 'snow', []); more(mb + 'skulls', [d('hoar_skull'), d('hoar_wall_skull')]); more(mb + 'washed_away_by_fluids', [d('hoar_skull'), d('hoar_wall_skull')]); more(mi + 'skulls', [d('hoar_skull')]); more(mi + 'noteblock_top_instruments', [d('hoar_skull')]); more(mb + 'wither_immune', [d('aether_portal')]); more(mb + 'climbable', [])
    more(mi + 'trim_materials', [d('aetherite_ingot'), d('sky_basalt')]); more(mi + 'beacon_payment_items', [d('aetherite_ingot')]); more(mi + 'non_flammable_wood', ['#' + d('dawn_stems'), '#' + d('dusk_stems'), *(d(f'{w}_{k}') for w in ('dawn', 'dusk') for k in ('planks', 'stairs', 'slab', 'fence', 'fence_gate', 'door', 'trapdoor', 'pressure_plate', 'button', 'sign', 'hanging_sign', 'shelf'))])
    # the arms of Spartan Weaponry that a cowling may have been born with: those of a piglin, in silver
    for new, old in (('cowling', 'piglin'), ('cowling_brute', 'piglin_brute')): more(i + new + '_spawn_weapons', [v.replace('golden', 'silver') for v in json.loads(next(ROOT.glob(f'spartanweaponry/src/*/resources/data/spartan_weaponry_unofficial/tags/item/{old}_spawn_weapons.json')).read_text(encoding='utf-8-sig'))['values']])
    # names that other mods know: silver from here is silver, basalt from here can be used for what is made of quartz
    for kind in ('block', 'item'): more(f'c/tags/{kind}/ores/silver', [d('aether_silver_ore')]); more(f'c/tags/{kind}/ores/quartz', [d('sky_basalt_ore')]); more(f'c/tags/{kind}/storage_blocks/aetherite', [d('aetherite_block')]); more(f'c/tags/{kind}/ores/aetherite_scrap', [d('celestial_debris')])
    more('c/tags/item/ingots/aetherite', [d('aetherite_ingot')]); more('c/tags/item/ingots', ['#c:ingots/aetherite']); more('c/tags/item/gems/quartz', [d('sky_basalt')]); more('c/tags/item/dusts/glowstone', [d('starstone_dust')]); more('c/tags/item/bricks', [d('aether_brick')]); more('c/tags/item/bones/wither', [d('hoar_bone')]); [more(f'{q}/tags/item/{r}{k}s', [d('hoar_bone_' + k)]) for k in ('handle', 'pole') for q, r in (('spartan_weaponry_unofficial', ''), ('spartanfire', 'bone_'))]; more('c/tags/item/bones', [d('hoar_bone')]); more('c/tags/item/music_discs', [d('disc_aether')]); more('c/tags/item/buckets', [d('liquid_aether_bucket')])
    dt = 'minecraft/tags/damage_type/'; frost = [d(n) for n in FROST]; more(dt + 'is_freezing', frost); more(f'{ID}/tags/damage_type/frost', frost); more(dt + 'no_impact', [d('torpor')])
    more(f'spartanfire/tags/spartan_weaponry_unofficial/weapon_traits/materials/aetherite', ['spartanfire:aether_chill'])
    for k, v in all_.items():
        if v: tag(k, v)


# =========================================================================================== chests and what falls
def uniform(a, b): return {'type': 'minecraft:uniform', 'min': a, 'max': b}


def give(name, *more, w=1, n=1, need=None, **about):
    """something in a chest: how likely it is (w), how many (n), and what is written on it"""
    f = [{'type': 'minecraft:set_count', 'count': uniform(*n) if isinstance(n, tuple) else n}] if n != 1 else []
    if about: f.append({'type': 'minecraft:set_components', 'components': {k.replace('__', ':'): v for k, v in about.items()}})
    return {'type': 'minecraft:item', 'name': name if ':' in name else d(name), **({'weight': w} if w != 1 else {}), **({'modifier': [*f, *more]} if f or more else {}), **({'condition': need} if need else {})}


def pool(rolls, *what, chance=None, when=None): c = when or ({'type': 'minecraft:random_chance', 'chance': chance} if chance else None); return {'rolls': uniform(*rolls) if isinstance(rolls, tuple) else rolls, **({'condition': c} if c else {}), 'entries': list(what)}
def table(n, *pools, kind='chest'): put(D / f'loot_table/{n}.json', {'type': f'minecraft:{kind}', 'pools': list(pools)})


relic = lambda n, w=1: give('dragon_relics:' + n, w=w); enchanted = lambda lo, hi: {'type': 'minecraft:enchant_with_levels', 'levels': uniform(lo, hi)}; more_ = {'type': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': uniform(0.0, 1.0)}
KILLED = {'type': 'minecraft:killed_by_player'}; potion = lambda n: {'type': 'minecraft:set_potion', 'id': d(n)}; worn = {'type': 'minecraft:set_damage', 'damage': uniform(0.35, 0.8)}


def chests():
    silver = lambda w, *n: give(I + 'silver_ingot', w=w, n=n); disc = give('disc_aether'); template = give('aetherite_upgrade_smithing_template'); book = give(m('book'), enchanted(18, 32), w=4)
    gear = [give(I + f'silver_{k}', worn, enchanted(8, 20), w=2) for k in ('sword', 'axe', 'pickaxe')]
    table('chests/fortress', pool((3, 5), silver(12, 1, 5), give('sky_basalt', w=8, n=(4, 10)), give('frost_wart', w=6, n=(3, 7)), give(m('diamond'), w=5, n=(1, 3)), give(m('iron_ingot'), w=6, n=(2, 6)), give('ice_lighter', w=4), give(m('saddle'), w=6), give(m('packed_ice'), w=5, n=(2, 5)), give('starstone', w=5, n=(1, 4)), *gear, book), pool(1, relic('ice_ring'), relic('ice_bracelet'), chance=0.06), pool(1, disc, chance=0.03))
    table('chests/fortress_tower', pool((4, 6), silver(8, 2, 6), give('sky_basalt', w=5, n=(4, 9)), give('ice_blaze_powder', w=6, n=(2, 5)), give('rime_cream', w=5, n=(1, 3)), give(m('diamond'), w=5, n=(1, 3)), give(m('experience_bottle'), w=4, n=(3, 8)), *gear, book), pool(1, give('solstice_tablet')), pool(1, relic('ice_necklace'), relic('ice_belt'), relic('ice_ring', 2), chance=0.2), pool(1, disc, chance=0.08))
    table('chests/bastion', pool((3, 5), silver(9, 2, 7), give(I + 'silver_nugget', w=8, n=(5, 16)), give(m('leather'), w=7, n=(2, 6)), give('sky_basalt', w=5, n=(3, 9)), give(m('arrow'), w=6, n=(8, 20)), give(m('crossbow'), worn, w=5), give(m('cooked_beef'), w=6, n=(3, 7)), give('silvered_whitestone', w=4, n=(2, 5)), give('weeping_snow', w=4, n=(1, 4)), *gear, book), pool(1, give('aetherite_scrap', n=(1, 2)), chance=0.14), pool(1, template, chance=0.12), pool(1, disc, chance=0.05))
    table('chests/bastion_treasure', pool((4, 6), silver(6, 4, 12), give(I + 'silver_block', w=5, n=(1, 4)), give(m('diamond'), w=6, n=(2, 5)), give('celestial_debris', w=4, n=(1, 2)), give('aetherite_scrap', w=4, n=(1, 2)), give(m('golden_apple'), w=3, n=(1, 2)), give(I + 'sapphire_gem', w=4, n=(2, 5)), give(m('diamond_sword'), worn, enchanted(18, 30), w=3), give(m('diamond_chestplate'), worn, enchanted(18, 30), w=3), book), pool(1, template), pool(1, relic('greed_ring'), relic('treasure_necklace'), relic('ice_belt'), chance=0.25), pool(1, give('aetherite_ingot'), chance=0.18), pool(1, disc, chance=0.12))
    table('chests/observatory', pool((3, 5), silver(8, 1, 5), give(m('clock'), w=5), give(m('spyglass'), w=5), give(m('compass'), w=4), give('starstone_dust', w=8, n=(4, 12)), give(m('paper'), w=6, n=(3, 9)), give(m('amethyst_shard'), w=5, n=(3, 8)), give(m('diamond'), w=4, n=(1, 3)), book), pool(1, give('solstice_tablet', n=(1, 2))), pool(1, relic('echo_ring'), relic('hawk_ring'), relic('ice_necklace'), chance=0.2), pool(1, disc, chance=0.1), pool(1, template, chance=0.08))
    table('chests/ruined_portal', pool((4, 7), give('eternal_ice', w=36, n=(1, 2)), give('ice_flint', w=36, n=(1, 4)), give(m('iron_nugget'), w=30, n=(8, 18)), give('ice_lighter', w=30), give('frost_charge', w=30), give(I + 'silver_nugget', w=20, n=(4, 20)), silver(10, 2, 6), give(m('golden_apple'), w=6), give(m('bell'), w=2), *[give(I + f'silver_{k}', worn, enchanted(5, 15), w=10) for k in ('sword', 'axe', 'hoe', 'shovel', 'pickaxe')], *[give(I + f'armor_silver_metal_{k}', worn, enchanted(5, 15), w=9) for k in ('helmet', 'chestplate', 'leggings', 'boots')]))
    # one ingot, one thing. Snow that weeps, ice flint, warmth for the cold: what one needs here, and now and then something better
    P = m('potion'); table('gameplay/cowling_bartering', pool(1, give(m('iron_nugget'), w=10, n=(10, 36)), give(m('ender_pearl'), w=10, n=(2, 4)), give(P, potion('cold_resistance'), w=10), give(m('splash_potion'), potion('cold_resistance'), w=10), give(P, potion('rime_edge'), w=5), give(m('string'), w=20, n=(3, 9)), give('sky_basalt', w=20, n=(5, 12)), give('weeping_snow', w=38, n=(1, 3)), give('frost_charge', w=36), give(m('leather'), w=36, n=(2, 5)), give(m('milk_bucket'), w=12), give(m('cooked_beef'), w=24, n=(2, 5)), give('anima_sand', w=36, n=(2, 8)),
        give('aether_brick', w=36, n=(2, 8)), give(m('arrow'), w=36, n=(6, 12)), give('whitestone', w=36, n=(8, 16)), give('eternal_ice', w=30), give('ice_flint', w=20, n=(1, 3)), give('starstone_dust', w=20, n=(4, 10)), give(m('experience_bottle'), w=8, n=(1, 3)), give('frost_wart', w=14, n=(2, 5)), give('solstice_tablet', w=3), give(m('book'), {'type': 'minecraft:enchant_randomly', 'options': m('frost_walker')}, w=5), relic('ice_ring', 1)), kind='barter')


def bodies():
    """what the twin leaves, in our matter and in the same numbers"""
    mine = {**ids(), **ELSE, m('porkchop'): m('beef'), m('ghast_tear'): d('skyray_tear'), m('blaze_rod'): d('ice_blaze_rod'), m('magma_cream'): d('rime_cream'), m('wither_skeleton_skull'): d('hoar_skull'), m('music_disc_tears'): d('disc_aether'), m('fireball'): d('hail_ball')}
    for n, o in KIN.items():
        if n in ('solstice', 'frost_shot', 'hail_ball'): continue
        q = json.loads(swap(read(f'data/minecraft/loot_table/entities/{o}.json'), mine)); q.pop('random_sequence', None); put(D / f'loot_table/entities/{n}.json', q)
    # a head for a blow with an arm of Spartan Weaponry, and for a creeper that lightning has struck, as from a wither skeleton
    this = {'type': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'minecraft:entity_type': d('hoar_skeleton')}}
    f = ROOT / 'spartanweaponry/src/main/resources/data/spartan_weaponry_unofficial/loot_modifiers/wither_skeleton_drop_skull.json'; q = json.loads(f.read_text(encoding='utf-8-sig').replace(m('wither_skeleton_skull'), d('hoar_skull')).replace(m('wither_skeleton'), d('hoar_skeleton'))); put(D / 'loot_modifiers/hoar_skeleton_drop_skull.json', {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'spartan_weaponry_unofficial'}], **q})
    table('charged_creeper/hoar_skeleton', pool(1, give('hoar_skull')), kind='entity'); put(D / 'loot_modifiers/charged_creeper.json', {'type': 'neoforge:add_table', 'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'neoforge:loot_table_id', 'loot_table_id': m('charged_creeper/root')}, this]}, 'table': d('charged_creeper/hoar_skeleton')})
    table('bosses/solstice', pool(1, give('solstice_star')), pool(1, give('aetherite_scrap', n=(2, 4))), pool((2, 3), give('aetherite_ingot', w=3), give(I + 'silver_block', w=5, n=(3, 8)), give(m('diamond_block'), w=4, n=(1, 2)), give('starstone', w=3, n=(8, 20)), give(m('enchanted_golden_apple'), w=2), give(m('book'), enchanted(30, 40), w=3)), pool(1, relic('ice_necklace'), relic('ice_belt'), relic('echo_ring'), relic('phoenix_amulet'), chance=0.5), pool(1, give('disc_aether'), chance=0.35), kind='entity')
    # ice flint: from ice and snow as flint is from gravel, and oftener with fortune
    out = table; luck = {'type': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune', 'chances': [0.1, 0.14285715, 0.25, 1.0]}; soft = {'type': 'minecraft:inverted', 'term': 'minecraft:tool/can_silk_touch'}
    table('gameplay/ice_flint', pool(1, give('ice_flint'), when={'type': 'minecraft:all_of', 'terms': [soft, luck]}), kind='block')
    blocks = ['ice', 'packed_ice', 'blue_ice', 'snow_block']; put(D / 'loot_modifiers/ice_flint.json', {'type': 'neoforge:add_table', 'condition': {'type': 'minecraft:any_of', 'terms': [{'type': 'neoforge:loot_table_id', 'loot_table_id': m('blocks/' + b)} for b in blocks]}, 'table': d('gameplay/ice_flint')})



def door():
    """what a door costs: ice that is broken falls into one to four shards (Fortune makes it more often four, never more), and nine of them are a block. As the ice flint, the shards are added to what the game lets fall"""
    soft = {'type': 'minecraft:inverted', 'term': 'minecraft:tool/can_silk_touch'}; ice = ['ice', 'packed_ice', 'blue_ice']
    table('gameplay/ice_shards', pool(1, give('ice_shard', {'type': 'minecraft:set_count', 'count': uniform(1, 4)}, {'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count', 'parameters': {'bonusMultiplier': 1}}, {'type': 'minecraft:limit_count', 'limit': {'min': 1, 'max': 4}}), when=soft), kind='block')
    put(D / 'loot_modifiers/ice_shards.json', {'type': 'neoforge:add_table', 'condition': {'type': 'minecraft:any_of', 'terms': [{'type': 'neoforge:loot_table_id', 'loot_table_id': m('blocks/' + b)} for b in ice]}, 'table': d('gameplay/ice_shards')})
    put(D / 'recipe/eternal_ice.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': d('ice_shard')}, 'pattern': ['###'] * 3, 'result': {'id': d('eternal_ice')}})


# =========================================================================================== potions, damage, small registers
def brewing():
    """as the game does it: awkward potion + something, redstone for longer, dust of starstone or glowstone for stronger; then gunpowder and dragon's breath for the other bottles"""
    bottle = lambda b, p: {'item': m(b), 'potion_contents': {'potions': p if ':' in p else d(p)}}
    def brew(b, p, what, q, c=None): put(D / f'recipe/brewing/{b}_{p.split(":")[-1]}_{what.split(":")[-1]}.json', {'type': 'minecraft:brewing', 'input': bottle(b, p), 'output': {'components': {'minecraft:potion_contents': {'potion': q if ':' in q else d(q)}}, 'id': m(c or b)}, 'reagent': {'item': what if ':' in what else d(what)}})
    for b in ('potion', 'splash_potion', 'lingering_potion'):
        brew(b, m('awkward'), 'rime_cream', 'cold_resistance'); brew(b, 'cold_resistance', m('redstone'), 'long_cold_resistance'); brew(b, m('awkward'), 'ice_blaze_powder', 'rime_edge'); brew(b, 'rime_edge', m('redstone'), 'long_rime_edge'); [brew(b, 'rime_edge', dust, 'strong_rime_edge') for dust in ('starstone_dust', m('glowstone_dust'))]
        brew(b, m('water'), 'frost_wart', m('awkward')); brew(b, m('awkward'), 'skyray_tear', m('regeneration'))
    for p in ('cold_resistance', 'long_cold_resistance', 'rime_edge', 'long_rime_edge', 'strong_rime_edge'): brew('potion', p, m('gunpowder'), p, 'splash_potion'); brew('splash_potion', p, m('dragon_breath'), p, 'lingering_potion')


def small():
    for n, exhaust, effects in (('liquid_aether', 0.1, 'freezing'), ('rime', 0.1, 'freezing'), ('torpor', 0.0, 'freezing'), ('solstice', 0.1, None), ('frostburn', 0.0, 'freezing'), ('frost_shot', 0.1, 'freezing'), ('hail', 0.1, 'freezing'), ('hail_burst', 0.1, None)): put(D / f'damage_type/{n}.json', {'message_id': f'{ID}.{n}', 'exhaustion': exhaust, 'scaling': 'always' if n == 'hail_burst' else 'when_caused_by_living_non_player', **({'effects': effects} if effects else {})})
    put(D / 'dispense_behavior/ice_lighter.json', [{'type': d('cold_light')}]); put(D / 'dispense_behavior/hoar_skull.json', [{'type': d('hoar_skull')}, {'type': m('equip')}]); put(D / 'dispense_behavior/frost_charge.json', json.loads(read('data/minecraft/dispense_behavior/fire_charge.json').replace(m('entity.blaze.shoot'), d('entity.ice_blaze.shoot')))); put(D / 'jukebox_song/aether.json', {'sound_event': d('music_disc.aether'), 'description': {'translate': f'jukebox_song.{ID}.aether'}, 'length_in_seconds': SONG, 'comparator_output': 12})
    strip = lambda a, b: {'transformer': 'minecraft:axe', 'transform_data': {'block_state_provider': {'type': 'minecraft:rule_based', 'rules': [{'if_true': {'type': 'minecraft:matching_blocks', 'blocks': d(a)}, 'then': {'type': 'minecraft:copy_properties', 'source': {'id': d(b), 'properties': {'axis': 'y'}}}}]}, 'item_damage_per_use': 1, 'sound': 'minecraft:item.axe.strip'}}
    put(T / 'neoforge/data_maps/block/transformables.json', {'values': {d(f'{w}_{k}'): strip(f'{w}_{k}', f'stripped_{w}_{k}') for w in ('dawn', 'dusk') for k in ('stem', 'hyphae')}})


SONG = 177.5   # the twin's piece, as slowly as noises.py plays it


def recipes():
    n = twin.made()
    shaped = lambda name, pattern, key, count=1, out=None, cat='building': put(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': pattern, 'key': key, 'result': {'id': out or d(name), **({'count': count} if count > 1 else {})}})
    cut = lambda out, src, n=1: put(D / f'recipe/{out}_from_{src}_stonecutting.json', {'type': 'minecraft:stonecutting', 'ingredient': d(src), 'result': {'id': d(out), **({'count': n} if n > 1 else {})}})
    S = {'#': d('aetherrack')}; shaped('aetherrack_stairs', ['#  ', '## ', '###'], S, 4); shaped('aetherrack_slab', ['###'], S, 6); shaped('aetherrack_wall', ['###', '###'], S, 6); [cut('aetherrack_' + k, 'aetherrack', q) for k, q in (('stairs', 1), ('slab', 2), ('wall', 1))]
    for kind, t in (('smelting', 200), ('blasting', 200)): put(D / f'recipe/silver_ingot_from_{kind}.json', {'type': f'minecraft:{kind}', 'category': 'misc', 'ingredient': d('aether_silver_ore'), 'result': {'id': I + 'silver_ingot'}, 'experience': 1.0, 'cookingtime': t})
    # a star of fireworks: the large ball of a fire charge comes out of a frost charge as well, and the pattern for banners out of our skull
    put(D / 'recipe/firework_star.json', json.loads(read('data/minecraft/recipe/firework_star.json').replace(m('fire_charge'), d('frost_charge')))); put(D / 'recipe/skull_banner_pattern.json', json.loads(read('data/minecraft/recipe/skull_banner_pattern.json').replace(m('wither_skeleton_skull'), d('hoar_skull'))))
    # the ice flint has a way of its own for who lives where nothing freezes
    put(D / 'recipe/ice_flint.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [m('flint'), m('packed_ice')], 'result': {'id': d('ice_flint')}})
    # what a weapon is held by: made of our bone as of the other, and good for the same weapons
    B = d('hoar_bone')
    for part, many in (('handle', 4), ('pole', 8)):
        for what, tag_ in (('leather', '#c:leathers'), ('wool', '#minecraft:wool')): put(D / f'recipe/hoar_bone_{part}_from_{what}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': d('hoar_bone_' + part), 'ingredients': [B] * many + [tag_], 'result': {'id': d('hoar_bone_' + part), 'count': 4}})
    put(D / 'recipe/hoar_bone_handle_from_string.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': d('hoar_bone_handle'), 'ingredients': [B, '#c:strings'], 'result': {'id': d('hoar_bone_handle')}})
    shaped('hoar_bone_pole_from_string', ['| ', '|#', '| '], {'|': B, '#': '#c:strings'}, out=d('hoar_bone_pole'), cat='misc'); return n


def deeds():
    deed = lambda n, icon, parent, frame='task', loud=True, xp=0, criteria=None: put(D / f'advancement/{n}.json', {'parent': parent if ':' in parent else d(parent), 'display': {'icon': {'id': icon if ':' in icon else d(icon)}, 'title': {'translate': f'advancement.{ID}.{n}'}, 'description': {'translate': f'advancement.{ID}.{n}.desc'}, 'frame': frame, **({} if loud else {'show_toast': False, 'announce_to_chat': False})}, 'criteria': criteria or {'done': {'trigger': 'minecraft:impossible'}}, **({'rewards': {'experience': xp}} if xp else {})})
    has = lambda *what: {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': d(w) if ':' not in w else w} for w in what]}}}
    deed('root', 'aetherrack', 'iceandfire:iceandfire/root', loud=False); deed('barter', I + 'silver_ingot', 'root'); deed('return_to_sender', 'frost_charge', 'root', 'challenge', xp=50); deed('rod', 'ice_blaze_rod', 'root', criteria=has('ice_blaze_rod')); deed('debris', 'celestial_debris', 'root', criteria=has('celestial_debris')); deed('armor', 'aetherite_chestplate', 'debris', 'challenge', xp=100, criteria=has('aetherite_helmet', 'aetherite_chestplate', 'aetherite_leggings', 'aetherite_boots'))
    deed('skull', 'hoar_skull', 'rod', criteria=has('hoar_skull')); deed('solstice', 'solstice_star', 'skull', 'goal', xp=300); deed('daystar', 'daystar', 'solstice', 'goal')


def main():
    for n in ('loot_table', 'recipe', 'tags', 'advancement', 'damage_type', 'trim_material', 'loot_modifiers', 'dispense_behavior', 'jukebox_song'): shutil.rmtree(D / n, ignore_errors=True)
    for n in ('minecraft', 'c', 'neoforge', 'dragon_heroes', 'dragon_realms', 'iceandfire', 'spartanfire', 'spartan_weaponry_unofficial'): shutil.rmtree(T / n, ignore_errors=True)
    dyes.write(); bad = twin.look(); look(); [print('BAD', b) for b in bad]; twin.drops(); n = recipes(); brewing(); tags(); chests(); bodies(); door(); small(); deeds(); land.main(); recipe_book.unlock('aether', {f'hoar_bone_{p}_from_{w}': d('hoar_bone') for p in ('handle', 'pole') for w in ('leather', 'wool', 'string')}); print(n, 'recipes from the game;', len(list(T.rglob('*.json'))), 'files of data')
    # what is not a block of its own drops nothing by a table: these have one
    for n in ('hoar_skull', 'daystar'): put(D / f'loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': d(n)}]}]})
    return bad


if __name__ == '__main__': sys.exit(1 if main() else 0)
