"""Texts of the package bond: friends, companions, couples and children. Lines are said by men and women alike, so they avoid whatever changes with who speaks."""
TEXTS = {}
B = 'bond.dragon_realms.'


def one(key, en, es): TEXTS[B + key] = (en, es)


def many(key, *pairs):
    """key.0, key.1...: one of them is picked"""
    for i, (en, es) in enumerate(pairs): TEXTS[f'{B}{key}.{i}'] = (en, es)


TEXTS['key.dragon_realms.orders'] = ('Orders for companions', 'Órdenes a los compañeros')

# ---- on the floor and up again
many('down', ("I can't... get up...", 'No puedo... levantarme...'), ('Over here... please...', 'Aquí... por favor...'), ("Don't leave me here!", '¡No me dejes aquí!'), ('It hurts... give me a hand...', 'Duele... échame una mano...'))
many('risen', ('Thank you. I owe you my life.', 'Gracias. Te debo la vida.'), ("I'm all right. Let's go on.", 'Estoy bien. Sigamos.'), ('For a moment I saw my grandmother.', 'Por un momento he visto a mi abuela.'), ('That was close...', 'Por qué poco...'))
one('helping', 'Helping %s up… %s %%', 'Levantando a %s… %s %%')

# ---- work
many('work.wood', ('Timber! Leave it to me.', '¡A por leña! Déjamelo a mí.'), ('Those trees? Done.', '¿Esos árboles? Hecho.'), ("I'll sharpen the axe.", 'Voy afilando el hacha.'))
many('work.ore', ("Let's see what the rock hides.", 'A ver qué esconde la roca.'), ('I smell metal.', 'Huelo a metal.'), ('Pick in hand!', '¡Pico en mano!'))
many('work.crops', ("Harvest time.", 'Toca cosechar.'), ("I'll pick the ripe ones and sow again.", 'Recojo lo maduro y vuelvo a sembrar.'))
many('work.dig', ('Out of the way, here I go.', 'Aparta, que voy.'), ('That one? Fine.', '¿Eso? Vale.'))
many('work.loot', ("I'll pick it all up.", 'Lo recojo todo.'), ('Nothing stays on the floor.', 'Que no quede nada en el suelo.'))
many('work.cook', ("Let me see what I can make.", 'A ver qué puedo preparar.'), ('Fire, and a bit of patience.', 'Fuego y un poco de paciencia.'))
many('work.done', ('Done! It is in my pack.', '¡Listo! Lo llevo en la mochila.'), ("That's all there was.", 'Eso era todo lo que había.'), ('Finished. What now?', 'Terminado. ¿Y ahora qué?'))
many('work.nothing', ("There is nothing like that around here.", 'Por aquí no hay nada de eso.'), ("I can't find any.", 'No encuentro nada.'))
many('work.full', ("I can't carry any more!", '¡No puedo cargar con más!'), ('My pack is full.', 'Tengo la mochila llena.'))
many('work.left', ('Wait for me!', '¡Espérame!'), ("I'm coming, I'm coming.", 'Ya voy, ya voy.'))
many('work.fire', ('I need a fire or a furnace close by.', 'Necesito un fuego o un horno cerca.'), ('And where do I cook this?', '¿Y dónde cocino yo esto?'))
many('work.fuel', ('There is no coal left.', 'No queda carbón.'), ('I need something to burn.', 'Me falta algo que quemar.'))
many('work.hard', ('This is too hard for my pick.', 'Esto es demasiado duro para mi pico.'), ('I need a better tool for that.', 'Para eso necesito una herramienta mejor.'))
many('work.others', ('That belongs to the people here. Better not.', 'Eso es de la gente de aquí. Mejor no.'), ("I'm not touching what isn't ours.", 'No pienso tocar lo que no es nuestro.'))
# rock, tunnels and whole woods: see Crew. What one says over it, why it ends, and what the player reads
many('work.stone', ("Rock it is. Mind the splinters.", 'Pues a por roca. Ojo con las esquirlas.'), ('Pick in hand!', '¡Pico en mano!'), ('We will leave it as straight as a wall.', 'Va a quedar recto como una pared.'))
many('work.tunnel', ('Straight on, then.', 'Todo recto, pues.'), ('Each to their own line. Off we go!', 'Cada cual a su línea. ¡Vamos!'), ("I'll see you at the other end.", 'Nos vemos al otro lado.'))
many('work.ready', ('There you are, all of it.', 'Listo, ahí lo tienes.'), ('Done! My arms are killing me.', '¡Hecho! Tengo los brazos molidos.'), ('That is that. What next?', 'Esto ya está. ¿Qué más?'))
many('work.made', ('There. A pick to get by with.', 'Listo. Un pico para ir tirando.'), ('I have made myself a pick.', 'Me he hecho un pico.'))
many('work.pick', ('I need a pick. Or three stones and two sticks, and I make one.', 'Necesito un pico. O tres piedras y dos palos, y me lo hago.'), ('With my hands? Give me a pick.', '¿Con las manos? Dame un pico.'))
many('work.built', ('Somebody has built here. I go no further.', 'Aquí hay algo construido. No sigo.'), ('Stop! That is not rock, that is a house.', '¡Alto! Eso no es roca, es obra de alguien.'))
many('work.ruin', ('There are old walls behind this. Better not.', 'Detrás hay muros antiguos. Mejor no.'), ('This leads into some ruin. I leave it here.', 'Esto da a unas ruinas. Lo dejo aquí.'))
many('work.lava', ('Lava! And no stone to stop it up.', '¡Lava! Y no tengo piedra para taparla.'))
many('work.water', ('Water is coming in, and I have no stone to stop it up.', 'Entra agua y no tengo piedra para taparla.'))
many('work.sand', ('It would all come down on us, and I have no stone to shore it up.', 'Se nos vendría todo encima y no tengo piedra para sujetarlo.'))
many('work.gap', ('There is no floor here, and I have no stone left.', 'Aquí no hay suelo y no me queda piedra.'))
many('work.way', ("I can't get there.", 'No llego hasta ahí.'))
many('work.far', ('Too far out for me.', 'Eso ya queda demasiado lejos.'))
many('work.deep', ('We are far in. Point somewhere else, if you want more.', 'Ya estamos muy adentro. Si quieres más, señala otro sitio.'))
many('work.air', ('There is nothing to dig here. Point at some rock.', 'Aquí no hay nada que cavar. Señala una pared de roca.'))
many('work.cave', ('A cave! Eyes open.', '¡Una cueva! Los ojos abiertos.'), ('It is hollow here. Careful.', 'Aquí está hueco. Cuidado.'))
many('work.aside', ('Step aside, or I dig the ground from under you.', 'Aparta, que te quito el suelo.'))
one('work.sum', '%s: %s%s', '%s: %s%s')
one('work.sum.stone', '%s stones.', '%s piedras.')
one('work.sum.tunnel', 'the tunnel is done, %s long, %s high and %s wide.', 'el túnel está hecho: %s de largo, %s de alto y %s de ancho.')
one('work.sum.part', '%s blocks of tunnel, of %s.', '%s bloques de túnel, de %s.')
one('work.sum.wood', '%s logs from %s trees.', '%s troncos de %s árboles.')
one('work.sum.missed', '%s more could not be reached.', 'A otros %s no se podía llegar.')
one('work.sum.ores', '%s ores on the way.', '%s menas por el camino.')
for k, en, es in (('built', 'Somebody has built there.', 'Ahí hay algo construido.'), ('others', 'That land belongs to somebody.', 'Esa tierra es de alguien.'), ('ruin', 'There is a ruin there.', 'Ahí hay unas ruinas.'), ('hard', 'The rock there is too hard.', 'Ahí la roca es demasiado dura.'), ('lava', 'Lava, and nothing to stop it up with.', 'Hay lava, y nada con que taparla.'),
                  ('water', 'Water, and nothing to stop it up with.', 'Hay agua, y nada con que taparla.'), ('sand', 'Sand above, and nothing to hold it with.', 'Hay arena encima, y nada con que sujetarla.'), ('gap', 'No floor, and no stone to make one.', 'No hay suelo, ni piedra para hacerlo.'), ('way', 'There is no way there.', 'No hay por dónde llegar.'),
                  ('far', 'It would be too far away.', 'Quedaría demasiado lejos.'), ('deep', 'That is far enough in for one quarry.', 'La cantera ya está bastante honda.'), ('air', 'Nothing to dig.', 'No hay nada que cavar.'), ('pick', 'No pick left.', 'No queda pico.'), ('full', 'The pack is full.', 'La mochila está llena.'), ('nothing', 'No trees around.', 'No hay árboles alrededor.'), ('done', '', '')):
    one('work.why.' + k, en, es)
for k, en, es in (('around', 'Blocks around', 'A la redonda'), ('stacks', 'Stacks', 'Montones'), ('stacks.0', 'no end', 'sin fin'), ('long', 'Length', 'Largo'), ('high', 'Height', 'Alto'), ('wide', 'Side by side', 'En paralelo'), ('go', 'To work', 'A trabajar'), ('help', '%s or Enter: to work · Wheel: change · Esc: leave it', '%s o Intro: a trabajar · Rueda: cambiar · Esc: dejarlo'), ('keep', 'Defend it', 'A defenderla'), ('help.keep', '%s or Enter: here · Wheel: change · Esc: leave it', '%s o Intro: aquí · Rueda: cambiar · Esc: dejarlo')):
    one('work.panel.' + k, en, es)
# the pick goes where one looks
many('work.mine', ('Pick in hand!', '¡Pico en mano!'), ('That way, then. Mind your eyes.', 'Pues por ahí. Ojo con las esquirlas.'), ('We will leave good steps behind us.', 'Iremos dejando buen paso.'))
many('work.bottom', ('Deeper than this there is only lava and bedrock.', 'Más abajo ya solo hay lava y piedra madre.'))
many('work.lake', ('A lake of lava. Not one step further.', 'Un lago de lava. Ni un paso más.'))
many('work.void', ('There is nothing under this. Nothing at all.', 'Debajo de esto no hay nada. Pero nada.'))
one('work.weak', 'This pick will not take: %s. We leave those in the wall.', 'Con este pico no sale: %s. Eso lo dejamos en la pared.')
one('work.none', 'We have no pick. Give us one, or three stones and two sticks.', 'No tenemos pico. Danos uno, o tres piedras y dos palos.')
one('work.sum.mine.flat', '%s blocks straight on.', '%s bloques en línea recta.')
one('work.sum.mine.down', '%s steps down, to height %s.', '%s escalones hacia abajo, hasta la altura %s.')
one('work.sum.mine.up', '%s steps up, to height %s.', '%s escalones hacia arriba, hasta la altura %s.')
one('work.sum.found', 'They bring %s.', 'Traen %s.')
for k, en, es in (('bottom', 'Deeper there is only lava and bedrock.', 'Más abajo solo hay lava y piedra madre.'), ('void', 'There is nothing below.', 'Debajo no hay nada.'), ('lake', 'There is a lake of lava.', 'Hay un lago de lava.'), ('out', '', '')): one('work.why.' + k, en, es)
for k, en, es in (('zone', 'Blocks around', 'A la redonda'), ('trees', 'Trees', 'Árboles'), ('trees.all', 'All', 'Todos'), ('trees.this', 'Like this one', 'Como este')): one('work.panel.' + k, en, es)
for k, en, es, hen, hes in (('flat', 'Straight on', 'Recto', 'A tunnel, level with your feet', 'Un túnel, a la altura de tus pies'), ('down', 'Straight down', 'Recto hacia abajo', 'Steps round a pillar: nobody falls, and one can walk back up', 'Escalones alrededor de un pilar: nadie se cae y se sube andando'),
                  ('up', 'Straight up', 'Recto hacia arriba', 'Steps round a pillar', 'Escalones alrededor de un pilar'), ('steps_down', 'Stairs down', 'Escalera hacia abajo', 'One block down for each one ahead', 'Un bloque abajo por cada uno que avanzan'), ('steps_up', 'Stairs up', 'Escalera hacia arriba', 'One block up for each one ahead', 'Un bloque arriba por cada uno que avanzan')):
    one('mine.' + k, en, es); one(f'mine.{k}.hint', hen, hes)
for k, en, es in (('to.north', 'to the north', 'hacia el norte'), ('to.south', 'to the south', 'hacia el sur'), ('to.east', 'to the east', 'hacia el este'), ('to.west', 'to the west', 'hacia el oeste'), ('turn', 'Click: turn it', 'Clic: girar'), ('wide', 'Width', 'Ancho'), ('deep', 'Depth', 'Bajar'), ('rise', 'Rise', 'Subir'),
                  ('out', 'to the sky', 'hasta salir'), ('diamonds', 'to the diamonds', 'hasta los diamantes'), ('debris', 'to the debris', 'hasta los escombros'), ('bottom', 'to the bottom', 'hasta el fondo'), ('all', 'All of them', 'Todos'), ('none', 'None', 'Ninguno'), ('stone', 'Stone too', 'Piedra también'),
                  ('taken', 'They take it, with its whole vein', 'Lo sacan, con toda su veta'), ('left', 'They leave it in the wall', 'Lo dejan en la pared'), ('stone.on', 'They keep all the stone', 'Guardan toda la piedra'), ('stone.off', 'They keep one stack for shoring up', 'Solo guardan un montón para tapar huecos')): one('mine.' + k, en, es)
for k, en, es in (('coal', 'Coal', 'Carbón'), ('copper', 'Copper', 'Cobre'), ('iron', 'Iron', 'Hierro'), ('gold', 'Gold', 'Oro'), ('lapis', 'Lapis lazuli', 'Lapislázuli'), ('redstone', 'Redstone', 'Redstone'), ('diamond', 'Diamond', 'Diamante'), ('emerald', 'Emerald', 'Esmeralda'), ('silver', 'Silver', 'Plata'), ('sapphire', 'Sapphire', 'Zafiro'),
                  ('amethyst_cluster', 'Amethyst', 'Amatista'), ('quartz', 'Nether quartz', 'Cuarzo del Nether'), ('netherite_scrap', 'Ancient debris', 'Escombros ancestrales'), ('resonant_vein', 'Resonant vein (Echo)', 'Veta resonante (Eco)'), ('sky_basalt_ore', 'Basalt (Aether)', 'Basalto (Éter)'), ('aetherite_scrap', 'Celestial debris (Aether)', 'Escombros celestes (Éter)')): one('mineral.' + k, en, es)

# a home of one's own
one('house.panel.bed', 'This bed will be theirs.', 'Esta cama será suya.')
one('house.panel.spot', 'Their home will be here. With a bed, better.', 'Su hogar será este sitio. Con una cama, mejor.')
one('house.panel.stay', 'Go and live here', 'Que se quede a vivir')
one('house.panel.note', 'Only write it down', 'Solo apuntarlo')
one('house.taken', 'That bed is already of %s', 'Esa cama ya es de %s')
one('house.nobed', '%s has no bed there yet', '%s aún no tiene cama ahí')
one('house.beds', 'Beds for %s of %s', 'Hay cama para %s de %s')
one('house.others.why', 'Other people live there', 'Ahí vive otra gente')
many('house.others', ('Somebody lives here already.', 'Aquí ya vive alguien.'))
many('house.bedless', ('And my bed? The floor is hard.', '¿Y mi cama? El suelo está duro.'))
many('yes.house', ('A place of my own! I am on my way.', '¡Un sitio para mí! Allá voy.'), ('I will look after it. Come and see me.', 'Cuidaré de todo. Ven a verme.'))
many('yes.house.note', ('I will remember it.', 'Me acordaré.'), ('Good to know that I have a place.', 'Es bueno saber que tengo un sitio.'))
one('news.left.house', '%s goes to live at home', '%s se va a vivir a su casa')
one('page.house', 'At home', 'En su casa')
one('no.room', 'There is no room for them up here', 'Aquí no caben: esperan abajo')

many('work.torches', ('I have no torches left.', 'No me quedan antorchas.'), ('Give me torches, or coal and wood.', 'Dame antorchas, o carbón y madera.'))
for k, en, es in (('none', 'Nothing', 'Nada'), ('wood', 'Felling trees', 'Talando'), ('ore', 'Mining', 'Picando'), ('crops', 'Harvesting', 'Cosechando'), ('dig', 'Digging', 'Cavando'), ('loot', 'Picking things up', 'Recogiendo'), ('cook', 'Cooking', 'Cocinando'), ('stone', 'Quarrying', 'Sacando roca'), ('tunnel', 'Digging a tunnel', 'Cavando un túnel'), ('mine', 'Mining', 'Picando')): one('task.' + k, en, es)

# ---- fighting
many('taunt', ('Hey, over here!', '¡Eh, aquí!'), ('Come and try with me!', '¡Ven a por mí!'), ('You have to get past me first!', '¡Antes tendrás que pasar por encima de mí!'), ('Look at me when I hit you!', '¡Mírame cuando te pego!'))
many('weak', ("I can't take much more!", '¡No aguanto mucho más!'), ('Cover me!', '¡Cúbreme!'), ('I need a moment!', '¡Necesito un respiro!'))
many('potion', ('Drink this, quick!', '¡Bébete esto, rápido!'), ('Here, take it!', '¡Toma, cógela!'), ("Don't you dare die on me!", '¡Ni se te ocurra morirte!'))
many('fight', ('This one is mine!', '¡Este es mío!'), ('To arms!', '¡A las armas!'), ('Together!', '¡Todos a una!'), ('Here they come!', '¡Ahí vienen!'), ("I've got your back!", '¡Te cubro la espalda!'))
many('big', ("That's a big one. Mind the floor!", 'Menudo bicho. ¡Ojo con el suelo!'), ("Don't stand still!", '¡No te quedes quieto en un sitio!'), ('If we fall, we fall together!', '¡Si caemos, caemos juntos!'))
one('behind.creeper', 'Creeper behind you!', '¡Creeper detrás!')
one('behind', '%s behind you!', '¡%s detrás de ti!')
many('hurt', ("You're bleeding. Eat something.", 'Estás sangrando. Come algo.'), ('Careful, you look awful.', 'Cuidado, tienes muy mala cara.'), ('Stop for a moment and heal those wounds.', 'Para un momento y cúrate esas heridas.'))
many('won', ('One less.', 'Uno menos.'), ('Too easy.', 'Demasiado fácil.'), ('Anybody hurt?', '¿Alguna herida?'), ('Well fought.', 'Bien peleado.'))
many('won.big', ("We did it... We did it!", 'Lo hemos conseguido... ¡Lo hemos conseguido!'), ('They will sing about this.', 'De esto harán canciones.'), ('My hands are still shaking.', 'Todavía me tiemblan las manos.'), ("Nobody is going to believe us.", 'No nos va a creer nadie.'))

# ---- places, hours, weather
many('town.own', ('Home! Well, what used to be home.', '¡Mi casa! Bueno, la que era mi casa.'), ('Here every stone knows my name.', 'Aquí hasta las piedras saben mi nombre.'))
many('town.hamlet', ('A quiet place. I like it.', 'Un sitio tranquilo. Me gusta.'), ('I wonder whether they have something hot to eat.', '¿Tendrán algo caliente de comer?'))
many('town.big_hamlet', ('This hamlet has grown a lot.', 'Cuánto ha crecido esta aldea.'), ('Look, they even have a square.', 'Mira, si hasta tienen plaza.'))
many('town.town', ('Market, tavern and people. Civilisation!', 'Mercado, taberna y gente. ¡Civilización!'), ('Keep an eye on your purse here.', 'Aquí, ojo con la bolsa.'))
many('town.city', ('Look at those walls!', '¡Mira qué murallas!'), ('Behave, there are guards everywhere.', 'Compórtate, que hay guardias por todas partes.'))
many('town.kingdom', ('A whole kingdom... I feel tiny.', 'Un reino entero... Me siento una hormiga.'), ('They say the throne room is worth the trip.', 'Dicen que solo la sala del trono ya merece el viaje.'))
many('biome.sea', ('Smell that salt!', '¡Qué olor a sal!'), ('I hope you can swim better than me.', 'Espero que nades mejor que yo.'))
many('biome.snow', ("I can't feel my fingers.", 'No me siento los dedos.'), ('What I would give for a soup.', 'Lo que daría por una sopa.'))
many('biome.desert', ('Sand in the boots. Wonderful.', 'Arena en las botas. Estupendo.'), ('Do we have enough water?', '¿Llevamos agua suficiente?'))
many('biome.jungle', ('Something is looking at us from up there.', 'Algo nos mira desde ahí arriba.'), ('Mind where you put your hands.', 'Cuidado con dónde pones las manos.'))
many('biome.swamp', ('It smells of toad.', 'Huele a sapo.'), ('My grandmother told stories about swamps. None of them ended well.', 'Mi abuela contaba historias de pantanos. Ninguna acababa bien.'))
many('biome.peaks', ('What a view!', '¡Qué vistas!'), ("Don't look down.", 'No mires abajo.'))
many('biome.cave', ('Stay close, it is easy to get lost here.', 'No te alejes, aquí es fácil perderse.'), ('Did you hear that?', '¿Has oído eso?'))
many('biome.dark', ('Not a ray of sun gets through. I do not like it.', 'No entra ni un rayo de sol. No me gusta nada.'), ('Let us walk quickly here.', 'Aquí mejor a paso ligero.'))
many('biome.forest', ('Listen to the birds.', 'Escucha los pájaros.'), ('A good place to hunt.', 'Buen sitio para cazar.'))
many('biome.plains', ('Open field. We would see anybody coming.', 'Campo abierto. Veríamos venir a cualquiera.'), ('A good day for walking.', 'Buen día para caminar.'))
many('biome.nether', ('So this is what hell smells of.', 'Así que a esto huele el infierno.'), ('If I fall into the lava, tell my mother that I ate well.', 'Si me caigo a la lava, dile a mi madre que comía bien.'))
many('biome.end', ('There is no sky here...', 'Aquí no hay cielo...'), ("Don't look them in the eyes.", 'No los mires a los ojos.'))
many('night', ('It gets dark. Bad hour for being out.', 'Se hace de noche. Mala hora para estar fuera.'), ('Shall we look for shelter?', '¿Buscamos un refugio?'), ('The dead will come out soon.', 'Pronto saldrán los muertos.'))
many('dawn', ('One more dawn. Good sign.', 'Un amanecer más. Buena señal.'), ('Good morning! What a stiff neck...', '¡Buenos días! Qué dolor de cuello...'))
many('rain', ('Great. Rain.', 'Genial. Lluvia.'), ('The fields will be glad.', 'Los campos lo agradecerán.'))
many('storm', ('Away from the trees!', '¡Lejos de los árboles!'), ('Somebody up there is very angry.', 'Alguien ahí arriba está muy enfadado.'))
many('dragon', ('A dragon! Say that you see it too...', '¡Un dragón! Dime que tú también lo ves...'), ('Slowly... it may be asleep.', 'Despacio... a lo mejor duerme.'))
many('boss', ('What is THAT?', '¿Qué es ESO?'), ('Are you sure about this?', '¿Seguro que quieres hacer esto?'), ('When you say so. Not before.', 'Cuando tú digas. Ni un momento antes.'))

# ---- out of the blue, by character and by trade of arms
many('idle.brave', ('It is too quiet. I need some action.', 'Demasiada calma. Me hace falta acción.'), ('I am not afraid of anything. Well, of spiders, a bit.', 'No le temo a nada. Bueno, a las arañas, un poco.'))
many('idle.shy', ('I... nothing. Nothing.', 'Yo... nada. Nada.'), ('I like that you do not talk much.', 'Me gusta que no hables mucho.'))
many('idle.greedy', ('How much would they give us for all this?', '¿Cuánto nos darían por todo esto?'), ('Half and half, right?', 'A medias, ¿no?'))
many('idle.kind', ('Have you slept well?', '¿Has dormido bien?'), ('If you are cold I can leave you my cloak.', 'Si tienes frío te dejo mi capa.'))
many('idle.honest', ('I tell you straight: that helmet does not suit you.', 'Te lo digo claro: ese casco no te favorece.'), ('I would not know how to lie to you.', 'A ti no sabría mentirte.'))
many('idle.gossip', ('Did I tell you about the smith and the baker?', '¿Te he contado lo del herrero y la panadera?'), ('I know things that would leave you with your mouth open.', 'Sé cosas que te dejarían con la boca abierta.'))
many('idle.suspicious', ('Somebody is following us. Do not turn round.', 'Alguien nos sigue. No te gires.'), ('I do not trust that tree.', 'No me fío de ese árbol.'))
many('idle.curious', ('What will there be behind that hill?', '¿Qué habrá detrás de esa colina?'), ('And why is the moon square?', '¿Y por qué la luna es cuadrada?'))
many('idle.cheerful', ('What a day! I feel like singing.', '¡Qué día! Me dan ganas de cantar.'), ('With you I never get bored.', 'Contigo no me aburro nunca.'))
many('idle.grumpy', ('My feet hurt. And my back. And everything.', 'Me duelen los pies. Y la espalda. Y todo.'), ('In my times the roads were better.', 'En mis tiempos los caminos eran mejores.'))
many('idle.pious', ('Somebody watches over us, you will see.', 'Alguien vela por nosotros, ya verás.'), ('I said a prayer for you this morning.', 'Esta mañana he rezado por ti.'))
many('idle.lazy', ('Shall we sit down for a moment?', '¿Nos sentamos un ratito?'), ('A nap now would be a glory.', 'Una siesta ahora sería gloria.'))
many('idle.blade', ('I should sharpen the sword.', 'Tendría que afilar la espada.'), ('Today I feel light on my feet.', 'Hoy noto los pies ligeros.'))
many('idle.tank', ('This shield has more dents than I have years.', 'Este escudo tiene más abolladuras que yo años.'), ('You go behind me and nothing will happen.', 'Tú detrás de mí y no pasará nada.'))
many('idle.archer', ('The wind has changed.', 'Ha cambiado el viento.'), ('I could hit that apple from here.', 'Desde aquí le daba yo a esa manzana.'))
many('idle.mage', ('There is magic in the air. Do you not feel it?', 'Hay magia en el aire. ¿No la notas?'), ('I almost remember a new spell.', 'Tengo un hechizo nuevo en la punta de la lengua.'))
many('idle.healer', ('Show me that scratch. Come on.', 'A ver ese rasguño. Venga.'), ('Drink water. Then you complain.', 'Bebe agua, que luego te quejas.'))
many('idle.thief', ('Nobody has locked that door. I only mention it.', 'Esa puerta no tiene cerrojo. Yo solo lo comento.'), ('Your purse is badly tied. Do not look at me like that.', 'Llevas la bolsa mal atada. No me mires así.'))
many('idle.child', ('Do you remember when you taught me to walk?', '¿Te acuerdas de cuando me enseñaste a andar?'), ('One day I will be as good as you.', 'Algún día seré tan hábil como tú.'), ('I am sure that at home they are proud of me. Right?', 'Seguro que en casa hablan de mí con orgullo. ¿A que sí?'))
many('memory.joined', ('I still remember the day I left everything to go with you.', 'Aún me acuerdo del día en que lo dejé todo para irme contigo.'))
many('memory.saved', ('When I was on the floor and saw you come running... I do not forget it.', 'Cuando estaba en el suelo y te vi venir corriendo... Eso no se me olvida.'))
many('memory.wounded', ('Those days in bed were very long.', 'Aquellos días en cama se me hicieron eternos.'))
many('memory.slain', ('Remember that beast? I still dream of it.', '¿Te acuerdas de aquella bestia? Todavía sueño con ella.'), ('After what we brought down together, nothing scares me.', 'Después de lo que tumbamos juntos, ya no me asusta nada.'))
many('memory.gift', ('I keep what you gave me, you know?', 'Guardo lo que me regalaste, ¿sabes?'))
many('memory.quest', ('What you did for me nobody had ever done.', 'Lo que hiciste por mí no lo había hecho nadie.'))

# ---- they talk with each other: first line by one of them, the second by the other, the third by the first
for i, lines in enumerate((
    (('%s, do you snore or was there a bear?', '%s, ¿roncas tú o había un oso?'), ('The bear. Definitely the bear.', 'El oso. Sin duda, el oso.')),
    (('%s, who carries more, you or me?', '%s, ¿quién carga con más, tú o yo?'), ('You. That is why I smile.', 'Tú. Por eso sonrío.')),
    (('%s, what will you do when all this is over?', '%s, ¿qué harás cuando acabe todo esto?'), ('Sleep a whole week. And you?', 'Dormir una semana entera. ¿Y tú?'), ('A tavern with my name.', 'Una taberna con mi nombre.')),
    (('%s, do you think we are lost?', '%s, ¿crees que nos hemos perdido?'), ('Shh, not so loud.', 'Chist, que te oye.')),
    (('%s, that was a good blow the other day.', '%s, menudo golpe diste el otro día.'), ('I had my eyes shut, do not tell anybody.', 'Tenía los ojos cerrados, no se lo cuentes a nadie.')),
    (('%s, do you believe in dragons that talk?', '%s, ¿tú crees en los dragones que hablan?'), ('I believe in those that bite.', 'Yo creo en los que muerden.')),
    (('%s, is there any bread left?', '%s, ¿queda pan?'), ('There was some.', 'Quedaba.'), ('I knew it.', 'Lo sabía.')),
    (('%s, are you not afraid?', '%s, ¿tú no tienes miedo?'), ('Always. But you walk in front.', 'Siempre. Pero tú vas delante.')),
    (('%s, tell me something about your land.', '%s, cuéntame algo de tu tierra.'), ('That there I was not walking all day long.', 'Que allí no me pasaba el día andando.')),
    (('%s, if I fall, you keep my boots.', '%s, si caigo, quédate mis botas.'), ('With that smell? No, thank you.', '¿Con ese olor? No, gracias.')),
)):
    for j, (en, es) in enumerate(lines): one(f'chat.{i}.{j}', en, es)

# ---- coming and going
many('joined', ("Of course I'm coming! Give me a moment... Ready.", '¡Claro que voy! Dame un momento... Ya está.'), ('With you, to the end of the world.', 'Contigo, al fin del mundo.'), ('I thought you would never ask.', 'Pensaba que no me lo ibas a pedir nunca.'))
many('hired', ('Deal. My arm is yours until tomorrow.', 'Trato hecho. Mi brazo es tuyo hasta mañana.'), ('Money first, courage afterwards. Let us go.', 'Primero el dinero, después el valor. Vamos.'))
many('forced', ('Fine... but do not expect me to smile.', 'Está bien... pero no esperes que sonría.'), ("I'll keep my word. Not one day more.", 'Cumpliré. Ni un día más.'))
many('free', ('My debt is paid. Farewell.', 'Deuda saldada. Hasta nunca.'), ('Finally! And do not look for me.', '¡Por fin! Y no me busques.'))
many('paid', ('My time is over. It has been a pleasure.', 'Se me acaba el contrato. Un placer.'), ('No money, no sword. Good luck.', 'Sin dinero no hay espada. Suerte.'))
many('bye', ('Take care. You know where I live.', 'Cuídate. Ya sabes dónde vivo.'), ('It was good to walk with you.', 'Ha sido bonito caminar contigo.'))
one('news.joined', '%s goes with you now. Hold Y: six orders', '%s va contigo. Mantén pulsada la Y: seis órdenes')
one('news.left', '%s goes back home', '%s vuelve a su casa')
one('news.fell', '%s has fallen! Kneel beside them and hold the right button', '¡%s ha caído! Acércate y mantén pulsado el botón derecho para ayudar')
one('news.carried', '%s was carried home, badly hurt, and will be back in %s minutes', 'Se han llevado a %s a casa con heridas graves. Volverá en %s minutos')
one('news.lost', '%s was pulled out of there more dead than alive, and will be back in %s minutes', 'Han sacado a %s de allí de milagro. Volverá en %s minutos')
one('news.dead', '%s has died', '%s ha muerto')
one('news.well', '%s is well again and looks for you', '%s ya está mejor y vuelve contigo')
one('news.wage', '%s stays one more day for %s emeralds', '%s se queda un día más por %s esmeraldas')
one('news.level', '%s is now level %s', '%s sube a nivel %s')

# ---- orders
one('orders', 'Orders', 'Órdenes')
one('orders.point', 'Point at one and let go. A short press of %s: everybody here, with you', 'Señala una y suelta. Un toque corto de %s: todos aquí, contigo')
one('orders.trip', 'Expedition…', 'Expedición…')
one('all', 'All', 'Todos')
one('nobody', 'Nobody goes with you. Make friends in towns, or hire somebody', 'No llevas a nadie contigo. Haz amistades en los pueblos o contrata a alguien')
one('elsewhere', 'In another world', 'En otro mundo')
for k, en, es, hen, hes in (
    ('follow', 'Follow me', 'Seguirme', 'They go with you wherever you go', 'Van contigo a donde vayas'),
    ('wait', 'Wait', 'Esperar', 'They stay right where they are now', 'Se quedan justo donde están ahora'),
    ('guard', 'Defend the area', 'Defender la zona', 'They go the rounds where you look and fight whatever threatens it', 'Hacen la ronda donde miras y luchan contra lo que amenace'),
    ('attack', 'Attack', 'Atacar', 'Go for the one that you look at', 'Van a por quien miras'),
    ('wood', 'Chop wood', 'Talar', 'They fell the trees around, and plant new ones', 'Talan los árboles de alrededor y replantan'),
    ('ore', 'Ore', 'Mineral', 'Mine the ore that can be seen around, or that is right behind the rock that you look at', 'Pican el mineral a la vista, y el que haya justo detrás de la roca que miras'),
    ('mine', 'Mine', 'Picar', 'They dig where you look and take the minerals that you choose', 'Cavan hacia donde miras y sacan los minerales que elijas'),
    ('house', 'Give a home', 'Asignar hogar', 'The bed or place that you look at will be their home', 'La cama o el sitio que miras será su hogar'),
    ('stone', 'Stone', 'Roca', 'Open a quarry where you look, for as much stone as you say', 'Abren una cantera donde miras, hasta sacar la piedra que digas'),
    ('tunnel', 'Tunnel', 'Túnel', 'Dig straight on, each one in a line of their own: how long and how high, you say', 'Cavan todo recto, cada cual en su línea: el largo y el alto los dices tú'),
    ('crops', 'Harvest', 'Cosecha', 'Reap what is ripe and sow it again', 'Recogen lo maduro y vuelven a sembrar'),
    ('loot', 'Collect', 'Recoger', 'Pick up everything that lies around', 'Recogen todo lo que haya por el suelo'),
    ('cook', 'Cook', 'Cocinar', 'Cook, smelt and make torches with what they carry', 'Cocinan, funden y hacen antorchas con lo que llevan'),
    ('light', 'Torches', 'Antorchas', 'Light dark places as they go, or stop doing it', 'Van iluminando los sitios oscuros, o dejan de hacerlo'),
    ('stance', 'Temper', 'Actitud', 'Strike first, only strike back, or do not fight', 'Atacar primero, solo defenderse o no pelear'),
    ('home', 'Go home', 'A casa', 'They wait for you at their home, or at yours', 'Te esperan en su casa, o en la tuya'),
    ('pick', 'Tidy up', 'Botín', 'Pick up loot by themselves, or leave it', 'Recogen el botín por su cuenta, o lo dejan'),
    ('call', 'To me!', '¡A mí!', 'Come at once from wherever they are', 'Vienen enseguida, estén donde estén'),
    ('this', 'That', 'Eso', 'Whatever the thing that you look at needs', 'Lo que pida aquello que miras')):
    one('order.' + k, en, es)
    one(f'order.{k}.hint', hen, hes)
one('order.none', 'You are looking at nobody', 'No miras a nadie')
many('yes.follow', ("I'm right behind you.", 'Voy detrás de ti.'), ('Lead the way.', 'Tú guías.'), ('On our way!', '¡En marcha!'))
many('yes.wait', ('I will wait here.', 'Te espero aquí.'), ("I won't move.", 'No me muevo.'), ('Do not take long.', 'No tardes.'))
many('yes.guard', ('Nobody will get past.', 'Por aquí no pasa nadie.'), ('I will keep an eye open.', 'Tendré los ojos bien abiertos.'))
many('yes.attack', ('At once!', '¡A por ello!'), ('It is as good as dead.', 'Dalo por muerto.'), ('I was waiting for that!', '¡Lo estaba deseando!'))
many('yes.home', ('See you at home.', 'Nos vemos en casa.'), ('I will have the fire lit.', 'Tendré el fuego encendido.'))
many('yes.light.on', ("I'll leave torches on the way.", 'Iré dejando antorchas por el camino.'))
many('yes.light.off', ("No more torches, then.", 'Pues se acabaron las antorchas.'))
many('yes.pick.on', ("I'll pick up what I see.", 'Recogeré lo que vea.'))
many('yes.pick.off', ("I won't touch anything.", 'No tocaré nada.'))
many('yes.stance.bold', ("Whoever comes close will regret it.", 'Quien se acerque lo va a lamentar.'))
many('yes.stance.wary', ('I will only defend us.', 'Solo nos defenderé.'))
many('yes.stance.meek', ('No fighting. Understood.', 'Nada de pelear. Entendido.'))
many('no.attack', ('Not that one. I will not do it.', 'A ese no. No pienso hacerlo.'), ('Attack whom?', '¿Atacar a quién?'))
many('no.home', ('Which home? You have none yet.', '¿A qué casa? Si todavía no tienes.'))

for i, (en, es) in enumerate((('With you', 'Contigo'), ('Waits', 'Espera'), ('Defends', 'Defiende'), ('Fights', 'Lucha'), ('Works', 'Trabaja'), ('On the way', 'En camino'), ('Fallen! %s s', '¡Ha caído! %s s'), ('In bed, %s:%s', 'En cama, %s:%s'))): one(f'state.{i}', en, es)
for i, (en, es) in enumerate((('Sword', 'Espadachín'), ('Shield bearer', 'Escudero'), ('Archer', 'Arquería'), ('Mage', 'Magia'), ('Healer', 'Sanación'), ('Thief', 'Sigilo'))): one(f'style.{i}', en, es)
for k, en, es in (('head', 'Helmet', 'Casco'), ('chest', 'Chestplate', 'Peto'), ('legs', 'Leggings', 'Grebas'), ('feet', 'Boots', 'Botas'), ('weapon', 'Weapon, wand or holy symbol', 'Arma, varita o símbolo sagrado'), ('side', 'Shield, second weapon or grimoire', 'Escudo, segunda arma o grimorio'),
                  ('bow', 'Bow or crossbow: they use it from afar', 'Arco o ballesta: lo usan de lejos'), ('relic', 'Relic, ring or amulet', 'Reliquia, anillo o amuleto')): one('place.' + k, en, es)
one('sheet', 'Lv %s · %s/%s ♥ · %s ⚔ · %s 🛡', 'Nv %s · %s/%s ♥ · %s ⚔ · %s 🛡')

# ---- in the window
one
one('come', 'Come with me', 'Ven conmigo')
one('full', 'You cannot lead anybody else', 'No puedes llevar a nadie más')
many('full', ('You already have enough people to look after.', 'Ya llevas gente de sobra a tu cargo.'))
one('hire', 'Hire for a day', 'Contratar por un día')
one('hire.cost', '%s emeralds a day', '%s esmeraldas al día')
one('hire.no', 'Does not want to', 'No quiere')
one('hire.poor', "For less than %s emeralds I don't leave the house.", 'Por menos de %s esmeraldas no salgo de casa.')
one('how', 'How are you?', '¿Cómo estás?')
many('how.hurt', ('I have seen better days... Do you have something to eat?', 'He tenido días mejores... ¿Tienes algo de comer?'), ('Everything hurts, but I will live.', 'Me duele todo, pero sobreviviré.'))
many('how.forced', ('How do you think? Counting the days.', '¿Cómo voy a estar? Contando los días.'), ('Here because I have to be.', 'Aquí, porque no me queda otra.'))
many('how.love', ('By your side, always well.', 'A tu lado, siempre bien.'), ('Very well. I would not change this for anything.', 'De maravilla. No cambiaría esto por nada.'))
many('how.good', ('Well! And with you, better.', '¡Bien! Y contigo, mejor.'), ('Ready for whatever comes.', 'Con ganas de lo que venga.'))
many('how.new', ('Getting used to it. You walk a lot.', 'Acostumbrándome. Andas mucho tú.'), ('Well. We are still getting to know each other.', 'Bien. Nos vamos conociendo.'))
one('pack', 'Gear', 'Equipo')
one('dismiss', 'Let them go', 'Despedir de la compañía')
one('dismiss.paid', 'the day is already paid', 'el día ya está pagado')
many('dismiss.sure', ('Are you sure? I will give you back everything.', '¿Seguro? Te devolveré todas tus cosas.'))
one('dismiss.yes', 'Yes. Thank you for everything', 'Sí. Gracias por todo')
one('dismiss.no', 'No, stay', 'No, quédate')
many('dismiss.stays', ('I am glad.', 'Me alegro.'), ('You gave me a fright.', 'Qué susto me has dado.'))

for i, (en, es) in enumerate((('Bold', 'Al ataque'), ('Wary', 'A la defensiva'), ('Meek', 'Sin pelear'))): one(f'stance.{i}', en, es)
many('hello', ('Yes?', '¿Sí?'), ('Tell me.', 'Dime.'), ('What do you need?', '¿Qué necesitas?'), ('All in order. What is it?', 'Todo en orden. ¿Qué pasa?'))
many('hello.friend', ('I was just thinking about you.', 'Justo estaba pensando en ti.'), ('Tell me, dear friend.', 'Cuéntame, para eso estoy.'), ('With you everywhere. What do you need?', 'Contigo a donde sea. ¿Qué necesitas?'))
many('hello.forced', ('What now?', '¿Y ahora qué?'), ('Say it quickly.', 'Dilo rápido.'))

# ---- the quest of loyalty and what comes of it
one('quest', 'What keeps you awake?', '¿Qué te quita el sueño?')
one('quest.how', 'About what you told me…', 'Sobre lo que me contaste…')
one('quest.give', 'I have what you need', 'Tengo lo que necesitas')
one('news.perk', '%s will never forget this. New ability: %s', '%s nunca olvidará esto. Nueva habilidad: %s')
for k, story, historia, task, tarea, done, hecho in (
    ('revenge', 'When I was small, archers of bone and bandits came to my village at night. I still hear them. I want to look them in the face, with you by my side.', 'Una noche, en mi infancia, llegaron a mi pueblo bandidos y arqueros de hueso. Todavía los oigo. Quiero mirarlos a la cara, contigo a mi lado.', 'Skeletons, bandits and witches brought down together: %s of %s', 'Esqueletos, bandidos y brujas derribados juntos: %s de %s', 'It is over. Tonight I will sleep.', 'Se acabó. Esta noche dormiré.'),
    ('plague', 'The dead took my family. Every one that goes back to the ground is a prayer for them.', 'Los muertos se llevaron a mi familia. Cada uno que vuelve a la tierra es una oración por ellos.', 'Undead sent to rest: %s of %s', 'Muertos vivientes devueltos al descanso: %s de %s', 'Rest in peace, all of you. Thank you.', 'Descansad en paz, todos. Gracias.'),
    ('giant', 'My grandfather bragged of having felled a giant. Nobody believed him. I want to come home with a story as big as his.', 'Mi abuelo presumía de haber tumbado a un gigante. Nadie le creyó. Quiero volver a casa con una historia tan grande como la suya.', 'Bring down something enormous together', 'Derribad juntos algo enorme', 'Did you see that?! Grandfather, this one is for you!', '¡¿Has visto eso?! ¡Abuelo, va por ti!'),
    ('sea', 'I have never seen the sea. They say that it has no end. Will you take me?', 'Nunca he visto el mar. Dicen que no se acaba nunca. ¿Me llevas?', 'Take them to see the sea', 'Llévale a ver el mar', "It really has no end... Thank you. I don't know what to say.", 'Es verdad que no se acaba... Gracias. No sé qué decir.'),
    ('snow', 'My mother came from the snow and always wanted to go back. I would like to bring a bit of it in my hands.', 'Mi madre venía de la nieve y siempre quiso volver. Me gustaría tocarla por ella.', 'Take them to a land of snow', 'Llévale a una tierra de nieve', 'Mother, it is just as you said. White and silent.', 'Madre, es como decías. Blanca y callada.'),
    ('fire', 'In my dreams there is a land of fire that calls me by my name. I have to see it once, or it will never leave me in peace.', 'En mis sueños hay una tierra de fuego que me llama por mi nombre. Tengo que verla una vez o no me dejará en paz.', 'Take them to the Nether', 'Llévale al Nether', 'So it was here... Now I can stop dreaming about it.', 'Así que era aquí... Ya puedo dejar de soñar con ello.'),
    ('heirloom', 'I pawned the jewel of my family to pay a debt. With three diamonds I could get it back.', 'Empeñé la joya de mi familia para pagar una deuda. Con tres diamantes podría recuperarla.', 'Bring them 3 diamonds', 'Dale 3 diamantes', 'I will wear it always. And I will think of you.', 'La llevaré siempre. Y pensaré en ti.'),
    ('cure', 'My sister is ill, and the healer asks for two golden apples. I walk and fight, but I cannot think of anything else.', 'Mi hermana está enferma y el curandero pide dos manzanas de oro. Ando y peleo, pero no pienso en otra cosa.', 'Bring them 2 golden apples', 'Dale 2 manzanas de oro', 'She will live! She will live because of you!', '¡Vivirá! ¡Vivirá gracias a ti!'),
    ('words', 'I was taught to read with an enchanted book that burnt with the house. I would give anything to hold one again.', 'Me enseñaron a leer con un libro encantado que ardió con la casa. Daría lo que fuera por tener otro en las manos.', 'Bring them an enchanted book', 'Dale un libro encantado', 'It smells just the same... I will read it to you by the fire.', 'Huele igual... Te lo leeré junto al fuego.'),
):
    one(f'quest.{k}.story', story, historia)
    one(f'quest.{k}.task', task, tarea)
    one(f'quest.{k}.done', done, hecho)
for k, en, es, pairs in (
    ('blade', 'Whirlwind', 'Torbellino', (('Make room!', '¡Abrid sitio!'), ('All of you at once!', '¡Todos a la vez!'))),
    ('tank', 'Last wall', 'Última muralla', (('Not while I stand!', '¡No mientras yo siga en pie!'), ('Behind me, now!', '¡Detrás de mí, ya!'))),
    ('archer', 'Rain of arrows', 'Lluvia de flechas', (('Look at the sky!', '¡Mirad al cielo!'), ('Open the umbrellas!', '¡Abrid los paraguas!'))),
    ('mage', 'Fallen star', 'Estrella caída', (('Stars, listen to me!', '¡Estrellas, escuchadme!'), ('Heads down!', '¡Agachad la cabeza!'))),
    ('healer', 'Miracle', 'Milagro', (('Not today!', '¡Hoy no!'), ('Stand up. It is not your hour yet.', 'En pie. Todavía no es tu hora.'))),
    ('thief', 'Blow of the shadow', 'Golpe de sombra', (('Behind you.', 'Detrás de ti.'), ('You did not see me, did you?', 'No me has visto, ¿verdad?')))):
    one(f'perk.{k}.name', en, es)
    many('perk.' + k, *pairs)
