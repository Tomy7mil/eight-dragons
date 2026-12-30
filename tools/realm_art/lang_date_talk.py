"""What is talked about over a meal or under the sky (see dragonrealms.date.Topics): a question, three answers in the tones that are written there in the same order, and what follows a good one. %1$s is how they call the player, %2$s a beast that both have brought down."""
from lang_date import topic, TEXTS as ALL
BEFORE = set(ALL)

# ---- anybody
topic('road', ('What is it like to live with your house on your back?', '¿Cómo es eso de vivir con la casa a cuestas?'),
      ('Hard. There are nights when I would give my sword for a dry bed.', 'Duro. Hay noches que daría la espada por una cama seca.'), ('The house is light. What weighs is the cobblestone I pick up.', 'La casa no pesa. Lo que pesa es la piedra que voy recogiendo.'), ('You learn what you really need. It is very little.', 'Aprendes lo que de verdad te hace falta. Es muy poco.'),
      ('I would not last three days. But I like to hear you tell it.', 'Yo no duraría ni tres días. Pero me gusta oírtelo contar.'))
topic('fear', ('Tell me the truth, %1$s: what are you afraid of?', 'Dime la verdad, %1$s: ¿a ti qué te da miedo?'),
      ('Coming back one day and finding nobody.', 'Volver un día y que no quede nadie.'), ('Nothing that bleeds.', 'Nada que sangre.'), ('Chickens. They know something.', 'Las gallinas. Esas saben algo.'),
      ('Thank you for telling me. I am afraid of the dark, but do not tell anybody.', 'Gracias por contármelo. A mí me da miedo la oscuridad, pero no se lo digas a nadie.'))
topic('small', ('When you were little, what did you want to be?', 'En tu infancia, ¿qué querías ser de mayor?'),
      ('Baker. For obvious reasons.', 'Trabajar en un horno de pan. Por razones evidentes.'), ('Somebody who was at home for supper.', 'De esa gente que llega a casa a cenar.'), ('Exactly this, but taller.', 'Justo esto, pero con más altura.'),
      ('I wanted to be a cat. Do not laugh. All day in the sun!', 'Yo quería ser gato. No te rías. ¡Todo el día al sol!'))
topic('treasure', ('If tomorrow you found a treasure, a big one, what would you do with it?', 'Si mañana encontraras un tesoro, uno grande, ¿qué harías con él?'),
      ('Share it. Gold does not keep you warm.', 'Repartirlo. El oro no abriga.'), ('Buy a castle and a dragon to match.', 'Comprarme un castillo y un dragón a juego.'), ('Bury it again and tell nobody.', 'Volver a enterrarlo y no contárselo a nadie.'),
      ('Remember me when it happens. I will settle for new shoes.', 'Acuérdate de mí cuando pase. Me conformo con unos zapatos nuevos.'))
topic('food', ('Well, what do you think of the food?', 'Bueno, ¿qué te parece la comida?'),
      ('The best that I have tasted in weeks.', 'Lo mejor que he probado en semanas.'), ('A bit salty. But I would come back.', 'Un poco de sal le sobra. Pero yo volvía.'), ('Compared with raw potatoes, a wonder.', 'Al lado de una patata cruda, una maravilla.'),
      ('Then take a bit of mine. Go on, I see how you look at it.', 'Pues coge un poco del mío. Venga, que veo cómo lo miras.'))
topic('home', ('Where would you say that your home is, %1$s?', '¿Tú dónde dirías que está tu casa, %1$s?'),
      ('I am still looking for it. Perhaps that is why I walk so much.', 'Aún la busco. Igual por eso camino tanto.'), ('Where somebody waits for me with a light on.', 'Donde alguien me espera con la luz encendida.'), ('Where my bed is. I am not complicated.', 'Donde tengo la cama. No le doy más vueltas.'),
      ('Well, here you always have a chair. That is a beginning.', 'Pues aquí siempre tienes una silla. Por algo se empieza.'))
topic('hush', ('…How quiet it has got. Does silence make you uncomfortable?', '…Qué silencio se ha hecho. ¿Te incomoda?'),
      ('Not with you.', 'Contigo no.'), ('Only if I am chewing.', 'Solo si estoy masticando.'), ('No. It is like a blanket for two.', 'No. Es como una manta para dos.'),
      ('Good. With some people one can be quiet, and it is worth more than a long talk.', 'Menos mal. Hay gente con la que se puede estar en silencio, y eso vale más que mucha charla.'))
topic('sorrow', ('Is there something that you regret? You do not have to tell me.', '¿Hay algo de lo que te arrepientas? No tienes por qué contármelo.'),
      ('Yes. I once ran away when I should have stayed.', 'Sí. Una vez salí corriendo cuando tenía que haberme quedado.'), ('Of what I have not said to people in time.', 'De lo que no le dije a la gente a tiempo.'), ('I would rather hear you first.', 'Prefiero escucharte antes a ti.'),
      ('We all carry something in the bag. Tonight we put it under the table, all right?', 'Todo el mundo lleva algo en el saco. Esta noche lo dejamos debajo de la mesa, ¿vale?'))
topic('tale', ('Go on, tell me one of those things that only happen to you.', 'Anda, cuéntame una de esas cosas que solo te pasan a ti.'),
      ('I once jumped on a dragon. From above. On purpose.', 'Una vez salté encima de un dragón. Desde arriba. Aposta.'), ('Bah, it is not that much. I am luckier than it seems.', 'Bah, no es para tanto. Tengo más suerte de la que parece.'), ('I fell into the same hole three times. The same one.', 'Me caí tres veces en el mismo agujero. El mismo.'),
      ('Ha! Tell it again, but slowly, and with the noises.', '¡Ja! Cuéntalo otra vez, pero despacio, y haciendo los ruidos.'))
topic('luck', ('Do you believe that things are written, or that we do them ourselves?', '¿Tú crees que las cosas están escritas o que las hacemos nosotros?'),
      ('Written, but in pencil.', 'Escritas, pero a lápiz.'), ('I make mine. With whatever I have at hand.', 'Las mías me las hago yo. Con lo que tenga a mano.'), ('If it is written, whoever wrote it had terrible handwriting.', 'Si están escritas, menuda letra tiene quien las escribió.'),
      ('Well, whoever wrote tonight had a good day.', 'Pues quien escribió lo de esta noche tuvo un buen día.'))

# ---- trades
topic('job_farmer', ('Today I pulled up weeds from dawn to dusk. I am sure that you find it boring.', 'Hoy me he pasado el día arrancando malas hierbas. Te parecerá aburridísimo.'),
      ('Tell me. What is the first thing that comes up in spring?', 'Cuéntame. ¿Qué es lo primero que brota en primavera?'), ('We all eat because of you. That is no small thing.', 'Comemos gracias a ti. Eso no es poca cosa.'), ('I fight weeds too. Mine have teeth.', 'Yo también arranco malas hierbas. Las mías tienen dientes.'),
      ('Nobody asks about the field. You should see the wheat when the wind passes over it…', 'Nadie pregunta nunca por el campo. Tendrías que ver el trigo cuando pasa el viento…'))
topic('job_cook', ('Tonight others cook, and I do not know how to sit still. Do you see how they cut that onion?', 'Hoy cocinan otros y se me van las manos solas. ¿Tú ves cómo cortan esa cebolla?'),
      ('Nobody does it like you.', 'Nadie lo hace como tú.'), ('It is an onion. Let it be.', 'Es una cebolla. Déjala en paz.'), ('Today you are the one who is served. Enjoy it.', 'Hoy te toca que te sirvan. Disfrútalo.'),
      ('You are right. I always taste everything and never eat anything.', 'Tienes razón. Siempre lo pruebo todo y nunca me como nada.'))
topic('job_merchant', ('A good merchant knows what everybody wants. With you I do not manage to guess it.', 'Quien vende bien sabe lo que quiere cada cual. Contigo no acabo de adivinarlo.'),
      ('Then ask. I have no hidden price.', 'Pues pregunta. No llevo el precio escondido.'), ('With that nose of yours, I am sure that you know.', 'Con ese olfato tuyo, seguro que ya lo sabes.'), ('A discount. That is all I want.', 'Un descuento. Es lo único que quiero.'),
      ('Ha! You drive a hard bargain. I like that.', '¡Ja! Contigo no hay quien regatee. Me gusta.'))
topic('job_smith', ('My hands are black even after washing them twice. I hope that you do not mind.', 'Tengo las manos negras por mucho que me las lave. Espero que no te importe.'),
      ('Those hands have made what keeps me alive.', 'De esas manos sale lo que me mantiene con vida.'), ('Iron also leaves something of itself.', 'El hierro también deja algo de sí.'), ('You should see mine after a troll.', 'Tendrías que ver las mías después de un trol.'),
      ('Nobody had ever said that to me about soot.', 'Nunca me habían dicho algo así del hollín.'))
topic('job_miner', ('Down there one forgets the sun. And then one comes up and it is all so… big.', 'Ahí abajo se te olvida el sol. Y luego subes y es todo tan… grande.'),
      ('Perhaps one has to lose it to see it.', 'Igual hay que perderlo para verlo.'), ('Next time I wait for you upstairs with something hot.', 'La próxima vez te espero arriba con algo caliente.'), ('And did you leave me any diamonds?', '¿Y me has dejado algún diamante?'),
      ('I will show you a gallery where the stone shines by itself. Very few have seen it.', 'Un día te enseño una galería donde la piedra brilla sola. La ha visto muy poca gente.'))
topic('job_mage', ('Last night I read until the candle burnt my sleeve. Do you ever ask yourself where magic comes from?', 'Anoche leí hasta que la vela me quemó la manga. ¿Tú no te preguntas de dónde sale la magia?'),
      ('From the same place as music, I believe.', 'Del mismo sitio que la música, creo yo.'), ('From the sleeve, it seems.', 'De la manga, por lo visto.'), ('I only ask myself how to get out of its way.', 'Yo solo me pregunto cómo apartarme a tiempo.'),
      ('I am going to write that down. Do you mind? Lend me your napkin.', 'Eso lo apunto. ¿Te importa? Déjame la servilleta.'))
topic('job_tamer', ('This morning the oldest of my beasts put its head on my shoulder. Twelve years, and it was the first time.', 'Esta mañana el más viejo de mis bichos me ha apoyado la cabeza en el hombro. Doce años, y era la primera vez.'),
      ('It knew whom it could trust.', 'Sabía de quién podía fiarse.'), ('I would have got on its back.', 'Yo me habría subido encima.'), ('Perhaps it only wanted your bread.', 'Igual solo quería tu pan.'),
      ('I had not told anybody. I do not know why I tell you.', 'No se lo había contado a nadie. No sé por qué te lo cuento a ti.'))
topic('job_hunter', ('I followed a deer for two days. And when I had it before me, I lowered the bow. Do you understand that?', 'Seguí a un ciervo dos días. Y cuando lo tuve delante, bajé el arco. ¿Tú lo entiendes?'),
      ('I think so. How did it look at you?', 'Creo que sí. ¿Cómo te miró?'), ('I would not have missed.', 'Yo no habría fallado.'), ('You had already found what you were looking for.', 'Ya habías encontrado lo que buscabas.'),
      ('Everybody at the tavern laughed. You have not.', 'En la taberna se rieron. Tú no.'))
topic('job_priest', ('All day people tell me their sorrows. And then nobody asks me about mine.', 'Todo el día me cuentan penas. Y luego nadie me pregunta por las mías.'),
      ('Do you think that somebody listens, up there?', '¿Tú crees que allí arriba escucha alguien?'), ('Well, tell me. I do not give advice.', 'Pues cuéntamelas a mí. Yo no doy consejos.'), ('I am asking you now.', 'Te lo pregunto yo ahora.'),
      ('How restful you are. Do you see? It is not that difficult.', 'Qué descanso das. ¿Ves? No es tan difícil.'))
topic('job_lord', ('Everybody bows to me and nobody tells me when I have crumbs on my chin.', 'Todo el mundo me hace reverencias y nadie me avisa cuando tengo migas en la barbilla.'),
      ('You have some now.', 'Pues ahora las tienes.'), ('Even with crumbs you command respect.', 'Hasta con migas impones respeto.'), ('It must be lonely, all that.', 'Tiene que ser muy solitario todo eso.'),
      ('Ha! Come more often. I need somebody like you.', '¡Ja! Ven más a menudo. Me hace falta alguien así.'))
topic('job_beggar', ('It is a long time since I sat at a table with a cloth. I do not know where to put my elbows.', 'Hacía mucho que no me sentaba a una mesa con mantel. No sé dónde poner los codos.'),
      ('Wherever you want. Tonight this is your home.', 'Donde quieras. Esta noche es tu casa.'), ('Whoever has had nothing knows what everything is worth.', 'Quien no ha tenido nada sabe lo que vale todo.'), ('On the table, like me. Nobody is looking.', 'En la mesa, como yo. No mira nadie.'),
      ('One gets used to being invisible. Thank you for seeing me.', 'Te acostumbras a que nadie te vea. Gracias por verme.'))
topic('job_guard', ('Eight hours looking at a gate. Do you know what happens at a gate? Nothing. And that is good.', 'Ocho horas mirando una puerta. ¿Sabes qué pasa en una puerta? Nada. Y eso es bueno.'),
      ('People sleep well because of you.', 'La gente duerme tranquila gracias a ti.'), ('And does the gate talk much?', '¿Y la puerta habla mucho?'), ('Tonight somebody else watches. Rest.', 'Esta noche vigila otro. Descansa.'),
      ('My feet thank you. And I a bit too.', 'Mis pies te lo agradecen. Y yo un poco también.'))
topic('job_knight', ('They have asked me to tell battles again. I am tired of battles. What would you talk about?', 'Me han vuelto a pedir que cuente batallas. Ya me cansan. ¿Tú de qué hablarías?'),
      ('Of the next one, and of winning it.', 'De la próxima, y de ganarla.'), ('Of those who came back with you.', 'De quienes volvieron contigo.'), ('Of what you would do in times of peace.', 'De lo que harías en tiempos de paz.'),
      ('In times of peace… I would like to have an orchard. Pear trees. I had never said it out loud.', 'En tiempos de paz… me gustaría tener un huerto. Con perales. Nunca lo había dicho en voz alta.'))

# ---- lineages
topic('race_human', ('We humans live so little that we are always in a hurry. Do you notice it?', 'Los humanos vivimos tan poco que siempre vamos con prisa. ¿Se nota?'),
      ('Tonight we are in no hurry.', 'Esta noche no hay prisa.'), ('You eat fast, that is true.', 'Comer, coméis deprisa, eso sí.'), ('Perhaps that is why everything matters to you.', 'Igual por eso os importa todo tanto.'),
      ('Then let us order something more, and let the clock burst.', 'Pues pedimos algo más, y que reviente el reloj.'))
topic('race_elf', ('I saw that oak outside when it was as tall as a finger. Sometimes it frightens me to count.', 'Ese roble de ahí fuera lo vi yo cuando era como un dedo. A veces me da miedo contar.'),
      ('And of all that time, what would you keep?', 'Y de todo ese tiempo, ¿con qué te quedarías?'), ('You hide it very well. Two hundred at most.', 'Pues no se te nota. Doscientos, como mucho.'), ('Count from tonight, if you want.', 'Cuenta desde esta noche, si quieres.'),
      ('There are evenings that weigh more than a century. This one is going well.', 'Hay noches que pesan más que un siglo. Esta va por buen camino.'))
topic('race_dwarf', ('Among my people whoever does not finish the mug does not get up from the table. I am only warning you.', 'En mi pueblo, quien no se acaba la jarra no se levanta de la mesa. Solo aviso.'),
      ('Then bring the barrel closer!', '¡Pues acercad el barril!'), ('I warn you too: I sing.', 'Yo también aviso: canto.'), ('From a people that hews mountains, I would expect no less.', 'De un pueblo que talla montañas, no esperaba menos.'),
      ('Ha ha! My grandfather would have liked you. And he did not like anybody.', '¡Ja, ja! A mi abuelo le habrías caído bien. Y a mi abuelo no le caía bien nadie.'))
topic('race_orc', ('People change to the other side of the street when they see me. You sit down at my table. Why?', 'La gente se cambia de acera cuando me ve. Tú te sientas a mi mesa. ¿Por qué?'),
      ('Because I want to. And I dare whoever says something.', 'Porque me da la gana. Y a ver quién dice algo.'), ('Because I like how you are.', 'Porque me gusta cómo eres.'), ('Because your portion is bigger.', 'Porque a ti te ponen más comida.'),
      ('Grr. That was a laugh. I do not practise it much.', 'Grr. Eso ha sido una risa. No la practico mucho.'))
topic('race_dragonborn', ('When I laugh too much I let out a bit of smoke. I tell you so that you do not call for water.', 'Cuando me río mucho echo un poco de humo. Lo digo para que no pidas agua.'),
      ('Thank you for telling me. I had already looked for the bucket.', 'Gracias por avisar. Ya buscaba yo el cubo.'), ('I am going to try to see it.', 'Pues voy a intentar verlo.'), ('Fire suits you.', 'El fuego te sienta bien.'),
      ('Careful… careful… pfff! Do you see? The napkin. Sorry.', 'Cuidado… cuidado… ¡pfff! ¿Ves? La servilleta. Perdón.'))
topic('race_feline', ('Do not take it badly if I look at the fly. It is stronger than me.', 'No te lo tomes a mal si miro la mosca. Es más fuerte que yo.'),
      ('Shall I dangle something for you?', '¿Te muevo un cordelito?'), ('Take your time. I look at you.', 'Tú a lo tuyo, que yo te miro a ti.'), ('No problem. Shall we talk when it is gone?', 'Sin problema. ¿Seguimos cuando se vaya?'),
      ('…It has gone. Where were we? I like it that you do not mind.', '…Se ha ido. ¿Por dónde íbamos? Me gusta que no te importe.'))
topic('race_lycan', ('There are nights when I had better not go out for supper. Today I looked at the moon first.', 'Hay noches en que es mejor que no salga a cenar. Hoy he mirado la luna antes.'),
      ('On those nights too you can count on me.', 'Esas noches también puedes contar conmigo.'), ('I have fought worse things than you with a full moon.', 'He peleado con cosas peores que tú con luna llena.'), ('Thank you for trusting me with that.', 'Gracias por confiármelo.'),
      ('Most people look for the door when I say that. You asked for more bread.', 'Casi todo el mundo busca la puerta cuando lo digo. Tú has pedido más pan.'))
topic('race_tiefling', ('Go on, ask about the horns. Everybody does in the end.', 'Venga, pregunta por los cuernos. Al final todo el mundo pregunta.'),
      ('Do they weigh much?', '¿Pesan mucho?'), ('I was looking at your eyes.', 'Yo te miraba los ojos.'), ('And how do you put on a jumper?', '¿Y cómo te pones un jersey?'),
      ('Ha! With patience. That was the right question.', '¡Ja! Con paciencia. Esa era la pregunta buena.'))
topic('race_triton', ('Up here everything sounds so loud. Down there one hears the whales at three days\' distance.', 'Aquí arriba todo suena tan fuerte… Allí abajo se oyen las ballenas a tres días de distancia.'),
      ('And what do they say?', '¿Y qué dicen?'), ('And do they never let you sleep?', '¿Y no os dejan dormir?'), ('I sink like an anvil. But I would like to hear them.', 'Yo me hundo como un yunque. Pero me gustaría oírlas.'),
      ('One night I will take you to the shore, and you will put your ear to the water.', 'Una noche te llevo a la orilla y pegas la oreja al agua.'))
topic('race_fae', ('Do you know that among fairies one must never say «thank you»? It is a debt for life.', '¿Sabes que entre las hadas no hay que decir nunca «gracias»? Es una deuda para toda la vida.'),
      ('Then I am ruined. I have said it six times.', 'Pues me arruino. Ya lo he dicho seis veces.'), ('And is a debt with you so bad?', '¿Y tan malo es deberte algo a ti?'), ('And what does one say, then?', '¿Y qué se dice, entonces?'),
      ('One smiles, and that is all. Like that. Exactly like that.', 'Se sonríe y ya está. Así. Justo así.'))
topic('race_revenant', ('I no longer remember what bread tasted like. I order it for the smell.', 'Ya no me acuerdo de a qué sabía el pan. Lo pido por el olor.'),
      ('Then I will tell you: warm, a little salty, like coming home.', 'Pues te lo cuento yo: caliente, con su sal, como llegar a casa.'), ('And do you miss it?', '¿Y lo echas de menos?'), ('Perhaps what we miss is what keeps us here.', 'Igual lo que echamos de menos es lo que nos sostiene.'),
      ('…For a moment I almost tasted it. Go on. Tell me what the soup is like.', '…Por un momento casi me ha sabido. Sigue. Cuéntame la sopa.'))
topic('race_stonekin', ('I speak… slowly. People finish my sentences. They always get them wrong.', 'Hablo… despacio. La gente me acaba las frases. Nunca aciertan.'),
      ('I have all night.', 'Tengo toda la noche.'), ('Say no more! …Sorry.', '¡No me digas más! …Perdón.'), ('Good things are said slowly.', 'Lo bueno se dice despacio.'),
      ('I like… sitting… with you. There. It is done.', 'Me gusta… sentarme… contigo. Ea. Dicho queda.'))

# ---- tempers
topic('is_brave', ('Yesterday I climbed the roof of the temple. Because they said that I would not dare. Is that stupid?', 'Ayer me subí al tejado del templo. Porque dijeron que no me atrevía. ¿Es una estupidez?'),
      ('Next time call me and we climb together.', 'La próxima vez me avisas y subimos los dos.'), ('A bit, yes. And how did you get down?', 'Un poco, sí. ¿Y cómo bajaste?'), ('I would only have been afraid for you.', 'A mí me habría dado miedo por ti.'),
      ('Getting down was the hard part. A ladder, two guards and a goat. I will not say more.', 'Bajar fue lo difícil. Una escalera, dos guardias y una cabra. No digo más.'))
topic('is_shy', ('I had thought of things to say. A list. And I have left it at home.', 'Me había apuntado cosas que decir. Una lista. Y me la he dejado en casa.'),
      ('There is no hurry. We can also just be here.', 'No hay prisa. También podemos estar, sin más.'), ('I am nervous too, if it helps.', 'A mí también me sudan las manos, por si te consuela.'), ('Number one: «hello». We have that one.', 'La primera: «hola». Esa ya la tenemos.'),
      ('With you I forget that I get tongue-tied. A little. Do not look at me.', 'Contigo se me olvida que me atasco. Un poco. No me mires.'))
topic('is_greedy', ('Do you know how much that candle costs? Three coins. And there it is, burning. My money, burning.', '¿Tú sabes lo que cuesta esa vela? Tres monedas. Y ahí la tienes, ardiendo. Dinero que arde.'),
      ('Shall I blow it out and we dine by touch?', '¿La soplo y cenamos a tientas?'), ('There are things that one cannot count, you know.', 'Hay cosas que no se cuentan en monedas, ¿sabes?'), ('Nobody knows the price of things like you.', 'Nadie conoce el precio de las cosas como tú.'),
      ('All right, all right. Tonight I do not count. …Four, with the wick.', 'Vale, vale. Esta noche no cuento. …Cuatro, con la mecha.'))
topic('is_gossip', ('Do not turn round. Those two at the back came in separately and leave together. Every week!', 'No te gires. Esos dos del fondo entran por separado y salen juntos. ¡Todas las semanas!'),
      ('No! And who pays?', '¡No! ¿Y quién paga?'), ('Let them. They look happy.', 'Déjalos. Se les ve felices.'), ('And what will they be saying about us?', '¿Y de nosotros qué estarán diciendo?'),
      ('Ha! Of us they say wonders. I started it myself.', '¡Ja! De nosotros dicen maravillas. Lo empecé yo.'))
topic('is_curious', ('If you could open one door, any door, without knowing what is behind it, would you open it?', 'Si pudieras abrir una puerta, la que fuera, sin saber qué hay detrás, ¿la abrirías?'),
      ('I would have opened it already.', 'Ya la habría abierto.'), ('It depends on what I leave on this side.', 'Depende de lo que deje a este lado.'), ('I have opened enough. Behind them there is usually a skeleton.', 'He abierto muchas. Detrás suele haber un esqueleto.'),
      ('I think of that door every night. It is green, I do not know why.', 'Yo pienso en esa puerta todas las noches. Es verde, no sé por qué.'))
topic('is_cheerful', ('Today I sang so loudly that they threw a shoe at me. A good shoe! If only they had thrown the other one…', 'Hoy he cantado tan alto que me han tirado un zapato. ¡Y era bueno! Si llegan a tirarme el otro…'),
      ('Sing now, I need a pair of boots.', 'Canta ahora, que me hacen falta unas botas.'), ('I would have opened the window to hear you better.', 'Yo habría abierto la ventana para oírte mejor.'), ('And what song was it?', '¿Y qué canción era?'),
      ('Then this one is for you. Tra la la… Do not hide your shoes!', 'Pues esta va por ti. Tralará… ¡No escondas los zapatos!'))
topic('is_grumpy', ('Too many people, too much noise and the soup was cold. I tell you so that you know it.', 'Mucha gente, mucho ruido y la sopa, fría. Lo digo para que conste.'),
      ('You are right. It was cold.', 'Tienes razón. Estaba fría.'), ('And you have not mentioned the chair yet!', '¡Y todavía no has dicho nada de la silla!'), ('Shall we go somewhere quieter afterwards?', '¿Luego vamos a un sitio más tranquilo?'),
      ('Hmph. At last somebody who does not tell me to smile. …The company will do.', 'Hum. Por fin alguien que no me dice que sonría. …La compañía, pasable.'))
topic('is_pious', ('Before eating I always give thanks. I do not know whether you believe in something.', 'Antes de comer siempre doy las gracias. No sé si tú crees en algo.'),
      ('In what cannot be seen and holds us up.', 'En lo que no se ve y nos sostiene.'), ('Say it for both of us. I listen.', 'Dilas por los dos. Yo te escucho.'), ('Not much, honestly. But I respect it.', 'No mucho, la verdad. Pero lo respeto.'),
      ('What matters is to give thanks. To whom, each one will know.', 'Lo que importa es dar las gracias. A quién, ya lo sabrá cada cual.'))

# ---- what has been
topic('saved', ('I think of that day more than I say. If you had not been there, %1$s, I would not be here now.', 'Pienso en aquel día más de lo que digo. Si no llegas a estar, %1$s, yo ahora no estaría aquí.'),
      ('Anybody would have done it.', 'Lo habría hecho cualquiera.'), ('I would do it a hundred times.', 'Lo haría cien veces.'), ('And they will have to send something bigger.', 'Y que manden algo más grande la próxima vez.'),
      ('No. Not anybody. That is why I tell you: thank you.', 'No. Cualquiera, no. Por eso te lo digo: gracias.'))
topic('gifted', ('I still have what you gave me. I have it on the shelf, where I see it when I wake up.', 'Todavía guardo lo que me regalaste. Lo tengo en el estante, donde lo veo al despertarme.'),
      ('I thought of you when I saw it.', 'Lo vi y me acordé de ti.'), ('It was that or a live chicken.', 'Era eso o una gallina viva.'), ('It was nothing.', 'No fue nada.'),
      ('To me it was something. Nobody thinks of me when seeing things on a stall.', 'Para mí sí. Nadie se acuerda de mí al pasar por un puesto.'))
topic('slain', ('They ask me about that beast, %2$s, and I say: I was there. I do not say that my knees were shaking.', 'Me preguntan por aquel bicho, %2$s, y digo: yo estuve allí. Lo que no digo es que me temblaban las rodillas.'),
      ('Without you I would not have managed.', 'Sin ti no habría podido.'), ('And the next one will be bigger!', '¡Y el próximo, más grande!'), ('That was not your knees. It was the ground.', 'No eran tus rodillas. Era el suelo.'),
      ('We make a good pair. A bit battered, but a good pair.', 'Hacemos buen equipo. Con algún golpe, pero bueno.'))
topic('again', ('Do you realise that this is becoming a habit? You and me, a table, a candle…', '¿Te das cuenta de que esto se está volviendo costumbre? Tú, yo, una mesa…'),
      ('It is my favourite habit.', 'Es mi costumbre favorita.'), ('Soon they will charge us rent.', 'Dentro de poco nos cobran alquiler.'), ('I needed it. It has been a bad week.', 'Me hacía falta. Vaya semana llevo.'),
      ('Then the same table next time. I am going to carve a little mark on it.', 'Pues la próxima, la misma mesa. Le voy a hacer una marquita.'))
topic('waited', ('Today you did come. The other time I stayed looking at the door until they swept under my feet.', 'Hoy sí has venido. La otra vez me quedé mirando la puerta hasta que me barrieron debajo de los pies.'),
      ('I behaved badly. No excuses.', 'Me porté mal. Sin excusas.'), ('It hurts me to think of you there.', 'Me duele imaginarte ahí.'), ('How do I make it up to you?', '¿Cómo te lo compenso?'),
      ('You are here. That is how it is made up.', 'Has venido. Así se compensa.'))
topic('danced', ('My left foot still remembers you, from the dance.', 'Mi pie izquierdo todavía se acuerda de ti, del baile.'),
      ('The right one was jealous. We have to repeat.', 'El derecho tenía envidia. Hay que repetir.'), ('I only remember that you were laughing.', 'Yo solo me acuerdo de que te reías.'), ('I dance terribly. I know.', 'Bailo fatal. Lo sé.'),
      ('You dance terribly and I had a wonderful time. Both things.', 'Bailas fatal y me lo pasé de maravilla. Las dos cosas.'))
topic('robbed', ('I have not forgotten that one day something of mine went missing, and that you were there.', 'No se me olvida que un día me faltó algo, y que tú andabas por allí.'),
      ('It was me. I am ashamed of it.', 'Fui yo. Me da vergüenza.'), ('I want you to be able to trust me.', 'Quiero que puedas fiarte de mí.'), ('You are right to remember it.', 'Haces bien en acordarte.'),
      ('It is not easy to say that looking somebody in the eye. Let us begin again.', 'No es fácil decir eso mirando a los ojos. Empecemos otra vez.'))

# ---- for two
topic('first', ('What did you think the first time that you saw me, %1$s? The truth.', '¿Qué pensaste la primera vez que me viste, %1$s? La verdad.'),
      ('That I wanted you to look at me too.', 'Que ojalá me miraras tú también.'), ('That you were going to charge me too much.', 'Que me ibas a cobrar de más.'), ('Nothing. I realised later. All at once.', 'Nada. Me di cuenta después. De golpe.'),
      ('I thought: that one brings trouble. And I combed my hair.', 'Yo pensé: ahí viene un lío. Y me peiné.'))
topic('late', ('We have been here a good while and I have not thought of leaving once. Do you know what that means?', 'Llevamos aquí un buen rato y no he pensado en irme ni una vez. ¿Sabes lo que significa?'),
      ('That tonight you are mine and I am yours.', 'Que esta noche es toda nuestra.'), ('Tell me. I do not want to be wrong.', 'Dímelo tú. No quiero equivocarme.'), ('That you are at ease. And so am I.', 'Que estás a gusto. Y yo también.'),
      ('It means… Bah. You know already.', 'Significa… Bah. Ya lo sabes.'))
topic('why', ('With all the world you have seen, why do you come back here? There is nothing here.', 'Con todo el mundo que has visto, ¿por qué vuelves aquí? Si aquí no hay nada.'),
      ('Because you are here. I have no other reason.', 'Porque estás tú. No tengo otro motivo.'), ('I have seen seas and castles. None of them laughs like you.', 'He visto mares y castillos. Ninguno se ríe como tú.'), ('Because a road needs somewhere to come back to.', 'Porque todo camino necesita un sitio al que volver.'),
      ('…Give me a moment. A crumb has got into my eye.', '…Dame un momento. Se me ha metido una miga en el ojo.'))
topic('danger', ('When you go away I leave a candle at the window. One day it will burn down before you come back, %1$s, and I will go mad.', 'Cuando te vas dejo una vela en la ventana. Un día se consumirá antes de que vuelvas, %1$s, y me va a dar algo.'),
      ('I am afraid of that too. That is why I look twice.', 'A mí también me da miedo. Por eso miro dos veces.'), ('I see it from far away. Even when it is not lit.', 'La veo desde muy lejos. Aunque no esté encendida.'), ('No dragon has been born that keeps me from coming back.', 'No ha nacido el dragón que me impida volver.'),
      ('Promise nothing. Just come back.', 'No me prometas nada. Tú vuelve.'))
topic('old', ('Do you see us old, %1$s? With white hair, arguing about who has moved the stool?', '¿Tú nos ves con el pelo blanco, %1$s, discutiendo por quién ha movido el taburete?'),
      ('It is the only thing that I see clearly.', 'Es lo único que veo claro.'), ('It will have been you.', 'Habrás sido tú.'), ('If time is good for something, let it be for that.', 'Si el tiempo sirve para algo, que sea para eso.'),
      ('It will have been you, that is certain. But I will forgive you.', 'Fijo que habrás sido tú. Pero te lo perdonaré.'))
topic('habits', ('I am going to tell you something: you talk in your sleep.', 'Te voy a decir una cosa: hablas en sueños.'),
      ('And what do I say? Do not tell me that I sell the house.', '¿Y qué digo? No me digas que vendo la casa.'), ('And you snore. We are even.', 'Y tú roncas. Estamos en paz.'), ('Your name, I hope.', 'Tu nombre, espero.'),
      ('You say «careful with the step». Every night. It is adorable.', 'Dices «cuidado con el escalón». Todas las noches. Me hace una gracia…'))
topic('house', ('If we had a house as we like it, what could not be missing?', 'Si tuviéramos una casa a nuestro gusto, ¿qué no podría faltar?'),
      ('A big table and many chairs.', 'Una mesa grande y muchas sillas.'), ('A tower. To see who comes.', 'Una torre. Para ver quién viene.'), ('A roof without leaks. I am serious.', 'Un tejado sin goteras. Lo digo en serio.'),
      ('And a window facing the road. That one I ask for.', 'Y una ventana que dé al camino. Esa la pido yo.'))

# ---- under the sky
topic('stars', ('My grandmother said that each one is a light that somebody left on for us. What do you think?', 'Mi abuela decía que cada una es una luz que alguien nos ha dejado encendida. ¿Tú qué crees?'),
      ('That some go out and still reach us. That is almost the same.', 'Que algunas se apagan y aun así nos llegan. Viene a ser lo mismo.'), ('That they will have a huge bill for candles.', 'Que menuda factura de velas.'), ('That yours is that one, the one that does not blink.', 'Que la tuya es aquella, la que no parpadea.'),
      ('She would have liked you. She always gave the good chair to those who looked up.', 'Le habrías gustado. Siempre le daba la silla buena a quien miraba para arriba.'))
topic('sunset', ('Every evening it does the same and it never comes out the same. Do you not find it curious?', 'Todas las tardes hace lo mismo y nunca le sale igual. ¿No te parece curioso?'),
      ('Perhaps we are the ones who change.', 'Igual quien cambia es quien mira.'), ('Today it has made an effort. It knew that you were coming.', 'Hoy se ha esmerado. Sabía que venías.'), ('I usually look at it out of the corner of my eye, looking for a bed.', 'Yo suelo mirarlo de reojo, mientras busco una cama.'),
      ('One should look at them all. And one looks at so few…', 'Habría que mirarlas todas. Y miramos tan pocas…'))
topic('wind', ('Listen. When there is nobody, the wind sounds different.', 'Escucha. Cuando no hay nadie, el viento suena distinto.'),
      ('…', '…'), ('Are you cold? Take my cloak.', '¿Tienes frío? Toma mi capa.'), ('That was my stomach.', 'Eso ha sido mi barriga.'),
      ('How well one is here. I would stay until the grass grew over us.', 'Qué bien se está. Me quedaría hasta que nos creciera la hierba encima.'))
topic('picnic', ('Eating on the ground, with the hands, and nobody scolding. Why do we not do this every day?', 'Comer en el suelo, con las manos y sin que nadie regañe. ¿Por qué no hacemos esto todos los días?'),
      ('Because of the creepers. Mostly.', 'Por los creepers, más que nada.'), ('Let us begin tomorrow.', 'Empecemos mañana.'), ('Because not every day has somebody like you.', 'Porque no todos los días hay alguien como tú.'),
      ('Then it is settled: I bring the bread.', 'Pues no se hable más: el pan lo pongo yo.'))
topic('ants', ('Look, we have guests. That ant is taking away half your supper.', 'Mira, tenemos invitados. Esa hormiga se te está llevando media merienda.'),
      ('Let it. It has a large family.', 'Déjala, que tiene mucha familia.'), ('This means war!', '¡Esto es la guerra!'), ('I will leave a crumb for it. For the road.', 'Le dejo una miga. Para el camino.'),
      ('Now it has called the others. Eat quickly!', 'Ya ha avisado a las demás. ¡Come, corre!'))
topic('far', ('What will there be behind those hills? I have looked at them all my life and never gone.', '¿Qué habrá detrás de aquellos montes? Los llevo mirando toda la vida y nunca he ido.'),
      ('Tomorrow we find out.', 'Mañana lo averiguamos.'), ('Somebody who looks this way and asks the same.', 'Alguien que mira hacia aquí y se pregunta lo mismo.'), ('Whatever there is, I will tell you about it.', 'Lo que haya, ya te lo contaré yo.'),
      ('One day you take me there. I will not ask how far it is.', 'Un día me llevas. Prometo no preguntar cuánto falta.'))

# ---- a family at the table
topic('kid_smell', ('Is it true that you smell of dragon?', '¿Es verdad que hueles a dragón?'),
      ('Come, smell! …Raaaar!', '¡Ven, huele! …¡Raaaar!'), ('A little. I have not washed since Tuesday.', 'Un poquito. No me lavo desde el martes.'), ('And you smell of biscuits. What have you eaten?', 'Y tú hueles a galletas. ¿Qué has comido?'),
      ('Aaah! Ha ha ha! Again! Do it again!', '¡Aaah! ¡Ja, ja, ja! ¡Otra vez! ¡Hazlo otra vez!'))
topic('kid_dragon', ('Can I have a dragon? A small one. Dad says no, but you can say yes.', '¿Puedo tener un dragón? Uno pequeño. En casa dicen que no, pero tú puedes decir que sí.'),
      ('Of course! We will keep it in the attic.', '¡Claro! Lo metemos en el desván.'), ('First practise with a hen. It is the same, but with feathers.', 'Primero practica con una gallina. Es lo mismo, pero con plumas.'), ('At home I do not decide. What a pity!', 'En tu casa no mando yo. ¡Qué pena!'),
      ('I will call it Biscuit! And it will sleep with me!', '¡Se va a llamar Galleta! ¡Y va a dormir conmigo!'))
topic('kid_marry', ('And you, who do you love?', '¿Y tú a quién quieres?'),
      ('My horse. It never talks with its mouth full.', 'A mi caballo. Nunca habla con la boca llena.'), ('Eat your carrots, and I will tell you.', 'Cómete las zanahorias y te lo cuento.'), ('Those who are at this table, tonight.', 'Esta noche, a quien está en esta mesa.'),
      ('I love soup without carrots!', '¡Yo quiero a la sopa sin zanahorias!'))
topic('kid_greens', ('Psst. Do you want my greens? Do not say anything.', 'Chis. ¿Quieres mi verdura? No digas nada.'),
      ('Half and half. Deal?', 'A medias. ¿Trato hecho?'), ('Quick, under the table, for the cat!', '¡Rápido, por debajo de la mesa, para el gato!'), ('They are good. That is how I got these arms.', 'Están buenas. Así me han salido estos brazos.'),
      ('…Deal. But the one with worms is for you.', '…Trato hecho. Pero el trozo feo, para ti.'))
topic('mate_snores', ('Has nobody told you about the snoring? In this house nobody sleeps, we survive.', '¿No te ha contado lo de los ronquidos? En esta casa no se duerme, se sobrevive.'),
      ('I had taken it for a dragon!', '¡Y yo que pensaba que era un dragón!'), ('I say nothing. I am a guest.', 'Yo no digo nada, que soy visita.'), ('One gets used to it, and then cannot sleep without it.', 'Te acostumbras, y luego sin eso no hay quien duerma.'),
      ('Do you hear? A dragon! Ha! From now on that is your name, my love.', '¿Lo oyes? ¡Un dragón! ¡Ja! Desde hoy te llamas así, cariño.'))
topic('mate_met', ('We met in the rain, fighting over the last loaf. And look at us now.', 'Nos conocimos bajo la lluvia, peleándonos por la última barra de pan. Y míranos ahora.'),
      ('How lovely. And who got it?', 'Qué bonito. ¿Y quién se la llevó?'), ('And now you fight over the last piece of cake.', 'Y ahora os peleáis por el último trozo de tarta.'), ('Bread brings together more people than priests.', 'El pan junta a más gente que los sacerdotes.'),
      ('We shared it. And here we are, still sharing it out.', 'A medias. Y aquí seguimos, repartiéndolo.'))

TEXTS = {k: v for k, v in ALL.items() if k not in BEFORE}
for k in TEXTS: del ALL[k]
