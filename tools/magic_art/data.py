#!/usr/bin/env python3
"""Writes the JSON files of the grimoires mod: models, recipes, tags and translations."""
import json, sys
from arcana_data import CODICES, GREATER, SUIT, write
from pathlib import Path
R = Path(__file__).resolve().parents[2] / 'grimoires/src/main/resources'; ID = 'dragon_grimoires'
A, D = R / 'assets' / ID, R / 'data' / ID
def w(p, o): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(o, indent=2, ensure_ascii=False) + '\n')

SETS = ['apprentice', 'fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind', 'arcane']; BOOKS = ['novice', 'fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind', 'arcane', 'draconic']; PIECES = ['hat', 'robe', 'leggings', 'boots']
wands = [f'{s}_wand' for s in SETS]; books = [f'{b}_grimoire' for b in BOOKS]; robes = [f'{s}_{p}' for s in SETS for p in PIECES]
for i in wands + books + robes:
    w(A / f'items/{i}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{i}'}})
    w(A / f'models/item/{i}.json', {'parent': f'{ID}:item/wand' if i in wands else f'{ID}:item/book' if i in books else 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/{i}'}})
# 32x32 art: half the depth so it is as thin as the weapons
w(A / 'models/item/wand.json', {'parent': 'minecraft:item/handheld', 'display': {
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4.2, 0.9], 'scale': [0.92, 0.92, 0.46]}, 'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4.2, 0.9], 'scale': [0.92, 0.92, 0.46]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.54, 0.54, 0.3]}, 'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.54, 0.54, 0.3]}}})
w(A / 'models/item/book.json', {'parent': 'minecraft:item/generated', 'display': {
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.6, 0.6, 0.9]}, 'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.6, 0.6, 0.9]},
    'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.75]}}})
for s in SETS: w(A / f'equipment/{s}_robes.json', {'layers': {k: [{'texture': f'{ID}:{s}_robes'}] for k in ('humanoid', 'humanoid_leggings')}})

IAF = 'iceandfire:'
blood = lambda e: f'#{ID}:{e}_dragon_blood' if e in EXTRA else f'{IAF}{e}_dragon_blood'
SCALES = {'fire': ['red', 'green', 'bronze', 'gray'], 'ice': ['blue', 'white', 'sapphire', 'silver'], 'lightning': ['electric', 'amethyst', 'copper', 'black'],
          'water': ['abyssal', 'turquoise', 'coral', 'pearl'], 'plant': ['verdant', 'blossom', 'autumn', 'fungal'], 'earth': ['terracotta', 'granite', 'geode', 'malachite'], 'wind': ['cirrus', 'dusk', 'zephyr', 'tempest']}
EXTRA = ['water', 'plant', 'earth', 'wind']  # elements of the Dragon Elements mod: everything goes through tags that may be empty without it
for e, colours in SCALES.items(): w(D / f'tags/item/{e}_dragon_scales.json', {'values': [{'id': f'{IAF}dragonscales_{c}', 'required': False} if e in EXTRA else f'{IAF}dragonscales_{c}' for c in colours]})
for e in EXTRA:
    for x in ('blood', 'heart'): w(D / f'tags/item/{e}_dragon_{x}.json', {'values': [{'id': f'{IAF}{e}_dragon_{x}', 'required': False}]})
heart = lambda e: f'#{ID}:{e}_dragon_heart' if e in EXTRA else f'{IAF}{e}_dragon_heart'
def shaped(name, pattern, _file=None, _when=None, **key): w(D / f'recipe/{_file or name}.json', {**({'neoforge:conditions': [_when]} if _when else {}), 'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern, 'key': key, 'result': {'id': f'{ID}:{name}'}})
W, L = '#minecraft:wool', 'minecraft:lapis_lazuli'
# a grimoire: a book in its cover, and on top the thing that gives it power. A wand: what shines at the tip, the stick, and what it is held by
def grimoire(name, power, cover, book, **more): shaped(name, [' P ', 'CBC', ' C '], P=power, C=cover, B=book, **more)
def wand(name, tip, stick, grip): shaped(name, ['  T', ' S ', 'G  '], T=tip, S=stick, G=grip) if stick != grip else shaped(name, ['  T', ' S ', 'S  '], T=tip, S=stick)
grimoire('novice_grimoire', 'minecraft:amethyst_shard', 'minecraft:leather', 'minecraft:book')
wand('apprentice_wand', 'minecraft:amethyst_shard', 'minecraft:stick', 'minecraft:stick')
shaped('apprentice_hat', [' W ', 'WLW', 'WWW'], W=W, L=L); shaped('apprentice_robe', ['W W', 'WLW', 'WWW'], W=W, L=L); shaped('apprentice_leggings', ['WLW', 'W W', 'W W'], W=W, L=L); shaped('apprentice_boots', ['W W', 'L L'], W=W, L=L)
# the game asks these to know what can be enchanted as what
for slot, piece in (('head', 'hat'), ('chest', 'robe'), ('leg', 'leggings'), ('foot', 'boots')): w(R / f'data/minecraft/tags/item/{slot}_armor.json', {'values': [f'{ID}:{k}_{piece}' for k in ('apprentice', 'fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind', 'arcane')]})
w(D / 'tags/item/repairs_apprentice_robes.json', {'values': ['#minecraft:wool']})
for e in SCALES:
    s = f'#{ID}:{e}_dragon_scales'
    grimoire(f'{e}_grimoire', heart(e), s, f'{ID}:novice_grimoire')
    wand(f'{e}_wand', f'{ID}:{e}_gem', f'{ID}:apprentice_wand', f'{IAF}dragonbone')
    for p in PIECES: shaped(f'{e}_{p}', SUIT[p], M=s, J=W)
    w(D / f'tags/item/repairs_{e}_robes.json', {'values': [s]})
LOADED = {'type': 'neoforge:mod_loaded', 'modid': 'dragon_elements'}
# the great book is all the others and a star
def all_books(file, when, books): w(D / f'recipe/{file}.json', {'neoforge:conditions': [when], 'type': 'minecraft:crafting_shapeless', 'category': 'equipment', 'ingredients': ['minecraft:nether_star'] + [f'{ID}:{b}_grimoire' for b in books], 'result': {'id': f'{ID}:draconic_grimoire'}})
all_books('draconic_grimoire_elements', LOADED, SCALES); all_books('draconic_grimoire', {'type': 'neoforge:not', 'value': LOADED}, [e for e in SCALES if e not in EXTRA])

MAGIC = [*SCALES, 'arcane']
for e in MAGIC: w(D / f'damage_type/{e}_magic.json', {'message_id': f'{ID}.{e}', 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player', **({'effects': 'burning'} if e == 'fire' else {'effects': 'freezing'} if e == 'ice' else {})})
tag = lambda *v: {'values': [f'{ID}:{x}_magic' for x in v]}
for t, v in {'bypasses_cooldown': MAGIC, 'no_knockback': MAGIC, 'is_freezing': ['ice'], 'is_lightning': ['lightning'], 'witch_resistant_to': MAGIC}.items(): w(R / f'data/minecraft/tags/damage_type/{t}.json', tag(*v))
w(D / 'curios/slots/grimoire.json', {'order': 10, 'size': 1, 'icon': f'{ID}:slot/empty_grimoire_slot', 'validators': ['curios:tag']})
w(D / 'curios/entities/player.json', {'entities': ['minecraft:player'], 'slots': ['grimoire']})
w(R / 'data/curios/tags/item/grimoire.json', {'values': [f'{ID}:{b}' for b in books + [f'{c}_codex' for c in CODICES]]})

SP = {  # en, es, en desc, es desc
 'ember_lance': ('Ember Lance', 'Lanza de ascuas', 'A burning spear that bursts on impact.', 'Una lanza ardiente que estalla al chocar.'),
 'dragon_breath': ("Dragon's Breath", 'Aliento de dragón', 'Hold to breathe fire like a dragon.', 'Mantén pulsado para echar fuego como un dragón.'),
 'phoenix_rise': ('Phoenix Rise', 'Vuelo del fénix', 'Wings of fire launch you upwards and burn all around.', 'Unas alas de fuego te lanzan hacia arriba y queman alrededor.'),
 'falling_star': ('Falling Star', 'Estrella caída', 'Calls down a meteor where you look.', 'Hace caer un meteoro donde miras.'),
 'frost_shards': ('Frost Shards', 'Esquirlas de escarcha', 'A fan of five shards that slow.', 'Un abanico de cinco esquirlas que ralentizan.'),
 'glacier_burst': ('Glacier Burst', 'Estallido glaciar', 'Ice spikes race along the ground.', 'Púas de hielo avanzan por el suelo.'),
 'frozen_tomb': ('Frozen Tomb', 'Tumba helada', 'Locks an enemy inside ice.', 'Encierra a un enemigo en hielo.'),
 'blizzard': ('Blizzard', 'Ventisca', 'A storm of hail that freezes whoever stays inside.', 'Una tormenta de granizo que congela a quien se quede dentro.'),
 'chain_spark': ('Chain Spark', 'Chispa en cadena', 'Lightning that jumps between enemies.', 'Un rayo que salta entre enemigos.'),
 'storm_step': ('Storm Step', 'Paso de tormenta', 'Become lightning and cross your enemies.', 'Te conviertes en rayo y atraviesas a tus enemigos.'),
 'tempest_orb': ('Tempest Orb', 'Orbe de tempestad', 'A slow orb that shocks everything near it.', 'Un orbe lento que electrocuta lo que tiene cerca.'),
 'thunder_judgement': ('Thunder Judgement', 'Juicio del trueno', 'Bolts from the sky, and a huge last one.', 'Caen rayos del cielo y uno final enorme.'),
 'tide_blades': ('Tide Blades', 'Hojas de marea', 'Three blades of water that go through everybody.', 'Tres hojas de agua que atraviesan a todos.'),
 'bubble_prison': ('Bubble Prison', 'Prisión de burbuja', 'Lifts an enemy inside a bubble that bursts.', 'Eleva a un enemigo dentro de una burbuja que revienta.'),
 'tidal_wave': ('Tidal Wave', 'Maremoto', 'A great wave sweeps away all in its path.', 'Una ola enorme arrastra todo lo que pilla.'),
 'leviathan': ('Leviathan', 'Leviatán', 'A whirlpool, and the serpent that lives in it.', 'Un remolino y la serpiente marina que vive en él.'),
 'razor_leaves': ('Razor Leaves', 'Hojas cortantes', 'Three leaves that cut on the way out and on the way back.', 'Tres hojas que cortan a la ida y a la vuelta.'),
 'strangling_vines': ('Strangling Vines', 'Enredaderas', 'Vines squeeze a group of enemies and give you their life.', 'Unas enredaderas estrujan a un grupo de enemigos y te dan su vida.'),
 'life_bloom': ('Life Bloom', 'Flor de vida', 'A giant flower that heals you and your friends.', 'Una flor gigante que os cura a ti y a tus amigos.'),
 'devourer': ('The Devourer', 'La devoradora', 'A colossal carnivorous plant that eats your enemies.', 'Una planta carnívora colosal que se come a tus enemigos.'),
 'boulder_toss': ('Boulder Toss', 'Roca arrancada', 'A rock torn out of the ground that breaks into splinters.', 'Una roca arrancada del suelo que revienta en esquirlas.'),
 'stone_jaws': ('Stone Jaws', 'Fauces de piedra', 'Two rows of fangs run over the ground and close on your enemies.', 'Dos filas de colmillos corren por el suelo y se cierran sobre tus enemigos.'),
 'crystal_bulwark': ('Crystal Bulwark', 'Baluarte de cristal', 'Crystals that protect you and your friends, and then fly at your enemies.', 'Cristales que os protegen a ti y a tus amigos, y al final salen contra tus enemigos.'),
 'colossus': ('The Colossus', 'El coloso', 'A giant of rock rises out of the ground and pounds it with its fists.', 'Un gigante de roca sale del suelo y lo aporrea con los puños.'),
 'feather_storm': ('Feather Storm', 'Lluvia de plumas', 'Eight sharp feathers that bend towards your enemies.', 'Ocho plumas afiladas que se curvan hacia tus enemigos.'),
 'skyfall': ('Skyfall', 'Caída del cielo', 'A column of air lifts a group of enemies and drops them from the sky.', 'Una columna de aire sube a un grupo de enemigos y los suelta desde lo alto.'),
 'zephyr_mantle': ('Zephyr Mantle', 'Manto del céfiro', 'You and your friends run, jump and glide, and arrows turn aside.', 'Tú y tus amigos corréis, saltáis y planeáis, y las flechas se desvían.'),
 'great_roc': ('The Great Roc', 'El gran roc', 'A giant bird of wind dives on your enemies and leaves a tornado.', 'Un ave gigante de viento cae en picado sobre tus enemigos y deja un tornado.')}
SP |= GREATER
EL = {'fire': ('Fire', 'de fuego'), 'ice': ('Ice', 'de hielo'), 'lightning': ('Lightning', 'de rayo'), 'water': ('Water', 'de agua'), 'plant': ('Plant', 'de planta'), 'earth': ('Earth', 'de tierra'), 'wind': ('Wind', 'de viento'), 'arcane': ('Arcane', 'de arcano')}
en, es = {}, {}
def t(k, a, b): en[k] = a; es[k] = b
t(f'itemGroup.{ID}', 'Grimoires and Magic', 'Grimorios y magia')
for k, (a, b, c, d) in SP.items(): t(f'spell.{ID}.{k}', a, b); t(f'spell.{ID}.{k}.desc', c, d)
for e, (a, b) in EL.items():
    t(f'school.{ID}.{e}', a, b[3:].capitalize()); t(f'item.{ID}.{e}_wand', f'{a} Wand', f'Varita {b}'); t(f'item.{ID}.{e}_grimoire', f'{a} Dragon Grimoire' if e != 'arcane' else 'Arcane Grimoire', f'Grimorio del dragón {b}' if e != 'arcane' else 'Grimorio arcano')
    for p, (x, y) in {'hat': ('Mage Hat', 'Sombrero de mago'), 'robe': ('Mage Robe', 'Túnica de mago'), 'leggings': ('Mage Trousers', 'Pantalones de mago'), 'boots': ('Mage Boots', 'Botas de mago')}.items(): t(f'item.{ID}.{e}_{p}', f'{a} {x}', f'{y} {b}')
    t(f'attribute.{ID}.{e}_power', f'{a} Spell Power', f'Poder de hechizos {b}'); 
    if e != 'arcane': t(f'tag.item.{ID}.{e}_dragon_scales', f'{a} Dragon Scales', f'Escamas de dragón {b}')
    t(f'tag.item.{ID}.repairs_{e}_robes', f'Repairs {a} Robes', f'Repara túnicas {b}')
for e in EXTRA:
    for x, (a, b) in {'blood': ('Blood', 'Sangre'), 'heart': ('Heart', 'Corazón')}.items(): t(f'tag.item.{ID}.{e}_dragon_{x}', f'{EL[e][0]} Dragon {a}', f'{b} de dragón {EL[e][1]}')
    for k, v in {'damage_type': [f'{ID}:{e}_magic'], 'item': [f'{ID}:{e}_wand', f'{ID}:{e}_grimoire']}.items(): w(R / f'data/iceandfire/tags/{k}/element/{e}.json', {'values': v})
t(f'tag.item.{ID}.repairs_apprentice_robes', 'Repairs Apprentice Robes', 'Repara túnicas de aprendiz')
for p, (x, y) in {'hat': ('Hat', 'Sombrero'), 'robe': ('Robe', 'Túnica'), 'leggings': ('Trousers', 'Pantalones'), 'boots': ('Boots', 'Botas'), 'wand': ('Wand', 'Varita')}.items(): t(f'item.{ID}.apprentice_{p}', f'Apprentice {x}', f'{y} de aprendiz')
t(f'item.{ID}.novice_grimoire', 'Novice Grimoire', 'Grimorio de novicio'); t(f'item.{ID}.draconic_grimoire', 'Draconic Grimoire', 'Grimorio dracónico')
t(f'entity.{ID}.spell', 'Spell', 'Hechizo'); t(f'attribute.{ID}.max_mana', 'Max Mana', 'Maná máximo'); t(f'attribute.{ID}.mana_regen', 'Mana Regeneration', 'Regeneración de maná')
t('curios.identifier.grimoire', 'Grimoire', 'Grimorio'); t('curios.modifiers.grimoire', 'When worn as grimoire:', 'Al llevarlo como grimorio:')
t(f'key.category.{ID}.category', 'Dragon Grimoires', 'Grimorios de Dragón'); t(f'key.{ID}.wheel', 'Choose spell (hold)', 'Elegir hechizo (mantener)'); t(f'key.{ID}.cast', 'Cast spell', 'Lanzar hechizo')
t(f'tooltip.{ID}.spells', 'Spells (mana):', 'Hechizos (maná):'); t(f'tooltip.{ID}.grimoire_hint', 'Right click to wear it', 'Clic derecho para equiparlo'); t(f'tooltip.{ID}.wand_hint', 'Right click to cast, spell wheel to choose', 'Clic derecho para lanzar; elige en la rueda de hechizos'); t(f'tooltip.{ID}.cost', '%s mana', '%s de maná')
for k, a, b in (('set', 'Mage outfit of %s (%s/%s)', 'Conjunto de mago de %s (%s/%s)'), ('set.apprentice', 'Any mage outfit (%s/%s)', 'Cualquier conjunto de mago (%s/%s)'), ('set.mana', '+%s mana', '+%s de maná'),
                ('set.power', '+%s%% damage of %s spells', '+%s %% de daño en hechizos de %s'), ('set.duration', '%2$s effects last %1$s%% longer', 'Los efectos de %2$s duran un %1$s %% más'),
                ('set.sorcerer', 'Mage outfit of a sorcerer or better (%s/%s)', 'Conjunto de hechicero o mejor (%s/%s)'), ('set.archmage', 'Archmage outfit of %s (%s/%s)', 'Conjunto de archimago de %s (%s/%s)'), ('set.power_all', '+%s%% damage of all spells', '+%s %% de daño con todos los hechizos'),
                ('set.cost', '%2$s spells cost %1$s%% less', 'Los hechizos de %2$s cuestan un %1$s %% menos'),
                ('resonance', 'With the %s: +%s%% damage of %s spells', 'Con «%s»: +%s %% de daño en hechizos de %s')): t(f'tooltip.{ID}.{k}', a, b)
t(f'message.{ID}.no_grimoire', 'You are not wearing a grimoire', 'No llevas ningún grimorio equipado'); t(f'message.{ID}.no_mana', 'Not enough mana', 'No tienes suficiente maná'); t(f'message.{ID}.no_target', 'No target', 'No hay objetivo')
for e, (a, b) in {'fire': ('was reduced to ashes by %2$s', 'quedó hecho cenizas por la magia de %2$s'), 'ice': ('was frozen to death by %2$s', 'murió congelado por la magia de %2$s'), 'lightning': ('was struck down by %2$s', 'fue fulminado por la magia de %2$s'), 'water': ('was drowned by %2$s', 'murió ahogado por la magia de %2$s'), 'plant': ('was strangled by %2$s', 'murió estrangulado por las plantas de %2$s'), 'earth': ('was crushed by %2$s', 'murió aplastado por la magia de %2$s'), 'wind': ('was blown away by %2$s', 'salió volando por la magia de %2$s'), 'arcane': ('was unmade by %2$s', 'fue desintegrado por la magia de %2$s')}.items():
    for suffix in ('', '.player', '.item'): t(f'death.attack.{ID}.{e}{suffix}', '%1$s ' + (a if suffix != '' else a.split(' by ')[0]), '%1$s ' + (b if suffix != '' else b.split(' por ')[0]))
write(w, shaped, grimoire, wand, t, A, D, R, SCALES, EXTRA, blood, heart, tag)
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book; recipe_book.unlock('grimoires', {'sorcery_table': 'minecraft:amethyst_shard', 'blank_scroll': 'minecraft:paper', 'celestial_codex': f'{ID}:dragonsteel_codex', 'eternal_codex': f'{ID}:celestial_codex'})
w(A / 'lang/en_us.json', en)
for l in ('es_es', 'es_mx'): w(A / f'lang/{l}.json', es)
print(sum(1 for _ in R.rglob('*.json')), 'json files')
