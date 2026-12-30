"""The shared treasure: what every chest of the pack may hold from each mod. python3 treasure.py"""
import glob, json, re
from pathlib import Path
R = Path(__file__).resolve().parents[2]
G, I, O, D, L, P, H, M, S, F = 'dragon_grimoires:', 'iceandfire:', 'olympus_wrath:', 'dragon_dungeons:', 'dragon_relics:', 'dragon_packs:', 'dragon_heroes:', 'dragon_realms:', 'spartan_weaponry_unofficial:', 'spartanfire:'
ELEMENTS = 'fire ice lightning water plant earth wind'.split()
ARMS = 'dagger longsword saber rapier katana spear halberd battleaxe warhammer flanged_mace glaive quarterstaff'.split()
POOLS = {
    # what one writes magic with: the thing that was missing everywhere
    'ink': [G + 'arcane_ink*1-3@8', G + 'arcane_ink*3-5@2'],
    'arcana': [G + 'blank_scroll*1-3@9', G + 'arcane_ink*1-2@7', 'minecraft:amethyst_shard*2-5@4', G + 'arcane_gem@1', G + 'apprentice_wand@2', G + 'novice_grimoire@2', G + 'leather_codex@2', G + 'apprentice_hat@1', G + 'apprentice_robe@1', G + 'apprentice_boots@1'] + [f'{G}{e}_gem@1' for e in ELEMENTS],
    'dust': [L + 'relic_dust*1-3@8', L + 'relic_dust*3-6@2'],
    'shard': [D + 'dungeon_shard*1-2@8', D + 'dungeon_shard*3-4@2', D + 'escape_rope*1-2@3', D + 'dungeon_key@1'],
    'arms': [f'{S}{m}_{a}@{w}' for a in ARMS for m, w in (('iron', 6), ('silver', 3), ('bronze', 3), ('golden', 1))] + [S + 'longbow_iron_strengthened@10', S + 'javelin_iron*2-4@6', S + 'tomahawk_iron*2-4@5', S + 'throwing_knife_iron*3-6@5', I + 'silver_sword@8', 'minecraft:shield@14'],
    'fine_arms': [f'{S}diamond_{a}@4' for a in ARMS] + [f'{F}dragon_bone_{a}@2' for a in ARMS] + [S + 'longbow_diamond_strengthened@6', S + 'javelin_diamond*2-4@4', I + 'dragonbone_sword@3', I + 'dragonbone_bow@3'],
    'dragon': [I + 'dragonbone*1-3@9', I + 'silver_ingot*2-5@9', I + 'manuscript*1-3@7', I + 'sapphire_gem*1-2@5', I + 'pixie_dust*1-3@4', I + 'dragon_meal*1-2@4', I + 'dragonbone_arrow*3-8@5', I + 'bestiary@1', I + 'ambrosia@1', I + 'dragon_seeker@1'],
    'myth': [O + 'obol*1-4@9', O + 'tablet_fragment@5', O + 'bronze_shard*1-2@5', O + 'nectar@1', O + 'ariadne_thread@1'],
    'faith': ['minecraft:candle*2-5@8', M + 'holy_water*1-2@3', M + 'rosary@2', M + 'inverted_pendant@2', M + 'old_talisman@3', 'minecraft:incense@1'],
    'travel': ['minecraft:bread*2-5@8', 'minecraft:torch*6-16@6', 'minecraft:arrow*8-20@6', D + 'escape_rope@4', 'minecraft:ender_pearl*1-2@3', 'minecraft:map@3', 'minecraft:compass@2', 'minecraft:spyglass@1', M + 'mug@3', P + 'satchel@1', D + 'dungeon_seeker@1', 'minecraft:golden_apple@1'],
    'pack_parts': [P + x + '@2' for x in 'magnet collector feeder potion_belt torch_keeper workbench fire_lining'.split()] + [P + 'soul_charm@1'],
    'guard_arms': [f'{M}{f}_guard_{a}@1' for f in ('holy', 'black', 'old') for a in ('sword', 'axe', 'spear', 'halberd')],
    'map': [D + 'treasure_map_1@6', D + 'treasure_map_2@3', D + 'treasure_map_3@1'],
    'curio': [L + 'relic_dust*2-4@6', 'minecraft:clock@2', 'minecraft:name_tag@3', 'minecraft:saddle@3', 'minecraft:experience_bottle*2-6@5', M + 'cursed_doll@1', I + 'pixie_jar_empty*1-2@2', I + 'siren_tear@1', O + 'harpy_feather*1-2@3', 'minecraft:goat_horn@1'],
}
# parts of the names of the loot tables, the first that fits counts
ch = 'minecraft:chests/'
PLACES = [
    # libraries, scribes and mages
    ('stronghold_library', dict(ink=1.8, arcana=1.2, dust=.4, curio=.3)), ('village_scribe', dict(ink=1.3, arcana=.7)), ('village_cartographer', dict(ink=.7, arcana=.25, travel=.3, map=0.45)), ('shop_mage', dict(ink=1.2, arcana=.8, dust=.4)), ('library', dict(ink=1.8, arcana=1, dust=.3)), ('school', dict(ink=1, arcana=.4)), ('mage_tower', dict(ink=.6, dust=.5, curio=.4, dragon=.3)),
    # dungeons of ours
    (D + 'chests/conquest', dict(ink=1.6, dust=2, fine_arms=.8, myth=.7, pack_parts=.4, map=0.5)), (D + 'chests/champion', dict(ink=1, dust=1.3, fine_arms=.35, pack_parts=.15, map=0.12)), (D + 'chests/tier_6', dict(ink=1, dust=1, fine_arms=.3, myth=.3)), (D + 'chests/tier_5', dict(ink=.9, dust=.8, fine_arms=.2, myth=.25)), (D + 'chests/tier_4', dict(ink=.8, dust=.7, arms=.25, fine_arms=.08)),
    (D + 'chests/tier_', dict(ink=.7, dust=.5, arms=.3)), (D + 'chests/', dict(ink=.45, arcana=.2, dust=.35, shard=.35, arms=.15, travel=.4)),
    # lairs of dragons and beasts
    ('dragon_female_cave', dict(ink=.6, dust=1, dragon=.8, fine_arms=.3, myth=.2)), ('dragon_male_cave', dict(ink=.6, dust=.9, dragon=.7, fine_arms=.2, myth=.15)), ('dragon_roost', dict(ink=.4, dust=.5, arms=.35, dragon=.4)), ('mausoleum', dict(ink=.6, dust=.8, fine_arms=.2, shard=.3)), ('graveyard', dict(ink=.45, dust=.4, arms=.25, shard=.25, faith=.4, map=0.1)), ('cyclops_cave', dict(ink=.35, dust=.6, myth=.6, arms=.3)), ('hydra_cave', dict(ink=.4, dust=.7, myth=.4, arms=.3)),
    # Olympus
    (O + 'chests/north_gods', dict(ink=1, dust=1.5, fine_arms=.6, arcana=.5)), (O + 'chests/gods', dict(ink=1, dust=1.5, fine_arms=.6, arcana=.5)), (O + 'chests/', dict(ink=.6, dust=.8, arms=.3, arcana=.25, shard=.2)),
    # realms
    ('dragon_realms:chests/vault', dict(ink=.8, dust=1.2, fine_arms=.5, dragon=.5, myth=.5, pack_parts=.3, map=0.35)), ('dragon_realms:chests/barracks', dict(arms=1, travel=.6, ink=.05, guard_arms=.8)), ('dragon_realms:chests/smugglers', dict(ink=.6, dust=.6, arms=.4, curio=.6, shard=.3, pack_parts=.15, map=0.35)), ('dragon_realms:chests/thieves', dict(ink=.6, dust=.8, arms=.5, curio=.8, pack_parts=.3, map=0.4)),
    ('dragon_realms:chests/crypt', dict(ink=.6, dust=1, arms=.4, fine_arms=.2, shard=.4, faith=.5, dragon=.4, curio=.4, map=.25)), ('dragon_realms:chests/ruins', dict(ink=.8, dust=.9, arms=.4, fine_arms=.15, arcana=.4, curio=.6, dragon=.4, map=.35)),
    ('dragon_realms:chests/shrine', dict(faith=.6, ink=.15, dust=.15)), ('dragon_realms:chests/chapel', dict(faith=.8, ink=.4, dust=.4, arcana=.15, map=.1)), ('dragon_realms:chests/watchtower', dict(arms=.8, travel=.7, ink=.2, dust=.25, map=.15)), ('dragon_realms:chests/bandits', dict(arms=.7, travel=.6, curio=.5, dust=.5, ink=.25, shard=.15, map=.35)), ('dragon_realms:chests/toll', dict(travel=.7, curio=.3, dust=.25, ink=.2, arms=.25, map=.1)),
    ('dragon_realms:chests/royal', dict(ink=.8, dust=1.5, fine_arms=.6, dragon=.7, myth=.6, pack_parts=.3, curio=.5, map=.35)),
    ('dragon_realms:chests/shop_smith', dict(arms=.8)), ('dragon_realms:chests/shop_', dict(ink=.08)), ('dragon_realms:chests/temple', dict(ink=.7, faith=.8, arcana=.15, dust=.3)), ('dragon_realms:chests/rich_house', dict(ink=.45, dust=.4, curio=.5, arms=.15, dragon=.25, map=0.12)), ('dragon_realms:chests/tavern', dict(travel=.7, curio=.15, ink=.1, map=0.12)), ('dragon_realms:chests/grave', dict(dust=.4, faith=.4, ink=.15, shard=.15)),
    ('dragon_realms:chests/house_food', dict(travel=.15)), ('dragon_realms:chests/house', dict(ink=.18, travel=.3, curio=.12, faith=.15, map=0.03)), ('dragon_realms:chests/', dict(ink=.4, travel=.4, dust=.3, arms=.2, curio=.2)),
    # the old world, near
    (ch + 'spawn_bonus_chest', dict(ink=1, travel=1)), (ch + 'village/village_temple', dict(ink=.6, faith=.6)), (ch + 'village/village_weaponsmith', dict(arms=.8)), (ch + 'village/village_armorer', dict(arms=.35)), (ch + 'village/village_toolsmith', dict(arms=.25, ink=.05)), (ch + 'village/', dict(ink=.2, travel=.25, curio=.08)),
    (ch + 'simple_dungeon', dict(ink=.7, dust=.4, arms=.35, shard=.35, dragon=.25, map=0.12)), (ch + 'abandoned_mineshaft', dict(ink=.5, dust=.3, shard=.25, dragon=.25, travel=.3, map=0.1)), (ch + 'pillager_outpost', dict(ink=.4, arms=.7, travel=.4, dust=.25, map=0.15)), (ch + 'igloo', dict(ink=.5, travel=.4)), (ch + 'abandoned_camp', dict(ink=.4, travel=.7, arms=.25, map=0.2)),
    (ch + 'shipwreck_treasure', dict(ink=.4, myth=.6, dust=.4, curio=.3, map=0.3)), (ch + 'shipwreck', dict(ink=.45, travel=.5, myth=.2, map=0.3)), (ch + 'underwater_ruin', dict(ink=.4, myth=.55, dust=.3, map=0.2)), (ch + 'buried_treasure', dict(ink=.5, myth=.8, dust=.8, fine_arms=.15, dragon=.4)), (ch + 'ruined_portal', dict(ink=.35, arms=.25, dust=.3)),
    # and farther
    (ch + 'desert_pyramid', dict(ink=.6, myth=.6, dust=.6, dragon=.3, shard=.25, map=0.15)), (ch + 'jungle_temple', dict(ink=.6, myth=.6, dust=.6, dragon=.3, shard=.25, map=0.15)), (ch + 'stronghold', dict(ink=.6, dust=.6, arms=.3, shard=.4)), (ch + 'nether_bridge', dict(ink=.5, arms=.4, dust=.6, myth=.25)), (ch + 'bastion_treasure', dict(ink=.6, fine_arms=.4, dust=1, dragon=.4)), (ch + 'bastion', dict(ink=.35, arms=.5, dust=.5)),
    (ch + 'ancient_city', dict(ink=1, dust=1, fine_arms=.3, shard=.5, arcana=.5)), (ch + 'woodland_mansion', dict(ink=.9, dust=.8, fine_arms=.25, arcana=.5, dragon=.4, map=0.2)), (ch + 'end_city', dict(ink=.8, dust=1.2, fine_arms=.5, dragon=.6)), (ch + 'trial_chambers/reward_ominous', dict(ink=.7, dust=1, fine_arms=.3)), (ch + 'trial_chambers', dict(ink=.35, dust=.4, arms=.25, shard=.2)),
    # chests of any other mod
    (':chests/', dict(ink=.35, dust=.25, travel=.2, arms=.12, shard=.1)), (':chest/', dict(ink=.35, dust=.25, travel=.2, arms=.12, shard=.1)),
    # who deals with magic carries what it is written with
    ('minecraft:entities/witch', dict(ink=.35)), ('minecraft:entities/evoker', dict(ink=.7, arcana=.3)), ('minecraft:entities/illusioner', dict(ink=.7, arcana=.3)), ('dragon_dungeons:entities/rogue_mage', dict(ink=.35, arcana=.12)), ('dragon_dungeons:entities/necromancer', dict(ink=.3, arcana=.08)), ('dragon_dungeons:entities/root_shaman', dict(ink=.2)), ('iceandfire:entities/dread_lich', dict(ink=.5, arcana=.2)), ('minecraft:entities/glow_squid', dict(ink=.12)),
]
POOLS['faith'].remove('minecraft:incense@1')
have = set()
for f in glob.glob(str(R / '*/src/*/resources/assets/*/items/*.json')) + glob.glob(str(R / '*/src/generated/resources/assets/*/items/*.json')):
    m = re.search(r'assets/([^/]+)/items/(.*)\.json', f)
    have.add(f'{m[1]}:{m[2]}')
bad = [g for p in POOLS.values() for g in p if not g.startswith('minecraft:') and re.split(r'[*@]', g)[0] not in have]
if bad: print('not there:', bad)
out = R / 'heroes/src/main/resources/data/dragon_heroes/loot_modifiers/treasure.json'
out.write_text(json.dumps({'type': 'dragon_heroes:treasure', 'pools': POOLS, 'places': [{'text': t, 'pools': p} for t, p in PLACES]}, indent=1) + '\n')
# scrolls also in the places of the later mods
C = {'dragon_realms:chests/library': 1.2, 'dragon_realms:chests/ruins': .6, 'dragon_realms:chests/crypt': .4, 'dragon_realms:chests/chapel': .3, 'dragon_realms:chests/thieves': .6, 'dragon_realms:chests/bandits': .15, 'dragon_realms:chests/toll': .12, 'dragon_realms:chests/watchtower': .1, 'dragon_dungeons:chests/treasure_1': .5, 'dragon_dungeons:chests/treasure_2': .5, 'dragon_realms:chests/house': .06, 'dragon_realms:chests/rich_house': .35, 'dragon_realms:chests/tavern': .1, 'dragon_realms:chests/smugglers': .6, 'dragon_realms:chests/grave': .2, 'dragon_realms:chests/barracks': .08, 'dragon_realms:chests/shop_mage': .7, **{f'dragon_realms:chests/temple_{f}': .45 for f in ('catholic', 'satanic', 'old')}, **{f'dragon_dungeons:chests/{t}': .3 for t in 'abyss crypt forge frost roots sand tower void'.split()},
     'minecraft:entities/evoker': .4, 'dragon_dungeons:entities/rogue_mage': .12, 'dragon_dungeons:entities/necromancer': .08}
U = {'dragon_realms:chests/royal': .9, 'dragon_realms:chests/library': .35, 'dragon_realms:chests/ruins': .15, 'dragon_realms:chests/crypt': .12, 'dragon_realms:chests/thieves': .2, 'dragon_dungeons:chests/treasure_2': .5, 'dragon_dungeons:chests/treasure_3': 1.2, 'dragon_realms:chests/vault': .9, 'dragon_realms:chests/smugglers': .2, 'dragon_realms:chests/shop_mage': .2, 'dragon_realms:chests/rich_house': .08, 'dragon_grimoires:chests/mage_tower': .2}
for tier, name, t in ((0, 'common', C), (1, 'rare', U)):
    (R / f'grimoires/src/main/resources/data/dragon_grimoires/loot_modifiers/scrolls_places_{name}.json').write_text(json.dumps({'type': 'dragon_grimoires:add_scrolls', 'tier': tier, 'tables': t}, indent=2) + '\n')
print(len(POOLS), 'pools,', len(PLACES), 'kinds of place')
# ---- what villagers and wandering traders of the old game sell of all this
T = R / 'heroes/src/main/resources/data/dragon_heroes/villager_trade'
SCROLL = lambda tier: [{'type': 'dragon_grimoires:random_scroll', 'tier': tier}]
TRADES = [  # who, level, price, second price, thing, how many, uses, experience, modifiers
    ('librarian', 1, 1, None, G + 'arcane_ink', 2, 12, 2, None), ('librarian', 2, 2, None, G + 'blank_scroll', 3, 12, 5, None), ('librarian', 3, 9, G + 'blank_scroll', G + 'spell_scroll', 1, 6, 10, SCROLL(0)), ('librarian', 5, 26, G + 'blank_scroll', G + 'spell_scroll', 1, 3, 30, SCROLL(1)),
    ('cartographer', 2, 8, 'minecraft:paper', D + 'treasure_map_1', 1, 4, 8, None), ('cartographer', 4, 22, 'minecraft:compass', D + 'treasure_map_2', 1, 2, 20, None), ('cartographer', 1, 1, None, G + 'arcane_ink', 1, 12, 2, None),
    ('cleric', 2, 3, None, L + 'relic_dust', 2, 8, 5, None), ('cleric', 3, 10, None, M + 'old_talisman', 1, 3, 10, None), ('weaponsmith', 3, 13, None, S + 'iron_longsword', 1, 3, 10, None), ('weaponsmith', 4, 30, None, S + 'diamond_saber', 1, 2, 20, None), ('fletcher', 3, 3, None, I + 'dragonbone_arrow', 5, 8, 10, None),
    ('leatherworker', 3, 13, None, P + 'satchel', 1, 2, 10, None), ('fisherman', 2, 1, None, O + 'obol', 2, 10, 5, None), ('mason', 3, 4, None, D + 'dungeon_shard', 1, 6, 10, None),
    ('scribe', 1, 1, None, G + 'arcane_ink', 3, 12, 2, None), ('scribe', 3, 9, G + 'blank_scroll', G + 'spell_scroll', 1, 6, 10, SCROLL(0)),
    ('wandering_trader', 'uncommon', 6, None, D + 'treasure_map_1', 1, 2, 1, None), ('wandering_trader', 'uncommon', 5, None, L + 'relic_dust', 4, 3, 1, None), ('wandering_trader', 'uncommon', 14, None, D + 'dungeon_seeker', 1, 1, 1, None), ('wandering_trader', 'uncommon', 11, None, P + 'satchel', 1, 1, 1, None),
    ('wandering_trader', 'common', 2, None, G + 'arcane_ink', 3, 6, 1, None), ('wandering_trader', 'common', 2, None, D + 'escape_rope', 1, 4, 1, None), ('wandering_trader', 'common', 1, None, O + 'obol', 3, 6, 1, None),
]
import shutil
shutil.rmtree(T, ignore_errors=True)
tags = {}
for who, level, price, also, thing, count, uses, xp, modifiers in TRADES:
    name = f"{who}/{level}/{thing.split(':')[1]}"
    d = {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': m} for m in sorted({x.split(':')[0] for x in (thing, also or '') if x and not x.startswith('minecraft')})], 'gives': {'id': thing, **({'count': count} if count > 1 else {})}, 'max_uses': uses, 'reputation_discount': 0.05, 'wants': {'id': 'minecraft:emerald', **({'count': price} if price > 1 else {})}, 'xp': xp}
    if also: d['additional_wants'] = {'id': also}
    if modifiers: d['given_item_modifier'] = modifiers
    f = T / f'{name}.json'; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(json.dumps(d, indent=1) + '\n')
    tags.setdefault(f'{who}/' + (level if isinstance(level, str) else f'level_{level}'), []).append({'id': f'dragon_heroes:{name}', 'required': False})
for name, values in tags.items():
    f = R / f'heroes/src/main/resources/data/{"iceandfire" if name.startswith("scribe") else "minecraft"}/tags/villager_trade/{name}.json'; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(json.dumps({'values': values}, indent=1) + '\n')
print(len(TRADES), 'trades')
