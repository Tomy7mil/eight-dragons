"""Texts of an outing with travellers: the panel, the signs, what they ask and what one says to them; and what everybody is at."""
ID = 'dragon_realms'
TEXTS = {}


def t(*rows):
    for k, en, es in rows: TEXTS[f'roam.{ID}.{k}'] = (en, es)


def many(key, *pairs):
    for i, (en, es) in enumerate(pairs): TEXTS[f'roam.{ID}.{key}.{i}'] = (en, es)


# ---- in one or two words
for k, en, es in (('nothing', '', ''), ('walk', 'on the move', 'va de camino'), ('follow', 'follows you', 'te sigue'), ('wait', 'waits', 'espera'), ('rest', 'catches breath', 'toma aliento'), ('fell', 'fells', 'tala'),
                  ('plant', 'plants again', 'replanta'), ('mine', 'mines', 'pica'), ('dig', 'digs', 'cava'), ('close', 'closes the mouth', 'tapa la boca'), ('hunt', 'hunts', 'caza'), ('pick', 'gathers', 'recoge'),
                  ('fish', 'fishes', 'pesca'), ('look', 'looks around', 'otea'), ('watch', 'keeps watch', 'vigila'), ('build', 'puts up the camp', 'monta el campamento'), ('eat', 'has supper', 'cena'), ('fire', 'by the fire', 'junto al fuego'),
                  ('sleep', 'sleeps', 'duerme'), ('fight', 'fights', 'pelea'), ('flee', 'runs', 'huye'), ('fallen', 'needs help!', '¡necesita ayuda!'), ('wounded', 'badly hurt', 'con heridas'), ('aid', 'heals', 'cura'),
                  ('swim', 'swims', 'nada'), ('fetch', 'picks things up', 'recoge el botín'), ('cook', 'cooks', 'cocina'), ('crops', 'harvests', 'cosecha'), ('talk', 'talks', 'habla'), ('guard', 'stands guard', 'monta guardia'),
                  ('lead', 'leads the way', 'abre camino'), ('strike', 'takes the camp down', 'recoge el campamento'), ('lost', 'cannot get through', 'no puede pasar'), ('quarry', 'digs out stone', 'saca roca'), ('tunnel', 'digs the tunnel', 'cava el túnel')):
    TEXTS[f'busy.{ID}.{k}'] = (en, es)
TEXTS[f'bond.{ID}.and'] = ('and', 'y')

# ---- the panel
t(('phase.road', 'On the road', 'Camino'), ('phase.work', 'Work', 'Faena'), ('phase.camp', 'Camp', 'Acampada'), ('phase.share', 'Sharing', 'Reparto'), ('phase.home', 'Way home', 'Vuelta'), ('phase.arrive', 'Arrival', 'Llegada'), ('phase.help', 'Help', 'Ayuda'))
t(('panel.mine', 'yours: %s of %s', 'lo tuyo: %s de %s'), ('panel.mine.done', 'yours: %s, done', 'lo tuyo: %s, cumplido'), ('panel.answer', 'Answer', 'Responder'), ('panel.choose', 'Choose what comes next', 'Elegir qué hacéis'))
t(('state.fight', 'Under attack!', '¡Os atacan!'), ('state.flee', 'They run', 'Huyen'), ('state.share', 'Sharing it out', 'Hacen el reparto'), ('state.wait', 'They wait', 'Os esperan'), ('state.help', 'They count on you', 'Cuentan contigo'),
  ('state.camp.find', 'Looking for a place to camp', 'Buscan dónde acampar'), ('state.camp.build', 'Putting up the camp', 'Montan el campamento'), ('state.camp.evening', 'Evening by the fire', 'Velada junto al fuego'), ('state.camp.night', 'They sleep; one keeps watch', 'Duermen por turnos'), ('state.camp.strike', 'Taking the camp down', 'Recogen el campamento'),
  ('state.home', 'Back to %s', 'De vuelta a %s'), ('state.escort', 'On the way to %s', 'De camino a %s'),
  ('state.road.wood', 'On the way to the trees', 'De camino al bosque'), ('state.road.mine', 'On the way to the ore', 'De camino al mineral'), ('state.road.hunt', 'On the way to the game', 'De camino al cazadero'), ('state.road.gather', 'On the way to the herbs', 'De camino a las hierbas'), ('state.road.explore', 'Into the unknown', 'A lo desconocido'), ('state.road.delve', 'On the way to the ruins', 'De camino a las ruinas'),
  ('state.wood', 'Felling', 'Talando'), ('state.wood.look', 'Looking for trees', 'Buscando árboles'), ('state.wood.yours', 'Only your tree is left', 'Solo falta tu árbol'),
  ('state.mine', 'Mining', 'Picando'), ('state.mine.look', 'Looking for ore', 'Buscando mineral'), ('state.mine.gallery', 'Digging a gallery', 'Abriendo una galería'), ('state.mine.yours', 'The vein is for the guests', 'La veta os espera'), ('state.mine.close', 'Closing the mouth', 'Tapando la boca'),
  ('state.hunt', 'Hunting', 'Cazando'), ('state.hunt.look', 'Following tracks', 'Siguiendo huellas'), ('state.hunt.yours', 'Your prey is left', 'Falta tu presa'),
  ('state.gather', 'Gathering', 'Recogiendo'), ('state.gather.look', 'Looking for plants', 'Buscando plantas'),
  ('state.explore', 'Looking around', 'Oteando'), ('state.explore.look', 'To the next lookout', 'Al siguiente mirador'), ('state.delve', 'Searching the place', 'Registrando el sitio'), ('state.delve.look', 'Among old stones', 'Entre piedras viejas'))

# ---- one sentence: what I can do now. They also say it aloud
t(('now.you', 'They are after you: %s!', '¡Van a por ti! %s'), ('now.cover', 'Cover %s! %s', '¡Cubre a %s! %s'), ('now.fight', 'Lend them a hand: %s', 'Échales una mano: %s'),
  ('now.raise', 'Help %s up: hold right click at their side.', 'Levanta a %s: mantén clic derecho a su lado.'), ('now.flee', 'Run with them!', '¡Corre con ellos!'),
  ('now.answer', '%s wants to know what you think.', '%s quiere saber qué opinas.'), ('now.next', '%s wants to know what comes next.', '%s pregunta qué hacéis ahora.'),
  ('now.come', 'They are waiting for you: follow the arrow.', 'Te están esperando: sigue la flecha.'), ('now.hurt', '%s is hurt: give them food or a potion (right click).', '%s sangra: dale comida o una poción (clic derecho).'),
  ('now.wait', 'Take your time: they wait for you here.', 'Tómate tu tiempo: te esperan aquí.'), ('now.done', 'Well done. They are saying goodbye.', 'Buen trabajo. Se están despidiendo.'),
  ('now.camp.find', 'It is getting dark: stay close.', 'Anochece: no te alejes.'), ('now.camp.build', 'Wait for the fire, it will not be long.', 'Espera a que enciendan el fuego.'), ('now.camp.evening', 'Come to the fire.', 'Acércate al fuego.'), ('now.camp.fire', 'Rest by the fire and listen.', 'Descansa junto al fuego y escucha.'),
  ('now.camp.night', 'There is a bed for you: lie down, or keep watch.', 'Hay un jergón para ti: acuéstate, o vela con quien vigila.'), ('now.camp.bare', 'There was no room for tents. Rest beside them until dawn.', 'No había sitio para las tiendas. Descansa a su lado hasta el alba.'), ('now.camp.strike', 'You leave as soon as everything is packed.', 'Salís en cuanto lo recojan todo.'),
  ('now.wood', 'Fell the tree with the sign.', 'Tala el árbol señalado.'), ('now.mine', 'Dig out the ore with the sign.', 'Pica el mineral señalado.'), ('now.hunt', 'Hunt the one with the sign: %s.', 'Caza la presa señalada: %s.'), ('now.gather', 'Pick the plants with the sign.', 'Recoge las plantas señaladas.'),
  ('now.explore', 'Go to the ring and have a look around.', 'Ve al círculo y echa un vistazo.'), ('now.delve', 'Go to the ring and search the place.', 'Ve al círculo y registra el sitio.'), ('now.guard', 'Guard the mouth while they dig. The vein is for you.', 'Guarda la entrada mientras cavan. La veta es para ti.'),
  ('now.stay', 'Stay close: there will be something for you at once.', 'No te alejes: enseguida hay algo para ti.'),
  ('now.look.wood', 'They are choosing the trees. Yours is coming.', 'Están escogiendo árboles. Ahora te toca uno.'), ('now.look.mine', 'They are looking for a vein. Stay close.', 'Están buscando una veta. No te alejes.'), ('now.look.hunt', 'They are following tracks. Quiet.', 'Están siguiendo un rastro. Sin ruido.'), ('now.look.gather', 'They are looking for good plants.', 'Están buscando buenas plantas.'),
  ('now.look.explore', 'Go with them to the lookout.', 'Ve con ellos hasta el mirador.'), ('now.look.delve', 'Go with them, and keep your eyes open.', 'Ve con ellos y abre bien los ojos.'),
  ('now.more', 'You have done your part. Help them to finish if you like.', 'Has cumplido con lo tuyo. Si quieres, ayuda a terminar.'), ('now.excused', 'They will finish your part. Help if you like.', 'Lo tuyo lo acaban ellos. Echa una mano si quieres.'), ('now.more.look', 'You have seen what you had to. Go with them to the next stop.', 'Has visto lo tuyo. Ve con ellos a la siguiente parada.'), ('now.last', 'That is all. They are finishing.', 'Ya está todo. Están terminando.'),
  ('now.escort', 'Go with %s and keep your eyes open: some %s blocks left.', 'Acompaña a %s y vigila: quedan unos %s bloques.'), ('now.follow', 'Follow %s: some %s blocks left.', 'Sigue a %s: quedan unos %s bloques.'), ('now.shout', '%s shouts: «%s»', '%s te grita: «%s»'))

# ---- the wheel
t(('wheel', 'To the others', 'A la cuadrilla'), ('wheel.help', 'Point and let go. A short press: what do we do now?', 'Señala y suelta. Pulsación corta: ¿qué hacemos ahora?'), ('wheel.mates', 'My companions', 'Mis compañeros'), ('wheel.party', 'The others', 'La cuadrilla'),
  ('word.now', 'What do we do now?', '¿Qué hacemos ahora?'), ('word.now.hint', 'The closest one tells you what there is to do.', 'Quien esté más cerca te dice qué toca.'),
  ('word.wait', 'Wait for me', 'Esperadme'), ('word.wait.hint', 'They stop for a minute, or until you tell them to go on.', 'Paran un minuto, o hasta que les digas que sigan.'), ('word.wait.on', 'On we go', 'Seguimos'),
  ('word.help', 'Help me!', '¡Ayudadme!'), ('word.help.hint', 'All of them against what you look at, or what is after you.', 'Todos contra lo que miras o contra lo que te persigue.'),
  ('word.give', 'This is for all', 'Esto, para todos'), ('word.give.hint', 'What you have got for the outing goes into the common bag.', 'Lo que hayas sacado para la faena va a la bolsa común.'),
  ('word.leave', 'I must go', 'Me despido'), ('word.leave.hint', 'You leave as friends, with your part so far.', 'Os separáis en paz, con tu parte hasta ahora.'),
  ('see.0', 'Panel', 'Panel'), ('see.1', 'Signs in the world', 'Señales en el mundo'), ('see.2', 'What they are at', 'Qué hace cada cual'), ('see.0.full', 'Now: whole. Next: small.', 'Ahora: entero. Después: pequeño.'), ('see.0.small', 'Now: small. Next: hidden.', 'Ahora: pequeño. Después: oculto.'), ('see.0.off', 'Now: hidden. Next: whole.', 'Ahora: oculto. Después: entero.'),
  ('see.on', 'Now you see them. Choose it to hide them.', 'Ahora se ven. Elígelo para ocultarlas.'), ('see.off', 'Now they are hidden. Choose it to see them.', 'Ahora no se ven. Elígelo para mostrarlas.'),
  ('gave', 'Into the common bag: %s', 'A la bolsa común: %s'), ('answered', '%s has answered: «%s»', '%s ha respondido: «%s»'), ('stay', 'You go on together.', 'Seguís juntos.'), ('part', 'You part as friends.', 'Os separáis en paz.'),
  ('wait.far', '%s and the others are waiting for you. If you do not come, they will go on.', '%s y los demás te esperan. Si no vas, acabarán por seguir.'), ('wait.hint', '%s is waving at you, %s blocks away.', '%s te hace señas, a %s bloques.'), ('sees', 'From here you see something: %s', 'Desde aquí ves algo: %s'))
many('wait.call', ('Hey, %1$s! Over here!', '¡Eh, %1$s! ¡Por aquí!'), ('Wait, %1$s is missing.', 'Esperad, que falta %1$s.'), ('Come on, %1$s, we will not leave without you!', '¡Venga, %1$s, que sin ti no nos vamos!'))
many('wait.yes', ('All right, we wait here.', 'Vale, te esperamos aquí.'), ('Good. My feet needed it.', 'Bien. Mis pies lo agradecen.'))
many('wait.on', ('On we go, then.', 'Pues andando.'), ('Everybody up. We go on.', 'Arriba. Seguimos.'))
many('help.yes', ('At them!', '¡A por ellos!'), ('We are coming, %1$s!', '¡Vamos, %1$s, aguanta!'))
many('help.none', ('I do not see anybody, %1$s.', 'No veo a nadie, %1$s.'), ('Against whom?', '¿Contra quién?'))
many('give.none', ('You have nothing of what we are after.', 'No llevas nada de lo que buscamos.'),)
many('give.thanks', ('For all of us? That is what I call company.', '¿Para todos? A eso lo llamo yo compañía.'), ('Into the bag with it. Thank you, %1$s.', 'A la bolsa va. Gracias, %1$s.'))
many('silent', ('All right, I will decide.', 'Bueno, pues decido yo.'), ('Nobody says anything? As always, then.', '¿Nadie dice nada? Pues como siempre.'))

# ---- what it is about
many('tell.wood', ('We are after wood, %1$s: some %2$s logs between all of us.', 'Vamos a por leña, %1$s: unos %2$s troncos entre todos.'), ('%2$s logs, and we are done. It takes a while, not the whole day.', '%2$s troncos y listo. Es un rato, no el día entero.'))
many('tell.wood.part', ('Your part: %2$s logs. I will show you which trees.', 'Lo tuyo: %2$s troncos. Yo te señalo los árboles.'), ('You do %2$s, %1$s. The trees with the sign are yours.', 'Tú, %2$s, %1$s. Los árboles señalados son tuyos.'))
many('tell.mine', ('We are after ore: %2$s pieces, and out again.', 'Vamos a por mineral: %2$s piezas y para fuera.'), ('There is iron around here, %1$s. With %2$s pieces we are happy.', 'Por aquí hay mineral, %1$s. Con %2$s piezas nos damos por contentos.'))
many('tell.mine.part', ('We open the way, you dig: %2$s are yours.', 'Nosotros abrimos camino y tú picas: %2$s son para ti.'), ('Your part: %2$s. When you see the sign, use your pickaxe.', 'Lo tuyo: %2$s. Cuando veas la señal, dale al pico.'))
many('tell.hunt', ('We need %2$s pieces of meat and leather, %1$s. No more than that.', 'Necesitamos %2$s piezas entre carne y cuero, %1$s. Ni una más.'), ('A short hunt: %2$s pieces and home.', 'Una cacería corta: %2$s piezas y andando.'))
many('tell.hunt.part', ('You take the one that I show you. %2$s pieces are enough.', 'Tú, a la que yo te señale. Con %2$s piezas cumples.'), ('The one with the sign is yours. Quiet, and upwind.', 'La señalada es tuya. En silencio y de cara al viento.'))
many('tell.gather', ('Herbs, mushrooms, whatever is good: %2$s handfuls.', 'Hierbas, setas, lo que sirva: %2$s puñados.'), ('We fill the baskets, %1$s: %2$s handfuls and done.', 'Hay que llenar los cestos, %1$s: %2$s puñados y listo.'))
many('tell.gather.part', ('%2$s are yours. The good ones have a sign.', '%2$s te tocan a ti. Las buenas van señaladas.'),)
many('tell.explore', ('We want to see what there is over there: some lookouts, and we write them down.', 'Queremos ver qué hay por allí: unos cuantos miradores, y los apuntamos.'),)
many('tell.explore.part', ('You have good eyes: at every stop, go up to the ring and tell me what you see.', 'Tú tienes buena vista: en cada parada, sube al círculo y dime qué ves.'),)
many('tell.delve', ('There are old stones around here. We look, and we touch no chest.', 'Por aquí hay piedras viejas. Se mira, y los cofres ni tocarlos.'),)
many('tell.delve.part', ('At every stop, search the place with the ring. Carefully.', 'En cada parada, registra el sitio del círculo. Con cuidado.'),)
many('tell.share', ('In the end we share it out, more for who works more.', 'Al acabar se reparte: más para quien más trabaja.'), ('We share at the end, and whoever wants to may go at any time.', 'Al final se reparte, y quien quiera irse, se va cuando quiera.'))
many('tell.tool', ('With your bare hands? Here, take this: %2$s.', '¿Con las manos? Anda, toma: %2$s.'),)
many('tell.escort', ('To %2$s, %1$s: some %3$s blocks. At walking pace.', 'Hasta %2$s, %1$s: unos %3$s bloques. A paso de mula.'),)
many('tell.escort.part', ('You keep your eyes open. %2$s emeralds on arrival, and one more for every scoundrel.', 'Tú, los ojos abiertos. Al llegar, %2$s esmeraldas, y una más por cada bicho que tumbes.'),)

# ---- thanks
many('praise.wood', ('A good cut, %1$s!', '¡Buen hachazo, %1$s!'), ('You have done this before.', 'Tú esto ya lo habías hecho.'), ('That is how it is done.', 'Así se tala.'))
many('praise.mine', ('Look how it shines!', '¡Mira cómo brilla!'), ('Good arm, %1$s.', 'Buen brazo, %1$s.'))
many('praise.hunt', ('Clean. It did not even notice.', 'Limpio. Ni se ha enterado.'), ('Good shot, %1$s.', 'Buena puntería, %1$s.'))
many('praise.gather', ('Those are the good ones.', 'Esas son de las buenas.'), ('You have an eye for it.', 'Tienes ojo para esto.'))
many('praise.explore', ('What do you see, %1$s?', '¿Qué ves, %1$s?'),)
many('praise.delve', ('Anything there, %1$s?', '¿Hay algo ahí, %1$s?'),)
many('praise.done', ('Your part is done, %1$s! The rest is up to us.', '¡Lo tuyo ya está, %1$s! El resto, a nuestra cuenta.'), ('Done already? I will have to hurry.', '¿Ya has acabado? Voy a tener que espabilar.'))
many('praise.fight', ('I owe you one, %1$s!', '¡Te debo una, %1$s!'), ('With you around one can work in peace.', 'Contigo cerca se trabaja con calma.'))
many('praise.aid', ('Thank you, %1$s. I will not forget it.', 'Gracias, %1$s. No se me olvida.'), ('Much better. You have good hands.', 'Mucho mejor. Tienes buena mano.'))
many('excused', ('Leave it, %1$s, we will finish it.', 'Déjalo, %1$s, ya lo acabamos nosotros.'),)
many('elsewhere', ('Nothing more here. A bit further on.', 'Aquí ya no hay más. Un poco más allá.'), ('This is not enough. Let us try over there.', 'Con esto no basta. Probemos por allí.'))
many('elsewhere.owned', ('Somebody lives close by: here we touch nothing. Further on.', 'Por aquí vive gente: no se toca nada. Más allá.'),)
many('vein.yours', ('There it is. All yours: go in and dig.', 'Ahí la tienes. Toda tuya: entra y pica.'), ('The way is open. The vein is for you, we wait outside.', 'Ya está abierto. La veta es para ti, esperamos fuera.'))
many('noise', ('Hush... Something has heard us. To arms!', 'Chis... Algo nos ha oído. ¡A las armas!'),)

# ---- questions
many('ask.fork', ('The road splits: over the flat, or through the thicket, which is shorter. Which way?', 'El camino se parte: por lo llano, o por la espesura, que ataja. ¿Por dónde?'),)
t(('pick.fork.safe', 'Over the flat, no hurry', 'Por lo llano, sin prisa'), ('pick.fork.safe.hint', 'Longer and quiet', 'Más largo y tranquilo'), ('pick.fork.short', 'Through the thicket', 'Por la espesura'), ('pick.fork.short.hint', 'Half the way. Something may live there; there is more to find', 'La mitad de camino. Puede haber algo; también más que encontrar'))
many('done.fork.safe', ('Over the flat, then. My knees thank you.', 'Por lo llano, pues. Mis rodillas te lo agradecen.'),)
many('done.fork.short', ('Through the thicket. Blades at hand.', 'Por la espesura. Con el acero a mano.'),)
many('ask.risk', ('There is more a bit further on, but we have made noise. Do we go on, or is it enough?', 'Más allá hay más, pero hemos hecho ruido. ¿Seguimos o nos plantamos?'),)
t(('pick.risk.no', 'What we came for is enough', 'Con lo previsto basta'), ('pick.risk.no.hint', 'You finish and share it out', 'Termináis y se reparte'), ('pick.risk.yes', 'A bit more', 'Un poco más'), ('pick.risk.yes.hint', 'More to share and something good on top. Something may come', 'Más que repartir y algo bueno de propina. Puede venir algo'))
many('done.risk.no', ('Sensible. We finish and go.', 'Con cabeza. Acabamos y nos vamos.'),)
many('done.risk.yes', ('That is the spirit! Eyes open, everybody.', '¡Así se habla! Ojo avizor, todos.'),)
many('ask.supper', ('There is not much left for supper. Does anybody have something?', 'Queda poco para cenar. ¿Alguien trae algo?'),)
t(('pick.supper.mine', 'Take some of mine', 'Coged de lo mío'), ('pick.supper.mine.hint', 'You share your food: all of you recover, and they will remember it', 'Compartes tu comida: os reponéis todos, y lo recordarán'), ('pick.supper.none', 'You have no food to spare', 'No llevas comida de sobra'),
  ('pick.supper.each', 'Let everybody eat their own', 'Que cada cual saque lo suyo'), ('pick.supper.each.hint', 'Nothing gained, nothing lost', 'Ni ganas ni pierdes'), ('pick.supper.ask', 'I have nothing: would you give me some?', 'Yo no traigo nada: ¿me dais algo?'), ('pick.supper.ask.hint', 'Two loaves. The stingy ones will grumble', 'Dos panes. A quien sea tacaño no le hará gracia'))
many('done.supper.mine', ('Bless you, %1$s! Tonight nobody goes to bed hungry.', '¡Así da gusto, %1$s! Hoy nadie se acuesta con hambre.'), ('Now this is a supper. Thank you, %1$s.', 'Esto sí que es cenar. Gracias, %1$s.'))
many('done.supper.each', ('Each to their own, then.', 'Pues cada cual a su zurrón.'),)
many('done.supper.ask', ('Where three eat, four eat.', 'Donde comen tres, comen cuatro.'),)
many('ask.sack', ('Look, a bag, with a name sewn on it. There are emeralds in it. What do we do?', 'Mirad, un zurrón, con un nombre bordado. Dentro hay esmeraldas. ¿Qué hacemos?'),)
t(('pick.sack.share', 'Finders keepers', 'Se reparte, y aquí paz'), ('pick.sack.share.hint', '%s emeralds for you. The good-hearted will not like it', '%s esmeraldas para ti. A la gente de buen corazón no le gustará'), ('pick.sack.back', 'We take it back', 'Que vuelva a su sitio'), ('pick.sack.back.hint', 'They will hear of it in %s', 'En %s lo sabrán'))
many('done.sack.share', ('Whoever lost it is far away by now.', 'Quien lo perdiera ya andará lejos.'),)
many('done.sack.back', ('You are honest people, %1$s. I will take it there.', 'Eres buena gente, %1$s. Yo me encargo de llevarlo.'),)

# ---- the end
many('next', ('Well, %1$s? What do we do now?', 'Bueno, %1$s, ¿y ahora qué hacemos?'),)
t(('end.title', 'The outing is over', 'Fin de la salida'), ('end.next', 'And now?', '¿Y ahora qué?'), ('end.all', 'Between all: %s', 'Entre todos: %s'), ('end.all.fight', 'Between all: %s · enemies: %s', 'Entre todos: %s · enemigos abatidos: %s'),
  ('end.got.wood', '%s logs', '%s troncos'), ('end.got.mine', '%s pieces of ore', '%s piezas de mineral'), ('end.got.hunt', '%s pieces', '%s piezas'), ('end.got.gather', '%s handfuls', '%s puñados'), ('end.got.explore', '%s lookouts', '%s miradores'), ('end.got.delve', '%s places searched', '%s sitios registrados'), ('end.got.wander', '%s stops', '%s paradas'),
  ('end.got.wood.one', '%s log', '%s tronco'), ('end.got.mine.one', '%s piece of ore', '%s pieza de mineral'), ('end.got.hunt.one', '%s piece', '%s pieza'), ('end.got.gather.one', '%s handful', '%s puñado'), ('end.got.explore.one', '%s lookout', '%s mirador'), ('end.got.delve.one', '%s place searched', '%s sitio registrado'), ('end.got.wander.one', '%s stop', '%s parada'), ('end.none', 'No luck this time: there was nothing to be had here.', 'Esta vez no ha habido suerte: aquí no había nada.'),
  ('end.mine', 'Your part of the work: %s', 'Lo tuyo: %s'), ('end.slain', 'enemies: %s', 'enemigos: %s'), ('end.healed', 'wounds healed: %s', 'heridas curadas: %s'), ('end.part', 'You take: %s', 'Te llevas: %s'), ('end.nothing', 'the walk', 'el paseo'),
  ('end.fond', '%s and %s think more of you now.', '%s y %s te aprecian más.'), ('end.fond.one', '%s thinks more of you now.', '%s te aprecia más.'), ('end.same', 'They think of you as before.', 'Piensan de ti lo mismo que antes.'), ('end.less', 'You have not made friends today.', 'Hoy no has hecho amistades.'),
  ('end.escort', 'They have arrived safely in %s. Enemies on the way: %s', 'Han llegado a %s sin novedad. Enemigos por el camino: %s'), ('end.home', 'You have come with them to %s. They have shared their table with you.', 'Has llegado con ellos hasta %s. Han compartido su mesa contigo.'), ('end.home.word', 'In %s they will speak well of you.', 'En %s hablarán bien de ti.'),
  ('pick.next.again', 'Once more, %s', 'Otra vuelta, %s'), ('pick.next.again.hint', 'A bit further on', 'Un poco más allá'), ('pick.next.other', 'Better %s', 'Mejor, %s'), ('pick.next.other.hint', 'Something different', 'Por cambiar'), ('pick.next.camp', 'We camp here', 'Acampamos aquí'), ('pick.next.camp.hint', 'Fire, supper and stories until dawn', 'Fuego, cena e historias hasta el alba'),
  ('pick.next.home', 'I will come with you to %s', 'Os acompaño hasta %s'), ('pick.next.home.hint', 'They will speak well of you there', 'Allí hablarán bien de ti'), ('pick.next.invite', '%s, will you come with me?', '%s, ¿te vienes conmigo?'), ('pick.next.invite.free', 'As a companion, out of friendship', 'Por amistad, sin jornal'), ('pick.next.bye', 'Until the next time', 'Hasta la próxima'), ('pick.next.bye.hint', 'You part as friends', 'Os separáis en paz'))
many('done.next.home', ('Then you will taste a decent soup, %1$s.', 'Pues vas a probar una sopa como es debido, %1$s.'),)
many('done.next.camp', ('A good idea. Look for a flat place.', 'Buena idea. Buscad un sitio llano.'),)
