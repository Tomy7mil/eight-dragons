"""Makes every picture, model, text and data file of Dragon Relics: python3 tools/relic_art/generate.py"""
import json, re, shutil, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image
import gear, icons, sculpts, texts, textures
from relics import ELEMENTS, RELICS, ROOT, TIERS
sys.path.insert(0, str(ROOT.parent / 'tools')); import recipe_book

RES = ROOT / 'src/main/resources'
ASSETS, DATA = RES / 'assets/dragon_relics', RES / 'data/dragon_relics'
FRAMES = 8
SLOTS = dict(ring=2, necklace=1, bracelet=2, belt=1, charm=1, back=1, head=1, hands=1, feet=1)


def write(path, value, compact=False):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, separators=(',', ':')) if compact else json.dumps(value, ensure_ascii=False, indent=2) + '\n')


def save(path, image):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def rl(name): return 'dragon_relics:' + name


# ---- pictures and models

def item(name):
    frames = [icons.draw(name, k / FRAMES) for k in range(FRAMES)]
    path = ASSETS / f'textures/item/{name}.png'
    if all(np.array_equal(np.asarray(frames[0]), np.asarray(f)) for f in frames): save(path, frames[0])
    else:
        strip = Image.new('RGBA', (32, 32 * FRAMES))
        for k, f in enumerate(frames): strip.paste(f, (0, 32 * k))
        save(path, strip)
        # sparks that jump are not blended, everything else flows
        jumps = len({np.asarray(f).tobytes() for f in frames}) <= 2
        write(ASSETS / f'textures/item/{name}.png.mcmeta', {'animation': {'frametime': 6 if jumps else 3}})
    write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': rl('item/' + name)}})
    write(ASSETS / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': rl('item/' + name)}})


def slots():
    """Outlines for the empty slots that Curios has no picture of."""
    for slot, of in dict(feet='seven_league_boots').items():
        a = np.asarray(icons.draw(of, 0).resize((16, 16), Image.BOX))[..., 3] > 120
        from scipy import ndimage as nd
        rim = a & ~nd.binary_erosion(a)
        out = np.zeros((16, 16, 4), np.uint8); out[a] = (112, 112, 112, 90); out[rim] = (72, 72, 72, 255)
        save(ASSETS / f'textures/slot/empty_{slot}_slot.png', Image.fromarray(out, 'RGBA'))


def altar_model():
    s, t, g = '#stone', '#top', '#gold'
    def box(x0, y0, z0, x1, y1, z1, side=s, up=None, down=None):
        up, down = up or side, down or side
        faces = {}
        for f in ('north', 'south', 'west', 'east'):
            a, b = (x0, x1) if f in ('north', 'south') else (z0, z1)
            faces[f] = {'uv': [a, 16 - y1, b, 16 - y0], 'texture': side}
        faces['up'], faces['down'] = {'uv': [x0, z0, x1, z1], 'texture': up}, {'uv': [x0, z0, x1, z1], 'texture': down}
        return {'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': faces}
    e = [box(1, 0, 1, 15, 2, 15), box(2.5, 2, 2.5, 13.5, 3, 13.5, g, s), box(5, 3, 5, 11, 10, 11)]
    for x in (3.5, 10.5):
        for z in (3.5, 10.5): e += [box(x, 3, z, x + 2, 10, z + 2, g), box(x - .25, 5.5, z - .25, x + 2.25, 7, z + 2.25)]
    e += [box(3, 9.5, 3, 13, 11, 13), box(1.5, 11, 1.5, 14.5, 12, 14.5, g), box(1, 12, 1, 15, 14, 15, s, t)]
    for x in (0.5, 12.5):
        for z in (0.5, 12.5): e.append(box(x, 11.5, z, x + 3, 14.75, z + 3, g))
    write(ASSETS / 'models/block/relic_altar.json', {'parent': 'minecraft:block/block', 'textures': {'stone': rl('block/altar_stone'), 'top': rl('block/altar_top'), 'gold': rl('block/altar_gold'), 'particle': rl('block/altar_stone')}, 'elements': e})
    write(ASSETS / 'blockstates/relic_altar.json', {'variants': {'': {'model': rl('block/relic_altar')}}})
    write(ASSETS / 'items/relic_altar.json', {'model': {'type': 'minecraft:model', 'model': rl('block/relic_altar')}})


def pictures():
    with Pool() as pool: pool.map(item, [*RELICS, 'relic_dust'])
    slots()
    for name, im in textures.effects().items(): save(ASSETS / f'textures/effect/{name}.png', im)
    for name, im in textures.capes().items(): save(ASSETS / f'textures/worn/{name}.png', im)
    save(ASSETS / 'textures/worn/white.png', Image.new('RGBA', (16, 16), (255, 255, 255, 255)))
    for name, im in textures.screens().items(): save(ASSETS / f'textures/gui/{name}.png', im)
    for name, im in textures.altar().items(): save(ASSETS / f'textures/block/{name}.png', im)
    for name, parts in sculpts.build({n: r.slot for n, r in RELICS.items()}).items(): write(ASSETS / f'sculpts/{name}.json', parts, True)
    altar_model()


# ---- texts

def escape(s):
    """The game wants every per cent sign that is not a number twice."""
    return re.sub(r'%(?!\d\$s|s|%)', '%%', s.replace('%%', '\0')).replace('\0', '%%')


def language(k):
    out = {}
    for key, value in {**texts.OTHER, **gear.texts()}.items(): out[key] = escape(value[k])
    for name, both in texts.RELICS.items():
        title, ability, does, lore = both[k]
        out[f'item.dragon_relics.{name}'], out[f'relic.dragon_relics.{name}'] = title, ability
        out[f'relic.dragon_relics.{name}.desc'], out[f'relic.dragon_relics.{name}.lore'] = escape(does), lore
        out[f'jei.dragon_relics.hint.{name}'] = hint(name, k)
    for kind, t in texts.DEATHS.items():
        out[f'death.attack.dragon_relics.{kind}'], out[f'death.attack.dragon_relics.{kind}.player'] = t[k * 2], t[k * 2 + 1]
    return out


CREATURES = {
    # tables: relic, chance, name
    'gorgon': ('gorgon_medallion', .20, ("la gorgona", "the gorgon")), 'siren': ('siren_tear', .08, ("las sirenas", "sirens")), 'hydra': ('hydra_necklace', .20, ("la hidra", "the hydra")),
    'cyclops': ('cyclops_eye', .20, ("los cíclopes", "cyclopes")), 'dread_lich': ('dread_crown', .10, ("los liches del Terror", "dread liches")), 'amphithere': ('amphithere_cape', .06, ("los anfípteros", "amphitheres")),
    'hippogryph': ('hippogryph_cape', .06, ("los hipogrifos", "hippogryphs")), 'stymphalian_bird': ('stymphalian_cape', .05, ("los pájaros del Estínfalo", "stymphalian birds")),
    'troll_forest troll_frost troll_mountain': ('troll_cape', .08, ("los trols", "trolls")), 'ghost': ('soul_lantern', .05, ("los fantasmas", "ghosts")), 'pixie': ('pixie_lamp', .04, ("las pixies", "pixies")),
    'sea_serpent': ('serpent_belt', .15, ("las serpientes marinas", "sea serpents")), 'deathworm_red_giant deathworm_tan_giant deathworm_white_giant': ('quake_boots', .12, ("los gusanos de la muerte gigantes", "giant death worms")),
    'cockatrice': ('mirror_charm', .06, ("las cocatrices", "cockatrices")),
    'minecraft:warden': ('silent_boots', .5, ("el Warden", "the Warden")), 'minecraft:elder_guardian': ('water_necklace', .25, ("los guardianes ancianos", "elder guardians")), 'minecraft:wither': ('blood_vial', .5, ("el Wither", "the Wither")),
    'minecraft:breeze': ('wind_anklets', .03, ("los breezes", "breezes")), 'minecraft:ravager': ('ram_horns', .15, ("los devastadores", "ravagers")), 'minecraft:piglin_brute': ('greed_ring', .10, ("los piglins brutos", "piglin brutes")),
    'minecraft:evoker': ('lucky_die', .15, ("los invocadores", "evokers")), 'minecraft:cave_spider': ('spider_cape', .01, ("las arañas de cueva", "cave spiders")), 'minecraft:witch': ('alchemist_belt', .03, ("las brujas", "witches")),
    'minecraft:enderman': ('void_ring', .001, ("los endermans, casi nunca", "endermen, almost never")), 'minecraft:blaze': ('ember_boots', .01, ("los blazes", "blazes")), 'minecraft:stray': ('hawk_ring', .01, ("los esqueletos glaciales", "strays")),
}
DROPS = {v[0]: v[2] for v in CREATURES.values()}
DRAGONS = dict(fire=("los dragones de fuego", "fire dragons"), ice=("los dragones de hielo", "ice dragons"), lightning=("los dragones de rayo", "lightning dragons"), water=("los dragones de agua", "water dragons"),
               plant=("los dragones de planta", "plant dragons"), earth=("los dragones de tierra", "earth dragons"), wind=("los dragones de viento", "wind dragons"))


# those that are only found in one place, and where
PLACES = {n: ("Solo se encuentra en el Eco, detrás del portal del warden.", "Only found in the Echo, behind the portal of the warden.") for n in ('moss_slippers', 'resonant_heart', 'deep_voice')}


def hint(name, k):
    r = RELICS[name]
    if name in PLACES: return PLACES[name][k]
    parts = []
    if name in DROPS: parts.append(("También la sueltan: %s.", "Also dropped by %s.")[k] % DROPS[name][k])
    if r.element: parts.append(("La sueltan %s y aparece en sus guaridas.", "Dropped by %s and found in their lairs.")[k] % DRAGONS[r.element][k])
    parts.append((("Se puede fabricar.", "It can be crafted."), ("No se puede fabricar: hay que encontrarla.", "It cannot be crafted: it has to be found."))[name not in RECIPES][k])
    return ' '.join(parts)


# ---- recipes

I, V = 'iceandfire:', 'minecraft:'
# every relic is made like the others that are worn in the same place: M is what it is made of and G the thing that gives it its power. Epic ones ask for two pinches of dust and legendary ones for four
SHAPES = dict(
    ring=dict(plain=(' G ', 'M M', ' M '), epic=('DGD', 'M M', ' M ')), necklace=dict(plain=('MMM', 'M M', ' G '), epic=('MMM', 'M M', 'DGD')), bracelet=dict(plain=('MGM', 'M M', ' M '), epic=('MGM', 'M M', 'DMD')),
    belt=dict(plain=('MMM', 'MGM'), epic=('MMM', 'MGM', 'D D')), charm=dict(plain=(' M ', 'MGM', ' M '), epic=('DMD', 'MGM', ' M '), legendary=('DMD', 'MGM', 'DMD')), back=dict(plain=('M M', 'MGM', 'MMM'), epic=('M M', 'MGM', 'DMD'), legendary=('MDM', 'DGD', 'MDM')),
    head=dict(plain=('MGM', 'M M'), epic=('MGM', 'M M', 'D D'), legendary=('MGM', 'MDM', 'DDD')), hands=dict(plain=('M M', 'MGM'), legendary=('MDM', 'MGM', 'DDD')), feet=dict(plain=('M M', 'MGM', 'M M'), epic=('MDM', 'MGM', 'MDM')))
STRING, L, GOLD, IRON, SILVER, D = V + 'string', V + 'leather', V + 'gold_ingot', V + 'iron_ingot', '#c:ingots/silver', rl('relic_dust')
STEEL, HEARTS, SCALES, TROLL = '#iceandfire:dragon_steels', '#iceandfire:dragon_hearts', '#iceandfire:scales/dragon', '#dragon_relics:troll_leathers'
# relic: what it is made of, and what gives it its power
RECIPES = {
    'magnet_ring': (IRON, V + 'lodestone'), 'greed_ring': (V + 'gold_block', V + 'emerald_block'), 'mana_ring': (SILVER, I + 'pixie_dust'), 'blood_ring': ('#c:bones/wither', '#iceandfire:dragon_bloods'), 'titan_seal': (V + 'copper_block', I + 'troll_tusk'),
    'hawk_ring': (SILVER, I + 'hippogryph_talon'), 'twin_seal': (STEEL, V + 'diamond'), 'rider_ring': (I + 'dragonbone', HEARTS),
    'fang_necklace': (STRING, I + 'troll_tusk'), 'treasure_necklace': (GOLD, V + 'compass'), 'mana_pendant': (GOLD, I + 'sapphire_gem'), 'hydra_necklace': (GOLD, I + 'hydra_heart'), 'siren_tear': (GOLD, I + 'siren_tear'),
    'thorn_bracelet': (V + 'dead_bush', V + 'cactus'), 'berserk_bracelet': (L, I + 'troll_tusk'), 'archer_bracelet': (L, I + 'amphithere_feather'), 'smith_bracelet': (GOLD, V + 'anvil'), 'hook_bracelet': (I + 'chain', V + 'tripwire_hook'), 'rune_bracelet': (STEEL, V + 'amethyst_block'),
    'alchemist_belt': (L, V + 'brewing_stand'), 'giant_belt': (TROLL, I + 'cyclops_eye'), 'tool_belt': (L, V + 'iron_pickaxe'), 'serpent_belt': ('#iceandfire:scales/sea_serpent', I + 'sea_serpent_fang'), 'feast_belt': (L, V + 'cake'),
    'dragon_heart': (HEARTS, V + 'nether_star'), 'soul_lantern': (I + 'ectoplasm', V + 'soul_lantern'), 'pixie_lamp': (I + 'pixie_dust', I + 'pixie_jar_empty'), 'dragon_eye': (SCALES, V + 'ender_eye'), 'dragon_whistle': (I + 'dragonbone', I + 'dragon_flute'),
    'lucky_die': (V + 'bone_block', V + 'gold_block'), 'mirror_charm': (V + 'glass_pane', I + 'cockatrice_eye'),
    'amphithere_cape': (I + 'amphithere_feather', I + 'amphithere_skull'), 'hippogryph_cape': (V + 'feather', I + 'hippogryph_talon'), 'dragon_mantle': (SCALES, HEARTS), 'spider_cape': (V + 'cobweb', V + 'spider_eye'), 'troll_cape': (TROLL, I + 'troll_tusk'), 'stymphalian_cape': (I + 'stymphalian_bird_feather', V + 'copper_ingot'),
    'dragon_crown': (STEEL, '#iceandfire:dragon_skulls'), 'miner_lamp': (GOLD, V + 'lantern'), 'laurel_crown': ('#minecraft:leaves', V + 'golden_helmet'), 'ram_horns': (L, V + 'goat_horn'), 'cyclops_eye': (L, I + 'cyclops_eye'),
    'forge_gloves': (L, V + 'blast_furnace'), 'duelist_gloves': (V + 'red_wool', V + 'diamond'), 'gardener_gloves': (L, V + 'bone_block'), 'stone_fists': (V + 'stone', V + 'obsidian'), 'dragon_claws': (SCALES, STEEL),
    'water_striders': (L, I + 'hippocampus_fin'), 'frost_boots': (L, V + 'blue_ice'), 'goat_sandals': (L, V + 'slime_ball'), 'silent_boots': ('#minecraft:wool', V + 'sculk'), 'seven_league_boots': (L, I + 'hippogryph_talon'),
}
for e in ELEMENTS:    # the four of each element: blood, blood, heart and steel
    scales = f'#iceandfire:scales/dragon/{e}'
    RECIPES |= {e + '_ring': (GOLD, f'iceandfire:{e}_dragon_blood'), e + '_bracelet': (scales, f'iceandfire:{e}_dragon_blood'), e + '_necklace': (GOLD, f'iceandfire:{e}_dragon_heart'), e + '_belt': (scales, f'iceandfire:dragonsteel_{e}_ingot')}


def recipes():
    for name, (made_of, power) in RECIPES.items():
        r = RELICS[name]; pattern = SHAPES[r.slot].get(r.tier) or SHAPES[r.slot]['plain']; assert r.tier in SHAPES[r.slot] or r.tier in ('common', 'rare'), name
        out = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': list(pattern), 'key': {'M': made_of, 'G': power, **({'D': D} if 'D' in ''.join(pattern) else {})}, 'result': {'id': rl(name)}}
        if r.element in ELEMENTS[3:]: out = {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'dragon_elements'}], **out}
        write(DATA / f'recipe/{name}.json', out)
    write(DATA / 'recipe/relic_altar.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['GBG', 'SSS', 'SSS'], 'key': {'G': GOLD, 'B': I + 'dragonbone', 'S': V + 'polished_deepslate'}, 'result': {'id': rl('relic_altar')}})
    recipe_book.unlock('relics')


# ---- loot

def loot():
    def table(ids): return {'type': 'minecraft:generic', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': rl(i)} for i in ids]}]}
    for tier in TIERS: write(DATA / f'loot_table/relics/{tier}.json', table([n for n, r in RELICS.items() if r.tier == tier and n not in PLACES]))
    write(DATA / 'loot_table/blocks/relic_altar.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': rl('relic_altar')}], 'condition': {'type': 'minecraft:survives_explosion'}}]})
    sources = []
    def chests(names, c=0, r=0, e=0, l=0, creature=False):
        sources.append({'tables': [n if ':' in n else 'minecraft:chests/' + n for n in names], **({'creature': True} if creature else {}), **{k: v for k, v in zip(TIERS, (c, r, e, l)) if v}})
    chests(['spawn_bonus_chest', 'igloo_chest', 'shipwreck_supply', 'shipwreck_map', 'underwater_ruin_small', 'abandoned_camp_common_chest', 'trial_chambers/corridor', 'trial_chambers/entrance', 'trial_chambers/supply'], .08, .02)
    chests(['village/village_' + v for v in ('armorer', 'cartographer', 'fletcher', 'mason', 'shepherd', 'tannery', 'temple', 'toolsmith', 'weaponsmith')], .08, .015)
    chests(['simple_dungeon', 'abandoned_mineshaft', 'pillager_outpost', 'ruined_portal', 'underwater_ruin_big', 'jungle_temple', 'trial_chambers/intersection', 'trial_chambers/reward_common', 'stronghold_corridor', 'stronghold_crossing', 'abandoned_camp_secret_chest'], .16, .06, .01)
    chests(['desert_pyramid', 'shipwreck_treasure', 'buried_treasure', 'nether_bridge', 'bastion_bridge', 'bastion_other', 'bastion_hoglin_stable', 'stronghold_library', 'trial_chambers/reward_rare', 'trial_chambers/reward_ominous_common', 'iceandfire:chest/graveyard'], .12, .14, .03, .004)
    chests(['woodland_mansion', 'end_city_treasure', 'ancient_city', 'ancient_city_ice_box', 'bastion_treasure', 'trial_chambers/reward_unique', 'trial_chambers/reward_ominous_rare', 'iceandfire:chest/cyclops_cave', 'iceandfire:chest/hydra_cave', 'iceandfire:chest/mausoleum_chest', *(f'iceandfire:chest/mausoleum_{e}' for e in 'fire lightning water plant earth wind arcane'.split())], .06, .16, .09, .02)
    chests(['trial_chambers/reward_ominous_unique'], 0, .2, .3, .08)
    chests(['dragon_deep:chests/titan_skull', 'dragon_deep:chests/lighthouse', 'dragon_deep:chests/hanging_house'], .06, .12, .06, .012)
    chests([f'iceandfire:chest/{e}_dragon_roost' for e in ELEMENTS], .12, .10, .02)
    chests([f'iceandfire:chest/{e}_dragon_male_cave' for e in ELEMENTS], .08, .16, .06, .01)
    chests([f'iceandfire:chest/{e}_dragon_female_cave' for e in ELEMENTS], .08, .18, .08, .015)
    for e in ELEMENTS: sources.append({'tables': [f'iceandfire:chest/{e}_dragon_{g}_cave' for g in ('male', 'female')], 'own': rl('relics/set_' + e), 'chance': .10})
    chests([f'iceandfire:entities/dragon/{e}_dragon_{g}' for e in ELEMENTS for g in ('male', 'female')], 0, .20, .12, .03, True)
    for e in ELEMENTS:
        sources.append({'tables': [f'iceandfire:entities/dragon/{e}_dragon_{g}' for g in ('male', 'female')], 'creature': True, 'own': rl('relics/set_' + e), 'chance': .30})
        write(DATA / f'loot_table/relics/set_{e}.json', table([n for n, r in RELICS.items() if r.element == e]))
    chests(['minecraft:entities/wither', 'minecraft:entities/warden'], 0, 0, 1, .30, True)
    chests(['minecraft:entities/elder_guardian', 'iceandfire:entities/hydra', 'iceandfire:entities/gorgon'], 0, .5, .15, .02, True)
    chests(['iceandfire:entities/cyclops', 'iceandfire:entities/sea_serpent', 'iceandfire:entities/dread_lich', 'minecraft:entities/evoker', 'minecraft:entities/ravager'], .1, .15, .04, .005, True)
    for tables, (relic, chance, _) in CREATURES.items():
        write(DATA / f'loot_table/relics/one/{relic}.json', table([relic]))
        sources.append({'tables': [t.replace(':', ':entities/') if ':' in t else 'iceandfire:entities/' + t for t in tables.split()], 'creature': True, 'own': rl('relics/one/' + relic), 'chance': chance})
    write(DATA / 'loot_modifiers/relics.json', {'type': 'dragon_relics:relics', 'sources': sources})
    return sources


# ---- tags, damage, slots, advancements

def tag(namespace, kind, name, values): write(RES / f'data/{namespace}/tags/{kind}/{name}.json', {'values': values})


def maybe(name): return {'id': name, 'required': False}


def data():
    for slot, size in SLOTS.items():
        icon = {'icon': rl('slot/empty_feet_slot')} if slot == 'feet' else {}
        write(DATA / f'curios/slots/{slot}.json', {'size': size, 'operation': 'SET', **icon})
        tag('curios', 'item', slot, [rl(n) for n, r in RELICS.items() if r.slot == slot])
    write(DATA / 'curios/entities/player.json', {'entities': ['minecraft:player'], 'slots': list(SLOTS)})
    kinds = [*ELEMENTS, 'arcane', 'bleeding']
    for k in kinds: write(DATA / f'damage_type/{k}.json', {'message_id': 'dragon_relics.' + k, 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player', **({'effects': 'burning'} if k == 'fire' else {'effects': 'freezing'} if k == 'ice' else {})})
    tag('dragon_relics', 'damage_type', 'relic', [rl(k) for k in kinds])
    for e in ELEMENTS: tag('iceandfire', 'damage_type', 'element/' + e, [rl(e)])
    for name in ('bypasses_cooldown', 'no_knockback', 'witch_resistant_to'): tag('minecraft', 'damage_type', name, [rl(k) for k in kinds])
    for name, k in dict(is_fire='fire', is_freezing='ice', is_lightning='lightning', bypasses_armor='bleeding').items(): tag('minecraft', 'damage_type', name, [rl(k)])
    spartan = 'battleaxes battle_hammers glaives greatswords halberds katanas lances longswords pikes quarterstaves scythes warhammers'.split()
    tag('dragon_relics', 'item', 'two_handed', ['#minecraft:axes', 'minecraft:mace', *[maybe('#spartan_weaponry_unofficial:' + s) for s in spartan], *[maybe('iceandfire:troll_weapon_' + s) for s in ('axe', 'column', 'column_forest', 'column_frost', 'hammer', 'trunk', 'trunk_frost')]])
    tag('dragon_relics', 'item', 'troll_leathers', [f'iceandfire:troll_leather_{k}' for k in ('forest', 'frost', 'mountain')])
    tag('dragon_relics', 'item', 'altar/level_2', ['minecraft:gold_ingot', maybe('#c:ingots/silver')])
    tag('dragon_relics', 'item', 'altar/level_3', ['minecraft:diamond', 'minecraft:emerald', maybe('iceandfire:sapphire_gem')])
    tag('dragon_relics', 'item', 'altar/level_4', ['#iceandfire:scales/dragon'])
    tag('dragon_relics', 'item', 'altar/level_5', ['#iceandfire:dragon_hearts'])
    tag('minecraft', 'block', 'mineable/pickaxe', [rl('relic_altar')])
    def goal(name, icon, parent=None, frame='task', criteria=None):
        c = criteria or {'done': {'trigger': 'minecraft:impossible'}}
        write(DATA / f'advancement/{name}.json', {**({'parent': rl(parent)} if parent else {}), 'criteria': c, 'display': {'icon': {'id': rl(icon)}, 'title': {'translate': f'advancement.dragon_relics.{name}'}, 'description': {'translate': f'advancement.dragon_relics.{name}.desc'},
              'frame': frame, **({'background': 'dragon_relics:gui/advancement', 'show_toast': False, 'announce_to_chat': False} if not parent else {})}, 'requirements': [list(c)]})
    has = lambda *items: {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': list(items) if len(items) > 1 else items[0]}]}}}
    goal('root', 'dragon_crown', criteria=has(*[rl(n) for n in RELICS], rl('relic_dust')))
    goal('first_relic', 'mana_ring', 'root'); goal('dressed_up', 'laurel_crown', 'first_relic', 'goal'); goal('full_set', 'fire_belt', 'first_relic', 'challenge'); goal('legendary', 'phoenix_amulet', 'first_relic', 'goal')
    goal('altar', 'relic_altar', 'root', criteria=has(rl('relic_altar'))); goal('upgraded', 'relic_dust', 'altar'); goal('perfect', 'hourglass', 'upgraded', 'challenge')
    goal('tempered', 'relic_dust', 'altar'); goal('legendary_gear', 'dragon_crown', 'tempered', 'challenge')
    for name, items in gear.POOLS.items(): tag('dragon_relics', 'item', 'gear/' + name, [i if i.startswith('minecraft:') else maybe(i) for i in dict.fromkeys(items)])
    for name, image in gear.frames().items(): save(ASSETS / f'textures/gui/sprites/tooltip/{name}.png', image); write(ASSETS / f'textures/gui/sprites/tooltip/{name}.png.mcmeta', gear.META)
    write(DATA / 'loot_modifiers/gear.json', {'type': 'dragon_relics:gear', 'priority': -100, 'places': [{'text': t, 'odds': list(o)} for t, o in gear.PLACES]})
    save(ASSETS / 'textures/gui/advancement.png', textures.altar()['altar_stone'].resize((16, 16), Image.BOX))


if __name__ == '__main__':
    assert set(texts.RELICS) == set(RELICS) and set(RECIPES) <= set(RELICS)
    # with names after it, only the pictures of those are made anew
    if sys.argv[1:]:
        for name in sys.argv[1:]: item(name)
        for name, parts in sculpts.build({n: RELICS[n].slot for n in sys.argv[1:] if n in RELICS}).items(): write(ASSETS / f'sculpts/{name}.json', parts, True)
    else:
        for old in (ASSETS, RES / 'data'): shutil.rmtree(old, ignore_errors=True)
        pictures()
    write(ASSETS / 'lang/es_es.json', language(0)); write(ASSETS / 'lang/es_mx.json', language(0)); write(ASSETS / 'lang/en_us.json', language(1))
    recipes(); data(); loot()
    print(len(RELICS), 'relics,', len(RECIPES), 'recipes,', {t: sum(r.tier == t for r in RELICS.values()) for t in TIERS})
