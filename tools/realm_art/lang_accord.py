"""Texts of what goes on between places: accords, wars, caravans, treaties and the chart of the realms."""
ID = 'dragon_realms'
TEXTS = {}


def t(prefix, *rows):
    for k, en, es in rows: TEXTS[f'{prefix}.{ID}.{k}'] = (en, es)


def many(prefix, key, *pairs):
    for i, (en, es) in enumerate(pairs): TEXTS[f'{prefix}.{ID}.{key}.{i}'] = (en, es)


for k, en, es in (('farming', 'the fields', 'el campo'), ('herding', 'the herds', 'el ganado'), ('lumber', 'the woods', 'el bosque'), ('mining', 'the mine', 'la mina'), ('craft', 'crafts', 'la artesanía'), ('trade', 'trade', 'el comercio'),
                  ('hunting', 'hunting', 'la caza'), ('holy', 'the temple', 'el templo'), ('arms', 'the forge', 'la forja'), ('arcane', 'magic', 'la magia')):
    TEXTS.setdefault(f'livelihood.{ID}.{k}', (en, es))

A = 'accord'
t(A, ('state.ally', 'Allies', 'Aliados'), ('state.friend', 'Friends', 'Amigos'), ('state.neutral', 'Neighbours', 'Vecinos'), ('state.rival', 'Rivals', 'Rivales'), ('state.war', 'At war', 'En guerra'), ('state.truce', 'Truce', 'Tregua'))
for k, en, es, by_en, by_es in (
        ('trade', 'they trade with each other', 'comercian entre sí', '%s looked after a caravan', '%s cuidó de una caravana'),
        ('gift', 'they sent presents', 'se mandaron regalos', '%s brought presents', '%s llevó regalos'),
        ('aid', 'one helped the other in bad times', 'uno ayudó al otro en un mal año', '%s brought help', '%s llevó ayuda'),
        ('feast', 'they celebrated a feast together', 'celebraron juntos una fiesta', '', ''), ('wedding', 'a wedding has joined them', 'los unió una boda', '', ''),
        ('hunt', 'they went hunting together', 'salieron de caza juntos', '', ''), ('spoken', 'somebody put in a good word', 'alguien habló bien del otro', '%s put in a good word', '%s medió entre ellos'),
        ('treaty', 'they signed a treaty', 'firmaron un tratado', 'the treaty that %s brought', 'el tratado que llevó %s'),
        ('border', 'a quarrel over the boundary stones', 'una pelea por los mojones', '', ''), ('insult', 'an insult at the market', 'un insulto en el mercado', '', ''),
        ('thieves', 'some sheep that never came back', 'unas ovejas que no volvieron', '', ''), ('toll', 'a toll that nobody had agreed on', 'un peaje que nadie había pactado', '', ''),
        ('faith', 'a quarrel about whose god is the good one', 'una bronca por cuál es el dios bueno', '', ''), ('crusade', 'the soldiers of the faith marched against them', 'los soldados de la fe marcharon contra ellos', '', ''),
        ('strayed', 'a caravan that never arrived', 'una caravana que nunca llegó', '', ''), ('raid', 'a raid by night', 'un asalto de noche', '', ''), ('war', 'the war', 'la guerra', '', ''),
        ('slain', 'blood was shed', 'hubo sangre', '%s fought for one of them', '%s luchó por uno de los dos'), ('smuggled', 'goods that cross at night', 'género que pasa de noche', 'something that %s took across', 'algo que %s pasó de noche'),
        ('truce', 'they made peace', 'hicieron las paces', '', ''), ('prisoners', 'they gave each other the prisoners back', 'se devolvieron los prisioneros', '', '')):
    t(A, ('reason.' + k, en, es))
    if by_en: t(A, (f'reason.{k}.by', by_en, by_es))
t(A, ('far', 'They say on the roads:', 'Se cuenta por los caminos:'), ('days', '%s days', '%s días'), ('day', 'one day', 'un día'), ('today', 'today', 'hoy'), ('yesterday', 'yesterday', 'ayer'), ('ago', '%s days ago', 'hace %s días'),
  ('war.begins', '%s and %s are at war. The last straw: %s.', '%s y %s están en guerra. La gota que colmó el vaso: %s.'),
  ('war.sets_out', 'A band sets out against %s.', 'Una banda sale hacia %s.'), ('war.comes', 'A band of %s is on its way here. They will be before the gate tomorrow.', 'Una banda de %s viene hacia aquí. Mañana estará ante la puerta.'),
  ('war.lost_here', 'Those of %s have got the better of our watch.', 'Los de %s han podido con nuestra guardia.'), ('war.won_here', 'Those of %s have been driven back!', '¡Los de %s se han vuelto por donde vinieron!'),
  ('war.won_there', 'Our band has won before the gate of %s.', 'Nuestra banda ha vencido ante la puerta de %s.'), ('war.lost_there', 'Our band comes back from %s with its head down.', 'Nuestra banda vuelve de %s con la cabeza gacha.'),
  ('war.over', 'The war between %1$s and %2$s is over: %3$s.', 'Se acabó la guerra entre %1$s y %2$s: %3$s.'),
  ('terms.tribute', '%s will pay a tribute', '%s pagará un tributo'), ('terms.prisoners', 'all prisoners go home', 'todos los prisioneros vuelven a casa'), ('terms.market', 'the market is open to both again', 'el mercado vuelve a estar abierto para los dos'), ('terms.wedding', 'there will be a wedding between the two houses', 'habrá boda entre las dos casas'),
  ('truce.over', 'The truce between %s and %s has ended, and nobody has drawn a sword.', 'La tregua entre %s y %s ha terminado y nadie ha desenvainado.'), ('band.turns', 'The band has turned back on the way.', 'La banda se ha dado la vuelta por el camino.'),
  ('side.taken', 'You fight for %s against %s until there is peace.', 'Luchas por %s contra %s hasta que haya paz.'),
  ('caravan.leaves', 'A caravan leaves for %s loaded with %s.', 'Sale una caravana hacia %s cargada de %s.'), ('caravan.lost', 'The caravan that went to %s has not arrived.', 'La caravana que salió hacia %s no ha llegado.'), ('caravan.missed', 'The caravan from %s should have been here by now.', 'La caravana de %s ya tendría que estar aquí.'),
  ('caravan.comes', 'The caravan from %s is here, loaded with %s. It stays until nightfall.', 'Ha llegado la caravana de %s, cargada de %s. Se queda hasta que anochezca.'), ('caravan.tribute', 'The tribute of %s has arrived.', 'Ha llegado el tributo de %s.'),
  ('envoy.aid', '%s has sent help.', '%s ha mandado ayuda.'), ('envoy.gift', 'An envoy of %s has come with presents.', 'Ha venido un emisario de %s con regalos.'),
  ('now.ally', '%1$s and %2$s are allies now: %3$s.', '%1$s y %2$s ya son aliados: %3$s.'), ('now.friend', '%1$s and %2$s are friends now: %3$s.', '%1$s y %2$s ya son amigos: %3$s.'), ('now.neutral', 'Between %1$s and %2$s things have cooled down: %3$s.', 'Entre %1$s y %2$s se ha enfriado la cosa: %3$s.'), ('now.rival', '%1$s and %2$s cannot stand each other any more: %3$s.', '%1$s y %2$s ya no se tragan: %3$s.'))

# ---- the chart
t(A, ('chart', 'The realms', 'Los reinos'), ('chart.empty', 'You do not know any place yet. Walk until you find one: its people will tell you about their neighbours.', 'Aún no conoces ningún lugar. Camina hasta dar con uno: su gente te hablará de sus vecinos.'),
  ('chart.lives', 'Livelihood', 'Su sustento'), ('chart.lacks', 'No: %s', 'Falta: %s'), ('chart.short', 'Little: %s', 'Poco: %s'), ('chart.has', '%s', '%s'), ('chart.you', 'With you', 'Contigo'),
  ('chart.side', 'You fight for them against %s', 'Luchas con ellos contra %s'), ('chart.hearsay', 'Only hearsay: nobody you know has been there. Go and see.', 'Solo de oídas: nadie que conozcas ha estado allí. Ve a verlo.'),
  ('chart.here', 'You are here', 'Estás aquí'), ('chart.neighbours', 'How they get on', 'Cómo se llevan'), ('chart.alone', 'They have no neighbours that anybody knows of.', 'No se les conocen vecinos.'), ('chart.more', '%s more: wheel', 'Hay %s más: rueda'),
  ('chart.war.wins', 'They are winning. %s more at most', 'Van ganando. Acabará en %s como mucho'), ('chart.war.loses', 'They are losing. %s more at most', 'Van perdiendo. Acabará en %s como mucho'), ('chart.war.even', 'Neither gives way. %s more at most', 'Ninguno cede. Acabará en %s como mucho'),
  ('chart.truce', 'The truce lasts %s more', 'La tregua dura %s más'), ('chart.old.ally', 'It has always been so', 'Así ha sido siempre'), ('chart.old.friend', 'They have always got on well', 'Siempre se han llevado bien'), ('chart.old.neutral', 'Each to their own', 'Cada uno a lo suyo'), ('chart.old.rival', 'Since the days of their grandparents', 'Desde tiempos de sus abuelos'),
  ('wealth.0', 'Ruined', 'En la ruina'), ('wealth.1', 'Poor', 'Pobre'), ('wealth.2', 'Getting along', 'Va tirando'), ('wealth.3', 'Well off', 'Le va bien'), ('wealth.4', 'Thriving', 'Próspera'))
t('law', ('plan.chart', 'Realms', 'Reinos'), ('page.chart', 'Chart of the realms', 'Mapa de los reinos'), ('ask.enemy', 'You fight for those of %s. You will not come in here until there is a truce.', 'Tú luchas con los de %s. Aquí no entras hasta que haya tregua.'))

# ---- what is told
N = 'news'
many(N, 'caravan.unknown', ('The caravan from %2$s has got through. There is something to buy again.', 'Ha llegado la caravana de %2$s. Vuelve a haber qué comprar.'), ('With %2$s one can do business. They weigh with the thumb off the scales.', 'Con los de %2$s da gusto tratar: pesan sin poner el dedo.'), ('The mules of %2$s ate all my geraniums, but they brought good stuff.', 'Las mulas de los de %2$s se comieron mis geranios, pero trajeron buen género.'))
many(N, 'strayed.unknown', ('Something has happened to the caravan between here and %2$s. Nobody has come back.', 'Algo le ha pasado a la caravana entre aquí y %2$s. No ha vuelto nadie.'), ('They are still waiting for the mules of %2$s. I would not wait standing.', 'Aún esperan las mulas de %2$s. Yo no esperaría de pie.'))
many(N, 'war.unknown', ('We are at war with %2$s. My mother says that it always begins over a cow.', 'Estamos en guerra con %2$s. Dice mi madre que siempre empieza por una vaca.'), ('Have you heard? War with %2$s. I have buried my savings and forgotten where.', '¿Te has enterado? Guerra con %2$s. He enterrado los ahorros y ya no sé dónde.'), ('Those of %2$s want a fight. They will find our gate shut.', 'Los de %2$s buscan pelea. Se van a encontrar la puerta cerrada.'))
many(N, 'truce.unknown', ('There is a truce with %2$s! Tonight I sleep with both eyes shut.', '¡Hay tregua con %2$s! Esta noche duermo con los dos ojos cerrados.'), ('Peace with %2$s, at last. Now let us see who pays for the broken pots.', 'Paz con %2$s, por fin. Ahora a ver quién paga los platos rotos.'))
many(N, 'truce', ('%1$s has brought peace with %2$s. With words! And we with the axes sharpened.', '%1$s ha traído la paz con %2$s. ¡Hablando! Y nosotros afilando las hachas.'), ('If my son comes home, it is because %1$s went to %2$s with a piece of paper.', 'Si mi hijo vuelve a casa es porque %1$s fue a %2$s con un papel.'))
many(N, 'accord.unknown', ('We get on better with %2$s than with my brother-in-law.', 'Con los de %2$s nos llevamos mejor que con mi cuñado.'), ('Good people, those of %2$s. Who would have said so two years ago.', 'Buena gente, los de %2$s. Quién lo iba a decir hace dos años.'))
many(N, 'quarrel.unknown', ('Do not mention %2$s in the tavern today. You will see why.', 'Hoy no nombres a %2$s en la taberna. Tú hazme caso.'), ('Those of %2$s have forgotten whose bridge that is.', 'Los de %2$s se han olvidado de quién es el puente.'))

# ---- before the gate
F = 'fray'
t(F, ('comes', 'A band of %s stands before %s! Whoever does not want to fight, stand aside', '¡Una banda de %s está ante %s! Quien no quiera pelea, que se aparte'), ('thanks', '%s thanks you for standing by them: +%s emeralds', '%s te agradece haber dado la cara: +%s esmeraldas'))
many(F, 'shout', ('Open up, or we will knock!', '¡Abrid, o llamamos nosotros!'), ('We have come for what you owe us!', '¡Venimos a cobrar lo que nos debéis!'), ('Stand aside, stranger! This is not about you!', '¡Aparta, forastero! ¡Esto no va contigo!'), ('Where are your brave ones now?', '¿Dónde están ahora vuestros valientes?'))
many(F, 'answer', ('Nobody passes here!', '¡Por aquí no pasa nadie!'), ('Shields up! Do not let them get to the houses!', '¡Escudos arriba! ¡Que no lleguen a las casas!'), ('Everybody in! Bar the doors!', '¡Todos adentro! ¡Atrancad las puertas!'))
many(F, 'yield', ('Enough! I give up!', '¡Basta! ¡Me rindo!'), ('My leg...! Leave it, you have won.', '¡Mi pierna...! Déjalo, tú ganas.'), ('Quarter! Quarter!', '¡Cuartel! ¡Cuartel!'), ('That is it for me.', 'Hasta aquí he llegado.'))
many(F, 'retreat', ('Back! We are too few!', '¡Atrás! ¡Somos pocos!'), ('This is not over!', '¡Esto no queda así!'), ('Leave it! Home!', '¡Dejadlo! ¡A casa!'))
many(F, 'won', ('Remember this day! We are going home!', '¡Acordaos de este día! ¡Volvemos a casa!'), ('Ours is the day! Leave the houses in peace, we are no bandits.', '¡El día es nuestro! Las casas, en paz: no somos bandidos.'))

# ---- those who come
P = 'people'
for k, en, es, f in (('trader', 'Trader', 'Mercader de paso', 'Mercader de paso'), ('envoy', 'Envoy', 'Emisario', 'Emisaria'), ('refugee', 'Refugee', 'Refugiado', 'Refugiada'), ('soldier', 'Soldier', 'Soldado', 'Soldado'), ('kin', 'Relative', 'De visita', 'De visita')):
    t(P, ('role.' + k, en, es), (f'role.{k}.f', en, f))
Q = 'affair'
t(Q, ('menu', 'Matters of this place', 'Asuntos del lugar'), ('keeper.lord', 'whoever rules here', 'quien manda aquí'), ('keeper.priest', 'the priest', 'quien lleva el templo'), ('keeper.cook', 'whoever keeps the tavern', 'quien lleva la taberna'), ('keeper.merchant', 'the merchant', 'quien lleva la tienda'),
  ('aid', 'Bring %s × %s', 'Traer %s × %s'), ('aid.have', '%s of %s', '%s de %s'), ('aid.less', '%s of %s', '%s de %s'), ('tomorrow', 'Not today any more', 'Hoy ya no'),
  ('peace', 'Make peace with %s', 'Haced las paces con %s'), ('peace.low', 'They do not trust you enough', 'Aún no se fían de ti'), ('sign', 'I bring a peace from %s', 'Traigo la paz de %s'),
  ('side', 'I fight with you against %s', 'Lucho contra %s'), ('side.hint', 'They will shut their gate to you', 'Allí no podrás entrar'),
  ('caravan', 'I can look after a caravan', 'Cuidaré de una caravana'), ('caravan.hint', 'To %s', 'A %s'), ('full', 'You have too much on your hands already. Come back when you have finished something.', 'Ya llevas demasiadas cosas entre manos. Vuelve cuando acabes alguna.'),
  ('smuggle', 'Anything to be taken... discreetly?', '¿Algo que llevar... con discreción?'), ('smuggle.hint', 'Behind the back of the watch', 'A espaldas de la guardia'), ('smuggle.found', 'The watch of %s has looked into your bag and kept the parcel', 'La guardia de %s te ha registrado y se ha quedado el paquete'), ('smuggle.done', 'The parcel is where it should be. The money waits for you on the board of %s', 'El paquete está donde debe. El dinero te espera en el tablón de %s'),
  ('treaty.from', 'Signed by %s', 'Firmado por %s'), ('treaty.to', 'For %1$s, %2$s, some %3$s paces away', 'Para %1$s, %2$s, a unos %3$s pasos'),
  ('how', 'How are things in %s?', '¿Cómo están las cosas en %s?'), ('greet', 'Give my regards to those of %s', 'Saluda de mi parte a los de %s'), ('feed', 'Give %s × %s', 'Dar %s × %s'), ('feed.none', 'Give something to eat', 'Dar algo de comer'), ('feed.hint', 'With three of something to eat in your hand', 'Con tres raciones de comida en la mano'),
  ('soldier.aid', 'Bandage the wound', 'Vendarle la herida'), ('soldier.aid.hint', 'Those of %s will hear of it', 'Se sabrá en %s'), ('soldier.go', 'Go home and do not come back', 'Vete a casa y no vuelvas'))
many(Q, 'aid.thanks', ('Blessed be you! With this %s many will sleep with a full belly tonight.', '¡Bendita la hora en que viniste! Con esto (%s) esta noche hay quien duerme con la tripa llena.'), ('%1$s! In %2$s we do not forget such things.', '¡%1$s! En %2$s estas cosas no se olvidan.'), ('Put it there, before I start crying in front of people.', 'Déjalo ahí, antes de que me eche a llorar delante de la gente.'))
many(Q, 'peace.no', ('Peace with %s? Let them come and ask for it on their knees.', '¿Paz con %s? Que vengan ellos a pedirla de rodillas.'), ('You speak well. But there are still things that hurt. Try another day.', 'Hablas bien. Pero aún hay cosas que duelen. Prueba otro día.'), ('And who pays me for what we have lost? No. Not today.', '¿Y a mí quién me paga lo que hemos perdido? No. Hoy no.'))
many(Q, 'peace.yes', ('All right. Take this paper to %s. If they sign it, so do I. It is signed already, look.', 'Está bien. Lleva este papel a %s. Si ellos firman, yo también. Mira, ya está firmado.'), ('I am tired of burying neighbours over a boundary stone. Take it to %s, and may your tongue not fail you there.', 'Estoy harto de perder vecinos por un mojón. Llévalo a %s, y que allí no te falle la lengua.'))
many(Q, 'sign.no', ('%s signs first and thinks afterwards. Come back tomorrow, we will have slept on it.', 'Los de %s firman primero y piensan después. Vuelve mañana, que lo consultemos con la almohada.'), ('I read it and I do not trust it. Tell me more tomorrow.', 'Lo leo y no me fío. Mañana me cuentas más.'))
many(Q, 'sign.yes', ('Give it here. There. Signed. Tell those of %s that the first round is on us.', 'Trae acá. Ya está. Firmado. Diles a los de %s que la primera ronda la pagamos nosotros.'), ('So many lances, and in the end it took somebody with a pen. It is done.', 'Tanta lanza para que al final haga falta alguien con un papel. Hecho está.'))
many(Q, 'side.said', ('Then you are one of us. When those of %s come, you will hear the horn.', 'Entonces eres de los nuestros. Cuando vengan los de %s, oirás el cuerno.'), ('Good. But remember: whoever gives up, gives up. We are neighbours, not beasts.', 'Bien. Pero recuerda: a quien se rinde se le respeta. Somos vecinos, no bestias.'))
many(Q, 'caravan.said', ('Then do not lose sight of the goods, nor of whoever carries them. In %s they are waiting.', 'Pues no pierdas de vista el género, ni a quien lo lleva. En %s lo están esperando.'), ('To %s, then. The road is long, and there are people who live from long roads.', 'A %s, entonces. El camino es largo, y hay quien vive de los caminos largos.'))
many(Q, 'smuggle.said', ('Hush. A small parcel for a cousin in %s. If anybody asks, it is cheese.', 'Chsss. Un paquetito para un primo de %s. Si preguntan, es queso.'), ('War is war and customers are customers. To %s, and do not let the watch look into it.', 'La guerra es la guerra y los clientes son los clientes. A %s, y que la guardia no lo abra.'))
many(Q, 'trader.hello', ('Straight from %s! There %s feeds us, so here you have the best of it.', '¡Acabo de llegar de %s! Allí vivimos gracias a %s, así que aquí tienes lo mejorcito.'), ('From %s, and with my back broken. Buy something, so that the mule goes home lighter.', 'De %s, y con la espalda molida. Compra algo, que la mula vuelva más ligera.'))
many(Q, 'envoy.hello', ('I come on behalf of %s. So many bows that my back hurts.', 'Vengo en nombre de %s. Con tanta reverencia ya me duele la espalda.'), ('%s sends greetings. And a barrel. They always listen better after the barrel.', '%s manda saludos. Y un barril. Siempre escuchan mejor después del barril.'))
many(Q, 'refugee.hello', ('We come from %s. We shut the door, and I do not know why, because nobody has the key any more.', 'Venimos de %s. Cerramos la puerta al salir, no sé para qué.'), ('In %s one hears the horns every night. The children do not sleep. Here at least one hears frogs.', 'En %s se oyen los cuernos todas las noches. Los críos no duermen. Aquí al menos se oyen ranas.'))
many(Q, 'soldier.hello', ('All right, all right... I give up. I only wanted to be home for the harvest.', 'Vale, vale... Me rindo. Yo solo quería estar en casa para la cosecha.'), ('Do it quickly, or do not do it.', 'Si vas a hacerlo, hazlo rápido. Y si no, no lo hagas.'))
many(Q, 'soldier.thanks', ('You...? But we came to... Thank you. I will tell it at home, whether they believe me or not.', '¿Tú...? Pero si veníamos a... Gracias. Lo contaré en casa, me crean o no.'))
many(Q, 'soldier.goes', ('I am going, I am going! You will not see me again.', '¡Ya me voy, ya me voy! No me vuelves a ver el pelo.'))
many(Q, 'greet.said', ('I will tell them in %s. A name in passing opens more doors than a sword.', 'Se lo diré a los de %s. Un nombre dicho a tiempo abre más puertas que una espada.'))
many(Q, 'feed.thanks', ('There are people who gave us less and had more. Thank you.', 'Hay quien nos ha dado menos teniendo más. Gracias.'), ('In %s we will ask after you when this is over.', 'En %s preguntaremos por ti cuando esto acabe.'))
many(Q, 'how.0', ('Badly. We are missing everything, and most of all %s.', 'Mal. Falta de todo, y más que nada %s.')); many(Q, 'how.1', ('Tightening our belts. If somebody brought something from %s...', 'Apretándonos el cinturón. Si alguien trajera %s...')); many(Q, 'how.2', ('Getting along, as everywhere. We would not mind a bit more of %s.', 'Tirando, como en todas partes. No nos vendría mal algo de %s.'))
many(Q, 'how.3', ('We cannot complain. The barns are full and so is the tavern.', 'No nos podemos quejar. Los graneros están llenos, y la taberna también.')); many(Q, 'how.4', ('Better than ever! They have even painted the well.', '¡Mejor que nunca! Hasta el pozo lo han pintado.'))
many(Q, 'how.war', ('And at war with %s, as if we did not have enough.', 'Y en guerra con %s, por si fuera poco.')); many(Q, 'how.truce', ('There is a truce with %s. I hope that it lasts longer than my last pair of boots.', 'Hay tregua con %s. A ver si dura más que mis últimas botas.')); many(Q, 'how.ally', ('With %s we are like flesh and nail.', 'Con los de %s somos uña y carne.'))

# ---- boards
E = 'errand'
t(E, ('slay.soldiers', 'Drive back the band: %s soldiers', 'Rechaza a la banda: %s soldados'), ('accord.war', 'Wanted, those of %2$s. They come armed and leave when they are tired', 'Se busca gente contra los de %2$s. Vienen armados y se van cuando se cansan'),
  ('accord.aid', 'It is missing in every house, and no caravan comes', 'Falta en todas las casas y no llega ninguna caravana'), ('accord.caravan', 'The caravan does not leave without somebody at its side', 'La caravana no sale sin alguien al lado'), ('accord.smuggle', 'It is cheese. If anybody asks, it is cheese', 'Es queso. Si alguien pregunta, es queso'))
TEXTS[f'item.{ID}.treaty'] = ('Treaty of Peace', 'Tratado de paz')
