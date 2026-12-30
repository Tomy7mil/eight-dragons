"""Texts of the package saga: levels, crafts, knacks, feats, bouts, lessons and the sheet of people. Lines are said by men and women alike."""
TEXTS = {}


def put(prefix, **keys):
    for k, v in keys.items(): TEXTS[f'{prefix}.{k.replace("__", ".")}'] = v


def many(key, *pairs):
    """key.0, key.1...: one of them is picked"""
    for i, (en, es) in enumerate(pairs): TEXTS[f'{key}.{i}'] = (en, es)


def both(key, en, m, f): TEXTS[key], TEXTS[key + '.f'] = (en, m), (en, f)


# ---- crafts, and what teaches them
C = 'craft.dragon_realms'
for k, en, es, ten, tes in (
        ('blade', 'Blade', 'Acero', 'Learnt by fighting hand to hand.', 'Se aprende peleando cuerpo a cuerpo.'),
        ('shield', 'Shield', 'Escudo', 'Learnt by standing in front of the others.', 'Se aprende dando la cara por los demás.'),
        ('bow', 'Bow', 'Arco', 'Learnt by hunting and shooting.', 'Se aprende cazando y disparando.'),
        ('magic', 'Magic', 'Magia', 'Learnt from books and from every spell.', 'Se aprende en los libros y con cada hechizo.'),
        ('faith', 'Faith', 'Fe', 'Learnt by praying and by healing.', 'Se aprende rezando y curando.'),
        ('shadow', 'Shadow', 'Sombra', 'Learnt where nobody looks.', 'Se aprende donde nadie mira.'),
        ('mining', 'Mining', 'Minería', 'Learnt pickaxe in hand.', 'Se aprende pico en mano.'),
        ('wood', 'Wood', 'Madera', 'Learnt in the forest, axe in hand.', 'Se aprende en el bosque, hacha en mano.'),
        ('land', 'Land', 'Campo', 'Learnt from the soil, the animals and the stove.', 'Se aprende de la tierra, los animales y los fogones.'),
        ('forge', 'Forge', 'Forja', 'Learnt between the fire and the anvil.', 'Se aprende entre el fuego y el yunque.'),
        ('trade', 'Trade', 'Comercio', 'Learnt by buying, selling and talking.', 'Se aprende comprando, vendiendo y hablando.'),
        ('road', 'Road', 'Camino', 'Learnt by travelling.', 'Se aprende viajando.')):
    TEXTS[f'{C}.{k}'], TEXTS[f'{C}.{k}.learns'] = (en, es), (ten, tes)

for k, en, es in (('farming', 'the fields', 'los campos'), ('herding', 'its herds', 'el ganado'), ('lumber', 'wood', 'la madera'), ('mining', 'the mines', 'las minas'), ('craft', 'its workshops', 'sus talleres'), ('trade', 'trade', 'el comercio'),
                  ('hunting', 'hunting', 'la caza'), ('holy', 'pilgrims', 'los peregrinos'), ('arms', 'its arms', 'las armas'), ('arcane', 'magic', 'la magia')): TEXTS[f'livelihood.dragon_realms.{k}'] = (en, es)

# ---- how far they have got
for i, (en, m, f) in enumerate((('Beginner', 'Principiante', 'Principiante'), ('Skilled', 'Con oficio', 'Con oficio'), ('Expert', 'Experto', 'Experta'), ('Veteran', 'Veterano', 'Veterana'), ('Master', 'Maestro', 'Maestra'), ('Legend', 'Leyenda', 'Leyenda'))): both(f'saga.dragon_realms.rank.{i}', en, m, f)

# ---- knacks
K = 'knack.dragon_realms'
for k, en, es, wen, wes in (
        ('swordplay', 'Swordplay', 'Esgrima', 'Blows do %s %% more damage.', 'Sus golpes hacen un %s %% más de daño.'),
        ('hardy', 'Hardened', 'Piel curtida', '%s %% more health.', 'Un %s %% más de vida.'),
        ('charge', 'Charge', 'Carga', 'Runs at the enemy and hits with %s %% of a blow, throwing them back. It goes straight ahead: step aside.', 'Embiste al enemigo con un %s %% de un golpe y lo lanza hacia atrás. Va en línea recta: basta con apartarse.'),
        ('keen', 'Keen edge', 'Filo certero', '%s %% more critical hits.', 'Un %s %% más de golpes críticos.'),
        ('bold', 'Cold blood', 'Sangre fría', '%s %% more courage before running away.', 'Aguanta un %s %% más antes de salir corriendo.'),
        ('sweep', 'Sweep', 'Barrido', 'A blow all around, for %s %% of a normal one.', 'Un tajo en círculo que da a todos los de alrededor con un %s %% de un golpe.'),
        ('flurry', 'Flurry of steel', 'Ráfaga de acero', 'Three blows in a row, %s %% each.', 'Tres golpes seguidos, cada uno del %s %%.'),
        ('wall', 'Wall', 'Muro', 'Parries %s %% of the blows and takes less than half of them.', 'Para el %s %% de los golpes y solo encaja la mitad.'),
        ('plated', 'Plated', 'Blindaje', '%s %% more armour.', 'Un %s %% más de armadura.'),
        ('bash', 'Shield bash', 'Golpe de escudo', 'Throws the enemy back and slows them for %s seconds.', 'Empuja al enemigo con el escudo y lo frena %s segundos.'),
        ('steadfast', 'Steadfast', 'Inamovible', '%s %% more health.', 'Un %s %% más de vida.'),
        ('taunt', 'Taunt', 'Provocación', 'Draws the monsters that go for others and takes less damage for %s seconds.', 'Atrae a los monstruos que van a por otros y recibe menos daño durante %s segundos.'),
        ('bulwark', 'Bulwark', 'Baluarte', 'Everybody around takes less damage for %s seconds.', 'Todos los suyos de alrededor reciben menos daño durante %s segundos.'),
        ('marksman', 'Marksmanship', 'Puntería', 'Arrows do %s %% more damage.', 'Sus flechas hacen un %s %% más de daño.'),
        ('fleet', 'Fleet of foot', 'Pies ligeros', '%s %% faster.', 'Corre un %s %% más.'),
        ('double_shot', 'Double shot', 'Doble disparo', 'Two arrows in a row, %s %% each.', 'Dos flechas seguidas, cada una del %s %%.'),
        ('eagle', 'Eagle eye', 'Ojo de halcón', '%s %% more critical hits.', 'Un %s %% más de golpes críticos.'),
        ('power_shot', 'Piercing arrow', 'Flecha certera', 'Draws the bow to the limit: one arrow worth %s %%.', 'Tensa el arco al máximo: una sola flecha del %s %%.'),
        ('volley', 'Rain of arrows', 'Lluvia de flechas', '%s arrows fall on a red circle some moments after it shows.', 'Marca un círculo rojo en el suelo y, un momento después, caen en él %s flechas.'),
        ('arcane', 'Arcane lore', 'Saber arcano', 'Spells do %s %% more damage.', 'Sus hechizos hacen un %s %% más de daño.'),
        ('focus', 'Focus', 'Concentración', 'Attacks and casts %s %% faster.', 'Ataca y lanza hechizos un %s %% más rápido.'),
        ('nova', 'Arcane wave', 'Onda arcana', 'Pushes everybody around away, for %s %% of a blow.', 'Aparta a todos los de alrededor con un %s %% de un golpe.'),
        ('adept', 'Adept', 'Iniciación', 'Spells do %s %% more damage.', 'Sus hechizos hacen un %s %% más de daño.'),
        ('ward', 'Ward', 'Égida', 'Gives %s extra hearts to whoever needs them most.', 'Da %s corazones de más a quien peor lo está pasando.'),
        ('storm', 'Tempest', 'Tempestad', 'A sign on the ground, and then the sky falls on it. %s %% stronger than an ordinary spell.', 'Dibuja un sello en el suelo y el cielo cae sobre él. Un %s %% más fuerte que un hechizo corriente.'),
        ('mending', 'Healing hands', 'Manos que curan', 'Heals %s %% more.', 'Cura un %s %% más.'),
        ('grace', 'Grace', 'Gracia', 'Their own wounds close %s %% faster.', 'Sus heridas se cierran un %s %% más rápido.'),
        ('smite', 'Smite', 'Castigo', 'A light falls on a circle that shows before: %s %% of a blow, and half as much again to the undead.', 'Una luz cae en un círculo que se ve antes: un %s %% de un golpe, y la mitad más a los no muertos.'),
        ('zeal', 'Zeal', 'Fervor', '%s %% more courage before running away.', 'Aguanta un %s %% más antes de salir corriendo.'),
        ('blessing', 'Blessing', 'Bendición', 'Strength for everybody around for %s seconds.', 'Fuerza para todos los suyos durante %s segundos.'),
        ('circle', 'Circle of healing', 'Círculo de curación', 'Heals %s of health every second to whoever stands in it, for five seconds.', 'Durante cinco segundos cura %s de vida por segundo a quien esté dentro.'),
        ('quiet', 'Stealth', 'Sigilo', 'Notices and is noticed less; blows from behind are worth up to %s %% more.', 'Pasa inadvertido, y sus golpes por la espalda valen hasta un %s %% más.'),
        ('nimble', 'Nimble', 'Cintura de anguila', 'Dodges %s %% of the blows.', 'Esquiva el %s %% de los golpes.'),
        ('throw', 'Thrown knife', 'Cuchillo arrojadizo', 'Throws a knife from afar, for %s %% of a blow.', 'Lanza un cuchillo desde lejos con un %s %% de un golpe.'),
        ('poisoner', 'Poisoned blade', 'Hoja envenenada', 'One blow of every so many poisons: %s %%.', 'El %s %% de sus golpes envenena.'),
        ('step', 'Shadow step', 'Paso de sombra', 'Vanishes in smoke, comes out behind the enemy and, a moment later, strikes with %s %%.', 'Se esfuma, aparece a la espalda del enemigo y, un instante después, golpea con un %s %%.'),
        ('smoke', 'Smoke', 'Cortina de humo', 'When badly hurt: blinds those around, runs and gets %s %% of the health back.', 'Si va malherido, ciega a los de alrededor, se escabulle y recupera un %s %% de vida.'),
        ('digger', 'Digger', 'Buen pico', 'Digs %s %% faster.', 'Pica un %s %% más rápido.'),
        ('stout', 'Broad back', 'Espalda ancha', '%s %% more health.', 'Un %s %% más de vida.'),
        ('vein', 'Nose for ore', 'Olfato para la veta', '%s %% more comes out of the same work.', 'Le cunde el trabajo un %s %% más.'),
        ('deepborn', 'Child of the rock', 'Sangre de roca', '%s %% more armour.', 'Un %s %% más de armadura.'),
        ('gems', 'Eye for gems', 'Ojo para las gemas', 'Gets %s %% more for what is sold.', 'Saca un %s %% más por lo que vende.'),
        ('feller', 'Feller', 'Buen hacha', 'Fells trees %s %% faster.', 'Tala un %s %% más rápido.'),
        ('axehand', "Woodcutter's arm", 'Brazo de leñador', 'Blows do %s %% more damage.', 'Sus golpes hacen un %s %% más de daño.'),
        ('carpenter', 'Carpentry', 'Carpintería', 'What they make is %s %% better.', 'Lo que fabrica sale un %s %% mejor.'),
        ('woodsman', 'Forest folk', 'Gente del bosque', 'Moves unseen; blows from behind are worth up to %s %% more.', 'Sabe moverse sin que se note, y por la espalda pega hasta un %s %% más.'),
        ('harvest', 'Good harvest', 'Buena cosecha', '%s %% more comes out of the same work.', 'Le cunde el trabajo un %s %% más.'),
        ('hearty', 'Hearty', 'Salud de roble', '%s %% more health.', 'Un %s %% más de vida.'),
        ('husbandry', 'Good hand', 'Buena mano', 'Beasts and people take to them %s %% more.', 'Cae un %s %% mejor a la gente y a los animales.'),
        ('herbs', 'Remedies', 'Remedios de la abuela', 'Heals %s %% more.', 'Cura un %s %% más.'),
        ('larder', 'Full larder', 'Despensa llena', 'Carries %s %% more.', 'Carga con un %s %% más.'),
        ('smithing', 'Smithing', 'Herrería', 'What they make is %s %% better.', 'Lo que fabrica sale un %s %% mejor.'),
        ('hammerarm', 'Hammer arm', 'Brazo de martillo', 'Blows do %s %% more damage.', 'Sus golpes hacen un %s %% más de daño.'),
        ('armourer', 'Armourer', 'Armas y corazas', '%s %% more armour.', 'Un %s %% más de armadura.'),
        ('grindstone', 'Grindstone', 'Piedra de afilar', '%s %% more critical hits.', 'Un %s %% más de golpes críticos.'),
        ('masterwork', 'Masterwork', 'Obra maestra', 'What they make is %s %% better.', 'Lo que fabrica sale un %s %% mejor.'),
        ('haggler', 'Haggling', 'Regateo', 'Gets %s %% more for what is sold.', 'Saca un %s %% más por lo que vende.'),
        ('tongue', 'Silver tongue', 'Labia', 'People take to them %s %% more.', 'Cae un %s %% mejor a la gente.'),
        ('purse', 'Deep purse', 'Bolsa honda', 'Carries %s %% more.', 'Carga con un %s %% más.'),
        ('contacts', 'Contacts', 'Buenos contactos', 'Learns %s %% faster.', 'Aprende un %s %% más rápido.'),
        ('magnate', 'Magnate', 'Olfato para el negocio', 'Gets %s %% more for what is sold.', 'Saca un %s %% más por lo que vende.'),
        ('wayfarer', 'Wayfarer', 'Buenas piernas', 'Gets %s %% further in a day.', 'Llega un %s %% más lejos en un día.'),
        ('mule', 'Strong as a mule', 'Fuerza de mula', 'Carries %s %% more.', 'Carga con un %s %% más.'),
        ('captain', 'Leadership', 'Don de mando', 'Can lead a group %s %% larger.', 'Puede guiar a un grupo un %s %% mayor.'),
        ('camper', 'Camp craft', 'Maña para acampar', 'Their own wounds close %s %% faster.', 'Sus heridas se cierran un %s %% más rápido.'),
        ('veteran', 'Seen it all', 'Muchas leguas', 'Learns %s %% faster.', 'Aprende un %s %% más rápido.')): TEXTS[f'{K}.{k}'], TEXTS[f'{K}.{k}.what'] = (en, es), (wen, wes)

# ---- what they shout
F = 'feat.dragon_realms'
many(F + '.charge', ('Out of my way!', '¡Aparta!'), ('Here I come!', '¡Allá voy!'), ('Charge!', '¡A la carga!'))
many(F + '.sweep', ('Back, all of you!', '¡Atrás todos!'), ('There is enough for everybody!', '¡Hay para todos!'))
many(F + '.flurry', ('Try to stop this!', '¡A ver si paras esto!'), ('One, two and three!', '¡Una, dos y tres!'))
many(F + '.bash', ('Off with you!', '¡Fuera de aquí!'), ('Eat my shield!', '¡Toma escudo!'))
many(F + '.taunt', ('Over here, you beast!', '¡Aquí, bestia!'), ('Look at me!', '¡Eh, mírame a mí!'), ('Leave them alone!', '¡Déjalos en paz!'))
many(F + '.bulwark', ('Behind me!', '¡Detrás de mí!'), ('Hold on, all together!', '¡Aguantad, todos juntos!'))
many(F + '.double_shot', ('Two for one!', '¡Dos por una!'), ('And there goes another!', '¡Y ahí va otra!'))
many(F + '.power_shot', ('This one goes home...', 'Esta va a dar...'), ('Hold your breath...', 'Aguanta la respiración...'))
many(F + '.volley', ('Mind your heads!', '¡Cuidado con las cabezas!'), ("It's going to rain!", '¡Va a llover!'))
many(F + '.nova', ('Away from me!', '¡Lejos de mí!'), ('Enough!', '¡Basta!'))
many(F + '.ward', ('I have you covered!', '¡Te cubro!'), ('Nothing will touch you.', 'No te van a tocar.'))
many(F + '.storm', ('May the sky fall!', '¡Que caiga el cielo!'), ('Look up!', '¡Mira arriba!'))
many(F + '.smite', ('Feel the light!', '¡Que caiga la luz!'), ('You asked for it!', '¡Tú lo has querido!'))
many(F + '.blessing', ('Courage, my friends!', '¡Ánimo, amigos!'), ('We are not alone!', '¡No estamos solos!'))
many(F + '.circle', ('Come close, I will heal you!', '¡Acercaos, que os curo!'), ('Into the circle!', '¡Al círculo!'))
many(F + '.throw', ('Catch!', '¡Cógela!'), ('Do not move...', 'No te muevas...'))
many(F + '.step', ('Now you see me...', 'Ahora me ves...'), ('Behind you.', 'Detrás de ti.'))
many(F + '.smoke', ('Until next time!', '¡Hasta otra!'), ('Look, a dragon!', '¡Mira, un dragón!'))

# ---- friendly bouts
B = 'bout.dragon_realms'
put(B, begin=('First to %s touches. Nobody gets hurt.', 'Gana quien toque %s veces. Nadie se hace daño.'), score=('You %s – %s', 'Tú %s – %s'),
    over__won=('You won the bout %s to %s against %s.', 'Has ganado el combate por %s a %s a %s.'), over__lost=('You lost the bout %s to %s against %s. Next time.', 'Has perdido el combate por %s a %s contra %s. Otra vez será.'), over__draw=('The bout ends %s to %s against %s.', 'El combate queda en %s a %s contra %s.'))
many(B + '.won', ('And touched! Good bout.', '¡Y tocado! Buen combate.'), ('You lower your guard too much.', 'Bajas mucho la guardia.'), ('Today it was my turn.', 'Hoy me tocaba a mí.'))
many(B + '.lost', ('You got me! Very good.', '¡Me has pillado! Muy bien.'), ('How did you do that?', '¿Cómo has hecho eso?'), ('I will ask for a rematch.', 'Quiero la revancha.'))
many(B + '.draw', ('We leave it there.', 'Lo dejamos aquí.'), ('That is enough for today.', 'Por hoy ya vale.'))

# ---- the window
M = 'mentor.dragon_realms'
put(M, sheet=('Look at their sheet', 'Ver su ficha'), poor=('You do not have that much.', 'No llevas tanto encima.'),
    lesson=('A lesson: %s', 'Pedir una lección: %s'), lesson__price=('%s em. · %s xp', '%s esm. · %s de exp.'), lesson__free=('Free · %s xp', 'Gratis · %s de exp.'),
    lesson__again=('Not twice a day', 'Hoy ya te ha enseñado'), lesson__enough=('Enough for today', 'Por hoy ya está bien'), lesson__stay=('Stay close and watch', 'Quédate cerca y fíjate'), lesson__gone=('You walked away: the lesson is over', 'Te has ido: se acabó la lección'),
    lesson__done=('%s has taught you something about %s: “%s”', '%s te ha enseñado algo de %s: «%s»'),
    bout=('A friendly bout', 'Un combate amistoso'), bout__hint=('First to %s touches', 'A %s toques'), bout__hurt=('They are hurt', 'Tiene heridas'),
    advice=('Teach them: %s', 'Enseñarle lo que sabes: %s'), advice__hint=('They will thank you', 'Te lo agradecerá'), advice__again=('Not twice a day', 'Hoy ya le has enseñado'),
    arms__hint=('They will use it', 'Lo usará de verdad'),
    story__level=('%s. What they do best: %s.', '%s. Lo que mejor se le da: %s.'), story__stranger=('You hardly know each other. Talk, help and share a little of your time, and there will be more to tell.', 'Apenas os conocéis. Habla, ayuda y dedícale algo de tiempo, y habrá más que contar.'),
    story__second=('They also know something about %s.', 'También entiende de %s.'), story__like=('What they are like: %s.', 'Su carácter: %s.'), story__gift=('They keep your present: %s.', 'Conserva tu regalo: %s.'))
both(M + '.story.home', 'Lives in %s, a place that lives from %s.', 'Vive en %s, un sitio que vive de %s.', 'Vive en %s, un sitio que vive de %s.')
both(M + '.story.road', 'Has no home but the road.', 'No tiene más casa que el camino.', 'No tiene más casa que el camino.')
both(M + '.story.level', '%s. What they do best: %s.', '%s. Lo que mejor se le da: %s.', '%s. Lo que mejor se le da: %s.')
both(M + '.story.top', 'Has given nearly all that was in them; from here on every step costs a lot.', 'Ya ha sacado casi todo lo que llevaba dentro; a partir de aquí, cada paso cuesta mucho.', 'Ya ha sacado casi todo lo que llevaba dentro; a partir de aquí, cada paso cuesta mucho.')
both(M + '.story.near', 'Not far from the best that is in them.', 'Le falta poco para dar lo mejor de sí.', 'Le falta poco para dar lo mejor de sí.')
both(M + '.story.far', 'Still has a lot to learn, and the will to do it.', 'Aún tiene mucho que aprender, y ganas no le faltan.', 'Aún tiene mucho que aprender, y ganas no le faltan.')
both(M + '.story.legend', 'Has what it takes to become a legend.', 'Tiene madera de leyenda.', 'Tiene madera de leyenda.')
many(M + '.lesson.begin', ('Come closer and do not miss a thing.', 'Acércate y no pierdas detalle.'), ('Look at the hands, not at me.', 'Fíjate en las manos, no en mí.'), ('I will show it once. Well, twice.', 'Lo enseño una vez. Bueno, dos.'))
many(M + '.bout.yes', ('On guard!', '¡En guardia!'), ("Let's see what you can do.", 'A ver qué sabes hacer.'), ('Gently, eh?', 'Sin hacernos daño, ¿eh?'))
many(M + '.advice.thanks', ('So that was it! Thank you.', '¡Así que era eso! Gracias.'), ('I had never seen it that way.', 'Nunca lo había visto así.'), ('I will practise it tonight.', 'Esta noche lo practico.'))
many(M + '.arms.thanks', ('For me? I have never had anything like this!', '¿Para mí? ¡Nunca he tenido nada igual!'), ('I will take good care of it. Thank you.', 'Lo cuidaré como oro en paño. Gracias.'), ('With this I will sleep better.', 'Con esto voy a dormir mucho mejor.'))
T = M + '.tip.'
many(T + 'blade', ('After three or four good blows, step back: they will all want their turn.', 'Tras tres o cuatro golpes buenos, da un paso atrás: ahora les toca a ellos.'), ('Whoever charges goes straight ahead. One step to the side is enough.', 'Quien carga va en línea recta. Basta con un paso a un lado.'))
many(T + 'shield', ('A shield is lifted before the blow, not after it.', 'El escudo se levanta antes del golpe, no después.'), ('With your back to the wall nobody gets behind you.', 'Con la espalda en la pared nadie se te pone detrás.'))
many(T + 'bow', ('Aim where they are going to be, not where they are.', 'Apunta adonde va a estar, no adonde está.'), ('From higher up everything is easier.', 'Desde lo alto todo es más fácil.'))
many(T + 'magic', ('Water against fire, fire against ice, ice against water.', 'Agua contra el fuego, fuego contra el hielo, hielo contra el agua.'), ('When a sign shows on the ground, get out first and ask later.', 'Si sale un sello en el suelo, primero sal y luego pregunta.'))
many(T + 'faith', ('By an altar of your faith, a prayer is worth half as much again.', 'Junto a un altar de tu fe, una oración vale la mitad más.'), ('Nobody is beyond forgiveness; some only need more time.', 'Nadie queda sin perdón; a algunos solo les hace falta más tiempo.'))
many(T + 'shadow', ('Crouch, behind them, and no hurry.', 'Agachado, por detrás y sin prisa.'), ('What nobody sees, nobody tells.', 'Lo que nadie ve, nadie lo cuenta.'))
many(T + 'mining', ('Never dig straight down.', 'Nunca piques justo debajo de tus pies.'), ('Where there is lava, there are often diamonds. And the other way round.', 'Donde hay lava suele haber diamantes. Y al revés.'))
many(T + 'wood', ('Plant one for every one that you fell.', 'Planta uno por cada uno que tales.'), ('Look at how the tree leans before the first blow.', 'Mira hacia dónde se inclina antes del primer hachazo.'))
many(T + 'land', ('Water four steps away is enough for the soil.', 'Con agua a cuatro pasos, la tierra tiene bastante.'), ('Whoever sleeps and eats well fights twice as well.', 'Quien duerme y come bien pelea el doble de bien.'))
many(T + 'forge', ('Mend it before it breaks: it is cheaper.', 'Arréglalo antes de que se rompa: sale más barato.'), ('Good steel is tempered without haste.', 'El buen acero se templa sin prisa.'))
many(T + 'trade', ('On market days everything is cheaper.', 'Los días de mercado todo está más barato.'), ('Greet people first and ask for the price later.', 'Primero se saluda y luego se pregunta el precio.'))
many(T + 'road', ('Set out at dawn and be under a roof by nightfall.', 'Sal al amanecer y que la noche te pille bajo techo.'), ('Where two roads cross there is often an inn.', 'Donde se cruzan dos caminos suele haber una venta.'))

# ---- what one sees them do for each other
Y = 'yard.dragon_realms'
many(Y + '.spar.begin', ('On guard! With wood, eh?', '¡En guardia! Con madera, ¿eh?'), ('Come on, a few rounds.', 'Venga, unos asaltos.'), ('Last time you were lucky.', 'La última vez tuviste suerte.'))
many(Y + '.lesson.begin', ('Come here, I will show you something.', 'Ven, que te enseño una cosa.'), ('Watch closely: like this.', 'Fíjate bien: así.'), ('First you look, then you try.', 'Primero miras y luego pruebas.'))
many(Y + '.lesson.ask', ('And why like that?', '¿Y por qué así?'), ('Slower, please!', '¡Más despacio, por favor!'), ('Ah... I think I see it.', 'Ah... creo que ya lo veo.'))
many(Y + '.lesson.again', ('Now you.', 'Ahora tú.'), ('Without fear. Once more.', 'Sin miedo. Otra vez.'), ('The elbow, lower.', 'Ese codo, más bajo.'))
many(Y + '.lesson.done', ('I have got it!', '¡Ya me sale!'), ('Look, look! Did you see that?', '¡Mira, mira! ¿Lo has visto?'), ('Thank you. I owe you one.', 'Gracias. Te debo una.'))
many(Y + '.drill.begin', ('Fall in! Arms up!', '¡A formar! ¡Armas arriba!'), ('All together: one, two!', '¡Todos a una: uno, dos!'))
many(Y + '.drill.again', ('Stronger! The rats are laughing!', '¡Más fuerte, que se ríen las ratas!'), ('Straight back! Again!', '¡Esa espalda recta! ¡Otra vez!'))
many(Y + '.drill.done', ('Enough. Tomorrow, more.', 'Basta por hoy. Mañana, más.'), ('Not bad. Not good either.', 'No está mal. Tampoco bien.'))
many(Y + '.smith.begin', ('Give it to me, this is nothing.', 'Trae, que esto no es nada.'), ('With this edge you could not cut butter.', 'Con este filo no cortas ni mantequilla.'), ('Stand back, sparks will fly.', 'Aparta, que saltan chispas.'))
many(Y + '.smith.mend', ('Like new. Until the next time.', 'Como nueva. Hasta la próxima.'), ('Done. Take better care of it.', 'Listo. Y cuídala un poco.'))
many(Y + '.smith.new', ('This one is worthy of you.', 'Esta sí que está a tu altura.'), ('You had outgrown the old one.', 'La vieja se te había quedado pequeña.'), ('My best work this week.', 'Lo mejor que me ha salido esta semana.'))
many(Y + '.enchant.begin', ('Hold still. It tickles.', 'No te muevas. Hace cosquillas.'), ('Do not breathe on it.', 'No le eches el aliento.'))
many(Y + '.enchant.done', ('It shines!', '¡Cómo brilla!'), ('It weighs nothing now!', '¡Si ahora no pesa nada!'), ('And this does not explode, does it?', '¿Y esto no explota, no?'))

# ---- the sheet
G = 'gui.dragon_realms.saga'
put(G, level=('Level %s', 'Nivel %s'), tag=('%s §7· level %s', '%s §7· nivel %s'), story=('Story', 'Su historia'), back=('Back', 'Volver'), craft__level=('Level %s in this', 'Nivel %s en esto'), unknown=('You do not know yet', 'Aún no lo sabes'),
    health=('Health', 'Vida'), blow=('Blow', 'Golpe'), armor=('Armour', 'Armadura'), point=('%s point to spend', 'Tiene %s punto por gastar'), points=('%s points to spend', 'Tiene %s puntos por gastar'),
    trust__0=('You hardly know each other', 'Apenas os conocéis'), trust__1=('You know each other a little', 'Os conocéis un poco'), trust__2=('You are friends', 'Sois amigos'),
    feat=('Ability · rank %s of %s', 'Habilidad · rango %s de %s'), passive=('Always · rank %s of %s', 'Siempre · rango %s de %s'), next=('With one more rank:', 'Con un rango más:'), click=('Click to learn it', 'Pulsa para que lo aprenda'), wait=('Needs one more level', 'Le hace falta otro nivel'),
    needs=('Needs %s first', 'Antes necesita %s'), deep=('Needs %s points in this craft (has %s)', 'Pide %s puntos en este oficio (tiene %s)'), secret=('Unknown', 'Desconocido'), secret__what=('Be a better friend of theirs to find out', 'Hazte más amigo suyo para saberlo'),
    how=('Choose any knack with a light around it. One point for each level.', 'Elige cualquier saber con luz alrededor. Hay un punto por nivel.'),
    free=('Chooses alone', 'Elige por su cuenta'), chosen=('You choose', 'Eliges tú'), free__what=('Whether they spend their points themselves, on what they do most, or leave them for you.', 'Si gasta sus puntos por su cuenta, en lo que más practica, o te los deja a ti.'),
    forget=('Forget · %s em.', 'Olvidar · %s esm.'), forget__what=('All points back, to choose again. It costs emeralds.', 'Recupera todos los puntos para elegir de nuevo. Cuesta esmeraldas.'))
TEXTS[G + '.or'] = (' or ', ' o ')
TEXTS['bond.dragon_realms.news.point'] = ('%s has something new to learn (%s). Choose it in their sheet: «Knacks»', '%s puede aprender algo nuevo (%s). Elígelo en su ficha, en «Saberes»')
TEXTS['bond.dragon_realms.saga'] = ('Knacks', 'Saberes')
