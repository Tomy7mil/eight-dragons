"""Data of the scrolls, runes, codices, gems, sorcery table and greater spells. Used by data.py."""
ID = 'dragon_grimoires'; IAF = 'iceandfire:'
CODICES = {  # cover colour, name, Spanish name
    'leather': (0x96502E, 'Leather Codex', 'Códice de cuero'), 'gilded': (0x285C98, 'Gilded Codex', 'Códice dorado'), 'dragonbone': (0x583888, 'Dragonbone Codex', 'Códice de hueso de dragón'),
    'dragonsteel': (0x384048, 'Dragonsteel Codex', 'Códice de acero de dragón'), 'celestial': (0x1C3078, 'Celestial Codex', 'Códice celestial'), 'eternal': (0x781428, 'Eternal Codex', 'Códice eterno')}
GREATER = {  # en, es, en desc, es desc
 'fire_wheel': ('Fire Wheel', 'Rueda de fuego', 'A burning wheel rolls over everybody in its way.', 'Una rueda ardiente rueda por encima de todo lo que pilla.'),
 'flame_pillars': ('Flame Pillars', 'Pilares de llamas', 'Columns of fire burst out under your enemies.', 'Columnas de fuego salen del suelo bajo tus enemigos.'),
 'magma_armor': ('Magma Armor', 'Armadura de magma', 'Protects you, and burns whoever hits you or comes near.', 'Te protege y quema a quien te pega o se te acerca.'),
 'solar_beam': ('Solar Beam', 'Rayo solar', 'Hold to fire a ray of sunlight that goes through everybody.', 'Mantén pulsado para lanzar un rayo de sol que atraviesa a todos.'),
 'glacial_spear': ('Glacial Spear', 'Lanza glacial', 'A huge spear of ice that pierces and then breaks.', 'Una lanza de hielo enorme que atraviesa y al final revienta.'),
 'frost_nova': ('Frost Nova', 'Nova de escarcha', 'Rings of ice spikes burst around you.', 'Anillos de púas de hielo salen a tu alrededor.'),
 'winter_mantle': ('Winter Mantle', 'Manto de invierno', 'Protects you, and freezes whoever hits you or comes near.', 'Te protege y congela a quien te pega o se te acerca.'),
 'absolute_zero': ('Absolute Zero', 'Cero absoluto', 'Freezes everything around you, and then breaks it.', 'Congela todo lo que te rodea y después lo rompe en pedazos.'),
 'thunder_clap': ('Thunder Clap', 'Palmada del trueno', 'A clap that stuns and throws back those in front of you.', 'Una palmada que aturde y lanza hacia atrás a los que tienes delante.'),
 'storm_cloud': ('Storm Cloud', 'Nube de tormenta', 'A cloud that follows your enemies and strikes them.', 'Una nube que persigue a tus enemigos y les lanza rayos.'),
 'static_field': ('Static Field', 'Campo estático', 'Makes you faster and shocks whoever comes near.', 'Te hace más rápido y electrocuta a quien se te acerca.'),
 'ion_beam': ('Ion Beam', 'Rayo de iones', 'All the power of a storm in a single ray.', 'Toda la fuerza de una tormenta en un solo rayo.'),
 'healing_rain': ('Healing Rain', 'Lluvia sanadora', 'A cloud follows you and its rain heals you and your friends.', 'Una nube te sigue y su lluvia os cura a ti y a tus amigos.'),
 'geyser': ('Geysers', 'Géiseres', 'Jets of water throw your enemies into the air.', 'Chorros de agua lanzan a tus enemigos por los aires.'),
 'mist_form': ('Mist Form', 'Forma de niebla', 'You turn into mist: fast, invisible and hard to hurt.', 'Te conviertes en niebla: rápido, invisible y difícil de herir.'),
 'abyssal_tentacles': ('Abyssal Tentacles', 'Tentáculos del abismo', 'Tentacles come out of a dark pool and pound your enemies.', 'De un charco oscuro salen tentáculos que aporrean a tus enemigos.'),
 'healing_sap': ('Healing Sap', 'Savia curativa', 'Heals the friend you look at, or yourself, and cures poison.', 'Cura al amigo al que miras, o a ti, y quita el veneno.'),
 'spore_cloud': ('Spore Cloud', 'Nube de esporas', 'Mushrooms that poison whoever walks among them.', 'Setas que envenenan a quien pase entre ellas.'),
 'thorn_armor': ('Thorn Armor', 'Armadura de espinas', 'Protects you and gives back part of every blow.', 'Te protege y devuelve parte de cada golpe.'),
 'petal_dance': ('Petal Dance', 'Danza de pétalos', 'Sharp petals turn around you, cut and give you a little life.', 'Pétalos afilados giran a tu alrededor, cortan y te dan un poco de vida.'),
 'seismic_rift': ('Seismic Rift', 'Grieta sísmica', 'Opens the ground in a line in front of you.', 'Abre el suelo en línea recta delante de ti.'),
 'crystal_rain': ('Crystal Rain', 'Lluvia de cristales', 'Huge crystals fall from the sky.', 'Cristales enormes caen del cielo.'),
 'sandstorm': ('Sandstorm', 'Tormenta de arena', 'A storm around you that blinds and wears your enemies out.', 'Una tormenta a tu alrededor que ciega y desgasta a tus enemigos.'),
 'diamond_skin': ('Diamond Skin', 'Piel de diamante', 'Almost nothing can hurt you, but you walk slowly.', 'Casi nada te hace daño, pero caminas más lento.'),
 'air_slash': ('Air Slash', 'Tajo de aire', 'A very fast blade of wind that costs little.', 'Una cuchilla de viento muy rápida que gasta poco.'),
 'gale': ('Gale', 'Vendaval', 'Blows your enemies, and their arrows, far away.', 'Manda muy lejos a tus enemigos y sus flechas.'),
 'tornado': ('Tornado', 'Tornado', 'A tornado moves forward and carries everybody with it.', 'Un tornado avanza y se lleva a todos por delante.'),
 'storm_wings': ('Storm Wings', 'Alas de tormenta', 'You can fly for a while.', 'Puedes volar durante un rato.'),
 'arcane_bolts': ('Arcane Bolts', 'Proyectiles arcanos', 'Five stars that look for your enemies.', 'Cinco estrellas que buscan a tus enemigos.'),
 'blink': ('Blink', 'Parpadeo', 'Takes you where you look.', 'Te lleva adonde miras.'),
 'healing_light': ('Healing Light', 'Luz sanadora', 'Heals you and your friends and removes bad effects.', 'Os cura a ti y a tus amigos y quita los efectos malos.'),
 'spectral_swords': ('Spectral Swords', 'Espadas espectrales', 'Seven swords turn around you and fly at your enemies.', 'Siete espadas giran a tu alrededor y se lanzan contra tus enemigos.'),
 'arcane_shield': ('Arcane Shield', 'Escudo arcano', 'A sphere that takes blows for you and turns arrows aside.', 'Una esfera que aguanta golpes por ti y desvía las flechas.'),
 'time_slip': ('Time Slip', 'Grieta temporal', 'Time slows down for your enemies and speeds up for you.', 'El tiempo va lento para tus enemigos y rápido para ti.'),
 'black_hole': ('Black Hole', 'Agujero negro', 'Swallows everybody around, and then explodes.', 'Se traga todo lo que hay alrededor y después explota.'),
 'dragon_spirit': ('Dragon Spirit', 'Espíritu de dragón', 'The ghost of a dragon flies through your enemies.', 'El fantasma de un dragón atraviesa volando a tus enemigos.')}
RUNES = {
 'twin': ('Twins', 'Gemelos', 'the spell comes out twice', 'el hechizo sale dos veces'), 'triple': ('Triplets', 'Trillizos', 'the spell comes out three times', 'el hechizo sale tres veces'),
 'mighty': ('Might', 'Fuerza', '35% stronger', 'un 35 % más fuerte'), 'lasting': ('Persistence', 'Persistencia', 'lasts 60% longer', 'dura un 60 % más'), 'vast': ('Breadth', 'Amplitud', '40% bigger', 'un 40 % más grande'),
 'swift': ('Swiftness', 'Rapidez', 'cast in half the time', 'se lanza en la mitad de tiempo'), 'thrifty': ('Thrift', 'Ahorro', 'costs 40% less mana', 'gasta un 40 % menos de maná'), 'ready': ('Readiness', 'Presteza', 'ready again 45% sooner', 'se recarga un 45 % antes'),
 'echo': ('Echo', 'Eco', 'repeats itself, weaker, a moment later', 'se repite, más flojo, un momento después'), 'vampiric': ('Blood', 'Sangre', 'gives you 12% of its damage as life', 'te da como vida el 12 % del daño')}
V, C, E = 'minecraft:chests/', 'iceandfire:chest/', 'minecraft:entities/'; IE = 'iceandfire:entities/'; TOMBS = lambda much: {C + 'mausoleum_' + e: much for e in 'chest fire lightning water plant earth wind arcane'.split()}
LOOT = {  # (tier, element): {table: chance}; above 1, several
 (0, None): {**{V + k: v for k, v in {'simple_dungeon': .7, 'abandoned_mineshaft': .45, 'desert_pyramid': .45, 'pillager_outpost': .5, 'shipwreck_supply': .35, 'ruined_portal': .5, 'igloo_chest': .7, 'stronghold_corridor': .6, 'stronghold_crossing': .6, 'stronghold_library': 1.6, 'underwater_ruin_small': .3,
      'village/village_temple': .45, 'village/village_cartographer': .4, 'abandoned_camp_common_chest': .4, 'trial_chambers/supply': .25, 'trial_chambers/corridor': .35, 'spawn_bonus_chest': 1}.items()}, C + 'village_scribe': 1.4, C + 'graveyard': .8, E + 'witch': .12, E + 'enderman': .01, IE + 'dread_thrall': .03, IE + 'dread_ghoul': .04},
 (1, None): {**{V + k: v for k, v in {'simple_dungeon': .25, 'desert_pyramid': .3, 'jungle_temple': .5, 'shipwreck_treasure': .4, 'buried_treasure': .5, 'underwater_ruin_big': .4, 'stronghold_library': .8, 'woodland_mansion': .6, 'bastion_other': .3, 'nether_bridge': .35, 'abandoned_camp_secret_chest': .6, 'trial_chambers/reward': .5, 'trial_chambers/intersection': .3}.items()},
      C + 'village_scribe': .35, C + 'graveyard': .3, **TOMBS(.7), C + 'cyclops_cave': .5, E + 'evoker': .4, E + 'illusioner': .5, E + 'elder_guardian': .5, IE + 'dread_knight': .12, IE + 'ghost': .1, IE + 'cyclops': .5},
 (2, None): {**{V + k: v for k, v in {'woodland_mansion': .25, 'ancient_city': .5, 'end_city_treasure': .45, 'bastion_treasure': .6, 'trial_chambers/reward_ominous': .5, 'stronghold_library': .15}.items()}, **TOMBS(.3), C + 'hydra_cave': .7, E + 'warden': 1, IE + 'dread_lich': .8, IE + 'gorgon': 1, IE + 'hydra': 1},
 (3, None): {**{V + k: v for k, v in {'ancient_city': .08, 'end_city_treasure': .1, 'trial_chambers/reward_ominous': .08}.items()}, C + 'hydra_cave': .15, E + 'warden': .5, E + 'ender_dragon': 2, E + 'wither': 1, IE + 'gorgon': .2, IE + 'hydra': .25},
 (1, 'arcane'): {V + 'end_city_treasure': .4, V + 'ancient_city': .35, V + 'stronghold_library': .4}, (1, 'fire'): {V + 'nether_bridge': .25, V + 'bastion_other': .25, E + 'blaze': .015}, (1, 'plant'): {IE + 'pixie': .12, V + 'jungle_temple': .3}, (1, 'water'): {IE + 'siren': .3, V + 'underwater_ruin_big': .25, V + 'buried_treasure': .3},
 (2, 'water'): {IE + 'sea_serpent': .8}, (1, 'lightning'): {IE + 'amphithere': .15}, (1, 'wind'): {IE + 'stymphalian_bird': .12, E + 'breeze': .15}, (1, 'earth'): {IE + 'troll_mountain': .12}, (1, 'ice'): {IE + 'troll_frost': .12, V + 'ancient_city_ice_box': .5, V + 'igloo_chest': .3}}
ELEMENTS = ['fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind']
for e in ELEMENTS:
    LOOT.setdefault((1, e), {}).update({f'{C}{e}_dragon_roost': .6, f'{C}{e}_dragon_male_cave': .8}); LOOT.setdefault((2, e), {}).update({f'{C}{e}_dragon_male_cave': .3, f'{C}{e}_dragon_female_cave': .8, f'{C}{e}_dragon_roost': .12}); LOOT[(3, e)] = {f'{C}{e}_dragon_female_cave': .2}
TIERS = ['common', 'rare', 'epic', 'legendary']


# those of an element are made at one go, in the shapes of the game: what they are of, and wool where the body bends
SUIT = dict(hat=['MMM', 'J J'], robe=['J J', 'MMM', 'MMM'], leggings=['MMM', 'J J', 'M M'], boots=['J J', 'M M'])


def write(w, shaped, grimoire, wand, t, A, D, R, SCALES, EXTRA, blood, heart, tag):
    tx = lambda n: f'{ID}:item/{n}'; model = lambda n, **k: {'type': 'minecraft:model', 'model': tx(n), **k}; schools = [*ELEMENTS, 'arcane']
    flat = lambda n: w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': tx(n)}})
    # ---- models
    for n in [f'scroll_{i}' for i in range(4)] + [f'seal_{s}' for s in schools] + ['blank_scroll', 'arcane_ink'] + [f'{s}_gem' for s in schools]: flat(n)
    for n in ['blank_scroll', 'arcane_ink'] + [f'{s}_gem' for s in schools]: w(A / f'items/{n}.json', {'model': model(n)})
    select = lambda tier, cases, fallback: {'type': 'minecraft:select', 'property': f'{ID}:scroll', 'tier': tier, 'cases': [{'when': k, 'model': model(m)} for k, m in cases], 'fallback': fallback}
    w(A / 'items/spell_scroll.json', {'model': {'type': 'minecraft:composite', 'models': [select(True, [(str(i), f'scroll_{i}') for i in range(4)], model('blank_scroll')), select(False, [(s, f'seal_{s}') for s in schools], {'type': 'minecraft:empty'})]}})
    for c, (colour, a, b) in CODICES.items():
        w(A / f'models/item/{c}_codex.json', {'parent': f'{ID}:item/book', 'textures': {'layer0': tx(f'{c}_codex_cover'), 'layer1': tx(f'{c}_codex_trim'), 'layer2': tx(f'{c}_codex_gem')}})
        w(A / f'items/{c}_codex.json', {'model': model(f'{c}_codex', tints=[{'type': 'minecraft:dye', 'default': colour - 0x1000000}, {'type': 'minecraft:constant', 'value': -1}, {'type': f'{ID}:gem'}])})
        t(f'item.{ID}.{c}_codex', a, b)
    # ---- the block: carved legs, a slab with its cloth, candles, ink with a quill, crystals and a pile of books
    wood, side, top, cloth, parts = '#wood', '#side', '#top', '#cloth', '#parts'
    patch = lambda k: [k % 4 * 4 + .25, k // 4 * 4 + .25, k % 4 * 4 + 3.75, k // 4 * 4 + 3.75]
    def cube(a, b, tex, uv=None, faces='north south east west up down', light=0, rot=None):
        c = {'from': a, 'to': b, 'faces': {f: {'texture': tex, **({'uv': uv} if uv else {})} for f in faces.split()}}
        if light: c['light_emission'] = light
        if rot: c['rotation'] = {'origin': rot[0], 'axis': rot[1], 'angle': rot[2]}
        return c
    bit = lambda a, b, k, **kw: cube(a, b, parts, patch(k), **kw)
    slab = cube([0, 10, 0], [16, 13, 16], wood, faces='north south east west down'); slab['faces']['up'] = {'texture': top}
    column = cube([4, 3, 4], [12, 10, 12], side, [0, 0, 16, 16], 'north south east west')
    el = [cube([1, 0, 1], [15, 2, 15], wood), cube([2.5, 2, 2.5], [13.5, 3, 13.5], wood), column, slab]
    for x in (1, 12.5):
        for z in (1, 12.5): el += [cube([x, 2, z], [x + 2.5, 10, z + 2.5], wood), bit([x - .3, 2, z - .3], [x + 2.8, 3, z + 2.8], 2), bit([x - .3, 9, z - .3], [x + 2.8, 10, z + 2.8], 2)]
    for f, a, b in (('north', [0, 3, -.15], [16, 13, -.1]), ('south', [0, 3, 16.1], [16, 13, 16.15]), ('west', [-.15, 3, 0], [-.1, 13, 16]), ('east', [16.1, 3, 0], [16.15, 13, 16])):
        c = cube(a, b, cloth, [0, 0, 16, 13], f); back = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}[f]; c['faces'][back] = {'texture': cloth, 'uv': [16, 0, 0, 13]}; el.append(c)
    for x, z, h in ((1.2, 12.6, 3.2), (3.2, 13.4, 1.8), (12.8, 12.8, 2.6)):      # candles on golden dishes, with their flames
        el += [bit([x - .3, 13, z - .3], [x + 1.7, 13.3, z + 1.7], 2), bit([x, 13.3, z], [x + 1.4, 13.3 + h, z + 1.4], 0), bit([x + .45, 13.4 + h, z + .45], [x + .95, 14.6 + h, z + .95], 1, light=15)]
    el += [bit([12.6, 13, 1.6], [14.6, 14.6, 3.6], 4), bit([12.9, 14.6, 1.9], [14.3, 14.7, 3.3], 5), bit([13.4, 14.4, 2.4], [13.7, 18, 2.7], 6, rot=([13.5, 14.4, 2.5], 'z', -22.5)), bit([13.3, 15.6, 2.45], [14.4, 18.4, 2.6], 6, rot=([13.5, 14.4, 2.5], 'z', -22.5))]
    el += [bit([1.4, 13, 1.4], [3, 16, 3], 3, light=9, rot=([2.2, 13, 2.2], 'z', 22.5)), bit([2.4, 13, 2], [3.8, 15.2, 3.4], 3, light=9, rot=([3, 13, 2.7], 'z', -22.5)), bit([1.6, 13, 2.9], [2.8, 14.6, 4.1], 3, light=9, rot=([2.2, 13, 3.5], 'x', 22.5))]
    el += [bit([13, 13, 5.4], [15.4, 14, 9], 12), bit([13.2, 14, 5.8], [15.5, 14.9, 9.1], 13), bit([12.9, 14.9, 5.6], [15.1, 15.7, 9], 8)]
    w(A / 'models/block/sorcery_table.json', {'parent': 'minecraft:block/block', 'textures': {'particle': f'{ID}:block/sorcery_table_wood', **{k: f'{ID}:block/sorcery_table_{k}' for k in ('wood', 'side', 'top', 'cloth', 'parts')}}, 'elements': el,
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, -.6, 0], 'scale': [.6, .6, .6]}}})
    w(A / 'blockstates/sorcery_table.json', {'variants': {f'facing={f}': {'model': f'{ID}:block/sorcery_table', **({'y': y} if y else {})} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    w(A / 'items/sorcery_table.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:block/sorcery_table'}})
    w(D / 'loot_table/blocks/sorcery_table.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:sorcery_table'}], 'condition': {'type': 'minecraft:survives_explosion'}}]})
    w(R / 'data/minecraft/tags/block/mineable/pickaxe.json', {'values': [f'{ID}:sorcery_table']})
    # ---- recipes
    def make(name, kind, body, count=1, file=None): w(D / f'recipe/{file or name}.json', {'type': kind, 'category': 'misc', **body, 'result': {'id': f'{ID}:{name}', **({'count': count} if count > 1 else {})}})
    grid = lambda name, pattern, count=1, kind='minecraft:crafting_shaped', **key: make(name, kind, {'pattern': pattern, 'key': key}, count)
    AM, INK, BLANK, UP = 'minecraft:amethyst_shard', f'{ID}:arcane_ink', f'{ID}:blank_scroll', f'{ID}:codex_upgrade'
    grid('blank_scroll', ['PPP', ' S '], 3, P='minecraft:paper', S='minecraft:string')
    make('arcane_ink', 'minecraft:crafting_shapeless', {'ingredients': ['minecraft:glass_bottle', ['minecraft:ink_sac', 'minecraft:glow_ink_sac'], AM]}, 4)
    grid('sorcery_table', [' B ', 'AOA', 'OOO'], A=AM, B='minecraft:book', O='minecraft:obsidian')    # like the enchanting table, with amethyst
    for s in ELEMENTS: grid(f'{s}_gem', [' A ', 'ABA', ' A '], A=AM, B=blood(s))
    grid('arcane_gem', [' A ', 'ABA', ' A '], A=AM, B='minecraft:ender_pearl')
    w(D / 'tags/item/dragonsteel_ingots.json', {'values': [{'id': f'{IAF}dragonsteel_{e}_ingot', 'required': False} for e in schools]})
    # every codex: the book before it, ink above and below, and round it what it is made of. The two last ones ask for a treasure instead of the ink below
    def codex(name, made_of, before, treasure=None): grid(f'{name}_codex', ['MIM', 'MBM', 'MTM' if treasure else 'MIM'], 1, UP if before.endswith('_codex') else 'minecraft:crafting_shaped', M=made_of, I=INK, B=before, **({'T': treasure} if treasure else {}))
    codex('leather', 'minecraft:leather', 'minecraft:book'); codex('gilded', 'minecraft:gold_ingot', f'{ID}:leather_codex'); codex('dragonbone', f'{IAF}dragonbone', f'{ID}:gilded_codex'); codex('dragonsteel', f'#{ID}:dragonsteel_ingots', f'{ID}:dragonbone_codex')
    codex('celestial', 'minecraft:echo_shard', f'{ID}:dragonsteel_codex', 'minecraft:nether_star'); codex('eternal', 'minecraft:netherite_ingot', f'{ID}:celestial_codex', f'{ID}:draconic_grimoire')
    # the arcane set does not need dragons, but the End and the Deep Dark. It is made like those of the elements
    G = f'{ID}:arcane_gem'; EC = 'minecraft:echo_shard'
    grimoire('arcane_grimoire', G, EC, f'{ID}:novice_grimoire'); wand('arcane_wand', G, f'{ID}:apprentice_wand', EC)
    for p in ('hat', 'robe', 'leggings', 'boots'): shaped(f'arcane_{p}', SUIT[p], M='minecraft:popped_chorus_fruit', J=G)
    # whoever has beaten the dragon of the End can also make them out of what it leaves, like those of any other element
    DRAGON = {'_when': {'type': 'neoforge:mod_loaded', 'modid': 'dragon_elements'}}; S, B, H = (f'#{ID}:arcane_dragon_{k}' for k in ('scales', 'blood', 'heart'))
    w(D / 'tags/item/arcane_dragon_scales.json', {'values': [{'id': f'{IAF}dragonscales_{c}', 'required': False} for c in ('midnight', 'starlight', 'astral', 'nebula')]})
    for k in ('blood', 'heart'): w(D / f'tags/item/arcane_dragon_{k}.json', {'values': [{'id': f'{IAF}arcane_dragon_{k}', 'required': False}]})
    grimoire('arcane_grimoire', H, S, f'{ID}:novice_grimoire', _file='arcane_grimoire_dragon', **DRAGON)
    for p in ('hat', 'robe', 'leggings', 'boots'): shaped(f'arcane_{p}', SUIT[p], _file=f'arcane_{p}_dragon', M=S, J='#minecraft:wool', **DRAGON)
    w(D / 'recipe/arcane_gem_dragon.json', {'neoforge:conditions': [DRAGON['_when']], 'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' A ', 'ABA', ' A '], 'key': {'A': AM, 'B': B}, 'result': {'id': G, 'count': 2}})
    w(D / 'tags/item/repairs_arcane_robes.json', {'values': [G, S]})
    for s in schools: w(D / f'tags/item/focus/{s}.json', {'values': [f'{ID}:{s}_gem']})
    for k, v in {'damage_type': [f'{ID}:arcane_magic'], 'item': [f'{ID}:arcane_wand', f'{ID}:arcane_grimoire']}.items(): w(R / f'data/iceandfire/tags/{k}/element/arcane.json', {'values': v})  # the school of the arcane dragons
    # ---- where scrolls are found
    entry = lambda i, s=None: {'type': 'minecraft:item', 'name': f'{ID}:spell_scroll', 'modifier': {'type': f'{ID}:random_scroll', 'tier': i, **({'school': s} if s else {})}}
    for i, n in enumerate(TIERS):
        w(D / f'loot_table/scrolls/{n}.json', {'pools': [{'rolls': 1, 'entries': [entry(i)]}]})
        for s in schools: w(D / f'loot_table/scrolls/{s}/{n}.json', {'pools': [{'rolls': 1, 'entries': [entry(i, s)]}]})
    for (i, s), tables in LOOT.items(): w(D / f'loot_modifiers/scrolls_{TIERS[i]}{"_" + s if s else ""}.json', {'type': f'{ID}:add_scrolls', 'tier': i, **({'school': s} if s else {}), 'tables': tables})
    # ---- texts
    for k, (a, b, c, d) in RUNES.items(): t(f'rune.{ID}.{k}', a, b); t(f'rune.{ID}.{k}.desc', c, d)
    names = {'fire': ('Fire', 'de fuego'), 'ice': ('Ice', 'de hielo'), 'lightning': ('Lightning', 'de rayo'), 'water': ('Water', 'de agua'), 'plant': ('Plant', 'de planta'), 'earth': ('Earth', 'de tierra'), 'wind': ('Wind', 'de viento'), 'arcane': ('Arcane', 'arcana')}
    for s, (a, b) in names.items(): t(f'item.{ID}.{s}_gem', f'{a} Gem', f'Gema {b}'); t(f'tag.item.{ID}.focus.{s}', f'{a} Gems', f'Gemas {b}s' if s == 'arcane' else f'Gemas {b}')
    t(f'school.{ID}.arcane', 'Arcane', 'Arcano'); t(f'item.{ID}.arcane_wand', 'Arcane Wand', 'Varita arcana'); t(f'attribute.{ID}.arcane_power', 'Arcane Spell Power', 'Poder de hechizos arcanos'); t(f'tag.item.{ID}.repairs_arcane_robes', 'Repairs Arcane Robes', 'Repara túnicas arcanas')
    for p, b in {'hat': 'Sombrero de mago arcano', 'robe': 'Túnica de mago arcano', 'leggings': 'Pantalones de mago arcano', 'boots': 'Botas de mago arcano'}.items(): t(f'item.{ID}.arcane_{p}', 'Arcane Mage ' + {'hat': 'Hat', 'robe': 'Robe', 'leggings': 'Trousers', 'boots': 'Boots'}[p], b)
    t(f'item.{ID}.spell_scroll', 'Spell Scroll', 'Pergamino'); t(f'item.{ID}.spell_scroll.named', 'Scroll: %s', 'Pergamino: %s'); t(f'item.{ID}.blank_scroll', 'Blank Scroll', 'Pergamino en blanco'); t(f'item.{ID}.arcane_ink', 'Arcane Ink', 'Tinta arcana')
    t(f'block.{ID}.sorcery_table', 'Sorcery Table', 'Mesa de hechicería'); t(f'tag.item.{ID}.dragonsteel_ingots', 'Dragonsteel Ingots', 'Lingotes de acero de dragón')
    for i, (a, b) in enumerate((('Common scroll · %s', 'Pergamino común · %s'), ('Rare scroll · %s', 'Pergamino raro · %s'), ('Epic scroll · %s', 'Pergamino épico · %s'), ('Legendary scroll · %s', 'Pergamino legendario · %s'))): t(f'tooltip.{ID}.scroll_tier.{i}', a, b)
    for k, a, b in (('scroll_hint', 'Write it into a grimoire at a sorcery table. Sneak + right click: cast it once and lose it', 'Escríbelo en un grimorio en una mesa de hechicería. Agachado + clic derecho: lo lanzas una vez y se gasta'),
                    ('numbers', '%s mana · %s s · %s%% power', '%s de maná · %s s · %s %% de fuerza'), ('pages', 'Pages written: %s/%s', 'Páginas escritas: %s/%s'), ('gems', 'Gems:', 'Gemas:'), ('regen', '+%s mana per second', '+%s de maná por segundo'), ('all_power', '+%s%% damage of every spell', '+%s %% de daño en todos los hechizos'), ('more_spells', '... and %s more', '... y %s más')): t(f'tooltip.{ID}.{k}', a, b)
    for k, a, b in (('write', 'Write', 'Grabar'), ('fuse', 'Fuse', 'Fusionar'), ('tear', 'Tear out', 'Arrancar'), ('copy', 'Copy', 'Copiar'), ('price', 'Ink: %s · Levels: %s', 'Tinta: %s · Niveles: %s'),
                    ('write.desc', 'Writes the scroll into the grimoire. With a gem or a dye instead of a scroll, sets the gem in the cover or dyes a codex', 'Graba el pergamino en el grimorio. Si pones una gema o un tinte en vez del pergamino, engasta la gema en la tapa o tiñe el códice'),
                    ('fuse.desc', 'Joins two scrolls of the same spell: two of the same level make one of the next, and the runes of both are kept', 'Une dos pergaminos del mismo hechizo: dos del mismo nivel dan uno del nivel siguiente, y se quedan las runas de los dos'),
                    ('tear.desc', 'Takes the chosen page out of the grimoire and turns it into a scroll again', 'Saca del grimorio la página elegida y la vuelve a convertir en pergamino'),
                    ('copy.desc', 'Copies the chosen spell on a blank scroll, without levels or runes', 'Copia el hechizo elegido en un pergamino en blanco, sin niveles ni runas'),
                    ('empty', 'Put a grimoire in the first slot', 'Pon un grimorio en el primer hueco'), ('empty2', 'and a scroll below to write it', 'y debajo un pergamino para grabarlo'), ('free', 'Empty page', 'Página libre'), ('printed', 'Came with the book', 'Venía con el libro')): t(f'gui.{ID}.{k}', a, b)
    for k, a, b in (('scroll', 'Write it into a grimoire at a sorcery table to always have the spell, or sneak and right click to cast it once.', 'Grábalo en un grimorio en una mesa de hechicería para tener siempre el hechizo, o agáchate y haz clic derecho para lanzarlo una sola vez.'),
                    ('scroll.found', 'Scrolls are found in chests all over the world: wizard towers, dungeons, temples, strongholds, ancient cities, the End... Dragon lairs hide those of their own element, and strong monsters carry them too.', 'Los pergaminos se encuentran en cofres de todo el mundo: torres de hechicero, mazmorras, templos, fortalezas, ciudades antiguas, el End... Las guaridas de dragón esconden los de su elemento, y los monstruos fuertes también los llevan.'),
                    ('scroll.runes', 'Rarer scrolls have a higher level and runes: twins, triplets, might, persistence, breadth, swiftness, thrift, readiness, echo or blood. Fuse two of the same spell to raise the level and join their runes.', 'Los más raros tienen más nivel y runas: gemelos, trillizos, fuerza, persistencia, amplitud, rapidez, ahorro, presteza, eco o sangre. Fusiona dos del mismo hechizo para subir de nivel y juntar sus runas.'),
                    ('table', 'Here you write scrolls into grimoires, fuse two scrolls, tear out or copy pages, set gems in the cover and dye codices. It costs arcane ink and levels. You also find one at the top of every wizard tower.', 'Aquí grabas pergaminos en los grimorios, fusionas dos pergaminos, arrancas o copias páginas, engastas gemas en la tapa y tiñes los códices. Cuesta tinta arcana y niveles. También hay una en lo alto de cada torre de hechicero.'),
                    ('blank', 'At a sorcery table, copies on it a spell that you have in a grimoire.', 'En una mesa de hechicería, copia en él un hechizo que tengas en un grimorio.'), ('ink', 'Everything you do at a sorcery table costs arcane ink, and no codex is made without it. Ink, a shard of amethyst and a bottle to keep it in.', 'Todo lo que haces en una mesa de hechicería gasta tinta arcana, y sin ella no se hace ningún códice. Tinta, un fragmento de amatista y un frasco para guardarla.'),
                    ('gem', 'Set it in the cover of a grimoire at a sorcery table: 12% more damage with the spells of its element. The better the codex, the more gems fit.', 'Engástala en la tapa de un grimorio en una mesa de hechicería: 12 % más de daño con los hechizos de su elemento. Cuanto mejor es el códice, más gemas caben.'),
                    ('codex', 'A grimoire with empty pages for the spells that you choose. Making a better one out of it keeps its pages, its gems and its colour. All are made alike: the codex before it with ink above and below, and round it what it is made of; the last two ask for a treasure instead of the ink below.', 'Un grimorio con páginas en blanco para los hechizos que tú elijas. Al mejorarlo conserva sus páginas, sus gemas y su color. Todos se hacen igual: el códice anterior con tinta encima y debajo y, alrededor, aquello de lo que está hecho; los dos últimos piden un tesoro en vez de la tinta de abajo.')): t(f'jei.{ID}.{k}', a, b)
