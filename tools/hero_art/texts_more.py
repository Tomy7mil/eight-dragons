"""Texts of the abilities of the trades, talents, weapons, quests, nemeses and rest: (key, English, Spanish)."""
ID = 'dragon_heroes'
T = []
def t(k, en, es): T.append((k, en, es))


# ---- trades: name, what the key does, what is always there, the two ways
for v, en, es in (
    ('warrior', ('Charge', 'You charge ahead, throwing aside whoever is in the way, and end with a great cut all around.', 'The less health you have left, the harder you hit: up to 25 % more.',
                 'Earthshaker', 'The last cut shakes the ground: it reaches further and stuns.', 'War Banner', 'When you charge, you and your allies within 10 blocks get Strength and Resistance for 8 seconds.'),
                ('Carga', 'Cargas hacia delante, apartas a quien se te ponga en medio y acabas con un gran tajo a tu alrededor.', 'Cuanta menos vida te queda, más fuerte pegas: hasta un 25 % más.',
                 'Rompesuelos', 'El último tajo sacude el suelo: llega más lejos y aturde.', 'Estandarte de guerra', 'Al cargar, tú y tus aliados a 10 bloques ganáis Fuerza y Resistencia durante 8 segundos.')),
    ('rogue', ('Shadow Step', 'You step out behind whoever you look at, unseen for a moment. If there is nobody, you throw a smoke bomb: they lose you and see nothing.', 'Crouching you are not seen at all, armour included. A blow from hiding hurts 2.5 times more.',
               'Smoke for All', 'Every step leaves a smoke bomb behind: 5 seconds unseen, on your feet and faster.', 'Two Shadows', 'For 5 seconds after a step you can take a second one, right away.'),
              ('Paso sombrío', 'Sales por la espalda de quien miras, sin que te vean por un momento. Si no hay nadie, lanzas una bomba de humo: te pierden y no ven nada.', 'Agachado no se te ve en absoluto, armadura incluida. El golpe desde las sombras hace 2,5 veces más daño.',
               'Humo para todos', 'Cada paso deja atrás una bomba de humo: 5 segundos invisible, de pie y más rápido.', 'Dos sombras', 'Durante 5 segundos después de un paso puedes dar otro, sin esperar.')),
    ('mage', ('Arcane Burst', 'The magic you carry comes out at once: it hurts and throws back everybody around, and leaves you some extra hearts.', 'One of every five spells costs no mana.',
              'Aegis', 'The burst also wraps you in a shield: three times the extra hearts, and Resistance II for 8 seconds.', 'Storm', 'Three waves instead of one, each one wider.'),
             ('Estallido arcano', 'La magia que llevas dentro sale de golpe: hiere y aparta a todos los que te rodean y te deja unos corazones de más.', 'Uno de cada cinco hechizos no cuesta maná.',
              'Égida', 'El estallido además te envuelve en un escudo: el triple de corazones de más y Resistencia II durante 8 segundos.', 'Tormenta', 'Tres oleadas en vez de una, cada vez más anchas.')),
    ('archer', ('Rain of Arrows', 'Arrows fall for a second where you look, up to 40 blocks away. They do not come out of your quiver.', 'Your arrows hurt 30 % more those who have not been hurt yet.',
                'Rain of Fire', 'The arrows burn.', 'Marked Prey', 'Whoever is below glows for 10 seconds and takes 20 % more damage from you.'),
               ('Lluvia de flechas', 'Durante un segundo caen flechas donde miras, hasta a 40 bloques. No salen de tu carcaj.', 'Tus flechas hacen un 30 % más de daño a quien aún no está herido.',
                'Lluvia de fuego', 'Las flechas van ardiendo.', 'Presa marcada', 'Quien esté debajo brilla 10 segundos y recibe un 20 % más de daño de ti.')),
    ('smith', ('Red-hot Metal', 'What you hold glows red: for more than 10 seconds your blows burn and hurt 25 % more. And all your gear is mended by 15 %.', 'Your hammers and axes stun one of every five times, and one of every five pieces you make comes out tempered.',
               'Travelling Forge', 'It mends 40 % of your gear, and 25 % of that of the players around.', 'Slag', 'Your armour glows too: you take 20 % less damage and whoever hits you burns.'),
              ('Metal al rojo', 'Lo que empuñas se pone al rojo: durante más de 10 segundos tus golpes queman y hacen un 25 % más de daño. Y todo tu equipo se repara un 15 %.', 'Tus martillos y hachas aturden una de cada cinco veces, y una de cada cinco piezas que forjas sale ya templada.',
               'Forja ambulante', 'Repara un 40 % de tu equipo, y un 25 % del de los jugadores de alrededor.', 'Escoria', 'También tu armadura arde: recibes un 20 % menos de daño y quien te golpea se quema.')),
    ('miner', ('Gallery', 'With a pick in your hand you open a tunnel of 3 by 3 in one blow, and for 12 seconds you see the ores through the rock. Whoever is in front gets the blow.', 'Below ground you always have Haste, and hit 10 % harder.',
               'Collapse', 'The blow brings rocks down on everybody ahead: much more damage, and they can hardly move.', 'Dowser', 'You see the ores further away and for 30 seconds.'),
              ('Galería', 'Con un pico en la mano abres de un golpe un túnel de 3 por 3, y durante 12 segundos ves las menas a través de la roca. Quien esté delante se lleva el golpe.', 'Bajo tierra siempre tienes Prisa minera y pegas un 10 % más fuerte.',
               'Derrumbe', 'El golpe echa rocas encima de todos los que tengas delante: mucho más daño, y apenas pueden moverse.', 'Zahorí', 'Ves las menas desde más lejos y durante 30 segundos.')),
    ('cook', ('Feast', 'Something to eat for you and for your allies within 8 blocks: it feeds, heals and gives extra hearts. The boiling oil is for those in front.', 'You eat twice as fast, and everything you eat also heals 1 heart.',
              'Banquet', 'It heals much more, and gives Strength and Speed for 20 seconds.', 'Boiling Oil', 'The oil flies all around: it hurts twice as much, burns and slows down.'),
             ('Festín', 'Algo de comer para ti y para tus aliados a 8 bloques: alimenta, cura y da corazones de más. El aceite hirviendo es para los de enfrente.', 'Comes el doble de rápido, y todo lo que comes cura además 1 corazón.',
              'Banquete', 'Cura mucho más y da Fuerza y Velocidad durante 20 segundos.', 'Aceite hirviendo', 'El aceite salta a tu alrededor: hace el doble de daño, quema y frena.')),
    ('tamer', ('Call of the Pack', 'Two spirit wolves fight for you for 25 seconds, and your beasts and dragons around heal and get stronger.', 'Your beasts do 10 % more damage and take 10 % less. When one of them kills, you both heal.',
               'Great Pack', 'Four wolves come instead of two.', 'One Blood', 'Your beasts and dragons heal twice as much, with Strength II and Resistance for 15 seconds.'),
              ('Llamada de la manada', 'Dos lobos espirituales luchan por ti 25 segundos, y tus bestias y dragones cercanos se curan y ganan fuerza.', 'Tus bestias hacen un 10 % más de daño y reciben un 10 % menos. Cuando una mata, os curáis las dos partes.',
               'Gran manada', 'Acuden cuatro lobos en vez de dos.', 'Una misma sangre', 'Tus bestias y dragones se curan el doble, con Fuerza II y Resistencia durante 15 segundos.')),
    ('wanderer', ('Second Wind', 'You catch your breath: you heal, shake off what harms you, get some food back, and run faster for 6 seconds.', 'You walk up whole blocks without jumping. +20 % runes.',
                  'Campfire', 'You leave a fire on the road: for 12 seconds it heals everybody of yours who is close to it.', 'Tailwind', 'You leap ahead, faster and for longer, and come down softly.'),
                 ('Segundo aliento', 'Recuperas el resuello: te curas, te sacudes lo que te hace daño, recobras algo de comida y corres más durante 6 segundos.', 'Subes bloques enteros sin saltar. +20 % de runas.',
                  'Hoguera', 'Dejas un fuego en el camino: durante 12 segundos cura a todos los tuyos que estén cerca.', 'Viento de cola', 'Sales de un salto, más rápido y durante más tiempo, y caes con suavidad.'))):
    for i, k in enumerate(('', '.desc', '.passive', '.1', '.1.desc', '.2', '.2.desc')): t(f'craft.{ID}.{v}{k}', en[i], es[i])

# ---- talents: name, one line, everything
for k, en, es in (
    ('giant_blood', ('Blood of Giants', '+3 hearts', '+3 hearts, for ever.'), ('Sangre de gigante', '+3 corazones', '+3 corazones, para siempre.')),
    ('feather', ('Feather', 'Softer falls, higher jumps', 'Falls hurt 70 % less, and you jump 10 % higher.'), ('Pluma', 'Caes suave, saltas alto', 'Las caídas te duelen un 70 % menos y saltas un 10 % más.')),
    ('long_road', ('Long Road', '+7 % speed', '+7 % speed.'), ('Camino largo', '+7 % de velocidad', '+7 % de velocidad.')),
    ('berserk', ('Back to the Wall', '+25 % damage when hurt', 'With less than 40 % health, you deal 25 % more damage.'), ('Entre la espada y la pared', '+25 % de daño si te hieren', 'Con menos del 40 % de vida haces un 25 % más de daño.')),
    ('glass', ('Glass Blade', '+18 % given, +10 % taken', 'You deal 18 % more damage, and take 10 % more.'), ('Hoja de cristal', '+18 % dado, +10 % recibido', 'Haces un 18 % más de daño, pero recibes un 10 % más.')),
    ('bulwark', ('Bulwark', 'Standing still, −18 % damage', 'Standing still or crouching, you take 18 % less damage.'), ('Baluarte', 'Sin moverte, −18 % de daño', 'Sin moverte o agachado recibes un 18 % menos de daño.')),
    ('feast_of_war', ('Feast of War', 'Kills heal', 'Everything you kill heals you 1 to 3 hearts.'), ('Festín de guerra', 'Matar te cura', 'Todo lo que matas te cura de 1 a 3 corazones.')),
    ('phoenix', ('Phoenix', 'Once a day, not dead', 'Once a day you survive a deadly blow, with a third of your health and among flames.'), ('Fénix', 'Una vez al día, no mueres', 'Una vez al día sobrevives a un golpe mortal, con un tercio de la vida y entre llamas.')),
    ('treasure_nose', ('Nose for Treasure', '+1.5 luck', '+1.5 luck: better things in chests and on the hook.'), ('Olfato de tesoros', '+1,5 de suerte', '+1,5 de suerte: mejores cosas en los cofres y en el anzuelo.')),
    ('rune_eater', ('Rune Eater', '+20 % runes', '+20 % runes from everything.'), ('Comerrunas', '+20 % de runas', '+20 % de runas de todo lo que las da.')),
    ('keen_mind', ('Keen Mind', '+15 % experience', 'You learn 15 % more of everything on the Path of the Dragon.'), ('Mente despierta', '+15 % de experiencia', 'Aprendes un 15 % más de todo en la Senda del Dragón.')),
    ('eagle', ('Eagle', 'Arrows +12 %', 'Everything you shoot or throw hurts 12 % more.'), ('Águila', 'Flechas +12 %', 'Todo lo que disparas o lanzas hace un 12 % más de daño.')),
    ('duelist', ('Duellist', 'One against one, +15 %', 'With only one enemy around, you deal 15 % more damage.'), ('Duelista', 'Uno contra uno, +15 %', 'Con un solo enemigo cerca haces un 15 % más de daño.')),
    ('crowd_breaker', ('Crowd Breaker', '+5 % for each enemy', 'You deal 5 % more damage for each other enemy within 8 blocks, up to 25 %.'), ('Rompefilas', '+5 % por enemigo', 'Haces un 5 % más de daño por cada otro enemigo a 8 bloques, hasta un 25 %.')),
    ('healer', ('Good Scars', '+20 % healing', 'Everything that heals you heals 20 % more.'), ('Buena cicatriz', '+20 % de curación', 'Todo lo que te cura te cura un 20 % más.')),
    ('salamander', ('Salamander', 'Fire −40 %', 'Fire and fire breath hurt you 40 % less, and you go out sooner.'), ('Salamandra', 'Fuego −40 %', 'El fuego y su aliento te hacen un 40 % menos de daño, y te apagas antes.')),
    ('winter_born', ('Born in Winter', 'Cold −40 %', 'Ice and its breath hurt you 40 % less, and snow does not freeze you.'), ('Hijo del invierno', 'Frío −40 %', 'El hielo y su aliento te hacen un 40 % menos de daño, y la nieve no te congela.')),
    ('night_child', ('Child of the Night', 'Stronger at night', 'By night, +10 % damage and +6 % speed.'), ('Hijo de la noche', 'Más fuerte de noche', 'De noche, +10 % de daño y +6 % de velocidad.')),
    ('sun_child', ('Child of the Sun', 'The sun heals', 'Under the sun you recover half a heart every 8 seconds.'), ('Hijo del sol', 'El sol te cura', 'Bajo el sol recuperas medio corazón cada 8 segundos.')),
    ('sea_legs', ('Sea Legs', 'At home in the water', 'You swim 40 % faster and hold your breath for longer.'), ('Alma de marinero', 'El agua es tu casa', 'Nadas un 40 % más rápido y aguantas más la respiración.')),
    ('hunter_rush', ("Hunter's Rush", 'Kills make you fast', 'Everything you kill gives you Speed II for 5 seconds.'), ('Ímpetu del cazador', 'Matar te acelera', 'Todo lo que matas te da Velocidad II durante 5 segundos.')),
    ('mana_font', ('Spring of Mana', '+40 mana', '+40 maximum mana, and +1 per second.'), ('Manantial', '+40 de maná', '+40 de maná máximo y +1 por segundo.')),
    ('arcane_word', ('Word of Power', 'Spells +10 %', '+10 % power of all your spells.'), ('Palabra de poder', 'Hechizos +10 %', '+10 % de poder a todos tus hechizos.')),
    ('rooted', ('Deep Roots', 'Hard to move', '+30 % knockback resistance and +2 armour.'), ('Raíces hondas', 'No hay quien te mueva', '+30 % de resistencia al retroceso y +2 de armadura.')),
    ('quick_wrist', ('Quick Wrist', '+10 % attack speed', 'You strike 10 % faster.'), ('Muñeca suelta', '+10 % vel. de ataque', 'Golpeas un 10 % más rápido.')),
    ('long_arm', ('Long Arms', 'You reach further', 'You reach enemies half a block further away, and blocks a whole one.'), ('Brazos largos', 'Llegas más lejos', 'Alcanzas a los enemigos medio bloque más lejos, y los bloques uno entero.')),
    ('dragon_bane', ('Giant Killer', 'Dragons and bosses +12 %', 'You deal 12 % more damage to dragons, bosses and everything enormous.'), ('Matagigantes', 'Dragones y jefes +12 %', 'Haces un 12 % más de daño a dragones, jefes y todo lo enorme.')),
    ('grave_bane', ('Gravedigger', 'Undead +15 %', 'You deal 15 % more damage to the undead.'), ('Sepulturero', 'No muertos +15 %', 'Haces un 15 % más de daño a los no muertos.')),
    ('camel', ('Camel', 'Hunger −40 %', 'Everything makes you 40 % less hungry.'), ('Camello', 'Hambre −40 %', 'Todo te da un 40 % menos de hambre.')),
    ('hourglass', ('Hourglass', 'Gift and trade −20 %', 'Your gift and the ability of your trade are ready again 20 % sooner.'), ('Reloj de arena', 'Don y oficio −20 %', 'Tu don y la habilidad de tu oficio se recargan un 20 % antes.')),
    ('soft_step', ('Soft Step', 'They notice you late', 'Monsters notice you from 30 % closer.'), ('Paso blando', 'Te notan tarde', 'Los monstruos te ven desde un 30 % más cerca.')),
    ('thorns', ('Thorns', 'Blows come back', 'Whoever hits you from close by gets a fifth of it back, and one more.'), ('Espinas', 'Los golpes vuelven', 'Quien te golpea de cerca se lleva una quinta parte, y un punto más.'))):
    t(f'talent.{ID}.{k}', en[0], es[0]); t(f'talent.{ID}.{k}.short', en[1], es[1]); t(f'talent.{ID}.{k}.desc', en[2], es[2])

# ---- weapons
for k, en, es in (
    ('sword', ('Swords', 'Whirl', 'a cut all around, 60 % to everybody near'), ('Espadas', 'Remolino', 'un tajo en redondo, 60 % a todos los que estén cerca')),
    ('axe', ('Axes', 'Open Wound', 'it bleeds for 4 seconds, 80 % more in all'), ('Hachas', 'Herida abierta', 'sangra 4 segundos, un 80 % más en total')),
    ('spear', ('Spears and poles', 'Run Through', 'it goes through everybody in a line of 7 blocks'), ('Lanzas y astas', 'Ensartar', 'atraviesa a todos en una línea de 7 bloques')),
    ('hammer', ('Hammers and maces', 'Tremor', 'it stuns, and throws those around in the air'), ('Martillos y mazas', 'Temblor', 'aturde y lanza por los aires a los de alrededor')),
    ('dagger', ('Daggers', 'Double Edge', 'a second stab, of 80 %'), ('Dagas', 'Doble filo', 'una segunda puñalada, del 80 %')),
    ('bow', ('Bows and crossbows', 'Nail', '40 % more, and the target is nailed to the ground'), ('Arcos y ballestas', 'Clavar', 'un 40 % más, y deja al blanco clavado en el sitio')),
    ('staff', ('Magic', 'Echo', '35 % more, and it jumps to three others'), ('Magia', 'Eco', 'un 35 % más, y salta a otros tres')),
    ('fist', ('Fists', 'Uppercut', 'twice the blow, and far they fly'), ('Puños', 'Gancho', 'el doble de golpe, y salen volando'))):
    t(f'weapon.{ID}.{k}', en[0], es[0]); t(f'weapon.{ID}.{k}.blow', en[1], es[1]); t(f'weapon.{ID}.{k}.blow.desc', en[2], es[2])

# ---- quests
for k, en, es in (
    ('cull', ('Clean-up', 'Defeat %s monsters'), ('Limpieza', 'Vence a %s monstruos')), ('undead', ('Back to the grave', 'Defeat %s undead'), ('De vuelta a la tumba', 'Vence a %s no muertos')),
    ('vermin', ('Too many legs', 'Defeat %s spiders and insects'), ('Demasiadas patas', 'Vence a %s arañas e insectos')), ('night', ('Night watch', 'Defeat %s monsters by night'), ('Ronda de noche', 'Vence a %s monstruos de noche')),
    ('ores', ('Belly of the earth', 'Mine %s ores'), ('El vientre de la tierra', 'Pica %s menas')), ('harvest', ('Good year', 'Harvest %s ripe crops'), ('Buen año', 'Recoge %s cultivos maduros')),
    ('stew', ('Something warm', 'Cook %s portions'), ('Algo caliente', 'Cocina %s raciones')), ('bellows', ('Bellows', 'Smelt %s ingots'), ('A golpe de fuelle', 'Funde %s lingotes')),
    ('nets', ('Quiet waters', 'Catch %s fish'), ('Aguas tranquilas', 'Pesca %s peces')), ('words', ('Loud and clear', 'Cast %s spells'), ('Alto y claro', 'Lanza %s hechizos')),
    ('market', ('Market day', 'Buy or sell %s times'), ('Día de mercado', 'Compra o vende %s veces')), ('bench', ('Good hands', 'Make %s pieces of gear'), ('Buenas manos', 'Fabrica %s piezas de equipo')),
    ('litter', ('New life', 'Breed animals %s times'), ('Vida nueva', 'Cría animales %s veces')), ('herd', ('Shepherd', 'Shear or milk %s times'), ('Pastoreo', 'Esquila u ordeña %s veces')),
    ('horizon', ('Beyond the hill', 'Discover %s new place or land'), ('Más allá de la colina', 'Descubre %s lugar o tierra nueva')), ('wall', ('Like a wall', 'Stop %s blows with your shield'), ('Como un muro', 'Para %s golpes con el escudo')),
    ('still', ('Alchemist', 'Brew %s potions'), ('Alquimia', 'Destila %s pociones')), ('glyphs', ('Glyphs', 'Enchant %s things'), ('Glifos', 'Encanta %s cosas')),
    ('craft', ('What you are', 'Use the ability of your trade %s times'), ('Lo que eres', 'Usa %s veces la habilidad de tu oficio')), ('combo', ('Fourth blow', 'Land %s final blows'), ('A la cuarta', 'Remata %s series de golpes')),
    ('shadow', ('Nobody was here', 'Strike %s times from hiding'), ('Aquí no ha estado nadie', 'Golpea %s veces desde las sombras')), ('dawn', ('Sweet dreams', 'Sleep a whole night'), ('Felices sueños', 'Duerme una noche entera')),
    ('dragon', ('Shadow in the sky', 'Slay %s dragon'), ('Una sombra en el cielo', 'Mata a %s dragón')), ('giant', ('The bigger they are', 'Defeat %s enormous enemies'), ('Cuanto más grandes', 'Vence a %s enemigos enormes')),
    ('host', ('One against a host', 'Defeat %s monsters'), ('Contra una hueste', 'Vence a %s monstruos')), ('vein', ('Mother lode', 'Mine %s ores'), ('La veta madre', 'Pica %s menas')),
    ('caravan', ('Caravan', 'Buy or sell %s times'), ('Caravana', 'Compra o vende %s veces')), ('pilgrim', ('Pilgrim', 'Discover %s new places or lands'), ('Peregrinaje', 'Descubre %s lugares o tierras nuevas')),
    ('seals', ('Seal breaker', 'Win %s floors of dungeons'), ('Rompesellos', 'Supera %s pisos de mazmorra')), ('abyss', ('To the bottom', 'Conquer %s whole dungeon'), ('Hasta el fondo', 'Conquista %s mazmorra entera')),
    ('silver', ('Silver talks', 'Trade with cowlings %s times'), ('Habla la plata', 'Haz %s tratos con los cowlings')), ('thaw', ('Thaw', 'Defeat %s monsters of the Aether'), ('Deshielo', 'Vence a %s monstruos del Éter')), ('noon', ('Twelve sharp', 'Defeat the Solstice'), ('Las doce en punto', 'Vence al Solsticio')),
    ('hush', ('Not a word', 'Spend a whole minute in the Echo without a sound'), ('Ni mu', 'Pasa un minuto entero en el Eco sin hacer ruido')), ('nocturne', ('Nocturne', 'Defeat %s monsters of the Echo'), ('Nocturno', 'Vence a %s monstruos del Eco')), ('organ', ('Encore', 'Play %s crystal organ to its end'), ('Otra, otra', 'Toca %s órgano de cristal hasta el final')),
    ('bread', ('Honest bread', 'Collect the pay of %s errands'), ('Pan honrado', 'Cobra %s encargos')), ('feud', ('Settling accounts', 'Bring down %s nemesis'), ('Ajuste de cuentas', 'Acaba con %s némesis'))):
    t(f'gesta.{ID}.{k}', en[0], es[0]); t(f'gesta.{ID}.{k}.desc', en[1], es[1])

# ---- nemesis
for i, (en, es) in enumerate((('the Bonebreaker', 'el Rompehuesos'), ('the Hungry', 'el Hambriento'), ('the Nameless No More', 'el que ya tiene nombre'), ('Crownsplitter', 'el Partecoronas'), ('of the Cold Hand', 'el de la mano fría'), ('the Patient', 'el Paciente'),
                             ('Heroes\' Bane', 'el Azote de héroes'), ('the Smiling', 'el Sonriente'), ('of the Long Night', 'el de la noche larga'), ('the Collector', 'el Coleccionista'), ('Lanternsnuffer', 'el Apagafaroles'), ('the Crooked', 'el Torcido'),
                             ('of the Red Road', 'el del camino rojo'), ('the Unburied', 'el Insepulto'), ('Oathbreaker', 'el Perjuro'), ('the Last Thing You See', 'el último que verás'))): t(f'nemesis.{ID}.title.{i}', en, es)
for k, en, es in (('name', '%s %s', '%s %s'), ('born', '%s has fallen, and a monster has won a name: %s. It waits near %s, %s, %s.', '%s ha caído, y un monstruo se ha ganado un nombre: %s. Aguarda cerca de %s, %s, %s.'),
                  ('again', '%s has fallen before %s, who is stronger now. It waits near %s, %s, %s.', '%s ha caído ante %s, que ahora es más fuerte. Aguarda cerca de %s, %s, %s.'),
                  ('fallen', '%s has brought down %s. %s can rest at last. (+%s runes)', '%s ha acabado con %s. %s por fin puede descansar. (+%s runas)'), ('settled', '%1$s has brought down %2$s, and the account is settled. (+%4$s runes)', '%1$s ha acabado con %2$s. Cuenta saldada. (+%4$s runas)'), ('gone', '%s is no more. Nobody will sing about it.', '%s ya no está. Nadie cantará cómo cayó.')): t(f'nemesis.{ID}.{k}', en, es)
t(f'item.{ID}.nemesis_trophy', 'Trophy of a Nemesis', 'Trofeo de némesis'); t(f'item.{ID}.nemesis_trophy.of', 'Trophy of %s', 'Trofeo de %s')
t(f'item.{ID}.nemesis_trophy.lore', '%s, %s. It killed %s, and %s settled it.', '%s, %s. Mató a %s, y %s le ajustó las cuentas.')
t(f'item.{ID}.nemesis_trophy.desc', 'To hang on the wall. Or crouch and use it to take in its strength: %s runes and %s point of the Path.', 'Para colgarlo en la pared. O agáchate y úsalo para quedarte con su fuerza: %s runas y %s punto de la Senda.')
t(f'entity.{ID}.spirit_wolf', 'Spirit Wolf', 'Lobo espiritual')
t(f'effect.{ID}.rested', 'Rested', 'Descansado')
t(f'effect.{ID}.rested.description', '+15 % experience of the Path and runes (+25 % from an inn), one more heart and a lighter step.', '+15 % de experiencia de la Senda y de runas (+25 % si dormiste en una posada), un corazón más y el paso más ligero.')
t(f'message.{ID}.rested', 'You slept well: more experience and runes for a while', 'Has dormido bien: más experiencia y runas durante un rato')
t(f'message.{ID}.rested.inn', 'Nothing like a bed in an inn: much more experience and runes for a while', 'Nada como la cama de una posada: mucha más experiencia y runas durante un rato')
t(f'message.{ID}.craft', 'Your trade has an ability of its own. Press %s: %s. %s', 'Tu oficio tiene una habilidad propia. Pulsa %s: %s. %s')
t(f'key.{ID}.craft', 'Ability of your trade', 'Habilidad de tu oficio')

# ---- attributes: what each point is
for k, en, es in (('vigor', '+0.5 health', '+0,5 de vida'), ('mind', '+4 mana, and +0.08 per second', '+4 de maná y +0,08 por segundo'), ('endurance', '+0.2 armour, +1 % firmness, 1.5 % less hunger', '+0,2 de armadura, +1 % de firmeza y 1,5 % menos de hambre'),
                  ('strength', '+1.5 % damage and +1 % mining', '+1,5 % de daño y +1 % al picar'), ('dexterity', '+0.9 % speed, +1 % attack speed, +1.5 % arrows', '+0,9 % de velocidad, +1 % de velocidad de ataque y +1,5 % de flechas'),
                  ('intelligence', '+1.5 % power of spells', '+1,5 % de poder de hechizos'), ('faith', '+1.5 % healing, −0.8 % harm from magic, +1 % to the undead', '+1,5 % de curación, −0,8 % de daño mágico y +1 % contra no muertos'),
                  ('arcane', '+0.6 % critical chance, +1.5 % runes, +0.06 luck', '+0,6 % de crítico, +1,5 % de runas y +0,06 de suerte')): t(f'stat.{ID}.{k}.each', en, es)

G = f'gui.{ID}.'
for k, en, es in (
    ('tab.craft', 'Trade', 'Oficio'), ('tab.talents', 'Talents', 'Talentos'), ('tab.mastery', 'Weapons', 'Armas'), ('tab.gestas', 'Quests', 'Gestas'),
    ('craft.named', 'Ability (%s)', 'Habilidad (%s)'), ('craft.key', 'Key: %s. Every %s seconds', 'Tecla: %s. Cada %s segundos'), ('craft.next', 'It grows with you: rank %s at level %s', 'Crece contigo: rango %s en el nivel %s'), ('craft.best', 'It has grown all it can', 'Ha crecido todo lo que puede'),
    ('craft.ways', 'Two ways', 'Dos caminos'), ('craft.ways.low', 'At level %s you will choose one of these two ways.', 'En el nivel %s elegirás uno de estos dos caminos.'), ('craft.ways.choose', 'Choose one: the first time is free.', 'Elige uno: la primera vez es gratis.'),
    ('craft.ways.change', 'Changing your mind costs %s runes.', 'Cambiar de idea cuesta %s runas.'),
    ('talents.none', 'Every ten levels you choose one of three talents. You do not have any yet.', 'Cada diez niveles eliges uno de tres talentos. Aún no tienes ninguno.'), ('talents.asleep', 'It wakes up again at level %s', 'Despertará de nuevo en el nivel %s'),
    ('talents.offer', 'Choose one', 'Elige uno'), ('talents.later', 'The next one', 'El siguiente'), ('talents.next', 'At level %s three will come out for you to choose one. You are level %s.', 'En el nivel %s saldrán tres para que elijas uno. Ahora tienes nivel %s.'),
    ('talents.all', 'You have all that fit in one life.', 'Tienes todos los que caben en una vida.'),
    ('mastery.now', 'Level %s of %s: +%s %% damage with them', 'Nivel %s de %s: +%s %% de daño con ellas'), ('mastery.true', '6 % of your blows strike true: 50 % more damage', 'El 6 % de tus golpes da de lleno: un 50 % más de daño'),
    ('mastery.final', 'After three good blows in a row, the fourth is %s: ', 'Tras tres buenos golpes seguidos, el cuarto es %s: '), ('mastery.better', 'The final blow is 50 % stronger', 'El golpe final es un 50 % más fuerte'), ('mastery.most', 'Mastered: it gives you a title', 'Dominada: te da un título'),
    ('mastery.how', 'It grows with the damage you do.', 'Crece con el daño que haces.'),
    ('gestas.day', 'Today', 'Hoy'), ('gestas.week', 'This week', 'Esta semana'), ('gestas.all', 'All three: a Golden Rune as well', 'Las tres: además, una Runa dorada'), ('gestas.done', 'Quests completed: %s', 'Gestas cumplidas: %s'),
    ('gestas.new', 'New quests in your sheet', 'Hay gestas nuevas en tu ficha'), ('gestas.new.week', 'A new week: new quests in your sheet', 'Empieza la semana: hay gestas nuevas en tu ficha'),
    ('feuds', 'Nemeses', 'Némesis'), ('feuds.none', 'No monster of this world has killed anybody and lived to tell it.', 'Ningún monstruo de este mundo ha matado a nadie y vive para contarlo.'), ('feuds.of', '%s. It killed %s', '%s. Mató a %s'),
    ('head.mastery', 'Weapon mastery', 'Maestría de armas'),
    ('news.mastery', '%s: level %s', '%s: nivel %s'), ('news.mastery.true', '%s: your blows strike true', '%s: a veces das de lleno'), ('news.mastery.final', '%s: %s, on the fourth blow', '%s: %s, al cuarto golpe'),
    ('news.mastery.better', '%s: a stronger %s', '%s: %s más fuerte'), ('news.mastery.most', '%s: mastered', '%s: dominio total'),
    ('head.gesta', 'Quest completed', 'Gesta cumplida'), ('head.gesta.week', 'Great quest completed', 'Gran gesta cumplida'), ('head.title', 'New title', 'Título nuevo'), ('head.bestiary', 'You know them better', 'Ya los conoces mejor'), ('news.bestiary', '%s: knowledge %s', '%s: saber %s'),
    ('bestiary.now', 'Knowledge %s: +%s %% damage to them, −%s %% from them, more loot', 'Saber %s: +%s %% de daño contra ellos, −%s %% de ellos y más botín'), ('bestiary.next', '%s more to know them better', 'Faltan %s para conocerlos mejor'), ('bestiary.best', 'They have no secrets for you', 'Ya no tienen secretos para ti'),
    ('safe_fall', 'blocks of safe fall', 'bloques de caída sin daño'), ('jump', 'jump', 'salto'), ('burning', 'burning time', 'tiempo ardiendo'), ('swim', 'swimming', 'al nadar')): t(G + k, en, es)

TITLES = {
    'map_reader': (('Reader of Maps', 'Dig up the treasure of a map'), ('Lector de Mapas', 'Desentierra el tesoro de un mapa')), 'red_witness': (('Witness of the Blood Moon', 'Live through a blood moon'), ('Testigo de la Luna de Sangre', 'Sobrevive a una luna de sangre')),
    'weapon_master': (('Weapon Master', 'Master a kind of weapon'), ('Maestro de Armas', 'Domina una clase de arma')), 'arms_scholar': (('Scholar of Arms', 'Reach level 10 with three kinds of weapon'), ('Erudito de las Armas', 'Llega al nivel 10 con tres clases de arma')),
    'avenger': (('Avenger', 'Bring down a nemesis'), ('Vengador', 'Acaba con una némesis')), 'headhunter': (('Headhunter', 'Bring down five nemeses'), ('Cazacabezas', 'Acaba con cinco némesis')),
    'quest_knight': (('Knight Errant', 'Complete 25 quests'), ('Caballero Andante', 'Cumple 25 gestas')), 'living_saga': (('Living Saga', 'Complete 100 quests'), ('Leyenda Viva', 'Cumple 100 gestas')),
    'chronicler': (('Chronicler', 'Write 50 pages of the Chronicle'), ('Cronista', 'Escribe 50 páginas de la Crónica')), 'lore_keeper': (('Keeper of Lore', 'Write 100 pages of the Chronicle'), ('Guardián del Saber', 'Escribe 100 páginas de la Crónica')),
    'beast_sage': (('Sage of Beasts', 'Reach knowledge III of five creatures'), ('Sabio de las Bestias', 'Llega al saber III de cinco criaturas')),
    'pathwalker': (('Walker of the Path', 'Reach level 60 of the Path'), ('Caminante de la Senda', 'Llega al nivel 60 de la Senda')), 'pathmaster': (('Master of the Path', 'Reach level 200 of the Path'), ('Maestro de la Senda', 'Llega al nivel 200 de la Senda')),
}

# ---- what belongs to each kind of weapon
SP = '#spartan_weaponry_unofficial:'
MASTERY = {
    'sword': ['#minecraft:swords', *(SP + w for w in 'greatswords longswords katanas sabers rapiers'.split())],
    'axe': ['#minecraft:axes', *(SP + w for w in 'battleaxes scythes tomahawks'.split()), 'iceandfire:troll_weapon_axe'],
    'spear': ['#minecraft:spears', 'minecraft:trident', *(SP + w for w in 'spears pikes halberds glaives lances javelins'.split())],
    'hammer': ['minecraft:mace', *(SP + w for w in 'warhammers battle_hammers flanged_maces clubs quarterstaves'.split()), *('iceandfire:troll_weapon_' + w for w in 'column column_forest column_frost hammer trunk trunk_frost'.split())],
    'dagger': [*(SP + w for w in 'daggers parrying_daggers throwing_knives'.split())],
    'bow': ['minecraft:bow', 'minecraft:crossbow', *(SP + w for w in 'longbows heavy_crossbows'.split())],
    'staff': [f'dragon_grimoires:{w}_wand' for w in 'apprentice arcane fire ice lightning water plant earth wind'.split()],
}
