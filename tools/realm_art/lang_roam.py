"""Texts of those who are out in the world: expeditions, adventurers, meetings on the road."""
ID = 'dragon_realms'
TEXTS = {}


def t(*rows):
    for k, en, es in rows: TEXTS[f'roam.{ID}.{k}'] = (en, es)


def many(key, *pairs):
    for i, (en, es) in enumerate(pairs): TEXTS[f'roam.{ID}.{key}.{i}'] = (en, es)


def talk(key, *talks):
    """Talks between two: every one is a list of lines; %1$s is the name of the other one, %2$s the player."""
    for n, lines in enumerate(talks):
        for i, (en, es) in enumerate(lines): TEXTS[f'roam.{ID}.{key}.{n}.{i}'] = (en, es)


TEXTS['entity.dragon_realms.wanderer'] = ('Traveller', 'Viajero')

# ---- who they are
for job, en, m, f in (('farmer', 'Rover', 'Trotamundos', 'Trotamundos'), ('cook', 'Camp cook', 'Cocinero de campaña', 'Cocinera de campaña'), ('merchant', 'Peddler', 'Buhonero', 'Buhonera'), ('smith', 'Travelling smith', 'Herrero ambulante', 'Herrera ambulante'),
                      ('miner', 'Prospector', 'Buscavetas', 'Buscavetas'), ('mage', 'Wandering mage', 'Mago errante', 'Maga errante'), ('tamer', 'Beast tracker', 'Rastreador', 'Rastreadora'), ('hunter', 'Adventurer', 'Aventurero', 'Aventurera'),
                      ('priest', 'Pilgrim', 'Peregrino', 'Peregrina'), ('lord', 'Exile', 'Desterrado', 'Desterrada'), ('beggar', 'Rogue', 'Buscavidas', 'Buscavidas'), ('guard', 'Sword for hire', 'Espada de alquiler', 'Espada de alquiler'), ('knight', 'Knight errant', 'Caballero andante', 'Dama andante')):
    t((f'rover.{job}', en, m), (f'rover.{job}.f', en, f))

t(('purpose.hunt', 'to hunt', 'a cazar'), ('purpose.wood', 'for wood', 'a por leña'), ('purpose.mine', 'for ore', 'a por mineral'), ('purpose.gather', 'for herbs and whatever the land gives', 'a por hierbas y lo que dé el campo'), ('purpose.delve', 'to look into ruins', 'a husmear en unas ruinas'),
  ('purpose.explore', 'to see what lies beyond', 'a ver qué hay más allá'), ('purpose.wander', 'wherever the road leads', 'adonde lleve el camino'), ('purpose.trade', 'with a load for %s', 'con un cargamento para %s'), ('purpose.envoy', 'with a message for %s', 'con un recado para %s'),
  ('purpose.war', 'to settle accounts with %s', 'a ajustar cuentas con %s'))

# ---- at work
many('leave', ('Is everybody here? Then let us go, the day is short.', '¿Estamos todos? Pues andando, que el día es corto.'), ('Bread, water, torches... Good. On our way.', 'Pan, agua, antorchas... Bien. En marcha.'), ('Back before we are missed!', '¡Volvemos antes de que nos echéis de menos!'))
many('fell', ('Watch out, it is coming down!', '¡Cuidado, que cae!'), ('This one is straight. It will do.', 'Este está bien recto. Nos vale.'), ('Good wood. Shame about the squirrels.', 'Buena madera. Lo siento por las ardillas.'), ('One less to go.', 'Uno menos.'))
many('hunt', ('There. Upwind, and quiet.', 'Allí. De cara al viento y sin ruido.'), ('That one. We leave the rest.', 'Ese. Los demás, que críen.'), ('Shh. Dinner.', 'Chis. La cena.'))
many('fish', ('Got one!', '¡Picó!'), ('It is not big, but it is something.', 'Grande no es, pero algo es algo.'), ('Another one for the pan.', 'Otro para la sartén.'))
many('ore', ('There is ore down there. Mind your head.', 'Ahí abajo hay mineral. Cuidado con la cabeza.'), ('See how it shines? Come on.', '¿Veis cómo brilla? Venga.'), ('Bring a light, there is something here.', 'Acercad una luz, que aquí hay algo.'))
many('gallery', ('The vein runs under here. We dig.', 'La veta va por aquí debajo. A picar.'), ('A small gallery, and we close it when we leave.', 'Una galería pequeña, y al irnos la tapamos.'), ('Solid rock. Good, it will not fall on us.', 'Roca firme. Mejor, así no se nos cae encima.'))
many('hard', ('This stone is too much for my pickaxe.', 'Esta piedra puede con mi pico.'), ('Not even with a better pickaxe.', 'Ni con un pico mejor.'))
many('view', ('You can see half the world from here.', 'Desde aquí se ve medio mundo.'), ('I will note it down on the map.', 'Lo apunto en el mapa.'), ('Nobody has been here for a long time.', 'Por aquí no ha pasado nadie en mucho tiempo.'))
many('ruin', ('Look at that. Who would have lived there?', 'Mirad eso. ¿Quién viviría ahí?'), ('Old stones. We look and touch nothing.', 'Piedras viejas. Se mira y no se toca.'), ('I do not like the smell that comes out of there.', 'No me gusta el olor que sale de ahí.'))
many('arrive.wood', ('Good trees. Axes out.', 'Buenos árboles. Sacad las hachas.'), ('Here. And we plant again whatever we fell.', 'Aquí mismo. Y lo que talemos, lo replantamos.'))
many('arrive.mine', ('There must be ore around here.', 'Por aquí tiene que haber mineral.'), ('Listen to the stone. It sounds different.', 'Escuchad la piedra. Suena distinta.'))
many('arrive.hunt', ('Fresh tracks. Quiet now.', 'Huellas frescas. Ahora, silencio.'), ('Good land for hunting.', 'Buena tierra para cazar.'))
many('arrive.gather', ('Half of these are good for something.', 'La mitad de estas sirven para algo.'), ('Do not touch the red ones.', 'Las rojas no las toquéis.'))
many('arrive.delve', ('Eyes open. The old ones built around here.', 'Ojos abiertos. Por aquí construían los antiguos.'),)
many('arrive.explore', ('We are off the map now.', 'Aquí se acaba el mapa.'), ('Let us see what is behind that hill.', 'A ver qué hay detrás de esa loma.'))
many('done.wood', ('Enough wood. Home with it.', 'Ya hay leña de sobra. Andando.'), ('My back says that it is enough.', 'Mi espalda dice que ya vale.'))
many('done.mine', ('Bags full. Let us go before the roof thinks better of it.', 'Zurrones llenos. Vámonos antes de que el techo se arrepienta.'), ('That will do. The stone is not going anywhere.', 'Con esto basta. La piedra no se va a ir.'))
many('done.hunt', ('There will be stew.', 'Habrá guiso.'), ('Enough. The rest can live another day.', 'Suficiente. Los demás, que vivan otro día.'))
many('done.gather', ('Baskets full.', 'Los cestos, llenos.'), ('With this there is medicine for the winter.', 'Con esto hay remedios para todo el invierno.'))
many('done.delve', ('Seen it all. I have had enough of cobwebs.', 'Todo visto. Ya he tenido bastantes telarañas.'),)
many('done.explore', ('One blank less on the map.', 'Un hueco menos en el mapa.'),)
many('nothing', ('Nothing here. Another day.', 'Aquí no hay nada. Otro día será.'), ('A whole walk for nothing.', 'Tanta caminata para nada.'))
many('flee', ('There are too many! Back!', '¡Son demasiados! ¡Atrás!'), ('Run! We come back for them later!', '¡Corred!'))
many('won', ('That was it. Is everybody in one piece?', 'Se acabó. ¿Estáis enteros?'), ('One monster less.', 'Un bicho menos.'), ('And I had just cleaned the blade.', 'Y yo que acababa de limpiar la hoja.'))
t(('dead.0', 'No... %s...', 'No... %s...'), ('dead.1', '%s has fallen!', '¡%s ha caído!'), ('dead.2', 'Rest, %s. The road is ours now.', 'Descansa, %s. Ya seguimos nosotros.'))

# ---- the camp
many('camp', ('Whoever is not cooking washes up.', 'Quien no cocine, friega.'), ('Feet by the fire. At last.', 'Los pies al fuego. Por fin.'), ('Nobody goes any further today.', 'Por hoy no se anda más.'))
many('bare', ('We rest here. No tents: this land has an owner.', 'Descansamos aquí. Sin tiendas, que esta tierra es de alguien.'), ('We make do with a cloak tonight.', 'Esta noche nos apañamos con la capa.'))
many('sleep', ('I take the first watch.', 'La primera guardia es mía.'), ('To bed. Tomorrow there is a long way to go.', 'A dormir, que mañana hay camino.'))
many('morning', ('Up! The sun does not wait.', '¡Arriba! Que el sol no espera.'), ('Pick everything up. Nothing stays here.', 'Recogedlo todo. Aquí no se queda nada.'))
many('on', ('Come on, on with it.', 'Venga, en marcha.'), ('As if nobody had been here. Let us go.', 'Como si no hubiera pasado nadie. Vamos.'))
talk('fire',
     [('Did you ever see the sea, %1$s?', '¿Has visto alguna vez el mar, %1$s?'), ('Once. It did not stop moving. I did not trust it.', 'Una vez. No paraba quieto. No me fie.')],
     [('My grandmother said that dragons count the campfires.', 'Mi abuela decía que los dragones cuentan las hogueras.'), ('And what for?', '¿Y para qué?'), ('To know where dinner is.', 'Para saber dónde está la cena.'), ('Your grandmother slept very little.', 'Tu abuela dormía poco, ¿no?')],
     [('Tell the one about the troll and the bridge.', 'Cuenta la del trol y el puente.'), ('Again? The troll dies.', '¿Otra vez? El trol se muere.'), ('Now you have spoilt it.', 'Ya la has fastidiado.')],
     [('What will you do with your part?', '¿Qué vas a hacer con tu parte?'), ('A roof that does not leak. And you?', 'Un tejado sin goteras. ¿Y tú?'), ('Boots. Always boots.', 'Botas. Siempre botas.')],
     [('Listen... do you hear that?', 'Escucha... ¿lo oyes?'), ('It is my stomach.', 'Son mis tripas.')],
     [('%1$s, you snore.', '%1$s, roncas.'), ('I keep the monsters away. You are welcome.', 'Así no se acercan los monstruos. De nada.')])
talk('chat',
     [('Are you sure that it is this way?', '¿Seguro que es por aquí?'), ('Completely. Almost.', 'Segurísimo. Casi.')],
     [('How far is it?', '¿Queda mucho?'), ('Less than when you asked before.', 'Menos que cuando lo has preguntado antes.')],
     [('It smells like rain.', 'Huele a lluvia.'), ('That is you, %1$s.', 'Eso eres tú, %1$s.')],
     [('If we meet a dragon, you go first.', 'Si sale un dragón, tú delante.'), ('Why me?', '¿Por qué yo?'), ('You run slower. It is mathematics.', 'Porque corres menos. Son matemáticas.')],
     [('Did you bring the bread?', '¿Has traído el pan?'), ('I thought that you had it.', 'Creía que lo llevabas tú.')],
     [('They say that somebody cleared a whole dungeon alone.', 'Dicen que alguien limpió una mazmorra entera sin ayuda.'), ('They say many things in taverns.', 'En las tabernas se dicen muchas cosas.')],
     [('My boots have a hole.', 'Se me ha roto la bota.'), ('Your boots are a hole with leather around it.', 'Tu bota es un agujero con cuero alrededor.')],
     [('One of these days I settle down.', 'Un día de estos me asiento.'), ('You said that five winters ago.', 'Eso lo dijiste hace cinco inviernos.')])

# ---- they see somebody
talk('seen.any', [('Somebody is coming.', 'Viene alguien.'), ('I see it. Easy.', 'Lo veo. Tranquilidad.')], [('Look, over there.', 'Mira, allí.'), ('Friend or trouble?', '¿Amistad o problemas?')], [('We are not alone.', 'No estamos solos.'), ('Hands where they can be seen, just in case.', 'Las manos a la vista, por si acaso.')])
talk('seen.friend', [('Look who is there!', '¡Mira quién anda ahí!'), ('%2$s? Here?', '¿%2$s? ¿Por aquí?')], [('That walk... It is %2$s.', 'Esos andares... Es %2$s.')])
talk('seen.rob', [('Look what a full bag.', 'Mira qué bolsa más llena.'), ('Leave the talking to me.', 'Déjame hablar a mí.')], [('Somebody alone. How careless.', 'Qué poco cuidado, andar así por aquí.'), ('Close the way on that side.', 'Tú cierra por ese lado.')])
talk('seen.foe', [('That face... It cannot be.', 'Esa cara... No puede ser.'), ('It is %2$s. Get ready.', 'Es %2$s. Preparaos.')])

many('greet', ('Good road!', '¡Buen camino!'), ('Hello there!', '¡Buenas!'), ('Health and good boots!', '¡Salud y buenas botas!'), ('Mind the holes further on.', 'Cuidado con los hoyos más adelante.'), ('Good day. Good weather to walk.', 'Buenos días. Buen tiempo para andar.'))
many('greet.again', ('Hello again, %1$s!', '¡Otra vez tú, %1$s! ¡Buen camino!'), ('Small world, %1$s.', 'Qué pequeño es el mundo, %1$s.'), ('%1$s! Still alive, I see.', '¡%1$s! Veo que sigues de una pieza.'))
many('greet.night', ('Bad hours to be walking about.', 'Malas horas para andar por ahí.'), ('Good night... if it lets us.', 'Buenas noches... si nos dejan.'))
many('wary', ('Hm. Go on, go on.', 'Hum. Sigue, sigue.'), ('I have my eye on you.', 'No te quito ojo.'), ('We want no trouble.', 'No queremos líos.'))
many('warm', ('Hey, wait! It is good to see a face out here.', '¡Eh, espera! Da gusto ver una cara por aquí.'), ('Hello! Do you come from far?', '¡Hola! ¿Vienes de lejos?'), ('Come closer, we do not bite. Well, %1$s... that is your name, is it not?', '¡Ven, acércate, que no mordemos!'))
many('warm.again', ('%1$s! We were just talking about you.', '¡%1$s! Justo hablábamos de ti.'), ('Look, it is %1$s! How is it going?', '¡Anda, %1$s! ¿Cómo te va?'))
many('warm.friend', ('%1$s, dear friend! Come here!', '¡%1$s de mi vida! ¡Ven aquí!'), ('What a joy, %1$s! Sit with us for a while.', '¡Qué alegría, %1$s! Quédate un rato con nosotros.'))

many('hail', ('Halt! Who are you?', '¡Alto! ¿Quién eres?'), ('Stop right there! Who goes?', '¡Quieto ahí! ¿Quién va?'), ('Not one step more! Your name!', '¡Ni un paso más! ¡Tu nombre!'))
many('hail.again', ('Did you not hear me? Who are you?', '¿No me has oído? ¿Quién eres?'), ('I am still waiting for an answer.', 'Sigo esperando una respuesta.'))
many('shoo', ('Hey! We were here first.', '¡Eh! Aquí hemos llegado antes.'), ('This place is taken. Go your way.', 'Este sitio está cogido. Sigue tu camino.'))
many('shoo.again', ('Are you still here?', '¿Todavía sigues ahí?'), ('I will not say it a third time.', 'No lo voy a decir tres veces.'))
many('rob', ('Halt! Your purse or your life!', '¡Alto ahí! ¡La bolsa o la vida!'), ('Nice day to lose some weight. The purse!', 'Bonito día para aligerar peso. ¡La bolsa!'), ('Toll of the road. We collect it.', 'Peaje del camino. Lo cobramos nosotros.'))
many('rob.again', ('I am losing my patience.', 'Se me acaba la paciencia.'), ('The purse. Now.', 'La bolsa. Ya.'))
many('rob.now', ('You wanted it so.', 'Tú lo has querido.'), ('Then the hard way!', '¡Pues por las malas!'))
many('rob.runs', ('It is getting away! After it!', '¡Que se escapa! ¡A por la bolsa!'),)
many('foe', ('You! I know who you are, %1$s!', '¡Tú! ¡Sé quién eres, %1$s!'), ('%1$s! There is an account to settle!', '¡%1$s! ¡Tenemos una cuenta pendiente!'))
many('mute', ('No tongue? Then keep away from us.', '¿No tienes lengua? Pues aléjate de nosotros.'), ('Very well. I will remember your face.', 'Muy bien. Me quedo con tu cara.'))
many('gone', ('That is it, on your way.', 'Eso, sigue tu camino.'), ('Gone. Better so.', 'Se va. Mejor.'))
many('warn', ('Last warning. Go away!', 'Último aviso. ¡Largo!'), ('Leave now, or we will throw you out!', '¡Vete ahora o te echamos nosotros!'))
many('attack', ('At them!', '¡A por todas!'), ('Now!', '¡Ahora!'), ('You will be sorry!', '¡Te vas a arrepentir!'))
many('escaped', ('And do not come back!', '¡Y no vuelvas!'), ('Let it go. It is not worth the run.', 'Déjalo. No vale la carrera.'))
many('yield', ('Enough! Enough! You win!', '¡Basta! ¡Basta! ¡Tú ganas!'),)
many('spare', ('Stop! That is enough. Leave, and do not come back.', '¡Quietos! Ya basta. Vete y no vuelvas.'),)
many('spare.rob', ('You can hardly stand. The purse, and you live to tell it.', 'Casi no te tienes en pie. La bolsa, y vives para contarlo.'),)
many('push', ('Hey! What are you doing?', '¡Eh! ¿Qué haces?'), ('Careful with that!', '¡Cuidado con eso!'), ('Do that again and we are going to have a problem.', 'Hazlo otra vez y tenemos un problema.'))

t(('hint.hail', 'They want to know who you are: right click to answer, or walk away', 'Quieren saber quién eres: responde con clic derecho, o aléjate'), ('hint.danger', 'Right click to talk, walk away slowly, or get ready', 'Clic derecho para hablar, vete sin correr o prepárate'),
  ('hint.warned', 'They are about to attack: get away from here', 'Van a atacar: aléjate'), ('hint.spare', 'They have stopped: talk, leave, or strike again', 'Se han parado: habla, vete o vuelve a golpear'), ('hint.plea', 'They need help: speak with them', 'Necesitan ayuda: habla con ellos'))

# ---- the questions
many('hail.ask', ('Who are you, and what are you doing around here?', '¿Quién eres y qué haces por aquí?'), ('There are all sorts of people on the roads. Which sort are you?', 'Por los caminos anda gente de toda clase. ¿Tú de cuál eres?'))
many('shoo.ask', ('We found this place. Why should we share it?', 'Este sitio lo hemos encontrado nosotros. ¿Por qué íbamos a compartirlo?'), ('What have you lost here?', '¿Se te ha perdido algo por aquí?'))
many('rob.ask', ('Let us make it easy. You leave something here, and everybody goes on in one piece.', 'Vamos a hacerlo fácil. Dejas algo aquí y todos seguimos de una pieza.'), ('We are reasonable people. How much is a quiet walk worth to you?', 'Somos gente razonable. ¿Cuánto vale para ti un paseo tranquilo?'))
many('foe.ask', ('We have not forgotten what you did. Give me one reason to let you go.', 'No hemos olvidado lo que hiciste. Dame una razón para dejarte marchar.'),)
t(('say.who', 'I am %s', 'Soy %s'), ('say.who.from', 'I am %s, from %s', 'Soy %s, de %s'), ('say.food', 'Are you hungry? I have food', '¿Tenéis hambre? Llevo comida'), ('say.ask', 'And what are you doing here?', '¿Y vosotros, qué hacéis aquí?'), ('say.trade', 'I would like to trade', 'Me gustaría comprar o vender'),
  ('say.bluff', 'I come on behalf of %s', 'Vengo de parte de %s'), ('say.bluff.rover', 'I am a friend of a friend of yours', 'Soy amistad de un conocido vuestro'), ('say.scare', 'Out of my way, or you will regret it', 'Apartaos o lo vais a lamentar'), ('say.go', 'Nobody. I am leaving', 'Nadie. Ya me iba'),
  ('say.pay', 'Take it, and leave me alone', 'Tomad y dejadme en paz'), ('say.fine', 'Take this for the damage', 'Tomad esto por los daños'), ('say.only.food', 'I only carry food. Take some', 'Solo llevo comida. Coged algo'), ('say.scare.rob', 'You have no idea whom you are talking to', 'No sabéis con quién os la jugáis'),
  ('say.bluff.rob', 'The guards are right behind me', 'La guardia viene justo detrás'), ('say.sorry', 'I have changed. Let me make up for it', 'He cambiado. Dejadme compensarlo'), ('say.fight', 'Come and take it', 'Venid a por ella'), ('say.go.quick', 'I am going, I am going', 'Me voy, me voy'), ('say.go.hint', 'and really walk away', 'y aléjate de verdad'),
  ('say.cure', 'Take this: %s', 'Toma esto: %s'), ('say.cure.none', 'I have nothing to heal with', 'No llevo nada para curar'), ('say.cure.hint', 'a healing potion, or good food', 'una poción de curación o buena comida'), ('say.help', 'Count on me', 'Contad conmigo'), ('say.cannot', 'I am sorry, I cannot', 'Lo siento, no puedo'),
  ('say.lead', 'Come on, I will take you back to the others', 'Vamos, te llevo con los demás'), ('say.later', 'Wait here a little longer', 'Aguanta aquí un poco más'))
many('and.you', ('And you?', '¿Y tú?'), ('Your turn.', 'Te toca.'), ('Now you: who are you?', 'Ahora tú: ¿quién eres?'))
many('ok.name', ('%1$s, then. Sorry about the tone; one never knows out here.', 'Así que %1$s. Perdona el tono; por aquí nunca se sabe.'), ('Well met, %1$s. Lower the weapons, everybody.', 'Mucho gusto, %1$s. Venga, bajad las armas.'))
many('ok.famous', ('%1$s? THE %1$s? They sing about you in the taverns!', '¿%1$s? ¿%1$s en persona? ¡Si en las tabernas cantan tus hazañas!'),)
many('ok.shoo', ('%1$s, eh? All right, there is enough for everybody.', '¿%1$s, eh? Bueno, hay sitio para todos.'),)
many('ok.food', ('You should have started with that! Sit down.', '¡Haber empezado por ahí! Siéntate.'), ('Whoever shares bread is no enemy.', 'Quien reparte el pan no es enemigo.'))
many('ok.trade', ('Business is always welcome. Let us see.', 'Para los negocios siempre hay tiempo. A ver.'),)
many('ok.bluff', ('Ah, why did you not say so? Go on, go on.', 'Ah, ¿y por qué no lo has dicho antes? Pasa, pasa.'),)
many('ok.scare', ('E-easy. We were leaving anyway.', 'T-tranquilidad. Si ya nos íbamos.'), ('No need for that. Go on.', 'No hace falta ponerse así. Pasa.'))
many('ok.go', ('Good. Mind the road.', 'Bien. Cuidado por el camino.'), ('Then good luck.', 'Pues suerte.'))
many('no.name', ('%1$s... I do not like how that sounds. Leave.', 'No me gusta cómo suena. Vete.'), ('I have heard that name, and nothing good.', 'He oído ese nombre, y nada bueno.'))
many('no.bluff', ('Liar. I know everybody there.', 'Mentira. Allí conozco a todo el mundo.'), ('Sure. And I am the king.', 'Claro. Y yo soy el rey.'))
many('no.scare', ('Did you hear that? How funny.', '¿Habéis oído eso? Qué gracia.'), ('Bigger ones have said that to me.', 'Eso me lo ha dicho gente más grande.'))
many('no.trade', ('We buy nothing from strangers. Go.', 'A desconocidos no les compramos nada. Largo.'),)
many('ok.pay', ('A pleasure. If anybody asks, you have not seen us.', 'Un placer. Si alguien pregunta, no nos has visto.'), ('See how easy? Good road.', '¿Ves qué fácil? Buen camino.'))
many('ok.fine', ('It does not fix it, but it is something. Go in peace.', 'No lo arregla, pero algo es. Ve en paz.'),)
many('ok.only.food', ('Well... we have not eaten since yesterday. Go on.', 'Bueno... llevamos desde ayer sin comer. Anda, sigue.'),)
many('no.only.food', ('Food too, fine. And now the purse.', 'La comida también, vale. Y ahora, la bolsa.'),)
many('ok.scare.rob', ('It was a joke! We were just leaving!', '¡Era broma! ¡Ya nos íbamos!'), ('Not worth it. Everybody back.', 'No compensa. Atrás todos.'))
many('no.scare.rob', ('Enough talk!', '¡Basta de charla!'),)
many('ok.bluff.rob', ('The guards? Scatter!', '¿La guardia? ¡Dispersaos!'),)
many('no.bluff.rob', ('I see no guards. I see a liar.', 'No veo guardias. Veo a alguien que miente.'),)
many('ok.sorry', ('Everybody deserves another chance. One.', 'Todo el mundo merece otra oportunidad. Una.'),)
many('no.sorry', ('Pretty words. What else?', 'Bonitas palabras. ¿Qué más?'),)
many('ok.fight', ('As you like!', '¡Como quieras!'),)
many('ok.go.quick', ('Quick, before I change my mind.', 'Rápido, antes de que me arrepienta.'),)

# ---- they need help
many('plea.hurt', ('Hey! Please, help! We have somebody badly hurt!', '¡Eh! ¡Ayuda, por favor! ¡Llevamos a alguien malherido!'),)
many('plea.lost', ('Have you seen anybody? One of ours is missing!', '¿Has visto a alguien? ¡Nos falta uno de los nuestros!'),)
many('plea.beast', ('Do not go that way! There is a beast!', '¡No vayas por ahí! ¡Hay una bestia!'),)
many('plea.hurt.ask', ('It is %1$s. The wound does not close and we have nothing left. Do you have anything?', 'Es %1$s. La herida no se cierra y ya no nos queda nada. ¿Llevas algo que sirva?'),)
many('plea.lost.ask', ('%1$s went for water and has not come back. %2$s, the trace is lost. Will you help us look?', '%1$s fue a por agua y no ha vuelto. %2$s, se pierde el rastro. ¿Nos ayudas a buscar?'),)
many('plea.beast.ask', ('They call it %1$s. %2$s, that is where it lurks, and it is too much for us alone. Will you come with us?', 'La llaman %1$s. %2$s, por ahí ronda, y nosotros solos no podemos. ¿Vienes con nosotros?'),)
many('plea.yes', ('Thank you! We will not forget it.', '¡Gracias! No lo olvidaremos.'),)
many('plea.no', ('I understand. We will manage somehow.', 'Lo entiendo. Ya nos apañaremos.'),)
many('thanks', ('We owe you one, %1$s. A big one. Take this.', 'Te debemos una, %1$s. Y bien gorda. Toma, para ti.'), ('If it were not for you, %1$s... Take it, please.', 'Si no llega a ser por ti, %1$s... Cógelo, por favor.'))
many('groan', ('Here! I am here!', '¡Aquí! ¡Estoy aquí!'), ('It hurts...', 'Cómo duele...'), ('Is anybody there?', '¿Hay alguien?'))
many('lost.found', ('At last a face! I twisted my foot. Has %1$s sent you?', '¡Por fin alguien! Me torcí el pie. ¿Te manda %1$s?'),)
many('lost.led', ('Slowly, please. I follow you.', 'Despacio, por favor. Te sigo.'),)
many('lost.wait', ('I am not going anywhere, that is for sure.', 'De aquí no me muevo, eso seguro.'),)
many('found', ('There you are! What a fright!', '¡Ahí estás! ¡Menudo susto!'),)
many('managed', ('It is over. We can go on.', 'Ya ha pasado. Podemos seguir.'),)
for i, (en, es) in enumerate((('Black Fang', 'Colmillo Negro'), ('Old Gnawer', 'Vieja Roehuesos'), ('The Grinder', 'Trituradora'), ('Nightmaw', 'Fauces de Noche'), ('The Widowmaker', 'Hacedora de Viudas'), ('Rotclaw', 'Garra Podrida'))): t((f'beast.{i}', en, es))

# ---- talking in peace
many('hello', ('Tell me.', 'Dime.'), ('A moment to breathe is always welcome. What is it?', 'Un respiro siempre viene bien. ¿Qué hay?'), ('Good road, %1$s. What do you need?', 'Buen camino, %1$s. ¿Qué necesitas?'))
many('hello.friend', ('%1$s! For you there is always time.', '¡%1$s! Para ti siempre hay tiempo.'), ('What do you need, friend?', '¿Qué te hace falta? Ya sabes que lo que sea.'))
many('hello.fellow', ('Everything all right, %1$s?', '¿Todo bien, %1$s?'), ('We make a good team, do we not?', 'Hacemos buen equipo, ¿eh?'))
many('hello.camp', ('Come closer to the fire, it is cold.', 'Arrímate al fuego, que refresca.'), ('Quiet, some of us are already asleep.', 'Habla bajito, que hay quien ya duerme.'))
many('hello.work', ('Quick, there is work to do.', 'Rápido, que hay faena.'), ('Do you come to look or to help?', '¿Vienes a mirar o a echar una mano?'))
many('hello.cold', ('You. Be brief.', 'Tú. Sé breve.'), ('I have nothing to say to you.', 'Poco tengo yo que hablar contigo.'))
many('doing', ('We are out %1$s.', 'Vamos %1$s.'), ('The usual: %1$s.', 'Lo de siempre: %1$s.'))
t(('doing.so_far', 'We have %s so far.', 'Llevamos %s.'), ('ask.doing', 'What are you up to?', '¿Qué andáis haciendo?'), ('ask.news', 'What have you seen around here?', '¿Qué habéis visto por aquí?'), ('ask.self', 'Tell me about yourself', 'Háblame de ti'), ('ask.fire', 'Is there room by the fire?', '¿Me hacéis sitio en el fuego?'), ('ask.fire.hint', 'something hot, and company', 'algo caliente y compañía'), ('ask.join', 'Can I come with you?', '¿Puedo ir con vosotros?'), ('ask.hunt', 'Shall we hunt together?', '¿Cazamos juntos?'), ('ask.escort', 'I will go with you to %s', 'Os acompaño hasta %s'),
  ('ask.part', 'This is where our ways part', 'Aquí nos separamos'), ('ask.recruit', 'Will you come with me?', '¿Te vienes conmigo?'), ('ask.hire', 'I am looking for company, and I pay', 'Busco compañía, y pago'), ('ask.tale', 'How was the journey?', '¿Qué tal la salida?'))
many('news.none', ('Nothing but trees and hills.', 'Nada más que árboles y cuestas.'), ('Quiet, all of it. Too quiet, if you ask me.', 'Todo tranquilo. Demasiado, si me preguntas.'), ('We have found bones today. Fresh ones. Be careful.', 'Hoy hemos encontrado huesos. Frescos. Ten cuidado.'))
many('self', ('I am %1$s. I have no house, but I have never lacked a roof of stars.', 'Me llamo %1$s. Casa no tengo, pero techo de estrellas nunca me falta.'), ('%1$s, at your service. If I am good at something, it is this: %2$s.', '%1$s, para servirte. Si algo se me da bien, es esto: %2$s.'), ('They call me %1$s. I have walked more than most horses.', 'Me llaman %1$s. He andado más que muchos caballos.'))
many('self.place', ('I am %1$s, from %2$s. My thing is this: %3$s. But now and then one has to stretch the legs.', 'Soy %1$s, de %2$s. Lo mío es esto: %3$s. Pero de vez en cuando hay que estirar las piernas.'),)
many('fire.ok', ('Of course, %1$s. Take a bowl, it is still hot.', 'Claro que sí, %1$s. Coge un cuenco, que aún está caliente.'), ('Where three eat, four eat. Sit down.', 'Donde comen tres, comen cuatro. Siéntate.'))
many('fire.again', ('Leave some for the others!', '¡Deja algo para los demás!'),)
many('ok.join', ('One more pair of hands? Come along, %1$s!', '¿Un par de manos más? ¡Vente, %1$s!'), ('Good. We share everything in equal parts.', 'Hecho. Y al final, a partes iguales.'))
many('no.join', ('Thanks, but we do not know you well enough.', 'Gracias, pero aún no te conocemos lo bastante.'), ('We are enough already.', 'Ya somos bastantes.'))
many('no.join.again', ('I have already said no. Ask me later.', 'Ya te he dicho que no. Pregúntame más tarde.'),)
many('ok.part', ('It was a pleasure, %1$s. Until the next road.', 'Ha sido un placer, %1$s. Hasta el próximo camino.'),)
many('share', ('Here is your part, %1$s. You have earned it.', 'Aquí tienes tu parte, %1$s. Te la has ganado.'), ('Equal parts, as agreed.', 'A partes iguales, como dijimos.'))
many('goes', ('Take care of %1$s, %2$s. And you, write now and then!', 'Cuídate mucho, %1$s. Y tú, %2$s, ¡que vuelva de una pieza!'), ('Good luck, %1$s. There will always be a place by our fire.', 'Suerte, %1$s. En nuestro fuego siempre tendrás sitio.'))

# ---- told by the system
t(('joined.escort', 'You go with %s: %s. They pay on arrival.', 'Vas con %s y los suyos: %s. Al llegar os pagan.'), ('joined', 'You go with %s: %s. What there is in the end is shared.', 'Vas con la cuadrilla de %s: %s. Lo que saquéis se reparte.'), ('lost', 'You have lost sight of the others: they go on without you.', 'Has perdido de vista a la cuadrilla: siguen sin ti.'),
  ('shared', 'Your part: %s', 'Tu parte: %s'), ('shared.none', 'There was nothing to share this time, but they will remember you.', 'Esta vez no había nada que repartir, pero se acordarán de ti.'), ('reward', '%s gives you: %s × %s', '%s te da: %s × %s'),
  ('freed', 'These ones will rob nobody any more.', 'Estos ya no asaltarán a nadie más.'), ('word.good', 'In %s they speak well of you: somebody has told how you behaved on the road.', 'En %s hablan bien de ti: alguien ha contado cómo te portaste en el camino.'),
  ('word.bad', 'In %s they speak badly of you: somebody has told what happened on the road.', 'En %s hablan mal de ti: alguien ha contado lo que pasó en el camino.'), ('word.crime', 'In %s they know what you did on the road: they ask %s emeralds for it.', 'En %s ya saben lo que hiciste en el camino: piden %s esmeraldas por ello.'))
t(('goal', 'With %s and company', 'Con %s y compañía'), ('goal.help', 'You gave your word', 'Has dado tu palabra'), ('goal.lost', 'Find %s', 'Encuentra a %s'), ('goal.lost.back', 'Take %s back to the others', 'Lleva a %s con los suyos'), ('goal.beast', 'Bring down %s', 'Acabad con %s'), ('goal.hurt', 'Heal %s', 'Cura a %s'))

# ---- told at home
many('tale.wood', ('We brought %1$s logs, and planted as many trees.', 'Trajimos %1$s troncos, y plantamos otros tantos árboles.'),)
many('tale.mine', ('Dust up to the ears, but %1$s good stones.', 'Polvo hasta las orejas, pero %1$s buenas piedras.'),)
many('tale.hunt', ('Good hunting. There was meat for everybody.', 'Buena caza. Hubo carne para todos.'),)
many('tale.gather', ('My back is broken from bending down, but the pantry is full.', 'Tengo la espalda molida de tanto agacharme, pero la despensa está llena.'),)
many('tale.delve', ('We looked into some ruins. I still dream of them.', 'Estuvimos husmeando en unas ruinas. Todavía sueño con ellas.'),)
many('tale.explore', ('I have seen valleys that are on no map.', 'He visto valles que no salen en ningún mapa.'),)
many('tale.trade', ('The caravan arrived, and so did we. That is not little.', 'La caravana llegó, y nosotros también. Que no es poco.'),)
many('tale.envoy', ('I carried the message. The answer is not for me to tell.', 'Llevé el recado. La respuesta no me toca contarla a mí.'),)
many('tale.war', ('I would rather not talk about it.', 'Prefiero no hablar de eso.'),)
many('tale.wander', ('Up and down, without hurry.', 'De acá para allá, sin prisa.'),)
many('tale.lost', ('But not all of us came back.', 'Pero no volvimos todos.'),)
many('tale.slain', ('We had to fight now and then. Nothing that a bandage does not fix.', 'Hubo que pelear alguna vez. Nada que no arregle una venda.'),)
many('tale.you', ('And we met you, which I was glad of.', 'Y nos encontramos contigo, que me alegró.'),)
many('tale.you.bad', ('And you, you know what happened with you.', 'Y contigo... ya sabes lo que pasó contigo.'),)
many('tale.other', ('We met %1$s on the way.', 'Por el camino nos cruzamos con %1$s.'),)

# ---- two parties meet
many('cross.war', ('Those are from the other side! At them!', '¡Esos son del otro bando! ¡A por ellos!'),)
many('cross.robbed', ('Robbers! Cover yourselves!', '¡Asaltantes! ¡Cubríos!'),)
talk('cross',
     [('Good road! Is the way clear further on?', '¡Buen camino! ¿Está despejado más adelante?'), ('Clear, but muddy. Mind the ford.', 'Despejado, pero con barro. Cuidado con el vado.'), ('Take this, we have too much of it.', 'Tomad, que de esto nos sobra.')],
     [('You look as if you had slept on stones.', 'Traéis cara de haber dormido sobre piedras.'), ('On stones and with wolves. And you?', 'Sobre piedras y con lobos. ¿Y vosotros?'), ('On moss. One has to know the places.', 'Sobre musgo. Es cuestión de conocer los sitios.')],
     [('Any news from the villages?', '¿Alguna noticia de los pueblos?'), ('Bread is dearer and the ale is worse.', 'El pan más caro y la cerveza peor.'), ('Then nothing new.', 'Vamos, lo de siempre.')])

TEXTS['bond.dragon_realms.news.left.road'] = ('%s takes to the road again', '%s vuelve a los caminos')
for i, (en, es) in enumerate((('Good luck. The road will bring us together again.', 'Suerte. Ya nos volverá a juntar el camino.'), ('It was good while it lasted. Look for the smoke of my fire.', 'Fue bonito mientras duró. Busca el humo de mi hoguera.'))): TEXTS[f'bond.dragon_realms.bye.road.{i}'] = (en, es)

# ---- they come over
many('better', ('This is better than what I had.', 'Esto es mejor que lo que llevaba.'), ('Look at that. It suits me.', 'Mira tú. Pues me queda bien.'))
many('give.food', ('You look as if you had not eaten for days, %1$s. Take, and do not argue.', 'Tienes cara de llevar días sin comer, %1$s. Toma, y no me discutas.'),)
many('offer', ('We are going %2$s. One more would do us good. Are you coming, %1$s?', 'Vamos %2$s. Nos vendría bien alguien más. ¿Te apuntas, %1$s?'), ('Do you have something better to do, %1$s? We are going %2$s, and we share it all.', '¿Tienes algo mejor que hacer, %1$s? Vamos %2$s, y lo repartimos todo.'))
many('offer.hunt', ('There is game around here, %1$s. Shall we hunt together?', 'Por aquí hay caza, %1$s. ¿Vamos juntos?'), ('The pot is empty and the land is full. Hunt with us, %1$s?', 'La olla está vacía y el campo, lleno. ¿Cazas con nosotros, %1$s?'))
many('offer.no', ('Another time, then. The road is long.', 'Otra vez será. El camino es largo.'), ('No harm done. What else?', 'No pasa nada. ¿Algo más?'))
many('by_the_way', ('By the way, %1$s:', 'Por cierto, %1$s:'), ('Listen to this, %1$s.', 'Escucha esto, %1$s.'))
t(('say.offer.yes', 'I am in', 'Me apunto'), ('say.offer.no', 'Not today', 'Hoy no'))

t(('runes', '%s runes', '%s runas'), ('say.thing', 'Keep this: %s', 'Quedaos con esto: %s'), ('say.nothing', 'I carry nothing, look', 'No llevo nada encima, mirad'))
many('ok.nothing', ('Not even crumbs... Go, go, before I give YOU something.', 'Ni las migas... Anda, vete, que al final te doy yo algo.'), ('What bad luck we have. Go on.', 'Menudo ojo tenemos. Tira, tira.'))
many('no.nothing', ('Everybody says that. Turn out your pockets.', 'Eso dicen todos. A ver esos bolsillos.'),)

many('foe.again', ('I am still waiting for that reason.', 'Sigo esperando esa razón.'), ('Say something, or leave.', 'Di algo o márchate.'))
many('takes', ('I take what is mine. And you, have that wound looked at.', 'Cojo lo mío y me voy. Y tú, que te miren esa herida.'),)
for k, en, es in (('panel', 'Panel of an outing', 'Panel de la salida'), ('panel.tip', 'What you and the travellers are doing, at the right', 'Lo que estáis haciendo tú y los viajeros, a la derecha'), ('panel.full', 'Whole', 'Entero'), ('panel.small', 'Small', 'Pequeño'), ('panel.off', 'Hidden', 'Oculto'),
                  ('marks', 'Signs of work', 'Señales de trabajo'), ('marks.tip', 'Over the trees, ore and prey with which you can lend a hand', 'Sobre los árboles, menas y presas en las que puedes echar una mano'), ('tags', 'What each one does', 'Qué hace cada uno'), ('tags.tip', 'Over the heads of those who go with you', 'Encima de quienes van contigo')):
    TEXTS[f'roam.{ID}.option.{k}'] = (en, es)
