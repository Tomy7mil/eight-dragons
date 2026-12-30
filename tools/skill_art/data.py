#!/usr/bin/env python3
"""Writes the texts and tags of the skill tree mod. Run from anywhere: python3 tools/skill_art/data.py"""
import json
from pathlib import Path

RES = Path(__file__).resolve().parents[2] / 'skills/src/main/resources'
ID = 'dragon_skills'
EN, ES = {}, {}


def t(key, en, es):
    assert key not in EN, key
    EN[key], ES[key] = en, es


def skill(id, name_en, name_es, en, es):
    t(f'skill.{ID}.{id}', name_en, name_es)
    t(f'skill.{ID}.{id}.desc', en, es)


g = f'gui.{ID}.'
t(g + 'title', 'Path of the Dragon', 'Senda del Dragón')
t(f'key.{ID}.open', 'Open the skill tree', 'Abrir el árbol de habilidades')
t(f'key.{ID}.dash', 'Dash (thief)', 'Dash (Ladrón)')
t(f'key.category.{ID}.category', 'Path of the Dragon', 'Senda del Dragón')
t(f'message.{ID}.counted', 'Your Path has been counted again at the new prices: level %1$s is now level %2$s. You have %3$s points to spend. Press %4$s and spend them before you go out to fight.',
  'Tu Senda se ha contado de nuevo con los precios de ahora: del nivel %1$s pasas al %2$s. Tienes %3$s puntos por repartir. Pulsa %4$s y repártelos antes de salir a pelear.')
t(f'message.{ID}.welcome', 'Everything you do takes you further along the Path of the Dragon. Press %s to see your skill tree.',
  'Todo lo que haces te hace avanzar por la Senda del Dragón. Pulsa %s para ver tu árbol de habilidades.')
t(f'message.{ID}.dragon_saved', 'Your bond has saved %s from death!', '¡Tu vínculo ha salvado a %s de la muerte!')
t(f'message.{ID}.gift', '%s has left you a gift', '%s te ha dejado un regalo')
t(f'tooltip.{ID}.forged_by', 'Forged by %s', 'Forjado por %s')
t(f'commands.{ID}.unknown', 'There is no skill or path called "%s"', 'No hay ninguna habilidad ni rama llamada «%s»')
t(f'commands.{ID}.done', '%s: level %s, %s points free, %s spent', '%s: nivel %s, %s puntos libres, %s gastados')
t(f'effect.{ID}.dragon_banquet', 'Dragon Banquet', 'Banquete dracónico')
t(g + 'level', 'Level %s', 'Nivel %s')
t(g + 'point', '%s point', '%s punto')
t(g + 'points', '%s points', '%s puntos')
t(g + 'max', 'Top level', 'Nivel máximo')
t(g + 'help', 'Drag: move · Wheel: zoom · Click: learn', 'Arrastra: mover · Rueda: zoom · Clic: aprender')
t(g + 'now', 'Now: ', 'Ahora: ')
t(g + 'next', 'Next: ', 'Siguiente: ')
t(g + 'complete', 'Mastered', 'Dominada')
t(g + 'cost_one', 'Costs %s point', 'Cuesta %s punto')
t(g + 'cost', 'Costs %s points', 'Cuesta %s puntos')
t(g + 'click', ' · Click to learn', ' · Haz clic para aprender')
t(g + 'poor', ' · You do not have enough', ' · No te alcanza')
t(g + 'needs', 'First learn %s', 'Aprende antes %s')
t(g + 'or', ' or ', ' o ')
t(g + 'needs_points', 'Needs %s points in %s (you have %s)', 'Necesita %s puntos en %s (tienes %s)')
t(g + 'how', 'Every level gives you a point to learn a skill. Any path is good, and you can walk several.',
  'Cada nivel te da un punto para aprender una habilidad. Cualquier rama vale, y puedes seguir varias.')
t(g + 'how.sources', 'Almost everything teaches: fighting, magic, trades, dealing with people, exploring, living. Hover the names on the left to see how each branch learns.',
  'Casi todo enseña: pelear, la magia, los oficios, tratar con la gente, explorar, vivir. Pasa el ratón por los nombres de la izquierda para ver cómo aprende cada rama.')
t(g + 'how.limit', 'What the ways of the outer tree give in a fight adds up, but not without end: all together, %s%% more damage and %s%% less taken at most.',
  'Lo que dan en combate los caminos de fuera se suma, pero con medida: entre todos, un %s %% más de daño y un %s %% menos de daño recibido como mucho.')
t(g + 'find', 'Search...', 'Buscar...')
t(g + 'only', 'I can learn: %s', 'Puedo aprender: %s')
t(g + 'found', 'Lit: %s · Enter: go to the next one', 'Encendidas: %s · Intro: ir a la siguiente')
t(g + 'ways', 'Its ways: %s and %s', 'Sus caminos: %s y %s')
t(g + 'open', 'Skills you can learn now: %s', 'Habilidades que puedes aprender ahora: %s')
t(g + 'bridge', 'Bridge: %s and %s', 'Puente: %s y %s')
t(g + 'beyond', 'The top of the branch', 'La cima de la rama')
t(g + 'learns', 'How it learns:', 'Cómo aprende:')
t(g + 'forget', 'Forget everything', 'Olvidar todo')
t(g + 'forget.title', 'Forget all your skills?', '¿Olvidar todas tus habilidades?')
t(g + 'forget.text', 'You get back your %s points to spend them again. It costs %s experience levels (you have %s).',
  'Recuperas tus %s puntos para repartirlos de nuevo. Cuesta %s niveles de experiencia (tienes %s).')

for id, en, es in (('mage', 'Mage', 'Mago'), ('warrior', 'Warrior', 'Guerrero'), ('smith', 'Smith', 'Herrero'), ('miner', 'Miner', 'Minero'), ('cook', 'Cook', 'Cocinero'),
                   ('tamer', 'Tamer', 'Domador'), ('archer', 'Archer', 'Arquero'), ('rogue', 'Rogue', 'Ladrón'), ('charisma', 'People', 'Trato')):
    t(f'branch.{ID}.{id}', en, es)

for id, en, es in (('mage', 'Mana, spells and the power of the elements.', 'Maná, hechizos y el poder de los elementos.'), ('warrior', 'Hitting harder and standing longer.', 'Pegar más fuerte y aguantar más.'),
                   ('smith', 'Gear, forge and dragonsteel.', 'Equipo, forja y acero de dragón.'), ('miner', 'Ores, treasure and the dark below.', 'Menas, tesoros y la oscuridad de abajo.'),
                   ('cook', 'Good food for you and for those around you.', 'Buena comida para ti y para quienes te rodean.'), ('tamer', 'Beasts, mounts and above all dragons.', 'Bestias, monturas y, sobre todo, dragones.'),
                   ('archer', 'Bows, crossbows and a good eye.', 'Arcos, ballestas y buen ojo.'), ('rogue', 'Light feet, shadows and other people\'s pockets.', 'Pies ligeros, sombras y bolsillos ajenos.'),
                   ('charisma', 'Prices, trust, friends and leading them.', 'Precios, confianza, amistades y saber mandarlas.')):
    t(g + 'branch.' + id, en, es)
# what teaches: a short name for whoever reads this, and what to do for the list
for id, en, es, hen, hes in (
        ('kill', 'Fighting', 'Combate', 'Defeat creatures (0.4 for each point of health)', 'Vence criaturas (0,4 por cada punto de vida)'),
        ('boss', 'Great prey', 'Gran presa', 'The biggest ones: dragons and bosses never get old', 'Las más grandes: dragones y jefes no cansan nunca'),
        ('hurt', 'Hard knocks', 'A golpes', 'Take a hit and live (up to 3)', 'Recibe un golpe y sigue en pie (hasta 3)'),
        ('block', 'Shield', 'Escudo', 'Stop hits with your shield (up to 4)', 'Para golpes con el escudo (hasta 4)'),
        ('seal', 'Seal', 'Sello', 'Break the seal of a dungeon floor (15 or more)', 'Rompe el sello de un piso de mazmorra (15 o más)'),
        ('cast', 'Magic', 'Magia', 'Cast spells (1 for every 10 mana)', 'Lanza hechizos (1 por cada 10 de maná)'),
        ('spell_kill', 'Magic', 'Magia', 'Finish enemies off with a spell (2 or more)', 'Remata con un hechizo (2 o más)'),
        ('enchant', 'Enchanting', 'Encantar', 'Enchant at the table (6 or more)', 'Encanta en la mesa (6 o más)'),
        ('sorcery', 'Sorcery table', 'Mesa de hechicería', 'Write, copy and join scrolls (8)', 'Graba, copia y fusiona pergaminos (8)'),
        ('brew', 'Brewing', 'Pociones', 'Brew potions (2 each)', 'Destila pociones (2 cada una)'),
        ('smelt', 'Smelting', 'Fundición', 'Take ingots out of the furnace (1.2 each)', 'Saca lingotes del horno (1,2 cada uno)'),
        ('craft', 'Smithing', 'Forja', 'Make tools, weapons and armour (more the better they are)', 'Fabrica herramientas, armas y armaduras (más cuanto mejores)'),
        ('anvil', 'Anvil', 'Yunque', 'Work at the anvil (5)', 'Trabaja en el yunque (5)'),
        ('dragonsteel', 'Dragonsteel', 'Acero de dragón', 'Forge dragonsteel (30)', 'Forja acero de dragón (30)'),
        ('altar', 'Relic altar', 'Altar de reliquias', 'Improve relics at their altar (8)', 'Mejora reliquias en su altar (8)'),
        ('mine', 'Mining', 'Minería', 'Mine ores (2.5 to 12)', 'Pica menas (de 2,5 a 12)'),
        ('dig', 'Digging', 'Excavar', 'Dig and fell trees (a little)', 'Excava y tala (un poco)'),
        ('build', 'Building', 'Construir', 'Build with blocks (a little)', 'Construye con bloques (un poco)'),
        ('treasure', 'Treasure', 'Tesoro', 'Loot the coins of dragons (1)', 'Saquea las monedas de los dragones (1)'),
        ('cook', 'Cooking', 'Cocina', 'Cook and make food (1.2 each)', 'Cocina y prepara comida (1,2 cada una)'),
        ('harvest', 'Harvest', 'Cosecha', 'Harvest ripe crops (1)', 'Recoge cultivos maduros (1)'),
        ('fish', 'Fishing', 'Pesca', 'Fish (8)', 'Pesca (8)'),
        ('honey', 'Bees', 'Abejas', 'Take honey and wax (5)', 'Recoge miel y panales (5)'),
        ('taste', 'New taste', 'Sabor nuevo', 'Eat something for the first time (3)', 'Come algo por primera vez (3)'),
        ('tame', 'Taming', 'Doma', 'Tame a creature (25)', 'Doma una criatura (25)'),
        ('breed', 'Breeding', 'Cría', 'Breed animals (8)', 'Cría animales (8)'),
        ('hatch', 'Hatching', 'Eclosión', 'See a dragon out of its egg (120)', 'Ve nacer un dragón (120)'),
        ('tend', 'Livestock', 'Ganado', 'Shear and milk (2)', 'Esquila y ordeña (2)'),
        ('ride', 'Riding', 'Monta', 'Ride and sail (1 every 60 metres)', 'Cabalga y navega (1 cada 60 metros)'),
        ('pet_kill', 'Pack', 'Manada', 'Let your creatures hunt (half as much as you)', 'Deja que cacen tus criaturas (la mitad que tú)'),
        ('far_shot', 'Long shot', 'Tiro largo', 'Finish off from more than 25 blocks (2 or more)', 'Remata a más de 25 bloques (2 o más)'),
        ('sky_shot', 'Shot in flight', 'Tiro al vuelo', 'Bring down what flies (1.5)', 'Derriba lo que vuela (1,5)'),
        ('target', 'Target', 'Diana', 'Hit a target block (1)', 'Acierta en una diana (1)'),
        ('steal', 'Theft', 'Hurto', 'Empty a pocket (3 or more)', 'Vacía un bolsillo (3 o más)'),
        ('sneak', 'From the shadows', 'Desde las sombras', 'Strike from hiding (3 or more)', 'Golpea sin que te vean (3 o más)'),
        ('stealth', 'Silent work', 'Trabajo silencioso', 'Bring somebody down from behind without being seen (6 to 14)', 'Abate a alguien por la espalda sin que te vean (de 6 a 14)'),
        ('talk', 'Conversation', 'Conversación', 'Talk with people and get to know them (2 to 4)', 'Habla con la gente y conócela mejor (de 2 a 4)'),
        ('roam', 'On the move', 'En camino', 'Run, swim, climb and glide (a little)', 'Corre, nada, trepa y planea (un poco)'),
        ('explore', 'Discovery', 'Descubrimiento', 'New lands (8), places (20) and worlds (30)', 'Tierras (8), lugares (20) y mundos nuevos (30)'),
        ('trade', 'Trading', 'Comercio', 'Buy and sell, to villagers and in the shops of the realms (2 to 12)', 'Compra y vende, a aldeanos y en las tiendas de los reinos (de 2 a 12)'),
        ('errand', 'Errand', 'Encargo', 'Be paid for an errand of a notice board (25 to 80)', 'Cobra un encargo del tablón (de 25 a 80)'),
        ('story', 'Chronicle', 'Crónica', 'Write a new page of the Chronicle (8 to 20)', 'Escribe una página nueva de la Crónica (de 8 a 20)'),
        ('sleep', 'Rest', 'Descanso', 'Sleep the night, better in an inn (8 or 14)', 'Duerme la noche, mejor en una posada (8 o 14)'),
        ('companion', 'Companions', 'Compañía', 'Let your companions fight at your side', 'Deja que tus compañeros peleen a tu lado'),
        ('befriend', 'Friendship', 'Amistad', 'Make a friend (25)', 'Haz una amistad (25)'),
        ('wed', 'Wedding', 'Boda', 'Marry (60)', 'Cásate (60)'),
        ('raise', 'Family', 'Familia', 'Raise a child (40)', 'Cría a un hijo (40)'),
        ('deed', 'Feat', 'Hazaña', 'Complete advancements (6 to 40)', 'Completa progresos (de 6 a 40)'),
        ('gesta', 'Quest', 'Gesta', 'Complete the quests of your sheet (20 to 90)', 'Completa las gestas de tu ficha (de 20 a 90)')):
    t(f'lesson.{ID}.{id}.hint', hen, hes)

# mage
skill('mana_well', 'Well of Mana', 'Pozo de maná', '+%s maximum mana', '+%s de maná máximo')
skill('mana_flow', 'Arcane Flow', 'Flujo arcano', '+%s mana per second', '+%s de maná por segundo')
skill('frugal', 'Frugal Casting', 'Conjuro frugal', 'Your spells cost %s%% less mana', 'Tus hechizos cuestan un %s %% menos de maná')
skill('ember_storm', 'Ember and Storm', 'Brasa y tormenta', '+%s%% power of fire, lightning and arcane spells', '+%s %% de poder a los hechizos de fuego, rayo y arcanos')
skill('frost_tide', 'Frost and Tide', 'Escarcha y marea', '+%s%% power of ice and water spells', '+%s %% de poder a los hechizos de hielo y agua')
skill('root_gale', 'Root and Gale', 'Raíz y vendaval', '+%s%% power of plant, earth and wind spells', '+%s %% de poder a los hechizos de planta, tierra y viento')
skill('mana_shield', 'Mana Shield', 'Escudo de maná', '%s%% of the damage you take is paid with mana (4 mana per point)', 'El %s %% del daño que recibes lo paga tu maná (4 de maná por punto)')
skill('quick_mind', 'Quick Mind', 'Mente veloz', 'Your spells are ready again %s%% sooner', 'Tus hechizos se recargan un %s %% antes')
skill('resonance', 'Deep Resonance', 'Resonancia profunda', 'With a grimoire and a wand of the same element, another +%s%% power of that element',
      'Con grimorio y varita del mismo elemento, otro +%s %% de poder de ese elemento')
skill('archmage', 'Dragon Archmage', 'Archimago dracónico', '+%s%% power of every element, and killing with a spell gives you back %s%% of your mana',
      '+%s %% de poder a todos los elementos, y matar con un hechizo te devuelve el %s %% del maná')
skill('scholar', 'Scholar', 'Erudición', '+%s%% experience from orbs', '+%s %% de experiencia de los orbes')
skill('overflow', 'Overflow', 'Rebosar', 'With more than 80%% of your mana, your spells hurt %s%% more', 'Con más del 80 %% del maná, tus hechizos hacen un %s %% más de daño')
# warrior
skill('brute', 'Brute Force', 'Fuerza bruta', '+%s%% melee damage', '+%s %% de daño cuerpo a cuerpo')
skill('tough_skin', 'Tough Skin', 'Piel curtida', '+%s armour', '+%s de armadura')
skill('vitality', 'Vitality', 'Vitalidad', 'Hearts of extra health: %s', 'Corazones de vida extra: %s')
skill('giant_arms', 'Giant Arms', 'Brazos de gigante', '+%s%% damage with two-handed weapons, axes and maces', '+%s %% de daño con armas a dos manos, hachas y mazas')
skill('iron_guard', 'Iron Guard', 'Guardia férrea', '+%s%% knockback resistance and +%s armour toughness', '+%s %% de resistencia al retroceso y +%s de dureza de armadura')
skill('lifesteal', 'Blood of Battle', 'Sangre de batalla', 'Your melee hits heal you %s%% of the damage', 'Tus golpes cuerpo a cuerpo te curan el %s %% del daño')
skill('execution', 'Execution', 'Ejecución', '+%s%% damage to enemies below 30%% health', '+%s %% de daño a enemigos con menos del 30 %% de vida')
skill('fury', 'Fury', 'Furia', 'Every kill: +%s%% damage for 8 seconds, up to 5 times over', 'Cada muerte: +%s %% de daño durante 8 segundos, acumulable 5 veces')
skill('dragon_slayer', 'Dragon Slayer', 'Matadragones', 'You deal %1$s%% more damage to dragons, and take %1$s%% less from them', 'Haces un %1$s %% más de daño a los dragones y recibes un %1$s %% menos de ellos')
skill('last_stand', 'Last Roar', 'Último rugido', 'Every %2$s minutes, a deadly blow leaves you with %1$s%% health instead and your roar throws enemies back',
      'Cada %2$s minutos, un golpe mortal te deja con un %1$s %% de vida y tu rugido lanza lejos a los enemigos')
skill('first_blood', 'First Blow', 'Primer golpe', '+%s%% damage to enemies that have not been hurt yet', '+%s %% de daño a enemigos que aún tienen toda la vida')
skill('shield_wall', 'Shield Wall', 'Muro de escudo', 'Stopping a hit with your shield gives back %s%% of it, and your next blow within 3 seconds hurts %s%% more', 'Al parar un golpe con el escudo devuelves el %s %%, y tu siguiente golpe en 3 segundos hace un %s %% más de daño')
# smith
skill('temper', 'Temper', 'Temple', '%s%% chance that your gear does not wear out', '%s %% de probabilidad de que tu equipo no se desgaste')
skill('friendly_anvil', 'Friendly Anvil', 'Yunque amigo', 'The anvil costs you %s%% fewer levels', 'El yunque te cuesta un %s %% menos de niveles')
skill('fitted_armor', 'Fitted Armour', 'Armadura a medida', '+%s%% to the armour you wear', '+%s %% a la armadura que llevas')
skill('double_pour', 'Double Pour', 'Colada doble', '%s%% chance of another ingot for each one you take out of a furnace', '%s %% de probabilidad de otro lingote por cada uno que saques del horno')
skill('dragon_bellows', 'Dragon Bellows', 'Fuelles de dragón', 'Dragon forges within 16 blocks work %s%% faster', 'Las forjas de dragón a 16 bloques trabajan un %s %% más rápido')
skill('forge_skin', 'Forge Skin', 'Piel de forja', 'You burn %1$s%% shorter and fire hurts you %1$s%% less', 'Ardes un %1$s %% menos de tiempo y el fuego te hace un %1$s %% menos de daño')
skill('upkeep', 'Upkeep', 'Mantenimiento', 'Out of combat, what you wear and hold mends %s durability every 20 seconds', 'Fuera de combate, lo que llevas puesto y en la mano recupera %s de durabilidad cada 20 segundos')
skill('dragon_edge', 'Dragon Edge', 'Filo dracónico', '+%s%% damage with weapons of dragonbone and dragonsteel', '+%s %% de daño con armas de hueso y acero de dragón')
skill('sister_scales', 'Sister Scales', 'Escamas hermanas', 'With a full set of dragon armour, elemental attacks hurt you %s%% less', 'Con un conjunto completo de armadura de dragón, los ataques elementales te hacen un %s %% menos de daño')
skill('legend', 'Forger of Legends', 'Forjador de leyendas', 'The gear you make bears your name: +25%% durability and +%2$s%% damage. And %1$s%% chance of double dragonsteel in the forge',
      'El equipo que fabricas lleva tu nombre: +25 %% de durabilidad y +%2$s %% de daño. Y un %1$s %% de probabilidad de acero de dragón doble en la forja')
skill('fine_work', 'Fine Work', 'Obra fina', '%s%% chance that the gear you make comes out enchanted or tempered', '%s %% de probabilidad de que el equipo que fabricas salga ya encantado o templado')
skill('salvage', 'Nothing is Wasted', 'Nada se tira', 'When a tool or weapon breaks in your hands, %s%% chance to keep some of its material', 'Cuando se te rompe una herramienta o un arma, %s %% de probabilidad de recuperar parte del material')
# miner
skill('miner_arm', 'Miner\'s Arm', 'Brazo de minero', '+%s%% mining speed', '+%s %% de velocidad al picar')
skill('rich_vein', 'Rich Vein', 'Vena rica', '%s%% chance of double drops from ores', '%s %% de probabilidad de que una mena dé el doble')
skill('rock_body', 'Body of Rock', 'Cuerpo de roca', 'Falls, cave-ins and explosions hurt you %s%% less', 'Las caídas, los derrumbes y las explosiones te hacen un %s %% menos de daño')
skill('gem_hunter', 'Gem Hunter', 'Cazador de gemas', 'Below height 50, %s%% of the stones you mine hide silver, sapphire, emerald or diamond',
      'Por debajo de la altura 50, el %s %% de las piedras que picas esconde plata, zafiro, esmeralda o diamante')
skill('cave_eyes', 'Cave Eyes', 'Ojos de cueva', 'You see in the dark below ground', 'Ves en la oscuridad bajo tierra')
skill('long_arm', 'Long Arm', 'Brazo largo', 'You reach blocks %s further away', 'Llegas a bloques %s más lejos')
skill('pick_rhythm', 'Rhythm of the Pick', 'Ritmo de pico', 'Mining an ore gives you Haste II for %s seconds', 'Picar una mena te da Prisa minera II durante %s segundos')
skill('whole_vein', 'Whole Vein', 'Veta entera', 'Crouching, mining an ore takes up to %s more of the same vein', 'Agachado, al picar una mena caen hasta %s más de la misma veta')
skill('lair_looter', 'Lair Looter', 'Saqueador de guaridas', '%s%% chance of double coins from the treasure of dragons', '%s %% de probabilidad de monedas dobles en los tesoros de los dragones')
skill('ore_sense', 'Sense for Ores', 'Sexto sentido', 'Crouching below ground, you see the ores within %s blocks through the rock', 'Agachado bajo tierra, ves a través de la roca las menas que hay a %s bloques')
skill('deep_strength', 'Strength of the Deep', 'Fuerza de las profundidades', 'Below ground you deal %1$s%% more damage and take %1$s%% less', 'Bajo tierra haces un %1$s %% más de daño y recibes un %1$s %% menos')
skill('lucky_strike', 'Lucky Strike', 'Golpe de suerte', '%s%% chance that an ore gives three more of everything', '%s %% de probabilidad de que una mena dé tres más de todo')
# cook
skill('lively_stove', 'Lively Stove', 'Fogón vivo', 'Furnaces, smokers, blast furnaces and campfires within 10 blocks work %s%% faster', 'Los hornos, ahumadores, altos hornos y hogueras a 10 bloques trabajan un %s %% más rápido')
skill('stacked_wood', 'Well Stacked Wood', 'Leña bien puesta', 'Fuel lasts %s%% longer in the furnaces near you', 'El combustible dura un %s %% más en los hornos que tienes cerca')
skill('hearty_eater', 'Hearty Eater', 'Buen comer', 'Food feeds you %s%% more', 'La comida te alimenta un %s %% más')
skill('extra_portion', 'Extra Portion', 'Ración extra', '%s%% chance of another portion for each one you take out of the oven', '%s %% de probabilidad de otra ración por cada una que saques del horno')
skill('generous_garden', 'Generous Garden', 'Huerto generoso', '%s%% chance of double harvest from ripe crops', '%s %% de probabilidad de cosecha doble en cultivos maduros')
skill('good_line', 'Good Line', 'Buen sedal', '%s%% chance of a double catch when fishing', '%s %% de probabilidad de pesca doble')
skill('home_cooking', 'Home Cooking', 'Comida casera', 'Cooked food gives you Regeneration II for %s seconds', 'La comida cocinada te da Regeneración II durante %s segundos')
skill('dragon_stew', 'Dragon Flesh', 'Carne de dragón', 'Eating dragon flesh gives you Strength and the gift of its element for %s seconds', 'Comer carne de dragón te da Fuerza y el don de su elemento durante %s segundos')
skill('feast', 'Feast', 'Banquete', 'When you eat, players within 10 blocks get %s%% of it, and your animals and dragons heal %s health', 'Cuando comes, los jugadores a 10 bloques reciben el %s %%, y tus animales y dragones recuperan %s de vida')
skill('dragon_chef', 'Dragon Chef', 'Chef del dragón', 'Cooked food gives you the Dragon Banquet for %s minutes: 2 more hearts, +10%% damage and +8%% speed',
      'La comida cocinada te da el Banquete dracónico durante %s minutos: 2 corazones más, +10 %% de daño y +8 %% de velocidad')
skill('good_drink', 'Good Swig', 'Buen trago', 'The good effects of potions last %s%% longer', 'Los buenos efectos de las pociones te duran un %s %% más')
skill('full_heart', 'Full Belly, Happy Heart', 'Barriga llena, corazón contento', 'With 9 drumsticks or more, you hurt %s%% more and heal twice that much better', 'Con 9 muslitos o más, haces un %s %% más de daño y te curas el doble de eso mejor')
# tamer
skill('bond', 'Bond', 'Vínculo', 'Your animals and dragons deal %s%% more damage', 'Tus animales y dragones hacen un %s %% más de daño')
skill('thick_scales', 'Thick Scales', 'Escamas gruesas', 'Your animals and dragons take %s%% less damage', 'Tus animales y dragones reciben un %s %% menos de daño')
skill('nursery', 'Nursery', 'Crianza', 'Your dragons and the young animals near you grow %s%% faster', 'Tus dragones y las crías que tengas cerca crecen un %s %% más rápido')
skill('full_belly', 'Full Belly', 'Panza llena', 'Your dragons get hungry %s%% slower near you', 'Cerca de ti, tus dragones tardan un %s %% más en tener hambre')
skill('life_tie', 'Tie of Life', 'Lazo vital', 'Your animals and dragons near you heal %s%% of their health every 3 seconds', 'Tus animales y dragones cercanos recuperan un %s %% de su vida cada 3 segundos')
skill('incubator', 'Incubator', 'Incubadora', 'Dragon eggs within 24 blocks hatch %s%% faster', 'Los huevos de dragón a 24 bloques incuban un %s %% más rápido')
skill('dragon_rider', 'Dragon Rider', 'Jinete de dragones', 'You take %s%% less damage while riding a creature of yours', 'Recibes un %s %% menos de daño mientras montas una criatura tuya')
skill('fierce_breath', 'Fierce Breath', 'Aliento feroz', 'The breath of your dragons hurts %s%% more, twice that if you ride them', 'El aliento de tus dragones hace un %s %% más de daño, el doble si los montas')
skill('dragon_gifts', 'Gifts of the Dragon', 'Regalos del dragón', 'Every minute, %s%% chance that a grown and fed dragon of yours drops a scale', 'Cada minuto, un %s %% de probabilidad de que un dragón tuyo, crecido y bien alimentado, suelte una escama')
skill('dragon_soul', 'Dragon Soul', 'Alma de dragón', 'You and your dragon deal %s%% more damage when together. Every 10 minutes, a deadly blow leaves it with %s%% health instead',
      '+%s %% de daño para ti y para tu dragón cuando está cerca. Cada 10 minutos, un golpe mortal lo deja con un %s %% de vida')
skill('pack_leader', 'Leader of the Pack', 'Líder de la manada', '+%s%% damage for each creature of yours within 16 blocks (up to 4)', '+%s %% de daño por cada criatura tuya a 16 bloques (hasta 4)')
skill('swift_saddle', 'Swift Saddle', 'Espuela ligera', 'What you ride moves %s%% faster', 'Lo que montas va un %s %% más rápido')
# archer
skill('steady_hand', 'Steady Hand', 'Pulso firme', '+%s%% damage with bows and crossbows', '+%s %% de daño con arcos y ballestas')
skill('quick_draw', 'Quick Draw', 'Tensado rápido', 'You draw bows and crossbows %s%% faster', 'Tensas arcos y ballestas un %s %% más rápido')
skill('arrow_keeper', 'Arrow Keeper', 'Flechas de vuelta', '%s%% chance to get back the arrow that hits', '%s %% de probabilidad de recuperar la flecha que acierta')
skill('hawk_eye', 'Hawk Eye', 'Ojo de halcón', '%s%% chance of a critical shot: +50%% damage', '%s %% de probabilidad de disparo crítico: +50 %% de daño')
skill('swift_arrow', 'Swift Arrow', 'Flecha veloz', 'Your arrows fly %s%% faster, so they go further and hit harder', 'Tus flechas vuelan un %s %% más rápido: llegan más lejos y pegan más fuerte')
skill('hunter_step', 'Hunter\'s Step', 'Paso de cazador', 'Hitting with an arrow gives you Speed for %s seconds', 'Acertar con una flecha te da Velocidad durante %s segundos')
skill('long_shot', 'Long Shot', 'Tiro largo', 'Up to +%s%% damage the further away the target is (from 10 to 40 blocks)', 'Hasta un +%s %% de daño cuanto más lejos esté el blanco (de 10 a 40 bloques)')
skill('sky_hunter', 'Sky Hunter', 'Cazador del cielo', '+%s%% damage to what is in the air, dragons above all', '+%s %% de daño a lo que esté en el aire, dragones incluidos')
skill('hunter_mark', 'Hunter\'s Mark', 'Marca del cazador', 'What you hit glows for 5 seconds and takes %s%% more damage from you and your creatures', 'Lo que aciertas brilla 5 segundos y recibe un %s %% más de daño de ti y de tus criaturas')
skill('dragon_arrow', 'Dragon Arrow', 'Flecha de dragón', 'One of every %s arrows bursts into dragon breath: +%s%% damage, and it hurts what is around',
      'Una de cada %s flechas estalla en aliento de dragón: +%s %% de daño, y hiere a los que estén al lado')
skill('twin_arrow', 'Twin Arrow', 'Flecha gemela', '%s%% chance that a second arrow follows the first', '%s %% de probabilidad de que una segunda flecha siga a la primera')
skill('patient_hunter', 'Patient Hunter', 'Cazador paciente', 'Standing still or crouching, your arrows hurt %s%% more', 'Con los pies quietos o agachado, tus flechas hacen un %s %% más de daño')
# rogue
skill('light_feet', 'Light Feet', 'Pies ligeros', '+%s%% speed', '+%s %% de velocidad')
skill('quick_hands', 'Quick Hands', 'Manos rápidas', '+%s%% attack speed', '+%s %% de velocidad de ataque')
skill('cat_leap', 'Cat Leap', 'Salto felino', '+%s%% jump strength, and you fall %s blocks more without harm', '+%s %% de fuerza de salto, y caes %s bloques más sin hacerte daño')
skill('double_jump', 'Double Jump', 'Doble salto', 'Extra jumps in the air: %s. Falling only counts from the last one', 'Saltos de más en el aire: %s. La caída solo cuenta desde el último')
skill('shadow', 'Shadow', 'Sombra', 'Crouching you walk %s%% faster and are noticed from %s%% closer', 'Agachado andas un %s %% más rápido y te ven desde un %s %% más cerca')
skill('thrown_edge', 'Edge and Throw', 'Filo ligero', '+%s%% damage with swords, daggers and thrown weapons', '+%s %% de daño con espadas, dagas y armas arrojadizas')
skill('backstab', 'Backstab', 'Puñalada por la espalda', '+%s%% damage from behind', '+%s %% de daño por la espalda')
skill('evasion', 'Evasion', 'Evasión', '%s%% chance to dodge an attack', '%s %% de probabilidad de esquivar un ataque')
skill('deep_pockets', 'Deep Pockets', 'Bolsillos hondos', '%s%% chance of one more of each thing your enemies drop', '%s %% de probabilidad de uno más de cada cosa que sueltan tus enemigos')
skill('shadow_master', 'Master of Shadows', 'Maestro de las sombras', 'After 2 seconds crouching you vanish and enemies lose you. The hit that reveals you deals +%s%% damage',
      'Tras 2 segundos agachado desapareces y los enemigos te pierden. El golpe que te descubre hace un +%s %% de daño')

skill('light_fingers', 'Light Fingers', 'Dedos ligeros', 'What you take out of a pocket is felt %s%% less often', 'Lo que sacas de un bolsillo se nota un %s %% menos')
skill('poisoned_edge', 'Poisoned Edge', 'Filo envenenado', '%s%% chance to poison for 5 seconds with swords, daggers and thrown weapons', '%s %% de probabilidad de envenenar 5 segundos con espadas, dagas y armas arrojadizas')
# charisma
skill('haggler', 'Haggling', 'Regateo', 'Everything you buy costs %s%% less, from villagers and in the shops of the realms', 'Todo lo que compras te cuesta un %s %% menos, a los aldeanos y en las tiendas de los reinos')
skill('silver_tongue', 'Silver Tongue', 'Labia', 'You win the trust of people %s%% faster and lose it %s%% slower', 'Ganas la confianza de la gente un %s %% más rápido y la pierdes un %s %% más despacio')
skill('good_seller', 'Eye for Business', 'Ojo para el negocio', 'You are paid %s%% more emeralds for what you sell', 'Te pagan un %s %% más de esmeraldas por lo que vendes')
skill('leader', 'Leadership', 'Don de mando', 'Your companions deal %s%% more damage and take %s%% less. At ranks 3 and 6, one more of them may come with you', 'Tus compañeros hacen un %s %% más de daño y reciben un %s %% menos. En los rangos 3 y 6 te puede acompañar uno más')
skill('good_company', 'In Good Company', 'En buena compañía', 'For each ally within 12 blocks (up to 4), you deal %1$s%% more damage and take %1$s%% less', 'Por cada aliado a 12 bloques (hasta 4), haces un %1$s %% más de daño y recibes un %1$s %% menos')
skill('errand_runner', 'Errand Runner', 'Recadero', 'Errands and quests pay %s%% more', 'Los encargos y las gestas pagan un %s %% más')
skill('guest', 'Good Guest', 'Buen huésped', 'What a good night of sleep gives you lasts %s%% longer', 'Lo que te da una buena noche de sueño dura un %s %% más')
skill('storyteller', 'Storyteller', 'Cuentacuentos', 'You learn %s%% more from exploring, trading, errands, feats and the Chronicle', 'Aprendes un %s %% más al explorar, comerciar, cumplir encargos y hazañas, y con la Crónica')
skill('inspire', 'Battle Cry', 'Arenga', 'When you fell an enemy, you and your allies within 12 blocks get Strength for %s seconds', 'Al abatir a un enemigo te da Fuerza a ti y a tus aliados a 12 bloques durante %s segundos')
skill('crownless', 'King Without a Crown', 'Rey sin corona', '+%1$s%% damage and healing for you and for all your allies within 16 blocks', '+%1$s %% de daño y de curación para ti y para todos tus aliados a 16 bloques')
skill('good_name', 'Good Name', 'Buen nombre', 'Your fines cost %s%% less', 'Tus multas cuestan un %s %% menos')
skill('good_star', 'Born Lucky', 'Buena estrella', '+%s luck: better things in chests and on the hook', '+%s de suerte: mejores cosas en los cofres y en el anzuelo')


# ==== the ways: two for every branch, to the left and to the right of its trunk
for id, len_, les, ren, res in (('mage', 'The Weaver', 'El tejedor', 'The Cataclysm', 'El cataclismo'), ('warrior', 'The Berserker', 'El berserker', 'The Sentinel', 'El centinela'), ('smith', 'The Armourer', 'El armero', 'The Smelter', 'El fundidor'),
                                ('miner', 'The Prospector', 'El prospector', 'The Caver', 'El espeleólogo'), ('cook', 'The Gardener', 'El hortelano', 'The Innkeeper', 'El tabernero'), ('tamer', 'The Shepherd', 'El pastor', 'The Rider', 'El jinete'),
                                ('archer', 'The Ranger', 'El montaraz', 'The Marksman', 'El tirador'), ('rogue', 'The Acrobat', 'El acróbata', 'The Assassin', 'El asesino'), ('charisma', 'The Merchant', 'El mercader', 'The Captain', 'El capitán')):
    t(f'way.{ID}.{id}.left', len_, les); t(f'way.{ID}.{id}.right', ren, res)
# mage: weaver
skill('meditation', 'Meditation', 'Meditación', 'After 2 seconds standing still, your mana comes back %s%% faster', 'Tras 2 segundos sin moverte, recuperas el maná un %s %% más rápido')
skill('pain_teaches', 'Pain Teaches', 'El dolor enseña', 'Every blow you take gives you %s mana', 'Cada golpe que recibes te da %s de maná')
skill('rune_cloak', 'Cloak of Runes', 'Manto de runas', 'For 4 seconds after casting a spell you take %s%% less damage', 'Durante 4 segundos tras lanzar un hechizo recibes un %s %% menos de daño')
skill('mana_thirst', 'Thirst for Mana', 'Sed de maná', 'Your melee hits give you %s mana', 'Tus golpes cuerpo a cuerpo te dan %s de maná')
skill('relic_tongue', 'Tongue of Relics', 'Lengua de reliquias', 'Your relics are ready again %s%% sooner', 'Tus reliquias se recargan un %s %% antes')
skill('time_weaver', 'Weaver of Time', 'Tejedor del tiempo', '%s%% chance that a spell costs no mana and is ready again at once', '%s %% de probabilidad de que un hechizo no gaste maná y quede listo al momento')
# mage: cataclysm
skill('element_brand', 'Brand of the Elements', 'Marca elemental', '%s%% chance that your spells leave the mark of their element for 4 seconds: they burn, slow, weaken or poison', '%s %% de probabilidad de que tus hechizos dejen la marca de su elemento durante 4 segundos: queman, frenan, debilitan o envenenan')
skill('reaction', 'Reaction', 'Reacción', 'A spell of another element than the last one that hit the same enemy hurts %s%% more', 'Un hechizo de un elemento distinto al último que le dio al mismo enemigo hace un %s %% más de daño')
skill('spell_chain', 'Chain of Spells', 'Hechizos encadenados', 'For each spell cast within 6 seconds of the one before, your magic hurts %s%% more (up to 4 times)', 'Por cada hechizo que lances antes de 6 segundos del anterior, tu magia hace un %s %% más de daño (hasta 4 veces)')
skill('wild_spark', 'Wild Spark', 'Chispa salvaje', '%s%% chance that a spell is critical: +50%% damage', '%s %% de probabilidad de que un hechizo sea crítico: +50 %% de daño')
skill('mage_blood', 'Mage Blood', 'Sangre de mago', '+%s%% power of every kind of spell', '+%s %% de poder a todos los hechizos')
skill('cataclysm', 'Cataclysm', 'Cataclismo', 'Whoever dies to a spell of yours bursts: enemies within 4 blocks take %s%% of their maximum health as damage (20 at most)', 'Quien muere por un hechizo tuyo estalla: los enemigos a 4 bloques reciben como daño el %s %% de su vida máxima (20 como mucho)')
skill('spellblade', 'Spellblade', 'Hoja arcana', 'After casting a spell, your next melee hit within 5 seconds hurts %s%% more', 'Tras lanzar un hechizo, tu siguiente golpe cuerpo a cuerpo en 5 segundos hace un %s %% más de daño')
skill('arcane_echo', 'Arcane Echo', 'Eco arcano', 'One of every five spells repeats itself at half strength, for nothing. Not those that you keep casting', 'Uno de cada cinco hechizos se repite solo a media fuerza y sin gastar maná. No cuentan los que se mantienen')
# warrior: berserker
skill('bloodlust', 'Bloodlust', 'Sed de sangre', 'The less health you have, the more you hurt: up to +%s%% damage with a quarter of it', 'Cuanta menos vida te queda, más daño haces: hasta un +%s %% con un cuarto de la vida')
skill('cleave', 'Cleave', 'Tajo amplio', 'With two-handed weapons, axes and maces, your hits also strike other enemies beside the target for 40%% of the damage: %s', 'Con armas a dos manos, hachas y mazas, tus golpes dan también a otros enemigos junto al objetivo, con el 40 %% del daño: %s')
skill('battle_rhythm', 'Rhythm of Battle', 'Ritmo de batalla', '+%s%% attack speed for each hit in a row, up to 5. It lasts 3 seconds without hitting', '+%s %% de velocidad de ataque por cada golpe seguido, hasta 5. Se pierde a los 3 segundos sin golpear')
skill('second_wind', 'Second Wind', 'Segundo aliento', 'Every 2 minutes, falling below 30%% health gives you back %s%% of it', 'Cada 2 minutos, al bajar del 30 %% de vida recuperas un %s %%')
skill('godslayer', 'Godslayer', 'Matadioses', '+%s%% damage to bosses and to anything with 200 health or more', '+%s %% de daño a los jefes y a todo lo que tenga 200 de vida o más')
skill('earthshaker', 'Earthshaker', 'Rompetierra', 'One of every four hits in a row shakes the ground: enemies within 4 blocks of the target take %s%% of the damage and are thrown back', 'Uno de cada cuatro golpes seguidos sacude el suelo: los enemigos a 4 bloques del objetivo reciben el %s %% del daño y salen despedidos')
# warrior: sentinel
skill('rooted', 'Rooted', 'Pies de plomo', 'Standing still or crouching you take %s%% less damage', 'Con los pies quietos o agachado recibes un %s %% menos de daño')
skill('guardian', 'Guardian', 'Guardián', 'Your allies within 8 blocks take %s%% less damage', 'Tus aliados a 8 bloques reciben un %s %% menos de daño')
skill('counter', 'Counterblow', 'Contragolpe', 'After being hit, your next melee hit within 2 seconds hurts %s%% more', 'Tras recibir un golpe, el siguiente que des cuerpo a cuerpo en 2 segundos hace un %s %% más de daño')
skill('unbowed', 'Unbowed', 'Inquebrantable', 'Bad effects pass %s%% sooner', 'Los efectos dañinos te duran un %s %% menos')
skill('seal_breaker', 'Seal Breaker', 'Rompesellos', 'When the seal of a dungeon floor breaks, you get back %s%% of your health and mana, and Resistance for 30 seconds', 'Al romper el sello de un piso de mazmorra recuperas el %s %% de la vida y del maná, y ganas Resistencia durante 30 segundos')
skill('bastion', 'Bastion', 'Bastión', 'With three enemies or more within 8 blocks, you take %s%% less damage and nobody can push you', 'Con tres enemigos o más a 8 bloques, recibes un %s %% menos de daño y nadie puede empujarte')
skill('field_repair', 'Field Repair', 'Arreglo de campaña', 'Every kill with your weapon in hand mends %s of its durability', 'Cada enemigo que matas cuerpo a cuerpo le devuelve %s de durabilidad a tu arma')
skill('colossus', 'Colossus', 'Coloso', 'After 10 seconds without being hit, the first blow of an enemy hurts you half as much', 'Tras 10 segundos sin que te den, el primer golpe de un enemigo te hace la mitad de daño')
# smith: armourer
skill('whetstone', 'Whetstone', 'Piedra de afilar', 'Using an anvil, a grindstone or a smithing table sharpens your weapons: +%s%% damage for 10 minutes', 'Usar un yunque, una muela o una mesa de herrería afila tus armas: +%s %% de daño durante 10 minutos')
skill('spiked_plates', 'Spiked Plates', 'Placas con púas', 'Whoever hits you in melee while you wear armour takes %s damage', 'Quien te golpea cuerpo a cuerpo mientras llevas armadura recibe %s de daño')
skill('full_plate', 'Full Plate', 'Armadura completa', 'With four pieces of armour: +%s armour toughness and +%s%% knockback resistance', 'Con las cuatro piezas de armadura: +%s de dureza y +%s %% de resistencia al retroceso')
skill('good_patch', 'Good Patch', 'Buen remiendo', 'What you repair with its material at the anvil gets another %s%% of its durability back', 'Lo que reparas en el yunque con su material recupera otro %s %% de durabilidad')
skill('no_grudge', 'No Grudge', 'Sin rencor', 'Each work at the anvil makes the next one on that piece more expensive: %s%% less', 'Cada trabajo en el yunque encarece el siguiente sobre esa pieza: contigo, un %s %% menos')
skill('dragon_shell', 'Dragon Shell', 'Coraza de dragón', 'Each piece of dragon scales or dragonsteel you wear spares you %s%% of the damage', 'Cada pieza de escamas o de acero de dragón que llevas te ahorra un %s %% del daño')
# smith: smelter
skill('thrifty_smith', 'Thrifty Smith', 'Herrero ahorrador', '%s%% chance to get back a piece of the material when you make weapons, tools or armour', '%s %% de probabilidad de recuperar una pieza del material al fabricar armas, herramientas o armaduras')
skill('forge_child', 'Child of the Forge', 'Hijo de la fragua', 'By a lit furnace, a campfire, lava or a dragon forge (5 blocks) you heal half a heart every %s seconds', 'Junto a un horno encendido, una hoguera, lava o una forja de dragón (5 bloques) recuperas medio corazón cada %s segundos')
skill('fire_lessons', 'Lessons of Fire', 'Lecciones del fuego', 'Every ten ingots you take out of a furnace give you %s more experience points', 'Cada diez lingotes que sacas del horno te dan %s puntos más de experiencia')
skill('keen_tools', 'Keen Tools', 'Filo nuevo', 'What has more than three quarters of its durability mines %s%% faster and hurts %s%% more', 'Lo que conserva más de tres cuartos de su durabilidad pica un %s %% más rápido y hace un %s %% más de daño')
skill('wise_wheel', 'Wise Wheel', 'Muela sabia', 'Taking enchantments off at the grindstone gives %s%% more experience', 'Quitar encantamientos en la muela da un %s %% más de experiencia')
skill('awakened_steel', 'Awakened Steel', 'Acero despierto', 'One of every %s hits with weapons of dragonbone or dragonsteel lets the element out: %s damage to the target and to enemies within 3 blocks', 'Uno de cada %s golpes con armas de hueso o acero de dragón libera su elemento: %s de daño al objetivo y a los enemigos a 3 bloques')
skill('hot_pick', 'Red-hot Pick', 'Pico al rojo', '%s%% chance that what you mine from an ore is already an ingot', '%s %% de probabilidad de que lo que sacas de una mena sea ya un lingote')
skill('living_steel', 'Living Steel', 'Acero vivo', 'Every 20 minutes, a piece that is about to break becomes half new instead', 'Cada 20 minutos, una pieza que esté a punto de romperse se rehace hasta la mitad')
# miner: prospector
skill('geologist', 'Geologist', 'Geología', 'Ores give %s%% more experience', 'Las menas dan un %s %% más de experiencia')
skill('crystal_hand', 'Crystal Hand', 'Mano de cristal', '%s%% chance of double drops from amethyst, glowstone and sea lanterns', '%s %% de probabilidad de sacar el doble de la amatista, la piedra luminosa y las linternas del mar')
skill('hard_breaker', 'Breaker of Hard Stone', 'Rompeobsidiana', 'You mine obsidian and everything as hard %s%% faster', 'Picas la obsidiana y todo lo que sea igual de duro un %s %% más rápido')
skill('sifter', 'Sifter', 'Criba', '%s%% chance to find something in gravel, sand, clay, mud and soul sand: nuggets, flint, lapis, amethyst or an emerald', '%s %% de probabilidad de encontrar algo en la grava, la arena, la arcilla, el barro y la arena de almas: pepitas, pedernal, lapislázuli, amatista o una esmeralda')
skill('pick_care', 'Care of the Pick', 'Mimo de herramienta', 'Below ground, %s%% chance that your tools do not wear out', 'Bajo tierra, %s %% de probabilidad de que tus herramientas no se desgasten')
skill('growing_vein', 'Growing Vein', 'La veta crece', '%s%% chance that an ore you mine turns a stone beside it into the same ore', '%s %% de probabilidad de que la mena que picas convierta en mena una piedra de al lado')
# miner: caver
skill('mine_lungs', 'Miner\'s Lungs', 'Pulmones de minero', 'Your breath lasts %s%% longer under water', 'Bajo el agua, el aire te dura un %s %% más')
skill('mountain_goat', 'Mountain Goat', 'Cabra montesa', 'You walk up whole blocks without jumping', 'Subes bloques enteros andando, sin saltar')
skill('sapper', 'Sapper', 'Zapa', 'You dig earth, sand, gravel and snow %s%% faster', 'Cavas tierra, arena, grava y nieve un %s %% más rápido')
skill('bat_ears', 'Ears of a Bat', 'Oído de murciélago', 'Crouching below ground, the enemies within %s blocks shine through the rock', 'Agachado bajo tierra, los enemigos a %s bloques brillan a través de la roca')
skill('dark_dweller', 'Dweller of the Dark', 'Criatura de la oscuridad', 'In the dark you deal %1$s%% more damage and take %1$s%% less', 'A oscuras haces un %1$s %% más de daño y recibes un %1$s %% menos')
skill('tunnel_king', 'King of Tunnels', 'Rey de los túneles', 'Crouching, mining stone or digging earth takes up to %s blocks more around it, in the shape of a tunnel', 'Agachado, al picar piedra o cavar tierra caen hasta %s bloques más alrededor, en forma de túnel')
skill('forager', 'Mushrooms and Roots', 'Setas y raíces', '%s%% chance to find something to eat when digging earth and grass', '%s %% de probabilidad de encontrar algo de comer al cavar tierra y hierba')
skill('mother_lode', 'Mother Lode', 'Filón madre', 'One of every 40 ores gives five times more', 'Una de cada 40 menas da cinco veces más')
# cook: gardener
skill('green_thumb', 'Green Thumb', 'Buena mano', 'Crops within 8 blocks of you grow %s%% faster', 'Los cultivos a 8 bloques de ti crecen un %s %% más rápido')
skill('resow', 'Sown Again', 'Resiembra', '%s%% chance that a ripe crop you harvest sows itself again', '%s %% de probabilidad de que el cultivo maduro que recoges se vuelva a plantar solo')
skill('bee_friend', 'Friend of the Bees', 'Amistad con las abejas', 'Bees are never angry with you, and %s%% chance of another honeycomb from each hive', 'Las abejas nunca se enfadan contigo, y hay un %s %% de probabilidad de otro panal en cada colmena')
skill('patient_angler', 'Patient Angler', 'Paciencia de pescador', 'Fish come to your hook %s%% sooner', 'Los peces se acercan al anzuelo un %s %% antes')
skill('compost', 'Home Compost', 'Abono de la casa', '%s%% chance that bone meal is not used up', '%s %% de probabilidad de no gastar el polvo de hueso')
skill('great_harvest', 'Great Harvest', 'Gran cosecha', 'With a hoe in hand, harvesting a ripe crop takes all the ripe ones around it. Blocks to each side: %s', 'Con una azada en la mano, al recoger un cultivo maduro caen todos los maduros de alrededor. Bloques a cada lado: %s')
# cook: innkeeper
skill('spices', 'Spices', 'Especias', 'Cooked food gives you something for %s seconds: meat, Haste; fish, Water Breathing; bread and sweets, Speed; soups, Fire Resistance', 'La comida cocinada te da algo durante %s segundos: la carne, Prisa minera; el pescado, Respiración acuática; el pan y los dulces, Velocidad; las sopas, Resistencia al fuego')
skill('iron_stomach', 'Iron Stomach', 'Estómago de hierro', 'Nothing you eat makes you ill, not even raw or rotten', 'Nada de lo que comes te sienta mal, ni crudo ni podrido')
skill('leftovers', 'Leftovers', 'Sobras', '%s%% chance that what you eat is not used up', '%s %% de probabilidad de que lo que comes no se gaste')
skill('reviving_swig', 'Reviving Swig', 'Trago que revive', 'Hearts that any potion you drink also heals: %s', 'Corazones que además te cura cualquier poción que bebas: %s')
skill('slow_fire', 'Slow Fire', 'A fuego lento', 'You get hungry %s%% slower', 'El hambre te llega un %s %% más despacio')
skill('hero_feast', 'Feast of Heroes', 'Banquete de héroes', 'Every 3 minutes, cooked food gives you and your allies within 10 blocks this many golden hearts for 2 minutes: %s', 'Cada 3 minutos, la comida cocinada os da a ti y a tus aliados a 10 bloques estos corazones dorados durante 2 minutos: %s')
skill('treats', 'Treats', 'Golosinas', 'A creature of yours that eats out of your hand gets Strength and Regeneration for %s seconds', 'La criatura tuya que coma de tu mano gana Fuerza y Regeneración durante %s segundos')
skill('shared_table', 'A Table for All', 'Mesa para todos', 'The good effects of what you eat and drink also reach your allies within 10 blocks', 'Los buenos efectos de lo que comes y bebes llegan también a tus aliados a 10 bloques')
# tamer: shepherd
skill('big_litter', 'Big Litter', 'Buena camada', '%s%% chance of twins when you breed animals', '%s %% de probabilidad de gemelos al criar animales')
skill('strong_blood', 'Strong Blood', 'Buena sangre', 'Your creatures that are no dragons have %s%% more health near you', 'Tus criaturas que no son dragones tienen un %s %% más de vida cerca de ti')
skill('grateful_flock', 'Grateful Flock', 'Rebaño agradecido', '%s%% chance of two more wool from each sheep you shear', '%s %% de probabilidad de dos lanas más por cada oveja que esquilas')
skill('hardy_beasts', 'Hardy Beasts', 'Bestias curtidas', 'Falls, fire, cold, water and explosions hurt your creatures %s%% less', 'Las caídas, el fuego, el frío, el agua y las explosiones hacen a tus criaturas un %s %% menos de daño')
skill('sure_hooves', 'Sure Hooves', 'Cascos firmes', 'What you ride takes %s%% less damage from falls and jumps %s%% stronger', 'Lo que montas recibe un %s %% menos de daño al caer y salta con un %s %% más de fuerza')
skill('alpha', 'Alpha', 'Alfa', 'Every kill of your creatures heals them and you %s%% of your health', 'Cada presa de tus criaturas os cura a ellas y a ti un %s %% de la vida')
# tamer: rider
skill('sky_ace', 'Ace of the Sky', 'As del cielo', 'Flying on a creature of yours, both of you deal %s%% more damage', 'Volando sobre una criatura tuya, los dos hacéis un %s %% más de daño')
skill('dragon_tongue', 'Tongue of Dragons', 'Lengua de dragones', 'Wild dragons attack you from %s%% closer, unless you hurt them first', 'Los dragones salvajes te atacan desde un %s %% más cerca, si no los hieres tú antes')
skill('scale_shield', 'Shield of Scales', 'Escudo de escamas', 'What you ride takes %s%% less damage from arrows, magic and breath', 'Lo que montas recibe un %s %% menos de daño de flechas, magia y alientos')
skill('rider_leap', 'Rider\'s Leap', 'Salto de jinete', 'Getting off in mid-air you fall slowly for 8 seconds', 'Si te bajas en pleno vuelo, caes despacio durante 8 segundos')
skill('royal_fodder', 'Royal Fodder', 'Pienso real', 'A dragon of yours that eats out of your hand heals another %s%% of its health', 'El dragón tuyo que coma de tu mano recupera otro %s %% de la vida')
skill('lineage_gift', 'Gift of the Bloodline', 'Don del linaje', 'Your dragons have %s%% more health near you, and within 24 blocks you have their gift: fire does not burn you, you breathe under water, run, jump, dig faster, see in the dark or shake off poison', 'Tus dragones tienen un %s %% más de vida cerca de ti, y a 24 bloques te prestan su don: no arder, respirar bajo el agua, correr, saltar, picar más rápido, ver a oscuras o librarte del veneno')
skill('horse_archer', 'Mounted Archer', 'Tiro a caballo', 'Riding, your arrows hurt %s%% more', 'Montado, tus flechas hacen un %s %% más de daño')
skill('heed_call', 'Heed my Call', 'A mi llamada', 'Every 3 minutes, falling below 30%% health calls your creatures within 48 blocks: they go for whoever hurt you, stronger, faster and tougher for 10 seconds', 'Cada 3 minutos, al bajar del 30 %% de vida acuden tus criaturas a 48 bloques: van a por quien te ha herido, con más fuerza, velocidad y aguante durante 10 segundos')
# archer: ranger
skill('fletcher', 'Fletcher', 'Flechero', 'Every four arrows you make give you more of them: %s', 'Por cada cuatro flechas que fabricas salen estas de más: %s')
skill('camouflage', 'Camouflage', 'Camuflaje', 'Crouching among plants or in a forest, you are noticed from %s%% closer', 'Agachado entre plantas o en un bosque, te ven desde un %s %% más cerca')
skill('forest_feet', 'Feet of the Woods', 'Pies de monte', '+%s%% speed outdoors, on grass, earth, sand or snow', '+%s %% de velocidad al aire libre, sobre hierba, tierra, arena o nieve')
skill('pinning_shot', 'Pinning Shot', 'Tiro a las piernas', '%s%% chance that your arrows slow the target for 3 seconds', '%s %% de probabilidad de que tus flechas frenen al blanco durante 3 segundos')
skill('giant_hunter', 'Hunter of Giants', 'Cazagigantes', 'Your arrows hurt anything taller than two and a half blocks %s%% more', 'Tus flechas hacen un %s %% más de daño a todo lo que mida más de dos bloques y medio')
skill('wild_hunt', 'Wild Hunt', 'Cacería salvaje', 'Killing with an arrow, for %s seconds you use up no arrows and draw 25%% faster', 'Al matar con una flecha, durante %s segundos no gastas flechas y tensas un 25 %% más rápido')
# archer: marksman
skill('head_shot', 'Head Shot', 'Tiro a la cabeza', '+%s%% damage with arrows that hit the head', '+%s %% de daño con las flechas que dan en la cabeza')
skill('piercing_tip', 'Piercing Tip', 'Punta perforante', 'Your arrows ignore %s%% of the armour', 'Tus flechas ignoran un %s %% de la armadura')
skill('crossbowman', 'Crossbowman', 'Ballestería', '+%s%% damage with crossbows', '+%s %% de daño con ballestas')
skill('ricochet', 'Ricochet', 'Rebote', '%s%% chance that an arrow that hits jumps to another enemy within 8 blocks, for half the damage', '%s %% de probabilidad de que la flecha que acierta salte a otro enemigo a 8 bloques, con la mitad del daño')
skill('cold_blood', 'Cold Blood', 'Sangre fría', 'If nobody has hurt you for 4 seconds, your arrows hurt %s%% more', 'Si llevas 4 segundos sin que te hieran, tus flechas hacen un %s %% más de daño')
skill('one_arrow', 'One Arrow', 'Una sola flecha', 'After 4 seconds without shooting, the next arrow hurts %s%% more', 'Tras 4 segundos sin disparar, la siguiente flecha hace un %s %% más de daño')
skill('shadow_shot', 'Shot from the Shadows', 'Tiro en la sombra', '+%s%% damage with arrows to whoever is not after you', '+%s %% de daño con flechas a quien no va a por ti')
skill('arrow_storm', 'Storm of Arrows', 'Tormenta de flechas', 'After five hits in a row without a miss, the next shot comes out with four more arrows', 'Tras cinco aciertos seguidos sin fallar, el siguiente disparo sale con cuatro flechas más')
# rogue: acrobat
skill('dash', 'Dash', 'Dash', 'Press %3$s and you shoot %1$s blocks to where you are going, once in the air too. Blows and arrows of that instant miss. Ready again after %2$s seconds', 'Pulsa %3$s y sales disparado %1$s bloques hacia donde vas, y una vez también en el aire. Los golpes y las flechas de ese instante fallan. Se recarga en %2$s segundos')
skill('wall_jump', 'Wall Jump', 'Salto de pared', 'Pressing jump against a wall in mid-air throws you off it. Times before touching the ground: %s', 'En el aire y pegado a una pared, vuelve a saltar para impulsarte en ella. Veces antes de tocar el suelo: %s')
skill('two_blades', 'Two Blades', 'Dos filos', 'With a sword, dagger or sabre in each hand you hurt %s%% more', 'Con una espada, daga o sable en cada mano haces un %s %% más de daño')
skill('momentum', 'Momentum', 'Impulso', '+%s%% melee damage while sprinting', '+%s %% de daño cuerpo a cuerpo mientras esprintas')
skill('slippery', 'Slippery', 'Escurridizo', 'Dodging an attack gives you Speed II for %s seconds and frees you from what slows you', 'Esquivar un ataque te da Velocidad II durante %s segundos y te quita lo que te frena')
skill('swoop', 'Swoop', 'Caída de halcón', 'Every 5 seconds, falling on an enemy from a jump in the air or off a wall hurts %s%% more', 'Cada 5 segundos, golpear mientras caes de un salto en el aire o de pared hace un %s %% más de daño')
# rogue: assassin
skill('cat_paws', 'Cat Paws', 'Pasos de gato', 'If you do not sprint, your steps make no vibrations: sculk and wardens do not hear them', 'Si no esprintas, tus pasos no hacen vibraciones: ni el sculk ni los wardens los oyen')
skill('venom_lore', 'Lore of Venom', 'Saber de venenos', 'Your poison lasts %s%% longer, and you hurt the poisoned and the withered %s%% more', 'Tu veneno dura un %s %% más, y a los envenenados y marchitos les haces un %s %% más de daño')
skill('treasure_nose', 'Nose for Treasure', 'Olfato para el botín', 'Crouching, you see chests and barrels within %s blocks through the walls', 'Agachado, ves a través de las paredes los cofres y barriles a %s bloques')
skill('cutpurse', 'Cutpurse', 'Cortabolsas', '%s%% chance that illagers, witches, piglins and outlaws drop 1 to 3 emeralds', '%s %% de probabilidad de que los saqueadores, brujas, piglins y bandidos suelten de 1 a 3 esmeraldas')
skill('night_walker', 'Night Walker', 'Caminante nocturno', '+%s%% speed at night and in the dark', '+%s %% de velocidad de noche y a oscuras')
skill('assassin', 'Assassin', 'Golpe de gracia', 'From behind, with a light weapon and unnoticed, you finish off at one blow whoever is below %s%% health. Not those with 100 health or more', 'Por la espalda, con un arma ligera y sin que vaya a por ti, rematas de un golpe a quien tenga menos del %s %% de la vida. No vale con quien tiene 100 de vida o más')
skill('angel_face', 'Face of an Angel', 'Cara de ángel', 'Crimes cost you %s%% less trust in the realms', 'Los delitos te cuestan un %s %% menos de confianza en los reinos')
skill('smoke_escape', 'Gone in Smoke', 'Bomba de humo', 'Every 3 minutes, falling below 30%% health makes you vanish for 5 seconds: enemies lose you and you run faster', 'Cada 3 minutos, al bajar del 30 %% de vida desapareces 5 segundos: los enemigos te pierden y corres más')
# charisma: merchant
skill('free_gift', 'A Little Extra', 'La propina', '%s%% chance that you are given one more of what you buy', '%s %% de probabilidad de que te den uno más de lo que compras')
skill('wise_trader', 'Every Deal Teaches', 'De todo se aprende', 'Every deal gives you %s experience points', 'Cada trato te da %s puntos de experiencia')
skill('endless_stock', 'Valued Customer', 'Cliente de confianza', '%s%% chance that what you buy does not count for what the merchant has left', '%s %% de probabilidad de que lo que compras no le cuente al tendero como vendido')
skill('road_walker', 'Walker of Roads', 'Buen camino', '+%s%% speed on paths and roads', '+%s %% de velocidad por sendas y caminos')
skill('among_people', 'Among People', 'Entre la gente', 'With four people or more within 16 blocks and no fight, you heal half a heart every %s seconds', 'Con cuatro personas o más a 16 bloques y sin pelea, recuperas medio corazón cada %s segundos')
skill('merchant_prince', 'Prince of Merchants', 'Príncipe mercader', 'One of every %s purchases is on the house: you get the emeralds back', 'Una de cada %s compras corre por cuenta de la casa: te devuelven las esmeraldas')
# charisma: captain
skill('focus_fire', 'All Together', '¡Todos a una!', 'Your allies deal %s%% more damage to the enemy you hit last', 'Tus aliados hacen un %s %% más de daño al último enemigo que has golpeado')
skill('field_medic', 'Field Medic', 'Manos que curan', 'Your allies within 8 blocks heal %s health every 4 seconds', 'Tus aliados a 8 bloques recuperan %s de vida cada 4 segundos')
skill('presence', 'Presence', 'Imponer respeto', '%s%% of the monsters with 24 health or less do not dare to attack you first', 'El %s %% de los monstruos con 24 de vida o menos no se atreve a atacarte primero')
skill('good_friend', 'Good Friend', 'Buen amigo', 'Your friendships grow %s%% faster', 'Tus amistades crecen un %s %% más rápido')
skill('band_heart', 'Heart of the Band', 'Corazón de la banda', '+%s maximum health for each ally within 16 blocks (up to 4)', '+%s de vida máxima por cada aliado a 16 bloques (hasta 4)')
skill('protector', 'Protector', 'Nadie se queda atrás', 'An ally within 16 blocks who falls below 30%% health gets Resistance II and Regeneration II for %s seconds, once a minute', 'El aliado a 16 bloques que baje del 30 %% de vida gana Resistencia II y Regeneración II durante %s segundos, una vez por minuto')
skill('kind_magic', 'Kind Magic', 'Magia generosa', 'Every spell you cast heals your allies within 10 blocks %s health, once a second at most', 'Cada hechizo que lanzas cura %s de vida a tus aliados a 10 bloques, una vez por segundo como mucho')
skill('living_legend', 'Living Legend', 'Leyenda viva', 'Every 5 minutes, a deadly blow to an ally within 16 blocks leaves them with a quarter of their health instead', 'Cada 5 minutos, un golpe mortal a un aliado a 16 bloques lo deja con un cuarto de la vida')

t(f'message.{ID}.reborn', '%s is almost like new again', 'Tu %s se ha rehecho')
t(f'message.{ID}.on_the_house', 'This one is on the house: you get %s emeralds back', 'Esta corre por cuenta de la casa: te devuelven %s esmeraldas')
t(f'message.{ID}.legend', '%s stays on their feet because you are there', '%s sigue en pie porque estás ahí')
t(f'effect.{ID}.wild_hunt', 'Wild Hunt', 'Cacería salvaje')


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + '\n')


for lang, texts in (('en_us', EN), ('es_es', ES), ('es_mx', ES)): write(RES / f'assets/{ID}/lang/{lang}.json', texts)


def tag(kind, name, *values):
    # things of other mods may be missing
    write(RES / f'data/{ID}/tags/{kind}/{name}.json', {'values': [v if v.lstrip('#').startswith(('minecraft:', 'c:')) else {'id': v, 'required': False} for v in values]})


SPARTAN = '#spartan_weaponry_unofficial:'
tag('item', 'two_handed', '#minecraft:axes', 'minecraft:mace', *(SPARTAN + w for w in 'battleaxes battle_hammers glaives greatswords halberds katanas lances longswords pikes quarterstaves scythes warhammers'.split()),
    *('iceandfire:troll_weapon_' + w for w in 'axe column column_forest column_frost hammer trunk trunk_frost'.split()))
tag('item', 'light_weapons', '#minecraft:swords', *(SPARTAN + w for w in 'daggers parrying_daggers rapiers sabers cestusae'.split()))
tag('item', 'thrown_weapons', 'minecraft:trident', *(SPARTAN + w for w in 'throwing_weapons throwing_knives tomahawks javelins boomerangs'.split()))
tag('item', 'cooked', '#c:foods/cooked_meat', '#c:foods/cooked_fish', '#c:foods/bread', '#c:foods/soup', '#c:foods/pie', '#c:foods/cookie', 'minecraft:baked_potato', 'minecraft:dried_kelp')
tag('block', 'treasure', *(f'iceandfire:{m}_pile' for m in ('gold', 'silver', 'copper')))
tag('block', 'forge_fires', *('minecraft:' + b for b in 'furnace blast_furnace smoker campfire soul_campfire lava lava_cauldron fire soul_fire magma_block'.split()), *(f'iceandfire:dragonforge_{e}_core' for e in 'fire ice lightning water plant earth wind arcane'.split()))
tag('block', 'crystals', *('minecraft:' + b for b in 'amethyst_cluster large_amethyst_bud medium_amethyst_bud small_amethyst_bud glowstone sea_lantern'.split()))
tag('block', 'sifted', *('minecraft:' + b for b in 'gravel sand red_sand clay mud soul_sand soul_soil suspicious_sand suspicious_gravel'.split()))
tag('block', 'soil', *('minecraft:' + b for b in 'dirt grass_block podzol mycelium coarse_dirt rooted_dirt moss_block mud'.split()))
tag('block', 'tunnels', '#minecraft:base_stone_overworld', '#minecraft:base_stone_nether', *('minecraft:' + b for b in 'dirt grass_block coarse_dirt rooted_dirt gravel sand red_sand sandstone red_sandstone calcite dripstone_block end_stone smooth_basalt clay mud soul_sand soul_soil'.split()))
tag('block', 'roads', *('minecraft:' + b for b in ('dirt_path gravel cobblestone cobblestone_slab cobblestone_stairs mossy_cobblestone stone_bricks stone_brick_slab stone_brick_stairs mossy_stone_bricks cracked_stone_bricks bricks brick_slab packed_mud mud_bricks mud_brick_slab '
    'polished_andesite polished_andesite_slab andesite andesite_slab smooth_stone smooth_stone_slab stone_slab deepslate_tiles deepslate_bricks polished_deepslate cobbled_deepslate polished_granite polished_diorite polished_tuff tuff_bricks cut_sandstone smooth_sandstone cut_red_sandstone smooth_red_sandstone polished_blackstone_bricks cracked_polished_blackstone_bricks nether_bricks red_nether_bricks dark_prismarine prismarine_bricks snow_bricks polished_calcite polished_calcite_bricks sulfur_bricks packed_ice_bricks').split()))
