"""Makes every picture, model, text and data file of Dragon Packs: python3 tools/pack_art/generate.py"""
import json, shutil
from multiprocessing import Pool
from pathlib import Path
import numpy as np
from PIL import Image
import icons, screens, sculpts, texts
from sculpts import ELEMENTS
from worn_sheet import ACCENT

ROOT = Path(__file__).resolve().parents[2] / 'packs'
RES = ROOT / 'src/main/resources'
ASSETS, DATA = RES / 'assets/dragon_packs', RES / 'data/dragon_packs'
SPECIAL = ['mimic_pack', 'dwarven_pack', 'herbalist_basket', 'quiver_pack', 'alchemist_rack', 'void_pack']
DRAGON = ['dragon_pack_' + e for e in ELEMENTS]


def write(path, value, compact=False):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, separators=(',', ':')) if compact else json.dumps(value, ensure_ascii=False, indent=2) + '\n')


def save(path, image):
    path.parent.mkdir(parents=True, exist_ok=True); image.save(path, optimize=True)


def dp(name): return 'dragon_packs:' + name


# ---- pictures and models

def item(name, base, over=None):
    save(ASSETS / f'textures/item/{name}.png', base); layers = {'layer0': dp('item/' + name)}; model = {'type': 'minecraft:model', 'model': dp('item/' + name)}
    if over is not None:
        save(ASSETS / f'textures/item/{name}_dye.png', over); layers['layer1'] = dp(f'item/{name}_dye'); r, g, b = ACCENT[name]
        model['tints'] = [{'type': 'minecraft:constant', 'value': -1}, {'type': 'minecraft:dye', 'default': (r << 16 | g << 8 | b) - (1 << 24)}]
    write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': layers}); write(ASSETS / f'items/{name}.json', {'model': model})


def pack(name):
    item(name, *icons.pack(name)); base, over = screens.dress(name, *screens.frame(name)); save(ASSETS / f'textures/gui/{name}.png', base)
    if over is not None: save(ASSETS / f'textures/gui/{name}_dye.png', over)
    write(ASSETS / f'sculpts/{name}.json', sculpts.build([name])[name], True)


def pictures():
    with Pool(4) as pool: pool.map(pack, list(sculpts.ALL))
    for name, f in icons.UPGRADES.items(): item(name, f().image())
    save(ASSETS / 'textures/gui/buttons.png', screens.buttons()); save(ASSETS / 'textures/gui/trash.png', screens.trash()); save(ASSETS / 'textures/gui/bench.png', screens.bench()); save(ASSETS / 'textures/worn/halo.png', screens.halo()); save(ASSETS / 'textures/worn/white.png', Image.new('RGBA', (16, 16), (255,) * 4))
    save(ASSETS / 'textures/gui/advancement.png', leather())
    # the empty slot: the outline of a pack
    out = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(('................', '.....######.....', '....#......#....', '...##########...', '..#..........#..', '..#..........#..', '..#..........#..', '..############..', '..#...####...#..', '..#...####...#..', '..#..........#..', '..#.########.#..', '..#.#......#.#..', '..#.#......#.#..', '..############..', '................')):
        for x, c in enumerate(row): out[y, x] = (72, 72, 72, 255) if c == '#' else (112, 112, 112, 90) if 2 < x < 13 and 3 < y < 14 else (0,) * 4
    save(ASSETS / 'textures/slot/empty_backpack_slot.png', Image.fromarray(out))


def leather():
    r = np.random.default_rng(3).random((16, 16)); v = np.clip(np.round((.3 + .16 * r) * 8), 0, 8).astype(int); return Image.fromarray(sculpts.HIDE[v].astype(np.uint8))


# ---- texts

def language(k):
    p = lambda s: s.replace('%s', '\0').replace('%', '%%').replace('\0', '%s'); out = {key: p(v[k]) for key, v in texts.OTHER.items()}
    for n, v in texts.PACKS.items(): out[f'item.dragon_packs.{n}'], out[f'item.dragon_packs.{n}.lore'] = v[k]
    for n, v in texts.TRAITS.items(): out[f'trait.dragon_packs.{n}'], out[f'trait.dragon_packs.{n}.desc'] = v[k][0], p(v[k][1])
    for n, v in texts.UPGRADES.items(): out[f'item.dragon_packs.{n}'], out[f'upgrade.dragon_packs.{n}'] = v[k]
    for n, v in texts.GOALS.items(): out[f'advancement.dragon_packs.{n}'], out[f'advancement.dragon_packs.{n}.desc'] = v[k]
    return out


# ---- recipes

M, I = 'minecraft:', 'iceandfire:'
LEATHER = M + 'leather'


def known(name, unlock, cond={}):
    has = {'trigger': M + 'inventory_changed', 'conditions': {'items': [{'items': unlock}]}}; got = {'trigger': M + 'recipe_unlocked', 'conditions': {'recipes': dp(name)}}
    write(DATA / f'advancement/recipes/{name}.json', {**cond, 'parent': M + 'recipes/root', 'criteria': {'has': has, 'has_the_recipe': got}, 'requirements': [['has_the_recipe', 'has']], 'rewards': {'recipes': [dp(name)]}})


def recipe(name, pattern, key, kind=M + 'crafting_shaped', unlock=None, needs=None):
    cond = {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': needs}]} if needs else {}
    write(DATA / f'recipe/{name}.json', {**cond, 'type': kind, 'category': 'equipment', 'pattern': pattern, 'key': key, 'result': {'id': dp(name)}}); known(name, unlock, cond)


# every pack: its body in the corners, the mark of its rank on the four sides, and in the middle the pack before it
STEPS = {'satchel': (LEATHER, M + 'string', M + 'chest'), 'adventurer_pack': (LEATHER, M + 'iron_ingot', dp('satchel')), 'explorer_pack': (LEATHER, M + 'diamond', dp('adventurer_pack')),
         **{'dragon_pack_' + e: (f'#iceandfire:scales/dragon/{e}', I + 'dragonbone', dp('explorer_pack')) for e in ELEMENTS}, 'titan_pack': (M + 'shulker_shell', '#iceandfire:dragon_steels', '#dragon_packs:dragon_packs')}
# every improvement: leather around the thing that does the work
WRAPPED = dict(magnet='compass', collector='hopper', feeder='golden_carrot', potion_belt='glass_bottle', torch_keeper='torch', workbench='crafting_table', fire_lining='magma_cream')


def recipes():
    for n, (body, mark, before) in STEPS.items():
        recipe(n, ['BMB', 'MPM', 'BMB'], {'B': body, 'M': mark, 'P': before}, M + 'crafting_shaped' if n == 'satchel' else dp('pack_upgrade'), LEATHER if n == 'satchel' else before, 'dragon_elements' if n.split('_')[-1] in ('water', 'plant', 'earth', 'wind', 'arcane') else None)
    for n in ('satchel', 'adventurer_pack', 'explorer_pack'): write(DATA / f'recipe/{n}_dyed.json', {'type': M + 'crafting_dye', 'group': 'dyed_packs', 'target': dp(n), 'dye': '#minecraft:dyes', 'result': {'id': dp(n)}}); known(n + '_dyed', dp(n))
    for n, thing in WRAPPED.items(): recipe(n, [' L ', 'LXL', ' L '], {'L': LEATHER, 'X': M + thing}, unlock=dp('satchel'))
    recipe('soul_charm', [' H ', 'LTL', ' H '], {'L': LEATHER, 'H': '#iceandfire:dragon_hearts', 'T': M + 'totem_of_undying'}, unlock=M + 'totem_of_undying')


# ---- loot

def thing(name, low=1, high=1, weight=1, potion=None):
    does = ([{'type': M + 'set_count', 'count': {'type': M + 'uniform', 'min': low, 'max': high}}] if high > 1 else []) + ([{'type': M + 'set_potion', 'id': M + potion}] if potion else [])
    return {'type': M + 'item', **({'modifier': does if len(does) > 1 else does[0]} if does else {}), 'name': name if ':' in name else M + name, 'weight': weight}


INSIDE = dict(
    satchel=(2, 4, [('bread', 1, 4, 5), ('apple', 1, 4, 4), ('torch', 3, 12, 5), ('string', 1, 5, 3), ('map', 1, 1, 2), ('coal', 1, 6, 3), ('iron_ingot', 1, 3, 2), ('emerald', 1, 2, 1)]),
    adventurer_pack=(3, 6, [('cooked_beef', 2, 6, 5), ('torch', 6, 20, 5), ('lead', 1, 1, 2), ('arrow', 4, 16, 4), ('iron_ingot', 2, 6, 4), ('gold_ingot', 1, 4, 3), ('ender_pearl', 1, 2, 1), ('white_bed', 1, 1, 2), (I + 'silver_ingot', 1, 5, 3)]),
    explorer_pack=(4, 7, [('golden_carrot', 2, 6, 5), ('torch', 12, 32, 5), ('compass', 1, 1, 2), ('spyglass', 1, 1, 2), ('diamond', 1, 3, 2), ('ender_pearl', 2, 5, 3), ('map', 1, 3, 3), ('golden_apple', 1, 2, 1), (I + 'silver_ingot', 3, 9, 4)]),
    mimic_pack=(4, 7, [('bone', 2, 9, 6), ('rotten_flesh', 2, 9, 4), ('gold_nugget', 5, 24, 5), ('gold_ingot', 2, 8, 4), ('leather_boots', 1, 1, 3), ('emerald', 1, 6, 3), ('diamond', 1, 3, 2), ('experience_bottle', 2, 8, 3)]),
    dwarven_pack=(4, 8, [('raw_iron', 5, 20, 5), ('raw_gold', 3, 12, 4), ('coal', 8, 32, 5), ('diamond', 1, 5, 3), ('iron_pickaxe', 1, 1, 2), ('mushroom_stew', 1, 1, 2), ('lantern', 1, 4, 3), ('gold_block', 1, 1, 1), (I + 'sapphire_gem', 1, 4, 3), (I + 'silver_ingot', 3, 12, 4)]),
    herbalist_basket=(4, 8, [('wheat_seeds', 4, 16, 5), ('carrot', 3, 12, 5), ('potato', 3, 12, 5), ('sweet_berries', 3, 10, 4), ('red_mushroom', 2, 6, 4), ('brown_mushroom', 2, 6, 4), ('nether_wart', 2, 8, 2), ('glow_berries', 2, 8, 3), ('bone_meal', 4, 16, 4), ('golden_carrot', 1, 4, 2)]),
    quiver_pack=(3, 6, [('arrow', 16, 48, 9), ('spectral_arrow', 4, 16, 4), ('string', 2, 8, 3), ('feather', 3, 12, 3), ('flint', 3, 12, 3), ('crossbow', 1, 1, 1), ('bow', 1, 1, 1)]),
    alchemist_rack=(4, 7, [('potion', 1, 1, 5, 'healing'), ('potion', 1, 1, 4, 'swiftness'), ('potion', 1, 1, 3, 'fire_resistance'), ('potion', 1, 1, 3, 'regeneration'), ('potion', 1, 1, 3, 'night_vision'), ('potion', 1, 1, 2, 'strength'), ('glass_bottle', 2, 8, 4), ('nether_wart', 3, 12, 4), ('blaze_powder', 1, 6, 3), ('glowstone_dust', 2, 8, 3), ('redstone', 3, 12, 3)]),
    void_pack=(4, 7, [('ender_pearl', 2, 8, 5), ('chorus_fruit', 4, 16, 5), ('obsidian', 2, 8, 3), ('echo_shard', 1, 3, 2), ('diamond', 2, 6, 3), ('ender_eye', 1, 4, 3), ('shulker_shell', 1, 2, 1), ('amethyst_shard', 4, 16, 3)]))


def loot():
    table = lambda entries, rolls=1: {'type': M + 'generic', 'pools': [{'rolls': rolls, 'entries': entries}]}
    for n, (low, high, e) in INSIDE.items(): write(DATA / f'loot_table/inside/{n}.json', table([thing(*x) for x in e], {'type': M + 'uniform', 'min': low, 'max': high}))
    for n in DRAGON: write(DATA / f'loot_table/inside/{n}.json', table([thing(I + 'dragonbone', 1, 4, 5), thing(f'iceandfire:{n[12:]}_dragon_blood' if n[12:] in ('fire', 'ice', 'lightning') else 'gold_ingot', 1, 2, 2), thing('gold_ingot', 3, 12, 4), thing('diamond', 1, 4, 3), thing('experience_bottle', 2, 8, 3), thing(I + 'silver_ingot', 3, 12, 4)], {'type': M + 'uniform', 'min': 3, 'max': 6}))
    for n in ('satchel', 'adventurer_pack', 'explorer_pack', *DRAGON, *SPECIAL): write(DATA / f'loot_table/packs/{n}.json', table([thing(dp(n))]))
    write(DATA / 'loot_table/packs/special.json', table([thing(dp(n), weight=1 if n == 'void_pack' else 3) for n in SPECIAL]))
    write(DATA / 'loot_table/upgrades/common.json', table([thing(dp(n), weight=w) for n, w in (('torch_keeper', 4), ('feeder', 4), ('workbench', 4), ('collector', 3), ('magnet', 3))]))
    write(DATA / 'loot_table/upgrades/rare.json', table([thing(dp(n), weight=w) for n, w in (('magnet', 4), ('collector', 4), ('potion_belt', 4), ('fire_lining', 3), ('soul_charm', 1))]))
    sources = []
    def add(what, chance, *where): sources.append({'tables': [w if ':' in w else M + 'chests/' + w for w in where], 'add': dp(what), 'chance': chance})
    village = lambda *v: ['village/village_' + i for i in v]; dungeon = lambda *d: ['dragon_dungeons:chests/' + i for i in d]
    add('packs/satchel', .10, *village('cartographer', 'tannery', 'plains_house', 'desert_house', 'savanna_house', 'snowy_house', 'taiga_house'), 'igloo_chest', 'shipwreck_supply', 'abandoned_camp_common_chest', 'spawn_bonus_chest', 'underwater_ruin_small')
    add('packs/satchel', .08, 'abandoned_mineshaft', 'simple_dungeon', 'pillager_outpost', 'ruined_portal'); add('packs/adventurer_pack', .05, 'abandoned_mineshaft', 'simple_dungeon', 'pillager_outpost', 'desert_pyramid', 'jungle_temple', 'stronghold_corridor', 'shipwreck_treasure', 'abandoned_camp_secret_chest', 'iceandfire:chest/graveyard', *dungeon('tier_1', 'tier_2'))
    add('packs/explorer_pack', .06, 'woodland_mansion', 'stronghold_library', 'trial_chambers/reward_rare', 'iceandfire:chest/cyclops_cave', 'iceandfire:chest/hydra_cave', *dungeon('tier_3', 'tier_4', 'tier_5', 'tier_6'))
    add('upgrades/common', .10, 'abandoned_mineshaft', 'simple_dungeon', 'pillager_outpost', 'desert_pyramid', 'jungle_temple', 'trial_chambers/reward_common', 'stronghold_crossing', 'stronghold_corridor', *village('toolsmith', 'armorer', 'temple'), 'iceandfire:chest/graveyard', *dungeon('tier_1', 'tier_2', 'tier_3'))
    add('upgrades/rare', .10, 'woodland_mansion', 'stronghold_library', 'ancient_city', 'end_city_treasure', 'bastion_treasure', 'nether_bridge', 'trial_chambers/reward_rare', 'trial_chambers/reward_ominous_rare', 'iceandfire:chest/cyclops_cave', 'iceandfire:chest/hydra_cave', 'iceandfire:chest/mausoleum_chest', *(f'iceandfire:chest/mausoleum_{e}' for e in ELEMENTS if e != 'ice'), *dungeon('tier_4', 'tier_5', 'tier_6'))
    for e in ELEMENTS:
        if e == 'arcane': continue  # it has no caves
        add('packs/dragon_pack_' + e, .05, *[f'iceandfire:chest/{e}_dragon_{g}_cave' for g in ('male', 'female')]); add('upgrades/rare', .12, *[f'iceandfire:chest/{e}_dragon_{g}_cave' for g in ('male', 'female')]); add('upgrades/common', .10, f'iceandfire:chest/{e}_dragon_roost')
    add('packs/mimic_pack', .02, 'simple_dungeon', 'desert_pyramid', 'stronghold_corridor'); add('packs/mimic_pack', .08, 'dragon_dungeons:entities/mimic', *dungeon('crypt'))
    add('packs/dwarven_pack', .02, 'abandoned_mineshaft'); add('packs/dwarven_pack', .06, 'bastion_treasure', 'iceandfire:chest/cyclops_cave', *dungeon('forge')); add('packs/dwarven_pack', .03, 'bastion_other', 'bastion_bridge')
    add('packs/herbalist_basket', .04, *village('plains_house', 'taiga_house', 'temple')); add('packs/herbalist_basket', .10, 'jungle_temple', *dungeon('roots'))
    add('packs/quiver_pack', .10, 'pillager_outpost', *village('fletcher')); add('packs/quiver_pack', .08, *dungeon('sand', 'frost'))
    add('packs/alchemist_rack', .12, 'igloo_chest', *dungeon('tower')); add('packs/alchemist_rack', .06, 'woodland_mansion', 'stronghold_library')
    add('packs/void_pack', .05, 'end_city_treasure', 'ancient_city'); add('packs/void_pack', .08, *dungeon('void', 'abyss'))
    add('packs/special', .25, *dungeon('conquest')); add('packs/special', .06, *dungeon('champion'), 'trial_chambers/reward_ominous_unique'); add('upgrades/rare', .35, *dungeon('conquest', 'champion'))
    write(DATA / 'loot_modifiers/packs.json', {'type': dp('packs'), 'sources': sources})


# ---- tags, the slot, advancements

def data():
    tag = lambda space, name, values: write(RES / f'data/{space}/tags/item/{name}.json', {'values': values}); maybe = lambda n: {'id': n, 'required': False}
    write(DATA / 'curios/slots/backpack.json', {'size': 1, 'operation': 'SET', 'icon': dp('slot/empty_backpack_slot'), 'order': 90}); write(DATA / 'curios/entities/player.json', {'entities': [M + 'player'], 'slots': ['backpack']})
    tag('curios', 'backpack', [dp(n) for n in sculpts.ALL]); tag('dragon_packs', 'dragon_packs', [dp(n) for n in DRAGON]); tag('dragon_packs', 'special', [dp(n) for n in SPECIAL]); tag('dragon_packs', 'upgrades', [dp(n) for n in icons.UPGRADES])
    tag('dragon_packs', 'not_in_packs', ['#c:shulker_boxes'])
    tag('dragon_packs', 'torches', [M + 'torch', M + 'soul_torch', M + 'redstone_torch', maybe(M + 'copper_torch'), maybe(I + 'dread_torch')]); tag('dragon_packs', 'arrows', ['#minecraft:arrows', maybe('#spartan_weaponry_unofficial:bolts')])
    tag('dragon_packs', 'herbs', ['#c:crops', '#c:seeds', '#c:flowers', '#c:mushrooms', '#c:foods/berry', '#c:foods/fruit', '#c:foods/vegetable', '#minecraft:saplings', maybe(I + 'fire_lily'), maybe(I + 'frost_lily'), maybe(I + 'lightning_lily')])
    tag('minecraft', 'cauldron_can_remove_dye', [dp(n) for n in ('satchel', 'adventurer_pack', 'explorer_pack')])
    def goal(name, icon, items, parent=None, frame='task', all_=False):
        c = {i.split(':')[1]: i for i in items} if all_ else {'has': items if isinstance(items, str) else list(items)}
        c = {k: {'trigger': M + 'inventory_changed', 'conditions': {'items': [{'items': v}]}} for k, v in c.items()}
        write(DATA / f'advancement/{name}.json', {**({'parent': dp(parent)} if parent else {}), 'criteria': c, 'display': {'icon': {'id': dp(icon)}, 'title': {'translate': f'advancement.dragon_packs.{name}'}, 'description': {'translate': f'advancement.dragon_packs.{name}.desc'},
              'frame': frame, **({'background': 'dragon_packs:gui/advancement', 'show_toast': False, 'announce_to_chat': False} if not parent else {})}, 'requirements': [[k] for k in c]})
    goal('root', 'explorer_pack', [dp(n) for n in (*sculpts.ALL, *icons.UPGRADES)]); goal('satchel', 'satchel', dp('satchel'), 'root'); goal('explorer', 'explorer_pack', dp('explorer_pack'), 'satchel'); goal('dragon', 'dragon_pack_fire', '#dragon_packs:dragon_packs', 'explorer', 'goal'); goal('titan', 'titan_pack', dp('titan_pack'), 'dragon', 'challenge')
    goal('upgrade', 'magnet', '#dragon_packs:upgrades', 'root'); goal('soul', 'soul_charm', dp('soul_charm'), 'upgrade', 'goal'); goal('special', 'mimic_pack', '#dragon_packs:special', 'root', 'goal'); goal('collection', 'void_pack', [dp(n) for n in SPECIAL], 'special', 'challenge', True)


if __name__ == '__main__':
    assert set(texts.PACKS) == set(sculpts.ALL) and set(texts.UPGRADES) == set(icons.UPGRADES) and set(texts.TRAITS) == set(SPECIAL)
    for old in (ASSETS, RES / 'data'): shutil.rmtree(old, ignore_errors=True)
    pictures()
    for l, k in dict(es_es=0, es_mx=0, en_us=1).items(): write(ASSETS / f'lang/{l}.json', language(k))
    recipes(); loot(); data()
    print(len(sculpts.ALL), 'packs,', len(icons.UPGRADES), 'upgrades')
