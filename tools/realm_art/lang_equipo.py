"""Texts of the window of a companion: what they wear, what they can do, and the expeditions. Lines are said by men and women alike."""
TEXTS = {}
B, T, G, K = 'bond.dragon_realms.', 'trip.dragon_realms.', 'gift.dragon_realms.', 'knack.dragon_realms.'


def one(key, en, es): TEXTS[key] = (en, es)


def many(key, *pairs):
    for i, (en, es) in enumerate(pairs): TEXTS[f'{key}.{i}'] = (en, es)


# ---- the window
P = B + 'pack.'
one(P + 'page.things', 'Gear', 'Equipo')
one(P + 'page.skills', 'Abilities', 'Habilidades')
one(P + 'page.orders', 'Orders', 'Órdenes')
one(P + 'theirs', 'Their pack', 'Su mochila')
one(P + 'yours', 'Your things', 'Tus cosas')
one(P + 'health', 'Health', 'Vida')
one(P + 'blow', 'Blow', 'Golpe')
one(P + 'armor', 'Armour', 'Armadura')
one(P + 'style', 'Style', 'Estilo')
one(P + 'twin', 'Two weapons', 'Dos armas')
one(P + 'hint.two', 'With a two-handed weapon, what is at the side waits.', 'Con un arma a dos manos, lo del otro lado queda guardado.')
one(P + 'hint.side', 'The other hand is free: a shield, or a second weapon.', 'Le queda una mano libre: un escudo o una segunda arma.')
one(P + 'take', 'Take all', 'Coger todo')
one(P + 'take.hint', 'What they have brought from an expedition, or else all that is in their pack. What does not fit stays with them.', 'Lo que ha traído de una expedición; si no ha traído nada, todo lo de su mochila. Lo que no te quepa se lo queda.')
one(P + 'store', 'Leave at home', 'Dejar en casa')
one(P + 'store.hint', 'Into the chests of their house. What does not fit stays with them.', 'En los cofres de su casa. Lo que no quepa se lo queda.')
one(P + 'brought', 'Has brought', 'Ha traído')
one(P + 'spare', '+%s that do not fit', '+%s que no caben')
one(P + 'not', 'Not for %s: %s', 'No es para %s: %s')

one(B + 'place.side', 'Shield, second weapon or grimoire', 'Escudo, segunda arma o grimorio')
for k, en, es in (('head', 'Crown or something else for the head', 'Corona o adorno para la cabeza'), ('necklace', 'Necklace or amulet', 'Collar o amuleto'), ('back', 'Cape', 'Capa'), ('charm', 'Charm', 'Talismán'), ('bracelet', 'Bracelet', 'Brazalete'),
                  ('ring', 'Ring', 'Anillo'), ('hands', 'Gloves', 'Guantes'), ('belt', 'Belt', 'Cinturón'), ('feet', 'Something for the feet, over the boots', 'Para los pies, sobre las botas')): one(B + 'charm.' + k, en, es)
for k, en, es in (('mana', 'it works with mana, and they cast without it.', 'funciona con maná, y lanza sus hechizos sin él.'),
                  ('dragon', 'it is for whoever has a dragon of their own.', 'es para quien tiene su propio dragón.'),
                  ('jump', 'it asks for jumps that only you make.', 'pide saltos que solo das tú.'),
                  ('climb', 'it is for climbing walls, and they take the stairs.', 'es para trepar paredes, y prefiere rodearlas.'),
                  ('swim', 'they swim instead of walking on the water.', 'cruza el agua a nado, no por encima.'),
                  ('void', 'you already bring them back from the void.', 'del vacío ya vuelve contigo.'),
                  ('magnet', 'they pick things up by hand.', 'recoge las cosas a mano.'),
                  ('treasure', 'only you would see where it points.', 'solo tú verías adónde señala.'),
                  ('lamp', 'only you would see what it shows.', 'solo tú verías lo que alumbra.'),
                  ('quiet', 'it hushes the steps of whoever crouches.', 'acalla los pasos de quien va agachado.'),
                  ('tricks', 'its trick is for whoever wears it by will: you.', 'su truco solo te sale a ti.'),
                  ('wedding', 'a ring of these is given by asking.', 'un anillo así se da pidiéndolo.'),
                  ('quiver', 'they never run out of common arrows; special ones go in the pack.', 'flechas normales no le faltan; las especiales, en la mochila.'),
                  ('same', 'They already wear one like it.', 'Ya lleva uno igual.')): one(B + 'charm.no.' + k, en, es)

# ---- what they can do
one(P + 'always', 'whenever it fits', 'cuando viene bien')
one(P + 'every', 'every %s s', 'cada %s s')
one(P + 'ready', 'in %s s', 'en %s s')
one(P + 'from', 'from level %s', 'desde el nivel %s')
one(P + 'rank', 'Rank %s of %s', 'Rango %s de %s')
one(P + 'next', 'Next', 'Lo siguiente')
one(P + 'next.level', 'at level %s', 'al nivel %s')
one(P + 'next.top', 'nothing left', 'lo sabe todo')
one(P + 'next.hand', 'You choose with every level.', 'Con cada nivel eliges tú.')
one(P + 'point', 'There is %s point to spend: open the tree.', 'Hay %s punto por gastar: abre el árbol.')
one(P + 'points', 'There are %s points to spend: open the tree.', 'Hay %s puntos por gastar: abre el árbol.')
one(P + 'gift.from', '%s comes at level %s', '%s, al nivel %s')
one(P + 'gift.grows', '%s gets better at level %s', '%s mejora al nivel %s')
one(P + 'way', 'What to go for', 'Que aprenda sobre todo')
one(P + 'way.hint', 'From now on their points go to %s first.', 'Desde ahora sus puntos van primero a %s.')
one(P + 'way.any', 'Up to them', 'A su aire')
one(P + 'way.any.hint', 'They choose what suits them and what they do most.', 'Elige lo que va con su forma de ser y con lo que más hace.')
one(P + 'way.hand', 'By hand', 'A mano')
one(P + 'way.hand.hint', 'You spend every point yourself, in the tree.', 'Cada punto lo gastas tú, en el árbol.')
one(P + 'tree', 'See the tree', 'Ver el árbol')
one(P + 'tree.hint', 'All that they know and all that can be learnt.', 'Todo lo que sabe y todo lo que puede aprender.')
one(P + 'forget', 'Start again', 'Empezar de nuevo')
one(P + 'forget.cost', 'Start again · %s em.', 'De nuevo · %s esm.')
one(P + 'forget.hint', 'Gets all points back, to learn something else. Costs %s emeralds.', 'Recupera todos los puntos para aprender otras cosas. Cuesta %s esmeraldas.')
one(B + 'skill.leap', 'Blow from above', 'Golpe en salto')
one(B + 'skill.leap.what', 'Between two blows they jump and come down with all their weight: 30 % more.', 'Entre golpe y golpe salta y cae con todo su peso: un 30 % más.')
one(B + 'skill.roll', 'Step aside', 'Esquiva')
one(B + 'skill.roll.what', 'Sees arrows coming and steps out of their way.', 'Ve venir las flechas y se aparta de un paso.')
for k, en, es in (('blade', 'Strikes all around when several are close.', 'Golpea en redondo cuando tiene a varios cerca.'), ('tank', 'Covers whoever is about to fall and draws all enemies.', 'Cubre a quien está a punto de caer y atrae a los enemigos.'),
                  ('archer', 'Makes arrows rain on a group, or on something big.', 'Hace llover flechas sobre un grupo o sobre algo grande.'), ('mage', 'Calls a star down on them.', 'Hace caer una estrella sobre ellos.'),
                  ('healer', 'Brings back whoever has fallen, or is about to.', 'Pone en pie a quien ha caído o está a punto.'), ('thief', 'Comes out behind the enemy and strikes three times as hard.', 'Sale por detrás del enemigo y pega el triple.')): one(B + f'perk.{k}.what', en, es)

for k, en, es, wen, wes in (
        ('slam', 'Ground breaker', 'Rompesuelos', 'Leaps at them and strikes the ground: %s %% of a blow to all around, and slows them.', 'Salta sobre ellos y golpea el suelo: un %s %% de un golpe a todos los de alrededor, y los frena.'),
        ('banner', 'Banner', 'Estandarte', 'Gives heart to everybody close by: strength and resistance for %s seconds.', 'Da ánimos a los que tiene cerca: fuerza y resistencia durante %s segundos.'),
        ('mark', 'Marked prey', 'Presa marcada', 'Points at one: it glows and takes %s %% more from all of you.', 'Señala a uno: brilla y recibe un %s %% más de todos vosotros.'),
        ('surge', 'Arcane surge', 'Estallido arcano', 'Three waves of %s %% of a blow push away whoever is close.', 'Tres ondas de un %s %% de un golpe apartan a quien tenga cerca.'),
        ('prayer', 'Prayer', 'Plegaria', 'Heals all of you by %s %% of your health and cleans poisons.', 'Os cura a todos un %s %% de la vida y limpia venenos.'),
        ('ember', 'Glowing metal', 'Metal al rojo', 'For some seconds the weapon burns and strikes %s %% harder, and your gear is mended a little.', 'Unos segundos su arma quema y pega un %s %% más, y vuestro equipo se repara un poco.'),
        ('rockfall', 'Rockfall', 'Derrumbe', 'Makes rocks fall on a spot: %s %% of a blow. Nothing is broken.', 'Hace caer rocas sobre un sitio: un %s %% de un golpe. No rompe nada.'),
        ('feast', 'Feast', 'Festín', 'Shares out something to eat: heals %s %%, feeds you and gives some hearts on top.', 'Reparte comida: cura un %s %%, quita el hambre y da corazones extra.'),
        ('wolves', 'Spirit wolves', 'Lobos espirituales', 'Whistles for %s spirit wolves that fight for you for twenty seconds.', 'Silba a %s lobos espirituales, que pelean por ti veinte segundos.'),
        ('shadows', 'Two shadows', 'Dos sombras', 'Comes out behind one enemy, and at once behind another: %s %% of a blow each.', 'Sale por detrás de un enemigo, y al momento de otro: un %s %% de un golpe a cada uno.'),
        ('wind', 'Second wind', 'Segundo aliento', 'Heals %s %% of their own health, cleans poisons and makes all of you faster.', 'Se cura un %s %% de la vida, limpia venenos y os hace correr más.')):
    one(G + k, en, es)
    one(G + k + '.what', wen, wes)

for k, en, es, wen, wes in (
        ('seam', 'The whole vein', 'Veta entera', 'Now and then a whole vein comes out at one stroke: up to %s blocks.', 'De vez en cuando saca la veta entera de un golpe: hasta %s bloques.'),
        ('timber', 'Timber!', '¡Árbol va!', 'Now and then a whole tree falls at one stroke.', 'De vez en cuando tala el árbol entero de un hachazo.'),
        ('plenty', 'Full basket', 'Cesta llena', 'Now and then a plant gives %s times as much.', 'De vez en cuando una planta le da %s veces más.'),
        ('mender', 'Mender', 'Manos de taller', 'While you rest, mends what you wear and hold: %s %% each time.', 'Mientras descansáis, repara lo que lleváis encima: un %s %% cada vez.')):
    one(K + k, en, es)
    one(K + k + '.what', wen, wes)

# ---- orders in the window
one(P + 'orders', 'What do you ask %s?', '¿Qué le pides a %s?')
one(P + 'orders.help', 'With %s you say the same to all of them.', 'Con %s se lo dices a toda la compañía.')
one(P + 'trip', 'Expedition…', 'Expedición…')
one(P + 'trip.hint', 'Send them out for wood, ore, food… You see how long it takes before they leave.', 'A por madera, mineral, comida… Antes de que se vaya ves cuánto tarda.')
one(P + 'fights', 'In a fight', 'En una pelea')
one(P + 'stance.0', 'Goes for whatever threatens you.', 'Va a por todo lo que os amenace.')
one(P + 'stance.1', 'Only strikes back at whoever attacks you.', 'Solo responde a quien os ataque.')
one(P + 'stance.2', 'Raises a hand against nobody.', 'No le levanta la mano a nadie.')
one(P + 'habits', 'On their own', 'Por su cuenta')
one(P + 'light', 'Puts torches', 'Pone antorchas')
one(P + 'pick', 'Picks things up', 'Recoge del suelo')

# ---- expeditions
one(T + 'title', 'Expedition', 'Expedición')
one(T + 'search', 'What do you need?', '¿Qué te hace falta?')
one(T + 'nothing', 'Nothing like that is out there.', 'De eso no hay por ahí.')
for k, en, es in (('wood', 'Wood', 'Madera'), ('stone', 'Stone and earth', 'Piedra y tierra'), ('ore', 'Minerals', 'Minerales'), ('field', 'Food and fields', 'Comida y campo'), ('game', 'Hunting and animals', 'Caza y animales'), ('sea', 'From the sea', 'Cosas del mar'), ('nether', 'Nether', 'Nether'), ('aether', 'Aether', 'Éter')): one(T + 'group.' + k, en, es)
one(T + 'who', 'Who goes', 'Quién va')
one(T + 'pick', 'Choose who goes.', 'Elige quién va.')
one(T + 'go', 'Send', 'Que salgan')
one(T + 'go.one', 'Send', 'Que salga')
one(T + 'shut', 'Close', 'Cerrar')
one(T + 'recall', 'Come back', 'Que vuelvan')
one(T + 'time', 'It will take about %s min', 'Tardará unos %s min')
one(T + 'time.many', 'They will take about %s min', 'Tardarán unos %s min')
one(T + 'danger.0', 'No danger.', 'Sin peligro.')
one(T + 'danger.1', 'Little danger: they hardly ever come back wounded.', 'Poco peligro: rara vez vuelven con heridas.')
one(T + 'danger.2', 'Some danger: they may come back wounded and with less.', 'Algo de peligro: pueden volver con heridas y con menos.')
one(T + 'danger.3', 'Dangerous: they will often come back badly wounded and with less.', 'Peligroso: a menudo volverán malheridos y con menos.')
one(T + 'hint.tired', 'Little is left nearby: in a day or two it will be quicker.', 'Cerca ya queda poco: en un día o dos irá más rápido.')
for k, en, es in (('axe', 'a good axe', 'una buena hacha'), ('pickaxe', 'a good pickaxe', 'un buen pico'), ('shovel', 'a good shovel', 'una buena pala'), ('hoe', 'a good hoe', 'una buena azada'), ('blade', 'a good weapon', 'una buena arma')): one(T + 'hint.tool.' + k, f'Quicker with {en} in the pack.', f'Más rápido con {es} en la mochila.')
one(T + 'hint.food', 'Quicker with %s things to eat for each of them.', 'Más rápido si lleva %s cosas de comer cada cual.')
one(T + 'hint.craft.wood', 'Whoever knows about wood takes much less.', 'Quien entiende de madera tarda mucho menos.')
one(T + 'hint.craft.mining', 'Whoever knows about mining takes much less.', 'Quien entiende de minería tarda mucho menos.')
one(T + 'hint.craft.land', 'Whoever knows about the land takes much less.', 'Quien entiende del campo tarda mucho menos.')
one(T + 'hint.more', 'The more of them go, the sooner they are back.', 'Cuanta más gente vaya, antes vuelve.')
one(T + 'hint.level', 'The higher their level, the less they take.', 'Cuanto más nivel tengan, menos tardan.')
one(T + 'tired', 'Little is left nearby: %s %% slower', 'Cerca queda poco: un %s %% más lento')
one(T + 'worker', '%s: level %s', '%s: nivel %s')
one(T + 'tool.0', 'Has no good tool for it', 'No lleva buena herramienta')
one(T + 'tool.1', 'Has a common tool for it', 'Lleva una herramienta corriente')
one(T + 'tool.2', 'Has a very good tool for it', 'Lleva muy buena herramienta')
one(T + 'home.switch', 'Leave it at their house', 'Que lo deje en su casa')
one(T + 'away', '%s %s · back in %s', '%s × %s · vuelve en %s')
one(T + 'away.recall', 'Click to call them back with what there is so far.', 'Pulsa para que vuelva con lo que lleve.')
for k, en, es in (('what', 'That cannot be asked for.', 'Eso no se puede pedir.'), ('nobody', 'Nobody is here who could go.', 'No hay nadie que pueda ir.'), ('long', 'Too long: ask for less, or send more people', 'Demasiado: pide menos o manda a más gente'), ('yours', 'Does not go with you.', 'No va contigo.'),
                  ('away', 'Is away already.', 'Ya está de expedición.'), ('hurt', 'Is wounded.', 'Tiene heridas.'), ('walk', 'Is out for a walk with you.', 'Ha salido a pasear contigo.'), ('young', 'Is too young for that.', 'Es muy joven para eso.'), ('baby', 'Is expecting a baby.', 'Está esperando un bebé.'),
                  ('far', 'Is not here.', 'No está aquí.'), ('busy', 'Is busy.', 'Está con otra cosa.'), ('fight', 'Is in a fight.', 'Está peleando.')): one(T + 'not.' + k, en, es)
for k, en, es in (('yours', 'no', 'no'), ('away', 'away', 'fuera'), ('hurt', 'wounded', 'con heridas'), ('walk', 'walking', 'de paseo'), ('young', 'too young', 'muy joven'), ('baby', 'expecting', 'espera bebé'), ('far', 'not here', 'no está aquí'), ('busy', 'busy', 'ocupación'), ('fight', 'fighting', 'peleando')): one(T + 'no.' + k, en, es)
many(T + 'bye', ("I'm off, then. See you later!", 'Pues me voy. ¡Hasta luego!'), ('Leave it to me.', 'Déjalo de mi cuenta.'), ("I'll be back before you miss me.", 'Vuelvo antes de que me eches de menos.'))
many(T + 'bye.many', ("We're off. Take care!", 'Nos vamos. ¡Cuídate!'), ('Come on, the sooner we go the sooner we are back.', 'Venga, cuanto antes salgamos, antes volvemos.'), ('Leave it to us.', 'Déjalo de nuestra cuenta.'))
one(T + 'back', 'Here I am. I bring %s × %s.', '¡Ya estoy aquí! Traigo %s × %s.')
one(T + 'back.hurt', 'It got ugly out there. I bring %s × %s.', 'La cosa se puso fea. Traigo %s × %s.')
one(T + 'back.nothing', "I'm back. There was no time to bring anything.", 'Ya he vuelto. No me ha dado tiempo a traer nada.')
one(T + 'home', '%s × %s: all of it is in the chests of my house.', '%s × %s: está todo en los cofres de mi casa.')
one(T + 'home.some', '%s × %s: not all of it fitted in my chests, I carry the rest.', '%s × %s: no cabía todo en mis cofres, el resto lo llevo encima.')
one(T + 'home.none', 'There was no room at home: I carry the %s × %s.', 'En casa no había sitio: llevo encima %s × %s.')
one(T + 'where', 'Expedition · %2$s:%3$s', 'Expedición · %2$s:%3$s')
one(B + 'state.8', 'Away', 'De expedición')
one(B + 'state.away', 'expedition · %s', 'expedición · %s')
one(B + 'state.away.back', 'expedition · on the way back', 'expedición · ya vuelve')
one('gui.dragon_realms.saga.free.hint', 'They choose by themselves. It can be changed in their window, under «Abilities».', 'Elige por su cuenta. Se cambia en su ventana, en «Habilidades».')
one('gui.dragon_realms.saga.chosen.hint', 'You choose: click on what is lit.', 'Eliges tú: pulsa lo que esté iluminado.')

# ---- what the relics do when somebody else wears them: the same figures, in the same order, as in the texts of Dragon Relics
for k, en, es in (
        ('deep_voice', 'A scream of %1$s damage that goes through walls, slows and weakens.', 'Da un grito de %1$s de daño que atraviesa paredes, frena y debilita.'),
        ('dragon_mantle', 'Roars: enemies flee for %1$s seconds, and all of you strike harder.', 'Ruge: los enemigos huyen %1$s segundos y vosotros pegáis más fuerte.'),
        ('dread_crown', '%1$s ghost swords circle around and strike for %2$s.', '%1$s espadas fantasma giran alrededor y atacan solas: %2$s de daño.'),
        ('earth_belt', 'The ground bursts all around: %1$s damage, and cracks armour.', 'La tierra revienta alrededor: %1$s de daño, y agrieta armaduras.'),
        ('fire_belt', 'Breathes fire like a dragon: five waves of %1$s damage.', 'Escupe fuego como un dragón: cinco oleadas de %1$s de daño.'),
        ('gorgon_medallion', 'Turns those in front to stone for %1$s seconds.', 'Paraliza %1$s segundos a todo lo que tiene delante.'),
        ('ice_belt', 'Spikes of ice all around: %1$s damage, and holds them there.', 'Púas de hielo alrededor: %1$s de daño, y los deja atrapados.'),
        ('lightning_belt', 'Turns into lightning and goes through them: %2$s damage.', 'Se convierte en rayo y los atraviesa: %2$s de daño.'),
        ('plant_belt', 'For 6 seconds a garden heals all of you by %1$s and holds enemies.', 'Durante 6 segundos un jardín os cura %1$s y enreda a los enemigos.'),
        ('rain_gloves', 'Twenty arrows of light fall on them: %1$s damage each.', 'Veinte flechas de luz caen sobre ellos: %1$s de daño cada una.'),
        ('ram_horns', 'Charges ahead: %1$s damage to all in the way.', 'Embiste hacia delante: %1$s de daño a quien se cruce.'),
        ('siren_tear', 'For %1$s seconds the creatures around fight each other.', 'Durante %1$s segundos las criaturas de alrededor se pelean entre ellas.'),
        ('water_belt', 'A wave of %1$s damage pushes them away and heals all of you by %2$s.', 'Una ola de %1$s de daño los aparta y a vosotros os cura %2$s.'),
        ('wind_anklets', 'Shoots off up to %1$s blocks away.', 'De un impulso llega hasta %1$s bloques más allá.'),
        ('wind_belt', 'A burst of air pushes everybody away: %1$s damage.', 'Una explosión de aire aparta a todos: %1$s de daño.'),
        ('blood_vial', 'Pays with some health: for 8 seconds strikes %1$s harder.', 'Paga con algo de vida: 8 segundos pegando un %1$s más.'),
        ('hook_bracelet', 'Pulls in whoever shoots from afar, up to %1$s blocks away.', 'Trae de un tirón a quien dispara de lejos, hasta %1$s bloques.'),
        ('hourglass', 'About to fall, goes back to where and how it was %1$s seconds ago.', 'Si está a punto de caer, vuelve a como estaba hace %1$s segundos.'),
        ('shadow_cape', 'About to fall, vanishes for %1$s seconds.', 'Si está a punto de caer, desaparece %1$s segundos.')): one(G + 'relic.' + k, en, es)
